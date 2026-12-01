# Stage Manifest — Reference Data / Colors (COL track)

## Source

- TMP-SPEC-015 — `docs/TMP/TMP_Initial_Documents/architecture/Reference book/Colors/TMP-Reference-Data-Colors-Specification.md` (**v1.0 Accepted**)
- ADR-039 — Reference Data Capability Architecture (Accepted; `05-ADR/TMP-Architecture-Decisions.md` v1.24)
- `TMP-Colors-Implementation-Plan.md` (**v1.0**) — полные определения задач
- `COL-000-Architecture-Audit.md` — технический baseline (HEAD `d29a4fcdc9299758fecfb4dbc3bcee9aaedfeaa1`)
- Order Management Specification v1.12 (뿯½27.6, 뿯½28.5); Warehouse Specification v1.20 (뿯½4, 뿯½15.1.1)
- Database Specification; Security Specification; Capability Engine Specification; TMP UI Standard
- Начальные данные: `TMP_Цвета_и_сопоставления_СО7_согласовано.xlsx`

## Status

**CLOSED WITH ACCEPTED QUALIFICATIONS (2026-12-01)**

**Product Owner:** `COL STAGE — CLOSE WITH ACCEPTED QUALIFICATIONS` (переписка 2026-12-01).

**Closure audit:** `docs/development-control/stages/COL-STAGE-CLOSURE-AUDIT.md`

**Closure Git HEAD:** `696f7e0b7bb8eee1e81ddf4f8c9fa82a83c278ca`

**START GATE PASSED (COL-005, 2026-11-08)**

**Implementation: COMPLETE** — **COL-010 … COL-060B: 19/19 DONE** (COL-060B Final Review Gate **PASS** 2026-11-30). **COL-041B block:** **22/22 PASS**. **COL-050A/B DONE.**

**COL-AC (final):** **30 PASS / 3 PARTIAL / 0 PENDING** — PARTIAL **01, 02, 33** (принятые ограничения приёмки; **не** дефекты; **не** переводить в PASS). **AC-24 PASS**.

**Вне COL track:** **UI-NAV-001 DONE** (2026-12-01).

**Post-stage corrective:** ComboBox (`b8a0b495`) — PO GUI **7/7 PASS** (2026-12-01); вне матрицы COL-AC.

**Active blockers:** NONE

## Start Gate

| Item | Requirement | Result |
|---|---|---|
| Audit | COL-000 read-only audit | PASS (READY WITH CONDITIONS) |
| Business decisions | Q-01 … Q-07, Q-05-bis утверждены product owner | PASS |
| ADR | ADR-039 Accepted | PASS |
| Specification | TMP-SPEC-015 v1.0 Accepted | PASS |
| Related specs | OM Spec 뿯½28.5 / 뿯½27.6; Warehouse Spec 뿯½4 / 뿯½15.1.1 уточнены | PASS |
| Migrations | V58 / V59 свободны и зарезервированы | PASS |
| Tasks | COL-010 … COL-060B зарегистрированы в WORK-QUEUE | PASS |

## Planning domains

1. Модуль `tmp-reference-data`, Capability `reference`, схема `reference`, ArchUnit-границы (COL-010).
2. Начальные данные 860 / 245 / OFF и нормализация ключей (COL-011).
3. Права `reference.*` и выдача Security Administrator (COL-023).
4. Каталог цветов: домен, persistence, API, атомарное архивирование (COL-020A, COL-020B).
5. Соответствия СО7: домен, persistence, API, сохранение из импорта (COL-021A, COL-021B).
6. Переключатель и API разрешения для импорта (COL-022A, COL-022B).
7. JavaFX 뿯½Справочники 뿯↽ Цвета뿯½ (COL-030A, COL-030B).
8. Контракт ограничений цвета OM, координатор и окно разрешения, интеграция в импорт (COL-040A, COL-040B, COL-041A, COL-041B).
9. Регрессия Warehouse / Production (COL-050A, COL-050B).
10. Подготовка среды приёмки (Q-01) и пакетная приёмка (COL-060A, COL-060B).

## Task order

COL-010 뿯↽ COL-011 뿯↽ COL-023 뿯↽ COL-020A 뿯↽ COL-021A 뿯↽ COL-020B 뿯↽ COL-021B 뿯↽ COL-022A 뿯↽ COL-022B 뿯↽ COL-030A 뿯↽ COL-030B 뿯↽ COL-040A 뿯↽ COL-040B 뿯↽ COL-041A 뿯↽ COL-041B 뿯↽ COL-050A 뿯↽ COL-050B 뿯↽ COL-060A 뿯↽ COL-060B (19 задач).

## Explicitly out of scope

- Material Master; изменение точного сравнения цвета в Warehouse / Production; изменение production-кода Warehouse / Production.
- Изменение парсера STXT, `OrderImportValidator`, `DefaultOrderImportService`, транзакции confirm.
- Зависимость OM / Warehouse / Production от Reference Data.
- Изменение кода и физическое удаление сохранённых цветов; карточки и наименования цветов; каталог комбинаций.
- Соответствие `Без цвета 뿯↽ 00` по умолчанию; особая логика для обобщённых названий.
- Firebird / `CLRNO`; 393 / 725 аналитических строк.
- Конвертация исторических цветов; слои совместимости; ретроспективные изменения.
- Платформенный Settings framework; generic framework справочников; новые типы документов / Domain Events; новые бизнес-роли.
- Destructive-операции с БД без резервной копии и отдельного разрешения (только COL-060A).

## Exit criteria

| # | Criterion | Result |
|---|---|---|
| 1 | Reference Data владеет цветами, соответствиями и переключателем в схеме `reference` | PASS (COL-010…022B; V58/V59; pilot `reference.*`) |
| 2 | Seed 860 / 245 / OFF воспроизводим и не перезаписывает пользовательские изменения | PASS (COL-011; Testcontainers) |
| 3 | OFF-путь импорта без изменений; ON — единое окно по TMP-SPEC-015 뿯½8 | PASS (COL-040B/041B; COL-041B block 22/22; OFF regression green) |
| 4 | Соответствия из импорта — только после успешного confirm, отдельной TX, без перезаписи | PASS (COL-021B/041B; post-confirm save IT + GUI) |
| 5 | Права `reference.*` проверяются на сервере; Security Administrator имеет все четыре | PASS (COL-023; registration + ensure; enforcement at API tasks) |
| 6 | ArchUnit: нет зависимостей OM / Warehouse / Production 뿯↽ Reference Data | PASS (COL-010; full verify 2026-11-30 ArchUnit 144/144) |
| 7 | Регрессия Warehouse / Production PASS без изменений их production-кода | PASS (COL-050A/B; characterization IT; main untouched) |
| 8 | Ручная приёмка COL-AC-01 … 33 на свежем `TMP.exe` подтверждена пользователем | PASS with **PARTIAL** 01, 02, 33 (COL-060B packaged acceptance; matrix **30/3/0**) |
