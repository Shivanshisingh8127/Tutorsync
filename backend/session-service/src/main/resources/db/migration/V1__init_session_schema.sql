CREATE TABLE IF NOT EXISTS tutoring_sessions (
    id UUID PRIMARY KEY,
    booking_id UUID NOT NULL UNIQUE,
    student_id UUID NOT NULL,
    tutor_id UUID NOT NULL,
    room_code VARCHAR(64) NOT NULL UNIQUE,
    status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    started_at TIMESTAMPTZ,
    ended_at TIMESTAMPTZ,
    duration_seconds BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS session_recordings (
    id UUID PRIMARY KEY,
    session_id UUID NOT NULL REFERENCES tutoring_sessions(id) ON DELETE CASCADE,
    storage_key VARCHAR(500) NOT NULL,
    storage_provider VARCHAR(20) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(120) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    uploaded_by UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_sessions_student ON tutoring_sessions(student_id);
CREATE INDEX IF NOT EXISTS idx_sessions_tutor ON tutoring_sessions(tutor_id);
CREATE INDEX IF NOT EXISTS idx_recordings_session ON session_recordings(session_id);
