const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_1";
const BOB_UID = "bob_owner_2";
const ADMIN_UID = "admin_uid_3";
const ADMIN_EMAIL = "varshinielectronics.mncl@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 5000) {
  return new Date(Date.now() - msOffset);
}

function buildValidRoomPayload(ownerId) {
  const ts = pastDate(10000);
  return {
    ownerId,
    ownerName: "Ramesh Kumar",
    ownerPhone: "9876543210",
    ownerVerified: false,
    title: "Spacious 1BHK near R.P. Road",
    roomType: "1BHK",
    locality: "R.P. Road",
    address: "H.No 4-2-112, Beside Sri Sai Temple, R.P. Road, Mancherial",
    tenantPreference: "Family",
    monthlyRent: 6500,
    advanceAmount: 13000,
    depositRefundable: true,
    maintenance: 300,
    electricityCharges: "Meter Reading (₹8/unit)",
    waterFacility: "24x7 Bore + Municipal Water",
    roomSize: "650 sq.ft",
    bedrooms: 1,
    bathrooms: 1,
    furnishing: "Semi-Furnished",
    parking: "Bike",
    facilities: ["Water Facility", "Electricity", "Kitchen", "Parking Available"],
    description: "Clean airy 1BHK on 1st floor with balcony and good ventilation.",
    images: [],
    latitude: 18.8714,
    longitude: 79.4443,
    availableFrom: "Immediate",
    availabilityStatus: "AVAILABLE",
    approvalStatus: "PENDING",
    featured: false,
    viewCount: 0,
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
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("rooms").where("approvalStatus", "==", "APPROVED").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("settings").doc("app_config").get());
  await assertFails(
    unauthDb.collection("rooms").doc("room_unauth").set(buildValidRoomPayload(ALICE_UID))
  );
});

test("Users: self-registration allows USER or OWNER, blocks ADMIN escalation and cross-user reads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const ts = pastDate();

  // Valid USER registration
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Alice Reddy",
      phone: "9876500001",
      email: "alice@example.com",
      role: "USER",
      preferredLanguage: "BOTH",
      accountStatus: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid partial update (upgrade to OWNER + update phone)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "OWNER",
      phone: "9876500002",
      updatedAt: pastDate(1000),
    })
  );

  // Reject self-promotion to ADMIN
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: pastDate(500),
    })
  );

  // Reject self-registration directly as ADMIN
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      name: "Bob",
      phone: "9876500003",
      email: "bob@example.com",
      role: "ADMIN",
      accountStatus: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject cross-user PII read and list
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Admin security: verified admin email succeeds, unverified spoofed email fails", async () => {
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(spoofedAdminDb.collection("users").get());
  await assertFails(
    spoofedAdminDb.collection("settings").doc("app_config").set({
      appName: "Mancherial To-Let",
      appNotice: "Hacked",
      localities: ["Mancherial"],
      roomCategories: ["1BHK"],
      promoBanners: [],
      maintenanceMode: false,
      supportPhone: "9999999999",
      supportEmail: ADMIN_EMAIL,
      updatedAt: pastDate(),
    })
  );

  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(realAdminDb.collection("users").get());
  await assertSucceeds(
    realAdminDb.collection("settings").doc("app_config").set({
      appName: "Mancherial To-Let",
      appNotice: "Welcome to Mancherial To-Let",
      localities: ["Mancherial", "R.P. Road", "Naspur"],
      roomCategories: ["Single Room", "1BHK", "2BHK"],
      promoBanners: ["Zero Brokerage - Direct from Owners"],
      maintenanceMode: false,
      supportPhone: "9000000000",
      supportEmail: ADMIN_EMAIL,
      updatedAt: pastDate(),
    })
  );
});

test("Rooms: owner create starts PENDING, admin approves, public queries APPROVED only, owner edits own only", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();

  // Owner cannot create pre-approved room
  const badRoom = buildValidRoomPayload(BOB_UID);
  badRoom.approvalStatus = "APPROVED";
  await assertFails(bobDb.collection("rooms").doc("room_bad").set(badRoom));

  // Owner creates valid PENDING room
  await assertSucceeds(bobDb.collection("rooms").doc("room_1").set(buildValidRoomPayload(BOB_UID)));

  // Other user cannot read PENDING room directly or via unfiltered list
  await assertFails(aliceDb.collection("rooms").doc("room_1").get());
  await assertFails(aliceDb.collection("rooms").get());

  // Owner can list own rooms
  await assertSucceeds(bobDb.collection("rooms").where("ownerId", "==", BOB_UID).get());

  // Owner cannot self-approve
  await assertFails(
    bobDb.collection("rooms").doc("room_1").update({
      approvalStatus: "APPROVED",
      updatedAt: pastDate(1000),
    })
  );

  // Admin approves and verifies owner
  await assertSucceeds(
    adminDb.collection("rooms").doc("room_1").update({
      approvalStatus: "APPROVED",
      ownerVerified: true,
      featured: true,
      updatedAt: pastDate(1000),
    })
  );

  // Public user query aligned with approvalStatus == APPROVED succeeds
  await assertSucceeds(aliceDb.collection("rooms").where("approvalStatus", "==", "APPROVED").get());

  // User can increment viewCount by +1 only
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_1").update({
      viewCount: 1,
    })
  );
  await assertFails(
    aliceDb.collection("rooms").doc("room_1").update({
      viewCount: 99,
    })
  );

  // Non-owner cannot edit or delete room
  await assertFails(
    aliceDb.collection("rooms").doc("room_1").update({
      monthlyRent: 1000,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(aliceDb.collection("rooms").doc("room_1").delete());

  // Owner can mark BOOKED, update rent, and attach compressed Blaze-free data URI photos (up to 10)
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1").update({
      availabilityStatus: "BOOKED",
      monthlyRent: 7000,
      images: ["data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/2wBDAAgGBgcGBQgHBwcJCQgKDBQNDAsL"],
      updatedAt: pastDate(500),
    })
  );

  // Reject more than 10 images
  await assertFails(
    bobDb.collection("rooms").doc("room_1").update({
      images: Array.from({ length: 11 }, (_, i) => `data:image/jpeg;base64,img_${i}`),
      updatedAt: pastDate(400),
    })
  );
});

test("Favourites, Enquiries, Reports, and Notifications follow strict isolation & relational checks", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    const room = buildValidRoomPayload(BOB_UID);
    room.approvalStatus = "APPROVED";
    await db.collection("rooms").doc("room_1").set(room);
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const ts = pastDate();

  // Favourites
  const favId = `${ALICE_UID}_room_1`;
  await assertSucceeds(
    aliceDb.collection("favourites").doc(favId).set({
      userId: ALICE_UID,
      roomId: "room_1",
      createdAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("favourites").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("favourites").doc(favId).get());
  await assertSucceeds(aliceDb.collection("favourites").doc(favId).delete());

  // Enquiries
  await assertSucceeds(
    aliceDb.collection("enquiries").doc("enq_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      userPhone: "9876500001",
      ownerId: BOB_UID,
      roomId: "room_1",
      roomTitle: "Spacious 1BHK near R.P. Road",
      message: "Is this room available for a family from next Monday?",
      status: "NEW",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("enquiries").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(bobDb.collection("enquiries").where("ownerId", "==", BOB_UID).get());
  await assertSucceeds(
    bobDb.collection("enquiries").doc("enq_1").update({
      status: "CONTACTED",
      updatedAt: pastDate(1000),
    })
  );

  // Enquiry notification to room owner succeeds; arbitrary broadcast fails for non-admin
  await assertSucceeds(
    aliceDb.collection("notifications").doc("notif_1").set({
      userId: BOB_UID,
      title: "New Enquiry",
      message: "Alice sent an enquiry for Spacious 1BHK near R.P. Road",
      type: "ENQUIRY",
      roomId: "room_1",
      readStatus: false,
      createdAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("notifications").doc("notif_spam").set({
      userId: "ALL",
      title: "Spam",
      message: "Broadcast spam",
      type: "ANNOUNCEMENT",
      readStatus: false,
      createdAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("notifications").where("userId", "in", [BOB_UID, "ALL"]).get());
  await assertSucceeds(
    bobDb.collection("notifications").doc("notif_1").update({
      readStatus: true,
    })
  );

  // Reports
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      userId: ALICE_UID,
      reporterName: "Alice",
      roomId: "room_1",
      roomTitle: "Spacious 1BHK near R.P. Road",
      reason: "Wrong Rent Listed",
      details: "Owner quoted higher rent on call.",
      status: "OPEN",
      adminAction: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("reports").doc("rep_1").update({
      status: "RESOLVED",
      adminAction: "Fake",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    adminDb.collection("reports").doc("rep_1").update({
      status: "RESOLVED",
      adminAction: "Verified and warned owner",
      updatedAt: pastDate(500),
    })
  );
});

test("Phone OTP users (without email claim) can register, browse, post rooms, and cannot access Admin", async () => {
  const phoneUid = "phone_user_mncl";
  const phoneDb = testEnv.authenticatedContext(phoneUid, {
    phone_number: "+919876543210",
  }).firestore();
  const ts = pastDate();

  // Register user profile with blank email and +91 phone
  await assertSucceeds(
    phoneDb.collection("users").doc(phoneUid).set({
      userId: phoneUid,
      name: "Srinivas Rao",
      phone: "+919876543210",
      email: "",
      role: "OWNER",
      preferredLanguage: "TE",
      accountStatus: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Create PENDING room listing with numeric rent/advance/maintenance
  await assertSucceeds(
    phoneDb.collection("rooms").doc("room_phone_1").set(buildValidRoomPayload(phoneUid))
  );

  // Browse approved rooms
  await assertSucceeds(
    phoneDb.collection("rooms").where("approvalStatus", "==", "APPROVED").get()
  );

  // Admin collections and actions remain blocked for Phone OTP user
  await assertFails(phoneDb.collection("users").get());
  await assertFails(
    phoneDb.collection("rooms").doc("room_phone_1").update({
      approvalStatus: "APPROVED",
      updatedAt: pastDate(500),
    })
  );
});

test("Backend /admins role verification, blocked account enforcement, and admin delete fake listing", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const ts = pastDate();

  // Regular user cannot self-create /admins/{uid}
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      createdAt: ts,
    })
  );

  // Admin creates user profile & room for Bob, then blocks Bob
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      name: "Bob Fake Owner",
      phone: "9876543210",
      email: "bob@example.com",
      role: "OWNER",
      preferredLanguage: "EN",
      accountStatus: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("rooms").doc("room_fake").set(buildValidRoomPayload(BOB_UID)));

  // Blocked user cannot post new rooms or edit existing rooms
  await assertSucceeds(
    adminDb.collection("users").doc(BOB_UID).update({
      accountStatus: "BLOCKED",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("rooms").doc("room_fake_2").set(buildValidRoomPayload(BOB_UID)));
  await assertFails(
    bobDb.collection("rooms").doc("room_fake").update({
      monthlyRent: 4000,
      updatedAt: pastDate(500),
    })
  );

  // Admin can delete fake reported room; Bob cannot unblock himself
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).update({
      accountStatus: "ACTIVE",
      updatedAt: pastDate(400),
    })
  );
  await assertSucceeds(adminDb.collection("rooms").doc("room_fake").delete());

  // Admin can authorize a secondary admin via /admins/{uid}, enabling them to list users
  await assertSucceeds(
    adminDb.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      createdAt: pastDate(300),
    })
  );
  await assertSucceeds(aliceDb.collection("users").get());
});

test("Admin can update settings with heroBannerImage and Mancherial/ACC localities; non-admin denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const ts = pastDate();

  const settingsPayload = {
    appName: "Mancherial To-Let",
    appNotice: "Direct from Owners",
    heroBannerImage: "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/2wBDAAgGBgcGBQgHBwcJCQgKDBQNDAsL",
    localities: ["Mancherial", "ACC", "R.P. Road", "Naspur"],
    roomCategories: ["Single Room", "1BHK"],
    promoBanners: ["Zero Brokerage"],
    maintenanceMode: false,
    supportPhone: "+919908156230",
    supportEmail: ADMIN_EMAIL,
    paidModeEnabled: true,
    paidFeeAmountInr: 200,
    paidScope: "OWNER_LISTING",
    paymentUpiId: "9908156230@ybl",
    paymentNote: "Pay via UPI and submit UTR",
    updatedAt: ts,
  };

  await assertFails(aliceDb.collection("settings").doc("app_config").set(settingsPayload));
  await assertSucceeds(adminDb.collection("settings").doc("app_config").set(settingsPayload));
  await assertSucceeds(aliceDb.collection("settings").doc("app_config").get());
});

test("Payments: user submits PENDING request only, cannot self-approve or escalate paidAccessActive, admin approves", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const ts = pastDate();

  // Alice creates valid user profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Alice Reddy",
      phone: "9876500001",
      email: "alice@example.com",
      role: "OWNER",
      preferredLanguage: "BOTH",
      accountStatus: "ACTIVE",
      paidAccessActive: false,
      paidPlanAmountInr: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // User cannot self-grant paidAccessActive
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      paidAccessActive: true,
      paidPlanAmountInr: 200,
      updatedAt: pastDate(1000),
    })
  );

  // User cannot create pre-approved payment
  await assertFails(
    aliceDb.collection("payments").doc("pay_cheat").set({
      userId: ALICE_UID,
      userName: "Alice Reddy",
      userPhone: "9876500001",
      userEmail: "alice@example.com",
      purpose: "OWNER_LISTING",
      amountInr: 100,
      upiReference: "UTR1234567890",
      note: "",
      status: "APPROVED",
      adminNote: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid PENDING payment submission succeeds
  await assertSucceeds(
    aliceDb.collection("payments").doc("pay_1").set({
      userId: ALICE_UID,
      userName: "Alice Reddy",
      userPhone: "9876500001",
      userEmail: "alice@example.com",
      purpose: "OWNER_LISTING",
      amountInr: 100,
      upiReference: "UTR1234567890",
      note: "Paid via PhonePe",
      status: "PENDING",
      adminNote: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user read denied; owner list allowed
  await assertFails(bobDb.collection("payments").doc("pay_1").get());
  await assertSucceeds(aliceDb.collection("payments").where("userId", "==", ALICE_UID).get());

  // Non-admin cannot approve own payment
  await assertFails(
    aliceDb.collection("payments").doc("pay_1").update({
      status: "APPROVED",
      updatedAt: pastDate(500),
    })
  );

  // Admin approves payment and activates user's paid pass
  await assertSucceeds(
    adminDb.collection("payments").doc("pay_1").update({
      status: "APPROVED",
      adminNote: "Verified UTR",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      paidAccessActive: true,
      paidPlanAmountInr: 100,
      updatedAt: pastDate(400),
    })
  );

  // SEARCH_ROOMS payment submission also succeeds
  await assertSucceeds(
    aliceDb.collection("payments").doc("pay_search_1").set({
      userId: ALICE_UID,
      userName: "Alice Reddy",
      userPhone: "9876500001",
      userEmail: "alice@example.com",
      purpose: "SEARCH_ROOMS",
      amountInr: 100,
      upiReference: "UTR9988776655",
      note: "Unlock more rooms",
      status: "PENDING",
      adminNote: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("AdminSecurity: only Admin can read or write /adminSecurity/config, and Admin can configure search room limits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const ts = pastDate();

  const secPayload = {
    pinEnabled: true,
    pinHash: "a1b2c3d4e5f60708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f20",
    pinSalt: "salt1234",
    requireGoogleReauthOnAdmin: true,
    autoLockOnExit: true,
    updatedAt: ts,
  };

  // Normal user cannot write or read adminSecurity
  await assertFails(aliceDb.collection("adminSecurity").doc("config").set(secPayload));
  await assertFails(aliceDb.collection("adminSecurity").doc("config").get());

  // Admin can write and read adminSecurity
  await assertSucceeds(adminDb.collection("adminSecurity").doc("config").set(secPayload));
  await assertSucceeds(adminDb.collection("adminSecurity").doc("config").get());

  // Regular user still denied read after creation
  await assertFails(aliceDb.collection("adminSecurity").doc("config").get());

  // Admin can configure separate Owner/User/Search Rooms paid amounts & limits
  await assertSucceeds(
    adminDb.collection("settings").doc("app_config").set({
      appName: "Mancherial To-Let",
      appNotice: "Direct from Owners",
      heroBannerImage: "",
      localities: ["Mancherial", "ACC", "R.P. Road"],
      roomCategories: ["Single Room", "1BHK"],
      promoBanners: ["Zero Brokerage"],
      maintenanceMode: false,
      supportPhone: "+919908156230",
      supportEmail: ADMIN_EMAIL,
      paidModeEnabled: true,
      paidFeeAmountInr: 100,
      paidScope: "OWNER_LISTING",
      ownerPaidEnabled: true,
      ownerPaidAmountInr: 200,
      userPaidEnabled: true,
      userPaidAmountInr: 100,
      paymentUpiId: "9908156230@ybl",
      paymentNote: "Pay via UPI",
      searchLimitEnabled: true,
      freeSearchRoomLimit: 5,
      searchPaidUnlockEnabled: true,
      searchPaidAmountInr: 50,
      updatedAt: ts,
    })
  );

  // Regular user cannot self-escalate searchRoomsPassActive / ownerPassActive / userPassActive
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      searchRoomsPassActive: true,
      updatedAt: pastDate(100),
    })
  );
});
