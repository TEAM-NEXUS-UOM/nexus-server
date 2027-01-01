-- QR tokens are generated only when the warehouse admin issues a pass.
-- Existing requested passes remain valid and receive a token on issue.
ALTER TABLE vehicle_pass ADD COLUMN qr_token VARCHAR(64);
ALTER TABLE vehicle_pass ADD CONSTRAINT uq_vehicle_pass_qr_token UNIQUE (qr_token);
