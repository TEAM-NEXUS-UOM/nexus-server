
-- Store the manufacturer's allocation decision separately
-- from the warehouse's actual allocated quantity.

ALTER TABLE agency_order_item
    ADD COLUMN manufacturer_allocation_status VARCHAR(20)
        NOT NULL DEFAULT 'PENDING',
    ADD COLUMN manufacturer_allocated_qty INTEGER
        NOT NULL DEFAULT 0;

-- Only the three supported manufacturer decisions are allowed.
ALTER TABLE agency_order_item
    ADD CONSTRAINT ck_agency_order_item_manufacturer_allocation_status
        CHECK (
            manufacturer_allocation_status IN (
                'PENDING',
                'ALLOCATED',
                'REJECTED'
            )
        );

-- Allow proportional partial allocation.
-- Allocated quantity must never exceed the requested quantity.
ALTER TABLE agency_order_item
    ADD CONSTRAINT ck_agency_order_item_manufacturer_allocation_qty
        CHECK (
            (
                manufacturer_allocation_status = 'ALLOCATED'
                AND manufacturer_allocated_qty >= 0
                AND manufacturer_allocated_qty <= requested_qty
            )
            OR
            (
                manufacturer_allocation_status IN ('PENDING', 'REJECTED')
                AND manufacturer_allocated_qty = 0
            )
        );
