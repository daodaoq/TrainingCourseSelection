package cn.xuetu.config;

import java.sql.SQLException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Idempotent upgrades for existing installations, after the normal module schemas are loaded. */
@Component
@DependsOnDatabaseInitialization
public class DatabaseSchemaUpgrade implements InitializingBean {
    private static final Logger log = LoggerFactory.getLogger(DatabaseSchemaUpgrade.class);
    private final JdbcTemplate jdbc;

    public DatabaseSchemaUpgrade(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void afterPropertiesSet() {
        ensureColumn(
                "ai_conversation",
                "role_scope",
                "ALTER TABLE ai_conversation ADD COLUMN role_scope VARCHAR(20) NOT NULL DEFAULT 'STUDENT'");
        ensureColumn(
                "student",
                "avatar_version",
                "ALTER TABLE student ADD COLUMN avatar_version VARCHAR(36) NULL");
        ensureColumn(
                "knowledge_import_job",
                "file_id",
                "ALTER TABLE knowledge_import_job ADD COLUMN file_id BIGINT NULL");
        ensureColumn(
                "knowledge_document",
                "index_state",
                "ALTER TABLE knowledge_document ADD COLUMN index_state VARCHAR(20) NOT NULL DEFAULT 'READY'");
        ensureIndex(
                "knowledge_document",
                "idx_knowledge_index_state",
                "CREATE INDEX idx_knowledge_index_state ON knowledge_document(index_state, id)");
        ensureIndex(
                "knowledge_import_job",
                "idx_import_document",
                "CREATE INDEX idx_import_document ON knowledge_import_job(document_id)");
        ensureIndex(
                "enrollment_order",
                "idx_order_status_created",
                "CREATE INDEX idx_order_status_created ON enrollment_order(status, created_at)");
        ensureIndex(
                "exam_attempt",
                "idx_attempt_status_deadline",
                "CREATE INDEX idx_attempt_status_deadline ON exam_attempt(status, deadline_at)");
        ensureIndex(
                "payment_transaction",
                "idx_transaction_created",
                "CREATE INDEX idx_transaction_created ON payment_transaction(created_at)");
    }

    private void ensureColumn(String table, String column, String sql) {
        Integer existing =
                jdbc.queryForObject(
                        """
                SELECT COUNT(*)
                FROM information_schema.columns
                WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?
                """,
                        Integer.class,
                        table,
                        column);
        if (existing != null && existing == 0) {
            executeUpgrade(sql, 1060, table + "." + column);
        }
    }

    private void ensureIndex(String table, String index, String sql) {
        Integer existing =
                jdbc.queryForObject(
                        """
                SELECT COUNT(*)
                FROM information_schema.statistics
                WHERE table_schema = DATABASE() AND table_name = ? AND index_name = ?
                """,
                        Integer.class,
                        table,
                        index);
        if (existing != null && existing == 0) {
            executeUpgrade(sql, 1061, table + "." + index);
        }
    }

    private void executeUpgrade(String sql, int duplicateError, String label) {
        try {
            jdbc.execute(sql);
            log.info("Added database schema object {}", label);
        } catch (DataAccessException exception) {
            // Another instance may have completed the same upgrade between the check and DDL.
            for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
                if (cause instanceof SQLException sqlError
                        && sqlError.getErrorCode() == duplicateError) {
                    log.info(
                            "Database schema object {} already created by another instance", label);
                    return;
                }
            }
            throw exception;
        }
    }
}
