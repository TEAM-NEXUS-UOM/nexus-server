# Warehouse allocation endpoint

`POST /api/warehouse/allocations`: a `WAREHOUSE_ADMIN` sets the goods of one order aside for its agency.
Needs `Authorization: Bearer <token>`.

```json
{
  "scheduleId": "UUID",
  "orderId": "UUID",
  "agencyId": "UUID",
  "pickupScheduledAt": "2026-12-22T09:00:00+05:30",
  "loadingBay": "BAY-01",
  "notes": "Prepared for agency pickup",
  "items": [{ "orderItemId": "UUID", "allocatedQty": 25 }]
}
```

**201:** `{ dispatchAllocationId, scheduleId, orderId, agencyId, pickupScheduledAt, loadingBay, status, notes, items: [{ allocationItemId, orderItemId, allocatedQty }] }`. The status is `PENDING` until the agency reviews it.

**Rules:** the schedule belongs to the admin's warehouse · its handover is `RECEIVED` · the order belongs to the agency and is `CONFIRMED` or `HANDED_OVER` · each item is part of the order and the handover · quantity is at most the handed-over and requested quantity · one allocation per order.

**Errors:** 400 wrong agency, unknown or repeated item, quantity too high · 403 not a warehouse admin, or another warehouse's schedule · 404 schedule or order not found · 409 handover not `RECEIVED`, order in the wrong status, or order already has an allocation.

The other main-flow endpoints (handovers, agency allocations, pickup) are in `API_CONTRACT.md`.
