INSERT INTO app_user (user_id, full_name, email, password_hash, role, account_status)
VALUES ('00000000-0000-0000-0000-000000000001', 'Dev Super Admin', 'superadmin@nexus.lk',
        '$2a$10$Zn/s1M3G4aywjtwtehA.Hu4E/KN/7HEW2EOfHrmfnmtxq4RlWdRE.', 'SUPER_ADMIN', 'ACTIVE')
ON CONFLICT DO NOTHING;

INSERT INTO super_admin (user_id, role)
VALUES ('00000000-0000-0000-0000-000000000001', 'SUPER_ADMIN')
ON CONFLICT DO NOTHING;

INSERT INTO app_user (user_id, full_name, email, password_hash, role, account_status, created_by)
VALUES ('00000000-0000-0000-0000-000000000002', 'Dev Manufacturing Admin', 'mfgadmin@nexus.lk',
        '$2a$10$Zn/s1M3G4aywjtwtehA.Hu4E/KN/7HEW2EOfHrmfnmtxq4RlWdRE.', 'MANUFACTURING_ADMIN', 'ACTIVE',
        '00000000-0000-0000-0000-000000000001')
ON CONFLICT DO NOTHING;

INSERT INTO manufacturing_admin (user_id, role, created_by)
VALUES ('00000000-0000-0000-0000-000000000002', 'MANUFACTURING_ADMIN', '00000000-0000-0000-0000-000000000001')
ON CONFLICT DO NOTHING;

INSERT INTO warehouse (warehouse_id, warehouse_code, warehouse_name, address, is_active, created_by)
VALUES ('00000000-0000-0000-0000-0000000000b1', 'WH-DEV-01', 'Dev Warehouse', 'Colombo, Sri Lanka', TRUE,
        '00000000-0000-0000-0000-000000000002')
ON CONFLICT DO NOTHING;

INSERT INTO agency (agency_id, agency_code, agency_name, contact_number, address, is_active, created_by)
VALUES ('00000000-0000-0000-0000-0000000000a1', 'AG-DEV-01', 'Dev Agency', '0110000000', 'Colombo, Sri Lanka', TRUE,
        '00000000-0000-0000-0000-000000000002')
ON CONFLICT DO NOTHING;

INSERT INTO app_user (user_id, full_name, email, password_hash, role, account_status)
VALUES ('00000000-0000-0000-0000-000000000003', 'Dev Warehouse Admin', 'warehouseadmin@nexus.lk',
        '$2a$10$Zn/s1M3G4aywjtwtehA.Hu4E/KN/7HEW2EOfHrmfnmtxq4RlWdRE.', 'WAREHOUSE_ADMIN', 'ACTIVE')
ON CONFLICT DO NOTHING;

INSERT INTO warehouse_admin (user_id, role, warehouse_id)
VALUES ('00000000-0000-0000-0000-000000000003', 'WAREHOUSE_ADMIN', '00000000-0000-0000-0000-0000000000b1')
ON CONFLICT DO NOTHING;

INSERT INTO app_user (user_id, full_name, email, password_hash, role, account_status)
VALUES ('00000000-0000-0000-0000-000000000004', 'Dev Warehouse Supervisor', 'supervisor@nexus.lk',
        '$2a$10$Zn/s1M3G4aywjtwtehA.Hu4E/KN/7HEW2EOfHrmfnmtxq4RlWdRE.', 'WAREHOUSE_SUPERVISOR', 'ACTIVE')
ON CONFLICT DO NOTHING;

INSERT INTO warehouse_supervisor (user_id, role, warehouse_id)
VALUES ('00000000-0000-0000-0000-000000000004', 'WAREHOUSE_SUPERVISOR', '00000000-0000-0000-0000-0000000000b1')
ON CONFLICT DO NOTHING;

INSERT INTO app_user (user_id, full_name, email, password_hash, role, account_status)
VALUES ('00000000-0000-0000-0000-000000000005', 'Dev Agency Manager', 'agencymanager@nexus.lk',
        '$2a$10$Zn/s1M3G4aywjtwtehA.Hu4E/KN/7HEW2EOfHrmfnmtxq4RlWdRE.', 'AGENCY_MANAGER', 'ACTIVE')
ON CONFLICT DO NOTHING;

INSERT INTO agency_manager (user_id, role, agency_id)
VALUES ('00000000-0000-0000-0000-000000000005', 'AGENCY_MANAGER', '00000000-0000-0000-0000-0000000000a1')
ON CONFLICT DO NOTHING;

INSERT INTO app_user (user_id, full_name, email, password_hash, role, account_status)
VALUES ('00000000-0000-0000-0000-000000000006', 'Dev Agent', 'agent@nexus.lk',
        '$2a$10$Zn/s1M3G4aywjtwtehA.Hu4E/KN/7HEW2EOfHrmfnmtxq4RlWdRE.', 'AGENT', 'ACTIVE')
ON CONFLICT DO NOTHING;

INSERT INTO agent (user_id, role, agency_id, employee_code)
VALUES ('00000000-0000-0000-0000-000000000006', 'AGENT', '00000000-0000-0000-0000-0000000000a1', 'AGT-001')
ON CONFLICT DO NOTHING;
