create table refresh_tokens (
    id          uuid primary key,
    user_id     uuid          not null,
    token_hash  varchar(128)  not null unique,
    expires_at  timestamp     not null,
    revoked     boolean       not null default false,
    created_at  timestamp     not null,
    updated_at  timestamp     not null
);
create index idx_refresh_tokens_user on refresh_tokens (user_id);
