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
const ADMIN_EMAIL = "hopemungwa071@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

const past = () => new Date(Date.now() - 5000);
const future = () => new Date(Date.now() + 60000);

test("Unauthenticated users are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("posts").where("visibility", "==", "public").get());
  await assertFails(unauth.collection("public_profiles").where("visibility", "==", "public").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("conversations").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(unauth.collection("reports").where("reporterId", "==", ALICE_UID).get());
});

test("Private PII user docs enforce owner isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const t = past();

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      phone: "",
      role: "user",
      createdAt: t,
      updatedAt: t,
    })
  );

  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(
    alice.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "spoof@example.com",
      phone: "",
      role: "user",
      createdAt: t,
      updatedAt: t,
    })
  );
  // Reject role escalation
  await assertFails(
    bob.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@example.com",
      phone: "",
      role: "admin",
      createdAt: t,
      updatedAt: t,
    })
  );
});

test("Public profiles support aligned query and reject unfiltered list & verified spoofing", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const t = past();

  await assertSucceeds(
    alice.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      handle: "alice_1234",
      bio: "Hello Ticha Connect",
      avatarUrl: "",
      visibility: "public",
      followersCount: 0,
      followingCount: 0,
      postsCount: 0,
      verified: false,
      createdAt: t,
      updatedAt: t,
    })
  );

  await assertSucceeds(
    alice.collection("public_profiles").where("visibility", "==", "public").get()
  );
  await assertFails(alice.collection("public_profiles").get());

  // Reject self-verified spoof
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bob.collection("public_profiles").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      handle: "bob",
      bio: "",
      avatarUrl: "",
      visibility: "public",
      followersCount: 0,
      followingCount: 0,
      postsCount: 0,
      verified: true,
      createdAt: t,
      updatedAt: t,
    })
  );
});

test("Posts & short-video reels mirror Kotlin payload, query alignment, comments, and likes", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const t = past();

  await assertSucceeds(
    alice.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorHandle: "alice",
      authorAvatarUrl: "",
      caption: "First reel #tichaconnect",
      mediaUrl: "res:img_post_neon_dance",
      mediaType: "video",
      feedType: "reel",
      hashtags: ["tichaconnect"],
      audioTitle: "Original Sound",
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      visibility: "public",
      flagged: false,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Aligned list succeeds; unfiltered fails
  await assertSucceeds(alice.collection("posts").where("visibility", "==", "public").get());
  await assertFails(alice.collection("posts").get());

  // Reject @DocumentId `id` inside payload or future timestamp
  await assertFails(
    alice.collection("posts").doc("post_bad_id").set({
      id: "post_bad_id",
      authorId: ALICE_UID,
      authorName: "Alice",
      authorHandle: "alice",
      caption: "Bad",
      mediaType: "text",
      feedType: "post",
      hashtags: [],
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      visibility: "public",
      flagged: false,
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertFails(
    alice.collection("posts").doc("post_future").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorHandle: "alice",
      caption: "Future",
      mediaType: "text",
      feedType: "post",
      hashtags: [],
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      visibility: "public",
      flagged: false,
      createdAt: future(),
      updatedAt: future(),
    })
  );

  // Bob can like & comment and bump likesCount/commentsCount, NOT delete Alice's post
  await assertSucceeds(
    bob.collection("posts").doc("post_1").collection("likes").doc(BOB_UID).set({
      userId: BOB_UID,
      postId: "post_1",
      visibility: "public",
      createdAt: t,
    })
  );
  await assertSucceeds(
    bob.collection("posts").doc("post_1").update({
      likesCount: 1,
      updatedAt: past(),
    })
  );
  await assertSucceeds(
    bob.collection("posts").doc("post_1").collection("comments").doc("cmt_1").set({
      postId: "post_1",
      authorId: BOB_UID,
      authorName: "Bob",
      authorAvatarUrl: "",
      text: "Awesome reel!",
      visibility: "public",
      createdAt: t,
    })
  );
  await assertFails(bob.collection("posts").doc("post_1").delete());
});

test("Conversations, voice messages, and calls isolate members", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const eve = testEnv.authenticatedContext("eve_789").firestore();
  const t = past();
  const members = [ALICE_UID, BOB_UID];

  await assertSucceeds(
    alice.collection("conversations").doc("conv_1").set({
      memberUids: members,
      title: "Bob",
      peerName: "Bob",
      peerHandle: "bob",
      peerAvatarUrl: "",
      peerPhone: "",
      lastMessage: "Start chatting",
      lastMessageType: "text",
      createdAt: t,
      updatedAt: t,
    })
  );

  await assertSucceeds(
    alice.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").set({
      conversationId: "conv_1",
      memberUids: members,
      senderId: ALICE_UID,
      senderName: "Alice",
      text: "voice_note_path",
      messageType: "voice",
      mediaDurationSec: 5,
      createdAt: t,
    })
  );

  await assertSucceeds(bob.collection("conversations").where("memberUids", "array-contains", BOB_UID).get());
  await assertFails(eve.collection("conversations").doc("conv_1").get());
  await assertFails(
    eve.collection("conversations").doc("conv_1").collection("messages").doc("msg_eve").set({
      conversationId: "conv_1",
      memberUids: [ALICE_UID, BOB_UID],
      senderId: "eve_789",
      senderName: "Eve",
      text: "Intruder",
      messageType: "text",
      mediaDurationSec: 0,
      createdAt: t,
    })
  );
});

test("Reports enforce reporter creation and admin-only resolution with verified email", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const unverifiedAdmin = testEnv.authenticatedContext("spoof_admin", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const verifiedAdmin = testEnv.authenticatedContext("real_admin", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const t = past();

  await assertSucceeds(
    alice.collection("reports").doc("rpt_1").set({
      reporterId: ALICE_UID,
      targetType: "post",
      targetId: "post_1",
      reason: "Spam",
      details: "Looks like spam",
      status: "open",
      createdAt: t,
      updatedAt: t,
    })
  );

  await assertFails(alice.collection("reports").doc("rpt_1").update({ status: "resolved", updatedAt: past() }));
  await assertFails(unverifiedAdmin.collection("reports").doc("rpt_1").update({ status: "resolved", updatedAt: past() }));
  await assertSucceeds(verifiedAdmin.collection("reports").doc("rpt_1").update({ status: "resolved", updatedAt: past() }));
});
