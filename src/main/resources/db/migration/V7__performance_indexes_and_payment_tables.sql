-- Phase 5: High-performance composite indexes and payment transaction tables

-- Processed webhook events table for Paystack idempotency
create table if not exists processed_webhook_events (
    id            uuid primary key,
    event_id      varchar(255) not null unique,
    event_type    varchar(100) not null,
    processed_at  timestamp    not null default now(),
    created_at    timestamp    not null default now(),
    updated_at    timestamp    not null default now()
);
create index if not exists idx_processed_events_id on processed_webhook_events (event_id);

-- Payment transactions immutable audit ledger
create table if not exists payment_transactions (
    id               uuid primary key,
    school_id        uuid           not null,
    invoice_id       uuid           references invoices (id),
    reference        varchar(120)   not null unique,
    amount           numeric(12, 2) not null,
    status           varchar(30)    not null,
    gateway          varchar(30),
    channel          varchar(30),
    gateway_response varchar(255),
    paid_at          timestamp,
    created_at       timestamp      not null default now(),
    updated_at       timestamp      not null default now()
);
create index if not exists idx_payment_tx_school on payment_transactions (school_id);
create index if not exists idx_payment_tx_invoice on payment_transactions (invoice_id);
create index if not exists idx_payment_tx_ref on payment_transactions (reference);

-- Alter invoices table for receipt tracking and settlement timestamp
alter table invoices add column if not exists receipt_number varchar(120);
alter table invoices add column if not exists paid_at timestamp;

-- Fix student admission number global constraint to school-scoped unique constraint
alter table students drop constraint if exists students_admission_number_key;
create unique index if not exists idx_students_school_admission on students (school_id, admission_number);

-- Attendance optimization for dashboard counts and student history queries
create index if not exists idx_attendance_school_date_status on attendance_records (school_id, date, status);
create index if not exists idx_attendance_student_date on attendance_records (school_id, student_id, date desc);

-- Invoice optimization for dashboard aggregation and idempotency lookups
create index if not exists idx_invoices_school_status on invoices (school_id, status);
create index if not exists idx_invoices_idempotent_lookup on invoices (school_id, student_id, term_id, description);

-- Scores optimization for report card generation and term lookup
create index if not exists idx_scores_school_student_term on scores (school_id, student_id, term_id);
