"""
ManaForm FastAPI Backend (Admin Management & ML Pipeline API)
Verifies Firebase Auth ID tokens & administrator custom claims (or /admins/{uid} marker)
on every /admin/* endpoint. Never grants privileges from client-selected roles.
Records all administrative actions in immutable /admin_activity_logs.
"""
from __future__ import annotations

import hashlib
import io
import json
import os
import posixpath
import uuid
import zipfile
from datetime import datetime, timezone
from typing import Literal, Optional

from fastapi import Depends, FastAPI, File, Form, Header, HTTPException, Query, UploadFile, status
from fastapi.middleware.cors import CORSMiddleware
from google.cloud import firestore, run_v2, storage
from PIL import Image
from pydantic import BaseModel, Field

import firebase_admin
from firebase_admin import auth as fb_auth

app = FastAPI(title="ManaForm Smart Field Intelligence API", version="2.0.0")

# Explicit origin allowlist (never wildcard CORS on authenticated admin routes)
_cors_env = os.environ.get("CORS_ALLOWED_ORIGINS", "")
if _cors_env.strip():
    app.add_middleware(
        CORSMiddleware,
        allow_origins=[o.strip() for o in _cors_env.split(",") if o.strip()],
        allow_credentials=False,
        allow_methods=["GET", "POST", "PUT", "PATCH", "DELETE"],
        allow_headers=["Authorization", "Content-Type"],
    )

if not firebase_admin._apps:
    firebase_admin.initialize_app()

PROJECT_ID = os.environ.get("GCP_PROJECT_ID", "")
DATABASE_ID = os.environ.get("FIRESTORE_DATABASE_ID", "(default)")
STORAGE_BUCKET = os.environ.get("GCS_BUCKET_NAME", "")
CLOUD_RUN_REGION = os.environ.get("CLOUD_RUN_REGION", "asia-south1")
TRAINING_JOB_NAME = os.environ.get("TRAINING_JOB_NAME", "manaform-trainer")
ADMIN_EMAIL_ALLOWLIST = {
    e.strip().lower()
    for e in os.environ.get("ADMIN_EMAIL_ALLOWLIST", "").split(",")
    if e.strip()
}

MAX_ZIP_BYTES = 500 * 1024 * 1024
MAX_UNCOMPRESSED_BYTES = 1500 * 1024 * 1024
MAX_MODEL_BYTES = 200 * 1024 * 1024
ALLOWED_IMAGE_EXTS = {".jpg", ".jpeg", ".png", ".webp"}
ALLOWED_MODEL_EXTS = {".tflite", ".litert"}


def get_db() -> firestore.Client:
    return firestore.Client(project=PROJECT_ID or None, database=DATABASE_ID)


class VerifiedAdmin(BaseModel):
    uid: str
    email: Optional[str] = None


def verify_admin(authorization: str = Header(...)) -> VerifiedAdmin:
    if not authorization.startswith("Bearer "):
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Missing bearer token.")
    id_token = authorization.removeprefix("Bearer ").strip()
    if not id_token:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Empty bearer token.")
    try:
        decoded = fb_auth.verify_id_token(id_token, check_revoked=True)
    except Exception:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid or expired token.")
    uid = decoded.get("uid", "")
    email = (decoded.get("email") or "").lower()
    email_verified = bool(decoded.get("email_verified"))
    has_claim = bool(decoded.get("admin") is True or decoded.get("role") == "admin")
    allowlisted = bool(email and email_verified and email in ADMIN_EMAIL_ALLOWLIST)
    if not (has_claim or allowlisted):
        doc = get_db().collection("admins").document(uid).get()
        if not doc.exists:
            raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Administrator access required.")
    return VerifiedAdmin(uid=uid, email=decoded.get("email"))


def record_activity(
    db: firestore.Client,
    admin: VerifiedAdmin,
    action: str,
    target_type: str,
    target_id: str,
    summary: str,
) -> None:
    db.collection("admin_activity_logs").document().set({
        "action": action[:80],
        "targetType": target_type[:80],
        "targetId": target_id[:160],
        "summary": summary[:500],
        "actorUid": admin.uid,
        "actorEmail": (admin.email or "")[:160],
        "createdAt": firestore.SERVER_TIMESTAMP,
    })


class StartTrainingRequest(BaseModel):
    dataset_id: str = Field(..., min_length=1, max_length=128)
    dataset_name: str = Field(..., min_length=1, max_length=200)
    architecture: Literal["MobileNetV3Large", "MobileNetV3Small", "EfficientNetB0", "ResNet50V2", "Custom"] = "MobileNetV3Large"
    epochs: int = Field(20, ge=1, le=200)
    batch_size: int = Field(32, ge=4, le=256)
    image_size: int = Field(224, ge=96, le=512)
    learning_rate: float = Field(0.001, gt=0.0, le=1.0)
    validation_split: float = Field(0.2, ge=0.05, le=0.45)


class ModelDecisionRequest(BaseModel):
    notes: str = Field("", max_length=1000)


class FarmerStatusRequest(BaseModel):
    account_status: Literal["active", "suspended"]


class CropCatalogRequest(BaseModel):
    crop_name: str = Field(..., min_length=1, max_length=100)
    disease_name: str = Field(..., min_length=1, max_length=160)
    explanation_en: str = Field("", max_length=3000)
    explanation_te: str = Field("", max_length=3000)
    organic_remedies: str = Field("", max_length=3000)
    chemical_guidance: str = Field("", max_length=3000)
    recommendations: str = Field("", max_length=3000)
    enabled: bool = True


class AppSettingsRequest(BaseModel):
    confidence_threshold: float = Field(..., ge=0.1, le=0.99)
    active_model_version: str = Field(..., min_length=1, max_length=100)
    active_model_id: str = Field("", max_length=128)
    default_language: str = Field("en", max_length=8)
    default_notifications_enabled: bool = True
    uncertain_fallback_message: str = Field("", max_length=500)


def validate_dataset_zip(raw_bytes: bytes) -> dict:
    """Validates archive safety (path traversal, symlinks, zip-bomb cap), image integrity, duplicates, and classes."""
    if len(raw_bytes) > MAX_ZIP_BYTES:
        raise HTTPException(status_code=400, detail="Dataset ZIP exceeds 500 MB upload limit.")
    try:
        zf = zipfile.ZipFile(io.BytesIO(raw_bytes))
    except zipfile.BadZipFile:
        raise HTTPException(status_code=400, detail="Uploaded file is not a valid ZIP archive.")

    class_counts: dict[str, int] = {}
    unreadable: list[str] = []
    unsupported_count = 0
    seen_hashes: set[str] = set()
    duplicate_count = 0
    total_uncompressed = 0

    for info in zf.infolist():
        name = info.filename.replace("\\", "/")
        normalized = posixpath.normpath(name)
        if normalized.startswith("/") or normalized.startswith("..") or "/../" in normalized:
            raise HTTPException(status_code=400, detail=f"Unsafe archive path detected: {name}")
        # Reject Unix symlinks inside zip archive
        if (info.external_attr >> 16) & 0o170000 == 0o120000:
            raise HTTPException(status_code=400, detail=f"Symlink entry rejected: {name}")
        total_uncompressed += info.file_size
        if total_uncompressed > MAX_UNCOMPRESSED_BYTES:
            raise HTTPException(status_code=400, detail="Archive expands beyond safe 1.5 GB extraction limit.")
        if info.is_dir():
            continue
        ext = posixpath.splitext(normalized)[1].lower()
        if ext not in ALLOWED_IMAGE_EXTS:
            unsupported_count += 1
            continue
        parts = [p for p in normalized.split("/") if p]
        if len(parts) < 2:
            unsupported_count += 1
            continue
        class_name = parts[-2]
        data = zf.read(info)
        digest = hashlib.sha256(data).hexdigest()
        if digest in seen_hashes:
            duplicate_count += 1
            continue
        seen_hashes.add(digest)
        try:
            with Image.open(io.BytesIO(data)) as img:
                img.verify()
            class_counts[class_name] = class_counts.get(class_name, 0) + 1
        except Exception:
            unreadable.append(normalized)

    if len(class_counts) < 2:
        raise HTTPException(status_code=400, detail="Dataset must contain at least 2 valid crop/disease image folders.")

    return {
        "valid": True,
        "classes": class_counts,
        "class_count": len(class_counts),
        "total_images": sum(class_counts.values()),
        "corrupted_count": len(unreadable),
        "duplicate_count": duplicate_count,
        "unsupported_count": unsupported_count,
    }


def validate_tflite_bytes(raw_bytes: bytes, filename: str) -> None:
    ext = posixpath.splitext(filename)[1].lower()
    if ext not in ALLOWED_MODEL_EXTS:
        raise HTTPException(status_code=400, detail="Only .tflite or .litert model files are supported.")
    if len(raw_bytes) == 0 or len(raw_bytes) > MAX_MODEL_BYTES:
        raise HTTPException(status_code=400, detail="Model file size must be between 1 byte and 200 MB.")
    # FlatBuffers TFLite magic identifier "TFL3" appears at bytes 4..8
    if len(raw_bytes) < 8 or raw_bytes[4:8] != b"TFL3":
        raise HTTPException(status_code=400, detail="File header does not match a valid TensorFlow Lite (TFL3) artifact.")


# --- Status & Dashboard Stats ---
@app.get("/admin/status")
def get_cloud_status(_: VerifiedAdmin = Depends(verify_admin)):
    return {
        "firestore_configured": bool(PROJECT_ID),
        "storage_configured": bool(STORAGE_BUCKET),
        "cloud_run_configured": bool(PROJECT_ID and TRAINING_JOB_NAME),
        "region": CLOUD_RUN_REGION,
        "billing_reminder": "Configure Cloud Billing budgets, quotas, and GPU/CPU caps before enabling paid training jobs.",
    }


@app.get("/admin/stats")
def get_dashboard_stats(_: VerifiedAdmin = Depends(verify_admin)):
    db = get_db()
    farmers = sum(1 for _ in db.collection("farmers").stream())
    datasets = sum(1 for _ in db.collection("datasets").stream())
    jobs = list(db.collection("training_jobs").order_by("createdAt", direction=firestore.Query.DESCENDING).limit(1).stream())
    models = sum(1 for _ in db.collection("models").stream())
    crop_entries = sum(1 for _ in db.collection("crop_catalog").stream())
    settings_doc = db.collection("app_settings").document("global").get().to_dict() or {}
    return {
        "total_farmers": farmers,
        "total_datasets": datasets,
        "total_models": models,
        "total_crop_catalog": crop_entries,
        "active_model_version": settings_doc.get("activeModelVersion", "Not set"),
        "confidence_threshold": settings_doc.get("confidenceThreshold", 0.70),
        "latest_job_status": jobs[0].to_dict().get("status") if jobs else None,
    }


# --- Datasets ---
@app.get("/admin/datasets")
def list_datasets(_: VerifiedAdmin = Depends(verify_admin)):
    docs = get_db().collection("datasets").order_by("createdAt", direction=firestore.Query.DESCENDING).stream()
    return {"datasets": [{"id": d.id, **d.to_dict()} for d in docs]}


@app.post("/admin/datasets")
async def upload_dataset(
    file: UploadFile = File(...),
    version_tag: str = Form("v1.0"),
    notes: str = Form(""),
    admin: VerifiedAdmin = Depends(verify_admin),
):
    if not file.filename or not file.filename.lower().endswith(".zip"):
        raise HTTPException(status_code=400, detail="Only .zip archives are supported.")
    if not STORAGE_BUCKET:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="Firebase Cloud Storage bucket (GCS_BUCKET_NAME) is not configured on this backend.",
        )
    raw = await file.read()
    report = validate_dataset_zip(raw)
    dataset_id = f"ds_{uuid.uuid4().hex[:12]}"
    safe_name = posixpath.basename(file.filename)
    gcs_path = f"datasets/{dataset_id}/{safe_name}"

    bucket = storage.Client(project=PROJECT_ID or None).bucket(STORAGE_BUCKET)
    blob = bucket.blob(gcs_path)
    blob.upload_from_string(raw, content_type="application/zip")

    db = get_db()
    record = {
        "datasetId": dataset_id,
        "filename": safe_name,
        "versionTag": version_tag.strip()[:60] or "v1.0",
        "gcsPath": gcs_path,
        "status": "READY",
        "totalImages": report["total_images"],
        "corruptedCount": report["corrupted_count"],
        "duplicateCount": report["duplicate_count"],
        "unsupportedCount": report["unsupported_count"],
        "classCount": report["class_count"],
        "classCountsJson": json.dumps(report["classes"]),
        "fileSizeBytes": len(raw),
        "uploadedBy": admin.uid,
        "notes": notes.strip()[:1000],
        "createdAt": firestore.SERVER_TIMESTAMP,
        "updatedAt": firestore.SERVER_TIMESTAMP,
    }
    db.collection("datasets").document(dataset_id).set(record)
    record_activity(db, admin, "DATASET_UPLOAD", "dataset", dataset_id, f"Uploaded {safe_name} ({version_tag}) — {report['total_images']} valid images")
    return {"dataset_id": dataset_id, "gcs_path": gcs_path, "validation": report}


@app.delete("/admin/datasets/{dataset_id}")
def delete_dataset(dataset_id: str, admin: VerifiedAdmin = Depends(verify_admin)):
    db = get_db()
    ref = db.collection("datasets").document(dataset_id)
    doc = ref.get()
    if not doc.exists:
        raise HTTPException(status_code=404, detail="Dataset not found.")
    data = doc.to_dict() or {}
    gcs_path = data.get("gcsPath", "")
    if STORAGE_BUCKET and gcs_path:
        try:
            storage.Client(project=PROJECT_ID or None).bucket(STORAGE_BUCKET).blob(gcs_path).delete()
        except Exception:
            pass
    ref.delete()
    record_activity(db, admin, "DATASET_DELETE", "dataset", dataset_id, f"Deleted dataset {data.get('filename', dataset_id)}")
    return {"deleted": True, "dataset_id": dataset_id}


# --- Training Jobs ---
@app.post("/admin/training/start")
def start_training(req: StartTrainingRequest, admin: VerifiedAdmin = Depends(verify_admin)):
    db = get_db()
    ds_doc = db.collection("datasets").document(req.dataset_id).get()
    if not ds_doc.exists:
        raise HTTPException(status_code=404, detail="Validated dataset not found.")
    if not (PROJECT_ID and TRAINING_JOB_NAME):
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="Cloud Run Jobs worker (GCP_PROJECT_ID / TRAINING_JOB_NAME) is not configured.",
        )

    job_id = f"job_{uuid.uuid4().hex[:12]}"
    job_data = {
        "datasetName": req.dataset_name,
        "datasetId": req.dataset_id,
        "architecture": req.architecture,
        "epochs": req.epochs,
        "batchSize": req.batch_size,
        "imageSize": req.image_size,
        "learningRate": req.learning_rate,
        "validationSplit": req.validation_split,
        "status": "QUEUED",
        "notes": "Dispatched to Google Cloud Run Job",
        "createdBy": admin.uid,
        "createdAt": firestore.SERVER_TIMESTAMP,
        "updatedAt": firestore.SERVER_TIMESTAMP,
    }
    db.collection("training_jobs").document(job_id).set(job_data)

    client = run_v2.JobsClient()
    job_resource = f"projects/{PROJECT_ID}/locations/{CLOUD_RUN_REGION}/jobs/{TRAINING_JOB_NAME}"
    override = run_v2.RunJobRequest.Overrides(
        container_overrides=[
            run_v2.RunJobRequest.Overrides.ContainerOverride(
                env=[
                    run_v2.EnvVar(name="JOB_ID", value=job_id),
                    run_v2.EnvVar(name="DATASET_ID", value=req.dataset_id),
                    run_v2.EnvVar(name="ARCHITECTURE", value=req.architecture),
                    run_v2.EnvVar(name="EPOCHS", value=str(req.epochs)),
                    run_v2.EnvVar(name="BATCH_SIZE", value=str(req.batch_size)),
                    run_v2.EnvVar(name="IMAGE_SIZE", value=str(req.image_size)),
                    run_v2.EnvVar(name="LEARNING_RATE", value=str(req.learning_rate)),
                    run_v2.EnvVar(name="VALIDATION_SPLIT", value=str(req.validation_split)),
                ]
            )
        ]
    )
    client.run_job(request=run_v2.RunJobRequest(name=job_resource, overrides=override))
    record_activity(db, admin, "TRAINING_START", "training_job", job_id, f"Started {req.architecture} on {req.dataset_name}")
    return {"job_id": job_id, "status": "QUEUED"}


@app.get("/admin/training/{job_id}")
def get_training_status(job_id: str, _: VerifiedAdmin = Depends(verify_admin)):
    doc = get_db().collection("training_jobs").document(job_id).get()
    if not doc.exists:
        raise HTTPException(status_code=404, detail="Training job not found.")
    return {"job_id": doc.id, **doc.to_dict()}


@app.get("/admin/training/{job_id}/logs")
def get_training_logs(job_id: str, _: VerifiedAdmin = Depends(verify_admin)):
    logs = (
        get_db()
        .collection("training_jobs")
        .document(job_id)
        .collection("logs")
        .order_by("timestamp")
        .stream()
    )
    return {"job_id": job_id, "logs": [d.to_dict() for d in logs]}


@app.get("/admin/training/{job_id}/report")
def get_training_report(job_id: str, _: VerifiedAdmin = Depends(verify_admin)):
    doc = get_db().collection("training_jobs").document(job_id).get()
    if not doc.exists:
        raise HTTPException(status_code=404, detail="Training job not found.")
    data = doc.to_dict() or {}
    return {
        "job_id": job_id,
        "generated_at": datetime.now(timezone.utc).isoformat(),
        "dataset": data.get("datasetName"),
        "architecture": data.get("architecture"),
        "status": data.get("status"),
        "metrics": {
            "accuracy": data.get("accuracy"),
            "precision": data.get("precision"),
            "recall": data.get("recall"),
            "f1_score": data.get("f1Score"),
            "train_loss": data.get("trainLoss"),
            "val_loss": data.get("valLoss"),
        },
        "confusion_matrix": data.get("confusionMatrixJson"),
    }


@app.post("/admin/training/{job_id}/cancel")
def cancel_training(job_id: str, admin: VerifiedAdmin = Depends(verify_admin)):
    db = get_db()
    ref = db.collection("training_jobs").document(job_id)
    if not ref.get().exists:
        raise HTTPException(status_code=404, detail="Training job not found.")
    ref.update({"status": "CANCELLED", "notes": "Cancelled by administrator", "updatedAt": firestore.SERVER_TIMESTAMP})
    record_activity(db, admin, "TRAINING_CANCEL", "training_job", job_id, f"Cancelled training job {job_id}")
    return {"job_id": job_id, "status": "CANCELLED"}


# --- Model Registry ---
@app.get("/admin/models")
def list_models(_: VerifiedAdmin = Depends(verify_admin)):
    docs = get_db().collection("models").order_by("createdAt", direction=firestore.Query.DESCENDING).stream()
    return {"models": [{"model_id": d.id, **d.to_dict()} for d in docs]}


@app.post("/admin/models/upload")
async def upload_model_artifact(
    model_file: UploadFile = File(...),
    labels_file: UploadFile = File(...),
    version_tag: str = Form(...),
    architecture: str = Form("MobileNetV3Large"),
    input_shape: str = Form("224x224x3"),
    dataset_version: str = Form("manual-upload"),
    admin: VerifiedAdmin = Depends(verify_admin),
):
    if not STORAGE_BUCKET:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="Firebase Cloud Storage bucket (GCS_BUCKET_NAME) is not configured.",
        )
    model_bytes = await model_file.read()
    validate_tflite_bytes(model_bytes, model_file.filename or "model.tflite")
    labels_raw = (await labels_file.read()).decode("utf-8", errors="replace")
    labels = [line.strip() for line in labels_raw.splitlines() if line.strip()]
    if len(labels) < 2:
        raise HTTPException(status_code=400, detail="labels.txt must contain at least 2 class labels.")

    model_id = f"mdl_{uuid.uuid4().hex[:12]}"
    bucket = storage.Client(project=PROJECT_ID or None).bucket(STORAGE_BUCKET)
    gcs_path = f"models/{model_id}/model.tflite"
    bucket.blob(gcs_path).upload_from_string(model_bytes, content_type="application/octet-stream")
    bucket.blob(f"models/{model_id}/labels.txt").upload_from_string("\n".join(labels), content_type="text/plain")

    db = get_db()
    db.collection("models").document(model_id).set({
        "versionTag": version_tag.strip()[:80],
        "architecture": architecture.strip()[:80],
        "datasetVersion": dataset_version.strip()[:120],
        "status": "PENDING_REVIEW",
        "confidenceThreshold": 0.70,
        "gcsPath": gcs_path,
        "labelsJson": json.dumps(labels),
        "inputShape": input_shape.strip()[:60],
        "outputClasses": len(labels),
        "modelSizeBytes": len(model_bytes),
        "notes": "Uploaded via Admin Console; awaiting review & approval.",
        "createdAt": firestore.SERVER_TIMESTAMP,
        "updatedAt": firestore.SERVER_TIMESTAMP,
    })
    record_activity(db, admin, "MODEL_UPLOAD", "model", model_id, f"Uploaded TFLite model {version_tag} ({len(labels)} labels)")
    return {"model_id": model_id, "gcs_path": gcs_path, "output_classes": len(labels)}


@app.post("/admin/models/{model_id}/approve")
def approve_model(model_id: str, body: ModelDecisionRequest, admin: VerifiedAdmin = Depends(verify_admin)):
    db = get_db()
    ref = db.collection("models").document(model_id)
    if not ref.get().exists:
        raise HTTPException(status_code=404, detail="Model version not found.")
    ref.update({"status": "APPROVED", "notes": body.notes, "updatedAt": firestore.SERVER_TIMESTAMP})
    record_activity(db, admin, "MODEL_APPROVE", "model", model_id, f"Approved model {model_id}")
    return {"model_id": model_id, "status": "APPROVED", "approved_at": datetime.now(timezone.utc).isoformat()}


@app.post("/admin/models/{model_id}/publish")
def publish_model(model_id: str, body: ModelDecisionRequest, admin: VerifiedAdmin = Depends(verify_admin)):
    db = get_db()
    ref = db.collection("models").document(model_id)
    doc = ref.get()
    if not doc.exists:
        raise HTTPException(status_code=404, detail="Model version not found.")
    settings_ref = db.collection("app_settings").document("global")
    current_settings = settings_ref.get().to_dict() or {}
    prev_id = current_settings.get("activeModelId", "")
    if prev_id and prev_id != model_id:
        db.collection("models").document(prev_id).update({
            "status": "ARCHIVED",
            "updatedAt": firestore.SERVER_TIMESTAMP,
        })
    version_tag = (doc.to_dict() or {}).get("versionTag", model_id)
    ref.update({
        "status": "PUBLISHED",
        "previousPublishedId": prev_id,
        "notes": body.notes or "Published to production",
        "updatedAt": firestore.SERVER_TIMESTAMP,
    })
    settings_ref.set({
        "confidenceThreshold": current_settings.get("confidenceThreshold", 0.70),
        "activeModelVersion": version_tag,
        "activeModelId": model_id,
        "updatedAt": firestore.SERVER_TIMESTAMP,
    }, merge=True)
    record_activity(db, admin, "MODEL_PUBLISH", "model", model_id, f"Published {version_tag} to production")
    return {"model_id": model_id, "status": "PUBLISHED", "previous_published_id": prev_id}


@app.post("/admin/models/{model_id}/rollback")
def rollback_model(model_id: str, body: ModelDecisionRequest, admin: VerifiedAdmin = Depends(verify_admin)):
    db = get_db()
    target = db.collection("models").document(model_id)
    doc = target.get()
    if not doc.exists:
        raise HTTPException(status_code=404, detail="Target model version not found.")
    settings_ref = db.collection("app_settings").document("global")
    current_settings = settings_ref.get().to_dict() or {}
    prev_id = current_settings.get("activeModelId", "")
    if prev_id and prev_id != model_id:
        db.collection("models").document(prev_id).update({"status": "ARCHIVED", "updatedAt": firestore.SERVER_TIMESTAMP})
    version_tag = (doc.to_dict() or {}).get("versionTag", model_id)
    target.update({
        "status": "PUBLISHED",
        "previousPublishedId": prev_id,
        "notes": body.notes or "Rollback activated",
        "updatedAt": firestore.SERVER_TIMESTAMP,
    })
    settings_ref.set({
        "confidenceThreshold": current_settings.get("confidenceThreshold", 0.70),
        "activeModelVersion": version_tag,
        "activeModelId": model_id,
        "updatedAt": firestore.SERVER_TIMESTAMP,
    }, merge=True)
    record_activity(db, admin, "MODEL_ROLLBACK", "model", model_id, f"Rolled back production to {version_tag}")
    return {"model_id": model_id, "status": "PUBLISHED"}


# --- Farmers Management ---
@app.get("/admin/farmers")
def list_farmers(
    search: str = Query("", max_length=100),
    _: VerifiedAdmin = Depends(verify_admin),
):
    q = search.strip().lower()
    results = []
    for d in get_db().collection("farmers").stream():
        data = d.to_dict() or {}
        if q:
            haystack = " ".join([
                str(data.get("farmerName", "")),
                str(data.get("phoneNumber", "")),
                str(data.get("state", "")),
                str(data.get("district", "")),
            ]).lower()
            if q not in haystack:
                continue
        results.append({"id": d.id, **data})
    return {"farmers": results}


@app.patch("/admin/farmers/{farmer_id}/status")
def update_farmer_status(
    farmer_id: str,
    body: FarmerStatusRequest,
    admin: VerifiedAdmin = Depends(verify_admin),
):
    db = get_db()
    ref = db.collection("farmers").document(farmer_id)
    if not ref.get().exists:
        raise HTTPException(status_code=404, detail="Farmer profile not found.")
    ref.update({"accountStatus": body.account_status, "updatedAt": firestore.SERVER_TIMESTAMP})
    record_activity(db, admin, "FARMER_STATUS_UPDATE", "farmer", farmer_id, f"Set farmer account status to {body.account_status}")
    return {"farmer_id": farmer_id, "account_status": body.account_status}


# --- Crop & Disease Catalog ---
@app.get("/admin/crop-catalog")
def list_crop_catalog(_: VerifiedAdmin = Depends(verify_admin)):
    docs = get_db().collection("crop_catalog").stream()
    return {"entries": [{"id": d.id, **d.to_dict()} for d in docs]}


@app.post("/admin/crop-catalog")
def create_crop_catalog_entry(req: CropCatalogRequest, admin: VerifiedAdmin = Depends(verify_admin)):
    db = get_db()
    ref = db.collection("crop_catalog").document()
    ref.set({
        "cropName": req.crop_name,
        "diseaseName": req.disease_name,
        "explanationEn": req.explanation_en,
        "explanationTe": req.explanation_te,
        "organicRemedies": req.organic_remedies,
        "chemicalGuidance": req.chemical_guidance,
        "recommendations": req.recommendations,
        "enabled": req.enabled,
        "updatedBy": admin.uid,
        "createdAt": firestore.SERVER_TIMESTAMP,
        "updatedAt": firestore.SERVER_TIMESTAMP,
    })
    record_activity(db, admin, "CATALOG_CREATE", "crop_catalog", ref.id, f"Added {req.crop_name} — {req.disease_name}")
    return {"id": ref.id}


@app.put("/admin/crop-catalog/{entry_id}")
def update_crop_catalog_entry(entry_id: str, req: CropCatalogRequest, admin: VerifiedAdmin = Depends(verify_admin)):
    db = get_db()
    ref = db.collection("crop_catalog").document(entry_id)
    if not ref.get().exists:
        raise HTTPException(status_code=404, detail="Catalog entry not found.")
    ref.update({
        "cropName": req.crop_name,
        "diseaseName": req.disease_name,
        "explanationEn": req.explanation_en,
        "explanationTe": req.explanation_te,
        "organicRemedies": req.organic_remedies,
        "chemicalGuidance": req.chemical_guidance,
        "recommendations": req.recommendations,
        "enabled": req.enabled,
        "updatedBy": admin.uid,
        "updatedAt": firestore.SERVER_TIMESTAMP,
    })
    record_activity(db, admin, "CATALOG_UPDATE", "crop_catalog", entry_id, f"Updated {req.crop_name} — {req.disease_name}")
    return {"id": entry_id, "updated": True}


# --- Settings & Activity Logs ---
@app.put("/admin/settings")
def update_settings(req: AppSettingsRequest, admin: VerifiedAdmin = Depends(verify_admin)):
    db = get_db()
    db.collection("app_settings").document("global").set({
        "confidenceThreshold": req.confidence_threshold,
        "activeModelVersion": req.active_model_version,
        "activeModelId": req.active_model_id,
        "defaultLanguage": req.default_language,
        "defaultNotificationsEnabled": req.default_notifications_enabled,
        "uncertainFallbackMessage": req.uncertain_fallback_message,
        "updatedAt": firestore.SERVER_TIMESTAMP,
    }, merge=True)
    record_activity(db, admin, "SETTINGS_UPDATE", "settings", "global", f"Updated threshold to {int(req.confidence_threshold * 100)}%, model {req.active_model_version}")
    return {"updated": True}


@app.get("/admin/activity-logs")
def list_activity_logs(limit: int = Query(100, ge=1, le=500), _: VerifiedAdmin = Depends(verify_admin)):
    docs = get_db().collection("admin_activity_logs").order_by("createdAt", direction=firestore.Query.DESCENDING).limit(limit).stream()
    return {"logs": [{"id": d.id, **d.to_dict()} for d in docs]}
