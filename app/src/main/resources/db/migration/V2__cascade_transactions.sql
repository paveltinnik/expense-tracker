ALTER TABLE transactions
DROP CONSTRAINT transactions_category_id_fkey,
    ADD CONSTRAINT transactions_category_id_fkey
        FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE CASCADE;