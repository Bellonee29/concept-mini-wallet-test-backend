# Mini Wallet — Backend

A small wallet API built with Java 21 and Spring Boot: create wallets, fund and debit them
through a virtual card, and view transaction history. Money is stored as `BigDecimal` to
the kobo; every balance change is written atomically with its transaction row; fund/debit
requests are idempotent via an `Idempotency-Key` header; concurrent debits on the same
wallet are serialized with a database row lock so a wallet can never go negative.

## Prerequisites

- Java 21 or later (the Maven wrapper is included, so a separate Maven install isn't needed)
- PostgreSQL 13+ reachable from your machine
- A database named `concept_test_db` (create it once — see below; the app creates its own
  tables on first run via `ddl-auto: update`)

## Environment variables

Copy `.env.example` to `.env` and fill in your Postgres credentials:

```
DB_HOST=localhost
DB_PORT=5432
DB_NAME=concept_test_db
DB_USERNAME=postgres
DB_PASSWORD=
```

Spring Boot does not read `.env` files on its own, so export these as real environment
variables before starting the app:

**macOS / Linux (bash/zsh):**
```bash
export $(grep -v '^#' .env | xargs)
```

**Windows (PowerShell):**
```powershell
Get-Content .env | ForEach-Object {
  if ($_ -match '^(.*?)=(.*)$') { Set-Item -Path "env:$($matches[1])" -Value $matches[2] }
}
```

Every variable has a sensible default except `DB_PASSWORD`, which has none on purpose —
set it explicitly rather than relying on a committed fallback.

## Create the database

```sql
CREATE DATABASE concept_test_db;
```

(e.g. `psql -U postgres -c "CREATE DATABASE concept_test_db"`, or the equivalent in your
Postgres GUI of choice.) Tables are created automatically the first time the app starts.

## Install & run

**macOS / Linux:**
```bash
./mvnw spring-boot:run
```

**Windows:**
```powershell
.\mvnw.cmd spring-boot:run
```

The API starts on `http://localhost:8080`.

## Running the tests

```bash
./mvnw test        # macOS/Linux
.\mvnw.cmd test     # Windows
```

Tests run against an in-memory H2 database in PostgreSQL-compatibility mode
(`src/test/resources/application.yaml`), so no real Postgres connection is required to run
the suite.

Covered so far:
- Application context loads with the full configuration.
- (in progress) a debit larger than the balance is rejected and the balance is unchanged.
- (in progress) replaying a fund request with the same `Idempotency-Key` credits the wallet
  only once.
- (in progress) two concurrent debits cannot overdraw the wallet.

## API overview

All endpoints are under `/wallets`. Fund and debit require an `Idempotency-Key` header;
replaying the same key with the same body returns the original response, and reusing a key
with a different body is rejected with `409 IDEMPOTENCY_KEY_CONFLICT`.

| Method | Path | Description |
| --- | --- | --- |
| POST | `/wallets` | Create a wallet (`username`, `fullName`) |
| GET | `/wallets` | List all wallets |
| GET | `/wallets/{id}` | Get a wallet by ID |
| GET | `/wallets/username/{username}` | Get a wallet by username |
| POST | `/wallets/{id}/fund` | Fund a wallet (`amount`, optional `description`) |
| POST | `/wallets/{id}/debit` | Debit a wallet (`amount`, `merchant`, `cardLast4`, optional `description`) |
| GET | `/wallets/{id}/transactions` | Paginated transaction history, newest first |

Errors are returned as `{"error": "SOME_CODE", "message": "human-readable detail"}` with an
appropriate HTTP status (400 for validation, 404 for unknown wallets, 409 for conflicts such
as insufficient funds, a taken username, or an idempotency key reused with a different body).
