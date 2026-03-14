# Service-Cloud Test Automation Framework

A Java + Selenium + TestNG automation framework designed for Salesforce-style web apps with parallel execution, data-driven testing, reporting, and resilient wait utilities.

## 1) Framework Overview

This framework is built around a clean separation of concerns:

- **Tests** describe business validation scenarios.
- **Pages** represent UI screens and expose reusable actions.
- **SmartElement** centralizes robust element interactions.
- **WaitUtils** provides page-level and element-level synchronization.
- **Data providers** support DB-driven and Excel-driven test inputs.
- **Listeners** provide retries, base64 screenshots, and Extent reporting.
- **ConfigReader** supports environment layering and runtime overrides.

The design supports both local browser execution and Selenium Grid remote execution.

## 2) Project Structure

```text
Service-Cloud/
  pom.xml
  testng.xml
  src/
    main/java/com/servicecloud/framework/
      annotations/
        DbData.java
        ExcelData.java
      config/
        ConfigReader.java
      core/
        SmartElement.java
      data/
        SQLiteManager.java
        TestData.java
        TestDataFactory.java
      driver/
        DriverFactory.java
      listeners/
        AnnotationTransformer.java
        RetryAnalyzer.java
        TestListener.java
      pages/
        BasePage.java
        SalesforceLoginPage.java
      reporting/
        ExtentManager.java
        Log.java
      utils/
        DatabaseSeederUtility.java
        ExcelUtils.java
        ScreenshotUtils.java
        WaitUtils.java
    test/java/com/servicecloud/tests/
      BaseTest.java
      SalesforceLoginTest.java
    test/resources/
      config.properties
      qa.properties
      uat.properties
      logback.xml
```

## 3) Tech Stack

- **Language**: Java 17
- **Build**: Maven Wrapper (`mvnw`)
- **Test framework**: TestNG
- **Browser automation**: Selenium WebDriver 4
- **Reporting**: ExtentReports
- **Logging**: SLF4J + Logback
- **Data sources**: SQLite + Excel (Apache POI)
- **Execution modes**: Local and Remote (Selenium Grid)

## 4) Core Features Implemented

### Driver and Execution

- Thread-safe driver lifecycle using `ThreadLocal<WebDriver>` in `DriverFactory`.
- Local and remote browser support (`execution.mode=local|remote`).
- Headless support for local and remote runs.
- Notification disabling for Chrome/Firefox/Edge.

### Page Object + Element Layer

- `BasePage` provides shared page-level behavior.
- `SmartElement` wraps common interaction methods:
  - `click()` with stale/intercepted retry handling
  - `type()/clearAndType()/append()`
  - state checks (`isVisible`, `isEnabled`, `isSelected`, `isPresent`)
  - toggle helpers (`check`, `uncheck`, `setChecked`)
- Supports regular DOM and shadow DOM locator paths.

### Wait Strategy

- `WaitUtils.waitForPageLoad()` for DOM readiness.
- `WaitUtils.waitForSalesforceLightning()` for Aura/XHR stabilization.
- Aura wait can be toggled via `wait.salesforce.enabled`.
- Targeted waits for visibility/clickability and shadow elements.
- `waitUntilVisibleWithRefresh(...)` for eventual consistency scenarios (poll + refresh).

### Data-Driven Testing

- `@DbData` + `dbReader` for dynamic SQLite-backed data providers.
- `@ExcelData` + `excelReader` for Excel-backed data providers.
- Safe fallback/error handling for missing annotations/configuration.

### Reliability and Reporting

- Global listener registration in `testng.xml`.
- `RetryAnalyzer` applied via `AnnotationTransformer`.
- `TestListener` captures pass/fail/skip events and screenshots.
- Extent reporting with thread-safe per-test logging.

## 5) Configuration Model

Configuration is loaded from:

1. `config.properties` (base)
2. `{env}.properties` (e.g., `qa.properties`, `uat.properties`)
3. JVM system properties override all file values

Example runtime override:

```bash
./mvnw test -Denv=uat -Dbrowser=firefox -Dheadless=true
```

Important keys:

- `execution.mode`
- `browser`
- `headless`
- `grid.url`
- `env`
- `timeout.seconds`
- `retry.count`
- `wait.salesforce.enabled`
- `eventual.wait.timeout.seconds`
- `eventual.wait.poll.seconds`
- `report.branding.title`
- `report.branding.name`

## 6) Execution Flow

### High-level flow

1. TestNG starts suite from `testng.xml`.
2. Listeners are initialized (`TestListener`, `AnnotationTransformer`).
3. `@BeforeMethod` in `BaseTest`:
   - initializes driver
   - navigates to app URL and applies page stabilization wait
4. Test method executes:
   - page methods call `$(locator)` from `BasePage`
   - `SmartElement` performs robust interaction with waits/retries
5. Data providers (`dbReader`/`excelReader`) feed test inputs when configured.
6. On result:
   - listener logs outcome
   - attaches base64 screenshot media for failed/skipped tests
   - Extent test context is cleaned for thread safety
7. `@AfterMethod` quits driver and clears thread-local state.
8. Suite finish flushes Extent report.

## 7) Example Test Flow (Current)

`SalesforceLoginTest`:

- fetches credentials from SQLite using `@DbData`
- opens login page (from `BaseTest` setup)
- enters username/password and clicks Login
- validates resulting page title

## 8) Run Commands

### Compile

```bash
./mvnw -q -DskipTests compile
```

### Run full suite (`testng.xml`)

Windows:

```bat
mvnw.cmd test
```

### Run a different TestNG suite file

Use Surefire suite override at runtime:

Windows:

```bat
mvnw.cmd test -Dsurefire.suiteXmlFiles=testng-partner-a-smoke.xml
```

You can pass a comma-separated list to run multiple suites in one command:

```bat
mvnw.cmd test -Dsurefire.suiteXmlFiles=testng-smoke.xml,testng-regression.xml
```

### Run a suite file with additional runtime parameters (example: `env`)

```bat
mvnw.cmd test -Dsurefire.suiteXmlFiles=testng-partner-a-smoke.xml -Denv=uat -Dbrowser=chrome -Dheadless=true
```

This keeps suite selection in TestNG XML and environment/browser behavior in properties.

### Run specific test class

```bat
mvnw.cmd -Dtest=SalesforceLoginTest test
```

### Run remote grid mode

```bat
mvnw.cmd test -Dexecution.mode=remote -Dgrid.url=http://localhost:4444/wd/hub
```

## 9) Reports and Logs

- Extent HTML report: `reports/AutomationReport.html`
- Extent JSON report: `reports/AutomationReport.json` (for external consumers)
- Console/file logs via Logback (`logback.xml`)

Screenshot behavior:

- Screenshots are embedded as base64 thumbnails with a clickable text link.
- Capture/attach is performed for failed and skipped tests.
- No screenshot image files are required for report viewing.


## 10) Notes and Best Practices

- Keep page classes business-focused; put resilient interaction logic in `SmartElement`.
- Use `WaitUtils.waitUntilVisibleWithRefresh(...)` for delayed backend-to-UI propagation cases.
- Prefer data providers for scalable test coverage.
- Use runtime property overrides in CI rather than hardcoding environment values.

