const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_01";
const BOB_UID = "bob_uid_02";
const CAROL_UID = "carol_uid_03";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function makeUserPayload(uid, overrides = {}) {
  const now = pastTime();
  return {
    userId: uid,
    displayName: "صياد الليزر",
    rankName: "مبتدئ",
    xp: 0,
    level: 1,
    coins: 250,
    wins: 0,
    losses: 0,
    kills: 0,
    soloBestWave: 0,
    primaryWeaponId: "viper",
    secondaryWeaponId: "hornet",
    selectedPowerUp: "cooldown",
    ownedWeapons: ["viper", "hornet"],
    dailyClaimDay: 0,
    lootBoxesCommon: 1,
    lootBoxesRare: 0,
    lootBoxesEpic: 0,
    lootBoxesLegendary: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function makeRoomPayload(hostUid, mode = "ffa", overrides = {}) {
  const now = pastTime();
  const maxPlayers = mode === "teams" ? 6 : 4;
  return {
    hostUid,
    mode,
    status: "waiting",
    maxPlayers,
    memberUids: [hostUid],
    playerNames: { [hostUid]: "القائد" },
    playerTeams: { [hostUid]: mode === "teams" ? "alpha" : "ffa" },
    playerWeapons: { [hostUid]: "viper" },
    playerScores: { [hostUid]: 0 },
    playerHp: { [hostUid]: 100 },
    playerKills: { [hostUid]: 0 },
    winnerUid: "",
    winnerTeam: "",
    createdAt: now,
    updatedAt: now,
    ...overrides,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are denied all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("leaderboard").limit(20).get());
  await assertFails(db.collection("rooms").doc("ABCD").get());
  await assertFails(db.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID)));
});

test("User profile: owner CRUD, cross-user isolation, and schema bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID))
  );

  // Reject ghost field / @DocumentId id leak
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...makeUserPayload(BOB_UID),
      id: BOB_UID,
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ coins: 99999 })
  );

  // Partial update by owner succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 500,
      xp: 120,
      updatedAt: pastTime(1000),
    })
  );

  // Immutable createdAt change rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastTime(100),
      updatedAt: pastTime(100),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 600,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Invalid weapon ID rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      primaryWeaponId: "bazooka_hack",
      updatedAt: pastTime(500),
    })
  );
});

test("Weapons & Match history subcollections are owner-isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("weapons").doc("viper").set({
      weaponId: "viper",
      upgradeLevel: 2,
      scopeId: "red_dot",
      muzzleId: "suppressor",
      laserId: "cyan_dot",
      skinId: "cyan_pulse",
      updatedAt: pastTime(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("weapons").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("weapons").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("match_1").set({
      userId: ALICE_UID,
      mode: "solo",
      result: "completed",
      kills: 14,
      score: 1800,
      waveReached: 4,
      xpEarned: 240,
      coinsEarned: 150,
      weaponUsed: "viper",
      roomCode: "",
      createdAt: pastTime(),
    })
  );

  // Match logs are immutable
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("match_1").update({
      score: 99999,
    })
  );
});

test("Leaderboard: authenticated capped list allowed, owner-only writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "صقر الليزر",
      rankName: "قناص",
      score: 3200,
      wins: 9,
      kills: 42,
      soloBestWave: 6,
      level: 5,
      favoriteWeapon: "viper",
      updatedAt: pastTime(),
    })
  );

  // Capped query matches Kotlin repository
  await assertSucceeds(
    bobDb.collection("leaderboard").orderBy("score", "desc").limit(50).get()
  );

  // Unbounded list rejected
  await assertFails(bobDb.collection("leaderboard").get());

  // Cross-user overwrite rejected
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({ score: 0, updatedAt: pastTime(500) })
  );
});

test("Rooms: create, join, start, combat update, terminal finish lock, and query filter", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  // Invalid room code rejected
  await assertFails(aliceDb.collection("rooms").doc("abc1").set(makeRoomPayload(ALICE_UID)));

  // Create valid 4-char uppercase room
  await assertSucceeds(
    aliceDb.collection("rooms").doc("A7K9").set(makeRoomPayload(ALICE_UID, "ffa"))
  );

  // Filtered memberUids query succeeds; unfiltered list fails
  await assertSucceeds(
    aliceDb.collection("rooms").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("rooms").get());

  // Bob joins waiting room
  await assertSucceeds(
    bobDb.collection("rooms").doc("A7K9").update({
      memberUids: [ALICE_UID, BOB_UID],
      [`playerNames.${BOB_UID}`]: "برق",
      [`playerTeams.${BOB_UID}`]: "ffa",
      [`playerWeapons.${BOB_UID}`]: "hornet",
      [`playerScores.${BOB_UID}`]: 0,
      [`playerHp.${BOB_UID}`]: 100,
      [`playerKills.${BOB_UID}`]: 0,
      updatedAt: pastTime(3000),
    })
  );

  // Non-host cannot start match
  await assertFails(
    bobDb.collection("rooms").doc("A7K9").update({
      status: "playing",
      updatedAt: pastTime(2500),
    })
  );

  // Host starts match
  await assertSucceeds(
    aliceDb.collection("rooms").doc("A7K9").update({
      status: "playing",
      updatedAt: pastTime(2000),
    })
  );

  // Outsider Carol cannot modify playing room
  await assertFails(
    carolDb.collection("rooms").doc("A7K9").update({
      [`playerHp.${ALICE_UID}`]: 0,
      updatedAt: pastTime(1500),
    })
  );

  // Combat update by participant succeeds
  await assertSucceeds(
    aliceDb.collection("rooms").doc("A7K9").update({
      [`playerHp.${BOB_UID}`]: 60,
      [`playerScores.${ALICE_UID}`]: 100,
      updatedAt: pastTime(1000),
    })
  );

  // Finish match locks status
  await assertSucceeds(
    aliceDb.collection("rooms").doc("A7K9").update({
      status: "finished",
      winnerUid: ALICE_UID,
      winnerTeam: "",
      [`playerKills.${ALICE_UID}`]: 1,
      updatedAt: pastTime(500),
    })
  );

  // Terminal state locking: no updates after finished
  await assertFails(
    bobDb.collection("rooms").doc("A7K9").update({
      [`playerScores.${BOB_UID}`]: 9999,
      updatedAt: pastTime(100),
    })
  );
});
