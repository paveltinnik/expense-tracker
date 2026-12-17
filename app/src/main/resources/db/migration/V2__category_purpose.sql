-- V2__category_purpose.sql

ALTER TABLE categories
    ADD COLUMN purpose VARCHAR(30) NOT NULL DEFAULT 'REGULAR'
        CHECK (purpose IN ('REGULAR', 'OPENING_BALANCE'));

-- Mark whichever opening categories V1 actually inserted.
-- The V1 multi-row INSERT had two 'Opening Balance' rows — the unique index
-- (user_id, LOWER(name)) NULLS NOT DISTINCT kept only the first (INCOME);
-- the EXPENSE row was silently dropped by ON CONFLICT DO NOTHING.
UPDATE categories
SET purpose = 'OPENING_BALANCE'
WHERE user_id IS NULL
  AND name IN ('Opening Balance', 'Opening Debt');

-- Insert the missing EXPENSE one (and the INCOME one if V1 never ran).
INSERT INTO categories (id, user_id, name, type, purpose)
VALUES (gen_random_uuid(), NULL, 'Opening Balance', 'INCOME',  'OPENING_BALANCE'),
       (gen_random_uuid(), NULL, 'Opening Debt',    'EXPENSE', 'OPENING_BALANCE')
    ON CONFLICT DO NOTHING;