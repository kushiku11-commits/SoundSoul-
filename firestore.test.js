const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_founder_123";
const BOB_UID = "bob_other_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validExperimentPayload(uid, timestamp = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    code: "#001",
    title: "Джаз vs Инди в Алматы",
    rubric: "EXPERIMENT",
    platform: "THREADS",
    spotifyTasteMatch: 84,
    genreSimilarity: 80,
    artistOverlap: 85,
    listeningMood: 90,
    newMusicAffinity: 75,
    eraPreference: 80,
    tempoPreference: 85,
    discoveryBehavior: 90,
    computedMatchScore: 84,
    sharedArtistsCount: 17,
    unexpectedMatch: "Radiohead — Weird Fishes",
    recommendedTrack: "Молчат Дома — Судно",
    notes: "Высокая вовлеченность в Threads",
    views: 1200,
    likes: 85,
    comments: 21,
    participants: 4,
    blendsCompleted: 3,
    shares: 7,
    newFollowers: 31,
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validPostPayload(uid, timestamp = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    title: "Эксперимент #001: 84% совпадения",
    body: "Два незнакомца объединили вкусы в Spotify Blend. Смогли бы вы угадать их жанры?",
    rubric: "EXPERIMENT",
    platform: "THREADS",
    status: "DRAFT",
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validPlanPayload(uid, planType = "WEEKLY", timestamp = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    planType,
    completedKeys: ["mon_research", "tue_ideas"],
    targetRevenueKzt: 250000,
    activeStage: 1,
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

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

test("Unauthenticated users cannot read or write any user collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("experiments").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("experiments")
      .doc("exp_1")
      .set(validExperimentPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("posts")
      .doc("post_1")
      .set(validPostPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("plans")
      .doc("weekly")
      .set(validPlanPayload(ALICE_UID))
  );
});

test("Owner can list empty subcollections, create, update, and delete experiments", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("experiments");

  // Empty collection list query (mirrors Kotlin repository)
  await assertSucceeds(col.get());

  // Create
  const created = new Date(Date.now() - 10000);
  await assertSucceeds(col.doc("exp_001").set(validExperimentPayload(ALICE_UID, created)));

  // Partial update of funnel metrics (preserving createdAt)
  await assertSucceeds(
    col.doc("exp_001").update({
      views: 4800,
      participants: 17,
      blendsCompleted: 14,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    col.doc("exp_001").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost/extra field (Shadow Update test)
  await assertFails(
    col.doc("exp_001").update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject out-of-range score
  await assertFails(
    col.doc("exp_001").update({
      computedMatchScore: 150,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    col.doc("exp_002").set(validExperimentPayload(ALICE_UID, new Date(Date.now() + 60000)))
  );

  // Reject redundant @DocumentId `id` field
  await assertFails(
    col.doc("exp_003").set({
      ...validExperimentPayload(ALICE_UID),
      id: "exp_003",
    })
  );

  // Delete
  await assertSucceeds(col.doc("exp_001").delete());
});

test("Owner can create, update, list, and delete content posts and growth plans", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const postsCol = aliceDb.collection("users").doc(ALICE_UID).collection("posts");
  const plansCol = aliceDb.collection("users").doc(ALICE_UID).collection("plans");

  await assertSucceeds(postsCol.get());
  await assertSucceeds(plansCol.get());

  await assertSucceeds(postsCol.doc("post_1").set(validPostPayload(ALICE_UID)));
  await assertSucceeds(
    postsCol.doc("post_1").update({
      status: "PUBLISHED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    postsCol.doc("post_1").update({
      status: "INVALID_STATUS",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(plansCol.doc("weekly").set(validPlanPayload(ALICE_UID, "WEEKLY")));
  await assertSucceeds(
    plansCol.doc("weekly").update({
      completedKeys: ["mon_research", "tue_ideas", "wed_publish"],
      activeStage: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject mutating planType on update
  await assertFails(
    plansCol.doc("weekly").update({
      planType: "ROADMAP",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation: Bob cannot read, write, update, or delete Alice's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("experiments")
      .doc("exp_1")
      .set(validExperimentPayload(ALICE_UID));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("posts")
      .doc("post_1")
      .set(validPostPayload(ALICE_UID));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("plans")
      .doc("weekly")
      .set(validPlanPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("experiments").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("experiments").doc("exp_1").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("experiments")
      .doc("exp_1")
      .update({ views: 99999, updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_1").delete()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("plans").doc("weekly").get()
  );
});
