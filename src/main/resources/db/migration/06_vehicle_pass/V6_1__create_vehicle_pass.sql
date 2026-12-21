
--  When the agency sends a lorry to the warehouse it names the agent going with it.
--  A pass is created for that lorry trip; the warehouse admin issues it and the
--  warehouse supervisor checks it at the gate on pickup day.


CREATE TABLE vehicle_pass (
    pass_id           UUID         NOT NULL DEFAULT gen_random_uuid(),
    pass_number       VARCHAR(30)  NOT NULL,             -- readable gate number, e.g. VP-20261222-4F9A2C
    shipment_trip_id  UUID         NOT NULL,             -- vehicle + driver come from here
    agent_id          UUID         NOT NULL,             -- the agent travelling with the lorry
    status            VARCHAR(20)  NOT NULL DEFAULT 'REQUESTED',
    valid_on          DATE         NOT NULL,             -- the pickup day the pass is valid for
    issued_by         UUID,                              -- warehouse admin
    issued_at         TIMESTAMPTZ,
    verified_by       UUID,                              -- warehouse supervisor at the gate
    verified_at       TIMESTAMPTZ,
    cancel_reason     TEXT,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT pk_vehicle_pass              PRIMARY KEY (pass_id),
    CONSTRAINT uq_vehicle_pass_number       UNIQUE (pass_number),
    CONSTRAINT uq_vehicle_pass_trip         UNIQUE (shipment_trip_id),      -- one pass per lorry trip
    CONSTRAINT fk_vehicle_pass_trip         FOREIGN KEY (shipment_trip_id) REFERENCES shipment_trip (shipment_trip_id),
    CONSTRAINT fk_vehicle_pass_agent        FOREIGN KEY (agent_id)         REFERENCES agent (user_id),
    CONSTRAINT fk_vehicle_pass_issuer       FOREIGN KEY (issued_by)        REFERENCES warehouse_admin (user_id),
    CONSTRAINT fk_vehicle_pass_verifier     FOREIGN KEY (verified_by)      REFERENCES warehouse_supervisor (user_id),
    CONSTRAINT ck_vehicle_pass_status       CHECK (status IN ('REQUESTED','ISSUED','USED','CANCELLED')),
    -- ISSUED and USED passes must say who issued them and when
    CONSTRAINT ck_vehicle_pass_issued       CHECK (status NOT IN ('ISSUED','USED')
                                                   OR (issued_by IS NOT NULL AND issued_at IS NOT NULL)),
    -- USED passes must say who checked them at the gate and when
    CONSTRAINT ck_vehicle_pass_used         CHECK (status <> 'USED'
                                                   OR (verified_by IS NOT NULL AND verified_at IS NOT NULL)),
    -- A cancelled pass needs a reason
    CONSTRAINT ck_vehicle_pass_cancelled    CHECK (status <> 'CANCELLED' OR cancel_reason IS NOT NULL),
    CONSTRAINT ck_vehicle_pass_times        CHECK (verified_at IS NULL OR issued_at IS NULL OR verified_at >= issued_at)
);

CREATE INDEX idx_vehicle_pass_status ON vehicle_pass (status);
CREATE INDEX idx_vehicle_pass_agent  ON vehicle_pass (agent_id);
