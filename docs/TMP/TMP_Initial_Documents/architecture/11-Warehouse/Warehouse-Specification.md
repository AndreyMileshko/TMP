# Warehouse Specification

**Document ID:** TMP-SPEC-011  
**Status:** Accepted  
**Version:** 1.25

---

# 1. Назначение

Warehouse — функциональная область TOP Manufacturing Platform (TMP), отвечающая только за складское состояние материалов.

Warehouse является единственным владельцем:

- `Warehouse`;
- `Storage Cell`;
- `Stock Position`;
- `Warehouse Operation`;
- `Warehouse Movement`.
- `Warehouse Demand` (operational warehouse need accepted from Production; ADR-038).

Warehouse не рассчитывает производственную потребность и не определяет состав изделия.

Warehouse **не** заменяется operational UX/document layer Stage 3.5: новый workflow работает **над** существующим inventory foundation (ADR-037).

---

# 2. Границы ответственности

## 2.1 Warehouse отвечает за

- регистрацию и контроль текущих складских остатков;
- внутренние и межскладские перемещения;
- операции поступления, списания, корректировки, инвентаризации;
- информационное резервирование;
- проверку доступности материалов;
- ведение истории изменений (`Warehouse Movement`);
- User↔Warehouse responsibility (many-to-many) и operational transfer document/workflow (ADR-037);
- automatic source warehouse routing по AVAILABLE для production requirements;
- Warehouse task / operational inbox projection (не generic Messenger).

## 2.2 Warehouse не отвечает за

- заказы клиентов;
- позиции заказов;
- редакции;
- спецификации изделий;
- расчет производственной потребности;
- определение бизнес-причины складской операции;
- закупки, поставщиков, цены;
- material→warehouse mapping в справочнике материалов;
- матрицу разрешённых направлений warehouse→warehouse.

---

# 3. Взаимодействие с Order Management

Order Management отвечает за:

- `Order`;
- `Order Item`;
- `Revision`;
- `Specification`.

Specification является источником информации о необходимых материалах.

Пример Specification Line (минимальный состав для Warehouse):

- `materialCode`;
- `materialName`;
- `color`;
- `unitOfMeasure`;
- `length`;
- `quantity`.

Warehouse использует эти данные для выполнения складских операций и не изменяет данные спецификации.

---

# 4. Материалы и Material Mapping

Материалы определяются через данные спецификации Order Management.

Для нормализации входящих данных используется `Material Mapping`.

`Material Mapping` используется для сопоставления различных представлений одного материала.

Пример:

```text
Вход из расчётной программы: "Профиль VEKA 103.211 Белый"
TMP:                         "VEKA 103.211 WHITE"
```

Правила:

- настройка сопоставления выполняется пользователем;
- Warehouse не отвечает за сопоставление;
- сопоставление не является складской операцией;
- отсутствие сопоставления не блокирует импорт.

Каталог цветов TMP и сопоставление цветов СО7 принадлежат Capability Reference Data (ADR-039, TMP-SPEC-015). Warehouse не читает каталог цветов и не зависит от Reference Data; цвет в материальной идентичности остаётся итоговой строкой спецификации, сравнение — точное (после `trim`), без изменений. Справочные и разовые цвета проходят приёмку, Demand, перемещения и историю одинаково, без дополнительных складских шагов.

**Запрещено** вводить постоянную конфигурацию:

- Material → Main Warehouse;
- Material → Supply Warehouse;
- Material Group → Warehouse;
- любой иной material→warehouse mapping в справочнике.

Один материал физически может одновременно находиться на нескольких складах, в нескольких ячейках, в `IN_TRANSIT` — это нормально (ADR-037).

---

# 5. Складская модель хранения

Базовая модель:

```text
Warehouse
   ↓
Storage Cell
   ↓
Stock Position
```

`Stock Position` — текущее состояние остатка.

`Warehouse Movement` — неизменяемая история изменений.

---

# 6. Stock Position

## 6.1 Определение

`Stock Position` определяется комбинацией:

`Warehouse + Storage Cell + Material + Stock State + Quantity`

`Stock Position` не хранит историю изменений.

## 6.2 Правила

- создаётся и изменяется только через `Warehouse Operation`;
- прямое изменение `Stock Position` запрещено;
- отрицательное количество запрещено;
- каждое изменение состояния или количества фиксируется `Warehouse Movement`.

---

# 7. Stock State

В версии 1.0 используется упрощённый набор состояний:

- `AVAILABLE`;
- `IN_TRANSIT`;
- `BLOCKED`.

Состояние `SCRAPPED` допускается только для внутренних операций списания/утилизации, если это требуется.

Состояние `RESERVED` не используется.

---

# 8. Резервирование

Резервирование в версии 1.0 — информационная связь, а не изменение складского состояния.

Reservation:

- не изменяет `Stock Position`;
- не изменяет количество;
- не создаёт `Warehouse Movement`;
- не создаёт `Stock State = RESERVED`.

Хранится как связь:

`Material + Order / Production Demand + Quantity`

Отдельный процесс снятия резерва в версии 1.0 не реализуется.

---

# 9. Warehouse Movement

`Warehouse Movement`:

- неизменяем;
- не удаляется;
- создаётся при изменении складского состояния и/или количества;
- при создании складской операцией сохраняет обязательную ссылку на `Warehouse Operation` (`operation_id`, кардинальность 1:N: одна операция — одно или несколько движений);
- исторические движения без ссылки допустимы; автоматическое восстановление связи не выполняется.

Используется для:

- истории;
- аудита;
- восстановления последовательности операций.

---

# 10. Warehouse Operation

Все изменения склада выполняются только через `Warehouse Operation`.

`Warehouse Operation`:

- проверяет возможность операции;
- выполняет изменение;
- создаёт `Warehouse Movement`;
- обновляет `Stock Position`.

Прямое изменение `Stock Position` запрещено.

---

# 11. Операции версии 1.0

В версии 1.0 поддерживаются:

- `Receipt`;
- `Move`;
- `Transfer`;
- `Reservation` (информационная);
- `Consumption`;
- `Adjustment`;
- `Inventory`.

Сложные процессы версии >1.0 в этот документ не входят.

---

# 12. Поступление (Receipt)

`Receipt` увеличивает остаток.

Warehouse отвечает за:

- регистрацию факта поступления;
- создание движения;
- изменение `Stock Position`.

Warehouse не отвечает за:

- поставщика;
- закупку;
- цену.

---

# 13. Перемещения

## 13.1 Внутреннее перемещение

```text
Storage Cell A
      ↓
Storage Cell B
```

Количество не изменяется.

## 13.2 Межскладское перемещение

```text
AVAILABLE
    ↓
IN_TRANSIT
    ↓
AVAILABLE
```

Два этапа:

1. Отправка;
2. Получение.

Количество Transfer должно быть строго больше нуля. `StockQuantity` по-прежнему допускает ноль как значение остатка; ноль запрещён именно для операции Transfer.

Один успешно завершённый `TRANSFER_SEND` имеет 0..1 успешный `TRANSFER_RECEIVE` (exactly-once receive). Повторное получение того же send не создаёт Movement и не изменяет Stock Position.

Логический статус Transfer для Query API:

- `DRAFT` — заявка создана, stock не изменён;
- `SENT` — send выполнен (`AVAILABLE` → `IN_TRANSIT`);
- `RECEIVED` — receive выполнен (`IN_TRANSIT` → destination `AVAILABLE`).

Дополнительные operational statuses (reject / continuation NEW и т.п.) уточняются на implementation step; минимум ADR-037 обязателен.

### 13.2.1 Execution layer vs operational document layer

Warehouse **сохраняет** line-operation execution:

- одна `Warehouse Operation` — одна строка материала;
- `Warehouse Movement` — immutable fact;
- Stock Position изменяется только через Operation.

Над этим ядром появляется **Warehouse-owned** operational Transfer document/workflow (ADR-037):

```text
Transfer Document
  → lines
  → Warehouse Operations
  → immutable Movements
  → Stock Positions
```

Пользовательское перемещение может содержать несколько материалов. Группировка multi-line — ответственность Warehouse operational layer, **не** второй inventory engine и **не** Production-owned stock model.

### 13.2.2 Source / destination cells

После automatic выбора source warehouse TMP предлагает кладовщику source StorageCell allocations (подсказка); кладовщик может изменить allocations до фактической передачи.

Отправитель выбирает destination **warehouse**; destination **cells** выбирает получатель при приёмке.

### 13.2.3 Partial receive, shortfall continuation, reject

- accepted quantity не может превышать sent quantity;
- partial receive поддерживается архитектурно (точная state machine — DEFERRED);
- shortfall → новое связанное continuation transfer (тот же source/destination, NEW/draft, parent/origin); stock уменьшается только при реальной последующей передаче; исходный проведённый факт не переписывается;
- модель `SPLIT` / replacement document (бывший ADR-014) **не** используется;
- reject требует обязательной причины; основное действие отправителя — «Вернуть материалы на склад» (не reverse-transfer UX); default return cells = исходные source cells с возможностью override;
- receipt-reject dialog includes checkbox «Повторная подача материалов требуется» (default **CHECKED**). CHECKED preserves current Demand/supply-task behavior after reject+return. UNCHECKED waives resupply only for quantities attributable to the rejected Transfer via persisted Demand↔Transfer links (ADR-038 amendment — optional resupply waiver). Material RETURN remains a separate existing task/transaction; waiver does not mutate stock.

### 13.2.4 Directions

Матрица разрешённых направлений warehouse→warehouse **не** вводится. При RBAC + responsibility за source допустим transfer на любой существующий destination warehouse.

---

# 14. Списание (Consumption)

`Consumption` уменьшает остаток.

Production определяет:

- что списывать;
- сколько списывать (**фактическое** количество из Production Release plan/fact);
- opaque origin metadata for Production-triggered consumption (P1-4): source document type/id/number and attributed customer order number(s).

Warehouse выполняет операцию и фиксирует результат в `Warehouse Movement`. Optional origin metadata is persisted on the Warehouse operation at consume time (same ACID transaction as stock mutation) and projected in History «Основание». Warehouse does **not** validate the referenced Production document, does **not** look up Order Management, and does **not** use origin for stock accounting or authorization.

Attribution rules:

- Production Release API is single-order (`sourceOrderId`); multi-order UI workflows call release once per order, so each consumption is attributed to exactly that order’s number.
- Shared multi-order consumption is not produced by current architecture; if it ever is, origin must list **all** contributing order numbers — never an arbitrary first order.
- Legacy CONSUMPTION rows without origin remain valid; History shows «—».

Списание материалов для выпуска изделий допускается только со склада производства.

Отрицательные остатки запрещены. При недостатке материала операция Consumption не проводится.

Persistence (Flyway V55): nullable `origin_document_type`, `origin_document_id`, `origin_document_number`, `origin_order_numbers` (JSON array TEXT) on `warehouse.warehouse_operations`. No cross-module FK.

---

# 15. Интеграция с Production

## 15.1 TARGET Stage 3.5 contract (ADR-037)

Production:

- формирует Material Requirement (Order / selected items / Specifications → aggregated quantities);
- до Submit мастер может редактировать итоговое требование (без dual calculated/requested model и без recommendation formula в target);
- после Submit передаёт **финальное** требование в Warehouse;
- не выбирает source warehouse;
- не владеет Stock Position / Warehouse Movement / Warehouse Operation;
- не обращается напрямую к Warehouse Demand tables/repository.

Warehouse:

- остаётся владельцем Transfer / Consumption documents, Stock Position и operational transfer workflow;
- владеет **Warehouse Demand** — operational warehouse need, принятая от Production (ADR-038);
- выполняет **automatic source warehouse routing** по AVAILABLE (исключая destination);
- при необходимости создаёт несколько internal Warehouse tasks / transfer documents из одного требования / Demand;
- предлагает source cell allocations; receive с destination cells выполняет получатель;
- выполняет send (`AVAILABLE` → `IN_TRANSIT`) и receive (`IN_TRANSIT` → destination `AVAILABLE`);
- проверяет наличие и выполняет Consumption;
- не рассчитывает производственную потребность;
- не изменяет производственное состояние Production;
- не обращается к Production tables.

### 15.1.1 Warehouse Demand foundation (ADR-038 / B3B-1)

Warehouse Demand — отдельный Warehouse-owned aggregate относительно Production Material Requirement и относительно Transfer.

- **Demand ≠ Transfer.** Transfer — конкретное физическое перемещение. Demand может существовать с 0, 1 или N Transfer lines.
- Snapshot identity: Demand хранит immutable snapshot specification-данных на момент acceptance (`materialCode`, `materialName`, `color`, `unitOfMeasure`, `lengthMm`, `requiredQuantity`) плюс opaque `sourceMaterialRequirementId` / `sourceMaterialRequirementLineId` (без PostgreSQL FK в Production).
- `materialReferenceId` nullable: Demand может существовать без MaterialReference; auto-create / resolver — вне foundation.
- `lengthMm` сохраняется в snapshot как information only; **не** входит в текущий MaterialReference matching key (`article/materialCode` + `color` + canonical UoM).
- Status / `receivedQuantity` **не** persistятся как source of truth; future statuses derived. Terminal whole-Demand cancellation metadata — только на header (`cancelledAt` / `cancelledBy`).
- `waitingReason` — attribute на line (`MATERIAL_UNMATCHED` / `MATERIAL_AMBIGUOUS` / `NO_AVAILABLE_STOCK` / `ROUTING_DEFERRED`), не business status.
- Demand line ↔ Transfer line links: 0..N; duplicate link к одному Transfer line запрещён.
- Нет Material Catalog / Color Catalog / Procurement / нового reference-data subsystem **в составе Warehouse**. Каталог цветов Reference Data (ADR-039) находится вне Warehouse; Warehouse его не использует.

Foundation (B3B-1) не подключает Production Submit, не создаёт Transfer из Demand и не меняет receive/routing/cancellation flows.

### 15.1.2 Warehouse Demand acceptance + initial routing (ADR-038 / B3B-2)

- Production вызывает только `WarehouseDemandCommandApi.acceptProductionDemand` (не repository / не infrastructure).
- Warehouse всегда принимает Demand для корректно описанных materials; `materialReferenceId` hint from Production is not trusted blindly — Warehouse re-resolves via article/color/canonical UoM (`lengthMm` ignored for matching).
- Resolution outcomes: zero → `MATERIAL_UNMATCHED`; one → continue routing; multiple → `MATERIAL_AMBIGUOUS` (no arbitrary pick). Business outcomes do not throw.
- Initial routing reuses `MaterialSourceRoutingService`. Positive AVAILABLE → Transfer DRAFT + DemandTransferLink (`linkedQuantity` = full demand-line qty). Zero AVAILABLE → `NO_AVAILABLE_STOCK`, no Transfer. Partial stock → full demand qty Transfer (Stage 3.5.7 shortfall later).
- Mixed Demand (routed + waiting lines) is one accepted Demand; line business outcomes do not roll back siblings.
- Idempotent by `sourceMaterialRequirementId`; payload mismatch → conflict exception.
- No Demand UI / retryDemandRouting / receive-fulfillment / Demand cancellation / reservation / Material Catalog in B3B-2.

### 15.1.3 Warehouse Demand fulfillment derivation + query (ADR-038 / B3B-3A + optional resupply waiver)

- `requiredQuantity` — Demand snapshot fact.
- `receivedQuantity` — **derived** from settled physical receipts: sum of `warehouse.transfer_receipt_settlement_item.quantity` for Demand-linked Transfer lines received at the Demand destination warehouse. Not a mutable Demand counter.
- `waivedQuantity` — **derived** from Warehouse-owned resupply-waiver ledger rows for the Demand line (sum of durable waiver events). Not a free-standing mutable counter and **not** physical receipt. Waived quantity must never be presented as fulfilled receipt.
- Outstanding supply obligation: `remainingQuantity = max(0, requiredQuantity − receivedQuantity − waivedQuantity)`.
- `linkedQuantity` on `DemandTransferLink` — quantity associated with the **corresponding Transfer line** (lifecycle snapshot of that line association). It is **not** authoritative fulfilled quantity and **must not** be blindly summed across links to compute outstanding Demand. It **is** the authoritative attribution quantity when waiving resupply for a fully rejected Transfer (see §15.1.6). SEND SHORTFALL that shrinks a retained Transfer line must synchronize that parent link's `linkedQuantity` to the reduced line quantity in the same transaction; the continuation link uses the continuation line quantity. RECEIVE_SHORTFALL is distinct: the parent Transfer line remains the fully sent quantity, so the parent `linkedQuantity` is not reduced when only part of the shipment is accepted — remaining obligation moves to the RECEIVE_SHORTFALL continuation / return settlement path. Do not impose `SUM(linkedQuantity) = requiredQuantity` as a universal invariant.
- Line/header derived status: `WAITING_FOR_SUPPLY` / `IN_FULFILLMENT` / `FULFILLED` / `RESUPPLY_WAIVED` / `CANCELLED` (precedence in §15.1.6).
- ACTIVE Transfer for Demand: Document `DRAFT`, or Document `POSTED` + settlement `AWAITING_RECEIPT`. Terminal: `RETURN_PENDING`, `SETTLED` / `CLOSED`, reject/return settled states.
- SHORTFALL and RECEIVE_SHORTFALL continuation Transfer lines inherit DemandTransferLink from the parent line (same Demand line) atomically inside the existing send/receive transaction when a parent Demand link exists. Legacy Transfers without links unchanged. Returns / rejects are not positive fulfillment; receive-then-return does not reopen or decrement historical Demand fulfillment in B3B-3A. Optional resupply waiver (unchecked checkbox) is a separate durable Demand-line obligation reduction attributable only via DemandTransferLinks of the rejected Transfer.
- Public read API: `WarehouseDemandQueryApi.getDemand` / `getDemandBySourceMaterialRequirementId` — immutable views; no Production dependency; no CRUD; no Demand UI in this phase.
- B3B-3A baseline: no Demand cancellation command / Production cancellation hook. Optional resupply waiver is specified in §15.1.6 / ADR-038 amendment (implementation + migration later).

### 15.1.4 Warehouse Demand supply Transfer preparation (ADR-038 / B3B-3C2)

- Business action «Создать перемещение»: `WarehouseDemandCommandApi.prepareProductionDemandTransfers(demandId)` (trusted backend) and user-facing `WarehouseCommandApi.prepareProductionDemandTransfers(demandId)` (`warehouse.transfer.create` + non-production responsibility). Creates Transfer DRAFT only — no physical send. Physical send = «Передать»; destination confirm = «Принять». No background scheduler / automatic mutation on inbox refresh.
- Warehouse Tasks «Заказ» column: human order number(s) via composition `TransferDocumentOrderReferenceQuery` (Demand / Demand-linked Transfer → MR source items → `order_number`). Cross-order MR composes unique numbers as `ORDER-101, ORDER-102`. Never UUID.
- Does **not** create a new Demand or Production MR. Does not change Production coverage. Assignment is informational only — not an authorization or concurrency gate.
- Re-processes only lines currently derived as `WAITING_FOR_SUPPLY`, routing **remaining** quantity (`max(0, required − received − waived)`), with MaterialReference re-resolution from the immutable snapshot.
- Positive AVAILABLE → ordinary Transfer DRAFT for **full remaining** + DemandTransferLink (reuse B3B-2 `createDemandDraft` / link model) → normal `TRANSFER_PREPARATION`. Zero AVAILABLE → `NO_AVAILABLE_STOCK`, no Transfer, Supply Task remains. Partial stock → same initial-routing semantics (full remaining qty; shortfall later). Continuations inherit lineage as in B3B-3A — no special Transfer type.
- Business no-route (unmatched / ambiguous / zero stock) is successful command execution, not exception; mixed Demand commits routed lines even when siblings remain waiting. Typed result includes `transfersCreated` / `linesRouted` / `linesStillWaiting` and per-line outcomes (`TRANSFER_CREATED` / `MATERIAL_*` / `NO_AVAILABLE_STOCK` / `SKIPPED_*`).
- One Warehouse transaction per Demand; `lockById` (`SELECT … FOR UPDATE`) serializes concurrent prepares — second caller observes active Transfer and creates 0 duplicates. Technical failure rolls back Transfer/link/resolution updates.
- When no WAITING supply work remains after a successful prepare, `warehouse.demand_task_state` assignment for that Demand is cleared in the same operation. Stale rows after ordinary Transfer receipt (without prepare) are ignored by derived Inbox (no background cleanup).
- Obsolete public name `retryDemandRouting` and Retry-specific DTOs are removed. No Demand cancellation / Production hook / reservation / Material Catalog / UI dialog wiring in C2 (C3 wires UX).

### 15.1.5 Production material supply task in Warehouse Tasks inbox (ADR-038 / B3B-3C1+C2)

- **One worklist:** Склад → Задачи. No separate «Потребности производства» / Demand screen.
- Derived task kind `PRODUCTION_MATERIAL_SUPPLY` (human label: «Подать материалы в производство»).
- Typed task source: `TRANSFER_DOCUMENT` vs `WAREHOUSE_DEMAND` (Demand id is never faked as Transfer `documentId`).
- Supply task exists only when Demand is not cancelled **and** at least one Demand line has derived status `WAITING_FOR_SUPPLY` with `remainingQuantity > 0` (no ACTIVE Transfer for **that** line). `remainingQuantity` includes waived quantity (§15.1.3 / §15.1.6). Reuses B3B-3A deriver / active-Transfer rules — no parallel status model. Stale `demand_task_state` must not recreate waived obligations after restart (Inbox is derived).
- Routable initial submit → Transfer DRAFT + `TRANSFER_PREPARATION` only (no supply task for covered lines). Mixed Demand may show Transfer preparation for routed lines **and** one Demand-backed supply task for remaining WAITING siblings (not duplicate work for the same line).
- Visibility: users with Warehouse task view permission who are responsible for **at least one non-production** warehouse. Production-only responsibility → no supply task. Destination/production warehouse is **not** the assignment target for supply.
- Assignment: informational «Взять в работу» / takeover via `warehouse.demand_task_state` (Flyway V52). Same semantics as Transfer tasks (not exclusive lock). Take does **not** route, create Transfer, or mutate stock.
- Details projection: `WarehouseDemandQueryApi.getDemandSupplyTask` — WAITING lines only (material identity, required/received/remaining, effective waiting reason).
- UI (B3B-3C3 / B3-MA-02): existing Склад → Задачи dialog — «Взять в работу» / takeover, then «Создать перемещение» via `WarehouseCommandApi.prepareProductionDemandTransfers`. Transfer Preparation task remains «Подготовка» with physical «Передать» / «Принять». Transfer line human material fields (article/name/UoM) resolved from Warehouse MaterialReference at query time — never MaterialReference UUID as article. No separate Demand screen; no warehouse picker; no Production receipt UI; no Retry UX. Master accepts materials via ordinary `TRANSFER_RECEIPT` in Склад → Задачи.
- No Production cancellation integration, Material Catalog, reservation, or Demand withdrawal.

### 15.1.6 Optional resupply waiver after full Transfer receipt reject (ADR-038 amendment)

**Business control.** Existing receipt-reject dialog checkbox «Повторная подача материалов требуется», default **CHECKED**.

| Choice | Behavior |
|--------|----------|
| CHECKED | Current reject → return → Demand/supply-task behavior unchanged (rejected Transfer contributes 0 received; Demand may remain `WAITING_FOR_SUPPLY`). |
| UNCHECKED | Same reject + mandatory return workflow; additionally, durable resupply waiver for quantities **attributable only** to that rejected Transfer’s Demand↔Transfer links. |

**Attribution (exact; no article guessing).**

- Persisted `warehouse.warehouse_demand_transfer_links`: `(demand_line_id, transfer_document_id, transfer_line_id, linked_quantity)`.
- Constraint `UNIQUE(transfer_line_id)` → each Transfer line maps to at most one Demand line; quantity is the link’s `linked_quantity`.
- One Transfer document may contain multiple Transfer lines and therefore multiple Demand lines (typically one Demand). One Demand line may have 0..N links over time.
- Same material code may appear on multiple Demand lines; attribution is always by link id, never by material article alone.
- Whole-document reject (current API) requires `AWAITING_RECEIPT` and **zero** receipt settlement items. Therefore attributable waiver quantity for each link of the rejected document is that link’s `linked_quantity` (capped below).
- Do **not** waive the entire outstanding Demand line automatically — only the rejected Transfer’s linked quantities.
- Do **not** invent proportional allocation when a link is missing: missing link → no waiver for that Transfer line (fail closed / skip that line).

**Formula.**

```text
remainingQuantity = max(0, requiredQuantity − receivedQuantity − waivedQuantity)
```

Example: required 10, received 2, rejected-transfer attributable 3, waiver 3 → remaining 5 (still actionable if not otherwise ACTIVE-covered).

**Persistence / audit (Warehouse-owned ledger; SoT).**

- Durable waiver **events** per Demand line (not a lone mutable counter as SoT): each event stores `demand_line_id`, `transfer_document_id`, `waived_quantity`, `waived_at`, `waived_by`, and retains association with the reject reason / `resupplyRequired=false` choice on Transfer settlement.
- `waivedQuantity` for derivation = **sum** of ledger events for the line (symmetric to `receivedQuantity` sum of receipt items).
- Idempotency: at most one waiver event per `(transfer_document_id, demand_line_id)`.
- Transfer settlement records `resupplyRequired` (default true) with existing rejection metadata for audit.
- Multiple waivers over time are allowed across different rejected Transfers for the same line.
- Invariant: `receivedQuantity + waivedQuantity ≤ requiredQuantity` (enforce when inserting waiver: `waive = min(linked_quantity, required − received − already_waived)`; if computed waive ≤ 0, no row).
- Waiver never erases receipts, links, transfers, movements, or Demand history.
- No Production coverage / MR / ordered-launched-released changes. No new permission (`warehouse.transfer.create` remains the reject gate).

**Transaction boundary.**

- Persist `resupplyRequired` + waiver ledger rows **atomically in the reject transaction** with settlement `RETURN_PENDING`/`REJECTED` and optimistic `operationalRevision`.
- Material RETURN remains the existing separate transaction/task; waiver does not change stock balances.
- Double-submit / concurrent reject: settlement revision lock; unique waiver key prevents duplicate waiver.

**Status derivation precedence (line).**

1. Header Demand cancelled → line `CANCELLED`.
2. Else if `remainingQuantity == 0` and `receivedQuantity >= requiredQuantity` → `FULFILLED` (physically received).
3. Else if `remainingQuantity == 0` and `waivedQuantity > 0` → `RESUPPLY_WAIVED` (**never** labeled as physically fulfilled).
4. Else if ACTIVE linked Transfer for the line → `IN_FULFILLMENT` (including when partially received/waived with remaining > 0).
5. Else → `WAITING_FOR_SUPPLY`.

**Header derivation.**

1. Demand cancelled → `CANCELLED`.
2. All lines `FULFILLED` → `FULFILLED`.
3. All lines in `{FULFILLED, RESUPPLY_WAIVED}` and at least one `RESUPPLY_WAIVED` → `RESUPPLY_WAIVED`.
4. Any `IN_FULFILLMENT` → `IN_FULFILLMENT`.
5. Else → `WAITING_FOR_SUPPLY`.

**Tasks.** `PRODUCTION_MATERIAL_SUPPLY` only when not cancelled and ≥1 line `WAITING_FOR_SUPPLY` with `remainingQuantity > 0`. After UNCHECKED reject, waived obligation disappears from remaining immediately; Inbox regeneration / restart must not recreate it. Clear or ignore stale `demand_task_state` when Demand no longer qualifies (same pattern as prepare cleanup / derived Inbox).

**Active / concurrent transfers.**

- Rejected Transfer becomes terminal (`RETURN_PENDING`) and is no longer ACTIVE.
- Other ACTIVE transfers for the same Demand line (if any) remain; waiver of this Transfer must not cancel them.
- Later receipt on another Transfer increases `receivedQuantity` only; must still obey `received + waived ≤ required` (receive path already cannot exceed sent; prepare routes only remaining including waived).

**Repeated Production Material Requirements.**

- New explicit REPEATED (or COUNTED) MR → new Demand via `UNIQUE(sourceMaterialRequirementId)` / `acceptProductionDemand`.
- Prior waived Demand is not reopened and does not suppress the new Demand.
- Warehouse remains independent of Production `product_request_kind` / coverage calculator.

**Backward compatibility.** Default CHECKED / `resupplyRequired=true` preserves all pre-existing reject+return+WAITING behavior. Existing Demands without waiver rows behave as `waivedQuantity = 0`.

## 15.2 CURRENT IMPLEMENTATION (Stage 7 — until Stage 3.5 refactor)

Текущий runtime (не удалять и не менять в 3.5.0):

- `ProductionWarehouseScope(mainWarehouseId, productionWarehouseId)`;
- `MaterialTransferRecommendationCalculator`: recommended = min(max(required − productionAvailable, 0), mainAvailable);
- Production-owned Material Transfer Template с recommended/requested quantities;
- confirm → N Warehouse line Transfer drafts; grouping refs в Production;
- receive confirmation может инициироваться из Production UI.

Это **HISTORICAL / scaffolding** relative to the B3 Warehouse Demand path (§15.1.1–15.1.5). Operational MR Submit SoT is Warehouse Demand + Склад → Задачи (`TRANSFER_PREPARATION` / `PRODUCTION_MATERIAL_SUPPLY` / `TRANSFER_RECEIPT`). Legacy template services remain unwired for the MR user flow. Документация target contract (§15.1) is the current operational story for Production → Warehouse material supply.

Production не создаёт вторую складскую модель и не пишет в таблицы Warehouse напрямую.

Атомарность связки Production Release + Warehouse Consumption — ADR-035 (бизнес-граница) и ADR-036 (механизм: общая локальная ACID-транзакция).

---

# 15A. User ↔ Warehouse responsibility и operational inbox

User ↔ Warehouse — many-to-many responsibility (ADR-037).

- effective authorization = RBAC permission + warehouse responsibility;
- отдельного material scope нет;
- все ответственные видят задачи склада;
- «Взять в работу» — informational ownership, не exclusive lock;
- operational messaging = tasks + statuses + responsibility + notifications (не generic Messenger);
- target primary UX: Мои склады → Задачи / Остатки / История (default = Задачи).

Администрирование responsibility relation: backend API в Stage 3.5.1
(`assignUserToWarehouse` / `removeUserFromWarehouse` / `listResponsibleUserIds` /
`listMyWarehouses`); UI администрирования — последующий substage. `userId` —
opaque Security UUID без Warehouse→Security persistence coupling.

---

# 15B. Automatic source warehouse routing

Для строки требования Material M, quantity Q, destination warehouse D алгоритм deterministic (ADR-037 §D):

1. исключить D;
2. склады с AVAILABLE(M) ≥ Q → выбрать max AVAILABLE(M);
3. иначе → max положительный AVAILABLE(M);
4. tie-breaker — стабильный warehouse identity/code.

Пользователь не выбирает source warehouse. Persistent material→warehouse mapping запрещён.

---

# 16. Интеграция с Cutting Optimization

Warehouse не использует алгоритмы раскроя, `Source Bar` и `Cut Piece`. Cutting не хранит складские остатки как источник истины.

Правила Stage 8 (будущая реализация; ADR-043, ADR-044):

- Cutting читает способ учёта, стандартные длины, подтверждённый размерный состав и доступность деловых остатков через Warehouse Query;
- при утверждении карты Warehouse создаёт количественный резерв выбранных деловых остатков и регистрирует ожидаемые остатки;
- при снятии утверждения Warehouse освобождает этот резерв и аннулирует ожидаемые остатки;
- стандартные хлысты при утверждении карты не резервируются;
- существующие информационные reservation links не изменяются;
- выдача материалов партии расширяет существующие Demand/Transfer внутренней связью с партией и защитой от повторной выдачи;
- завершение партии списывает использованные материалы и приходует подтверждённые деловые остатки.

Подробные сценарии — Cutting Integration Contract. Переход существующих остатков — Cutting Dimensional Accounting Migration Policy.

---

# 16A. Способы складского учёта и размерный состав

Будущая реализация Stage 8. Текущий контур Warehouse до соответствующих задач Stage 8 не меняется.

## 16A.1 Способы учёта

| Режим | Смысл | Пример |
|---|---|---|
| `BAR_LENGTH` | длинномер с размерным составом: длина × количество физических единиц | профиль, армирование |
| `METER_ONLY` | непрерывный материал только в метрах | уплотнитель |
| `PIECE` | штучный материал | метизы |
| существующие прочие ЕИ | текущие правила количества | без изменения смысла |

Один материал может иметь несколько стандартных длин. Отдельная номенклатурная карточка только из-за длины хлыста не создаётся.

`material_references.size` остаётся характеристикой номенклатуры и не является длиной хлыста или делового остатка (ADR-043).

Назначение способа учёта (решение PO 2026-12-28):

- способ учёта назначается пользователем вручную в настройках конкретного материала;
- запрещено определять способ учёта длинномеров автоматически только по единице измерения;
- примеры: ПВХ-профиль, алюминиевый профиль и армирование — учёт по длинам хлыстов; уплотнитель — обычный количественный учёт в метрах; ручки и аналогичные материалы — штучный учёт;
- до явного назначения нового способа учёта материал продолжает учитываться по существующим правилам;
- переход на `BAR_LENGTH` допускается после готовности необходимых складских операций и подтверждения фактического размерного состава остатков;
- ручное назначение `BAR_LENGTH` и фактическая активация размерного учёта — разные действия;
- назначение определяет целевой способ учёта и позволяет начать подтверждение состава; само по себе оно не активирует размерный учёт и не блокирует существующие количественные складские операции;
- активация выполняется явным действием пользователя, только при выполнении activation guards, и включает обязательный размерный учёт;
- признак активации хранится отдельно; `accounting_method = BAR_LENGTH` не является единственным признаком активного размерного учёта;
- автоматический backfill длин и количества хлыстов запрещён;
- размеры исторических остатков не выдумываются;
- обязательный массовый перевод существующих материалов на новый способ учёта не вводится.

Права (STAGE8-001G):

- `warehouse.stock.view` — просмотр размерного состава и предложение состава;
- `warehouse.inventory.create` — полное и частичное подтверждение размерного состава;
- `warehouse.material-settings.update` — ручное назначение способа учёта, изменение настроек размерного учёта и активация `BAR_LENGTH`.

`warehouse.inventory.create`, `warehouse.adjustment.create` и `warehouse.warehouse.update` не дают права назначать способ учёта или активировать `BAR_LENGTH`.

## 16A.2 Источник истины и инварианты

Для `BAR_LENGTH`:

- источник истины — подтверждённый размерный состав (`длина_мм × количество`);
- метраж Stock Position производен: `sum(длина_мм × количество) / 1000`;
- количество физических единиц и метраж не ведутся как два независимых остатка;
- операции прихода, перемещения, выдачи и списания сохраняют размерный состав.

Длина хлыста — точная десятичная величина. Производный метраж хранится как `NUMERIC(19,6)` метров. `0,000001` м = `0,001` мм. Принудительное округление длины до целых миллиметров запрещено. Правило распределения расхода между заказами — Cutting Spec §13.1; Warehouse не выполняет это распределение и не списывает тот же хлыст второй раз.

Для `METER_ONLY` источник истины — метраж. Для `PIECE` — штуки.

Состояния размерного состава одной складской позиции:

| Состояние | Смысл |
|---|---|
| `NOT_RECORDED` | записи размерного состава нет |
| `LENGTH_UNKNOWN` | метраж известен, подтверждённых групп нет |
| `PARTIALLY_CONFIRMED` | часть метража представлена подтверждёнными группами `длина × количество`; оставшаяся часть неизвестна |
| `CONFIRMED` | весь положительный остаток представлен подтверждёнными группами либо подтверждённым пустым составом при нулевом остатке |

Подтверждённый и неизвестный состав существуют в рамках одной складской позиции. Не создаются дополнительные `material_reference_id`, искусственные ячейки, фиктивные позиции и независимые редактируемые количественные остатки.

Подтверждённый метраж: `sum(length_mm × bar_count) / 1000`.

Неизвестный метраж вычисляется и не является отдельным источником истины:

`unknownQuantityMeters = stock_positions.quantity − confirmedQuantityMeters`

Для `PARTIALLY_CONFIRMED` подтверждённые группы не пустые, подтверждённый метраж положительный и меньше общего количества, неизвестный метраж положительный. Для `CONFIRMED` производный метраж полностью совпадает с количественным остатком. Для `LENGTH_UNKNOWN` подтверждённых групп нет. Подтверждённый метраж не может превышать общее количество позиции.

Неподтверждённый состав существующих остатков имеет состояние `LENGTH_UNKNOWN`: метраж сохраняется, длина не выдумывается, ограниченный раскрой такие остатки не считает подтверждёнными хлыстами. Подтверждённые группы `PARTIALLY_CONFIRMED` доступны для просмотра и дальнейшего подтверждения, но не допускаются в ограниченную оптимизацию до активации `BAR_LENGTH`.

## 16A.3 Импорт и подтверждение

Импорт Excel из 1С может предложить количество хлыстов по известным стандартным длинам. Пользователь подтверждает фактический состав. Автоматически округлять или выдумывать количество при неоднозначных данных запрещено.

Предложение состава — read-only расчёт. Оно не изменяет остатки, не сохраняет группы, не меняет способ учёта и не активирует `BAR_LENGTH`. Если стандартная длина одна и метраж точно делится на неё, система может предложить количество хлыстов. При нескольких стандартных длинах неоднозначная комбинация не выдаётся как подтверждённый состав. Пользователь может подтвердить фактические длины, отличные от стандартных. Отказ от предложения не меняет склад.

Полное подтверждение записывает `CONFIRMED`, если производный метраж совпадает с актуальным количеством позиции. Частичное подтверждение записывает `PARTIALLY_CONFIRMED`; неизвестный остаток не получает автоматически стандартные длины. Повторное подтверждение учитывает ранее подтверждённые группы и исключает двойной учёт. Подтверждение не меняет общий метраж и `material_reference_id`. Расхождение фактического и учётного количества устраняется штатным Adjustment.

Подтверждение и активация не являются Receipt, Consumption, Adjustment, Move или Transfer и не создают фиктивных складских движений. Факт подтверждения и активации сохраняет материал, складскую позицию (для подтверждения), пользователя, дату и время, подтверждённые группы, предыдущее и новое состояние состава и изменение признака активации.

До активации назначенного `BAR_LENGTH` количественные операции над полностью неизвестным остатком сохраняются. Уже подтверждённые группы защищены: количественная команда не может их уменьшить, подменить или потерять. Количественные изменения неизвестной части частичного состава не затрагивают подтверждённые хлысты. Операции над подтверждёнными хлыстами требуют фактического размерного состава.

После активации все положительные остатки остаются полностью подтверждёнными; размерные операции обязательны; создание нового положительного `LENGTH_UNKNOWN` остатка не допускается; обход через количественные API запрещён.

Активация материала отклоняется, если есть частично подтверждённый положительный остаток; не подтверждена любая положительная позиция этого `material_reference_id` на любом складе и в любой ячейке, включая `AVAILABLE`, `IN_TRANSIT` и `BLOCKED`; есть незавершённые передачи этого материала (`DRAFT`, `SENT` и иные незавершённые состояния lifecycle, включая ожидаемый возврат). Другие материалы активацию не блокируют. Нулевой остаток активацию не блокирует. После активации первое поступление `BAR_LENGTH` обязательно содержит подтверждённые группы. Активированный подтверждённый состав не отменяет правила `AVAILABLE`, складских прав и прочих ограничений доступности.

## 16A.4 Склад деловых остатков

Отдельный склад имеет два признака: склад производства и склад деловых остатков.

Согласование с текущим ограничением:

- обычный производственный склад остаётся единственным складом назначения существующей маршрутизации Demand/Transfer (`is_production` без признака деловых остатков);
- склад деловых остатков также является производственным, потому что списание выполняется только со склада производства;
- правила маршрутизации обычного производственного склада не удаляются;
- уникальность расширяется: не больше одного обычного производственного склада и не больше одного склада деловых остатков.

Деловые остатки имеют длину, номер группы и количество. Одинаковые материал + цвет + длина + место хранения группируются в одной строке: два одинаковых остатка — один номер группы и количество 2. Отдельный пользовательский номер на каждый физически одинаковый остаток не создаётся.

Признак «Учитывать при оптимизации» по умолчанию включён. Выключение исключает группу из будущих расчётов и не удаляет остаток.

## 16A.5 Количественный резерв и ожидаемые остатки

Количественный резерв Cutting применяется только к складу деловых остатков. Доступное количество группы = количество − активный количественный резерв.

Ожидаемые остатки видны пользователю и не входят в доступность последующих расчётов до подтверждения при завершении партии.

Защита от двойного резервирования — блокировка группы и отказ при недостатке доступного количества.

## 16A.6 Выдача в работу

Фактическая выдача сохраняет размерный состав и внутреннюю связь с партией. Повторная выдача уже переданного количества партии запрещена. Выдача не превращается в резервирование стандартных хлыстов на момент утверждения карты.

---

# 17. Межмодульные и application-контракты Warehouse

Разделение соответствует Constitution принцип 28, ADR-003 и ADR-004.

## 17.1 Warehouse Public Query API (read-only)

Только чтение. Не изменяет Stock Position и не проводит документы.

```text
getStock(material, warehouse, cell)
checkAvailability(request)
getMaterialAvailability(request)
getTransferStatus(documentId / transferRef)
getReservationLink(request)   // информационное чтение, если требуется
```

## 17.2 Warehouse Application / Document Commands (mutating, Warehouse-owned)

Изменяющие операции **не** являются Public Query API и **не** являются mutating Public API чужого Capability.

Они выполняются как:

- Warehouse Application Use Cases;
- Warehouse Document Commands / Document Engine lifecycle;
- Warehouse-owned business documents / operations.

Примеры:

```text
createTransferDraft(request)     // в т.ч. по инициации из Production UI template
postTransferSend(documentId)
postTransferReceive(documentId)  // может инициироваться из Production UI «Подтвердить получение»
createConsumptionDraft(request)  // фактические количества из Production Release orchestration
postConsumption(documentId)
createReservationLink(request)   // informational write, всё ещё Warehouse-owned
executeWarehouseOperation(...)   // обобщённый путь Stage 6, если используется
```

Production UI может **инициировать** пользовательский workflow, но:

- владельцем Transfer / Consumption остаётся Warehouse;
- Stock Position изменяет только Warehouse;
- Production не описывает эти команды как свой mutating Public API.

# 18. Security

Warehouse использует существующую Security Capability.

Capability permissions (идентификаторы `PermissionId`):

**Операции и просмотр остатков**

- `warehouse.stock.view` — просмотр складов, ячеек, остатков
- `warehouse.receipt.create` — Receipt
- `warehouse.move.create` — Move
- `warehouse.transfer.create` — Transfer
- `warehouse.reservation.create` — информационное Reservation Link
- `warehouse.consumption.create` — Consumption
- `warehouse.adjustment.create` — Adjustment
- `warehouse.inventory.create` — Inventory
- `warehouse.material-settings.update` — назначение способа учёта, настройки размерного учёта и активация `BAR_LENGTH`

**Управление складской структурой**

- `warehouse.warehouse.view`
- `warehouse.warehouse.create`
- `warehouse.warehouse.update`
- `warehouse.warehouse.delete`
- `warehouse.storage-cell.view`
- `warehouse.storage-cell.create`
- `warehouse.storage-cell.update`
- `warehouse.storage-cell.delete`

Примечание: код ячейки хранения — `storage-cell` (дефис), не `storage_cell`; формат `PermissionId` не допускает underscore.

---

# 19. Ограничения версии 1.0

В версию 1.0 не входят:

- `Batch`;
- партии;
- `Supplier Batch`;
- `FIFO`;
- `FEFO`;
- стратегии выбора партии;
- WMS;
- штрихкодирование;
- склад готовой продукции;
- закупки.

---

# 20. Invariants

1. Warehouse отвечает только за складское состояние материалов.
2. Единственный механизм изменения склада — `Warehouse Operation`.
3. Прямое изменение `StockPosition` запрещено.
4. `WarehouseMovement` неизменяем и не удаляется.
5. Warehouse не владеет заказами, позициями, редакциями и спецификациями.
6. Warehouse не рассчитывает производственную потребность.
7. Reservation — информационная связь без изменения stock состояния.
8. Stage 6 implementation code в рамках этого документа не стартует.
9. Transfer quantity > 0.
10. Completed `TRANSFER_SEND` may be received at most once per send fact (exactly-once на конкретный send); partial/continuation оформляются новыми связанными transfers (ADR-037).
11. Operational Transfer layer не создаёт второй inventory engine.
12. Material→warehouse mapping в справочнике запрещён.
13. Source warehouse для production requirement выбирается автоматически по AVAILABLE.
14. Accepted quantity на receive не превышает sent quantity.
15. User↔Warehouse responsibility — many-to-many; RBAC + responsibility.
16. Demand resupply waiver is Warehouse-owned, quantity-correct, and attributable only via `warehouse_demand_transfer_links.linked_quantity` of the rejected Transfer; `remaining = max(0, required − received − waived)`; waived ≠ fulfilled; `received + waived ≤ required`.

---

# 21. Rule Set

## Rule 1

Order Management владеет `Order`, `Order Item`, `Revision`, `Specification`.

## Rule 2

Specification — единственный источник состава требуемых материалов для Warehouse входа.

## Rule 3

Warehouse выполняет только складскую часть операции и не изменяет спецификацию.

## Rule 4

Все взаимодействия между Capability выполняются через бизнес-документы владельца данных, Public Query API и Domain Events (Constitution принцип 28).

---

# 22. История документа

| Версия | Изменение |
|--------|-----------|
| 1.0 | Базовая спецификация Warehouse. |
| 1.1 | Интеграция с Production и Cutting Optimization. |
| 1.2 | Stage 6 Start Gate: Warehouse только складское состояние; без Material Master. |
| 1.3 | Упрощение модели Stage 6 Start Gate: исключены Batch/FIFO/FEFO/Supplier Batch; Reservation как информационная связь; упрощённые Stock State; минимальный API; подтверждена граница Warehouse-only state. |
| 1.3.1 | Stage 6 Final Closure: §18 — canonical `PermissionId` codes (16 permissions incl. structure management). |
| 1.4 | Stage 7 docs alignment (ADR-035): Production инициирует Transfer template/receive confirmation и actual Consumption; Warehouse остаётся владельцем документов и Stock Position; без возврата Batch/FIFO/FEFO. |
| 1.5 | Corrective pass: §17 разделён на Public Query API и Warehouse Application/Document Commands (Constitution принцип 28). |
| 1.6 | §15: атомарность Release + Consumption ссылается на ADR-036 (механизм) при сохранении ADR-035 (бизнес-граница). |
| 1.7 | §13.2 / §20: Transfer quantity > 0; exactly-once receive на completed TRANSFER_SEND; логический статус DRAFT/SENT/RECEIVED; Warehouse остаётся line-operation, группировка — Production. |
| 1.8 | Stage 3.5.0 / ADR-037: User↔Warehouse responsibility; no material→warehouse mapping; automatic source routing; Warehouse-owned multi-line Transfer document over Operation layer; source cell suggestion; destination cell on receive; shortfall continuation; reject/return; partial receive; CURRENT vs TARGET Production integration; supersede ADR-013/014; qualify ADR-035. |
| 1.9 | B3B-1 / ADR-038: Warehouse Demand foundation — Demand ≠ Transfer; nullable MaterialReference; immutable specification snapshot incl. informational `lengthMm`; no status/received SoT; header-only cancellation metadata; no cross-capability FK. |
| 1.10 | B3B-2 / ADR-038 amendment: `acceptProductionDemand` — Demand acceptance + operational MaterialReference resolution + best-effort initial Transfer routing; business no-route = WAITING; Demand ≠ Transfer; no Demand UI/receive/retry. |
| 1.11 | B3B-3A / ADR-038 amendment: derived Demand fulfillment query (`receivedQuantity` / remaining / statuses); SHORTFALL/RECEIVE_SHORTFALL Demand link propagation; `WarehouseDemandQueryApi`; no mutable counters; no retry/cancel/UI. |
| 1.12 | B3B-3B1 / ADR-038 amendment: manual `retryDemandRouting` for WAITING lines only; remaining-quantity routing; material re-resolution; active-Transfer duplicate guard; no scheduler/UI/cancellation. |
| 1.13 | B3B-3C1 / ADR-038 amendment: Demand-backed `PRODUCTION_MATERIAL_SUPPLY` in Склад → Задачи; typed `WAREHOUSE_DEMAND` task source; `demand_task_state` assignment (V52); no separate Demand screen; no Retry UX; no «Подготовить перемещение» yet. |
| 1.14 | B3B-3C2 / ADR-038 amendment: «Подготовить перемещение» = `prepareProductionDemandTransfers`; reuses B3B-3B1 routing engine; Retry public API/DTOs removed; assignment cleanup when supply work ends; no UI wiring / migration / Production changes. |
| 1.15 | B3B-3C3 / ADR-038 amendment: Warehouse Tasks UI wires Supply Task — take-in-work → «Подготовить перемещение»; waiting-line table; prepare result messages; no new screen / Production receipt / Retry UX / migration. |
| 1.16 | B3B-3C4 / ADR-038 amendment: focused dead-code cleanup + full regression; §15.2 marked historical vs B3 Demand SoT; B3 implementation complete; manual acceptance PENDING. |
| 1.17 | B3-MA-FIX1: Transfer read model resolves MaterialReference article/name/UoM (never UUID as article); Warehouse Tasks order column via Demand/Demand-link composition (cross-order compose); UI action «Создать перемещение» + result messages; no migration. |
| 1.18 | P1-4: durable opaque Consumption origin on Warehouse operations (V55); History «Основание»; Production supplies order number(s) + Release identity via public consume API; no cross-module FK; legacy rows show «—». |
| 1.19 | Optional resupply waiver after full Transfer receipt reject: checkbox default CHECKED; UNCHECKED waives only rejected-Transfer linked quantities; `remaining = required − received − waived`; derived `RESUPPLY_WAIVED`; ledger SoT; reject-TX atomic with return separate; no Production coverage / no new permission (ADR-038 amendment). |
| 1.20 | COL-005 / ADR-039: §4 и §15.1.1 уточнены — каталог цветов и сопоставление цветов СО7 принадлежат Reference Data; запрет Color Catalog относится к Warehouse; Warehouse не зависит от Reference Data; точное сравнение цвета без изменений. Без изменения поведения Warehouse. |
| 1.21 | STAGE-8-CUTTING-DOCS-000: §16 обновлён; добавлен §16A — способы учёта, размерный состав, склад деловых остатков, количественный резерв, ожидаемые остатки, выдача партии. Существующий информационный резерв и маршрутизация обычного производственного склада сохранены. Реализация Stage 8 не начата. |
| 1.22 | Финальная приёмка PO: размерные длины дробные; метраж `NUMERIC(19,6)`; без округления до целых миллиметров; склад не распределяет расход испорченного хлыста и не списывает его повторно. |
| 1.23 | V60: прямая связь `warehouse_movements.operation_id` → `warehouse_operations.id` для новых движений; History использует связь (не временное окно); неизвестные исторические количества отображаются «—»; `warehouse_operations.quantity` / OperationResult.quantity без изменения семантики. |
| 1.24 | STAGE-8-CUTTING-PLAN-000: §16A.1 — способ учёта назначается пользователем вручную; запрет автоопределения только по ЕИ; до назначения сохраняется текущий количественный учёт; нет массового перевода и backfill длин. Реализация Stage 8 не начата. |
| 1.25 | STAGE8-001G: `PARTIALLY_CONFIRMED`; разделение назначения и активации `BAR_LENGTH`; guards активации; право `warehouse.material-settings.update`; Warehouse permissions = 17. Подтверждённые группы частичного состава не входят в ограниченный раскрой до активации. |
