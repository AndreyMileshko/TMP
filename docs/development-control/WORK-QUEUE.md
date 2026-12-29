# TMP Work Queue

## ???????

- ??????? ??????????? ?????? ????.
- ???????????? `IN_PROGRESS` ????? ???? ?????? ???? ??????.
- ????? ?????? ???????? Stage Cursor ????????? ?? ????????? Stage Manifest ? ???????????? ????????????.
- ?????? ???????? Stage ?? ????? ???????? READY ?? ???????? ??????????? Stage.
- ?????? ?????? ?????? ???????????? ?????? ?? `templates/TASK-TEMPLATE.md`.

---

# Control Initialization

## CONTROL-001 ? Validate development sources

**Status:** DONE
**Stage:** Control
**Goal:** ????????? ??????? ? ?????????????????? ???????????? ?????????? ??????? ????? ?????????? ?????? ??????? Stage 0.
**Required documents:** Constitution, ADR, Architecture Overview, Database Specification, Development Guide, Code Quality Standards, Master Implementation Plan, Cursor AI Guide.
**Allowed code scope:** none.
**Acceptance criteria:** ??????????? ?????? ????????? ??????????; ????????????? ??? ????????????? ????????? ????????????? ??? blockers; `CONTEXT-MAP.md` ??????????????.
**Verification:** ?????? ?????? ????? ? ???????? ??????????.
**Next on success:** CONTROL-002.

## CONTROL-002 ? Build Stage 0 task queue

**Status:** DONE
**Stage:** Control
**Goal:** ??????????????? Stage 0 ? ??????? ?????????? ?????? ?? ????????? ??????????? ? Master Implementation Plan.
**Required documents:** Stage 0 Manifest ? ?????????, ?????????????? CONTROL-001.
**Allowed code scope:** none.
**Acceptance criteria:** ??? ?????? Stage 0 ????? Scope, ????????, ????????, ???????? ? ???????????; ?????? ?????? Stage 0 ???????? READY.
**Verification:** ???????? ???????????? task-size rules ? Stage 0 exit criteria.
**Next on success:** ?????? READY-?????? Stage 0.

---

# Stage 0 ? Development Foundation

## STAGE0-001 ? Bootstrap repository reactor and parent pom

**Status:** DONE
**Stage:** 0
**Depends on:** CONTROL-002
**Module:** root reactor

### Goal

??????? ??????????? Maven reactor ? ???????????? pom ? ?????????? ?????????? ??????? ??? ??????-??????.

### Required documents

- `Master-Implementation-Plan.md` (stage order and start rules);
- `STAGE-0-DEVELOPMENT-FOUNDATION.md` (planning domains 1-3);
- `Development-Guide.md` (task scope limits);
- `Code Quality Standards.md` (project structure and naming).

### Required code context

- ???????? `pom.xml` ? ????????? ?????? ? ???????????.

### Allowed code scope

- `pom.xml`;
- `*/pom.xml` ? ????? ??????????? ??????? Stage 0;
- ????? Maven wrapper ??? ????????????? ?????????????.

### Forbidden

- ??????-?????? ? ?????????? ??????;
- implementation Java-??????? ??? ???????????? bootstrap.

### Implementation requirements

- ?????????? parent pom ? ??????? properties;
- ???????? reactor modules ??? Stage 0 foundation;
- ????????????? Java/Maven baseline.

### Acceptance criteria

- [ ] `mvn -q -DskipTests validate` ???????? ?? ?????? ???????;
- [ ] ??????? ???????? ??? ?????? Stage 0 ??????;
- [ ] ??? ???????? ????????????????.

### Required tests

- smoke validate ?????? reactor.

### Verification commands

```bash
mvn -q -DskipTests validate
```

### Documentation updates

- WORK-QUEUE;
- STATUS;
- IMPLEMENTATION-LOG;
- VERIFICATION-LOG.

## STAGE0-002 ? Configure dependency and plugin management baseline

**Status:** DONE
**Stage:** 0
**Depends on:** STAGE0-001
**Module:** root reactor

### Goal

?????????????? ?????? ???????????? ? ???????? ??? Stage 0.

### Required documents

- `STAGE-0-DEVELOPMENT-FOUNDATION.md` (domain 3);
- `Code Quality Standards.md` (dependency hygiene);
- `Development-Guide.md` (DoR/DoD checks).

### Required code context

- root `pom.xml`;
- module `pom.xml`, ????????? ? STAGE0-001.

### Allowed code scope

- root `pom.xml`;
- `.mvn/**` ??? ?????????????.

### Forbidden

- ?????????? ?????????????? runtime-????????????.

### Implementation requirements

- ??????? ?????? ? `dependencyManagement` ? `pluginManagement`;
- ?????????? ???????????? build plugins ??? quality gates.

### Acceptance criteria

- [ ] ??? module poms ?????????? ?????????? ???????? ?? parent;
- [ ] `mvn -q -DskipTests help:effective-pom` ???????? ??? ????????? ??????.

### Required tests

- effective-pom smoke check.

### Verification commands

```bash
mvn -q -DskipTests help:effective-pom
```

### Documentation updates

- WORK-QUEUE;
- STATUS;
- IMPLEMENTATION-LOG;
- VERIFICATION-LOG.

## STAGE0-003 ? Wire formatting and static analysis gates

**Status:** DONE
**Stage:** 0
**Depends on:** STAGE0-002
**Module:** build quality

### Goal

?????????? ?????????????? ? ??????????? ?????? ? `mvn verify`.

### Required documents

- `Code Quality Standards.md` (format, warnings, quality);
- `STAGE-0-DEVELOPMENT-FOUNDATION.md` (domain 4).

### Required code context

- build plugin config ? root `pom.xml`.

### Allowed code scope

- root `pom.xml`;
- ??????? quality tools ? ????? ???????.

### Forbidden

- ?????????? ???????? ???? ??????????? ??????.

### Implementation requirements

- ???????? formatter/checkstyle/spotbugs (???????????? ?????);
- ????????? ???????? ? lifecycle verify.

### Acceptance criteria

- [ ] `mvn -q verify -DskipTests` ????????? quality gates;
- [ ] ????????? ???? fail.

### Required tests

- verify gate execution.

### Verification commands

```bash
mvn -q verify -DskipTests
```

### Documentation updates

- WORK-QUEUE;
- STATUS;
- IMPLEMENTATION-LOG;
- VERIFICATION-LOG.

## STAGE0-004 ? Establish test baseline and test module conventions

**Status:** DONE
**Stage:** 0
**Depends on:** STAGE0-002
**Module:** test baseline

### Goal

??????????? ?????? baseline ??? unit/integration ?????? ??? ??????-??????.

### Required documents

- `STAGE-0-DEVELOPMENT-FOUNDATION.md` (domain 5);
- `Database-Specification.md` (test DB constraints);
- `Code Quality Standards.md` (test rules).

### Required code context

- root ? module pom test dependencies.

### Allowed code scope

- root `pom.xml`;
- test source roots ? foundation ???????.

### Forbidden

- ???????? ???????? ?????? ? ??????-??????????.

### Implementation requirements

- ????????????????? JUnit 5 baseline;
- ????????? surefire/failsafe ??????????.

### Acceptance criteria

- [ ] `mvn -q test` ??????? ????????? ??????? test suites;
- [ ] ???? ?????? smoke test ??? bootstrap.

### Required tests

- ??????? unit smoke test.

### Verification commands

```bash
mvn -q test
```

### Documentation updates

- WORK-QUEUE;
- STATUS;
- IMPLEMENTATION-LOG;
- VERIFICATION-LOG.

## STAGE0-005 ? Create Spring composition root skeleton

**Status:** DONE
**Stage:** 0
**Depends on:** STAGE0-001
**Module:** app-bootstrap

### Goal

??????? ?????? composition root ??? Spring ??? ???????? ??????.

### Required documents

- `TMP-004-Architecture-Overview.md` (Platform Core boundaries);
- `STAGE-0-DEVELOPMENT-FOUNDATION.md` (domain 6).

### Required code context

- bootstrap module structure ? entry-point package.

### Allowed code scope

- bootstrap module Java classes;
- `application*.yml`.

### Forbidden

- ??????-??????? ? use case logic.

### Implementation requirements

- ???????? Spring bootstrapping configuration;
- ?????????? ??????????? ???????????????? beans.

### Acceptance criteria

- [ ] Spring context ???????? ? smoke test;
- [ ] ??????????? ??????-??????????.

### Required tests

- Spring context load test.

### Verification commands

```bash
mvn -q -pl :app-bootstrap test
```

### Documentation updates

- WORK-QUEUE;
- STATUS;
- IMPLEMENTATION-LOG;
- VERIFICATION-LOG.

## STAGE0-006 ? Implement JavaFX empty shell bootstrap

**Status:** DONE
**Stage:** 0
**Depends on:** STAGE0-005
**Module:** ui-shell

### Goal

????????? ?????? JavaFX ???? ? ?????????? lifecycle ?????? ?? Spring.

### Required documents

- `TMP-004-Architecture-Overview.md` (Desktop Application layer);
- `STAGE-0-DEVELOPMENT-FOUNDATION.md` (domain 7).

### Required code context

- bootstrap entry point;
- JavaFX launcher classes.

### Allowed code scope

- `ui-shell` module;
- startup classes ? app module.

### Forbidden

- ????? ??????-??????.

### Implementation requirements

- ????????????? JavaFX startup;
- ?????????? ?????? ??????? shell.

### Acceptance criteria

- [ ] ?????????? ????????? ?????? ????;
- [ ] lifecycle shutdown ??????????.

### Required tests

- UI bootstrap smoke test/manual run.

### Verification commands

```bash
mvn -q -pl :ui-shell test
```

### Documentation updates

- WORK-QUEUE;
- STATUS;
- IMPLEMENTATION-LOG;
- VERIFICATION-LOG.

## STAGE0-007 ? Configure PostgreSQL connectivity profiles

**Status:** DONE
**Stage:** 0
**Depends on:** STAGE0-005
**Module:** infra-db

### Goal

??????????? ??????? ? ??????? ???????????? ??????????? PostgreSQL.

### Required documents

- `Database-Specification.md` (storage architecture and constraints);
- `STAGE-0-DEVELOPMENT-FOUNDATION.md` (domain 8).

### Required code context

- `application*.yml`;
- datasource wiring.

### Allowed code scope

- infra-db module;
- ???????????????? ?????.

### Forbidden

- ???????? ??????-?????? ? ???????? ?????????.

### Implementation requirements

- ???????? dev/test ??????? ??;
- ?????????? datasource properties.

### Acceptance criteria

- [ ] ?????????? ????????? datasource ? ???????? ?????????;
- [ ] profile override ????????.

### Required tests

- datasource configuration test.

### Verification commands

```bash
mvn -q -pl :infra-db test
```

### Documentation updates

- WORK-QUEUE;
- STATUS;
- IMPLEMENTATION-LOG;
- VERIFICATION-LOG.

## STAGE0-008 ? Add Flyway baseline migration flow

**Status:** DONE
**Stage:** 0
**Depends on:** STAGE0-007
**Module:** infra-db

### Goal

????????? baseline ???????? Flyway ? ?? ?????? ?? ??????.

### Required documents

- `Database-Specification.md` (Flyway rules);
- `STAGE-0-DEVELOPMENT-FOUNDATION.md` (domain 9).

### Required code context

- datasource and migration config;
- db migration folders.

### Allowed code scope

- `infra-db/src/main/resources/db/migration/**`;
- infra-db configuration classes.

### Forbidden

- ???????? ????? ? ??????? ??????-???????.

### Implementation requirements

- ??????? baseline migration;
- ???????? Flyway ? bootstrap.

### Acceptance criteria

- [ ] baseline ???????? ??????????? ? integration test;
- [ ] schema history ????????? ?????????.

### Required tests

- Flyway integration smoke test.

### Verification commands

```bash
mvn -q -pl :infra-db verify
```

### Documentation updates

- WORK-QUEUE;
- STATUS;
- IMPLEMENTATION-LOG;
- VERIFICATION-LOG.

## STAGE0-009 ? Integrate Testcontainers for PostgreSQL tests

**Status:** DONE
**Stage:** 0
**Depends on:** STAGE0-008
**Module:** integration-test infra

### Goal

?????????? Testcontainers ??? reproducible DB ?????????????? ??????.

### Required documents

- `Database-Specification.md` (test DB approach);
- `STAGE-0-DEVELOPMENT-FOUNDATION.md` (domain 10).

### Required code context

- integration test setup;
- infra-db test classes.

### Allowed code scope

- `src/test/**` ? infra/bootstrap ???????;
- test dependencies in poms.

### Forbidden

- ??????? ?????? ??????????? ?? ????????? ?? ? CI test path.

### Implementation requirements

- ??????? ????? testcontainer bootstrap;
- ????????? integration tests ?? containerized PostgreSQL.

### Acceptance criteria

- [ ] integration tests ???????? PostgreSQL ????????? ?????????????;
- [ ] ????? ?? ??????? ????????? ????????????? ??.

### Required tests

- integration container smoke test.

### Verification commands

```bash
mvn -q -pl :infra-db failsafe:integration-test failsafe:verify
```

### Documentation updates

- WORK-QUEUE;
- STATUS;
- IMPLEMENTATION-LOG;
- VERIFICATION-LOG.

## STAGE0-010 ? Create ArchUnit baseline architecture tests

**Status:** DONE
**Stage:** 0
**Depends on:** STAGE0-001
**Module:** architecture-tests

### Goal

?????? baseline ArchUnit-??????? ?? ???? ? ??????? ???????.

### Required documents

- `TMP-Constitution.md` (module ownership principles);
- `TMP-Architecture-Decisions.md` (core without business logic);
- `STAGE-0-DEVELOPMENT-FOUNDATION.md` (domain 11).

### Required code context

- package structure bootstrap modules;
- existing test conventions.

### Allowed code scope

- dedicated architecture test module or `src/test/**`;
- parent pom test config.

### Forbidden

- ???????? ??????-?????? ????? ArchUnit ?? Stage 0.

### Implementation requirements

- ???????? ??????? ArchUnit tests;
- ???????? ?? ? verify.

### Acceptance criteria

- [ ] ????????????? ????? ??????????? ? `mvn verify`;
- [ ] ????????? ?????? ???? fail.

### Required tests

- ArchUnit baseline tests.

### Verification commands

```bash
mvn -q verify -DskipITs
```

### Documentation updates

- WORK-QUEUE;
- STATUS;
- IMPLEMENTATION-LOG;
- VERIFICATION-LOG.

## STAGE0-011 ? Configure logging, runtime profiles, and packaging

**Status:** DONE
**Stage:** 0
**Depends on:** STAGE0-006
**Module:** runtime-packaging

### Goal

????????? ???????????, ??????? ??????? ? jlink/jpackage pipeline.

### Required documents

- `STAGE-0-DEVELOPMENT-FOUNDATION.md` (domains 12-13);
- `Development-Guide.md` (verification discipline).

### Required code context

- runtime configs;
- packaging plugin config.

### Allowed code scope

- root/build poms;
- app module runtime resources;
- packaging scripts.

### Forbidden

- platform-specific hacks ??? profile isolation.

### Implementation requirements

- ?????????? profiles (dev/test/package);
- ???????? jlink/jpackage configuration.

### Acceptance criteria

- [x] package artifact ????????? ??? ??????? ??;
- [x] ??????????? ???????? ? startup.

### Required tests

- packaging smoke run.

### Verification commands

```bash
mvn -q -Ppackage verify
```

### Documentation updates

- WORK-QUEUE;
- STATUS;
- IMPLEMENTATION-LOG;
- VERIFICATION-LOG.

## STAGE0-012 ? Run complete Stage 0 verification gate

**Status:** DONE
**Stage:** 0
**Depends on:** STAGE0-003, STAGE0-004, STAGE0-006, STAGE0-008, STAGE0-009, STAGE0-010, STAGE0-011
**Module:** cross-stage

### Goal

????????? ????????? ??????????? ??????????? Stage 0 ?????? exit criteria.

### Required documents

- `STAGE-0-DEVELOPMENT-FOUNDATION.md` (exit criteria);
- `Master-Implementation-Plan.md` (stage completion rules).

### Required code context

- ???????? reactor build;
- verification scripts/logs.

### Allowed code scope

- CI/build scripts;
- development-control documentation.

### Forbidden

- ????? feature-????????? ??? ??????????? verification defects.

### Implementation requirements

- ????????? ?????? verify pipeline;
- ????????????? ?????????? ? ?????????? Stage 0.

### Acceptance criteria

- [x] ??? exit criteria Stage 0 ????????????;
- [x] ?????? `mvn verify` ???????;
- [x] ?????? Stage 0 ????? ? ????????.

### Required tests

- full stage verification suite.

### Verification commands

```bash
mvn -q verify
```

### Documentation updates

- WORK-QUEUE;
- STATUS;
- IMPLEMENTATION-LOG;
- VERIFICATION-LOG.

---

# Stage 1 ? Platform Core

## STAGE1-001 ? Bootstrap tmp-platform-core module and Core API boundaries

**Status:** DONE
**Stage:** 1
**Depends on:** STAGE0-012
**Module:** tmp-platform-core

### Goal

??????? Maven-?????? `tmp-platform-core` ? ??????? ??????????? ?????????? API `com.tmp.core.api` ??? ??????-??????.

### Required documents

- `Platform-Core-Specification.md`; `TMP-004-Architecture-Overview.md`; `STAGE-1-PLATFORM-CORE.md`; `Master-Implementation-Plan.md`.

### Required code context

- root `pom.xml` reactor; Stage 0 module conventions.

### Allowed code scope

- `tmp-platform-core/pom.xml`; root `pom.xml`; `com.tmp.core.api` skeleton.

### Forbidden

- ??????-??????; Document Engine; Capability Engine; Security.

### Implementation requirements

- ?????? ? reactor; API ??????? ?? implementation; ?????? Spring Boot starter.

### Acceptance criteria

- [x] `mvn -q -DskipTests validate` ????????; [x] `com.tmp.core.api` ??? ??????-??????.

### Required tests

- module validate smoke.

### Verification commands

```bash
mvn -q -DskipTests validate
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## STAGE1-002 ? Define PlatformComponent contract and module metadata

**Status:** DONE
**Stage:** 1
**Depends on:** STAGE1-001
**Module:** tmp-platform-core

### Goal

?????????? ???????? `PlatformComponent`, ?????????? ? `CapabilityDescriptor`.

### Required documents

- `Platform-Core-Specification.md`; `TMP-003-Glossary.md`; `STAGE-1-PLATFORM-CORE.md`.

### Required code context

- `com.tmp.core.api` ?? STAGE1-001.

### Allowed code scope

- `com.tmp.core.api.component.*`; `com.tmp.core.api.capability.*`.

### Forbidden

- ???????? Capability internals; JPA/SQL ? Core API.

### Implementation requirements

- lifecycle hooks initialize/start/stop; immutable metadata types.

### Acceptance criteria

- [x] ????????? ?????????????; [x] ??? ?????????? ?????.

### Required tests

- registry/metadata unit tests.

### Verification commands

```bash
mvn -q -pl :tmp-platform-core test
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## STAGE1-003 ? Implement Platform Registry

**Status:** DONE
**Stage:** 1
**Depends on:** STAGE1-002
**Module:** tmp-platform-core

### Goal

??????????? ??????????? ? ????? platform components.

### Required documents

- `Platform-Core-Specification.md`; `ADR-001`.

### Required code context

- `PlatformRegistry` API; `PlatformComponent`.

### Allowed code scope

- `DefaultPlatformRegistry`; `PlatformRegistry` interface.

### Forbidden

- ?????? ?????? ? Capability internals.

### Implementation requirements

- thread-safe register/find/list; reject duplicates.

### Acceptance criteria

- [x] register/find/list ????????; [x] duplicate ? fail.

### Required tests

- `DefaultPlatformRegistryTest`.

### Verification commands

```bash
mvn -q -pl :tmp-platform-core test -Dtest=DefaultPlatformRegistryTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## STAGE1-004 ? Implement Service Registry

**Status:** DONE
**Stage:** 1
**Depends on:** STAGE1-002
**Module:** tmp-platform-core

### Goal

??????????? ??????????? ? lookup ???????????????? ????????.

### Required documents

- `Platform-Core-Specification.md`; `Master-Implementation-Plan.md`.

### Required code context

- `ServiceRegistry` API.

### Allowed code scope

- `DefaultServiceRegistry`; `ServiceRegistry` interface.

### Forbidden

- ???????? use-case ???????.

### Implementation requirements

- lookup/lookupAll by type; track owner metadata.

### Acceptance criteria

- [x] register + lookup ????????.

### Required tests

- `DefaultServiceRegistryTest`.

### Verification commands

```bash
mvn -q -pl :tmp-platform-core test -Dtest=DefaultServiceRegistryTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## STAGE1-005 ? Implement Capability Registry

**Status:** DONE
**Stage:** 1
**Depends on:** STAGE1-002
**Module:** tmp-platform-core

### Goal

??????????? metadata Capability ??? Capability Engine.

### Required documents

- `Platform-Core-Specification.md`; `Master-Implementation-Plan.md`.

### Required code context

- `CapabilityRegistry`; `CapabilityDescriptor`.

### Allowed code scope

- `DefaultCapabilityRegistry`.

### Forbidden

- Capability Loader/Discovery (Stage 3).

### Implementation requirements

- metadata-only register/find; reject duplicates.

### Acceptance criteria

- [x] capability metadata ?????????????? ? ????????.

### Required tests

- `DefaultCapabilityRegistryTest`.

### Verification commands

```bash
mvn -q -pl :tmp-platform-core test -Dtest=DefaultCapabilityRegistryTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## STAGE1-006 ? Define Event Bus contracts

**Status:** DONE
**Stage:** 1
**Depends on:** STAGE1-001
**Module:** tmp-platform-core

### Goal

????????? Platform Events ? Domain Events.

### Required documents

- `Database-Specification.md` §9; `Code Quality Standards.md`.

### Required code context

- `com.tmp.core.api.event.*`.

### Allowed code scope

- event marker interfaces; `EventBus` API.

### Forbidden

- Kafka/RabbitMQ/ActiveMQ.

### Implementation requirements

- `PlatformEvent`, `DomainEvent`, `EventHandler`, `EventSubscription`.

### Acceptance criteria

- [x] ????????? ??? broker-????????????.

### Required tests

- compile + EventBus impl tests.

### Verification commands

```bash
mvn -q -pl :tmp-platform-core compile
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## STAGE1-007 ? Implement synchronous Event Bus

**Status:** DONE
**Stage:** 1
**Depends on:** STAGE1-006
**Module:** tmp-platform-core

### Goal

?????????? in-process publish/subscribe.

### Required documents

- `Database-Specification.md` §9.

### Required code context

- `EventBus` API.

### Allowed code scope

- `SynchronousEventBus`; `PlatformStartedEvent`; `PlatformStoppingEvent`.

### Forbidden

- async broker; domain business handlers.

### Implementation requirements

- sync dispatch; subscribe by type; unsubscribe.

### Acceptance criteria

- [x] platform/domain events delivered synchronously.

### Required tests

- `SynchronousEventBusTest`.

### Verification commands

```bash
mvn -q -pl :tmp-platform-core test -Dtest=SynchronousEventBusTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## STAGE1-008 ? Implement Lifecycle Management

**Status:** DONE
**Stage:** 1
**Depends on:** STAGE1-002, STAGE1-003
**Module:** tmp-platform-core

### Goal

?????????? ????????? ?????? platform components.

### Required documents

- `Platform-Core-Specification.md`; `ADR-001`.

### Required code context

- `PlatformComponent`; `LifecycleManager`.

### Allowed code scope

- `DefaultLifecycleManager`.

### Forbidden

- ?????????? ??????-?????????? Capability.

### Implementation requirements

- startAll/stopAll; per-component states; reverse shutdown.

### Acceptance criteria

- [x] initialize ? start ? stop lifecycle works.

### Required tests

- `DefaultLifecycleManagerTest`.

### Verification commands

```bash
mvn -q -pl :tmp-platform-core test -Dtest=DefaultLifecycleManagerTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## STAGE1-009 ? Implement Platform Configuration access

**Status:** DONE
**Stage:** 1
**Depends on:** STAGE1-001
**Module:** tmp-platform-core

### Goal

Read-only ?????? ? ???????????? ????? Core API.

### Required documents

- `Platform-Core-Specification.md`; `STAGE-1-PLATFORM-CORE.md`.

### Required code context

- Spring Environment; `application.yml`.

### Allowed code scope

- `SpringPlatformConfiguration`; `PlatformCoreProperties`; `tmp.platform.*` in yml.

### Forbidden

- secrets management (Stage 4).

### Implementation requirements

- getString/getBoolean; platform name/version properties.

### Acceptance criteria

- [x] PlatformConfiguration bean in context.

### Required tests

- `PlatformCoreAutoConfigurationTest`.

### Verification commands

```bash
mvn -q -pl :tmp-platform-core test -Dtest=PlatformCoreAutoConfigurationTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## STAGE1-010 ? Wire Platform Core into bootstrap

**Status:** DONE
**Stage:** 1
**Depends on:** STAGE1-003..STAGE1-009
**Module:** tmp-bootstrap-app, tmp-platform-core

### Goal

?????????? Platform Core ? composition root.

### Required documents

- `Development-Guide.md`; `STAGE-1-PLATFORM-CORE.md`.

### Required code context

- `TmpBootstrapApplication`; `PlatformCoreAutoConfiguration`.

### Allowed code scope

- auto-config; bootstrap pom dependency; lifecycle listener.

### Forbidden

- ????????? Stage 0 DB wiring; business beans.

### Implementation requirements

- PlatformCore bean; start/stop on context events; platform events published.

### Acceptance criteria

- [x] PlatformCore in bootstrap context; [x] lifecycle hooks work.

### Required tests

- `SpringContextSmokeTest`; `PlatformCoreIntegrationIT`.

### Verification commands

```bash
mvn -q -pl :tmp-bootstrap-app verify
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## STAGE1-011 ? Add Stage 1 architecture tests

**Status:** DONE
**Stage:** 1
**Depends on:** STAGE1-010
**Module:** tmp-architecture-tests

### Goal

ArchUnit-??????? ?????? Platform Core.

### Required documents

- `Platform-Core-Specification.md`; Stage 0 ArchUnit baseline.

### Required code context

- `Stage0ArchitectureBaselineTest`.

### Allowed code scope

- `Stage1PlatformCoreArchitectureTest`; architecture-tests pom.

### Forbidden

- ?????????? Stage 0 rules.

### Implementation requirements

- core ? ui/infra; external ? api only; ui ? core.

### Acceptance criteria

- [x] Stage 1 + Stage 0 arch tests pass in verify.

### Required tests

- `Stage1PlatformCoreArchitectureTest`; `Stage0ArchitectureBaselineTest`.

### Verification commands

```bash
mvn -q -pl :tmp-architecture-tests test
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## STAGE1-012 ? Minimal platform status UI visibility

**Status:** DONE
**Stage:** 1
**Depends on:** STAGE1-010
**Module:** tmp-ui-shell, tmp-bootstrap-app

### Goal

??????????? ?????? Platform Core ? empty shell ??? coupling UI ? Core.

### Required documents

- `Master Implementation Checklist.md`; Stage 0 UI rules.

### Required code context

- `EmptyMainShell`; `JavaFxShellLauncher`; `DesktopBootstrap`.

### Allowed code scope

- status label in ui-shell; bootstrap passes status string.

### Forbidden

- ui-shell dependency on tmp-platform-core; business screens.

### Implementation requirements

- `platformCore.status().summary()` ? launcher ? bottom label.

### Acceptance criteria

- [x] status rendered; [x] ui-shell has no core dependency.

### Required tests

- `JavaFxShellSmokeTest.rendersPlatformStatusLabelWhenProvided`.

### Verification commands

```bash
mvn -q -pl :tmp-ui-shell test
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## STAGE1-013 ? Run complete Stage 1 verification gate

**Status:** DONE
**Stage:** 1
**Depends on:** STAGE1-003..STAGE1-012
**Module:** cross-stage

### Goal

????????? ??????????? Stage 1 ?????? exit criteria.

### Required documents

- `STAGE-1-PLATFORM-CORE.md`; `Master-Implementation-Plan.md`.

### Required code context

- full reactor; all Stage 1 tests.

### Allowed code scope

- development-control documentation only.

### Forbidden

- feature changes; ??????? ? Stage 2.

### Implementation requirements

- full verify + package verify; PackagingSmokeIT.

### Acceptance criteria

- [x] exit criteria confirmed; [x] `mvn verify` + `-Ppackage` PASSED; [x] no domain logic in Core.

### Required tests

- full stage verification suite.

### Verification commands

```bash
mvn clean verify
mvn clean verify -Ppackage
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## STAGE1-014 ? Fix Stage 1 acceptance review blockers (BLK-005..007)

**Status:** DONE
**Stage:** 1
**Depends on:** STAGE1-013
**Module:** tmp-platform-core, tmp-bootstrap-app, tmp-architecture-tests

### Goal

????????? ??? ??????????? ??????? acceptance review Stage 1 ??? ???????? ? Stage 2.

### Required documents

- `STAGE-1-PLATFORM-CORE.md`; Platform Core Specification; acceptance review blockers BLK-005..007.

### Required code context

- Event contracts; `DefaultLifecycleManager`; registries; `PlatformCore`; architecture tests.

### Allowed code scope

- `tmp-platform-core`; integration/architecture tests; development-control documentation.

### Forbidden

- Stage 2 features; Document Engine; business logic in Core.

### Implementation requirements

- Stable immutable event metadata contract.
- Lifecycle failure consistency with rollback.
- Atomic single-path component registration.
- Service registry count fixes; expanded EventBus and architecture tests.

### Acceptance criteria

- [x] BLK-005 RESOLVED ? stable eventId/occurredAt, expanded EventBus tests.
- [x] BLK-006 RESOLVED ? lifecycle failure/rollback tests.
- [x] BLK-007 RESOLVED ? `PlatformCore.registerComponent()` only public path.
- [x] Service registry and architecture test enhancements.
- [x] `mvn clean verify` and `mvn clean verify -Ppackage` PASSED.
- [x] Manual TMP.exe launch verified.

### Required tests

- `SynchronousEventBusTest`, `DefaultLifecycleManagerTest`, `DefaultPlatformCoreRegistrationTest`, `DefaultServiceRegistryTest`, `Stage1PlatformCoreArchitectureTest`, `PlatformCoreIntegrationIT`.

### Verification commands

```bash
mvn clean verify
mvn clean verify -Ppackage
```

Manual: `dist/jpackage/TMP/TMP.exe` with `TMP_DB_URL`, `TMP_DB_USERNAME`, `TMP_DB_PASSWORD`.

### Documentation updates

- STATUS; WORK-QUEUE; BLOCKERS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## Stage 2 ? Document Engine (decomposition)

| Task | Status | Scope |
|---|---|---|
| STAGE2-001 | DONE | Create `tmp-document-engine` module and API boundaries |
| STAGE2-002 | DONE | Document type/metadata/lifecycle contracts |
| STAGE2-003 | DONE | Document processor registry (one processor per type) |
| STAGE2-004 | DONE | Document engine public facade contract |
| STAGE2-005 | DONE | Storage/journal/version/file ports |
| STAGE2-006 | DONE | Flyway migration `V2__documents_schema.sql` |
| STAGE2-007 | DONE | JDBC adapters for documents/journal/version/files |
| STAGE2-008 | DONE | `DefaultDocumentEngine` lifecycle implementation |
| STAGE2-009 | DONE | Processor invocation rules and status transitions |
| STAGE2-010 | DONE | Lifecycle journal and version snapshots |
| STAGE2-011 | DONE | Search/query support and status API |
| STAGE2-012 | DONE | Spring auto-configuration and PlatformCore registration |
| STAGE2-013 | DONE | Bootstrap integration and document panel text rendering |
| STAGE2-014 | DONE | Integration tests (document engine + bootstrap + DB) |
| STAGE2-015 | DONE | Stage 2 architecture rules |
| STAGE2-016 | DONE | Final Stage 2 verification gate (`verify`, `verify -Ppackage`) |
| STAGE2-017 | DONE | Fix duplicate DocumentEngine beans (BLK-010) |
| STAGE2-018 | DONE | Atomic processor registration (BLK-011) |
| STAGE2-019 | DONE | Post-commit event publishing (BLK-012) |
| STAGE2-020 | DONE | Expanded lifecycle/rollback/concurrency tests |
| STAGE2-021 | DONE | Final Stage 2 re-verification gate |
| STAGE2-022 | DONE | Registry rollback compensation (BLK-011 reopen) |
| STAGE2-023 | DONE | After-commit handler failure policy (BLK-013) |
| STAGE2-024 | DONE | PostgreSQL Testcontainers Document Engine ITs |
| STAGE2-025 | DONE | FK document_type_id decision and invariant |
| STAGE2-026 | DONE | Final Stage 2 re-verification gate (re-review) |

### Stage 2 completion notes

- Document Engine remains domain-independent and contains no business module logic.
- One document type maps to exactly one registered `DocumentProcessor`.
- Module depends on Platform Core public API only.
- STAGE2-022..026 closed residual BLK-011/BLK-013; Stage 2 CLOSED ? stop before Stage 3.

## STAGE2-022 ? Registry rollback compensation (BLK-011 reopen)

**Status:** DONE
**Stage:** 2
**Depends on:** STAGE2-021
**Module:** tmp-document-engine

### Goal

??????? ???? `registerProcessor` ????????????? ? ????????? outcome ??????????: ??? ????? rollback processor ?? ???????? ? registry.

### Required documents

- `Document-Engine-Specification.md`; acceptance re-review BLK-011.

### Required code context

- `DefaultDocumentEngine.registerProcessor()`; `DefaultDocumentProcessorRegistry`; Spring `TransactionSynchronization`.

### Allowed code scope

- `DefaultDocumentEngine.java`; `DefaultDocumentProcessorRegistry.java`; `tmp-document-engine/src/test/**`.

### Forbidden

- Stage 3; ????????? Platform Core EventBus; message broker.

### Implementation requirements

- ????? DB write + registry register: compensating `unregister` ? `afterCompletion` ???? status != COMMITTED.
- Guard create: ??? ?????? ???????????? ? `documents.document_types`.
- Deterministic `TransactionTemplate` test: register ? rollbackOnly ? no DB type, no registry entry ? retry succeeds.
- ??????? commit-failure path (`beforeCommit` throw).

### Acceptance criteria

- [x] Outer rollback leaves neither DB type nor in-memory processor.
- [x] Retry registration after rollback succeeds.
- [x] Create document rejected when type absent from DB.
- [x] BLK-011 RESOLVED.

### Required tests

- `DefaultDocumentEngineRegistrationTransactionTest` (H2 component).
- Coverage included in STAGE2-024 PostgreSQL IT.

### Verification commands

```bash
mvn -q -pl :tmp-document-engine test -Dtest=DefaultDocumentEngineRegistration*
```

### Documentation updates

- STATUS; WORK-QUEUE; BLOCKERS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## STAGE2-023 ? After-commit handler failure policy (BLK-013)

**Status:** DONE
**Stage:** 2
**Depends on:** STAGE2-022
**Module:** tmp-document-engine

### Goal

??????????? ???????? ?? ?????? ????????? ???????????? ??-?? ??????? after-commit ??????????; ????????????? best-effort delivery policy ??? ????????? Platform Core.

### Required documents

- `Document-Engine-Specification.md`; BLK-013.

### Required code context

- `TransactionAfterCommitEventPublisher`; `SynchronousEventBus` (read-only contract).

### Allowed code scope

- `TransactionAfterCommitEventPublisher.java`; related tests/docs in document-engine.

### Forbidden

- ????????? Platform Core EventBus failure contract; message broker; unsafe auto-retry API.

### Implementation requirements

- Catch handler/delivery failures in after-commit publish; log error; do not rethrow to caller.
- Document policy in class javadoc.
- Test: failing subscriber; document + journal persisted; create returns successfully.

### Acceptance criteria

- [x] Failing handler does not fail document operation after commit.
- [x] Delivery failure logged.
- [x] Document and lifecycle journal remain committed.
- [x] BLK-013 RESOLVED; Platform Core unchanged.

### Required tests

- Extend `DefaultDocumentEngineTransactionEventTest`.

### Verification commands

```bash
mvn -q -pl :tmp-document-engine test -Dtest=DefaultDocumentEngineTransactionEventTest
```

### Documentation updates

- STATUS; WORK-QUEUE; BLOCKERS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## STAGE2-024 ? PostgreSQL Testcontainers Document Engine ITs

**Status:** DONE
**Stage:** 2
**Depends on:** STAGE2-023
**Module:** tmp-document-engine

### Goal

??????????? PostgreSQL semantics ??? rollback/concurrency/events/storage; H2 ???????? ??? ??????? component tests.

### Required documents

- `STAGE-2-DOCUMENT-ENGINE.md`; Database Specification § naming/FK module rules.

### Required code context

- Existing H2 component tests; Testcontainers setup patterns from bootstrap ITs.

### Allowed code scope

- `tmp-document-engine/src/test/**` PostgreSQL IT classes.

### Forbidden

- Removing H2 component tests; Stage 3 features.

### Implementation requirements

Cover on PostgreSQL Testcontainers:

- processor registration rollback;
- processor operation rollback;
- optimistic locking conflict;
- concurrent post; concurrent update;
- event after commit; no event after rollback;
- failing event subscriber;
- version snapshots; lifecycle journal;
- document file storage.

### Acceptance criteria

- [x] All listed scenarios pass on PostgreSQL Testcontainers.
- [x] H2 component tests retained.

### Required tests

- `DocumentEnginePostgresIntegrationIT`.

### Verification commands

```bash
mvn -q -pl :tmp-document-engine test -Dtest=*Postgres*
```

### Documentation updates

- STATUS; WORK-QUEUE; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## STAGE2-025 ? FK document_type_id decision and invariant

**Status:** DONE
**Stage:** 2
**Depends on:** STAGE2-022
**Module:** tmp-document-engine

### Goal

????????????? ??????? ?? FK `documents.document_type_id ? document_types.id` ? ?????????? ????????? ?????????? orphan types.

### Required documents

- Database Specification §12 (inter-module FK ban; intra-module FK allowed).

### Required code context

- `V2__documents_schema.sql`; `JdbcDocumentStorageAdapter.insert`.

### Allowed code scope

- Flyway migration under document-engine; create guard; tests.

### Forbidden

- Cross-module PostgreSQL FKs.

### Implementation requirements

- Add intra-schema FK via new Flyway migration (or document intentional absence).
- If FK added: migration + IT asserting constraint.
- Application-level `documentTypeExists` guard on create.

### Acceptance criteria

- [x] Decision documented in BLOCKERS/IMPLEMENTATION-LOG.
- [x] Orphan document_type_id cannot be inserted (FK and/or guard).
- [x] Test covers invariant.

### Required tests

- FK/invariant assertion in H2 and PostgreSQL suites.

### Verification commands

```bash
mvn -q -pl :tmp-document-engine test -Dtest=*Registration*,*Postgres*,*Lifecycle*
```

### Documentation updates

- STATUS; WORK-QUEUE; BLOCKERS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## STAGE2-026 ? Final Stage 2 re-verification gate (re-review)

**Status:** DONE
**Stage:** 2
**Depends on:** STAGE2-022..STAGE2-025
**Module:** cross-stage

### Goal

??????? Stage 2 ????? residual blockers, full verify ? ??????? TMP.exe; ?? ???????? Stage 3.

### Required documents

- `STAGE-2-DOCUMENT-ENGINE.md`; `RUN-DEVELOPMENT.md`.

### Required code context

- full reactor; packaged application.

### Allowed code scope

- development-control documentation only (unless last-minute defect fixes).

### Forbidden

- Stage 3 features.

### Implementation requirements

- `mvn clean verify` and `mvn clean verify -Ppackage` PASSED.
- Manual `dist/jpackage/TMP/TMP.exe`.
- BLK-011 and BLK-013 RESOLVED.

### Acceptance criteria

- [x] Full verify PASSED.
- [x] Package verify PASSED.
- [x] TMP.exe starts.
- [x] Stage 2 exit criteria confirmed; Stage 3 not started.

### Required tests

- full stage verification suite.

### Verification commands

```bash
mvn clean verify
mvn clean verify -Ppackage
```

Manual: `dist/jpackage/TMP/TMP.exe`

### Documentation updates

- STATUS; WORK-QUEUE; BLOCKERS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## STAGE2-017 ? Fix duplicate DocumentEngine beans (BLK-010)

**Status:** DONE
**Stage:** 2
**Depends on:** STAGE2-016
**Module:** tmp-document-engine, tmp-bootstrap-app

### Goal

???????? ????? ???? Spring bean ???? `DocumentEngine` ? ??????????? ?????????? lookup ?? bootstrap context.

### Required documents

- `STAGE-2-DOCUMENT-ENGINE.md`; acceptance review BLK-010; `Document-Engine-Specification.md`.

### Required code context

- `DocumentEngineAutoConfiguration`; `DocumentEnginePlatformRegistrar`; `DesktopBootstrap`; `SpringContextSmokeTest`.

### Allowed code scope

- `tmp-document-engine/src/main/java/com/tmp/document/DocumentEngineAutoConfiguration.java`;
- `tmp-document-engine/src/main/java/com/tmp/document/DocumentEnginePlatformRegistrar.java`;
- `tmp-bootstrap-app/src/test/**`.

### Forbidden

- Stage 3 features; business logic; ?????????? quality gates.

### Implementation requirements

- ??????? `documentEngineFacade` bean; ???????????? `@Bean DocumentEngine`.
- ???????? `DocumentEnginePlatformRegistrar` ?? `DocumentEngine`.
- ???????? ???? `getBean(DocumentEngine.class)` ? bootstrap context.
- ???????? DesktopBootstrap lookup smoke test.

### Acceptance criteria

- [x] ????? ???? bean ???? `DocumentEngine` ? ?????????.
- [x] `applicationContext.getBean(DocumentEngine.class)` ?????????? bean ??? ambiguity.
- [x] DesktopBootstrap lookup smoke test ????????.
- [x] BLK-010 RESOLVED.

### Required tests

- `DocumentEngineBeanLookupTest` ??? ?????????? `SpringContextSmokeTest`.
- `DesktopBootstrapLookupSmokeTest`.

### Verification commands

```bash
mvn -q -pl :tmp-bootstrap-app test -Dtest=SpringContextSmokeTest,DocumentEngineBeanLookupTest,DesktopBootstrapLookupSmokeTest
```

### Documentation updates

- STATUS; WORK-QUEUE; BLOCKERS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## STAGE2-018 ? Atomic processor registration (BLK-011)

**Status:** DONE
**Stage:** 2
**Depends on:** STAGE2-017
**Module:** tmp-document-engine

### Goal

??????? ??????????? processor + document type ????????? ??? partial in-memory state ??? DB failure.

### Required documents

- `Document-Engine-Specification.md`; acceptance review BLK-011.

### Required code context

- `DefaultDocumentEngine.registerProcessor()`; `DefaultDocumentProcessorRegistry`; `DocumentStoragePort`.

### Allowed code scope

- `DefaultDocumentEngine.java`; `tmp-document-engine/src/test/**`.

### Forbidden

- ????????? Platform Core; message broker.

### Implementation requirements

- DB `registerDocumentType` ????? in-memory `processorRegistry.register`.
- ????? ? ????? `@Transactional` ???????.
- ???? ? ?????????? DB failure; ????????? ??????????? ????? failure ????????.

### Acceptance criteria

- [x] ??? DB failure processor ?? ???????? ? registry.
- [x] ????????? ?????????? ??????????? ???????.
- [x] Duplicate processor registration ??-???????? ???????????.
- [x] BLK-011 RESOLVED.

### Required tests

- `DefaultDocumentEngineRegistrationTest` (DB failure, retry, duplicate).

### Verification commands

```bash
mvn -q -pl :tmp-document-engine test -Dtest=DefaultDocumentEngineRegistrationTest
```

### Documentation updates

- STATUS; WORK-QUEUE; BLOCKERS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## STAGE2-019 ? Post-commit event publishing (BLK-012)

**Status:** DONE
**Stage:** 2
**Depends on:** STAGE2-018
**Module:** tmp-document-engine

### Goal

??????????? DocumentCreated/Posted/Unposted/Closed/Deleted ?????? ????? ????????? transaction commit.

### Required documents

- `Document-Engine-Specification.md`; `Database-Specification.md` §9; acceptance review BLK-012.

### Required code context

- `DefaultDocumentEngine.publishAfterCommit()`; `EventBus`; Spring transaction management.

### Allowed code scope

- `tmp-document-engine/src/main/java/com/tmp/document/**`; `tmp-document-engine/src/test/**`.

### Forbidden

- Message broker; async event infrastructure beyond Spring synchronization.

### Implementation requirements

- `TransactionAfterCommitEventPublisher` ????? `TransactionSynchronizationManager.afterCommit`.
- ??????? ?? ??????????? ??? rollback.
- Transaction integration tests.

### Acceptance criteria

- [x] Event emitted once after commit.
- [x] Event not emitted on rollback.
- [x] Stable event metadata preserved.
- [x] BLK-012 RESOLVED.

### Required tests

- `DefaultDocumentEngineTransactionEventTest`.

### Verification commands

```bash
mvn -q -pl :tmp-document-engine test -Dtest=DefaultDocumentEngineTransactionEventTest
```

### Documentation updates

- STATUS; WORK-QUEUE; BLOCKERS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## STAGE2-020 ? Expanded lifecycle/rollback/concurrency tests

**Status:** DONE
**Stage:** 2
**Depends on:** STAGE2-019
**Module:** tmp-document-engine, tmp-bootstrap-app

### Goal

??????? ???????????? ???????? acceptance review: rollback, lifecycle guards, optimistic locking, concurrency, file storage.

### Required documents

- `STAGE-2-DOCUMENT-ENGINE.md`; `Document-Engine-Specification.md`; acceptance review test list.

### Required code context

- `DefaultDocumentEngine`; processor hooks; JDBC adapters; `DocumentFileStoragePort`.

### Allowed code scope

- `tmp-document-engine/src/test/**`; `tmp-bootstrap-app/src/test/**`.

### Forbidden

- ?????????? ???????????? ??????; business document types.

### Implementation requirements

- Processor failure rollback (create/post/unpost/close/delete).
- Invalid lifecycle transitions; immutable POSTED/CLOSED; delete restrictions.
- Optimistic locking conflict; concurrent post/update.
- Version snapshot persistence; lifecycle journal consistency.
- Close allowed/rejected by processor; file storage adapter integration.

### Acceptance criteria

- [x] ??? ????????????? ???????? ??????? ???????.
- [x] `mvn -q -pl :tmp-document-engine,:tmp-bootstrap-app test` PASSED.

### Required tests

- `DefaultDocumentEngineLifecycleTest`; `JdbcDocumentFileStorageAdapterTest`; concurrency tests.

### Verification commands

```bash
mvn -q -pl :tmp-document-engine,:tmp-bootstrap-app test
```

### Documentation updates

- STATUS; WORK-QUEUE; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## STAGE2-021 ? Final Stage 2 re-verification gate

**Status:** DONE
**Stage:** 2
**Depends on:** STAGE2-017..STAGE2-020
**Module:** cross-stage

### Goal

??????? Stage 2 ????? ?????????? ???? blockers, ?????? verification ? ??????? ??????? TMP.exe.

### Required documents

- `STAGE-2-DOCUMENT-ENGINE.md`; `RUN-DEVELOPMENT.md`.

### Required code context

- full reactor; packaged application.

### Allowed code scope

- development-control documentation only.

### Forbidden

- Stage 3 features; ????? feature-????????? ??? defect fixes.

### Implementation requirements

- `mvn clean verify` ? `mvn clean verify -Ppackage` PASSED.
- ?????? ?????? `dist/jpackage/TMP/TMP.exe`.
- ??? blockers BLK-010..012 RESOLVED.

### Acceptance criteria

- [x] Full verify PASSED.
- [x] Package verify PASSED.
- [x] TMP.exe ???????????.
- [x] Stage 2 exit criteria ????????????.

### Required tests

- full stage verification suite.

### Verification commands

```bash
mvn clean verify
mvn clean verify -Ppackage
```

Manual: `dist/jpackage/TMP/TMP.exe`

### Documentation updates

- STATUS; WORK-QUEUE; BLOCKERS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## STAGE1-016 ? Fix registration/lifecycle race condition (BLK-009)

**Status:** DONE
**Stage:** 1
**Depends on:** STAGE1-015
**Module:** tmp-platform-core

### Goal

????????? race condition ????? `registerComponent()` ? `startAll()`/`stopAll()` ????? ?????? synchronization boundary.

### Required documents

- `STAGE-1-PLATFORM-CORE.md`; STAGE1-015 re-review BLK-009.

### Required code context

- `DefaultPlatformCore`; `DefaultLifecycleManager`; registration and lifecycle tests.

### Allowed code scope

- `tmp-platform-core`; development-control documentation.

### Forbidden

- Stage 2 features; Document Engine; business logic in Core.

### Implementation requirements

- Unified lifecycle monitor for state, registration, startAll, stopAll.
- Atomic registry+lifecycle registration with rollback.
- Deterministic concurrency test; STOPPED restart semantics test.

### Acceptance criteria

- [x] No split `registrationLock`; single synchronization boundary.
- [x] Registration and lifecycle state checks atomic vs startAll/stopAll.
- [x] No REGISTERED components inside STARTED platform; no ConcurrentModificationException.
- [x] STOPPED restart: registration + startAll starts all components.
- [x] `mvn clean verify` and `mvn clean verify -Ppackage` PASSED.

### Required tests

- `DefaultPlatformCoreRegistrationTest` (concurrency, restart-after-STOPPED).

### Verification commands

```bash
mvn clean verify
mvn clean verify -Ppackage
```

### Documentation updates

- STATUS; WORK-QUEUE; BLOCKERS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

## STAGE1-015 ? Fix Stage 1 re-review remaining defects (BLK-008)

**Status:** DONE
**Stage:** 1
**Depends on:** STAGE1-014
**Module:** tmp-platform-core, tmp-bootstrap-app, tmp-architecture-tests

### Goal

????????? ?????????? ??????? ????????? ???????? Stage 1 ??? ???????? ? Stage 2.

### Required documents

- `STAGE-1-PLATFORM-CORE.md`; acceptance review BLK-008 items.

### Required code context

- `DefaultPlatformCore.registerComponent()`; platform events; shutdown listener; ArchUnit rules.

### Allowed code scope

- `tmp-platform-core`; integration/architecture tests; development-control documentation.

### Forbidden

- Stage 2 features; Document Engine; business logic in Core.

### Implementation requirements

- Registration guard by platform lifecycle state.
- Move platform events to `com.tmp.core.api.event.platform`.
- Shutdown listener `try/finally` for guaranteed `stopAll()`.
- Generic ArchUnit api-only dependency rule.

### Acceptance criteria

- [x] Registration allowed only in REGISTERED/STOPPED; forbidden in INITIALIZING/STARTED/STOPPING/FAILED without partial state.
- [x] Platform events in public API package; no external imports from `com.tmp.core.event`.
- [x] Failing stopping handler does not prevent `stopAll()`.
- [x] ArchUnit: external modules depend on `com.tmp.core..` only via `com.tmp.core.api..`.
- [x] `mvn clean verify` and `mvn clean verify -Ppackage` PASSED.

### Required tests

- `DefaultPlatformCoreRegistrationTest` (registration guard scenarios).
- `PlatformCoreLifecycleListenerTest`.
- `Stage1PlatformCoreArchitectureTest`.

### Verification commands

```bash
mvn clean verify
mvn clean verify -Ppackage
```

### Documentation updates

- STATUS; WORK-QUEUE; BLOCKERS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

---

# Stage 3 ? Capability Engine (decomposition)

## Design decisions fixed for this Stage

1. Module: `tmp-capability-engine`. Public API package: `com.tmp.capability.api` (mirrors `com.tmp.document.api`). Internal implementation packages: `com.tmp.capability.*` (registry, lifecycle, validation, discovery, contribution).
2. Capability Engine registers **itself** as exactly one `PlatformComponent` in Platform Core (same pattern as `DocumentEnginePlatformRegistrar`). Individual Capabilities are **not** registered as `PlatformComponent`s; they are discovered/managed internally by Capability Engine.
3. Discovery mechanism: Spring beans implementing `com.tmp.capability.api.Capability` are collected via constructor injection of `List<Capability>` into the discovery component ? explicit, deterministic, no classloading, no plugin framework.
4. `CapabilityLifecycleState`: `DISCOVERED, VALIDATED, REGISTERED, INITIALIZED, ACTIVE, STOPPED, DEACTIVATED, FAILED` ? fixed set of allowed transitions defined and unit-tested in STAGE3-008.
5. Version compatibility rule (no ADR/spec-defined semantics found; minimal domain-independent technical contract, self-implemented, no external SemVer library): `CapabilityVersion` is immutable, parsed from `MAJOR.MINOR.PATCH` (non-negative integers only, no pre-release/build metadata). A dependency requirement declares a minimum required `CapabilityVersion`. A declared capability version is **compatible** with a requirement if and only if `actual.major() == required.major() && (actual.minor() > required.minor() || (actual.minor() == required.minor() && actual.patch() >= required.patch()))`. Different major version ? incompatible (breaking-change boundary). This rule is documented in `CapabilityVersion` Javadoc and covered by dedicated tests. It is an internal algorithm behind a stable method signature (`isCompatibleWith`), so it can be revisited later without breaking the public shape of the value object.
6. **Atomic registration/compensation design (resolves potential blocker without changing Stage 1/2 public API):** verified from actual Stage 1/2 implementations that (a) `DocumentEngine.registerProcessor()` is self-atomic (Stage 2 BLK-011/018 ? throws before mutating on duplicate, never partially registers); (b) `ServiceRegistry.register()` and `EventBus.subscribe*()` are unconditionally successful by current contract (pure in-memory add, no duplicate rejection); (c) `PlatformCore.capabilityRegistry().register()` only mutates on success (`putIfAbsent`-based), and Capability Engine already enforces global ID uniqueness in its own registry before reaching this call. Given these verified facts, atomic registration is achieved by performing all Capability-Engine-owned catalog mutations first (always reversible), then external calls in the fixed order [Platform Core `CapabilityRegistry.register` ? Document Engine `registerProcessor` (the only call with genuine, pre-validated failure risk) ? Platform Core `ServiceRegistry.register` ? Platform Core `EventBus.subscribe*`], with pre-validation (duplicate lookups) performed before every external mutating call under Capability Engine's single registration lock. This eliminates the realistic failure window without requiring any Stage 1/2 public API change. The residual theoretical risk (a future Platform Core contract change making `ServiceRegistry.register`/`EventBus.subscribe*` fail after Document Engine registration already succeeded) is documented as a known limitation in `CapabilityRegistrationService` Javadoc, not hidden. No blocker raised for this design choice.
7. Sample technical Capability lives in `tmp-capability-engine` under a clearly-named sample package (not a business module), used for architecture, unit, integration and Testcontainers tests, and for bootstrap/UI smoke visibility.

## STAGE3-001 ? Bootstrap `tmp-capability-engine` module and public API package skeleton

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE2-026
**Module:** tmp-capability-engine (new)

### Goal

??????? Maven-?????? `tmp-capability-engine`, ?????????? ??? ? root reactor, ???????? ??????????? ?????? ?? ????????? API Platform Core ? Document Engine, ??????? ?????? ????? `com.tmp.capability.api` ??? ??????-?????? ? ??? ??????? ?????? ????????? (????????? ?????????? ? ????????? ???????).

### Required documents

- `Capability-Engine-Specification.md` (??????????, ??????????? Capability, ???????????????, ??? ?? ??????, ???????????);
- `Platform-Core-Specification.md` (???????????, Architecture Rules AR-001..AR-005);
- Stage 1/2 module bootstrap precedent (`tmp-platform-core/pom.xml`, `tmp-document-engine/pom.xml`).

### Required code context

- root `pom.xml` (`<modules>`, `<dependencyManagement>`);
- `tmp-document-engine/pom.xml` as the structural template (module depending only on `tmp-platform-core`).

### Allowed code scope

- root `pom.xml` (`<modules>`, `<dependencyManagement>` entry for `tmp-capability-engine`);
- `tmp-capability-engine/pom.xml` (new);
- `tmp-capability-engine/src/main/java/com/tmp/capability/api/package-info.java` (new, documents package purpose only).

### Forbidden

- any interface/class beyond `package-info.java`;
- dependency on any module other than `tmp-platform-core` and `tmp-document-engine` public APIs (test scope may add JUnit/ArchUnit per parent `dependencyManagement`);
- business packages.

### Implementation requirements

- `tmp-capability-engine/pom.xml`: `<parent>` = `tmp-parent`; dependencies = `tmp-platform-core`, `tmp-document-engine`, `spring-boot-starter` (matching Stage 1/2 convention), test-scope JUnit;
- add module to root `pom.xml` `<modules>` (after `tmp-document-engine`) and to `<dependencyManagement>` (own artifact + used by later architecture-tests module);
- no other production code in this task.

### Public contracts that may change

- none exist yet; this task only creates the module shell.

### Acceptance criteria

- [ ] `mvn -q -DskipTests validate` passes for the full reactor with the new module present;
- [ ] `mvn -q -pl :tmp-capability-engine compile` passes with zero business logic;
- [ ] module has no dependency other than `tmp-platform-core`, `tmp-document-engine`, Spring Boot starter.

### Required tests

- none (pure structural task; validated by build commands only, matching STAGE1-001/STAGE2-001 precedent).

### Verification commands

```bash
mvn -q -DskipTests validate
mvn -q -pl :tmp-capability-engine compile
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

`tmp-capability-engine` exists in the reactor, compiles, and has zero implementation ? a clean starting point for the public API contracts.

---

## STAGE3-002 ? CapabilityId and CapabilityVersion value objects with version compatibility rule

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE3-001
**Module:** tmp-capability-engine

### Goal

?????????? immutable value objects `CapabilityId` ? `CapabilityVersion` (? deterministic ?????????? ? ???????? ????????????? ??????), ?????????? ??????? ???? ????????? ?????????? Capability.

### Required documents

- `Capability-Engine-Specification.md` (???????? Capability ? id/version; ?????? "???????????" ? ????????????? ?????? ?????????, ?? ?? ??????????????);
- this file's "Design decisions" §5 (version compatibility rule fixed above ? no ADR/spec-defined semantics exist, so this task implements the documented minimal technical contract).

### Required code context

- `com.tmp.core.api.capability.CapabilityDescriptor` (Stage 1, for naming/style precedent only ? not reused directly, Capability Engine needs a richer descriptor).

### Allowed code scope

- `tmp-capability-engine/src/main/java/com/tmp/capability/api/CapabilityId.java` (new);
- `tmp-capability-engine/src/main/java/com/tmp/capability/api/CapabilityVersion.java` (new);
- `tmp-capability-engine/src/test/java/com/tmp/capability/api/CapabilityIdTest.java` (new);
- `tmp-capability-engine/src/test/java/com/tmp/capability/api/CapabilityVersionTest.java` (new).

### Forbidden

- registry, lifecycle, or discovery logic;
- any external SemVer library dependency.

### Implementation requirements

- `CapabilityId`: immutable wrapper over a non-blank `String`, validated (not null, not blank, trimmed equality semantics documented), `equals`/`hashCode`/`toString`.
- `CapabilityVersion`: immutable, parsed via a static factory `CapabilityVersion.of(String)` from `MAJOR.MINOR.PATCH` (regex-validated non-negative integers only); implements `Comparable<CapabilityVersion>` with deterministic ordering; exposes `isCompatibleWith(CapabilityVersion required)` implementing the rule fixed in "Design decisions" §5; malformed input throws `IllegalArgumentException` with a precise message.
- Both classes documented with Javadoc explaining they carry no business meaning (technical identity/version only).

### Public contracts that may change

- New public types only (`CapabilityId`, `CapabilityVersion`); nothing existing changes.

### Acceptance criteria

- [ ] valid id/version construct successfully;
- [ ] malformed version string rejected with clear exception;
- [ ] compatible/incompatible dependency version pairs behave per the fixed rule (same major, minor/patch ordering);
- [ ] comparison is deterministic and consistent with `equals`;
- [ ] both types are immutable (no setters, final fields, no exposed mutable state).

### Required tests

- `CapabilityIdTest`: valid id, blank id rejected, null rejected, equals/hashCode.
- `CapabilityVersionTest`: valid version; malformed version (missing part, non-numeric, negative); compatible dependency (same major, higher/equal minor.patch); incompatible dependency (different major, lower minor.patch); deterministic comparison (`compareTo` ordering, transitivity); immutability.

### Verification commands

```bash
mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityIdTest,CapabilityVersionTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Stable, fully-tested identity and version value objects usable by every later descriptor.

---

## STAGE3-003 ? Dependency descriptor and dependency validation error contract

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE3-002
**Module:** tmp-capability-engine

### Goal

?????????? immutable `DependencyDescriptor` (target capability id + minimum required version) ? ?????????????? ???????? ?????? ????????? ????????????, ???????????? ??????????? dependency-validation ???????.

### Required documents

- `Capability-Engine-Specification.md` (?????? "???????????": ????? ??????????, ?????? ??????, ??????????? ?????? ?? ?????????? ?????????);
- Stage 3 manifest domain 4 (`dependency validation`).

### Required code context

- `CapabilityId`, `CapabilityVersion` (STAGE3-002).

### Allowed code scope

- `tmp-capability-engine/src/main/java/com/tmp/capability/api/DependencyDescriptor.java` (new);
- `tmp-capability-engine/src/main/java/com/tmp/capability/api/DependencyValidationException.java` (new);
- `tmp-capability-engine/src/test/java/com/tmp/capability/api/DependencyDescriptorTest.java` (new).

### Forbidden

- actual graph validation algorithm (belongs to STAGE3-010);
- any reference to concrete business capabilities.

### Implementation requirements

- `DependencyDescriptor(CapabilityId dependencyId, CapabilityVersion minimumVersion)` ? immutable, null-checked;
- `DependencyValidationException` ? unchecked, carries a `DependencyValidationReason` enum (`MISSING_DEPENDENCY, SELF_DEPENDENCY, DUPLICATE_DEPENDENCY, INCOMPATIBLE_VERSION, CYCLIC_DEPENDENCY`) and the offending `CapabilityId`(s) for precise diagnostics.

### Public contracts that may change

- New public types only.

### Acceptance criteria

- [ ] descriptor immutable and null-validated;
- [ ] exception carries a machine-readable reason plus human-readable message;
- [ ] no dependency on registry/graph classes (pure data contract).

### Required tests

- `DependencyDescriptorTest`: valid construction; null id rejected; null version rejected; equals/hashCode by (id, minimumVersion).

### Verification commands

```bash
mvn -q -pl :tmp-capability-engine test -Dtest=DependencyDescriptorTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A reusable, precise dependency contract ready for graph validation.

---

## STAGE3-004 ? Command, View, Navigation and Permission descriptor contracts

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE3-002
**Module:** tmp-capability-engine

### Goal

?????????? ???????-??????????? immutable metadata contracts ??? ??????, ?????????????, ????????? ? ???? ? ??? ???????? ??????-??????? ? ??? ?????? ???????????.

### Required documents

- `Capability-Engine-Specification.md` (???????? Capability; "????? ???????"; "??????? ?????"; command/view/navigation contribution scope items);
- `UI-UX-Specification.md` (?????? "?????????" ? ????????? ???????? ????????????? ?? ????????? ?????????????????? Capability; ???? ????? ?????? ???????????? ? informs that `NavigationContribution` carries only routing metadata, not screen implementation).

### Required code context

- `CapabilityId` (STAGE3-002).

### Allowed code scope

- `tmp-capability-engine/src/main/java/com/tmp/capability/api/PermissionDescriptor.java` (new);
- `tmp-capability-engine/src/main/java/com/tmp/capability/api/CommandDescriptor.java` (new);
- `tmp-capability-engine/src/main/java/com/tmp/capability/api/ViewDescriptor.java` (new);
- `tmp-capability-engine/src/main/java/com/tmp/capability/api/NavigationContribution.java` (new);
- `tmp-capability-engine/src/test/java/com/tmp/capability/api/ContributionDescriptorsTest.java` (new).

### Forbidden

- FXML, Controller, ViewModel classes;
- permission checking/authorization logic;
- user/role types.

### Implementation requirements

- `PermissionDescriptor(String permissionId, String displayName, String description)` ? immutable, non-blank id;
- `CommandDescriptor(String commandId, String displayName, List<String> requiredPermissionIds)` ? immutable, defensive copy of list;
- `ViewDescriptor(String viewId, String displayName, String navigationTargetId)` ? immutable metadata only (no FXML reference resolution, no screen instantiation ? that is deferred to future UI stages);
- `NavigationContribution(String navigationId, String displayName, String viewId, int order)` ? immutable metadata for building the navigation tree.
- All four types validate non-blank identifiers and are pure data (no behavior beyond accessors/equality).

### Public contracts that may change

- New public types only.

### Acceptance criteria

- [ ] all four types immutable, validated, with correct `equals`/`hashCode` by identifier;
- [ ] `CommandDescriptor.requiredPermissionIds()` returns an unmodifiable list;
- [ ] no class in this task depends on JavaFX, Spring, or persistence.

### Required tests

- `ContributionDescriptorsTest`: valid construction for each type; blank/null identifier rejected for each type; immutable collection exposure (`UnsupportedOperationException` on mutation attempt); equals/hashCode by id.

### Verification commands

```bash
mvn -q -pl :tmp-capability-engine test -Dtest=ContributionDescriptorsTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Four independent, fully-tested UI/command metadata contracts with zero business or UI-framework coupling.

---

## STAGE3-005 ? Public service, event, settings and document contribution contracts

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE3-002
**Module:** tmp-capability-engine

### Goal

?????????? ???????-??????????? immutable metadata contracts ??? ????????? ????????, ??????????? ???????, ???????? ? ??????????? contributions.

### Required documents

- `Capability-Engine-Specification.md` ("????????? ? Document Processor"; "????????? API"; "???????"; document/service/event/settings contribution scope items);
- `Document-Engine-Specification.md` public API section (already read: `DocumentProcessor`, `DocumentTypeDescriptor` ? this task's `DocumentContribution` wraps a `DocumentProcessor` reference plus owning capability, it does not redefine Document Engine's own contracts).

### Required code context

- `CapabilityId` (STAGE3-002);
- `com.tmp.document.api.DocumentProcessor` (Document Engine public API, read-only dependency).

### Allowed code scope

- `tmp-capability-engine/src/main/java/com/tmp/capability/api/PublicServiceContribution.java` (new);
- `tmp-capability-engine/src/main/java/com/tmp/capability/api/EventContribution.java` (new);
- `tmp-capability-engine/src/main/java/com/tmp/capability/api/SettingsContribution.java` (new);
- `tmp-capability-engine/src/main/java/com/tmp/capability/api/DocumentContribution.java` (new);
- `tmp-capability-engine/src/test/java/com/tmp/capability/api/IntegrationContributionDescriptorsTest.java` (new).

### Forbidden

- calling any Platform Core or Document Engine registration API from these types (pure data contracts, no side effects);
- persistence of settings values (descriptor only).

### Implementation requirements

- `PublicServiceContribution<T>(Class<T> serviceType, T serviceInstance)` ? immutable holder; `serviceType` and `serviceInstance` non-null; `serviceInstance` must be assignable to `serviceType` (validated in constructor);
- `EventContribution(String eventTypeId, String description)` ? immutable, describes a published domain event type (no payload interpretation, per spec "Capability Engine ?? ?????????????? ?????????? ???????");
- `SettingsContribution(String settingKey, String displayName, String description, String defaultValue)` ? immutable descriptor only, no storage;
- `DocumentContribution(String documentTypeId, String displayName, String description, com.tmp.document.api.DocumentProcessor processor)` ? immutable, `processor.documentTypeId()` must equal `documentTypeId` (validated in constructor, fail fast on mismatch).

### Public contracts that may change

- New public types only; read-only usage of existing `com.tmp.document.api.DocumentProcessor` (no change to Document Engine).

### Acceptance criteria

- [ ] all four types immutable and validated as specified;
- [ ] `PublicServiceContribution` rejects an instance not assignable to the declared type;
- [ ] `DocumentContribution` rejects a processor whose `documentTypeId()` does not match;
- [ ] no side effects (no calls into Platform Core/Document Engine) inside these constructors.

### Required tests

- `IntegrationContributionDescriptorsTest`: valid construction for each type; type-mismatch rejected for `PublicServiceContribution`; documentTypeId-mismatch rejected for `DocumentContribution`; blank identifiers rejected; equals/hashCode by identifying key.

### Verification commands

```bash
mvn -q -pl :tmp-capability-engine test -Dtest=IntegrationContributionDescriptorsTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Complete, fully-tested set of integration-facing contribution contracts ready to be aggregated by `CapabilityDescriptor`.

---

## STAGE3-006 ? CapabilityDescriptor aggregate, CapabilityLifecycleState and Capability SPI contract

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE3-003, STAGE3-004, STAGE3-005
**Module:** tmp-capability-engine

### Goal

??????? immutable `CapabilityDescriptor`, ???????????? ??? ????????? ?? STAGE3-002..005, ?????????? `CapabilityLifecycleState` enum ? SPI-????????? `Capability`, ??????? ????????? ??????????? Capability (??????? sample Capability ?? STAGE3-016).

### Required documents

- `Capability-Engine-Specification.md` ("???????? Capability" ? ?????? ?????? ???????????? ?????; "????????? ???? Capability" ? 7 ?????? + FAILED per DISCOVERED..DEACTIVATED model);
- this file's "Design decisions" §4 (fixed lifecycle state set).

### Required code context

- all types from STAGE3-002..005.

### Allowed code scope

- `tmp-capability-engine/src/main/java/com/tmp/capability/api/CapabilityDescriptor.java` (new);
- `tmp-capability-engine/src/main/java/com/tmp/capability/api/CapabilityLifecycleState.java` (new);
- `tmp-capability-engine/src/main/java/com/tmp/capability/api/Capability.java` (new);
- `tmp-capability-engine/src/test/java/com/tmp/capability/api/CapabilityDescriptorTest.java` (new).

### Forbidden

- registry/lifecycle-manager implementation (STAGE3-007..013);
- business capability implementations.

### Implementation requirements

- `CapabilityLifecycleState` enum: `DISCOVERED, VALIDATED, REGISTERED, INITIALIZED, ACTIVE, STOPPED, DEACTIVATED, FAILED`.
- `CapabilityDescriptor`: immutable, built via a `Builder`; required fields ? `CapabilityId id`, `String name`, `CapabilityVersion version`, `String description`; collection fields (defensive-copied, unmodifiable) ? `List<DependencyDescriptor> dependencies`, `List<PermissionDescriptor> permissions`, `List<CommandDescriptor> commands`, `List<ViewDescriptor> views`, `List<NavigationContribution> navigationContributions`, `List<DocumentContribution> documents`, `List<PublicServiceContribution<?>> publicServices`, `List<EventContribution> events`, `List<SettingsContribution> settings`;
- constructor/builder validates: `id` non-null; **duplicate contribution IDs within the same descriptor are rejected** (duplicate permission id, duplicate command id, duplicate view id, duplicate navigation id, duplicate event type id, duplicate settings key, duplicate document type id, duplicate dependency target id) ? this is descriptor-level self-consistency, distinct from cross-capability uniqueness (STAGE3-007/010);
- `Capability` SPI interface: `CapabilityDescriptor descriptor(); void onInitialize(); void onActivate(); void onDeactivate(); void onStop();` ? lifecycle hooks a capability implementation provides; Capability Engine calls these, never the reverse ? no `PlatformCore`/`DocumentEngine` reference is injected into this SPI (a capability obtains public services exclusively through the same public registries any other module would use, per ADR-003/AR rules).

### Public contracts that may change

- New public types only (`CapabilityDescriptor`, `CapabilityLifecycleState`, `Capability`).

### Acceptance criteria

- [ ] valid descriptor builds successfully with all contribution types populated;
- [ ] missing id rejected;
- [ ] duplicate contribution id (each of the 8 categories above) rejected with a precise exception;
- [ ] all exposed collections are immutable (`List.copyOf` / unmodifiable wrapper, mutation attempt throws);
- [ ] `Capability` interface has no dependency on `com.tmp.core` or `com.tmp.document` beyond what is already used by `DocumentContribution`.

### Required tests

- `CapabilityDescriptorTest`: valid descriptor; missing id; duplicate permission id; duplicate command id; duplicate view id; duplicate navigation id; duplicate event id; duplicate settings key; duplicate document type id; duplicate dependency; immutable collections (attempt to mutate each returned list throws).

### Verification commands

```bash
mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityDescriptorTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

The complete, immutable Capability contract required by the specification, ready for registry/discovery/lifecycle implementation.

---

## STAGE3-007 ? Capability Registry (read-only catalog, uniqueness, immutable snapshots)

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE3-006
**Module:** tmp-capability-engine

### Goal

??????????? ?????????? (Capability-Engine-owned) ?????? Capability: ???????????? ID, ????? ?? ID, ?????? ????, ??????? lifecycle state, immutable snapshot, ?????? ?? partial state ? ??? ?????? ??? discovery/registration/lifecycle ?????.

### Required documents

- `Capability-Engine-Specification.md` ("??????????????? Capability Engine" ? ???????????/???????????/????????????/???????).

### Required code context

- `CapabilityDescriptor`, `CapabilityLifecycleState`, `Capability` (STAGE3-006);
- `com.tmp.core.registry.DefaultCapabilityRegistry` (Stage 1, read for precedent only ? different registry, not reused/extended).

### Allowed code scope

- `tmp-capability-engine/src/main/java/com/tmp/capability/registry/CapabilityRegistry.java` (new, internal ? not in `.api`, this is Capability Engine's own richer registry, distinct from `com.tmp.core.api.CapabilityRegistry`);
- `tmp-capability-engine/src/main/java/com/tmp/capability/registry/CapabilityRegistration.java` (new ? immutable snapshot record: descriptor + current state + owning `Capability` instance);
- `tmp-capability-engine/src/test/java/com/tmp/capability/registry/CapabilityRegistryTest.java` (new).

### Forbidden

- dependency validation, discovery, or contribution-catalog logic (later tasks);
- persistence (in-memory only ? no persistence added without a direct specification requirement).

### Implementation requirements

- Thread-safe (`ConcurrentHashMap`/synchronized, matching Stage 1 registry style);
- `reserve(CapabilityId id)` ? atomically claims an id for in-flight registration, throws on duplicate (used later for concurrent-registration protection);
- `release(CapabilityId id)` ? releases a reservation on rollback;
- `commit(CapabilityRegistration registration)` ? finalizes a registration, replacing the reservation;
- `updateState(CapabilityId id, CapabilityLifecycleState newState)` ? atomic state transition record (transition legality enforced by STAGE3-008, this registry only stores the result);
- `findById(CapabilityId id) -> Optional<CapabilityRegistration>`;
- `findAll() -> List<CapabilityRegistration>` ? returns an immutable snapshot (`List.copyOf`), sorted deterministically by id, safe to iterate while registrations change concurrently (no `ConcurrentModificationException`);
- duplicate id at `reserve` or `commit` throws `IllegalStateException` with the offending id.

### Public contracts that may change

- None (this class is intentionally internal, not part of `com.tmp.capability.api`).

### Acceptance criteria

- [ ] duplicate id rejected at `reserve`;
- [ ] `findAll()` returns an immutable, consistent snapshot even if mutated concurrently in another thread;
- [ ] `release` after `reserve` allows a subsequent `reserve` with the same id to succeed (retry-after-failure semantics);
- [ ] no partial state visible between `reserve` and `commit`.

### Required tests

- `CapabilityRegistryTest`: register/find/list; duplicate id rejected; release-then-retry succeeds; state update reflected in snapshot; snapshot immutability; concurrent `findAll()` during concurrent `reserve`/`commit` produces no `ConcurrentModificationException` (deterministic multi-thread test, matching `DefaultPlatformCoreRegistrationTest` precedent).

### Verification commands

```bash
mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityRegistryTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A thread-safe, in-memory, immutable-snapshot capability catalog ready to back discovery and lifecycle management.

---

## STAGE3-008 ? Capability lifecycle state machine (allowed transitions)

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE3-006
**Module:** tmp-capability-engine

### Goal

????????????? ? ?????????????? ?????????? ???????? ????? `CapabilityLifecycleState` ? ???? ??????, ???????????? ?? ????????? ?????? ?????????, ????????????? ???????????? ? lifecycle-??????????.

### Required documents

- `Capability-Engine-Specification.md` ("????????? ???? Capability" ? 7 ??????; "?????? ??? ????????????? ????? Capability ?? ?????? ????????? ? ??????????? ???????????? ??????" ? implies `FAILED` is reachable from `INITIALIZED`/`ACTIVE`).

### Required code context

- `CapabilityLifecycleState` (STAGE3-006).

### Allowed code scope

- `tmp-capability-engine/src/main/java/com/tmp/capability/lifecycle/CapabilityStateTransition.java` (new ? internal transition-table utility);
- `tmp-capability-engine/src/test/java/com/tmp/capability/lifecycle/CapabilityStateTransitionTest.java` (new).

### Forbidden

- actual lifecycle orchestration (initialize/activate/deactivate execution ? STAGE3-013);
- any I/O or external call.

### Implementation requirements

- Fixed transition table (documented in Javadoc as the technical contract, mirroring `DefaultLifecycleManager.isRegistrationAllowed` precedent style):
  - `DISCOVERED -> VALIDATED`
  - `VALIDATED -> REGISTERED`
  - `REGISTERED -> INITIALIZED`
  - `INITIALIZED -> ACTIVE`
  - `ACTIVE -> STOPPED`
  - `STOPPED -> INITIALIZED` (restart after stop, mirrors Platform Core `STOPPED -> registration allowed` precedent)
  - `STOPPED -> DEACTIVATED`
  - `DISCOVERED|VALIDATED|REGISTERED|INITIALIZED -> FAILED` (validation/registration/initialization failure);
  - `ACTIVE -> FAILED` (runtime/operational failure surfaced by lifecycle manager);
  - no transition is allowed out of `DEACTIVATED` or `FAILED` (terminal states for this Stage ? re-activation of a deactivated capability is out of scope per specification without a defined re-activation rule; this is a deliberate, documented scope limitation, not an oversight).
- Deactivation from `ACTIVE` must pass through `STOPPED` first (enforced by the lifecycle manager orchestration in STAGE3-013, not by relaxing this table) ? this table only allows `STOPPED -> DEACTIVATED` directly.
- `CapabilityStateTransition.isAllowed(CapabilityLifecycleState from, CapabilityLifecycleState to)` ? pure function, exhaustively tested.

### Public contracts that may change

- None (internal utility).

### Acceptance criteria

- [ ] every allowed transition listed above returns `true`;
- [ ] every other pair (including self-transitions and reverse of allowed ones, except explicitly listed) returns `false`;
- [ ] no transition allowed from `DEACTIVATED` or `FAILED`.

### Required tests

- `CapabilityStateTransitionTest`: parameterized test enumerating all allowed transitions (must return true) and a representative set of disallowed transitions including skip-ahead (`DISCOVERED -> ACTIVE`), reverse (`ACTIVE -> DISCOVERED`), and terminal-state escapes (`DEACTIVATED -> *`, `FAILED -> *`).

### Verification commands

```bash
mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityStateTransitionTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

An explicit, exhaustively-tested state transition contract that the lifecycle manager (STAGE3-013) will enforce rather than re-derive.

---

## STAGE3-009 ? Discovery of Capability beans (Spring composition, deterministic ordering)

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE3-007
**Module:** tmp-capability-engine

### Goal

??????????? discovery ????????? Capability ????? ????? Spring-?????????? (`List<Capability>` beans), ??? classloading/hot-deployment/plugin marketplace, ? ????????????????? ??????????? ???????????.

### Required documents

- `Capability-Engine-Specification.md` (Stage 3 explicit-prohibition list: no external JAR loading, no hot deployment, no plugin marketplace, no network discovery, no custom classloader, no microservice discovery).

### Required code context

- `Capability` SPI (STAGE3-006);
- `CapabilityRegistry` (STAGE3-007).

### Allowed code scope

- `tmp-capability-engine/src/main/java/com/tmp/capability/discovery/CapabilityDiscovery.java` (new);
- `tmp-capability-engine/src/test/java/com/tmp/capability/discovery/CapabilityDiscoveryTest.java` (new).

### Forbidden

- `ClassLoader`, `ServiceLoader` over external jars, reflection-based package scanning, file-system jar scanning, any networking.

### Implementation requirements

- `CapabilityDiscovery(List<Capability> discoveredCapabilities)` ? plain constructor injection (Spring supplies the list; this class itself has no Spring annotation, keeping it framework-agnostic and unit-testable);
- `discover() -> List<Capability>` ? returns capabilities sorted deterministically by `CapabilityId` (stable ordering regardless of Spring bean injection order);
- duplicate discovered `CapabilityId` across two distinct `Capability` instances is detected here and reported as a distinct, precise error (`IllegalStateException`) ? this is discovery-time detection, independent of the later registry-level `reserve` duplicate check, so a duplicate is caught with capability-discovery context rather than a generic registry error.

### Public contracts that may change

- None (internal discovery component; consumed by the facade in STAGE3-014).

### Acceptance criteria

- [ ] zero capabilities discovered ? empty list, no error;
- [ ] one capability discovered ? singleton list;
- [ ] multiple capabilities discovered ? deterministic sorted list;
- [ ] duplicate discovered id ? `IllegalStateException` naming both capability ids/classes;
- [ ] repeated calls to `discover()` return an equal, deterministically-ordered result (no reliance on `HashMap`/injection-order iteration).

### Required tests

- `CapabilityDiscoveryTest`: zero; one; multiple (order-independence ? feed list in two different input orders, assert same sorted output); duplicate discovered id; deterministic repeat calls.

### Verification commands

```bash
mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityDiscoveryTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A minimal, framework-light discovery step producing a deterministic, duplicate-checked list of `Capability` instances for validation/registration.

---

## STAGE3-010 ? Dependency graph validation (missing/self/duplicate/version/cycles) and topological order

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE3-003, STAGE3-009
**Module:** tmp-capability-engine

### Goal

??????????? ???????? ???????????? ????? ????????????? Capability ? ?????????? ?????????????????? topological order ??? ?????????????, ? ????? reverse order ??? ?????????.

### Required documents

- `Capability-Engine-Specification.md` ("???????????" ? ????? ??????????, ?????? ??????, ?????? ????????? ????????).

### Required code context

- `DependencyDescriptor`, `DependencyValidationException` (STAGE3-003);
- `CapabilityDescriptor` (STAGE3-006);
- output of `CapabilityDiscovery.discover()` (STAGE3-009).

### Allowed code scope

- `tmp-capability-engine/src/main/java/com/tmp/capability/validation/DependencyGraphValidator.java` (new);
- `tmp-capability-engine/src/test/java/com/tmp/capability/validation/DependencyGraphValidatorTest.java` (new).

### Forbidden

- registration/contribution logic;
- any mutation of the capability registry.

### Implementation requirements

- `DependencyGraphValidator.validate(List<Capability> discovered) -> List<Capability>` returning capabilities in deterministic topological order (dependencies before dependents; ties broken by `CapabilityId` natural ordering for full determinism);
- checks performed, each raising `DependencyValidationException` with the matching `DependencyValidationReason`:
  - missing dependency (target id not present among discovered capabilities);
  - self-dependency (a capability depends on its own id);
  - duplicate dependency declaration (same target id listed twice in one descriptor ? re-verified here defensively against the actual discovered graph, not just the descriptor in isolation);
  - incompatible version (`CapabilityVersion.isCompatibleWith` returns false against the dependency's actual declared version);
  - direct cycle (`A -> B -> A`);
  - indirect cycle (`A -> B -> C -> A`);
- "dependency only on a public contract" rule (spec: "Capability ?? ?????? ???????? ?? ?????????? ?????????? ?????? Capability") is enforced structurally, not at runtime: `DependencyDescriptor` only ever references a `CapabilityId`, never a concrete class, so this rule is satisfied by construction and documented as such in Javadoc (no separate runtime check needed or possible without reflection, which is forbidden).

### Public contracts that may change

- None (internal validator).

### Acceptance criteria

- [ ] valid acyclic graph with satisfied dependencies produces a correct topological order;
- [ ] missing dependency detected with the correct reason and offending ids;
- [ ] self-dependency detected;
- [ ] duplicate dependency detected;
- [ ] incompatible version detected;
- [ ] direct cycle detected;
- [ ] indirect cycle detected;
- [ ] topological order is deterministic across repeated runs with the same input.

### Required tests

- `DependencyGraphValidatorTest`: valid graph (linear + diamond dependency shapes); missing dependency; self-dependency; duplicate dependency; incompatible version; direct cycle; indirect cycle; deterministic order (repeat + input-order-independence); reverse-order helper produces exact reverse of forward order.

### Verification commands

```bash
mvn -q -pl :tmp-capability-engine test -Dtest=DependencyGraphValidatorTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A fully-tested, deterministic dependency validator and topological sorter, the foundation for correct initialization/shutdown ordering.

---

## STAGE3-011 ? Internal contribution catalogs (permission, command, view, navigation, settings, event descriptor)

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE3-004, STAGE3-005, STAGE3-007
**Module:** tmp-capability-engine

### Goal

??????????? Capability-Engine-owned ???????? ???????? contributions (permissions, commands, views, navigation, settings, event descriptors) ? owner tracking, atomic add/remove-by-owner ? active-only ????????.

### Required documents

- `Capability-Engine-Specification.md` (metadata contracts, catalog of active contributions, owner linkage, id conflict exclusion, deactivated capability exclusion; settings descriptor-only rule).

### Required code context

- `PermissionDescriptor`, `CommandDescriptor`, `ViewDescriptor`, `NavigationContribution` (STAGE3-004);
- `EventContribution`, `SettingsContribution` (STAGE3-005);
- `CapabilityId` (STAGE3-002).

### Allowed code scope

- `tmp-capability-engine/src/main/java/com/tmp/capability/contribution/ContributionCatalog.java` (new ? single generic-ish catalog abstraction reused per contribution type, OR one dedicated class per catalog if generics reduce clarity; implementer chooses the clearer of the two, documented in Javadoc);
- `tmp-capability-engine/src/main/java/com/tmp/capability/contribution/CapabilityContributionCatalogs.java` (new ? aggregates the six catalogs behind one cohesive component used by the registration orchestrator);
- `tmp-capability-engine/src/test/java/com/tmp/capability/contribution/ContributionCatalogTest.java` (new);
- `tmp-capability-engine/src/test/java/com/tmp/capability/contribution/CapabilityContributionCatalogsTest.java` (new).

### Forbidden

- Document Engine or Platform Core calls (those are external registrations, handled in STAGE3-012);
- authorization/permission-check logic.

### Implementation requirements

- Each catalog: `add(CapabilityId owner, <Descriptor> descriptor)` ? rejects duplicate descriptor id across **all** owners (cross-capability id conflict), returns nothing on success, throws `IllegalStateException` on conflict;
- `removeAllForOwner(CapabilityId owner)` ? atomic bulk removal used both for rollback-on-failure and for deactivation;
- `activeEntries() -> List<Descriptor>` ? immutable snapshot, excludes anything removed;
- `ownerOf(String descriptorId) -> Optional<CapabilityId>` ? owner tracking query;
- thread-safe (`ConcurrentHashMap`-backed), no `ConcurrentModificationException` under concurrent add/remove/read.

### Public contracts that may change

- None (internal catalogs; exposed read-only via the facade in STAGE3-014).

### Acceptance criteria

- [ ] registration of each contribution type succeeds and is retrievable;
- [ ] duplicate descriptor id across two different owners rejected;
- [ ] owner tracking correct for every entry;
- [ ] `removeAllForOwner` removes exactly and only that owner's entries, atomically;
- [ ] after removal, `activeEntries()` no longer includes the removed entries (models "deactivated capability contributions are not active").

### Required tests

- `ContributionCatalogTest`: add/retrieve; duplicate id rejected; owner tracking; removeAllForOwner removes only target owner's entries; concurrent add/read produces no `ConcurrentModificationException`.
- `CapabilityContributionCatalogsTest`: aggregate behavior across all six catalogs for one owner; bulk rollback removes entries from all six catalogs atomically.

### Verification commands

```bash
mvn -q -pl :tmp-capability-engine test -Dtest=ContributionCatalogTest,CapabilityContributionCatalogsTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Six consistent, owner-tracked, atomically-rollback-able contribution catalogs ready to be driven by the registration orchestrator.

---

## STAGE3-012 ? Atomic registration orchestrator (Document Engine + Platform Core external contributions with rollback)

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE3-010, STAGE3-011
**Module:** tmp-capability-engine

### Goal

??????????? ???????????? ????? ????????? ??????????? Capability: internal catalogs ? Platform Core `CapabilityRegistry` ? Document Engine document contribution ? Platform Core `ServiceRegistry` ? Platform Core `EventBus` subscriptions, ? ?????? rollback ??? ?????? ?????? ????, ????? ? ???????, ??????????????? ? "Design decisions" §6 ????? ?????.

### Required documents

- `Capability-Engine-Specification.md` ("???????????" ? 11 ???????????? ?????; "????????? ? ???????????"; atomic contribution registration requirements from the governing task brief §6/§13);
- `com.tmp.core.api.CapabilityRegistry`, `com.tmp.core.api.ServiceRegistry`, `com.tmp.core.api.EventBus` (Platform Core public API, already verified non-partially-failing by current implementation);
- `com.tmp.document.api.DocumentEngine.registerProcessor` (Document Engine public API, already verified self-atomic by Stage 2 BLK-011/018).

### Required code context

- `CapabilityRegistry` (STAGE3-007), `CapabilityContributionCatalogs` (STAGE3-011), `CapabilityDescriptor` (STAGE3-006);
- `com.tmp.core.api.PlatformCore` (facade providing `capabilityRegistry()`, `serviceRegistry()`, `eventBus()`);
- `com.tmp.document.api.DocumentEngine`.

### Allowed code scope

- `tmp-capability-engine/src/main/java/com/tmp/capability/registration/CapabilityRegistrationService.java` (new ? the orchestrator, internal, not `.api`);
- `tmp-capability-engine/src/main/java/com/tmp/capability/registration/CapabilityRegistrationException.java` (new);
- `tmp-capability-engine/src/test/java/com/tmp/capability/registration/CapabilityRegistrationServiceTest.java` (new).

### Forbidden

- modifying `com.tmp.core.api.*` or `com.tmp.document.api.*` in any way;
- reflection or internal-class access into Platform Core/Document Engine;
- swallowing the original failure cause.

### Implementation requirements

- Single public entry point `register(Capability capability)` executing exactly the sequence fixed in "Design decisions" §6:
  1. reserve id in `CapabilityRegistry` (STAGE3-007) ? fails fast on duplicate/concurrent registration;
  2. register internal contribution catalogs (permissions, commands, views, navigation, settings, event descriptors) via `CapabilityContributionCatalogs` ? fully reversible;
  3. register basic descriptor (id/name/version) into Platform Core `capabilityRegistry()` ? pre-checked uniqueness makes this call safe;
  4. if a `DocumentContribution` is present: pre-check via `documentEngine.registeredTypes()` for an existing conflicting type id, then call `documentEngine.registerProcessor(...)` ? the one call with genuine (pre-validated) failure risk;
  5. if `PublicServiceContribution`s are present: register each via `platformCore.serviceRegistry().register(...)`;
  6. if `EventContribution`s are present: no separate action beyond cataloging (event **publishing** metadata only, per spec "Capability Engine ?? ?????????????? ?????????? ???????"; actual subscriptions in this Stage are created directly by capabilities through the public `EventBus` inside their own `onActivate()`/`onInitialize()` hooks, tracked by the capability itself via `EventSubscription.unsubscribe()` on `onStop()`/`onDeactivate()` ? Capability Engine does not intermediate subscriptions);
  7. on success: `commit` the registration in `CapabilityRegistry`, transition state to `REGISTERED`.
- On failure at any step: unwind exactly the steps that mutated Capability-Engine-owned state (contribution catalogs, registry reservation) using `try/finally`-based compensation (mirrors `DefaultLifecycleManager.registerComponentWithRegistry` rollback style); preserve the original exception as the thrown cause, attach any compensation failure as a suppressed exception (mirrors `DefaultLifecycleManager.rollbackStartedComponents`); transition state to `FAILED`.
- Document in Javadoc, verbatim, the residual known limitation from "Design decisions" §6 (no compensation possible for `ServiceRegistry`/Document Engine calls that already succeeded before a later step fails, mitigated by ordering + pre-validation, not eliminated by contract).

### Public contracts that may change

- None (internal orchestrator; exposed only via the facade in STAGE3-014).

### Acceptance criteria

- [ ] full successful registration path: all contribution categories end up active and owner-tracked;
- [ ] failure at internal catalog step rolls back registry reservation only;
- [ ] failure at document contribution step (duplicate type pre-check) rolls back internal catalogs and registry reservation, and Document Engine has no trace of the attempted registration;
- [ ] duplicate document processor rejected with no partial state;
- [ ] failure at service contribution step rolls back internal catalogs and registry reservation, and is proven via test fixture (no false claim of removing an already-committed external registration; test proves detection and diagnostics for the ordering chosen);
- [ ] retry after a corrected failure succeeds;
- [ ] concurrent registration attempts for the same capability id: exactly one succeeds, others fail with a precise duplicate error, no partial state.

### Required tests

- `CapabilityRegistrationServiceTest`: happy path (all contribution types); failure at each internal step (catalog conflict); failure at document contribution (pre-existing duplicate type); duplicate document processor rejected; failure at service contribution (duplicate service marker via test fixture); repeated registration after corrected failure succeeds; concurrent registration of the same capability id (deterministic multi-thread test, exactly one winner); original exception preserved and inspectable after failure; registry/catalog state fully consistent (no stale entries) after every failure scenario above.

### Verification commands

```bash
mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityRegistrationServiceTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A single, fully-tested atomic registration entry point satisfying the specification's "fully registered or fully absent" invariant using only existing Stage 1/2 public APIs.

---

## STAGE3-013 ? Lifecycle manager: initialization order, activation/deactivation, dependents check, reverse shutdown

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE3-008, STAGE3-010, STAGE3-012
**Module:** tmp-capability-engine

### Goal

??????????? ?????????? ????????? ?????? ?????????????????? Capability: ????????????? ? ??????? ????????????, ????????? ?????? ????? ???????? ???????????+?????????????, ??????????? ? ????????? ???????? dependents, ????????? ? ???????? ???????.

### Required documents

- `Capability-Engine-Specification.md` ("????????? ? ???????????"; initialization-order and failure-isolation requirements from the governing task brief §10-12);
- `DefaultLifecycleManager` (Stage 1, read for structural precedent ? reverse-order stop, rollback-on-failure style, not reused directly since it operates on `PlatformComponent`, not `Capability`).

### Required code context

- `CapabilityStateTransition` (STAGE3-008);
- `DependencyGraphValidator` topological/reverse order (STAGE3-010);
- `CapabilityRegistrationService` (STAGE3-012);
- `Capability` SPI hooks `onInitialize/onActivate/onDeactivate/onStop` (STAGE3-006).

### Allowed code scope

- `tmp-capability-engine/src/main/java/com/tmp/capability/lifecycle/CapabilityLifecycleManager.java` (new);
- `tmp-capability-engine/src/test/java/com/tmp/capability/lifecycle/CapabilityLifecycleManagerTest.java` (new).

### Forbidden

- automatic cascading deactivation of dependents (explicitly forbidden unless required by the specification ? it is not);
- deletion of business data/documents (not applicable ? this module owns no business data).

### Implementation requirements

- `initializeAll()`: iterates capabilities in topological order (STAGE3-010); for each, calls `onInitialize()`, transitions `REGISTERED -> INITIALIZED`; on failure, transitions the failing capability to `FAILED`, does **not** roll back already-initialized independent capabilities (failure isolation), and skips (never initializes/activates) any capability that transitively depends on the failed one, recording those as `FAILED` too with a distinct "dependency failed" cause chained to the original;
- `activateAll()`: for each `INITIALIZED` capability in topological order, calls `onActivate()`, transitions to `ACTIVE`; repeated activation of an already-`ACTIVE` capability is rejected (`IllegalStateException`, per "????????? ???????????? ????????? ???????????");
- `deactivate(CapabilityId id)`: rejects if any other **active** capability depends on `id` (queries the dependency graph for active dependents, throws `IllegalStateException` naming the blocking dependents, per "??????????? ????????? ???????? dependents"); on success, calls `onStop()` then `onDeactivate()`, removes the capability's contributions from all catalogs (`CapabilityContributionCatalogs.removeAllForOwner`, STAGE3-011), transitions `ACTIVE -> STOPPED -> DEACTIVATED`;
- `stopAll()`: stops all `ACTIVE` capabilities in **reverse** topological order, calling `onStop()`, transitioning to `STOPPED` (used for platform shutdown, distinct from single-capability `deactivate`, which also proceeds to `DEACTIVATED`);
- every transition uses `CapabilityStateTransition.isAllowed` as a guard before mutating state (defensive, matches STAGE3-008 contract instead of re-deriving rules).

### Public contracts that may change

- None (internal lifecycle manager; exposed via the facade in STAGE3-014).

### Acceptance criteria

- [ ] initialization order matches topological dependency order;
- [ ] a capability activates only after successful registration and initialization;
- [ ] repeated activation of an already-active capability is rejected;
- [ ] deactivation of a capability with an active dependent is rejected, naming the dependent;
- [ ] deactivation removes the capability's commands/views/navigation/permissions from active catalogs;
- [ ] deactivation does not cascade to dependents automatically;
- [ ] `stopAll()` stops in exact reverse order of the initialization order;
- [ ] a capability whose dependency failed never reaches `ACTIVE`.

### Required tests

- `CapabilityLifecycleManagerTest`: successful discovery?validation?registration?initialization?activation chain (using STAGE3-009/010/012 collaborators, or light fakes matching their contracts); invalid transition attempts rejected; repeated activation rejected; normal stop; normal deactivation; deactivation with active dependents rejected; failed initialization isolates only the failed capability and its dependents; failed activation isolates only the failed capability and its dependents; independent capability remains valid/active after another capability fails; reverse shutdown order verified against a 3+ capability dependency chain.

### Verification commands

```bash
mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityLifecycleManagerTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A fully-tested lifecycle manager enforcing correct ordering, activation guards, dependent-aware deactivation, and failure isolation exactly as specified.

---

## STAGE3-014 ? CapabilityEngine public facade and status snapshot

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE3-009, STAGE3-013
**Module:** tmp-capability-engine

### Goal

?????????? ? ??????????? ?????????? ????????? API `com.tmp.capability.api.CapabilityEngine`, ???????????? discovery/dependency-validation/registration/lifecycle ? ?????? ????? ?????, ???? read-only ??????? ??? ???????????? ??????? ???? (permissions/commands/views/navigation ???????? Capability) ? `CapabilityEngineStatus` ??? ??????????? UI-?????????.

### Required documents

- `Capability-Engine-Specification.md` ("??????? ?????" ? read-only ?????? ??? ???????????? ??????? ???? ??? ???????? ??????? ? ???????);
- `Platform-Core-Specification.md` (AR-005 ? ????? Capability ???????????? ??? ????????? Platform Core, informs that this facade must be self-sufficient).

### Required code context

- `CapabilityDiscovery` (STAGE3-009);
- `DependencyGraphValidator` (STAGE3-010);
- `CapabilityRegistrationService` (STAGE3-012);
- `CapabilityLifecycleManager` (STAGE3-013);
- `CapabilityContributionCatalogs` (STAGE3-011);
- `CapabilityRegistry` (STAGE3-007).

### Allowed code scope

- `tmp-capability-engine/src/main/java/com/tmp/capability/api/CapabilityEngine.java` (new ? interface);
- `tmp-capability-engine/src/main/java/com/tmp/capability/api/CapabilityEngineStatus.java` (new ? record);
- `tmp-capability-engine/src/main/java/com/tmp/capability/DefaultCapabilityEngine.java` (new ? implementation, internal package `com.tmp.capability`, not `.api`);
- `tmp-capability-engine/src/test/java/com/tmp/capability/DefaultCapabilityEngineTest.java` (new).

### Forbidden

- any access-decision logic ("?? ????????? ??????? ? ??????? ??????????? ????????????");
- exposing internal collaborator types (`CapabilityRegistrationService`, etc.) through the interface ? only `.api` types in method signatures.

### Implementation requirements

- `CapabilityEngine` interface: `void discoverAndRegisterAll(); void activateAll(); void deactivate(CapabilityId id); void stopAll(); Optional<CapabilityDescriptor> findById(CapabilityId id); List<CapabilityDescriptor> registeredCapabilities(); CapabilityLifecycleState stateOf(CapabilityId id); List<PermissionDescriptor> activePermissions(); List<CommandDescriptor> activeCommands(); List<ViewDescriptor> activeViews(); List<NavigationContribution> activeNavigation(); CapabilityEngineStatus status();`
- `CapabilityEngineStatus(int discoveredCount, int registeredCount, int activeCount, int failedCount)` ? matches the minimal technical UI visibility requirement (counts + per-capability listing via `registeredCapabilities()`/`stateOf`);
- `DefaultCapabilityEngine` wires the four internal collaborators; `discoverAndRegisterAll()` = discover ? validate dependencies (topological order) ? register each in order (STAGE3-012) ? initialize each in order (STAGE3-013); `activateAll()` delegates to the lifecycle manager.

### Public contracts that may change

- New public types only (`CapabilityEngine`, `CapabilityEngineStatus`); no change to any Stage 1/2 contract.

### Acceptance criteria

- [ ] facade correctly sequences discovery ? validation ? registration ? initialization ? activation for a multi-capability dependency graph;
- [ ] `activePermissions()`/`activeCommands()`/`activeViews()`/`activeNavigation()` reflect only currently-active capabilities' contributions;
- [ ] `status()` counts match actual registry/catalog state at call time;
- [ ] no method on the interface exposes an internal (non-`.api`) type.

### Required tests

- `DefaultCapabilityEngineTest`: end-to-end discover?register?initialize?activate with 2+ capabilities (one depending on the other); active-only queries exclude deactivated capability's contributions; status counts correct at each lifecycle stage; deactivate then re-query catalogs shows contributions removed.

### Verification commands

```bash
mvn -q -pl :tmp-capability-engine test -Dtest=DefaultCapabilityEngineTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A stable, minimal public `CapabilityEngine` API ? the only type external modules and the bootstrap layer are allowed to depend on for capability orchestration.

---

## STAGE3-015 ? Spring Boot auto-configuration and Platform Core component registration

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE3-014
**Module:** tmp-capability-engine

### Goal

?????????? Capability Engine ? Spring Boot ????? auto-configuration ? ???????????????? ??? ??? ???????????? `PlatformComponent` ? Platform Core, ???????? ??????????? ??????? `DocumentEngineAutoConfiguration`/`DocumentEnginePlatformRegistrar`.

### Required documents

- `Platform-Core-Specification.md` ("?????????? ?????????" ? ?????? ???????? `PlatformComponent`);
- Stage 2 precedent: `DocumentEngineAutoConfiguration.java`, `DocumentEnginePlatformRegistrar.java` (structural template).

### Required code context

- `CapabilityEngine`, `DefaultCapabilityEngine` (STAGE3-014);
- `com.tmp.core.api.component.PlatformComponent`, `PlatformComponentMetadata`, `ComponentType` (Stage 1 ? note: the Capability Engine infrastructural component registers with `ComponentType.SERVICE` since it is infrastructure, not a business capability instance; `ComponentType.CAPABILITY` remains unused by this Stage, documented in Javadoc to avoid ambiguity for later stages).

### Allowed code scope

- `tmp-capability-engine/src/main/java/com/tmp/capability/CapabilityEngineAutoConfiguration.java` (new);
- `tmp-capability-engine/src/main/java/com/tmp/capability/CapabilityEnginePlatformComponent.java` (new ? adapts `DefaultCapabilityEngine` to `PlatformComponent`: `initialize()` calls `discoverAndRegisterAll()`, `start()` calls `activateAll()`, `stop()` calls `stopAll()`);
- `tmp-capability-engine/src/test/java/com/tmp/capability/CapabilityEngineAutoConfigurationTest.java` (new).

### Forbidden

- registering more than one `CapabilityEngine`/`PlatformComponent` bean;
- any dependency on `tmp-ui-shell` or `tmp-bootstrap-app` from this module.

### Implementation requirements

- `@AutoConfiguration` class exposes exactly one `CapabilityEngine` bean (`DefaultCapabilityEngine`) built from an injected `List<Capability>` (Spring-discovered beans) plus `PlatformCore` and `DocumentEngine` beans;
- `CapabilityEnginePlatformComponent` is registered into `PlatformCore` via `@PostConstruct`, mirroring `DocumentEnginePlatformRegistrar` exactly (same pattern, adapted class names);
- component metadata id fixed as a constant, e.g. `"capability-engine"`.

### Public contracts that may change

- None.

### Acceptance criteria

- [ ] Spring context (module-level slice test or `ApplicationContextRunner`) contains exactly one `CapabilityEngine` bean;
- [ ] the component is registered into `PlatformCore.platformRegistry()` after context startup;
- [ ] `initialize()`/`start()`/`stop()` on the adapter correctly delegate to `discoverAndRegisterAll()`/`activateAll()`/`stopAll()`.

### Required tests

- `CapabilityEngineAutoConfigurationTest`: exactly one `CapabilityEngine` bean present; component registered in `PlatformCore`; adapter lifecycle delegation verified with a test `Capability` bean.

### Verification commands

```bash
mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityEngineAutoConfigurationTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Capability Engine is a properly auto-configured, singly-registered Platform Core component, ready for bootstrap wiring.

---

## STAGE3-016 ? Sample technical Capability (end-to-end fixture, no business logic)

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE3-015
**Module:** tmp-capability-engine

### Goal

??????????? sample technical Capability, ??????????? discovery, dependencies (???? Capability, ???? ??????? ?? ??????), lifecycle ? ??? ???????????? contribution types (??????? ???? document contribution ????? ????????? API Document Engine), ??? ??????-?????? ? ??? ?????????? ????????? Warehouse/Production/Order/Cutting.

### Required documents

- `Capability-Engine-Specification.md` (explicit sample-capability constraints from the governing task brief §26).

### Required code context

- `Capability` SPI, `CapabilityDescriptor` builder (STAGE3-006);
- `DocumentProcessor` (Document Engine public API);
- `CapabilityEngineAutoConfiguration` (STAGE3-015).

### Allowed code scope

- `tmp-capability-engine/src/main/java/com/tmp/capability/sample/SampleTechnicalCapability.java` (new);
- `tmp-capability-engine/src/main/java/com/tmp/capability/sample/SampleDependentTechnicalCapability.java` (new ? declares a dependency on `SampleTechnicalCapability`);
- `tmp-capability-engine/src/main/java/com/tmp/capability/sample/SampleTechnicalDocumentProcessor.java` (new ? trivial processor, no business rules);
- `tmp-capability-engine/src/main/java/com/tmp/capability/sample/SampleTechnicalService.java` (new ? trivial public service interface + implementation used to prove cross-capability service resolution);
- `tmp-capability-engine/src/test/java/com/tmp/capability/sample/SampleTechnicalCapabilityIntegrationTest.java` (new).

### Forbidden

- any business/domain naming or behavior resembling Warehouse/Production/Order Management/Cutting Optimization;
- registration of these sample beans outside test/sample scope reaching production `tmp-bootstrap-app` navigation as if it were a real module (bootstrap wiring in STAGE3-017 explicitly labels this as a technical diagnostic capability, not a workplace module).

### Implementation requirements

- `SampleTechnicalCapability`: no dependencies; contributes one permission, one command, one view, one navigation entry, one setting, one event descriptor, one document contribution (`SampleTechnicalDocumentProcessor`, type id e.g. `"sample.technical.document"`), one public service contribution (`SampleTechnicalService`);
- `SampleDependentTechnicalCapability`: declares a `DependencyDescriptor` on `SampleTechnicalCapability`'s id with a compatible minimum version; resolves `SampleTechnicalService` through the Platform Core `ServiceRegistry` (public lookup only, never a direct reference to the other capability's internals) inside `onActivate()`, proving cross-capability public-API-only interaction (ADR-003);
- `SampleTechnicalDocumentProcessor`: minimal no-op `DocumentProcessor` implementation (validate/onPost/onUnpost/onClose/onDelete do nothing beyond returning), clearly Javadoc'd as a technical fixture.

### Public contracts that may change

- None (these are internal sample implementations of existing `.api` contracts).

### Acceptance criteria

- [x] both sample capabilities discover, validate, register, initialize and activate successfully together;
- [x] the dependent capability activates strictly after its dependency;
- [x] the dependent capability successfully resolves the public service exposed by its dependency exclusively through Platform Core's `ServiceRegistry`;
- [x] the document type contributed by the sample capability is registered and creatable through `DocumentEngine.createDocument` using only the Document Engine public API.

### Required tests

- `SampleTechnicalCapabilityIntegrationTest`: full discover?register?initialize?activate for both sample capabilities; dependency order assertion; service resolution assertion; document creation through `DocumentEngine` for the contributed type; deactivation of the independent capability rejected while the dependent is active; deactivation succeeds after the dependent is stopped/deactivated first.

### Verification commands

```bash
mvn -q -pl :tmp-capability-engine test -Dtest=SampleTechnicalCapabilityIntegrationTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A complete, non-business, end-to-end proof that a new Capability can be discovered, validated, registered, initialized and activated using only public APIs, satisfying the Stage 3 Manifest exit criterion in an automated test.

---

## STAGE3-017 ? Bootstrap integration and minimal technical capability status UI

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE3-016
**Module:** tmp-bootstrap-app, tmp-ui-shell

### Goal

?????????? `tmp-capability-engine` ? `tmp-bootstrap-app` ? ???????? ??????????? ??????????? ?????? (discovered/active count, ?????? id ? state sample Capability) ? ???????????? ??????????? ??????, ??? ???????? ??????? ???? ??????-???????.

### Required documents

- `UI-UX-Specification.md` ("?????????" ? ????????? ???????? ????????????? ?? ????????? ?????????????????? Capability, ?? ?????? ????????? ? ??? Stage 3 scope);
- Stage 1/2 precedent: `DesktopBootstrap.java` (`formatDocumentPanel` pattern), `JavaFxShellLauncher`/`EmptyMainShell` status label wiring.

### Required code context

- `DesktopBootstrap.java`, `EmptyMainShell`/`JavaFxShellLauncher` (existing, from `tmp-ui-shell`);
- `com.tmp.capability.api.CapabilityEngine`, `CapabilityEngineStatus` (STAGE3-014).

### Allowed code scope

- `tmp-bootstrap-app/src/main/java/com/tmp/bootstrap/DesktopBootstrap.java` (modify ? add capability status formatting, additive only, do not remove existing document panel logic);
- `tmp-bootstrap-app/pom.xml` (add `tmp-capability-engine` dependency);
- `tmp-bootstrap-app/src/test/java/com/tmp/bootstrap/CapabilityEngineBeanLookupTest.java` (new, mirrors `DocumentEngineBeanLookupTest`).

### Forbidden

- business workplace screens;
- ui-shell dependency on `tmp-capability-engine` or `tmp-core`/`tmp-document` internals (architecture rule from Stage 1/2 preserved ? only bootstrap bridges plain strings to the shell, exactly like the existing document panel).

### Implementation requirements

- `DesktopBootstrap.main()` fetches the `CapabilityEngine` bean and appends a formatted technical status block (discovered count, active count, and the sample capabilities' ids + states) to what is passed into `JavaFxShellLauncher.launch(...)`, following the exact `formatDocumentPanel` precedent (a static formatting method, no business logic, no FXML changes required since the shell already renders arbitrary status text);
- exactly one `CapabilityEngine` bean resolvable from the Spring context (verified by the new test, mirroring `DocumentEngineBeanLookupTest`).

### Public contracts that may change

- None.

### Acceptance criteria

- [x] `tmp-bootstrap-app` compiles and starts with `tmp-capability-engine` on the classpath;
- [x] exactly one `CapabilityEngine` bean is resolvable;
- [x] the technical status text includes discovered/active counts and the sample capability ids/states;
- [x] `tmp-ui-shell` has zero new dependency on Capability Engine types (architecture rule preserved, verified in STAGE3-018).

### Required tests

- `CapabilityEngineBeanLookupTest`: single bean lookup; `DesktopBootstrap` formatting helper unit-testable in isolation (extracted static method, matching `formatDocumentPanel` test-ability precedent).

### Verification commands

```bash
mvn -q -pl :tmp-bootstrap-app test -Dtest=CapabilityEngineBeanLookupTest,SpringContextSmokeTest,DocumentEngineBeanLookupTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

The packaged desktop application exposes Capability Engine's technical status alongside the existing Platform Core/Document Engine status, with no UI-layer coupling violations.

---

## STAGE3-018 ? Stage 3 architecture tests

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE3-017
**Module:** tmp-architecture-tests

### Goal

????????????? ????????????? ??????? Capability Engine ? ArchUnit-??????, ?????????? `Stage1PlatformCoreArchitectureTest`/`Stage2DocumentEngineArchitectureTest`, ??? ?????????? ???????????? ??????.

### Required documents

- Governing task brief §7 "Architecture" required-test list;
- `Capability-Engine-Specification.md` ("??? ?? ?????? ? Capability Engine"; "???????????").

### Required code context

- `Stage1PlatformCoreArchitectureTest.java`, `Stage2DocumentEngineArchitectureTest.java` (structural precedent, exact style to follow).

### Allowed code scope

- `tmp-architecture-tests/src/test/java/com/tmp/architecture/Stage3CapabilityEngineArchitectureTest.java` (new);
- `tmp-architecture-tests/pom.xml` (add `tmp-capability-engine` dependency).

### Forbidden

- modifying any existing Stage 0/1/2 architecture test rule.

### Implementation requirements

Rules (ArchUnit, `noClasses()...should()...because(...)` style):

- `capabilityEngineDoesNotDependOnBusinessModules` ? no class in `com.tmp.capability..` depends on `com.tmp.order..`, `com.tmp.warehouse..`, `com.tmp.production..`, `com.tmp.cutting..`, `com.tmp.analytics..`, `com.tmp.security..`;
- `capabilityEngineUsesOnlyCorePublicApi` ? no class in `com.tmp.capability..` depends on `com.tmp.core..` outside `com.tmp.core.api..`;
- `capabilityEngineUsesOnlyDocumentPublicApi` ? no class in `com.tmp.capability..` depends on `com.tmp.document..` outside `com.tmp.document.api..`;
- `externalModulesUseOnlyCapabilityPublicApi` ? no class outside `com.tmp.capability..` depends on `com.tmp.capability..` outside `com.tmp.capability.api..`;
- `platformCoreDoesNotDependOnCapabilityEngine` ? no class in `com.tmp.core..` depends on `com.tmp.capability..`;
- `documentEngineDoesNotDependOnCapabilityEngine` ? no class in `com.tmp.document..` depends on `com.tmp.capability..`;
- `uiShellDoesNotDependOnCapabilityEngine` ? no class in `com.tmp.ui..` depends on `com.tmp.capability..`;
- `sampleCapabilityUsesOnlyPublicApis` ? no class in `com.tmp.capability.sample..` depends on `com.tmp.core..` outside `com.tmp.core.api..`, nor on `com.tmp.document..` outside `com.tmp.document.api..`.

### Public contracts that may change

- None.

### Acceptance criteria

- [x] all eight rules pass against the current codebase;
- [x] `mvn -q verify -DskipITs` runs Stage 0-3 architecture tests together with no failures;
- [x] no existing Stage 0/1/2 architecture rule is weakened or removed.

### Required tests

- `Stage3CapabilityEngineArchitectureTest` (the eight rules above).

### Verification commands

```bash
mvn -q -pl :tmp-architecture-tests test -Dtest=Stage3CapabilityEngineArchitectureTest,Stage0ArchitectureBaselineTest,Stage1PlatformCoreArchitectureTest,Stage2DocumentEngineArchitectureTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Automated, permanent enforcement of every module-boundary rule mandated for Stage 3.

---

## STAGE3-019 ? PostgreSQL Testcontainers integration test for document contribution

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE3-016
**Module:** tmp-capability-engine

### Goal

??????????? ???????? ?????????????? ????????? ??????????? document contribution ????? Document Engine ?? PostgreSQL (Testcontainers), ? ?? ?????? ?? H2/fake-?????????, ???????????? ? unit-?????? STAGE3-012/016.

### Required documents

- Governing task brief §30 (PostgreSQL Testcontainers only where document contribution + real transactional check is required);
- Stage 2 precedent: `DocumentEnginePostgresIntegrationIT` (structural template for Testcontainers setup in this codebase).

### Required code context

- `DocumentEnginePostgresIntegrationIT.java` (Testcontainers bootstrap pattern);
- `SampleTechnicalCapability`/`SampleTechnicalDocumentProcessor` (STAGE3-016);
- `CapabilityRegistrationService` (STAGE3-012).

### Allowed code scope

- `tmp-capability-engine/src/test/java/com/tmp/capability/CapabilityEngineDocumentPostgresIntegrationIT.java` (new).

### Forbidden

- removing or weakening the existing H2/fake-based unit tests;
- introducing a new Testcontainers image/version not already used by `tmp-document-engine`/`tmp-infra-db`.

### Implementation requirements

- Spin up the same PostgreSQL Testcontainers configuration already used by `tmp-document-engine`'s ITs (reuse Flyway migrations, real `DocumentEngine`/JDBC adapters, real `DataSource`);
- register `SampleTechnicalCapability` through the full `CapabilityEngine`/`CapabilityRegistrationService` path against this real `DocumentEngine`;
- verify: document type persisted in `documents.document_types`; a document of the contributed type can be created, posted, and queried; a deliberate registration failure (duplicate document type pre-existing in the DB) leaves neither a DB row nor an active Capability Engine registration (full-stack rollback proof, not just in-memory).

### Public contracts that may change

- None.

### Acceptance criteria

- [x] real PostgreSQL-backed document type registration succeeds through the full Capability Engine path;
- [x] document lifecycle operations succeed against the real database for the contributed type;
- [x] duplicate-type registration failure leaves no DB row and no Capability Engine registration (verified via a fresh query, not assumption).

### Required tests

- `CapabilityEngineDocumentPostgresIntegrationIT` (the three scenarios above).

### Verification commands

```bash
mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityEngineDocumentPostgresIntegrationIT
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Verified, real-database proof of atomic document contribution registration and rollback, closing the one required Testcontainers scenario for this Stage.

---

## STAGE3-020 ? Concurrency tests (registration race, activation/deactivation race, snapshot safety)

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE3-013
**Module:** tmp-capability-engine

### Goal

??????? ???????????? concurrency-???????? Stage 3, ?? ???????? ??????? ? STAGE3-007/012/013 (??? ??????? ??????????? ???????? ?? ?????? concurrency-????? ??? ???????; ????? ?????????? ???????????, ????? ??????? ??????????: activation-vs-deactivation race ? ???????????? read-only snapshot ?? ????? lifecycle-?????????).

### Required documents

- Governing task brief §7 "Concurrency" required-test list.

### Required code context

- `CapabilityLifecycleManager` (STAGE3-013);
- `CapabilityRegistry` (STAGE3-007);
- `DefaultPlatformCoreRegistrationTest` (Stage 1, precedent for deterministic concurrency test structure using fixed thread counts and `CountDownLatch`/`ExecutorService`).

### Allowed code scope

- `tmp-capability-engine/src/test/java/com/tmp/capability/lifecycle/CapabilityLifecycleConcurrencyTest.java` (new).

### Forbidden

- flaky/non-deterministic sleep-based synchronization (must use latches/barriers, matching Stage 1 precedent);
- weakening any existing lock/synchronization in production code to make a test pass.

### Implementation requirements

- Test 1: N threads attempt to register the same capability id concurrently ? exactly one succeeds, others fail deterministically, no partial state afterward;
- Test 2: one thread calls `activateAll()`/`activate` while another concurrently calls `deactivate` on the same capability ? the outcome is deterministic given the lifecycle manager's single synchronization boundary (no `ACTIVE` capability with incomplete contributions is ever observable, and no `ConcurrentModificationException` is thrown);
- Test 3: a reader thread repeatedly calls `registeredCapabilities()`/`activeCommands()` (or equivalent catalog snapshot methods) while a writer thread registers/deactivates capabilities ? reader never observes a `ConcurrentModificationException` and never observes a torn/partial snapshot (each snapshot is a valid state that existed at some point in time).

### Public contracts that may change

- None.

### Acceptance criteria

- [x] duplicate concurrent registration: exactly one winner, deterministic;
- [x] activation-vs-deactivation race: no exception leaks a partial state, deterministic final state per run;
- [x] read-only snapshot reads during concurrent lifecycle changes never throw `ConcurrentModificationException`;
- [x] no `ACTIVE` capability is ever observed with contributions missing from its declared descriptor.

### Required tests

- `CapabilityLifecycleConcurrencyTest` (the three scenarios above, each run with a fixed, repeatable thread/iteration count).

### Verification commands

```bash
mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityLifecycleConcurrencyTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Deterministic proof that Capability Engine's shared state survives concurrent registration and lifecycle operations without corruption.

---

## STAGE3-021 ? Final Stage 3 verification gate

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE3-001..STAGE3-020
**Module:** cross-stage

### Goal

????????? ????????? ??????????? ??????????? Stage 3 ?????? exit criteria `STAGE-3-CAPABILITY-ENGINE.md`, ??????? package profile ? ?????? ?????? `TMP.exe`, ??? ???????? ? Stage 4.

### Required documents

- `STAGE-3-CAPABILITY-ENGINE.md` (exit criteria: "A Capability can be registered and initialized without modifying Platform Core");
- `RUN-DEVELOPMENT.md`.

### Required code context

- full reactor; packaged application.

### Allowed code scope

- development-control documentation only, unless a last-minute defect fix is required within Stage 3 scope (in which case it is logged as a residual defect fix, not a new feature).

### Forbidden

- Stage 4 ? Security features;
- any new Capability Engine feature not already covered by STAGE3-001..020.

### Implementation requirements

- `mvn clean verify` (full reactor, all stages);
- `mvn clean verify -Ppackage` (jpackage app-image build);
- manual run of `dist/jpackage/TMP/TMP.exe` confirming: Spring context starts; PostgreSQL/Flyway operational; Platform Core `STARTED`; Document Engine available; Capability Engine registered and started; sample technical Capability discovered and `ACTIVE`; technical UI shows current capability status; application closes cleanly; capability lifecycle stops in reverse order; no hidden startup/shutdown errors in logs.

### Public contracts that may change

- None.

### Acceptance criteria

- [x] `mvn clean verify` PASSED for the full reactor (Stage 0-3 tests all green);
- [x] `mvn clean verify -Ppackage` PASSED;
- [x] all Stage 3 exit criteria in `STAGE-3-CAPABILITY-ENGINE.md` confirmed;
- [x] manual `TMP.exe` run confirms every item listed above;
- [x] Stage 3 not declared complete solely because code compiles and one happy-path test passes.

### Required tests

- full stage verification suite (all STAGE3-* automated tests + architecture tests + Testcontainers ITs).

### Verification commands

```bash
mvn clean verify
mvn clean verify -Ppackage
```

Manual: `dist/jpackage/TMP/TMP.exe`

### Documentation updates

- STATUS; WORK-QUEUE; IMPLEMENTATION-LOG; VERIFICATION-LOG; BLOCKERS (if any residual defect surfaces).

### Expected result

Stage 3 fully verified end-to-end; `STATUS.md` updated to `Stage 3: DONE 100%`; explicit stop before Stage 4 per user instruction.

---

## STAGE3-022 ? Stage 3 acceptance rework (BLK-014)

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE3-021
**Module:** `tmp-platform-core`, `tmp-document-engine`, `tmp-capability-engine`

### Goal

????????? ??????????? ??????? acceptance review: ????????? ????????? ??????????? Capability ? compensation handles, ?????????? ??????????? ? lifecycle failure handling, reversible public API Stage 1?2.

### Required documents

- `STAGE-3-CAPABILITY-ENGINE.md`;
- `BLOCKERS.md` (`BLK-014`).

### Implementation requirements

- Owner-aware reversible registrations (`ServiceRegistration`, `CapabilityRegistry.unregister`, `DocumentProcessorRegistration`);
- Atomic registration with reverse-order compensation; original exception preserved; compensation failures suppressed;
- Deactivation removes commands/views/navigation/services/processor ops/events/settings; preserves existing documents;
- Lifecycle: STOPPED/DEACTIVATED only after successful callbacks; FAILED on error; `stopAll` continues with suppressed errors;
- Capability Engine tracks event subscription handles;
- Mandatory acceptance tests per user acceptance review list.

### Acceptance criteria

- [x] No test documents partial external state as acceptable;
- [x] Registration failure at each contribution step rolls back all internal and external state;
- [x] Retry after rollback succeeds;
- [x] Deactivation acceptance tests pass;
- [x] Lifecycle failure acceptance tests pass;
- [x] PostgreSQL IT covers document contribution lifecycle on deactivation;
- [x] `BLK-014` registered and resolved.

### Required tests

- `CapabilityRegistrationServiceTest` (extended);
- `CapabilityDeactivationAcceptanceTest`;
- `CapabilityLifecycleFailureAcceptanceTest`;
- `DefaultServiceRegistryTest`, `DefaultCapabilityRegistryTest`, `DefaultDocumentProcessorRegistryTest`, `DefaultDocumentEngineRegistrationTest` (extended);
- `CapabilityEngineDocumentPostgresIntegrationIT` (deactivation scenario).

### Expected result

Stage 3 returned to IN_PROGRESS during rework; ready for `STAGE3-023` full re-verification.

---

## STAGE3-023 ? Re-verification gate after acceptance rework

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE3-022
**Module:** cross-stage

### Goal

????????? ?????? ??????????? Stage 3 ????? ?????????? `BLK-014`, ??? ???????? ? Stage 4.

### Verification commands

```bash
mvn clean verify
mvn clean verify -Ppackage
```

Manual: `dist/jpackage/TMP/TMP.exe`

### Acceptance criteria

- [x] `mvn clean verify` PASSED (full reactor);
- [x] `mvn clean verify -Ppackage` PASSED;
- [x] manual `TMP.exe` run PASSED (launched with `TMP_DB_*` + Docker PostgreSQL; exit 0);
- [x] Stage 3 re-closed at 100%; stop before Stage 4.

### Expected result

`STATUS.md` ? Stage 3 DONE 100%; `STAGE3-023` DONE.

---

## STAGE3-024 ? Lifecycle contribution cleanup (BLK-015)

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE3-023
**Module:** `tmp-capability-engine`

### Goal

????????? residual lifecycle cleanup defect: ??? initialize/activate/stop/deactivation failure ??????? ??? contributions; `DEACTIVATED` ?????? ????? ???????? ?????? cleanup; ?? ?????? ???????? exceptions; ???????????? unsubscribe/cleanup failures ??? suppressed.

### Implementation requirements

- ?????? `cleanupFailedCapability` / `cleanupContributions` ??? initialize, activation, stop, deactivation failures;
- Cleanup: event subscriptions, internal catalogs, public services, document processors, Platform Core capability metadata;
- Continue after cleanup step failures; preserve original lifecycle exception; attach cleanup failures as suppressed;
- `DEACTIVATED` only after successful callbacks and successful full cleanup; cleanup failure ? `FAILED`;
- `unsubscribeAll` must not silently swallow errors.

### Acceptance criteria

- [x] initialize failure removes public service, Document Processor, Platform Core metadata, internal catalogs;
- [x] independent Capability still becomes ACTIVE;
- [x] activation failure preserves original exception; cleanup errors suppressed; remaining cleanup steps execute;
- [x] deactivation cleanup failure ? FAILED (not DEACTIVATED); no stale service/subscription;
- [x] unsubscribe failure is observable;
- [x] stopAll continues reverse shutdown after cleanup failure;
- [x] PostgreSQL IT: failed init after document registration; new ops rejected; existing data preserved;
- [x] `BLK-015` RESOLVED.

### Verification commands

```bash
mvn clean verify
mvn clean verify -Ppackage
```

Manual: `dist/jpackage/TMP/TMP.exe`

### Expected result

Stage 3 re-verified; stop before Stage 4.

---

## STAGE3-025 ? Re-verification gate after BLK-015

**Status:** DONE
**Stage:** 3
**Depends on:** STAGE3-024
**Module:** cross-stage

### Goal

????????? ?????? ??????????? Stage 3 ????? ?????????? `BLK-015`, ??? ???????? ? Stage 4.

### Acceptance criteria

- [x] `mvn clean verify` PASSED (full reactor);
- [x] `mvn clean verify -Ppackage` PASSED;
- [x] manual `TMP.exe` run PASSED (alive with `TMP_DB_*` + Docker PostgreSQL);
- [x] Stage 3 re-closed at 100%; stop before Stage 4.

### Expected result

`STATUS.md` ? Stage 3 DONE 100%; stop before Stage 4.

---

# Stage 4 ? Security (decomposition)

## Design decisions fixed for this Stage

1. Module: `tmp-security` (new). Public API package: `com.tmp.security.api` (mirrors `com.tmp.capability.api` / `com.tmp.document.api`). Internal packages: `com.tmp.security.domain` (+ `com.tmp.security.domain.repository` ports), `com.tmp.security.application`, `com.tmp.security.persistence`, `com.tmp.security.capability`, `com.tmp.security` (auto-configuration + `PlatformComponent`). Identity/value-object types that other modules must reference at call sites (`UserId`, `RoleId`, `PermissionId`, `AuditEventId`, `SessionId`, `Login`, `DisplayName`) are defined directly in `com.tmp.security.api`, matching the precedent of `com.tmp.capability.api.CapabilityId`. Richer mutable-behaviour aggregates (`User`, `Role`, `PermissionDefinition`, `RoleAssignment`, `IndividualPermissionOverride`, `SecurityAuditEvent`) stay in `com.tmp.security.domain`, exposed to callers only through DTOs/services in `com.tmp.security.api`.
2. Persistence technology follows the Stage 2 precedent, **not** the Database Specification §13 JPA/Hibernate section literally: `tmp-document-engine` already uses plain `spring-boot-starter-jdbc` (`JdbcTemplate`) with hand-written Repository ports/adapters/mappers, no Hibernate anywhere in the reactor. `tmp-security` follows the same established pattern for consistency (Repository interface in Domain, `Jdbc*Repository` implementation in `com.tmp.security.persistence`, manual row-mapping, no JPA entities). This is a normal technical decision following existing in-repo precedent, not a deviation requiring a blocker.
3. Flyway: single global `classpath:db/migration` scan (existing `tmp-infra-db` configuration, unchanged) is shared by all modules; each module ships its own numbered scripts. Existing highest version is `V3` (`tmp-document-engine`); `tmp-capability-engine` has no persistence. Security's migration starts at `V4__security_schema.sql` in `tmp-security/src/main/resources/db/migration/`.
4. `PermissionId` format: `<area>.<resource>.<action>` (3 dot-separated lowercase segments, `[a-z][a-z0-9-]*` per segment), exactly as stated in the Security Specification's format rule and in the Stage 4 task's permission catalogue (`security.users.view`, `security.roles.assign`, `security.permissions.assign`, `security.audit.view`, etc.). The Security Specification's illustrative examples (`order.view`, `warehouse.issue` ? 2 segments) are informal shorthand from an earlier doc revision and do not override the explicit 3-segment rule stated in the same document and repeated in the Stage 4 task; validation implements the 3-segment rule. Not a blocker: the authoritative rule text is consistent across both sources, only the illustrative examples are imprecise.
5. Capability Engine integration: Security registers exactly one Spring bean implementing `com.tmp.capability.api.Capability` ("Security Administration Capability"), discovered the same way `SampleTechnicalCapability` is (constructor injection into `List<Capability>` in `CapabilityDiscovery`). Its `onInitialize/onActivate/onDeactivate/onStop` hooks are no-ops (it contributes only `PermissionDescriptor`/`CommandDescriptor`/`NavigationContribution`/`ViewDescriptor` metadata ? no `PublicServiceContribution`, no `DocumentContribution` ? Security's own services are consumed directly as ordinary Spring beans by `tmp-ui-shell`/`tmp-bootstrap-app`, exactly like `PlatformCore`/`DocumentEngine`/`CapabilityEngine` are today, **not** through the Capability Engine's public-service mechanism, because Security is itself a platform-level component, not a business Capability providing services to other Capabilities).
6. Permission-definition catalogue and "active" status: Security never reads Capability Engine internals. It uses only `CapabilityEngine.registeredCapabilities()` (full declared catalogue, any lifecycle state) + `CapabilityDescriptor.permissions()` to learn every declared `PermissionDescriptor`, and `CapabilityEngine.activePermissions()` (or `stateOf(id) == ACTIVE`) to know which are currently active. `Authorization.requirePermission()` denies whenever the given `PermissionId` is absent from `CapabilityEngine.activePermissions()`, regardless of role/individual grants (Stage 4 task §7/§11). No Capability Engine API change is needed for this; if a real gap is later found, a blocker will be raised rather than a workaround.
7. Startup ordering (no Capability Engine/Platform Core change needed): `DefaultLifecycleManager.startAll()` iterates registered `PlatformComponent`s in **registration order**, calling `initialize()` then `start()` on each before moving to the next (verified in `tmp-platform-core` source). `SecurityAutoConfiguration` declares `@AutoConfigureAfter(name = {"com.tmp.core.PlatformCoreAutoConfiguration", "com.tmp.infra.db.DatabaseAutoConfiguration", "com.tmp.capability.CapabilityEngineAutoConfiguration"})`, so Security's `@PostConstruct` component registrar runs after Capability Engine's, and Security's `PlatformComponent` therefore lands later in the registration-ordered map. Consequently, when `startAll()` reaches Security, Capability Engine's `initialize()` (discovery/registration) **and** `start()` (`activateAll()`) have already completed ? safe point to run permission-catalogue synchronization and bootstrap-administrator creation inside Security's own `initialize()`/`start()`. Security's own Capability bean is created eagerly by Spring because `CapabilityEngineAutoConfiguration.capabilityDiscovery(List<Capability> discoveredCapabilities)` depends on the full `Capability` bean collection ? ordinary Spring DI, unaffected by `@AutoConfigureAfter` (which only orders auto-configuration *class* processing, not bean instantiation).
8. UI screens (Login, Main Window, Access Denied, User Administration, Role Administration, Security Audit) are **all** implemented in `tmp-ui-shell` (FXML + Controller + ViewModel), never inside `tmp-security`. Rationale: (a) `tmp-security`'s allowed dependencies are limited to `com.tmp.core.api..`/`com.tmp.capability.api..` (Stage 4 task §4.10) ? it must not depend on JavaFX/`tmp-ui-shell`; (b) `tmp-ui-shell` has no such restriction and may freely depend on `com.tmp.security.api` (an "external module" per Stage 4 task §7, exactly as `tmp-bootstrap-app` already depends on `com.tmp.capability.api`/`com.tmp.document.api`); (c) `ViewDescriptor`/`NavigationContribution` are documented in `tmp-capability-engine` as pure metadata that intentionally does **not** reference any FXML/Controller/ViewModel class ("resolving this metadata into an actual screen is deferred to future UI stages") ? Stage 4 is that future stage, and the concrete FXML resource path ? screen-id mapping is owned entirely by `tmp-ui-shell`'s new Navigation Service (a small internal registry, not a new public contract). This keeps `tmp-ui-shell` as the only JavaFX-aware module (unchanged Stage 0?3 precedent: `EmptyMainShell`/`JavaFxShellLauncher` have zero business-module dependencies) while satisfying "Controller is not a Spring Bean" (FXMLLoader instantiates Controllers by reflection via `fx:controller`) and "ViewModel is created by Spring" (ViewModels become ordinary `@Bean`s inside a new `UiShellAutoConfiguration` in `tmp-ui-shell`, calling `com.tmp.security.api`/`com.tmp.capability.api` services). Navigation-item-to-permission gating convention (needed because `NavigationContribution`/`ViewDescriptor` carry no permission field): Security declares one `CommandDescriptor` per admin screen whose `commandId()` equals the corresponding `NavigationContribution.navigationId()` (e.g. both `"security.nav.users"`); the Navigation Service looks up that command among `CapabilityEngine.activeCommands()` and hides the navigation item unless `Authorization.hasPermission(...)` holds for every id in `requiredPermissionIds()`. This is a local `tmp-ui-shell` implementation convention, not a Capability Engine API change.
9. `JavaFxShellLauncher`/`JavaFxShellApplication` keep the existing "static hand-off" pattern (JavaFX requires a no-arg-constructible `Application` subclass, so Spring cannot construct it): `DesktopBootstrap` now looks up a `UiShellEntryPoint` bean (defined in `tmp-ui-shell`, exposing the Navigation Service + initial screen id) and passes it into `JavaFxShellLauncher.launch(...)` the same way it already passes `onStopCallback`/status strings, so `JavaFxShellApplication.start(Stage)` can build the real Login ? Main Window flow with full Spring-backed ViewModels.
10. Config: bootstrap administrator credentials are read via `@ConfigurationProperties(prefix = "tmp.security.bootstrap")` bound from `TMP_SECURITY_BOOTSTRAP_ADMIN_LOGIN` / `TMP_SECURITY_BOOTSTRAP_ADMIN_DISPLAY_NAME` / `TMP_SECURITY_BOOTSTRAP_ADMIN_PASSWORD` env vars (Spring relaxed binding), matching the existing `TMP_DB_*` ? `spring.datasource.*` convention in `tmp-bootstrap-app/application-package.yml`. No default/fallback password is ever hard-coded.
11. `BCryptPasswordHasher` (infrastructure adapter of the Domain `PasswordHasher` port) is the single implementation, backed by `org.springframework.security:spring-security-crypto:BCryptPasswordEncoder` (version managed transitively by the already-imported `spring-boot-dependencies` BOM ? no new version property needed). No `spring-security-core`, no servlet/web starter is added anywhere.
12. Login case-insensitive uniqueness is enforced at the database via a unique index on `lower(login)` (named `uk_users_login`, functional index), not a stored normalized column; the Domain `Login` value object preserves the user's original casing for display and trims/validates non-blank input only.
13. Audit is Security's own append-only table (`security.security_audit_events`), per the Stage 4 task's explicit table list. The Database Specification §14 "?????? Audit Service Platform Core" phrase is a non-binding recommendation ("?????????????... ???? ????????? ????????????? ??????") and Platform Core currently exposes no audit facility at all ? implementing Security's own audit inside its own schema is one of the two options the specification itself allows, and is what the Stage 4 task explicitly mandates. Not a conflict, not a blocker.
14. Out of scope, per explicit Stage 4 restrictions (§4.18) and confirmed absent from the Security Specification: LDAP/AD/OAuth/OIDC/JWT/2FA/email password recovery/external IdP/auto user lockout/password expiry/password history/remember-me/session timeout/network session. No such code, dependency, or table column is introduced anywhere in this Stage.

## STAGE4-001 ? Bootstrap `tmp-security` module and public API package skeleton

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE3-025
**Module:** tmp-security (new)

### Goal

??????? Maven-?????? `tmp-security`, ?????????? ??? ? root reactor ? `dependencyManagement`, ???????? ??????????? ?????? ?? `tmp-platform-core` ? `tmp-capability-engine` (????????? API) ???? `spring-boot-starter`/`spring-boot-starter-jdbc`/`spring-security-crypto`/test dependencies (JUnit, H2, Testcontainers postgresql ? mirroring `tmp-document-engine/pom.xml`), ??????? ?????? ????? `com.tmp.security.api` ? `package-info.java` ??? ??????? ?????? ?????????.

### Required documents

- `Security-Specification.md` (??????????; ???????? ????????);
- `TMP-Architecture-Decisions.md` ADR-001..003, ADR-019 (module boundaries, public-API-only interaction);
- this file's "Design decisions" §1?2, §11 above.

### Required code context

- `tmp-document-engine/pom.xml` as structural template (module depending only on `tmp-platform-core` public API + `spring-boot-starter-jdbc`);
- root `pom.xml` (`<modules>`, `<dependencyManagement>`).

### Allowed code scope

- root `pom.xml` (`<modules>` entry for `tmp-security`, `<dependencyManagement>` entry);
- `tmp-security/pom.xml` (new);
- `tmp-security/src/main/java/com/tmp/security/api/package-info.java` (new, documents package purpose only).

### Forbidden

- any interface/class beyond `package-info.java`;
- dependency on any module other than `tmp-platform-core`, `tmp-capability-engine` (test scope may add JUnit/H2/Testcontainers/ArchUnit per parent `dependencyManagement`);
- adding `tmp-security` dependency to `tmp-ui-shell`/`tmp-bootstrap-app`/`tmp-architecture-tests` yet (later tasks).

### Implementation requirements

- `tmp-security/pom.xml`: `<parent>` = `tmp-parent`; dependencies = `tmp-platform-core`, `tmp-capability-engine`, `spring-boot-starter`, `spring-boot-starter-jdbc`, `spring-security-crypto` (no explicit version ? BOM-managed), `tmp-infra-db` (for shared datasource/profile convention, matching `tmp-document-engine`), test-scope `spring-boot-starter-test`, `junit-jupiter`, `h2`, `testcontainers` (`junit-jupiter`, `postgresql`), `spotbugs-annotations` (`provided`, matching `tmp-document-engine`);
- add module to root `pom.xml` `<modules>` (after `tmp-capability-engine`, before `tmp-bootstrap-app`) and to `<dependencyManagement>`;
- no other production code in this task.

### Public contracts that may change

- none exist yet; this task only creates the module shell.

### Acceptance criteria

- [x] `mvn -q -DskipTests validate` passes for the full reactor with the new module present;
- [x] `mvn -q -pl :tmp-security compile` passes with zero business logic;
- [x] module has no dependency other than `tmp-platform-core`, `tmp-capability-engine`, declared technology starters.

### Required tests

- none (pure structural task, matching STAGE1-001/STAGE2-001/STAGE3-001 precedent).

### Verification commands

```bash
mvn -q -DskipTests validate
mvn -q -pl :tmp-security compile
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

`tmp-security` exists in the reactor, compiles, and has zero implementation.

---

## STAGE4-002 ? Identity value objects: `UserId`, `RoleId`, `PermissionId`, `AuditEventId`, `SessionId`, `Login`, `DisplayName`

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-001
**Module:** tmp-security

### Goal

?????????? immutable value objects ???????????? ? `com.tmp.security.api`, ??????? ??????-????????? `PermissionId` (`<area>.<resource>.<action>`).

### Required documents

- `Security-Specification.md` (????? ? ?????? ??????????????; ????????????);
- Stage 4 task §5 (???????? value objects, ?????????? ?????????????? `PermissionId` ????? ???????????);
- this file's "Design decisions" §4, §12 above.

### Required code context

- `com.tmp.capability.api.CapabilityId` (style precedent: immutable String wrapper, static factory, `equals`/`hashCode`/`toString`).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/api/UserId.java` (new);
- `tmp-security/src/main/java/com/tmp/security/api/RoleId.java` (new);
- `tmp-security/src/main/java/com/tmp/security/api/PermissionId.java` (new);
- `tmp-security/src/main/java/com/tmp/security/api/AuditEventId.java` (new);
- `tmp-security/src/main/java/com/tmp/security/api/SessionId.java` (new);
- `tmp-security/src/main/java/com/tmp/security/api/Login.java` (new);
- `tmp-security/src/main/java/com/tmp/security/api/DisplayName.java` (new);
- matching test classes under `tmp-security/src/test/java/com/tmp/security/api/`.

### Forbidden

- any domain aggregate/entity logic;
- any persistence/Spring annotation on these types.

### Implementation requirements

- `UserId`/`RoleId`/`AuditEventId`/`SessionId`: immutable `UUID`-backed wrappers, static factory `of(UUID)` + `generate()` (random), `equals`/`hashCode`/`toString`;
- `PermissionId`: immutable `String`-backed wrapper; `of(String)` validates against `^[a-z][a-z0-9-]*\.[a-z][a-z0-9-]*\.[a-z][a-z0-9-]*$`, throws `IllegalArgumentException` with precise message otherwise; no setter, no mutation ? identifiers are immutable by construction (registration-time immutability is an application-layer invariant, enforced in STAGE4-006/017, not by this type);
- `Login`: immutable `String`-backed wrapper; `of(String)` trims, rejects blank/null, rejects length > 128, preserves original case; documents that DB-level uniqueness is case-insensitive (Design decision §12) but this type does not itself lowercase;
- `DisplayName`: immutable `String`-backed wrapper; `of(String)` trims, rejects blank/null, rejects length > 255.
- Every type's Javadoc states it carries no password/credential data.

### Public contracts that may change

- new public types only (`UserId`, `RoleId`, `PermissionId`, `AuditEventId`, `SessionId`, `Login`, `DisplayName`); nothing existing changes.

### Acceptance criteria

- [x] valid inputs construct successfully for every type;
- [x] `PermissionId` accepts exactly the 12 catalogue ids from Stage 4 task §7 and rejects 1-segment/2-segment/4-segment/uppercase/blank input;
- [x] blank/null input rejected for every type with `IllegalArgumentException`;
- [x] `equals`/`hashCode` consistent with wrapped value; `toString` never leaks anything beyond the wrapped identity value.

### Required tests

- `UserIdTest`, `RoleIdTest`, `AuditEventIdTest`, `SessionIdTest`: generate/of, null/equals/hashCode.
- `PermissionIdTest`: all 12 catalogue ids accepted; malformed formats rejected (missing segment, extra segment, uppercase, digit-leading segment, blank).
- `LoginTest`: valid, blank/null rejected, over-length rejected, case preserved.
- `DisplayNameTest`: valid, blank/null rejected, over-length rejected.

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=UserIdTest,RoleIdTest,PermissionIdTest,AuditEventIdTest,SessionIdTest,LoginTest,DisplayNameTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Stable, fully-tested identity value objects usable by every later Domain/Application/API type.

---

## STAGE4-003 ? `PasswordHash` value object and `PasswordHasher` domain port

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-002
**Module:** tmp-security

### Goal

?????????? `PasswordHash` (??????? ?? ???????? plaintext, ?????????? `toString`) ? ???? `PasswordHasher` (Domain-?????????, ??? ?????? ? BCrypt/Spring), ?? ??????????? ?????? ??????? ? DTO/log/audit.

### Required documents

- `Security-Specification.md` (??????);
- Stage 4 task §5, §9 (password never a plaintext field; hash differs from plaintext; port abstraction implied by "Domain ?? ??????? ?? Spring/JDBC/persistence/JavaFX");
- Database Specification §13 (Domain independent of the persistence technology ? same principle applied to the hashing technology).

### Required code context

- none beyond STAGE4-002 value objects (self-contained).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/domain/PasswordHash.java` (new);
- `tmp-security/src/main/java/com/tmp/security/domain/PasswordHasher.java` (new, port interface);
- `tmp-security/src/main/java/com/tmp/security/domain/package-info.java` (new);
- matching tests under `tmp-security/src/test/java/com/tmp/security/domain/`.

### Forbidden

- importing `org.springframework.security.*`, `jakarta.persistence.*`, `javafx.*` in this package;
- exposing the wrapped hash string via any public getter without an explicit, clearly-named accessor documented as infrastructure-only.

### Implementation requirements

- `PasswordHash`: immutable wrapper over a non-blank hash `String`; static factory `of(String encodedHash)` (used by infrastructure adapters only, never by application code with plaintext); `value()` accessor documented as "infrastructure-only, never logged/audited/serialized"; `toString()` returns a fixed redacted marker (e.g. `"PasswordHash[REDACTED]"`), never the hash itself; `equals`/`hashCode` based on the wrapped value (needed for persistence round-trip tests only, not for business comparison).
- `PasswordHasher` port: `PasswordHash hash(char[] plaintextPassword)`; `boolean matches(char[] plaintextPassword, PasswordHash hash)`. Uses `char[]` (not `String`) for plaintext parameters so callers can zero the array after use; Javadoc documents this intent explicitly.

### Public contracts that may change

- none exist yet; new internal Domain types only (not in `com.tmp.security.api`).

### Acceptance criteria

- [ ] `PasswordHash.toString()` never contains the wrapped value;
- [ ] `PasswordHash` has no method that returns the raw value under an easily-misused name (only a clearly infrastructure-flagged accessor);
- [ ] `PasswordHasher` is a pure interface, zero implementation, zero dependency beyond `java.*`.

### Required tests

- `PasswordHashTest`: construction, `toString()` redaction (given several distinct hash values, assert none appear in `toString()`), equality.

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=PasswordHashTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A safe password-hash carrier and a Domain-owned hashing port ready for a BCrypt adapter (STAGE4-015) and the `User` aggregate (STAGE4-004).

---

## STAGE4-004 ? `User` aggregate, `UserStatus`, `UserRepository` port, domain exceptions

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-003
**Module:** tmp-security

### Goal

??????????? immutable-snapshot `User` aggregate (????????, ????? ??????/hash, ?????????? ????????) ?? ????????? `ACTIVE`/`DELETED`, ??? ??????????? ????????, ? Domain repository port.

### Required documents

- `Security-Specification.md` (????????????; ??????);
- Stage 4 task §5 (?????????? ?????????; ?????? ??????????? ????????; ????????? ?????????? ????????????);
- Database Specification §5 (`id/created_at/updated_at/version/created_by/updated_by`), §7 (Optimistic Locking).

### Required code context

- `PasswordHash` (STAGE4-003); `UserId`/`Login`/`DisplayName` (STAGE4-002).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/domain/User.java` (new);
- `tmp-security/src/main/java/com/tmp/security/domain/UserStatus.java` (new);
- `tmp-security/src/main/java/com/tmp/security/domain/repository/UserRepository.java` (new);
- `tmp-security/src/main/java/com/tmp/security/domain/UserAlreadyDeletedException.java` (new);
- matching tests under `tmp-security/src/test/java/com/tmp/security/domain/`.

### Forbidden

- any Spring/JPA/JDBC import;
- any UI/JavaFX import;
- exposing `PasswordHash` via `toString()`.

### Implementation requirements

- `UserStatus` enum: `ACTIVE`, `DELETED`.
- `User`: immutable aggregate (`UserId id, Login login, DisplayName displayName, PasswordHash passwordHash, UserStatus status, long version, Instant createdAt, Instant updatedAt`); factory `User.createActive(UserId, Login, DisplayName, PasswordHash, Clock)`; behaviour methods return **new** `User` snapshots (`withDisplayName`, `withPasswordHash`, `deleted(Clock)` ? throws `UserAlreadyDeletedException` if already `DELETED`); `isActive()`/`isDeleted()` helpers; `toString()` never includes `passwordHash`'s raw value (relies on `PasswordHash.toString()` redaction, and does not print `passwordHash` field name/value pair with anything but the redacted marker).
- `UserRepository` port (Domain interface): `save(User)` (insert-or-update, optimistic-lock aware ? throws a dedicated `OptimisticLockException`-style exception, defined here or reused from a shared location ? define `com.tmp.security.domain.OptimisticLockConflictException` in this task since it's the first aggregate needing it), `findById(UserId)`, `findByLoginIgnoreCase(Login)`, `existsByLoginIgnoreCase(Login)`, `findAll(paging/filter DTO placeholder deferred to STAGE4-023 if needed)` ? for this task only `save/findById/findByLoginIgnoreCase/existsByLoginIgnoreCase` are required; a paging query method is added in STAGE4-023 together with its concrete use, to avoid speculative API.

### Public contracts that may change

- none exist yet; new internal Domain types only.

### Acceptance criteria

- [ ] a newly created `User` is `ACTIVE`;
- [ ] `deleted()` transitions to `DELETED`; calling it twice throws `UserAlreadyDeletedException`;
- [ ] no setter exists; every mutation returns a new instance; `version`/timestamps are immutable fields set only through the constructor/factory;
- [ ] `User.toString()` contains no BCrypt hash characters (verified via a hash value substring check in the test).

### Required tests

- `UserTest`: creation invariants, `withDisplayName`/`withPasswordHash` produce new instances leaving the original unchanged, `deleted()` transition + double-delete rejection, `toString()` redaction.
- `UserStatusTest`: exhaustive enum values.

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=UserTest,UserStatusTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A fully-tested, persistence-agnostic `User` aggregate ready for the JDBC adapter (STAGE4-011) and Application Services (STAGE4-023/024).

---

## STAGE4-005 ? `Role` aggregate and `RoleRepository` port

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-002
**Module:** tmp-security

### Goal

??????????? `Role` aggregate ??? ?????? ?????? ?????????? (immutable snapshot, ??????????/????? `PermissionId`, ????????? ?????/????????) ? Domain repository port.

### Required documents

- `Security-Specification.md` (????);
- Stage 4 task §6 (????????/?????????/??????????/????? ?????????? ????; ???????? ???? ?????? ??? ?????????? ??????????? ????????????? ? the "no assigned users" check itself belongs to the Application Service, STAGE4-025, since it requires cross-aggregate knowledge; this task only models the Role's own permission set).

### Required code context

- `RoleId`/`PermissionId` (STAGE4-002).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/domain/Role.java` (new);
- `tmp-security/src/main/java/com/tmp/security/domain/repository/RoleRepository.java` (new);
- matching tests under `tmp-security/src/test/java/com/tmp/security/domain/`.

### Forbidden

- any Spring/JPA/JDBC import;
- any reference to `User`/`UserId` (Role does not know which users hold it ? that link is `RoleAssignment`, STAGE4-007).

### Implementation requirements

- `Role`: immutable aggregate (`RoleId id, String name, String description, Set<PermissionId> permissions, long version, Instant createdAt, Instant updatedAt`); factory `Role.create(RoleId, String name, String description, Clock)`; behaviour methods return new snapshots: `withName`, `withDescription`, `grantPermission(PermissionId)` (idempotent ? no-op if already present), `revokePermission(PermissionId)` (idempotent); `permissions()` returns an unmodifiable `Set`.
- `RoleRepository` port: `save(Role)` (optimistic-lock aware, reuses `OptimisticLockConflictException` from STAGE4-004), `findById(RoleId)`, `findAll()`, `deleteById(RoleId)` (physical delete is allowed here ? roles are configuration, not business history; the "cannot delete while assigned" rule is enforced by the Application Service before calling this, per Stage 4 task §6).

### Public contracts that may change

- none exist yet; new internal Domain types only.

### Acceptance criteria

- [ ] `grantPermission`/`revokePermission` are idempotent and return new immutable snapshots;
- [ ] `name`/`description` mutation methods do not mutate the permission set;
- [ ] no setter exists anywhere on `Role`.

### Required tests

- `RoleTest`: creation, grant/revoke idempotency, name/description change independence, immutability (original snapshot unaffected by derived snapshot mutation).

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=RoleTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A fully-tested `Role` aggregate ready for persistence (STAGE4-011) and Role Administration Application Services (STAGE4-025/026).

---

## STAGE4-006 ? `PermissionDefinition` domain concept and `PermissionDefinitionRepository` port

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-002
**Module:** tmp-security

### Goal

???????????? ?????????????????? ?????????? (`PermissionId` + ?????????? + ??????? ??????????), ??? ?????? ? Capability Engine ?????? Domain.

### Required documents

- `Security-Specification.md` (?????; Capability; ???????? ???????);
- Stage 4 task §7 (Security ???????????? ??????????? ??????????; ??????????? Capability ?? ??????? ??????????; identifier immutable after registration).

### Required code context

- `PermissionId` (STAGE4-002).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/domain/PermissionDefinition.java` (new);
- `tmp-security/src/main/java/com/tmp/security/domain/repository/PermissionDefinitionRepository.java` (new);
- matching tests under `tmp-security/src/test/java/com/tmp/security/domain/`.

### Forbidden

- any reference to `com.tmp.capability.api.*` from this package (that mapping happens only in the Application layer, STAGE4-017 ? Domain stays capability-agnostic, knowing only "a permission id with an active flag");
- allowing `permissionId` to be replaced/changed after construction (only `active`/`displayName`/`description` may evolve).

### Implementation requirements

- `PermissionDefinition`: immutable snapshot (`PermissionId permissionId, String displayName, String description, boolean active, Instant registeredAt, long version`); factory `PermissionDefinition.register(PermissionId, String displayName, String description, Clock)` (starts `active = true`); `withDisplayName`, `withDescription`, `activated()`, `deactivated()` ? all return new snapshots; `permissionId()` never changes across snapshots derived from the same original (enforced by construction, not by a runtime check, since the id is only ever set once via the factory and copy methods never take a new id parameter).
- `PermissionDefinitionRepository` port: `save(PermissionDefinition)` (optimistic-lock aware), `findById(PermissionId)`, `findAll()`.

### Public contracts that may change

- none exist yet; new internal Domain types only.

### Acceptance criteria

- [ ] `activated()`/`deactivated()` toggle only the `active` flag, nothing else;
- [ ] no method allows constructing a `PermissionDefinition` with a different `permissionId` from an existing snapshot (copy methods take no id parameter);
- [ ] no setter exists anywhere.

### Required tests

- `PermissionDefinitionTest`: registration defaults to active, activate/deactivate toggling, display/description change independence, id immutability across derived snapshots.

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=PermissionDefinitionTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A capability-agnostic permission-registry Domain concept ready for persistence (STAGE4-012) and Permission Synchronization (STAGE4-017).

---

## STAGE4-007 ? `RoleAssignment`, `IndividualPermissionOverride`, and their repository ports

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-004, STAGE4-005, STAGE4-006
**Module:** tmp-security

### Goal

???????????? ?????????? ????? ????????????? ? ?????????????? GRANT/REVOKE ??????????, ??? ????????? association aggregates (?? ???? `User`/`Role`, ????? ???????? ???????????? ?????????? ?????? ??? ???????? ??????????).

### Required documents

- `Security-Specification.md` (????; ?????);
- Stage 4 task §6 (?????????????? ??????????: ?????????? ??????? / GRANT / REVOKE).

### Required code context

- `UserId`, `RoleId`, `PermissionId` (STAGE4-002).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/domain/RoleAssignment.java` (new);
- `tmp-security/src/main/java/com/tmp/security/domain/PermissionOverrideDecision.java` (new, enum `GRANT`/`REVOKE`);
- `tmp-security/src/main/java/com/tmp/security/domain/IndividualPermissionOverride.java` (new);
- `tmp-security/src/main/java/com/tmp/security/domain/repository/RoleAssignmentRepository.java` (new);
- `tmp-security/src/main/java/com/tmp/security/domain/repository/PermissionOverrideRepository.java` (new);
- matching tests under `tmp-security/src/test/java/com/tmp/security/domain/`.

### Forbidden

- storing a *set* of overrides inside `User`/`Role` (would create false optimistic-lock conflicts between unrelated administrative actions ? this is a deliberate modelling choice, not a spec requirement, documented here to keep the reviewer from expecting it inside `User`).

### Implementation requirements

- `RoleAssignment`: immutable value (`UserId userId, RoleId roleId, Instant assignedAt`); no version field (assignment either exists or does not ? deletion is physical removal of the pairing row, not a lifecycle).
- `PermissionOverrideDecision`: enum `GRANT`, `REVOKE`.
- `IndividualPermissionOverride`: immutable value (`UserId userId, PermissionId permissionId, PermissionOverrideDecision decision, Instant updatedAt, long version`); factory `IndividualPermissionOverride.of(UserId, PermissionId, PermissionOverrideDecision, Clock)`; `withDecision(PermissionOverrideDecision, Clock)` returns a new snapshot (used when flipping GRANT?REVOKE without a remove/re-add round trip).
- `RoleAssignmentRepository`: `assign(RoleAssignment)` (idempotent ? no-op if already present), `revoke(UserId, RoleId)`, `findRoleIdsForUser(UserId)`, `findUserIdsForRole(RoleId)`, `countUsersForRole(RoleId)` (used by the "cannot delete role while assigned" rule in STAGE4-025).
- `PermissionOverrideRepository`: `save(IndividualPermissionOverride)` (optimistic-lock aware ? insert-or-update on the natural key), `remove(UserId, PermissionId)`, `findByUser(UserId)`, `findByUserAndPermission(UserId, PermissionId)`.

### Public contracts that may change

- none exist yet; new internal Domain types only.

### Acceptance criteria

- [ ] `RoleAssignment`/`IndividualPermissionOverride` are immutable value objects with no setters;
- [ ] repository ports expose exactly the query shapes needed by later application services (no speculative methods beyond what STAGE4-008/018/026 will call).

### Required tests

- `RoleAssignmentTest`, `IndividualPermissionOverrideTest`: construction, `withDecision` snapshot independence, equality on natural key.

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=RoleAssignmentTest,IndividualPermissionOverrideTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Association-level Domain types ready for the effective-permission calculator (STAGE4-008), persistence (STAGE4-012), and role/permission application services (STAGE4-025/026).

---

## STAGE4-008 ? `EffectivePermissionCalculator` domain service

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-005, STAGE4-007
**Module:** tmp-security

### Goal

??????????? ?????? ??????? ??????? effective permission (individual REVOKE > individual GRANT > union ????? > deny), ??? ?????????? ???????????? ?????????.

### Required documents

- Stage 4 task §6 (???????? ???????, 4 ????, ??????? ??????????);
- `TMP-Architecture-Decisions.md` ADR-020 (??????????? ????????? ?? ???????? ? reinforces "no caching of the computed set as source of truth").

### Required code context

- `Role` (STAGE4-005), `IndividualPermissionOverride`/`PermissionOverrideDecision` (STAGE4-007).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/domain/EffectivePermissionCalculator.java` (new);
- matching tests under `tmp-security/src/test/java/com/tmp/security/domain/`.

### Forbidden

- any persistence call inside this class (pure function of its input parameters only ? inputs are supplied already-loaded by the caller, per ADR-020: never stored, always recomputed);
- any Capability Engine reference (inactive-permission filtering is applied by the *caller*, `AuthorizationApplicationService` in STAGE4-022, before/after this calculator ? this class only implements the role/override precedence algorithm from the Security Specification, treating "declared and active" as an external input).

### Implementation requirements

- Static method `boolean isGranted(PermissionId permissionId, Set<IndividualPermissionOverride> overrides, Set<Role> assignedRoles)`: 1) if an override for `permissionId` with decision `REVOKE` exists ? `false`; 2) else if an override with decision `GRANT` exists ? `true`; 3) else if any role in `assignedRoles` has `permissions().contains(permissionId)` ? `true`; 4) else `false`.
- Additional method `Set<PermissionId> effectivePermissions(Set<PermissionId> declaredActivePermissionIds, Set<IndividualPermissionOverride> overrides, Set<Role> assignedRoles)`: applies the same 4-step rule per id, restricted to `declaredActivePermissionIds` (the caller passes only currently-active ids, so an individual GRANT for a currently-inactive permission correctly yields no access ? Stage 4 task §7 "????? ???????? ? ???? ???????????").

### Public contracts that may change

- none exist yet; new internal Domain type only.

### Acceptance criteria

- [ ] individual REVOKE wins over any role grant;
- [ ] individual GRANT wins when no REVOKE exists, even with no matching role;
- [ ] union of multiple roles grants a permission if *any* role grants it;
- [ ] no override and no role ? denied;
- [ ] a permission absent from `declaredActivePermissionIds` is never returned as effective, even with an individual GRANT override present.

### Required tests

- `EffectivePermissionCalculatorTest`: one test per acceptance-criteria bullet above, plus a combined multi-role/multi-permission scenario.

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=EffectivePermissionCalculatorTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A fully-tested, persistence-free effective-permission algorithm, the single source of truth used later by `AuthorizationApplicationService` (STAGE4-022).

---

## STAGE4-009 ? `SecurityAuditEvent` aggregate, `AuditOperation`, `SecurityAuditRepository` port

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-002
**Module:** tmp-security

### Goal

???????????? append-only ??????? ?????? Security ? ?????????? ????????? (??? ??????/hash), ????????????? ??????? ????????.

### Required documents

- `Security-Specification.md` (?????);
- Stage 4 task §12 (??? ???????????; ??? ????????? ?????????; append-only);
- Database Specification §14 (??????????? ?????? ?????? ??????; ?????????? ????? ????????; append-only, ?????? INSERT).

### Required code context

- `UserId`, `AuditEventId` (STAGE4-002).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/domain/AuditOperation.java` (new);
- `tmp-security/src/main/java/com/tmp/security/domain/AuditResult.java` (new, enum `SUCCESS`/`FAILURE`);
- `tmp-security/src/main/java/com/tmp/security/domain/SecurityAuditEvent.java` (new);
- `tmp-security/src/main/java/com/tmp/security/domain/repository/SecurityAuditRepository.java` (new);
- matching tests under `tmp-security/src/test/java/com/tmp/security/domain/`.

### Forbidden

- any field or constructor parameter capable of carrying a password/hash (no `String password`, no `PasswordHash`, no `char[]` parameter anywhere in this class ? enforced by the class simply never declaring such a parameter);
- any `update`/`delete` method ? this type has no mutation methods at all beyond construction (append-only by construction, not just by convention).

### Implementation requirements

- `AuditOperation` enum: `LOGIN_SUCCESS, LOGIN_FAILURE, LOGOUT, USER_CREATED, USER_UPDATED, USER_DELETED, PASSWORD_CHANGED, PASSWORD_RESET, ROLE_CREATED, ROLE_UPDATED, ROLE_DELETED, ROLE_ASSIGNED, ROLE_REVOKED, ROLE_PERMISSIONS_CHANGED, PERMISSION_GRANTED, PERMISSION_REVOKED, PERMISSION_OVERRIDE_REMOVED, PERMISSION_DEFINITION_REGISTERED` (exact set required by Stage 4 task §12, mapped onto Database Specification §14's generic operation vocabulary where applicable).
- `SecurityAuditEvent`: immutable, single constructor only (no builder mutation), fields `AuditEventId id, Instant occurredAt, UserId actorUserId (nullable), String actorLoginSnapshot, AuditOperation operation, String targetType, String targetIdentifier (nullable), String safeDescription, AuditResult result`; static factory `SecurityAuditEvent.record(...)` performs `Objects.requireNonNull` on all non-nullable params and rejects a `safeDescription` containing suspicious markers is **not** attempted (impossible to generically detect) ? instead the Javadoc explicitly documents that callers (Application layer, later tasks) must never pass password/hash material into `safeDescription`, and a dedicated test in STAGE4-021/023/024/026 asserts no audit call site ever does.
- `SecurityAuditRepository` port: `append(SecurityAuditEvent)` only (no update/delete method exists on the port at all) plus read methods `findPage(AuditQueryFilter, int pageIndex, int pageSize)` and `count(AuditQueryFilter)` ? define a minimal `AuditQueryFilter` record here (`Instant from, Instant to, UserId actorUserId, AuditOperation operation` ? all nullable/optional) since the query capability is required by Stage 4 task §18 ("pagination ? filtering").

### Public contracts that may change

- none exist yet; new internal Domain types only.

### Acceptance criteria

- [ ] `SecurityAuditEvent` has no setter and no update/delete method reachable from its own type or from `SecurityAuditRepository`;
- [ ] constructing an event with `null` operation/targetType/safeDescription/result throws `NullPointerException`;
- [ ] `actorUserId`/`targetIdentifier` may be `null` (covers pre-authentication failed-login and system-triggered events).

### Required tests

- `SecurityAuditEventTest`: construction success/failure paths, immutability (no reflection-discoverable setter ? a simple check that the class declares no non-final fields).
- `AuditOperationTest`: all 17 enum constants present (guards against accidental removal).

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=SecurityAuditEventTest,AuditOperationTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

An append-only-by-construction audit Domain model, ready for the JDBC adapter (STAGE4-013) and every mutating Application Service (STAGE4-017/018/021/023/024/025/026).

---

## STAGE4-010 ? Flyway migration `V4__security_schema.sql`

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-009
**Module:** tmp-security

### Goal

??????? ???????????? Flyway-????????, ????????? ????? `security` ?? ????? ????????????? ?????????, constraints ? ?????????.

### Required documents

- Database Specification §3 (Schema per Module), §4 (UUID identifiers), §5 (????? ??????????? ????), §7 (Optimistic Locking), §10 (Flyway), §11 (??????? ??????????), §12 (????? ????? ???????? ? internal FK only), ?????????? ?/?;
- Stage 4 task §13 (?????? ??????; case-insensitive unique login; ?????????? plaintext password columns; password_hash NOT NULL).

### Required code context

- `tmp-document-engine/src/main/resources/db/migration/V2__documents_schema.sql` (naming/structure precedent);
- confirmed next free version: `V4` (highest existing is `V3`, `tmp-capability-engine` has none).

### Allowed code scope

- `tmp-security/src/main/resources/db/migration/V4__security_schema.sql` (new).

### Forbidden

- editing any existing `V1`/`V2`/`V3` migration in any module;
- any cross-schema foreign key;
- any plaintext password column.

### Implementation requirements

- `CREATE SCHEMA IF NOT EXISTS security;`
- `security.users(id UUID PK, login VARCHAR(128) NOT NULL, display_name VARCHAR(255) NOT NULL, password_hash VARCHAR(255) NOT NULL, status VARCHAR(16) NOT NULL CHECK (status IN ('ACTIVE','DELETED')), version BIGINT NOT NULL DEFAULT 0, created_at TIMESTAMPTZ NOT NULL, updated_at TIMESTAMPTZ NOT NULL)`; `CREATE UNIQUE INDEX uk_users_login ON security.users (lower(login));`
- `security.roles(id UUID PK, name VARCHAR(128) NOT NULL, description TEXT NOT NULL DEFAULT '', version BIGINT NOT NULL DEFAULT 0, created_at TIMESTAMPTZ NOT NULL, updated_at TIMESTAMPTZ NOT NULL)`; `CREATE INDEX idx_roles_name ON security.roles (name);`
- `security.permission_definitions(permission_id VARCHAR(160) PK, display_name VARCHAR(255) NOT NULL, description TEXT NOT NULL DEFAULT '', active BOOLEAN NOT NULL DEFAULT TRUE, registered_at TIMESTAMPTZ NOT NULL, version BIGINT NOT NULL DEFAULT 0)`.
- `security.role_permissions(role_id UUID NOT NULL, permission_id VARCHAR(160) NOT NULL, granted_at TIMESTAMPTZ NOT NULL, CONSTRAINT pk_role_permissions PRIMARY KEY (role_id, permission_id), CONSTRAINT fk_role_permissions_role FOREIGN KEY (role_id) REFERENCES security.roles(id), CONSTRAINT fk_role_permissions_permission FOREIGN KEY (permission_id) REFERENCES security.permission_definitions(permission_id))`.
- `security.user_roles(user_id UUID NOT NULL, role_id UUID NOT NULL, assigned_at TIMESTAMPTZ NOT NULL, CONSTRAINT pk_user_roles PRIMARY KEY (user_id, role_id), CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES security.users(id), CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES security.roles(id))`.
- `security.user_permission_overrides(user_id UUID NOT NULL, permission_id VARCHAR(160) NOT NULL, decision VARCHAR(16) NOT NULL CHECK (decision IN ('GRANT','REVOKE')), updated_at TIMESTAMPTZ NOT NULL, version BIGINT NOT NULL DEFAULT 0, CONSTRAINT pk_user_permission_overrides PRIMARY KEY (user_id, permission_id), CONSTRAINT fk_user_permission_overrides_user FOREIGN KEY (user_id) REFERENCES security.users(id), CONSTRAINT fk_user_permission_overrides_permission FOREIGN KEY (permission_id) REFERENCES security.permission_definitions(permission_id))`.
- `security.security_audit_events(id UUID PK, occurred_at TIMESTAMPTZ NOT NULL, actor_user_id UUID, actor_login VARCHAR(128), operation VARCHAR(64) NOT NULL, target_type VARCHAR(64) NOT NULL, target_id VARCHAR(160), safe_description TEXT NOT NULL DEFAULT '', result VARCHAR(16) NOT NULL CHECK (result IN ('SUCCESS','FAILURE')), CONSTRAINT fk_security_audit_events_actor FOREIGN KEY (actor_user_id) REFERENCES security.users(id))`; `CREATE INDEX idx_security_audit_events_occurred_at ON security.security_audit_events (occurred_at DESC);`; `CREATE INDEX idx_security_audit_events_target ON security.security_audit_events (target_type, target_id);`; `CREATE INDEX idx_security_audit_events_actor ON security.security_audit_events (actor_user_id);`.
- all PK/FK/UK/CHECK/index names follow Appendix A exactly (`pk_*`, `fk_*`, `uk_*`, `idx_*`, `chk_*` ? CHECK constraints above are inline `CHECK` without explicit name; add explicit `CONSTRAINT chk_users_status`/`CONSTRAINT chk_user_permission_overrides_decision`/`CONSTRAINT chk_security_audit_events_result` names to match the naming appendix precisely).

### Public contracts that may change

- none (pure SQL DDL).

### Acceptance criteria

- [ ] `mvn -q -pl :tmp-infra-db,:tmp-security test` (or the dedicated Flyway IT below) applies `V4` cleanly on a fresh PostgreSQL Testcontainers instance, after `V1`..`V3`;
- [ ] no `public` schema object created;
- [ ] no cross-schema FK exists.

### Required tests

- none new in this task (verified by STAGE4-014's Testcontainers IT, which is the first to exercise this schema end-to-end); a minimal smoke check may be added there, not here, to avoid duplicate Testcontainers bring-up cost.

### Verification commands

```bash
mvn -q -pl :tmp-security -DskipTests compile
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

`security` schema fully defined via Flyway, ready for JDBC adapters (STAGE4-011/012/013).

---

## STAGE4-011 ? JDBC `UserRepository` and `RoleRepository` adapters

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-010
**Module:** tmp-security

### Goal

??????????? `JdbcUserRepository`/`JdbcRoleRepository` ? optimistic locking ? case-insensitive ????????? login.

### Required documents

- Database Specification §7 (Optimistic Locking ? conflict must fail, no auto-overwrite), §11 (naming);
- Stage 4 task §13 (uniqueness ??? ????? ????????; password_hash NOT NULL).

### Required code context

- `tmp-document-engine/src/main/java/com/tmp/document/persistence/JdbcDocumentFileStorageAdapter.java` (JdbcTemplate row-mapping precedent);
- `User`/`UserStatus`/`UserRepository` (STAGE4-004); `Role`/`RoleRepository` (STAGE4-005); `PasswordHash` (STAGE4-003).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/persistence/JdbcUserRepository.java` (new);
- `tmp-security/src/main/java/com/tmp/security/persistence/JdbcRoleRepository.java` (new);
- `tmp-security/src/main/java/com/tmp/security/persistence/package-info.java` (new);
- matching unit tests (H2, same convention as `tmp-document-engine`'s H2-based adapter tests) under `tmp-security/src/test/java/com/tmp/security/persistence/`.

### Forbidden

- JPA/Hibernate annotations anywhere;
- catching and swallowing SQL unique-violation exceptions silently (must translate to a domain-meaningful exception, e.g. a `DuplicateLoginException` in `com.tmp.security.domain`, added in this task since it is first needed here).

### Implementation requirements

- `JdbcUserRepository implements UserRepository`: `save()` performs `INSERT ... ON CONFLICT (id) DO UPDATE ... WHERE users.version = :expectedVersion` style optimistic update (or explicit `UPDATE ... SET version = version + 1 WHERE id = ? AND version = ?` then check affected-rows == 1, throwing `OptimisticLockConflictException` on 0 rows for existing records); unique-login violations from the DB translate to `DuplicateLoginException`; `findByLoginIgnoreCase` uses `WHERE lower(login) = lower(?)`.
- `JdbcRoleRepository implements RoleRepository`: same optimistic-locking pattern; `role_permissions` rows are fully replaced (`DELETE` then re-`INSERT`) inside the same `save()` call for simplicity and correctness (small permission sets, no need for diffing).
- Both adapters are package-private classes wired only through `SecurityAutoConfiguration` (STAGE4-029), matching `tmp-document-engine`'s adapter visibility convention.

### Public contracts that may change

- new internal Domain exception `DuplicateLoginException` (in `com.tmp.security.domain`) and `OptimisticLockConflictException` (already introduced in STAGE4-004) ? both internal, not in `com.tmp.security.api`.

### Acceptance criteria

- [ ] saving a new `User`/`Role` and reading it back round-trips all fields exactly;
- [ ] saving with a stale `version` throws `OptimisticLockConflictException`;
- [ ] inserting two users with logins differing only by case throws `DuplicateLoginException`;
- [ ] `Role.save()` correctly replaces the full permission set on update.

### Required tests

- `JdbcUserRepositoryTest` (H2): round-trip, optimistic-lock conflict, case-insensitive duplicate rejection, `findByLoginIgnoreCase`/`existsByLoginIgnoreCase`.
- `JdbcRoleRepositoryTest` (H2): round-trip incl. permission set, optimistic-lock conflict, permission-set replace-on-update.

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=JdbcUserRepositoryTest,JdbcRoleRepositoryTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Working, unit-tested persistence for `User`/`Role`, ready for PostgreSQL confirmation in STAGE4-014.

---

## STAGE4-012 ? JDBC `PermissionDefinitionRepository`, `RoleAssignmentRepository`, `PermissionOverrideRepository` adapters

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-011
**Module:** tmp-security

### Goal

??????????? ?????????? JDBC-???????? ??? ??????? ??????????, ?????????? ????? ? ?????????????? override.

### Required documents

- Database Specification §7 (Optimistic Locking), §11 (naming);
- Stage 4 task §6/§7 (assignment/override semantics).

### Required code context

- `PermissionDefinition`/`PermissionDefinitionRepository` (STAGE4-006); `RoleAssignment`/`IndividualPermissionOverride`/repositories (STAGE4-007).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/persistence/JdbcPermissionDefinitionRepository.java` (new);
- `tmp-security/src/main/java/com/tmp/security/persistence/JdbcRoleAssignmentRepository.java` (new);
- `tmp-security/src/main/java/com/tmp/security/persistence/JdbcPermissionOverrideRepository.java` (new);
- matching unit tests (H2) under `tmp-security/src/test/java/com/tmp/security/persistence/`.

### Forbidden

- JPA/Hibernate annotations;
- any query joining across the `security` schema into another module's schema.

### Implementation requirements

- `JdbcPermissionDefinitionRepository`: optimistic-lock aware `save()` (PK is `permission_id`, not a surrogate UUID ? update by PK+version, insert on first registration).
- `JdbcRoleAssignmentRepository`: `assign()` = `INSERT ... ON CONFLICT (user_id, role_id) DO NOTHING`; `revoke()` = `DELETE`; `countUsersForRole()` = `SELECT COUNT(*) ... WHERE role_id = ?`.
- `JdbcPermissionOverrideRepository`: `save()` = `INSERT ... ON CONFLICT (user_id, permission_id) DO UPDATE SET decision = ?, updated_at = ?, version = version + 1 WHERE user_permission_overrides.version = ?` (optimistic, translate 0-row update on an existing key to `OptimisticLockConflictException`); `remove()` = `DELETE`.

### Public contracts that may change

- none beyond internal persistence classes.

### Acceptance criteria

- [ ] permission-definition round-trip incl. `active` flag toggle with optimistic locking;
- [ ] role assignment is idempotent (`assign()` called twice does not error and does not duplicate);
- [ ] `countUsersForRole` reflects assignments accurately after assign/revoke;
- [ ] override save/remove round-trips correctly, including flipping `GRANT`?`REVOKE` on the same key.

### Required tests

- `JdbcPermissionDefinitionRepositoryTest`, `JdbcRoleAssignmentRepositoryTest`, `JdbcPermissionOverrideRepositoryTest` (all H2).

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=JdbcPermissionDefinitionRepositoryTest,JdbcRoleAssignmentRepositoryTest,JdbcPermissionOverrideRepositoryTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Full persistence coverage for the permission/assignment/override side of the model.

---

## STAGE4-013 ? JDBC `SecurityAuditRepository` adapter (append-only insert, paginated/filtered read)

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-012
**Module:** tmp-security

### Goal

??????????? append-only ??????????????? ?????? ? ???????????/?????????? ??? ??????.

### Required documents

- Database Specification §14 (append-only; ?????? INSERT);
- Stage 4 task §12, §18 (pagination ? filtering).

### Required code context

- `SecurityAuditEvent`/`AuditOperation`/`AuditResult`/`SecurityAuditRepository`/`AuditQueryFilter` (STAGE4-009).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/persistence/JdbcSecurityAuditRepository.java` (new);
- matching unit tests (H2) under `tmp-security/src/test/java/com/tmp/security/persistence/`.

### Forbidden

- any `UPDATE`/`DELETE` SQL statement anywhere in this class (append-only enforced structurally ? the class simply never issues such statements);
- storing `password`/`password_hash`/raw credentials in `safe_description` (verified by test, not by runtime filtering ? this class has no way to know what a caller puts in the string, so the guarantee comes from upstream Application Services, tested there).

### Implementation requirements

- `append(SecurityAuditEvent)`: single `INSERT`.
- `findPage(AuditQueryFilter, pageIndex, pageSize)`: dynamic `WHERE` clause built from non-null filter fields (`occurred_at BETWEEN`, `actor_user_id =`, `operation =`), `ORDER BY occurred_at DESC`, `LIMIT`/`OFFSET`.
- `count(AuditQueryFilter)`: same `WHERE` clause, `SELECT COUNT(*)`.

### Public contracts that may change

- none beyond internal persistence class.

### Acceptance criteria

- [ ] `append` followed by `findPage`/`count` returns the inserted event correctly mapped;
- [ ] filtering by `actorUserId`/`operation`/date range narrows results correctly;
- [ ] pagination returns disjoint pages covering all rows with no duplicates/gaps for a fixed filter.

### Required tests

- `JdbcSecurityAuditRepositoryTest` (H2): append+read round-trip, each filter dimension individually, pagination correctness across 3+ pages.

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=JdbcSecurityAuditRepositoryTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Working append-only audit persistence, ready for PostgreSQL confirmation (STAGE4-014) and every audited Application Service.

---

## STAGE4-014 ? PostgreSQL Testcontainers IT: schema, constraints, optimistic locking, case-insensitive uniqueness, logical deletion

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-013
**Module:** tmp-security

### Goal

??????????? ??? ????? `security` ? ?? ???????? ?? ???????? PostgreSQL ????? Testcontainers.

### Required documents

- Stage 4 task §18 (?????? ?????? ???????????? ???????? Testcontainers ??? ?????/constraints/locking/deletion, ?? ??????????? bootstrap admin ? BCrypt/audit end-to-end, ??????? ??????????? ? STAGE4-019/030).

### Required code context

- `tmp-document-engine/src/test/java/com/tmp/document/DocumentEnginePostgresIntegrationIT.java` (Testcontainers setup precedent: container lifecycle, Flyway trigger, `@Testcontainers`/`@Container` usage).

### Allowed code scope

- `tmp-security/src/test/java/com/tmp/security/SecuritySchemaPostgresIntegrationIT.java` (new).

### Forbidden

- relying on H2 as the sole confirmation for any of these checks (H2 tests from STAGE4-011/012/013 remain as fast feedback, but this IT is mandatory and must run against real PostgreSQL);
- modifying `V4__security_schema.sql` to make a test pass (a genuine schema defect found here would require revisiting STAGE4-010, not patching around it in the test).

### Implementation requirements

- `@Testcontainers` PostgreSQL container (same image/version as `tmp-document-engine`'s IT), Flyway migrates `V1..V4` on start;
- test cases: table/constraint presence (via `information_schema` queries) for all 7 tables; no plaintext password column exists (`information_schema.columns` does not contain any column named like `password` other than `password_hash`, and `password_hash` is `NOT NULL`); case-insensitive unique login (`INSERT` two users differing only by case inside two separate transactions ? second fails with a unique-violation, not silently succeeding); concurrent duplicate user creation (two threads/transactions racing to insert the same login ? exactly one succeeds); optimistic locking on `users` and `roles` (stale-version update affects 0 rows); logical deletion (`User.deleted()` persists as `status = 'DELETED'`, row still physically present, still readable by `findById`); deleted-user-not-authenticatable is verified in STAGE4-021's IT, not here (needs the Authentication Application Service).

### Public contracts that may change

- none.

### Acceptance criteria

- [ ] every checklist item above passes against a real PostgreSQL Testcontainers instance;
- [ ] test suite is deterministic (no flaky timing assumptions for the concurrency case ? uses an explicit synchronization barrier, matching the pattern already used in `CapabilityLifecycleConcurrencyTest`).

### Required tests

- `SecuritySchemaPostgresIntegrationIT` (the task's whole deliverable).

### Verification commands

```bash
mvn -q -pl :tmp-security verify -Dit.test=SecuritySchemaPostgresIntegrationIT
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Schema-level correctness confirmed against real PostgreSQL.

---

## STAGE4-015 ? `BCryptPasswordHasher` infrastructure adapter

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-003
**Module:** tmp-security

### Goal

??????????? ???????????? ?????????? `PasswordHasher` ?? ?????? `spring-security-crypto` `BCryptPasswordEncoder`, ??? ???????????? ???????????????? `PasswordEncoder` bean.

### Required documents

- Stage 4 task §4.20 (approved `PasswordEncoder`, `spring-security-crypto`, no servlet/web stack), §9 (hash differs from plaintext; same password ? different hashes).

### Required code context

- `PasswordHasher`/`PasswordHash` (STAGE4-003).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/infrastructure/BCryptPasswordHasher.java` (new ? new `com.tmp.security.infrastructure` package for this single technology-facing adapter; `package-info.java` added alongside);
- matching tests under `tmp-security/src/test/java/com/tmp/security/infrastructure/`.

### Forbidden

- any `spring-security-web`/`spring-security-config`/servlet dependency (none added to `pom.xml` ? `spring-security-crypto` was already added in STAGE4-001);
- exposing the underlying `BCryptPasswordEncoder` instance through any public method beyond the `PasswordHasher` port methods.

### Implementation requirements

- `BCryptPasswordHasher implements PasswordHasher`: wraps a single `BCryptPasswordEncoder` instance (default strength); `hash(char[] plaintext)` calls `encode(new String(plaintext))` and wraps the result in `PasswordHash.of(...)`; `matches(char[] plaintext, PasswordHash hash)` calls `encoder.matches(new String(plaintext), hash.value())`; the class does not itself clear the input `char[]` (caller's responsibility, documented in `PasswordHasher`'s Javadoc from STAGE4-003) but never retains the `String` conversion beyond the call.

### Public contracts that may change

- none (internal infrastructure adapter, wired as a bean in STAGE4-029).

### Acceptance criteria

- [ ] `matches()` returns `true` for the correct plaintext and `false` for an incorrect one;
- [ ] hashing the same plaintext twice yields two different `PasswordHash` values (BCrypt salting) that both `matches()` the original plaintext;
- [ ] the produced hash string is never equal to the plaintext.

### Required tests

- `BCryptPasswordHasherTest`: hash?plaintext, same-password-different-hashes, matches-true/false.

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=BCryptPasswordHasherTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A working, tested BCrypt adapter ready to be the sole `PasswordEncoder`-backed bean in Security's Spring wiring.

---

## STAGE4-016 ? Security Administration Capability descriptor and permission-id constants

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-002, STAGE4-001
**Module:** tmp-security

### Goal

???????? ???????????? `Capability` bean "Security Administration", ??????????????? 12 ?????????? Stage 4 §7 ? ????????? Command/Navigation/View ?????????? ??? ??????? UI-???????, ????????? ?????? ?? ?????????? API Capability Engine.

### Required documents

- Stage 4 task §7 (?????? ?????? 12 ??????????), §15 (???????????? ?????? ? ????????? ????? ??? User Administration/Role Administration/Security Audit screens);
- this file's "Design decisions" §5, §8 (no-op lifecycle hooks; navigation-id ? command-id convention for permission gating).

### Required code context

- `Capability`/`CapabilityDescriptor`/`PermissionDescriptor`/`CommandDescriptor`/`NavigationContribution`/`ViewDescriptor`/`CapabilityId`/`CapabilityVersion` (`com.tmp.capability.api`, Stage 3, already read in full during Stage 4 planning);
- `SampleTechnicalCapability` (`tmp-capability-engine/src/main/java/com/tmp/capability/sample/`) as the minimal-Capability-implementation precedent.

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/capability/SecurityPermissions.java` (new ? `public final class` of `public static final PermissionId` constants for the 12 catalogue ids, placed in `com.tmp.security.capability` since it is an internal wiring detail, **not** re-exported from `com.tmp.security.api` ? Application Services in later tasks reference these constants directly within the module);
- `tmp-security/src/main/java/com/tmp/security/capability/SecurityAdministrationCapability.java` (new);
- `tmp-security/src/main/java/com/tmp/security/capability/package-info.java` (new);
- matching tests under `tmp-security/src/test/java/com/tmp/security/capability/`.

### Forbidden

- declaring any dependency (`DependencyDescriptor`) on another Capability (Security Administration Capability has none);
- declaring a `PublicServiceContribution` or `DocumentContribution` (per Design decision §5);
- inventing any permission id beyond the 12 listed in Stage 4 task §7.

### Implementation requirements

- `SecurityPermissions`: 12 `public static final PermissionId` constants named `USERS_VIEW, USERS_CREATE, USERS_UPDATE, USERS_DELETE, USERS_RESET_PASSWORD, ROLES_VIEW, ROLES_CREATE, ROLES_UPDATE, ROLES_DELETE, ROLES_ASSIGN, PERMISSIONS_ASSIGN, AUDIT_VIEW`, values exactly `security.users.view` ? `security.audit.view`.
- `SecurityAdministrationCapability implements Capability`: `descriptor()` returns a `CapabilityDescriptor` with `id = CapabilityId.of("security-administration")`, `version = CapabilityVersion.of("1.0.0")`, no dependencies, `permissions()` = the 12 `PermissionDescriptor`s (one per constant, human-readable display name/description), `commands()` = one `CommandDescriptor` per admin screen (`"security.nav.users"` requiring `USERS_VIEW`; `"security.nav.roles"` requiring `ROLES_VIEW`; `"security.nav.audit"` requiring `AUDIT_VIEW`), `navigationContributions()` = matching `NavigationContribution`s (same ids, pointing at `viewId`s `"security.view.users"`/`"security.view.roles"`/`"security.view.audit"`), `views()` = matching `ViewDescriptor`s; `onInitialize/onActivate/onDeactivate/onStop` are no-ops (per Design decision §5).

### Public contracts that may change

- none in `com.tmp.security.api`; these are internal wiring types.

### Acceptance criteria

- [ ] `SecurityAdministrationCapability.descriptor()` builds without throwing (no duplicate contribution ids, per `CapabilityDescriptor.Builder` validation);
- [ ] exactly the 12 required permission ids are present, no more, no fewer;
- [ ] each navigation contribution's id matches a command's `commandId()` exactly (the STAGE4-033 gating convention depends on this).

### Required tests

- `SecurityAdministrationCapabilityTest`: descriptor builds, permission id set equality against `SecurityPermissions` constants, navigation?command id matching, no dependencies declared, lifecycle hooks are no-ops (call each, assert no exception/no side effect observable).

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=SecurityAdministrationCapabilityTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A ready-to-discover Capability bean (wired in STAGE4-029) declaring Security's own permission catalogue through the public Capability Engine mechanism, as required by Stage 4 task §7.

---

## STAGE4-017 ? Permission Synchronization Application Service

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-006, STAGE4-012, STAGE4-016
**Module:** tmp-security

### Goal

???????????????? `PermissionDefinition` registry ? ?????? ????????? ??????????, ??????????? ????????? ? ??????????????????? Capability, ??????? ??????? ??????????.

### Required documents

- Stage 4 task §7 (???????????; ??????????? ?? ??????? ??????????; ????????? ????????? ??????????????? ????????????);
- this file's "Design decisions" §6.

### Required code context

- `CapabilityEngine.registeredCapabilities()`, `CapabilityEngine.stateOf(CapabilityId)`, `CapabilityDescriptor.permissions()`, `CapabilityLifecycleState` (`com.tmp.capability.api`);
- `PermissionDefinition`/`PermissionDefinitionRepository` (STAGE4-006); `SecurityAuditEvent`/`AuditOperation.PERMISSION_DEFINITION_REGISTERED`/`SecurityAuditRepository` (STAGE4-009).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/application/PermissionSynchronizationApplicationService.java` (new);
- `tmp-security/src/main/java/com/tmp/security/application/package-info.java` (new);
- matching tests under `tmp-security/src/test/java/com/tmp/security/application/`.

### Forbidden

- reflection or internal-registry access into `tmp-capability-engine` (only `com.tmp.capability.api` types used);
- deleting a `PermissionDefinition` row when its Capability becomes inactive (only the `active` flag toggles ? assignments referencing it via FK must remain valid).

### Implementation requirements

- `synchronize()` (called once at startup by `SecurityPlatformComponent`, STAGE4-029, and safe to call again idempotently): for every `CapabilityDescriptor` in `capabilityEngine.registeredCapabilities()`, for every `PermissionDescriptor` in `descriptor.permissions()` ? if no `PermissionDefinition` exists for that `PermissionId`, register it (`active` = `stateOf(descriptor.id()) == ACTIVE`), audit `PERMISSION_DEFINITION_REGISTERED`; if one exists, reconcile only its `active` flag to match current capability state (never touch `permissionId`, `displayName`/`description` are only updated if they actually differ, to avoid pointless optimistic-lock churn); permissions belonging to a capability not currently `ACTIVE` are marked `active = false` but never removed.
- Whole `synchronize()` call runs inside one `@Transactional` boundary per Stage 4 task §14 ("mutating operation ... ??????????? ????? ???????????") ? since this may touch many rows, this is the one documented exception where "one business operation" legitimately spans many aggregate instances of the *same* aggregate type (`PermissionDefinition`), not a cross-aggregate-type violation.

### Public contracts that may change

- none in `com.tmp.security.api`; internal Application Service.

### Acceptance criteria

- [ ] first sync run registers exactly the permissions declared by all currently-registered capabilities (Security's own 12 plus the diagnostic sample capability's, if enabled ? test asserts by explicit id set, not by count, to stay independent of unrelated sample-capability changes);
- [ ] re-running sync after a capability is deactivated flips only that capability's permissions to `active = false`, leaves rows intact;
- [ ] re-activating flips them back to `active = true`;
- [ ] every registration is audited exactly once (no duplicate audit rows on repeated `synchronize()` calls for an already-registered permission).

### Required tests

- `PermissionSynchronizationApplicationServiceTest`: initial registration, deactivation reconciliation, reactivation reconciliation, idempotent re-sync (no duplicate audit), uses an in-memory fake `CapabilityEngine`/repositories (unit-level, no Spring context) matching the style of `DefaultDocumentEngineRegistrationTest`.

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=PermissionSynchronizationApplicationServiceTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A working synchronization service ready to be invoked from `SecurityPlatformComponent.initialize()` (STAGE4-029), immediately after Capability Engine has activated.

---

## STAGE4-018 ? Bootstrap Administrator Application Service and `TMP_SECURITY_*` configuration

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-004, STAGE4-011, STAGE4-015, STAGE4-016
**Module:** tmp-security

### Goal

??????? ??????? ?????????????? ???? ??? ??? ?????? ???????, ?????????????, ???????????? ? ????????? ?? ????????????? ???????, ? ????? Security Administrator, ???????????? 12 ???????????? Security Administration Capability.

### Required documents

- Stage 4 task §8 (?????? ??????????: fail-fast ??? ??????, ???????????????, ???????????? ??????, ???? ?????????? ?????? Security Administration Capability);
- this file's "Design decisions" §7, §10.

### Required code context

- `User`/`UserRepository` (STAGE4-004); `Role`/`RoleRepository` (STAGE4-005); `RoleAssignmentRepository` (STAGE4-007); `PasswordHasher` (STAGE4-003); `SecurityPermissions` (STAGE4-016); audit types (STAGE4-009).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/application/SecurityBootstrapProperties.java` (new, `@ConfigurationProperties(prefix = "tmp.security.bootstrap")`);
- `tmp-security/src/main/java/com/tmp/security/application/BootstrapAdministratorApplicationService.java` (new);
- `tmp-security/src/main/java/com/tmp/security/domain/MissingBootstrapConfigurationException.java` (new, unchecked, fail-fast signal);
- matching tests under `tmp-security/src/test/java/com/tmp/security/application/`.

### Forbidden

- any default/example password value, anywhere (including test fixtures using a clearly-fake, never-shipped value only inside test code, never in `main`);
- logging the configured password at any log level.

### Implementation requirements

- `SecurityBootstrapProperties`: `String adminLogin, String adminDisplayName, String adminPassword` (no defaults); binds from `TMP_SECURITY_BOOTSTRAP_ADMIN_LOGIN`/`_DISPLAY_NAME`/`_PASSWORD` via Spring relaxed binding on prefix `tmp.security.bootstrap` (property names `admin-login`/`admin-display-name`/`admin-password`).
- `BootstrapAdministratorApplicationService.ensureBootstrapAdministrator()`: if `userRepository` reports any user exists at all (any status) ? no-op, return; else if any of the three properties is blank/missing ? throw `MissingBootstrapConfigurationException` with a clear technical message (no password value in the message); else, in one transaction: create+save the `Role` "Security Administrator" granted exactly the 12 `SecurityPermissions` constants (create-or-reuse-if-already-exists-by-name is **not** needed since this only runs when zero users exist ? a fresh role is always created); create+save the admin `User` (`ACTIVE`, hashed password via `PasswordHasher`); assign the role to the user; append `SecurityAuditEvent` (`operation = USER_CREATED`, actor = the new admin's own id or a `null` system actor ? choose `null` actor with `actorLoginSnapshot = "system-bootstrap"`, documented as the one legitimate `null`-actor case besides failed pre-auth login).
- Concurrency safety: the "any user exists" check plus the multi-row insert must be safe under two JVM instances racing at first startup. Achieved via the DB-level unique constraint on `users.login` (STAGE4-010) as the ultimate arbiter ? if a race causes two bootstrap attempts, the second's `User` insert fails with `DuplicateLoginException` (STAGE4-011), which this service catches and treats as "another instance already bootstrapped" (logs at INFO, does not fail startup), rather than relying solely on the initial existence check (which has a race window by itself, hence the DB constraint back-stop). Document this reasoning in the class Javadoc.

### Public contracts that may change

- none in `com.tmp.security.api`; internal Application Service + config type.

### Acceptance criteria

- [ ] with zero users and complete config: exactly one `ACTIVE` admin user + "Security Administrator" role (12 permissions) + one `RoleAssignment` + one audit row are created;
- [ ] with zero users and missing/blank config: throws `MissingBootstrapConfigurationException`, no partial `User`/`Role` row persisted (verified via repository state after the exception, using a fake in-memory repository at unit level; real transactional rollback confirmed in STAGE4-019's Postgres IT);
- [ ] with at least one existing user (regardless of status): no-op, no exception, nothing created;
- [ ] simulated race (two service instances against the same fake repository state) results in exactly one successful bootstrap and the other treated as a benign duplicate.

### Required tests

- `SecurityBootstrapPropertiesTest`: binding from env-var-shaped property names.
- `BootstrapAdministratorApplicationServiceTest`: all four acceptance-criteria scenarios above, unit-level with fakes.

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=SecurityBootstrapPropertiesTest,BootstrapAdministratorApplicationServiceTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A safe, idempotent bootstrap service ready for real-transaction/real-concurrency confirmation in STAGE4-019 and startup wiring in STAGE4-029.

---

## STAGE4-019 ? PostgreSQL Testcontainers IT: bootstrap administrator exactly-once, concurrent bootstrap, missing-config fail-fast, permission-sync inactive denial

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-017, STAGE4-018, STAGE4-014
**Module:** tmp-security

### Goal

??????????? bootstrap admin ? permission synchronization ?? ???????? PostgreSQL ? ???????? ????????????????? ? ???????????????.

### Required documents

- Stage 4 task §8, §18 (bootstrap admin exactly-once; concurrent bootstrap; missing bootstrap config fail-fast; permission synchronization; inactive permission denial ? the "inactive permission denial" behavioural check itself is completed in STAGE4-022/030 once `Authorization` exists; here only the *data* side ? `active` flag correctness after sync ? is confirmed).

### Required code context

- `SecuritySchemaPostgresIntegrationIT` (STAGE4-014) as the container-setup precedent within this module.

### Allowed code scope

- `tmp-security/src/test/java/com/tmp/security/SecurityBootstrapPostgresIntegrationIT.java` (new).

### Forbidden

- weakening `BootstrapAdministratorApplicationService`'s transaction boundary to make the test pass.

### Implementation requirements

- Real Spring context (`@SpringBootTest`-style, using `tmp-security`'s auto-configuration once available from STAGE4-029 ? if this task lands before STAGE4-029 completes, construct the service graph manually with real JDBC repositories against the Testcontainers datasource, without full Spring Boot autoconfiguration, and revisit with `@SpringBootTest` wiring once STAGE4-029 exists; record whichever approach is actually used in the Implementation Log) against a real PostgreSQL container with `V1..V4` migrated;
- test cases: (1) bootstrap with valid config on empty DB creates admin+role+assignment+audit exactly once; (2) two concurrent bootstrap attempts (real threads, real transactions) against the same schema result in exactly one admin user, no duplicate-login DB error escaping as a startup failure for the "loser" thread; (3) missing config on empty DB throws and leaves zero rows in `users`/`roles`; (4) permission synchronization after this module's own registered Capability produces the exact 12 active `permission_definitions` rows.

### Public contracts that may change

- none.

### Acceptance criteria

- [ ] all four scenarios pass against real PostgreSQL;
- [ ] scenario (3)'s rollback leaves the DB in exactly its pre-test state (`SELECT COUNT(*) FROM security.users` = 0).

### Required tests

- `SecurityBootstrapPostgresIntegrationIT` (the task's whole deliverable).

### Verification commands

```bash
mvn -q -pl :tmp-security verify -Dit.test=SecurityBootstrapPostgresIntegrationIT
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Bootstrap correctness confirmed under real transactions and real concurrency.

---

## STAGE4-020 ? `Session` model and `SessionContext`

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-002
**Module:** tmp-security

### Goal

??????????? immutable in-memory `Session` ? thread-safe application-wide `SessionContext` (?? ?????????????, ??? timeout).

### Required documents

- Security Specification (???????????????? ??????);
- Stage 4 task §10 (?????? ????????? ?? logout/???????? ??????????; ?? ???????? ? PostgreSQL; ?? ???????? password hash; thread-safe ??? ??????; ????????? ??? logout/shutdown).

### Required code context

- `SessionId`/`UserId`/`Login` (STAGE4-002).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/domain/Session.java` (new);
- `tmp-security/src/main/java/com/tmp/security/application/SessionContext.java` (new);
- matching tests under `tmp-security/src/test/java/com/tmp/security/domain/` and `.../application/`.

### Forbidden

- any field on `Session` carrying `PasswordHash`;
- persisting `Session`/`SessionContext` state to any repository/table.

### Implementation requirements

- `Session`: immutable value (`SessionId id, UserId userId, Login login, Instant startedAt`); no permission snapshot stored on `Session` itself (per Design decision reinforcing ADR-020 ? effective permissions are always recomputed live via `AuthorizationApplicationService`, STAGE4-022, never cached on the session).
- `SessionContext`: a single application-scoped bean holding at most one current `Session` (single logged-in user per running desktop process, consistent with "???????????? ?????? ? ??????? ??? ??????? ??????????" ? one session per process); `open(Session)`, `close()`, `current()` returns `Optional<Session>`; internally uses a `volatile` reference or `AtomicReference` for thread-safe reads without needing a lock (writes only happen on login/logout/shutdown, all rare, serialized by the caller).

### Public contracts that may change

- none in `com.tmp.security.api` yet (session read-only view exposed publicly in STAGE4-028 via a DTO, not this raw type).

### Acceptance criteria

- [ ] `SessionContext.current()` is empty before any `open()` call and after `close()`;
- [ ] concurrent reads from multiple threads while a single writer calls `open`/`close` never observe a torn/partial state (visibility guaranteed by `AtomicReference`/`volatile`).

### Required tests

- `SessionTest`: construction/immutability.
- `SessionContextTest`: open/close/current lifecycle, concurrent-read visibility (a simple multi-thread read-after-write test).

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=SessionTest,SessionContextTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A safe, non-persistent session holder ready for Authentication (STAGE4-021) and Authorization (STAGE4-022).

---

## STAGE4-021 ? Authentication Application Service (login/logout/currentSession/isAuthenticated)

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-004, STAGE4-011, STAGE4-015, STAGE4-020, STAGE4-009, STAGE4-013
**Module:** tmp-security

### Goal

??????????? ????/????? ? ?????? generic ?????????? ?? ?????? ? ??????? ????? ???????, ??? ????????? ????????????? ????????????.

### Required documents

- Security Specification (??????; ???????????????? ??????);
- Stage 4 task §10 (?????? ?????????? ? ?????????/??????????? ?????; §12 audit ? "?????????? ?????????? ??????? ????????????" per Database Spec §14, meaning login audit is written even though the session itself is not part of a "business" rollback boundary).

### Required code context

- `User`/`UserRepository` (STAGE4-004); `PasswordHasher` (STAGE4-003/015); `Session`/`SessionContext` (STAGE4-020); `SecurityAuditEvent`/`AuditOperation.LOGIN_SUCCESS`/`LOGIN_FAILURE`/`LOGOUT`/`SecurityAuditRepository` (STAGE4-009).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/domain/AuthenticationFailedException.java` (new, in Domain since it's a Domain-meaningful failure, thrown to the caller after the generic-message contract is applied);
- `tmp-security/src/main/java/com/tmp/security/application/AuthenticationApplicationService.java` (new);
- matching tests under `tmp-security/src/test/java/com/tmp/security/application/`.

### Forbidden

- any branch of the failure path that returns a *different* message for "user not found" vs "wrong password" vs "user deleted" (single generic message string for all three, per Stage 4 task §10);
- logging the attempted password anywhere, success or failure.

### Implementation requirements

- `login(Login login, char[] password)`: looks up `findByLoginIgnoreCase`; if absent, or `status != ACTIVE`, or `passwordHasher.matches(password, user.passwordHash())` is `false` ? append `SecurityAuditEvent(LOGIN_FAILURE, actorUserId = user's id if found else null, actorLoginSnapshot = the attempted login text, ...)` in its own transaction (audited even though authentication "failed" ? Stage 4 task explicitly requires failed-login audit) and throw `AuthenticationFailedException("???????? ????? ??? ??????")`; if all checks pass ? `sessionContext.open(new Session(...))`, append `SecurityAuditEvent(LOGIN_SUCCESS, actorUserId = user.id(), ...)` in the same transaction as the audit write (the session itself is never persisted, so "same transaction" here means the DB audit INSERT commits atomically ? there is nothing else to roll back), return a session view.
- `logout()`: if a session is open, append `SecurityAuditEvent(LOGOUT, ...)`, then `sessionContext.close()`.
- `currentSession()`/`isAuthenticated()`: thin delegations to `SessionContext`.
- Every code path clears any local `char[]` copy of the password as soon as it is no longer needed (best-effort defensive clearing, documented, not a strict guarantee against a debugger, but present).

### Public contracts that may change

- none in `com.tmp.security.api` yet (the public-facing `AuthenticationService` faзade is assembled in STAGE4-028 by delegating to this Application Service).

### Acceptance criteria

- [ ] unknown login, wrong password, and deleted-user login all produce the exact same exception message;
- [ ] successful login opens exactly one session and audits `LOGIN_SUCCESS`;
- [ ] every failure path audits `LOGIN_FAILURE`, including for a login that does not exist at all (audit row has `actor_user_id = NULL`, `actor_login = <attempted text>`);
- [ ] `logout()` on a session-less context is a safe no-op (no exception, no audit row);
- [ ] no test assertion or production code path ever compares the plaintext password to a logged/audited string.

### Required tests

- `AuthenticationApplicationServiceTest`: success, unknown-login failure, wrong-password failure, deleted-user failure (all three failures asserted to share the identical exception message), logout with/without active session, audit row content for each case (via a fake in-memory `SecurityAuditRepository`).

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=AuthenticationApplicationServiceTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A fully-tested Authentication Application Service ready for the public faзade (STAGE4-028) and the Login Screen (STAGE4-032).

---

## STAGE4-022 ? Authorization Application Service, `AccessDeniedException`, secured-operation fixture

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-008, STAGE4-020, STAGE4-017
**Module:** tmp-security

### Goal

??????????? ???????????????? ???????? ??????? (`hasPermission`/`requirePermission`/`effectivePermissions`) ? ?????? ?????????? ??????????, ???? ??????????? fixture, ???????????????, ??? ??????? UI-??????? ?? ???????? ????????.

### Required documents

- Stage 4 task §11 (?????? ?????????? ? Authorization API; secured-operation fixture);
- this file's "Design decisions" §6.

### Required code context

- `EffectivePermissionCalculator` (STAGE4-008); `SessionContext` (STAGE4-020); `CapabilityEngine.activePermissions()` (`com.tmp.capability.api`); `UserRepository`/`RoleRepository`/`RoleAssignmentRepository`/`PermissionOverrideRepository` (loading the current user's roles/overrides for the live calculation).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/domain/AccessDeniedException.java` (new; Domain-level, since "access denied" is a Domain-meaningful outcome, not an infrastructure error);
- `tmp-security/src/main/java/com/tmp/security/application/AuthorizationApplicationService.java` (new);
- `tmp-security/src/main/java/com/tmp/security/application/securedfixture/SecuredOperationFixture.java` (new ? a tiny technical demo class: one method `void performSecuredOperation(PermissionId required)` that calls `requirePermission(required)` then returns a fixed success marker; used only by tests, not wired into any real screen);
- matching tests under `tmp-security/src/test/java/com/tmp/security/application/`.

### Forbidden

- caching/storing the computed effective-permission set anywhere beyond the single method call that computed it (per ADR-020 / Design decision ? always recomputed, never a session field);
- letting `requirePermission` succeed when there is no open session (absence of session ? deny, per Stage 4 task §11).

### Implementation requirements

- `hasPermission(PermissionId id)`: `false` if no open session; else compute `EffectivePermissionCalculator.isGranted(id, currentUserOverrides, currentUserRoles)` **and** `id` is present in `capabilityEngine.activePermissions()` (both conditions required ? inactive permission always denies, per Design decision §6); never throws.
- `requirePermission(PermissionId id)`: calls `hasPermission(id)`; if `false`, throws `AccessDeniedException` with a message that names the permission id but never leaks other users' data or password material (permission ids are not secret ? they are public metadata already visible via `CapabilityEngine.activePermissions()`).
- `effectivePermissions()`: returns the full computed `Set<PermissionId>` for the current session's user (empty set if no session).
- `SecuredOperationFixture`: constructor takes an `AuthorizationApplicationService`; `performSecuredOperation(PermissionId required)` unconditionally calls `authorization.requirePermission(required)` before doing anything else ? used by the fixture test (and later, STAGE4-034's UI test) to prove that even if a caller bypasses a hidden UI command, the direct call still enforces the check.

### Public contracts that may change

- none in `com.tmp.security.api` yet (public faзade assembled in STAGE4-028).

### Acceptance criteria

- [ ] no session ? `hasPermission` is `false` for every id, `requirePermission` always throws;
- [ ] a permission granted via role but currently inactive (its owning Capability deactivated) ? denied;
- [ ] individual REVOKE overrides a role grant ? denied even though role grants it and the permission is active;
- [ ] `SecuredOperationFixture.performSecuredOperation(...)` throws `AccessDeniedException` when the required permission is missing, and succeeds when granted ? proving direct invocation is always checked regardless of any UI-level hiding decision made elsewhere.

### Required tests

- `AuthorizationApplicationServiceTest`: no-session denial, active+granted allow, inactive-permission denial, individual-REVOKE-over-role-grant denial, individual-GRANT-without-role allow, multi-role union allow.
- `SecuredOperationFixtureTest`: allowed vs denied direct-call behaviour.

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=AuthorizationApplicationServiceTest,SecuredOperationFixtureTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A fully-tested Authorization Application Service and a reusable secured-operation fixture, ready for the public faзade (STAGE4-028) and the Access Denied Screen / navigation-gating UI (STAGE4-033/034).

---

## STAGE4-023 ? User Administration Application Service (create/update/logical delete)

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-004, STAGE4-011, STAGE4-015, STAGE4-022, STAGE4-009
**Module:** tmp-security

### Goal

??????????? ?????????????? ???????? ????????????????? ????????????? ? ???????????? ????????? ???? ? ??????? ? ????? ??????????.

### Required documents

- Stage 4 task §14 (mutating operation pipeline: validate ? authorize ? mutate domain ? persist ? audit ? one transaction);
- Security Specification (?????????????????).

### Required code context

- `User`/`UserRepository`/`DuplicateLoginException` (STAGE4-004/011); `PasswordHasher` (STAGE4-015); `AuthorizationApplicationService`/`SecurityPermissions.USERS_*` (STAGE4-022/016); audit types (STAGE4-009).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/application/UserAdministrationApplicationService.java` (new);
- extend `UserRepository` (STAGE4-004) with a paging/listing query method now that a real caller needs it: `findPage(int pageIndex, int pageSize, UserStatus statusFilter)` and matching `JdbcUserRepository` implementation update;
- matching tests under `tmp-security/src/test/java/com/tmp/security/application/` and updated `tmp-security/src/test/java/com/tmp/security/persistence/JdbcUserRepositoryTest.java`.

### Forbidden

- creating/updating a user without first calling `authorization.requirePermission(...)` (no operation may skip this ? even for the very first bootstrap admin, which is created by a separate, non-`requirePermission`-gated bootstrap path in STAGE4-018, explicitly documented as the one exception since no session/permission exists yet at first boot);
- returning `User`/`PasswordHash` directly from any method (only DTOs, defined together with the public faзade in STAGE4-028 ? this task may return the Domain `User` internally to callers *within the module* for now, with the DTO mapping added in STAGE4-028, since the public API package does not exist as consumable yet outside the module boundary at this point in the sequence).

### Implementation requirements

- `createUser(Login, DisplayName, char[] initialPassword)`: `requirePermission(USERS_CREATE)`; construct `User.createActive(...)` with hashed password; `save()` (translates `DuplicateLoginException` to a clear caller-facing exception); audit `USER_CREATED`; all in one `@Transactional` method.
- `updateUser(UserId, DisplayName newDisplayName)`: `requirePermission(USERS_UPDATE)`; load, `withDisplayName`, save (optimistic lock surfaces as-is to the caller), audit `USER_UPDATED`; one transaction.
- `deleteUser(UserId)`: `requirePermission(USERS_DELETE)`; load, `deleted(clock)`, save, audit `USER_DELETED`; one transaction. (Login change is intentionally not offered as a separate operation ? not required by the Security Specification and would complicate the case-insensitive-uniqueness invariant without a stated business need; noted here so the omission is a documented decision, not an oversight.)
- `listUsers(int pageIndex, int pageSize, UserStatus statusFilter)`: `requirePermission(USERS_VIEW)`; delegates to the new `UserRepository.findPage(...)`.

### Public contracts that may change

- `UserRepository` (internal Domain port) gains `findPage(...)` ? internal contract, not yet public.

### Acceptance criteria

- [ ] every method throws `AccessDeniedException` and performs zero persistence when the caller lacks the required permission (verified with a fake `AuthorizationApplicationService` returning denial);
- [ ] `createUser` with a duplicate login surfaces a clear exception and persists nothing;
- [ ] `deleteUser` never physically removes the row (status becomes `DELETED`, row still present, still returned by `listUsers` when `statusFilter = DELETED` or `null`);
- [ ] each successful mutation writes exactly one audit row with the correct operation.

### Required tests

- `UserAdministrationApplicationServiceTest`: one test per acceptance-criteria bullet, using fakes for repository/authorization/audit.
- `JdbcUserRepositoryTest` (extended): `findPage` pagination/filter correctness (H2).

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=UserAdministrationApplicationServiceTest,JdbcUserRepositoryTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Fully-tested user administration, ready for password operations (STAGE4-024), the public faзade (STAGE4-028), and the User Administration Screen (STAGE4-035).

---

## STAGE4-024 ? Password change / reset Application Services

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-023
**Module:** tmp-security

### Goal

??????????? ??????????????? ????? ?????? (? ????????? ???????) ? ???????????????? ????? (? ????????? ????, ??? ??????? ??????), ? ??????? ? ????? ??????????.

### Required documents

- Stage 4 task §9 (?????? ??????????: old-password check for self-change; reset needs no old password but needs permission; hash differs each time; ??????? ? audit/exception/log).

### Required code context

- `User`/`UserRepository` (STAGE4-004); `PasswordHasher` (STAGE4-015); `AuthorizationApplicationService`/`SecurityPermissions.USERS_RESET_PASSWORD` (STAGE4-022/016); `SessionContext` (STAGE4-020, to identify "self" for self-change); audit types (STAGE4-009).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/application/PasswordApplicationService.java` (new);
- `tmp-security/src/main/java/com/tmp/security/domain/InvalidCurrentPasswordException.java` (new);
- matching tests under `tmp-security/src/test/java/com/tmp/security/application/`.

### Forbidden

- accepting an old-password parameter on the admin-reset method (its absence *is* the enforcement ? no parameter to check means no old-password verification path exists at all, matching the spec exactly);
- including any password/hash value in `InvalidCurrentPasswordException`'s message.

### Implementation requirements

- `changeOwnPassword(char[] currentPassword, char[] newPassword)`: requires an open session (self-service, no explicit `requirePermission` call ? every authenticated user may change their own password, per Security Specification "???????????? ????? ?????????????? ???????? ??????"); loads the current session's user, verifies `passwordHasher.matches(currentPassword, user.passwordHash())`, else throws `InvalidCurrentPasswordException`; on success, `withPasswordHash(hash(newPassword))`, save, audit `PASSWORD_CHANGED` (actor = self); one transaction.
- `resetPassword(UserId targetUserId, char[] newPassword)`: `requirePermission(USERS_RESET_PASSWORD)`; loads target user (any caller, including resetting another admin's password ? no additional restriction stated in the spec), `withPasswordHash(hash(newPassword))`, save, audit `PASSWORD_RESET` (actor = the acting admin, target = `targetUserId`); one transaction; no old-password parameter exists.

### Public contracts that may change

- none new beyond this task's internal types.

### Acceptance criteria

- [ ] `changeOwnPassword` with a wrong current password throws `InvalidCurrentPasswordException` and persists nothing;
- [ ] `changeOwnPassword` with the correct current password updates the hash and audits `PASSWORD_CHANGED`;
- [ ] `resetPassword` without `USERS_RESET_PASSWORD` throws `AccessDeniedException` and persists nothing;
- [ ] `resetPassword` with permission updates the hash and audits `PASSWORD_RESET`, with no old-password check performed (verified by the method signature itself having no such parameter, and by a test that resets successfully without ever supplying/knowing the old password);
- [ ] neither method's exception message nor audit `safeDescription` ever contains a password or hash value (property-based-style test: construct with several distinct password values, assert none appear in any thrown exception's message or in the captured audit event).

### Required tests

- `PasswordApplicationServiceTest`: all acceptance-criteria bullets, using fakes.

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=PasswordApplicationServiceTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Fully-tested password operations, ready for the public faзade (STAGE4-028) and the User Administration Screen (STAGE4-035).

---

## STAGE4-025 ? Role Administration Application Service (create/update/delete-if-unassigned)

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-005, STAGE4-011, STAGE4-012, STAGE4-022
**Module:** tmp-security

### Goal

??????????? ?????????????? ???????? ????????????????? ?????, ??????? ?????? ???????? ??????????? ????.

### Required documents

- Stage 4 task §6 (???????? ???? ?????? ??? ?????????? ??????????? ?????????????), §14 (transaction pipeline).

### Required code context

- `Role`/`RoleRepository` (STAGE4-005); `RoleAssignmentRepository.countUsersForRole` (STAGE4-007/012); `AuthorizationApplicationService`/`SecurityPermissions.ROLES_*` (STAGE4-022/016); audit types (STAGE4-009).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/application/RoleAdministrationApplicationService.java` (new);
- `tmp-security/src/main/java/com/tmp/security/domain/RoleInUseException.java` (new);
- matching tests under `tmp-security/src/test/java/com/tmp/security/application/`.

### Forbidden

- deleting a role's `role_permissions` rows without deleting the role itself in the same operation (no orphaned permission rows ? handled naturally by the FK `ON DELETE` default `NO ACTION`, meaning delete must be blocked at the application layer *before* attempting the SQL delete, which this task implements; no cascading delete is introduced).

### Implementation requirements

- `createRole(String name, String description)`: `requirePermission(ROLES_CREATE)`; `Role.create(...)`, save, audit `ROLE_CREATED`; one transaction.
- `updateRole(RoleId, String name, String description)`: `requirePermission(ROLES_UPDATE)`; load, `withName`/`withDescription`, save, audit `ROLE_UPDATED`; one transaction.
- `grantPermissionToRole(RoleId, PermissionId)` / `revokePermissionFromRole(RoleId, PermissionId)`: `requirePermission(PERMISSIONS_ASSIGN)`; load, `grantPermission`/`revokePermission`, save, audit `ROLE_PERMISSIONS_CHANGED`; one transaction each.
- `deleteRole(RoleId)`: `requirePermission(ROLES_DELETE)`; if `roleAssignmentRepository.countUsersForRole(id) > 0` ? throw `RoleInUseException` (no persistence performed); else `roleRepository.deleteById(id)`, audit `ROLE_DELETED`; one transaction.

### Public contracts that may change

- none new beyond this task's internal types.

### Acceptance criteria

- [ ] each method enforces its stated permission and performs zero persistence on denial;
- [ ] `deleteRole` on a role with ?1 assigned user throws `RoleInUseException` and does not delete the row;
- [ ] `deleteRole` on an unassigned role succeeds and audits `ROLE_DELETED`;
- [ ] `grantPermissionToRole` is idempotent (calling twice with the same permission does not error, per `Role.grantPermission`'s idempotency from STAGE4-005) and audits once per call regardless.

### Required tests

- `RoleAdministrationApplicationServiceTest`: one test per acceptance-criteria bullet, using fakes.

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=RoleAdministrationApplicationServiceTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Fully-tested role administration, ready for the public faзade (STAGE4-028) and the Role Administration Screen (STAGE4-036).

---

## STAGE4-026 ? Role assignment/revocation and individual permission grant/revoke/remove-override Application Services

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-007, STAGE4-012, STAGE4-022, STAGE4-025
**Module:** tmp-security

### Goal

??????????? ??????????/????? ????? ???????????? ? ?????????????? GRANT/REVOKE/???????? override, ? ??????? ? ????? ??????????.

### Required documents

- Stage 4 task §6 (assign/revoke role; individual grant/revoke; §12 audit list ? assignment, revocation, individual GRANT, individual REVOKE, override removal).

### Required code context

- `RoleAssignmentRepository`/`PermissionOverrideRepository` (STAGE4-007/012); `AuthorizationApplicationService`/`SecurityPermissions.ROLES_ASSIGN`/`PERMISSIONS_ASSIGN` (STAGE4-022/016); `UserRepository`/`RoleRepository` (existence checks); audit types (STAGE4-009).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/application/RoleAssignmentApplicationService.java` (new);
- `tmp-security/src/main/java/com/tmp/security/application/PermissionOverrideApplicationService.java` (new);
- matching tests under `tmp-security/src/test/java/com/tmp/security/application/`.

### Forbidden

- assigning a role or granting a permission to a `DELETED` user (validated by loading the `User` and checking `isActive()` before mutating the assignment/override tables ? a deleted user "???????? ????????? ??? ?????? ? ???????????? ??????" but not for new grants).

### Implementation requirements

- `RoleAssignmentApplicationService.assignRole(UserId, RoleId)`: `requirePermission(ROLES_ASSIGN)`; verify target user is `ACTIVE` and role exists; `roleAssignmentRepository.assign(...)`; audit `ROLE_ASSIGNED`; one transaction.
- `RoleAssignmentApplicationService.revokeRole(UserId, RoleId)`: `requirePermission(ROLES_ASSIGN)`; `roleAssignmentRepository.revoke(...)`; audit `ROLE_REVOKED`; one transaction.
- `PermissionOverrideApplicationService.grantIndividualPermission(UserId, PermissionId)` / `revokeIndividualPermission(UserId, PermissionId)`: `requirePermission(PERMISSIONS_ASSIGN)`; verify target user is `ACTIVE`; `permissionOverrideRepository.save(IndividualPermissionOverride.of(..., GRANT|REVOKE, clock))`; audit `PERMISSION_GRANTED`/`PERMISSION_REVOKED`; one transaction.
- `PermissionOverrideApplicationService.removeOverride(UserId, PermissionId)`: `requirePermission(PERMISSIONS_ASSIGN)`; `permissionOverrideRepository.remove(...)`; audit `PERMISSION_OVERRIDE_REMOVED`; one transaction.

### Public contracts that may change

- none new beyond this task's internal types.

### Acceptance criteria

- [ ] each method enforces its stated permission and performs zero persistence on denial;
- [ ] assigning a role to a `DELETED` user is rejected with a clear domain exception, no row written;
- [ ] flipping an override from `GRANT` to `REVOKE` (or vice versa) on the same user/permission updates the single existing row (no duplicate row), audited each time it's called;
- [ ] `removeOverride` on a non-existent override is a safe no-op (no exception), still audits `PERMISSION_OVERRIDE_REMOVED` only if a row actually existed to remove (verified by return-value/repository state, not by audit-count alone, to avoid over-specifying "no-op audit" behaviour beyond what's testable).

### Required tests

- `RoleAssignmentApplicationServiceTest`, `PermissionOverrideApplicationServiceTest`: one test per acceptance-criteria bullet, using fakes.

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=RoleAssignmentApplicationServiceTest,PermissionOverrideApplicationServiceTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Fully-tested assignment/override administration, ready for the public faзade (STAGE4-028) and the Role Administration Screen (STAGE4-036).

---

## STAGE4-027 ? Audit Query Application Service (read-only, paginated/filtered)

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-013, STAGE4-022
**Module:** tmp-security

### Goal

??????????? read-only ???????? ??????, ????????? ?????? ? ??????????? `security.audit.view`.

### Required documents

- Stage 4 task §12 ("Audit API read-only"), §18 (pagination/filtering).

### Required code context

- `SecurityAuditRepository`/`AuditQueryFilter` (STAGE4-009/013); `AuthorizationApplicationService`/`SecurityPermissions.AUDIT_VIEW` (STAGE4-022/016).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/application/AuditQueryApplicationService.java` (new);
- matching tests under `tmp-security/src/test/java/com/tmp/security/application/`.

### Forbidden

- any mutating method on this class (query-only, matching "Audit API read-only" literally ? the class has no method that writes).

### Implementation requirements

- `queryAuditEvents(AuditQueryFilter filter, int pageIndex, int pageSize)`: `requirePermission(AUDIT_VIEW)`; delegates to `securityAuditRepository.findPage(...)`, returns Domain `SecurityAuditEvent` list to internal callers (DTO mapping added in STAGE4-028) plus `countAuditEvents(filter)` for total-count/pagination UI needs, also `requirePermission`-gated.

### Public contracts that may change

- none new beyond this task's internal type.

### Acceptance criteria

- [ ] both methods throw `AccessDeniedException` without `AUDIT_VIEW`;
- [ ] with permission, results match the underlying repository's filtered/paginated output exactly.

### Required tests

- `AuditQueryApplicationServiceTest`: denial without permission, pass-through correctness with permission, using fakes.

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=AuditQueryApplicationServiceTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A fully-tested, read-only audit query service, ready for the public faзade (STAGE4-028) and the Security Audit Screen (STAGE4-037).

---

## STAGE4-028 ? Public `com.tmp.security.api` facade types, DTOs, and exceptions

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-021, STAGE4-022, STAGE4-023, STAGE4-024, STAGE4-025, STAGE4-026, STAGE4-027
**Module:** tmp-security

### Goal

??????? ????????????? ????????? ????????? `com.tmp.security.api`, ???????????? ?? ???? ????? ????????????? Application Services, ??? ??????? ????/??????, ????????????? ?????? ??? ??? ???.

### Required documents

- Stage 4 task §3 (????????? API `com.tmp.security.api..`; ?????????? ?????????? ?????????? ?????? ???????), §10/§11 (Authentication/Authorization API shapes), §14 (application services list).

### Required code context

- every Application Service produced in STAGE4-017..027 (this task only wires/wraps, adds no new business logic ? "Application Services ??????? ??????? ?????? ???????????? ????????? Authorization API Security" means these wrappers are the *only* thing external modules ever call).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/api/AuthenticationService.java` (new, interface: `login`, `logout`, `currentSession`, `isAuthenticated`);
- `tmp-security/src/main/java/com/tmp/security/api/AuthorizationService.java` (new, interface: `hasPermission`, `requirePermission`, `effectivePermissions`);
- `tmp-security/src/main/java/com/tmp/security/api/UserAdministrationService.java` (new, interface wrapping STAGE4-023/024);
- `tmp-security/src/main/java/com/tmp/security/api/RoleAdministrationService.java` (new, interface wrapping STAGE4-025/026);
- `tmp-security/src/main/java/com/tmp/security/api/AuditQueryService.java` (new, interface wrapping STAGE4-027);
- `tmp-security/src/main/java/com/tmp/security/api/AccessDeniedException.java` (new, public re-throwable type ? or expose the Domain one directly if its package placement already satisfies "public API"; **decision**: move `AccessDeniedException`/`AuthenticationFailedException` from `com.tmp.security.domain` into `com.tmp.security.api` in this task, since external callers must be able to catch them by type, matching how `com.tmp.capability.api.DependencyValidationException` lives in the Capability Engine's `api` package rather than an internal one);
- DTOs: `UserSummary`, `RoleSummary`, `PermissionSummary`, `AuditEventSummary`, `SessionSummary` (new, in `com.tmp.security.api`, immutable records/classes, **no** `PasswordHash`/password field anywhere);
- `tmp-security/src/main/java/com/tmp/security/api/package-info.java` update (finalize documentation);
- adjust STAGE4-021/022 files to move the two exception classes as described (small, mechanical, within this task's allowed scope since it directly serves this task's goal).

### Forbidden

- any DTO field typed `PasswordHash`, `char[]` password, or raw hash `String`;
- any internal Domain/Application/Persistence type appearing in a public method signature (only `com.tmp.security.api` types + `java.*`/`com.tmp.core.api`/`com.tmp.capability.api` types are allowed in public method signatures).

### Implementation requirements

- Each public interface's implementation is a thin adapter class in `com.tmp.security.application` (e.g. `DefaultAuthenticationService implements AuthenticationService`) that maps DTOs ? Domain types and delegates to the corresponding Application Service ? no new business rule is introduced here.
- `UserSummary`/etc. carry only display-safe fields (`UserId`, `Login`, `DisplayName`, `UserStatus`, `version`, timestamps for `UserSummary` ? explicitly no `passwordHash` field, not even a redacted placeholder field, since the type should not even hint at internal hashing details).

### Public contracts that may change

- this task **is** the introduction of the stable public API surface: `AuthenticationService`, `AuthorizationService`, `UserAdministrationService`, `RoleAdministrationService`, `AuditQueryService`, `AccessDeniedException`, `AuthenticationFailedException`, `UserSummary`, `RoleSummary`, `PermissionSummary`, `AuditEventSummary`, `SessionSummary`, plus the identity value objects already introduced in STAGE4-002.

### Acceptance criteria

- [ ] reflective scan of every class in `com.tmp.security.api` finds no field/method whose declared type is `PasswordHash`, `char[]`, or contains the substring "hash"/"password" in a way that could return credential material (a dedicated ArchUnit-style or reflection-based unit test enforces this, run now and again in STAGE4-039's architecture test);
- [ ] every public interface method compiles and delegates correctly to its backing Application Service (verified by adapter unit tests);
- [ ] `toString()` of every DTO never contains a password/hash value (there is none to contain, by construction).

### Required tests

- `SecurityApiSurfaceNoCredentialLeakTest` (reflection-based, scans `com.tmp.security.api` classes/records for any field/return type matching a small denylist of type names ? `PasswordHash`, `char[]`, "Hash" in a suspicious position).
- `DefaultAuthenticationServiceTest`, `DefaultAuthorizationServiceTest`, `DefaultUserAdministrationServiceTest`, `DefaultRoleAdministrationServiceTest`, `DefaultAuditQueryServiceTest`: adapter delegation correctness (thin, mostly mapping-verification tests).

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=SecurityApiSurfaceNoCredentialLeakTest,DefaultAuthenticationServiceTest,DefaultAuthorizationServiceTest,DefaultUserAdministrationServiceTest,DefaultRoleAdministrationServiceTest,DefaultAuditQueryServiceTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

The complete, stable `com.tmp.security.api` surface that `tmp-ui-shell` and any future module will depend on.

---

## STAGE4-029 ? Security Spring auto-configuration, `PlatformComponent`, and startup wiring

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-028, STAGE4-018, STAGE4-016
**Module:** tmp-security

### Goal

??????? ???????????? beans ??? facade/services/`PasswordEncoder`/`SessionContext`, ???????????????? Security ??? Platform Component, ?????????? ??????? ??????? (persistence ? permission sync ? bootstrap admin).

### Required documents

- Stage 4 task §16 (??? ?????????? ? auto-configuration ? bean cardinality);
- this file's "Design decisions" §7.

### Required code context

- `CapabilityEngineAutoConfiguration`/`CapabilityEnginePlatformComponent` (`tmp-capability-engine`, precedent for `@AutoConfigureAfter` + `@PostConstruct` component registration pattern);
- `DocumentEngineAutoConfiguration`/`DocumentEnginePlatformRegistrar` (secondary precedent).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/SecurityAutoConfiguration.java` (new);
- `tmp-security/src/main/java/com/tmp/security/SecurityPlatformComponent.java` (new, package-private);
- `tmp-security/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` (new);
- matching tests under `tmp-security/src/test/java/com/tmp/security/`.

### Forbidden

- defining more than one bean of any public faзade/service/`PasswordEncoder`/`SessionContext` type (enforced by simply not declaring duplicates ? verified by a Spring context test asserting exactly one bean per type, same style as `CapabilityEngineAutoConfigurationTest`);
- calling `bootstrapAdministratorApplicationService.ensureBootstrapAdministrator()` from anywhere other than `SecurityPlatformComponent.initialize()`/`start()` (single, well-defined trigger point).

### Implementation requirements

- `SecurityAutoConfiguration`: `@AutoConfiguration` `@AutoConfigureAfter(name = {"com.tmp.core.PlatformCoreAutoConfiguration", "com.tmp.infra.db.DatabaseAutoConfiguration", "com.tmp.capability.CapabilityEngineAutoConfiguration"})`; `@Bean` methods for: `BCryptPasswordHasher` (as the sole `PasswordHasher`), all `Jdbc*Repository` adapters, `SessionContext`, every Application Service (STAGE4-017..027), every public faзade adapter (STAGE4-028), `SecurityAdministrationCapability` (STAGE4-016, so it's discoverable in `List<Capability>`), `SecurityPlatformComponent`, and a `@PostConstruct`-driven registrar (mirroring `CapabilityEnginePlatformRegistrar`) that calls `platformCore.registerComponent(securityPlatformComponent)`.
- `SecurityPlatformComponent implements PlatformComponent`: `metadata()` = `ComponentType.SERVICE`, id `"security"`; `initialize(PlatformCore)` calls `permissionSynchronizationApplicationService.synchronize()` then `bootstrapAdministratorApplicationService.ensureBootstrapAdministrator()`; `start()`/`stop()` are no-ops (nothing further to start/stop ? sessions are cleared explicitly on logout/shutdown by the UI/bootstrap layer, STAGE4-038, not by this component's lifecycle).
- `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` lists `com.tmp.security.SecurityAutoConfiguration`.

### Public contracts that may change

- none (pure wiring task).

### Acceptance criteria

- [ ] full Spring context (`tmp-bootstrap-app`-style test, or a focused `@SpringBootTest` within `tmp-security` using H2/Testcontainers) starts with exactly one bean of each public faзade/service type;
- [ ] `SecurityPlatformComponent` registers and initializes strictly after `CapabilityEnginePlatformComponent` (verified via `LifecycleManager.allStates()`/ordering assertion, or via a synchronization-sensitive fake `CapabilityEngine` that records whether `activateAll()` was already called when Security's `initialize()` runs).

### Required tests

- `SecurityAutoConfigurationTest` (bean-cardinality + ordering, mirroring `CapabilityEngineAutoConfigurationTest`).

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=SecurityAutoConfigurationTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A fully-wired, single-bean-per-contract Security module, ready to be added as a dependency of `tmp-bootstrap-app`/`tmp-ui-shell`/`tmp-architecture-tests`.

---

## STAGE4-030 ? `tmp-security` end-to-end PostgreSQL Testcontainers IT (mutation+audit same-transaction rollback, full role/permission flow)

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-029
**Module:** tmp-security

### Goal

??????????? ?????? ????? (bootstrap ? login ? ???????? ????????????/???? ? ?????????? ? ??????????? ????? ? ?????) ?? ???????? PostgreSQL ? ???????? Spring-??????????, ??????? rollback mutation+audit ??? ??????.

### Required documents

- Stage 4 task §18 (mutation+audit rollback; permission synchronization; inactive permission denial ? full behavioural confirmation, closing out what STAGE4-014/019 left to Authorization/Authentication).

### Required code context

- `SecurityBootstrapPostgresIntegrationIT` (STAGE4-019) as the real-Spring-context precedent (revisited here with the now-complete `SecurityAutoConfiguration` from STAGE4-029).

### Allowed code scope

- `tmp-security/src/test/java/com/tmp/security/SecurityEndToEndPostgresIntegrationIT.java` (new).

### Forbidden

- any production code change to make this IT pass (a genuine defect found here re-opens the relevant earlier task, it is not patched ad hoc in this test-only task).

### Implementation requirements

- Full `@SpringBootTest`-style context against a real PostgreSQL Testcontainers instance with the complete `tmp-security` auto-configuration active;
- scenarios: bootstrap admin creation ? admin login succeeds; admin creates a second user + a role with 2 permissions, assigns role, grants one individual override ? `effectivePermissions()` for that user matches the expected union; forcing a simulated failure between the domain mutation and the audit write (e.g. a role-permission grant where the audit insert is made to fail via a test-only hook/spy) rolls back **both** the mutation and the audit row (transaction atomicity, per Stage 4 task §14); deactivating Security's own Capability (test-only toggle) causes a previously-granted `security.audit.view`-style check to be denied even though the role still lists it ? demonstrating inactive-permission denial end-to-end.

### Public contracts that may change

- none.

### Acceptance criteria

- [ ] all scenarios above pass against real PostgreSQL with the real Spring wiring from STAGE4-029.

### Required tests

- `SecurityEndToEndPostgresIntegrationIT` (the task's whole deliverable).

### Verification commands

```bash
mvn -q -pl :tmp-security verify -Dit.test=SecurityEndToEndPostgresIntegrationIT
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

End-to-end Security correctness confirmed against real PostgreSQL with the fully wired module ? closes out all `tmp-security`-internal Stage 4 work before UI tasks begin.

---

## STAGE4-031 ? `tmp-ui-shell` Spring wiring and Navigation Service foundation

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-028
**Module:** tmp-ui-shell

### Goal

?????? Spring ? `tmp-ui-shell` ???????, ??????? generic Navigation Service (screen registry + FXML loader ???????), ?? ???????? ?? ?????? ??????????? ?????? ? ???? ??????.

### Required documents

- UI/UX Specification (??????????? UI; FXML; Controller; ViewModel; JavaFX ? Spring);
- this file's "Design decisions" §8, §9.

### Required code context

- current `tmp-ui-shell` classes (`JavaFxShellApplication`, `JavaFxShellLauncher`, `EmptyMainShell` ? all read in full during Stage 4 planning);
- `CapabilityEngineAutoConfiguration`/`DocumentEngineAutoConfiguration` as `@AutoConfiguration` + `META-INF/spring/...imports` precedent.

### Allowed code scope

- `tmp-ui-shell/pom.xml` (add `spring-boot-starter`, `com.tmp:tmp-security`, `com.tmp:tmp-capability-engine`, `com.tmp:tmp-platform-core` dependencies; test-scope `spring-boot-starter-test`);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/navigation/ScreenRegistration.java` (new ? record: `screenId, fxmlClasspathResource, Supplier<Object> viewModelSupplier`);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/navigation/NavigationService.java` (new ? interface: `register(ScreenRegistration)`, `Parent load(String screenId)`; a small `ViewModelAware<T>` marker interface `setViewModel(T viewModel)` that Controllers may implement);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/navigation/DefaultNavigationService.java` (new, package-private);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/UiShellAutoConfiguration.java` (new, `@AutoConfiguration` `@AutoConfigureAfter(name = "com.tmp.security.SecurityAutoConfiguration")`, defines the `NavigationService` bean);
- `tmp-ui-shell/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` (new);
- matching tests under `tmp-ui-shell/src/test/java/com/tmp/ui/shell/navigation/`.

### Forbidden

- creating any concrete `.fxml` file or screen-specific Controller/ViewModel in this task (pure infrastructure ? screens follow in STAGE4-032..037);
- making `NavigationService` depend on any concrete screen type.

### Implementation requirements

- `DefaultNavigationService.load(String screenId)`: looks up the registered `ScreenRegistration`, creates an `FXMLLoader` for the classpath resource, calls `load()` (default controller factory ? reflection via `fx:controller`), then if the resulting controller implements `ViewModelAware`, calls `setViewModel(viewModelSupplier.get())`; returns the loaded `Parent`.
- `register(ScreenRegistration)` rejects a duplicate `screenId` (`IllegalStateException`) to catch wiring mistakes early.

### Public contracts that may change

- none (internal `tmp-ui-shell` infrastructure, no `tmp-ui-shell` public API package exists/is required by the Stage 4 task).

### Acceptance criteria

- [ ] `tmp-ui-shell` now has a Spring `ApplicationContext` bootable in tests (`spring-boot-starter` present, auto-configuration imports file present);
- [ ] `NavigationService.load(...)` on a registered screen id returns a non-null `Parent` and, for a test Controller implementing `ViewModelAware`, correctly injects the supplied ViewModel;
- [ ] registering a duplicate screen id throws.

### Required tests

- `DefaultNavigationServiceTest`: a tiny in-test FXML fixture (a trivial `.fxml` + Controller under `tmp-ui-shell/src/test/resources`/`src/test/java`) proving load + ViewModel injection + duplicate-id rejection.

### Verification commands

```bash
mvn -q -pl :tmp-ui-shell test -Dtest=DefaultNavigationServiceTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A generic, screen-agnostic Navigation Service ready for the six concrete screens (STAGE4-032..037).

---

## STAGE4-032 ? Login Screen (FXML/Controller/ViewModel) and login-gated startup

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-031, STAGE4-028
**Module:** tmp-ui-shell (+ tmp-bootstrap-app wiring)

### Goal

??????????? ????? ????? (FXML/Controller/ViewModel), ??????????????? ? `AuthenticationService`, ???????????? ?? ???????? ???????? ?????.

### Required documents

- UI/UX Specification (???????????? ??????????? ?????? ? ????? ?????; ????????? ???????????? ? ?????? ??? stack trace);
- Security Specification (???????????????? ??????); Stage 4 task §15 (Login Screen requirements exactly).

### Required code context

- `AuthenticationService`/`SessionSummary`/`AuthenticationFailedException` (`com.tmp.security.api`, STAGE4-028);
- `NavigationService`/`ScreenRegistration`/`ViewModelAware` (STAGE4-031).

### Allowed code scope

- `tmp-ui-shell/src/main/resources/com/tmp/ui/shell/screen/login/LoginScreen.fxml` (new);
- `tmp-ui-shell/src/main/resources/com/tmp/ui/shell/screen/login/LoginScreen.css` (new);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/screen/login/LoginController.java` (new);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/screen/login/LoginViewModel.java` (new);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/UiShellAutoConfiguration.java` (extend: register the login screen + `LoginViewModel` bean);
- matching tests under `tmp-ui-shell/src/test/java/com/tmp/ui/shell/screen/login/`.

### Forbidden

- `LoginController` implementing `ApplicationContextAware`, being annotated `@Component`/`@Controller`, or holding any Spring reference (per UI/UX Spec Controller rules ? it only implements `ViewModelAware<LoginViewModel>` and talks to the injected ViewModel);
- displaying the underlying `AuthenticationFailedException`'s stack trace or any technical detail beyond its message.

### Implementation requirements

- `LoginScreen.fxml`: login `TextField`, password `PasswordField`, login `Button`, an error `Label` (hidden by default), no self-registration/password-recovery control anywhere on the screen (matching Stage 4 task §15 exactly).
- `LoginViewModel` (Spring `@Bean`, not `@Component`, defined explicitly in `UiShellAutoConfiguration`): exposes JavaFX properties (`StringProperty login`, `StringProperty errorMessage`) and a `submit(char[] password)` method that calls `authenticationService.login(...)`; on `AuthenticationFailedException`, sets `errorMessage` to the caught exception's message (already the generic, safe message from STAGE4-021) and returns `false`; on success returns `true` and exposes the resulting `SessionSummary`.
- `LoginController implements ViewModelAware<LoginViewModel>`: wires FXML fields to the ViewModel's properties/bindings, calls `submit(...)` on button click, shows/hides the error label based on `errorMessage` being blank.
- Bootstrap integration: `DesktopBootstrap` now looks up the `NavigationService` bean (via the Spring context it already holds) and passes a small `UiShellEntryPoint` (new tiny record/interface in `tmp-ui-shell`, containing the `NavigationService` and the initial screen id `"login"`) into `JavaFxShellLauncher.launch(...)` (extending its static-field pattern per Design decision §9); `JavaFxShellApplication.start(Stage)` now calls `navigationService.load("login")` and sets it as the scene root, instead of `EmptyMainShell.attach(...)` directly (the Main Window flow itself is completed in STAGE4-033 ? for this task, a successful login may temporarily just show a placeholder "Login OK" state, finalized in STAGE4-033).

### Public contracts that may change

- none in `com.tmp.security.api`; `tmp-ui-shell` internal additions only.

### Acceptance criteria

- [ ] wrong credentials show the exact generic message from STAGE4-021, no stack trace visible anywhere in the UI;
- [ ] correct credentials call `authenticationService.login(...)` successfully and the ViewModel reports success;
- [ ] `LoginController` has zero Spring imports and is not annotated as a Spring bean.

### Required tests

- `LoginViewModelTest`: success/failure paths against a fake `AuthenticationService`, error-message propagation, no stack-trace-string leakage into `errorMessage`.
- `LoginControllerFxTest` (JavaFX unit test, matching `JavaFxShellSmokeTest`'s existing JavaFX-test-harness convention in this module): field bindings and button-click wiring against a fake `LoginViewModel`.

### Verification commands

```bash
mvn -q -pl :tmp-ui-shell test -Dtest=LoginViewModelTest,LoginControllerFxTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A working Login Screen gating application startup, ready for the Main Window redesign (STAGE4-033).

---

## STAGE4-033 ? Main Window redesign: permission-filtered navigation and logout

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-032, STAGE4-022
**Module:** tmp-ui-shell

### Goal

???????? `EmptyMainShell` ???????? ??????? ????? ? ??????? ?????????, ??????????? ?? ???????? Capability ? ??????????????? ?? ??????, ???? ???????? "?????".

### Required documents

- UI/UX Specification (??????? ????; ?????????; Architecture Rules AR-005); Stage 4 task §15/§16 (navigation filtered by permissions; logout returns Login Screen).

### Required code context

- `CapabilityEngine.activeNavigation()`/`activeCommands()`/`activeViews()` (`com.tmp.capability.api`); `AuthorizationService.hasPermission(...)` (`com.tmp.security.api`, STAGE4-028); `AuthenticationService.logout()`; this file's "Design decisions" §8 (navigation-id ? command-id gating convention).

### Allowed code scope

- `tmp-ui-shell/src/main/resources/com/tmp/ui/shell/screen/main/MainWindow.fxml` (new);
- `tmp-ui-shell/src/main/resources/com/tmp/ui/shell/screen/main/MainWindow.css` (new);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/screen/main/MainWindowController.java` (new);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/screen/main/MainWindowViewModel.java` (new);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/UiShellAutoConfiguration.java` (extend: register main window screen + ViewModel);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/EmptyMainShell.java` (remove ? fully superseded; confirm no remaining production reference before deleting; test file removed alongside if it becomes dead code);
- matching tests under `tmp-ui-shell/src/test/java/com/tmp/ui/shell/screen/main/`.

### Forbidden

- hardcoding a static list of navigation items (must be built from `CapabilityEngine.activeNavigation()` every time the window opens/refreshes, per UI/UX Spec "????????? ???????? ?????????????");
- allowing a hidden (permission-denied) navigation item to still be reachable via any enabled control on this screen (the Access Denied Screen's own bypass-prevention proof is STAGE4-034's concern, using the fixture; this screen's own job is simply to not render/enable what the user cannot see).

### Implementation requirements

- `MainWindowViewModel`: on construction/refresh, iterates `capabilityEngine.activeNavigation()`; for each item, looks up the matching `CommandDescriptor` (by `navigationId == commandId`, per Design decision §8) among `activeCommands()`; if found, item is shown only if `authorizationService.hasPermission(...)` holds for every `requiredPermissionIds()`; if no matching command exists, item is shown unconditionally (unrestricted navigation item); exposes an observable list of visible nav items (id + display name) and a `selectNavigation(String navigationId)` method that resolves the item's `viewId` and calls `navigationService.load(viewId)` to swap the content area; also exposes `logout()` delegating to `authenticationService.logout()`.
- `MainWindowController`: BorderPane layout (top bar, left navigation list, center content area, bottom status bar ? reusing the existing `EmptyMainShell` visual structure as a starting point, per UI/UX Spec's main-window diagram), wires the nav list to `selectNavigation`, wires a logout button to `logout()` and then instructs the shell (via a callback passed at construction, not via Spring) to return to the Login Screen.
- Remove `EmptyMainShell`/its test once `MainWindowController` fully supersedes it and `JavaFxShellApplication` no longer references it.

### Public contracts that may change

- none in `com.tmp.security.api`/`com.tmp.capability.api`.

### Acceptance criteria

- [ ] a navigation item whose command's required permission is missing does not appear in the rendered list;
- [ ] an unrestricted navigation item (no matching command) always appears;
- [ ] logout clears the session (`SessionContext.current()` becomes empty after) and the shell returns to the Login Screen;
- [ ] `EmptyMainShell` is fully removed with no leftover references (verified by compilation).

### Required tests

- `MainWindowViewModelTest`: permission-filtered visibility (granted/denied/unrestricted item), navigation selection triggers the correct `NavigationService.load` call, logout delegates correctly.
- `MainWindowControllerFxTest`: layout wiring against a fake ViewModel.

### Verification commands

```bash
mvn -q -pl :tmp-ui-shell test -Dtest=MainWindowViewModelTest,MainWindowControllerFxTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A real, permission-aware Main Window replacing the Stage 0 placeholder, ready to host the three admin screens (STAGE4-035..037) and the Access Denied Screen (STAGE4-034).

---

## STAGE4-034 ? Access Denied Screen and secured-operation UI bypass-prevention proof

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-033, STAGE4-022
**Module:** tmp-ui-shell

### Goal

??????????? ????? ?????????? ??????? ? ??????????????????, ??? ??????? UI-??????? ?? ???????? ???????? ??????? (?????? ????? ?????????? ???????? ??? ????? ???????????).

### Required documents

- UI/UX Specification (???????????? ??????????? ?????? ? ????? ?????????? ???????); Stage 4 task §11 (secured-operation fixture: UI hides command; direct call still enforces; bypass not possible), §15 (Access Denied Screen).

### Required code context

- `AccessDeniedException` (`com.tmp.security.api`, STAGE4-028); `SecuredOperationFixture` (`com.tmp.security.application`, STAGE4-022 ? used here as the concrete demonstration target, exposed to `tmp-ui-shell` tests through a small public wrapper if needed, or referenced directly since it is package-private to `tmp-security` ? **decision**: add a thin public `com.tmp.security.api.SecuredOperationDemo` wrapping the fixture, since `tmp-ui-shell`, as an external module, cannot reach `com.tmp.security.application` at all).

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/api/SecuredOperationDemo.java` (new, thin public wrapper delegating to `SecuredOperationFixture` ? small addition to `tmp-security`, justified because this task's core goal is proving the UI cannot bypass authorization, which requires a public entry point);
- `tmp-security/src/main/java/com/tmp/security/SecurityAutoConfiguration.java` (extend: register `SecuredOperationDemo` bean);
- `tmp-ui-shell/src/main/resources/com/tmp/ui/shell/screen/accessdenied/AccessDeniedScreen.fxml` (new);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/screen/accessdenied/AccessDeniedController.java` (new);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/screen/accessdenied/AccessDeniedViewModel.java` (new);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/UiShellAutoConfiguration.java` (extend: register access-denied screen);
- matching tests under `tmp-security/src/test/java/com/tmp/security/api/` and `tmp-ui-shell/src/test/java/com/tmp/ui/shell/screen/accessdenied/`.

### Forbidden

- making the Access Denied Screen itself perform any authorization check (it only displays a message ? the check already happened before this screen was shown, exactly matching "??????? UI-??????? ?? ???????? ????????? ???????" / "????????????? ???????? ??????????? ??????????????? ????? ?????????? ?????????").

### Implementation requirements

- `SecuredOperationDemo` (public, `com.tmp.security.api`): single method `performSecuredOperation(PermissionId required)`, delegates straight to the internal fixture, throwing `AccessDeniedException` on denial exactly like the fixture.
- `AccessDeniedScreen.fxml`/`Controller`/`ViewModel`: displays a fixed, non-technical message (e.g. "? ??? ??? ??????? ? ???? ????????.") and a "Back" action; `AccessDeniedViewModel` takes the triggering `AccessDeniedException`'s message as display text, no stack trace shown.
- Bypass-prevention proof test (the real deliverable of this task): a test that (a) as a user without the required permission, confirms `MainWindowViewModel` hides the corresponding navigation item (reusing STAGE4-033's mechanism), **and** (b) directly calls `SecuredOperationDemo.performSecuredOperation(sameRequiredPermission)` bypassing the UI entirely, and asserts it still throws `AccessDeniedException` ? proving hiding the command is cosmetic only.

### Public contracts that may change

- new public type `com.tmp.security.api.SecuredOperationDemo`.

### Acceptance criteria

- [ ] the navigation item is hidden for a permission-lacking user (reusing STAGE4-033 behaviour);
- [ ] `SecuredOperationDemo.performSecuredOperation(...)` called directly (no UI involved) still throws `AccessDeniedException` for that same user/permission;
- [ ] the Access Denied Screen shows no stack trace and no technical detail.

### Required tests

- `SecuredOperationDemoTest` (`tmp-security`): denial/allow behaviour.
- `AccessDeniedBypassPreventionTest` (`tmp-ui-shell`): the combined (a)+(b) proof described above.
- `AccessDeniedViewModelTest`: message display, no stack trace text.

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=SecuredOperationDemoTest
mvn -q -pl :tmp-ui-shell test -Dtest=AccessDeniedBypassPreventionTest,AccessDeniedViewModelTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A working Access Denied Screen and a concrete, tested proof that UI-level hiding never substitutes for the real authorization check, satisfying Stage 4 task §11's explicit requirement.

---

## STAGE4-035 ? User Administration Screen

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-033, STAGE4-028
**Module:** tmp-ui-shell

### Goal

??????????? ??????????? ????? ????????????????? ?????????????: ??????, ????????, ?????????, ?????????? ????????, ????? ??????.

### Required documents

- UI/UX Specification (??????; FXML; Controller; ViewModel; ?????????? ????????); Stage 4 task §15/§17 (minimal user/role admin UI); Security Specification (?????????????????).

### Required code context

- `UserAdministrationService`/`UserSummary` (`com.tmp.security.api`, STAGE4-028); `AuthorizationService` (permission-gated buttons); navigation/view ids `"security.view.users"` (STAGE4-016).

### Allowed code scope

- `tmp-ui-shell/src/main/resources/com/tmp/ui/shell/screen/useradmin/UserAdministrationScreen.fxml` (new);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/screen/useradmin/UserAdministrationController.java` (new);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/screen/useradmin/UserAdministrationViewModel.java` (new);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/UiShellAutoConfiguration.java` (extend: register screen bound to `"security.view.users"`);
- matching tests under `tmp-ui-shell/src/test/java/com/tmp/ui/shell/screen/useradmin/`.

### Forbidden

- calling any repository/persistence type directly (only `UserAdministrationService`);
- performing the permission check only in the ViewModel and skipping it in the Application Service (defence stays in `tmp-security`; the UI-level check here is only for control enabling/disabling, matching Stage 4 task §11).

### Implementation requirements

- `UserAdministrationViewModel`: observable list of `UserSummary` (loaded via `listUsers(...)`, paginated); `createUser(...)`, `updateUser(...)`, `deleteUser(...)`, `resetPassword(...)` methods delegating to `UserAdministrationService`/`PasswordApplicationService`-backed faзade methods (via `com.tmp.security.api` only), each wrapped to surface `AccessDeniedException`/validation failures as a bound error message (no stack trace).
- `UserAdministrationController`: a `TableView<UserSummary>` (login, display name, status) + a simple create/edit form + reset-password action + delete action, with create/edit/delete/reset buttons' `disableProperty()` bound to the corresponding `AuthorizationService.hasPermission(...)` result (cosmetic convenience only ? the real enforcement remains in `tmp-security`).

### Public contracts that may change

- none.

### Acceptance criteria

- [ ] table lists users with correct status;
- [ ] create/update/delete/reset actions call the correct faзade methods and refresh the list on success;
- [ ] a denied action surfaces the `AccessDeniedException` message without a stack trace;
- [ ] buttons are disabled when the corresponding permission is missing.

### Required tests

- `UserAdministrationViewModelTest`: CRUD delegation correctness, error surfacing, list refresh.
- `UserAdministrationControllerFxTest`: table/form wiring against a fake ViewModel.

### Verification commands

```bash
mvn -q -pl :tmp-ui-shell test -Dtest=UserAdministrationViewModelTest,UserAdministrationControllerFxTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A working, minimal User Administration Screen.

---

## STAGE4-036 ? Role Administration Screen

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-033, STAGE4-028
**Module:** tmp-ui-shell

### Goal

??????????? ??????????? ????? ????????????????? ?????: ??????, ????????/?????????, ??????????/????? ??????????, ??????????/????? ????? ?????????????, ???????? ? ?????? ???????????.

### Required documents

- Same as STAGE4-035, applied to roles; Stage 4 task §6 (deletion restriction) surfaced as a UI-level error message, not re-implemented.

### Required code context

- `RoleAdministrationService`/`RoleSummary`/`PermissionSummary` (`com.tmp.security.api`, STAGE4-028); navigation/view id `"security.view.roles"` (STAGE4-016).

### Allowed code scope

- `tmp-ui-shell/src/main/resources/com/tmp/ui/shell/screen/roleadmin/RoleAdministrationScreen.fxml` (new);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/screen/roleadmin/RoleAdministrationController.java` (new);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/screen/roleadmin/RoleAdministrationViewModel.java` (new);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/UiShellAutoConfiguration.java` (extend: register screen bound to `"security.view.roles"`);
- matching tests under `tmp-ui-shell/src/test/java/com/tmp/ui/shell/screen/roleadmin/`.

### Forbidden

- re-implementing the "role in use" delete guard in the UI layer (the UI only surfaces the `RoleInUseException` message from the Application Service ? the guard itself lives exclusively in `tmp-security`).

### Implementation requirements

- `RoleAdministrationViewModel`: observable list of `RoleSummary`; create/update/delete role; a permission-assignment sub-view (checklist of all known `PermissionSummary`s ? from `AuditQueryService`? no ? from a new read method exposed via `RoleAdministrationService`/`AuditQueryService`'s neighbours; **use** `RoleAdministrationService`'s permission-catalogue listing, which this task adds as a small extension: `List<PermissionSummary> listAllPermissionDefinitions()` on `com.tmp.security.api.RoleAdministrationService`, backed by `PermissionDefinitionRepository.findAll()` mapped to DTO ? small, justified public-API extension since the UI genuinely needs the full catalogue, not just a role's current set); a user-role assignment sub-view (assign/revoke by user id/login lookup).
- `RoleAdministrationController`: roles table + permission checklist + user-assignment controls, delete button disabled/error-surfaced per the in-use guard.

### Public contracts that may change

- `com.tmp.security.api.RoleAdministrationService` gains `listAllPermissionDefinitions()` ? additive, backward-compatible.

### Acceptance criteria

- [ ] roles table lists roles with their permission count;
- [ ] granting/revoking a permission on a role updates the checklist and persists correctly;
- [ ] assigning/revoking a role to/from a user works via login lookup;
- [ ] deleting an in-use role surfaces `RoleInUseException`'s message, does not remove the row from the table.

### Required tests

- `RoleAdministrationViewModelTest`: CRUD/permission/assignment delegation correctness, in-use-delete error surfacing.
- `RoleAdministrationControllerFxTest`: table/checklist/assignment wiring against a fake ViewModel.

### Verification commands

```bash
mvn -q -pl :tmp-security test -Dtest=RoleAdministrationApplicationServiceTest
mvn -q -pl :tmp-ui-shell test -Dtest=RoleAdministrationViewModelTest,RoleAdministrationControllerFxTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A working, minimal Role Administration Screen, completing the required minimal user/role admin UI (Stage 4 task §17).

---

## STAGE4-037 ? Security Audit Screen

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-033, STAGE4-028
**Module:** tmp-ui-shell

### Goal

??????????? read-only ????? ????????? ??????? ?????? ? ?????????? ? ???????????.

### Required documents

- Stage 4 task §12/§15/§18 (read-only audit UI with pagination/filtering).

### Required code context

- `AuditQueryService`/`AuditEventSummary` (`com.tmp.security.api`, STAGE4-028); navigation/view id `"security.view.audit"` (STAGE4-016).

### Allowed code scope

- `tmp-ui-shell/src/main/resources/com/tmp/ui/shell/screen/audit/SecurityAuditScreen.fxml` (new);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/screen/audit/SecurityAuditController.java` (new);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/screen/audit/SecurityAuditViewModel.java` (new);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/UiShellAutoConfiguration.java` (extend: register screen bound to `"security.view.audit"`);
- matching tests under `tmp-ui-shell/src/test/java/com/tmp/ui/shell/screen/audit/`.

### Forbidden

- any create/update/delete control on this screen (strictly read-only, matching "Audit API read-only").

### Implementation requirements

- `SecurityAuditViewModel`: observable page of `AuditEventSummary`, filter fields (date range, actor, operation), next/previous page navigation, delegates entirely to `AuditQueryService`.
- `SecurityAuditController`: a read-only `TableView<AuditEventSummary>` + filter controls + pager.

### Public contracts that may change

- none.

### Acceptance criteria

- [ ] table displays audit events with correct columns (timestamp, actor, operation, target, description, result);
- [ ] filters narrow the displayed page correctly;
- [ ] pagination controls move between pages without duplication/gaps;
- [ ] no mutating control exists anywhere on this screen.

### Required tests

- `SecurityAuditViewModelTest`: filter/pagination delegation correctness.
- `SecurityAuditControllerFxTest`: table/filter/pager wiring against a fake ViewModel.

### Verification commands

```bash
mvn -q -pl :tmp-ui-shell test -Dtest=SecurityAuditViewModelTest,SecurityAuditControllerFxTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A working, read-only Security Audit Screen, completing all five mandatory Stage 4 screens.

---

## STAGE4-038 ? Bootstrap integration finalization (login-gated startup, logout-to-login, shutdown session cleanup)

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-032, STAGE4-033, STAGE4-034, STAGE4-035, STAGE4-036, STAGE4-037
**Module:** tmp-bootstrap-app (+ tmp-ui-shell wiring touch-ups)

### Goal

????????? ???????? ????? ???????: ??????? ???? ?? ??????????? ?? ????????? login; logout ?????????? Login Screen; shutdown ??????? ??????.

### Required documents

- Stage 4 task §16 (bootstrap admin ??????????? ????? persistence/permissions ? already true via STAGE4-029's ordering; ??????? ???? ?? ??????????? ?? ????????? login; shutdown ??????? session; logout ?????????? Login Screen).

### Required code context

- `DesktopBootstrap`/`JavaFxShellLauncher`/`JavaFxShellApplication` (current state after STAGE4-032/033 edits); `SessionContext`/`AuthenticationService.logout()` (`com.tmp.security.api`).

### Allowed code scope

- `tmp-bootstrap-app/src/main/java/com/tmp/bootstrap/DesktopBootstrap.java` (finalize: remove the old `formatCapabilityStatus`/`formatDocumentPanel`/`EmptyMainShell`-based call, wire the `UiShellEntryPoint` fully);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/JavaFxShellApplication.java` (finalize: `start(Stage)` shows Login Screen first, swaps to Main Window on successful login via a callback from `LoginViewModel`, and back to Login Screen on logout; `stop()` calls `sessionContext`'s clear path in addition to the existing `onStopCallback`);
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/JavaFxShellLauncher.java` (finalize: static field for the `UiShellEntryPoint`);
- matching tests under `tmp-bootstrap-app/src/test/java/com/tmp/bootstrap/` and `tmp-ui-shell/src/test/java/com/tmp/ui/shell/`.

### Forbidden

- opening the Main Window scene before `AuthenticationService.isAuthenticated()` is `true`;
- leaving any old direct call to `platformCore.status()`/`documentEngine.search(...)` string-formatting in `DesktopBootstrap` now that the Main Window renders its own live navigation (superseded by STAGE4-033) ? remove dead code, do not leave it commented out (per governance §6, no commented-out code).

### Implementation requirements

- `DesktopBootstrap.main()`: builds the Spring context (unchanged), looks up the `UiShellEntryPoint` bean, calls `JavaFxShellLauncher.launch(springContext::close, uiShellEntryPoint)`.
- `JavaFxShellApplication.start(Stage)`: loads the Login screen via `navigationService.load("login")`; the `LoginViewModel`'s successful-login callback swaps the stage's scene root to `navigationService.load("main-window")`; the Main Window's logout action swaps back to `navigationService.load("login")`.
- `stop()`: calls `authenticationService.logout()` if a session is still open (idempotent per STAGE4-021, safe no-op otherwise), then the existing `onStopCallback` (closes the Spring context).

### Public contracts that may change

- none.

### Acceptance criteria

- [ ] starting the app shows the Login Screen, not the Main Window;
- [ ] a failed login keeps the Login Screen visible with the error message;
- [ ] a successful login shows the Main Window with permission-filtered navigation;
- [ ] logout returns to the Login Screen and `SessionContext.current()` is empty immediately after;
- [ ] closing the application window (JavaFX `stop()`) clears any still-open session before the Spring context closes.

### Required tests

- `DesktopBootstrapWiringTest` (extends the existing bean-lookup smoke test style, e.g. alongside `CapabilityEngineBeanLookupTest`): confirms the `UiShellEntryPoint`/`NavigationService`/`AuthenticationService` beans are all resolvable from the real Spring context.
- `JavaFxShellApplicationFlowTest` (`tmp-ui-shell`): login-fail-stays, login-success-swaps-to-main, logout-swaps-to-login, stop()-clears-session ? using fakes for the Navigation/Authentication services.

### Verification commands

```bash
mvn -q -pl :tmp-bootstrap-app test -Dtest=DesktopBootstrapWiringTest
mvn -q -pl :tmp-ui-shell test -Dtest=JavaFxShellApplicationFlowTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

A fully login-gated desktop application flow, ready for the architecture tests (STAGE4-039) and final gate (STAGE4-040).

---

## STAGE4-039 ? Stage 4 architecture tests

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-038
**Module:** tmp-architecture-tests

### Goal

???????? `Stage4SecurityArchitectureTest`, ??????????? ??? ??????? Stage 4 task §19.

### Required documents

- Stage 4 task §19 (?????? ?????? ???????????? ??????);
- `Stage3CapabilityEngineArchitectureTest`/`Stage2DocumentEngineArchitectureTest` as the ArchUnit style precedent.

### Required code context

- `tmp-architecture-tests/pom.xml` (add `tmp-security` dependency); existing `StageNArchitectureTest` classes for style/imports precedent.

### Allowed code scope

- `tmp-architecture-tests/pom.xml` (add `com.tmp:tmp-security` dependency);
- `tmp-architecture-tests/src/test/java/com/tmp/architecture/Stage4SecurityArchitectureTest.java` (new).

### Forbidden

- weakening any existing `Stage0`/`Stage1`/`Stage2`/`Stage3ArchitectureTest` rule to make the new test pass;
- adding any rule not derivable from Stage 4 task §19.

### Implementation requirements

ArchUnit rules, one method per bullet of Stage 4 task §19:
- `tmp-security` (`com.tmp.security..`) does not depend on any business-module package (none exist yet, but assert no dependency on `com.tmp.document..`/`com.tmp.ui..`/`com.tmp.bootstrap..`, matching the "only core.api/capability.api" rule);
- `com.tmp.security..` (excluding `com.tmp.security.api..`) depends only on `com.tmp.core.api..`, `com.tmp.capability.api..`, `java..`, `org.springframework..`, `org.springframework.security.crypto..`, JDBC/`javax.sql`/`org.postgresql..`, and its own module packages;
- external packages (`com.tmp.ui..`, `com.tmp.bootstrap..`, `com.tmp.architecture..`) that reference `com.tmp.security..` reference only `com.tmp.security.api..`;
- `com.tmp.security.domain..` does not depend on `org.springframework..`, `jakarta.persistence..`, `org.hibernate..`, `javafx..`;
- `com.tmp.ui.shell..` Controller classes (`*Controller`) do not depend on `org.springframework.context..`/are not annotated with any Spring stereotype;
- `com.tmp.ui.shell..` Controller classes do not depend on any `*Repository`/`com.tmp.security.persistence..`/`com.tmp.security.application..` package;
- no class in `com.tmp.security.api..` has a field or method whose type name matches `PasswordHash`/`char\[\]` in a password-shaped position (reuse/extend the reflection check from STAGE4-028's `SecurityApiSurfaceNoCredentialLeakTest`, promoted here as an ArchUnit `ArchCondition` for durability across future additions);
- no `groupId` in the reactor is `org.springframework.security` other than `spring-security-crypto` (no `spring-security-web`/`spring-security-config`/`spring-security-oauth2-*`/`spring-security-ldap`), and no dependency named containing `jwt`/`oauth`/`ldap`/`saml` exists anywhere in the reactor's effective dependencies (checked via a Maven-dependency-tree-based test or a `pom.xml` text-scan test, whichever fits the existing `Stage0ArchitectureBaselineTest` convention ? inspect that file first to match its exact checking mechanism, since ArchUnit itself cannot inspect Maven dependencies);
- no `com.tmp.order..`/`com.tmp.warehouse..`/`com.tmp.production..`/`com.tmp.cutting..`/`com.tmp.analytics..` package exists anywhere in the reactor (Stage 5+ absence check).

### Public contracts that may change

- none (test-only task).

### Acceptance criteria

- [ ] all rules above pass against the current reactor state;
- [ ] each rule is a separate `@ArchTest`/`@Test` method with a clear failure message (matching existing Stage tests' granularity).

### Required tests

- `Stage4SecurityArchitectureTest` (the task's whole deliverable).

### Verification commands

```bash
mvn -q -pl :tmp-architecture-tests test -Dtest=Stage4SecurityArchitectureTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Automated, durable enforcement of every Stage 4 architectural boundary.

---

## STAGE4-040 ? Final Stage 4 verification gate

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-039, STAGE4-030, STAGE4-041, STAGE4-042, STAGE4-043, STAGE4-044, STAGE4-045, STAGE4-046, STAGE4-047, STAGE4-048, STAGE4-049, STAGE4-050, STAGE4-051, STAGE4-052, STAGE4-053
**Module:** cross-stage
**Closed by:** STAGE4-054 (2026-07-24)

### Goal

?????? ??????????? Stage 4 (`mvn clean verify`, package profile, PostgreSQL Testcontainers, jpackage app-image, manual `TMP.exe` smoke test) ? ???????? Stage 4 ?? 100%.

### Required documents

- Stage 4 task §22 (?????? ???-???? Final Stage Gate); `STAGE-4-SECURITY.md` (exit criteria).

### Required code context

- none beyond the already-implemented module set; this task performs verification only, no new production code (a genuine defect found here re-opens the specific earlier task that owns the affected area, per governance rules ? this task itself does not silently patch around a failure).

### Allowed code scope

- none (verification-only task; `STATUS.md`/`WORK-QUEUE.md`/`IMPLEMENTATION-LOG.md`/`VERIFICATION-LOG.md` updates only).

### Forbidden

- skipping any check in Stage 4 task §22's checklist;
- marking DONE while any check fails.

### Implementation requirements

- Run `mvn clean verify` (full reactor); `mvn clean verify -Ppackage`; confirm PostgreSQL Testcontainers ITs across `tmp-security` (and unaffected earlier modules) pass; produce the jpackage app-image; launch `dist/jpackage/TMP/TMP.exe`; manually confirm: Spring Context starts; PostgreSQL/Flyway apply through `V4`; Security component starts after Capability Engine; bootstrap admin created exactly once; Login Screen displays; wrong password rejected with the generic message; correct password opens the Main Window; navigation matches permissions; a direct call to a secured operation enforces authorization regardless of UI state; logout clears the session and returns to Login Screen; closing the app clears the session; no password/hash appears in `logback` output.

### Public contracts that may change

- none.

### Acceptance criteria

- [x] every item in Stage 4 task §22 passes (automated subset via STAGE4-053; manual packaged GUI checklist confirmed by user 2026-07-24; formal Stage close recorded in STAGE4-054).

### Required tests

- none new (this task exercises the full existing suite plus the manual smoke checklist).

### Verification commands

```bash
mvn clean verify
mvn clean verify -Ppackage
dist/jpackage/TMP/TMP.exe
```

### Documentation updates

- Formal Stage 4 close status fields and residual backlog are applied by `STAGE4-054` (supersedes the original ?Last completed task: STAGE4-040? wording).

### Expected result

Stage 4 fully DONE; explicit stop before Stage 5 per governance §9 ("???????? ??????? Stage ? ????????? Stage ??? ?? ?????? Start Gate").

---

# Stage 4 ? Security (BLK-016 corrective tasks)

## STAGE4-041 ? Authentication transaction and session consistency

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-039, BLK-016
**Module:** `tmp-security`

### Goal

????????? DB-?????????? ?????????????? ? in-memory ???????? session ???, ????? failed-login audit ?????????? ????????, session ??????????? ?????? ????? ????????? commit success-audit, ? ??? ????? login failure session ?????????????.

### Required documents

- Security Specification (authentication, audit, session);
- BLK-016 blocker 1.

### Required code context

- `AuthenticationApplicationService`, `SessionContext`, `SecurityAuditRepository`, `SecurityAutoConfiguration`.

### Allowed code scope

- `tmp-security/src/main/java/com/tmp/security/application/AuthenticationApplicationService.java`;
- `tmp-security/src/main/java/com/tmp/security/SecurityAutoConfiguration.java` (TransactionTemplate wiring if needed);
- matching unit + PostgreSQL IT tests under `tmp-security/src/test`.

### Forbidden

- revealing login existence in exceptions/messages;
- logging/auditing plaintext passwords or hashes;
- opening session before successful audit commit.

### Implementation requirements

- Remove `@Transactional` from `login()` as a single enclosing transaction for both failure path and session open.
- Use a completed `REQUIRES_NEW` (or equivalent) transaction for `LOGIN_FAILURE` audit before throwing.
- Persist `LOGIN_SUCCESS` audit in a DB transaction that commits before `sessionContext.open`.
- On audit failure: do not open session; propagate failure.
- On any authentication failure: session must be absent.

### Acceptance criteria

- [ ] Failed-login audit survives rollback of the authentication attempt / exception path.
- [ ] Session is opened only after successful success-audit commit.
- [ ] Audit failure on success path leaves no session.
- [ ] PostgreSQL Testcontainers IT covers failure-audit durability and success session timing.

### Required tests

- Unit tests for failure/success session invariants.
- `AuthenticationPostgresIntegrationIT` (or equivalent) with Testcontainers.

### Verification commands

```bash
mvn -pl :tmp-security -am test -Dtest=AuthenticationApplicationServiceTest
mvn -pl :tmp-security -am verify -Dit.test=AuthenticationPostgresIntegrationIT
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Login audit/session consistency matches Security Specification and BLK-016 blocker 1.

---

## STAGE4-042 ? Login timing side-channel mitigation

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-041
**Module:** `tmp-security`

### Goal

????????? timing side-channel: ??? ???????????? login ?????? ????????? BCrypt verification ?????? ??????????? dummy hash; ?????????? ????????? ??? unknown/wrong/deleted ??? ????????? ????????????? login.

### Required documents

- Security Specification (authentication failure messaging);
- BLK-016 blocker 2.

### Required code context

- `AuthenticationApplicationService`, `PasswordHasher`, `AuthenticationFailedException`.

### Allowed code scope

- `tmp-security` authentication application + tests.

### Forbidden

- placing login existence in exception messages;
- skipping `PasswordHasher.matches` for unknown login.

### Implementation requirements

- Constant technical dummy BCrypt `PasswordHash`.
- Always call `matches` for unknown/deleted/wrong paths.
- Keep generic `AuthenticationFailedException` message.

### Acceptance criteria

- [ ] Unknown login invokes `PasswordHasher.matches`.
- [ ] unknown/wrong/deleted share the same message.
- [ ] Unit test verifies matches invocation for unknown login.

### Required tests

- Extended `AuthenticationApplicationServiceTest` (mock/spy hasher).

### Verification commands

```bash
mvn -pl :tmp-security -am test -Dtest=AuthenticationApplicationServiceTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

No login-existence timing oracle via skipped BCrypt.

---

## STAGE4-043 ? Atomic bootstrap administrator and unique role name

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-042
**Module:** `tmp-security`

### Goal

??????? bootstrap administrator ????????? ??? PostgreSQL transaction-scoped lock ? ????????? ????????? `existsAny`, ??? ?????????? ??????????, ??????????? partial commit; ???????? case-insensitive unique index ?? role name.

### Required documents

- Security Specification (bootstrap administrator);
- BLK-016 blocker 3 + additional item 1.

### Required code context

- `BootstrapAdministratorApplicationService`, Flyway migrations, JDBC role repository.

### Allowed code scope

- `tmp-security` bootstrap service + new Flyway migration (do not edit V4) + tests.

### Forbidden

- swallowing exceptions that can leave partial commits;
- creating role without protecting concurrent bootstrap.

### Implementation requirements

- `pg_advisory_xact_lock` (or approved equivalent) inside the bootstrap transaction.
- Re-check `existsAny()` after lock.
- Atomic role + user + assignment + success audit.
- `CREATE UNIQUE INDEX ... ON security.roles (lower(name))` in new migration.
- Concurrent PostgreSQL IT: exactly one user, one Security Administrator role, one assignment, one success audit.

### Acceptance criteria

- [ ] Concurrent bootstrap yields exactly one admin user/role/assignment/success audit.
- [ ] Unique case-insensitive role name enforced by DB.
- [ ] No swallowed `DuplicateLoginException` path that leaves orphan roles.

### Required tests

- Concurrent bootstrap PostgreSQL IT.

### Verification commands

```bash
mvn -pl :tmp-security -am verify -Dit.test=BootstrapAdministratorPostgresIntegrationIT
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Bootstrap is race-safe and atomic.

---

## STAGE4-044 ? Remove bootstrap secret defaults from repository YAML

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-043
**Module:** `tmp-bootstrap-app`

### Goal

??????? default admin password / bootstrap credentials ?? `application-dev.yml`; credentials ?????? ????? `TMP_SECURITY_BOOTSTRAP_*`; fail-fast ?? ?????? DB ??? ????????????; password ?? ? log/exception.

### Required documents

- BLK-016 blocker 4.

### Required code context

- `application-dev.yml`, `SecurityBootstrapProperties`, `MissingBootstrapConfigurationException`, `BootstrapAdministratorApplicationService`.

### Allowed code scope

- bootstrap YAML profiles; fail-fast path (no password leakage).

### Forbidden

- default passwords in repository;
- printing password in logs/exceptions.

### Implementation requirements

- Remove `${...:default}` bootstrap password/login/display-name defaults from `application-dev.yml`.
- Empty DB + missing env ? startup fails with `MissingBootstrapConfigurationException` without password value.
- Package profile continues to require env vars.

### Acceptance criteria

- [ ] No default bootstrap password in tracked YAML.
- [ ] Fail-fast without config on empty DB.
- [ ] Exception/log text does not contain password.

### Required tests

- Existing bootstrap missing-config unit/IT coverage updated as needed.

### Verification commands

```bash
mvn -pl :tmp-security,:tmp-bootstrap-app -am test -Dtest=BootstrapAdministratorApplicationServiceTest
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

No bootstrap secrets in repository defaults.

---

## STAGE4-045 ? Permission ownership migration and synchronization

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-044
**Module:** `tmp-security`

### Goal

???????? `owner_capability_id` (NOT NULL + index) ????? Flyway migration ??? ????????? V4; ????????? domain/repository; sync ????????? owner, ???????? ????????? PermissionId ????? Capability, ???????????? definitions ??-ACTIVE Capability ? orphan definitions, ?? ?????? role assignments/overrides.

### Required documents

- Security Specification (permission definitions / sync);
- BLK-016 blocker 5.

### Required code context

- `PermissionDefinition`, JDBC repository, `PermissionSynchronizationApplicationService`, V4 schema.

### Allowed code scope

- new `V5__...sql`; domain/persistence/sync + PostgreSQL tests.

### Forbidden

- modifying V4;
- deleting role assignments or individual overrides during sync.

### Implementation requirements

- Migration adds `owner_capability_id VARCHAR NOT NULL` + index (backfill existing rows with a deterministic owner if any, or delete+re-sync path only if empty in tests).
- Sync: save owner; conflict when same PermissionId claimed by different Capability; deactivate inactive-capability and catalogue-missing definitions.

### Acceptance criteria

- [ ] Schema has NOT NULL owner + index.
- [ ] Sync ownership/conflict/deactivation behaviours covered by PostgreSQL tests.
- [ ] Role assignments and overrides remain.

### Required tests

- Permission sync PostgreSQL IT.

### Verification commands

```bash
mvn -pl :tmp-security -am verify -Dit.test=PermissionSynchronizationPostgresIntegrationIT
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Permission definitions are capability-owned and sync-safe.

---

## STAGE4-046 ? Deleted user cannot keep an active secured session

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-045
**Module:** `tmp-security`

### Goal

????????? ???????????? ?? ????? ????????? secured operations; Authorization ????????? ?????????? `UserStatus`; ???????? ???????? ???????????? ??????? session; concurrency test login/authorization vs logical delete.

### Required documents

- Security Specification (user lifecycle, authorization);
- BLK-016 blocker 6.

### Required code context

- `AuthorizationApplicationService`, `UserAdministrationApplicationService`, `SessionContext`, `UserRepository`.

### Allowed code scope

- authorization/user-admin application services + tests.

### Forbidden

- allowing deleted users to pass `hasPermission` / `requirePermission`.

### Implementation requirements

- Authorization loads current user status; DELETED ? deny.
- `deleteUser` clears session when deleting the authenticated user.
- Concurrency PostgreSQL IT: login/authorization vs logical delete.

### Acceptance criteria

- [ ] Deleted user session cannot authorize.
- [ ] Self-delete clears session.
- [ ] Concurrency IT passes.

### Required tests

- Unit + PostgreSQL concurrency IT.

### Verification commands

```bash
mvn -pl :tmp-security -am verify -Dit.test=DeletedUserSessionPostgresIntegrationIT
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Logical delete immediately stops secured access for that user.

---

## STAGE4-047 ? Idempotent document contribution registration on restart

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-046
**Module:** `tmp-capability-engine`

### Goal

????????? ?????? packaged app ?????? ??? ?? PostgreSQL DB ?? ?????? ?? `Document type already registered` ??? sample/technical document contributions: registration must treat DB-persisted types as restart-safe while still rejecting in-process duplicate processor registration.

### Required documents

- BLK-016 evidence item 7; Stage 3 Capability registration semantics.

### Required code context

- `CapabilityRegistrationService.registerDocumentContributions`;
- `DefaultDocumentEngine.registeredTypes` (DB-backed);
- `DefaultDocumentEngine.registerProcessor` (DB upsert + in-memory processor).

### Allowed code scope

- `tmp-capability-engine` registration service + focused tests; document engine only if a minimal public probe is required.

### Forbidden

- deleting persisted document types on every startup;
- silent cross-capability type hijacking in the same process.

### Implementation requirements

- Stop treating DB-listed types as fatal conflicts during capability registration.
- Keep in-memory duplicate processor registration as a hard failure.
- Add test covering re-register after persisted type exists.

### Acceptance criteria

- [ ] Second registration against persisted type succeeds for processor bind.
- [ ] Same-process duplicate processor still fails.
- [ ] Packaged `TMP.exe` second launch no longer fails on sample.technical.document.

### Required tests

- Focused unit/IT in capability-engine module.

### Verification commands

```bash
mvn -pl :tmp-capability-engine -am test -Dtest=CapabilityRegistrationServiceTest,CapabilityLifecycle*
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Packaged app restart is stable with persisted document types.

---

## STAGE4-048 ? VERIFICATION-LOG remediation for Stage 4

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-047
**Module:** docs

### Goal

????????? `VERIFICATION-LOG.md`: Latest result ???????? Stage 4; ???????? ????????? ?????? STAGE4-019..023 ???? ?????? ????????????? ???????? ??????????; ?? ????????? ?????? ??? focused verification notes.

### Required documents

- BLK-016 additional items 2?4.

### Required code context

- `docs/development-control/VERIFICATION-LOG.md`.

### Allowed code scope

- VERIFICATION-LOG.md (and STATUS/IMPLEMENTATION-LOG cross-links if needed).

### Forbidden

- fabricating PASSED results without evidence;
- marking STAGE4-040 DONE here.

### Implementation requirements

- Update Latest result to Stage 4 / BLK-016 corrective scope.
- Add STAGE4-019..023 entries or an explicit package-execution note with honesty about batch verification.

### Acceptance criteria

- [ ] Latest result is Stage 4 accurate.
- [ ] STAGE4-019..023 accounted for.

### Required tests

- none (documentation).

### Verification commands

```bash
# manual review of VERIFICATION-LOG.md
```

### Documentation updates

- VERIFICATION-LOG; STATUS.

### Expected result

Verification log is trustworthy for Stage 4 review.

---

# Stage 4 ? Security (BLK-017 residual corrective tasks)

## STAGE4-049 ? Legacy permission ownership claim on V4?V5 upgrade

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-048, BLK-017
**Module:** `tmp-security`

### Goal

????????? ?????????? ??????? `owner_capability_id = legacy.unassigned` ??? synchronization ????? V5 upgrade, ??? ????????? V4/V5 SQL; ????????? role permissions ? individual overrides; ????? claim ??????? ownership conflicts ????? ???????????.

### Required documents

- BLK-017 defect 1;
- Security Specification (permission definitions / sync).

### Required code context

- `PermissionDefinition`, `PermissionSynchronizationApplicationService`, Flyway V4/V5 (read-only).

### Allowed code scope

- `tmp-security` domain/sync + PostgreSQL upgrade IT;
- docs control files.

### Forbidden

- modifying V4 or V5 migrations;
- deleting role assignments / overrides during claim;
- allowing two Capabilities to own the same PermissionId.

### Implementation requirements

- `PermissionDefinition.claimLegacyOwnership(String capabilityId)` ? only when owner is `legacy.unassigned`.
- Sync claims legacy ownership for the contributing Capability, then continues reconciliation.
- PostgreSQL Testcontainers upgrade IT: Flyway target V4 ? seed V4 permission(+role permission/+override) ? V5 ? synchronize ? owner=`security-administration` ? assignments preserved ? idempotent re-sync ? other Capability rejected.

### Acceptance criteria

- [x] Legacy owner is claimable once by contributing Capability.
- [x] Upgrade IT covers V4?V5?sync path.
- [x] Subsequent ownership conflicts still fail.
- [x] Role permissions and overrides survive.

### Required tests

- `PermissionDefinitionTest`, `PermissionSynchronizationApplicationServiceTest`, `PermissionOwnershipUpgradePostgresIntegrationIT`.

### Verification commands

```bash
mvn -pl :tmp-security -am test -Dtest=PermissionDefinitionTest,PermissionSynchronizationApplicationServiceTest
mvn -pl :tmp-security verify -Dit.test=PermissionOwnershipUpgradePostgresIntegrationIT
```

### Documentation updates

- WORK-QUEUE; STATUS; BLOCKERS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Existing V4 DBs upgrade through V5 and Security startup without ownership conflict.

---

## STAGE4-050 ? Logout clears session on audit failure

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-049
**Module:** `tmp-security`

### Goal

????????????? ???????? session ??? logout ?????????? ?? ?????????? logout audit; audit failure ?? ????????? ???????????? authenticated ? ?? ??????????.

### Required documents

- BLK-017 defect 2.

### Required code context

- `AuthenticationApplicationService.logout`, `SessionContext`, `ControllableSecurityAuditRepository`.

### Allowed code scope

- authentication application + unit/IT tests.

### Forbidden

- swallowing audit failures without propagation;
- leaving session open after logout attempt.

### Implementation requirements

- `try/finally` (or equivalent): always `sessionContext.close()` after logout attempt.
- Unit test + PostgreSQL IT with controllable audit: `isAuthenticated()==false`, `requirePermission` ? `AccessDeniedException`.

### Acceptance criteria

- [x] Audit failure still clears session.
- [x] Audit failure still propagates.
- [x] Protected operations denied after such logout.

### Required tests

- `AuthenticationApplicationServiceTest`, `AuthenticationPostgresIntegrationIT`.

### Verification commands

```bash
mvn -pl :tmp-security -am test -Dtest=AuthenticationApplicationServiceTest
mvn -pl :tmp-security verify -Dit.test=AuthenticationPostgresIntegrationIT
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Logout always ends authentication even if audit write fails.

---

## STAGE4-051 ? Close prior session before login attempt

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-050
**Module:** `tmp-security`

### Goal

????????????? desktop TMP ????????: ????? ????? ???????? login ????????? ?????????? session; failed login ?? ????????? ?? ?????, ?? ?????? session; successful login ??????? ?????? ?????.

### Required documents

- BLK-017 defect 3; STAGE4-041 session-absent-on-failure criterion.

### Required code context

- `AuthenticationApplicationService.login`, `SessionContext`.

### Allowed code scope

- authentication application + unit/IT tests.

### Forbidden

- preserving prior session after failed login;
- auditing/logging password or hash.

### Implementation requirements

- Close current session at the start of every `login` attempt.
- Tests: active session + wrong/unknown/deleted login ? no session; active + other valid user ? only new session; audit events ??? password/hash.

### Acceptance criteria

- [x] Failed login with prior session leaves no session.
- [x] Successful switch-user replaces session.
- [x] Audit descriptions avoid secrets.

### Required tests

- `AuthenticationApplicationServiceTest`, `AuthenticationPostgresIntegrationIT`.

### Verification commands

```bash
mvn -pl :tmp-security -am test -Dtest=AuthenticationApplicationServiceTest
mvn -pl :tmp-security verify -Dit.test=AuthenticationPostgresIntegrationIT
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Login failure never leaves a prior authenticated session.

---

## STAGE4-052 ? Login vs user-delete race: status re-check before session open

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-051
**Module:** `tmp-security`

### Goal

?? ????????? session ??? DELETED user, ???? ???? password check ?????? ?? ????? ???????????? ACTIVE snapshot; ????????????? ???????? re-check `UserStatus` ??????????????? ????? `sessionContext.open`.

### Required documents

- BLK-017 defect 4.

### Required code context

- `AuthenticationApplicationService`, `UserRepository`, `SessionContext`.

### Allowed code scope

- authentication application + deterministic concurrency PostgreSQL IT.

### Forbidden

- opening a usable session for a logically deleted user.

### Implementation requirements

- Re-load/re-check user ACTIVE status before success path opens session (and after credential acceptance).
- Deterministic IT: login pauses at status re-check; concurrent logical delete; login fails; no session; protected ops denied.

### Acceptance criteria

- [x] DELETED user does not receive a usable session.
- [x] Concurrency IT is deterministic.
- [x] Policy documented in service javadoc.

### Required tests

- `AuthenticationApplicationServiceTest`, `LoginDeleteRacePostgresIntegrationIT`.

### Verification commands

```bash
mvn -pl :tmp-security -am test -Dtest=AuthenticationApplicationServiceTest
mvn -pl :tmp-security verify -Dit.test=LoginDeleteRacePostgresIntegrationIT
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Login/delete race cannot authenticate a deleted user.

---

## STAGE4-053 ? Automated verification after BLK-017 fixes

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-049, STAGE4-050, STAGE4-051, STAGE4-052
**Module:** cross-stage

### Goal

????????? ?????? automated gate ????? residual fixes: `mvn clean verify`, `mvn clean verify -Ppackage`, detached `TMP.exe` smoke (??????? upgrade path evidence via IT). ?? ????????? Stage 4 ? ?? ?????????? Stage 5. ????????? gate ???????? STAGE4-040 ????? ??????? GUI ????????????? ????????????.

### Required documents

- BLK-017; Stage 4 exit criteria (automated subset).

### Required code context

- none beyond already-implemented fixes; verification + docs only.

### Allowed code scope

- docs control files; no production code unless verification finds a genuine defect owned by STAGE4-049?052.

### Forbidden

- marking STAGE4-040 DONE here;
- starting Stage 5;
- Git operations.

### Implementation requirements

- Run `mvn clean verify` and report result.
- Run `mvn clean verify -Ppackage` and report result.
- Launch `TMP.exe` detached (do not wait GUI foreground).
- Keep STAGE4-040 open for user manual packaged GUI checklist.

### Acceptance criteria

- [x] `mvn clean verify` PASSED.
- [x] `mvn clean verify -Ppackage` PASSED.
- [x] Detached `TMP.exe` launch attempted/reported.
- [x] Control docs updated; Stage 4 not closed; Stage 5 not started.

### Required tests

- full reactor suite (existing).

### Verification commands

```bash
mvn clean verify
mvn clean verify -Ppackage
dist/jpackage/TMP/TMP.exe
```

### Documentation updates

- STATUS; WORK-QUEUE; BLOCKERS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Expected result

Automated residual gate green; STAGE4-040 waiting on user GUI confirmation.

---

## STAGE4-054 ? Final Stage 4 close after manual packaged GUI confirmation

**Status:** DONE
**Stage:** 4
**Depends on:** STAGE4-040, STAGE4-053
**Module:** cross-stage

### Goal

????????????? ????????????? ?????? packaged GUI-???????? ????????????, ??????? ????????? verification gate Stage 4 (??????? STAGE4-040) ? ?????????? Stage 4 ? DONE 100% / `STAGE_COMPLETE`, ??? ???????? ? Stage 5 ? ??? ??????????? ???????????? UI-??????? ????????? ?????????.

### Required documents

- Stage 4 task §22; `STAGE-4-SECURITY.md` (exit criteria); `templates/STAGE-CLOSE-TEMPLATE.md`; user confirmation of manual packaged GUI smoke (2026-07-24).

### Required code context

- none (documentation / stage-close only). Packaged app under test: `dist/jpackage/TMP/TMP.exe`.

### Allowed code scope

- development-control documentation only: `STATUS.md`, `WORK-QUEUE.md`, `IMPLEMENTATION-LOG.md`, `VERIFICATION-LOG.md`, `BLOCKERS.md`.

### Forbidden

- production-code changes (except if strictly required for documentation correctness ? not needed here);
- fixing Security Audit pagination encoding in this task (tracked as `BACKLOG-001`);
- starting Stage 5 / Stage 5 Start Gate;
- any Git commands (commit, branch, tag, push).

### Implementation requirements

- Record user-confirmed manual packaged GUI checklist against `TMP.exe` + Docker `tmp-stage4-pg` / DB `tmp_gui_stage4` / user `tmp`.
- Close STAGE4-040 as the Stage 4 final verification gate.
- Register non-blocking `BACKLOG-001` for Security Audit pagination encoding (do not fix here).
- Update control docs to Stage 4 DONE 100% / `STAGE_COMPLETE`; Current Task None; stop before Stage 5.

### Public contracts that may change

- none.

### Acceptance criteria

- [x] Manual packaged GUI smoke confirmed PASSED by user (clean DB start, login/wrong password/neutral message, main window, Users/Roles/Audit screens, logout/relogin, restart without bootstrap env, single admin + Security Administrator, no secrets in logs, clean process exit).
- [x] STAGE4-040 closed (DONE).
- [x] Final Stage 4 verification gate closed.
- [x] `BACKLOG-001` registered; pagination encoding not fixed in this close.
- [x] STATUS/WORK-QUEUE/IMPLEMENTATION-LOG/VERIFICATION-LOG/BLOCKERS updated.
- [x] Project status `STAGE_COMPLETE`; Stage 4 DONE 100%; Stage 5 not started; no Git operations.

### Required tests

- none new (relies on STAGE4-053 automated gate + user manual GUI confirmation).

### Verification commands

```text
Manual (user-confirmed): dist/jpackage/TMP/TMP.exe
Environment: Docker tmp-stage4-pg; PostgreSQL DB tmp_gui_stage4; user tmp
Prior automated: mvn clean verify; mvn clean verify -Ppackage (STAGE4-053)
```

### Documentation updates

- STATUS.md ? `Project status: STAGE_COMPLETE`, `Current Stage: Stage 4 ? Security`, `Current Task: None`, `Last completed task: STAGE4-054`, `Active blocker: None`, `Stage 4: DONE 100%`;
- WORK-QUEUE (this task + STAGE4-040 DONE + BACKLOG-001);
- IMPLEMENTATION-LOG; VERIFICATION-LOG; BLOCKERS.

### Expected result

Stage 4 fully closed; non-blocking pagination encoding backlog only; explicit stop before Stage 5.

---

# Backlog (non-blocking / post-Stage)

## BACKLOG-001 ? Fix Security Audit pagination text encoding

**Status:** PLANNED
**Stage:** Backlog (post?Stage 4; does not block Stage 4 close)
**Depends on:** STAGE4-054
**Module:** `tmp-ui-shell` (Security Audit Screen)

### Goal

????????? ???????????? ????????? ?????? ????????? ? ?????? ????? ?????? Security Audit (??????????? UI-??????, ???????????? ??? ?????? packaged GUI smoke 2026-07-24).

### Required documents

- Stage 4 Security Audit UI (`STAGE4-037`); user manual GUI report 2026-07-24.

### Required code context

- Security Audit Screen FXML/Controller/ViewModel pagination labels in `tmp-ui-shell`.

### Allowed code scope

- `tmp-ui-shell` Security Audit pagination UI resources/strings (and tests if present); no Stage 4 re-open unless a separate task explicitly schedules it.

### Forbidden

- treating this defect as a Stage 4 exit-criteria failure;
- bundling the fix into STAGE4-054 / Stage 4 close without a dedicated task.

### Implementation requirements

- Identify source of mojibake/wrong encoding in pagination footer text (resource bundle / FXML / string formatting / charset).
- Fix so Russian (and other non-ASCII) pagination text renders correctly in packaged `TMP.exe` on Windows.
- Add or extend a focused UI/unit check if practical.

### Acceptance criteria

- [ ] Security Audit pagination footer displays correctly (no mojibake) in packaged GUI on Windows.
- [ ] No regression of audit filtering/pagination behaviour.
- [ ] Verified manually on packaged `TMP.exe` or equivalent UI test evidence.

### Required tests

- focused ViewModel/UI test if feasible; otherwise manual packaged GUI confirmation of pagination text.

### Verification commands

```text
Manual: dist/jpackage/TMP/TMP.exe ? Security Audit ? inspect pagination footer encoding
```

### Documentation updates

- WORK-QUEUE; STATUS (if in progress); IMPLEMENTATION-LOG; VERIFICATION-LOG when executed.

### Expected result

Correct pagination text encoding on Security Audit Screen; backlog item closable independently of Stage 4.

---

# Stage 5 ? Order Management

> **??????????? ? ????????? ????? ????? ??????? Stage 5:** `docs/development-control/stages/STAGE-5-ORDER-MANAGEMENT.md` (?????? Manifest) ? `Order-Management-Specification.md` **v1.3**. ??????? ????????? ? `CONTEXT-MAP.md` ? «Stage 5 ? Order Management Context». ???????: Order Management ??????? ????????????? ??????? ??????/???????/????????/???????????? ? typed payload ????? ?????????? (?? `DocumentId`, ADR-028); ???????????????? ????????? ??????????? Production (?? ???????? ? Stage 5). ????????? ? ?????? ????? Document Engine; ?????????? ???????? ? ????????????. ??????? Capability ???????? ?????? Public Query API (?????? active Revision) ? Domain Events. ???????????? ?????? ???? ?????? ? ??????? `IN_PROGRESS`. `STAGE5-051` ?????? ????????, ???? `STAGE5-050` ?? `DONE`. Git-???????? ????????? (????????? ????????????).

## STAGE5-000 ? Stage 5 Start Gate and Specification Reconciliation

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE4-054
**Module:** documentation only

### Goal

????????? ????????? ???????????? ???????????? Order Management, ???????? Specification ?? v1.1, Stage Manifest ? Context Map, ?????? ????????? documentation gate ? ???????????? ??????? Stage 5 ? ??? ????????? Java-????.

### Acceptance result

- [x] ???????????? ????????? (v1.1); ???????? ????????????????? ????????? ???????? ? Production;
- [x] ??????????? ???????? ?????????????; transition matrices ??????????;
- [x] Stage Manifest ? Context Map ?????????; ????????? ??????? Stage 5 ????????????;
- [x] Java-??? ?? ?????????.

### Expected result

????????? Start Gate ???????. ??????????? ??????? ??????? ???????????????? ??????? ? ??. `STAGE5-000-FIX`.

---

## STAGE5-000-FIX ? Stage 5 Documentation Gate Corrections

**Status:** COMPLETED
**Stage:** 5
**Depends on:** STAGE5-000
**Module:** documentation only

- **Goal:** ????????? ???????????????? ??????? ????? STAGE5-000, ???????? ?????? Documentation Gate ? ??????? `STAGE5-001` ? READY. ?????? ???????????? ? ????????????.
- **Scope:** capability-owned typed document payload (ADR-028); ????????????? ?????????????? ??????? Document Engine; ????????? Constitution (?.28) ? ADR-003/ADR-004; ?????????? active/draft Revision ? ???????? `ORDER_ITEM_REVISION_UPDATE`; ?????????? ??????? ?????? Stage 5; ?????????? Public Query API (?????/?????????); document lifecycle policy ? idempotency; Specification ? v1.2; Stage Manifest; Context Map; ?????? ?????????? ??????? Stage 5.
- **Out of scope:** Java-???, Maven-??????, `pom.xml`, SQL, FXML/CSS, ?????, ????? `STAGE5-001`, Git.
- **Required documents:** Constitution; ADR; Order-Management-Specification; Production-Specification; Document Engine Specification + ????????? API; Stage 5 Manifest; control docs.
- **Required code context (verification only):** `com.tmp.document.api..` (`DocumentProcessor`, `DocumentOperationContext`, `DocumentMetadata`, `Create/UpdateDocumentCommand`); `DefaultDocumentEngine`, `DocumentOperationContextImpl`, `TransactionAfterCommitEventPublisher`; `com.tmp.core.api` Event API.
- **Files allowed to change:** Constitution, ADR file, Order-Management-Specification, STAGE-5 Manifest, CONTEXT-MAP, WORK-QUEUE, STATUS, BLOCKERS, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Acceptance criteria:** ??? gates §18 ????????; Specification v1.2; ADR-028 ????????; Constitution ?.28 ? ADR-003/004 ???????????; ??????? ???????????; ?????? `STAGE5-001` READY; Java-??? ?? ?????????.
- **Verification commands:** `Documentation cross-reference only (no Maven build; no code/build changes).`
- **Documentation updates:** ??? ????????????? control ? architecture ?????????.
- **Stop conditions:** ?????????? `DocumentId` ? operation context; ????????????? ??????? payload ? ?????????? ??? ?????????? ?????????????? ???????; ???????? lifecycle Document Engine ? ?????????; ?????????? ???????????? ADR. (?? ????????? ? ???????? ???????????.)

---

## STAGE5-000-FIX2 ? Final Documentation Corrections

**Status:** COMPLETED
**Stage:** 5
**Depends on:** STAGE5-000-FIX
**Module:** documentation only

- **Goal:** ????????? ?????????? ????????? ?????????? Stage 5: ????????? after-commit ???????? `TransactionalEventPublisher`; ?????????? ?????? typed payload; ?????????? ????????? idempotency (`void onPost`); ?????????????? ???????? ? Document Engine Specification; ????????????? ?????? ? ??????? ?????. ?????? ????????????.
- **Scope:** Document-Engine-Specification ? v1.1; Order-Management-Specification §11.5/§12/§14/§16/§19; Stage Manifest; CONTEXT-MAP (v1.2, ????????? publisher); ?????? ?????????? ??????? Stage 5 ? prerequisite `TransactionalEventPublisher` ?? ??????? Document Processor; ????????????? ??????? (`STAGE5-001..050`, GUI smoke `STAGE5-050`).
- **Out of scope:** Java-???, ??????, `pom.xml`, ????????, ?????, ????? `STAGE5-001`, Git.
- **Required documents:** Document-Engine-Specification; Order-Management-Specification; Stage 5 Manifest; CONTEXT-MAP; control docs; ????????? ????????? ? ??????????? ?????????? Document Engine (?????? ??? ???????? ??????????).
- **Required code context (verification only):** `com.tmp.document.api..`; `DefaultDocumentEngine`, `TransactionAfterCommitEventPublisher` (?????? ??? ????????????? ???????????? ????????? ??????????).
- **Files allowed to change:** Document-Engine-Specification, Order-Management-Specification, STAGE-5 Manifest, CONTEXT-MAP, WORK-QUEUE, STATUS, BLOCKERS, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Acceptance criteria:** Documentation Gate §9 ???????; after-commit ???????? ?????????; Order Management ?? ?????????? ?????????? ?????? Document Engine; ?????????? ???????? typed payload ??????????; JSON payload ?? ????????????; idempotency ????????????? `void onPost`; ????????? ????????? post ??????????? lifecycle validation; Document Engine Specification ????????? ?????????????? ????????; ??????? ? ??????/?????? ????????????????; ?????? `STAGE5-001` READY; Java-??? ?? ?????????.
- **Verification commands:** `Documentation cross-reference only (no Maven build; no code/build changes).`
- **Documentation updates:** ??? ????????????? ?????????.
- **Stop conditions:** after-commit ?? ????? ???? ?????????; ?????????? ?????????? ?????????? ???????? payload; idempotency ?? ???????? ? `void onPost`; ?????????????? ???????? ?? ???????????. (?? ?????????.)

---

## STAGE5-001 ? Bootstrap `tmp-order-management` module

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-000-FIX2
**Module:** `tmp-order-management` (new)

- **Goal:** ??????? Maven-?????? `tmp-order-management`, ?????????? ? reactor, ?????? package skeleton ? ??????????? ???????????. ??? ?????????, ??????, ??????????, UI.
- **Scope:** ????? ??????; ?????? `com.tmp.order.api|domain|application|persistence|capability`; ??????????? ?????? `com.tmp.core.api`, `com.tmp.capability.api`, `com.tmp.document.api`, `com.tmp.security.api`.
- **Out of scope:** ????? ????????/persistence/UI ??????; ????????? ?????? ??????? ????? reactor pom.
- **Required documents:** Manifest §3/§13; Database Spec (Schema per Module).
- **Required code context:** root `pom.xml`; ???????????? module pom ??? ???????.
- **Files allowed to change:** root `pom.xml`, `tmp-order-management/pom.xml`, ?????? package-info.
- **Acceptance criteria:** ?????? ? reactor; `mvn -q -pl tmp-order-management -am validate` ???????; ??????????? ??????????? ???????????.
- **Verification commands:** `mvn -q -pl tmp-order-management -am validate`
- **Documentation updates:** WORK-QUEUE, STATUS, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ?????????? ?????????? ?????? ??? ????????? ????? ??????????.

---

## STAGE5-002 ? Architecture boundaries and dependency rules

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-001

- **Goal:** ????????????? ????????????? ??????? ?????? (??????? ???????, ?????? mutating API ??????, ?????? production-??????, ?????? ??????? ?????????? ??????? Document Engine) ??? ArchUnit-??????? ????????.
- **Scope:** ???????: `api` ?? ??????? ?? `persistence`; ?????? ?????? Query API; ?????????? ??????? ?????????? ??????? ?????? Capability ? ?????????? ??????? Document Engine; ?????????? JavaFX.
- **Out of scope:** ???????? ??????; ???????? ????????.
- **Required documents:** Manifest §3/§16; ADR-003/004/019/028.
- **Required code context:** `tmp-architecture-tests` ?????????; `com.tmp.*.api`.
- **Files allowed to change:** `tmp-architecture-tests` (????? ??????? ??? order), `tmp-order-management` package-info.
- **Acceptance criteria:** architecture tests ????????????? ? ???????? ?? ?????? ??????; ??????? «no internal Document Engine imports» ????????????.
- **Verification commands:** `mvn -q -pl tmp-architecture-tests -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ??????? ??????? ??????? ? ?????????? ?????????? ?????? Capability.

---

## STAGE5-003 ? Identifiers and common value objects

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-002

- **Goal:** ?????????? ?????????????? ? ??????? value objects (`OrderId`, `OrderItemId`, `RevisionNumber`, ???????, `PayloadSchemaVersion`, `PayloadRevision`).
- **Scope:** ?????????????? ?????????????? ? enums ? `com.tmp.order.api`/`domain`.
- **Out of scope:** ????????, persistence.
- **Required documents:** Spec §5/§8/§9/§11.2.
- **Required code context:** ??????????? ?????.
- **Files allowed to change:** `tmp-order-management/.../api`, `.../domain`.
- **Acceptance criteria:** unit-????? ????????? ??????????????? ????????.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ????????? ????????????? ????? Capability ??? ????????.

---

## STAGE5-004 ? Domain aggregate: Customer Order

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-003

- **Goal:** ??????????? ??????? Customer Order ?? ????????? `DRAFT/APPROVED/CANCELLED` ? ???????????? §8.
- **Scope:** ???????? ???????, ??????????, ???????? (??? persistence/??????????).
- **Out of scope:** persistence, ?????????, ???????, UI.
- **Required documents:** Spec §5.1/§8; ADR-017.
- **Required code context:** ??????????? ?????.
- **Files allowed to change:** `tmp-order-management/.../domain`.
- **Acceptance criteria:** unit-????? ??????????? ? ????????? (? ?.?. ?????? `APPROVED?CANCELLED`).
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ?????? ??? ??????? transition rule.

---

## STAGE5-005 ? Domain aggregate: Order Item

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-004

- **Goal:** ??????????? ??????? Order Item ?? ????????? `DRAFT/ACTIVE/CANCELLED`, ????????????? ?????? ? ??????????? `activeRevisionNumber`/`draftRevisionNumber`.
- **Scope:** ???????? ?????????? §9 (? ?.?. ?????? `ACTIVE?CANCELLED`).
- **Out of scope:** Revision-?????? (STAGE5-006), persistence, ?????????.
- **Required documents:** Spec §5.2/§9; ADR-017.
- **Required code context:** ??????????? ?????.
- **Files allowed to change:** `tmp-order-management/.../domain`.
- **Acceptance criteria:** unit-????? ??????????? ??????? ? ?????????.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ?????? ??? ??????? transition rule.

---

## STAGE5-006 ? Active/draft Revision model

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-005

- **Goal:** ??????????? `OrderItemRevision` ? ??????????? active/draft: ? 1 draft; active immutable; ???????? N+1 ?? ?????? active; ??????????? ???????? ??????????? active ? ??????? draft.
- **Scope:** ???????? ?????? ???????? §6/§9.3.
- **Out of scope:** Specification-?????? (STAGE5-007), ?????????, persistence.
- **Required documents:** Spec §5.3/§6/§9.3; ADR-018.
- **Required code context:** ??????????? ?????.
- **Files allowed to change:** `tmp-order-management/.../domain`.
- **Acceptance criteria:** unit-?????: ???? draft; active ?? ?????????? ?? ???????????; ?????????? revision immutable; ??????????? ????????.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ?????????? ????????????? ?????????????? draft ? ??????.

---

## STAGE5-007 ? Immutable Item Specification

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-006

- **Goal:** ??????????? Item Specification (??????/?????) ? ??????? Revision; ????? ??????????? Immutable (ADR-018).
- **Scope:** ???????? ?????? ???????????? ? ?? ????????? ??????????????.
- **Out of scope:** persistence, ?????????, UI.
- **Required documents:** Spec §5.4/§7; ADR-018.
- **Required code context:** ??????????? ?????.
- **Files allowed to change:** `tmp-order-management/.../domain`.
- **Acceptance criteria:** unit-?????: ????????? ???????????? ???????????? ?????????; ????????? ?????? ????? Revision.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ?????????? ????????? immutability.

---

## STAGE5-008 ? Repository ports

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-007

- **Goal:** ?????????? domain-facing repository ports ??? Order/Item/Revision/Specification (??????????, optimistic locking ????????).
- **Scope:** ?????? ????? (??????????), ??? adapters.
- **Out of scope:** JDBC-????????, ????????.
- **Required documents:** Spec §19; Database Spec (Optimistic Locking).
- **Required code context:** ??????????? ?????/`repository`.
- **Files allowed to change:** `tmp-order-management/.../domain/repository`.
- **Acceptance criteria:** ????? ?????????????; ???????? ??????/?????????????? ???????.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ???? ??????? ?????? ?????????.

---

## STAGE5-009 ? Public Query API contracts and DTO

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-008

- **Goal:** ?????????? Public Query API (`getOrder`, `getOrderItems`, `getOrderItem`, `getOrderItemRevisions`, `getOrderItemRevision`, `getActiveOrderItemRevision`, `getItemSpecification`) ? Query DTO.
- **Scope:** ?????????? ? DTO ? `com.tmp.order.api`; DTO ?????? ?????? Order Management; ???????? active/draft; ?????? ?????? active.
- **Out of scope:** ??????????, ????????? (STAGE5-010), mutating ????????.
- **Required documents:** Spec §15.1/§15.1.3; ADR-003.
- **Required code context:** `com.tmp.order.api`.
- **Files allowed to change:** `tmp-order-management/.../api`.
- **Acceptance criteria:** DTO ?? ???????? Production/Stock/Cutting; ?? ?????????? entities; draft ?????????? ??????.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** DTO ????????? ????????? ????? ??????.

---

## STAGE5-010 ? Paginated search contracts

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-009

- **Goal:** ?????????? `searchOrders(criteria, pageRequest)`, ???????? ??????, page request ? sort whitelist.
- **Scope:** search criteria (order number/status/customer/created from/to); pagination (default 50, max 100, zero-based); sort ?? ????????? `createdAt DESC, orderId DESC`; whitelist sort fields.
- **Out of scope:** ?????????? ???????????, UI.
- **Required documents:** Spec §15.1.1/§15.1.2.
- **Required code context:** `com.tmp.order.api`.
- **Files allowed to change:** `tmp-order-management/.../api`.
- **Acceptance criteria:** ?????? ???? ?? ??????; max page size enforced; ???????????? sort ???????????.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ????????? ?????? ?? ??????????????? ????.

---
## STAGE5-011 ? Typed payload models: Order documents

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-010

- **Goal:** ?????????? typed payload ?????? ?????????? ?????? (`OrderCreatePayload`, `OrderUpdatePayload`, `OrderApprovePayload`, `OrderCancelPayload`) ? ?????? identity §11.2.
- **Scope:** ?????????????? Java-??????; ???? identity; ????? ?? `DocumentId`; ??? JSON.
- **Out of scope:** persistence, processors, generic JSON.
- **Required documents:** Spec §11/§11.2; ADR-028.
- **Required code context:** `com.tmp.document.api` (`DocumentMetadata`/`DocumentId`).
- **Files allowed to change:** `tmp-order-management/.../application` (payload).
- **Acceptance criteria:** ?????? ???????????? ? versioned; ??????????? generic JSON.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** payload ?????? ??????? ? `DocumentId`.

---

## STAGE5-012 ? Typed payload models: Item documents

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-011

- **Goal:** ?????????? typed payload ?????? ?????????? ??????? (`OrderItemCreatePayload`, `OrderItemUpdatePayload`, `OrderItemCancelPayload`).
- **Scope:** ?????????????? ?????? ? identity §11.2; `ORDER_ITEM_UPDATE` ? ?????? ???????????? ???? (?? Revision/Specification).
- **Out of scope:** persistence, processors.
- **Required documents:** Spec §11/§13; ADR-028.
- **Required code context:** `com.tmp.document.api`.
- **Files allowed to change:** `tmp-order-management/.../application` (payload).
- **Acceptance criteria:** `OrderItemUpdatePayload` ?? ???????? spec/revision ?????.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** payload ????????? ???????????? ? revision ??????.

---

## STAGE5-013 ? Typed payload models: Revision documents

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-012

- **Goal:** ?????????? typed payload ?????? ?????????? ???????? (`OrderItemRevisionCreatePayload`, `OrderItemRevisionUpdatePayload`, `OrderItemRevisionApprovePayload`) ? ?????? ???????????? (payload line).
- **Scope:** ?????? ????????/???????????? ? identity §11.2; ????????? ????? ??? ????????? ?????????????? ??????; `ORDER_ITEM_REVISION_UPDATE` ???????? ?????? draft revision.
- **Out of scope:** persistence, processors.
- **Required documents:** Spec §6/§11/§13; ADR-028.
- **Required code context:** `com.tmp.document.api`.
- **Files allowed to change:** `tmp-order-management/.../application` (payload).
- **Acceptance criteria:** update-payload ???????? ?????? draft revision; ?????? ???????????? ? ?????????????? ?????????.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** payload ????????? ?????? ???????????? revision.

---

## STAGE5-014 ? Payload application use cases (draft edit + optimistic lock)

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-013

- **Goal:** ??????????? ?????????? use cases ????????/????????? draft payload ? optimistic locking (`PayloadRevision`) ? immutability ????? ??????????.
- **Scope:** application use cases (?????? ??????????); ?????????????? ?????? ???? ???????? Draft.
- **Out of scope:** persistence-??????? (STAGE5-020), processors.
- **Required documents:** Spec §11.3/§11.4.
- **Required code context:** ??????????? application; payload port (????????? ?????????????).
- **Files allowed to change:** `tmp-order-management/.../application`.
- **Acceptance criteria:** unit-?????: ???????? `PayloadRevision` ???????????; ?????? ????? ?????????? ?????????.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ?????????? ???????? optimistic lock.

---

## STAGE5-015 ? Payload persistence port

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-014

- **Goal:** ?????????? persistence port ??? typed payload (load/store by `DocumentId`, ?????? ?????, `PayloadRevision`, ????????? ???????? Draft).
- **Scope:** ?????? ???? (?????????).
- **Out of scope:** JDBC adapter, ????????.
- **Required documents:** Spec §11.5/§19.
- **Required code context:** `com.tmp.document.api` (`DocumentId`).
- **Files allowed to change:** `tmp-order-management/.../application` (port) ??? `.../persistence` (????????? ?????).
- **Acceptance criteria:** ???? ?????????????; ???? ? `DocumentId`; ???????? purge ??? Draft ??????????.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** payload ?????? ????????? ?? `DocumentId`.

---

## STAGE5-016 ? Payload physical schema (Flyway typed tables)

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-015

- **Goal:** ??????? Flyway-???????? ?????????? ?????? payload (Spec §11.5): `order_document_payload` + typed-??????? (`order_create_payload`, `order_update_payload`, `order_status_payload`, `order_item_create_payload`, `order_item_update_payload`, `order_item_status_payload`, `order_item_revision_create_payload`, `order_item_revision_update_payload`, `order_item_revision_approve_payload`) + `order_item_revision_payload_line`.
- **Scope:** ?????? SQL-???????? payload (????????? ????????? ?????? ? V6); FK ?? `order_document_payload(document_id)`; `payload_revision` ??? optimistic lock; ????????? ????????; typed-??????? ??? JSON.
- **Out of scope:** adapter, ??????????/processing ???????.
- **Required documents:** Spec §11.5/§19; Database Spec; Flyway (highest = V5).
- **Required code context:** `tmp-infra-db` ?????????.
- **Files allowed to change:** `src/main/resources/db/migration/Vx__order_payload_schema.sql`.
- **Acceptance criteria:** ???????? ???????????; FK ? `payload_revision` ????????????; ??? JSON-???????; ??? generic payload ? Platform Core.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ????? ????????? JSON/????????????.

---

## STAGE5-017 ? Public TransactionalEventPublisher contract and adapter (prerequisite)

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-016

- **Goal:** ??????????? ????????? ???????? `TransactionalEventPublisher { void publishAfterCommit(DomainEvent event); }` ? Spring transaction synchronization adapter ? ????????? API ?????????/Document Engine, ????? Capability ??????????? ??????? ????? commit ??? ??????? ?????????? ??????? Document Engine. Prerequisite ?? ??????? Document Processor.
- **Scope:** ????????? ?????????; adapter ?? ?????? transaction synchronization; ????? publish-only-after-commit ? no-publish-after-rollback.
- **Out of scope:** Order Management processors; ????????? ??????-?????? Document Engine.
- **Required documents:** Document Engine Specification (v1.1); Spec §12; Manifest §11.
- **Required code context:** `com.tmp.document.api`/`com.tmp.core.api` (`DomainEvent`, Event API); ???????????? after-commit ???????? ??? reference (??? ?????????????? ?????????? ???????).
- **Files allowed to change:** ????????? ???????? ? adapter (?????????/Document Engine public API) + ?? ?????.
- **Acceptance criteria:** ???????? ?????????; ??????? ???????????? ?????? ????? commit; ??? rollback ?? ???????????; Capability ????? ???????? ?????? ?? ?????????? ??????????.
- **Verification commands:** `mvn -q -pl tmp-document-engine -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ?????????? ??????? after-commit ? ????????? ???????? ? ?????????? ???????, ??????? blocker.

---

## STAGE5-018 ? Processing record and idempotency model

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-017

- **Goal:** ?????????? ?????? processing record ? idempotency guard (`DocumentId`, `DocumentTypeCode`, `Operation`, `ProcessingStatus`, `PayloadRevision`, `ProcessedAt`, `ResultReference`), ???????????? `DocumentId + Operation`; ????????? `void onPost` (already processed ??? ?????????? ?????????/???????, ??? ???????? ??????????).
- **Scope:** ????????/application ?????? + ???? + guard-??????.
- **Out of scope:** SQL-???????? (STAGE5-019), adapter (STAGE5-020).
- **Required documents:** Spec §14.1/§16; ADR-028.
- **Required code context:** `com.tmp.document.api` (`DocumentId`).
- **Files allowed to change:** `tmp-order-management/.../application` / `.../domain`.
- **Acceptance criteria:** unit-?????: ??? ???????????? processing record ????????? ????????? ?? ?????? ???????, ?? ????????? ???????, ?? ??????? ??????; `onPost` ?????????? `void`; ????????? ?? ???????????? ??????.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ?????????? ?????????? idempotency guard ??? ???????? ??????????.

---

## STAGE5-019 ? Processing record schema (Flyway)

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-018

- **Goal:** ??????? Flyway-???????? ??????? processing record ? ?????????? ???????????? `document_id + operation`.
- **Scope:** ?????? SQL-???????? (????????? ????????? ??????).
- **Out of scope:** adapter, ?????????? ???????.
- **Required documents:** Spec §16/§19; Database Spec; Flyway.
- **Required code context:** `tmp-infra-db` ?????????.
- **Files allowed to change:** `src/main/resources/db/migration/Vx__order_processing_record.sql`.
- **Acceptance criteria:** ???????? ???????????; unique constraint ????????????.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ?????????? ?????????? ???????????? `document_id + operation`.

---

## STAGE5-020 ? Payload and processing-record persistence adapters

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-019

- **Goal:** ??????????? JDBC-???????? payload persistence port (STAGE5-015) ? processing-record port (STAGE5-018): typed-??????? §11.5, ???? `DocumentId`, optimistic lock `payload_revision`, ????????? ???????? Draft, ???????????? `DocumentId + Operation`.
- **Scope:** ?????? ???????? payload/processing (??? JSON/????????????).
- **Out of scope:** ???????? (STAGE5-016/019), UI, processors.
- **Required documents:** Spec §11.5/§16/§19.
- **Required code context:** `tmp-infra-db` ?????????; ??????????? ?????; `com.tmp.document.api`.
- **Files allowed to change:** `tmp-order-management/.../persistence`.
- **Acceptance criteria:** ???????? ????????? optimistic lock, ????????? ???????? Draft, ????????????? ?????? processing record; ??? JSON.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ?????????? ?????????? ????????????/??? ?? ?????? ????????.

---
## STAGE5-021 ? Business document type registration model

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-020

- **Goal:** ?????????? ??????? document type codes Order Management ? ?? ??????????? (??? ? payload ? schema version ? required capability) ??? ?????????? processors.
- **Scope:** ?????? ????? ?????????? §13; ????? ? payload ? capability.
- **Out of scope:** processors, lifecycle-??????.
- **Required documents:** Spec §13; ADR-004/028.
- **Required code context:** `com.tmp.document.api` (registration ????????).
- **Files allowed to change:** `tmp-order-management/.../application` / `.../capability`.
- **Acceptance criteria:** ??? 10 ????? ???????; ??????? ???????????? payload type ? capability.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ??? ??? payload/capability.

---

## STAGE5-022 ? Document lifecycle policy base

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-021

- **Goal:** ??????????? ????? ??????? lifecycle-???????? processors: `void onPost` (idempotency guard, load payload by `DocumentId`, ???????? schema version + optimistic lock + ???????????, ???????????? ??????-?????????, ?????? processing record, ?????????? ??????? ????? ????????? `TransactionalEventPublisher`); `onUnpost` = reject (NOT SUPPORTED); `onClose` = no business change; `onDelete` = draft only + ???????? payload.
- **Scope:** ??????????? ??????? processor/?????? lifecycle §14 (??? ?????????? ?????); ????????????? ?????????? `TransactionalEventPublisher` (??? ?????????? ??????? Document Engine).
- **Out of scope:** ?????????? document processors (STAGE5-023+).
- **Required documents:** Spec §14; ADR-028; Document Engine Spec v1.1.
- **Required code context:** `com.tmp.document.api` (`DocumentProcessor`, `DocumentOperationContext`, ????????? `TransactionalEventPublisher`).
- **Files allowed to change:** `tmp-order-management/.../application`.
- **Acceptance criteria:** unit-?????: `onUnpost` ???????; `onDelete` ??????? draft; `onClose` ?? ?????? ??????-?????????; `onPost` ?????????? `void` ? ?????????? ????????? publisher.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** lifecycle Document Engine ???????????? ????????.

---

## STAGE5-023 ? Document processor: ORDER_CREATE

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-022

- **Goal:** ??????????? application command `createOrder`, processor `ORDER_CREATE` (`void onPost`: guard, load payload, validate, create order `DRAFT`, processing record, ?????????? `OrderCreated` ????? ????????? publisher), ??????????? ????.
- **Scope:** ???? document type (create order).
- **Out of scope:** ?????? ????; persistence-???????? ????????? (STAGE5-033).
- **Required documents:** Spec §8/§13/§14/§16/§17.
- **Required code context:** `com.tmp.document.api` (????????? publisher), ??????????? ?????/application.
- **Files allowed to change:** `tmp-order-management/.../application`, `.../capability`.
- **Acceptance criteria:** unit-?????: ??????? ????? `DRAFT`; idempotency guard; ??????? ????? commit; `onPost` void.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ?????????? ????????? payload ?? `DocumentId`.

---

## STAGE5-024 ? Document processor: ORDER_UPDATE

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-023

- **Goal:** ??????????? `updateOrder` ? processor `ORDER_UPDATE` (?????? ???????????? ????, ????? `DRAFT`), ??????? `OrderUpdated`.
- **Scope:** ???? document type (update order).
- **Out of scope:** ?????? ????; ????????? ????????????? ??????.
- **Required documents:** Spec §8/§13/§14.
- **Required code context:** `com.tmp.document.api` (????????? publisher), ??????????? ?????/application.
- **Files allowed to change:** `tmp-order-management/.../application`, `.../capability`.
- **Acceptance criteria:** unit-?????: ?????? ?????? `DRAFT`; idempotency guard; `onPost` void.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** payload ??????????? ????????????? ??????.

---

## STAGE5-025 ? Document processor: ORDER_APPROVE

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-024

- **Goal:** ??????????? `approveOrder` ? processor `ORDER_APPROVE` (?1 active ???????), ??????? `OrderApproved`.
- **Scope:** ???? document type (approve order).
- **Out of scope:** ?????? ????.
- **Required documents:** Spec §8/§13/§14.
- **Required code context:** `com.tmp.document.api` (????????? publisher), ??????????? ?????/application.
- **Files allowed to change:** `tmp-order-management/.../application`, `.../capability`.
- **Acceptance criteria:** unit-?????: ??????????? ??? active ??????? ???????????; idempotency guard.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ??????????? ?????????? ?????????.

---

## STAGE5-026 ? Document processor: ORDER_CANCEL (draft only)

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-025

- **Goal:** ??????????? `cancelOrder` ? processor `ORDER_CANCEL` ?????? ??? `DRAFT` ??????, ??????? `OrderCancelled`.
- **Scope:** ???? document type; ?????? `APPROVED?CANCELLED`.
- **Out of scope:** ??????????????? ?????? ????????????? ?????? (future scope).
- **Required documents:** Spec §8/§13/§22/§23.
- **Required code context:** `com.tmp.document.api` (????????? publisher), ??????????? ?????/application.
- **Files allowed to change:** `tmp-order-management/.../application`, `.../capability`.
- **Acceptance criteria:** unit-?????: ?????? `APPROVED` ???????????; ?????? `DRAFT` ????????.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ???????? ?????? ????????????.

---

## STAGE5-027 ? Document processor: ORDER_ITEM_CREATE

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-026

- **Goal:** ??????????? `createOrderItem` ? processor `ORDER_ITEM_CREATE` (??????? `DRAFT` + Revision 1 `DRAFT`, ???????????? ????? `DRAFT`), ??????? `OrderItemCreated`, `OrderItemRevisionCreated`.
- **Scope:** ???? document type; ?????? ?????????? ??????? ? `APPROVED`/`CANCELLED` ?????.
- **Out of scope:** ?????????????? revision (STAGE5-030).
- **Required documents:** Spec §9/§13/§14/§17.
- **Required code context:** `com.tmp.document.api` (????????? publisher), ??????????? ?????/application.
- **Files allowed to change:** `tmp-order-management/.../application`, `.../capability`.
- **Acceptance criteria:** unit-?????: ?????????? ? `APPROVED` ????? ???????????; ????????? Revision 1 draft.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ????????? ??????? ????????????? ??????.

---

## STAGE5-028 ? Document processor: ORDER_ITEM_UPDATE (commercial fields only)

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-027

- **Goal:** ??????????? `updateOrderItem` ? processor `ORDER_ITEM_UPDATE` ?????? ??? ???????????? ????? ??????? (?? Revision/Specification), ??????? `OrderItemUpdated`.
- **Scope:** ???? document type; ?????? ???????? ????????? revision.
- **Out of scope:** ????????? spec/revision (STAGE5-030).
- **Required documents:** Spec §5.2/§6.3/§13.
- **Required code context:** `com.tmp.document.api` (????????? publisher), ??????????? ?????/application.
- **Files allowed to change:** `tmp-order-management/.../application`, `.../capability`.
- **Acceptance criteria:** unit-?????: ??????? ???????? revision/spec ????? ???? ???????? ???????????.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** payload ????????? ?????? revision.

---
## STAGE5-029 ? Document processor: ORDER_ITEM_REVISION_CREATE

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-028

- **Goal:** ??????????? `createOrderItemRevision` ? processor `ORDER_ITEM_REVISION_CREATE` (Revision N+1 `DRAFT` ??? active ???????; ?? ?????? active; ??????? ?????????? draft), ??????? `OrderItemRevisionCreated`.
- **Scope:** ???? document type; ? 1 draft.
- **Out of scope:** ?????????????? draft (STAGE5-030), ??????????? (STAGE5-031).
- **Required documents:** Spec §6.2/§9.3/§13.
- **Required code context:** `com.tmp.document.api` (????????? publisher), ??????????? ?????/application.
- **Files allowed to change:** `tmp-order-management/.../application`, `.../capability`.
- **Acceptance criteria:** unit-?????: ?????? draft ???????????; active ?? ????????.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ?????????? ????????????? ?????????????? draft.

---

## STAGE5-030 ? Document processor: ORDER_ITEM_REVISION_UPDATE

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-029

- **Goal:** ??????????? `updateOrderItemRevision` ? processor `ORDER_ITEM_REVISION_UPDATE`, ?????????? ?????? ??????? Draft Revision (spec/??????????, ?????? ????????????), ??????? `OrderItemRevisionUpdated`.
- **Scope:** ???? document type; ?????? draft revision.
- **Out of scope:** ???????????; ????????? ???????????? revision.
- **Required documents:** Spec §6.3/§9.3/§13.
- **Required code context:** `com.tmp.document.api` (????????? publisher), ??????????? ?????/application.
- **Files allowed to change:** `tmp-order-management/.../application`, `.../capability`.
- **Acceptance criteria:** unit-?????: ?????? ???????????? revision ???????????; ?????? draft ????????; idempotency guard.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ??????????? draft ??? ?????????.

---

## STAGE5-031 ? Document processor: ORDER_ITEM_REVISION_APPROVE

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-030

- **Goal:** ??????????? `approveOrderItemRevision` ? processor `ORDER_ITEM_REVISION_APPROVE`: ???????? draft + ??????? spec; draft ? immutable; ????????? ?????????? ????? `activeRevision`; ?????? `draftRevision`; ?????????? ??????????; ??????? `OrderItemRevisionApproved`; ??????? ? `ACTIVE`.
- **Scope:** ???? document type; ????????? ???????????? active.
- **Out of scope:** ??????? ??????????? ??????? (Production ? ?? ? Stage 5).
- **Required documents:** Spec §6.4/§9.3/§17.
- **Required code context:** `com.tmp.document.api` (????????? publisher), ??????????? ?????/application.
- **Files allowed to change:** `tmp-order-management/.../application`, `.../capability`.
- **Acceptance criteria:** unit-?????: ??????????? ??????????? active ????????; ?????????? revision immutable; ?????????? spec ???????????.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ???????????? active ?? ????????.

---

## STAGE5-032 ? Document processor: ORDER_ITEM_CANCEL (draft only)

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-031

- **Goal:** ??????????? `cancelOrderItem` ? processor `ORDER_ITEM_CANCEL` ?????? ??? `DRAFT` ???????, ??????? `OrderItemCancelled`.
- **Scope:** ???? document type; ?????? `ACTIVE?CANCELLED`.
- **Out of scope:** ??????????????? ?????? active ??????? (future scope).
- **Required documents:** Spec §9/§22/§23.
- **Required code context:** `com.tmp.document.api` (????????? publisher), ??????????? ?????/application.
- **Files allowed to change:** `tmp-order-management/.../application`, `.../capability`.
- **Acceptance criteria:** unit-?????: ?????? active ???????????; ?????? draft ????????.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ???????? ?????? ????????????.

---

## STAGE5-033 ? Aggregate persistence adapters

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-032

- **Goal:** ??????????? JDBC-???????? repository ports ??? Order/Item/Revision/Specification ? optimistic locking.
- **Scope:** ?????? ???????? (?????????? ?????? STAGE5-008).
- **Out of scope:** SQL-???????? (STAGE5-034), UI.
- **Required documents:** Spec §19; Database Spec (Optimistic Locking, ??????????).
- **Required code context:** `tmp-infra-db`/`JdbcTemplate` ?????????; ??????????? ?????.
- **Files allowed to change:** `tmp-order-management/.../persistence`.
- **Acceptance criteria:** ???????? ?????????????; ????????? ???????? ??????; ??? JPA.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ??????? ??????? ????? ?????.

---

## STAGE5-034 ? Aggregate Flyway migration (order_management schema)

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-033

- **Goal:** ??????? Flyway-???????? ?????????? ?????? (`orders`, `order_items`, `order_item_revisions`, `item_specifications`, `item_specification_lines`) ? ????? `order_management`.
- **Scope:** ?????? SQL-???????? ????????? (????????? ????????? ??????).
- **Out of scope:** payload/processing ????? (??? ???????), adapters.
- **Required documents:** Spec §19; Database Spec; Flyway.
- **Required code context:** `tmp-infra-db` ?????????.
- **Files allowed to change:** `src/main/resources/db/migration/Vx__order_management_schema.sql`.
- **Acceptance criteria:** ???????? ??????????? ?? ?????? ??; ?? ?????? production/warehouse/cutting ??????.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ????? ????????? ??????? ????? ??????.

---

## STAGE5-035 ? Security capabilities registration

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-034

- **Goal:** ???????????????? capabilities Order Management (`order.order.*`, `order.item.*`, `order.revision.create/edit`, `order.specification.view`) ????? Capability Engine/Security.
- **Scope:** ??????????? ?????????? ? ??????; 3-?????????? `PermissionId`.
- **Out of scope:** ?????????? ?????????? Security; UI.
- **Required documents:** Spec §18; Security `PermissionId` ??????.
- **Required code context:** `com.tmp.capability.api`, `com.tmp.security.api`.
- **Files allowed to change:** `tmp-order-management/.../capability`.
- **Acceptance criteria:** ??? capability ???? ??????? (3 ????????); ????????????? ?????????? §13.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ??? ?? ????????????? ??????? `PermissionId`.

---

## STAGE5-035A ? Query API implementation

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-035

- **Goal:** ??????????? `DefaultOrderQueryService` ? read-only JDBC adapter Public Query API (Specification §15.1).
- **Scope:** Query service, read port, JDBC read adapter, PostgreSQL IT.
- **Out of scope:** Security wiring (STAGE5-035B), UI (STAGE5-036+), mutating API.
- **Required documents:** Spec §15.1; Database Spec.
- **Required code context:** `com.tmp.order.api`; aggregate JDBC schema; tests.
- **Files allowed to change:** `tmp-order-management/.../application/query`, `tmp-order-management/.../persistence` (read adapter), tests.
- **Acceptance criteria:** ??? ?????? `OrderQueryService` ???????????; Draft Revision ??????; ?????? DTO; ??? mutating SQL.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`; `mvn -q -pl tmp-order-management -am verify`
- **Documentation updates:** WORK-QUEUE, STATUS, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ?????????? ???????????? DTO ??? ????????? ???????????.

---

## STAGE5-035B ? Query API runtime wiring and security

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-035A

- **Goal:** ???????????????? Query API beans ? ????????? permissions ????? ????????? Security API.
- **Scope:** AutoConfiguration / bean wiring; `order.order.view` / `order.item.view` / `order.specification.view`.
- **Out of scope:** UI; ?????????? permissions ?????????????/?????; ????????? Security internals.
- **Required documents:** Spec §15.1/§18; Security public API.
- **Required code context:** `com.tmp.security.api`; existing AutoConfiguration examples.
- **Files allowed to change:** `tmp-order-management` (wiring + permission checks); bootstrap dependency if required; tests.
- **Acceptance criteria:** beans ?????????; denied ??? permission; ??? internal Security imports; ??? ??????.
- **Verification commands:** `mvn -q -pl tmp-order-management -am verify`; `mvn -q -pl tmp-security -am test`; `mvn -q -pl tmp-bootstrap-app -am test`; `mvn -q -pl tmp-architecture-tests -am test`
- **Documentation updates:** WORK-QUEUE, STATUS, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ????????? Security API ?? ????????? ????????? permission.

---

## STAGE5-036 ? UI navigation contribution

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-035B

- **Goal:** ???????? ????????? Order Management ? `tmp-ui-shell` (????? ????/??????), ??????????? capability.
- **Scope:** ?????? ?????????; ??? ??????? ??????.
- **Out of scope:** ??????/????????? (STAGE5-037+).
- **Required documents:** UI/UX Spec (?????????); Manifest §14.
- **Required code context:** `tmp-ui-shell` ?????????; `com.tmp.order.api`.
- **Files allowed to change:** `tmp-ui-shell` (?????????), ??? ????????????? `com.tmp.order.capability` (NavigationContribution).
- **Acceptance criteria:** ????? ?????????? ??? ??????? capability; ????? ??? ????.
- **Verification commands:** `mvn -q -pl tmp-ui-shell -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ????????? ??????? ?????? ??????? ?? UI.

---

## STAGE5-037 ? UI: Order list (paginated Query API)

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-036

- **Goal:** ??????????? ????? ?????? ??????? ????? `searchOrders`/????????? (?????? Query API), ? ????????? §15.1.1 ? ??????????? ?? ?????????.
- **Scope:** ??????, ???????, ?????????; read-only.
- **Out of scope:** ?????????????? (STAGE5-038+), ?????? ???????.
- **Required documents:** UI/UX Spec (??????); Spec §15.1.
- **Required code context:** `com.tmp.order.api` (Query/DTO); `tmp-ui-shell`.
- **Files allowed to change:** `tmp-ui-shell` (FXML/Controller/ViewModel ??????).
- **Acceptance criteria:** ?????? ???????? ?????? ????? Query API; page size ? 100; ?????????? ?????????.
- **Verification commands:** `mvn -q -pl tmp-ui-shell -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ?????? ??????? mutating API ??? ????? ??????.

---

## STAGE5-038 ? UI: Order editor (document-driven)

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-037

- **Goal:** ??????????? ???????? ??????: ??????? ????????????? ????????, ????????? typed draft payload, ????????? ?????????? (`ORDER_CREATE`/`ORDER_UPDATE`/`ORDER_APPROVE`/`ORDER_CANCEL`).
- **Scope:** ????? ?????? + document flow ????? ?????????? use cases; `com.tmp.order.api.ui.OrderDocumentUiService`; 9B list fixes.
- **Out of scope:** ???????/???????? (STAGE5-039).
- **Required documents:** UI/UX Spec; Spec §11.4/§14; Manifest §14.
- **Required code context:** `com.tmp.order.api` (Query), `com.tmp.document.api`; `tmp-ui-shell`.
- **Files allowed to change:** `tmp-ui-shell` (FXML/Controller/ViewModel ??????/??????); `tmp-order-management` (`api.ui`, AutoConfiguration wiring for document UI flow); `tmp-bootstrap-app` (screen wiring).
- **Acceptance criteria:** UI ??????? ????????, ????????? draft payload, ?????????? ??????????; ??? ?????? ??????? ????????.
- **Verification commands:** `mvn -q -pl tmp-ui-shell -am verify`; `mvn -q -pl tmp-order-management -am verify`; `mvn -q -pl tmp-bootstrap-app -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** UI ???????? ?????? ??????? ????????.
- **Completed (2026-07-27):** 9B list single-load + `canGoPrevious`/`canGoNext`; `OrderDocumentUiService` + order-level processors; Order editor CREATE/VIEW_EXISTING; list create/open navigation; permissions; local errors; Spring wiring tests. STAGE5-039 not started.

---

## STAGE5-039 ? UI: Item and Revision editor

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-038

- **Goal:** ??????????? ???????? ??????? ? ????????: `ORDER_ITEM_*` ? `ORDER_ITEM_REVISION_*` ????? document flow; ????????? active/draft revision; draft ???????? ?????? ?? ?????????? UI use case.
- **Scope:** ?????? ???????/???????? + document flow.
- **Out of scope:** ???????????? (STAGE5-040).
- **Required documents:** UI/UX Spec; Spec §6/§9/§11.4.
- **Required code context:** `com.tmp.order.api`, `com.tmp.document.api`; `tmp-ui-shell`.
- **Files allowed to change:** `tmp-ui-shell` (FXML/Controller/ViewModel ???????/????????); `tmp-order-management` (`api.ui` + AutoConfiguration processors); `tmp-bootstrap-app` (wiring).
- **Acceptance criteria:** UI ?????????? active ? draft ?????????; ????????/?????? draft ????? ?????????; ??????????? ??????????? active.
- **Verification commands:** `mvn -q -pl tmp-ui-shell -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** draft revision ???????????? ??? ??????? ????????????.
- **Completed (2026-07-27):** Preflight (Javadoc CREATE via processing record; success message preserved after reload; fixed item list order `created_at ASC, order_item_id ASC`). `OrderItemDocumentUiService` + `OrderItemEditorQueryService`/`OrderItemEditorSnapshot`; 6 item/revision processors registered (10 total with order-level); item list + item/revision editor screens; permissions via public Security API. STAGE5-040 not started.

---

## STAGE5-040 ? UI: Specification editor (immutable after approve)

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-039

- **Goal:** ??????????? ???????? ???????????? draft revision; ????? ??????????? ? read-only.
- **Scope:** ????? ???????????? ????? document flow (`ORDER_ITEM_REVISION_UPDATE`); UI-facing read model + save draft lines ? `tmp-order-management` (`api.ui`); wiring ? `tmp-bootstrap-app`.
- **Out of scope:** STAGE5-041; Public Query API; Production/Warehouse/Cutting; auto-assign permissions.
- **Required documents:** UI/UX Spec; Spec §5.4/§7/§9/§11.4/§13.2/§14.
- **Required code context:** `com.tmp.order.api.ui`, `com.tmp.document.api`; `tmp-ui-shell`; bootstrap UI wiring.
- **Files allowed to change:** `tmp-order-management` (api.ui + application.ui); `tmp-ui-shell` (FXML/Controller/ViewModel ???????????? + Item Editor navigation); `tmp-bootstrap-app` (UI wiring only).
- **Acceptance criteria:** ???????????? ???????????? ?????? ??? ??????; ?????? ?????? draft ????? `ORDER_ITEM_REVISION_UPDATE`; Draft ?? ? Public Query API.
- **Verification commands:** `mvn -q -pl tmp-order-management -am verify`; `mvn -q -pl tmp-ui-shell -am verify`; `mvn -q -pl tmp-bootstrap-app -am test`; `mvn -q -pl tmp-document-engine -am test`; `mvn -q -pl tmp-architecture-tests -am test`
- **Documentation updates:** WORK-QUEUE, STATUS, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** UI ????????? ?????? ???????????? ????????????.
- **Completed (2026-07-27):** UI-facing `OrderItemSpecificationEditorQueryService` / Snapshot / LineView; `OrderItemSpecificationLineDraft` + full `saveRevisionUpdateDraft`; Specification Editor screen; Item Editor open active/draft spec; bootstrap wiring. STAGE5-041 left PLANNED (not READY).

---

## STAGE5-041 ? UI: Error handling and user messages

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-040

- **Goal:** ??????????? ????????????? ????????? ?????? ??????/?????????? (optimistic lock, ??????????? ????????, ??????????? unpost, ??????????? ????????? post) ? ????????? ????????????.
- **Scope:** OrderUiErrorMapper + wiring ?? ??? Order Management ViewModels; preflight dirty state ??? Specification Editor.
- **Out of scope:** STAGE5-042; ????? ??????; lifecycle/idempotency Document Engine; Public Query API.
- **Required documents:** UI/UX Spec (????????? ????????????); Spec §14/§16.
- **Required code context:** `tmp-ui-shell`; `com.tmp.order.api`; `com.tmp.security.api.AccessDeniedException`.
- **Files allowed to change:** `tmp-ui-shell` (mapper + ViewModels/FXML ?????????); control docs; architecture test rule.
- **Acceptance criteria:** ?????? ???????????? ???????; UI ?? «????????????» ????? ??????????; post Spec ??? dirty ????????????.
- **Verification commands:** `mvn -q -pl tmp-ui-shell -am verify`; `mvn -q -pl tmp-order-management -am test`; `mvn -q -pl tmp-bootstrap-app -am test`; `mvn -q -pl tmp-architecture-tests -am test`
- **Documentation updates:** WORK-QUEUE, STATUS, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ????? ?????????? ?????????? ??????? ?? ????????????.
- **Completed (2026-07-27):** OrderUiErrorMapper; dirty/post gate for Specification Editor; unified messages on Order List/Editor/Item List/Item Editor/Spec Editor. STAGE5-042 left PLANNED (not READY).

---
## STAGE5-042 ? Unit tests consolidation

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-041

- **Goal:** ?????????? ???????? ??????/application unit-??????? (????????, active/draft revision, immutability, payload optimistic lock, lifecycle policy, idempotency guard, `void onPost`).
- **Scope:** ?????? unit-????? ??????.
- **Out of scope:** integration/DB ?????.
- **Required documents:** Manifest §15.
- **Required code context:** ??????????? ??????.
- **Files allowed to change:** `tmp-order-management/src/test` (unit).
- **Acceptance criteria:** unit-????? ???????; ???????? ?????????? ???????.
- **Verification commands:** `mvn -q -pl tmp-order-management -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ????????? ?????????? ?????????????? ??? ????? ??????????.

---

## STAGE5-043 ? Persistence integration tests (PostgreSQL Testcontainers)

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-042

- **Goal:** ????????? ?????/???????????/optimistic lock/immutability revision/payload typed-???????/????????? ???????? Draft ?? ???????? PostgreSQL.
- **Scope:** IT persistence (???????? + payload typed tables + processing record).
- **Out of scope:** document lifecycle/idempotency/rollback (????????? ??????).
- **Required documents:** Manifest §15; Spec §11.5; Database Spec.
- **Required code context:** Testcontainers ??????????????; ??????????? ????????.
- **Files allowed to change:** `tmp-order-management/src/test` (IT).
- **Acceptance criteria:** IT ??????? ?? PostgreSQL; unique/lock/?????? ?????????; ??? JSON-???????.
- **Verification commands:** `mvn -q -pl tmp-order-management -am verify`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ????? ?? ????????????? ??????.

---

## STAGE5-044 ? Document lifecycle integration tests

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-043

- **Goal:** ????????? ?????? ??????????? ????? (create ? draft payload ? post ? aggregate change ? event via public publisher) ? ???????? `unpost` (rejected), `close` (no business change), `delete` (draft only, payload removed).
- **Scope:** IT lifecycle ????? Document Engine + Order Management processors + ????????? `TransactionalEventPublisher`.
- **Out of scope:** idempotency/rollback (????????).
- **Required documents:** Spec §14; Manifest §15; Document Engine Spec v1.1.
- **Required code context:** `com.tmp.document.api` (????????? publisher); ??????????? processors.
- **Files allowed to change:** `tmp-order-management/src/test` (IT).
- **Acceptance criteria:** unpost ???????????? ????????; delete draft ??????? payload (??? typed-???????); close ?? ?????? ??????-?????????; ??????? ????? commit.
- **Verification commands:** `mvn -q -pl tmp-order-management -am verify`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** lifecycle ?????????? ? ????????? §14.

---

## STAGE5-045 ? Idempotency tests

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-044

- **Goal:** ????????? ????????? idempotency: ????????? ????????? `DocumentEngine.postDocument(documentId)` ??? ???????????? ????????? ??????????? lifecycle validation; idempotency guard ?????? processor ??? ???????????? processing record ??????????? ??? already processed ??? ?????????? ????????? ????????, ??? ?????????? ???????, ??? ????? processing record; `onPost` ?????????? `void`.
- **Scope:** IT ??????????????? (public reject + internal guard).
- **Out of scope:** rollback (STAGE5-046).
- **Required documents:** Spec §14.1/§16; Manifest §15.
- **Required code context:** processing record adapter; processors; `com.tmp.document.api`.
- **Files allowed to change:** `tmp-order-management/src/test` (IT).
- **Acceptance criteria:** ????????? ????????? post ???????? lifecycle validation; guard ?? ????????? ?????????/???????/??????; ????????? ?????? ?? ????????????.
- **Verification commands:** `mvn -q -pl tmp-order-management -am verify`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ????????? ????????? ????????? ??????-?????????.

---

## STAGE5-046 ? Transaction rollback tests

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-045

- **Goal:** ????????? ???????????: ???? ? `onPost` ?????????? ????????? ????????, processing record, metadata ????????? ? lifecycle journal; ???????? ?? ????????? ? `POSTED`; ??????? ?? ??????????? (????????? `TransactionalEventPublisher` ?? ?????????? ??? rollback).
- **Scope:** IT rollback ? ?????????????? ??????? Document Engine.
- **Out of scope:** ??????.
- **Required documents:** Spec §12; Manifest §11/§15; Document Engine Spec v1.1.
- **Required code context:** `com.tmp.document.api` (????????? publisher); processors.
- **Files allowed to change:** `tmp-order-management/src/test` (IT).
- **Acceptance criteria:** ??? ?????? ??? ????????? ????????? ? ???????.
- **Verification commands:** `mvn -q -pl tmp-order-management -am verify`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ?????????? ????????????? ? ??????? blocker Platform/Document Engine.

---

## STAGE5-047 ? Architecture tests (boundaries and ownership)

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-046

- **Goal:** ?????????????? architecture tests: ??????? ???????; ?????????? production-owned ??????; ?????????? ???????? mutating API; payload ?? ? Platform Core (??? JSON); ??????????? ?????? ?? ??????????? ????????? API; ?????? ??????? ?????????? ??????? Document Engine; ????????????? ?????????? `TransactionalEventPublisher`.
- **Scope:** ??????? ArchUnit ??? Order Management.
- **Out of scope:** ?????????????? ?????.
- **Required documents:** Manifest §16; ADR-003/004/019/028; Document Engine Spec v1.1.
- **Required code context:** `tmp-architecture-tests`; `com.tmp.*.api`.
- **Files allowed to change:** `tmp-architecture-tests`.
- **Acceptance criteria:** ??? ????????????? ??????? ????????; ????????? «no internal Document Engine imports» ???????.
- **Verification commands:** `mvn -q -pl tmp-architecture-tests -am test`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ???????? ??????? ????????/????????????.

---

## STAGE5-048 ? Full reactor verification

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-047

- **Goal:** ?????? ?????? ? ???????? ????????.
- **Scope:** `mvn clean verify` ?? ????? ???????.
- **Out of scope:** packaging (STAGE5-049).
- **Required documents:** Manifest §19; RUN-DEVELOPMENT.
- **Required code context:** ???? ???????.
- **Files allowed to change:** ?????? ???????????, ?????????? ??????? (? ?????? Stage 5).
- **Acceptance criteria:** `mvn clean verify` ???????.
- **Verification commands:** `mvn -q clean verify`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ?????? ?????? ?? ???????? ??? Stage 5.

---

## STAGE5-049 ? Packaged application verification

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-048

- **Goal:** ??????? ??????????? ?????????? ? ????????? ??????.
- **Scope:** package profile; ???????? ?????????.
- **Out of scope:** ?????? GUI smoke (STAGE5-050).
- **Required documents:** Manifest §19; RUN-DEVELOPMENT.
- **Required code context:** `tmp-bootstrap-app`, packaging.
- **Files allowed to change:** packaging-???????????? ??? ?????????????.
- **Acceptance criteria:** `mvn -Ppackage` ???????; ???????? ??????.
- **Verification commands:** `mvn -q -Ppackage clean verify`
- **Documentation updates:** WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Stop conditions:** ???????? ?? ??????????.

---

## STAGE5-050 ? Manual Packaged GUI Smoke ? Core Order Management

**Status:** DONE ? PASS (user-confirmed 2026-07-30)
**Stage:** 5
**Depends on:** STAGE5-049

- **Goal:** ???????????????? ?????? GUI smoke ???? Order Management ?? packaged application (??????? FIX 2).
- **Scope:** ?????? packaged app; ????; ?????; ????????/????????? ??????; ???????; ????????; ????????????; ???????????; ??????; ????????? ??????; ??????????? ??????; FIX 2 (????????? ???? ????? checkbox; ??????? ???????? ??????????).
- **Out of scope:** Order Intake / STXT import; ???????? Stage 5; ????? Stage 6; Git (????????? ????????????).
- **Required documents:** Manifest §19/§20 (core smoke); RUN-DEVELOPMENT.
- **Required code context:** ??????????? ??????????.
- **Files allowed to change:** STATUS, WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Acceptance criteria:**
  - [x] FIX 2 ???????? ?????????????;
  - [x] ???? ???????? ?????????? ????? ????????? checkbox;
  - [x] ??????? ???????? ?????????? ???????????? ?????????;
  - [x] packaged application ???????????;
  - [x] ?????? ??????????? ????? ???????????;
  - [x] core Order Management smoke completed;
  - [x] Stage 5 remains IN_PROGRESS;
  - [x] STAGE5-051 remains NOT STARTED until STAGE5-050 is DONE.
- **Verification commands:** `Manual: packaged app (user-confirmed core checklist)` ? **PASS**
- **Manual verification notes:** PostgreSQL ? Docker (`tmp-stage5-pg`, volume ????????); ???? **55432** (?????? 54325 ? Windows reserved port range); ?? `tmp_gui_stage5`; JDBC `jdbc:postgresql://localhost:55432/tmp_gui_stage5`; `TMP.exe` ???????; admin login OK; Roles ? Security Administrator; ??????? display names + technical IDs ? ???????; checkbox ON/OFF ??? `sample.technical.view` ? ????????? ???? ?????????; Orders ????? ???????????: TEST-ITEM-CANCEL (DRAFT), TEST-CANCEL-001 (CANCELLED), TEST-002 (APPROVED), TEST-001 (APPROVED); ?????????? ??????? ??????.
- **Documentation updates:** STATUS, WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.
- **Result:** `STAGE5-050 = DONE`; Stage 5 ???????? `IN_PROGRESS`; Stage 6 ?? ????????; `STAGE5-051` ???????? `NOT STARTED`.

---

# Stage 5 Extension ? Order Intake MVP

> `STAGE5-050..058 = DONE`. Stage 5 Final Closure 2026-08-06. Stage 6 remains NOT STARTED.

## STAGE5-051 ? Order Item and Specification Contracts

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-050 = DONE
**Module:** tmp-order-management (+ migration)

### Goal

???????? ????????? Order Item ? Specification Line ? Order Intake MVP: `externalPositionNumber`, `productQuantity`?`OrderedQuantity`, `color`, `lengthMm`, `lineQuantity`; ????????? ???????/???????? `consumptionNorm`; ????????? ???????? ???????????? DRAFT (ADR-030); ???????? domain, DTO, payload, Query API, validation, Flyway.

### Result

- Domain/API/payload/persistence/Query/UI contracts aligned with Spec §5.2?5.4 / §27 and ADR-030.
- Flyway `V9__order_intake_contracts.sql` applied; V8 upgrade preserves existing specification rows.
- `ORDER_APPROVE` rejects incomplete commercial data and lists missing fields.
- **Fix pass (2026-07-30):** Query API (`OrderDto`, `OrderSummaryDto`) allows nullable commercial fields for incomplete DRAFT per ADR-030; Flyway `V10__order_intake_constraints.sql` ? whole-number `ordered_quantity` CHECK constraints, `NUMERIC(19,6)` payload alignment; tests for incomplete DRAFT read/search and V10 constraints.
- Verification: `mvn -q -pl tmp-order-management test` ? PASS (264 unit); `mvn -q -pl tmp-order-management verify` ? PASS (264 unit + 57 IT); `Stage5OrderManagementArchitectureTest` ? PASS (24 rules).

---

## STAGE5-052 ? Manual Entry UI

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-051
**Module:** tmp-ui-shell

### Goal

?????? ???? MVP-????? ??????? ? ???????????? ? JavaFX UI ? ???????? ????????? ? ??????????.

### Required Context

- CONTEXT-MAP group `stage5-order-intake-manual-ui`;
- Spec §27.8;
- api.ui contracts ????? STAGE5-051;
- Order Item / Specification editors ? `tmp-ui-shell`.

### Forbidden context

- Import parser; Firebird; domain persistence adapters; Warehouse/Production.

### Files allowed to change

- `tmp-ui-shell` order item / specification FXML, Controller, ViewModel, messages, tests;
- control docs.

### Implementation steps

1. ????: ??????? ????? ???????, ?????????? ???????, ????, ????? ?? (optional), ?????????? ??????.
2. ??????????? ???????????? ???????????? read-only; ?????????????? ?????? draft.
3. UI validation (`lengthMm` empty?null; `<=0` error).
4. ??????? labels/messages.
5. JavaFX/controller tests.

### Acceptance criteria

- [x] ?????? ???? ??????? ?? ?? ?????????, ??? ??????;
- [x] `lengthMm` ??????????;
- [x] ??? orientation UI;
- [x] ??? ?????? repository ??????? ?? UI.

### Required tests

ViewModel + Controller FX tests for draft edit / approved read-only / validation.

### Required documentation updates

WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.

### Stop conditions

????????? STAGE5-051 ?? ??????; UI invents fields not in API.

---

## STAGE5-052A ? Imported Draft Item Commercial Contract

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-052
**Module:** tmp-order-management (+ migration V11; minimal tmp-ui-shell)

### Goal

????????? incomplete DRAFT (ADR-030) ?? ???????????? ???? ???????: `productCode` ? `name` ????? ???????? ????????????? (`null`) ? ??????? ? `DRAFT`; placeholders ?????????; ????? `ORDER_ITEM_REVISION_APPROVE` ???? ???????????; ???????????? ??????? ?????? ??????. ??????? ???????? (?? STXT-???????????).

### Required Context

- CONTEXT-MAP group `stage5-order-intake-contracts`;
- Spec §5.2, §6, §9, §15, §27.4?27.7; ADR-029, ADR-030;
- ItemCommercialData, OrderItem, drafts/payloads/DTO/Query/UI snapshot, revision approve, persistence, Flyway V11;
- minimal UI null-safe display for item editor.

### Forbidden context

- Import Core / STXT / FileChooser / Firebird / import metadata;
- Warehouse / Production / Cutting / Analytics / Stage 6.

### Files allowed to change

- `tmp-order-management` domain/API/payload/query/UI contracts/persistence/Flyway V11/tests;
- minimal `tmp-ui-shell` item editor null-safe mapping/tests;
- control docs; ADR-030; OMS §5.2 / §27.7.

### Acceptance criteria

- [x] DRAFT item may have null `productCode` and/or null `name` (no placeholders);
- [x] blank ? null; placeholders rejected;
- [x] revision approve lists missing «??? ???????» / «???????????? ???????»;
- [x] APPROVED/ACTIVE item cannot remain incomplete;
- [x] Query/UI snapshot/DTO tolerate null without NPE;
- [x] `JdbcOrderQueryReadAdapter.findOrderItem` SELECT includes `external_position_number` (same mapping as `findOrderItems`);
- [x] JDBC IT: incomplete DRAFT via `findOrderItem`/`findOrderItems` without SQLException/placeholders;
- [x] JDBC IT: aggregate + create/update payload round-trip preserve null commercial fields;
- [x] Flyway V11 allows NULL on item product_code/item_name and related payloads;
- [x] STAGE5-053 remains NOT STARTED.

### Required tests

Domain incompleteness + approve gate; draft/payload/DTO/snapshot; persistence round-trip; Flyway clean + V10?V11; UI null display; regression STAGE5-051/052; JDBC Query API + aggregate/payload round-trip ITs.

### Required documentation updates

STATUS, WORK-QUEUE, STAGE-5 manifest, IMPLEMENTATION-LOG, VERIFICATION-LOG, ADR-030, OMS.

### Stop conditions

Conflict with Constitution/ADR; need for STXT/import implementation.

### Result

- Item incomplete DRAFT (`productCode`/`name` nullable) aligned with ADR-030 / Spec §5.2 / §27.7.
- `ORDER_ITEM_REVISION_APPROVE` rejects missing «??? ???????» / «???????????? ???????»; specification still required.
- Flyway `V11__order_item_incomplete_draft_contract.sql`; Query/UI null-safe.
- Fix pass: `findOrderItem` SELECT aligned with `findOrderItems` (`external_position_number`); real JDBC round-trip ITs.
- Verification: `tmp-order-management` test+verify PASS; `tmp-ui-shell` test+verify PASS.

---

## STAGE5-053 ? Import Core

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-052A
**Module:** tmp-order-management

### Goal

Source-neutral import model, preview/validation, application service, ????????? confirmed import ????? ??????? services, ???????? ????????????? ??????, ?????????? ?????? ?? ?????????? ???????; ???????? ????????? ????????????? DRAFT ??? placeholders (ADR-030).

### Required Context

- CONTEXT-MAP group `stage5-order-import-core`;
- Spec §27.4?27.7; ADR-029, ADR-030;
- Order Management application/document services;
- security public API for actor identity (audit metadata).

### Forbidden context

- STXT byte parsing details (STAGE5-054); JavaFX; Firebird; direct JDBC inserts bypassing services.

### Files allowed to change

- `tmp-order-management` application/import (+ persistence for import metadata if needed);
- tests; control docs.

### Implementation steps

1. Source-neutral model + preview/error/warning types.
2. Validation rules (one order, quantities, length, no double multiply).
3. Preview path ? zero persistence.
4. Confirm path ? single transaction via existing create/update document flows; incomplete DRAFT commercial data allowed.
5. Existing orderNumber ? controlled conflict.
6. Import metadata (`sourceType`, file name, checksum, importedAt/By, orderId).
7. Integration tests (atomic success/rollback, duplicate, conflict, incomplete DRAFT).

### Acceptance criteria

- [x] Preview ?? ????? ? ??;
- [x] Confirm ?????????;
- [x] ???????????? ????? ?? merge;
- [x] Incomplete DRAFT without placeholders;
- [x] ??? SQL leakage ? user messages.

### Required tests

Application unit + PostgreSQL IT for atomicity, conflict, duplicate protection, incomplete DRAFT.

### Required documentation updates

WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.

### Stop conditions

??????? ?????? ?????? ?? ????????; ????????????? placeholder commercial values.

### Result

`STAGE5-053 = DONE`. Source-neutral Import Core: preview ??? persistence, opaque `PreparedOrderImportPlan` (?????? ????? preview), ????????? confirm ????? `ORDER_CREATE` / `ORDER_ITEM_CREATE` / `ORDER_ITEM_REVISION_UPDATE`, incomplete DRAFT (ADR-030), conflict/duplicate protection + confirm-time races, Flyway `V12__order_import_metadata.sql`. FIX pass: opaque plan, confirm races, rollback payload/processing, metadata length/path validation. `STAGE5-054` ???????? NOT STARTED.

---

## STAGE5-054 ? STXT File Adapter

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-053
**Module:** tmp-order-management

### Goal

???????? ???????: ?????????, ??????????? `" / "`, ?????????, decimal comma, ??, nullable length, ???? ????? ? ????? ? source-neutral model.

### Required Context

- CONTEXT-MAP group `stage5-order-import-stxt`;
- Spec §27.5; import model from STAGE5-053;
- fixture based on confirmed format.

### Forbidden context

- Persistence; Document post; JavaFX; Firebird.

### Files allowed to change

- adapter/parser classes + unit fixtures/tests under `tmp-order-management`;
- control docs.

### Implementation steps

1. Encoding detection Windows-1251 / UTF-8 / UTF-8 BOM.
2. Header alias mapping; required columns.
3. Row parse with structural delimiter; preserve `/` inside names.
4. Size normalization to `lengthMm`.
5. Multi-orderNumber rejection.
6. Parser unit tests + fixtures.

### Acceptance criteria

- [x] ??????? ?????? ?????? model/errors;
- [x] ?????? ?????? ????????????;
- [x] ??????????? header ? warning, ?? silent domain field.

### Required tests

Parser unit tests covering encoding, delimiter, size, multi-order, empty lines.

### Required documentation updates

WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.

### Stop conditions

Adapter writes DB or calls UI.

### Result

`STAGE5-054 = DONE`. `StxtFileAdapter` ? `OrderImportBatch` (SHA-256 checksum, file name as sourceReference). Encoding: Windows-1251 / UTF-8 / UTF-8 BOM. Delimiter `" / "`. Header aliases per Spec §27.5. Adapter validation without persistence. `STAGE5-055` remains NOT STARTED.

---

## STAGE5-055 ? Import GUI

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-052, STAGE5-054
**Module:** tmp-ui-shell (+ bootstrap wiring)

### Goal

UI ?????? ?????, preview, ??????/??????????????, confirm/cancel, ?????????, ???????? ????????????? ??????; ??? ?????????? ??????????.

### Required Context

- CONTEXT-MAP group `stage5-order-import-ui`;
- Spec §27.6; public import application API;
- `tmp-ui-shell`, bootstrap wiring.

### Forbidden context

- Parser internals; Firebird; direct repositories.

### Files allowed to change

- Import screen FXML/Controller/ViewModel/tests;
- bootstrap screen registration;
- control docs.

### Implementation steps

1. File chooser + preview binding.
2. Error/warning presentation (row/column/value/message).
3. Confirm/cancel; cancel leaves DB unchanged.
4. Conflict message for existing order.
5. FX/controller tests.

### Acceptance criteria

- [x] Confirm ?????? ????? preview;
- [x] Cancel ??? persistence;
- [x] ??? stack trace ????????????.

### Required tests

JavaFX/controller tests for preview/confirm/cancel/conflict.

### Required documentation updates

WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.

### Stop conditions

UI posts documents bypassing import service.

---

## STAGE5-056 ? Automated Verification

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-055
**Module:** multi-module verification

### Goal

?????? ?????????????? gate Order Intake + regression Stage 5: domain/document/persistence/parser/import/UI/architecture + package build + PackagingSmokeIT.

### Required Context

- CONTEXT-MAP group `stage5-order-intake-verification`;
- All Stage 5 Order Intake tests; architecture tests; packaging.

### Forbidden context

- New features; Stage 6; manual GUI execution by agent.

### Files allowed to change

- Test fixes only within Order Intake / Stage 5 scope;
- control docs.

### Implementation steps

1. Run module and reactor tests.
2. Fix only in-scope failures.
3. `mvn -Ppackage clean verify`; PackagingSmokeIT = 0 failures/errors/skipped.

### Acceptance criteria

- [x] All listed gates green;
- [x] PackagingSmokeIT executed successfully.
- [x] Verification matrix documented;
- [x] End-to-end Order Intake IT;
- [x] Packaging smoke: TMP start / login window / admin login / Import GUI open (no import);
- [x] Flyway V1?V12 clean + V11?V12 upgrade with application start.

### Required tests

As listed in Manifest §15 / Spec verification.

### Required documentation updates

VERIFICATION-LOG, IMPLEMENTATION-LOG, STATUS, WORK-QUEUE.

### Stop conditions

Failure outside Stage 5 scope; packaging broken.

---

## STAGE5-057 ? Manual GUI Smoke (Order Intake)

**Status:** DONE
**Stage:** 5
**Depends on:** STAGE5-056
**Module:** none (manual) / prior FIX REQUIRED: `tmp-ui-shell` + application UI quantity normalization

### Goal

???????????????? smoke Order Intake: ?????? ?????/???????/???????????? (linear + non-linear), ?????? preview/cancel/confirm, existing order, ????????? ????????, persistence after restart, ????????? Stage 5, ??????? ?????????. ????? PASS ? ????????? ???????? Stage 5 (?? ??????).

### Required Context

- CONTEXT-MAP group `stage5-order-intake-manual-smoke`;
- Packaged app; Spec §27 checklist; Manifest exit criteria.
- FIX REQUIRED (completed earlier): UI/application quantity validation path for commercial draft save.

### Forbidden context

- Agent launching TMP.exe; Stage 6; starting Stage 6 before Stage 5 exit criteria.
- Changing Order lifecycle / ACTIVE-DRAFT statuses as part of this smoke closure.
- Import Core; STXT Adapter; Domain; Persistence; Flyway (for documentary closure).

### Files allowed to change

- STATUS, WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG after user PASS/FAIL.
- FIX REQUIRED (already done): `tmp-ui-shell` / application UI quantity path ? **not** changed in documentary closure.

### Implementation steps

1. Prepare checklist for user.
2. Wait for user confirmation.
3. On PASS: close Stage 5 per Manifest §20; do not start Stage 6.
4. On SMOKE defect: fix UI/application validation; keep STAGE5-057 IN_PROGRESS until user reconfirm.

### Acceptance criteria

- [x] User PASS on Order Intake checklist (2026-08-03);
- [x] STAGE5-050 already DONE;
- [x] Stage 5 set DONE after this smoke PASS;
- [x] Stage 6 remains NOT STARTED;
- [x] `STAGE5-057-SMOKE-001` FIXED AND VERIFIED;
- [x] STAGE5-058 not started / not added as current task.

### Required tests

Manual GUI Smoke ? PASS (2026-08-03). Automated SMOKE-001 regression retained from FIX REQUIRED.

### Required documentation updates

Control docs after user PASS ? completed.

### Result

Manual GUI Smoke PASS (2026-08-03). Stage 5 core+intake closed pending post-closure `STAGE5-058`. Stage 6 = NOT STARTED.

### Stop conditions

User FAIL or incomplete smoke ? N/A (PASS recorded).

---

## STAGE5-058 ? Imported Order Lifecycle + Final STXT Contract

**Status:** DONE
**Stage:** 5 (post-closure improvement; Stage 5 Final Closure 2026-08-06)
**Depends on:** STAGE5-057
**Module:** `tmp-order-management` (primary); `tmp-ui-shell`; Flyway `V13`+`V14`

### Goal

??????????? ADR-031 **final** (uniform ACTIVE) **?** ????????? STXT Contract: block format `ORDER ? ITEM ? SPECIFICATION`; ????????? ??????? ? ????? ?????; ???? ??????/???????/????????????; ???????????? ?????; ?????????? `@`/`#`; ????????? `??.?.`; quantity = ????? ??????? ?? 1 ???????; ????? ?????? ?? `orderNumber`; ??? OrderOrigin/ImportMetadata/checksum storage ? ??? ?????? Stage 6.

### Required documents

- ADR-031 final (`TMP-Architecture-Decisions.md` v1.8);
- Order Management Specification **v1.5** ? §8, §9, §13, §27.6?27.10;
- Stage 5 Manifest §4, §7, §21?22;
- CONTEXT-MAP group `stage5-imported-order-lifecycle`;
- ADR-029/030 (??????? ????????; commercial gates ??????? ????).

### Required code context

- `OrderStatus`, `RevisionStatus`, CustomerOrder / OrderItem / OrderItemRevision;
- `DefaultOrderImportService` (+ ???????????? import metadata ? ? ????????/??????????);
- Document processors order/item/revision;
- UI editors (`tmp-ui-shell`) ? direct-edit gating ?? ??????? ACTIVE;
- Import IT / Query DTO contracts.

### Allowed code scope

- `tmp-order-management/**` (domain, application import/document, persistence, api, capability if needed);
- `tmp-ui-shell/**` ? read-only direct-edit ??? ?????? ACTIVE; Revision flow ???????????;
- Flyway **V13+** (OrderStatus.ACTIVE, RevisionStatus APPROVED?ACTIVE, drop/stop import_metadata);
- `tmp-architecture-tests/**` ??? ?????????????;
- control docs: STATUS, WORK-QUEUE, IMPLEMENTATION-LOG, VERIFICATION-LOG.

### Forbidden

- Stage 6/7 implementation;
- ?????????? OrderOrigin / creationSource / ImportMetadata / checksum registry / importedAt/By;
- ???????????? `OrderStatus.IMPORT`;
- ????????? ??????? «?????? ??? ???????????????? ACTIVE»;
- Firebird / merge / re-import-as-update;
- Git-???????? (????????????).

### Implementation requirements

1. `OrderStatus.ACTIVE`; manual path `DRAFT ? APPROVED ? ACTIVE` (`ORDER_ACTIVATE` ? Scope ??? follow-up ??? task-size).
2. `RevisionStatus`: ??????? `DRAFT | ACTIVE` (rename ? `APPROVED`).
3. IMPORT confirm: ???? TX ? Order/Item/Revision/Specification ACTIVE.
4. ???????/????????? checksum/`order_import_metadata` duplicate protection; ???????? ?????? `orderNumber` uniqueness.
5. Uniform ACTIVE: ?????? ??????? edit; ????????? ?????? ????? Revision (??? ?????? ACTIVE).
6. UI: direct-edit read-only ?? ??????? ACTIVE (?? ?? ?????? ????????).
7. Events/Query ??? origin fields; Warehouse/Production-ready ACTIVE ??? knowledge of import.
8. ADR-030 gates ?? ?????? approve ??? ?????????.

### Acceptance criteria

- [x] Import confirm ? ACTIVE ?? Order/Item/Revision/Spec;
- [x] ??? ???????? ????????? ACTIVE (manual vs import) ? domain/UI guards;
- [x] ??? OrderOrigin / import-metadata business protection;
- [x] ????? ?????? ?? ????????????? `orderNumber`;
- [x] ????? Revision ?? ACTIVE ????????? ????????????;
- [x] Manual ADR-030 path ??? ?????????;
- [x] Final STXT Contract: multi-order; name normalize; `@`/`#` skip; `??.?.`; quantity ??? ?????????;
- [x] ACTIVE import validation: order number/date/client; item productCode/name/quantity; spec code/name/unit/quantity;
- [x] Verification commands PASS; Stage 6 NOT STARTED; Scope ????????.

### Result

ADR-031 final + Final STXT Contract + Document approve/activate + parser FIX (SuperOkna block export). No ImportMetadata / sourceType / creationSource. STAGE5-058 Manual GUI Smoke = **PASS** (2026-08-06). Stage 5 = **DONE**. Stage 6 = **NOT STARTED**. Git by user only.

### Required tests

- Import IT: landing ACTIVE; rollback; orderNumber conflict; **???** checksum-duplicate path ??? ??????-???????;
- Domain: ACTIVE direct-edit rejected; Revision create?approve works for ACTIVE from both paths;
- Manual regression: incomplete DRAFT + approve gates;
- Query: public ACTIVE revision; no origin field;
- UI: ACTIVE direct-edit read-only;
- Architecture: adapter ?? ????? ???????? ????????.

### Verification commands

```bash
mvn -q -pl tmp-order-management -am test
mvn -q -pl tmp-architecture-tests -am test
mvn -q verify
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG; ???????? ????????????? Spec ??? ????????? event ????.

### Stop conditions

Conflict with ADR-031 final; verification failure outside Scope; start of Stage 6.

---

## Stage 5 ? FINAL CLOSURE

**Status:** DONE
**Date:** 2026-08-06
**Depends on:** STAGE5-057 DONE, STAGE5-058 DONE (+ Manual GUI Smoke PASS)

### Fixed status

| Item | Status |
|---|---|
| Stage 5 ? Order Management | DONE |
| STAGE5-057 | DONE |
| STAGE5-058 | DONE |
| Stage 6 | NOT STARTED |

### Delivered (summary)

Order Management: create order; create items; revisions; specifications; approve lifecycle.
Import: trusted STXT ? Import Core ? Approve flow ? uniform ACTIVE (Order/Item/Revision/Specification).
No ImportMetadata / sourceType / creationSource / separate import lifecycle.
STXT: multi-order file; Order?Item?Specification; qty = copies / norm per 1 copy (no multiply); `@`/`#` skip; `??.?.` ? `??.` with size moved to name.
ACTIVE: read-only; changes only via Revision N+1.

### Out of scope (unchanged / not started)

Code, schema, Import Core, STXT Adapter, UI not modified by this closure. Warehouse / Production / Cutting / Analytics / Stage 6 = NOT STARTED.

### Git

??? Git-???????? ????????? ????????????. Agent Git-??????? ?? ????????.

---

# Stage 6 ? Warehouse

**Status:** DONE
**Stage goal:** Implement Warehouse v1.0 strictly by `Warehouse-Specification.md` v1.3.

> Stage 6 implementation decomposition prepared. No Stage 6 production development started in this planning update.

## STAGE6-001 ? Warehouse module foundation

**Status:** DONE
**Stage:** 6
**Depends on:** Stage 5 = DONE
**Module:** `tmp-warehouse`

### Goal

??????? ?????? Warehouse capability ? ??????? module boundaries.

### Required Context

- `docs/development-control/stages/STAGE-6-WAREHOUSE.md`
- `docs/TMP/TMP_Initial_Documents/architecture/11-Warehouse/Warehouse-Specification.md`
- `docs/TMP/TMP_Initial_Documents/architecture/TMP-Architecture-Overview.md`
- `tmp-*-api` public contracts (read-only)

### Mutable files

- `tmp-warehouse/**`
- root build/module descriptor files (?????? ??????????? ?????? ??????)
- `docs/development-control/STATUS.md`
- `docs/development-control/WORK-QUEUE.md`
- `docs/development-control/IMPLEMENTATION-LOG.md`
- `docs/development-control/VERIFICATION-LOG.md`

### Completion criteria

- warehouse module ????????? ? ?????????????;
- ???????? package boundaries: domain/application/infrastructure/api;
- cross-module dependencies ????????????? Architecture rules.

### Tests

- module compile/test command;
- architecture tests for module boundaries.

### Blocker resolution

- Verification executed with local Maven at `C:\Program Files\JetBrains\IntelliJIdea2025.2\plugins\maven\lib\maven3\bin\mvn.cmd`.

## STAGE6-002 ? Warehouse domain model

**Status:** DONE
**Stage:** 6
**Depends on:** STAGE6-001
**Module:** `tmp-warehouse`

### Goal

??????????? ???????? ??????: `Warehouse`, `StorageCell`, `StockPosition`, `WarehouseOperation`, `WarehouseMovement`.

### Required Context

- `Warehouse-Specification.md` sections 1-10, 20-21
- `TMP-Code-Quality-Standards.md`
- existing domain patterns from prior stages (read-only)

### Mutable files

- `tmp-warehouse/src/main/**/domain/**`
- `tmp-warehouse/src/test/**/domain/**`
- `STATUS.md`, `WORK-QUEUE.md`, `IMPLEMENTATION-LOG.md`, `VERIFICATION-LOG.md`

### Completion criteria

- ?????????? ???????????? ????????????? ? ??????;
- ????????? ?????? ??????? `StockPosition` ??? `WarehouseOperation`;
- `WarehouseMovement` immutable.

### Tests

- domain unit tests for invariants and state transitions.

## STAGE6-003 ? Database schema

**Status:** DONE
**Stage:** 6
**Depends on:** STAGE6-002
**Module:** `tmp-warehouse`

### Goal

???????? persistence schema ??? Warehouse v1.0.

### Required Context

- `Warehouse-Specification.md` sections 5-10, 19
- `TMP-Database-Specification.md`
- existing migration conventions

### Mutable files

- `tmp-warehouse/src/main/resources/db/**`
- `tmp-warehouse/src/main/**/persistence/**`
- `tmp-warehouse/src/test/**/persistence/**`
- control docs (`STATUS.md`, `WORK-QUEUE.md`, logs)

### Completion criteria

- ???????/????? ??? warehouse core model ???????;
- ??????????? ?? negative quantity ? referential integrity ???????????;
- migration ???????? ? test profile.

### Tests

- migration/integration persistence tests.

## STAGE6-004 ? Stock Position

**Status:** DONE
**Stage:** 6
**Depends on:** STAGE6-003
**Module:** `tmp-warehouse`

### Goal

??????????? lifecycle ? ??????? `StockPosition`.

### Required Context

- `Warehouse-Specification.md` sections 6-8
- STAGE6-002 domain contracts

### Mutable files

- `tmp-warehouse/**/domain/**`
- `tmp-warehouse/**/application/**`
- related tests
- control docs

### Completion criteria

- `StockPosition` ???????????? ??????????? warehouse/cell/material/state/quantity;
- ????????????? ?????????? ??????????;
- reservation link ?? ???????? stock.

### Tests

- unit + service tests for stock rules.

## STAGE6-005 ? Warehouse Movement

**Status:** DONE
**Stage:** 6
**Depends on:** STAGE6-004
**Module:** `tmp-warehouse`

### Goal

??????????? ???????????? ?????? `WarehouseMovement`.

### Required Context

- `Warehouse-Specification.md` section 9
- STAGE6-003 schema

### Mutable files

- `tmp-warehouse/**/domain/**`
- `tmp-warehouse/**/persistence/**`
- `tmp-warehouse/**/application/**`
- related tests and control docs

### Completion criteria

- ?????? ????????? ??????????/????????? ??????? movement;
- update/delete movement ?????????;
- ???????? ?????????????????? ??? ??????.

### Tests

- persistence integration tests;
- application tests for movement creation.

## STAGE6-006 ? Warehouse Operation

**Status:** DONE
**Stage:** 6
**Depends on:** STAGE6-005
**Module:** `tmp-warehouse`

### Goal

??????? orchestration `WarehouseOperation` ??? ???????????? write path.

### Required Context

- `Warehouse-Specification.md` section 10
- STAGE6-004 and STAGE6-005 outputs

### Mutable files

- `tmp-warehouse/**/application/**`
- `tmp-warehouse/**/domain/**`
- `tmp-warehouse/**/api/**`
- related tests and control docs

### Completion criteria

- write-???????? ?????? ????? operation service;
- validation + stock update + movement creation ? ????? ????????;
- ?????? bypass stock mutation ???????????.

### Tests

- application service tests;
- transaction boundary integration tests.

## STAGE6-007 ? Receipt

**Status:** DONE
**Stage:** 6
**Depends on:** STAGE6-006
**Module:** `tmp-warehouse`

### Goal

??????????? ???????? ??????????? `Receipt`.

### Required Context

- `Warehouse-Specification.md` section 12
- STAGE6-006 operation contracts

### Mutable files

- `tmp-warehouse/**/application/**`
- `tmp-warehouse/**/domain/**`
- `tmp-warehouse/**/api/**`
- tests and control docs

### Completion criteria

- ??????????? ??????????? ??????? ????? `WarehouseOperation`;
- ??????????? `WarehouseMovement`;
- supplier/procurement data ? scope ?? ???????????.

### Tests

- receipt unit and integration tests.

## STAGE6-008 ? Move

**Status:** DONE
**Stage:** 6
**Depends on:** STAGE6-007
**Module:** `tmp-warehouse`

### Goal

??????????? ?????????? ??????????? `Move` ????? storage cells.

### Allowed context

- `Warehouse-Specification.md` section 13.1
- STAGE6-006 operation contracts

### Mutable files

- `tmp-warehouse/**/application/**`
- `tmp-warehouse/**/domain/**`
- `tmp-warehouse/**/api/**`
- tests and control docs

### Completion criteria

- ??????? ????? ???????? ??? ????????? ?????? ??????????;
- ?????????? ???????? ??? source/destination;
- ?????? move ??? ?????????? ???????.

### Tests

- move operation tests including insufficient stock.

## STAGE6-009 ? Transfer

**Status:** DONE
**Stage:** 6
**Depends on:** STAGE6-008
**Module:** `tmp-warehouse`

### Goal

??????????? ???????????? transfer ? ?????????? `IN_TRANSIT`.

### Allowed context

- `Warehouse-Specification.md` section 13.2
- STAGE6-006 operation contracts

### Mutable files

- `tmp-warehouse/**/application/**`
- `tmp-warehouse/**/domain/**`
- `tmp-warehouse/**/api/**`
- tests and control docs

### Completion criteria

- ??????????? flow: ship (`AVAILABLE -> IN_TRANSIT`) ? receive (`IN_TRANSIT -> AVAILABLE`);
- movement history ????????? ??? ?????;
- ?????????? ?????????? ?????????.

### Tests

- transfer workflow integration tests.

## STAGE6-010 ? Consumption

**Status:** DONE
**Stage:** 6
**Depends on:** STAGE6-009
**Module:** `tmp-warehouse`

### Goal

??????????? ???????? `Consumption` ?? ????? ?? Production.

### Allowed context

- `Warehouse-Specification.md` sections 14-15
- production public contracts (read-only)

### Mutable files

- `tmp-warehouse/**/application/**`
- `tmp-warehouse/**/domain/**`
- integration adapters and tests
- control docs

### Completion criteria

- consumption ????????? ??????? ?????? ????? operation flow;
- source of truth ?? "what/how much" ???????? ? Production;
- movement ????????? ???????????.

### Tests

- consumption unit/integration tests with production-like requests.

## STAGE6-011 ? Inventory

**Status:** DONE
**Stage:** 6
**Depends on:** STAGE6-010
**Module:** `tmp-warehouse`

### Goal

??????????? inventory/adjustment ???????? v1.0.

### Allowed context

- `Warehouse-Specification.md` sections 11, 19
- existing stock/movement rules

### Mutable files

- `tmp-warehouse/**/application/**`
- `tmp-warehouse/**/domain/**`
- `tmp-warehouse/**/api/**`
- tests and control docs

### Completion criteria

- inventory reconciliation ???????????? `StockPosition` ????? operation;
- adjustment ??????? auditable movements;
- negative stock rules ?? ??????????.

### Tests

- inventory and adjustment integration tests.

## STAGE6-012 ? Public API

**Status:** DONE
**Stage:** 6
**Depends on:** STAGE6-011
**Module:** `tmp-warehouse-api`, `tmp-warehouse`

### Goal

??????????? ??????????? ????????? API Warehouse.

### Allowed context

- `Warehouse-Specification.md` section 17
- API patterns from existing capabilities

### Mutable files

- `tmp-warehouse-api/**`
- `tmp-warehouse/**/api/**`
- contract tests and control docs

### Completion criteria

- ???????? ?????????: stock query, availability check, reservation link, execute operation;
- API ?? ?????????? ?????????? persistence ??????;
- backward compatibility ?????? Stage 6 preserved.

### Tests

- api contract tests;
- integration tests for main endpoints/services.

## STAGE6-013 ? Security integration

**Status:** DONE
**Stage:** 6
**Depends on:** STAGE6-012
**Module:** `tmp-warehouse`, `tmp-security`

### Goal

????????????? Warehouse ? Security capability permissions.

### Allowed context

- `Warehouse-Specification.md` section 18
- security public contracts and existing permission model

### Mutable files

- `tmp-warehouse/**/security/**`
- `tmp-security/**` (?????? ??????????? extension points)
- security tests and control docs

### Completion criteria

- permissions `WAREHOUSE_*` ?????????? ? ????????? ? read access;
- unauthorized access correctly denied;
- audit/reasonable error responses preserved.

### Tests

- security integration tests;
- authorization tests per operation type.

## STAGE6-014 ? UI

**Status:** DONE
**Stage:** 6
**Depends on:** STAGE6-013
**Module:** `tmp-ui-shell`

### Goal

???????? ??????? UI ??? Warehouse v1.0 ???????? ? ????????? ????????.

### Allowed context

- `Warehouse-Specification.md` sections 11-18
- UI architecture constraints from prior stages
- public API contracts from STAGE6-012

### Mutable files

- `tmp-ui-shell/**/warehouse/**`
- shared UI components (???????)
- ui tests and control docs

### Completion criteria

- UI ????????? stock view + ???????? v1.0 ?? scope Stage 6;
- UI ?? ???????? business logic ??????;
- ??????/permission states ???????????? ?????????.

### Tests

- UI viewmodel/component tests;
- integration tests with mocked warehouse API.

---

## Stage 6 ? Detailed Implementation Queue (Normalized)

> ???? ???? ???????? ?????????? ???????? ???????????? Stage 6 ? ???????? ??????? ???????? ??????????.

### STAGE6-001
- **ID:** `STAGE6-001`
- **Status:** DONE
- **????????:** Warehouse Module Foundation
- **????:** ??????? ??????? ?????? Warehouse ??? ??????-??????.
- **????????:** ??????????? ??????, ????????? ??????? ? ??????????? ? ??????.
- **Required Context:** `STAGE-6-WAREHOUSE.md`, `STAGE-6-WAREHOUSE-CONTEXT-RULES.md`, `Warehouse-Specification.md`, `TMP-Architecture-Overview.md`
- **Allowed Files:** `tmp-warehouse/**`, root module descriptors, `docs/development-control/*`
- **Forbidden Scope:** ?????? ??????; Production; Cutting Optimization; ?????????? Order Management ??????
- **Implementation Steps:** ??????? ?????? -> ??????? package boundaries -> ?????????? ? ?????? -> ???????????????? control docs
- **Verification:** module compile PASS; architecture boundaries PASS
- **Tests:** unit smoke; module integration smoke

### STAGE6-002
- **ID:** `STAGE6-002`
- **Status:** DONE
- **????????:** Warehouse Domain Model
- **????:** ??????? `Warehouse`, `Storage Cell`, `Stock Position`, `Warehouse Operation`, `Warehouse Movement`.
- **????????:** ?????????? ???????? ????????, value objects ? ??????????.
- **Required Context:** `Warehouse-Specification.md` (§1-10, §20-21), `TMP-Code-Quality-Standards.md`, `STAGE-6-WAREHOUSE-CONTEXT-RULES.md`
- **Allowed Files:** `tmp-warehouse/src/main/**/domain/**`, `tmp-warehouse/src/test/**/domain/**`, `docs/development-control/*`
- **Forbidden Scope:** ?????????? ?????? Production/Cutting/Order Management
- **Implementation Steps:** ??????? ???????? -> ????????????? ?????????? -> ?????????? ???????? ?????????
- **Verification:** invariants PASS; mutation rules PASS
- **Tests:** unit domain tests; integration domain-service tests

### STAGE6-003
- **ID:** `STAGE6-003`
- **Status:** DONE
- **????????:** Warehouse Database
- **????:** ??????? schema, migrations, tables.
- **????????:** ?????? persistence-???? ??? Warehouse core.
- **Required Context:** `Warehouse-Specification.md` (§5-10, §19), `TMP-Database-Specification.md`, migration conventions
- **Allowed Files:** `tmp-warehouse/src/main/resources/db/**`, `tmp-warehouse/**/persistence/**`, `tmp-warehouse/src/test/**/persistence/**`, `docs/development-control/*`
- **Forbidden Scope:** ???????? ????????? ?? ?? ????????? Warehouse
- **Implementation Steps:** ?????????????? ?????? -> constraints -> migrations -> wiring persistence
- **Verification:** migration apply PASS; schema constraints PASS
- **Tests:** migration tests; persistence integration tests

### STAGE6-004
- **ID:** `STAGE6-004`
- **Status:** DONE
- **????????:** Stock Position
- **????:** ??????????? ???????? ???????? ? ????????? ????? Operation.
- **????????:** ?????????? ?????? ???????? ? ???????? ?????? ???????.
- **Required Context:** `Warehouse-Specification.md` (§6-8), outputs `STAGE6-002..003`, context rules
- **Allowed Files:** `tmp-warehouse/**/domain/**`, `tmp-warehouse/**/application/**`, `tmp-warehouse/**/persistence/**`, `docs/development-control/*`
- **Forbidden Scope:** `RESERVED` stock state; direct stock mutation; complex reservation logic
- **Implementation Steps:** ??????????? stock model -> ????????? ? operation path -> ??????? direct writes
- **Verification:** stock lifecycle PASS; operation-only mutation PASS
- **Tests:** unit stock rules; integration stock operation tests

### STAGE6-005
- **ID:** `STAGE6-005`
- **Status:** DONE
- **????????:** Warehouse Movement
- **????:** ??????????? immutable history.
- **????????:** ??????? ????????? ???????? ? ????????? ????? ???????????? ??????.
- **Required Context:** `Warehouse-Specification.md` (§9), outputs `STAGE6-003..004`
- **Allowed Files:** `tmp-warehouse/**/domain/**`, `tmp-warehouse/**/application/**`, `tmp-warehouse/**/persistence/**`, `docs/development-control/*`
- **Forbidden Scope:** update/delete ??? movement
- **Implementation Steps:** ?????????? movement model -> ????????????? ????????? ? operation -> ????????? ?????????/????????
- **Verification:** immutability PASS; movement-on-change PASS
- **Tests:** unit immutability tests; integration movement history tests

### STAGE6-006
- **ID:** `STAGE6-006`
- **Status:** DONE
- **????????:** Warehouse Operation
- **????:** ??????????? ???????? ???????? ? ????????.
- **????????:** ?????? write path ??? ????????? ?????????.
- **Required Context:** `Warehouse-Specification.md` (§10), outputs `STAGE6-004..005`
- **Allowed Files:** `tmp-warehouse/**/application/**`, `tmp-warehouse/**/domain/**`, `tmp-warehouse/**/api/**`, `docs/development-control/*`
- **Forbidden Scope:** ????? operation orchestration
- **Implementation Steps:** operation command model -> validations -> stock + movement execution
- **Verification:** operation flow PASS; validation handling PASS
- **Tests:** unit validation tests; integration transaction tests

### STAGE6-007
- **ID:** `STAGE6-007`
- **Status:** DONE
- **????????:** Receipt
- **????:** ??????????? ???????? ???????????.
- **????????:** ?????????? ???????? ????? `WarehouseOperation`.
- **Required Context:** `Warehouse-Specification.md` (§12), outputs `STAGE6-006`
- **Allowed Files:** `tmp-warehouse/**/application/**`, `tmp-warehouse/**/domain/**`, `tmp-warehouse/**/api/**`, `docs/development-control/*`
- **Forbidden Scope:** supplier/procurement/price logic
- **Implementation Steps:** receipt request -> operation execution -> movement creation
- **Verification:** stock increase PASS; movement persisted PASS
- **Tests:** unit receipt tests; integration receipt tests

### STAGE6-008
- **ID:** `STAGE6-008`
- **Status:** DONE
- **????????:** Move
- **????:** ??????????? ?????????? ???????????.
- **????????:** ??????????? ????? ???????? ??? ????????? ?????? ??????????.
- **Required Context:** `Warehouse-Specification.md` (§13.1), outputs `STAGE6-006`
- **Allowed Files:** `tmp-warehouse/**/application/**`, `tmp-warehouse/**/domain/**`, `tmp-warehouse/**/api/**`, `docs/development-control/*`
- **Forbidden Scope:** transfer/WMS ??????
- **Implementation Steps:** move command -> source validation -> source/destination updates + movement
- **Verification:** quantity conservation PASS; insufficient stock rejection PASS
- **Tests:** unit move tests; integration move workflow tests

### STAGE6-009
- **ID:** `STAGE6-009`
- **Status:** DONE
- **????????:** Transfer
- **????:** ??????????? ???????????? transfer.
- **????????:** ??? ?????: ship ? receive ????? `IN_TRANSIT`.
- **Required Context:** `Warehouse-Specification.md` (§13.2), outputs `STAGE6-006`
- **Allowed Files:** `tmp-warehouse/**/application/**`, `tmp-warehouse/**/domain/**`, `tmp-warehouse/**/api/**`, `docs/development-control/*`
- **Forbidden Scope:** advanced logistics ? ?????????????
- **Implementation Steps:** ship stage -> receive stage -> audit movement for both stages
- **Verification:** `AVAILABLE -> IN_TRANSIT -> AVAILABLE` PASS
- **Tests:** unit transition tests; integration ship/receive tests

### STAGE6-010
- **ID:** `STAGE6-010`
- **Status:** DONE
- **????????:** Consumption
- **????:** ??????????? ????????.
- **????????:** Warehouse ????????? ???????? ?? ??????? ?????? Production.
- **Required Context:** `Warehouse-Specification.md` (§14-15), Production public API contracts (read-only), context rules
- **Allowed Files:** `tmp-warehouse/**`, production API contracts (read-only), `docs/development-control/*`
- **Forbidden Scope:** ??????? Production; ????????? Cutting Optimization
- **Implementation Steps:** consumption command -> availability validation -> stock decrease + movement
- **Verification:** consumption flow PASS; production ownership preserved PASS
- **Tests:** unit consumption tests; integration production-like input tests

### STAGE6-011
- **ID:** `STAGE6-011`
- **Status:** DONE
- **????????:** Inventory / Adjustment
- **????:** ??????????? inventory ? adjustment v1.0.
- **????????:** ???????? ?????? ? ????????????? ???????? ? ???????.
- **Required Context:** `Warehouse-Specification.md` (§11, §19), outputs `STAGE6-004..006`
- **Allowed Files:** `tmp-warehouse/**/application/**`, `tmp-warehouse/**/domain/**`, `tmp-warehouse/**/api/**`, `docs/development-control/*`
- **Forbidden Scope:** batch/fifo/fefo ? ??????? ?????????????????? ?????????
- **Implementation Steps:** inventory command -> adjustment command -> movement ????????
- **Verification:** reconciliation PASS; audit traceability PASS
- **Tests:** unit inventory/adjustment tests; integration inventory workflow tests

### STAGE6-012
- **ID:** `STAGE6-012`
- **Status:** DONE
- **????????:** Reservation Information Link
- **????:** ??????????? ?????????????? reservation ?????.
- **????????:** Reservation link ??? ????????? `Stock Position`.
- **Required Context:** `Warehouse-Specification.md` (§8, §17), outputs `STAGE6-004..006`
- **Allowed Files:** `tmp-warehouse/**/application/**`, `tmp-warehouse/**/domain/**`, `tmp-warehouse/**/api/**`, `tmp-warehouse/**/persistence/**`, `docs/development-control/*`
- **Forbidden Scope:** ???????? `RESERVED` stock state; complex reservation engine
- **Implementation Steps:** reservation link model -> create/query link use-cases -> guard against stock mutation
- **Verification:** reservation link PASS; no stock or movement mutation PASS
- **Tests:** unit reservation tests; integration reservation use-case tests

### STAGE6-013
- **ID:** `STAGE6-013`
- **Status:** DONE
- **????????:** Public API
- **????:** ??????????? ??????????? Public API.
- **????????:** API ??? stock, availability, reservation link ? execution ????????.
- **Required Context:** `Warehouse-Specification.md` (§17), `TMP-Architecture-Overview.md`, outputs `STAGE6-006..012`
- **Allowed Files:** `tmp-warehouse-api/**`, `tmp-warehouse/**/api/**`, API tests, `docs/development-control/*`
- **Forbidden Scope:** ????????? internal persistence/domain ???????
- **Implementation Steps:** contracts -> adapters/controllers -> error mapping
- **Verification:** API contracts PASS; integration behavior PASS
- **Tests:** unit contract tests; integration API tests

### STAGE6-014
- **ID:** `STAGE6-014`
- **Status:** DONE
- **????????:** Security Integration
- **????:** ????????????? Warehouse ? Security capability.
- **????????:** ?????????? `WAREHOUSE_*` permissions.
- **Required Context:** `Warehouse-Specification.md` (§18), security public contracts, outputs `STAGE6-013`
- **Allowed Files:** `tmp-warehouse/**/security/**`, allowed `tmp-security/**` extension points, security tests, `docs/development-control/*`
- **Forbidden Scope:** ????????? security core ??? extension points
- **Implementation Steps:** permission mapping -> operation/api guards -> auth error alignment
- **Verification:** authorized PASS; unauthorized denied PASS
- **Tests:** unit permission tests; integration authorization tests

### STAGE6-015
- **ID:** `STAGE6-015`
- **Status:** DONE
- **????????:** Warehouse UI
- **????:** ??????????? ??????? UI Warehouse.
- **????????:** UI ??? ????????? ???????? ? ???????? v1.0 ????? Public API.
- **Required Context:** `Warehouse-Specification.md` (§11-18), UI architecture rules, outputs `STAGE6-013..014`
- **Allowed Files:** `tmp-ui-shell/**/warehouse/**`, limited shared UI components, UI tests, `docs/development-control/*`
- **Forbidden Scope:** ??????-?????? ?????? ? UI; ?????? ?????? ? ?????????? warehouse ????????
- **Implementation Steps:** screens/viewmodels -> API integration -> permission/error states
- **Verification:** UI scenarios PASS; permission/error state PASS
- **Tests:** unit/viewmodel tests; integration UI tests

## STAGE6-016 ? Warehouse UI + Security Roles UI final UX fix

**Status:** DONE
**Stage:** 6
**Depends on:** STAGE6-015
**Module:** `tmp-ui-shell` (primary); additive Public API catalogue methods in `tmp-warehouse` only as required for create warehouse/cell via API (no DB bypass)

### Goal

????????? UX Warehouse UI ? Security Roles UI ?? ??????????? ?????? ???????? Stage 6: ???????? ??????/?????, ?????????? ?????? ?????? UUID, Transfer Receive, ?????? ????? ?????????, ??????? Inventory, layout Roles.

### Required documents

- `Warehouse-Specification.md` (§5, §11?§18);
- user Stage 6 final UX fix brief (this task);
- Security Roles UI existing contracts (no Security model/PermissionId changes).

### Required code context

- `tmp-ui-shell/**/warehouse/**`;
- `tmp-ui-shell/**/roleadmin/**`;
- `com.tmp.warehouse.api.WarehouseApi`;
- `WarehouseCatalogRepository` / `JdbcWarehouseCatalogRepository` (existing insert/list cells).

### Allowed code scope

- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/screen/warehouse/**`;
- `tmp-ui-shell/src/main/resources/com/tmp/ui/shell/screen/warehouse/**`;
- `tmp-ui-shell/src/test/java/com/tmp/ui/shell/screen/warehouse/**`;
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/screen/roleadmin/**`;
- `tmp-ui-shell/src/main/resources/com/tmp/ui/shell/screen/roleadmin/**`;
- `tmp-ui-shell/src/test/java/com/tmp/ui/shell/screen/roleadmin/**`;
- `tmp-warehouse/src/main/java/com/tmp/warehouse/api/WarehouseApi.java` (additive catalogue create/list only);
- `tmp-warehouse/src/main/java/com/tmp/warehouse/application/DefaultWarehouseApi.java`;
- `tmp-warehouse/src/main/java/com/tmp/warehouse/domain/repository/WarehouseCatalogRepository.java`;
- `tmp-warehouse/src/main/java/com/tmp/warehouse/persistence/JdbcWarehouseCatalogRepository.java` (wire port methods);
- `tmp-warehouse/src/test/java/com/tmp/warehouse/**` tests for additive API;
- `docs/development-control/*`.

### Forbidden

- ????????? ???????? ?????? Warehouse / Security;
- ????????? PermissionId / Security ??????;
- ????????? ?? / Flyway;
- ????? ????? ?????? JDBC ?? UI;
- Git ????????;
- ????????????? ??????????? ??? UX fix.

### Implementation requirements

- Warehouse: create warehouse + create/list cells via Public API; ComboBox for warehouse/cell on operation forms; Transfer Receive; remove duplicate nav buttons; simple Inventory section without model expansion.
- Roles: fixed min-height roles table, selectable rows, permissions below in scrollable area.

### Acceptance criteria

- [x] ????? ??????? ????? ? ?????? ????? UI (Public API);
- [x] UUID-???? ???????? ??????????? ???????? ?? Receipt/Move/Transfer/Consumption/Adjustment/Stock;
- [x] Transfer Receive ????????;
- [x] ??????????? ?????? ????????? ??????? (???????? ????? ????);
- [x] Roles: ??????? ????? ?????????, permissions ????;
- [x] `mvn test` ? `mvn package` PASS.

### Required tests

- Warehouse workbench ViewModel tests (create, dropdowns, transfer receive);
- Roles UI selection/layout regression tests;
- Warehouse API / architecture tests.

### Verification commands

```bash
mvn test
mvn package
```

### Documentation updates

- WORK-QUEUE;
- STATUS;
- IMPLEMENTATION-LOG;
- VERIFICATION-LOG.

---

## STAGE6-017 ? Warehouse structure permissions security fix

**Status:** DONE
**Stage:** 6
**Depends on:** STAGE6-016
**Module:** `tmp-warehouse` (security catalogue + Public API guards); `tmp-ui-shell` (UI permission checks); `tmp-bootstrap-app` (Security Admin ensure)

### Goal

???????? Capability ??? ?????????? ????????? ?????????? (????? / ??????) ? ??????? UI/API create ?????????? ???????, ?? ????? operation permissions.

### Required documents

- `Security-Specification.md` (PermissionId format);
- `Warehouse-Specification.md` (§18);
- user Stage 6 final security fix brief.

### Allowed code scope

- `tmp-warehouse/src/main/java/com/tmp/warehouse/security/**`;
- `tmp-warehouse/src/main/java/com/tmp/warehouse/application/DefaultWarehouseApi.java` (permission guards only);
- `tmp-warehouse/src/test/java/com/tmp/warehouse/**` related tests;
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/UiShellScreens.java`;
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/screen/warehouse/**`;
- `tmp-ui-shell/src/test/java/com/tmp/ui/shell/screen/warehouse/**`;
- `tmp-bootstrap-app/src/main/java/com/tmp/bootstrap/WarehouseAdminNavigationAccessEnsure.java`;
- `tmp-bootstrap-app/src/test/java/com/tmp/bootstrap/WarehouseAdminNavigationAccessEnsureTest.java`;
- `docs/development-control/*`.

### Forbidden

- Warehouse Domain / Operation Engine / Stock Position / Movement / Transfer / Consumption / Reservation;
- ????????? ???????????? operation permission codes;
- Git ????????.

### Implementation requirements

- Register structure capabilities: `warehouse.warehouse.{view,create,update,delete}` and `warehouse.storage-cell.{view,create,update,delete}` (hyphen required by PermissionId);
- Gate `createWarehouse` / `createStorageCell` on create permissions (API + UI);
- Roles list receives new permissions via Capability sync (no Flyway);
- Keep operation permissions unchanged.

### Acceptance criteria

- [x] 8 structure capabilities registered;
- [x] create warehouse/cell requires structure create permissions;
- [x] operator with `stock.view` + `receipt.create` cannot create warehouse;
- [x] structure admin create/delete flags visible in ViewModel;
- [x] existing operation permissions unchanged;
- [x] no Flyway migration (permissions via Capability sync).

### Verification commands

```bash
mvn -pl :tmp-warehouse,:tmp-ui-shell,:tmp-bootstrap-app -am test
```

### Documentation updates

- WORK-QUEUE;
- STATUS;
- IMPLEMENTATION-LOG;
- VERIFICATION-LOG.

---

# Stage 7 ? Production

> **??????????? ? ????????? ????? ????? ??????? Stage 7:** `docs/development-control/stages/STAGE-7-PRODUCTION.md` ? Production Specification **v2.4**. ??????? ????????? ? `CONTEXT-MAP.md` ? «Stage 7 ? Production Context». Start Gate PASSED (`STAGE7-000`). Atomicity = ADR-036. ???????????? ?????? ???? ?????? `IN_PROGRESS`. Git-???????? ????????? (????????? ????????????).

## STAGE7-000 ? Stage 7 Start Gate and Release/Consumption atomicity proof

**Status:** DONE
**Stage:** 7
**Depends on:** Stage 6 = DONE
**Module:** documentation + `tmp-document-engine` test-only

### Goal

???????? ??????????? multi-document orchestration ? ????? ????????? ACID-??????????, ??????? ADR-036, ??????? `BLK-STAGE7-RELEASE-CONSUMPTION-ATOMICITY` ? ?????? Stage 7 Start Gate ??? Production implementation.

### Required documents

- Constitution ???????? 15, 18, 19, 21, 28;
- ADR-035; Document Engine Specification; Production Spec §21; STAGE-7 Manifest; BLOCKERS.md.

### Allowed code scope

- `tmp-document-engine/src/test/**` only;
- architecture/control documentation listed in the Start Gate brief.

### Forbidden

- Production implementation;
- Warehouse business rewrite;
- Platform Core changes;
- Saga / eventual consistency / 2PC;
- Git commit / push.

### Acceptance criteria

- [x] REQUIRED ambient TX confirmed in code and IT;
- [x] success + rollback-on-second-document + after-commit cases PASS;
- [x] ADR-036 Accepted; DE Spec v1.2; Production Spec v2.2 §21;
- [x] blocker RESOLVED; Start Gate PASSED; Stage 7 implementation 0%.

### Verification commands

```bash
mvn -pl :tmp-document-engine -am verify
mvn validate
mvn -pl :tmp-architecture-tests -am test
```

---

## STAGE7-000A ? Restore Green Reactor Baseline

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-000
**Module:** `tmp-warehouse` (test-only)

### Goal

????????? ????????? pre-existing Stage 6 Warehouse test debt ? ???????????? green reactor baseline ?? ?????? Production implementation task.

### Required documents

- Warehouse Specification v1.6;
- Material Reference / Unit Of Measure sections;
- Warehouse Public Query / Application-Document contracts.

### Allowed code scope

- `tmp-warehouse/src/test/**` only (known failing tests);
- control docs.

### Forbidden

- Production implementation;
- Warehouse product code changes (unless real defect ? blocker);
- ?????????? assertions ???? green;
- Git.

### Scope (known debt only)

- `WarehouseSchemaFlywayTest`;
- `WarehouseReceiptServiceIntegrationTest`;
- `WarehouseApiIntegrationTest`.

### Acceptance criteria

- [x] 2 failures + 3 errors reproduced and root-caused;
- [x] fixes are test-only aligned with current schema/UoM/API model;
- [x] `mvn -pl :tmp-warehouse -am test` PASS;
- [x] full reactor `mvn test` PASS;
- [x] no new OPEN blocker.

### Verification commands

```bash
mvn -pl :tmp-warehouse -am test
mvn test
mvn verify
```

---

## STAGE7-000B ? Warehouse Production Integration Readiness

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-000A
**Type:** pre-implementation corrective / Stage 6 integration readiness
**Module:** `tmp-warehouse`, `tmp-architecture-tests`, `tmp-bootstrap-app` (bootstrap wiring only), `tmp-ui-shell` (test fakes only)

### Goal

??????? ?????????? Warehouse readiness defects ????? ?????? Production implementation task: green reactor `mvn verify`, ??????????? public Query/Command boundaries, exact MaterialReference availability, Transfer draft lifecycle, Consumption command boundary ??? ADR-036.

### Required documents

- Warehouse Specification v1.6;
- Production Specification v2.2 §11, §13?§15, §21;
- TMP Constitution (capability ownership; Public Query API; document-driven mutation; atomicity);
- ADR-003, ADR-004, ADR-019, ADR-035, ADR-036.

### Required code context

- `com.tmp.warehouse.api.WarehouseQueryApi`;
- `com.tmp.warehouse.api.WarehouseCommandApi`;
- `com.tmp.warehouse.api.WarehouseApi` (Stage 6 UI aggregate only);
- `DefaultWarehouseApi`, `WarehouseOperationEngine`, `WarehouseTransferService`, `WarehouseConsumptionService`;
- `MaterialReference`, `MaterialReferenceRepository`, `StockPositionRepository`;
- existing Warehouse API/integration tests.

### Allowed code scope

- `tmp-warehouse/**` (public API split, SpotBugs fix, transfer draft, tests);
- `tmp-architecture-tests/**` (Warehouse boundary ArchUnit);
- `tmp-bootstrap-app/**` (MaterialReferenceDisplayPort wiring via public API only);
- `tmp-ui-shell/src/test/**` (WarehouseApi test fakes);
- control docs.

### Forbidden

- `tmp-production` creation;
- Production domain/documents/persistence/UI;
- Stage 8;
- ????????? Production Specification;
- ????????? ADR-033?036;
- Git.

### Acceptance criteria

- [x] 4 SpotBugs NP ? `WarehouseOperationEngine` ????????? ??? suppressions;
- [x] `mvn verify` PASS (full reactor);
- [x] `WarehouseQueryApi` read-only; mutating operations ? `WarehouseCommandApi`;
- [x] Stage 6 UI ???????? ????? `WarehouseApi`;
- [x] availability ?? `materialReferenceId` / `MaterialIdentityRequest`;
- [x] variant isolation + legacy path separation;
- [x] Transfer: create draft ? send ? receive; draft ?? ?????? stock;
- [x] Consumption ????? `WarehouseCommandApi.consume`; outer TX join ????????;
- [x] ArchUnit ????????? cross-capability imports Warehouse internals;
- [x] `BLK-STAGE7-WAREHOUSE-INTEGRATION-READINESS` RESOLVED;
- [x] STAGE7-001 = READY.

### Verification commands

```bash
mvn -pl :tmp-warehouse -am test
mvn -pl :tmp-warehouse -am verify
mvn -pl :tmp-architecture-tests -am test
mvn test
mvn verify
```

---

## STAGE7-000C ? Warehouse Transfer Integrity

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-000B
**Type:** pre-implementation corrective
**Module:** `tmp-warehouse`

### Goal

??????? correctness defects Transfer lifecycle: exactly-once receive, positive Transfer quantity, logical transfer status, ? ????????????? 1 template ? N Warehouse lines ??? STAGE7-010.

### Required documents

- Warehouse Specification v1.7;
- Production Specification v2.2 §13 (grouping only; spec not changed);
- ADR-036 (REQUIRED / no REQUIRES_NEW).

### Allowed code scope

- `tmp-warehouse/**` (Transfer context, receive once, quantity, status, tests);
- Warehouse Specification v1.6 ? v1.7 (invariants only);
- control docs (`WORK-QUEUE`, `STATUS`, `IMPLEMENTATION-LOG`, `VERIFICATION-LOG`).

### Forbidden

- `tmp-production`;
- Query/Command boundary redesign;
- MaterialReference availability redesign;
- Production Specification / ADR-033?036;
- Git.

### Acceptance criteria

- [x] ???? TRANSFER_SEND received ???????? ???? ???;
- [x] duplicate receive ?? ?????? stock ? ?? ??????? movement;
- [x] ??? transfer ?????? material: receive A ?? ?????????? IN_TRANSIT B;
- [x] concurrency ???????? transaction/database invariant;
- [x] failure receive ?? ????????? received marker;
- [x] transfer quantity = 0 rejected before persistence;
- [x] TransferStatus: DRAFT / SENT / RECEIVED;
- [x] STAGE7-010 ???????? logical grouping 1 template ? N lines.

### Verification commands

```bash
mvn -pl :tmp-warehouse -am test
mvn -pl :tmp-warehouse -am verify
mvn -pl :tmp-architecture-tests -am test
mvn test
mvn verify
```

---

## STAGE7-001 ? Production module foundation

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-000C
**Module:** `tmp-production` (new)

### Goal

??????? Maven-?????? Production capability ? package boundaries ? ???????????? ? reactor ??? ??????-?????? ???????.

### Required documents

- `STAGE-7-PRODUCTION.md` (planning domain 1);
- Production Specification v2.2 §1?§2;
- Database Specification (Schema per Module);
- root `pom.xml` conventions.

### Required code context

- root `pom.xml`;
- ???????????? capability modules ?????? ??? ??????? ?????????.

### Allowed code scope

- `tmp-production/**` bootstrap only;
- root reactor `pom.xml` (??????????? ??????);
- control docs (`STATUS`, `WORK-QUEUE`, `IMPLEMENTATION-LOG`, `VERIFICATION-LOG`).

### Forbidden

- domain aggregates; documents; processors; UI; Warehouse/OM/Cutting internals; Git.

### Implementation requirements

- ?????? ?????????????; ?????? domain/application/infrastructure/api ????????;
- ??????????? ?????? ?? ????????? API.

### Acceptance criteria

- [x] `tmp-production` ????????? ? reactor ? ?????????????;
- [x] package boundaries ????????????? Architecture rules;
- [x] Production business documents ??? ?? ???????????.

### Required tests

- module compile;
- architecture test: Production ?? ??????? ?? ?????????? ??????? ?????? Capability.

### Verification commands

```bash
mvn -pl :tmp-production -am test
mvn -pl :tmp-architecture-tests -am test
mvn test
mvn verify
```

---

## STAGE7-002 ? Production identifiers and item-owned state model

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-001
**Module:** `tmp-production`

### Goal

??????????? ?????????????? ? item-owned production state domain ??? persistence ? ??? ??????????.

### Required documents

- Production Spec v2.2 §3?§8;
- ADR-033.

### Allowed code scope

- `tmp-production/src/main/**/domain/**`;
- `tmp-production/src/test/**/domain/**`;
- `tmp-architecture-tests` (Stage7ProductionArchitectureTest typo fix only);
- control docs.

### Forbidden

- persistence; documents; Warehouse/OM writes; UI.

### Acceptance criteria

- [x] item-owned state model ????????????? spec;
- [x] order-level view ?? ???????? ??? ???????;
- [x] ??? Production Order entity.

### Verification commands

```bash
mvn -pl :tmp-production -am test
mvn -pl :tmp-architecture-tests -am test
mvn test
mvn verify
```

---

## STAGE7-003 ? Production persistence schema

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-002
**Module:** `tmp-production`, `tmp-infra-db` (Flyway only)

### Goal

??????? ????? `production` ? ??????? item-owned state / specification reference.

### Required documents

- Production Spec v2.2 persistence;
- Database Specification (Flyway, schema per module).

### Allowed code scope

- Flyway migration for `production` schema;
- Production persistence ports/adapters for state only;
- control docs.

### Forbidden

- document processors; Warehouse tables; OM tables.

### Acceptance criteria

- [ ] schema ??????????? Flyway;
- [ ] Production ?? ????? ? warehouse/order_management.

### Verification commands

```bash
mvn -pl :tmp-production,:tmp-infra-db -am test
```

---

## STAGE7-004 ? Production Launch document

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-003
**Module:** `tmp-production`

### Goal

?????????? whole-order Production Launch ????? Production-owned document ? processor.

### Required documents

- Production Spec v2.2 Launch / documents;
- Document Engine public API; ADR-028; DE Spec v1.2.

### Allowed code scope

- Production Launch payload/processor/application command;
- related tests;
- control docs.

### Forbidden

- Release/Consumption; Warehouse mutations; Cutting implementation.

### Acceptance criteria

- [ ] Launch ???????? item-owned state ? ????????????.

### Verification commands

```bash
mvn -pl :tmp-production -am test
```

---

## STAGE7-004A ? Order Management stable SpecificationId public contract alignment

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-003
**Module:** `tmp-order-management`, `tmp-infra-db` (Flyway only, when schema change required)

### Goal

???????? ??????????? Production-facing Order Management Public Query implementation ? ??? Accepted OM Specification v1.10: stable opaque `SpecificationId`, `getCurrentItemSpecification(orderItemId)` ? `getSpecificationById(specificationId)` ??? ???????????? RevisionNumber ? Production contract.

### Required documents

- Order Management Specification v1.10 (Production-facing read contract);
- Production Spec v2.2 §5?§6 (Specification Reference);
- ADR-033.

### Allowed code scope

- `tmp-order-management` public query API / read adapters;
- OM-owned Flyway migrations when stable `SpecificationId` persistence is missing;
- OM integration/contract tests;
- control docs.

### Forbidden

- Production domain changes;
- removal of OM internal Revision model;
- removal of existing revision/history queries still required by OM;
- Warehouse / Production / UI changes.

### Implementation requirements

1. Verify current OM schema/persistence for Specification identity.
2. Implement or expose stable opaque `SpecificationId` (reuse existing identifier if schema already provides one).
3. Provide public read contract:
   - `getCurrentItemSpecification(orderItemId)`
   - `getSpecificationById(specificationId)`
4. Return `SpecificationId` together with immutable Specification content.
5. Do not require Production consumers to pass RevisionNumber.
6. Preserve OM internal Revision lifecycle and history queries.
7. Add integration/contract tests proving Production-facing contract.

### Acceptance criteria

- [ ] OM Public Query exposes stable `SpecificationId` for current immutable Specification;
- [ ] `getSpecificationById` resolves fixed Specification without RevisionNumber;
- [ ] Production contract gap closed before STAGE7-005;
- [ ] OM Revision internals unchanged for OM-owned workflows.

### Verification commands

```bash
mvn -pl :tmp-order-management -am test
mvn -pl :tmp-architecture-tests -am test
```

---

## STAGE7-004B ? SpecificationId Stability Fix

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-004A
**Module:** `tmp-order-management`

### Goal

Fix critical defect: V24 migration used `md5()::uuid` (no version/variant bits) while Java uses `UUID.nameUUIDFromBytes()` (UUID v3 with version/variant bits). These produce different UUIDs for the same input, breaking SpecificationId stability.

### Solution

1. V25 corrective migration recalculates all `specification_id` values using UUID v3 bit manipulation matching Java.
2. `SpecificationIdMigrationConsistencyIT` ? integration tests proving SQL and Java produce identical UUIDs.
3. Flyway version assertions updated in existing tests.

### Acceptance criteria

- [x] Single canonical SpecificationId algorithm (Java `UUID.nameUUIDFromBytes()`);
- [x] Migration and Java produce identical UUID for same (orderItemId, revisionNumber);
- [x] SpecificationId stable after re-derivation;
- [x] `mvn verify` PASS.

### Verification commands

```bash
mvn verify
```

---

## STAGE7-005 ? Specification Reference freeze

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-004, STAGE7-004A
**Module:** `tmp-production`

### Goal

????????????? immutable Production Specification Reference (`SpecificationId`) ?? Launch ????? OM Public Query.

### Required documents

- Production Spec v2.2 Specification Reference;
- OM Public Query contract (`SpecificationId`).

### Allowed code scope

- Production Launch/state persistence for specification reference;
- OM public query usage only;
- tests; control docs.

### Forbidden

- Order Item Revision internals; mutating OM.

### Acceptance criteria

- [x] Launch ?????? Specification ?? Public Query ? ????????? `SpecificationId`.
- [x] Production Foundation frozen at Launch; post-launch reads use `getSpecificationById` only.
- [x] No specification content snapshot duplication (reference-only).
- [x] Domain owns freeze rules; repository only persists/restores.
- [x] Architecture tests enforce post-launch boundary.

### Verification commands

```bash
mvn -pl :tmp-production -am test
mvn -pl :tmp-architecture-tests -am test
mvn verify
```

---

## STAGE7-005A ? Whole-Order Production Launch Correction & Reactor Recovery

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-005
**Module:** `tmp-production`, `tmp-order-management` (Public Query only), `tmp-ui-shell` (test doubles)

### Goal

Corrective fix: whole-order Production Launch (one ACTIVE Order, N item lines, one document, one after-commit event) and restore green reactor baseline (UI shell OrderQueryService test doubles).

### Required documents

- Production Spec v2.2 Production Launch / Domain Events;
- OM Specification v1.10 Public Query API;
- ADR-017, ADR-019, ADR-020, ADR-033, ADR-036.

### Allowed code scope

- Production Launch command/service/processor/payload/event;
- OM read-only `getOrderForProduction` when required;
- `tmp-ui-shell` test doubles only;
- tests; control docs.

### Forbidden

- STAGE7-006+ features; Warehouse; Cutting; Material Check; git commit/push.

### Acceptance criteria

- [x] Whole-order Launch for ACTIVE Order with N items in one atomic document.
- [x] `OrderAcceptedIntoProduction` after-commit (not item-level `ProductionLaunched`).
- [x] Quantities and SpecificationId from OM only.
- [x] `tmp-ui-shell` compiles and tests PASS.
- [x] `mvn verify` BUILD SUCCESS.

### Verification commands

```bash
mvn -pl :tmp-order-management -am test
mvn -pl :tmp-production -am test
mvn -pl :tmp-ui-shell -am test
mvn -pl :tmp-architecture-tests -am test
mvn test
mvn verify
```

---

## STAGE7-006 ? Computed Order Production View

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-005A
**Module:** `tmp-production`

### Goal

??????????? order-level Production View ?? item-owned state.

### Required documents

- Production Spec v2.2 Production View.

### Allowed code scope

- query/application view;
- corrective Launch readiness contract (missing Specification vs no ACTIVE items);
- tests; control docs.

### Forbidden

- ???????? order-level production aggregate; UI; Warehouse; Material Check; Public API §18; STAGE7-007+.

### Acceptance criteria

- [x] view ???????????; stored state ???????? item-owned;
- [x] empty Production states ? NOT_ACCEPTED (?? MANUFACTURED / ?? AVAILABLE);
- [x] IN_PRODUCTION / MANUFACTURED / CANCELLED matrix ?? Spec §5.3;
- [x] Launch ????????? no ACTIVE items ? missing Specification ? ?????????? OrderItemId;
- [x] repository `findBySourceOrderId`; no order-level status table.

### Verification commands

```bash
mvn -pl :tmp-production -am test
mvn -pl :tmp-architecture-tests -am test
mvn test
mvn verify
```

---

## STAGE7-007 ? Material availability via Warehouse Query

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-005A, STAGE7-006
**Module:** `tmp-production`

### Goal

??????? ???????? ??????? ?????????? ????? Warehouse Public Query API.

### Required documents

- Production Spec v2.2 material availability;
- Warehouse Spec Public Query only.

### Required code context

- `com.tmp.warehouse.api.WarehouseQueryApi` (`checkAvailability`, `checkAvailabilityByLegacyArticle`, `getStockByMaterialReferenceId`);
- `WarehouseApi.MaterialIdentityRequest`.

### Allowed code scope

- Production application using `WarehouseQueryApi` only;
- tests; control docs.

### Forbidden

- `WarehouseCommandApi`; Warehouse document commands; stock mutation;
- imports `com.tmp.warehouse.application..`, `domain..`, `persistence..`, `security..`.

### Acceptance criteria

- [x] ???????? ?????? Warehouse Query.

### Verification commands

```bash
mvn -pl :tmp-production -am test
```

---

## STAGE7-008 ? Cutting Plan references 0..N

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-005
**Module:** `tmp-production` + Flyway V26 in `tmp-production` (production schema only)

### Goal

???????? 0..N Cutting Plan references by MaterialReference ??? ?????????? lifecycle Cutting Plan.

### Required documents

- Production Spec Cutting Plan links;
- ADR-034.

### Allowed code scope

- Production state fields/tables for CuttingPlanId links (production-owned schema only);
- Flyway migrations for `production` schema Cutting Plan link columns/tables;
- tests; control docs.

### Forbidden

- Cutting Optimization tables/schema;
- writes to Stage 8 schema;
- Cutting Plan Revision;
- Cutting lifecycle management;
- Warehouse/OM schema changes;
- Stage 8 runtime.

### Acceptance criteria

- [x] 0..N ?????? ?? ?????????;
- [x] Cutting Plan ? ????????????, ?? ???????? ?????? ???????.

### Verification commands

```bash
mvn -pl :tmp-production -am test
```

### Notes

- Default links empty; Launch without Stage 8 works.
- Material Check remains `planningSource = SPECIFICATION` even when a link id is present (no Cutting planning read yet).
- Post-launch association of existing CuttingPlanId ? see STAGE7-008A (PLANNED; not required for STAGE7-009).

---

## STAGE7-008A ? Cutting Plan Link Association Contract

**Status:** PLANNED
**Stage:** 7
**Depends on:** STAGE7-008
**Module:** `tmp-production`

### Goal

?????????? document-driven association ????????????? CuttingPlanId ? Production Item + MaterialReference ????? Launch, ??? ?????????? lifecycle Cutting Plan.

### Required documents

- Production Spec §5.2.1 / §17; ADR-034; Constitution document-driven mutations.

### Allowed code scope

- Production application/document contract for associating an existing opaque CuttingPlanId;
- tests; control docs.

### Forbidden

- Stage 8 runtime / Cutting lifecycle;
- Cutting Plan Revision;
- arbitrary repository mutation bypassing documents;
- UI (later Stage 7/8 UX task).

### Acceptance criteria

- [ ] document-driven association after Launch for IN_PRODUCTION item;
- [ ] at most one active link per material reference per Production Item;
- [ ] no Cutting ownership / lifecycle copied into Production.

### Verification commands

```bash
mvn -pl :tmp-production -am test
```

### Notes

- Required before UI may allow users to bind maps after Launch.
- STAGE7-009 does **not** depend on this task (template works with optional/empty link).

---

## STAGE7-009 ? Editable material transfer template

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-007, STAGE7-008
**Module:** `tmp-production`

### Goal

????????????? ?????? ??????????? ?????????? (Production-owned template, ?? ????????? ????????).

### Required documents

- Production Spec transfer template; ADR-035.

### Allowed code scope

- template model/application;
- tests; control docs.

### Forbidden

- ???????? Warehouse Transfer; stock mutation.

### Acceptance criteria

- [x] ?????? ?????????????;
- [x] ?????? ????? ???????????? MaterialReference ? CuttingPlanId ??? ????????????? ?????????;
- [x] Warehouse document ??? ?? ?????????.

### Verification commands

```bash
mvn -pl :tmp-production -am test
```

---

## STAGE7-010 ? Warehouse Transfer command integration

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-009
**Module:** `tmp-production`

### Goal

???????????? Warehouse-owned Transfer ????? Warehouse Application/Document commands.

### Required documents

- Production Spec transfer/receive;
- Warehouse Application/Document command contracts.

### Required code context

- `com.tmp.warehouse.api.WarehouseCommandApi` (`createTransferDraft`, `sendTransfer`, `receiveTransfer`, `getTransferStatus` via `WarehouseQueryApi`);
- Production Spec transfer/receive workflow;
- Production `MaterialTransferTemplate` / `MaterialTransferTemplateId` / `MaterialTransferTemplateService.findTemplateById`
  (STAGE7-009: persisted editable template; confirm only included lines with `requestedQuantity > 0`).

### Allowed code scope

- Production orchestrator calling `WarehouseCommandApi` / `WarehouseQueryApi`;
- Production-owned grouping/traceability for 1 template ? N Warehouse operation references;
- tests; control docs.

### Forbidden

- `WarehouseTransferService`, `WarehouseOperationEngine`, repositories;
- Warehouse table access; rewriting Warehouse Operation Engine;
- trusting arbitrary client material/quantity DTO without loading saved template by `MaterialTransferTemplateId`.

### Implementation requirements

Warehouse ???????? line-operation based:

```text
1 Production Material Transfer Template (Production-owned)
  ? 1 logical Production transfer reference (Production-owned grouping)
  ? 1..N Warehouse-owned transfer line/operation references
     (WarehouseCommandApi.createTransferDraft per included material line
      with requestedQuantity > 0)
```

???????????? ? UI ????? ???? ??????????? ??????. Production ?????? grouping/traceability (Order ID / template ID / line ? Warehouse operation id). Warehouse ?? ??????? Order ID.

Confirmation loads the saved template by `MaterialTransferTemplateId` and uses each included line's persisted `requestedQuantity` (not a client-rebuilt list).

### Acceptance criteria

- [x] Transfer ???????? Warehouse-owned;
- [x] Production ?? ????? Stock Position;
- [x] ??? ?????? ?????? ??????????????? Production template ???????????? ??? ???? ???????????????? ????????;
- [x] ??? ?????? included ?????? ? `requestedQuantity > 0` ??????????? Warehouse transfer reference;
- [x] Order ID / Production template ID ????????????????? ?? Production-owned ??????;
- [x] Warehouse operations ?? ?????????? Production-owned;
- [x] excluded template lines do not create Warehouse operations.
- [x] STAGE7-009 template save atomic (header+children) + real PostgreSQL rollback test;
- [x] explicit Storage Cell allocations validated via WarehouseQueryApi; no hidden picking policy;
- [x] createTransferDraft only (no send/receive); stock unchanged at confirm; DRAFT status;
- [x] idempotent confirm; edit blocked after CONFIRMED; optimistic expectedVersion.

### Verification commands

```bash
mvn -pl :tmp-production -am test
```

---

## STAGE7-011 ? Receipt confirmation initiation

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-010
**Module:** `tmp-production`

### Goal

??????? «??????????? ?????????» ?????????? Warehouse receive, ?? ???????? ????????? ?????? ? Production.

### Required documents

- Production Spec receipt confirmation; ADR-035.

### Required code context

- `com.tmp.warehouse.api.WarehouseCommandApi.receiveTransfer`;
- `com.tmp.warehouse.api.WarehouseQueryApi.getTransferStatus`.

### Allowed code scope

- Production application initiation of `WarehouseCommandApi.receiveTransfer`;
- tests; control docs.

### Forbidden

- Warehouse internals; stock writes from Production.

### Acceptance criteria

- [x] receive ????????? Warehouse-owned operation.
- [x] command ????????? ?????? Production logical transfer identity.
- [x] ??? Warehouse statuses ??????????? ?? mutations; DRAFT ?????????; SENT?receive; RECEIVED idempotent/skip.
- [x] multi-ref atomic REQUIRED TX; real PostgreSQL partial-failure rollback.
- [x] stored ref consistency vs Warehouse; no Production receipt SoT / Document / history.

### Verification commands

```bash
mvn -pl :tmp-production -am test
mvn -pl :tmp-warehouse -am test
mvn -pl :tmp-architecture-tests -am test
mvn test
mvn verify
```

---

## STAGE7-012 ? Production Release document and plan/fact

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-005
**Module:** `tmp-production`

### Goal

Production-owned Release document ? plan/fact ??????? ??? Warehouse Consumption orchestration.

### Required documents

- Production Spec §15;
- ADR-028; Document Engine public API.

### Allowed code scope

- Release payload/processor/state changes;
- tests; control docs.

### Forbidden

- Warehouse Consumption call; stock mutation.

### Acceptance criteria

- [x] Release ?????? plan/fact;
- [x] Warehouse Consumption ??? ?? ?????????? ? ???? ??????.
- [x] Durable Production-owned persistence (V29); processor full pre-validation; no standalone user releaseProducts.
- [x] `BLK-STAGE7-PARTIAL-RELEASE-PLAN` documented (partial-release plan formula absent from Accepted docs).

### Verification commands

```bash
mvn -pl :tmp-production -am test
```

---

## STAGE7-012A ? Partial Release Material Planning Contract

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-012
**Module:** documentation only (`tmp-production` contract)

### Goal

????????????? ??????????? ??????? cumulative proportional allocation material plan ??? partial/repeated Production Release; ??????? `BLK-STAGE7-PARTIAL-RELEASE-PLAN`; ?????????????? STAGE7-013.

### Required documents

- Production Specification (update to v2.3 §15.1.1);
- Order Management `Specification.lineQuantity` semantics;
- BLOCKERS.md; WORK-QUEUE.md; STATUS.md.

### Allowed code scope

- Production Specification v2.3;
- control docs only.

### Forbidden

- Production / Warehouse / OM Java implementation;
- DB migrations;
- STAGE7-013 orchestration;
- new ADR (business rule owned by Production Spec).

### Acceptance criteria

- [x] Production Specification v2.3 Accepted with §15.1.1;
- [x] cumulative formula, precision, final closure, examples documented;
- [x] `BLK-STAGE7-PARTIAL-RELEASE-PLAN` RESOLVED;
- [x] STAGE7-013 = READY;
- [x] Active blockers = NONE.

### Verification commands

```bash
git diff --check
mvn verify
```

---

## STAGE7-013 ? Atomic Release + Consumption orchestration

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-012A, STAGE7-010
**Module:** `tmp-production`

### Goal

Application-level use case ???????? Warehouse Consumption ? Production Release ? ????? ??????? ACID-?????????? (ADR-036).

### Required documents

- Production Spec v2.3 §15.1.1, §21;
- ADR-036; ADR-035;
- Document Engine Spec v1.2;
- Warehouse Application/Document Consumption command contract only.

### Required code context

- `com.tmp.warehouse.api.WarehouseCommandApi.consume`;
- Document Engine public API;
- outer application transaction (ADR-036).

### Allowed code scope

- Production application orchestrator calling `WarehouseCommandApi.consume` inside outer TX;
- integration tests of the orchestration boundary;
- control docs.

### Forbidden

- `WarehouseConsumptionService`, `WarehouseOperationEngine`, repositories;
- Production writing Warehouse tables;
- Saga / 2PC / REQUIRES_NEW compensation;
- rewriting Warehouse core;
- Platform Core changes.

### Acceptance criteria

- [x] outer TX: Consumption then Release POST;
- [x] failure of either rolls back both (PostgreSQL proof);
- [x] ownership preserved (Warehouse public API only);
- [x] `ReleaseProductsService` user-facing boundary; internal document gateway protected;
- [x] partial plan calculator per Spec v2.3 §15.1.1;
- [x] `ProductionReleased` event deferred to STAGE7-015.

### Verification commands

```bash
mvn -pl :tmp-production -am test
mvn -pl :tmp-document-engine -am test
mvn verify
```

---

## STAGE7-013A ? Release Preparation & Concurrency Correctness

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-013
**Module:** `tmp-production`

### Goal

Corrective closure for STAGE7-013 post-review gaps: preview without actual/cells, plan recomputed inside outer TX on locked state, reusable whole-order row-lock boundary, stronger internal Release gateway guard.

### Required documents

- Production Spec v2.3 §15, §15.1, §15.1.1, §15.2, §21, §24, §25;
- ADR-036;
- Document Engine Spec v1.2.

### Allowed code scope

- `PrepareReleaseCommand`, `ProductionOrderStateLockService`;
- `ReleaseProductsService` preview/confirm split;
- `ProductionOrderViewService.lockAllItemStates`;
- `ProductionItemStateRepository.findBySourceOrderIdForUpdate`;
- ArchUnit guard for `ProductionReleaseDocumentService`;
- integration/concurrency tests; control docs.

### Forbidden

- STAGE7-014 Cancellation feature;
- Domain Events / History / Security / UI;
- Warehouse internals;
- Saga / REQUIRES_NEW.

### Acceptance criteria

- [x] `prepareRelease` does not require actual usage or cell allocations;
- [x] preview `defaultActual = planned`; no Warehouse/Production mutation;
- [x] `releaseProducts` recomputes plan inside outer REQUIRED TX (no stale preview reuse);
- [x] whole-order PostgreSQL row lock (`FOR UPDATE`, deterministic order);
- [x] reusable locking boundary for future Cancellation;
- [x] concurrent Release tests (serialization, cumulative plan, over-release);
- [x] existing Consumption?Release rollback tests PASS;
- [x] ArchUnit blocks external dependency on `ProductionReleaseDocumentService`;
- [x] foreign material-line item membership regression retained;
- [x] STAGE7-014 unblocked ? READY.

### Verification commands

```bash
mvn -pl :tmp-production -am test
mvn -pl :tmp-document-engine -am test
mvn -pl :tmp-architecture-tests -am test
mvn test
mvn verify
git diff --check
```

---

## STAGE7-014 ? Production Cancellation

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-013A, STAGE7-005A
**Module:** `tmp-production`

### Goal

Whole-order Production Cancellation ????? Production-owned document.

### Required documents

- Production Spec cancellation.

### Allowed code scope

- cancellation document/processor/state;
- tests; control docs.

### Forbidden

- automatic material return; Warehouse stock writes.

### Acceptance criteria

- [x] ?????? ?????? ???????;
- [x] ????????? ????????????? ?? ????????????.

### Verification commands

```bash
mvn -pl :tmp-production -am test
```

---

## STAGE7-015 ? Production domain events

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-013, STAGE7-014
**Module:** `tmp-production`

### Goal

?????????? Production Domain Events ?????? ????? ????????? `TransactionalEventPublisher` after-commit ??? ???????, ??????????????? ????????????? document/processors.

### Required documents

- Production Spec §19;
- Document Engine Spec v1.2 after-commit;
- ADR-021.

### Allowed code scope

- event types + publisher usage in processors;
- tests; control docs.

### Forbidden

- import ?????????? ??????? Document Engine;
- using events as commands.

### Acceptance criteria

- [x] ??????? ????? commit;
- [x] rollback ?? ????????? ???????;
- [x] ??????? ???????: `OrderAcceptedIntoProduction`, `ProductionReleased`, `OrderProductionCancelled`.

### Verification commands

```bash
mvn -pl :tmp-production -am test
```

---

## STAGE7-015A ? Production Audit and History

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-007, STAGE7-010, STAGE7-011, STAGE7-013, STAGE7-014, STAGE7-015
**Module:** `tmp-production`

### Goal

??????????? Production-owned immutable audit/history ???????? ??????-???????? ???????? Production Spec §22 ? ?????? ??? ??????? ??????.

### Required documents

- Production Spec §22;
- ADR-021 (immutable event history principle);
- Security Specification ? ?????? ???????: Security Audit ? Production business history owner.

### Allowed code scope

- Production-owned append-only history store/adapter;
- platform primitives ??? ?????????? Production ownership;
- tests; control docs.

### Forbidden

- Security Audit as owner of Production business history;
- Analytics capability;
- cross-capability hidden storage without blocker;
- Warehouse/OM internal writes.

### Implementation requirements

???????????? ??????? ???????:

- ???????? ?????? ? ????????????;
- ???????? ??????????;
- ???????? ??????????? ?? Production;
- ????????????? ?????????;
- ??????;
- plan/fact deviation;
- ?????? ????????????.

History append-only / immutable. ?????????? ??????? ?? Order ID. Technical intermediate steps ?? ???????? ???????.

### Acceptance criteria

- [x] ???????? ???????? ???????????;
- [x] rollback ?? ????????? ?????? ???????? ??????;
- [x] ??????? ??????????? ??????? ?? Order ID;
- [x] ???????????????? technical intermediate steps ?? ???????? ???????;
- [x] plan/fact deviation ?????????? ? ??????? ???????.

### Verification commands

```bash
mvn -pl :tmp-production -am test
```

---

## STAGE7-016 ? Production security permissions

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-001
**Module:** `tmp-production`

### Goal

???????????????? Production permissions ? ???????????????? Warehouse permissions ??? ????????? ?????.

### Required documents

- Production Spec §20;
- Security public `PermissionId` contract.

### Allowed code scope

- capability permission contribution;
- tests; control docs.

### Forbidden

- Security core rewrite.

### Acceptance criteria

- [x] permissions ????????????? spec.

### Verification commands

```bash
mvn -pl :tmp-production -am test
```

---

## STAGE7-016A ? Production Public Query API

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-006, STAGE7-007, STAGE7-015A, STAGE7-016
**Module:** `tmp-production`

### Goal

??????????? read-only Production-facing Public Query contract (Production Spec §18.1).

### Required documents

- Production Spec §18;
- Security public authorization contract (`ProductionPermissions.PRODUCTION_VIEW` / `production.order.view`).

### Allowed code scope

- `com.tmp.production.api` read-only query interfaces + DTOs;
- query application services;
- contract/unit/integration tests;
- control docs.

### Forbidden

- create/update/post/cancel methods;
- persistence exposure in DTOs;
- internal Warehouse/OM/Cutting implementation access;
- stored order-level status as source of truth.

### Implementation requirements

??????????? ????????:

- `getOrderProductionView(orderId)`;
- `getItemProductionState(orderItemId)`;
- `getMaterialAvailabilityResult(orderId)`;
- `listProductionHistory(orderId)`.

History ???????? ?? Production-owned history. Order-level status ???????????.

### Acceptance criteria

- [x] API read-only;
- [x] DTO ?? ?????????? persistence;
- [x] history ?? Production-owned store;
- [x] permission `production.order.view` ????? Security contract (`ProductionPermissions.PRODUCTION_VIEW`);
- [x] contract/unit/integration tests PASS.

### Verification commands

```bash
mvn -pl :tmp-production -am test
```

---

## STAGE7-017 ? Production workbench UI

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-011, STAGE7-013, STAGE7-014, STAGE7-016, STAGE7-016A
**Module:** `tmp-ui-shell`

### Goal

??????? order-centric Production workbench ??? ??????-?????? ? UI.

### Required documents

- Production Spec UI/workflow;
- UI/UX screens rules.

### Allowed code scope

- `tmp-ui-shell` Production screens/viewmodels/fxml;
- Production public/application API usage;
- tests; control docs.

### Forbidden

- business logic in UI; direct repository access; Warehouse internals.

### Acceptance criteria

- [x] order-centric ?????;
- [x] ??? 6 ???????? ?????? ????????????: ??????? ? ????????????; ????????? ??????? ??????????; ??????? ??????????? ??????????; ??????????? ?????????; ????????? ???????; ???????? ???????????? ??????;
- [x] ????????? ?????? ???????????? lifecycle + permissions;
- [x] UI ?? ???????? business logic;
- [x] ??? ??????? ??????? ? repositories;
- [x] ??????? ?????? ???????????? ????? Production read contract;
- [x] Cutting Plan ???????????? ??? optional reference (Stage 8 ?? ?????????);
- [x] mutating actions ???? ????? application/documents.

### Post-review corrections closed with this task (STAGE7-016A)

- unresolved/ambiguous `totalAvailable = 0` (was incorrectly `requiredQuantity`);
- dead duplicate availability calculation removed from `CheckMaterialAvailabilityService`;
- magic Warehouse UUIDs removed from `ProductionAutoConfiguration`; scope via `tmp.production.warehouse.*` or explicit bean.

### Verification commands

```bash
mvn -pl :tmp-ui-shell,:tmp-production -am test
```

---


### Post-review corrective verification (2026-08-25)

**Status remains:** DONE

Targeted only (not full reactor):

```bash
mvn -pl :tmp-ui-shell -am -DskipTests compile
mvn -pl :tmp-ui-shell -am -Dsurefire.failIfNoSpecifiedTests=false -Dtest=ProductionWorkbenchViewModelTest,ProductionWorkbenchControllerFxTest,ProductionActionPolicyTest test
git diff --check
```

All PASS. STAGE7-017 post-review correction received targeted UI verification.
Full reactor regression and integration verification are intentionally deferred to STAGE7-018.

### Actual multi-cell correction (2026-08-25, supersedes docs-only pass)

**Status remains:** DONE

Prior corrective commit documented verification without UI code changes. This pass
implements real multi-cell Transfer (1..N) and Release (0..N) presentation models,
FXML allocation editors, and named multi-cell ViewModel tests.

Targeted verification PASS (24 tests). Full reactor NOT RUN ? STAGE7-018.

---

## STAGE7-018 ? Production integration tests with OM and Warehouse

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-013, STAGE7-011, STAGE7-014
**Module:** `tmp-production`

### Goal

Integration tests Launch/Transfer/Receipt/Release+Consumption ?????? ? ?????????? ??????????? OM ? Warehouse, ???? boundary test whole-order Production Cancellation.

### Required documents

- Production Spec integration;
- STAGE-7 Manifest exit criteria.

### Required code context

- `com.tmp.order.api.*` public Query contracts;
- `com.tmp.warehouse.api.WarehouseQueryApi`;
- `com.tmp.warehouse.api.WarehouseCommandApi`;
- Production orchestrators under test.

### Allowed code scope

- `tmp-production/src/test/**` integration tests;
- control docs.

### Forbidden

- new production features;
- imports Warehouse/OM application, domain, persistence internals.

### Acceptance criteria

- [x] Launch covered;
- [x] whole-order Launch rollback proven with real Document Engine + Production JDBC repository + PostgreSQL/Testcontainers (not only InMemoryRepository simulation);
- [x] Transfer covered;
- [x] Receipt covered;
- [x] Release+Consumption atomicity covered at Production boundary;
- [x] whole-order Production Cancellation covered (not unit-only);
- [x] OM/Warehouse ownership preserved;
- [x] final STAGE7-018 boundary integration tests use only OM/Warehouse **public** contracts (`com.tmp.order.api.*`, `com.tmp.warehouse.api.*`) and must not import Warehouse/OM application, domain, or persistence internals (existing STAGE7-010/011 low-level Postgres ITs that use Warehouse internals as fixtures remain allowed as interim transaction proofs only).

### Verification commands

```bash
mvn -pl :tmp-production -am verify
```

**Verification note (STAGE7-011):** `ConfirmMaterialTransferPostgresIT` / `ConfirmMaterialReceiptPostgresIntegrationTest` may use Warehouse internals for fixture construction. STAGE7-018 final public-boundary suite must not.

### Completion notes (2026-08-25)

Final public-boundary suite: `com.tmp.production.integration.publicboundary` ? `ProductionPublicBoundaryPostgresIT` (9 scenarios) + `PublicBoundaryImportGuardTest` + support composition/fault-injection helpers. OM fixture via `OrderImportService.preview/confirm`; Warehouse via `WarehouseCommandApi`; reads via `OrderQueryService`, `WarehouseQueryApi`, `ProductionQueryApi`/`ProductionApplicationApi`. Real PostgreSQL/Testcontainers, Document Engine, Production JDBC. STAGE7-017 deferred full reactor regression PASS. Full verification PASS: `mvn -pl :tmp-production -am test/verify`, `mvn -pl :tmp-ui-shell -am test`, `mvn -pl :tmp-architecture-tests -am test`, `mvn test`, `mvn verify`, `git diff --check`.

Test-support fixes during implementation: ProductionCapability stub for permission FK; OM UoM `"??."`; shared `ProductionLaunchPayloadHolder`; `PublicBoundaryRepositoryPorts` static forwarding for fault injection; Launch rollback `failOnSaveCount(2)`.

---

## STAGE7-019 ? Production architecture tests

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-001
**Module:** `tmp-architecture-tests`

### Goal

ArchUnit ??????? ?????? Production.

### Required documents

- ADR-003/004/019/028/036;
- STAGE-7 Manifest.

### Allowed code scope

- `tmp-architecture-tests` Production rules;
- control docs.

### Forbidden

- production business code.

### Acceptance criteria

- [x] Production ?? ??????? ?? ?????????? ??????? Warehouse/OM/Cutting;
- [x] UI ?? ???????? Production domain.

### Verification commands

```bash
mvn -pl :tmp-architecture-tests -am test
```

### Completion notes (2026-08-25)

STAGE7-019 ArchUnit closure in `Stage7ProductionArchitectureTest` (6 authoritative rules; 72 Stage 7 rules total). Production may depend on Warehouse/OM only via `com.tmp.warehouse.api` / `com.tmp.order.api`; Cutting internals forbidden; `tmp-ui-shell` must not depend on Production domain or any non-`com.tmp.production.api` Production package; Production has no JavaFX. Incremental feature rules retained. `mvn -pl :tmp-architecture-tests -am test` BUILD SUCCESS (tmp-architecture-tests 145 tests; Stage7 72/72). `git diff --check` clean. No production business code.

---

## STAGE7-020 ? Stage 7 final closure audit

**Status:** DONE
**Stage:** 7
**Depends on:** STAGE7-014, STAGE7-015, STAGE7-015A, STAGE7-016A, STAGE7-017, STAGE7-018, STAGE7-019
**Module:** documentation

### Goal

Closure audit Stage 7 ??? ??????? DONE ??? ???????? ????????.

### Required documents

- STAGE-7 Manifest exit criteria;
- Production Spec v2.4.

### Allowed code scope

- control docs; verification docs.

### Forbidden

- new features; Git.

### Acceptance criteria

- [x] exit criteria ?????????;
- [x] ??? OPEN blockers Stage 7.

### Verification commands

```bash
mvn verify
```

### Completion notes (2026-08-25)

Closure audit Stage 7 Production ???????? ?? HEAD `fac4e3d` + control-doc ?????????????. ????????? ?? ???? ? ??????: ownership (Production ??????? ?????? item state, ???????????, logical Material Transfer, Release, Cancellation, History, ???????????? permissions/API/UI metadata); ??? `ProductionOrder` ????????/???????/????????; Order Item ? ??????? ??????, whole-order UX; order-level Production status ??????????? (`OrderProductionViewCalculator` + posted Cancellation evidence), ??? persisted mutable order status; Specification freeze ?? Launch (`ProductionFoundation`, ?????? `getSpecificationById` ????? Launch); Cutting Plan links ? opaque 0..N, ??? lifecycle; material identity = article + normalized color + UoM, `lengthMm` ?? ????????????, UNRESOLVED ? AMBIGUOUS, first candidate ?? ??????????; availability = main + production, unresolved/ambiguous ? 0/0/0/deficit=required; read-only availability ?? ????? `MATERIALS_CHECKED`; Transfer ??????? ?????? Warehouse DRAFT ????? `WarehouseCommandApi`, 1 template line ? 1..N allocations ? SUM = requestedQuantity; Receipt ????? public Warehouse receive, ????????????; Release ? ??????? shared TX, lock ? validate ? plan ? allocations ? draft ? Consumption ? POST; partial plan ?? §15.1.1 (scale 6, HALF_UP, per spec line ?? ?????????); multi-cell Release 0..N ? SUM = actualQuantity; ???????? ?????? ?? ?????? ????????????; ????????? rollback ???????; concurrency ? ????? `ProductionOrderStateLockService` (`FOR UPDATE`, ????????????????? ???????) + ???????? overlap-????? PostgreSQL; Cancellation whole-order ? ??????????? releasedQuantity ? ??? ???????? ??????????; ??????? ?????? `publishAfterCommit`; History append-only (DB-???????? UPDATE/DELETE) ? ??? ?? ??????-??????????; ????? 7 permissions `<area>.<resource>.<action>` ??? legacy alias; Warehouse permissions ???????? Warehouse-owned; `ProductionQueryApi` read-only ? `production.order.view` ?? ????? downstream reads; DTO-only public boundary; Capability `production` ???????????? ???? PublicService; order-centric Workbench ? ?????? ?????????? ? ??? ??????-??????; final boundary suite ??? OM/Warehouse internals ?? ???????? PostgreSQL/Document Engine/Production JDBC; 72 Stage 7 ArchUnit ???????; Warehouse ids ?????? ?? `tmp.production.warehouse.*`; ??? MES ? ??? runtime-??????????? ?? Stage 8.

?????????? ?????? ???????????????? control docs: `CONTEXT-MAP.md` (Production Spec v2.2 ? v2.4 ? 3 ??????, Stage 7 ?????? NOT STARTED/0% ? DONE/100%, legacy `production.view` ? `production.order.view`) ? Stage 7 ????????? WORK-QUEUE (v2.3 ? v2.4). Production code ?? ?????????.

Full verification ?? ??????? HEAD: `mvn -pl :tmp-production -am test` PASS (tmp-production 334); `mvn -pl :tmp-ui-shell -am test` PASS (tmp-ui-shell 230); `mvn -pl :tmp-architecture-tests -am test` PASS (145; Stage7 72/72); `mvn test` PASS (1690); `mvn verify` PASS (1690 unit + 184 IT); `git diff --check` clean. Stage 7 = DONE / 100% (27/27). STAGE7-008A ???????? PLANNED post-launch ? ?? ????????? closure. Stage 8 = NOT STARTED.

---

## POST-CLOSURE PRODUCTION/Warehouse CORRECTION ? 2026-08-31

**Status:** DONE (corrective pass; not a new STAGE7 task)
**Stage:** 7 post-closure
**Base commit:** `2c7113b6d150f9f87218417b6828ac937be73f3e`
**Depends on:** STAGE7-020 (Stage 7 already closed)

### Goal

Finish and verify post-closure Production/Warehouse corrections from manual acceptance PROD-MANUAL-004/005/006/007 without reopening STAGE7-019/020 or starting Stage 8.

### Allowed code scope

- `tmp-ui-shell` Warehouse + Production UI/tests
- `tmp-production` public-boundary integration tests
- control docs

### Completion notes (2026-08-31)

- Restored manual Warehouse Transfer Send UI alongside DRAFT table.
- Permission normalization: VIEW reads drafts; TRANSFER sends.
- Extended public-boundary PostgreSQL proofs (same transfer ID lifecycle, 3+4+3 partial release, plan/fact deviation, zero actual, receipt lifecycle).
- JavaFX regression test for transfer allocation reselection visibility.
- Full reactor `mvn test` / `mvn verify` PASS on 2026-08-31. Stage 7 REMAINS DONE. Stage 8 NOT STARTED.

See `POST-CLOSURE-CORRECTION-2026-08-31.md` for full record.

---

# Stage 3.5 ? Warehouse Operational / UI

## STAGE-3.5.1 ? Warehouse Responsibility (User-Warehouse many-to-many)

**Status:** DONE
**Stage:** 3.5
**Depends on:** Stage 3.5.0
**Module:** tmp-warehouse (primary); test stubs in tmp-production / tmp-ui-shell; tmp-architecture-tests

### Goal

Foundation User-Warehouse responsibility many-to-many + operational scope guards (RBAC + responsibility). No new Warehouse UI.

### Acceptance criteria

- [x] Persistence relation + UNIQUE pair + V35 migration + compatibility backfill
- [x] Repository assign/remove/isResponsible/list*
- [x] Current user via AuthenticationService.currentSession()
- [x] assign/remove/listResponsible + listMyWarehouses API
- [x] Operational mutation guards; structural admin RBAC-only; no admin bypass
- [x] Global listWarehouses / checkAvailability unchanged
- [x] Targeted tests + architecture rule
- [x] Quick build + package + runtime smoke on tmp_gui_stage5

### Next on success

Stage 3.5.2 Transfer Document Foundation ? DONE (2026-09-08).

---

## STAGE-3.5.2 ? Warehouse Transfer Document Foundation

**Status:** DONE
**Stage:** 3.5
**Depends on:** Stage 3.5.1
**Module:** tmp-warehouse (primary); Production test doubles only; tmp-architecture-tests

### Goal

Additive Warehouse-owned multi-line Transfer Document foundation over Document Engine + typed payload. No stock mutation. Old one-line transfer APIs unchanged.

### Acceptance criteria

- [x] Document type `warehouse.transfer` + processor registration
- [x] Flyway V36 payload tables + document type seed
- [x] create/update/delete/get Transfer Document APIs
- [x] DRAFT-only edit; payload_revision CAS; POST refused atomically
- [x] RBAC + source responsibility (create/update/delete); source OR destination for read
- [x] Processor onDelete cleans payload; no stock mutation
- [x] Test-helper hardening (permitAll / unauthenticated moved out of main)
- [x] Targeted tests + architecture + quick build + package + runtime V36 smoke

### Next on success

Stage 3.5.3 ? Deferred Destination Cell at Receive = COMPLETE.
Stage 3.5.4 ? Automatic Source Routing + Source Cell Suggestion = COMPLETE.
Stage 3.5.5 ? Tasks / Operational Inbox = COMPLETE.
Stage 3.5.6 ? Physical Multi-Line Send = COMPLETE.
Stage 3.5.7 ? Shortfall / Continuation = COMPLETE (2026-09-08).
Stage 3.5.8 ? Partial Receive + Reject + Return = IN PROGRESS.
Stage 3.5.8.1 ? Settlement + Full Document Receive = COMPLETE (2026-09-09).
Stage 3.5.8.2 ? Partial Acceptance = COMPLETE (2026-09-09).
Stage 3.5.8.3 ? Reject + Return = COMPLETE (2026-09-09).

---

## STAGE-3.5.8.1 ? Settlement Foundation + Full Document Receive + Receiver Task

**Status:** DONE
**Stage:** 3.5
**Depends on:** Stage 3.5.7
**Module:** tmp-warehouse (primary); additive public API; no Production/UI feature work

### Goal

Enable full document-level receive of a POSTED Warehouse Transfer Document: settlement header, destination-cell allocations, TRANSFER_RECEIVE via Operation Engine, close on SETTLED, TRANSFER_RECEIPT inbox task for destination responsibility.

### Locked later decision (3.5.8.3)

Full reject MUST NOT auto-create continuation (RETURN_PENDING + return task only).

### Acceptance criteria

- [x] V41 settlement header + receipt settlement items + same-document FK
- [x] V41 backfill existing POSTED only (not DRAFT)
- [x] POST creates AWAITING_RECEIPT atomically
- [x] Full receive API with line?destination-cell allocations (multi-cell OK)
- [x] Exact line coverage required; partial/over rejected before mutation
- [x] Destination responsibility + warehouse.transfer.create
- [x] Deterministic sendAllocation?receive mapping; no TransferOperationContext claim
- [x] Legacy receiveTransfer blocked for document-managed sends
- [x] Document-managed getTransferStatus uses settlement (SETTLED?RECEIVED)
- [x] onClose invariant guard (SETTLED + conservation)
- [x] TRANSFER_RECEIPT task; take-in-work destination-scoped; clear on receive
- [x] Concurrent exactly-once; rollback mid-receive; 3.5.6/3.5.7 regression
- [x] No partial/reject/return/TRANSFER_RETURN/UI
- [x] Targeted tests + quick build + package + runtime V41 smoke

### Next on success

Stage 3.5.8.2 ? Partial Acceptance = COMPLETE (2026-09-09).
Stage 3.5.8.3 ? Reject + Return = COMPLETE (2026-09-09).

---

## STAGE-3.5.8.2 ? Partial Acceptance + RECEIVE_SHORTFALL + RETURN_PENDING

**Status:** DONE
**Stage:** 3.5
**Depends on:** Stage 3.5.8.1
**Module:** tmp-warehouse (primary); additive public API; no Production/UI feature work

### Goal

Allow partial document-level acceptance of a POSTED Warehouse Transfer Document: physical receive of accepted quantity only, RETURN_PENDING settlement, RECEIVE_SHORTFALL continuation DRAFT for remainder, RETURN_MATERIALS source task projection. Full reject remains Stage 3.5.8.3 (no auto-continuation on full reject).

### Locked later decision (3.5.8.3)

Full reject MUST NOT automatically create a continuation.

### Acceptance criteria

- [x] Full receive path unchanged (SETTLED + CLOSED; no continuation)
- [x] Partial accept: 0 < totalAccepted; per-line 0 <= accepted <= sent; over-receive rejected
- [x] Document-level accepted=0 / empty allocations rejected (full reject not implemented)
- [x] Original POSTED payload immutable; payloadRevision unchanged
- [x] Physical receive = accepted only; outstanding remains IN_TRANSIT
- [x] Settlement AWAITING_RECEIPT to RETURN_PENDING + ACCEPTED; revision +1
- [x] One RECEIVE_SHORTFALL continuation DRAFT (same route; new line IDs; no stock mutation)
- [x] Internal continuation factory; destination-only receiver may create continuation
- [x] Public source-responsibility create guard preserved
- [x] SHORTFALL and RECEIVE_SHORTFALL continuations remain independent
- [x] RETURN_MATERIALS task for source; take-in-work/takeover informational
- [x] No physical return / TRANSFER_RETURN / reject API / V42
- [x] Settlement findByDocumentIds genuine batch IN query
- [x] Real V40 to V41 Flyway upgrade IT
- [x] Targeted tests + quick build + package + runtime V41 smoke

### Next on success

Stage 3.5.8.3 ? Reject + Return = COMPLETE (2026-09-09).


## STAGE-3.5.8.3 ? Reject + Physical Return + Final Settlement

**Status:** DONE
**Stage:** 3.5
**Depends on:** Stage 3.5.8.2
**Module:** tmp-warehouse (primary); additive public API; compile-only Production/UI test stubs

### Goal

Complete post-send physical settlement: whole-document reject (no continuation), TRANSFER_RETURN physical return, conservation close, RETURN_MATERIALS completion.

### Locked decision

Full reject MUST NOT automatically create a continuation.

### Acceptance criteria

- [x] Explicit rejectTransferDocument + mandatory trimmed reason <=500
- [x] Destination responsibility + warehouse.transfer; rejectedBy from session
- [x] AWAITING_RECEIPT to RETURN_PENDING / REJECTED; no stock mutation; no continuation
- [x] V42 TRANSFER_RETURN CHECK + transfer_return_settlement_item
- [x] returnTransferMaterials default + exact override plan; source responsibility
- [x] Engine transferReturn (same-cell OK); settlement SETTLED preserving decision/metadata; document CLOSED
- [x] onClose accepted+returned=sent per sendAllocationId
- [x] Document-managed status corrective; receive/task Javadoc corrective
- [x] Concurrent reject/receive and return/return; rollback proofs
- [x] Targeted tests + architecture + quick build + package + runtime V42 smoke
- [x] No UI / no 3.5.9

### Next on success

Stage 3.5.9 — Production Material Requirement Refactor = COMPLETE.

---

## STAGE-3.5.9 — Production Material Requirement Refactor

**Status:** DONE
**Stage:** 3.5
**Depends on:** Stage 3.5.8.3
**Module:** `tmp-production` (+ Production Workbench UI)

### Goal

Replace Stage 7 active Material Transfer Template recommendation workflow with Production-owned Material Requirement DRAFT: selected Order Items → frozen Specifications → aggregated single `quantity` → master edit. Destination-only warehouse. No Warehouse routing/submit (3.5.10).

### Acceptance criteria

- [x] Domain: MaterialRequirement / Line / IDs / DRAFT status / exceptions
- [x] `ProductionDestinationWarehouse` (destination-only); no mainWarehouse in requirement workflow
- [x] Flyway V43 tables without source warehouse / recommendation / availability columns
- [x] Service: prepare + changeQuantity; fail closed on unresolved/ambiguous; no availableQuantity on prepare
- [x] Application API: prepare/change Material Requirement; transfer-template mutate methods removed
- [x] Availability/Release/config use ProductionDestinationWarehouse
- [x] UI: «Запросить материалы» + DRAFT panel (single quantity)
- [x] Unit + JDBC + Flyway + public-boundary + architecture + UI tests PASS
- [x] Package + runtime smoke V43; stock preservation
- [x] No Warehouse routing/submit (3.5.10)

### Corrective (2026-09-09) — concurrency + Warehouse reference boundary

**Status:** DONE
**Baseline HEAD:** `cafd797be06d736f3398ce03bed3ea4eafd247ef`

- [x] `expectedVersion` participates in `MaterialRequirementService.changeQuantity` (no facade `requireExpectedVersion` TOCTOU)
- [x] Real PostgreSQL concurrent changeQuantity: exactly 1 success / 1 optimistic conflict / version N+1
- [x] Sequential stale-version + quantity/line/requirement rejection tests
- [x] `WarehouseReferenceQueryApi` cross-capability read (no Warehouse user RBAC); Production adapter uses it for prepare
- [x] User-facing `WarehouseQueryApi.listWarehouses` / `listMaterialReferences` guards preserved
- [x] Production-only `production.transfer.create` can prepare/change; Warehouse catalogue still denied
- [x] No V44; Warehouse mutation deltas remain 0 on prepare/edit
- [x] Targeted verification + quick build + package + V43 launch smoke PASS

### Verification

See VERIFICATION-LOG Stage 3.5.9 corrective entry (2026-09-09).

### Next on success

Stage 3.5.10 — Requirement → Automatic Warehouse Tasks = COMPLETE.

---

## STAGE-3.5.10 — Requirement → Automatic Warehouse Tasks

**Status:** DONE
**Stage:** 3.5
**Depends on:** Stage 3.5.9 (+ corrective)
**Module:** `tmp-warehouse` (demand command) + `tmp-production` (Submit orchestration) + Production Workbench UI

### Goal

Submit a Production-owned Material Requirement DRAFT to Warehouse: automatic source routing, grouped DRAFT Transfer Documents, operational inbox `TRANSFER_PREPARATION` tasks, Requirement `SUBMITTED`. No physical stock mutation.

### Acceptance criteria

- [x] Warehouse-owned `WarehouseDemandCommandApi` (not user-facing; no `WarehouseResponsibilityGuard` / `warehouse.transfer`)
- [x] Reuse `MaterialSourceRoutingService`; document quantity = full demand (not routed quantity)
- [x] Route-all then create; one initial document per (requirementId, sourceWarehouseId)
- [x] NO_AVAILABLE_SOURCE fails closed (Requirement stays DRAFT, 0 docs)
- [x] Production `DRAFT → SUBMITTED` + `submittedAt`/`submittedBy`; SUBMITTED immutable
- [x] Submit `expectedVersion` on first submit; FOR UPDATE lock; idempotent SUBMITTED retry
- [x] One outer REQUIRED transaction; rollback proofs A/B/C
- [x] Flyway V44 Production-owned submission metadata + generated-document links + routing snapshot
- [x] UI «Отправить требование»; Production master needs `production.transfer.create` only
- [x] Generated DRAFT docs appear as ordinary `TRANSFER_PREPARATION`; Stage 3.5.7 shortfall unchanged
- [x] Targeted tests + architecture + UI + quick build + package + V44 launch smoke PASS

### Verification

See VERIFICATION-LOG Stage 3.5.10 entry (2026-09-10).

### Next on success

Stage 3.5.11 — Modern Остатки = COMPLETE
Stage 3.5.12 — История = COMPLETE

---
## STAGE-3.5.12 — История

**Status:** DONE
**Stage:** 3.5
**Depends on:** Stage 3.5.11 (+ 3.5.11A)
**Module:** `tmp-warehouse` (History Query API + JDBC read) + `tmp-ui-shell` (Warehouse Workspace History tab)

### Goal

Replace History tab placeholder with real read-only Warehouse History: completed physical operations/movements, filters, pagination, security — no new persisted history store.

### Acceptance criteria

- [x] Query API `listHistory` / `WarehouseHistoryFilter` / `WarehouseHistoryEntryView` / `WarehouseHistoryPage`
- [x] Server-side SQL over COMPLETED operations + movement deltas; Transfer docs via settlement + DocumentEngine numbers
- [x] Physical quantities only (send/receive/return); Reject creates no stock movement row
- [x] Filters: warehouse (+ ALL), period (default last 30 days), material search, operation type; pagination 50; newest first
- [x] Permission = existing `warehouse.stock.view`; responsibility-scoped; foreign warehouse denied
- [x] UI History pane: loading/empty/error, async stale-safe, refresh; no mutations
- [x] Migration NONE / Flyway V44; architecture + targeted tests + package + startup PASS
- [x] Manual acceptance deferred to Stage 3.5.15

### Verification

See VERIFICATION-LOG Stage 3.5.12 entry (2026-09-11).

### Next on success

Stage 3.5.13 — Warehouse Settings = COMPLETE
Stage 3.5.14 — Warehouse UI Polish = COMPLETE
Stage 3.5.15 — Final Warehouse Acceptance = NEXT / NOT STARTED

---
## STAGE-3.5.14 — Warehouse UI Polish

**Status:** DONE
**Stage:** 3.5
**Depends on:** Stage 3.5.13
**Module:** `tmp-ui-shell` (Workspace/Settings polish) + `tmp-warehouse` (Capability secondary nav; Settings auth/stock-safety tests)

### Goal

Unify Warehouse Workspace + Settings desktop UX before Final Acceptance — no new Warehouse business logic.

### Acceptance criteria

- [x] Empty states / terminology / task header document-status labels aligned to UI Standard wording
- [x] Primary/destructive button hierarchy (Передать / Принять / Вернуть / Отклонить)
- [x] Settings: cancel edit, empty cells message, «К складу» return navigation
- [x] Secondary legacy nav «Операции склада» → workbench; primary remains «Склад» Workspace
- [x] Stale-async / command-in-flight / existing Workspace regressions preserved
- [x] Commit `671044ce` Part A verification PASS (+ Settings auth/stock-safety corrective tests)
- [x] Migration NONE / Flyway V44; package + startup PASS; manual acceptance deferred to 3.5.15

### Verification

See VERIFICATION-LOG Stage 3.5.14 entry (2026-09-11).

### Next on success

Stage 3.5.15 — Final Warehouse Acceptance = **DONE** (PO 2026-12-28, 75/75 PASS)
Final Regression & Checkpoint (2026-09-28) = COMPLETE (targeted GREEN; empty-state fix; package+startup; STAGE-3.5-CHECKPOINT.md)
Final UX Corrective = COMPLETE (table Move dialog; Adjustment visual; Stocks ALL + auto-refresh; task qty formatRu; History actor V46; order-number composition; Write-off deferred)
Move dialog runtime wiring = COMPLETE (`WarehouseMoveDialogSupport.createMoveDialog`; toolbar+context → openMoveDialog; packaging stale-jar root cause)
Move dialog responsive layout = COMPLETE (VBox grow; dialog 1100×600 / min 880×450; sane column mins; Name takes free width; Write-off/Adjustment untouched)
Stocks UX corrective = COMPLETE
Stocks-centric UX = COMPLETE (operations from Остатки; legacy 4 screens removed)
Production acceptance-state corrective = COMPLETE
Warehouse-managed production destination = COMPLETE (Flyway V45)
Manual acceptance = READY FROM Склад → Задачи (createdAt + final columns + list-only dialog); then История / Остатки / Поступление
  (write-off OUT OF SCOPE this acceptance cycle)

---
## Warehouse Tasks final UX fix — route arrow + detail widths (2026-10-15)

**Status:** DONE (presentation-only; awaiting manual UI acceptance)
**Depends on:** Warehouse Tasks UX polish + global table borders
**Scope:** Fix `...` arrow (Text graphic + zero cell padding); widen Артикул/Цвет in task details; tooltips
**Verification:** See VERIFICATION-LOG 2026-10-15 final UX fix entry.
**Commit:** NONE

---
## Warehouse Tasks UX polish + global table borders (2026-10-14)

**Status:** DONE (presentation-only; awaiting manual UI acceptance)
**Depends on:** Warehouse Task Visual Standards / B3-MA-05
**Scope:** Kind dot+label; route arrow; Document column removed (kept in details); global table separators in `tmp-theme.css`
**Verification:** See VERIFICATION-LOG 2026-10-14 Warehouse Tasks UX polish entry.
**Commit:** NONE

---
## STAGE-3.5.15 — Final manual GUI acceptance (PO)

**Status:** DONE (PO 2026-12-28; **75/75 PASS** блоки A–H)
**Stage:** 3.5
**Depends on:** PILOT-RESET-001 DONE; `STAGE-3.5.15-MANUAL-ACCEPTANCE-CHECKLIST.md`
**Module:** documentation + manual GUI on `tmp_pilot`

**Goal:** Окончательная ручная приёмка Warehouse + Production + Order intake по критериям AC-01…AC-14.

**Acceptance criteria:**

- [x] PO выполнил все блоки A–H; **75/75 PASS**
- [x] Write-off redesign вне scope
- [x] STAGE-3.5.15 закрыта PO 2026-12-28

**Verification:** PO sign-off 2026-12-28; `mvn clean verify` — **DEFERRED** (не PASS, не блокирует приёмку).

---

## STAGE-3.5.15 — Final Regression & Checkpoint (Warehouse + Security Stabilization)

**Status:** DONE (stabilization); Stage 3.5.15 overall **DONE** (manual GUI PO 2026-12-28)
**Stage:** 3.5
**Depends on:** RBAC UX completion + Stage 3.5.15 Task Dialog / Adjustment / History
**Modules:** `tmp-ui-shell` (empty-state only); verification across warehouse/security/architecture
**Migration:** NONE

**Goal:** Find regressions, fix critical defects, confirm stability, prepare checkpoint — no new features.

**Acceptance criteria:**
- [x] Targeted Warehouse + Security + Architecture suites GREEN
- [x] Critical empty-state defect fixed (`tableEmptyMessage` vs status feedback)
- [x] Clean install + fresh package + startup PASS; DB business delta 0; Flyway V47
- [x] `docs/development-control/STAGE-3.5-CHECKPOINT.md` prepared
- [x] No commit / no push; Full reactor NOT RUN; Stage 3.5 remains IN PROGRESS

### Next on success

Manual confirmation of Stage 3.5 closure; then next module.

---
## STAGE-3.5.15 — Task Dialog controls + Adjustment reason/history + History warehouse codes/comments

**Status:** DONE (implementation); Stage 3.5.15 overall **DONE** (PO 2026-12-28)
**Stage:** 3.5
**Depends on:** Stage 3.5.15 Tasks creation timestamp + final column order
**Modules:** `tmp-ui-shell`, `tmp-warehouse`
**Migration:** V47 `warehouse.warehouse_operations.comment_text VARCHAR(1000) NULL`

**Goal:** Lock NEW task Cell/Quantity until Take; fix quantity caret/reversed digit input; History Откуда/Куда show warehouse CODE; Adjustment creates visible History delta; Adjustment reason required + generic History comment popup.

**Acceptance criteria:**
- [x] NEW Receive: Cell + Quantity disabled; Take enabled
- [x] After Take: Cell + Quantity enabled; default quantity preserved; dialog stays open
- [x] Typing 1 then 0 → 10 (TextFormatter; caret not reset via setText-on-every-key)
- [x] History Откуда/Куда use warehouse CODE not display name
- [x] Adjustment History: Корректировка + signed delta; same-location Откуда/Куда
- [x] Adjustment reason required + persisted as `comment_text` (trim; blank/spaces reject)
- [x] History double-click comment dialog when comment present; content = comment text only
- [x] Tasks/History jitter invariants preserved; Stage6WarehouseArchitectureTest GREEN
- [x] Targeted tests + clean install + fresh package + startup; Full reactor NOT RUN; Stage 3.5.15 remains IN_PROGRESS

### Next on success

Manual acceptance: Склад → Задачи → Остатки → Корректировать → История.

---
## STAGE-3.5.15 — Tasks creation timestamp + final column order

**Status:** DONE (implementation); Stage 3.5.15 overall **DONE** (PO 2026-12-28)
**Stage:** 3.5
**Depends on:** Stage 3.5.15 Tasks UX redesign + task dialog + Tasks jitter fix
**Modules:** `tmp-warehouse` (inbox projection), `tmp-ui-shell`
**Migration:** NONE

**Goal:** Show authoritative task creation timestamp on Склад → Задачи; move Документ to last column; keep newest-first sort and Tasks jitter fix.

**Acceptance criteria:**
- [x] Column order: Дата/время, Заказ, Вид, Состояние, Откуда, Куда, Строк, Исполнитель, Документ
- [x] createdAt = Preparation document create / Receive settlement create (Send) / Return settlement update (Reject|Partial) — not reused document createdAt across phases
- [x] Format `dd.MM.yyyy HH:mm` via `DateTimePresentation`; default sort createdAt DESC + documentId
- [x] Jitter invariants preserved (UNCONSTRAINED, stable ObservableList, unmanaged loading)
- [x] Targeted UI + inbox/transfer IT + Stage6 architecture + fresh package + startup PASS

See VERIFICATION-LOG Stage 3.5.15 Tasks creation timestamp entry.

### Next on success

Manual acceptance: Склад → Задачи (timestamp + column order + newest first + no jitter + double-click dialog).

---
## STAGE-3.5.15 — Tasks UX redesign + task dialog + Tasks jitter fix

**Status:** DONE (implementation); Stage 3.5.15 overall **DONE** (PO 2026-12-28)
**Stage:** 3.5
**Depends on:** Stage 3.5.15 History table redesign + refresh jitter fix
**Modules:** `tmp-ui-shell`
**Migration:** NONE

**Goal:** Simplify Склад → Задачи to list-only; open compact «Задача склада» on double-click; remove inline material table / action strip / «Добавить ячейку»; fix Tasks refresh jitter.

**Acceptance criteria:**
- [x] Main screen: warehouse filter + tasks table only (Откуда/Куда; no Маршрут; no lower materials; no action strip)
- [x] Double-click opens task dialog; single click selects only
- [x] Dialog: kind header, route line, optional order, split material columns, contextual actions by type/state
- [x] Take stays open and refreshes; terminal send/receive/reject/return closes dialog + reloads list
- [x] Tasks loading overlay unmanaged (StackPane); UNCONSTRAINED; same ObservableList; one reload per warehouse filter
- [x] Targeted UI + transfer IT + Stage6 architecture + fresh package + startup PASS

See VERIFICATION-LOG Stage 3.5.15 Tasks UX redesign entry.

### Next on success

Manual acceptance: Склад → Задачи (A–I checklist).

---
## STAGE-3.5.15 — History table redesign + refresh jitter fix

**Status:** DONE (implementation); Stage 3.5.15 overall **DONE** (PO 2026-12-28)
**Stage:** 3.5
**Depends on:** Stage 3.5.15 Receipt validation / Name / button palette corrective
**Modules:** `tmp-ui-shell`, `tmp-warehouse` (History read-model color/size only)
**Migration:** NONE

**Goal:** Align History columns with Stocks material split; remove Document from main table; eliminate History filter refresh jitter (loading managed + CONSTRAINED).

**Acceptance criteria:**
- [x] Columns: Дата/время, Операция, Артикул, Наименование, Цвет, Размер, Кол-во, Ед., Откуда, Куда, Пользователь
- [x] Document column removed from UI table; documentId/number retained in API
- [x] color/size from existing material_references join (no migration / no live rewrite of ops)
- [x] History loading overlay unmanaged; UNCONSTRAINED + gutter; same ObservableList; one reload per filter action
- [x] Stocks jitter regression test PASS; History FX + VM tests PASS; Stage6 architecture PASS
- [x] Fresh package + startup (required this cycle)

See VERIFICATION-LOG Stage 3.5.15 History table redesign entry.

### Next on success

Manual acceptance: Склад → История; then Склад → Остатки (no Stocks jitter regression).

---
## STAGE-3.5.15 — Receipt validation / Name / button palette corrective

**Status:** DONE (implementation); Stage 3.5.15 overall **DONE** (PO 2026-12-28)
**Stage:** 3.5
**Depends on:** Stage 3.5.15 Fix Warehouse Receipt Dialog UX
**Module:** `tmp-ui-shell` (receipt dialog + theme CSS + controller; tests)
**Migration:** NONE

**Goal:** Keep Поступление dialog open on validation errors; add manual Наименование; align `+ Поступление` form with tab buttons; brighten action/danger palette centrally.

**Acceptance criteria:**
- [x] Empty cell → dialog stays open; in-dialog error «Укажите ячейку.»; row data preserved
- [x] Columns: Материал / Наименование / Цвет / Размер / Количество / Ед. / Склад / Ячейка (manual; no catalog)
- [x] article and name stored separately on submit (no slash-parse / material=name duplication)
- [x] ToggleButton + Button share height/padding/radius; secondary selected state; action/danger tokens refreshed
- [x] `WarehouseReceiptDialogSupportTest` (8) + theme tests + Warehouse UI targeted + `Stage6WarehouseArchitectureTest` (10) PASS
- [x] No Production / routing / shortfall / V46 / migration; no commit; full reactor NOT RUN

See VERIFICATION-LOG Stage 3.5.15 Receipt validation / Name / button palette entry (2026-09-20).

### Next on success

Manual acceptance: Склад → + Поступление (scenarios 1–4).

---
## STAGE-3.5.15 — Fix Warehouse Receipt Dialog UX

**Status:** DONE (implementation); Stage 3.5.15 overall **DONE** (PO 2026-12-28)
**Stage:** 3.5
**Depends on:** Stage 3.5.15 Warehouse Final UX Cleanup
**Module:** `tmp-ui-shell` (`WarehouseReceiptDialogSupport` + test only)
**Migration:** NONE

**Goal:** After warehouse selection in Поступление table dialog, keep the receipt row fully editable and enable Ячейка without locking Material/Color/Size/Qty/Unit/Warehouse.

**Acceptance criteria:**
- [x] Root cause: `table.refresh()` inside warehouse ComboBox listener tore down TextField/ComboBox graphics
- [x] Row remains editable after warehouse; cell list loads via warehouse property listener (no refresh)
- [x] Warehouse change resets invalid cell; multiple rows independent; validation blocks empty cell
- [x] Manual Material/Color/Size/Qty fields unchanged (no catalog optimization)
- [x] `WarehouseReceiptDialogSupportTest` (5) + Warehouse targeted UI (88) + `Stage6WarehouseArchitectureTest` (10) PASS
- [x] Fresh TMP.exe package + startup PASS; no commit

See VERIFICATION-LOG Stage 3.5.15 Receipt Dialog UX entry (2026-09-18).

### Next on success

Manual acceptance: Склад → + Поступление.

---
## STAGE-3.5.15 — Warehouse Final UX Cleanup

**Status:** DONE (implementation); Stage 3.5.15 overall **DONE** (PO 2026-12-28)
**Stage:** 3.5
**Depends on:** Stage 3.5.15 Stocks Table UI jitter corrective
**Modules:** `tmp-ui-shell`, `tmp-warehouse`
**Migration:** NONE

**Goal:** Close remaining Warehouse UX/workflow defects after Stocks/Move/transfer/receive/history acceptance.

**Acceptance criteria:**
- [x] «Операции склада» removed from navigation
- [x] Поступление on Склад (+ table dialog); Receipt domain unchanged
- [x] Destination warehouse list = all active (not responsibility)
- [x] Manual partial receive + return → CLOSED, no continuation; demand shortfall unchanged
- [x] Return message localized; Move totals dynamic; Settings production Save path
- [x] Targeted tests + Stage6 architecture + package + startup PASS; no full reactor; no commit

See VERIFICATION-LOG Stage 3.5.15 Final UX Cleanup entry (2026-09-18).

### Next on success

Manual acceptance FROM: Склад.

---
## STAGE-3.5.15 — Stocks Table UI jitter corrective

**Status:** DONE (implementation); Stage 3.5.15 overall **DONE** (PO 2026-12-28)
**Stage:** 3.5
**Depends on:** Stage 3.5.15 Move dialog responsive layout
**Module:** `tmp-ui-shell` (Warehouse workspace Stocks table only)
**Migration:** NONE

**Goal:** Diagnose and eliminate visual table jerk on Склад → Остатки refresh/filter/search/ops without changing Warehouse business rules.

**Acceptance criteria:**
- [x] Root cause proven (loading-label layout + CONSTRAINED scrollbar width)
- [x] Fix without debounce/sleep/fade masking; domain untouched
- [x] Soft refresh keeps ObservableList identity; no intermediate empty rows
- [x] FX geometry + ViewModel soft-refresh tests; architecture PASS
- [x] Clean install + fresh package + marker proof + startup PASS; no full reactor; no commit

See VERIFICATION-LOG Stage 3.5.15 Stocks Table jitter entry (2026-09-17).

### Next on success

Manual acceptance: Склад → Остатки — filter/search/checkbox/move/scroll without table jerk.

---
## STAGE-3.5.15 — Move dialog responsive layout corrective

**Status:** DONE (implementation); Stage 3.5.15 overall **DONE** (PO 2026-12-28)
**Stage:** 3.5
**Depends on:** Stage 3.5.15 Move dialog runtime wiring
**Module:** `tmp-ui-shell` (`WarehouseMoveDialogSupport` only)
**Migration:** NONE

**Goal:** Fix Manual UX FAIL — TableView left-aligned with empty right space / crushed columns / clipped headers.

**Acceptance criteria:**
- [x] Dialog resizable; pref ~1100×600; min ~880×450
- [x] TableView H/V grow with parent; no fixed legacy small width
- [x] Sane column min/pref; Наименование receives free width
- [x] Headers readable at normal width; Write-off/Adjustment unchanged
- [x] FX geometry test + targeted suites + clean package PASS; no full reactor; no commit

See VERIFICATION-LOG Stage 3.5.15 Move dialog responsive layout entry (2026-09-15).

### Next on success

Manual acceptance: Склад → Остатки → 2 rows → Переместить (wide responsive TableView).

---
## STAGE-3.5.15 — Final UX Corrective after manual acceptance

**Status:** DONE (implementation); Stage 3.5.15 overall **DONE** (PO 2026-12-28)
**Stage:** 3.5
**Depends on:** Stage 3.5.15 Stocks-centric UX
**Module:** `tmp-ui-shell` + `tmp-warehouse` (V46 actor) + `tmp-bootstrap-app` (order composition) + architecture tests
**Migration:** Flyway V46 (`actor_user_id`, `actor_login` nullable)

**Goal:** Corrective after manual acceptance — mass Move table dialog, Stocks selector/refresh defects, History actor audit, order-number module boundary; write-off explicitly deferred.

**Acceptance criteria:**
- [x] Move mass-operation TableView dialog (1/N same); Color/Size/Unit; totals by unit; 0,5/0.5 qty; Всё доступное
- [x] Adjustment dialog visual table style; delta semantics unchanged
- [x] Write-off NOT reworked
- [x] Stocks «Все мои склады» / «Все ячейки» never blank for ALL
- [x] Stable Stocks refresh; auto-refresh after Receive/ops; filters preserved
- [x] Task quantity display/editor via DecimalUiFormat.formatRu
- [x] History actor for new ops = session login; historical NULL → —
- [x] Order number via composition (no Warehouse → order_management.orders)
- [x] Targeted tests + architecture + package + startup PASS; no full reactor; no commit

See VERIFICATION-LOG Stage 3.5.15 Final UX Corrective entry (2026-09-15).

### Next on success

Manual acceptance from Склад → Остатки (write-off out of scope).

---
## STAGE-3.5.15 — Stocks-centric UX corrective

**Status:** DONE (implementation); Stage 3.5.15 overall **DONE** (PO 2026-12-28)
**Stage:** 3.5
**Depends on:** Stage 3.5.15 Warehouse-managed production destination
**Module:** `tmp-ui-shell` (+ bootstrap AuthenticationService wiring)
**Migration:** NONE / Flyway remains V45

**Goal:** Make «Остатки» the operational warehouse workspace; launch Move/Write-off/Adjustment from selected stock rows; remove duplicated Operations screens.

**Acceptance criteria:**
- [x] DecimalQuantityParser accepts 0,5 and 0.5; wired into Production + Workspace
- [x] Stocks multi-select + toolbar/context actions; mixed warehouse Move rejected
- [x] Same-wh move / inter-wh multi-line transfer document send
- [x] Legacy MOVE/TRANSFER/CONSUMPTION/ADJUSTMENT nav+FXML removed
- [x] Settings production checkbox form-only until Сохранить
- [x] Tasks Заказ column from MR→Order projection; executor without UUID
- [x] Settings→Workspace left-nav highlight sync
- [x] Targeted tests + architecture + package + startup PASS; no full reactor; no commit

See VERIFICATION-LOG Stage 3.5.15 Stocks-centric UX entry (2026-09-14).

### Next on success

Manual acceptance from Склад → Остатки.

---
## STAGE-3.5.15 — Warehouse-managed production destination

**Status:** DONE (implementation); Stage 3.5.15 overall **DONE** (PO 2026-12-28)
**Stage:** 3.5
**Depends on:** Stage 3.5.15 Production acceptance-state corrective
**Module:** `tmp-warehouse` (domain/persistence/API/V45) + `tmp-production` (destination resolution) + `tmp-ui-shell` (Settings checkbox) + package scripts/yml

### Goal

Remove production warehouse UUID from environment/package configuration as source of truth. Persist «Склад производства» in Warehouse; Production resolves destination via Warehouse Public API.

### Acceptance criteria

- [x] Flyway V45 `is_production` + DB uniqueness; no auto-assign
- [x] Domain/application rules A–E
- [x] Settings UI checkbox «Склад производства»
- [x] Public query `findProductionWarehouse` + commands set/clear
- [x] Remove config/SECOND hardcode SoT; Production → Warehouse Public API
- [x] Open/Accept without assignment PASS; Check/Request friendly error
- [x] Requirement destination immutable after create
- [x] Source routing unchanged
- [x] Targeted tests + architecture + package + startup PASS
- [ ] Manual: user assigns production warehouse then Material Requirement flow
- [ ] Final `mvn clean verify`

### Verification

See VERIFICATION-LOG Stage 3.5.15 Warehouse-managed production destination entry (2026-09-14).

### Next on success

Manual assignment → Production Requirement flow → MANUAL PASS → final full reactor.

---
## STAGE-3.5.15 — Production acceptance-state corrective (manual defect)

**Status:** DONE (corrective); Stage 3.5.15 overall **DONE** (PO 2026-12-28)
**Stage:** 3.5
**Depends on:** Stage 3.5.15 Stocks UX corrective
**Module:** `tmp-ui-shell` (Production workbench) + `scripts/run-tmp-package.ps1` / `application-package.yml` (production warehouse destination)

### Goal

Correct false «Заказ не найден» / stalled Accept / disabled Material Requirement actions after successful Production Accept or open of existing IN_PRODUCTION orders — unblock Warehouse Requirement flow.

### Acceptance criteria (Production corrective)

- [x] Root cause: IN_PRODUCTION reload called `getMaterialAvailabilityResult`; misconfigured destination warehouse (`22222222-…`) threw «not found»; UI mapper mapped it to «Заказ не найден»; reload aborted before `refreshActionPolicy`
- [x] Isolate material-availability secondary load from core open/reload; always recompute action policy from authoritative Production status
- [x] Narrow `ProductionUiErrorMapper` — warehouse destination ≠ order not found
- [x] Package default production warehouse → active `tmp_gui_stage5` SECOND (`0d49d50b-…`)
- [x] Regression tests: clean open / accept / reopen / IN_PRODUCTION + secondary fail / material request / stale error / double-submit
- [x] Targeted tests + Stage7Architecture + package + startup PASS; Migration NONE / Flyway V44
- [ ] Manual acceptance resume from Production → Material Requirement
- [ ] Final `mvn clean verify` after manual PASS

### Verification

See VERIFICATION-LOG Stage 3.5.15 Production acceptance-state corrective entry (2026-09-14).

### Next on success

Manual acceptance → MANUAL PASS → final full reactor.

---
## STAGE-3.5.15 — Final Warehouse Acceptance (Stocks UX corrective)

**Status:** IN_PROGRESS
**Stage:** 3.5
**Depends on:** Stage 3.5.14
**Module:** `tmp-warehouse` (cell-centric stock read) + `tmp-ui-shell` (flat Stocks UI)

### Goal

Final Warehouse Acceptance with corrective: replace material-centric expandable Остатки with cell-centric flat table (one row = warehouse + cell + material + AVAILABLE).

### Acceptance criteria (Stocks corrective)

- [x] Server-side `listStockByCells` / cell filter options; no N+1 flatten in ViewModel
- [x] Flat table; expand/collapse REMOVED; statistics ABSENT; read-only
- [x] AVAILABLE only; quantity `DecimalUiFormat.formatRu`
- [x] Cell filter by storageCellId; foreign warehouse/cell denied
- [x] Targeted tests + architecture + package + startup PASS
- [ ] Manual acceptance resume (after Production corrective: from Production → Material Requirement)
- [ ] Final `mvn clean verify` after manual PASS

### Verification

See VERIFICATION-LOG Stage 3.5.15 Stocks corrective entry (2026-09-11).

### Next on success

Manual acceptance → MANUAL PASS → final full reactor.

---
## STAGE-3.5.13 — Warehouse Settings

**Status:** DONE
**Stage:** 3.5
**Depends on:** Stage 3.5.12 (+ History audit corrective)
**Module:** `tmp-warehouse` (catalogue update API) + `tmp-ui-shell` (Warehouse Settings admin screen)

### Goal

Secondary admin entry «Настройки склада»: Склады / Ячейки / Ответственные over existing Warehouse / StorageCell / WarehouseResponsibility — no material→warehouse mapping, no stock editing, no new settings aggregate.

### Acceptance criteria

- [x] Capability nav `warehouse.nav.settings` → `warehouse.view.settings` (permission `warehouse.warehouse.view`); not a fourth Workspace tab
- [x] Warehouses: list / create / update (activate-deactivate + rename) via existing + minimal update commands
- [x] Cells: list by warehouse / create / update; no capacity/zone/coordinates; deactivate uses backend rules
- [x] Responsibilities: view / add / remove via Stage 3.5.1 API; no priority/chief concepts
- [x] Operational `warehouse.stock.view` alone cannot mutate structure; backend permission guards
- [x] Async UX + double-submit guard; errors via `WarehouseUiErrorMapper`; authoritative reload after mutation
- [x] Forbidden-config architecture guard; History/Tasks/Stocks regression unchanged
- [x] Migration NONE / Flyway V44; package + startup PASS; manual acceptance deferred to 3.5.15

### Verification

See VERIFICATION-LOG Stage 3.5.13 entry (2026-09-11).

### Next on success

Stage 3.5.14 — Warehouse UI Polish = COMPLETE.
Manual acceptance = DEFERRED TO Stage 3.5.15.

---
## STAGE-3.5.11 — Modern Остатки

**Status:** DONE
**Stage:** 3.5
**Depends on:** Stage 3.5.10
**Module:** `tmp-warehouse` (stock read query) + `tmp-ui-shell` (Warehouse Workspace)

### Goal

Replace legacy technical Warehouse Workbench as the primary stock viewing screen with a modern read-oriented «Остатки» workspace (AVAILABLE summaries + on-expand cell breakdown).

### Acceptance criteria

- [x] Warehouse Query API `listStockSummaries` / `getStockCellBreakdown` (AVAILABLE only; responsibility-scoped)
- [x] Server-side GROUP BY aggregation + search + pagination; no N+1 material/cell eager load
- [x] Modern workspace UI: warehouse filter, search, expand/collapse, loading/empty/error, async stale-safe
- [x] Tasks tab = Stage 3.5.5 Operational Inbox (`listMyWarehouseTasks` + take-in-work); default tab = Задачи
- [x] History tab = Stage 3.5.12 (COMPLETE); permission = existing `warehouse.stock.view`; ALL = single server query
- [x] Primary nav → `warehouse.view.workspace`; legacy workbench remains registered
- [x] Migration NONE / Flyway V44; no stock mutations from view
- [x] Targeted tests + architecture + package + startup PASS; manual acceptance deferred to 3.5.15

### Verification

See VERIFICATION-LOG Stage 3.5.11 entry (2026-09-11).

### Next on success

Stage 3.5.12 — История = COMPLETE
Stage 3.5.13 = NEXT (see Manifest / WORK-QUEUE)

---
## STAGE-3.5.11A — Complete Warehouse Task Actions UI

**Status:** DONE
**Stage:** 3.5
**Depends on:** Stage 3.5.11 (+ Tasks inbox corrective)
**Module:** `tmp-warehouse` (minimal public read) + `tmp-ui-shell` (Tasks action wiring)

### Goal

Wire existing Warehouse operational commands into the modern Workspace Tasks tab: preparation send (incl. partial/SHORTFALL), receipt (full/partial + reject), return materials — without new business logic or History.

### Acceptance criteria

- [x] TRANSFER_PREPARATION: suggested source allocations, cell/qty override, full/partial send via `sendTransferDocument`
- [x] TRANSFER_RECEIPT: destination cells, full/partial receive, reject with mandatory reason
- [x] RETURN_MATERIALS: outstanding from return plan, default original cells, optional cell override, `returnTransferMaterials`
- [x] take/takeover preserved; action matrix by task kind; async double-submit safe; stale revision → message + reload
- [x] UI does not calculate shortfall/continuation/settlement/outstanding; stock query unchanged; History = Stage 3.5.12
- [x] Migration NONE / Flyway V44; architecture + targeted tests + package + startup PASS; manual acceptance deferred to 3.5.15

### Verification

See VERIFICATION-LOG Stage 3.5.11A entry (2026-09-11).

### Next on success

Stage 3.5.12 — История = COMPLETE
Stage 3.5.13 = NEXT (see Manifest / WORK-QUEUE)

---
## STAGE-3.5.7 ? Shortfall / Automatic Continuation Transfer

**Status:** DONE
**Stage:** 3.5
**Depends on:** Stage 3.5.6
**Module:** tmp-warehouse (primary); additive public DTO fields; no Production/UI feature work

### Goal

Allow physical SEND of less than DRAFT Transfer Document line quantities while preserving exact warehouse truth: shrink original DRAFT to actual sent quantities before POST; create one SHORTFALL continuation DRAFT for remainder (same source/destination); full send unchanged.

### Acceptance criteria

- [x] Full send unchanged (no continuation; payloadRevision unchanged)
- [x] Shortfall: 0 < sent ? requested; all-zero / over-supply rejected
- [x] Original DRAFT transformed to actual sent before POST; unsent lines removed; line IDs preserved
- [x] One continuation DRAFT with new line IDs, SHORTFALL lineage, same warehouses
- [x] V40 continuation_of_document_id + continuation_reason (pair CHECK; self-FK RESTRICT)
- [x] Lineage immutable / not forgeable via public create/update
- [x] Stock mutation = sent only; continuation no ops/allocations/stock
- [x] Continuation visible as NEW TRANSFER_PREPARATION task with lineage fields
- [x] Single TX rollback (physical failure + continuation-create failure)
- [x] Concurrent shortfall exactly-once
- [x] Processor exact-coverage invariant preserved
- [x] No UI / no partial receive / no reject-return / legacy APIs unchanged
- [x] Targeted tests + quick build + package + runtime V40 smoke on tmp_gui_stage5

### Next on success

Stage 3.5.8 ? Partial Receive + Reject + Return = IN PROGRESS.
Stage 3.5.8.1 = COMPLETE; 3.5.8.2 = COMPLETE; 3.5.8.3 = COMPLETE.
Stage 3.5.9 = COMPLETE.
Stage 3.5.10 = COMPLETE.
Stage 3.5.11 = COMPLETE.
Stage 3.5.12 = COMPLETE.

---


## Stage3-PROD-WB-COL-WIDTH — Production Workbench Responsive Column Width Fix

**Status:** DONE (code + focused layout tests + package)
**Date:** 2026-11-02
**Base HEAD:** `067d51a90fc56a21fdca4a2915ef41f26d8b55c1`
**Module:** `tmp-ui-shell` (Production Workbench LEVEL 1 tree widths only)
**Goal:** Eliminate large unused trailing space; readable numeric headers; flex extra width into «Изделие / Заказчик».
**Commit:** NONE
**Push:** NONE
**DB:** untouched

---
## Stage3-PROD-WB-TABLE-UX — Production Workbench Table UX Polish

**Status:** DONE (code + focused tests + package); manual visual acceptance PENDING
**Stage:** UI Modernization / Production Workbench (post Stage 7)
**Date:** 2026-11-02
**Base HEAD:** `6c171831681cdf29edc4534bfe372aaf27805a3c`
**Module:** `tmp-ui-shell` (Production Workbench LEVEL 1 tree only)
**Goal:** Improve readability/visual consistency of Production Workbench table without changing business rules, data models, warehouse, or DB.
**Done:** Status dots + «Ожидает производства»; scoped grid separators; order/item pastel row tints + selection override; column width reallocation; focused FX/unit tests; package.
**Not done:** Interactive pilot GUI acceptance; «Запросы материалов» column (intentionally deferred).
**Commit:** NONE
**Push:** NONE
**DB:** untouched (`tmp_pilot`, `tmp_gui_stage5`); no Flyway

---

## B3-MA-13-02-FIX1 — Persist and Display Order Manufacturing Date

**Status:** PARTIAL (DB deploy DONE; manual Order List/Details GUI PENDING)
**Date:** 2026-10-20
**Base HEAD:** `88ba6700a20ba84db5cf7ee6bf96679b4afa0035`
**Goal:** Persist STXT «Дата готовности» as `ready_date`; display as «Дата изготовления» independently of «Дата создания».
**Done:** Implementation; focused tests; package; backups; V54 on `tmp_gui_stage5` + `tmp_pilot`; pilot backfill 26106009/066/063; normal pilot startup (Flyway off).
**Not done:** Manual GUI acceptance of list/details date columns.
**Commit:** NONE
**Push:** NONE

---

## B3-MA-13-01 — Isolated Pilot Database, Backup and Safe Packaged Launch

**Status:** PARTIAL (infrastructure DONE; manual GUI smoke PENDING)
**Date:** 2026-10-16
**Base HEAD:** `8865559128860e131604c58d36aa8ce6ca46dbb3`
**Goal:** Separate safe pilot environment (DB/backup/launch) without importing real business data.
**Result:** `tmp_pilot` + `tmp_pilot_app`; credentials in `%LOCALAPPDATA%\TMP-Pilot\`; scripts under `scripts/pilot/`; guide `docs/pilot/PILOT-ENVIRONMENT.md`; Flyway v53 on pilot only; stage unchanged; backup+restore-check PASS.
**Commit:** NONE

---

# Reference Data / Colors (COL track)

## COL STAGE — CLOSED WITH ACCEPTED QUALIFICATIONS — 2026-12-01

**Product Owner:** `COL STAGE — CLOSE WITH ACCEPTED QUALIFICATIONS` (переписка 2026-12-01).

**Closure HEAD:** `696f7e0b7bb8eee1e81ddf4f8c9fa82a83c278ca`

**Audit:** `docs/development-control/stages/COL-STAGE-CLOSURE-AUDIT.md`

**Итог:** COL-010…COL-060B — **19/19 DONE**; COL-AC **30/3/0** (PARTIAL 01, 02, 33 — **сохранены**); функциональных блокеров **нет**. Исторические статусы задач ниже **не переписывались**.

---

**Stage Manifest:** `docs/development-control/stages/STAGE-COL-REFERENCE-DATA-COLORS.md`
**Specification:** TMP-SPEC-015 v1.0 Accepted — `docs/TMP/TMP_Initial_Documents/architecture/Reference book/Colors/TMP-Reference-Data-Colors-Specification.md`
**ADR:** ADR-039 (Accepted)
**Plan (authoritative task definitions):** `docs/TMP/TMP_Initial_Documents/architecture/Reference book/Colors/TMP-Colors-Implementation-Plan.md` v1.0 §5
**Common rules for every COL task:** Plan §4 (общие запреты, базовые проверки, протокол GUI-приёмки, обновление документов). Allowed scope, Forbidden и Acceptance criteria каждой задачи — Plan §5 (раздел задачи), обязательны к прочтению перед началом.
**Order:** COL-010 → COL-011 → COL-023 → COL-020A → COL-021A → COL-020B → COL-021B → COL-022A → COL-022B → COL-030A → COL-030B → COL-040A → COL-040B → COL-041A → COL-041B → COL-050A → COL-050B → COL-060A → COL-060B

## COL-000 — Reference Data / Colors read-only architecture audit

**Status:** DONE
**Stage:** COL
**Date:** 2026-11-08
**Result:** `docs/TMP/TMP_Initial_Documents/architecture/Reference book/Colors/COL-000-Architecture-Audit.md` — READY WITH CONDITIONS; no code / DB changes.

## COL-005 — Finalize Reference Data / Colors architecture and implementation plan

**Status:** DONE
**Stage:** COL
**Depends on:** COL-000
**Module:** docs only
**Date:** 2026-11-08

### Goal

Зафиксировать утверждённые решения Q-01 … Q-07, Q-05-bis в ADR-039, TMP-SPEC-015 v1.0 и плане реализации; зарегистрировать задачи.

### Acceptance criteria

- [x] ADR-039 Accepted (ADR registry v1.24)
- [x] TMP-SPEC-015 v1.0 Accepted
- [x] Implementation Plan v1.0: 19 задач по лимитам governance
- [x] OM Spec v1.12 (§27.6, §28.5), Warehouse Spec v1.20 (§4, §15.1.1) — минимальные уточнения
- [x] Stage Manifest, WORK-QUEUE, STATUS, CONTEXT-MAP, логи обновлены
- [x] Нет изменений production-кода, миграций, БД; V58 / V59 зарезервированы

### Verification

`git diff --check`; `git status` — только документы. См. VERIFICATION-LOG COL-005 (2026-11-08).

---

## COL-010 — Module and schema

**Status:** DONE
**Stage:** COL
**Depends on:** COL-005
**Module:** `tmp-reference-data` (+ root pom, bootstrap registration, `tmp-architecture-tests`)
**Date:** 2026-11-08
**Base HEAD:** `0069b20a5b0466c202e82c9b545123c3069b9270` (`master`)
**Commit:** NONE
**Push:** NONE
**DB:** untouched (`tmp_pilot` remains V57; V58 applied only in Testcontainers)

### Goal

Модуль `tmp-reference-data`, минимальная Capability `reference`, миграция `V58__reference_colors_schema.sql` (схема `reference`, три таблицы без данных), ArchUnit-границы Reference Data.

### Required documents

TMP-SPEC-015 §3, §16.1–§16.3; ADR-039; Plan §4, §5 COL-010; Database Specification §3–§5, §10, §11.

### Allowed code scope / Forbidden / Acceptance criteria

Plan §5 COL-010. Исключение по размеру: атомарная инфраструктурная настройка нового модуля.

### Acceptance criteria

- [x] Reactor собирается с новым модулем; Capability `reference` регистрируется при старте Spring-контекста.
- [x] V58 применяется на чистой PostgreSQL (Testcontainers): схема `reference`, три таблицы, все UNIQUE / FK / CHECK; данных нет.
- [x] Повторный старт Flyway не изменяет схему.
- [x] ArchUnit-правила (1)–(4) зелёные и падают на намеренном нарушении (negative-тест).
- [x] OM / Warehouse / Production production-код не изменён.

### Verification commands

```powershell
mvn -pl :tmp-reference-data -am verify
mvn -pl :tmp-architecture-tests -am test
mvn -pl :tmp-bootstrap-app -am verify -DskipITs
git diff --check
```

**GUI:** нет. **DB:** V58 (только Testcontainers).

## COL-011 — Initial data

**Status:** DONE
**Stage:** COL
**Depends on:** COL-010
**Module:** `tmp-reference-data`

### Goal

`V59__reference_colors_initial_data.sql`: 860 цветов, 245 соответствий, переключатель OFF; Java-нормализация ключей и тест согласованности.

### Required documents

TMP-SPEC-015 §5.4, §6.2, §6.5, §16.4; Plan §5 COL-011; согласованный Excel.

### Verification commands

```powershell
mvn -pl :tmp-reference-data -am verify
git diff --check
```

**GUI:** нет. **DB:** V59 (только Testcontainers).

## COL-023 — Security

**Status:** DONE
**Stage:** COL
**Depends on:** COL-010
**Module:** `tmp-reference-data` (+ `tmp-bootstrap-app` ensure, `tmp-ui-shell` `PermissionNamespaceGroup`)
**Date:** 2026-11-09
**Base HEAD:** `67e940112242ac25b5ee07f0b1614b65d7c710e6` (`master`)
**Commit:** NONE
**Push:** NONE
**DB:** no migrations; `tmp_pilot` untouched (V57)

### Goal

Права `reference.color.view`, `reference.color.edit`, `reference.color-mapping.edit`, `reference.color-setting.edit`; выдача Security Administrator; область «Справочники» на экране ролей.

### Required documents

TMP-SPEC-015 §15; Plan §5 COL-023; Security Specification.

### Acceptance criteria

- [x] Ровно четыре права: `reference.color.view`, `reference.color.edit`, `reference.color-mapping.edit`, `reference.color-setting.edit`, владелец — Capability `reference`.
- [x] После старта роль Security Administrator имеет все четыре права; повторный старт идемпотентен (через `SystemRolePermissionEnsureService`).
- [x] Экран ролей группирует область `reference` как «Справочники» (`PermissionNamespaceGroup`).
- [x] Новых ролей не создано.

### Verification commands

```powershell
mvn -pl :tmp-reference-data -am verify -DskipITs
mvn -pl :tmp-bootstrap-app -am verify
mvn -pl :tmp-ui-shell -am verify -DskipITs
mvn -pl :tmp-architecture-tests -am test
git diff --check
```

**Result:** PASS (2026-11-09). Bootstrap ensure uses stable permission code strings (no `com.tmp.reference.security` dependency) to satisfy ArchUnit COL-010 public-API boundary. **GUI:** нет. **DB:** нет миграций.

## COL-020A — Color catalog: domain and persistence

**Status:** DONE
**Stage:** COL
**Depends on:** COL-011
**Module:** `tmp-reference-data`
**Date:** 2026-11-09
**Base HEAD:** `ec888b254a59e53ac96141288fb191b44d9ca05f` (`master`)
**Commit:** NONE
**Push:** NONE
**DB:** no migrations; `tmp_pilot` untouched (V57)

### Goal

Агрегат `Color` (правила кода §5.2, регистронезависимая уникальность, архив/восстановление, без изменения кода и удаления) и `JdbcColorRepository`.

### Required documents

TMP-SPEC-015 §5, §16.1; Plan §5 COL-020A.

### Acceptance criteria

- [x] Правила кода §5.2 (не пусто, ≤ 31, без `/` `\`, не более одного `|` с непустыми частями) — в домене, с понятными ошибками.
- [x] Регистронезависимый дубликат отклоняется (`ral7016` при `RAL7016`) как controlled business exception; написание сохраняется.
- [x] Архивирование / восстановление на уровне агрегата; optimistic locking (`version`); `created_by/updated_by`.
- [x] В репозитории нет методов удаления и изменения кода.
- [x] Testcontainers IT: вставка, поиск по коду / ключу, фильтр активности, поиск, конфликт версии; чтение seed 860.

### Verification commands

```powershell
mvn -pl :tmp-reference-data -am verify
mvn -pl :tmp-architecture-tests -am test
git diff --check
```

**Result:** PASS (2026-11-09). **GUI:** нет. **DB:** нет миграций.

## COL-021A — SO7 mappings: domain and persistence

**Status:** DONE
**Stage:** COL
**Depends on:** COL-020A
**Module:** `tmp-reference-data`
**Date:** 2026-11-09
**Base HEAD:** `759b1d8891777a484ec347406764a9720fa222f7` (`master`)
**Commit:** NONE
**Push:** NONE
**DB:** untouched (`tmp_pilot` remains V57; no migrations)
**Review Gate:** CLOSED (2026-11-09) — product owner reviewed findings; physical deletion of TMP catalog colors remains prohibited; physical deletion of SO7 mappings is explicitly permitted by TMP-SPEC-015 §6.4, §14.2 and §17; keep existing COL-021A implementation; no correction commit required. Continuation to COL-020B authorized.

### Goal

Агрегат `So7ColorMapping`, итоговый цвет пары, `JdbcSo7ColorMappingRepository` (поиск по ключу, массовое отключение по цвету, подсчёт активных).

### Required documents

TMP-SPEC-015 §6, §16.2; Plan §5 COL-021A.

### Acceptance criteria

- [x] `source_text` ≤ 64, не пустой, неизменяемый; ключ по §6.2; одна запись на ключ независимо от активности.
- [x] Итоговый цвет: одинаковые стороны → один код; разные → `inside/outside` (`Белый/RAL7016|30`).
- [x] Репозиторий: поиск по ключу, список с фильтром / поиском, массовое отключение по `color_id`, подсчёт активных, физическое удаление записи соответствия.
- [x] IT: UNIQUE ключа, FK, optimistic locking, массовое отключение; seed 245 неизменён.

### Verification commands

```powershell
mvn -pl :tmp-reference-data -am verify
mvn -pl :tmp-architecture-tests -am test
git diff --check
```

**GUI:** нет. **DB:** нет миграций.
## COL-020B — Color catalog: application API

**Status:** DONE
**Stage:** COL
**Depends on:** COL-020A, COL-021A, COL-023
**Module:** `tmp-reference-data`
**Date:** 2026-11-09
**Base HEAD:** `798ce1b8461eeaccf0baf0286389728becd56f58` (`master`)
**Commit:** NONE
**Push:** NONE
**DB:** untouched (`tmp_pilot` remains V57; no migrations)
**Authorized:** product owner (2026-11-09) after COL-021A Review Gate CLOSED; Start Gate / dependencies COL-020A+021A+023 DONE satisfied. Later COL tasks not authorized.

### Goal

`ColorCatalogQueryApi` / `ColorCatalogCommandApi` с проверкой прав; атомарное архивирование с отключением соответствий; восстановление без их включения.

### Required documents

TMP-SPEC-015 §5.3, §15.1, §17; Plan §5 COL-020B.

### Acceptance criteria

- [x] `listColors`, `getArchiveImpact` — `reference.color.view`; `createColor`, `archiveColor`, `restoreColor` — `reference.color.edit`; без права — `AccessDeniedException` до любого чтения/записи.
- [x] `archiveColor` в одной транзакции архивирует цвет и отключает все активные соответствия с ним внутри или снаружи; возвращает их число; при ошибке — откат обоих (IT с принудительным сбоем).
- [x] `restoreColor` не включает соответствия.
- [x] Наружу только DTO.

### Verification commands

```powershell
mvn -pl :tmp-reference-data -am verify
mvn -pl :tmp-architecture-tests -am test
git diff --check
```

**Result:** PASS (2026-11-09). Stabilized `mvn -pl :tmp-reference-data verify` + `mvn -pl :tmp-architecture-tests test` (165) + `git diff --check`. **GUI:** нет. **DB:** нет миграций.

## COL-021B — SO7 mappings: application API

**Status:** DONE
**Stage:** COL
**Depends on:** COL-020B (DONE)
**Module:** `tmp-reference-data`
**Authorized:** 2026-11-09 — product owner start prompt; baseline `edec66393901c38170827538a63bc977f297a183`
**Date:** 2026-11-09
**Base HEAD:** `edec66393901c38170827538a63bc977f297a183` (`master`)
**Commit:** NONE
**Push:** NONE
**DB:** untouched (`tmp_pilot` remains V57; no migrations)

### Goal

`So7ColorMappingQueryApi` / `So7ColorMappingCommandApi`, включая `saveMappingsFromImport` с результатами по ключам (без перезаписи существующих).

### Required documents

TMP-SPEC-015 §6.4, §11, §15.1, §17; Plan §5 COL-021B.

### Acceptance criteria

- [x] Чтение — `reference.color.view`; изменения и `saveMappingsFromImport` — `reference.color-mapping.edit`.
- [x] Создание / изменение пары / включение — только с двумя активными цветами; второй записи для ключа нет (текст «Сопоставление для этого текста уже существует»).
- [x] `saveMappingsFromImport`: `SAVED` / `NOT_SAVED_MAPPING_EXISTS` / `NOT_SAVED_CONFLICT_IN_IMPORT` / `NOT_SAVED_COLOR_INACTIVE` / `NOT_SAVED_INVALID_SOURCE`; без перезаписи; бизнес-отказы не прерывают остальные; техническая ошибка откатывает всё; UNIQUE-гонка → `NOT_SAVED_MAPPING_EXISTS`.
- [x] Физическое удаление соответствия освобождает ключ; архив/restore цвета не реактивирует соответствия автоматически.
- [x] IT: результаты импорта, конкурентное создание, откат при техническом сбое; seed 245 без неожиданных изменений.

### Verification commands

```powershell
mvn -pl :tmp-reference-data -am verify
mvn -pl :tmp-architecture-tests test
git diff --check
```

**GUI:** нет. **DB:** нет миграций.

## COL-022A — Global matching setting

**Status:** DONE
**Stage:** COL
**Depends on:** COL-020B
**Module:** `tmp-reference-data`
**Date:** 2026-11-09
**Base HEAD:** `4174ed7d554832c913db54a44e2a3b0e3f7d691c` (`master`)
**Commit:** NONE
**Push:** NONE
**DB:** untouched (`tmp_pilot` remains V57; no migrations)

### Goal

`ColorMatchingSettingApi` (чтение по §15.2, изменение по `reference.color-setting.edit`) и политика доступа импорта `ReferenceImportAccessPolicy`.

### Required documents

TMP-SPEC-015 §7, §15, §16.3, §17; Plan §5 COL-022A.

### Acceptance criteria

- [x] Чтение: `reference.color.view` или полный набор прав импорта; неполный набор (только `order.order.create`) — отказ.
- [x] Изменение: только `reference.color-setting.edit`; конфликт версии — понятная ошибка.
- [x] Значение по умолчанию после seed — OFF.

### Verification commands

```powershell
mvn -pl :tmp-reference-data verify
mvn -pl :tmp-architecture-tests test
git diff --check
```

**Result:** PASS (2026-11-09) — module verify surefire 74 + failsafe 35; architecture 165; no `-am` (deps already installed). **GUI:** нет. **DB:** нет миграций.

## COL-022B — Import resolution API

**Status:** DONE
**Stage:** COL
**Depends on:** COL-021B, COL-022A
**Module:** `tmp-reference-data` (+ тест композиции в `tmp-bootstrap-app`)
**Date:** 2026-11-09
**Base HEAD:** `af0297d0ddc3ece79d52d48cefaa972db8f5664b` (`master`)
**Commit:** NONE
**Push:** NONE
**DB:** untouched (`tmp_pilot` remains V57; no migrations)

### Goal

`ColorImportResolutionApi`: переключатель, `resolveSourceTexts`, активные цвета, `composePair`, `canSaveGlobalMappings`; тест согласованности набора прав импорта.

### Required documents

TMP-SPEC-015 §6.2, §6.3, §8.4, §9, §15.2, §17; Plan §5 COL-022B.

### Acceptance criteria

- [x] `resolveSourceTexts`: для каждого непустого текста — ключ и состояние `MATCHED(pair)` (только активное соответствие с двумя активными цветами) / `MAPPING_INACTIVE` / `NO_MAPPING`; `null` / пустые тексты не передаются и не обрабатываются.
- [x] `composePair` отклоняет архивные цвета; итоговый цвет по §6.3.
- [x] Все операции — правило §15.2; `canSaveGlobalMappings()` = наличие `reference.color-mapping.edit`.
- [x] `RAL7016/30т` → `RAL7016|30`; ` ral  7016 мат ` находит `RAL 7016 мат`; `Без цвета` → `NO_MAPPING` на seed-данных.
- [x] Тест композиции набора прав зелёный.

### Verification commands

```powershell
mvn -pl :tmp-reference-data -am verify
mvn -pl :tmp-bootstrap-app -am verify -DskipITs
mvn -pl :tmp-architecture-tests test
git diff --check
```

**Result:** PASS (2026-11-09) — reference-data verify; bootstrap parity test; architecture 165; no commit. **GUI:** нет. **DB:** нет миграций.

## COL-030A — Reference Data JavaFX UI: screen, «Цвета TMP», switch

**Status:** DONE
**Stage:** COL
**Depends on:** COL-020B, COL-022A, COL-023
**Module:** `tmp-ui-shell` (+ регистрация в `tmp-bootstrap-app`)
**Authorized:** product owner (PLANNED → READY → start; Start Gate already PASSED)
**Base HEAD:** `3ba7ff1cdeb65f50ebc511cc194bd70df208ae7f` (acceptance-fixes baseline)
**Automated verify:** PASS (2026-11-09/10) — UI/ViewModel/capability/bootstrap/architecture + UI-COL-001/002 focused tests + package
**Manual GUI:** PASS (2026-11-10) — product-owner acceptance on `tmp_pilot` (Flyway V59; matching OFF). UI-COL-001/002 manually verified. UI-NAV-001 deferred (not a COL-030A blocker). **Commit:** NONE

### Goal

Пункт «Справочники», раздел «Цвета», вкладка «Цвета TMP», переключатель автосопоставления.

### Required documents

TMP-SPEC-015 §14.1, §14.3, §14.4, §15; Plan §4.3, §5 COL-030A; TMP UI Standard (указанные разделы).

### Verification commands

```powershell
mvn -pl :tmp-ui-shell -am verify -DskipITs
mvn -pl :tmp-bootstrap-app -am verify -DskipITs
mvn -pl :tmp-architecture-tests -am test
mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests
git diff --check
```

**GUI:** PASS (PO 2026-11-10). **DB:** V58/V59 applied earlier to tmp_pilot after backup (controlled); no further migrate for closure.

## UI-NAV-001 — Disabled shell history arrow appearance

**Status:** DONE
**Stage:** UI Shell (corrective; not COL track)
**Depends on:** none (discovered during COL-030A GUI acceptance; not a COL-030A blocker)
**Module:** `tmp-ui-shell` (common Main Window shell only)
**Authorized:** product owner (2026-12-01)

### Goal

Сделать disabled-состояние стрелок Назад/Вперёд в topbar узнаваемым (иконка читаема), без изменения логики navigation history.

### Problem

Disabled forward arrow выглядит как пустой серый квадрат. History behavior сам по себе прошёл ручную проверку.

### Required documents

TMP UI Standard §10.3 Disabled / §32 Accessibility (disabled still readable); `MainWindow.fxml` / `MainWindow.css`; global `.button:disabled` in `tmp-theme.css`.

### Allowed code scope

- `tmp-ui-shell/src/main/resources/com/tmp/ui/shell/screen/main/MainWindow.css` (minimal disabled styling override)
- optional focused FX/CSS assertion test under `tmp-ui-shell/src/test/.../main/`
- **Forbidden:** rewrite of navigation history logic; COL-030*; business modules; migrations

### Acceptance criteria

- [x] Both history arrows remain recognizable when disabled (FX test `disabledHistoryArrowsRemainReadableIconButtons`)
- [x] Disabled styling follows UI Standard (neutral, readable, non-interactive) — local override in `MainWindow.css`
- [x] Enabled/disabled interaction unchanged; Back/Forward behavior unchanged (no controller changes)
- [x] Focused visual/styling test; `git diff --check` exit 0 (2026-12-01)
- [x] Product-owner visual acceptance on packaged shell (**PASS** PO 2026-12-01 — **3/3**)

### Verification commands

```powershell
mvn -pl :tmp-ui-shell -Dtest=MainWindowControllerFxTest test
git diff --check
```

**Automated verify:** PASS (2026-12-01) — `MainWindowControllerFxTest` **10/10**; BUILD SUCCESS ~14.8 s.

**Причина дефекта:** глобальный `tmp-theme.css` `.button:disabled` рисует серую плитку `-tmp-surface-alt`; дополнительно `MainWindow.css` снижал `-fx-opacity` до `0.35`, из‑за чего SVG-стрелка визуально исчезала.

**Исправление:** в `MainWindow.css` для `.main-window-history-button:disabled` — прозрачный фон, `-fx-opacity: 1`, приглушённая заливка иконки `-tmp-text-disabled` (глобальная тема не менялась).

**Packaging (приёмка):** `mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests` — **SUCCESS** 2026-12-01 12:53:21 +07; fat JAR SHA-256 `3907226D59E784C339C5EE83F858910BBF054FDBFFE8745AD91DC9C15EB09703`; `MainWindow.css` в пакете совпадает с target.

**GUI:** **PASS** (PO 2026-12-01, **3/3**): (1) неактивные «Назад/Вперёд» читаемы; (2) активная «Назад» работает; (3) активная «Вперёд» работает.

**Git baseline:** `b8a0b49551b5d98192c7ced6672d09b82ef59749`. **Commit:** NONE (закрытие governance).

**История статусов:** PLANNED (COL-030A) → VERIFYING (автотесты 2026-12-01) → **DONE** (GUI PO 2026-12-01). **DB:** нет.

## COL-030B — Reference Data JavaFX UI: «Сопоставления СО7»

**Status:** DONE
**Stage:** COL
**Depends on:** COL-021B, COL-030A — **both DONE** (dependency gate satisfied 2026-11-10)
**Module:** `tmp-ui-shell`
**Authorized:** product owner (PLANNED → READY → start; 2026-11-10)
**Base HEAD:** `ffb642c6edda3cca070a3054787ba2973467b9b6`
**Implementation commit:** `d09f0bd9816be1bf8bb90d9b18e7bd5139f0eadd`
**Automated verify:** PASS (2026-11-10 implementation; final technical audit re-run 2026-11-12 PASS)
**Manual GUI:** PASS (product owner 2026-11-12) — scenarios accepted with screenshots on `tmp_pilot` V59
**Final technical audit:** READY TO CLOSE (2026-11-12) — Review Gate CLOSED
**Push:** NONE (docs-only closure; no new commit required by PO for this step)

### Goal

Вкладка «Сопоставления СО7» (по умолчанию) с поиском, фильтром и диалогом пары.

### Required documents

TMP-SPEC-015 §6.4, §14.2; Plan §4.3, §5 COL-030B; TMP UI Standard (как COL-030A); ADR-039.

### Allowed code scope

- новые `tmp-ui-shell/.../screen/reference/So7MappingsTabController.java`, `So7MappingsTabViewModel.java`, `So7MappingDialogSupport.java`, FXML вкладки;
- изменения `reference-colors.fxml`, `ReferenceColorsController` / `ViewModel` / `Messages`, `UiShellScreens`, `UiShellAutoConfiguration`;
- тесты ViewModel / FX.

### Forbidden

- бизнес-правила в UI (ключ, итоговый цвет — из API); изменения импорта; MainWindow / UI-NAV-001; V58/V59 / seed; OM / Warehouse / Production.

### Acceptance criteria

- [x] Вкладка «Сопоставления СО7» открыта по умолчанию; колонки «Цвет СО7», «Внутри TMP», «Снаружи TMP», «Итоговый цвет», «Активно»; архивные стороны с пометкой «(архив)»
- [x] Поиск по тексту СО7 / коду; фильтр «Активные / Отключённые / Все»
- [x] «Добавить», «Изменить пару», «Включить» / «Отключить», «Удалить» — только с `reference.color-mapping.edit`; выбор сторон из активных цветов с поиском; дубликат ключа — понятная ошибка
- [x] COL-030A / UI-COL-001 / UI-COL-002 не регрессируют

### Verification commands

Как COL-030A.

**GUI:** PASS (PO 2026-11-12). **DB:** нет миграций; pilot V59 unchanged by closure.

## COL-040A — Order Management color constraint contract

**Status:** DONE
**Stage:** COL
**Depends on:** COL-005 — **DONE** (dependency gate satisfied; queue predecessor COL-030B = DONE 2026-11-12)
**Module:** `tmp-order-management`
**Authorized:** product owner (PLANNED → READY on COL-030B closure; 2026-11-12); execute authorized 2026-11-12
**Completed:** 2026-11-12

### Goal

Аддитивный read-only контракт `SpecificationColorConstraint` в `com.tmp.order.api.imports` (≤ 64, плейсхолдеры через `CommercialPlaceholderValidator`); `OrderImportValidator` не изменяется.

### Required documents

TMP-SPEC-015 §10, §12; OM Specification §27.6, §28.5; ADR-039 п.7; Plan §5 COL-040A.

### Acceptance criteria

- [x] Контракт: после `trim` не пустое, ≤ 64, не плейсхолдер (регистронезависимо); 64 OK / 65 TOO_LONG; `N/A`/`n/a`/`-`/`—` → PLACEHOLDER; `RAL7016/30т`, `Белый/RAL7016|30`, `Без цвета` допустимы.
- [x] Лимит 64 совпадает с `VARCHAR(64)` / `SpecificationLine` usage (тест).
- [x] Единый источник плейсхолдеров — `CommercialPlaceholderValidator` (без дублирования списка).
- [x] Публичная регистрация `PublicServiceContribution` + Spring bean; импорт / парсер / validator / payload / БД не изменены.
- [x] `mvn -pl :tmp-order-management -am verify` PASS; Stage 5 ArchUnit PASS; `git diff --check` PASS.

### Verification commands

```powershell
mvn -pl :tmp-order-management -am verify
mvn -pl :tmp-architecture-tests -am test
git diff --check
```

**GUI:** нет. **DB:** нет.

## COL-040B — Import resolution orchestration

**Status:** DONE
**Stage:** COL
**Depends on:** COL-022B, COL-040A — **both DONE** (dependency gate satisfied 2026-11-12)
**Module:** `tmp-ui-shell`
**Authorized:** product owner (PLANNED → READY on COL-040A closure; 2026-11-12) — do not start until explicit execute command

### Goal

Не-JavaFX координатор разрешения цветов: OFF-тождество, автоматическое разрешение, модель строк, массовые операции, проверка через контракт OM, пересборка пакетов, кандидаты на сохранение.

### Required documents

TMP-SPEC-015 §8–§11; OM Specification §27.4; Plan §5 COL-040B.

### Verification commands

```powershell
mvn -pl :tmp-ui-shell -am verify -DskipITs
mvn -pl :tmp-architecture-tests -am test
git diff --check
```

**GUI:** нет. **DB:** нет.

## COL-041A — Unified resolution dialog

**Status:** DONE
**Stage:** COL
**Depends on:** COL-040B
**Module:** `tmp-ui-shell`

### Goal

JavaFX-диалог единого окна разрешения (таблица, фильтры, массовые команды, редакторы сторон, режимы, флажок сохранения, ошибки у поля).

### Required documents

TMP-SPEC-015 §8, §10, §14.5; Plan §5 COL-041A; TMP UI Standard §16, §22, §23, §27, §39.9.

### Verification commands

```powershell
mvn -pl :tmp-ui-shell -am verify -DskipITs
mvn -pl :tmp-architecture-tests -am test
git diff --check
```

**GUI:** нет (FX-тесты; ручная приёмка — COL-041B). **DB:** нет.

## COL-041B — Import integration and post-confirm mapping save

**Status:** DONE
**Stage:** COL
**Depends on:** COL-041A, COL-030B
**Module:** `tmp-ui-shell` (+ wiring `tmp-bootstrap-app`)

### Goal

Подключение координатора и окна к импорту, «Проверить цвета», сохранение соответствий после успешного confirm и отчёт; OFF без изменений.

### Required documents

TMP-SPEC-015 §7, §8.7, §9, §11, §14.5; Plan §4.3, §5 COL-041B.

### Verification commands

```powershell
mvn -pl :tmp-ui-shell -am verify -DskipITs
mvn -pl :tmp-order-management -am verify
mvn -pl :tmp-bootstrap-app -am verify -DskipITs
mvn -pl :tmp-architecture-tests -am test
mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests
git diff --check
```

**GUI:** да (Plan §4.3). **DB:** нет миграций; ручная приёмка на `tmp_pilot` (штатные pilot scripts; без `tmp_col_acceptance`).

**UX refinement (2026-11-27):** диалог «Разрешение цветов СО7» + TMP-UI-Standard **1.3**. **Review Gate PASS** (2026-11-29). **COL-AC:** матрица **26/3/4**; block **22/22 PASS** (03…23, 32). **AC-21 PASS** — PO unit-level + `mappingSaveTechnicalErrorDoesNotRevertSuccess` (Maven 11/11, 2026-11-26). `VERIFICATION-LOG` 2026-11-29.

## COL-050A — Warehouse regression

**Status:** DONE
**Stage:** COL
**Depends on:** COL-005 (в очереди после COL-041B)
**Module:** `tmp-warehouse` (только `src/test`)

### Goal

Характеризационные тесты: разовые / составные цвета и модификации проходят Warehouse без изменения поведения; точное сравнение сохраняется.

### Required documents

TMP-SPEC-015 §13; Warehouse Specification §4, §15.1.1–§15.1.2; Plan §5 COL-050A.

### Verification commands

```powershell
mvn -pl :tmp-warehouse -am verify
git diff --check
```

**GUI:** нет. **DB:** нет (Testcontainers).

**COL-050A (DONE):** `WarehouseColorStringCharacterizationIntegrationTest` (3 methods); `mvn -pl :tmp-warehouse -am verify` **BUILD SUCCESS** (2026-11-30, ~19m); Checkstyle **0 violations**; SpotBugs **0**; `tmp-warehouse/src/main/**` **не изменялся**. **COL-AC-29 PASS**; **COL-AC-31** (склад) **PASS**. Закоммичено в `669e6df` (2026-11-30). `VERIFICATION-LOG` 2026-11-30.

## COL-050B — Production regression

**Status:** DONE
**Stage:** COL
**Depends on:** COL-005 (в очереди после COL-050A)
**Module:** `tmp-production` (только `src/test`)

### Goal

Характеризационные тесты: итоговый цвет проходит Launch и агрегирование потребностей точно.

### Required documents

TMP-SPEC-015 §13; Plan §5 COL-050B.

### Verification commands

```powershell
mvn -pl :tmp-production -am verify
git diff --check
```

**GUI:** нет. **DB:** нет (Testcontainers).

**COL-050B (DONE):** `ProductionColorStringCharacterizationIntegrationTest` (2 methods); `mvn -pl :tmp-production -am verify` **BUILD SUCCESS** (2026-11-30, ~28m); Checkstyle **0 violations**; SpotBugs **0**; `tmp-production/src/main/**` **не изменялся**. **COL-AC-30 PASS**; **COL-AC-31 PASS** (склад COL-050A + production). **COL-AC:** **29 / 3 / 1**. Git BASE `669e6df` (рабочее дерево: новый тест + governance). `VERIFICATION-LOG` 2026-11-30.

## COL-060A — Acceptance environment preparation (Q-01)

**Status:** DONE
**Stage:** COL
**Depends on:** COL-041B, COL-050A, COL-050B
**Module:** — (окружение)

### Goal

Чистая изолированная БД **или** контролируемый сброс тестовых заказов / остатков / зависимых операций `tmp_pilot` с сохранением пользователей, ролей, справочных данных и конфигурации.

### Required documents

TMP-SPEC-015 §19; Plan §5 COL-060A; `docs/pilot/PILOT-ENVIRONMENT.md`.

### Gate

Destructive-операции — только после `backup-tmp-pilot.ps1` + `verify-tmp-pilot-backup.ps1` PASS, показа перечня таблиц / SQL и **отдельного явного разрешения пользователя**. Без разрешения — BLOCKED.

**GUI:** нет. **DB:** destructive по разрешению (вариант 2) / новая БД (вариант 1).

**COL-060A (DONE):** вариант 2, `tmp_pilot` @ `localhost:55432`, контейнер `tmp-stage5-pg`. Один `COMMIT` 2026-11-30: 59 транзакционных таблиц. Удалены 20 заказов, 33 позиции, 175 строк спецификаций, 196 документов, 412 записей журнала, 15 Production states, 19 Production history, 78 складских позиций, 182 операции, 281 движение, 13 Demand и связанные тестовые транзакционные данные. После очистки заказы, остатки, операции, движения и Demand — **0**. Триггеры `trg_production_history_no_delete` и `trg_production_history_no_update` включены (`O`). Сохранены users **5**, roles **5**, user_roles **5**, permission catalog **52**, role permissions **73**, UI preferences **4**, overrides **0**, security audit **306**, склады/ячейки **2/2**, ответственные **4**, MaterialReference **28**, цвета **861/861/0**, mappings **246/246/0** (включая `RAL9999` и `COL041B_TEST_PAIR_01`), Matching **ON v11**, Flyway **V59 / 59 success / 0 failed**, схема `platform` без пользовательских таблиц. Backup до: `tmp_pilot_20261130_115451.dump` (395 417 байт) PASS. Backup после: `tmp_pilot_20261130_115610.dump` (272 188 байт) PASS. Restore verification обоих — PASS во временную БД, затем она удалена. Повторный `-ApplyMigrations` не выполнялся: V59 уже была применена. Код, тесты, STXT и скрипты не изменялись. **COL-AC на момент закрытия COL-060A:** **29 / 3 / 1** (AC-24 PENDING). *После COL-060B / AC-24 pilot: 2 заказа — см. COL-060B.*

## COL-060B — Packaged acceptance

**Status:** DONE
**Stage:** COL
**Depends on:** COL-060A
**Module:** —
**Date completed:** 2026-11-30
**Git HEAD:** `8e1047e00fda675183668faa8ea3d2da163d8ba9`
**Corrective commit (pre-verify):** `8e1047e` — `test(bootstrap): assert complete registered service composition` (`PlatformCoreIntegrationIT` only; production code unchanged).

### Goal

`mvn clean verify`, свежий `TMP.exe`, ручная приёмка COL-AC-01 … 33 пользователем; приложение оставить открытым; без commit (кроме заранее выполненной корректировки bootstrap IT).

### Required documents

TMP-SPEC-015 §18, §20; Plan §4.3, §5 COL-060B, §8.

### Verification commands

```powershell
mvn clean verify
mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests
git diff --check
```

**GUI:** да. **DB:** только тестовые данные приёмки в подготовленной БД.

**COL-060B (DONE):** Final Review Gate **PASS** 2026-11-30. `mvn clean verify` **BUILD SUCCESS** — 13/13 reactor, **3342** tests, 0 failures, 0 errors, 2 skipped, ~35:26; ArchUnit **144/144**; Checkstyle 0; SpotBugs 0; `PlatformCoreIntegrationIT` PASS. Packaging: `mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests` **SUCCESS**; `TMP.exe` SHA-256 `AFF58A34EAF0E0246EF9F4C3D716CA3EC7D1AC0C78150A78C5DC98186C1805B7`; bootstrap fat JAR SHA-256 `102675497EC69558173054A541F4748F5BB644C94A6E246C54D93A4284FDC043`; 10 TMP modules in `BOOT-INF/lib`. Packaged runtime: `scripts/pilot/run-tmp-pilot.ps1` **SUCCESS** (`tmp_pilot`, Flyway disabled, profile `package`). **COL-AC-24 PASS** (GUI + DB): orders `9900419906`, `9900419924`; immutable specs after global mapping change (`COL041B_TEST_PAIR_01` v1); pilot orders **2**, mappings **246/246/0**, Matching **ON v11**. **COL-AC matrix:** **30 PASS / 3 PARTIAL / 0 PENDING** (PARTIAL: 01, 02, 33). **COL track:** **19/19 DONE**. **Следующая задача (вне COL):** **UI-NAV-001 PLANNED**. См. `VERIFICATION-LOG` / `IMPLEMENTATION-LOG` 2026-11-30.

---

# Stage 3.5.16–3.5.17 — Warehouse Receipt: 1C Supplier Order XLSX Import

**Track:** Stage 3.5 Warehouse (post-3.5.15 UX extension)
**Scope authorized:** product owner (2026-12-21) — parser + JavaFX integration only
**Execution:** **STAGE-3.5.16 CLOSED** (2026-12-21); **STAGE-3.5.17 CLOSED** (2026-12-21; automated verify PASS; **ручная GUI-приёмка PO PASS**); follow-up **PKG-JPACKAGE-001 PLANNED** (packaging only; не блокирует приёмку 3.5.16–3.5.17)
**Read-only audit:** Warehouse Receipt supplier-order XLSX (2026-12-21)
**Git registration baseline:** `f63b08663d9587c669d30d82549b864df2f661be`

## STAGE-3.5.16 — 1C Supplier Order XLSX Parser (Warehouse Receipt)

**Status:** CLOSED
**Stage:** 3.5.16
**Depends on:** none (read-only audit complete)
**Module:** `tmp-ui-shell` (+ version pin in root `pom.xml` при необходимости)

### Goal

Чистый UI-слойный парсер `.xlsx` «Заказ поставщику» 1С для заполнения строк поступления: артикул, наименование, цвет, количество, ЕИ; размер всегда пустой; без цен/сумм/итогов; без каталога цветов и без вызовов Warehouse API.

### Required documents

- `Warehouse-Specification.md` (§ material identity, цвет — точная строка после trim);
- `TMP-UI-Standard.md` (кнопки/диалоги — для согласованности сообщений об ошибках парсера);
- `STAGE-3.5-WAREHOUSE.md` (сохранение Receipt foundation);
- read-only audit 2026-12-21 (колонки F/N/CR/CX образца ЦБ-5802).

### Required code context

- `com.tmp.warehouse.domain.UnitOfMeasure`;
- `WarehouseReceiptDialogSupport.ReceiptLineSubmission` (полевой контракт submit);
- `DecimalQuantityParser` / `DecimalUiFormat` (согласование количества с UI).

### Allowed code scope

- `pom.xml` — только `poi.version` + `dependencyManagement` для `org.apache.poi:poi-ooxml`;
- `tmp-ui-shell/pom.xml` — зависимость `poi-ooxml`;
- **новые** `tmp-ui-shell/src/main/java/com/tmp/ui/shell/screen/warehouse/OneCSupplierOrderXlsxParser.java` (имя допускается уточнить при реализации);
- **новые** `tmp-ui-shell/src/main/java/com/tmp/ui/shell/screen/warehouse/SupplierOrderXlsxImportLine.java` (record/DTO строки парсера);
- **новые** тесты `tmp-ui-shell/src/test/java/com/tmp/ui/shell/screen/warehouse/OneCSupplierOrderXlsxParserTest.java`;
- **новый** минимальный fixture `tmp-ui-shell/src/test/resources/warehouse/onec-supplier-order-fixture.xlsx` (структура как ЦБ-5802, без сетевых путей).

### Forbidden

- любые изменения `tmp-warehouse/**`, `WarehouseApi`, домена, Flyway, публичных контрактов;
- Reference Data / `ColorImportResolution` / каталог цветов;
- автоматический submit поступления;
- `WarehouseReceiptDialogSupport` / FXML / контроллеры (задача B);
- полный reactor / packaging в рамках задачи A.

### Implementation requirements

- Поддержка **только** согласованного формата 1С «Заказ поставщику» (лист 1, шапка таблицы с «Артикул» / «Товары (работы, услуги)» / «Количество», данные ниже шапки).
- Определение колонок по заголовкам и merged-cell metadata (`xl/worksheets` + `xl/mergeCells`), не по жёстким индексам без проверки заголовка.
- Поля: article ← «Артикул»; name ← наименование **без** финального фрагмента в круглых скобках; color ← текст **последних** круглых скобок в наименовании (после trim); size ← `""`; quantity; unit ← `UnitOfMeasure.requireCode` / resolveCanonical.
- Для суффикса `(Без цвета)` цвет = литерал **`Без цвета`** (как STXT/Warehouse), **не** пустая строка.
- Игнорировать цену, сумму, шапку докуента, пустые строки.
- Ошибки файла — понятные `IllegalArgumentException` / отдельный тип parse-result с русским текстом (без JavaFX).

### Acceptance criteria

- [x] Fixture (и при необходимости копия структуры ЦБ-5802) парсится в ≥1 строку с ожидаемыми article/name/color/qty/unit.
- [x] Пример: `… (RAL9005)` → color `RAL9005`; `… (Без цвета)` → color `Без цвета`; size всегда `""`.
- [x] Единицы `шт`, `м` → канонические `шт.`, `м.`; неподдерживаемая ЕИ — ошибка парсера.
- [x] Цены/суммы/итоги не попадают в результат.
- [x] Нет зависимостей от Reference Data; нет изменений вне Allowed scope.
- [x] `OneCSupplierOrderXlsxParserTest` PASS.

### Required tests

- unit-тесты парсера на fixture + негативные кейсы (пустой лист, нет «Артикул», bad UoM).

### Verification commands

```powershell
mvn -pl :tmp-ui-shell -Dtest=OneCSupplierOrderXlsxParserTest test
git diff --check
```

### Start Gate (PLANNED → READY)

- Явная авторизация PO на **старт STAGE-3.5.16**;
- нет активных blockers по Warehouse Receipt;
- dependency POI согласована с Code Quality Standards (version в parent при добавлении).

### Documentation updates (on DONE)

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

### Product acceptance (closure)

- PO принимает **STAGE-3.5.16** (2026-12-21) в составе закрытия сквозного импорта **STAGE-3.5.17** (parser + GUI).

**Next on success:** STAGE-3.5.17 (выполнено).

---

## STAGE-3.5.17 — Receipt Dialog Excel Import (Warehouse Receipt)

**Status:** CLOSED
**Stage:** 3.5.17
**Depends on:** **STAGE-3.5.16 DONE**
**Module:** `tmp-ui-shell`

### Goal

Кнопка **«Импорт из Excel»** в существующем диалоге «Поступление материалов»: загрузка строк в `ReceiptDialogRow`, без изменения валидации и `executeReceipt`.

### Required documents

- `TMP-UI-Standard.md` §кнопки (primary/secondary), диалоги;
- `Warehouse-Specification.md` (Receipt UX не меняет операцию);
- read-only audit 2026-12-21.

### Required code context

- `WarehouseReceiptDialogSupport`, `ReceiptDialogRow`, `ReceiptDialogSession`;
- `WarehouseWorkspaceController.openReceiptDialog()`;
- `OneCSupplierOrderXlsxParser` (STAGE-3.5.16);
- паттерн `FileChooser` из `OrderImportController` (test hook opener).

### Allowed code scope

- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/screen/warehouse/WarehouseReceiptDialogSupport.java`;
- опционально `tmp-ui-shell/src/main/java/com/tmp/ui/shell/screen/warehouse/WarehouseWorkspaceController.java` (owner `Stage` / opener hook);
- `tmp-ui-shell/src/test/java/com/tmp/ui/shell/screen/warehouse/WarehouseReceiptDialogSupportTest.java`;
- **новый** при необходимости `tmp-ui-shell/src/test/java/com/tmp/ui/shell/screen/warehouse/WarehouseReceiptExcelImportFxTest.java` (узкий FX-тест кнопки/заполнения).

### Forbidden

- `tmp-warehouse/**`, `WarehouseWorkspaceViewModel.executeReceipt`, API, схема БД;
- автоматический submit / `executeWarehouseOperation` при импорте;
- предзаполнение склада/ячейки из Excel;
- изменение правил `requireSubmission` и доменной Receipt-логики;
- использование каталога цветов.

### Implementation requirements

- Кнопка secondary **«Импорт из Excel»** рядом с «Добавить строку»; `FileChooser` фильтр `*.xlsx`.
- После успешного парсера: **удалить** только начальную пустую placeholder-строку (если она одна и пуста); **добавить** импортированные строки **к** уже заполненным (не удалять существующие).
- Заполнить: material, name, color, size (`""`), quantity (формат `DecimalUiFormat`), unit (канонический код из ComboBox списка); warehouse/cell не трогать.
- Ошибки парсера — `errorLabel` диалога; диалог остаётся открытым.
- Test hook для FileChooser (как Order Import), без блокировки headless-тестов.
- Submit по-прежнему только вручную; `WarehouseWorkspaceController` не вызывает `executeReceipt` при импорте.

### Acceptance criteria

- [x] Импорт на пустом диалоге заменяет placeholder одной или N строками; на частично заполненном — **append** без удаления пользовательских строк.
- [x] Склад/ячейка остаются пустыми до выбора пользователя; `requireSubmission` без изменений.
- [x] Успешный импорт не вызывает `executeReceipt` / Warehouse API.
- [x] `WarehouseReceiptDialogSupportTest` (+ новые тесты) PASS.
- [x] Соответствие TMP UI Standard для кнопки и сообщений об ошибке.
- [x] Ручная GUI-приёмка PO по чеклисту (pilot `tmp_pilot`, импорт Excel в диалоге поступления) — **PASS** (2026-12-21).

### Required tests

- FX/unit: импорт в таблицу, append, placeholder removal, ошибка парсера visible, no auto-submit (mock/spy на ViewModel не требуется — отсутствие вызова API в тесте диалога).

### Verification commands

```powershell
mvn -pl :tmp-ui-shell -Dtest=WarehouseReceiptDialogSupportTest,OneCSupplierOrderXlsxParserTest test
git diff --check
```

### Start Gate (PLANNED → READY)

- **STAGE-3.5.16** = **DONE**;
- явная авторизация PO на **старт STAGE-3.5.17**;
- нет регрессионных blockers по Receipt dialog.

### Documentation updates (on DONE)

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG; при необходимости строка в `STAGE-3.5-WAREHOUSE.md` (substages 3.5.16–3.5.17).

### Product acceptance (closure)

- PO **PASS** (2026-12-21): все пункты ручного GUI-чеклиста (кнопка импорта, placeholder/append, ошибки, отмена FileChooser, редактирование строк, валидация склада/ячейки; оформление поступления — по сценарию PO).

**Next on success:** нет обязательного follow-up в Warehouse Receipt track; packaging defect → **PKG-JPACKAGE-001**.

---

## PKG-JPACKAGE-001 — tmp-bootstrap-app `-Ppackage` jpackage destination ordering

**Status:** DONE
**Track:** Build / packaging (infrastructure)
**Discovered:** STAGE-3.5.17 verification (2026-12-21)
**Depends on:** none
**Module:** `tmp-bootstrap-app`

### Problem

`mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests` завершается ошибкой jpackage:

`Application destination directory .../dist/jpackage/TMP already exists`

Наблюдаемый порядок в `pre-integration-test`: execution `copy-jpackage-launchers` создаёт/заполняет `dist/jpackage/TMP` **до** `jpackage-app-image`, тогда как `prepare-jpackage-input` должен очищать `dist/jpackage` перед сборкой. Дополнительно в POM profile `-Ppackage` задублирован `maven-antrun-plugin` (Maven warning: duplicate plugin declaration).

### Goal

Один согласованный pipeline package profile: гарантированное удаление `dist/jpackage` (или `TMP`) перед `jpackage`, overlay launchers **после** успешного `jpackage-app-image`, без ручного обхода.

### Allowed code scope

- `tmp-bootstrap-app/pom.xml` (profile `package` only)

### Forbidden

- изменения application modules (`tmp-ui-shell`, `tmp-warehouse`, …) в рамках этой задачи;
- изменение pilot scripts / credentials;
- принудительный `taskkill` TMP без явного согласования PO (если потребуется — отдельная оговорка в задаче).

### Acceptance criteria

- [x] Повторный запуск `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests` при существующем `dist/jpackage/TMP` завершается **SUCCESS**.
- [x] `dist/jpackage/TMP/TMP.exe` и overlay `Start-TMP.cmd` / `Start-TMP-Host.ps1` присутствуют после сборки.
- [x] Нет duplicate `maven-antrun-plugin` warning в effective model для profile `package` (или документированное исключение).
- [x] Документация сборки (при наличии ссылки на `-Ppackage`) согласована.

### Verification commands

```powershell
mvn -pl :tmp-bootstrap-app -am install -DskipTests
mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests
git diff --check
```

### Start Gate (PLANNED → READY)

- явная авторизация PO на старт packaging corrective;
- нет конфликта с активной ручной приёмкой другого Stage.

### Documentation updates (on DONE)

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

---

# PROD-CONSUMPTION — вкладка «Списанные материалы»

**Track status:** **CLOSED** (2026-12-22) — **PROD-CONSUMPTION-000…004** **DONE**; pilot GUI **6/6 PASS** PO (заказ №26127337 + empty №26095229 + Excel).
**Track:** Production order card (post Stage 7)
**Audit:** ACCEPTED by PO (2026-12-21)
**PO decisions:** зафиксированы 2026-12-21 (источник = `production.production_release_material_lines.actual_quantity` проведённых Release)
**Git baseline:** `04083844219f1a8d5ac70d6d031ab03e6e5cf541`
**Production Specification:** v2.10 §15.4 / §18.1 / §23
**Pilot control scenario:** заказ №26127337 — `101.208белый` 5,984 м.; `103.232белый` 5,680 м.
**Out of scope for this track:** исправление `JdbcWarehouseHistoryReadQuery` (отдельный дефект `DEFECT-WH-HISTORY-CONSUMPTION-DELTA`)

### Утверждённые технические решения

1. Источник — только `actual_quantity` проведённых Production Release выбранного `source_order_id`.
2. Агрегация по `material_reference_id`, `BigDecimal`.
3. Все проведённые частичные и повторные выпуски.
4. Нулевые итоги не отображать.
5. Возвраты, сторно, standalone Warehouse Consumption, перемещения, резервирования — не учитывать.
6. Отмена после частичного выпуска сохраняет ранее выполненные списания в отчёте.
7. Запрещены `warehouse_operations.quantity`, SQL истории склада, временная корреляция движений.
8. Без новых таблиц, регистров, миграций и хранилищ агрегатов.
9. Read-only `ProductionQueryApi.listConsumedMaterials(orderId)`.
10. Право `production.order.view`.
11. Справочник материалов: расширить существующий trusted backend `WarehouseReferenceQueryApi` lookup по `material_reference_id`. Не вызывать user-facing `WarehouseQueryApi.listMaterialReferences()`. Не расширять складские права пользователя производства. UI не вызывает `WarehouseReferenceQueryApi` (существующий ArchUnit). `ProductionQueryApi` проверяет `production.order.view` до чтения.
12. Вкладка доступна при любом состоянии заказа.
13. Столбцы: артикул, наименование, цвет, ЕИ, фактически списанное количество.
14. `size` в идентичности `material_reference_id`, без отдельного столбца; разные id не объединять. Визуально одинаковые строки с разными id — принятое ограничение.
15. Сортировка: артикул, цвет, ЕИ, `material_reference_id`.
16. Excel строится на том же агрегате, что GUI.
17. XLSX через имеющийся Apache POI.
18. Шапка Excel: номер заказа, заказчик, дата формирования `ДД.ММ.ГГГГ ЧЧ:ММ` в `ZoneId` карточки Production.
19. Пустой заказчик — «—».
20. Количество в Excel — числовой формат без необоснованного округления; учесть IEEE-754 ограничение Excel (~15 значащих цифр) при `NUMERIC(19,6)`.
21. Имя файла: `Списанные материалы - {номер заказа}.xlsx`.

Неразрешённый display reference (`material_reference_id` отсутствует в Warehouse) — fail-closed ошибка чтения, без подстановки вымышленных артикула/наименования.

---

## PROD-CONSUMPTION-000 — фиксация решений и подготовка задач

**Status:** DONE
**Stage:** PROD-CONSUMPTION
**Depends on:** принятый PO аудит PROD-CONSUMPTION (2026-12-21)
**Module:** documentation only

### Goal

Зафиксировать решения PO, обновить Production Specification и зарегистрировать подзадачи реализации без изменения кода и БД.

### Required documents

- Production Specification v2.10 §15.4 / §18.1 / §23;
- решения PO 2026-12-21;
- `TASK-TEMPLATE.md`.

### Allowed code scope

- нет. Только документы development-control и Production Specification.

### Forbidden

- исходный код приложения;
- БД / миграции;
- старт PROD-CONSUMPTION-001;
- commit / push;
- исправление `DEFECT-WH-HISTORY-CONSUMPTION-DELTA`.

### Acceptance criteria

- [x] Аудит зафиксирован как принятый PO.
- [x] Решения PO записаны в WORK-QUEUE и Production Specification v2.10.
- [x] Подзадачи 000–004 и отдельный дефект истории склада зарегистрированы с зависимостями и AC.
- [x] Контрольный сценарий пилота №26127337 зафиксирован.
- [x] Приёмка PO пакета документации PROD-CONSUMPTION-000 (2026-12-22).

### Verification commands

```powershell
git diff --check
```

### Documentation updates

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG; Production Specification; CONTEXT-MAP (только версия Production Spec для Stage 7).

**Next on success:** после приёмки PO — PROD-CONSUMPTION-001 (не стартовать до явного разрешения).

---

## PROD-CONSUMPTION-001 — Backend query списанных материалов

**Status:** DONE
**Stage:** PROD-CONSUMPTION
**Depends on:** PROD-CONSUMPTION-000 PO acceptance
**Module:** `tmp-production` (+ минимальное расширение `WarehouseReferenceQueryApi` в `tmp-warehouse`)

### Goal

Read-only агрегат фактически списанных материалов заказа по `orderId`.

### Required documents

- Production Specification v2.10 §15.4 / §18.1 / §20;
- Constitution принцип 28;
- ADR-035 / ADR-036 (Release + Consumption atomicity — только для согласованности тестов).

### Required code context

- `ProductionQueryApi` / `DefaultProductionQueryApi`;
- `ProductionReleaseRepository` / `JdbcProductionReleaseRepository`;
- `WarehouseReferenceQueryApi` / `DefaultWarehouseReferenceQueryApi`;
- `WarehouseReferenceQueryPort`;
- `ReleaseProductsPostgresIT` (существующие rollback proofs).

### Allowed code scope

- `tmp-production/src/main/java/com/tmp/production/api/ProductionQueryApi.java`;
- `tmp-production/src/main/java/com/tmp/production/application/DefaultProductionQueryApi.java`;
- новый query-service агрегации в `tmp-production`;
- `ProductionReleaseRepository` + JDBC adapter — выборка проведённых Release по `source_order_id`;
- `WarehouseReferenceQueryApi` + default implementation — lookup по id;
- Production port/adapter reference lookup;
- `ProductionAutoConfiguration` wiring;
- тесты `tmp-production` и узкий тест `WarehouseReferenceQueryApi`;
- architecture tests только если нужно подтвердить запрет UI на `WarehouseReferenceQueryApi` и запрет `listMaterialReferences` для этого query.

### Forbidden

- GUI / FXML / Excel;
- чтение `warehouse_operations` / `warehouse_movements` / History SQL;
- `WarehouseQueryApi.listMaterialReferences()`;
- новые таблицы, миграции, регистры;
- изменение release/consumption posting;
- исправление `JdbcWarehouseHistoryReadQuery`;
- PROD-CONSUMPTION-002+.

### Implementation requirements

- `production.order.view` до любых чтений;
- только `posted = TRUE` Release выбранного заказа;
- сумма `actual_quantity` по `material_reference_id`;
- нулевые итоги исключить;
- сортировка: артикул, цвет, ЕИ, id;
- display через `WarehouseReferenceQueryApi` lookup по id;
- отсутствующий reference — fail-closed;
- без записи в БД.

### Acceptance criteria

- [x] `listConsumedMaterials(orderId)` возвращает агрегат по проведённым Release.
- [x] Частичные и повторные выпуски суммируются; одинаковый `material_reference_id` объединяется.
- [x] Разные `material_reference_id` не объединяются.
- [x] Нулевые итоги отсутствуют.
- [x] DRAFT Release, чужой заказ, transfer/reservation/standalone consumption не влияют.
- [x] После отмены производства ранее проведённые списания остаются в результате (posted Release не изменяется; агрегат read-only).
- [x] Нет права `production.order.view` → отказ; складские права пользователя не требуются.
- [x] Согласованность: агрегат следует posted `actual_quantity`; rollback Release+Consumption не создаёт posted строк (существующие IT ReleaseProductsPostgresIT).
- [x] Нет изменений схемы БД.

### Required tests

- unit агрегации (partial + repeated + zero skip + sort + distinct ids);
- permission test;
- PostgreSQL IT: successful release updates aggregate; partial release; repeated release; consumption/release failure rollback leaves aggregate unchanged;
- Warehouse reference lookup by id.

### Verification commands

```powershell
mvn -pl :tmp-production -am test
mvn -pl :tmp-warehouse -Dtest=DefaultWarehouseReferenceQueryApiTest test
git diff --check
```

### Start Gate (PLANNED → READY)

- PO принял PROD-CONSUMPTION-000;
- явная авторизация PO на старт 001.

### Documentation updates (on DONE)

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

**Next on success:** PROD-CONSUMPTION-002.

---

## PROD-CONSUMPTION-002 — вкладка «Списанные материалы»

**Status:** DONE
**Stage:** PROD-CONSUMPTION
**Depends on:** PROD-CONSUMPTION-001 DONE
**Module:** `tmp-ui-shell`

### Goal

Вкладка карточки производственного заказа с read-only таблицей списанных материалов.

### Required documents

- Production Specification v2.10 §15.4 / §23;
- TMP UI Standard (TableView).

### Required code context

- `ProductionWorkbenchScreen.fxml` (`orderCardTabs`);
- `ProductionWorkbenchController` / `ProductionWorkbenchViewModel`;
- `ProductionQueryApi.listConsumedMaterials`.

### Allowed code scope

- `tmp-ui-shell/src/main/resources/com/tmp/ui/shell/screen/production/ProductionWorkbenchScreen.fxml`;
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/screen/production/ProductionWorkbenchController.java`;
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/screen/production/ProductionWorkbenchViewModel.java`;
- новая row-модель вкладки;
- тесты Production workbench (FX/ViewModel).

### Forbidden

- Excel export (задача 003);
- прямые вызовы `WarehouseReferenceQueryApi` / `WarehouseQueryApi` из UI;
- редактирование таблицы;
- изменение release/consumption;
- исправление истории склада.

### Implementation requirements

- вкладка рядом с «Обзор» и «Позиции»;
- доступна при любом состоянии заказа;
- пустая таблица без списаний;
- столбцы PO;
- загрузка в том же цикле, что `reloadCurrentOrder` / «Обновить» / открытие карточки;
- количество через существующий decimal UI format.

### Acceptance criteria

- [x] Три вкладки: «Обзор», «Позиции», «Списанные материалы».
- [x] Таблица read-only, столбцы PO, сортировка backend.
- [x] Пустое состояние без списаний.
- [x] После выпуска / обновления карточки таблица перечитывается.
- [x] UI не вызывает Warehouse API.
- [x] FX/ViewModel tests PASS.

### Required tests

- FX: наличие вкладки и колонок;
- ViewModel: загрузка агрегата, пустой список, refresh.

### Verification commands

```powershell
mvn -pl :tmp-ui-shell -Dtest=ProductionWorkbenchControllerFxTest,ProductionWorkbenchViewModelTest test
git diff --check
```

### Start Gate (PLANNED → READY)

- PROD-CONSUMPTION-001 = DONE;
- явная авторизация PO на старт 002.

### Documentation updates (on DONE)

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

**Next on success:** PROD-CONSUMPTION-003.

---

## PROD-CONSUMPTION-003 — выгрузка XLSX списанных материалов

**Status:** DONE
**Stage:** PROD-CONSUMPTION
**Depends on:** PROD-CONSUMPTION-002 DONE
**Module:** `tmp-ui-shell`

### Goal

Выгрузка `.xlsx` того же агрегата, что отображается на вкладке.

### Required documents

- Production Specification v2.10 §15.4;
- решения PO по шапке, имени файла, пустому заказчику, числовому количеству.

### Required code context

- агрегат вкладки PROD-CONSUMPTION-002;
- `OrderQueryService` / уже загруженные номер и заказчик карточки;
- Apache POI (`poi-ooxml` уже в `tmp-ui-shell`);
- `FileChooser` pattern (`WarehouseReceiptDialogSupport` / Order Import).

### Allowed code scope

- новый XLSX writer в `tmp-ui-shell`;
- кнопка выгрузки на вкладке «Списанные материалы»;
- controller/viewmodel hooks FileChooser;
- unit-тесты writer.

### Forbidden

- новая Maven-зависимость;
- повторный расчёт агрегата из другого источника;
- изменение Backend query кроме использования уже готового контракта;
- запись в БД.

### Implementation requirements

- шапка: номер заказа, заказчик («—» если пусто), дата `ДД.ММ.ГГГГ ЧЧ:ММ`;
- таблица = текущий агрегат GUI;
- количество — числовая ячейка без необоснованного округления;
- проверить ограничения точности Excel (IEEE-754); зафиксировать результат проверки в VERIFICATION-LOG;
- имя файла `Списанные материалы - {номер заказа}.xlsx`;
- отмена FileChooser ничего не пишет.

### Acceptance criteria

- [x] Файл XLSX содержит шапку PO и строки вкладки.
- [x] Пустой заказчик → «—».
- [x] Имя файла по шаблону PO.
- [x] Количество числовое; проверка точности Excel выполнена и задокументирована.
- [x] Нет новой зависимости.
- [x] Writer tests PASS.
- [x] Ручная/automated verification closure PO (2026-12-22).

### Required tests

- unit: шапка, «—», строки, numeric quantity, filename;
- отмена chooser.

### Verification commands

```powershell
mvn -pl :tmp-ui-shell -Dtest=ProductionConsumedMaterialsXlsxWriterTest test
git diff --check
```

Имя тестового класса допускается уточнить при реализации.

### Start Gate (PLANNED → READY)

- PROD-CONSUMPTION-002 = DONE;
- явная авторизация PO на старт 003.

### Documentation updates (on DONE)

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

**Next on success:** PROD-CONSUMPTION-004.

---

## PROD-CONSUMPTION-004 — пилотная сверка заказа №26127337

**Status:** DONE
**Stage:** PROD-CONSUMPTION
**Depends on:** PROD-CONSUMPTION-003 DONE
**Module:** verification / pilot GUI (без изменения данных)

### Goal

Подтвердить на `tmp_pilot` контрольный сценарий вкладки и Excel для заказа №26127337.

### Required documents

- Production Specification v2.10 §15.4;
- `docs/pilot/PILOT-ENVIRONMENT.md`.

### Allowed code scope

- нет production code, кроме случая дефекта в scope 001–003 (тогда отдельный corrective, не расширение scope).

### Forbidden

- изменение данных пилота;
- миграции;
- исправление истории склада.

### Acceptance criteria

- [x] Карточка Production заказа №26127337, вкладка «Списанные материалы»:
  - `101.208белый` / Рама 67/70 SL / Белый / м. / 5,984
  - `103.232белый` / Створка 80/70 SL / Белый / м. / 5,680
- [x] Excel содержит те же строки, шапку с номером `26127337` и заказчиком `ООО"Статус"`.
- [x] Read-only DB corroboration допускается без вывода credentials.
- [x] Ручная GUI-приёмка PO (6/6 PASS, 2026-12-22).

### Verification commands

```powershell
git diff --check
```

Ручная проверка GUI/Excel на pilot — PO. Агент TMP.exe не запускает без отдельного разрешения.

### Start Gate (PLANNED → READY)

- PROD-CONSUMPTION-003 = DONE;
- явная авторизация PO на пилотную сверку.

### Documentation updates (on DONE)

- WORK-QUEUE; STATUS; IMPLEMENTATION-LOG; VERIFICATION-LOG.

---

## DEFECT-WH-UI-UOM-BOUNDARY — UI parser must not import Warehouse domain UnitOfMeasure

**Status:** DONE
**Stage:** Warehouse / UI boundary (обнаружено целевыми проверками STAGE-3.5.15)
**PO acceptance:** 2026-12-28
**Depends on:** none
**Module:** `tmp-warehouse` (public `UnitOfMeasureKeys`) + `tmp-ui-shell` (parser)

### Problem

`Stage6WarehouseArchitectureTest.uiShellUsesOnlyWarehousePublicApi` и `externalModulesUseOnlyWarehousePublicApi` падают: `OneCSupplierOrderXlsxParser` импортирует `com.tmp.warehouse.domain.UnitOfMeasure` и вызывает `UnitOfMeasure.requireCode`.

### Goal

Убрать зависимость `tmp-ui-shell` от Warehouse domain. Сохранить семантику Excel-импорта STAGE-3.5.16/3.5.17. Единый источник правил ЕИ остаётся Warehouse domain; UI вызывает только Public API.

### Allowed code scope

- `tmp-warehouse/src/main/java/com/tmp/warehouse/api/UnitOfMeasureKeys.java`
- `tmp-ui-shell/src/main/java/com/tmp/ui/shell/screen/warehouse/OneCSupplierOrderXlsxParser.java`
- небольшой регрессионный тест публичного контракта
- development-control

### Forbidden

- ослабление ArchUnit; исключения для парсера; дублирование списка ЕИ в UI; изменение правил импорта; схема БД; `tmp_pilot`; DEFECT-WH-HISTORY-CONSUMPTION-DELTA; Stage 8; commit/push

### Acceptance criteria

- [x] парсер не импортирует `com.tmp.warehouse.domain`
- [x] нормализация/отказ ЕИ делегированы существующему `UnitOfMeasure.requireCode` через Public API
- [x] `OneCSupplierOrderXlsxParserTest` PASS
- [x] `WarehouseReceiptDialogSupportTest` PASS
- [x] `Stage6WarehouseArchitectureTest` 12/12 PASS
- [x] `git diff --check` PASS

---

## DEFECT-WH-HISTORY-CONSUMPTION-DELTA — корреляция движений CONSUMPTION в истории склада

**Status:** DONE
**PO acceptance:** 2026-12-28
**Stage:** Warehouse History (вне трека PROD-CONSUMPTION)
**Depends on:** none
**Module:** `tmp-warehouse` (+ `tmp-ui-shell` History display; `tmp-production` IT regression)

### Problem

`JdbcWarehouseHistoryReadQuery` для `CONSUMPTION` берёт `quantity_delta` через LATERAL join с окном `created_at … updated_at + 5 seconds` и `ORDER BY wm.id LIMIT 1`. Если несколько списаний одного материала из одной ячейки происходят в пределах 5 секунд, история может показать чужую дельту. `warehouse_operations.quantity` при этом хранит остаток после списания, не величину расхода.

Доказательство аудита PROD-CONSUMPTION (read-only, `tmp_pilot`, 2026-12-21): выпуск заказа 26095471, 17 операций `CONSUMPTION` одной ячейки; окно Истории склеивает дельты. Узкое окно `[created_at, updated_at]` совпало с `actual_quantity` Release.

### Goal

Зарегистрировать дефект. Исправление — отдельной задачей после решения PO. **Не входит в PROD-CONSUMPTION.**

### Forbidden in PROD-CONSUMPTION

- любые правки `JdbcWarehouseHistoryReadQuery` и UI Истории.

### Acceptance criteria (implementation 2026-12-28)

- [x] История `CONSUMPTION` показывает величину именно этой операции (через `operation_id` + `quantity_delta`).
- [x] Несколько последовательных списаний одного материала/ячейки не смешивают дельты.
- [x] Production consumed-materials query по-прежнему не использует History SQL.
- [x] V60 миграция; engine write path; MOVE destination; legacy «—»; specs обновлены; targeted tests PASS.
- [x] PO acceptance → DONE (2026-12-28; AC-01…AC-17; дополнительные тесты 104/104 PASS).

**Next on success:** не блокирует PROD-CONSUMPTION. STAGE-3.5.15 overall **DONE** (PO 2026-12-28).

---

## PILOT-RESET-001 — полная очистка tmp_pilot и подготовка ручной приёмки

**Status:** DONE
**PO acceptance:** 2026-12-28 (7/7 ручных пунктов; login тройки пользователей)
**Stage:** Pilot / STAGE-3.5.15 environment
**Depends on:** PO decision 2026-12-28; контрольный коммит `6cf7c27800816ca518353055f519b9834d53b4cc`
**Module:** operations only (`tmp_pilot` @ `tmp-stage5-pg`; `scripts/pilot/`; packaged TMP)

### Goal

Полностью очистить `tmp_pilot`, сохранить только `pilot_admin`, `pilot_storekeeper`, `pilot_master` (логины, идентификаторы, password_hash без изменения), применить актуальный Flyway (вкл. V58–V60), собрать пакет TMP, подготовить чистую среду для ручной приёмки STAGE-3.5.15.

### Acceptance criteria

- [x] Pre-reset full backup + restore-check (TOC; временная `tmp_pilot_restore_check`)
- [x] Только `tmp_pilot` затронута; другие БД / Docker volumes не изменялись
- [x] Три согласованных пользователя ACTIVE; прочие пользователи приложения удалены
- [x] Роли/права трёх пользователей восстановлены из pre-reset export (вкл. Security Administrator / Кладовщик / Мастер производства)
- [x] Бизнес-данные (заказы, склады, остатки, движения, production states) — 0
- [x] Системные справочники V58/V59 (colors **860**, mappings **245**) присутствуют
- [x] Flyway **V60**; `warehouse_movements.operation_id` + FK + индекс
- [x] Пакет TMP собран (`install` + `pre-integration-test -Ppackage`); полный reactor не запускался
- [x] Пилотный запуск без `-ApplyMigrations`; JDBC → `tmp_pilot` как `tmp_pilot_app`
- [x] Финальная проверка: users **3** (все статусы); `user_ui_preferences` очищены; export вне Git
- [x] PO acceptance → DONE (2026-12-28)

### Forbidden (observed)

- Новая постоянная БД; commit/push; изменение кода/миграций/pom; полный reactor; тестовые заказы/склады в рамках задачи.

**Next on success:** ожидание ручной приёмки STAGE-3.5.15 PO; не заполнять пилот автоматически.

---

# Stage 8 — Cutting Optimization

**Stage status:** NOT STARTED (Start Gate PASSED; первая задача READY; реализация не начата)
**Start Gate:** PASSED (PO 2026-12-28)
**Documentation:** STAGE-8-CUTTING-DOCS-000 = DONE (принято PO 2026-12-23)
**Planning:** STAGE-8-CUTTING-PLAN-000 = DONE (детальный план принят PO 2026-12-28)
**Start Gate task:** STAGE8-000 = DONE
**First implementation task:** STAGE8-001A = DONE; STAGE8-001B = DONE; STAGE8-001C = DONE; STAGE8-001D = DONE; STAGE8-001E = DONE; STAGE8-001F = DONE; STAGE8-001G = DONE; STAGE8-001H = READY
**Other implementation tasks:** PLANNED; STAGE8-FINAL = PLANNED
**Control commit (Start Gate):** `819d1f98b40cd0f39908e7af8480e81cc76825bd`
**Planning baseline commit:** `9a9e87881eef976f706bc3e5c1e7d92a02251284`
**Manifest:** `docs/development-control/stages/STAGE-8-CUTTING-OPTIMIZATION.md`

Родительские `STAGE8-001`…`STAGE8-012` сохранены как контейнеры. Исполняются 55 задач: подзадачи и `STAGE8-FINAL`. Родитель не переводится в READY.

PO: реализация последовательная; одновременно не более одной implementation-задачи; параллельные треки без отдельного разрешения запрещены.

Общие запреты implementation-задач: commit/push без запроса PO; `tmp_pilot` без допуска; полный reactor как обязательный шаг. STAGE8-001A не начинается без отдельной команды PO.

Общие правила verification implementation-задач: целевые тесты модуля задачи; при необходимости `-am install -DskipTests` для ограниченной группы артефактов; неизбирательный `-am test` зависимых модулей не используется; SNAPSHOT соответствуют текущему коду; тест на устаревшем артефакте не подтверждает текущую реализацию; Flyway на чистой и непустой тестовой БД; `tmp_pilot` не используется; успешный тест не закрывает несвязанный AC; полный reactor DEFERRED и не PASS.

Решения PO 2026-12-28: ручное назначение способа учёта; PDF-библиотека не утверждена до STAGE8-012B; собственное ядро без сторонних solver-зависимостей; полный reactor не условие Start Gate.

Рекомендуемые модели: Composer — локальная реализация/тесты; Grok — межмодульные контракты, алгоритмы, атомарные TX.

---

## STAGE-8-CUTTING-DOCS-000 — формирование комплекта проектной документации

**Status:** DONE
**Stage:** 8
**Depends on:** STAGE-8-CUTTING-AUDIT accepted by PO; PO decisions 2026-12-23; финальная приёмка PO 2026-12-23
**Module:** documentation only

### Goal

Подготовить полный непротиворечивый комплект проектной документации Stage 8 без изменения кода, схемы и данных.

### Acceptance criteria

- [x] Каноническая Cutting Spec актуализирована без дубля Final/v2-файла.
- [x] ADR-041…047 добавлены; ADR-034 обозначен superseded.
- [x] Смежные спецификации и интеграционные документы обновлены.
- [x] Stage 8 Manifest и Context Rules подготовлены.
- [x] Implementation tasks зарегистрированы как PLANNED.
- [x] Приёмка PO пакета документации (2026-12-23).

---

## STAGE-8-CUTTING-PLAN-000 — детальная декомпозиция Cutting Optimization

**Status:** DONE
**Stage:** 8
**Parent:** —
**Depends on:** STAGE-8-CUTTING-DOCS-000 DONE; STAGE-3.5.15 DONE; контрольный коммит `9a9e87881eef976f706bc3e5c1e7d92a02251284`
**Module:** documentation only

### Goal

Подготовить полный поэтапный план реализации Stage 8 без начала разработки кода и без прохождения Start Gate.

### Scope

Изучение утверждённой документации и необходимых публичных контрактов; декомпозиция STAGE8-001…012; AC; контрольные точки; чеклист Start Gate; актуализация control-документов.

### Out of scope

Код, Maven-модули, pom.xml, SQL, тесты, БД, `tmp_pilot`, сборки, автотесты, полный reactor, commit/push, READY первой задачи, самостоятельный Start Gate.

### Required documents

Cutting Spec v2.2; Integration Contract v1.2; Migration Policy v1.1; Warehouse v1.24 §8/§16/§16A; Production v2.12 §15.4/§17/§17A/§17B; OM v1.13 §5.4/§15.1; Database v1.3 приложение Д; Security Cutting permissions; Capability Engine; Document Engine v1.2; UI Standard §39C; ADR-041…047; Stage 8 Manifest/Context Rules; Master Plan Stage 8; control docs.

### Required code context

Публичные контракты: `SpecificationLineDto`, `WarehouseQueryApi`/`WarehouseCommandApi`, `StockPosition`/`StockQuantity`, `is_production` V45, Production `CuttingPlanId` links, отсутствие `tmp-cutting`, Flyway V60.

### Allowed code scope

Нет. Только development-control и Stage 8 Manifest/Context Rules. Утверждённые спецификации не переписывать.

### Forbidden

См. Out of scope. Не пересматривать принятые бизнес-требования без существенного нового противоречия.

### Schema / contracts

Нет изменений.

### Acceptance criteria

- [x] Проверены версии спецификаций, Git HEAD и состояние зависимостей.
- [x] STAGE8-001…012 декомпозированы с трассировкой, AC, verification, STOP.
- [x] Контрольные точки и чеклист Start Gate подготовлены.
- [x] Implementation tasks остаются PLANNED; первая задача не READY.
- [x] Код, тесты, миграции и БД не изменялись.
- [x] Приёмка детального плана PO (2026-12-28), включая четыре решения PO и корректировку графа.

### Required tests

Нет автотестов. `git diff --check`.

### Negative scenarios

Обнаружение существенного противоречия спецификаций → blocker, без самостоятельной трактовки.

### Manual GUI

Не применимо.

### Compatibility

Существующий Warehouse/Production контур не изменяется.

### Cursor model

Grok — архитектурная декомпозиция.

### New chat

После приёмки плана PO — новый чат на Start Gate / первую implementation-задачу.

### STOP

Start Gate не проходить. Реализацию не начинать. READY не выставлять.

### Expected result

Детальный план принят; PLAN-000 = DONE; implementation PLANNED; Start Gate NOT PASSED.

### Verification commands

```powershell
git status --short
git diff --stat
git diff --name-only
git diff --check
```

---

## STAGE8-000 — Start Gate Stage 8

**Status:** DONE
**Stage:** 8
**Parent:** —
**Depends on:** STAGE-8-CUTTING-PLAN-000 accepted by PO
**Module:** documentation / control only

### Goal

Зафиксировать решение PO о прохождении Start Gate. Агент Start Gate самостоятельно не проходит.

### Scope

Чеклист условий Start Gate; запись решения PO; после PASS — перевод только первой разрешённой implementation-задачи в READY по указанию PO.

### Out of scope

Реализация Stage 8; изменение спецификаций; пилотные миграции; STAGE8-001A.

### Dependencies / modules

Control docs. Код не меняется.

### Required context

Manifest §3; этот чеклист; STATUS; BLOCKERS.

### Schema / contracts

Нет.

### Acceptance criteria

- [x] PO явно принял детальный план.
- [x] PO явно объявил Start Gate PASSED (2026-12-28).
- [x] До решения PO все implementation tasks оставались PLANNED.
- [x] Агент выполнил проверки Start Gate без реализации и без самостоятельного PASS.
- [x] После приёмки PO: STAGE8-001A = READY; остальные implementation-задачи PLANNED; реализация не начата.

### Verification

`git diff --check`. Код не собирается.

### Negative / GUI / compatibility

Не применимо.

### Cursor model

Composer.

### New chat

Да — Start Gate в отдельном коротком чате после приёмки плана.

### STOP

STAGE8-001A не начинать без отдельной команды PO.

### Expected result

Start Gate PASSED; STAGE8-000 DONE; STAGE8-001A READY; реализация не начата.

### Start Gate checklist (фактическое состояние на 2026-12-28, STAGE8-000)

| # | Требование | Факт | Доказательство | Статус | Действие |
|---|---|---|---|---|---|
| 1 | Документация Stage 8 принята PO | DOCS-000 DONE 2026-12-23 | WORK-QUEUE / STATUS | PASS | нет |
| 2 | Cutting Spec v2.2, ADR-041…047, Contract v1.3, Migration Policy v1.1 | Accepted; ссылки синхронизированы | файлы спецификаций | PASS | нет |
| 3 | Warehouse v1.24, Production v2.13, OM v1.13, Database v1.3, Security v2.1, ADR v1.27 | версии в файлах | заголовки спецификаций | PASS | нет |
| 4 | STAGE-3.5.15 принят | DONE 75/75 | STATUS / checklist | PASS | нет |
| 5 | Контрольный коммит Start Gate | HEAD = `819d1f98b40cd0f39908e7af8480e81cc76825bd` | `git rev-parse HEAD` | PASS | нет |
| 6 | Нет активных blockers | BLOCKERS: NONE | BLOCKERS.md | PASS | нет |
| 7 | Детальный план принят PO | PLAN-000 DONE 2026-12-28 | WORK-QUEUE / STATUS | PASS | нет |
| 8 | Решение Start Gate PO | PASSED 2026-12-28 | STATUS / PO | PASS | нет |
| 9 | STAGE7-008A | PLANNED | WORK-QUEUE | PASS (не блокирует) | не стартовать как зависимость Stage 8 |
| 10 | Stage 3.4 final manual UI | PENDING | STATUS | PASS (не блокирует) | Cutting читает OM API |
| 11 | Write-off redesign | deferred | STATUS | PASS (не блокирует) | использовать текущий Consumption |
| 12 | B3-MA-13-01 / 13-02-FIX1 | PARTIAL manual GUI | WORK-QUEUE | PASS (не блокирует) | не смешивать с Stage 8 |
| 13 | Encoding verify-tmp-pilot-backup.ps1 | non-blocking defect | VERIFICATION-LOG | PASS (не блокирует старт) | исправить до пилотной миграции Stage 8 |
| 14 | Full reactor | DEFERRED | STATUS | DEFERRED (не условие Start Gate; не PASS реактора) | не отмечать PASS |
| 15 | Первая implementation после Start Gate | STAGE8-001A READY; остальные PLANNED | WORK-QUEUE | PASS | не начинать 001A без команды PO |
| 16 | Решения PO плана | приняты 2026-12-28 | Manifest §10 | PASS | нет |
| 17 | Граф 55 исполняемых задач | уникальные ID; без циклов; FINAL не предок 012D | WORK-QUEUE / Manifest | PASS | нет |
| 18 | Инструменты Java 21 / Maven 3.9.9 / Docker / Git | версии доступны; сборка не запускалась | информационные команды | PASS | нет |
| 19 | Flyway baseline | latest source = V60; tmp_pilot V60 по VERIFICATION-LOG | migration files; VERIFICATION-LOG | PASS | БД повторно не открывалась |

---

## STAGE8-001 — размерный складской учёт (контейнер)

**Status:** PLANNED
**Parent:** —
**Depends on:** STAGE8-000 PASSED
**Module:** `tmp-warehouse`
**Goal:** контейнер блока CP-1. Исполняются STAGE8-001A…001I.
**STOP:** не реализовывать контейнер целиком.

---

## STAGE8-001A — способы учёта и стандартные длины

**Status:** DONE
**Parent:** STAGE8-001
**Depends on:** STAGE8-000
**Module:** `tmp-warehouse`

### Goal

Ввести хранение способа учёта материала и стандартных длин хлыстов без активации `BAR_LENGTH` на рабочих остатках и без изменения текущего количественного контура.

### Scope

Модель `BAR_LENGTH` / `METER_ONLY` / `PIECE` / сохранение прочих ЕИ; стандартные длины; Flyway; persistence; чтение. Существующие остатки не получают выдуманный состав.

### Out of scope

Операции прихода/перемещения/списания; GUI Cutting; деловые остатки; активация режима на рабочем материале.

### Dependencies

Start Gate. Публичный `WarehouseQueryApi` как образец расширения.

### Required context

Warehouse v1.24 §16A.1–16A.2; ADR-043; Migration Policy v1.1 §2–§3A; Database §3/приложение Д.3; `material_references`; V19/V20.

### Schema

Новые объекты warehouse: способ учёта; стандартные длины. `material_reference_id` и `size` не меняются. Следующий Flyway ≥ V61.

### Contracts

Query: способ учёта и стандартные длины. Mutating Public API чужого модуля не создаётся.

### AC

- [x] Три целевых способа учёта различимы.
- [x] Способ учёта назначается только вручную; автоопределение только по ЕИ отсутствует.
- [x] До явного назначения материал учитывается по существующим правилам.
- [x] Нет массового перевода существующих материалов и нет backfill длин.
- [x] `size` не используется как длина хлыста.
- [x] Существующие операции количества работают как до задачи.
- [x] `BAR_LENGTH` не активирован на рабочих остатках.

### Tests

Целевые unit-тесты модели; целевые migration/persistence IT (Flyway clean + non-empty); необходимые регрессионные тесты Warehouse; релевантные архитектурные тесты. Неизбирательный запуск тестов всех зависимых модулей не предусматривается.

### Negative

Запись длины в `size`; автоконвертация остатков.

### GUI

Не обязательна.

### Compatibility

Production без Cutting; текущий Stock Position quantity.

### Model / chat / STOP

Composer. Можно продолжить чат склада. STOP: попытка активировать BAR_LENGTH до 001F/001G.

### Result

Справочник способов учёта и стандартных длин без смены SoT остатков.

### Verification

При необходимости актуализировать ограниченную группу Maven-артефактов без прогона их тестов:

```powershell
.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse -am install -DskipTests
```

Целевые проверки STAGE8-001A (конкретные классы фиксируются при реализации):

```powershell
.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse -Dtest=<целевые unit-тесты модели и регрессии Warehouse> test
.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse -Dit.test=<целевые migration/persistence IT> verify
.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-architecture-tests -Dtest=<релевантные architecture tests Warehouse/границ> test
```

Полный Maven reactor — DEFERRED; не запускать как обязательный шаг; не отмечать PASS.

---

## STAGE8-001B — размерный состав и LENGTH_UNKNOWN

**Status:** DONE
**Parent:** STAGE8-001
**Depends on:** STAGE8-001A
**Module:** `tmp-warehouse`

### Goal

Доменная модель и persistence размерного состава; существующие длинномерные остатки сохраняют метраж как `LENGTH_UNKNOWN`.

### Scope

Состав `длина × количество`; состояние `LENGTH_UNKNOWN`; инвариант производного метража для подтверждённого состава; запрет двух независимых остатков.

### Out of scope

Изменение складских операций; GUI; активация режима.

### Context

Warehouse §16A.2; Migration Policy §3; ADR-043; `StockPosition` / `StockQuantity`.

### Schema

Состав позиции остатка; признак `LENGTH_UNKNOWN`. Метраж подтверждённого состава производен.

### Contracts

Внутренний домен; Query состава — в 001C.

### AC

- [x] Подтверждённый состав задаёт метраж `sum(длина_мм × количество) / 1000` в `NUMERIC(19,6)`.
- [x] `LENGTH_UNKNOWN` сохраняет текущий метраж и не содержит выдуманных длин.
- [x] Количество хлыстов и метраж не ведутся как два независимых остатка.

### Tests

Unit инвариантов; persistence IT; миграция на непустой БД с существующими количествами.

### Negative

Деление метража на стандартную длину без подтверждения.

### GUI / compatibility

GUI нет. Текущие операции количества не ломаются.

### Model / chat / STOP

Grok на инвариантах SoT, далее Composer. STOP: появление второго независимого quantity.

### Result

Состав хранится; существующий метраж сохранён как неизвестная длина.

### Verification

```powershell
mvn -pl :tmp-warehouse -am verify
```

---

## STAGE8-001C — Query-контракты размерного учёта

**Status:** DONE
**Parent:** STAGE8-001
**Depends on:** STAGE8-001B
**Module:** `tmp-warehouse`

### Goal

Расширить Warehouse Public Query способом учёта, стандартными длинами и размерным составом / `LENGTH_UNKNOWN`.

### Scope

Read-only DTO/методы Query API; architecture guard на internals.

### Out of scope

Command-операции; Cutting module; GUI.

### Context

Warehouse §16A, §17.1; Integration Contract §2.1; текущий `WarehouseQueryApi` / `StockView`.

### Schema

Нет новой, кроме уже введённой в 001A/001B.

### Contracts

Расширение Query. Существующие сигнатуры stock/availability сохраняют совместимость для текущего Production.

### AC

- [x] Query возвращает способ учёта, длины, состав или `LENGTH_UNKNOWN`.
- [x] `LENGTH_UNKNOWN` не выглядит как подтверждённые хлысты.
- [x] Production availability текущего контура не ломается.

### Tests

Contract tests; architecture tests Query vs internals.

### Negative

Утечка persistence entity в API.

### Model / chat / STOP

Composer. STOP: изменение семантики текущего `checkAvailability` без необходимости.

### Verification

```powershell
mvn -pl :tmp-warehouse -am test
mvn -pl :tmp-architecture-tests -am test
```

---

## STAGE8-001D — поступление BAR_LENGTH

**Status:** DONE
**Parent:** STAGE8-001
**Depends on:** STAGE8-001C DONE
**Module:** `tmp-warehouse`

### Goal

Поступление `BAR_LENGTH` принимает подтверждённый размерный состав; метраж производен. Материалы без активированного режима сохраняют текущий Receipt.

### Scope

Receipt / Excel-import confirmation path для состава; отказ выдумывать количество при неоднозначности.

### Out of scope

Move/Transfer/Consumption; GUI Cutting; пилот.

### Context

Warehouse §12, §16A.3; Migration Policy §4; `ReceiptCommand`; Excel import Stage 3.5.16/17.

### Schema

При необходимости — состав в payload операции. Applied migrations не менять.

### Contracts

Расширение Warehouse receipt/operation command. Старый количественный receipt остаётся для неактивированных материалов.

### AC

- [x] Для активированного `BAR_LENGTH` приход без состава отклоняется.
- [x] Подтверждённый состав увеличивает производный метраж.
- [x] Backend может принять подтверждённый состав и предложить состав без проведения. GUI подтверждения хлыстов не реализован — STAGE8-001H.
- [x] Неактивированный материал принимается по текущим правилам.

### Tests

Receipt IT; неоднозначный импорт; rollback операции.

### Negative

Автоокругление числа хлыстов.

### GUI

Минимальная ручная проверка диалога прихода, если UI меняется в этой задаче; иначе GUI в 001H.

### Compatibility

Текущий Receipt неактивированных материалов.

### Model / chat / STOP

Composer. STOP: активация BAR_LENGTH до готовности остальных операций — активация только после 001F+001G, эта задача готовит путь прихода.

### Verification

```powershell
mvn -pl :tmp-warehouse -am verify
```

---

## STAGE8-001E — перемещение, передача, частичные операции

**Status:** DONE
**Parent:** STAGE8-001
**Depends on:** STAGE8-001D
**Module:** `tmp-warehouse`

### Goal

Внутреннее перемещение и межскладская передача/приёмка сохраняют размерный состав, включая частичные операции.

### Scope

Move; Transfer send/receive; partial receive/reject/return — состав следует за количеством физических единиц / подтверждённым метражом.

### Out of scope

Consumption/Adjustment; Cutting; изменение Demand routing.

### Context

Warehouse §13, §16A.2, §16A.6; Transfer Document lifecycle Stage 3.5.

### Schema

Состав на движениях/IN_TRANSIT при необходимости.

### Contracts

Существующие Transfer commands расширяются составом для активированного `BAR_LENGTH`.

### AC

- [x] Подтверждённый состав нельзя переместить как «метры без длины».
- [x] Частичная приёмка сохраняет согласованный состав источника и назначения.
- [x] `LENGTH_UNKNOWN` перемещается с сохранением неизвестного состава и метража.
- [x] Текущий Transfer неактивированных материалов работает.

### Tests

Move/Transfer IT; partial receive; rollback.

### Negative

Потеря длины при send/receive.

### Compatibility

Demand/Transfer Production без Cutting.

### Model / chat / STOP

Grok на частичных Transfer, реализация Composer. STOP: сломанный receive-once.

### Verification

```powershell
mvn -pl :tmp-warehouse -am verify
```

---

## STAGE8-001F — корректировка, списание, History

**Status:** DONE
**Parent:** STAGE8-001
**Depends on:** STAGE8-001E
**Module:** `tmp-warehouse`

### Goal

Adjustment и Consumption сохраняют размерный состав; History показывает согласованный факт операции.

### Scope

Корректировка состава/количества; списание; History read model; V60 `operation_id` сохраняется.

### Out of scope

Write-off redesign; Production Release orchestration Stage 8; GUI Cutting.

### Context

Warehouse §14, §16A.2; History; DEFECT-WH-HISTORY-CONSUMPTION-DELTA (DONE) как регрессионный ориентир.

### Schema

Состав в operation/movement при необходимости.

### Contracts

`consume` / adjustment operation для активированного `BAR_LENGTH`.

### AC

- [ ] Списание подтверждённого состава уменьшает состав и производный метраж согласованно.
- [ ] History отражает операцию и не показывает противоречащие метраж/хлысты.
- [ ] Неактивированные материалы списываются текущим количеством.
- [ ] Write-off UI redesign не входит в задачу.

### Tests

Consumption/Adjustment IT; History projection; regression текущего consume Production.

### Negative

Двойное изменение метража и состава.

### Compatibility

PROD-CONSUMPTION до завершения партий Stage 8 читает прежние факты.

### Model / chat / STOP

Composer. STOP: изменение проведённых исторических операций.

### Verification

```powershell
mvn -pl :tmp-warehouse -am verify
```

---

## STAGE8-001G — подтверждение LENGTH_UNKNOWN и активация режима

**Status:** DONE
**PO decisions:** A1 `PARTIALLY_CONFIRMED`; B1 назначение ≠ активация; C1…C7; C6 право `warehouse.material-settings.update`.
**Parent:** STAGE8-001
**Depends on:** STAGE8-001F
**Module:** `tmp-warehouse`

### Goal

Подтверждаемый переход `LENGTH_UNKNOWN` → состав; активация `BAR_LENGTH` для материала только после готовности операций 001D–001F.

### Scope

Инвентаризация длин как складская операция владельца; предложение состава без автозаписи; активация способа учёта.

### Out of scope

Пилотная миграция; автозаполнение стандартной длиной; Cutting GUI.

### Context

Migration Policy §4–§6; Warehouse §16A.3.

### Schema

Операция подтверждения состава / активации, если требуется журналирование.

### Contracts

Warehouse-owned command подтверждения. Не Public mutating API чужого модуля.

### AC

- [x] Пользователь подтверждает длины; отказ оставляет `LENGTH_UNKNOWN`.
- [x] Частичное подтверждение записывает `PARTIALLY_CONFIRMED`; неизвестный метраж вычисляется и не становится отдельным остатком.
- [x] Назначение `BAR_LENGTH` без активации не блокирует количественные операции над неизвестным остатком.
- [x] Активация `BAR_LENGTH` отклоняется, если обязательные операции состава не готовы.
- [x] Активация `BAR_LENGTH` отклоняется без ручного назначения способа учёта и без полного подтверждения всех положительных остатков материала.
- [x] Частичный остаток, `IN_TRANSIT`/`BLOCKED` без подтверждения и незавершённые передачи блокируют активацию.
- [x] Назначение и активация требуют `warehouse.material-settings.update`; подтверждение — `warehouse.inventory.create`.
- [x] Исторические размеры не выдумываются; автоматический backfill отсутствует.
- [x] `material_reference_id` не меняется.

### Tests

Confirmation IT; partial confirm; activation guard.

### Negative

Скрытый backfill миграции.

### GUI

Сценарий подтверждения — ручная проверка склада.

### Model / chat / STOP

Grok на политике активации. STOP: пилот без допуска PO.

### Verification

```powershell
mvn -pl :tmp-warehouse -am verify
```

---

## STAGE8-001H — GUI размерного складского учёта

**Status:** READY
**Parent:** STAGE8-001
**Depends on:** STAGE8-001G
**Module:** `tmp-ui-shell` + `tmp-warehouse` public API

### Goal

Показать ручное назначение способа учёта в настройках материала, состав, `LENGTH_UNKNOWN` и подтверждение в существующих складских экранах.

### Scope

Warehouse GUI only. UI Standard. Без бизнес-логики в контроллерах сверх вызова application API.

### Out of scope

Раздел «Оптимизация раскроя»; write-off redesign.

### Context

UI Standard; Warehouse GUI Stage 3.5 Остатки/Задачи/История; Query 001C.

### AC

- [ ] Пользователь вручную назначает способ учёта конкретного материала.
- [ ] Пользователь видит `LENGTH_UNKNOWN` и подтверждённый состав.
- [ ] Приход/перемещение/подтверждение доступны без двух противоречащих остатков.
- [ ] Текущие сценарии Stage 3.5.15 не сломаны для материалов без нового назначения.

### Tests

UI tests затронутых экранов; warehouse API tests.

### Manual GUI

Промежуточная приёмка: Остатки, приход BAR_LENGTH, History.

### Model / chat / STOP

Composer. Новый чат UI после складского backend. STOP: логика состава только в контроллере.

### Verification

```powershell
mvn -pl :tmp-ui-shell -am test
```

---

## STAGE8-001I — регрессия и приёмка размерного учёта

**Status:** PLANNED
**Parent:** STAGE8-001
**Depends on:** STAGE8-001H
**Module:** `tmp-warehouse` + затронутый UI

### Goal

Закрыть CP-1: регрессия Warehouse/Production без Cutting; подтвердить отсутствие двух SoT остатка.

### Scope

Регрессионные тесты; чеклист ручной приёмки; без новых функций.

### Out of scope

Деловые остатки; Cutting module.

### AC

- [ ] Регрессия Receipt/Move/Transfer/Adjustment/Consumption/History PASS.
- [ ] Production Launch/Release без Cutting PASS на неактивированных и на `METER_ONLY`/`PIECE`.
- [ ] CP-1 ручная приёмка выполнена или явно ожидает PO.
- [ ] CP-1 комплексная проверка: жизненный цикл размерного остатка, транзакции, конкуренция, количественный контур, права, миграции на непустой БД, Production IT, ручная GUI-приёмка в изолированной тестовой среде.

### Tests

`tmp-warehouse` verify; production public-boundary subset без Cutting; architecture.

### Model / chat / STOP

Composer. STOP: переход к 002 при открытых дефектах SoT.

### Verification

```powershell
mvn -pl :tmp-warehouse -am verify
mvn -pl :tmp-production -am test
```

---

## STAGE8-002 — склад и группы деловых остатков (контейнер)

**Status:** PLANNED
**Parent:** —
**Depends on:** STAGE8-001I
**Module:** `tmp-warehouse`
**Goal:** контейнер CP-2. Исполняются STAGE8-002A…002E.

---

## STAGE8-002A — признаки склада деловых остатков

**Status:** PLANNED
**Parent:** STAGE8-002
**Depends on:** STAGE8-001I
**Module:** `tmp-warehouse`

### Goal

Ввести признак склада деловых остатков и согласовать уникальность с обычным производственным складом.

### Scope

Два признака: производство и деловые остатки; склад остатков также производственный для списания; не больше одного обычного производственного и не больше одного склада остатков; маршрутизация Demand на обычный производственный склад сохраняется.

### Out of scope

Группы остатков; резерв; GUI Cutting.

### Context

Warehouse §16A.4; V45 `uk_warehouses_single_production`; `setProductionWarehouse`.

### Schema

Новый признак; замена/расширение unique index так, чтобы обычный `is_production` без признака остатков оставался единственным destination Demand.

### Contracts

Query/command складов; `findProductionWarehouse` продолжает возвращать обычный производственный склад.

### AC

- [ ] Обычный производственный склад остаётся единственным destination текущей маршрутизации.
- [ ] Склад деловых остатков допускается отдельно и является производственным.
- [ ] Второй обычный производственный склад по-прежнему запрещён.

### Tests

Flyway; uniqueness IT; routing regression.

### Negative

Назначение Demand на склад остатков как замена обычному производственному.

### Model / chat / STOP

Grok на инварианте uniqueness. STOP: удаление текущей маршрутизации.

### Verification

```powershell
mvn -pl :tmp-warehouse -am verify
```

---

## STAGE8-002B — группы деловых остатков

**Status:** PLANNED
**Parent:** STAGE8-002
**Depends on:** STAGE8-002A
**Module:** `tmp-warehouse`

### Goal

Группы одинаковых остатков: материал, цвет, длина, место хранения, количество, номер группы, флаг «Учитывать при оптимизации».

### Scope

Модель, persistence, Query. Два одинаковых остатка — одна группа, количество 2.

### Out of scope

Количественный резерв (002C); Cutting approve.

### Context

Warehouse §16A.4; ADR-044; Database Д.3.

### Schema

Группы остатков в schema `warehouse`.

### Contracts

Query групп и доступного количества без резерва либо с нулевым резервом до 002C.

### AC

- [ ] Одинаковые остатки группируются.
- [ ] Номер группы стабилен для группы.
- [ ] Флаг оптимизации по умолчанию включён; выключение исключает группу из будущих расчётов и не удаляет остаток.

### Tests

Unit grouping; persistence; Query.

### Model / chat / STOP

Composer. STOP: отдельный пользовательский номер на каждый физический одинаковый остаток.

### Verification

```powershell
mvn -pl :tmp-warehouse -am test
```

---

## STAGE8-002C — количественный резерв и ожидаемые остатки

**Status:** PLANNED
**Parent:** STAGE8-002
**Depends on:** STAGE8-002B
**Module:** `tmp-warehouse`

### Goal

Warehouse-owned количественный резерв групп, ожидаемые остатки, доступность, освобождение, блокировка группы.

### Scope

`reserve` / `release` / `registerExpected` / `cancelExpected`; available = quantity − active reserve; expected не входят в available; информационные reservation links не меняются; стандартные хлысты не резервируются.

### Out of scope

Cutting approve orchestration (009); GUI.

### Context

Warehouse §8 и §16A.5; ADR-044; Integration Contract §2.2–2.3.

### Schema

Резерв группы к opaque `planId`; ожидаемые остатки к `planId`. Cross-capability FK запрещены.

### Contracts

Trusted Warehouse application commands для будущего Cutting approve. Имена команд не фиксируются окончательно до реализации.

### AC

- [ ] Резерв не превышает количество группы.
- [ ] Конкурентный резерв сверх доступного отклоняется.
- [ ] Expected не увеличивает доступность.
- [ ] Release/cancel идемпотентны.
- [ ] Информационные reservation links сохраняют текущее поведение.

### Tests

Concurrent reserve IT; rollback; informational reservation regression.

### Negative

Резерв стандартных хлыстов; изменение §8 links.

### Model / chat / STOP

Grok на конкуренции и TX. STOP: резерв вне склада деловых остатков.

### Verification

```powershell
mvn -pl :tmp-warehouse -am verify
```

---

## STAGE8-002D — GUI склада и групп деловых остатков

**Status:** PLANNED
**Parent:** STAGE8-002
**Depends on:** STAGE8-002C
**Module:** `tmp-ui-shell`

### Goal

Настройка склада остатков и просмотр групп, флага оптимизации, резерва и ожидаемых остатков.

### Scope

Warehouse Settings / Остатки. Без Cutting workspace.

### AC

- [ ] Можно назначить склад деловых остатков без снятия обычного производственного.
- [ ] Группы, количество, номер, флаг видны.
- [ ] Expected видны и не выглядят как доступный запас.

### Manual GUI

Промежуточная складская приёмка CP-2 UI.

### Model / chat / STOP

Composer. Новый чат UI.

### Verification

```powershell
mvn -pl :tmp-ui-shell -am test
```

---

## STAGE8-002E — регрессия склада деловых остатков

**Status:** PLANNED
**Parent:** STAGE8-002
**Depends on:** STAGE8-002D
**Module:** `tmp-warehouse`

### Goal

Закрыть CP-2.

### AC

- [ ] Routing обычного производственного склада PASS.
- [ ] Concurrent reserve PASS.
- [ ] Stage 3.5 Transfer/Demand regression PASS.

### Verification

```powershell
mvn -pl :tmp-warehouse -am verify
```

---

## STAGE8-003 — публичный lineNumber OM

**Status:** PLANNED
**Parent:** —
**Depends on:** STAGE8-000
**Module:** `tmp-order-management`

### Goal

Production-facing `SpecificationLineDto` отдаёт стабильный `lineNumber` без возврата Revision.

### Scope

Поле в production-facing DTO; заполнение из существующего `line_number`; совместимость `getCurrentItemSpecification` / `getSpecificationById`. UI OM уже имеет `lineNumber` во view — не ломать.

### Out of scope

Генерация отрезков Cutting; изменение коммерческой Revision.

### Context

OM §5.4 / §15.1; `SpecificationLineDto` сейчас без `lineNumber`; persistence `item_specification_lines.line_number`; Production читает `ProductionSpecificationDto`.

### Schema

Новая миграция не ожидается: `line_number` уже хранится. Если обнаружится пробел — только новая Flyway, без правки applied.

### Contracts

Расширение `SpecificationLineDto`. Порядок фабрики/`of(...)` сохранить совместимым либо обновить всех callers в разрешённом scope задачи.

### AC

- [ ] `lineNumber` ≥ 1, уникален внутри Specification, стабилен для immutable Specification.
- [ ] Production-facing DTO не содержит `revisionNumber`.
- [ ] Существующие Production Launch/Release читают спецификацию без регрессии.

### Tests

OM contract tests; production compile against new DTO (`-am`).

### Negative

Возврат Revision в Production/Cutting DTO.

### Compatibility

STAGE7-004A SpecificationId сохраняется.

### Model / chat / STOP

Composer. Последовательный порядок агента: после STAGE8-002E. STOP: изменение коммерческой модели OM; параллельный старт без разрешения PO.

### Verification

```powershell
mvn -pl :tmp-order-management -am test
mvn -pl :tmp-production -am test
```

---

## STAGE8-004 — инфраструктура Cutting-модуля (контейнер)

**Status:** PLANNED
**Depends on:** STAGE8-000
**Module:** `tmp-cutting` (новый)
**Goal:** контейнер CP-3 вместе с STAGE8-003. Исполняются 004A…004C. Бизнес-объекты партий в этот контейнер не входят.

---

## STAGE8-004A — Maven-модуль и границы пакетов

**Status:** PLANNED
**Parent:** STAGE8-004
**Depends on:** STAGE8-000
**Module:** `tmp-cutting` (new), root reactor, bootstrap/ui wiring минимально

### Goal

Создать Maven-модуль Cutting с package boundaries по образцу `tmp-production`, без бизнес-GUI и без агрегатов партий.

### Scope

Модуль, reactor, зависимости только на public API платформы/OM/Warehouse по необходимости compile; architecture test skeleton.

### Out of scope

Schema beyond empty module; Capability registration (004C); партии.

### Context

STAGE7-001 как precedent; Architecture Overview module rules; root `pom.xml`.

### Schema / contracts

Нет бизнес-схемы. Public package `com.tmp.cutting.api` допускается пустым каркасом.

### AC

- [ ] `tmp-cutting` в reactor и компилируется.
- [ ] Нет зависимости на internals Warehouse/OM/Production.
- [ ] Бизнес-GUI отсутствует.

### Tests

Module compile; architecture test.

### Model / chat / STOP

Composer. Новый чат Cutting. STOP: реализация партий в bootstrap-задаче.

### Verification

```powershell
mvn -pl :tmp-cutting -am test
mvn -pl :tmp-architecture-tests -am test
```

---

## STAGE8-004B — схема cutting и Flyway baseline

**Status:** PLANNED
**Parent:** STAGE8-004
**Depends on:** STAGE8-004A
**Module:** `tmp-cutting`

### Goal

Создать schema `cutting` и технический baseline без таблиц всех бизнес-объектов сразу.

### Scope

Schema; служебные таблицы при необходимости; Flyway модуля на общем version train.

### Out of scope

Таблицы партий/карт/отрезков — в 005/006.

### Context

Database §3, приложение Д.1–Д.2; Flyway latest V60.

### Schema

`CREATE SCHEMA cutting`. Новая версия ≥ V61, без правки applied.

### AC

- [ ] Schema `cutting` создаётся на чистой и непустой БД.
- [ ] Cross-schema FK отсутствуют.
- [ ] Модуль мигрирует на корректном classpath.

### Tests

Flyway IT модуля.

### Model / chat / STOP

Composer. STOP: складывать все бизнес-таблицы в одну инфраструктурную задачу.

### Verification

```powershell
mvn -pl :tmp-cutting -am verify
```

---

## STAGE8-004C — Capability, Security, architecture closure каркаса

**Status:** PLANNED
**Parent:** STAGE8-004
**Depends on:** STAGE8-004B
**Module:** `tmp-cutting` + capability/security registration + architecture tests

### Goal

Зарегистрировать Capability Cutting и целевые permissions; закрыть архитектурные границы каркаса.

### Scope

Permissions Cutting Spec §15 (кроме production.batch.* — они Production, регистрируются в 010A); navigation contribution может быть скрыта до GUI.

### Out of scope

Экраны раскроя; партии.

### Context

Capability Engine registration; Security Spec Cutting permissions; Stage 7 capability precedent.

### AC

- [ ] Permissions регистрируются в формате `<area>.<resource>.<action>`.
- [ ] Устаревшие `CUTTING_PLAN_VIEW` не используются.
- [ ] Architecture tests запрещают internals чужих модулей.

### Tests

Capability/security IT; architecture tests.

### Model / chat / STOP

Composer. STOP: выдача складских прав как замена cutting permissions.

### Verification

```powershell
mvn -pl :tmp-cutting -am test
mvn -pl :tmp-architecture-tests -am test
```

---

## STAGE8-005 — партии и карты (контейнер)

**Status:** PLANNED
**Depends on:** STAGE8-004C, STAGE8-003
**Module:** `tmp-cutting`
**Goal:** контейнер. Исполняются 005A…005D.

---

## STAGE8-005A — создание партии из целых заказов

**Status:** PLANNED
**Parent:** STAGE8-005
**Depends on:** STAGE8-004C, STAGE8-003
**Module:** `tmp-cutting`

### Goal

Создание DRAFT-партии из одного или нескольких целых ACTIVE заказов, ещё не принятых в производство.

### Scope

Проверка допустимости; запрет отдельных позиций; persistence партии и состава; Query get/list batches.

### Out of scope

Карты; генерация отрезков; GUI кроме минимально необходимого для API tests.

### Context

Cutting Spec §4, §10; ADR-041; OM `getOrder` / `getOrderItems`; Production факт «ещё не в производстве» через Production Query.

### Schema

Партия, состав `batchId + orderId`.

### Contracts

Application `createBatch`; Query `getBatch` / `listBatches`. Имена уточняются при реализации.

### AC

- [ ] В партию входят только целые допустимые заказы.
- [ ] Отдельная позиция отклоняется.
- [ ] DRAFT не блокирует включение заказа в другую черновую партию.

### Tests

Domain + PostgreSQL IT; OM/Production public API only.

### Negative

Заказ в производстве; не-ACTIVE заказ.

### Model / chat / STOP

Grok на правилах допустимости. STOP: дробление заказа.

### Verification

```powershell
mvn -pl :tmp-cutting -am verify
```

---

## STAGE8-005B — выбор материалов и карты DRAFT

**Status:** PLANNED
**Parent:** STAGE8-005
**Depends on:** STAGE8-005A
**Module:** `tmp-cutting`

### Goal

Выбор материалов партии и создание отдельной DRAFT-карты на каждый выбранный материал; параметры раскроя карты.

### Scope

Карта без версионности; технологические параметры Cutting; настройки материала Cutting; Warehouse standard lengths читаются через Query, не копируются как SoT склада.

### Out of scope

Авторасчёт; утверждение.

### Context

Cutting Spec §3, §6, §9; Warehouse Query 001C.

### Schema

Карта; параметры; настройки Cutting.

### AC

- [ ] Одна карта — один материал партии.
- [ ] Пересчёт/создание не плодит Revision.
- [ ] Параметры после будущего утверждения будут неизменяемы — инвариант заложен.

### Tests

Domain uniqueness material per batch.

### Model / chat / STOP

Composer.

### Verification

```powershell
mvn -pl :tmp-cutting -am test
```

---

## STAGE8-005C — фиксация состава и конфликтующие партии

**Status:** PLANNED
**Parent:** STAGE8-005
**Depends on:** STAGE8-005B
**Module:** `tmp-cutting`

### Goal

Правила фиксации состава и запрет конфликтующих действующих партий; cancel DRAFT/APPROVED до запуска.

### Scope

Действующая партия = APPROVED/IN_USE; уникальность заказа среди действующих; после первого утверждения состав неизменен; cancel.

### Out of scope

Складской резерв (009); запуск Production.

### Context

Cutting Spec §4, §9, §10.

### AC

- [ ] Утверждение второй партии с тем же заказом отклоняется (доменная проверка; полный approve — 009).
- [ ] После фиксации состав DRAFT менять нельзя; нужна отмена и новая партия.
- [ ] COMPLETED/CANCELLED не считаются действующими.

### Tests

Concurrency uniqueness IT.

### Model / chat / STOP

Grok.

### Verification

```powershell
mvn -pl :tmp-cutting -am verify
```

---

## STAGE8-005D — GUI списка и создания партии

**Status:** PLANNED
**Parent:** STAGE8-005
**Depends on:** STAGE8-005C
**Module:** `tmp-ui-shell`

### Goal

Раздел «Оптимизация раскроя»: список партий и создание партии. Промежуточная GUI-приёмка.

### Scope

Список, статусы, создание, состав заказов. Без редактора раскроя.

### Context

UI Standard §39C; Cutting Spec §17.

### AC

- [ ] Пункт меню виден при праве view/create.
- [ ] Создание из целых заказов работает.
- [ ] Черновик отмечен.

### Manual GUI

Список + создание партии.

### Model / chat / STOP

Composer. Новый чат UI.

### Verification

```powershell
mvn -pl :tmp-ui-shell -am test
```

---

## STAGE8-006 — генерация отрезков (контейнер)

**Status:** PLANNED
**Depends on:** STAGE8-005C
**Module:** `tmp-cutting`

---

## STAGE8-006A — генерация отрезков из спецификации

**Status:** PLANNED
**Parent:** STAGE8-006
**Depends on:** STAGE8-005C, STAGE8-003
**Module:** `tmp-cutting`

### Goal

Сформировать отрезки карты из OM Specification: экземпляр `1..N`, `lineNumber`, `pieceOrdinal`.

### Scope

Только строки с `lengthMm`; `lineQuantity` целое > 0; полное число = `lineQuantity × orderedQuantity` без повторного умножения; идентичность отрезка по Spec §5.

### Out of scope

Алгоритм размещения; проверка актуальности как отдельная команда (006B).

### Context

Cutting Spec §5; OM production-facing DTO с `lineNumber`; Production §15.1.1 правило `lineQuantity`.

### Schema

Отрезки карты.

### AC

- [ ] Каждый физический экземпляр порождает отрезки строки.
- [ ] Строки без длины не порождают отрезки линейного раскроя.
- [ ] Нецелый `lineQuantity` блокирует построение карты материала.

### Tests

Unit генерации; OM public API.

### Negative

Повторное умножение уже полного количества.

### Model / chat / STOP

Grok на идентичности отрезка.

### Verification

```powershell
mvn -pl :tmp-cutting -am test
```

---

## STAGE8-006B — проверка актуальности SpecificationId

**Status:** PLANNED
**Parent:** STAGE8-006
**Depends on:** STAGE8-006A
**Module:** `tmp-cutting`

### Goal

Фиксировать `SpecificationId` позиций партии и обнаруживать расхождение с current OM без автопереключения.

### Scope

Снимок; проверка; ошибка `SPECIFICATION_CHANGED`.

### Out of scope

Production launch check (010A использует тот же принцип).

### Context

Cutting Spec §5.1; Integration Contract §1.2.

### AC

- [ ] Смена current Specification блокирует утверждение/пересчёт потребности.
- [ ] Автоматический переход на новую спецификацию запрещён.

### Tests

IT смены спецификации через OM public flow.

### Model / chat / STOP

Composer.

### Verification

```powershell
mvn -pl :tmp-cutting -am verify
```

---

## STAGE8-007 — алгоритмическое ядро и четыре стратегии (контейнер)

**Status:** PLANNED
**Depends on:** STAGE8-006B
**Module:** `tmp-cutting`

---

## STAGE8-007A — доменная модель задачи раскроя

**Status:** PLANNED
**Parent:** STAGE8-007
**Depends on:** STAGE8-006B
**Module:** `tmp-cutting`

### Goal

Независимое ядро: вход/выход, ограничения хлыста, пропил/торцовка, материальный баланс, свободный/ограниченный режим, невозможная раскладка, детерминизм.

### Scope

Чистый domain без JavaFX, PostgreSQL, складских репозиториев и реализации Production. Решение PO: собственное ядро внутри `tmp-cutting` без новых сторонних алгоритмических зависимостей. Окончательные алгоритмы выбираются в задачах 007B–007E, не здесь. При обоснованной необходимости сторонней библиотеки — варианты PO, без самостоятельного добавления зависимости.

### Out of scope

Четыре стратегии как целевые функции (007B–E); GUI.

### Context

Cutting Spec §6–§7.6, §13, §23.2; ADR без внешнего solver.

### Schema

Нет.

### AC

- [ ] Сумма длин, пропилов и торцовок не превышает длину хлыста.
- [ ] Материалы/цвета не смешиваются.
- [ ] Неподтверждённые хлысты неизвестной длины запрещены во входе ограниченного режима.
- [ ] Одинаковый вход даёт одинаковый результат ядра проверки/баланса.
- [ ] Ядро не обещает глобальный оптимум.

### Tests

Unit ядра; запрет `double`/`float` в расчётах длин.

### Model / chat / STOP

Grok. Новый чат алгоритма. STOP: зависимость ядра от JavaFX/JDBC/Warehouse internals; новая библиотека без PO.

### Verification

```powershell
mvn -pl :tmp-cutting -am test
```

---

## STAGE8-007B — стратегия 1: минимальные отходы

**Status:** PLANNED
**Parent:** STAGE8-007
**Depends on:** STAGE8-007A
**Module:** `tmp-cutting`

### Goal

Реализовать режим 1 как базовое экономическое решение.

### AC

- [ ] Полная раскладка либо явная невозможность.
- [ ] Детерминированный tie-break Spec §7.5.
- [ ] Результат режима 1 сохраняется как база для режимов 3/4.

### Tests

Набор фикстур отходов; невозможная раскладка.

### Model / chat / STOP

Grok.

### Verification

```powershell
mvn -pl :tmp-cutting -am test
```

---

## STAGE8-007C — стратегия 2: учёт деловых остатков

**Status:** PLANNED
**Parent:** STAGE8-007
**Depends on:** STAGE8-007B
**Module:** `tmp-cutting`

### Goal

Режим 2 учитывает пригодные деловые остатки входа; остаток короче минимума — необратимый отход.

### Out of scope

Чтение склада (оркестрация позже). Ядро получает список разрешённых остатков во входе.

### AC

- [ ] Минимальная длина остатка берётся из параметров.
- [ ] Expected remnants во вход расчёта не входят.
- [ ] Группы с выключенной оптимизацией во вход не входят — на стороне оркестрации, ядро не использует запрещённый вход.

### Model / chat / STOP

Grok.

### Verification

```powershell
mvn -pl :tmp-cutting -am test
```

---

## STAGE8-007D — стратегия 3: удобный распил

**Status:** PLANNED
**Parent:** STAGE8-007
**Depends on:** STAGE8-007B
**Module:** `tmp-cutting`

### Goal

Режим 3 увеличивает повторяемость схем в пределах лимита дополнительного расхода относительно режима 1.

### AC

- [ ] Без заданного лимита режим не запускается.
- [ ] Превышение лимита отвергает решение.
- [ ] Одинаковые схемы группируются в результате.

### Model / chat / STOP

Grok.

### Verification

```powershell
mvn -pl :tmp-cutting -am test
```

---

## STAGE8-007E — стратегия 4: учёт физических изделий

**Status:** PLANNED
**Parent:** STAGE8-007
**Depends on:** STAGE8-007D
**Module:** `tmp-cutting`

### Goal

Режим 4 стремится последовательно завершать детали физического изделия в пределах карты материала.

### AC

- [ ] Лимит дополнительного расхода обязателен.
- [ ] Межматериальная комплектность не обещается.
- [ ] Идентичность экземпляра берётся из отрезков 006A.

### Model / chat / STOP

Grok.

### Verification

```powershell
mvn -pl :tmp-cutting -am test
```

---

## STAGE8-007F — сравнение стратегий и лимит перерасхода

**Status:** PLANNED
**Parent:** STAGE8-007
**Depends on:** STAGE8-007C, STAGE8-007E
**Module:** `tmp-cutting`

### Goal

Сравнение режимов по критериям Spec §7.5; сохранение последнего режима пользователя — в GUI-задаче 007G, здесь application API расчёта.

### AC

- [ ] Порядок критериев: полнота, лимит, метрика режима, tie-break.
- [ ] Свободный и ограниченный режим используют один и тот же входной контракт доступности.

### Model / chat / STOP

Grok.

### Verification

```powershell
mvn -pl :tmp-cutting -am test
```

---

## STAGE8-007G — GUI результатов автоматического расчёта

**Status:** PLANNED
**Parent:** STAGE8-007
**Depends on:** STAGE8-007F, STAGE8-005D, STAGE8-001C, STAGE8-002B
**Module:** `tmp-ui-shell` + `tmp-cutting`

### Goal

Рабочее пространство: параметры, выбор стратегии, результат расчёта, группировка одинаковых схем. Промежуточная GUI-приёмка CP-4.

### Scope

Ограниченный режим читает Warehouse Query; свободный — без опоры на `LENGTH_UNKNOWN` как подтверждённый запас.

### AC

- [ ] Режимы 3/4 без лимита не стартуют.
- [ ] Одинаковые соседние схемы группируются и раскрываются.
- [ ] Повторный авторасчёт поверх ручной раскладки требует подтверждения — если редактор уже есть; иначе правило закладывается в 008.

### Manual GUI

Создание партии → выбор материала → расчёт режима 1.

### Model / chat / STOP

Composer. Новый чат GUI.

### Verification

```powershell
mvn -pl :tmp-ui-shell -am test
```

---

## STAGE8-008 — ручной редактор (контейнер)

**Status:** PLANNED
**Depends on:** STAGE8-007G
**Module:** `tmp-ui-shell` + `tmp-cutting`

---

## STAGE8-008A — визуализация хлыстов и нераспределённых отрезков

**Status:** PLANNED
**Parent:** STAGE8-008
**Depends on:** STAGE8-007G
**Module:** `tmp-ui-shell`

### Goal

Визуализация исходных хлыстов, отрезков, области неразмещённых, статистики.

### AC

- [ ] Отрезок показывает длину и принадлежность заказу/позиции/экземпляру без UUID в основной карте.
- [ ] Черновик отмечен.

### Manual GUI

Открыть карту после расчёта.

### Model / chat / STOP

Composer.

### Verification

```powershell
mvn -pl :tmp-ui-shell -am test
```

---

## STAGE8-008B — ручное перемещение и пустые хлысты

**Status:** PLANNED
**Parent:** STAGE8-008
**Depends on:** STAGE8-008A
**Module:** `tmp-ui-shell` + `tmp-cutting`

### Goal

Drag-and-drop, перенос между хлыстами и в неразмещённые, создание/удаление пустых хлыстов, пересчёт показателей. Нарушение ограничений §7 отвергается.

### AC

- [ ] Некорректное размещение не сохраняется.
- [ ] Показатели отходов/остатков пересчитываются.
- [ ] Сохранение DRAFT перезаписывает ту же карту.

### Model / chat / STOP

Grok на инвариантах размещения, UI — Composer.

### Verification

```powershell
mvn -pl :tmp-cutting -am test
mvn -pl :tmp-ui-shell -am test
```

---

## STAGE8-008C — undo/redo сессии редактора

**Status:** PLANNED
**Parent:** STAGE8-008
**Depends on:** STAGE8-008B
**Module:** `tmp-ui-shell`

### Goal

Undo/redo стек сессии, не версии карты в БД.

### AC

- [ ] Undo/redo не создаёт Revision и не пишет историю раскладок.
- [ ] После сохранения DRAFT стек сессии не выдаётся за склад версий.

### Model / chat / STOP

Composer.

### Verification

```powershell
mvn -pl :tmp-ui-shell -am test
```

---

## STAGE8-008D — GUI-приёмка ручного редактора

**Status:** PLANNED
**Parent:** STAGE8-008
**Depends on:** STAGE8-008C
**Module:** `tmp-ui-shell`

### Goal

Закрыть CP-5 ручной приёмкой редактора без новых функций.

### Scope

Чеклист GUI; регрессия DRAFT save; без утверждения карт.

### Out of scope

Approve/reserve; Production.

### Required context

Cutting Spec §8; UI Standard §39C; результаты 008A–008C.

### Schema / contracts

Нет.

### AC

- [ ] Перемещение, пустой хлыст, undo/redo и отказ некорректного размещения подтверждены.
- [ ] Повторный авторасчёт поверх ручной раскладки требует confirmation.

### Tests

`mvn -pl :tmp-ui-shell -am test`

### Negative

Сохранение некорректного размещения.

### Manual GUI

Обязательна.

### Compatibility

Авторасчёт 007G сохраняется.

### Model / chat / STOP

Composer. STOP: переход к утверждению при открытых дефектах редактора.

### Result

CP-5 готов к решению PO.

### Verification

```powershell
mvn -pl :tmp-ui-shell -am test
```

---

## STAGE8-009 — утверждение, unapprove, резерв остатков (контейнер)

**Status:** PLANNED
**Depends on:** STAGE8-002C, STAGE8-005C, STAGE8-008D
**Module:** `tmp-cutting` + `tmp-warehouse`

---

## STAGE8-009A — домен approve / unapprove

**Status:** PLANNED
**Parent:** STAGE8-009
**Depends on:** STAGE8-008D, STAGE8-006B
**Module:** `tmp-cutting`

### Goal

Переходы `DRAFT → APPROVED → DRAFT` той же карты; полнота карты; запрет правки APPROVED; статус партии.

### Out of scope

Warehouse reserve TX (009B).

### AC

- [ ] Неполная карта не утверждается.
- [ ] Unapprove сохраняет идентификатор карты.
- [ ] После запуска unapprove запрещён (проверка состояния партии).

### Model / chat / STOP

Grok.

### Verification

```powershell
mvn -pl :tmp-cutting -am test
```

---

## STAGE8-009B — транзакция утверждения с резервом и expected

**Status:** PLANNED
**Parent:** STAGE8-009
**Depends on:** STAGE8-009A, STAGE8-002C
**Module:** `tmp-cutting` + `tmp-warehouse` commands

### Goal

Одна ACID TX: approve + количественный резерв выбранных деловых остатков + регистрация expected. Unapprove освобождает резерв и аннулирует expected.

### Context

Integration Contract §2.2–2.3; ADR-036/044; Document Engine REQUIRED.

### AC

- [ ] Стандартные хлысты не резервируются.
- [ ] Черновик склад не меняет.
- [ ] Повтор approve не создаёт второй резерв.
- [ ] Сбой резерва откатывает утверждение.

### Tests

PostgreSQL TX IT; rollback.

### Model / chat / STOP

Grok. Новый чат интеграции. STOP: saga вместо локальной TX.

### Verification

```powershell
mvn -pl :tmp-cutting -am verify
```

---

## STAGE8-009C — конкурентное утверждение

**Status:** PLANNED
**Parent:** STAGE8-009
**Depends on:** STAGE8-009B
**Module:** `tmp-cutting` + `tmp-warehouse`

### Goal

Две карты не могут зарезервировать одну группу сверх доступного количества.

### AC

- [ ] Проигравшая TX отклоняется без частичного резерва.
- [ ] Optimistic lock карты/группы соблюдён.

### Tests

Concurrent IT.

### Model / chat / STOP

Grok.

### Verification

```powershell
mvn -pl :tmp-cutting -am verify
```

---

## STAGE8-009D — GUI утверждения

**Status:** PLANNED
**Parent:** STAGE8-009
**Depends on:** STAGE8-009C
**Module:** `tmp-ui-shell`

### Goal

Утверждение карты / всех карт, снятие утверждения. CP-6 GUI.

### Manual GUI

Approve, конфликт остатков, unapprove до запуска.

### Verification

```powershell
mvn -pl :tmp-ui-shell -am test
```

---

## STAGE8-010 — совместный запуск и обеспечение партии (контейнер)

**Status:** PLANNED
**Depends on:** STAGE8-009D
**Module:** `tmp-production`

---

## STAGE8-010A — атомарный совместный запуск

**Status:** PLANNED
**Parent:** STAGE8-010
**Depends on:** STAGE8-009D
**Module:** `tmp-production` + Cutting/OM public contracts

### Goal

Все заказы утверждённой партии запускаются одной TX; иначе ни один. Карты `IN_USE`; связи `CuttingPlanId`; проверка спецификаций.

### Context

Production §17A; ADR-045/036; Integration Contract §3.1; существующий whole-order Launch STAGE7-005A.

### Schema

Production: документ/факт запуска партии; `orderId ↔ batchId`. Cutting: статус IN_USE.

### Contracts

Production command запуска партии; Cutting command перевода карт; permissions `production.batch.launch`.

### AC

- [ ] Невозможность запуска одного заказа откатывает всю партию.
- [ ] Повтор запуска `IN_USE` не запускает заказы повторно.
- [ ] Заказы вне партии сохраняют текущий Launch.
- [ ] STAGE7-008A не требуется: связи пишутся в момент совместного запуска.

### Tests

Atomic launch IT; rollback; Production without Cutting regression.

### Model / chat / STOP

Grok. Новый чат Production-интеграции.

### Verification

```powershell
mvn -pl :tmp-production -am verify
```

---

## STAGE8-010B — визуальное объединение заказов партии

**Status:** PLANNED
**Parent:** STAGE8-010
**Depends on:** STAGE8-010A
**Module:** `tmp-ui-shell`

### Goal

В Production UI заказы запущенной партии показаны раскрываемым контейнером; отдельный выпуск сохраняется.

### Manual GUI

Контейнер партии; заказ вне партии без изменений.

### Verification

```powershell
mvn -pl :tmp-ui-shell -am test
```

---

## STAGE8-010C — потребность партии без двойного обеспечения

**Status:** PLANNED
**Parent:** STAGE8-010
**Depends on:** STAGE8-010A
**Module:** `tmp-production`

### Goal

Оптимизированные материалы — спрос по утверждённым картам; остальные — по спецификации; один материал не обеспечивается дважды.

### Context

Production §17A; Integration Contract §4.1; текущий Material Requirement / Demand.

### AC

- [ ] Нет двойной потребности.
- [ ] Динамический source routing сохранён.
- [ ] Постоянный mapping материал→склад не создаётся.

### Verification

```powershell
mvn -pl :tmp-production -am verify
```

---

## STAGE8-010D — выдача материалов партии

**Status:** PLANNED
**Parent:** STAGE8-010
**Depends on:** STAGE8-010C, STAGE8-001E
**Module:** `tmp-warehouse` + `tmp-production`

### Goal

Существующий Transfer/Demand расширяется внутренней связью с партией; повторная выдача уже переданного количества отклоняется; состав `BAR_LENGTH` сохраняется.

### AC

- [ ] Выдача не резервирует стандартные хлысты задним числом на момент approve.
- [ ] Повторная выдача отклоняется.
- [ ] Отдельный пользовательский документ выдачи партии не вводится.

### Verification

```powershell
mvn -pl :tmp-warehouse -am verify
mvn -pl :tmp-production -am test
```

---

## STAGE8-010E — запрет обычной отмены запущенной партии

**Status:** PLANNED
**Parent:** STAGE8-010
**Depends on:** STAGE8-010A
**Module:** `tmp-production`

### Goal

Обычная отмена отдельного заказа после запуска партии и обычная отмена всей запущенной партии запрещены. Заказы вне партии сохраняют текущую Cancellation.

### AC

- [ ] Cancel заказа партии отклоняется.
- [ ] Cancel вне партии работает как Stage 7.

### Verification

```powershell
mvn -pl :tmp-production -am test
```

---

## STAGE8-011 — выпуск, завершение партии, баланс, PROD-CONSUMPTION (контейнер)

**Status:** PLANNED
**Depends on:** STAGE8-010E, STAGE8-010D
**Module:** `tmp-production` + `tmp-warehouse`

---

## STAGE8-011A — Release внутри партии без повторного списания оптимизированных

**Status:** PLANNED
**Parent:** STAGE8-011
**Depends on:** STAGE8-010A
**Module:** `tmp-production`

### Goal

Release изделий сохраняется; оптимизированные материалы партии при Release не списываются; неоптимизированные — текущий ADR-036.

### AC

- [ ] Повторного Consumption оптимизированных нет.
- [ ] Проведённые ранее Release не изменяются.
- [ ] Production без Cutting сохраняет Release + Consumption.

### Verification

```powershell
mvn -pl :tmp-production -am verify
```

---

## STAGE8-011B — завершение партии: складской факт

**Status:** PLANNED
**Parent:** STAGE8-011
**Depends on:** STAGE8-011A, STAGE8-001F, STAGE8-002C, STAGE8-010D
**Module:** `tmp-production` + `tmp-warehouse`

### Goal

Одна TX завершения: проверка готовности; consume использованных/испорченных хлыстов; receipt подтверждённых остатков; закрытие резервов и expected; закрытие партии и карт. Завершение не объявляется готовым до реализации выдачи материалов партии.

### Context

ADR-047; Integration Contract §3.2; Cutting Spec §12–§13.

### AC

- [ ] Все изделия изготовлены — предусловие.
- [ ] Неиспользованный возвращённый хлыст не списывается.
- [ ] Повтор complete не списывает повторно.
- [ ] Частичное проведение невозможно.

### Tests

TX rollback IT; idempotency.

### Model / chat / STOP

Grok.

### Verification

```powershell
mvn -pl :tmp-production -am verify
```

---

## STAGE8-011C — распределение расхода и материальный баланс

**Status:** PLANNED
**Parent:** STAGE8-011
**Depends on:** STAGE8-011B
**Module:** `tmp-production`

### Goal

Распределить фактический расход по заказам; полностью испорченный хлыст; точность §13.1; контрольные примеры §13.

### AC

- [ ] Пример 6500/2400/1600/500/2000 → 2700/1800.
- [ ] Пример испорченного 6000 при 12000/6000/2000 → 3600/1800/600.
- [ ] Нулевая полезная длина материала партии — отказ без произвольного деления.
- [ ] Сумма долей равна распределяемой величине; квант `0,000001` м.
- [ ] Распределённый расход не создаёт второе складское списание.

### Tests

Unit распределения; balance IT.

### Model / chat / STOP

Grok.

### Verification

```powershell
mvn -pl :tmp-production -am test
```

---

## STAGE8-011D — выпуск без Cutting для BAR_LENGTH

**Status:** PLANNED
**Parent:** STAGE8-011
**Depends on:** STAGE8-011A, STAGE8-001F
**Module:** `tmp-production` + `tmp-warehouse`

### Goal

При выпуске без Cutting для `BAR_LENGTH` пользователь подтверждает фактически использованные хлысты и образованные деловые остатки. Материалы без размерного учёта — текущий механизм.

### AC

- [ ] Production без Cutting остаётся рабочим.
- [ ] Подтверждение размерного факта обязательно для активированного `BAR_LENGTH`.

### Verification

```powershell
mvn -pl :tmp-production -am verify
```

---

## STAGE8-011E — PROD-CONSUMPTION после завершения партии

**Status:** PLANNED
**Parent:** STAGE8-011
**Depends on:** STAGE8-011C
**Module:** `tmp-production` + `tmp-ui-shell`

### Goal

Вкладка «Списанные материалы» и Excel после завершения показывают распределённый факт; до завершения план как факт не показывается; дублирующий регистр не создаётся.

### Context

Production §15.4 / §17B; существующий `listConsumedMaterials`.

### AC

- [ ] Факт после COMPLETED виден.
- [ ] До завершения плановый расход партии не отображается как списание.
- [ ] Существующие проведённые списания сохраняются.

### Verification

```powershell
mvn -pl :tmp-production -am test
mvn -pl :tmp-ui-shell -am test
```

---

## STAGE8-011F — регрессия завершения, rollback, идемпотентность

**Status:** PLANNED
**Parent:** STAGE8-011
**Depends on:** STAGE8-011D, STAGE8-011E
**Module:** `tmp-production` + `tmp-warehouse`

### Goal

Закрыть CP-8.

### AC

- [ ] Rollback завершения не оставляет складской или производственный частичный факт.
- [ ] Production/Warehouse regression PASS.
- [ ] Баланс контрольных примеров PASS.

### Verification

```powershell
mvn -pl :tmp-production -am verify
mvn -pl :tmp-warehouse -am verify
```

---

## STAGE8-012 — GUI, печать, PDF, Excel, closure checks (контейнер)

**Status:** PLANNED
**Depends on:** STAGE8-008D, STAGE8-011F
**Module:** `tmp-ui-shell`

---

## STAGE8-012A — завершение рабочего пространства Cutting

**Status:** PLANNED
**Parent:** STAGE8-012
**Depends on:** STAGE8-011F, STAGE8-009D
**Module:** `tmp-ui-shell`

### Goal

Довести GUI раздела: настройки Cutting, статистика, права, confirmation разрушающих действий.

### AC

- [ ] UI Standard §39C соблюдён.
- [ ] Нет бизнес-логики раскроя в контроллерах.

### Manual GUI

Сквозной черновик → расчёт → правка → утверждение.

### Verification

```powershell
mvn -pl :tmp-ui-shell -am test
```

---

## STAGE8-012B — печать, PDF, Excel

**Status:** PLANNED
**Parent:** STAGE8-012
**Depends on:** STAGE8-012A
**Module:** `tmp-ui-shell` + `tmp-cutting`

### Goal

Прямая печать, PDF, Excel; карта и партия; компактное и подробное представление; отметка «Черновик».

### Scope

Предварительный анализ до выбора PDF-библиотеки: существующие механизмы печати; требования к печатной форме; формирование PDF; лицензирование; совместимость с Java 21; необходимость новой зависимости. Apache PDFBox — кандидат, не утверждённая зависимость. Окончательный выбор согласовать с PO до изменения `pom.xml`. Существующие механизмы печати не ломать.

### STOP

Не добавлять PDF-зависимость и не фиксировать библиотеку до решения PO. Excel может использовать существующий Apache POI.

### AC

- [ ] Анализ печати/PDF выполнен и представлен PO.
- [ ] PDF-зависимость не добавлена без согласования PO.
- [ ] Черновик помечен.
- [ ] Прослеживаемость отрезков сохраняется в компактном виде.
- [ ] Права `cutting.plan.print` / `cutting.plan.export`.
- [ ] Требования прямой печати, PDF и Excel сохранены.

### Verification

```powershell
mvn -pl :tmp-ui-shell -am test
```

---

## STAGE8-012C — интеграционные и архитектурные closure checks

**Status:** PLANNED
**Parent:** STAGE8-012
**Depends on:** STAGE8-012B, STAGE8-002E, STAGE8-010B, STAGE8-010E
**Module:** `tmp-architecture-tests` + public-boundary IT

### Goal

Сквозной сценарий на public contracts; architecture rules Stage 8; Production без Cutting. Closure checks не объявляются готовыми без GUI/регрессии деловых остатков, визуального контейнера партии и запрета обычной отмены запущенной партии.

### AC

- [ ] Cutting не читает чужие таблицы.
- [ ] Ядро без JavaFX/JDBC/Warehouse implementation.
- [ ] Public-boundary сценарий партии PASS на тестовой БД.

### Verification

```powershell
mvn -pl :tmp-architecture-tests -am test
```

Полный reactor — DEFERRED; отдельное разрешение PO; не отмечать как PASS.

---

## STAGE8-012D — подготовка пилотной приёмки

**Status:** PLANNED
**Parent:** STAGE8-012
**Depends on:** STAGE8-012C
**Module:** documentation / scripts only after PO

### Goal

Чеклист пилотной приёмки. Миграции и операции `tmp_pilot` — только после backup и отдельного допуска PO.

### STOP

Агент не применяет Flyway к `tmp_pilot` и не меняет пилотные данные без допуска.

### Out of scope

Автоматический pilot reset.

---

## STAGE8-FINAL — closure audit Stage 8

**Status:** PLANNED
**Parent:** —
**Depends on:** STAGE8-012D; все обязательные implementation-задачи Stage 8 DONE и приняты PO
**Module:** documentation / verification

### Goal

Закрыть Stage 8 по Exit Gate Manifest §8. Stage 9 не стартует автоматически.

### Правило закрытия

`STAGE8-FINAL` не может быть завершена, пока все обязательные implementation-задачи Stage 8 не имеют статуса DONE и не приняты PO. Правило действует независимо от положения задач в графе зависимостей, включая `STAGE8-002D`, `STAGE8-002E`, `STAGE8-010B`, `STAGE8-010C`, `STAGE8-010D`, `STAGE8-010E`. Отложенные возможности не считаются обязательными без отдельного решения PO.

### AC

- [ ] Все обязательные implementation-задачи DONE и приняты PO.
- [ ] Обязательные критерии Exit Gate выполнены.
- [ ] Нет активных blockers Stage 8.
- [ ] Документация синхронизирована.
- [ ] Полный reactor не отмечен как PASS.

---

**Forbidden for all STAGE8-* until Start Gate:** READY/IN_PROGRESS; изменение чужих Stage; commit без запроса PO; реализация кода.
