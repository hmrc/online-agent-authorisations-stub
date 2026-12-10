# online-agent-authorisations-stub

This stub stands in for oaa-exb, the downstream that holds agents' authorisation requests, so [online-agent-authorisations](https://github.com/hmrc/online-agent-authorisations) can run locally and in test environments.

It also holds the OAA Tampermonkey script, which signs you in to the frontend through auth-login-stub with ready-made agent profiles.

## Running the service
Before starting, you will need to have [service-manager](https://github.com/hmrc/service-manager) installed/configured

### Dependencies
All dependencies can be found in [AppDependencies.scala](project/AppDependencies.scala)

### Running locally:
Service Manager:
- Start dependent services `sm2 --start OAA_ALL`
- Stop this service `sm2 --stop ONLINE_AGENT_AUTHORISATIONS_STUB`
- Start the server locally on `port 20112` with `sbt run`

The service runs at http://localhost:20112/online-agent-authorisations-stub

The backend only calls the stub when `features.stub-oaa-exb-enabled = true` in its `application.conf`.

### Testing:
- Run unit tests: `sbt test`
- Run integration tests: `sbt it/test`
- To run all tests and coverage: `sbt clean compile coverage test it/test coverageOff coverageReport`

The build needs 100% statement coverage.

## Stub data

Responses are JSON files under [conf](conf), read from the classpath. Each endpoint has a folder, with a file per agent code and a `default` file for any agent code without one:

```
conf/resources.<endpoint>/
├── <agentCode>/<response>.json   # returned for that agent code
└── default/<response>.json       # returned for any other agent code
```

Agent codes are only used to find a file when they are letters and numbers. Anything else gets the default.

### Scenario agent codes

| Agent code | `count-agent-lists` | `get-items` |
|---|---|---|
| `AGENTCODE1` | 2 unsubmitted, 3 waiting for a code | 2 requests |
| `UNDERLIMIT` | Default data | 29 requests (under the request limit) |
| `ATLIMIT` | Default data | 30 requests (at the request limit) |
| `OVERLIMIT` | Default data | 31 requests (over the request limit) |
| Any other agent code (for example `NOREQUESTS`, or auth-login-stub's default `123456789`) | 0 and 0 | No requests |
| `INTERNALSERVERERROR` | `500 Internal Server Error` | `500 Internal Server Error` |

`get-items` returns the same file whatever `status`, `startCount` and `incCount` are sent.

To add a scenario, add a folder named after the agent code with the response files in it, and add a matching profile to the Tampermonkey script.

### Scenario client UTRs (`add-item`)

`add-item` has no files. Its response depends on the client's UTR in `knownFacts` (the value after `UTR^`, up to the next `|`), whatever the agent code. The body must include `gwAgentId` and `knownFacts`, otherwise it returns `400 Bad Request`.

| Client UTR | `add-item` |
|---|---|
| `1111111111` | `{ "authReqId": -1 }` (the agent already has a request for this client) |
| `5000000000` | `500 Internal Server Error` |
| Any other UTR, or no UTR | `{ "authReqId": 42 }` |

## Tampermonkey script

The script is at [config/tamperMonkey](app/uk/gov/hmrc/onlineagentauthorisationsstub/config/tamperMonkey).

1. Install [Tampermonkey](https://www.tampermonkey.net/) on Chrome (or Greasemonkey on Firefox).
2. Add the script as a new userscript.
3. Go to http://localhost:9949/auth-login-stub/gg-sign-in and pick a profile.

Each profile sets the affinity group, agent code, email and enrolments, and shows which page it should land on (`AC1`, `Activate`, `Unauthorised` or `Error`). The scenario agent codes above are under "Request Counts" and "Request Limit".

### SA journey outcomes

The "SA Journey Outcomes" profiles sign in as an SA agent and land on the Self Assessment UTR page, so you can see every outcome. The script only signs you in; you fill in the pages yourself. Each profile shows what to enter.

| Profile | Agent code | What to do | What you see |
|---|---|---|---|
| Request added | AGENTCODE1 | Enter UTR 1897676568 (or any UTR not below), then Add the request | Request added |
| Already requested | AGENTCODE1 | Enter UTR 1111111111, then Add the request | Already requested (AC5) |
| Add-item fails | AGENTCODE1 | Enter UTR 5000000000, then Add the request | System error (500) |
| 29 unsubmitted | UNDERLIMIT | Nothing | UTR page opens as normal |
| 30 unsubmitted | ATLIMIT | Nothing | Redirect to Maximum requests reached (AC8) |
| 31 unsubmitted | OVERLIMIT | Nothing | Redirect to Maximum requests reached (AC8) |
| Request count fails | INTERNALSERVERERROR | Nothing | System error (500) |

AC5 and AC8 aren't built yet, so those redirects currently end on a 404.

A profile can set `landing` (the path to land on after sign in) and `enter` (a line telling the tester what to type).

When you change the script, bump the version on line 5 and in `scriptVersion` so Tampermonkey picks up the update.

## Adding a new endpoint

1. Add the request model to `models/requests`, with a `Json.format`.
2. Add a controller action that validates the body and returns the stub data. Use the same path as oaa-exb.
3. Add the route to [app.routes](conf/app.routes) and the controller to the `controllers` block in [application.conf](conf/application.conf).
4. Add the stub data under `conf/resources.<endpoint>/`, including a `default` file.
5. Add tests for every scenario.

### License

This code is open source software licensed under the [Apache 2.0 License](http://www.apache.org/licenses/LICENSE-2.0.html).
