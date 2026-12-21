CREATE TABLE IF NOT EXISTS knowledge_document (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  owner_id BIGINT NOT NULL DEFAULT 0,
  title VARCHAR(160) NOT NULL,
  source VARCHAR(200) NOT NULL,
  body MEDIUMTEXT NOT NULL,
  created_at DATETIME NOT NULL,
  index_state VARCHAR(20) NOT NULL DEFAULT 'READY',
  INDEX idx_knowledge_owner(owner_id),
  INDEX idx_knowledge_index_state(index_state,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
