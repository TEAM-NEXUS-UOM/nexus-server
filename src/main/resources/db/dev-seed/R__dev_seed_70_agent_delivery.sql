-- =====================================================================
-- R__dev_seed_70_agent_delivery.sql   (owner: Eranjana)
-- Points at: 10 to 60. NEEDS Madusha's file 50 on dev first:
--   delivery_trip 1  50800000-0000-4000-8000-000000000001
--   trip_stop 1      50900000-0000-4000-8000-000000000001  (at outlet 1)
-- ID pattern: OTT00000-0000-4000-8000-RRRRRRRRRRRR  (O=4 Eranjana)
--   09 proof_of_delivery  10 delivery_issue  11 trip_report
--   12 location_log (BIGINT, no id)  13 outlet_return  14 outlet_return_item
-- Core: agent 00000000-0000-0000-0000-000000000006
--       agency manager 00000000-0000-0000-0000-000000000005
-- Products (Sajan): 20100000-0000-4000-8000-00000000000{1,2}
-- =====================================================================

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