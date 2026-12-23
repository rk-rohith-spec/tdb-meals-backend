# tdb-meals-backend
Backend API for TDB Vegetarian Meal Coupon Pre-order Service

## Prerequisites

- Java 17
- Maven 3.8 or newer
- H2 (included as an application dependency; no separate database server is required)

## Database configuration

The application uses a file-backed H2 database at `./data/tdb-meals` by default, so data is retained between restarts. H2 runs in PostgreSQL compatibility mode for smoother SQL portability. No PostgreSQL server or database credentials are required. To use a different H2 database URL, set `DB_URL`:

```bash
export DB_URL='jdbc:h2:file:./data/tdb-meals;MODE=PostgreSQL'
```

The application uses Flyway for schema migrations and Hibernate schema validation. Test runs use an isolated in-memory H2 database. H2 is intended for this local assessment application; a production or multi-instance deployment should use a database designed and tested for that workload.

## Run and test

Start the application:

```bash
mvn spring-boot:run
```

Run the automated tests and package verification:

```bash
mvn test
mvn clean verify
```

The application listens on port `8080` by default. Override it with `SERVER_PORT`. OpenAPI documentation will be available at `/swagger-ui.html` when the service is running.

## Order search

Search a centre's orders for a required service date with optional status and exact normalized phone filters:

```text
GET /api/centres/{centreId}/orders?date=YYYY-MM-DD&status=PLACED&phone=...&page=0&size=20
```

`page` is zero-based (default `0`) and `size` defaults to `20` with a maximum of `100`. Results are sorted newest first by `createdAt`, then by order ID for stable pagination. Phone inputs must be valid Indian mobile numbers: ten digits beginning with `6`–`9`, either local or prefixed by `+91`. Spaces, parentheses, periods, and hyphens are accepted and ignored; values are stored and searched in canonical E.164 form (`+91` plus ten digits). URL-encode a leading `+` in a phone query (for example, `%2B919876543210`).

## Daily meal capacity

Each order reserves its meal quantities for the centre and service date in the same transaction as the order. If a request exceeds the available capacity, the API returns `409 Conflict` and saves neither the order nor any partial reservations. The daily limit is snapshotted when the first order initializes usage for a meal and service date; changing a meal's limit later applies to service dates that have not yet been initialized, not to that existing date.

## Vegetarian meal types

The assessment domain is vegetarian-only. Meal-type create and update requests must explicitly include `"vegetarian": true`; false or missing values are rejected, and a database check constraint protects the same invariant. The API does not infer a meal's ingredients from its name, so centres remain responsible for ensuring that menu items declared vegetarian are actually vegetarian.

## Cancellation and expected-collection reports

Cancel an order with `POST /api/orders/{orderId}/cancel`. Cancellation is safe to repeat: an already-cancelled order remains cancelled and its capacity is not released a second time. Get a centre's daily expected collection with `GET /api/centres/{centreId}/reports/daily-collection?date=YYYY-MM-DD`; the response's `expectedCollectionAmount` and each meal type's `expectedCollectionAmount` represent the value of placed orders, not money received or settled (the API has no payment state). Cancelled orders are excluded. Report amounts use saved order-line prices and meal names with the order's `LocalDate` service date, so later menu edits do not rewrite historical results. An order assigned to a date is reported on that date (including dates whose service begins at 00:15 IST). Order responses expose the calculated order value as `totalAmount`.

## Changelog and versioning

See [`CHANGELOG.md`](CHANGELOG.md) for user-visible changes and [`version.properties`](version.properties) for the current project version. Update the changelog's `[Unreleased]` section in each user-facing PR and complete the changelog and version-impact sections in the pull-request template.

The Maven version and `version.properties` remain `0.0.1-SNAPSHOT` while the four assessment features are developed; feature PRs do not bump either version. Before a release, update both to the same SemVer version and add a dated heading such as `## [0.1.0] - YYYY-MM-DD` to `CHANGELOG.md`; create a matching annotated Git tag (`v0.1.0`) for the GitHub Release. After P1–P4 are complete, the first assessment release is `0.1.0`. For subsequent pre-`1.0.0` releases, increment the minor version for feature or incompatible changes and the patch version for fixes; after `1.0.0`, use standard SemVer (major for incompatible changes, minor for backward-compatible features, patch for fixes). Keep the Maven version, `version.properties`, changelog release heading, and Git tag aligned.

## Security and assumptions

Authentication and authorization are out of scope for this assessment. Do not expose this API to untrusted networks or treat it as production-secured without adding an appropriate access-control layer.

For the supplied order example, `2 × 760 + 1 × 40` equals `1,560`; the PDF's `160` appears to be a typo, so the stated quantities and prices are treated as authoritative.

## Pull requests

- P1 — Meal types and order placement: [PR #1](https://github.com/rk-rohith-spec/tdb-meals-backend/pull/1)
- P2 — Order search and pagination: [PR #2](https://github.com/rk-rohith-spec/tdb-meals-backend/pull/2)
- P3 — Atomic daily capacity reservations: [PR #3](https://github.com/rk-rohith-spec/tdb-meals-backend/pull/3)
- P4 — Cancellation and collection reporting: [PR #4](https://github.com/rk-rohith-spec/tdb-meals-backend/pull/4)
