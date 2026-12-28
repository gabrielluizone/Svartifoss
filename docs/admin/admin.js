import { ALLOWED_BASE_FACES, has443Settings, has444Settings, SETTING_KEYS, SETTING_TYPES } from "./theme-profile-schema.mjs";

const FIREBASE_VERSION = "12.17.1";
const INTAKE_COLLECTION = "themeIntake";
const REVIEW_COLLECTION = "themeIntakeReview";
/*
 * Why a disabled action is disabled.
 *
 * Approve starts disabled on every pending card while the payload is checked, so a single blanket
 * tooltip named the self-moderation ban as the reason for every one of them -- including a card
 * whose profile simply failed the schema check, and including cards belonging to somebody else.
 * A control that refuses to explain itself is worse than one that is merely unavailable.
 */
const DISABLED_REASON_SELF = "A different moderator must review this submission.";
const DISABLED_REASON_CHECKING = "Checking the submitted profile\u2026";
const DISABLED_REASON_PAYLOAD = "This profile did not pass the payload check. See the message above.";

const REPORTS_COLLECTION = "communityThemeReports";
/*
 * Not "reporters". firestore.rules authorises this collection-group query with a
 * recursive-wildcard rule, which applies to every same-named subcollection in the database, so
 * the name has to be one nothing else will plausibly claim. Renaming it here alone silently
 * empties the queue rather than erroring.
 */
const REPORTERS_SUBCOLLECTION = "themeReporters";
const REPORT_REASON_TITLES = {
  inappropriate: "Offensive or inappropriate",
  impersonation: "Passed off as someone else's",
  misleading: "Not what the listing shows",
  illegible: "Unusable on the watch",
  spam: "Spam or duplicate",
  other: "Other"
};
const MAX_REPORTED_THEMES = 100;
const SHOTS_COLLECTION = "themeIntakeShots";
const SHOT_SURFACES_SUBCOLLECTION = "surfaces";
/* Mirrors SHOT_SURFACES in the publisher and the literal list in firestore.rules. */
const SHOT_SURFACES = ["player"];
const MAX_SHOT_BASE64_LENGTH = 128 * 1024;
const STATUSES = ["pending", "approved", "published", "rejected", "withdrawn"];
/*
 * Not a status. Reports live in their own collection and cut across every status, so the filter
 * bar treats this as a sixth tab that loads a different query rather than a sixth `status` value.
 */
const REPORTED_FILTER = "reported";
const STATUS_TITLES = {
  pending: "Pending review",
  approved: "Approved, awaiting publication",
  published: "Published in the gallery",
  rejected: "Rejected",
  withdrawn: "Withdrawn, awaiting removal",
  all: "Every submission",
  [REPORTED_FILTER]: "Reported by users"
};
const BASE64 = /^[A-Za-z0-9+/]+={0,2}$/;
const DIGEST = /^sha256:[0-9a-f]{64}$/;
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/;
const CONTROL_OR_SURROGATE = /[\p{Cc}\p{Cs}]/u;
const MAX_PROFILE_JSON_BYTES = 24 * 1024;
const MAX_SETTING_TEXT_LENGTH = 128;
const MAX_PUBLIC_TEXT_LENGTH = 48;
const CANONICAL_HEADER = "svartifoss-community-theme-settings-v1";
const textEncoder = new TextEncoder();
const allowedBaseFaces = new Set(ALLOWED_BASE_FACES);

const elements = {
  user: document.querySelector("#user"),
  signIn: document.querySelector("#sign-in"),
  signOut: document.querySelector("#sign-out"),
  setup: document.querySelector("#setup"),
  status: document.querySelector("#status"),
  queue: document.querySelector("#queue"),
  queueTitle: document.querySelector("#queue-title"),
  count: document.querySelector("#count"),
  cards: document.querySelector("#cards"),
  filters: [...document.querySelectorAll(".filter")]
};

let firebase;
let signedInUser = null;
let selectedStatus = "pending";

boot().catch((error) => {
  console.error("Could not initialize community-theme review", error);
  showSetup("<strong>Could not load Firebase.</strong> Check <code>firebase-config.js</code> and the browser console.");
});

async function boot() {
  const { firebaseConfig } = await import("./firebase-config.js");
  if (!hasConfig(firebaseConfig)) {
    showSetup("<strong>Setup required.</strong> Replace the null value in <code>firebase-config.js</code> with the Firebase Web app configuration. The exact Console steps are in <code>docs/admin/README.md</code>.");
    return;
  }

  const [appApi, authApi, firestoreApi] = await Promise.all([
    import(`https://www.gstatic.com/firebasejs/${FIREBASE_VERSION}/firebase-app.js`),
    import(`https://www.gstatic.com/firebasejs/${FIREBASE_VERSION}/firebase-auth.js`),
    import(`https://www.gstatic.com/firebasejs/${FIREBASE_VERSION}/firebase-firestore.js`)
  ]);
  const app = appApi.initializeApp(firebaseConfig);
  firebase = {
    auth: authApi.getAuth(app),
    db: firestoreApi.getFirestore(app),
    GoogleAuthProvider: authApi.GoogleAuthProvider,
    signInWithPopup: authApi.signInWithPopup,
    signOut: authApi.signOut,
    onAuthStateChanged: authApi.onAuthStateChanged,
    collection: firestoreApi.collection,
    query: firestoreApi.query,
    where: firestoreApi.where,
    getDocs: firestoreApi.getDocs,
    getDoc: firestoreApi.getDoc,
    collectionGroup: firestoreApi.collectionGroup,
    doc: firestoreApi.doc,
    updateDoc: firestoreApi.updateDoc,
    writeBatch: firestoreApi.writeBatch,
    serverTimestamp: firestoreApi.serverTimestamp
  };

  elements.signIn.addEventListener("click", signIn);
  elements.signOut.addEventListener("click", signOut);
  elements.filters.forEach((filter) => filter.addEventListener("click", () => {
    selectedStatus = filter.dataset.status;
    elements.filters.forEach((item) => {
      const selected = item === filter;
      item.classList.toggle("is-selected", selected);
      item.setAttribute("aria-selected", String(selected));
    });
    loadSubmissions();
  }));
  firebase.onAuthStateChanged(firebase.auth, onAuthChanged);
}

function hasConfig(config) {
  return config && ["apiKey", "authDomain", "projectId", "appId"].every((key) =>
    typeof config[key] === "string" && config[key].trim() && !config[key].startsWith("REPLACE_"));
}

async function signIn() {
  setAuthLoading(true);
  try {
    await firebase.signInWithPopup(firebase.auth, new firebase.GoogleAuthProvider());
  } catch (error) {
    console.error("Moderator Google sign-in failed", error);
    showStatus("Google sign-in did not finish. Check that this GitHub Pages domain is authorized in Firebase Authentication.", true);
  } finally {
    setAuthLoading(false);
  }
}

async function signOut() {
  try {
    await firebase.signOut(firebase.auth);
  } catch (error) {
    console.error("Moderator sign-out failed", error);
    showStatus("Could not sign out. Try reloading the page.", true);
  }
}

function onAuthChanged(user) {
  signedInUser = user;
  elements.signIn.hidden = Boolean(user);
  elements.signOut.hidden = !user;
  elements.user.textContent = user ? `Signed in · UID: ${user.uid}` : "Not signed in";
  elements.queue.hidden = !user;
  if (user) {
    showStatus("Loading submissions…");
    loadSubmissions();
  } else {
    elements.cards.replaceChildren();
    elements.count.textContent = "";
    showStatus("Sign in with the Firebase account listed as a community-theme moderator.");
  }
}

/**
 * Loads one status at a time, or everything.
 *
 * "All" is several single-status queries rather than one unfiltered read: a moderator may read the
 * whole collection, but keeping the query shaped like the ones the rules describe means a rule
 * tightened later fails on one tab instead of blanking the page.
 */
async function loadSubmissions() {
  if (!signedInUser) return;
  if (selectedStatus === REPORTED_FILTER) {
    await loadReportedThemes();
    return;
  }
  try {
    const submissions = firebase.collection(firebase.db, INTAKE_COLLECTION);
    const wanted = selectedStatus === "all" ? STATUSES : [selectedStatus];
    const snapshots = await Promise.all(wanted.map((status) => firebase.getDocs(
      firebase.query(submissions, firebase.where("status", "==", status))
    )));
    if (signedInUser !== firebase.auth.currentUser) return;
    const rows = snapshots
      .flatMap((snapshot) => snapshot.docs.map((document) => ({ id: document.id, data: document.data() })))
      .sort((left, right) => createdMillis(left.data) - createdMillis(right.data));
    renderRows(rows);
    showStatus(rows.length
      ? "Review each theme visually before changing anything."
      : "Nothing here right now.");
  } catch (error) {
    console.error("Could not load moderation queue", error);
    elements.queue.hidden = true;
    showStatus("This account cannot read the review queue. Its Firebase Auth UID must have a document in communityThemeModerators.", true);
  }
}

/**
 * The report queue: every theme somebody has flagged, newest complaint first.
 *
 * One collection-group read rather than a per-theme walk, because nothing else knows which themes
 * have reports — there is deliberately no public counter for anyone to consult, and a summary
 * document maintained by clients would be a counter with extra steps. The intake documents are
 * then fetched by id, which a moderator may read in every status.
 *
 * A theme whose intake is already gone (withdrawn and removed by a publisher run that has not yet
 * cleared its reports) is skipped rather than rendered as a stub: there is nothing left to act on.
 */
async function loadReportedThemes() {
  try {
    const snapshot = await firebase.getDocs(
      firebase.collectionGroup(firebase.db, REPORTERS_SUBCOLLECTION)
    );
    if (signedInUser !== firebase.auth.currentUser) return;

    const byTheme = new Map();
    snapshot.docs.forEach((document) => {
      const themeId = document.ref.parent.parent?.id;
      if (typeof themeId !== "string" || !UUID.test(themeId)) return;
      const reports = byTheme.get(themeId) ?? [];
      reports.push(document.data());
      byTheme.set(themeId, reports);
    });

    const themeIds = [...byTheme.keys()]
      .sort((left, right) => newestReportMillis(byTheme.get(right)) - newestReportMillis(byTheme.get(left)))
      .slice(0, MAX_REPORTED_THEMES);
    const documents = await Promise.all(themeIds.map((themeId) =>
      firebase.getDoc(firebase.doc(firebase.db, INTAKE_COLLECTION, themeId))
    ));
    if (signedInUser !== firebase.auth.currentUser) return;

    const rows = documents
      .map((document, index) => ({ document, themeId: themeIds[index] }))
      .filter(({ document }) => document.exists())
      .map(({ document, themeId }) => ({
        id: themeId,
        data: document.data(),
        reports: byTheme.get(themeId) ?? []
      }));
    renderRows(rows);
    showStatus(rows.length
      ? "Reports are private. The author is never told who filed one."
      : "No themes have been reported.");
  } catch (error) {
    console.error("Could not load the report queue", error);
    elements.queue.hidden = true;
    showStatus("This account cannot read reports. Its Firebase Auth UID must have a document in communityThemeModerators.", true);
  }
}

function newestReportMillis(reports) {
  return reports.reduce((newest, report) => Math.max(newest, createdMillis(report)), 0);
}

/** The reports themselves, rendered below the card's ordinary moderation controls. */
function reportDetails(reports) {
  const section = document.createElement("details");
  section.className = "json";
  const summary = document.createElement("summary");
  summary.textContent = `${reports.length} report${reports.length === 1 ? "" : "s"}`;
  section.append(summary);
  const sorted = [...reports].sort((left, right) => createdMillis(right) - createdMillis(left));
  sorted.forEach((report) => {
    const reason = REPORT_REASON_TITLES[report?.reason] ?? stringOr(report?.reason, "Unknown reason");
    const filed = createdMillis(report);
    const when = filed > 0 ? new Date(filed).toISOString().slice(0, 10) : "unknown date";
    const line = textElement("p", "meta", `${reason} · ${when}`);
    section.append(line);
    // Reporter-supplied text. Written into textContent, never as markup, and never republished
    // anywhere: this is the only surface it is ever shown on.
    const details = stringOr(report?.details, "");
    if (details) {
      const quote = textElement("p", "meta", details);
      quote.style.whiteSpace = "pre-wrap";
      quote.style.opacity = ".85";
      section.append(quote);
    }
  });
  return section;
}

function renderRows(rows) {
  elements.cards.replaceChildren();
  elements.queueTitle.textContent = STATUS_TITLES[selectedStatus] ?? "Submissions";
  elements.count.textContent = `${rows.length} ${selectedStatus === "all" ? "total" : selectedStatus}`;
  if (!rows.length) {
    const empty = document.createElement("p");
    empty.className = "panel empty";
    empty.textContent = selectedStatus === REPORTED_FILTER
      ? "No themes have been reported."
      : "Nothing here right now.";
    elements.cards.append(empty);
    return;
  }
  rows.forEach((row) => elements.cards.append(buildCard(row)));
}

function buildCard({ id, data, reports }) {
  const card = document.createElement("article");
  card.className = "card";
  const preview = previewElement(data.moderationPreviewWebpBase64);
  const body = document.createElement("div");
  body.className = "card-body";
  const title = textElement("h3", "card-title", stringOr(data.name, "Untitled theme"));
  const byline = textElement("p", "byline", `By ${stringOr(data.author, "Unknown author")} · ${stringOr(data.baseFace, "unknown")} layout`);
  const metadata = textElement("p", "meta", `ID: ${id}\nClient: ${stringOr(data.clientVersion, "unknown")}`);
  metadata.style.whiteSpace = "pre-line";
  const previewNotice = textElement(
    "p",
    "meta",
    "Preview supplied by the client. It is a visual aid, not proof of the submitted JSON."
  );
  const payloadStatus = textElement("p", "meta", "Checking submitted JSON and settings fingerprint…");
  const actions = document.createElement("div");
  actions.className = "actions";
  const ownSubmission = data.ownerUid === signedInUser?.uid;
  const status = stringOr(data.status, "pending");
  // Filled in once the screenshot read below resolves, and read at click time by the Approve
  // button. Absent means accepted, so a theme with no screenshot writes no verdict at all.
  const screenshotState = { present: false, accepted: true };
  const screenshotVerdict = () =>
    screenshotState.present ? { shotsAccepted: screenshotState.accepted } : {};
  const statusTag = textElement("span", `status-tag ${status}`, status);
  let approve = null;
  if (status === "pending") {
    // Approve stays disabled until the payload check below has actually passed.
    approve = transitionButton(
      "Approve", "approve", id, status, "approved", actions, true, screenshotVerdict,
      // Not the self-moderation reason: at this point nothing is known but that the check is
      // still running. The two outcomes below replace it with what actually happened.
      DISABLED_REASON_CHECKING);
    actions.append(approve, transitionButton("Reject", "reject", id, status, "rejected", actions, ownSubmission));
  }
  if (status === "approved" || status === "rejected") {
    actions.append(transitionButton("Reopen for review", "secondary", id, status, "pending", actions, ownSubmission));
  }
  if (status !== "withdrawn") {
    // The one action available in every state, including on a moderator's own theme: a listing
    // nobody can take down is worse than one its author could also have removed.
    actions.append(transitionButton(
      status === "published" ? "Withdraw from gallery" : "Delete submission",
      "withdraw",
      id,
      status,
      "withdrawn",
      actions,
      false
    ));
  }
  body.append(statusTag, title, byline, metadata, previewNotice, payloadStatus, actions);
  if (Array.isArray(reports) && reports.length > 0) body.append(reportDetails(reports));
  const editor = metadataEditor(id, data, status);
  if (editor) body.append(editor);
  const submittedJson = profileJsonDetails(data.profileJson);
  if (submittedJson) body.append(submittedJson);
  if (ownSubmission && (status === "pending" || status === "approved" || status === "rejected")) {
    body.append(textElement(
      "p",
      "meta",
      "A different moderator must decide or reopen your own submission. You can still take it down."
    ));
  }
  card.append(preview, body);
  loadAuthorScreenshot(id, status).then((screenshot) => {
    if (screenshot === null) return;
    screenshotState.present = true;
    preview.replaceWith(screenshotPair(data.moderationPreviewWebpBase64, screenshot));
    if (status === "pending") body.insertBefore(screenshotVerdictControl(screenshotState), actions);
  });
  inspectSubmissionPayload(id, data)
    .then((inspection) => {
      payloadStatus.textContent = `Payload check passed · ${inspection.settingCount} typed settings · ${inspection.digest}`;
      // Only a pending card has an Approve button waiting on this check.
      if (approve === null) return;
      if (ownSubmission) {
        approve.title = DISABLED_REASON_SELF;
        return;
      }
      approve.disabled = false;
      approve.removeAttribute("title");
    })
    .catch((error) => {
      console.warn(`Submission payload ${id} did not pass the browser check`, error);
      payloadStatus.textContent = `Payload check failed: ${error.message}. It cannot be approved from this page, but it may be rejected.`;
      payloadStatus.classList.add("error");
      // The schema is why it cannot be approved, whoever is signed in. Leaving the tooltip naming
      // the moderator sends the reader to change accounts over something no account can fix.
      if (approve !== null) approve.title = DISABLED_REASON_PAYLOAD;
    });
  return card;
}

/**
 * One author screenshot, or null.
 *
 * Only pending and approved cards are worth a read: a published theme has had its stored copy
 * cleared by the publisher, because the bytes are in Git by then. A failure is not reported as an
 * error either -- most submissions carry no screenshot at all, which is the same answer.
 */
async function loadAuthorScreenshot(id, status) {
  if (status !== "pending" && status !== "approved") return null;
  for (const surface of SHOT_SURFACES) {
    try {
      const snapshot = await firebase.getDoc(firebase.doc(
        firebase.db, SHOTS_COLLECTION, id, SHOT_SURFACES_SUBCOLLECTION, surface));
      if (!snapshot.exists()) continue;
      const base64 = snapshot.data()?.webpBase64;
      if (typeof base64 !== "string" || base64.length > MAX_SHOT_BASE64_LENGTH ||
          !BASE64.test(base64)) {
        continue;
      }
      return { surface, base64 };
    } catch (error) {
      console.error(`Could not read the ${surface} screenshot of ${id}`, error);
    }
  }
  return null;
}

/**
 * The author's screenshot beside the render the app made from the same profile.
 *
 * The pairing is the whole review interaction. A screenshot is unverifiable on its own -- nothing
 * stops somebody attaching a picture of a different theme, or of no theme at all -- so the question
 * a moderator has to answer is a comparison, and putting the two at the same size answers it at a
 * glance instead of from memory.
 */
function screenshotPair(syntheticBase64, screenshot) {
  const pair = document.createElement("div");
  pair.className = "preview-pair";
  pair.append(
    captionedPreview(previewElement(syntheticBase64), "Rendered from the submitted profile"),
    captionedPreview(shotElement(screenshot.base64), `Author's watch (${screenshot.surface})`));
  return pair;
}

function captionedPreview(previewNode, caption) {
  const figure = document.createElement("figure");
  figure.className = "preview-figure";
  figure.append(previewNode, textElement("figcaption", "preview-caption", caption));
  return figure;
}

function shotElement(base64) {
  const image = document.createElement("img");
  image.className = "preview shot";
  image.alt = "Screenshot supplied by the theme's author";
  image.src = `data:image/webp;base64,${base64}`;
  return image;
}

/**
 * Approving the theme while dropping its picture. Without it a single bad screenshot would force
 * rejecting an otherwise good theme, which is the worse outcome for everyone.
 */
function screenshotVerdictControl(state) {
  const label = document.createElement("label");
  label.className = "shot-verdict";
  const checkbox = document.createElement("input");
  checkbox.type = "checkbox";
  checkbox.checked = true;
  checkbox.addEventListener("change", () => { state.accepted = checkbox.checked; });
  label.append(checkbox, textElement("span", "meta", "Publish the author's screenshot"));
  return label;
}

function previewElement(base64) {
  if (typeof base64 !== "string" || base64.length > 65536 || !BASE64.test(base64)) {
    const missing = document.createElement("div");
    missing.className = "preview missing";
    missing.textContent = "Invalid moderation preview";
    return missing;
  }
  const image = document.createElement("img");
  image.className = "preview";
  image.alt = "Submission moderation preview";
  image.src = `data:image/webp;base64,${base64}`;
  return image;
}

/**
 * Writes one moderator action as the two-document batch the rules require.
 *
 * The verdict and the identity behind it are separate documents on purpose -- that separation is
 * what lets an author read their own decided submissions without ever seeing who decided them --
 * and `getAfter` in the rules means neither write is accepted without the other.
 */
async function applyModeratorAction(id, previousStatus, nextStatus, fields = {}, reviewFields = {}) {
  const batch = firebase.writeBatch(firebase.db);
  batch.update(firebase.doc(firebase.db, INTAKE_COLLECTION, id), {
    status: nextStatus,
    reviewedAt: firebase.serverTimestamp(),
    ...fields
  });
  batch.set(firebase.doc(firebase.db, REVIEW_COLLECTION, id), {
    reviewSchemaVersion: 1,
    reviewedBy: signedInUser.uid,
    reviewedAt: firebase.serverTimestamp(),
    decision: nextStatus,
    previousStatus,
    // Never on the intake document: its key list is fixed by the rules, and a reviewer-authored
    // field there would be readable by the very author it is withheld from.
    ...reviewFields
  });
  await batch.commit();
}

function transitionButton(
  label, kind, id, previousStatus, nextStatus, actions, disabled, reviewFields,
  disabledReason = DISABLED_REASON_SELF
) {
  const button = document.createElement("button");
  button.type = "button";
  button.className = `button ${kind}`;
  button.textContent = label;
  button.disabled = disabled;
  if (disabled) button.title = disabledReason;
  button.addEventListener("click", async () => {
    if (!signedInUser) return;
    if (nextStatus === "withdrawn" && !confirm(withdrawalWarning(previousStatus))) return;
    const buttons = [...actions.querySelectorAll("button")];
    const previousDisabledStates = buttons.map((item) => item.disabled);
    buttons.forEach((item) => { item.disabled = true; });
    try {
      // Read at click time, not at build time: the screenshot arrives after the card is drawn.
      await applyModeratorAction(id, previousStatus, nextStatus, {}, reviewFields?.() ?? {});
      await loadSubmissions();
    } catch (error) {
      console.error(`Could not move ${id} to ${nextStatus}`, error);
      showStatus(`Could not move this submission to ${nextStatus}. A moderator cannot decide or reopen their own submission, and a published theme cannot be approved again.`, true);
      buttons.forEach((item, index) => { item.disabled = previousDisabledStates[index]; });
    }
  });
  return button;
}

function withdrawalWarning(previousStatus) {
  return previousStatus === "published"
    ? "Withdraw this theme from the public gallery?\n\nThe next publisher run removes its file, its catalogue entry and its likes, then deletes the submission record. People who already installed it keep their own copy. This cannot be undone from here."
    : "Delete this submission?\n\nThe next publisher run removes the record entirely. Reject it instead if the author should see a verdict.";
}

/**
 * Corrects the theme's public title. The author credit is the account's immutable reserved name,
 * so even a moderator must not rewrite it from this client.
 */
function metadataEditor(id, data, status) {
  if (status !== "pending" && status !== "approved") return null;
  const details = document.createElement("details");
  details.className = "submitted-json";
  const summary = document.createElement("summary");
  summary.textContent = "Correct public theme name";
  const name = document.createElement("input");
  name.className = "edit-field";
  name.maxLength = MAX_PUBLIC_TEXT_LENGTH;
  name.value = stringOr(data.name, "");
  name.setAttribute("aria-label", "Public theme name");
  const save = document.createElement("button");
  save.type = "button";
  save.className = "button secondary";
  save.textContent = "Save text";
  save.addEventListener("click", async () => {
    const nextName = name.value.trim().replace(/\s+/gu, " ");
    if (!nextName) {
      showStatus("A public theme name is required.", true);
      return;
    }
    save.disabled = true;
    try {
      // The status does not move; the review record still names who made the correction.
      await applyModeratorAction(id, status, status, { name: nextName });
      await loadSubmissions();
    } catch (error) {
      console.error(`Could not correct the public text of ${id}`, error);
      showStatus("Could not save that text. A published theme can no longer be corrected here.", true);
      save.disabled = false;
    }
  });
  details.append(summary, name, save);
  return details;
}

function profileJsonDetails(rawJson) {
  if (typeof rawJson !== "string") return null;
  const details = document.createElement("details");
  details.className = "submitted-json";
  const summary = document.createElement("summary");
  summary.textContent = "Inspect submitted profile JSON";
  const contents = document.createElement("pre");
  contents.textContent = rawJson;
  details.append(summary, contents);
  return details;
}

/**
 * This is deliberately a browser-side review aid, not the publishing trust boundary. It catches
 * a broken/mismatched envelope before a moderator can approve it and recomputes the same canonical
 * SHA-256 input used by CommunityThemeSubmissionPolicy. The GitHub publisher revalidates the full
 * Android schema and does not trust this result or the supplied preview.
 */
async function inspectSubmissionPayload(documentId, data) {
  if (typeof data.profileJson !== "string" ||
      data.profileJson.length < 2 ||
      textEncoder.encode(data.profileJson).length > MAX_PROFILE_JSON_BYTES ||
      !isWellFormed(data.profileJson) || hasNonIntegerNumberLiteral(data.profileJson) ||
      typeof data.settingsDigest !== "string" || !DIGEST.test(data.settingsDigest)) {
    throw new Error("missing or malformed profile envelope");
  }
  let profile;
  try {
    profile = JSON.parse(data.profileJson);
  } catch (_error) {
    throw new Error("profile JSON is invalid");
  }
  if (!isPlainRecord(profile) ||
      !hasExactKeys(profile, [
        "schemaVersion", "id", "name", "baseFace", "createdAt", "updatedAt", "revision", "settings"
      ]) ||
      profile.schemaVersion !== 1 ||
      !UUID.test(profile.id) ||
      profile.id !== documentId ||
      profile.name !== data.name ||
      profile.baseFace !== data.baseFace ||
      !allowedBaseFaces.has(profile.baseFace) ||
      profile.revision !== 1 ||
      !Number.isSafeInteger(profile.createdAt) || profile.createdAt < 0 ||
      !Number.isSafeInteger(profile.updatedAt) || profile.updatedAt < 0 ||
      profile.updatedAt < profile.createdAt ||
      !isPlainRecord(profile.settings)) {
    throw new Error("profile metadata does not match its queue record");
  }
  if (!isNormalizedPublicText(data.name) || !isNormalizedPublicText(data.author)) {
    throw new Error("public name or pseudonym is invalid");
  }
  const keys = Object.keys(profile.settings).sort();
  if (!has443Settings(profile.baseFace, keys) && !has444Settings(profile.baseFace, keys) &&
      (keys.length !== SETTING_KEYS.length || !keys.every((key, index) => key === SETTING_KEYS[index]))) {
    throw new Error("profile does not contain a complete supported settings schema");
  }
  for (const key of keys) assertTypedSetting(key, profile.settings[key]);
  const digest = await canonicalSettingsDigest(profile.baseFace, profile.settings);
  if (digest !== data.settingsDigest) throw new Error("settings fingerprint does not match");
  return { digest, settingCount: keys.length };
}

function isPlainRecord(value) {
  return value !== null && typeof value === "object" && !Array.isArray(value) &&
    (Object.getPrototypeOf(value) === Object.prototype || Object.getPrototypeOf(value) === null);
}

function hasExactKeys(record, expected) {
  const actual = Object.keys(record).sort();
  return actual.length === expected.length && actual.every((key, index) => key === [...expected].sort()[index]);
}

function assertTypedSetting(key, setting) {
  const expectedType = SETTING_TYPES[key];
  if (typeof key !== "string" || !key || !isPlainRecord(setting) ||
      !expectedType || !hasExactKeys(setting, ["type", "value"]) ||
      setting.type !== expectedType) {
    throw new Error("a setting has an invalid shape");
  }
  if (setting.type === "string" && typeof setting.value === "string" &&
      isWellFormed(setting.value) && !CONTROL_OR_SURROGATE.test(setting.value) &&
      setting.value.length <= MAX_SETTING_TEXT_LENGTH) return;
  if (setting.type === "boolean" && typeof setting.value === "boolean") return;
  if (setting.type === "int" && Number.isInteger(setting.value) &&
      setting.value >= -2147483648 && setting.value <= 2147483647) return;
  throw new Error(`setting ${key} has an invalid typed value`);
}

function isNormalizedPublicText(value) {
  if (!isWellFormed(value) || CONTROL_OR_SURROGATE.test(value) ||
      !value || value.length > MAX_PUBLIC_TEXT_LENGTH) return false;
  return value === value.trim().replace(/\s+/gu, " ");
}

function isWellFormed(value) {
  return typeof value === "string" &&
    (typeof value.isWellFormed !== "function" || value.isWellFormed());
}

function hasNonIntegerNumberLiteral(source) {
  let insideString = false;
  let escaped = false;
  for (let index = 0; index < source.length; index += 1) {
    const character = source[index];
    if (insideString) {
      if (escaped) {
        escaped = false;
      } else if (character === "\\") {
        escaped = true;
      } else if (character === "\"") {
        insideString = false;
      }
      continue;
    }
    if (character === "\"") {
      insideString = true;
      continue;
    }
    if (character === "-" || (character >= "0" && character <= "9")) {
      let end = index + 1;
      while (end < source.length && /[0-9eE+.-]/.test(source[end])) end += 1;
      if (/[.eE]/.test(source.slice(index, end))) return true;
      index = end - 1;
    }
  }
  return false;
}

async function canonicalSettingsDigest(baseFace, settings) {
  const parts = [textEncoder.encode(CANONICAL_HEADER), new Uint8Array([0]), canonicalString(baseFace)];
  parts.push(writeInt(Object.keys(settings).length));
  Object.keys(settings).sort().forEach((key) => {
    const setting = settings[key];
    parts.push(canonicalString(key));
    if (setting.type === "string") {
      parts.push(new Uint8Array([1]), canonicalString(setting.value));
    } else if (setting.type === "boolean") {
      parts.push(new Uint8Array([2, setting.value ? 1 : 0]));
    } else {
      parts.push(new Uint8Array([3]), writeInt(setting.value));
    }
  });
  const bytes = concatBytes(parts);
  const digest = await crypto.subtle.digest("SHA-256", bytes);
  return `sha256:${Array.from(new Uint8Array(digest), (byte) => byte.toString(16).padStart(2, "0")).join("")}`;
}

function canonicalString(value) {
  const bytes = textEncoder.encode(value);
  return concatBytes([writeInt(bytes.length), bytes]);
}

function writeInt(value) {
  const bytes = new Uint8Array(4);
  new DataView(bytes.buffer).setInt32(0, value, false);
  return bytes;
}

function concatBytes(parts) {
  const result = new Uint8Array(parts.reduce((total, part) => total + part.length, 0));
  let offset = 0;
  parts.forEach((part) => {
    result.set(part, offset);
    offset += part.length;
  });
  return result;
}

function createdMillis(data) {
  const timestamp = data?.createdAt;
  return timestamp && typeof timestamp.toMillis === "function" ? timestamp.toMillis() : Number.MAX_SAFE_INTEGER;
}

function stringOr(value, fallback) {
  return typeof value === "string" && value ? value : fallback;
}

function textElement(tag, className, value) {
  const element = document.createElement(tag);
  element.className = className;
  element.textContent = value;
  return element;
}

function setAuthLoading(loading) {
  elements.signIn.disabled = loading;
  elements.signIn.textContent = loading ? "Opening Google…" : "Sign in with Google";
}

function showSetup(html) {
  elements.setup.innerHTML = html;
  elements.setup.hidden = false;
  elements.status.hidden = true;
}

function showStatus(message, error = false) {
  elements.status.hidden = false;
  elements.status.classList.toggle("error", error);
  elements.status.textContent = message;
}
