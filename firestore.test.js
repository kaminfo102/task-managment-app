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
