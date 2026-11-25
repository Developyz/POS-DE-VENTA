ALTER TABLE category
    ADD COLUMN icon_key TEXT NOT NULL DEFAULT 'fas-tag';

ALTER TABLE category
    ADD COLUMN color_hex TEXT NOT NULL DEFAULT '#32A9D2'
        CHECK (
            length(color_hex) = 7
            AND substr(color_hex, 1, 1) = '#'
        );

CREATE UNIQUE INDEX idx_category_name_case_insensitive
    ON category(name COLLATE NOCASE);
