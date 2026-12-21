package com.dev.webhead.learning;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FlatResourceMigrationTests {
    @Test
    void movesExistingResourcesToTheirParentModuleBeforeDroppingOldHierarchy() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:flat-" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        dataSource.setUser("sa");
        dataSource.setPassword("");

        Flyway flyway = Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .target(MigrationVersion.fromVersion("5"))
                .load();
        flyway.migrate();

        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        UUID userId = UUID.randomUUID();
        UUID communityId = UUID.randomUUID();
        UUID moduleId = UUID.randomUUID();
        UUID submoduleId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        UUID videoId = UUID.randomUUID();
        UUID documentationId = UUID.randomUUID();

        jdbc.update("""
                INSERT INTO users (id, username, email, is_active, created_at, updated_at)
                VALUES (?, 'migration-user', 'migration@example.test', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """, userId);
        jdbc.update("""
                INSERT INTO communities (id, name, slug, description, visibility, owner_id, created_at, updated_at)
                VALUES (?, 'Migration community', 'migration-community', '', 'PUBLIC', ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """, communityId, userId);
        jdbc.update("""
                INSERT INTO modules (id, community_id, title, description, created_by, position, created_at)
                VALUES (?, ?, 'Parent module', '', ?, 0, CURRENT_TIMESTAMP)
                """, moduleId, communityId, userId);
        jdbc.update("""
                INSERT INTO submodules (id, module_id, title, description, created_by, position, created_at)
                VALUES (?, ?, 'Legacy submodule', '', ?, 0, CURRENT_TIMESTAMP)
                """, submoduleId, moduleId, userId);
        jdbc.update("""
                INSERT INTO resources
                    (id, submodule_id, created_by, title, description, resource_type, resource_url,
                     status, created_at, updated_at)
                VALUES (?, ?, ?, 'Existing guide', '', 'ARTICLE', 'https://example.test/guide',
                        'PUBLISHED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """, resourceId, submoduleId, userId);
        jdbc.update("""
                INSERT INTO resources
                    (id, submodule_id, created_by, title, description, resource_type, resource_url,
                     status, created_at, updated_at)
                VALUES (?, ?, ?, 'Existing video', '', 'YOUTUBE', 'https://youtu.be/example',
                        'PUBLISHED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """, videoId, submoduleId, userId);
        jdbc.update("""
                INSERT INTO resources
                    (id, submodule_id, created_by, title, description, resource_type, resource_url,
                     status, created_at, updated_at)
                VALUES (?, ?, ?, 'Existing docs', '', 'DOCUMENTATION', 'https://docs.example.test',
                        'PUBLISHED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """, documentationId, submoduleId, userId);

        Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .load()
                .migrate();

        UUID migratedModuleId = jdbc.queryForObject(
                "SELECT module_id FROM resources WHERE id = ?", UUID.class, resourceId);
        Integer legacyHierarchyTables = jdbc.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_name = 'SUBMODULES'",
                Integer.class);
        String migratedBlogType = jdbc.queryForObject(
                "SELECT resource_type FROM resources WHERE id = ?", String.class, resourceId);
        String migratedVideoType = jdbc.queryForObject(
                "SELECT resource_type FROM resources WHERE id = ?", String.class, videoId);
        String migratedDocumentationType = jdbc.queryForObject(
                "SELECT resource_type FROM resources WHERE id = ?", String.class, documentationId);
        assertEquals(moduleId, migratedModuleId);
        assertEquals(0, legacyHierarchyTables);
        assertEquals("BLOG", migratedBlogType);
        assertEquals("VIDEO", migratedVideoType);
        assertEquals("DOCUMENTATION", migratedDocumentationType);
    }
}
