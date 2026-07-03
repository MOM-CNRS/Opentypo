-- Benchmark catalogue navigation (PostgreSQL).
-- Usage (psql, après migrations V70–V75) :
--   psql "$DATABASE_URL" -v entity_id=123 -f src/test/resources/sql/catalog_navigation_explain.sql
--
-- Remplace :entity_id par l'ID d'une entité existante (référentiel, groupe, etc.).

\set entity_id 1

\echo '=== fn_entity_catalog_shell (sans enfants) ==='
EXPLAIN (ANALYZE, BUFFERS, FORMAT TEXT)
SELECT fn_entity_catalog_shell(:entity_id, false, false);

\echo ''
\echo '=== fn_entity_catalog_shell (avec enfants — clic arbre catégorie/référentiel) ==='
EXPLAIN (ANALYZE, BUFFERS, FORMAT TEXT)
SELECT fn_entity_catalog_shell(:entity_id, true, false);

\echo ''
\echo '=== fn_entity_catalog_shell (full + enfants — clic arbre groupe/série/type) ==='
EXPLAIN (ANALYZE, BUFFERS, FORMAT TEXT)
SELECT fn_entity_catalog_shell(
    (SELECT e.id FROM entity e
     JOIN entity_type et ON et.id = e.entity_type_id
     WHERE et.code IN ('GROUPE', 'SERIE', 'TYPE')
     LIMIT 1),
    true,
    true
);

\echo ''
\echo '=== fn_entity_children_for_catalog (ancien 2e appel lazy) ==='
EXPLAIN (ANALYZE, BUFFERS, FORMAT TEXT)
SELECT fn_entity_children_for_catalog(:entity_id);

\echo ''
\echo '=== fn_entity_ancestors_for_catalog ==='
EXPLAIN (ANALYZE, BUFFERS, FORMAT TEXT)
SELECT fn_entity_ancestors_for_catalog(:entity_id);

\echo ''
\echo '=== fn_entity_cards_json (batch 5 ancêtres simulés) ==='
EXPLAIN (ANALYZE, BUFFERS, FORMAT TEXT)
SELECT fn_entity_cards_json(
    COALESCE(
        (SELECT jsonb_agg(jsonb_build_object('entityId', a.id, 'parentId', NULL, 'relationOrder', NULL))
         FROM (SELECT id FROM entity ORDER BY id LIMIT 5) a),
        '[]'::jsonb
    )
);

\echo ''
\echo '=== fn_entity_children_for_catalog_batch (3 parents) ==='
EXPLAIN (ANALYZE, BUFFERS, FORMAT TEXT)
SELECT fn_entity_children_for_catalog_batch(
    ARRAY(SELECT id FROM entity WHERE entity_type_id IN (SELECT id FROM entity_type WHERE code = 'COLLECTION') LIMIT 3)
);

\echo ''
\echo '=== fn_entity_full_detail (FULL — groupe/série/type) ==='
EXPLAIN (ANALYZE, BUFFERS, FORMAT TEXT)
SELECT fn_entity_full_detail(
    (SELECT e.id FROM entity e
     JOIN entity_type et ON et.id = e.entity_type_id
     WHERE et.code IN ('GROUPE', 'SERIE', 'TYPE')
     LIMIT 1)
);

\echo ''
\echo '=== fn_entity_catalog_context (legacy fallback) ==='
EXPLAIN (ANALYZE, BUFFERS, FORMAT TEXT)
SELECT fn_entity_catalog_context(:entity_id, false);
