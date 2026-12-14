ALTER TABLE members
DROP COLUMN initial_payment;

ALTER TABLE payments
CHANGE transaction_ref transaction_reference VARCHAR(255);

ALTER TABLE payments
CHANGE created_at payment_time DATETIME;

ALTER TABLE payments
ADD COLUMN payment_type VARCHAR(30) NOT NULL DEFAULT 'REGISTRATION';