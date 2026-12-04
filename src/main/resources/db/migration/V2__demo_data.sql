-- Demo data for a fictional company. Every person, system and value here is made up.
-- All demo passwords are "demo1234" (bcrypt hash below).

INSERT INTO app_user (id, username, display_name, job_title, password_hash, role, manager_id) VALUES
    (1, 'morgan', 'Morgan Reid',     'Operations Manager',      '$2a$10$.YHqBK60yQiaApzbPl0nYeXCLTmqbOAxtL7q0NU.ql5sw8FKXuOAG', 'MANAGER',  NULL),
    (2, 'sam',    'Sam Leblanc',     'Finance Systems Owner',   '$2a$10$.YHqBK60yQiaApzbPl0nYeXCLTmqbOAxtL7q0NU.ql5sw8FKXuOAG', 'MANAGER',  NULL),
    (3, 'riley',  'Riley MacDonald', 'Claims Systems Lead',     '$2a$10$.YHqBK60yQiaApzbPl0nYeXCLTmqbOAxtL7q0NU.ql5sw8FKXuOAG', 'MANAGER',  1),
    (4, 'avery',  'Avery Clarke',    'Claims Analyst',          '$2a$10$.YHqBK60yQiaApzbPl0nYeXCLTmqbOAxtL7q0NU.ql5sw8FKXuOAG', 'EMPLOYEE', 1),
    (5, 'jordan', 'Jordan Patel',    'Accounts Payable Clerk',  '$2a$10$.YHqBK60yQiaApzbPl0nYeXCLTmqbOAxtL7q0NU.ql5sw8FKXuOAG', 'EMPLOYEE', 1),
    (6, 'casey',  'Casey Tran',      'Internal Auditor',        '$2a$10$.YHqBK60yQiaApzbPl0nYeXCLTmqbOAxtL7q0NU.ql5sw8FKXuOAG', 'AUDITOR',  NULL);

INSERT INTO app_system (id, code, name, description, owner_id) VALUES
    (1, 'CLAIMS',    'Claims Management', 'Insurance claims intake, adjustment and approval', 3),
    (2, 'PAYMENTS',  'Payments',          'Supplier payments and vendor banking details',    2),
    (3, 'HR',        'HR Records',        'Employee records and compensation',               2),
    (4, 'REPORTING', 'Reporting Portal',  'Operational dashboards and data exports',         1);

INSERT INTO entitlement (id, system_id, code, name, description, risk_level) VALUES
    (1,  1, 'CLAIMS.VIEW',       'View claims',               'Read-only access to claims',                     'LOW'),
    (2,  1, 'CLAIMS.EDIT',       'Edit claims',               'Create and adjust claims',                       'MEDIUM'),
    (3,  1, 'CLAIMS.APPROVE',    'Approve claim payouts',     'Approve claim settlements for payment',          'HIGH'),
    (4,  2, 'PAY.CREATE',        'Create payments',           'Enter supplier payments',                        'MEDIUM'),
    (5,  2, 'PAY.APPROVE',       'Approve payments',          'Release supplier payments',                      'HIGH'),
    (6,  2, 'PAY.VENDOR_BANK',   'Edit vendor bank details',  'Change the bank account a supplier is paid to',  'HIGH'),
    (7,  3, 'HR.VIEW',           'View HR records',           'Read employee records',                          'MEDIUM'),
    (8,  3, 'HR.EDIT',           'Edit HR records',           'Change employee records and compensation',       'HIGH'),
    (9,  4, 'REPORTS.VIEW',      'View dashboards',           'Read operational dashboards',                    'LOW'),
    (10, 4, 'REPORTS.EXPORT',    'Export report data',        'Download report data as files',                  'MEDIUM');

INSERT INTO sod_rule (entitlement_a, entitlement_b, reason) VALUES
    (2, 3, 'One person could adjust a claim and approve its payout.'),
    (4, 5, 'One person could create a payment and approve it.'),
    (5, 6, 'One person could change a supplier''s bank details and approve payments to it.'),
    (4, 6, 'One person could change a supplier''s bank details and enter payments to it.');

INSERT INTO access_grant (user_id, entitlement_id, granted_at, end_date) VALUES
    (4, 1,  now() - INTERVAL '200 days', NULL),
    (4, 2,  now() - INTERVAL '200 days', NULL),
    (4, 9,  now() - INTERVAL '120 days', NULL),
    (5, 4,  now() - INTERVAL '40 days',  CURRENT_DATE + 30),
    (5, 9,  now() - INTERVAL '90 days',  NULL),
    (3, 1,  now() - INTERVAL '300 days', NULL),
    (3, 3,  now() - INTERVAL '20 days',  CURRENT_DATE + 60),
    (1, 9,  now() - INTERVAL '300 days', NULL),
    (1, 10, now() - INTERVAL '300 days', NULL),
    (2, 5,  now() - INTERVAL '10 days',  CURRENT_DATE + 80),
    (6, 9,  now() - INTERVAL '60 days',  NULL);

INSERT INTO access_request (requester_id, entitlement_id, justification, end_date, status, created_at) VALUES
    (5, 10, 'Monthly accounts payable aging report needs to be exported for the finance team.', CURRENT_DATE + 180, 'PENDING_MANAGER', now() - INTERVAL '1 day'),
    (4, 7,  'Checking employee start dates for a workers'' compensation claim investigation.',  CURRENT_DATE + 30,  'PENDING_MANAGER', now() - INTERVAL '2 hours');

INSERT INTO audit_event (occurred_at, actor_id, action, entity_type, entity_id, details) VALUES
    (now(), NULL, 'DEMO_DATA_LOADED', 'SYSTEM', 0, 'Fictional demo users, systems, entitlements, grants and requests loaded.');

-- Move the identity sequences past the explicit ids above.
SELECT setval(pg_get_serial_sequence('app_user', 'id'), (SELECT max(id) FROM app_user));
SELECT setval(pg_get_serial_sequence('app_system', 'id'), (SELECT max(id) FROM app_system));
SELECT setval(pg_get_serial_sequence('entitlement', 'id'), (SELECT max(id) FROM entitlement));
