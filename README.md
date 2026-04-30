# Spring Integration File Transfer Demo

This project demonstrates a standalone Spring Boot (Java 21+) file transfer pipeline with two equivalent configuration styles:

- Java DSL profile: `dsl`
- XML profile: `xml`

Both pipelines do the following:

1. Poll files from a source directory with a `file:inbound-channel-adapter` equivalent.
2. Apply a transformer that sets a timestamp-based ISO filename (`renamedFilename` header).
3. Use a content enricher to add metadata headers:
   - `originalFilename`
   - `fileSize`
   - `ingestionTimestamp`
4. Use a header enricher to add routing headers:
   - `routeExtension`
   - `routeKey`
5. Log a structured audit record.
6. Route messages extension-first (`txt` first), then by size threshold, then default.
7. Write files with `file:outbound-gateway` behavior into target directories.

## Configuration

`src/main/resources/application.properties`

```properties
spring.profiles.active=dsl
app.file-transfer.source-dir=./runtime/input
app.file-transfer.target-txt-dir=./runtime/output/txt
app.file-transfer.target-large-dir=./runtime/output/large
app.file-transfer.target-other-dir=./runtime/output/other
app.file-transfer.poller-fixed-delay-ms=1000
app.file-transfer.large-file-threshold-bytes=1048576
app.file-transfer.timestamp-pattern=yyyy-MM-dd'T'HH-mm-ss.SSSX
```

## Run

```powershell
cd C:\work\project\demo\demo
.\mvnw.cmd spring-boot:run
```

To run XML version:

```powershell
cd C:\work\project\demo\demo
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=xml"
```

## Test

```powershell
cd C:\work\project\demo\demo
.\mvnw.cmd test
```

## Sample Data

Generate one file for each routing path (`TXT`, `OTHER`, `LARGE`):

```powershell
cd C:\work\project\demo\demo
.\scripts\load-sample-data.ps1
```

After starting the app, files move from `runtime/input` to:

- `runtime/output/txt`
- `runtime/output/other`
- `runtime/output/large`

Run a full smoke check (starts app, waits for all routes, prints summary):

```powershell
cd C:\work\project\demo\demo
.\scripts\run-transfer-smoke.ps1
```

## XML to Java DSL Migration Strategy

1. **Inventory channels and endpoint graph**
   - XML channels map directly to named DSL channels (`DirectChannel` beans).
   - Preserve endpoint order: inbound -> transformer -> enricher -> header-enricher -> audit -> router -> outbound gateways.

2. **Map endpoint types one-by-one**
   - `<file:inbound-channel-adapter>` -> `IntegrationFlow.from(Files.inboundAdapter(...), poller)`
   - `<transformer ...>` -> `.transform(...)`
   - `<enricher ...>` -> `.enrich(...)`
   - `<header-enricher ...>` -> `.enrichHeaders(...)`
   - `<router ...>` -> `.route(...)`
   - `<file:outbound-gateway ...>` -> `Files.outboundGateway(...)` (gateway) or `Files.outboundAdapter(...)` (one-way adapter) in Java DSL.

3. **Preserve expression behavior**
   - Move XML SpEL expressions into DSL `headerExpression` / lambda functions.
   - Keep header names unchanged so downstream endpoints remain compatible.

4. **Keep profile-based rollout**
   - Run both variants in separate profiles (`xml`, `dsl`) while keeping common properties and helper beans.
   - This allows diff-based validation before full migration.

5. **Parity verification checklist**
   - Same source file arrives in same target bucket.
   - Renamed filename format stays ISO timestamp + original name.
   - Metadata and routing headers are present and populated.
   - Audit entry fields match expected values.

## Key Behavioral Differences to Watch

- XML uses explicit bean graph and channel wiring; DSL expresses the same graph in fluent Java.
- Error handling defaults can vary if one variant accidentally introduces different channel types; keep channel names and types aligned.
- Expression language type coercion can differ if converted from SpEL to Java lambdas; validate route decisions and header formats with tests.

