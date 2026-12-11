USE utix;

-- Optional workflow for legacy PENDING rows or manual corrections only.
-- New console proposals are approved and published automatically.
-- Only a designated reviewer with database access should run this file.
SELECT id, title, category, event_date, event_time, venue,
       contact_name, contact_email, description, submitted_at
FROM event_proposals
WHERE status = 'PENDING'
ORDER BY submitted_at;

-- Review one proposal. Set this value to the selected proposal id.
SET @proposal_id = 1;

-- APPROVE: status is changed by a reviewer; the approved proposal becomes
-- a published free event because the supplied Host form has no price field.
START TRANSACTION;
UPDATE event_proposals
SET status = 'APPROVED', reviewed_at = CURRENT_TIMESTAMP,
    reviewer_note = 'Reviewed and approved'
WHERE id = @proposal_id AND status = 'PENDING';

INSERT INTO events(event_code,title,category,description,event_date,event_time,
                   venue,price,capacity,proposal_code,is_published)
SELECT CONCAT('proposal-',id), title, category, description, event_date,
       event_time, venue, 0.00, NULL, CONCAT('proposal-',id), 1
FROM event_proposals
WHERE id = @proposal_id AND status = 'APPROVED'
ON DUPLICATE KEY UPDATE title=VALUES(title), category=VALUES(category),
    description=VALUES(description), event_date=VALUES(event_date),
    event_time=VALUES(event_time), venue=VALUES(venue),
    proposal_code=VALUES(proposal_code), is_published=1;
COMMIT;

-- REJECT (use instead of the approval transaction above):
-- START TRANSACTION;
-- UPDATE event_proposals SET status='REJECTED', reviewed_at=CURRENT_TIMESTAMP,
--   reviewer_note='Reason for decision' WHERE id=@proposal_id AND status='PENDING';
-- UPDATE events SET is_published=0 WHERE event_code=CONCAT('proposal-',@proposal_id);
-- COMMIT;
