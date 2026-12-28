# Production Specification

**Document ID:** TMP-SPEC-012  
**Status:** Accepted  
**Version:** 2.13

---

# 1. Назначение

Production — Capability TOP Manufacturing Platform (TMP), отвечающая за производственное состояние позиций заказа, принятие заказа в производство, обеспечение материалами через Warehouse и фиксацию выпуска изделий.

Production работает с **позицией заказа (Order Item)** как с владельцем производственного состояния и не создаёт отдельную бизнес-сущность Production Order.

Пользовательский сценарий строится вокруг **заказа целиком**: принятие, отмена и общий статус отображаются на уровне заказа, а хранимое состояние остаётся item-owned (ADR-017, ADR-033).

Production не описывает внутреннее выполнение технологических операций и не является MES-системой.

---

# 2. Область ответственности

Production отвечает за:

- хранение производственного статуса и количеств по Order Item;
- вычисляемое представление производственного статуса заказа (Order Production View);
- принятие всего ACTIVE Order в производство;
- отмену производства заказа целиком;
- проверку наличия материалов (пользовательская команда / расчёт);
- формирование Material Requirement и инициирование Warehouse-owned Transfer (target Stage 3.5 — ADR-037; CURRENT IMPLEMENTATION — editable transfer template, см. §13);
- подтверждение физического получения материалов в UI Production с фактическим изменением склада только через Warehouse (CURRENT; target receive UX — Warehouse-centric);
- выпуск изделий с фиксацией план/факт расхода материалов;
- фиксацию Production Specification Reference (`Specification ID`) при принятии в производство;
- набор ссылок MaterialReference → Cutting Plan ID (0..N на Order Item);
- Public Query API производственного состояния;
- Domain Events о завершённых изменениях собственного состояния;
- Security permissions бизнес-действий Production;
- аудит значимых пользовательских действий.

Production не отвечает за:

- создание и изменение заказов, позиций и спецификаций;
- владение Order Item как коммерческим объектом;
- Order Item Revision (внутренняя модель Order Management);
- создание, изменение и пересчёт Cutting Plan;
- Material Master и Material Mapping;
- складские остатки, движения и проведение складских документов (владелец — Warehouse);
- MES: маршруты, этапы, операции, участки, рабочие центры, оборудование, смены, брак, переделка, OEE, APS, календарное планирование;
- склад готовой продукции, отгрузку, монтаж, сервис;
- производственную аналитику и KPI.

> **Architecture Rule**  
> Production изменяет только собственное производственное состояние и собственные документы и не изменяет данные других Capability напрямую.

---

# 3. Основные принципы

1. Главной единицей хранимого производственного состояния остаётся Order Item (ADR-017).
2. Пользователь работает с заказом целиком; принятие и отмена — по всему заказу (ADR-033).
3. Отдельный Production Order не создаётся.
4. Общий производственный статус заказа вычисляется и не хранится как отдельный источник истины (ADR-020).
5. Downstream-контракт Production использует `ACTIVE Order` → Order Items → current immutable Specification + stable `Specification ID`; **без** зависимости от Order Item Revision в состоянии и документах Production (ADR-033).
6. Все значимые изменения производственного состояния выполняются через бизнес-документы Production.
7. Проверка материалов — пользовательская команда/расчёт, не бизнес-документ и не prerequisite принятия в производство.
8. Specification — нормативная основа состава изделия; Production не хранит копию содержимого Specification, но после Launch хранит стабильный `Specification ID` (Production Specification Reference).
9. Production работает без Cutting Optimization (ADR-024). Вне партии Cutting потребность определяется по Specification.
10. При отсутствии Cutting Plan потребность полностью определяется по Specification.
11. Если заказ входит в утверждённую партию Cutting, оптимизированные материалы обеспечиваются и списываются по правилам партии (ADR-041, ADR-046, ADR-047). Для заказов вне партии сохраняется текущий spec-meter путь.
12. Production хранит связи `MaterialReference → Cutting Plan ID` (0..N на Order Item; не одно поле на всю позицию; не Revision Cutting Plan).
13. Production не управляет lifecycle Cutting Plan.
14. Warehouse — единственный владелец Stock Position, Warehouse Movement и Warehouse Operation.
15. Выпуск вне партии Cutting и выпуск неоптимизированных материалов проводится вместе с успешным фактическим Warehouse Consumption со склада производства (атомарная orchestration — §21). Оптимизированные материалы запущенной партии списываются при завершении партии, не при отдельном Release (§17A, ADR-046).
16. План и факт расхода могут различаться; Specification и Cutting Plan из-за факта не изменяются (ADR-035).
17. Частичный выпуск количеств во времени разрешён только в режиме FLEXIBLE. В режиме STANDARD (в том числе если запись режима отсутствует) выпуск каждой включённой позиции равен всему текущему активному остатку. Частичный запуск отдельных позиций как основной сценарий не используется. Смена режима не меняет уже выпущенные количества и не создаёт ревизию.
18. Проведённые документы Production immutable; исправление — новым компенсирующим документом.
19. Аналитика не входит в Public Query API Production.
20. Stage 7 v1.0 независим от реализации Stage 8 Cutting Optimization.
21. Target Stage 3.5: Production отвечает «что требуется»; Warehouse — automatic source routing и operational Transfer (ADR-037). Fixed `mainWarehouseId` и recommendation formula — CURRENT IMPLEMENTATION only.

---

# 4. Владение данными

Production является владельцем:

- производственного статуса Order Item;
- количеств launched / in-production / released по Order Item;
- документов Production и результатов обработки их строк;
- Production Specification Reference (`Specification ID`) по каждому принятому Order Item;
- набора связей MaterialReference → Cutting Plan ID;
- plan/fact строк расхода материалов в Production Release;
- настроек Production;
- истории изменения собственного производственного состояния.

Production не владеет:

- Customer Order / Order Item / Specification;
- Order Item Revision;
- Cutting Plan и его содержимым;
- складами, ячейками, Stock Position, Warehouse Movement, Warehouse Operation;
- Material Master / Material Mapping;
- аналитическими проекциями.

Доступ к данным других Capability — только через их Public Query API, Domain Events и document-driven операции владельца данных (Constitution принцип 28).

---

# 5. Основной объект и идентификация

## 5.1 Хранимое состояние

Основной объект Production — **производственное состояние Order Item**.

Идентификация состояния:

```text
Order ID
Order Item ID
Specification ID   // Production Specification Reference (opaque)
```

Production **не** хранит и **не** требует `Order Item Revision` / revision number в своём состоянии, документах или Public Query API.

Владелец Order Item, внутренней Revision и содержимого Specification — Order Management.

### Production Specification Reference

При команде **Принять в производство** для каждой позиции Production фиксирует стабильный opaque `Specification ID`, полученный из Order Management Public Query API вместе с current immutable Specification.

Правила:

1. `Specification ID` однозначно адресует конкретную immutable Specification в OM.
2. Production **не копирует** содержимое Specification.
3. После Launch все операции Production по этой позиции (проверка материалов, transfer template, release, plan/fact, audit) используют **зафиксированный** `Specification ID`, а не «текущую» Specification заказа.
4. Если позже в OM появится новая current Specification, уже запущенное Production **не** переключается на неё автоматически.
5. Это не возвращает Order Item Revision в Production contract.

## 5.2 Хранимые атрибуты Order Item Production State

| Атрибут | Описание |
|----------|----------|
| Order ID | Идентификатор заказа |
| Order Item ID | Идентификатор позиции |
| Specification ID | Production Specification Reference (зафиксирован при Launch) |
| Production Status | Текущий производственный статус позиции |
| Ordered Quantity | Количество изделий позиции на момент принятия |
| Launched Quantity | Количество, принятое в производство по позиции |
| Active Production Quantity | Количество в активном производстве |
| Released Quantity | Накопленный выпуск |
| Cutting Plan Links | Набор `MaterialReference → CuttingPlanId` (0..N) |
| Last Material Check At | Время последней проверки материалов |
| Last Status Changed At | Дата и время последнего изменения статуса |

### 5.2.1 Cutting Plan Links (cardinality)

```text
Order Item
  → 0..N  (MaterialReference → CuttingPlanId)

1 Cutting Plan
  → N Order Item
```

Одно поле `Optional Cutting Plan ID` на всю позицию **запрещено**, если у позиции несколько длинномерных материалов.

Связь many-to-many ограничена material identity: для каждого длинномерного материала — не более одной активной ссылки на Cutting Plan в Production state / Launch document.

## 5.3 Order Production View (вычисляемый)

Пользовательский общий статус заказа вычисляется из item states и **не хранится**.

| Order Production View | Правило |
|------------------------|---------|
| Доступен Production | ACTIVE Order ещё не принят в производство |
| В ПРОИЗВОДСТВЕ | Есть хотя бы одна позиция `IN_PRODUCTION` или `PARTIALLY_RELEASED`, и нет полной отмены |
| ИЗГОТОВЛЕН | Все позиции `RELEASED` |
| ОТМЕНЁН | Производство заказа отменено целиком (незавершённые позиции `CANCELLED`; выпущенные остаются `RELEASED`) |

---

# 6. Появление заказа в Production

Order Management создаёт или получает заказ. После достижения штатного downstream-состояния **ACTIVE Order** заказ автоматически доступен Production.

Новый искусственный статус Order Management ради Production **не вводится**.

Production получает:

```text
ACTIVE Order
→ Order Items
→ current immutable Specification
→ Specification ID (stable opaque)
```

После Launch Production продолжает читать содержимое **только** по зафиксированному `Specification ID`.

---

# 7. Производственный lifecycle (пользовательский)

```text
Заказ доступен Production
        ↓
Принять в производство
        ↓
В ПРОИЗВОДСТВЕ
        ↓
проверка материалов / перемещения / изготовление
        ↓
выпуск изделий
        ↓
ИЗГОТОВЛЕН
```

Альтернатива:

```text
В ПРОИЗВОДСТВЕ
        ↓
Отменить производство заказа
        ↓
ОТМЕНЁН
```

Заказ остаётся «В производстве», пока не изготовлены все позиции (или пока производство не отменено).

MES lifecycle не вводится.

---

# 8. Производственные статусы позиции

| Код | UI (пример) | Назначение |
|------|-------------|------------|
| `NOT_STARTED` | Не начато | Производство не начиналось |
| `IN_PRODUCTION` | В производстве | Позиция принята в производство |
| `PARTIALLY_RELEASED` | Частично изготовлено | Выпущена часть количества |
| `RELEASED` | Изготовлено | Выпущено всё количество |
| `CANCELLED` | Отменено | Производство позиции отменено |

`READY_FOR_PRODUCTION` **не** является обязательным persisted status. Проверка материалов не переводит позицию в отдельный статус готовности и не блокирует принятие в производство.

## 8.1 Переходы

```text
NOT_STARTED
      │  Production Launch (весь заказ)
      ▼
IN_PRODUCTION
      │
      ├───────────────┐
      ▼               │
PARTIALLY_RELEASED    │  Production Release
      │               │
      ▼               │
RELEASED              │

NOT_STARTED / IN_PRODUCTION / PARTIALLY_RELEASED
      │  Production Cancellation (весь заказ)
      ▼
CANCELLED

RELEASED не отменяется задним числом при отмене заказа.
```

---

# 9. Документы Production

Document-driven модель сохраняется. Пользователь не обязан вручную работать с техническими Document ID / lifecycle Document Engine.

Типы документов:

| Документ | Назначение |
|----------|------------|
| **Production Launch** | Принятие **всего** заказа в производство |
| **Production Cancellation** | Отмена производства заказа целиком |
| **Production Release** | Фактический выпуск и plan/fact материалов |

Каждому типу соответствует Document Processor. После проведения документ immutable. Исправление — только новым документом.

Отдельный пользовательский сценарий «отмена запуска строки» не вводится: используется единый **Production Cancellation** по заказу.

---

# 10. Production Launch — принять в производство

Команда UI: **Принять в производство**.

Документ содержит строки **всех** производимых Order Item заказа.

Частичный запуск отдельных позиций как основной workflow **не используется**.

## 10.1 Состав строки

- Order ID;
- Order Item ID;
- количество изделий (полное количество позиции на момент принятия);
- `Specification ID` (фиксируется при проведении);
- набор `MaterialReference → CuttingPlanId` (0..N);
- статус обработки строки.

## 10.2 Проверки перед проведением

- заказ `ACTIVE` в Order Management;
- заказ ещё не принят в производство (позиции в `NOT_STARTED`);
- корректность количеств;
- при указании Cutting Plan links — существование карт у Cutting Optimization (если Stage 8 доступен); отсутствие карт не блокирует запуск;
- фиксация Specification ID для каждой строки.

Проверка материалов **не** является prerequisite.

## 10.3 После проведения

- позиции → `IN_PRODUCTION`;
- сохраняется Production Specification Reference (`Specification ID`) на позицию;
- сохраняются Cutting Plan Links (если заданы);
- увеличивается `Launched Quantity` / `Active Production Quantity`;
- публикуется Domain Event `OrderAcceptedIntoProduction` (после commit);
- Order Production View → «В ПРОИЗВОДСТВЕ».

---

# 11. Проверка наличия материалов

Команда UI: **Проверить наличие материалов**.

Доступна для заказа «В производстве». Не создаёт бизнес-документ.

Production:

1. формирует плановую потребность (§12);
2. обращается к Public Query API Warehouse;
3. показывает результат пользователю.

Пользователь видит как минимум:

- материал;
- требуемое количество;
- количество на основном складе;
- количество на складе производства;
- доступное количество;
- дефицит;
- источник плановой потребности: `Specification` или `Cutting Plan`.

> **CURRENT IMPLEMENTATION note (after Stage 3.5.9):** availability UI shows required quantity, destination (production) warehouse AVAILABLE, sum of AVAILABLE at other active warehouses (informational — not a fixed main warehouse), total, and deficit. Availability does **not** drive Material Requirement quantity. Material Requirement uses frozen Specification aggregation only.

Production не хранит и не рассчитывает складские остатки самостоятельно.

---

# 12. Расчёт потребности материалов

Нормативная основа — **зафиксированная** Specification по `Specification ID` (после Launch), а не автоматически сменившаяся current Specification OM.

| Материал | Правило |
|----------|---------|
| Обычные материалы | потребность → Specification |
| Длинномерные при наличии связанного Cutting Plan | по умолчанию данные Cutting Plan (рекомендация) |
| Длинномерные без Cutting Plan | Specification |

Cutting Plan для длинномера — **рекомендуемый источник планирования**, не безусловный источник фактического складского движения.

Пользователь может скорректировать формируемое перемещение и фактический расход. Specification и Cutting Plan при этом не изменяются.

Один и тот же материал в одном расчёте не учитывается одновременно по двум источникам.

Production не использует внутренние объекты Cutting Optimization (`Source Bar`, `Cut Piece` и т.п.) — только итоговую плановую потребность карты (если карта доступна).

---

# 13. Создание перемещения материалов

Команда UI: **Создать перемещение материалов** (название UI может уточняться на Stage 3.5/3.6).

## 13.0 TARGET Stage 3.5 contract (ADR-037)

Целевой поток Warehouse boundary:

```text
Order Item / Specification
  → Material Requirement (aggregated)
  → master may edit before Submit
  → Warehouse receives final requirement
  → Warehouse performs automatic source routing
```

Правила target:

- мастер работает с **одним** пользовательским требованием; не выбирает source warehouse;
- до Submit может изменить количество, удалить/добавить строку (если допускает application design);
- после Submit фиксируется отправленное требование;
- **не** хранить dual `calculatedQuantity` / `requestedQuantity` / `recommendedQuantity`;
- **не** показывать «изменено вручную»;
- **не** использовать recommendation formula `spec − production − in_transit`;
- Warehouse может внутри создать несколько transfer documents при multi-source routing;
- multi-line operational Transfer document — **Warehouse-owned** (не Production inventory grouping).

## 13.1 CURRENT IMPLEMENTATION note (after Stage 3.5.10)

**Stage 3.5.10 COMPLETE:** Submit of a Production-owned Material Requirement DRAFT:

- Production orchestrates Submit (`production.transfer.create`); Warehouse owns source routing and DRAFT Transfer Document creation via `WarehouseDemandCommandApi`;
- existing `MaterialSourceRoutingService` is reused; Transfer Document line quantity is the full requirement quantity (routed/uncovered is an audit snapshot only);
- one generated initial Transfer Document per source warehouse; operational inbox shows ordinary `TRANSFER_PREPARATION` tasks;
- Submit is one ACID transaction, idempotent for already-SUBMITTED requirements, and does not mutate stock.

**Stage 3.5.9 COMPLETE:** active Production Material Requirement DRAFT workflow uses:

- selected Order Items → frozen `SpecificationId` aggregation → single editable `quantity`;
- `ProductionDestinationWarehouse` / `productionWarehouseId` only (no fixed `mainWarehouseId` in requirement path);
- no recommendation formula, no dual recommended/requested quantities, no `included` flags;
- UI commands **Запросить материалы** and **Отправить требование**.

Legacy Stage 7 Material Transfer Template tables / historical logical transfers remain readable for completed records; they are not the active planning algorithm.

## 13.1a HISTORICAL Stage 7 (pre-3.5.9) — retained for audit trail

Until Stage 3.5.9 the runtime used:

- `ProductionWarehouseScope(mainWarehouseId, productionWarehouseId)`;
- recommended transfer = min(max(required − productionAvailable, 0), mainAvailable);
- template with recommended/requested quantities and `included` flags;
- confirm → Warehouse-owned line Transfer drafts; Production stored logical transfer refs.

That active recommendation path is retired. Historical persistence may remain.

Production forms a Material Requirement DRAFT (CURRENT after 3.5.9 / B3-MA-FIX4 / B3-MA-FIX4B):

- materials;
- «Требуется» = prepare-time need: sum of immutable contribution quantities (`specification norm × selected product quantity`); not a persisted column; not reduced by production AVAILABLE;
- «На производстве» = live informational production warehouse AVAILABLE — not SoT, not reserved, not subtracted;
- «К запросу» = persisted request quantity (`material_requirement_lines.quantity`); defaults to «Требуется»; master may reduce including to `0`; invariant `0 <= request <= required`;
- provenance to Order Item IDs as needed for audit.

Master (CURRENT after B3-MA-FIX4B):

1. selects Order Items and product quantities (STEP 1; FLEXIBLE may edit product qty);
2. reviews aggregated requirement with informational production stock (STEP 2);
3. may manually edit «К запросу» within `0..Требуется` (no automatic stock subtraction);
4. submits DRAFT → Warehouse Demand only for lines with request > 0; all-zero request may SUBMIT with coverage and **no** Warehouse Demand / Transfer; otherwise DRAFT Transfer Documents + TRANSFER_PREPARATION tasks (Stage 3.5.10 COMPLETE).

Product coverage remains based on `MaterialRequirementSourceItem.requestedProductQuantity` and SUBMITTED rows with `counts_toward_product_coverage = TRUE` — independent of reduced material request quantities.

### 13.1b Product request kind (COUNTED / REPEATED / LEGACY_EXCLUDED)

Classification is **per Material Requirement source item** (`product_request_kind`), frozen at prepare:

| Kind | Counts toward normal product coverage | Meaning |
|------|----------------------------------------|---------|
| `COUNTED` | yes (`counts_toward_product_coverage = TRUE`) | Normal material request |
| `REPEATED` | no | Additional / repeated material request |
| `LEGACY_EXCLUDED` | no | Historical V49 provenance only — **never** treated as repeated |

**COUNTED** preserves existing STANDARD / FLEXIBLE rules and the authoritative requestable coverage formula.

**REPEATED:**

- explicit product quantity required for **both** STANDARD and FLEXIBLE (STANDARD quantity-mode exception for repeated only; order quantity mode itself is unchanged);
- each repeated request independently allows `1..orderedQuantity` (no cumulative repeated ceiling);
- may be prepared when normal requestable quantity is zero;
- allowed for `IN_PRODUCTION` / `PARTIALLY_RELEASED` items; rejected for fully `RELEASED` / `CANCELLED`;
- does not change ordered / launched / active / released production quantities or release eligibility;
- does not reserve or consume normal product coverage;
- mixed COUNTED + REPEATED source items may share one Material Requirement and one submit transaction.

Warehouse remains unaware of product request kind: repeated requests create ordinary Demands via the existing Warehouse public API. Reject / return of transfers does not reclassify the Material Requirement.

Workench display of repeated submitted metrics (`repeatedSubmittedProductQuantity` / `repeatedSubmittedRequestCount`) is Presentation Phase 2; the Application API exposes the batch fields alongside unchanged `submittedProductCoverage`.

**B3-MA-06 CLOSED AS DESIGN:** production warehouse stock is common physical inventory without Order reservation; automatic subtraction does not occur. FIX4B only adds manual master override of request quantity. Future supplemental Warehouse request (from stock UI) is a separate phase — not implemented here.

## 13.2 Владение

После подтверждения создаётся **настоящий Warehouse-owned** Transfer через штатный контракт Warehouse.

Production:

- не становится владельцем складского документа;
- не изменяет Stock Position;
- не проводит складской документ самостоятельно как владелец данных.

Создание и проведение складского документа выполняет Warehouse (document-driven модель Stage 6 / ADR-037 operational layer).

Для прав на фактическое создание Transfer по возможности используются существующие Warehouse permissions (`warehouse.transfer.create`), без дублирующего technical permission на каждый внутренний шаг.

---

# 14. Передача на склад производства

## 14.1 TARGET Stage 3.5

Используется двухэтапная модель Warehouse (ADR-010, ADR-037):

```text
source warehouse (auto-routed by AVAILABLE)
→ Transfer send
→ IN_TRANSIT
→ Transfer receive (destination cells by receiver)
→ destination warehouse (часто — склад производства)
```

Production отвечает «что требуется». Warehouse отвечает «откуда физически подать и как переместить». Мастер **не** выбирает supply/main warehouse.

## 14.2 CURRENT IMPLEMENTATION (Stage 7)

```text
основной склад (fixed mainWarehouseId)
→ отправка (Transfer send)
→ IN_TRANSIT
→ получение (Transfer receive)
→ склад производства (fixed productionWarehouseId)
```

Пользовательский сценарий (CURRENT):

```text
Production: Создать перемещение
        ↓
Warehouse: обрабатывает и физически выдаёт материал
        ↓
Production: физически получает материал
        ↓
Подтвердить получение (UI Production)
        ↓
Warehouse: фиксирует получение (receive)
        ↓
материал на складе производства
```

Команда **Подтвердить получение** может находиться в UI Production (CURRENT), но фактическое изменение складского состояния выполняет только Warehouse. Target receive UX смещается к Warehouse-centric workspace (ADR-037); точный UI — Stage 3.5/3.6.

Вторая конкурирующая складская модель внутри Production **запрещена**.

---

# 15. Production Release — выпуск изделий

Команда UI: **Выпустить изделия**.

Выпуск возможен только для заказа «В производстве».

Перед выпуском Production:

1. определяет нормативный (плановый) расход;
2. показывает мастеру плановое списание;
3. позволяет указать **фактический** расход;
4. запрашивает Warehouse на списание фактического количества **со склада производства**.

## 15.1 Plan / Fact (обязательно)

Specification и Cutting Plan — нормативная/плановая информация.

Фактический расход может быть:

```text
план > факт
план = факт
план < факт
```

Production Release хранит по каждой строке материала:

- плановое количество;
- фактически списанное количество;
- отклонение;
- при необходимости комментарий/причину.

Ни Specification, ни Cutting Plan из-за отклонения не изменяются.

Warehouse списывает **подтверждённое фактическое** количество.

### 15.1.1 Partial Release Material Plan

Нормативный **plannedQuantity** для Production Release при частичном или повторном выпуске позиции рассчитывается по зафиксированной Specification и cumulative allocation (Stage 7; B3-MA-FIX2).

Тот же калькулятор (`PartialReleaseMaterialPlanCalculator` / `ReleaseMaterialPlanBuilder`) используется Material Readiness для remaining / selected release quantity.

#### Semantics: frozen Specification и Order Management contract

- Frozen Specification (по `ProductionItemState.specificationId`) — единственная нормативная основа расчёта plan для Stage 7.
- Запрещено использовать current Specification, latest Specification, active Revision или RevisionNumber.
- Order Management contract: `Specification.lineQuantity` для строки материала означает **норму материала на одно производимое изделие** (per one product), не «на всю позицию заказа».
- `ProductionItemState.orderedQuantity` (`N`) — количество одинаковых изделий позиции.
- Полная нормативная потребность на позицию = `lineQuantity × orderedQuantity`.
- Material Requirement: `lineQuantity × requestedProductQuantity` (без двойного умножения).
- Material Readiness (остаток): `lineQuantity × remainingProductQuantity` (`activeProductionQuantity`).
- Release / readiness for selected qty: `lineQuantity × releaseQuantity`.

Для каждой строки frozen Specification (материал):

| Symbol | Meaning |
|--------|---------|
| `Q` | `Specification.lineQuantity` (норма на одно изделие) |
| `N` | `ProductionItemState.orderedQuantity` |
| `R_before` | `ProductionItemState.releasedQuantity` до текущего Release |
| `R_current` | количество изделий, выпускаемое текущим Release |
| `R_after` | `R_before + R_current` |

#### Cumulative allocation (per-product norm)

Plan текущего Release — **приращение** cumulative target `Q × R`:

```text
C_before = normalized(Q * R_before)   // 0 если R_before == 0
C_after  = normalized(Q * R_after)
Plan_current = C_after - C_before
```

`normalized(x)` — округление `x` до scale = 6, `RoundingMode.HALF_UP` (`BigDecimal`; не `double` / `float`).

Cumulative приращение сохраняет точность при repeated partial Release (избегает накопления ошибки от независимых `normalize(Q * R_current)`).

#### Final Release closure

После полного выпуска позиции по материалу:

```text
SUM(Plan_current по всем Release данной позиции/материала) == normalized(Q * N)
```

#### Plan vs fact

§15.1.1 определяет только **plannedQuantity**. **actualQuantity** мастер может изменить; допустимо `actual < plan`, `actual = plan`, `actual > plan`. Warehouse Consumption (§21) списывает **actualQuantity**, не plannedQuantity. Specification и Cutting Plan из-за факта не изменяются.

#### Zero plan

Из-за cumulative allocation и округления `Plan_current` после `normalized(...)` может быть `0.000000` для очень малого `Q` и малого partial Release. Это допустимый нормативный результат; искусственно не увеличивать до минимальной единицы. Фактический расход задаётся отдельно.

#### Planning source — Stage 7 scope

Правило §15.1.1 применяется к `MaterialPlanningSource.SPECIFICATION`. Stage 7 не имеет runtime Cutting Optimization. Наличие opaque `CuttingPlanId` **не** означает `planningSource = CUTTING_PLAN` и **не** используется для вычисления количества. Если Stage 8 предоставит итоговую плановую потребность Cutting Plan, правило plan для `CUTTING_PLAN` задаётся отдельным integration contract.

#### Normative examples

**CASE A** — partial releases, exact closure at `Q × N`:

- `N = 10`, `Q = 1.7` (норма на одно изделие) → полная потребность `17`
- Release #1: `R_current = 3`, `R_before = 0`, `R_after = 3` → `C_after = 5.100000`, `Plan = 5.100000`
- Release #2: `R_current = 4`, `R_before = 3`, `R_after = 7` → `C_before = 5.100000`, `C_after = 11.900000`, `Plan = 6.800000`
- Release #3: `R_current = 3`, `R_before = 7`, `R_after = 10` → `C_before = 11.900000`, `C_after = 17.000000`, `Plan = 5.100000`
- Total plan: `17.000000` (= `Q × N`)

**CASE B** — manual acceptance / readiness (TEST-002 semantics):

- `N = 115`, `Q = 2`, released = 0, remaining = 115
- Required = `2 × 115 = 230`
- Production AVAILABLE = 6 → shortage = 224, NOT READY

**CASE C** — selected release quantity:

- Remaining = 10, selected release = 3, `Q = 2` → required = `6` (не `20`)

**CASE D** — per-product integer release:

- `N = 3`, `Q = 1` (per product) → each unit release plans `1.000000`; total `3.000000`

## 15.2 Недостаток материала

Если на складе производства недостаточно материала для фактического списания:

```text
Production Release НЕ проводится
```

Сообщение пользователю содержит: материал, требуется, имеется, дефицит.

Доступные действия:

1. создать дополнительное перемещение;
2. скорректировать фактический расход, если он действительно отличается от плана.

Запрещено:

- изменять Specification для обхода ошибки;
- создавать отрицательные складские остатки.

## 15.3 После успешного проведения

- уменьшается `Active Production Quantity`;
- увеличивается `Released Quantity`;
- статус позиции → `PARTIALLY_RELEASED` или `RELEASED`;
- при полном выпуске всех позиций Order Production View → «ИЗГОТОВЛЕН»;
- публикуется `ProductionReleased` (после commit).

Повторный Release разрешён, если позиции/количества выпускаются в разное время.

Production **не** изменяет lifecycle Order Management.

## 15.4 Списанные материалы заказа (read-only)

Карточка производственного заказа показывает итоговое фактически списанное количество материалов по всем изделиям выбранного заказа.

Источник данных — `production.production_release_material_lines.actual_quantity` только из **проведённых** документов Production Release с тем же `source_order_id`. Учитываются все проведённые частичные и повторные выпуски. Черновики Release не входят.

После реализации Stage 8 для заказа завершённой партии агрегат дополнительно включает распределённый фактический расход оптимизированных материалов из проведённого завершения партии (§17B). До завершения партии плановый расход карт как списание не показывается. Отдельный регистр не создаётся.

Правила:

- агрегация по `material_reference_id` с суммированием `BigDecimal` без дополнительного округления;
- строки с нулевым итогом не отображаются;
- возвраты, сторнирования, самостоятельные складские списания вне Production Release, перемещения и резервирования не входят;
- `warehouse_operations.quantity`, SQL истории склада и временная корреляция складских движений **не** используются;
- отдельные таблицы, регистры, миграции и хранилища агрегатов **не** создаются;
- при отмене производства после частичного выпуска ранее выполненные списания сохраняются в отчёте;
- вкладка доступна при любом состоянии заказа; при отсутствии списаний таблица пустая;
- таблица только для просмотра.

Столбцы: артикул, наименование, цвет, единица измерения, фактически списанное количество.

`size` входит в идентичность `material_reference_id`, но отдельным столбцом не выводится. Разные `material_reference_id` не объединяются. Если два разных `material_reference_id` дают визуально одинаковые артикул/наименование/цвет/ЕИ, строки остаются раздельными — это принятое ограничение отображения.

Сортировка: артикул, цвет, единица измерения, стабильный `material_reference_id`.

Справочные поля материала читаются через Warehouse-owned `WarehouseReferenceQueryApi` (lookup по `material_reference_id`). Пользовательский `WarehouseQueryApi.listMaterialReferences()` для этой вкладки не используется: он требует складских прав. `ProductionQueryApi` проверяет `production.order.view` до чтения Production и Warehouse reference. UI не вызывает `WarehouseReferenceQueryApi`. Общие складские права пользователя производства не расширяются.

Выгрузка Excel строится на том же агрегате, что и GUI.

---

# 16. Production Cancellation — отмена производства заказа

Команда UI: **Отменить производство заказа**.

Отмена выполняется **по заказу целиком**. Пользователь не обязан вручную отменять строки/позиции.

Правила:

- незавершённые позиции → `CANCELLED`;
- уже выпущенные изделия (`RELEASED`) не отменяются задним числом;
- проведённые Production/Warehouse documents не изменяются;
- история сохраняется;
- материалы на складе производства автоматически не удаляются и не списываются;
- автоматический возврат на основной склад без отдельного пользовательского складского решения **не выполняется**.

Если часть изделий уже изготовлена, а оставшийся невыпущенный объём отменён, released facts **сохраняются**. Пользовательский operational status списка Orders в этом случае — «Частично выполнен» (не «Отменён»). Production computed order view при этом может оставаться `CANCELLED` на уровне Production — это не уничтожает факт выпуска.

Внутри система выполняет необходимые компенсирующие Production actions через проведение **Production Cancellation**.

---

# 17. Cutting Plan integration

Cutting Plan — самостоятельный документ Cutting Optimization. Нормативная модель Stage 8 — Cutting Optimization Specification v2.2, ADR-041…ADR-047. ADR-034 superseded.

Правила для Production:

1. Production работает без карт;
2. без партии Cutting — работа полностью по зафиксированной Specification;
3. Production не создаёт / не редактирует / не пересчитывает карту;
4. хранит **набор** связей `MaterialReference → CuttingPlanId` (0..N на Order Item);
5. один Cutting Plan охватывает один материал и может охватывать несколько заказов партии;
6. одна Order Item может ссылаться на несколько Cutting Plan (разные длинномерные материалы);
7. связь трассируема через Order ID / Order Item ID / MaterialReference;
8. **нет** модели Cutting Plan Revision;
9. Production **не** управляет lifecycle карты.

## 17A. Производственная партия Cutting (будущая реализация Stage 8)

Cutting владеет составом партии и картами. Production владеет запуском, выпуском и завершением.

- все заказы утверждённой партии запускаются одной атомарной транзакцией; при невозможности запуска хотя бы одного заказа не запускается ни один (ADR-045);
- перед запуском проверяются актуальность спецификаций, состояние заказов, утверждение всех карт и отсутствие конфликтующих партий;
- в UI Production заказы партии визуально объединяются в раскрываемый контейнер;
- отдельный выпуск изделий и заказов внутри партии сохраняется;
- обычная отмена отдельного заказа после запуска партии запрещена;
- обычная отмена всей запущенной партии на первом этапе не реализуется;
- потребность партии: оптимизированные материалы — по утверждённым картам с полным исходным размерным составом; остальные — по спецификации; двойное обеспечение одного материала запрещено;
- выдача переиспользует Demand/Transfer и хранит внутреннюю связь с партией;
- Release внутри партии не списывает оптимизированные материалы повторно;
- кнопка «Завершить партию» доступна, когда все изделия партии изготовлены; пользователь подтверждает фактические деловые остатки;
- завершение — одна транзакция ADR-047;
- распределение фактического расхода — Cutting Spec §13; контрольный пример обычного хлыста 6500/2400/1600/500/2000 → 2700/1800;
- полностью испорченный хлыст не блокирует завершение и не создаёт документ брака; его расход распределяется по полезной длине этого материала в партии (пример 6000 при 12000/6000/2000 → 3600/1800/600); нулевая полезная длина материала партии — нарушение предусловий, без произвольного распределения;
- точность распределения — Cutting Spec §13.1; существующее округление плана Release §15.1.1 не заменяется этим правилом;
- при выпуске без Cutting для `BAR_LENGTH` подтверждаются фактически использованные хлысты и образованные деловые остатки; для материалов без размерного учёта сохраняется текущий механизм.

Заказы вне партии сохраняют текущие Launch / Release / Cancellation.

---

# 17B. Интеграция с PROD-CONSUMPTION

Правила §15.4 сохраняются: без планового количества, отклонений, возвратов и сторнирований в отчёте.

После завершения партии вкладка и Excel учитывают фактический распределённый расход оптимизированных материалов из производственных фактов завершения, согласованных со складскими документами. До завершения партии плановый расход как фактическое списание не показывается. Существующие проведённые списания сохраняются. Независимый дублирующий регистр только ради GUI/Excel не создаётся. Двойной учёт одного факта запрещён.

---

# 18. Public Query API и Application API

Согласовано с Constitution принцип 28 и ADR-003 / ADR-004.

## 18.1 Public Query API (межмодульный, read-only)

```text
getOrderProductionView(orderId)
getItemProductionState(orderItemId)
getMaterialAvailabilityResult(orderId)   // последний/текущий результат проверки (если сохранён как projection)
listProductionHistory(orderId)
listConsumedMaterials(orderId)           // агрегат actual_quantity проведённых Release; §15.4
```

Mutating methods **не** входят во внешний межмодульный Public API.

## 18.2 Внутренний Application API (use cases / Document Processors)

```text
acceptOrderIntoProduction(orderId)          // → Production Launch
checkMaterialAvailability(orderId)          // команда/расчёт
prepareMaterialTransferTemplate(orderId)
confirmMaterialTransferCreate(template)     // → Warehouse Application/Document: Transfer
confirmMaterialReceipt(transferRef)         // → Warehouse Application/Document: receive
releaseProducts(request)                    // → Production Release (+ Warehouse-owned Consumption)
cancelOrderProduction(orderId)              // → Production Cancellation
```

Эти операции доступны UI Production / внутренним сервисам и выполняются через бизнес-документы владельцев данных. Они **не** являются Public mutating API для других Capability.

---

# 19. Domain Events

Production публикует только завершённые бизнес-события после commit.

| Event | Когда |
|-------|--------|
| `OrderAcceptedIntoProduction` | после Production Launch |
| `ProductionReleased` | после Production Release |
| `OrderProductionCancelled` | после Production Cancellation |

События `ProductionLaunchStarted` / `ProductionLaunchCompleted` как обязательный механизм управления lifecycle Cutting Plan **не используются** в Production v2.2.

## 19.1 Подписки

Production может подписаться на:

- события доступности ACTIVE Order (при необходимости синхронизации списков);
- `WarehouseDocumentPosted` / связанные события Warehouse (информационно);
- при наличии Stage 8 — события о доступных Cutting Plan (информационно).

Production **не** обязан подписываться на `Order Item Revision Approved` для поддержания собственного состояния: связь состояния — по `Order Item ID` + зафиксированный `Specification ID`; содержимое Specification читается через OM Query **по Specification ID**, а не по «текущей» Specification.

Ни один внешний Capability не изменяет документы Production напрямую.

---

# 20. Security

Permissions уровня бизнес-действий:

Permission IDs следуют Security contract: `<area>.<resource>.<action>` (три lowercase dot-separated сегмента).

| Permission | Назначение |
|------------|------------|
| `production.order.view` | Просмотр Production / истории |
| `production.order.accept` | Принять заказ в производство |
| `production.materials.check` | Проверить наличие материалов |
| `production.transfer.create` | Инициировать создание перемещения из Production (фактический Warehouse document — с учётом Warehouse permissions) |
| `production.receipt.confirm` | Подтвердить получение (инициирует Warehouse receive) |
| `production.release.create` | Выпустить изделия |
| `production.cancellation.create` | Отменить производство заказа |
| `production.batch.launch` | Совместно запустить заказы партии Cutting |
| `production.batch.complete` | Завершить партию Cutting |

Технические permissions на внутренние шаги одной пользовательской операции не плодятся.

Для Warehouse-owned операций предпочтительно переиспользовать:

- `warehouse.transfer.create` (Transfer draft/send/receive, включая receive после send);
- `warehouse.consumption.create`;
- `warehouse.stock.view` для read-only проверки доступности на Warehouse Query boundary (Warehouse-owned, не дублируется Production).

---

# 21. Атомарность Release ↔ Consumption

Document-driven invariants:

- Production business document проводится целиком или не проводится;
- запрещены состояния «материал списан, но Release не зафиксирован» и «Release проведён, но Consumption не выполнен».

### Orchestration-модель

Production application orchestration открывает одну локальную ACID-транзакцию и внутри неё проводит Warehouse-owned Consumption и Production-owned Release (ADR-036).

```text
Production application orchestration
        │
        ▼
single ACID transaction
        │
        ├── Warehouse Consumption document
        │       └── Warehouse stock changes
        │
        └── Production Release document
                └── Production state changes
```

Последовательность внутри одной транзакции (P1-4 durable consumption origin):

1. создаётся Production Release DRAFT (Document Engine assigns document UUID + number);
2. Production resolves the customer order number via OM Public Query and builds opaque `ConsumptionOrigin` (document type `production.release`, draft id/number, order number list);
3. проводится Warehouse Consumption через Warehouse public `consume` with that origin metadata (persisted on the Warehouse operation; informational only);
4. проводится Production Release POST (same document id) через Production-owned document command;
5. при любой ошибке любого участника откатывается вся транзакция (включая origin metadata);
6. Domain Events публикуются только after-commit общего успешного commit.

One Release call always belongs to one `sourceOrderId`. Multi-order UI workflows invoke `releaseProducts` per order; Warehouse must never invent cross-order attribution.

Оба документа проводятся в одной транзакции. Production **не** становится владельцем Warehouse Consumption и **не** пишет в таблицы Warehouse. Warehouse command применяет только Warehouse business rules. Production command применяет только Production business rules. Application orchestration задаёт atomic application boundary, но не присваивает себе ownership данных другой Capability.

Rollback включает Stock Position, Warehouse Movement, Warehouse Consumption payload/state, Warehouse document metadata и lifecycle journal, Production state, Production Release payload/state, Production document metadata и Production lifecycle journal.

Механизм атомарности — ADR-036 / Document Engine Specification v1.2 (REQUIRED joins ambient transaction). ADR-035 остаётся бизнес-границей.

---

# 22. Audit

Автоматически аудитируются:

- принятие заказа в производство;
- проверка материалов;
- создание складского перемещения из Production;
- подтверждение получения;
- выпуск;
- отклонения plan/fact;
- отмена производства.

Дополнительных действий пользователя ради аудита не требуется.

Не аудитируются промежуточные вычисления и внутренние сервисные шаги без бизнес-значения.

---

# 23. UI / рабочее место Production

Одно основное рабочее место. Основной объект UI — **Заказ**.

Показывать:

- номер заказа;
- клиента;
- позиции/изделия;
- общий производственный статус (Order Production View);
- состояние материалов;
- наличие связанных Cutting Plan (по материалам);
- краткую историю действий;
- вкладки карточки заказа: «Обзор», «Позиции», «Списанные материалы» (§15.4).

Команды:

```text
Принять в производство
Проверить наличие материалов
Создать перемещение материалов
Подтвердить получение
Выпустить изделия
Отменить производство заказа
```

После реализации Stage 8:

- заказы запущенной партии визуально объединяются в раскрываемый контейнер;
- доступны команды совместного запуска и завершения партии при наличии прав;
- обычная отмена отдельного заказа внутри запущенной партии недоступна.

Карты раскроя открываются из раздела «Оптимизация раскроя», не как MES-операции Production.

Не перегружать пользователя: Document ID, Domain Events, Processing Records, техническим lifecycle DE, маршрутами и MES-операциями. Документы создаются системой внутри.

---

# 24. Invariants

1. Production не изменяет данные Order Management.
2. Production не изменяет Specification.
3. Production state идентифицируется `Order ID` + `Order Item ID` + `Specification ID` без Order Item Revision.
4. Order-level production status не хранится как источник истины.
5. Production не изменяет Cutting Plan и не управляет его lifecycle.
6. При отсутствии Cutting Plan потребность — по зафиксированной Specification; Cutting Plan links — 0..N по MaterialReference.
7. Проведённые документы Production immutable.
8. Active production quantity и released quantity не отрицательны; released не превышает ordered.
9. Warehouse никогда не изменяет производственное состояние Production.
10. Списание при выпуске — только со склада производства и только фактическим количеством.
11. Отрицательные складские остатки запрещены.
12. Изменения собственного состояния — только через собственные документы / разрешённую orchestration с документами владельцев данных.

---

# 25. Architecture Rules

## Rule 1

Production — единственный владелец собственного производственного состояния.

## Rule 2

Межмодульное взаимодействие: изменения — через бизнес-документы владельца; чтение — Public Query API; уведомления — Domain Events.

## Rule 3

Warehouse — единственный владелец складских остатков, движений и складских документов.

## Rule 4

Cutting Optimization — единственный владелец Cutting Plan. Production может хранить только набор `MaterialReference → Cutting Plan ID`.

## Rule 5

Order Management — владелец Order / Order Item / Revision / Specification. Production-facing read contract скрывает Revision как обязательную часть состояния Production.

## Rule 6

Нет MES в Stage 7 v1.0.

## Rule 7

Нет отдельного Production Order и нет Material Master.

---

# 26. Version 1.0 Limitations

Входят:

- whole-order accept / cancel;
- item-owned state + computed order view;
- material availability check;
- editable transfer template → Warehouse Transfer;
- receive confirmation via Warehouse;
- Production Release + plan/fact;
- optional Cutting Plan reference (без зависимости от реализации Stage 8);
- Security + Audit + simple workbench UI;
- integration with Order Management и Warehouse.

Не входят:

- MES и всё перечисленное в §2;
- обязательная интеграция runtime Stage 8;
- склад готовой продукции;
- автоматический возврат материалов при отмене;
- частичный запуск отдельных позиций как основной UX;
- управление lifecycle Cutting Plan из Production.

---

# 27. История документа

| Версия | Изменение |
|--------|-----------|
| 1.1 | Предыдущая модель: item/revision-centric launch, READY_FOR_PRODUCTION, партии, Revision Cutting Plan, lifecycle-события Cutting, mutating Public API. |
| 2.0 | Новая согласованная модель Stage 7: order-level UX + item-owned state; без Order Item Revision в Production contract; Cutting Plan как рекомендация без Revision; editable transfer + plan/fact; Public Query vs Application API; Start Gate атомарности Release/Consumption (ADR-033…035). |
| 2.1 | Corrective pass: Production Specification Reference (`Specification ID`); Cutting Plan links 0..N by MaterialReference; restored detailed Cutting Spec alignment; Warehouse Query vs Document commands. |
| 2.2 | Нормативное уточнение §21: shared ACID transaction для Production Release + Warehouse Consumption (ADR-036); ownership без изменений. |
| 2.3 | §15.1.1: cumulative proportional allocation нормативного material plan для partial/repeated Production Release; final Release closes Specification `lineQuantity` exactly; scale 6 / HALF_UP; SPECIFICATION-only scope Stage 7; plan/fact separation сохранена. |
| 2.4 | Production permission shorthand normalized to canonical 3-segment Security PermissionId format. Business semantics unchanged. Warehouse-owned permissions remain Warehouse-owned. |
| 2.5 | §16: partial cancellation preserves RELEASED facts; Orders UI operational status «Частично выполнен» is a presentation/read-model, not a Production enum. |
| 2.6 | Stage 3.5.0 Warehouse boundary alignment (ADR-037): TARGET Material Requirement → Warehouse routing; CURRENT IMPLEMENTATION (fixed mainWarehouse + recommendation formula + Production template) явно отделён; dual quantity / supply-warehouse choice superseded for target; plan/fact Release unchanged. |
| 2.7 | §15.1.1 B3-MA-FIX2: `lineQuantity` = material norm **per one product**; plan/readiness = `Q × R` (cumulative); full close at `Q × N`; aligns Release/Readiness with Material Requirement per-product scaling. |
| 2.8 | P1-4: §21 Release orchestration stamps Warehouse Consumption origin (Release draft id/number + customer order number via OM Public Query) before consume; same outer ACID TX; single-order attribution per release call. |
| 2.9 | §13.1b: per–source-item `product_request_kind` (COUNTED / REPEATED / LEGACY_EXCLUDED); REPEATED bypasses normal coverage with per-request `1..orderedQuantity` ceiling (STANDARD may supply explicit qty only when repeated); Warehouse Demand API unchanged. |
| 2.10 | §15.4 / §18.1 / §23: read-only вкладка «Списанные материалы»; источник — `actual_quantity` проведённых Production Release; агрегация по `material_reference_id`; Public Query `listConsumedMaterials(orderId)`; право `production.order.view`; справочник материалов через `WarehouseReferenceQueryApi` без расширения складских прав пользователя. Заголовок версии приведён к changelog (ранее в шапке оставалось 2.7 при записях 2.8–2.9). |
| 2.11 | STAGE-8-CUTTING-DOCS-000: §3/§17 обновлены; добавлены §17A/§17B — партия Cutting, совместный запуск, отложенное списание оптимизированных материалов, завершение партии, размерный факт без Cutting, совместимость с PROD-CONSUMPTION. Текущий контур без Cutting сохранён. Реализация Stage 8 не начата. |
| 2.12 | Финальная приёмка PO: §17A — испорченный хлыст не блокирует завершение; распределение по полезной длине материала партии; точность Cutting Spec §13.1. §15.1.1 без изменений. |
| 2.13 | STAGE8-000: §17 — ссылка на актуальную Cutting Optimization Specification v2.2. Бизнес-правила Production не изменялись. |

---

# Итог

Production управляет производственным состоянием позиций и простым order-level workflow пользователя, взаимодействуя с Order Management и Warehouse только через утверждённые контракты и не являясь MES.
