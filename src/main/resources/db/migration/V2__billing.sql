-- Flat-fee subscription billing per school, with a free trial

alter table schools
    add column subscription_status        varchar(20) not null default 'TRIALING',
    add column trial_ends_at               timestamp,
    add column current_period_end          timestamp,
    add column paystack_customer_code      varchar(60),
    add column paystack_subscription_code  varchar(60);

create index idx_schools_subscription_status on schools (subscription_status);
create index idx_schools_paystack_customer on schools (paystack_customer_code);
