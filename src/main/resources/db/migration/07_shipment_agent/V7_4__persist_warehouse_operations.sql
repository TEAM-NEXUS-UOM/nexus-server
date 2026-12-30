-- Persist warehouse operational workflow fields on the existing allocation record.
-- This extends the existing table; it does not create duplicate warehouse data tables.
ALTER TABLE dispatch_allocation
    ADD COLUMN IF NOT EXISTS delivery_fee NUMERIC(12,2),
    ADD COLUMN IF NOT EXISTS vehicle_arrived BOOLEAN,
    ADD COLUMN IF NOT EXISTS parking_area VARCHAR(100),
    ADD COLUMN IF NOT EXISTS preparation_checks TEXT,
    ADD COLUMN IF NOT EXISTS supervisor_pickup_checks TEXT,
    ADD COLUMN IF NOT EXISTS review_status VARCHAR(30),
    ADD COLUMN IF NOT EXISTS correction_reason TEXT,
    ADD COLUMN IF NOT EXISTS supervisor_reviewed_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS dispatch_review_status VARCHAR(30),
    ADD COLUMN IF NOT EXISTS dispatch_review_reason TEXT,
    ADD COLUMN IF NOT EXISTS vehicle_verified_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS vehicle_verified_by UUID REFERENCES warehouse_admin(user_id),
    ADD COLUMN IF NOT EXISTS vehicle_verification_checks TEXT,
    ADD COLUMN IF NOT EXISTS dispatch_review_checks TEXT,
    ADD COLUMN IF NOT EXISTS supervisor_review_checks TEXT;