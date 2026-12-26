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

test("Unauthenticated user cannot read or write leaderboard or user progress", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);

  await assertFails(
    unauthDb.collection("leaderboard").where("score", ">=", 0).orderBy("score", "desc").get()
  );
  await assertFails(unauthDb.collection("leaderboard").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Guest",
      score: 1000,
      level: 2,
      lines: 10,
      maxCombo: 2,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("Authenticated owner can create, update higher score, and query leaderboard", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Create aligned with Kotlin repository payload (no @DocumentId `id` key)
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      score: 14680,
      level: 8,
      lines: 42,
      maxCombo: 4,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Update with higher score succeeds
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      displayName: "Alice Pro",
      score: 50600,
      level: 24,
      lines: 118,
      maxCombo: 7,
      updatedAt: updated,
    })
  );

  // Lower score update is rejected
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      score: 100,
      updatedAt: updated,
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Extra ghost field or @DocumentId `id` rejected
  await assertFails(
    bobDb.collection("leaderboard").doc(BOB_UID).set({
      id: BOB_UID,
      userId: BOB_UID,
      displayName: "Bob",
      score: 9000,
      level: 5,
      lines: 20,
      maxCombo: 2,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Signed-in Bob can read filtered leaderboard list (mirrors Kotlin query)
  await assertSucceeds(
    bobDb
      .collection("leaderboard")
      .where("score", ">=", 0)
      .orderBy("score", "desc")
      .limit(50)
      .get()
  );

  // Cross-user write rejected
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({
      score: 99999,
      updatedAt: updated,
    })
  );
  await assertFails(bobDb.collection("leaderboard").doc(ALICE_UID).delete());
});

test("Leaderboard enforces level 1..99 and rejects future timestamps or PII fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const future = new Date(Date.now() + 60000);

  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      score: 1000,
      level: 100,
      lines: 10,
      maxCombo: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      score: 1000,
      level: 5,
      lines: 10,
      maxCombo: 1,
      createdAt: future,
      updatedAt: future,
    })
  );

  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      score: 1000,
      level: 5,
      lines: 10,
      maxCombo: 1,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("User progress document is strictly owner-isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      bestScore: 12000,
      highestLevel: 7,
      totalLines: 30,
      totalGames: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      bestScore: 99999,
      updatedAt: updated,
    })
  );
});
