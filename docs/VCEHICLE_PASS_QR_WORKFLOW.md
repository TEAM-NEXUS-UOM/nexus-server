# Vehicle Pass + QR workflow (Warehouse Admin / Supervisor)

Vehicle Pass implementation lives under the `shipment` package. The API URL remains under `/api/warehouse/vehicle-passes` to preserve the Warehouse frontend/API contract.

## Workflow

1. Agency Manager creates a shipment trip (`POST /api/shipment-trips`). The existing `ShipmentTripService` creates one `REQUESTED` vehicle pass for that trip.
2. Warehouse Admin opens Vehicle Passes. The list is restricted to the admin's warehouse and shows Agency ID, Shipment Trip ID, Vehicle ID/registration, Driver ID/name/contact, and validity date.
3. Warehouse Admin issues a `REQUESTED` pass. The backend records issuer/time, changes status to `ISSUED`, creates a cryptographically unpredictable random QR token, and returns a PNG QR data URI. The QR contains `VPASS:<token>` only; personal details and database IDs are not encoded in it.
4. Warehouse Supervisor scans the QR on the Vehicle Arrival/Pickup page. The frontend sends the token to the backend; the backend validates the token, pass state, and warehouse membership, then returns the associated trip/agency/vehicle/driver details.
5. Supervisor confirms the details and verifies the pass. Status becomes `USED`, with verifier/time recorded.
6. Pickup confirmation is rejected unless the trip has a `USED` pass.

## Endpoints

| Method | Endpoint | Role | Purpose |
|---|---|---|---|
| GET | `/api/warehouse/vehicle-passes` | Warehouse Admin / Supervisor | List passes belonging to the signed-in user's warehouse |
| PATCH | `/api/warehouse/vehicle-passes/{id}/issue` | Warehouse Admin | Issue requested pass and generate QR |
| GET | `/api/warehouse/vehicle-passes/scan/{token}` | Warehouse Supervisor | Resolve scanned QR token to pass details |
| PATCH | `/api/warehouse/vehicle-passes/{id}/verify` | Warehouse Supervisor | Verify at gate; changes status to `USED` |
| PATCH | `/api/warehouse/vehicle-passes/{id}/cancel` | Warehouse Admin | Cancel a pass with a required reason |

## Database change

`V6_2__add_vehicle_pass_qr_token.sql` adds a nullable, unique `qr_token` column. Existing `REQUESTED` passes remain valid and receive a token when issued. Existing migration files are not edited.

## Notes

- Agency ID is read from the linked dispatch allocation; vehicle and driver IDs/details are read from the linked shipment trip and existing Agency records. No duplicate agency/vehicle/driver records are created.
- Camera scanning uses the browser's native `BarcodeDetector` API when available. The supervisor screen also provides a token input fallback for browsers without native QR scanning support.
- The QR token is only generated on issue, and is cleared when the pass is cancelled.
