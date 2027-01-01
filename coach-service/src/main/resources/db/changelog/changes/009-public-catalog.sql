--liquibase formatted sql

--changeset coachhub:coach-009-catalog
CREATE INDEX idx_catalog_active_offering
    ON offerings (coach_id, specialization_code, format, price_minor)
    WHERE active;
CREATE INDEX idx_catalog_approved
    ON kyc_applications (coach_id) WHERE status = 'APPROVED';
CREATE INDEX idx_catalog_experience ON coach_profiles (experience_years, id);

-- One row per active offering. Neither user IDs nor KYC metadata are exposed.
CREATE VIEW catalog_offerings AS
SELECT o.id AS offering_id, o.coach_id, o.title, o.specialization_code,
       o.format, o.duration_minutes, o.price_minor, o.currency,
       c.display_name, c.city, c.experience_years,
       CAST(NULL AS numeric(3,2)) AS rating
FROM unblocked_coach_profiles c
JOIN offerings o ON o.coach_id = c.id AND o.active
WHERE EXISTS (
    SELECT 1 FROM kyc_applications a
    WHERE a.coach_id = c.id AND a.status = 'APPROVED'
);

CREATE TABLE catalog_cache_version (
    singleton BOOLEAN PRIMARY KEY DEFAULT TRUE CHECK (singleton),
    version UUID NOT NULL DEFAULT gen_random_uuid()
);
INSERT INTO catalog_cache_version DEFAULT VALUES;

--rollback DROP TABLE catalog_cache_version;
--rollback DROP VIEW catalog_offerings;
--rollback DROP INDEX idx_catalog_experience;
--rollback DROP INDEX idx_catalog_approved;
--rollback DROP INDEX idx_catalog_active_offering;

--changeset coachhub:coach-009-version-function splitStatements:false
CREATE FUNCTION rotate_catalog_version() RETURNS trigger
LANGUAGE plpgsql AS $body$
BEGIN
    UPDATE catalog_cache_version SET version = gen_random_uuid() WHERE singleton;
    RETURN NULL;
END;
$body$;
--rollback DROP FUNCTION rotate_catalog_version();

--changeset coachhub:coach-009-invalidation
CREATE TRIGGER invalidate_catalog_profiles
AFTER INSERT OR UPDATE OR DELETE OR TRUNCATE ON coach_profiles
FOR EACH STATEMENT EXECUTE FUNCTION rotate_catalog_version();
CREATE TRIGGER invalidate_catalog_specializations
AFTER INSERT OR UPDATE OR DELETE OR TRUNCATE ON coach_specializations
FOR EACH STATEMENT EXECUTE FUNCTION rotate_catalog_version();
CREATE TRIGGER invalidate_catalog_offerings
AFTER INSERT OR UPDATE OR DELETE OR TRUNCATE ON offerings
FOR EACH STATEMENT EXECUTE FUNCTION rotate_catalog_version();
CREATE TRIGGER invalidate_catalog_kyc
AFTER INSERT OR UPDATE OR DELETE OR TRUNCATE ON kyc_applications
FOR EACH STATEMENT EXECUTE FUNCTION rotate_catalog_version();
CREATE TRIGGER invalidate_catalog_accounts
AFTER INSERT OR UPDATE OR DELETE OR TRUNCATE ON coach_account_status
FOR EACH STATEMENT EXECUTE FUNCTION rotate_catalog_version();
--rollback DROP TRIGGER invalidate_catalog_accounts ON coach_account_status;
--rollback DROP TRIGGER invalidate_catalog_kyc ON kyc_applications;
--rollback DROP TRIGGER invalidate_catalog_offerings ON offerings;
--rollback DROP TRIGGER invalidate_catalog_specializations ON coach_specializations;
--rollback DROP TRIGGER invalidate_catalog_profiles ON coach_profiles;
