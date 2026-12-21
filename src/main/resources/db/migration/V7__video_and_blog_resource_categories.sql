ALTER TABLE resources DROP CONSTRAINT ck_resource_type;

UPDATE resources SET resource_type = 'VIDEO' WHERE resource_type = 'YOUTUBE';
UPDATE resources SET resource_type = 'BLOG' WHERE resource_type = 'ARTICLE';

ALTER TABLE resources
    ADD CONSTRAINT ck_resource_type
        CHECK (resource_type IN ('VIDEO', 'BLOG', 'PDF', 'DOCUMENTATION'));
