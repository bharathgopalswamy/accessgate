// AccessGate web client: plain JavaScript, no build step. All text is inserted with textContent.
"use strict";

const state = { auth: sessionStorage.getItem("auth"), me: null, catalog: [] };
const $ = (sel) => document.querySelector(sel);

// ---------- helpers ----------

function h(tag, attrs = {}, ...children) {
  const el = document.createElement(tag);
  for (const [k, v] of Object.entries(attrs)) {
    if (v == null || v === false) continue;
    if (k.startsWith("on")) el.addEventListener(k.slice(2), v);
    else if (k === "class") el.className = v;
    else el.setAttribute(k, v === true ? "" : v);
  }
  for (const c of children.flat()) {
    if (c == null || c === false) continue;
    el.append(c instanceof Node ? c : document.createTextNode(String(c)));
  }
  return el;
}

const label = (s) => (s || "").toLowerCase().replaceAll("_", " ");
const badge = (s) => h("span", { class: `badge ${s}` }, label(s));
const date = (iso) => (iso ? new Date(iso).toLocaleDateString("en-CA") : "");
const name = (p) => (p ? p.displayName : "");
const access = (e) => `${e.systemName}: ${e.name}`;

async function api(path, { method = "GET", body } = {}) {
  // Loads still running after sign-out stop here instead of calling the API without credentials.
  if (!state.auth) throw new Error("Not signed in.");
  const res = await fetch(path, {
    method,
    headers: { Authorization: `Basic ${state.auth}`, ...(body ? { "Content-Type": "application/json" } : {}) },
    body: body ? JSON.stringify(body) : undefined,
  });
  if (res.status === 401) {
    signOut();
    throw new Error("Your session ended. Sign in again.");
  }
  if (!res.ok) {
    let problem = {};
    try { problem = await res.json(); } catch { /* not JSON */ }
    const err = new Error(problem.detail || `Request failed (${res.status})`);
    err.problems = problem.problems || [];
    throw err;
  }
  const type = res.headers.get("Content-Type") || "";
  return type.includes("json") ? res.json() : res.text();
}

function showError(target, err) {
  target.replaceChildren(h("p", {}, err.message), err.problems?.length ? h("ul", {}, err.problems.map((p) => h("li", {}, p))) : null);
}

function flash(message) {
  const el = $("#flash");
  el.textContent = message;
  el.hidden = false;
  clearTimeout(flash.timer);
  flash.timer = setTimeout(() => (el.hidden = true), 6000);
}

function table(headers, rows, empty) {
  if (!rows.length) return h("p", { class: "empty" }, empty);
  return h("div", { class: "table-scroll" },
    h("table", {},
      h("thead", {}, h("tr", {}, headers.map((t) => h("th", { scope: "col" }, t)))),
      h("tbody", {}, rows.map((cells) => h("tr", {}, cells.map((c) => h("td", {}, c)))))));
}

// ---------- sign in / out ----------

async function signIn(username, password) {
  state.auth = btoa(`${username}:${password}`);
  try {
    state.me = await api("/api/me");
  } catch (e) {
    state.auth = null;
    throw new Error("Wrong username or password.");
  }
  sessionStorage.setItem("auth", state.auth);
  await start();
}

function signOut() {
  state.auth = null;
  state.me = null;
  sessionStorage.removeItem("auth");
  $("#app").hidden = true;
  $("#who").hidden = true;
  $("#sign-in").hidden = false;
}

async function start() {
  state.me = state.me || (await api("/api/me"));
  const me = state.me;
  $("#who-name").textContent = `${me.displayName}, ${me.jobTitle}`;
  $("#who").hidden = false;
  $("#sign-in").hidden = true;
  $("#app").hidden = false;
  $("#audit-tab").hidden = me.role !== "AUDITOR";
  state.catalog = await api("/api/catalog");
  fillCatalog();
  await refresh();
}

// ---------- tabs ----------

function selectTab(tab) {
  document.querySelectorAll("[role=tab]").forEach((b) => b.setAttribute("aria-selected", String(b.dataset.tab === tab)));
  document.querySelectorAll("[data-panel]").forEach((p) => (p.hidden = p.dataset.panel !== tab));
}

async function refresh() {
  const jobs = [loadAccess(), loadApprovals(), loadReviewItems()];
  if (state.me.role === "AUDITOR") jobs.push(loadAudit());
  await Promise.all(jobs);
}

// ---------- my access ----------

async function loadAccess() {
  const [grants, requests] = await Promise.all([api("/api/grants/mine"), api("/api/requests/mine")]);
  $("#grants").replaceChildren(table(
    ["Access", "Risk", "Since", "Until"],
    grants.map((g) => [access(g.entitlement), badge(g.entitlement.riskLevel), date(g.grantedAt), g.endDate || "No end date"]),
    "You have no access yet."));
  $("#my-requests").replaceChildren(table(
    ["Access", "Status", "Waiting for", "Requested", "Note", ""],
    requests.map((r) => [
      access(r.entitlement), badge(r.status), name(r.waitingFor), date(r.createdAt), r.closeComment || "",
      r.status.startsWith("PENDING")
        ? h("button", { type: "button", onclick: () => cancel(r.id) }, "Cancel")
        : "",
    ]),
    "You haven't requested any access."));
}

async function cancel(id) {
  try {
    await api(`/api/requests/${id}/cancel`, { method: "POST" });
    flash("Request cancelled.");
    await refresh();
  } catch (e) { flash(e.message); }
}

// ---------- request access ----------

function fillCatalog() {
  const select = $("#entitlement");
  const bySystem = Map.groupBy ? Map.groupBy(state.catalog, (e) => e.systemName) : groupBy(state.catalog);
  select.replaceChildren(...[...bySystem].map(([system, items]) =>
    h("optgroup", { label: system }, items.map((e) => h("option", { value: e.id }, `${e.name} (${label(e.riskLevel)} risk)`)))));
  showEntitlementHelp();
}

function groupBy(list) {
  const m = new Map();
  for (const e of list) m.set(e.systemName, [...(m.get(e.systemName) || []), e]);
  return m;
}

function showEntitlementHelp() {
  const e = state.catalog.find((x) => String(x.id) === $("#entitlement").value);
  $("#entitlement-help").textContent = e
    ? `${e.description}. Owner: ${e.systemOwner.displayName}.${e.riskLevel === "HIGH" ? " High risk: an end date within 90 days is required." : ""}`
    : "";
}

async function submitRequest(ev) {
  ev.preventDefault();
  const errorBox = $("#request-error");
  errorBox.replaceChildren();
  try {
    const r = await api("/api/requests", {
      method: "POST",
      body: {
        entitlementId: Number($("#entitlement").value),
        justification: $("#justification").value,
        endDate: $("#end-date").value || null,
      },
    });
    $("#request-form").reset();
    showEntitlementHelp();
    flash(`Request sent. Waiting for ${name(r.waitingFor) || "approval"}.`);
    selectTab("access");
    await refresh();
  } catch (e) { showError(errorBox, e); }
}

// ---------- approvals ----------

async function loadApprovals() {
  const items = await api("/api/approvals");
  $("#approvals-count").textContent = items.length || "";
  $("#approvals").replaceChildren(items.length ? "" : h("p", { class: "empty" }, "Nothing is waiting for you."),
    ...items.map(approvalCard));
}

function approvalCard(r) {
  const comment = h("textarea", { rows: 2, maxlength: 500, placeholder: "Comment (required to reject)" });
  const error = h("div", { class: "error", role: "alert" });
  const step = r.status === "PENDING_MANAGER" ? "as their manager" : "as the system owner";
  const act = async (verb) => {
    error.replaceChildren();
    try {
      const res = await api(`/api/requests/${r.id}/${verb}`, { method: "POST", body: { comment: comment.value } });
      flash(verb === "reject" ? "Request rejected." : res.status === "APPROVED" ? "Approved. Access granted." : `Approved. Now waiting for ${name(res.waitingFor)}.`);
      await refresh();
    } catch (e) { showError(error, e); }
  };
  return h("article", { class: "card" },
    h("h3", {}, `${r.requester.displayName} wants ${access(r.entitlement)}`),
    h("p", { class: "meta" }, badge(r.entitlement.riskLevel), ` ${r.requester.jobTitle}. Until ${r.endDate || "no end date"}. You decide ${step}.`),
    h("p", { class: "reason" }, `"${r.justification}"`),
    comment,
    h("div", { class: "decision" },
      h("button", { type: "button", class: "primary", onclick: () => act("approve") }, "Approve"),
      h("button", { type: "button", class: "danger", onclick: () => act("reject") }, "Reject")),
    error);
}

// ---------- reviews ----------

async function loadReviewItems() {
  const items = await api("/api/reviews/items");
  const open = items.filter((i) => !i.decision).length;
  $("#reviews-count").textContent = open || "";
  $("#review-items").replaceChildren(items.length ? "" : h("p", { class: "empty" }, "No access is waiting for your review."),
    ...items.map(reviewCard));
}

function reviewCard(i) {
  const g = i.grant;
  const comment = h("textarea", { rows: 2, maxlength: 500, placeholder: "Comment (required to remove)" });
  const error = h("div", { class: "error", role: "alert" });
  const decide = async (decision) => {
    error.replaceChildren();
    try {
      await api(`/api/reviews/items/${i.id}`, { method: "POST", body: { decision, comment: comment.value } });
      flash(decision === "KEEP" ? "Marked keep." : "Marked remove. It is taken away when the review closes.");
      await refresh();
    } catch (e) { showError(error, e); }
  };
  return h("article", { class: "card" },
    h("h3", {}, `${g.holder.displayName}: ${access(g.entitlement)}`),
    h("p", { class: "meta" }, badge(g.entitlement.riskLevel), ` ${g.holder.jobTitle}. Since ${date(g.grantedAt)}${g.endDate ? `, until ${g.endDate}` : ""}. Review: ${i.campaignName}.`),
    i.decision ? h("p", {}, "Your decision: ", badge(i.decision), i.comment ? ` "${i.comment}"` : "") : null,
    comment,
    h("div", { class: "decision" },
      h("button", { type: "button", onclick: () => decide("KEEP") }, "Keep"),
      h("button", { type: "button", class: "danger", onclick: () => decide("REVOKE") }, "Remove")),
    error);
}

// ---------- audit ----------

async function loadAudit() {
  const [campaigns, violations, events] = await Promise.all([
    api("/api/reviews"), api("/api/reports/sod-violations"), api("/api/audit")]);
  $("#campaigns").replaceChildren(table(
    ["Review", "Started", "Grants", "Kept", "Removed", "Not reviewed", ""],
    campaigns.map((c) => [c.name, date(c.startedAt), c.items, c.kept, c.revoked, c.undecided,
      c.closedAt ? `Closed ${date(c.closedAt)}` : h("button", { type: "button", onclick: () => closeReview(c) }, "Close review")]),
    "No reviews yet."));
  $("#violations").replaceChildren(table(
    ["Person", "Access", "Conflicts with", "Why it matters"],
    violations.map((v) => [v.holder.displayName, v.entitlementA, v.entitlementB, v.reason]),
    "Nobody holds conflicting access."));
  $("#audit").replaceChildren(table(
    ["When", "Who", "What", "Details"],
    events.map((e) => [new Date(e.occurredAt).toLocaleString("en-CA"), e.actor ? e.actor.displayName : "System", label(e.action), e.details]),
    "No events yet."));
}

async function closeReview(c) {
  if (!confirm(`Close "${c.name}"? Access marked remove will be taken away now.`)) return;
  try {
    const s = await api(`/api/reviews/${c.id}/close`, { method: "POST" });
    flash(`Review closed: ${s.kept} kept, ${s.revoked} removed, ${s.undecided} not reviewed.`);
    await refresh();
  } catch (e) { flash(e.message); }
}

async function download(path) {
  if (!state.auth) return;
  const res = await fetch(path, { headers: { Authorization: `Basic ${state.auth}` } });
  if (!res.ok) return flash(`Download failed (${res.status}).`);
  const url = URL.createObjectURL(await res.blob());
  const a = h("a", { href: url, download: path.split("/").pop() });
  document.body.append(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(url);
}

// ---------- wiring ----------

$("#sign-in-form").addEventListener("submit", async (ev) => {
  ev.preventDefault();
  $("#sign-in-error").textContent = "";
  try { await signIn($("#username").value, $("#password").value); }
  catch (e) { $("#sign-in-error").textContent = e.message; }
});
$("#sign-out").addEventListener("click", signOut);
document.querySelectorAll("[role=tab]").forEach((b) => b.addEventListener("click", () => selectTab(b.dataset.tab)));
$("#entitlement").addEventListener("change", showEntitlementHelp);
$("#request-form").addEventListener("submit", submitRequest);
$("#review-form").addEventListener("submit", async (ev) => {
  ev.preventDefault();
  try {
    const c = await api("/api/reviews", { method: "POST", body: { name: $("#review-name").value } });
    $("#review-form").reset();
    flash(`Review started: ${c.items} grants sent to reviewers.`);
    await refresh();
  } catch (e) { flash(e.problems?.[0] || e.message); }
});
document.querySelectorAll("[data-download]").forEach((b) => b.addEventListener("click", () => download(b.dataset.download)));
$("#expire-now").addEventListener("click", async () => {
  try {
    const r = await api("/api/admin/expire-now", { method: "POST" });
    flash(`${r.expired} expired grant(s) removed.`);
    await refresh();
  } catch (e) { flash(e.message); }
});

if (state.auth) start().catch(signOut);
