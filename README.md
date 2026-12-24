# Selassie's Table: API test suite

An automated black-box test suite for the Selassie's Table reservation API. The API lives in
its own repository,
[Spring-Web-Starter-A-Selassies-Table](https://github.com/Jamie-Thee-Dev/Spring-Web-Starter-A-Selassies-Table),
and this suite never changes its code. It calls the running API over HTTP, checks every
response against the API's OpenAPI spec, and runs in Docker on every push.

| What | Where |
| --- | --- |
| Test plan (written before the first test) | [TESTPLAN.md](TESTPLAN.md) |
| REST Assured project | `pom.xml`, `src/test/java/api/`, `src/test/resources/` |
| Postman collection | `postman/selassies-table.postman_collection.json` |
| Docker and pipeline | `docker/Dockerfile`, `docker/docker-compose.yml`, `.github/workflows/api-tests.yml` |
| Sample Allure reports | `docs/sample-allure-report.html` (all green), `docs/sample-allure-report-with-failures.html` |
| Test note and rationale | this file |

## Project layout

```
.github/workflows/api-tests.yml   pipeline: runs on every push
docker/                           Dockerfile (the suite) and docker-compose.yml (API + suite)
src/test/java/api/
  base/BaseTest.java              base URI, request logging, Allure and contract filters
  specs/                          RequestSpecs (JSON, Idempotency-Key), ResponseSpecs (ApiError)
  models/                         Table, Reservation, Booking request bodies
  tests/                          one folder per feature: tables, reservations, bookings,
                                  availability
  utils/                          Config, ContractValidation, Fixtures, TestData, TestDataReader
src/test/resources/
  testdata/                       invalid request bodies used by the 400 tests
  config/dev.properties           base URL and spec location for local runs
  allure.properties               where Allure writes its raw results
target/allure-results/            raw results that become the Allure report
```

Every test class extends `BaseTest`. Packages start at `api` to match the course's sample
layout, rather than the reversed-domain style the AmaliTech Java standards use for
application code.

## Running it

Locally, with JDK 21 and Maven:

```bash
git clone https://github.com/Jamie-Thee-Dev/Spring-Web-Starter-A-Selassies-Table.git api
(cd api && mvn spring-boot:run)     # starts the API on :8080; leave it running
mvn test                            # runs the suite
mvn allure:report                   # writes target/site/allure-maven-plugin/index.html
```

`api/` is ignored by git. It is there so the suite can read the API's `docs/openapi.yaml`.
Settings come from `src/test/resources/config/dev.properties`; the environment variables
`API_BASE_URL` and `CONTRACT_SPEC` override them, and `TEST_ENV` picks a different file.

With Docker, from this folder, with `api/` cloned. Compose starts the API, waits until it
answers, then runs the suite:

```bash
docker compose -f docker/docker-compose.yml up --build --abort-on-container-exit --exit-code-from tests
```

The test container runs `mvn test`, then always builds the Allure report (a failing run needs
it most), then exits with the tests' own result, so a failure still fails the run. That is one
line at the end of `docker/Dockerfile`.

The Postman collection runs top to bottom against a running API, in Postman or with
`npx newman run postman/selassies-table.postman_collection.json`.

## The pipeline

`.github/workflows/api-tests.yml` runs on every push, on pull requests, and on demand. It
checks out this suite and the API repository, then runs `docker/docker-compose.yml`: one
container starts the API, and once `/v3/api-docs` answers, a second runs the suite against it. A failing test makes the container
exit non-zero, which fails the job. The publish steps run whether the tests passed or not and
upload two artifacts, kept for 30 days:

- `allure-report`: the report as a single `index.html`
- `test-results`: raw Allure results, Surefire XML, and the API's log

## Reading the report

Download the `allure-report` artifact from a run, unzip it, and double-click `index.html`. It
is one self-contained file, so it opens without a web server. The overview shows how many
tests passed. Each test is named with its plan ID and what it checks, for example
"B5 A second party booking the same table and time is refused with 409". Opening a test shows
every request and response it made, with headers and bodies.

Allure uses two words for a test that did not pass. Failed means an assertion did not hold,
for example a 201 where a 409 was expected. Broken means the test stopped on an error; in
this suite that is almost always the contract validator reporting that a response does not
match the spec. `docs/sample-allure-report-with-failures.html` shows broken tests from a run
against a spec that declared `seats` as a string, with the validator's message on each.

## Design rationale

### Why these scenarios

The owner named three things that must fail loudly: a duplicated reservation, a table conflict
that slips through, and an existing endpoint that stops matching its contract. Each one has
tests aimed straight at it:

- Duplicates: B2 and B3 send the same booking twice with one key and check the second answer
  is a replay and that nothing new was stored. B4 checks a reused key with a different body is
  refused rather than silently matched.
- Conflicts: B5 books the same table and time twice with different keys and expects 409. B6
  checks the boundary (two hours later is allowed), so the rule cannot quietly grow too strict.
  B7 checks bookings respect the older reservations, because both share the tables.
- Contract: every endpoint and method has a happy-path test and its error paths (invalid
  input, unknown ids, wrong types), each checked for status, headers and body.

Every scenario in the plan names the bug that would make it fail. If I could not name one,
the test was not worth having.

### Why these assertions

Each response is checked in three layers:

1. The OpenAPI validator compares the response to the spec: field types, enum values, content
   type. It reads the API's own `docs/openapi.yaml`, so the spec stays the single source of
   truth and nobody copies schemas into the tests.
2. Explicit assertions check values: what the test sent comes back unchanged, and generated
   fields such as `id`, `status` and `Location` are right. The spec marks no field as
   required, so the validator alone cannot catch a missing field. These assertions do.
3. Every error response goes through one shared check, `ResponseSpecs.apiError(status)`, which
   requires the full `ApiError` shape: `timestamp`, `status`, `error`, `message` and `fields`.
   Tests add the specific `fields` entry they expect, such as `fields.partySize`.

I did not compare whole response bodies to stored copies. That would break whenever the API
adds a field, which the waitlist will do.

### Independence

The API keeps everything in memory and the server stays up for the whole run, so tests could
easily depend on each other. To prevent that, a test never changes the seeded data. Any test
that needs a table creates its own through `Fixtures.createTable`, so no two tests compete for
a table or slot. Each booking gets a fresh UUID key. Tests can run in any order and can run
again against a server that has already been used. Each test reads as given (fixtures),
when (one call), then (assertions).

### The coming waitlist

The waitlist will add statuses such as `WAITLISTED`, new event types, and probably new fields
on bookings. The suite takes that without a rewrite:

- No test compares a whole payload, and the validator allows extra fields, so new fields
  break nothing.
- Status checks are exact values (`CONFIRMED`, `CANCELLED`) on the cases that produce them, so
  a new status only matters to tests that should care about it.
- When the API publishes a new spec, the validator picks it up on the next run, because it
  reads the spec from the API repository.
- New waitlist tests reuse what is there: `Fixtures` for a table and a booking that fills a
  slot, `ResponseSpecs` for error shapes, `models/Booking` for request bodies, and `sendAtOnce` in `BookingRaceTest` for two diners
  claiming a freed table at the same moment.

## Improvement beyond the brief: concurrent request tests

`BookingRaceTest` sends ten requests at the same instant, held behind a latch and released
together:

- X1 sends ten copies of one booking with the same key, which is what an app does when it
  times out and retries while the first request is still running. Exactly one must be created
  and the other nine must be replays of the same booking.
- X2 sends ten different parties for the same table and time. Exactly one must get it and nine
  must get 409.

The incident in the brief, two parties at one table, is a race between requests that overlap
in time. Tests that send one request at a time cannot reproduce it: they would stay green even
if the API lost the lock that protects it. These two tests turn red if it does. For the owner
that means the failure she has already seen at the door gets caught in the pipeline; for the
team, it means a refactor of the booking code cannot quietly remove the protection.

## Test note

52 tests: 11 for tables, 12 for reservations, 21 for bookings, 6 for availability, and 2
concurrent tests. The latest pipeline run is green. I checked that the contract validation
does its job by running against a spec that declared `seats` as a string: the three table
tests whose responses the spec documents went broken.

What is covered: every endpoint and method in the API, happy paths, validation errors, unknown
ids, wrong types, malformed JSON, retry safety one request at a time and under concurrency,
table conflicts including the two-hour boundary and the older reservations, cancellation and
history.

What is not covered, and why:

- The old `POST /api/reservations` has no retry safety or conflict check. Sending it twice
  stores two reservations. I did not write a test asserting this, because a passing test would
  lock in a defect; the Postman request "Finding 5" shows it. This should go back to the API
  team.
- The spec documents 200 for the old create and delete endpoints, which return 201 and 204,
  and leaves out their errors. The validator cannot check those responses, so explicit
  assertions do. Both are listed in TESTPLAN.md and should be fixed in the API's spec.
- B3 proves "no duplicate" partly by checking that the next id does not exist. That relies on
  tests running one at a time. The API has no endpoint to list bookings, so there is no
  cleaner check from outside.
- The pipeline tests the API repository's latest `main`. A push to the API repository does not
  trigger this pipeline by itself; that needs a dispatch from the API's own workflow, which
  belongs to the API team.
- Load, performance, security (the API has no authentication), and the Swagger UI page are
  out of scope.
- Postman checks are a sanity pass for exploration. They are not part of the pipeline; the
  REST Assured suite is the one the team maintains.
