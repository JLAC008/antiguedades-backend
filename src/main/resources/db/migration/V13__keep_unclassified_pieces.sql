ALTER TABLE antiques
    DROP CONSTRAINT fk_antique_catalog_subcategory,
    ALTER COLUMN type DROP NOT NULL,
    ALTER COLUMN subcategory DROP NOT NULL;

ALTER TABLE antiques
    ADD CONSTRAINT fk_antique_catalog_type
        FOREIGN KEY (type) REFERENCES catalog_types(type_key) ON DELETE SET NULL,
    ADD CONSTRAINT fk_antique_catalog_subcategory
        FOREIGN KEY (type, subcategory)
        REFERENCES catalog_subcategories(type_key, subcategory_key)
        ON DELETE SET NULL (subcategory),
    ADD CONSTRAINT ck_antique_subcategory_requires_type
        CHECK (subcategory IS NULL OR type IS NOT NULL);
