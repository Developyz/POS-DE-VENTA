CREATE TABLE category (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL UNIQUE,
    active INTEGER NOT NULL DEFAULT 1 CHECK (active IN (0, 1))
);

CREATE TABLE product (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    category_id INTEGER NOT NULL,
    name TEXT NOT NULL,
    sale_unit TEXT NOT NULL CHECK (sale_unit IN ('UNIT', 'WEIGHT')),
    unit_price INTEGER,
    price_per_kg INTEGER,
    active INTEGER NOT NULL DEFAULT 1 CHECK (active IN (0, 1)),
    FOREIGN KEY (category_id) REFERENCES category(id),
    CHECK (
        (sale_unit = 'UNIT' AND unit_price IS NOT NULL AND price_per_kg IS NULL)
        OR
        (sale_unit = 'WEIGHT' AND price_per_kg IS NOT NULL AND unit_price IS NULL)
    )
);

CREATE INDEX idx_product_category ON product(category_id);
CREATE INDEX idx_product_name ON product(name);

INSERT INTO category (name) VALUES ('Postres'), ('Salados'), ('Juguetes');
