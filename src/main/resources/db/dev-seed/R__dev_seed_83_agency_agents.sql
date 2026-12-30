
-- Same dev password as the other seed users.
INSERT INTO app_user (user_id, full_name, email, contact_number, password_hash, role, account_status)
VALUES
    ('51300000-0000-4000-8000-000000000001', 'Tharindu Bandara', 'agent2@nexus.lk', '0771000102',
     '$2a$10$xvczNZ6JYN03mxNz.X7GqurPvYeQSJFLIlszbsOtHhXeDjjxpJJ12', 'AGENT', 'ACTIVE'),
    ('51300000-0000-4000-8000-000000000002', 'Isuru Wickramasinghe', 'agent3@nexus.lk', '0771000103',
     '$2a$10$xvczNZ6JYN03mxNz.X7GqurPvYeQSJFLIlszbsOtHhXeDjjxpJJ12', 'AGENT', 'ACTIVE')
    ON CONFLICT DO NOTHING;

INSERT INTO agent (user_id, role, agency_id, employee_code)
VALUES
    ('51300000-0000-4000-8000-000000000001', 'AGENT', '00000000-0000-0000-0000-0000000000a1', 'AGT-002'),
    ('51300000-0000-4000-8000-000000000002', 'AGENT', '00000000-0000-0000-0000-0000000000a1', 'AGT-003')
    ON CONFLICT DO NOTHING;