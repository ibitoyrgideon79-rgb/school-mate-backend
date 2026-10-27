create table verification_codes (
    id          uuid primary key,
    user_id     uuid         not null,
    code_hash   varchar(128) not null,
    purpose     varchar(30)  not null,
    expires_at  timestamp    not null,
    used        boolean      not null default false,
    created_at  timestamp    not null,
    updated_at  timestamp    not null
);
create index idx_verification_codes_user_purpose on verification_codes (user_id, purpose);
