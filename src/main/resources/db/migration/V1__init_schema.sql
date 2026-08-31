-- Schoolmate.ng initial schema

create table schools (
    id            uuid primary key,
    name          varchar(255) not null,
    subdomain     varchar(60)  not null unique,
    address       varchar(255),
    phone         varchar(30),
    email         varchar(255),
    active        boolean      not null default true,
    created_at    timestamp    not null,
    updated_at    timestamp    not null
);

create table users (
    id             uuid primary key,
    school_id      uuid         not null,
    full_name      varchar(255) not null,
    email          varchar(255) not null unique,
    phone          varchar(30),
    password_hash  varchar(255) not null,
    role           varchar(30)  not null,
    active         boolean      not null default true,
    created_at     timestamp    not null,
    updated_at     timestamp    not null
);
create index idx_users_school on users (school_id);

create table academic_sessions (
    id          uuid primary key,
    school_id   uuid         not null,
    label       varchar(30)  not null,
    current     boolean      not null default false,
    created_at  timestamp    not null,
    updated_at  timestamp    not null
);
create index idx_sessions_school on academic_sessions (school_id);

create table terms (
    id          uuid primary key,
    school_id   uuid        not null,
    session_id  uuid        references academic_sessions (id),
    label       varchar(30) not null,
    current     boolean     not null default false,
    created_at  timestamp   not null,
    updated_at  timestamp   not null
);
create index idx_terms_school on terms (school_id);
create index idx_terms_session on terms (session_id);

create table school_classes (
    id          uuid primary key,
    school_id   uuid         not null,
    name        varchar(60)  not null,
    level       integer      not null default 0,
    created_at  timestamp    not null,
    updated_at  timestamp    not null
);
create index idx_classes_school on school_classes (school_id);

create table class_arms (
    id                uuid primary key,
    school_id         uuid        not null,
    school_class_id   uuid        references school_classes (id),
    name              varchar(60) not null,
    created_at        timestamp   not null,
    updated_at        timestamp   not null
);
create index idx_arms_class on class_arms (school_class_id);

create table students (
    id                 uuid primary key,
    school_id          uuid         not null,
    admission_number   varchar(60)  not null unique,
    full_name          varchar(255) not null,
    date_of_birth      date,
    gender             varchar(20),
    class_arm_id       uuid         references class_arms (id),
    guardian_name      varchar(255),
    guardian_phone     varchar(30),
    guardian_email     varchar(255),
    active             boolean      not null default true,
    created_at         timestamp    not null,
    updated_at         timestamp    not null
);
create index idx_students_school on students (school_id);
create index idx_students_arm on students (class_arm_id);

create table attendance_records (
    id          uuid primary key,
    school_id   uuid        not null,
    student_id  uuid        references students (id),
    date        date        not null,
    status      varchar(20) not null,
    remarks     varchar(255),
    created_at  timestamp   not null,
    updated_at  timestamp   not null,
    unique (student_id, date)
);
create index idx_attendance_school on attendance_records (school_id);

create table fee_structures (
    id                uuid primary key,
    school_id         uuid           not null,
    school_class_id   uuid           references school_classes (id),
    term_id           uuid           references terms (id),
    name              varchar(120)   not null,
    amount            numeric(12, 2) not null,
    created_at        timestamp      not null,
    updated_at        timestamp      not null
);
create index idx_fee_structures_school on fee_structures (school_id);

create table invoices (
    id                   uuid primary key,
    school_id            uuid           not null,
    student_id           uuid           references students (id),
    term_id              uuid           references terms (id),
    description          varchar(255)   not null,
    amount_due           numeric(12, 2) not null,
    amount_paid          numeric(12, 2) not null default 0,
    status               varchar(20)    not null default 'PENDING',
    paystack_reference   varchar(120),
    created_at           timestamp      not null,
    updated_at           timestamp      not null
);
create index idx_invoices_school on invoices (school_id);
create index idx_invoices_student on invoices (student_id);
create index idx_invoices_reference on invoices (paystack_reference);

create table subjects (
    id          uuid primary key,
    school_id   uuid        not null,
    name        varchar(120) not null,
    code        varchar(20),
    created_at  timestamp   not null,
    updated_at  timestamp   not null
);
create index idx_subjects_school on subjects (school_id);

create table scores (
    id           uuid primary key,
    school_id    uuid           not null,
    student_id   uuid           references students (id),
    subject_id   uuid           references subjects (id),
    term_id      uuid           references terms (id),
    ca_score     numeric(5, 2),
    exam_score   numeric(5, 2),
    created_at   timestamp      not null,
    updated_at   timestamp      not null,
    unique (student_id, subject_id, term_id)
);
create index idx_scores_school on scores (school_id);
create index idx_scores_student_term on scores (student_id, term_id);
