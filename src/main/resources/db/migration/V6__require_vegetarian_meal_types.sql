ALTER TABLE meal_types
    ADD COLUMN vegetarian BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE meal_types
    ADD CONSTRAINT ck_meal_types_vegetarian CHECK (vegetarian = TRUE);