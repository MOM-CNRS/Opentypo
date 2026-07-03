# Validation catalogue navigation (P5)

Checklist manuelle après déploiement des migrations **V71–V75**.

## Parcours clic (shell → lazy)

| Niveau | 1er affichage (shell) | AJAX enfants | AJAX FULL | Zotero |
|--------|-------------------------|--------------|-----------|--------|
| Collection | identité + présentation | liste référentiels | — | — |
| Référentiel | identité + image | liste catégories | — | lazy |
| Catégorie | identité | liste groupes | — | lazy |
| Groupe | identité + présentation | séries/types | rubriques typologiques | lazy |
| Série | identité + présentation | liste types | rubriques typologiques | lazy |
| Type | identité | — | rubriques typologiques | lazy |

## URL directe / F5

- [ ] Ouvrir `/{codeEntité}` → fiche + arbre expandu + breadcrumb
- [ ] F5 sur une fiche → pas d'erreur ; listes lazy se rechargent (spinner puis contenu)
- [ ] F5 sur un type → pas d'erreur Facelets (`type-detail-heavy-body.xhtml`)

## Tri manuel des listes

- [ ] Collection avec `display_order` sur relations → mode MANUAL sans requête extra visible (Network : pas de `hasCustomOrderForChildren` après lazy enfants)

## SQL EXPLAIN

```bash
psql "$DATABASE_URL" -v entity_id=<ID_REF_OU_GROUPE> \
  -f src/test/resources/sql/catalog_navigation_explain.sql
```

Vérifier : pas de Seq Scan massif sur `entity` / `label` / `description` ; usage des index V71 (`entity_relation.parent_id`, etc.).

## Tests unitaires

```bash
mvn test -Dtest=EntityFullDetailHydratorTest,EntityCatalogContextHydratorTest,EntityCatalogContextServiceTest
```
