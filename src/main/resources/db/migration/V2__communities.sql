CREATE TABLE communities (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    slug VARCHAR(120) NOT NULL UNIQUE,
    description TEXT,
    image_url VARCHAR(2048),
    visibility VARCHAR(20) NOT NULL,
    owner_id UUID NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_community_owner FOREIGN KEY (owner_id) REFERENCES users(id),
    CONSTRAINT ck_community_visibility CHECK (visibility IN ('PUBLIC', 'PRIVATE'))
);

CREATE TABLE community_members (
    id UUID PRIMARY KEY,
    community_id UUID NOT NULL,
    user_id UUID NOT NULL,
    role VARCHAR(20) NOT NULL,
    joined_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_member_community FOREIGN KEY (community_id) REFERENCES communities(id),
    CONSTRAINT fk_member_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT uq_community_member UNIQUE (community_id, user_id),
    CONSTRAINT ck_member_role CHECK (role IN ('OWNER', 'MODERATOR', 'MEMBER'))
);

CREATE INDEX idx_community_visibility ON communities(visibility);
CREATE INDEX idx_community_name ON communities(name);
CREATE INDEX idx_member_user ON community_members(user_id);
CREATE INDEX idx_member_community ON community_members(community_id);
