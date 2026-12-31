# API automation framework: practice project

This project belongs to the free guide
["Explain Your API Automation Framework"](https://naagiautomationlabs.com/resources/api-automation-framework-interview-guide) by Naagi AutomationLabs
(https://naagiautomationlabs.com).

It has two parts:

- **The framework:** tests, specs, clients, data, auth and config.
- **A small practice API** (`localapi/LocalApi.java`). It starts inside the test run, so you need no account and no server.
  The shop, its products and its prices are made up.

## You need

- Java 17 or newer
- Maven 3.9 or newer
- Internet for the first run, because Maven downloads the libraries

## Run it

| Command | What it does |
| --- | --- |
| `mvn test` | All 24 tests |
| `mvn test -Dgroups=smoke` | The 4 most important tests |
| `mvn test -Dthreads=4` | Four tests at the same time |
| `mvn test -Ddelay=200` | The practice API answers 200 ms later |
| `mvn test -Dbug=WRONG_TOTAL` | Puts a bug into the practice API. Which test finds it? |
| `mvn test -Dgroups=experiment` | The bug table and the shared settings experiment |
| `mvn test -Dgroups=leak` | Three report filters. Look into `target/allure-results` |

Bugs to try: `WRONG_TOTAL`, `NOT_SAVED`, `TOTAL_AS_TEXT`, `MISSING_ID`, `WRONG_CONTENT_TYPE`.

## See the Allure report

With Node.js: `npx allure@3 generate target/allure-results -o allure-report`, then `npx allure@3 open allure-report`.

## Use it with your own API

1. Copy `config/qa.properties` and put your address in it.
2. Set the secret as an environment variable: `API_CLIENT_SECRET`.
3. Run `mvn test -Denv=qa`. The tests must match your own API, so change the clients, the data and the schema first.

`Jenkinsfile` and `.github/workflows/api-tests.yml` are examples. We did not run them on a server.

Tested on 31 December 2026 with Java 17.0.21, Maven 3, REST Assured 7.0.1, TestNG 7.12.0 and Allure 3.2.0.
