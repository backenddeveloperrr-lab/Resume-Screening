-- Run once against existing MySQL databases before deploying the three-state enums.
-- Widen enum columns first so legacy values can be normalized safely.
ALTER TABLE resume
    MODIFY COLUMN processing_status VARCHAR(32) NULL;

ALTER TABLE resume_batch
    MODIFY COLUMN status VARCHAR(32) NULL;

ALTER TABLE screening_result
    MODIFY COLUMN classification_status VARCHAR(32) NULL;

-- Legacy upload and review labels are lifecycle outcomes, not separate states.
UPDATE resume
SET processing_status = CASE
    WHEN processing_status IS NULL OR processing_status = 'UPLOADED' THEN 'PROCESSING'
    WHEN processing_status = 'NEEDS_REVIEW' THEN 'COMPLETED'
    ELSE processing_status
END
WHERE processing_status IS NULL
   OR processing_status IN ('UPLOADED', 'NEEDS_REVIEW');

UPDATE screening_result
SET classification_status = 'COMPLETED'
WHERE classification_status = 'NEEDS_REVIEW';

-- Recompute persisted summaries from each resume's final status.
UPDATE resume_batch b
LEFT JOIN (
    SELECT
        batch_id,
        COUNT(*) AS total_resumes,
        SUM(processing_status = 'COMPLETED') AS successful_count,
        SUM(processing_status = 'FAILED') AS failed_count,
        SUM(processing_status = 'PROCESSING') AS processing_count
    FROM resume
    WHERE batch_id IS NOT NULL
    GROUP BY batch_id
) counts ON counts.batch_id = b.id
SET b.total_resumes = COALESCE(counts.total_resumes, 0),
    b.successful = COALESCE(counts.successful_count, 0),
    b.failed = COALESCE(counts.failed_count, 0),
    b.status = CASE
        WHEN COALESCE(counts.total_resumes, 0) = 0 THEN 'FAILED'
        WHEN COALESCE(counts.processing_count, 0) > 0 THEN 'PROCESSING'
        WHEN COALESCE(counts.failed_count, 0) > 0 THEN 'FAILED'
        ELSE 'COMPLETED'
    END;

ALTER TABLE resume_batch
    DROP COLUMN needs_review;

