-- Add 'Rejected' to valid status values
ALTER TABLE purchase_request 
DROP CONSTRAINT valid_status;

ALTER TABLE purchase_request
ADD CONSTRAINT valid_status CHECK (status IN ('Pending Approval', 'Approved', 'Completed', 'Rejected'));
