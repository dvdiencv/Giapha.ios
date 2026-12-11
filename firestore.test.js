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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function pastDate() {
  return new Date(Date.now() - 2000);
}

test("Unauthenticated users are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("public_profiles").where("showOnLeaderboard", "==", true).get());
  await assertFails(unauth.collection("rooms").where("visibility", "==", "public").get());
  await assertFails(
    unauth.collection("public_profiles").doc(ALICE_UID).set({ userId: ALICE_UID })
  );
});

test("Private user account PII isolation and partial update parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      language: "vi",
      notificationsEnabled: true,
      lastDailyClaimDate: "",
      dailyMissionsDate: "2026-12-07",
      dailyGamesPlayed: 0,
      dailyWins: 0,
      dailyChatsSent: 0,
      claimedMissionIds: [],
      claimedEventIds: [],
      trackedRankIdx: 0,
      minorRankUpsEarned: 0,
      majorRankUpsEarned: 0,
      minorRankUpsClaimed: 0,
      majorRankUpsClaimed: 0,
      claimedRankMissionIds: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot read or modify Alice's private PII document
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ language: "en" }));

  // Alice can update language, daily mission counters, and rank-up tracking
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "en",
      dailyGamesPlayed: 1,
      trackedRankIdx: 3,
      minorRankUpsEarned: 2,
      majorRankUpsEarned: 1,
      minorRankUpsClaimed: 1,
      majorRankUpsClaimed: 0,
      claimedRankMissionIds: ["rank_up_bronze_2"],
      updatedAt: pastDate(),
    })
  );

  // Reject negative rank-up tracking values and malformed claimedRankMissionIds
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      trackedRankIdx: -1,
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      claimedRankMissionIds: [123],
      updatedAt: pastDate(),
    })
  );

  // Reject ghost fields and createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: pastDate(),
    })
  );
});

test("Public profiles: leaderboard query alignment & owner-only write", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Minh Tiến Lên",
      avatarId: "lac_hong",
      frameId: "jade_classic",
      titleId: "tan_thu",
      points: 100,
      weeklyPoints: 100,
      weekKey: "2026-W50",
      wins: 0,
      totalMatches: 0,
      winStreak: 0,
      achievements: [],
      showOnLeaderboard: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered query matching Kotlin repository succeeds
  await assertSucceeds(
    bobDb.collection("public_profiles").where("showOnLeaderboard", "==", true).get()
  );

  // Unfiltered list query fails
  await assertFails(bobDb.collection("public_profiles").get());

  // Bob cannot overwrite Alice's score
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      points: 9999,
      updatedAt: pastDate(),
    })
  );
});

test("User-scoped match_logs and opponents subcollections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("match_logs").doc("m1").set({
      userId: ALICE_UID,
      gameType: "TIEN_LEN_MN",
      mode: "OFFLINE_BOT",
      difficulty: "MEDIUM",
      won: true,
      pointsDelta: 0,
      opponentNames: ["Máy 1", "Máy 2"],
      opponentUids: ["bot_1", "bot_2"],
      summaryNote: "Về nhất với bộ tứ quý!",
      roundsPlayed: 6,
      durationSeconds: 95,
      createdAt: ts,
    })
  );

  // Alice cannot write a match log tagged with Bob's userId
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("match_logs").doc("m_spoof").set({
      userId: BOB_UID,
      gameType: "TIEN_LEN_MN",
      mode: "OFFLINE_BOT",
      difficulty: "MEDIUM",
      won: true,
      pointsDelta: 0,
      opponentNames: ["Máy 1", "Máy 2"],
      opponentUids: ["bot_1", "bot_2"],
      summaryNote: "Spoofed",
      roundsPlayed: 1,
      durationSeconds: 10,
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("opponents").doc(BOB_UID).set({
      opponentUid: BOB_UID,
      displayName: "Bob",
      avatarId: "rong_vang",
      titleId: "tan_thu",
      matchesPlayed: 1,
      winsAgainst: 1,
      friend: false,
      lastPlayedAt: ts,
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mission_logs").doc("2026-12-07_daily_play_1").set({
      dateKey: "2026-12-07",
      missionId: "daily_play_1",
      titleVi: "Ra Quân Hôm Nay",
      titleEn: "Play 1 Match",
      rewardPoints: 20,
      progress: 1,
      target: 1,
      claimed: true,
      createdAt: ts,
    })
  );

  // Bob cannot list, create, or delete Alice's match_logs, opponents, or mission_logs
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("match_logs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("opponents").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("mission_logs").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("mission_logs").doc("2026-12-07_daily_win_1").set({
      dateKey: "2026-12-07",
      missionId: "daily_win_1",
      titleVi: "Giành Chiến Thắng",
      titleEn: "Win 1 Match",
      rewardPoints: 35,
      progress: 1,
      target: 1,
      claimed: true,
      createdAt: ts,
    })
  );

  // Mission logs are immutable once recorded
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("mission_logs").doc("2026-12-07_daily_play_1").update({
      rewardPoints: 999,
    })
  );

  // Alice can list her own subcollections
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("match_logs").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("opponents").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("mission_logs").get());
});

test("Online rooms, join flow, terminal state lock, and denormalized room chat", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  // Alice creates a public room with betPoints
  await assertSucceeds(
    aliceDb.collection("rooms").doc("BV4829").set({
      hostUid: ALICE_UID,
      creatorUid: ALICE_UID,
      roomName: "Bàn Tiến Lên Miền Nam",
      gameType: "TIEN_LEN_MN",
      visibility: "public",
      status: "waiting",
      maxPlayers: 4,
      betPoints: 50,
      memberUids: [ALICE_UID],
      seats: [{ uid: ALICE_UID, displayName: "Alice", avatarId: "lac_hong", titleId: "tan_thu", ready: true, bot: false }],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Over-limit betPoints on create fails
  await assertFails(
    aliceDb.collection("rooms").doc("BV9999").set({
      hostUid: ALICE_UID,
      creatorUid: ALICE_UID,
      roomName: "Bàn Tiến Lên Miền Nam",
      gameType: "TIEN_LEN_MN",
      visibility: "public",
      status: "waiting",
      maxPlayers: 4,
      betPoints: 5000,
      memberUids: [ALICE_UID],
      seats: [{ uid: ALICE_UID, displayName: "Alice", avatarId: "lac_hong", titleId: "tan_thu", ready: true, bot: false }],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Public, memberUids, and creatorUid queries succeed; unfiltered query fails
  await assertSucceeds(bobDb.collection("rooms").where("visibility", "==", "public").get());
  await assertSucceeds(aliceDb.collection("rooms").where("memberUids", "array-contains", ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("rooms").where("creatorUid", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("rooms").get());

  // Non-member Bob cannot send chat before joining
  await assertFails(
    bobDb.collection("rooms").doc("BV4829").collection("messages").doc("msg1").set({
      senderUid: BOB_UID,
      senderName: "Bob",
      senderAvatarId: "rong_vang",
      text: "Hello!",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: pastDate(),
    })
  );

  // Host Alice adds and removes a bot in waiting room
  await assertSucceeds(
    aliceDb.collection("rooms").doc("BV4829").update({
      seats: [
        { uid: ALICE_UID, displayName: "Alice", avatarId: "lac_hong", titleId: "tan_thu", ready: true, bot: false },
        { uid: "bot_BV4829_1", displayName: "Máy 1", avatarId: "tre_xanh", titleId: "nguoi_choi_cham", ready: true, bot: true },
      ],
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("rooms").doc("BV4829").update({
      seats: [
        { uid: ALICE_UID, displayName: "Alice", avatarId: "lac_hong", titleId: "tan_thu", ready: true, bot: false },
      ],
      updatedAt: pastDate(),
    })
  );

  // Host Alice cannot force-add Bob without Bob's confirmation; Bob joins himself after accepting invite
  await assertFails(
    aliceDb.collection("rooms").doc("BV4829").update({
      memberUids: [ALICE_UID, BOB_UID],
      seats: [
        { uid: ALICE_UID, displayName: "Alice", avatarId: "lac_hong", titleId: "tan_thu", ready: true, bot: false },
        { uid: BOB_UID, displayName: "Bob", avatarId: "rong_vang", titleId: "tan_thu", ready: true, bot: false },
      ],
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc("BV4829").update({
      hostUid: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      seats: [
        { uid: ALICE_UID, displayName: "Alice", avatarId: "lac_hong", titleId: "tan_thu", ready: true, bot: false },
        { uid: BOB_UID, displayName: "Bob", avatarId: "rong_vang", titleId: "tan_thu", ready: true, bot: false },
      ],
      updatedAt: pastDate(),
    })
  );

  // Now Bob can send and read chat messages scoped by memberUids
  await assertSucceeds(
    bobDb.collection("rooms").doc("BV4829").collection("messages").doc("msg2").set({
      senderUid: BOB_UID,
      senderName: "Bob",
      senderAvatarId: "rong_vang",
      text: "Chào cả nhà!",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: pastDate(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("rooms").doc("BV4829").collection("messages")
      .where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Alice finishes match -> terminal lock prevents further moves
  await assertSucceeds(
    aliceDb.collection("rooms").doc("BV4829").update({
      status: "finished",
      winnerUid: ALICE_UID,
      updatedAt: pastDate(),
    })
  );
  // Non-host Bob cannot mutate finished match; host Alice can start a new round and stay in room
  await assertFails(
    bobDb.collection("rooms").doc("BV4829").update({
      status: "playing",
      winnerUid: BOB_UID,
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("rooms").doc("BV4829").update({
      status: "waiting",
      winnerUid: "",
      updatedAt: pastDate(),
    })
  );
  // Host Alice leaves while Bob stays -> host transfers to Bob and room remains
  await assertSucceeds(
    aliceDb.collection("rooms").doc("BV4829").update({
      hostUid: BOB_UID,
      memberUids: [BOB_UID],
      seats: [{ uid: BOB_UID, displayName: "Bob", avatarId: "rong_vang", titleId: "tan_thu", ready: true, bot: false }],
      updatedAt: pastDate(),
    })
  );

  // Bob (even though current hostUid) CANNOT delete the room because Alice is creatorUid
  await assertFails(bobDb.collection("rooms").doc("BV4829").delete());

  // Bob leaves -> room persists with 0 members and waiting status
  await assertSucceeds(
    bobDb.collection("rooms").doc("BV4829").update({
      hostUid: ALICE_UID,
      status: "waiting",
      winnerUid: "",
      memberUids: [],
      seats: [],
      updatedAt: pastDate(),
    })
  );

  // Bob can re-join the 0-player room
  await assertSucceeds(
    bobDb.collection("rooms").doc("BV4829").update({
      hostUid: BOB_UID,
      memberUids: [BOB_UID],
      seats: [{ uid: BOB_UID, displayName: "Bob", avatarId: "rong_vang", titleId: "tan_thu", ready: true, bot: false }],
      updatedAt: pastDate(),
    })
  );

  // Non-creator Bob cannot delete an empty room before 30 minutes have elapsed
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const tenMinAgo = new Date(Date.now() - 10 * 60 * 1000);
    await context.firestore().collection("rooms").doc("BV_EMPTY_RECENT").set({
      hostUid: ALICE_UID,
      creatorUid: ALICE_UID,
      roomName: "Bàn Trống Mới",
      gameType: "TIEN_LEN_MN",
      visibility: "public",
      status: "waiting",
      maxPlayers: 4,
      betPoints: 0,
      memberUids: [],
      seats: [],
      createdAt: tenMinAgo,
      updatedAt: tenMinAgo,
    });
    const thirtyOneMinAgo = new Date(Date.now() - 31 * 60 * 1000);
    await context.firestore().collection("rooms").doc("BV_EMPTY_OLD").set({
      hostUid: ALICE_UID,
      creatorUid: ALICE_UID,
      roomName: "Bàn Trống Quá 30p",
      gameType: "TIEN_LEN_MN",
      visibility: "public",
      status: "waiting",
      maxPlayers: 4,
      betPoints: 0,
      memberUids: [],
      seats: [],
      createdAt: thirtyOneMinAgo,
      updatedAt: thirtyOneMinAgo,
    });
  });
  await assertFails(bobDb.collection("rooms").doc("BV_EMPTY_RECENT").delete());
  await assertSucceeds(bobDb.collection("rooms").doc("BV_EMPTY_OLD").delete());

  // Creator Alice CAN delete the room
  await assertSucceeds(aliceDb.collection("rooms").doc("BV4829").delete());
});

test("Global game config & daily hashed admin code rules", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertFails(unauth.collection("game_config").doc("global").get());
  await assertFails(aliceDb.collection("game_config").get());

  await assertSucceeds(
    aliceDb.collection("game_config").doc("global").set({
      minWinRatePercent: 55,
      minWinStreak: 4,
      rankMinPoints: { bronze_2: 200, silver_1: 900 },
      customMissions: [
        {
          id: "custom_1",
          titleVi: "Chơi 4 ván buổi tối",
          titleEn: "Play 4 matches",
          metric: "games",
          target: 4,
          rewardPoints: 50,
          difficultyTier: 2,
        },
      ],
      updatedByUid: ALICE_UID,
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(bobDb.collection("game_config").doc("global").get());

  // Invalid win rate or spoofed updatedByUid must fail
  await assertFails(
    bobDb.collection("game_config").doc("global").set({
      minWinRatePercent: 150,
      minWinStreak: 4,
      updatedByUid: BOB_UID,
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    bobDb.collection("game_config").doc("global").set({
      minWinRatePercent: 50,
      minWinStreak: 5,
      updatedByUid: ALICE_UID,
      updatedAt: pastDate(),
    })
  );
});

test("Friend requests require recipient confirmation and block third-party snooping", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  const reqId = `${ALICE_UID}_${BOB_UID}`;
  const ts = pastDate();

  // Alice cannot pre-accept her own friend request
  await assertFails(
    aliceDb.collection("friend_requests").doc(reqId).set({
      fromUid: ALICE_UID,
      fromName: "Alice",
      fromAvatarId: "lac_hong",
      fromTitleId: "tan_thu",
      toUid: BOB_UID,
      toName: "Bob",
      toAvatarId: "rong_vang",
      toTitleId: "tan_thu",
      participantUids: [ALICE_UID, BOB_UID],
      status: "accepted",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid pending friend request succeeds
  await assertSucceeds(
    aliceDb.collection("friend_requests").doc(reqId).set({
      fromUid: ALICE_UID,
      fromName: "Alice",
      fromAvatarId: "lac_hong",
      fromTitleId: "tan_thu",
      toUid: BOB_UID,
      toName: "Bob",
      toAvatarId: "rong_vang",
      toTitleId: "tan_thu",
      participantUids: [ALICE_UID, BOB_UID],
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Third-party Charlie cannot list or read Alice-Bob requests
  await assertFails(charlieDb.collection("friend_requests").doc(reqId).get());
  await assertFails(
    charlieDb.collection("friend_requests").where("participantUids", "array-contains", ALICE_UID).get()
  );

  // Bob can query his own participantUids and confirm
  await assertSucceeds(
    bobDb.collection("friend_requests").where("participantUids", "array-contains", BOB_UID).get()
  );
  await assertFails(
    aliceDb.collection("friend_requests").doc(reqId).update({
      status: "accepted",
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(
    bobDb.collection("friend_requests").doc(reqId).update({
      status: "accepted",
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(bobDb.collection("friend_requests").doc(reqId).delete());
});

test("Room invites require confirmation and restrict access to participants", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  const invId = `BV4829_${BOB_UID}`;
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("room_invites").doc(invId).set({
      roomId: "BV4829",
      roomName: "Bàn Tiến Lên",
      gameType: "TIEN_LEN_MN",
      betPoints: 50,
      fromUid: ALICE_UID,
      fromName: "Alice",
      fromAvatarId: "lac_hong",
      toUid: BOB_UID,
      toName: "Bob",
      participantUids: [ALICE_UID, BOB_UID],
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(charlieDb.collection("room_invites").doc(invId).get());
  await assertSucceeds(
    bobDb.collection("room_invites").where("participantUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("room_invites").doc(invId).update({
      status: "accepted",
      updatedAt: pastDate(),
    })
  );
});


