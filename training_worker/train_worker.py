"""
ManaForm Cloud Run TensorFlow/Keras Training Worker
Downloads a validated dataset archive from GCS, performs train/val/test split,
trains MobileNetV3Large / MobileNetV3Small / EfficientNetB0, evaluates precision/recall/F1
and confusion matrix on the held-out test set, exports TFLite/LiteRT + labels + metadata,
and updates Firestore for administrator review (never auto-publishes).
"""
from __future__ import annotations

import json
import os
import posixpath
import tempfile
import zipfile
from pathlib import Path

import numpy as np
import tensorflow as tf
from google.cloud import firestore, storage
from sklearn.metrics import classification_report, confusion_matrix


def log_event(db: firestore.Client, job_id: str, message: str, status: str | None = None) -> None:
    update = {"updatedAt": firestore.SERVER_TIMESTAMP}
    if status:
        update["status"] = status
    db.collection("training_jobs").document(job_id).update(update)
    db.collection("training_jobs").document(job_id).collection("logs").add({
        "message": message,
        "timestamp": firestore.SERVER_TIMESTAMP,
    })


def build_model(architecture: str, image_size: int, num_classes: int, lr: float) -> tf.keras.Model:
    input_shape = (image_size, image_size, 3)
    if architecture == "MobileNetV3Small":
        base = tf.keras.applications.MobileNetV3Small(input_shape=input_shape, include_top=False, weights="imagenet")
    elif architecture == "EfficientNetB0":
        base = tf.keras.applications.EfficientNetB0(input_shape=input_shape, include_top=False, weights="imagenet")
    else:
        base = tf.keras.applications.MobileNetV3Large(input_shape=input_shape, include_top=False, weights="imagenet")

    base.trainable = False
    inputs = tf.keras.Input(shape=input_shape)
    x = base(inputs, training=False)
    x = tf.keras.layers.GlobalAveragePooling2D()(x)
    x = tf.keras.layers.Dropout(0.25)(x)
    outputs = tf.keras.layers.Dense(num_classes, activation="softmax")(x)
    model = tf.keras.Model(inputs, outputs)
    model.compile(
        optimizer=tf.keras.optimizers.Adam(learning_rate=lr),
        loss="sparse_categorical_crossentropy",
        metrics=["accuracy"],
    )
    return model


def safe_extract(zip_path: Path, target_dir: Path) -> None:
    with zipfile.ZipFile(zip_path, "r") as zf:
        for member in zf.infolist():
            normalized = posixpath.normpath(member.filename.replace("\\", "/"))
            if normalized.startswith("/") or normalized.startswith("..") or "/../" in normalized:
                raise ValueError(f"Unsafe ZIP path: {member.filename}")
            zf.extract(member, target_dir)


def main() -> None:
    project_id = os.environ["GCP_PROJECT_ID"]
    database_id = os.environ.get("FIRESTORE_DATABASE_ID", "(default)")
    bucket_name = os.environ["GCS_BUCKET_NAME"]
    job_id = os.environ["JOB_ID"]
    dataset_id = os.environ["DATASET_ID"]
    architecture = os.environ.get("ARCHITECTURE", "MobileNetV3Large")
    epochs = int(os.environ.get("EPOCHS", "20"))
    batch_size = int(os.environ.get("BATCH_SIZE", "32"))
    image_size = int(os.environ.get("IMAGE_SIZE", "224"))
    learning_rate = float(os.environ.get("LEARNING_RATE", "0.001"))
    val_split = float(os.environ.get("VALIDATION_SPLIT", "0.2"))

    db = firestore.Client(project=project_id, database=database_id)
    bucket = storage.Client(project=project_id).bucket(bucket_name)

    try:
        log_event(db, job_id, "Downloading validated dataset archive.", status="VALIDATING")
        ds_doc = db.collection("datasets").document(dataset_id).get().to_dict()
        if not ds_doc:
            raise RuntimeError("Dataset metadata missing.")

        with tempfile.TemporaryDirectory() as tmp:
            tmp_path = Path(tmp)
            zip_file = tmp_path / "dataset.zip"
            extract_dir = tmp_path / "extracted"
            extract_dir.mkdir()
            bucket.blob(ds_doc["gcsPath"]).download_to_filename(str(zip_file))
            safe_extract(zip_file, extract_dir)

            log_event(db, job_id, "Preparing train/validation/test splits.", status="PREPARING")
            full_ds = tf.keras.utils.image_dataset_from_directory(
                extract_dir,
                image_size=(image_size, image_size),
                batch_size=batch_size,
                shuffle=True,
                seed=42,
            )
            class_names = full_ds.class_names
            total_batches = tf.data.experimental.cardinality(full_ds).numpy()
            val_batches = max(1, int(total_batches * val_split))
            test_batches = max(1, int(total_batches * 0.1))
            train_batches = max(1, total_batches - val_batches - test_batches)

            train_ds = full_ds.take(train_batches)
            val_ds = full_ds.skip(train_batches).take(val_batches)
            test_ds = full_ds.skip(train_batches + val_batches).take(test_batches)

            log_event(db, job_id, f"Training {architecture} for {epochs} epochs.", status="TRAINING")
            model = build_model(architecture, image_size, len(class_names), learning_rate)
            history = model.fit(train_ds, validation_data=val_ds, epochs=epochs)

            log_event(db, job_id, "Evaluating on held-out test split.", status="EVALUATING")
            y_true, y_pred = [], []
            for batch_x, batch_y in test_ds:
                preds = model.predict(batch_x, verbose=0)
                y_true.extend(batch_y.numpy().tolist())
                y_pred.extend(np.argmax(preds, axis=1).tolist())

            report = classification_report(y_true, y_pred, target_names=class_names, output_dict=True, zero_division=0)
            matrix = confusion_matrix(y_true, y_pred).tolist()

            log_event(db, job_id, "Exporting TFLite artifact and metadata.", status="EXPORTING")
            converter = tf.lite.TFLiteConverter.from_keras_model(model)
            converter.optimizations = [tf.lite.Optimize.DEFAULT]
            tflite_bytes = converter.convert()

            artifact_dir = tmp_path / "artifacts"
            artifact_dir.mkdir()
            (artifact_dir / "model.tflite").write_bytes(tflite_bytes)
            (artifact_dir / "labels.txt").write_text("\n".join(class_names), encoding="utf-8")
            metrics = {
                "accuracy": float(report.get("accuracy", 0.0)),
                "macro_f1": float(report.get("macro avg", {}).get("f1-score", 0.0)),
                "weighted_precision": float(report.get("weighted avg", {}).get("precision", 0.0)),
                "weighted_recall": float(report.get("weighted avg", {}).get("recall", 0.0)),
                "confusion_matrix": matrix,
                "history": {k: [float(v) for v in vals] for k, vals in history.history.items()},
                "model_size_bytes": len(tflite_bytes),
            }
            (artifact_dir / "metrics.json").write_text(json.dumps(metrics, indent=2), encoding="utf-8")
            model_config = {
                "architecture": architecture,
                "image_size": image_size,
                "num_classes": len(class_names),
                "dataset_id": dataset_id,
            }
            (artifact_dir / "model_config.json").write_text(json.dumps(model_config, indent=2), encoding="utf-8")

            log_event(db, job_id, "Uploading versioned model artifacts to Cloud Storage.", status="UPLOADING")
            prefix = f"models/{job_id}"
            for fname in ["model.tflite", "labels.txt", "metrics.json", "model_config.json"]:
                bucket.blob(f"{prefix}/{fname}").upload_from_filename(str(artifact_dir / fname))

            version_tag = f"v-{job_id[-6:]}"
            final_train_loss = float(history.history.get("loss", [0.0])[-1])
            final_val_loss = float(history.history.get("val_loss", [0.0])[-1])
            db.collection("models").document(job_id).set({
                "versionTag": version_tag,
                "architecture": architecture,
                "datasetVersion": dataset_id,
                "status": "PENDING_REVIEW",
                "confidenceThreshold": 0.70,
                "gcsPath": f"{prefix}/model.tflite",
                "labelsJson": json.dumps(class_names),
                "inputShape": f"{image_size}x{image_size}x3",
                "outputClasses": len(class_names),
                "accuracy": metrics["accuracy"],
                "precision": metrics["weighted_precision"],
                "recall": metrics["weighted_recall"],
                "f1Score": metrics["macro_f1"],
                "modelSizeBytes": metrics["model_size_bytes"],
                "notes": f"Test accuracy: {metrics['accuracy']:.4f}, Macro F1: {metrics['macro_f1']:.4f}",
                "createdAt": firestore.SERVER_TIMESTAMP,
                "updatedAt": firestore.SERVER_TIMESTAMP,
            })
            db.collection("training_jobs").document(job_id).update({
                "accuracy": metrics["accuracy"],
                "precision": metrics["weighted_precision"],
                "recall": metrics["weighted_recall"],
                "f1Score": metrics["macro_f1"],
                "trainLoss": final_train_loss,
                "valLoss": final_val_loss,
                "confusionMatrixJson": json.dumps(matrix),
                "modelVersionTag": version_tag,
                "updatedAt": firestore.SERVER_TIMESTAMP,
            })
            log_event(db, job_id, "Training complete. Awaiting administrator review and approval.", status="COMPLETED")
    except Exception as exc:
        log_event(db, job_id, f"Training failed: {exc}", status="FAILED")
        raise


if __name__ == "__main__":
    main()
