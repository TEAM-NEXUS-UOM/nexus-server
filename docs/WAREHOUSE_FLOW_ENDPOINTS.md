# Warehouse main-flow endpoints

All endpoints require `Authorization: Bearer <token>`.

1. `GET /api/warehouse/handovers` — `WAREHOUSE_ADMIN`; lists SENT/RECEIVED handovers for the authenticated admin's warehouse, including handover items.
2. `PATCH /api/warehouse/handovers/{handoverId}/receive` — `WAREHOUSE_ADMIN`; receives a SENT handover belonging to that warehouse. No body is required; authenticated admin and receive timestamp are recorded.
3. `POST /api/warehouse/allocations` — `WAREHOUSE_ADMIN`; creates a dispatch allocation and its item rows. Example body:
```json
{
  "scheduleId": "UUID",
  "orderId": "UUID",
  "agencyId": "UUID",
  "pickupScheduledAt": "2026-12-22T09:00:00+05:30",
  "loadingBay": "BAY-01",
  "notes": "Prepared for agency pickup",
  "items": [{"orderItemId": "UUID", "allocatedQty": 25}]
}
```
The schedule must belong to the admin's warehouse and its handover must be RECEIVED. The order and agency must match, quantities cannot exceed requested quantities, and an order can have only one allocation.
4. `GET /api/agency/allocations` — `AGENCY_MANAGER`; lists allocations for the authenticated manager's agency, including allocated, loaded and received quantities.
5. `POST /api/shipment-trips/{id}/pickup` — `WAREHOUSE_SUPERVISOR`; body:
```json
{"signatureUrl":"https://...","remarks":"Goods handed over to driver"}
```
Only a LOADED trip associated with the supervisor's warehouse can be confirmed. A unique pickup confirmation is recorded and trip status changes to IN_TRANSIT.

Files added:
- `warehouse/controller/WarehouseFlowController.java`
- `warehouse/service/WarehouseFlowService.java`
- `warehouse/dto/CreateWarehouseAllocationRequest.java`
- `warehouse/dto/PickupConfirmationRequest.java`

No existing migration files or teammate-owned source files were changed. Existing handover, allocation, shipment-trip and pickup-confirmation tables are reused.
