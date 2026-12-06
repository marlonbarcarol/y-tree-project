-- The catalogue of Providers a client can pick from. V2 fills it.
create table provider (
  id   text primary key,
  name text not null
);

-- The client being onboarded. There is one, with id 1. The submission columns stay null until the
-- client submits, then are set together.
create table client (
  id           bigint primary key,
  submitted_at timestamptz,
  status_date  date,
  constraint submission_is_complete check ((submitted_at is null) = (status_date is null))
);

-- One row per Account. The database numbers them in position as they are added, which is the
-- order they are listed in. The statement columns are null until a statement is uploaded, then set
-- together.
create table account (
  id             uuid primary key,
  client_id      bigint not null references client (id),
  position       integer generated always as identity,
  provider_id    text not null references provider (id),
  file_name      text,
  statement_date date,
  constraint one_account_per_provider unique (client_id, provider_id),
  constraint statement_is_complete check ((file_name is null) = (statement_date is null))
);
