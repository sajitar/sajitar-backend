-- PENDING: Natália (WRITER) → Otávio (WRITER)
INSERT INTO relationship (origin_id, target_id, type, hide) VALUES ('0198d979-b161-7000-58c8-f0adba7416cd', '0198dea0-0d61-7000-5742-4ff23951c1c6', 'PENDING', FALSE);
-- ACCEPTED: Otávio (WRITER) → Patrícia (WRITER)
INSERT INTO relationship (origin_id, target_id, type, hide) VALUES ('0198dea0-0d61-7000-5742-4ff23951c1c6', '0198e3c6-6961-7000-f53a-5da3fd3a105f', 'ACCEPTED', FALSE);
-- BLOCKED: Patrícia (WRITER) → Natália (WRITER). O alvo não é MASTER.
INSERT INTO relationship (origin_id, target_id, type, hide) VALUES ('0198e3c6-6961-7000-f53a-5da3fd3a105f', '0198d979-b161-7000-58c8-f0adba7416cd', 'BLOCKED', FALSE);
-- ACCEPTED com hide verdadeiro: Carla (READER) → Daniel (READER)
INSERT INTO relationship (origin_id, target_id, type, hide) VALUES ('0198a5fa-1961-7000-e2fd-40ab328bc644', '0198ab20-7561-7000-c24e-eb47d88c81a9', 'ACCEPTED', TRUE);
