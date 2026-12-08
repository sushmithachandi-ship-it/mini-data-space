# Mini Data Space

A small learning prototype of the core idea behind a data space connector:
**publish data with a rule → discover it → negotiate a contract → transfer only with a valid contract.**

Three companies each run their **own connector** (Kotlin + Spring Boot) with their **own PostgreSQL database**.
There is no central server and no shared database. The connectors talk to each other directly over HTTP.

| Company | Role | Membership | Connector | Database |
|---|---|---|---|---|
| Supplier A GmbH | Provider of battery CO₂ data | Catena-X | `localhost:8081` | `db-supplier` |
| BMW | Consumer | Catena-X | `localhost:8082` | `db-bmw` |
| Startup GmbH | Consumer | none | `localhost:8083` | `db-startup` |

This is a toy built to understand the concepts. It is **not** a real connector and not related to any company's product.

## Run it

Needs only Docker (Java and Node are used inside the containers).

```bash
docker compose up --build
```

Open **http://localhost:3000**. The first build takes a few minutes (Gradle downloads dependencies).
Stop with `Ctrl+C`, remove everything with `docker compose down -v`.

## Click-through (2 minutes)

1. **Provider:** "Publish offer": Battery PCF data with the policy *Catena-X members only*.
2. **Consumer → BMW:** "Fetch catalog". BMW's connector asks Supplier A's connector what it offers. It sees the offer and the policy, but not the data.
3. **BMW:** "Negotiate contract" → **FINALIZED**, with an agreement ID. The same agreement now exists in *both* databases (see the provider's table).
4. **BMW:** "Transfer data" → the CO₂ data arrives.
5. **Consumer → Startup GmbH:** fetch catalog → negotiate → **TERMINATED** (not a member).
6. **Startup GmbH:** "Request data without contract" → **403 denied**. The provider checks the agreement at access time, not only in the UI.
7. Watch the **message log** at the bottom: every call between the companies' connectors.

## How it works

```
 Browser (React UI)
   │  /api/supplier  /api/bmw  /api/startup     (nginx routes each to one company's connector)
   ▼
 ┌──────────────────────┐   GET  /protocol/catalog       ┌──────────────────────┐
 │ BMW connector        │ ─────────────────────────────▶ │ Supplier A connector │
 │ (consumer)           │   POST /protocol/negotiations  │ (provider)           │
 │                      │ ─────────────────────────────▶ │  PolicyEngine decides│
 │                      │   POST /protocol/transfers     │  checks agreement    │
 │                      │ ─────────────────────────────▶ │                      │
 └─────────┬────────────┘                                └──────────┬───────────┘
           ▼                                                        ▼
      Postgres (BMW)                                       Postgres (Supplier A)
```

Each connector has two APIs:

- **Management API** (`/management/...`): used by the company's own UI (publish an offer, start a negotiation, ...).
- **Protocol API** (`/protocol/...`): used only by *other* connectors (catalog, negotiation, transfer).

## Reading the code (backend, ~10 files)

`connector/src/main/kotlin/demo/dataspace/connector/`

| File | What it does |
|---|---|
| `Entities.kt` | Database tables: `Asset`, `ContractOffer`, `Negotiation`, `MessageLog` (JPA entities) |
| `Repositories.kt` | Spring Data JPA repositories (SQL generated from method names) |
| `PolicyEngine.kt` | The rule check: is the consumer a Catena-X member? |
| `ProtocolMessages.kt` | JSON messages connectors send each other |
| `ProtocolController.kt` | Provider side: catalog, negotiation (runs the policy), transfer (checks the agreement) |
| `ProtocolClient.kt` | Consumer side: calls another connector's protocol API |
| `ManagementController.kt` | The API the UI uses |
| `ConnectorApplication.kt` | Spring Boot start + connector config (who am I, memberships) |

Test: `connector/src/test/.../PolicyEngineTest.kt` runs during the Docker build.

## Concepts mapped to real connectors

| Here | In the Eclipse Dataspace Connector (EDC) world |
|---|---|
| `Asset` | Asset |
| `Policy` enum | Policy definition (ODRL) |
| `ContractOffer` | Contract definition / offer in the catalog |
| `GET /protocol/catalog` | Catalog request (Dataspace Protocol) |
| `Negotiation` with `REQUESTED → FINALIZED / TERMINATED` | Contract negotiation (asynchronous, states defined by the Dataspace Protocol) → contract agreement |
| `POST /protocol/transfers` | Transfer process. The control plane only controls it; the data itself moves through the data plane |

Terms checked against the Eclipse EDC documentation (control-plane concepts).

## What this leaves out (on purpose)

- **Identity:** consumers just *claim* who they are and their membership. Real connectors prove it with verifiable credentials (EDC: Decentralized Claims Protocol). Here, a consumer could lie.
- **Policy language:** one hard-coded rule instead of ODRL.
- **Protocol:** plain synchronous JSON instead of the standardised Dataspace Protocol. Real contract negotiations are asynchronous and have more states.
- **Idempotency:** negotiating twice creates two agreements.
- **Data plane:** the data is returned in the HTTP response instead of through a separate data plane.
- **Security of the management API:** no login.

## Try the backend without the UI

```bash
# Supplier publishes an offer
curl -s -X POST localhost:8081/management/offers -H 'Content-Type: application/json' \
  -d '{"name":"Battery PCF","description":"CO2 of a cell","content":"{\"pcf\":61.2}","policy":"CATENA_X_MEMBERS_ONLY"}'

# BMW reads the supplier's catalog (BMW's connector calls the supplier's connector)
curl -s "localhost:8082/management/catalog?providerUrl=http://connector-supplier:8080"
```

## Tech

Kotlin 2.1 · Spring Boot 3.5 · Spring Data JPA / Hibernate · PostgreSQL 16 · React 18 + TypeScript + TanStack Query · Vite · nginx · Docker Compose
