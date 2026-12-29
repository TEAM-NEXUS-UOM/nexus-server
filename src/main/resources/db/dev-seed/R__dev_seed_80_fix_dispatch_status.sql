


-- BAY-02: the lorry is on the way
UPDATE dispatch_allocation
SET status = 'PICKED_UP'
WHERE dispatch_allocation_id = '30200000-0000-4000-8000-000000000002'
  AND status = 'ACCEPTED';

-- BAY-01: the lorry has arrived
UPDATE dispatch_allocation
SET status = 'DELIVERED'
WHERE dispatch_allocation_id = '30200000-0000-4000-8000-000000000001'
  AND status = 'READY_FOR_PICKUP';