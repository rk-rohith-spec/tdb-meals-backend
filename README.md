# tdb-meals-backend
Backend API for TDB Vegetarian Meal Coupon Pre-order Service

## Prerequisites

- Java 17
- Maven 3.8 or newer
- PostgreSQL 15 or newer

## Database configuration

Create a PostgreSQL database and a user with permission to connect to it. Configure the application with environment variables; credentials are not stored in the repository:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/tdb_meals
export DB_USERNAME=<database-user>
export DB_PASSWORD=<database-password>
```

The application uses Flyway for schema migrations and Hibernate schema validation. The initial migration establishes the Flyway baseline; feature-specific tables are added with their corresponding feature work.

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

## Pull requests

- P1 — Meal types and order placement: TODO
- P2 — Order search and pagination: TODO
- P3 — Atomic daily capacity reservations: TODO
- P4 — Cancellation and collection reporting: TODO
