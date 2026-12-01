-- V003 (Sprint 1): Equipos de preparación (Equipment) y Perfiles de Agua (WaterProfile)

CREATE TABLE IF NOT EXISTS equipment (
  id VARCHAR(36) NOT NULL,
  user_id VARCHAR(36) NOT NULL,
  type VARCHAR(40) NOT NULL,
  brand VARCHAR(100) NULL,
  model VARCHAR(120) NULL,
  name VARCHAR(160) NOT NULL,
  settings_scale VARCHAR(140) NULL,
  notes TEXT NULL,
  is_demo BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  CONSTRAINT fk_equipment_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_equipment_user ON equipment (user_id);

CREATE TABLE IF NOT EXISTS water_profiles (
  id VARCHAR(36) NOT NULL,
  user_id VARCHAR(36) NOT NULL,
  name VARCHAR(160) NOT NULL,
  source VARCHAR(140) NULL,
  tds_ppm DOUBLE PRECISION NULL,
  hardness_gh DOUBLE PRECISION NULL,
  alkalinity_kh DOUBLE PRECISION NULL,
  minerals VARCHAR(240) NULL,
  measured_at DATE NULL,
  notes TEXT NULL,
  is_demo BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  CONSTRAINT fk_water_profiles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_water_profiles_user ON water_profiles (user_id);
