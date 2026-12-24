-- Flyway V6: Dedicated platform-operator flag for pre-tenant onboarding review.
-- Defaults to FALSE for all existing and new users; never grants cross-office access automatically.
-- Strictly additive; V1-V5 remain untouched.

ALTER TABLE users
  ADD COLUMN is_platform_admin boolean NOT NULL DEFAULT FALSE;
