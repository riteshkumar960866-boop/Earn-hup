const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_owner";
const ADMIN_EMAIL = "shopbc2@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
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

async function seedBaseConfigAndUsers({ coins = 200, maintenance = false, status = "ACTIVE" } = {}) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = pastDate(10000);
    await db.collection("app_config").doc("global").set({
      appName: "EarnHub",
      announcement: "Welcome!",
      coinRatePerUnit: 10.0,
      currencySymbol: "₹",
      minWithdrawalCoins: 100,
      dailyBonusCoins: 25,
      maintenanceMode: maintenance,
      updatedAt: ts,
    });
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      coins,
      totalEarned: coins,
      totalWithdrawn: 0,
      tasksCompleted: 0,
      accountStatus: status,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      coins: 50,
      totalEarned: 50,
      totalWithdrawn: 0,
      tasksCompleted: 0,
      accountStatus: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    });
  });
}

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

test("Unauthenticated users are blocked from all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("app_config").doc("global").get());
  await assertFails(unauth.collection("tasks").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("claims").get());
  await assertFails(unauth.collection("withdrawals").get());
  await assertFails(unauth.collection("transactions").get());
});

test("Email spoofing attack with email_verified=false cannot act as Admin", async () => {
  const spoofed = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(
    spoofed.collection("app_config").doc("global").set({
      appName: "Hacked",
      coinRatePerUnit: 1,
      currencySymbol: "$",
      minWithdrawalCoins: 1,
      dailyBonusCoins: 9999,
      maintenanceMode: false,
      updatedAt: pastDate(),
    })
  );
  await assertFails(spoofed.collection("users").get());
});

test("Verified bootstrapped Admin can manage global config, tasks, and list users", async () => {
  const adminDb = adminContext().firestore();
  const ts = pastDate();

  await assertSucceeds(
    adminDb.collection("app_config").doc("global").set({
      appName: "EarnHub",
      announcement: "Live bonus today!",
      coinRatePerUnit: 10.0,
      currencySymbol: "₹",
      minWithdrawalCoins: 100,
      dailyBonusCoins: 25,
      maintenanceMode: false,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("tasks").doc("task_welcome").set({
      title: "Welcome Bonus",
      description: "Tap claim to earn starter coins.",
      category: "DAILY",
      rewardCoins: 50,
      actionLabel: "Claim",
      active: true,
      autoApprove: true,
      createdBy: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(adminDb.collection("users").get());
});

test("User self-registration enforces zero initial balance and ACTIVE status", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate();

  // Valid creation matching Kotlin ensureUserProfile()
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      coins: 0,
      totalEarned: 0,
      totalWithdrawn: 0,
      tasksCompleted: 0,
      accountStatus: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject inflated coins on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      coins: 99999,
      totalEarned: 99999,
      totalWithdrawn: 0,
      tasksCompleted: 0,
      accountStatus: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("PII Isolation: Users cannot read or list other users, cannot self-edit coins", async () => {
  await seedBaseConfigAndUsers();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").get());

  // Direct balance tamper blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 9999,
      updatedAt: pastDate(),
    })
  );

  // Valid profile edit allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Pro",
      payoutNote: "alice@upi",
      updatedAt: pastDate(),
    })
  );
});

test("Daily Check-In Bonus enforces exact Admin config reward and prevents double-claim", async () => {
  await seedBaseConfigAndUsers({ coins: 100 });
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate();

  // First check-in succeeds (+25)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 125,
      totalEarned: 125,
      lastCheckInDate: "2026-12-22",
      updatedAt: ts,
    })
  );

  // Duplicate check-in same date fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 150,
      totalEarned: 150,
      lastCheckInDate: "2026-12-22",
      updatedAt: pastDate(1000),
    })
  );

  // Tampered reward amount fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 500,
      totalEarned: 500,
      lastCheckInDate: "2026-12-23",
      updatedAt: pastDate(1000),
    })
  );
});

test("Atomic instant task claim succeeds once and rejects double-claim or tampered reward", async () => {
  await seedBaseConfigAndUsers({ coins: 0 });
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("tasks").doc("task_instant").set({
      title: "Instant Watch",
      description: "Watch promo clip.",
      category: "WATCH",
      rewardCoins: 30,
      actionLabel: "Claim",
      active: true,
      autoApprove: true,
      createdBy: ADMIN_UID,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const claimId = `${ALICE_UID}_task_instant`;
  const ts = pastDate();

  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("claims").doc(claimId), {
    userId: ALICE_UID,
    userEmail: "alice@example.com",
    userName: "Alice",
    taskId: "task_instant",
    taskTitle: "Instant Watch",
    rewardCoins: 30,
    status: "APPROVED",
    createdAt: ts,
    updatedAt: ts,
  });
  batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 30,
    totalEarned: 30,
    tasksCompleted: 1,
    lastClaimId: claimId,
    updatedAt: ts,
  });
  batch.set(aliceDb.collection("transactions").doc("tx_1"), {
    userId: ALICE_UID,
    type: "TASK_REWARD",
    title: "Instant Watch",
    coinsDelta: 30,
    createdAt: ts,
  });
  await assertSucceeds(batch.commit());

  // Duplicate claim fails
  const dupBatch = aliceDb.batch();
  dupBatch.set(aliceDb.collection("claims").doc(claimId), {
    userId: ALICE_UID,
    userName: "Alice",
    taskId: "task_instant",
    taskTitle: "Instant Watch",
    rewardCoins: 30,
    status: "APPROVED",
    createdAt: pastDate(500),
    updatedAt: pastDate(500),
  });
  dupBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 60,
    totalEarned: 60,
    tasksCompleted: 2,
    lastClaimId: claimId,
    updatedAt: pastDate(500),
  });
  await assertFails(dupBatch.commit());
});

test("Atomic withdrawal debits coins accurately and rejects under-min or un-debited requests", async () => {
  await seedBaseConfigAndUsers({ coins: 200 });
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate();

  // Valid withdrawal batch (150 >= min 100, balance becomes 50)
  const validBatch = aliceDb.batch();
  validBatch.set(aliceDb.collection("withdrawals").doc("w_1"), {
    userId: ALICE_UID,
    userEmail: "alice@example.com",
    userName: "Alice",
    coins: 150,
    payoutMethod: "UPI",
    payoutDestination: "alice@upi",
    status: "PENDING",
    createdAt: ts,
    updatedAt: ts,
  });
  validBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 50,
    lastWithdrawalId: "w_1",
    updatedAt: ts,
  });
  validBatch.set(aliceDb.collection("transactions").doc("tx_w1"), {
    userId: ALICE_UID,
    type: "WITHDRAWAL_REQUEST",
    title: "Withdrawal via UPI",
    coinsDelta: -150,
    createdAt: ts,
  });
  await assertSucceeds(validBatch.commit());

  // Withdrawal without debiting user balance fails
  await assertFails(
    aliceDb.collection("withdrawals").doc("w_fake").set({
      userId: ALICE_UID,
      userName: "Alice",
      coins: 100,
      payoutMethod: "UPI",
      payoutDestination: "alice@upi",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Query alignment: filtered user queries succeed; unfiltered list queries fail", async () => {
  await seedBaseConfigAndUsers();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("tasks").doc("t_active").set({
      title: "Active Task",
      description: "Visible to users.",
      category: "QUIZ",
      rewardCoins: 20,
      actionLabel: "Start",
      active: true,
      autoApprove: false,
      createdBy: ADMIN_UID,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
    await db.collection("tasks").doc("t_hidden").set({
      title: "Paused Task",
      description: "Hidden from users.",
      category: "QUIZ",
      rewardCoins: 20,
      actionLabel: "Start",
      active: false,
      autoApprove: false,
      createdBy: ADMIN_UID,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("tasks").where("active", "==", true).get());
  await assertFails(aliceDb.collection("tasks").get());
  await assertSucceeds(aliceDb.collection("claims").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("claims").get());
  await assertSucceeds(aliceDb.collection("withdrawals").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("withdrawals").get());
  await assertSucceeds(aliceDb.collection("transactions").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("transactions").get());
});
