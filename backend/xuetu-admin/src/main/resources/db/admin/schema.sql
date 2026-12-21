CREATE TABLE IF NOT EXISTS admin_operation_log (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, actor_id BIGINT NOT NULL, actor_name VARCHAR(80) NOT NULL,
 request_id VARCHAR(100) NULL, method VARCHAR(10) NOT NULL, target_path VARCHAR(255) NOT NULL,
 http_status INT NOT NULL, duration_ms BIGINT NOT NULL, created_at DATETIME NOT NULL,
 INDEX idx_admin_log_actor(actor_id,created_at), INDEX idx_admin_log_time(created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
