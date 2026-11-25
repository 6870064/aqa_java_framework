# Toolshop test automation framework

[![pipeline](https://gitlab.com/viachaslavau/aqa_java_selenium/badges/main/pipeline.svg)](https://gitlab.com/viachaslavau/aqa_java_selenium/-/pipelines)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![Selenium 4](https://img.shields.io/badge/Selenium-4.51-43B02A)
![REST Assured 6](https://img.shields.io/badge/REST%20Assured-6.2-blue)
![JUnit 5](https://img.shields.io/badge/JUnit-5.14-25A162)
![Karate 1.5](https://img.shields.io/badge/Karate-1.5-8A2BE2)
![Gatling 3](https://img.shields.io/badge/Gatling-3.16-FF9E2A)
![Allure](https://img.shields.io/badge/report-Allure-yellow)

UI, API and load tests for [Toolshop](https://github.com/testsmith-io/practice-software-testing), a demo
e-commerce application (Angular front end, Laravel REST API). One Maven project, one set of models and
settings, three kinds of tests (API in REST Assured and Karate DSL), and a GitLab pipeline that brings up its own copy of the application in
every job.

| | |
| --- | --- |
| **API** | ~330 tests in 35 classes across 15 resources: users, products, carts, invoices, payment, reports... |
| **Karate** | readable `.feature` regression and contract checks of `/status`, `/users/login`, `/products`, `/brands`, `/categories` next to REST Assured |
| **UI** | end-to-end scenarios in Chrome: login, purchase through the checkout, invoice list and details, contact form |
| **Load** | Gatling simulations: a full customer journey with smoke / load / stress profiles, and probes that find where each endpoint degrades |
| **CI** | GitLab CI with a run-time choice of scope, suite and environment; isolated stand per job; Allure report on GitLab Pages |

---

## Highlights

- **Every CI job has its own application.** The job starts Toolshop in Docker-in-Docker from the public
  images and seeds a fresh database, so jobs share no data and run in parallel without stepping on each other.
- **Tests own their data.** A test creates what it needs through the API and cleans up after itself; UI
  tests get their preconditions (a customer, a placed order) through the API instead of clicking through the UI.
- **Parallel by class.** JUnit 5 runs classes concurrently and methods of one class in order, with a fixed
  thread count tuned per job (4 for API, 2 for UI, where every thread holds a Chrome).
- **Flaky tests are visible, not hidden.** Surefire reruns a failed test once and reports a pass on rerun
  as *flaky*; GitLab retries a job only on infrastructure failures, never on a failed test.
- **One contract for every layer.** Request and response DTOs in `api.model` are shared by the API tests,
  the UI test setup and the Gatling simulations: a changed field breaks all of them in one place.
- **Load tests that are checked against the server.** Degradation points of all 8 throttled endpoints were
  predicted from the server code, measured with Gatling and matched with the Laravel log to the request.
- **Fail fast configuration.** Settings come from `-D`, environment variables or `.env`; a required value
  that is missing stops the run with the name of the variable, not with a 401 three steps later.

## Architecture

```mermaid
flowchart LR
  subgraph repo["This repository"]
    direction TB
    cfg["config<br/>Config, DriverFactory"]
    model["api.model<br/>request / response DTOs"]
    clients["api.client<br/>15 REST Assured clients"]
    pages["pages<br/>Page Objects + components"]
    helpers["helpers<br/>test data factories"]
    apiT["API tests<br/>src/test/java/api"]
    uiT["UI tests<br/>src/test/java/ui"]
    perfT["Gatling simulations<br/>src/perf/java"]
    karT["Karate features<br/>src/test/resources/karate"]
  end
  subgraph stand["Toolshop stand (Docker)"]
    ui["Angular UI :4200"]
    api["Laravel API :8091"]
    db[("MariaDB")]
  end
  apiT --> clients --> model
  uiT --> pages
  uiT -- "preconditions" --> clients
  perfT --> model
  apiT & uiT --> helpers --> model
  pages --> cfg
  clients --> cfg
  clients --> api
  pages -- "Chrome" --> ui
  perfT -- "HTTP load" --> api
  karT -- "apiUrl from Config" --> api
  karT --> allure
  ui --> api --> db
  apiT & uiT --> allure["Allure report"]
  perfT --> gatling["Gatling HTML report"]
```

## Tech stack

| Area | Tools |
| --- | --- |
| Language, build | Java 21, Maven |
| Test runner | JUnit 5 (tags, parallel execution), Surefire with reruns |
| UI | Selenium 4, Page Object pattern, Awaitility for waits |
| API | REST Assured 6, Jackson, AssertJ (soft assertions) |
| API, BDD-style | Karate DSL 1.5 (`karate-junit5`), JSON schema matching, `allure-karate` |
| Load | Gatling 3 Java DSL, gatling-maven-plugin |
| Reporting | Allure (with history), Gatling HTML report, JUnit XML in GitLab |
| CI | GitLab CI with `spec:inputs`, Docker-in-Docker, GitLab Pages |

## Project structure

```text
src/main/java
├── config/        Config (settings from -D / env / .env), DriverFactory (local or headless Chrome)
├── api/client/    one client per API resource, built on a shared RequestSpecification
├── api/model/     requests/ and responses/ DTOs
├── pages/         Page Objects: login, product, account, invoices, contact, checkout/ steps, components/
├── helpers/       factories of valid test data (users, products, invoices, payments...)
└── enums/         payment methods, contact subjects
src/test/java
├── api/           API tests by resource; base/ holds auth tokens and base test classes
├── ui/            UI tests; support/ creates customers and orders through the API
├── karate/        KarateApiTest: JUnit 5 runner of the Karate features
└── tags/          @Smoke and @Regression meta-annotations
src/test/resources
├── karate/        .feature files (status, brands, categories) and schemas/ for contract checks
└── karate-config.js  global Karate config: apiUrl from config.Config
src/perf
├── java/perf/     Gatling simulations (compiled only with -Pperf)
└── resources/     users.csv feeder, logback config (failed requests are logged in full)
ci/                compose override for the performance stand
.gitlab-ci.yml     pipeline: build → test → report → publish
```

## Getting started

**Requirements:** JDK 21, Maven 3.9+, Docker, Chrome (for UI tests).

**1. Start the application under test** (a local copy, never the public site):

```bash
git clone --depth 1 https://github.com/testsmith-io/practice-software-testing.git toolshop
cd toolshop
docker compose -f docker-compose.prod.yml up -d
docker compose -f docker-compose.prod.yml exec -T laravel-api \
  php artisan migrate:fresh --seed --force < /dev/null
```

The UI is then on http://localhost:4200, the API on http://localhost:8091.

**2. Configure the tests:** copy `.env.example` to `.env` and fill it in.

| Variable | Meaning |
| --- | --- |
| `BASE_URL` | UI address, default `http://localhost:4200` |
| `API_URL` | API address, e.g. `http://localhost:8091` |
| `CUSTOMER_EMAIL` / `CUSTOMER_PASSWORD` | customer account for UI and API tests |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | admin account for admin-only endpoints |
| `PERF_USER_PASSWORD` | password of the seeded users used by Gatling |

Every value can also be passed as an environment variable or as `-D<name>` (for example `-DapiUrl=...`).

**3. Run:**

```bash
mvn test                                   # everything
mvn test -Dgroups=api                      # API tests only
mvn test -Dgroups="ui & smoke"             # UI smoke
mvn test -Dgroups=api -Dheadless=true      # any setting can be overridden with -D
mvn test -Dgroups=karate                   # Karate features only
```

**4. Look at the report:**

```bash
allure serve target/allure-results
```

## Karate API tests

Next to the REST Assured suite there is a small Karate DSL layer: fast, readable `.feature` files for
regression and contract checks, mostly of the public read endpoints, plus one admin write flow.

| Feature | Checks |
| --- | --- |
| `status.feature` | `GET /status` is 200, the body matches `schemas/status.json`, `app_name` is `Toolshop` |
| `brands.feature` | `GET /brands` is a non-empty list, every brand matches `schemas/brand.json`, the seeded brands are there; unknown id → 404; search with a short query matches part of the name |
| `categories.feature` | `GET /categories` is a flat list matching `schemas/category.json`, seeded roots present, every `parent_id` points into the list; `GET /categories/tree` nests children (Pliers under Hand Tools), `by_category_slug` filter; `GET /categories/tree/{id}` → 404 for unknown ids (Scenario Outline) |
| `products.feature` | first page and paging metadata, every product matches `schemas/product.json`; page 2 repeats nothing from page 1; `is_rental` / `eco_friendly` filters, price range, sort by price asc/desc; unknown id → 404 |
| `auth.feature` | customer login gives a bearer token matching `schemas/login.json`; unknown credentials → 401 |
| `brands-crud.feature` | as the admin: create → read → delete → 404; a taken slug → 409. A brand left by a failed step is deleted in `afterScenario` |
| `common/*.feature` | reusable `login` and `delete-brand` called from other features; tagged `@ignore`, so they never run on their own |

- **One configuration.** `karate-config.js` takes the base URL from `config.Config#apiUrl()`, so
  `-DapiUrl`, `API_URL` and `.env` work exactly as for REST Assured.
- **JUnit 5 runner.** `karate.KarateApiTest` runs every feature under `classpath:karate` and fails if any
  scenario failed, listing the errors. It carries the tags `api`, `regression` and `karate`, so the CI job
  `test-api` picks it up; `@smoke` inside a feature is a Karate tag, not a JUnit one.
- **Reports.** `allure-karate` writes every scenario with its steps and HTTP calls into
  `target/allure-results`, the same Allure report as the rest; Karate's own HTML report is in
  `target/karate-reports`. The runner uses one thread: with more, the Allure hook hung the run.

```bash
mvn test -Dgroups=karate                                               # all features
mvn test -Dgroups=karate -Dkarate.options="classpath:karate/brands.feature"   # one feature
mvn test -Dgroups=karate -Dkarate.options="--tags @smoke"              # one Karate tag
```

## Load testing

Load tests live in `src/perf` and are switched on by the Maven profile `perf`, so the usual build does
not even have Gatling on the classpath.

```bash
mvn -Pperf gatling:test -Dgatling.simulationClass=perf.CheckoutSimulation -Dprofile=load
```

| Simulation | What it does |
| --- | --- |
| `CheckoutSimulation` | customer journey login → catalogue → cart → invoice; profiles `smoke`, `load`, `stress`; fails if errors > `-DmaxErrorPct` (1%) or p95 of any request > `-Dp95Ms` (800 ms) |
| `ProductsSmokeSimulation` | baseline: browsing products below the degradation threshold |
| `DegradationProbeSimulation` | one endpoint at a constant rate (`-Dpath -Drps -DdurationSec`) to find where it slows down |
| `AuthProbeSimulation` | the same for endpoints behind login (`-Das=admin`) |
| `RegisterProbeSimulation` | registration with a new user in every request |
| `CascadeSimulation` | a login storm growing in steps next to a steady `POST /carts` "victim": shows whether overload of one endpoint spreads to another and how it recovers (`-DvictimRps -DloginStart -DloginStep -Dsteps -DstepSec -DbaselineSec -DrecoverySec`) |

Design choices worth knowing: an open injection model (customers do not wait for each other), think time
between steps, `exitHereIfFailed` after every step the next ones depend on, a p95 assertion **per request**
(`forAll`) so a failure names the slow endpoint, and test data prepared outside the measured load.

The HTML report is written to `target/gatling/<simulation>-<timestamp>/index.html`.
Failed requests are logged with their request, response and session; add `-DhttpLog=TRACE` to log every
request, `-DhttpLog=OFF` to log none.

## CI/CD

Pipelines run after every commit to `main` and by hand from **Build → Pipelines → Run pipeline**, where
three inputs are chosen from drop-downs:

| Input | Options | Effect |
| --- | --- | --- |
| `scope` | `api + ui`, `api`, `ui`, `perf` | which test jobs run; `perf` runs only the Gatling smoke |
| `suite` | `all`, `smoke`, `regression` | JUnit tag filter |
| `env` | `local`, `public` | own stand in every job, or smoke tests against the public demo site |

```mermaid
flowchart LR
  compile --> test-api & test-ui & perf-smoke
  test-api & test-ui --> allure-report --> pages["pages (main only)"]
```

- `test-api` and `test-ui` each start their own stand, run with their own parallelism and publish JUnit
  XML (shown in the merge request) and Allure results.
- `allure-report` merges the results of all jobs and keeps the history between runs; `pages` publishes it.
- `perf-smoke` runs one customer through the checkout on the `sprint5-performance` stand with a relaxed
  p95 threshold and exposes the Gatling report in the merge request. It guards against a broken scenario
  and gross regressions; real measurements are made on a dedicated machine.
- Secrets live in GitLab File variables (`DOTENV_FILE`, `DOTENV_PUBLIC_FILE`), never in the repository.

## Conventions

- Conventional commits (`feat:`, `fix:`, `test:`, `ci:`...), feature branches, squash merge requests.
- Every test is independent and can run alone or in parallel.
- Tests are tagged `api` / `ui` through their base classes and `@Smoke` / `@Regression` per test;
  the Karate runner also has `karate`.
- No secrets in code, config or git history: `.env` is ignored, `.env.example` lists the keys.
