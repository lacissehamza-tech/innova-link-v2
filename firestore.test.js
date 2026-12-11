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

test("Innovation Vault: strict owner isolation, immutability, and query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("vault_projects").doc("vault_1").set({
      ownerId: ALICE_UID,
      ownerName: "Amira Benali",
      referenceCode: "INN-DZ-2026-9A41BC",
      title: "Smart Aures Irrigation Sensor",
      description: "Solar-powered soil moisture telemetry system tailored for Khenchela cedar and olive groves.",
      category: "AgriTech",
      accessLevel: "PRIVATE",
      sharedInstitutionIds: ["univ_khenchela"],
      sharedInstitutionNames: ["Abbas Laghrour University"],
      attachmentNames: ["architecture_v1.pdf"],
      sha256Digest: "8f434346648f6b96df89dda901c5176b10a6d83961dd3c1ac88b59b2dc327aa4",
      disclaimerAccepted: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered owner query succeeds; unfiltered query fails
  await assertSucceeds(aliceDb.collection("vault_projects").where("ownerId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("vault_projects").get());

  // Bob cannot read Alice's PRIVATE vault project
  await assertFails(bobDb.collection("vault_projects").doc("vault_1").get());

  // Alice cannot alter immutable referenceCode or sha256Digest
  await assertFails(
    aliceDb.collection("vault_projects").doc("vault_1").update({
      referenceCode: "FAKE-CODE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice can share with selected institution
  await assertSucceeds(
    aliceDb.collection("vault_projects").doc("vault_1").update({
      accessLevel: "INSTITUTIONAL",
      sharedInstitutionIds: ["univ_abbas_laghrour", "inc_khenchela_tech"],
      sharedInstitutionNames: ["Abbas Laghrour University, Khenchela", "Aures Digital Innovation Incubator"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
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
