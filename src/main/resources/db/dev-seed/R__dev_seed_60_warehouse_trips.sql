-- =============================================================================
-- Dev seed: WAREHOUSE (Hasuni) - file 60; runs after agency trip seed file 50.
-- UUID pattern: 3TT00000-0000-4000-8000-RRRRRRRRRRRR (owner digit 3).
-- =============================================================================

-- 308: pickup confirmations. Seed only when Madusha has supplied shipment_trip rows.
-- The current shared seed set has no shipment_trip INSERT yet; this SELECT safely
-- creates no row until a matching trip exists, avoiding a foreign-key failure.
INSERT INTO pickup_confirmation (pickup_confirmation_id, shipment_trip_id, confirmed_by, signature_url, remarks)
SELECT '30800000-0000-4000-8000-000000000001', st.shipment_trip_id,
       '00000000-0000-0000-0000-000000000004', NULL, 'Pickup verified by warehouse supervisor.'
FROM shipment_trip st
WHERE st.dispatch_allocation_id = '30200000-0000-4000-8000-000000000001'
ON CONFLICT DO NOTHING;

-- 309: complaint records. Outlet/trip are optional in the database schema.
INSERT INTO complaint (complaint_id, agency_id, outlet_id, trip_id, raised_by, complaint_type, description, status, resolution_note)
VALUES
('30900000-0000-4000-8000-000000000001', '00000000-0000-0000-0000-0000000000a1', NULL, NULL, '00000000-0000-0000-0000-000000000005', 'SHORT_DELIVERY', 'Agency reported a shortage in one delivered product line.', 'OPEN', NULL),
('30900000-0000-4000-8000-000000000002', '00000000-0000-0000-0000-0000000000a1', NULL, NULL, '00000000-0000-0000-0000-000000000005', 'DAMAGED_GOODS', 'Two packages were reported damaged during handling.', 'IN_PROGRESS', NULL)
ON CONFLICT DO NOTHING;
