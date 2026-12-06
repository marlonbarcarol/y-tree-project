-- The demo client and its four accounts. Statement dates are relative to the day this migration
-- runs, in UTC like the app, so a fresh database always shows Barclays and Fidelity Uploaded, HSBC
-- Missing and Vanguard Outdated. Flyway runs it once, so a restart keeps the client as it was.
insert into client (id) values (1);

with today as (select (now() at time zone 'utc')::date as day)
insert into account (id, client_id, provider_id, file_name, statement_date)
select gen_random_uuid(), 1, provider_id, file_name, (day - months)::date
from today, (values
  (1, 'barclays', 'barclays_statement.pdf', interval '1 month'),
  (2, 'hsbc',     null,                     null),
  (3, 'vanguard', 'old_statement.pdf',      interval '5 months'),
  (4, 'fidelity', 'fidelity_q3.pdf',        interval '2 months')
) as seed (added, provider_id, file_name, months)
-- The database numbers the rows as they are inserted, so insert them in this order.
order by added;
