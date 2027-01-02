import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { after, before, beforeEach, test } from "node:test";
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from "@firebase/rules-unit-testing";
import firebase from "firebase/compat/app";
import "firebase/compat/firestore";

// `@firebase/rules-unit-testing` currently returns the compat Firestore client. Keep the helpers
// below in that API family; mixing it with the modular `firebase/firestore` references produces a
// client-side type error before the emulator gets a chance to evaluate a rule.
const Timestamp = firebase.firestore.Timestamp;
const serverTimestamp = () => firebase.firestore.FieldValue.serverTimestamp();
const doc = (db, collectionName, id) => db.collection(collectionName).doc(id);
const collection = (db, collectionName) => db.collection(collectionName);
const getDoc = (_db, reference) => reference.get();
const getDocs = (_db, reference) => reference.get();
const setDoc = (_db, reference, value) => reference.set(value);
const updateDoc = (_db, reference, value) => reference.update(value);
const deleteDoc = (_db, reference) => reference.delete();
const writeBatch = (db) => db.batch();

const PROJECT_ID = "demo-svartifoss";
const AUTHOR = "author-uid";
const OTHER_AUTHOR = "other-author-uid";
const MODERATOR = "moderator-uid";
const ANONYMOUS = "anonymous-uid";
const SECOND_ANONYMOUS = "second-anonymous-uid";
const SELF_MODERATOR = "self-moderator-uid";
const FIRST_ID = "5e5a77c0-0420-4d11-8e3a-7ae4fae8de34";
const SECOND_ID = "8c989d90-3648-489b-8da1-cc06e2f29179";
const THIRD_ID = "be925dc0-8db5-424c-9d28-276e47c13dd4";
const FOURTH_ID = "21c3df0d-e6d4-4f62-8ec4-f1ca1a57ed1e";
const FIFTH_ID = "54b23da9-98de-48ce-a158-4a52d2d5bb6e";

let testEnvironment;

function intake(ownerUid, id, overrides = {}) {
  return {
    ownerUid,
    status: "pending",
    submissionSchemaVersion: 2,
    name: "A community theme",
    author: "Theme maker",
    baseFace: "poster",
    profileSchemaVersion: 1,
    revision: 1,
    profileJson: "{}",
    settingsDigest: "sha256:0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
    moderationPreviewWebpBase64: "AAAA",
    clientVersion: "3.3",
    createdAt: serverTimestamp(),
    ...overrides,
  };
}

function authorKey(authorName) {
  return `v1:${authorName.toLowerCase()}`;
}

function authorAccount(ownerUid, authorName = "Theme maker", overrides = {}) {
  return {
    ownerUid,
    accountSchemaVersion: 1,
    authorName,
    authorKey: authorKey(authorName),
    createdAt: serverTimestamp(),
    ...overrides,
  };
}

function authorNameClaim(ownerUid, authorName = "Theme maker", overrides = {}) {
  return {
    ownerUid,
    nameSchemaVersion: 1,
    authorName,
    authorKey: authorKey(authorName),
    createdAt: serverTimestamp(),
    ...overrides,
  };
}

const SUBMISSIONS_PER_WINDOW = 10;
const DAY_MILLIS = 24 * 60 * 60 * 1_000;

/** A synthetic UUIDv4-shaped id, so a window test can reach past the five named ones. */
function themeId(index) {
  return `${String(index).padStart(8, "0")}-1111-4111-8111-111111111111`;
}

function quota(ownerUid, id, submissionCount = 1) {
  return {
    ownerUid,
    quotaSchemaVersion: 3,
    submissionCount,
    lastSubmissionAt: serverTimestamp(),
    lastSubmissionId: id,
    windowStartedAt: serverTimestamp(),
    windowSubmissionCount: 1,
  };
}

function legacyQuota(ownerUid, id, submissionCount = 1, lastSubmissionAt = serverTimestamp()) {
  return {
    ownerUid,
    submissionCount,
    lastSubmissionAt,
    lastSubmissionId: id,
  };
}

/** A v3 window at an arbitrary point, for reaching a state a test cannot submit its way into. */
function windowQuota(ownerUid, id, { submissionCount, windowCount, startedAt, lastAt }) {
  return {
    ownerUid,
    quotaSchemaVersion: 3,
    submissionCount: submissionCount ?? windowCount,
    lastSubmissionAt: lastAt,
    lastSubmissionId: id,
    windowStartedAt: startedAt,
    windowSubmissionCount: windowCount,
  };
}

/** The retired rolling shape, kept so the migration into v3 can be exercised. */
function rollingQuota(ownerUid, id, { submissionCount = 3, firstAt, secondAt, lastAt }) {
  return {
    ownerUid,
    quotaSchemaVersion: 2,
    submissionCount,
    lastSubmissionAt: lastAt,
    lastSubmissionId: id,
    recentSubmissionCount: 3,
    recentSubmissionFirstAt: firstAt,
    recentSubmissionSecondAt: secondAt,
  };
}

/**
 * Whether the window a record carries has already run out, which decides whether the next write
 * continues it or opens a new one. The app makes the same call from the same two fields.
 */
function windowIsExpired(previous) {
  const startedAt = previous?.quotaSchemaVersion === 3
    ? previous.windowStartedAt
    : previous?.recentSubmissionFirstAt;
  if (!startedAt || typeof startedAt.toMillis !== "function") return false;
  return Date.now() >= startedAt.toMillis() + DAY_MILLIS;
}

/** What the app writes: stay in the window while it is open, otherwise open a new one. */
function nextQuota(ownerUid, id, previous, { windowExpired = windowIsExpired(previous) } = {}) {
  const base = {
    ownerUid,
    quotaSchemaVersion: 3,
    submissionCount: (previous?.submissionCount ?? 0) + 1,
    lastSubmissionAt: serverTimestamp(),
    lastSubmissionId: id,
  };
  // A v2 record still carries a window; migrating inherits it rather than handing back a fresh
  // allowance, which is exactly what the rules assert.
  if (previous?.quotaSchemaVersion === 2 && !windowExpired) {
    return {
      ...base,
      windowStartedAt: previous.recentSubmissionFirstAt,
      windowSubmissionCount: previous.recentSubmissionCount + 1,
    };
  }
  if (previous?.quotaSchemaVersion === 3 && !windowExpired) {
    return {
      ...base,
      windowStartedAt: previous.windowStartedAt,
      windowSubmissionCount: previous.windowSubmissionCount + 1,
    };
  }
  return { ...base, windowStartedAt: serverTimestamp(), windowSubmissionCount: 1 };
}

function voter(db, themeId, uid) {
  return doc(db, "communityThemeLikes", themeId).collection("voters").doc(uid);
}

function like() {
  return {
    schemaVersion: 1,
    createdAt: serverTimestamp(),
  };
}

function installer(db, themeId, uid) {
  return doc(db, "communityThemeInstalls", themeId).collection("installers").doc(uid);
}

function install() {
  return {
    schemaVersion: 1,
    createdAt: serverTimestamp(),
  };
}

function reporter(db, themeId, uid) {
  return doc(db, "communityThemeReports", themeId).collection("themeReporters").doc(uid);
}

function report(overrides = {}) {
  return {
    schemaVersion: 1,
    createdAt: serverTimestamp(),
    reason: "inappropriate",
    ...overrides,
  };
}

/**
 * Somebody who signed in with a real provider, which is what submitting a theme requires.
 *
 * The default mock token already carries `firebase.sign_in_provider: "custom"`, so it satisfies
 * identifiedUser() without being spelled out. Overriding the claim here is deliberately avoided:
 * see anonymousDb for what the emulator does with a hand-built `firebase` claim.
 */
function authenticatedDb(uid) {
  return testEnvironment.authenticatedContext(uid).firestore();
}

/** The silent account the app provisions for a heart tap: no provider, no linked identity. */
function anonymousDb(uid) {
  return testEnvironment
    .authenticatedContext(uid, {
      firebase: { sign_in_provider: "anonymous", identities: {} },
    })
    .firestore();
}

/**
 * An anonymous account that has since linked Google, which is what happens to somebody who likes
 * a theme before submitting one. sign_in_provider keeps naming the original anonymous sign-in.
 */
function linkedAnonymousDb(uid) {
  return testEnvironment
    .authenticatedContext(uid, {
      email: `${uid}@example.com`,
      email_verified: true,
      firebase: {
        sign_in_provider: "anonymous",
        identities: { "google.com": [`${uid}@example.com`] },
      },
    })
    .firestore();
}

/**
 * Every base face a released build can submit, read from the shipped constraints asset rather
 * than retyped here.
 *
 * The rules carry their own hand-maintained copy of this list because Rules cannot read Kotlin,
 * and every other test in this file submits `poster` -- so a face added to the app but not to the
 * rules was accepted by every local gate and then denied at the write, which the app can only
 * report as a generic network failure. Deriving the expectation from the asset is what makes the
 * next added face fail here instead of on someone's wrist.
 */
function publicBaseFaces() {
  const asset = JSON.parse(
    readFileSync(
      new URL("../common/src/main/assets/community-theme-constraints.json", import.meta.url),
      "utf8"));
  const faces = asset.originalityApplicableFaces.default;
  assert.ok(faces.length > 0, "constraints asset declares no base faces");
  return faces;
}

async function submit(db, ownerUid, id, { authorName = "Theme maker", credit = authorName } = {}) {
  const accountDocument = doc(db, "communityThemeAccounts", ownerUid);
  const accountSnapshot = await getDoc(db, accountDocument);
  const quotaDocument = doc(db, "communityThemeSubmissionQuota", ownerUid);
  const previousSnapshot = await getDoc(db, quotaDocument);
  const previousQuota = previousSnapshot.exists ? previousSnapshot.data() : null;
  const batch = writeBatch(db);
  if (!accountSnapshot.exists) {
    batch.set(accountDocument, authorAccount(ownerUid, authorName));
    batch.set(doc(db, "communityThemeAuthorNames", authorKey(authorName)),
      authorNameClaim(ownerUid, authorName));
  }
  batch.set(doc(db, "themeIntake", id), intake(ownerUid, id, { author: credit }));
  batch.set(quotaDocument, nextQuota(ownerUid, id, previousQuota));
  return batch.commit();
}

function claimAuthorName(db, ownerUid, authorName, {
  accountOverrides = {},
  claimOverrides = {},
  documentKey = authorKey(authorName),
} = {}) {
  const batch = writeBatch(db);
  batch.set(doc(db, "communityThemeAccounts", ownerUid),
    authorAccount(ownerUid, authorName, { authorKey: documentKey, ...accountOverrides }));
  batch.set(doc(db, "communityThemeAuthorNames", documentKey),
    authorNameClaim(ownerUid, authorName, { authorKey: documentKey, ...claimOverrides }));
  return batch.commit();
}

/**
 * One moderator action: the intake transition and the review record that authors it, in the one
 * atomic batch the rules verify with getAfter. Passing the pair through a single helper is what
 * keeps every test honest about the contract the admin page has to follow.
 */
function moderate(db, uid, id, { from, to, fields = {} }) {
  const batch = writeBatch(db);
  batch.update(doc(db, "themeIntake", id), { status: to, reviewedAt: serverTimestamp(), ...fields });
  batch.set(doc(db, "themeIntakeReview", id), {
    reviewSchemaVersion: 1,
    reviewedBy: uid,
    reviewedAt: serverTimestamp(),
    decision: to,
    previousStatus: from,
  });
  return batch.commit();
}

async function seedStatus(ownerUid, id, status) {
  await testEnvironment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(db, doc(db, "themeIntake", id), { ...intake(ownerUid, id), status });
  });
}

async function seedModerator(uid) {
  await testEnvironment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(db, doc(db, "communityThemeModerators", uid), {
      createdAt: Timestamp.fromMillis(1_787_594_181_000),
    });
  });
}

async function seedPending(ownerUid, id) {
  await testEnvironment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(db, doc(db, "themeIntake", id), {
      ...intake(ownerUid, id),
      createdAt: Timestamp.fromMillis(1_787_594_181_000),
    });
  });
}

async function seedPublished(id) {
  await testEnvironment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(db, doc(db, "themeIntake", id), {
      ...intake(AUTHOR, id),
      status: "published",
      createdAt: Timestamp.fromMillis(1_787_594_181_000),
    });
  });
}

async function seedPublishedMarker(id) {
  await testEnvironment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(db, doc(db, "communityThemePublished", id), {
      schemaVersion: 1,
      revision: 1,
      publishedAt: "2026-08-24T12:00:00Z",
    });
  });
}

before(async () => {
  testEnvironment = await initializeTestEnvironment({ projectId: PROJECT_ID });
});

beforeEach(async () => {
  await testEnvironment.clearFirestore();
});

after(async () => {
  await testEnvironment.cleanup();
});

test("an intake and quota must be created together in one batch", async () => {
  const authorDb = authenticatedDb(AUTHOR);
  await assertFails(setDoc(authorDb, doc(authorDb, "themeIntake", FIRST_ID), intake(AUTHOR, FIRST_ID)));
  await assertFails(setDoc(authorDb, doc(authorDb, "communityThemeSubmissionQuota", AUTHOR),
    quota(AUTHOR, FIRST_ID)));
  await assertSucceeds(submit(authorDb, AUTHOR, FIRST_ID));
});

test("every base face the app can build is accepted by the rules", async () => {
  for (const baseFace of publicBaseFaces()) {
    await testEnvironment.clearFirestore();
    const authorDb = authenticatedDb(AUTHOR);
    const accountDocument = doc(authorDb, "communityThemeAccounts", AUTHOR);
    const batch = writeBatch(authorDb);
    batch.set(accountDocument, authorAccount(AUTHOR));
    batch.set(doc(authorDb, "communityThemeAuthorNames", authorKey("Theme maker")),
      authorNameClaim(AUTHOR, "Theme maker"));
    batch.set(doc(authorDb, "themeIntake", FIRST_ID), intake(AUTHOR, FIRST_ID, { baseFace }));
    batch.set(doc(authorDb, "communityThemeSubmissionQuota", AUTHOR),
      nextQuota(AUTHOR, FIRST_ID, null));
    await assertSucceeds(batch.commit(), `base face ${baseFace} was rejected by the rules`);
  }
});

test("an unknown base face is still refused", async () => {
  const authorDb = authenticatedDb(AUTHOR);
  const batch = writeBatch(authorDb);
  batch.set(doc(authorDb, "communityThemeAccounts", AUTHOR), authorAccount(AUTHOR));
  batch.set(doc(authorDb, "communityThemeAuthorNames", authorKey("Theme maker")),
    authorNameClaim(AUTHOR, "Theme maker"));
  batch.set(doc(authorDb, "themeIntake", FIRST_ID),
    intake(AUTHOR, FIRST_ID, { baseFace: "not-a-face" }));
  batch.set(doc(authorDb, "communityThemeSubmissionQuota", AUTHOR),
    nextQuota(AUTHOR, FIRST_ID, null));
  await assertFails(batch.commit());
});

// "depth" is a real, registered face (ThemeAppearance.ALLOWED_BASE_FACES) that the app can
// otherwise build and render - unlike "not-a-face" above, it is deliberately absent from
// publicBaseFaces(), as the other layouts of version 5 are until all of them come in together.
// Pinned separately so a future change that widens the rules' baseFace list to every registered
// face (instead of mirroring the constraints asset) does not silently make them submittable.
test("a layout of version 5 stays refused even though it is a registered renderer", async () => {
  const authorDb = authenticatedDb(AUTHOR);
  const batch = writeBatch(authorDb);
  batch.set(doc(authorDb, "communityThemeAccounts", AUTHOR), authorAccount(AUTHOR));
  batch.set(doc(authorDb, "communityThemeAuthorNames", authorKey("Theme maker")),
    authorNameClaim(AUTHOR, "Theme maker"));
  batch.set(doc(authorDb, "themeIntake", FIRST_ID),
    intake(AUTHOR, FIRST_ID, { baseFace: "depth" }));
  batch.set(doc(authorDb, "communityThemeSubmissionQuota", AUTHOR),
    nextQuota(AUTHOR, FIRST_ID, null));
  await assertFails(batch.commit());
});

test("an author account and its globally unique name reservation are one atomic pair", async () => {
  const authorDb = authenticatedDb(AUTHOR);
  const accountDocument = doc(authorDb, "communityThemeAccounts", AUTHOR);
  const claimDocument = doc(authorDb, "communityThemeAuthorNames", authorKey("Theme maker"));

  await assertFails(setDoc(authorDb, accountDocument, authorAccount(AUTHOR)));
  await assertFails(setDoc(authorDb, claimDocument, authorNameClaim(AUTHOR)));
  await assertSucceeds(claimAuthorName(authorDb, AUTHOR, "Theme maker"));

  await assertSucceeds(getDoc(authorDb, accountDocument));
  await assertSucceeds(getDoc(authorDb, claimDocument));
  await assertFails(getDocs(authorDb, collection(authorDb, "communityThemeAuthorNames")));
  const otherDb = authenticatedDb(OTHER_AUTHOR);
  await assertFails(getDoc(otherDb, doc(otherDb, "communityThemeAccounts", AUTHOR)));
});

test("author names are canonical ASCII handles and reserve all casing variants", async () => {
  const authorDb = authenticatedDb(AUTHOR);
  await assertSucceeds(claimAuthorName(authorDb, AUTHOR, "Theme Maker"));

  const otherDb = authenticatedDb(OTHER_AUTHOR);
  await assertFails(claimAuthorName(otherDb, OTHER_AUTHOR, "theme maker"));

  const invalidNames = [
    " Theme maker",
    "Theme maker ",
    "Theme  maker",
    "Thème maker",
    "-Theme maker",
    "Theme maker-",
    "Anonymous",
    "SVARTIFOSS",
    "a".repeat(49),
  ];
  for (let index = 0; index < invalidNames.length; index += 1) {
    const uid = `invalid-name-${index}`;
    const db = authenticatedDb(uid);
    await assertFails(claimAuthorName(db, uid, invalidNames[index]));
  }

  // A name containing a slash cannot even be expressed as a reservation id -- its canonical key
  // would be a two-segment path, which the client refuses to build before any rule is consulted.
  // Pinning it therefore means offering the name under a *well-formed* key, which is the shape a
  // modified client could actually send, and proving the rules refuse the name itself.
  const slashDb = authenticatedDb("invalid-name-slash");
  await assertFails(claimAuthorName(slashDb, "invalid-name-slash", "Theme/maker",
    { documentKey: "v1:theme-maker" }));
});

test("a claimed author identity is immutable and a submitting account cannot choose another", async () => {
  const authorDb = authenticatedDb(AUTHOR);
  await assertSucceeds(claimAuthorName(authorDb, AUTHOR, "Theme maker"));

  await assertFails(updateDoc(authorDb, doc(authorDb, "communityThemeAccounts", AUTHOR), {
    authorName: "Another author",
    authorKey: authorKey("Another author"),
  }));
  await assertFails(deleteDoc(authorDb, doc(authorDb, "communityThemeAccounts", AUTHOR)));
  await assertFails(deleteDoc(authorDb,
    doc(authorDb, "communityThemeAuthorNames", authorKey("Theme maker"))));
  await assertFails(claimAuthorName(authorDb, AUTHOR, "Another author"));
});

test("a submission uses exactly the account author or hides it as Anonymous", async () => {
  const authorDb = authenticatedDb(AUTHOR);
  await assertSucceeds(submit(authorDb, AUTHOR, FIRST_ID, {
    authorName: "Theme maker",
    credit: "Theme maker",
  }));
  await assertSucceeds(submit(authorDb, AUTHOR, SECOND_ID, {
    authorName: "Theme maker",
    credit: "Anonymous",
  }));
  await assertFails(submit(authorDb, AUTHOR, THIRD_ID, {
    authorName: "Theme maker",
    credit: "Impostor",
  }));

  const ownerWithoutIdentity = "no-author-profile";
  const noIdentityDb = authenticatedDb(ownerWithoutIdentity);
  const batch = writeBatch(noIdentityDb);
  batch.set(doc(noIdentityDb, "themeIntake", FOURTH_ID),
    intake(ownerWithoutIdentity, FOURTH_ID));
  batch.set(doc(noIdentityDb, "communityThemeSubmissionQuota", ownerWithoutIdentity),
    quota(ownerWithoutIdentity, FOURTH_ID));
  await assertFails(batch.commit());
});

test("anonymous auth cannot reserve an author name but a Google-linked anonymous account can", async () => {
  const anonDb = anonymousDb(ANONYMOUS);
  await assertFails(claimAuthorName(anonDb, ANONYMOUS, "Quiet maker"));

  const linkedDb = linkedAnonymousDb(SECOND_ANONYMOUS);
  await assertSucceeds(claimAuthorName(linkedDb, SECOND_ANONYMOUS, "Linked maker"));
});

test("a quota cannot be advanced without one matching new intake", async () => {
  const authorDb = authenticatedDb(AUTHOR);
  await assertSucceeds(submit(authorDb, AUTHOR, FIRST_ID));
  const existingQuota = (await getDoc(authorDb,
    doc(authorDb, "communityThemeSubmissionQuota", AUTHOR))).data();
  const next = nextQuota(AUTHOR, SECOND_ID, existingQuota);

  await assertFails(setDoc(authorDb, doc(authorDb, "communityThemeSubmissionQuota", AUTHOR),
    next));

  const batch = writeBatch(authorDb);
  batch.set(doc(authorDb, "themeIntake", SECOND_ID), intake(AUTHOR, SECOND_ID));
  batch.set(doc(authorDb, "themeIntake", THIRD_ID), intake(AUTHOR, THIRD_ID));
  batch.set(doc(authorDb, "communityThemeSubmissionQuota", AUTHOR), next);
  await assertFails(batch.commit());
});

test("the quota accepts a full window of submissions and rejects the next", async () => {
  const authorDb = authenticatedDb(AUTHOR);
  for (let index = 0; index < SUBMISSIONS_PER_WINDOW; index += 1) {
    await assertSucceeds(submit(authorDb, AUTHOR, themeId(index)));
  }
  await assertFails(submit(authorDb, AUTHOR, themeId(SUBMISSIONS_PER_WINDOW)));

  const stored = (await getDoc(authorDb,
    doc(authorDb, "communityThemeSubmissionQuota", AUTHOR))).data();
  assert.equal(stored.quotaSchemaVersion, 3);
  assert.equal(stored.windowSubmissionCount, SUBMISSIONS_PER_WINDOW);
});

test("a full window stays closed until it is a day old, then reopens whole", async () => {
  const authorDb = authenticatedDb(AUTHOR);
  const now = Date.now();
  const seedWindow = async (startedAtMillis) => {
    await testEnvironment.withSecurityRulesDisabled(async (context) => {
      const db = context.firestore();
      await setDoc(db, doc(db, "communityThemeSubmissionQuota", AUTHOR), windowQuota(AUTHOR,
        THIRD_ID, {
          windowCount: SUBMISSIONS_PER_WINDOW,
          startedAt: Timestamp.fromMillis(startedAtMillis),
          lastAt: Timestamp.fromMillis(now - 1_000),
        }));
    });
  };

  await seedWindow(now - DAY_MILLIS + 60_000);
  await assertFails(submit(authorDb, AUTHOR, FOURTH_ID));

  await seedWindow(Date.now() - DAY_MILLIS - 60_000);
  await assertSucceeds(submit(authorDb, AUTHOR, FOURTH_ID));
  // Reopened whole rather than shifted by one: that is the trade a fixed window makes, and the
  // count starting again at 1 is what makes the allowance independent of its own size.
  const reopened = (await getDoc(authorDb,
    doc(authorDb, "communityThemeSubmissionQuota", AUTHOR))).data();
  assert.equal(reopened.windowSubmissionCount, 1);
  assert.equal(reopened.windowStartedAt.isEqual(reopened.lastSubmissionAt), true);
});

/** What a build that predates the fixed window writes: the V2 rolling progression. */
function legacyNextQuota(ownerUid, id, previous) {
  const base = {
    ownerUid,
    quotaSchemaVersion: 2,
    submissionCount: (previous?.submissionCount ?? 0) + 1,
    lastSubmissionAt: serverTimestamp(),
    lastSubmissionId: id,
  };
  if (previous === null || previous.quotaSchemaVersion !== 2) {
    return { ...base, recentSubmissionCount: 1, recentSubmissionFirstAt: serverTimestamp() };
  }
  if (previous.recentSubmissionCount === 1) {
    return {
      ...base,
      recentSubmissionCount: 2,
      recentSubmissionFirstAt: previous.recentSubmissionFirstAt,
    };
  }
  return {
    ...base,
    recentSubmissionCount: 3,
    recentSubmissionFirstAt: previous.recentSubmissionFirstAt,
    recentSubmissionSecondAt: previous.lastSubmissionAt,
  };
}

async function legacySubmit(db, ownerUid, id) {
  const quotaDocument = doc(db, "communityThemeSubmissionQuota", ownerUid);
  const previousSnapshot = await getDoc(db, quotaDocument);
  const previous = previousSnapshot.exists ? previousSnapshot.data() : null;
  const accountDocument = doc(db, "communityThemeAccounts", ownerUid);
  const batch = writeBatch(db);
  if (!(await getDoc(db, accountDocument)).exists) {
    batch.set(accountDocument, authorAccount(ownerUid));
    batch.set(doc(db, "communityThemeAuthorNames", authorKey("Theme maker")),
      authorNameClaim(ownerUid));
  }
  batch.set(doc(db, "themeIntake", id), intake(ownerUid, id));
  batch.set(quotaDocument, legacyNextQuota(ownerUid, id, previous));
  return batch.commit();
}

test("an installed build still writing the rolling schema keeps submitting", async () => {
  // The rules accepting both shapes is a deployment property, not indecision: rules that took only
  // V3 would refuse an older build's submissions outright rather than merely holding it to the
  // smaller allowance. Nothing else in this file would have noticed that.
  const authorDb = authenticatedDb(AUTHOR);
  await assertSucceeds(legacySubmit(authorDb, AUTHOR, FIRST_ID));
  await assertSucceeds(legacySubmit(authorDb, AUTHOR, SECOND_ID));
  await assertSucceeds(legacySubmit(authorDb, AUTHOR, THIRD_ID));
  // And it keeps the allowance it was built with, rather than inheriting the larger one.
  await assertFails(legacySubmit(authorDb, AUTHOR, FOURTH_ID));

  const stored = (await getDoc(authorDb,
    doc(authorDb, "communityThemeSubmissionQuota", AUTHOR))).data();
  assert.equal(stored.quotaSchemaVersion, 2);
});

test("a rolling v2 record migrates without handing back a fresh allowance", async () => {
  const authorDb = authenticatedDb(AUTHOR);
  const now = Date.now();
  const openedAt = Timestamp.fromMillis(now - 60_000);
  await testEnvironment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(db, doc(db, "communityThemeSubmissionQuota", AUTHOR), rollingQuota(AUTHOR,
      THIRD_ID, {
        firstAt: openedAt,
        secondAt: Timestamp.fromMillis(now - 2_000),
        lastAt: Timestamp.fromMillis(now - 1_000),
      }));
  });

  await assertSucceeds(submit(authorDb, AUTHOR, FOURTH_ID));
  const migrated = (await getDoc(authorDb,
    doc(authorDb, "communityThemeSubmissionQuota", AUTHOR))).data();
  assert.equal(migrated.quotaSchemaVersion, 3);
  // The window opens at the oldest submission v2 still remembered, carrying its count -- not at
  // `now` with a count of 1, which would have made migrating a way to reset the limit.
  assert.equal(migrated.windowStartedAt.isEqual(openedAt), true);
  assert.equal(migrated.windowSubmissionCount, 4);
});

test("a legacy quota migrates on its next submission without waiting and cannot reset afterward", async () => {
  const authorDb = authenticatedDb(AUTHOR);
  await testEnvironment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(db, doc(db, "communityThemeSubmissionQuota", AUTHOR), legacyQuota(AUTHOR,
      FIRST_ID, 9, Timestamp.fromMillis(Date.now())));
  });

  await assertSucceeds(submit(authorDb, AUTHOR, SECOND_ID));
  const migrated = (await getDoc(authorDb,
    doc(authorDb, "communityThemeSubmissionQuota", AUTHOR))).data();
  assert.equal(migrated.quotaSchemaVersion, 3);
  assert.equal(migrated.submissionCount, 10);
  assert.equal(migrated.windowSubmissionCount, 1);
  assert.equal(migrated.windowStartedAt.isEqual(migrated.lastSubmissionAt), true);

  // A v1 record proves no window at all, so migrating opens one -- and from there the ordinary
  // allowance applies, with no second reset available.
  for (let index = 0; index < SUBMISSIONS_PER_WINDOW - 1; index += 1) {
    await assertSucceeds(submit(authorDb, AUTHOR, themeId(index)));
  }
  await assertFails(submit(authorDb, AUTHOR, themeId(SUBMISSIONS_PER_WINDOW)));

  const resetAttempt = quota(AUTHOR, FIFTH_ID, 13);
  const batch = writeBatch(authorDb);
  batch.set(doc(authorDb, "themeIntake", FIFTH_ID), intake(AUTHOR, FIFTH_ID));
  batch.set(doc(authorDb, "communityThemeSubmissionQuota", AUTHOR), resetAttempt);
  await assertFails(batch.commit());
  await assertFails(submit(authorDb, AUTHOR, FIFTH_ID));
});

test("an existing intake ID cannot be paired with a quota update", async () => {
  const authorDb = authenticatedDb(AUTHOR);
  await assertSucceeds(submit(authorDb, AUTHOR, FIRST_ID));
  const existingQuota = (await getDoc(authorDb,
    doc(authorDb, "communityThemeSubmissionQuota", AUTHOR))).data();
  const batch = writeBatch(authorDb);
  batch.set(doc(authorDb, "themeIntake", FIRST_ID), intake(AUTHOR, FIRST_ID));
  batch.set(doc(authorDb, "communityThemeSubmissionQuota", AUTHOR),
    nextQuota(AUTHOR, FIRST_ID, existingQuota));
  await assertFails(batch.commit());
});

test("an author can read only their pending intake and own quota", async () => {
  const authorDb = authenticatedDb(AUTHOR);
  const otherDb = authenticatedDb(OTHER_AUTHOR);
  await assertSucceeds(submit(authorDb, AUTHOR, FIRST_ID));
  await assertSucceeds(getDoc(authorDb, doc(authorDb, "themeIntake", FIRST_ID)));
  await assertSucceeds(getDoc(authorDb, doc(authorDb, "communityThemeSubmissionQuota", AUTHOR)));
  await assertFails(getDocs(authorDb, collection(authorDb, "communityThemeSubmissionQuota")));
  await assertFails(getDoc(otherDb, doc(otherDb, "themeIntake", FIRST_ID)));
  await assertFails(getDoc(otherDb, doc(otherDb, "communityThemeSubmissionQuota", AUTHOR)));
});

test("a moderator decides a third-party submission without touching what was submitted", async () => {
  const authorDb = authenticatedDb(AUTHOR);
  const moderatorDb = authenticatedDb(MODERATOR);
  await assertSucceeds(submit(authorDb, AUTHOR, FIRST_ID));
  await seedModerator(MODERATOR);

  await assertFails(moderate(moderatorDb, MODERATOR, FIRST_ID, {
    from: "pending",
    to: "approved",
    fields: { profileJson: "{\"changed\":true}" },
  }));
  // Publishing is the trusted publisher's word, never a client's.
  await assertFails(moderate(moderatorDb, MODERATOR, FIRST_ID, { from: "pending", to: "published" }));
  // A decision without the paired review record leaves no author for the verdict.
  await assertFails(updateDoc(moderatorDb, doc(moderatorDb, "themeIntake", FIRST_ID), {
    status: "approved",
    reviewedAt: serverTimestamp(),
  }));
  await assertSucceeds(moderate(moderatorDb, MODERATOR, FIRST_ID, { from: "pending", to: "approved" }));
});

test("the reviewer's identity is readable by moderators and never by the author", async () => {
  // This is what buys the author the right to read their own rejected and approved submissions:
  // rules grant access per document, so the verdict and its author cannot share one.
  const authorDb = authenticatedDb(AUTHOR);
  const moderatorDb = authenticatedDb(MODERATOR);
  await assertSucceeds(submit(authorDb, AUTHOR, FIRST_ID));
  await seedModerator(MODERATOR);
  await assertSucceeds(moderate(moderatorDb, MODERATOR, FIRST_ID, { from: "pending", to: "rejected" }));

  await assertSucceeds(getDoc(moderatorDb, doc(moderatorDb, "themeIntakeReview", FIRST_ID)));
  await assertFails(getDoc(authorDb, doc(authorDb, "themeIntakeReview", FIRST_ID)));
});

test("an author can list their own submissions in every status", async () => {
  const authorDb = authenticatedDb(AUTHOR);
  const otherDb = authenticatedDb(OTHER_AUTHOR);
  await seedStatus(AUTHOR, FIRST_ID, "pending");
  await seedStatus(AUTHOR, SECOND_ID, "rejected");
  await seedStatus(AUTHOR, THIRD_ID, "published");
  await seedStatus(OTHER_AUTHOR, FOURTH_ID, "pending");

  const own = await getDocs(authorDb,
    collection(authorDb, "themeIntake").where("ownerUid", "==", AUTHOR));
  assert.deepEqual(own.docs.map((entry) => entry.id).sort(), [FIRST_ID, SECOND_ID, THIRD_ID].sort());
  await assertSucceeds(getDoc(authorDb, doc(authorDb, "themeIntake", SECOND_ID)));

  // Somebody else's queue stays closed, listed or fetched by id.
  await assertFails(getDoc(otherDb, doc(otherDb, "themeIntake", FIRST_ID)));
  await assertFails(getDocs(otherDb,
    collection(otherDb, "themeIntake").where("ownerUid", "==", AUTHOR)));
  await assertFails(getDocs(authorDb, collection(authorDb, "themeIntake")));
});

test("a moderator can reopen a decision and withdraw a published theme", async () => {
  const moderatorDb = authenticatedDb(MODERATOR);
  await seedStatus(AUTHOR, FIRST_ID, "approved");
  await seedStatus(AUTHOR, SECOND_ID, "published");
  await seedModerator(MODERATOR);

  // Approved by mistake: back to the queue rather than on its way to the gallery.
  await assertSucceeds(moderate(moderatorDb, MODERATOR, FIRST_ID, { from: "approved", to: "pending" }));
  // Already public: only the publisher can remove the files, so this marks the intent.
  await assertSucceeds(moderate(moderatorDb, MODERATOR, SECOND_ID, { from: "published", to: "withdrawn" }));
  // A review record has to describe the transition it actually accompanied.
  await seedStatus(AUTHOR, THIRD_ID, "approved");
  await assertFails(moderate(moderatorDb, MODERATOR, THIRD_ID, { from: "pending", to: "pending" }));
});

test("a moderator can correct only the theme name before publication, never the fixed author", async () => {
  const moderatorDb = authenticatedDb(MODERATOR);
  await seedStatus(AUTHOR, FIRST_ID, "pending");
  await seedStatus(AUTHOR, SECOND_ID, "published");
  await seedModerator(MODERATOR);

  await assertSucceeds(moderate(moderatorDb, MODERATOR, FIRST_ID, {
    from: "pending",
    to: "pending",
    fields: { name: "A corrected name" },
  }));
  await seedStatus(AUTHOR, THIRD_ID, "pending");
  await assertFails(moderate(moderatorDb, MODERATOR, THIRD_ID, {
    from: "pending",
    to: "pending",
    fields: { author: "Corrected author" },
  }));
  // The published file is committed to Git under the old text; rewriting the record alone would
  // leave the two disagreeing with nothing to notice it.
  await assertFails(moderate(moderatorDb, MODERATOR, SECOND_ID, {
    from: "published",
    to: "published",
    fields: { name: "Too late" },
  }));
  await assertFails(moderate(moderatorDb, MODERATOR, FIRST_ID, {
    from: "pending",
    to: "pending",
    fields: { name: "" },
  }));
});

test("a moderator cannot decide or reopen their own intake, but can take it down", async () => {
  const selfDb = authenticatedDb(SELF_MODERATOR);
  await seedPending(SELF_MODERATOR, THIRD_ID);
  await seedModerator(SELF_MODERATOR);

  // The ban exists so nobody publishes themselves into the gallery.
  await assertFails(moderate(selfDb, SELF_MODERATOR, THIRD_ID, { from: "pending", to: "approved" }));
  // Taking a listing down is not that, and barring it would leave a bad entry with nobody able
  // to act on it.
  await assertSucceeds(moderate(selfDb, SELF_MODERATOR, THIRD_ID, { from: "pending", to: "withdrawn" }));
});

test("likes are one private immutable vote and can only target a published theme", async () => {
  const voterDb = authenticatedDb(OTHER_AUTHOR);
  const otherDb = authenticatedDb(MODERATOR);
  await seedPending(AUTHOR, FIRST_ID);

  await assertFails(setDoc(voterDb, voter(voterDb, FIRST_ID, OTHER_AUTHOR), like()));
  await seedPublished(FIRST_ID);

  await assertFails(setDoc(voterDb, voter(voterDb, FIRST_ID, OTHER_AUTHOR), {
    ...like(),
    untrustedCount: 999,
  }));
  await assertSucceeds(setDoc(voterDb, voter(voterDb, FIRST_ID, OTHER_AUTHOR), like()));
  await assertSucceeds(getDoc(voterDb, voter(voterDb, FIRST_ID, OTHER_AUTHOR)));
  await assertFails(getDoc(otherDb, voter(otherDb, FIRST_ID, OTHER_AUTHOR)));
  await assertFails(getDocs(voterDb,
    doc(voterDb, "communityThemeLikes", FIRST_ID).collection("voters")));
  await assertFails(updateDoc(voterDb, voter(voterDb, FIRST_ID, OTHER_AUTHOR), {
    createdAt: serverTimestamp(),
  }));

  await testEnvironment.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(db, voter(db, FIRST_ID, MODERATOR), {
      schemaVersion: 1,
      createdAt: Timestamp.fromMillis(1_787_594_181_000),
    });
  });
  await assertFails(deleteDoc(voterDb, voter(voterDb, FIRST_ID, MODERATOR)));
  await assertSucceeds(deleteDoc(voterDb, voter(voterDb, FIRST_ID, OTHER_AUTHOR)));
});

test("a server-only catalogue marker enables likes for a static seed theme", async () => {
  const voterDb = authenticatedDb(OTHER_AUTHOR);
  const marker = doc(voterDb, "communityThemePublished", SECOND_ID);

  await assertFails(setDoc(voterDb, voter(voterDb, SECOND_ID, OTHER_AUTHOR), like()));
  await assertFails(getDoc(voterDb, marker));
  await assertFails(setDoc(voterDb, marker, {
    schemaVersion: 1,
    revision: 1,
    publishedAt: "2026-08-24T12:00:00Z",
  }));

  await seedPublishedMarker(SECOND_ID);
  await assertSucceeds(setDoc(voterDb, voter(voterDb, SECOND_ID, OTHER_AUTHOR), like()));
});

test("one account can like several separately published themes", async () => {
  const voterDb = authenticatedDb(OTHER_AUTHOR);
  await seedPublished(FIRST_ID);
  await seedPublished(SECOND_ID);
  await seedPublished(THIRD_ID);

  await assertSucceeds(setDoc(voterDb, voter(voterDb, FIRST_ID, OTHER_AUTHOR), like()));
  await assertSucceeds(setDoc(voterDb, voter(voterDb, SECOND_ID, OTHER_AUTHOR), like()));
  await assertSucceeds(setDoc(voterDb, voter(voterDb, THIRD_ID, OTHER_AUTHOR), like()));
});

test("an anonymous account can like, read and unlike its own vote", async () => {
  const anonDb = anonymousDb(ANONYMOUS);
  await seedPublished(FIRST_ID);

  await assertSucceeds(setDoc(anonDb, voter(anonDb, FIRST_ID, ANONYMOUS), like()));
  await assertSucceeds(getDoc(anonDb, voter(anonDb, FIRST_ID, ANONYMOUS)));
  await assertSucceeds(deleteDoc(anonDb, voter(anonDb, FIRST_ID, ANONYMOUS)));
});

test("an anonymous account still cannot vote for or read someone else", async () => {
  const anonDb = anonymousDb(ANONYMOUS);
  await seedPublished(FIRST_ID);

  await assertFails(setDoc(anonDb, voter(anonDb, FIRST_ID, SECOND_ANONYMOUS), like()));
  await assertFails(getDoc(anonDb, voter(anonDb, FIRST_ID, OTHER_AUTHOR)));
  await assertFails(getDocs(anonDb,
    doc(anonDb, "communityThemeLikes", FIRST_ID).collection("voters")));
});

test("an install is a private create-only download signal on a published theme", async () => {
  const installerDb = authenticatedDb(OTHER_AUTHOR);
  const otherDb = authenticatedDb(MODERATOR);
  await seedPending(AUTHOR, FIRST_ID);

  await assertFails(setDoc(installerDb, installer(installerDb, FIRST_ID, OTHER_AUTHOR), install()));
  await seedPublished(FIRST_ID);

  await assertFails(setDoc(installerDb, installer(installerDb, FIRST_ID, OTHER_AUTHOR), {
    ...install(),
    untrustedCount: 999,
  }));
  await assertSucceeds(setDoc(installerDb, installer(installerDb, FIRST_ID, OTHER_AUTHOR), install()));
  await assertSucceeds(getDoc(installerDb, installer(installerDb, FIRST_ID, OTHER_AUTHOR)));
  await assertFails(getDoc(otherDb, installer(otherDb, FIRST_ID, OTHER_AUTHOR)));
  await assertFails(getDocs(installerDb,
    doc(installerDb, "communityThemeInstalls", FIRST_ID).collection("installers")));
});

test("an install can never be rewritten, removed or written for somebody else", async () => {
  // Create-only is the whole difference from a like: taking a theme out of My themes does not
  // un-download it, and a client-side delete would make the published number walk backwards.
  const installerDb = authenticatedDb(OTHER_AUTHOR);
  await seedPublished(FIRST_ID);
  await assertSucceeds(setDoc(installerDb, installer(installerDb, FIRST_ID, OTHER_AUTHOR), install()));

  await assertFails(updateDoc(installerDb, installer(installerDb, FIRST_ID, OTHER_AUTHOR), {
    createdAt: serverTimestamp(),
  }));
  await assertFails(deleteDoc(installerDb, installer(installerDb, FIRST_ID, OTHER_AUTHOR)));
  await assertFails(setDoc(installerDb, installer(installerDb, FIRST_ID, MODERATOR), install()));
});

test("an anonymous account can record its own install and read it back", async () => {
  const anonDb = anonymousDb(ANONYMOUS);
  await seedPublished(FIRST_ID);

  await assertSucceeds(setDoc(anonDb, installer(anonDb, FIRST_ID, ANONYMOUS), install()));
  await assertSucceeds(getDoc(anonDb, installer(anonDb, FIRST_ID, ANONYMOUS)));
  await assertFails(setDoc(anonDb, installer(anonDb, FIRST_ID, SECOND_ANONYMOUS), install()));
});

test("a report needs a closed reason and only reaches a published theme", async () => {
  const reporterDb = authenticatedDb(OTHER_AUTHOR);
  await seedPending(AUTHOR, FIRST_ID);

  await assertFails(setDoc(reporterDb, reporter(reporterDb, FIRST_ID, OTHER_AUTHOR), report()));
  await seedPublished(FIRST_ID);

  await assertFails(setDoc(reporterDb, reporter(reporterDb, FIRST_ID, OTHER_AUTHOR),
    report({ reason: "because-i-say-so" })));
  await assertFails(setDoc(reporterDb, reporter(reporterDb, FIRST_ID, OTHER_AUTHOR),
    report({ details: "x".repeat(301) })));
  await assertFails(setDoc(reporterDb, reporter(reporterDb, FIRST_ID, OTHER_AUTHOR),
    report({ reporterEmail: "someone@example.com" })));

  await assertSucceeds(setDoc(reporterDb, reporter(reporterDb, FIRST_ID, OTHER_AUTHOR),
    report({ reason: "impersonation", details: "This copies another author's listing." })));
});

test("a report is readable by its author and by a moderator, and never rewritable", async () => {
  const reporterDb = authenticatedDb(OTHER_AUTHOR);
  const authorDb = authenticatedDb(AUTHOR);
  await seedPublished(FIRST_ID);
  await seedModerator(MODERATOR);
  const moderatorDb = authenticatedDb(MODERATOR);

  await assertSucceeds(setDoc(reporterDb, reporter(reporterDb, FIRST_ID, OTHER_AUTHOR), report()));

  await assertSucceeds(getDoc(reporterDb, reporter(reporterDb, FIRST_ID, OTHER_AUTHOR)));
  await assertSucceeds(getDoc(moderatorDb, reporter(moderatorDb, FIRST_ID, OTHER_AUTHOR)));
  // The reported author is exactly who must not learn who reported them.
  await assertFails(getDoc(authorDb, reporter(authorDb, FIRST_ID, OTHER_AUTHOR)));

  await assertFails(updateDoc(reporterDb, reporter(reporterDb, FIRST_ID, OTHER_AUTHOR), {
    reason: "spam",
  }));
  await assertFails(deleteDoc(reporterDb, reporter(reporterDb, FIRST_ID, OTHER_AUTHOR)));
});

test("only a moderator can enumerate the reporters behind a theme", async () => {
  const reporterDb = authenticatedDb(OTHER_AUTHOR);
  await seedPublished(FIRST_ID);
  await seedModerator(MODERATOR);
  const moderatorDb = authenticatedDb(MODERATOR);

  await assertSucceeds(setDoc(reporterDb, reporter(reporterDb, FIRST_ID, OTHER_AUTHOR), report()));

  await assertFails(getDocs(reporterDb,
    doc(reporterDb, "communityThemeReports", FIRST_ID).collection("themeReporters")));
  await assertSucceeds(getDocs(moderatorDb,
    doc(moderatorDb, "communityThemeReports", FIRST_ID).collection("themeReporters")));
  // The moderator queue is one collection-group query over the same rule.
  await assertSucceeds(getDocs(moderatorDb, moderatorDb.collectionGroup("themeReporters")));
  await assertFails(getDocs(reporterDb, reporterDb.collectionGroup("themeReporters")));
});

test("an anonymous account can report, because flagging must not cost an identity", async () => {
  const anonDb = anonymousDb(ANONYMOUS);
  await seedPublished(FIRST_ID);

  await assertSucceeds(setDoc(anonDb, reporter(anonDb, FIRST_ID, ANONYMOUS), report()));
  await assertSucceeds(getDoc(anonDb, reporter(anonDb, FIRST_ID, ANONYMOUS)));
  await assertFails(setDoc(anonDb, reporter(anonDb, FIRST_ID, SECOND_ANONYMOUS), report()));
});

test("an anonymous account cannot submit a theme or open a submission quota", async () => {
  // Reactions accept a disposable account; the per-account submission quota only means anything
  // when an account costs the submitter an identity, so every intake rule refuses this provider.
  const anonDb = anonymousDb(ANONYMOUS);

  await assertFails(setDoc(anonDb, doc(anonDb, "themeIntake", FIRST_ID), intake(ANONYMOUS, FIRST_ID)));
  await assertFails(setDoc(anonDb, doc(anonDb, "communityThemeSubmissionQuota", ANONYMOUS),
    quota(ANONYMOUS, FIRST_ID)));

  await seedPending(ANONYMOUS, SECOND_ID);
  await assertFails(getDoc(anonDb, doc(anonDb, "themeIntake", SECOND_ID)));
});

test("linking Google onto the anonymous like account restores submission access", async () => {
  // The upgraded account keeps reporting sign_in_provider "anonymous" until it signs in afresh,
  // so testing that claim alone would lock out exactly the people who liked a theme first.
  const linkedDb = linkedAnonymousDb(ANONYMOUS);
  await seedPending(ANONYMOUS, FIRST_ID);

  await assertSucceeds(getDoc(linkedDb, doc(linkedDb, "themeIntake", FIRST_ID)));
});

function deletionRequest(uid, themeDisposition = "keep", overrides = {}) {
  return {
    ownerUid: uid,
    requestSchemaVersion: 1,
    status: "pending",
    themeDisposition,
    clientVersion: "3.3",
    createdAt: serverTimestamp(),
    ...overrides,
  };
}

test("an account can request its own erasure with either choice about its themes", async () => {
  const authorDb = authenticatedDb(AUTHOR);
  const otherDb = authenticatedDb(OTHER_AUTHOR);

  await assertSucceeds(setDoc(authorDb,
    doc(authorDb, "communityThemeAccountDeletion", AUTHOR), deletionRequest(AUTHOR, "keep")));
  await assertSucceeds(getDoc(authorDb, doc(authorDb, "communityThemeAccountDeletion", AUTHOR)));
  await assertSucceeds(setDoc(otherDb,
    doc(otherDb, "communityThemeAccountDeletion", OTHER_AUTHOR),
    deletionRequest(OTHER_AUTHOR, "delete")));
});

test("an erasure request is one-way: it cannot be edited, withdrawn, or read by anyone else", async () => {
  // The publisher removes a public theme file in a Git commit and only then writes Firestore. A
  // request that could change in between would let those two halves disagree about what was asked.
  const authorDb = authenticatedDb(AUTHOR);
  const otherDb = authenticatedDb(OTHER_AUTHOR);
  await assertSucceeds(setDoc(authorDb,
    doc(authorDb, "communityThemeAccountDeletion", AUTHOR), deletionRequest(AUTHOR, "keep")));

  await assertFails(updateDoc(authorDb,
    doc(authorDb, "communityThemeAccountDeletion", AUTHOR), { themeDisposition: "delete" }));
  await assertFails(deleteDoc(authorDb, doc(authorDb, "communityThemeAccountDeletion", AUTHOR)));
  await assertFails(getDoc(otherDb, doc(otherDb, "communityThemeAccountDeletion", AUTHOR)));
  await assertFails(getDocs(authorDb, collection(authorDb, "communityThemeAccountDeletion")));
});

test("an erasure request cannot name another account or an unknown choice", async () => {
  const authorDb = authenticatedDb(AUTHOR);

  await assertFails(setDoc(authorDb,
    doc(authorDb, "communityThemeAccountDeletion", OTHER_AUTHOR), deletionRequest(OTHER_AUTHOR)));
  await assertFails(setDoc(authorDb,
    doc(authorDb, "communityThemeAccountDeletion", AUTHOR),
    deletionRequest(AUTHOR, "keep", { ownerUid: OTHER_AUTHOR })));
  await assertFails(setDoc(authorDb,
    doc(authorDb, "communityThemeAccountDeletion", AUTHOR), deletionRequest(AUTHOR, "everything")));
  await assertFails(setDoc(authorDb,
    doc(authorDb, "communityThemeAccountDeletion", AUTHOR),
    deletionRequest(AUTHOR, "keep", { status: "approved" })));
  await assertFails(setDoc(authorDb,
    doc(authorDb, "communityThemeAccountDeletion", AUTHOR),
    deletionRequest(AUTHOR, "keep", { removeEverything: true })));
});

test("an anonymous account may also ask for its own erasure", async () => {
  // Its only trace is a set of private like documents. The less identified somebody is, the less
  // standing there is to keep their data, so this is the one intake path anonymity does not gate.
  const anonDb = anonymousDb(ANONYMOUS);

  await assertSucceeds(setDoc(anonDb,
    doc(anonDb, "communityThemeAccountDeletion", ANONYMOUS), deletionRequest(ANONYMOUS, "delete")));
  await assertSucceeds(getDoc(anonDb, doc(anonDb, "communityThemeAccountDeletion", ANONYMOUS)));
});

test("an author withdraws their own theme without a moderator or a review record", async () => {
  // Their account deletion can already remove every theme they published; refusing the smaller
  // version of that request would only push somebody toward the more destructive one.
  const authorDb = authenticatedDb(AUTHOR);
  const otherDb = authenticatedDb(OTHER_AUTHOR);
  await seedStatus(AUTHOR, FIRST_ID, "published");
  await seedStatus(AUTHOR, SECOND_ID, "pending");
  await seedStatus(OTHER_AUTHOR, THIRD_ID, "published");

  await assertSucceeds(updateDoc(authorDb, doc(authorDb, "themeIntake", FIRST_ID), {
    status: "withdrawn",
  }));
  await assertSucceeds(updateDoc(authorDb, doc(authorDb, "themeIntake", SECOND_ID), {
    status: "withdrawn",
  }));

  // Somebody else's theme, and any other edit to their own, both stay closed.
  await assertFails(updateDoc(otherDb, doc(otherDb, "themeIntake", FIRST_ID), {
    status: "withdrawn",
  }));
  await seedStatus(AUTHOR, FOURTH_ID, "pending");
  await assertFails(updateDoc(authorDb, doc(authorDb, "themeIntake", FOURTH_ID), {
    status: "approved",
  }));
  await assertFails(updateDoc(authorDb, doc(authorDb, "themeIntake", FOURTH_ID), {
    status: "withdrawn",
    name: "Renamed on the way out",
  }));
});

test("a moderator who owns the theme can still take it down", async () => {
  // The author branch has to be evaluated first for this to work at all: the moderator branch
  // reaches for a review record this write never made, which errors rather than returning false.
  const selfDb = authenticatedDb(SELF_MODERATOR);
  await seedStatus(SELF_MODERATOR, FIFTH_ID, "published");
  await seedModerator(SELF_MODERATOR);

  await assertSucceeds(updateDoc(selfDb, doc(selfDb, "themeIntake", FIFTH_ID), {
    status: "withdrawn",
  }));
});

function shotDoc(db, themeId, surface = "player") {
  return doc(db, "themeIntakeShots", themeId).collection("surfaces").doc(surface);
}

function shot(ownerUid, surface = "player", overrides = {}) {
  return {
    ownerUid,
    surface,
    webpBase64: "UklGRhoAAABXRUJQ",
    createdAt: serverTimestamp(),
    ...overrides,
  };
}

test("an author attaches one screenshot to their own pending submission", async () => {
  const authorDb = authenticatedDb(AUTHOR);
  await seedPending(AUTHOR, FIRST_ID);

  await assertSucceeds(setDoc(authorDb, shotDoc(authorDb, FIRST_ID), shot(AUTHOR)));
});

test("a screenshot needs an existing pending intake owned by the caller", async () => {
  const authorDb = authenticatedDb(AUTHOR);
  const otherDb = authenticatedDb(OTHER_AUTHOR);
  await seedPending(AUTHOR, FIRST_ID);

  // No intake at all: nothing to attach to, and the case that would otherwise let any signed-in
  // account store unbounded documents against invented UUIDs, outside the submission quota.
  await assertFails(setDoc(authorDb, shotDoc(authorDb, SECOND_ID), shot(AUTHOR)));
  // Somebody else's submission, with and without an honest ownerUid on the screenshot itself.
  await assertFails(setDoc(otherDb, shotDoc(otherDb, FIRST_ID), shot(OTHER_AUTHOR)));
  await assertFails(setDoc(otherDb, shotDoc(otherDb, FIRST_ID), shot(AUTHOR)));
});

test("a screenshot cannot be attached once the theme has left pending", async () => {
  // The sharp one. Without the pending clause an author could wait for approval and then attach an
  // image nobody reviewed, which the publisher would commit straight to a public page.
  const authorDb = authenticatedDb(AUTHOR);
  await seedStatus(AUTHOR, FIRST_ID, "approved");
  await seedStatus(AUTHOR, SECOND_ID, "published");
  await seedStatus(AUTHOR, THIRD_ID, "rejected");

  await assertFails(setDoc(authorDb, shotDoc(authorDb, FIRST_ID), shot(AUTHOR)));
  await assertFails(setDoc(authorDb, shotDoc(authorDb, SECOND_ID), shot(AUTHOR)));
  await assertFails(setDoc(authorDb, shotDoc(authorDb, THIRD_ID), shot(AUTHOR)));
});

test("a screenshot is immutable and only the publisher removes it", async () => {
  const authorDb = authenticatedDb(AUTHOR);
  await seedPending(AUTHOR, FIRST_ID);
  await assertSucceeds(setDoc(authorDb, shotDoc(authorDb, FIRST_ID), shot(AUTHOR)));

  await assertFails(updateDoc(authorDb, shotDoc(authorDb, FIRST_ID), {
    webpBase64: "UklGRhoAAABXRUJQAAAA",
  }));
  await assertFails(setDoc(authorDb, shotDoc(authorDb, FIRST_ID), shot(AUTHOR)));
  await assertFails(deleteDoc(authorDb, shotDoc(authorDb, FIRST_ID)));
});

test("only the enumerated surfaces accept a screenshot", async () => {
  const authorDb = authenticatedDb(AUTHOR);
  await seedPending(AUTHOR, FIRST_ID);

  // Deferred surfaces are refused by the rules, not merely absent from the app's submit screen.
  // An empty segment is not in this list: Firestore refuses it client-side, before any rule runs.
  for (const surface of ["volume", "progress", "quickPanel", "queue", "aod", "PLAYER"]) {
    await assertFails(
      setDoc(authorDb, shotDoc(authorDb, FIRST_ID, surface), shot(AUTHOR, surface)));
  }
  // The declared surface has to be the one in the path, so a legal document cannot be filed
  // against a different one.
  await assertFails(
    setDoc(authorDb, shotDoc(authorDb, FIRST_ID, "player"), shot(AUTHOR, "volume")));
});

test("the screenshot envelope is bounded and opaque", async () => {
  const authorDb = authenticatedDb(AUTHOR);
  await seedPending(AUTHOR, FIRST_ID);

  await assertFails(setDoc(authorDb, shotDoc(authorDb, FIRST_ID),
    shot(AUTHOR, "player", { webpBase64: "A".repeat(131_073) })));
  await assertFails(setDoc(authorDb, shotDoc(authorDb, FIRST_ID),
    shot(AUTHOR, "player", { webpBase64: "not base64!" })));
  await assertFails(setDoc(authorDb, shotDoc(authorDb, FIRST_ID),
    shot(AUTHOR, "player", { webpBase64: "" })));
  await assertFails(setDoc(authorDb, shotDoc(authorDb, FIRST_ID),
    shot(AUTHOR, "player", { webpBase64: 42 })));
  await assertFails(setDoc(authorDb, shotDoc(authorDb, FIRST_ID),
    shot(AUTHOR, "player", { createdAt: Timestamp.fromMillis(1_787_594_181_000) })));
  await assertFails(setDoc(authorDb, shotDoc(authorDb, FIRST_ID),
    shot(AUTHOR, "player", { caption: "look at my watch" })));
});

test("an anonymous account cannot attach a screenshot", async () => {
  const anonymous = anonymousDb(ANONYMOUS);
  await seedPending(ANONYMOUS, FIRST_ID);

  await assertFails(setDoc(anonymous, shotDoc(anonymous, FIRST_ID), shot(ANONYMOUS)));
});

test("a screenshot is readable by its author and any moderator, and nobody else", async () => {
  const authorDb = authenticatedDb(AUTHOR);
  const otherDb = authenticatedDb(OTHER_AUTHOR);
  const moderatorDb = authenticatedDb(MODERATOR);
  await seedPending(AUTHOR, FIRST_ID);
  await seedModerator(MODERATOR);
  await assertSucceeds(setDoc(authorDb, shotDoc(authorDb, FIRST_ID), shot(AUTHOR)));

  await assertSucceeds(getDoc(authorDb, shotDoc(authorDb, FIRST_ID)));
  await assertSucceeds(getDoc(moderatorDb, shotDoc(moderatorDb, FIRST_ID)));
  await assertFails(getDoc(otherDb, shotDoc(otherDb, FIRST_ID)));
});

test("a moderator may record whether a screenshot was accepted", async () => {
  const moderatorDb = authenticatedDb(MODERATOR);
  await seedPending(AUTHOR, FIRST_ID);
  await seedPending(AUTHOR, SECOND_ID);
  await seedPending(AUTHOR, THIRD_ID);
  await seedModerator(MODERATOR);

  // Approving the theme while dropping its image, so one bad screenshot never costs a good theme.
  await assertSucceeds(moderateWithShots(moderatorDb, MODERATOR, FIRST_ID, {
    from: "pending",
    to: "approved",
    shotsAccepted: false,
  }));
  await assertSucceeds(moderateWithShots(moderatorDb, MODERATOR, SECOND_ID, {
    from: "pending",
    to: "approved",
    shotsAccepted: true,
  }));
  // Absent still means accepted, so every record written before screenshots existed keeps meaning
  // what it meant.
  await assertSucceeds(moderate(moderatorDb, MODERATOR, THIRD_ID, {
    from: "pending",
    to: "approved",
  }));
});

test("the screenshot verdict has to be a boolean", async () => {
  const moderatorDb = authenticatedDb(MODERATOR);
  await seedPending(AUTHOR, FIRST_ID);
  await seedModerator(MODERATOR);

  await assertFails(moderateWithShots(moderatorDb, MODERATOR, FIRST_ID, {
    from: "pending",
    to: "approved",
    shotsAccepted: "no",
  }));
});

function moderateWithShots(db, uid, id, { from, to, shotsAccepted }) {
  const batch = writeBatch(db);
  batch.update(doc(db, "themeIntake", id), { status: to, reviewedAt: serverTimestamp() });
  batch.set(doc(db, "themeIntakeReview", id), {
    reviewSchemaVersion: 1,
    reviewedBy: uid,
    reviewedAt: serverTimestamp(),
    decision: to,
    previousStatus: from,
    shotsAccepted,
  });
  return batch.commit();
}
