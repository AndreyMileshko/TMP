# Stage 8 Manifest — Cutting Optimization

**Stage:** 8 — Cutting Optimization
**Primary specification:** `docs/TMP/TMP_Initial_Documents/architecture/13-Cutting-Optimization/Cutting-Optimization-Specification.md` (**v2.1**)
**Governing ADR:** ADR-024 (qualified), ADR-041…ADR-047
**Status:** **NOT STARTED**
**Documentation task:** `STAGE-8-CUTTING-DOCS-000` — DONE, принято PO 2026-12-23

---

## 1. Scope

Входит:

- линейный раскрой длинномеров;
- партии целых заказов;
- карты без версионности;
- размерный складской учёт и склад деловых остатков;
- четыре стратегии, ручной редактор;
- утверждение / снятие утверждения;
- совместный запуск, обеспечение, отложенное списание, завершение партии;
- GUI, печать, PDF, Excel;
- совместимость с Production без Cutting и с PROD-CONSUMPTION.

Не входит: лист, стекло, ЧПУ, оборудование, углы распила, припуск зажима, обычная отмена запущенной партии, пилотная миграция без допуска PO.

---

## 2. Архитектурные зависимости

- Order Management Public Query + `SpecificationId` + будущий `lineNumber`;
- Warehouse Query/Commands, Demand/Transfer, ADR-036/037/038;
- Production Launch/Release/Cancellation и PROD-CONSUMPTION;
- Document Engine REQUIRED / ambient TX;
- Capability Engine registration;
- Security `PermissionId`;
- TMP UI Standard.

Production сохраняет работу без Stage 8 runtime до включения соответствующих задач.

---

## 3. Start Gate

Start Gate **не пройден**. Implementation tasks не могут стать READY до приёмки PO и Start Gate.

| Item | Requirement | Result |
|---|---|---|
| Документация PO | Cutting Spec v2.1, ADR-041…047, смежные спецификации, Integration Contract v1.1, Migration Policy | **PASS** — STAGE-8-CUTTING-DOCS-000 DONE |
| Аудит | STAGE-8-CUTTING-AUDIT принят PO | PASS |
| Решения PO | исходные решения и финальная приёмка 2026-12-23 | отражены |
| `STAGE-3.5.15` | overall IN_PROGRESS до ручной приёмки по существующим критериям | **блокирует** старт размерного складского учёта (`STAGE8-001`); не блокирует закрытие документации; полный reactor не требуется |
| STAGE7-008A | PLANNED post-launch association opaque `CuttingPlanId` | **не блокирует** Stage 8 |
| Реализация | Stage 8 NOT STARTED; Start Gate NOT PASSED | обязательно |

---

## 4. Этапы реализации

Задачи регистрируются только как `PLANNED` до Start Gate.

1. Документация и Start Gate.
2. Размерный складской учёт.
3. Склад и группы деловых остатков.
4. Публичные контракты OM.
5. Инфраструктура Cutting-модуля.
6. Партии и карты.
7. Генерация отрезков.
8. Алгоритмическое ядро.
9. Четыре стратегии.
10. Ручной редактор.
11. Утверждение и снятие утверждения.
12. Резервирование и ожидаемые остатки.
13. Совместный запуск.
14. Материальное обеспечение партии.
15. Фактическая выдача.
16. Выпуск изделий.
17. Завершение партии и материальный баланс.
18. Размерный учёт при выпуске без Cutting.
19. PROD-CONSUMPTION.
20. GUI, печать, PDF, Excel.
21. Интеграционные и архитектурные проверки.
22. Пилотная приёмка.

Детальная декомпозиция уточняется после приёмки документации. Весь Stage 8 не объединяется в одну задачу.

---

## 5. Обязательные проверки будущих implementation tasks

- unit tests локальных инвариантов;
- integration tests публичных границ и PostgreSQL;
- architecture tests module boundaries;
- `git diff --check`;
- команды конкретной задачи WORK-QUEUE.

Полный reactor — только когда задача это явно требует.

---

## 6. Критерии приёмки Stage 8

- Production работает без Cutting.
- Партии, карты, стратегии, редактор и утверждение соответствуют Spec v2.1.
- Размерный учёт не ломает `material_reference_id` и не выдумывает длины.
- Нет двойного обеспечения и двойного списания.
- Материальный баланс контрольного примера соблюдён.
- PROD-CONSUMPTION показывает факт после завершения партии.
- Права и аудит соответствуют спецификации.
- Pilot acceptance — отдельный допуск PO.

---

## 7. Exit Gate

- все обязательные задачи Stage 8 DONE;
- closure audit PASS;
- нет активных blockers Stage 8;
- документация синхронизирована;
- Stage 9 не стартует автоматически.

---

## 8. Ограничения

- не начинать реализацию до приёмки документации и Start Gate;
- не менять applied Flyway;
- не подключаться к `tmp_pilot` без отдельного допуска;
- не возвращать Revision в Production/Cutting;
- не создавать версионность карт;
- не закрывать Stage 3.5 автоматически.
