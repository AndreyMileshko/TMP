# TMP Development Status

**Mode:** Autonomous Cursor Agent
**Project status:** Stage 8 implementation **IN PROGRESS**; STAGE8-001A **DONE**; STAGE8-001B **DONE**; STAGE8-001C **DONE**; STAGE8-001D **DONE**; STAGE8-001E **DONE**; STAGE8-001F **DONE**; STAGE8-001G **DONE**
**Current Stage:** Stage 8 — Cutting Optimization (STAGE8-001G DONE; STAGE8-001H READY)
**Post-closure Warehouse Demand / Production MA:** **B3-MA-13-02-FIX1 PARTIAL** (2026-10-20 — V54 applied to stage+pilot; pilot backfill of 3 orders DONE; pilot app started; manual Order List/Details GUI PENDING); **B3-MA-13-01 PARTIAL** (2026-10-16 pilot DB/backup/launch; awaiting manual GUI smoke); prior **B3-MA-12-CLEANUP DONE**; **B3-MA-05 DONE**; Warehouse Tasks visual standards / UX polish / B3-MA-09 DONE. No commit.
**UI Modernization:** Stage 3.4 Orders IMPLEMENTED + Stage 3.4.1–3.4.6 + Orders/Roles corrective (2026-09-04) + Customer DESC nulls-last / Roles read-only tree / Assignment USERS_VIEW gating (2026-09-07) — FINAL MANUAL UI ACCEPTANCE PENDING; **Stage 3.5 Warehouse DONE** (3.5.0–3.5.14 COMPLETE; **STAGE-3.5.15 DONE** PO 2026-12-28 **75/75 PASS**; Write-off deferred)
**Current Task:** **STAGE8-001H READY** (STAGE8-001G DONE; GUI не начиналась).
**Last completed (Stage 3.5):** **STAGE-3.5.15** manual GUI PO **75/75 PASS** (2026-12-28); `STAGE-3.5.15-MANUAL-ACCEPTANCE-CHECKLIST.md`.
**Last completed (Warehouse defects):** **DEFECT-WH-HISTORY-CONSUMPTION-DELTA** + **DEFECT-WH-UI-UOM-BOUNDARY** — PO acceptance 2026-12-28; незакоммиченные изменения сохранены; commit/push не выполнялись.
**Last completed (PROD-CONSUMPTION):** **PROD-CONSUMPTION-004** pilot GUI PASS (2026-12-22); track **000…004 DONE**; audit ACCEPTED 2026-12-21; spec v2.10 §15.4 delivered end-to-end (query + вкладка + Excel + pilot №26127337 / empty №26095229).
**Last completed (packaging):** **PKG-JPACKAGE-001** — `-Ppackage` jpackage lifecycle ordering (**DONE** 2026-12-21; двойная `pre-integration-test -Ppackage` PASS; pilot relaunch PASS).
**Last completed (Stage 3.5 track):** **STAGE-3.5.17** — Receipt Dialog Excel Import (**CLOSED** 2026-12-21; automated 16+14 tests PASS; **ручная GUI-приёмка PO PASS** по полному чеклисту).
**Prior (Stage 3.5 track):** **STAGE-3.5.16** — 1C Supplier Order XLSX Parser (**CLOSED** 2026-12-21; PO acceptance в составе сквозного импорта 3.5.17).
**Registration baseline:** `f63b08663d9587c669d30d82549b864df2f661be` (2026-12-21).
**Last completed (DONE) task:** **UI-NAV-001** disabled shell history arrows (GUI PO **3/3 PASS** 2026-12-01; `MainWindowControllerFxTest` 10/10; packaged fat JAR SHA `3907226D…`; baseline HEAD `b8a0b49551b5d98192c7ced6672d09b82ef59749`).
**Prior completed:** **COL-060B** packaged acceptance (Final Review Gate PASS 2026-11-30; HEAD `8e1047e00fda675183668faa8ea3d2da163d8ba9`).
**Reference Data / Colors (COL track):** **`CLOSED WITH ACCEPTED QUALIFICATIONS` (2026-12-01)** — **19/19 DONE**; COL-AC **30/3/0** (PARTIAL **01, 02, 33** only; не дефекты); Final Review Gate COL-060B **PASS**; audit `COL-STAGE-CLOSURE-AUDIT.md`; ComboBox `b8a0b495` GUI **7/7 PASS** (post-stage).
**Pilot DB:** `tmp_pilot` @ `tmp-stage5-pg:55432` — **PILOT-RESET-001 DONE**; Flyway **V60**; после приёмки 3.5.15 — **данные PO** (не очищались агентом). Детали — `VERIFICATION-LOG` / `STAGE-3.5.15-MANUAL-ACCEPTANCE-CHECKLIST.md`.
**Full verify baseline (COL):** GREEN — `mvn clean verify` PASS @ `8e1047e` (2026-11-30, ~35:26; 3342 tests; ArchUnit 144/144).
**Stage 3.5 Checkpoint (2026-09-28):** PASS — `docs/development-control/STAGE-3.5-CHECKPOINT.md`; DB delta 0; Flyway 47; Full reactor NOT RUN
**RBAC UX completion (2026-09-28):** PASS — User double-click card; roles + effective permissions (roles ∪ GRANT/REVOKE via `listEffectivePermissionsForUser` / EffectivePermissionCalculator); Roles assignment search no longer faded; Apply button dirty gating; no migration / no RBAC model change
**RBAC audit immediate corrections (2026-09-28):** PASS — Security Administrator ensure Order (13) + Production (7); Order item Save UI requires `order.item.approve` on approve-path; Order Import UI requires full backend permission set; deferred: delete permissions, inventory, reservation, revision.create, role templates, analytics
**STAGE7-017 actual multi-cell correction:** DONE (Java/FXML/tests). Full reactor regression PASS in STAGE7-018.

**Active blockers:** none. Primary path Склад → Задачи / Остатки → Корректировать / История. Manual interactive Warehouse acceptance **READY FROM Склад → Задачи**. B3 manual acceptance scenarios **READY**. B3-MA-13-02-FIX1 awaiting controlled deployment (V54 + pilot backfill).
**Stage 6 Warehouse:** DONE
**Stage 7 Production:** DONE / 100%
**Stage 7 Start Gate:** PASSED
**Stage 7 Closure Audit:** PASS
**Stage 7 Post-Closure Correction (2026-08-31):** PASS
**Completed Stage 7 tasks:** 27 / 27 mandatory
**Production Specification:** v2.13 Accepted (§15.4 consumed materials; §17 ссылка на Cutting Spec v2.2; §17A/§17B Stage 8 — future implementation)
**Warehouse Specification:** v1.25 Accepted (STAGE8-001G: PARTIALLY_CONFIRMED; назначение ≠ активация; `warehouse.material-settings.update`)
**Cutting Optimization Specification:** v2.3 Accepted (ограниченный расчёт только после активации BAR_LENGTH)
**Cutting Integration Contract:** v1.4 Accepted
**Architecture Decisions:** v1.28 Accepted (ADR-048)
**Stage 8 Start Gate:** **PASSED** (PO 2026-12-28)
**STAGE8-000:** DONE (Start Gate принят PO 2026-12-28; HEAD `819d1f98b40cd0f39908e7af8480e81cc76825bd`)
**STAGE-8-CUTTING-PLAN-000:** DONE (детальный план принят PO 2026-12-28)
**STAGE8-001A:** DONE (2026-12-28; `ac60ba010a7e657f68ae105b30861f754cd738fe`)
**STAGE8-001B:** DONE (PO 2026-12-28)
**STAGE8-001C:** DONE (PO 2026-12-28)
**STAGE8-001D:** DONE (PO 2026-12-28)
**STAGE8-001E:** DONE (условная приёмка PO 2026-12-28; финальная точечная верификация PASS)
**STAGE8-001F:** DONE (условная приёмка PO 2026-12-28; финальная верификация PASS)
**STAGE8-001G:** DONE (lockMaterialReference согласован PO; полнота путей + Adjustment race 2026-12-29 PASS)
**STAGE8-001 dependency:** `STAGE-3.5.15` acceptance **DONE**; Start Gate **PASSED**; STAGE8-001A/B/C/D/E/F/G **DONE**; STAGE8-001H **READY**; остальные implementation-задачи **PLANNED**
**Full verify baseline:** GREEN @ historic commits; post-3.5.15 full reactor **`mvn clean verify` DEFERRED** (не PASS)
**First READY implementation task:** **STAGE8-001H READY** (не начиналась; ожидание указаний PO)
**Warehouse Operational Task Actions UI:** COMPLETE (take/takeover, preparation send, receive, reject, return; **Tasks list-only + «Задача склада» dialog**; Supply Task prepare wired)
**Warehouse History:** COMPLETE (read-only; physical movements; multi-cell aggregation corrective PASS; **actor audit V46**; History redesign + jitter PASS)
**Warehouse Settings:** COMPLETE (Склады / Ячейки / Ответственные; secondary admin entry; **«Склад производства»** checkbox — form-only until Сохранить)
**Warehouse UI Polish:** COMPLETE (Workspace consistency; empty states; button hierarchy; Settings cancel/back; secondary legacy Operations nav)
**Warehouse Stocks UX corrective:** COMPLETE (cell-centric flat table; expandable rows removed; statistics absent)
**Warehouse Stocks-centric UX:** COMPLETE (operations from Остатки; legacy Move/Transfer/Consumption/Adjustment screens removed)
**Warehouse Final UX Corrective:** COMPLETE (mass Move table dialog; Adjustment table visual; Stocks ALL selectors + auto-refresh; task qty format; History actor; order-number composition boundary; Flyway V46)
**Production acceptance-state corrective:** COMPLETE (false «Заказ не найден» after Accept / IN_PRODUCTION open)
**Production destination assignment:** COMPLETE (Warehouse `is_production` / Flyway V45; config UUID removed as source of truth)
```text
STAGE5-050 = DONE
STAGE5-051 = DONE
STAGE5-052 = DONE
STAGE5-052A = DONE
STAGE5-053 = DONE
STAGE5-054 = DONE
STAGE5-055 = DONE
STAGE5-056 = DONE
STAGE5-057 = DONE
STAGE5-058 = DONE
Stage 5 Core Order Management = DONE
Stage 5 Order Intake Extension = DONE
Stage 5 = DONE
STAGE6-000 = DONE (Start Gate documentation only)
STAGE6-001 = DONE
STAGE6-002 = DONE
STAGE6-003 = DONE
STAGE6-004 = DONE
STAGE6-005 = DONE
STAGE6-006 = DONE
STAGE6-007 = DONE
STAGE6-008 = DONE
STAGE6-009 = DONE
STAGE6-010 = DONE
STAGE6-011 = DONE
STAGE6-012 = DONE (Information Reservation Link)
STAGE6-013 = DONE (Warehouse Public API)
STAGE6-014 = DONE (Warehouse Security Integration)
STAGE6-015 = DONE (Warehouse UI)
STAGE6-016 = DONE (Warehouse UI + Security Roles UI final UX fix)
STAGE6-017 = DONE (Warehouse structure permissions security fix)
STAGE6-019 = DONE (Warehouse Material Reference Management)
STAGE6-019-FIX = DONE (Warehouse Unit Of Measure Reference)
STAGE6-020 = DONE (Warehouse Stock View Zero Quantity Filtering)
STAGE6-FINAL = DONE (Warehouse Closure Audit)
Stage 6 = DONE
Stage 6 Warehouse = DONE
STAGE7-000 = DONE (Start Gate; BLK-STAGE7-RELEASE-CONSUMPTION-ATOMICITY RESOLVED)
STAGE7-000A = DONE (Restore Green Reactor Baseline; Warehouse test debt)
STAGE7-000B = DONE (Warehouse Production Integration Readiness)
STAGE7-000C = DONE (Warehouse Transfer Integrity)
STAGE7-001 = DONE (Production module foundation)
STAGE7-002 = DONE (Production identifiers and item-owned state model)
STAGE7-003 = DONE (Production persistence schema)
STAGE7-004 = DONE (Production Launch document; originally item-level)
STAGE7-004A = DONE (OM stable SpecificationId public contract)
STAGE7-004B = DONE (SpecificationId Stability Fix)
STAGE7-005 = DONE (Production Foundation — Specification Reference Freeze)
STAGE7-005A = DONE (Whole-Order Production Launch Correction & Reactor Recovery)
STAGE7-006 = DONE (Computed Order Production View)
STAGE7-007 = DONE (Material availability via Warehouse Query)
STAGE7-008 = DONE (Cutting Plan references 0..N)
STAGE7-008A = PLANNED (Cutting Plan Link Association Contract; post-launch)
STAGE7-009 = DONE (Editable Material Transfer Template)
STAGE7-010 = DONE (Warehouse Transfer command integration; template atomic save precondition)
STAGE7-011 = DONE (Receipt confirmation initiation)
STAGE7-012 = DONE (Production Release document and plan/fact)
STAGE7-012A = DONE (Partial Release Material Planning Contract)
STAGE7-013 = DONE (Atomic Release + Consumption orchestration)
STAGE7-013A = DONE (Release Preparation & Concurrency Correctness)
STAGE7-014 = DONE
STAGE7-015 = DONE
STAGE7-015A = DONE
STAGE7-016 = DONE
STAGE7-016A = DONE
STAGE7-017 = DONE
STAGE7-018 = DONE
STAGE7-019 = DONE
STAGE7-020 = DONE
Stage 7 Production = DONE
Active blockers = NONE
Stage 7 Production = DONE / 100% (27/27 mandatory)
Stage 7 Start Gate = PASSED
Stage 7 Closure Audit = PASS
Full reactor baseline = GREEN
Stage 3.5 Warehouse = DONE
Stage 3.5.0 Architecture Alignment = COMPLETE
Stage 3.5.1 Warehouse Responsibility = COMPLETE
Stage 3.5.2 Transfer Document Foundation = COMPLETE
Stage 3.5.3 Deferred Destination Cell at Receive = COMPLETE
Stage 3.5.4 Automatic Source Routing + Source Cell Suggestion = COMPLETE
Stage 3.5.5 Tasks / Operational Inbox = COMPLETE
Stage 3.5.6 Physical Multi-Line Send = COMPLETE
Stage 3.5.7 Shortfall / Continuation = COMPLETE
Stage 3.5.8 Partial Receive + Reject + Return = COMPLETE
Stage 3.5.8.1 Settlement + Full Document Receive + Receiver Task = COMPLETE
Stage 3.5.8.2 Partial Acceptance = COMPLETE
Stage 3.5.8.3 Reject + Return = COMPLETE
Stage 3.5.9 Production Material Requirement Refactor = COMPLETE
Stage 3.5.9 Corrective (optimistic lock + Warehouse reference boundary) = COMPLETE
Stage 3.5.10 Requirement → Automatic Warehouse Tasks = COMPLETE
Stage 3.5.11 Modern Остатки = COMPLETE (+ Tasks inbox corrective; + Operational Tasks Actions UI COMPLETE)
Stage 3.5.12 История = COMPLETE (+ multi-cell History aggregation corrective)
Stage 3.5.13 Warehouse Settings = COMPLETE
Stage 3.5.14 Warehouse UI Polish = COMPLETE
Stage 3.5.15 = DONE (PO manual GUI 75/75 PASS 2026-12-28; Write-off deferred)
First READY implementation task = STAGE8-001F (STAGE8-001E DONE; implementation not started)
Manual Warehouse acceptance = DONE (PO 2026-12-28; write-off OUT OF SCOPE)
```

---

# Stage Progress

| Stage | Name | Status | Progress |
|---:|---|---|---:|
| 0 | Development Foundation | DONE | 100% |
| 1 | Platform Core | DONE | 100% |
| 2 | Document Engine | DONE | 100% |
| 3 | Capability Engine | DONE | 100% |
| 4 | Security | DONE | 100% |
| 5 | Order Management | DONE | 100% |
| 6 | Warehouse | DONE | 100% |
| 7 | Production | DONE | 100% |
| 3.5 | Warehouse Operational / UI (UI Modernization track) | **DONE** | 3.5.0–3.5.15 COMPLETE (3.5.15 PO **75/75 PASS** 2026-12-28; write-off deferred; full reactor DEFERRED) |
| 8 | Cutting Optimization | STAGE8-001G DONE; STAGE8-001H READY | CP-1 in progress |
| 9 | Analytics | NOT STARTED | 0% |
| COL | Reference Data / Colors | **CLOSED WITH ACCEPTED QUALIFICATIONS** 2026-12-01; 19/19 DONE; matrix **30/3/0**; audit `COL-STAGE-CLOSURE-AUDIT.md` | **CLOSED** |

---

## Stage 3.5.0 � Warehouse Architecture Alignment (2026-09-08)

Documentation-only Start Gate for Stage 3.5. ADR-037 Accepted; ADR-013/014 Superseded; ADR-035 qualified; Warehouse Spec v1.8; Production Spec v2.6 boundary CURRENT vs TARGET; UI Standard �39B. No Java/FXML/CSS/migration. Next: 3.5.1 Warehouse Responsibility � NOT STARTED.

## Stage 5 � Final Closure (2026-08-06)

Stage 5 Order Management and Order Intake Extension complete. All STAGE5 tasks DONE.

## Stage 6 � Final Closure (2026-08-09)

Stage 6 Warehouse complete. All STAGE6 tasks DONE.

## Stage 7 � Start Gate (2026-08-17)

- Start Gate PASSED (`STAGE7-000`).
- ADR-036 Accepted (cross-capability atomicity).
- `BLK-STAGE7-RELEASE-CONSUMPTION-ATOMICITY` RESOLVED.
- Pre-implementation baseline restored (`STAGE7-000A`).
- Warehouse integration readiness closed (`STAGE7-000B`).
- Warehouse Transfer integrity closed (`STAGE7-000C`): exactly-once receive, positive quantity, logical DRAFT/SENT/RECEIVED.
- `STAGE7-001` completed: `tmp-production` module foundation, package boundaries, reactor wiring, Stage 7 architecture guard.
- `STAGE7-002` completed: Production domain identifiers, item-owned state model, quantity invariants, unit tests; Stage7ProductionArchitectureTest Cutting typo fixed; STAGE7-004A queued for OM SpecificationId alignment.
- `STAGE7-003` completed: Production persistence schema (`production.production_item_states`), JDBC repository, entity?domain mapping, Flyway V23, persistence/integration tests; no Production Order / Revision tables.
- `STAGE7-004` completed: Production Launch as Business Document � ProductionLaunchProcessor, ProductionLaunchPayload, ProductionLaunched event, AlreadyLaunchedForProductionException, ProductionLaunchService; Document Engine integration; duplicate Launch guard; after-commit domain event; architecture rule (only Processor uses Repository); unit tests PASS.
- `STAGE7-004A` completed: OM stable SpecificationId public contract � Flyway V24 adds `specification_id` UUID to `item_specifications`; `SpecificationId`, `ProductionSpecificationDto` DTOs; `getCurrentItemSpecification()` + `getSpecificationById()` on `OrderQueryService`; JDBC adapter; deterministic UUID derivation; legacy revision API preserved; no RevisionNumber in Production-facing DTO; 366 OM tests PASS.
- `STAGE7-004B` completed: SpecificationId Stability Fix � V25 migration corrects V24's `md5()::uuid` to proper UUID v3 (version/variant bits matching Java `UUID.nameUUIDFromBytes()`); `SpecificationIdMigrationConsistencyIT` proves SQL and Java produce identical UUIDs; Flyway version assertions updated; full `mvn verify` PASS.
- `STAGE7-005` completed: Production Foundation � `ProductionFoundation` domain value object frozen at Launch; `ProductionLaunchService` resolves current spec once via OM Public Query; `ProductionFoundationQueryService` reads frozen spec via `getSpecificationById` only; no specification content snapshot duplication (reference-only per Production Spec �127); architecture rules enforce post-launch boundary.
- `STAGE7-005A` completed: corrective whole-order Launch. STAGE7-004 originally launched a single Order Item; audit found this violated Production Spec (one user operation accepts the entire ACTIVE Order). Launch now takes `SourceOrderId` only; OM Public Query supplies all ACTIVE items, quantities and SpecificationId; one multi-line Launch document is atomic; `OrderAcceptedIntoProduction` is the after-commit business event. `tmp-ui-shell` OrderQueryService test doubles restored to compile against the extended public contract. Full `mvn verify` BUILD SUCCESS.
- `STAGE7-006` completed: computed Order Production View from item-owned states (`OrderProductionViewCalculator` + `ProductionOrderViewService`); no stored order-level status; empty states ? `NOT_ACCEPTED` (not AVAILABLE); Launch readiness distinguishes no ACTIVE items vs missing Specification with correct `OrderItemId`; `OrderAcceptedIntoProduction` count/list/duplicates invariant; STAGE7-007 dependency ? STAGE7-005A+006; STAGE7-014 ? STAGE7-005A; STAGE7-018 ACID Launch rollback requires real JDBC/PostgreSQL. Full `mvn verify` BUILD SUCCESS.
- `STAGE7-007` completed: read-only Material Availability Check for `IN_PRODUCTION` orders. Frozen Specification path only; `lineQuantity` not multiplied by product quantity; material identity resolved via `WarehouseQueryApi.listMaterialReferences()` (article+color+UoM; `lengthMm` never mapped to Warehouse `size`); unresolved/ambiguous distinct from stock=0; `ProductionWarehouseScope` (injected main/production warehouse ids, no hardcoded roles); deficit from scoped AVAILABLE stock only; no Warehouse writes, no Production status mutation, no document, no Cutting. Full `mvn verify` BUILD SUCCESS.
- `STAGE7-008` completed: Production-owned 0..N Cutting Plan links (`MaterialReferenceId` ? `CuttingPlanId`) on `ProductionItemState`; Flyway V26 child table; Launch payload ready with empty default; no Stage 8 dependency / Revision / cross-capability FK; Material Check stays on Specification when mere link present; STAGE7-008A PLANNED for post-launch association; STAGE7-009 READY. Full `mvn verify` BUILD SUCCESS.
- `STAGE7-009` completed: Production-owned editable Material Transfer Template. `prepareMaterialTransferTemplate` uses STAGE7-007 Material Check snapshot; recommended transfer = min(max(required?production,0), main) with uncovered deficit; unresolved/ambiguous blocked; recommended vs requested quantities; exclude via `included=false`; optional CuttingPlanId informational only (`planningSource=SPECIFICATION`); Flyway V27 persistence + optimistic lock; no WarehouseCommandApi / stock mutation / Document Engine document. STAGE7-010 READY. Full `mvn verify` BUILD SUCCESS.
- `STAGE7-010` completed: confirm Material Transfer Template ? Warehouse-owned Transfer DRAFTs via `WarehouseCommandApi.createTransferDraft` only. Precondition: atomic template save (TransactionTemplate REQUIRED) + real PostgreSQL child-insert rollback test. Explicit cell allocations (`templateLineId` + source/destination cells + quantity); WarehouseQueryApi cell membership/active validation; no hidden picking; 1 line ? 1..N drafts; Production `ProductionMaterialTransfer` grouping + operation refs (V28); DRAFT/CONFIRMED template lifecycle; idempotent confirm; edit blocked after confirm; stock unchanged; send?receive reference resolvable from stored draftOperationId (`getTransferStatus` / same id for `receiveTransfer`). STAGE7-011 READY. Full `mvn verify` BUILD SUCCESS.
- `STAGE7-011` completed: �??????????? ?????????� for Production logical transfer. `ConfirmMaterialReceiptService` loads Warehouse refs from `ProductionMaterialTransferRepository` only (no UI Warehouse operation IDs). Full status snapshot via `WarehouseQueryApi.getTransferStatus` before any mutation; DRAFT/invalid reject; SENT ? `WarehouseCommandApi.receiveTransfer`; RECEIVED skipped; all-RECEIVED ? `ALREADY_RECEIVED` idempotent. Outer REQUIRED TX; real PostgreSQL partial-failure rollback; stored ref consistency; original send/draft id remains correlation. No Production receipt SoT, Document, history/audit, or stock writes. STAGE7-012 READY. Full `mvn verify` BUILD SUCCESS.
- `STAGE7-012` completed: Production Release document (`production.release`) with durable plan/fact persistence (Flyway V29), `ProductionReleaseProcessor`, internal `ProductionReleaseDocumentService` gateway for STAGE7-013 (no standalone user `releaseProducts`), item-owned `ProductionItemState.release`, full pre-validation, POSTED immutability, UNPOST unsupported. No Warehouse Consumption. Partial-release material plan formula absent from Accepted docs ? `BLK-STAGE7-PARTIAL-RELEASE-PLAN` OPEN; STAGE7-013 BLOCKED. Full `mvn test` / `mvn verify` BUILD SUCCESS.
- `STAGE7-012A` completed: Accepted Production Specification **v2.3 �15.1.1** � cumulative proportional allocation for partial/repeated Release plan (`Q` = frozen `lineQuantity` on whole item, `N` = orderedQuantity, no `Q*N` double multiply; scale 6 HALF_UP; final Release closes exact `Q`). `BLK-STAGE7-PARTIAL-RELEASE-PLAN` RESOLVED. STAGE7-013 READY. Documentation-only; no business code. Full `mvn verify` BUILD SUCCESS.
- `STAGE7-013` completed: `ReleaseProductsService` atomic Release + Warehouse Consumption orchestration (outer REQUIRED TX). System-computed partial plan per �15.1.1; confirmed actual + explicit production-warehouse cell allocations; `WarehouseCommandApi.consume`; internal document gateway; PostgreSQL rollback proofs. `ProductionReleased` deferred STAGE7-015. Full `mvn verify` BUILD SUCCESS.
- `STAGE7-013A` completed: corrective Release preview/confirm split (`PrepareReleaseCommand` without actual/cells); plan always recomputed inside outer TX on `SELECT � FOR UPDATE` whole-order lock via `ProductionOrderStateLockService`; `OrderProductionViewCalculator` on locked snapshot; stronger ArchUnit guard for `ProductionReleaseDocumentService`; PostgreSQL concurrent Release tests; existing rollback proofs preserved. Full `mvn verify` BUILD SUCCESS.
- `STAGE7-014` completed: whole-order Production Cancellation (`production.cancellation`) via `CancelOrderProductionService`; durable payload Flyway V30; `ProductionCancellationProcessor`; internal gateway; `ProductionCancellationQuery.hasPostedCancellation`; `ProductionOrderViewService` uses posted cancellation evidence for RELEASED+CANCELLED mix; reuses `ProductionOrderStateLockService`; no Warehouse/Cutting mutation; PostgreSQL atomicity + Release?Cancel ordering proofs. Full `mvn verify` BUILD SUCCESS.
- `STAGE7-015` completed: Production domain events after-commit via public `TransactionalEventPublisher` � `OrderAcceptedIntoProduction` (existing), `ProductionReleased`, `OrderProductionCancelled`; Release/Cancellation processors schedule one event per document POST; STAGE7-014 verification gap closed with true overlapping Release?Cancel row-lock serialization proofs; rollback delivers 0 events. Full `mvn verify` BUILD SUCCESS.
- `STAGE7-015A` completed: Production-owned immutable business history (`production.production_history`, Flyway V31). Append-only JDBC store with DB triggers rejecting UPDATE/DELETE. Seven Spec �22 types recorded in the same business transaction as Launch/Check/Transfer/Receipt/Release/Cancellation. Internal `listByOrder` query; no Public Query API, Security Audit, or Analytics. STAGE7-015 domain events unchanged. Full `mvn verify` BUILD SUCCESS.
- `STAGE7-016A` completed: Production Public Query API (`com.tmp.production.api.ProductionQueryApi`) � four read-only operations; `production.order.view` before any downstream read; current side-effect-free material availability via `CurrentMaterialAvailabilityQueryService`; ProductionCapability contributes exactly one public service; Platform ServiceRegistry lookup proof. STAGE7-017 READY. Full `mvn verify` BUILD SUCCESS.
- `STAGE7-017` completed: Production Workbench UI in `tmp-ui-shell` (`com.tmp.ui.shell.screen.production`) + STAGE7-016A post-review corrections (unresolved/ambiguous `totalAvailable=0`; dead duplicate Check calculation removed; magic Warehouse UUIDs replaced by `tmp.production.warehouse.*` / explicit `ProductionWarehouseScope` bean). Order-centric workbench with 6 commands via `ProductionApplicationApi`; reads via `ProductionQueryApi`; Capability nav �????????????�. Full `mvn test` / `mvn verify` BUILD SUCCESS. STAGE7-018 READY.
- `STAGE7-018` completed: final public-boundary integration suite `com.tmp.production.integration.publicboundary` � `ProductionPublicBoundaryPostgresIT` (9 PostgreSQL scenarios) + `PublicBoundaryImportGuardTest`; OM via `OrderImportService` + `OrderQueryService`; Warehouse via `WarehouseCommandApi` + `WarehouseQueryApi`; real Document Engine + Production JDBC; Launch/Transfer/Receipt/Release+Consumption/Cancellation matrix; STAGE7-017 deferred full reactor regression PASS. Full `mvn test` / `mvn verify` BUILD SUCCESS.
- `STAGE7-019` completed: Production ArchUnit closure in `Stage7ProductionArchitectureTest` � Production uses only Warehouse/OM `*.api` (no internals including security/infrastructure); Cutting internals forbidden; UI shell must not contain Production domain and may use only `com.tmp.production.api`; Production has no JavaFX. Incremental feature rules retained. `mvn -pl :tmp-architecture-tests -am test` BUILD SUCCESS (145 architecture-module tests; 72 Stage 7 rules). STAGE7-020 READY.
- `STAGE7-020` completed: Stage 7 final closure audit. Production Specification v2.4 Accepted; 27/27 mandatory tasks DONE; ownership, no Production Order, computed order status, frozen Specification, opaque 0..N Cutting links, material identity/availability, Warehouse-owned Transfer/Consumption, atomic Release + Consumption, whole-order Cancellation, after-commit events, append-only History, exactly 7 canonical permissions, read-only Public Query API, Capability registration and order-centric Workbench all verified against code and tests. Public-boundary integration (real PostgreSQL + Document Engine + Production JDBC, OM/Warehouse public contracts only) PASS; architecture closure 72/72 Stage 7 rules PASS. Control-doc drift fixed (CONTEXT-MAP Production Spec v2.2 ? v2.4, Stage 7 status, legacy `production.view` ? `production.order.view`; WORK-QUEUE Stage 7 header v2.3 ? v2.4); no production code changes. Full verification on current HEAD: `mvn -pl :tmp-production -am test` PASS (334), `mvn -pl :tmp-ui-shell -am test` PASS (230), `mvn -pl :tmp-architecture-tests -am test` PASS (145), `mvn test` PASS (1690), `mvn verify` PASS (1690 unit + 184 IT), `git diff --check` clean.

## Stage 7 � Final Closure (2026-08-25)

Stage 7 Production complete. 27/27 mandatory tasks DONE. `STAGE7-008A` remains PLANNED post-launch and is excluded from the 27; it does not block closure. Active blockers NONE. Stage 8 Cutting Optimization = NOT STARTED (no Stage 8 tasks created; no runtime dependency from Production). Production v1.0 is feature complete, architecture verified, integration verified and closure verified; future changes go through separate stage/change tasks.

## Stage 7 � Post-Closure Corrective Pass (2026-08-31)

Stage 7 had already been formally closed on 2026-08-25. Manual acceptance testing (PROD-MANUAL-004/005/006/007) exposed post-closure defects in Production/Warehouse UI and public-boundary proof gaps. Corrective work started from base commit `2c7113b6d150f9f87218417b6828ac937be73f3e`. Previous verification evidence from 2026-08-25 does not constitute verification of the 2026-08-31 code changes. Full reactor regression was rerun after corrections. Stage 6 manual Warehouse Transfer Send UI preserved alongside Production-created DRAFT workflow. Stage 7 remains DONE only after new full verification green. Stage 8 remains NOT STARTED.
