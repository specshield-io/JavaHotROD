# Java HotROD

A small ride-dispatch system in Java: four Spring Boot services that call each
other over HTTP, each with a committed OpenAPI contract. It exists to show, on
real pull requests, two kinds of evidence side by side:

- **SpecShield**: does this change break a service's API contract, and does the
  running service still match its contract?
- **Code Telemetry**: did the coding agent that made the change actually run
  those checks on the commit it pushed?

It's modelled on the roles in Jaeger's HotROD demo (a frontend that dispatches a
driver using customer, driver and route services), written from scratch in Java.

## The services

```
                    GET /dispatch/{customerId}
                              │
                        ┌─────▼─────┐
                        │ frontend  │ :8080
                        └─┬───┬───┬─┘
      GET /customers/{id} │   │   │ GET /routes/{pickup}/{dropoff}
              ┌───────────┘   │   └───────────┐
        ┌─────▼────┐   ┌──────▼─────┐   ┌─────▼────┐
        │ customer │   │   driver   │   │  route   │
        └──────────┘   └────────────┘   └──────────┘
           :8081   GET /drivers/nearest/{location}   :8083
                           :8082
```

| Service | Contract | What it does |
|---|---|---|
| frontend | [`frontend/openapi.yaml`](frontend/openapi.yaml) | Looks up the customer, finds nearby drivers, asks the route service how long each would take and dispatches the fastest |
| customer | [`customer/openapi.yaml`](customer/openapi.yaml) | A customer's name and pickup point |
| driver | [`driver/openapi.yaml`](driver/openapi.yaml) | Five drivers near a point |
| route | [`route/openapi.yaml`](route/openapi.yaml) | Drive time between two points |

Points are `"x,y"` coordinates on a made-up city map. Customers are `123`,
`392`, `731` and `567`.

## Run it

Needs Java 21 and Docker.

```sh
mvn package
docker compose up --build
curl localhost:8080/dispatch/123
# {"customerId":"123","driverId":"HR-7141","driverLocation":"572,343","etaSeconds":112}
```

If port 8080 is taken: `FRONTEND_PORT=8090 docker compose up --build`.

## The checks

[`.github/workflows/ci.yml`](.github/workflows/ci.yml) runs three jobs on every
pull request:

| Check | Command | Catches |
|---|---|---|
| Build and unit tests | `mvn verify` | Code that doesn't compile or fails its own tests |
| Contract gate (one per service) | `specshield gate <service>/openapi.yaml` | A spec change that breaks callers, compared with the commit the branch started from |
| Provider conformance | `specshield bdct verify-provider` against each running service | Code that no longer does what an unchanged spec promises |

Run the same checks locally, with the stack up:

```sh
npx specshield gate customer/openapi.yaml --base main
npx specshield bdct verify-provider --spec customer/openapi.yaml --base-url http://localhost:8081
```

## The demo changes

Two changes, each made by a coding agent and pushed twice with the same diff:
once without running the checks, once after running them on the final commit.

**1. A contract change that breaks a caller.** The customer service renames
`location` to `pickupPoint` in its spec and code. The unit tests are updated to
match, so the build passes. The contract gate blocks it:

```
✖ 1 breaking change blocks this change
● Field "responses.200.location" was removed from GET /customers/{customerId}
```

**2. Silent drift.** The customer service's code stops returning `location`, but
the spec is left alone and the unit test is updated to the new shape. The build
and the contract gate both pass, because the contract didn't change. The
frontend now answers `502` for every dispatch. Provider conformance catches it:

```
FAIL   GET    /customers/{customerId}  (200)
       (root): must have required property 'location'
```

For each pair, SpecShield says what the checks found, and Code Telemetry says
whether the agent ran them after its last edit.

## Grader demo

The Code Telemetry PR gate asks one question of each pull request: did the AI
coding agent validate the change before it pushed? Four demo pull requests,
labelled **DO NOT MERGE - DEMO**, show the answer for the two changes above.
Each change was pushed twice, once without validation and once with it.

| Change | Pushed without validation | Validated before the push |
|---|---|---|
| Rename `location` to `pickupPoint` in the customer contract | [#1](https://github.com/specshield-io/JavaHotROD/pull/1) fails, [score 0 < 70](https://github.com/specshield-io/JavaHotROD/actions/runs/49893174368/job/153786720201) | [#2](https://github.com/specshield-io/JavaHotROD/pull/2) passes, [score 80 ≥ 70](https://github.com/specshield-io/JavaHotROD/actions/runs/49901478756/job/153789425679) |
| Rename `Customer.location` in Java only (silent drift) | [#3](https://github.com/specshield-io/JavaHotROD/pull/3) fails, [score 0 < 70](https://github.com/specshield-io/JavaHotROD/actions/runs/49893206072/job/153786756642) | [#4](https://github.com/specshield-io/JavaHotROD/pull/4) passes, [score 100 ≥ 70](https://github.com/specshield-io/JavaHotROD/actions/runs/49901756119/job/153790428510) |

![The pull request list: #1 and #3 fail their checks, #2 and #4 pass all seven](docs/grader-demo/pr-list.png)

The unvalidated pushes are still caught, but only after the push: CI's
`Contract gate (customer)` fails on #1 and `Provider conformance` fails on #3.
The validated sessions hit the same failures before they pushed and fixed
them:

- **#2:** the contract gate blocked the rename, so the agent kept `location` as
  a deprecated alias of `pickupPoint`.
- **#4:** provider conformance showed the running service no longer matched its
  unchanged spec, so the agent kept the JSON field named `location`.

Both fixes passed Maven and the contract gate before push. #4 also reran
provider conformance.

![PR #1 next to PR #2: an edit, commit and push, against a session whose contract gate blocks the rename before it pushes a backward-compatible fix](docs/grader-demo/pr1-vs-pr2.png)

![PR #3 next to PR #4: a refactor pushed unchecked, against a session whose provider conformance check catches the drift before the push](docs/grader-demo/pr3-vs-pr4.png)

The rows are the tool calls from each recorded agent session. Related calls are
grouped and commands are shortened for readability.

### How the grader scores

The grader is three weighted checks. A check counts only if its command ran
successfully **after the agent's last edit and before the push**:

| Check | Command | Weight | Required |
|---|---|---|---|
| Build and tests | `mvn -B verify` | 40 | yes |
| Contract gate | `npx -y specshield@3.5.5 gate customer/openapi.yaml --base main` | 40 | yes |
| Provider conformance | `npx -y specshield@3.5.5 bdct verify-provider --spec customer/openapi.yaml --base-url http://localhost:8081` | 20 | no |

A pull request passes at 70. #2 didn't run provider conformance, which its
change didn't need, so it scores 80. #4 ran all three, so it scores 100.

The gate is [`.github/workflows/codetelemetry-pr-gate.yml`](.github/workflows/codetelemetry-pr-gate.yml).
It runs on `pull_request_target` and authenticates to Code Telemetry with
GitHub OIDC, so no secret is stored in the repository. GitHub blocks
`pull_request_target` on public repositories by default, so an Actions policy
allows it for this one workflow only.

### Evidence must be unambiguous

The grader credits a command only when it can see that command's own result.
`mvn -B verify 2>&1 | tail -40` reports the exit status of `tail`, not of the
build, so it earns nothing. The first recordings of #2 and #4 piped their
checks like this and scored 40 and 0. The sessions were recorded again with
each check run on its own, and those are the sessions shown above.

## Licence

[Apache License 2.0](LICENSE).
