-- BrewLab Sprint 1 (PostgreSQL): Script DDL consolidado de referencia.
-- Para crear la base en PostgreSQL:
--   CREATE DATABASE brewlab_sprint1;
--   \c brewlab_sprint1
-- La aplicación aplica automáticamente V001..V003 mediante SchemaMigrator al arrancar.

CREATE TABLE IF NOT EXISTS users (
  id VARCHAR(36) NOT NULL,
  email VARCHAR(190) NOT NULL,
  display_name VARCHAR(120) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  role VARCHAR(20) NOT NULL DEFAULT 'USUARIO',
  active BOOLEAN NOT NULL DEFAULT TRUE,
  is_demo BOOLEAN NOT NULL DEFAULT FALSE,
  token_version INT NOT NULL DEFAULT 1,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  last_login_at TIMESTAMP NULL,
  PRIMARY KEY (id),
  CONSTRAINT uq_users_email UNIQUE (email)
);

CREATE INDEX IF NOT EXISTS idx_users_role ON users (role);
CREATE INDEX IF NOT EXISTS idx_users_active ON users (active);

CREATE TABLE IF NOT EXISTS coffee_lots (
  id VARCHAR(36) NOT NULL,
  user_id VARCHAR(36) NOT NULL,
  code VARCHAR(64) NOT NULL,
  name VARCHAR(180) NOT NULL,
  country VARCHAR(100) NULL,
  region VARCHAR(100) NULL,
  municipality VARCHAR(100) NULL,
  farm VARCHAR(140) NULL,
  producer VARCHAR(140) NULL,
  species VARCHAR(80) NULL,
  variety VARCHAR(140) NULL,
  process VARCHAR(120) NULL,
  altitude_min INT NULL,
  altitude_max INT NULL,
  harvest VARCHAR(40) NULL,
  received_on DATE NULL,
  moisture_pct DOUBLE PRECISION NULL,
  density DOUBLE PRECISION NULL,
  screen_size VARCHAR(40) NULL,
  notes TEXT NULL,
  is_demo BOOLEAN NOT NULL DEFAULT FALSE,
  archived_at TIMESTAMP NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  CONSTRAINT fk_coffee_lots_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_coffee_lots_user ON coffee_lots (user_id);

CREATE TABLE IF NOT EXISTS roast_batches (
  id VARCHAR(36) NOT NULL,
  user_id VARCHAR(36) NOT NULL,
  coffee_lot_id VARCHAR(36) NOT NULL,
  batch_code VARCHAR(64) NOT NULL,
  roast_date DATE NOT NULL,
  roast_level VARCHAR(60) NULL,
  roaster VARCHAR(140) NULL,
  machine VARCHAR(140) NULL,
  roast_notes TEXT NULL,
  weight_loss_pct DOUBLE PRECISION NULL,
  agtron DOUBLE PRECISION NULL,
  opened_on DATE NULL,
  preferred_by_date DATE NULL,
  available_weight_g DOUBLE PRECISION NULL,
  is_demo BOOLEAN NOT NULL DEFAULT FALSE,
  archived_at TIMESTAMP NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  CONSTRAINT fk_roast_batches_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_roast_batches_lot FOREIGN KEY (coffee_lot_id) REFERENCES coffee_lots (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_roast_batches_lot ON roast_batches (coffee_lot_id);
CREATE INDEX IF NOT EXISTS idx_roast_batches_user ON roast_batches (user_id);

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
