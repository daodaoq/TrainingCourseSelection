CREATE TABLE IF NOT EXISTS message_outbox (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  route VARCHAR(80) NOT NULL,
  aggregate_id BIGINT NOT NULL,
  status VARCHAR(20) NOT NULL,
  attempts INT NOT NULL DEFAULT 0,
  next_attempt_at DATETIME NOT NULL,
  last_error VARCHAR(500),
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL,
  INDEX idx_outbox_dispatch(status,next_attempt_at,id),
  INDEX idx_outbox_aggregate(route,aggregate_id,status),
  INDEX idx_outbox_recovery(status,updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
