CREATE TABLE IF NOT EXISTS knowledge_import_job (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, owner_id BIGINT NOT NULL, title VARCHAR(160) NOT NULL,
 source VARCHAR(200) NOT NULL, file_name VARCHAR(180) NOT NULL, file_type VARCHAR(20) NOT NULL, extracted_text MEDIUMTEXT NOT NULL,
 text_length INT NOT NULL, page_count INT NOT NULL, status VARCHAR(20) NOT NULL, attempts INT NOT NULL DEFAULT 0,
 document_id BIGINT NULL, file_id BIGINT NULL, error_message VARCHAR(500) NULL, created_at DATETIME NOT NULL, updated_at DATETIME NOT NULL,
 INDEX idx_import_status(status,updated_at), INDEX idx_import_owner(owner_id,created_at), INDEX idx_import_document(document_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS knowledge_import_quota (
 owner_id BIGINT PRIMARY KEY
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
