create table payments(
    id UUID primary key,
    amount BIGINT NOT NULL check ( amount > 0 ),
    merchant_reference varchar(128) NOT NULL unique,
    status varchar(16) NOT NULL check ( status in ('SUCCESS', 'FAILED', 'PENDING', 'TIMED_OUT', 'INITIATED') ),
    created_at TIMESTAMP NOT NULL default current_timestamp,
    updated_at TIMESTAMP NOT NULL  default current_timestamp
);

create table provider_callback_inbox(
    id UUID primary key,
    provider_transaction_id varchar(128) NOT NULL unique,
    payment_id UUID NOT NULL references payments(id),
    raw_payload TEXT NOT NULL,
    event_status varchar(16) NOT NULL ,
    received_at TIMESTAMP NOT NULL default current_timestamp,
    review_required boolean default false,
    processed_at TIMESTAMP NOT NULL default current_timestamp,
    review_reason varchar(500)
);
create table outbox_events(
    id UUID primary key,
    aggregate_id UUID NOT NULL,
    aggregate_type varchar(128) NOT NULL,
    event_type varchar(128) NOT NULL,
    payload TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL default current_timestamp,
    published_at TIMESTAMPTZ
);

create index idx_payments_status on payments(status);
create index idx_callback_inbox_payment_id on provider_callback_inbox(payment_id);
create index idx_outbox_events_unpublished on outbox_events(created_at) where published_at is null;