# TMP Context Map

## Назначение

Файл определяет, какие документы Cursor имеет право загружать для конкретного типа задачи.
Cursor обновляет реальные пути во время CONTROL-001.

---

# Global Mandatory Documents

Загружаются не полностью, а только релевантные разделы:

| Document | Path | Status |
|---|---|---|
| TMP Constitution | `docs/TMP/TMP_Initial_Documents/architecture/00-Constitution/TMP-Constitution.md` | FOUND |
| Architecture Decisions | `docs/TMP/TMP_Initial_Documents/architecture/05-ADR/TMP-Architecture-Decisions.md` | FOUND |
| Architecture Overview | `docs/TMP/TMP_Initial_Documents/architecture/04-Architecture-Overview/TMP-004-Architecture-Overview.md` | FOUND |
| Database Specification | `docs/TMP/TMP_Initial_Documents/architecture/15-Database/Database-Specification.md` | FOUND |
| Development Guide | `docs/TMP/TMP_Initial_Documents/architecture/17-Development-Guide/Development-Guide.md` | FOUND |
| Code Quality Standards | `docs/TMP/TMP_Initial_Documents/architecture/17-Development-Guide/Code Quality Standards.md` | FOUND |
| Master Implementation Plan | `docs/TMP/TMP_Initial_Documents/architecture/17-Development-Guide/Master-Implementation-Plan.md` | FOUND |
| Cursor AI Guide | `docs/TMP/TMP_Initial_Documents/architecture/18-Cursor-AI-Guide/Cursor-AI-Guide.md` | FOUND |

---

# Stage Context

Утверждённая последовательность стадий разработки:

| Stage | Name | Primary specification | Additional context |
|---:|---|---|---|
| 0 | Foundation | Architecture Overview; Database Specification; UI/UX bootstrap rules | technology ADR; build rules |
| 1 | Platform Core | Platform Core Specification | core ADR; Architecture Overview |
| 2 | Document Engine | Document Engine Specification | Database Specification; document ADR |
| 3 | Capability Engine | Capability Engine Specification | Platform Core public API; capability ADR |
| 4 | Security | Security Specification | Database Specification; audit and permission ADR |
| 5 | Order Management | Order Management Specification (**v1.13**) | Document Engine public API; Platform Core Event API; Capability Engine; Security public API; Database Specification; Production public contracts (boundary only); ADR v1.14 (incl. ADR-028…037); Stage 5 Manifest |
| 6 | Warehouse | Warehouse Specification (**v1.24**) | Order public Query API; Production contracts; Database Specification; ADR-037; Stage 8 dimensional rules only when a Stage 8 warehouse task is active |
| 7 | Production | Production Specification (**v2.13**) | OM Public Query (`SpecificationId`); Warehouse Query + Document commands; Document Engine Spec v1.2 / ADR-036; ADR-033…037, ADR-045…047 when Stage 8 integration task is active; Stage 7 Manifest; Cutting Spec v2.2 только для Cutting Plan integration |
| 8 | Cutting Optimization | Cutting Optimization Specification (**v2.2**) | Production Spec v2.13; Warehouse Spec v1.24; OM Spec v1.13; Cutting Integration Contract v1.3; Migration Policy v1.1; ADR-041…047; Stage 8 Manifest; Stage 8 Context Rules |
| 9 | Analytics | Analytics Specification | Warehouse read-only Public API; Capability Engine registration API; Security permission API; Order Management read-only references; UI/UX report screen rules |

Нумерация папок архитектурной документации (`00-Constitution` … `14-Analytics`, `15-Database`, …) — структура документов, **не** последовательность Stage.

---

# Task-Type Context Rules

## Domain task

Read only:

- relevant Capability Specification section;
- relevant Constitution principles and ADR;
- Domain contracts in current module;
- public contracts of direct dependencies;
- related tests.

## Application task

Read only:

- specific Use Case requirements;
- Domain public API;
- ports used by the Use Case;
- transaction rule;
- related tests.

## Infrastructure task

Read only:

- relevant port/interface;
- Database Specification section;
- migration conventions;
- adapter tests.

## UI task

Read only:

- exact UI/UX screen section;
- Application API/DTO;
- navigation rules;
- related view tests.

## Integration task

Read only:

- public APIs/events of participating modules;
- scenario acceptance criteria;
- integration test infrastructure.

# Stage 4 — Security Context

Основные документы:

- `docs/TMP/TMP_Initial_Documents/architecture/09-Security/Security-Specification.md` (весь документ — небольшой);
- `docs/development-control/stages/STAGE-4-SECURITY.md`;
- "Design decisions fixed for this Stage" preamble в `WORK-QUEUE.md` перед задачами `STAGE4-001..040` (обязательна к прочтению перед любой задачей Stage 4 — фиксирует пакетную структуру `tmp-security`, выбор персистентности, размещение UI-экранов, порядок запуска и другие решения, принятые без blocker).

Разрешённый минимальный code context (публичные API только):

- `com.tmp.core.api..` (`tmp-platform-core`);
- `com.tmp.capability.api..` (`tmp-capability-engine`), включая `Capability`/`CapabilityEngine`/`CapabilityDescriptor`/`PermissionDescriptor`/`CommandDescriptor`/`NavigationContribution`/`ViewDescriptor`;
- Database Specification — только разделы: Schema per Module, Идентификаторы, Общие технические поля, Optimistic Locking, Транзакции, Flyway, Правила именования, Связи между модулями, Аудит изменений;
- Architecture Decisions — только ADR-001..003, ADR-019..022 (module boundaries; computed state not stored; immutable event history) — нет ADR, специфичного для Security/audit/транзакций;
- UI/UX Specification — только разделы: Главное окно, Навигация, Экраны, FXML, Controller, ViewModel, Сообщения пользователю, Обязательные технические экраны;
- существующий код `tmp-ui-shell`/`tmp-bootstrap-app`/`tmp-infra-db` — только файлы, перечисленные в конкретной задаче `WORK-QUEUE.md`.

Запрещается загружать полную реализацию Platform Core, Document Engine или Capability Engine без необходимости (только их публичные API и, при необходимости, конкретный внутренний файл, прямо упомянутый как precedent в задаче).

---

# Stage 5 — Order Management Context

Основные документы:

- `docs/TMP/TMP_Initial_Documents/architecture/10-Order-Management/Order-Management-Specification.md` (**v1.10**);
- `docs/development-control/stages/STAGE-5-ORDER-MANAGEMENT.md` (полный Stage Manifest);
- `docs/TMP/TMP_Initial_Documents/architecture/00-Constitution/TMP-Constitution.md` (v1.2, принцип 28);
- релевантные ADR: ADR-003, ADR-004, ADR-017, ADR-018, ADR-019, ADR-020, ADR-021, ADR-022, **ADR-028**, **ADR-029**, **ADR-030**, **ADR-031 final**, **ADR-032**, **ADR-033** (ADR document **v1.13**);
- Production Specification (**v2.6**) — **только** границы владения: item-owned Production state, `SpecificationId` reference, Production-facing contract без Order Item Revision, Public Query API / Domain Events (не для реализации Production до READY implementation task). Warehouse boundary: CURRENT Stage 7 vs TARGET Stage 3.5 (ADR-037).

Миграции Order Management (факт): latest = **V14**. `STAGE5-057` = **DONE**. `STAGE5-058` = **DONE**. Stage 5 = **DONE** (Final Closure 2026-08-06). Stage 6 = **DONE**. Stage 7 = **DONE / 100%** (Start Gate PASSED; `BLK-STAGE7-RELEASE-CONSUMPTION-ATOMICITY` RESOLVED; closure audit `STAGE7-020` PASS).



Разрешённый минимальный code context (публичные API только):

- `com.tmp.core.api..` (Platform Core, включая Event API);
- `com.tmp.capability.api..` (Capability Engine: `Capability`/`CapabilityDescriptor`/`PermissionDescriptor`/`CommandDescriptor`/`NavigationContribution`/`ViewDescriptor`);
- `com.tmp.document.api..` (Document Engine: document lifecycle, Document Processor контракт, `DocumentOperationContext`/`DocumentMetadata`/`DocumentId`, `CreateDocumentCommand`/`UpdateDocumentCommand`, публичный `TransactionalEventPublisher`, lifecycle-события);
- транзакционный контракт зафиксирован публично в Document Engine Specification (v1.2); Order Management использует только публичный API и публичный `TransactionalEventPublisher` и **не импортирует** внутренние классы Document Engine (`DefaultDocumentEngine`, `DocumentOperationContextImpl`, внутренний after-commit publisher);
- `com.tmp.security.api..` (Security: `PermissionId` формат, authorization контракт);
- Database Specification — только: Schema per Module, Идентификаторы, Общие технические поля, Optimistic Locking, Транзакции, Flyway, Правила именования, Связи между модулями, Аудит изменений;
- UI/UX Specification — только: Главное окно, Навигация, Экраны, FXML, Controller, ViewModel, Сообщения пользователю;
- существующий код `tmp-ui-shell`/`tmp-bootstrap-app`/`tmp-infra-db` — только файлы, прямо перечисленные в конкретной задаче `WORK-QUEUE.md`.

Запрещается загружать полную реализацию Production, Warehouse, Cutting Optimization и Analytics. Разрешены только их публичные контракты и Domain Events там, где это прямо требуется для границы интеграции.

## Контекст по группам задач Stage 5

| Группа задач | Обязательные документы | Разрешённые публичные API | Минимально необходимый code context | Запрещённые внутренние реализации других Capability |
|---|---|---|---|---|
| module bootstrap | Manifest §3; Database Spec (Schema per Module); root `pom.xml` конвенции | `com.tmp.*.api` как зависимости | reactor pom, новый модуль | Production/Warehouse/Cutting/Analytics |
| architecture boundaries | Manifest §3/§16; ADR-003/004/019/028 | `com.tmp.*.api` | `tmp-architecture-tests` конвенции | внутренние пакеты других Capability |
| identifiers & value objects | Spec §5 | — | собственный домен | все прочие Capability |
| domain aggregates | Spec §5/§8/§9; ADR-017/018 | — | собственный домен | persistence/UI/другие Capability |
| active/draft revision model | Spec §5.3/§6/§9.3; ADR-018 | — | собственный домен | persistence/UI |
| immutable item specification | Spec §5.4/§7; ADR-018 | — | собственный домен | persistence/UI |
| repository ports | Spec §19; Database Spec (Optimistic Locking) | — | собственный домен | конкретные adapters |
| public query API contracts | Spec §15.1; DTO-ownership | `com.tmp.order.api` собственный | Query DTO/интерфейсы | mutating операции; чужие DTO |
| query search and pagination | Spec §15.1.1/§15.1.2/§15.1.3 | `com.tmp.order.api` | search criteria, page request, sort whitelist | mutating операции; поля вне модели |
| document payload model | Spec §11; ADR-028 | `com.tmp.document.api` (`DocumentMetadata`/`DocumentId`) | typed payload Java-модель Order Management | generic JSON в Platform Core; payload другой Capability |
| document payload persistence | Spec §11.5/§19; Database Spec | `com.tmp.document.api` (`DocumentId`) | собственные payload port/adapter, физические typed-таблицы (`order_document_payload` + typed + line), схема `order_management` | payload/схемы других Capability; JSON/сериализация |
| transactional event publisher | Spec §12; Document Engine Spec v1.1; Manifest §11 | `com.tmp.document.api` (публичный `TransactionalEventPublisher`), `com.tmp.core.api` (`DomainEvent`) | публичный контракт + Spring transaction synchronization adapter + тест commit/rollback | внутренние классы Document Engine (запрещён импорт) |
| document processor lifecycle | Spec §12/§13/§14; ADR-004/028 | `com.tmp.document.api` (`DocumentProcessor`, `DocumentOperationContext`, публичный `TransactionalEventPublisher`) | собственные processors; публичный контракт (без внутренних классов Document Engine) | бизнес-логика других Capability; внутренние классы Document Engine |
| document processing idempotency | Spec §16 | `com.tmp.document.api` | processing record модель/port (`DocumentId + Operation`); guard внутри processor (`void onPost`) | processing store других Capability |
| revision draft workflow | Spec §6/§9.2/§9.3; ADR-018 | `com.tmp.document.api` | `ORDER_ITEM_REVISION_*` payload/processors/домен | — |
| application commands | Spec §15.2 | — | собственный application/домен/ports | внешний вызов mutating API |
| domain events | Spec §17; ADR-021; Platform Core Event API | `com.tmp.core.api` (Event API) | собственные события | события Production/Warehouse/Cutting |
| aggregate persistence & migrations | Spec §19; Database Spec; Flyway (current latest = V12; next = V13) | `tmp-infra-db` конвенции | adapters, `V9+` миграции для intake | хранение production/warehouse/cutting данных |
| security capabilities | Spec §18; Security `PermissionId` | `com.tmp.capability.api`, `com.tmp.security.api` | `PermissionDescriptor`/`CapabilityDescriptor` | внутренняя реализация Security |
| UI | UI/UX Spec (экраны/навигация); Manifest §14 | `com.tmp.order.api` (Query/DTO), `com.tmp.document.api` | `tmp-ui-shell` файлы из задачи | прямые мутации агрегатов из UI |
| integration & lifecycle & idempotency & rollback tests | Manifest §15; Testcontainers | публичные API участников | собственные тесты | внутренняя реализация других Capability |
| architecture tests | Manifest §16; ADR-003/004/019/028 | `com.tmp.*.api` | архитектурные правила | — |
| final verification | Manifest §17/§19/§20; `RUN-DEVELOPMENT.md` | packaged app | — | — |

## Order Intake context groups

### `stage5-order-intake-contracts`

Разрешено: конкретная задача WORK-QUEUE; соответствующий раздел Stage Manifest; релевантные разделы Order Management Specification (§5, §11, §15, §27); Order Item domain model; Specification Line domain model; DTO; document payload; Public Query API; persistence mapping; Flyway migration files (V9+); тесты этих контрактов; ADR-029/ADR-030.

Запрещено: полная загрузка Warehouse, Production, Cutting, Analytics.

### `stage5-order-intake-manual-ui`

Разрешено: Order Management JavaFX screen; Controller; ViewModel; FXML; UI tests; публичные Order Management contracts.

Запрещено: Firebird; STXT parser internals; Warehouse/Production internals; прямые repository вызовы.

### `stage5-order-import-core`

Разрешено: source-neutral import model; import application service; preview model; validation; transaction boundary; duplicate protection; integration tests; Spec §27.4–27.7/§27.10; ADR-029/030/031.

Запрещено: STXT byte parsing details; JavaFX; Firebird; direct JDBC inserts bypassing services.

### `stage5-order-import-stxt`

Разрешено: STXT parser; encoding detection; header mapping; parser tests; fixture files; source-neutral import contract.

Запрещено: Persistence; Document post; JavaFX; Firebird.

### `stage5-order-import-ui`

Разрешено: FileChooser integration; import preview screen; Controller; ViewModel; FXML; Russian messages; UI tests; public import application API.

Запрещено: Parser internals; Firebird; direct repositories.

### `stage5-order-intake-verification`

Разрешено: тесты затронутых модулей; architecture tests; package profile; PackagingSmokeIT; verification documents.

Запрещено: New features; Stage 6; agent-run manual GUI.

### `stage5-order-intake-manual-smoke`

Разрешено: manual smoke checklist; packaged launch instructions; expected UI behaviour; verification log.

Запрещено: Agent launching TMP.exe; closing Stage 5 without user; starting Stage 6.

### `stage5-imported-order-lifecycle` (STAGE5-058)

Разрешено: ADR-031 **final**; Spec §8/§9/§13/§27.6–27.10; Manifest §21–22; Order/Item/Revision ACTIVE model; import confirm landing; удаление import-metadata protection; UI read-only direct-edit для любого ACTIVE; Revision flow; Flyway V13+; focused tests из WORK-QUEUE.

Запрещено: OrderOrigin/ImportMetadata/checksum registry; Stage 6/7 code; Firebird; merge/re-import-as-update; Git by agent.

---

# Stage 7 — Production Context

Основные документы (минимальный набор):

- `docs/development-control/stages/STAGE-7-PRODUCTION.md`;
- `docs/TMP/TMP_Initial_Documents/architecture/12-Production/12-Production-Specification.md` (**v2.13**);
- релевантные ADR текущей задачи (обычно ADR-033 / ADR-034 / ADR-035 / ADR-036; не весь ADR-файл без нужды);
- Order Management Public Query contract (`SpecificationId`, ACTIVE Order/Item) — только нужные разделы Spec;
- Warehouse: Public Query API + Application/Document commands boundary — только нужные разделы Spec;
- Document Engine Specification **v1.2** transactional + ambient TX contract — для задач Release/Consumption / documents;
- Security — только при security task;
- `docs/development-control/BLOCKERS.md` — при Start Gate / atomicity. Start Gate PASSED; `BLK-STAGE7-RELEASE-CONSUMPTION-ATOMICITY` RESOLVED.

### Правила загрузки

1. Не загружать весь Warehouse / Order Management / Cutting код для каждой Production task.
2. Cutting Optimization Specification (**v2.2**) — только для задач, реально связанных с Cutting Plan integration.
3. `BLK-STAGE7-RELEASE-CONSUMPTION-ATOMICITY` = RESOLVED. Stage 7 Start Gate = PASSED.
4. Stage 7 = DONE / 100% (closure audit `STAGE7-020` PASS). `STAGE7-008A` остаётся PLANNED post-launch и не входит в 27 обязательных задач.

### `stage7-production-domain`

Разрешено: Production Spec v2.10; Stage 7 Manifest; ADR-033…037; OM Query (`getCurrentItemSpecification` / `getSpecificationById`); Warehouse Query + document command contracts; Document Engine TX contract v1.2.

Запрещено: MES; Production Order; Material Master; Cutting Plan Revision; полная загрузка Stage 5/6 implementation; Stage 8 implementation.

### `stage7-cutting-integration`

Разрешено: Cutting Optimization Spec v2.2 (нужные разделы); Production Spec §17/§17A; ADR-041…047.

Запрещено: реализация Stage 8; возврат Cutting Plan Revision; управление lifecycle Cutting Plan из Production.

### `stage7-audit-history`

Разрешено: Production Spec §22; ADR-021; Production-owned history store; platform primitives при сохранении Production ownership.

Запрещено: Security Audit as Production business history owner; Analytics capability; cross-capability hidden storage.

### `stage7-public-query-api`

Разрешено: Production Spec §18; Security `production.order.view`; Production read DTOs/application services; related tests.

Запрещено: mutating Public API; persistence exposure; internal Warehouse/OM/Cutting implementation access.

---

# Reference Data / Colors Context (COL track)

Основные документы (минимальный набор):

- `docs/development-control/stages/STAGE-COL-REFERENCE-DATA-COLORS.md`;
- `docs/TMP/TMP_Initial_Documents/architecture/Reference book/Colors/TMP-Reference-Data-Colors-Specification.md` (TMP-SPEC-015 **v1.0**) — разделы, указанные в задаче;
- `docs/TMP/TMP_Initial_Documents/architecture/Reference book/Colors/TMP-Colors-Implementation-Plan.md` (**v1.0**) — §4 и раздел текущей задачи в §5;
- ADR-039 (только этот ADR; при необходимости ADR-032 §4, ADR-038 п.6);
- `COL-000-Architecture-Audit.md` — только разделы со ссылками на код текущей задачи (файл в кодировке UTF-16LE);
- Database Specification — только §3–§5, §10, §11 (задачи схемы / persistence);
- Security Specification — только для COL-023 и проверок прав;
- TMP UI Standard — только разделы, перечисленные в UI-задаче.

### Правила загрузки

1. Код Order Management — только `com.tmp.order.api.imports` и файлы, прямо перечисленные в задаче (COL-040A / COL-040B / COL-041B).
2. Код Warehouse / Production — только тесты и публичные контракты в COL-050A / COL-050B.
3. Не загружать полную реализацию Document Engine, Security, Warehouse, Production.

---

# Stage 8 — Cutting Optimization Context

Основные документы (минимальный набор):

- `docs/development-control/stages/STAGE-8-CUTTING-OPTIMIZATION.md`;
- `docs/development-control/stages/STAGE-8-CUTTING-CONTEXT-RULES.md`;
- `docs/TMP/TMP_Initial_Documents/architecture/13-Cutting-Optimization/Cutting-Optimization-Specification.md` (**v2.2**);
- `Cutting-Integration-Contract.md`;
- `Cutting-Dimensional-Accounting-Migration-Policy.md` — только для складских/миграционных задач;
- релевантные ADR-041…ADR-047.

Правила загрузки:

1. Не загружать полные реализации Warehouse, Production, OM и UI.
2. Start Gate PASSED (PO 2026-12-28). STAGE8-000 = DONE. Stage 8 implementation = NOT STARTED до фактического начала первой задачи.
3. STAGE8-001A = READY и не начинается без отдельной команды PO. Остальные implementation tasks остаются PLANNED.
4. Для implementation-задачи загружать контекст конкретной подзадачи WORK-QUEUE, не все STAGE8-*.
5. Одновременно не более одной implementation-задачи.

---

# Stage 9 — Analytics Context

Основные документы:

- `docs/TMP/TMP_Initial_Documents/architecture/14-Analytics/Analytics-Specification.md`;
- `docs/development-control/stages/STAGE-9-ANALYTICS.md`.

Основные зависимости:

- Warehouse read-only Public API;
- Capability Engine Public API;
- Security Public API;
- read-only ссылки Order Management;
- UI/UX Specification.

Cursor должен загружать только разделы и публичные контракты, необходимые для текущей задачи.

Запрещается загружать полную реализацию Warehouse, Production, Order Management или Cutting Optimization.

Подробные правила контекста Stage 9 определены в:

```text
docs/development-control/stages/STAGE-9-ANALYTICS.md