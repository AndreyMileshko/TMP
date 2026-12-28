# Stage 8 Cutting Optimization Context Rules

**Stage:** 8 — Cutting Optimization
**Purpose:** Минимальный контекст задач Stage 8 без загрузки всего репозитория
**Status:** Start Gate PASSED; STAGE8-000 DONE; STAGE8-001A READY; implementation NOT STARTED

---

## 1. Общие правила контекста

- Загружать только контекст конкретной задачи WORK-QUEUE.
- Не загружать полностью все смежные модули.
- Использовать Public API и релевантные разделы спецификаций.
- Продолжать разработку в новом чате на основании `STATUS.md`, `WORK-QUEUE.md`, `CONTEXT-MAP.md` и Manifest.
- Не начинать следующую задачу без необходимых prerequisites и приёмки.
- Не перегружать alwaysApply-правила большими спецификациями.
- Запрещено читать весь репозиторий целиком.

---

## 2. Обязательные документы Stage 8

Читать только нужные разделы:

- Cutting Optimization Specification v2.2;
- Cutting Integration Contract;
- Cutting Dimensional Accounting Migration Policy — для складских/миграционных задач;
- Stage 8 Manifest;
- ADR-041…ADR-047 и ADR-024/033/036 по задаче;
- Warehouse Specification v1.24 §8, §16, §16A — для складских задач;
- Production Specification §15.4, §17, §17A, §17B, §21 — для производственных задач;
- Order Management Specification §5.4, §15.1 — для контракта отрезков;
- Database Specification приложение Д — для persistence;
- Security Specification — права Cutting/Production batch;
- TMP UI Standard §39C — для UI.

---

## 3. Разрешённый code context

- публичные API: `com.tmp.order.api`, `com.tmp.warehouse.api`, `com.tmp.production.api`, будущий `com.tmp.cutting.api`;
- файлы, прямо перечисленные в задаче;
- architecture tests conventions.

Запрещено без прямой необходимости:

- полная реализация Warehouse / Production / OM / UI;
- внутренние пакеты чужих Capability;
- `tmp_pilot`;
- задачи будущих этапов Stage 8.

---

## 4. Интеграционные границы

- Cutting не читает чужие таблицы.
- Warehouse не знает алгоритмов раскроя.
- Production не управляет lifecycle карт.
- Domain Events не являются командами.
- Изменения состояния — документы/команды владельца в согласованной TX.

---

## 5. Правила выполнения

- Start Gate PASSED. STAGE8-001A = READY и не начинается без отдельной команды PO. Остальные implementation tasks остаются PLANNED.
- Одна задача — один измеримый результат.
- Исполняемая единица — подзадача WORK-QUEUE (`STAGE8-001A` …). Родительские `STAGE8-001`…`012` — контейнеры.
- Одновременно выполняется не более одной implementation-задачи. Параллельные треки без разрешения PO запрещены.
- После DONE следующая задача берётся только если она READY.
- `STAGE8-FINAL` не закрывается, пока все обязательные implementation-задачи не DONE и не приняты PO.
- Stage 8 implementation не начинается из документационного чата.
- Новый агентский чат восстанавливает контекст из STATUS, WORK-QUEUE текущей подзадачи, Manifest, этих правил, IMPLEMENTATION-LOG и VERIFICATION-LOG.

---

## 6. Матрица контекста по этапам

| Этап | Документы | Код |
|---|---|---|
| размерный склад | Warehouse §16A; Migration Policy; ADR-043 | `tmp-warehouse` public + persistence задачи |
| деловые остатки | Warehouse §16A.4–16A.5; ADR-044 | `tmp-warehouse` |
| модуль Cutting | Manifest; Capability registration | новый `tmp-cutting` только после Start Gate |
| партии/карты/алгоритмы | Cutting Spec §4–§10 | `tmp-cutting` domain; без JavaFX в ядре |
| утверждение/резерв | Integration Contract §2; ADR-044 | Cutting + Warehouse public commands |
| запуск/выпуск/завершение | Production §17A; ADR-045…047 | `tmp-production` + public contracts |
| GUI/export | UI Standard §39C; Cutting Spec §17–§18 | `tmp-ui-shell` cutting screens |
| Start Gate / план | Manifest §3; WORK-QUEUE STAGE8-000 | нет кода |
| OM lineNumber | OM §5.4 / §15.1; `SpecificationLineDto` | `tmp-order-management` api + callers Production |
| алгоритм | Cutting Spec §6–§7, §13.1 | `tmp-cutting` domain only; без JavaFX/JDBC |
| завершение партии | Production §17A/§17B; ADR-046/047; Contract §3.2 | `tmp-production` + Warehouse commands |
