-- Existing camps retain unknown capacity until an official records a headcount.
ALTER TABLE camps ADD COLUMN maximum_capacity INT NULL;
ALTER TABLE camps ADD COLUMN current_occupancy INT NULL;
