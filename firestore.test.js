const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_chess_01";
const BOB_UID = "bob_chess_02";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function validProfilePayload(now) {
  return {
    displayName: "أحمد الشطرنجي",
    puzzleRating: 1200,
    puzzlesSolvedCount: 0,
    puzzleStreak: 0,
    gamesPlayed: 0,
    gamesWon: 0,
    preferredBoardTheme: "WALNUT",
    createdAt: now,
    updatedAt: now,
  };
}

function validGamePayload(now, result = "IN_PROGRESS") {
  return {
    title: "الافتتاح الإيطالي ضد المستوى 3",
    whitePlayer: "أحمد",
    blackPlayer: "Stockfish (نادي)",
    result,
    difficultyLevel: 3,
    pgnMoves: ["e4", "e5", "Nf3", "Nc6", "Bc4"],
    finalFen: "r1bqkbnr/pppp1ppp/2n5/4p3/2B1P3/5N2/PPPP1PPP/RNBQK2R b KQkq - 3 3",
    notes: "وضعية قوية للوسط",
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users cannot read or write any chess user data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(now)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("saved_games").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("puzzle_progress").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("bookmarked_openings").get());
});

test("UserProfile: owner create, partial update, shadow field & future timestamp rejection, cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(created))
  );

  // Partial update of rating and theme succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      puzzleRating: 1245,
      puzzlesSolvedCount: 3,
      puzzleStreak: 3,
      preferredBoardTheme: "EMERALD",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shadow field injection fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Immutable createdAt tampering fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      puzzleRating: 1260,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Invalid theme enum fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredBoardTheme: "NEON_PINK",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ puzzleRating: 500, updatedAt: new Date(Date.now() - 500) }));
  // Listing top-level users collection denied
  await assertFails(aliceDb.collection("users").get());
});

test("SavedGames: owner create, list, continue in-progress, terminal-state lock on finished game, cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Owner can list empty subcollection
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("saved_games").get());

  // Create in-progress game (mirroring Kotlin payload without `id` field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_games").doc("game_1").set(validGamePayload(created, "IN_PROGRESS"))
  );

  // Reject payload containing `@DocumentId` 'id' field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_games").doc("game_bad").set({
      id: "game_bad",
      ...validGamePayload(created, "IN_PROGRESS"),
    })
  );

  // Transition IN_PROGRESS -> WHITE_WIN succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_games").doc("game_1").update({
      result: "WHITE_WIN",
      pgnMoves: ["e4", "e5", "Qh5", "Nc6", "Bc4", "Nf6", "Qxf7#"],
      finalFen: "r1bqkb1r/pppp1Qpp/2n2n2/4p3/2B1P3/8/PPPP1PPP/RNB1K1NR b KQkq - 0 4",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Annotating finished game notes/title succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_games").doc("game_1").update({
      notes: "مات نابليون الكلاسيكية",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state locking: cannot alter finished game's result or moves
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_games").doc("game_1").update({
      result: "DRAW",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saved_games").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saved_games").doc("game_1").delete());

  // Owner can delete own game
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("saved_games").doc("game_1").delete());
});

test("PuzzleProgress & BookmarkedOpenings: owner CRUD & validation bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Puzzle progress create & update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("puzzle_progress").doc("puz_001").set({
      puzzleId: "puz_001",
      solved: false,
      attempts: 1,
      bestTimeSeconds: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("puzzle_progress").doc("puz_001").update({
      solved: true,
      attempts: 2,
      bestTimeSeconds: 18,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Mismatched puzzleId rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("puzzle_progress").doc("puz_002").set({
      puzzleId: "puz_999",
      solved: true,
      attempts: 1,
      bestTimeSeconds: 10,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bookmarked openings create, update note, list, delete
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarked_openings").doc("sicilian_b20").set({
      ecoCode: "B20",
      openingName: "الدفاع الصقلي",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarked_openings").doc("sicilian_b20").update({
      personalNote: "أفضل رد ضد 1.e4 للهجوم المضاد",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("bookmarked_openings").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bookmarked_openings").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("bookmarked_openings").doc("sicilian_b20").delete());
});

test("MatchRooms: create, join, turn-enforced moves, outsider denial, and terminal lock", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_outsider_03").firestore();
  const roomCode = "DZ7K9P";
  const initialFen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";
  const created = new Date(Date.now() - 10000);

  // Listing match_rooms is strictly forbidden
  await assertFails(aliceDb.collection("match_rooms").get());
  await assertFails(unauthDb.collection("match_rooms").doc(roomCode).get());

  // Host (Alice) creates WAITING room
  await assertSucceeds(
    aliceDb.collection("match_rooms").doc(roomCode).set({
      roomCode,
      hostUid: ALICE_UID,
      hostName: "أحمد",
      status: "WAITING",
      currentFen: initialFen,
      pgnMoves: [],
      uciMoves: [],
      turnColor: "WHITE",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Host cannot self-join as guest
  await assertFails(
    aliceDb.collection("match_rooms").doc(roomCode).update({
      guestUid: ALICE_UID,
      guestName: "أحمد",
      status: "PLAYING",
      updatedAt: new Date(Date.now() - 8000),
    })
  );

  // Friend (Bob) reads WAITING room by exact code and joins as Black
  await assertSucceeds(bobDb.collection("match_rooms").doc(roomCode).get());
  await assertSucceeds(
    bobDb.collection("match_rooms").doc(roomCode).update({
      guestUid: BOB_UID,
      guestName: "يوسف",
      status: "PLAYING",
      updatedAt: new Date(Date.now() - 7000),
    })
  );

  // Outsider (Charlie) CANNOT read or hijack an active PLAYING room
  await assertFails(charlieDb.collection("match_rooms").doc(roomCode).get());
  await assertFails(
    charlieDb.collection("match_rooms").doc(roomCode).update({
      guestUid: "charlie_outsider_03",
      guestName: "دخيل",
      updatedAt: new Date(Date.now() - 6000),
    })
  );

  // Black (Bob) CANNOT move on White's turn
  await assertFails(
    bobDb.collection("match_rooms").doc(roomCode).update({
      currentFen: "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1",
      pgnMoves: ["e4"],
      uciMoves: ["e2e4"],
      lastMoveUci: "e2e4",
      turnColor: "BLACK",
      status: "PLAYING",
      updatedAt: new Date(Date.now() - 5000),
    })
  );

  // White (Alice) plays 1. e4 cleanly
  await assertSucceeds(
    aliceDb.collection("match_rooms").doc(roomCode).update({
      currentFen: "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1",
      pgnMoves: ["e4"],
      uciMoves: ["e2e4"],
      lastMoveUci: "e2e4",
      turnColor: "BLACK",
      status: "PLAYING",
      updatedAt: new Date(Date.now() - 4000),
    })
  );

  // Black (Bob) replies 1... e5 cleanly
  await assertSucceeds(
    bobDb.collection("match_rooms").doc(roomCode).update({
      currentFen: "rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq e6 0 2",
      pgnMoves: ["e4", "e5"],
      uciMoves: ["e2e4", "e7e5"],
      lastMoveUci: "e7e5",
      turnColor: "WHITE",
      status: "PLAYING",
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Bob resigns -> WHITE_WIN
  await assertSucceeds(
    bobDb.collection("match_rooms").doc(roomCode).update({
      status: "WHITE_WIN",
      winnerUid: ALICE_UID,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Terminal lock: no further moves or status changes allowed after game ends
  await assertFails(
    aliceDb.collection("match_rooms").doc(roomCode).update({
      status: "DRAW",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
