const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(userId, now) {
  return {
    userId,
    botName: "Koda",
    botPreset: "majordomo",
    customBotPrompt: "",
    voicePersona: "Koda",
    autoStartCall: true,
    speakResponses: true,
    probingEnabled: true,
    waveIntensity: 1.0,
    reducedMotion: false,
    learningStartMs: Date.now() - 86400000,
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

test("Unauthenticated user: denied across all user profile and subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, past)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tasks").doc("t1").set({
      title: "Unauthorized",
      completed: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("facts").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("polder_entries").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transcripts").get());
});

test("UserProfile: owner can create, get, and partially update settings; list and shadow fields denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Valid Kotlin create payload
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Listing all users is always forbidden (PII isolation)
  await assertFails(aliceDb.collection("users").get());

  // Valid partial update matching Kotlin repository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      botName: "Atlas",
      botPreset: "builder",
      waveIntensity: 1.25,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject Shadow Update (ghost field)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp spoofing
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      botName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("BotTasks: owner create, toggle update, list, delete succeed; invalid payloads & @DocumentId id rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const tasksCol = aliceDb.collection("users").doc(ALICE_UID).collection("tasks");

  await assertSucceeds(
    tasksCol.doc("task_1").set({
      title: "Review Bbz quarterly ledger",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial toggle update
  await assertSucceeds(
    tasksCol.doc("task_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Subcollection list query (matches Kotlin .snapshots())
  await assertSucceeds(tasksCol.orderBy("createdAt", "desc").get());

  // Reject redundant `@DocumentId` id field in write payload
  await assertFails(
    tasksCol.doc("task_bad_id").set({
      id: "task_bad_id",
      title: "Bad payload",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject oversized title (> 200 chars)
  await assertFails(
    tasksCol.doc("task_long").set({
      title: "x".repeat(201),
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    tasksCol.doc("task_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(tasksCol.doc("task_1").delete());
});

test("Facts, Polder Entries, Notes, and Transcripts: valid owner ops succeed; invalid schemas fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 4000);
  const userRef = aliceDb.collection("users").doc(ALICE_UID);

  // Facts
  await assertSucceeds(
    userRef.collection("facts").doc("fact_1").set({
      text: "Prefers brief morning executive briefings",
      createdAt: created,
    })
  );
  await assertSucceeds(userRef.collection("facts").orderBy("createdAt", "desc").get());
  await assertFails(userRef.collection("facts").doc("fact_1").update({ text: "Modified" }));
  await assertSucceeds(userRef.collection("facts").doc("fact_1").delete());

  // Polder Entries
  await assertSucceeds(
    userRef.collection("polder_entries").doc("polder_1").set({
      channel: "A",
      label: "Groceries",
      amountEur: 82.5,
      createdAt: created,
    })
  );
  await assertSucceeds(
    userRef.collection("polder_entries").doc("polder_2").set({
      channel: "B",
      label: "Studio Hosting",
      amountEur: 49.0,
      createdAt: created,
    })
  );
  await assertSucceeds(userRef.collection("polder_entries").orderBy("createdAt", "desc").get());
  // Invalid channel
  await assertFails(
    userRef.collection("polder_entries").doc("polder_bad").set({
      channel: "C",
      label: "Invalid",
      amountEur: 10,
      createdAt: created,
    })
  );
  // Negative amount
  await assertFails(
    userRef.collection("polder_entries").doc("polder_neg").set({
      channel: "A",
      label: "Negative",
      amountEur: -5,
      createdAt: created,
    })
  );
  await assertSucceeds(userRef.collection("polder_entries").doc("polder_1").delete());

  // Session Notes
  await assertSucceeds(
    userRef.collection("notes").doc("note_1").set({
      text: "Attached: contract.pdf",
      createdAt: created,
    })
  );
  await assertSucceeds(userRef.collection("notes").orderBy("createdAt", "desc").get());
  await assertSucceeds(userRef.collection("notes").doc("note_1").delete());

  // Transcripts
  await assertSucceeds(
    userRef.collection("transcripts").doc("turn_1").set({
      role: "koda",
      text: "Good morning. Ready when you are.",
      createdAt: created,
    })
  );
  await assertSucceeds(userRef.collection("transcripts").orderBy("createdAt", "asc").limitToLast(50).get());
  await assertFails(
    userRef.collection("transcripts").doc("turn_bad").set({
      role: "admin",
      text: "Spoofed role",
      createdAt: created,
    })
  );
  await assertSucceeds(userRef.collection("transcripts").doc("turn_1").delete());
});

test("Cross-user isolation: Alice cannot read, write, list, or delete Bob's data", async () => {
  const past = new Date(Date.now() - 8000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const bobRoot = context.firestore().collection("users").doc(BOB_UID);
    await bobRoot.set(validProfilePayload(BOB_UID, past));
    await bobRoot.collection("tasks").doc("bob_task").set({
      title: "Bob private task",
      completed: false,
      createdAt: past,
      updatedAt: past,
    });
    await bobRoot.collection("polder_entries").doc("bob_polder").set({
      channel: "B",
      label: "Bob invoice",
      amountEur: 500,
      createdAt: past,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobAsAlice = aliceDb.collection("users").doc(BOB_UID);

  await assertFails(bobAsAlice.get());
  await assertFails(bobAsAlice.update({ botName: "Hijacked", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobAsAlice.collection("tasks").get());
  await assertFails(bobAsAlice.collection("tasks").doc("bob_task").get());
  await assertFails(bobAsAlice.collection("tasks").doc("bob_task").update({ completed: true, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobAsAlice.collection("tasks").doc("bob_task").delete());
  await assertFails(bobAsAlice.collection("polder_entries").get());
  await assertFails(
    bobAsAlice.collection("facts").doc("injected").set({
      text: "Injected fact",
      createdAt: new Date(Date.now() - 1000),
    })
  );
});
