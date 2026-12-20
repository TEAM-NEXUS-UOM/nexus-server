# Nexus API Contract — Main Delivery Flow (Demo Scope)

Team Nexus · nexus-server · Version 1 · 2026-12-21

This contract covers the **minimum set of endpoints** needed to show one order moving through the whole system:

**Manufacturer → Warehouse → Agency → Agent → back to Manufacturer**

Other endpoints (driver/vehicle management, delivery issues, notifications, returns, and so on) come after this flow works end to end.

---

## 1. Assignees at a glance

| # | Endpoint | Assignee | Status |
|---|---|---|---|
| 1 | `POST /api/auth/login` | Sajan | ✅ Done |
| 2 | `POST /api/agency-orders` | Sajan | To do |
| 3 | `PATCH /api/agency-orders/{orderId}/confirm` | Sajan | To do |
| 4 | `POST /api/warehouse-handovers` | Sajan | To do |
| 5 | `GET /api/warehouse/handovers` | Hasuni | To do |
| 6 | `PATCH /api/warehouse/handovers/{handoverId}/receive` | Hasuni | To do |
| 7 | `POST /api/warehouse/allocations` | Hasuni | To do |
| 8 | `GET /api/agency/allocations` | Hasuni | To do |
| 9 | `POST /api/shipment-trips` | Madusha | To do |
| 10 | `POST /api/warehouse/shipment-trips/{shipmentTripId}/pickup` | Hasuni | To do |
| 11 | `PATCH /api/shipment-trips/{shipmentTripId}/arrived` | Madusha | To do |
| 12 | `POST /api/trips` | Madusha | To do |
| 13 | `GET /api/trips/today` | Madusha | ✅ Done |
| 14 | `PATCH /api/trips/{tripId}/start` | Eranjana | To do |
| 15 | `PATCH /api/trips/{tripId}/stops/{stopId}/status` | Eranjana | To do |
| 16 | `POST /api/trips/{tripId}/stops/{stopId}/proof` | Eranjana | To do |
| 17 | `PATCH /api/trips/{tripId}/complete` | Eranjana | To do |
| 18 | `POST /api/trips/{tripId}/report` | Eranjana | To do |
| 19 | `GET /api/manufacturer/agency-orders/{orderId}/tracking` | Sajan | To do |
| 20 | `GET /api/manufacturer/delivery-summary` | Madusha | To do |

| Person | Part of the flow | New endpoints |
|---|---|---|
| Sajan | Manufacturer side and order tracking | #2, #3, #4, #19 (4) |
| Hasuni | Everything at the warehouse | #5, #6, #7, #8, #10 (5) |
| Madusha | Agency lorry, delivery trip, delivery summary | #9, #11, #12, #20 (4) |
| Eranjana | Everything the agent does on the trip | #14, #15, #16, #17, #18 (5) |

> **Note on order:** the database needs the agency's lorry trip (#9) to exist before the warehouse can confirm pickup (#10), because a pickup confirmation is linked to a lorry trip. That is why #9 comes before #10.

---

## 2. Rules every endpoint follows

### 2.1 Base URL and login

- Local: `http://localhost:8080`
- Every endpoint except login needs this header:
  ```
  Authorization: Bearer <accessToken from login>
  ```
- The logged-in user is read from the token. **Never send `userId`, `agencyId` or `warehouseId` of the logged-in user in the body** — the backend works it out.

### 2.2 Formats

| Thing | Format | Example |
|---|---|---|
| IDs | UUID string | `"00000000-0000-0000-0000-0000000000a1"` |
| Date | `YYYY-MM-DD` | `"2026-12-21"` |
| Date and time | ISO 8601 with offset | `"2026-12-21T09:30:00+05:30"` |
| Status values | UPPER_CASE text, as in the database | `"CONFIRMED"` |
| JSON field names | camelCase | `orderId`, `requestedQty` |

"Today" always means today in Sri Lanka (`Asia/Colombo`). Use `AppTime.today()` / `AppTime.now()` in code.

### 2.3 Success codes

| Code | When |
|---|---|
| `200 OK` | Read something, or changed a status |
| `201 Created` | Created a new record |

### 2.4 Error format

All errors (except login and form-field errors) return:

```json
{
  "timestamp": "2026-12-21T10:15:00+05:30",
  "status": 409,
  "error": "Conflict",
  "message": "Order is already confirmed",
  "path": "/api/agency-orders/…/confirm"
}
```

| Code | Meaning | Throw this in code |
|---|---|---|
| `400` | The request has wrong or missing data | `BadRequestException` |
| `401` | Not logged in / token missing or expired | (handled by security) |
| `403` | Logged in, but this role is not allowed | `AccessDeniedException` or `@PreAuthorize` |
| `404` | The record does not exist | `ResourceNotFoundException` |
| `409` | The record is in the wrong status for this action | `ConflictException` |

Form-field errors (from `@Valid`) return a map of field → message, for example:
```json
{ "requestedQty": "must be greater than 0" }
```

### 2.5 Changing another person's table

When an endpoint must change a table owned by someone else, **call the owner's service method**, not their repository. The owner writes that method. Each case is marked **"Asks <name>'s code"** below.

---

## 3. Roles and test users

| Role | Dev login email | Uses |
|---|---|---|
| `MANUFACTURING_ADMIN` | `mfgadmin@nexus.lk` | Web |
| `WAREHOUSE_ADMIN` | `warehouseadmin@nexus.lk` | Web |
| `WAREHOUSE_SUPERVISOR` | `supervisor@nexus.lk` | Web |
| `AGENCY_MANAGER` | `agencymanager@nexus.lk` | Web |
| `AGENT` | `agent@nexus.lk` | Mobile app |

Useful seed IDs: warehouse `WH-DEV-01` = `00000000-0000-0000-0000-0000000000b1`, agency `AG-DEV-01` = `00000000-0000-0000-0000-0000000000a1`.

---

## 4. How statuses change through the flow

| Step | Table | Status change | Endpoint |
|---|---|---|---|
| Order created | `agency_order` | → `DRAFT` | #2 |
| Order confirmed | `agency_order` | `DRAFT` → `CONFIRMED` | #3 |
| Sent to warehouse | `warehouse_handover` | → `SENT` | #4 |
| | `agency_order` | `CONFIRMED` → `HANDED_OVER` | #4 |
| Warehouse accepts | `warehouse_handover` | `SENT` → `RECEIVED` | #6 |
| Goods set aside for agency | `dispatch_allocation` | → `PENDING` | #7 |
| Agency sends a lorry | `shipment_trip` | → `SCHEDULED` | #9 |
| Lorry collects goods | `shipment_trip` | `SCHEDULED` → `IN_TRANSIT` | #10 |
| | `dispatch_allocation` | `PENDING` → `PICKED_UP` | #10 |
| | `agency_order` | `HANDED_OVER` → `DISPATCHED` | #10 |
| Lorry reaches agency | `shipment_trip` | `IN_TRANSIT` → `ARRIVED` | #11 |
| | `dispatch_allocation` | `PICKED_UP` → `DELIVERED` | #11 |
| | `agency_inventory` | stock goes up | #11 |
| Delivery trip planned | `delivery_trip` / `trip_stop` | → `PLANNED` / `PENDING` | #12 |
| Agent starts | `delivery_trip` | `PLANNED` → `IN_PROGRESS` | #14 |
| At a shop | `trip_stop` | `PENDING` → `ARRIVED` → `COMPLETED` or `FAILED` | #15 |
| | `agency_inventory` | stock goes down on `COMPLETED` | #15 |
| Agent finishes | `delivery_trip` | `IN_PROGRESS` → `COMPLETED` | #17 |

---

## 5. Endpoints

### Step 1 — Manufacturer creates the order

---

#### #1 `POST /api/auth/login` ✅ Done

| | |
|---|---|
| **Assignee** | Sajan |
| **Who can call** | Anyone |

**Request**
```json
{ "email": "agent@nexus.lk", "password": "…" }
```

**Response `200`**
```json
{
  "message": "Login successful",
  "accessToken": "eyJhbGciOi…",
  "tokenType": "Bearer",
  "userId": "00000000-0000-0000-0000-000000000006",
  "fullName": "Dev Agent",
  "email": "agent@nexus.lk",
  "role": "AGENT"
}
```

**Errors:** `401` wrong email or password → `{ "error": "Invalid email or password" }`

---

#### #2 `POST /api/agency-orders`

| | |
|---|---|
| **Assignee** | Sajan |
| **Who can call** | `MANUFACTURING_ADMIN` |
| **Saves to** | `agency_order`, `agency_order_item` |

Creates an order for one agency. Every order belongs to a SAP report (`report_id` is required in the database), so the demo uses a report from the seed data.

**Request**
```json
{
  "reportId": "uuid",
  "agencyId": "00000000-0000-0000-0000-0000000000a1",
  "items": [
    { "productId": "uuid", "requestedQty": 100 },
    { "productId": "uuid", "requestedQty": 50 }
  ]
}
```

**Response `201`**
```json
{
  "orderId": "uuid",
  "reportId": "uuid",
  "agencyId": "uuid",
  "status": "DRAFT",
  "createdBy": "uuid",
  "createdAt": "2026-12-21T09:00:00+05:30",
  "items": [
    { "orderItemId": "uuid", "productId": "uuid", "requestedQty": 100, "allocatedQty": 0 }
  ]
}
```

**Rules**
- `items` must have at least one line; each `requestedQty` > 0.
- The same product must not appear twice.
- `createdBy` = logged-in user.

**Errors:** `400` empty items or qty ≤ 0 · `404` report, agency or product not found

---

#### #3 `PATCH /api/agency-orders/{orderId}/confirm`

| | |
|---|---|
| **Assignee** | Sajan |
| **Who can call** | `MANUFACTURING_ADMIN` |
| **Saves to** | `agency_order` |

**Request:** no body

**Response `200`:** the order (same shape as #2) with `"status": "CONFIRMED"`

**Errors:** `404` order not found · `409` order is not `DRAFT`

---

#### #4 `POST /api/warehouse-handovers`

| | |
|---|---|
| **Assignee** | Sajan |
| **Who can call** | `MANUFACTURING_ADMIN` |
| **Saves to** | `warehouse_handover`, `warehouse_handover_item` |
| **Also changes** | `agency_order` → `HANDED_OVER` (own table) |

Sends one or more confirmed orders to a warehouse. Created directly as `SENT` for the demo.

**Request**
```json
{
  "warehouseId": "00000000-0000-0000-0000-0000000000b1",
  "orderIds": ["uuid"]
}
```

**Response `201`**
```json
{
  "handoverId": "uuid",
  "handoverReference": "HO-20261221-001",
  "reportId": "uuid",
  "warehouseId": "uuid",
  "status": "SENT",
  "sentAt": "2026-12-21T09:10:00+05:30",
  "items": [
    { "handoverItemId": "uuid", "orderItemId": "uuid", "productId": "uuid", "quantity": 100 }
  ]
}
```

**Rules**
- Every order must be `CONFIRMED` and from the same SAP report.
- One handover item per order item; `quantity` = `requestedQty`.
- `handoverReference` is generated by the backend.
- `handedOverBy` = logged-in user.

**Errors:** `400` empty `orderIds` or orders from different reports · `404` warehouse or order not found · `409` an order is not `CONFIRMED`

---

### Step 2 — Warehouse receives the goods and sets them aside per agency

---

#### #5 `GET /api/warehouse/handovers?status=SENT`

| | |
|---|---|
| **Assignee** | Hasuni |
| **Who can call** | `WAREHOUSE_ADMIN`, `WAREHOUSE_SUPERVISOR` |
| **Reads** | `warehouse_handover` (Sajan's table) |

Returns handovers for **the logged-in user's warehouse** only. `status` is optional.

**Response `200`:** a list of handovers (same shape as #4 response).

---

#### #6 `PATCH /api/warehouse/handovers/{handoverId}/receive`

| | |
|---|---|
| **Assignee** | Hasuni |
| **Who can call** | `WAREHOUSE_ADMIN` |
| **Changes** | `warehouse_handover` → `RECEIVED`, sets `receivedBy`, `receivedAt` — **asks Sajan's code** |

**Request:** no body

**Response `200`:** the handover with `"status": "RECEIVED"`, `receivedBy`, `receivedAt`

**Errors:** `403` handover belongs to another warehouse · `404` not found · `409` not `SENT`

---

#### #7 `POST /api/warehouse/allocations`

| | |
|---|---|
| **Assignee** | Hasuni |
| **Who can call** | `WAREHOUSE_ADMIN` |
| **Saves to** | `dispatch_allocation`, `dispatch_allocation_item` (and `dispatch_schedule` if needed) |
| **Also changes** | `agency_order_item.allocated_qty` — **asks Sajan's code** |

Sets goods aside for one agency order. The database needs every allocation to belong to a dispatch schedule, so **the backend finds or creates the schedule** for this handover and date (status `PUBLISHED`). The demo has no separate "create schedule" screen.

**Request**
```json
{
  "handoverId": "uuid",
  "orderId": "uuid",
  "pickupScheduledAt": "2026-12-21T14:00:00+05:30",
  "loadingBay": "BAY-2",
  "items": [
    { "orderItemId": "uuid", "allocatedQty": 100 }
  ]
}
```

**Response `201`**
```json
{
  "dispatchAllocationId": "uuid",
  "scheduleId": "uuid",
  "orderId": "uuid",
  "agencyId": "uuid",
  "status": "PENDING",
  "pickupScheduledAt": "2026-12-21T14:00:00+05:30",
  "loadingBay": "BAY-2",
  "items": [
    { "allocationItemId": "uuid", "orderItemId": "uuid", "productId": "uuid", "allocatedQty": 100, "loadedQty": null, "receivedQty": null }
  ]
}
```

**Rules**
- The handover must be `RECEIVED` and contain this order.
- `allocatedQty` > 0 and not more than the handed-over quantity.
- `agencyId` is taken from the order.

**Errors:** `400` qty invalid · `404` handover, order or item not found · `409` handover not `RECEIVED`

---

#### #8 `GET /api/agency/allocations?status=PENDING`

| | |
|---|---|
| **Assignee** | Hasuni |
| **Who can call** | `AGENCY_MANAGER` |
| **Reads** | `dispatch_allocation` |

Returns allocations for **the logged-in manager's agency** only, with warehouse name, pickup time and items (include `productName`). `status` is optional.

**Response `200`:** a list (same shape as #7 response, plus `warehouseName` and `productName` on each item).

---

### Step 3 — Agency brings the goods home and plans the delivery

---

#### #9 `POST /api/shipment-trips`

| | |
|---|---|
| **Assignee** | Madusha |
| **Who can call** | `AGENCY_MANAGER` |
| **Saves to** | `shipment_trip` |

Sends an agency lorry and driver to collect an allocation from the warehouse.

**Request**
```json
{
  "dispatchAllocationId": "uuid",
  "vehicleId": "uuid",
  "driverId": "uuid",
  "expectedPickupAt": "2026-12-21T14:00:00+05:30"
}
```

**Response `201`**
```json
{
  "shipmentTripId": "uuid",
  "dispatchAllocationId": "uuid",
  "vehicleId": "uuid",
  "driverId": "uuid",
  "status": "SCHEDULED",
  "expectedPickupAt": "2026-12-21T14:00:00+05:30",
  "pickedUpAt": null,
  "arrivedAt": null
}
```

**Rules**
- The allocation must belong to the manager's agency and be `PENDING`.
- Vehicle and driver must belong to the same agency; the vehicle must be `AVAILABLE`.
- `scheduledBy` = logged-in user.

**Errors:** `403` allocation, vehicle or driver from another agency · `404` not found · `409` allocation not `PENDING`, or vehicle not available

---

#### #10 `POST /api/warehouse/shipment-trips/{shipmentTripId}/pickup`

| | |
|---|---|
| **Assignee** | Hasuni |
| **Who can call** | `WAREHOUSE_SUPERVISOR`, `WAREHOUSE_ADMIN` |
| **Saves to** | `pickup_confirmation`; `dispatch_allocation` → `PICKED_UP`; items `loadedQty` |
| **Also changes** | `shipment_trip` → `IN_TRANSIT`, `pickedUpAt` — **asks Madusha's code** · `agency_order` → `DISPATCHED` — **asks Sajan's code** |

The supervisor confirms the agency lorry has loaded and left.

**Request**
```json
{
  "items": [
    { "allocationItemId": "uuid", "loadedQty": 100 }
  ],
  "signatureUrl": "https://…/signature.png",
  "remarks": "Loaded at bay 2"
}
```
`signatureUrl` and `remarks` are optional. If `items` is left out, `loadedQty` = `allocatedQty` for every line.

**Response `201`**
```json
{
  "pickupConfirmationId": "uuid",
  "shipmentTripId": "uuid",
  "confirmedBy": "uuid",
  "confirmedAt": "2026-12-21T14:20:00+05:30",
  "allocationStatus": "PICKED_UP",
  "shipmentTripStatus": "IN_TRANSIT"
}
```

**Rules**
- `loadedQty` between 0 and `allocatedQty`.
- Only one pickup confirmation per lorry trip.

**Errors:** `400` qty invalid · `403` allocation from another warehouse · `404` not found · `409` lorry trip not `SCHEDULED`, or already confirmed

---

#### #11 `PATCH /api/shipment-trips/{shipmentTripId}/arrived`

| | |
|---|---|
| **Assignee** | Madusha |
| **Who can call** | `AGENCY_MANAGER` |
| **Saves to** | `shipment_trip` → `ARRIVED`, `arrivedAt` |
| **Also changes** | allocation → `DELIVERED`, items `receivedQty`; agency stock goes up with a `RECEIVED` movement — **asks Hasuni's code** |

**Request** (optional — leave out to receive everything that was loaded)
```json
{
  "items": [
    { "allocationItemId": "uuid", "receivedQty": 98 }
  ]
}
```

**Response `200`**
```json
{
  "shipmentTripId": "uuid",
  "status": "ARRIVED",
  "arrivedAt": "2026-12-21T16:05:00+05:30",
  "stockAdded": [
    { "productId": "uuid", "productName": "…", "quantity": 98, "quantityOnHand": 248 }
  ]
}
```

**Rules**
- `receivedQty` between 0 and `loadedQty`.
- Stock movement: `movementType = RECEIVED`, `referenceType = SHIPMENT_TRIP`, `referenceId = shipmentTripId`.
- Any shortage (received < loaded) is only shown for now; recording it as a discrepancy comes later.

**Errors:** `400` qty invalid · `403` other agency's trip · `404` not found · `409` not `IN_TRANSIT`

---

#### #12 `POST /api/trips`

| | |
|---|---|
| **Assignee** | Madusha |
| **Who can call** | `AGENCY_MANAGER` |
| **Saves to** | `delivery_trip`, `trip_stop`, `outlet_allocation`, `outlet_allocation_item` |

Creates a delivery trip with its shops in order, and what each shop gets. The quantities are stored in `outlet_allocation` (linked to each stop), so the agent and the delivery summary can use them.

**Request**
```json
{
  "agentId": "00000000-0000-0000-0000-000000000006",
  "vehicleId": "uuid",
  "driverId": "uuid",
  "tripDate": "2026-12-22",
  "stops": [
    {
      "outletId": "uuid",
      "stopSequence": 1,
      "plannedArrivalAt": "2026-12-22T09:30:00+05:30",
      "items": [ { "productId": "uuid", "quantity": 20 } ]
    },
    {
      "outletId": "uuid",
      "stopSequence": 2,
      "plannedArrivalAt": "2026-12-22T10:15:00+05:30",
      "items": [ { "productId": "uuid", "quantity": 15 } ]
    }
  ]
}
```
`driverId` and `plannedArrivalAt` are optional.

**Response `201`:** the trip in the same shape as `GET /api/trips/today` (#13), with each stop also showing its `items`.

**Rules**
- Agent, vehicle and driver must belong to the manager's agency.
- `tripDate` is today or later.
- `stopSequence` values are 1, 2, 3… with no gaps or repeats; each outlet only once.
- Total quantity per product must not be more than the agency's stock on hand.
- Trip starts as `PLANNED`; stops as `PENDING`; outlet allocations as `CONFIRMED`.

**Errors:** `400` bad sequence, empty stops, qty ≤ 0, or not enough stock · `403` agent/vehicle/driver from another agency · `404` not found

---

### Step 4 — Agent delivers to the shops (mobile app)

Trip tables belong to Madusha. Eranjana's endpoints change **only the status and time fields** on `delivery_trip` and `trip_stop`. Madusha reviews these PRs.

---

#### #13 `GET /api/trips/today` ✅ Done

| | |
|---|---|
| **Assignee** | Madusha |
| **Who can call** | `AGENT` (own trips), `AGENCY_MANAGER` (agency's trips) |

**Response `200`**
```json
[
  {
    "tripId": "uuid",
    "agencyId": "uuid",
    "agentId": "uuid",
    "driverId": "uuid",
    "vehicleId": "uuid",
    "scheduledBy": "uuid",
    "tripDate": "2026-12-21",
    "status": "PLANNED",
    "startedAt": null,
    "endedAt": null,
    "stops": [
      {
        "tripStopId": "uuid",
        "tripId": "uuid",
        "outletId": "uuid",
        "stopSequence": 1,
        "plannedArrivalAt": "2026-12-21T09:30:00+05:30",
        "actualArrivalAt": null,
        "completedAt": null,
        "status": "PENDING",
        "failureReason": null
      }
    ]
  }
]
```
**To add later (Madusha):** `outletName`, `outletAddress` and `items` on each stop, so the app can show them.

---

#### #14 `PATCH /api/trips/{tripId}/start`

| | |
|---|---|
| **Assignee** | Eranjana |
| **Who can call** | `AGENT` (own trip only) |
| **Changes** | `delivery_trip` → `IN_PROGRESS`, `startedAt` = now |

**Request:** no body

**Response `200`:** the trip (same shape as #13) with `"status": "IN_PROGRESS"`

**Rules**
- The agent must be checked in for today (`agent_day_shift` exists and has no check-out).
- Trip date must be today.

**Errors:** `403` not this agent's trip · `404` not found · `409` trip not `PLANNED`, not today, or agent not checked in

---

#### #15 `PATCH /api/trips/{tripId}/stops/{stopId}/status`

| | |
|---|---|
| **Assignee** | Eranjana |
| **Who can call** | `AGENT` (own trip only) |
| **Changes** | `trip_stop` status and times; `outlet_allocation` and items |
| **Also changes** | on `COMPLETED`, agency stock goes down with a `DELIVERED` movement — **asks Hasuni's code** |

The `UpdateTripStopStatusRequest` class already exists in `trip/dto` — extend it to this shape.

**Request — arrived**
```json
{ "status": "ARRIVED" }
```

**Request — delivered**
```json
{
  "status": "COMPLETED",
  "items": [ { "productId": "uuid", "deliveredQty": 20 } ]
}
```
If `items` is left out, everything planned for the stop counts as delivered.

**Request — failed**
```json
{ "status": "FAILED", "failureReason": "Shop closed" }
```

**Response `200`:** the stop (same shape as a stop in #13)

**Allowed changes**

| From | To | Sets |
|---|---|---|
| `PENDING` | `ARRIVED` | `actualArrivalAt` = now |
| `ARRIVED` | `COMPLETED` | `completedAt` = now; `deliveredQty` on items; outlet allocation `DELIVERED` (or `PARTIALLY_DELIVERED` if less than planned) |
| `PENDING` or `ARRIVED` | `FAILED` | `failureReason` (required); outlet allocation `FAILED` |

**Rules**
- Trip must be `IN_PROGRESS`.
- `COMPLETED` needs a proof of delivery for this stop first (#16).
- `deliveredQty` between 0 and the planned quantity.
- Stock movement: `movementType = DELIVERED`, `referenceType = TRIP_STOP`, `referenceId = stopId`.

**Errors:** `400` missing `failureReason`, unknown status, or bad qty · `403` not this agent's trip · `404` trip or stop not found (or the stop is not on this trip) · `409` change not allowed from current status, trip not in progress, or proof missing

---

#### #16 `POST /api/trips/{tripId}/stops/{stopId}/proof`

| | |
|---|---|
| **Assignee** | Eranjana |
| **Who can call** | `AGENT` (own trip only) |
| **Saves to** | `proof_of_delivery` |

The app uploads the signature and photo files first (to storage the team agrees on) and sends the links here. File upload itself is out of this contract.

**Request**
```json
{
  "receiverName": "K. Perera",
  "signatureUrl": "https://…/signature.png",
  "photoUrl": "https://…/photo.jpg",
  "latitude": 7.209400,
  "longitude": 79.838400,
  "remarks": "Delivered in full"
}
```
`photoUrl`, `latitude`, `longitude` and `remarks` are optional. Latitude and longitude must be sent together.

**Response `201`**
```json
{
  "podId": "uuid",
  "tripStopId": "uuid",
  "capturedBy": "uuid",
  "receiverName": "K. Perera",
  "signatureUrl": "https://…/signature.png",
  "photoUrl": "https://…/photo.jpg",
  "latitude": 7.2094,
  "longitude": 79.8384,
  "deliveredAt": "2026-12-21T09:42:00+05:30",
  "remarks": "Delivered in full"
}
```

**Rules**
- Stop must be `ARRIVED`.
- Only one proof per stop.

**Errors:** `400` missing `receiverName` or `signatureUrl`, or only one of lat/lng · `403` not this agent's trip · `404` not found · `409` stop not `ARRIVED`, or proof already exists

---

#### #17 `PATCH /api/trips/{tripId}/complete`

| | |
|---|---|
| **Assignee** | Eranjana |
| **Who can call** | `AGENT` (own trip only) |
| **Changes** | `delivery_trip` → `COMPLETED`, `endedAt` = now |

**Request:** no body

**Response `200`:** the trip (same shape as #13) with `"status": "COMPLETED"`

**Rules:** trip is `IN_PROGRESS` and **every stop** is `COMPLETED`, `FAILED` or `SKIPPED`.

**Errors:** `403` not this agent's trip · `404` not found · `409` trip not in progress, or stops still open (message lists how many)

---

#### #18 `POST /api/trips/{tripId}/report`

| | |
|---|---|
| **Assignee** | Eranjana |
| **Who can call** | `AGENT` (own trip only) |
| **Saves to** | `trip_report` |

**Request**
```json
{
  "summary": "All stops completed. Stop 2 failed - shop closed.",
  "reportUrl": null
}
```
At least one of `summary` or `reportUrl` is required.

**Response `201`**
```json
{
  "tripReportId": "uuid",
  "tripId": "uuid",
  "submittedBy": "uuid",
  "summary": "All stops completed. Stop 2 failed - shop closed.",
  "reportUrl": null,
  "submittedAt": "2026-12-21T17:00:00+05:30"
}
```

**Rules:** trip is `COMPLETED`; only one report per trip.

**Errors:** `400` both fields empty · `403` not this agent's trip · `404` not found · `409` trip not completed, or report already sent

---

### Step 5 — Results go back to the manufacturer

These two endpoints **only read** data. Nothing new is stored.

---

#### #19 `GET /api/manufacturer/agency-orders/{orderId}/tracking`

| | |
|---|---|
| **Assignee** | Sajan |
| **Who can call** | `MANUFACTURING_ADMIN` |
| **Reads** | order, handover, allocation, lorry trip (everyone's tables) |

Shows where one order is now, as a timeline.

**Response `200`**
```json
{
  "orderId": "uuid",
  "agencyId": "uuid",
  "agencyName": "AG-DEV-01",
  "currentStatus": "DISPATCHED",
  "timeline": [
    { "step": "ORDER_CREATED",       "at": "2026-12-21T09:00:00+05:30" },
    { "step": "ORDER_CONFIRMED",     "at": "2026-12-21T09:05:00+05:30" },
    { "step": "SENT_TO_WAREHOUSE",   "at": "2026-12-21T09:10:00+05:30", "reference": "HO-20261221-001" },
    { "step": "WAREHOUSE_RECEIVED",  "at": "2026-12-21T11:00:00+05:30" },
    { "step": "PICKED_UP",           "at": "2026-12-21T14:20:00+05:30" },
    { "step": "ARRIVED_AT_AGENCY",   "at": "2026-12-21T16:05:00+05:30" }
  ],
  "items": [
    { "productId": "uuid", "productName": "…", "requestedQty": 100, "allocatedQty": 100, "loadedQty": 100, "receivedQty": 98 }
  ]
}
```
Steps not reached yet are left out of `timeline`.

**Errors:** `404` order not found

---

#### #20 `GET /api/manufacturer/delivery-summary?from=2026-12-01&to=2026-12-31&agencyId=…`

| | |
|---|---|
| **Assignee** | Madusha |
| **Who can call** | `MANUFACTURING_ADMIN` |
| **Reads** | `delivery_trip`, `trip_stop`, `outlet_allocation_item`, `proof_of_delivery` |

How much reached the shops, per agency and product. `from` and `to` are required; `agencyId` is optional.

**Response `200`**
```json
{
  "from": "2026-12-01",
  "to": "2026-12-31",
  "agencies": [
    {
      "agencyId": "uuid",
      "agencyName": "AG-DEV-01",
      "tripsCompleted": 4,
      "stopsCompleted": 11,
      "stopsFailed": 1,
      "products": [
        { "productId": "uuid", "productName": "…", "plannedQty": 300, "deliveredQty": 285 }
      ]
    }
  ]
}
```

**Rules:** counts trips by `tripDate` within the range; only trips that are `COMPLETED`.

**Errors:** `400` missing dates or `from` after `to`

---

## 6. Service methods each owner must provide

When someone else's endpoint changes your table, they call one of these methods in your service.

| Owner | Method (suggested name) | Called by |
|---|---|---|
| Sajan | `HandoverService.markReceived(handoverId, userId)` | Hasuni (#6) |
| Sajan | `AgencyOrderService.addAllocatedQty(orderItemId, qty)` | Hasuni (#7) |
| Sajan | `AgencyOrderService.markDispatched(orderId)` | Hasuni (#10) |
| Hasuni | `AllocationService.markDelivered(allocationId, receivedQtys)` | Madusha (#11) |
| Hasuni | `AgencyStockService.addStock(agencyId, productId, qty, reference, userId)` | Madusha (#11) |
| Hasuni | `AgencyStockService.removeStock(agencyId, productId, qty, reference, userId)` | Eranjana (#15) |
| Madusha | `ShipmentTripService.markPickedUp(shipmentTripId)` | Hasuni (#10) |

Each method checks the status itself and throws `ConflictException` if the change is not allowed.

---

## 7. Build order

1. **Start now on seed data, all at the same time**
    - Eranjana: #14 → #16 → #15 → #17 → #18 (the seed already has a trip for `agent@nexus.lk`; change its date to today to test)
    - Sajan: #2 → #3 → #4, plus the service methods in section 6
    - Hasuni: #5 → #6 → #7 → #8 → #10, plus the service methods in section 6
    - Madusha: #9 → #11 → #12, plus `ShipmentTripService.markPickedUp`
2. **Join the steps:** run the whole flow once with fresh data from #2 to #18.
3. **Last:** #19 (Sajan) and #20 (Madusha), because they read everyone's data.

---

## 8. Not in this version (add later)

- SAP file upload and review
- Dispatch schedule screens and supervisor loading steps (`READY_FOR_PICKUP`)
- Agency accept/reject of an allocation (`dispatch_review`)
- Lorry statuses `AT_WAREHOUSE` and `LOADED`; shortage and damage records (`dispatch_discrepancy`)
- Driver, vehicle and maintenance management
- Next orders, delivery issues, location tracking, notifications
- File upload for signatures and photos