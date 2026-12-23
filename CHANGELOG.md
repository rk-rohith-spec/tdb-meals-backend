# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- Centre-scoped meal-type management with active state and optional daily limits.
- Validated meal order placement and lookup with server-calculated totals, saved unit-price snapshots, and a consistent JSON error response.
- Centre-scoped order search with exact normalized phone filtering, stable pagination, and indexed query paths.
- Atomic daily meal-capacity reservations that prevent overbooking under concurrent order requests.
- Idempotent order cancellation with capacity release and daily collection reports using saved prices.