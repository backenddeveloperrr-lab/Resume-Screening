-- Legacy widening migration. New installations should run
-- 20261224_three_processing_statuses.sql to normalize old data as well.
ALTER TABLE resume
    MODIFY COLUMN processing_status VARCHAR(32) NULL;

ALTER TABLE resume_batch
    MODIFY COLUMN status VARCHAR(32) NULL;

