-- Promote existing primary admin (admin@ethiobridge.et) to SUPER_ADMIN
INSERT INTO app_user_role (user_id, role)
SELECT id, 'SUPER_ADMIN'
FROM app_user
WHERE LOWER(email) = 'admin@ethiobridge.et'
ON CONFLICT DO NOTHING;
