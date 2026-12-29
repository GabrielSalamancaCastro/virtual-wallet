--User Table Already Exists, We want to add this one
ALTER TABLE users
    ADD COLUMN password_hash VARCHAR(100) NOT NULL;