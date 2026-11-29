const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_owner_123";
const BOB_UID = "bob_other_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function validProfilePayload(uid, ts = pastDate()) {
  return {
    userId: uid,
    ownerName: "Aarav Mehta",
    ownerEmail: "aarav@makeiteasy.app",
    restaurantName: "Solstice Bistro",
    restaurantType: "Cafe & Bistro",
    cuisine: "Modern European",
    phone: "+91 98765 43210",
    address: "42 Indiranagar 100ft Rd, Bengaluru",
    logoKey: "coffee",
    currencySymbol: "₹",
    taxRatePercent: 5.0,
    taxName: "GST",
    defaultDiscountPercent: 0.0,
    operatingHours: "08:00 AM - 11:00 PM",
    operatingDays: "Mon - Sun",
    orderPrefix: "ORD-",
    nextOrderNumber: 1001,
    receiptFooter: "Thank you for dining with us!",
    printerType: "SYSTEM",
    printerPaperWidth: "80mm",
    notifyOrders: true,
    notifyPayments: true,
    notifyInventory: true,
    onboardingCompleted: true,
    autoDeductInventory: true,
    activeRole: "OWNER",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validOrderPayload(uid, ts = pastDate()) {
  return {
    userId: uid,
    orderNumber: "ORD-1001",
    orderType: "DINE_IN",
    status: "ACTIVE",
    paymentStatus: "UNPAID",
    paymentMethod: "NONE",
    tableId: "table_1",
    tableName: "T1",
    customerName: "Riya",
    customerPhone: "",
    deliveryAddress: "",
    staffName: "Aarav Mehta",
    shiftId: "shift_1",
    itemsSummary: "2x Truffle Smash Burger",
    lineItems: [
      {
        menuItemId: "item_1",
        name: "Truffle Smash Burger",
        unitPrice: 320.0,
        unitCost: 110.0,
        quantity: 2,
        variant: "Regular",
        addons: "Extra Cheese",
        notes: "Medium well",
        lineTotal: 640.0,
      },
    ],
    subtotal: 640.0,
    taxAmount: 32.0,
    discountAmount: 0.0,
    totalAmount: 672.0,
    costTotal: 220.0,
    notes: "Serve hot",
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("menu_items").get()
  );
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("orders").get()
  );
});

test("RestaurantProfile: owner create/update succeeds; cross-user, ghost key, future timestamp, and createdAt mutation fail", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, ts))
  );
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).get());

  // Partial update preserving createdAt
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      restaurantName: "Solstice Bistro & Bar",
      taxRatePercent: 8.5,
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user isolation
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).update({
      restaurantName: "Hijacked",
      updatedAt: pastDate(1000),
    })
  );

  // Reject user list scraping
  await assertFails(alice.collection("users").get());

  // Reject ghost field (Shadow Update Test)
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isSuperAdmin: true,
      updatedAt: pastDate(1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Reject future timestamp
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      restaurantName: "Future Name",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Categories & MenuItems: full CRUD succeeds for owner; @DocumentId id key rejected; cross-user denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  // Category create & list
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("categories").doc("cat_food").set({
      userId: ALICE_UID,
      name: "Mains",
      colorKey: "coral",
      sortOrder: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("categories").get()
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("categories").get()
  );

  // MenuItem create & update
  const itemRef = alice.collection("users").doc(ALICE_UID).collection("menu_items").doc("item_1");
  await assertSucceeds(
    itemRef.set({
      userId: ALICE_UID,
      name: "Truffle Smash Burger",
      description: "Brioche bun with melted cheddar",
      categoryId: "cat_food",
      categoryName: "Mains",
      price: 320.0,
      cost: 110.0,
      sku: "BRG-01",
      taxRate: 5.0,
      available: true,
      popular: true,
      prepTimeMinutes: 12,
      imageKey: "main",
      variants: ["Single|0", "Double|120"],
      addons: ["Extra Cheese|40", "Truffle Fries|90"],
      linkedInventoryId: "inv_1",
      linkedInventoryQty: 1.0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    itemRef.update({
      available: false,
      price: 340.0,
      updatedAt: pastDate(1000),
    })
  );

  // Reject @DocumentId 'id' inside payload
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("menu_items").doc("item_2").set({
      id: "item_2",
      userId: ALICE_UID,
      name: "Bad Item",
      categoryId: "cat_food",
      categoryName: "Mains",
      price: 100.0,
      cost: 40.0,
      taxRate: 5.0,
      available: true,
      popular: false,
      prepTimeMinutes: 5,
      imageKey: "main",
      variants: [],
      addons: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(itemRef.delete());
});

test("Tables, Orders, and Payments: lifecycle transitions and terminal state locking", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(10000);

  // Table create & update
  const tableRef = alice.collection("users").doc(ALICE_UID).collection("tables").doc("table_1");
  await assertSucceeds(
    tableRef.set({
      userId: ALICE_UID,
      tableNumber: "T1",
      capacity: 4,
      guestCount: 2,
      status: "OCCUPIED",
      activeOrderId: "order_1",
      activeOrderTotal: 672.0,
      zone: "Main Hall",
      floorX: 0.2,
      floorY: 0.3,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    tableRef.update({ status: "CLEANING", guestCount: 0, activeOrderId: "", activeOrderTotal: 0.0, updatedAt: pastDate(1000) })
  );

  // Order create, update to COMPLETED, refund transition allowed, delete forbidden
  const orderRef = alice.collection("users").doc(ALICE_UID).collection("orders").doc("order_1");
  await assertSucceeds(orderRef.set(validOrderPayload(ALICE_UID, ts)));
  await assertSucceeds(
    orderRef.update({
      status: "COMPLETED",
      paymentStatus: "PAID",
      paymentMethod: "UPI",
      updatedAt: pastDate(2000),
    })
  );
  // On COMPLETED order, refund status update succeeds
  await assertSucceeds(
    orderRef.update({
      paymentStatus: "PARTIAL_REFUND",
      updatedAt: pastDate(1000),
    })
  );
  // On COMPLETED order, changing totalAmount fails
  await assertFails(
    orderRef.update({
      totalAmount: 10.0,
      updatedAt: pastDate(500),
    })
  );
  // Delete order forbidden
  await assertFails(orderRef.delete());

  // Cancelled order is strictly terminal
  const cancelRef = alice.collection("users").doc(ALICE_UID).collection("orders").doc("order_2");
  await assertSucceeds(cancelRef.set({ ...validOrderPayload(ALICE_UID, ts), orderNumber: "ORD-1002", status: "CANCELLED" }));
  await assertFails(
    cancelRef.update({ status: "ACTIVE", updatedAt: pastDate(500) })
  );

  // Payment create & partial/full refund lock
  const payRef = alice.collection("users").doc(ALICE_UID).collection("payments").doc("pay_1");
  await assertSucceeds(
    payRef.set({
      userId: ALICE_UID,
      orderId: "order_1",
      orderNumber: "ORD-1001",
      amount: 672.0,
      cashReceived: 0.0,
      changeGiven: 0.0,
      refundedAmount: 0.0,
      paymentMethod: "UPI",
      splitSummary: "",
      status: "PAID",
      staffName: "Aarav Mehta",
      shiftId: "shift_1",
      refundReason: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    payRef.update({
      refundedAmount: 672.0,
      status: "REFUNDED",
      refundReason: "Customer request",
      updatedAt: pastDate(1000),
    })
  );
  // Terminal REFUNDED payment cannot be modified again
  await assertFails(
    payRef.update({
      refundedAmount: 0.0,
      status: "PAID",
      updatedAt: pastDate(500),
    })
  );
});

test("Inventory, Movements, Staff, and Shifts: audit logs immutable and closed shifts locked", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(10000);

  // Inventory item
  const invRef = alice.collection("users").doc(ALICE_UID).collection("inventory_items").doc("inv_1");
  await assertSucceeds(
    invRef.set({
      userId: ALICE_UID,
      name: "Brioche Buns",
      category: "Bakery",
      sku: "INV-01",
      quantity: 45.0,
      unit: "pcs",
      unitCost: 18.0,
      supplier: "Artisan Bakehouse",
      minStock: 15.0,
      expiryDate: "2026-12-05",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Movement is append-only
  const movRef = alice.collection("users").doc(ALICE_UID).collection("inventory_movements").doc("mov_1");
  await assertSucceeds(
    movRef.set({
      userId: ALICE_UID,
      inventoryItemId: "inv_1",
      itemName: "Brioche Buns",
      delta: -2.0,
      resultingQty: 43.0,
      movementType: "ORDER_DEDUCTION",
      reason: "Order ORD-1001",
      staffName: "Aarav Mehta",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(movRef.update({ delta: 0.0, updatedAt: pastDate(500) }));
  await assertFails(movRef.delete());

  // Staff CRUD
  const staffRef = alice.collection("users").doc(ALICE_UID).collection("staff").doc("staff_1");
  await assertSucceeds(
    staffRef.set({
      userId: ALICE_UID,
      name: "Meera Nair",
      email: "meera@bistro.in",
      phone: "+91 99887 76655",
      role: "MANAGER",
      active: true,
      shiftLabel: "Morning 8AM-4PM",
      canManageOrders: true,
      canManageMenu: true,
      canManageInventory: true,
      canViewInsights: true,
      canProcessRefunds: true,
      canManageStaff: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Shift open -> close -> terminal lock
  const shiftRef = alice.collection("users").doc(ALICE_UID).collection("shifts").doc("shift_1");
  await assertSucceeds(
    shiftRef.set({
      userId: ALICE_UID,
      staffName: "Aarav Mehta",
      status: "OPEN",
      openingCash: 5000.0,
      expectedCash: 5000.0,
      actualCash: 0.0,
      discrepancy: 0.0,
      totalOrders: 0,
      totalSales: 0.0,
      cashSales: 0.0,
      upiSales: 0.0,
      cardSales: 0.0,
      notes: "Morning shift",
      closedAtMillis: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    shiftRef.update({
      status: "CLOSED",
      expectedCash: 7500.0,
      actualCash: 7450.0,
      discrepancy: -50.0,
      totalOrders: 12,
      totalSales: 9200.0,
      cashSales: 2500.0,
      upiSales: 4700.0,
      cardSales: 2000.0,
      closedAtMillis: Date.now(),
      updatedAt: pastDate(1000),
    })
  );
  // Closed shift cannot be edited again
  await assertFails(
    shiftRef.update({
      actualCash: 7500.0,
      discrepancy: 0.0,
      updatedAt: pastDate(500),
    })
  );
});
