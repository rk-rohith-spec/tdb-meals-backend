---
sessionId: session-261223-104232-dxej
---

# Requirements

### Overview & Goals
Build the vegetarian meal coupon ordering REST API described in `TDB.pdf` as a Java 17 / Spring Boot 3 application backed by H2. Deliver the four assessment problems as four separate, sequential feature branches and pull requests.

### Scope
- **In scope:** Centre-scoped meal type management; order creation and lookup; order search with filters and pagination; race-safe per-day meal limits; cancellation and daily collection reports; database migrations, automated tests, and run instructions.
- **Out of scope:** Authentication, online payment processing, deployment infrastructure, and features not required by the assessment.

### Cross-cutting Engineering Standards
- Keep the implementation within the selected Java 17, Spring Boot, Maven, and H2 stack. Prefer simple, well-supported solutions over speculative infrastructure or abstractions; record material trade-offs and assumptions in the relevant PR.
- Preserve the conventional layered package structure under `com.tdb.meals`: controllers handle HTTP concerns, services own business rules and transaction boundaries, repositories own persistence, and request/response DTOs remain separate from entities.
- Validate all external input at the API boundary and enforce critical invariants in service logic and database constraints. Return stable, useful error responses without exposing stack traces, SQL, credentials, or internal implementation details.
- Protect sensitive configuration and personal data: keep credentials out of source control, avoid logging phone numbers or other unnecessary personal data, and document that authentication is out of scope rather than implying the API is production-secured.
- Design database access for the stated workloads: use bounded page sizes, deterministic ordering, indexes aligned with actual filters, and avoid unnecessary per-row queries. Measure or test before adding caching or other complexity.
- Keep schema changes in new, immutable Flyway migrations. Use transactions and database-enforced atomic operations for state that must remain correct under concurrent requests.
- Add tests for core success paths, validation and failure cases, boundary conditions, and persistence behavior. Use H2 integration tests for database transactions, constraints, and concurrency; run the documented Maven verification before completing each feature.
- Maintain a Keep a Changelog-style `CHANGELOG.md`; user-facing PRs add entries under `Unreleased` and state their suggested SemVer impact in the PR template. Keep Maven and root `version.properties` on the same snapshot version during the assessment; on release, align both with a dated changelog heading and Git tag.
- Favor readable, small changes that fit the existing conventions; update API/run documentation when behavior or configuration changes, and review the complete feature diff before submission.

### Functional Requirements
1. Manage meal types for a centre, including name, price, active state, and optional daily limit. Create an order for a service date with pilgrim name and phone, collection dining hall, and one or more meal quantities. Calculate totals on the server, reject inactive meals and invalid input, and support lookup by order ID.
2. Search a centre’s orders by service date and status, with phone-number search and deterministic pagination suitable for a large order table.
3. Reject an order that exceeds a meal’s daily limit, including under simultaneous requests.
4. Allow cancellation; cancelled orders do not count in reports and release their reserved daily capacity. Provide a centre/date report with total collection and totals/counts by meal type.
5. Return errors using one consistent JSON structure.

### Acceptance & Assumptions
- Test the supplied arithmetic as `2 × 760 + 1 × 40 = 1,560`; the PDF text says `160`, which conflicts with the stated quantities and prices. Record this correction as an explicit assumption in the P1 PR.
- Persist the ordered unit price on each order line so later meal-price changes do not alter historical order/report totals. Use decimal monetary values with two-place precision (paisa), not floating point.
- Use the selected service date (`LocalDate`) for order filtering and reporting; interpret any instant-to-business-date conversion in `Asia/Kolkata`.
- Accept Indian mobile numbers in local ten-digit form or with the `+91` country code, allow common formatting separators, and normalize stored/search values to E.164 (`+91` plus ten digits). Reject other country codes and invalid mobile prefixes.
- Treat a phone filter as an exact match after applying the same normalization used for order creation.
- Report meal names from the order-line snapshot so renaming a meal does not rewrite historical reports. The daily collection amount is the expected value of placed orders, not payment settlement; use explicit `totalAmount` and `expectedCollectionAmount` API names while retaining the assessment route.
- Require `vegetarian: true` as an explicit centre declaration for meal types; it is an attestation, not ingredient verification.
- Map unmapped routes, unsupported methods, and unsupported media types to their standard `404`, `405`, and `415` statuses using the shared JSON error shape.

### Git & Submission Requirements
- Add the base project to `main` as the initial setup only. Implement P1–P4 in separate branches, each based on the latest `main`, and submit a separate PR using the PDF’s template.
- Review each full diff, leave at least one specific-line review comment, address it or explain why no change is needed, merge, and update local `main` before starting the next problem.
- Keep assumptions, trade-offs, changelog entries, suggested version impact, and test commands in each PR; document run/test commands and link all four PRs from the README.

# Technical Design

### Current Implementation
The repository currently contains only a three-line `README.md` and a Java-oriented `.gitignore`; there is no source code, build file, schema, or established application architecture. The README identifies the project as the TDB Vegetarian Meal Coupon Pre-order Service.

### Key Decisions
- Establish a layered Spring Boot service: REST controllers and DTOs, service-layer business rules/transactions, Spring Data JPA repositories, and H2. Use Java 17, Maven, Jakarta Bean Validation, Flyway, Springdoc OpenAPI, and JUnit 5 / Mockito as listed in the supplied stack guidance.
- Keep daily capacity in a unique centre/meal/service-date usage row. In the order transaction, ensure the row exists and perform a conditional atomic update only when `reservedQuantity + requestedQuantity <= limitQuantity`; persist order and lines in that same transaction. Cancellation atomically decrements usage only when changing an order from active to cancelled.
- Use deterministic order sorting (`createdAt`, then `id`) for page results, with database indexes aligned to centre/date/status and centre/phone filters.
- Store order-line unit-price snapshots and aggregate report values using decimal arithmetic. Use Flyway migrations as the source of truth for schema and indexes.

### Proposed APIs & Data Contracts
- `GET/POST /api/centres/{centreId}/meal-types` and `PUT /api/centres/{centreId}/meal-types/{mealTypeId}` for meal type management.
- `POST /api/orders` and `GET /api/orders/{orderId}` for order placement and lookup.
- `GET /api/centres/{centreId}/orders?date=&status=&phone=&page=&size=` for filtered, paginated search.
- `POST /api/orders/{orderId}/cancel` and `GET /api/centres/{centreId}/reports/daily-collection?date=` for cancellation and expected-collection reporting (`expectedCollectionAmount` values).
- Model meal type, order, order line (quantity and price snapshot), and daily meal usage. Validate request DTOs at the HTTP boundary; map validation, not-found, inactive-meal, and capacity failures through one `@RestControllerAdvice` JSON error format.

### Architecture Diagram
```mermaid
graph LR
A[REST clients] --> B[Controllers and validation]
B --> C[Order and meal services]
C --> D[Spring Data repositories]
D --> E[(H2)]
F[Flyway migrations] --> E
C --> G[Capacity reservation]
G --> D
```

### Planned File Structure
- `pom.xml`, root `version.properties`, `src/main/resources/application.yml`, `src/main/resources/db/migration/` — build and version metadata, database configuration, and versioned schema/index migrations.
- `src/main/java/com/tdb/meals/` — controller, DTO, service, repository, entity, and common error handling packages.
- `src/test/java/com/tdb/meals/` — unit and Spring integration tests.
- `README.md` — setup, configuration, run/test commands, and links to the four PRs.

### Risks & Assumptions
- The exact centre and dining-hall master-data model is unspecified; use centre identifiers and the supplied collection-hall value without adding unrelated management workflows.
- A daily usage row’s limit is established for its centre/meal/date. Document the behavior if meal limits are edited after reservations have begun.
- Use a local file-backed H2 database by default and keep generated database files out of version control. H2 is the assessment/local-development database; reassess the database choice before a multi-instance production deployment.

# Testing

### Validation Approach
- Run Maven unit and Spring integration tests, apply Flyway migrations against H2, and verify request/response behavior at the API boundary.
- Cover each feature in its corresponding PR; keep the P3 concurrency test against H2 so it verifies the chosen atomic-update behavior.

### Key Scenarios
- P1: create/manage active and inactive meals; create and retrieve an order; verify server `totalAmount`, validation, inactive-meal rejection, and the shared JSON error shape.
- P2: combine centre/date/status/phone filters; verify exact phone matches, deterministic ordering, and adjacent pages without duplicate or missing records on a fixed dataset.
- P3: with a limit of five, submit 20 simultaneous one-unit orders and assert exactly five succeed; also verify the specified four-plus-two rejection and four-plus-one success cases.
- P4: cancel an order once, reject or safely ignore repeat cancellation, confirm capacity is available again, exclude the cancelled order from expected-collection totals/counts, preserve meal-name snapshots, and verify meal subtotals sum to the report total.
- Verify local and `+91` formatted Indian mobile inputs normalize identically; reject invalid numbers in both order creation and search. Confirm routing/media errors return shared JSON with `404`, `405`, and `415` statuses.
- Verify a service-date order associated with `00:15` IST is included in that date’s report and money totals remain exact to two decimal places.

# Delivery Steps

### ✓ Step 1: Create the Spring Boot and H2 baseline
The repository has a runnable Java 17 Spring Boot 3 foundation with H2 migrations and documented commands.
- Add `pom.xml` with Maven dependencies for Spring Web, Spring Data JPA, Bean Validation, Flyway, H2, Springdoc, and JUnit 5 / Mockito.
- Add application configuration using a local H2 database and an initial Flyway migration; include a basic application-context/build test.
- Update `README.md` with prerequisites, run/test commands, and placeholders for the four PR links.
- Commit this initial project setup to `main`; reserve all feature work for the four required PRs.

### ✓ Step 2: Implement P1 meal types and order placement
The first feature PR supports meal management, validated order creation, retrieval, and consistent JSON errors.
- On a branch from `main`, add meal type, order, and order-line entities, repositories, DTO validation, services, and REST endpoints.
- Calculate totals server-side and retain each purchased unit price on its order line; reject inactive meal types and invalid requests.
- Add a centralized `@RestControllerAdvice` error contract and tests for successful orders, retrieval, validation, and inactive meals.
- Use the PR template, document the `1,560` arithmetic assumption and P1 changelog entry, state the suggested version impact, review/address a line comment, merge, then update `main`.

### ✓ Step 3: Implement P2 indexed order search and pagination
The second feature PR provides centre-scoped order filtering with deterministic pages and supporting indexes.
- Add the search endpoint for centre, service date, status, and exact normalized phone filters, with page and size parameters.
- Implement repository filtering and deterministic `createdAt`/`id` ordering; add Flyway indexes for common centre/date/status and centre/phone searches.
- Add integration tests for each filter and adjacent pages without duplicates or gaps on a fixed dataset.
- Submit and review this as its own PR, address a specific-line comment, merge, and update `main`.

### ✓ Step 4: Implement P3 atomic daily capacity reservations
The third feature PR enforces per-centre, per-meal, per-date limits under concurrent order placement.
- Add a daily usage table with a unique centre/meal/service-date key and a migration for its constraints/indexes.
- In the order transaction, create or locate the usage row and conditionally increment reserved quantity only when capacity remains; roll back the order if reservation fails.
- Add H2 integration tests for the four-plus-two rejection, four-plus-one success, and 20 concurrent requests with exactly five successes at a limit of five.
- Submit and review the standalone P3 PR, address a specific-line comment, merge, and update `main`.

### * Step 5: Implement P4 cancellation, collection reporting, and submission docs
The fourth feature PR releases capacity on cancellation and returns an accurate daily report, completing the assessment checklist.
- Add transactional cancellation that changes status once and decrements the matching daily usage; ensure repeated cancellation cannot free capacity twice.
- Add the centre/date report grouped by meal type with non-cancelled order totals and counts, using saved unit prices and decimal arithmetic.
- Add tests for cancellation/report exclusion, released capacity, subtotal reconciliation, historical meal-name snapshots, and `Asia/Kolkata` service-date handling; update the README with expected-collection semantics, phone-number rules, final run/test instructions, and all four PR links.
- Submit and review the standalone P4 PR, address a specific-line comment, merge, and run the complete test suite.