CREATE TABLE IF NOT EXISTS business_attachment (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    business_type VARCHAR(32) NOT NULL,
    target_id BIGINT NOT NULL,
    parent_id BIGINT NOT NULL,
    uploaded_by BIGINT NOT NULL,
    original_name VARCHAR(180) NOT NULL,
    size_bytes BIGINT NOT NULL,
    sha256 CHAR(64) NOT NULL,
    object_key VARCHAR(255) NOT NULL UNIQUE,
    state VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME NOT NULL,
    INDEX idx_attachment_target (business_type, target_id, state),
    INDEX idx_attachment_parent (business_type, parent_id, state),
    INDEX idx_attachment_cleanup (state, id)
);
