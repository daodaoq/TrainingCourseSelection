CREATE TABLE IF NOT EXISTS knowledge_search_log (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, student_id BIGINT NOT NULL, query_text VARCHAR(1000) NOT NULL, embedding_mode VARCHAR(160) NOT NULL,
 hit_count INT NOT NULL, duration_ms BIGINT NOT NULL, success BOOLEAN NOT NULL, created_at DATETIME NOT NULL,
 INDEX idx_kb_log_time(created_at), INDEX idx_kb_log_student(student_id,created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
