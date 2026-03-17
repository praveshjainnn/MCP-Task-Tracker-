-- This file runs automatically when Spring Boot starts
-- CREATE TABLE IF NOT EXISTS means: only create if it doesn't already exist
-- So restarting the app won't wipe your data!

CREATE TABLE IF NOT EXISTS tasks (

    -- Unique ID for each task (we generate this in Java as a UUID)
    id TEXT PRIMARY KEY,

    -- Task title - required, cannot be null
    title TEXT NOT NULL,

    -- Longer description - optional, can be null
    description TEXT,

    -- Status: stored as text e.g. 'TODO', 'IN_PROGRESS', 'DONE'
    status TEXT NOT NULL DEFAULT 'TODO',

    -- Priority: stored as text e.g. 'LOW', 'MEDIUM', 'HIGH'
    priority TEXT NOT NULL DEFAULT 'MEDIUM',

    -- Timestamps stored as text in ISO format e.g. '2026-03-09T10:30:00'
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);