CREATE TABLE sale (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    ticket_number TEXT NOT NULL UNIQUE,
    sold_at TEXT NOT NULL,
    total_amount INTEGER NOT NULL CHECK (total_amount >= 0),
    status TEXT NOT NULL DEFAULT 'COMPLETED'
        CHECK (status IN ('COMPLETED'))
);

CREATE TABLE sale_detail (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    sale_id INTEGER NOT NULL,
    product_id INTEGER NOT NULL,
    product_name TEXT NOT NULL,
    category_name TEXT NOT NULL,
    sale_unit TEXT NOT NULL CHECK (sale_unit IN ('UNIT', 'WEIGHT')),
    quantity INTEGER,
    grams INTEGER,
    applied_unit_price INTEGER,
    applied_price_per_kg INTEGER,
    line_total INTEGER NOT NULL CHECK (line_total >= 0),
    FOREIGN KEY (sale_id) REFERENCES sale(id) ON DELETE RESTRICT,
    FOREIGN KEY (product_id) REFERENCES product(id) ON DELETE RESTRICT,
    CHECK (
        (sale_unit = 'UNIT'
            AND quantity IS NOT NULL
            AND quantity > 0
            AND grams IS NULL
            AND applied_unit_price IS NOT NULL
            AND applied_unit_price >= 0
            AND applied_price_per_kg IS NULL)
        OR
        (sale_unit = 'WEIGHT'
            AND grams IS NOT NULL
            AND grams > 0
            AND quantity IS NULL
            AND applied_price_per_kg IS NOT NULL
            AND applied_price_per_kg >= 0
            AND applied_unit_price IS NULL)
    )
);

CREATE TABLE sale_payment (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    sale_id INTEGER NOT NULL,
    method TEXT NOT NULL CHECK (method IN ('CASH', 'CARD', 'TRANSFER')),
    applied_amount INTEGER NOT NULL CHECK (applied_amount >= 0),
    tendered_amount INTEGER,
    change_amount INTEGER,
    FOREIGN KEY (sale_id) REFERENCES sale(id) ON DELETE RESTRICT,
    CHECK (
        (method = 'CASH'
            AND tendered_amount IS NOT NULL
            AND tendered_amount >= applied_amount
            AND change_amount IS NOT NULL
            AND change_amount >= 0
            AND change_amount = tendered_amount - applied_amount)
        OR
        (method IN ('CARD', 'TRANSFER')
            AND tendered_amount IS NULL
            AND change_amount IS NULL)
    )
);

CREATE TABLE refund (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    sale_id INTEGER NOT NULL,
    refunded_at TEXT NOT NULL,
    reason TEXT NOT NULL,
    total_amount INTEGER NOT NULL CHECK (total_amount >= 0),
    FOREIGN KEY (sale_id) REFERENCES sale(id) ON DELETE RESTRICT
);

CREATE TABLE refund_detail (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    refund_id INTEGER NOT NULL,
    sale_detail_id INTEGER NOT NULL,
    quantity INTEGER,
    grams INTEGER,
    refund_amount INTEGER NOT NULL CHECK (refund_amount >= 0),
    FOREIGN KEY (refund_id) REFERENCES refund(id) ON DELETE RESTRICT,
    FOREIGN KEY (sale_detail_id) REFERENCES sale_detail(id) ON DELETE RESTRICT,
    CHECK (
        (quantity IS NOT NULL
            AND quantity > 0
            AND grams IS NULL)
        OR
        (grams IS NOT NULL
            AND grams > 0
            AND quantity IS NULL)
    )
);

CREATE TABLE refund_payment (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    refund_id INTEGER NOT NULL,
    method TEXT NOT NULL CHECK (method IN ('CASH', 'TRANSFER')),
    applied_amount INTEGER NOT NULL CHECK (applied_amount >= 0),
    transfer_reference TEXT,
    FOREIGN KEY (refund_id) REFERENCES refund(id) ON DELETE RESTRICT,
    CHECK (
        (method = 'CASH' AND transfer_reference IS NULL)
        OR
        (method = 'TRANSFER')
    )
);

CREATE TABLE app_config (
    id INTEGER PRIMARY KEY CHECK (id = 1),
    store_name TEXT NOT NULL DEFAULT 'demo',
    store_address TEXT,
    store_phone TEXT,
    ticket_footer TEXT,
    printer_name TEXT,
    paper_width_mm INTEGER NOT NULL DEFAULT 58 CHECK (paper_width_mm > 0),
    theme TEXT NOT NULL DEFAULT 'LIGHT' CHECK (theme IN ('LIGHT', 'DARK')),
    updated_at TEXT NOT NULL
);

CREATE TABLE print_attempt (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    sale_id INTEGER NOT NULL,
    attempted_at TEXT NOT NULL,
    printer_name TEXT,
    paper_width_mm INTEGER NOT NULL CHECK (paper_width_mm > 0),
    status TEXT NOT NULL CHECK (status IN ('SUCCESS', 'FAILED')),
    error_message TEXT,
    FOREIGN KEY (sale_id) REFERENCES sale(id) ON DELETE RESTRICT,
    CHECK (
        (status = 'SUCCESS' AND error_message IS NULL)
        OR
        (status = 'FAILED')
    )
);

INSERT INTO app_config (
    id,
    store_name,
    paper_width_mm,
    theme,
    updated_at
) VALUES (
    1,
    'demo',
    58,
    'LIGHT',
    strftime('%Y-%m-%dT%H:%M:%f', 'now')
);

CREATE INDEX idx_sale_sold_at ON sale(sold_at);
CREATE UNIQUE INDEX idx_sale_ticket_number ON sale(ticket_number);
CREATE INDEX idx_sale_detail_sale ON sale_detail(sale_id);
CREATE INDEX idx_sale_detail_product ON sale_detail(product_id);
CREATE INDEX idx_sale_payment_sale ON sale_payment(sale_id);
CREATE INDEX idx_sale_payment_method ON sale_payment(method);
CREATE INDEX idx_refund_sale ON refund(sale_id);
CREATE INDEX idx_refund_refunded_at ON refund(refunded_at);
CREATE INDEX idx_refund_detail_refund ON refund_detail(refund_id);
CREATE INDEX idx_refund_detail_sale_detail ON refund_detail(sale_detail_id);
CREATE INDEX idx_refund_payment_refund ON refund_payment(refund_id);
CREATE INDEX idx_print_attempt_sale ON print_attempt(sale_id);
CREATE INDEX idx_print_attempt_attempted_at ON print_attempt(attempted_at);
