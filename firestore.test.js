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
const ADMIN_UID = "admin_razib";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: "mdrazibhosenm@gmail.com",
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: "mdrazibhosenm@gmail.com",
    email_verified: false,
  });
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("public_profiles").where("accountStatus", "==", "ACTIVE").get());
  await assertFails(unauthDb.collection("posts").where("moderationStatus", "==", "APPROVED").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("User provisioning & PII isolation: Alice creates her profile & private wallet; Bob cannot read Alice PII", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "AliceGamer",
      coinBalance: 500,
      totalEarnedCoins: 500,
      totalSpentCoins: 0,
      faceVerified: false,
      accountStatus: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "AliceGamer",
      bio: "Pro Ludo player",
      occupation: "Gamer",
      location: "Dhaka",
      crownStyle: "ROYAL_GOLD",
      faceVerified: false,
      verificationBadge: "NONE",
      accountStatus: "ACTIVE",
      warningCount: 0,
      preferredLanguage: "en",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read Alice's private /users/{uid} PII or list /users
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // Alice cannot self-escalate accountStatus or warningCount or verificationBadge to ADMIN
  await assertFails(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      verificationBadge: "ADMIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice CAN complete face verification and update her bio/crown
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      faceVerified: true,
      verificationBadge: "VERIFIED",
      crownStyle: "CYBER_NEON",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Email spoofing test: unverified admin email is rejected from admin operations", async () => {
  const spoofDb = spoofedAdminContext().firestore();
  const verifiedAdminDb = adminContext().firestore();
  const now = new Date(Date.now() - 2000);

  const gamePayload = {
    title: "Ludo Royal",
    category: "Board",
    description: "Dice race",
    iconEmoji: "🎲",
    accentColorHex: "#FFB800",
    playableType: "LUDO",
    minBetCoins: 10,
    rewardCoins: 60,
    activePlayers: 100,
    enabled: true,
    featured: true,
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(spoofDb.collection("games").doc("game_ludo").set(gamePayload));
  await assertSucceeds(verifiedAdminDb.collection("games").doc("game_ludo").set(gamePayload));
});

test("Social feed query alignment & moderation isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = adminContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "AliceGamer",
      authorCrown: "ROYAL_GOLD",
      authorVerified: true,
      caption: "Won Ludo Arena!",
      mediaType: "TEXT",
      videoDurationSec: 0,
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      moderationStatus: "APPROVED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered query succeeds for Bob; unfiltered list fails for Bob
  await assertSucceeds(bobDb.collection("posts").where("moderationStatus", "==", "APPROVED").get());
  await assertFails(bobDb.collection("posts").get());

  // Admin can list all posts and flag post_1
  await assertSucceeds(adminDb.collection("posts").get());
  await assertSucceeds(
    adminDb.collection("posts").doc("post_1").update({
      moderationStatus: "FLAGGED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Coin withdrawal terminal state locking: user cannot self-approve, admin can approve once", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = adminContext().firestore();
  const now = new Date(Date.now() - 2000);

  // User cannot create an already-APPROVED withdrawal
  await assertFails(
    aliceDb.collection("coin_transactions").doc("tx_bad").set({
      userId: ALICE_UID,
      txType: "WITHDRAW",
      amount: 200,
      status: "APPROVED",
      paymentMethod: "bKash",
      accountDetails: "01700000000",
      createdAt: now,
      updatedAt: now,
    })
  );

  // User creates PENDING withdrawal
  await assertSucceeds(
    aliceDb.collection("coin_transactions").doc("tx_1").set({
      userId: ALICE_UID,
      txType: "WITHDRAW",
      amount: 200,
      status: "PENDING",
      paymentMethod: "bKash",
      accountDetails: "01700000000",
      createdAt: now,
      updatedAt: now,
    })
  );

  // User cannot approve own withdrawal
  await assertFails(
    aliceDb.collection("coin_transactions").doc("tx_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin approves PENDING withdrawal
  await assertSucceeds(
    adminDb.collection("coin_transactions").doc("tx_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal lock: cannot re-transition APPROVED back to REJECTED
  await assertFails(
    adminDb.collection("coin_transactions").doc("tx_1").update({
      status: "REJECTED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Support ticket & conversation participant isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("t1").set({
      userId: ALICE_UID,
      userName: "AliceGamer",
      subject: "Coin topup",
      category: "PAYMENT",
      message: "Need help checking coin status",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("support_tickets").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("support_tickets").where("userId", "==", ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("conversations").doc("alice_bob").set({
      participantIds: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      lastMessage: "Hi!",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("conversations").where("participantIds", "array-contains", BOB_UID).get());
});
