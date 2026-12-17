ALTER TABLE profile ADD COLUMN IF NOT EXISTS name_purified CHARACTER VARYING(30) GENERATED ALWAYS AS (purify(name)::text) STORED;
ALTER TABLE profile ADD COLUMN IF NOT EXISTS nick CHARACTER VARYING(30);
ALTER TABLE profile ALTER COLUMN nick TYPE CHARACTER VARYING(30);
UPDATE profile SET nick = split_part(email, '@', 1) WHERE nick IS NULL;
ALTER TABLE profile ALTER COLUMN nick SET NOT NULL;
ALTER TABLE profile DROP CONSTRAINT IF EXISTS profile_nick_format_check;
ALTER TABLE profile ADD CONSTRAINT profile_nick_format_check CHECK (nick::text ~ '^[a-z0-9._]+$'::text);
ALTER TABLE profile DROP CONSTRAINT IF EXISTS profile_email_format_check;
ALTER TABLE profile ADD CONSTRAINT profile_email_format_check CHECK (email::text ~ '^[a-z0-9._%+-]+@(?![.-])[a-z0-9.-]*[a-z0-9](?<!-)(?<!\.)[.][a-z]{2,}$'::text);
UPDATE profile SET type = 'READER' WHERE type IS NULL;
ALTER TABLE profile ALTER COLUMN type SET NOT NULL;
ALTER TABLE profile ADD COLUMN IF NOT EXISTS two_factor BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE profile ALTER COLUMN two_factor SET DEFAULT FALSE;
UPDATE profile SET two_factor = TRUE WHERE type = 'MASTER' AND NOT two_factor;
ALTER TABLE profile DROP CONSTRAINT IF EXISTS profile_master_requires_two_factor;
ALTER TABLE profile ADD CONSTRAINT profile_master_requires_two_factor CHECK (type <> 'MASTER' OR two_factor);

ALTER TABLE checker DROP CONSTRAINT IF EXISTS checker_code_format_check;
ALTER TABLE checker ADD CONSTRAINT checker_code_format_check CHECK (code::text ~ '^[0-9]{6}$'::text);
ALTER TABLE checker DROP CONSTRAINT IF EXISTS checker_attempts_range_check;
ALTER TABLE checker DROP CONSTRAINT IF EXISTS checker_replaces_range_check;
ALTER TABLE checker DROP COLUMN IF EXISTS attempts;
ALTER TABLE checker DROP COLUMN IF EXISTS replaces;
ALTER TABLE checker DROP COLUMN IF EXISTS updated_at;
ALTER TABLE checker DROP CONSTRAINT IF EXISTS checker_profile_id_fkey;
ALTER TABLE checker ADD CONSTRAINT checker_profile_id_fkey FOREIGN KEY (profile_id) REFERENCES profile (id) ON DELETE CASCADE;

ALTER TABLE note DROP CONSTRAINT IF EXISTS note_profile_id_fkey;
ALTER TABLE note ADD CONSTRAINT note_profile_id_fkey FOREIGN KEY (profile_id) REFERENCES profile (id) ON DELETE CASCADE;
ALTER TABLE note ALTER COLUMN content SET NOT NULL;
ALTER TABLE note DROP CONSTRAINT IF EXISTS note_content_length_check;
ALTER TABLE note ADD CONSTRAINT note_content_length_check CHECK (char_length(content) <= 1000);
ALTER TABLE note ADD COLUMN IF NOT EXISTS hide BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE note ALTER COLUMN hide SET DEFAULT FALSE;

DROP TRIGGER IF EXISTS term_draft_requires_all_types ON term;
DROP TRIGGER IF EXISTS term_draft_requires_all_types ON term_detail;
CREATE TRIGGER term_draft_requires_all_types BEFORE INSERT OR UPDATE ON term_detail FOR EACH ROW EXECUTE FUNCTION term_draft_requires_all_types();
ALTER TABLE term_detail DROP CONSTRAINT IF EXISTS term_detail_term_id_fkey;
ALTER TABLE term_detail ADD CONSTRAINT term_detail_term_id_fkey FOREIGN KEY (term_id) REFERENCES term (id) ON DELETE CASCADE;

ALTER TABLE profile DROP CONSTRAINT IF EXISTS profile_term_id_fkey;
ALTER TABLE profile ADD CONSTRAINT profile_term_id_fkey FOREIGN KEY (term_id) REFERENCES term (id) ON DELETE SET NULL;

ALTER TABLE relationship ALTER COLUMN hide SET DEFAULT FALSE;
ALTER TABLE relationship DROP CONSTRAINT IF EXISTS relationship_distinct_ends_check;
ALTER TABLE relationship ADD CONSTRAINT relationship_distinct_ends_check CHECK (origin_id <> target_id);
ALTER TABLE relationship DROP CONSTRAINT IF EXISTS relationship_origin_id_fkey;
ALTER TABLE relationship ADD CONSTRAINT relationship_origin_id_fkey FOREIGN KEY (origin_id) REFERENCES profile (id) ON DELETE CASCADE;
ALTER TABLE relationship DROP CONSTRAINT IF EXISTS relationship_target_id_fkey;
ALTER TABLE relationship ADD CONSTRAINT relationship_target_id_fkey FOREIGN KEY (target_id) REFERENCES profile (id) ON DELETE CASCADE;
DROP TRIGGER IF EXISTS relationship_hide_on_profile_type ON profile;
CREATE TRIGGER relationship_hide_on_profile_type AFTER UPDATE OF type ON profile FOR EACH ROW EXECUTE FUNCTION relationship_hide_on_profile_type();
DROP TRIGGER IF EXISTS note_hide_on_profile_type ON profile;
CREATE TRIGGER note_hide_on_profile_type AFTER UPDATE OF type ON profile FOR EACH ROW EXECUTE FUNCTION note_hide_on_profile_type();
