const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_nabdh";
const BOB_UID = "bob_nabdh";
const CHARLIE_UID = "charlie_nabdh";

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

const pastDate = (ms = 5000) => new Date(Date.now() - ms);

test("Unauthenticated users cannot read or write private data or conversations", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("conversations").get());
  await assertFails(unauth.collection("statuses").get());
  await assertFails(unauth.collection("channels").get());
});

test("User account PII is strictly isolated to owner and admin", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const ts = pastDate();

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "أحمد علي",
      username: "ahmed_ali",
      phoneE164: "+201001234567",
      countryCode: "+20",
      email: "alice@example.com",
      about: "أستخدم نبض",
      language: "ar",
      themeMode: "system",
      privacyLastSeen: "contacts",
      privacyPhoto: "everyone",
      privacyAbout: "everyone",
      privacyStatus: "contacts",
      readReceipts: true,
      silenceUnknownCallers: false,
      chatLockEnabled: false,
      twoStepEnabled: false,
      enterToSend: false,
      muteAllMentions: false,
      aiMemoryEnabled: true,
      autoDownloadWifiOnly: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ displayName: "Hacked" }));
  await assertFails(alice.collection("users").doc(ALICE_UID).update({ displayName: "Updated", createdAt: pastDate(1000), updatedAt: pastDate(1000) }));
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).update({ displayName: "أحمد محمد", updatedAt: pastDate(1000) }));
});

test("Public profiles allow discovery without exposing verified elevation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  // Cannot self-verify on create
  await assertFails(
    alice.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "أحمد",
      username: "ahmed",
      discoverable: true,
      verified: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "أحمد",
      username: "ahmed",
      about: "مرحباً",
      onlineState: "ONLINE",
      discoverable: true,
      verified: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(bob.collection("public_profiles").where("discoverable", "==", true).get());
  await assertFails(bob.collection("public_profiles").get());
  await assertFails(alice.collection("public_profiles").doc(ALICE_UID).update({ verified: true, updatedAt: pastDate(500) }));
});

test("Conversations and messages enforce memberUids isolation and AI reply integrity", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    alice.collection("conversations").doc("conv_1").set({
      type: "GROUP",
      title: "فريق نبض",
      description: "مجموعة عمل",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID],
      onlyAdminsMessage: false,
      onlyAdminsEditInfo: true,
      disappearingSeconds: 0,
      inviteCode: "nabdh-abc123",
      lastMessageText: "",
      lastMessageSenderId: ALICE_UID,
      lastMessageType: "TEXT",
      lastMessageAt: ts,
      pinnedByUids: [],
      archivedByUids: [],
      mutedByUids: [],
      unreadUids: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Member query matches rule
  await assertSucceeds(bob.collection("conversations").where("memberUids", "array-contains", BOB_UID).get());
  // Non-member cannot read or list
  await assertFails(charlie.collection("conversations").doc("conv_1").get());
  await assertFails(charlie.collection("conversations").get());

  // Non-admin member cannot change title or adminUids
  await assertFails(bob.collection("conversations").doc("conv_1").update({ title: "Hijacked", updatedAt: pastDate(500) }));

  // Alice sends a message with @AI mention
  await assertSucceeds(
    alice.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").set({
      conversationId: "conv_1",
      senderId: ALICE_UID,
      senderName: "أحمد",
      senderType: "USER",
      clientMessageId: "client_1",
      text: "@AI ما رأيك في فكرة التطبيق؟",
      messageType: "TEXT",
      mentions: ["ai:nabdh"],
      readByUids: [ALICE_UID],
      starredByUids: [],
      pinned: false,
      edited: false,
      deletedForAll: false,
      deletedForUids: [],
      viewOnceConsumedByUids: [],
      status: "SENT",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // AI reply keeps senderId == invoking user for identity integrity
  await assertSucceeds(
    alice.collection("conversations").doc("conv_1").collection("messages").doc("msg_ai_1").set({
      conversationId: "conv_1",
      senderId: ALICE_UID,
      senderName: "مساعد نبض",
      senderType: "AI",
      clientMessageId: "ai_reply_msg_1",
      text: "فكرة رائعة ومبتكرة!",
      messageType: "AI_REPLY",
      replyToMessageId: "msg_1",
      aiTriggerMessageId: "msg_1",
      mentions: [],
      readByUids: [ALICE_UID],
      starredByUids: [],
      pinned: false,
      edited: false,
      deletedForAll: false,
      deletedForUids: [],
      viewOnceConsumedByUids: [],
      status: "SENT",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Charlie cannot read messages in conv_1
  await assertFails(charlie.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").get());
  // Bob can react / mark read
  await assertSucceeds(bob.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").update({
    reactionSummary: "❤️ 1",
    readByUids: [ALICE_UID, BOB_UID],
    status: "READ",
    updatedAt: pastDate(1000),
  }));
  // Reject future timestamp
  await assertFails(
    alice.collection("conversations").doc("conv_1").collection("messages").doc("msg_future").set({
      conversationId: "conv_1",
      senderId: ALICE_UID,
      senderName: "أحمد",
      senderType: "USER",
      clientMessageId: "client_f",
      text: "Future",
      messageType: "TEXT",
      status: "SENT",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: new Date(Date.now() + 120000),
      updatedAt: new Date(Date.now() + 120000),
    })
  );
  // Reject ghost field on create/update
  await assertFails(
    bob.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").update({
      text: "Tampered text",
      updatedAt: pastDate(500),
    })
  );
});

test("Admin spoof protection and verified owner access", async () => {
  const spoofedAdmin = testEnv.authenticatedContext(BOB_UID, { email: "elg40140@gmail.com", email_verified: false }).firestore();
  const realAdmin = testEnv.authenticatedContext("owner_uid", { email: "elg40140@gmail.com", email_verified: true }).firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("reports").doc("rep_1").set({
      reporterId: ALICE_UID,
      targetType: "USER",
      targetId: CHARLIE_UID,
      reason: "رسائل مزعجة",
      notes: "تفاصيل البلاغ",
      status: "OPEN",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  await assertFails(spoofedAdmin.collection("reports").doc("rep_1").get());
  await assertFails(spoofedAdmin.collection("reports").doc("rep_1").update({ status: "RESOLVED", updatedAt: pastDate(500) }));
  await assertSucceeds(alice.collection("reports").where("reporterId", "==", ALICE_UID).get());
  await assertSucceeds(realAdmin.collection("reports").doc("rep_1").get());
  await assertSucceeds(realAdmin.collection("reports").doc("rep_1").update({ status: "RESOLVED", updatedAt: pastDate(500) }));
});

test("Channels, statuses, polls, events, and calls match client queries", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(alice.collection("channels").doc("ch_1").set({
    name: "أخبار نبض",
    handle: "nabdh_news",
    description: "القناة الرسمية",
    ownerId: ALICE_UID,
    adminUids: [ALICE_UID],
    followerUids: [ALICE_UID],
    followerCount: 1,
    verified: false,
    discoverable: true,
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(bob.collection("channels").where("discoverable", "==", true).get());
  await assertSucceeds(bob.collection("channels").doc("ch_1").update({
    followerUids: [ALICE_UID, BOB_UID],
    followerCount: 2,
    updatedAt: pastDate(500),
  }));

  await assertSucceeds(alice.collection("statuses").doc("st_1").set({
    authorId: ALICE_UID,
    authorName: "أحمد",
    statusType: "TEXT",
    text: "يوم سعيد للجميع!",
    bgColorHex: "#036654",
    privacy: "PUBLIC_CONTACTS",
    viewerUids: [],
    likedByUids: [],
    expiresAtMs: Date.now() + 86400000,
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(bob.collection("statuses").where("privacy", "==", "PUBLIC_CONTACTS").get());

  await assertSucceeds(alice.collection("polls").doc("poll_1").set({
    conversationId: "conv_1",
    creatorId: ALICE_UID,
    question: "متى نجتمع؟",
    options: ["الخميس", "الجمعة", "السبت"],
    allowMultiple: false,
    anonymous: false,
    closed: false,
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(bob.collection("polls").doc("poll_1").collection("votes").doc(BOB_UID).set({
    voterId: BOB_UID,
    voterName: "خالد",
    selectedIndices: [0],
    updatedAt: ts,
  }));

  await assertSucceeds(alice.collection("events").doc("ev_1").set({
    conversationId: "conv_1",
    creatorId: ALICE_UID,
    title: "لقاء الفريق",
    description: "مراجعة الخطة",
    locationText: "القاهرة",
    startTimeMs: Date.now() + 3600000,
    endTimeMs: Date.now() + 7200000,
    allowGuest: true,
    cancelled: false,
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(bob.collection("events").doc("ev_1").collection("rsvps").doc(BOB_UID).set({
    userId: BOB_UID,
    displayName: "خالد",
    status: "GOING",
    guestsCount: 1,
    updatedAt: ts,
  }));

  await assertSucceeds(alice.collection("calls").doc("call_1").set({
    callerId: ALICE_UID,
    callerName: "أحمد",
    title: "مكالمة صوتية",
    callType: "VOICE",
    status: "ACTIVE",
    participantUids: [ALICE_UID, BOB_UID],
    waitingUids: [],
    linkCall: false,
    durationSec: 0,
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(bob.collection("calls").where("participantUids", "array-contains", BOB_UID).get());
});
