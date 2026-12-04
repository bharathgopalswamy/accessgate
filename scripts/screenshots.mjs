// Walks through AccessGate as the demo users and saves screenshots to docs/screenshots.
// Fails if the page logs a JavaScript error. Run against a started app: node scripts/screenshots.mjs
import { chromium } from "playwright";

const BASE = process.env.BASE_URL || "http://localhost:8080";
const OUT = "docs/screenshots";
const errors = [];

const browser = await chromium.launch();
const page = await browser.newPage({ viewport: { width: 1280, height: 860 } });
page.on("pageerror", (e) => errors.push(`pageerror: ${e.message}`));
// The browser logs every 4xx response. A 409 or 422 is the app correctly refusing a bad request,
// which the walkthrough triggers on purpose; anything else (401, 404, 500, script errors) fails the check.
const expected = /status of (409|422)/;
page.on("console", (m) => {
  if (m.type() === "error" && !expected.test(m.text())) errors.push(`console: ${m.text()}`);
});

async function shot(name, fullPage = true) {
  await page.waitForTimeout(400);
  await page.screenshot({ path: `${OUT}/${name}.png`, fullPage });
  console.log(`saved ${name}.png`);
}

async function signIn(user) {
  await page.goto(BASE);
  if (await page.locator("#sign-out").isVisible()) await page.click("#sign-out");
  await page.selectOption("#username", user);
  await page.fill("#password", "demo1234");
  await page.click("#sign-in-form button[type=submit]");
  await page.waitForSelector("#app:not([hidden])");
}

async function tab(name) {
  await page.click(`[role=tab][data-tab=${name}]`);
}

function inDays(n) {
  const d = new Date(Date.now() + n * 86400000);
  return d.toISOString().slice(0, 10);
}

// 1. Sign in
await page.goto(BASE);
await shot("01-sign-in", false);

// 2. An employee's own access and requests
await signIn("avery");
await shot("02-my-access");

// 3. Asking for conflicting access is blocked with the reason
await tab("request");
await page.selectOption("#entitlement", "3"); // Approve claim payouts (Avery can already edit claims)
await page.fill("#justification", "Covering approvals while the team lead is away.");
await page.fill("#end-date", inDays(14));
await page.click("#request-form button[type=submit]");
await page.waitForSelector("#request-error:not(:empty)");
await shot("03-sod-conflict-blocked");

// 4. A valid request
await page.selectOption("#entitlement", "10"); // Export report data
await page.fill("#justification", "Quarterly claims volume report for the operations meeting.");
await page.fill("#end-date", inDays(60));
await page.click("#request-form button[type=submit]");
await page.waitForSelector("#flash:not([hidden])");

// 5. The manager's approval queue
await signIn("morgan");
await tab("approvals");
await shot("04-approvals");
await page.locator("article.card", { hasText: "Avery Clarke wants Reporting Portal: Export report data" }).getByRole("button", { name: "Approve" }).click();
await page.waitForSelector("#flash:not([hidden])");

// 6. The auditor starts an access review and sees reports and the audit trail
await signIn("casey");
await tab("audit");
await page.fill("#review-name", "Q4 2026 access review");
await page.click("#review-form button[type=submit]");
await page.waitForSelector("#flash:not([hidden])");
await shot("05-audit");

// 7. The manager reviews their team's access
await signIn("morgan");
await tab("reviews");
await shot("06-access-review");

// 8. Phone width
await page.setViewportSize({ width: 390, height: 844 });
await tab("approvals");
await shot("07-mobile", false);

await browser.close();

if (errors.length) {
  console.error("JavaScript errors:\n" + errors.join("\n"));
  process.exit(1);
}
console.log("No JavaScript errors.");
