const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const ADMIN_UID = "admin_uid_999";
const ADMIN_EMAIL = "pritikumari198760@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(ms = 1000) {
  return new Date(Date.now() - ms);
}

function validProductPayload(now = pastDate(5000)) {
  return {
    name: "Studio ANC Headphones",
    description: "Wireless active noise-canceling headphones with 40h battery life.",
    categoryId: "cat_electronics",
    categoryName: "Electronics",
    priceCents: 24900,
    originalPriceCents: 29900,
    stock: 25,
    ratingAvg: 4.8,
    ratingCount: 142,
    imageKey: "electronics",
    sizes: ["One Size"],
    colors: ["Obsidian", "Sandstone"],
    featured: true,
    trending: true,
    newArrival: false,
    bestSeller: true,
    active: true,
    createdAt: now,
    updatedAt: now,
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
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").get());
  await assertFails(unauthDb.collection("categories").get());
  await assertFails(unauthDb.collection("coupons").get());
  await assertFails(unauthDb.collection("orders").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("products").doc("prod_1").set(validProductPayload())
  );
});

test("Admin email spoofing with unverified email is rejected; verified admin succeeds", async () => {
  const spoofedAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(
    spoofedAdminDb.collection("products").doc("prod_1").set(validProductPayload())
  );

  const verifiedAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    verifiedAdminDb.collection("products").doc("prod_1").set(validProductPayload())
  );

  // Regular customer cannot create, update, or delete catalog products
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(aliceDb.collection("products").get());
  await assertFails(
    aliceDb.collection("products").doc("prod_2").set(validProductPayload())
  );
  await assertFails(
    aliceDb.collection("products").doc("prod_1").update({
      priceCents: 100,
      updatedAt: pastDate(),
    })
  );
  await assertFails(aliceDb.collection("products").doc("prod_1").delete());
});

test("Admin manages categories and coupons; customers can only read", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    adminDb.collection("categories").doc("cat_electronics").set({
      name: "Electronics",
      slug: "electronics",
      tagline: "Precision audio & tactile tech",
      imageKey: "electronics",
      sortOrder: 1,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("coupons").doc("coup_verve20").set({
      code: "VERVE20",
      description: "20% off orders over $100",
      discountPercent: 20,
      minOrderCents: 10000,
      maxDiscountCents: 15000,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("categories").get());
  await assertSucceeds(aliceDb.collection("coupons").get());
  await assertFails(
    aliceDb.collection("coupons").doc("coup_free").set({
      code: "FREE90",
      description: "Hack",
      discountPercent: 90,
      minOrderCents: 0,
      maxDiscountCents: 999999,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("User profile PII isolation and anti-privilege-escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const now = pastDate(5000);

  // Reject ghost role/isAdmin field on creation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      newsletterOptIn: false,
      isAdmin: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      newsletterOptIn: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      newsletterOptIn: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update allowed fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      phone: "+1 555 0199",
      updatedAt: pastDate(),
    })
  );

  // Cross-user PII read & list blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // Admin can list customers
  await assertSucceeds(adminDb.collection("users").get());
});

test("User addresses, cart, and wishlist are strictly owner-scoped", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("addresses").doc("addr_1").set({
      userId: ALICE_UID,
      label: "Home",
      recipientName: "Alice Mercer",
      phone: "+1 415 555 0102",
      line1: "450 Sutter Street",
      city: "San Francisco",
      state: "CA",
      postalCode: "94108",
      country: "USA",
      defaultAddress: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("cart_1").set({
      userId: ALICE_UID,
      productId: "prod_1",
      productName: "Studio ANC Headphones",
      imageKey: "electronics",
      unitPriceCents: 24900,
      originalPriceCents: 29900,
      selectedSize: "One Size",
      selectedColor: "Obsidian",
      quantity: 2,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wishlist").doc("prod_1").set({
      userId: ALICE_UID,
      productId: "prod_1",
      productName: "Studio ANC Headphones",
      categoryName: "Electronics",
      imageKey: "electronics",
      priceCents: 24900,
      originalPriceCents: 29900,
      createdAt: now,
    })
  );

  // Owner list queries succeed (including empty subcollections for Bob)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("cart").get());
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).collection("cart").get());

  // Cross-user access fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("addresses").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cart").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("wishlist").get());
});

test("Product reviews enforce parent existence and author ownership", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  // Review on non-existent product fails
  await assertFails(
    aliceDb.collection("products").doc("missing_prod").collection("reviews").doc("rev_1").set({
      productId: "missing_prod",
      userId: ALICE_UID,
      authorName: "Alice",
      rating: 5,
      title: "Great",
      comment: "Love it!",
      verifiedPurchase: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("products").doc("prod_1").set(validProductPayload(now))
  );

  await assertSucceeds(
    aliceDb.collection("products").doc("prod_1").collection("reviews").doc("rev_1").set({
      productId: "prod_1",
      userId: ALICE_UID,
      authorName: "Alice",
      rating: 5,
      title: "Crisp soundstage",
      comment: "ANC blocks cabin noise effortlessly.",
      verifiedPurchase: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot edit or delete Alice's review
  await assertFails(
    bobDb.collection("products").doc("prod_1").collection("reviews").doc("rev_1").update({
      rating: 1,
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    bobDb.collection("products").doc("prod_1").collection("reviews").doc("rev_1").delete()
  );
});

test("Orders enforce owner-scoped queries, admin fulfillment, and terminal state lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1001").set({
      userId: ALICE_UID,
      customerName: "Alice Mercer",
      customerEmail: "alice@example.com",
      shippingSummary: "450 Sutter Street, San Francisco, CA 94108",
      items: [
        {
          productId: "prod_1",
          productName: "Studio ANC Headphones",
          unitPriceCents: 24900,
          quantity: 1,
          selectedSize: "One Size",
          selectedColor: "Obsidian",
        },
      ],
      itemCount: 1,
      subtotalCents: 24900,
      discountCents: 0,
      shippingCents: 0,
      totalCents: 24900,
      couponCode: "",
      paymentMethod: "upi",
      paymentStatus: "paid",
      paymentReference: "UPI-99281726",
      status: "placed",
      trackingNumber: "VRV-884210",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered owner query succeeds; unfiltered query by non-admin fails
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("orders").get());
  await assertFails(bobDb.collection("orders").doc("ord_1001").get());

  // Customer cannot self-mark delivered
  await assertFails(
    aliceDb.collection("orders").doc("ord_1001").update({
      status: "delivered",
      updatedAt: pastDate(),
    })
  );

  // Admin can list all orders and update fulfillment status
  await assertSucceeds(adminDb.collection("orders").get());
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_1001").update({
      status: "delivered",
      trackingNumber: "VRV-884210-DEL",
      updatedAt: pastDate(),
    })
  );

  // Terminal state lock: customer cannot cancel after delivery
  await assertFails(
    aliceDb.collection("orders").doc("ord_1001").update({
      status: "cancelled",
      updatedAt: pastDate(),
    })
  );
});
