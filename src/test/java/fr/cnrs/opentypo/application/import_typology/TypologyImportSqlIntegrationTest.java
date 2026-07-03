package fr.cnrs.opentypo.application.import_typology;

import fr.cnrs.opentypo.infrastructure.persistence.EntityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Vérifie les fonctions SQL d'import typologique sur PostgreSQL réel (Testcontainers).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Testcontainers(disabledWithoutDocker = true)
class TypologyImportSqlIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine")
            .withDatabaseName("opentypo")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void registerDataSource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("opentypo.typology-import.sql-lookup-enabled", () -> "true");
        registry.add("opentypo.typology-import.sql-batch-enabled", () -> "true");
    }

    @Autowired
    private EntityRepository entityRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TypologyImportRowPersistence typologyImportRowPersistence;

    private long referenceId;
    private long categoryId;
    private long groupId;

    @BeforeEach
    void seedHierarchy() {
        referenceId = insertEntity("REFERENTIEL", "REF_IT", null);
        categoryId = insertEntity("CATEGORIE", "CAT_IT", referenceId);
        groupId = insertEntity("GROUPE", "GRP_IT", categoryId);
        insertEntity("SERIE", "SER_IT", groupId);
        insertEntity("TYPE", "TYP_IT", groupId);
    }

    @Test
    void fn_typology_import_lookup_returnsFullHierarchy() {
        String json = entityRepository.loadTypologyImportLookupJsonByReferenceId(referenceId).orElse("[]");
        TypologyImportLookupCache cache = new TypologyImportLookupCache(entityRepository);
        TypologyImportLookupHydrator.hydrate(cache, json);

        assertEquals(categoryId, cache.findEntityIdByCategoryCode("CAT_IT").orElseThrow());
        assertEquals(groupId, cache.findEntityIdByGroupKey("CAT_IT", "GRP_IT").orElseThrow());
        assertEquals(groupId, cache.findEntityIdByGroupInReference("GRP_IT").orElseThrow());
        assertTrue(cache.findEntityIdBySerieKey("CAT_IT", "GRP_IT", "SER_IT").isPresent());
        assertTrue(cache.findEntityIdByTypeInGroup("CAT_IT", "GRP_IT", "TYP_IT").isPresent());
        assertEquals(referenceId, cache.getKnownParentId(categoryId).orElseThrow());
    }

    @Test
    void fn_typology_import_rows_createsCategory() {
        long catTypeId = jdbcTemplate.queryForObject(
                "SELECT id FROM entity_type WHERE code = 'CATEGORIE'", Long.class);
        TypologyImportRowPayload payload = new TypologyImportRowPayload();
        payload.setParentId(referenceId);
        payload.setEntityTypeId(catTypeId);
        payload.setTargetCode("CAT_NEW");
        payload.setCreate(true);
        payload.setStatut("PROPOSITION");

        var ids = typologyImportRowPersistence.importRows(java.util.List.of(payload));

        assertEquals(1, ids.size());
        assertNotNull(ids.getFirst());
        String json = entityRepository.loadTypologyImportLookupJsonByReferenceId(referenceId).orElse("[]");
        assertTrue(json.contains("CAT_NEW"));
    }

    private long insertEntity(String typeCode, String code, Long parentId) {
        Long entityId = jdbcTemplate.queryForObject("""
                WITH ins AS (
                    INSERT INTO entity (entity_type_id, statut, create_date)
                    VALUES ((SELECT id FROM entity_type WHERE code = ?), 'PROPOSITION', NOW())
                    RETURNING id
                )
                INSERT INTO entity_metadata (entity_id, code)
                SELECT id, ? FROM ins
                RETURNING entity_id
                """, Long.class, typeCode, code);
        if (parentId != null) {
            jdbcTemplate.update(
                    "INSERT INTO entity_relation (parent_id, child_id) VALUES (?, ?) ON CONFLICT DO NOTHING",
                    parentId, entityId);
        }
        return entityId;
    }
}
