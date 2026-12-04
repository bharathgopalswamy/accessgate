# AccessGate

**Access requests, approvals and access reviews for business systems.** Employees ask for access to the systems they need, their manager and the system's owner approve it, risky combinations are blocked before they happen, temporary access removes itself, and auditors run periodic access reviews with a full audit trail.

Banks, insurers, hospitals, universities and government teams all have to answer the same audit questions: *who has access to what, who approved it, and is it still needed?* Many still answer them with spreadsheets and email. AccessGate is a small, complete version of the system that answers them properly.

> Portfolio project with a fictional company and fictional people. Not a production identity system.

![Approvals waiting for a manager](docs/screenshots/04-approvals.png)

## What it does

| Area | Details |
|---|---|
| **Request access** | Pick a permission (for example *Payments: Approve payments*), give a business reason and an end date. High-risk access must end within 90 days; anything else within a year. Every problem is reported at once. |
| **Two-step approval** | The requester's manager approves first, then the system's owner. Nobody can approve their own request, and only the right person can act at each step (enforced on the server). If the manager also owns the system, one approval is enough and the audit trail says so. |
| **Segregation of duties** | Rules such as *create payments* vs *approve payments* block a request that would give one person both halves, checked against access they hold **and** requests still pending, and checked again at the final approval. |
| **Temporary access** | A nightly job removes access the day after its end date and records it. Auditors can also run it on demand. |
| **Access reviews** | An auditor starts a review of all active access. Each grant goes to the holder's manager (or the system owner, never the holder). Reviewers mark *keep* or *remove* (with a reason); closing the review removes what was marked. |
| **Audit trail and reports** | Every request, decision, grant, expiry and review decision is recorded. The audit table is append-only: PostgreSQL itself refuses updates and deletes. Auditors can download active access and the audit trail as CSV (protected against spreadsheet formula injection) and see anyone holding conflicting access. |

## Screenshots

Taken automatically by CI from the running app (see [Testing](#testing)).

| Conflicting access is blocked, with the reason | Auditor: reviews, reports and audit trail |
|---|---|
| ![Request blocked because it conflicts with existing access](docs/screenshots/03-sod-conflict-blocked.png) | ![Audit tab with access reviews, reports and the audit trail](docs/screenshots/05-audit.png) |

| An employee's access and requests | Phone width |
|---|---|
| ![My access](docs/screenshots/02-my-access.png) | ![Approvals on a phone](docs/screenshots/07-mobile.png) |

## Run it

**With Docker (one command):**

```bash
docker compose up --build
```

Open http://localhost:8080 and sign in as any demo user. Every demo password is `demo1234`.

| User | Who they are | Try |
|---|---|---|
| `avery` | Claims Analyst, reports to Morgan | Request access; see a conflict blocked |
| `jordan` | Accounts Payable Clerk, reports to Morgan | Has temporary payments access |
| `morgan` | Operations Manager; owns the Reporting Portal | Approve team requests; review their access |
| `sam` | Finance Systems Owner (Payments, HR Records) | Second-step approvals |
| `riley` | Claims Systems Lead (Claims Management) | Second-step approvals |
| `casey` | Internal Auditor | Start and close access reviews, reports, audit trail |

**Without Docker:** Java 21, Maven and a PostgreSQL database named `accessgate` (user and password `accessgate`, or set `DB_URL`, `DB_USER`, `DB_PASSWORD`):

```bash
docker compose up -d db   # or use your own PostgreSQL
mvn spring-boot:run
```

API documentation (OpenAPI / Swagger UI): http://localhost:8080/swagger-ui.html

## API

All endpoints use HTTP Basic authentication. Errors are [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) problem responses with a `problems` list.

| Method and path | Who | What |
|---|---|---|
| `GET /api/me` | anyone | The signed-in person, their manager and the systems they own |
| `GET /api/catalog`, `GET /api/sod-rules` | anyone | Requestable access and the conflict rules |
| `POST /api/requests` | anyone | Request access: `{entitlementId, justification, endDate}` |
| `GET /api/requests/mine`, `GET /api/grants/mine` | anyone | Own requests and current access |
| `GET /api/approvals` | anyone | Requests waiting for the signed-in person |
| `POST /api/requests/{id}/approve` · `/reject` · `/cancel` | manager / owner / requester | Decide or cancel (reject needs a reason) |
| `GET /api/reviews/items`, `POST /api/reviews/items/{id}` | reviewer | Review items and keep / remove decisions |
| `GET` / `POST /api/reviews`, `POST /api/reviews/{id}/close` | auditor | List, start and close access reviews |
| `GET /api/audit`, `GET /api/audit/{type}/{id}` | auditor | Audit trail, overall or for one record |
| `GET /api/reports/active-access.csv` · `/audit.csv` · `/sod-violations` | auditor | Reports |
| `POST /api/admin/expire-now` | auditor | Remove expired access now |

Response codes: `403` not your decision, `409` segregation-of-duties conflict, `422` breaks a rule (each problem listed), `404` no such record.

## Testing

```bash
mvn verify   # needs the PostgreSQL database above
```

40 automated tests:

- **Business rules (plain JUnit, no Spring):** request validation (risk-based end dates, reasons, duplicates), segregation-of-duties conflicts in both directions and across pending requests, who may approve at each step, self-approval, the manager-is-owner case, reviewer selection, expiry dates, CSV escaping.
- **API end to end (Spring Boot + PostgreSQL, demo data):** sign-in, the full two-step flow and its audit trail, wrong approver and self-approval refused, conflicts blocked, every validation problem listed, rejection needs a reason, cancel rules, approvals inbox, auditor-only endpoints, CSV report, nightly expiry, a full access review that removes access, holders never reviewing themselves, and the database refusing to change the audit trail.

GitHub Actions runs on every push and pull request: the tests against a PostgreSQL service, a Docker image build, and a UI check that starts the real app, clicks through it as the demo users in a headless browser, fails on any JavaScript error and commits fresh screenshots.

## Tech

Java 21 · Spring Boot 3 (Web, Data JPA, Security, Validation) · PostgreSQL 16 · Flyway · springdoc-openapi · JUnit 5 · Docker · GitHub Actions · plain HTML, CSS and JavaScript for the UI (no build step).

More detail: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) · [DEVLOG.md](DEVLOG.md)

## How this was built

I set the requirements and scope, reviewed every change, and can explain each design decision. The code was written with AI pair-programming (Claude Code), and every commit says so.

## Limits (v0.1)

- Access is recorded here; it is not pushed to the real systems (no provisioning connectors).
- Users, systems and rules come from database migrations; there is no admin screen to edit them yet.
- HTTP Basic sign-in suits a demo; a real deployment would use the organization's single sign-on (SAML or OpenID Connect).
