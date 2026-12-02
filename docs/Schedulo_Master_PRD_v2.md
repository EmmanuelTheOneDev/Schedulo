# Schedulo Master Specification — v2.0
## Chunk-Based Availability (redesign of v1 §2–§11)

> **Status:** Draft for approval — supersedes the chunk-generation parts of
> `Schedulo_Master_PRD.pdf` (v1.0). All other product decisions in v1 stand.
>
> **Changelog vs v1.0**
>
> | Area | v1.0 | v2.0 |
> |---|---|---|
> | Availability | Provider stores weekly `WorkingHours` + break; slots computed on read | Provider stores per-day `AvailabilityWindow`s + one global `chunkMinutes`; system materialises `TimeChunk` objects |
> | What the client sees | Array of time strings | Array of `TimeChunk { startTime, durationMinutes, status }` |
> | Default time | Implied 09:00–17:00 example | Every day defaults to **00:00–24:00** (48 chunks at 30 min); provider narrows per day |
> | Bookable unit | A timestamp derived from service duration | A **chunk** — an explicit, first-class domain object |
> | Concurrency lock | Unique index `{providerId, startTime}` | Unchanged: the chunk *is* that index entry |
>
> **Confirmed design decision:** Global fixed chunk size (`chunkMinutes`, default 30),
> per-day selectable ranges, services consume `chunksRequired` chunks (v1 = 1).

---

## 1. The Mental Model (replaces v1 §4)

There are two different notions of time. Keeping them separate is the key to understanding this design.

| | Availability rule | Bookable chunk |
|---|---|---|
| Nature | Recurring **policy** | Concrete **one-off unit** |
| Example | `MONDAY 09:00–17:00` | `2026-11-23T10:30:00Z`, 30 min |
| Stored? | Yes — in `providers` | No — materialised on request |
| Changed by | Provider settings | Client booking a slot |

v1 only stored the rule and computed the chunk invisibly. v2 makes the chunk a first-class object that the API returns and the client picks. The rule layer is still required — without it you would have to create every chunk for every future date manually.

```mermaid
flowchart LR
    A["⚙ GEAR 1 — RULE BOOK<br/>chunkMinutes (default 30)<br/>7 daily windows (default 00:00–24:00)"]
    B["⚙ GEAR 2 — CHUNK FACTORY<br/>window ÷ chunkMinutes<br/>→ TimeChunk list"]
    C["⚙ GEAR 3 — VAULT DOOR<br/>Client picks a chunk<br/>Unique index reserves it"]
    A --> B --> C
```

**Worked example**

- Provider sets `chunkMinutes = 30`.
- Default all days `00:00 → 24:00` ⇒ **48 chunks/day**.
- Provider edits Monday to `09:00 → 17:00` ⇒ **16 chunks**.
- Provider closes `13:00 → 14:00` by splitting into two windows ⇒ **14 chunks**.

Client sees 14 pickable cards: `09:00, 09:30, 10:00, 10:30, 11:00, 11:30, 12:00, 12:30, 14:00, 14:30, 15:00, 15:30, 16:00, 16:30` — each labelled `duration: 30 min`. Picking `10:30` writes a booking whose unique key blocks a second client from picking the same chunk.

> **UX note:** a 24 h default produces 48 cards/day. Calendly defaults to "Unavailable" and makes the provider opt in. Keep the 24 h default if desired, but expect providers to narrow it immediately.

---

## 2. Actors (update to v1 §2)

**Provider (Host)** — registers, receives `/book/{slug}`, sets `chunkMinutes` once, enables/narrows a time range **per day** (default: all 24 h), publishes services, reviews bookings.

**Client (Guest)** — no account; chooses a service, browses materialised chunks for a date, submits contact details to claim one, receives confirmation + cancellation link.

**System Scheduler** — unchanged hourly reminder daemon.

---

## 3. Use Case additions (update to v1 §3)

Add to the Provider boundary:

- `UC-04 Define Chunk Size` — set the global `chunkMinutes` (default 30).
- `UC-05 Edit Daily Windows` — per `DayOfWeek`, enable/disable and set `startTime`/`endTime`; default `00:00–24:00`.
- `UC-06 Block Chunk` *(v1.1)* — temporarily mark one specific chunk `BLOCKED`.

Client use cases unchanged except `Browse Real-time Slots` → **`Browse Chunks`**, returning objects rather than strings.

---

## 4. Domain Model & UML Class Diagram (replaces v1 §5)

```mermaid
classDiagram
    direction LR

    class Provider {
        +String id
        +String slug
        +String timezone
        +int chunkMinutes
        +List~AvailabilityWindow~ windows
        +List~ServiceItem~ services
    }

    class AvailabilityWindow {
        <<ValueObject>>
        +DayOfWeek dayOfWeek
        +LocalTime startTime
        +LocalTime endTime
        +boolean enabled
    }

    class ServiceItem {
        +String id
        +String name
        +int chunksRequired
        +BigDecimal price
        +boolean isActive
    }

    class TimeChunk {
        +Instant startTime
        +int durationMinutes
        +ChunkStatus status
        +String chunkKey()
    }

    class ChunkStatus {
        <<enumeration>>
        FREE
        BOOKED
        BLOCKED
    }

    class Booking {
        +String id
        +String providerId
        +String serviceId
        +String chunkKey
        +Instant startTime
        +Instant endTime
        +BookingStatus status
    }

    Provider "1" *-- "1..7" AvailabilityWindow : configured once
    Provider "1" *-- "1..*" ServiceItem : menu
    Provider "1" ..> "0..*" TimeChunk : materialises per date
    TimeChunk "1" --> "1" ChunkStatus
    Booking "1" --> "1" TimeChunk : reserves a FREE chunk
```

**Notes**

- `WorkingHours` and its separate break fields are gone. A break is simply the *gap* between two enabled windows on the same day (`09:00–13:00` + `14:00–17:00`).
- `chunkKey` = ISO-8601 UTC representation of `startTime` (e.g. `2026-11-23T10:30:00Z`). It is a presentation/identity convenience; the database lock unchanged from v1 is `{providerId, startTime}`.
- `BLOCKED` is reserved for explicit per-chunk closures (v1.1). In v1 only `FREE` and `BOOKED` are emitted; chunks outside any enabled window are not emitted at all.
- `chunksRequired` is **1 for every service in v1**. Multi-chunk services are a v1.1 extension (see §10).

---

## 5. Interaction Diagrams (replaces v1 §6.1)

### 5.1 Browse chunks

```mermaid
sequenceDiagram
    participant C as Client
    participant AC as AvailabilityController
    participant AS as AvailabilityService
    participant PR as ProviderRepository
    participant BR as BookingRepository

    C->>AC: GET /providers/{slug}/availability?date=...&serviceId=...
    AC->>AS: getChunks(slug, date, service)
    AS->>PR: findBySlug(slug)
    AS->>BR: findConfirmed(providerId, date)
    AS->>AS: for each enabled window: window ÷ chunkMinutes → TimeChunk
    AS->>AS: mark BOOKED; drop past chunks; sort
    AS-->>AC: ChunkDayResponse
    AC-->>C: 200 { date, chunkMinutes, chunks[] }
```

### 5.2 Reserve a chunk / collision (v1 §6.2 semantics unchanged)

```mermaid
sequenceDiagram
    participant A as Client A
    participant B as Client B
    participant BS as BookingService
    participant DB as MongoDB (unique {providerId, startTime})

    A->>BS: POST /bookings {chunkKey:"...10:30", serviceId}
    B->>BS: POST /bookings {chunkKey:"...10:30", serviceId}
    BS->>DB: insert A
    DB-->>BS: OK
    BS-->>A: 201 Confirmed
    BS->>DB: insert B
    DB-->>BS: DuplicateKeyException
    BS-->>B: 409 "This chunk is already booked."
```

Validation before insert: chunk must lie inside an enabled window, match a grid boundary, not be in the past, and its service must be active.

---

## 6. MongoDB Schemas & Indexes (replaces v1 §7)

### `providers` — unique `slug`, unique `userId`

```json
{
  "_id": "prov_98765",
  "userId": "64f1a2b3c4d5e6f7a8b9c0d1",
  "slug": "dr-tunde",
  "businessName": "Tunde Medical & Wellness",
  "timezone": "Africa/Lagos",
  "chunkMinutes": 30,
  "availabilityWindows": [
    { "dayOfWeek": "MONDAY",   "startTime": "09:00", "endTime": "13:00", "enabled": true },
    { "dayOfWeek": "MONDAY",   "startTime": "14:00", "endTime": "17:00", "enabled": true },
    { "dayOfWeek": "TUESDAY",  "startTime": "00:00", "endTime": "24:00", "enabled": true },
    { "dayOfWeek": "SATURDAY", "startTime": "00:00", "endTime": "00:00", "enabled": false }
  ],
  "services": [
    { "id": "srv_101", "name": "General Checkup", "chunksRequired": 1, "price": 10000.00, "isActive": true },
    { "id": "srv_102", "name": "Deep Consultation", "chunksRequired": 1, "price": 25000.00, "isActive": true }
  ]
}
```

`"24:00"` is treated as end-of-day exclusive. A disabled day can keep `00:00–00:00` and `enabled: false`.

### `bookings` — unique `{providerId: 1, startTime: 1}` (unchanged)

```javascript
db.bookings.createIndex({ providerId: 1, startTime: 1 }, { unique: true });
```

```json
{
  "_id": "bk_554433",
  "providerId": "prov_98765",
  "serviceId": "srv_101",
  "chunkKey": "2026-11-23T10:30:00Z",
  "clientName": "Chioma Adeleke",
  "clientEmail": "chioma@gmail.com",
  "clientPhone": "+2348012345678",
  "startTime": "2026-11-23T10:30:00Z",
  "endTime": "2026-11-23T11:00:00Z",
  "status": "CONFIRMED",
  "cancellationToken": "a9f8b7c6-d5e4-4321-abcd-1234567890ef",
  "createdAt": "2026-11-20T12:30:00Z"
}
```

Chunks are **not stored**. They are derived per request, so a schedule edit instantly changes the visible grid with no regeneration job.

---

## 7. Chunk Generation Algorithm (replaces v1 §8)

1. **Resolve provider** by `slug`; read `timezone`, `chunkMinutes`, and windows for the target date's `DayOfWeek`. If none enabled → return an empty `chunks[]`.
2. **Convert** each window's `LocalTime` bounds to `Instant` in the provider's timezone for that date. `"24:00"` → start of the next day.
3. **Walk the grid:** from `window.startTime`, step by `chunkMinutes` while `candidate + chunkMinutes <= window.endTime`. Emit `TimeChunk(startTime = candidate, durationMinutes = chunkMinutes, status = FREE)`.
4. **Mark booked:** query confirmed bookings for the provider where `startTime >= dayStart && startTime < dayEnd`; set matching chunks to `BOOKED`.
5. **Drop past chunks** if the date is today: `startTime <= Instant.now()`.
6. **Sort** chronologically and return, together with `chunkMinutes` and `timezone`.

Deterministic, stateless, and O(chunks-per-day).

---

## 8. RESTful API Contract (update to v1 §9)

### 8.1 Availability — **breaking change to response shape**

`GET /api/v1/providers/{slug}/availability?date=2026-11-23&serviceId=srv_101`

```json
{
  "date": "2026-11-23",
  "timezone": "Africa/Lagos",
  "chunkMinutes": 30,
  "chunks": [
    { "chunkKey": "2026-11-23T09:00:00Z", "startTime": "2026-11-23T09:00:00Z", "durationMinutes": 30, "status": "FREE" },
    { "chunkKey": "2026-11-23T09:30:00Z", "startTime": "2026-11-23T09:30:00Z", "durationMinutes": 30, "status": "BOOKED" },
    { "chunkKey": "2026-11-23T10:00:00Z", "startTime": "2026-11-23T10:00:00Z", "durationMinutes": 30, "status": "FREE" }
  ],
  "slots": ["2026-11-23T09:00:00Z", "2026-11-23T10:00:00Z"]
}
```

> **Caller impact:** v1 returned only `slots` (strings). v2 adds `chunks` and intentionally keeps `slots` for one release so existing clients do not break. Remove `slots` in the next major version.

### 8.2 Schedule update

`PUT /api/v1/provider/schedule` (Bearer JWT)

```json
{
  "chunkMinutes": 30,
  "windows": [
    { "dayOfWeek": "MONDAY", "startTime": "09:00", "endTime": "13:00", "enabled": true },
    { "dayOfWeek": "MONDAY", "startTime": "14:00", "endTime": "17:00", "enabled": true }
  ]
}
```

Constraints: `chunkMinutes` in `{15, 30, 60}`; `startTime < endTime` per enabled window; windows for the same day must not overlap.

### 8.3 Booking

`POST /api/v1/bookings` (Public)

```json
{
  "chunkKey": "2026-11-23T10:30:00Z",
  "serviceId": "srv_101",
  "clientName": "Chioma Adeleke",
  "clientEmail": "chioma@gmail.com",
  "clientPhone": "+2348012345678"
}
```

Returns `201 Created` with the booking, or `409 Conflict` using the existing RFC 7807 envelope. All other endpoints in v1 §9 are unchanged.

---

## 9. Package Structure (update to v1 §10)

```
modules/provider/
├── model/{Provider, AvailabilityWindow, ServiceItem}.java
└── dto/{ScheduleRequest, ServiceDTO, ProviderProfileResponse}.java

modules/booking/
├── model/{Booking, BookingStatus, TimeChunk, ChunkStatus}.java
├── dto/{BookingRequest, BookingResponse, ChunkDayResponse}.java
└── service/{BookingService, AvailabilityService, ChunkFactory}.java
```

`ChunkFactory` is the single home for §7's grid logic, reusable by both availability and booking validation.

---

## 10. Migration from v1 & Deferred Work

| v1 data | v2 mapping |
|---|---|
| `workingHours[].start/end/breakStart/breakEnd` | Split into two `availabilityWindows` entries per affected day |
| `services[].durationMinutes` | `chunksRequired = ceil(durationMinutes / chunkMinutes)`; **v1 rejects any value ≠ 1** with a clear error |
| `bookings.startTime` | No migration — `chunkKey` is derived from it and the unique index is unchanged |

**Deferred to v1.1** (explicitly out of scope for v2.0):

- `chunksRequired > 1`: booking consumes N consecutive chunks. Implement with a `chunk_reservations` collection (one document per chunk, unique on `chunkKey`) and insert all N reservations in a MongoDB transaction; otherwise a booking starting at chunk 2 could steal the tail of a booking starting at chunk 1.
- `BLOCKED` status and `UC-06 Block Chunk`.
- Per-day meeting limits and buffer times (visible in the Calendly screenshots, not in v1).

---

## 11. Roadmap Impact (update to v1 §11)

| Phase | Change |
|---|---|
| Phase 2 | Schedule config now stores `chunkMinutes` + `availabilityWindows` |
| Phase 3 | `ChunkFactory` replaces the "divide window by service duration" step; concurrency test asserts two requests for the **same chunkKey** → 1 success + 1 `409` |
| Phase 4 | Unchanged |
| Phase 5 | Client renders chunk cards with `startTime`, `durationMinutes`, and disabled state for `BOOKED` |

---

## 12. Open Items for Approval

1. Confirm `chunkMinutes` allowed values `{15, 30, 60}` and default `30`.
2. Confirm keeping `slots` in the availability response for one release (recommended for backward compatibility).
3. Confirm v1 restriction that every service has `chunksRequired = 1` (i.e. all services share the chunk length).
4. Confirm the 24 h default despite the 48-card/day UI density.
