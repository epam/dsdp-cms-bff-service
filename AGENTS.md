# AGENTS.md — cms-bff-service

> Global code style, Javadoc rules, environment config policy, and Git conventions
> are defined in the Global CLAUDE.md. This file covers only what
> is specific to this service.

## Build & Test Commands

```shell
# Full build: compile + unit tests
mvn verify

# Build without tests
mvn package -DskipTests

# Unit tests only
mvn test

# Run a single test class
mvn test -Dtest=ProxyControllerTest

# Run a single test method
mvn test -Dtest=CmsProxyServiceTest#shouldCacheSuccessfulResponse

# Run the application + mock CMS locally (Wiremock stub, see mock-cms/mappings/*.json)
docker compose up --build
```

## Architecture

Single-module Spring Boot **4.1.x** application (Java **21**), packaged as a runnable jar
(artifact id `bff-oss`). It is a prototype BFF: a thin **caching proxy** in front of a CMS (Strapi in the
deployment, but the code is CMS-agnostic). It forwards read-only requests over HTTP and relays
the **raw bytes** back (no DTO mapping, no Jackson usage). Successful responses are cached
in-memory (Caffeine). A background scheduler independently warms Kong's proxy-cache.

Two independent request paths:

```
# Live proxy (per user request)
ProxyController → CmsProxyService → (java.net.http.HttpClient) → CMS
                                  ↳ @Cacheable("cms-response-cache")

# Scheduled Kong cache warmup (@Scheduled, disabled by default)
CacheWarmupScheduler → (java.net.http.HttpClient) → Kong (/cms/api/api/*)
```

### Package structure

```
com.epam.digital.data.platform.bff
├── BffApplication                 # @SpringBootApplication + @ConfigurationPropertiesScan
│                                   #   + @EnableCaching + @EnableScheduling
├── config/
│   ├── CmsProperties               # record @ConfigurationProperties("cms") — upstream base URL
│   ├── HttpClientProperties        # record @ConfigurationProperties("http.client")
│   ├── HttpClientConfig            # Builds the java.net.http.HttpClient bean
│   ├── CacheWarmupProperties       # record @ConfigurationProperties("cache-warmup")
│   └── WebConfig                   # WebMvcConfigurer — registers the liveness interceptor
├── controller/
│   └── ProxyController             # GET /api/** — forwards to the CMS, appends locale param
├── exception/
│   └── NonCacheableCmsResponseException  # carries a non-200 ResponseEntity past @Cacheable
└── service/
    ├── CmsProxyService             # Low-level HTTP forwarding, header copy, caching
    └── CacheWarmupScheduler        # @Scheduled Kong proxy-cache warmup, per endpoint × language
```

### Key patterns

- **HTTP proxying** uses the JDK `java.net.http.HttpClient` (not `RestTemplate`/`WebClient`).
  The client bean is defined in `HttpClientConfig`; timeouts come from `HttpClientProperties`.
  Responses are relayed as `ResponseEntity<byte[]>` — the service does **not** parse JSON.
- **Caching**: `CmsProxyService.forwardRequest` is `@Cacheable("cms-response-cache", key="#pathWithQuery", sync=true)`.
  Only HTTP 200 responses are cached — non-200 responses are thrown as
  `NonCacheableCmsResponseException` (so `@Cacheable` never stores them) and unwrapped back into
  a `ResponseEntity` by `ProxyController`. Cache is Caffeine (`spring-boot-starter-cache` +
  `caffeine`); tune via `spring.cache.caffeine.spec`.
- **ddm starters** provide cross-cutting behavior: `ddm-starter-error-handler`
  (`RestSystemException`/`SystemErrorDto`), `ddm-starter-actuator` (`LivenessStateHandler` wired
  via `WebConfig`'s interceptor), `ddm-starter-security`, and `ddm-starter-logger`. These use the
  `1.0.0-SNAPSHOT` line. **Do not modify or upgrade the ddm dependencies from this repo** — they
  are versioned and released independently by other teams.
- **Config properties as records**: all `@ConfigurationProperties` types are Java records,
  discovered via `@ConfigurationPropertiesScan` on `BffApplication` — there is no
  `@EnableConfigurationProperties` list to keep in sync.
- **Cache warmup is opt-in**: `CacheWarmupScheduler` is gated by
  `@ConditionalOnProperty(prefix = "cache-warmup", name = "enabled")` and disabled by default in
  `application.yaml`; it is turned on per-environment via the Helm values/configmap override.

## Dockerfile & Container

The base image (`amazoncorretto:*-al2023-headless`) ships **without `shadow-utils`**, so
`groupadd`/`useradd` are not available out of the box — the Dockerfile installs `shadow-utils`,
creates the non-root user, then removes the package again before cleaning the dnf cache. Keep
this install/remove pair when touching the Dockerfile; dropping the install step reintroduces a
`groupadd: command not found` build failure.

```shell
# Build the image
docker build -t cms-bff-service .

# Build + run with the mock CMS (Wiremock)
docker compose up --build
```

## Configuration Properties

Configured via `src/main/resources/application.yaml` (deployment overrides are templated in
`deploy-templates/templates/configmap.yaml`):

```yaml
cms:
  base-url: http://cms:1337           # Target CMS base URL

http:
  client:
    connect-timeout: 5s                # HttpClient connect timeout (Duration)
    request-timeout: 30s               # per-request timeout (Duration)
    connection-pool-size: 128         # jdk.httpclient.connectionPoolSize
    keep-alive-timeout: 20s           # jdk.httpclient.keepalive.timeout

spring:
  cache:
    cache-names: cms-response-cache
    caffeine:
      spec: maximumSize=1000,expireAfterWrite=300s
    type: caffeine

cache-warmup:
  enabled: false
  interval-ms: 60500
  base-url: http://example.com        # Kong base URL warmed by the scheduler
  supported-languages: [az, en]
  endpoints: [ ... ]                  # plain or URL-encoded CMS paths

platform:
  security:
    enabled: false                    # ddm-starter-security toggle
```

> **Never** add default values for environment-specific properties in production code.
> Use `${ENV_VAR}` without a `:default` fallback. Secrets are passed as environment variables.

## Code Style

### Language & toolchain
- Java 21, Spring Boot 4.1.x
- **Lombok is used** — prefer `@RequiredArgsConstructor` and `@Slf4j` over hand-written
  constructors and loggers
- Use `var` for local variables where the type is obvious from context

### Dependency injection
- **Constructor injection only** — never `@Autowired` field injection
- Prefer `@RequiredArgsConstructor` on `final` fields; write an explicit constructor only when
  the bean is wired by interface type

### Logging
- Use Lombok `@Slf4j`, then log through `log` (lowercase)
- Do not declare loggers manually unless the class cannot use Lombok

### Imports & naming
- **Never** use fully qualified class names inline — always add an import
- Classes: `PascalCase`; methods/variables: `camelCase`; constants: `UPPER_SNAKE_CASE`; packages: `lowercase`
- Group related string constants as `private static final` fields at the top of the class

### Formatting
- Max line length: 120 characters
- Indentation: 2 spaces (no tabs)
- Follow the Google Java Style Guide

### Javadoc
- Add Javadoc (`/** */`) to public classes and public/package-private methods where behavior
  is non-trivial
- Include `@param`, `@return`, `@throws` tags where applicable; use `{@link}`/`{@code}` for references
- Use `//` only for short clarifying comments inside method bodies

### Copyright header
Every new file must carry the Apache 2.0 license header:
```java
/*
 * Copyright 2026 EPAM Systems.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */
```

## Testing Conventions

- **Location**: `src/test/java/` — mirrors the main source package structure
- **Naming**: `*Test.java` for unit/web tests; methods use descriptive `shouldXxx` names
- **Framework**: JUnit 5 + Spring Test + Mockito
- **Upstream stubbing**: tests run against a real HTTP stub via Wiremock
  (`WireMockExtension`, `@RegisterExtension`), not mocked `HttpClient` calls — see
  `CmsProxyServiceTest`, `ProxyControllerTest`, `CacheWarmupSchedulerTest`
- **Context**: web-layer tests use `@SpringBootTest` + `@AutoConfigureMockMvc` with `MockMvc`,
  run under `@ActiveProfiles("test")`
- **Assertions**: AssertJ (`assertThat(...)`) for values; `MockMvc` matchers
  (`status()`, `content()`) for web responses
- **Property overrides**: use `application-test.yaml` rather than editing production config
- **Coverage gate**: `jacoco-maven-plugin`'s `check` goal binds to the `verify` phase and
  enforces 80% line coverage (`BUNDLE`/`LINE` rule) on `mvn verify`, excluding `BffApplication`
  from the local gate only — it still appears in the report Sonar consumes

## Git Conventions

- Commit message format: `[TICKET-ID] Short description` (imperative, under 72 chars)
- Run `mvn verify` before committing
- Never create git worktrees
