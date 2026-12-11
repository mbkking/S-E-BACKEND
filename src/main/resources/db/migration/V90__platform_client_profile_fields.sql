-- V90: enrich platform client/org profile fields
ALTER TABLE platform_clients ADD COLUMN IF NOT EXISTS acronym VARCHAR(30);
ALTER TABLE platform_clients ADD COLUMN IF NOT EXISTS organization_type VARCHAR(80);
ALTER TABLE platform_clients ADD COLUMN IF NOT EXISTS country VARCHAR(100);
ALTER TABLE platform_clients ADD COLUMN IF NOT EXISTS city VARCHAR(100);
ALTER TABLE platform_clients ADD COLUMN IF NOT EXISTS address TEXT;
ALTER TABLE platform_clients ADD COLUMN IF NOT EXISTS phone VARCHAR(50);
ALTER TABLE platform_clients ADD COLUMN IF NOT EXISTS website VARCHAR(255);
ALTER TABLE platform_clients ADD COLUMN IF NOT EXISTS contact_name VARCHAR(120);
ALTER TABLE platform_clients ADD COLUMN IF NOT EXISTS contact_role VARCHAR(120);
ALTER TABLE platform_clients ADD COLUMN IF NOT EXISTS contact_person_email VARCHAR(320);
ALTER TABLE platform_clients ADD COLUMN IF NOT EXISTS contact_phone VARCHAR(50);
