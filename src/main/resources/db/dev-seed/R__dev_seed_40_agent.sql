-- =====================================================================
-- R__dev_seed_40_agent.sql   (owner: Eranjana)
-- Points at: 10 (core), 20 (manufacturer: product), 30 (warehouse)
-- ID pattern: OTT00000-0000-4000-8000-RRRRRRRRRRRR  (O=4 Eranjana)
--   01 operational_area  02 retail_outlet  03 agent_area_assignment
--   04 agent_day_shift   05 next_order     06 next_order_item
--   07 retail_shop_proposal  08 notification
-- Core rows (never insert, only reference):
--   agency AG-DEV-01   00000000-0000-0000-0000-0000000000a1
--   agency manager     00000000-0000-0000-0000-000000000005
--   agent              00000000-0000-0000-0000-000000000006
-- Products (Sajan, file 20): 20100000-0000-4000-8000-00000000000{1,2}
-- =====================================================================

-- ---------- operational_area ----------
INSERT INTO operational_area (area_id, agency_id, area_code, area_name, description)
VALUES
 ('40100000-0000-4000-8000-000000000001', '00000000-0000-0000-0000-0000000000a1', 'AR-01', 'Negombo Town',  'Town centre outlets'),
 ('40100000-0000-4000-8000-000000000002', '00000000-0000-0000-0000-0000000000a1', 'AR-02', 'Negombo Beach', 'Beach road outlets')
ON CONFLICT DO NOTHING;

-- ---------- retail_outlet ----------
INSERT INTO retail_outlet (outlet_id, area_id, outlet_code, outlet_name, owner_name, contact_number, address, latitude, longitude)
VALUES
 ('40200000-0000-4000-8000-000000000001', '40100000-0000-4000-8000-000000000001', 'OUT-01', 'Perera Stores',    'K. Perera',      '0771000001', '12 Main Street, Negombo',  7.209400, 79.838400),
 ('40200000-0000-4000-8000-000000000002', '40100000-0000-4000-8000-000000000001', 'OUT-02', 'Sea View Mart',    'S. Fernando',    '0771000002', '45 Beach Road, Negombo',   7.211000, 79.836900),
 ('40200000-0000-4000-8000-000000000003', '40100000-0000-4000-8000-000000000001', 'OUT-03', 'City Pharmacy',    'N. Silva',       '0771000003', '8 Church Road, Negombo',   7.207800, 79.840100),
 ('40200000-0000-4000-8000-000000000004', '40100000-0000-4000-8000-000000000001', 'OUT-04', 'Fresh Bakery',     'R. Jayasuriya',  '0771000004', '23 Lewis Place, Negombo',  7.205500, 79.839000),
 ('40200000-0000-4000-8000-000000000005', '40100000-0000-4000-8000-000000000002', 'OUT-05', 'Lagoon Grocers',   'M. Dias',        '0771000005', '77 Lagoon Road, Negombo',  7.213300, 79.835200)
ON CONFLICT DO NOTHING;

-- ---------- agent_area_assignment ----------
-- 1 active (assigned_to NULL) + 1 ended
INSERT INTO agent_area_assignment (assignment_id, agent_id, area_id, assigned_by, assigned_from, assigned_to)
VALUES
 ('40300000-0000-4000-8000-000000000001', '00000000-0000-0000-0000-000000000006', '40100000-0000-4000-8000-000000000001', '00000000-0000-0000-0000-000000000005', '2026-12-01', NULL),
 ('40300000-0000-4000-8000-000000000002', '00000000-0000-0000-0000-000000000006', '40100000-0000-4000-8000-000000000002', '00000000-0000-0000-0000-000000000005', '2026-11-01', '2026-11-30')
ON CONFLICT DO NOTHING;

-- ---------- agent_day_shift ----------
-- One finished shift in the past; today is left free so the agent can start a shift in the demo
INSERT INTO agent_day_shift (shift_id, agent_id, shift_date, check_in_at, check_out_at, check_in_lat, check_in_lng, check_out_lat, check_out_lng)
VALUES
 ('40400000-0000-4000-8000-000000000001', '00000000-0000-0000-0000-000000000006', '2026-12-04',
  '2026-12-04T08:00:00+05:30', '2026-12-04T17:00:00+05:30', 7.209400, 79.838400, 7.209400, 79.838400)
ON CONFLICT DO NOTHING;

-- ---------- next_order ----------
-- One per status: PENDING, APPROVED, DELIVERED. Order 1 is for outlet 1 (Madusha's outlet_allocation uses it).
INSERT INTO next_order (next_order_id, outlet_id, recorded_by, requested_delivery_date, status, notes)
VALUES
 ('40500000-0000-4000-8000-000000000001', '40200000-0000-4000-8000-000000000001', '00000000-0000-0000-0000-000000000006', '2026-12-18', 'PENDING',   'Needs delivery before the weekend'),
 ('40500000-0000-4000-8000-000000000002', '40200000-0000-4000-8000-000000000002', '00000000-0000-0000-0000-000000000006', '2026-12-19', 'APPROVED',  NULL),
 ('40500000-0000-4000-8000-000000000003', '40200000-0000-4000-8000-000000000003', '00000000-0000-0000-0000-000000000006', '2026-12-10', 'DELIVERED', NULL)
ON CONFLICT DO NOTHING;

-- ---------- next_order_item ----------
INSERT INTO next_order_item (next_order_item_id, next_order_id, product_id, requested_qty)
VALUES
 ('40600000-0000-4000-8000-000000000001', '40500000-0000-4000-8000-000000000001', '20100000-0000-4000-8000-000000000001', 20),
 ('40600000-0000-4000-8000-000000000002', '40500000-0000-4000-8000-000000000001', '20100000-0000-4000-8000-000000000002', 10),
 ('40600000-0000-4000-8000-000000000003', '40500000-0000-4000-8000-000000000002', '20100000-0000-4000-8000-000000000001', 15),
 ('40600000-0000-4000-8000-000000000004', '40500000-0000-4000-8000-000000000003', '20100000-0000-4000-8000-000000000002', 12)
ON CONFLICT DO NOTHING;

-- ---------- retail_shop_proposal ----------
-- PENDING, APPROVED (created outlet 5), REJECTED
INSERT INTO retail_shop_proposal
  (proposal_id, proposed_by, area_id, shop_name, shop_type, owner_name, contact_number, address, latitude, longitude,
   status, reviewed_by, review_note, created_outlet_id, reviewed_at)
VALUES
 ('40700000-0000-4000-8000-000000000001', '00000000-0000-0000-0000-000000000006', '40100000-0000-4000-8000-000000000001',
  'Green Leaf Grocery', 'GROCERY', 'T. Wickrama', '0771000010', '5 Market Lane, Negombo', 7.208200, 79.837500,
  'PENDING', NULL, NULL, NULL, NULL),
 ('40700000-0000-4000-8000-000000000002', '00000000-0000-0000-0000-000000000006', '40100000-0000-4000-8000-000000000002',
  'Lagoon Grocers', 'GROCERY', 'M. Dias', '0771000005', '77 Lagoon Road, Negombo', 7.213300, 79.835200,
  'APPROVED', '00000000-0000-0000-0000-000000000005', 'Good location, approved', '40200000-0000-4000-8000-000000000005', '2026-12-02T10:00:00+05:30'),
 ('40700000-0000-4000-8000-000000000003', '00000000-0000-0000-0000-000000000006', '40100000-0000-4000-8000-000000000001',
  'Corner Kiosk', 'OTHER', NULL, '0771000011', '2 Station Road, Negombo', NULL, NULL,
  'REJECTED', '00000000-0000-0000-0000-000000000005', 'Too close to an existing outlet', NULL, '2026-12-03T11:00:00+05:30')
ON CONFLICT DO NOTHING;

-- ---------- notification ----------
-- is_read must equal (read_at IS NOT NULL); reference_type and reference_id are both set or both NULL
INSERT INTO notification (notification_id, user_id, notification_type, title, message, reference_type, reference_id, is_read, read_at)
VALUES
 ('40800000-0000-4000-8000-000000000001', '00000000-0000-0000-0000-000000000006', 'SYSTEM',
  'Welcome to Nexus', 'Your agent account is ready.', NULL, NULL, false, NULL),
 ('40800000-0000-4000-8000-000000000002', '00000000-0000-0000-0000-000000000006', 'PROPOSAL_REVIEWED',
  'Shop proposal approved', 'Lagoon Grocers was approved and added as an outlet.',
  'RETAIL_SHOP_PROPOSAL', '40700000-0000-4000-8000-000000000002', false, NULL),
 ('40800000-0000-4000-8000-000000000003', '00000000-0000-0000-0000-000000000006', 'PROPOSAL_REVIEWED',
  'Shop proposal rejected', 'Corner Kiosk was rejected: too close to an existing outlet.',
  'RETAIL_SHOP_PROPOSAL', '40700000-0000-4000-8000-000000000003', true, '2026-12-03T12:00:00+05:30')
ON CONFLICT DO NOTHING;