const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write user profiles, tasks, or goals", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hacker",
      avatarColorIndex: 0,
      language: "FA",
      themeMode: "LIGHT",
      accentPalette: "MINT",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("goals").get()
  );
});

test("Owner can create, update, and list private profile, tasks, and goals matching Kotlin schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Create profile (optional fields filtered out when empty/null)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "کامیل",
      email: "kamil@example.com",
      avatarColorIndex: 2,
      language: "FA",
      themeMode: "DARK",
      accentPalette: "INDIGO",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update on profile succeeds while keeping createdAt & userId immutable
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "کامیل میرزائی",
      roleTitle: "Mobile Engineer",
      updatedAt: updated,
    })
  );

  // Create task (NO @DocumentId 'id' field written)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_1")
      .set({
        userId: ALICE_UID,
        title: "تکمیل همگام‌سازی ابری",
        description: "ارسال تغییرات به Firestore",
        status: "IN_PROGRESS",
        priority: "HIGH",
        dueEpochDay: 20400,
        dueTimeMinutes: 540,
        estimatedMinutes: 45,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Status-only partial update action succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("task_1")
      .update({
        status: "COMPLETED",
        updatedAt: updated,
      })
  );

  // Subcollection list succeeds (even before or after docs exist)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );

  // Create & update goal
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("goals")
      .doc("goal_1")
      .set({
        userId: ALICE_UID,
        title: "تناسب اندام",
        description: "تمرین سه‌بار در هفته",
        category: "سلامت",
        progressMode: "MILESTONES",
        manualProgress: 0.25,
        createdAt: created,
        updatedAt: created,
      })
  );
});

test("Security rules block cross-user reads/writes, ghost fields, future timestamps, and immutable mutations", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      avatarColorIndex: 0,
      language: "EN",
      themeMode: "LIGHT",
      accentPalette: "MINT",
      createdAt: created,
      updatedAt: created,
    });
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("tasks")
      .doc("bob_t1")
      .set({
        userId: BOB_UID,
        title: "Bob Private Task",
        description: "",
        status: "ACTIVE",
        priority: "MEDIUM",
        createdAt: created,
        updatedAt: created,
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Cross-user isolation
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("tasks").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("tasks")
      .doc("bob_t1")
      .update({ status: "COMPLETED", updatedAt: new Date(Date.now() - 1000) })
  );

  // Reject ghost field ("id" or "isAdmin") on create (Shadow Update Test)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("ghost_task")
      .set({
        id: "ghost_task",
        userId: ALICE_UID,
        title: "Invalid with id key",
        description: "",
        status: "ACTIVE",
        priority: "LOW",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject future tampered timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("goals")
      .doc("future_goal")
      .set({
        userId: ALICE_UID,
        title: "Future",
        description: "",
        category: "",
        progressMode: "MANUAL",
        manualProgress: 0.0,
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );

  // Reject invalid status enum or invalid priority
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("bad_status")
      .set({
        userId: ALICE_UID,
        title: "Bad status",
        description: "",
        status: "HACKED",
        priority: "LOW",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject createdAt mutation on update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("valid_t")
      .set({
        userId: ALICE_UID,
        title: "Original",
        description: "",
        status: "ACTIVE",
        priority: "LOW",
        createdAt: created,
        updatedAt: created,
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .doc("valid_t")
      .update({
        createdAt: new Date(Date.now() - 500),
        updatedAt: new Date(Date.now() - 500),
      })
  );
});

test("RemoteAppConfig (/app_config/settings): only verified admin writes; client can get settings only; spoof & ghost writes blocked", async () => {
  const adminEmail = "mirzae.uast@gmail.com";
  const now = new Date(Date.now() - 1000);
  const validConfig = {
    googleSignInEnabled: true,
    phoneOtpEnabled: true,
    smsTemplateId: 759122,
    smsTemplateName: "ksmk-otp",
    smsOtpParamName: "Code",
    smsOtpLength: 6,
    smsOtpExpirySeconds: 180,
    smsResendCooldownSeconds: 60,
    smsMaxAttempts: 5,
    smsGatewayUrl: "https://api.sms.ir/v1/send/verify",
    smsDisabledMessage: "",
    cloudSyncEnabled: true,
    driveBackupEnabled: true,
    maintenanceMode: false,
    announcementText: "نسخه جدید روزچین منتشر شد!",
    minVersionCode: 3,
    updatedBy: adminEmail,
    updatedAt: now,
  };

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const regularUserDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: adminEmail, email_verified: false })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext("admin_uid", { email: adminEmail, email_verified: true })
    .firestore();

  // Unauthenticated / non-admin / unverified-admin writes fail
  await assertFails(unauthDb.collection("app_config").doc("settings").set(validConfig));
  await assertFails(regularUserDb.collection("app_config").doc("settings").set(validConfig));
  await assertFails(spoofedAdminDb.collection("app_config").doc("settings").set(validConfig));

  // Unauthenticated & regular user cannot list collection or read arbitrary docs
  await assertFails(unauthDb.collection("app_config").get());
  await assertFails(regularUserDb.collection("app_config").get());
  await assertFails(regularUserDb.collection("app_config").doc("other_doc").get());

  // Verified admin creates /app_config/settings
  await assertSucceeds(adminDb.collection("app_config").doc("settings").set(validConfig));
  await assertSucceeds(adminDb.collection("app_config").get());

  // Clients (signed-in or unauthenticated before login) can read public non-secret /app_config/settings
  await assertSucceeds(unauthDb.collection("app_config").doc("settings").get());
  await assertSucceeds(regularUserDb.collection("app_config").doc("settings").get());

  // Verified admin partial update succeeds (including expanded SMS settings)
  await assertSucceeds(
    adminDb.collection("app_config").doc("settings").update({
      phoneOtpEnabled: false,
      smsTemplateId: 880111,
      smsOtpLength: 5,
      smsOtpExpirySeconds: 240,
      smsResendCooldownSeconds: 90,
      smsMaxAttempts: 3,
      smsDisabledMessage: "سرویس پیامک در حال بروزرسانی است",
      updatedBy: adminEmail,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Regular user cannot update settings
  await assertFails(
    regularUserDb.collection("app_config").doc("settings").update({
      maintenanceMode: true,
      updatedBy: "alice@example.com",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin rejects ghost fields, negative smsTemplateId, out-of-bounds OTP length, insecure http:// gateway, and delete
  await assertFails(
    adminDb.collection("app_config").doc("settings").update({
      smsIrApiKeySecret: "must_never_be_stored",
      updatedBy: adminEmail,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    adminDb.collection("app_config").doc("settings").update({
      smsTemplateId: 0,
      updatedBy: adminEmail,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    adminDb.collection("app_config").doc("settings").update({
      smsOtpLength: 2,
      updatedBy: adminEmail,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    adminDb.collection("app_config").doc("settings").update({
      smsGatewayUrl: "http://api.sms.ir/v1/send/verify",
      updatedBy: adminEmail,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(adminDb.collection("app_config").doc("settings").delete());
});

