-- 1. USERS

CREATE TABLE users (
    user_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,

    is_active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Emails are unique regardless of letter case.
CREATE UNIQUE INDEX uq_users_email_lower
ON users (LOWER(email));


-- 2. PROJECTS

CREATE TABLE projects (
    project_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    name VARCHAR(150) NOT NULL,
    description TEXT,

    owner_id UUID NOT NULL,

    archived_at TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_projects_owner
        FOREIGN KEY (owner_id)
        REFERENCES users(user_id)
        ON DELETE RESTRICT
);

CREATE INDEX idx_projects_owner
ON projects(owner_id);


-- 3. PROJECT MEMBERSHIPS

CREATE TABLE project_memberships (
    membership_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    user_id UUID NOT NULL,
    project_id UUID NOT NULL,

    role VARCHAR(20) NOT NULL,

    joined_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_memberships_user
        FOREIGN KEY (user_id)
        REFERENCES users(user_id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_memberships_project
        FOREIGN KEY (project_id)
        REFERENCES projects(project_id)
        ON DELETE CASCADE,

    CONSTRAINT uq_project_membership
        UNIQUE (project_id, user_id),

    CONSTRAINT chk_membership_role
        CHECK (role IN ('OWNER', 'ADMIN', 'MEMBER'))
);

CREATE INDEX idx_memberships_user
ON project_memberships(user_id);


-- 4. INVITATIONS

CREATE TABLE invitations (
    invitation_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    project_id UUID NOT NULL,
    inviter_id UUID,

    invitee_email VARCHAR(255) NOT NULL,
    token_hash VARCHAR(255) NOT NULL,

    role VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    responded_at TIMESTAMPTZ,

    CONSTRAINT fk_invitations_project
        FOREIGN KEY (project_id)
        REFERENCES projects(project_id)
        ON DELETE CASCADE,

    CONSTRAINT fk_invitations_inviter
        FOREIGN KEY (inviter_id)
        REFERENCES users(user_id)
        ON DELETE SET NULL,

    CONSTRAINT uq_invitations_token
        UNIQUE (token_hash),

    CONSTRAINT chk_invitation_role
        CHECK (role IN ('ADMIN', 'MEMBER')),

    CONSTRAINT chk_invitation_status
        CHECK (
            status IN (
                'PENDING',
                'ACCEPTED',
                'REJECTED',
                'EXPIRED',
                'REVOKED'
            )
        )
);

CREATE UNIQUE INDEX uq_pending_invitation_email
ON invitations (project_id, LOWER(invitee_email))
WHERE status = 'PENDING';


-- 5. TASKS

CREATE TABLE tasks (
    task_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    project_id UUID NOT NULL,
    assignee_id UUID,
    created_by UUID NOT NULL,

    title VARCHAR(200) NOT NULL,
    description TEXT,

    status VARCHAR(20) NOT NULL DEFAULT 'TODO',
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',

    due_date DATE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_tasks_project
        FOREIGN KEY (project_id)
        REFERENCES projects(project_id)
        ON DELETE CASCADE,

    CONSTRAINT fk_tasks_creator
        FOREIGN KEY (created_by)
        REFERENCES users(user_id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_tasks_assignee_membership
        FOREIGN KEY (project_id, assignee_id)
        REFERENCES project_memberships(project_id, user_id)
        ON DELETE SET NULL (assignee_id),

    CONSTRAINT chk_task_status
        CHECK (
            status IN (
                'TODO',
                'IN_PROGRESS',
                'REVIEW',
                'DONE'
            )
        ),

    CONSTRAINT chk_task_priority
        CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH'))
);

CREATE INDEX idx_tasks_project_status
ON tasks(project_id, status);

CREATE INDEX idx_tasks_project_priority
ON tasks(project_id, priority);

CREATE INDEX idx_tasks_assignee
ON tasks(assignee_id);


-- 6. COMMENTS

CREATE TABLE comments (
    comment_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    task_id UUID NOT NULL,
    author_id UUID,

    content TEXT NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_comments_task
        FOREIGN KEY (task_id)
        REFERENCES tasks(task_id)
        ON DELETE CASCADE,

    CONSTRAINT fk_comments_author
        FOREIGN KEY (author_id)
        REFERENCES users(user_id)
        ON DELETE SET NULL
);

CREATE INDEX idx_comments_task_created
ON comments(task_id, created_at);


-- 7. ACTIVITY EVENTS

CREATE TABLE activity_events (
    activity_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    project_id UUID NOT NULL,
    actor_id UUID,

    event_type VARCHAR(50) NOT NULL,
    entity_type VARCHAR(30) NOT NULL,
    entity_id UUID,

    description TEXT NOT NULL,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_activity_project
        FOREIGN KEY (project_id)
        REFERENCES projects(project_id)
        ON DELETE CASCADE,

    CONSTRAINT fk_activity_actor
        FOREIGN KEY (actor_id)
        REFERENCES users(user_id)
        ON DELETE SET NULL,

    CONSTRAINT chk_activity_entity_type
        CHECK (
            entity_type IN (
                'PROJECT',
                'MEMBERSHIP',
                'INVITATION',
                'TASK',
                'COMMENT'
            )
        )
);

CREATE INDEX idx_activity_project_created
ON activity_events(project_id, created_at DESC);