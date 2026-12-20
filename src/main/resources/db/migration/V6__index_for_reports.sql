-- Reports read wastage and movements by date across all ingredients.
ALTER TABLE stock_movement ADD INDEX ix_stock_movement_created_at (created_at);
