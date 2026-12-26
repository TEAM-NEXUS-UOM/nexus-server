-- Allow SKIPPED trip stops without requiring failure_reason (still required for FAILED)
ALTER TABLE trip_stop
    DROP CONSTRAINT ck_trip_stop_failure;

ALTER TABLE trip_stop
    ADD CONSTRAINT ck_trip_stop_failure
    CHECK (status <> 'FAILED' OR failure_reason IS NOT NULL);
