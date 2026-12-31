const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const path = require("node:path");

const rutDir = path.dirname(require.resolve("@firebase/rules-unit-testing/package.json"));
const firebaseCompat = require(path.join(rutDir, "node_modules", "firebase", "compat", "app"));
require(path.join(rutDir, "node_modules", "firebase", "compat", "firestore"));
const serverTimestamp = () => firebaseCompat.firestore.FieldValue.serverTimestamp();

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_khenchela_01";
const BOB_UID = "bob_algiers_02";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated user: denied all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauth.collection("vault_projects").where("ownerId", "==", ALICE_UID).get());
  await assertFails(unauth.collection("innovation_vault").where("ownerUid", "==", ALICE_UID).get());
  await assertFails(unauth.collection("conversations").where("memberUids", "array-contains", ALICE_UID).get());
});

test("UserAccount PII isolation & anti-escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Valid create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Amira Benali",
      email: "amira@univ-khenchela.dz",
      profileType: "RESEARCHER",
      university: "Abbas Laghrour University, Khenchela",
      specialization: "Artificial Intelligence",
      bio: "AI and IoT agricultural innovation researcher.",
      skills: ["Kotlin", "TensorFlow", "IoT"],
      interests: ["AgriTech", "Smart Water"],
      verificationStatus: "UNVERIFIED",
      privacyPublicProfile: true,
      privacyAllowMessages: true,
      privacyAiConsent: false,
      privacyAnalyticsOptIn: false,
      biometricLockEnabled: false,
      preferredLanguage: "AR",
      subscriptionTier: "FREE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user PII read rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Cannot self-verify or self-upgrade subscriptionTier
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      verificationStatus: "VERIFIED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      subscriptionTier: "PRO",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "FR",
      privacyAiConsent: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Legacy vault_projects collection: deprecated and completely locked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertFails(
    aliceDb.collection("vault_projects").doc("vault_1").set({
      ownerId: ALICE_UID,
      ownerName: "Amira Benali",
      referenceCode: "INN-DZ-2026-9A41BC",
      title: "Smart Aures Irrigation Sensor",
      description: "Solar-powered soil moisture telemetry system tailored for Khenchela cedar and olive groves.",
      category: "AgriTech",
      accessLevel: "PRIVATE",
      sha256Digest: "8f434346648f6b96df89dda901c5176b10a6d83961dd3c1ac88b59b2dc327aa4",
      disclaimerAccepted: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("vault_projects").doc("legacy_1").set({
      ownerId: ALICE_UID,
      title: "Legacy project",
    });
  });

  await assertFails(aliceDb.collection("vault_projects").doc("legacy_1").get());
  await assertFails(aliceDb.collection("vault_projects").where("ownerId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("vault_projects").doc("legacy_1").get());
  await assertFails(aliceDb.collection("vault_projects").doc("legacy_1").delete());
});

test("Public Profiles: discoverable filter, follow updates, and verification immutability", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 4000);

  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Amira Benali",
      profileType: "RESEARCHER",
      university: "Abbas Laghrour University, Khenchela",
      specialization: "Artificial Intelligence",
      bio: "AI researcher",
      skills: ["Kotlin", "AI"],
      verified: false,
      discoverable: true,
      followersCount: 0,
      followerUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Discoverable query succeeds; unfiltered query fails
  await assertSucceeds(bobDb.collection("public_profiles").where("discoverable", "==", true).get());
  await assertFails(bobDb.collection("public_profiles").get());

  // Bob can follow Alice's discoverable profile
  await assertSucceeds(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      followersCount: 1,
      followerUids: [BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Negative follower count violates rules
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      followersCount: -1,
      followerUids: [],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice cannot self-set verified = true
  await assertFails(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      verified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice can toggle discoverable privacy setting
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      discoverable: false,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Community Posts & Comments: public visibility filter, engagement update, and ghost field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Amira Benali",
      authorRole: "RESEARCHER",
      authorInstitution: "Abbas Laghrour University, Khenchela",
      title: "Edge AI for Olive Grove Health",
      content: "Testing low-power computer vision nodes in Khenchela.",
      category: "AI & Robotics",
      hashtags: ["#Algeria", "#AgriTech", "#Khenchela"],
      visibility: "PUBLIC",
      likesCount: 0,
      likedByUids: [],
      commentsCount: 0,
      trendingScore: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Query aligned with visibility == PUBLIC succeeds; unfiltered fails
  await assertSucceeds(bobDb.collection("posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("posts").get());

  // Bob can like post_1
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 1,
      likedByUids: [BOB_UID],
      trendingScore: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot edit Alice's post content
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      title: "Hijacked Title",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field rejected on create
  await assertFails(
    aliceDb.collection("posts").doc("post_ghost").set({
      authorId: ALICE_UID,
      authorName: "Amira",
      authorRole: "RESEARCHER",
      title: "Test",
      content: "Test content",
      category: "Tech",
      visibility: "PUBLIC",
      likesCount: 0,
      commentsCount: 0,
      isAdminFeatured: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can comment on existing post
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c1").set({
      postId: "post_1",
      authorId: BOB_UID,
      authorName: "Yacine Mansouri",
      text: "Great initiative from Khenchela!",
      visibility: "PUBLIC",
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

test("Collaborations & Terminal State Locking + Institutions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("collaborations").doc("collab_1").set({
      ownerId: ALICE_UID,
      ownerName: "Amira Benali",
      ownerInstitution: "Abbas Laghrour University, Khenchela",
      projectTitle: "Autonomous Solar Drone",
      summary: "Seeking embedded firmware engineer and agricultural researcher.",
      neededRoles: ["Developer", "Researcher"],
      neededSkills: ["C++", "ROS2"],
      targetAudience: "ALL",
      status: "OPEN",
      visibility: "PUBLIC",
      applicantUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("collaborations").where("visibility", "==", "PUBLIC").get());
  await assertSucceeds(
    bobDb.collection("collaborations").doc("collab_1").update({
      applicantUids: [BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Close collaboration -> terminal state locks subsequent updates
  await assertSucceeds(
    aliceDb.collection("collaborations").doc("collab_1").update({
      status: "CLOSED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("collaborations").doc("collab_1").update({
      status: "OPEN",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Institutions
  await assertSucceeds(
    aliceDb.collection("institutions").doc("univ_abbas_laghrour").set({
      ownerId: ALICE_UID,
      name: "Abbas Laghrour University, Khenchela",
      nameAr: "جامعة عباس لغرور خنشلة",
      nameFr: "Université Abbes Laghrour, Khenchela",
      type: "UNIVERSITY",
      city: "Khenchela",
      country: "Algeria",
      description: "Leading Algerian public university fostering digital, agricultural, and industrial innovation.",
      announcement: "2026 National Student Startup & Patent Incubator Call Now Open.",
      opportunities: ["University Incubator", "AI & Robotics Lab", "Patent Guidance"],
      verified: false,
      publicListing: true,
      followerUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("institutions").where("publicListing", "==", true).get());
});

test("Messaging Conversations & Denormalized Member Subcollection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext("eve_999").firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").set({
      title: "Khenchela AgriTech Team",
      type: "GROUP",
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: ["Amira Benali", "Yacine Mansouri"],
      lastMessage: "Welcome to the workspace!",
      lastSenderId: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Member query succeeds; non-member blocked
  await assertSucceeds(bobDb.collection("conversations").where("memberUids", "array-contains", BOB_UID).get());
  await assertFails(eveDb.collection("conversations").doc("conv_1").get());

  // Bob sends a voice message with Firebase Storage URL
  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").set({
      conversationId: "conv_1",
      memberUids: [ALICE_UID, BOB_UID],
      senderId: BOB_UID,
      senderName: "Yacine Mansouri",
      text: "Voice note (0:14) - Prototype telemetry ready.",
      attachmentType: "VOICE",
      attachmentLabel: "voice_014.m4a",
      attachmentUrl: "https://firebasestorage.googleapis.com/v0/b/demo/o/chats%2Fconv_1%2Fbob%2Fvoice_014.m4a?alt=media",
      readByUids: [BOB_UID],
      createdAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").collection("messages").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(
    eveDb.collection("conversations").doc("conv_1").collection("messages").get()
  );
  await assertFails(
    eveDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").get()
  );
});

test("FCM Tokens: strict owner-only read/write isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").doc("token_abc123").set({
      token: "fcm_sample_token_value_1234567890",
      userId: ALICE_UID,
      platform: "ANDROID",
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").doc("token_abc123").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("fcm_tokens").doc("token_hijack").set({
      token: "fcm_sample_token_value_9999999999",
      userId: BOB_UID,
      platform: "ANDROID",
      updatedAt: now,
    })
  );
});

test("Verification Requests & Admin Badge Approval: client self-approval blocked, authorized admin allowed", async () => {
  const ADMIN_UID = "admin_algeria_01";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { admin: true }).firestore();
  const now = new Date(Date.now() - 3000);

  // Seed Alice's user and public profile docs
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Amira Benali",
      profileType: "RESEARCHER",
      university: "Abbas Laghrour University, Khenchela",
      verificationStatus: "UNVERIFIED",
      preferredLanguage: "AR",
      subscriptionTier: "FREE",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Amira Benali",
      profileType: "RESEARCHER",
      verified: false,
      discoverable: true,
      followersCount: 0,
      followerUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Clients cannot grant themselves admin
  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).set({ role: "ADMIN" }));

  // Clients cannot directly create a VERIFIED verification_request
  await assertFails(
    aliceDb.collection("verification_requests").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Amira Benali",
      profileType: "RESEARCHER",
      docLabel: "Student Card 2026",
      status: "VERIFIED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice submits valid PENDING request with uploaded Storage document URL
  await assertSucceeds(
    aliceDb.collection("verification_requests").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Amira Benali",
      university: "Abbas Laghrour University, Khenchela",
      profileType: "RESEARCHER",
      docLabel: "Faculty Card 2026",
      docUrl: "https://firebasestorage.googleapis.com/v0/b/demo/o/verifications%2Falice%2Fcard.pdf?alt=media",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-admin Bob cannot list verification queue or approve Alice
  await assertFails(bobDb.collection("verification_requests").get());
  await assertFails(
    bobDb.collection("verification_requests").doc(ALICE_UID).update({
      status: "VERIFIED",
      reviewedBy: BOB_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Authorized admin lists queue and approves verification across all 3 documents
  await assertSucceeds(adminDb.collection("verification_requests").where("status", "==", "PENDING").get());
  await assertSucceeds(
    adminDb.collection("verification_requests").doc(ALICE_UID).update({
      status: "VERIFIED",
      reviewedBy: ADMIN_UID,
      reviewNotes: "Verified against University Registry.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      verificationStatus: "VERIFIED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("public_profiles").doc(ALICE_UID).update({
      verified: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Innovation Vault (Proof-of-Prior-Art): server timestamp, 64-char SHA-256, approved_viewers/admins read access, immutable proof fields, no delete", async () => {
  const ADMIN_DOC_UID = "admin_algeria_doc_01";
  const EVE_UID = "eve_outsider_99";
  const VALID_SHA256 = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(ADMIN_DOC_UID).set({ role: "ADMIN" });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_DOC_UID).firestore();

  const basePayload = {
    ownerUid: ALICE_UID,
    ownerName: "Amira Benali",
    referenceCode: "INN-DZ-2026-AA11BB",
    title: "Solar Microgrid Telemetry Controller",
    description: "Firmware and telemetry architecture for desert photovoltaic microgrids.",
    category: "CleanTech",
    accessLevel: "PRIVATE",
    sharedInstitutionIds: [],
    sharedInstitutionNames: [],
    attachmentNames: ["schematic.pdf", "pitch.m4a"],
    attachmentUrls: [],
    attachmentHashes: [VALID_SHA256],
    contentHashSha256: VALID_SHA256,
    disclaimerAccepted: true,
    createdAtServer: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };

  // Reject invalid (non-64-char) contentHashSha256
  await assertFails(
    aliceDb.collection("innovation_vault").doc("iv_bad_hash").set({
      ...basePayload,
      contentHashSha256: "short_hash_12345",
    })
  );

  // Reject spoofed client-supplied createdAtServer (must equal request.time)
  await assertFails(
    aliceDb.collection("innovation_vault").doc("iv_spoof_time").set({
      ...basePayload,
      createdAtServer: new Date(Date.now() - 60000),
    })
  );

  // Reject mismatched ownerUid
  await assertFails(
    bobDb.collection("innovation_vault").doc("iv_wrong_owner").set({
      ...basePayload,
    })
  );

  // Valid Proof-of-Prior-Art deposit succeeds
  await assertSucceeds(
    aliceDb.collection("innovation_vault").doc("iv_1").set(basePayload)
  );

  // Owner & Admin doc can read; Bob & Eve denied before approval
  await assertSucceeds(aliceDb.collection("innovation_vault").doc("iv_1").get());
  await assertSucceeds(aliceDb.collection("innovation_vault").where("ownerUid", "==", ALICE_UID).get());
  await assertSucceeds(adminDb.collection("innovation_vault").doc("iv_1").get());
  await assertFails(bobDb.collection("innovation_vault").doc("iv_1").get());
  await assertFails(eveDb.collection("innovation_vault").doc("iv_1").get());

  // Bob cannot self-add to approved_viewers
  await assertFails(
    bobDb.collection("innovation_vault").doc("iv_1").collection("approved_viewers").doc(BOB_UID).set({
      viewerUid: BOB_UID,
    })
  );

  // Alice adds Bob to approved_viewers -> Bob can now read, Eve still denied
  await assertSucceeds(
    aliceDb.collection("innovation_vault").doc("iv_1").collection("approved_viewers").doc(BOB_UID).set({
      viewerUid: BOB_UID,
    })
  );
  await assertSucceeds(bobDb.collection("innovation_vault").doc("iv_1").get());
  await assertFails(eveDb.collection("innovation_vault").doc("iv_1").get());

  // Immutable fields cannot be altered after creation
  await assertFails(
    aliceDb.collection("innovation_vault").doc("iv_1").update({
      ownerUid: BOB_UID,
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    aliceDb.collection("innovation_vault").doc("iv_1").update({
      contentHashSha256: "f".repeat(64),
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    aliceDb.collection("innovation_vault").doc("iv_1").update({
      createdAtServer: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Sharing/accessLevel metadata update without touching proof fields succeeds
  await assertSucceeds(
    aliceDb.collection("innovation_vault").doc("iv_1").update({
      accessLevel: "INSTITUTIONAL",
      sharedInstitutionIds: ["univ_abbas_laghrour"],
      sharedInstitutionNames: ["Abbas Laghrour University, Khenchela"],
      updatedAt: serverTimestamp(),
    })
  );

  // Delete is permanently forbidden (even by owner or admin)
  await assertFails(aliceDb.collection("innovation_vault").doc("iv_1").delete());
  await assertFails(adminDb.collection("innovation_vault").doc("iv_1").delete());
});

test("Live Calls signaling: conversation member-only read/create/status transition, outsiders denied", async () => {
  const EVE_UID = "eve_outsider_call_99";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_call_1").set({
      title: "Khenchela AI Room",
      type: "PRIVATE",
      memberUids: [ALICE_UID, BOB_UID],
      lastSenderId: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  const callPayload = {
    conversationId: "conv_call_1",
    memberUids: [ALICE_UID, BOB_UID],
    initiatorId: ALICE_UID,
    initiatorName: "Amira Benali",
    callType: "VIDEO",
    status: "RINGING",
    provider: "JITSI_MEET",
    roomSlug: "InnovaLink-conv_call_1-room1",
    roomUrl: "https://meet.jit.si/InnovaLink-conv_call_1-room1",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };

  // Outsider Eve cannot create or read call session
  await assertFails(
    eveDb.collection("conversations").doc("conv_call_1").collection("calls").doc("call_bad").set({
      ...callPayload,
      initiatorId: EVE_UID,
    })
  );

  // Alice starts a valid live call
  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_call_1").collection("calls").doc("call_1").set(callPayload)
  );

  // Bob (member) can read and accept (update status -> ACTIVE); Eve cannot read
  await assertSucceeds(bobDb.collection("conversations").doc("conv_call_1").collection("calls").doc("call_1").get());
  await assertFails(eveDb.collection("conversations").doc("conv_call_1").collection("calls").doc("call_1").get());
  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_call_1").collection("calls").doc("call_1").update({
      status: "ACTIVE",
      updatedAt: serverTimestamp(),
    })
  );

  // Cannot tamper with roomUrl during update
  await assertFails(
    bobDb.collection("conversations").doc("conv_call_1").collection("calls").doc("call_1").update({
      roomUrl: "https://evil.example.com/phish",
      updatedAt: serverTimestamp(),
    })
  );
});

test("Subscription upgrade requests: owner PENDING submit, non-admin approval blocked, admin approval updates subscriptionTier", async () => {
  const ADMIN_UID = "admin_sub_01";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { admin: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Amira Benali",
      profileType: "RESEARCHER",
      verificationStatus: "UNVERIFIED",
      preferredLanguage: "EN",
      subscriptionTier: "FREE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot self-approve PRO directly
  await assertFails(
    aliceDb.collection("subscription_requests").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Amira Benali",
      currentTier: "FREE",
      requestedTier: "PRO",
      billingCycle: "MONTHLY",
      status: "APPROVED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice submits a valid PENDING upgrade request
  await assertSucceeds(
    aliceDb.collection("subscription_requests").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Amira Benali",
      currentTier: "FREE",
      requestedTier: "PRO",
      billingCycle: "ANNUAL",
      institutionName: "Abbas Laghrour University",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read or approve Alice's subscription request
  await assertFails(bobDb.collection("subscription_requests").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("subscription_requests").doc(ALICE_UID).update({
      status: "APPROVED",
      reviewedBy: BOB_UID,
      updatedAt: serverTimestamp(),
    })
  );

  // Admin approves request and updates user subscriptionTier
  await assertSucceeds(
    adminDb.collection("subscription_requests").doc(ALICE_UID).update({
      status: "APPROVED",
      reviewedBy: ADMIN_UID,
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      subscriptionTier: "PRO",
      updatedAt: serverTimestamp(),
    })
  );
});

test("Public Profiles allowMessages privacy enforcement blocks unauthorized private chats", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  // Alice creates profile with allowMessages = false
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Amira Benali",
      profileType: "RESEARCHER",
      university: "Abbas Laghrour University, Khenchela",
      specialization: "AI",
      bio: "Researcher",
      skills: ["Kotlin"],
      verified: false,
      discoverable: true,
      allowMessages: false,
      followersCount: 0,
      followerUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot tamper with Alice's allowMessages flag
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      allowMessages: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob is denied creating a PRIVATE 1-to-1 conversation with Alice while allowMessages == false
  await assertFails(
    bobDb.collection("conversations").doc("conv_blocked").set({
      title: "Amira Benali",
      type: "PRIVATE",
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: ["Amira Benali", "Yacine Mansouri"],
      lastMessage: "",
      lastSenderId: BOB_UID,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice enables allowMessages = true -> Bob can now initiate private chat
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      allowMessages: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_allowed").set({
      title: "Amira Benali",
      type: "PRIVATE",
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: ["Amira Benali", "Yacine Mansouri"],
      lastMessage: "",
      lastSenderId: BOB_UID,
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Anti-tampering: arbitrary likesCount/followersCount spoofing and foreign UID injection blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_sec").set({
      authorId: ALICE_UID,
      authorName: "Amira Benali",
      authorRole: "RESEARCHER",
      title: "Secure Counter Test",
      content: "Testing atomic +/-1 likes enforcement.",
      category: "Security",
      visibility: "PUBLIC",
      likesCount: 0,
      likedByUids: [],
      commentsCount: 0,
      trendingScore: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot inflate likesCount to 500
  await assertFails(
    bobDb.collection("posts").doc("post_sec").update({
      likesCount: 500,
      likedByUids: [BOB_UID],
      trendingScore: 500,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot inject someone else's UID into likedByUids
  await assertFails(
    bobDb.collection("posts").doc("post_sec").update({
      likesCount: 1,
      likedByUids: ["fake_uid_99"],
      trendingScore: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob's valid +1 like succeeds
  await assertSucceeds(
    bobDb.collection("posts").doc("post_sec").update({
      likesCount: 1,
      likedByUids: [BOB_UID],
      trendingScore: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("@Username reservation uniqueness, blocking enforcement, Collab applicants & Vault 2.0 versions/NDA audit", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const VALID_SHA256 = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";
  const NEXT_SHA256 = "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08";
  const now = new Date(Date.now() - 3000);

  // 1. Unique @username reservation
  await assertFails(
    aliceDb.collection("usernames").doc("Invalid Handle!").set({
      userId: ALICE_UID,
      username: "Invalid Handle!",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("usernames").doc("amira_dz").set({
      userId: ALICE_UID,
      username: "amira_dz",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  // Bob cannot steal or delete Alice's @username
  await assertFails(bobDb.collection("usernames").doc("amira_dz").delete());

  // 2. Blocking prevents private chat creation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("blocked_users").doc(BOB_UID).set({
      blockedUid: BOB_UID,
      displayName: "Yacine",
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(
    bobDb.collection("conversations").doc("conv_blocked_user").set({
      title: "Amira",
      type: "PRIVATE",
      memberUids: [ALICE_UID, BOB_UID],
      lastSenderId: BOB_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 3. Collaboration applicants lifecycle
  await assertSucceeds(
    aliceDb.collection("collaborations").doc("collab_app_1").set({
      ownerId: ALICE_UID,
      ownerName: "Amira Benali",
      projectTitle: "AI Irrigation Mesh",
      summary: "Low-power LoRaWAN sensor mesh across Khenchela.",
      targetAudience: "ALL",
      status: "OPEN",
      visibility: "PUBLIC",
      applicantUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("collaborations").doc("collab_app_1").collection("applicants").doc(BOB_UID).set({
      collabId: "collab_app_1",
      applicantUid: BOB_UID,
      applicantName: "Yacine",
      message: "Firmware & LoRaWAN engineer ready to join.",
      status: "PENDING",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  // Bob cannot self-approve his application
  await assertFails(
    bobDb.collection("collaborations").doc("collab_app_1").collection("applicants").doc(BOB_UID).update({
      status: "ACCEPTED",
      updatedAt: serverTimestamp(),
    })
  );
  // Owner Alice approves Bob
  await assertSucceeds(
    aliceDb.collection("collaborations").doc("collab_app_1").collection("applicants").doc(BOB_UID).update({
      status: "ACCEPTED",
      updatedAt: serverTimestamp(),
    })
  );

  // 4. Vault 2.0 immutable versions + NDA audit logs
  await assertSucceeds(
    aliceDb.collection("innovation_vault").doc("iv_chain_1").set({
      ownerUid: ALICE_UID,
      ownerName: "Amira Benali",
      referenceCode: "INN-DZ-2026-CC22DD",
      title: "Edge Sensor v1",
      description: "Initial architecture with SHA-256 chain proof.",
      category: "AgriTech",
      accessLevel: "PRIVATE",
      contentHashSha256: VALID_SHA256,
      currentVersion: 1,
      latestVersionHash: VALID_SHA256,
      ndaRequired: true,
      disclaimerAccepted: true,
      createdAtServer: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("innovation_vault").doc("iv_chain_1").collection("versions").doc("v2").set({
      vaultId: "iv_chain_1",
      versionNumber: 2,
      title: "Edge Sensor v2",
      description: "Added LoRaWAN gateway schematic and solar charge controller.",
      prevHashSha256: VALID_SHA256,
      contentHashSha256: NEXT_SHA256,
      createdAtServer: serverTimestamp(),
    })
  );
  // Immutable version cannot be edited or deleted
  await assertFails(
    aliceDb.collection("innovation_vault").doc("iv_chain_1").collection("versions").doc("v2").delete()
  );
  await assertSucceeds(
    aliceDb.collection("innovation_vault").doc("iv_chain_1").collection("approved_viewers").doc(BOB_UID).set({
      viewerUid: BOB_UID,
    })
  );
  await assertSucceeds(
    bobDb.collection("innovation_vault").doc("iv_chain_1").collection("audit_logs").doc("log_nda_bob").set({
      vaultId: "iv_chain_1",
      actorUid: BOB_UID,
      actorName: "Yacine",
      action: "NDA_ACCEPTED",
      ndaAccepted: true,
      createdAtServer: serverTimestamp(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("innovation_vault").doc("iv_chain_1").collection("audit_logs").get()
  );
});

test("Hardening regressions: block SYSTEM notif spoofing, block private follower writes, rich profile follow under 1000-expr limit, parent conv membership, coInventor listing & public vault audit", async () => {
  const EVE_UID = "eve_outsider_hardening";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const VALID_SHA256 = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";
  const now = new Date(Date.now() - 3000);

  // 1. Notifications: client cannot spoof SYSTEM / ADMIN / VERIFICATION; valid LIKE allowed
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n_sys").set({
      userId: ALICE_UID,
      title: "Fake Admin Alert",
      body: "Your account is suspended",
      type: "SYSTEM",
      read: false,
      createdAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n_like").set({
      userId: ALICE_UID,
      title: "Yacine",
      body: "Liked your post",
      type: "LIKE",
      targetRoute: "home",
      targetId: "post_1",
      read: false,
      createdAt: serverTimestamp(),
    })
  );

  // 2. Private profile blocks followers subcollection writes; rich discoverable profile follow succeeds
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Amira Benali",
      username: "amira_dz",
      photoUrl: "https://example.com/p.jpg",
      coverUrl: "https://example.com/c.jpg",
      profileType: "RESEARCHER",
      university: "Abbas Laghrour University, Khenchela",
      specialization: "Artificial Intelligence",
      bio: "Researcher in smart agriculture and embedded AI systems.",
      city: "Khenchela",
      country: "Algeria",
      spokenLanguages: ["AR", "FR", "EN"],
      availabilityStatus: "OPEN_TO_COLLAB",
      skills: ["Kotlin", "Python", "TensorFlow", "IoT"],
      interests: ["AgriTech", "Robotics", "Energy"],
      experience: [{ title: "Researcher", org: "ULAK" }],
      education: [{ degree: "PhD", school: "ULAK" }],
      externalLinks: { github: "https://github.com/example" },
      verified: false,
      discoverable: false,
      allowMessages: true,
      showPublicVault: true,
      showCareerTimeline: true,
      showOnlineStatus: true,
      whoCanMessage: "EVERYONE",
      whoCanMention: "EVERYONE",
      followersCount: 0,
      followingCount: 0,
      followerUids: [],
      searchTokens: ["amira", "benali", "khenchela", "ai"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob CANNOT follow or write followers subcollection when discoverable == false
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).collection("followers").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Yacine",
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      followersCount: 1,
      followerUids: [BOB_UID],
      updatedAt: serverTimestamp(),
    })
  );

  // Alice switches discoverable -> true -> Bob's follow toggle + follower doc succeed smoothly
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      discoverable: true,
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      followersCount: 1,
      followerUids: [BOB_UID],
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bobDb.collection("public_profiles").doc(ALICE_UID).collection("followers").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Yacine",
      createdAt: serverTimestamp(),
    })
  );

  // 3. Conversations: outsider cannot spoof memberUids in messages/calls; group delete restricted
  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_grp_sec").set({
      title: "Team Alpha",
      type: "GROUP",
      memberUids: [ALICE_UID, BOB_UID],
      lastSenderId: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    eveDb.collection("conversations").doc("conv_grp_sec").collection("messages").doc("m_spoof").set({
      conversationId: "conv_grp_sec",
      memberUids: [ALICE_UID, BOB_UID, EVE_UID],
      senderId: EVE_UID,
      senderName: "Eve",
      text: "Spoofed message",
      attachmentType: "TEXT",
      readByUids: [EVE_UID],
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(
    eveDb.collection("conversations").doc("conv_grp_sec").collection("calls").doc("c_spoof").set({
      conversationId: "conv_grp_sec",
      memberUids: [ALICE_UID, BOB_UID, EVE_UID],
      initiatorId: EVE_UID,
      initiatorName: "Eve",
      callType: "AUDIO",
      status: "RINGING",
      provider: "JITSI_MEET",
      roomSlug: "InnovaLink-spoof-room",
      roomUrl: "https://meet.jit.si/InnovaLink-spoof-room",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  // Bob (non-lastSenderId member) cannot delete Alice's GROUP conversation
  await assertFails(bobDb.collection("conversations").doc("conv_grp_sec").delete());

  // 4. Messages readByUids update strictly atomic toggle
  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_grp_sec").collection("messages").doc("m_ok").set({
      conversationId: "conv_grp_sec",
      memberUids: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      senderName: "Amira",
      text: "Hello team",
      attachmentType: "TEXT",
      readByUids: [ALICE_UID],
      createdAt: serverTimestamp(),
    })
  );
  // Cannot erase Alice's read receipt
  await assertFails(
    bobDb.collection("conversations").doc("conv_grp_sec").collection("messages").doc("m_ok").update({
      readByUids: [BOB_UID],
    })
  );
  // Atomic add of Bob succeeds
  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_grp_sec").collection("messages").doc("m_ok").update({
      readByUids: [ALICE_UID, BOB_UID],
    })
  );

  // 5. Innovation Vault: co-inventor can list & read versions; public viewer can log NDA/VIEWED
  await assertSucceeds(
    aliceDb.collection("innovation_vault").doc("iv_pub_1").set({
      ownerUid: ALICE_UID,
      ownerName: "Amira Benali",
      referenceCode: "INN-DZ-2026-PUB111",
      title: "Public Solar Inverter",
      description: "Open-preview reference architecture with verifiable timestamp.",
      category: "CleanTech",
      accessLevel: "PUBLIC",
      coInventorUids: [BOB_UID],
      contentHashSha256: VALID_SHA256,
      disclaimerAccepted: true,
      createdAtServer: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bobDb.collection("innovation_vault").where("coInventorUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    eveDb.collection("innovation_vault").doc("iv_pub_1").collection("audit_logs").doc("eve_view").set({
      vaultId: "iv_pub_1",
      actorUid: EVE_UID,
      actorName: "Eve",
      action: "VIEWED",
      createdAtServer: serverTimestamp(),
    })
  );
  // Outsider cannot forge VIEWER_ADDED on public vault
  await assertFails(
    eveDb.collection("innovation_vault").doc("iv_pub_1").collection("audit_logs").doc("eve_bad").set({
      vaultId: "iv_pub_1",
      actorUid: EVE_UID,
      actorName: "Eve",
      action: "VIEWER_ADDED",
      createdAtServer: serverTimestamp(),
    })
  );
  // Outsider cannot read audit_logs
  await assertFails(eveDb.collection("innovation_vault").doc("iv_pub_1").collection("audit_logs").get());

  // 6. Collaborations: owner cannot self-apply
  await assertSucceeds(
    aliceDb.collection("collaborations").doc("collab_self_1").set({
      ownerId: ALICE_UID,
      ownerName: "Amira",
      projectTitle: "AI Telemetry Lab",
      summary: "Seeking embedded firmware collaborator for field testing.",
      targetAudience: "ALL",
      status: "OPEN",
      visibility: "PUBLIC",
      applicantUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("collaborations").doc("collab_self_1").collection("applicants").doc(ALICE_UID).set({
      collabId: "collab_self_1",
      applicantUid: ALICE_UID,
      applicantName: "Amira",
      status: "PENDING",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
});

test("Phase 2 Content Reports: valid submit, deny unauth/spoof/self-report/fake status, reporter & admin read rules", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext("admin_mod_user", { admin: true }).firestore();

  // Unauthenticated cannot submit a report
  await assertFails(
    unauthDb.collection("content_reports").doc("rep_unauth").set({
      reporterUid: ALICE_UID,
      targetType: "POST",
      targetId: "post_1",
      targetOwnerUid: BOB_UID,
      reason: "SPAM",
      status: "PENDING",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Cannot spoof reporterUid
  await assertFails(
    bobDb.collection("content_reports").doc("rep_spoof").set({
      reporterUid: ALICE_UID,
      targetType: "POST",
      targetId: "post_1",
      targetOwnerUid: ALICE_UID,
      reason: "SPAM",
      status: "PENDING",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Cannot self-report own content
  await assertFails(
    aliceDb.collection("content_reports").doc("rep_self").set({
      reporterUid: ALICE_UID,
      targetType: "POST",
      targetId: "post_1",
      targetOwnerUid: ALICE_UID,
      reason: "SPAM",
      status: "PENDING",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Cannot forge RESOLVED status on creation
  await assertFails(
    aliceDb.collection("content_reports").doc("rep_status").set({
      reporterUid: ALICE_UID,
      targetType: "PROFILE",
      targetId: BOB_UID,
      targetOwnerUid: BOB_UID,
      reason: "HARASSMENT",
      status: "RESOLVED",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Valid report submission succeeds
  await assertSucceeds(
    aliceDb.collection("content_reports").doc("rep_valid_1").set({
      reporterUid: ALICE_UID,
      targetType: "POST",
      targetId: "post_1",
      targetOwnerUid: BOB_UID,
      reason: "MISINFORMATION",
      details: "Contains unverified funding claims.",
      status: "PENDING",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Reporter can read their own report
  await assertSucceeds(aliceDb.collection("content_reports").doc("rep_valid_1").get());
  await assertSucceeds(
    aliceDb.collection("content_reports").where("reporterUid", "==", ALICE_UID).get()
  );

  // Reported user (Bob) cannot read or delete Alice's report
  await assertFails(bobDb.collection("content_reports").doc("rep_valid_1").get());
  await assertFails(bobDb.collection("content_reports").doc("rep_valid_1").delete());

  // Reporter cannot alter status after submitting
  await assertFails(
    aliceDb.collection("content_reports").doc("rep_valid_1").update({
      status: "RESOLVED",
      reviewedBy: ALICE_UID,
      updatedAt: serverTimestamp(),
    })
  );

  // Admin can read and resolve the report
  await assertSucceeds(adminDb.collection("content_reports").doc("rep_valid_1").get());
  await assertSucceeds(
    adminDb.collection("content_reports").doc("rep_valid_1").update({
      status: "REVIEWED",
      reviewedBy: "admin_mod_user",
      updatedAt: serverTimestamp(),
    })
  );
});

test("Phase 1 Notifications: reject self-notifications, blocked senders, and invalid targetId", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Valid cross-user notification succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(BOB_UID).collection("notifications").doc("notif_ok_1").set({
      userId: BOB_UID,
      title: "Amira Benali",
      body: "Started following your profile",
      type: "FOLLOW",
      targetRoute: "profile",
      targetId: ALICE_UID,
      read: false,
      createdAt: serverTimestamp(),
    })
  );

  // Self-notification denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_self_1").set({
      userId: ALICE_UID,
      title: "Self",
      body: "Spam",
      type: "LIKE",
      targetRoute: "home",
      targetId: "post_1",
      read: false,
      createdAt: serverTimestamp(),
    })
  );

  // Invalid targetId denied
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("notifications").doc("notif_bad_id").set({
      userId: BOB_UID,
      title: "Amira",
      body: "Update",
      type: "COMMENT",
      targetRoute: "home",
      targetId: "../escape/path",
      read: false,
      createdAt: serverTimestamp(),
    })
  );

  // Blocked user cannot send notifications
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("blocked_users").doc(ALICE_UID).set({
      blockedUid: ALICE_UID,
      displayName: "Amira",
      photoUrl: "",
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("notifications").doc("notif_blocked_1").set({
      userId: BOB_UID,
      title: "Amira",
      body: "Hello",
      type: "MESSAGE",
      targetRoute: "messages",
      targetId: "conv_1",
      read: false,
      createdAt: serverTimestamp(),
    })
  );
});

test("Phase 1 Innovation Vault: atomic parent+v1 batch, co-inventor and PUBLIC/PRIVATE/INSTITUTIONAL reads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieUid = "charlie_oran_03";
  const charlieDb = testEnv.authenticatedContext(charlieUid).firestore();
  const validHash = "a".repeat(64);
  const validHash2 = "b".repeat(64);

  // Owner enables showPublicVault for PUBLIC visibility check
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Amira Benali",
      profileType: "RESEARCHER",
      university: "Abbas Laghrour University",
      specialization: "AI",
      bio: "Researcher",
      skills: ["Kotlin"],
      verified: false,
      discoverable: true,
      showPublicVault: true,
      followersCount: 0,
      followerUids: [],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Atomic batch creating PUBLIC vault + immutable v1
  const pubVaultRef = aliceDb.collection("innovation_vault").doc("vault_pub_1");
  const pubBatch = aliceDb.batch();
  pubBatch.set(pubVaultRef, {
    ownerUid: ALICE_UID,
    ownerName: "Amira Benali",
    referenceCode: "INN-DZ-2026-PUB001",
    title: "Solar Irrigation Node",
    description: "Low-power solar soil telemetry sensor designed for arid groves.",
    category: "AgriTech",
    accessLevel: "PUBLIC",
    sharedInstitutionIds: [],
    sharedInstitutionNames: [],
    coInventorUids: [BOB_UID],
    coInventorNames: ["Bob Algiers"],
    attachmentNames: [],
    attachmentUrls: [],
    attachmentHashes: [],
    contentHashSha256: validHash,
    currentVersion: 1,
    latestVersionHash: validHash,
    ndaRequired: false,
    disclaimerAccepted: true,
    createdAtServer: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  pubBatch.set(pubVaultRef.collection("versions").doc("v1"), {
    vaultId: "vault_pub_1",
    versionNumber: 1,
    title: "Solar Irrigation Node",
    description: "Low-power solar soil telemetry sensor designed for arid groves.",
    notes: "Initial registration",
    attachmentNames: [],
    attachmentUrls: [],
    attachmentHashes: [],
    prevHashSha256: "0".repeat(64),
    contentHashSha256: validHash,
    createdAtServer: serverTimestamp(),
  });
  await assertSucceeds(pubBatch.commit());

  // Charlie can read PUBLIC vault when owner's showPublicVault == true
  await assertSucceeds(charlieDb.collection("innovation_vault").doc("vault_pub_1").get());
  await assertSucceeds(charlieDb.collection("innovation_vault").doc("vault_pub_1").collection("versions").doc("v1").get());

  // Atomic batch creating PRIVATE vault with Bob as co-inventor
  const privVaultRef = aliceDb.collection("innovation_vault").doc("vault_priv_1");
  const privBatch = aliceDb.batch();
  privBatch.set(privVaultRef, {
    ownerUid: ALICE_UID,
    ownerName: "Amira Benali",
    referenceCode: "INN-DZ-2026-PRV001",
    title: "Private Prototype",
    description: "Confidential hardware schematics for next-gen water purification.",
    category: "WaterTech",
    accessLevel: "PRIVATE",
    sharedInstitutionIds: [],
    sharedInstitutionNames: [],
    coInventorUids: [BOB_UID],
    coInventorNames: ["Bob Algiers"],
    attachmentNames: [],
    attachmentUrls: [],
    attachmentHashes: [],
    contentHashSha256: validHash2,
    currentVersion: 1,
    latestVersionHash: validHash2,
    ndaRequired: true,
    disclaimerAccepted: true,
    createdAtServer: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  privBatch.set(privVaultRef.collection("versions").doc("v1"), {
    vaultId: "vault_priv_1",
    versionNumber: 1,
    title: "Private Prototype",
    description: "Confidential hardware schematics for next-gen water purification.",
    notes: "Initial registration",
    attachmentNames: [],
    attachmentUrls: [],
    attachmentHashes: [],
    prevHashSha256: "0".repeat(64),
    contentHashSha256: validHash2,
    createdAtServer: serverTimestamp(),
  });
  await assertSucceeds(privBatch.commit());

  // Co-inventor Bob can read PRIVATE vault; Charlie cannot
  await assertSucceeds(bobDb.collection("innovation_vault").doc("vault_priv_1").get());
  await assertFails(charlieDb.collection("innovation_vault").doc("vault_priv_1").get());

  // Owner grants Charlie approved_viewer access -> now Charlie can read
  await assertSucceeds(
    aliceDb.collection("innovation_vault").doc("vault_priv_1").collection("approved_viewers").doc(charlieUid).set({
      viewerUid: charlieUid,
      viewerName: "Charlie",
      viewerRole: "REVIEWER",
      grantedBy: ALICE_UID,
      grantedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(charlieDb.collection("innovation_vault").doc("vault_priv_1").get());

  // Deleting vault records is forbidden (prior-art policy)
  await assertFails(aliceDb.collection("innovation_vault").doc("vault_priv_1").delete());

  // Immutable prior version v1 CANNOT be updated or deleted even by owner
  await assertFails(
    aliceDb.collection("innovation_vault").doc("vault_priv_1").collection("versions").doc("v1").update({
      title: "Tampered Title",
    })
  );
  await assertFails(
    aliceDb.collection("innovation_vault").doc("vault_priv_1").collection("versions").doc("v1").delete()
  );

  // Creating chained version v2 succeeds
  await assertSucceeds(
    aliceDb.collection("innovation_vault").doc("vault_priv_1").collection("versions").doc("v2").set({
      vaultId: "vault_priv_1",
      versionNumber: 2,
      title: "Private Prototype v2",
      description: "Updated confidential schematics with improved filtration membrane.",
      notes: "Revision 2",
      attachmentNames: [],
      attachmentUrls: [],
      attachmentHashes: [],
      prevHashSha256: validHash2,
      contentHashSha256: "c".repeat(64),
      createdAtServer: serverTimestamp(),
    })
  );

  // INSTITUTIONAL vault denies random unauthorized reader
  const instVaultRef = aliceDb.collection("innovation_vault").doc("vault_inst_1");
  const instBatch = aliceDb.batch();
  instBatch.set(instVaultRef, {
    ownerUid: ALICE_UID,
    ownerName: "Amira Benali",
    referenceCode: "INN-DZ-2026-INS001",
    title: "University Lab Sensor",
    description: "Institutional smart lab telemetry hardware shared with Abbas Laghrour University.",
    category: "IoT",
    accessLevel: "INSTITUTIONAL",
    sharedInstitutionIds: ["inst_khenchela_01"],
    sharedInstitutionNames: ["Abbas Laghrour University"],
    coInventorUids: [],
    coInventorNames: [],
    attachmentNames: [],
    attachmentUrls: [],
    attachmentHashes: [],
    contentHashSha256: "d".repeat(64),
    currentVersion: 1,
    latestVersionHash: "d".repeat(64),
    ndaRequired: true,
    disclaimerAccepted: true,
    createdAtServer: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  instBatch.set(instVaultRef.collection("versions").doc("v1"), {
    vaultId: "vault_inst_1",
    versionNumber: 1,
    title: "University Lab Sensor",
    description: "Institutional smart lab telemetry hardware shared with Abbas Laghrour University.",
    notes: "Initial registration",
    attachmentNames: [],
    attachmentUrls: [],
    attachmentHashes: [],
    prevHashSha256: "0".repeat(64),
    contentHashSha256: "d".repeat(64),
    createdAtServer: serverTimestamp(),
  });
  await assertSucceeds(instBatch.commit());
  await assertSucceeds(aliceDb.collection("innovation_vault").doc("vault_inst_1").get());
  await assertFails(charlieDb.collection("innovation_vault").doc("vault_inst_1").get());
});

test("Phase 3: Institution partnershipStatus anti-escalation & Abbas Laghrour Incubator readiness", async () => {
  const ADMIN_UID = "admin_algeria_phase3";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { admin: true }).firestore();
  const now = new Date(Date.now() - 4000);

  // Non-admin CANNOT create an institution claiming OFFICIAL_PARTNER
  await assertFails(
    aliceDb.collection("institutions").doc("univ_fake_partner").set({
      ownerId: ALICE_UID,
      name: "Unverified Incubator",
      type: "INCUBATOR",
      city: "Khenchela",
      country: "Algeria",
      partnershipStatus: "OFFICIAL_PARTNER",
      verified: false,
      publicListing: true,
      followerUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-admin CAN create an institution with honest IN_DISCUSSION readiness metadata
  await assertSucceeds(
    aliceDb.collection("institutions").doc("univ_abbas_laghrour").set({
      ownerId: ALICE_UID,
      name: "Abbas Laghrour University, Khenchela",
      nameAr: "جامعة عباس لغرور خنشلة",
      nameFr: "Université Abbes Laghrour, Khenchela",
      type: "UNIVERSITY",
      city: "Khenchela",
      country: "Algeria",
      description: "Public university incubator readiness listing.",
      partnershipStatus: "IN_DISCUSSION",
      incubatorName: "حاضنة أعمال جامعة عباس لغرور خنشلة",
      incubatorProgram: "Startup & Patent Incubation Track",
      supportedDomains: ["AI", "AgriTech", "FinTech"],
      mentorshipAvailable: true,
      contactEmail: "incubateur@univ-khenchela.dz",
      verified: false,
      publicListing: true,
      followerUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner CANNOT self-promote to OFFICIAL_PARTNER
  await assertFails(
    aliceDb.collection("institutions").doc("univ_abbas_laghrour").update({
      partnershipStatus: "OFFICIAL_PARTNER",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin CAN promote to OFFICIAL_PARTNER
  await assertSucceeds(
    adminDb.collection("institutions").doc("univ_abbas_laghrour").update({
      partnershipStatus: "OFFICIAL_PARTNER",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Phase 3: Mentorship Requests zero-trust isolation, review transitions & cancel-while-pending", async () => {
  const OWNER_UID = "inst_owner_khenchela";
  const REQUESTER_UID = ALICE_UID;
  const OTHER_UID = BOB_UID;
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const requesterDb = testEnv.authenticatedContext(REQUESTER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Owner creates institution
  await assertSucceeds(
    ownerDb.collection("institutions").doc("univ_abbas_laghrour").set({
      ownerId: OWNER_UID,
      name: "Abbas Laghrour University, Khenchela",
      type: "UNIVERSITY",
      city: "Khenchela",
      country: "Algeria",
      partnershipStatus: "IN_DISCUSSION",
      mentorshipAvailable: true,
      verified: false,
      publicListing: true,
      followerUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  const instRef = requesterDb.collection("institutions").doc("univ_abbas_laghrour");

  // Requester submits valid PENDING mentorship request
  await assertSucceeds(
    instRef.collection("mentorship_requests").doc("mreq_1").set({
      institutionId: "univ_abbas_laghrour",
      institutionName: "Abbas Laghrour University, Khenchela",
      requesterUid: REQUESTER_UID,
      requesterName: "Amira Benali",
      requesterUniversity: "Abbas Laghrour University",
      requesterSpecialization: "AI & IoT",
      projectTitle: "Smart Olive Grove Monitor",
      domain: "AgriTech",
      summary: "Low-power sensor network for irrigation optimization in Khenchela.",
      status: "PENDING",
      reviewerNotes: "",
      reviewedBy: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Requester CANNOT submit directly as ACCEPTED
  await assertFails(
    instRef.collection("mentorship_requests").doc("mreq_cheat").set({
      institutionId: "univ_abbas_laghrour",
      requesterUid: REQUESTER_UID,
      requesterName: "Amira Benali",
      projectTitle: "Cheat Request",
      domain: "AI",
      summary: "Trying to skip pending review workflow.",
      status: "ACCEPTED",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Requester can read/list own requests
  await assertSucceeds(
    instRef.collection("mentorship_requests").where("requesterUid", "==", REQUESTER_UID).get()
  );

  // Third party Bob DENIED reading or listing Alice's mentorship request
  await assertFails(
    otherDb.collection("institutions").doc("univ_abbas_laghrour").collection("mentorship_requests").doc("mreq_1").get()
  );
  await assertFails(
    otherDb.collection("institutions").doc("univ_abbas_laghrour").collection("mentorship_requests").get()
  );

  // Requester CANNOT self-accept
  await assertFails(
    instRef.collection("mentorship_requests").doc("mreq_1").update({
      status: "ACCEPTED",
      reviewedBy: REQUESTER_UID,
      updatedAt: serverTimestamp(),
    })
  );

  // Owner CAN list all requests and transition PENDING -> UNDER_REVIEW -> ACCEPTED
  await assertSucceeds(
    ownerDb.collection("institutions").doc("univ_abbas_laghrour").collection("mentorship_requests").get()
  );
  await assertSucceeds(
    ownerDb.collection("institutions").doc("univ_abbas_laghrour").collection("mentorship_requests").doc("mreq_1").update({
      status: "UNDER_REVIEW",
      reviewerNotes: "Scheduled for incubator committee review.",
      reviewedBy: OWNER_UID,
      updatedAt: serverTimestamp(),
    })
  );

  // Requester CANNOT delete once status is no longer PENDING
  await assertFails(instRef.collection("mentorship_requests").doc("mreq_1").delete());

  // Owner approves request
  await assertSucceeds(
    ownerDb.collection("institutions").doc("univ_abbas_laghrour").collection("mentorship_requests").doc("mreq_1").update({
      status: "ACCEPTED",
      reviewerNotes: "Welcome to the pre-incubation cohort.",
      reviewedBy: OWNER_UID,
      updatedAt: serverTimestamp(),
    })
  );

  // Requester CAN create a second PENDING request and cancel/delete it while still PENDING
  await assertSucceeds(
    instRef.collection("mentorship_requests").doc("mreq_cancel").set({
      institutionId: "univ_abbas_laghrour",
      requesterUid: REQUESTER_UID,
      requesterName: "Amira Benali",
      projectTitle: "Water Telemetry Draft",
      domain: "CleanTech",
      summary: "Draft mentorship request that requester will withdraw.",
      status: "PENDING",
      reviewerNotes: "",
      reviewedBy: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(instRef.collection("mentorship_requests").doc("mreq_cancel").delete());
});
