const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_family_001";
const BOB_UID = "bob_family_002";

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

function validProfilePayload(uid, ts) {
  return {
    userId: uid,
    familyName: "Yilmaz Ailesi",
    memberCount: 3,
    primarySalary: 75000,
    secondarySalary: 55000,
    otherIncome: 5000,
    comfortBufferPercent: 15,
    carGoalTitle: "Aile Otomobili Hedefi",
    carGoalTargetTry: 1800000,
    carGoalCurrentTry: 250000,
    carAnnualInflationPct: 32,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user: denied across profile and all subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, ts))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("installments").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("assets").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("goals").get()
  );
});

test("FamilyProfile: owner create/update succeeds; cross-user, ghost field, and createdAt mutation fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update mirroring FamilyFinanceRepository.saveFamilyProfile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      familyName: "Yilmaz Ailesi",
      memberCount: 3,
      primarySalary: 82000,
      secondarySalary: 58000,
      otherIncome: 6000,
      comfortBufferPercent: 15,
      carGoalTitle: "Aile SUV Hedefi",
      carGoalTargetTry: 1800000,
      carGoalCurrentTry: 300000,
      carAnnualInflationPct: 30,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt cannot change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Shadow update / ghost field blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      primarySalary: 90000,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      primarySalary: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Root users list query denied
  await assertFails(aliceDb.collection("users").get());
});

test("Transactions: Kotlin-aligned create, list, delete succeed; invalid category/id/cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 3000);

  // Without optional note (Kotlin filterValues { it != null })
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      title: "Migros Market",
      category: "MARKET",
      amountTry: 2450.5,
      dateEpochMs: Date.now() - 5000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // With optional note
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_2").set({
      userId: ALICE_UID,
      title: "Elektrik Faturasi",
      category: "FATURA",
      amountTry: 1200,
      dateEpochMs: Date.now() - 4000,
      note: "Aralik donemi",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner list succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );

  // Reject @DocumentId 'id' inside body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_3").set({
      id: "tx_3",
      userId: ALICE_UID,
      title: "Bad Doc",
      category: "MARKET",
      amountTry: 100,
      dateEpochMs: Date.now() - 1000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject invalid enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_4").set({
      userId: ALICE_UID,
      title: "Invalid Cat",
      category: "UNKNOWN_CAT",
      amountTry: 100,
      dateEpochMs: Date.now() - 1000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user list & delete fail
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").delete()
  );

  // Owner delete succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").delete()
  );
});

test("Installments, Assets, and Goals: Kotlin payloads & updates succeed; bounds & cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Installment create & increment paidMonths partial update
  const instRef = aliceDb.collection("users").doc(ALICE_UID).collection("installments").doc("inst_1");
  await assertSucceeds(
    instRef.set({
      userId: ALICE_UID,
      title: "Buzdolabi Taksit",
      debtType: "TAKSIT",
      monthlyPaymentTry: 6000,
      totalMonths: 6,
      paidMonths: 1,
      totalAmountTry: 36000,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    instRef.update({
      paidMonths: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // paidMonths > totalMonths rejected
  await assertFails(
    instRef.update({
      paidMonths: 9,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Asset create & list
  const assetRef = aliceDb.collection("users").doc(ALICE_UID).collection("assets").doc("asset_1");
  await assertSucceeds(
    assetRef.set({
      userId: ALICE_UID,
      name: "Cumhuriyet & Gram Altin",
      assetType: "ALTIN_GRAM",
      quantity: 85.5,
      averageCostTry: 3100,
      annualYieldPct: 48,
      forCarGoal: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("assets").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("assets").get()
  );

  // Goal create & list
  const goalRef = aliceDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1");
  await assertSucceeds(
    goalRef.set({
      userId: ALICE_UID,
      title: "Acil Durum Fonu",
      category: "ACIL_DURUM",
      targetAmountTry: 300000,
      currentAmountTry: 75000,
      annualPriceInflationPct: 35,
      priority: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("goals").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").delete()
  );
});
