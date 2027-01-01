ALTER TABLE stores
    ADD COLUMN slug varchar(100),
    ADD COLUMN cover_url varchar(500),
    ADD COLUMN seo_title varchar(80),
    ADD COLUMN seo_description varchar(180);

CREATE UNIQUE INDEX stores_slug_unique ON stores(slug);

-- Keep published URLs stable. Serialize only name allocation, not regular edits.
CREATE FUNCTION assign_store_slug() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE
    base_name text;
    candidate text;
    suffix integer := 1;
BEGIN
    IF NEW.slug IS NOT NULL THEN RETURN NEW; END IF;
    base_name := trim(both '-' from left(regexp_replace(
        translate(lower(NEW.name), 'áàäâãéèëêíìïîóòöôõúùüûñç', 'aaaaaeeeeiiiiooooouuuunc'),
        '[^a-z0-9]+', '-', 'g'), 80));
    IF base_name = '' THEN base_name := 'tienda'; END IF;
    -- A shared key also protects overlapping names like lizzy and lizzy-2.
    PERFORM pg_advisory_xact_lock(1748901, 7731);
    candidate := base_name;
    WHILE EXISTS (SELECT 1 FROM stores WHERE slug = candidate) LOOP
        suffix := suffix + 1;
        candidate := base_name || '-' || suffix;
    END LOOP;
    NEW.slug := candidate;
    RETURN NEW;
END;
$$;

CREATE TRIGGER store_public_address BEFORE INSERT OR UPDATE OF slug ON stores
    FOR EACH ROW EXECUTE FUNCTION assign_store_slug();

DO $$
DECLARE store_id bigint;
BEGIN
    FOR store_id IN SELECT id FROM stores ORDER BY id LOOP
        UPDATE stores SET slug = NULL WHERE id = store_id;
    END LOOP;
END;
$$;

ALTER TABLE stores ALTER COLUMN slug SET NOT NULL;
