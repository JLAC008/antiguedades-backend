CREATE TABLE catalog_types (
    type_key VARCHAR(40) PRIMARY KEY,
    label VARCHAR(200) NOT NULL
);

CREATE UNIQUE INDEX uk_catalog_type_label ON catalog_types (LOWER(label));

INSERT INTO catalog_types (type_key, label) VALUES
    ('antiguedad', 'Antigüedades'),
    ('papeleria', 'Papelería');

INSERT INTO catalog_types (type_key, label)
SELECT type_key, type_key
FROM (
    SELECT type AS type_key FROM antiques
    UNION
    SELECT antique_type FROM categories
) AS existing_types
WHERE type_key NOT IN ('antiguedad', 'papeleria')
ON CONFLICT (type_key) DO NOTHING;

CREATE TABLE catalog_subcategories (
    type_key VARCHAR(40) NOT NULL REFERENCES catalog_types(type_key),
    subcategory_key VARCHAR(255) NOT NULL,
    label VARCHAR(255) NOT NULL,
    PRIMARY KEY (type_key, subcategory_key)
);

INSERT INTO catalog_subcategories (type_key, subcategory_key, label)
SELECT DISTINCT ON (antique_type, subcategory_key)
       antique_type, subcategory_key, subcategory_label
FROM categories
ORDER BY antique_type, subcategory_key, id;

INSERT INTO catalog_subcategories (type_key, subcategory_key, label)
SELECT DISTINCT type, subcategory, subcategory FROM antiques
ON CONFLICT (type_key, subcategory_key) DO NOTHING;

ALTER TABLE antiques ALTER COLUMN type TYPE VARCHAR(40);
ALTER TABLE categories ALTER COLUMN antique_type TYPE VARCHAR(40);
ALTER TABLE categories ALTER COLUMN subcategory_key TYPE VARCHAR(255);

ALTER TABLE antiques ADD CONSTRAINT fk_antique_catalog_subcategory
    FOREIGN KEY (type, subcategory) REFERENCES catalog_subcategories(type_key, subcategory_key);

CREATE INDEX idx_antique_catalog_subcategory ON antiques (type, subcategory);

ALTER TABLE categories ADD CONSTRAINT fk_category_catalog_subcategory
    FOREIGN KEY (antique_type, subcategory_key)
    REFERENCES catalog_subcategories(type_key, subcategory_key) ON DELETE CASCADE;

ALTER TABLE categories DROP COLUMN subcategory_label;
