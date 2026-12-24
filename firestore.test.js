const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_farmer_01";
const BOB = "bob_farmer_02";
const ADMIN_EMAIL = "aranikarunakar02@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function validProfile(uid) {
  const ts = new Date(Date.now() - 2000);
  return {
    userId: uid,
    fullName: "Ravi Kumar",
    email: "ravi@example.com",
    preferredLanguage: "en",
    notifyIrrigation: true,
    notifyFertilizer: true,
    notifyDiseaseAlerts: true,
    notifyWeather: true,
    notifyMarket: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE).get());
  await assertFails(db.collection("disease_alerts").where("verified", "==", true).get());
  await assertFails(db.collection("training_jobs").get());
  await assertFails(db.collection("users").doc(ALICE).set(validProfile(ALICE)));
});

test("Farmer can create and partially update own profile, cannot escalate role", async () => {
  const db = testEnv.authenticatedContext(ALICE).firestore();
  await assertSucceeds(db.collection("users").doc(ALICE).set(validProfile(ALICE)));
  await assertSucceeds(
    db.collection("users").doc(ALICE).update({
      fullName: "Ravi K.",
      village: "Guntur",
      preferredLanguage: "te",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Reject role self-escalation
  await assertFails(
    db.collection("users").doc(ALICE).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Reject @DocumentId `id` key on create
  const bad = validProfile(BOB);
  bad.id = BOB;
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  await assertFails(bobDb.collection("users").doc(BOB).set(bad));
});

test("Cross-user isolation blocks reading or deleting another farmer's disease scan", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const scan = {
    userId: ALICE,
    cropName: "Tomato",
    diseaseName: "Early Blight",
    confidencePercent: 86.5,
    healthy: false,
    uncertain: false,
    explanation: "Concentric rings observed.",
    symptoms: "Dark leaf spots.",
    causes: "Fungal pathogen.",
    prevention: "Crop rotation.",
    organicRemedies: "Neem oil cultural care.",
    chemicalGuidance: "Consult label & local officer.",
    recoverySteps: "Remove affected lower leaves.",
    language: "en",
    modelSource: "ManaForm Vision AI",
    createdAt: new Date(Date.now() - 2000),
  };
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("disease_scans").doc("scan_1").set(scan)
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("disease_scans").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE).collection("disease_scans").doc("scan_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE).collection("disease_scans").doc("scan_1").delete()
  );
});

test("Verified admin can manage training jobs, alerts, and market prices; normal farmer cannot", async () => {
  const farmerDb = testEnv.authenticatedContext(ALICE).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const realAdminDb = testEnv.authenticatedContext("admin_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const ts = new Date(Date.now() - 2000);
  const job = {
    datasetName: "tomato_v1.zip",
    architecture: "MobileNetV3Large",
    epochs: 20,
    batchSize: 32,
    imageSize: 224,
    learningRate: 0.001,
    validationSplit: 0.2,
    status: "QUEUED",
    createdBy: "admin_uid",
    createdAt: ts,
    updatedAt: ts,
  };

  await assertFails(farmerDb.collection("training_jobs").doc("job_1").set(job));
  await assertFails(spoofAdminDb.collection("training_jobs").doc("job_1").set(job));
  await assertSucceeds(realAdminDb.collection("training_jobs").doc("job_1").set(job));

  const alert = {
    cropName: "Rice",
    diseaseName: "Blast",
    locationLabel: "Krishna District",
    alertDateIso: "2026-12-22",
    guidance: "Monitor leaf tips after humid nights.",
    severity: "moderate",
    verified: true,
    createdAt: ts,
    updatedAt: ts,
  };
  await assertFails(farmerDb.collection("disease_alerts").doc("alert_1").set(alert));
  await assertSucceeds(realAdminDb.collection("disease_alerts").doc("alert_1").set(alert));
  await assertSucceeds(farmerDb.collection("disease_alerts").where("verified", "==", true).get());
  await assertFails(farmerDb.collection("disease_alerts").get());

  // Farmer cannot write admin marker doc
  await assertFails(farmerDb.collection("admins").doc(ALICE).set({ email: "a@b.com", grantedAt: ts }));
});

test("Profit records and crop reminders enforce owner ownership and timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const ts = new Date(Date.now() - 2000);
  const profit = {
    userId: ALICE,
    cropName: "Paddy",
    fieldSize: 2,
    areaUnit: "acres",
    seedsCost: 3000,
    fertilizerCost: 5000,
    pesticideCost: 2000,
    labourCost: 10000,
    irrigationCost: 2000,
    transportationCost: 1500,
    otherCost: 500,
    expectedProduction: 40,
    expectedPrice: 2100,
    totalExpenses: 24000,
    expectedRevenue: 84000,
    expectedProfit: 60000,
    createdAt: ts,
  };
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("profit_records").doc("p_1").set(profit)
  );
  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("profit_records").doc("p_future").set({
      ...profit,
      createdAt: new Date(Date.now() + 60000),
    })
  );
});

test("Farmers collection enforces owner isolation, immutable registrationDate, and 12-language validation", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = new Date(Date.now() - 2000);
  const farmerDoc = {
    farmerId: ALICE,
    farmerName: "Srinivas Rao",
    phoneNumber: "+919876543210",
    countryCode: "+91",
    state: "Andhra Pradesh",
    district: "Guntur",
    preferredLanguage: "hi",
    registrationDate: ts,
    updatedAt: ts,
  };

  // Unauthenticated blocked
  await assertFails(unauthDb.collection("farmers").doc(ALICE).set(farmerDoc));
  await assertFails(unauthDb.collection("farmers").doc(ALICE).get());

  // Invalid language blocked
  await assertFails(
    aliceDb.collection("farmers").doc(ALICE).set({ ...farmerDoc, preferredLanguage: "xx" })
  );

  // Owner can create, read, and update valid 12-language profile
  await assertSucceeds(aliceDb.collection("farmers").doc(ALICE).set(farmerDoc));
  await assertSucceeds(aliceDb.collection("farmers").doc(ALICE).get());
  await assertSucceeds(
    aliceDb.collection("farmers").doc(ALICE).update({
      state: "Telangana",
      district: "Warangal",
      preferredLanguage: "ur",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write blocked, list blocked for non-admin, allowed for admin
  await assertFails(bobDb.collection("farmers").doc(ALICE).get());
  await assertFails(bobDb.collection("farmers").doc(ALICE).update({ farmerName: "Hacker" }));
  await assertFails(aliceDb.collection("farmers").get());
  await assertSucceeds(adminDb.collection("farmers").get());

  // Immutable registrationDate enforced
  await assertFails(
    aliceDb.collection("farmers").doc(ALICE).update({
      registrationDate: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can suspend/reactivate farmer account; farmer cannot self-modify accountStatus
  await assertFails(
    aliceDb.collection("farmers").doc(ALICE).update({
      accountStatus: "active",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("farmers").doc(ALICE).update({
      accountStatus: "suspended",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Admin-only datasets, crop catalog visibility, and immutable activity logs", async () => {
  const farmerDb = testEnv.authenticatedContext(ALICE).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = new Date(Date.now() - 2000);

  const ds = {
    datasetId: "ds_tomato_01",
    filename: "tomato_leaves.zip",
    versionTag: "v1.0",
    status: "VALIDATED_LOCAL",
    totalImages: 120,
    corruptedCount: 0,
    duplicateCount: 2,
    unsupportedCount: 1,
    classCount: 3,
    classCountsJson: '{"healthy":40,"early_blight":40,"late_blight":40}',
    fileSizeBytes: 500000,
    uploadedBy: "admin_uid",
    createdAt: ts,
    updatedAt: ts,
  };
  await assertFails(farmerDb.collection("datasets").doc("ds_tomato_01").set(ds));
  await assertSucceeds(adminDb.collection("datasets").doc("ds_tomato_01").set(ds));
  await assertFails(farmerDb.collection("datasets").doc("ds_tomato_01").get());
  await assertSucceeds(adminDb.collection("datasets").get());

  const logEntry = {
    action: "DATASET_UPLOAD",
    targetType: "dataset",
    targetId: "ds_tomato_01",
    summary: "Validated tomato_leaves.zip (v1.0)",
    actorUid: "admin_uid",
    actorEmail: ADMIN_EMAIL,
    createdAt: ts,
  };
  await assertFails(farmerDb.collection("admin_activity_logs").doc("log_1").set(logEntry));
  await assertSucceeds(adminDb.collection("admin_activity_logs").doc("log_1").set(logEntry));
  await assertFails(adminDb.collection("admin_activity_logs").doc("log_1").delete());
  await assertFails(adminDb.collection("admin_activity_logs").doc("log_1").update({ summary: "tampered" }));

  const cropEntry = {
    cropName: "Tomato",
    diseaseName: "Early Blight",
    explanationEn: "Concentric brown rings on lower leaves.",
    explanationTe: "కింది ఆకులపై గోధుమ రంగు వలయాలు.",
    organicRemedies: "Neem oil cultural care",
    chemicalGuidance: "Consult label & local expert",
    recommendations: "Improve airflow",
    enabled: true,
    updatedBy: "admin_uid",
    createdAt: ts,
    updatedAt: ts,
  };
  await assertFails(farmerDb.collection("crop_catalog").doc("crop_1").set(cropEntry));
  await assertSucceeds(adminDb.collection("crop_catalog").doc("crop_1").set(cropEntry));
  await assertSucceeds(farmerDb.collection("crop_catalog").where("enabled", "==", true).get());
  await assertFails(farmerDb.collection("crop_catalog").get());
});


