-- Add optional GPS coordinates (latitude/longitude) to delivery_issue
ALTER TABLE delivery_issue
    ADD COLUMN latitude  NUMERIC(9,6),
    ADD COLUMN longitude NUMERIC(9,6),
    ADD CONSTRAINT ck_delivery_issue_latlng_pair CHECK ((latitude IS NULL) = (longitude IS NULL)),
    ADD CONSTRAINT ck_delivery_issue_lat         CHECK (latitude  IS NULL OR latitude  BETWEEN -90  AND 90),
    ADD CONSTRAINT ck_delivery_issue_lng         CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180);
