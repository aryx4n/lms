-- ============================================================
-- Library Management System - PostgreSQL Schema
-- Run this in your PostgreSQL database before starting the app
-- Database: lms_db
-- ============================================================

-- Create the database (run this separately as superuser if needed)
-- CREATE DATABASE lms_db;

-- ────────────────────────────────────────────────────────────
-- Books table
-- ────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS books (
    id                 SERIAL PRIMARY KEY,
    title              VARCHAR(255)   NOT NULL,
    author             VARCHAR(255)   NOT NULL,
    category           VARCHAR(100)   NOT NULL DEFAULT 'General',
    total_quantity     INT            NOT NULL DEFAULT 1 CHECK (total_quantity >= 0),
    available_quantity INT            NOT NULL DEFAULT 1 CHECK (available_quantity >= 0),
    created_at         TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Index for fast title/author search
CREATE INDEX IF NOT EXISTS idx_books_title  ON books (LOWER(title));
CREATE INDEX IF NOT EXISTS idx_books_author ON books (LOWER(author));
CREATE INDEX IF NOT EXISTS idx_books_category ON books (category);

-- ────────────────────────────────────────────────────────────
-- Students table
-- ────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS students (
    id         SERIAL PRIMARY KEY,
    name       VARCHAR(255) NOT NULL,
    email      VARCHAR(255) NOT NULL UNIQUE,
    phone      VARCHAR(30),
    department VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Index for student lookup
CREATE INDEX IF NOT EXISTS idx_students_name  ON students (LOWER(name));
CREATE INDEX IF NOT EXISTS idx_students_email ON students (email);

-- ────────────────────────────────────────────────────────────
-- Issues table
-- ────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS issues (
    id          SERIAL PRIMARY KEY,
    student_id  INT           NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    book_id     INT           NOT NULL REFERENCES books(id)    ON DELETE CASCADE,
    issue_date  DATE          NOT NULL DEFAULT CURRENT_DATE,
    due_date    DATE          NOT NULL,
    return_date DATE,
    status      VARCHAR(20)   NOT NULL DEFAULT 'ISSUED' CHECK (status IN ('ISSUED','RETURNED')),
    fine        NUMERIC(10,2) NOT NULL DEFAULT 0,
    created_at  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Indexes for overdue queries
CREATE INDEX IF NOT EXISTS idx_issues_status   ON issues (status);
CREATE INDEX IF NOT EXISTS idx_issues_due_date ON issues (due_date);
CREATE INDEX IF NOT EXISTS idx_issues_student  ON issues (student_id);
CREATE INDEX IF NOT EXISTS idx_issues_book     ON issues (book_id);

-- ────────────────────────────────────────────────────────────
-- Admins table
-- ────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS admins (
    id         SERIAL PRIMARY KEY,
    username   VARCHAR(100) NOT NULL UNIQUE,
    password   VARCHAR(255) NOT NULL,
    name       VARCHAR(255) NOT NULL DEFAULT 'Administrator',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Default admin account: username=admin  password=admin123
INSERT INTO admins (username, password, name) VALUES
    ('admin', 'admin123', 'Administrator')
ON CONFLICT DO NOTHING;

-- ────────────────────────────────────────────────────────────
-- Sample data (optional)
-- ────────────────────────────────────────────────────────────
INSERT INTO books (title, author, category, total_quantity, available_quantity) VALUES
    ('The Great Gatsby',          'F. Scott Fitzgerald', 'Fiction',   3, 3),
    ('To Kill a Mockingbird',     'Harper Lee',          'Fiction',   2, 2),
    ('Clean Code',                'Robert C. Martin',    'Technology',4, 4),
    ('Introduction to Algorithms','Thomas H. Cormen',   'Technology',2, 2),
    ('A Brief History of Time',   'Stephen Hawking',     'Science',   3, 3),
    ('Sapiens',                   'Yuval Noah Harari',   'History',   2, 2)
ON CONFLICT DO NOTHING;

INSERT INTO students (name, email, phone, department) VALUES
    ('Aryan Gurav', 'aryan@gmail.com', '+91 98765 43210', 'Computer Science'),
    ('Dhruv Rawat',     'dhruv@gmail.com',   '+91 91234 56789', 'Mechanical Engineering'),
    ('Ritik Kumar',   'ritik@gmail.com', '+91 87654 32109', 'Mathematics')
ON CONFLICT DO NOTHING;
