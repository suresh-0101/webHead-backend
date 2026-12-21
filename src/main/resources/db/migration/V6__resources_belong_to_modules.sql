ALTER TABLE resources ADD COLUMN module_id UUID;

UPDATE resources
SET module_id = (
    SELECT submodules.module_id
    FROM submodules
    WHERE submodules.id = resources.submodule_id
);

ALTER TABLE resources ALTER COLUMN module_id SET NOT NULL;

ALTER TABLE resources
    ADD CONSTRAINT fk_resource_module FOREIGN KEY (module_id)
        REFERENCES modules(id) ON DELETE CASCADE;

DROP INDEX idx_resource_submodule_created;
ALTER TABLE resources DROP CONSTRAINT fk_resource_submodule;
ALTER TABLE resources DROP COLUMN submodule_id;
DROP TABLE submodules;

CREATE INDEX idx_resource_module_created ON resources(module_id, created_at DESC);
