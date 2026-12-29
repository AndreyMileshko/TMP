## STAGE8-001G — lockAssignedSettings + Adjustment race — DONE — 2026-12-29

**Status:** DONE — полнота `lockMaterialReference` на количественных путях; STAGE8-001H READY
**Module:** `tmp-warehouse`

`lockAssignedSettings` в mutation/relocation всегда вызывает `lockMaterialReference` (раньше только при уже назначенном BAR_LENGTH — обход для положительного Adjustment). Тесты: `positiveAdjustmentConcurrentWithInitialAssignAndActivationKeepsInvariant`, receipt-сценарий через `contendThenRace` (CountDownLatch, без `Thread.sleep`).

---

## STAGE8-001G — lockMaterialReference (legacy receipt vs assign) — DONE — 2026-12-29

**Status:** DONE — гонка без строки `accounting_settings` закрыта; STAGE8-001G остаётся DONE
**Module:** `tmp-warehouse`

До исправления `lockAccountingSettings` не блокировал при отсутствии строки настроек: количественный приход и параллельное назначение + активация могли дать активированный `BAR_LENGTH` с неподтверждённым остатком. Добавлен `lockMaterialReference` (`material_references` FOR UPDATE). Тест: `legacyQuantitativeReceiptConcurrentWithInitialAssignAndActivationKeepsInvariant`.

---

## STAGE8-001G — защита от двойного частичного подтверждения — DONE — 2026-12-29

**Status:** DONE — PO-точечная проверка PASS; STAGE8-001G остаётся DONE; STAGE8-001H не начиналась
**HEAD:** `7f65d955ad6be0e55d346e27fd8cbf55a8623023` (commit/push не выполнялись)
**Module:** `tmp-warehouse`
**tmp_pilot:** не изменялся
**Full reactor:** не запускался

Обнаружен дефект: повтор команды подтверждения с тем же `expectedQuantity` (метраж позиции не меняется) сливал группы хлыстов повторно. Исправление без новой миграции: параметр `expectedStockPositionVersion` в `confirmComposition` / `confirmDimensionalComposition`; поле `stockPositionVersion` в `StockPositionDimensionalView`; после подтверждения — optimistic bump `stock_positions.version` через существующий `updateQuantity`. Тесты: `WarehouseDimensionalConfirmationDoubleSubmitIT` (stale snapshot, parallel stale snapshot, version bump without quantity change).

---

## STAGE8-001G — финальная верификация и условная приёмка — DONE — 2026-12-28

**Status:** DONE — дополнительные проверки PO PASS; STAGE8-001H READY, не начиналась
**HEAD:** `7f65d955ad6be0e55d346e27fd8cbf55a8623023` (commit/push не выполнялись)
**Module:** `tmp-warehouse`
**tmp_pilot:** не изменялся
**Full reactor:** не запускался
**CP-1 audit:** не начинался

Закрыты гонки активации `BAR_LENGTH` на `material_reference_id`: Receipt после блокировки настроек повторно читает признак активации; подтверждение состава блокирует настройки, затем позицию; создание/изменение/continuation передачи и send блокируют строку настроек материала. Смена активированного `BAR_LENGTH` на `METER_ONLY`/`PIECE` отклоняется без деактивации. Команда подтверждения принимает дополнительные группы и суммирует их с уже подтверждённым составом.

---

## STAGE8-001G — подтверждение состава и активация BAR_LENGTH — VERIFYING — 2026-12-28

**Status:** VERIFYING — реализация завершена, DONE не выставлен, ожидание приёмки PO
**HEAD:** `7f65d955ad6be0e55d346e27fd8cbf55a8623023` (commit/push не выполнялись)
**Module:** `tmp-warehouse`
**Blockers:** `BLK-STAGE8-001G-PARTIAL-CONFIRM-ACTIVATION` RESOLVED; `BLK-STAGE8-001G-MATERIAL-SETTINGS-PERMISSION` RESOLVED
**Permission:** `warehouse.material-settings.update`; каталог Warehouse = 17; существующие 16 идентификаторов сохранены
**STAGE8-001H:** PLANNED — не начиналась
**tmp_pilot:** не изменялся
**Full reactor:** не запускался

Реализованы предложение состава, полное и частичное подтверждение `PARTIALLY_CONFIRMED`, отдельный признак активации `BAR_LENGTH`, guards C1…C5, аудит подтверждения и активации без фиктивных складских движений, V65 без backfill. Проверка прав выполняется в backend до изменения состояния. Новое право не выдаётся кладовщикам, мастерам производства и пользователям инвентаризации; Security Administrator получает его существующим bootstrap полного каталога Warehouse.

---

## STAGE8-001G — решение Question Gate C6 — BLOCKED — 2026-12-28

**Status:** BLOCKED — C6 permission gap; production code не изменялся
**HEAD:** `7f65d955ad6be0e55d346e27fd8cbf55a8623023`
**Resolved previous blocker:** `BLK-STAGE8-001G-PARTIAL-CONFIRM-ACTIVATION`
**Open blocker:** `BLK-STAGE8-001G-MATERIAL-SETTINGS-PERMISSION`

PO согласовал A1, B1 и C1…C7. Проверка C6 показала: Warehouse имеет 16 прав; отдельного права управления настройками материалов нет. Назначение и активация не могут быть привязаны к существующему PermissionId без решения PO. Документация и код не обновлялись до выбора права.

**STAGE8-001H:** PLANNED — не начиналась.
**Commit / push:** не выполнялись.
**tmp_pilot:** не изменялся.

---

## STAGE8-001G — подтверждение состава и активация BAR_LENGTH — BLOCKED — 2026-12-28

**Status:** BLOCKED — Question Gate; production code не изменялся
**HEAD:** `7f65d955ad6be0e55d346e27fd8cbf55a8623023`
**Module:** `tmp-warehouse`
**Blocker:** `BLK-STAGE8-001G-PARTIAL-CONFIRM-ACTIVATION`

### Аудит

- Назначение способа учёта хранится в `material_reference_accounting_settings`; отдельного признака активации нет.
- Назначенный `BAR_LENGTH` уже переключает Receipt на обязательный состав и блокирует приход на `LENGTH_UNKNOWN` / неподтверждённый положительный остаток.
- Move/Consumption/Adjustment для назначенного `BAR_LENGTH` без подтверждённого состава пока сохраняют количественный путь.
- Состав позиции взаимоисключающий: `LENGTH_UNKNOWN` без групп либо `CONFIRMED` с полным совпадением метража.
- Частичное подтверждение 29,5 м → 18 м подтверждено + 11,5 м неизвестно текущей моделью не представимо без изменения инвариантов 001B–001F.

### Question Gate

Документация требует частичное подтверждение и активацию после назначения/подтверждения, но не задаёт хранение смешанного состава, семантику Query API и guards активации. Реализация остановлена до решения PO.

**STAGE8-001H:** PLANNED — не начиналась.
**Commit / push:** не выполнялись.
**tmp_pilot:** не изменялся.

---

## STAGE8-001F — Consumption, Adjustment, History dimensional fact — DONE — 2026-12-28

**Status:** DONE — условная приёмка PO после финальной верификации (History scope, V63→V64, Production IT)  
**HEAD начала:** `ac60ba010a7e657f68ae105b30861f754cd738fe`  
**Module:** `tmp-warehouse`  
**Flyway:** `V64__warehouse_operation_dimensional_composition.sql`

### Реализовано

- `WarehouseDimensionalStockMutationService`: планирование и финализация Consumption/Adjustment для назначенного `BAR_LENGTH` с подтверждённым составом; количественный контур для legacy / без записи / `LENGTH_UNKNOWN`.
- `WarehouseConsumptionService` / `WarehouseAdjustmentService`: одна транзакция с `WarehouseOperationEngine`; подтверждённое списание и корректировка уменьшают/увеличивают группы `lengthMm × barCount`; производный метраж согласован с `stock_positions.quantity`.
- Immutable факт операции: `warehouse_operation_dimensional_compositions` + `warehouse_operation_bar_groups` (V64); репозиторий `WarehouseOperationDimensionalFactRepository`.
- Public API: обратно совместимое поле `confirmedBarGroups` в `ConsumptionCommand`, `ConsumptionRequest`, `AdjustmentRequest`, `ExecuteOperationCommand` (consumption/adjustment).
- Блокировка обхода: количественное списание подтверждённого `BAR_LENGTH` без состава отклоняется; замена длины при том же метраже отклоняется через `subtractConfirmed`.
- History: `warehouse_movements.operation_id` (V60) сохранён; количественная дельта согласована с фактом операции; GUI History не менялся.
- Отдельный механизм корректировки размерного состава **не** создавался: расширен штатный **ADJUSTMENT** (`AdjustmentRequest` / `WarehouseAdjustmentService`) группами `длина × хлысты`; тип операции, права, обязательный comment без изменений; GUI не менялся.
- Замена набора длин при том же метраже — двумя последовательными штатными корректировками (−группы, затем +группы); единой операции «перекомпоновки» при `quantityDelta = 0` нет (PO 2026-12-28).

### Финальная верификация PO (2026-12-28)

- **History Read Model:** размерный факт операции в V64 (`warehouse_operation_dimensional_compositions` / `bar_groups`); `listHistory` / `WarehouseHistoryEntryView` группы **не** возвращают — вне scope 001F (количественная дельта и `operation_id` без изменений; projection групп — последующая задача при необходимости PO).
- **V63→V64:** `OperationDimensionalCompositionV63ToV64MigrationIT` на непустой БД — PASS; backfill исторических фактов отсутствует.
- **Production:** `ReleaseProductsPostgresIT` + `ListConsumedMaterialsPostgresIT` после `tmp-warehouse install` — **16** тестов, Flyway **v64**.
- **Транзакции:** rollback composition — `WarehouseBarLengthReceiptIntegrationTest.rollbackWhenCompositionPersistenceFailsLeavesQuantityUnchanged`, `WarehouseBarLengthMoveTransferIntegrationTest.rollbackWhenCompositionPersistenceFails`; конкурентность состава — `concurrentReceiptsDoNotLoseQuantityOrBarGroups`, `concurrentMoveOfSameGroupAndRepeatCompletedOperation`; повторное проведение Consumption — `repeatedExecutionOfCompletedConsumptionDoesNotChangeStockOrComposition`.

**STAGE8-001G:** READY — не начиналась.  
**Commit / push:** не выполнялись.

---

## STAGE8-001E — перемещение, передача и частичные операции BAR_LENGTH — DONE — 2026-12-28

**Status:** DONE — условная приёмка PO после финальной точечной верификации (частичная отправка, изоляция передач в общем IN_TRANSIT, CONFIRMED / LENGTH_UNKNOWN / без записи состава).
**HEAD начала:** `ac60ba010a7e657f68ae105b30861f754cd738fe`
**Module:** `tmp-warehouse`
**Flyway:** `V63__warehouse_transfer_dimensional_composition.sql`

### Реализовано

- Внутреннее перемещение подтверждённого `BAR_LENGTH` переносит группы `lengthMm × barCount`. Количественный MOVE без состава для подтверждённого остатка отклоняется.
- Межскладская передача сохраняет состав через существующий lifecycle: send → `IN_TRANSIT`, receive → склад-получатель, partial receive / reject / return без новых статусов и без нового документа.
- Изоляция конкретной передачи: оставшийся состав хранится по `send_operation_id`, потому что `IN_TRANSIT` остаётся общей позицией склада/ячейки/материала.
- `LENGTH_UNKNOWN` перемещается как метраж с сохранением неизвестного состава. `BAR_LENGTH` без записи состава остаётся количественным контуром STAGE8-001B. Подтверждённый и неизвестный состав не смешиваются.
- Legacy / `METER_ONLY` / `PIECE` / материалы без назначения сохраняют количественные Move/Transfer. `BAR_LENGTH` автоматически не активируется. Новые `material_reference_id` для длин не создаются.
- Public API расширен необязательным `confirmedBarGroups` на MOVE, send и receive. Количественные команды сохранены.
- Складские операции, движения, количественные остатки и размерный состав изменяются в одной транзакции. `warehouse_movements.operation_id` (V60) сохранён.
- Consumption, Adjustment, GUI, Excel, Cutting, резервирование и Production lifecycle не изменялись.

**STAGE8-001A–001D:** DONE.
**Доп. IT (PO финальная верификация):** `sequentialShortfallSendPreservesCompositionPerShipment`, `twoTransfersInSharedInTransitIsolateLengthsThroughPartialLifecycle`, `confirmedSendIntoLengthUnknownInTransitOnSameCellIsRejected`, `quantitativeSendWithoutGroupsCannotBypassConfirmedCompositionOnSharedCell`, `unrecordedBarLengthSendDoesNotExposeConfirmedOutstandingForQuantitativeReceive` в `WarehouseBarLengthMoveTransferIntegrationTest` (**22** метода в классе).
**STAGE8-001F:** READY — не начиналась.
**Commit / push:** не выполнялись.

---

## STAGE8-001D — поступление BAR_LENGTH — DONE — 2026-12-28

**Status:** DONE — принято PO после точечной верификации путей Receipt
**HEAD начала:** `ac60ba010a7e657f68ae105b30861f754cd738fe`
**Module:** `tmp-warehouse`
**Flyway:** без новой миграции; использованы V61 и V62

### Реализовано

- Receipt для назначенного `BAR_LENGTH` принимает подтверждённые группы `длина_мм × целое количество хлыстов`.
- Метраж производен через `StockPositionDimensionalComposition`: `sum(length_mm × bar_count) / 1000`. Независимо введённый метраж при наличии состава должен совпасть с производным, иначе операция отклоняется до проведения.
- Одинаковые длины объединяются; новые длины добавляются отдельными группами. `material_reference_id` не меняется.
- `LENGTH_UNKNOWN` и положительный остаток без подтверждённого состава отклоняют поступление. Частично подтверждённая модель не создавалась.
- Legacy / `METER_ONLY` / `PIECE` / материалы без назначения сохраняют количественный Receipt. Состав для материала без `BAR_LENGTH` не игнорируется — операция отклоняется. Receipt не активирует способ учёта.
- Количественный контракт `ReceiptCommand` / `ExecuteOperationCommand.receipt(...)` сохранён; добавлено обратно совместимое поле `confirmedBarGroups`.
- Предложение состава по единственной стандартной длине не проводит Receipt. Неоднозначный импорт не выдумывает число хлыстов. GUI и формат 1С не менялись.
- Одна транзакция: проверка материала и состава → операция/движение/остаток → сохранение состава. Конкурентная запись защищена optimistic lock складской позиции.

**STAGE8-001A–001C:** DONE.
**STAGE8-001E:** DONE — см. запись STAGE8-001E.
**Commit / push:** не выполнялись.

---

## STAGE8-001C — Warehouse Public Query размерных данных — DONE — 2026-12-28

**Status:** DONE — принято PO (финальная верификация 2026-12-28)
**HEAD:** `ac60ba010a7e657f68ae105b30861f754cd738fe`
**Module:** `tmp-warehouse` (+ compile-only тесты `tmp-production`)

Публичные read-only DTO и методы `WarehouseQueryApi` / `WarehouseReferenceQueryApi`; `WarehouseDimensionalStockQueryService`; семантика legacy / `LENGTH_UNKNOWN` / `CONFIRMED`; без изменений availability и складских команд. Детали — `VERIFICATION-LOG` 2026-12-28 STAGE8-001C.

---

## STAGE8-001B — размерный состав и LENGTH_UNKNOWN — DONE — 2026-12-28

**Status:** DONE — принято PO после финальной проверки точности отдельного хлыста
**HEAD начала:** `ac60ba010a7e657f68ae105b30861f754cd738fe`
**Module:** `tmp-warehouse`
**Flyway:** `V62__warehouse_stock_position_dimensional_composition.sql`

### Реализовано

- Домен `StockPositionDimensionalComposition`: подтверждённый состав `длина × целое количество`, агрегация одинаковых длин, производный метраж `sum(length_mm × bar_count) / 1000`, состояние `LENGTH_UNKNOWN`.
- Persistence: `warehouse.stock_position_dimensional_compositions` + `warehouse.stock_position_bar_groups`; внутренний репозиторий; без Public Query (это STAGE8-001C).
- `stock_positions.quantity` не пересчитывается и не меняется миграцией. Подтверждённый состав проверяется на точное совпадение с текущим количеством.
- Нет backfill, нет автоназначения `LENGTH_UNKNOWN` по ЕИ «м.», нет активации `BAR_LENGTH`. Отсутствие строки состава = legacy количественный учёт, не подтверждённый пустой состав.
- Складские операции Receipt/Move/Transfer/Adjustment/Consumption не изменялись.

### Точность

- `length_mm` NUMERIC(19,6); метраж NUMERIC(19,6); `BigDecimal`; без `double`/`float`.
- Непредставимый в складской точности производный метраж отклоняется без скрытого округления.
- При создании подтверждённого состава проверяется точная представимость метража **каждого отдельного хлыста**, не только суммы группы. Контрольный пример `6000,0005 мм × 2 = 12,000001 м` отклоняется, потому что один хлыст `6,0000005 м` непредставим в `NUMERIC(19,6)`.
- Числовая политика V61 не менялась.

### Интерпретация миграции

Существующие остатки сохраняют метраж. Физический состав не выдумывается. `LENGTH_UNKNOWN` моделируется и может быть сохранён явно; массовый backfill на все позиции не выполняется, потому что способ учёта назначается вручную и материалы без назначения продолжают текущий количественный учёт.

**STAGE8-001A:** DONE.
**STAGE8-001C:** READY — не начинать без команды PO.
**Commit / push:** не выполнялись.

---

## STAGE8-001A — способы учёта и стандартные длины — DONE — 2026-12-28

**Status:** DONE — принято PO (контрольный коммит `ac60ba010a7e657f68ae105b30861f754cd738fe`; доп. верификация Production IT + Stage7ProductionArchitectureTest PASS)
**HEAD начала:** `e893586f823f7c7109fe21b80889a946454fdce0`
**Control commit:** `ac60ba010a7e657f68ae105b30861f754cd738fe`
**Module:** `tmp-warehouse`
**Flyway:** `V61__warehouse_material_accounting_and_standard_lengths.sql`

### Реализовано

- Таблицы `warehouse.material_reference_accounting_settings` (ручное назначение `BAR_LENGTH` / `METER_ONLY` / `PIECE`; отсутствие строки = legacy количественный учёт) и `warehouse.material_reference_standard_lengths` (`length_mm` NUMERIC(19,6), уникальность пары material+length).
- Домен: `WarehouseStockAccountingMethod`, `BarLengthMm`; репозиторий `MaterialReferenceDimensionalSettingsRepository` + JDBC.
- Чтение через `WarehouseReferenceQueryApi.getMaterialDimensionalCatalog` / `MaterialDimensionalCatalogView` (без mutating API, без изменения Receipt/Move/Consumption).
- Без backfill, без изменения `material_references.size`, без таблиц размерного состава остатков.

### Смежные правки (compile-only)

- Конструктор `DefaultWarehouseReferenceQueryApi` в тестах Production/Warehouse (передача JDBC dimensional repo).

### Точность для последующих задач (PO 2026-12-28)

- `length_mm` и складской метраж хранятся как **NUMERIC(19,6)** (Database Spec Д.5; Warehouse Spec §16A.2).
- В STAGE8-001B+ при введении фактического размерного состава: производный метраж `sum(length_mm × qty) / 1000` должен согласовываться с количественным остатком **без скрытой потери**; точность V61 не менять произвольно.

**STAGE8-001B:** READY (не начинать без команды PO).
**Commit / push (доп. верификация):** не выполнялись.

---

## STAGE8-000 — окончательная приёмка Start Gate — DONE — 2026-12-28

**Status:** DONE — Start Gate принят PO
**HEAD / control commit:** `819d1f98b40cd0f39908e7af8480e81cc76825bd`
**Stage 8 Start Gate:** PASSED
**Stage 8 implementation:** NOT STARTED
**STAGE8-001A:** READY — не начинать без отдельной команды PO
**Остальные implementation-задачи / STAGE8-FINAL:** PLANNED
**IN_PROGRESS:** none

### Решение PO

Все обязательные условия готовности выполнены. PO принимает Start Gate.

### Точечная синхронизация ссылок

- Production Specification **v2.13**: §17 ссылается на Cutting Specification v2.2; бизнес-правила не менялись.
- Cutting Integration Contract **v1.3**: ссылка на Cutting Specification v2.2 и Production Specification v2.13.
- Architecture Decisions **v1.27**: статус ADR-041…ADR-047 — пакет DOCS-000 принят PO 2026-12-23. Решения ADR не изменялись. Формулировка «ожидает приёмки» была устаревшим текущим статусом, не исторической записью changelog.
- ADR-041 related document по-прежнему указывает Cutting Spec v2.0 как историческую ссылку на момент принятия ADR; текст решения не переписывался.

### Verification strategy STAGE8-001A

Целевые unit-тесты модели; целевые migration/persistence IT; необходимые регрессии Warehouse; релевантные architecture tests. При необходимости `-am install -DskipTests`. Неизбирательный `-am test` не используется. Полный reactor DEFERRED. Тесты при закрытии Start Gate не запускались.

**Commit / push:** не выполнялись
**Next:** отдельная команда PO на начало STAGE8-001A.

---

## STAGE8-000 — Start Gate Cutting Optimization — VERIFYING — 2026-12-28

**Status:** VERIFYING — проверки Start Gate выполнены агентом; ожидает окончательной приёмки PO
**HEAD / control commit:** `819d1f98b40cd0f39908e7af8480e81cc76825bd`
**Branch:** `master`; working tree clean
**Scope:** documentation / development-control only
**Stage 8 implementation:** NOT STARTED
**Start Gate:** NOT PASSED
**STAGE8-001A / остальные implementation / STAGE8-FINAL:** PLANNED
**READY / IN_PROGRESS:** none

### Результат проверки

- Git HEAD совпадает с контрольным коммитом; чужих незакоммиченных изменений нет.
- Документационный комплект на месте: Cutting v2.2, Contract v1.2, Migration Policy v1.1, Warehouse v1.24, Production v2.12, OM v1.13, Database v1.3, Security v2.1, ADR v1.26.
- Prerequisites DONE: STAGE-3.5.15 75/75; DEFECT-WH-UI-UOM-BOUNDARY; DEFECT-WH-HISTORY-CONSUMPTION-DELTA; PILOT-RESET-001; DOCS-000; PLAN-000.
- Активных блокеров нет. Отложенные работы не считаются блокерами Start Gate.
- Граф: 55 исполняемых задач; уникальные ID; без циклов; `STAGE8-FINAL` не является предком `STAGE8-012D`; закрытие FINAL требует DONE всех обязательных implementation-задач.
- Инструменты: Java 21.0.11, Maven 3.9.9 (`.tools`), Docker 29.6.1, Git 2.50.1. Сборка, тесты, reactor и контейнеры не запускались.
- Flyway latest по исходникам = V60. Повторное подключение к `tmp_pilot` не выполнялось.
- Устаревшие номерные ссылки (Production §17 → Cutting v2.0; Contract → Cutting v2.1; ADR-041/043 формулировки приёмки пакета) не меняют принятые бизнес-правила и не оформлены как blocker.
- STAGE8-001A подготовлена как пакет запуска; статус остаётся PLANNED. Точные физические имена таблиц Database Spec оставляет задачам реализации.

**Commit / push:** не выполнялись
**Next:** окончательная приёмка Start Gate PO. Реализацию не начинать.

---

## STAGE-8-CUTTING-PLAN-000 — финальная корректировка и закрытие плана — DONE — 2026-12-28

**Status:** DONE — детальный план принят PO
**HEAD baseline:** `9a9e87881eef976f706bc3e5c1e7d92a02251284`
**Scope:** documentation / development-control only
**Stage 8 implementation:** NOT STARTED
**Start Gate:** NOT PASSED
**STAGE8-000 / implementation / STAGE8-FINAL:** PLANNED
**READY / IN_PROGRESS:** none

### Решения PO

1. Способ учёта назначается вручную; автоопределение только по ЕИ запрещено; Warehouse Spec **v1.24**; Migration Policy **v1.1**.
2. PDF-библиотека не утверждена; анализ — в STAGE8-012B; PDFBox — кандидат.
3. Собственное ядро в `tmp-cutting` без сторонних solver-зависимостей; Cutting Spec **v2.2**.
4. Полный reactor DEFERRED, не условие Start Gate, не PASS.

### Граф

- 55 исполняемых задач; идентификаторы уникальны; циклов нет.
- В цепочку `STAGE8-FINAL` добавлены обоснованные зависимости: `011B` → `010D`; `012C` → `002E`, `010B`, `010E`.
- `STAGE8-FINAL` не закрывается, пока все обязательные implementation-задачи не DONE и не приняты PO.
- Реализация последовательная: не более одной implementation-задачи одновременно.

**Commit / push:** не выполнялись
**Next:** ожидание указаний PO. Start Gate не проходить.

---

## STAGE-8-CUTTING-PLAN-000 — детальная декомпозиция Stage 8 — VERIFYING — 2026-12-28

**Status:** VERIFYING — детальный план подготовлен; ожидает приёмки PO
**HEAD / control commit:** `9a9e87881eef976f706bc3e5c1e7d92a02251284`
**Scope:** documentation / development-control only
**Stage 8 implementation:** NOT STARTED
**Start Gate:** NOT PASSED
**READY implementation tasks:** none

### Результат планирования

- Родительские STAGE8-001…012 сохранены как контейнеры.
- Исполняемые подзадачи: 55 (`STAGE8-001A`…`STAGE8-012D` + `STAGE8-FINAL`).
- Служебные: `STAGE8-000` Start Gate (PLANNED); `STAGE-8-CUTTING-PLAN-000` (VERIFYING).
- Контрольные точки CP-0…CP-9 зафиксированы в Stage 8 Manifest.
- Код, Maven, SQL, тесты, БД, `tmp_pilot` не изменялись.
- Commit/push не выполнялись.

### Вопросы PO (не блокеры плана)

1. Правило назначения способа учёта существующим материалам.
2. PDF-зависимость для печати/PDF.
3. Внешний алгоритмический фреймворк — план предполагает in-module ядро без новой зависимости.
4. Нужен ли full reactor как условие Start Gate (текущее решение: DEFERRED).

**Next:** приёмка плана PO. Start Gate не проходить. Реализацию не начинать.

---

## STAGE-3.5.15 — окончательная ручная GUI-приёмка PO — DONE — 2026-12-28

**Status:** **DONE** — PO **75/75 PASS** (блоки A–H); приёмка **PO в GUI** на `tmp_pilot` V60 (не агентом)
**Документ:** `docs/development-control/STAGE-3.5.15-MANUAL-ACCEPTANCE-CHECKLIST.md`
**Связанные задачи:** PILOT-RESET-001 **DONE**; DEFECT-WH-HISTORY-CONSUMPTION-DELTA **DONE** (ручное подтверждение History в блоке G); DEFECT-WH-UI-UOM-BOUNDARY **DONE**
**STAGE8-001:** зависимость приёмки 3.5.15 **выполнена**; Stage 8 **NOT STARTED**; Start Gate **NOT PASSED**; STAGE8-001…012 **PLANNED**
**Отложено:** Write-off redesign; `mvn clean verify` full reactor — **DEFERRED** (не PASS)
**Не блокирующий дефект:** encoding `verify-tmp-pilot-backup.ps1` (VERIFICATION-LOG)
**Commit / push:** не выполнялись

---

## STAGE-3.5.15 — подготовка окончательной ручной GUI-приёмки — 2026-12-28

**Status:** superseded by PO acceptance entry above
**Документ:** `docs/development-control/STAGE-3.5.15-MANUAL-ACCEPTANCE-CHECKLIST.md`

---

## PILOT-RESET-001 — tmp_pilot full reset — DONE — 2026-12-28

**Status:** DONE (принято PO 2026-12-28; 7/7 ручных пунктов; login pilot_admin / pilot_storekeeper / pilot_master)
**HEAD:** `6cf7c27800816ca518353055f519b9834d53b4cc`
**Scope:** `tmp_pilot` only; operations; development-control; без изменения Java/SQL/pom
**Commit / push:** не выполнялись

### Способ очистки

`DROP DATABASE tmp_pilot` → `CREATE DATABASE tmp_pilot WITH OWNER tmp_pilot_app` → штатный `run-tmp-pilot.ps1 -ApplyMigrations` (Flyway V1…V60) → замена bootstrap security на pre-reset export трёх пилотных пользователей (CSV в `%LOCALAPPDATA%\TMP-Pilot\pilot-reset-001\`, вне Git).

### Сохранение пользователей

Экспорт до reset: `security.users`, `roles`, `role_permissions`, `user_roles`, `user_ui_preferences` для `pilot_admin`, `pilot_storekeeper`, `pilot_master`. Password_hash не изменялись и не логировались. Удалены прочие ACTIVE пользователи (в т.ч. `Evgeniy`); DELETED записи не переносились.

### Сборка

`mvn -pl :tmp-bootstrap-app -am install -DskipTests` (~2:44); `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests` — SUCCESS.

### Финальная проверка (2026-12-28, PO pre-acceptance)

- `security.users` всего **3** (только согласованная тройка; все ACTIVE).
- `security.user_ui_preferences` — удалены (**4** строки); users / roles / permissions не тронуты.
- Export CSV остаётся в `%LOCALAPPDATA%\TMP-Pilot\pilot-reset-001\` (не в Git).
- `verify-tmp-pilot-backup.ps1` encoding ParserError — зафиксирован в VERIFICATION-LOG; в этой задаче не исправлялся.

### Next

STAGE-3.5.15 **DONE** (PO 2026-12-28). Stage 8 not started; STAGE8-001 dependency satisfied.

---

## DEFECT-WH-HISTORY-CONSUMPTION-DELTA — PO acceptance — DONE — 2026-12-28

**Status:** DONE (принято PO 2026-12-28)
**Stage:** Warehouse History; STAGE-3.5.15 **DONE** (PO 2026-12-28; ручное подтверждение History в GUI)
**Commit / push / tmp_pilot migration:** не выполнялись

### Acceptance

PO принял реализацию DEFECT-WH-HISTORY-CONSUMPTION-DELTA и дополнительную верификацию (Production IT / Flyway V60; непустая БД). Все замечания устранены. Критерии **AC-01…AC-17** — выполнены. Дополнительные тесты **104/104 PASS**. Незакоммиченные изменения обоих warehouse-дефектов сохранены. Код и тесты в этой фиксации не менялись; повторные сборки не запускались.

### Next

Stage 8 implementation не начинать без Start Gate PO.

---

## DEFECT-WH-HISTORY-CONSUMPTION-DELTA — operation_id + History correlation — VERIFYING — 2026-12-28

**Status:** VERIFYING (позднее принято PO 2026-12-28 → DONE)
**Stage:** Warehouse History; STAGE-3.5.15 IN PROGRESS
**Commit / push / tmp_pilot migration:** не выполнялись

### Решение

Вариант Б1: `warehouse_movements.operation_id` → `warehouse_operations.id` (1:N, nullable для legacy). Новые движения пишутся из `WarehouseOperationEngine` в той же транзакции, что операция и остаток. `JdbcWarehouseHistoryReadQuery` использует прямую связь; для RECEIPT/CONSUMPTION/ADJUSTMENT — `quantity_delta` движения операции; MOVE destination — входящее движение по `operation_id`; без временного окна и без fallback на `warehouse_operations.quantity` как дельту. Неизвестные исторические количества → null → UI «—». Backfill не выполняется.

### Миграция

`V60__warehouse_movement_operation_id.sql` — колонка, FK, индекс `idx_warehouse_movements_operation_id`.

### Документация

Warehouse Specification v1.23; Database Specification v1.3.

### Проверки (целевые, не full reactor)

См. VERIFICATION-LOG запись 2026-12-28 DEFECT-WH-HISTORY-CONSUMPTION-DELTA.

### Next

Ожидание приёмки PO. Не закрывать в DONE автоматически. Stage 8 не начинать.

---

## DEFECT-WH-UI-UOM-BOUNDARY — UI parser Warehouse domain import — DONE — 2026-12-28

**Status:** DONE (принято PO 2026-12-28)
**Stage:** Warehouse / UI boundary; STAGE-3.5.15 **DONE** (PO 2026-12-28)
**Commit / push:** не выполнялись

### Acceptance

PO принял DEFECT-WH-UI-UOM-BOUNDARY. Незакоммиченные изменения предыдущей реализации сохранены. Код, тесты и схема в этой фиксации не менялись.

### Next

На дату приёмки UOM дефект History оставался в работе; оба дефекта закрыты PO 2026-12-28 (см. записи выше).

---

## DEFECT-WH-UI-UOM-BOUNDARY — UI parser Warehouse domain import — VERIFYING — 2026-12-23

**Status:** VERIFYING (позднее принято PO 2026-12-28 → DONE)
**Stage:** Warehouse / UI boundary; STAGE-3.5.15 remains IN PROGRESS
**Commit / push:** не выполнялись

### Root cause

`OneCSupplierOrderXlsxParser` импортировал `com.tmp.warehouse.domain.UnitOfMeasure` и вызывал `requireCode`. Это нарушало `Stage6WarehouseArchitectureTest` (`uiShellUsesOnlyWarehousePublicApi`, `externalModulesUseOnlyWarehousePublicApi`). Существующий Public API `listUnitOfMeasures()` возвращает только канонические коды и не нормализует алиасы. `UnitOfMeasureKeys` умел только `equalForKey`.

### Fix

- `UnitOfMeasureKeys.requireCode` делегирует `UnitOfMeasure.requireCode` без раскрытия domain-типа.
- Парсер вызывает `UnitOfMeasureKeys.requireCode`. Правила ЕИ и сообщения импорта не менялись.
- Регрессия: `UnitOfMeasureKeysTest`.

### Verification

См. VERIFICATION-LOG DEFECT-WH-UI-UOM-BOUNDARY (2026-12-23). Parser 14/14, Receipt 16/16, UoM 6+3, Architecture 12/12 PASS.

### Next

STOP. Ожидать приёмку PO. STAGE-3.5.15 не закрывать. Stage 8 не начинать.

---

## STAGE-8-CUTTING-DOCS-000 — финальная приёмка — DONE — 2026-12-23

**Status:** DONE
**Stage:** 8 Cutting Optimization — implementation NOT STARTED; Start Gate NOT PASSED
**Commit / push:** не выполнялись

### Summary

PO принял документационный комплект после трёх корректировок:

- полностью испорченный хлыст не блокирует завершение и распределяется по полезной длине материала партии;
- точность — десятичная арифметика и квант `NUMERIC(19,6)` метров, без округления до целых миллиметров;
- `STAGE8-001` зависит от приёмки `STAGE-3.5.15`; эта зависимость не закрывает 3.5.15 и не требует полного reactor.

Implementation tasks остаются PLANNED. READY/IN_PROGRESS не выставлялись.

### Next

STOP. Ожидать дальнейших указаний PO. Следующую задачу не начинать.

---

## STAGE-8-CUTTING-DOCS-000 — документационный комплект Stage 8 — VERIFYING — 2026-12-23

**Status:** VERIFYING (ожидает приёмки PO; DONE самостоятельно не выставлялся)
**Stage:** 8 Cutting Optimization — implementation NOT STARTED
**Baseline HEAD:** `4cb55e768e8fa66e46ad0b38d5df2c17d92ed461`
**Commit / push:** не выполнялись

### Summary

Подготовлен документационный комплект Stage 8 по принятому аудиту STAGE-8-CUTTING-AUDIT и решениям PO:

- Cutting Optimization Specification v1.2 → v2.0;
- ADR v1.26: ADR-034 Superseded; ADR-041…ADR-047;
- Warehouse Spec v1.21; Production Spec v2.11; OM Spec v1.13; Database Spec v1.1;
- Integration Contract; Dimensional Accounting Migration Policy;
- Security / Capability / UI / Glossary / AGENTS / Master Plan / Stage 8 Manifest / Context Rules;
- development-control sync.

Java, SQL, БД, `tmp_pilot`, Maven и тесты не затрагивались. Implementation tasks зарегистрированы только как PLANNED.

### Next

STOP. Ожидать приёмку PO. Не начинать Stage 8 implementation.

---

## PROD-CONSUMPTION — track closure — 2026-12-22

**Status:** **CLOSED** — задачи **000…004** **DONE**; full reactor отложен PO.
**Deliverable:** read-only aggregated consumed materials on Production order card + Excel export; pilot control scenario validated on `tmp_pilot`.
**Out of scope delivered separately:** `DEFECT-WH-HISTORY-CONSUMPTION-DELTA` (PLANNED, Warehouse History).

---

## PROD-CONSUMPTION-004 — пилот №26127337 / GUI-приёмка — DONE — 2026-12-22

**Status:** DONE (приёмка PO 2026-12-22 — GUI **6/6 PASS**; скриншоты + XLSX проверены)
**Depends on:** PROD-CONSUMPTION-003 DONE
**Module:** verification / pilot GUI
**Commit / push:** не выполнялись

### Summary

- Сборка: `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-bootstrap-app -am install -DskipTests` — **SUCCESS** (~175 s).
- Упаковка PKG-JPACKAGE-001: двойной `pre-integration-test -Ppackage -DskipTests` — **SUCCESS** (2026-12-22 01:14–01:15 +07).
- Артефакт: `dist/jpackage/TMP/TMP.exe` — **453632** bytes, SHA-256 `AFF58A34EAF0E0246EF9F4C3D716CA3EC7D1AC0C78150A78C5DC98186C1805B7`, профиль `package`.
- Pilot launch: `scripts/pilot/run-tmp-pilot.ps1` (без `-ApplyMigrations`) — PID запущен; **tmp_pilot** @ localhost:55432; Flyway **disabled**; Hikari pool **STARTED**.
- Read-only corroboration `tmp_pilot` (posted Release aggregate): заказ **26127337**, заказчик **ООО"Статус"** — 2 строки **5,984** / **5,680** м. (как контрольный сценарий).

### PO manual acceptance (2026-12-22)

1. Вкладка «Списанные материалы» на заказе №26127337 — PASS.
2. Две строки 5,984 / 5,680 — PASS.
3. Excel — PASS (шапка + таблица 1:1).
4. Пустое состояние №26095229 — PASS.
5. Переключение заказов — PASS.
6. Отмена save-диалога — PASS.

### Next

Track **PROD-CONSUMPTION** закрыт. Commit/push — отдельное решение PO.

---

## PROD-CONSUMPTION-003 — Excel-экспорт списанных материалов — DONE — 2026-12-22

**Status:** DONE (приёмка PO 2026-12-22)
**Depends on:** PROD-CONSUMPTION-002 DONE
**Module:** `tmp-ui-shell`
**Commit / push:** не выполнялись

### Summary

- Кнопка «Выгрузить в Excel» на вкладке «Списанные материалы»; `FileChooser` save `*.xlsx`; отмена диалога — без записи.
- `ConsumedMaterialsExportSnapshot` фиксируется при успешной загрузке вкладки; экспорт без повторного `listConsumedMaterials`.
- `ProductionConsumedMaterialsXlsxWriter` (Apache POI): шапка (номер, заказчик «—» если пусто, дата `ДД.ММ.ГГГГ ЧЧ:ММ`), таблица 5 столбцов; артикул `@` text; количество numeric; `toExcelNumeric` — `MathContext(15)` + IEEE-754 round-trip (без скрытой потери точности).
- FX: отмена save-диалога — `exportConsumedMaterialsCancelSkipsFileWrite` (без записи файла / без `writeConsumedMaterialsExport`).
- Имя файла: `Списанные материалы - {номер заказа}.xlsx`.
- Тесты: `ProductionConsumedMaterialsXlsxWriterTest`, расширения `ProductionWorkbenchViewModelTest` / `ProductionWorkbenchControllerFxTest`.

### Next

~~Приёмка PO~~ → DONE; PROD-CONSUMPTION-004 стартовал по указанию PO.

---

## PROD-CONSUMPTION-002 — вкладка «Списанные материалы» — DONE — 2026-12-22

**Status:** DONE (приёмка PO 2026-12-22)
**Depends on:** PROD-CONSUMPTION-001 DONE
**Module:** `tmp-ui-shell`
**Commit / push:** не выполнялись

### Summary

- Третья вкладка «Списанные материалы» в `ProductionWorkbenchScreen.fxml` (read-only `TableView`, 5 столбцов PO).
- Загрузка через `ProductionQueryApi.listConsumedMaterials(orderId)` в `reloadCurrentOrder` (открытие карточки, «Обновить», accept/cancel refresh); после успешного/частично успешного выпуска — `refreshOpenOrderCardAfterSuccessfulRelease` (только открытая карточка того же `orderId`); при неуспешном выпуске карточка не перечитывается.
- Очистка строк в начале reload / при смене заказа.
- `ConsumedMaterialRow` + формат количества `DecimalUiFormat.formatRu` без повторной агрегации в GUI.
- Ошибка загрузки: placeholder «Не удалось загрузить списанные материалы.» (`ProductionUiErrorMapper.CONSUMED_MATERIALS_LOAD_FAILED`), не пустой успех.
- Тесты: `ProductionWorkbenchControllerFxTest`, `ProductionWorkbenchViewModelTest` (загрузка, пусто, refresh, смена заказа, ошибка, дробные количества).

### Next

~~Приёмка PO~~ → DONE; PROD-CONSUMPTION-003 стартовал по указанию PO.

---

## PROD-CONSUMPTION-001 — backend query списанных материалов — DONE — 2026-12-22

**Status:** DONE (приёмка PO 2026-12-22)
**Depends on:** PROD-CONSUMPTION-000 DONE
**Module:** `tmp-production`, `tmp-warehouse` (trusted reference lookup)
**Code / DB:** read-only query + batch `WarehouseReferenceQueryApi.getMaterialReferencesByIds`; без миграций
**Commit / push:** не выполнялись

### Summary

- `ProductionQueryApi.listConsumedMaterials(orderId)` + DTO `ConsumedMaterialLineView`.
- `ConsumedMaterialsQueryService`: SQL-агрегат posted Release → batch lookup справочника → сортировка §15.4.
- `ProductionReleaseRepository.sumPostedActualQuantitiesByMaterial` (JDBC `SUM(actual_quantity)` / `posted = TRUE`).
- `WarehouseReferenceQueryApi.getMaterialReferencesByIds` + `MaterialReferenceRepository.findByIds`.
- Право `production.order.view` до чтений; отсутствующий reference → `ConsumedMaterialReferenceUnresolvedException`.
- Тесты: `ConsumedMaterialsQueryServiceTest`, `ListConsumedMaterialsPostgresIT`, `JdbcProductionReleaseRepositoryTest#sumPostedActualQuantitiesByMaterialAggregatesPostedOnlyAndSkipsZero`, `DefaultWarehouseReferenceQueryApiTest#getMaterialReferencesByIdsReturnsBatchWithoutRbac`.
- Доп. приёмка (2026-12-22): прямые вызовы `ProductionQueryApi.listConsumedMaterials` в `CancelOrderProductionPostgresIT` (AC 10) и `ReleaseProductsPostgresIT` (AC 11).

### Next

~~Приёмка PO~~ → DONE; PROD-CONSUMPTION-002 стартовал по указанию PO.

---

## PROD-CONSUMPTION-000 — фиксация решений PO — DONE — 2026-12-22

**Status:** DONE (приёмка PO 2026-12-22)
**Audit:** ACCEPTED by PO (2026-12-21)
**Git baseline:** `04083844219f1a8d5ac70d6d031ab03e6e5cf541`
**Code / DB:** не изменялись
**Commit / push:** не выполнялись

### Summary

- Зафиксированы 21 решение PO по вкладке «Списанные материалы».
- Production Specification → **v2.10**: §15.4, `listConsumedMaterials(orderId)` в §18.1, вкладка в §23.
- Источник данных: `production.production_release_material_lines.actual_quantity` проведённых Release.
- Справочник материалов: trusted `WarehouseReferenceQueryApi` lookup по `material_reference_id` после `production.order.view`. User-facing `WarehouseQueryApi.listMaterialReferences()` не используется; складские права пользователя производства не расширяются. Текущий `WarehouseReferenceQueryApi` ещё не имеет lookup по id — это scope **PROD-CONSUMPTION-001**, не 000.
- Зарегистрированы задачи **PROD-CONSUMPTION-000…004**. **001 не стартован**.
- Дефект корреляции движений Истории склада зарегистрирован отдельно: **DEFECT-WH-HISTORY-CONSUMPTION-DELTA**. В этом треке не исправляется.
- Контрольный пилот: заказ №26127337 — `101.208белый` 5,984 м.; `103.232белый` 5,680 м.

### Document version drift (listed, not mass-fixed)

- `STATUS.md` ранее указывал Production Spec v2.6 — обновлён до v2.10 вместе с этой задачей.
- Шапка Production Spec была **v2.7** при changelog **2.8–2.9** — шапка приведена к **v2.10**.
- `CONTEXT-MAP.md` Stage 7 указывал Production Spec v2.6 — обновлён до v2.10.
- Не обновлялись как нерелевантные массово: `CONTEXT-MAP.md` Stage 5 boundary всё ещё v2.6; Stage 7 Manifest всё ещё v2.4; Warehouse Spec в STATUS/CONTEXT-MAP (v1.17 / v1.8) при файле v1.20.

### Next

PROD-CONSUMPTION-001 стартовал по явному разрешению PO (2026-12-22).

---

## COL Stage — Formal closure — DONE — 2026-12-01

**Status:** **`COL STAGE — CLOSED WITH ACCEPTED QUALIFICATIONS`**

**PO decision:** 2026-12-01 — close with accepted qualifications (без повторного техаудита).

**Closure HEAD:** `696f7e0b7bb8eee1e81ddf4f8c9fa82a83c278ca`

**Evidence summary:**

- **19/19** tasks COL-010…COL-060B **DONE**; COL-060B Final Review Gate **PASS** 2026-11-30.
- **COL-AC:** **30 / 3 / 0** (PARTIAL 01, 02, 33 — сохранены).
- Exit criteria 1–7 **PASS**; criterion **8 PASS with PARTIAL** (01, 02, 33).
- **ComboBox corrective** `b8a0b495` — PO GUI **7/7 PASS** 2026-12-01 (post-stage, вне COL-AC).
- **UI-NAV-001** **DONE** — вне COL.

**Audit document:** `docs/development-control/stages/COL-STAGE-CLOSURE-AUDIT.md`

**Pilot mappings (documentation):** Flyway V59 **245**; COL-060B historical **246**; PO-confirmed `tmp_pilot` **254** (8 кашировочных направлений, 6 ручных additions — pilot data, не seed).

---

## UI-NAV-001 — Disabled shell history arrows — DONE — 2026-12-01

**Status:** **DONE** (automated + packaging + GUI PO)

**Git baseline:** `696f7e0b7bb8eee1e81ddf4f8c9fa82a83c278ca` (после коммита UI-NAV-001; см. также `b8a0b495` ComboBox).

**Изменения:**

- `tmp-ui-shell/.../MainWindow.css` — override disabled history buttons (прозрачный фон, читаемая иконка `-tmp-text-disabled`).
- `MainWindowControllerFxTest.disabledHistoryArrowsRemainReadableIconButtons` — disabled back/forward: opacity 1, SVG fill visible.

**Причина:** конфликт локального `-fx-opacity: 0.35` с глобальным `.button:disabled` (серая плитка) на icon-only кнопках topbar.

| Этап | Результат |
|---|---|
| `mvn -pl :tmp-ui-shell -Dtest=MainWindowControllerFxTest test` | **10/10** PASS (~14.8 s) |
| Packaging `-Ppackage -DskipTests` | **SUCCESS** 12:53:21 +07; fat JAR SHA-256 `3907226D59E784C339C5EE83F858910BBF054FDBFFE8745AD91DC9C15EB09703` |
| GUI PO | **3/3 PASS** — disabled стрелки читаемы; «Назад» и «Вперёд» в активном состоянии работают |

**Навигационная логика / `MainWindowController`:** без изменений.

**История:** зарегистрирована COL-030A → **PLANNED**; **VERIFYING** 2026-12-01 (автотесты); **DONE** 2026-12-01 (GUI PO).

---

## ComboBox color resolution corrective — post COL-060B — 2026-12-01

**Git commit:** `b8a0b49` — `ComboBox caret position fix` (включает caret/click и исправление отображения `00` / пустого поля в `ColorPairCellEditors`; `ColorPairCellEditorsTest` 13 сценариев).

**Packaging (PO):** `mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests` — **SUCCESS** 2026-12-01 12:31:49 +07; fat JAR SHA-256 `F4E451FF302CAA9EDBE1BA8267799507B98198B824FF9B8D7860C008813292E1`.

**GUI PO:** **7/7 PASS** (2026-12-01, packaged acceptance после `b8a0b495`) — **закрыто**; вне матрицы COL-AC-01…33; зафиксировано в `COL-STAGE-CLOSURE-AUDIT.md` и `VERIFICATION-LOG` COL Stage Final Closure.

**Governance:** полный `mvn clean verify` после corrective — PASS (2026-12-01); COL stage formal closure — **2026-12-01**.

---

## COL-060B — Packaged acceptance — DONE — 2026-11-30

**Status:** COL-060B **DONE**
**Git HEAD:** `8e1047e00fda675183668faa8ea3d2da163d8ba9`
**Scope:** governance closure + ранее выполненная корректировка bootstrap IT. **Production-код** Reference Data / Colors в рамках COL-060B **не изменялся**.

### Корректировка перед полным verify

Коммит `8e1047e` — `test(bootstrap): assert complete registered service composition`:

- `PlatformCoreIntegrationIT`: явный набор **8** capability id (включая `reference`) и **10** зарегистрированных сервисов (Reference Data query/command APIs, `ColorImportResolutionApi`, `SpecificationColorConstraint`, `ProductionQueryApi`, sample capabilities).
- Профиль `tmp.capability.sample.diagnostic=true` для согласованности Failsafe classpath с fat JAR.

### Выполнение COL-060B

| Этап | Результат |
|---|---|
| `mvn clean verify` | **BUILD SUCCESS** — 13/13 reactor, 3342 tests, 0 failures, ArchUnit 144/144, ~35:26 |
| Packaging (`-Ppackage -DskipTests`) | **SUCCESS**; SHA exe/JAR — `VERIFICATION-LOG` 2026-11-30 |
| Packaged pilot launch | **SUCCESS** — Flyway disabled, profile package |
| COL-AC-24 | **PASS** — orders `9900419906`, `9900419924`; immutable spec vs mapping `COL041B_TEST_PAIR_01` v1 |
| Final Review Gate | **PASS** |

### COL-AC

**30 PASS / 3 PARTIAL / 0 PENDING** — PARTIAL: **01, 02, 33** (без автозакрытия). **AC-24** → **PASS**.

### Pilot после приёмки

Orders **2** (после нулевого baseline COL-060A); mappings **246/246/0**; Matching **ON v11**.

### COL track

**19/19** implementation tasks **DONE**. Следующая зарегистрированная задача: **UI-NAV-001 PLANNED** (не COL).

### Артефакты вне Git

`docs/Input/COL041B_AC24_mapping_changed.stxt` — использован для AC-24; **untracked**; не коммитился.

---

## COL-060A — Acceptance environment cleanup — DONE — 2026-11-30

**Status:** COL-060A **DONE**
**Git HEAD:** `d8faca9154c5232b31c8178b6303da335812e332` (код не изменялся; рабочее дерево на момент очистки было чистым)
**Scope:** окружение `tmp_pilot` (вариант 2). Production-код, тесты, миграции, STXT и скрипты backup/restore **не изменялись**.

### Решение PO

- Использовать существующую `tmp_pilot` на контейнере `tmp-stage5-pg`, порт `55432`.
- Новую acceptance DB не создавать. `tmp_gui_stage5` не использовать.
- Удалить все 20 пилотных заказов, включая 8 заказов октября, и связанные Order Management, Production и Warehouse транзакционные данные (59 таблиц).
- Временно отключить только `trg_production_history_no_delete` внутри одной транзакции и снова включить его до `COMMIT`.
- Письменное разрешение на выполнение окончательного SQL дано отдельно, после backup gate.

### Результат

Один `COMMIT`. Удалены 20 заказов, 33 позиции, 175 строк спецификаций, 196 документов, 412 записей журнала, 15 Production states, 19 Production history, 78 складских позиций, 182 операции, 281 движение, 13 Demand и остальные согласованные транзакционные строки. После очистки эти контуры равны **0**.

Оба триггера `production.production_history` после `COMMIT` включены (`tgenabled = O`).

Сохранены: users **5**, roles **5**, user_roles **5**, permission catalog **52**, role permissions **73**, UI preferences **4**, overrides **0**, security audit **306**, склады/ячейки **2/2**, ответственные **4**, MaterialReference **28**, цвета **861** активных и **0** архивных, mappings **246** активных и **0** отключённых, Matching **ON v11** (одна запись), Flyway **V59**, 59 success, 0 failed, схема `platform` без пользовательских таблиц. `RAL9999` и `COL041B_TEST_PAIR_01` сохранены.

### Backup

- До очистки: `tmp_pilot_20261130_115451.dump`, 395 417 байт. Backup PASS, restore verification PASS.
- После очистки: `tmp_pilot_20261130_115610.dump`, 272 188 байт. Backup PASS, restore verification PASS.
- Обе временные базы `tmp_pilot_restore_check` удалены. Повторный backup не создавался на этапе governance.

Повторный `run-tmp-pilot.ps1 -ApplyMigrations` не выполнялся: V58/V59 уже были успешно применены.

### COL-AC

Глобальная матрица не менялась: **29 PASS / 3 PARTIAL / 1 PENDING**. AC-24 остаётся **PENDING**.

### Next

- **COL-060B PLANNED** — packaged acceptance. В `IN_PROGRESS` не переводилась.

---

## COL-050B — Production color string characterization — DONE — 2026-11-30

**Status:** COL-050B **DONE**
**Git HEAD (base):** `669e6dfc74d77c345d6b548b7122299b8dd47581`
**Scope:** один новый класс `ProductionColorStringCharacterizationIntegrationTest` (2 теста); `tmp-production/src/main/**` **не изменялся**.

### Реализация

| Тест | Поведение |
|---|---|
| `prepareAfterLaunchDistinctCanonicalColorsSeparateAggregationAndPersist` | после Launch: `RAL7016`, `RAL7016\|30`, `ral7016` → 3 строки потребности; уникальные `SpecificationMaterialIdentity`; domain + JDBC `production.material_requirement_lines.color` |
| `oneOffAndCompositeColorsSurvivePrepareWithoutWarehouseCatalog` | `Белый/RAL7016\|30`, `Без цвета`, произвольная строка; prepare без `findMaterialReferencesByIdentity`; точное round-trip |

### Проверка

- `mvn -pl :tmp-production -am verify` — **BUILD SUCCESS** (2026-11-30, total ~28:18 min, finished 10:33:47+07:00).
- Surefire: новый класс **2/2 PASS** (~12 s); tmp-production module — полный прогон без failures.
- Checkstyle: **0 violations** (tmp-production); SpotBugs: **BugInstance size 0**.

### COL-AC

- **AC-30** — **PASS** (разовый / составной цвет в Production prepare).
- **AC-31** — **PASS** (склад COL-050A + production characterization).

### Арифметика

- Глобально: **29 PASS / 3 PARTIAL / 1 PENDING** (01, 02, 33 PARTIAL; 24 PENDING).
- COL-060A **не** начат.

### Next

- **COL-060A PLANNED** — acceptance environment (Q-01).

---

## COL-050A — Warehouse color string characterization — DONE — 2026-11-30

**Status:** COL-050A **DONE**
**Git HEAD (base):** `8f5218407c0426252c5c4b0e004f60c689bbb5b6`
**Scope:** один новый класс `WarehouseColorStringCharacterizationIntegrationTest` (3 теста); `tmp-warehouse/src/main/**` **не изменялся**.

### Реализация

| Тест | Поведение |
|---|---|
| `receiptPreservesDistinctColorLiteralsAndTrimFindsExistingNaturalKey` | шесть литералов → шесть `MaterialReference`; trim `" RAL7016 "` → reuse без дубликата |
| `demandExactColorMatchingPreservesSnapshotAndMaterialRouting` | `MATERIAL_UNMATCHED` для `RAL7016\|30` / `ral7016`; exact route для `RAL7016`, `Белый/RAL7016\|30`, `Без цвета` |
| `moveAndTransferLinePreserveExactColorInHistoryAndDocuments` | `materialColor` в RECEIPT/MOVE history; `TransferDocumentLineView.color` |

### Проверка

- `mvn -pl :tmp-warehouse -am verify` — **BUILD SUCCESS** (2026-11-30, total ~19m).
- Surefire: новый класс **3/3 PASS**; модуль **500** tests, 0 failures.
- Checkstyle: **0 violations** (tmp-warehouse); SpotBugs: **0** bugs.

### COL-AC

- **AC-29** — **PASS** (Warehouse разовый / составной цвет).
- **AC-31** — склад **PASS**; production — **PENDING COL-050B**.

### Арифметика

- Глобально: **27 PASS / 4 PARTIAL / 2 PENDING** (24, 30; AC-31 production).
- COL-050B **не** переведён в IN_PROGRESS.

### Next

- **COL-050B PLANNED** — Production regression (tests only).

---

## COL-041B — AC-21 PASS + Final Review Gate — DONE — 2026-11-29

**Status:** COL-041B **DONE**
**Git HEAD:** `9180901551af4dac3b01c00689ec7fd3ff1a0e49`
**Review Gate:** **PASS** (2026-11-29)

### Закрыто

- **COL-AC-21** — PO ACCEPT; unit `mappingSaveTechnicalErrorDoesNotRevertSuccess`; Maven 11/11 (2026-11-26); оговорка: без GUI PostgreSQL failure.
- **COL-041B block** — **22/22 PASS** (03…23, 32).

### Арифметика

- Глобально: **26 PASS / 3 PARTIAL / 4 PENDING** (24, 29, 30, 31).
- COL-041B block: **22/22**; открытых COL-AC в блоке **нет**.

### История приёмки (кратко)

- Реализация: 2026-11-26 (`bdac916b…`); UX refinement 2026-11-27; COL-AC Packages A–D + AC-03/05/16/18/32 — 2026-11-27…29 на `tmp_pilot`.
- Review Gate: обязательный блок закрыт; Maven повторно не запускался.

### Next

- **COL-050A READY** — Warehouse regression (tests only). AC-24, AC-29, AC-30, AC-31 остаются **PENDING** (другие контуры).

---

## COL-041B — AC-16 PASS (+ AC-05 formal) — 2026-11-29

**Status:** COL-041B **VERIFYING**
**Git HEAD:** `9180901551af4dac3b01c00689ec7fd3ff1a0e49`

### Закрыто

- **COL-AC-16** — `COL041B_AC16_invalid_custom.stxt`; preview-only; 4 негативных ввода; Отмена.
- **COL-AC-05** — formal PO sign-off preview (см. VERIFICATION-LOG).

### Арифметика

- Глобально: **25 PASS / 3 PARTIAL / 5 PENDING**.
- COL-041B block: **21/22 PASS**; open **AC-21**.

### Next

- **AC-21** — final review / PO sign-off на автотестах (см. VERIFICATION-LOG).

---

## COL-041B — Package D closure (AC-08/22) — 2026-11-29

**Status:** COL-041B **VERIFYING**
**Git HEAD:** `9180901551af4dac3b01c00689ec7fd3ff1a0e49`

### Закрыто

- **COL-AC-08, AC-22** — GUI PO + DB; заказ **9900419908**; conflict save; mapping не создан.

### Арифметика

- Глобально: **23 PASS / 4 PARTIAL / 6 PENDING**.
- COL-041B block: **19/22 PASS**; open **3** (05, 16, 21).

### Next

- **AC-05 + AC-16** — preview-only (без Confirm).
- **AC-21** — GUI с контролируемым отказом save после Confirm.

---

## COL-041B — Package C closure (AC-07/09/10) — 2026-11-29

**Status:** COL-041B **VERIFYING**
**Git HEAD:** `9180901551af4dac3b01c00689ec7fd3ff1a0e49`

### Закрыто

- **COL-AC-07, AC-09, AC-10** — GUI PO + post-Confirm DB (`9900419907`, `9900419909`, `9900419910`).

### Арифметика

- Глобально: **21 PASS / 4 PARTIAL / 8 PENDING**.
- COL-041B block: **17/22 PASS**; open **5** (05, 08, 16, 21, 22).

### Next

- **Package D** — AC-08 + AC-22 (`COL041B_AC08_AC22_duplicate_key_conflict.stxt`, заказ **9900419908**).

---

## COL-041B — Package B closure (AC-13/14/15) — 2026-11-29

**Status:** COL-041B **VERIFYING**
**Git HEAD:** `9180901551af4dac3b01c00689ec7fd3ff1a0e49`

### Закрыто

- **COL-AC-13, AC-14, AC-15** — GUI PO + post-Confirm DB (`9900419911`–`9913`).

### Арифметика

- Глобально: **18 PASS / 4 PARTIAL / 11 PENDING**.
- COL-041B block: **14/22 PASS**; open **8** (05, 07, 08, 09, 10, 16, 21, 22).

### Next

- **Package C** — `COL041B_AC07_two_items_color.stxt`, `COL041B_AC09_mass_operations.stxt`, `COL041B_AC10_same_sides.stxt`.

---

## COL-041B — Package A closure + AC-19 — 2026-11-29

**Status:** COL-041B **VERIFYING**
**Git HEAD:** `9180901551af4dac3b01c00689ec7fd3ff1a0e49`

### Закрыто (PO + post-Confirm DB)

- **COL-AC-04, AC-06, AC-11, AC-12** — Package A, заказ **9900419906** (`COL041B_AC04_AC06_AC12_known_override_slash.stxt`).
- **COL-AC-19** — ретроспективно: save `COL041B_TEST_PAIR_01` (9900419901) + reuse в Package A + неизменность mapping после 9900419906.

### Арифметика

- Глобально: **15 PASS / 5 PARTIAL / 13 PENDING** (01…33).
- COL-041B block: **11/22 PASS** (03, 04, 06, 11, 12, 17, 18, 19, 20, 23, 32).

### Next

- **Package B** (AC-13/14/15) на `tmp_pilot`; COL-041B остаёт **VERIFYING** до полного блока COL-AC.

---

## COL-041B — COL-AC-03 PASS — 2026-11-27

**Status:** COL-041B **VERIFYING**
**Git HEAD:** `9180901551af4dac3b01c00689ec7fd3ff1a0e49`

- **AC-03 PASS** — Matching OFF, `sample-utf8.stxt` / `26062891`; GUI + post-Confirm DB (10/10); matching restored **ON v11** (control SELECT).
- Матрица: **PASS 10 / PARTIAL 5 / PENDING 18**; COL-041B block **6/22 PASS**.
- План оставшейся приёмки — `VERIFICATION-LOG` optimization table 2026-11-27.

---
## COL-041B — COL-AC governance arithmetic correction — 2026-11-27

**Status:** COL-041B **VERIFYING**

### AC-16

Итог **PARTIAL** (не PASS): PO вручную проверил в диалоге `-`, `N/A`, пустое/пробелы, длина 65; плюс `DefaultSpecificationColorConstraintTest` (COL-040A). Полный критерий AC-16 (в т.ч. preview не строится end-to-end) — без формального PASS в журнале.

### Arithmetic

**01…33:** PASS **9** / PARTIAL **5** (01, 02, 14, **16**, 33) / PENDING **19**.

**COL-041B block (03…23, 32):** **22** / PASS **5** / не закрыто **17** (03…16, 19, 21, 22). **24** — PENDING, **не входит** в блок 041B.

---
## COL-041B — COL-AC matrix correction (historical PO) — 2026-11-27

**Status:** COL-041B **VERIFYING**
**Git HEAD:** `9180901551af4dac3b01c00689ec7fd3ff1a0e49`

### Исправление reconciliation

Восстановлены итоги **PASS** по исторической приёмке PO (не откатывать в PENDING):

| AC | Итог |
|---|---|
| 17 | GUI PO + server deny save mappings |
| 18 | GUI PO + 5-perm `preview()` fix + tests; оговорка `beginOrderCreate` |
| 20 | AC-20.1 + AC-20.2 GUI + SQL |
| 23 | GUI + SQL, mapping не перезаписан |
| 32 | (без изменений) GUI + DB |

**Арифметика (01…33):** PASS **9**; PARTIAL **5**; PENDING **19**. **COL-041B (03…23, 32):** PASS **5** / осталось **17**.

**Без изменений:** AC-14 PARTIAL; AC-19, AC-21 PENDING; AC-22 PENDING; AC-29–31 COL-050.

---
## COL-041B — COL-AC-32 PASS + acceptance matrix reconciliation — 2026-11-27

**Status:** COL-041B **VERIFYING** (не DONE)
**Git HEAD:** `9180901551af4dac3b01c00689ec7fd3ff1a0e49`
**Pilot:** `tmp_pilot` V59

### AC-32 (мультизаказный `multi-order.stxt`)

- GUI PO: Preview / Confirm / success «Импортировано заказов: 2».
- Post-Confirm DB verification (read-only): orders 11; items 22; `25096190` + `25096053` ACTIVE; спецификации M-1 «Белый» / M-2 SQL NULL; контрольные счётчики без неожиданных сдвигов.
- Атомарность: `DefaultOrderImportService.confirm` в одной TX; тесты `OrderImportCoreIT`, `OrderIntakeStxtEndToEndIT` (без dedicated multi-order rollback IT — оговорка в VERIFICATION-LOG).

### Governance

- Полная матрица COL-AC-01…33 — VERIFICATION-LOG (reconciliation 2026-11-27).
- **COL-AC PASS (COL-041B):** 17, 18, 20, 23, 32 (см. correction entry). **Осталось 17** в блоке 03…23.
- **Следующий шаг:** COL-AC-03 (matching OFF).

### Not changed

- Код, тесты, БД, STXT; commit/push.

---
## COL-041B — AC-18: выравнивание серверной авторизации `OrderImportService.preview()` — 2026-11-27

**Status:** COL-041B остаётся **VERIFYING** (не DONE)
**Module:** `tmp-order-management` (+ composition test `tmp-bootstrap-app`)

### Problem

Security Verification AC-18: UI, `ColorImportResolutionApi` и `confirm()` требуют полный набор из пяти полномочий импорта; `preview()` проверял только `order.order.create`, обходя UI-ограничение для опытного клиента.

### Change

- Канонический список `OrderManagementPermissions.ORDER_IMPORT_REQUIRED` (те же пять `PermissionId`, что у UI `ORDER_IMPORT_REQUIRED_PERMISSIONS`).
- `DefaultOrderImportService.requireOrderImportPermissions()` — единая проверка в начале `preview()` и `confirm()` до валидации и побочных эффектов.
- Тесты: параметризованный отказ по каждому из пяти полномочий; позитивный сценарий с верификацией всех вызовов.

### Not changed

- `DefaultOrderDocumentUiService` (ручное создание — по-прежнему `order.order.create`); UI; миграции; Confirm pipeline.

### Next

- **COL-AC-18** — **PASS** (GUI PO + automated 2026-11-27); оговорка `beginOrderCreate` — VERIFICATION-LOG.

---
## COL-041B — UX refinement «Разрешение цветов СО7» + TMP UI Standard 1.3 — 2026-11-27

**Status:** VERIFYING (automated gates PASS; GUI-приёмка UX — PASS PO 2026-11-27; функциональная COL-AC — PENDING; не DONE)
**Module:** `tmp-ui-shell`; docs `TMP-UI-Standard.md` v1.3
**Base HEAD:** `bdac916b89a27151e112c7619bfdcb732bf53b4e`

### Delivered (UI only)

- `ColorResolutionDialog` — two-level toolbar (`tmp-toolbar` + FlowPane), status row tints + blue checkbox stripe, legend/counters, column layout (§PO 4.x), screen-relative sizing (~90%×85%).
- `tmp-color-resolution-dialog.css` — scoped table styles (pattern: `tmp-warehouse-tasks.css`).
- `ColorResolutionDialogViewModel` — compact «Изделие», ToolTip, session counters independent of filter.
- `TMP-UI-Standard.md` **1.3** — §12.4, §16.4, §21.1, §39.9.1, §39.10 qualified.

### Verification (automated)

- `mvn -pl :tmp-ui-shell verify -DskipITs`; `tmp-architecture-tests`; bootstrap verify + package — PASS (см. VERIFICATION-LOG 2026-11-27).
- `ColorResolutionDialogFxTest` — 17/17; `ColorResolutionDialogViewModelTest` — counters + compact «Изделие».

### Manual acceptance

- **GUI UX** окна «Разрешение цветов СО7» — **PASS**, Product Owner, **2026-11-27**.
- **COL-AC PASS:** 03, 17, 18, 20, 23, 32. **COL-041B block:** 6/22; open 04…16, 19, 21, 22 (**16**).

### Explicitly not changed

- `ColorResolutionCoordinator`, `ColorResolutionSession`, `ColorResolutionRow`, import confirm/save pipeline, Reference Data services, migrations.

### Next

- Закрыть обязательные COL-AC на `tmp_pilot`; затем Review Gate COL-041B → DONE. Перевод в DONE до COL-AC **запрещён**.

---
## COL-041B — Import integration and post-confirm mapping save — 2026-11-26

**Status:** VERIFYING (automated checks in progress; manual GUI acceptance pending PO)
**Module:** `tmp-ui-shell`, `tmp-bootstrap-app`

### Delivered

- `OrderImportViewModel` — color resolution pipeline (OFF identical to legacy 3-arg path; ON via `ColorResolutionCoordinator`; dialog callback; «Проверить цвета» with atomic preview swap; post-confirm `saveMappingsFromImport`).
- `OrderImportController` / `OrderImportScreen.fxml` — «Проверить цвета» button; `ColorResolutionDialog.show` wired as opener.
- `UiShellAutoConfiguration` — `ColorResolutionCoordinator` + extended import ViewModel bean.
- `ImportMappingSaveMessages` — TMP-SPEC-015 §11 user texts.
- Tests: `OrderImportColorResolutionViewModelTest`, `OrderImportColorResolutionControllerFxTest`; existing `OrderImportViewModelTest` unchanged.

### Manual acceptance

- `tmp_pilot`; COL-AC scenarios per Plan §4.3; matching OFF unless PO enables for scenario.

### Next

- Product Owner GUI acceptance; then COL-041B → DONE. No commit / no push unless requested.

---
## COL-041A — Unified resolution dialog — 2026-11-26

**Status:** DONE
**Module:** `tmp-ui-shell`
**Base HEAD:** `7627343d3fa0b29da19d576188217c77a9b8fc99` (uncommitted)

### Delivered

- `ColorResolutionDialog` — modal JavaFX window (toolbar, table Spec §8.2, conflict warning, Apply/Cancel; nested `Result` with `rebuild()` on apply only).
- `ColorResolutionDialogViewModel` — filter/search, checkbox selection via `session.withSelection`, pair drafts, mass commands delegated to `ColorResolutionSession`, labels/errors from session state.
- `ColorPairCellEditors` — searchable catalog `ComboBox` (on-demand per cell edit), inside/outside columns.
- `ColorResolutionDialogViewModelTest` (17) + `ColorResolutionDialogFxTest` (13).

### Explicitly not changed

- `ColorResolutionCoordinator`, `ColorResolutionSession`, `ColorResolutionRow`, import VM/controller/FXML, Spring wiring, OM/Reference Data internals, global mapping save.

### Manual acceptance

- Deferred to **COL-041B** (dialog not connected to import on COL-041A).

### Next

- **COL-041B READY** — await explicit execute. No commit / no push.

---
## COL-040B — Import resolution orchestration — 2026-11-26

**Status:** DONE
**Module:** `tmp-ui-shell`
**Base HEAD:** `d09f0bd9816be1bf8bb90d9b18e7bd5139f0eadd` (uncommitted working tree; COL-040A still uncommitted)

### Delivered

- `ColorResolutionCoordinator` — OFF identity path; ON batch scan; single `resolveSourceTexts`; `Preparation` with window flag, session, ready batches.
- `ColorResolutionSession` — row store, selection, mass operations, `isReady`, `rebuild()` via full `OrderImportBatch.of`, mapping-save candidates/conflicts (in-memory only).
- `ColorResolutionRow` — per-line immutable state (`Id`, lookup/user state, constraint result, save flag).
- `ColorResolutionCoordinatorTest` — 31 tests (scenarios 1–30 + resolve call order).

### Product-owner clarifications (behavior)

- **MANUALLY_CHANGED (variant A):** any user resolution differing from automatic prefill becomes `MANUALLY_CHANGED`; re-selecting the same auto value may remain `MATCHED`.
- **BLANK display (variant A):** `NEEDS_CHOICE` without a choice shows no constraint error; BLANK only when user chose custom color and left it empty/whitespace, or when a formed final value is rejected.

### Explicitly not changed

- `OrderImportViewModel`, import FXML/controller, STXT parser, OM import services, Reference Data internals, DB, Spring wiring of coordinator, JavaFX dialog (COL-041A/B).

### Next

- COL-041A READY (depends on COL-040B DONE). Do not start until explicit execute. No commit / no push.

---
## COL-040A — Order Management color constraint contract — 2026-11-12

**Status:** DONE
**Module:** `tmp-order-management`
**Base HEAD:** `d09f0bd9816be1bf8bb90d9b18e7bd5139f0eadd` (uncommitted working tree)

### Delivered

- Public read-only contract `com.tmp.order.api.imports.SpecificationColorConstraint` with nested `Result` / `RejectionReason` (`BLANK`, `TOO_LONG`, `PLACEHOLDER`) and `MAX_COLOR_LENGTH = 64`.
- Application implementation `DefaultSpecificationColorConstraint` delegates placeholders to `CommercialPlaceholderValidator.isForbiddenPlaceholder` (single forbidden list).
- Registered as Spring bean + `PublicServiceContribution` on `OrderManagementCapability` (Production-style wiring via `@Lazy`).
- Unit tests: length 64/65, placeholders case-insensitive, blank/whitespace, valid samples (`RAL7016/30т`, `Белый/RAL7016|30`, `Без цвета`), capability ServiceRegistry registration.
- Mechanical constructor updates in OM capability tests + Production contribution test stub (public API only).

### Explicitly not changed

- STXT parser, `OrderImportValidator`, `DefaultOrderImportService`, `SpecificationLine`, payload, migrations/DB.
- No OM → Reference Data dependency; no Warehouse/Production production-code changes; COL-040B/041* not started.

### Next

- COL-040B READY (depends on COL-022B + COL-040A — both DONE). Do not start until explicit execute.

---
## COL-030B — Final acceptance and closure — 2026-11-12

**Date:** 2026-11-12
**Implementation commit:** `d09f0bd9816be1bf8bb90d9b18e7bd5139f0eadd`
**Status:** **DONE** — product-owner manual GUI acceptance PASS; final technical audit READY TO CLOSE; Review Gate CLOSED; docs-only closure (**no new commit / no push**)
**Pilot DB:** `tmp_pilot` Flyway **V59** (unchanged at closure)

### Acceptance
- Manual GUI (PO): PASS — primary scenarios confirmed with screenshots.
- Final technical audit (2026-11-12): READY TO CLOSE — focused UI 22, ui-shell verify, bootstrap `-am verify -DskipITs`, architecture 165, package, `git diff --check` PASS; server permission deny + archived-side display coverage PASS.
- COL-030A / UI-COL-001 / UI-COL-002: no regression (automated + GUI).
- UI-NAV-001 remains PLANNED (UI Shell; not a COL-030B blocker).

### Pilot state at closure
- Colors: seed **860** + `RAL9999` (COL-030A GUI residue) = 861 total.
- SO7 mappings: seed **245** preserved; user-created mappings = 0.
- Temporary `COL030B_TEST_PAIR_01`: **absent**.
- Automatic matching: **OFF**.

### Governance
- WORK-QUEUE / STATUS / Stage Manifest / VERIFICATION-LOG / Plan §10 updated.
- COL-040A → **READY** (depends on COL-005 DONE; queue predecessor COL-030B DONE). Do not start until explicit execute.
- Production code / DB / migrations not changed by this closure step.

---
## COL-030B — SO7 mappings JavaFX UI — 2026-11-10

**Date:** 2026-11-10
**Base HEAD:** `ffb642c6edda3cca070a3054787ba2973467b9b6`
**Status:** superseded by closure entry 2026-11-12 (**DONE**); implementation retained in commit `d09f0bd9816be1bf8bb90d9b18e7bd5139f0eadd`
**Pilot DB:** `tmp_pilot` Flyway **V59**; automatic matching **OFF**; seed mappings **245** preserved

### Implemented
- Default tab «Сопоставления СО7» + tab «Цвета TMP» (COL-030A preserved).
- Mapping table: Цвет СО7 / Внутри TMP / Снаружи TMP / Итоговый цвет / Активно; archive marker «(архив)».
- Search + filter Активные/Отключённые/Все; add / edit pair / activate-deactivate / delete with confirmation.
- Searchable active-color selectors (>860) in create/edit dialogs via public APIs only.
- Permissions: view via `reference.color.view`; mutations via `reference.color-mapping.edit`.
- UI-COL-001/002 preserved (loading overlay unmanaged; matching Cancel restores both directions).
- UI-NAV-001 not touched.

### Scope files
- New: `So7MappingsTabViewModel`, `So7MappingsTabController`, `So7MappingDialogSupport`, `so7-mappings-tab.fxml`
- Modified: `reference-colors.fxml`, `ReferenceColorsController`/`ViewModel`/`Messages`, `UiShellScreens`, `UiShellAutoConfiguration`, tests

### Stop
- Historical VERIFYING note; closure completed 2026-11-12.

---
## COL-030A — Final acceptance and closure — 2026-11-10

**Date:** 2026-11-10
**Base HEAD:** `3ba7ff1cdeb65f50ebc511cc194bd70df208ae7f`
**Status:** **DONE** — product-owner manual GUI acceptance PASS on `tmp_pilot`; Review Gate CLOSED; **no commit / no push**
**Pilot DB:** `tmp_pilot` Flyway **V59** (unchanged at closure); automatic matching **OFF** (GUI-confirmed)

### Acceptance
- Functional GUI checks for COL-030A PASS.
- UI-COL-001 (table jump on search) FIXED and manually verified.
- UI-COL-002 (checkbox after Cancel) FIXED and manually verified both directions.
- UI-NAV-001 (disabled history arrow) DEFERRED — registered as separate **PLANNED** UI Shell task; not a COL-030A blocker.
- Automatic color matching left OFF.

### Governance
- WORK-QUEUE / STATUS / Stage Manifest / VERIFICATION-LOG updated.
- COL-030B remains **PLANNED** (dependencies COL-021B + COL-030A both DONE; not started; awaiting READY authorization).
- Documentation/governance only for this closure step; no source/DB/Maven/package changes.

---

## COL-030A — GUI acceptance fixes (UI-COL-001/002) — 2026-11-10

**Date:** 2026-11-10
**Base HEAD:** `3ba7ff1cdeb65f50ebc511cc194bd70df208ae7f`
**Status:** DONE (fixes retained; PO acceptance recorded in closure entry 2026-11-10); **no commit / no push**
**Pilot DB:** `tmp_pilot` Flyway **V59** (unchanged; no migrate); matching **OFF**

### Defects fixed (in COL-030A scope)
- **UI-COL-001:** loading label participated in layout (`managed` bound to loading) and shifted the table; fixed via StackPane overlay + `managed=false`; search debounce 280 ms; generation guard against stale async results.
- **UI-COL-002:** checkbox visual flipped before confirm; Cancel set ViewModel to the same confirmed value so listeners did not restore the control; fixed by immediate restore from persisted ViewModel value + explicit checkbox sync; cancel/confirm/failure covered both directions.

### Out of scope (reported, not fixed)
- **UI-NAV-001:** disabled forward history arrow looks like a blank gray square. Belongs to common UI shell (`MainWindow.css` / `.button:disabled` theme interaction). COL-030A Allowed scope does not include shared navigation; track as separate UI-shell polish task. Navigation history logic itself is OK.

### Files
- `ReferenceColorsController.java`, `ReferenceColorsViewModel.java`, `reference-colors.fxml`
- Tests: `ReferenceColorsViewModelTest.java`, `ReferenceColorsControllerFxTest.java` (new)

### Verify
- Focused UI tests PASS (13); package PASS; `git diff --check` clean; TMP.exe PID left OPEN; matching OFF.

---

## COL-030A — GUI acceptance on tmp_pilot (PO decision) — 2026-11-09

**Date:** 2026-11-09
**Base HEAD:** `243fe91c805d3614d4a5282b37d01e5dff672ba0` (`master`)
**Status:** VERIFYING — automated already PASS; GUI app OPEN on `tmp_pilot`; **awaiting PO confirmation**; **no commit / no push**
**Pilot DB:** `tmp_pilot` Flyway **V57 → V59** (V58 schema + V59 seed) after mandatory backup

### Environment decision (product owner)
- GUI acceptance uses existing `tmp_pilot` (`tmp-stage5-pg:55432`); separate `tmp_col_acceptance` not required.
- Approved applying pending Reference Data migrations V58/V59.
- Orders/inventory cleanup authorized only when necessary — **not performed** for COL-030A catalog UI review.
- Users, roles, permissions, catalogs and system settings protected.

### Safety / migrate
- Backup: `C:\Users\1\AppData\Local\TMP-Pilot\backups\tmp_pilot_20261109_161711.dump` (319211 bytes); TOC OK; manual restore-check into `tmp_pilot_restore_check` OK (flyway_count=57, security/warehouse/production present); temp DB dropped; `tmp_pilot` unchanged until migrate.
- Pending chain inspected: only V58 then V59 (CREATE SCHEMA/tables + 860/245 seed + matching OFF); no DROP/TRUNCATE.
- Applied via `scripts/pilot/run-tmp-pilot.ps1 -ApplyMigrations`.
- Post-check: colors=860, mappings=245, matching=false; users=3, roles=3, orders=8, order_items=19, stock_positions=78 (unchanged).

### Docs
- Implementation Plan §4.1/§4.3/§10 risk + COL-030*/COL-050 GUI DB notes; Stage Manifest; WORK-QUEUE; STATUS; VERIFICATION-LOG updated for `tmp_pilot` GUI protocol.

### App
- Packaged `TMP.exe` (COL-030A code) launched; PIDs 36096 / 27644 left OPEN for PO inspection of «Справочники → Цвета → Цвета TMP».

---

## COL-030A — Reference Data JavaFX UI («Цвета TMP») — 2026-11-09

**Date:** 2026-11-09
**Base HEAD:** `243fe91c805d3614d4a5282b37d01e5dff672ba0` (`master`, COL-022B)
**Status:** VERIFYING — automated checks PASS; manual GUI BLOCKED (`tmp_col_acceptance` отсутствует); **no commit / no push**
**Pilot DB:** untouched (`tmp_pilot` remains Flyway V57)

### Delivered
- Navigation: Capability `reference.nav.colors` / view `reference.view.colors` under «Справочники» (order 70); shell icon palette; `UiShellScreens.REFERENCE_COLORS`; MainWindow permission mapping; bootstrap wiring of `ReferenceColorsViewModel`.
- Screen COL-030A only: FXML + Controller + ViewModel + Dialogs + Messages — вкладка «Цвета TMP», поиск по коду, фильтр Активные/Архив/Все, создать / архивировать / восстановить; switch автосопоставления с confirm + `reference.color-setting.edit`.
- Archive: `getArchiveImpact` before confirm; restore warning that mappings are not auto-reactivated.
- Permissions UI: `reference.color.view` visibility; `reference.color.edit` gates create/archive/restore; setting permission gates switch; server-side auth unchanged.
- Cycle break: `@Lazy` on public API interfaces when constructing `ReferenceDataCapability` (final Default* services cannot be CGLIB-proxied).
- No SO7 mappings tab / unfinished controls (COL-030B). No JDBC from UI. No V58/V59 / OM / Warehouse / Production / STXT / tmp_pilot changes.

### New production files (5)
- `ReferenceColorsViewModel.java`, `ReferenceColorsController.java`, `ReferenceColorsDialogs.java`, `ReferenceColorsMessages.java`, `reference-colors.fxml`

### Out of scope (preserved)
COL-030B «Сопоставления СО7»; COL-040*; import-color resolution UI; physical delete; editable code after create; combination catalog.

---

## COL-022B — Import resolution API — 2026-11-09

**Date:** 2026-11-09
**Base HEAD:** `af0297d0ddc3ece79d52d48cefaa972db8f5664b` (`master`, COL-022A committed)
**Status:** DONE — `ColorImportResolutionApi` + `DefaultColorImportResolutionService` + bootstrap permission parity test; **no commit / no push**
**Pilot DB:** untouched (`tmp_pilot` remains Flyway V57)

### Delivered
- Public API: `ColorImportResolutionApi` — `isAutomaticMatchingEnabled()`, `resolveSourceTexts(texts)`, `listActiveColors()`, `composePair(inside, outside)`, `canSaveGlobalMappings()`.
- DTOs: `SourceColorResolution` (`MATCHED` / `MAPPING_INACTIVE` / `NO_MAPPING` + optional pair), `ResolvedColorPair` (ids, codes, displayColor via `ColorPairComposition`).
- Application: `DefaultColorImportResolutionService` — §15.2 via `ReferenceImportAccessPolicy`; batch resolve with one mappings scan + one colors scan; no DB mutations; blank/null source texts rejected; active mapping + two active colors required for MATCHED.
- Capability: sixth public service `ColorImportResolutionApi`; AutoConfiguration wiring.
- Bootstrap composition: `ReferenceImportPermissionSetConsistencyTest` — `ReferenceImportAccessPolicy.ORDER_IMPORT_PERMISSION_IDS` equals OM confirm permissions.
- Tests: `DefaultColorImportResolutionServiceTest` (11), `DefaultColorImportResolutionServiceIT` (12), capability/permission registration updates.

### Out of scope (preserved)
COL-030* UI; COL-040* OM contract / import orchestration; V58/V59; OM / Warehouse / Production / STXT; `tmp_pilot`.

---

## COL-022A — Global matching setting — 2026-11-09

**Date:** 2026-11-09
**Base HEAD:** `4174ed7d554832c913db54a44e2a3b0e3f7d691c` (`master`, COL-021B committed)
**Status:** DONE — `ColorMatchingSettingApi` + `DefaultColorMatchingSettingService` + `ReferenceImportAccessPolicy`; **no commit / no push**
**Pilot DB:** untouched (`tmp_pilot` remains Flyway V57)

### Delivered
- Public API: `ColorMatchingSettingApi` with nested `ColorMatchingSettingDto` — `getAutomaticMatchingSetting()`, `setAutomaticMatchingEnabled(enabled, expectedVersion)`.
- Domain/persistence: `ColorMatchingSettingRepository` (+ nested singleton `ColorMatchingSetting`, optimistic-lock exception) and `JdbcColorMatchingSettingRepository` over `reference.color_matching_settings` (id=1); no migrations.
- Application: `DefaultColorMatchingSettingService` — read via `ReferenceImportAccessPolicy` (§15.2); mutation only with `reference.color-setting.edit`; actor from session; clear version-conflict error; seed default OFF preserved.
- Security: `ReferenceImportAccessPolicy` — `reference.color.view` **or** full five OM import permission strings (no Maven dependency on OM); incomplete subset (e.g. only `order.order.create`) denied.
- Capability: fifth public service `ColorMatchingSettingApi`; AutoConfiguration wires repository, policy, service.
- Tests: `ReferenceImportAccessPolicyTest` (5), `DefaultColorMatchingSettingServiceTest` (5), `DefaultColorMatchingSettingServiceIT` (7), capability/permission registration updates.

### Out of scope (preserved)
COL-022B `ColorImportResolutionApi` / resolveSourceTexts; UI; order-import coordination; V58/V59; OM / Warehouse / Production / STXT; `tmp_pilot`.

---

## COL-021B — SO7 mappings application API — 2026-11-09

**Date:** 2026-11-09
**Base HEAD:** `edec66393901c38170827538a63bc977f297a183` (`master`)
**Status:** DONE — public `So7ColorMappingQueryApi` / `So7ColorMappingCommandApi` + `DefaultSo7ColorMappingService`; **no commit / no push**
**Pilot DB:** untouched (`tmp_pilot` remains Flyway V57)

### Delivered
- Public API (`com.tmp.reference.api`): `So7ColorMappingDto` (+ nested `ActiveFilter`), `So7ColorMappingQueryApi` (`listMappings`), `So7ColorMappingCommandApi` (`createMapping`, `updateMappingPair`, `setMappingActive`, `deleteMapping`, `saveMappingsFromImport`), `ImportMappingSaveReport` (Candidate / Entry / Result §11).
- Application: `DefaultSo7ColorMappingService` — server-side `reference.color.view` / `reference.color-mapping.edit` before repository access; actor from `AuthenticationService.currentSession()`; active-color validation on create/update/activate; duplicate key message «Сопоставление для этого текста уже существует»; optimistic version checks; DTO-only boundary with computed pair codes / display color.
- `saveMappingsFromImport`: one Reference Data TX; per-key results SAVED / NOT_SAVED_MAPPING_EXISTS / NOT_SAVED_CONFLICT_IN_IMPORT / NOT_SAVED_COLOR_INACTIVE / NOT_SAVED_INVALID_SOURCE; never overwrites; UNIQUE race → EXISTS; technical failure rolls back all.
- Physical `deleteMapping` frees normalized source key; catalog color archive/restore path unchanged (no auto-reactivation of mappings).
- Capability: `ReferenceDataCapability` contributes four public services; wiring in `ReferenceDataAutoConfiguration`.
- Tests: `DefaultSo7ColorMappingServiceTest` (9), `DefaultSo7ColorMappingServiceIT` (11), capability/permission registration updates.

### Out of scope (preserved)
COL-022* matching setting / import resolution; UI; STXT; automatic matching; V58/V59; OM / Warehouse / Production; `tmp_pilot`.

---

## COL-020B — Color catalog application API — 2026-11-09

**Date:** 2026-11-09
**Base HEAD:** `798ce1b8461eeaccf0baf0286389728becd56f58` (`master`)
**Status:** DONE — public `ColorCatalogQueryApi` / `ColorCatalogCommandApi` + `DefaultColorCatalogService`; **no commit / no push**
**Pilot DB:** untouched (`tmp_pilot` remains Flyway V57)

### Delivered
- Public API (`com.tmp.reference.api`): `ColorDto` (+ nested `ActiveFilter`), `ColorCatalogQueryApi` (`listColors`, `getArchiveImpact`), `ColorCatalogCommandApi` (`createColor`, `archiveColor`, `restoreColor`).
- Application: `DefaultColorCatalogService` — server-side `reference.color.view` / `reference.color.edit` via `AuthorizationService` before any repository access; actor from `AuthenticationService.currentSession()`; optimistic version check; DTO-only boundary.
- Atomic archive: one `TransactionTemplate` TX archives color then `So7ColorMappingRepository.deactivateByColorId`; returns deactivated count; forced-failure IT proves full rollback. Restore does not reactivate mappings. No physical color deletion / no code mutation.
- Capability: `ReferenceDataCapability` contributes both public services; wiring in `ReferenceDataAutoConfiguration`.
- Tests: `DefaultColorCatalogServiceTest` (10), `DefaultColorCatalogServiceIT` (7), capability/permission registration updates.

### Out of scope (preserved)
COL-021B SO7 mapping APIs; COL-022*; UI; STXT import; automatic matching; V58/V59; OM / Warehouse / Production; `tmp_pilot`.

---

## COL-021A Review Gate CLOSED — 2026-11-09

**Date:** 2026-11-09
**Base HEAD:** `798ce1b8461eeaccf0baf0286389728becd56f58` (`master`)
**Status:** Review Gate CLOSED by product owner; COL-021A remains DONE without code correction
**Decision:**
- Physical deletion of TMP catalog colors is prohibited.
- Physical deletion of SO7 mappings is explicitly permitted by TMP-SPEC-015 §6.4, §14.2 and §17.
- Keep the existing COL-021A implementation; no correction to the previous commit is required.
- COL-020B authorized READY → start; later COL tasks not authorized.
**Pilot DB:** untouched (`tmp_pilot` remains Flyway V57)

---

## COL-021A — SO7 mappings domain and persistence — 2026-11-09

**Date:** 2026-11-09
**Base HEAD:** `759b1d8891777a484ec347406764a9720fa222f7` (`master`)
**Status:** DONE — `So7ColorMapping` aggregate + JDBC repository over `reference.so7_color_mappings`; **no commit / no push**
**Pilot DB:** untouched (`tmp_pilot` remains Flyway V57)

### Delivered
- Domain: `So7ColorMapping` (create / updatePair / activate / deactivate / rehydrate; §6.1 source rules; nested `InvalidSourceException`, `DuplicateSourceKeyException`, `OptimisticLockConflictException`); reuses `So7SourceKey` and `ColorId`.
- Domain helper: `ColorPairComposition.compose` (§6.3 — same code collapses; else `inside/outside`).
- Port: `So7ColorMappingRepository` — `insert`, `update` (no source mutation), `findById` / `findBySourceKey`, `search(activeFilter, searchText)`, `deactivateByColorId`, `countActiveByColorId`, `delete` (physical; frees source key).
- Persistence: `JdbcSo7ColorMappingRepository` — UNIQUE `source_key` → `DuplicateSourceKeyException`; FK → `IllegalArgumentException`; version mismatch → `OptimisticLockConflictException`; search joins catalog codes.
- Wiring: `ReferenceDataAutoConfiguration` registers `So7ColorMappingRepository` when `JdbcTemplate` present.
- Tests: `ColorPairCompositionTest`, `So7ColorMappingTest`, `JdbcSo7ColorMappingRepositoryIT` (seed 245, insert/dup key, FK, search, optimistic lock, bulk deactivate, physical delete) on Testcontainers + V58/V59.

### Out of scope (preserved)
COL-020B/021B application APIs; UI; import; automatic matching; migrations; OM / Warehouse / Production; `tmp_pilot`.

---

## COL-020A — Color catalog domain and persistence — 2026-11-09

**Date:** 2026-11-09
**Base HEAD:** `ec888b254a59e53ac96141288fb191b44d9ca05f` (`master`)
**Status:** DONE — Color aggregate + JDBC repository over `reference.colors`; **no commit / no push**
**Pilot DB:** untouched (`tmp_pilot` remains Flyway V57)

### Delivered
- Domain: `ColorId`, `Color` (create / archive / restore / rehydrate; §5.2 code rules; nested `InvalidCodeException`, `DuplicateCodeException`, `OptimisticLockConflictException`); reuses `ColorCodeKey`.
- Port: `ColorRepository` — `insert`, `update` (no code mutation), `findById` / `findByCode` / `findByCodeKey`, `search(activeFilter, searchText)`; no delete API.
- Persistence: `JdbcColorRepository` — INSERT full row; UPDATE only `active`/`version`/`updated_at`/`updated_by`; UNIQUE `code_key` → `DuplicateCodeException`; version mismatch → `OptimisticLockConflictException`.
- Wiring: `ReferenceDataAutoConfiguration` registers `ColorRepository` when `JdbcTemplate` present; `spring-boot-starter-jdbc` added to module pom.
- Tests: `ColorTest` (approved codes, invalid rules, archive/restore); `JdbcColorRepositoryIT` (seed 860, insert/dup, search filters, optimistic lock) on Testcontainers + V58/V59.

### Out of scope (preserved)
COL-020B application APIs; COL-021A mappings; UI; SO7; Security beyond existing; migrations; OM / Warehouse / Production; `tmp_pilot`.

---

## COL-023 — Security — 2026-11-09

**Date:** 2026-11-09
**Base HEAD:** `67e940112242ac25b5ee07f0b1614b65d7c710e6` (`master`)
**Status:** DONE — four `reference.*` permissions + Security Administrator ensure + «Справочники»; **no commit / no push**
**Pilot DB:** untouched (`tmp_pilot` remains Flyway V57)

### Delivered
- `ReferenceDataPermissions` / `ReferenceDataPermissionCatalog`: exactly four PermissionId codes in TMP `area.resource.action` format (hyphen allowed): `reference.color.view`, `reference.color.edit`, `reference.color-mapping.edit`, `reference.color-setting.edit`.
- `ReferenceDataCapability` contributes the four `PermissionDescriptor`s (owner Capability `reference`); no navigation / views / public services yet (deferred to COL-030A+).
- `ReferenceDataAdminNavigationAccessEnsure` (bootstrap): on `PlatformStartedEvent` grants all four codes to system role **Security Administrator** via `SystemRolePermissionEnsureService` (idempotent); uses stable string codes only — no compile-time dependency on `com.tmp.reference.security` (ArchUnit COL-010).
- `PermissionNamespaceGroup`: namespace `reference` → display «Справочники», known order after `production`.
- Tests: catalog/capability unit tests; bootstrap ensure unit test; UI namespace grouping test.

### Out of scope (preserved)
COL-020A+ domain/API/UI/import; new roles; Security model changes; OM / Warehouse / Production; STXT; V58/V59; `tmp_pilot`.

---

## COL-011 — Initial data — 2026-11-09

**Date:** 2026-11-09
**Base HEAD:** `67e940112242ac25b5ee07f0b1614b65d7c710e6` (`master`)
**Status:** DONE — V59 seed 860/245/OFF + Java key normalization; **no commit / no push**
**Pilot DB:** untouched (`tmp_pilot` remains Flyway V57)

### Delivered
- Flyway `V59__reference_colors_initial_data.sql` generated from the approved Excel (sheets «Цвета TMP» / «Сопоставления СО7»).
- Exactly **860** active colors (639 RAL + 219 lamination + `Белый` + `00`) with preserved spelling, `code_key` = `ColorCodeKey.of(code)`, UUID via `gen_random_uuid()`, `ON CONFLICT (code_key) DO NOTHING`.
- Exactly **245** active SO7 mappings; `source_key` = `So7SourceKey.of(source_text)`; inside/outside resolved by catalog `code_key` (Excel numeric IDs unused); `ON CONFLICT (source_key) DO NOTHING`.
- `reference.color_matching_settings` singleton `(1, FALSE)` — automatic matching OFF.
- Domain helpers `ColorCodeKey` / `So7SourceKey` (Locale.ROOT; SPEC-015 section 6.2 trim/collapse/upper); unit + Testcontainers consistency tests for the full approved dataset.
- Schema Flyway test pinned to target `58` so empty-schema assertions remain valid alongside V59.

### Integrity proven
860 unique `code_key`; 245 unique `source_key`; 0 orphan FKs; all Excel inside/outside pairs match; 33 slash sources (example `RAL7016/30` maps to `RAL7016|30`); no `Без цвета` mapping; replay of V59 INSERT blocks does not duplicate or overwrite user edits.

### Out of scope (preserved)
COL-023+ security/CRUD/UI/import; OM / Warehouse / Production; STXT parser; V58; Excel file; `tmp_pilot`.

---

## COL-011 — Initial data — 2026-11-09

**Date:** 2026-11-09
**Base HEAD:** `67e940112242ac25b5ee07f0b1614b65d7c710e6` (`master`)
**Status:** DONE — V59 seed 860/245/OFF + Java key normalization; **no commit / no push**
**Pilot DB:** untouched (`tmp_pilot` remains Flyway V57)

### Delivered
- Flyway `V59__reference_colors_initial_data.sql` generated from approved Excel `TMP_Цвета_и_сопоставления_СО7_согласовано.xlsx` (sheets «Цвета TMP» / «Сопоставления СО7»).
- Exactly **860** active colors (639 RAL + 219 lamination + `Белый` + `00`) with preserved spelling, `code_key` = `ColorCodeKey.of(code)`, UUID via `gen_random_uuid()`, `ON CONFLICT (code_key) DO NOTHING`.
- Exactly **245** active SO7 mappings; `source_key` = `So7SourceKey.of(source_text)`; inside/outside resolved by catalog `code_key` (Excel numeric IDs unused); `ON CONFLICT (source_key) DO NOTHING`.
- `reference.color_matching_settings` singleton `(1, FALSE)` — automatic matching OFF.
- Domain helpers `ColorCodeKey` / `So7SourceKey` (Locale.ROOT; §6.2 trim/collapse/upper); unit + Testcontainers consistency tests for the full approved dataset.
- Schema Flyway test pinned to target `58` so empty-schema assertions remain valid alongside V59.

### Integrity proven
860 unique `code_key`; 245 unique `source_key`; 0 orphan FKs; all Excel inside/outside pairs match; 33 slash sources (e.g. `RAL7016/30т → RAL7016|30`); no `Без цвета` mapping; replay of V59 INSERT blocks does not duplicate or overwrite user edits.

### Out of scope (preserved)
COL-023+ security/CRUD/UI/import; OM / Warehouse / Production; STXT parser; V58; Excel file; `tmp_pilot`.

---

## COL-010 — Module and schema — 2026-11-08

**Date:** 2026-11-08
**Base HEAD:** `0069b20a5b0466c202e82c9b545123c3069b9270` (`master`)
**Status:** DONE — module skeleton + V58 schema + ArchUnit; **no commit / no push**
**Pilot DB:** untouched (`tmp_pilot` remains Flyway V57)

### Delivered
- Maven module `tmp-reference-data` (`com.tmp.reference`), wired into root reactor / dependencyManagement.
- Minimal Capability `reference` via `ReferenceDataCapability` + `ReferenceDataAutoConfiguration` (no permissions / navigation / public services yet).
- Flyway `V58__reference_colors_schema.sql`: schema `reference`; tables `colors`, `so7_color_mappings`, `color_matching_settings` per TMP-SPEC-015 §16.1–§16.3 (UUID PKs, `code`/`code_key` VARCHAR(31), `source_*` VARCHAR(64), FK `ON DELETE RESTRICT`, singleton settings `id=1`); no seed data.
- Bootstrap depends on `tmp-reference-data`; Capability discovered at Spring start (`discovered=7` with sample diagnostics).
- ArchUnit `ReferenceDataArchitectureTest` + negative suite; incidental Stage 5 rule tweak excluding bootstrap composition from strict Order public-API rule (pre-existing `OrderAdminNavigationAccessEnsure` → `OrderManagementPermissions`).

### Out of scope (preserved)
COL-011+ seed/services/UI/security; OM / Warehouse / Production production code; STXT parser; pilot DB migrations.

---

## COL-005 — Finalize Reference Data / Colors Architecture and Implementation Plan — 2026-11-08

**Date:** 2026-11-08
**Base HEAD:** `d29a4fcdc9299758fecfb4dbc3bcee9aaedfeaa1` (`master`)
**Status:** DONE — documentation only; no Java / FXML / SQL / Maven / DB changes; **no commit / no push**

### Inputs
COL-000 audit (READY WITH CONDITIONS); product-owner decisions Q-01 … Q-07 and Q-05-bis (final, 2026-11-08).

### Delivered
- ADR-039 «Reference Data Capability Architecture» — Accepted; ADR registry v1.24 (matrix, history, related documents).
- TMP-SPEC-015 v1.0 Accepted (`Reference book/Colors/TMP-Reference-Data-Colors-Specification.md`): ownership, syntax, immutable codes without deletion, case-insensitive uniqueness, Java key normalization, unified dialog incl. override of matched lines, «Проверить цвета», `Без цвета` ≠ `00`, OM color-constraint validation before preview, post-confirm mapping save in separate TX, `reference.*` permissions, schema V58/V59, acceptance `COL-AC-01…33`, test-data transition (Q-01).
- Implementation Plan v1.0: 19 governance-sized tasks COL-010 … COL-060B with scope / forbidden / acceptance / verification / GUI / DB impact; GUI acceptance protocol on isolated `tmp_col_acceptance`.
- OM Spec v1.12 (§27.6 note, §28.5); Warehouse Spec v1.20 (§4, §15.1.1 clarification).
- Stage Manifest `stages/STAGE-COL-REFERENCE-DATA-COLORS.md`; WORK-QUEUE COL section; STATUS; CONTEXT-MAP.

### Decisions taken within documentation scope
- Color code max length 31 so that an `inside/outside` pair always fits OM `color ≤ 64`.
- OM exposes an additive read-only color-constraint contract in `com.tmp.order.api.imports` (OM public API cannot depend on OM domain; UI must not duplicate rules; `OrderImportValidator` untouched).
- Import-access rule (`reference.color.view` OR full five-permission import set) checked by string `PermissionId` in Reference Data; consistency test in bootstrap.
- Acceptance scenarios renamed `COL-AC-nn` to avoid collision with task IDs.

### Preserved
All production code, migrations, databases (`tmp_pilot` V57), accepted ADR-001…038, COL-000 audit file; no data deleted.

---

## Warehouse Print A4 Landscape MediaBox Corrective (P1) — 2026-11-06

**Date:** 2026-11-06
**Base HEAD:** `f391aaed86874a3c54bbb41d8a5679d316c8a0d9`
**Status:** CODE DONE — focused print tests PASS (26); Checkstyle/SpotBugs 0; package rebuilt with `WarehouseTransferLandscapePdfExport`; pilot V57 read-only; **no commit / no push**
**Manual acceptance:** PENDING — user must print via packaged app selecting Microsoft Print to PDF and confirm MediaBox ≈ 841.89×595.28

### Confirmed root cause
Microsoft Print to PDF (and similar virtual PDF drivers) ignore JavaFX/`OrientationRequested.LANDSCAPE` and emit portrait MediaBox `595.32×841.92` even when JobSettings report landscape. Prior landscape JobSettings-only fix was insufficient for PDF acceptance.

### Delivered
- After native print dialog: `requireA4LandscapeLayout` verifies printable width > height; refuses silent portrait
- PDF virtual printers: export real A4 landscape PDF (MediaBox long×short edge) via `WarehouseTransferLandscapePdfExport` after dialog (FileChooser); no driver spool
- Physical printers: same verified landscape `PageLayout` passed to every `printPage`
- Focused tests: dialog cancel, printer switch, PDF export MediaBox, both document kinds, seven headers, unsupported landscape error

### Preserved
Warehouse business commands; Flyway; pilot data; History/session uncommitted work; Windows print dialog; no commit/push

---

## Warehouse Print Forms — A4 Landscape — 2026-11-06

**Date:** 2026-11-06
**Base HEAD:** `f391aaed86874a3c54bbb41d8a5679d316c8a0d9`
**Status:** SUPERSEDED for PDF MediaBox by P1 corrective same day — JobSettings LANDSCAPE alone does not fix Microsoft Print to PDF MediaBox

### Delivered
- JavaFX `PrinterJob` forced to A4 `LANDSCAPE` before native dialog and re-asserted after dialog
- Column weights redistributed for landscape readability (Артикул/Наименование wider; Размер/Количество fully visible)
- Pagination budget lowered for reduced landscape height (`DEFAULT_ROW_UNITS_PER_PAGE=12`, `NAME_CHARS_PER_LINE=44`)
- Both picking and return forms share the same landscape path (active + historical)

### Preserved
History search/Заказ column; Windows print dialog confirm/cancel; session lifecycle; no Flyway; no pilot writes

---

## Warehouse History Search / Print Layout Corrective — 2026-11-05

**Date:** 2026-11-05
**Base HEAD:** `f391aaed86874a3c54bbb41d8a5679d316c8a0d9`
**Status:** CODE DONE — focused tests PASS; static analysis PASS; fast package PASS; pilot `tmp_pilot` V57 untouched (read-only check); **no commit / no push**

### Root cause
History search matched only persisted `warehouse_operations.origin_order_numbers` (Production Release consumption). Transfer SEND/RETURN order numbers are composition-resolved via Demand/MR links and were available to printing but not to History search/display.

### Delivered
- Server-side History search: composition reverse lookup `findDocumentIdsByOrderNumberSearch` + OR match on transfer document ids in `JdbcWarehouseHistoryReadQuery`
- History enrichment of `originOrderNumbers` for transfer rows via existing `TransferDocumentOrderReferenceQuery` (batch, no N+1)
- History UI column «Заказ»; «Основание» remains document-focused
- Print column weights + non-wrapping headers so «Количество» fits
- Historical reprints: «Дата документа» + «Дата операции» from History `occurredAt`; active prints do not invent operation time

### Preserved
Uncommitted printing/session-lifecycle changes; Windows printer dialog; no Flyway; no pilot writes

---

## Warehouse Optional Resupply Waiver (ADR-038) + Pilot V57 — 2026-11-02

**Date:** 2026-11-02
**Base HEAD:** `232578a5440fa114f633c43a35cfd0fcbbaef6be`
**Status:** DONE — implementation + focused tests + package + direct `tmp_pilot` V57; **no commit / no push**

### Delivered
- Flyway V57: `transfer_document_settlement.resupply_required` (default true) + `warehouse_demand_resupply_waivers` ledger
- Reject command/UI checkbox «Повторная подача материалов требуется» (default CHECKED); UNCHECKED waives attributable linked quantities in reject TX
- Demand derivation: `remaining = required − received − waived`; status `RESUPPLY_WAIVED`; supply tasks/prepare respect waived remaining
- Concurrency: Demand FOR UPDATE + reserve other ACTIVE linked quantities so `received + waived ≤ required`
- Focused tests PASS; package PASS; pilot backup + V56→V57 SUCCESS; normal startup Flyway off

### Preserved
Uncommitted Warehouse Spec 1.19 / ADR-038 amendment docs; `tmp_gui_stage5` V54 untouched

---

## Repeated Material Requests Phase 2 — JavaFX UX / Workbench Presentation — 2026-11-02

**Date:** 2026-11-02
**Base HEAD:** `908de7b432a8929866374e5090451775ac1d26d9`
**Status:** CODE DONE — Phase 1 preserved in working tree; focused UI tests PASS (43); package PASS; no commit / no push

### Delivered
- Step 1 per-position «Повторно» checkbox; max = requestable (OFF) / orderedQuantity (ON)
- Zero normal requestable rows remain visible for eligible IN_PRODUCTION / PARTIALLY_RELEASED items
- Prepare sends Phase 1 `repeatedRequest` + explicit qty; STANDARD unchanged for counted
- Step 2 shows persisted product request kind; submit confirmation for REPEATED only
- Workbench «Запросы материалов»: optional second line `Повторно: N изд. (M запросов)` from Phase 1 coverage API
- Parent M = sum of per-source-item repeated request counts (not unique MR documents)

### Out of scope
Warehouse rule changes; V56 on pilot/stage; reject-after-receipt preference; Production/Demand cancellation integration; commit/push

---

## Repeated Material Requests Phase 1 — Domain / Persistence / Application API — 2026-11-02

**Date:** 2026-11-02
**Base HEAD:** `908de7b432a8929866374e5090451775ac1d26d9`
**Status:** CODE DONE — V56 created (not applied to pilot/stage); focused tests PASS (100); package PASS; no commit / no push

### Delivered
- `product_request_kind` on `production.material_requirement_source_items` (COUNTED / REPEATED / LEGACY_EXCLUDED)
- Backfill: TRUE→COUNTED, FALSE→LEGACY_EXCLUDED; never REPEATED
- Prepare/submit paths for REPEATED (1..orderedQuantity; bypass normal coverage; STANDARD explicit qty)
- Coverage API: unchanged `submittedProductCoverage`; added `repeatedSubmittedProductQuantity` / `repeatedSubmittedRequestCount`
- Warehouse untouched

### Out of scope (Phase 2)
Checkbox UX, submit confirmation dialog, Workbench «Повторно» presentation

---

## Stage 3 — Material Requests Column Width Polish — 2026-11-02

**Date:** 2026-11-02
**Base HEAD:** `1f5f7a626564d12ead851ea53ae7c95d3f855eef`
**Status:** CODE DONE — layout-only; focused UI tests PASS; package PASS; no DB writes; no commit / no push

### Change
- `COL_MATERIAL_REQUESTS` 140/155/180 → **175/185/195** (FXML aligned)
- Flex secondary absorbs the reduction; narrow windows keep horizontal scroll
- Coverage values/tooltips/business logic unchanged

---

## Stage 3 — Material Request Coverage Column Label Correction — 2026-11-02

**Date:** 2026-11-02
**Base HEAD:** `1f5f7a626564d12ead851ea53ae7c95d3f855eef`
**Status:** CODE DONE — presentation-only; focused tests PASS; package PASS; pilot launched; no commit / no push

### Change
- Cell label `Первично: X/Y` → `Учтено: X/Y`
- Russian explanatory tooltip: X = cumulative submitted MR product coverage (not unique physically supplied products)
- Authoritative coverage API/calculation unchanged; no repeated-request classification

---

## Stage 3 — Production Workbench Material Request Coverage Column — 2026-11-02

**Date:** 2026-11-02
**Base HEAD:** `1f5f7a626564d12ead851ea53ae7c95d3f855eef`
**Status:** CODE DONE — focused UI tests PASS; package pending/done in VERIFICATION-LOG; pilot/stage DBs read-only only; no Flyway; no commit / no push

### Authoritative source
- `ProductionApplicationApi.getMaterialRequirementProductCoverage` → `submittedProductCoverage` / `orderedQuantity`
- SQL: SUM(`requested_product_quantity`) for SUBMITTED + `counts_toward_product_coverage=TRUE` (once per MR source item, not per material line)
- Display X/Y uses historical submitted coverage, not `requestableProductQuantity`

### UI
- TreeTable column «Запросы материалов»: `Первично: X/Y` or `—`
- Parent aggregates child submitted/ordered sums
- No repeated-request fabrication (classification absent)

### Out of scope
Repeated-request checkbox/workflow; eligibility redesign; DB writes; commit/push

---

## Stage 3 — Production Workbench Responsive Column Width Fix — 2026-11-02

**Date:** 2026-11-02
**Base HEAD:** `067d51a90fc56a21fdca4a2915ef41f26d8b55c1`
**Status:** CODE DONE — focused layout FX tests PASS; package PASS; pilot/stage DBs untouched; no Flyway; no commit / no push

### Root cause
`UNCONSTRAINED_RESIZE_POLICY` with fixed preferred widths (~940 px) left large empty trailing space; numeric column maxWidth 88 truncated headers.

### Fix
- Keep UNCONSTRAINED; flex leftover width into «Изделие / Заказчик» via width listener (Warehouse Stocks pattern)
- Widen Количество / Изготовлено / Осталось / Состояние prefs so headers remain readable
- Identity stays compact; checkbox comfortable; gutter reserved for scrollbar / future materials column

### Out of scope
Materials-request column; business rules; DB; commit/push

---

## Stage 3 — Production Workbench Table UX Polish — 2026-11-02

**Date:** 2026-11-02
**Base HEAD:** `6c171831681cdf29edc4534bfe372aaf27805a3c`
**Status:** CODE DONE — focused UI tests PASS; package pre-integration-test PASS; pilot/stage DBs untouched; no Flyway; no commit / no push

### Implemented (UI-only)

- Status presentation aligned with Orders: bright `tmp-status-dot-*` + caption via `OperationalStatusIndicator`
- `NOT_ACCEPTED` / missing item state label → **«Ожидает производства»** (presentation-only; backend enums unchanged)
- Scoped `tmp-production-workbench.css` on LEVEL 1 `TreeTableView`: visible row/column separators, darker header preserved, order pastel orange / item pastel blue full-row tint, soft-green selection override
- Column width reallocation (wider checkbox + secondary; narrower qty/released/remaining; status fits dot+label); `UNCONSTRAINED` resize leaves spare width for future «Запросы материалов»
- Tooltips on identity/secondary/status; numeric columns not truncated via tooltip ellipsis path

### Out of scope

- Material-request column; business rules; DB/Flyway; commit/push; pilot GUI automation

---

## P1-4 — Durable Warehouse Consumption Traceability — 2026-10-30

**Date:** 2026-10-30
**Base HEAD:** `ccdea1454493e59d1c5ead4f518955d64752b19c`
**Status:** CODE DONE — focused tests PASS; package pre-integration-test PASS; pilot/stage DBs untouched; Flyway V55 created but NOT applied to pilot/stage; no commit / no push

### Implemented (Variant A)

- Warehouse public `ConsumptionOrigin` + optional origin on `ConsumptionCommand`
- Persist origin on `warehouse.warehouse_operations` (Flyway V55); History projects order + release
- Production Release DRAFT id/number available before consume; stamps origin in same ADR-036 TX
- Customer order number from OM Public Query (`CustomerOrderNumberQueryPort`); single-order per release call
- UI Склад → История column «Основание» (`Заказ N · Выпуск PRODUCTION-RELEASE-…`)

### Multi-order note

Release API is single-order; multi-order UI loops `releaseProducts` per order — no shared multi-order consumption, no first-order inventing.

### Out of scope

- Pilot/stage migration or business ops; commit/push; RETURN direction UI fix

---

## Pilot — Material Request Draft Lifecycle & UI FIX — 2026-10-29

**Date:** 2026-10-29
**Base HEAD:** `689e4a8fd073e87d21b1e179443a7a7c526cd122`
**Status:** CODE DONE — focused tests PASS; pilot/stage DBs untouched; no Flyway; no commit / no push

### Implemented

- Whole-draft **Сохранить**: `saveMaterialRequirementDraftQuantities` (atomic multi-line, same `requirementId`, optimistic version)
- **Отправить на склад** flushes current editor quantities then submits
- Cancel/X on provisional (never-saved) prepare DRAFT → physical `deleteMaterialRequirementDraft`
- Physical DRAFT delete API/repo (no DISCARDED status); refuses SUBMITTED / submission artifacts
- Draft list: order / positions / products columns; double-click open; **Удалить черновик** with confirm
- Existing pilot orphan drafts left unchanged for manual cleanup after acceptance

### Out of scope

- SUBMITTED requirement cancellation; pilot data deletion; commit/push

---

## B3-MA-13-02-FIX1 — Controlled V54 + pilot backfill — 2026-10-20

**Date:** 2026-10-20
**Base HEAD:** `88ba6700a20ba84db5cf7ee6bf96679b4afa0035`
**Status:** PARTIAL — V54 on stage+pilot; pilot backfill DONE; manual GUI PENDING; no commit / no push

### Deployment

- Backups verified (stage + pilot; outside Git)
- Stage: `run-tmp-package.ps1` → Flyway V54; data counts unchanged; no backfill
- Pilot: `run-tmp-pilot.ps1 -ApplyMigrations` → V54; then prepared backfill SQL once
- Pilot orders: 26106009→2026-11-03, 26106066→2026-11-09, 26106063→2026-11-12; created_at preserved
- Normal pilot launch without `-ApplyMigrations` PASS (connects as `tmp_pilot_app`)

---

## B3-MA-13-02-FIX1 — Persist and Display Order Manufacturing Date — 2026-10-19

**Date:** 2026-10-19
**Stage:** Post-closure Order Management / Pilot UX corrective
**Base HEAD:** `88ba6700a20ba84db5cf7ee6bf96679b4afa0035`
**Status:** PARTIAL — code/tests/package DONE; shared DBs NOT modified; no commit / no push

### Implemented

- Flyway **V54**: `orders.ready_date DATE NULL` + `order_create_payload.ready_date DATE NULL`
- Domain `CustomerOrder.readyDate`; `OrderCreatePayload` / import confirm per-order mapping
- API: `OrderDto` / `OrderWorklistRowDto` expose `readyDate` independently of `createdAt`
- UI Order List column order + Order Details read-only dates; NULL → «—»
- Pilot backfill script prepared (not executed): `scripts/reconciliation/B3-MA-13-02-FIX1-pilot-ready-date-backfill.sql`
- Blocker `BLK-B3-MA-13-02-FIX1-MANUFACTURING-DATE-PERSISTENCE` RESOLVED (ops deployment remains)

### Multi-order STXT

Parser already associated `readyDate` per order block → one `OrderImportBatch` per order; import now persists each batch’s own date. Regression: two orders / distinct dates.

### Out of scope this task

- Applying V54 to stage/pilot; executing backfill; reimport; commit/push

---


## B3-MA-13-01 — Isolated Pilot Database, Backup and Safe Packaged Launch — 2026-10-16

**Date:** 2026-10-16
**Stage:** Post-closure infrastructure / Pilot environment
**Base HEAD:** `8865559128860e131604c58d36aa8ce6ca46dbb3`
**Status:** PARTIAL — infrastructure complete; manual GUI acceptance pending; no commit / no push

### Scope

- Created empty DB `tmp_pilot` + non-superuser role `tmp_pilot_app` on shared container `tmp-stage5-pg` (no clone of `tmp_gui_stage5`)
- Local credentials outside repo: `%LOCALAPPDATA%\TMP-Pilot\credentials.env` (restricted ACL; generated secrets; not printed)
- Pilot launch `scripts/pilot/run-tmp-pilot.ps1` (rejects stage DB / cluster admin; default Flyway migrate OFF; `-ApplyMigrations` for controlled init)
- Backup `scripts/pilot/backup-tmp-pilot.ps1` (binary-safe docker pg_dump -Fc → `%LOCALAPPDATA%\TMP-Pilot\backups`)
- Restore verify `scripts/pilot/verify-tmp-pilot-backup.ps1` (only `tmp_pilot_restore_check`)
- Guide `docs/pilot/PILOT-ENVIRONMENT.md` (RU)
- Fast package rebuild; explicit Flyway init of tmp_pilot to v53; stage fingerprint unchanged

### Out of scope (separate tasks)

- Pilot warehouses/cells, real SuperOkna import, balances, business operations

### Verification

See VERIFICATION-LOG entry (2026-10-16 B3-MA-13-01).

---

## B3-MA-12-CLEANUP — Retire unused legacy Production transfer workflow — 2026-10-15

**Date:** 2026-10-15
**Stage:** Post-closure Production / Warehouse MA
**Base HEAD:** `a21b5d4180c50503f36ee50b0c824979648ea8ac`
**Status:** PASS — no migration; no shared DB mutation; no commit / no push

### Scope

- Removed unused Production Material Transfer Template / logical-transfer / confirm-receipt runtime and Application API (`listLogicalTransfers`, `confirmMaterialReceipt`)
- Removed Spring beans and repositories for template / `ProductionMaterialTransfer`
- Updated ArchUnit rules; public-boundary fixtures now use Warehouse one-line draft/send/receive only
- Retained Warehouse `createTransferDraft` / `sendTransfer` / `receiveTransfer` / `getTransferStatus` / `TransferOperationContext` (shared with document path)
- Retained Flyway tables, history enum values, and `production.receipt.confirm` RBAC permission

### Live workflow preserved

MR Submit → Warehouse Demand → Transfer Documents → Warehouse Tasks → receipt/reject/return → Production release consumption

### Verification

See VERIFICATION-LOG entry (2026-10-15 B3-MA-12-CLEANUP).

---

## Warehouse Tasks final UX fix — route arrow + detail column widths — 2026-10-15

**Date:** 2026-10-15
**Stage:** Stage 3.5 Warehouse / Tasks UI polish
**Base HEAD:** `210cf89cb6a6417f341d6fbc3f2e18f5074eac99`
**Status:** PASS — presentation-only; no migration; no commit / no push

### Scope

- Route arrow: root cause was Label text-overrun (`...`) in a narrow cell with theme 8px padding; replaced with `Text` graphic + zero-padding cell class; empty header; column 36px
- Task details transfer table: wider Артикул/Цвет prefs; tooltips on article/name/color with clear-on-empty; dialog size unchanged (1020×520)

### Verification

See VERIFICATION-LOG entry (2026-10-15 Warehouse Tasks final UX fix).

---

## Warehouse Tasks UX polish + global table borders — 2026-10-14

**Date:** 2026-10-14
**Stage:** Stage 3.5 Warehouse / UI polish (post B3-MA-05 visuals)
**Base HEAD:** `210cf89cb6a6417f341d6fbc3f2e18f5074eac99`
**Status:** PASS — presentation-only; no migration; no commit / no push

### Scope

- Global table separators in `tmp-theme.css`: `-tmp-table-row-separator` / `-tmp-table-column-separator`; horizontal slightly stronger; vertical lighter; selection soft-green preserved
- Warehouse Tasks: kind colored dot + semibold label; narrow route arrow column; Document column removed from table; document shown in task details dialog; column width reallocation + tooltips
- Warehouse row CSS bottom edge aligned to shared row-separator token (stripe rules unchanged otherwise)

### Verification

See VERIFICATION-LOG entry (2026-10-14 Warehouse Tasks UX polish + global table borders).

---

## Stage 7 / Warehouse UI — B3-MA-05 + Warehouse Task Visual Standards + B3-MA-09 UX — 2026-10-14

**Date:** 2026-10-14
**Stage:** 7 Production MA / Warehouse Tasks presentation
**Base HEAD:** `210cf89cb6a6417f341d6fbc3f2e18f5074eac99`
**Status:** PASS — presentation-only; no migration; no commit / no push

### Scope

- B3-MA-05: `TaskRow` return presentation — Откуда «В пути», Куда original source, route «Возврат на: …»; DTO fields unchanged; domain return services untouched
- Warehouse Tasks visuals: dedicated `tmp-warehouse-tasks.css` + `WarehouseTaskVisualStyles`; kind row tint/stripe; role badges via `WarehouseView.productionWarehouse`; status dots NEW/IN_WORK
- B3-MA-09: clear duplicate inline error before post-confirm WARNING (`preparePostConfirmWarning`)

### Verification

See VERIFICATION-LOG entry (2026-10-14 B3-MA-05 / visuals / B3-MA-09).

---# TMP Implementation Log

Новые записи добавляются в начало. История не переписывается.

---


## Stage 7 Production — B3-MA-09-FIX1 Release confirmation auto-resize — 2026-10-14

**Date:** 2026-10-14
**Stage:** 7 Production / Manual Acceptance B3-MA-09-FIX1
**Base HEAD:** `90fa5aceba7b997b85a1a7370beab4f7b15448e8`
**Status:** PASS — confirm dialog auto-grows on material expand; restores compact on collapse unless user resized; no migration; no commit / no push

### Scope

- `ReleaseConfirmPresentation`: extract `createConfirmDialog` / `ConfirmDialogSession`; `ConfirmDialogSizing` expands via `sizeToScene` clamped to 90% of screen visual bounds; collapse restores captured compact height when auto-sized; manual window resize is respected
- Materials `ScrollPane` remains max-bounded (320px); order-group expand scrolls internally; search filter unchanged and does not drive resize
- Focused JavaFX UI tests: `ReleaseConfirmDialogSizingFxTest` (9)
- Out of scope: Release calc/posting, warehouse allocation, aggregation/search logic, other modals

### Verification

See VERIFICATION-LOG B3-MA-09-FIX1 entry (2026-10-14).

---

## Stage 7 Production — B3-MA-09 Production UX improvements — 2026-10-14

**Date:** 2026-10-14
**Stage:** 7 Production / Manual Acceptance B3-MA-09
**Base HEAD:** `1112f77c29af5e5182d28b8fa66fab8691d7567a`
**Status:** PASS — presentation-only UX; B3-MA-07/08 preserved; no migration; no commit / no push

### Scope

- 1.2 Compact Release confirmation: summary by default; expandable material details with search; display-only aggregation by order + MaterialReferenceId + UoM; plan/fact deviation count; UoM/article plumbed via `PlannedMaterialLine` → `PlannedMaterialLineView` → `ReleaseMaterialRow`
- 1.3 Required-quantity Tooltip + minWidth on Order Card readiness, Release readiness details, Material Requirement Step 2
- 1.5 Single post-confirm notification: modal INFO/WARNING; clear duplicate inline error after failure modal; pre-confirm inline unchanged
- Docs: STAGE-7-PRODUCTION-UX-DESIGN §11.3–11.4

### Verification

See VERIFICATION-LOG B3-MA-09 entry (2026-10-14).

---

## Stage 7 Production — B3-MA-08 Automatic warehouse cell allocation — 2026-10-14

**Date:** 2026-10-14
**Stage:** 7 Production / Manual Acceptance B3-MA-08
**Base HEAD:** `61b84873922f78b4e5eb5a6f26852b06d85e6e02`
**Status:** PASS — server-side deterministic cell allocation inside Release posting TX; Step 2 UI actual-only; no migration; no commit / no push

### Scope

- `ReleaseProductsService`: after production-state lock, load AVAILABLE production-warehouse stock once per material; allocate by cell code ASC then cell ID ASC; shared remaining ledger across lines in one posting; ignore client allocations
- Zero actual → no allocations / no consume; insufficient stock → existing shortage message shape (`available=` / `required=`); optimistic Warehouse consume preserved
- Release Step 2 UI: remove cell column / add-remove cell editor; validate nonnegative actual only; UI sends empty allocation lists
- Docs: STAGE-7-PRODUCTION-UX-DESIGN §11.2; B3-MA-05 / confirm UX 1.2 / Cutting / RBAC redesign NOT TOUCHED

### Verification

See VERIFICATION-LOG B3-MA-08 entry (2026-10-14).

---

## Stage 7 Production — B3-MA-07 Release readiness gate fix — 2026-10-14

**Date:** 2026-10-14
**Stage:** 7 Production / Manual Acceptance B3-MA-07 (Release UI gate)
**Base HEAD:** `2de9b80d536e3f8f97dacf6a5bf084fee4bdb53b`
**Status:** PASS — preliminary shortage advisory; fatal blockers preserved; backend stock validation unchanged; no commit / no push

### Scope

- UI Step 1: `NOT_READY` + `INSUFFICIENT_STOCK` is advisory (Continue / Cancel / Details), not hard block
- Fatal hard stops unchanged: no production warehouse, unresolved MaterialReference, other non-shortage readiness
- Confirm wording no longer claims «Материалы проверены» after preliminary-only check
- Multi-order: scan all selected orders; fatal preferred over advisory; shortage not silently ignored
- Backend untouched: `precheckStock`, `consume`, `validateActualAgainstPlan`, MR / Demand / Cutting

### Verification

See VERIFICATION-LOG B3-MA-07 Release readiness gate fix entry (2026-10-14).

---

## Stage 7 Production — B3-MA-07 Dimensional meter quantity semantics — 2026-10-13

**Date:** 2026-10-13
**Stage:** 7 Production / Manual Acceptance B3-MA-07
**Base HEAD:** `fa98cabb709b7884a1ef3654ccc1d7b9a6a859e8`
**Status:** PASS — shared Rule A/B/C calculator; Readiness/MR/Release aligned; request may exceed required; no commit / no push

### Scope

- `SpecificationWarehouseQuantityCalculator`: Rule A meters+`lengthMm` → pieces×mm×products/1000; Rule B meters without length; Rule C other UoM
- Wired into `SpecificationMaterialRequirementCalculator.aggregateScaled` and `ReleaseMaterialPlanBuilder` (Readiness shares Release plan)
- «К запросу» ≥ 0 may be below/equal/above «Требуется»; Warehouse Demand uses master request quantity
- UI shows technological pieces × length on applicable Readiness/MR rows
- Cutting remains optional; no migration; B3-MA-05 / RBAC / deferred Warehouse context-menu NOT TOUCHED

### Verification

See VERIFICATION-LOG B3-MA-07 entry (2026-10-13).

---

## Stage 7 Production — B3-MA-FIX4B Editable «К запросу» — 2026-10-08

**Date:** 2026-10-08
**Stage:** 7 Production / Manual Acceptance Fix B3-MA-FIX4B
**Base HEAD:** `d9b2287705a0fb561adc381e63a63b4280f10fd5` (on top of uncommitted B3-MA-FIX4)
**Status:** PASS — editable request quantity; V53; zero Demand omit; no commit / no push

### Scope

- STEP 2 columns: «Требуется» (prepare-time contributions sum, read-only), «На производстве» (FIX4 informational), «К запросу» (editable request)
- Default request = required; master may set `0..required`; zero displayed as `0`
- Domain invariant on `MaterialRequirementLine`: `0 <= quantity <= requiredQuantity()`
- No persisted `required_quantity` column; `material_requirement_lines.quantity` remains request quantity
- Flyway **V53**: `chk_material_requirement_lines_quantity` → `quantity >= 0` (V50/V51/V52 untouched)
- Submit: positive lines → `acceptProductionDemand`; all-zero → skip Demand; coverage unchanged
- UI restores optimistic `changeMaterialRequirementQuantity` save path
- B3-MA-06 remains CLOSED AS DESIGN; B3-MA-05 / RBAC / supplemental request NOT TOUCHED

### Explicitly not done

- Supplemental Warehouse material request from stock UI
- B3-MA-05 return dialog
- Full reactor
- RBAC changes

### Verification

See VERIFICATION-LOG B3-MA-FIX4B entry (2026-10-08).

---

## Stage 7 Production — B3-MA-FIX4 Production Stock Visibility in Material Request — 2026-10-07

**Date:** 2026-10-07
**Stage:** 7 Production / Manual Acceptance Fix B3-MA-FIX4
**Base HEAD:** `d9b2287705a0fb561adc381e63a63b4280f10fd5`
**Status:** PASS — informational production stock in MR STEP 2; B3-MA-06 CLOSED AS DESIGN; no commit / no push

### Scope

- Business rule: Material Request = full need (`norm × requested products`); production AVAILABLE is **informational only**
- No reservation / allocation by Order; stock not subtracted from «К запросу»
- UI STEP 2 («Потребность в материалах»): column «На производстве»; rename quantity → «К запросу»; hint; material qty read-only; neutral styling
- Live read-side: `MaterialRequirementProductionStockQueryService` + `getMaterialRequirementProductionStock` (PRODUCTION_VIEW; batch AVAILABLE on destination warehouse)
- Unmatched/ambiguous → «—»; unique zero → `0`; IN_TRANSIT / other warehouses excluded
- Save keeps draft UX without material quantity mutation; backend `changeQuantity` retained as public contract
- Docs: Stage-7 UX §2 / §18.6; B3-MA-06 CLOSED AS DESIGN; B3-MA-05 NOT TOUCHED
- Migration: NONE (V50/V51/V52 unchanged)

### Explicitly not done

- B3-MA-05 return dialog direction
- Full reactor
- Data migration / historical SUBMITTED rewrite

### Verification

See VERIFICATION-LOG B3-MA-FIX4 entry (2026-10-07).

---

## Stage 7 Production — B3-MA-FIX2 Material Readiness Quantity — 2026-10-07

**Date:** 2026-10-07
**Stage:** 7 Production / Manual Acceptance Fix B3-MA-FIX2
**Base HEAD:** `8e68d17a102ea074c8f902b872b045b14428f86d`
**Status:** PASS — B3-MA-04 FIXED (authoritative calculator); no commit / no push

### Scope

- **Root cause:** `PartialReleaseMaterialPlanCalculator` treated `Specification.lineQuantity` as total for the whole Order Item (`Q * R / N`, final close at `Q`) instead of per-product norm
- **Fix:** cumulative `Q × R` (per-product); full release closes at `Q × N`; shared by Readiness + Release via existing `ReleaseMaterialPlanBuilder`
- Remaining product quantity: `ProductionItemState.activeProductionQuantity` (unchanged)
- Docs: Production Spec §15.1.1 + Stage-7 UX OQ-9 aligned to per-product semantics
- Regression: TEST-002 manual case (115×2=230), partial, selected release, multi-material, same-material aggregation, MR no double-multiply
- B3-MA-01 / Warehouse Demand / Transfer / reservation: NOT TOUCHED
- Full reactor: NOT RUN

### Explicitly not done

- Manual retest of TEST-002 (STOP for review)
- CheckMaterialAvailability legacy unscaled `aggregate()` path (separate from Phase 6 readiness)

### Verification

See VERIFICATION-LOG B3-MA-FIX2 entry (2026-10-07).

---

## Stage 7 / Warehouse — B3-MA-FIX1 Manual Acceptance Fixes — 2026-10-07

**Date:** 2026-10-07
**Stage:** 7 Production / Warehouse Phase B3-MA-FIX1
**Base HEAD:** `23a11215013e9ad06bbc5505f060eba0866b4104`
**Status:** PASS — B3-MA-01/02/03 FIXED; resume manual acceptance; no commit / no push

### Scope

- **B3-MA-03:** Transfer Preparation/Receipt/Return read models resolve article/name/color/size/UoM from Warehouse `MaterialReference` at query time (`DefaultWarehouseApi.materialHumanDisplay`); UI uses enriched suggestion/line views; never UUID-as-article (`MaterialParts.unknown` empty)
- **B3-MA-01:** Composition `TransferDocumentOrderReferenceQuery` extended for Demand ids + Demand-linked Transfers via `warehouse_demand_transfer_links` → MR source items → `order_number` (cross-order compose); inbox enriches supply + transfer tasks; no migration / no Warehouse→Production UI query
- **B3-MA-02:** User-facing «Создать перемещение» + result messages; backend `prepareProductionDemandTransfers` name unchanged; Transfer task «Подготовка» / «Передать» / «Принять» unchanged
- Docs: Warehouse Spec v1.17; ADR-038 amendment 24
- Targeted tests + package + startup smoke; full reactor NOT run

### Explicitly not done

- Manual acceptance re-run (STOP for review)
- Schema / V53 / Demand withdrawal / catalog / routing redesign

### Verification

See VERIFICATION-LOG B3-MA-FIX1 entry (2026-10-07).

---

## Stage 7 / Warehouse — B3B-3C4 Final Cleanup + Full Regression — 2026-10-06

**Date:** 2026-10-06
**Stage:** 7 Production / Warehouse Phase B3B-3C4
**Base HEAD:** `68144b197539f4864731ecffa64ff0640b7bec06`
**Status:** PASS — B3 **IMPLEMENTATION COMPLETE**; **MANUAL ACCEPTANCE PENDING**; no commit / no push

### Scope

- Focused dead-code audit of B3B-1…C3 contour (no new business features)
- Removed write-dead Production `saveRoutingSnapshot` (historical `findRoutingSnapshot` retained)
- SpotBugs: Demand SQL `.formatted` on text-blocks → single-line `%s` concatenation
- IT hygiene: Demand FK cleanup in `ProductionPublicBoundaryPostgresIT` / `MaterialRequirementPostgresIT`; obsolete PREPARE MaterialReference call assertion aligned to B3
- Current-state docs: ADR-038 C4 amendment; Warehouse Spec §15.2 historical note + v1.16; Stage-7 audit/UX superseding notes
- Full `mvn clean verify`; package `TMP.exe`; startup smoke against existing `tmp-stage5-pg` (Flyway → V52)

### Explicitly not done

- Manual acceptance scenarios (listed in C4 report — PENDING)
- Restore Production / Order reimport / Material Catalog / Stage 8 / Cutting
- Demand withdrawal / cancellation / Retry UX / separate Demand screen / Production receipt UI

### Verification

See VERIFICATION-LOG B3B-3C4 entry (2026-10-06).

---

## Stage 7 / Warehouse — B3B-3C3 Supply Task User Workflow UI — 2026-10-06

**Date:** 2026-10-06  
**Stage:** 7 Production / Warehouse Phase B3B-3C3  
**Base HEAD:** `2c1b7f316e69e6bd45d95d15f89adc172dc9879f`  
**Status:** PASS — STOP before C4; no commit / no push

### Scope

- Existing Склад → Задачи dialog wiring for `PRODUCTION_MATERIAL_SUPPLY` («Подать материалы в производство»)
- Take-in-work / takeover via `WarehouseCommandApi.takeDemandSupplyTaskInWork`
- «Подготовить перемещение» via `WarehouseCommandApi.prepareProductionDemandTransfers` (not DemandCommandApi)
- Waiting-line detail from `WarehouseDemandQueryApi.getDemandSupplyTask`
- Human waiting-reason + prepare-result presentation helpers
- Warehouse Spec §15.1.5 v1.15; ADR-038 amendment B3B-3C3

### Explicitly not done

- C4 focused dead-code audit / full reactor / package / startup smoke
- Production UI receipt / Demand screen / Material Catalog / migration

### Verification

See VERIFICATION-LOG B3B-3C3 entry (2026-10-06).

---

## Stage 7 / Warehouse — B3B-3C2 Prepare Production Demand Transfers — 2026-10-06

**Date:** 2026-10-06  
**Stage:** 7 Production / Warehouse Phase B3B-3C2  
**Base HEAD:** `2b627e38ec0732c5c3a8ee566d3c5bd406853146`  
**Status:** PASS — STOP before C3; no commit / no push

### Scope

- Business action «Подготовить перемещение»: `WarehouseDemandCommandApi.prepareProductionDemandTransfers` + user-facing `WarehouseCommandApi.prepareProductionDemandTransfers` (`warehouse.transfer.create` + non-production responsibility)
- Reused B3B-3B1 WAITING / remaining-quantity / material re-resolution / active-Transfer / concurrency engine under business naming (`prepareWaitingDemandTransfers`)
- Typed result: `PrepareProductionDemandTransfersResult` with `transfersCreated` / `linesRouted` / `linesStillWaiting` + per-line outcomes
- Assignment cleanup when no WAITING supply work remains after prepare; stale rows after ordinary receipt ignored by derived Inbox
- Deleted obsolete Retry public API / DTOs / `WarehouseDemandRetryRoutingIntegrationTest` (replaced by prepare IT)
- Warehouse Spec §15.1.4 v1.14; ADR-038 amendment B3B-3C2

### Explicitly not done

- C3 UI/dialog wiring of «Взять в работу» → «Подготовить перемещение»
- Production / Transfer send-receive / Demand cancellation / schema changes
- Full reactor / package

### Supersedes (current-state)

B3B-3B1 public name `retryDemandRouting` and Retry-specific result types are **removed** (historical log entries below remain accurate for what was shipped then).

### Verification

See VERIFICATION-LOG B3B-3C2 entry (2026-10-06).

---

## Stage 7 / Warehouse — B3B-3C1 Production Supply Tasks in Warehouse Inbox — 2026-10-06

**Date:** 2026-10-06  
**Stage:** 7 Production / Warehouse Phase B3B-3C1  
**Base HEAD:** `241ea89239da9380209a5bea508408a23f3cdc34`  
**Status:** PASS — STOP before C2; no commit / no push

### Scope

- Derived `PRODUCTION_MATERIAL_SUPPLY` («Подать материалы в производство») in existing Склад → Задачи inbox
- Typed task source `WAREHOUSE_DEMAND` vs `TRANSFER_DOCUMENT`; Demand id never faked as documentId
- Batch open-Demand projection + B3B-3A deriver reuse (line-granular ACTIVE Transfer duplicate prevention)
- Visibility: ≥1 non-production warehouse responsibility; production-only users excluded
- Informational take-in-work / takeover via `warehouse.demand_task_state` (Flyway V52)
- `WarehouseDemandQueryApi.getDemandSupplyTask` — WAITING-line details for future C2/C3
- Warehouse Spec §15.1.5 / v1.13; ADR-038 amendment B3B-3C1
- Minimal UI list/kind/take wiring; no prepare-transfer action; no Retry UX

### Explicitly not done

- «Подготовить перемещение» action (C2) — **done in B3B-3C2** (reused this engine under `prepareProductionDemandTransfers`)
- Warehouse UI details polish / dialog (C3)
- Separate Demand screen / Material Catalog / reservation / background automation
- Full reactor / package

### Verification

See VERIFICATION-LOG B3B-3C1 entry (2026-10-06).

---

## Stage 7 / Warehouse — B3B-3B1 Retry Warehouse Demand Routing — 2026-10-06

> **Superseding note (B3B-3C2):** public `retryDemandRouting` / Retry DTOs were renamed/removed in favor of `prepareProductionDemandTransfers`. Routing semantics below remain the engine baseline.

**Date:** 2026-10-06  
**Stage:** 7 Production / Warehouse Phase B3B-3B1  
**Base HEAD:** `2e70892ce3f60e8ef6b41ced0e4cf34b887a77d7`  
**Status:** PASS — STOP before B3B-3B2; no commit / no push

### Scope

- Public `WarehouseDemandCommandApi.retryDemandRouting(demandId)` — manual retry of all WAITING Demand lines
- Re-resolve MaterialReference from immutable snapshot; route **remaining** quantity only
- Active-Transfer guard (B3B-3A rules); `lockById` FOR UPDATE concurrency
- Compact typed per-line outcomes; business no-route ≠ failure
- Warehouse Spec §15.1.4 / v1.12; ADR-038 amendment B3B-3B1
- Reuse B3B-2 Transfer draft + DemandTransferLink; continuation lineage unchanged

### Explicitly not done

- Production cancellation → Demand cancellation (B3B-3B2)
- Warehouse Demand UI (B3B-3C)
- Background scheduler / automatic periodic retry
- Material Catalog / reservation / Order reimport
- Full reactor / package
- New Flyway migration (V50/V51 unchanged)

### Verification

See VERIFICATION-LOG B3B-3B1 entry (2026-10-06).

---

## Stage 7 / Warehouse — B3B-3A Warehouse Demand Fulfillment Derived Status + Query Model — 2026-10-05

**Date:** 2026-10-05  
**Stage:** 7 Production / Warehouse Phase B3B-3A  
**Base HEAD:** `0f5e356c66edff1ddea7eccb39dbf8a20f4153c2`  
**Status:** PASS — STOP before B3B-3B; no commit / no push

### Scope

- `WarehouseDemandQueryApi` + derived views (received / remaining / line+header status / effective waitingReason)
- Received quantity from settled `transfer_receipt_settlement_item` (destination-filtered); no mutable counters
- ACTIVE Transfer mapping: DRAFT | POSTED+AWAITING_RECEIPT
- Atomic DemandTransferLink propagation on SHORTFALL (send) and RECEIVE_SHORTFALL (receive) continuations
- ADR-038 amendment; Warehouse Spec §15.1.3 / v1.11

### Explicitly not done

- Production cancellation → Demand cancellation / retryDemandRouting / Demand UI
- Material Catalog / reservation / Order reimport
- Full reactor / package
- New Flyway migration (V50/V51 unchanged)

### Verification

See VERIFICATION-LOG B3B-3A entry (2026-10-05).

---

## Stage 7 / Warehouse — B3B-2 Material Requirement → Warehouse Demand Accept + Initial Routing — 2026-10-05

**Date:** 2026-10-05  
**Stage:** 7 Production / Warehouse Phase B3B-2  
**Base HEAD:** `d3b37e07e71551ff9469d06e18a8f4f01647ae12`  
**Status:** PASS — STOP before B3B-3; no commit / no push

### Scope

- Production V51: `material_reference_id` nullable + `length_mm` snapshot on MR lines
- PREPARE: no MaterialReference / stock gate; aggregate by SpecificationMaterialIdentity
- Warehouse `acceptProductionDemand`: resolve materials, persist Demand, best-effort Transfer DRAFT + links
- Business WAITING (unmatched / ambiguous / zero stock) succeeds; MR → SUBMITTED after durable accept
- Idempotency + payload conflict; delete DEAD `createRoutedTransferDocuments` / shortage exceptions
- ADR-038 amendment; Warehouse Spec §15.1.2 / v1.10

### Explicitly not done

- Receive fulfillment / Demand cancellation / retryDemandRouting / Demand UI
- Material Catalog / reservation / Order reimport
- Full reactor / package

### Verification

See VERIFICATION-LOG B3B-2 entry (2026-10-05).

---

## Stage 7 / Warehouse — B3B-1 Warehouse Demand Foundation — 2026-10-05

**Date:** 2026-10-05  
**Stage:** 7 Production / Warehouse Phase B3B-1  
**Base HEAD:** `e5f5531a70230be4377902eea16b6bd3af0d27ca`  
**Status:** PASS — foundation only; STOP before B3B-2; no commit / no push

### Scope

- Flyway V50: `warehouse_demands` / `warehouse_demand_lines` / `warehouse_demand_transfer_links`
- Warehouse domain: `WarehouseDemand`, `WarehouseDemandLine`, `WarehouseDemandTransferLink`, waiting reason enum
- JDBC repository + internal `WarehouseDemandAcceptanceService` (idempotent by source MR id)
- Domain + persistence IT; ADR-038; Warehouse Spec v1.9 §15.1.1

### Explicitly not done

- Production Submit / MR nullability
- Routing / Transfer creation from Demand
- Receive fulfillment / cancellation command
- Warehouse UI / public Production accept API
- Full reactor / package

### Verification

See VERIFICATION-LOG B3B-1 entry (2026-10-05).

---

## Stage 7 Production — IMPLEMENTATION PHASE 8 Final Consolidation — 2026-10-02

**Date:** 2026-10-02  
**Stage:** 7 Production  
**Base HEAD:** `9d0a7f7bc7deb8d0f0298096d5fe70b244b39451`  
**Status:** PASS — Stage 7 Production COMPLETE for closure; Stage 8 NOT STARTED; no commit / no push

### Scope

- Completeness audit of Phases 1–7 UX
- Cancellation UX on Order Card (existing backend semantics unchanged)
- History UX on Order Card (existing `listProductionHistory`)
- Legacy Template / Receipt audit — RETAINED (not dead-safe to delete)
- Docs reconciliation + `STAGE-7-PRODUCTION-COMPLETION.md`
- Full reactor + package + packaged startup

### Not done (by design)

- No Stage 8 / Cutting
- No new reservation
- No Production receipt UI restore
- No destructive DB cleanup
- No MR Submit history architecture (KNOWN NON-BLOCKING GAP)

### Verification

See VERIFICATION-LOG Stage 7 Phase 8 Final Acceptance entry (2026-10-02).

---

## Stage 3.5 Final Regression & Checkpoint — Warehouse + Security Stabilization — 2026-09-28

**Date:** 2026-09-28
**Stage:** 3.5.15 acceptance / stabilization (no new feature scope)
**Base HEAD:** `703e3721800f32d0a7949163413a0e036c6cc381`
**Status:** Stabilization PASS; Stage 3.5 remains IN PROGRESS until manual confirmation; no commit; Full reactor NOT RUN

### Scope

- Regression only: Warehouse Stocks / Move / Transfer / Partial Receive / Receipt / Tasks / History / Adjustment + Security RBAC UX / gates.
- No Inventory, Reservation, Write-off redesign, Information Links, Analytics, Role templates.

### Fix

- Warehouse table placeholders were bound to `statusMessage`, so success feedback (`Принято: N`) could appear as the empty-table hint after Receive cleared the task list.
- Introduced `tableEmptyMessage` for Tasks / Stocks / History placeholders; status bar keeps operation feedback.

### Checkpoint

- `docs/development-control/STAGE-3.5-CHECKPOINT.md` prepared — READY FOR NEXT MODULE (Stage 3.5 formally still IN PROGRESS).

### Verification

See VERIFICATION-LOG Stage 3.5 Final Regression & Checkpoint entry (2026-09-28).

---

## Security / RBAC UX — Completion after audit — 2026-09-28

**Date:** 2026-09-28
**Stage:** Security / RBAC UX completion (outside Stage 3.5.15)
**Base HEAD:** `d3fdb9ca337b6d3a3af7c562922d47c63c6ffa88`
**Status:** Implementation PASS; targeted security/UI tests + clean install + fresh package + startup PASS; no commit; Full reactor NOT RUN

### Users

- Double-click opens card «Пользователь» (login / name / status).
- Roles block with existing assign/revoke API («Применить роли»).
- «Фактические права» from `RoleAdministrationService.listEffectivePermissionsForUser` → `EffectivePermissionCalculator` (roles + GRANT/REVOKE). UI only renders.

### Roles

- Role → permissions model unchanged.
- Assignment search: StackPane overlay + translate removed (faded/disabled look); VBox + opacity CSS; cells forced active.
- «Применить» disabled until user selected and assignment dirty; clears after apply.

### Not changed

- AuthorizationApplicationService, EffectivePermissionCalculator internals, Role/Permission entities, Capability catalogue, Flyway.

### Verification

See VERIFICATION-LOG RBAC UX completion entry (2026-09-28).

---

## Security / RBAC — Immediate corrections after audit — 2026-09-28

**Date:** 2026-09-28
**Stage:** Security corrective (outside Stage 3.5.15)
**Base HEAD:** `d4ff07728bbfead4e88da517ff4d0d54c50a27d8`
**Status:** Implementation PASS; targeted security/order/UI/bootstrap tests + clean install + fresh package + startup PASS; no commit; Full reactor NOT RUN
**Source:** `docs/security/RBAC_AUDIT_MATRIX.md`

### Completed

- Security Administrator receives Order + Production capabilities via ensure services (mirrors Warehouse ensure).
- Order item Save UI gates aligned with backend approve-path (`order.item.edit` + `order.item.approve` when ACTIVE draft has specification lines).
- Order Import UI gates aligned with backend (create + item.create + revision.edit + item.approve + order.approve).

### Deferred (unchanged)

- delete permissions; inventory; reservation; revision.create; role templates; analytics.

### RBAC model

- Not changed: AuthorizationApplicationService, EffectivePermissionCalculator, overrides, role inheritance (none), Warehouse/Production/Orders domain logic, Flyway.

### Key files

- `OrderAdminNavigationAccessEnsure`, `ProductionAdminNavigationAccessEnsure` (+ tests, `SecurityAdminCapabilityParityIT`)
- `OrderItemEditorViewModel`, `OrderImportViewModel`, `OrderListViewModel`, `UiShellScreens`

### Verification

See VERIFICATION-LOG RBAC audit immediate corrections entry (2026-09-28).

---

## Security / RBAC UX — User roles + effective permissions visibility — 2026-09-28

**Date:** 2026-09-28
**Stage:** Security / RBAC UX corrective (outside Stage 3.5.15)
**Base HEAD:** `d4ff07728bbfead4e88da517ff4d0d54c50a27d8`
**Status:** Implementation PASS; targeted UI + security tests + clean install + fresh package + startup PASS; no commit; Full reactor NOT RUN

### Users screen

- Table columns: Логин / Имя / Роли / Статус.
- Roles column: comma-separated role names; empty → «Роли не назначены».
- Double-click opens user details card «Пользователь».

### User details

- Header: login, name, status badge.
- Roles checkboxes + «Применить роли» via existing `assignRole` / `revokeRole` / `listRolesForUser`.
- «Фактические права пользователя»: union of permissions from all assigned roles, grouped via existing `PermissionNamespaceGroup` (✓ / ✕).

### Roles screen

- Unchanged (role → permissions catalogue remains primary for role rights).

### RBAC model

- No domain / authorization / migration changes. UI + existing RoleAdministrationService only.

---

## Stage 3.5.15 — Task Dialog controls + Adjustment reason/history + History codes/comments — 2026-09-25

**Date:** 2026-09-25
**Stage:** Stage 3.5.15 (Final Warehouse Acceptance)
**Base HEAD:** `38d21a1fa770990a24991f815820b664dae5b460`
**Status:** Implementation PASS; targeted + architecture + clean install + fresh package + startup PASS; Stage 3.5.15 remains IN PROGRESS; Manual acceptance READY FROM Склад → Задачи; no commit
**Migration:** V47 (`comment_text`); historical rows remain NULL

### Task Dialog

- NEW: Ячейка + Количество disabled until Take.
- After Take (IN_WORK): editors enabled; dialog stays open; Receive default quantity preserved.
- Quantity column title remains «Количество».
- Caret/reversed-digit defect fixed (`TextFormatter` + no focused `setText` rewrite).

### History

- Откуда/Куда use warehouse CODE.
- ADJUSTMENT same-location Откуда/Куда; signed delta quantity.
- Generic `comment` on History read model; double-click opens «Комментарий» popup (text only) when present.

### Adjustment reason

- Required free-text reason; trim; blank/spaces rejected.
- Persisted as immutable `WarehouseOperation.commentText` / `comment_text`.
- Inventory reconcile uses comment «Инвентаризация».

### Verification

See VERIFICATION-LOG Stage 3.5.15 Task Dialog + Adjustment reason entry (2026-09-25).

---

## Stage 3.5.15 — Task Dialog controls + History warehouse CODE (partial) — 2026-09-25

**Date:** 2026-09-25
**Stage:** Stage 3.5.15 (Final Warehouse Acceptance — Task Dialog / History / Adjustment)
**Base HEAD:** `38d21a1fa770990a24991f815820b664dae5b460`
**Status:** SUPERSEDED by full completion same day after V47 approval
**Migration:** NONE at partial stop; V47 later approved and applied

### Task Dialog

- NEW: Ячейка + Количество disabled (`taskActionEditorsEnabled=false`).
- After Take (IN_WORK): editors enabled; dialog stays open; Receive default quantity preserved.
- Quantity column title remains «Количество».
- Caret defect fixed via `TextFormatter` + no `setText` while focused.

### History

- Откуда/Куда project `warehouses.code` (not display name).
- ADJUSTMENT destination = same stock location as source (not artificial transfer).
- Signed delta History quantity already via movement `quantity_delta` (IT asserts + Корректировка).

### Deferred (blocker)

- Completed after V47 approval (same day).

### Verification

See VERIFICATION-LOG Stage 3.5.15 Task Dialog / History CODE partial entry (2026-09-25).

---

## Stage 3.5.15 — Tasks creation timestamp + final column order — 2026-09-24

**Date:** 2026-09-24
**Stage:** Stage 3.5.15 (Final Warehouse Acceptance — Tasks table)
**Base HEAD:** `453495757fe24526f9c6e7302f2ba4c1852edc93`
**Status:** Implementation PASS; targeted UI + inbox/transfer IT + architecture + package + startup PASS; Stage 3.5.15 remains IN PROGRESS; Manual acceptance READY FROM Склад → Задачи; no commit
**Migration:** NONE (V46)

### Task createdAt (read model)

- `WarehouseTaskView.createdAt` already existed; projection corrected per task kind:
  - PREPARATION → Document Engine `metadata.createdAt`
  - RECEIPT → `transfer_document_settlement.created_at` (Send / AWAITING_RECEIPT insert)
  - RETURN → `transfer_document_settlement.updated_at` (Reject / Partial → RETURN_PENDING)
- Document `created_at` is **not** reused across Preparation → Receive → Return phases.
- Inbox default order: `createdAt` DESC, then `documentId` (newest first; deterministic).

### UI table

- Columns: Дата/время, Заказ, Вид, Состояние, Откуда, Куда, Строк, Исполнитель, Документ (last).
- Format `dd.MM.yyyy HH:mm` via existing `DateTimePresentation`.
- Document column tooltip; UNCONSTRAINED resize preserved (no CONSTRAINED jitter regression).

### Verification

See VERIFICATION-LOG Stage 3.5.15 Tasks creation timestamp entry (2026-09-24).

---

## Stage 3.5.15 — Tasks UX redesign + task dialog + Tasks jitter fix — 2026-09-24

**Date:** 2026-09-24
**Stage:** Stage 3.5.15 (Final Warehouse Acceptance — Tasks UX)
**Base HEAD:** `c43883ad69df4e42719f692284d1498bbc226d7e`
**Status:** Implementation PASS; targeted UI + transfer IT + architecture + package + startup PASS; Stage 3.5.15 remains IN PROGRESS; Manual acceptance READY FROM Склад → Задачи; no commit
**Migration:** NONE (V46)

### Tasks main screen

- List-only: warehouse filter + tasks table (Документ, Заказ, Вид, Состояние, Откуда, Куда, Строк, Исполнитель).
- Removed inline material table, details block, action strip, «Добавить ячейку».
- Double-click opens `WarehouseTaskDialogSupport` («Задача склада»); single click selects only.

### Task dialog

- Compact header (kind title + route + optional order); split material columns; contextual Take/Send/Receive/Reject/Return by type/state.
- Take keeps dialog open and reloads details; terminal actions close dialog and refresh list.
- Domain send/receive/reject/return semantics unchanged.

### Jitter root cause + fix

- **A:** Lower detail block removed (layout jump on selection/reload).
- **B:** `loadingLabel.managed` bound to visible in Tasks VBox (same as prior Stocks/History).
- **C:** CONSTRAINED resize on tasks table.
- Fix: StackPane overlay + `managed=false`; UNCONSTRAINED; stable `taskRows` + `setAll`; detail load uses `taskDetailLoading` (does not resize list); `TasksRefreshTrace` (`-Dtmp.warehouse.tasks.refresh.trace=true`); marker `TASKS_LIST_DIALOG_JITTER_FIX_2026_09_24`.

### Verification

See VERIFICATION-LOG Stage 3.5.15 Tasks UX redesign entry (2026-09-24).

---

## Stage 3.5.15 — History table redesign + refresh jitter fix — 2026-09-24

**Date:** 2026-09-24
**Stage:** Stage 3.5.15 (Final Warehouse Acceptance — History UX)
**Base HEAD:** `c43883ad69df4e42719f692284d1498bbc226d7e`
**Status:** Implementation PASS; targeted + architecture + History IT + package + startup PASS; Stage 3.5.15 remains IN PROGRESS; Manual acceptance READY FROM Склад → История; no commit
**Migration:** NONE (V46)

### History table

- Columns aligned with Остатки material split: Дата/время, Операция, Артикул, Наименование, Цвет, Размер, Кол-во, Ед., Откуда, Куда, Пользователь.
- Document column removed from main table; `documentId` / `documentNumber` retained on `WarehouseHistoryEntryView`.
- color/size projected from existing `material_references` join (`MIN(mr.color/size)`); no op snapshot rewrite; no migration.

### Jitter root cause + fix

- **A:** `historyLoadingLabel.managed` bound to visible → VBox resized TableView on every reload.
- **B:** `CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN` redistributed columns when vertical scrollbar toggled.
- Fix: StackPane overlay + `managed=false` (same as Stocks); UNCONSTRAINED + name flex + 18px gutter; stable `historyRows` ObservableList + `setAll`; one reload per filter action; `HistoryRefreshTrace` (`-Dtmp.warehouse.history.refresh.trace=true`).

### Verification

See VERIFICATION-LOG Stage 3.5.15 History table redesign entry (2026-09-24).

---

## Stage 3.5.15 — Receipt validation / Name / button palette corrective — 2026-09-20

**Date:** 2026-09-20
**Stage:** Stage 3.5.15 (Final Warehouse Acceptance — receipt UX + action palette)
**Status:** Implementation PASS; targeted UI + architecture PASS; Stage 3.5.15 remains IN PROGRESS; Manual acceptance READY FROM Склад → + Поступление; package/startup NOT RUN (targeted only); no commit
**Migration:** NONE (V46)

### Root cause (validation)

`openReceiptDialog()` called `requireSubmission()` only **after** `showAndWait()` returned. Missing cell closed the dialog and surfaced «Укажите ячейку.» on the main workspace error label, discarding the user’s edit context.

### Fix (`tmp-ui-shell`)

- Submit `ActionEvent` filter inside `WarehouseReceiptDialogSupport`: validate before close; consume on error; in-dialog `tmp-message-error` banner; row values preserved.
- Separate manual **Наименование** column; article/name no longer slash-parsed or duplicated from material.
- Theme: brighter `-tmp-action` / `-tmp-danger` (+ pressed); `.toggle-button` shares button geometry with `.button`; secondary `:selected` for tabs so `+ Поступление` matches toolbar form.
- Controller no longer remaps validation errors to the main screen.

### Verification

See VERIFICATION-LOG Stage 3.5.15 Receipt validation / Name / button palette entry (2026-09-20).

---

## Stage 3.5.15 — Fix Warehouse Receipt Dialog UX — 2026-09-18

**Date:** 2026-09-18
**Stage:** Stage 3.5.15 (Final Warehouse Acceptance — Receipt dialog UX)
**Status:** Implementation PASS; targeted + architecture + package + startup PASS; Stage 3.5.15 remains IN PROGRESS; Manual acceptance READY FROM Склад → + Поступление; no commit
**Migration:** NONE (V46)

### Root cause

`WarehouseReceiptDialogSupport` called `table.refresh()` inside the warehouse ComboBox `valueProperty` listener. Refresh recreated/detached custom cell graphics (TextField / ComboBox), leaving the row non-editable and blocking Ячейка.

### Fix (`tmp-ui-shell`)

- Removed `table.refresh()` after warehouse selection.
- Warehouse/cell as `ObjectProperty`; cell column listens to warehouse and reloads active cells.
- Cell ComboBox enabled only when warehouse selected; invalid cell cleared on warehouse change.
- Sync guards on ComboBox listeners; ObservableList rows (add line without `setAll` rebuild).
- Manual Material/Color/Size/Qty fields unchanged (no MaterialReference / autocomplete).

### Verification

See VERIFICATION-LOG Stage 3.5.15 Receipt Dialog UX entry (2026-09-18).

---

## Stage 3.5.15 — Warehouse Final UX Cleanup — 2026-09-18

**Date:** 2026-09-18
**Stage:** Stage 3.5.15 (Final Warehouse Acceptance — UX cleanup)
**Base checkpoint:** `02dc3eb21d9cc6d2ca32386b27267f6846b70bda`
**Status:** Implementation PASS; targeted + architecture + package + startup PASS; Stage 3.5.15 remains IN PROGRESS; Manual acceptance READY FROM Склад; no commit
**Migration:** NONE (V46)

### Changes

- Removed Capability navigation «Операции склада» (workbench FXML retained for tests; no nav entry).
- Receipt UX moved to Склад workspace (`+ Поступление` → `WarehouseReceiptDialogSupport` table dialog).
- Move destination warehouses = all active (`listWarehouses`), not responsibility-filtered; receipt still uses responsible warehouses.
- Manual transfer partial receive: no `RECEIVE_SHORTFALL` continuation (Document Engine title distinguishes demand vs manual); demand/production shortfall unchanged.
- Return status: «Материалы возвращены» (no CLOSED/enum).
- Move dialog totals follow editable quantities (UoM-separated).
- Settings production checkbox already form→Save (regression kept).

### Verification

See VERIFICATION-LOG Stage 3.5.15 Final UX Cleanup entry (2026-09-18).

---

## Stage 3.5.15 — Stocks Table UI jitter corrective — 2026-09-17

**Date:** 2026-09-17
**Stage:** Stage 3.5.15 (Final Warehouse Acceptance — Stocks refresh jitter)
**Base checkpoint:** `34c10a83b90d00f8e09a35639fce18b633101666`
**Status:** Diagnosis + fix PASS; targeted + architecture + clean package + startup PASS; Stage 3.5.15 remains IN PROGRESS; Manual acceptance READY TO VERIFY Stocks jitter; no commit
**Root cause (proven):** (1) managed `stockLoadingLabel` resized TableView on every reload; (2) CONSTRAINED resize redistributed columns when vertical scrollbar toggled.
**Domain / StockPosition / routing / Production / DB:** unchanged

### Implementation (`tmp-ui-shell`)

- Stocks table wrapped in `StackPane`; loading label overlay `managed=false`.
- Soft refresh: no loading chrome when rows already present; same `ObservableList` + atomic `setAll`.
- `UNCONSTRAINED_RESIZE_POLICY` + name flex with 18px vertical scrollbar gutter.
- Scroll anchor hooks around apply; optional `-Dtmp.warehouse.stocks.refresh.trace=true`.
- Packaged marker `StocksTableStabilityMarker.MARKER=STOCKS_TABLE_JITTER_FIX_2026_09_17`.

### Verification

See VERIFICATION-LOG Stage 3.5.15 Stocks Table jitter entry (2026-09-17).

---

## Stage 3.5.15 — Move dialog responsive layout — 2026-09-15

**Date:** 2026-09-15
**Stage:** Stage 3.5.15 (Final Warehouse Acceptance — Move dialog layout corrective)
**Base checkpoint:** `568bcb5295f128a9c02496ae7ffabf3b869b1bad`
**Status:** Targeted ui-shell + architecture PASS; clean install + fresh package PASS; Stage 3.5.15 remains IN PROGRESS; Manual acceptance READY TO VERIFY wide TableView; no commit
**Root cause:** Move content used `GridPane` without H/V grow + `CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN` without column mins → TableView stayed content-width left; headers clipped.
**Write-off / Adjustment / domain / actor / order boundary:** unchanged

### Implementation (`tmp-ui-shell`)

- Root `VBox` `fillWidth` + `VBox.setVgrow(table, ALWAYS)`; table `maxWidth/maxHeight = MAX`.
- Dialog geometry: pref 1100×600, min 880×450, resizable, unbounded max.
- Column min/pref strategy; `UNCONSTRAINED_RESIZE_POLICY` + Name column free-width binding.
- Destination combos grow with dialog; buttons left/right via ButtonBar.
- FX test: `createMoveDialogUsesResponsiveGeometryAndSaneColumnMins`.

### Verification

See VERIFICATION-LOG Stage 3.5.15 Move dialog responsive layout entry (2026-09-15).

---

## Stage 3.5.15 — Move dialog runtime wiring (WarehouseMoveDialogSupport) — 2026-09-15

**Date:** 2026-09-15
**Stage:** Stage 3.5.15 (Final Warehouse Acceptance — Move dialog packaging/runtime corrective)
**Status:** Targeted ui-shell tests PASS; Stage 3.5.15 remains IN PROGRESS; Manual acceptance READY TO RESUME FROM Склад → Остатки; no commit
**Root cause:** packaged `tmp-ui-shell` jar was stale — `WarehouseMoveDialogSupport` absent from dist while local classes had TableView Move dialog.
**Write-off / domain / actor / order boundary:** unchanged

### Implementation

- Production Move UI construction moved into `WarehouseMoveDialogSupport.createMoveDialog(...)` (`MoveDialogSession` + `MoveSubmission`); DEBUG log `Opening WarehouseMoveDialogSupport` + `IMPLEMENTATION_ID`.
- `WarehouseWorkspaceController.openMoveDialog()` thin: selection → Support → `showAndWait` → `executeSameWarehouseMove` / `executeInterWarehouseMove`.
- Toolbar + context menu both still call the same `openMoveDialog()`; consume write-off keeps `Кол-во:` HBox path.
- Tests: `WarehouseMoveDialogSupportTest` (FX columns/header/buttons), `WarehouseWorkspaceMoveDialogWiringTest` (source/wiring + Кол-во regression).

### Verification

See VERIFICATION-LOG Stage 3.5.15 Move dialog runtime wiring entry (2026-09-15).

---

## Stage 3.5.15 — Warehouse Final UX Corrective (after manual acceptance) — 2026-09-15

**Date:** 2026-09-15
**Stage:** Stage 3.5.15 (Final Warehouse Acceptance — UX + audit corrective)
**Base checkpoint:** `10e963be498e18939489ee0b558cdc72551651fb`
**Status:** Automated targeted PASS + package/startup PASS; Stage 3.5.15 remains IN PROGRESS; Manual acceptance READY TO RESUME FROM Склад → Остатки; Full reactor NOT YET RUN
**Commit:** none
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5`
**Write-off changed:** NO (explicitly deferred)

### Operation dialog table UX

- Move: mass-operation `TableView` dialog (`WarehouseMoveDialogSupport`) — same dialog for 1/N; Color/Size/Unit/source cell columns; totals by unit (never cross-UoM); quantity editors; Отмена | Всё доступное | Переместить/Отправить; destination cell only for same-warehouse.
- Adjustment: single-row table visual aligned to operation style; domain delta contract unchanged.
- Write-off: left as previous small dialog (out of scope).

### Stocks refresh / selectors

- «Все мои склады» / «Все ячейки» rebound to exact ComboBox list instances + converters (never blank for ALL).
- Stable TableView/columns; invalidate stock after Send/Receive/Reject/Return; reload when returning to Остатки; preserve filters/selection; clamp invalid page.

### History actor / audit

- Flyway **V46** `actor_user_id` + `actor_login` nullable on `warehouse_operations`.
- `WarehouseOperationEngine` snapshots current session login/id at create; History maps login as display name; historical NULL → «—».

### Order number architecture

- Removed Warehouse JDBC join to `order_management.orders`.
- Port moved to `com.tmp.warehouse.api.TransferDocumentOrderReferenceQuery`; composition JDBC in `tmp-bootstrap-app` (`CompositionTransferDocumentOrderReferenceQuery`).
- Stage6 architecture source guard forbids `order_management.orders` in Warehouse main sources.

### Verification

See VERIFICATION-LOG Stage 3.5.15 Final UX Corrective entry (2026-09-15).

---

## Stage 3.5.15 — Stocks-centric UX corrective — 2026-09-14

**Date:** 2026-09-14
**Stage:** Stage 3.5.15 (Final Warehouse Acceptance — Stocks operational workspace)
**Base checkpoint:** `6a251b53ec381f7c5103847ad27830cc25da5adc`
**Status:** Automated targeted PASS + package/startup PASS; Stage 3.5.15 = IN PROGRESS; Manual acceptance READY TO RESUME FROM Склад → Остатки; Full reactor NOT YET RUN; Flyway remains V45
**Commit:** none
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5`

### UX principle

«Остатки» — operational workspace. User starts Move / Write-off / Adjustment from selected stock rows. Technical operation screens removed after migration. One best user path per warehouse operation. Sender chooses destination warehouse only; receiver chooses destination cell.

### Implementation

- `DecimalQuantityParser` (0,5 / 0.5) wired into Production Workbench + Workspace quantity soft-parse; History quantities via `DecimalUiFormat.formatRu`.
- Stocks: checkbox multi-select; toolbar/context Переместить / Списать / Корректировать; same-wh `ExecuteOperationCommand.move`; inter-wh `createTransferDocument` + `sendTransferDocument` multi-line; mixed source warehouse rejected in Russian.
- Stock warehouse column code-only; filters resolve «Все мои склады» / «Все ячейки».
- Removed WarehouseSection MOVE/TRANSFER/CONSUMPTION/ADJUSTMENT nav + FXML panes (Receipt / Inventory / Reservations remain).
- Settings production checkbox edits form only; persists on Сохранить; selection retained.
- Tasks: «Заказ» from `TransferDocumentOrderReferenceQuery` (MR generated docs → order_number); executor login when session matches (no UUID).
- Settings → К складу syncs left nav highlight to `warehouse.nav.workbench`.
- History actor left as — (no actor column / no V46). Russian empty-table placeholders.

### Verification

See VERIFICATION-LOG Stage 3.5.15 Stocks-centric UX entry (2026-09-14).

### Next

Manual acceptance from Склад → Остатки. Do not close Stage 3.5.15 until manual PASS + final `mvn clean verify`.

---

## Stage 3.5.15 — Warehouse-managed production destination — 2026-09-14

**Date:** 2026-09-14
**Stage:** Stage 3.5.15 (Final Warehouse Acceptance — production destination ownership)
**Base checkpoint:** `3f824fc920cb7bc2bb4d3d3ae99c0d3f341a500a`
**Status:** Automated PASS; Stage 3.5.15 = IN PROGRESS; Manual acceptance READY TO RESUME AFTER USER ASSIGNS PRODUCTION WAREHOUSE; Full reactor NOT YET RUN
**Commit:** none
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5`

### Architectural decision

Production destination warehouse is Warehouse-managed persisted configuration (`warehouses.is_production` / UI «Склад производства»).

- Source routing remains dynamic by AVAILABLE (Stage 3.5 accepted).
- No material→warehouse mapping / preferred source / MAIN supplier flag.
- No runtime UUID / env / package default as source of truth for destination.

### Implementation

- Flyway **V45**: `is_production BOOLEAN NOT NULL DEFAULT FALSE` + partial unique index (at most one `TRUE`); does **not** auto-assign SECOND/MAIN/UUID.
- Domain `Warehouse.productionWarehouse`; Rules A–E (active-only, atomic switch, clear→NONE, cannot deactivate production warehouse, no hidden fallback).
- Public API: `WarehouseReferenceQueryApi.findProductionWarehouse()`, `WarehouseCommandApi.setProductionWarehouse` / `clearProductionWarehouse`; `WarehouseView.productionWarehouse`.
- Settings UI checkbox «Склад производства».
- Production resolves destination via Warehouse Public API (`ProductionDestinationWarehouse.fromWarehouseReferences`); removed `ProductionWarehouseProperties` / package SECOND hardcode.
- Open/Accept remain usable when production warehouse = NONE; Check/Request materials show friendly configuration error.
- Material Requirement destination bound at create time (immutable thereafter).

### Verification

See VERIFICATION-LOG Stage 3.5.15 Warehouse-managed production destination entry (2026-09-14).

### Next

User assigns production warehouse in Settings → resume Production → Material Requirement → Warehouse Task. Do not close Stage 3.5.15 until manual PASS + final `mvn clean verify`.

---

## Stage 3.5.15 — Production acceptance-state corrective — 2026-09-14

**Date:** 2026-09-14
**Stage:** Stage 3.5.15 (Final Warehouse Acceptance — Production state / Requirement flow blocker)
**Base checkpoint:** `a68f4de098d19c5188dbe17b1303077936d4f52b`
**Status:** Production blocker CORRECTED; Stage 3.5.15 = IN PROGRESS; Manual acceptance READY TO RESUME; Full reactor NOT YET RUN
**Commit:** none
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5`

### Manual acceptance blocker

After «Принять в производство» (and on open of already IN_PRODUCTION orders) UI showed «Обновление производственных данных не выполнено.» + false «Заказ не найден.» while order/Production state remained loaded; Accept stayed ACTIVE; material actions stayed disabled — Warehouse Requirement flow blocked.

### Root cause

1. `ProductionWorkbenchViewModel.reloadCurrentOrder` called `getMaterialAvailabilityResult` for IN_PRODUCTION **before** finishing action-policy refresh; failure aborted reload after status/items were applied.
2. Package default `TMP_PRODUCTION_WAREHOUSE_PRODUCTION_WAREHOUSE_ID=22222222-…` did not exist in runtime warehouses → `InvalidProductionDestinationWarehouseException` («…warehouse not found…»).
3. `ProductionUiErrorMapper` mapped any «not found» to «Заказ не найден.»

OM vs Production lifecycle difference is **accepted** (Production Spec: Production does not change OM lifecycle). No OM writes.

### Corrective

- Isolate material-availability load as secondary; always `refreshActionPolicy` from authoritative Production status after core reload.
- Narrow error mapping (`DESTINATION_WAREHOUSE_INVALID`); command-in-flight guards; buttons disabled while loading.
- Package default production warehouse → active SECOND `0d49d50b-7ae4-4a44-a015-431ff21380b6`; bind `application-package.yml`.

### Verification

See VERIFICATION-LOG Stage 3.5.15 Production acceptance-state corrective entry (2026-09-14).

### Next

Resume manual acceptance: Production → TEST-001 / fresh order → Material Requirement → Warehouse Task. Do not close Stage 3.5.15 until manual PASS + final `mvn clean verify`.

---

## Stage 3.5.15 — Stocks UX corrective (cell-centric flat view) — 2026-09-11

**Date:** 2026-09-11
**Stage:** Stage 3.5.15 (Final Warehouse Acceptance — Stocks corrective)
**Base checkpoint:** `488a2e5111677053d55bcffd436fb11ffa2e2391`
**Status:** Stocks UX corrective COMPLETE; Stage 3.5.15 = IN PROGRESS; Manual acceptance READY TO RESUME; Full reactor NOT YET RUN
**Commit:** none
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5`

### Summary

Manual acceptance finding: material-centric expandable Остатки (Material → expand → cells) was awkward for warehouse work. Replaced with cell-centric flat table: one row = Warehouse + StorageCell + Material + AVAILABLE. Expandable rows removed. Statistics block intentionally absent. No migration (Flyway V44).

### Key changes

- API: `listStockByCells` / `listStockCellFilterOptions` (+ JDBC cell-line projection, GROUP BY warehouse+cell+material)
- UI: flat Stocks table; cell filter; Russian quantity format via `DecimalUiFormat.formatRu`
- Legacy `listStockSummaries` / `getStockCellBreakdown` retained (unused by new Stocks screen)

### Verification

See VERIFICATION-LOG Stage 3.5.15 Stocks corrective entry (2026-09-11).

### Next

Resume manual acceptance from Склад → Остатки. Do not mark Stage 3.5.15 COMPLETE until manual PASS + final `mvn clean verify`.

---

## Stage 3.5.14 — Warehouse UI Polish — 2026-09-11

**Date:** 2026-09-11
**Stage:** Stage 3.5.14 (Warehouse Workspace / Settings UI polish)
**Base checkpoint:** `671044ce5c1f1dd7074965a6aa8d42bebd985154`
**Status:** COMPLETE (no auto-commit); Stage 3.5 IN PROGRESS; 3.5.15 IN PROGRESS (Stocks corrective done; manual acceptance resume)
**Commit:** none
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5`

### Summary

Part A verified commit `671044ce` (History multi-cell + Settings). History transfer grouping remains document×material×type — distinct Transfer events cannot share that key under current send/receive/return contract (one physical command per document; shortfall/continuation uses a new document). Added Settings authorization + stock-safety tests. Stage 3.5.14 polished Workspace/Settings UX only: empty-state copy, button hierarchy, reject dialog, numeric alignment, Settings cancel/back, secondary «Операции склада» nav. No business-logic / migration changes.

### Key changes

- UI: empty messages; document status Russian labels; primary/danger action buttons; Settings cancel + «К складу»
- Capability: secondary `warehouse.nav.operations` → `warehouse.view.workbench`
- Tests: Settings update AccessDenied + structure update stock delta; Workspace/Settings polish regressions

### Verification

See VERIFICATION-LOG Stage 3.5.14 entry (2026-09-11).

### Next

Stage 3.5.15 — Final Warehouse Acceptance (IN PROGRESS; Stocks UX corrective COMPLETE; manual acceptance READY TO RESUME).

---

## Stage 3.5.13 — Warehouse Settings — 2026-09-11

**Date:** 2026-09-11
**Stage:** Stage 3.5.13 (Warehouse Settings admin UI)
**Base checkpoint:** `e97fafebe75ac5d9e6232b7b340ee308919d2885` (+ 3.5.12 History corrective aggregation)
**Status:** COMPLETE (no auto-commit); Stage 3.5 IN PROGRESS; 3.5.14 COMPLETE (follow-on session)
**Commit:** none
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5`

### Summary

Warehouse Settings = COMPLETE as secondary admin entry («Настройки склада»). Reuses existing Warehouse / StorageCell / WarehouseResponsibility catalogue — no new settings aggregate, no material→warehouse mapping, no stock editing. Minimal public update commands for activate/deactivate + rename. Operational Workspace remains Задачи / Остатки / История.

### Prior corrective (same session)

Stage 3.5.12 History audit: multi-cell same-material Transfer Send aggregated to one primary History row (SUM qty); regression tests A/B + end-of-day date boundary.

### Key changes

- API: `UpdateWarehouseCommand` / `UpdateStorageCellCommand` (+ catalogue `findById` / `update`)
- Capability nav: `warehouse.nav.settings` → `warehouse.view.settings` (permission `warehouse.warehouse.view`)
- UI: `WarehouseSettingsViewModel` / Controller / FXML — Склады / Ячейки / Ответственные
- Architecture: forbidden-config name guard in `Stage6WarehouseArchitectureTest`

### Verification

See VERIFICATION-LOG Stage 3.5.13 entry (2026-09-11).

### Next

Stage 3.5.14 — Warehouse UI Polish = COMPLETE. Manual acceptance deferred to Stage 3.5.15.

---

## Stage 3.5.12 — История (Warehouse History) — 2026-09-11

**Date:** 2026-09-11
**Stage:** Stage 3.5.12 (Warehouse Workspace History)
**Base checkpoint:** `01f323a34cd0ada630e44a4e769919d209c424ea`
**Status:** COMPLETE (no auto-commit); Stage 3.5 IN PROGRESS; Задачи+Остатки+История COMPLETE; 3.5.13 Settings COMPLETE (same session corrective + Settings)
**Commit:** none
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5`

### Summary

Warehouse History = COMPLETE end-to-end. Read-only server-side history over completed `WarehouseOperation` + physical `WarehouseMovement` deltas (no new persisted history store). Public Query API `listHistory`; UI History tab with period (default last 30 days), material search, operation type, pagination 50, async stale-safe. Permission = existing `warehouse.stock.view`. Migration NONE / Flyway V44.

### Post-commit audit corrective (same session as 3.5.13)

Multi-cell same-material Transfer Send aggregated to one primary History row (document×material×type SUM); tests A/B + end-of-day boundary.

### Key changes

- API: `WarehouseHistoryFilter` / `WarehouseHistoryEntryView` / `WarehouseHistoryPage` + `listHistory`
- JDBC: `WarehouseHistoryReadQuery` / `JdbcWarehouseHistoryReadQuery`
- `DefaultWarehouseApi` + `WarehouseAutoConfiguration` + test support
- UI: History pane in Workspace (FXML / ViewModel / Controller) + ViewModel tests
- Integration: `WarehouseHistoryIntegrationTest` (receipt/move/consume/adjust, transfer physical qty, reject no movement, filters/security/conservation, multi-material, multi-cell)

### Verification

See VERIFICATION-LOG Stage 3.5.12 / 3.5.13 entries (2026-09-11).

### Next

Stage 3.5.14 — Warehouse UI Polish (NOT STARTED). Manual acceptance deferred to Stage 3.5.15.

---

## Stage 3.5.11A — Complete Warehouse Task Actions UI — 2026-09-11

**Date:** 2026-09-11
**Stage:** Stage 3.5.11A corrective / completion (Warehouse Operational Task Actions UI)
**Base checkpoint:** `6b55cecdd932729891f8c4239417b942a7e27de3`
**Status:** COMPLETE (no auto-commit); Stage 3.5 IN PROGRESS; Operational Tasks UI COMPLETE; 3.5.12 NEXT / NOT STARTED
**Commit:** none
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5`

### Summary

Warehouse Operational Task Actions UI = COMPLETE. Tasks tab now wires existing Stage 3.5.6–3.5.10 commands: take/takeover, transfer preparation (suggested source allocations + full/partial send), transfer receipt (destination cells + full/partial receive + reject), return materials (outstanding plan + optional cell override). UI performs no settlement/routing/stock calculations. History remains Stage 3.5.12 placeholder. Stock query (3.5.11) unchanged. Migration NONE / Flyway V44.

### Key changes

- Public read: `TransferDocumentView.documentVersion`; `suggestTransferDocumentSourceAllocations`; `listTransferDocumentReturnPlan`
- `WarehouseWorkspaceViewModel` / Controller / FXML: action matrix + editable allocation table + async commands
- `WarehouseUiErrorMapper`: stale/optimistic-lock → clear message + reload (no hidden retry)

### Verification

See VERIFICATION-LOG Stage 3.5.11A entry (2026-09-11).

### Next

Stage 3.5.12 — История (NOT STARTED). Manual acceptance deferred to Stage 3.5.15.

---

## Stage 3.5.11 corrective — Tasks inbox + permission/ALL audit — 2026-09-11

**Date:** 2026-09-11
**Stage:** Stage 3.5.11 corrective (Warehouse Workspace Tasks integration)
**Base checkpoint:** `9a7553a0789e42a06eaf79e382929456ac648795`
**Status:** COMPLETE (no auto-commit); Stage 3.5.11 COMPLETE; 3.5.12 NEXT / NOT STARTED
**Commit:** none
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5`

### Summary

Corrective after Modern Остатки: (1) replace Tasks placeholder with real Operational Inbox UI reusing Stage 3.5.5 public API (`listMyWarehouseTasks`, `takeTransferTaskInWork`); (2) confirm `warehouse.stock.view` is pre-existing Stage-6 WAREHOUSE_VIEW — keep; (3) confirm «Все мои склады» is a single server-side `listStockSummaries(null,…)` with warehouse column — keep. Default tab = Задачи. History remains placeholder. Physical transfer action buttons deferred (no prior Tasks UI; multi-line allocation out of corrective scope).

### Key changes

- `WarehouseWorkspaceViewModel` / Controller / FXML: Tasks pane, shared warehouse filter, default TASKS
- Tests extended (17 ViewModel cases)
- Stock query/aggregation/AVAILABLE semantics unchanged

### Verification

See VERIFICATION-LOG Stage 3.5.11 corrective entry (2026-09-11).

### Next

Stage 3.5.12 — История (NOT STARTED).

---

## Stage 3.5.11 — Modern Остатки — 2026-09-11

**Date:** 2026-09-11
**Stage:** UI Modernization Stage 3.5.11 (Modern Warehouse Stock View); outside Stages 0–9 numbered queue
**Base checkpoint:** `49592e11c1e0b3694bcc81fb93ba55b8f7705f8d`
**Status:** COMPLETE (no auto-commit); Stage 3.5 IN PROGRESS; 3.5.11 COMPLETE; 3.5.12 NEXT / NOT STARTED
**Commit:** none (per task)
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5`

### Summary

Replaced the legacy technical workbench as the primary «Остатки» entry with a modern Warehouse Workspace read screen. Stock summaries aggregate AVAILABLE `StockPosition` per material (server-side), with on-expand cell breakdown. No second inventory model, no Flyway migration, no stock mutations from view/search/expand/paginate.

### Key changes

- `WarehouseStockReadQuery` / `JdbcWarehouseStockReadQuery` (GROUP BY + search + pagination)
- Public DTOs + `WarehouseQueryApi.listStockSummaries` / `getStockCellBreakdown` (responsibility-scoped)
- `WarehouseWorkspaceViewModel` / Controller / FXML — tabs Задачи/Остатки/История (Остатки only)
- Capability nav `warehouse.view.workspace`; legacy `warehouse.view.workbench` remains registered
- IT + ViewModel + architecture coverage; package + V44 startup smoke

### Stock semantics

**Остаток = AVAILABLE** — matches Spec routing/availability and existing query contracts; IN_TRANSIT/BLOCKED excluded from summary quantity.

### Manual acceptance

Deferred to Stage 3.5.15 (explicit project decision for intermediate 3.5.11–3.5.14 stages).

### Verification

See VERIFICATION-LOG entry 2026-09-11 Stage 3.5.11.

### Next

Stage 3.5.12 — История (NOT STARTED).

---

## Full regression closeout — PlatformCoreIntegrationIT Failsafe classpath — 2026-09-10

**Date:** 2026-09-10
**Stage:** outside numbered Stage queue (post-3.5.10 full regression audit)
**Status:** COMPLETE (no commit); Stage 3.5.10 remains COMPLETE; Stage 3.5 IN PROGRESS; 3.5.11 NEXT / NOT STARTED
**Commit:** none; baseline HEAD `35346aad1f9afbe011a5dba1ca053208419e235d`
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5` (unchanged)

### Summary

`PlatformCoreIntegrationIT` failed under Failsafe after `spring-boot:repackage` with registry size 5 instead of 7. Membership dump showed all four business capabilities + manual `cap.integration`; missing were the two diagnostic sample capabilities gated by `tmp.capability.sample.diagnostic=true`. Surefire (pre-repackage) still registered samples. Classification **C — TEST FIXTURE DEFECT** (fat-jar Failsafe classpath), not stale expected set and not production auto-registration defect.

### Corrective

- `tmp-bootstrap-app/pom.xml`: Failsafe `classesDirectory` + exclude project artifact (replace ineffective `additionalClasspathElements`-only approach)
- `PlatformCoreIntegrationIT`: explicit expected capability id set; force `tmp.capability.sample.diagnostic=true`; keep event/component/service assertions
- Production/bootstrap capability registration code: unchanged

### Verification

- Targeted Failsafe after package: PASS
- Full root `mvn verify`: PASS
- Package + runtime startup on stage5 DB: PASS (Flyway V44)
- PartialReceive prior: NONDETERMINISTIC TEST EXPECTATION (equal created_at + UUID tie-break)

### Next

Stage 3.5.11 — Modern Остатки (NOT STARTED), after operator interactive smoke confirmation if required.

---

## Stage 3.5.10 — Requirement → Automatic Warehouse Tasks — 2026-09-10

**Date:** 2026-09-10
**Stage:** UI Modernization Stage 3.5.10 (Requirement Submit → Warehouse DRAFT transfers); outside Stages 0–9 numbered queue
**Status:** COMPLETE (no auto-commit); Stage 3.5 IN PROGRESS; 3.5.10 COMPLETE; 3.5.11 NEXT / NOT STARTED
**Commit:** none (per task); baseline HEAD `ca5c9182c5ea34ed1d9968f5e1a398c5af27c2cd`
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5`

### Summary

Production Submit orchestrates Warehouse-owned demand routing: a Material Requirement DRAFT becomes SUBMITTED, Warehouse creates grouped DRAFT Transfer Documents (full requirement quantity), and existing operational inbox shows `TRANSFER_PREPARATION`. Submit does not move stock. Stage 3.5.7 remains the only continuation creator at actual partial send.

### Key changes

- Warehouse `WarehouseDemandCommandApi.createRoutedTransferDocuments` reuses `MaterialSourceRoutingService`; `createDemandDraft` shares `insertOrdinaryDraft` without `WarehouseResponsibilityGuard`
- Production `SubmitMaterialRequirementService`: `FOR UPDATE`, `expectedVersion` on first submit, idempotent SUBMITTED retry, one REQUIRED outer transaction
- Flyway V44: `DRAFT|SUBMITTED` + submission metadata CHECK; `material_requirement_generated_documents`; `material_requirement_routing_snapshot` (uncovered_quantity audit-only)
- UI: «Отправить требование»; auth `production.transfer.create` only
- ArchUnit: UI must not call demand/reference APIs; Production must not call user-facing `createTransferDocument`

### Next

Stage 3.5.11 — Modern Остатки (NOT STARTED).

---

## Stage 3.5.9 Corrective — Material Requirement concurrency + Warehouse reference boundary — 2026-09-09


**Date:** 2026-09-09
**Stage:** UI Modernization Stage 3.5.9 corrective (outside Stages 0–9 numbered queue)
**Status:** COMPLETE (no auto-commit); Stage 3.5 IN PROGRESS; 3.5.9 COMPLETE; 3.5.10 NEXT / NOT STARTED
**Commit:** none (per task); baseline HEAD `cafd797be06d736f3398ce03bed3ea4eafd247ef`

### Summary

Closed TOCTOU optimistic-lock race on Material Requirement quantity edits and removed hidden Warehouse user-permission dependency from Material Requirement prepare/edit.

### Key changes

- `MaterialRequirementService.changeQuantity(..., expectedVersion)`: single load → compare → mutate → repository optimistic UPDATE; facade `requireExpectedVersion` removed
- Real PostgreSQL concurrent IT: exactly one winner / one `MaterialRequirementOptimisticLockException` / final version N+1
- New Warehouse-owned `WarehouseReferenceQueryApi` + `DefaultWarehouseReferenceQueryApi` (no RBAC / no responsibility / no mutation)
- Production `WarehouseReferenceQueryPort` / adapter for destination warehouse existence+active and Spec→MaterialReference identity candidates
- User-facing `WarehouseQueryApi.listWarehouses` / `listMaterialReferences` guards unchanged
- No V44 / schema change

### Next

Stage 3.5.10 — Requirement → Automatic Warehouse Tasks (NOT STARTED).

---

## Stage 3.5.9 — Production Material Requirement Refactor — 2026-09-09

**Date:** 2026-09-09
**Stage:** UI Modernization Stage 3.5.9 (Production Material Requirement DRAFT); outside Stages 0–9 numbered queue
**Status:** COMPLETE (no auto-commit); Stage 3.5 IN PROGRESS; 3.5.9 COMPLETE; 3.5.10 NEXT / NOT STARTED
**Commit:** none (per task); baseline HEAD `992401f8ea81acd435b80efb87c5648873766a5d`

### Summary

Replaced Stage 7 active Material Transfer Template recommendation workflow with Production-owned Material Requirement DRAFT: selected Order Items → frozen Specifications → aggregated single `quantity` → master edit. Destination-only warehouse (`ProductionDestinationWarehouse` / `productionWarehouseId`). No source routing, no Warehouse Transfer Documents / Tasks / stock mutation, no Submit (Stage 3.5.10).

### Key changes

- Domain/API: `MaterialRequirement` / Line / Views; `prepareMaterialRequirement` + `changeMaterialRequirementQuantity`
- Flyway V43: `production.material_requirements` (+ lines + source items); legacy V27/V28 template tables retained for history
- Deleted active: `MaterialTransferRecommendationCalculator`, `MaterialTransferTemplateService`, `ProductionWarehouseScope`
- Availability: destination + sum of other active warehouses (informational); no recommendation formula
- UI: «Запросить материалы»; item checkboxes; DRAFT panel Артикул|Наименование|Цвет|Количество|Ед.
- Legacy: template JDBC + logical transfer receipt kept for historical records

### Next

Stage 3.5.10 — Requirement → Automatic Warehouse Tasks (NOT STARTED).

---

## Stage 3.5.8.3 — Reject + Physical Return + Final Settlement — 2026-09-09

**Date:** 2026-09-09
**Stage:** UI Modernization Stage 3.5.8.3 (Warehouse Transfer Document reject + TRANSFER_RETURN); outside Stages 0–9 numbered queue
**Base checkpoint:** `53cbaf966df391b5426ce1356206b8eac991f196`
**Status:** COMPLETE (no auto-commit); Stage 3.5 IN PROGRESS; 3.5.8 COMPLETE; 3.5.9 NOT STARTED
**Commit:** none (per task)
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5` (NOT `tmp-stage34-smoke-pg`)

### Summary

Completed post-send physical settlement. Whole-document reject sets RETURN_PENDING/REJECTED with mandatory reason, no stock mutation, and no continuation. Physical return via WarehouseOperationEngine.transferReturn (TRANSFER_RETURN) restores source AVAILABLE from IN_TRANSIT with per-sendAllocation conservation; settlement SETTLED preserves ACCEPTED/REJECTED metadata; Document Engine closes atomically. Document-managed transfer status and public receive/task Javadoc corrected.

### Locked decision

Full reject MUST NOT automatically create a continuation.

### Key changes

- Flyway V42: TRANSFER_RETURN in operation/movement CHECKs + `transfer_return_settlement_item`
- `WarehouseTransferRejectService` / `WarehouseTransferReturnService`
- Domain transitions `markRejectedAndReturnPending` / `markReturnedAndSettled`
- Engine `transferReturn` (same-cell allowed); onClose accepted+returned=sent
- Public API reject/return commands; task/document rejection reason fields; status corrective
- Production/UI test stubs only for new CommandApi methods

### Verification

Targeted warehouse + architecture PASS; quick build PASS; jpackage TMP.exe rebuilt; runtime Flyway validated 42 / schema V42; stock_positions 31 / sum 1257.9 preserved.

### Next

Stage 3.5.9 Production Material Requirement Refactor = NOT STARTED.

---

## Stage 3.5.8.2 — Partial Acceptance + RECEIVE_SHORTFALL + RETURN_PENDING — 2026-09-09

**Date:** 2026-09-09
**Stage:** UI Modernization Stage 3.5.8.2 (Warehouse Transfer Document partial receive); outside Stages 0–9 numbered queue
**Base checkpoint:** `ea8b469d0215a37514fb770daf837e66bc11f0e5`
**Status:** COMPLETE (no auto-commit); Stage 3.5 IN PROGRESS; 3.5.8 IN PROGRESS; 3.5.8.3 NOT STARTED
**Commit:** none (per task)
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5` (NOT `tmp-stage34-smoke-pg`)

### Summary

Extended document receive to allow partial acceptance without shrinking the immutable POSTED original. Accepted quantity is physically received; outstanding remains IN_TRANSIT; settlement becomes RETURN_PENDING/ACCEPTED; one RECEIVE_SHORTFALL continuation DRAFT inherits the same source/destination route via an internal continuation factory (no current-user source responsibility re-check). Inbox projects RETURN_MATERIALS for source-responsible users. Full receive path remains SETTLED+CLOSED. Full reject is explicitly out of scope (3.5.8.3; no auto-continuation on full reject).

### Locked later decision (3.5.8.3)

Full reject MUST NOT automatically create a continuation.

### Key changes

- `TransferContinuationReason.RECEIVE_SHORTFALL` (no Flyway; VARCHAR reason)
- `WarehouseTransferReceiveService` partial path + coverage/mapping
- `createContinuation(...)` shared internal factory; SHORTFALL reuses it
- Settlement `markAcceptedAndReturnPending`; receive result `continuationDocumentId`
- Inbox `RETURN_MATERIALS` + take-in-work source responsibility
- Corrective: genuine batch `findByDocumentIds`; real V40→V41 migration IT
- No V42 / TRANSFER_RETURN / reject / UI

### Verification

See VERIFICATION-LOG entry 2026-09-09 Stage 3.5.8.2.

---

## Stage 3.5.8.1 — Settlement + Full Document Receive + Receiver Task — 2026-09-09

**Date:** 2026-09-09
**Stage:** UI Modernization Stage 3.5.8.1 (Warehouse Transfer Document full receive); outside Stages 0–9 numbered queue
**Base checkpoint:** `282f0cf68ab0262161bb377b4b6737ac791a2c0a`
**Status:** COMPLETE (no auto-commit); Stage 3.5 IN PROGRESS; 3.5.8 IN PROGRESS; 3.5.8.2 NOT STARTED
**Commit:** none (per task)
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5` (NOT `tmp-stage34-smoke-pg`)

### Summary

Introduced Warehouse-owned post-send settlement (`AWAITING_RECEIPT`→`SETTLED`) and document-level full receive. Receiver supplies line→destination-cell quantities; server maps deterministically onto send allocations (`created_at, id`) and executes `WarehouseOperationEngine.transferReceive` segments in one ACID TX, then closes the Document Engine document. Legacy `receiveTransfer(sendOpId)` is blocked for document-managed sends; `getTransferStatus` derives RECEIVED from settlement for those ops without claiming `TransferOperationContext`. Destination-scoped `TRANSFER_RECEIPT` inbox tasks reuse `transfer_task_state`.

### Locked later decision (3.5.8.3)

Full reject MUST NOT automatically create a continuation.

### Key changes

- Flyway `V41__transfer_document_settlement.sql` (header + receipt items + POSTED backfill)
- `WarehouseTransferReceiveService` + public `receiveTransferDocument`
- Processor: create settlement on POST; `onClose` conservation guard
- Inbox `TRANSFER_RECEIPT`; take-in-work destination responsibility
- Legacy receive bypass + document-managed status path

### Verification

See VERIFICATION-LOG entry 2026-09-09 Stage 3.5.8.1.

---

## Stage 3.5.7 — Shortfall / Automatic Continuation Transfer — 2026-09-08

**Date:** 2026-09-08
**Stage:** UI Modernization Stage 3.5.7 (Warehouse Transfer Document shortfall / continuation); outside Stages 0–9 numbered queue
**Base checkpoint:** `f0bc77cbc2db38d6f9fa4aeae63a743743adf56c`
**Status:** COMPLETE (no auto-commit); Stage 3.5 IN PROGRESS; 3.5.8 NOT STARTED
**Commit:** none (per task)
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5` (NOT `tmp-stage34-smoke-pg`)

### Summary

Extended Transfer Document physical SEND to allow under-supply without dual quantity fields. On shortfall the orchestrator shrinks the DRAFT original payload to actual sent quantities (preserving sent line IDs), creates one SHORTFALL continuation DRAFT for remainder (same source/destination, new line IDs, immediate-parent lineage), then POSTs the adjusted original. Processor exact-coverage invariant unchanged. Full send path unchanged. Continuation is the operational notification (NEW inbox task).

### Key changes

- Flyway `V40__transfer_document_continuation_lineage.sql` (pair CHECK; warehouse-internal self-FK)
- `TransferContinuationReason.SHORTFALL`; immutable lineage on `WarehouseTransferDocument`
- `TransferDocumentSendAllocationValidator.analyzeSendSupply` (0≤sent≤requested; reject all-zero/over)
- `WarehouseTransferSendService` shortfall path + `createShortfallContinuation` internal API
- Public DTO additives: send `continuationDocumentId`; view/task lineage fields
- Integration coverage: 100→98→2, multi-line, multi-cell, full-send regression, rollback, concurrency, V40

### Verification

See VERIFICATION-LOG entry 2026-09-08 Stage 3.5.7.

---

## Stage 3.5.6 — Physical Multi-Line Send — 2026-09-08

**Date:** 2026-09-08
**Stage:** UI Modernization Stage 3.5.6 (Warehouse Transfer Document physical SEND); outside Stages 0–9 numbered queue
**Base checkpoint:** `48155a5db78e8f0abaad2ca588ad78212870696a`
**Status:** COMPLETE (no auto-commit); Stage 3.5 IN PROGRESS; 3.5.7 NOT STARTED
**Commit:** none (per task)
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5` (NOT `tmp-stage34-smoke-pg`)

### Summary

Implemented atomic full-document physical SEND for Warehouse-owned multi-line Transfer Documents. Caller supplies explicit source-cell allocations; orchestrator stages execution-link rows, POSTs via Document Engine; processor runs one `WarehouseOperationEngine.transferSend` per allocation with deferred destination `TransferOperationContext`. Same local ACID TX: allocations + ops + movements + stock + contexts + DRAFT→POSTED + task clear. Inbox 2000-doc scan cap removed; Document Engine search order deterministic (`created_at DESC, id ASC`). No UI, no receive, no continuation, no partial send.

### Key changes

- Flyway `V39__transfer_document_send_allocation.sql` (+ composite same-document line FK)
- `WarehouseTransferSendService` + `sendTransferDocument` public command
- `WarehouseTransferDocumentProcessor.onPost` physical execution + direct-post protection
- `lockByDocumentId` payload row lock; task state clear on success
- Inbox page-until-short-batch; Document Engine stable search ORDER BY
- Integration coverage: happy path, rollback, validation, concurrency, >2000 inbox, V39 schema

### Verification

See VERIFICATION-LOG entry 2026-09-08 Stage 3.5.6.

---

## Stage 3.5.5 — Tasks / Operational Inbox Foundation — 2026-09-08

**Date:** 2026-09-08
**Stage:** UI Modernization Stage 3.5.5 (Warehouse operational inbox); outside Stages 0–9 numbered queue
**Base checkpoint:** `9b537613b0afc9688150e3a038af76542949a4a7`
**Status:** COMPLETE (no auto-commit); Stage 3.5 IN PROGRESS; 3.5.6 NOT STARTED
**Commit:** none (per task)
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5` (NOT `tmp-stage34-smoke-pg`)

### Summary

Implemented Warehouse-owned operational inbox projection for DRAFT `warehouse.transfer` documents as `TRANSFER_PREPARATION` tasks (ADR-037 / Spec §15A). Informational «Взять в работу» with non-exclusive takeover; worker assignment in `warehouse.transfer_task_state` (V38); source warehouse change clears worker atomically; delete cascades via payload FK. No UI, no stock mutation, no Document Engine task document, no Stage 3.5.6 physical send.

### Key changes

- Flyway `V38__warehouse_transfer_task_state.sql`
- `TransferTaskStateRepository` / JDBC UPSERT; batch payload + assignment reads
- `WarehouseOperationalInboxService` + public `listMyWarehouseTasks` / `takeTransferTaskInWork`
- Source-change clear inside Transfer Document update transaction
- Integration + schema tests; Production/UI stub compile compatibility only

### Verification

See VERIFICATION-LOG entry 2026-09-08 Stage 3.5.5.

---

## Stage 3.5.4 — Automatic Source Routing + Source Cell Suggestion — 2026-09-08

**Date:** 2026-09-08
**Stage:** UI Modernization Stage 3.5.4 (Automatic Source Routing + Source Cell Suggestion); outside Stages 0–9 numbered queue
**Base checkpoint:** `27c98b579746aadcf7b9e004cdc839b4eef4067d`
**Status:** COMPLETE (no auto-commit); Stage 3.5 IN PROGRESS; 3.5.5 NOT STARTED
**Commit:** none (per task)
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5` (NOT `tmp-stage34-smoke-pg`)

### Summary

Implemented Warehouse capability query/planning for automatic source warehouse selection by AVAILABLE stock (ADR-037) and deterministic source-cell suggestions. Batch-friendly JDBC aggregation (AVAILABLE only; active warehouse/cell; destination excluded). No stock mutation, reservation, Transfer Document, WarehouseOperation, UI, Production workflow change, or DB migration.

### Key changes

- `AvailableStockAggregationQuery` + `JdbcAvailableStockAggregationQuery` (single IN/SUM/GROUP BY query)
- `MaterialSourceRoutingService` (warehouse selection + greedy cell suggestion + tie-breakers)
- Additive `WarehouseQueryApi.routeMaterials` / `routeMaterial` + public DTOs
- `DefaultWarehouseApi` / `WarehouseAutoConfiguration` wiring (no RBAC/responsibility on routing)
- Unit + JDBC IT coverage; Production/UI test stub compile compatibility only

### Verification

See VERIFICATION-LOG entry 2026-09-08 Stage 3.5.4.

---

## Stage 3.5.3 — Deferred Destination Cell at Receive — 2026-09-08

**Date:** 2026-09-08
**Stage:** UI Modernization Stage 3.5.3 (Deferred Destination Cell at Receive); outside Stages 0–9 numbered queue
**Base checkpoint:** `89dcdc19d88f5d391a69d7b8ba703f0593222038`
**Status:** COMPLETE (no auto-commit); Stage 3.5 IN PROGRESS; 3.5.4 NOT STARTED
**Commit:** none (per task)
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5` (NOT `tmp-stage34-smoke-pg`)

### Summary

Evolved low-level Warehouse transfer so destination storage cell may be absent until receive (ADR-037). Added internal `createDeferredDestinationDraft` + `receiveFromSend(sendId, cellId)`; legacy draft/receive with preselected cell unchanged. Flyway V37 makes `destination_storage_cell_id` nullable. Exactly-once claim now persists actual destination cell atomically. Stage 3.5.2 correctives: stable Transfer Document title; real post-create payload rollback test. No Transfer Document POST, no multi-line send/receive, no UI, no Production migration.

### Key changes

- Flyway `V37__transfer_context_deferred_destination_cell.sql`
- `TransferOperationContext` optional cell + `claimReceiveIfAbsent(..., actualCell)`
- `WarehouseTransferService` deferred draft / explicit receive + catalogue membership validation
- Query DTO null-safety; Transfer Document title `Перемещение материалов`
- Targeted unit/IT/schema/Production compatibility tests; UI test stubs for Transfer Document API (compile)

### Verification

See VERIFICATION-LOG entry 2026-09-08 Stage 3.5.3.

---

## Stage 3.5.2 — Warehouse Transfer Document Foundation — 2026-09-08

**Date:** 2026-09-08
**Stage:** UI Modernization Stage 3.5.2 (Transfer Document Foundation); outside Stages 0–9 numbered queue
**Base checkpoint:** `955708a315fe5150545eeb29bd6e34e045bbb6c9`
**Status:** COMPLETE (no auto-commit); Stage 3.5 IN PROGRESS; 3.5.3 NOT STARTED
**Commit:** none (per task)
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5` (NOT `tmp-stage34-smoke-pg`)

### Summary

Implemented Warehouse-owned multi-line Transfer Document foundation (ADR-037 / ADR-028): Document Engine type `warehouse.transfer`, minimal processor (POST unsupported; onDelete deletes payload), typed payload tables (header + ordered lines), `payload_revision` optimistic lock, create/update/delete/get application APIs with RBAC + responsibility guards. No stock mutation. Old one-line `createTransferDraft`/`sendTransfer`/`receiveTransfer` unchanged. Production integration unchanged. Test-only `permitAll` / `UnauthenticatedAuthenticationService` removed from production sources.

### Key changes

- Flyway `V36__warehouse_transfer_document.sql` (+ `documents.document_types` seed)
- Domain/repository/JDBC/service/processor + public API DTOs
- `WarehouseAutoConfiguration` Document Engine wiring + processor registrar
- Targeted domain/IT/auth/compat/architecture tests
- Stage control docs

### Verification

See VERIFICATION-LOG entry 2026-09-08 Stage 3.5.2.

---

## Stage 3.5.1 — Warehouse Responsibility — 2026-09-08

**Date:** 2026-09-08
**Stage:** UI Modernization Stage 3.5.1 (Warehouse Responsibility); outside Stages 0–9 numbered queue
**Base checkpoint:** `1f15ba2b5118644b16445ca17361563dcf628848`
**Status:** COMPLETE (no auto-commit); Stage 3.5 IN PROGRESS; 3.5.2 NOT STARTED
**Commit:** none (per task)
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5` (NOT `tmp-stage34-smoke-pg`)

### Summary

Implemented User↔Warehouse many-to-many responsibility (ADR-037): Flyway V35 table + one-time compatibility backfill (users with effective `warehouse.*` × existing warehouses), JDBC repository, `WarehouseResponsibilityGuard` (current session via Security public API; no admin bypass), public assign/remove/list + `listMyWarehouses`, operational mutation guards (RBAC + responsibility) including generic `executeWarehouseOperation` and inventory. Structural catalogue admin remains RBAC-only. Global `listWarehouses` / `checkAvailability` unchanged for Production. No Warehouse UI.

### Key changes

- `tmp-warehouse` Flyway `V35__warehouse_user_responsibility.sql`
- Responsibility repository/guard + `DefaultWarehouseApi` wiring
- Public API: `assignUserToWarehouse`, `removeUserFromWarehouse`, `listResponsibleUserIds`, `listMyWarehouses`
- Targeted tests + Stage6 ArchUnit Security-internals rule
- Warehouse Spec §15A admin API note; Stage 3.5 control docs

### Verification

See VERIFICATION-LOG entry 2026-09-08 Stage 3.5.1.

---

## Stage 3.5.0 — Warehouse Architecture Alignment — 2026-09-08

**Date:** 2026-09-08
**Stage:** UI Modernization Stage 3.5.0 (Warehouse Start Gate / architecture alignment); outside Stages 0–9 numbered queue
**Base checkpoint:** `233df326f9da9cf8fecbac374b49c79169f87743`
**Status:** COMPLETE (documentation only; no auto-commit); Stage 3.5 IN PROGRESS; 3.5.1 NOT STARTED
**Commit:** none (per task)
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5` (NOT `tmp-stage34-smoke-pg`)

### Summary

Audited Warehouse foundation + Production integration. Created ADR-037 (operational workflow, responsibility, automatic routing, continuation). Superseded ADR-013 (full-only transfer) and ADR-014 (SPLIT). Qualified ADR-035 (recommendation / fixed main warehouse / Production multi-line grouping superseded in target scope; plan/fact + Warehouse ownership retained). Aligned Warehouse Spec v1.8, Production Spec v2.6 boundary (CURRENT vs TARGET), UI Standard §39B. Preserved Stage 6 inventory invariants. No Java/FXML/CSS/migration.

### Key changes

- `docs/.../05-ADR/TMP-Architecture-Decisions.md` (v1.14, ADR-037)
- `docs/.../11-Warehouse/Warehouse-Specification.md` (v1.8)
- `docs/.../12-Production/12-Production-Specification.md` (v2.6)
- `docs/.../16-UI-UX/TMP-UI-Standard.md` (v1.2 §39B)
- Stage control: STATUS, CONTEXT-MAP, STAGE-3.5-WAREHOUSE.md, VERIFICATION-LOG

### Verification

See VERIFICATION-LOG entry 2026-09-08 Stage 3.5.0.

---

## UI Corrective — Orders Customer DESC Sort + Roles Read-Only Tree + Assignment UX — 2026-09-07

**Date:** 2026-09-07
**Stage:** UI Modernization corrective (Orders 3.4 + Roles 3.2); outside Stages 0–9 queue
**Base checkpoint:** `110e8449acfa0a5d73d0f63905e1a1620f86c250`
**Status:** IMPLEMENTED / FINAL MANUAL UI ACCEPTANCE PENDING (no auto-commit); Stage 3.5 Warehouse NOT STARTED (superseded by 3.5.0 entry above for Stage 3.5 status)
**Commit:** none (per task)
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5` (NOT `tmp-stage34-smoke-pg`)

### Summary

(A) Customer column sort: null/blank/whitespace always last for ASC and DESC (direction applies only to non-empty names; no `reversed()` of `nullsLast`). (B) Roles permission tree read-only without `PERMISSIONS_ASSIGN` via custom `CheckBoxTreeCell` + selection guards; expand/collapse/search preserved; Apply hidden. Filtered group checkbox semantics intentionally visible-only (locked by regression test). (C) Assignment section requires `ROLES_ASSIGN` AND `USERS_VIEW` (`canUseUserAssignment`); no broken user-search UI; backend mutation auth unchanged.

### Key changes

- `OrderOperationalListSorter` customer comparator + sorter tests
- `RoleAdministrationViewModel` `canViewUsers` / `canUseUserAssignment`; search gated
- `RoleAdministrationController` `PermissionCheckBoxTreeCell`, assignment bind, read-only guards
- TMP UI Standard §39.2 + §39A

### Verification

See VERIFICATION-LOG entry 2026-09-07.

---

## UI Corrective — Orders Global Sorting + Roles Permission Tree / User Assignment UX — 2026-09-04

**Date:** 2026-09-04
**Stage:** UI Modernization corrective (Orders 3.4 + Roles 3.2); outside Stages 0–9 queue
**Base checkpoint:** `09720d760a0e4c0a85adbb561f14cf9bd563cd6d`
**Status:** IMPLEMENTED / FINAL MANUAL UI ACCEPTANCE PENDING (no auto-commit); Stage 3.5 Warehouse NOT STARTED
**Commit:** none (per task)
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5` (NOT `tmp-stage34-smoke-pg`)

### Summary

(A) Orders table sorting now sorts the full matched operational set before pagination (ViewModel `sortField`/`sortDirection`; type-aware comparators; status business rank; default createdAt DESC). TableView local page-only sort disabled via sortPolicy. (B) Roles detail: assignment block above permission tree; namespace-grouped CheckBoxTree with tri-state parents; desired/actual permission sets + transactional `setRolePermissions`; user search + `listRolesForUser` + assign/revoke via checkbox + Apply (no separate Revoke).

### Key changes

- `OrderOperationalListSorter`, `OrderListSortField`, `OrderListSortDirection`, list service/request/VM/controller
- Security: `setRolePermissions`, `listRolesForUser`, `searchUsers` / JDBC search
- Roles FXML/Controller/ViewModel tree + assignment UX
- TMP UI Standard §39.2 + §39A; Security Spec Role section

### Verification

See VERIFICATION-LOG entry 2026-09-04.

---

## UI Modernization Stage 3.4.6 — Order List Selection Scroll + Item Create Permission — 2026-09-03

**Date:** 2026-09-03
**Stage:** UI Modernization 3.4.6; outside Stages 0–9 queue
**Base checkpoint:** `401bcaebdef743c617b5f3e62feb6b3e4163179e`
**Status:** IMPLEMENTED / FINAL MANUAL UI ACCEPTANCE PENDING (no auto-commit); Stage 3.5 Warehouse NOT STARTED
**Commit:** none (per task)
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5` (NOT `tmp-stage34-smoke-pg`)

### Summary

(A) Ordinary TableView click/keyboard selection no longer calls `scrollTo` when the same order is already selected (`orderId` equality). `scrollTo` remains for programmatic restore (Back memento / initial bind when TableView does not yet have that selection). (B) `itemCreateEntry` now requires `ORDER_ITEM_CREATE_PERMISSION`; `editItemEntry` already used edit permission; spec/view routes unchanged.

### Key changes

- `OrderListController.applyViewModelSelection`
- `UiShellAutoConfiguration.itemCreateEntry` permission
- TMP UI Standard §39.2 / §39.6

### Verification

See VERIFICATION-LOG entry 2026-09-03 Stage 3.4.6.

---

## UI Modernization Stage 3.4.5 — Direct Specification Navigation + Customer Filter Corrective — 2026-09-03

**Date:** 2026-09-03
**Stage:** UI Modernization 3.4.5; outside Stages 0–9 queue
**Base checkpoint:** `31d7e79aa79da55883cfc11daa78596583d34398`
**Status:** IMPLEMENTED / FINAL MANUAL UI ACCEPTANCE PENDING (no auto-commit); Stage 3.5 Warehouse NOT STARTED
**Commit:** none (per task)
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5` (NOT `tmp-stage34-smoke-pg`)

### Summary

(A–C) Existing item double-click/Enter opens Specification directly; OrderItemEditor remains Create + explicit **Изменить данные позиции** (context menu, only when actually editable). Shell history uses `specificationEntry(itemId)` / `editItemEntry(itemId)` without a hidden item-editor hop on the normal path. (D) Item operational status: **Редактируется** only when parent `DRAFT` and item `DRAFT`; otherwise pre-transfer → **Готова к передаче** (`READY_FOR_TRANSFER` presentation-only). (E) Spec header shows quantity + same operational status. (F–L) Customer filter supports REF / NAME / UNASSIGNED keys; named null-ref Orders appear by name (not «Без заказчика»); visual merge of same display REF+NAME; prefs v2 with v1 backward compatibility.

### Key changes

- `OrderItemListController` / `OrderItemListViewModel`: openSpecification / editItem / cancelItem + context menu guards
- `UiShellAutoConfiguration.OrderScreenNavigationBridge`: `specificationEntry` / `editItemEntry`
- `OrderItemOperationalStatus.READY_FOR_TRANSFER` + deriver `isItemDataEditable`
- `CustomerFilterKey` / `CustomerFilterOption`; OM `OrderCustomerOptionDto` identity kinds + `customerNames` criteria + JDBC catalogue/filter
- `OrderListFilterPreference` VERSION=2 codec

### Verification

See VERIFICATION-LOG entry 2026-09-03 Stage 3.4.5.

---

## UI Modernization Stage 3.4.4 — Final Functional Corrective + Order Import UX — 2026-09-03

**Date:** 2026-09-03
**Stage:** UI Modernization 3.4.4; outside Stages 0–9 queue
**Base checkpoint:** `52edb573b0f2b8617dc41d462edf573acf6b9e84`
**Status:** IMPLEMENTED / FINAL MANUAL UI ACCEPTANCE PENDING (no auto-commit); Stage 3.5 Warehouse NOT STARTED
**Commit:** none (per task)
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5` (NOT `tmp-stage34-smoke-pg`)

### Summary

(A) New Order always opens explicit CREATE (`openCreate`) with `ORDER_CREATE_PERMISSION`; after first save history replaces create entry with stable existing-order route. (B) Item Production read discriminates SUCCESS_WITH_STATE / SUCCESS_NOT_ACCEPTED / UNAVAILABLE — not-yet-accepted ≠ Status unavailable. (C) Item list pagination (page size 50) + session memento + batch `getItemProductionStatesByOrderId`. (D) Spec table width prioritizes Article/Name. (E–L) Import-first UX: auto-validation, unified problems, ACTIVE/immutability confirmation, success actions.

### Key changes

- `OrderScreenNavigationBridge.createEditorEntry` always `openCreate`; `setOnOrderCreated` → `replaceCurrent(editorEntry)`
- `ItemProductionReadResult` + `ItemProductionStateReader` + deriver update; Production Public Query batch by order
- `OrderItemListViewModel` pagination + `OrderItemListMemento`
- Spec column redistribute (~35% Article / ~65% Name)
- Order Import FXML/VM/Controller redesign + confirmation dialog

### Verification

See VERIFICATION-LOG entry 2026-09-03 Stage 3.4.4.

---

## UI Modernization Stage 3.4.3 — Final Orders UX Corrective — 2026-09-03

**Date:** 2026-09-03
**Stage:** UI Modernization 3.4.3; outside Stages 0–9 queue
**Base checkpoint:** `2c9b9f4bde8e1e31b98ef4fe9afa79613f9fe394`
**Status:** IMPLEMENTED / FINAL MANUAL UI ACCEPTANCE PENDING (no auto-commit); Stage 3.5 Warehouse NOT STARTED
**Commit:** none (per task)
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5` (NOT `tmp-stage34-smoke-pg`)

### Summary

Full Final Orders UX Corrective: (A) customer filter failure ≠ empty success + DISTINCT ON latest name; (B) global soft green TableView selection; (C) brighter dedicated status-indicator tokens; (D–E) item list columns/open/operational status; (F) simplified item card with facade Save; (G–L) simplified specification (dialog/context-menu, no revision chrome); (M) revision abstraction via UI facades; (O) TMP-UI-Standard §§39.6–39.9.

### Key changes

- Customer: `Optional` load result; popup not opened on failure; SQL `DISTINCT ON (customer_ref) … ORDER BY created_at DESC`
- Theme: `-tmp-table-selection-bg`; `-tmp-status-indicator-*`; dots radius 6
- `OrderItemOperationalStatus` / deriver; `OperationalStatusIndicator`; `DecimalUiFormat`
- `OrderItemDocumentUiService.saveNewItem` / `saveExistingItem`; `CurrentOrderItemSpecificationUiService`
- Item list / card / spec FXML+VM+Controller modernization; `SpecificationLineDialogs`
- Row ordering kept via context menu (business line numbers on save)

### Verification

See VERIFICATION-LOG entry 2026-09-03 Stage 3.4.3 Final Orders UX Corrective.

---

## UI Modernization Stage 3.4.3 Parts D–N — Item List / Item Card / Spec Editor — 2026-09-03

**Date:** 2026-09-03
**Stage:** UI Modernization 3.4.3 (continuation); Parts A–C retained
**Status:** SUPERSEDED by full Stage 3.4.3 Final Orders UX Corrective entry above
**Commit:** none (per task)

### Summary

Modernized Order Item List, Order Item Card, and Specification Editor: operational status indicators, facade-based Save, current-spec open, dialog-driven material lines with auto-persist, no technical revision/draft/post chrome.

### Key changes

- Item list: columns Код позиции / Наименование / Количество / Статус; `OrderItemListRow`; double-click/Enter open; Production facts → operational status
- Item card: `saveNewItem`/`saveExistingItem`; `CurrentOrderItemSpecificationUiService`; editable vs read-only chrome
- Spec editor: modal add/edit, context menu move/delete, `persistWorkingCopy()`, `DecimalUiFormat`, product-code header
- `UiShellAutoConfiguration` wiring; TMP-UI-Standard §§39.6–39.9

### Verification

See VERIFICATION-LOG entry 2026-09-03 Stage 3.4.3 Final Orders UX Corrective.

---

## UI Modernization Stage 3.4.3 — Final UI & Customer Filter Corrective — 2026-09-03

**Date:** 2026-09-03
**Stage:** UI Modernization 3.4.3; outside Stages 0–9 queue
**Base checkpoint:** `2c9b9f4bde8e1e31b98ef4fe9afa79613f9fe394`
**Status:** IMPLEMENTED / FINAL MANUAL UI ACCEPTANCE PENDING (no auto-commit); Stage 3.5 Warehouse NOT STARTED
**Commit:** none (per task)
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5` (NOT `tmp-stage34-smoke-pg`)

### Summary

Four narrow fixes: (1) customer popup load failure must not open popup / rewrite selection; (2) one `customerRef` = one catalogue option with latest name; (3) global soft translucent green TableView selection; (4) brighter dedicated status-indicator dots without changing generic success/danger/warning tokens.

### Key corrective changes

- `loadCustomerOptions()` → `Optional<List<…>>`; controller skips popup on empty Optional
- Popup Apply guard: empty rows never imply select-all via `allMatch`
- `listKnownCustomers` SQL: `DISTINCT ON (customer_ref) … ORDER BY created_at DESC, order_id DESC`
- `tmp-theme.css`: `-tmp-table-selection-bg` / hover; focused+unfocused selected rows
- Dedicated `-tmp-status-indicator-*` tokens; status dots radius 5→6
- TMP-UI-Standard §§12 / 39 updated

### Verification

See VERIFICATION-LOG entry 2026-09-03 Stage 3.4.3.

---

## UI Modernization Stage 3.4.2 — Final Acceptance Corrective — 2026-09-03

**Date:** 2026-09-03
**Stage:** UI Modernization 3.4.2 (Orders customer-filter corrective); outside Stages 0–9 queue
**Base checkpoint:** `6271789a58ee0b4769e9414d642b16c4c91442ed`
**Status:** IMPLEMENTED / FINAL MANUAL UI ACCEPTANCE PENDING (no auto-commit); Stage 3.5 Warehouse NOT STARTED
**Commit:** none (per task)
**Working DB:** `tmp-stage5-pg` → `localhost:55432/tmp_gui_stage5` (NOT `tmp-stage34-smoke-pg`)

### Summary

Final corrective for Orders customer filter: (1) known-customer catalogue is period-independent; (2) catalogue load failure must not reconcile or rewrite preferences.

### Key corrective changes

- Replaced period-bound `listWorklistCustomers(from,to)` with `listKnownCustomers()` (`SELECT DISTINCT` across all Orders)
- ViewModel reconciles only after successful known-customer load; outside-period customers are not stale
- Load failure: keep selection/preference, user-facing `OrderUiErrorMapper` error, technical log via `System.Logger`
- TMP-UI-Standard §39.3 updated for period-independent catalogue + failure semantics

### Verification

See VERIFICATION-LOG entry 2026-09-03 Stage 3.4.2.

---

## UI Modernization Stage 3.4.1 — Orders Corrective Pass — 2026-09-03

**Date:** 2026-09-03
**Stage:** UI Modernization 3.4.1 (Orders corrective); outside Stages 0–9 queue
**Base checkpoint:** `a022bc9ec83754056cf2df021a3c916e41ad4a88`
**Status:** IMPLEMENTED / ACCEPTANCE PENDING (no auto-commit); Stage 3.5 Warehouse NOT STARTED
**Commit:** none (per task)

### Summary

Corrective pass for four Stage 3.4 gaps: (A) never map Production AccessDenied/technical failure to fake zero facts / «Ожидает производства»; (B) reconcile stale customer preference refs; (C) forbid clearing the last status checkbox; (D) rebuild package + launch + programmatic FX smoke (interactive GUI still pending — no desktop robot).

### Key corrective changes

- `OrderOperationalStatus.STATUS_UNAVAILABLE` presentation-only; list always includes unavailable rows
- `OrderOperationalListService` / `OrderEditorViewModel` stop fabricating `NOT_ACCEPTED` empty facts on AccessDenied/RuntimeException
- Customer selection = `persisted ∩ current options`; empty subset → select-all; cleaned preference rewrite once
- Last selected status checkbox disabled / cannot clear; codec empty statuses → defaults
- TMP-UI-Standard §39.1 / §39.3 updated

### Verification

See VERIFICATION-LOG entry 2026-09-03 Stage 3.4.1.

---

## UI Modernization Stage 3.4 — Orders — 2026-09-03

**Date:** 2026-09-03
**Stage:** UI Modernization 3.4 (Orders); outside Stages 0–9 queue
**Base checkpoint:** `2df1d941b0d1b481f7cf8fade5cd6df2ef8e3f0f`
**Status:** IMPLEMENTED (superseded acceptance by 3.4.1 corrective); Stage 3.5 Warehouse NOT STARTED
**Commit:** none (per task)

### Summary

Orders list/editor brought to TMP UI Standard with operational read-model status, mandatory period, per-user server preferences, Save / Transfer to Work UX, Shell Back/Forward history, and post-transfer immutability guards.

### Key deliverables

- Operational list composition in UI shell (`OrderOperationalListService` + Production batch facts); `OrderStatus` / `OrderSummaryDto` unchanged
- Server-side `UserUiPreferenceService` + Flyway `V34__user_ui_preferences.sql`
- `OrderDocumentUiService.saveNewOrder` / `saveExistingDraft` / `transferToWork`
- `ParentOrderDraftGuard` for item/revision/spec mutations after ACTIVE
- Shell `ShellNavigationHistory` + Orders list memento

### Verification (module-scoped; full reactor NOT RUN)

See VERIFICATION-LOG entry 2026-09-03 Stage 3.4.

---

## POST-CLOSURE PRODUCTION/Warehouse CORRECTION — 2026-08-31

**Date:** 2026-08-31
**Stage:** 7 (post-closure corrective pass; no new STAGE7 task IDs)
**Base commit:** `2c7113b6d150f9f87218417b6828ac937be73f3e`
**Status:** DONE

### Context

Stage 7 had already been formally closed on 2026-08-25. Manual acceptance defects PROD-MANUAL-004/005/006/007 required corrections after commit `2c7113b`. STAGE7-018/019/020 remain DONE; Stage 8 NOT STARTED.

### Changes

- **Warehouse UI:** Restored Stage 6 manual inter-warehouse Transfer Send form (Section B) alongside Production-created DRAFT table (Section A) in `WarehouseWorkbenchScreen.fxml` / controller / ViewModel (`submitManualTransferSend` vs `submitTransferSend` on selected draft).
- **Permissions:** Draft list load/refresh governed by `warehouse.view`; send selected draft and manual send governed by `warehouse.transfer`; TRANSFER section accessible with view OR transfer.
- **Production UI proof:** `ProductionWorkbenchControllerFxTest.transferLineReselectionKeepsAllocationRowsVisibleInTable` — visual TableView regression for PROD-MANUAL-004.
- **Public boundary:** Extended `ProductionPublicBoundaryPostgresIT` — `listTransferDrafts` same-ID proof, full 3+4+3 partial release (Q=1, N=10), plan 0.400000 / actual 0.350000 multi-cell deviation, zero actual skips consumption, transfer receipt lifecycle fail-closed.

### Manual defect resolution

| ID | Result |
|---|---|
| PROD-MANUAL-004 | Fixed + JavaFX regression test |
| PROD-MANUAL-005 | Fixed (VIEW read / TRANSFER send; UI + backend aligned) |
| PROD-MANUAL-006 | Confirmed fixed in 2c7113b + lifecycle public-boundary test |
| PROD-MANUAL-007 | Confirmed fixed in 2c7113b + same-ID DRAFT→SENT→RECEIVED public-boundary proof |

### Verification (executed 2026-08-31)

- `mvn -pl :tmp-production -am test` — PASS (tmp-production 347 tests)
- `mvn -pl :tmp-warehouse -am test` — PASS (tmp-warehouse 172 tests)
- `mvn -pl :tmp-ui-shell -am test` — PASS (tmp-ui-shell 240 tests)
- `mvn -pl :tmp-architecture-tests -am test` — PASS (135 module tests; Stage7ProductionArchitectureTest 72/72)
- `mvn test` — PASS (1704 unit tests)
- `mvn verify` — PASS (1704 unit + 188 IT)
- `git diff --check` — clean (CRLF warnings only)
- PostgreSQL public-boundary suite (`ProductionPublicBoundaryPostgresIT`) — PASS (13 scenarios)

Stage 7: REMAINS DONE. Stage 8: NOT STARTED.

---

## STAGE7-020 — Stage 7 Final Closure Audit

**Date:** 2026-08-25
**Stage:** 7
**Module:** documentation (control docs only)
**Status:** DONE

### Scope

Verification/closure task. No new business functionality, no production code changes, no Git operations. Base HEAD `fac4e3d`.

### Audit result

- **Production Specification:** v2.4 Accepted (permission shorthand normalized to canonical 3-segment format; business semantics unchanged).
- **Mandatory tasks:** 27 / 27 DONE (`STAGE7-001` … `STAGE7-020`, incl. 004A/004B/005A/012A/013A/015A/016A). `STAGE7-008A` remains PLANNED post-launch, excluded from the 27, non-blocking.
- **Ownership:** Production owns item state, its documents, logical Material Transfer, Release, Cancellation, History and its own permissions/API/UI metadata. No Order/Specification/Warehouse stock/Warehouse Transfer/Consumption/Cutting Plan lifecycle ownership; no cross-capability persistence ownership.
- **No Production Order:** no `ProductionOrder` aggregate, entity or `production_orders` table. Order Item is the principal object; Order is whole-order UX only.
- **Order-level status:** computed by `OrderProductionViewCalculator` from item states plus posted Cancellation evidence; no persisted mutable order Production status.
- **Specification freeze:** Launch resolves ACTIVE Order via OM public API and freezes `SpecificationId` in `ProductionFoundation`; post-launch reads use `getSpecificationById` only (ArchUnit-enforced).
- **Cutting:** `CuttingPlanId` stored as opaque 0..N links per material reference; no creation/approval/modification; Stage 8 NOT STARTED and not required at runtime.
- **Material identity (ADR-032):** article/code + normalized color + unitOfMeasure; `lengthMm` never used as Warehouse size; UNRESOLVED and AMBIGUOUS remain distinct; first candidate never selected.
- **Availability:** `total = main + production` for resolved lines; unresolved/ambiguous → 0/0/0 with `deficit = required`. Read-only `ProductionQueryApi` path uses `CurrentMaterialAvailabilityQueryService` and appends no history; explicit Check appends `MATERIALS_CHECKED`.
- **Transfer:** Production-owned editable template; confirm creates Warehouse DRAFT operations via `WarehouseCommandApi.createTransferDraft` only (no send/receive, no stock mutation); one template line → 1..N explicit source/destination cell allocations with SUM = persisted `requestedQuantity`; no hidden picking.
- **Receipt:** Warehouse performs DRAFT → SENT; Production confirms through the public receive API using stored refs; repeat returns `ALREADY_RECEIVED` without duplicate history.
- **Release:** `ReleaseProductsService` runs one outer shared transaction — whole-order `FOR UPDATE` lock → validation → plan recomputation on locked state → allocation/cell validation → Release draft → Warehouse Consumption → Release POST; preview snapshots are never authoritative.
- **Partial Release plan (§15.1.1):** cumulative proportional allocation per original frozen Specification line before aggregation; `BigDecimal`, scale 6, HALF_UP; exact `Q` on final release; no `Q * N` double multiplication.
- **Multi-cell Release:** 0..N allocations; `actual > 0` requires ≥ 1 allocation with SUM = `actualQuantity`; `actual = 0` requires empty allocations; backend remains final validator.
- **Consumption:** only from the production warehouse, never from Main; executed by the Warehouse-owned command; Production stores plan/fact only.
- **Atomicity:** Consumption + Release POST in one local ACID transaction; injected History failure rolls back stock, Release, state, history and delivers no `ProductionReleased`.
- **Concurrency:** Release and Cancellation share `ProductionOrderStateLockService` (`SELECT … FOR UPDATE`, deterministic order); real PostgreSQL overlap proofs in both directions.
- **Cancellation:** whole-order; IN_PRODUCTION / PARTIALLY_RELEASED → CANCELLED with `releasedQuantity` preserved and `activeProductionQuantity = 0`; RELEASED preserved; no automatic Warehouse return; no mutation of posted documents.
- **Events / History:** `OrderAcceptedIntoProduction`, `ProductionReleased`, `OrderProductionCancelled` via `TransactionalEventPublisher.publishAfterCommit()`; history appended inside the business transaction; append-only enforced by DB triggers; not event sourcing.
- **Security:** exactly 7 Production permissions in `<area>.<resource>.<action>` form; no legacy runtime aliases; Warehouse permissions remain Warehouse-owned and Warehouse commands keep their own authorization.
- **Public API / UI:** `ProductionQueryApi` read-only, `production.order.view` checked before any downstream read, DTO-only immutable boundary; Capability `production` contributes permissions, one PublicService and navigation; order-centric Workbench with the six user actions and no business calculation.
- **Integration / architecture:** final public-boundary suite uses only `com.tmp.order.api` / `com.tmp.warehouse.api` with real PostgreSQL/Testcontainers, real Document Engine and real Production JDBC; `PublicBoundaryImportGuardTest` blocks internals; 72/72 Stage 7 ArchUnit rules PASS.
- **Configuration:** Main/Production warehouse ids come from `tmp.production.warehouse.*`; no magic UUID defaults in production code.
- **No MES / no Stage 8 dependency:** no work centers, shifts, routing, dispatching, OEE or telemetry; Production workflow valid without any Cutting Plan.
- **Blockers:** all Stage 7 blockers RESOLVED; active blockers NONE.

### Defects fixed (control docs only)

- `CONTEXT-MAP.md`: Production Specification v2.2 → **v2.4** (stage table, Stage 5 boundary note, Stage 7 context, `stage7-production-domain`); Stage 7 status `NOT STARTED / 0%` → `DONE / 100%`; stale "implementation starts from STAGE7-001" rule replaced with closure statement and STAGE7-008A note; legacy `production.view` → `production.order.view`.
- `WORK-QUEUE.md`: Stage 7 header mandatory reading Production Specification v2.3 → **v2.4**.

No production code, tests, ADR or Accepted specifications were modified.

### Verification (executed on current HEAD)

- `mvn -pl :tmp-production -am test` — BUILD SUCCESS (tmp-production 334 tests)
- `mvn -pl :tmp-ui-shell -am test` — BUILD SUCCESS (tmp-ui-shell 230 tests)
- `mvn -pl :tmp-architecture-tests -am test` — BUILD SUCCESS (145 tests; `Stage7ProductionArchitectureTest` 72/72)
- `mvn test` — BUILD SUCCESS (1690 tests, 0 failures)
- `mvn verify` — BUILD SUCCESS (1690 unit + 184 integration tests)
- `git diff --check` — clean (CRLF warning only)

### Queue

- STAGE7-020 = DONE
- Stage 7 Production = DONE / 100% (27/27 mandatory)
- STAGE7-008A = PLANNED (post-launch, non-blocking)
- Active blockers = NONE
- Stage 8 Cutting Optimization = NOT STARTED (not started now)

---

## STAGE7-019 — Production architecture tests (ArchUnit boundary rules)

**Date:** 2026-08-25
**Stage:** 7
**Module:** `tmp-architecture-tests`
**Status:** DONE

### Delivered

Authoritative STAGE7-019 closure rules in `Stage7ProductionArchitectureTest` (existing incremental feature rules retained; no suite rewrite, no production business code):

- `productionUsesOnlyWarehousePublicApi` — Production may depend on Warehouse only through `com.tmp.warehouse.api..` (forbids application/domain/persistence/security/infrastructure and other internals);
- `productionUsesOnlyOrderManagementPublicApi` — Production may depend on OM only through `com.tmp.order.api..`;
- `productionUsesOnlyCuttingPublicApiIfPresent` — Production must not depend on Cutting internals (Stage 8 runtime out of scope);
- `uiShellDoesNotContainProductionDomain` — `com.tmp.ui.shell..` must not depend on `com.tmp.production.domain..`;
- `uiShellUsesOnlyProductionPublicApi` — UI may use Production only via `com.tmp.production.api` (`ProductionQueryApi` / `ProductionApplicationApi`);
- `productionModuleHasNoJavaFx` — Production stays out of JavaFX; UI lives in `tmp-ui-shell`.

Allowed: `com.tmp.order.api.*`, `com.tmp.warehouse.api.*`. Forbidden: Warehouse/OM/Cutting internals. Tests excluded via `ImportOption.DoNotIncludeTests` (existing convention).

### Verification

- `Stage7ProductionArchitectureTest`: 72/72 PASS
- `tmp-architecture-tests` module: 145 tests PASS
- `mvn -pl :tmp-architecture-tests -am test`: BUILD SUCCESS (~6:40; reactor includes production/warehouse/OM/UI compile+tests as `-am` dependencies)
- `git diff --check`: clean (CRLF warning only)

### Queue

- STAGE7-018 = DONE
- STAGE7-019 = DONE
- STAGE7-020 = READY
- Stage 7 progress = 96% (26/27)
- Active blockers = NONE

---

## STAGE7-018 — Production public-boundary integration tests (OM + Warehouse)

**Date:** 2026-08-25
**Stage:** 7
**Module:** `tmp-production` (test-only + control docs)
**Status:** DONE

### Delivered

Final public-boundary integration suite in `com.tmp.production.integration.publicboundary`:

- `ProductionPublicBoundaryPostgresIT` — 9 PostgreSQL/Testcontainers scenarios (Launch success/rollback, material availability, multi-cell Transfer 6+4 send/receipt/idempotency, Release preview + multi-cell Consumption, Release atomic rollback, partial Release cumulative planning 5.100000/6.800000, mixed-state Cancellation, manufactured Cancellation reject);
- `PublicBoundaryImportGuardTest` — source-level guard forbidding OM/Warehouse application/domain/persistence imports in the package;
- `ProductionPublicBoundaryComposition`, `PublicBoundaryRepositoryPorts`, `ControllableProductionItemStateRepository`, `ControllableProductionHistoryRepository`, `PublicBoundaryPermissions` — test wiring and Production-owned fault injection only.

OM fixture: `OrderImportService.preview/confirm` → real ACTIVE Order + Specifications. Warehouse fixture: `WarehouseCommandApi.createWarehouse/createStorageCell/receipt`. All cross-capability reads/assertions via public APIs (`OrderQueryService`, `WarehouseQueryApi`, `ProductionQueryApi`, `ProductionApplicationApi`). Real Document Engine, Production JDBC, shared transaction manager.

### Fixes during implementation (test-support only)

- Permissions FK: `ProductionCapability` stub bean registers Production permission definitions for Security sync;
- Material identity: OM fixture UoM `"шт."` (Warehouse canonical), not `"шт"`;
- Launch payload: shared `ProductionLaunchPayloadHolder` + processor registration in composition;
- Fault injection: `PublicBoundaryRepositoryPorts` static forwarding so Document Engine processors see controllable repos;
- Launch rollback: `failOnSaveCount(2)` fails on 2nd JDBC save for 2-item order.

### Verification

- `ProductionPublicBoundaryPostgresIT` + `PublicBoundaryImportGuardTest`: 10/10 PASS
- `mvn -pl :tmp-production -am test`: PASS (334 tests)
- `mvn -pl :tmp-production -am verify`: PASS
- `mvn -pl :tmp-ui-shell -am test`: PASS (~6.5 min)
- `mvn -pl :tmp-architecture-tests -am test`: PASS (~6.5 min)
- `mvn test` (full reactor): PASS (~6:40)
- `mvn verify` (full reactor): PASS (~17:10)
- STAGE7-017 deferred full regression (multi-cell UI + FXML): PASS in full reactor
- `git diff --check`: clean

### Queue

- STAGE7-018 = DONE
- STAGE7-019 = READY
- Stage 7 progress = 93% (25/27)

---

## STAGE7-017 — Actual multi-cell allocation UI correction

**Date:** 2026-08-25
**Stage:** 7
**Module:** `tmp-ui-shell`
**Status:** DONE (corrective pass; no new Work Queue task)

### Clarification of prior corrective commit

Commit `c38b873` documented targeted verification but contained **no UI code changes**
(control docs only). Multi-cell allocation was still single-cell on that base.
This entry records the **actual** code correction.

### Delivered

- `TransferAllocationRow` + `TransferLineRow` 0..N allocations; `buildTransferAllocations` emits all rows; sum == requestedQuantity; duplicate source/dest pair rejected; no auto cell pick.
- `ReleaseCellAllocationRow` + `ReleaseMaterialRow` 0..N allocations; `buildMaterialActualUsages` emits all `CellAllocationView`; sum vs actualQuantity; actual=0 → empty allocations; no auto pick.
- FXML allocation editor (add/remove + cell/qty tables) for Transfer and Release.
- Named ViewModel tests: Transfer 6+4 / multi-dest / mismatch / no-auto-pick; Release 6+4 / actual≠plan / zero / mismatch; FXML smoke for allocation controls.
- Cyrillic presentation validation messages surfaced via `ProductionUiErrorMapper`.

### Verification (targeted only)

- compile `:tmp-ui-shell -am` PASS
- 24 targeted surefire tests PASS
- `git diff --check` clean
- full `mvn test` / `mvn verify` / IT / ArchUnit: **NOT RUN** → STAGE7-018

### Queue

- STAGE7-017 remains DONE
- STAGE7-018 remains READY
- Stage 7 progress unchanged (89%)

---

## STAGE7-017 — Production Workbench UI

**Date:** 2026-08-25
**Stage:** 7
**Module:** `tmp-ui-shell` (+ `tmp-production` Application API / auto-config; bootstrap wiring)
**Status:** DONE

### Context

Order-centric Production Workbench (Production Spec §23) with six mutation commands through Application API and reads through Public Query API. Also closed mandatory STAGE7-016A post-review corrections before UI completion.

### STAGE7-016A post-review corrections (closed in this task)

- Unresolved/ambiguous availability: `totalAvailable` was incorrectly `requiredQuantity`; now `0` with `deficit = requiredQuantity` (aligned with STAGE7-007).
- Arithmetic invariant / domain guard on `MaterialAvailabilityLine` + regression tests.
- Dead duplicate calculation removed from `CheckMaterialAvailabilityService` (only `calculator.evaluate` + history append). Authoritative calculator: `CurrentMaterialAvailabilityQueryService`.
- Magic Warehouse UUIDs (`…0001` / `…0002`) removed from `ProductionAutoConfiguration`. Scope from `tmp.production.warehouse.main-warehouse-id` / `production-warehouse-id` (`ProductionWarehouseProperties`) or explicit `ProductionWarehouseScope` bean; fail-fast if missing.

### Delivered

- `com.tmp.production.api.ProductionApplicationApi` + `DefaultProductionApplicationApi` (Spec §18.2 UI-facing mutations, UUID/DTO only).
- Full Production mutating Spring wiring; Capability nav «Производство» (`production.view.workbench`, order 60, `production.order.view`).
- Workbench package `com.tmp.ui.shell.screen.production`: ViewModel, Controller, FXML, action policy, error mapper, presentation rows.
- Six commands: Accept / Check / Transfer (editable template + explicit cells) / Receipt / Release (prepare→confirm, plan from API) / Cancel (whole-order).
- Reads: `ProductionQueryApi` (view, items, availability, history); Warehouse public API for cell lists only.
- ArchUnit UI boundary rules; ViewModel / permission / FXML smoke tests.
- Bootstrap: `tmp-production` dependency; IT/test DynamicPropertySource warehouse scope; capability count updates.

### Not done (out of scope)

- STAGE7-018 / 019 / 020; STAGE7-008A; Module SDK / Plugin Runtime; Stage 8 Cutting UI.

### Verification

- `mvn -pl :tmp-production -am test` PASS
- `mvn -pl :tmp-ui-shell,:tmp-production -am test` PASS
- `mvn -pl :tmp-architecture-tests -am test` PASS
- `mvn test` PASS
- `mvn verify` PASS
- `git diff --check` clean
- Git commit/push NOT EXECUTED

### Post-review corrective verification (2026-08-25)

Targeted UI verification after local UI correction:

- `mvn -pl :tmp-ui-shell -am -DskipTests compile` PASS
- surefire: `ProductionWorkbenchViewModelTest`, `ProductionWorkbenchControllerFxTest`, `ProductionActionPolicyTest` — 16 tests PASS
- `git diff --check` clean

Full reactor `mvn test` / `mvn verify` / PostgreSQL integration / full architecture suite intentionally **not** re-run; deferred to STAGE7-018.
Status remains DONE.


---

## STAGE7-016A — Production Public Query API

**Date:** 2026-08-24
**Stage:** 7
**Module:** `tmp-production`
**Status:** DONE

### Context

Read-only inter-module Production Public Query API per Production Spec v2.4 §18.1. Material availability is a current calculation reused by the explicit Check command; Query API does not append `MATERIALS_CHECKED` history.

### Delivered

- `com.tmp.production.api.ProductionQueryApi` with public DTOs only.
- `DefaultProductionQueryApi` requires `ProductionPermissions.PRODUCTION_VIEW` before any repository/history/Warehouse read.
- `findBySourceOrderItemId` on Production item-state repository; duplicate rows throw persistence exception.
- `CurrentMaterialAvailabilityQueryService` extracted from `CheckMaterialAvailabilityService`.
- `ProductionCapability` contributes exactly one `PublicServiceContribution` for `ProductionQueryApi`.
- `ProductionAutoConfiguration` wires read-side beans; no new DB projection/cache; no new technical permission.

### Verification

- `mvn -pl :tmp-production -am test` PASS
- `mvn -pl :tmp-architecture-tests -am test` PASS
- `mvn test` PASS
- `mvn verify` PASS
- `git diff --check` clean

---

## STAGE7-016 — Production security permissions

**Date:** 2026-08-24
**Stage:** 7
**Module:** `tmp-production`, `tmp-warehouse` (receive contract test only)
**Status:** DONE

### Context

Production Spec §20 shorthand (`production.view`, etc.) normalized to canonical 3-segment Security `PermissionId` format. Production Spec v2.4 Accepted. No Security core changes; no automatic grants; no AuthorizationService wiring in application use cases (STAGE7-016A/017).

### Delivered

- `ProductionPermissions` — 7 immutable constants (`production.order.view` … `production.cancellation.create`).
- `ProductionPermissionCatalog` — 7 nonblank descriptors; no Warehouse-owned IDs.
- `ProductionCapability` (`capability id=production`) — permission metadata contribution only; no UI navigation yet.
- `ProductionAutoConfiguration` + Spring Boot auto-config imports.
- Production Spec v2.4 §20 + version history.
- WORK-QUEUE STAGE7-016A canonical permission reference updated.
- ArchUnit: production security package depends on Security/Capability public API only.
- Warehouse contract test: `receiveTransfer` requires `warehouse.transfer.create`.

### Warehouse reuse matrix (documented/tested)

| Business action | Production permission | Warehouse downstream |
|---|---|---|
| View | `production.order.view` | none |
| Accept | `production.order.accept` | none |
| Check materials | `production.materials.check` | read may require `warehouse.stock.view` (Warehouse-owned) |
| Create transfer | `production.transfer.create` | `warehouse.transfer.create` |
| Confirm receipt | `production.receipt.confirm` | `warehouse.transfer.create` (receive) |
| Release | `production.release.create` | `warehouse.consumption.create` |
| Cancel | `production.cancellation.create` | none |

### Verification

- `mvn -pl :tmp-production -am test` PASS
- `mvn -pl :tmp-security -am test` PASS
- `mvn -pl :tmp-capability-engine -am test` PASS
- `mvn -pl :tmp-warehouse -am test` PASS
- `mvn -pl :tmp-architecture-tests -am test` PASS
- `mvn test` PASS
- `mvn verify` PASS
- `git diff --check` clean

---

## STAGE7-015A — Production Audit and History

**Date:** 2026-08-24
**Stage:** 7
**Module:** `tmp-production`
**Status:** DONE

### Context

Production-owned immutable business history of significant user actions (Production Spec §22, ADR-021). History is not Security Audit, not Event Sourcing, and not after-commit event delivery.

Atomic infrastructure exception: new production files exceed the usual 5-file cap because the append-only store, Flyway table+triggers, appender/query service and JDBC adapter cannot be verified independently of each other.

### Delivered

- Domain model: immutable `ProductionHistoryEntry` + `ProductionHistoryType` (7 Spec §22 categories).
- Append-only `ProductionHistoryRepository` / `JdbcProductionHistoryRepository`; no update/delete API.
- Flyway `V31__production_history.sql`: `production.production_history`, order/time index, unique `(history_type, business_reference_id)` for document-backed facts, BEFORE UPDATE/DELETE triggers. TRUNCATE remains available for tests.
- `ProductionHistoryService`: appender + `listByOrder`; `recordedAt` from injected Clock; `occurredAt` from business timestamps.
- Same-TX writes: Launch/Release/Cancellation processors; Transfer/Receipt confirm services; Material Check uses a short REQUIRED TX after successful calculation.
- Idempotency: transfer retry, already-received receipt, duplicate cancellation do not append a second row. Repeated explicit Material Checks and repeated Releases do.
- PLAN_FACT_DEVIATION only when `actual.compareTo(planned) != 0`; formula `actualMinusPlanned`.
- Internal query only — no `ProductionQueryApi`, no Security permission, no Analytics.
- STAGE7-015 domain events unchanged and still after-commit.
- STAGE7-018 remains PLANNED.

### Verification

- `mvn -pl :tmp-production -am test` PASS
- `mvn -pl :tmp-document-engine -am test` PASS
- `mvn -pl :tmp-warehouse -am test` PASS
- `mvn -pl :tmp-architecture-tests -am test` PASS
- `mvn test` PASS
- `mvn verify` PASS
- `git diff --check` clean

---

## STAGE7-015 — Production domain events

**Date:** 2026-08-24
**Stage:** 7
**Module:** `tmp-production`
**Status:** DONE

### Context

Publish completed Production business Domain Events after successful transaction commit only (Production Spec §19, Document Engine after-commit, ADR-021). Close STAGE7-014 Release↔Cancel overlapping row-lock verification gap first.

### Delivered

- STAGE7-014 verification correction: `ReleaseCancelOverlapPostgresIT` proves true overlapping transactions serialize via `SELECT … FOR UPDATE` (cancel-wins and partial-release-wins).
- Existing `OrderAcceptedIntoProduction` retained as canonical Launch event.
- New `ProductionReleased` and `OrderProductionCancelled` immutable DomainEvent records in `com.tmp.production.application.event`.
- `ProductionReleaseProcessor` / `ProductionCancellationProcessor` schedule events via public `TransactionalEventPublisher.publishAfterCommit` after state mutations; one event per document POST.
- Event timestamps from business documents; Release/Cancellation include source document IDs.
- Real PostgreSQL after-commit/rollback proofs in `ProductionDomainEventsPostgresIT`.
- ArchUnit rules for event contracts and public publisher usage.
- No History/Audit store; no Security; STAGE7-018 not marked DONE.
- STAGE7-015A = READY.

### Verification

- `mvn -pl :tmp-production -am test` PASS
- `mvn -pl :tmp-document-engine -am test` PASS
- `mvn -pl :tmp-architecture-tests -am test` PASS
- `mvn test` PASS
- `mvn verify` PASS
- `git diff --check` clean

---

## STAGE7-014 — Production Cancellation

**Date:** 2026-08-23
**Stage:** 7
**Module:** `tmp-production`
**Status:** DONE

### Context

Whole-order Production Cancellation per Production Spec §16: cancel unfinished item-owned production via durable Production-owned document; preserve RELEASED items and released quantities; no automatic material return.

### Delivered

- Document type `production.cancellation` + `ProductionCancellationProcessor`.
- Durable payload Flyway V30 (`production_cancellations`, `production_cancellation_item_lines`, UNIQUE `source_order_id`).
- `CancelOrderProductionService` + `CancelOrderProductionCommand` (whole order only; optional reason).
- Internal `ProductionCancellationDocumentService` gateway (ArchUnit bypass guard).
- `ProductionCancellationQuery.hasPostedCancellation` + JDBC adapter.
- `ProductionOrderViewService` auto-supplies `Context.cancelled()` from posted cancellation evidence.
- Reuses `ProductionOrderStateLockService` (same lock domain as Release).
- Domain: `ProductionItemState.cancel()` for unfinished items; `PRESERVED_RELEASED` lines for RELEASED items.
- Tests: unit (service/processor/view), PostgreSQL IT (happy path, rollback, cutting links preserved, Release↔Cancel ordering), ArchUnit rules.
- STAGE7-015 = READY; STAGE7-018 NOT marked DONE.

### Verification

- `mvn -pl :tmp-production -am test` PASS
- `mvn -pl :tmp-document-engine -am test` PASS
- `mvn -pl :tmp-architecture-tests -am test` PASS
- `mvn test` PASS
- `mvn verify` PASS
- `git diff --check` clean

---

## STAGE7-013A — Release Preparation & Concurrency Correctness

**Date:** 2026-08-23
**Stage:** 7
**Module:** `tmp-production`
**Status:** DONE

### Context

Post-review corrective task for STAGE7-013: preview incorrectly required actual/cell allocations; plan was computed before outer TX (stale `releasedBefore`); ArchUnit internal-gateway rule did not cover `tmp-ui-shell`/external callers.

### Delivered

- `PrepareReleaseCommand` — preview-only (orderId + item releases); no `MaterialActualUsage` / `CellAllocation`.
- `prepareRelease` — informational plan + `defaultActual = planned`; unlocked read; zero mutations.
- `releaseProducts` — plan recomputed inside outer REQUIRED TX after `ProductionOrderStateLockService.lockAllItemStates`.
- `ProductionOrderViewService.lockAllItemStates` + `JdbcProductionItemStateRepository.findBySourceOrderIdForUpdate` (`ORDER BY source_order_item_id, specification_id FOR UPDATE`).
- `ProductionOrderStateLockService` — reusable whole-order locking boundary for STAGE7-014 Cancellation.
- `OrderProductionViewCalculator` used on locked snapshot (not stale pre-lock view).
- ArchUnit: global ban on `ProductionReleaseDocumentService` except `ReleaseProductsService` + technical test; `ProductionOrderStateLockService` ViewService-only rule.
- `ProductionReleaseProcessorTest.materialLineReferencingForeignItemRejected` regression.
- Tests: preview without actual; confirm recalculates; PostgreSQL concurrent serialize / cumulative plan / over-release; rollback proofs preserved.
- Fixed `validateConsumptionResult`: `OperationResult.quantity` for CONSUMPTION is post-operation stock level (Warehouse public contract), not consumed delta.

### Queue

- STAGE7-013 = DONE (historical; corrective via 013A).
- STAGE7-013A = DONE.
- STAGE7-014 = READY.
- Active blockers = NONE.

---

## STAGE7-013 — Atomic Release + Consumption orchestration

**Date:** 2026-08-23
**Stage:** 7
**Module:** `tmp-production`
**Status:** DONE

### Delivered

- `ReleaseProductsService` — user-facing «Выпустить изделия» orchestration (outer REQUIRED TX).
- `prepareRelease` preview + `releaseProducts` confirm path.
- `PartialReleaseMaterialPlanCalculator` — cumulative proportional allocation per Spec v2.3 §15.1.1 (scale 6 HALF_UP, final closure exact `Q`).
- `ReleaseMaterialPlanBuilder` — per-Spec-line plan then aggregate by item + MaterialReferenceId.
- `MaterialReferenceResolver` extracted; `CheckMaterialAvailabilityService` reuses it (STAGE7-007 semantics preserved).
- `ProductionReleaseDocumentService` moved to `application.internal` — not a public bypass path.
- Warehouse Consumption via `WarehouseCommandApi.consume` only; explicit production-warehouse cell allocations; no hidden picking.
- ArchUnit guards: internal gateway + Warehouse public API boundary.
- Tests: `ReleaseProductsServiceTest`, `ReleaseProductsPostgresIT` (consumption failure + release failure rollback proofs).

### Deferred

- `ProductionReleased` domain event → STAGE7-015.
- Production security permissions → STAGE7-016.
- STAGE7-018 final public-boundary suite unchanged.

### Queue

- STAGE7-013 = DONE.
- STAGE7-014 = READY.
- Active blockers = NONE.

---

## STAGE7-012A — Partial Release Material Planning Contract

**Date:** 2026-08-23
**Stage:** 7
**Module:** documentation / control only
**Status:** DONE

### Context

- STAGE7-012 implemented Production Release document foundation without computing normative partial-release plan.
- Accepted docs v2.2 did not define scaling formula → `BLK-STAGE7-PARTIAL-RELEASE-PLAN` OPEN (agent did not invent rule).

### Accepted rule (Production Specification v2.3 §15.1.1)

- `Q` = frozen `Specification.lineQuantity` (total normative quantity for whole Order Item material line).
- `N` = `ProductionItemState.orderedQuantity`.
- Forbidden: `Q * N` repeated multiplication.
- Cumulative proportional allocation: `C_before = normalized(Q * R_before / N)`, `C_after = normalized(Q * R_after / N)`, `Plan_current = C_after - C_before`.
- Final Release (`R_after == N`): `C_after = Q` exactly; SUM(plans) == `Q`.
- Precision: scale 6, `RoundingMode.HALF_UP`, `BigDecimal` only.
- Applies to `MaterialPlanningSource.SPECIFICATION` in Stage 7; opaque `CuttingPlanId` does not drive quantity.
- Plan vs fact separation unchanged; Warehouse Consumption uses actualQuantity.

### Outcome

- Production Specification v2.2 → **v2.3 Accepted** with normative examples (10/17 and 3/1 rounding closure).
- No new ADR (business rule owned by Production Spec; ADR-035/036 unchanged).
- `BLK-STAGE7-PARTIAL-RELEASE-PLAN` **RESOLVED** (2026-08-23).
- STAGE7-013 → **READY**.
- No Production/Warehouse/OM Java, migrations, or tests changed.

### Verification

- `git diff --check` PASS
- `mvn verify` PASS
- Git commit / push NOT EXECUTED

---

## STAGE7-012 — Production Release document and plan/fact

**Date:** 2026-08-21
**Stage:** 7
**Module:** `tmp-production`
**Status:** DONE

### Document

- TypeId: `production.release`
- `ProductionReleaseProcessor` — Document Engine lifecycle; loads durable payload; full pre-validation of all item lines before any `ProductionItemState` save; calls domain `release(...)`; marks payload posted.
- UNPOST → `UnsupportedOperationException`.
- No `ProductionReleased` domain event (deferred to STAGE7-015).

### Domain / plan-fact

- `ProductionRelease` aggregate keyed by Document Engine `documentId` (no extra ProductionReleaseId / ProductionOrder).
- Item lines: `sourceOrderItemId` + frozen `specificationId` + `releaseQuantity` (>0); duplicate item rejected.
- Material lines: exact `MaterialReferenceId`, `plannedQuantity`/`actualQuantity` (>=0 independently; fact may be < / = / > plan, including zero fact), `MaterialPlanningSource`, optional opaque `CuttingPlanId`, optional item traceability, optional comment.
- Deviation as computed `actualMinusPlanned` (not stored column).

### Persistence

- Flyway `V29__production_release.sql`: `production.production_releases`, `_item_lines`, `_material_lines`.
- FK only within `production` schema; opaque UUID refs (no OM/Warehouse/Cutting FK); no Revision columns.
- `JdbcProductionReleaseRepository` — durable draft save / markPosted / findByDocumentId; POSTED immutable.

### Application boundary

- Internal `ProductionReleaseDocumentService` + `ProductionReleaseDocumentCommand`: createDraft / updateDraft / post / findReleaseByDocumentId / actualMaterialUsages.
- `@Transactional` REQUIRED (joins ambient TX for STAGE7-013); no REQUIRES_NEW.
- No standalone user-facing `releaseProducts(...)` bypassing Warehouse Consumption.

### Blocker

- Searched Accepted docs: no partial-release material plan scaling formula.
- Created `BLK-STAGE7-PARTIAL-RELEASE-PLAN`; STAGE7-013 = BLOCKED.

### Tests / architecture

- Domain, processor, document service, JDBC durability, PostgreSQL IT, Flyway V29, Stage7ProductionArchitectureTest Release guards (no Warehouse/OM/Cutting; no ReleaseProducts*).

### Verification

- `mvn -pl :tmp-production -am test` PASS
- `mvn -pl :tmp-document-engine -am test` PASS
- `mvn -pl :tmp-architecture-tests -am test` PASS
- `mvn test` PASS
- `mvn verify` PASS
- `git diff --check` clean (CRLF warnings only)
- Git commit / push NOT EXECUTED

---

## STAGE7-011 — Receipt confirmation initiation

**Date:** 2026-08-21
**Stage:** 7
**Module:** `tmp-production`
**Status:** DONE

### Command

- `ConfirmMaterialReceiptCommand(ProductionMaterialTransferId logicalTransferId)` only.
- UI cannot pass Warehouse draft/operation IDs, material, quantity, or cells.
- Refs loaded exclusively from `ProductionMaterialTransferRepository`.

### Status validation (before mutation)

- Query all stored refs via `WarehouseQueryApi.getTransferStatus`.
- DRAFT → reject (not ready); invalid status → reject; SENT → receive; RECEIVED → skip.
- Pre-validation of full snapshot before any `receiveTransfer`.

### Warehouse

- Mutating: `WarehouseCommandApi.receiveTransfer(sendOperationId)` only for SENT refs.
- No Stock Position writes; no Warehouse internals in Production main.
- Original `warehouseDraftOperationId` remains stable correlation; `receiveOperationId` from Warehouse query/result.

### Result

- `MaterialReceiptConfirmationResult` with `RECEIVED` / `ALREADY_RECEIVED` and per-ref outcomes.
- `confirmedAt` = injected Clock use-case completion / idempotent check time (not Warehouse receive timestamp).
- No persisted Production receipt lifecycle, Document Engine document, or history (STAGE7-015A later).

### Transaction

- Outer `TransactionTemplate` REQUIRED.
- Partial failure rolls back new receives in the current command; pre-existing RECEIVED survives.

### Tests / architecture

- Unit: DRAFT block, SENT, idempotent, mixed, multi-ref, prevalidation, consistency mismatch, not-found.
- PostgreSQL: stock effects, rollback, pre-existing RECEIVED + failure, consistency.
- Stage7ProductionArchitectureTest: receipt public-API-only + no Warehouse internals / StockPosition.

### STAGE7-018 note

- Low-level Postgres ITs may use Warehouse internals as fixtures; final STAGE7-018 boundary suite must use public contracts only.

---

## STAGE7-010 — Warehouse Transfer command integration

**Date:** 2026-08-21
**Stage:** 7
**Module:** `tmp-production` (Flyway V28; precondition fix on template JDBC save)
**Status:** DONE

### STAGE7-009 correction (precondition)

- `JdbcMaterialTransferTemplateRepository.save` wraps header + child delete/insert in `TransactionTemplate` (REQUIRED / ADR-036).
- Real PostgreSQL/Testcontainers rollback: controlled trigger fails child insert → header version/updated_at/lines/source-item/cutting refs remain V0.

### Confirmation

- `ConfirmMaterialTransferCommand(templateId, expectedVersion, allocations)`.
- `ConfirmMaterialTransferService.confirmMaterialTransferCreate` loads saved template; material/quantity/warehouses from template only.
- Allocations: `templateLineId` + `sourceStorageCellId` + `destinationStorageCellId` + `quantity`; sum per included line == persisted `requestedQuantity`.
- Cells validated via `WarehouseQueryApi.listStorageCells` (exists, active, warehouse membership). No automatic picking policy.
- Excluded lines: no Warehouse drafts; allocation for excluded → reject.
- Stale `expectedVersion` → reject before Warehouse commands.

### Warehouse

- Calls only `WarehouseCommandApi.createTransferDraft`.
- Does **not** call `sendTransfer` / `receiveTransfer`.
- Draft result validated (`status=DRAFT`, material/qty/cells match).
- Stock unchanged at confirm (AVAILABLE / IN_TRANSIT unchanged).

### Production grouping

- `ProductionMaterialTransfer` + `WarehouseTransferOperationRef` (opaque `warehouseDraftOperationId`).
- Unique logical transfer per `templateId` (DB unique + idempotent re-confirm returns existing).
- Template lifecycle: `DRAFT` → `CONFIRMED` (+ `confirmedAt`); edit/exclude/restore blocked after confirm.

### STAGE7-011 readiness

- Stored draft operation id is the send reference: after Warehouse send, `getTransferStatus(draftId)=SENT` and `receiveTransfer(draftId)` works (same id). Proven in `ConfirmMaterialTransferPostgresIT`.
- Lookup by `logicalTransferId` / `templateId` / `sourceOrderId` via `ProductionMaterialTransferRepository`.

### Persistence

- V28: template `status`/`confirmed_at`; `production.material_transfers`; `production.material_transfer_operation_refs`.
- Production-only FKs; no warehouse/OM/cutting FK.

### Transaction

- Outer confirmation TX (REQUIRED); Warehouse draft writes join ambient TX; partial draft failure rolls back logical transfer + Warehouse drafts (Postgres IT). No REQUIRES_NEW.

### Architecture

- Confirm service depends on Warehouse public API only; Stage7ProductionArchitectureTest rules added.

### Queue

- STAGE7-011 → READY.
- STAGE7-008A remains PLANNED.
- STAGE7-011 receive not implemented in this task.

---

## STAGE7-009 — Editable Material Transfer Template

**Date:** 2026-08-21
**Stage:** 7
**Module:** `tmp-production` (Flyway V27 in production resources)
**Status:** DONE

### Template model

- `MaterialTransferTemplateId` / `MaterialTransferTemplateLineId` — Production-owned UUID identities (not Warehouse Transfer / Document / Order IDs).
- Immutable controlled aggregate `MaterialTransferTemplate` + `MaterialTransferTemplateLine`.
- Warehouses from `ProductionWarehouseScope`: source = main, destination = production (not user-editable).
- No Document Engine document; no status lifecycle beyond persisted editable draft (confirmation = STAGE7-010).

### Preparation

- `MaterialTransferTemplateService.prepareMaterialTransferTemplate(orderId)` calls fresh `CheckMaterialAvailabilityService.check` (same requirement algorithm as STAGE7-007).
- Allowed only when Order Production View = `IN_PRODUCTION` (`MaterialTransferNotAllowedException` otherwise; no Warehouse queries after lifecycle rejection via Material Check guard).
- `MATERIAL_UNRESOLVED` / `MATERIAL_AMBIGUOUS` → `MaterialTransferTemplateNotReadyException` (no null `materialReferenceId` transfer lines).
- Active lines only when recommended transfer quantity > 0 (already-on-production materials omitted).

### Recommendation

- `MaterialTransferRecommendationCalculator`:
  - needToProduction = max(required − productionAvailable, 0)
  - recommended = min(needToProduction, mainAvailable)
  - uncoveredDeficit = max(needToProduction − mainAvailable, 0)
- Other warehouses ignored (scoped Material Check only).

### Editability

- `changeRequestedQuantity` / `excludeLine` / `restoreLine`.
- Exclusion = `included=false` (not quantity=0/-1); included lines require `requestedQuantity > 0`.
- `recommendedQuantity` immutable after create; initial `requestedQuantity = recommendedQuantity`.
- `findTemplateById` for STAGE7-010 confirmation contract.

### Cutting

- Optional informational `CuttingPlanId` / `CuttingLinkStatus` (`NONE` / `SINGLE` / `MULTIPLE_REFERENCES`).
- Conflicting plans → MULTIPLE_REFERENCES, no silent first-pick; quantity and `planningSource` stay SPECIFICATION.
- `MaterialPlanningSource.CUTTING_PLAN` reserved for future Stage 8 read contract (unused now).
- STAGE7-008A not executed.

### Persistence

- V27 tables (production schema only, no cross-capability FK):
  - `material_transfer_templates`
  - `material_transfer_template_lines`
  - `material_transfer_template_line_source_items`
  - `material_transfer_template_line_cutting_refs`
- Optimistic `version` on template header; `MaterialTransferTemplateOptimisticLockException` on conflict.
- JDBC round-trip + optimistic-lock tests.

### Architecture

- Stage7ProductionArchitectureTest: no WarehouseCommandApi / Warehouse internals / Cutting runtime / DocumentProcessor; template service does not depend on `ProductionItemStateRepository` directly.

### Queue

- STAGE7-008A remains PLANNED.
- STAGE7-010 → READY (confirm from saved template id; included lines with requestedQuantity > 0 only).

---

## STAGE7-008 — Cutting Plan references 0..N

**Date:** 2026-08-21
**Stage:** 7
**Module:** `tmp-production` (Flyway V26 in production resources)
**Status:** DONE

### Domain

- `CuttingPlanId` — opaque UUID VO; no revision/status/contents.
- Production-owned `MaterialReferenceId` — opaque external reference (no Warehouse FK / no Warehouse domain import).
- `ProductionCuttingPlanLink` + immutable `CuttingPlanLinks` (max one plan per material per item).
- Links live on `ProductionItemState` (item-owned), not on Foundation / not order-level aggregate.
- Default Launch / rehydrate without links → empty collection; overload `launch(..., CuttingPlanLinks)`.

### Launch

- `ProductionLaunchLine` carries `CuttingPlanLinks` (0..N).
- `ProductionLaunchService` supplies empty links (Stage 8 absent); no Cutting runtime calls.
- `LaunchProductionCommand` unchanged (no UI Cutting IDs).

### Persistence

- V26: `production.production_item_cutting_plan_links`
  - columns: `id`, `production_item_id`, `material_reference_id`, `cutting_plan_id`
  - FK → `production.production_item_states(id)` only
  - UNIQUE (`production_item_id`, `material_reference_id`)
  - index on `cutting_plan_id`
- `JdbcProductionItemStateRepository` save/load links atomically with aggregate (replace-all).

### Compatibility

- Material Check with mere link present remains `planningSource = SPECIFICATION`.
- Existing rows without child links load as empty.
- Post-launch association gap documented as STAGE7-008A PLANNED (not implemented).

### Architecture

- Stage7ProductionArchitectureTest: no `com.tmp.cutting..`; Production-owned link types; no CuttingPlanRevision.

---

## STAGE7-007 — Material availability via Warehouse Query

**Date:** 2026-08-20
**Stage:** 7
**Module:** `tmp-production` (depends on `tmp-warehouse` Public Query API only)
**Status:** DONE

### Use case

- `CheckMaterialAvailabilityService` — read/calculation only for `SourceOrderId`.
- Allowed only when computed Order Production View = `IN_PRODUCTION`.
- Rejected with `MaterialCheckNotAllowedException` for `NOT_ACCEPTED` / `MANUFACTURED` / `CANCELLED` (no Warehouse queries on reject).

### Requirement calculation

- Frozen `SpecificationId` → `ProductionFoundationQueryService` → `resolveById` only.
- Pure `SpecificationMaterialRequirementCalculator`: aggregates by `(materialCode, color, unitOfMeasure)`.
- `lineQuantity` is total planned quantity (OM Spec v1.10) — **not** multiplied by ordered/launched/product quantity.
- `planningSource = SPECIFICATION` (Cutting deferred to STAGE7-008+).

### Material identity

- Resolution via `WarehouseAvailabilityQueryPort` → `WarehouseQueryApi.listMaterialReferences()`.
- Match: article == materialCode, normalized color, unitOfMeasure; **`lengthMm` never used as Warehouse `size`**.
- 0 candidates → `MATERIAL_UNRESOLVED`; >1 → `MATERIAL_AMBIGUOUS`; no silent legacy-article fallback.

### Warehouse scope

- Production-owned `ProductionWarehouseScope(mainWarehouseId, productionWarehouseId)` — distinct non-null ids; validated active via `listWarehouses()`.
- No hardcoded MAIN/PRODUCTION codes or display names.
- Scoped `checkAvailability(materialReferenceId, warehouseId, …)` AVAILABLE quantity only; other warehouses do not mask deficit.

### Persistence / mutations

- Immutable `MaterialAvailabilityCheckResult` snapshot (`Clock`); not persisted as stock source of truth.
- `LastMaterialCheckAt` not updated (deferred to STAGE7-015A/016A document/projection path).
- No WarehouseCommandApi, Transfer, Reservation, Production status change, or Material Check document.

### Architecture

- Port/adapter: `WarehouseAvailabilityQueryPort` / `DefaultWarehouseAvailabilityQueryAdapter`.
- Stage7 ArchUnit: no Warehouse command/internals; no OM current-spec API; pure requirement calculator.

### Queue hygiene

- STAGE7-008 (depends on STAGE7-005) → READY.
- STAGE7-009 remains blocked on STAGE7-007 + STAGE7-008 until 008 completes.

### Verification

- `mvn -pl :tmp-production -am test` / `mvn -pl :tmp-warehouse -am test` / `mvn -pl :tmp-architecture-tests -am test` / `mvn test` / `mvn verify` — BUILD SUCCESS.

---

## STAGE7-006 — Computed Order Production View

**Date:** 2026-08-20
**Stage:** 7
**Module:** `tmp-production`, `tmp-order-management` (Public Query readiness DTO only)
**Status:** DONE

### Corrective Launch readiness

- `OrderForProductionDto` now exposes `missingSpecificationItemIds` alongside `activeItemCount` and producible `items`.
- Invariant: `activeItemCount == items.size() + missingSpecificationItemIds.size()`.
- `ProductionLaunchService`:
  - `activeItemCount == 0` → `OrderNotEligibleForProductionException` ("order has no ACTIVE items");
  - non-empty missing list → `SpecificationNotAvailableForLaunchException` with the first missing `SourceOrderItemId` (not a producible line id).
- `OrderAcceptedIntoProduction`: `acceptedItemCount == sourceOrderItemIds.size()` and no duplicate item IDs.

### Computed Order Production View

- Pure `OrderProductionViewCalculator` + `OrderProductionView` / `OrderProductionViewStatus`.
- Statuses: `NOT_ACCEPTED`, `IN_PRODUCTION`, `MANUFACTURED`, `CANCELLED`.
- Empty item states → `NOT_ACCEPTED` (never vacuous `MANUFACTURED`; not user-facing AVAILABLE without OM ACTIVE confirmation).
- `Context.cancelled()` query input documents STAGE7-014 whole-order cancellation; RELEASED+CANCELLED without it is rejected as ambiguous.
- Duplicate `SourceOrderItemId` rows rejected (no silent latest-spec pick).
- `ProductionOrderViewService` read-only; recalculates every query; does not persist.
- Repository: `findBySourceOrderId`; index already present in V23 (`idx_production_item_states_source_order_id`) — no new Flyway migration.
- No order-level aggregate table / entity / repository.

### Queue hygiene

- STAGE7-007 depends on STAGE7-005A, STAGE7-006 → READY.
- STAGE7-014 depends on STAGE7-005A.
- STAGE7-018 AC: whole-order Launch rollback must use Document Engine + Production JDBC + PostgreSQL/Testcontainers.

### Verification

- `mvn test` / `mvn verify` — BUILD SUCCESS.

---

## STAGE7-005A — Whole-Order Production Launch Correction & Reactor Recovery

**Date:** 2026-08-20
**Stage:** 7
**Module:** `tmp-production`, `tmp-order-management` (read-only Public Query), `tmp-ui-shell` (test doubles)
**Status:** DONE

### History of the correction

STAGE7-004 originally implemented item-level Production Launch (`sourceOrderItemId` + `orderedQuantity` on the command, one line, `ProductionLaunched` event). STAGE7-005 froze SpecificationId at that item Launch. Audit then found two defects:

1. Full reactor `mvn verify` was RED: `OrderQueryService` gained `getCurrentItemSpecification` / `getSpecificationById`, but six `tmp-ui-shell` test doubles did not implement them.
2. Accepted Production Specification requires one user operation "accept the order into production" for the entire ACTIVE Order, not a single Order Item.

STAGE7-005A corrected granularity without changing the item-owned `ProductionItemState` model and without introducing `ProductionOrder`.

### Whole-order Launch

- `LaunchProductionCommand(sourceOrderId, createdBy)` — no item id, quantity, or SpecificationId from the caller.
- OM Public Query `getOrderForProduction(orderId)` returns ACTIVE order status, ACTIVE item count, and Production-facing specifications.
- Non-ACTIVE / missing order → `OrderNotEligibleForProductionException`.
- One `ProductionLaunchPayload` with `List<ProductionLaunchLine>`; processor launches every line in one Document Engine `onPost`.
- Duplicate identity pre-check → `ProductionLaunchConflictException` for the whole document; DB UNIQUE remains race protection.
- After-commit event: `OrderAcceptedIntoProduction` (replaces item-level `ProductionLaunched` as the business event).
- Processor does not query OM.

### Foundation / frozen specification

- STAGE7-005 reference-only freeze retained per line.
- Post-launch reads still use `getSpecificationById`.
- Unavailable frozen specification → `FrozenSpecificationUnavailableException` (not empty material list).

### UI reactor recovery

Test doubles updated to the new `OrderQueryService` contract:

- `EmptyOrderQuery`
- `OrderEditorControllerFxTest.EmptyQuery`
- `OrderEditorViewModelTest.FakeQuery`
- `OrderItemListControllerFxTest.EmptyQuery`
- `OrderItemListViewModelTest.FakeQuery`
- `OrderListViewModelTest.FakeOrderQuery`

### Verification

- `mvn verify` — BUILD SUCCESS (all modules).

---

## STAGE7-004A — Order Management stable SpecificationId public contract alignment

**Date:** 2026-08-19  
**Stage:** 7  
**Module:** `tmp-order-management`, `tmp-infra-db` (Flyway V24)  
**Status:** DONE

### Changes

Stable opaque `SpecificationId` added to OM Public Query API for Production-facing read contract.

**New files (3):**
- `SpecificationId.java` — opaque UUID identifier in `com.tmp.order.api`
- `ProductionSpecificationDto.java` — Production-facing DTO without RevisionNumber
- `V24__item_specification_id.sql` — Flyway migration adding `specification_id` UUID column

**Modified production files (5):**
- `OrderQueryService.java` — added `getCurrentItemSpecification()`, `getSpecificationById()`
- `OrderQueryReadPort.java` — added `findCurrentSpecification()`, `findSpecificationById()`
- `DefaultOrderQueryService.java` — implemented new methods with authorization
- `JdbcOrderQueryReadAdapter.java` — JDBC queries for Production-facing contract
- `OrderAggregateSql.java` + `OrderItemAggregateJdbcSupport.java` — `specification_id` in INSERT, deterministic UUID derivation

**Modified test files (3):**
- `DefaultOrderQueryServiceSecurityTest.java` — EmptyReadPort updated
- `OrderImportMetadataFlywayTest.java` — latest migration version updated
- `JdbcOrderQueryReadAdapterIT.java` — 6 new integration tests

**New test files (3):**
- `ProductionSpecificationDtoTest.java`
- `SpecificationIdTest.java`
- `SpecificationIdDerivationTest.java`

### Architecture decisions

- `specification_id` is derived deterministically from `(orderItemId, revisionNumber)` via `UUID.nameUUIDFromBytes` for stability across delete-reinsert save cycles.
- Legacy revision-based API preserved; Production never uses RevisionNumber.
- Document Engine payload remains in-memory — this is a known limitation. Backlog item created below.

### Verification

- `mvn -pl :tmp-order-management -am test` — 366 tests PASS
- `mvn -pl :tmp-architecture-tests -am test` — BUILD SUCCESS

### Backlog

- **Evaluate persistent capability payload support for Document Engine**: `ProductionLaunchPayload` currently lives in `ProductionLaunchPayloadHolder` (in-memory). If Document Engine should support payload recovery after restart, a separate task is needed. Not blocking for STAGE7-004A.

---

## STAGE7-004 — Production Launch document

**Date:** 2026-08-19  
**Stage:** 7  
**Module:** `tmp-production`  
**Status:** DONE

### Changes

Production Launch implemented as a Business Document through Document Engine.

**New production files (5):**
- `AlreadyLaunchedForProductionException.java` — domain-specific exception for duplicate launch
- `ProductionLaunchPayload.java` — immutable payload record (OrderId, OrderItemId, SpecificationId, OrderedQuantity, LaunchTimestamp, CreatedBy)
- `ProductionLaunchProcessor.java` — DocumentProcessor implementation; only component using ProductionItemStateRepository; delegates to `ProductionItemState.launch()`; publishes `ProductionLaunched` after commit
- `ProductionLaunchPayloadHolder.java` — in-memory payload holder for Document Engine lifecycle bridge
- `ProductionLaunched.java` — DomainEvent published after successful commit
- `LaunchProductionCommand.java` — application command
- `ProductionLaunchService.java` — application service orchestrating create+post through Document Engine

**Modified files:**
- `pom.xml` — added `tmp-platform-core` and `tmp-document-engine` dependencies
- `Stage7ProductionArchitectureTest.java` — added `onlyProcessorUsesRepository` rule

**New test files (5):**
- `ProductionLaunchProcessorTest.java` — launch, duplicate guard, domain event, unpost rejection
- `LaunchProductionCommandTest.java` — validation
- `ProductionLaunchPayloadTest.java` — validation
- `ProductionLaunchedTest.java` — event properties
- `AlreadyLaunchedForProductionExceptionTest.java` — message/accessors

### Architecture

```
Application (LaunchProductionCommand)
  → ProductionLaunchService
    → DocumentEngine.createDocument() + postDocument()
      → ProductionLaunchProcessor.onPost()
        → ProductionItemStateRepository.findByIdentity() [duplicate check]
        → ProductionItemState.launch() [domain]
        → ProductionItemStateRepository.save()
        → TransactionalEventPublisher.publishAfterCommit(ProductionLaunched)
```

### Verification

- `mvn -pl :tmp-production -am test` — 63 tests PASS
- `mvn -pl :tmp-architecture-tests -am test` — BUILD SUCCESS
- No Warehouse/Order/Cutting dependencies
- No Revision usage
- No Material Check

---

## STAGE7-003 — Production persistence schema

**Date:** 2026-08-19  
**Stage:** 7  
**Status:** DONE  
**Type:** Persistence layer only (no business/documents/cross-capability integration)

### Summary

Реализован Production persistence layer для item-owned state: Flyway migration `production.production_item_states`, JDBC repository, entity↔domain mapping без JPA и без зависимости на Warehouse/Order/Cutting internals.

### Persistence deliverables

- Flyway `V23__production_schema.sql`: schema `production`, table `production_item_states`.
- Surrogate `ProductionItemId` (persistence-only); business identity = `SourceOrderId + SourceOrderItemId + SpecificationId`.
- `ProductionItemStateEntity` (mutable persistence representation).
- `ProductionItemStateMapper` + `JdbcProductionItemStateRepository`.
- Domain port `ProductionItemStateRepository`.
- Domain `ProductionItemState.rehydrate(...)` for load path (no business logic in persistence).

### Schema invariants

- `specification_id NOT NULL`; no Revision column/table.
- No `production_orders`, `OrderProductionStatus`, aggregate/batch/revision tables.
- Production-owned columns only (status, quantities, material-check/status timestamps).
- No FK to warehouse/order_management schemas.

### Tests

- Unit: `ProductionItemStateMapperTest`, `ProductionPersistenceContractTest`.
- Integration: `JdbcProductionItemStateRepositoryTest`, `ProductionSchemaFlywayTest`.
- Architecture: `Stage7ProductionArchitectureTest` persistence-layer dependency rule.

### Boundaries

- No Launch/Release/Cancel/Material Check/Transfer/Receipt/Consumption.
- No Warehouse/Order/Cutting/UI/document code changes.
- Git not executed by agent.

---

## STAGE7-002 — Production identifiers and item-owned state model

**Date:** 2026-08-19  
**Stage:** 7  
**Status:** DONE  
**Type:** Domain implementation (no persistence, documents or cross-capability integration)

### Summary

Реализована чистая Production domain-модель item-owned state: opaque identifiers, quantity invariants, status transitions без persistence и без зависимости на OM/Warehouse/Cutting internals. Исправлен typo `com.tmp.cut..` → `com.tmp.cutting..` в Stage7ProductionArchitectureTest. Добавлена future task STAGE7-004A для OM SpecificationId public contract alignment.

### Domain model

- Identifiers: `SourceOrderId`, `SourceOrderItemId`, `SpecificationId` (Production-owned opaque UUID refs).
- Quantity: `ProductionQuantity` (whole-number; positive for ordered, non-negative for launched/active/released).
- Status: `ProductionStatus` enum with accepted vocabulary; `NOT_STARTED` vocabulary-only.
- State: `ProductionItemState` created at Launch with non-null `SpecificationId`; no nullable spec identity.
- Exception: `InvalidProductionStateException`.

### Invariants / behavior

- No Production Order entity; no order-level persisted aggregate.
- No RevisionNumber / OrderItemRevision in Production domain.
- Launch → `IN_PRODUCTION` with full ordered quantity as launched/active.
- Release → `PARTIALLY_RELEASED` / `RELEASED` with quantity guards.
- Cancel → `CANCELLED` for unfinished production; `RELEASED` cannot be cancelled.
- `active + released == launched` enforced except for `CANCELLED`.

### Architecture

- Fixed Cutting internal package patterns in `Stage7ProductionArchitectureTest`.
- Stage4 future-stage guard unchanged (Stage 8+ only).

### Future OM contract gap

- Added `STAGE7-004A` (PLANNED) to align OM Public Query with Accepted OM Spec v1.10 stable `SpecificationId`.
- Updated `STAGE7-005` to depend on `STAGE7-004A`.
- No OM main code changes in this task.

### Boundaries

- Warehouse / OM / Cutting / UI / persistence / documents: unchanged.
- Git not executed.

---

## STAGE7-001 — Production module foundation

**Date:** 2026-08-18  
**Stage:** 7  
**Status:** DONE  
**Type:** Foundation implementation (no Production business logic)

### Summary

Создан минимальный capability-модуль `tmp-production` для Stage 7 foundation: подключение в root reactor, формализация package boundaries (`api`/`application`/`domain`/`infrastructure`) и архитектурная защита от зависимостей на internal-пакеты других capabilities.

### Module foundation

- Added `tmp-production/pom.xml` with existing parent conventions and no speculative dependencies.
- Added `tmp-production` to root reactor modules in `pom.xml`.
- No Production business services, documents, persistence adapters, migrations or UI artifacts introduced.

### Package boundaries

- Added boundary packages under `com.tmp.production` via `package-info.java`:
  - `com.tmp.production.api`
  - `com.tmp.production.application`
  - `com.tmp.production.domain`
  - `com.tmp.production.infrastructure`
- `com.tmp.production.api` explicitly reserved as future public cross-capability boundary; no Stage7-016A API methods added in this task.

### Architecture protection

- Added `Stage7ProductionArchitectureTest` in `tmp-architecture-tests` with invariant:
  `com.tmp.production..` must not depend on `application/domain/persistence` internals of Warehouse/Order/Cutting capabilities.
- Added `tmp-production` dependency to `tmp-architecture-tests/pom.xml` so new package boundaries are part of ArchUnit scan.
- Updated pre-existing Stage 4 guard rule to keep Stage 8+ package prohibition while allowing Stage 7 `com.tmp.production..` existence.

### Boundaries

- Warehouse code: unchanged.
- Order Management code: unchanged.
- Cutting Optimization code: unchanged.
- UI code: unchanged.
- Git not executed.

---

## STAGE7-000C — Warehouse Transfer Integrity

**Date:** 2026-08-18  
**Stage:** 7  
**Status:** DONE  
**Type:** Pre-implementation corrective (no Production module)

### Summary

Закрыты correctness defects Transfer lifecycle перед STAGE7-001: exactly-once receive, positive Transfer quantity, logical DRAFT/SENT/RECEIVED status. Warehouse остаётся line-operation based; STAGE7-010 фиксирует grouping 1 Production template → N Warehouse lines.

### Exactly-once receive

- `TransferOperationContext.receiveOperationId` (nullable);
- Flyway V22 unique partial index on `receive_operation_id`;
- `SELECT … FOR UPDATE` + `UPDATE … WHERE receive_operation_id IS NULL` in the same `REQUIRED` transaction as `IN_TRANSIT → AVAILABLE`;
- sequential duplicate, same-material A/B, concurrent duplicate, and rollback-probe tests.

### Transfer quantity

- `quantity > 0` enforced on `TransferDraftRequest` / `createDraft` and send draft execution;
- `StockQuantity` unchanged (zero still valid for Stock Position).

### Transfer status

- `WarehouseQueryApi.getTransferStatus` returns logical `DRAFT` / `SENT` / `RECEIVED` plus `receiveOperationId`.

### Boundaries

- Query/Command API split unchanged.
- No `tmp-production`.
- Git not executed.

---

## STAGE7-000B — Warehouse Production Integration Readiness

**Date:** 2026-08-17  
**Stage:** 7  
**Status:** DONE  
**Type:** Pre-implementation corrective / Stage 6 integration readiness (no Production module)

### Summary

Закрыты оставшиеся Warehouse readiness defects перед STAGE7-001: green full reactor verify, явные public Query/Command boundaries, exact MaterialReference availability, Transfer draft lifecycle, Consumption command boundary для ADR-036.

### SpotBugs (`WarehouseOperationEngine`)

| Bug | Method | Fix |
|---|---|---|
| NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE | execute, transferSend, transferReceive, move | `requireTransactionResult()` helper throws `InvalidWarehouseStateException` when `TransactionTemplate.execute()` returns null |

Suppression used: **NO**.

### Public API boundaries

- **Query:** `com.tmp.warehouse.api.WarehouseQueryApi` — read-only (stock, availability, transfer status).
- **Command:** `com.tmp.warehouse.api.WarehouseCommandApi` — receive, consume, transfer draft/send/receive, catalogue/reservation commands.
- **UI aggregate:** `WarehouseApi extends WarehouseQueryApi, WarehouseCommandApi`.
- **Display port moved to API:** `MaterialReferenceDisplayPort`, `MaterialReferenceDisplay` in `com.tmp.warehouse.api`.

### Transfer draft lifecycle

- `createTransferDraft` → DRAFT (no stock mutation);
- `sendTransfer` → AVAILABLE → IN_TRANSIT;
- `receiveTransfer` → IN_TRANSIT → AVAILABLE at destination;
- Flyway V21 `warehouse_transfer_operation_context`.

### Material identity / availability

- Primary: `materialReferenceId` or `MaterialIdentityRequest` (article+color+size+unitOfMeasure).
- Legacy: `checkAvailabilityByLegacyArticle` for empty-variant migrated rows only.
- Integration tests: receipt→availability, variant isolation, warehouse split, legacy separation.

### Architecture / bootstrap

- `Stage6WarehouseArchitectureTest.externalModulesUseOnlyWarehousePublicApi`.
- `WarehouseMaterialDisplayConfiguration` uses `@Qualifier("warehouseMaterialDisplayFallback") MaterialReferenceDisplayPort`.
- `PlatformCoreIntegrationIT` capability count updated (6 incl. Warehouse).

### Boundaries

- No `tmp-production` module.
- No Production domain/documents/persistence/UI.
- Git not executed.

---

## STAGE7-000A — Restore Green Reactor Baseline

**Date:** 2026-08-17  
**Stage:** 7  
**Status:** DONE  
**Type:** Pre-implementation baseline / Warehouse test debt + queue hygiene (no Production implementation)

### Summary

Исправлен dependency graph Stage 7, добавлены задачи Audit/History и Public Query API, устранён известный Warehouse test debt (5 failing/error cases), восстановлен green `mvn test` baseline. Production implementation не начиналась.

### Queue audit

- STAGE7-009 → depends on STAGE7-007 + STAGE7-008
- STAGE7-015 → depends on STAGE7-013 + STAGE7-014; events list clarified
- STAGE7-015A added (Production Audit/History)
- STAGE7-016A added (Production Public Query API)
- STAGE7-017 → depends on STAGE7-011, STAGE7-013, STAGE7-014, STAGE7-016, STAGE7-016A; acceptance criteria expanded
- STAGE7-018 → Production Cancellation boundary test required
- STAGE7-020 → depends on STAGE7-014, STAGE7-015, STAGE7-015A, STAGE7-016A, STAGE7-017, STAGE7-018, STAGE7-019
- STAGE7-008 persistence scope clarified (production Flyway only when needed)
- STAGE7-001 → depends on STAGE7-000A

### Warehouse test debt (test-only fixes)

| Test | Root cause | Fix |
|---|---|---|
| `WarehouseSchemaFlywayTest` (2 failures + 1 error) | SQL used dropped column `material_reference`; schema now uses `material_reference_id` FK | Insert via `material_references` helper |
| `WarehouseReceiptServiceIntegrationTest` (1 error) | Receipt missing required `unitOfMeasure` after V20 | Pass canonical UoM `шт.`; align pre-seeded material natural key |
| `WarehouseApiIntegrationTest` (1 error) | `checkAvailability(materialCode)` uses legacy empty-UoM natural key; receipt creates UoM material | Split availability into dedicated test with `legacyArticle` setup |

### Additional verify discovery (test-only, outside original 3-test list)

- `JdbcMaterialReferenceDisplayReadAdapterIT` — fixture SQL out of sync with OM schema (`version`, column names); updated test inserts only.

### Verification

- `mvn -pl :tmp-warehouse -am test` — PASS
- `mvn test` — PASS
- `mvn verify` — FAIL (pre-existing SpotBugs: 4× NP in `WarehouseOperationEngine` production code; not introduced by this task; out of STAGE7-000A scope)

### Unchanged

- Start Gate PASSED; ADR-036 Accepted; atomicity blocker RESOLVED
- No `tmp-production`; Stage 7 implementation 0%
- STAGE7-001 = READY
- Git not executed

---

## STAGE7-000 — Stage 7 Start Gate / Release↔Consumption atomicity proof

**Date:** 2026-08-17  
**Stage:** 7  
**Status:** DONE  
**Type:** Documentation + focused Document Engine integration proof (no Production implementation)

### Summary

Закрыт Start Gate blocker `BLK-STAGE7-RELEASE-CONSUMPTION-ATOMICITY`. Empirical proof: две lifecycle-операции Document Engine в одной внешней ACID-транзакции либо обе commit, либо обе rollback, включая capability-owned JDBC side effects и after-commit events. Принят ADR-036. Production implementation не начиналась.

### Proof

- Transaction mechanism: local Spring JDBC ACID transaction (`DataSourceTransactionManager`)
- Propagation: `REQUIRED` (class-level `@Transactional` on Document Engine; no `REQUIRES_NEW` for create/post/processor)
- Test: `DocumentEngineMultiDocumentTransactionIT`
- Result: PASS

### Documentation changes

- ADR-036 Accepted; ADR-035 linked, not superseded
- Document Engine Specification v1.2
- Production Specification v2.2 §21
- Warehouse Specification v1.6 pointer
- Cutting Optimization Specification v1.2 residual wording
- STAGE-7 Manifest Start Gate PASSED / implementation 0%
- WORK-QUEUE Stage 7 decomposition prepared; `STAGE7-001` READY

### Code

- Production implementation: NONE
- Document Engine production code: NONE
- Test-only: `DocumentEngineMultiDocumentTransactionIT`, `JdbcSideEffectDocumentProcessor`

### Boundaries

- Platform Core unchanged
- Warehouse business implementation unchanged
- No Saga / eventual consistency / 2PC
- Git commands not executed by agent

---


## Stage 6 Warehouse — Final Closure Audit

**Date:** 2026-08-10  
**Stage:** 6  
**Status:** DONE  
**Type:** Documentation closure only (no code / DB / API changes)

### Summary

Финальный аудит Stage 6 Warehouse после `STAGE6-017`. Manual GUI verification PASS по 10 сценариям. Создан `Warehouse-Final-Verification.md`. Security Specification дополнен 16 Warehouse permissions. Warehouse Specification §18 синхронизирован с реализацией (`PermissionId` codes).

### Documentation changes

- `docs/development-control/Warehouse-Final-Verification.md` — created
- `docs/development-control/VERIFICATION-LOG.md` — Warehouse Manual Verification PASS
- `docs/development-control/STATUS.md` — Stage 6 Final Closure section
- `docs/development-control/stages/STAGE-6-WAREHOUSE.md` — status DONE
- `Security-Specification.md` — Warehouse capability permissions (16)
- `Warehouse-Specification.md` — §18 updated to canonical permission codes

### Boundaries

- Production code, database schema, API contracts not modified
- Git commands not executed by agent

---

## STAGE6-017 — Warehouse structure permissions security fix

**Date:** 2026-08-10  
**Stage:** 6  
**Status:** DONE  
**Module:** `tmp-warehouse`, `tmp-ui-shell`, `tmp-bootstrap-app`

### Summary

Добавлены Capability управления складской структурой (склад / ячейка). Создание склада и ячейки больше не завязано на `warehouse.stock.view`; operation permissions не изменялись. Permissions синхронизируются через Capability catalog (Flyway не требуется).

### Changes

- `WarehousePermissions` / `WarehousePermissionCatalog`: +8 structure capabilities (всего 16)
- `DefaultWarehouseApi`: create → structure create; list warehouse/cell → stock.view OR structure view
- Warehouse UI: create buttons gated/hidden by create permissions; delete flags exposed
- Security Administrator ensure includes all 16 warehouse permissions
- Tests: catalog, API auth, ViewModel operator vs administrator, bootstrap ensure

### Note on storage-cell codes

`PermissionId` format allows `[a-z0-9-]`, not underscore. Codes are `warehouse.storage-cell.*` (not `warehouse.storage_cell.*`).

### Boundaries

- Domain / Operation Engine / Stock / Movement / Transfer / Consumption / Reservation not changed
- Existing operation permission codes unchanged
- Git commands not executed by agent

---

## STAGE6-016 — Warehouse UI + Security Roles UI final UX fix

**Date:** 2026-08-10  
**Stage:** 6  
**Status:** DONE  
**Module:** `tmp-ui-shell`, `tmp-warehouse` (additive Public API catalogue only)

### Summary

Исправлены UX-проблемы ручной проверки Stage 6: создание склада/ячеек через Public API, ComboBox вместо UUID, Transfer Receive, одна навигация (левое меню), простой экран Инвентаризация, layout Roles с фиксированной высотой таблицы и scrollable permissions.

### Changes

- Warehouse Public API: `createWarehouse`, `createStorageCell`, `listStorageCells` (+ DTOs)
- `WarehouseCatalogRepository` / JDBC: `save` warehouse/cell, list cells by warehouse
- Warehouse workbench UI: create forms, dropdowns, Transfer Receive, Inventory hint, nav dedupe
- Roles UI: minHeight role table, ScrollPane for permissions, selection mode SINGLE
- Tests updated for API + ViewModel + Roles FX lookup via ScrollPane content

### Boundaries

- Domain model / Security model / PermissionId / DB schema not changed
- Git commands not executed by agent

---

## Stage 6 — Warehouse documentation finalization

**Date:** 2026-08-10  
**Stage:** 6  
**Status:** DONE  
**Type:** Documentation only

### Summary

Stage 6 Warehouse implementation completed.

Документационные расхождения после Warehouse Final Audit (`Warehouse-Readiness-Review.md`, verdict `READY_TO_CLOSE`) закрыты: статусы Stage 6 в control docs выровнены, устаревший пример `warehouse.issue` в Security Specification заменён на актуальный permission id.

### Changes

- `WORK-QUEUE.md`: STAGE6-012..014 READY → DONE; Stage 6 section status → DONE
- `STATUS.md`: явное `Stage 6 Warehouse = DONE`
- `Security-Specification.md`: пример `warehouse.issue` → `warehouse.stock.view` (WAREHOUSE_VIEW)
- `VERIFICATION-LOG.md`: запись Final Audit

### Boundaries

- Код / SQL / API / UI / Warehouse logic не изменялись
- Git commands not executed by agent

---

## STAGE6-015 — Warehouse UI

**Date:** 2026-08-09  
**Stage:** 6  
**Status:** DONE  
**Module:** `tmp-ui-shell`, `tmp-warehouse`, `tmp-bootstrap-app`

### Summary

Реализован Warehouse UI v1.0 как workbench с восемью Capability-gated секциями. Все чтение/запись только через Public API (`WarehouseApi`). Бизнес-логика склада в UI отсутствует; прямая мутация Stock Position / Movement запрещена.

### Key deliverables

- UI: `WarehouseWorkbench` (FXML + Controller + ViewModel) — 8 секций
- `WarehouseUiErrorMapper`, `WarehouseSection`
- API extensions for UI reads: `listWarehouses`, `getStockByWarehouse`, `listReservationLinks`
- Spring wiring: `WarehouseAutoConfiguration` (Public API + services), bootstrap screen registration
- Capability navigation: `warehouse.nav.workbench` → `warehouse.view.workbench`
- Tests: ViewModel/capability/API call tests; Stage 6 architecture boundaries

### Screens (sections)

| Section | Capability |
|---|---|
| Список складов | WAREHOUSE_VIEW |
| Остатки склада | WAREHOUSE_VIEW |
| Поступление | WAREHOUSE_RECEIPT |
| Перемещение | WAREHOUSE_MOVE |
| Межскладское перемещение | WAREHOUSE_TRANSFER |
| Списание | WAREHOUSE_CONSUMPTION |
| Корректировка | WAREHOUSE_ADJUSTMENT |
| Информационные связи | WAREHOUSE_RESERVATION |

### Boundaries

- UI → `com.tmp.warehouse.api` only
- No WMS / barcodes / terminals / placement optimization
- Основание/причина списания и корректировки — UI validation fields (не персистятся в v1.0 API)
- Git commands not executed by agent

---

## STAGE6-014 — Warehouse Security Integration

**Date:** 2026-08-09  
**Stage:** 6  
**Status:** DONE  
**Module:** `tmp-warehouse`

### Summary

Интегрированы `WAREHOUSE_*` permissions с существующей Security Capability. Warehouse декларирует permissions через Capability SPI; проверка доступа идёт через публичный `AuthorizationService`. Пользователи, роли и собственные permission tables не создавались; Security architecture не изменялась.

### Key deliverables

- `WarehousePermissions` — 8 `PermissionId` (`WAREHOUSE_*` → `<area>.<resource>.<action>`)
- `WarehousePermissionCatalog` — `PermissionDescriptor` metadata (RU display names)
- `WarehouseCapability` — Capability contribution (permissions only)
- `WarehouseAutoConfiguration` — Spring bean registration for Capability Engine discovery
- Guards: `DefaultWarehouseApi` + `WarehouseInventoryService`
- Tests: catalog registration + authorization allow/deny

### Permission mapping (Spec §18 → PermissionId)

| Logical | PermissionId |
|---|---|
| WAREHOUSE_VIEW | warehouse.stock.view |
| WAREHOUSE_RECEIPT | warehouse.receipt.create |
| WAREHOUSE_MOVE | warehouse.move.create |
| WAREHOUSE_TRANSFER | warehouse.transfer.create |
| WAREHOUSE_RESERVATION | warehouse.reservation.create |
| WAREHOUSE_CONSUMPTION | warehouse.consumption.create |
| WAREHOUSE_ADJUSTMENT | warehouse.adjustment.create |
| WAREHOUSE_INVENTORY | warehouse.inventory.create |

### Boundaries

- No users/roles/permission tables in Warehouse
- No Security core changes
- No UI
- Git commands not executed by agent

---

## STAGE6-013 — Warehouse Public API

**Date:** 2026-08-09  
**Stage:** 6  
**Status:** DONE  
**Module:** `tmp-warehouse`

### Summary

Реализован минимальный Public API Warehouse (Specification §17): `getStock`, `checkAvailability`, `createReservationLink`, `executeWarehouseOperation`. API отдаёт DTO/views, не доменные агрегаты; не позволяет прямую мутацию Stock Position / Movement. Бизнес-логика операций не изменялась — адаптер делегирует существующим application-сервисам.

### Key deliverables

- `com.tmp.warehouse.api.WarehouseApi` — контракт + nested DTOs/commands/results
- `DefaultWarehouseApi` — application adapter (mapping + orchestration)
- Read extension: `StockPositionRepository.findByMaterial` + JDBC query
- Unit: contract/DTO tests + mapping/orchestration tests
- Integration: API receipt/availability/reservation/consumption against PostgreSQL

### Boundaries

- No UI, Security, Events
- No direct Stock/Movement mutation through API
- Reservation link remains informational
- Git commands not executed by agent

---

## STAGE6-012 — Information Reservation Link

**Date:** 2026-08-09  
**Stage:** 6  
**Status:** DONE  
**Module:** `tmp-warehouse`

### Summary

Реализована информационная связь `MaterialReservationLink` (Material + Order/Production reference + Quantity) без изменения `Stock Position`, без `Warehouse Movement` и без `StockState.RESERVED`. Снятие резерва не реализовано. Persistence: `warehouse.material_reservation_links` (V18).

### Key deliverables

- Domain: `MaterialReservationLink`, `MaterialReservationLinkId`, `ReservationTargetReference`, `ReservationTargetType`
- `MaterialReservationLinkRepository` + `JdbcMaterialReservationLinkRepository`
- `WarehouseReservationLinkService` — create / findById / findByMaterial / findByTarget
- Flyway `V18__warehouse_reservation_links.sql`
- Unit + integration tests; schema still rejects RESERVED stock state

### Boundaries

- Informational only (§8)
- No stock/movement mutation; no release workflow; no allocation engine
- Git commands not executed by agent

---

## STAGE6-011 — Inventory and Adjustment

**Date:** 2026-08-09  
**Stage:** 6  
**Status:** DONE  
**Module:** `tmp-warehouse`

### Summary

Реализованы Adjustment и Inventory reconciliation поверх `WarehouseOperationEngine`: Adjustment Request → ADJUSTMENT Operation → Warehouse Movement → Stock Position; Inventory Count → Difference → Adjustment Operation. Без Reservation/Public API/UI, Batch, Material Master.

### Key deliverables

- `AdjustmentRequest` — non-zero signed `quantityDelta`
- `WarehouseAdjustmentService.adjust` — target = current + delta; rejects negative result; engine create(ADJUSTMENT)+execute
- `InventoryCountRequest` — counted absolute quantity
- `WarehouseInventoryService.reconcile` — difference → Adjustment when non-zero; no-op when counts match
- Unit: positive/negative adjustment, negative stock rejected, inventory short count / matching count
- Integration: operation/movement/stock persisted for adjustment and inventory flow

### Boundaries

- Only Adjustment + Inventory (§11)
- Uses existing Operation Engine (no direct stock mutation)
- Git commands not executed by agent

---

## STAGE6-010 — Material Consumption

**Date:** 2026-08-07  
**Stage:** 6  
**Status:** DONE  
**Module:** `tmp-warehouse`

### Summary

Реализовано списание `Consumption` поверх `WarehouseOperationEngine`: Consumption Request → CONSUMPTION Operation → Warehouse Movement (negative quantityDelta) → Stock Position decrease. Production определяет материал и количество; Warehouse проверяет наличие и фиксирует историю. Без Adjustment/Inventory/Reservation, REST/UI/Events.

### Key deliverables

- `ConsumptionRequest` — positive quantity; material + warehouse + cell
- `WarehouseConsumptionService.consume` — availability validation; target qty = existing − consumption; engine create(CONSUMPTION)+execute
- Unit: success, insufficient stock, missing stock, zero/negative quantity
- Integration: operation/movement/stock persisted

### Boundaries

- Only Consumption (§14)
- Uses existing Operation Engine (no direct stock mutation)
- Git commands not executed by agent

---

## STAGE6-009 — Inter-Warehouse Transfer

**Date:** 2026-08-07  
**Stage:** 6  
**Status:** DONE  
**Module:** `tmp-warehouse`

### Summary

Реализован двухэтапный межскладской Transfer поверх `WarehouseOperationEngine`: Send (`AVAILABLE → IN_TRANSIT` на источнике) и Receive (`IN_TRANSIT → AVAILABLE` на назначении). Типы операций `TRANSFER_SEND` / `TRANSFER_RECEIVE`. Количество и материал не меняются; same-warehouse Transfer запрещён. Без Consumption/Adjustment/Inventory/Reservation, REST/UI/Events.

### Key deliverables

- `TransferSendRequest` / `TransferReceiveRequest`
- `WarehouseTransferService.send` / `receive`
- `WarehouseOperationEngine.transferSend` / `transferReceive`
- Domain/schema: `TRANSFER` → `TRANSFER_SEND` + `TRANSFER_RECEIVE` (`V17__warehouse_transfer_operations.sql`)
- Unit: send, receive, insufficient stock, same warehouse
- Integration: operations/movements/stock persisted for full ship→receive

### Boundaries

- Only Transfer (§13.2)
- Uses existing Operation Engine (no direct stock mutation)
- Git commands not executed by agent

---

## STAGE6-008 — Internal Material Move

**Date:** 2026-08-07  
**Stage:** 6  
**Status:** DONE  
**Module:** `tmp-warehouse`

### Summary

Реализовано внутреннее перемещение `Move` поверх `WarehouseOperationEngine`: Material + Quantity + source/destination cells одного Warehouse → MOVE Operation → Movements (source −qty, destination +qty) → Stock Position updates. Количество/материал/склад не меняются; новый Stock Position создаётся только при отсутствии остатка в destination. Без Transfer/Consumption/Adjustment/Inventory/Reservation, REST/UI/Events.

### Key deliverables

- `MoveRequest` — positive quantity; source/destination warehouse + cell
- `WarehouseMoveService.move` — same-warehouse / distinct-cell validation; delegates to engine
- `WarehouseOperationEngine.move` — atomic dual-leg stock update + two MOVE movements
- Unit: success, insufficient stock, different warehouses
- Integration: operation/movements/stock persisted

### Boundaries

- Only Internal Move (§13.1)
- Uses existing Operation Engine (no direct stock mutation)
- No schema migration (destination encoded via movements)
- Git commands not executed by agent

---

## STAGE6-007 — Warehouse Receipt Operation

**Date:** 2026-08-07  
**Stage:** 6  
**Status:** DONE  
**Module:** `tmp-warehouse`

### Summary

Реализована операция поступления `Receipt` поверх `WarehouseOperationEngine`: Material + Quantity + Warehouse + Storage Cell → RECEIPT Operation → Movement (quantityDelta > 0) → create/update AVAILABLE Stock Position (old + receipt). Без supplier/procurement/price, Move/Transfer/REST/UI/Events.

### Key deliverables

- `ReceiptRequest` — positive quantity validation
- `WarehouseReceiptService.receive` — target qty = existing + receipt; engine create(RECEIPT)+execute
- Unit: operation RECEIPT, movement delta > 0, quantity increase, reject non-positive
- Integration: operation/movement/stock persisted

### Boundaries

- Only Receipt
- Uses existing Operation Engine (no direct stock mutation)
- Git commands not executed by agent

---

## STAGE6-006 — Warehouse Operation Engine

**Date:** 2026-08-07  
**Stage:** 6  
**Status:** DONE  
**Module:** `tmp-warehouse`

### Summary

Реализован Warehouse Operation Engine как единственный write path: создание DRAFT, проверка состояния, атомарное выполнение (Stock Position через WarehouseOperation + Warehouse Movement), фиксация COMPLETED/FAILED. Без Receipt/Move/Transfer/Consumption/Adjustment/Inventory, REST/UI/Events, Material Master, Batch, RESERVED.

### Key deliverables

- Domain lifecycle: `WarehouseOperationStatus` (DRAFT / COMPLETED / FAILED), `WarehouseOperation.draft/complete/fail/ensureDraft`
- `WarehouseOperationEngine`: create / canExecute / execute (transactional)
- `WarehouseOperationRepository` + `JdbcWarehouseOperationRepository`
- Flyway `V16__warehouse_operation_engine.sql`: status CREATED→DRAFT, payload columns
- Unit: create, success, failure→FAILED, no re-execute
- Integration: operation persisted, movement created, stock changed

### Boundaries

- Only Operation Engine
- No business warehouse processes
- No REST API, UI, Events
- Git commands not executed by agent

---

## STAGE6-005 — Warehouse Movement Persistence

**Date:** 2026-08-07  
**Stage:** 6  
**Status:** DONE  
**Module:** `tmp-warehouse`

### Summary

Реализован append-only persistence `WarehouseMovement` между domain и `warehouse.warehouse_movements`: repository port, JDBC adapter, domain ↔ row mapping. Movement immutable (no update/delete). Без Warehouse Operation execution, Receipt/Move/Transfer и REST/UI/Events.

### Key deliverables

- Domain `WarehouseMovement` aligned with persistence: id, stockPositionId, operationType, quantityDelta, createdAt
- `WarehouseMovementRepository` port: append / findHistoryByStockPosition (no update/delete)
- `JdbcWarehouseMovementRepository` + `WarehouseMovementRow.fromDomain` / `toDomain`
- Unit tests: movement creation, immutability, append-only repository contract
- Integration tests: append + ordered history read from PostgreSQL

### Boundaries

- Only Warehouse Movement persistence
- No operation orchestration or business flows
- No REST API, UI, Events
- Git commands not executed by agent

---

## STAGE6-004 — Stock Position Persistence

**Date:** 2026-08-07  
**Stage:** 6  
**Status:** DONE  
**Module:** `tmp-warehouse`

### Summary

Реализован persistence Stock Position между domain и `warehouse.stock_positions`: repository port, JDBC adapter, mapping domain ↔ row. Без Warehouse Operation execution, Movement, Reservation, REST/UI/Events.

### Key deliverables

- `StockPositionId` + domain `StockPosition` with technical id/version and rehydrate
- `StockPositionRepository` domain port: create / findById / findByNaturalKey / updateQuantity / updateState
- `JdbcStockPositionRepository` + `StockPositionRow.fromDomain` / `toDomain`
- Domain rules: quantity >= 0; states AVAILABLE / IN_TRANSIT / BLOCKED only (no RESERVED)
- Unit tests: create, negative quantity rejected, state change
- Integration tests: save/read DB, quantity/state updates, optimistic lock, state mapping

### Boundaries

- Only Stock Position persistence path
- No Receipt/Move/Transfer/Consumption/Reservation
- No REST API, UI, Events
- Git commands not executed by agent

---

## STAGE6-003 — Warehouse Database Schema

**Date:** 2026-08-07  
**Stage:** 6  
**Status:** DONE  
**Module:** `tmp-warehouse`

### Summary

Добавлен persistence-слой Warehouse: Flyway `V15__warehouse_schema.sql` (schema `warehouse`) и JDBC-репозитории для доступа к данным. Без API, Material Master, Batch, Reservation и execution операций.

### Key deliverables

- Migration `tmp-warehouse/src/main/resources/db/migration/V15__warehouse_schema.sql`
- Tables: `warehouses`, `storage_cells`, `stock_positions`, `warehouse_movements`, `warehouse_operations`
- JDBC: `JdbcWarehouseCatalogRepository`, `JdbcWarehouseStockRepository`, `WarehousePersistenceModels`
- Constraints: unique warehouse code; cell FK to warehouse; stock cell+warehouse composite FK; quantity >= 0; stock states AVAILABLE/IN_TRANSIT/BLOCKED only (no RESERVED)
- Tests: `WarehouseSchemaFlywayTest`, `JdbcWarehousePersistenceTest`

### Boundaries

- Only persistence/schema in `tmp-warehouse`
- No operation execution, Public API, UI, Production/Cutting
- Git commands not executed by agent

---

## STAGE6-PREPARATION-002 — Stage 6 Preparation completed

**Date:** 2026-08-06  
**Stage:** 6 (preparation only)  
**Status:** DONE  
**Module:** documentation only (no production code)

### Summary

Подготовлена детальная рабочая очередь реализации Warehouse в `WORK-QUEUE.md` с задачами `STAGE6-001..015` в нормализованном формате: ID, название, цель, описание, required context, allowed files, forbidden scope, implementation steps, verification, tests.

### Scope confirmation

- Stage 5 remains DONE.
- Stage 6 remains READY and NOT STARTED.
- Для `STAGE6-012` зафиксирован reservation information link без `RESERVED` stock state.
- Ограничения подтверждены: без Material Master, Batch, FIFO, FEFO, complex reservation.

### Updated documents

- `docs/development-control/WORK-QUEUE.md`
- `docs/development-control/STATUS.md`
- `docs/development-control/IMPLEMENTATION-LOG.md`

### Boundaries

- Stage 6 code implementation не начата.
- Production code не изменялся.
- Git операции агентом не выполнялись.

---

## STAGE6-PLANNING — Stage 6 Implementation Planning Package

**Date:** 2026-08-06  
**Stage:** 6 (planning only)  
**Status:** DONE  
**Module:** documentation only (no production code)

### Summary

Подготовлен пакет планирования Stage 6 Warehouse по `Warehouse-Specification.md` v1.3: обновлен Stage Manifest, сформирована очередь задач `STAGE6-001..014`, синхронизированы `WORK-QUEUE.md` и `STATUS.md`.

### Scope confirmation

- Stage 5 остается DONE.
- Stage 6 переведен в READY (planning), implementation remains NOT STARTED.
- Stage 6 queue декомпозирована на небольшие задачи с goal/context/mutable files/completion criteria/tests.
- Ограничения подтверждены: без Material Master, Batch, FIFO, FEFO, WMS и сложных резервов.

### Updated documents

- `docs/development-control/stages/STAGE-6-WAREHOUSE.md`
- `docs/development-control/WORK-QUEUE.md`
- `docs/development-control/STATUS.md`
- `docs/development-control/IMPLEMENTATION-LOG.md`

### Boundaries

- Production code не изменялся.
- Разработка Stage 6 не начиналась.
- Git операции агентом не выполнялись.

---

## STAGE6-001 — Stage 6 Start Gate — Warehouse Documentation Update

**Date:** 2026-08-06  
**Stage:** 6 (Start Gate — documentation only)  
**Status:** DONE  
**Module:** documentation only (no production code)

### Summary

Обновлена `Warehouse-Specification.md` до версии **1.3** по решению Stage 6 Start Gate.

### Decision recorded

- Warehouse отвечает только за складское состояние материалов.
- Warehouse владеет: `Warehouse`, `Storage Cell`, `Stock Position`, `Warehouse Operation`, `Warehouse Movement`.
- Warehouse не владеет заказами/позициями/спецификациями и не рассчитывает потребность.
- Materials определяются через `Specification` Order Management.
- Material Mapping зафиксирован как пользовательское сопоставление; не является складской операцией.
- Модель Batch/партии/FIFO/FEFO/Supplier Batch исключена из версии 1.0.
- Reservation заменён на информационную связь без изменения `Stock Position` и без `Warehouse Movement`.
- `Warehouse Operation` зафиксирован как единственный механизм изменения склада.

### Updated documents

- `docs/TMP/TMP_Initial_Documents/architecture/11-Warehouse/Warehouse-Specification.md`
- `docs/development-control/STATUS.md`
- `docs/development-control/WORK-QUEUE.md`
- `docs/development-control/IMPLEMENTATION-LOG.md`

### Boundaries

- Production code **не изменялся**
- Stage 6 implementation **не начат**
- Git операции агентом **не выполнялись**

---

## STAGE6-000 — Stage 6 Start Gate — Material Handling Documentation

**Date:** 2026-08-06  
**Stage:** 6 (Start Gate — documentation only)  
**Status:** DONE  
**Module:** documentation only (no production code)

### Summary

Зафиксировано финальное архитектурное решение **Material Responsibility Decision (ADR-032)**: в текущей версии TMP **отсутствует отдельный Material Master**.

### Decision

**Order Management:**

- владеет заказом, позициями, редакциями, спецификациями;
- определяет, **какие материалы нужны для изготовления изделия** (строки ACTIVE Specification);
- **не** владеет складскими остатками, партиями, ячейками, движениями, резервированием.

**Warehouse:**

- использует материалы из Order Management Specification (MaterialReference);
- хранит только **складское состояние**;
- **не** создаёт/изменяет спецификацию; **не** выполняет Material Mapping.

**Material Mapping:**

- пользовательское сопоставление внешних наименований (СуперОкна) → нормализованные значения TMP;
- отсутствие mapping **не блокирует** импорт;
- Production использует нормализованные данные.

**Production interaction:**

```text
OM: ACTIVE Order → Item → Revision → Specification
  → Production: query orders/items/spec → расчёт потребности
  → Warehouse: availability / reservation
```

### Updated documents

- `TMP-Architecture-Decisions.md` — ADR-032 (v1.10)
- `Warehouse-Specification.md` — v1.2 (§10, Rule 6, Public API)
- `Order-Management-Specification.md` — v1.8 (§20, §28)
- `STAGE-6-WAREHOUSE.md` — Start Gate + readiness
- `STATUS.md`, `WORK-QUEUE.md`, `TMP-PROJECT-READINESS-REVIEW.md`

### Boundaries

- Production code **не изменялся**
- Новые модули **не создавались**
- Stage 6 implementation = **NOT STARTED**
- Git — только пользователь

---

## Stage 5 — FINAL CLOSURE

**Date:** 2026-08-06  
**Stage:** 5  
**Status:** DONE  
**Module:** documentation only (no production code)

### Summary

Formal closure of Stage 5 — Order Management after successful completion of `STAGE5-057` and `STAGE5-058` (including Manual GUI Smoke PASS).

### Delivered functionality (Stage 5)

**Order Management**

- создание заказа;
- создание позиций заказа;
- управление редакциями;
- управление спецификациями;
- approve lifecycle.

**STAGE5-058 — Imported Order Lifecycle**

Импортированные заказы из расчётной программы — доверенные. После успешного импорта:

| Aggregate | Status |
|---|---|
| Order | ACTIVE |
| Order Item | ACTIVE |
| Revision | ACTIVE |
| Specification | ACTIVE |

ACTIVE одинаков независимо от способа создания. Не существует: `ImportMetadata`, `sourceType`, `creationSource`, отдельного import lifecycle.

**STXT Import Contract**

Один файл → несколько заказов. Структура: Order → Item → Specification. Multi-order / multi-item / spec per item.

Импорт полей: номер/даты/клиент; изделие (номер, код, наименование, кол-во); спецификация (артикул, наименование, цвет, размер, единица, кол-во позиции).

Количество изделий = копии; количество позиции = норма на 1 копию; TMP **не** умножает. `@`/`#` не импортируются; `кв.м.` → размер в наименование, единица `шт.`, количество сохраняется.

**Lifecycle**

- Manual: DRAFT → APPROVED → ACTIVE  
- Import: STXT → Import Core → Approve flow → ACTIVE  
- ACTIVE: read-only; изменения только через Revision  

**Not started:** Warehouse, Production, Cutting Optimization, Analytics, Stage 6.

### Code / schema

Не изменялись в рамках Final Closure.

### Git

Git-команды агентом не выполнялись.

---

## STAGE5-058 — FIX REQUIRED: Final STXT Parser Contract Mismatch

**Date:** 2026-08-05  
**Stage:** 5 (post-closure)  
**Status:** DONE  
**Module:** `tmp-order-management` (`StxtBlockParser` / adapter)

### Defect

Ручная проверка `docs/Input/Итоговый формат выгрузки.stxt` → Preview fail. Причины в block parser:

1. SuperOkna повторяет `Номер заказа:` перед **каждым** изделием — parser отклонял как duplicate.
2. `Наименование изделия: 1` + multiline body не собиралось (value после `:` блокировал continuation).
3. SPEC требовал/валидировал табличный header layout; не-mm size и пустое наименование роняли строки.

### Fix (`StxtBlockParser`)

- Merge сегментов с одинаковым `orderNumber` (конфликт только при расхождении header fields).
- Всегда собирать multiline name после label; normalize убирает leading number-only line.
- SPEC: фиксированный порядок 6 полей; header опционален; non-mm size → `length=null`; пустое name → fallback на артикул.
- Сохранены: multi-order, multi-item, qty = норма на 1 изд., `@`/`#` skip, `кв.м.` → `шт.`.

Fixture: `stxt/final-export-format.stxt`. Preview: orders/positions/product qty > 0, errors = 0.

Не добавлено: ImportMetadata, sourceType persistence, creationSource. Stage 6 не начат. Git не выполнялся.

### Verification

- `StxtFileAdapterTest` (20) — PASS  
- `StxtImportPreviewIntegrationTest` (2, incl. final export preview) — PASS

---

## STAGE5-058 — FIX REQUIRED: remove direct ACTIVE; Document approve/activate only

**Date:** 2026-08-05  
**Stage:** 5 (post-closure)  
**Status:** DONE  
**Module:** `tmp-order-management`, `tmp-ui-shell`

### Defect

Import мог опираться на доменные shortcuts `CustomerOrder.activateFromImport` / `OrderItem.activateDraftRevisionForImport` (`DRAFT → ACTIVE` в обход approve flow). Placeholders не отклонялись на уровне Import Validator.

### Fix

1. Import confirm (одна TX): create docs → `ORDER_ITEM_REVISION_APPROVE` → `ORDER_APPROVE` under `ImportApproveGate` (ADR-031: client + ≥1 ACTIVE item; без полного ADR-030 set — STXT не содержит direction/currency/contract/site) → `ORDER_ACTIVATE`.
2. Удалены `activateFromImport` / `activateDraftRevisionForImport`.
3. `OrderImportValidator`: Final STXT поля + запрет placeholders (`UNKNOWN`, `N/A`, …) → импорт отклоняется.
4. E2E: STXT → Adapter → Core → Approve → ACTIVE Order/Item/Revision/Specification.
5. UI: ACTIVE Order / Position / Specification — только просмотр (тесты).
6. ACTIVE одинаков независимо от источника. ImportMetadata не создана. Stage 6 не начат. Git не выполнялся.

### Verification

- Domain/import/STXT unit + `OrderIntakeStxtEndToEndIT` / `OrderImportCoreIT` — PASS
- UI read-only ViewModel tests + `OrderImportViewModelTest` + architecture — PASS

---

## STAGE5-058 — FIX REQUIRED: ACTIVE via Document approve/activate flow

**Date:** 2026-08-05  
**Stage:** 5 (post-closure)  
**Status:** DONE (superseded domain-shortcut removal by FIX above)  
**Module:** `tmp-order-management`, Flyway V14

### Defect

После Final STXT Contract confirm всё ещё мог оставлять долгоживущий DRAFT / опирался на прямой `activateFromImport` / `activateDraftRevisionForImport` в обход Document Engine.

### Fix

Import confirm (одна TX на файл):

1. `ORDER_CREATE` + `ORDER_ITEM_CREATE` + `ORDER_ITEM_REVISION_UPDATE`
2. `ORDER_ITEM_REVISION_APPROVE` → Item / Revision / Specification **ACTIVE**
3. `ORDER_APPROVE` under `ImportApproveGate` → `ApproveOrderUseCase.executeForImport` (client + ≥1 ACTIVE item; без полного ADR-030 commercial set)
4. `ORDER_ACTIVATE` → Order **ACTIVE**

Flyway `V14__order_activate_document_type.sql` — `ORDER_ACTIVATE` в CHECK payload/processing.

ACTIVE imported = ACTIVE manual (UI read-only по статусу). ImportMetadata не создана. Stage 6 не начат. Git не выполнялся.

### Verification

- `DefaultOrderImportServiceTest`, `OrderImportCoreIT`, `OrderIntakeStxtEndToEndIT` (incl. multi-order ACTIVE) — PASS
- STXT adapter unit tests — PASS

---

## STAGE5-058 — Final STXT Contract + Imported Order Lifecycle (completion)

**Date:** 2026-08-05  
**Stage:** 5 (post-closure)  
**Status:** DONE (superseded lifecycle portion by FIX above)  
**Module:** `tmp-order-management`, `tmp-ui-shell`

### Result

Доведён STAGE5-058 до Final STXT Contract поверх уже реализованного uniform ACTIVE (ADR-031):

1. **STXT Contract:** `ORDER BLOCK → ITEM BLOCK → SPECIFICATION LINES`; несколько заказов в одном файле.
2. **Parsing:** «Номер заказа:» / «Изделие:»; поля заказа (номер, дата, готовность, клиент); изделия (`externalPositionNumber`, `productCode`, `name`, `quantity`); спецификация с `unitOfMeasure`.
3. **Нормализация имени:** collapse whitespace; удаление первой number-only строки.
4. **Исключения:** строки `@` / `#` не импортируются.
5. **`кв.м.`:** размер → в наименование; `length=null`; единица `шт.`; quantity без изменений.
6. **quantity:** норма расхода на 1 изделие; без умножения на item quantity.
7. **Validation:** ACTIVE import требует order number/date/client; item productCode/name/quantity; spec code/name/unit/quantity; placeholders запрещены.
8. **Lifecycle:** STXT → Import Core → ACTIVE Order/Item/Revision/Specification; ACTIVE одинаков независимо от источника; дубль только `orderNumber`.
9. **Не создано:** ImportMetadata / sourceType persistence / checksum storage / Stage 6.

### Key code

- `StxtBlockParser`, `StxtFileAdapter` (multi-batch);
- `OrderImportBatch`/`Position`/`SpecificationLine` (новые поля);
- `DefaultOrderImportService.preview(List)` + atomic multi-order confirm;
- fixtures `stxt/sample-utf8.stxt`, `stxt/multi-order.stxt`.

### Verification

- `StxtFileAdapterTest`, `StxtImportPreviewIntegrationTest`, `DefaultOrderImportServiceTest` — PASS
- UI `OrderImportViewModelTest`, `OrderImportControllerFxTest` — PASS
- `OrderIntakeStxtEndToEndIT`, `OrderImportCoreIT` — PASS (Docker)
- `Stage5OrderManagementArchitectureTest` — PASS
- Git-команды агентом **не** выполнялись.

---

## STAGE5-058 — Imported Order Lifecycle Rules (implementation)

**Date:** 2026-08-03  
**Stage:** 5 (post-closure)  
**Status:** DONE  
**Module:** `tmp-order-management`, `tmp-ui-shell`, Flyway V13

### Result

Реализован ADR-031 final:

- Import confirm → Order / Item / Revision / Specification **ACTIVE** (одна TX);
- создание через Document Engine (`ORDER_CREATE`, `ORDER_ITEM_CREATE`, `ORDER_ITEM_REVISION_UPDATE`) + trusted domain activation (без commercial-gated `ORDER_APPROVE` / `REVISION_APPROVE` и без фиктивных коммерческих данных);
- ручной путь: `DRAFT → APPROVED → ACTIVE` (`ORDER_ACTIVATE`); UI «Утвердить» проводит APPROVE затем ACTIVATE;
- `RevisionStatus.APPROVED` → `ACTIVE`;
- удалены ImportMetadata / checksum duplicate protection; дубль только `orderNumber`;
- UI: direct-edit read-only для любого ACTIVE (единый режим);
- Flyway `V13__order_lifecycle_active.sql`;
- ACTIVE одинаков независимо от способа создания.

Stage 6 = NOT STARTED. Git-команды агентом не выполнялись.

### Verification

- `mvn -pl tmp-order-management -am test` — PASS
- `mvn -pl tmp-ui-shell -am test` — PASS
- `mvn -pl tmp-architecture-tests -am test -Dtest=Stage5OrderManagementArchitectureTest` — PASS
- `mvn -pl tmp-order-management,tmp-architecture-tests -am verify` — PASS

---

## STAGE5-058 — Final Architecture Decision (documentary)

**Date:** 2026-08-03  
**Stage:** 5 (post-closure)  
**Status:** READY (implementation NOT STARTED)  
**Module:** none (documentation only)

### Result

Зафиксировано **финальное** ADR-031:

- uniform ACTIVE (нет различий по способу создания);
- запрет OrderOrigin / ImportMetadata / checksum duplicate protection;
- дубли только `orderNumber`;
- IMPORT operation → Order/Item/Revision/Specification ACTIVE;
- изменение ACTIVE только через Revision;
- Spec **v1.5**; ADR **v1.8**; Manifest / WORK-QUEUE / CONTEXT-MAP / STATUS обновлены.

Production code **не изменялся**. Stage 6 = NOT STARTED.

### Supersedes

Interim ADR-031 design with `OrderOrigin` and imported-only revision ban (ADR doc v1.7 / Spec v1.4).

---

## STAGE5-058 — Documentary preparation (Imported Order Lifecycle Rules)

**Date:** 2026-08-03  
**Stage:** 5 (post-closure)  
**Status:** READY (implementation NOT STARTED)  
**Module:** none (documentation / ADR / Spec / queue only)

### Result

Подготовлена задача и согласованный дизайн lifecycle для доверенного импорта из расчётной программы.

- Added **ADR-031** (ADR document **v1.7**).
- Order Management Specification → **v1.4** (§8/§9/§13/§27).
- Stage 5 Manifest updated (§4, §7, §17, §21–22).
- WORK-QUEUE: `STAGE5-058` = **READY**.
- STATUS / CONTEXT-MAP синхронизированы.
- Production code / Import Core / UI / Flyway **не изменялись**.
- Stage 6 = **NOT STARTED**.

### Next

Взять `STAGE5-058` в `IN_PROGRESS` только при явном продолжении реализации (не в этой documentary-подготовке).

---

## STAGE5-057 — Manual GUI Smoke Completion

**Date:** 2026-08-03  
**Stage:** 5  
**Status:** DONE  
**Module:** none (documentary closure only)

### Result

User Manual GUI Smoke PASS on packaged TMP (Windows / PostgreSQL `tmp-stage5-pg` / DB `tmp_gui_stage5` / admin).

- Import STXT `Альпы 25062026.stxt` → order `26062891` (5 positions, 24 products, 20 spec lines).
- Persistence after restart verified.
- Quantity rule verified: `productQuantity` and `lineQuantity` are independent (no `8 × 16`).
- `STAGE5-057-SMOKE-001` = **FIXED AND VERIFIED** (commercial draft / specification save after import).

### Status transitions

- `STAGE5-057` = DONE  
- Stage 5 = DONE  
- Stage 6 = NOT STARTED  
- STAGE5-058 not created / not implemented  

**Next planned improvement (not a work-queue task):** Imported Order Lifecycle Rules.

### Unchanged in this closure

No production code, lifecycle, Import Core, STXT, UI, Document Engine, Flyway. Git not executed.

---

## STAGE5-057 — FIX REQUIRED — STAGE5-057-SMOKE-001 (cycle 2)

**Date:** 2026-08-03  
**Stage:** 5  
**Status:** IN_PROGRESS (`STAGE5-057-SMOKE-001` fixed in source + rebuilt `TMP.exe`; awaiting user manual confirmation)  
**Modules:** `tmp-ui-shell`, `tmp-order-management` (application UI only)

### Real root cause

Russian message «Количество изделий должно быть целым числом больше нуля» exists only in:

1. `ProductQuantityUiValidation` (UI) — **actual source on commercial draft save**
2. `OrderImportValidator` (Import Core) — Integer `productQuantity <= 0`; **not on this path**

Flow for imported DRAFT commercial save:

`OrderItemEditorViewModel.saveCommercialDraft()` → `OrderItemDocumentUiService.saveItemUpdateDraft()` → commercial payload only (`OrderItemCommercialDraft` has **no** quantity) → **does not** call `OrderedQuantity`.

Bug: UI still validated TextField quantity on ITEM_UPDATE even though quantity is not in the update payload. Field text came from NUMERIC(19,6) as `8.000000` via `BigDecimal.toPlainString()`. Pattern `8` PASS / `8.0` FAIL matches old digit-only UI check in the **packaged binary** the user was running.

### Why previous fixes did not appear to work

Source was already corrected, but manual smoke used stale `dist/jpackage/TMP/TMP.exe` (jpackage only runs at `pre-integration-test`). Field still showing `8.000000` proves old UI binary. Cycle 2 also hardens application query projection so snapshot quantity is scale-0 (`"8"`) before UI binding.

### Fix (cycle 2)

1. **Application query:** `UiProductQuantityNormalization` — editor/spec snapshots expose wholes at scale 0 (`8.000000` → `8`).
2. **Application parse:** `DefaultOrderItemDocumentUiService.parseQuantity` uses the same normalization before `OrderedQuantity.of`.
3. **UI commercial UPDATE:** never blocks on quantity; best-effort display normalize to `"8"`.
4. **UI CREATE/revision/spec:** normalize `8`/`8.0`/`8.000000` → `"8"`.
5. **Rebuilt** `dist/jpackage/TMP/TMP.exe` (2026-08-03 14:46).

### Tests

- `Stage5Smoke001ProductQuantityDiagnosticTest` — pins message source; imported DRAFT save without quantity change; `8`/`8.0`/`8.000000` same commercial path
- `UiProductQuantityNormalizationTest`
- Editor/spec query tests for scaled import quantity
- Existing ViewModel / ProductQuantityUiValidation coverage

Focused automated: **98 PASS** (26 OM + 72 UI).

### Unchanged

Import Core, STXT Adapter, Domain semantics, Persistence, Flyway — not modified. Git not executed. Stage 6 not started.

### Next

User retests rebuilt TMP.exe. **Do not** set STAGE5-057 = DONE until user confirms.

---

## STAGE5-057 — FIX REQUIRED — STAGE5-057-SMOKE-001 (additional)

**Date:** 2026-08-03  
**Stage:** 5  
**Status:** IN_PROGRESS (automated fix applied; awaiting user manual confirmation)  
**Modules:** `tmp-ui-shell`, `tmp-order-management` (application UI only)

### Smoke defect (retest)

**ID:** `STAGE5-057-SMOKE-001`  
**Symptom (still after first fix):** Import STXT → order `26062891` → open item → change comment → «Сохранить коммерческий черновик» → «Количество изделий должно быть целым числом больше нуля». Field `8.000000` / `8.0` FAIL; `8` PASS.  
**Cause (full path):**

1. TextField bound to `orderedQuantity` loaded via `BigDecimal.toPlainString()` → keeps NUMERIC scale (`8.000000`).
2. `OrderItemEditorViewModel.saveCommercialDraft()` for existing DRAFT always called `ProductQuantityUiValidation` **even though** `saveItemUpdateDraft` does **not** send quantity (commercial update payload has no `orderedQuantity`).
3. First fix changed mathematical whole check, but commercial-draft path still blocked on display leftovers; outbound paths that do send quantity needed canonical normalization.

Validators with the same Russian message:

| Location | Used on commercial draft save? |
|---|---|
| `ProductQuantityUiValidation` (UI) | Yes (was incorrectly required for ITEM_UPDATE) |
| `OrderImportValidator` (Import Core) | No (Integer `productQuantity`; unchanged) |

### Fix

1. **Commercial draft UPDATE:** do not validate/send quantity (quantity belongs to REVISION_UPDATE).
2. **Display:** `ProductQuantityUiValidation.formatForDisplay` → show `8` for mathematically whole values.
3. **CREATE / revision / specification save:** `requireValidNormalizedProductQuantity` → canonical `"8"` for `8` / `8.0` / `8.000000`.
4. **Whole check:** fractional part via `remainder(ONE).signum() == 0` (not scale).
5. **Application:** `DefaultOrderItemDocumentUiService.parseQuantity` normalizes mathematical wholes to scale 0 before `OrderedQuantity.of`.

### Tests

- `ProductQuantityUiValidationTest` — accept/normalize `8`/`8.0`/`8.000000`; reject `8.5`/`0`/`-1`
- `OrderItemEditorViewModelTest` — imported DRAFT comment save; scaled leftovers ignored on commercial save; CREATE accepts scaled wholes
- `OrderItemSpecificationEditorViewModelTest` — imported spec save; normalize scaled wholes
- `DefaultOrderItemDocumentUiServiceTest.saveItemCreateDraftAcceptsScaledWholeProductQuantity`

Focused: `mvn -pl tmp-ui-shell,tmp-order-management -am test` (selected) — **80 tests PASS** (13 + 67).

### Unchanged

Import Core, STXT Adapter, Domain, Persistence, Flyway — not modified. Stage 6 not started. Git not executed.

### Next

STAGE5-057 stays **IN_PROGRESS** until user reconfirms manual smoke. Stage 5 not closed.

---

## STAGE5-057 — FIX REQUIRED — STAGE5-057-SMOKE-001

**Date:** 2026-08-03  
**Stage:** 5  
**Status:** SUPERSEDED by additional FIX (display/commercial-path) — see entry above  
**Module:** `tmp-ui-shell`

### Smoke defect

**ID:** `STAGE5-057-SMOKE-001`  
**Symptom:** After STXT import, `productQuantity` shown as `8.000000`; saving DRAFT item/spec failed with «Количество изделий должно быть целым числом больше нуля»; typing `8` worked.  
**Cause:** `ProductQuantityUiValidation` rejected any string with a decimal point via regex `-?\d+` / scale checks instead of mathematical whole-number integrity.

### Fix

`ProductQuantityUiValidation`: parse `BigDecimal`, accept when `signum() > 0` and `stripTrailingZeros().scale() <= 0` (fractional part is zero). Still reject null/blank, non-numeric, `<= 0`, and true fractions (`8.5`).

### Tests

- `ProductQuantityUiValidationTest` — `8` / `8.0` / `8.000000` PASS; `8.5` / `0` / `-1` FAIL  
- `OrderItemEditorViewModelTest.importedDraftWithScaledProductQuantityAllowsCommentSave`  
- `OrderItemSpecificationEditorViewModelTest.importedSpecificationWithScaledProductQuantityCanSaveUnchanged`

### Unchanged

Import Core, STXT Adapter, Domain, Persistence, Flyway — not modified. Stage 6 not started. Git not executed.

### Next

Stage 5 remains IN_PROGRESS (explicitly not closed by this FIX REQUIRED task).

---

## STAGE5-057 — Manual GUI Smoke (Order Intake) — preparation

**Date:** 2026-08-03  
**Stage:** 5  
**Status:** IN_PROGRESS — WAITING_USER_CONFIRMATION  
**Module:** none (manual)

### Result

Подготовлен ручной Order Intake smoke checklist. Код не изменялся. `TMP.exe` агентом не запускался.

Packaged app: `dist/jpackage/TMP/TMP.exe` (present).  
STXT fixture: `tmp-order-management/src/test/resources/stxt/sample-utf8.stxt` (existing; order `26062891`).

Stage 5 remains IN_PROGRESS until user PASS. Stage 6 not started. Git not executed.

### Next

User executes checklist and reports PASS or FAIL (with step/expected/actual if FAIL).

---

## STAGE5-056 — Automated Verification (FIX REQUIRED pass)

**Date:** 2026-08-03  
**Stage:** 5  
**Status:** DONE  
**Module:** multi-module verification (tests + control docs only)

### Result

FIX REQUIRED pass for STAGE5-056 — усиление automated verification без новой бизнес-функциональности.

Добавлено:

1. **Verification matrix** (Feature → Test Class → Scenario → Result) в VERIFICATION-LOG.
2. **End-to-end IT** `OrderIntakeStxtEndToEndIT`: STXT fixture → adapter → batch → preview → plan → confirm → DRAFT order/item/revision/spec → Query API + UI editor reads (`productCode`/`name` null; `lineQuantity` not multiplied).
3. **PackagingSmokeIT** расширен: TMP.exe start + login window title; admin login + Import GUI open via package-profile Spring/JavaFX; без импорта и без мутации orders.
4. **Flyway bootstrap IT** `OrderIntakeFlywayBootstrapIT`: clean V1→V12 + app start; upgrade V11→V12 с сохранением данных + app start.
5. **Regression matrix** в VERIFICATION-LOG.

Production (Import Core / STXT / Import GUI / Domain / Persistence) не изменялись. `STAGE5-057` not started. Git not executed.

### Verification

- `mvn test` — PASS
- `mvn verify` — PASS
- `mvn -Ppackage clean verify` — PASS; PackagingSmokeIT = 2/0/0/0

### Next

`STAGE5-057` — Manual GUI Smoke (Order Intake) — NOT STARTED.

---

## STAGE5-056 — Automated Verification

**Date:** 2026-07-31  
**Stage:** 5  
**Status:** DONE (superseded by FIX REQUIRED pass 2026-08-03)  
**Module:** multi-module verification (Order Intake gate)

### Result

Полный автоматический gate блока Order Intake + regression Stage 5 без новой функциональности.

Проверено существующими тестами и architecture rules:

- Order Contracts / incomplete DRAFT;
- Manual Entry UI (create/edit DRAFT, APPROVED readonly, validation, Russian messages);
- Import Core (preview / prepared plan / confirm / duplicate / conflict / rollback / metadata);
- STXT Adapter (UTF-8 / UTF-8 BOM / Windows-1251 / headers / delimiter / mm / decimal comma);
- Import GUI (FileChooser / preview / counters / errors / warnings / confirm / duplicate / conflict).

Architecture (добавлены явные правила STAGE5-056):

- Import Core: no JavaFX / STXT parser / Firebird / UI (уже было);
- STXT Adapter: no UI / persistence / JDBC / Document Engine internals (**новые**);
- UI shell: no Repository / no JDBC (**новые**).

Packaging: `mvn -Ppackage clean verify` — PASS; `PackagingSmokeIT` = 1/0/0/0; `dist/jpackage/TMP/TMP.exe` present.

Defects found: none. Production code unchanged. `STAGE5-057` not started. Git not executed.

### Verification

- `mvn test` — PASS (EXIT_CODE=0)
- `mvn verify` — PASS (EXIT_CODE=0)
- `mvn -Ppackage clean verify` — PASS (EXIT_CODE=0); PackagingSmokeIT executed, not skipped

### Counts (`-Ppackage clean verify` surefire/failsafe XML)

- Surefire (unit): 977 / 0 failures / 0 errors / 0 skipped
- Failsafe (integration): 117 / 0 / 0 / 0
- Architecture module surefire: 60 reported (+ Stage4 ArchUnit engine overlap in console)
- Stage5 ArchRules: 31 (incl. 4 Order Intake boundary rules added)
- FX tests (ui-shell name match): 37
- PackagingSmokeIT: 1

### Next

`STAGE5-057` — Manual GUI Smoke (Order Intake) — NOT STARTED (user only).

---

## STAGE5-055 — Import GUI (FIX REQUIRED pass)

**Date:** 2026-07-31  
**Stage:** 5  
**Status:** DONE  
**Module:** `tmp-ui-shell`


### Result

Fix pass for Import GUI review remarks:

1. Confirm errors: duplicate / order conflict / validation show exact Russian user messages (`OrderImportDuplicateException.USER_MESSAGE`, `OrderImportConflictException.USER_MESSAGE`, preview problem text). No generic «Ошибка импорта», no SQL/stack.
2. Prepared plan gate: Import enabled only when `preparedPlan` present, successful preview without ERROR, and errors empty.
3. FileChooser Cancel: no adapter call, preview unchanged, no error.
4. Preview counters: explicit «Ошибки: N» / «Предупреждения: N» (including 0).
5. Success result format: «Заказ {n} успешно импортирован… Создано позиций… Строк спецификации…».

Import Core and STXT Adapter unchanged. `STAGE5-056` not started. Git not executed.

### Verification

- `mvn -q -pl tmp-ui-shell -am test` — PASS
- `mvn -q -pl tmp-ui-shell -am verify` — PASS

### Next

`STAGE5-056` — Automated Verification — NOT STARTED.

---

## STAGE5-055 — Import GUI

**Date:** 2026-07-31  
**Stage:** 5  
**Status:** DONE  
**Module:** `tmp-ui-shell` (+ bootstrap wiring; minimal public STXT UI contract)

### Result

JavaFX Import GUI (Spec §27.6):

- Screen `order.view.order-import`: FileChooser → `StxtOrderFileParser` → `OrderImportService.preview` → display → confirm via `PreparedOrderImportPlan`;
- UI: file name, preview counts (order number / positions / products / spec lines), errors table, warnings table, buttons Проверить / Импортировать / Отмена;
- ERROR disables Import; WARNING-only allows Import; Cancel does not persist;
- Russian user messages; no SQL / stack trace / Java exception text to the user;
- read-only after import (no edit of imported data on this screen);
- Order list button «Импорт заказа» (permission `order.order.create`);
- Public UI contract: `StxtOrderFileParser` + `OrderImportFileParseResult` in `com.tmp.order.api.imports`; facade `DefaultStxtOrderFileParser` delegates to unchanged `StxtFileAdapter`.

Import Core service/model and STXT adapter internals unchanged. Firebird absent. `STAGE5-056` not started. Git not executed.

### Files changed (production)

- `OrderImportViewModel` / `OrderImportController` / `OrderImportScreen.fxml`
- `UiShellScreens` (import screen id/FXML)
- Order list: Import button + navigation callback
- `UiShellAutoConfiguration` screen registration / navigation bridge
- `StxtOrderFileParser`, `OrderImportFileParseResult`, `DefaultStxtOrderFileParser` (+ AutoConfiguration bean)
- FX/ViewModel tests + bootstrap wiring test
- control docs

### Verification

- `OrderImportViewModelTest` — PASS
- `OrderImportControllerFxTest` — PASS
- `tmp-ui-shell` SpotBugs — PASS
- `Stage5OrderManagementArchitectureTest` — PASS
- `DesktopBootstrapWiringTest` — PASS

### Next

`STAGE5-056` — Automated Verification — NOT STARTED.

---

## STAGE5-054 — STXT File Adapter

**Date:** 2026-07-31  
**Stage:** 5  
**Status:** DONE  
**Module:** `tmp-order-management`

### Result

STXT file adapter (Spec §27.5 / ADR-029):

- `StxtFileAdapter` + `StxtParseResult` + encoding detector + table parser under `com.tmp.order.application.imports.stxt`;
- encodings: Windows-1251, UTF-8, UTF-8 BOM; clear encoding failure message;
- structural delimiter `" / "` (slash inside material names preserved);
- header alias mapping; missing required header → ERROR; unknown header → WARNING;
- size normalization (`мм` / decimal comma) → `lengthMm`; blank color/size → null;
- one order number per file; `lineQuantity` not multiplied by `productQuantity`;
- SHA-256 `contentChecksum`; `sourceReference` = file name only;
- no DB writes, Document post, Confirm, JavaFX or Firebird;
- Spring bean wiring in `OrderManagementAutoConfiguration`;
- ArchUnit Import Core rule excludes `stxt` package from self-ban.

Import Core model/services unchanged. `STAGE5-055` not started. Git not executed.

### Files changed (production)

- `com.tmp.order.application.imports.stxt.StxtFileAdapter`
- `com.tmp.order.application.imports.stxt.StxtParseResult`
- `com.tmp.order.application.imports.stxt.StxtEncodingDetector`
- `com.tmp.order.application.imports.stxt.StxtTableParser`
- `OrderManagementAutoConfiguration` (bean)
- ArchUnit Stage 5 import rule (exclude stxt subject)
- unit/IT + fixture `stxt/sample-utf8.stxt`
- control docs

### Verification

- `mvn -q -pl tmp-order-management -am verify` — PASS
- `StxtFileAdapterTest` — PASS (15)
- `StxtImportPreviewIntegrationTest` — PASS (1)
- `Stage5OrderManagementArchitectureTest` — PASS

### Next

`STAGE5-055` — Import GUI — NOT STARTED.

---

## STAGE5-053 — Import Core (FIX REQUIRED pass)

**Date:** 2026-07-31  
**Stage:** 5  
**Status:** DONE  
**Module:** `tmp-order-management`

### Result

Fix pass after STAGE5-053 review:

1. **Opaque PreparedPlan:** `PreparedOrderImportPlan` — public interface only; `DefaultPreparedOrderImportPlan` with package-private constructor; confirm rejects non-core implementations. No public factory.
2. **Confirm races:** IT for duplicate checksum after preview, orderNumber conflict after preview, unique-constraint TOCTOU → controlled duplicate + full TX rollback.
3. **Rollback completeness:** failure path asserts zero payloads, processing records, documents delta, aggregates, metadata.
4. **Validation:** `sourceType` ≤ 64, `contentChecksum` ≤ 128, `sourceReference` ≤ 512; absolute paths rejected before DB.

`STAGE5-054` not started. Git not executed.

### Verification

- `mvn -q -pl tmp-order-management -am test` — PASS
- `mvn -q -pl tmp-order-management -am verify` — PASS
- Stage 5 architecture — PASS

### Next

`STAGE5-054` — STXT File Adapter — NOT STARTED.

---

## STAGE5-053 — Import Core

**Date:** 2026-07-31  
**Stage:** 5  
**Status:** DONE  
**Module:** `tmp-order-management`

### Result

Source-neutral Import Core (ADR-029 / Spec §27.4–27.7):

- immutable `OrderImportBatch` / position / specification line model without STXT/JavaFX/Firebird;
- preview with counts, errors/warnings, `canConfirm`, immutable `PreparedOrderImportPlan` (only when no errors);
- preview is read-only (duplicate/conflict checks only; no documents/metadata);
- atomic confirm via Document Engine flows `ORDER_CREATE` → `ORDER_ITEM_CREATE` → `ORDER_ITEM_REVISION_UPDATE` in one `TransactionTemplate`;
- incomplete commercial DRAFT without placeholders (ADR-030);
- controlled conflict / duplicate messages; unique `(source_type, content_checksum)` metadata;
- Flyway `V12__order_import_metadata.sql`; actor via `AuthenticationService.currentSession().userId()`.

`STAGE5-054` not started. Stage 6 not started. Git not executed.

### Files changed (production)

- `com.tmp.order.api.imports.*` — public import API;
- `com.tmp.order.application.imports.*` — validator, service, metadata port/model;
- `JdbcOrderImportMetadataRepository`;
- `V12__order_import_metadata.sql`;
- `OrderManagementAutoConfiguration` wiring;
- unit/IT/Flyway tests; Stage 5 ArchUnit import rules;
- control docs (STATUS, WORK-QUEUE, CONTEXT-MAP, STAGE-5, IMPLEMENTATION-LOG, VERIFICATION-LOG).

### Verification

- `mvn -q -pl tmp-order-management -am test` — PASS (308 unit);
- `mvn -q -pl tmp-order-management -am verify` — PASS (308 unit + 71 IT);
- `mvn -q -pl tmp-architecture-tests -am test -Dtest=Stage5OrderManagementArchitectureTest` — PASS.

### Next

`STAGE5-054` — STXT File Adapter — NOT STARTED.

---

## STAGE 5 — Documentation consistency fix (Order Intake planning)

**Date:** 2026-07-30  
**Stage:** 5  
**Status:** DONE (documentation only)

### Result

Documentation consistency correction only:

- corrected Stage 5 task sequencing (`STAGE5-050` sole `IN_PROGRESS`; `STAGE5-051` only after `STAGE5-050 = DONE`);
- `STAGE5-050` redefined as Core Order Management manual smoke;
- Stage 5 closure moved after `STAGE5-057`;
- approved incomplete DRAFT commercial-data rule (ADR-030); blocker resolved;
- corrected Stage 0–9 sequence (removed Stage 10/11 as approved development stages from STATUS/CONTEXT-MAP);
- replaced misleading Stage 5 percentage with split status;
- updated Context Map for Order Intake tasks;
- synchronized specification, ADR and migration references (latest OM migration = V8; next = V9).

Production functionality was **not** implemented.

### Files modified

- `docs/TMP/.../Order-Management-Specification.md`
- `docs/TMP/.../05-ADR/TMP-Architecture-Decisions.md`
- `docs/development-control/stages/STAGE-5-ORDER-MANAGEMENT.md`
- `docs/development-control/WORK-QUEUE.md`
- `docs/development-control/STATUS.md`
- `docs/development-control/CONTEXT-MAP.md`
- `docs/development-control/BLOCKERS.md`
- `docs/development-control/IMPLEMENTATION-LOG.md`
- `docs/development-control/VERIFICATION-LOG.md`

### Next

User completes STAGE5-050 GUI retest-2. Do not start STAGE5-051 until STAGE5-050 = DONE.

---

## STAGE5-050 — Manual packaged GUI smoke (user verification complete)

**Date:** 2026-07-30  
**Stage:** 5  
**Status:** DONE — PASS (user-confirmed)

### Result

User completed manual packaged GUI smoke for Core Order Management. Documentation-only closure; no production code changes.

### Verification summary

| Check | Result |
|---|---|
| PostgreSQL Docker (`tmp-stage5-pg`, volume preserved) | PASS |
| DB port `55432` (54325 unavailable — Windows reserved range) | PASS |
| Database `tmp_gui_stage5` | PASS |
| `TMP.exe` launch + JDBC connect | PASS |
| Admin login | PASS |
| Russian permission display names + technical IDs in parentheses | PASS |
| Role selection preserved on checkbox ON (`sample.technical.view`) | PASS |
| Role selection preserved on checkbox OFF | PASS |
| Order persistence after restart (4 orders) | PASS |
| Clean application shutdown | PASS |

### Orders confirmed after restart

- TEST-ITEM-CANCEL — DRAFT
- TEST-CANCEL-001 — CANCELLED
- TEST-002 — APPROVED
- TEST-001 — APPROVED

### Files modified

- `docs/development-control/STATUS.md`
- `docs/development-control/WORK-QUEUE.md`
- `docs/development-control/IMPLEMENTATION-LOG.md`
- `docs/development-control/VERIFICATION-LOG.md`

### Next

`STAGE5-051` remains NOT STARTED. Await user authorization before Order Intake implementation.

---

# Entry Template

## `<TASK-ID>` ? `<title>`

**Date:** YYYY-MM-DD  
**Stage:** ...  
**Status:** DONE | BLOCKED | FAILED

### Result

...

### Files created

- ...

### Files modified

- ...

### Tests added or changed

- ...

### Verification

| Check | Result |
|---|---|
| ... | PASSED/FAILED |

### Architecture review

- ...

### Documentation updated

- ...

### Next task

`<TASK-ID>`

## `CONTROL-001` ? `Validate development sources`

**Date:** 2026-07-17  
**Stage:** Control  
**Status:** DONE

### Result

?????? ?????? ???????????? ??????????, ???????????? ??????? ????????? ?????????? ? ?????????? ????? ?????????? ?? ???????/??????????.

### Files created

- None.

### Files modified

- `docs/development-control/CONTEXT-MAP.md`
- `docs/development-control/WORK-QUEUE.md`
- `docs/development-control/STATUS.md`

### Tests added or changed

- None.

### Verification

| Check | Result |
|---|---|
| Manual document path and status validation | PASSED |

### Architecture review

- ?????????? ????? Constitution, ADR, Architecture Overview, Database Specification, Development Guide, Code Quality Standards, Master Implementation Plan ? Cursor AI Guide ?? ?????????? ?? ?????? ???????????? ?????? ? ???????? Accepted.

### Documentation updated

- `docs/development-control/CONTEXT-MAP.md`
- `docs/development-control/WORK-QUEUE.md`
- `docs/development-control/STATUS.md`

### Next task

`CONTROL-002`

## `CONTROL-002` ? `Build Stage 0 task queue`

**Date:** 2026-07-17  
**Stage:** Control  
**Status:** DONE

### Result

???????????? ???????????? Stage 0 ? ?????????? ?????? ? ???????????? scope, ?????????????, ?????????? ??????? ? ????????? ????????; ?????? ?????? Stage 0 ??????????? ? READY.

### Files created

- None.

### Files modified

- `docs/development-control/WORK-QUEUE.md`
- `docs/development-control/STATUS.md`

### Tests added or changed

- None.

### Verification

| Check | Result |
|---|---|
| Task-size and Stage 0 manifest conformity review | PASSED |

### Architecture review

- ??????? ?? ???????? ??????? Stage 0 (??? ???????? ?????? ? ??????-???????), ?????? ????????????? ?? ??????????? ?????????.

### Documentation updated

- `docs/development-control/WORK-QUEUE.md`
- `docs/development-control/STATUS.md`

### Next task

`STAGE0-001`

## `STAGE0-001` ? `Bootstrap repository reactor and parent pom`

**Date:** 2026-07-17  
**Stage:** Stage 0 ? Development Foundation  
**Status:** DONE

### Result

?????? ??????? Maven reactor (`tmp-parent`) ? ?????? ??????? Stage 0. ????? ?????????????? ???????????? ????? ??????????? `validate` ???????????? ????? ????????? portable Maven.

### Files created

- `pom.xml`
- `tmp-bootstrap-app/pom.xml`
- `tmp-ui-shell/pom.xml`
- `tmp-infra-db/pom.xml`
- `tmp-architecture-tests/pom.xml`

### Files modified

- `docs/development-control/WORK-QUEUE.md`
- `docs/development-control/STATUS.md`
- `docs/development-control/BLOCKERS.md`

### Tests added or changed

- None.

### Verification

| Check | Result |
|---|---|
| `.tools/apache-maven-3.9.9/bin/mvn.cmd -q -DskipTests validate` | PASSED |

### Architecture review

- ????????? ?????????? ??????????? foundation ????? ? ?? ?????? ??????-??????.

### Documentation updated

- `docs/development-control/WORK-QUEUE.md`
- `docs/development-control/STATUS.md`
- `docs/development-control/BLOCKERS.md`
- `docs/development-control/IMPLEMENTATION-LOG.md`
- `docs/development-control/VERIFICATION-LOG.md`

### Next task

`STAGE0-002`

## `STAGE0-002` ? `Configure dependency and plugin management baseline`

**Date:** 2026-07-17  
**Stage:** Stage 0 ? Development Foundation  
**Status:** DONE

### Result

? `tmp-parent` ????????? ???????????????? ?????? ? ?????????? build plugins ????? `dependencyManagement` ? `pluginManagement`, ??? ??????? ?????? baseline ?????? ??? ??????? Stage 0.

### Files created

- None.

### Files modified

- `pom.xml`
- `docs/development-control/WORK-QUEUE.md`
- `docs/development-control/STATUS.md`
- `docs/development-control/IMPLEMENTATION-LOG.md`
- `docs/development-control/VERIFICATION-LOG.md`

### Tests added or changed

- None.

### Verification

| Check | Result |
|---|---|
| `.tools/apache-maven-3.9.9/bin/mvn.cmd -q -DskipTests help:effective-pom` | PASSED |

### Architecture review

- ????????? ?????????? ??????????????? ??????, ??? ?????????? ?????????? ?????? ? ??? ?????? ?? ??????? Stage 0.

### Documentation updated

- `docs/development-control/WORK-QUEUE.md`
- `docs/development-control/STATUS.md`
- `docs/development-control/IMPLEMENTATION-LOG.md`
- `docs/development-control/VERIFICATION-LOG.md`

### Next task

`STAGE0-003`

## `STAGE0-003` ? `Wire formatting and static analysis gates`

**Date:** 2026-07-17  
**Stage:** Stage 0 ? Development Foundation  
**Status:** DONE

### Result

?????????? quality gates ? `verify`: enforcer (?????? Java/Maven), checkstyle ? spotbugs. ??????? ???????? ??????????? ????????????? ? ????????? ????? Maven.

### Files created

- None.

### Files modified

- `pom.xml`
- `docs/development-control/WORK-QUEUE.md`
- `docs/development-control/STATUS.md`
- `docs/development-control/IMPLEMENTATION-LOG.md`
- `docs/development-control/VERIFICATION-LOG.md`

### Tests added or changed

- None.

### Verification

| Check | Result |
|---|---|
| `.tools/apache-maven-3.9.9/bin/mvn.cmd -q verify -DskipTests` | PASSED |

### Architecture review

- ????????? ?????????? build quality pipeline, ??? ?????????? ??????-????????????????.

### Documentation updated

- `docs/development-control/WORK-QUEUE.md`
- `docs/development-control/STATUS.md`
- `docs/development-control/IMPLEMENTATION-LOG.md`
- `docs/development-control/VERIFICATION-LOG.md`

### Next task

`STAGE0-004`

## `STAGE0-004` ? `Establish test baseline and test module conventions`

**Date:** 2026-07-17  
**Stage:** Stage 0 ? Development Foundation  
**Status:** DONE

### Result

??????????? baseline ??? ?????? (JUnit dependency ? smoke test). ????? ??????????? JDK 21 verification `mvn test` ?????? ???????.

### Files created

- `tmp-bootstrap-app/src/test/java/com/tmp/bootstrap/BootstrapSmokeTest.java`

### Files modified

- `pom.xml`
- `tmp-bootstrap-app/pom.xml`
- `docs/development-control/WORK-QUEUE.md`
- `docs/development-control/STATUS.md`
- `docs/development-control/BLOCKERS.md`
- `docs/development-control/IMPLEMENTATION-LOG.md`
- `docs/development-control/VERIFICATION-LOG.md`

### Tests added or changed

- `BootstrapSmokeTest` (unit smoke test baseline)

### Verification

| Check | Result |
|---|---|
| `.tools/apache-maven-3.9.9/bin/mvn.cmd -q test` (JDK 21) | PASSED |

### Architecture review

- ?????????? ?? ??????? ?? ??????? Stage 0, ?? ??????????? ??????? ?????, ??????????????? ????????????? Java 21 baseline.

### Documentation updated

- `docs/development-control/WORK-QUEUE.md`
- `docs/development-control/STATUS.md`
- `docs/development-control/BLOCKERS.md`
- `docs/development-control/IMPLEMENTATION-LOG.md`
- `docs/development-control/VERIFICATION-LOG.md`

### Next task

`STAGE0-005`

## `STAGE0-005` ? `Create Spring composition root skeleton`

**Date:** 2026-07-17  
**Stage:** Stage 0 ? Development Foundation  
**Status:** DONE

### Result

???????? Spring Boot composition root ? `tmp-bootstrap-app`: `TmpBootstrapApplication`, `BootstrapConfiguration`, `application.yml` (non-web).

### Verification

| Check | Result |
|---|---|
| `.tools/apache-maven-3.9.9/bin/mvn.cmd -q -pl :tmp-bootstrap-app test` | PASSED |

### Next task

`STAGE0-006`

## `STAGE0-006` ? `Implement JavaFX empty shell bootstrap`

**Date:** 2026-07-17  
**Stage:** Stage 0 ? Development Foundation  
**Status:** DONE

### Result

?????????? JavaFX empty shell (`EmptyMainShell`, `JavaFxShellLauncher`, `DesktopBootstrap`) ? ????????? bootstrap ?? Spring.

### Verification

| Check | Result |
|---|---|
| `.tools/apache-maven-3.9.9/bin/mvn.cmd -q -pl :tmp-ui-shell test` | PASSED |

### Next task

`STAGE0-007`

## `STAGE0-007` ? `Configure PostgreSQL connectivity profiles`

**Date:** 2026-07-17  
**Stage:** Stage 0 ? Development Foundation  
**Status:** DONE

### Result

?????? `tmp-infra-db` ???????? ? PostgreSQL datasource profiles (`dev`/`test`) ? auto-configuration.

### Verification

| Check | Result |
|---|---|
| `.tools/apache-maven-3.9.9/bin/mvn.cmd -q -pl :tmp-infra-db test` | PASSED |

### Next task

`STAGE0-008`

## `STAGE0-008` ? `Add Flyway baseline migration flow`

**Date:** 2026-07-17  
**Stage:** Stage 0 ? Development Foundation  
**Status:** DONE

### Result

????????? baseline Flyway-???????? `V1__platform_baseline.sql` ? ?????????????? smoke-????? schema history.

### Verification

| Check | Result |
|---|---|
| `.tools/apache-maven-3.9.9/bin/mvn.cmd -q -pl :tmp-infra-db verify` | PASSED |

### Next task

`STAGE0-009`

## `STAGE0-009` ? `Integrate Testcontainers for PostgreSQL tests`

**Date:** 2026-07-17  
**Stage:** Stage 0 ? Development Foundation  
**Status:** DONE

### Result

????????? Testcontainers dependencies ? `FlywayPostgresIntegrationIT`, ?? verification ????????????? ??????????? Docker.

### Verification

| Check | Result |
|---|---|
| `.tools/apache-maven-3.9.9/bin/mvn.cmd -q -pl :tmp-infra-db verify` | FAILED (Docker not available) |

### Next task

`STAGE0-009` (resume after BLK-003 resolution)

## `STAGE0-009` ? `Integrate Testcontainers for PostgreSQL tests` (resolved)

**Date:** 2026-07-20  
**Stage:** Stage 0 ? Development Foundation  
**Status:** DONE

### Result

Docker Desktop + WSL2 ??????????; Testcontainers ???????? ?? 1.21.4 ? `api.version=1.44`. PostgreSQL container IT ????????.

### Verification

| Check | Result |
|---|---|
| `.tools/apache-maven-3.9.9/bin/mvn.cmd -q -pl :tmp-infra-db verify` | PASSED |

### Next task

`STAGE0-010`

## `STAGE0-010` ? `Create ArchUnit baseline architecture tests`

**Date:** 2026-07-20  
**Stage:** Stage 0 ? Development Foundation  
**Status:** DONE

### Result

???????? ?????? `tmp-architecture-tests` ? baseline ArchUnit-????????? ?????? UI/infra/Spring.

### Verification

| Check | Result |
|---|---|
| `.tools/apache-maven-3.9.9/bin/mvn.cmd -q verify -DskipITs` | PASSED |

### Next task

`STAGE0-011`

## `STAGE0-011` ? `Configure logging, runtime profiles, and packaging`

**Date:** 2026-07-20  
**Stage:** Stage 0 ? Development Foundation  
**Status:** DONE

### Result

????????? logging (`logback-spring.xml`), ??????? `dev`/`test`/`package`, jpackage app-image ? `dist/jpackage/TMP`.

### Verification

| Check | Result |
|---|---|
| `.tools/apache-maven-3.9.9/bin/mvn.cmd -q -Ppackage verify` | PASSED |
| Package artifact `dist/jpackage/TMP/TMP.exe` | PRESENT |

### Next task

`STAGE0-012`

## `STAGE0-012` ? `Run complete Stage 0 verification gate`

**Date:** 2026-07-20  
**Stage:** Stage 0 ? Development Foundation  
**Status:** DONE

### Result

?????? Stage 0 verification gate ???????. Exit criteria Stage 0 ????????????; Stage 0 ??????.

### Verification

| Check | Result |
|---|---|
| `.tools/apache-maven-3.9.9/bin/mvn.cmd -q verify` | PASSED |
| Package artifact present | PASSED |
| No business functionality in Stage 0 | PASSED |

### Next task

Stage 0 complete ? awaiting Stage 1 Start Gate

## Stage 2 ? Document Engine (summary)

## `STAGE2-026` ? `Final Stage 2 re-verification gate (re-review)`

**Date:** 2026-07-22  
**Stage:** Stage 2 ? Document Engine  
**Status:** DONE

### Result

Stage 2 ?????? ????? residual re-review fixes (BLK-011 transaction-final registry compensation, BLK-013 after-commit handler policy, PostgreSQL ITs, intra-module FK). Stage 3 ?? ?????.

### Verification

| Check | Result |
|---|---|
| `mvn clean verify` | PASSED |
| `mvn clean verify -Ppackage` | PASSED |
| Manual `dist/jpackage/TMP/TMP.exe` | PASSED |
| BLK-011, BLK-013 | RESOLVED |
| Stage 3 start | NOT STARTED |

### Next task

Stage 2 complete ? awaiting Stage 3 Start Gate

## `STAGE2-025` ? `FK document_type_id decision and invariant`

**Date:** 2026-07-22  
**Stage:** Stage 2 ? Document Engine  
**Status:** DONE

### Result

???????? intra-module FK `fk_documents_document_type` (`documents.document_type_id` ? `document_types.id`) ????? `V3__documents_document_type_fk.sql`. ??????? ??????????? ? Database Specification ?12 (cross-module FK ?????????; ??? ??????? ? schema `documents`). ????????????? `createDocument` ????????? `documentTypeExists`.

### Files created

- `V3__documents_document_type_fk.sql`

### Next task

`STAGE2-026`

## `STAGE2-024` ? `PostgreSQL Testcontainers Document Engine ITs`

**Date:** 2026-07-22  
**Stage:** Stage 2 ? Document Engine  
**Status:** DONE

### Result

???????? `DocumentEnginePostgresIntegrationIT` ? ????????? registration/operation rollback, optimistic lock, concurrent post/update, after-commit/no-event-on-rollback, failing subscriber, snapshots/journal, file storage, FK presence. H2 component tests ?????????. ???????? `docker-java.properties` (`api.version=1.44`) ??? Docker Engine 29.

### Files created

- `DocumentEnginePostgresIntegrationIT.java`
- `tmp-document-engine/src/test/resources/docker-java.properties`

### Next task

`STAGE2-025` / `STAGE2-026`

## `STAGE2-023` ? `After-commit handler failure policy (BLK-013)`

**Date:** 2026-07-22  
**Stage:** Stage 2 ? Document Engine  
**Status:** DONE

### Result

Best-effort after-commit delivery: handler failures ?????????? ? ?? ?????????????? ??????????? ????. ????????/journal ???????? committed. Platform Core EventBus contract ?? ???????. Callers must not retry document mutations on delivery failure.

### Files modified

- `TransactionAfterCommitEventPublisher.java`

### Tests added or changed

- `DefaultDocumentEngineTransactionEventTest.failingAfterCommitHandlerDoesNotFailDocumentOperation`

### Next task

`STAGE2-024`

## `STAGE2-022` ? `Registry rollback compensation (BLK-011 reopen)`

**Date:** 2026-07-22  
**Stage:** Stage 2 ? Document Engine  
**Status:** DONE

### Result

In-memory processor registry ?????????????? ??? ????? non-COMMITTED outcome ????? `TransactionSynchronization.afterCompletion`. Outer rollback / commit-failure path ??????? registry; ????????? ??????????? ???????. Create ??????????? ??? ?????????? ???? ? ??.

### Files modified

- `DefaultDocumentEngine.java`
- `DefaultDocumentProcessorRegistry.java`

### Tests added or changed

- `DefaultDocumentEngineRegistrationTransactionTest`

### Next task

`STAGE2-023`

## `STAGE2-021` ? `Final Stage 2 re-verification gate`

**Date:** 2026-07-22  
**Stage:** Stage 2 ? Document Engine  
**Status:** DONE

### Result

Stage 2 ?????? ????? ?????????? acceptance-review blockers BLK-010..012. ?????? verification ? ?????? ?????? TMP.exe ???????. Stage 3 ?? ?????. (??????? reopened ??? residual BLK-011/BLK-013; ???????????? ?????? ? STAGE2-026.)

### Verification

| Check | Result |
|---|---|
| `mvn clean verify` | PASSED |
| `mvn clean verify -Ppackage` | PASSED |
| Manual `dist/jpackage/TMP/TMP.exe` | PASSED |
| BLK-010..012 | RESOLVED (BLK-011 later reopened) |
| Stage 2 exit criteria | CONFIRMED |
| Stage 3 start | NOT STARTED |

### Documentation updated

- STATUS; WORK-QUEUE; BLOCKERS; IMPLEMENTATION-LOG; VERIFICATION-LOG

### Next task

Stage 2 complete ? awaiting Stage 3 Start Gate

## `STAGE2-020` ? `Expanded lifecycle/rollback/concurrency tests`

**Date:** 2026-07-22  
**Stage:** Stage 2 ? Document Engine  
**Status:** DONE

### Result

????????? ????????: processor failure rollback (create/post/unpost), invalid transitions, immutable POSTED/CLOSED, delete restrictions, optimistic locking, concurrent post/update, version snapshots, journal consistency, close allow/reject, file storage adapter.

### Tests added or changed

- `DefaultDocumentEngineLifecycleTest`
- `JdbcDocumentFileStorageAdapterTest`
- `ConfigurableDocumentProcessor` (test support)

### Verification

| Check | Result |
|---|---|
| Document engine + bootstrap tests | PASSED |

### Next task

`STAGE2-021`

## `STAGE2-019` ? `Post-commit event publishing (BLK-012)`

**Date:** 2026-07-22  
**Stage:** Stage 2 ? Document Engine  
**Status:** DONE

### Result

??????? DocumentCreated/Posted/Unposted/Closed/Deleted ??????????? ?????? ????? commit ????? Spring `TransactionSynchronization.afterCommit`. ??? rollback ??????? ?? ???????????. Message broker ?? ?????????.

### Files created

- `TransactionAfterCommitEventPublisher.java`

### Files modified

- `DefaultDocumentEngine.java`
- `DocumentEngineAutoConfiguration.java`

### Tests added or changed

- `DefaultDocumentEngineTransactionEventTest`

### Verification

| Check | Result |
|---|---|
| Transaction event integration tests | PASSED |
| BLK-012 | RESOLVED |

### Next task

`STAGE2-020`

## `STAGE2-018` ? `Atomic processor registration (BLK-011)`

**Date:** 2026-07-22  
**Stage:** Stage 2 ? Document Engine  
**Status:** DONE

### Result

??????????? processor ??????????? ? document type: DB `registerDocumentType` ??????????? ?? in-memory `processorRegistry.register`. ??? DB failure partial state ? registry ?? ????????; ????????? ??????????? ????????.

### Files modified

- `DefaultDocumentEngine.java`

### Tests added or changed

- `DefaultDocumentEngineRegistrationTest` (duplicate, DB failure, retry)

### Verification

| Check | Result |
|---|---|
| Registration atomicity tests | PASSED |
| BLK-011 | RESOLVED |

### Next task

`STAGE2-019`

## `STAGE2-017` ? `Fix duplicate DocumentEngine beans (BLK-010)`

**Date:** 2026-07-22  
**Stage:** Stage 2 ? Document Engine  
**Status:** DONE

### Result

???????? ????? ???? Spring bean ???? `DocumentEngine`. `DesktopBootstrap.getBean(DocumentEngine.class)` ?????? ?? ???????? ambiguous candidates.

### Files modified

- `DocumentEngineAutoConfiguration.java` (?????? `documentEngineFacade`)
- `DocumentEnginePlatformRegistrar.java`

### Tests added or changed

- `DocumentEngineBeanLookupTest`
- `DesktopBootstrapLookupSmokeTest`

### Verification

| Check | Result |
|---|---|
| Bean lookup + DesktopBootstrap smoke | PASSED |
| BLK-010 | RESOLVED |

### Next task

`STAGE2-018`

## `STAGE2-016` ? `Complete Stage 2 Document Engine`

**Date:** 2026-07-21  
**Stage:** Stage 2 ? Document Engine  
**Status:** DONE

### Result

?????????? ?????? `tmp-document-engine` ??? domain-independent ?????????? ?????????? ???????????: ???? ??????????, ?????? lifecycle, ??????????? ???????????, storage/journal/version ports, JDBC adapters, ???????? ????? `documents`, bootstrap integration ? ????????????? ???????????.

### Key deliverables

| Component | Location |
|---|---|
| Public API | `com.tmp.document.api` (`DocumentEngine`, metadata/commands/query/status) |
| Processor contract | `DocumentProcessor` (one type ? one processor) |
| Engine implementation | `DefaultDocumentEngine` |
| Persistence ports | `DocumentStoragePort`, `LifecycleJournalPort`, `DocumentVersionPort`, `DocumentFileStoragePort` |
| JDBC adapters | `JdbcDocumentStorageAdapter`, `JdbcLifecycleJournalAdapter`, `JdbcDocumentVersionAdapter`, `JdbcDocumentFileStorageAdapter` |
| Database migration | `V2__documents_schema.sql` (`documents` schema + tables/indexes/checks) |
| Spring wiring | `DocumentEngineAutoConfiguration`, platform component registrar |
| UI bridge | Bootstrap renders document panel text; UI shell remains independent |
| Architecture rules | `Stage2DocumentEngineArchitectureTest` |

### Verification

| Check | Result |
|---|---|
| `mvn clean verify` | PASSED |
| `mvn clean verify -Ppackage` | PASSED |
| Stage 2 exit criteria | CONFIRMED |
| Stage 3 start | NOT STARTED |

### Next task

Stage 2 complete ? awaiting Stage 3 Start Gate (later reopened for BLK-010..012; closed again in STAGE2-021)

## Stage 1 ? Platform Core (summary)

## `STAGE1-016` ? `Fix registration/lifecycle race condition (BLK-009)`

**Date:** 2026-07-21  
**Stage:** Stage 1 ? Platform Core  
**Status:** DONE

### Result

????????? race condition ????? registration ? lifecycle. ?????? monitor `DefaultLifecycleManager` ??? ???? state transitions ? `registerComponentWithRegistry()`. Deterministic concurrency test (200 iterations). ?????????? ????????? STOPPED restart.

### Key deliverables

| Fix | Location |
|---|---|
| Unified synchronization | `DefaultLifecycleManager.registerComponentWithRegistry()` |
| Removed split lock | `DefaultPlatformCore` delegates to lifecycle manager |
| Safe startup iteration | `List.copyOf(components.values())` in `startAll()` |
| Concurrency + restart tests | `DefaultPlatformCoreRegistrationTest` |

### Verification

| Check | Result |
|---|---|
| `mvn clean verify` | PASSED |
| `mvn clean verify -Ppackage` | PASSED |
| BLK-009 | RESOLVED |

### Next task

Stage 1 complete ? awaiting Stage 2 Start Gate

---

## `STAGE1-015` ? `Fix Stage 1 re-review remaining defects (BLK-008)`

**Date:** 2026-07-21  
**Stage:** Stage 1 ? Platform Core  
**Status:** DONE

### Result

????????? ?????????? ??????? ????????? ???????? Stage 1. Registration guard ?? platform state; platform events ? `com.tmp.core.api.event.platform`; shutdown listener ? `try/finally`; ?????????? ArchUnit ??????? api-only.

### Key deliverables

| Fix | Location |
|---|---|
| Registration lifecycle guard | `DefaultPlatformCore.isRegistrationAllowed()` |
| Public platform events | `com.tmp.core.api.event.platform` |
| Shutdown resilience | `PlatformCoreAutoConfiguration.PlatformCoreLifecycleListener` |
| Generic API boundary rule | `Stage1PlatformCoreArchitectureTest.externalModulesUseOnlyCorePublicApi` |

### Verification

| Check | Result |
|---|---|
| `mvn clean verify` | PASSED |
| `mvn clean verify -Ppackage` | PASSED |
| BLK-008 | RESOLVED |

### Next task

Stage 1 complete ? awaiting Stage 2 Start Gate

---

## `STAGE1-014` ? `Fix Stage 1 acceptance review blockers (BLK-005..007)`

**Date:** 2026-07-20  
**Stage:** Stage 1 ? Platform Core  
**Status:** DONE

### Result

????????? ??? ??????????? ??????? acceptance review. Event metadata ?????? immutable ????? `AbstractPlatformEvent` / `AbstractDomainEvent`. `DefaultLifecycleManager` ????????? ? ?????????? rollback ? platform state ?? failure. ?????? ????????? registration path ? `PlatformCore.registerComponent()`. ????????? Service Registry count; ????????? EventBus ? architecture tests.

### Key deliverables

| Fix | Location |
|---|---|
| Stable event contract | `AbstractPlatformEvent`, `AbstractDomainEvent`, updated platform events |
| Lifecycle failure policy | `DefaultLifecycleManager`, `DefaultLifecycleManagerTest` |
| Atomic registration | `DefaultPlatformCore.registerComponent()`, `DefaultPlatformCoreRegistrationTest` |
| Service registry accuracy | `registeredServiceCount()`, `DefaultServiceRegistryTest` |
| API boundary enforcement | `Stage1PlatformCoreArchitectureTest` (com.tmp.core root blocked) |

### Verification

| Check | Result |
|---|---|
| `mvn clean verify` | PASSED |
| `mvn clean verify -Ppackage` | PASSED |
| BLK-005..007 | RESOLVED |
| Manual TMP.exe launch | PASSED (window opens, process stops cleanly) |

### Next task

Stage 1 complete ? awaiting Stage 2 Start Gate

---

**Date:** 2026-07-20  
**Status:** DONE (STAGE1-001..STAGE1-013)

### Result

?????????? ?????? `tmp-platform-core` ? ????????? API (`com.tmp.core.api`), registries (Platform/Service/Capability), ?????????? Event Bus, lifecycle management, platform configuration, Spring auto-configuration, ArchUnit-????????? ? ??????????? UI-?????????? ??????? ?????????.

### Key deliverables

| Component | Location |
|---|---|
| Public Core API | `tmp-platform-core/.../com/tmp/core/api/` |
| Registries | `DefaultPlatformRegistry`, `DefaultServiceRegistry`, `DefaultCapabilityRegistry` |
| Event Bus | `SynchronousEventBus` (sync, no broker) |
| Lifecycle | `DefaultLifecycleManager` |
| Configuration | `SpringPlatformConfiguration`, `PlatformCoreProperties` |
| Bootstrap wiring | `PlatformCoreAutoConfiguration`, `DesktopBootstrap` |
| Architecture tests | `Stage1PlatformCoreArchitectureTest` |
| UI status | `EmptyMainShell` bottom label via status string |

### Verification

| Check | Result |
|---|---|
| `mvn clean verify` | PASSED |
| `mvn clean verify -Ppackage` | PASSED |
| Unit tests (platform-core) | PASSED |
| Integration tests (bootstrap) | PASSED |
| Architecture tests | PASSED |
| No domain/business logic in Core | CONFIRMED |

### Next task

Stage 1 complete ? awaiting Stage 2 Start Gate

## `STAGE0-012` ? `Run complete Stage 0 verification gate` (BLK-004 rework)

**Date:** 2026-07-20  
**Stage:** Stage 0 ? Development Foundation  
**Status:** DONE

### Result

????????? ??????????? ?????? acceptance review: `TmpBootstrapApplication` ?????? ?? ????????? DataSource/Flyway auto-configuration. ????????? ??????? `dev`/`test`/`package`; package-??????? ?????? `TMP_DB_URL`, `TMP_DB_USERNAME`, `TMP_DB_PASSWORD`. ???????? `TmpBootstrapPostgresIntegrationIT` ?? ???????? entry point; ??????? `SpringContextSmokeTest` ? `PackagingSmokeIT`. ????????? ??????? jpackage (pre-integration-test ????? repackage).

### Verification

| Check | Result |
|---|---|
| `.tools/apache-maven-3.9.9/bin/mvn.cmd clean verify` | PASSED |
| `.tools/apache-maven-3.9.9/bin/mvn.cmd clean verify -Ppackage` | PASSED |
| `TmpBootstrapPostgresIntegrationIT` (PostgreSQL Testcontainers) | PASSED |
| Package artifact `dist/jpackage/TMP/TMP.exe` | PRESENT |

### Next task

Stage 0 complete ? awaiting Stage 1 Start Gate

## `Stage 3 Start Gate` ? `Baseline verification before Capability Engine`

**Date:** 2026-07-22  
**Stage:** Stage 3 ? Capability Engine  
**Status:** DONE

### Result

???????? ???????????? Stage 3 Start Gate: ????????????, ??? `git status` ?? ???????? ??????????? ????????? production-???? (?????? ??????????????? `.gitignore` ? ??????????? `target/`, ?? ??????????? ? ????), `HEAD` ????????? ? `origin/master` (`af0d2a1b86c3e340398face46dbdf3e8c537e452`), Stage 2 ?????? ?? 100%, ??? blockers Stage 0?2 ? ??????? RESOLVED, STAGE2-026 ? ????????? ??????????? ??????. JDK 21 (Temurin 21.0.11+10, portable `.tools/jdk-21.0.11+10`) ? Maven 3.9.9 (portable `.tools/apache-maven-3.9.9`) ????????. `mvn clean verify` ???????? ??? baseline ? ?????? ????????? (105 ??????, 0 failures/errors ?? ???? ???????, ??????? PostgreSQL Testcontainers ITs ? `tmp-document-engine` ? `tmp-bootstrap-app`).

??????? ???????????? ?????????: Capability Engine Specification, Platform Core Specification (????????? API `com.tmp.core.api.*`), Document Engine ????????? API (`com.tmp.document.api.*`), ??????????? ADR (ADR-001, ADR-002, ADR-003, ADR-019, ADR-022), UI/UX Specification (?????? ?????????), governance rule, ??????? ????????? `tmp-platform-core`/`tmp-document-engine`/`tmp-bootstrap-app`/`tmp-architecture-tests`.

### Design decision ? external contribution atomicity (no blocker required)

??????????????? ????: `DocumentEngine.registerProcessor()` (public API) ? `ServiceRegistry.register()` (public API) ?? ????????????? ????????? compensating unregister. ???????? ?????????? ???????????:
- `DefaultDocumentProcessorRegistry`/`DefaultDocumentEngine.registerProcessor()` ??? ???????? ?? ????? ??????? (Stage 2 BLK-011/018): ??? duplicate typeId ??? DB-?????? ?????? ?? ??????????????; ????????? ????????? ??????????.
- `DefaultServiceRegistry.register()` ?? ???????? ???????? duplicate ? ?? ??????? ?????????? (?????????? ??????? ?? ???????? ?????????).

???????? ??????????? ???????: Capability Engine ????????? pre-validation (???????? ???????????? ????? read-only `documentEngine.registeredTypes()` ? `serviceRegistry.lookup()`) ??? ?????? registration lock ?? ?????? ??????? ?????????? ???????, ? ??????????? document-???????????, ? ????? service-??????????? ??? ????????? ???? atomic registration (????? ???? internal-catalog ?????, ??????? ????????? ???????????). ????????? service-??????????? ?????????? ??????? ?? ???????? ?????????, ? document-??????????? ?????????????? ???????? ?? ????? ???????, ?????????? ????????? ???????????? ???????? "??????? ??????????? ????? ??? ???????????". ?????????? ????????????? ???? (??????? ????????? ????????? `ServiceRegistry`) ??????????????? ??? known limitation ? Javadoc `DefaultCapabilityRegistrationService`, ? ?? ??????????. ????????? API Platform Core/Document Engine ?? ??????????; blocker ?? ?????????.

### Verification

| Check | Result |
|---|---|
| `git status --short` | clean production code (only unrelated `.gitignore` diff) |
| `git rev-parse HEAD` vs `origin/master` | MATCH (`af0d2a1b86c3e340398face46dbdf3e8c537e452`) |
| `mvn clean verify` | PASSED (BUILD SUCCESS, 105 tests, 0 failures) |

### Next task

STAGE3-001

## `STAGE3-001` ? `Bootstrap tmp-capability-engine module and public API package skeleton`

**Date:** 2026-07-22  
**Stage:** Stage 3 ? Capability Engine  
**Status:** DONE

### Result

?????? Maven-?????? `tmp-capability-engine`, ????????? ? root reactor (`<modules>` ? `<dependencyManagement>`), ??????? ?????? ?? `tmp-platform-core`, `tmp-document-engine` (????????? API) ? `spring-boot-starter`; test-scope ????????????? ??????? `tmp-infra-db`, `spring-boot-starter-jdbc`, `spring-boot-starter-test`, JUnit, Testcontainers (postgresql) ? ???????, ??? ??????? ????? STAGE3-015/019, ??? ????????????? ? production-???? ?? ???? ????. ?????? ?????? ????? `com.tmp.capability.api` (`package-info.java`), ??? ??????? ????????? ? ??? ???????? ??????? ? STAGE3-002.

### Files created

- `tmp-capability-engine/pom.xml`
- `tmp-capability-engine/src/main/java/com/tmp/capability/api/package-info.java`

### Files modified

- `pom.xml` (root reactor: added module + dependencyManagement entry)

### Tests added or changed

- none (pure structural task, matches STAGE1-001/STAGE2-001 precedent).

### Verification

| Check | Result |
|---|---|
| `mvn -q -DskipTests validate` (full reactor) | PASSED |
| `mvn -q -pl :tmp-capability-engine -am compile` | PASSED |
| `mvn -q -pl :tmp-capability-engine -am verify -DskipTests` (checkstyle + spotbugs gates) | PASSED |

### Architecture review

- Module depends only on `tmp-platform-core`, `tmp-document-engine` public APIs and Spring Boot starter; no business logic present.

### Next task

STAGE3-002

---

## `STAGE3-002` ? `CapabilityId and CapabilityVersion value objects with version compatibility rule`

**Date:** 2026-07-22
**Stage:** Stage 3 ? Capability Engine
**Status:** DONE

### Result

??????????? immutable value objects `CapabilityId` (???????? ??????, ??????????? ????????????? ??? ??????-??????) ? `CapabilityVersion` (`MAJOR.MINOR.PATCH`, ??? ??????? SemVer-??????????). `CapabilityVersion` ????????? `Comparable<CapabilityVersion>` ? ????????????????? ?????????? ?? ??????????? ? ????? `isCompatibleWith(CapabilityVersion required)`, ??????????? ??????????????? ? design decisions ???????: ??????????? major ?????????? (????? ????????????); ??? ?????? major ?????????? minor/patch ?????? ???? `>=` ????????? (????????????????? ?? (minor, patch)). ???????????? ?????? ?????? (??????????? ?????????, ??????????/????????????? ????????) ??????????? ? `IllegalArgumentException` ????? ??????? regex `(\d+)\.(\d+)\.(\d+)` ? `Matcher.matches()` (?????? ?????????? ??????).

### Files created

- `tmp-capability-engine/src/main/java/com/tmp/capability/api/CapabilityId.java`
- `tmp-capability-engine/src/main/java/com/tmp/capability/api/CapabilityVersion.java`
- `tmp-capability-engine/src/test/java/com/tmp/capability/api/CapabilityIdTest.java`
- `tmp-capability-engine/src/test/java/com/tmp/capability/api/CapabilityVersionTest.java`

### Files modified

- none.

### Tests added or changed

- `CapabilityIdTest`: ???????? id, blank/empty/null ?????????, `equals`/`hashCode` ?? ????????.
- `CapabilityVersionTest`: ???????? ??????? ???????????; ?????????? ??? ??????????? ??????????, ?????????? ????????, ????????????? ????????, `null`; ????????????? ??? ?????? major ? minor/patch ???? ??? ????? ?????????? (??????? ?????????); ??????????????? ??? ?????? major ? ??? me????? minor/patch ? ??? ?? major; ??????????????????? ? ?????????????? `compareTo`; `equals`/`hashCode` ?? ???????? ??????????? (?? ?? ???????? ??????).

### Verification

| Check | Result |
|---|---|
| `mvn -q -pl :tmp-platform-core,:tmp-document-engine -am install -DskipTests` (upstream artifacts refreshed in local repo) | PASSED |
| `mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityIdTest,CapabilityVersionTest` | PASSED |
| `mvn -q -pl :tmp-capability-engine test` (full module test suite) | PASSED |
| `mvn -q -pl :tmp-capability-engine verify` (checkstyle + spotbugs gates) | PASSED |

### Architecture review

- ?????? ????? ????????? ???? ? `com.tmp.capability.api`; ??????? ????????? ???????????? ?????????? Platform Core / Document Engine.
- ??? registry/lifecycle/discovery ?????? ? ???????? ????????? value objects, ??? ? ???????????.
- ??? ??????????? ?? ??????? SemVer-??????????.

### Next task

STAGE3-003

---

## `STAGE3-003` ? `Dependency descriptor and dependency validation error contract`

**Date:** 2026-07-22
**Stage:** Stage 3 ? Capability Engine
**Status:** DONE

### Result

?????????? immutable `DependencyDescriptor` (???? `CapabilityId` ??????? ??????????? + ?????????? ????????? `CapabilityVersion`, null-????????, `equals`/`hashCode` ?? ????? ?????) ? unchecked `DependencyValidationException` ? ?????????????? ???????? ?????? ????????? ???????????? ? nested enum `DependencyValidationReason` (`MISSING_DEPENDENCY, SELF_DEPENDENCY, DUPLICATE_DEPENDENCY, INCOMPATIBLE_VERSION, CYCLIC_DEPENDENCY`). ?????????? ????????? ?????? ????? ?????????????? ??????????? ??????? (`missingDependency`, `selfDependency`, `duplicateDependency`, `incompatibleVersion`, `cyclicDependency`), ?????? ????????? ?????? ???????????????? ????????? ? ?????? ?????? ?????????? `CapabilityId` (`offendingIds()`) ??? ?????? ???????????. ?? descriptor, ?? exception ?? ???????? ?????? ????????? ????? ???????????? ? ??? ????????? ? STAGE3-010.

### Files created

- `tmp-capability-engine/src/main/java/com/tmp/capability/api/DependencyDescriptor.java`
- `tmp-capability-engine/src/main/java/com/tmp/capability/api/DependencyValidationException.java`
- `tmp-capability-engine/src/test/java/com/tmp/capability/api/DependencyDescriptorTest.java`

### Files modified

- none.

### Tests added or changed

- `DependencyDescriptorTest`: ???????? ??????????? ? ?????? ? ?????; `null` id ????????; `null` ?????? ?????????; `equals`/`hashCode` ?? ???? (id, minimumVersion), ??????? ???????? ?????? ?? id ? ?????? ?? ??????.

### Verification

| Check | Result |
|---|---|
| `mvn -q -pl :tmp-capability-engine test -Dtest=DependencyDescriptorTest` | PASSED |
| `mvn -q -pl :tmp-capability-engine verify` (full module test suite + checkstyle + spotbugs) | PASSED |

### Architecture review

- ?????? ????? ????????? ???? ? `com.tmp.capability.api`; ??????? ????????? ???????????? ??????????.
- `DependencyDescriptor` ? `DependencyValidationException` ? ?????? data/error-????????? ??? ??????????? ?? registry/graph ??????, ??? ? ???????????.
- ??? ?????? ?? ?????????? ??????-capability ? ?????? ??????????? ??????????????.

### Next task

STAGE3-004

---

## `STAGE3-004` ? `Command, View, Navigation and Permission descriptor contracts`

**Date:** 2026-07-22
**Stage:** Stage 3 ? Capability Engine
**Status:** DONE

### Result

??????????? ?????? ???????????, ?????-??????????? immutable metadata-?????????: `PermissionDescriptor` (id/displayName/description ? ?????? ???????? ?????, ??? ?????????????/?????/???????? ???????), `CommandDescriptor` (id/displayName/`requiredPermissionIds` ? ???????????? ?????? ????? defensive `List.copyOf`), `ViewDescriptor` (id/displayName/`navigationTargetId` ? ?????? routing-??????????, ??? ?????? ?? FXML/Controller/ViewModel), `NavigationContribution` (id/displayName/viewId/order ? ?????????? ??? ?????????? ?????? ?????????). ??? ?????? ???? ?????????? ???????? (non-blank) ????????????? ? ????????? ????????? ?????????? ??? ??????????????? ????? ??????????? ??????? `of(...)`, `equals`/`hashCode` ?????????? ?? ???????????? ?????????????? ???? (permissionId/commandId/viewId/navigationId) ???????? acceptance criteria. ?? ???? ????? ?? ???????? ?????? ???????????, ?? ??????? ?? JavaFX/Spring/persistence.

### Files created

- `tmp-capability-engine/src/main/java/com/tmp/capability/api/PermissionDescriptor.java`
- `tmp-capability-engine/src/main/java/com/tmp/capability/api/CommandDescriptor.java`
- `tmp-capability-engine/src/main/java/com/tmp/capability/api/ViewDescriptor.java`
- `tmp-capability-engine/src/main/java/com/tmp/capability/api/NavigationContribution.java`
- `tmp-capability-engine/src/test/java/com/tmp/capability/api/ContributionDescriptorsTest.java`

### Files modified

- `tmp-capability-engine/pom.xml` (added `spotbugs-annotations` provided-scope dependency, matching `tmp-document-engine` precedent, to support `@SuppressFBWarnings` on the intentionally-safe immutable-list getter).

### Tests added or changed

- `ContributionDescriptorsTest` (nested per type): valid construction and field access; blank/null identifier rejected; `CommandDescriptor.requiredPermissionIds()` returns an unmodifiable list (`UnsupportedOperationException` on mutation) and is defensively copied from the constructor argument; `equals`/`hashCode` by identifier for all four types; all four types are `final` pure data classes.

### Verification

| Check | Result |
|---|---|
| `mvn -q -pl :tmp-capability-engine test -Dtest=ContributionDescriptorsTest` | PASSED |
| `mvn -q -pl :tmp-capability-engine verify` (full module test suite + checkstyle + spotbugs) | PASSED (after adding `@SuppressFBWarnings("EI_EXPOSE_REP")` with justification on `CommandDescriptor.requiredPermissionIds()`, since SpotBugs cannot statically infer that a `List.copyOf`-produced list is immutable) |

### Architecture review

- Only new public types in `com.tmp.capability.api`; nothing existing changes.
- No FXML/Controller/ViewModel classes, no permission-checking/authorization logic, no user/role types ? matches "Forbidden" scope exactly.
- No dependency on JavaFX, Spring, or persistence in any of the four new types.

### Next task

STAGE3-005

---

## `STAGE3-005` ? `Public service, event, settings and document contribution contracts`

**Date:** 2026-07-22
**Stage:** Stage 3 ? Capability Engine
**Status:** DONE

### Result

??????????? ?????? ???????????, ?????-??????????? immutable metadata-?????????, ??????????? ??? ??????? ?????????? ? Platform Core/Document Engine: `PublicServiceContribution<T>` (generic-holder ?????????? ???????; `serviceType`/`serviceInstance` non-null, instance ?????? ???? assignable ? declared type ? ??????????? ? ???????????? ????? `Class.isInstance`); `EventContribution` (id+description ???????????? ???? ???????, ??? ????????????? payload); `SettingsContribution` (key/displayName/description/defaultValue ? ?????? descriptor, ??? persistence); `DocumentContribution` (documentTypeId/displayName/description + ?????? ?? `com.tmp.document.api.DocumentProcessor`, ? fail-fast ?????????, ??? `processor.documentTypeId()` ????????? ? ?????????? `documentTypeId`). ??? ?????? ???? ? ?????? ?????? ??? ???????? ????????: ?? ???? ??????????? ?? ?????????? ? Platform Core ??? Document Engine registration API. `equals`/`hashCode` ??? ???? ????? ?????????? ?? ????????????????? ????? (`serviceType`, `eventTypeId`, `settingKey`, `documentTypeId` ??????????????), ????????? ??????? STAGE3-004.

### Files created

- `tmp-capability-engine/src/main/java/com/tmp/capability/api/PublicServiceContribution.java`
- `tmp-capability-engine/src/main/java/com/tmp/capability/api/EventContribution.java`
- `tmp-capability-engine/src/main/java/com/tmp/capability/api/SettingsContribution.java`
- `tmp-capability-engine/src/main/java/com/tmp/capability/api/DocumentContribution.java`
- `tmp-capability-engine/src/test/java/com/tmp/capability/api/IntegrationContributionDescriptorsTest.java`

### Files modified

- none.

### Tests added or changed

- `IntegrationContributionDescriptorsTest` (nested per type): valid construction and field access for all four types; `PublicServiceContribution` rejects a service instance not assignable to the declared type (using a raw-cast test double to bypass compile-time generics), rejects `null` type/instance; `DocumentContribution` rejects a processor whose `documentTypeId()` does not match the declared id (using an inline `DocumentProcessor` test double), rejects blank/`null` document type id and `null` processor; `EventContribution`/`SettingsContribution` reject blank/`null` identifiers; `equals`/`hashCode` by identifying key for all four types.

### Verification

| Check | Result |
|---|---|
| `mvn -q -pl :tmp-capability-engine test -Dtest=IntegrationContributionDescriptorsTest` | PASSED |
| `mvn -q -pl :tmp-capability-engine verify` (full module test suite + checkstyle + spotbugs) | PASSED |

### Architecture review

- Only new public types in `com.tmp.capability.api`; read-only usage of `com.tmp.document.api.DocumentProcessor` (no change to Document Engine).
- No constructor calls into Platform Core or Document Engine registration APIs ? pure data contracts, consistent with "Forbidden" scope.
- No persistence of settings values; `SettingsContribution` is a registration-only descriptor.

### Next task

STAGE3-006

---

## `STAGE3-006` ? `CapabilityDescriptor aggregate, CapabilityLifecycleState and Capability SPI contract`

**Date:** 2026-07-22
**Stage:** Stage 3 ? Capability Engine
**Status:** DONE

### Result

?????????? `CapabilityLifecycleState` enum (????????????? ????? ?? 8 ??????: `DISCOVERED, VALIDATED, REGISTERED, INITIALIZED, ACTIVE, STOPPED, DEACTIVATED, FAILED`); `Capability` SPI-????????? (`descriptor()`, `onInitialize()`, `onActivate()`, `onDeactivate()`, `onStop()`) ??? ?????? ?????? ?? `com.tmp.core`/`com.tmp.document` ? ?????? ???????? hooks, capability ?? ?????????? ? ????????????? ??????; ? immutable `CapabilityDescriptor`, ???????????? ??? ????????? STAGE3-002..005, ??????????? ????????????? ????? `Builder`. `Builder.build()` ?????????? ???????????? ???? (`id` ? `NullPointerException`, `name`/`version`/`description` ? non-null/non-blank) ? ????????? descriptor-level ???????????????????: ?????????? ????????????? id ? ?????? ?? 8 ????????? contributions ? permission id, command id, view id, navigation id, event type id, settings key, document type id ? dependency target id. ??? ????????????? ??????????? ??????????????? ??? ???????????? `DependencyValidationException.duplicateDependency(...)` (?????????????? ???????? ?? STAGE3-003); ??? ????????? 7 ????????? ???????? ????? nested `CapabilityDescriptor.DuplicateContributionException` (unchecked, ? ?????? ?????????? "Duplicate &lt;category&gt; '&lt;id&gt;' in capability descriptor"). ??? 9 ????????? (`dependencies`, `permissions`, `commands`, `views`, `navigationContributions`, `documents`, `publicServices`, `events`, `settings`) ? defensive-copied ????? `List.copyOf` ? ???????????.

### Files created

- `tmp-capability-engine/src/main/java/com/tmp/capability/api/CapabilityLifecycleState.java`
- `tmp-capability-engine/src/main/java/com/tmp/capability/api/Capability.java`
- `tmp-capability-engine/src/main/java/com/tmp/capability/api/CapabilityDescriptor.java`
- `tmp-capability-engine/src/test/java/com/tmp/capability/api/CapabilityDescriptorTest.java`

### Files modified

- none.

### Tests added or changed

- `CapabilityDescriptorTest`: ???????? descriptor ?? ????? 9 ?????? contributions ????????????; ????????????? id ???????? (`NullPointerException`); ????????? ???? ?? ???????? ??? ?????? ?? 8 ????????? (permission/command/view/navigation/event/settings/document/dependency), ?????? ????????????? ??????????? ??????????? ?? ?????????? `DependencyValidationReason.DUPLICATE_DEPENDENCY`; ????????? ???? ?? ?????????????? (`UnsupportedOperationException` ??? ??????? `add`) ??? ?????? ?? 9 ?????????; ????????? ????????, ??? `Capability` ? ????????? ??? ?????????? ??????? ?? `com.tmp.core`/`com.tmp.document`.

### Verification

| Check | Result |
|---|---|
| `mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityDescriptorTest` | PASSED |
| `mvn -q -pl :tmp-capability-engine verify` (full module test suite + checkstyle + spotbugs) | PASSED |

### Architecture review

- ?????? ????? ????????? ???? (`CapabilityDescriptor`, `CapabilityLifecycleState`, `Capability`); ?????? ????????????? ?? ????????.
- ??????? registry/lifecycle-manager ?????????? ? ??? ?????? data-???????? (registry ? STAGE3-007+).
- `Capability` SPI ?? ??????? ?? `com.tmp.core`/`com.tmp.document` ????? ????, ??? ??? ???????????? `DocumentContribution` (???????????? ?????? ? ????? ??? `CapabilityDescriptor`, ??????? ??? ????????? ?? `DocumentContribution.processor(): com.tmp.document.api.DocumentProcessor`, ??? ???????????? ? ??????????? ???????).

### Next task

STAGE3-007

---

## `STAGE3-007` ? `Capability Registry (read-only catalog, uniqueness, immutable snapshots)`

**Date:** 2026-07-22
**Stage:** Stage 3 ? Capability Engine
**Status:** DONE

### Result

?????????? ?????????? (?? ? `.api`) thread-safe `CapabilityRegistry` ? ????? ?????? `com.tmp.capability.registry`, ????????? ?? `com.tmp.core.api.CapabilityRegistry` (Stage 1). ?????????? ???????? ???????????: `reserve(id)` ???????? claim'?? id (?????????? `ConcurrentHashMap.newKeySet().add()` ??? ?????????? `ReentrantLock` ??? ?????????? ????? ????? ????????? committed-????? ? claim'??), `release(id)` ??????????? ?????????? ??? rollback (retry-after-failure), `commit(CapabilityRegistration)` ???????????? ??????????? ? ??????? ??????????, `updateState(id, newState)` ???????? ???????? snapshot ????? (??? registry ?? ????????? ??????????? ???????? ? ??? STAGE3-008). `findById`/`findAll` ?????? ?? `ConcurrentHashMap` ??? ??????????; `findAll()` ?????????? ???????????????? ??????????????? ?? id `List.copyOf`-??????. ??????????????? (?? ?? committed) id ?? ????? ? `findById`/`findAll` ? ???????? ?????????? partial state. `CapabilityRegistration` ? immutable record-???????? ????? (descriptor + state + owning `Capability`), ? package-private `withState(...)` ??? ????????????? ?????? ????? registry.

### Files created

- `tmp-capability-engine/src/main/java/com/tmp/capability/registry/CapabilityRegistry.java`
- `tmp-capability-engine/src/main/java/com/tmp/capability/registry/CapabilityRegistration.java`
- `tmp-capability-engine/src/test/java/com/tmp/capability/registry/CapabilityRegistryTest.java`

### Files modified

- none.

### Tests added or changed

- `CapabilityRegistryTest`: reserve/commit/findById/findAll happy path (including that a bare reservation is invisible to reads); duplicate id rejected at `reserve`; duplicate id rejected at `commit`; release-after-reserve allows a subsequent reserve to succeed; `updateState` reflected in both `findById` and `findAll`; `updateState` on an unregistered id throws; `findAll()` snapshot is immutable (`UnsupportedOperationException` on mutation); `findAll()` is sorted deterministically by id; a two-thread concurrent test (200 capabilities, `CyclicBarrier`-gated, matching `DefaultPlatformCoreRegistrationTest` precedent) exercising concurrent `reserve`/`commit` against concurrent `findAll`/`findById` produces no `ConcurrentModificationException` and ends with a fully consistent registry.

### Verification

| Check | Result |
|---|---|
| `mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityRegistryTest` | PASSED |
| `mvn -q -pl :tmp-capability-engine verify` (full module test suite + checkstyle + spotbugs) | PASSED (after switching `CapabilityRegistration` from a `record` to an explicit immutable class with justified `@SuppressFBWarnings` on `EI_EXPOSE_REP`/`EI_EXPOSE_REP2`, since SpotBugs cannot statically infer that `CapabilityDescriptor` is immutable) |

### Architecture review

- `CapabilityRegistry`/`CapabilityRegistration` are intentionally internal (package `com.tmp.capability.registry`, not `.api`); no public contract changes.
- No dependency validation, discovery, or contribution-catalog logic added ? pure id/state/snapshot bookkeeping, as required.
- In-memory only, no persistence added.

### Next task

STAGE3-008

---

## `STAGE3-008` ? `Capability lifecycle state machine (allowed transitions)`

**Date:** 2026-07-22
**Stage:** Stage 3 ? Capability Engine
**Status:** DONE

### Result

?????????? ??????, stateless ??????????? ????? `CapabilityStateTransition` ? ????? ?????? `com.tmp.capability.lifecycle`, ? ???????????? ??????? `isAllowed(CapabilityLifecycleState from, CapabilityLifecycleState to)`, ??????????? ????????????? ??????? ?????????: `DISCOVERED->VALIDATED`, `VALIDATED->REGISTERED`, `REGISTERED->INITIALIZED`, `INITIALIZED->ACTIVE`, `ACTIVE->STOPPED`, `STOPPED->INITIALIZED` (restart), `STOPPED->DEACTIVATED`, ? `FAILED` ???????? ?? `DISCOVERED|VALIDATED|REGISTERED|INITIALIZED|ACTIVE`. `DEACTIVATED` ? `FAILED` ? ???????????? ????????? ??? ????????? ????????? (??????????????????? ??????????? scope, ? ?? ????????). ??????? ??????????? ????? `EnumMap<CapabilityLifecycleState, Set<CapabilityLifecycleState>>`, ??????????? ???? ??? ?????????? ? ????????? ? ???????????? `Map.copyOf`. ??????? orchestration-?????? ??? I/O ? ?????? ???????.

### Files created

- `tmp-capability-engine/src/main/java/com/tmp/capability/lifecycle/CapabilityStateTransition.java`
- `tmp-capability-engine/src/test/java/com/tmp/capability/lifecycle/CapabilityStateTransitionTest.java`

### Files modified

- none.

### Tests added or changed

- `CapabilityStateTransitionTest`: ????????????????? ????, ????????????? ??? 12 ??????????? ????????? (?????? ??????? `true`); ????????????????? ???? ? 32 ????????????????? ???????????? ??????????, ??????? skip-ahead (`DISCOVERED -> ACTIVE`), reverse (`ACTIVE -> DISCOVERED`), self-transitions ??? ??????? ?????????, ? ?????? ????? terminal-state escapes ?? `DEACTIVATED`/`FAILED`; ????????? exhaustive-????, ??? ?? `DEACTIVATED`/`FAILED` ?? ???????? ??????? ?? ? ???? ?? 8 ?????????; `null` `from`/`to` ????????? (`NullPointerException`).

### Verification

| Check | Result |
|---|---|
| `mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityStateTransitionTest` | PASSED |
| `mvn -q -pl :tmp-capability-engine verify` (full module test suite + checkstyle + spotbugs) | PASSED |

### Architecture review

- ??????????, ?? ????????? ???????? (`com.tmp.capability.lifecycle`, ?? `.api`); ?????? ?????????? ?? ????????.
- ??????? lifecycle orchestration (initialize/activate/deactivate execution) ? ??? STAGE3-013; ???????? I/O.
- `ACTIVE -> DEACTIVATED` ???????? ?? ???????? ? ??????????? ??????? ????????? ????? `STOPPED`, ??? ? ???????????.

### Next task

STAGE3-009

---

## `STAGE3-009` ? `Discovery of Capability beans (Spring composition, deterministic ordering)`

**Date:** 2026-07-22
**Stage:** Stage 3 ? Capability Engine
**Status:** DONE

### Result

?????????? framework-agnostic `CapabilityDiscovery` ? ?????? `com.tmp.capability.discovery`: ??????????? ????????? `List<Capability>` (Spring/Java composition, ??? classloading/hot-deployment/plugin marketplace/network discovery), `discover()` ?????????? ??????, ??????????????? ???????????????? ?? `CapabilityId`, ? ????????? ????????????? id ????? `IllegalStateException` ? ??????? ????? ??????? Capability. ????????? ?????? `discover()` ???? ?????????? ?????????. ????? ?? ????? Spring-????????? ? ?? ????????? I/O.

### Files created

- `tmp-capability-engine/src/main/java/com/tmp/capability/discovery/CapabilityDiscovery.java`
- `tmp-capability-engine/src/test/java/com/tmp/capability/discovery/CapabilityDiscoveryTest.java`

### Files modified

- none.

### Tests added or changed

- `CapabilityDiscoveryTest`: zero ? empty; one ? singleton; multiple with two different input orders ? same sorted output; duplicate id ? `IllegalStateException` naming both classes; repeated `discover()` calls return equal deterministic results.

### Verification

| Check | Result |
|---|---|
| `mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityDiscoveryTest` | PASSED |
| `mvn -q -pl :tmp-capability-engine verify` | PASSED |

### Architecture review

- No ClassLoader, ServiceLoader, package scanning, jar scanning, or networking.
- Internal component only; consumed later by the facade (STAGE3-014).

### Next task

STAGE3-010

---

## `STAGE3-010` ? `Dependency graph validation (missing/self/duplicate/version/cycles) and topological order`

**Date:** 2026-07-22
**Stage:** Stage 3 ? Capability Engine
**Status:** DONE

### Result

?????????? stateless `DependencyGraphValidator` ? ?????? `com.tmp.capability.validation`: `validate(List<Capability>)` ????????? missing/self/duplicate/incompatible-version ??????????? (????? `DependencyValidationException` ? ??????????????? `DependencyValidationReason`) ? ?????? ????????????????? topological order (dependencies before dependents; ties broken by `CapabilityId` natural order via `TreeSet`). ????? (direct ? indirect) ????????????? ?? ??????????? in-degree ????? Kahn's algorithm. `reverse(List<Capability>)` ?????????? ?????? reverse ??? shutdown order. ??????? ???????????? ?????? ?? ?????????? ?????????? ????????????? ?????????? ? Javadoc (`DependencyDescriptor` ????????? ?????? ?? `CapabilityId`, ?? ?? concrete class).

### Files created

- `tmp-capability-engine/src/main/java/com/tmp/capability/validation/DependencyGraphValidator.java`
- `tmp-capability-engine/src/test/java/com/tmp/capability/validation/DependencyGraphValidatorTest.java`

### Files modified

- none.

### Tests added or changed

- `DependencyGraphValidatorTest`: linear + diamond valid graphs; missing/self/duplicate/incompatible-version; direct + indirect cycle; deterministic order across repeated runs and input-order independence; `reverse` produces exact reverse of forward order. Duplicate-dependency case uses a package-private reflection bypass of `CapabilityDescriptor.Builder` (documented) because the public builder already rejects duplicates (STAGE3-006) ? validator re-checks defensively against the discovered graph.

### Verification

| Check | Result |
|---|---|
| `mvn -q -pl :tmp-capability-engine test -Dtest=DependencyGraphValidatorTest` | PASSED |
| `mvn -q -pl :tmp-capability-engine verify` (full module + checkstyle + spotbugs) | PASSED |

### Architecture review

- No registry mutation, no contribution registration, pure graph algorithm.
- Internal validator only.

### Next task

STAGE3-011

---

## `STAGE3-011` ? `Internal contribution catalogs (permission, command, view, navigation, settings, event descriptor)`

**Date:** 2026-07-22
**Stage:** Stage 3 ? Capability Engine
**Status:** DONE

### Result

?????????? generic thread-safe `ContributionCatalog<T>` (ConcurrentHashMap + ReentrantLock; `add` ????????? duplicate id across all owners; `removeAllForOwner` ??? rollback/deactivation; `activeEntries` immutable snapshot; `ownerOf` ??? owner tracking) ? ??????? `CapabilityContributionCatalogs` ?? ????? ????????? (permissions, commands, views, navigation, settings, events). `registerInternalContributions(CapabilityDescriptor)` ???????????? ??? contributions ????????? ? ??? ????? ?????? ?????????? ??? ????? ????????? ????? `removeAllForOwner` ?? rethrow ? partial state ?? ????????. Document/public-service contributions ????????? ??????????? (??????? ??????????? ? STAGE3-012).

### Files created

- `tmp-capability-engine/src/main/java/com/tmp/capability/contribution/ContributionCatalog.java`
- `tmp-capability-engine/src/main/java/com/tmp/capability/contribution/CapabilityContributionCatalogs.java`
- `tmp-capability-engine/src/test/java/com/tmp/capability/contribution/ContributionCatalogTest.java`
- `tmp-capability-engine/src/test/java/com/tmp/capability/contribution/CapabilityContributionCatalogsTest.java`

### Files modified

- none.

### Tests added or changed

- `ContributionCatalogTest`: add/retrieve; duplicate id across owners rejected; owner tracking; removeAllForOwner removes only target owner; concurrent add/read without ConcurrentModificationException.
- `CapabilityContributionCatalogsTest`: aggregate registration across all six catalogs; bulk rollback; conflict mid-registration rolls back all catalogs for the failing owner.

### Verification

| Check | Result |
|---|---|
| `mvn -q -pl :tmp-capability-engine test -Dtest=ContributionCatalogTest,CapabilityContributionCatalogsTest` | PASSED |
| `mvn -q -pl :tmp-capability-engine verify` | PASSED (after justified `@SuppressFBWarnings("EI_EXPOSE_REP")` on catalog accessors) |

### Architecture review

- No Document Engine / Platform Core calls; no authorization logic.
- Internal only; read-only exposure via facade comes later (STAGE3-014).

### Next task

STAGE3-012

---

## `STAGE3-012` ? `Atomic registration orchestrator (Document Engine + Platform Core external contributions with rollback)`

**Date:** 2026-07-22
**Stage:** Stage 3 ? Capability Engine
**Status:** DONE

### Result

?????????? `CapabilityRegistrationService` ? ???????????? ????? ????????? ??????????? Capability ? ?????????? `ReentrantLock` ? ????????????? ???????? (design decisions ?6): reserve ? internal catalogs ? Platform Core `capabilityRegistry` ? Document Engine `registerProcessor` (? pre-check `registeredTypes`) ? Platform Core `ServiceRegistry` ? commit ??? `REGISTERED`. Event contributions ? ?????? cataloging (???????? ??????? ???? Capability). ??? ?????? unwind CE-owned state (catalogs + reservation) ? ??????????? original cause ? suppressed compensation failures ????? `CapabilityRegistrationException`. Known residual limitation (??? ??????????? ??? ???????? ServiceRegistry/Document Engine ???????) ???????????????? ? Javadoc.

### Files created

- `tmp-capability-engine/src/main/java/com/tmp/capability/registration/CapabilityRegistrationService.java`
- `tmp-capability-engine/src/main/java/com/tmp/capability/registration/CapabilityRegistrationException.java`
- `tmp-capability-engine/src/test/java/com/tmp/capability/registration/CapabilityRegistrationServiceTest.java`

### Files modified

- none.

### Tests added or changed

- `CapabilityRegistrationServiceTest`: happy path all contribution types; catalog conflict rollback + retry; document pre-check conflict rollback (Document Engine not mutated); duplicate processor rejection; service failure fixture rolls back CE-owned state while documenting residual external mutation; retry after corrected failure; concurrent same-id (exactly one winner); original exception preserved.

### Verification

| Check | Result |
|---|---|
| `mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityRegistrationServiceTest` | PASSED |
| `mvn -q -pl :tmp-capability-engine verify` | PASSED |

### Architecture review

- No modifications to `com.tmp.core.api.*` or `com.tmp.document.api.*`; public APIs only.
- No reflection/internal access; original failure cause never swallowed.

### Next task

STAGE3-013

---

## `STAGE3-013` ? `Lifecycle manager: initialization order, activation/deactivation, dependents check, reverse shutdown`

**Date:** 2026-07-22
**Stage:** Stage 3 ? Capability Engine
**Status:** DONE

### Result

?????????? `CapabilityLifecycleManager`: `initializeAll()` ? topological order (hook ????? transition; failure isolation ? FAILED + transitive dependents FAILED ? chained cause; ??????????? ????????); `activateAll()` ?????? ??? INITIALIZED, ????????? ????????? ????????? ???? ???? ACTIVE; `deactivate(id)` ????????? active dependents (??? cascade), ACTIVE?STOPPED?DEACTIVATED, `removeAllForOwner` ?? catalogs; `stopAll()` ? reverse topological order. ??? transitions ????? `CapabilityStateTransition.isAllowed`.

### Files created

- `tmp-capability-engine/src/main/java/com/tmp/capability/lifecycle/CapabilityLifecycleManager.java`
- `tmp-capability-engine/src/test/java/com/tmp/capability/lifecycle/CapabilityLifecycleManagerTest.java`

### Files modified

- none.

### Tests added or changed

- `CapabilityLifecycleManagerTest`: full init/activate chain order; invalid deactivate from REGISTERED; repeated activation rejected; stopAll reverse order (3-capability chain); normal deactivation removes catalogs without cascade; deactivation with active dependents rejected; failed init/activate isolate failed + dependents while independent remains ACTIVE; dependency-failed never reaches ACTIVE.

### Verification

| Check | Result |
|---|---|
| `mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityLifecycleManagerTest` | PASSED |
| `mvn -q -pl :tmp-capability-engine verify` | PASSED |

### Architecture review

- No cascading deactivation; no business data deletion.
- Internal only; facade exposure in STAGE3-014.

### Next task

STAGE3-014

---

## `STAGE3-014` ? `CapabilityEngine public facade and status snapshot`

**Date:** 2026-07-22
**Stage:** Stage 3 ? Capability Engine
**Status:** DONE

### Result

?????????? ????????? API `CapabilityEngine` + `CapabilityEngineStatus` ? `DefaultCapabilityEngine`: `discoverAndRegisterAll()` = discover ? DependencyGraphValidator ? register each ? initializeAll; `activateAll`/`deactivate`/`stopAll` ?????????? lifecycle manager; workplace queries ????????? contributions ?????? ?????????? ? ????????? `ACTIVE`; `status()` ??????? discovered/registered/active/failed. ????????? ?? ??????????? internal types.

### Files created

- `tmp-capability-engine/src/main/java/com/tmp/capability/api/CapabilityEngine.java`
- `tmp-capability-engine/src/main/java/com/tmp/capability/api/CapabilityEngineStatus.java`
- `tmp-capability-engine/src/main/java/com/tmp/capability/DefaultCapabilityEngine.java`
- `tmp-capability-engine/src/test/java/com/tmp/capability/DefaultCapabilityEngineTest.java`

### Files modified

- none.

### Tests added or changed

- `DefaultCapabilityEngineTest`: e2e discover?register?init?activate ? dependency graph (2 capabilities); active-only queries ????? deactivate; status counts ?? ?????? ????? lifecycle.

### Verification

| Check | Result |
|---|---|
| `mvn -q -pl :tmp-capability-engine test -Dtest=DefaultCapabilityEngineTest` | PASSED |
| `mvn -q -pl :tmp-capability-engine verify` | PASSED |

### Architecture review

- No access-decision logic; only `.api` types in facade signatures.
- New public types only; Stage 1/2 contracts unchanged.

### Next task

STAGE3-015

---

## `STAGE3-015` ? `Spring Boot auto-configuration and Platform Core component registration`

**Date:** 2026-07-22
**Stage:** Stage 3 ? Capability Engine
**Status:** DONE

### Result

??????????? `CapabilityEngineAutoConfiguration` (wiring ???? internal collaborators + ???? `CapabilityEngine` bean), `CapabilityEnginePlatformComponent` (??????? ? `PlatformComponent` ? `ComponentType.SERVICE`, id `"capability-engine"`; initialize?discoverAndRegisterAll, start?activateAll, stop?stopAll), inner `CapabilityEnginePlatformRegistrar` ? `@PostConstruct` (??????? Document Engine), ? `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`. ?????????? registry bean ???????????? ? `capabilityEngineRegistry`, ????? ?? ????????????? ? Platform Core `capabilityRegistry`.

### Files created

- `tmp-capability-engine/src/main/java/com/tmp/capability/CapabilityEngineAutoConfiguration.java`
- `tmp-capability-engine/src/main/java/com/tmp/capability/CapabilityEnginePlatformComponent.java`
- `tmp-capability-engine/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`
- `tmp-capability-engine/src/test/java/com/tmp/capability/CapabilityEngineAutoConfigurationTest.java`

### Files modified

- none.

### Tests added or changed

- `CapabilityEngineAutoConfigurationTest`: slice context (PlatformCore + CapabilityEngine auto-config + stub DocumentEngine + test Capability); exactly one CapabilityEngine bean; component registered in PlatformCore after startup; lifecycle delegation verified via ApplicationReadyEvent initialize/activate and explicit stop.

### Verification

| Check | Result |
|---|---|
| `mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityEngineAutoConfigurationTest` | PASSED |
| `mvn -q -pl :tmp-capability-engine verify` | PASSED |

### Architecture review

- Exactly one CapabilityEngine PlatformComponent registration; no dependency on tmp-ui-shell or tmp-bootstrap-app.
- `ComponentType.SERVICE` documented in Javadoc (not CAPABILITY).

### Next task

STAGE3-017

---

## `STAGE3-016` ? `Sample technical Capability (end-to-end fixture, no business logic)`

**Date:** 2026-07-22
**Stage:** Stage 3 ? Capability Engine
**Status:** DONE

### Result

??????????? sample technical capabilities (`SampleTechnicalCapability`, `SampleDependentTechnicalCapability`) ? ?????? ??????? contribution types (permission, command, view, navigation, setting, event, document, public service), trivial `SampleTechnicalDocumentProcessor` ? `SampleTechnicalService`, probe `SampleLifecycleProbe` ??? ??????? activation ? service resolution. ?????????????? ???? ????????? ?????? Spring-???????? (Database + Platform Core + Document Engine + Capability Engine) ?? H2 ? ????????? discover?register?init?activate, dependency order, ServiceRegistry lookup, document creation ? deactivation ? active dependents.

### Files created

- `tmp-capability-engine/src/main/java/com/tmp/capability/sample/SampleTechnicalCapability.java`
- `tmp-capability-engine/src/main/java/com/tmp/capability/sample/SampleDependentTechnicalCapability.java`
- `tmp-capability-engine/src/main/java/com/tmp/capability/sample/SampleTechnicalDocumentProcessor.java`
- `tmp-capability-engine/src/main/java/com/tmp/capability/sample/SampleTechnicalService.java`
- `tmp-capability-engine/src/main/java/com/tmp/capability/sample/SampleTechnicalServiceImpl.java`
- `tmp-capability-engine/src/main/java/com/tmp/capability/sample/SampleLifecycleProbe.java`
- `tmp-capability-engine/src/test/java/com/tmp/capability/sample/SampleTechnicalCapabilityIntegrationTest.java`

### Files modified

- `tmp-capability-engine/pom.xml` (test-scoped `h2` dependency for integration test datasource)

### Tests added or changed

- `SampleTechnicalCapabilityIntegrationTest`: full e2e for both sample capabilities; activation order; ServiceRegistry resolution; DocumentEngine.createDocument; deactivation rejected while dependent active, succeeds after dependent stopped first.

### Verification

| Check | Result |
|---|---|
| `mvn -q -pl :tmp-capability-engine test -Dtest=SampleTechnicalCapabilityIntegrationTest` | PASSED |
| `mvn -q -pl :tmp-capability-engine verify` | PASSED |

### Architecture review

- Sample capabilities are technical fixtures only; no business/domain naming.
- Dependent capability resolves public service exclusively via Platform Core ServiceRegistry (ADR-003).
- Sample beans registered via test `@Configuration` only; production bootstrap wiring deferred to STAGE3-017.

### Next task

STAGE3-017

---

## `STAGE3-017` ? `Bootstrap integration and minimal technical capability status UI`

**Date:** 2026-07-22
**Stage:** Stage 3 ? Capability Engine
**Status:** DONE

### Result

????????? `tmp-capability-engine` ? `tmp-bootstrap-app`: sample technical capabilities ???????????????? ??? Spring beans ? `BootstrapConfiguration`, `DesktopBootstrap` ???????? `CapabilityEngine` ? ????????? `formatCapabilityStatus()` ? ?????? status-?????? (discovered/active counts + id/state sample capabilities). UI shell ?? ????????? ? plain-string bridge ????????.

### Files created

- `tmp-bootstrap-app/src/test/java/com/tmp/bootstrap/CapabilityEngineBeanLookupTest.java`

### Files modified

- `tmp-bootstrap-app/pom.xml` (dependency `tmp-capability-engine`)
- `tmp-bootstrap-app/src/main/java/com/tmp/bootstrap/BootstrapConfiguration.java` (sample capability beans)
- `tmp-bootstrap-app/src/main/java/com/tmp/bootstrap/DesktopBootstrap.java` (`formatCapabilityStatus`, launch wiring)
- `tmp-bootstrap-app/src/test/java/com/tmp/bootstrap/DesktopBootstrapLookupSmokeTest.java` (capability lookup + formatting)
- `tmp-bootstrap-app/src/test/java/com/tmp/bootstrap/PlatformCoreIntegrationIT.java` (updated counts for capability-engine + sample capabilities)

### Tests added or changed

- `CapabilityEngineBeanLookupTest`: single bean lookup; `formatCapabilityStatus` includes counts and sample capability ACTIVE states.
- `PlatformCoreIntegrationIT`: capability/component/service counts adjusted for auto-registered sample capabilities and capability-engine component.

### Verification

| Check | Result |
|---|---|
| `mvn -q -pl :tmp-bootstrap-app test -Dtest=CapabilityEngineBeanLookupTest,SpringContextSmokeTest,DocumentEngineBeanLookupTest` | PASSED |
| `mvn -q -pl :tmp-bootstrap-app verify` | PASSED |

### Architecture review

- `tmp-ui-shell` unchanged; no Capability Engine types in UI layer.
- Bootstrap owns all engine API calls and string formatting (same pattern as Platform Core / Document Engine).

### Next task

STAGE3-019

---

## `STAGE3-018` ? `Stage 3 architecture tests`

**Date:** 2026-07-22
**Stage:** Stage 3 ? Capability Engine
**Status:** DONE

### Result

???????? `Stage3CapabilityEngineArchitectureTest` ? 8 ArchUnit-????????? ?????? Capability Engine (business-module isolation, public-API-only ??? core/document/capability, reverse dependencies, sample package). ??? ??????????? `externalModulesUseOnlyCapabilityPublicApi`: sample beans ?????????? ?? bootstrap ? `SampleTechnicalCapabilitiesAutoConfiguration` (conditional on `tmp.capability.sample.diagnostic`); bootstrap ?????????? ?????? `com.tmp.capability.api`; `CapabilityEngineAutoConfiguration` ????????? ?? name-based `@AutoConfigureAfter`.

### Files created

- `tmp-architecture-tests/src/test/java/com/tmp/architecture/Stage3CapabilityEngineArchitectureTest.java`
- `tmp-capability-engine/src/main/java/com/tmp/capability/sample/SampleTechnicalCapabilitiesAutoConfiguration.java`

### Files modified

- `tmp-architecture-tests/pom.xml` (dependency `tmp-capability-engine`)
- `tmp-capability-engine/src/main/java/com/tmp/capability/CapabilityEngineAutoConfiguration.java` (name-based AutoConfigureAfter)
- `tmp-capability-engine/src/main/resources/META-INF/spring/...AutoConfiguration.imports`
- `tmp-bootstrap-app/src/main/java/com/tmp/bootstrap/BootstrapConfiguration.java` (removed sample beans)
- `tmp-bootstrap-app/src/main/java/com/tmp/bootstrap/DesktopBootstrap.java` (dynamic registeredCapabilities listing)
- `tmp-bootstrap-app/src/main/resources/application.yml`, `application-test.yml` (`tmp.capability.sample.diagnostic: true`)

### Tests added or changed

- `Stage3CapabilityEngineArchitectureTest`: 8 module-boundary rules.

### Verification

| Check | Result |
|---|---|
| `mvn -q -pl :tmp-architecture-tests test -Dtest=Stage3CapabilityEngineArchitectureTest,Stage0ArchitectureBaselineTest,Stage1PlatformCoreArchitectureTest,Stage2DocumentEngineArchitectureTest` | PASSED |
| `mvn -q -pl :tmp-architecture-tests verify` | PASSED |

### Architecture review

- No Stage 0/1/2 rules modified.
- Bootstrap no longer depends on `com.tmp.capability.sample..`; only public API.

### Next task

STAGE3-021

---

## `STAGE3-019` ? PostgreSQL Testcontainers integration test for document contribution

**Date:** 2026-07-22
**Stage:** Stage 3 ? Capability Engine
**Status:** DONE

### Result

???????? `CapabilityEngineDocumentPostgresIntegrationIT` ? ????? ??????????: ??????????? document type ????? ?????? ???? Capability Engine ?? PostgreSQL, document lifecycle (create/post/query), rollback ??? duplicate document type. ?????????? ?????? Testcontainers: Spring Boot BOM (1.19.8) ?????????? parent `testcontainers.version` 1.21.4 ? ????????? ????? managed dependencies ? parent pom ??? ????????????? ? Docker Desktop API 1.55.

### Files created

- `tmp-capability-engine/src/test/java/com/tmp/capability/CapabilityEngineDocumentPostgresIntegrationIT.java`
- `tmp-capability-engine/src/test/resources/testcontainers.properties`

### Files modified

- `pom.xml` (parent: explicit Testcontainers 1.21.4 managed deps override Spring Boot BOM)
- `tmp-capability-engine/pom.xml` (surefire DOCKER_HOST + docker.host for Windows Docker Desktop)

### Tests added or changed

- `CapabilityEngineDocumentPostgresIntegrationIT`: 3 ordered PostgreSQL-backed scenarios.

### Verification

| Check | Result |
|---|---|
| `mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityEngineDocumentPostgresIntegrationIT` | PASSED |
| `mvn -q -pl :tmp-capability-engine verify` | PASSED |

### Architecture review

- Reuses `postgres:16-alpine` and Flyway migrations from existing document-engine IT pattern.
- No production API changes.

### Next task

STAGE3-020

---

## `STAGE3-020` ? Concurrency tests

**Date:** 2026-07-22
**Stage:** Stage 3 ? Capability Engine
**Status:** DONE

### Result

???????? `CapabilityLifecycleConcurrencyTest` ? ????? ?????????????????? concurrency-??????????: 8-???????? ??????????? ?????? capability id (????? ???? ??????????), 200-???????????? ????? activateAll vs deactivate ??? ?????? partial state, reader/writer snapshot safety ??? `registeredCapabilities()` ? `activeCommands()`.

### Files created

- `tmp-capability-engine/src/test/java/com/tmp/capability/lifecycle/CapabilityLifecycleConcurrencyTest.java`

### Tests added or changed

- `CapabilityLifecycleConcurrencyTest`: concurrent registration, activation/deactivation race, snapshot consistency.

### Verification

| Check | Result |
|---|---|
| `mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityLifecycleConcurrencyTest` | PASSED |
| `mvn -q -pl :tmp-capability-engine verify` | PASSED |

### Architecture review

- No production code changes; latch/barrier synchronization only (no sleep-based sync).

### Next task

? (stop before Stage 4)

---

## `STAGE3-021` ? Final Stage 3 verification gate

**Date:** 2026-07-22
**Stage:** Stage 3 ? Capability Engine
**Status:** DONE

### Result

????????? ????????? ??????????? ??????????? Stage 3: ?????? reactor `mvn clean verify`, package profile `mvn clean verify -Ppackage`, ?????? ?????? `dist/jpackage/TMP/TMP.exe` ? PostgreSQL (Docker `postgres:16-alpine`, `TMP_DB_*` env vars). Spring context, Flyway migrations ? DesktopBootstrap ???????? ??? ??????.

### Verification

| Check | Result |
|---|---|
| `mvn clean verify` (full reactor) | PASSED |
| `mvn clean verify -Ppackage` | PASSED |
| Manual `dist/jpackage/TMP/TMP.exe` + PostgreSQL | PASSED |

### Architecture review

- Stage 3 exit criteria satisfied; no Stage 4 work started.

### Next task

? (stop before Stage 4)

---

## `STAGE3-022` ? Stage 3 acceptance rework (BLK-014)

**Date:** 2026-07-22
**Stage:** Stage 3 ? Capability Engine
**Status:** DONE

### Result

????????? ??????????? ??????? acceptance review: reversible public API Stage 1?2, ????????? ??????????? ? compensation handles, ?????????? ??????????? ? lifecycle failure handling, ???????????? event subscriptions.

### Verification

| Check | Result |
|---|---|
| `mvn -q test -pl :tmp-capability-engine` | PASSED |
| SpotBugs lock-path fix | PASSED |

### Next task

STAGE3-023

---

## `STAGE3-023` ? Re-verification gate after acceptance rework

**Date:** 2026-07-22
**Stage:** Stage 3 ? Capability Engine
**Status:** DONE

### Result

`mvn clean verify`, `mvn clean verify -Ppackage`, manual `TMP.exe` ? PostgreSQL ? ??? PASSED.

### Verification

| Check | Result |
|---|---|
| `mvn clean verify` | PASSED |
| `mvn clean verify -Ppackage` | PASSED |
| Manual `TMP.exe` | PASSED |

### Next task

? (stop before Stage 4)



---

## `STAGE3-024` - Lifecycle contribution cleanup (BLK-015)

**Date:** 2026-07-23
**Stage:** Stage 3 - Capability Engine
**Status:** DONE

### Result

Unified `cleanupContributions` / `cleanupFailedCapability` for initialize/activation/stop/deactivation failures. `DEACTIVATED` only after successful full cleanup. `unsubscribeAll` aggregates failures. Original lifecycle exceptions are preserved; cleanup failures are suppressed.

### Verification

| Check | Result |
|---|---|
| Lifecycle cleanup acceptance tests | PASSED |
| PostgreSQL IT (init failure cleanup) | PASSED |

### Next task

STAGE3-025

---

## `STAGE3-025` - Re-verification gate after BLK-015

**Date:** 2026-07-23
**Stage:** Stage 3 - Capability Engine
**Status:** DONE

### Result

`mvn clean verify`, `mvn clean verify -Ppackage`, manual `TMP.exe` with PostgreSQL - all PASSED.

### Verification

| Check | Result |
|---|---|
| `mvn clean verify` | PASSED |
| `mvn clean verify -Ppackage` | PASSED |
| Manual `TMP.exe` | PASSED |

### Next task

- (stop before Stage 4)

---

## `STAGE4-000` - Stage 4 Start Gate and decomposition (planning only)

**Date:** 2026-07-23
**Stage:** Stage 4 - Security
**Status:** DONE (planning); implementation of `STAGE4-001` not started, per explicit user instruction to stop after planning

### Result

Start Gate checks performed by reading only file contents (no Git commands used, per absolute Git prohibition): confirmed Stage 0-3 DONE 100%, last completed task `STAGE3-025`, all Stage 0-3 blockers RESOLVED, Stage 4 was `PLANNED 0%`, Java 21 (`.tools/jdk-21.0.11+10`) and portable Maven (`.tools/apache-maven-3.9.9`) available, Docker available (`DOCKER_HOST=npipe:////./pipe/docker_engine`). Ran the mandatory baseline `mvn clean verify` for the full reactor (log: `stage4-000-baseline-verify.log`, gitignored) ? BUILD SUCCESS, including PostgreSQL Testcontainers integration tests (`FlywayPostgresIntegrationIT`, `DocumentEnginePostgresIntegrationIT`, `CapabilityEngineDocumentPostgresIntegrationIT`). No regression found; Stage 4 was safe to start.

Read the mandatory source set for Stage 4 planning: `Security-Specification.md` (full), relevant `Database-Specification.md` sections (schema-per-module, identifiers, technical fields, optimistic locking, transactions, Flyway, naming, module boundaries, JPA/persistence, audit, appendices), relevant `TMP-Architecture-Decisions.md` ADRs (ADR-001..003, ADR-019..022 ? none are Security-specific; no Security/audit/transaction-specific ADR exists), relevant `UI-UX-Specification.md` sections (main window, navigation, screens, FXML, Controller, ViewModel, messages, mandatory technical screens), `Capability-Engine-Specification.md`'s public API in full (`com.tmp.capability.api.*` ? `Capability`, `CapabilityEngine`, `CapabilityDescriptor`, `PermissionDescriptor`, `CommandDescriptor`, `NavigationContribution`, `ViewDescriptor`, `PublicServiceContribution`, `DocumentContribution`, `EventContribution`, `SettingsContribution`, `CapabilityId`, `CapabilityVersion`, `CapabilityLifecycleState`, `CapabilityRuntimeAccess`), `Platform-Core` public API in full (`com.tmp.core.api.*` ? `PlatformCore`, `ServiceRegistry`, `PlatformComponent`, `PlatformComponentMetadata`, `LifecycleManager`), plus the current (pre-Stage-4) state of `tmp-ui-shell` (`JavaFxShellApplication`/`JavaFxShellLauncher`/`EmptyMainShell`), `tmp-bootstrap-app` (`DesktopBootstrap`/`BootstrapConfiguration`/`TmpBootstrapApplication`), `tmp-infra-db` (Flyway/datasource wiring), and the existing Flyway migration numbering across `tmp-infra-db`/`tmp-document-engine` (highest existing version `V3`; `tmp-capability-engine` has no persistence) to determine the next free migration version (`V4`) for `tmp-security`. Did not load full internal implementations of Platform Core, Document Engine, or Capability Engine beyond what was needed to confirm lifecycle-ordering and discovery mechanics (`DefaultLifecycleManager.startAll()` ordering, `CapabilityEngineAutoConfiguration`'s `List<Capability>` discovery wiring) cited in the Design decisions.

Produced the full Stage 4 decomposition directly in `WORK-QUEUE.md`: a "Design decisions fixed for this Stage" preamble (14 points covering module/package layout, persistence technology choice matching Stage 2 precedent, Flyway version numbering, `PermissionId` format resolution, Capability Engine integration pattern, startup ordering proof, UI-screen module placement decision and navigation-permission-gating convention, `JavaFxShellLauncher` static hand-off extension, bootstrap config convention, BCrypt technology choice, case-insensitive login uniqueness mechanism, audit-ownership justification, and explicit confirmation that all Stage 4 ?4.18 exclusions remain absent) followed by 40 fully-specified tasks (`STAGE4-001`..`STAGE4-040`) covering: Domain value objects and aggregates (`STAGE4-002`..`009`); Flyway migration and JDBC persistence (`STAGE4-010`..`014`); BCrypt hashing (`STAGE4-015`); Capability integration and permission synchronization (`STAGE4-016`..`017`); bootstrap administrator (`STAGE4-018`..`019`); session/authentication/authorization (`STAGE4-020`..`022`); user/role/permission/audit Application Services (`STAGE4-023`..`027`); the public `com.tmp.security.api` facade (`STAGE4-028`); Spring auto-configuration and startup wiring (`STAGE4-029`); an end-to-end PostgreSQL IT (`STAGE4-030`); `tmp-ui-shell` Navigation Service foundation and all five mandatory screens plus bootstrap integration (`STAGE4-031`..`038`); Stage 4 architecture tests (`STAGE4-039`); and the Final Stage 4 verification gate (`STAGE4-040`). No blocker was raised ? every design ambiguity encountered (persistence technology, `PermissionId` format vs. the spec's informal examples, UI-screen module placement, navigation-permission-gating mechanism, and audit ownership vs. the Database Specification's non-binding recommendation) was resolvable from existing approved documents/precedent and is recorded as a documented design decision rather than a blocker, per governance ?5 ("??????? ??????????? ???????, ?????????? ????????? ?? ????????????, ???????? ??????????????").

Updated `STATUS.md` (Stage 4 ? IN_PROGRESS 0%, Current Task ? `STAGE4-001` READY) per the user's explicit final instruction: stopped immediately after planning and filling in the work plan, before starting `STAGE4-001` implementation.

### Verification

| Check | Result |
|---|---|
| Start Gate file-content checks (STATUS/WORK-QUEUE/BLOCKERS/STAGE-4-SECURITY.md/root `pom.xml`/existing modules/Stage 0-3 sources) | PASSED |
| `mvn clean verify` (full reactor, Stage 4 baseline) | PASSED (BUILD SUCCESS, incl. PostgreSQL Testcontainers ITs) |
| Stage 4 decomposition completeness against governance required task fields | PASSED (all 40 tasks include Goal/Required documents/Code context/Allowed scope/Forbidden/Implementation requirements/Public contracts/Acceptance criteria/Required tests/Verification commands/Documentation updates/Expected result) |

### Next task

STAGE4-001 (not started ? awaiting next user instruction to resume autonomous execution)

---

## `STAGE4-001`..`STAGE4-018` - Domain, persistence, Capability, bootstrap (autonomous batch)

**Date:** 2026-07-23
**Stage:** Stage 4 - Security
**Status:** DONE through STAGE4-018 (implementation); STAGE4-019+ pending

### Result

Created Maven module `tmp-security` (reactor + dependencyManagement). Implemented public identity VOs; domain aggregates/ports (User, Role, PermissionDefinition, assignments, overrides, EffectivePermissionCalculator, SecurityAuditEvent); Flyway `V4__security_schema.sql`; JDBC adapters; BCrypt hasher; Security Administration Capability (12 permissions); PermissionSynchronizationApplicationService; BootstrapAdministratorApplicationService + `TMP_SECURITY_*` properties. JDBC repository tests use PostgreSQL Testcontainers (H2 cannot apply `lower(login)` unique index).

### Next task

STAGE4-019 / session / authentication / authorization / UI / final gate

---

## `STAGE4-024`..`STAGE4-032` - Password/roles/API/wiring/E2E/UI login (autonomous)

**Date:** 2026-07-23
**Stage:** Stage 4 - Security
**Status:** DONE through STAGE4-032

### Result

Completed password/role/permission/audit application services; public `com.tmp.security.api` facades + credential-leak reflection test; `SecurityAutoConfiguration` / `SecurityPlatformComponent` (non-final `@Transactional` services for CGLIB; `Clock` `@ConditionalOnMissingBean`); `SecurityEndToEndPostgresIntegrationIT` (bootstrap>permissions, mutation+audit rollback via controllable audit repo, inactive-capability denial); `tmp-ui-shell` Navigation Service + Login Screen/FXML/ViewModel; `UiShellEntryPoint` hand-off; bootstrap tests moved from H2 to PostgreSQL Testcontainers (V4 `lower(login)` index).

### Next task

STAGE4-033 (Main Window permission-filtered navigation)

---

## `STAGE4-033`..`STAGE4-039` - Main Window, admin screens, bootstrap finalization, architecture (autonomous)

**Date:** 2026-07-23
**Stage:** Stage 4 - Security
**Status:** DONE through STAGE4-039

### Result

Completed Main Window (permission-filtered nav), Access Denied + `SecuredOperationDemo` bypass-prevention proof, User/Role/Audit admin screens (ViewModels + FX controller tests), login-gated bootstrap (`UiShellEntryPoint` only; logout/stop clear session). Moved UI Spring wiring to `com.tmp.bootstrap.UiShellAutoConfiguration` and introduced `ShellNavigationCatalogue` so `com.tmp.ui..` stays free of Spring/Capability (Stage 0/3 rules). Promoted `SecurityPermissions` and `RoleInUseException` to `com.tmp.security.api`. Added `Stage4SecurityArchitectureTest` (ArchUnit + pom scan).

### Next task

STAGE4-040 (final Stage 4 gate)

---

## `STAGE4-041`?`STAGE4-048` ? BLK-016 corrective (autonomous)

**Date:** 2026-07-23  
**Stage:** Stage 4 ? Security  
**Status:** DONE

### Result

Closed Stage 4 acceptance defects (BLK-016):

- Auth audit/session separation + dummy BCrypt timing mitigation + PostgreSQL auth IT.
- Atomic bootstrap via `pg_advisory_xact_lock`, unique `lower(roles.name)`, concurrent bootstrap IT.
- Removed bootstrap secret defaults from `application-dev.yml`.
- Flyway `V5__permission_ownership_and_role_name_unique.sql`; permission ownership sync.
- Deleted-user authorization + session clear; restart-safe document contribution registration.
- VERIFICATION-LOG Latest result + STAGE4-019..023 honest batch note.

### Next task

STAGE4-040 formal Stage 4 close (Stage 5 not started).

---

## `STAGE4-049`?`STAGE4-052` ? BLK-017 residual corrective (implementation)

**Date:** 2026-07-23
**Stage:** Stage 4 ? Security
**Status:** DONE

### Result

Closed residual Stage 4 acceptance defects (BLK-017 implementation):

- `PermissionDefinition.claimLegacyOwnership` + sync legacy claim; V4?V5 PostgreSQL upgrade IT preserves role permissions/overrides; post-claim ownership conflicts still rejected.
- `logout` closes session in `finally` even when logout audit fails; unit + PostgreSQL IT with controllable audit.
- `login` closes prior session before credential attempt; failed login leaves no session; switch-user opens only new session.
- `UserStatus` re-checked before session open; deterministic login-vs-delete race IT denies usable session for DELETED user.

### Files created

- `tmp-security/src/test/java/com/tmp/security/PermissionOwnershipUpgradePostgresIntegrationIT.java`
- `tmp-security/src/test/java/com/tmp/security/LoginDeleteRacePostgresIntegrationIT.java`
- `tmp-security/src/test/java/com/tmp/security/support/ControllableUserRepository.java`

### Files modified

- `PermissionDefinition.java`, `PermissionSynchronizationApplicationService.java`, `AuthenticationApplicationService.java`
- matching unit/IT tests; control docs (STATUS, WORK-QUEUE, BLOCKERS, IMPLEMENTATION-LOG, VERIFICATION-LOG)

### Tests added or changed

- Domain/unit: claimLegacyOwnership, legacy sync claim, logout audit-failure, prior-session login failures, deleted-after-credential-check.
- PostgreSQL: upgrade ownership IT; auth logout/prior-session ITs; login/delete race IT.

### Verification

Focused module tests PASSED prior to STAGE4-053 full reactor gate.

### Next task

STAGE4-053 automated verification; then STAGE4-040 after user GUI confirmation.

---

## `STAGE4-053` ? Automated verification after BLK-017 fixes

**Date:** 2026-07-23
**Stage:** Stage 4 ? Security
**Status:** DONE

### Result

Automated gate after BLK-017 residual fixes:

- `mvn clean verify` ? PASSED
- `mvn clean verify -Ppackage` ? PASSED
- Detached `dist/jpackage/TMP/TMP.exe` against PostgreSQL prepared at Flyway V4 with seeded V4 permission definition ? app stayed alive; Flyway applied V5; `security.users.view.owner_capability_id = security-administration`

Stage 4 not closed; Stage 5 not started; STAGE4-040 awaits user packaged GUI confirmation.

### Next task

STAGE4-040 final Stage 4 gate (user GUI smoke).

---

## `STAGE4-054` ? Final Stage 4 close after manual packaged GUI confirmation

**Date:** 2026-07-24  
**Stage:** Stage 4 ? Security  
**Status:** DONE

### Result

User confirmed manual packaged GUI smoke for `dist/jpackage/TMP/TMP.exe` against Docker PostgreSQL (`tmp-stage4-pg` / DB `tmp_gui_stage4` / user `tmp`). Full checklist PASSED (clean DB start, login/wrong-password/neutral message, main window, Users/Roles/Audit screens, logout/relogin, restart without bootstrap env, single admin + Security Administrator, no secrets in logs, clean process exit).

Closed final Stage 4 verification gate and STAGE4-040. Registered non-blocking `BACKLOG-001` (Security Audit pagination text encoding) ? not fixed in this close. Stage 5 not started. No production-code changes. No Git operations.

### Files modified

- `docs/development-control/STATUS.md`
- `docs/development-control/WORK-QUEUE.md`
- `docs/development-control/IMPLEMENTATION-LOG.md`
- `docs/development-control/VERIFICATION-LOG.md`
- `docs/development-control/BLOCKERS.md`

### Verification

User-confirmed manual packaged GUI checklist PASSED; prior STAGE4-053 automated gate retained as evidence.

### Next task

None (Stage 4 COMPLETE). Stop before Stage 5. Optional later: `BACKLOG-001`.

---

## `STAGE5-000` ? Stage 5 Start Gate and Specification Reconciliation

**Date:** 2026-07-24  
**Stage:** Stage 5 ? Order Management  
**Status:** DONE (documentation & planning only)

### Nature of task

???????????????? ? ????????????? ??????. **Java-??? ?? ?????????.** ?? ??????????? ?????? `tmp-order-management`, ????????, ?????, FXML/CSS; root `pom.xml` ?? ?????????. Git-??????? ?? ???????????.

### Documents updated

- `docs/TMP/TMP_Initial_Documents/architecture/10-Order-Management/Order-Management-Specification.md` ? **v1.1**.
- `docs/development-control/stages/STAGE-5-ORDER-MANAGEMENT.md` ? ?????? Stage Manifest.
- `docs/development-control/CONTEXT-MAP.md` ? ?????? ?Stage 5 ? Order Management Context? + ?????? Stage 5.
- `docs/development-control/WORK-QUEUE.md` ? `STAGE5-000` (DONE) + ??????? `STAGE5-001..038`.
- `docs/development-control/STATUS.md`, `BLOCKERS.md`, `VERIFICATION-LOG.md` ????????????????.

### Architectural contradictions resolved (Etap A)

1. ???????? `Production Status` ?????? Order Item ? ???????; Production ??????? ???????????????? ?????????? (ADR-019; Production Spec ?4?5).
2. ???????? ????????????? ? ????????????????? ?????????? ????? ? ????????? ?? 4 ????? (?11/?12.2/?12.3 + Production).
3. ??????????? ????????? ???????? ? ???????? ?????????? (v1.0 ?13.1) ? ???????; ???????? ? ????????? ????????? (?5.12, ADR-019).
4. ?Production ???????? ???? Order Management? ? ?????????????????: Production ?????? ??????????? ????????? ?? `Order Item ID + Revision`, ?? ?????? Order Management (Production Invariant 1).
5. ???????????????? ??????? ? Public API ? ??????; Query DTO ???????? ?????? ?????? Order Management.
6. ?????? mutating-???????? ??? ??????? Public API ? ????????? ?? Query API ? ?????????? Application API (ADR-003/004).
7. ?????????? ??????-?????????? ? ?????? ??????? ?16.1 (9 ?????????? ? 9 ??????).
8. ?????????? transition matrices ? ????????? ??? Order/Item/Revision.
9. ???????? ??????????? ????? ??????????? ? ????????????? immutability (ADR-018).
10. ???????? ?????? Order Item/Revision ? ????????????? (?8/?9): ?????????? `Order Item ID`, `current` Revision.
11. ???????? ????? ??????????????????????????????????? ? ??????? ? ?16.1.
12. ?????? Order Management ?? ?????? ?????? Capability ? persistence scope ?19 ? ????? ???????? ?19.1.
13. ???? capability `order.read`/`order.item.revision.create` ??? 3-??????????? ??????? Security `PermissionId` ? ????????? ? ??????? ?18.1.
14. ??????? ?????? `IN_PROGRESS`/`COMPLETED` ??? ????????????? ???????? ? ????????? ?? Stage 5, ?????????? ? ??????? ?????????? Order?Production (?11.1, ?5.7 ??????).

### Queue formation

??????? `STAGE5-001..038` ???????????? **?????? ?????** ??????????? documentation gate. ?????? `STAGE5-001` ? `READY`; ????????? ? `PLANNED` ? ??????????? ?????????????. ?????????? `STAGE5-001` ?? ??????????.

### Next task

`STAGE5-001` ? Bootstrap `tmp-order-management` module and architecture boundaries (?? ??????? ????????????). Stage 6 ?? ??????????.

---

## `STAGE5-000-FIX` ? Stage 5 Documentation Gate Corrections

**Date:** 2026-07-24  
**Stage:** Stage 5 ? Order Management  
**Status:** COMPLETED (documentation & planning only)

### Nature of task

???????????????? ? ????????????? ??????. **Java-??? ?? ?????????.** ?? ??????????? ?????? `tmp-order-management`, ????????, ?????, FXML/CSS; root `pom.xml` ?? ?????????. Git-??????? ?? ???????????. ?????????? `STAGE5-001` ?? ??????????. ?? ????? ??????????? `STAGE5-001` ??? ????????? ? `PLANNED`, ?????? `STAGE5-000-FIX` ???? ???????????? `READY`; ????? ????????? gate `STAGE5-001` ????????? ? `READY`.

### Decisions taken (????????????????, ??????? ??? ???????? ????????)

- **Capability-owned payload:** ??????? ???????, ??? Document Engine ??????? lifecycle/metadata, ? Order Management ? ?????? ?????????????? payload, ????????? ?? `DocumentId`, versioned, ? optimistic locking (`PayloadRevision`) ? immutability ????? ??????????. Generic JSON ? Platform Core ?? ????????????.
- **Revision model:** ????????? ? ????????? `activeRevision` (immutable, ?????? ????????) ? `draftRevision` (? 1, ????????????? ?????????). ???????? ???????? `ORDER_ITEM_REVISION_UPDATE`; `ORDER_ITEM_UPDATE` ????????? ????????????? ??????.
- **Query API:** ?????????/???????? ? `searchOrders`, ?????? items/revisions, ????????? (default 50, max 100, zero-based), ?????????? ?????????? (`createdAt DESC, orderId DESC`), sort whitelist; ?????? ???????? ?????? active Revision.
- **Cancellation:** ?????????? ?????? ???????????? ???????? ? ? Stage 5 ????????? `APPROVED?CANCELLED`, `ACTIVE?CANCELLED` ? ????????? ??????? approved order; ?????????? ? future integration.
- **Document lifecycle policy:** ?????????? ? `onPost` (idempotent, load payload by `DocumentId`), `onUnpost` = NOT SUPPORTED, `onClose` = no business change, `onDelete` = draft only (payload removed); idempotency ????? processing record (`DocumentId + Operation`).
- **Constitution/ADR:** ???????? ? Constitution v1.2 ??????? 28 ? ADR-003/ADR-004: ????????? ? ??????-?????????; ?????? ? Public Query API; ??????????? ? Domain Events; Query API/Events ?? ??????? document-driven ?????????.

### Transaction boundary verification (?? ???????????? ????????? Document Engine)

???????? ??? ? ????? `tmp-document-engine`. `DefaultDocumentEngine` `@Transactional`; `DocumentProcessor.onPost(context)` ?????????? ?????? ?????????? ??????????; `DocumentId` ???????? ????? `context.document().id()` (`DocumentOperationContext` ? `DocumentMetadata.id()`); Domain Events ??????????? ?????? ????? commit (`TransactionAfterCommitEventPublisher`); ????? ? processor ?????????? ???????? ? ?? ????????? ??????? (`DefaultDocumentEngineTransactionEventTest`). ????????? ??????????? ????????????? ???????????? ??????????. (????????? ? STAGE5-000-FIX2: ?????????????? ???????? ??????? ? ????????? Document Engine Specification v1.1 ? ????????? `TransactionalEventPublisher`; ? ??????? ???????? ?????? ?????????? ????????? `STAGE5-017` ?? ??????? Document Processor ? ????? ?????? `STAGE5-046`.)

### Documents updated

- `docs/TMP/TMP_Initial_Documents/architecture/00-Constitution/TMP-Constitution.md` ? **v1.2** (??????? 28; ??????? ?.16).
- `docs/TMP/TMP_Initial_Documents/architecture/05-ADR/TMP-Architecture-Decisions.md` ? **v1.3** (???????? **ADR-028**; ???????? ADR-003, ADR-004; ??????? ? ??????? ?????????).
- `docs/TMP/TMP_Initial_Documents/architecture/10-Order-Management/Order-Management-Specification.md` ? **v1.2**.
- `docs/development-control/stages/STAGE-5-ORDER-MANAGEMENT.md` (Stage Manifest) ???????? ??? v1.2.
- `docs/development-control/CONTEXT-MAP.md` ? ????????? ??????????? ?????? Stage 5 (payload model/persistence, processor lifecycle, processing idempotency, revision draft workflow, query search and pagination, transaction boundary verification).
- `docs/development-control/WORK-QUEUE.md` ? ??????? Stage 5 ????????? ??????????? (`STAGE5-001..050`).
- `STATUS.md`, `BLOCKERS.md`, `VERIFICATION-LOG.md` ????????????????.

### Queue rebuild

??????? Stage 5 ??????????? ?????? (??? Stage 5 ?? ?????????): `STAGE5-001..050` ? ???????? module bootstrap ? boundaries ? identifiers ? aggregates ? active/draft revision ? immutable specification ? repository ports ? query API ? paginated search ? typed payload models ? payload use cases ? payload persistence port ? payload schema ? processing record & idempotency ? document type registration ? lifecycle policy base ? transaction boundary verification ? Document Processors (???? ??? ?? ??????) ? aggregate persistence ? migrations ? security ? UI ? tests (unit/persistence/lifecycle/idempotency/rollback) ? architecture tests ? full reactor ? packaged ? manual GUI smoke. ?????? ?????? ???????? ID, Title, Status, Depends on, Goal, Scope, Out of scope, Required documents, Required code context, Files allowed to change, Acceptance criteria, Verification commands, Documentation updates, Stop conditions. ?????? `STAGE5-001` ? `READY`.

### Next task

`STAGE5-001` ? Bootstrap `tmp-order-management` module (?? ??????? ????????????). Stage 6 ?? ??????????. Git-???????? ????????? ????????????.

---

## STAGE5-000-FIX2 ? Final Documentation Corrections

**???:** ?????? ????????????. Java-???, Maven-??????, `pom.xml`, ????????, ?????, ????? `STAGE5-001` ? Git ? ?? ?????????????.

**????????? ????????? (?? ????? ?????):** `STAGE5-000-FIX2` ????????? ??? ???????????? `READY`; `STAGE5-001` ????????? ? `PLANNED`; ? `STATUS.md` ????????????? ????????? ???????? Documentation Gate.

### ????????? ???????????

1. **????????? after-commit ????????.** Document Engine Specification ? **v1.1**: ???????????? ?????????????? ???????? lifecycle-???????? (`DocumentId` ? operation context; ????? processor ?????? ??????????; ????????? ????? ????????? Capability, metadata ? lifecycle journal; ???????? capability-owned payload ?? `DocumentId`; ???????? metadata/lifecycle vs typed payload) ? ????????? ???????? `TransactionalEventPublisher { void publishAfterCommit(DomainEvent); }` ?? Spring transaction synchronization. Order Management ????????? ?? ????????? ???????? (OM Spec ?12/?17/?21, Manifest ?11, CONTEXT-MAP) ? **?? ???????????** ?????????? ?????? Document Engine. ????????? prerequisite-?????? `STAGE5-017` ?? ??????? Document Processor.
2. **?????????? ?????? typed payload.** OM Spec ?11.5/?19: `order_document_payload` (????? metadata, ???? `document_id`) + typed-??????? ?? ?????????? ????????? + `order_item_revision_payload_line`; ????? ????? `document_id` (FK), optimistic lock `payload_revision`, ????????? ???????? Draft, immutability ????? ??????????, ????????? ? ?????????? ????????; JSON/???????????? ?????????. ????????? ?????? persistence/migrations (`STAGE5-016`, `STAGE5-020`, `STAGE5-043`).
3. **Idempotency.** OM Spec ?14.1/?16, Manifest ?10: ????????? ????????? `DocumentEngine.postDocument` ???????????? ????????? ??????????? lifecycle validation; guard ?????? processor ??? ???????????? processing record ??????????? ??? already processed (??? ?????????? ?????????/???????/??????); `resultReference` ??????????; `DocumentProcessor.onPost()` ? `void`. ??????? ?????????? ???????? ???????????? ??????????. ????????? `STAGE5-018`, `STAGE5-045`.
4. **????????????? ??????/???????.** CONTEXT-MAP: ?Order Management Specification **v1.2**?; Manifest ?17/?19: `STAGE5-001..STAGE5-050`, GUI smoke `STAGE5-050`.
5. **?????????? ??????? Stage 5 (50 ?????).** ??????? ?8: ??????/??????? ? ???????? ?????? ? Query API ? typed payload model ? typed payload persistence ? ????????? `TransactionalEventPublisher` (`STAGE5-017`) ? processing record & idempotency ? Document Processors ? ??????? ? UI ? ????? ? ????????? ???????? ? GUI smoke. ?????? ?????? ???????? ???????????, scope, acceptance criteria, ??????????? ?????, verification commands, stop conditions.

### Documents updated

- `docs/TMP/TMP_Initial_Documents/architecture/07-Document-Engine/Document-Engine-Specification.md` ? **v1.1**.
- `docs/TMP/TMP_Initial_Documents/architecture/10-Order-Management/Order-Management-Specification.md` ? **v1.2** (rev. STAGE5-000-FIX2: ?11.5, ?12, ?14.1, ?16, ?17, ?19, ??????????, ???????).
- `docs/development-control/stages/STAGE-5-ORDER-MANAGEMENT.md` (?5/?10/?11/?12/?17/?18/?19/?20).
- `docs/development-control/CONTEXT-MAP.md` (v1.2; ????????? `TransactionalEventPublisher`; payload persistence ???. ??????; ?????? ?????????? ????? ?? OM-?????????).
- `docs/development-control/WORK-QUEUE.md` ? ??????? Stage 5 ??????????? (`STAGE5-001..050`) + `STAGE5-000-FIX2` (COMPLETED).
- `docs/development-control/STATUS.md`, `BLOCKERS.md` (DOC-BLK-7..10 CLOSED), `VERIFICATION-LOG.md`.

?????? `STAGE5-001` ? `READY`; ????????? ? `PLANNED`. ?????????? `STAGE5-001` ?? ??????????.

### Next task

`STAGE5-001` ? Bootstrap `tmp-order-management` module. Stage 6 ?? ??????????. Git-???????? ????????? ????????????.

---

## Stage 5 execution module 5.1 ? Order Management bootstrap and boundaries

????????? ?????? `STAGE5-001..003` (?????? ?????????????? ?????? Stage 5). ??????-????????, ?????????, payload, persistence adapters, ???????? ? UI ?? ???????????????. Git-???????? ?? ???????????.

### STAGE5-001 ? Bootstrap `tmp-order-management` module

- ?????? ????? Maven-?????? `tmp-order-management` (`jar`), ????????? ? reactor ? root `pom.xml` (????? `tmp-security`, ????? `tmp-bootstrap-app`); ????????? ?????? ? `dependencyManagement` (`com.tmp:tmp-order-management:${project.version}`).
- ??????????? ?????? ? ?????? ??????, ??????? ??????????? ????????? API: `tmp-platform-core` (`com.tmp.core.api`), `tmp-document-engine` (`com.tmp.document.api`), `tmp-capability-engine` (`com.tmp.capability.api`), `tmp-security` (`com.tmp.security.api`), ???? `spring-boot-starter`, `spotbugs-annotations` (provided), `junit-jupiter` (test). JavaFX ? JPA ?? ????????????.
- ?????? package skeleton (?????? `package-info.java`, ??? ???????): `com.tmp.order.api|domain|application|persistence|capability`. `api` ?????? ??? ???????????? ??????? ???????? ??? mutating-????????; ?????????? ?????? ???????? ??? ??????????? ?????.
- **Files changed:** `pom.xml` (reactor + dependencyManagement), `tmp-order-management/pom.xml`, ???? `package-info.java`.
- **Verification:** `mvn -q -pl tmp-order-management -am validate` ? PASSED.

### STAGE5-002 ? Architecture boundaries and dependency rules

- ???????? ????? ArchUnit-????? `Stage5OrderManagementArchitectureTest` (`tmp-architecture-tests`) ? 10 ????????? ?????? Stage 5:
  - ??????? ?????? ??????? ?? Order Management ?????? ????? `com.tmp.order.api..` (??? ???????? mutating API);
  - `com.tmp.order.api` ?? ??????? ?? `domain/application/persistence/capability`;
  - Order Management ??????? ?? Document Engine, Capability Engine, Platform Core, Security **??????** ????? ?? `*.api..` (? ?.?. ????? ??????? ?no internal Document Engine imports?);
  - ?????????? ?????? Order ?????????? ?????? ??????????? ????????? API + JDK/Spring/JDBC;
  - Order ?? ??????? ?? warehouse/production/cutting/analytics/ui/bootstrap (??? production-owned ?????? ????? ??????);
  - ????? Order ???????? ?? Spring/JPA/Hibernate/JavaFX;
  - ?????? Order ?? ??????? ?? JavaFX.
- `tmp-architecture-tests/pom.xml`: ????????? ??????????? ?? `tmp-order-management`.
- `Stage4SecurityArchitectureTest`: ??????? `stage5PlusBusinessPackagesDoNotExist` ????????????? ? `stage6PlusBusinessPackagesDoNotExist` ? ?????? (?????? `com.tmp.order..`, ??????? ?????? ????????? ???????? Stage 5; warehouse/production/cutting/analytics ??-???????? ?????????). ?????? ??????? Stage 0?4 ?? ??????????.
- ??????? ???????? ?? ?????? (skeleton) ??????: 10/10 rules, 0 failures.
- **Files changed:** `tmp-architecture-tests/pom.xml`, `Stage5OrderManagementArchitectureTest.java` (new), `Stage4SecurityArchitectureTest.java` (???? ???????).
- **Verification:** `mvn -q -pl tmp-architecture-tests -am test` ? PASSED (`Stage5OrderManagementArchitectureTest`: Tests run: 10, Failures: 0, Errors: 0).

### STAGE5-003 ? Identifiers and common value objects

- ????????? ???? (`com.tmp.order.api`): `OrderId`, `OrderItemId` (UUID identity, `of`/`generate`, immutable, equals/hashCode/toString); `RevisionNumber` (int `>= 1`, `first()`/`next()`/`isAfter`, `Comparable`, ????????????); ??????? `OrderStatus` (`DRAFT/APPROVED/CANCELLED`), `OrderItemStatus` (`DRAFT/ACTIVE/CANCELLED`), `RevisionStatus` (`DRAFT/APPROVED`) ? ?????? Stage 5 ????????; production-??????? ????????? ?????????.
- ?????????? payload VO (`com.tmp.order.domain`, ?? ??????????? ?????? ? ????????????? ?11): `PayloadSchemaVersion` (int `>= 1`, `initial()`), `PayloadRevision` (long `>= 0`, `initial()` = 0, `next()`, optimistic lock ?????????).
- ????????, ???????? ????????, persistence, ????????? ? payload-?????? **??** ??????????? (scope STAGE5-004+). ???????? ???????? ???????? ?? STAGE5-004.
- Unit-????? (JUnit 5, 6 ???????, 37 ??????): ????????? ??????????????? (null/????????/????????????/equality), ?????????? `RevisionNumber`, ??????? ??????? ????????, ????????? ? ????????? payload VO.
- **Files changed:** `tmp-order-management/.../api/{OrderId,OrderItemId,RevisionNumber,OrderStatus,OrderItemStatus,RevisionStatus}.java`, `.../domain/{PayloadSchemaVersion,PayloadRevision}.java`, ????? ? `src/test/java/com/tmp/order/{api,domain}`.
- **Verification:** `mvn -q -pl tmp-order-management -am test` ? PASSED (37 tests, 0 failures, 0 errors).

### Execution module 5.1 gate

- `mvn -q -pl tmp-order-management -am test` ? PASSED.
- `mvn -q -pl tmp-architecture-tests -am test` ? PASSED (Stage 0?5 architecture tests green).
- ???????? ??????: `tmp-order-management` ? reactor; ??????-???????? ???????????; SQL/FXML/persistence adapters ???????????; production-owned ?????? ???????????; ?????? ?????????? ??????? ?????? ??????? ???????? ? ??????????? ArchUnit; ?????? ??????????? ?????? read-only Query surface (`com.tmp.order.api`), mutating API ?????? ???????????; ?????????????? ? Value Objects ??????? unit-???????; Stage 0?4 ?????????? ??????????.
- `STAGE5-004` **??** ?????????; ???????? `PLANNED`. Git-???????? ?? ???????????.

---

## Stage 5 execution module 5.2 ? Domain model and repository ports

### STAGE5-004 ? Domain aggregate: Customer Order

- ?????????? ??????? `CustomerOrder` (immutable, ?????? ?????????? ????? ?????????): `create` ? `DRAFT`; `approve` (`DRAFT?APPROVED`); `cancel` (`DRAFT?CANCELLED`); `updateCommercialData` ?????? ? `DRAFT`.
- ????????? ? ??????? ???????: `APPROVED?CANCELLED`, ????????? `APPROVED`, ???????? ?? `CANCELLED`, ????????? ???????????? ????? ??? `DRAFT`.
- VO: `OrderNumber`, `CurrencyCode`, `OrderDirection` (`PRIVATE/DEALER/CORPORATE`), `OrderCommercialData` (customerRef/Name, contractRef, siteRef, responsibleManager, direction, currency); ?????????? `InvalidOrderStateException`.
- ??????????? ?? 1 ???????? ???????? ????????? ?? application/document-processor (??????? ? ????????? ???????).
- **Verification:** `mvn -q -pl tmp-order-management -am test` ? PASSED.

### STAGE5-005 ? Domain aggregate: Order Item

- ?????????? ??????? `OrderItem`: `create` ? `DRAFT` ? `draftRevisionNumber=1`, `activeRevisionNumber=null`; `activate` (`DRAFT?ACTIVE`, ??????? active revision); `cancel` (`DRAFT?CANCELLED`); `updateCommercialData` ?????? ? `DRAFT`.
- ?????????: `ACTIVE?CANCELLED`, ????????? `ACTIVE`, ???????? ?? `CANCELLED`, ?????? draft-??????.
- VO: `ProductCode`, `ItemCommercialData` (productCode, name, comments ? ?????? ???? Spec ?5.2). Production Status / ???????????????? ?????????? ???????????.
- ????????? revision ??????????? package-???????? (`withActiveRevisionNumber` / `withDraftRevisionNumber` / `withoutDraftRevision`) ??? STAGE5-006.
- **Verification:** `mvn -q -pl tmp-order-management "-Dtest=OrderItemTest,CustomerOrderTest" test` ? PASSED.

### STAGE5-006 ? Active/draft Revision model

- `OrderItemRevision` (entity ? ??????? Order Item): `RevisionNumber`, `RevisionStatus`, `OrderedQuantity`, previous revision, `ItemSpecification`.
- `OrderItem` ??????? ?????? revisions: create ??????? Draft Rev 1; `createNextDraftRevision` ? N+1 ??? ????? active; ?1 draft; `approveDraftRevision` ???????? APPROVED + ????? active + clear draft + `DRAFT?ACTIVE` ??? ?????? ???????????; ?????????? active ???????????.
- ???????????? Revision immutable (`withOrderedQuantity` / ????????? `approved` ???????????).
- **Verification:** `mvn -q -pl tmp-order-management -am test` ? PASSED.

### STAGE5-007 ? Immutable Item Specification

- `ItemSpecification` ????????? ? `OrderItemId` + `RevisionNumber`; `SpecificationLine` (materialCode/Name, quantity > 0, unit, consumptionNorm ? 0).
- Draft ????????????? (`addLine`/`withLines`/`clearLines`); ????? `approveDraftRevision` ? `frozen()` / `isImmutable()`, ????????? ?????????; ????????? ??????? ? ?????? ????? ????? Draft Revision.
- `lines()` ?????????? unmodifiable copy; ??????? ????????? ?? ???????????? ?? ??????.
- **Verification:** `mvn -q -pl tmp-order-management "-Dtest=ItemSpecificationTest,OrderItemTest,OrderItemRevisionTest" test` ? PASSED.

### STAGE5-008 ? Repository ports

- ????? ? `com.tmp.order.domain.repository` (?????? ??????????): `CustomerOrderRepository` (save/findById/existsByOrderNumber), `OrderItemRepository` (save ??????? ???????? ? revisions/specs, findById, findByOrderId), `OrderItemRevisionRepository` ? `ItemSpecificationRepository` (find-by-typed-id; ?????? ????? `OrderItemRepository` ? ?????? ??????? ????????).
- `OptimisticLockConflictException` ??? ????????? `version` (Database Spec ?7). ?????????? ? `Optional.empty()`. ??? JDBC/Spring Data/JPA/SQL ?? ??????????.
- Contract-????? `RepositoryPortsContractTest` (4).
- **Verification:** `mvn -q -pl tmp-order-management -am test` ? PASSED; module gate + `mvn -q -pl tmp-architecture-tests -am test` ? PASSED.

### Execution module 5.2 gate

- `STAGE5-004..008` = DONE; `STAGE5-009` ???????? `PLANNED` (?? READY, ?? ??????).
- ????? ???????? ?? Spring/JPA/Hibernate/JavaFX; SQL ? persistence adapters ???????????; ??????? mutating API ???????????; Production-owned ?????? ???????????.
- Git-???????? ?? ???????????.

---

## Stage 5 execution module 5.3 ? Public Query API

### STAGE5-009 ? Public Query API contracts and DTO

- `OrderQueryService` (read-only interface): `getOrder`, `getOrderItems`, `getOrderItem`, `getOrderItemRevisions`, `getOrderItemRevision`, `getActiveOrderItemRevision`, `getItemSpecification`. Absence via `Optional` / empty page. No mutating methods.
- Immutable DTOs: `OrderDto`, `OrderSummaryDto`, `OrderItemDto` (only `activeRevisionNumber`, no draft), `OrderItemRevisionDto` (constructor rejects non-`APPROVED`), `ItemSpecificationDto`, `SpecificationLineDto`.
- Supporting types introduced for list signatures: `PageRequest`, `PageResult`, `OrderSort` (defaults/validation completed in STAGE5-010 tests).
- DTO ?? ???????? domain types, Production/Stock/Cutting ?????; ????????? unmodifiable; draft ?????????? ?? ??????? API.
- **Verification:** `mvn -q -pl tmp-order-management -am test` ? PASSED.

### STAGE5-010 ? Paginated search contracts

- `OrderSearchCriteria` (orderNumber/status/customerRef/customerName/createdFrom/createdTo); blank strings ? absent; inverted created range rejected.
- `PageRequest`: zero-based; default size 50 (`firstPage()`); max 100; rejects negative index / size < 1 / size > 100; carries `OrderSort`.
- `OrderSort`: default `createdAt DESC, orderId DESC`; whitelist `createdAt|orderId|orderNumber|status`; ASC/DESC; unknown field/direction rejected.
- `OrderQueryService.searchOrders(criteria, pageRequest)` ? `PageResult<OrderSummaryDto>`.
- **Verification:** `mvn -q -pl tmp-order-management -am test` ? PASSED; architecture gate ? PASSED.

### Execution module 5.3 gate

- `STAGE5-009..010` = DONE; `STAGE5-011` ???????? `PLANNED` (?? READY, ?? ??????).
- Public API read-only; domain entities ?? ????????????; Draft Revision ?? ????????????; ????? ??????-?????? ???????????; ?????????/?????????? ????????????; persistence/UI ???????????.
- Git-???????? ?? ???????????.


## STAGE5-011 ? Typed payload models: Order documents

**Date:** 2026-07-25  
**Stage:** 5  
**Status:** DONE

### Result

Immutable typed Order document payloads with ?11.2 identity; sealed OrderDocumentPayload; document type binding enforced; no generic JSON.

### Files created

- 	mp-order-management/.../application/payload/{DocumentId,DocumentTypeCode,PayloadIdentity,OrderDocumentPayload,OrderCreatePayload,OrderUpdatePayload,OrderApprovePayload,OrderCancelPayload}.java
- 	mp-order-management/.../application/payload/OrderPayloadModelsTest.java

### Tests added or changed

- OrderPayloadModelsTest ? identity fields, type binding, immutability, no generic JSON, revision increment on commercial update.

### Verification

- mvn -q -pl tmp-order-management -am test > PASSED

## STAGE5-012 ? Typed payload models: Item documents

**Date:** 2026-07-25  
**Stage:** 5  
**Status:** DONE

### Result

Immutable typed Item payloads: create (order/item/commercial/qty), update (commercial only ? no Revision/Specification), cancel (item id only).

### Files created

- `OrderItemCreatePayload`, `OrderItemUpdatePayload`, `OrderItemCancelPayload`
- `OrderItemPayloadModelsTest`

### Verification

- `mvn -q -pl tmp-order-management -am test` > PASSED

## STAGE5-013 ? Typed payload models: Revision documents

**Date:** 2026-07-25  
**Stage:** 5  
**Status:** DONE

### Result

Revision payloads + `OrderItemRevisionPayloadLine`; update targets only Draft (rejects APPROVED); immutable line collection; quantity/norm validation.

### Verification

- `mvn -q -pl tmp-order-management -am test` > PASSED

## STAGE5-014 ? Payload application use cases (draft edit + optimistic lock)

**Date:** 2026-07-25  
**Stage:** 5  
**Status:** DONE

### Result

Internal `DraftPayloadApplicationService`: create/load/update/delete Draft payload; Draft check via public `DocumentEngine.findById` + `DocumentStatus.DRAFT`; optimistic lock via `PayloadRevision` / `PayloadOptimisticLockException`. Introduced single `OrderDocumentPayloadPort` (no competing port). Test double: `InMemoryOrderDocumentPayloadPort` + `FakeDocumentEngine`.

### Verification

- `mvn -q -pl tmp-order-management -am test` > PASSED

## STAGE5-015 ? Payload persistence port

**Date:** 2026-07-25  
**Stage:** 5  
**Status:** DONE

### Result

Frozen single `OrderDocumentPayloadPort` (no second port): load/create/update(expected revision)/deleteDraft/exists; typed `OrderDocumentPayload`; explicit absence and `PayloadOptimisticLockException`. Infra-free interface; JDBC adapter not implemented.

### Verification

- `mvn -q -pl tmp-order-management -am test` > PASSED

## STAGE5-016 ? Payload physical schema (Flyway typed tables)

**Date:** 2026-07-25  
**Stage:** 5  
**Status:** DONE

### Result

Flyway `V6__order_payload_schema.sql` in `tmp-order-management`: schema `order_management` with `order_document_payload` + typed payload tables + `order_item_revision_payload_line`; FK `document_id` ON DELETE CASCADE; `payload_revision` optimistic lock; no JSON/BLOB; no aggregate/processing tables; no JDBC adapter.

### Files created

- `tmp-order-management/src/main/resources/db/migration/V6__order_payload_schema.sql`
- `OrderPayloadSchemaFlywayTest`
- test-scoped Flyway/PostgreSQL/Testcontainers deps in `tmp-order-management/pom.xml`

### Verification

- `mvn -q -pl tmp-order-management -am test` > PASSED
- `mvn -q -pl tmp-infra-db -am test` > PASSED
- `mvn -q -pl tmp-architecture-tests -am test` > PASSED

### Execution module 5.4 gate

- `STAGE5-011..016` = DONE; `STAGE5-017` remains `PLANNED` (not READY, not started).
- Git operations not executed.

## STAGE5-017 ? Public TransactionalEventPublisher contract and adapter

**Date:** 2026-07-25  
**Stage:** 5  
**Status:** DONE

### Result

Public `com.tmp.document.api.TransactionalEventPublisher`; internal `TransactionAfterCommitEventPublisher` implements it; Spring bean exposed as public interface. Events after commit only; rollback does not deliver. Document Engine business logic unchanged.

### Verification

- `mvn -q -pl tmp-document-engine -am test` > PASSED

## STAGE5-018 ? Processing record and idempotency model

**Date:** 2026-07-25  
**Stage:** 5  
**Status:** DONE

### Result

`ProcessingRecord`, `ProcessingOperation.POST`, `ProcessingStatus`, `ProcessingRecordPort`, `IdempotencyGuard` with void `runPostOnce`; duplicate path skips event; ResultReference internal.

### Verification

- `mvn -q -pl tmp-order-management -am test` > PASSED

## STAGE5-019 ? Processing record schema

**Date:** 2026-07-25  
**Stage:** 5  
**Status:** DONE

### Result

`V7__order_processing_record.sql`: `order_management.order_document_processing` with PK `(document_id, operation)`, operation POST, nullable result_reference, no JSON.

### Verification

- `mvn -q -pl tmp-order-management -am test` > PASSED

## STAGE5-020 ? Payload and processing-record persistence adapters

**Date:** 2026-07-25  
**Stage:** 5  
**Status:** DONE

### Result

`JdbcOrderDocumentPayloadAdapter` (all 10 typed payloads, optimistic lock, cascade delete, ordered revision lines) and `JdbcProcessingRecordAdapter` (unique document_id+POST, duplicate > DuplicateProcessingRecordException). PostgreSQL IT coverage.

## STAGE5-021 ? Business document type registration model

**Date:** 2026-07-25  
**Stage:** 5  
**Status:** DONE

### Result

Immutable `OrderBusinessDocumentCatalog` with exactly 10 descriptors (type, display, description, payload class, schema v1, capability). Processors not registered.

## STAGE5-022 ? Document lifecycle policy base

**Date:** 2026-07-25  
**Stage:** 5  
**Status:** DONE

### Result

`AbstractOrderDocumentProcessor`: void onPost with idempotency + public TransactionalEventPublisher; onUnpost rejects; onClose no-op; onDelete Draft payload only. No concrete ORDER_* processors.

### Execution module 5.5 gate

- `STAGE5-017..022` = DONE; `STAGE5-023` remains `PLANNED`.
- Git operations not executed.

## STAGE5-023 ? Document processor: ORDER_CREATE

**Date:** 2026-07-26  
**Stage:** 5  
**Status:** DONE

### Result

`CreateOrderCommand` / `CreateOrderUseCase` create Draft `CustomerOrder` with unique `OrderNumber`. `OrderCreateDocumentProcessor` extends `AbstractOrderDocumentProcessor`; publishes `OrderCreated` via public publisher; `ResultReference` stores created `OrderId`; registration via `DocumentEngine.registerProcessor`.

## STAGE5-024 ? Document processor: ORDER_UPDATE

**Date:** 2026-07-26  
**Stage:** 5  
**Status:** DONE

### Result

`UpdateOrderCommand` / `UpdateOrderUseCase` update commercial fields of Draft orders only; missing order ? `OrderNotFoundException`. `OrderUpdateDocumentProcessor` publishes `OrderUpdated`; optimistic lock via repository save.

## STAGE5-025 ? Document processor: ORDER_APPROVE

**Date:** 2026-07-26  
**Stage:** 5  
**Status:** DONE

### Result

`ApproveOrderCommand` / `ApproveOrderUseCase` require at least one ACTIVE item via `OrderItemRepository.findByOrderId` (no Production Status). `OrderApproveDocumentProcessor` publishes `OrderApproved`. Domain re-approval and missing active items reject without processing record/event.

## STAGE5-026 ? Document processor: ORDER_CANCEL

**Date:** 2026-07-26  
**Stage:** 5  
**Status:** DONE

### Result

`CancelOrderCommand` / `CancelOrderUseCase` cancel Draft only (`APPROVED -> CANCELLED` forbidden). `OrderCancelDocumentProcessor` publishes `OrderCancelled`. No compensating documents.

### Execution module 5.6 gate

- `STAGE5-023..026` = DONE; `STAGE5-027` remains `PLANNED`.
- Exactly four concrete `ORDER_*` processors; all extend `AbstractOrderDocumentProcessor`.
- No direct `EventBus`; no SQL/JDBC aggregate adapters; no item processors.
- Git operations not executed.

## STAGE5-027 ? Document processor: ORDER_ITEM_CREATE

**Date:** 2026-07-26  
**Stage:** 5  
**Status:** DONE

### Result

Extended `IdempotencyGuard` / `AbstractOrderDocumentProcessor` with immutable multi-event publish (backward compatible). `CreateOrderItemCommand` / `CreateOrderItemUseCase` / `OrderItemCreateDocumentProcessor` create Draft item + Revision 1; publish `OrderItemCreated` + `OrderItemRevisionCreated`.

## STAGE5-028 ? Document processor: ORDER_ITEM_UPDATE

**Date:** 2026-07-26  
**Stage:** 5  
**Status:** DONE

### Result

`UpdateOrderItemCommand` / `UpdateOrderItemUseCase` / `OrderItemUpdateDocumentProcessor` update commercial fields of Draft items only; publish `OrderItemUpdated`.

## STAGE5-029 ? Document processor: ORDER_ITEM_REVISION_CREATE

**Date:** 2026-07-26  
**Stage:** 5  
**Status:** DONE

### Result

`CreateOrderItemRevisionCommand` / `CreateOrderItemRevisionUseCase` / `OrderItemRevisionCreateDocumentProcessor` create Draft N+1 for ACTIVE items; optional copy-from APPROVED; publish `OrderItemRevisionCreated`.

## STAGE5-030 ? Document processor: ORDER_ITEM_REVISION_UPDATE

**Date:** 2026-07-26  
**Stage:** 5  
**Status:** DONE

### Result

`UpdateOrderItemRevisionCommand` / `UpdateOrderItemRevisionUseCase` / `OrderItemRevisionUpdateDocumentProcessor` update Draft quantity+specification from typed lines; publish `OrderItemRevisionUpdated`.

## STAGE5-031 ? Document processor: ORDER_ITEM_REVISION_APPROVE

**Date:** 2026-07-26  
**Stage:** 5  
**Status:** DONE

### Result

`ApproveOrderItemRevisionCommand` / `ApproveOrderItemRevisionUseCase` / `OrderItemRevisionApproveDocumentProcessor` approve Draft revision atomically; publish `OrderItemRevisionApproved`.

## STAGE5-032 ? Document processor: ORDER_ITEM_CANCEL

**Date:** 2026-07-26  
**Stage:** 5  
**Status:** DONE

### Result

`CancelOrderItemCommand` / `CancelOrderItemUseCase` / `OrderItemCancelDocumentProcessor` cancel Draft items only; publish `OrderItemCancelled`.

### Execution module 5.7 gate

- `STAGE5-027..032` = DONE; `STAGE5-033` remains `PLANNED`.
- Six new item/revision processors; multi-event base support preserved existing order processors.
- No direct EventBus; no aggregate JDBC/SQL; Git not executed.

## STAGE5-033 ? Aggregate persistence adapters

**Date:** 2026-07-26  
**Stage:** 5  
**Status:** DONE

### Result

JDBC adapters for `CustomerOrderRepository`, `OrderItemRepository`, `OrderItemRevisionRepository` (read), `ItemSpecificationRepository` (read). Order Item `save` atomically persists item + revisions + specifications + lines + active/draft pointers with optimistic locking (`version = version + 1` / `WHERE ... AND version = ?`). No own transaction; no JPA. `OrderItemRevision.rehydrate` / `ItemSpecification.rehydrate` made public for persistence adapters only.

## STAGE5-034 ? Aggregate Flyway migration

**Date:** 2026-07-26  
**Stage:** 5  
**Status:** DONE

### Result

Created `V8__order_management_aggregates.sql`: `orders`, `order_items`, `order_item_revisions`, `item_specifications`, `item_specification_lines` in schema `order_management`. FK/unique/check constraints; no Production/Warehouse/Cutting columns; no JSON/BLOB. PostgreSQL IT covers migrate, aggregate round-trip, optimistic lock, unique order number, FK integrity.

## STAGE5-035 ? Security capabilities registration

**Date:** 2026-07-26  
**Stage:** 5  
**Status:** DONE

### Result

`OrderManagementPermissions` (13 `PermissionId`), `OrderManagementPermissionCatalog` (immutable `PermissionDescriptor` set), `OrderManagementCapability` (Capability SPI, permissions only, no navigation). Document mappings validated against `OrderBusinessDocumentCatalog`; view capabilities for Query API declared. No user/role assignment.

### Execution module 5.8 gate

- `STAGE5-033..035` = DONE; `STAGE5-036` remains `PLANNED`.
- No Public Query API service; no UI; Git not executed.

## STAGE5-035A ? Query API implementation

**Date:** 2026-07-26  
**Stage:** 5  
**Status:** DONE

### Result

`DefaultOrderQueryService` + `OrderQueryReadPort` + `JdbcOrderQueryReadAdapter`. All eight Public Query API methods; parameterized search filters; whitelist sort; Draft Revision/Specification hidden; APPROVED-only revision exposure; active revision via `active_revision_number`; DTO projections only; read-only SQL.

## STAGE5-035B ? Query API runtime wiring and security

**Date:** 2026-07-26  
**Stage:** 5  
**Status:** DONE

### Result

`OrderManagementAutoConfiguration` registers read port, `OrderQueryService`, `OrderManagementCapability`. Permission checks via public `AuthorizationService`: `order.order.view`, `order.item.view`, `order.specification.view`. Bootstrap depends on `tmp-order-management`. No user/role auto-assignment; no UI; `STAGE5-036` remains PLANNED.

### Query API prerequisite gate

- `STAGE5-035A..035B` = DONE; `STAGE5-036` = PLANNED.
- Git not executed.

### Follow-up before STAGE5-039 (item list sorting)

`getOrderItems` currently reuses order-listing `OrderSort` (fields `createdAt` / `orderId` / `orderNumber` / `status`) via `PageRequest`. Before STAGE5-039, replace that order-specific sort for item listings with a dedicated item-sort contract or a fixed item order. Do not change item-list sorting as part of Stage 5.9B UI (`STAGE5-036`/`STAGE5-037`).

### Stage 5.9B preflight

- Removed tracked generated file `target/checkstyle-cachefile` from the working tree (`.gitignore` unchanged; `target/` already ignored).
- Added positive runtime permission IT: grant `order.order.view` via public `RoleAdministrationService`, then `OrderQueryService.searchOrders` succeeds without `AccessDeniedException` (no production auto-assignment).

## STAGE5-036 ? Order Management navigation

**Date:** 2026-07-27  
**Stage:** 5  
**Status:** DONE

### Result

`OrderManagementCapability` contributes `order.nav.orders` > `order.view.orders` (display `??????`), gated by `order.order.view` via matching `CommandDescriptor`. UI Shell registers screen id `order.view.orders` with placeholder FXML/Controller/ViewModel; bootstrap wires registration. Navigation hidden without permission; opens list screen id. No duplicate navigation ids. UI imports only public Security/UI contracts (screen constants; no order internals).

### Notes

- Item-list `OrderSort` follow-up remains recorded for STAGE5-039 (unchanged in this task).

## STAGE5-037 ? Order list screen

**Date:** 2026-07-27  
**Stage:** 5  
**Status:** DONE

### Result

Read-only order list in `tmp-ui-shell`: FXML/Controller/ViewModel call only `OrderQueryService.searchOrders`. Filters (orderNumber, orderStatus, customerRef, customerName, createdFrom, createdTo) with apply/clear; invalid date range not sent. Pagination zero-based, default size 50, max 100, prev/next with boundary lock, reset to page 0 on filter. Default sort `createdAt DESC, orderId DESC` via `OrderSort`/`PageRequest` (no SQL in UI). States: loading, empty, success, access denied, data error. Bootstrap wires `OrderListViewModel(OrderQueryService)`. No mutating actions; no editor/items screens.

### Follow-up (unchanged)

Before STAGE5-039, replace order-specific `OrderSort` reuse for item listings with a dedicated contract or fixed order.

## STAGE5-038 ? UI: Order editor (document-driven)

**Date:** 2026-07-27  
**Stage:** 5  
**Status:** DONE

### Result

Stage 5.9C order editor completed end-to-end.

**9B list preflight:** `OrderListViewModel` no longer queries in the constructor; initial `refresh()` once on screen open; `canGoPrevious` / `canGoNext` disable Prev on first page, Next on last page, both while loading.

**UI application service:** `com.tmp.order.api.ui.OrderDocumentUiService` (+ `OrderHeaderDraft`) with `DefaultOrderDocumentUiService` ? begin CREATE/UPDATE/APPROVE/CANCEL, save typed drafts via existing payload use cases, post only through `DocumentEngine.postDocument`. CREATE `OrderId` resolved from processing record (`OrderCreateDocumentProcessor.orderIdFrom`). No direct aggregate mutation, no repository/JDBC from the UI fa?ade API surface.

**Spring wiring:** `OrderManagementAutoConfiguration` registers order-level processors and UI service; `@AutoConfigureAfter` uses string names only (no internal Document Engine class import). Item processors not registered.

**UI shell:** `OrderEditorScreen.fxml` / `OrderEditorController` / `OrderEditorViewModel` with CREATE and VIEW_EXISTING; DRAFT edit/approve/cancel; APPROVED/CANCELLED read-only; local error display without success flash; list ???????? ?????? / open selected via existing navigation (`OrderScreenNavigationBridge`). Permissions: `order.order.view|create|edit|approve|cancel` via public Security API.

**Tests:** list single initial request + pagination bounds; editor FXML/open modes/read-only/permissions/document flow/error retention; Spring wiring for `OrderDocumentUiService` + `OrderEditorViewModel`.

### Notes

- Approve still requires ?1 ACTIVE item (existing domain rule); item UI is STAGE5-039.
- STAGE5-039 left PLANNED (not READY).
- No Git operations executed.

## STAGE5-039 ? UI: Item and Revision editor

**Date:** 2026-07-27  
**Stage:** 5  
**Status:** DONE

### Result

Stage 5.9D item and revision editor completed end-to-end.

**Preflight:** `OrderDocumentUiService` Javadoc corrected (`ORDER_CREATE` OrderId from processing record; no `searchOrders`). Success messages after post/approve/cancel preserved across reload. Item list order fixed to `created_at ASC, order_item_id ASC`; removed erroneous `OrderSort.ORDER_NUMBER ? product_code` mapping.

**UI contracts:** `OrderItemDocumentUiService` (+ `OrderItemCommercialDraft`) for six document flows; `OrderItemEditorQueryService` / `OrderItemEditorSnapshot` expose optional Draft Revision for desktop UI only. Public Query API remains APPROVED-only.

**Spring wiring:** `OrderManagementAutoConfiguration` registers six item/revision use cases and processors via Document Engine public API (10 processors total with existing four order-level). `OrderItemDocumentUiService` and `OrderItemEditorQueryService` beans wired.

**UI shell:** Order editor ? item list (`getOrderItems` only); item create/open; item/revision editor with separate active/draft display; commercial UPDATE/CANCEL for Draft items; revision CREATE N+1 / UPDATE quantity (lines preserved) / APPROVE. Specification line editing not implemented (STAGE5-040). Permissions via public Security API (`order.item.*`, `order.revision.*`).

**Tests:** processor registration (10); FXML list/editor; document flows; draft/active separation; second-draft blocked; permissions; no repository/JDBC in UI ViewModels; success message after reload; Public Query API draft absence contract retained.

### Notes

- STAGE5-040 left PLANNED (not READY).
- No Git operations executed.

## STAGE5-040 ? UI: Specification editor (immutable after approve)

**Date:** 2026-07-27  
**Stage:** 5  
**Status:** DONE

### Result

Stage 5.9E Specification editor completed end-to-end.

**UI-facing read model:** `OrderItemSpecificationEditorQueryService` / `OrderItemSpecificationEditorSnapshot` / `OrderItemSpecificationLineView` load Draft or Approved Specification for desktop UI only (`order.specification.view`). Snapshot and line list are immutable. Public Query API unchanged (APPROVED-only).

**Document save:** `OrderItemSpecificationLineDraft` + full `saveRevisionUpdateDraft(..., specificationLines, ...)`. Quantity-only overload delegates and preserves lines. Typed `OrderItemRevisionUpdatePayload` with sequential line numbers `1..N`; Approved Revision rejected by application service; optimistic locking via `PayloadRevision`; post only through Document Engine.

**UI shell:** `OrderItemSpecificationEditorScreen` (FXML/Controller/ViewModel); Draft editable (add/update/delete/reorder/clear/save/post); Approved read-only. Item Editor actions ???????? ????????/???????? ?????????????; return reloads item snapshot. Permissions: `order.specification.view`, `order.revision.edit`.

**Bootstrap:** Specification editor ViewModel + screen registration + navigation bridge wired.

### Files created

- `tmp-order-management/.../api/ui/OrderItemSpecificationEditorQueryService.java`
- `tmp-order-management/.../api/ui/OrderItemSpecificationEditorSnapshot.java`
- `tmp-order-management/.../api/ui/OrderItemSpecificationLineView.java`
- `tmp-order-management/.../api/ui/OrderItemSpecificationLineDraft.java`
- `tmp-order-management/.../application/ui/DefaultOrderItemSpecificationEditorQueryService.java`
- `tmp-ui-shell/.../orderspecificationeditor/OrderItemSpecificationEditorViewModel.java`
- `tmp-ui-shell/.../orderspecificationeditor/OrderItemSpecificationEditorController.java`
- `tmp-ui-shell/.../orderspecificationeditor/SpecificationLineRow.java`
- `tmp-ui-shell/.../orderspecificationeditor/OrderItemSpecificationEditorScreen.fxml`
- related tests

### Files modified

- `OrderItemDocumentUiService` / `DefaultOrderItemDocumentUiService`
- `OrderManagementAutoConfiguration`
- `OrderItemEditorViewModel` / Controller / FXML
- `UiShellScreens`, `UiShellAutoConfiguration`
- control docs

### Tests added or changed

- `DefaultOrderItemSpecificationEditorQueryServiceTest`
- `DefaultOrderItemDocumentUiServiceTest` (full-line save / approved reject / stale lock / empty lines)
- `OrderItemSpecificationEditorViewModelTest` / `ControllerFxTest`
- Item Editor open-spec + FakeDocs overload; bootstrap/autoconfig bean assertions

### Verification

| Check | Result |
|---|---|
| Order Management verify | PASSED |
| UI Shell verify | PASSED |
| Bootstrap test | PASSED |
| Document Engine test | PASSED |
| Architecture tests | PASSED |

### Notes

- STAGE5-041 left PLANNED (not READY).
- No Git operations executed.

## STAGE5-041 — UI: Error handling and user messages

**Date:** 2026-07-27  
**Stage:** 5  
**Status:** DONE

### Result

Stage 5.9F unified UI error handling completed. Stage 5.9 (`STAGE5-036..041`) completed.

**Preflight:** Specification Editor `dirty` state; post allowed only when `editable && documentId != null && !dirty`; unsaved changes block post without calling Document Engine and without clearing user lines.

**Error mapping:** `OrderUiErrorMapper` / `OrderUiOperation` / `OrderUiErrorCategory` / `OrderUiUserMessage` in `tmp-ui-shell` (Spring-free). Classifies AccessDenied, optimistic lock, validation, not found, forbidden transition, already posted, unpost rejected, technical failure via cause chain without importing Order application/persistence or Document Engine internals. Safe Russian messages; no raw exception text leakage.

**Screens:** Order List, Order Editor, Item List, Item Editor, Specification Editor use mapper; success/error exclusivity; failed post preserves fields and documentId/payloadRevision; Spec reload failure after successful post keeps success + warning.

### Files created

- `tmp-ui-shell/.../order/error/OrderUiErrorMapper.java` (+ Operation/Category/UserMessage)
- mapper and ViewModel tests

### Files modified

- Order Management ViewModels (list/editor/item/spec)
- Spec Editor FXML (warning label)
- Stage5 architecture test (UI shell internals ban)
- control docs

### Verification

| Check | Result |
|---|---|
| UI Shell verify | PASSED |
| Order Management test | PASSED |
| Bootstrap test | PASSED |
| Architecture tests | PASSED |

### Notes

- STAGE5-042 left PLANNED (not READY).
- No Git operations executed.

## STAGE5-042 — Unit tests consolidation

**Date:** 2026-07-27  
**Stage:** 5  
**Status:** DONE

### Result
Unit tests consolidation for Order Management domain + application base processor.
Added missing unit scenarios for `CustomerOrder`, `OrderItem`/draft revision/spec editing and
`AbstractOrderDocumentProcessor` payload schema-version mismatch rejection.

### Tests added or changed
- `CustomerOrderTest`
- `OrderItemTest`
- `OrderItemRevisionTest`
- `ItemSpecificationTest`
- `AbstractOrderDocumentProcessorTest`

### Verification
| Check | Result |
|---|---|
| tmp-ui-shell unit tests | PASSED |
| tmp-order-management unit tests | PASSED |

### Documentation updated
- `docs/development-control/STATUS.md`
- `docs/development-control/WORK-QUEUE.md`

### Next task
`STAGE5-043`

---

## STAGE5-043 — Persistence integration tests (PostgreSQL Testcontainers)

**Date:** 2026-07-27  
**Stage:** 5  
**Status:** DONE

### Result
Order Management persistence verified on real PostgreSQL (Testcontainers):
typed payload round-trips, optimistic locking/stale update rejection, processing-record
round-trip including nullable internal `result_reference`, and minimal `information_schema`
checks (constraints and forbidden column/type patterns).

### Tests added or changed
- `JdbcPayloadAndProcessingAdaptersIT`
  - stronger `typed payload` round-trip assertions: exact loaded Java class + `createdAt/updatedAt`
  - optimistic locking/stale rejection for all 10 typed payload types
  - `ProcessingRecord.resultReference` nullable round-trip test
- `JdbcAggregatePersistenceIT`
  - `information_schema` checks: UNIQUE order_number, FOREIGN KEY existence, absence of JSON/BYTEA, and no Postgres enum types for `*status*` columns
  - extended timestamp assertions for `CustomerOrder` insert/load

### Verification
| Check | Result |
|---|---|
| tmp-order-management verify | PASSED |
| tmp-infra-db test | PASSED |

### Documentation updated
- `docs/development-control/STATUS.md`
- `docs/development-control/WORK-QUEUE.md`
- `docs/development-control/VERIFICATION-LOG.md`

### Next task
`STAGE5-044`

---

## STAGE5-044 — Document lifecycle integration tests

**Date:** 2026-07-27  
**Stage:** 5  
**Status:** DONE

### Result
Document lifecycle verified through public `DocumentEngine` + concrete Order Management processors on PostgreSQL:
successful sequential post scenario, separate cancel/revision-create flows, unpost rejection, close without business mutation, draft delete cascade, and after-commit event timing.

### Tests added or changed
- `OrderDocumentLifecycleIT`
  - sequential posts: ORDER_CREATE → UPDATE → ITEM_CREATE → ITEM_UPDATE → REVISION_UPDATE → REVISION_APPROVE → ORDER_APPROVE
  - separate: ORDER_CANCEL, ORDER_ITEM_CANCEL, ORDER_ITEM_REVISION_CREATE
  - unpost posted document rejected; aggregate/processing/payload unchanged; no extra business event
  - close keeps aggregate/payload/processing; no new business event
  - delete draft removes metadata + typed payload; aggregate untouched; posted delete rejected
  - OrderCreated absent before commit, present after commit

### Verification
| Check | Result |
|---|---|
| tmp-order-management verify | PASSED |
| tmp-document-engine test | PASSED |

### Documentation updated
- `docs/development-control/STATUS.md`
- `docs/development-control/WORK-QUEUE.md`
- `docs/development-control/VERIFICATION-LOG.md`

### Next task
`STAGE5-045`

---

## STAGE5-045 — Idempotency tests

**Date:** 2026-07-27  
**Stage:** 5  
**Status:** DONE

### Result
Idempotency verified on PostgreSQL through public Document Engine and internal processor guard:
repeated public post rejected by lifecycle; internal `onPost` with existing processing record is a no-op; concurrent processing-record insert and concurrent public post keep a single business effect.

### Tests added or changed
- `OrderDocumentIdempotencyIT`
  - public repeated `postDocument` rejected; aggregate version / events / processing row unchanged
  - internal processor guard: repeated `onPost` does not mutate aggregate, events, or `result_reference`; `onPost` remains `void`
  - concurrent `ProcessingRecord` insert → one row
  - concurrent public post → one success, one order, one processing record

### Verification
| Check | Result |
|---|---|
| tmp-order-management verify | PASSED |

### Documentation updated
- `docs/development-control/STATUS.md`
- `docs/development-control/WORK-QUEUE.md`
- `docs/development-control/VERIFICATION-LOG.md`

### Next task
`STAGE5-046`

---

## STAGE5-046 — Transaction rollback tests

**Date:** 2026-07-27  
**Stage:** 5  
**Status:** DONE

### Result
Transaction rollback verified through public Document Engine API with a test-only fault-injecting processor registered via `DocumentEngine.registerProcessor()`. After controlled failure: no aggregate change, no processing record, document stays DRAFT, no lifecycle POSTED journal entry, no domain event; retry succeeds.

### Tests added or changed
- `OrderDocumentRollbackIT`
  - `FaultInjectingProcessor` performs real aggregate mutation, processing-record insert, and `TransactionalEventPublisher` registration before throwing
  - post-rollback assertions on aggregate, processing record, document metadata, lifecycle journal, typed payload, and events
  - successful retry after rollback

### Verification
| Check | Result |
|---|---|
| tmp-order-management verify | PASSED |
| tmp-document-engine test | PASSED |

### Documentation updated
- `docs/development-control/STATUS.md`
- `docs/development-control/WORK-QUEUE.md`
- `docs/development-control/VERIFICATION-LOG.md`

### Next task
`STAGE5-047`

---

## STAGE5-047 — Architecture tests (boundaries and ownership)

**Date:** 2026-07-27  
**Stage:** 5  
**Status:** DONE

### Result
Finalized Stage 5 ArchUnit rules for Order Management module boundaries, Document Engine public API usage, UI/persistence isolation, payload ownership, foreign business-state prohibition, and negative-rule verification with test-only violators.

### Tests added or changed
- `Stage5OrderManagementArchitectureTest` — extended rules for api.ui isolation, EventBus, void `onPost`, Jackson/JPA bans, JDBC placement, payload ownership, read-only Query API, draft revision exposure, foreign business state
- `Stage5OrderManagementArchitectureNegativeTest` + `Stage5ArchitectureViolators` — negative-rule detection

### Verification
| Check | Result |
|---|---|
| tmp-architecture-tests test | PASSED |
| tmp-order-management verify | PASSED |
| tmp-ui-shell verify | PASSED |

### Documentation updated
- `docs/development-control/STATUS.md`
- `docs/development-control/WORK-QUEUE.md`
- `docs/development-control/VERIFICATION-LOG.md`

### Next task
`STAGE5-048` (PLANNED — waiting for user authorization)

---

## Stage 5.11A — Architecture verification corrections

**Date:** 2026-07-28  
**Stage:** 5  
**Status:** COMPLETED

Stage 5.11A completed.

Added:
- negative verification for Order Management domain dependency on Spring;
- prohibition of Object and Map in typed payload contracts;
- negative generic-payload violator test;
- updated Stage 5.10 latest verification result.

STAGE5-047 remains DONE.
STAGE5-048 remains PLANNED.

### Tests added or changed
- Strengthened `orderDomainIsFrameworkFree` (`javax.persistence`, `java.sql`, `org.springframework.jdbc`)
- `orderTypedPayloadDoesNotUseObjectOrMap` ArchUnit rule (fields, constructors, public methods)
- Test-only `DomainDependsOnSpringViolator` (`com.tmp.order.domain`)
- Test-only `GenericMapPayloadViolator` (`com.tmp.order.application.payload`)
- Negative + positive checks in `Stage5OrderManagementArchitectureNegativeTest`

### Verification
| Check | Result |
|---|---|
| tmp-architecture-tests -am test | PASSED |
| tmp-order-management -am test | PASSED |

---

## STAGE5-048 — Full reactor verification

**Date:** 2026-07-28  
**Stage:** 5  
**Status:** DONE

### Command
`mvn -q clean verify` (project root; no packaging profile)

### Environment
- OS: Windows 10 (10.0.19045)
- Java: OpenJDK 21.0.8 (JetBrains JBR)
- Maven: 3.9.9
- Docker: Docker Desktop 4.82.0 / Engine 29.6.1 — available

### Defect found and fixed
- `tmp-bootstrap-app` Failsafe: `PlatformCoreIntegrationIT.registersServicesCapabilitiesAndDeliversEvents`
- Cause: expected capability count remained 4 after Order Management capability registration (actual 5)
- Fix: update expected count and assertion message in `PlatformCoreIntegrationIT.java` (test-only)
- Local gate: `mvn -q -pl tmp-bootstrap-app -am verify` PASSED
- Final full reactor re-run: PASSED

### Packaging
Not executed (`STAGE5-049` not started).

### Next task
`STAGE5-049` (PLANNED — waiting for user authorization)

---

## STAGE5-049 — Packaged application verification

**Date:** 2026-07-28  
**Stage:** 5  
**Status:** DONE

### Command
`mvn -q -Ppackage clean verify` (project root)

### Environment
- OS: Windows 10 (10.0.19045)
- Java: Eclipse Temurin OpenJDK 21.0.11 (full JDK with jpackage)
- Maven: 3.9.9
- Docker: Docker Desktop 4.82.0 / Engine 29.6.1 — available
- jpackage: `${JAVA_HOME}\bin\jpackage.exe` present (`jpackage --version` = 21.0.11)

### Infrastructure note
JetBrains JBR 21 used for earlier Stage 5 work does not ship `jpackage.exe`. Temurin JDK 21.0.11 was installed so `${java.home}/bin/jpackage` required by the `package` profile is available. No packaging configuration changes.

### Result
- Packaging build: BUILD SUCCESS (EXIT_CODE=0)
- PackagingSmokeIT: executed=1, failures=0, errors=0, skipped=0
- Artifact: `dist\jpackage\TMP\TMP.exe`
- Bundled runtime: present (`runtime\release`, `runtime\lib\jvm.cfg`)
- `TMP.cfg`: contains `-Dspring.profiles.active=package` and `org.springframework.boot.loader.launch.JarLauncher`
- Fat jar: `dist\jpackage\TMP\app\tmp-bootstrap-app-0.1.0-SNAPSHOT.jar`
- `application-package.yml`: present at `BOOT-INF/classes/application-package.yml`
- Env-based package config verified in source (`TMP_DB_*`, `TMP_SECURITY_BOOTSTRAP_ADMIN_*`)
- GUI / `TMP.exe` launch: NOT EXECUTED

### Packaging defects
- None in project packaging configuration

### Next task
`STAGE5-050` (PLANNED — waiting for user authorization)

---

## STAGE5-050 — Manual packaged GUI smoke (preparation)

**Date:** 2026-07-28  
**Stage:** 5  
**Status:** IN_PROGRESS — WAITING_USER_RETEST-2
  - `dist\jpackage\TMP\TMP.exe`
  - `dist\jpackage\TMP\runtime\`
  - `dist\jpackage\TMP\app\TMP.cfg`
- Prepared separate Testcontainers-style PostgreSQL smoke DB instructions (container `tmp-stage5-pg`, DB `tmp_gui_stage5`, port `54325`)
- Prepared PowerShell env template for package profile (`TMP_DB_*`, `TMP_SECURITY_BOOTSTRAP_ADMIN_*`)
- Prepared manual checklist sections A–H for user confirmation

### Not done by agent
- `TMP.exe` not launched
- GUI checklist items not marked PASS/FAIL by agent
- Stage 5 not closed
- Stage 6 not started
- Packaging not rebuilt

### Next
Await user PASS/FAIL after Stage 5.11D-FIX-2 retest.

---

## STAGE 5.11D-FIX-2 — Roles UI selection and permission localization

**Date:** 2026-07-30  
**Stage:** 5  
**Status:** DONE (code fixes); STAGE5-050 remains IN_PROGRESS — WAITING_USER_RETEST-2

### Defects fixed

| ID | Issue | Root cause | Fix |
|---|---|---|---|
| DEFECT-5 | Role selection cleared by permission checkbox | `togglePermission` called full `refresh()` → `roleList.setAll()` cleared TableView selection → listener called `select(null)` and wiped `selectedRoleId` before restore | In-place role update without `setAll`; `select(null)` ignored; `clearSelection()` only for explicit clear; restore TableView selection after toggle |
| UI-LOCALIZATION-1 | English permission display names on Roles screen | Capability catalogues used English metadata; existing DB retained English until sync | Russian `displayName` in Order/Security/Sample catalogues; existing `PermissionSynchronizationApplicationService` updates metadata on re-registration |

### Regression tests

- `RoleAdministrationSelectionFxTest` — checkbox ON/OFF keeps TableView selection + selectedRoleId + Update targets selected role
- `RoleAdministrationViewModelTest.togglePermissionKeepsSelectedRoleIdWithoutFullListReplacement`
- Order/Security/Sample Russian displayName tests
- `PermissionSynchronizationPostgresIntegrationIT.resyncUpdatesEnglishDisplayNameToRussianWithoutChangingAssignments`
- `PermissionSynchronizationApplicationServiceTest.synchronizeUpdatesExistingDisplayNameMetadata`

### Packaging

Rebuilt: `mvn -q -Ppackage clean verify` — BUILD SUCCESS; `dist\jpackage\TMP\TMP.exe` present.

### Next

User manual GUI retest for STAGE5-050 (WAITING_USER_RETEST-2).

---

## STAGE 5 — Order Intake MVP planning (documentation only)

**Date:** 2026-07-30  
**Stage:** 5  
**Status:** DONE (documentation + decomposition); implementation NOT STARTED

### Delivered

- Order-Management-Specification → v1.3 (§27 Order Intake MVP; updated Item/Specification attributes)
- ADR-029 Source-neutral Order Intake Boundary
- STAGE-5 Manifest updated (extension order STAGE5-051..057; open commercial DRAFT decision)
- WORK-QUEUE tasks STAGE5-051..057 (NOT STARTED)
- Control docs + blocker STAGE5-INTAKE-COMMERCIAL-DRAFT

### Explicitly not done

- No Java / FXML / CSS / migration / dependency changes
- No parser / import GUI / fixtures implementation
- No TMP.exe launch
- STAGE5-050 not closed; Stage 5 not closed; Stage 6 not started

### Next

1. User completes STAGE5-050 GUI retest-2  
2. Only after STAGE5-050 = DONE may STAGE5-051 start (user authorization still required for extension work)  
3. Commercial DRAFT rule accepted as ADR-030 (blocker RESOLVED)

---

## STAGE 5.11D-FIX-1 — Manual smoke blocker corrections

**Date:** 2026-07-28  
**Stage:** 5  
**Status:** DONE (code fixes); STAGE5-050 remains IN_PROGRESS — WAITING_USER_RETEST

### Defects fixed

| ID | Issue | Root cause | Fix |
|---|---|---|---|
| DEFECT-1 | Create Order button disabled despite `order.order.create` | `OrderListViewModel` is a Spring singleton; `refreshPermissions()` ran only in constructor before login | Call `refreshPermissions()` from `refresh()` on each screen load |
| DEFECT-2 | Role selection cleared on permission checkbox | Checkbox focus cleared `TableView` selection; listener called `select(null)` | Track `selectedRoleId` in ViewModel; restore table selection; non-focusable checkboxes |
| DEFECT-3 | Mojibake in Roles screen messages | Corrupted UTF-8 literals in `RoleAdministrationViewModel` | `RoleAdministrationMessages` with correct Russian UTF-8 strings + status label |
| DEFECT-4 | Duplicate role assignment shows SQL | No application-layer duplicate check before INSERT | `RoleAlreadyAssignedException` + pre-check in `RoleAssignmentApplicationService` |

### Regression tests added

- `OrderListCreatePermissionTest`, `OrderListControllerFxTest`, `OrderListPermissionBootstrapIT`
- `RoleAdministrationSelectionFxTest`, `RoleAdministrationViewModelTest` (UTF-8 message)
- `RoleAssignmentApplicationServiceTest.duplicateAssignmentIsRejectedWithoutSecondRow`
- `SecurityEndToEndPostgresIntegrationIT.duplicateRoleAssignmentDoesNotInsertSecondRowOrLeakSql`

### Packaging

Rebuilt: `mvn -q -Ppackage clean verify` — BUILD SUCCESS; `dist\jpackage\TMP\TMP.exe` present.

### Next

User manual GUI retest for STAGE5-050.

---

## STAGE5-051 — Order Item and Specification Contracts

**Date:** 2026-07-30  
**Stage:** 5  
**Status:** DONE

### Summary

Order Intake contract alignment in `tmp-order-management`: `externalPositionNumber` on Item; `OrderedQuantity` as sole `productQuantity` (whole number > 0); `SpecificationLine` with `color`, `lengthMm`, `lineQuantity` (removed `consumptionNorm`); incomplete commercial DRAFT per ADR-030; `ORDER_APPROVE` lists missing mandatory fields.

### Key deliverables

- Domain: `ItemCommercialData.externalPositionNumber`, `OrderCommercialData` nullable draft fields + `missingMandatoryFieldsForApproval()`, `CommercialPlaceholderValidator`.
- API/DTO/Query/UI payload contracts updated across layers.
- Flyway `V9__order_intake_contracts.sql` (nullable order commercial columns, spec line reshape, payload tables).
- Tests: `OrderIntakeContractsTest`, `OrderIntakeContractsFlywayTest`, updated processor/persistence suites.

### Verification

`mvn -q -pl tmp-order-management -am test` — PASS (255 tests, 0 skipped).  
`mvn -q -pl tmp-order-management -am verify` — PASS.

### Fix pass (2026-07-30)

**Status:** DONE

**Defects addressed:**

1. **Query API incomplete DRAFT (ADR-030):** `OrderDto` and `OrderSummaryDto` no longer require non-null `customerName` / `direction` / `currency`; incomplete DRAFT orders readable via `getOrder` and search. `ORDER_APPROVE` gate unchanged.
2. **V10 constraints:** `V10__order_intake_constraints.sql` — pre-flight fractional check; `NUMERIC(19,6)` alignment on payload quantity columns; whole-number CHECK on `ordered_quantity` in revisions and payload tables.

**Key files:** `OrderDto.java`, `OrderSummaryDto.java`, `V10__order_intake_constraints.sql`, `OrderQueryApiContractTest`, `JdbcOrderQueryReadAdapterIT`, `OrderIntakeConstraintsFlywayTest`.

**Removed:** `docs/Input/Test 25062026.stxt` (unused sample).

**Verification:** `mvn -q -pl tmp-order-management test` — PASS (264); `mvn -q -pl tmp-order-management verify` — PASS (264 + 57 IT); `Stage5OrderManagementArchitectureTest` — PASS (24).

### Next

`STAGE5-052` Manual Entry UI — NOT STARTED (await user authorization).

---

## STAGE5-052 — Manual Entry UI

**Date:** 2026-07-30  
**Stage:** 5  
**Status:** DONE

### Summary

Completed manual entry MVP fields in existing Order Item and Specification JavaFX editors, aligned to STAGE5-051 contracts: `externalPositionNumber`, `productQuantity` (OrderedQuantity), `materialCode`, `materialName`, `color`, `lengthMm`, `lineQuantity`, `unitOfMeasure`.

### Key deliverables

- Extended UI read contract: `OrderItemEditorSnapshot.externalPositionNumber` + mapping in `DefaultOrderItemEditorQueryService`.
- Order Item editor (`tmp-ui-shell`): new field "Внешний номер позиции", label "Количество изделий", local integer validation `> 0` with Russian field-specific messages, reload mapping of saved value.
- Specification editor (`tmp-ui-shell`): removed `consumptionNorm`/legacy quantity UI, introduced `color` (nullable), `lengthMm` (nullable + `>0` when present), `lineQuantity` (`>0`), table columns and edit form in Russian.
- Draft/Approved behavior preserved: Draft editable, Approved read-only via existing flags/permission pattern; no repository calls in controller/view model.
- Mapping preserves `lineQuantity` as-is; no multiplication by product quantity in save or display path.

### Tests updated

- `tmp-order-management`:
  - `OrderItemEditorSnapshotTest` (new): value/null behavior for `externalPositionNumber`.
  - `DefaultOrderItemDocumentUiServiceTest`: query mapping includes `externalPositionNumber`, nullable pass-through.
- `tmp-ui-shell`:
  - `OrderItemEditorViewModelTest`: external position mapping/save/null handling, quantity validation cases.
  - `OrderItemSpecificationEditorViewModelTest`: nullable color/length mapping, line/length validation, line quantity non-multiplication.
  - `OrderItemListViewModelTest`: adjusted `OrderItemDto.of(...)` invocation to STAGE5-051 signature.

### Boundaries

- No domain model changes.
- No persistence/Flyway changes.
- No import/STXT/Firebird implementation.
- No Stage 6 work.

---

## STAGE5-052 — Manual Entry UI (fix pass)

**Date:** 2026-07-31  
**Stage:** 5  
**Status:** DONE

### Summary

Closed review gaps for STAGE5-052 without starting STAGE5-053: local `orderedQuantity` validation in the specification editor, removal of legacy consumption-norm UI aliases, default unit «шт», and real Controller FX scenarios beyond FXML load.

### Changes

- Shared UI helper `ProductQuantityUiValidation` used by Order Item and Specification editors.
- `OrderItemSpecificationEditorViewModel.saveDraft()` validates product quantity before `beginRevisionUpdate` / `saveRevisionUpdateDraft`.
- Removed `editConsumptionNormProperty()` and `editQuantityProperty()`; public accessor is `editLineQuantityProperty()`.
- Default unit of measure for a new line form: `SpecificationLineRow.DEFAULT_UNIT_OF_MEASURE` = «шт» (reset after add/clear; existing row unit preserved).
- Expanded ViewModel and Controller FX tests for validation, DRAFT/APPROVED, null display, and document-service call/no-call paths.

### Boundaries

- No domain / persistence / Flyway changes.
- No import / STXT / Firebird.
- STAGE5-053 not started.
- Git not executed by agent.

---

## STAGE5-052A — Imported Draft Item Commercial Contract

**Date:** 2026-07-31  
**Stage:** 5  
**Status:** DONE

### Summary

Extended ADR-030 incomplete DRAFT to Order Item commercial fields (`productCode`, `name`) so Order Intake can create DRAFT positions without inventing placeholders. Completeness is enforced at `ORDER_ITEM_REVISION_APPROVE` with Russian missing-field labels.

### Key deliverables

- Domain: `ItemCommercialData` nullable `productCode`/`name`, blank→null, placeholder rejection, `missingMandatoryFieldsForApproval()`.
- `OrderItem.approveDraftRevision` rejects incomplete commercial data before DRAFT→ACTIVE.
- Contracts: `OrderItemCommercialDraft`, `OrderItemDto`, `OrderItemEditorSnapshot`, UI/document mapping null-safe.
- Persistence JDBC null mapping; Flyway `V11__order_item_incomplete_draft_contract.sql`.
- Minimal UI: empty fields for null productCode/name; fill via document flow.

### Fix pass (2026-07-31)

- Bug: `JdbcOrderQueryReadAdapter.findOrderItem` SELECT omitted `external_position_number` while shared `mapOrderItem` read it → SQLException on single-item read.
- Fix: added `external_position_number` to `findOrderItem` SELECT (same columns/mapping as `findOrderItems`); no separate mapper; no new Flyway migration.
- JDBC ITs: Query API incomplete DRAFT (`findOrderItem`/`findOrderItems`, null externalPositionNumber, complete regression); aggregate round-trip; create/update payload round-trip — all via real adapters, not in-memory DTO-only construction.
- Docs: ADR header Version 1.6; CANCELLED may retain incomplete DRAFT state (not editable); ACTIVE always complete; CONTEXT-MAP V11/V12.

### Boundaries

- No Import Core / STXT / import metadata / Firebird.
- STAGE5-053 not started.
- Stage 6 not started.
- Git not executed by agent.

---

## STAGE6-001 — Warehouse Module Foundation

**Date:** 2026-08-06  
**Stage:** 6  
**Status:** DONE

### Summary

Created the initial `tmp-warehouse` module foundation and connected it to the root Maven reactor without implementing Warehouse business behavior.

### Key deliverables

- Added `tmp-warehouse` to root `pom.xml` modules list and dependencyManagement.
- Created `tmp-warehouse/pom.xml` as a standalone Stage 6 module.
- Created package boundaries in `com.tmp.warehouse`:
  - `domain`
  - `application`
  - `api`
  - `infrastructure`
- Added `package-info.java` markers only; no domain entities, no API implementation, no persistence tables.

### Boundaries

- No Warehouse business logic implemented.
- No Warehouse domain entities created.
- No DB tables/migrations created.
- No API endpoints/handlers implemented.
- No Production/Cutting/Order Management internals changed.
- Git commands not executed by agent.

### Build verification unblock

- Resolved environment blocker by running verification with local Maven binary:
  `C:\Program Files\JetBrains\IntelliJIdea2025.2\plugins\maven\lib\maven3\bin\mvn.cmd`.

---

## STAGE6-002 — Warehouse Domain Model

**Date:** 2026-08-07  
**Stage:** 6  
**Status:** DONE

### Summary

Implemented Warehouse domain model in `com.tmp.warehouse.domain` only: warehouse/cell stock ownership, operation write-path for stock changes, and immutable movement history. No persistence, API, services or Material Master.

### Key deliverables

- Entities: `Warehouse`, `StorageCell`, `StockPosition`, `WarehouseOperation`, `WarehouseMovement`
- Supporting types: IDs, `MaterialReference`, `StockQuantity`, `StockState`, `WarehouseOperationType`, `InvalidWarehouseStateException`
- Domain unit tests (18) covering code/reference invariants, stock states, operation-only mutation path, movement immutability

### Invariants fixed in domain

- Warehouse/StorageCell code mandatory; warehouse may be inactive; cell belongs to warehouse
- Stock states only `AVAILABLE` / `IN_TRANSIT` / `BLOCKED` (no `RESERVED`)
- Non-negative quantity
- `StockPosition.applyChange` package-private; public write collaborator is `WarehouseOperation`
- `WarehouseMovement` immutable (no public mutators)
- `WarehouseOperation.describe` creates description without executing Receipt/Move/Transfer flows

### Boundaries

- Only domain layer
- No repositories/services/controllers/REST/migrations
- No Material Master / Batch / FIFO / FEFO / reservation stock state
- No Spring / DB / UI dependencies in domain
- Git commands not executed by agent.

---

## STAGE7-004B — SpecificationId Stability Fix

**Date:** 2026-08-19
**Status:** DONE

### Problem

V24 migration used `md5(...)::uuid` to populate `specification_id`, while Java uses `UUID.nameUUIDFromBytes()` (UUID v3). These are NOT equivalent: UUID v3 sets version nibble to `3` and variant bits to `10`, while raw `md5()::uuid` does not. This breaks the SpecificationId stability invariant — a migrated row would get a different SpecificationId upon next Java save.

### Solution

1. **V25 migration** (`V25__fix_specification_id_uuid_v3.sql`): recalculates all `specification_id` values using SQL that replicates UUID v3 bit manipulation (version=3 at byte 6, variant=IETF at byte 8), matching Java's `UUID.nameUUIDFromBytes()` exactly.
2. **`SpecificationIdMigrationConsistencyIT`**: two integration tests with Testcontainers PostgreSQL:
   - `migrationAndJavaProduceSameSpecificationId` — verifies the SQL UUID v3 formula matches Java for the same input.
   - `migrationThenJavaRederivationProducesSameId` — verifies stability: after migration, Java re-derivation produces the same UUID.
3. **Flyway version assertions updated** in `OrderImportMetadataFlywayTest` (24→25) and `OrderIntakeFlywayBootstrapIT` (14→25).

### Files changed

- `tmp-order-management/src/main/resources/db/migration/V25__fix_specification_id_uuid_v3.sql` (NEW)
- `tmp-order-management/src/test/java/com/tmp/order/persistence/SpecificationIdMigrationConsistencyIT.java` (NEW)
- `tmp-order-management/src/test/java/com/tmp/order/persistence/OrderImportMetadataFlywayTest.java` (version assertion fix)
- `tmp-order-management/src/test/java/com/tmp/order/persistence/OrderIntakeFlywayBootstrapIT.java` (version assertion fix)

### Invariant established

One canonical SpecificationId algorithm: Java `UUID.nameUUIDFromBytes()`. Migration V25 aligns DB data. No second independent implementation exists.

---

## STAGE7-005 — Production Foundation (Specification Reference Freeze)

**Date:** 2026-08-20
**Status:** DONE

### Architecture decision: reference-only, no content snapshot

Per Production Spec §127–134 and OM Spec v1.10: specifications addressed by `SpecificationId` are immutable in Order Management. Production **does not copy** specification content. `ProductionFoundation` stores only the stable `SpecificationId` reference + source order item + freeze timestamp. Material lines are resolved on demand via `getSpecificationById(frozenSpecificationId)`.

### Domain

- **`ProductionFoundation`**: immutable value object (`specificationId`, `sourceOrderId`, `sourceOrderItemId`, `frozenAt`); `freeze()` at Launch only; `restore()` for persistence rehydration.
- **`CuttingPlanLinks`**: empty extension point for STAGE7-008 (0..N cutting plan references per material).
- **`ProductionItemState`**: embeds `ProductionFoundation`; all transitions preserve foundation unchanged.

### Application

- **`OrderSpecificationQueryPort`** + **`DefaultOrderSpecificationQueryAdapter`**: wraps OM `OrderQueryService` public API.
- **`ProductionLaunchService`**: calls `resolveCurrentForLaunch()` exactly once; creates `ProductionFoundation`; Launch document is sole freeze point.
- **`ProductionFoundationQueryService`**: post-launch reads via `resolveById()` only; exposes `materialLines()` for future Material Check/Transfer/Release.
- **`LaunchProductionCommand`**: no longer accepts `specificationId` from caller — resolved from OM at Launch.

### Persistence

- No schema migration. `specification_id` + `created_at` map to foundation reference + `frozenAt`.
- Repository persists/restores only; no foundation computation.

### Tests

- Unit: `ProductionFoundationTest`, `ProductionFoundationQueryServiceTest`, `ProductionLaunchServiceTest`, updated `ProductionItemStateTest`.
- Contract: `ProductionFoundationFreezeContractTest` (new revision does not affect frozen foundation).
- Integration: `JdbcProductionItemStateRepositoryTest` (foundation round-trip).
- Architecture: 3 new ArchUnit rules in `Stage7ProductionArchitectureTest`.

### Verification

- `mvn verify` — BUILD SUCCESS (all modules).

---

## STAGE-3.5.16 — 1C Supplier Order XLSX Parser (Warehouse Receipt)

**Date:** 2026-12-21
**Status:** **CLOSED**

### Summary

- Standalone parser in `tmp-ui-shell` for 1C «Заказ поставщику» XLSX (Apache POI); maps rows to `SupplierOrderXlsxImportLine` without Warehouse API, UI or DB access.
- Column detection by headers («Артикул», «Товары (работы, услуги)», «Количество») and merged-cell span for quantity/unit; no hardcoded column letters.
- Name/color split from trailing parenthesized suffix; `UnitOfMeasure.requireCode` and `DecimalQuantityParser.parsePositive`; Russian `IllegalArgumentException` messages with Excel row numbers.

### Files

- `pom.xml` — `poi.version` 5.3.0 + `dependencyManagement` `poi-ooxml`
- `tmp-ui-shell/pom.xml` — `poi-ooxml`
- `OneCSupplierOrderXlsxParser.java`, `SupplierOrderXlsxImportLine.java`
- `OneCSupplierOrderXlsxParserTest.java`, `onec-supplier-order-fixture.xlsx` (synthetic)

### Verification

- `mvn -pl :tmp-ui-shell -Dtest=OneCSupplierOrderXlsxParserTest test` — PASS (10 tests)
- `git diff --check` — PASS (after WORK-QUEUE whitespace cleanup)

### Product acceptance (closure)

- PO принимает **STAGE-3.5.16** (2026-12-21) как часть сквозного импорта вместе с **STAGE-3.5.17** (GUI **PASS**).

### Git

- Branch `master`, HEAD `f63b08663d9587c669d30d82549b864df2f661be` (uncommitted working tree). No commit / no push.

---

## STAGE-3.5.17 — Receipt Dialog Excel Import (Warehouse Receipt)

**Date:** 2026-12-21
**Status:** **CLOSED** — automated DONE + **ручная GUI-приёмка PO PASS** (2026-12-21)

### Summary

- Secondary button **«Импорт из Excel»** next to **«Добавить строку»** in `WarehouseReceiptDialogSupport`; `FileChooser` filter `*.xlsx`; test hook `setExcelFileChooserOpenerForTest`.
- Full-file parse via `OneCSupplierOrderXlsxParser` before any table mutation; placeholder row replaced when alone and empty; otherwise append; warehouse/cell left unset; `requireSubmission` / `executeReceipt` unchanged (import only from dialog support).

### Files

- `WarehouseReceiptDialogSupport.java` — UI button, import pipeline, `ReceiptDialogRow.isInitialPlaceholder()`
- `WarehouseReceiptDialogSupportTest.java` — import mapping, append, errors, cancel, validation

### Verification

- `mvn -pl :tmp-ui-shell -Dtest=WarehouseReceiptDialogSupportTest,OneCSupplierOrderXlsxParserTest test` — PASS (16 + 14 tests)
- `git diff --check` — PASS
- Packaging: `mvn -pl :tmp-bootstrap-app -am install -DskipTests` PASS; `pre-integration-test -Ppackage` blocked by existing `dist/jpackage/TMP` after `copy-jpackage-launchers` ordering — **manual `jpackage` + overlay** refreshed `dist/jpackage/TMP/TMP.exe` (453632 bytes)
- Pilot launch `scripts/pilot/run-tmp-pilot.ps1` — PID started; Flyway disabled; DB `tmp_pilot` @ `localhost:55432`

### Product acceptance

- PO **PASS** по полному ручному GUI-чеклисту (2026-12-21): кнопка «Импорт из Excel», импорт/append, ошибки и отмена FileChooser, редактирование, валидация склад/ячейка.

### Follow-up (not started)

- (none — **PKG-JPACKAGE-001** DONE 2026-12-21)

### Git

- Branch `master`, HEAD `f63b08663d9587c669d30d82549b864df2f661be` (uncommitted). No commit / no push.

---

## PKG-JPACKAGE-001 — `-Ppackage` jpackage lifecycle ordering

**Date:** 2026-12-21
**Status:** **DONE**

### Summary

- Устранён дефект: при двух объявлениях `maven-antrun-plugin` в profile `package` Maven выполнял `copy-jpackage-launchers` **до** `jpackage-app-image`, создавая `dist/jpackage/TMP` и ломая повторную сборку.
- Один `maven-antrun-plugin`: `clean-jpackage-output` (@ `package`) + атомарный `jpackage-app-image` (@ `pre-integration-test`: очистка `dist/jpackage` → staging fat JAR → `jpackage` → overlay лаунчеров → prune legacy scripts).
- Удалён `taskkill` из prepare (автозавершение TMP не используется).
- Удалён `exec-maven-plugin` для jpackage (порядок шагов в одном ant-target).

### Files

- `tmp-bootstrap-app/pom.xml` (profile `package` only)

### Verification

- `mvn -pl :tmp-bootstrap-app -am install -DskipTests` — PASS
- `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests` — PASS (run 1 + run 2 при существующем `dist/jpackage/TMP`)
- `git diff --check` (pom) — PASS
- `dist/jpackage/TMP/TMP.exe` 453632 bytes; overlay `Start-TMP.cmd` / `Start-TMP-Host.ps1`; `app/` fat JAR ~47.6 MB; `runtime/` present
- Pilot: `Start-TMP.cmd` → Hikari sessions к `tmp_pilot` @ `localhost:55432` (11 connections `tmp_pilot_app`); TMP оставлен запущенным PO

### Git

- Branch `master`, HEAD `f63b08663d9587c669d30d82549b864df2f661be` (uncommitted). No commit / no push.

