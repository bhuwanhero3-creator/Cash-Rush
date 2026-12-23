const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_bhuwan";
const ADMIN_EMAIL = "bhuwanhero3@gmail.com";
const PLAYER_A = "player_alice";
const PLAYER_B = "player_bob";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast() {
  return new Date(Date.now() - 2000);
}

function validUserPayload(uid, email, name = "Player") {
  const ts = nowPast();
  return {
    userId: uid,
    displayName: name,
    email,
    freeFireName: "",
    freeFireUid: "",
    esewaId: "",
    depositBalance: 0,
    winningBalance: 0,
    matchesPlayed: 0,
    totalWins: 0,
    totalKills: 0,
    banned: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validTournamentPayload(createdBy = ADMIN_UID) {
  const ts = nowPast();
  return {
    title: "Evening Bermuda Solo",
    mode: "FULL_MAP",
    mapName: "Bermuda",
    teamType: "SOLO",
    entryFee: 30,
    prizePool: 1200,
    perKillPrize: 15,
    maxSlots: 48,
    filledSlots: 0,
    status: "OPEN",
    matchTimeLabel: "Today, 8:00 PM NPT",
    matchTimeMillis: Date.now() + 3600000,
    rulesText: "No hacks or teaming.",
    roomReleased: false,
    createdBy,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("tournaments").get());
  await assertFails(unauth.collection("users").doc(PLAYER_A).get());
  await assertFails(unauth.collection("app_settings").doc("config").get());
  await assertFails(unauth.collection("wallet_transactions").get());
});

test("Player profile creation enforces zero starting balances and blocks self-credit", async () => {
  const alice = testEnv.authenticatedContext(PLAYER_A, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  // Valid creation succeeds
  await assertSucceeds(
    alice.collection("users").doc(PLAYER_A).set(validUserPayload(PLAYER_A, "alice@example.com", "Alice"))
  );

  // Player cannot edit depositBalance directly
  await assertFails(
    alice.collection("users").doc(PLAYER_A).update({
      depositBalance: 99999,
      updatedAt: nowPast(),
    })
  );

  // Player can update profile info only
  await assertSucceeds(
    alice.collection("users").doc(PLAYER_A).update({
      displayName: "Alice FF",
      freeFireName: "ALICE_OP",
      freeFireUid: "123456789",
      esewaId: "9800000001",
      updatedAt: nowPast(),
    })
  );

  // Player cannot start with fake balance
  const bob = testEnv.authenticatedContext(PLAYER_B, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  await assertFails(
    bob.collection("users").doc(PLAYER_B).set({
      ...validUserPayload(PLAYER_B, "bob@example.com", "Bob"),
      depositBalance: 500,
    })
  );

  // Player cannot read another player's profile or list users
  await assertFails(bob.collection("users").doc(PLAYER_A).get());
  await assertFails(bob.collection("users").get());
});

test("Admin email spoofing (email_verified: false) is rejected", async () => {
  const spoofer = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(
    spoofer.collection("tournaments").doc("t_spoof").set(validTournamentPayload("spoof_uid"))
  );
  await assertFails(spoofer.collection("users").get());
});

test("Phone-authenticated player can register with phoneNumber and cannot access admin routes", async () => {
  const phoneUid = "phone_player_977";
  const phoneUser = testEnv.authenticatedContext(phoneUid, {
    phone_number: "+9779812345678",
  }).firestore();

  await assertSucceeds(
    phoneUser.collection("users").doc(phoneUid).set({
      ...validUserPayload(phoneUid, "", "Bikash FF"),
      phoneNumber: "+9779812345678",
    })
  );

  // Phone-only user cannot spoof phoneNumber change or edit balance
  await assertFails(
    phoneUser.collection("users").doc(phoneUid).update({
      phoneNumber: "+9779800000000",
      updatedAt: nowPast(),
    })
  );

  // Google user with blank phoneNumber can link it once
  const googleLinkUid = "google_link_user";
  const googleLinkDb = testEnv.authenticatedContext(googleLinkUid, {
    email: "link@example.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    googleLinkDb.collection("users").doc(googleLinkUid).set({
      ...validUserPayload(googleLinkUid, "link@example.com", "Link Player"),
      phoneNumber: "",
    })
  );
  await assertSucceeds(
    googleLinkDb.collection("users").doc(googleLinkUid).update({
      phoneNumber: "+9779841000000",
      esewaId: "9841000000",
      updatedAt: nowPast(),
    })
  );
  await assertFails(
    googleLinkDb.collection("users").doc(googleLinkUid).update({
      phoneNumber: "+9779800000000",
      updatedAt: nowPast(),
    })
  );
  await assertFails(
    phoneUser.collection("users").doc(phoneUid).update({
      winningBalance: 500,
      updatedAt: nowPast(),
    })
  );

  // Phone-only user cannot create tournaments or list users
  await assertFails(
    phoneUser.collection("tournaments").doc("t_phone").set(validTournamentPayload(phoneUid))
  );
  await assertFails(phoneUser.collection("users").get());
});

test("Verified admin can create rooms, release secret credentials, and configure WhatsApp/eSewa", async () => {
  const admin = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    admin.collection("tournaments").doc("room_1").set(validTournamentPayload(ADMIN_UID))
  );
  await assertSucceeds(
    admin.collection("tournaments").doc("room_1").collection("secrets").doc("room").set({
      roomId: "884422",
      roomPassword: "999",
      note: "Start at 8 PM sharp",
      updatedAt: nowPast(),
    })
  );
  await assertSucceeds(
    admin.collection("app_settings").doc("config").set({
      supportWhatsapp: "9763804979",
      supportEmail: ADMIN_EMAIL,
      supportHours: "7 AM - 11 PM NPT",
      esewaMerchantNumber: "9763804979",
      esewaMerchantName: "Fire Arena NP",
      esewaMerchantCode: "EPAYTEST",
      esewaEnvironment: "MANUAL_QR",
      esewaQrBase64: "SAMPLE_BASE64_QR_DATA",
      globalGameRules: "No hacks. Enter valid IGN and UID.",
      minDeposit: 50,
      minWithdraw: 100,
      announcementBanner: "Daily rooms live!",
      maintenanceMode: false,
      updatedAt: nowPast(),
    })
  );
  // Reject oversized QR string (>400,000 chars)
  await assertFails(
    admin.collection("app_settings").doc("config").set({
      supportWhatsapp: "9763804979",
      supportEmail: ADMIN_EMAIL,
      supportHours: "7 AM - 11 PM NPT",
      esewaMerchantNumber: "9763804979",
      esewaMerchantName: "Fire Arena NP",
      esewaMerchantCode: "EPAYTEST",
      esewaEnvironment: "MANUAL_QR",
      esewaQrBase64: "A".repeat(400001),
      globalGameRules: "No hacks.",
      minDeposit: 50,
      minWithdraw: 100,
      announcementBanner: "Daily rooms live!",
      maintenanceMode: false,
      updatedAt: nowPast(),
    })
  );
});

test("Room ID & password are hidden from non-joined players and visible only to joined participants", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("tournaments").doc("room_1").set(validTournamentPayload(ADMIN_UID));
    await db.collection("tournaments").doc("room_1").collection("secrets").doc("room").set({
      roomId: "123456",
      roomPassword: "777",
      note: "Join early",
      updatedAt: nowPast(),
    });
    await db.collection("tournaments").doc("room_1").collection("participants").doc(PLAYER_A).set({
      userId: PLAYER_A,
      tournamentId: "room_1",
      freeFireName: "ALICE_OP",
      freeFireUid: "1234567",
      slotNumber: 1,
      entryFeePaid: 30,
      kills: 0,
      placement: 0,
      prizeWon: 0,
      createdAt: nowPast(),
      updatedAt: nowPast(),
    });
  });

  const alice = testEnv.authenticatedContext(PLAYER_A).firestore();
  const bob = testEnv.authenticatedContext(PLAYER_B).firestore();

  await assertSucceeds(
    alice.collection("tournaments").doc("room_1").collection("secrets").doc("room").get()
  );
  await assertFails(
    bob.collection("tournaments").doc("room_1").collection("secrets").doc("room").get()
  );
});

test("Player atomic join batch succeeds with exact entry fee deduction", async () => {
  const ts = nowPast();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(PLAYER_A).set({
      ...validUserPayload(PLAYER_A, "alice@example.com", "Alice"),
      depositBalance: 100,
    });
    await db.collection("tournaments").doc("room_join").set(validTournamentPayload(ADMIN_UID));
  });

  const alice = testEnv.authenticatedContext(PLAYER_A).firestore();
  const batch = alice.batch();

  batch.set(
    alice.collection("tournaments").doc("room_join").collection("participants").doc(PLAYER_A),
    {
      userId: PLAYER_A,
      tournamentId: "room_join",
      freeFireName: "ALICE_OP",
      freeFireUid: "99887766",
      slotNumber: 1,
      entryFeePaid: 30,
      kills: 0,
      placement: 0,
      prizeWon: 0,
      createdAt: ts,
      updatedAt: ts,
    }
  );
  batch.set(
    alice.collection("users").doc(PLAYER_A).collection("joined_matches").doc("room_join"),
    {
      userId: PLAYER_A,
      tournamentId: "room_join",
      tournamentTitle: "Evening Bermuda Solo",
      mode: "FULL_MAP",
      mapName: "Bermuda",
      matchTimeLabel: "Today, 8:00 PM NPT",
      entryFeePaid: 30,
      freeFireName: "ALICE_OP",
      freeFireUid: "99887766",
      slotNumber: 1,
      kills: 0,
      prizeWon: 0,
      createdAt: ts,
      updatedAt: ts,
    }
  );
  batch.update(alice.collection("tournaments").doc("room_join"), {
    filledSlots: 1,
    updatedAt: nowPast(),
  });
  batch.update(alice.collection("users").doc(PLAYER_A), {
    depositBalance: 70,
    winningBalance: 0,
    matchesPlayed: 1,
    lastActionTournamentId: "room_join",
    updatedAt: nowPast(),
  });
  batch.set(alice.collection("wallet_transactions").doc("tx_entry_1"), {
    userId: PLAYER_A,
    userDisplayName: "Alice",
    type: "ENTRY_FEE",
    status: "APPROVED",
    amount: 30,
    esewaId: "",
    referenceCode: "",
    tournamentId: "room_join",
    note: "Joined Evening Bermuda Solo",
    createdAt: ts,
    updatedAt: ts,
  });

  await assertSucceeds(batch.commit());
});

test("Players can only create PENDING deposit/withdraw requests and query their own transactions", async () => {
  const alice = testEnv.authenticatedContext(PLAYER_A).firestore();
  const ts = nowPast();

  // Valid PENDING deposit succeeds
  await assertSucceeds(
    alice.collection("wallet_transactions").doc("tx_dep_1").set({
      userId: PLAYER_A,
      userDisplayName: "Alice",
      type: "DEPOSIT",
      status: "PENDING",
      amount: 500,
      esewaId: "9800000001",
      referenceCode: "000XYZ",
      tournamentId: "",
      note: "eSewa deposit awaiting verification",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Player cannot self-approve deposit
  await assertFails(
    alice.collection("wallet_transactions").doc("tx_dep_fake").set({
      userId: PLAYER_A,
      userDisplayName: "Alice",
      type: "DEPOSIT",
      status: "APPROVED",
      amount: 5000,
      esewaId: "9800000001",
      referenceCode: "FAKE",
      tournamentId: "",
      note: "hack",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered query succeeds, unfiltered query fails
  await assertSucceeds(
    alice.collection("wallet_transactions").where("userId", "==", PLAYER_A).get()
  );
  await assertFails(alice.collection("wallet_transactions").get());
});
