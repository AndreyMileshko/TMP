# Order Management Specification

**Document ID:** TMP-SPEC-010
**Status:** Accepted
**Version:** 1.13

---

# 1. Назначение

Order Management — функциональная область TOP Manufacturing Platform (TMP), отвечающая за коммерческий жизненный цикл заказов клиентов, позиций заказов, редакций позиций и неизменяемых спецификаций изделий.

Order Management является единственным владельцом заказов клиентов, позиций заказов, редакций позиций и их спецификаций, а также владельцем строго типизированного бизнес-содержимого (payload) своих документов.

Order Management определяет **какие материалы нужны для изготовления изделия** через Item Specification (строки ACTIVE Revision). Отдельный Material Master в текущей версии TMP **не создаётся** (ADR-032).

Главным объектом платформы является **позиция заказа (Order Item)**. Order Management владеет внутренней моделью Revision. Для **Production-facing** контракта (ADR-033) downstream получает `ACTIVE Order → Order Item → current immutable Specification` + stable opaque `Specification ID` и **не обязан** хранить или требовать `Order Item Revision` в своём состоянии. Warehouse и Cutting читают актуальные данные через Public Query API; Revision остаётся внутренней/исторической моделью Order Management.

Order Management **не владеет** производственным состоянием — оно принадлежит Production.

Order Management **не владеет** складскими остатками, партиями хранения, ячейками, движениями материалов и резервированием — они принадлежат Warehouse.

Данные Order Management могут поступать двумя равноправными каналами MVP (файловый импорт выгрузки и ручной ввод). Оба канала обязаны формировать одинаковые доменные объекты и использовать одни и те же application services, документы, разрешения, правила редакций и persistence contracts. Импорт — **только способ создания**. После перехода в `ACTIVE` поведение **идентично** независимо от канала (ADR-031). Downstream-модули зависят от статусов агрегатов и Public Query API, а не от способа поступления данных.

---

# 2. Цели Order Management

* единое хранение заказов клиентов;
* управление коммерческим жизненным циклом заказа, позиции и редакции позиции;
* хранение коммерческой информации;
* формирование неизменяемой спецификации изделия, привязанной к конкретной Revision;
* владение типизированным payload своих бизнес-документов;
* предоставление данных другим Capability через Public Query API и Domain Events;
* управление изменениями только через бизнес-документы Document Engine;
* идемпотентная обработка проведения документов;
* приём заказа через ручной ввод и через файловый импорт выгрузки расчётной программы (MVP);
* source-neutral граница импорта без зависимости домена от формата файла или внешней СУБД;
* прослеживаемость собственных изменений.

Order Management **не** хранит и **не** вычисляет производственное состояние.

---

# 3. Границы владения

Order Management является единственным владельцем и хранителем:

* Customer Order, коммерческих данных;
* Order Item, признака активности позиции;
* Order Item Revision, номера редакции, признаков active/draft;
* Item Specification (состав изделия, нормы, **материалы в контексте спецификации**: `materialCode`, `materialName`, `color`, `lengthMm`, `lineQuantity`, `unitOfMeasure`);
* количества изделий в Revision (ordered quantity);
* связей между редакциями;
* типизированного payload своих документов (по `DocumentId`);
* processing record проведённых документов;
* истории собственных изменений.

Order Management **не** владеет и **не** хранит (принадлежит другим Capability):

* Production State, `Production Status`, launched/active/released quantity и документы Production — **Production** (item-owned; order view вычисляется);
* Stock Position, резервы, складские движения и документы — **Warehouse**;
* Cutting Plan, Source Bar, Cut Piece и внутренние данные раскроя — **Cutting Optimization**;
* аналитические проекции — **Analytics**;
* платформенные lifecycle и metadata документа (`DocumentId`, тип, заголовок, автор, статус, операции `post`/`unpost`/`close`/`delete`) — **Document Engine**.

| Данные | Владелец |
|---|---|
| Customer Order, Order Item, Revision, Specification, ordered quantity, typed payload, processing record | Order Management |
| Production Status, launched/active/released quantity, документы Production | Production |
| Stock Position, резервы, складские движения | Warehouse |
| Cutting Plan и его внутренние данные | Cutting Optimization |
| Document lifecycle и metadata | Document Engine |

> **Architecture Rule (ADR-019, ADR-028)**
> Order Management не хранит копий данных других Capability; предметный payload документов принадлежит Order Management и не хранится в Platform Core как generic JSON.

---

# 4. Основные архитектурные принципы

1. Главным объектом платформы является позиция заказа (ADR-017).
2. Другие Capability читают актуальные утверждённые данные позиции через Public Query API. Production-facing контракт не требует хранения Order Item Revision в состоянии Production (ADR-033).
3. Спецификация active Revision — единственный источник состава изделия; после утверждения Immutable (ADR-018).
4. Изменение изделия выполняется новой Revision (внутренняя модель OM).
5. Любое изменение агрегатов выполняется только через бизнес-документ Document Engine (ADR-004, Constitution принцип 28).
6. Изменяющие операции не являются внешним Public API; другие Capability используют только Public Query API и Domain Events (ADR-003).
7. Document Engine владеет lifecycle/metadata документа; Order Management владеет типизированным payload, связанным по `DocumentId` (ADR-028).
8. Проведение документа идемпотентно; повторный `onPost` не повторяет бизнес-изменение.
9. Проведённые документы и утверждённое содержимое неизменяемы (ADR-021).
10. Вычисляемые состояния не хранятся (ADR-020).
11. Владелец хранения данных совпадает с владельцем их изменения.
12. Order Management не хранит производственное состояние.

---

# 5. Агрегаты

## 5.1 Customer Order (Aggregate Root)

* **Root:** `CustomerOrder`; **id:** `OrderId` (стабильный).
* **VO/поля:** `OrderNumber` (уникальный), `CustomerRef`/`CustomerName`, `ContractRef`, `SiteRef`, `Direction`, `Currency`, `OrderStatus`, `createdAt`/`updatedAt`, optimistic-lock version.
* **Инварианты:** номер уникален; коммерческие поля изменяются только в `DRAFT`; ссылается на позиции по `OrderItemId`.
* **Изменения:** только через документы `ORDER_*`.
* **Транзакция:** собственная граница.

### Атрибуты Customer Order

| Атрибут | Назначение |
| --- | --- |
| ID (`OrderId`) | Уникальный идентификатор |
| Номер | Уникальный номер заказа |
| Заказчик | Клиент (`CustomerRef` / `CustomerName`) |
| Договор | Основание выполнения |
| Объект | Строительный объект |
| Дата | Дата оформления (`createdAt`) |
| Ответственный | Менеджер |
| Направление | Частное / дилер / корпоративный |
| Валюта | Валюта расчётов |
| Статус | Коммерческий статус (см. §8) |

Не содержит производственных статусов и количеств.

## 5.2 Order Item (Aggregate Root)

* **Root:** `OrderItem` (главный объект); **id:** `OrderItemId` (стабильный на всех редакциях).
* **VO/поля:** набор `OrderItemRevision`, `activeRevisionNumber` (nullable), `draftRevisionNumber` (nullable), `OrderItemStatus`, `ProductCode`, коммерческие поля позиции.
* **Инварианты:**
  * принадлежит одному заказу;
  * не более одной Draft Revision одновременно;
  * `activeRevisionNumber` указывает на последнюю утверждённую Revision;
  * номера редакций монотонно возрастают, не переиспользуются;
  * не хранит производственных статусов/количеств.
* **Изменения:** только через документы позиции/редакции.
* **Транзакция:** агрегат Order Item включает свои Revision и их Specification; создание/обновление/утверждение редакции и заморозка спецификации атомарны в границе Order Item.

### Атрибуты Order Item

| Атрибут | Назначение |
| --- | --- |
| ID (`OrderItemId`) | Стабильный идентификатор позиции |
| Order | Родительский заказ (`OrderId`) |
| External Position Number | Внешний номер расчётной позиции (`externalPositionNumber`); не UUID |
| Код изделия | Код изделия (`ProductCode`); **nullable только в `DRAFT`** (ADR-030 / STAGE5-052A) |
| Наименование | Наименование изделия; **nullable только в `DRAFT`** |
| Active Revision | Номер утверждённой active Revision (nullable) |
| Draft Revision | Номер текущей draft Revision (nullable) |
| Статус | Коммерческий статус позиции (см. §9) |

Коммерческие поля позиции (наименование, код изделия, комментарии, внешний номер позиции), не входящие в Revision/Specification, изменяются документом `ORDER_ITEM_UPDATE`.

**Incomplete DRAFT (позиция):** в статусе `DRAFT` допускается временное отсутствие `productCode` и/или `name` (`null`). Запрещены placeholders (`UNKNOWN`, `N/A`, `IMPORT`, `—`, «Изделие N» и т.п.). `externalPositionNumber` **не** заменяет `productCode`. `materialName` строки спецификации **не** заменяет наименование Order Item. Перед ручным `ORDER_ITEM_REVISION_APPROVE` обязательны заполненные `productCode` и `name`, непустая спецификация и прочие инварианты утверждения. Позиция `ACTIVE`, полученная ручным утверждением, имеет `productCode` и `name`. Import (Final STXT Contract) заполняет `productCode` и `name` из выгрузки и создаёт `ACTIVE` сразу; после создания поведение = обычный `ACTIVE` (ADR-031). Позиция в статусе `CANCELLED` может хранить последнее состояние ранее неполного `DRAFT` (включая `null` commercial fields); это не разрешает редактировать коммерческие поля в `CANCELLED`.

**Количество изделий (`productQuantity`):** семантически — число одинаковых копий расчётного изделия для позиции. В текущей модели значение хранится как `OrderedQuantity` на `OrderItemRevision` (единый источник истины). Не дублировать отдельным полем Item с тем же смыслом. UI-подпись: «Количество изделий». Правила: `productQuantity != null`, целое число `> 0`.

## 5.3 Order Item Revision (сущность в границе Order Item)

* **id:** `OrderItemId` + `RevisionNumber`.
* **VO:** `RevisionNumber`, `RevisionStatus` (`DRAFT` | `ACTIVE`), `OrderedQuantity` (= `productQuantity`), ссылка на предыдущую Revision, ссылка на `ItemSpecification`.
* **Инварианты:** номер уникален в позиции; ровно одна Specification на Revision; после `ACTIVE` — Immutable; предыдущие Revision не изменяются и не удаляются.

## 5.4 Item Specification (значимый объект в границе Revision)

* **id (внутренний/композитный):** привязан к `OrderItemId` + `RevisionNumber`.
* **`SpecificationId` (stable opaque):** публичный стабильный идентификатор immutable Specification для downstream (Production и др.). Не раскрывает номер Revision. После утверждения Revision значение `SpecificationId` неизменяемо.
* **Состав строки (MVP target):** `materialCode`, `materialName`, `color` (nullable), `lengthMm` (nullable), `lineQuantity` (> 0), `unitOfMeasure`.
* **Стабильная идентификация строки (Stage 8, будущая реализация):** production-facing контракт отдаёт `lineNumber` (целое `≥ 1`, уникальное внутри Specification). Номер строки стабилен для данной immutable Specification. Коммерческая модель Revision не меняется.
* **Не содержит:** складских остатков, партий, резервов, производственных количеств, `orientation` / `placement` / направления детали, поля `consumptionNorm` как замены длине или количеству.
* **Инвариант:** после утверждения Revision Immutable (ADR-018).

### Атрибуты строки спецификации (MVP)

| Атрибут | Назначение | Правила |
| --- | --- | --- |
| `materialCode` | Внешний артикул / код материала | non-blank; не внутренний UUID |
| `materialName` | Наименование материала | non-blank; может содержать символ `/` |
| `color` | Цвет как производственный снимок | nullable, если цвет неприменим; одинаковый артикул с разным цветом — разные потребности |
| `lengthMm` | Длина одной детали, мм | `null` = неприменимо; если задано — `> 0`; `<= 0` — ошибка; не хранить строку с суффиксом «мм» |
| `lineQuantity` | Общее число одинаковых элементов строки для расчётной позиции | `!= null`, `> 0`; **запрещено** умножать на `productQuantity` повторно |
| `unitOfMeasure` | Единица измерения количества строки | обязательна в домене; для STXT/ручного MVP по умолчанию «шт», пока нет справочника материалов |

**`consumptionNorm`:** в подтверждённом процессе MVP отдельного бизнес-смысла нет. Не использовать как замену `lengthMm`, `lineQuantity` или `productQuantity`. Планируется безопасное удаление/замена в рамках STAGE5-051 (см. анализ текущей реализации). Warehouse / Production / Cutting Optimization на этот контракт не опираются.

**Ориентация / расположение:** исключены из модели. Не добавлять `orientation`, `placement`, `positionDirection`, `VERTICAL`, `HORIZONTAL`.

---

# 6. Revision model: active и draft

## 6.1 Разделение

Для позиции различаются:

* **`activeRevision`** — последняя утверждённая Revision:
  * Immutable;
  * доступна через Public Query API как источник current immutable Specification;
  * Production-facing consumers могут получать Specification без хранения номера Revision в своём состоянии (ADR-033);
  * сохраняется и доступна по точному `RevisionNumber` для истории OM;
  * является единственной Revision, возвращаемой во внешний Public Query API как производственная спецификация.
* **`draftRevision`** — необязательная Revision в разработке:
  * не заменяет `activeRevision` до утверждения;
  * недоступна другим Capability как производственная спецификация;
  * редактируется до утверждения (документ `ORDER_ITEM_REVISION_UPDATE`);
  * после утверждения становится новой `activeRevision`;
  * предыдущая `activeRevision` остаётся Immutable и доступной по истории.

Одновременно у позиции существует не более одной Draft Revision.

## 6.2 Создание новой Revision (для active позиции)

Документ `ORDER_ITEM_REVISION_CREATE`:

* создаёт `Revision N+1` в статусе `DRAFT`;
* не изменяет действующую `activeRevision`;
* не изменяет коммерческий статус позиции;
* допускает копирование данных предыдущей Revision как начальное значение;
* не изменяет предыдущую Revision;
* требует отсутствия уже существующей Draft Revision.

## 6.3 Редактирование Draft Revision

Документ `ORDER_ITEM_REVISION_UPDATE` изменяет только текущую Draft Revision (спецификация, количество). Использование `ORDER_ITEM_UPDATE` для изменения Revision/Specification запрещено — `ORDER_ITEM_UPDATE` работает только с коммерческими полями позиции.

## 6.4 Утверждение Revision

Документ `ORDER_ITEM_REVISION_APPROVE` атомарно:

1. проверяет наличие Draft Revision;
2. проверяет полноту и корректность Item Specification;
3. делает Draft Revision Immutable;
4. назначает её новой `activeRevision`;
5. удаляет ссылку `draftRevision`;
6. сохраняет предыдущую active Revision без изменений;
7. публикует `OrderItemRevisionApproved` (после commit).

Другие Capability получают актуальные данные через Public Query API. Production связывает собственное состояние с `Order Item ID` (ADR-033) и читает current immutable Specification без обязательного хранения номера Revision. Историческая адресация `OrderItemId` + `RevisionNumber` остаётся валидной внутри Order Management и для audit/history query. Смена `activeRevision` не делает предыдущую Revision недействительной для уже зафиксированной истории OM.

---

# 7. Неизменяемость спецификации

После утверждения Revision её Item Specification становится **Immutable** (нельзя изменить/добавить/удалить материал, изменить количество или нормы). Изменение изделия — только новой Revision или новой позицией. Предыдущие Revision и спецификации не изменяются и не удаляются (ADR-018, ADR-021).

---

# 8. Коммерческий жизненный цикл Customer Order

## 8.1 Статусы (Stage 5 + ADR-031)

| Статус | Назначение |
| --- | --- |
| `DRAFT` | Черновик заказа (ручной путь) |
| `APPROVED` | Коммерчески утверждён (ручной путь); ещё не downstream-ready |
| `ACTIVE` | Downstream-ready производственный эталон; **одинаков** вне зависимости от способа создания |
| `CANCELLED` | Заказ отменён (только из `DRAFT` в Stage 5) |

Статусы `IN_PROGRESS` и `COMPLETED` **исключены** из Stage 5. Customer Order не связывается автоматически с `Production Status`.

Долгоживущий `OrderStatus.IMPORT` **не вводится**. Признаки происхождения (`OrderOrigin`, import metadata, checksum registry) **запрещены** (ADR-031).

## 8.2 Transition matrix — Customer Order

| From | To | Business document / operation | Required capability | Preconditions | Forbidden conditions | Domain event |
| --- | --- | --- | --- | --- | --- | --- |
| (none) | `DRAFT` | `ORDER_CREATE` | `order.order.create` | уникальный номер | дублирующий номер | `OrderCreated` |
| `DRAFT` | `DRAFT` | `ORDER_UPDATE` | `order.order.edit` | заказ в `DRAFT` | изменение `APPROVED`/`ACTIVE`/`CANCELLED` | `OrderUpdated` |
| `DRAFT` | `APPROVED` | `ORDER_APPROVE` | `order.order.approve` | ≥ 1 ACTIVE item; коммерческие поля полны (ADR-030) | утверждение без активных позиций / без коммерции | `OrderApproved` |
| `APPROVED` | `ACTIVE` | `ORDER_ACTIVATE` | `order.order.approve` (или отдельное — при реализации) | заказ `APPROVED` | активация `DRAFT`/`CANCELLED` | `OrderActivated` (или согласованный) |
| (none) | `ACTIVE` | IMPORT confirm: create docs → `ORDER_ITEM_REVISION_APPROVE` → `ORDER_APPROVE` (import gates) → `ORDER_ACTIVATE` | import permission set текущего flow | валидный batch; **уникальный `orderNumber`**; Final STXT fields | существующий номер; placeholders; прямая активация агрегата | `OrderCreated` + approve/activate events |
| `DRAFT` | `CANCELLED` | `ORDER_CANCEL` | `order.order.cancel` | заказ в `DRAFT` | отмена `APPROVED`/`ACTIVE` (запрещено в Stage 5) | `OrderCancelled` |

Переходы `APPROVED → CANCELLED` и `ACTIVE → CANCELLED` **запрещены в Stage 5**.

`ACTIVE` (любого происхождения): прямое редактирование header **запрещено**. После передачи заказа в работу (`ACTIVE`) позиции, спецификации и Revision N+1 **также запрещены**: производственный baseline неизменяем. Новый производственный запуск требует **нового заказа**, а не новой Revision.

---

# 9. Коммерческий жизненный цикл Order Item

## 9.1 Статусы (Stage 5)

| Статус | Назначение |
| --- | --- |
| `DRAFT` | Позиция формируется; работа с Draft Revision (ручной путь) |
| `ACTIVE` | Есть ≥ 1 ACTIVE Revision; доступна другим Capability; поведение едино |
| `CANCELLED` | Позиция отменена (только из `DRAFT`) |

Производственные статусы не являются статусами Order Item.

## 9.2 Transition matrix — Order Item

| From | To | Business document / operation | Required capability | Preconditions | Forbidden conditions | Domain event |
| --- | --- | --- | --- | --- | --- | --- |
| (none) | `DRAFT` | `ORDER_ITEM_CREATE` | `order.item.create` | родительский заказ в `DRAFT` | добавление позиции в `APPROVED`/`ACTIVE`/`CANCELLED` заказ | `OrderItemCreated`, `OrderItemRevisionCreated` |
| `DRAFT` | `DRAFT` | `ORDER_ITEM_UPDATE` / `ORDER_ITEM_REVISION_UPDATE` | `order.item.edit` / `order.revision.edit` | позиция `DRAFT` | изменение состава через `ORDER_ITEM_UPDATE` | `OrderItemUpdated` / `OrderItemRevisionUpdated` |
| `DRAFT` | `ACTIVE` | `ORDER_ITEM_REVISION_APPROVE` | `order.item.approve` | Draft Revision валидна; commercial item полны (ADR-030) | утверждение без спецификации / без коммерции | `OrderItemRevisionApproved` (Revision → `ACTIVE`) |
| `ACTIVE` | `ACTIVE` | `ORDER_ITEM_REVISION_CREATE` → update* → approve | `order.revision.create`, `order.revision.edit`, `order.item.approve` | родительский заказ ещё `DRAFT`; текущая Revision `ACTIVE`, нет открытой Draft | родительский заказ `APPROVED`/`ACTIVE`/`CANCELLED`; вторая Draft | revision events |
| (none) | `ACTIVE` | IMPORT operation | import permission set | валидная позиция + спецификация batch | placeholders; частичный импорт | create + ACTIVE landing events |
| `DRAFT` | `CANCELLED` | `ORDER_ITEM_CANCEL` | `order.item.cancel` | позиция `DRAFT` | отмена ACTIVE (запрещено в Stage 5) | `OrderItemCancelled` |

\* draft update необязателен.

Переход `ACTIVE → CANCELLED` **запрещён в Stage 5**.

Прямое редактирование ACTIVE позиции/спецификации запрещено для **любого** ACTIVE. Revision N+1 разрешена **только пока родительский заказ в `DRAFT`**. После `ORDER_ACTIVATE` / «Передать в работу» N+1 запрещена.

## 9.3 Transition matrix — Order Item Revision

| From | To | Business document / operation | Required capability | Preconditions | Forbidden conditions | Domain event |
| --- | --- | --- | --- | --- | --- | --- |
| (none) | `DRAFT` | `ORDER_ITEM_CREATE` / `ORDER_ITEM_REVISION_CREATE` | `order.item.create` / `order.revision.create` | для N+1: родительский заказ `DRAFT`; предыдущая `ACTIVE`, нет Draft | родительский заказ не `DRAFT`; вторая Draft | `OrderItemRevisionCreated` |
| `DRAFT` | `DRAFT` | `ORDER_ITEM_REVISION_UPDATE` | `order.revision.edit` | Revision в `DRAFT` | правка ACTIVE Revision | `OrderItemRevisionUpdated` |
| `DRAFT` | `ACTIVE` | `ORDER_ITEM_REVISION_APPROVE` | `order.item.approve` | спецификация валидна; commercial gates ручного пути | невалидная спецификация | `OrderItemRevisionApproved` |
| (none) | `ACTIVE` | IMPORT operation | import permission set | спецификация batch валидна | placeholders | create + ACTIVE |

После `ACTIVE` спецификация Immutable; актуальность — `activeRevisionNumber`. «Specification ACTIVE» = спецификация текущей ACTIVE Revision (отдельный enum не вводится).

## 9.4 Разделение жизненных циклов

```text
Customer Order commercial lifecycle → §8 (Order Management)
Order Item commercial lifecycle     → §9.2 (Order Management)
Order Item Revision lifecycle       → §9.3 (Order Management)
Production lifecycle                → Production Specification (Production)
```

Production lifecycle не входит в Stage 5.

## 9.5 Uniform ACTIVE (ADR-031)

Подтверждение: после достижения `ACTIVE` нет ветвления логики по каналу создания. Warehouse, Production, UI read-only direct-edit и Revision flow используют только статусы агрегатов.

---

# 10. Производственное состояние (внешнее)

Производственное состояние принадлежит Production и связывается им с `Order Item ID`, `Order ID` и зафиксированным `Specification ID` (Production Specification Reference). Order Management не хранит `Production Status`, производственные количества и документы Production; при необходимости читает состояние через Production Public Query API. Общий производственный статус заказа вычисляется Production и не хранится Order Management (ADR-020, ADR-033).

---

# 11. Типизированный payload бизнес-документа (ADR-028)

## 11.1 Владение и хранение

* Document Engine владеет lifecycle и metadata документа (`DocumentId`, тип, заголовок, статус, `post`/`unpost`/`close`/`delete`, вызов `DocumentProcessor`).
* Order Management владеет строго типизированным business payload своих документов.
* Payload:
  * **не** хранится в `DocumentMetadata`;
  * **не** является generic JSON внутри Platform Core;
  * **не** изменяет публичную модель Document Engine;
  * хранится Order Management отдельно (собственный persistence port и adapter);
  * связывается с платформенным документом через `DocumentId`;
  * имеет строго типизированную Java-модель на тип документа;
  * редактируется только внутренними UI/Application use cases Order Management;
  * недоступен другим Capability для прямого чтения или изменения.

## 11.2 Payload identity

Каждый payload содержит или определяет:

```text
DocumentId          — главный идентификатор payload
DocumentTypeCode
PayloadSchemaVersion
PayloadRevision      — optimistic lock черновика
CreatedAt
UpdatedAt
```

Не создаётся отдельный бизнес-документ Order Management, не связанный с платформенным `DocumentId`.

## 11.3 Изменяемость payload

Payload изменяем только пока платформенный документ в редактируемом Draft-состоянии. После начала успешного проведения payload становится Immutable: его нельзя заменить или исправить; исправление — новым документом; историческое содержимое сохраняется. Optimistic locking черновика — через `PayloadRevision`.

## 11.4 Поток

```text
Order Management UI
  -> Document Engine: create platform document
  -> Document Engine returns DocumentId
  -> Order Management stores typed draft payload by DocumentId
  -> User edits typed draft payload (ORDER_*_UPDATE use cases)
  -> User requests document posting
  -> Document Engine starts posting operation (transactional)
  -> Document Engine calls Order Management DocumentProcessor.onPost(context)
  -> DocumentProcessor reads DocumentId from context.document().id()
  -> loads typed payload from Order Management repository
  -> validates payload schema version, optimistic lock, preconditions
  -> checks processing record (idempotency guard)
  -> creates internal application command
  -> changes aggregate
  -> persists aggregate
  -> writes processing record
  -> requests Domain Event publication via public TransactionalEventPublisher (delivered after commit)
  -> onPost returns void
```

## 11.5 Физическая модель хранения payload

Payload хранится в реляционной модели схемы `order_management` строго типизированными таблицами. JSON и Java-сериализация **не используются**.

Общие metadata payload — в таблице `order_document_payload`:

```text
order_document_payload
  document_id            (PK, = platform DocumentId)
  document_type_code
  payload_schema_version
  payload_revision       (optimistic lock)
  created_at
  updated_at
```

Бизнес-поля хранятся в typed-таблицах по назначению документа; каждая связана с `order_document_payload` через `document_id` (PK и FK):

```text
order_create_payload
order_update_payload
order_status_payload                     (общая для ORDER_APPROVE и ORDER_CANCEL — одинаковая структура)

order_item_create_payload
order_item_update_payload
order_item_status_payload                (общая для ORDER_ITEM_CANCEL и статусных изменений позиции)

order_item_revision_create_payload
order_item_revision_update_payload
order_item_revision_approve_payload

order_item_revision_payload_line         (строки спецификации редакции; коллекция)
```

Правила физической модели:

* каждая typed-таблица имеет `document_id` как PK и FK на `order_document_payload(document_id)`;
* optimistic locking payload — через `order_document_payload.payload_revision`;
* коллекции спецификации хранятся отдельными строками в `order_item_revision_payload_line` (по `document_id`, с номером строки), не как сериализованное поле;
* при удалении непроведённого Draft-документа удаляются все typed-данные payload (каскад по `document_id`);
* после успешного проведения payload становится immutable (запрет UPDATE/DELETE строк payload проведённого документа);
* status-payload таблицы допустимо объединять только при полностью совпадающей структуре;
* JSON-поля и Java-сериализация запрещены; все поля — типизированные колонки.

---

# 12. Транзакционная модель (по публичному контракту Document Engine)

Транзакционный контракт зафиксирован в Document Engine Specification (v1.1). Order Management опирается только на публичный контракт и **не импортирует** внутренние классы Document Engine.

Публичный контракт:

* `DocumentOperationContext.document()` возвращает `DocumentMetadata` с `DocumentId` (`id()`), доступным во всех hook'ах Document Processor, включая `onPost`.
* `DocumentProcessor` вызывается **внутри** транзакции lifecycle-операции (create/post/unpost/close/delete).
* Ошибка Document Processor откатывает в одной транзакционной границе изменения Capability, metadata документа и записи lifecycle journal.
* События, публикуемые после успешного commit, доставляются через публичный контракт платформы `TransactionalEventPublisher.publishAfterCommit(DomainEvent)`; при rollback событие не публикуется.

Следствие для Order Management:

* изменение агрегата, запись processing record и результат обработки выполняются в `onPost` и участвуют в **той же** транзакционной границе lifecycle-операции;
* при исключении в `onPost` вся транзакция откатывается атомарно (документ не переходит в `POSTED`, агрегат не изменяется, processing record не создаётся, событие не публикуется);
* доменные события Order Management публикуются исключительно через публичный `TransactionalEventPublisher` (реализация — Spring transaction synchronization adapter платформы/Document Engine), без прямого использования Platform Core `EventBus` внутри транзакции и без импорта внутренних классов Document Engine.

Атомарность требуемого набора (processor → aggregate → processing record → posting result; событие после commit) гарантирована публичным транзакционным контрактом Document Engine. Публичный контракт `TransactionalEventPublisher` вводится отдельной prerequisite-задачей очереди Stage 5 **до** первого Order Management Document Processor.

---

# 13. Бизнес-документы

## 13.1 Каталог (Stage 5)

| Document type code | Business name | Application command | Affected aggregate | Required capability | Result | Domain event |
| --- | --- | --- | --- | --- | --- | --- |
| `ORDER_CREATE` | Создание заказа | `createOrder` | Customer Order | `order.order.create` | заказ `DRAFT` | `OrderCreated` |
| `ORDER_UPDATE` | Изменение заказа (коммерческие поля) | `updateOrder` | Customer Order | `order.order.edit` | обновлён заказ | `OrderUpdated` |
| `ORDER_APPROVE` | Утверждение заказа (`DRAFT→APPROVED`) | `approveOrder` | Customer Order | `order.order.approve` | заказ `APPROVED` | `OrderApproved` |
| `ORDER_ACTIVATE` | Release заказа (`APPROVED→ACTIVE`; ADR-031) | `activateOrder` | Customer Order | `order.order.approve` (или отдельное — при реализации) | заказ `ACTIVE` | `OrderActivated` (или согласованный) |
| `ORDER_CANCEL` | Отмена заказа (только из `DRAFT`) | `cancelOrder` | Customer Order | `order.order.cancel` | заказ `CANCELLED` | `OrderCancelled` |
| `ORDER_ITEM_CREATE` | Создание позиции | `createOrderItem` | Order Item | `order.item.create` | позиция `DRAFT` + Revision 1 `DRAFT` | `OrderItemCreated`, `OrderItemRevisionCreated` |
| `ORDER_ITEM_UPDATE` | Изменение коммерческих полей позиции | `updateOrderItem` | Order Item | `order.item.edit` | обновлены коммерческие поля | `OrderItemUpdated` |
| `ORDER_ITEM_REVISION_UPDATE` | Изменение Draft Revision (spec/количество) | `updateOrderItemRevision` | Order Item | `order.revision.edit` | обновлена Draft Revision | `OrderItemRevisionUpdated` |
| `ORDER_ITEM_REVISION_APPROVE` | Утверждение редакции | `approveOrderItemRevision` | Order Item | `order.item.approve` | Revision `ACTIVE` (Immutable), позиция `ACTIVE`, active Revision обновлён | `OrderItemRevisionApproved` |
| `ORDER_ITEM_CANCEL` | Отмена позиции (только из `DRAFT`) | `cancelOrderItem` | Order Item | `order.item.cancel` | позиция `CANCELLED` | `OrderItemCancelled` |
| `ORDER_ITEM_REVISION_CREATE` | Создание новой Draft Revision | `createOrderItemRevision` | Order Item | `order.revision.create` | новая Revision `DRAFT` | `OrderItemRevisionCreated` |

## 13.2 Policy по каждому типу документа

| Document type | payload type | payload schema version | post policy | unpost policy | close policy | delete policy | idempotency key |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `ORDER_CREATE` | `OrderCreatePayload` | v1 | single change → create order | NOT SUPPORTED | no business change | draft only, removes payload | `DocumentId + POST` |
| `ORDER_UPDATE` | `OrderUpdatePayload` | v1 | single change → update commercial fields | NOT SUPPORTED | no business change | draft only, removes payload | `DocumentId + POST` |
| `ORDER_APPROVE` | `OrderApprovePayload` | v1 | single change → approve order | NOT SUPPORTED | no business change | draft only, removes payload | `DocumentId + POST` |
| `ORDER_CANCEL` | `OrderCancelPayload` | v1 | single change → cancel draft order | NOT SUPPORTED | no business change | draft only, removes payload | `DocumentId + POST` |
| `ORDER_ITEM_CREATE` | `OrderItemCreatePayload` | v1 | create item + Revision 1 draft | NOT SUPPORTED | no business change | draft only, removes payload | `DocumentId + POST` |
| `ORDER_ITEM_UPDATE` | `OrderItemUpdatePayload` | v1 | update commercial item fields | NOT SUPPORTED | no business change | draft only, removes payload | `DocumentId + POST` |
| `ORDER_ITEM_REVISION_UPDATE` | `OrderItemRevisionUpdatePayload` | v1 | update draft revision spec/qty | NOT SUPPORTED | no business change | draft only, removes payload | `DocumentId + POST` |
| `ORDER_ITEM_REVISION_APPROVE` | `OrderItemRevisionApprovePayload` | v1 | approve draft revision → active | NOT SUPPORTED | no business change | draft only, removes payload | `DocumentId + POST` |
| `ORDER_ITEM_CANCEL` | `OrderItemCancelPayload` | v1 | cancel draft item | NOT SUPPORTED | no business change | draft only, removes payload | `DocumentId + POST` |
| `ORDER_ITEM_REVISION_CREATE` | `OrderItemRevisionCreatePayload` | v1 | create new draft revision | NOT SUPPORTED | no business change | draft only, removes payload | `DocumentId + POST` |

Документы без конкретного бизнес-смысла не добавляются.

---

# 14. Document lifecycle policy (общая)

## 14.1 `onPost`

Сигнатура: `void DocumentProcessor.onPost(DocumentOperationContext context)` — ничего не возвращает.

* загружает typed payload по `DocumentId`;
* проверяет idempotency guard (см. §16): при наличии processing record завершается как already processed без повторного изменения;
* проверяет `PayloadSchemaVersion`;
* проверяет optimistic lock (`PayloadRevision`);
* валидирует предусловия и состояние документа;
* выполняет единственное бизнес-изменение агрегата;
* записывает processing record;
* запрашивает публикацию Domain Event через публичный `TransactionalEventPublisher` (доставка после commit).

Публичный повторный вызов `DocumentEngine.postDocument(documentId)` для уже проведённого документа отклоняется lifecycle validation Document Engine (документ не в `DRAFT`) — на уровень processor он не доходит. Idempotency guard в §16 защищает от повторной или конкурентной обработки в пределах одного проведения.

## 14.2 `onUnpost`

Для проведённых бизнес-документов Order Management: **UNPOST IS NOT SUPPORTED**. `onUnpost` отклоняет операцию (бросает исключение), поэтому распроведение не отменяет бизнес-изменение. Исправление — отдельными компенсационными документами (future scope).

## 14.3 `onDelete`

Разрешено только для непроведённого Draft-документа:

* бизнес-агрегаты не изменяются;
* capability-owned draft payload удаляется;
* processing record отсутствует;
* Domain Event не публикуется.

Удаление проведённого документа запрещено (Document Engine требует `DRAFT` для delete).

## 14.4 `onClose`

* не изменяет бизнес-агрегаты;
* не является компенсацией;
* не удаляет payload;
* сохраняет историю;
* только завершает platform lifecycle документа (если разрешено Document Engine).

---

# 15. Public API

## 15.1 Public Query API (для других Capability и UI, read-only)

```text
searchOrders(criteria, pageRequest)
getOrder(orderId)
getOrderItems(orderId, pageRequest)
getOrderItem(orderItemId)
getOrderItemRevisions(orderItemId, pageRequest)
getOrderItemRevision(orderItemId, revisionNumber)
getActiveOrderItemRevision(orderItemId)
getItemSpecification(orderItemId, revisionNumber)
getCurrentItemSpecification(orderItemId)   // current Spec + SpecificationId; без требования к caller хранить Revision
getSpecificationById(specificationId)      // чтение immutable Specification по стабильному ID
```

Production-facing convenience:

* `getCurrentItemSpecification(orderItemId)` возвращает действующую Specification ACTIVE Item **и** `SpecificationId`.
* Production при Launch сохраняет `SpecificationId` и далее читает `getSpecificationById(specificationId)`.
* Callers Production **не** обязаны сохранять revision number в Production state.
* Cutting и Production используют `SpecificationId` для проверки актуальности. При смене current Specification downstream обнаруживает несоответствие и не переключается автоматически.
* Production-facing `SpecificationLineDto` расширяется полем `lineNumber` без возврата Revision (будущая реализация Stage 8).
### 15.1.1 Order search criteria

Минимальные фильтры (только существующие в модели поля):

* order number;
* order status;
* customer reference / customer name;
* created from;
* created to.

### 15.1.2 Пагинация

```text
default page size: 50
maximum page size: 100
page index: zero-based
default sort: createdAt DESC, orderId DESC
```

Разрешены только явно перечисленные sort fields (`createdAt`, `orderId`, `orderNumber`, `status`).

### 15.1.3 DTO

Query DTO:

* содержат только данные Order Management;
* не содержат `Production Status`, Stock Position, Cutting Plan;
* не раскрывают persistence entities;
* различают active и draft Revision;
* **не** возвращают draft Revision другим Capability. Draft Revision доступна только внутреннему UI use case Order Management. Для межмодульного Public Query API доступна только утверждённая `activeRevision`.

## 15.2 Внутренний Application API (только Document Processors Order Management)

```text
createOrder(...)            updateOrder(...)            approveOrder(...)         cancelOrder(...)
createOrderItem(...)        updateOrderItem(...)        cancelOrderItem(...)
createOrderItemRevision(...) updateOrderItemRevision(...) approveOrderItemRevision(...)
```

Не предоставляются другим Capability; не заменяют документы; вызываются только Document Processor'ами внутри проведения (ADR-003, ADR-004, ADR-028).

## 15.3 Public API не предоставляет

Операций запуска производства, готовности, выпуска, карт раскроя, складских документов, резервирования, изменения производственных статусов/остатков — принадлежат другим Capability.

---

# 16. Idempotency и processing record

Для каждого проведённого документа существует processing record:

```text
DocumentId
DocumentTypeCode
Operation           (POST)
ProcessingStatus
PayloadRevision
ProcessedAt
ResultReference
```

Уникальное ограничение: `DocumentId + Operation`.

**Публичный уровень.** Повторный вызов `DocumentEngine.postDocument(documentId)` для уже проведённого документа отклоняется lifecycle validation Document Engine (документ не в `DRAFT`). Публичный повторный post не «возвращает сохранённый результат» — он отклоняется.

**Уровень processor (idempotency guard).** Idempotency применяется внутри `DocumentProcessor` для защиты от повторной или конкурентной обработки в пределах проведения. При уже существующей processing record:

* агрегат повторно не изменяется;
* событие повторно не публикуется;
* новая processing record не создаётся;
* processor завершается без ошибки как already processed;
* `ResultReference` остаётся внутренним значением (не возвращается наружу);
* `DocumentProcessor.onPost()` ничего не возвращает (`void`).

Idempotency guard применяется в той же согласованной транзакционной границе, что и изменение агрегата (§12).

---

# 17. Domain Events

Публикуются только после commit (ADR-021) через публичный контракт `TransactionalEventPublisher.publishAfterCommit(DomainEvent)`; Order Management не импортирует внутренние классы Document Engine. `OrderItemRevisionApproved` остаётся событием OM для подписчиков, которым нужна история Revision; Production **не обязан** подписываться на него для поддержания item production state (ADR-033). События Production/Warehouse/Cutting Order Management не публикует.

| Event type | Source operation | Moment | Minimal payload | Consumers | Idempotency id |
| --- | --- | --- | --- | --- | --- |
| `OrderCreated` | `createOrder` | после commit | eventId, orderId, actor, correlationId | внутренние | `orderId`+eventId |
| `OrderUpdated` | `updateOrder` | после commit | eventId, orderId, actor | внутренние | `orderId`+eventId |
| `OrderApproved` | `approveOrder` | после commit | eventId, orderId, actor | внутренние | `orderId`+eventId |
| `OrderCancelled` | `cancelOrder` | после commit | eventId, orderId, actor | внутренние | `orderId`+eventId |
| `OrderItemCreated` | `createOrderItem` | после commit | eventId, orderId, orderItemId, actor | внутренние | `orderItemId`+eventId |
| `OrderItemUpdated` | `updateOrderItem` | после commit | eventId, orderItemId, actor | внутренние | `orderItemId`+eventId |
| `OrderItemRevisionCreated` | `createOrderItem` (Rev1)/`createOrderItemRevision` | после commit | eventId, orderItemId, revision, actor | внутренние | `orderItemId`+revision+eventId |
| `OrderItemRevisionUpdated` | `updateOrderItemRevision` | после commit | eventId, orderItemId, revision, actor | внутренние | `orderItemId`+revision+eventId |
| `OrderItemRevisionApproved` | `approveOrderItemRevision` | после commit | eventId, orderId, orderItemId, revision, actor, correlationId | Warehouse, Cutting; Production — optional (не требуется для item state, ADR-033) | `orderItemId`+revision+eventId |
| `OrderItemCancelled` | `cancelOrderItem` | после commit | eventId, orderId, orderItemId, actor | внутренние | `orderItemId`+eventId |

Отдельные события `ItemSpecificationCreated/Approved` не публикуются: спецификация создаётся и замораживается вместе с Revision (представлено `OrderItemRevisionCreated`/`OrderItemRevisionApproved`).

---

# 18. Security

Security выполняет проверку разрешений; Order Management определяет требуемую capability. Коды — 3 сегмента `<area>.<resource>.<action>` (формат Security `PermissionId`).

| Capability code | Действие |
| --- | --- |
| `order.order.view` | Просмотр заказов |
| `order.order.create` | Создание заказа |
| `order.order.edit` | Изменение заказа |
| `order.order.approve` | Утверждение заказа |
| `order.order.cancel` | Отмена заказа (draft) |
| `order.item.view` | Просмотр позиций и редакций |
| `order.item.create` | Создание позиции |
| `order.item.edit` | Изменение коммерческих полей позиции |
| `order.item.approve` | Утверждение редакции позиции |
| `order.item.cancel` | Отмена позиции (draft) |
| `order.revision.create` | Создание новой Draft Revision |
| `order.revision.edit` | Изменение Draft Revision |
| `order.specification.view` | Просмотр спецификации |

---

# 19. Persistence scope

Схема `order_management`:

* `orders`;
* `order_items` (active/draft revision pointers, коммерческий статус, признак активности);
* `order_item_revisions` (`order_item_id`, `revision_number`, `revision_status`, `ordered_quantity`, ссылка на предыдущую);
* `item_specifications`, `item_specification_lines` (по `order_item_id` + `revision_number`);
* типизированный payload документов — физическая модель §11.5: общая `order_document_payload` (ключ `document_id`) + typed-таблицы (`order_create_payload`, `order_update_payload`, `order_status_payload`, `order_item_create_payload`, `order_item_update_payload`, `order_item_status_payload`, `order_item_revision_create_payload`, `order_item_revision_update_payload`, `order_item_revision_approve_payload`) + коллекция `order_item_revision_payload_line`; все связаны через `document_id` (FK на `order_document_payload`), optimistic lock через `payload_revision`, каскадное удаление для Draft, immutability после проведения, без JSON/сериализации;
* processing record (`document_id`, `document_type_code`, `operation`, `processing_status`, `payload_revision`, `processed_at`, `result_reference`), уникальность `document_id + operation`.

Optimistic locking, общие технические поля, schema-per-module — по Database Specification.

## 19.1 Явно запрещено хранить

`Production Status`, launched/active/released quantity, документы Production, Warehouse Stock Position, резервы, складские движения, Cutting Plan internals, generic domain JSON в Platform Core.

---

# 20. Интеграция с будущими Capability

Order Management предоставляет стабильные `Order ID`, `Order Item ID`, current immutable Specification через Public Query API и Domain Events. Другие Capability не изменяют данные Order Management. Внутренняя Revision-модель сохраняется.

### Production interaction (ADR-032, ADR-033)

```text
1. Order Management создаёт ACTIVE: Order → Item → (internal Revision) → Specification
2. Production запрашивает Order Management: какие ACTIVE заказы доступны
3. Production получает: Order Items, количество, current immutable Specification
4. Production рассчитывает потребность материалов (с учётом Material Mapping вне Warehouse/Production ownership)
5. Production запрашивает Warehouse: доступность / инициирует Transfer / Consumption
6. Warehouse отвечает владением складскими данными и документами
```

* **Production:** Query (`getOrder`, `getOrderItems`, `getCurrentItemSpecification`, `getSpecificationById`); при Launch фиксирует `SpecificationId`; связь состояния по `Order Item ID` + `Specification ID`; **не** хранит Order Item Revision; не обязан потреблять `OrderItemRevisionApproved` для state; не изменяет Order Management.
* **Warehouse:** получает MaterialReference через запрос Production; хранит только складское состояние; **не** читает Specification напрямую; **не** выполняет Material Mapping; не изменяет позицию/спецификацию.
* **Cutting Optimization:** Query по ACTIVE данным; Cutting Plan вне Order Management; без Cutting Plan Revision (ADR-034).
* **Procurement/Analytics:** read-only использование; проекции/решения принадлежат им.

Для межмодульного Public Query API доступна только active Revision / current Specification; draft недоступен другим Capability.
---

# 21. Инварианты

1. Заказ/позиция/редакция/спецификация/typed payload принадлежат Order Management.
2. Главный объект — позиция в конкретной active Revision.
3. Спецификация active Revision — единственный источник состава; после утверждения Immutable.
4. Order Management не хранит производственного состояния.
5. Владелец хранения совпадает с владельцем изменения.
6. Изменения — только через бизнес-документы; изменяющие операции не являются внешним Public API.
7. Payload типизирован, версионирован, связан по `DocumentId`, Immutable после проведения.
8. Повторный публичный `postDocument` проведённого документа отклоняется lifecycle validation; idempotency guard внутри processor защищает от повторной/конкурентной обработки (processing record `DocumentId + Operation`); `onPost` возвращает `void`.
9. Атомарность проведения обеспечивается публичным транзакционным контрактом Document Engine; события публикуются через публичный `TransactionalEventPublisher`; внутренние классы Document Engine не импортируются.
10. `Order Item ID` стабилен; конкретная редакция — `Order Item ID + Revision`.
11. Одновременно не более одной Draft Revision; active Revision не заменяется draft до утверждения.
12. Предыдущие Revision и спецификации не изменяются.
13. В Stage 5 нельзя отменить утверждённый заказ или активную позицию, изменять состав утверждённого заказа.
14. События публикуются только после commit; события Production/Warehouse Order Management не публикует.

---

# 22. Forbidden scope (Stage 5)

* хранение `Production Status`, производственных количеств, партий;
* хранение Stock Position, резервов, Cutting Plan internals;
* generic JSON payload в Platform Core;
* прямые mutating-вызовы между Capability;
* отмена утверждённого заказа (`APPROVED → CANCELLED`);
* отмена активной позиции (`ACTIVE → CANCELLED`);
* добавление/удаление позиций в/из `APPROVED` заказа;
* изменение утверждённой спецификации;
* статусы заказа `IN_PROGRESS`/`COMPLETED`;
* compile-time зависимости от Production/Warehouse/Cutting/Analytics.

---

# 23. Future integration processes

Перенесены за пределы текущего MVP Order Intake / Stage 5 core:

* отмена утверждённого заказа (компенсационные документы + проверка внешних Capability);
* отмена активной позиции;
* изменение состава утверждённого заказа (добавление/удаление позиций);
* коммерческие статусы `IN_PROGRESS`/`COMPLETED` (при наличии собственного процесса);
* компенсационные документы Order Management;
* merge / автосравнение / перезапись при повторном импорте существующего заказа;
* прямое подключение к Firebird / БД «СуперОкна»;
* фоновый опрос, расписания обмена, двусторонний обмен;
* plugin framework / универсальная интеграционная платформа;
* отдельный Material Master / каталог материалов (ADR-032: **не создаётся** в текущей архитектуре);
* Material Mapping — отдельный пользовательский механизм (см. §28), не блокирующий импорт.

Изменение характеристик активной позиции выполняется новой Revision (в рамках Stage 5).

---

# 24. Architecture Rules

- **AR-001** Главный объект — позиция заказа (ADR-017).
- **AR-002** Заказ — контейнер коммерческой информации.
- **AR-003** Спецификация принадлежит Order Management, привязана к Revision.
- **AR-004** После утверждения Revision спецификация Immutable (ADR-018).
- **AR-005** Production State (статусы и количества) хранит/меняет только Production (ADR-019).
- **AR-006** Любое изменение агрегата — бизнес-документом (ADR-004, Constitution п.28).
- **AR-007** Изменяющие операции — не внешний Public API; межмодульно только Query API и Domain Events (ADR-003).
- **AR-008** Document Engine владеет lifecycle/metadata; Order Management — typed payload по `DocumentId` (ADR-028).
- **AR-009** Проведение атомарно и идемпотентно.
- **AR-010** История и проведённые документы неизменяемы (ADR-021).
- **AR-011** active Revision отделена от draft; ≤ 1 draft; внешне доступна только active.
- **AR-012** В Stage 5 не отменяются утверждённые объекты и не меняется состав утверждённого заказа.
- **AR-013** Файловый импорт и ручной ввод создают одинаковую доменную структуру через общие application services (ADR-029).
- **AR-014** Адаптер источника не пишет в БД и не проводит документы напрямую (ADR-029).
- **AR-015** `lineQuantity` из выгрузки не умножается повторно на `productQuantity`.
- **AR-016** Orientation / placement не входят в модель спецификации TMP.
- **AR-017** Материалы определяются через Item Specification; отдельный Material Master не создаётся (ADR-032).
- **AR-018** Material Mapping настраивается пользователем; отсутствие сопоставления не блокирует импорт; Warehouse не выполняет mapping.

---

# 25. Связанные документы

* TMP Constitution (v1.2)
* TMP Architecture Decisions (ADR-003, ADR-004, ADR-017, ADR-018, ADR-019, ADR-020, ADR-021, ADR-022, **ADR-028**, **ADR-029**, **ADR-030**, **ADR-031**, **ADR-032**, **ADR-033**, **ADR-039**)
* Document Engine Specification
* Platform Core Specification (Event API)
* Capability Engine Specification
* Security Specification
* Production Specification (v2.1)
* Warehouse / Cutting Optimization / Procurement Specifications
* Reference Data — Colors & SO7 Mapping Specification (TMP-SPEC-015)

---

# 26. История документа

| Версия | Изменение |
| --- | --- |
| 1.0 | Базовая архитектура Order Management: позиция как главный объект, Immutable Specification, Public API, Domain Events, Capability, инварианты, редакции. |
| 1.1 | Разделено владение Order Management и Production; удалено хранение производственных статусов/количеств; разделены жизненные циклы; формализована модель Revision; изменяющие операции привязаны к Document Engine; Public API разделён на Query API и внутренний Application API; добавлены transition matrices; коды capability приведены к 3-сегментному формату; `IN_PROGRESS`/`COMPLETED` перенесены; определён persistence scope с запретами. |
| 1.2 | Введён capability-owned typed business document payload (ADR-028), связанный по `DocumentId`, versioned, с optimistic locking (`PayloadRevision`) и immutability после проведения; уточнён document lifecycle (`post`/`unpost`=NOT SUPPORTED/`close`/`delete`) и idempotency (processing record `DocumentId + Operation`); подтверждена транзакционная граница Document Engine (processor внутри транзакции проведения, события после commit); модель Revision разделена на active/draft, добавлен документ `ORDER_ITEM_REVISION_UPDATE`, `ORDER_ITEM_UPDATE` ограничен коммерческими полями; безопасный коммерческий lifecycle Stage 5 (запрет `APPROVED→CANCELLED`, `ACTIVE→CANCELLED`, изменения состава утверждённого заказа); расширен Public Query API (`searchOrders`, списки items/revisions, пагинация 50/100 zero-based, стабильная сортировка); уточнены Constitution/ADR-003/ADR-004; определены future integration processes. |
| 1.2 (rev. STAGE5-000-FIX2) | Определена физическая модель typed payload (§11.5): `order_document_payload` + typed-таблицы + `order_item_revision_payload_line`, связь через `document_id`, FK, optimistic lock `payload_revision`, каскадное удаление Draft, immutability после проведения, без JSON/сериализации. Транзакционное поведение переведено на публичный контракт Document Engine (Document Engine Specification v1.1) и публичный `TransactionalEventPublisher`; Order Management не импортирует внутренние классы Document Engine. Исправлена семантика idempotency: `void onPost`, повторный публичный `postDocument` отклоняется lifecycle validation, guard внутри processor завершается как already processed без возврата результата. |
| 1.3 | Order Intake MVP: два канала (STXT-файл и ручной ввод); source-neutral import boundary (ADR-029); семантика колонок выгрузки; `externalPositionNumber`; `productQuantity` ↔ `OrderedQuantity`; target-контракт строки спецификации (`color`, `lengthMm`, `lineQuantity`); исключение orientation; план удаления `consumptionNorm`; preview/atomic import; конфликт существующего заказа; защита от повторного импорта; зафиксирован gap неполного DRAFT без `customerName`. |
| 1.3 (rev. incomplete-DRAFT) | Принято ADR-030: неполные коммерческие данные разрешены только в `DRAFT`; placeholders запрещены; `ORDER_APPROVE` требует все обязательные коммерческие поля с перечислением отсутствующих. |
| 1.4 | ADR-031 (interim): `OrderOrigin`; import landing; imported-specific read-only / no new Revision — **superseded by 1.5**. |
| 1.5 | **Final ADR-031:** uniform ACTIVE; запрет OrderOrigin/ImportMetadata/checksum duplicate protection; дубли только `orderNumber`; import operation → Order/Item/Revision/Specification ACTIVE; изменение ACTIVE только через Revision; RevisionStatus целевой `DRAFT\|ACTIVE`; §8/§9/§27. Реализация — STAGE5-058. |
| 1.6 | **Final STXT Contract (STAGE5-058):** §27 block format ORDER→ITEM→SPEC; multi-order; productCode/name/client/date; `@`/`#` skip; `кв.м.`; quantity = норма расхода на 1 изделие; ACTIVE одинаков независимо от источника. |
| 1.7 | **Stage 5 Final Closure (2026-08-06):** Stage 5 = DONE; STAGE5-057/058 = DONE; STAGE5-058 Manual GUI Smoke PASS; Stage 6 = NOT STARTED. Зафиксированы итоговые правила §27 (trusted import → ACTIVE; read-only ACTIVE; Revision N+1). |
| 1.8 | **Stage 6 Start Gate (ADR-032):** финальное решение — нет Material Master; материалы в контексте Specification; Material Mapping; Production → Warehouse interaction; §28. |
| 1.9 | **Stage 7 docs alignment (ADR-033):** Production-facing contract без обязательного Order Item Revision в состоянии Production; `getCurrentItemSpecification`; §10/§15/§17/§20 обновлены; внутренняя Revision-модель OM и Stage 5 lifecycle сохранены. |
| 1.10 | **Corrective pass:** публичный stable `SpecificationId`; `getSpecificationById`; Production фиксирует Specification Reference при Launch без возврата Revision в Production contract. |
| 1.11 | **UI Stage 3.4:** после `ACTIVE` / «Передать в работу» заказ полностью immutable (header, items, specifications, Revision N+1). Новый производственный запуск — только новым заказом. `OrderStatus` без production-derived values. |
| 1.12 | **COL-005 (ADR-039):** §28.5 — сопоставление цветов СО7 принадлежит Reference Data; OM не зависит от Reference Data; контракт `color` без изменений; аддитивный read-only контракт ограничений цвета в `com.tmp.order.api.imports`; §27.6 — точка применения между разбором и preview. Номер версии в заголовке синхронизирован с историей. |
| 1.13 | **STAGE-8-CUTTING-DOCS-000:** production-facing контракт — стабильный `lineNumber` строки спецификации; проверка актуальности по `SpecificationId`; Revision в Production/Cutting не возвращается; коммерческая модель OM без изменений. Реализация Stage 8 не начата. |
---

# 28. Material Responsibility and Mapping (ADR-032)

## 28.1 Ответственность Order Management

Order Management определяет **какие материалы нужны для изготовления изделия** через строки Item Specification (ACTIVE Revision).

Order Management владеет:

- заказом;
- позициями заказа;
- редакциями;
- спецификациями изделий;
- материалами **в контексте спецификации** (`materialCode`, `materialName`, `color`, `lengthMm`, `lineQuantity`, `unitOfMeasure`).

Order Management **не** владеет:

- складскими остатками;
- партиями хранения;
- ячейками;
- движениями материалов;
- резервированием.

## 28.2 Отсутствие Material Master

В текущей версии TMP **отдельный Material Master / модуль управления материалами не создаётся**. Решение финальное для текущей архитектуры.

Материал определяется через:

- данные ACTIVE Specification;
- механизм Material Mapping (нормализация внешних наименований).

## 28.3 Material Mapping

**Назначение:** сопоставление внешнего наименования материала из расчётной программы (СуперОкна) с нормализованным значением TMP.

**Пример:**

```text
Вход:        "Профиль VEKA 103.211 Белый"
Сопоставление → "VEKA 103.211 WHITE"
```

**Правила:**

- сопоставление настраивается **пользователем**;
- отсутствие сопоставления **не блокирует** импорт STXT;
- Warehouse **не** отвечает за сопоставление;
- Production использует **нормализованные** данные при расчёте потребности и запросах к Warehouse.

## 28.4 Данные для Warehouse (Stage 6 readiness)

Warehouse получает из ACTIVE Specification (через Production) без отдельного каталога материалов:

| Поле | Назначение |
|------|------------|
| `materialCode` | Код / артикул |
| `materialName` | Наименование |
| `color` | Цвет (nullable) |
| `unitOfMeasure` | Единица измерения |
| `lengthMm` | Длина, мм (nullable) |
| `lineQuantity` | Количество (норма на 1 изделие) |

Warehouse **не требует** отдельного каталога материалов.

## 28.5 Сопоставление цветов СО7 (ADR-039, TMP-SPEC-015)

Сопоставление текстовых цветов СО7 с цветами TMP — частный случай Material Mapping (§28.3) для поля `color`. Каталог цветов, глобальные соответствия и общесистемный переключатель принадлежат Capability **Reference Data** (`reference`), а не Order Management.

- Order Management **не** зависит от Reference Data (compile-time и runtime); сопоставление выполняется в оркестрации импорта после разбора STXT и **до** `OrderImportService.preview(...)`; в OM поступают уже итоговые строки цвета через публичные фабрики `com.tmp.order.api.imports`.
- Контракт `SpecificationLine.color` не меняется: nullable immutable строка ≤ 64, производственный снимок; ссылки на каталог и исходный текст СО7 / `CLRNO` в спецификации не хранятся.
- Итоговый цвет — код TMP, пара `ВНУТРИ/СНАРУЖИ`, исходный текст СО7 или допустимый свой цвет.
- Парсер STXT, `OrderImportValidator`, план preview, транзакция confirm и Public Query не изменяются; при выключенном переключателе импорт работает прежним образом.
- Order Management предоставляет read-only публичный контракт ограничений итогового цвета в `com.tmp.order.api.imports` (≤ 64; запрещённые плейсхолдеры по `CommercialPlaceholderValidator`) для проверки значений до preview; контракт аддитивный и не меняет момент ошибок импорта при выключенном переключателе.
- Изменения каталога и соответствий не затрагивают существующие заказы и спецификации.

---

# 27. Order Intake MVP (файловый импорт и ручной ввод)

## 27.1 Каналы поступления

В MVP два способа создания заказа:

1. **Файловый импорт** выгрузки из расчётной программы («СуперОкна», формат `.stxt` / текстовая выгрузка).
2. **Ручной ввод** заказа, позиций и спецификаций в UI.

Оба способа формируют одну и ту же структуру:

```text
Order → Order Item → Item Revision → Specification Lines
```

Обязательно общие: доменные правила, application services, бизнес-документы, разрешения, правила редакций и persistence contracts. После `ACTIVE` поведение **одинаково** для обоих каналов (ADR-031 / §27.10).

## 27.2 Firebird / БД «СуперОкна»

Прямое подключение к Firebird **вне MVP**. Не реализовывать JDBC Firebird, SQL к таблицам расчётной программы, фоновый опрос, расписания, двусторонний обмен, plugin framework, отдельный Maven-модуль только ради Firebird.

Архитектурная граница (ADR-029):

```text
External source → source adapter → source-neutral import model → Order Management application services
```

В MVP реализуется только файловый адаптер. Будущий Firebird-адаптер должен формировать ту же source-neutral модель без изменения домена.

## 27.3 Финальный STXT Contract (STAGE5-058)

Файл может содержать **несколько** заказов. Структура блоков:

```text
ORDER BLOCK
    ITEM BLOCK
        SPECIFICATION LINES
```

### Заказ

Начало блока: строка с меткой «Номер заказа:».

Поля:

| Метка | Домен / import model |
| --- | --- |
| Номер заказа | `orderNumber` |
| Дата заказа | обязательна для ACTIVE import (валидация; отдельного persistent `orderDate` в агрегате нет — `createdAt` остаётся системным) |
| Дата готовности | опциональна (парсится, не персистится в MVP) |
| Клиент | `customerName` |

Несколько различных номеров в одном файле → **несколько** Order (пример: `25096190` и `25096053`).

### Изделие

Начало блока: «Изделие:».

| Метка | Поле |
| --- | --- |
| Изделие | `externalPositionNumber` |
| Код изделия | `productCode` |
| Наименование изделия | `name` (нормализация: убрать переносы/лишние пробелы; если первая отдельная строка — только число, удалить её) |
| Кол-во изд. | `quantity` → `OrderedQuantity` |

### Спецификация

Колонки (разделитель `" / "`):

```text
Артикул / Наименование / Цвет / Размер / Единица измерения / Кол-во позиции на 1 изделие
```

Сохранять: `materialCode`, `materialName`, `color`, `length` (→ domain `lengthMm`), `unitOfMeasure`, `quantity` (→ domain `lineQuantity`).

**Важно:** `quantity` = расход на **одну** копию изделия. **Не** умножать на `OrderItem.quantity`.

Строки, начинающиеся с `@` или `#`, **не импортировать** (команды/комментарии СуперОкна).

### Обработка `кв.м.`

Если `unitOfMeasure = «кв.м.»` (и нормализованные варианты):

- артикул — оставить;
- наименование — добавить текст размера;
- цвет — оставить;
- размер/`length` — `null`;
- единица — `шт.`;
- количество — оставить.

### Устаревший tabular MVP

Предыдущий flat-header формат «Счет / Изделие / …» **заменён** финальным block contract. Адаптер ожидает «Номер заказа:».

## 27.4 Source-neutral import model

Внутренняя модель не зависит от `.stxt`, JavaFX, Firebird, JDBC, пути файла, SQL и имён таблиц расчётной программы.

Смысловая структура:

```text
OrderImportBatch (один заказ; файл → List<OrderImportBatch>)
├── sourceType / sourceReference / contentChecksum (эфемерно; не persistence)
├── orderNumber, orderDate, readyDate?, customerName
├── positions[]
│   ├── externalPositionNumber, productCode, name, quantity
│   └── specificationLines[]
│       ├── materialCode, materialName, color
│       ├── length, unitOfMeasure, quantity
```

Граница размещается внутри `tmp-order-management` (application/import), без нового Maven-модуля, пока не доказана необходимость.

## 27.5 Файловый адаптер (Final STXT Contract)

Ответственность:

* чтение файла; определение кодировки; разбор ORDER/ITEM/SPEC блоков; нормализация имени; исключение `@`/`#`; преобразование `кв.м.`; построение source-neutral model (несколько batches).

Запрещено адаптеру:

* писать в таблицы; создавать/проводить заказ; утверждать редакции; обращаться к JavaFX Controller; изменять существующий заказ; хранить checksum/ImportMetadata.

### Кодировки

Поддержка: Windows-1251, UTF-8, UTF-8 with BOM.

### Разделитель спецификации

Структурный разделитель колонок: `" / "` (пробел-слэш-пробел). Нельзя split по каждому `/`.

### Пустые строки

Игнорировать при сканировании структуры.

## 27.6 Пользовательский процесс импорта

```text
Выбор файла
→ чтение / кодировка / структура (ORDER/ITEM/SPEC, возможно несколько заказов)
→ source-neutral model (List<OrderImportBatch>)
→ предварительная валидация (без persistence)
→ preview
→ подтверждение пользователя
→ IMPORT operation (одна транзакция, ADR-031), штатный Document Engine lifecycle:
   ORDER_CREATE + ORDER_ITEM_CREATE + ORDER_ITEM_REVISION_UPDATE
   → ORDER_ITEM_REVISION_APPROVE (Item/Revision/Specification ACTIVE)
   → ORDER_APPROVE (import gates: client + ≥1 ACTIVE item; без полного ADR-030 set)
   → ORDER_ACTIVATE
   → Order ACTIVE
```

STXT Adapter парсит **блоковый** формат (не таблицу колонок). Повторяющийся заголовок `Номер заказа:` перед каждым изделием (SuperOkna) **объединяется** в один Order с несколькими позициями. Спецификация читается фиксированным порядком полей `Артикул / Наименование / Цвет / Размер / Единица / Кол-во` (строка-заголовок опциональна).

До подтверждения: заказ, позиции, редакции и строки **не** создаются. Итоговый статус импорта — **ACTIVE**, не долгоживущий DRAFT. Прямая активация агрегатов в обход Document Engine запрещена.

При включённом переключателе «Автоматически сопоставлять цвета СО7» (Reference Data, §28.5) оркестрация импорта между разбором файла и preview разрешает цвета строк спецификации и передаёт в `preview` пересобранные пакеты с итоговыми цветами; глобальные соответствия цветов сохраняются Reference Data отдельной транзакцией только после успешного подтверждения. Процесс Order Management выше при этом не изменяется.

### Preview (минимум)

Имя файла; номер(а) заказа; число заказов; число расчётных позиций; суммарное количество изделий; число строк спецификации; число ошибок; число предупреждений.

Ошибка строки: номер строки; колонка/поле; исходное значение; понятное описание. Без Java/SQL exception и stack trace как пользовательского текста.

### Атомарность

Полностью либо никак (все заказы файла в одной TX). Ошибка на любом заказе/позиции откатывает всю транзакцию. Только штатные application services / документы Order Management. Adapter не пишет в таблицы напрямую (ADR-029).

### Дублирование (единственная проверка)

Если `orderNumber` уже существует — импорт запрещён:

```text
Заказ с таким номером уже существует.
Импорт не выполнен.
```

Без merge, автосравнения, замены позиций, новой редакции «поверх» импорта, частичного обновления.

**Запрещено** как отдельная защита импорта: `ImportMetadata`, persistent `sourceType`/`importedAt`/`importedBy`, checksum storage, registry повторных файлов (ADR-031).

### ACTIVE import validation (Final STXT Contract)

Обязательны (без placeholders):

* Order: номер заказа; дата заказа; клиент;
* Order Item: `externalPositionNumber`; `productCode`; `name`; `quantity`;
* Specification: `materialCode`; `materialName`; `unitOfMeasure`; `quantity`.

Placeholders (`UNKNOWN`, `N/A`, `IMPORT`, …) запрещены — импорт отклоняется.

## 27.7 Коммерческие данные при импорте

**Final STXT Contract** содержит клиента и коммерческие поля изделия (`productCode`, `name`). Они заполняются при import landing.

Поля, которых нет в выгрузке (`direction`, `currency`, `contractRef`, `siteRef` и т.п.), остаются незаполненными и **не** блокируют IMPORT → ACTIVE.

**Ручной путь (ADR-030):**

1. `DRAFT` может временно не содержать обязательные коммерческие поля заказа/позиции.
2. Placeholders запрещены.
3. `ORDER_APPROVE` / ручной `ORDER_ITEM_REVISION_APPROVE` требуют полноту коммерческих полей.

**IMPORT operation (ADR-031):**

1. В одной TX проводит штатный Document Engine lifecycle:
   create → `ORDER_ITEM_REVISION_APPROVE` → `ORDER_APPROVE` (import gates: client + ≥1 ACTIVE item; без полного ADR-030 set) → `ORDER_ACTIVATE`.
2. Итог: `ACTIVE` на Order / Item / Revision / Specification. Прямая активация агрегатов (`DRAFT → ACTIVE`) **запрещена**.
3. Требует поля Final STXT Contract (§27.6); placeholders (`UNKNOWN`, `N/A`, …) запрещены — импорт отклоняется.
4. После создания — обычный `ACTIVE`: прямое редактирование запрещено; Revision N+1 после `ACTIVE` заказа запрещена (одинаково с ручным ACTIVE).

**Реализация:** `STAGE5-058`.

## 27.8 Ручной ввод

Полноценный канал MVP. UI должен поддерживать:

* позиция: внешний номер позиции, количество изделий;
* строка спецификации: артикул, наименование, цвет, размер мм (опционально), количество.

Ручной ввод и импорт создают одинаковую доменную структуру. После `ACTIVE` различий по каналу нет.

## 27.9 Анализ текущей реализации (документационный baseline)

| Область | Сейчас | Gap для MVP |
| --- | --- | --- |
| Order Item | `productCode`, `name`, `comments`; нет `externalPositionNumber` | добавить `externalPositionNumber` |
| productQuantity | `OrderedQuantity` на Revision | сохранить как единый источник; UI-лейбл «Количество изделий» |
| SpecificationLine | `materialCode`, `materialName`, `quantity`, `unitOfMeasure`, `consumptionNorm` | добавить `color`, `lengthMm`; переименовать/уточнить `quantity` → `lineQuantity`; удалить/заменить `consumptionNorm` |
| Public Query / DTO / payload / UI / V6+V8 | содержат `consumptionNorm` | синхронное изменение контрактов в STAGE5-051 |
| Warehouse/Production/Cutting | не читают `consumptionNorm` | кросс-модульного blocker нет |
| Create DRAFT Order | `customerName` (и др.) ещё обязателен в коде | ADR-030 принят; реализация релаксации в STAGE5-051 |
| Import landing | STAGE5-058 DONE: Final STXT Contract + IMPORT → uniform ACTIVE; multi-order; metadata protection removed | — |

Требуемые изменения ADR-031 final + Final STXT Contract реализованы в `STAGE5-058`: domain statuses, block STXT parser, multi-order confirm, import validation (number/date/client/productCode/name/unit/quantity), удаление import-metadata duplicate protection, UI read-only для любого ACTIVE, Revision rename `APPROVED→ACTIVE`, Flyway V13+V14, tests. Stage 5 Final Closure 2026-08-06.

## 27.10 Imported Order Lifecycle Rules (ADR-031 final) — сводка

Импортированные заказы из расчётной программы являются **доверенными**.

```text
Ручной:   DRAFT → APPROVED → ACTIVE
Импорт:   STXT → Import Core → Approve flow (Document Engine) → ACTIVE

После успешного импорта:
  Order / Order Item / Revision / Specification = ACTIVE

После ACTIVE:
  единое поведение независимо от канала создания
  прямое редактирование запрещено (только просмотр)
  Revision N+1 не используется для изменения production baseline
  новый производственный запуск — только новым заказом
```

Дубли: только `orderNumber` uniqueness.

Не существует / не создавать: `ImportMetadata`, `sourceType`, `creationSource`, OrderOrigin, checksum registry, отдельный import lifecycle.

Прямая активация агрегатов в обход Document Engine запрещена.

**Stage 5:** DONE (2026-08-06). **Stage 6:** NOT STARTED.