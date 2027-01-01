
# Nexus API Contract: Main Delivery Flow

Team Nexus · nexus-server · **Version 2** · updated 2027-01-01

This contract covers the endpoints that move one order through the system:

**Manufacturer → Warehouse → Agency → Agent → back to Manufacturer**

Status legend: **Built** = implemented or in an open PR · **To do** = not implemented · **Planned** = design agreed, not started

---

## 1. Endpoint overview

### 1.1 Main flow

| # | Endpoint | Owner | Status |
|---|---|---|---|
| 1 | `POST /api/auth/login` | Sajan | Built |
| 2 | `POST /api/manufacturer/sap-reports/{reportId}/generate-orders` | Sajan | Built |
| 3 | `PATCH /api/manufacturer/agency-orders/{orderId}/confirm` | Sajan | Built |
| 4 | `POST /api/warehouse-handovers` | Sajan / Madusha | Built |
| 5 | `GET /api/warehouse/handovers` | Hasuni | Built (by Madusha) |
| 6 | `PATCH /api/warehouse/handovers/{handoverId}/receive` | Hasuni | Built (by Madusha; also does #7 for the handover) |
| 7 | `POST /api/warehouse/allocations` | Hasuni | Done inside #6; a separate endpoint is only needed for changes |
| 8 | `GET /api/agency/allocations` | Hasuni | Built (by Madusha) |
| 8b | `POST /api/agency/allocations/{id}/review` | Madusha | Built |
| 9 | `POST /api/shipment-trips` | Madusha | Built |
| 10 | `POST /api/warehouse/shipment-trips/{id}/pickup` | Hasuni | Built (by Madusha) |
| 11 | `PATCH /api/shipment-trips/{id}/arrived` | Madusha | Built |
| 12 | `POST /api/trips` | Madusha | Built |
| 13 | `GET /api/trips/today` | Madusha | Built |
| 14 | `PATCH /api/trips/{tripId}/start` | Eranjana | To do |
| 15 | `PATCH /api/trips/{tripId}/stops/{stopId}/status` | Eranjana | To do |
| 16 | `POST /api/trips/{tripId}/stops/{stopId}/proof` | Eranjana | To do |
| 17 | `PATCH /api/trips/{tripId}/complete` | Eranjana | To do |
| 18 | `POST /api/trips/{tripId}/report` | Eranjana | To do |
| 19 | `GET /api/manufacturer/agency-orders/{orderId}/tracking` | Sajan | To do |
| 20 | `GET /api/manufacturer/delivery-summary` | Madusha | To do |

### 1.2 Agency management and lists (all built, Madusha)

| Endpoint | Purpose |
|---|---|
| `GET /api/agency/drivers?active=` | List drivers |
| `POST /api/agency/drivers` | Add a driver |
| `PATCH /api/agency/drivers/{driverId}` | Edit or deactivate a driver |
| `GET /api/agency/vehicles` | List vehicles |
| `POST /api/agency/vehicles` | Add a vehicle |
| `PATCH /api/agency/vehicles/{vehicleId}` | Edit a vehicle or change its status |
| `GET /api/agency/agents?activeOnly=` | The agency's agents (trip planner dropdown) |
| `GET /api/agency/outlets?activeOnly=` | Shops in the agency's areas (trip stops) |
| `GET /api/agency/stock?inStockOnly=` | The agency's stock with available quantity (trip items) |
| `GET /api/manufacturer/agency-orders?status=` | Orders for the "send to warehouse" page (`CONFIRMED` = still sendable) |
| `GET /api/manufacturer/warehouses` | Active warehouses a handover can go to |
| `GET /api/warehouse/shipment-trips?status=` | Agency lorries coming to my warehouse (supervisor's pickup list) |
| `GET /api/shipment-trips` | The agency's lorry trips |
| `GET /api/trips?date=` | Delivery trips for a date, or all |
| `GET /api/trips/{tripId}` | One delivery trip with stops and items |

### 1.3 Vehicle pass (planned)

| Endpoint | Owner |
|---|---|
| `POST /api/shipment-trips` creates the vehicle pass (`agentId` is done) | Madusha |
| `GET /api/shipment-trips/{id}/pass` | Madusha |
| `GET /api/warehouse/vehicle-passes` | Hasuni |
| `PATCH /api/warehouse/vehicle-passes/{id}/issue` | Hasuni |
| `PATCH /api/warehouse/vehicle-passes/{id}/verify` | Hasuni |
| `PATCH /api/warehouse/vehicle-passes/{id}/cancel` | Hasuni |

---

## 2. Rules every endpoint follows

### 2.1 Base URL and login

- Local: `http://localhost:8080` · Swagger: `/swagger-ui.html` · OpenAPI JSON: `/v3/api-docs`
- Every endpoint except login needs `Authorization: Bearer <accessToken>`.
- The logged-in user comes from the token. **Never send your own `userId`, `agencyId` or `warehouseId` in a body.**

### 2.2 Formats

| Thing | Format | Example |
|---|---|---|
| IDs | UUID | `"00000000-0000-0000-0000-0000000000a1"` |
| Date | `YYYY-MM-DD` | `"2026-12-22"` |
| Date and time | ISO 8601 with offset | `"2026-12-22T09:30:00+05:30"` |
| Status values | UPPER_CASE, as in the database | `"ACCEPTED"` |
| JSON fields | camelCase | `dispatchAllocationId` |

"Today" always means today in Sri Lanka (`Asia/Colombo`, `AppTime.today()`).

### 2.3 Success codes

- `200 OK`: read, or status changed
- `201 Created`: a new record was created

### 2.4 Errors

All errors (except login and field validation) return `ApiErrorResponse`:

```json
{
  "timestamp": "2026-12-21T10:15:00+05:30",
  "status": 409,
  "error": "Conflict",
  "message": "Allocation is ACCEPTED and was already reviewed",
  "path": "/api/agency/allocations/…/review"
}
```

| Code | Meaning | Thrown as |
|---|---|---|
| 400 | Wrong or missing data, broken JSON, bad parameter | `BadRequestException` |
| 401 | Not logged in / token expired (empty body) | Spring Security |
| 403 | Logged in, but not allowed (wrong role, another agency's or warehouse's record) | `AccessDeniedException` |
| 404 | Record does not exist | `ResourceNotFoundException` |
| 409 | Record is in the wrong status, or a duplicate | `ConflictException` |
| 500 | Unexpected error (logged; generic message) | any other exception |

Field validation (`@Valid`) returns a map of field → message:

```json
{ "vehicleId": "vehicleId is required" }
```

### 2.5 Changing another module's table

Never write another module's repository. Call the owner's **service method** (section 6).

---

## 3. Roles and test users

| Role | Login | Used in |
|---|---|---|
| `MANUFACTURING_ADMIN` | `mfgadmin@nexus.lk` | Generate agency orders, confirm orders, send handover |
| `WAREHOUSE_ADMIN` | `warehouseadmin@nexus.lk` | See handovers, schedules |
| `WAREHOUSE_SUPERVISOR` | `supervisor@nexus.lk` | See handovers, **confirm pickup** |
| `AGENCY_MANAGER` | `agencymanager@nexus.lk` | Allocations, fleet, lorry trips, delivery trips |
| `AGENT` | `agent@nexus.lk` | Today's trip |

Seed IDs: warehouse `WH-DEV-01` = `…0000000000b1` · agency `AG-DEV-01` = `…0000000000a1` · agent = `…000000000006`.

---

## 4. Status changes through the flow

| Step | Table | Change | Endpoint |
|---|---|---|---|
| Agency orders generated | `agency_order` | new orders → `DRAFT` | #2 |
| Order confirmed | `agency_order` | `DRAFT` → `CONFIRMED` | #3 |
| Sent to warehouse | `warehouse_handover` | → `SENT` | #4 |
| | `agency_order` | `CONFIRMED` → `HANDED_OVER` | #4 |
| Warehouse accepts | `warehouse_handover` | `SENT` → `RECEIVED` | #6 (to do) |
| Goods set aside | `dispatch_allocation` | → `PENDING` | #7 (to do) |
| Agency reviews | `dispatch_allocation` | `PENDING` → `ACCEPTED` / `REJECTED` | #8b |
| | `dispatch_review` | new row | #8b |
| Lorry sent | `shipment_trip` | → `SCHEDULED` | #9 |
| | `vehicle` | `AVAILABLE` → `ON_TRIP` | #9 |
| Pickup confirmed | `shipment_trip` | `SCHEDULED` → `IN_TRANSIT` | #10 |
| | `dispatch_allocation` | `ACCEPTED` → `PICKED_UP`, items `loaded_qty` | #10 |
| | `agency_order` | `HANDED_OVER` → `DISPATCHED` | #10 |
| | `pickup_confirmation` | new row | #10 |
| Lorry arrives | `shipment_trip` | `IN_TRANSIT` → `ARRIVED` | #11 |
| | `dispatch_allocation` | `PICKED_UP` → `DELIVERED`, items `received_qty` | #11 |
| | `agency_inventory` | stock up, `RECEIVED` movement | #11 |
| | `vehicle` | `ON_TRIP` → `AVAILABLE` | #11 |
| Delivery trip planned | `delivery_trip` / `trip_stop` / `outlet_allocation` | → `PLANNED` / `PENDING` / `CONFIRMED` | #12 |
| Agent delivers | `trip_stop`, `delivery_trip` | … | #14–#17 (to do) |
| Manufacturer tracks order | related order, handover, allocation and shipment records | tracking information read | #19 (to do) |

---

## 5. Endpoint details

### #1 `POST /api/auth/login`

**Who:** anyone

**Request:**

```json
{
  "email": "…",
  "password": "…"
}
```

**200:**

`{ message, accessToken, tokenType, userId, fullName, email, role }`

**401:**

```json
{ "error": "Invalid email or password" }
```

---

### #2 `POST /api/manufacturer/sap-reports/{reportId}/generate-orders`

**Who:** `MANUFACTURING_ADMIN`

**Purpose:** Generate agency orders from an uploaded SAP report.

**Behavior:**
- The SAP report is identified by the `reportId` path variable.
- Generates one agency order for each agency represented in the SAP report.
- Newly generated agency orders have status `DRAFT`.
- These generated orders are subsequently confirmed using endpoint #3.
- The endpoint must not be confused with `POST /api/agency-orders`; the implemented route is under `/api/manufacturer/sap-reports/{reportId}`.

**Response:** Generated agency orders. Confirm the exact response DTO and HTTP status against the controller implementation before relying on a specific JSON response shape.

**Errors:** Authentication and authorization errors apply. The report must exist and be eligible for order generation; duplicate-generation and validation behavior must follow the service implementation.

---

### #3 `PATCH /api/manufacturer/agency-orders/{orderId}/confirm`

**Who:** `MANUFACTURING_ADMIN`

**Purpose:** Confirm an individual agency order generated from an SAP report.

**Path variable:**
- `orderId`: UUID of the agency order.

**Behavior:**
- Confirms the selected agency order.
- The individual order confirmation route is separate from report-wide confirmation.
- The backend also has a report-wide confirmation operation: `PATCH /api/manufacturer/sap-reports/{reportId}/confirm`.
- An order must be in an eligible status before it can be confirmed.

**Response:** Updated agency order. Confirm the exact response DTO and HTTP status against the controller implementation before relying on a specific JSON response shape.

**Errors:**
- `401` — not logged in or token expired.
- `403` — caller does not have the required role.
- `404` — agency order not found.
- `409` — order cannot be confirmed from its current status.

---

### #4 `POST /api/warehouse-handovers`

**Who:** `MANUFACTURING_ADMIN` · **Saves:** `warehouse_handover`, `warehouse_handover_item` · **Changes:** orders → `HANDED_OVER` · manufacturer reserved stock is deducted.

**Request**

```json
{
  "warehouseId": "00000000-0000-0000-0000-0000000000b1",
  "orderIds": [
    "20600000-0000-4000-8000-000000000001"
  ]
}
```

**201**

```json
{
  "handoverId": "uuid",
  "handoverReference": "HO-20261221-4F9A2C",
  "reportId": "uuid",
  "warehouseId": "uuid",
  "status": "SENT",
  "sentAt": "2026-12-21T21:30:00+05:30",
  "receivedAt": null,
  "items": [
    {
      "handoverItemId": "uuid",
      "orderId": "uuid",
      "agencyId": "uuid",
      "agencyName": "…",
      "productId": "uuid",
      "productName": "…",
      "quantity": 120
    }
  ]
}
```

**Rules:**
- Caller must be a `MANUFACTURING_ADMIN`.
- Every requested order must exist and have status `CONFIRMED`.
- All requested orders must belong to the same SAP report.
- Every `CONFIRMED` order belonging to that SAP report must be included in this handover. Partial handovers are not allowed.
- Manufacturer stock allocation must be completed before creating the handover.
- Each handover item's quantity must equal its `manufacturer_allocated_qty`, not the original requested quantity.
- Reserved manufacturer stock is deducted when the handover is created.
- Only one handover is allowed per SAP report.

**Errors:**
- `400` — orders belong to different SAP reports.
- `403` — caller is not a manufacturing admin.
- `404` — warehouse or order not found.
- `409` — an order is not `CONFIRMED`, not all `CONFIRMED` orders from the SAP report were included, manufacturer allocation is incomplete, stock is insufficient, or the SAP report already has a handover.

---

### #5 `GET /api/warehouse/handovers?status=SENT`

**Who:** `WAREHOUSE_ADMIN`, `WAREHOUSE_SUPERVISOR` · only **their** warehouse.

`status` optional: `DRAFT`, `SENT`, `RECEIVED`, `REJECTED`. `SENT` = waiting for the warehouse (**the alert**).

**200:** list of handovers (shape as #4), newest first.

**Errors:** 400 unknown status · 403 user has no warehouse.

---

### #6 `PATCH /api/warehouse/handovers/{handoverId}/receive`

**Who:** `WAREHOUSE_ADMIN` · only a handover sent to **their** warehouse.

**Body:** `scheduledDate` (not in the past), `pickupScheduledAt` (must fall on `scheduledDate`, Sri Lanka time), `loadingBay` (required, max 20 characters).

**One transaction:** the handover goes `SENT` → `RECEIVED` (with who and when) · a `PUBLISHED` dispatch schedule is made · every agency order in the handover gets a `PENDING` allocation, with `allocatedQty` = the handover quantity.

**200:** `{ handover, scheduleId, allocationIds }` · `handover` has the shape of #4 (each item also has `orderItemId`).

**Errors:** 400 date in the past, pickup on another day, blank bay · 403 not a warehouse admin, or another warehouse's handover · 404 handover not found · 409 handover is not `SENT`, or an order already has an allocation.

---

### #8 `GET /api/agency/allocations?status=PENDING`

**Who:** `AGENCY_MANAGER` · only **their** agency.

`status` optional: `PENDING`, `ACCEPTED`, `REJECTED`, `READY_FOR_PICKUP`, `PICKED_UP`, `DELIVERED`, `CANCELLED`.

**200**

```json
[
  {
    "dispatchAllocationId": "uuid",
    "orderId": "uuid",
    "warehouseId": "uuid",
    "scheduledDate": "2026-12-12",
    "pickupScheduledAt": "2026-12-22T09:00:00+05:30",
    "loadingBay": "BAY-03",
    "status": "PENDING",
    "notes": "…",
    "shipmentTripId": null,
    "items": [
      {
        "allocationItemId": "uuid",
        "productId": "uuid",
        "productName": "…",
        "allocatedQty": 50,
        "loadedQty": null,
        "receivedQty": null
      }
    ]
  }
]
```

`shipmentTripId` is the agency lorry already sent for it, or `null`.

---

### #8b `POST /api/agency/allocations/{dispatchAllocationId}/review`

**Who:** `AGENCY_MANAGER` · **Saves:** `dispatch_review` · **Changes:** allocation status (through `DispatchAllocationService`)

**Request**

```json
{
  "outcome": "ACCEPTED",
  "comments": null
}
```

`outcome`: `ACCEPTED` → allocation `ACCEPTED` · `REJECTED` → `REJECTED` · `CHANGE_REQUESTED` → stays `PENDING`.

`comments` required unless `ACCEPTED`.

**201**

```json
{
  "reviewId": "uuid",
  "dispatchAllocationId": "uuid",
  "outcome": "ACCEPTED",
  "comments": null,
  "reviewedAt": "…",
  "allocationStatus": "ACCEPTED"
}
```

**Errors:** 400 missing comments / unknown outcome · 403 another agency · 404 not found · 409 already reviewed (not `PENDING`).

---

### #9 `POST /api/shipment-trips`

**Who:** `AGENCY_MANAGER` · **Saves:** `shipment_trip` · **Changes:** vehicle → `ON_TRIP`

**Request**

```json
{
  "dispatchAllocationId": "uuid",
  "vehicleId": "uuid",
  "driverId": "uuid",
  "agentId": "uuid",
  "expectedPickupAt": "2026-12-22T09:00:00+05:30"
}
```

`expectedPickupAt` optional, not in the past.

**201**

```json
{
  "shipmentTripId": "uuid",
  "dispatchAllocationId": "uuid",
  "vehicleId": "uuid",
  "driverId": "uuid",
  "agentId": "uuid",
  "scheduledBy": "uuid",
  "status": "SCHEDULED",
  "expectedPickupAt": "…",
  "pickedUpAt": null,
  "arrivedAt": null
}
```

**Rules:** allocation, vehicle, driver and agent belong to my agency · allocation is `PENDING`, `ACCEPTED` or `READY_FOR_PICKUP` · one lorry per allocation · vehicle active and `AVAILABLE` · driver active · agent account `ACTIVE`.

**Errors:** 400 missing field / date in the past · 403 another agency · 404 not found · 409 allocation not sendable, lorry already scheduled, vehicle not available, driver inactive, agent inactive.

---

### #10 `POST /api/warehouse/shipment-trips/{shipmentTripId}/pickup`

**Who:** `WAREHOUSE_SUPERVISOR` only (`pickup_confirmation.confirmed_by` is a supervisor)

**Saves:** `pickup_confirmation` · **Changes:** lorry → `IN_TRANSIT`, allocation → `PICKED_UP` + `loaded_qty`, order → `DISPATCHED`

**Request** (optional; leave out to load everything allocated)

```json
{
  "items": [
    {
      "allocationItemId": "uuid",
      "loadedQty": 45
    }
  ],
  "signatureUrl": "https://…",
  "remarks": "Loaded at bay 3"
}
```

**201**

```json
{
  "pickupConfirmationId": "uuid",
  "shipmentTripId": "uuid",
  "confirmedBy": "uuid",
  "shipmentTripStatus": "IN_TRANSIT",
  "allocationStatus": "PICKED_UP",
  "orderStatus": "DISPATCHED"
}
```

**Rules:** allocation belongs to the supervisor's warehouse · the agency has accepted it (`ACCEPTED` or `READY_FOR_PICKUP`) · lorry is `SCHEDULED` · 0 ≤ `loadedQty` ≤ `allocatedQty` · one pickup per lorry.

**Errors:** 400 bad quantity / item not in allocation / item twice · 403 not a supervisor, or another warehouse · 404 not found · 409 not accepted by agency, lorry not `SCHEDULED`, already confirmed.

---

### #11 `PATCH /api/shipment-trips/{shipmentTripId}/arrived`

**Who:** `AGENCY_MANAGER`

**Changes (one transaction):** lorry → `ARRIVED` · allocation → `DELIVERED` + `received_qty` · agency stock up + `RECEIVED` movement (`reference_type = DISPATCH_ALLOCATION`) · vehicle → `AVAILABLE`

**Request** (optional; list only items that arrived short)

```json
{
  "items": [
    {
      "allocationItemId": "uuid",
      "receivedQty": 48
    }
  ]
}
```

**200**

```json
{
  "trip": {
    "shipmentTripId": "uuid",
    "status": "ARRIVED",
    "arrivedAt": "…",
    "…": "…"
  },
  "stockAdded": [
    {
      "productId": "uuid",
      "quantityReceived": 48,
      "quantityOnHand": 148
    }
  ]
}
```

**Rules:** lorry belongs to my agency and is `IN_TRANSIT` · allocation is `PICKED_UP` · 0 ≤ `receivedQty` ≤ `loadedQty` · if `loaded_qty` is empty, the allocated quantity is used.

**Errors:** 400 bad quantity / unknown item / item twice · 403 another agency · 404 not found · 409 lorry not `IN_TRANSIT`, allocation not `PICKED_UP`.

---

### #12 `POST /api/trips`

**Who:** `AGENCY_MANAGER` · **Saves:** `delivery_trip`, `trip_stop`, `outlet_allocation`, `outlet_allocation_item`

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
      "items": [
        {
          "productId": "uuid",
          "quantity": 20
        }
      ]
    }
  ]
}
```

`driverId` and `plannedArrivalAt` optional. Stop order is set by the manager (no route optimisation yet).

**201:** the trip, same shape as #13.

**Rules:** date today or later · `stopSequence` exactly 1..n · no shop twice · no product twice in a stop · agent, vehicle, driver and shops (through their area) belong to my agency · vehicle active and not `UNDER_MAINTENANCE` / `OUT_OF_SERVICE` (`ON_TRIP` allowed: trip may be for a later day) · driver and shop active · enough free stock (on hand − reserved) summed over all stops. Stock is **checked, not reserved**.

**Errors:** 400 date / sequence / duplicates / missing fields · 403 another agency · 404 not found · 409 vehicle, driver or shop unusable, not enough stock.

---

### #13 `GET /api/trips/today`

**Who:** `AGENT` (own trips), `AGENCY_MANAGER` (agency's trips)

**200**

```json
[
  {
    "tripId": "uuid",
    "agencyId": "uuid",
    "agentId": "uuid",
    "driverId": "uuid",
    "vehicleId": "uuid",
    "scheduledBy": "uuid",
    "tripDate": "2026-12-22",
    "status": "PLANNED",
    "startedAt": null,
    "endedAt": null,
    "stops": [
      {
        "tripStopId": "uuid",
        "tripId": "uuid",
        "outletId": "uuid",
        "stopSequence": 1,
        "plannedArrivalAt": null,
        "actualArrivalAt": null,
        "completedAt": null,
        "status": "PENDING",
        "failureReason": null,
        "items": [
          {
            "productId": "uuid",
            "allocatedQty": 20,
            "deliveredQty": 0
          }
        ]
      }
    ]
  }
]
```

Stops are in visit order.

---

### #14 `PATCH /api/trips/{tripId}/start`

**Who:** `AGENT` — assigned agent only.

**Status:** To do. See implementation owner Eranjana.

---

### #15 `PATCH /api/trips/{tripId}/stops/{stopId}/status`

**Who:** `AGENT` — assigned agent only.

**Status:** To do. See implementation owner Eranjana.

---

### #16 `POST /api/trips/{tripId}/stops/{stopId}/proof`

**Who:** `AGENT` — assigned agent only.

**Status:** To do. See implementation owner Eranjana.

---

### #17 `PATCH /api/trips/{tripId}/complete`

**Who:** `AGENT` — assigned agent only.

**Status:** To do. See implementation owner Eranjana.

---

### #18 `POST /api/trips/{tripId}/report`

**Who:** `AGENT` — assigned agent only.

**Status:** To do. See implementation owner Eranjana.

---

### #19 `GET /api/manufacturer/agency-orders/{orderId}/tracking`

**Who:** `MANUFACTURING_ADMIN`

**Owner:** Sajan

**Status:** To do.

**Purpose:** Provide the manufacturer with the delivery progress of one agency order.

**Planned tracking sources:**
- `AgencyOrder` — order identity and current order status.
- `WarehouseHandover` — whether the order has been sent to the warehouse and the handover reference/status.
- `DispatchAllocation` — warehouse allocation and agency review status.
- `ShipmentTrip` — lorry pickup and arrival progress.
- `DeliveryTrip` — final agency delivery progress, where applicable.

**Implementation notes:**
- `DispatchAllocation` stores the related `orderId`.
- Pickup processing changes the order from `HANDED_OVER` to `DISPATCHED`.
- The tracking controller and endpoint have not yet been implemented.
- The final response DTO and exact event/timeline fields must be defined during implementation. Do not assume that a delivery trip is directly linked to an order until the relationship is verified.

**Errors to support:** 401 not logged in · 403 caller is not a manufacturing admin · 404 order not found.

---

### #20 `GET /api/manufacturer/delivery-summary`

**Who:** `MANUFACTURING_ADMIN`

**Status:** To do. Owner Madusha.

---

## Agency management and lists

| Endpoint | Request | Response | Rules / errors |
|---|---|---|---|
| `GET /api/agency/drivers?active=` | `active` optional | `DriverResponse[]` | my agency only |
| `POST /api/agency/drivers` | `fullName`, `nic`, `contactNumber`, `address?`, `licenceNumber`, `licenceExpiryDate` | 201 `DriverResponse` | NIC = 9 digits + V/X or 12 digits · phone 9–15 digits · licence not expired · 409 NIC or licence already used |
| `PATCH /api/agency/drivers/{id}` | any of `fullName`, `contactNumber`, `address`, `licenceNumber`, `licenceExpiryDate`, `active` | `DriverResponse` | only sent fields change · `active:false` deactivates · 403 other agency · 409 licence used |
| `GET /api/agency/vehicles` | — | `VehicleResponse[]` | my agency only |
| `POST /api/agency/vehicles` | `registrationNumber`, `vehicleType`, `maxLoadKg` | 201 `VehicleResponse` | starts `AVAILABLE` · registration stored upper case · 409 already used |
| `PATCH /api/agency/vehicles/{id}` | any of `vehicleType`, `maxLoadKg`, `operationalStatus`, `active` | `VehicleResponse` | status only `AVAILABLE` / `UNDER_MAINTENANCE` / `OUT_OF_SERVICE` (400 for `ON_TRIP`) · 409 if vehicle is `ON_TRIP` |
| `GET /api/agency/agents?activeOnly=` | `activeOnly` optional (default false) | `AgentSummaryResponse[]` | my agency, by name · `active` = account is ACTIVE |
| `GET /api/agency/outlets?activeOnly=` | `activeOnly` optional (default false) | `OutletSummaryResponse[]` | shops in my agency's operational areas, by name |
| `GET /api/agency/stock?inStockOnly=` | `inStockOnly` optional (default false) | `StockItemResponse[]` | my agency, by product name · `availableQuantity` = on hand − reserved, the figure `POST /api/trips` checks |
| `GET /api/manufacturer/agency-orders?status=` | `status` optional (`DRAFT`, `CONFIRMED`, `HANDED_OVER`, …) | `AgencyOrderResponse[]` | `MANUFACTURING_ADMIN` · newest first · with `status=CONFIRMED` only orders that can still be sent (report has no handover, no allocation yet) · 400 unknown status |
| `GET /api/manufacturer/warehouses` | — | `WarehouseSummaryResponse[]` | `MANUFACTURING_ADMIN` · active warehouses, by name |
| `GET /api/warehouse/shipment-trips?status=` | `status` optional (`SCHEDULED`, `IN_TRANSIT`, `ARRIVED`, `CANCELLED`) | `WarehouseShipmentTripResponse[]` | `WAREHOUSE_ADMIN`, `WAREHOUSE_SUPERVISOR` · my warehouse only · soonest pickup first · 400 unknown status |
| `GET /api/shipment-trips` | — | `ShipmentTripResponse[]` | my agency, newest first |
| `GET /api/trips?date=` | `date` optional | `TripResponse[]` | my agency; all trips when no date |
| `GET /api/trips/{tripId}` | — | `TripResponse` | agent: own trip only · manager: own agency · 403 / 404 |

`DriverResponse`: `driverId, agencyId, fullName, nic, contactNumber, address, licenceNumber, licenceExpiryDate, active`

`VehicleResponse`: `vehicleId, agencyId, registrationNumber, vehicleType, maxLoadKg, operationalStatus, active`

`vehicleType`: `LORRY`, `VAN`, `TRUCK`, `THREE_WHEELER`, `MOTORBIKE`

`AgentSummaryResponse`: `agentId, employeeCode, fullName, contactNumber, active`

`OutletSummaryResponse`: `outletId, outletCode, outletName, areaId, areaName, address, contactNumber, latitude, longitude, active`

`StockItemResponse`: `productId, productCode, productName, unitOfMeasure, quantityOnHand, quantityReserved, availableQuantity, reorderLevel`

`AgencyOrderResponse`: `orderId, reportId, reportFileName, agencyId, agencyName, status, createdAt, items[]` · item: `orderItemId, productId, productName, requestedQty`

Orders have no order code.

`WarehouseSummaryResponse`: `warehouseId, warehouseCode, warehouseName, address`

`WarehouseShipmentTripResponse`: `shipmentTripId, status, expectedPickupAt, dispatchAllocationId, allocationStatus, loadingBay, agencyId, agencyName, vehicleRegistrationNumber, vehicleType, driverName, driverLicenceNumber, items[]` · item: `allocationItemId, productId, productName, allocatedQty, loadedQty` · `expectedPickupAt` falls back to the allocation's pickup time.

---

## 6. Service methods for other modules

Call these instead of another module's repository.

| Module | Method | Does | Used by |
|---|---|---|---|
| Agency | `AgencyContextService.getManagerAgencyId(user)` | The manager's agency (403 if none) | agency services |
| Agency | `AgencyContextService.requireSameAgency(owner, mine, name)` | 403 if the record is another agency's | agency services |
| Warehouse | `WarehouseContextService.getWarehouseId(user)` | The admin's / supervisor's warehouse | warehouse services |
| Warehouse | `DispatchAllocationService.applyAgencyReview(allocationId, ACCEPTED/REJECTED)` | `PENDING` → result (409 if already reviewed) | #8b |
| Warehouse | `DispatchAllocationService.markPickedUp(allocationId, warehouseId, loadedQtyByItem)` | Loaded qty, → `PICKED_UP`, returns order id | #10 |
| Warehouse | `DispatchAllocationService.markDelivered(allocationId, agencyId, receivedQtyByItem)` | Received qty, → `DELIVERED`, returns product lines | #11 |
| Warehouse | `AgencyStockService.addStock(agencyId, productId, qty, referenceType, referenceId, userId)` | Stock up + `RECEIVED` movement; creates the stock row if new | #11 |
| Shipment | `ShipmentTripService.markPickedUp(shipmentTripId)` | `SCHEDULED` → `IN_TRANSIT` | #10 |

**Still to write:** `AgencyStockService.removeStock(…)` (for #15 delivered) · `HandoverService.markReceived(…)` (for #6).

---

## 7. Remaining work and order

1. **Hasuni:** #6 receive handover → #7 allocate per agency (creates the dispatch schedule) · vehicle pass warehouse endpoints.
2. **Sajan:** #19 manufacturer agency-order tracking. #2 order generation and #3 individual order confirmation are implemented.
3. **Eranjana:** #14 → #16 → #15 → #17 → #18 (#15 calls `AgencyStockService.removeStock`).
4. **Madusha:** vehicle pass table and agency endpoints → #20 delivery summary.

---

## 8. Not in this version

- SAP file upload and review
- Supervisor loading steps (`READY_FOR_PICKUP`) and lorry statuses `AT_WAREHOUSE`, `LOADED`
- Shortage and damage records (`dispatch_discrepancy`)
- Vehicle maintenance records
- Next orders, delivery issues, location tracking, notifications
- File upload for signatures and photos
- Route optimisation for stop order
