CREATE INDEX idx_meal_orders_centre_date_status_created
    ON meal_orders (centre_id, service_date, status, created_at DESC, id DESC);

CREATE INDEX idx_meal_orders_centre_phone_date_created
    ON meal_orders (centre_id, phone, service_date, created_at DESC, id DESC);