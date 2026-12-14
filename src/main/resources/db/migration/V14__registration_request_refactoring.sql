-- Rename amount -> paid_amount

ALTER TABLE registration_requests
RENAME COLUMN amount TO paid_amount;


-- Add transaction reference

ALTER TABLE registration_requests
ADD COLUMN transaction_reference VARCHAR(255);


-- Add rejected timestamp

ALTER TABLE registration_requests
ADD COLUMN rejected_at TIMESTAMP NULL;


-- Rename remarks -> notes

ALTER TABLE registration_requests
RENAME COLUMN remarks TO notes;