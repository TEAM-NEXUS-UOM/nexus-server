
-- Keep existing migration history intact; add rejection support in a new migration.
ALTER TABLE vehicle_pass
    ADD COLUMN rejection_reason TEXT;

ALTER TABLE vehicle_pass
    DROP CONSTRAINT ck_vehicle_pass_status;

ALTER TABLE vehicle_pass
    ADD CONSTRAINT ck_vehicle_pass_status
    CHECK (status IN ('REQUESTED', 'ISSUED', 'USED', 'CANCELLED', 'REJECTED'));

ALTER TABLE vehicle_pass
    ADD CONSTRAINT ck_vehicle_pass_rejected
    CHECK (status <> 'REJECTED' OR (rejection_reason IS NOT NULL AND length(trim(rejection_reason)) > 0));
