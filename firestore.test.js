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

function validProfilePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    displayName: "Alice",
    rating: 850,
    puzzleRating: 900,
    gamesPlayed: 4,
    gamesWon: 2,
    puzzlesSolved: 7,
    lessonsCompleted: 2,
    streakDays: 3,
    dailyChallengeSolvedDate: "",
    preferredBoardTheme: "emerald",
    coachVoiceEnabled: true,
    completedLessonIds: ["lesson_center"],
    solvedPuzzleIds: ["puzzle_daily_1"],
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validGamePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    opponentName: "ChessMate Club Bot",
    mode: "ai",
    result: "in_progress",
    fen: "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1",
    pgnMoves: ["e4"],
    moveCount: 1,
    playerColor: "white",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validCoachMessagePayload(uid, overrides = {}) {
  return {
    userId: uid,
    role: "user",
    content: "How should I develop my knights in the opening?",
    contextFen: "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1",
    createdAt: new Date(Date.now() - 1000),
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("games").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("coachMessages").get()
  );
});

test("Owner can create, read, and partially update UserProfile; invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(profileRef.get());

  // Cannot list root users collection
  await assertFails(aliceDb.collection("users").get());

  // Valid preference update
  await assertSucceeds(
    profileRef.update({
      preferredBoardTheme: "walnut",
      coachVoiceEnabled: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Valid progress update
  await assertSucceeds(
    profileRef.update({
      puzzlesSolved: 8,
      puzzleRating: 915,
      solvedPuzzleIds: ["puzzle_daily_1", "puzzle_fork_1"],
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    profileRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject invalid gamesWon > gamesPlayed
  await assertFails(
    profileRef.update({
      gamesWon: 99,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject @DocumentId id field injection on create
  await assertFails(
    aliceDb.collection("users").doc("extra_profile").set(
      validProfilePayload("extra_profile", { id: "extra_profile" })
    )
  );

  // Reject future timestamp
  await assertFails(
    profileRef.update({
      preferredBoardTheme: "slate",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation: Bob cannot read or modify Alice's profile, games, or coach messages", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("games")
      .doc("game_1")
      .set(validGamePayload(ALICE_UID));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("coachMessages")
      .doc("msg_1")
      .set(validCoachMessagePayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("games").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("coachMessages").get()
  );
});

test("SavedGame lifecycle: create, list, update while in_progress, terminal lock once finished", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const gamesCol = aliceDb.collection("users").doc(ALICE_UID).collection("games");
  const gameRef = gamesCol.doc("game_abc");

  await assertSucceeds(gameRef.set(validGamePayload(ALICE_UID)));
  await assertSucceeds(gamesCol.orderBy("updatedAt", "desc").get());

  // Update while in_progress
  await assertSucceeds(
    gameRef.update({
      fen: "rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq e6 0 2",
      pgnMoves: ["e4", "e5"],
      moveCount: 2,
      result: "white_win",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Terminal state locking: once white_win, further updates must fail
  await assertFails(
    gameRef.update({
      result: "draw",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("CoachMessage lifecycle: create and list allowed; update rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const msgCol = aliceDb.collection("users").doc(ALICE_UID).collection("coachMessages");
  const msgRef = msgCol.doc("msg_001");

  await assertSucceeds(msgRef.set(validCoachMessagePayload(ALICE_UID)));
  await assertSucceeds(msgCol.orderBy("createdAt", "asc").get());
  await assertFails(msgRef.update({ content: "Edited" }));
});
