# Notes

## Assumptions

Where the brief is silent, I assumed the following. Each would be a quick question to the product owner.

- **"More than 3 months old" means calendar months, counted from the Statement date.** A statement dated 5 Sep counts up to and including 5 Dec, and is Outdated from 6 Dec. At a month end it rounds down: a statement dated 30 Nov counts until 28 Feb (29 Feb in a leap year), because 30 Feb doesn't exist. Counting back from today instead would give a few extra days at month ends. I picked "3 months after the statement date" because it is the easiest to explain to a client.
- **The Statement date is the date printed on the statement**, entered by the client, not the day it was uploaded. Otherwise a statement uploaded today could never be Outdated.
- **"Today" is the UTC date**, on the server and in the browser. During British Summer Time a UK client sees the day change at 1am instead of midnight.
- **A Submission is final.** Nothing can change afterwards, and statuses stay as they were on the day of submission. Reopening is out of scope.
- **One Account per Provider, and Providers come only from the catalogue.** The brief says "a provider already added should not appear again", and that the client searches "a list of known providers".
- **A client with no Accounts cannot submit.** The brief's rule ("nothing Missing or Outdated") would technically allow an empty set, but "we hold money nowhere" isn't a real onboarding outcome.

## Key decisions

**Account is not Provider.** The brief uses "provider" for both the catalogue entry and the client's row. The code keeps them apart: a Provider is a catalogue entry with no status, an Account is the client's holding with one Provider and carries the Statement and Status.

**Status is derived, never stored.** A statement that counts today stops counting in a few weeks without anyone touching it, so Status is computed from the Statement date and an injected `Clock` on every read. A Submission stores its date, and from then on statuses are derived as of that date, so a submitted set never turns Outdated.

**An already old statement is accepted**, and shown as Outdated, rather than rejected, so the client can see what they sent. Only a date after today is refused.

**The server is the only authority.** It derives every Status, and submit re-checks everything and answers 422 with the list of blockers, whatever the screen allowed. The front end never applies the 3-month rule. It only spares the client an avoidable error: Submit is disabled until every account shows Uploaded, the date picker stops at today, and the picker hides providers already held. The server enforces all three.

**Every change returns the whole list**, so the screen swaps in the server's view after each action. When a change is refused (for example because another tab changed something), the screen re-reads the list, so it doesn't drift from the server. With a handful of accounts the payload cost is irrelevant.

**Adding is all or nothing.** If any picked provider is already held (two tabs, or a hand-crafted call), the request is rejected with 409 and nothing is added, so the client is never unsure what happened.

**Each rule lives in the object it is about, and the service orders the steps.** `Account` refuses a statement dated after today. `Client` refuses a Submission while there are blockers, and any change after it. Methods that depend on the date take it as a parameter, so the domain has no clock, and its exceptions say nothing about HTTP. The web layer maps them to statuses with a `switch` over a sealed type, so a new exception without a status doesn't compile.

**PostgreSQL with JPA, and the domain classes are the entities.** There is no separate persistence model to keep in step, at the cost of JPA annotations in the domain. Flyway owns the schema, with constraints that back up the domain rules (one account per provider, a statement is either complete or absent), and Hibernate only checks at start-up that the entities match it. The accounts list is read through a projection, in one query.

**A change locks the client's row.** Each use case is one transaction. A change first takes a row lock on the client, so a second change waits until the first commits, then sees its result. This also works with several app instances. Reads take no lock.

**One client, seeded by a migration.** Sign-in is out of scope, so the client always has id 1. The demo client is a Flyway migration, with statement dates relative to the day it runs. `mise run dev` and the browser e2e tests start a new PostgreSQL from Testcontainers each time, so they always begin from the seed. `mise run docker` keeps its data in a volume, like a real deployment.

**Three kinds of backend test.** Unit tests have no Spring. Integration tests (`*IT`) run the whole app through MockMvc with the repositories mocked, so they need no Docker. The E2E and repository tests run against a real PostgreSQL, since the mapping, the projection and the row lock can only be tested there.

**Deliberately simple:** plain `fetch` instead of a data-fetching library, a native `<dialog>` with a checkbox list for the picker instead of a component library, CSS Modules, and hand-written TypeScript types instead of generated ones.

## Trade-offs

- **One Account per Provider.** It follows the brief's rule, but a real client can hold two accounts with one bank (a current account and an ISA).
- **JPA in the domain.** The domain is not framework-free. Separate persistence classes would keep it pure, at the cost of a mapping layer to write and test.
- **Docker is needed to run the backend locally and its full test suite.** In return nobody installs PostgreSQL, and every run uses the same version as `compose.yaml`.
- **The browser e2e tests run in order.** The app has one client and a submission can't be undone, so they are one client's onboarding, step by step, with submitting last. A test-only reset endpoint would make them independent, at the cost of production code that exists only for tests.
- **No retries.** When a change gets no answer (a timeout or a 5xx), the screen shows the error and leaves the next step to the client.

## Next steps

- Optimistic locking (`@Version`) and a 409 for a stale tab, if several advisers could edit one client and waiting is not enough.
- A database per environment with its credentials in a secret store, instead of the demo values in `compose.yaml`.
- Reopening a submission, and a history of replaced statements if advisers need it.
- Several Accounts per Provider, and asking the client for a free-text provider we don't know.
- Generated front-end types from the OpenAPI spec (`openapi-typescript`).
- Real file upload and storage, sign-in, and more than one client.
- A virus scan of every uploaded statement, once real file upload exists, before the file is stored or an adviser can open it. A file that fails is refused, and the client is asked for another.
- **Observability, with Datadog.** Today there is a health check, a request id on every response and log line, and one summary line per request. Next, in order of value:
  1. Datadog APM on the service. It gives the request rate, error rate and latency percentiles per endpoint, and the time spent in each database query, without code changes.
  2. Monitors and an SLO on those: the 5xx rate, p95 latency and the health check.
  3. Saturation of what can run out: the connection pool, the JVM heap, and the task's CPU and memory.
  4. JSON logs that carry the trace id, so a log line links to its trace.
  5. Two business counters: submissions, and rejected submits by blocker, which show where clients get stuck.
- **Load tests** (k6 or Gatling) against a deployed copy, to measure throughput and latency for a given CPU and memory, read from the same Datadog dashboards. That gives the size of the ECS task, the autoscaling thresholds, and the connection pool size against the database's connection limit.
