-- The delivery agent who goes with the lorry to collect stock from the warehouse.
-- Nullable so lorry trips made before this change stay valid; the API requires it for new trips.
ALTER TABLE shipment_trip
    ADD COLUMN agent_id UUID;

ALTER TABLE shipment_trip
    ADD CONSTRAINT fk_shipment_trip_agent FOREIGN KEY (agent_id) REFERENCES agent (user_id);

CREATE INDEX ix_shipment_trip_agent ON shipment_trip (agent_id);
