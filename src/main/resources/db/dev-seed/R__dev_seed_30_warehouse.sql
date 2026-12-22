-- =============================================================================
-- Dev seed: WAREHOUSE (Hasuni) - file 30, runs after core and manufacturer seeds.
-- UUID pattern: 3TT00000-0000-4000-8000-RRRRRRRRRRRR (owner digit 3).
-- Core IDs are referenced, never reinserted. Every insert is repeatable.
-- =============================================================================

-- 301: dispatch schedules (handover 1 is seeded by manufacturer file 20)
INSERT INTO dispatch_schedule (schedule_id, handover_id, warehouse_id, scheduled_date, created_by, supervisor_id, status)
VALUES
('30100000-0000-4000-8000-000000000001', '20800000-0000-4000-8000-000000000001', '00000000-0000-0000-0000-0000000000b1', '2026-12-12', '00000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000004', 'PUBLISHED')
ON CONFLICT DO NOTHING;

-- 302: one allocation for each existing agency order; agency_id must match agency_order.agency_id.
INSERT INTO dispatch_allocation (dispatch_allocation_id, schedule_id, order_id, agency_id, pickup_scheduled_at, loading_bay, status, notes)
VALUES
('30200000-0000-4000-8000-000000000001', '30100000-0000-4000-8000-000000000001', '20600000-0000-4000-8000-000000000001', '00000000-0000-0000-0000-0000000000a1', '2026-12-12 09:00:00+05:30', 'BAY-01', 'READY_FOR_PICKUP', 'First agency order prepared for pickup.'),
('30200000-0000-4000-8000-000000000002', '30100000-0000-4000-8000-000000000001', '20600000-0000-4000-8000-000000000002', '00000000-0000-0000-0000-0000000000a1', '2026-12-12 11:00:00+05:30', 'BAY-02', 'ACCEPTED', 'Second agency order awaiting loading.')
ON CONFLICT DO NOTHING;

-- 303: allocated lines refer to order items from manufacturer file 20.
INSERT INTO dispatch_allocation_item (allocation_item_id, dispatch_allocation_id, order_item_id, allocated_qty, loaded_qty, received_qty)
VALUES
('30300000-0000-4000-8000-000000000001', '30200000-0000-4000-8000-000000000001', '20700000-0000-4000-8000-000000000001', 120, 120, NULL),
('30300000-0000-4000-8000-000000000002', '30200000-0000-4000-8000-000000000001', '20700000-0000-4000-8000-000000000002', 180, 175, NULL),
('30300000-0000-4000-8000-000000000003', '30200000-0000-4000-8000-000000000002', '20700000-0000-4000-8000-000000000008', 60, NULL, NULL)
ON CONFLICT DO NOTHING;

-- 304: agency stock list data (agency/product pair is unique).
INSERT INTO agency_inventory (inventory_id, agency_id, product_id, quantity_on_hand, quantity_reserved, reorder_level, updated_by)
VALUES
('30400000-0000-4000-8000-000000000001', '00000000-0000-0000-0000-0000000000a1', '20100000-0000-4000-8000-000000000001', 120, 20, 30, '00000000-0000-0000-0000-000000000005'),
('30400000-0000-4000-8000-000000000002', '00000000-0000-0000-0000-0000000000a1', '20100000-0000-4000-8000-000000000002', 75, 10, 25, '00000000-0000-0000-0000-000000000005'),
('30400000-0000-4000-8000-000000000003', '00000000-0000-0000-0000-0000000000a1', '20100000-0000-4000-8000-000000000003', 18, 0, 20, '00000000-0000-0000-0000-000000000005')
ON CONFLICT DO NOTHING;

-- 305: movement rows reference an existing agency_inventory agency/product pair.
INSERT INTO agency_stock_movement (movement_id, agency_id, product_id, movement_type, quantity, reference_type, reference_id, performed_by, note)
VALUES
('30500000-0000-4000-8000-000000000001', '00000000-0000-0000-0000-0000000000a1', '20100000-0000-4000-8000-000000000001', 'RECEIVED', 120, 'DISPATCH_ALLOCATION', '30200000-0000-4000-8000-000000000001', '00000000-0000-0000-0000-000000000005', 'Initial stock receipt.'),
('30500000-0000-4000-8000-000000000002', '00000000-0000-0000-0000-0000000000a1', '20100000-0000-4000-8000-000000000003', 'ADJUSTMENT', 2, NULL, NULL, '00000000-0000-0000-0000-000000000005', 'Adjustment sample.')
ON CONFLICT DO NOTHING;

-- 306: warehouse admin report screens.
INSERT INTO warehouse_report (report_id, warehouse_id, generated_by, report_type, title, period_start, period_end, file_url)
VALUES
('30600000-0000-4000-8000-000000000001', '00000000-0000-0000-0000-0000000000b1', '00000000-0000-0000-0000-000000000003', 'DAILY_DISPATCH', 'Daily dispatch summary', '2026-12-10', '2026-12-10', NULL),
('30600000-0000-4000-8000-000000000002', '00000000-0000-0000-0000-0000000000b1', '00000000-0000-0000-0000-000000000003', 'STOCK_SUMMARY', 'Warehouse stock summary', '2026-12-01', '2026-12-10', NULL),
('30600000-0000-4000-8000-000000000003', '00000000-0000-0000-0000-0000000000b1', '00000000-0000-0000-0000-000000000003', 'DISCREPANCY', 'Dispatch discrepancy report', '2026-12-01', '2026-12-10', NULL)
ON CONFLICT DO NOTHING;

-- 307: agency feedback; RESPONDED rows require response and manufacturing admin.
INSERT INTO agency_feedback (feedback_id, agency_id, submitted_by, rating, feedback_text, admin_response, responded_by, status, responded_at)
VALUES
('30700000-0000-4000-8000-000000000001', '00000000-0000-0000-0000-0000000000a1', '00000000-0000-0000-0000-000000000005', 4, 'Dispatch was on time and the stock was correctly packed.', NULL, NULL, 'PENDING', NULL),
('30700000-0000-4000-8000-000000000002', '00000000-0000-0000-0000-0000000000a1', '00000000-0000-0000-0000-000000000005', 3, 'One product quantity needed clarification.', 'Thank you. The allocation was reviewed with the warehouse team.', '00000000-0000-0000-0000-000000000002', 'RESPONDED', '2026-12-09 15:00:00+05:30')
ON CONFLICT DO NOTHING;

-- 308b: demo flow allocation for order 3 (manufacturer file 20). PENDING and with
-- no shipment_trip, so an agency lorry can still be sent (POST /api/shipment-trips).
INSERT INTO dispatch_allocation (dispatch_allocation_id, schedule_id, order_id, agency_id, pickup_scheduled_at, loading_bay, status, notes)
VALUES
('30200000-0000-4000-8000-000000000003', '30100000-0000-4000-8000-000000000001', '20600000-0000-4000-8000-000000000003', '00000000-0000-0000-0000-0000000000a1', '2026-12-22 09:00:00+05:30', 'BAY-03', 'PENDING', 'Demo flow allocation waiting for an agency lorry.')
ON CONFLICT DO NOTHING;

INSERT INTO dispatch_allocation_item (allocation_item_id, dispatch_allocation_id, order_item_id, allocated_qty, loaded_qty, received_qty)
VALUES
('30300000-0000-4000-8000-000000000004', '30200000-0000-4000-8000-000000000003', '20700000-0000-4000-8000-000000000011', 50, NULL, NULL),
('30300000-0000-4000-8000-000000000005', '30200000-0000-4000-8000-000000000003', '20700000-0000-4000-8000-000000000012', 40, NULL, NULL)
ON CONFLICT DO NOTHING;
