-- =============================================================================
--  Dev seed: AGENT / FIELD (rows that need trips)
--  Owner: Eranjana
--
--  Tables owned:
--    proof_of_delivery
--    delivery_issue
--    trip_report
--    location_log
--    outlet_return, outlet_return_item
--
--  Can use: everything up to 60 (trip_stop, delivery_trip)
--
--  UUID pattern: 4TT00000-0000-4000-8000-RRRRRRRRRRRR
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

-- ---------- proof_of_delivery (one per trip stop) ----------
INSERT INTO proof_of_delivery (pod_id, trip_stop_id, captured_by, receiver_name, signature_url, photo_url, latitude, longitude, delivered_at, remarks)
VALUES
 ('40900000-0000-4000-8000-000000000001', '50900000-0000-4000-8000-000000000001', '00000000-0000-0000-0000-000000000006',
  'K. Perera', 'https://example.com/seed/signature-1.png', 'https://example.com/seed/photo-1.jpg',
  7.209400, 79.838400, '2026-12-17T11:30:00+05:30', 'Delivered in full')
ON CONFLICT DO NOTHING;

-- ---------- delivery_issue ----------
-- OPEN and REVIEWED (RESOLVED would also need resolved_at)
INSERT INTO delivery_issue (issue_id, trip_id, trip_stop_id, reported_by, issue_type, description, status, reviewed_by, reported_at)
VALUES
 ('41000000-0000-4000-8000-000000000001', '50800000-0000-4000-8000-000000000001', '50900000-0000-4000-8000-000000000001',
  '00000000-0000-0000-0000-000000000006', 'OUTLET_CLOSED', 'Shop was closed for 20 minutes at arrival', 'OPEN', NULL, '2026-12-17T11:00:00+05:30'),
 ('41000000-0000-4000-8000-000000000002', '50800000-0000-4000-8000-000000000001', NULL,
  '00000000-0000-0000-0000-000000000006', 'ROAD_BLOCKED', 'Road works near the town centre', 'REVIEWED', '00000000-0000-0000-0000-000000000005', '2026-12-17T09:15:00+05:30')
ON CONFLICT DO NOTHING;

-- ---------- trip_report (unique per trip; needs summary or report_url) ----------
INSERT INTO trip_report (trip_report_id, trip_id, submitted_by, summary, submitted_at)
VALUES
 ('41100000-0000-4000-8000-000000000001', '50800000-0000-4000-8000-000000000001', '00000000-0000-0000-0000-000000000006',
  'All stops completed. One short delay at outlet 1.', '2026-12-17T16:45:00+05:30')
ON CONFLICT DO NOTHING;

-- ---------- location_log ----------
-- BIGINT identity key: the id is left out. ON CONFLICT cannot stop duplicates here,
-- so each row is inserted only if the same agent/time is not already there.
INSERT INTO location_log (agent_id, trip_id, latitude, longitude, speed_kmh, accuracy_m, recorded_at)
SELECT v.agent_id, v.trip_id, v.latitude, v.longitude, v.speed_kmh, v.accuracy_m, v.recorded_at
FROM (VALUES
  ('00000000-0000-0000-0000-000000000006'::uuid, '50800000-0000-4000-8000-000000000001'::uuid, 7.210000::numeric, 79.837000::numeric, 24.50::numeric, 8.00::numeric, '2026-12-17T09:00:00+05:30'::timestamptz),
  ('00000000-0000-0000-0000-000000000006'::uuid, '50800000-0000-4000-8000-000000000001'::uuid, 7.209400::numeric, 79.838400::numeric,  0.00::numeric, 5.00::numeric, '2026-12-17T11:00:00+05:30'::timestamptz)
) AS v(agent_id, trip_id, latitude, longitude, speed_kmh, accuracy_m, recorded_at)
WHERE NOT EXISTS (
  SELECT 1 FROM location_log l
  WHERE l.agent_id = v.agent_id AND l.recorded_at = v.recorded_at
);

-- ---------- outlet_return ----------
-- REQUESTED, and COLLECTED at trip stop 1 (stop is at outlet 1, matching the return's outlet)
INSERT INTO outlet_return (return_id, outlet_id, recorded_by, collected_stop_id, reason, status, collected_at)
VALUES
 ('41300000-0000-4000-8000-000000000001', '40200000-0000-4000-8000-000000000002', '00000000-0000-0000-0000-000000000006',
  NULL, 'Expired stock on the shelf', 'REQUESTED', NULL),
 ('41300000-0000-4000-8000-000000000002', '40200000-0000-4000-8000-000000000001', '00000000-0000-0000-0000-000000000006',
  '50900000-0000-4000-8000-000000000001', 'Damaged packs found on delivery', 'COLLECTED', '2026-12-17T11:35:00+05:30')
ON CONFLICT DO NOTHING;

-- ---------- outlet_return_item ----------
INSERT INTO outlet_return_item (return_item_id, return_id, product_id, quantity, item_condition)
VALUES
 ('41400000-0000-4000-8000-000000000001', '41300000-0000-4000-8000-000000000001', '20100000-0000-4000-8000-000000000001', 5, 'EXPIRED'),
 ('41400000-0000-4000-8000-000000000002', '41300000-0000-4000-8000-000000000002', '20100000-0000-4000-8000-000000000002', 2, 'DAMAGED')
ON CONFLICT DO NOTHING;