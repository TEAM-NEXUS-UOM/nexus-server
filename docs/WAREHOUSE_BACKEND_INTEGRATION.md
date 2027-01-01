# Warehouse and Shipment integration

Warehouse UI operational data is now read and written through the authenticated Spring Boot API. The Warehouse feature no longer imports `shared/mock` collections from its data services.

## Existing endpoints reused

- `GET /api/warehouse/handovers?status=SENT`
- `PATCH /api/warehouse/handovers/{handoverId}/receive`
- `GET /api/warehouse/shipment-trips?status=SCHEDULED`
- `GET /api/warehouse/shipment-trips?status=IN_TRANSIT`
- `PATCH /api/warehouse/shipment-trips/{shipmentTripId}/vehicle-pass/verify`
- `POST /api/warehouse/shipment-trips/{shipmentTripId}/pickup`
- Agency-owned shipment trip creation remains `POST /api/shipment-trips`.

## Added endpoints

- `GET /api/warehouse/allocations` — warehouse-scoped allocation list and item details.
- `GET /api/warehouse/allocations/supervisors` — supervisors assigned to the signed-in warehouse.
- `PATCH /api/warehouse/allocations/{id}/schedule` — persist pickup date/time, loading bay, supervisor and fee.
- `PATCH /api/warehouse/allocations/{id}/vehicle-verification` — compare admin-entered details with the Agency Manager's saved shipment trip and persist verification.
- `PATCH /api/warehouse/allocations/{id}/preparation` — persist arrival, parking and preparation checklist.
- `PATCH /api/warehouse/allocations/{id}/loaded-quantities` — persist loaded quantities on existing allocation item rows.
- `PATCH /api/warehouse/allocations/{id}/review-queue`
- `PATCH /api/warehouse/allocations/{id}/correction`
- `PATCH /api/warehouse/allocations/{id}/approve`
- `PATCH /api/warehouse/allocations/{id}/dispatch-review`
- `PATCH /api/warehouse/allocations/{id}/supervisor-review`
- `GET /api/warehouse/vehicle-passes`
- `PATCH /api/warehouse/vehicle-passes/{passId}/issue`
- `PATCH /api/warehouse/vehicle-passes/{passId}/reject`
- `GET /api/warehouse/shipment-trips/{tripId}/issues`
- `POST /api/warehouse/shipment-trips/{tripId}/issues`

## Database changes

`V7_2__persist_warehouse_operations.sql` extends the existing `dispatch_allocation` and `vehicle_pass` tables. Admin preparation checks, supervisor pickup checks, vehicle verification checklist, dispatch review checklist and supervisor completion checklist are stored separately on the same allocation row. It does not create duplicate allocation or pass tables. Existing `dispatch_allocation_item.loaded_qty` is reused for loading quantities; existing `dispatch_schedule.supervisor_id` is reused for supervisor assignment; existing `dispatch_discrepancy` is reused for warehouse issue reporting.

## Pickup pass gate

The supervisor verification endpoint changes an `ISSUED` pass to `USED`. `PickupService.confirmPickup` calls `VehiclePassService.requireVerifiedPass` before mutating the allocation, shipment trip, agency order or pickup confirmation. The backend remains the enforcement point even if the UI is bypassed.

## Verification note

The source archive could not be built in this environment: Maven Wrapper could not download Maven, and npm dependencies were not available in the local cache. Run `./mvnw test` in `Backend/nexus-server` and `npm ci && npm run build` in `Web/nexus-web-v2/web` before merging. Vehicle passes now persist a unique QR token; an actual QR image renderer is not included in this change.
