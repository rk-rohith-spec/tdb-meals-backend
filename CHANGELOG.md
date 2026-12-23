# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- Explicit vegetarian-only meal-type declarations with API validation and a database constraint.
- Centre-scoped meal-type management with active state and optional daily limits.
- Validated meal order placement and lookup with server-calculated totals, saved unit-price snapshots, and a consistent JSON error response.
- Centre-scoped order search with exact normalized phone filtering, stable pagination, and indexed query paths.
- Atomic daily meal-capacity reservations that prevent overbooking under concurrent order requests.
- Idempotent order cancellation with capacity release and daily collection reports using saved prices.

### Changed
- Clarified order values as `totalAmount` and report values as `expectedCollectionAmount`; the report reflects placed-order value, not settled payments.
- Defined Indian mobile number input and canonical `+91` E.164 storage/search behavior.

### Fixed
- Daily reports now retain the meal name saved on each order line after later meal renames.
- Unsupported methods/media types and unmapped routes use the shared JSON error format with standard `405`, `415`, and `404` statuses.