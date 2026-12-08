CREATE TABLE IF NOT EXISTS student_profiles (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(255) NOT NULL,
    grade_level VARCHAR(80),
    learning_goals TEXT,
    profile_image_url VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS tutor_profiles (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(255) NOT NULL,
    bio TEXT,
    qualifications VARCHAR(500),
    years_of_experience INTEGER NOT NULL DEFAULT 0,
    hourly_rate NUMERIC(12, 2) NOT NULL DEFAULT 25.00,
    is_approved BOOLEAN NOT NULL DEFAULT FALSE,
    avg_rating NUMERIC(3, 2) NOT NULL DEFAULT 0.00,
    total_reviews INTEGER NOT NULL DEFAULT 0,
    profile_image_url VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS subjects (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    category VARCHAR(80) NOT NULL,
    description VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS tutor_subjects (
    id BIGSERIAL PRIMARY KEY,
    tutor_id UUID NOT NULL REFERENCES tutor_profiles(id) ON DELETE CASCADE,
    subject_id BIGINT NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    UNIQUE (tutor_id, subject_id)
);

CREATE TABLE IF NOT EXISTS reviews (
    id UUID PRIMARY KEY,
    tutor_id UUID NOT NULL REFERENCES tutor_profiles(id) ON DELETE CASCADE,
    student_id UUID NOT NULL,
    student_name VARCHAR(150) NOT NULL,
    booking_id UUID UNIQUE,
    rating INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_student_user_id ON student_profiles(user_id);
CREATE INDEX IF NOT EXISTS idx_tutor_user_id ON tutor_profiles(user_id);
CREATE INDEX IF NOT EXISTS idx_tutor_approved_rate ON tutor_profiles(is_approved, hourly_rate, avg_rating);
CREATE INDEX IF NOT EXISTS idx_reviews_tutor_id ON reviews(tutor_id);

INSERT INTO subjects (name, category, description) VALUES
    ('Mathematics', 'STEM', 'Algebra, Calculus, Geometry, and Linear Algebra'),
    ('Physics', 'STEM', 'Classical Mechanics, Electromagnetism, and Quantum Basics'),
    ('Computer Science', 'Technology', 'Java, Spring Boot, React, and System Design'),
    ('Data Structures & Algorithms', 'Technology', 'Problem solving and technical interview prep'),
    ('Chemistry', 'STEM', 'Organic, Inorganic, and Physical Chemistry'),
    ('English Literature', 'Humanities', 'Academic writing, grammar, and literature analysis')
ON CONFLICT (name) DO NOTHING;
