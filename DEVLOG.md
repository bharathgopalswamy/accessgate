# Development log

## 2026-12-04: v0.1

**Goal:** a complete, tested access request and review system in Java, the stack that was missing from my portfolio, built around a problem auditors ask every organization about.

### What changed

| Area | Change |
|---|---|
| Rules | Request validation (risk-based end dates, reasons, duplicates), segregation-of-duties checks, approval steps, reviewer selection, expiry: all pure Java |
| Database | Flyway migrations: schema with partial unique indexes, check constraints and an append-only audit trigger; fictional demo company |
| API | Requests, approvals, rejections, cancellations, grants, access reviews, audit trail, CSV reports, on-demand expiry; RFC 9457 errors |
| Security | Stateless HTTP Basic with bcrypt users from the database; auditor-only endpoints with `@PreAuthorize` |
| Jobs | Nightly expiry of temporary access |
| UI | Plain HTML/CSS/JS: sign in, my access, request, approvals, reviews, audit |
| Delivery | Dockerfile, docker compose, GitHub Actions (tests on PostgreSQL, Docker build, UI walkthrough with screenshots) |

### Concepts, simply

- **Segregation of duties (SoD):** don't let one person complete a risky process alone. If you can both create a payment and approve it, nobody checks your work.
- **Least privilege and time-bound access:** give people only what they need, for as long as they need it. High-risk access here can't last more than 90 days.
- **Access review (recertification):** every so often, managers confirm each person still needs their access. Auditors use the result as evidence.
- **Append-only audit trail:** history you can't edit. Here the database refuses `UPDATE` and `DELETE` on the audit table.
- **Partial unique index:** a uniqueness rule that applies only to some rows, for example "one *active* grant per person and access", while old revoked grants stay on record.

### Verified

- 40 tests passing in GitHub Actions against PostgreSQL 16 (20 rule tests, 2 CSV tests, 18 API tests).
- Docker image builds.
- CI walkthrough of the real app as avery, morgan and casey with no JavaScript errors (screenshots in `docs/screenshots`).
- Migrations also checked by hand on a local PostgreSQL 16, including the append-only trigger.

### Found and fixed during the build

- The nightly job originally called the transactional method from inside the same class, which skips Spring's transaction proxy; moved the schedule into its own `ExpiryJob` class.
- The UI walkthrough caught requests still being sent after sign-out (they went out without credentials and got 401s); the client now stops instead.

### Interview questions to practise

1. Why check segregation of duties against pending requests as well as current access?
2. Why is the conflict check repeated at the final approval?
3. What happens if the requester's manager also owns the system? Is one approval enough, and how would you argue for or against it?
4. How does the database stop the audit trail from being edited, and why do that in the database as well as the code?
5. Why is the nightly job in a separate class from the service it calls?
6. What would you change to connect AccessGate to a real system such as Active Directory or Salesforce?
