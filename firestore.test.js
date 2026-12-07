const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_jeweller_1";
const BOB_UID = "bob_jeweller_2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validSettingsPayload(uid, ts) {
  return {
    userId: uid,
    shopName: "Shree Swarna Jewellers",
    tagline: "BIS 916 Hallmarked Purity",
    ownerName: "Rajesh Soni",
    phone: "+91 98765 43210",
    gstin: "27ABCDE1234F1Z5",
    address: "Sarafa Bazaar, Jaipur",
    invoicePrefix: "SW",
    nextInvoiceNumber: 1001,
    defaultGstPercent: 3.0,
    defaultMakingPercent: 10.0,
    gold24kPer10g: 78500.0,
    silver999PerKg: 94500.0,
    purity22kFactor: 0.9167,
    purity20kFactor: 0.8333,
    purity18kFactor: 0.75,
    purity14kFactor: 0.585,
    silver925Factor: 0.925,
    indiaBullionPremiumPercent: 9.5,
    autoSyncRates: true,
    lastRateSyncEpochMs: Date.now() - 5000,
    rateSourceLabel: "Live Bullion Spot",
    posterTheme: "ROYAL_MAROON",
    posterHeadline: "TODAY'S LIVE GOLD & SILVER RATES",
    posterFooterNote: "GST 3% extra as applicable.",
    show24k: true,
    show22k: true,
    show20k: true,
    show18k: true,
    show14k: false,
    showSilver: true,
    showGstNote: true,
    showHallmarkBadge: true,
    showMakingNote: true,
    notifyGirviDue: true,
    notifyRateReminders: true,
    autoCloudBackup: true,
    createdAt: ts,
    updatedAt: ts,
  };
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

test("Unauthenticated user cannot read or write any SwarnaDesk collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("settings").doc("shop").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("customers").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("inventory").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("invoices").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("girvi_loans").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("shop")
      .set(validSettingsPayload(ALICE_UID, ts))
  );
});

test("ShopSettings: owner can create & update; shadow keys, future timestamps, and cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("shop")
      .set(validSettingsPayload(ALICE_UID, ts))
  );

  // Partial update matching SwarnaRepository.saveShopSettings
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("shop")
      .update({
        gold24kPer10g: 79200.0,
        silver999PerKg: 96000.0,
        posterTheme: "EMERALD_GOLD",
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject cross-user read & write
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("settings").doc("shop").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("shop")
      .update({ shopName: "Hijacked", updatedAt: new Date(Date.now() - 500) })
  );

  // Reject ghost/shadow key and future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("shop_shadow")
      .set({ ...validSettingsPayload(ALICE_UID, ts), id: "shop_shadow" })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("shop")
      .update({
        gold24kPer10g: 80000.0,
        updatedAt: new Date(Date.now() + 120000),
      })
  );
});

test("Customers & Inventory: owner CRUD & stock deduction succeed; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Customer create + update + list
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_1").set({
      userId: ALICE_UID,
      name: "Meera Sharma",
      phone: "9810012345",
      address: "MI Road",
      gstinOrPan: "",
      notes: "Regular bridal buyer",
      openingBalance: 0.0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("customers").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_1").update({
      phone: "9810099999",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("customers").get()
  );

  // Inventory create + stock deduction update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("inv_1").set({
      userId: ALICE_UID,
      sku: "RNG-22K-01",
      huid: "AB12CD",
      name: "Royal Kundan Gold Ring",
      category: "Ring",
      metalType: "GOLD",
      purityLabel: "22K",
      grossWeightGrams: 6.45,
      stoneWeightGrams: 0.45,
      netWeightGrams: 6.0,
      makingChargeType: "PERCENT",
      makingChargeValue: 11.0,
      stoneCharge: 1200.0,
      quantity: 2,
      status: "IN_STOCK",
      photoUri: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("inv_1").update({
      quantity: 1,
      status: "IN_STOCK",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Invoices: owner create & payment update succeed; invoiceNumber mutation rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("invoices").doc("bill_1").set({
      userId: ALICE_UID,
      invoiceNumber: "SW-1001",
      customerId: "cust_1",
      customerName: "Meera Sharma",
      customerPhone: "9810012345",
      customerGstin: "",
      invoiceDateEpochMs: Date.now() - 5000,
      lineItems: [
        {
          itemName: "Royal Kundan Gold Ring",
          huid: "AB12CD",
          metalType: "GOLD",
          purityLabel: "22K",
          grossWeightGrams: 6.45,
          netWeightGrams: 6.0,
          ratePerGram: 7196.0,
          makingChargeAmount: 4749.0,
          stoneCharge: 1200.0,
          lineTotal: 49125.0,
          inventoryItemId: "inv_1",
        },
      ],
      subtotal: 49125.0,
      gstPercent: 3.0,
      gstAmount: 1473.75,
      discountAmount: 0.0,
      oldGoldDeduction: 0.0,
      grandTotal: 50598.75,
      amountPaid: 30000.0,
      balanceDue: 20598.75,
      paymentMode: "UPI",
      paymentStatus: "PARTIAL",
      notes: "Balance due next week",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Payment settlement update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("invoices").doc("bill_1").update({
      amountPaid: 50598.75,
      balanceDue: 0.0,
      paymentMode: "CASH",
      paymentStatus: "PAID",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Mutating invoiceNumber is blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("invoices").doc("bill_1").update({
      invoiceNumber: "SW-9999",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("GirviLoans: create, interest payment with history log, redemption succeed; terminal REDEEMED state locks further updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("girvi_loans").doc("grv_1").set({
      userId: ALICE_UID,
      ticketNumber: "GRV-501",
      customerId: "cust_1",
      customerName: "Ramesh Verma",
      customerPhone: "9829011223",
      customerAddress: "Johari Bazaar, Jaipur",
      itemDescription: "22K Gold Chain 18.5g",
      packetNumber: "PKT-12",
      metalType: "GOLD",
      purityLabel: "22K",
      grossWeightGrams: 18.5,
      netWeightGrams: 18.2,
      principalAmount: 85000.0,
      monthlyInterestRate: 2.0,
      interestMode: "SIMPLE",
      startDateEpochMs: Date.now() - 30 * 86400000,
      dueDateEpochMs: Date.now() + 60 * 86400000,
      totalInterestPaid: 0.0,
      principalRepaid: 0.0,
      repaymentHistory: [],
      status: "ACTIVE",
      redeemedDateEpochMs: 0,
      photoUri: "",
      notes: "Safe locker B2",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Collect partial interest & principal with structured repayment history entry
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("girvi_loans").doc("grv_1").update({
      totalInterestPaid: 1700.0,
      principalRepaid: 10000.0,
      repaymentHistory: [
        {
          paidAtEpochMs: Date.now() - 2000,
          type: "PARTIAL_REPAYMENT",
          interestPaid: 1700.0,
          principalPaid: 10000.0,
          paymentMode: "UPI",
          note: "Month 1 interest + part principal",
        },
      ],
      notes: "Safe locker B2\nMonth 1 interest received",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Redeem loan with final repayment log
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("girvi_loans").doc("grv_1").update({
      totalInterestPaid: 1700.0,
      principalRepaid: 85000.0,
      repaymentHistory: [
        {
          paidAtEpochMs: Date.now() - 2000,
          type: "PARTIAL_REPAYMENT",
          interestPaid: 1700.0,
          principalPaid: 10000.0,
          paymentMode: "UPI",
          note: "Month 1 interest + part principal",
        },
        {
          paidAtEpochMs: Date.now() - 1500,
          type: "FULL_REDEMPTION",
          interestPaid: 0.0,
          principalPaid: 75000.0,
          paymentMode: "CASH",
          note: "Full redemption & item released",
        },
      ],
      status: "REDEEMED",
      redeemedDateEpochMs: Date.now() - 1500,
      notes: "Safe locker B2\nRedeemed in full",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state locking: once REDEEMED, further mutations fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("girvi_loans").doc("grv_1").update({
      totalInterestPaid: 5000.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
