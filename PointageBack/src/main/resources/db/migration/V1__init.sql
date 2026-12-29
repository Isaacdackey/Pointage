-- ============================================================================
-- GeoFleet GPS (Pointage) — Migration V1 (Idempotente PostgreSQL)
-- Inclut tables, index composites, contraintes d'unicite et cles etrangeres.
-- PostGIS (optionnel) : decommenter la ligne ci-dessous apres activation Neon :
--   CREATE EXTENSION IF NOT EXISTS postgis;
-- ============================================================================

CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    full_name VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(40) NOT NULL,
    phone VARCHAR(60),
    location VARCHAR(255),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    last_login TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS vehicles (
    id BIGSERIAL PRIMARY KEY,
    registration_number VARCHAR(100) NOT NULL UNIQUE,
    make VARCHAR(100) NOT NULL,
    model VARCHAR(100) NOT NULL,
    type VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'DISPONIBLE',
    current_tracker_id VARCHAR(120),
    assigned_driver_id BIGINT,
    assigned_driver_name VARCHAR(255),
    assigned_driver_phone VARCHAR(60),
    odometer_km INTEGER NOT NULL DEFAULT 0,
    technical_inspection_expiry DATE,
    insurance_expiry DATE,
    registration_card_number VARCHAR(120),
    can_cut_engine_remotely BOOLEAN DEFAULT FALSE,
    last_latitude DOUBLE PRECISION,
    last_longitude DOUBLE PRECISION,
    last_speed_kph DOUBLE PRECISION,
    last_heading INTEGER,
    last_ignition BOOLEAN,
    last_gps_time TIMESTAMPTZ,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS drivers (
    id BIGSERIAL PRIMARY KEY,
    full_name VARCHAR(255) NOT NULL,
    license_number VARCHAR(120) NOT NULL UNIQUE,
    phone VARCHAR(60) NOT NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'ACTIF',
    assigned_vehicle_id BIGINT,
    rating DOUBLE PRECISION DEFAULT 5.0,
    completed_missions INTEGER DEFAULT 0,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS trackers (
    id BIGSERIAL PRIMARY KEY,
    identifier VARCHAR(120) NOT NULL UNIQUE,
    vendor VARCHAR(120) NOT NULL,
    model VARCHAR(120) NOT NULL,
    protocol VARCHAR(80) NOT NULL DEFAULT 'TCP/GT06',
    status VARCHAR(40) NOT NULL DEFAULT 'ACTIF',
    battery_percent INTEGER DEFAULT 100,
    last_seen_at TIMESTAMPTZ,
    vehicle_id BIGINT
);

CREATE TABLE IF NOT EXISTS gps_positions (
    id BIGSERIAL PRIMARY KEY,
    vehicle_id BIGINT NOT NULL,
    tracker_id VARCHAR(120) NOT NULL,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    event_time TIMESTAMPTZ NOT NULL,
    received_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    speed_kph DOUBLE PRECISION DEFAULT 0.0,
    heading INTEGER DEFAULT 0,
    ignition BOOLEAN DEFAULT FALSE,
    CONSTRAINT uk_gps_tracker_event_time UNIQUE (tracker_id, event_time)
);

CREATE TABLE IF NOT EXISTS geo_sites (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    category VARCHAR(60) NOT NULL,
    address VARCHAR(500) NOT NULL,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    radius_meters INTEGER NOT NULL DEFAULT 20,
    min_stop_duration_minutes INTEGER NOT NULL DEFAULT 2,
    contact_name VARCHAR(255),
    contact_phone VARCHAR(60),
    notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS site_visit_logs (
    id BIGSERIAL PRIMARY KEY,
    site_id BIGINT NOT NULL,
    site_name VARCHAR(255) NOT NULL,
    vehicle_id VARCHAR(60) NOT NULL,
    vehicle_reg VARCHAR(100) NOT NULL,
    driver_name VARCHAR(255),
    entered_at TIMESTAMP NOT NULL,
    exited_at TIMESTAMP,
    duration_minutes INTEGER DEFAULT 0,
    was_stop_confirmed BOOLEAN DEFAULT FALSE,
    mission_id VARCHAR(60),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS missions (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(80) NOT NULL UNIQUE,
    title VARCHAR(255) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PLANIFIEE',
    vehicle_id BIGINT NOT NULL,
    vehicle_reg VARCHAR(100) NOT NULL,
    driver_id BIGINT NOT NULL,
    driver_name VARCHAR(255) NOT NULL,
    origin_name VARCHAR(255) NOT NULL,
    destination_name VARCHAR(255) NOT NULL,
    origin_site_id BIGINT,
    destination_site_id BIGINT,
    planned_start_time TIMESTAMPTZ NOT NULL,
    planned_end_time TIMESTAMPTZ NOT NULL,
    actual_start_time TIMESTAMPTZ,
    actual_end_time TIMESTAMPTZ,
    distance_km DOUBLE PRECISION DEFAULT 0.0,
    notes TEXT,
    gps_departure_detected BOOLEAN DEFAULT FALSE,
    gps_arrival_detected BOOLEAN DEFAULT FALSE,
    has_deviation BOOLEAN DEFAULT FALSE,
    deviation_details VARCHAR(500),
    delay_minutes INTEGER DEFAULT 0,
    is_delayed BOOLEAN DEFAULT FALSE,
    current_progress_percent INTEGER DEFAULT 0,
    last_checkpoint_passed VARCHAR(255),
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS alerts (
    id BIGSERIAL PRIMARY KEY,
    type VARCHAR(60) NOT NULL,
    severity VARCHAR(40) NOT NULL,
    vehicle_id BIGINT NOT NULL,
    vehicle_reg VARCHAR(100) NOT NULL,
    driver_name VARCHAR(255),
    mission_id BIGINT,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(40) NOT NULL DEFAULT 'NOUVELLE',
    description TEXT NOT NULL,
    route_info VARCHAR(255),
    detected_location VARCHAR(255),
    current_speed_kph DOUBLE PRECISION,
    max_speed_allowed DOUBLE PRECISION,
    assigned_to VARCHAR(255),
    action_type VARCHAR(120),
    resolution_note TEXT,
    handled_at TIMESTAMPTZ
);

CREATE TABLE IF NOT EXISTS maintenance_records (
    id BIGSERIAL PRIMARY KEY,
    vehicle_id BIGINT NOT NULL,
    vehicle_reg VARCHAR(100) NOT NULL,
    type VARCHAR(60) NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    service_date DATE NOT NULL,
    cost_cfa DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    provider VARCHAR(255) NOT NULL,
    odometer_km INTEGER NOT NULL DEFAULT 0,
    status VARCHAR(40) NOT NULL DEFAULT 'TERMINEE',
    performed_by VARCHAR(255),
    next_due_date DATE,
    next_due_odometer_km INTEGER,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS scheduled_deadlines (
    id BIGSERIAL PRIMARY KEY,
    vehicle_id BIGINT NOT NULL,
    vehicle_reg VARCHAR(100) NOT NULL,
    type VARCHAR(60) NOT NULL,
    title VARCHAR(255) NOT NULL,
    due_date DATE NOT NULL,
    reminder_lead_days INTEGER NOT NULL DEFAULT 7,
    odometer_due_km INTEGER,
    current_odometer_km INTEGER,
    status VARCHAR(40) NOT NULL DEFAULT 'VALIDE',
    provider_or_policy_number VARCHAR(255),
    notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS system_settings (
    id BIGINT PRIMARY KEY,
    max_speed_kph INTEGER NOT NULL DEFAULT 90,
    signal_loss_minutes INTEGER NOT NULL DEFAULT 15,
    departure_delay_tolerance_minutes INTEGER NOT NULL DEFAULT 20,
    geofence_radius_meters INTEGER NOT NULL DEFAULT 500,
    updated_by VARCHAR(255),
    updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGSERIAL PRIMARY KEY,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actor VARCHAR(255) NOT NULL,
    role VARCHAR(60) NOT NULL,
    action VARCHAR(120) NOT NULL,
    target_entity VARCHAR(255) NOT NULL,
    details TEXT,
    ip_address VARCHAR(80)
);

-- Index composites & recherche rapide
CREATE INDEX IF NOT EXISTS idx_gps_vehicle_event_time ON gps_positions (vehicle_id, event_time DESC);
CREATE INDEX IF NOT EXISTS idx_missions_vehicle_status ON missions (vehicle_id, status);
CREATE INDEX IF NOT EXISTS idx_missions_driver_status ON missions (driver_id, status);
CREATE INDEX IF NOT EXISTS idx_missions_planned_start ON missions (planned_start_time DESC);
CREATE INDEX IF NOT EXISTS idx_alerts_status_occurred ON alerts (status, occurred_at DESC);
CREATE INDEX IF NOT EXISTS idx_alerts_vehicle ON alerts (vehicle_id);
CREATE INDEX IF NOT EXISTS idx_maintenance_vehicle_date ON maintenance_records (vehicle_id, service_date DESC);
CREATE INDEX IF NOT EXISTS idx_deadlines_vehicle ON scheduled_deadlines (vehicle_id);
CREATE INDEX IF NOT EXISTS idx_deadlines_due_date ON scheduled_deadlines (due_date);
CREATE INDEX IF NOT EXISTS idx_deadlines_type ON scheduled_deadlines (type);
CREATE INDEX IF NOT EXISTS idx_audit_timestamp ON audit_logs (occurred_at DESC);
CREATE INDEX IF NOT EXISTS idx_audit_action ON audit_logs (action);

-- Cles etrangeres explicites (blocs idempotents compatibles bases existantes)
DO $$ BEGIN
    ALTER TABLE site_visit_logs ADD CONSTRAINT fk_visit_site FOREIGN KEY (site_id) REFERENCES geo_sites(id) ON DELETE CASCADE;
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    ALTER TABLE gps_positions ADD CONSTRAINT fk_gps_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id) ON DELETE CASCADE;
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    ALTER TABLE missions ADD CONSTRAINT fk_missions_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id) ON DELETE RESTRICT;
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    ALTER TABLE missions ADD CONSTRAINT fk_missions_driver FOREIGN KEY (driver_id) REFERENCES drivers(id) ON DELETE RESTRICT;
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    ALTER TABLE missions ADD CONSTRAINT fk_missions_origin_site FOREIGN KEY (origin_site_id) REFERENCES geo_sites(id) ON DELETE SET NULL;
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    ALTER TABLE missions ADD CONSTRAINT fk_missions_dest_site FOREIGN KEY (destination_site_id) REFERENCES geo_sites(id) ON DELETE SET NULL;
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    ALTER TABLE alerts ADD CONSTRAINT fk_alerts_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id) ON DELETE CASCADE;
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    ALTER TABLE alerts ADD CONSTRAINT fk_alerts_mission FOREIGN KEY (mission_id) REFERENCES missions(id) ON DELETE SET NULL;
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    ALTER TABLE maintenance_records ADD CONSTRAINT fk_maint_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id) ON DELETE CASCADE;
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    ALTER TABLE scheduled_deadlines ADD CONSTRAINT fk_deadlines_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id) ON DELETE CASCADE;
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- Seed singleton settings row
INSERT INTO system_settings (id, max_speed_kph, signal_loss_minutes, departure_delay_tolerance_minutes, geofence_radius_meters, updated_at)
VALUES (1, 90, 15, 20, 500, CURRENT_TIMESTAMP)
ON CONFLICT (id) DO NOTHING;
