ALTER TABLE policies
    ADD COLUMN pending_policy_type VARCHAR(100),
    ADD COLUMN pending_premium_amount NUMERIC(15,2),
    ADD COLUMN pending_coverage_amount NUMERIC(15,2),
    ADD COLUMN pending_start_date DATE,
    ADD COLUMN pending_end_date DATE;