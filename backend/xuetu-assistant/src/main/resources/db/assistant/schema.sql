CREATE TABLE IF NOT EXISTS ai_conversation (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, student_id BIGINT NOT NULL, role_scope VARCHAR(20) NOT NULL DEFAULT 'STUDENT', title VARCHAR(120) NOT NULL, created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL,
 FOREIGN KEY(student_id) REFERENCES student(id), INDEX idx_conversation_student(student_id,updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS ai_message (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, conversation_id BIGINT NOT NULL, role VARCHAR(20) NOT NULL, content MEDIUMTEXT NOT NULL,
 reply_json MEDIUMTEXT NULL, created_at DATETIME NOT NULL,
 FOREIGN KEY(conversation_id) REFERENCES ai_conversation(id), INDEX idx_message_conversation(conversation_id,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS ai_request_log (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, conversation_id BIGINT NOT NULL, student_id BIGINT NOT NULL, mode VARCHAR(20) NOT NULL,
 duration_ms BIGINT NOT NULL, tool_count INT NOT NULL, source_count INT NOT NULL, created_at DATETIME NOT NULL,
 INDEX idx_ai_request_time(created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS ai_tool_log (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, request_id BIGINT NOT NULL, tool_name VARCHAR(100) NOT NULL,
 success BOOLEAN NOT NULL, duration_ms BIGINT NOT NULL, created_at DATETIME NOT NULL,
 FOREIGN KEY(request_id) REFERENCES ai_request_log(id), INDEX idx_ai_tool_name(tool_name,created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
