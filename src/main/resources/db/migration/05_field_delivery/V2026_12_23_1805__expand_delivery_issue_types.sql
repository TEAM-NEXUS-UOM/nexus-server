-- Expand allowed issue_type values on delivery_issue to match DeliveryIssueType enum
ALTER TABLE delivery_issue
    DROP CONSTRAINT ck_delivery_issue_type;

ALTER TABLE delivery_issue
    ADD CONSTRAINT ck_delivery_issue_type CHECK (issue_type IN (
        'VEHICLE_BREAKDOWN',
        'ROAD_BLOCKED',
        'OUTLET_CLOSED',
        'ACCIDENT',
        'STOCK_SHORTAGE',
        'CARGO_ISSUE',
        'PRODUCT_DEFECT',
        'PRODUCT_RETURN',
        'PAYMENT_ISSUE',
        'OTHER'
    ));
