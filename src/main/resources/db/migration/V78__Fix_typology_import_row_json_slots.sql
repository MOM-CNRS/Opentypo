-- Corrige fn_typology_import_row déjà déployée : les valeurs issues de jsonb_each
-- doivent rester en JSONB pour permettre l'opérateur ->>.

DO $$
DECLARE
    v_sql TEXT;
BEGIN
    SELECT pg_get_functiondef('fn_typology_import_row(jsonb)'::regprocedure)
    INTO v_sql;

    v_sql := REPLACE(v_sql, 'v_val TEXT;', 'v_val JSONB;');
    v_sql := REPLACE(v_sql, 'v_val text;', 'v_val JSONB;');

    IF UPPER(v_sql) NOT LIKE '%V_VAL JSONB;%' THEN
        RAISE EXCEPTION 'Correction fn_typology_import_row impossible : déclaration v_val introuvable';
    END IF;

    EXECUTE v_sql;
END;
$$;
