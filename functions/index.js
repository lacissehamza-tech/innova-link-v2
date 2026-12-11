const { initializeApp } = require("firebase-admin/app");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");
const {
  onDocumentCreated,
  onDocumentUpdated,
} = require("firebase-functions/v2/firestore");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const logger = require("firebase-functions/logger");

initializeApp();

const DATABASE_ID = "ai-studio-android-innovali-ac0436ad-f82d-4934-950c-56a380d1575d";
const CHANNEL_ID = "innova_link_updates";
const db = getFirestore(DATABASE_ID);

// ============================================================================
// SHARED HELPERS: FCM MULTICAST & ADMIN VERIFICATION
// ============================================================================

async function requireAuthorizedAdmin(request) {
  const callerUid = request.auth?.uid;
  if (!callerUid) {
    throw new HttpsError("unauthenticated", "Authentication required.");
  }

  const hasAdminClaim = request.auth.token?.admin === true;
  if (hasAdminClaim) return callerUid;

  const adminSnap = await db.collection("admins").doc(callerUid).get();
  if (!adminSnap.exists) {
    throw new HttpsError("permission-denied", "Authorized admin privileges required.");
  }
  return callerUid;
}

async function sendPushToUserIds(recipientUids, payload) {
  const uniqueUids = Array.from(new Set((recipientUids || []).filter(Boolean)));
  if (uniqueUids.length === 0) return;

  const tokenRefs = [];
  for (const uid of uniqueUids) {
    const snap = await db.collection("users").doc(uid).collection("fcm_tokens").get();
    snap.forEach((doc) => {
      const token = doc.get("token");
      if (typeof token === "string" && token.length >= 10) {
        tokenRefs.push({ token, ref: doc.ref });
      }
    });
  }

  if (tokenRefs.length === 0) return;

  const uniqueTokens = Array.from(new Set(tokenRefs.map((item) => item.token)));
  const response = await getMessaging().sendEachForMulticast({
    tokens: uniqueTokens,
    notification: {
      title: String(payload.title || "INNOVA LINK").slice(0, 80),
      body: String(payload.body || "").slice(0, 160),
    },
    data: Object.fromEntries(
      Object.entries(payload.data || {}).map(([k, v]) => [k, String(v ?? "")])
    ),
    android: {
      priority: "high",
      notification: {
        channelId: CHANNEL_ID,
      },
    },
  });

  // Prune stale or unregistered device tokens cleanly
  const invalidTokens = new Set();
  response.responses.forEach((res, idx) => {
    if (!res.success && res.error) {
      const code = res.error.code || "";
      if (
        code === "messaging/registration-token-not-registered" ||
        code === "messaging/invalid-registration-token"
      ) {
        invalidTokens.add(uniqueTokens[idx]);
      }
    }
  });

  if (invalidTokens.size > 0) {
    const batch = db.batch();
    tokenRefs.forEach(({ token, ref }) => {
      if (invalidTokens.has(token)) batch.delete(ref);
    });
    await batch.commit();
  }
}

// ============================================================================
// SECTION 1: MESSAGING & LIVE CALL NOTIFICATIONS
// ============================================================================

exports.onNewChatMessageNotify = onDocumentCreated(
  {
    document: "conversations/{conversationId}/messages/{messageId}",
    database: DATABASE_ID,
  },
  async (event) => {
    const message = event.data?.data();
    if (!message) return;

    const conversationId = event.params.conversationId;
    const senderId = message.senderId || "";
    const senderName = message.senderName || "INNOVA LINK";
    const memberUids = Array.isArray(message.memberUids) ? message.memberUids : [];
    const recipientUids = memberUids.filter((uid) => uid && uid !== senderId);
    if (recipientUids.length === 0) return;

    let conversationTitle = senderName;
    try {
      const convSnap = await db.collection("conversations").doc(conversationId).get();
      if (convSnap.exists && convSnap.get("title")) {
        conversationTitle = convSnap.get("title");
      }
    } catch (err) {
      logger.warn("Could not load conversation title for notification", err);
    }

    const preview =
      typeof message.text === "string" && message.text.trim().length > 0
        ? message.text.trim().slice(0, 140)
        : "New message";

    await sendPushToUserIds(recipientUids, {
      title: `${senderName} • ${conversationTitle}`.slice(0, 80),
      body: preview,
      data: {
        type: "MESSAGE",
        targetRoute: "messages",
        conversationId,
      },
    });
  }
);

exports.onCallSessionNotify = onDocumentCreated(
  {
    document: "conversations/{conversationId}/calls/{callId}",
    database: DATABASE_ID,
  },
  async (event) => {
    const call = event.data?.data();
    if (!call || call.status !== "RINGING") return;

    const conversationId = event.params.conversationId;
    const callId = event.params.callId;
    const initiatorId = call.initiatorId || "";
    const initiatorName = call.initiatorName || "Innovator";
    const memberUids = Array.isArray(call.memberUids) ? call.memberUids : [];
    const recipientUids = memberUids.filter((uid) => uid && uid !== initiatorId);
    if (recipientUids.length === 0) return;

    const isVideo = call.callType === "VIDEO";
    await sendPushToUserIds(recipientUids, {
      title: `${initiatorName} • ${isVideo ? "Incoming Video Call" : "Incoming Audio Call"}`,
      body: isVideo
        ? "Tap to join live WebRTC video room in INNOVA LINK."
        : "Tap to join live WebRTC audio call in INNOVA LINK.",
      data: {
        type: "CALL",
        targetRoute: "messages",
        conversationId,
        callId,
      },
    });
  }
);

// ============================================================================
// SECTION 2: COMMUNITY COMMENTS & COLLABORATION NOTIFICATIONS
// ============================================================================

exports.onPostCommentNotify = onDocumentCreated(
  {
    document: "posts/{postId}/comments/{commentId}",
    database: DATABASE_ID,
  },
  async (event) => {
    const comment = event.data?.data();
    if (!comment) return;

    const postId = event.params.postId;
    const postSnap = await db.collection("posts").doc(postId).get();
    if (!postSnap.exists) return;

    const authorId = postSnap.get("authorId");
    if (!authorId || authorId === comment.authorId) return;

    const postTitle = postSnap.get("title") || "Project Update";
    await sendPushToUserIds([authorId], {
      title: `${comment.authorName || "Innovator"} commented on ${postTitle}`.slice(0, 80),
      body: String(comment.text || "").slice(0, 140),
      data: {
        type: "COMMENT",
        targetRoute: "home",
        postId,
      },
    });
  }
);

exports.onCollaborationAppliedNotify = onDocumentUpdated(
  {
    document: "collaborations/{collabId}",
    database: DATABASE_ID,
  },
  async (event) => {
    const before = event.data?.before?.data();
    const after = event.data?.after?.data();
    if (!before || !after) return;

    const prevApplicants = new Set(Array.isArray(before.applicantUids) ? before.applicantUids : []);
    const nextApplicants = Array.isArray(after.applicantUids) ? after.applicantUids : [];
    const newApplicant = nextApplicants.find((uid) => uid && !prevApplicants.has(uid));

    if (!newApplicant || !after.ownerId || newApplicant === after.ownerId) return;

    await sendPushToUserIds([after.ownerId], {
      title: "INNOVA LINK • New Collaboration Request",
      body: `An innovator applied to collaborate on "${after.projectTitle || "your project"}".`,
      data: {
        type: "COLLABORATION",
        targetRoute: "explore",
        collabId: event.params.collabId,
      },
    });
  }
);

// ============================================================================
// SECTION 3: INNOVATION VAULT REVIEWER ACCESS NOTIFICATIONS
// ============================================================================

exports.onVaultReviewerApprovedNotify = onDocumentCreated(
  {
    document: "innovation_vault/{vaultId}/approved_viewers/{viewerUid}",
    database: DATABASE_ID,
  },
  async (event) => {
    const viewerData = event.data?.data();
    const vaultId = event.params.vaultId;
    const viewerUid = event.params.viewerUid;
    if (!viewerData || !viewerUid) return;

    const vaultSnap = await db.collection("innovation_vault").doc(vaultId).get();
    if (!vaultSnap.exists) return;

    const ownerUid = vaultSnap.get("ownerUid");
    if (ownerUid === viewerUid) return;

    const refCode = vaultSnap.get("referenceCode") || "";
    const title = vaultSnap.get("title") || "Confidential Vault Project";

    await sendPushToUserIds([viewerUid], {
      title: "INNOVA LINK • Vault Review Access Granted",
      body: `${refCode ? `${refCode} — ` : ""}${title}`,
      data: {
        type: "VAULT_ACCESS",
        targetRoute: "publish",
        vaultId,
      },
    });
  }
);

// ============================================================================
// SECTION 4: ADMIN VERIFICATION & SUBSCRIPTION TIER WORKFLOWS
// ============================================================================

exports.reviewVerificationRequest = onCall(async (request) => {
  const callerUid = await requireAuthorizedAdmin(request);

  const targetUserId = String(request.data?.targetUserId || "").trim();
  const approved = Boolean(request.data?.approved);
  const reviewNotes = String(request.data?.reviewNotes || "").trim().slice(0, 400);

  if (!targetUserId || targetUserId.length > 128) {
    throw new HttpsError("invalid-argument", "Valid targetUserId is required.");
  }

  const nextStatus = approved ? "VERIFIED" : "REJECTED";
  const now = FieldValue.serverTimestamp();

  const batch = db.batch();
  const reqRef = db.collection("verification_requests").doc(targetUserId);
  const reqUpdate = {
    status: nextStatus,
    reviewedBy: callerUid,
    updatedAt: now,
  };
  if (reviewNotes.length > 0) {
    reqUpdate.reviewNotes = reviewNotes;
  }

  batch.set(reqRef, reqUpdate, { merge: true });
  batch.set(
    db.collection("users").doc(targetUserId),
    {
      verificationStatus: nextStatus,
      updatedAt: now,
    },
    { merge: true }
  );
  batch.set(
    db.collection("public_profiles").doc(targetUserId),
    {
      verified: approved,
      updatedAt: now,
    },
    { merge: true }
  );
  await batch.commit();

  await sendPushToUserIds([targetUserId], {
    title: approved ? "INNOVA LINK • Verified Badge Approved" : "INNOVA LINK • Verification Update",
    body: approved
      ? "Your academic/innovator verification request has been approved."
      : reviewNotes || "Your verification submission requires updated documentation.",
    data: {
      type: "VERIFICATION",
      targetRoute: "profile",
      status: nextStatus,
    },
  });

  return { ok: true, targetUserId, status: nextStatus };
});

exports.reviewSubscriptionRequest = onCall(async (request) => {
  const callerUid = await requireAuthorizedAdmin(request);

  const targetUserId = String(request.data?.targetUserId || "").trim();
  const approved = Boolean(request.data?.approved);
  const requestedTier = String(request.data?.requestedTier || "PRO").trim().toUpperCase();
  const notes = String(request.data?.notes || "").trim().slice(0, 400);

  if (!targetUserId || targetUserId.length > 128) {
    throw new HttpsError("invalid-argument", "Valid targetUserId is required.");
  }
  if (!["PRO", "INSTITUTIONAL"].includes(requestedTier)) {
    throw new HttpsError("invalid-argument", "requestedTier must be PRO or INSTITUTIONAL.");
  }

  const nextStatus = approved ? "APPROVED" : "REJECTED";
  const now = FieldValue.serverTimestamp();

  const batch = db.batch();
  const reqUpdate = {
    status: nextStatus,
    reviewedBy: callerUid,
    updatedAt: now,
  };
  if (notes.length > 0) reqUpdate.notes = notes;

  batch.set(db.collection("subscription_requests").doc(targetUserId), reqUpdate, { merge: true });
  if (approved) {
    batch.set(
      db.collection("users").doc(targetUserId),
      {
        subscriptionTier: requestedTier,
        updatedAt: now,
      },
      { merge: true }
    );
  }
  await batch.commit();

  await sendPushToUserIds([targetUserId], {
    title: approved
      ? `INNOVA LINK • ${requestedTier} Plan Activated`
      : "INNOVA LINK • Subscription Request Update",
    body: approved
      ? `Your account has been upgraded to the ${requestedTier} plan.`
      : notes || "Your subscription upgrade request was not approved.",
    data: {
      type: "SUBSCRIPTION",
      targetRoute: "profile",
      status: nextStatus,
      subscriptionTier: approved ? requestedTier : "",
    },
  });

  return { ok: true, targetUserId, status: nextStatus, tier: approved ? requestedTier : null };
});
