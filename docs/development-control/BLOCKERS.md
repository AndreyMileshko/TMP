# TMP Development Blockers

## `STAGE5-INTAKE-COMMERCIAL-DRAFT` — Incomplete DRAFT order from file import

**Status:** RESOLVED — incomplete commercial data is allowed only in DRAFT; approval requires all mandatory commercial fields.
**Task:** STAGE5-053 (Import Core); planning for Order Intake MVP
**Detected:** 2026-07-30
**Resolved:** 2026-07-30

### Reason

Предпочтительное правило MVP: файловый импорт создаёт `DRAFT`-заказ только с номером, а коммерческие поля пользователь заполняет позже. На момент планирования текущий код требовал non-blank `customerName` / `Direction` / `Currency`.

### Evidence

- `OrderCommercialData` / create-order flow (pre-implementation analysis).
- Spec v1.3 §27.7; ADR-030.

### Accepted decision

1. `DRAFT` may temporarily omit mandatory commercial fields (`customerName`, `direction`, `currency`, `contractNumber`/`contractRef`, `objectName`/`siteRef`).
2. File import may create an incomplete `DRAFT` order.
3. Placeholder values (`UNKNOWN`, `N/A`, `IMPORT`, `—`, empty system stubs) are prohibited.
4. User completes commercial data manually.
5. `ORDER_APPROVE` is forbidden until all mandatory commercial fields are filled; the error must list missing fields.
6. After approval, normal immutability rules apply.

Implementation of this domain relaxation belongs to Order Intake contract tasks (after `STAGE5-050 = DONE`), not to documentation alone.

### Required user decision

None — resolved.

---

## Active blockers

**Active blockers:** NONE

---

## `BLK-STAGE8-001G-MATERIAL-SETTINGS-PERMISSION` — нет права управления настройками материалов

**Status:** RESOLVED — PO 2026-12-28 вариант 3: новый PermissionId `warehouse.material-settings.update`
**Resolved:** 2026-12-28
**Task:** STAGE8-001G
**Detected:** 2026-12-28
**HEAD:** `7f65d955ad6be0e55d346e27fd8cbf55a8623023`

### Reason

PO C6 требует для назначения и активации `BAR_LENGTH` существующее право управления настройками материалов. В репозитории и Security Specification такого права нет. Warehouse объявляет ровно 16 прав: операции/остатки и структура складов/ячеек. Создавать новый `PermissionId` и расширять пользовательские права самостоятельно запрещено. `warehouse.stock.view` нельзя использовать для изменяющих команд.

### Evidence

- `WarehousePermissions` / `WarehousePermissionCatalog`: 16 прав, тест `assertEquals(16, ...)`.
- Security Specification § Warehouse Capability: тот же набор из 16 прав.
- Warehouse Specification §18: нет права material settings.
- `listMaterialReferences()` читает каталог через `warehouse.stock.view` либо любое операционное право; mutating API настроек материала отсутствует.
- `warehouse.inventory.create` существует и семантически покрывает подтверждение состава, но PO C6 отделил его от назначения/активации.
- `warehouse.warehouse.update` / `warehouse.storage-cell.update` относятся к структуре склада, не к материалам.

### Resolution

PO 2026-12-28: вариант 3. Добавлен `warehouse.material-settings.update`. Подтверждение остаётся на `warehouse.inventory.create`. Просмотр и предложение — `warehouse.stock.view`.

### Required user decision

None — resolved.

---

## `BLK-STAGE8-001G-PARTIAL-CONFIRM-ACTIVATION` — частичное подтверждение и активация BAR_LENGTH

**Status:** RESOLVED — решения PO 2026-12-28: A1 `PARTIALLY_CONFIRMED`; B1 разделение назначения и активации; C1…C7
**Task:** STAGE8-001G
**Detected:** 2026-12-28
**Resolved:** 2026-12-28
**HEAD:** `7f65d955ad6be0e55d346e27fd8cbf55a8623023`

### Reason

Бизнес-требование частичного подтверждения и отдельной активации `BAR_LENGTH` сформулировано, но утверждённая документация не задаёт однозначную техническую модель хранения, Query API, операций и guards. Текущая модель STAGE8-001B…001F не может представить смешанный состав без нового архитектурного решения. Production code STAGE8-001G не изменялся.

### Evidence

- Migration Policy §6: частично подтверждённый состав — подтверждённая часть доступна, неподтверждённый остаток остаётся `LENGTH_UNKNOWN`.
- Warehouse Spec §16A.1–16A.2 / Manifest §4.4: назначение способа учёта вручную; переход на `BAR_LENGTH` после готовности операций и подтверждения состава.
- STAGE8-001B/V62: одна запись состава на позицию; статусы только `LENGTH_UNKNOWN` | `CONFIRMED`; `CONFIRMED` требует точного совпадения производного метража со всем количеством позиции; `LENGTH_UNKNOWN` не хранит группы.
- Query API 001C: один статус на позицию (`NOT_RECORDED` / `LENGTH_UNKNOWN` / `CONFIRMED`).
- 001D–001F: подтверждённый и неизвестный состав на одной позиции не смешиваются; Receipt при назначенном `BAR_LENGTH` требует состав и отклоняет `LENGTH_UNKNOWN` / неподтверждённый положительный остаток.
- Отдельного признака активации нет: `material_reference_accounting_settings.accounting_method = BAR_LENGTH` сейчас включает размерный Receipt.

### Required PO decisions

См. варианты в отчёте STAGE8-001G 2026-12-28. Нужны решения по:

1. модели хранения частичного подтверждения;
2. различению назначения и активации `BAR_LENGTH`;
3. guards активации (частичный остаток, несколько позиций, `IN_TRANSIT`/`BLOCKED`, незавершённые передачи, нулевой остаток);
4. праву доступа и журналированию подтверждения/активации без нового permission, если PO не утвердит иное.

### Resolution

PO 2026-12-28: A1 `PARTIALLY_CONFIRMED`; B1 отдельный признак активации; C1 частичный остаток блокирует активацию; C2 все положительные позиции материала; C3 AVAILABLE/IN_TRANSIT/BLOCKED; C4 незавершённые передачи; C5 нулевой остаток допускается; C6 существующие права; C7 аудит без фиктивных движений.

### Required user decision

None — resolved. Продолжение реализации остановлено новым блокером `BLK-STAGE8-001G-MATERIAL-SETTINGS-PERMISSION`.

---

## `BLK-B3-MA-13-02-FIX1-MANUFACTURING-DATE-PERSISTENCE` — Manufacturing date not persisted

**Status:** RESOLVED — implementation complete 2026-10-19; shared DB migration/backfill **not executed** (awaiting controlled deployment)
**Task:** B3-MA-13-02-FIX1 — Persist and Display Order Manufacturing Date
**Detected:** 2026-10-19
**Resolved:** 2026-10-19 (code + V54 + prepared backfill; DBs untouched)

### Resolution

1. Flyway **V54** adds nullable `order_management.orders.ready_date` and `order_create_payload.ready_date`.
2. Import maps per-order `OrderImportBatch.readyDate` through `OrderCreatePayload` → `CustomerOrder`.
3. Worklist / OrderDto / Order List / Order Details display «Дата изготовления» independently of `createdAt`.
4. Pilot backfill prepared at `scripts/reconciliation/B3-MA-13-02-FIX1-pilot-ready-date-backfill.sql` (tmp_pilot only; not executed).

### Remaining operational step (not a code blocker)

Apply V54 to stage + pilot, then run the prepared pilot backfill under separate approval.

---

## `BLK-3.5.15-ADJUSTMENT-COMMENT-PERSISTENCE` — Adjustment comment persistence decision needed

**Status:** RESOLVED — V47 approved and applied 2026-09-25 (`warehouse.warehouse_operations.comment_text VARCHAR(1000) NULL`)
**Task:** Stage 3.5.15 — Task Dialog controls + Adjustment reason/history + History warehouse codes/comments
**Detected:** 2026-09-25
**Resolved:** 2026-09-25

### Accepted decision

1. Add nullable `comment_text VARCHAR(1000)` on `warehouse.warehouse_operations` (V47).
2. Field is generic immutable operation comment (not Adjustment-only).
3. ADJUSTMENT requires non-blank trimmed comment at application/service level.
4. Existing rows remain `NULL` (no backfill).
5. History read model projects comment; UI double-click shows comment-only dialog when present.

### Required user decision

None — resolved.

---

### `BLK-STAGE7-PARTIAL-RELEASE-PLAN` — Normative material plan for partial Release

**Status:** RESOLVED
**Detected:** 2026-08-21
**Resolved:** 2026-08-23
**Stage:** 7 Production
**Task:** STAGE7-012 (documented); STAGE7-012A (contract closure)
**Related:** Production Specification v2.3 §15.1.1; ADR-035

### Reason

Accepted Production Specification v2.2 разрешала повторный / частичный Release количеств во времени, но **не определяла** формулу масштабирования нормативного material plan при выпуске части `orderedQuantity`.

### Resolution

Accepted **Production Specification v2.3 §15.1.1 — Partial Release Material Plan**:

1. Frozen Specification (`Specification.lineQuantity` = `Q` на всю позицию) + `orderedQuantity` = `N`; запрещено `Q * N` повторное умножение.
2. Cumulative proportional allocation: `C_before = normalized(Q * R_before / N)`, `C_after = normalized(Q * R_after / N)`, `Plan_current = C_after - C_before`.
3. Final Release (`R_after == N`): `C_after = Q` exactly; SUM(plans) == `Q`.
4. Precision: scale 6, `RoundingMode.HALF_UP`, `BigDecimal` only.
5. Rule applies to `MaterialPlanningSource.SPECIFICATION` only in Stage 7; opaque `CuttingPlanId` does not drive quantity.
6. Plan vs fact separation preserved; Warehouse Consumption uses actualQuantity.

`STAGE7-013` unblocked (READY).

---

### `BLK-STAGE7-WAREHOUSE-INTEGRATION-READINESS` — Warehouse public contracts and verify baseline before Production

**Status:** RESOLVED
**Detected:** 2026-08-17
**Resolved:** 2026-08-17
**Stage:** 7 Production (pre-implementation)
**Task:** STAGE7-000B
**Related:** Warehouse Specification v1.6; Production Specification v2.2 §11, §13–§15; ADR-036

### Reason

Before first Production implementation task:

1. full reactor `mvn verify` failed (4× SpotBugs NP in `WarehouseOperationEngine`);
2. actual Warehouse API mixed read and write without explicit Query/Command boundary;
3. MaterialReference availability identity and Transfer draft lifecycle required verification for Stage 7.

### Resolution

- SpotBugs NP fixed via explicit transaction-result null guard (no suppressions).
- Split public surface: `WarehouseQueryApi` (read-only) + `WarehouseCommandApi` (mutating).
- Exact availability via `materialReferenceId` / `MaterialIdentityRequest`; legacy article path isolated.
- Transfer draft → send → receive lifecycle; draft does not mutate stock.
- `WarehouseCommandApi.consume` joins outer transaction (ADR-036) — integration test added.
- ArchUnit rule: cross-capability modules must not import Warehouse internals.
- Full reactor `mvn verify` PASS.

`STAGE7-001` unblocked (READY). Atomicity blocker remains RESOLVED (not reopened).

---

### `BLK-STAGE7-RELEASE-CONSUMPTION-ATOMICITY` — Cross-capability atomicity for Production Release + Warehouse Consumption

**Status:** RESOLVED
**Detected:** 2026-08-17
**Resolved:** 2026-08-17
**Stage:** 7 Production
**Related:** Production Specification v2.2 §21; ADR-035; ADR-036; Document Engine Specification v1.2

### Reason

Production Release и Warehouse Consumption **не могут быть реализованы**, пока не определено, как гарантировать согласованное выполнение:

```text
Production Release = success
Warehouse Consumption = success
```

либо:

```text
оба = failure / rollback
```

Промежуточные состояния недопустимы:

- материал списан, но Production Release не зафиксирован;
- Production Release проведён, но Warehouse Consumption не выполнен.

Публичный контракт Document Engine гарантирует атомарность **одной** lifecycle-операции документа и его Document Processor. Явной платформенной гарантии атомарного проведения **двух** документов разных Capability в одной транзакции в текущей DE Spec нет.

### Evidence

- Document Engine Specification: processor внутри TX соответствующей lifecycle-операции; partial apply исключён **для одного** документа.
- Constitution принцип 19 / 28; ADR-035; Production Spec v2.2 §21.

### Options (Start Gate)

1. Подтвердить empirically/архитектурно, что outer application TX + `DocumentEngine.post` с `Propagation.REQUIRED` атомарно охватывает Warehouse Consumption и Production Release; зафиксировать это в DE Spec или ADR.
2. Принять отдельный ADR / расширение Document Engine для multi-document orchestration между Capability.
3. Иное решение пользователя — только через новый ADR; обходные «eventual consistency» алгоритмы без явного принятия запрещены.

### Recommendation

Закрыть пункт на Start Gate Stage 7 до появления READY implementation tasks. До закрытия не начинать mutating Stage 7.

### Required user decision

None — resolved by ADR-036 / option 1.

### Resolution

Выбран вариант 1: **outer shared ACID transaction**.

- Document Engine lifecycle operations присоединяются к ambient transaction через **REQUIRED** (class-level `@Transactional`, без `REQUIRES_NEW` для create/post/processor).
- Общий `PlatformTransactionManager` / `DataSource` (Spring `DataSourceTransactionManager` + JDBC `DataSource`).
- ADR-036 Accepted: Shared ACID Transaction for Cross-Capability Document Orchestration.
- Document Engine Specification **v1.2** — раздел Multi-document / ambient transaction contract.
- Production Specification **v2.2** §21 — orchestration model.
- ADR-035 не supersede; atomicity mechanism → ADR-036.
- Integration test: `DocumentEngineMultiDocumentTransactionIT`
  - `successCommitsBothDocumentsJournalsAndSideEffects`
  - `secondDocumentFailureRollsBackFirstDocumentAndAllSideEffects`
  - `afterCommitEventsPublishOnlyAfterOuterCommit`
  - `afterCommitEventsAreNotPublishedWhenSecondDocumentRollsBack`
- Verification command: `mvn -pl :tmp-document-engine -am verify`
- Result: **PASS** (surefire 40, failsafe 15 including the 5 multi-document cases).

Production implementation не начиналась. Warehouse core не переделывался. Platform Core не изменялся. Saga / eventual consistency / 2PC не введены.

---

**Other active blockers: NONE**

---

## `BLK-018` — `Maven command unavailable for required verification`

**Status:** RESOLVED
**Task:** `STAGE6-001`
**Detected:** 2026-08-06

### Reason

Обязательные команды verification для STAGE6-001 не могут быть выполнены, потому что `mvn` недоступна в текущем локальном окружении.

### Evidence

- Document/file/check: `mvn validate` → `CommandNotFoundException` (`mvn` not recognized).
- Document/file/check: `mvn -q -pl tmp-architecture-tests -am test` → `CommandNotFoundException`.
- Document/file/check: `where.exe mvn` → executable not found.

### Options

1. Установить Maven и добавить его в `PATH`, затем повторить verification-команды.
2. Указать путь к уже установленному `mvn.cmd`, чтобы запускать проверки через абсолютный путь.

### Recommendation

Вариант 1: установить/подключить Maven в `PATH`, после чего повторно запустить verification STAGE6-001.

### Resolution

Найден локальный Maven в IntelliJ:
`C:\Program Files\JetBrains\IntelliJIdea2025.2\plugins\maven\lib\maven3\bin\mvn.cmd`.

Verification успешно выполнен этим бинарником:

- `mvn.cmd -version` — PASS (Maven 3.9.9, Java 21.0.11)
- `mvn.cmd validate` — PASS
- `mvn.cmd test` — PASS
- `mvn.cmd test -pl tmp-architecture-tests -am` — PASS

---

## `BLK-001` — `Shell execution environment unavailable`

**Status:** RESOLVED
**Task:** `STAGE0-001`
**Detected:** 2026-07-17

### Reason

Команды в Shell не возвращают exit status, из-за чего невозможно достоверно выполнить обязательную verification-команду задачи.

### Evidence

- Document/file/check: `mvn -q -DskipTests validate` -> "The shell command returned no exit status, so its result is unknown".
- Document/file/check: `dir` -> "The shell command returned no exit status, so its result is unknown".

### Options

1. Перезапустить/восстановить терминальное окружение Cursor и продолжить с текущего состояния файлов.
2. Разрешить временную ручную верификацию вне Shell tool (с локальным подтверждением пользователя).

### Recommendation

Вариант 1: восстановить Shell execution в среде Cursor и продолжить автоматический цикл, сохранив строгую трассируемость verification.

### Required user decision

Можете перезапустить/восстановить терминальную среду Cursor и подтвердить, что можно повторно запустить `mvn -q -DskipTests validate`?

---

# Blocker Template

## `<BLOCKER-ID>` — `<title>`

**Status:** OPEN | RESOLVED
**Task:** `<TASK-ID>`
**Detected:** YYYY-MM-DD

### Reason

...

### Evidence

- Document/file/check: ...

### Options

1. ...
2. ...

### Recommendation

...

### Required user decision

Один конкретный вопрос.

### Resolution

Терминальная среда восстановлена; проверка выполнена локальным portable Maven (`.tools/apache-maven-3.9.9/bin/mvn.cmd`), `validate` прошёл успешно.

## `BLK-002` — `JDK 21 compiler not available in environment`

**Status:** RESOLVED
**Task:** `STAGE0-004`
**Detected:** 2026-07-17

### Reason

Для Stage 0 и текущего parent build baseline требуется Java 21, но доступен только JRE 21 и JDK 17. Компиляция тестов невозможна в требуемом окружении.

### Evidence

- Document/file/check: `docs/TMP/TMP-Discussion-Checklist.md` указывает Java 21 LTS как целевую версию.
- Document/file/check: `.tools/apache-maven-3.9.9/bin/mvn.cmd -q test` -> "No compiler is provided in this environment".
- Document/file/check: запуск с `JAVA_HOME` на JDK 17 -> fail enforcer rule: Java version not in `[21,)`.

### Options

1. Установить JDK 21 и повторить `STAGE0-004` verification.
2. Ослабить Java baseline до 17 (потребует изменения утвержденных документов/архитектурного решения).

### Recommendation

Вариант 1: установить JDK 21 и продолжить Stage 0 без отклонений от утвержденных требований.

### Required user decision

Можете установить/подключить JDK 21 в среде (или указать путь к уже установленному JDK 21), чтобы я продолжил `STAGE0-004`?

### Resolution

Установлен portable JDK 21 в `.tools/jdk-21.0.11+10`; `mvn test` выполнен успешно с `JAVA_HOME` на JDK 21.

## `BLK-003` — `Docker environment unavailable for Testcontainers`

**Status:** RESOLVED
**Task:** `STAGE0-009`
**Detected:** 2026-07-17

### Reason

Интеграционные тесты Testcontainers не могут быть выполнены: Docker environment не найден в системе.

### Evidence

- Document/file/check: `mvn -q -pl :tmp-infra-db verify` -> `Could not find a valid Docker environment`.
- Document/file/check: Testcontainers log reports `docker-machine executable was not found on PATH`.

### Options

1. Установить и запустить Docker Desktop (или другой Docker engine), затем повторить `STAGE0-009` verification.
2. Временно пропустить containerized integration tests (нарушает acceptance criteria Stage 0).

### Recommendation

Вариант 1: установить/запустить Docker и продолжить автопроход без изменения спецификации.

### Required user decision

Можете установить и запустить Docker, чтобы я завершил `STAGE0-009` и продолжил Stage 0?

### Resolution

Docker Desktop установлен и запущен; WSL2 kernel обновлён; Testcontainers обновлён до 1.21.4 с `api.version=1.44` для совместимости с Docker Engine 29. Verification `mvn -q -pl :tmp-infra-db verify` PASSED.

## `BLK-004` — `TmpBootstrapApplication excludes database auto-configuration`

**Status:** RESOLVED
**Task:** `STAGE0-012` (re-opened)
**Detected:** 2026-07-20

### Reason

Stage 0 acceptance review выявил, что `TmpBootstrapApplication` исключает `DataSourceAutoConfiguration` и `FlywayAutoConfiguration`. Из-за этого packaged `TMP.exe` не подключается к PostgreSQL и не применяет Flyway, несмотря на успешные тесты модуля `tmp-infra-db`.

### Evidence

- Document/file/check: `tmp-bootstrap-app/src/main/java/com/tmp/bootstrap/TmpBootstrapApplication.java` содержит `@SpringBootApplication(exclude = {DataSourceAutoConfiguration.class, FlywayAutoConfiguration.class})`.
- Document/file/check: acceptance review — `TMP.exe` стартует без DB/Flyway wiring.
- Document/file/check: `tmp-infra-db` integration tests проходят на отдельном `InfraDbTestApplication`, не на реальном bootstrap entry point.

### Options

1. Удалить exclusions, настроить профили dev/test/package и добавить integration test на `TmpBootstrapApplication` с PostgreSQL Testcontainers.
2. Оставить exclusions и полагаться только на ручную конфигурацию (нарушает acceptance criteria Stage 0).

### Recommendation

Вариант 1: восстановить штатный Spring Boot wiring DataSource/Flyway в bootstrap и закрыть Stage 0 только после PostgreSQL/Flyway integration test на реальном entry point.

### Required user decision

Не требуется — исправление выполняется в рамках текущего Stage 0 rework.

### Resolution

Удалены exclusions из `TmpBootstrapApplication`; настроены профили `dev`/`test`/`package` (package использует `TMP_DB_URL`, `TMP_DB_USERNAME`, `TMP_DB_PASSWORD`); добавлен `TmpBootstrapPostgresIntegrationIT` на реальном entry point; усилены `SpringContextSmokeTest` и `PackagingSmokeIT`. Verification: `mvn clean verify` и `mvn clean verify -Ppackage` PASSED.

---

## `BLK-005` — `Unstable PlatformEvent and DomainEvent metadata`

**Status:** RESOLVED
**Task:** `STAGE1-014`
**Detected:** 2026-07-20

### Reason

`PlatformEvent.eventId()`, `PlatformEvent.occurredAt()`, `DomainEvent.eventId()` и `DomainEvent.occurredAt()` генерировали новые значения при каждом вызове через default methods, что нарушало стабильность event contract.

### Evidence

- Document/file/check: acceptance review Stage 1 — repeated calls to `eventId()` / `occurredAt()` returned different values.
- Document/file/check: `PlatformStartedEvent` / `PlatformStoppingEvent` наследовали нестабильное поведение default methods.

### Options

1. Ввести immutable base classes с metadata на construction time и убрать генерацию из default methods.
2. Оставить lazy generation в getters (нарушает acceptance criteria).

### Recommendation

Вариант 1: единый стабильный event contract через `AbstractPlatformEvent` / `AbstractDomainEvent`.

### Required user decision

Не требуется — исправление выполняется в рамках Stage 1 rework.

### Resolution

Удалены default generators из `PlatformEvent` и `DomainEvent`; добавлены `AbstractPlatformEvent` и `AbstractDomainEvent` с immutable `eventId` / `occurredAt`; обновлены `PlatformStartedEvent` и `PlatformStoppingEvent`; расширены тесты `SynchronousEventBusTest` (metadata stability, unsubscribe, supertype subscription, multiple handlers, handler failure policy). Verification PASSED.

---

## `BLK-006` — `Lifecycle failure consistency in DefaultLifecycleManager`

**Status:** RESOLVED
**Task:** `STAGE1-014`
**Detected:** 2026-07-20

### Reason

`DefaultLifecycleManager` некорректно обрабатывал startup/shutdown failures: не было rollback ранее запущенных компонентов, platform state после stop failure мог сообщать успешное завершение, повторные `startAll`/`stopAll` не защищены.

### Evidence

- Document/file/check: acceptance review Stage 1 — initialize/start failure не переводил platform в `FAILED` с rollback.
- Document/file/check: stop failure мог оставить platform в `STOPPED` вместо `FAILED`.

### Options

1. Переписать lifecycle transitions с явным rollback и защитой от повторных вызовов.
2. Оставить best-effort lifecycle (нарушает acceptance criteria).

### Recommendation

Вариант 1: строгие transitions, rollback в обратном порядке, исходное исключение с suppressed rollback errors.

### Required user decision

Не требуется — исправление выполняется в рамках Stage 1 rework.

### Resolution

Переписан `DefaultLifecycleManager`: допустимые transitions зафиксированы; при initialize/start failure component → `FAILED`, platform → `FAILED`, rollback в обратном порядке с сохранением исходного исключения; при stop failure platform → `FAILED`; повторные `startAll`/`stopAll` отклоняются; добавлен `platformState()` в API; comprehensive tests в `DefaultLifecycleManagerTest`. Verification PASSED.

---

## `BLK-007` — `Split component registration across PlatformRegistry and LifecycleManager`

**Status:** RESOLVED
**Task:** `STAGE1-014`
**Detected:** 2026-07-20

### Reason

Регистрация компонента требовала двух независимых вызовов (`PlatformRegistry.register()` и `LifecycleManager.registerComponent()`), что допускало partial state и нарушало atomic registration contract.

### Evidence

- Document/file/check: acceptance review Stage 1 — split registration API.
- Document/file/check: `PlatformCoreIntegrationIT` использовал два register-вызова.

### Options

1. Единый публичный `PlatformCore.registerComponent()` с atomic rollback при failure.
2. Документировать необходимость двух вызовов (нарушает acceptance criteria).

### Recommendation

Вариант 1: один публичный registration path; registries read-only снаружи.

### Required user decision

Не требуется — исправление выполняется в рамках Stage 1 rework.

### Resolution

Добавлен `PlatformCore.registerComponent(PlatformComponent)` как единственный публичный entry point; `PlatformRegistry.register()` и `LifecycleManager.registerComponent()` удалены из public API; internal `registerInternal`/`unregisterInternal` на implementations; обновлён `PlatformCoreIntegrationIT`; добавлен `DefaultPlatformCoreRegistrationTest`. Verification PASSED.

---

## `BLK-008` — `Stage 1 acceptance review remaining defects`

**Status:** RESOLVED
**Task:** `STAGE1-015`
**Detected:** 2026-07-21

### Reason

Повторная проверка Stage 1 выявила оставшиеся дефекты после частичного закрытия BLK-007:

1. Регистрация компонентов разрешена после начала lifecycle.
2. Публичные platform events (`PlatformStartedEvent`, `PlatformStoppingEvent`) находились во внутреннем пакете `com.tmp.core.event`.
3. Исключение обработчика `PlatformStoppingEvent` предотвращало вызов `lifecycleManager.stopAll()`.
4. ArchUnit требовал ручного перечисления каждого внутреннего пакета `com.tmp.core`.

### Evidence

- Document/file/check: acceptance review — `registerComponent()` не проверял platform state.
- Document/file/check: `PlatformCoreIntegrationIT` импортировал `com.tmp.core.event.PlatformStartedEvent`.
- Document/file/check: `PlatformCoreAutoConfiguration.onContextClosed` вызывал `stopAll()` только после `publish()` без `finally`.
- Document/file/check: `Stage1PlatformCoreArchitectureTest` перечислял internal packages вручную.

### Options

1. Закрыть все четыре дефекта в рамках STAGE1-015 без перехода к Stage 2.
2. Отложить исправления до Stage 2 (нарушает acceptance criteria Stage 1).

### Recommendation

Вариант 1: завершить Stage 1 с полным compliance по registration guard, public event packages, shutdown resilience и generic ArchUnit rule.

### Required user decision

Не требуется — исправление выполняется в рамках Stage 1 rework.

### Resolution

`registerComponent()` разрешает регистрацию только в `REGISTERED` и `STOPPED`; platform events перенесены в `com.tmp.core.api.event.platform`; shutdown listener использует `try/finally` для гарантированного `stopAll()`; ArchUnit rule обобщён на `com.tmp.core..` minus `com.tmp.core.api..`; добавлены тесты registration guard и `PlatformCoreLifecycleListenerTest`. Verification PASSED.

---

## `BLK-009` — `Registration/lifecycle race condition (split synchronization)`

**Status:** RESOLVED
**Task:** `STAGE1-016`
**Detected:** 2026-07-21

### Reason

`DefaultPlatformCore.registerComponent()` синхронизировался через отдельный `registrationLock`, а `DefaultLifecycleManager.startAll()`/`stopAll()` — через монитор lifecycle manager. Проверка `platformState` и lifecycle-регистрация не были атомарны относительно перехода `REGISTERED` → `INITIALIZING`, что допускало partial state и `ConcurrentModificationException`.

### Evidence

- Document/file/check: STAGE1-015 re-review — race между `registerComponent()` и `startAll()`.
- Document/file/check: `DefaultPlatformCore` использовал `registrationLock`, не связанный с lifecycle monitor.

### Options

1. Объединить synchronization boundary в `DefaultLifecycleManager` для registration, state reads и lifecycle transitions.
2. Оставить split locks (нарушает acceptance criteria).

### Recommendation

Вариант 1: единый monitor lifecycle manager; `registerComponentWithRegistry()`; snapshot iteration в `startAll()`.

### Required user decision

Не требуется — исправление выполняется в рамках Stage 1 rework.

### Resolution

Удалён `registrationLock`; атомарная регистрация перенесена в `DefaultLifecycleManager.registerComponentWithRegistry()` под тем же monitor, что `startAll()`/`stopAll()`; все read/write lifecycle state синхронизированы; `startAll()` итерирует snapshot `List.copyOf(components.values())`; добавлены deterministic concurrency test (200 iterations) и restart-after-STOPPED test. Verification PASSED.

---

## Stage 2 note

Stage 2 (`STAGE2-001..026`) завершён. Re-review residual BLK-011 и BLK-013 устранены в STAGE2-022..026. Stop before Stage 3.

---

## `BLK-010` — `Duplicate DocumentEngine Spring beans`

**Status:** RESOLVED
**Task:** `STAGE2-017`
**Detected:** 2026-07-21

### Reason

`DocumentEngineAutoConfiguration` создаёт два Spring bean типа `DocumentEngine`: `DefaultDocumentEngine documentEngine` и `DocumentEngine documentEngineFacade`. `DesktopBootstrap.getBean(DocumentEngine.class)` получает несколько кандидатов.

### Evidence

- Document/file/check: `DocumentEngineAutoConfiguration.java` — два `@Bean` метода возвращают `DocumentEngine`.
- Document/file/check: `DesktopBootstrap.java` — `springContext.getBean(DocumentEngine.class)`.

### Options

1. Оставить один `@Bean` типа `DocumentEngine` и удалить facade bean.
2. Добавить `@Primary` на один из beans (не устраняет дублирование).

### Recommendation

Вариант 1: единственный bean `DocumentEngine`; тесты bean lookup и DesktopBootstrap smoke test.

### Required user decision

Не требуется — исправление выполняется в рамках Stage 2 rework.

### Resolution

Удалён `documentEngineFacade`; единственный `@Bean DocumentEngine documentEngine(...)` возвращает `DefaultDocumentEngine`. Re-review 2026-07-22 подтвердил полное устранение.

---

## `BLK-011` — `Non-atomic processor registration (transaction final outcome)`

**Status:** RESOLVED
**Task:** `STAGE2-022`
**Detected:** 2026-07-21
**Reopened:** 2026-07-22

### Reason

`registerProcessor()` пишет document type в БД, затем меняет in-memory registry, но commit транзакции происходит после возврата метода. При outer `rollbackOnly` или commit failure: тип отсутствует в БД, а processor остаётся в registry.

### Evidence

- Document/file/check: re-review Stage 2 — registry mutate before final commit outcome.
- Document/file/check: `DefaultDocumentEngine.registerProcessor()` без rollback compensation.

### Options

1. Compensating unregister через `TransactionSynchronization.afterCompletion` при non-COMMITTED.
2. Отложить mutate registry до `afterCommit` (ломает same-TX create после register).

### Recommendation

Вариант 1: immediate registry register + compensation on rollback; FK + `documentTypeExists` guard на create.

### Required user decision

Не требуется — исправление в STAGE2-022.

### Resolution

Добавлен `registerProcessorRollbackCompensation`: при `afterCompletion != COMMITTED` вызывается `processorRegistry.unregister`. Create проверяет `documentTypeExists`. FK `fk_documents_document_type` в `V3__documents_document_type_fk.sql`. Тесты: `DefaultDocumentEngineRegistrationTransactionTest`, `DocumentEnginePostgresIntegrationIT`. Verification PASSED.

---

## `BLK-012` — `Document events published before transaction commit`

**Status:** RESOLVED
**Task:** `STAGE2-019`
**Detected:** 2026-07-21

### Reason

`publishAfterCommit()` напрямую вызывает синхронный `EventBus.publish()` внутри транзакции. События доставляются до commit; при rollback события уже опубликованы.

### Evidence

- Document/file/check: acceptance review Stage 2 — direct EventBus publish inside transaction.

### Options

1. `TransactionSynchronization.afterCommit` (monolith).
2. Message broker (запрещено).

### Recommendation

Вариант 1.

### Required user decision

Не требуется.

### Resolution

`TransactionAfterCommitEventPublisher` публикует только после commit. Основная часть BLK-012 подтверждена re-review; residual handler-failure → BLK-013.

---

## `BLK-013` — `After-commit event handler failure policy undefined`

**Status:** RESOLVED
**Task:** `STAGE2-023`
**Detected:** 2026-07-22

### Reason

Исключение after-commit подписчика пробрасывалось вызывающему коду после успешного commit документа.

### Evidence

- Document/file/check: `TransactionAfterCommitEventPublisher.afterCommit` → `eventBus.publish` without catch.
- Document/file/check: Platform Core `SynchronousEventBus` propagates handler failures (контракт не менялся).

### Options

1. Document Engine: log + swallow после commit; документировать best-effort; не менять Platform Core.
2. Изменить Platform Core (отдельный blocker).

### Recommendation

Вариант 1.

### Required user decision

Не требуется.

### Resolution

`deliverSafely` логирует и поглощает delivery failures. Policy в javadoc: документная операция не откатывается; callers must not retry mutations. Platform Core unchanged. Тесты: `DefaultDocumentEngineTransactionEventTest`, `DocumentEnginePostgresIntegrationIT`. Verification PASSED.

---

## `BLK-014` — `Public APIs cannot reverse external Capability contributions`

**Status:** RESOLVED
**Task:** `STAGE3-022`
**Detected:** 2026-07-22

### Reason

Stage 3 acceptance review: `CapabilityRegistrationService` не мог полностью откатить внешние contributions при ошибке позднего шага; деактивация оставляла stale Platform Core capability metadata, public services, document processors и event subscriptions. Partial external state не является допустимым поведением.

### Evidence

- Document/file/check: acceptance review Stage 3 — registration rollback left Platform Core descriptor / Document Processor / service registrations.
- Document/file/check: `CapabilityRegistrationService` javadoc acknowledged residual limitation before rework.
- Document/file/check: tests previously tolerated partial external state.

### Options

1. **Минимальные owner-aware reversible public API** (Stage 1–2):
   - `ServiceRegistration` handle с `unregister()`; `ServiceRegistry.register()` возвращает handle.
   - `CapabilityRegistry.unregister(String capabilityId)`.
   - `DocumentProcessorRegistration` с `unregister()` и `deactivate()`; `DocumentEngine.registerProcessor()` возвращает handle.
   - Event subscriptions: `EventSubscription` handles, tracked by Capability Engine.
2. Reflection / internal map cleanup / Spring Context bypass (запрещено политикой Stage 3).

### Recommendation

Вариант 1: расширить принятые public API Stage 1–2 минимальными compensation handles; Capability Engine ведёт стек compensation и снимает event subscriptions при rollback / activation failure / stop / deactivation.

### Required user decision

Не требуется — API proposal принят; реализация в STAGE3-022.

### Resolution

Добавлены reversible public API:
- `com.tmp.core.api.ServiceRegistration` + `DefaultServiceRegistry` unregister by handle;
- `CapabilityRegistry.unregister` + `DefaultCapabilityRegistry`;
- `DocumentProcessorRegistration` + `deactivate()` / `unregister()` в Document Engine;
- `DocumentStoragePort.hasDocumentsForType()` / `unregisterDocumentType()`.

Capability Engine: `CapabilityExternalContributionRegistry`, `CapabilityEventSubscriptionRegistry`, `CapabilityTrackingEventBus`, atomic `CapabilityRegistrationService` с compensation stack, lifecycle failure handling и deactivation cleanup. Acceptance tests: `CapabilityDeactivationAcceptanceTest`, `CapabilityLifecycleFailureAcceptanceTest`, расширенные registration/lifecycle/PostgreSQL ITs. Verification: `mvn clean verify`, `mvn clean verify -Ppackage`, manual `TMP.exe`.

---

## `BLK-015` — `Lifecycle failures leave stale Capability contributions`

**Status:** RESOLVED
**Task:** `STAGE3-024`
**Detected:** 2026-07-23

### Reason

Повторная проверка Stage 3 после BLK-014: при `onInitialize` failure Capability переходит в `FAILED`, но external/internal contributions остаются доступными. `deactivate()` ставит `DEACTIVATED` до завершения cleanup. `handleActivationFailure` может потерять исходную ошибку при исключении cleanup. `unsubscribeAll` молча поглощает unsubscribe failures.

### Evidence

- Document/file/check: `CapabilityLifecycleManager.handleLifecycleFailure` — только `unsubscribeAll` + `markFailed`; catalogs / services / processors / platform metadata не снимались.
- Document/file/check: `deactivate()` вызывал `transition(...DEACTIVATED)` до cleanup.
- Document/file/check: `handleActivationFailure` вызывал cleanup без сохранения исходного activation failure при исключении cleanup.
- Document/file/check: `CapabilityEventSubscriptionRegistry.unsubscribeAll` — `catch (RuntimeException ignored)`.

### Options

1. Единый `cleanupFailedCapability` / `cleanupContributions`: unsubscribe + catalogs + services + processors + platform metadata; продолжать после ошибок; исходное lifecycle exception сохранять; cleanup failures — `suppressed`. `DEACTIVATED` только после успешной полной cleanup; иначе `FAILED`. `unsubscribeAll` агрегирует failures.
2. Точечные патчи без единого механизма (риск расхождения путей failure).

### Recommendation

Вариант 1.

### Required user decision

Не требуется — исправление в STAGE3-024.

### Resolution

`CapabilityLifecycleManager`: единый `cleanupContributions` / `cleanupFailedCapability` для initialize, activation, stop и deactivation failures; `DEACTIVATED` только после успешной полной cleanup. `CapabilityEventSubscriptionRegistry.unsubscribeAll` возвращает агрегированное failure. `CapabilityExternalContributionRegistry.deactivateAll` продолжает после ошибок и возвращает first+suppressed. Тесты: `CapabilityLifecycleCleanupAcceptanceTest`, PostgreSQL IT Order 5. Verification: `mvn clean verify`, `mvn clean verify -Ppackage`, manual `TMP.exe`.

---

## `BLK-016` — `Stage 4 Security acceptance defects`

**Status:** RESOLVED
**Task:** `STAGE4-041`…`STAGE4-048` (corrective); blocks `STAGE4-040`
**Detected:** 2026-07-23

### Reason

Stage 4 acceptance review: шесть блокирующих дефектов Security (transaction/session consistency при login, timing side-channel, non-atomic bootstrap admin, bootstrap secret в репозитории, отсутствие ownership у permission definitions, активная session удалённого пользователя), плюс необходимость case-insensitive unique role name, remediation VERIFICATION-LOG, и idempotent document-type re-registration при повторном запуске packaged app.

### Evidence

1. **Authentication transaction / session:** `AuthenticationApplicationService.login` — `@Transactional`; `LOGIN_FAILURE` audit + `AuthenticationFailedException` в одной транзакции → audit откатывается. `sessionContext.open` до audit/commit success → частичная session при audit/commit failure.
2. **Timing side-channel:** unknown login short-circuit без `PasswordHasher.matches`.
3. **Bootstrap:** role создаётся до user; `DuplicateLoginException` поглощается; concurrent loser может оставить лишнюю role; нет unique `lower(roles.name)`.
4. **Secret in repo:** `application-dev.yml` содержит default `dev-admin-password` через `${TMP_SECURITY_BOOTSTRAP_ADMIN_PASSWORD:dev-admin-password}`.
5. **Permission ownership:** `security.permission_definitions` / `PermissionDefinition` без `owner_capability_id`; sync не детектит конфликты ownership и не деактивирует orphan/inactive-capability definitions.
6. **Deleted user session:** `AuthorizationApplicationService` не проверяет `UserStatus`; `deleteUser` не очищает session текущего пользователя.
7. **Packaged restart:** `CapabilityRegistrationService.registerDocumentContributions` трактует DB-persisted document types как конфликт → второй запуск `TMP.exe` падает.

### Options

1. Corrective tasks STAGE4-041…048 (рекомендуется): точечные исправления по owner-областям + PostgreSQL Testcontainers tests + VERIFICATION-LOG remediation; затем STAGE4-040.
2. Отложить Stage 4 и перейти к Stage 5 (запрещено governance / user instruction).

### Recommendation

Вариант 1.

### Required user decision

Не требуется — acceptance review уже задал исправления; агент выполняет STAGE4-041…048 без Git-операций и без Start Gate Stage 5.

### Resolution

Corrective tasks STAGE4-041…048 implemented and verified:

1. Authentication: separate `REQUIRES_NEW` audit transactions; session opens only after success-audit commit (`AuthenticationApplicationService`, `AuthenticationPostgresIntegrationIT`).
2. Timing side-channel: constant dummy BCrypt hash + always `PasswordHasher.matches` for unknown/deleted paths.
3. Bootstrap: `pg_advisory_xact_lock` + re-check `existsAny`; no swallowed duplicate path; concurrent IT; `uk_roles_name` on `lower(name)` in V5.
4. `application-dev.yml` bootstrap defaults removed; env-only credentials; fail-fast without password leakage.
5. V5 `owner_capability_id` NOT NULL + index; sync ownership/conflict/orphan/inactive deactivation without deleting assignments/overrides.
6. Authorization consults `UserStatus`; self-delete clears session; deleted-user ITs.
7. Capability document contribution registration restart-safe (DB-persisted types).
8. VERIFICATION-LOG Latest result + STAGE4-019..023 honest batch note.

Automated gate after fixes: `mvn clean verify`, `mvn clean verify -Ppackage`, `TMP.exe` first and second launch — PASSED. BLK-016 closed. Formal Stage 4 close completed later via STAGE4-054 (2026-07-24) after user GUI confirmation.

---

## `BLK-017` — `Stage 4 Security residual acceptance defects after BLK-016`

**Status:** RESOLVED
**Task:** `STAGE4-049`…`STAGE4-053` (corrective); blocks `STAGE4-040`
**Detected:** 2026-07-23

### Reason

Повторная проверка Stage 4 подтвердила устранение основной части BLK-016, но выявила четыре оставшихся acceptance defects:

1. **V5 legacy permission ownership:** V5 backfill ставит `owner_capability_id = 'legacy.unassigned'`; sync сравнивал owner строго с Capability ID и бросал `PermissionOwnershipConflictException` на upgrade существующей V4-БД.
2. **Logout + audit failure:** `logout` писал audit до `sessionContext.close()`; при audit failure session оставалась активной.
3. **Login with pre-existing session:** failed login при уже активной session сохранял старую session (нарушение STAGE4-041 «on any login failure session must be absent»).
4. **Login vs user delete race:** после успешной проверки пароля concurrent logical delete мог позволить открыть session для DELETED user.

### Evidence

- Document/file/check: `PermissionSynchronizationApplicationService` — strict owner equality without legacy claim.
- Document/file/check: Flyway `V5__permission_ownership_and_role_name_unique.sql` — `legacy.unassigned` backfill (V4/V5 не изменять).
- Document/file/check: `AuthenticationApplicationService.logout` — `close()` only after successful audit.
- Document/file/check: `AuthenticationApplicationService.login` — no prior-session close; no `UserStatus` re-check immediately before `sessionContext.open`.

### Options

1. Corrective tasks STAGE4-049…053 (рекомендуется): legacy ownership claim + logout try/finally + close-before-login + status re-check/race IT + automated verification; затем STAGE4-040 после ручного UI.
2. Отложить и перейти к Stage 5 (запрещено).

### Recommendation

Вариант 1.

### Required user decision

Ручной packaged GUI smoke (неверный пароль / вход / navigation / logout / Login Screen / повторный запуск / отсутствие credentials в logs) подтверждает пользователь перед закрытием STAGE4-040.

### Resolution

Corrective STAGE4-049…053 implemented and verified:

1. `PermissionDefinition.claimLegacyOwnership` + sync one-time legacy claim; V4/V5 SQL unchanged; `PermissionOwnershipUpgradePostgresIntegrationIT` + packaged `TMP.exe` on V4-seeded DB → owner=`security-administration`, assignments preserved.
2. `logout` closes session in `finally`; audit failure propagates; unit + PostgreSQL IT.
3. `login` closes prior session first; failed login leaves no session; switch-user opens only new session.
4. `UserStatus` re-checked before `sessionContext.open`; deterministic `LoginDeleteRacePostgresIntegrationIT`.

Automated gate: `mvn clean verify` PASSED; `mvn clean verify -Ppackage` PASSED; detached `TMP.exe` on V4→V5 DB PASSED. BLK-017 closed.

**2026-07-24 follow-up:** User confirmed full manual packaged GUI checklist PASS. STAGE4-040 closed by STAGE4-054; Stage 4 DONE 100% / `STAGE_COMPLETE`. Non-blocking residual UI defect (Security Audit pagination encoding) tracked as `BACKLOG-001` — not a blocker, not fixed in Stage 4 close. Active blocker: None. Stage 5 not started.

---

## Stage 5 Start Gate — documentation gate result (STAGE5-000)

**Date:** 2026-07-24
**Task:** `STAGE5-000`
**Status:** No blocker raised.

Documentation gate for Stage 5 PASSED. Order Management Specification contradictions (production-status storage inside Order Item; mixed commercial/production lifecycle; storage-owner ≠ change-owner statement; mutating operations exposed as external Public API; missing business documents and transition matrices; non-conformant capability codes; `IN_PROGRESS`/`COMPLETED` order statuses without a commercial process) were resolved directly in `Order-Management-Specification.md` v1.1 under existing accepted ADRs (ADR-003, ADR-004, ADR-017, ADR-018, ADR-019, ADR-020, ADR-021). No new ADR was required and none was created.

No unresolved contradiction remains; Stage 5 is **not** blocked. No previously closed blocker or backlog entry was removed or altered. Active blocker: None.

---

## Stage 5 Documentation Gate corrections (STAGE5-000-FIX)

**Date:** 2026-07-24
**Task:** `STAGE5-000-FIX`
**Status:** Documentation blockers recorded and closed after re-verification. Active blocker: None.

Post-STAGE5-000 review identified six documentation-level blockers. During the fix, Stage 5 was temporarily blocked by documentation contradictions and `STAGE5-001` was moved to `PLANNED`; `STAGE5-000-FIX` was opened as the single `READY` task. Each blocker below was resolved and verified before closure. History is retained (records added, none removed).

| # | Documentation blocker | Resolution | Status |
|---|---|---|---|
| DOC-BLK-1 | Отсутствовал business document payload contract (не определено, где живёт бизнес-содержимое документа). | Введён ADR-028 «Capability-owned Business Document Payload»; Spec v1.2 §11: typed payload, связанный по `DocumentId`, versioned, immutable после проведения, отдельный persistence. | CLOSED |
| DOC-BLK-2 | Draft Revision нельзя было редактировать (не было документа/потока). | Spec v1.2 §6/§9.3: разделены active/draft Revision; добавлен документ `ORDER_ITEM_REVISION_UPDATE`; `ORDER_ITEM_UPDATE` ограничен коммерческими полями. | CLOSED |
| DOC-BLK-3 | Query API не поддерживал list UI (не было поиска/пагинации/списков). | Spec v1.2 §15.1: добавлены `searchOrders`, списки items/revisions, пагинация (50/100, zero-based), стабильная сортировка, sort whitelist; DTO ограничены данными Order Management. | CLOSED |
| DOC-BLK-4 | Отмена approved order и active item была небезопасной (интеграционные последствия). | Spec v1.2 §8.2/§9.2/§22/§23: запрет `APPROVED→CANCELLED`, `ACTIVE→CANCELLED`, запрет изменения состава approved order; перенос в future integration. | CLOSED |
| DOC-BLK-5 | Отсутствовала document lifecycle policy (`post`/`unpost`/`close`/`delete`) и idempotency. | Spec v1.2 §13.2/§14/§16: policy по каждому типу; `unpost` = NOT SUPPORTED; `delete` только draft; `close` без изменения бизнес-состояния; processing record `DocumentId + Operation`, идемпотентный post. | CLOSED |
| DOC-BLK-6 | Constitution конфликтовала с Query API и Domain Events (широкая формулировка «изменение через публичный API»). | Constitution v1.2 принцип 28 и уточнённые ADR-003/ADR-004: изменения — бизнес-документы; чтение — Public Query API; уведомления — Domain Events; Query API/Events не обходят document-driven изменение состояния. | CLOSED |

**Transaction boundary (verified, not a blocker):** Фактический контракт Document Engine подтверждён по коду и тестам: `DefaultDocumentEngine` `@Transactional`; `DocumentProcessor.onPost` вызывается внутри транзакции проведения; `DocumentId` доступен через `context.document().id()`; Domain Events публикуются только после commit (`TransactionAfterCommitEventPublisher`); откат в `onPost` откатывает документ и не публикует событие (`eventNotEmittedOnRollback`, `rollbackAfterProcessorValidationFailureDoesNotEmitEvent`). Требуемая атомарность (processor → aggregate → processing record → posting result) гарантирована этой границей. (Обновлено в STAGE5-000-FIX2: транзакционный контракт вынесен в публичный Document Engine Specification v1.1 и публичный `TransactionalEventPublisher`; в очередь включены публичный контракт `STAGE5-017` до первого Document Processor и тесты отката `STAGE5-046`.)

All six documentation blockers are CLOSED after re-verification; transaction boundary is defined. Stage 5 is **not** blocked; `STAGE5-001` returned to `READY`. Active blocker: None.

---

## Stage 5 Documentation Gate — final corrections (STAGE5-000-FIX2)

Documentation Gate был повторно открыт для финальных исправлений (на время работ `STAGE5-001` → `PLANNED`, `STAGE5-000-FIX2` → единственная `READY`). Выявленные документационные противоречия и их устранение:

| # | Замечание | Устранение | Статус |
|---|---|---|---|
| DOC-BLK-7 | After-commit публикация опиралась на внутренний класс Document Engine (`TransactionAfterCommitEventPublisher`); Order Management импортировал бы внутреннюю реализацию. | Введён публичный контракт `TransactionalEventPublisher { void publishAfterCommit(DomainEvent); }` (Document Engine Specification v1.1 §«Публичный after-commit механизм»); OM Spec §12/§17/§21, Manifest §11, CONTEXT-MAP переведены на публичный контракт; добавлена prerequisite-задача `STAGE5-017` (контракт + Spring transaction synchronization adapter + тесты commit/rollback) до первого Document Processor; architecture test `STAGE5-047` запрещает импорт внутренних классов Document Engine. | CLOSED |
| DOC-BLK-8 | Физическая модель typed payload не была определена (риск JSON/сериализации). | OM Spec §11.5/§19: `order_document_payload` (общие metadata, ключ `document_id`) + typed-таблицы (`order_create_payload`, `order_update_payload`, `order_status_payload`, `order_item_create_payload`, `order_item_update_payload`, `order_item_status_payload`, `order_item_revision_create_payload`, `order_item_revision_update_payload`, `order_item_revision_approve_payload`) + `order_item_revision_payload_line`; связь через `document_id` (FK), optimistic lock `payload_revision`, каскадное удаление Draft, immutability после проведения, коллекции — отдельными строками, JSON/сериализация запрещены; задачи `STAGE5-016`/`STAGE5-020`/`STAGE5-043` обновлены. | CLOSED |
| DOC-BLK-9 | Idempotency описывалась как «повторный `onPost` возвращает сохранённый результат». | OM Spec §14.1/§16 и Manifest §10: публичный повторный `DocumentEngine.postDocument` проведённого документа отклоняется lifecycle validation; guard внутри processor при существующей processing record завершается как already processed (без повторного изменения/события/записи), `resultReference` внутренний, `DocumentProcessor.onPost()` возвращает `void`; задачи `STAGE5-018`/`STAGE5-045` обновлены; упоминание возврата результата удалено. | CLOSED |
| DOC-BLK-10 | Транзакционный контракт Document Engine не был зафиксирован в его спецификации; номера/версии рассинхронизированы (`STAGE5-001..045`, GUI smoke `045`, CONTEXT-MAP «v1.1»). | Document Engine Specification → v1.1 (транзакционный контракт lifecycle-операций + публичный after-commit); синхронизированы номера (`STAGE5-001..050`, GUI smoke `STAGE5-050`) в Manifest; CONTEXT-MAP «Order Management Specification v1.2»; очередь пересобрана (50 задач) с корректным порядком §8. | CLOSED |

Все замечания STAGE5-000-FIX2 — **CLOSED**. Публичный `TransactionalEventPublisher` реализуется как задача очереди `STAGE5-017` (prerequisite), а не как блокер. Stage 5 не заблокирован; `STAGE5-001` возвращён в `READY`. Active blocker: None.
