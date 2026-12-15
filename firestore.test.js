const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert");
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

function baseVideoPost(authorId, now = new Date(Date.now() - 2000)) {
  return {
    authorId,
    authorName: "alice",
    authorAvatar: "https://example.com/a.jpg",
    authorVerified: false,
    type: "video",
    mediaUrl: "https://firebasestorage.googleapis.com/v0/b/test/o/posts%2Fvideo.mp4",
    videoUrl: "https://firebasestorage.googleapis.com/v0/b/test/o/posts%2Fvideo.mp4",
    caption: "Morning run clip",
    hashtags: ["lyvel", "video"],
    visibility: "public",
    likesCount: 0,
    commentsCount: 0,
    sharesCount: 0,
    repostsCount: 0,
    viewsCount: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function baseImagePost(authorId, visibility = "public", now = new Date(Date.now() - 2000)) {
  return {
    authorId,
    authorName: "alice",
    type: "image",
    mediaUrl: "https://example.com/pic.jpg",
    caption: "Sunset shot",
    visibility,
    likesCount: 0,
    commentsCount: 0,
    sharesCount: 0,
    repostsCount: 0,
    viewsCount: 0,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot read or write posts, live sessions, or chats", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("posts").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("posts").doc("post_1").set(baseImagePost(ALICE_UID)));
  await assertFails(unauthDb.collection("live_sessions").where("active", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("chats").get());
});

test("Posts: valid video and image creates succeed; missing videoUrl or ghost field or spoofed author fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // Valid video post
  await assertSucceeds(aliceDb.collection("posts").doc("post_video_1").set(baseVideoPost(ALICE_UID, past)));

  // Valid image post
  await assertSucceeds(aliceDb.collection("posts").doc("post_img_1").set(baseImagePost(ALICE_UID, "public", past)));

  // Reject video post missing videoUrl
  const missingVideoUrl = baseVideoPost(ALICE_UID, past);
  delete missingVideoUrl.videoUrl;
  await assertFails(aliceDb.collection("posts").doc("post_bad_video").set(missingVideoUrl));

  // Reject spoofed authorId
  await assertFails(aliceDb.collection("posts").doc("post_spoof").set(baseImagePost(BOB_UID, "public", past)));

  // Reject shadow/ghost field (including @DocumentId 'id')
  await assertFails(
    aliceDb.collection("posts").doc("post_ghost").set({
      ...baseImagePost(ALICE_UID, "public", past),
      id: "post_ghost",
    })
  );

  // Valid image post with learnCategory and ageRestricted
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_learn_1").set({
      ...baseVideoPost(ALICE_UID, past),
      learnCategory: "farming",
      ageRestricted: false,
    })
  );

  // Reject invalid learnCategory enum
  await assertFails(
    aliceDb.collection("posts").doc("post_bad_learn").set({
      ...baseImagePost(ALICE_UID, "public", past),
      learnCategory: "invalid_topic",
    })
  );

  // Reject future client timestamp
  await assertFails(
    aliceDb.collection("posts").doc("post_future").set(
      baseImagePost(ALICE_UID, "public", new Date(Date.now() + 60000))
    )
  );
});

test("Posts: filtered public query succeeds; unfiltered query and private cross-user read fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("posts").doc("pub_1").set(baseImagePost(ALICE_UID, "public", past)));
  await assertSucceeds(aliceDb.collection("posts").doc("priv_1").set(baseImagePost(ALICE_UID, "private", past)));

  // Filtered query matches rule
  await assertSucceeds(bobDb.collection("posts").where("visibility", "==", "public").get());
  await assertSucceeds(aliceDb.collection("posts").where("authorId", "==", ALICE_UID).get());

  // Unfiltered list query rejected
  await assertFails(bobDb.collection("posts").get());

  // Private post read/delete by Bob rejected
  await assertFails(bobDb.collection("posts").doc("priv_1").get());
  await assertFails(bobDb.collection("posts").doc("pub_1").delete());

  // Engagement counter update (real-time views/likes) succeeds on public post; immutable field edit rejected
  await assertSucceeds(
    bobDb.collection("posts").doc("pub_1").update({
      viewsCount: 1,
      likesCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("posts").doc("pub_1").update({
      caption: "Hacked caption",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reading a missing post doc returns null cleanly instead of PERMISSION_DENIED
  await assertSucceeds(bobDb.collection("posts").doc("missing_demo_post").get());

  // Legacy seeded public post with nullable fields or missing createdAt still allows counter increment
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("posts").doc("lyvel_post_1").set({
      authorId: "lyvel_official",
      authorName: "LYVEL Official",
      type: "image",
      mediaUrl: "https://images.unsplash.com/photo-1694786001018-b43efc0a7983?w=1080",
      caption: "Welcome to LYVEL!",
      location: null,
      visibility: "public",
      likesCount: 342,
      commentsCount: 28,
      sharesCount: 0,
      viewsCount: 1520,
    });
  });
  await assertSucceeds(
    bobDb.collection("posts").doc("lyvel_post_1").update({
      viewsCount: 1521,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Text post with fontPreset & textBackgroundPreset succeeds
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_text_1").set({
      authorId: ALICE_UID,
      authorName: "alice",
      type: "text",
      mediaUrl: "",
      caption: "Hello Kenya!",
      visibility: "public",
      fontPreset: "BOLD",
      textBackgroundPreset: "SUNSET",
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      repostsCount: 0,
      viewsCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Owner can delete their own post
  await assertSucceeds(aliceDb.collection("posts").doc("pub_1").delete());
});

test("Live sessions: real-time viewers/comments work while active and restrict host controls", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("live_sessions").doc("live_1").set({
      hostId: ALICE_UID,
      hostUsername: "alice",
      hostAvatar: "",
      hostVerified: false,
      title: "Morning Live",
      viewersCount: 1,
      reactionsCount: 0,
      active: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(bobDb.collection("live_sessions").where("active", "==", true).get());
  await assertFails(bobDb.collection("live_sessions").get());

  // Bob can update viewersCount and reactionsCount while active, but cannot end Alice's stream
  await assertSucceeds(
    bobDb.collection("live_sessions").doc("live_1").update({
      viewersCount: 2,
      reactionsCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("live_sessions").doc("live_1").update({
      active: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob can post a live comment on active session
  await assertSucceeds(
    bobDb.collection("live_sessions").doc("live_1").collection("comments").doc("lc_1").set({
      sessionId: "live_1",
      senderId: BOB_UID,
      senderUsername: "bob",
      senderAvatar: "",
      senderVerified: false,
      message: "Hello live!",
      sessionActive: true,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Host ends broadcast
  await assertSucceeds(
    aliceDb.collection("live_sessions").doc("live_1").update({
      active: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("User chats and messages enforce strict owner isolation and read/unread toggles", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_1").set({
      userId: ALICE_UID,
      otherUserId: "user_1",
      otherUsername: "elena_vogue",
      otherFullName: "Elena",
      lastMessage: "Hey!",
      lastTimestampMs: Date.now() - 1000,
      unreadCount: 1,
      online: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_1").collection("messages").doc("msg_1").set({
      userId: ALICE_UID,
      chatId: "chat_1",
      senderId: "user_1",
      senderName: "elena_vogue",
      text: "Hey!",
      read: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Mark message read + unread count 0
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_1").collection("messages").doc("msg_1").update({
      read: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_1").update({
      unreadCount: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("chats").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_1").collection("messages").get()
  );
});

test("Stories: 24h photo & video stories enforce schema, public visibility query, reactions, and delete ownership", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 4000);
  const expiresAtMs = Date.now() + 86400000;

  await assertFails(unauthDb.collection("stories").where("visibility", "==", "public").get());

  // Valid photo story
  await assertSucceeds(
    aliceDb.collection("stories").doc("story_photo_1").set({
      authorId: ALICE_UID,
      authorName: "alice",
      authorAvatar: "https://example.com/a.jpg",
      authorVerified: false,
      mediaType: "image",
      mediaUrl: "https://example.com/story.jpg",
      caption: "24h moment",
      stickers: ["New Story"],
      musicTrack: "Golden Hour",
      visibility: "public",
      likesCount: 0,
      viewsCount: 0,
      expiresAtMs,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Valid video story
  await assertSucceeds(
    aliceDb.collection("stories").doc("story_video_1").set({
      authorId: ALICE_UID,
      authorName: "alice",
      mediaType: "video",
      mediaUrl: "https://example.com/story.mp4",
      videoUrl: "https://example.com/story.mp4",
      caption: "Clip",
      visibility: "public",
      likesCount: 0,
      viewsCount: 0,
      expiresAtMs,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject video story missing videoUrl
  await assertFails(
    aliceDb.collection("stories").doc("story_bad_video").set({
      authorId: ALICE_UID,
      authorName: "alice",
      mediaType: "video",
      mediaUrl: "https://example.com/story.mp4",
      caption: "Clip",
      visibility: "public",
      likesCount: 0,
      viewsCount: 0,
      expiresAtMs,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject spoofed authorId and @DocumentId 'id' ghost field
  await assertFails(
    aliceDb.collection("stories").doc("story_spoof").set({
      authorId: BOB_UID,
      authorName: "bob",
      mediaType: "image",
      mediaUrl: "https://example.com/story.jpg",
      caption: "Spoof",
      visibility: "public",
      likesCount: 0,
      viewsCount: 0,
      expiresAtMs,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("stories").doc("story_ghost").set({
      id: "story_ghost",
      authorId: ALICE_UID,
      authorName: "alice",
      mediaType: "image",
      mediaUrl: "https://example.com/story.jpg",
      caption: "Ghost",
      visibility: "public",
      likesCount: 0,
      viewsCount: 0,
      expiresAtMs,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Filtered list query succeeds; unfiltered query fails
  await assertSucceeds(bobDb.collection("stories").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("stories").get());

  // Bob can increment likesCount/viewsCount but cannot hijack caption or delete Alice's story
  await assertSucceeds(
    bobDb.collection("stories").doc("story_photo_1").update({
      likesCount: 1,
      viewsCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("stories").doc("story_photo_1").update({
      caption: "Edited",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("stories").doc("story_photo_1").delete());

  // Author can delete own story
  await assertSucceeds(aliceDb.collection("stories").doc("story_photo_1").delete());
});

test("Shared chats: participants only, senderId enforced, no editing/deleting others messages, max 2000 chars, server-side block", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext("carol_789").firestore();
  const past = new Date(Date.now() - 5000);
  const chatId = "dm_alice_123_bob_456";
  const participants = [ALICE_UID, BOB_UID];

  // Unauthenticated access denied
  await assertFails(unauthDb.collection("chats").where("participantIds", "array-contains", ALICE_UID).get());

  // First-time pre-create get() and message queries succeed even when chat/user/blockedUsers docs do not exist yet
  await assertSucceeds(aliceDb.collection("chats").doc(chatId).get());
  await assertSucceeds(aliceDb.collection("chats").doc(chatId).collection("messages").doc("msg_0").get());
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").where("participantIds", "array-contains", ALICE_UID).get()
  );

  // Alice creates shared chat with Bob
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).set({
      participantIds: participants,
      participantProfiles: {
        [ALICE_UID]: { username: "alice", fullName: "Alice", avatarUrl: "", verified: false },
        [BOB_UID]: { username: "bob", fullName: "Bob", avatarUrl: "", verified: false },
      },
      groupThread: false,
      lastMessage: "Hey Bob!",
      lastSenderId: ALICE_UID,
      lastTimestampMs: Date.now() - 1000,
      unreadCounts: { [ALICE_UID]: 0, [BOB_UID]: 1 },
      mutedBy: [],
      hiddenFor: [],
      createdAt: past,
      updatedAt: past,
    })
  );

  // First-time get() on non-existent message inside existing chat succeeds for participant, fails for Carol
  await assertSucceeds(aliceDb.collection("chats").doc(chatId).collection("messages").doc("msg_1").get());
  await assertFails(carolDb.collection("chats").doc(chatId).collection("messages").doc("msg_1").get());

  // Carol (non-participant) cannot read or list Alice/Bob's chat or messages
  await assertFails(carolDb.collection("chats").doc(chatId).get());
  await assertFails(carolDb.collection("chats").where("participantIds", "array-contains", ALICE_UID).get());
  await assertFails(
    carolDb.collection("chats").doc(chatId).collection("messages").doc("msg_carol").set({
      chatId,
      participantIds: participants,
      senderId: "carol_789",
      senderName: "carol",
      text: "Intruder",
      read: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Alice cannot spoof Bob's senderId
  await assertFails(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("msg_spoof").set({
      chatId,
      participantIds: participants,
      senderId: BOB_UID,
      senderName: "bob",
      text: "Spoofed!",
      read: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject messages > 2000 chars or local file/content URI
  await assertFails(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("msg_long").set({
      chatId,
      participantIds: participants,
      senderId: ALICE_UID,
      senderName: "alice",
      text: "a".repeat(2001),
      read: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("msg_local_uri").set({
      chatId,
      participantIds: participants,
      senderId: ALICE_UID,
      senderName: "alice",
      text: "",
      mediaUrl: "content://media/external/images/1",
      mediaType: "image",
      read: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Alice sends valid message
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("msg_1").set({
      chatId,
      participantIds: participants,
      senderId: ALICE_UID,
      senderName: "alice",
      text: "Hey Bob!",
      read: false,
      readBy: [ALICE_UID],
      deliveredTo: [ALICE_UID],
      deletedFor: [],
      deletedForEveryone: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob can query and read messages, and mark read / react
  await assertSucceeds(
    bobDb.collection("chats").doc(chatId).collection("messages").where("participantIds", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("chats").doc(chatId).collection("messages").doc("msg_1").update({
      read: true,
      readBy: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob CANNOT edit text or delete Alice's message
  await assertFails(
    bobDb.collection("chats").doc(chatId).collection("messages").doc("msg_1").update({
      text: "Tampered text",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("chats").doc(chatId).collection("messages").doc("msg_1").update({
      deletedForEveryone: true,
      text: "This message was deleted",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("chats").doc(chatId).collection("messages").doc("msg_1").delete());

  // Alice CAN delete her own message for everyone
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("msg_1").update({
      text: "This message was deleted",
      deletedForEveryone: true,
      mediaUrl: null,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice blocks Bob server-side
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("blockedUsers").doc(BOB_UID).set({
      blockedUserId: BOB_UID,
      blockedByUserId: ALICE_UID,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Bob CANNOT send a message or update chat lastMessage after being blocked
  await assertFails(
    bobDb.collection("chats").doc(chatId).collection("messages").doc("msg_blocked").set({
      chatId,
      participantIds: participants,
      senderId: BOB_UID,
      senderName: "bob",
      text: "Blocked attempt",
      read: false,
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("chats").doc(chatId).update({
      lastMessage: "Blocked update",
      lastSenderId: BOB_UID,
      lastTimestampMs: Date.now(),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice unblocks Bob -> Bob can send again
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("blockedUsers").doc(BOB_UID).delete()
  );
  await assertSucceeds(
    bobDb.collection("chats").doc(chatId).collection("messages").doc("msg_unblocked").set({
      chatId,
      participantIds: participants,
      senderId: BOB_UID,
      senderName: "bob",
      text: "Glad we are unblocked!",
      read: false,
      createdAt: new Date(Date.now() - 300),
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("User profiles (FCM token), moderation reports, and junior evyl sole-admin access rules work securely", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const devDb = testEnv.authenticatedContext("dev_uid", { email: "lyveloficialdeveloper@lyvel.app", email_verified: false }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid", { email: "juniorevyl@gmail.com", email_verified: false }).firestore();
  const past = new Date(Date.now() - 5000);

  // Owner creates profile with FCM token; Bob and Developer cannot read Alice's private user doc or list users
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      id: ALICE_UID,
      username: "alice",
      fullName: "Alice",
      email: "alice@example.com",
      fcmToken: "token_abc_123",
      notificationsEnabled: true,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(devDb.collection("users").get());

  // Alice refreshes and clears FCM token
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fcmToken: null,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice creates a moderation report from inside chat
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      entityId: "msg_1",
      entityType: "MESSAGE",
      entityPreview: "Spam link",
      reportedByUserId: ALICE_UID,
      reportedByUserName: "alice",
      targetUserId: BOB_UID,
      chatId: "dm_alice_123_bob_456",
      reason: "Spam",
      status: "PENDING",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob and Developer cannot read all reports, resolve reports, or suspend users/posts
  await assertFails(bobDb.collection("reports").doc("rep_1").get());
  await assertFails(
    devDb.collection("reports").doc("rep_1").update({
      status: "RESOLVED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    bobDb.collection("suspended_users").doc(BOB_UID).set({ userId: BOB_UID })
  );
  await assertFails(
    devDb.collection("suspended_posts").doc("post_1").set({ postId: "post_1" })
  );

  // Admin junior evyl can list users, read all reports, resolve reports, and suspend users/posts
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(adminDb.collection("reports").get());
  await assertSucceeds(
    adminDb.collection("reports").doc("rep_1").update({
      status: "RESOLVED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(
    adminDb.collection("suspended_users").doc(BOB_UID).set({ userId: BOB_UID })
  );
  await assertSucceeds(
    adminDb.collection("suspended_posts").doc("post_1").set({ postId: "post_1" })
  );
});

test("Follow & Unfollow: users can only write their own follow docs, cannot self-follow or spoof others", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);

  // Alice follows Bob (batch write to Bob/followers/Alice and Alice/following/Bob)
  const followBatch = aliceDb.batch();
  followBatch.set(aliceDb.collection("users").doc(BOB_UID).collection("followers").doc(ALICE_UID), {
    followerId: ALICE_UID,
    targetUserId: BOB_UID,
    createdAt: past,
  });
  followBatch.set(aliceDb.collection("users").doc(ALICE_UID).collection("following").doc(BOB_UID), {
    followerId: ALICE_UID,
    targetUserId: BOB_UID,
    createdAt: past,
  });
  await assertSucceeds(followBatch.commit());

  // Prevent self-follow
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("followers").doc(ALICE_UID).set({
      followerId: ALICE_UID,
      targetUserId: ALICE_UID,
      createdAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("following").doc(ALICE_UID).set({
      followerId: ALICE_UID,
      targetUserId: ALICE_UID,
      createdAt: past,
    })
  );

  // Alice cannot write Bob's following list or forge Carol following Bob
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("following").doc(ALICE_UID).set({
      followerId: ALICE_UID,
      targetUserId: ALICE_UID,
      createdAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("followers").doc("carol_789").set({
      followerId: "carol_789",
      targetUserId: BOB_UID,
      createdAt: past,
    })
  );

  // Bob cannot delete Alice's following doc
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("following").doc(BOB_UID).delete()
  );

  // Alice can read follow docs and unfollow Bob atomically
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("following").get());
  await assertSucceeds(aliceDb.collection("users").doc(BOB_UID).collection("followers").get());

  const unfollowBatch = aliceDb.batch();
  unfollowBatch.delete(aliceDb.collection("users").doc(BOB_UID).collection("followers").doc(ALICE_UID));
  unfollowBatch.delete(aliceDb.collection("users").doc(ALICE_UID).collection("following").doc(BOB_UID));
  await assertSucceeds(unfollowBatch.commit());
});

test("Persistent post likes, comment likes, reactedBy, and public_profiles presence updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);

  // Alice creates a public profile, then updates only online + lastSeenMs
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      id: ALICE_UID,
      username: "alice",
      fullName: "Alice",
      online: true,
      lastSeenMs: Date.now() - 1000,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      online: false,
      lastSeenMs: Date.now(),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Bob cannot update Alice's presence
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      online: false,
      lastSeenMs: Date.now(),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice creates a public post and a comment
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_like_test").set({
      authorId: ALICE_UID,
      authorName: "alice",
      type: "image",
      mediaUrl: "https://res.cloudinary.com/demo/image/upload/sample.jpg",
      caption: "Like persistence check",
      visibility: "public",
      likesCount: 0,
      commentsCount: 1,
      sharesCount: 0,
      repostsCount: 0,
      viewsCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_like_test").collection("comments").doc("comment_1").set({
      postId: "post_like_test",
      authorId: ALICE_UID,
      authorName: "alice",
      text: "First comment!",
      likesCount: 0,
      postVisibility: "public",
      postAuthorId: ALICE_UID,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob likes Alice's post via atomic batch (post/likes + user/likedPosts + counter)
  const likePostBatch = bobDb.batch();
  likePostBatch.set(
    bobDb.collection("posts").doc("post_like_test").collection("likes").doc(BOB_UID),
    {
      userId: BOB_UID,
      postId: "post_like_test",
      postAuthorId: ALICE_UID,
      likerName: "bob",
      likerAvatar: "",
      createdAt: past,
    }
  );
  likePostBatch.set(
    bobDb.collection("users").doc(BOB_UID).collection("likedPosts").doc("post_like_test"),
    {
      userId: BOB_UID,
      postId: "post_like_test",
      createdAt: past,
    }
  );
  likePostBatch.update(bobDb.collection("posts").doc("post_like_test"), {
    likesCount: 1,
    updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(likePostBatch.commit());

  // Bob cannot forge a like doc under Alice's uid
  await assertFails(
    bobDb.collection("posts").doc("post_like_test").collection("likes").doc(ALICE_UID).set({
      userId: ALICE_UID,
      postId: "post_like_test",
      postAuthorId: ALICE_UID,
      likerName: "alice",
      createdAt: past,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("likedPosts").doc("post_like_test").set({
      userId: ALICE_UID,
      postId: "post_like_test",
      createdAt: past,
    })
  );

  // Bob likes Alice's comment atomically (comment/likes + user/likedComments + counter)
  const likeCommentBatch = bobDb.batch();
  likeCommentBatch.set(
    bobDb.collection("posts").doc("post_like_test").collection("comments").doc("comment_1").collection("likes").doc(BOB_UID),
    {
      userId: BOB_UID,
      postId: "post_like_test",
      commentId: "comment_1",
      commentAuthorId: ALICE_UID,
      likerName: "bob",
      likerAvatar: "",
      createdAt: past,
    }
  );
  likeCommentBatch.set(
    bobDb.collection("users").doc(BOB_UID).collection("likedComments").doc("comment_1"),
    {
      userId: BOB_UID,
      postId: "post_like_test",
      commentId: "comment_1",
      createdAt: past,
    }
  );
  likeCommentBatch.update(
    bobDb.collection("posts").doc("post_like_test").collection("comments").doc("comment_1"),
    {
      likesCount: 1,
      updatedAt: new Date(Date.now() - 500),
    }
  );
  await assertSucceeds(likeCommentBatch.commit());

  // Bob can read his own likedPosts and likedComments, Alice cannot read Bob's private liked lists
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).collection("likedPosts").get());
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).collection("likedComments").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("likedPosts").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("likedComments").get());

  // Message reactionEmoji + reactedBy update passes rules
  const chatId = "dm_alice_bob_react";
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).set({
      participantIds: [ALICE_UID, BOB_UID],
      lastMessage: "Hi",
      lastSenderId: ALICE_UID,
      lastTimestampMs: Date.now() - 2000,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("m1").set({
      chatId,
      participantIds: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      senderName: "alice",
      text: "Hi Bob",
      read: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    bobDb.collection("chats").doc(chatId).collection("messages").doc("m1").update({
      reactionEmoji: "🔥",
      reactedBy: BOB_UID,
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("Real-time presence: status, lastSeen serverTimestamp, and cross-user visibility", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date();

  // Create public profile with presence fields
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      id: ALICE_UID,
      username: "alice",
      fullName: "Alice User",
      online: true,
      status: "online",
      lastSeen: now,
      lastSeenMs: Date.now(),
      updatedAt: now,
    })
  );

  // Bob can read Alice's presence
  const aliceProfileSnap = await assertSucceeds(
    bobDb.collection("public_profiles").doc(ALICE_UID).get()
  );
  assert.equal(aliceProfileSnap.data().status, "online");

  // Alice goes offline immediately on background/logout
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      online: false,
      status: "offline",
      lastSeen: new Date(),
      lastSeenMs: Date.now(),
      updatedAt: new Date(),
    })
  );

  // Alice updates user-level presence map
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      id: ALICE_UID,
      username: "alice",
      fullName: "Alice User",
      presence: {
        status: "offline",
        lastSeen: new Date(),
        lastSeenMs: Date.now(),
      },
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Voice note audio messages and persistent user notifications rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);
  const chatId = "dm_alice_bob_voice";

  // Create shared chat + voice note audio message
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).set({
      participantIds: [ALICE_UID, BOB_UID],
      lastMessage: "🎤 Voice message",
      lastSenderId: ALICE_UID,
      lastTimestampMs: Date.now() - 1000,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("voice_1").set({
      chatId,
      participantIds: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      senderName: "alice",
      text: "",
      mediaUrl: "https://res.cloudinary.com/demo/video/upload/v1/lyvel_chats/voice_1.m4a",
      mediaType: "audio",
      read: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Alice notifies Bob on follow
  const notifRef = aliceDb.collection("users").doc(BOB_UID).collection("notifications").doc(`follow_${ALICE_UID}`);
  await assertSucceeds(
    notifRef.set({
      type: "FOLLOW",
      actorId: ALICE_UID,
      actorName: "alice",
      actorAvatar: "",
      actorVerified: false,
      message: "started following you",
      targetUserId: ALICE_UID,
      read: false,
      createdAtMs: Date.now() - 500,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Alice cannot read Bob's notifications or forge Bob as actor
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("notifications").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("notifications").doc("forged").set({
      type: "FOLLOW",
      actorId: BOB_UID,
      actorName: "bob",
      message: "forged",
      read: false,
      createdAtMs: Date.now(),
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob can list and mark his notification read
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).collection("notifications").get());
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("notifications").doc(`follow_${ALICE_UID}`).update({
      read: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Username lookup: public get allowed for login, create requires auth and matching uid", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 2000);

  // Unauthenticated can get a specific username for login resolution
  await assertSucceeds(unauthDb.collection("usernames").doc("alice").get());
  // Unauthenticated cannot list usernames
  await assertFails(unauthDb.collection("usernames").get());

  // Authenticated user creates their own username doc
  await assertSucceeds(
    aliceDb.collection("usernames").doc("alice_unique").set({
      uid: ALICE_UID,
      email: "alice_unique@lyvel.app",
      createdAt: past,
    })
  );

  // User cannot forge another user's uid in usernames
  await assertFails(
    aliceDb.collection("usernames").doc("bob_spoof").set({
      uid: BOB_UID,
      email: "bob_spoof@lyvel.app",
      createdAt: past,
    })
  );
});

test("Kenyan school post tags and study_groups rules allow join, message, and block spoofing", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);

  // KCSE, Kiswahili, Maths tags are valid on posts
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_kcse_1").set({
      ...baseImagePost(ALICE_UID, "public", past),
      learnCategory: "kcse",
      hashtags: ["#kcse", "#kenya"],
    })
  );
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_kiswahili_1").set({
      ...baseImagePost(ALICE_UID, "public", past),
      learnCategory: "kiswahili",
    })
  );
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_maths_1").set({
      ...baseImagePost(ALICE_UID, "public", past),
      learnCategory: "maths",
    })
  );

  // Unauthenticated access to study_groups denied
  await assertFails(unauthDb.collection("study_groups").get());

  // Alice creates a Kenyan study group
  await assertSucceeds(
    aliceDb.collection("study_groups").doc("sg_test_maths").set({
      name: "Alliance High • KCSE Maths",
      schoolName: "Alliance High School",
      subjectKey: "maths",
      subjectLabel: "Maths",
      level: "Form 4 • KCSE",
      description: "Daily quadratic & trigonometry practice",
      creatorId: ALICE_UID,
      memberIds: [ALICE_UID],
      membersCount: 1,
      lastMessage: "Welcome!",
      lastTimestampMs: Date.now() - 1000,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob joins the study group and posts a study message
  await assertSucceeds(
    bobDb.collection("study_groups").doc("sg_test_maths").update({
      memberIds: [ALICE_UID, BOB_UID],
      membersCount: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    bobDb.collection("study_groups").doc("sg_test_maths").collection("messages").doc("m_1").set({
      groupId: "sg_test_maths",
      senderId: BOB_UID,
      senderName: "bob",
      senderAvatar: "",
      text: "Check Paper 2 question 4!",
      timestampMs: Date.now() - 400,
      createdAt: new Date(Date.now() - 400),
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Bob cannot spoof Alice's senderId or delete Alice's group
  await assertFails(
    bobDb.collection("study_groups").doc("sg_test_maths").collection("messages").doc("m_spoof").set({
      groupId: "sg_test_maths",
      senderId: ALICE_UID,
      senderName: "alice",
      text: "Spoofed!",
      createdAt: new Date(Date.now() - 300),
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(bobDb.collection("study_groups").doc("sg_test_maths").delete());
});







