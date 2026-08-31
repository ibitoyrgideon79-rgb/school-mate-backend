create table audit_logs (
    id           uuid primary key,
    school_id    uuid          not null,
    user_id      uuid,
    action       varchar(60)   not null,
    entity_type  varchar(60),
    entity_id    uuid,
    details      varchar(1000),
    created_at   timestamp     not null,
    updated_at   timestamp     not null
);
create index idx_audit_logs_school_created on audit_logs (school_id, created_at desc);
