ALTER TABLE invitation_links ADD COLUMN invited_user_id UUID;

ALTER TABLE invitation_links
    ADD CONSTRAINT fk_invitation_invited_user FOREIGN KEY (invited_user_id)
        REFERENCES users(id) ON DELETE SET NULL;
