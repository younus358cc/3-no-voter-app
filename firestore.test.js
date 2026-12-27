const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_001";
const COORD_UID = "coord_001";
const VOL_UID = "vol_001";
const STRANGER_UID = "stranger_999";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

async function seedRoles() {
  const ts = nowPast(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: "ayounus358cc@gmail.com",
      displayName: "মোঃ ইউনুস (অ্যাডমিন)",
      role: "ADMIN",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(COORD_UID).set({
      userId: COORD_UID,
      email: "coord@ward3.local",
      displayName: "করিম সমন্বয়কারী",
      role: "COORDINATOR",
      assignedCenter: "পূর্ব পাড়া সরকারি প্রাথমিক বিদ্যালয়",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(VOL_UID).set({
      userId: VOL_UID,
      email: "vol@ward3.local",
      displayName: "রাকিব স্বেচ্ছাসেবক",
      role: "VOLUNTEER",
      assignedPara: "পূর্ব পাড়া",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
  });
}

function sampleVoterPayload(creatorUid, ts) {
  return {
    campaignId: "ward-3",
    serialNo: 101,
    voterNo: "3010101",
    fullName: "মোঃ আব্দুল রহিম",
    fatherOrHusbandName: "মোঃ করিম উদ্দিন",
    motherName: "আমেনা বেগম",
    para: "পূর্ব পাড়া",
    houseName: "মোল্লা বাড়ি",
    householdKey: "পূর্ব পাড়া|মোল্লা বাড়ি",
    pollingCenter: "পূর্ব পাড়া সরকারি প্রাথমিক বিদ্যালয়",
    boothNo: "বুট-১ (পুরুষ)",
    gender: "MALE",
    age: 42,
    ageGroup: "MIDDLE_41_60",
    supportStatus: "CONFIRMED",
    verified: true,
    followUpNote: "বাড়িতে সাক্ষাৎ সম্পন্ন",
    maskedNid: "••••••4521",
    maskedPhone: "017••-•••210",
    createdByUid: creatorUid,
    updatedByUid: creatorUid,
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

test("Unauthenticated users cannot read or write any campaign data", async () => {
  await seedRoles();
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("voters").where("campaignId", "==", "ward-3").get());
  await assertFails(db.collection("volunteers").where("campaignId", "==", "ward-3").get());
  await assertFails(db.collection("users").doc(ADMIN_UID).get());
  await assertFails(db.collection("voters").doc("v1").set(sampleVoterPayload(ADMIN_UID, nowPast())));
});

test("New user can self-register only as VOLUNTEER, never ADMIN", async () => {
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID, {
    email: "newuser@example.com",
    email_verified: true,
  }).firestore();
  const ts = nowPast();

  // Attempt privilege escalation to ADMIN
  await assertFails(strangerDb.collection("users").doc(STRANGER_UID).set({
    userId: STRANGER_UID,
    email: "newuser@example.com",
    displayName: "Attacker",
    role: "ADMIN",
    active: true,
    createdAt: ts,
    updatedAt: ts,
  }));

  // Valid volunteer self-registration succeeds
  await assertSucceeds(strangerDb.collection("users").doc(STRANGER_UID).set({
    userId: STRANGER_UID,
    email: "newuser@example.com",
    displayName: "নতুন স্বেচ্ছাসেবক",
    role: "VOLUNTEER",
    active: true,
    createdAt: ts,
    updatedAt: ts,
  }));

  // Volunteer cannot promote self to COORDINATOR/ADMIN
  await assertFails(strangerDb.collection("users").doc(STRANGER_UID).update({
    role: "ADMIN",
    updatedAt: nowPast(1000),
  }));
});

test("Bootstrapped admin email requires email_verified == true", async () => {
  const spoofedDb = testEnv.authenticatedContext("spoof_uid", {
    email: "ayounus358cc@gmail.com",
    email_verified: false,
  }).firestore();
  await assertFails(
    spoofedDb.collection("voters").doc("v1").set(sampleVoterPayload("spoof_uid", nowPast()))
  );

  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "ayounus358cc@gmail.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    realAdminDb.collection("voters").doc("v1").set(sampleVoterPayload(ADMIN_UID, nowPast()))
  );
});

test("Voter RBAC: Admin full CRUD, Coordinator limited update, Volunteer status & note only, PII isolated", async () => {
  await seedRoles();
  const ts = nowPast(10000);
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "ayounus358cc@gmail.com",
    email_verified: true,
  }).firestore();
  const coordDb = testEnv.authenticatedContext(COORD_UID).firestore();
  const volDb = testEnv.authenticatedContext(VOL_UID).firestore();

  // Admin creates voter and isolated PII doc
  await assertSucceeds(adminDb.collection("voters").doc("v101").set(sampleVoterPayload(ADMIN_UID, ts)));
  await assertSucceeds(adminDb.collection("voters").doc("v101").collection("private").doc("pii").set({
    rawNid: "1984269104521",
    rawDob: "1984-03-14",
    fullPhone: "01711004210",
    fullAddress: "মোল্লা বাড়ি, পূর্ব পাড়া, ওয়ার্ড ৩",
    createdByUid: ADMIN_UID,
    createdAt: ts,
    updatedAt: ts,
  }));

  // Filtered query succeeds for all team members; unfiltered query fails
  await assertSucceeds(volDb.collection("voters").where("campaignId", "==", "ward-3").get());
  await assertFails(volDb.collection("voters").get());

  // Volunteer CANNOT read raw PII subcollection
  await assertFails(volDb.collection("voters").doc("v101").collection("private").doc("pii").get());
  // Coordinator & Admin CAN read raw PII
  await assertSucceeds(coordDb.collection("voters").doc("v101").collection("private").doc("pii").get());
  await assertSucceeds(adminDb.collection("voters").doc("v101").collection("private").doc("pii").get());

  // Volunteer CAN update supportStatus and followUpNote
  await assertSucceeds(volDb.collection("voters").doc("v101").update({
    supportStatus: "LIKELY",
    followUpNote: "পুনরায় যোগাযোগ করতে হবে",
    updatedByUid: VOL_UID,
    updatedAt: nowPast(1000),
  }));

  // Volunteer CANNOT toggle verified, edit name, or delete voter
  await assertFails(volDb.collection("voters").doc("v101").update({
    verified: false,
    updatedByUid: VOL_UID,
    updatedAt: nowPast(500),
  }));
  await assertFails(volDb.collection("voters").doc("v101").update({
    fullName: "Tampered",
    updatedByUid: VOL_UID,
    updatedAt: nowPast(500),
  }));
  await assertFails(volDb.collection("voters").doc("v101").delete());

  // Reject ghost field / @DocumentId `id` injection
  await assertFails(adminDb.collection("voters").doc("v102").set({
    id: "v102",
    ...sampleVoterPayload(ADMIN_UID, ts),
  }));

  // Reject future timestamp
  await assertFails(adminDb.collection("voters").doc("v103").set({
    ...sampleVoterPayload(ADMIN_UID, new Date(Date.now() + 60000)),
  }));

  // Admin can delete voter
  await assertSucceeds(adminDb.collection("voters").doc("v101").delete());
});

test("Audit logs are append-only and Admin-readable only", async () => {
  await seedRoles();
  const ts = nowPast(3000);
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "ayounus358cc@gmail.com",
    email_verified: true,
  }).firestore();
  const volDb = testEnv.authenticatedContext(VOL_UID).firestore();

  await assertSucceeds(volDb.collection("activity_logs").doc("log_1").set({
    campaignId: "ward-3",
    actorUid: VOL_UID,
    actorName: "রাকিব স্বেচ্ছাসেবক",
    actionType: "STATUS_UPDATE",
    summary: "ক্রমিক ১০১ ভোটারের অবস্থা হালনাগাদ",
    createdAt: ts,
  }));

  await assertFails(volDb.collection("activity_logs").where("campaignId", "==", "ward-3").get());
  await assertSucceeds(adminDb.collection("activity_logs").where("campaignId", "==", "ward-3").get());
  await assertFails(adminDb.collection("activity_logs").doc("log_1").delete());
});

test("Voter status overlays enforce RBAC for bundled Ward 3 roster", async () => {
  await seedRoles();
  const ts = nowPast(3000);
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const volDb = testEnv.authenticatedContext(VOL_UID).firestore();
  const coordDb = testEnv.authenticatedContext(COORD_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "ayounus358cc@gmail.com",
    email_verified: true,
  }).firestore();

  // Unauthenticated blocked
  await assertFails(unauthDb.collection("voter_statuses").where("campaignId", "==", "ward-3").get());

  // Volunteer cannot create overlay with verified == true
  await assertFails(volDb.collection("voter_statuses").doc("v_391162552821").set({
    campaignId: "ward-3",
    supportStatus: "CONFIRMED",
    verified: true,
    followUpNote: "অবৈধ যাচাই",
    updatedByUid: VOL_UID,
    createdAt: ts,
    updatedAt: ts,
  }));

  // Volunteer CAN create overlay with verified == false
  await assertSucceeds(volDb.collection("voter_statuses").doc("v_391162552821").set({
    campaignId: "ward-3",
    supportStatus: "LIKELY",
    verified: false,
    followUpNote: "সাক্ষাৎ হয়েছে",
    updatedByUid: VOL_UID,
    createdAt: ts,
    updatedAt: ts,
  }));

  // Volunteer cannot toggle verified or delete
  await assertFails(volDb.collection("voter_statuses").doc("v_391162552821").update({
    verified: true,
    updatedByUid: VOL_UID,
    updatedAt: nowPast(1000),
  }));
  await assertFails(volDb.collection("voter_statuses").doc("v_391162552821").delete());

  // Coordinator CAN toggle verified
  await assertSucceeds(coordDb.collection("voter_statuses").doc("v_391162552821").update({
    supportStatus: "CONFIRMED",
    verified: true,
    updatedByUid: COORD_UID,
    updatedAt: nowPast(500),
  }));

  // Admin can delete
  await assertSucceeds(adminDb.collection("voter_statuses").doc("v_391162552821").delete());
});

