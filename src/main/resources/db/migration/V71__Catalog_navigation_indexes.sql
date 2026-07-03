-- Index pour la navigation catalogue (fn_entity_catalog_context, arbre, listes).
-- Complète la PK entity_relation (child_id, parent_id) qui ne couvre pas les lectures par parent_id.

-- Enfants directs (listes, arbre, fn_entity_children_for_catalog)
CREATE INDEX IF NOT EXISTS idx_entity_relation_parent_id
    ON entity_relation (parent_id);

CREATE INDEX IF NOT EXISTS idx_entity_relation_parent_order
    ON entity_relation (parent_id, display_order);

-- Cartes catalogue (fn_entity_card_json : labels + descriptions par entity_id)
CREATE INDEX IF NOT EXISTS idx_label_entity_id
    ON label (entity_id);

CREATE INDEX IF NOT EXISTS idx_description_entity_id
    ON description (entity_id);

-- Recherche / accès URL par code métier (findByCode)
CREATE INDEX IF NOT EXISTS idx_entity_metadata_code
    ON entity_metadata (code);

CREATE INDEX IF NOT EXISTS idx_entity_metadata_code_lower
    ON entity_metadata (LOWER(code));

ANALYZE entity_relation;
ANALYZE label;
ANALYZE description;
ANALYZE entity_metadata;
