const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";
const ADMIN_UID = "admin_uid_0";
const ADMIN_EMAIL = "Abhinendra81singh@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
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

test("Watch as Guest: can read public catalog only; private data and all writes are denied", async () => {
  const ts = pastDate(5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "Alice Creator",
      bio: "Bio",
      suspended: false,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("channels").doc("ch_pub").set({
      ownerId: ALICE_UID,
      name: "Alice Chill",
      handle: "alicechill",
      description: "Public channel",
      subscriberCount: 1,
      totalViews: 10,
      totalWatchSeconds: 100,
      suspended: false,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("channels").doc("ch_susp").set({
      ownerId: BOB_UID,
      name: "Suspended",
      handle: "suspendedch",
      description: "Suspended",
      subscriberCount: 0,
      totalViews: 0,
      totalWatchSeconds: 0,
      suspended: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("videos").doc("vid_pub").set({
      ownerId: ALICE_UID,
      channelId: "ch_pub",
      channelName: "Alice Chill",
      channelHandle: "alicechill",
      title: "Public Video",
      description: "Open to guests",
      category: "Music",
      tags: [],
      format: "VIDEO",
      visibility: "PUBLIC",
      videoUrl: "https://example.com/pub.mp4",
      chunkedInFirestore: false,
      chunkCount: 0,
      durationSeconds: 60,
      viewsCount: 1,
      watchSeconds: 10,
      likesCount: 0,
      dislikesCount: 0,
      commentsCount: 1,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("videos").doc("vid_pub").collection("comments").doc("c_pub").set({
      videoId: "vid_pub",
      videoVisibility: "PUBLIC",
      videoOwnerId: ALICE_UID,
      authorId: ALICE_UID,
      authorName: "Alice",
      text: "Welcome!",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("videos").doc("vid_priv").set({
      ownerId: ALICE_UID,
      channelId: "ch_pub",
      channelName: "Alice Chill",
      channelHandle: "alicechill",
      title: "Private Video",
      description: "Hidden",
      category: "Music",
      tags: [],
      format: "VIDEO",
      visibility: "PRIVATE",
      videoUrl: "https://example.com/priv.mp4",
      chunkedInFirestore: false,
      chunkCount: 0,
      durationSeconds: 30,
      viewsCount: 0,
      watchSeconds: 0,
      likesCount: 0,
      dislikesCount: 0,
      commentsCount: 0,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("stories").doc("st_pub").set({
      ownerId: ALICE_UID,
      channelId: "ch_pub",
      authorName: "Alice",
      mediaType: "PHOTO",
      mediaUrl: "https://example.com/st.jpg",
      caption: "Hi",
      active: true,
      expiresAtMillis: Date.now() + 3600000,
      viewCount: 0,
      createdAt: ts,
    });
    await db.collection("categories").doc("music").set({
      name: "Music",
      enabled: true,
      sortOrder: 1,
      createdAt: ts,
    });
  });

  const guestDb = testEnv.unauthenticatedContext().firestore();

  // Allowed public guest reads (matching exact Kotlin filters)
  await assertSucceeds(guestDb.collection("channels").where("suspended", "==", false).get());
  await assertSucceeds(guestDb.collection("videos").where("visibility", "==", "PUBLIC").get());
  await assertSucceeds(guestDb.collection("videos").doc("vid_pub").get());
  await assertSucceeds(
    guestDb.collection("videos").doc("vid_pub").collection("comments").where("videoVisibility", "==", "PUBLIC").get()
  );
  await assertSucceeds(guestDb.collection("stories").where("active", "==", true).get());
  await assertSucceeds(guestDb.collection("categories").where("enabled", "==", true).get());

  // Denied private/PII reads & unfiltered scraping
  await assertFails(guestDb.collection("users").doc(ALICE_UID).get());
  await assertFails(guestDb.collection("channels").doc("ch_susp").get());
  await assertFails(guestDb.collection("videos").doc("vid_priv").get());
  await assertFails(guestDb.collection("videos").get());
  await assertFails(guestDb.collection("subscriptions").where("subscriberId", "==", ALICE_UID).get());
  await assertFails(guestDb.collection("reports").where("reporterId", "==", ALICE_UID).get());

  // Denied all writes
  await assertFails(
    guestDb.collection("videos").doc("vid_pub").update({
      viewsCount: 2,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    guestDb.collection("videos").doc("vid_pub").collection("comments").doc("c_guest").set({
      videoId: "vid_pub",
      videoVisibility: "PUBLIC",
      videoOwnerId: ALICE_UID,
      authorId: "guest",
      authorName: "Guest",
      text: "Blocked",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("UserProfile: owner create/update works; cross-user and self-suspend fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "Alice Creator",
      bio: "Making chill videos",
      suspended: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject ghost field & self-suspension
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      suspended: true,
      updatedAt: pastDate(500),
    })
  );

  // Valid owner update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      username: "Alice Hub",
      bio: "Updated bio",
      updatedAt: pastDate(500),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      username: "Hijacked",
      updatedAt: pastDate(200),
    })
  );
});

test("Channels, handles, and Videos: creation, public listing, private isolation, and edits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  // Reserve handle & create channel
  await assertSucceeds(
    aliceDb.collection("handles").doc("alicechill").set({
      channelId: "ch_alice",
      ownerId: ALICE_UID,
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("channels").doc("ch_alice").set({
      ownerId: ALICE_UID,
      name: "Alice Chill",
      handle: "alicechill",
      description: "Lo-fi & travel reels",
      subscriberCount: 0,
      totalViews: 0,
      totalWatchSeconds: 0,
      suspended: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Create PUBLIC video & PRIVATE video
  await assertSucceeds(
    aliceDb.collection("videos").doc("vid_pub").set({
      ownerId: ALICE_UID,
      channelId: "ch_alice",
      channelName: "Alice Chill",
      channelHandle: "alicechill",
      title: "Midnight Coding Session",
      description: "Chill beats and Kotlin",
      category: "Tech",
      tags: ["kotlin", "coding"],
      format: "VIDEO",
      visibility: "PUBLIC",
      videoUrl: "https://example.com/vid.mp4",
      chunkedInFirestore: false,
      chunkCount: 0,
      durationSeconds: 180,
      viewsCount: 0,
      watchSeconds: 0,
      likesCount: 0,
      dislikesCount: 0,
      commentsCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("videos").doc("vid_priv").set({
      ownerId: ALICE_UID,
      channelId: "ch_alice",
      channelName: "Alice Chill",
      channelHandle: "alicechill",
      title: "Draft Vlog",
      description: "Private draft",
      category: "Vlogs",
      tags: [],
      format: "SHORT",
      visibility: "PRIVATE",
      videoUrl: "https://example.com/short.mp4",
      chunkedInFirestore: false,
      chunkCount: 0,
      durationSeconds: 30,
      viewsCount: 0,
      watchSeconds: 0,
      likesCount: 0,
      dislikesCount: 0,
      commentsCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Unfiltered videos query must fail (rules are not filters)
  await assertFails(bobDb.collection("videos").get());

  // Public query succeeds for Bob
  await assertSucceeds(bobDb.collection("videos").where("visibility", "==", "PUBLIC").get());

  // Bob cannot get Alice's PRIVATE video
  await assertFails(bobDb.collection("videos").doc("vid_priv").get());

  // Alice can query all her own videos (including PRIVATE)
  await assertSucceeds(aliceDb.collection("videos").where("ownerId", "==", ALICE_UID).get());

  // Bob can increment view & like counts within bounds, but cannot change title
  await assertSucceeds(
    bobDb.collection("videos").doc("vid_pub").update({
      viewsCount: 1,
      watchSeconds: 45,
      likesCount: 1,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("videos").doc("vid_pub").update({
      title: "Hacked Title",
      updatedAt: pastDate(500),
    })
  );
});

test("Reactions, Comments, Stories, Subscriptions, Notifications, and Playlists", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(4000);

  // Bob reacts & comments on Alice's public video
  await assertSucceeds(
    bobDb.collection("videos").doc("vid_pub").collection("reactions").doc(BOB_UID).set({
      userId: BOB_UID,
      type: "LIKE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("videos").doc("vid_pub").collection("comments").doc("c_1").set({
      videoId: "vid_pub",
      videoVisibility: "PUBLIC",
      videoOwnerId: ALICE_UID,
      authorId: BOB_UID,
      authorName: "Bob Viewer",
      text: "Awesome editing!",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    bobDb
      .collection("videos")
      .doc("vid_pub")
      .collection("comments")
      .where("videoVisibility", "==", "PUBLIC")
      .get()
  );

  // Alice creates a 24h story; Bob views it
  await assertSucceeds(
    aliceDb.collection("stories").doc("st_1").set({
      ownerId: ALICE_UID,
      channelId: "ch_alice",
      authorName: "Alice Chill",
      mediaType: "PHOTO",
      mediaUrl: "https://example.com/story.jpg",
      caption: "Studio setup",
      active: true,
      expiresAtMillis: Date.now() + 86400000,
      viewCount: 0,
      createdAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("stories").where("active", "==", true).get());
  await assertSucceeds(
    bobDb.collection("stories").doc("st_1").collection("views").doc(BOB_UID).set({
      storyOwnerId: ALICE_UID,
      viewerId: BOB_UID,
      viewerName: "Bob Viewer",
      viewedAt: ts,
    })
  );

  // Alice can list her story's viewers; Bob cannot list other viewers
  await assertSucceeds(
    aliceDb
      .collection("stories")
      .doc("st_1")
      .collection("views")
      .where("storyOwnerId", "==", ALICE_UID)
      .get()
  );
  await assertFails(
    bobDb
      .collection("stories")
      .doc("st_1")
      .collection("views")
      .where("storyOwnerId", "==", ALICE_UID)
      .get()
  );

  // Bob subscribes to Alice & notifies Alice
  await assertSucceeds(
    bobDb.collection("subscriptions").doc(`${BOB_UID}_ch_alice`).set({
      subscriberId: BOB_UID,
      channelId: "ch_alice",
      channelOwnerId: ALICE_UID,
      channelName: "Alice Chill",
      channelHandle: "alicechill",
      createdAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("subscriptions").where("subscriberId", "==", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n_1").set({
      recipientId: ALICE_UID,
      actorId: BOB_UID,
      actorName: "Bob Viewer",
      type: "SUBSCRIBER",
      targetId: "ch_alice",
      message: "Bob Viewer subscribed to Alice Chill",
      read: false,
      createdAt: ts,
    })
  );

  // Alice reads & marks notification read; Bob cannot read Alice's notifications
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notifications").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("notifications").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n_1").update({
      read: true,
    })
  );

  // Bob creates & updates his playlist
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("playlists").doc("pl_1").set({
      ownerId: BOB_UID,
      title: "Watch Later",
      description: "Saved chill clips",
      videoIds: ["vid_pub"],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("playlists").get());
});

test("Admin Panel & Email Spoofing Protection", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  const realAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const ts = pastDate(2000);

  // Spoofed unverified admin email cannot create categories
  await assertFails(
    spoofedAdminDb.collection("categories").doc("music").set({
      name: "Music",
      enabled: true,
      sortOrder: 1,
      createdAt: ts,
    })
  );

  // Verified admin creates category
  await assertSucceeds(
    realAdminDb.collection("categories").doc("music").set({
      name: "Music",
      enabled: true,
      sortOrder: 1,
      createdAt: ts,
    })
  );

  // Regular user can list enabled categories, cannot write
  await assertSucceeds(bobDb.collection("categories").where("enabled", "==", true).get());
  await assertFails(
    bobDb.collection("categories").doc("gaming").set({
      name: "Gaming",
      enabled: true,
      sortOrder: 2,
      createdAt: ts,
    })
  );

  // Bob submits a report; only Admin can review/update it
  await assertSucceeds(
    bobDb.collection("reports").doc("rep_1").set({
      reporterId: BOB_UID,
      targetType: "VIDEO",
      targetId: "vid_pub",
      targetTitle: "Midnight Coding Session",
      reason: "Misleading metadata",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("reports").doc("rep_1").update({
      status: "DISMISSED",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    realAdminDb.collection("reports").doc("rep_1").update({
      status: "REVIEWED",
      updatedAt: pastDate(500),
    })
  );
});
