ALTER TABLE users
ADD COLUMN approval_status VARCHAR(20) DEFAULT 'pending' NOT NULL;
