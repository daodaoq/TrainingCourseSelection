CREATE TABLE IF NOT EXISTS stored_file (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  owner_id BIGINT NOT NULL,
  purpose VARCHAR(40) NOT NULL,
  original_name VARCHAR(180) NOT NULL,
  content_type VARCHAR(120) NOT NULL,
  object_key VARCHAR(240) NOT NULL UNIQUE,
  size_bytes BIGINT NOT NULL,
  sha256 CHAR(64) NOT NULL,
  state VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
  created_at DATETIME NOT NULL,
  INDEX idx_file_owner(owner_id,state,created_at),
  INDEX idx_file_state(state,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
