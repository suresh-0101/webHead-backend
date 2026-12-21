ALTER TABLE community_members DROP CONSTRAINT fk_member_community;
ALTER TABLE community_members
    ADD CONSTRAINT fk_member_community FOREIGN KEY (community_id)
        REFERENCES communities(id) ON DELETE CASCADE;

CREATE TABLE modules (
    id UUID PRIMARY KEY,
    community_id UUID NOT NULL,
    title VARCHAR(150) NOT NULL,
    description TEXT,
    created_by UUID NOT NULL,
    position INTEGER NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_module_community FOREIGN KEY (community_id)
        REFERENCES communities(id) ON DELETE CASCADE,
    CONSTRAINT fk_module_creator FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT uq_module_position UNIQUE (community_id, position)
);

CREATE TABLE submodules (
    id UUID PRIMARY KEY,
    module_id UUID NOT NULL,
    title VARCHAR(150) NOT NULL,
    description TEXT,
    created_by UUID NOT NULL,
    position INTEGER NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_submodule_module FOREIGN KEY (module_id)
        REFERENCES modules(id) ON DELETE CASCADE,
    CONSTRAINT fk_submodule_creator FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT uq_submodule_position UNIQUE (module_id, position)
);

CREATE INDEX idx_module_community_position ON modules(community_id, position);
CREATE INDEX idx_submodule_module_position ON submodules(module_id, position);

CREATE TABLE resources (
    id UUID PRIMARY KEY,
    submodule_id UUID NOT NULL,
    created_by UUID NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    resource_type VARCHAR(30) NOT NULL,
    resource_url TEXT,
    file_key VARCHAR(255),
    status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_resource_submodule FOREIGN KEY (submodule_id)
        REFERENCES submodules(id) ON DELETE CASCADE,
    CONSTRAINT fk_resource_creator FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT ck_resource_type CHECK (resource_type IN ('YOUTUBE', 'ARTICLE', 'PDF', 'DOCUMENTATION')),
    CONSTRAINT ck_resource_status CHECK (status IN ('PUBLISHED', 'HIDDEN', 'REMOVED')),
    CONSTRAINT ck_resource_location CHECK (
        (resource_type = 'PDF' AND file_key IS NOT NULL AND resource_url IS NULL)
        OR (resource_type <> 'PDF' AND resource_url IS NOT NULL AND file_key IS NULL)
    )
);

CREATE INDEX idx_resource_submodule_created ON resources(submodule_id, created_at DESC);
CREATE INDEX idx_resource_status ON resources(status);

CREATE TABLE resource_votes (
    id UUID PRIMARY KEY,
    resource_id UUID NOT NULL,
    user_id UUID NOT NULL,
    vote_type SMALLINT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_vote_resource FOREIGN KEY (resource_id)
        REFERENCES resources(id) ON DELETE CASCADE,
    CONSTRAINT fk_vote_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT uq_resource_vote UNIQUE (resource_id, user_id),
    CONSTRAINT ck_vote_type CHECK (vote_type IN (-1, 1))
);

CREATE INDEX idx_vote_resource ON resource_votes(resource_id);

CREATE TABLE comments (
    id UUID PRIMARY KEY,
    resource_id UUID NOT NULL,
    user_id UUID NOT NULL,
    parent_comment_id UUID,
    content TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_comment_resource FOREIGN KEY (resource_id)
        REFERENCES resources(id) ON DELETE CASCADE,
    CONSTRAINT fk_comment_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_comment_parent FOREIGN KEY (parent_comment_id)
        REFERENCES comments(id) ON DELETE CASCADE
);

CREATE INDEX idx_comment_resource_created ON comments(resource_id, created_at);
CREATE INDEX idx_comment_parent ON comments(parent_comment_id);
