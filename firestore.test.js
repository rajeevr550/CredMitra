const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_001";
const BOB = "bob_uid_002";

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

function sampleProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Rajeev Sharma",
    panMasked: "XXXXX4821K",
    preferredLanguage: "HINGLISH",
    targetScore: 780,
    sampleSeeded: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function sampleAccount(uid, ts) {
  return {
    userId: uid,
    lenderName: "HDFC Bank",
    accountMask: "•••• 4821",
    accountType: "CREDIT_CARD",
    status: "ACTIVE",
    reportedStatus: "ACTIVE",
    balance: 42000,
    creditLimit: 100000,
    emiAmount: 4200,
    dueDayOfMonth: 18,
    openedYear: 2021,
    onTimePayments: 24,
    missedPayments: 0,
    paidThisMonth: false,
    hasErrorFlag: false,
    errorNote: "",
    createdAt: ts,
    updatedAt: ts,
  };
}

function sampleDispute(uid, ts) {
  return {
    userId: uid,
    accountId: "acc_1",
    lenderName: "Axis Bank",
    bureau: "CIBIL",
    issueType: "CLOSED_SHOWING_ACTIVE",
    referenceCode: "CM-DSP-2026-1024",
    letterText: "Dear Grievance Officer, please update account status to Closed.",
    status: "DRAFT",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user cannot read or write any user collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(unauth.collection("users").doc(ALICE).get());
  await assertFails(unauth.collection("users").doc(ALICE).set(sampleProfile(ALICE, ts)));
  await assertFails(unauth.collection("users").doc(ALICE).collection("accounts").get());
  await assertFails(
    unauth.collection("users").doc(ALICE).collection("accounts").doc("a1").set(sampleAccount(ALICE, ts))
  );
  await assertFails(unauth.collection("users").doc(ALICE).collection("disputes").get());
  await assertFails(unauth.collection("users").doc(ALICE).collection("chatMessages").get());
});

test("User profile create, partial update, immutable createdAt, and no list", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = new Date(Date.now() - 10000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE).set(sampleProfile(ALICE, ts)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE).get());

  // Cross-user denied
  await assertFails(bobDb.collection("users").doc(ALICE).get());
  await assertFails(aliceDb.collection("users").get());

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).update({
      preferredLanguage: "HINDI",
      targetScore: 810,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt mutation denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost field denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      targetScore: 800,
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});

test("Credit accounts CRUD, empty list, cross-user isolation, and ghost id rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = new Date(Date.now() - 10000);

  // Empty list must succeed without referencing existing()
  await assertSucceeds(aliceDb.collection("users").doc(ALICE).collection("accounts").get());

  // Valid create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("accounts").doc("acc_1").set(sampleAccount(ALICE, ts))
  );

  // Extra @DocumentId "id" key must fail
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE)
      .collection("accounts")
      .doc("acc_2")
      .set({ ...sampleAccount(ALICE, ts), id: "acc_2" })
  );

  // Partial payment update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("accounts").doc("acc_1").update({
      paidThisMonth: true,
      onTimePayments: 25,
      balance: 37800,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE).collection("accounts").doc("acc_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE).collection("accounts").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE).collection("accounts").doc("acc_1").update({
      balance: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Dispute terminal state locking after RESOLVED", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const ts = new Date(Date.now() - 10000);
  const ref = aliceDb.collection("users").doc(ALICE).collection("disputes").doc("dsp_1");

  await assertSucceeds(ref.set(sampleDispute(ALICE, ts)));
  await assertSucceeds(
    ref.update({
      status: "SUBMITTED",
      updatedAt: new Date(Date.now() - 3000),
    })
  );
  await assertSucceeds(
    ref.update({
      status: "RESOLVED",
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  // Cannot mutate after terminal RESOLVED state
  await assertFails(
    ref.update({
      status: "DRAFT",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Score history and chat messages are append-only (no update)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const ts = new Date(Date.now() - 5000);

  const histRef = aliceDb.collection("users").doc(ALICE).collection("scoreHistory").doc("h1");
  await assertSucceeds(
    histRef.set({
      userId: ALICE,
      score: 742,
      monthLabel: "Dec 26",
      utilizationPct: 28,
      recordedAt: ts,
    })
  );
  await assertFails(histRef.update({ score: 899 }));

  const msgRef = aliceDb.collection("users").doc(ALICE).collection("chatMessages").doc("m1");
  await assertSucceeds(
    msgRef.set({
      userId: ALICE,
      sender: "USER",
      text: "Mera CIBIL score kaise badhega?",
      language: "HINGLISH",
      createdAt: ts,
    })
  );
  await assertFails(msgRef.update({ text: "Tampered" }));
});
