-- imports
-- Separador de statement: ;; (schemaBefore). Um ; interno não parte o script.
CREATE EXTENSION IF NOT EXISTS pg_trgm;;
CREATE EXTENSION IF NOT EXISTS unaccent;;
CREATE EXTENSION IF NOT EXISTS btree_gin;;

-- functions

-- normalização textual
CREATE OR REPLACE FUNCTION purify(target text)
RETURNS text
LANGUAGE sql
IMMUTABLE
AS $$
  SELECT unaccent(lower(normalize(trim(target))))
$$;;

-- publicação de term_detail: uma linha com draft false exige EN, PT e ES no mesmo term_id
CREATE OR REPLACE FUNCTION term_draft_requires_all_types()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
  IF NOT NEW.draft THEN
    IF (
      SELECT count(DISTINCT type)
      FROM (
        SELECT type FROM term_detail WHERE term_id = NEW.term_id
        UNION
        SELECT NEW.type
      ) AS term_types
    ) < 3 THEN
      RAISE EXCEPTION 'term % requires EN, PT and ES before publishing', NEW.term_id
        USING ERRCODE = 'check_violation';
    END IF;
  END IF;
  RETURN NEW;
END;
$$;;

-- hide do vínculo quando profile.type entra ou sai de READER
CREATE OR REPLACE FUNCTION relationship_hide_on_profile_type()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
  IF NEW.type = 'READER'::profile_type THEN
    UPDATE relationship
       SET hide = TRUE
     WHERE origin_id = NEW.id OR target_id = NEW.id;
  ELSIF OLD.type = 'READER'::profile_type THEN
    UPDATE relationship
       SET hide = FALSE
     WHERE hide
       AND (origin_id = NEW.id OR target_id = NEW.id);
  END IF;
  RETURN NEW;
END;
$$;;

-- hide da nota quando profile.type entra ou sai de READER
CREATE OR REPLACE FUNCTION note_hide_on_profile_type()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
  IF NEW.type = 'READER'::profile_type THEN
    UPDATE note
       SET hide = TRUE
     WHERE profile_id = NEW.id;
  ELSIF OLD.type = 'READER'::profile_type THEN
    UPDATE note
       SET hide = FALSE
     WHERE hide
       AND profile_id = NEW.id;
  END IF;
  RETURN NEW;
END;
$$;;
