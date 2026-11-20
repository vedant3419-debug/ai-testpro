-- Allow long HTTPS URLs with tracking/query parameters (ads, campaigns, etc.)
ALTER TABLE projects
    MODIFY COLUMN website_url VARCHAR(2048) NULL;
