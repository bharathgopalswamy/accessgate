# AccessGate architecture

## Overview

```mermaid
flowchart LR
    B[Browser<br/>static HTML/CSS/JS] -->|HTTP Basic, JSON| C[REST controllers<br/>web]
    C --> S[Services<br/>transactions, audit]
    S --> R[Business rules<br/>rules: plain Java]
    S --> J[Spring Data JPA<br/>repo]
    J --> P[(PostgreSQL<br/>Flyway migrations)]
    X[Nightly expiry job<br/>@Scheduled] --> S
```

| Package | Responsibility |
|---|---|
| `rules` | Every business rule as a pure function: request validation, segregation-of-duties checks, who may approve at each step, reviewer selection, expiry. No Spring, no database, so it is unit-tested in milliseconds. |
| `service` | Use cases (submit, approve, reject, cancel, expire, review, report). Loads data, calls the rules, saves changes and writes the audit event **in the same transaction**. |
| `domain`, `repo` | JPA entities and Spring Data repositories. |
| `web` | REST controllers, request bodies and the error handler (RFC 9457 problem responses). |
| `security` | Stateless HTTP Basic against the `app_user` table (bcrypt); `@PreAuthorize` on auditor endpoints. |

## Data model

```mermaid
erDiagram
    APP_USER ||--o{ APP_USER : manages
    APP_USER ||--o{ APP_SYSTEM : owns
    APP_SYSTEM ||--|{ ENTITLEMENT : offers
    ENTITLEMENT ||--o{ SOD_RULE : "conflicts (pair)"
    APP_USER ||--o{ ACCESS_REQUEST : requests
    ENTITLEMENT ||--o{ ACCESS_REQUEST : "for"
    ACCESS_REQUEST ||--o| ACCESS_GRANT : "results in"
    APP_USER ||--o{ ACCESS_GRANT : holds
    REVIEW_CAMPAIGN ||--|{ REVIEW_ITEM : contains
    ACCESS_GRANT ||--o{ REVIEW_ITEM : "reviewed in"
    APP_USER ||--o{ AUDIT_EVENT : "acted (null = system)"
```

## Request lifecycle

```mermaid
stateDiagram-v2
    [*] --> PENDING_MANAGER: requester has a manager
    [*] --> PENDING_OWNER: no manager
    PENDING_MANAGER --> PENDING_OWNER: manager approves
    PENDING_MANAGER --> APPROVED: manager approves and also owns the system
    PENDING_OWNER --> APPROVED: owner approves (SoD re-checked, grant created)
    PENDING_MANAGER --> REJECTED: manager rejects (reason required)
    PENDING_OWNER --> REJECTED: owner rejects (reason required)
    PENDING_MANAGER --> CANCELLED: requester cancels
    PENDING_OWNER --> CANCELLED: requester cancels
```

A grant created on approval keeps the request's end date. The nightly job revokes it the day after that date; an access review can revoke it earlier. Revoked grants are kept, with the time and reason.

## Key decisions

1. **Rules are plain Java, separate from Spring.** The decisions an auditor cares about (who may approve, what conflicts) live in one small package with no framework code, so they can be read, tested and changed safely.
2. **Segregation of duties is checked twice.** At submission, against current access *and* pending requests (otherwise two requests submitted together could each pass). Again at the final approval, because other access may have been granted in between.
3. **The database enforces what must never break.** Partial unique indexes allow only one active grant and one pending request per person and entitlement; check constraints guard statuses and risk levels; a trigger makes `audit_event` append-only. A bug in the application can't silently break these.
4. **Approving is a relationship, not a role.** Whoever is the requester's manager or the system's owner decides at that step. Roles (`EMPLOYEE`, `MANAGER`, `AUDITOR`) only control which screens and reports someone sees.
5. **The audit event is written in the same transaction as the change.** If either fails, both roll back, so the trail can't miss or invent an action. `AuditService.record` requires an existing transaction (`Propagation.MANDATORY`) to make that impossible to get wrong.
6. **One injected `Clock`.** "Today" means the same thing in validation, expiry and timestamps (America/Halifax), and tests can rely on it.
7. **No open-session-in-view.** Services return view records built inside the transaction, so the web layer never triggers lazy loading.
8. **Stateless HTTP Basic, no sessions or cookies.** Simple to test and to call from scripts; CSRF protection isn't needed without cookies. A real deployment would put single sign-on in front.
9. **UI without a build step.** Plain HTML, CSS and JavaScript served by Spring Boot keep the project focused on the backend; all text is inserted with `textContent`, so data can't inject HTML.

## Testing strategy

- **Rules:** fast unit tests for every rule and edge case.
- **API:** `@SpringBootTest` + MockMvc against PostgreSQL with the demo data; each test runs in a transaction that is rolled back.
- **UI:** CI starts the packaged app and a Playwright script clicks through the main journeys as different users, failing on JavaScript errors and capturing the README screenshots.
