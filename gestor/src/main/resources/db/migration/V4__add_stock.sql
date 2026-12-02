-- NULL means the physical opening count has not been registered.
-- UNIT quantities are pieces; WEIGHT quantities are whole grams.
ALTER TABLE product ADD COLUMN stock_amount INTEGER CHECK (stock_amount IS NULL OR typeof(stock_amount) = 'integer');
CREATE TABLE stock_movement (
 id INTEGER PRIMARY KEY AUTOINCREMENT,
 product_id INTEGER NOT NULL REFERENCES product(id),
 occurred_at TEXT NOT NULL,
 sale_unit TEXT NOT NULL CHECK (sale_unit IN ('UNIT','WEIGHT')),
 movement_type TEXT NOT NULL CHECK (movement_type IN ('INITIAL','ENTRY','COUNT','LOSS','RETURN','SALE','REFUND')),
 delta INTEGER NOT NULL CHECK (typeof(delta) = 'integer'),
 balance INTEGER NOT NULL CHECK (typeof(balance) = 'integer'),
 reason TEXT NOT NULL,
 sale_id INTEGER REFERENCES sale(id),
 refund_id INTEGER REFERENCES refund(id)
);
CREATE INDEX idx_stock_movement_product ON stock_movement(product_id, id);
ALTER TABLE refund_detail ADD COLUMN restock INTEGER NOT NULL DEFAULT 0 CHECK(restock IN (0,1));
