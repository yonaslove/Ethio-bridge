-- Promote existing primary admin (admin@ethiobridge.et) to SUPER_ADMIN
INSERT INTO user_roles (user_id, role)
SELECT id, 'SUPER_ADMIN'
FROM app_user
WHERE LOWER(email) = 'admin@ethiobridge.et'
ON CONFLICT DO NOTHING;
