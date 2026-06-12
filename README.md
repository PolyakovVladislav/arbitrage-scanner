# Real-Time Cryptocurrency Arbitrage Scanner

![Kotlin](https://img.shields.io/badge/Kotlin-2.x-7F52FF?logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-client-3DDC84?logo=android&logoColor=white)
![Desktop](https://img.shields.io/badge/Desktop-JVM_client-0A84FF)
![Active Use](https://img.shields.io/badge/Active-daily_use-brightgreen)
![Revenue](https://img.shields.io/badge/Revenue-generating-blue)

A real-time cryptocurrency arbitrage scanner and funding rate statistics tool, built from scratch in Kotlin for Android
and desktop JVM clients.

The system is actively used in live market conditions, has generated five-figure revenue, and is used by a small group
of users beyond the original author.

> Note: The core detection logic and source code are kept private because the system is commercially active. This
> repository documents the architecture, engineering decisions, and design of the project.

## Overview

The scanner connects to seven cryptocurrency derivatives exchanges simultaneously:

- Binance
- OKX
- MEXC
- Gate.io
- BingX
- LBank
- Aster

It normalizes heterogeneous exchange data into a single internal model, compares prices across venues, detects arbitrage
opportunities, tracks funding rate statistics, and surfaces actionable data through Android and desktop UIs.

## System Architecture

```text
Exchange WebSocket/REST feeds (7 exchanges)
        |
        v
Data normalization layer
        |
        v
Price comparison engine
        |
        v
Arbitrage opportunity detection + Funding rate analysis
        |
        v
Alerts and UI
```

The project uses a shared Kotlin core for exchange integration, normalization, market data processing, funding history,
statistics, and business rules. Android and desktop clients reuse this shared layer while providing platform-specific
UI, persistence, scheduling, and notification behavior.

## Screenshots

### Arbitrage Opportunities Table

![Arbitrage opportunities table](docs/screenshots/Screenshot_20260829_193542.png)

### Exchange Pair Detail View

![Exchange pair detail view](docs/screenshots/Screenshot_20260829_174959.png)

### Filter Configuration

![Filter configuration](docs/screenshots/Screenshot_20260829_174804.png)

## Key Engineering Decisions

- WebSockets are used where an exchange exposes streaming market data; REST polling is used where required by the
  exchange API. This is a deliberate per-exchange routing decision, not a fallback path.
- A unified normalization layer abstracts seven different exchange API formats into a single internal market data model.
- The data pipeline is fully reactive with Kotlin Coroutines and Flow: once exchange data enters the system, updates
  propagate event-by-event through the scanner without UI or business-logic polling loops.
- Core business logic is shared between Android and desktop clients to reduce duplication and keep behavior consistent
  across platforms.
- Connection handling is isolated per exchange, with reconnect logic, rate-limit awareness, and error isolation so one
  exchange failure does not affect the rest of the scanner.

## Technical Highlights

- Simultaneous multi-exchange market data ingestion across seven exchanges.
- Mixed WebSocket and REST architecture based on exchange capability and data availability.
- Real-time arbitrage spread calculation across normalized order book and ticker data.
- Funding rate history collection and statistics for cross-exchange analysis.
- SQL-backed persistence for funding history, cached exchange data, alerts, and pinned
  opportunities; user preferences
  are stored via Jetpack DataStore.
- Dual-platform delivery with shared Kotlin Multiplatform core logic.
- Android background scheduling and desktop JVM execution paths.

## Tech Stack

| Area           | Technology                                                |
|----------------|-----------------------------------------------------------|
| Core language  | Kotlin                                                    |
| Concurrency    | Kotlin Coroutines, Flow                                   |
| Streaming data | WebSockets                                                |
| Exchange APIs  | REST APIs                                                 |
| Persistence    | SQL database (SQLDelight), DataStore (user preferences)   |
| Android client | Android SDK, Kotlin                                       |
| Desktop client | JVM desktop client                                        |
| Architecture   | Shared core business logic with platform-specific clients |

## Known Limitations / Refactoring Roadmap

- Hot paths contain chained Flow operators with intermediate allocations. This is acceptable for a scanner operating at
  second-level intervals, but would be redesigned for sub-second execution using object pooling, fused operators, and
  primitive arrays.
- Per-exchange clients share similar structure but are not fully abstracted. A unified connector interface is a planned
  improvement.
- No automated test coverage currently; correctness is validated through live market comparison.

## Project Status

This is a commercially active, revenue-generating engineering project used in daily market workflows. The repository is
intended as a technical portfolio artifact for reviewing the system design, architectural trade-offs, and implementation
approach behind a real-time fintech/crypto market data tool.
