-- Ensure primary demo providers display as verified in browse feed
UPDATE app_user
SET is_verified = true
WHERE email IN ('provider1@ethiobridge.et', 'provider2@ethiobridge.et');
