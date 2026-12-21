CREATE TABLE category (
    id         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    sort_order INT          NOT NULL DEFAULT 0,
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_category_name UNIQUE (name)
);

-- quantity, reorder_level and average_cost are per base unit: 1 g, 1 ml or 1 piece.
CREATE TABLE ingredient (
    id            BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(100)   NOT NULL,
    unit          VARCHAR(10)    NOT NULL,
    quantity      DECIMAL(12, 3) NOT NULL DEFAULT 0,
    reorder_level DECIMAL(12, 3) NOT NULL DEFAULT 0,
    average_cost  DECIMAL(14, 6) NOT NULL DEFAULT 0,
    active        BOOLEAN        NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_ingredient_name UNIQUE (name)
);

CREATE TABLE menu_item (
    id          BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    category_id BIGINT         NOT NULL,
    name        VARCHAR(100)   NOT NULL,
    price       DECIMAL(12, 2) NOT NULL,
    image_path  VARCHAR(100)   NULL,
    active      BOOLEAN        NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_menu_item_category FOREIGN KEY (category_id) REFERENCES category (id)
);

-- quantity is for one portion, in the ingredient's base unit.
CREATE TABLE recipe_line (
    id            BIGINT         NOT NULL AUTO_INCREMENT PRIMARY KEY,
    menu_item_id  BIGINT         NOT NULL,
    ingredient_id BIGINT         NOT NULL,
    quantity      DECIMAL(12, 3) NOT NULL,
    CONSTRAINT uk_recipe_line UNIQUE (menu_item_id, ingredient_id),
    CONSTRAINT fk_recipe_line_item FOREIGN KEY (menu_item_id) REFERENCES menu_item (id),
    CONSTRAINT fk_recipe_line_ingredient FOREIGN KEY (ingredient_id) REFERENCES ingredient (id)
);
