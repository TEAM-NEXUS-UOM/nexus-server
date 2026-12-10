-- =============================================================================
--  Dev seed: AGENCY / FLEET / TRIPS
--  Owner: Madusha
--
--  Tables owned:
--    driver, vehicle, vehicle_maintenance
--    dispatch_review
--    shipment_trip, shipment_document
--    dispatch_discrepancy
--    delivery_trip, trip_stop
--    outlet_allocation, outlet_allocation_item
--
--  Can use: 10_core, 20_manufacturer, 30_warehouse, 40_agent
--
--  UUID pattern: 5TT00000-0000-4000-8000-RRRRRRRRRRRR
--  TT = table number, RRRRRRRRRRRR = row number (see the seed guide doc)
--
--  Core IDs (R__dev_seed_10_core.sql, Sajan) - reference these, never re-insert:
--    super admin           00000000-0000-0000-0000-000000000001
--    manufacturing admin   00000000-0000-0000-0000-000000000002
--    warehouse admin       00000000-0000-0000-0000-000000000003
--    warehouse supervisor  00000000-0000-0000-0000-000000000004
--    agency manager        00000000-0000-0000-0000-000000000005
--    agent                 00000000-0000-0000-0000-000000000006
--    warehouse WH-DEV-01   00000000-0000-0000-0000-0000000000b1
--    agency    AG-DEV-01   00000000-0000-0000-0000-0000000000a1
--
--  Rules:
--    * Dev data only. Only the owner edits this file; others send a small PR.
--    * Every INSERT ends with ON CONFLICT DO NOTHING (Flyway re-runs this file
--      whenever it changes).
--    * Fixed UUIDs only, following the UUID pattern above.
--    * Files run in number order: you can only point at rows from LOWER-numbered
--      files, never higher ones (the foreign key would fail).
--    * Use the same UUIDs in the frontend mocks.
-- =============================================================================


--  (table 01) --------------------------------------------

INSERT INTO driver(driver_id, agency_id, full_name, nic, contact_number, address, licence_number, licence_expiry_date,
                   is_active, created_at)
VALUES ('50100000-0000-4000-8000-000000000001', '00000000-0000-0000-0000-0000000000a1',
        'Saman Kumara', '200341799649',
        '+94701867476', 'No 12, Main Street, Kotahena, Colombo 13',
        'B1234567', '2028-06-30', true,
        '2026-11-20 09:00:00+05:30') ON CONFLICT DO NOTHING;

INSERT INTO driver(driver_id, agency_id, full_name, nic, contact_number, address, licence_number, licence_expiry_date,
                   is_active, created_at)
VALUES ('50100000-0000-4000-8000-000000000002', '00000000-0000-0000-0000-0000000000a1',
        'Nuwan Jayasinghe', '901234567V',
        '+94712345678', 'No 45, Galle Road, Wellawatte, Colombo 06',
        'B7654321', '2027-03-15', true,
        '2026-11-22 10:30:00+05:30') ON CONFLICT DO NOTHING;

--  (table 02) --------------------------------------------
INSERT INTO vehicle (vehicle_id, agency_id ,  registration_number, vehicle_type , max_load_kg, operational_status, is_active, created_at, updated_at )
VALUES('50200000-0000-4000-8000-000000000001', '00000000-0000-0000-0000-0000000000a1', 'WP LB-4521',
       'LORRY',5000,'AVAILABLE',true,'2026-10-22 10:30:00+05:30' , '2026-11-22 10:30:00+5:30')
ON CONFLICT DO NOTHING;

INSERT INTO vehicle (vehicle_id, agency_id, registration_number, vehicle_type, max_load_kg,
                     operational_status, is_active, created_at, updated_at)
VALUES ('50200000-0000-4000-8000-000000000002', '00000000-0000-0000-0000-0000000000a1',
        'WP PH-7310', 'VAN', 1500,
        'UNDER_MAINTENANCE', true, '2026-10-25 09:00:00+05:30', '2026-12-01 14:00:00+05:30')
    ON CONFLICT DO NOTHING;

--  (table 03) --------------------------------------------
INSERT INTO vehicle_maintenance (maintenance_id, vehicle_id, maintenance_type, description,
                                 service_date, cost, next_due_date, recorded_by, created_at)
VALUES ('50300000-0000-4000-8000-000000000001', '50200000-0000-4000-8000-000000000002',
        'SERVICE', 'Full service and oil change',
        '2026-12-01', 18500.00, '2027-03-01', '00000000-0000-0000-0000-000000000005',
        '2026-12-01 14:00:00+05:30')
    ON CONFLICT DO NOTHING;

-- (table 08) -------------------------------------------------
INSERT INTO delivery_trip (trip_id, agency_id, agent_id, driver_id, vehicle_id, scheduled_by,
                           trip_date, status, created_at, updated_at)
VALUES ('50800000-0000-4000-8000-000000000001', '00000000-0000-0000-0000-0000000000a1',
        '00000000-0000-0000-0000-000000000006', '50100000-0000-4000-8000-000000000001',
        '50200000-0000-4000-8000-000000000001', '00000000-0000-0000-0000-000000000005',
        '2026-12-08', 'PLANNED', '2026-12-06 09:00:00+05:30', '2026-12-06 09:00:00+05:30')
    ON CONFLICT DO NOTHING;

-- Trip stops (table 09) -----------------------------------------
INSERT INTO trip_stop (trip_stop_id, trip_id, outlet_id, stop_sequence)
VALUES ('50900000-0000-4000-8000-000000000001',
        '50800000-0000-4000-8000-000000000001',
        '40200000-0000-4000-8000-000000000001',1)
    ON CONFLICT DO NOTHING;

