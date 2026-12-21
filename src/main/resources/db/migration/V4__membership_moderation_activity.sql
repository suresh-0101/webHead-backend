CREATE TABLE join_requests (
    id UUID PRIMARY KEY,
    community_id UUID NOT NULL,
    user_id UUID NOT NULL,
    status VARCHAR(20) NOT NULL,
    reviewed_by UUID,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    reviewed_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT fk_join_request_community FOREIGN KEY (community_id)
        REFERENCES communities(id) ON DELETE CASCADE,
    CONSTRAINT fk_join_request_user FOREIGN KEY (user_id)
        REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_join_request_reviewer FOREIGN KEY (reviewed_by) REFERENCES users(id),
    CONSTRAINT uq_join_request UNIQUE (community_id, user_id),
    CONSTRAINT ck_join_request_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED'))
);

CREATE INDEX idx_join_request_community_status ON join_requests(community_id, status);
CREATE INDEX idx_join_request_user ON join_requests(user_id);

CREATE TABLE invitation_links (
    id UUID PRIMARY KEY,
    community_id UUID NOT NULL,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    created_by UUID NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE,
    max_uses INTEGER,
    usage_count INTEGER NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_invitation_community FOREIGN KEY (community_id)
        REFERENCES communities(id) ON DELETE CASCADE,
    CONSTRAINT fk_invitation_creator FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT ck_invitation_max_uses CHECK (max_uses IS NULL OR max_uses > 0),
    CONSTRAINT ck_invitation_usage_count CHECK (usage_count >= 0)
);

CREATE INDEX idx_invitation_community ON invitation_links(community_id);

CREATE TABLE content_reports (
    id UUID PRIMARY KEY,
    reporter_id UUID NOT NULL,
    resource_id UUID NOT NULL,
    reason VARCHAR(100) NOT NULL,
    description TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    reviewed_by UUID,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    reviewed_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT fk_report_reporter FOREIGN KEY (reporter_id) REFERENCES users(id),
    CONSTRAINT fk_report_resource FOREIGN KEY (resource_id)
        REFERENCES resources(id) ON DELETE CASCADE,
    CONSTRAINT fk_report_reviewer FOREIGN KEY (reviewed_by) REFERENCES users(id),
    CONSTRAINT ck_report_status CHECK (status IN ('PENDING', 'HIDDEN', 'REMOVED', 'DISMISSED'))
);

CREATE INDEX idx_report_resource_status ON content_reports(resource_id, status);

CREATE TABLE activity_events (
    id UUID PRIMARY KEY,
    community_id UUID NOT NULL,
    actor_id UUID NOT NULL,
    event_type VARCHAR(60) NOT NULL,
    entity_type VARCHAR(40) NOT NULL,
    entity_id UUID NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_activity_community FOREIGN KEY (community_id)
        REFERENCES communities(id) ON DELETE CASCADE,
    CONSTRAINT fk_activity_actor FOREIGN KEY (actor_id) REFERENCES users(id)
);

CREATE INDEX idx_activity_community_created ON activity_events(community_id, created_at DESC);

CREATE TABLE notifications (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    actor_id UUID,
    type VARCHAR(60) NOT NULL,
    reference_id UUID,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_notification_actor FOREIGN KEY (actor_id) REFERENCES users(id) ON DELETE SET NULL
);

CREATE INDEX idx_notification_user_created ON notifications(user_id, created_at DESC);
CREATE INDEX idx_notification_user_unread ON notifications(user_id, is_read);
