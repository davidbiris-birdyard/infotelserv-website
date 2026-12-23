-- A row exists only if the sender ticked the consent box, so created_at also records when.
create table quote_request(
    id bigint primary key generated always as identity,
    services varchar(32)[] not null,
    name varchar(255) not null,
    phone varchar(32) not null,
    email varchar(255) not null,
    city varchar(255) not null,
    company varchar(255),
    timeline varchar(32) not null,
    message text,
    ip_hash varchar(64) not null,
    created_at timestamptz not null default now(),
    notified_at timestamptz,
    notify_attempts int not null default 0
);
