-- Add optional website/application-under-test URL to projects
ALTER TABLE projects
    ADD COLUMN website_url VARCHAR(500) NULL AFTER description;
