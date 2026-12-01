const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_pilot_123";
const BOB_UID = "bob_pilot_456";
const ADMIN_UID = "admin_pilot_001";
const ADMIN_EMAIL = "bcbradley12@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastDate = (offsetMs = 5000) => new Date(Date.now() - offsetMs);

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

test("Unauthenticated users are completely blocked across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("board_posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("radar_riders").where("visibility", "==", "PUBLIC").get());
  await assertFails(
    unauthDb.collection("board_posts").doc("post_1").set({
      userId: ALICE_UID,
      authorCallsign: "ALICE",
      authorBadge: "Scout",
      category: "UNIVERSAL",
      title: "Unauth",
      body: "No auth",
      imageUrl: "",
      pollQuestion: "",
      pollOptions: [],
      priceUsd: 0,
      locationLabel: "",
      telemetrySummary: "",
      helpNeeded: false,
      speedTrap: false,
      stolenAlert: false,
      likesCount: 0,
      commentsCount: 0,
      flaggedCount: 0,
      visibility: "PUBLIC",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Owner-only /users/{uid} and subcollections isolate PII and reject cross-user access & future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Rider",
      callsign: "VOLT_ALICE",
      email: "alice@example.com",
      activeVehicleId: "veh_1",
      unitSystem: "IMPERIAL",
      emergencyContactName: "Mom",
      sosContactNumber: "555-0100",
      medicalProfile: "O-Pos",
      acceptedLegal: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      callsign: "BAD_TIME",
      updatedAt: new Date(Date.now() + 120000),
    })
  );

  // Cross-user PII read/write blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ callsign: "HIJACK" }));

  // Owner CAN change username/callsign and update rich profile info (birthdate, bio, hometown, privacy)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      callsign: "OZARK_ALICE",
      displayName: "Alice Trailblazer",
      birthdate: "1994-05-14",
      bio: "Rural EUC & off-road e-scooter explorer.",
      hometown: "Springfield, MO",
      ridingStyle: "Trail & Gravel",
      profileVisibility: "PUBLIC",
      allowDirectCalls: true,
      updatedAt: pastDate(1000),
    })
  );

  // Legacy/partial document without callsign can be healed once by owner
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
    });
  });
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).update({
      userId: BOB_UID,
      displayName: "Bob Rider",
      callsign: "VOLT_BOB",
      email: "bob@example.com",
      activeVehicleId: "",
      unitSystem: "IMPERIAL",
      emergencyContactName: "",
      sosContactNumber: "",
      medicalProfile: "",
      acceptedLegal: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Subcollections: vehicle + ride + prayer
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vehicles").doc("veh_1").set({
      userId: ALICE_UID,
      name: "Inmotion V14",
      category: "EUC",
      batteryWh: 2400,
      voltage: 134.4,
      targetPsi: 35.0,
      odometerKm: 420.5,
      serviceIntervalKm: 500.0,
      tireSize: "16x3",
      photoUri: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("prayers").doc("p_1").set({
      userId: ALICE_UID,
      title: "Morning Trail Safety",
      body: "Watch over the crew today.",
      category: "Safety",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("vehicles").get()
  );
});

test("PublicPilotProfile blocks self-promotion (verified/banned/trustScore) & enforces verified email for Admin", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const spoofAdminDb = testEnv
    .authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const realAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const ts = pastDate(10000);

  // Alice cannot create with verified=true
  await assertFails(
    aliceDb.collection("user_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      callsign: "ALICE",
      rankBadge: "Rookie Pilot",
      xpPoints: 0,
      totalKm: 0,
      ridesCount: 0,
      verified: true,
      emailLinked: true,
      banned: false,
      trustScore: 100,
      vehicleSummary: "EUC",
      visibility: "PUBLIC",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid creation
  await assertSucceeds(
    aliceDb.collection("user_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      callsign: "ALICE",
      rankBadge: "Rookie Pilot",
      xpPoints: 150,
      totalKm: 42.5,
      ridesCount: 3,
      verified: false,
      emailLinked: true,
      banned: false,
      trustScore: 100,
      vehicleSummary: "Inmotion V14",
      visibility: "PUBLIC",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Spoofed unverified admin email blocked
  await assertFails(
    spoofAdminDb.collection("user_profiles").doc(ALICE_UID).update({
      verified: true,
      updatedAt: pastDate(1000),
    })
  );

  // Real verified admin succeeds
  await assertSucceeds(
    realAdminDb.collection("user_profiles").doc(ALICE_UID).update({
      verified: true,
      trustScore: 100,
      updatedAt: pastDate(1000),
    })
  );

  // Filtered query succeeds, unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("user_profiles").where("visibility", "==", "PUBLIC").get()
  );
  await assertFails(aliceDb.collection("user_profiles").get());
});

test("Community Board, Comments Parent Gate, Likes, and Admin Broadcasts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const realAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("board_posts").doc("post_1").set({
      userId: ALICE_UID,
      authorCallsign: "ALICE",
      authorBadge: "Trail Scout",
      authorEmailLinked: true,
      category: "UNIVERSAL",
      title: "Trail open!",
      body: "Dry gravel on sector 4.",
      imageUrl: "",
      pollQuestion: "",
      pollOptions: [],
      priceUsd: 0.0,
      locationLabel: "Sector 4",
      telemetrySummary: "32km @ 28km/h",
      helpNeeded: false,
      speedTrap: false,
      stolenAlert: false,
      likesCount: 0,
      commentsCount: 0,
      flaggedCount: 0,
      visibility: "PUBLIC",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob can comment with parent post existing
  await assertSucceeds(
    bobDb.collection("board_posts").doc("post_1").collection("comments").doc("c_1").set({
      userId: BOB_UID,
      authorCallsign: "BOB",
      body: "On my way!",
      visibility: "PUBLIC",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Orphan comment fails
  await assertFails(
    bobDb.collection("board_posts").doc("missing_post").collection("comments").doc("c_2").set({
      userId: BOB_UID,
      authorCallsign: "BOB",
      body: "Orphan",
      visibility: "PUBLIC",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Bob cannot delete Alice's post
  await assertFails(bobDb.collection("board_posts").doc("post_1").delete());

  // Non-admin cannot issue broadcast; real admin can
  await assertFails(
    aliceDb.collection("broadcasts").doc("b_1").set({
      userId: ALICE_UID,
      category: "SYSTEM ALERT",
      message: "Fake",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    realAdminDb.collection("broadcasts").doc("b_1").set({
      userId: ADMIN_UID,
      category: "SYSTEM ALERT",
      message: "Bridge closed ahead",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Direct Messages & Call Sessions enforce strict participant isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const eveDb = testEnv.authenticatedContext("eve_999", { email: "eve@example.com", email_verified: true }).firestore();
  const ts = pastDate(10000);
  const threadId = `${ALICE_UID}_${BOB_UID}`;

  await assertSucceeds(
    aliceDb.collection("direct_messages").doc(threadId).set({
      participantUids: [ALICE_UID, BOB_UID],
      participantCallsigns: ["ALICE", "BOB"],
      lastMessage: "Meet at trailhead",
      selfDestructSec: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("direct_messages").doc(threadId).collection("messages").doc("m_1").set({
      participantUids: [ALICE_UID, BOB_UID],
      senderId: BOB_UID,
      senderCallsign: "BOB",
      text: "Copy that",
      imageUrl: "",
      voiceBase64: "",
      selfDestructSec: 0,
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Eve blocked from thread, direct message get, unfiltered list, and querying Alice's UID
  await assertFails(eveDb.collection("direct_messages").doc(threadId).get());
  await assertFails(eveDb.collection("direct_messages").doc(threadId).collection("messages").doc("m_1").get());
  await assertFails(eveDb.collection("direct_messages").doc(threadId).collection("messages").get());
  await assertFails(
    eveDb.collection("direct_messages").doc(threadId).collection("messages").where("participantUids", "array-contains", ALICE_UID).get()
  );

  // Call session terminal ENDED state lock
  await assertSucceeds(
    aliceDb.collection("call_sessions").doc("call_1").set({
      callerUid: ALICE_UID,
      callerCallsign: "ALICE",
      calleeUid: BOB_UID,
      calleeCallsign: "BOB",
      callType: "AUDIO",
      status: "RINGING",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("call_sessions").doc("call_1").update({
      status: "ENDED",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("call_sessions").doc("call_1").update({
      status: "ACTIVE",
      updatedAt: pastDate(100),
    })
  );
});

test("Radar Beacons & Walkie-Talkie channels enforce ownership & active filters", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("radar_riders").doc(ALICE_UID).set({
      userId: ALICE_UID,
      callsign: "ALICE",
      vehicleName: "V14",
      lat: 35.25,
      lng: -95.12,
      speedKmh: 38.5,
      headingDeg: 180.0,
      batteryPct: 86,
      statusTag: "CRUISING",
      visibility: "PUBLIC",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    bobDb.collection("radar_riders").doc(ALICE_UID).update({
      speedKmh: 99.0,
      updatedAt: pastDate(500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("channels").doc("CH-1").collection("presence").doc(ALICE_UID).set({
      userId: ALICE_UID,
      callsign: "ALICE",
      channelId: "CH-1",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("channels").doc("CH-1").collection("presence").where("active", "==", true).get()
  );
});

test("WebRTC Call Signals & Owner Cloud Backups enforce participant and owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const eveDb = testEnv.authenticatedContext("eve_999", { email: "eve@example.com", email_verified: true }).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("call_sessions").doc("call_sig_1").set({
      callerUid: ALICE_UID,
      callerCallsign: "ALICE",
      calleeUid: BOB_UID,
      calleeCallsign: "BOB",
      callType: "VIDEO",
      status: "RINGING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice sends OFFER; Bob sends ANSWER; Eve is blocked
  await assertSucceeds(
    aliceDb.collection("call_sessions").doc("call_sig_1").collection("signals").doc("sig_1").set({
      senderId: ALICE_UID,
      signalType: "OFFER",
      payload: "{\"type\":\"offer\",\"sdp\":\"v=0...\"}",
      createdAt: pastDate(4000),
      updatedAt: pastDate(4000),
    })
  );
  await assertSucceeds(
    bobDb.collection("call_sessions").doc("call_sig_1").collection("signals").get()
  );
  await assertSucceeds(
    bobDb.collection("call_sessions").doc("call_sig_1").collection("signals").doc("sig_2").set({
      senderId: BOB_UID,
      signalType: "ANSWER",
      payload: "{\"type\":\"answer\",\"sdp\":\"v=0...\"}",
      createdAt: pastDate(3000),
      updatedAt: pastDate(3000),
    })
  );

  await assertFails(
    eveDb.collection("call_sessions").doc("call_sig_1").collection("signals").get()
  );
  await assertFails(
    eveDb.collection("call_sessions").doc("call_sig_1").collection("signals").doc("sig_3").set({
      senderId: "eve_999",
      signalType: "ICE",
      payload: "{}",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );
  await assertFails(
    aliceDb.collection("call_sessions").doc("call_sig_1").collection("signals").doc("sig_bad").set({
      senderId: ALICE_UID,
      signalType: "HACK",
      payload: "{}",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Cloud Backup owner isolation & validation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("backups").doc("latest").set({
      userId: ALICE_UID,
      provider: "FIRESTORE",
      summary: "2 PEVs, 4 maintenance items",
      payloadJson: "{\"version\":2,\"settings\":{}}",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("backups").doc("latest").update({
      provider: "FIRESTORE",
      summary: "Updated snapshot",
      payloadJson: "{\"version\":2,\"settings\":{\"dark\":true}}",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("backups").doc("latest").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("backups").doc("latest").set({
      userId: ALICE_UID,
      provider: "FIRESTORE",
      summary: "Spoof",
      payloadJson: "{}",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("CallSession fixed-slot /streams/{streamId} enforces participant isolation, owner slot IDs, and payload limits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const eveDb = testEnv.authenticatedContext("eve_999", { email: "eve@example.com", email_verified: true }).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("call_sessions").doc("call_stream_1").set({
      callerUid: ALICE_UID,
      callerCallsign: "ALICE",
      calleeUid: BOB_UID,
      calleeCallsign: "BOB",
      callType: "VIDEO",
      status: "RINGING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob can attach a listener/get to Alice's video slot even before frame #1 exists
  await assertSucceeds(
    bobDb.collection("call_sessions").doc("call_stream_1").collection("streams").doc(`v_${ALICE_UID}`).get()
  );

  // Alice writes & overwrites her own video and audio stream slots
  await assertSucceeds(
    aliceDb.collection("call_sessions").doc("call_stream_1").collection("streams").doc(`v_${ALICE_UID}`).set({
      senderId: ALICE_UID,
      kind: "VIDEO",
      seq: 1,
      active: true,
      payload: "/9j/4AAQSkZJRgABAQAAAQABAAD",
      updatedAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("call_sessions").doc("call_stream_1").collection("streams").doc(`v_${ALICE_UID}`).set({
      senderId: ALICE_UID,
      kind: "VIDEO",
      seq: 2,
      active: true,
      payload: "/9j/4AAQSkZJRgABAQAAAQABAAE",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("call_sessions").doc("call_stream_1").collection("streams").doc(`a_${BOB_UID}`).set({
      senderId: BOB_UID,
      kind: "AUDIO",
      seq: 1,
      active: true,
      payload: "f39/f39/f38=",
      updatedAt: pastDate(1000),
    })
  );

  // Bob reads Alice's live video slot
  await assertSucceeds(
    bobDb.collection("call_sessions").doc("call_stream_1").collection("streams").doc(`v_${ALICE_UID}`).get()
  );

  // Bob CANNOT overwrite Alice's stream slot
  await assertFails(
    bobDb.collection("call_sessions").doc("call_stream_1").collection("streams").doc(`v_${ALICE_UID}`).set({
      senderId: BOB_UID,
      kind: "VIDEO",
      seq: 99,
      active: true,
      payload: "hijack",
      updatedAt: pastDate(500),
    })
  );

  // Eve (non-participant) cannot read or write streams
  await assertFails(
    eveDb.collection("call_sessions").doc("call_stream_1").collection("streams").doc(`v_${ALICE_UID}`).get()
  );
  await assertFails(
    eveDb.collection("call_sessions").doc("call_stream_1").collection("streams").doc("v_eve_999").set({
      senderId: "eve_999",
      kind: "VIDEO",
      seq: 1,
      active: true,
      payload: "intruder",
      updatedAt: pastDate(500),
    })
  );

  // Oversized payload (> 95,000 bytes) rejected
  await assertFails(
    aliceDb.collection("call_sessions").doc("call_stream_1").collection("streams").doc(`v_${ALICE_UID}`).set({
      senderId: ALICE_UID,
      kind: "VIDEO",
      seq: 3,
      active: true,
      payload: "A".repeat(96000),
      updatedAt: pastDate(500),
    })
  );
});

test("Verified linked email, bot callsigns, RIDER93, notifications with userId, and strict board_posts update checks", async () => {
  const ts = pastDate(10000);

  const anonDb = testEnv
    .authenticatedContext("anon_123", {
      firebase: { sign_in_provider: "anonymous" },
    })
    .firestore();
  const unverifiedDb = testEnv
    .authenticatedContext("unver_123", {
      email: "rider@example.com",
      email_verified: false,
    })
    .firestore();
  const placeholderDomainDb = testEnv
    .authenticatedContext("fake_dom_1", {
      email: "bot@ruralerides.app",
      email_verified: true,
    })
    .firestore();
  const placeholderLocalDb = testEnv
    .authenticatedContext("fake_loc_1", {
      email: "bot@ruralerides.local",
      email_verified: true,
    })
    .firestore();
  const noreplyDb = testEnv
    .authenticatedContext("fake_nr_1", {
      email: "noreply@example.com",
      email_verified: true,
    })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();
  const rider93Db = testEnv
    .authenticatedContext("rider93_uid_1", {
      email: "rider93@example.com",
      email_verified: true,
    })
    .firestore();

  const makePublicProfile = (uid, callsign, extra = {}) => ({
    userId: uid,
    callsign,
    rankBadge: "Rookie Pilot",
    xpPoints: 0,
    totalKm: 0,
    ridesCount: 0,
    verified: false,
    emailLinked: true,
    banned: false,
    trustScore: 100,
    vehicleSummary: "Inmotion V14",
    visibility: "PUBLIC",
    createdAt: ts,
    updatedAt: ts,
    ...extra,
  });

  const makeBoardPost = (uid, callsign, extra = {}) => ({
    userId: uid,
    authorCallsign: callsign,
    authorBadge: "Trail Scout",
    authorEmailLinked: true,
    category: "UNIVERSAL",
    title: "Evening ride",
    body: "Roll out at 6pm",
    imageUrl: "",
    pollQuestion: "",
    pollOptions: [],
    priceUsd: 0.0,
    locationLabel: "Sector 4",
    telemetrySummary: "",
    helpNeeded: false,
    speedTrap: false,
    stolenAlert: false,
    likesCount: 0,
    commentsCount: 0,
    flaggedCount: 0,
    visibility: "PUBLIC",
    createdAt: ts,
    updatedAt: ts,
    ...extra,
  });

  // 1. Block anonymous, unverified, and placeholder-email accounts on user_profiles & board_posts
  await assertFails(anonDb.collection("user_profiles").doc("anon_123").set(makePublicProfile("anon_123", "REALHAND")));
  await assertFails(unverifiedDb.collection("user_profiles").doc("unver_123").set(makePublicProfile("unver_123", "REALHAND")));
  await assertFails(placeholderDomainDb.collection("user_profiles").doc("fake_dom_1").set(makePublicProfile("fake_dom_1", "REALHAND")));
  await assertFails(placeholderLocalDb.collection("user_profiles").doc("fake_loc_1").set(makePublicProfile("fake_loc_1", "REALHAND")));
  await assertFails(noreplyDb.collection("user_profiles").doc("fake_nr_1").set(makePublicProfile("fake_nr_1", "REALHAND")));
  await assertFails(anonDb.collection("board_posts").doc("p_anon").set(makeBoardPost("anon_123", "REALHAND")));
  await assertFails(unverifiedDb.collection("board_posts").doc("p_unver").set(makeBoardPost("unver_123", "REALHAND")));

  // 2. Spoofed / mismatched email in /users/{uid} rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      callsign: "ALICE",
      email: "someone_else@example.com",
      activeVehicleId: "",
      unitSystem: "IMPERIAL",
      emergencyContactName: "",
      sosContactNumber: "",
      medicalProfile: "",
      acceptedLegal: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // 3. Auto-generated / bot callsigns rejected across user_profiles, board_posts, radar_riders
  for (const botCs of ["PILOT", "PILOT_8F3A1", "RIDER_9A2B", "ELIPILOT", "SHADOW99", "VALKYRIE"]) {
    await assertFails(aliceDb.collection("user_profiles").doc(ALICE_UID).set(makePublicProfile(ALICE_UID, botCs)));
    await assertFails(aliceDb.collection("board_posts").doc(`bp_${botCs}`).set(makeBoardPost(ALICE_UID, botCs)));
    await assertFails(
      aliceDb.collection("radar_riders").doc(ALICE_UID).set({
        userId: ALICE_UID,
        callsign: botCs,
        vehicleName: "V14",
        lat: 35.25,
        lng: -95.12,
        speedKmh: 20.0,
        headingDeg: 90.0,
        batteryPct: 90,
        statusTag: "CRUISING",
        visibility: "PUBLIC",
        createdAt: ts,
        updatedAt: ts,
      })
    );
  }

  // 4. Personal numbered callsign RIDER93 succeeds on user_profiles and board_posts
  await assertSucceeds(rider93Db.collection("user_profiles").doc("rider93_uid_1").set(makePublicProfile("rider93_uid_1", "RIDER93")));
  await assertSucceeds(rider93Db.collection("board_posts").doc("post_r93").set(makeBoardPost("rider93_uid_1", "RIDER93")));

  // 5. Invalid board_posts update by non-admin rejected
  await assertFails(
    rider93Db.collection("board_posts").doc("post_r93").update({
      likesCount: -5,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    rider93Db.collection("board_posts").doc("post_r93").update({
      title: "",
      updatedAt: pastDate(1000),
    })
  );

  // 6. FRIEND_REQUEST notification including optional userId == senderId succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc("rider93_uid_1").collection("notifications").doc("fr_1").set({
      userId: ALICE_UID,
      recipientId: "rider93_uid_1",
      senderId: ALICE_UID,
      senderCallsign: "ALICE",
      type: "FRIEND_REQUEST",
      title: "Friend Request from @ALICE",
      body: "@ALICE wants to ride.",
      read: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Phase 3: gpx_trails, custom_builds, service_logs owner isolation and validation", async () => {
  const ts = pastDate(8000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const unverifiedDb = testEnv.authenticatedContext("unver_p3", { email: "u@example.com", email_verified: false }).firestore();

  // GPX Trail create, read, cross-user fail, invalid distance fail
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gpx_trails").doc("trail_1").set({
      userId: ALICE_UID,
      name: "Ozark Ridge Loop",
      sourceFormat: "GPX",
      distanceKm: 18.4,
      elevationGainM: 320.0,
      maxGradePct: 14.5,
      pointCount: 42,
      waypointsJson: "[]",
      polylineJson: "[[36.71,-93.28,310],[36.72,-93.27,325]]",
      turnCount: 6,
      offlineCached: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("gpx_trails").doc("trail_1").get()
  );
  await assertFails(
    unverifiedDb.collection("users").doc("unver_p3").collection("gpx_trails").doc("t_unv").set({
      userId: "unver_p3",
      name: "Bad",
      sourceFormat: "GPX",
      distanceKm: 1.0,
      elevationGainM: 0.0,
      maxGradePct: 0.0,
      pointCount: 2,
      waypointsJson: "[]",
      polylineJson: "[[36.0,-93.0,0],[36.1,-92.9,0]]",
      turnCount: 0,
      offlineCached: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("gpx_trails").doc("bad_trail").set({
      userId: ALICE_UID,
      name: "Bad Distance",
      sourceFormat: "GPX",
      distanceKm: -5.0,
      elevationGainM: 10.0,
      maxGradePct: 5.0,
      pointCount: 2,
      waypointsJson: "[]",
      polylineJson: "[[36.0,-93.0,0],[36.1,-92.9,0]]",
      turnCount: 0,
      offlineCached: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Custom PEV Build CRUD + validation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("custom_builds").doc("build_1").set({
      userId: ALICE_UID,
      name: "20S6P Molicel P45B Trail Rig",
      chassisPresetName: "Sur-Ron Ultra Bee",
      category: "EMOTO",
      seriesCount: 20,
      parallelCount: 6,
      cellModel: "21700 Molicel P45B",
      bmsContinuousAmps: 180.0,
      controllerModel: "VESC 100/250",
      controllerMaxVoltage: 100.0,
      controllerPhaseAmps: 450.0,
      controllerBatteryAmps: 200.0,
      motorModel: "QS138 70H",
      motorKv: 110.0,
      motorWatts: 12000,
      gearRatio: 7.5,
      wheelDiameterIn: 19.0,
      tireSpec: "Dunlop MX34 19",
      brakeSpec: "4-Piston Moto 240mm",
      computedTopSpeedKmh: 98.0,
      computedTorqueNm: 340.0,
      computedMaxGradePct: 52.0,
      computedWh: 1944,
      computedRangeKm: 109.0,
      computedWeightLbs: 158.0,
      estimatedCostUsd: 3450.0,
      notes: "Singletrack rocket",
      deployedVehicleId: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("custom_builds").doc("build_1").delete()
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("custom_builds").doc("build_bad").set({
      userId: ALICE_UID,
      name: "Invalid Voltage Pack",
      chassisPresetName: "Custom EUC",
      category: "EUC",
      seriesCount: 200,
      parallelCount: 4,
      cellModel: "P45B",
      bmsContinuousAmps: 100.0,
      controllerModel: "Smart",
      controllerMaxVoltage: 120.0,
      controllerPhaseAmps: 200.0,
      controllerBatteryAmps: 120.0,
      motorModel: "Hub",
      motorKv: 100.0,
      motorWatts: 3000,
      gearRatio: 1.0,
      wheelDiameterIn: 16.0,
      tireSpec: "16x3",
      brakeSpec: "Regen",
      computedTopSpeedKmh: 65.0,
      computedTorqueNm: 140.0,
      computedMaxGradePct: 35.0,
      computedWh: 1000,
      computedRangeKm: 60.0,
      computedWeightLbs: 65.0,
      estimatedCostUsd: 1000.0,
      notes: "",
      deployedVehicleId: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Service Log Record CRUD + cross-user isolation + invalid category rejection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("service_logs").doc("svc_1").set({
      userId: ALICE_UID,
      vehicleId: "veh_1",
      vehicleName: "Sur-Ron Ultra Bee",
      buildId: "build_1",
      componentCategory: "TIRE",
      component: "Rear Tire Replacement",
      partSummary: "Dunlop MX34 Rear Tire",
      vendorUrl: "https://example.com/mx34",
      dateLabel: "2026-12-01",
      costUsd: 89.5,
      odometerKm: 1240.0,
      notes: "Mounted with heavy duty tube",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("service_logs").doc("svc_bad").set({
      userId: ALICE_UID,
      vehicleId: "veh_1",
      vehicleName: "Sur-Ron Ultra Bee",
      buildId: "",
      componentCategory: "INVALID_CAT",
      component: "Bad Part",
      partSummary: "Bad",
      vendorUrl: "",
      dateLabel: "2026-12-01",
      costUsd: 10.0,
      odometerKm: 100.0,
      notes: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("service_logs").get()
  );
});

test("Phase 3: Group Ride Convoys, parent-gated Members, and SOS Alerts", async () => {
  const ts = pastDate(12000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const charlieUid = "charlie_outsider_999";
  const charlieDb = testEnv.authenticatedContext(charlieUid, { email: "charlie@example.com", email_verified: true }).firestore();

  const convoyRefAlice = aliceDb.collection("convoys").doc("convoy_1");
  const convoyRefBob = bobDb.collection("convoys").doc("convoy_1");

  // Leader Alice creates STAGING convoy
  await assertSucceeds(
    convoyRefAlice.set({
      joinCode: "VOLT77",
      title: "Sunday Gravel Crew",
      leaderUid: ALICE_UID,
      leaderCallsign: "ALICE",
      sweepUid: "",
      memberUids: [ALICE_UID],
      regroupLat: 36.75,
      regroupLng: -93.25,
      regroupLabel: "Pine Trailhead",
      activeTrailName: "Ozark Ridge Loop",
      status: "STAGING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Outsider Bob cannot write a member doc before joining the convoy
  await assertFails(
    convoyRefBob.collection("members").doc(BOB_UID).set({
      userId: BOB_UID,
      convoyId: "convoy_1",
      memberUids: [ALICE_UID, BOB_UID],
      callsign: "BOB",
      role: "RIDER",
      lat: 36.75,
      lng: -93.25,
      speedKmh: 28.0,
      headingDeg: 90.0,
      batteryPct: 88,
      statusFlare: "ROLLING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot hijack regroupLat while joining; only atomic self-join on memberUids succeeds
  await assertFails(
    convoyRefBob.update({
      regroupLat: 37.0,
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: pastDate(5000),
    })
  );
  await assertSucceeds(
    convoyRefBob.update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: pastDate(5000),
    })
  );

  // Now Bob is in convoy.memberUids so Bob can publish his member telemetry with matching memberUids
  await assertSucceeds(
    convoyRefBob.collection("members").doc(BOB_UID).set({
      userId: BOB_UID,
      convoyId: "convoy_1",
      memberUids: [ALICE_UID, BOB_UID],
      callsign: "BOB",
      role: "RIDER",
      lat: 36.751,
      lng: -93.251,
      speedKmh: 31.0,
      headingDeg: 110.0,
      batteryPct: 86,
      statusFlare: "LOW_BAT",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot publish member telemetry for Alice
  await assertFails(
    convoyRefBob.collection("members").doc(ALICE_UID).set({
      userId: ALICE_UID,
      convoyId: "convoy_1",
      memberUids: [ALICE_UID, BOB_UID],
      callsign: "ALICE",
      role: "LEADER",
      lat: 36.75,
      lng: -93.25,
      speedKmh: 10.0,
      headingDeg: 0.0,
      batteryPct: 90,
      statusFlare: "ROLLING",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Outsider Charlie's member query returns nothing and direct doc read is denied
  const charlieQuerySnap = await assertSucceeds(
    charlieDb.collection("convoys").doc("convoy_1").collection("members").where("memberUids", "array-contains", charlieUid).get()
  );
  if (!charlieQuerySnap.empty) {
    throw new Error("Expected empty convoy member query for outsider");
  }
  await assertFails(
    charlieDb.collection("convoys").doc("convoy_1").collection("members").doc(BOB_UID).get()
  );

  // Bob triggers 3-stage Crash SOS alert inside the convoy (resolved: false)
  await assertSucceeds(
    convoyRefBob.collection("sos_alerts").doc("sos_bob_1").set({
      convoyId: "convoy_1",
      senderUid: BOB_UID,
      senderCallsign: "BOB",
      memberUids: [ALICE_UID, BOB_UID],
      triggerType: "AUTO_IMPACT",
      reason: "High-G crash + tumble + 4s immobility detected",
      lat: 36.751,
      lng: -93.251,
      batteryPct: 84,
      peakG: 4.8,
      resolved: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Outsider Charlie cannot forge an SOS alert into Alice/Bob's convoy
  await assertFails(
    charlieDb.collection("convoys").doc("convoy_1").collection("sos_alerts").doc("sos_fake").set({
      convoyId: "convoy_1",
      senderUid: charlieUid,
      senderCallsign: "CHARLIE",
      memberUids: [ALICE_UID, BOB_UID],
      triggerType: "MANUAL_SOS",
      reason: "Fake",
      lat: 36.75,
      lng: -93.25,
      batteryPct: 50,
      peakG: 0.0,
      resolved: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Leader Alice resolves Bob's SOS alert and closes the convoy to ENDED
  await assertSucceeds(
    convoyRefAlice.collection("sos_alerts").doc("sos_bob_1").update({
      resolved: true,
      updatedAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    convoyRefAlice.update({
      status: "ENDED",
      updatedAt: pastDate(1000),
    })
  );

  // Once convoy is ENDED, no further updates allowed
  await assertFails(
    convoyRefAlice.update({
      status: "ROLLING",
      updatedAt: pastDate(500),
    })
  );
});


