-- Migration V23: Allow custom availability strings (via "Other" option) on provider profiles
ALTER TABLE provider_profile DROP CONSTRAINT IF EXISTS chk_provider_availability;
