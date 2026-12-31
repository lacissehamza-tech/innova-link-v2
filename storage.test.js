const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_khenchela_01";
const BOB_UID = "bob_algiers_02";
const CHARLIE_UID = "charlie_oran_03";
const ADMIN_UID = "admin_mod_01";

const [storageHost, storagePortStr] = (process.env.FIREBASE_STORAGE_EMULATOR_HOST || "127.0.0.1:9199").split(":");
const storagePort = parseInt(storagePortStr, 10);

const SAMPLE_PNG = new Uint8Array([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]);
const SAMPLE_PDF = new Uint8Array([0x25, 0x50, 0x44, 0x46, 0x2d, 0x31, 0x2e, 0x34]);

before(async () => {
  const rules = fs.readFileSync("./storage.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    storage: {
      rules,
      host: storageHost,
      port: storagePort,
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
    await testEnv.clearStorage();
  }
});

test("Storage: unauthenticated user denied all reads and writes", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const s = ctx.storage();
    await s.ref(`users/${ALICE_UID}/avatar/pic.png`).put(SAMPLE_PNG, { contentType: "image/png" });
    await s.ref(`verifications/${ALICE_UID}/id.pdf`).put(SAMPLE_PDF, { contentType: "application/pdf" });
    await s.ref(`vault_projects/${ALICE_UID}/doc.pdf`).put(SAMPLE_PDF, {
      contentType: "application/pdf",
      customMetadata: { publicReadable: "true", viewerUids: `|${ALICE_UID}|` },
    });
    await s.ref(`posts/${ALICE_UID}/photo.png`).put(SAMPLE_PNG, { contentType: "image/png" });
    await s.ref(`chats/conv_1/${ALICE_UID}/note.pdf`).put(SAMPLE_PDF, {
      contentType: "application/pdf",
      customMetadata: { memberUids: `|${ALICE_UID}|${BOB_UID}|` },
    });
  });

  const unauth = testEnv.unauthenticatedContext().storage();
  await assertFails(unauth.ref(`users/${ALICE_UID}/avatar/pic.png`).getDownloadURL());
  await assertFails(unauth.ref(`verifications/${ALICE_UID}/id.pdf`).getDownloadURL());
  await assertFails(unauth.ref(`vault_projects/${ALICE_UID}/doc.pdf`).getDownloadURL());
  await assertFails(unauth.ref(`posts/${ALICE_UID}/photo.png`).getDownloadURL());
  await assertFails(unauth.ref(`chats/conv_1/${ALICE_UID}/note.pdf`).getDownloadURL());
  await assertFails(unauth.ref(`users/${ALICE_UID}/avatar/hack.png`).put(SAMPLE_PNG, { contentType: "image/png" }));
});

test("Storage: owner avatar, cover, and posts MIME/owner enforcement", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).storage();
  const bob = testEnv.authenticatedContext(BOB_UID).storage();

  // Owner uploads valid avatar & cover & post PDF
  await assertSucceeds(
    alice.ref(`users/${ALICE_UID}/avatar/me.png`).put(SAMPLE_PNG, { contentType: "image/png" })
  );
  await assertSucceeds(
    alice.ref(`users/${ALICE_UID}/cover/banner.png`).put(SAMPLE_PNG, { contentType: "image/png" })
  );
  await assertSucceeds(
    alice.ref(`posts/${ALICE_UID}/paper.pdf`).put(SAMPLE_PDF, { contentType: "application/pdf" })
  );

  // Reject disallowed MIME types (e.g., executable/plain text)
  await assertFails(
    alice.ref(`users/${ALICE_UID}/avatar/bad.txt`).put(new Uint8Array([65, 66]), { contentType: "text/plain" })
  );
  await assertFails(
    alice.ref(`posts/${ALICE_UID}/bad.html`).put(new Uint8Array([60, 62]), { contentType: "text/html" })
  );

  // Cross-user write & delete denied; signed-in read allowed for public avatar/posts
  await assertSucceeds(bob.ref(`users/${ALICE_UID}/avatar/me.png`).getDownloadURL());
  await assertSucceeds(bob.ref(`posts/${ALICE_UID}/paper.pdf`).getDownloadURL());
  await assertFails(bob.ref(`users/${ALICE_UID}/avatar/me.png`).delete());
  await assertFails(bob.ref(`posts/${ALICE_UID}/paper.pdf`).delete());
  await assertFails(bob.ref(`users/${ALICE_UID}/avatar/spoof.png`).put(SAMPLE_PNG, { contentType: "image/png" }));

  // Owner can delete own avatar
  await assertSucceeds(alice.ref(`users/${ALICE_UID}/avatar/me.png`).delete());
});

test("Storage: verification documents strictly owner + admin only", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).storage();
  const bob = testEnv.authenticatedContext(BOB_UID).storage();
  const admin = testEnv.authenticatedContext(ADMIN_UID, { admin: true }).storage();

  await assertSucceeds(
    alice.ref(`verifications/${ALICE_UID}/student_card.pdf`).put(SAMPLE_PDF, { contentType: "application/pdf" })
  );

  // Owner & admin can read
  await assertSucceeds(alice.ref(`verifications/${ALICE_UID}/student_card.pdf`).getDownloadURL());
  await assertSucceeds(admin.ref(`verifications/${ALICE_UID}/student_card.pdf`).getDownloadURL());

  // Other user cannot read, overwrite, or delete
  await assertFails(bob.ref(`verifications/${ALICE_UID}/student_card.pdf`).getDownloadURL());
  await assertFails(bob.ref(`verifications/${ALICE_UID}/student_card.pdf`).delete());
  await assertFails(bob.ref(`verifications/${ALICE_UID}/spoof.pdf`).put(SAMPLE_PDF, { contentType: "application/pdf" }));

  // Admin can delete verification doc after review
  await assertSucceeds(admin.ref(`verifications/${ALICE_UID}/student_card.pdf`).delete());
});

test("Storage: innovation vault private/viewer/admin/public access & metadata validation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).storage();
  const bob = testEnv.authenticatedContext(BOB_UID).storage();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).storage();
  const admin = testEnv.authenticatedContext(ADMIN_UID, { admin: true }).storage();

  // Reject malformed viewerUids metadata on upload
  await assertFails(
    alice.ref(`vault_projects/${ALICE_UID}/bad_meta.pdf`).put(SAMPLE_PDF, {
      contentType: "application/pdf",
      customMetadata: { viewerUids: "bob_no_pipes", publicReadable: "false" },
    })
  );

  // Reject invalid publicReadable flag
  await assertFails(
    alice.ref(`vault_projects/${ALICE_UID}/bad_flag.pdf`).put(SAMPLE_PDF, {
      contentType: "application/pdf",
      customMetadata: { publicReadable: "yes" },
    })
  );

  // Valid private vault file with Bob as authorized viewer/co-inventor
  await assertSucceeds(
    alice.ref(`vault_projects/${ALICE_UID}/patent_v1.pdf`).put(SAMPLE_PDF, {
      contentType: "application/pdf",
      customMetadata: {
        viewerUids: `|${ALICE_UID}|${BOB_UID}|`,
        publicReadable: "false",
      },
    })
  );

  // Owner, authorized viewer (Bob), and admin can read
  await assertSucceeds(alice.ref(`vault_projects/${ALICE_UID}/patent_v1.pdf`).getDownloadURL());
  await assertSucceeds(bob.ref(`vault_projects/${ALICE_UID}/patent_v1.pdf`).getDownloadURL());
  await assertSucceeds(admin.ref(`vault_projects/${ALICE_UID}/patent_v1.pdf`).getDownloadURL());

  // Unauthorized user (Charlie) CANNOT read private vault file
  await assertFails(charlie.ref(`vault_projects/${ALICE_UID}/patent_v1.pdf`).getDownloadURL());

  // Authorized viewer (Bob) and admin CANNOT overwrite or delete owner's vault file
  await assertFails(bob.ref(`vault_projects/${ALICE_UID}/patent_v1.pdf`).delete());
  await assertFails(
    bob.ref(`vault_projects/${ALICE_UID}/patent_v1.pdf`).put(SAMPLE_PDF, {
      contentType: "application/pdf",
      customMetadata: { viewerUids: `|${BOB_UID}|`, publicReadable: "false" },
    })
  );
  await assertFails(admin.ref(`vault_projects/${ALICE_UID}/patent_v1.pdf`).delete());

  // Public vault file readable by any signed-in user
  await assertSucceeds(
    alice.ref(`vault_projects/${ALICE_UID}/public_abstract.pdf`).put(SAMPLE_PDF, {
      contentType: "application/pdf",
      customMetadata: {
        viewerUids: `|${ALICE_UID}|`,
        publicReadable: "true",
      },
    })
  );
  await assertSucceeds(charlie.ref(`vault_projects/${ALICE_UID}/public_abstract.pdf`).getDownloadURL());

  // Revoke Bob by updating metadata -> Bob immediately denied
  await assertSucceeds(
    alice.ref(`vault_projects/${ALICE_UID}/patent_v1.pdf`).updateMetadata({
      customMetadata: {
        viewerUids: `|${ALICE_UID}|`,
        publicReadable: "false",
      },
    })
  );
  await assertFails(bob.ref(`vault_projects/${ALICE_UID}/patent_v1.pdf`).getDownloadURL());

  // Owner can delete own vault attachment (rule allows owner; app policy keeps prior-art intact)
  await assertSucceeds(alice.ref(`vault_projects/${ALICE_UID}/public_abstract.pdf`).delete());
});

test("Storage: chat attachments require valid memberUids and deny non-members", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).storage();
  const bob = testEnv.authenticatedContext(BOB_UID).storage();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).storage();

  // Upload without memberUids metadata rejected
  await assertFails(
    alice.ref(`chats/conv_1/${ALICE_UID}/missing_meta.pdf`).put(SAMPLE_PDF, {
      contentType: "application/pdf",
    })
  );

  // Upload where sender is NOT in memberUids rejected
  await assertFails(
    alice.ref(`chats/conv_1/${ALICE_UID}/spoof_meta.pdf`).put(SAMPLE_PDF, {
      contentType: "application/pdf",
      customMetadata: { memberUids: `|${BOB_UID}|${CHARLIE_UID}|` },
    })
  );

  // Valid upload by Alice with Alice & Bob as members
  await assertSucceeds(
    alice.ref(`chats/conv_1/${ALICE_UID}/voice_note.m4a`).put(new Uint8Array([0, 0, 0, 1]), {
      contentType: "audio/mp4",
      customMetadata: { memberUids: `|${ALICE_UID}|${BOB_UID}|` },
    })
  );

  // Alice (sender) and Bob (member) can read
  await assertSucceeds(alice.ref(`chats/conv_1/${ALICE_UID}/voice_note.m4a`).getDownloadURL());
  await assertSucceeds(bob.ref(`chats/conv_1/${ALICE_UID}/voice_note.m4a`).getDownloadURL());

  // Charlie (non-member) DENIED read and delete
  await assertFails(charlie.ref(`chats/conv_1/${ALICE_UID}/voice_note.m4a`).getDownloadURL());
  await assertFails(charlie.ref(`chats/conv_1/${ALICE_UID}/voice_note.m4a`).delete());
  await assertFails(bob.ref(`chats/conv_1/${ALICE_UID}/voice_note.m4a`).delete());

  // Sender can delete own chat media
  await assertSucceeds(alice.ref(`chats/conv_1/${ALICE_UID}/voice_note.m4a`).delete());
});

test("Storage: default-deny unknown paths and path traversal blocked", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).storage();
  await assertFails(alice.ref("random_root/secret.pdf").put(SAMPLE_PDF, { contentType: "application/pdf" }));
  await assertFails(alice.ref("random_root/secret.pdf").getDownloadURL());
  await assertFails(alice.ref(`users/${ALICE_UID}/avatar/..secret.png`).put(SAMPLE_PNG, { contentType: "image/png" }));
});
