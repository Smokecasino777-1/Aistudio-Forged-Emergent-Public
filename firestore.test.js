const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = "demo-no-project";
const DATABASE_ID = "ai-studio-android-aiforge-e7020b5a-f2f8-443c-9cd1-8469aea9fe7e";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: "127.0.0.1",
      port: 8085,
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

test("Unauthenticated user: cannot read creations", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("creations").get());
});

test("Authenticated user: cannot read another user's creations", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("creations").doc("creation_1").get());
});

test("Authenticated user: can create and read their own creation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const creationRef = aliceDb.collection("users").doc(ALICE_UID).collection("creations").doc("creation_1");
  
  await assertSucceeds(creationRef.set({
    userId: ALICE_UID,
    title: "Cyberpunk Alley",
    type: "IMAGE",
    prompt: "Futuristic neon city at night",
    timestamp: Date.now(),
    localFilePath: "/data/user/0/app/files/creations/alley.png",
    parameters: "Aspect: 16:9 | Style: Cyberpunk",
    previewColorHex: "#00F0FF",
    isFavorite: false,
    createdAt: new Date(),
  }));

  await assertSucceeds(creationRef.get());
});

test("Authenticated user: cannot set userId to someone else", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const creationRef = aliceDb.collection("users").doc(ALICE_UID).collection("creations").doc("creation_spoofed");
  
  await assertFails(creationRef.set({
    userId: BOB_UID, // Spoofed!
    title: "Spoofed Creation",
    type: "IMAGE",
    prompt: "Attempting to spoof userId",
    timestamp: Date.now(),
    createdAt: new Date(),
  }));
});

test("Authenticated user: can write own credit transaction ledger entry", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const txRef = aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_100");
  await assertSucceeds(txRef.set({
    transactionId: "tx_100",
    userId: ALICE_UID,
    amount: -5,
    category: "IMAGE",
    description: "Generated image",
    resultingBalance: 95,
    timestamp: Date.now(),
    createdAt: new Date(),
  }));
});

test("Authenticated buyer: cannot forge marketplace sale with another buyerUid", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const saleRef = bobDb.collection("users").doc(ALICE_UID).collection("marketplace_sales").doc("sale_1");
  await assertFails(saleRef.set({
    sellerUid: ALICE_UID,
    buyerUid: ALICE_UID, // Spoofed buyerUid (Bob pretending Alice bought it)
    creationId: "c1",
    itemTitle: "Spaceship",
    itemType: "MODEL_3D",
    priceUsd: 9.99,
    priceLabel: "$9.99",
    timestamp: Date.now(),
    createdAt: new Date(),
  }));
});

test("Diagnostics health check: authenticated get allowed, unauthenticated denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(unauthDb.collection("system_health").doc("ping").get());
  await assertSucceeds(aliceDb.collection("system_health").doc("ping").get());
});

