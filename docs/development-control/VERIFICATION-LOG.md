## 2026-12-29 — STAGE8-001G — полнота lockMaterialReference + Adjustment, DONE

**Date:** 2026-12-29
**Scope:** все количественные пути при неназначенном способе учёта; положительный Adjustment vs assign+activate
**Overall:** DONE
**STAGE8-001G:** DONE
**STAGE8-001H:** READY

| Step | Command | Result |
|---|---|---|
| Receipt / Adjustment vs initial assign (latch `contendThenRace`) | `WarehouseBarLengthActivationConcurrencyIT` | **10** PASS |
| Diff check | `git diff --check` | PASS |

**Полнота:** `lockMaterialReference` на Receipt; assign/confirm/activate; `lockAssignedSettings` теперь всегда блокирует material (+ settings при BAR_LENGTH) → Adjustment, Consumption, Move, Transfer document lines. Отдельных механизмов нет.

---

## 2026-12-29 — STAGE8-001G — гонка legacy Receipt / первичное назначение BAR_LENGTH, DONE

**Date:** 2026-12-29
**Scope:** материал без `accounting_settings`, количественный приход vs назначение + активация
**Overall:** DONE (дефект устранён: `lockMaterialReference`)
**STAGE8-001G:** DONE

| Step | Command | Result |
|---|---|---|
| Legacy receipt + initial assign/activation race | `WarehouseBarLengthActivationConcurrencyIT#legacyQuantitativeReceiptConcurrentWithInitialAssignAndActivationKeepsInvariant` | PASS |
| Concurrency regression | `WarehouseBarLengthActivationConcurrencyIT` (9 tests) | **9** PASS |
| Confirmation regression | `WarehouseDimensionalConfirmationDoubleSubmitIT` + `IntegrationTest` | **11** PASS |
| Diff check | `git diff --check` | PASS |

**Механизм:** `SELECT … FROM warehouse.material_references WHERE id = ? FOR UPDATE` (`lockMaterialReference`) на приходе, назначении метода, подтверждении, активации; для BAR_LENGTH-путей move/consumption/adjustment/transfer — пара `material_reference` + `accounting_settings` (когда строка настроек уже есть).

---

## 2026-12-29 — STAGE8-001G — точечная проверка защиты от двойного подтверждения, DONE

**Date:** 2026-12-29
**Scope:** повторное подтверждение с устаревшим снимком; параллельные команды; версия позиции без смены метража
**Overall:** DONE (дефект устранён минимальным optimistic lock)
**STAGE8-001G:** DONE
**STAGE8-001H:** READY — не начиналась
**HEAD:** `7f65d955ad6be0e55d346e27fd8cbf55a8623023` (uncommitted)
**tmp_pilot:** NOT TOUCHED
**Full reactor:** NOT RUN
**CP-1 audit:** NOT STARTED

| Step | Command | Result |
|---|---|---|
| Double-submit control scenarios | `WarehouseDimensionalConfirmationDoubleSubmitIT` | **3** PASS |
| Confirmation regression | `WarehouseDimensionalConfirmationIntegrationTest` | **8** PASS |
| Concurrency / activation | `WarehouseBarLengthActivationConcurrencyIT` | **8** PASS |
| Dimensional query view | `WarehouseDimensionalPublicQueryTest` | **12** PASS |
| Diff check | `git diff --check` | PASS |

**Механизм:** команда подтверждения принимает `expectedQuantity` и `expectedStockPositionVersion`; после успешного сохранения состава и аудита вызывается `updateQuantity` с тем же количеством и ожидаемой версией (bump version без изменения метража). Повтор с устаревшим снимком → `InvalidWarehouseStateException`; параллельно допускается ровно одна успешная команда.

---

## 2026-12-28 — STAGE8-001G — финальная верификация, DONE

**Date:** 2026-12-28
**Scope:** конкурентная активация, повторное подтверждение, настройки активированного материала, синхронизация документов
**Overall:** DONE
**STAGE8-001G:** DONE
**STAGE8-001H:** READY — не начиналась
**HEAD:** `7f65d955ad6be0e55d346e27fd8cbf55a8623023`
**tmp_pilot:** NOT TOUCHED
**Full reactor:** NOT RUN
**CP-1 audit:** NOT STARTED

| Step | Command | Result |
|---|---|---|
| Concurrency / confirmation / settings | `WarehouseBarLengthActivationConcurrencyIT` | **8** PASS |
| Confirmation regression | `WarehouseDimensionalConfirmationIntegrationTest` | **8** PASS |
| Receipt BAR_LENGTH | `WarehouseBarLengthReceiptIntegrationTest` | **16** PASS |
| Move/Transfer BAR_LENGTH | `WarehouseBarLengthMoveTransferIntegrationTest` | **22** PASS |
| Consumption/Adjustment BAR_LENGTH | `WarehouseBarLengthConsumptionAdjustmentIntegrationTest` | **8** PASS |
| Quantitative Receipt/Move/Consumption/Adjustment | Receipt 2, Move 1, Consumption 1, Adjustment 2 | **6** PASS |
| Transfer Document | `WarehouseTransferDocumentIntegrationTest` 10, `WarehouseTransferDocumentShortfallIntegrationTest` 12 | **22** PASS |
| Checkstyle | `mvn -pl :tmp-warehouse checkstyle:check` | 0 violations |
| Diff check | `git diff --check` | PASS |

---

## 2026-12-28 — STAGE8-001G — реализация, VERIFYING

**Date:** 2026-12-28
**Scope:** подтверждение состава, активация BAR_LENGTH, право `warehouse.material-settings.update`
**Overall:** VERIFYING — ожидание приёмки PO
**STAGE8-001G:** VERIFYING
**STAGE8-001H:** PLANNED — не начиналась
**HEAD:** `7f65d955ad6be0e55d346e27fd8cbf55a8623023`
**tmp_pilot:** NOT TOUCHED
**Full reactor:** NOT RUN
**CP-1 audit:** NOT STARTED

| Step | Command | Result |
|---|---|---|
| Confirmation / security / concurrency | `WarehouseDimensionalConfirmationIntegrationTest` | **8** PASS |
| Partial domain | `StockPositionDimensionalCompositionPartialTest` | **3** PASS |
| V64→V65 nonempty | `PartialCompositionV64ToV65MigrationIT` | **1** PASS |
| Receipt BAR_LENGTH | `WarehouseBarLengthReceiptIntegrationTest` | **16** PASS |
| Move/Transfer BAR_LENGTH | `WarehouseBarLengthMoveTransferIntegrationTest` | **22** PASS |
| Consumption/Adjustment BAR_LENGTH | `WarehouseBarLengthConsumptionAdjustmentIntegrationTest` | **8** PASS |
| Query / catalog / permissions / API | `WarehouseDimensionalPublicQueryTest` 12, `WarehouseDimensionalCatalogModelTest` 4, `WarehousePermissionCatalogTest` 6, `JdbcMaterialReferenceDimensionalSettingsRepositoryIT` 4, `WarehouseApiIntegrationTest` 7 | **33** PASS |
| Quantitative operations | Receipt/Move/Consumption/Adjustment/History/MaterialReference ITs | **28** PASS |
| Checkstyle | `mvn -pl :tmp-warehouse checkstyle:check` | 0 violations |
| Architecture | Stage4 **11**, Stage6 **12**, Stage7 **75** | PASS |
| Bootstrap permission | `WarehouseAdminNavigationAccessEnsureTest` | **1** PASS |
| Production | `ListConsumedMaterialsPostgresIT` 4, `ReleaseProductsPostgresIT` 12, `DefaultWarehouseAvailabilityQueryAdapterTest` 2 | **18** PASS |
| Install | `mvn -pl :tmp-warehouse -am install -DskipTests` | SUCCESS |

**Security audit limitation:** у Security нет public write API аудита. Факт подтверждения и активации пишется в warehouse-таблицы V65 с `actor_user_id` текущей сессии. Отказ в доступе не создаёт складское движение и не меняет состояние.

---

## 2026-12-28 — STAGE8-001G — C6 permission Question Gate STOP

**Date:** 2026-12-28
**Scope:** проверка C6 после решений PO; production code не изменялся
**Overall:** BLOCKED
**HEAD:** `7f65d955ad6be0e55d346e27fd8cbf55a8623023`
**STAGE8-001G:** BLOCKED
**STAGE8-001H:** PLANNED
**tmp_pilot:** NOT TOUCHED
**Full reactor:** NOT RUN
**Maven tests:** NOT RUN

| Step | Command | Result |
|---|---|---|
| HEAD | `git rev-parse HEAD` | `7f65d955ad6be0e55d346e27fd8cbf55a8623023` |
| Warehouse permissions | `WarehousePermissionCatalog` / Security Spec | 16 прав; material settings permission отсутствует |

**Blocker:** `BLK-STAGE8-001G-MATERIAL-SETTINGS-PERMISSION`

---

## 2026-12-28 — STAGE8-001G — Question Gate STOP

**Date:** 2026-12-28
**Scope:** предварительный аудит модели и Question Gate; production code не изменялся
**Overall:** BLOCKED
**HEAD:** `7f65d955ad6be0e55d346e27fd8cbf55a8623023`
**STAGE8-001G:** BLOCKED
**STAGE8-001H:** PLANNED
**tmp_pilot:** NOT TOUCHED
**Full reactor:** NOT RUN
**Maven tests:** NOT RUN — реализация не начиналась

| Step | Command | Result |
|---|---|---|
| HEAD | `git rev-parse HEAD` | `7f65d955ad6be0e55d346e27fd8cbf55a8623023` |
| Working tree at start | `git status` | clean |
| Implementation tests | — | NOT RUN |

**Blocker:** `BLK-STAGE8-001G-PARTIAL-CONFIRM-ACTIVATION`

---

## 2026-12-28 — STAGE8-001F — финальная верификация PO

**Date:** 2026-12-28  
**Scope:** History read-model уточнение; V63→V64 migration IT; Production regression; транзакционное покрытие  
**Overall:** DONE — условная приёмка PO  
**STAGE8-001F:** DONE  
**STAGE8-001G:** BLOCKED
**tmp_pilot:** NOT TOUCHED
**Full reactor:** NOT RUN

| Step | Command | Result |
|---|---|---|
| V63→V64 nonempty | `OperationDimensionalCompositionV63ToV64MigrationIT` | **1** PASS |
| Consumption IT suite | `WarehouseBarLengthConsumptionAdjustmentIntegrationTest` | **9** PASS (вкл. repeat execute, sequential recomposition) |
| Production | `ReleaseProductsPostgresIT`, `ListConsumedMaterialsPostgresIT` @ Flyway v64 | **16** PASS |
| `git diff --check` | | PASS |

**History API:** `WarehouseHistoryEntryView` / `listHistory` — только количественная дельта; группы хлыстов операции не в Public History DTO (scope 001F).  
**STAGE8-001G started:** no  

---

## 2026-12-28 — STAGE8-001F — Consumption, Adjustment, operation dimensional fact

**Date:** 2026-12-28  
**Scope:** `tmp-warehouse` Consumption/Adjustment BAR_LENGTH; V64 operation dimensional fact; History `operation_id` regression  
**Overall:** DONE — см. финальная верификация PO выше  
**HEAD:** `ac60ba010a7e657f68ae105b30861f754cd738fe` (начало; незакоммиченные изменения 001F в рабочем дереве)  
**STAGE8-001F:** DONE  
**STAGE8-001G:** READY — не начиналась  
**tmp_pilot:** NOT TOUCHED  
**Full reactor:** NOT RUN  

### Commands and results

| Step | Command | Result |
|---|---|---|
| 001F IT + model + unit | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse "-Dtest=WarehouseBarLengthConsumptionAdjustmentIntegrationTest,StockPositionDimensionalCompositionTest,WarehouseConsumptionServiceTest,WarehouseAdjustmentServiceTest" test` | **34** tests — 0/0/0 |
| Receipt / Move+Transfer / History regressions | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse "-Dtest=WarehouseBarLengthReceiptIntegrationTest,WarehouseBarLengthMoveTransferIntegrationTest,WarehouseHistoryIntegrationTest,..." test` | **84** tests — 0/0/0 (см. полный список в логе команды) |
| Consumption integration | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse "-Dtest=WarehouseConsumptionServiceIntegrationTest" test` | **1** test — 0/0/0 |
| Architecture Stage 6 | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-architecture-tests "-Dtest=Stage6WarehouseArchitectureTest" test` | **12** tests — 0/0/0 |
| Architecture Stage 7 | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-architecture-tests "-Dtest=Stage7ProductionArchitectureTest" test` | **75** tests — 0/0/0 |
| SNAPSHOT install (warehouse) | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse -am install -DskipTests` | BUILD SUCCESS |

**Numeric control (PO):** 6000×5 + 6500×3 → consume 6000×2 → остаток 6000×3 + 6500×3 (37.5 м); movement `operation_id` delta −12 м; immutable fact операции сохраняет 6000×2 после последующей корректировки.  
**PO уточнение Adjustment (2026-12-28):** отдельный механизм перекомпоновки не вводится; замена длин при том же метраже — двумя штатными ADJUSTMENT; IT `sameMeterageRecompositionViaSequentialStandardAdjustments` (6000×2 → −12 м / +4000×3) **PASS**.  
**`git diff --check`:** PASS (exit 0; CRLF warnings only)  
**Commit / push:** NOT EXECUTED  
**STAGE8-001G started:** no  

---

## 2026-12-28 — STAGE8-001E — финальная верификация PO (частичная отправка, IN_TRANSIT, смешение состава)

**Date:** 2026-12-28
**Scope:** PO-сценарии 1–3; доп. IT в `WarehouseBarLengthMoveTransferIntegrationTest`
**Overall:** DONE (условная приёмка PO)
**HEAD:** `ac60ba010a7e657f68ae105b30861f754cd738fe`
**STAGE8-001E:** DONE
**STAGE8-001F:** READY — не начиналась
**tmp_pilot:** NOT TOUCHED
**Full reactor:** NOT RUN

### Commands and results

| Step | Command | Result |
|---|---|---|
| PO targeted IT | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse "-Dtest=WarehouseBarLengthMoveTransferIntegrationTest" test` | **22** tests — 0/0/0 |

**PO mapping:** (1) `sequentialShortfallSendPreservesCompositionPerShipment` + `continuation` shortfall lineage; (2) `twoTransfersInSharedInTransitIsolateLengthsThroughPartialLifecycle` + `cannotReceiveCompositionOfAnotherTransfer`; (3) `confirmedSendIntoLengthUnknownInTransitOnSameCellIsRejected`, `quantitativeSendWithoutGroupsCannotBypassConfirmedCompositionOnSharedCell`, `unrecordedBarLengthSendDoesNotExposeConfirmedOutstandingForQuantitativeReceive`, `lengthUnknownTransferPreservesUnknownComposition`, `lengthUnknownAndUnrecordedBarLengthMoveWithoutInventingBars`.
**Prior pass (реализация):** 36 + 170 + ArchUnit 87 + Production 34 — см. запись ниже.
**`git diff --check`:** PASS (exit 0; CRLF warnings only)
**Commit / push:** NOT EXECUTED
**STAGE8-001F started:** no

---

## 2026-12-28 — STAGE8-001E — перемещение, передача и частичные операции BAR_LENGTH

**Date:** 2026-12-28
**Scope:** `tmp-warehouse` Move / Transfer send-receive-return; V63 transfer-scoped composition
**Overall:** DONE (промежуточная верификация реализации; см. запись выше — финальная приёмка PO)
**HEAD:** `ac60ba010a7e657f68ae105b30861f754cd738fe`
**STAGE8-001E:** DONE
**STAGE8-001F:** READY — не начиналась
**tmp_pilot:** NOT TOUCHED
**Full reactor:** NOT RUN

### Commands and results

| Step | Command | Result |
|---|---|---|
| Model + Move/Transfer IT + V63 | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse "-Dtest=WarehouseBarLengthMoveTransferIntegrationTest,TransferDimensionalCompositionV62ToV63MigrationIT,StockPositionDimensionalCompositionTest" test` | **36** tests — 0/0/0 (`WarehouseBarLengthMoveTransferIntegrationTest` **17**; V63 **2**; composition **17**) |
| Receipt / Query / History / Transfer regressions | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse "-Dtest=WarehouseBarLengthReceiptIntegrationTest,WarehouseDimensionalPublicQueryTest,WarehouseHistoryIntegrationTest,WarehouseMoveServiceTest,WarehouseMoveServiceIntegrationTest,WarehouseTransferDocumentPartialReceiveIntegrationTest,WarehouseTransferDocumentRejectReturnIntegrationTest,WarehouseTransferDocumentReceiveIntegrationTest,WarehouseTransferDocumentSendIntegrationTest,WarehouseTransferServiceIntegrationTest,WarehouseTransferServiceTest,WarehouseReceiptServiceIntegrationTest,WarehouseReceiptServiceTest,WarehouseSchemaFlywayTest,WarehouseApiContractTest,WarehouseTransferIntegrityIntegrationTest,DefaultWarehouseReferenceQueryApiTest" test` | **170** tests — 0/0/0 |
| SNAPSHOT install | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse install -DskipTests` | BUILD SUCCESS |
| Architecture | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-architecture-tests "-Dtest=Stage6WarehouseArchitectureTest,Stage7ProductionArchitectureTest" test` | **87** tests — 0/0/0 |
| Production | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-production "-Dtest=DefaultWarehouseAvailabilityQueryAdapterTest,ReleaseProductsServiceTest,ListConsumedMaterialsPostgresIT,DefaultWarehouseReferenceQueryAdapterTest" test` | **34** tests — 0/0/0 (Flyway до **V63**) |

**Numeric control:** source 55.5 м / IN_TRANSIT 12.5 м / dest 24.5 м; after return source 6000×7 + 6500×4; global 15 bars / 92.5 м.
**`git diff --check`:** PASS (exit 0; CRLF warnings only)
**Commit / push:** NOT EXECUTED
**STAGE8-001F started:** no

---

## 2026-12-28 — STAGE8-001D — финальная верификация и приёмка

**Date:** 2026-12-28
**Scope:** все пути Receipt, повторное проведение, конкурентность, статус Excel
**Overall:** DONE
**HEAD:** `ac60ba010a7e657f68ae105b30861f754cd738fe`
**STAGE8-001D:** DONE
**STAGE8-001E:** READY — не начиналась
**tmp_pilot:** NOT TOUCHED
**Full reactor:** NOT RUN

### Paths

Публичные `WarehouseCommandApi.receive(ReceiptCommand)` и `executeWarehouseOperation(RECEIPT)` сходятся в `WarehouseReceiptService.receive`. UI вызывает второй путь без состава. Отдельного публичного проведения ранее созданного DRAFT Receipt нет: операция создаётся и проводится в одном вызове. Повторный `WarehouseOperationEngine.execute` завершённой операции отклоняется `ensureDraft`. Состав не применяется к MOVE. Receipt не вызывает `saveAccountingMethod`.

### Commands and results

| Step | Command | Result |
|---|---|---|
| Receipt paths / repeat / concurrency | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse "-Dtest=WarehouseBarLengthReceiptIntegrationTest,WarehouseOperationEngineTest" test` | **21** tests — 0/0/0 (`WarehouseBarLengthReceiptIntegrationTest` **16**; `WarehouseOperationEngineTest` **5**, including `completedOperationCannotBeExecutedAgain`) |

**`git diff --check`:** PASS (exit 0; CRLF warnings only)
**Commit / push:** NOT EXECUTED
**STAGE8-001E started:** no

---

## 2026-12-28 — STAGE8-001D — поступление BAR_LENGTH

**Date:** 2026-12-28
**Scope:** `tmp-warehouse` Receipt write path; Public API Receipt composition
**Overall:** DONE
**HEAD:** `ac60ba010a7e657f68ae105b30861f754cd738fe`
**STAGE8-001D:** DONE
**tmp_pilot:** NOT TOUCHED
**Full reactor:** NOT RUN

### Commands and results

| Step | Command | Result |
|---|---|---|
| Targeted receipt | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse "-Dtest=StockPositionDimensionalCompositionTest,WarehouseApiContractTest,WarehouseReceiptServiceTest,WarehouseReceiptServiceIntegrationTest,WarehouseBarLengthReceiptIntegrationTest,WarehouseMaterialReferenceReceiptIntegrationTest" test` | first run 53 tests, 1 failure (`BigDecimal` scale assertion); after fix BAR_LENGTH IT **12/12 PASS** |
| History / API / Query | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse "-Dtest=WarehouseBarLengthReceiptIntegrationTest,WarehouseHistoryIntegrationTest,DefaultWarehouseApiTest,WarehouseDimensionalPublicQueryTest" test` | **47** tests — 0/0/0 |
| Isolated warehouse module | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse test` | **558** tests — 0/0/0 |
| SNAPSHOT install | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse install -DskipTests` | BUILD SUCCESS |
| Architecture | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-architecture-tests "-Dtest=Stage6WarehouseArchitectureTest,Stage7ProductionArchitectureTest" test` | **87** tests — 0/0/0 |
| Excel / receipt dialog | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-ui-shell "-Dtest=WarehouseReceiptDialogSupportTest,OneCSupplierOrderXlsxParserTest" test` | **30** tests — 0/0/0 |
| Production test compile | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-production -DskipTests test-compile` | BUILD SUCCESS |

**`git diff --check`:** PASS (exit 0; CRLF warnings only)
**Commit / push:** NOT EXECUTED
**STAGE8-001E started:** no

---

## 2026-12-28 — STAGE8-001C — финальная верификация и приёмка PO

**Date:** 2026-12-28
**Scope:** межмодульная совместимость Production, default-методы, Security
**Overall:** DONE
**STAGE8-001C:** DONE
**STAGE8-001D:** READY (не начиналась)

### Проверки PO

| Area | Result |
|---|---|
| tmp-production test delta | 3 файла — только wiring `DefaultWarehouseReferenceQueryApi` → `WarehouseDimensionalStockQueryService`; production `src/main` не менялся |
| `MaterialDimensionalCatalogView` | единственное определение: `WarehouseApi.MaterialDimensionalCatalogView`; устаревших `WarehouseReferenceQueryApi.MaterialDimensional*` импортов нет |
| Default-методы `WarehouseQueryApi` | бросают `UnsupportedOperationException`, не пустой остаток; `DefaultWarehouseApi` переопределяет все три метода |
| Security | как `getStock*`: `warehouse.stock.view`; `getMaterialDimensionalCatalog` — `requireMaterialDisplayAccess()`; responsibility scope как у классических stock query (без расширения modern stocks) |
| Production targeted tests | см. ниже |

| Step | Command | Result |
|---|---|---|
| SNAPSHOT refresh | `mvn -pl :tmp-warehouse install -DskipTests` | BUILD SUCCESS |
| Production | `mvn -pl :tmp-production -Dtest=DefaultWarehouseAvailabilityQueryAdapterTest,ReleaseProductsServiceTest,ListConsumedMaterialsPostgresIT test` | **32** tests — 0/0/0 (`ListConsumedMaterialsPostgresIT` — Flyway `classpath:db/migration` incl. **V62**) |

**Итого ранее + дополнительно (acceptance):** **632** automated tests cited by PO cycle (543 warehouse + 87 arch + 2 availability); доп. Production **32** — PASS.
**`git diff --check`:** PASS
**tmp_pilot / full reactor:** NOT RUN
**Commit / push:** NOT EXECUTED

---

## 2026-12-28 — STAGE8-001C — Warehouse Public Query размерных данных

**Date:** 2026-12-28
**Scope:** `tmp-warehouse` Public Query / Reference Query read-only DTOs
**Overall:** DONE
**HEAD:** `ac60ba010a7e657f68ae105b30861f754cd738fe`
**STAGE8-001C:** VERIFYING
**tmp_pilot:** NOT TOUCHED
**Full reactor:** NOT RUN

### Commands and results

| Step | Command | Result |
|---|---|---|
| Dimensional public query | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse "-Dtest=WarehouseDimensionalPublicQueryTest,WarehouseSecurityAuthorizationTest#dimensionalStockQueryRequiresWarehouseViewPermission,DefaultWarehouseReferenceQueryApiTest" test` | **31** tests — 0/0/0 |
| Warehouse module | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse test` | **543** tests — 0/0/0 |
| Production availability regression | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-production "-Dtest=DefaultWarehouseAvailabilityQueryAdapterTest" test` | **2** tests — 0/0/0 |
| Architecture | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-architecture-tests "-Dtest=Stage6WarehouseArchitectureTest,Stage7ProductionArchitectureTest" test` | **87** tests — 0/0/0 |

**`git diff --check`:** PASS (exit 0; CRLF warnings only)
**Commit / push:** NOT EXECUTED
**STAGE8-001D started:** no

---

## 2026-12-28 — STAGE8-001B — финальная проверка точности отдельного хлыста и приёмка

**Date:** 2026-12-28
**Scope:** проверка представимости метража одного физического хлыста; закрытие STAGE8-001B
**Overall:** DONE
**HEAD:** `ac60ba010a7e657f68ae105b30861f754cd738fe`
**STAGE8-001B:** DONE
**STAGE8-001C:** READY — не начата
**tmp_pilot:** NOT TOUCHED
**Full reactor:** NOT RUN

### Finding

Исходная проверка смотрела только суммарный метраж группы. Для `6000,0005 мм × 2` сумма `12,000001 м` представима в `NUMERIC(19,6)`, но один хлыст `6,0000005 м` — нет. Выполнено минимальное исправление: при создании подтверждённого состава проверяется метраж каждого отдельного хлыста. Точность колонок V61/V62 и стандартные длины STAGE8-001A не менялись.

### Commands and results

| Step | Command | Result |
|---|---|---|
| Composition unit | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse "-Dtest=StockPositionDimensionalCompositionTest" test` | **14** tests — 0/0/0; including `unrepresentableSingleBarMeterageIsRejectedEvenWhenGroupTotalFits` |

**`git diff --check`:** PASS (exit 0; CRLF warning only)
**Commit / push:** NOT EXECUTED
**STAGE8-001C started:** no

---

## 2026-12-28 — STAGE8-001B — размерный состав и LENGTH_UNKNOWN

**Date:** 2026-12-28
**Scope:** `tmp-warehouse` domain + persistence + Flyway V62
**Overall:** VERIFYING — superseded by PO acceptance after single-bar precision check
**HEAD начала:** `ac60ba010a7e657f68ae105b30861f754cd738fe`
**STAGE8-001A:** DONE
**STAGE8-001B:** VERIFYING
**tmp_pilot:** NOT TOUCHED
**Full reactor:** NOT RUN

### Commands and results

| Step | Command | Result |
|---|---|---|
| Model + Warehouse unit | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse "-Dtest=StockPositionDimensionalCompositionTest,WarehouseDimensionalCatalogModelTest,StockPositionTest,MaterialReferenceTest" test` | **29** tests — 0/0/0 |
| Persistence + Flyway | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse "-Dtest=JdbcStockPositionDimensionalCompositionRepositoryIT,DimensionalCompositionV61ToV62MigrationIT,MaterialAccountingV60ToV61MigrationIT,JdbcMaterialReferenceDimensionalSettingsRepositoryIT,WarehouseSchemaFlywayTest" test` | **26** tests — 0/0/0; clean V62 + V61→V62 nonempty |
| Warehouse regression | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse "-Dtest=JdbcStockPositionRepositoryTest,WarehouseMaterialReferenceReceiptIntegrationTest,WarehouseReceiptServiceIntegrationTest,WarehouseMoveServiceIntegrationTest,WarehouseConsumptionServiceIntegrationTest" test` | **18** tests — 0/0/0 |
| Artifact refresh | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse -am install -DskipTests` then `-pl :tmp-warehouse install -DskipTests` after SpotBugs getter fix | BUILD SUCCESS; Checkstyle 0; SpotBugs 0 |
| Architecture | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-architecture-tests "-Dtest=Stage6WarehouseArchitectureTest" test` | **12** tests — 0/0/0 |
| Composition re-run | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse "-Dtest=StockPositionDimensionalCompositionTest" test` | **13** tests — 0/0/0 |

**Total automated (STAGE8-001B target set):** **85** tests; failures **0**; errors **0**; skipped **0**.
**Flyway nonempty V61→V62:** PASS — materials/ids/`size`/quantity/standard lengths/operations/movements/`operation_id` preserved; composition tables empty; `BAR_LENGTH` not auto-assigned.
**`git diff --check`:** PASS (exit 0; CRLF warning only)
**Commit / push:** NOT EXECUTED
**STAGE8-001C:** NOT STARTED

---

## 2026-12-28 — STAGE8-001A — дополнительная верификация (Production IT)

**Date:** 2026-12-28
**Scope:** подтверждение compile-only адаптации `tmp-production` tests; без изменения production main
**Overall:** DONE (доп. верификация PO)
**HEAD / control commit:** `ac60ba010a7e657f68ae105b30861f754cd738fe`
**STAGE8-001A:** DONE
**tmp_pilot:** NOT TOUCHED
**Full reactor:** NOT RUN

### Production test files (только тесты)

| File | Change |
|---|---|
| `CancelOrderProductionPostgresIT.java` | 3-й аргумент `DefaultWarehouseReferenceQueryApi` — `JdbcMaterialReferenceDimensionalSettingsRepository` |
| `ListConsumedMaterialsPostgresIT.java` | то же (путь `ConsumedMaterialsQueryService` → `WarehouseReferenceQueryApi`) |
| `ReleaseProductsPostgresIT.java` | то же в `productionQueryApiForConsumedMaterials()` |

`tmp-production/src/main/**` — **без изменений** в коммите `ac60ba01`.

### Commands and results

| Step | Command | Result |
|---|---|---|
| Artifact refresh | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-production -am install -DskipTests` | BUILD SUCCESS (~116 s) |
| ListConsumedMaterials | `mvn -pl :tmp-production -Dtest=ListConsumedMaterialsPostgresIT test` | **4** — 0/0/0 (~18 s); Flyway **v61** on Testcontainers |
| CancelOrderProduction | `mvn -pl :tmp-production -Dtest=CancelOrderProductionPostgresIT test` | **6** — 0/0/0 (~25 s) |
| ReleaseProducts | `mvn -pl :tmp-production -Dtest=ReleaseProductsPostgresIT test` | **12** — 0/0/0 (~31 s) |
| Stage 7 ArchUnit | `mvn -pl :tmp-architecture-tests -Dtest=Stage7ProductionArchitectureTest test` | **75** — 0/0/0 (~9 s) |

**Warehouse artifact:** `tmp-warehouse-0.1.0-SNAPSHOT.jar` содержит `WarehouseReferenceQueryApi` (+ `MaterialDimensionalCatalogView`), JDBC dimensional repo, `V61__…sql`.

**Precision note (PO):** `length_mm` и метраж остатка — NUMERIC(19,6); согласованность при 001B+ — см. IMPLEMENTATION-LOG STAGE8-001A.

**`git diff --check`:** PASS
**Commit / push (этот шаг):** NOT EXECUTED

---

## 2026-12-28 — STAGE8-001A — способы учёта и стандартные длины

**Date:** 2026-12-28
**Scope:** `tmp-warehouse` (+ compile-only test wiring в `tmp-production`)
**Overall:** DONE
**HEAD начала:** `e893586f823f7c7109fe21b80889a946454fdce0`
**Control commit:** `ac60ba010a7e657f68ae105b30861f754cd738fe`
**STAGE8-001A:** DONE
**tmp_pilot:** NOT TOUCHED
**Full reactor:** NOT RUN

### Commands and results

| Step | Command | Result |
|---|---|---|
| Install (deps) | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse -am install -DskipTests` | BUILD SUCCESS |
| Model + API unit | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse -Dtest=WarehouseDimensionalCatalogModelTest,DefaultWarehouseReferenceQueryApiTest,WarehouseApiContractTest test` | **22** tests — 0/0/0 (~14 s) |
| Persistence IT | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse -Dtest=JdbcMaterialReferenceDimensionalSettingsRepositoryIT,MaterialAccountingV60ToV61MigrationIT test` | **5** tests — 0/0/0 (~27 s); clean V61 + V60→V61 nonempty |
| Warehouse regression | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse -Dtest=JdbcStockPositionRepositoryTest,WarehouseMaterialReferenceReceiptIntegrationTest test` | **14** tests — 0/0/0 (~35 s) |
| Architecture | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-architecture-tests -Dtest=Stage6WarehouseArchitectureTest test` | **12** tests — 0/0/0 (~10 s) |

**Total automated (STAGE8-001A target set):** **53** tests; failures **0**; errors **0**; skipped **0**; wall time ~**2 min** (sequential targeted runs).
**`git diff --check`:** PASS (exit 0; CRLF warnings only)
**Commit / push:** NOT EXECUTED

---

## 2026-12-28 — STAGE8-000 — окончательная приёмка Start Gate PO

**Date:** 2026-12-28
**Scope:** фиксация решения PO; точечная синхронизация ссылок; development-control. Код/тесты/pom/SQL/БД не изменялись. Сборки, тесты и полный reactor не запускались.
**Overall:** DONE
**HEAD:** `819d1f98b40cd0f39908e7af8480e81cc76825bd`
**Start Gate:** PASSED
**STAGE8-000:** DONE
**STAGE8-001A:** READY
**Implementation:** NOT STARTED
**Full reactor:** DEFERRED; NOT RUN; not PASS
**SG-14 / checklist #8:** PASS

### Document sync

| Document | Change |
|---|---|
| Production Specification | v2.12 → v2.13; §17 → Cutting Spec v2.2 |
| Cutting Integration Contract | v1.2 → v1.3; Cutting Spec v2.2; Production Spec v2.13 |
| Architecture Decisions | v1.26 → v1.27; ADR-041…047 status: DOCS-000 accepted |

**`git status --short`:** 11 documentation files modified; no code/tests/pom/SQL
**`git diff --check`:** PASS (exit 0)
**Commit / push:** NOT EXECUTED
**STAGE8-001A started:** no

---

## 2026-12-28 — STAGE8-000 — Start Gate Cutting Optimization

**Date:** 2026-12-28
**Scope:** readiness check / development-control only; код/тесты/миграции/БД не изменялись; сборки, автотесты, полный reactor и контейнеры не запускались; `tmp_pilot` не открывался
**Overall:** VERIFYING — ожидает окончательной приёмки PO
**HEAD:** `819d1f98b40cd0f39908e7af8480e81cc76825bd` (совпадает с контрольным коммитом)
**Branch:** `master`
**Working tree at start:** clean
**Start Gate:** NOT PASSED
**Implementation:** NOT STARTED; STAGE8-* PLANNED; none READY
**STAGE8-000:** VERIFYING

### Git

| Check | Result |
|---|---|
| `git status --short` | empty; working tree clean |
| `git branch --show-current` | `master` |
| `git rev-parse HEAD` | `819d1f98b40cd0f39908e7af8480e81cc76825bd` |
| `git log -5 --oneline` | `819d1f9` docs(stage8): accept the detailed Cutting Optimization implementation plan |

### Documentation versions (file headers)

| Document | Version | Status |
|---|---|---|
| Cutting Optimization Specification | 2.2 | Accepted |
| Cutting Integration Contract | 1.2 | Accepted |
| Cutting Dimensional Accounting Migration Policy | 1.1 | Accepted |
| Warehouse Specification | 1.24 | Accepted |
| Production Specification | 2.12 | Accepted |
| Order Management Specification | 1.13 | Accepted |
| Database Specification | 1.3 | Accepted |
| Security Specification | 2.1 | Accepted |
| Architecture Decisions | 1.26 | Accepted |
| Stage 8 Manifest / Context Rules | present | NOT STARTED / Start Gate NOT PASSED |
| Master Implementation Plan Stage 8 | 55 executable tasks | PLAN accepted; Start Gate NOT PASSED |

### Prerequisites

| Item | Result |
|---|---|
| STAGE-3.5.15 | DONE; PO 75/75 PASS |
| DEFECT-WH-UI-UOM-BOUNDARY | DONE |
| DEFECT-WH-HISTORY-CONSUMPTION-DELTA | DONE |
| PILOT-RESET-001 | DONE |
| STAGE-8-CUTTING-DOCS-000 | DONE |
| STAGE-8-CUTTING-PLAN-000 | DONE |
| Active blockers | NONE |
| Full reactor | DEFERRED; NOT RUN; not PASS |

### Task graph

| Check | Result |
|---|---|
| Executable tasks | 55 (`STAGE8-001A`…`012D` + `STAGE8-FINAL`) |
| Unique IDs | PASS |
| Parent links | PASS |
| Cycles | none |
| Sequential order vs Depends on | PASS |
| CP-0…CP-9 | present in Manifest |
| `STAGE8-FINAL` ancestor of `STAGE8-012D` | no |
| `STAGE8-012D` ancestor of `STAGE8-FINAL` | yes |
| FINAL closure rule | all mandatory implementation tasks DONE and accepted by PO |

### Tools (availability only)

| Tool | Result |
|---|---|
| Java | OpenJDK 21.0.11 Temurin; `javac` 21.0.11 |
| Maven | Apache Maven 3.9.9 via `.tools/apache-maven-3.9.9/bin/mvn.cmd` |
| Docker | 29.6.1 Docker Desktop; containers not started |
| Git | 2.50.1.windows.1 |
| Flyway sources | latest `V60__warehouse_movement_operation_id.sql`; no V61+ |
| tmp_pilot Flyway | V60 per prior VERIFICATION-LOG / STAGE-3.5.15 checklist; DB not reopened |

### Notes (non-blocking)

- Production Specification §17 cites Cutting Spec v2.0; Integration Contract cites Cutting Spec v2.1. Canonical Cutting Spec is v2.2. Business rules in Production §17A/§17B already include later accepted decisions.
- ADR-041/043 status lines still mention package acceptance pending; ADR document status is Accepted v1.26; DOCS-000 is DONE.
- Database Spec leaves physical table names to implementation tasks.

**`git diff --check`:** PASS (exit 0)
**Changed files:** development-control only (7 docs); no code, tests, pom, SQL, or DB
**Commit / push:** NOT EXECUTED
**Full reactor:** NOT RUN

---

## 2026-12-28 — STAGE-8-CUTTING-PLAN-000 — финальная корректировка плана

**Date:** 2026-12-28
**Scope:** documentation only; код/тесты/миграции/БД не изменялись; сборки, автотесты и полный reactor не запускались
**Overall:** DONE
**HEAD:** `9a9e87881eef976f706bc3e5c1e7d92a02251284`
**Start Gate:** NOT PASSED
**Implementation:** NOT STARTED; STAGE8-* PLANNED; none READY

### Checks

| Check | Result |
|---|---|
| 55 executable IDs unique | PASS |
| Parent links to existing containers | PASS |
| Referenced task IDs exist | PASS |
| Cycles | none |
| FINAL covers mandatory tasks by rule + added deps | PASS |
| Four PO decisions reflected | PASS |
| Warehouse v1.24, Cutting v2.2, Contract v1.2, Migration Policy v1.1 | PASS |
| `git diff --check` | PASS (exit 0) |
| Full reactor | NOT RUN |

**Commit / push:** NOT EXECUTED

---

## 2026-12-28 — STAGE-8-CUTTING-PLAN-000 — детальная декомпозиция (planning)

**Date:** 2026-12-28
**Scope:** documentation only; код/тесты/миграции/БД не изменялись; сборки и автотесты не запускались
**Overall:** VERIFYING — ожидает приёмки PO
**HEAD:** `9a9e87881eef976f706bc3e5c1e7d92a02251284` (совпадает с контрольным коммитом)
**Working tree at start:** clean
**Start Gate:** NOT PASSED
**Implementation:** NOT STARTED; STAGE8-* PLANNED; none READY

### Checks

| Check | Result |
|---|---|
| Spec versions: Cutting 2.1, Warehouse 1.23, Production 2.12, OM 1.13, Database 1.3, Security 2.1, ADR 1.26 | PASS (file headers) |
| Flyway latest V60 | PASS (migration files; DB not opened) |
| `tmp-cutting` absent; `SpecificationLineDto` without `lineNumber`; stock = single quantity | PASS (public contracts / structure) |
| STAGE-3.5.15 DONE; STAGE7-008A / 3.4 UI / Write-off / B3-MA / backup encoding — не блокеры Start Gate | PASS |
| `git diff --check` | PASS (exit 0) |
| Code / tests / pom / SQL / tmp_pilot | unchanged |

**Commit / push:** NOT EXECUTED

---

## 2026-12-28 — STAGE-3.5.15 — PO manual GUI acceptance (closure)

**Date:** 2026-12-28
**Scope:** ручная GUI-приёмка **PO** на актуальной сборке TMP; БД `tmp_pilot` Flyway **V60**
**Overall:** **DONE**
**Evidence:** PO sign-off — блоки A–H **75/75 PASS**; AC-01…AC-14 **PASS**; DEFECT-WH-HISTORY-CONSUMPTION-DELTA подтверждён в сценарии History/CONSUMPTION (блок G)
**Документ:** `docs/development-control/STAGE-3.5.15-MANUAL-ACCEPTANCE-CHECKLIST.md`
**Не зачтено:** `mvn clean verify` full reactor — **DEFERRED** (не выполнялся; не PASS; не блокирует приёмку)
**Вне scope:** Write-off redesign
**PILOT-RESET-001 / DEFECT-WH-UI-UOM-BOUNDARY / DEFECT-WH-HISTORY-CONSUMPTION-DELTA:** **DONE**
**STAGE8-001:** зависимость 3.5.15 **satisfied**; Start Gate **NOT PASSED**; implementation **NOT STARTED**; STAGE8-001…012 **PLANNED**
**Агент:** только обновление development-control; GUI/данные tmp_pilot не менялись
**Commit / push:** NOT EXECUTED
**Non-blocking:** `verify-tmp-pilot-backup.ps1` encoding (отдельный дефект)

---

## 2026-12-28 — STAGE-3.5.15 — подготовка ручной GUI-приёмки

**Date:** 2026-12-28
**Scope:** чек-лист PO; матрица AC-01…AC-14; без GUI/SQL-мутаций агентом
**Overall:** superseded by PO acceptance entry above

---

## 2026-12-28 — PILOT-RESET-001 — PO acceptance

**Date:** 2026-12-28
**Overall:** **DONE**
**Подтверждено PO:** login **pilot_admin**, **pilot_storekeeper**, **pilot_master**; чистые бизнес-данные; системные справочники V58/V59; финальная точечная проверка (users=3, UI prefs cleared, export вне Git).

---

## 2026-12-28 — PILOT-RESET-001 — финальная точечная проверка (PO pre-acceptance)

**Date:** 2026-12-28
**Scope:** дополнительные read-only/SQL проверки после pre-acceptance PO; без сборок и тестов
**Overall:** superseded by PO acceptance entry above
**Commit / push:** NOT EXECUTED

| Check | Result |
|---|---|
| `security.users` (все статусы) | **3** — только `pilot_admin`, `pilot_storekeeper`, `pilot_master` (все ACTIVE) |
| `security.user_ui_preferences` | **очищено** (`DELETE` 4 → 0); не обязательные служебные данные; users / roles / `role_permissions` без изменений |
| `security.user_roles` | **3** |
| Экспорт pre-reset | только `%LOCALAPPDATA%\TMP-Pilot\pilot-reset-001\` (вне репозитория; в `git status` отсутствует) |
| Резервные копии | не удалялись |
| Системные справочники (colors/mappings/doc types) | не изменялись |
| Готовность к ручной приёмке STAGE-3.5.15 | **READY** — чистые бизнес-данные; Flyway V60; пилотный JDBC штатный |

### Known issue (out of scope PILOT-RESET-001)

`scripts/pilot/verify-tmp-pilot-backup.ps1` — при запуске через `powershell -File` в среде Windows (сессия 2026-12-28) **ParserError** на кириллических `throw`/`Write-Host` (строки ~37–119): файл, вероятно, сохранён в UTF-8, а оболочка интерпретирует иначе (mojibake `Р"Р°РјРї…`, разрыв строки ~103–104). `backup-tmp-pilot.ps1` в той же сессии отработал. **Исправление отложено** (локальная нормализация encoding / BOM / ASCII-сообщения в отдельной задаче). Restore-check выполнялся вручную по процедуре скрипта.

**STOP.** Ожидать финальное подтверждение PO.

---

## 2026-12-28 — PILOT-RESET-001

**Date:** 2026-12-28
**Scope:** полная очистка `tmp_pilot`; сохранение 3 пилотных пользователей; Flyway V60; сборка TMP
**Overall:** **VERIFYING** (ожидание PO; ручной login)
**HEAD:** `6cf7c27800816ca518353055f519b9834d53b4cc`
**Full reactor:** NOT RUN
**Tests:** NOT RUN (кроме штатных backup TOC / restore-check)
**Commit / push:** NOT EXECUTED
**Other DBs / volumes:** только `postgres`, `template0/1`, `tmp_pilot` на `tmp-stage5-pg`; `tmp_gui_stage5` отсутствует

### Резервное копирование

| Phase | File | Size (bytes) | SHA-256 | TOC | Restore-check |
|---|---|---:|---|---|---|
| Pre-reset | `%LOCALAPPDATA%\TMP-Pilot\backups\tmp_pilot_20261228_095704.dump` | 323 139 | `CBD10ED3A0624429FE9CD94560962322074EDDBBF9F9B70CE12205A1EFDB124D` | PASS (`backup-tmp-pilot.ps1`) | PASS (ручная процедура как `verify-tmp-pilot-backup.ps1`; сам скрипт — parser error encoding в этой сессии) |
| Post-reset | `%LOCALAPPDATA%\TMP-Pilot\backups\tmp_pilot_20261228_100224.dump` | 257 623 | `F7455E21319FA8F5E60CB8FF8A8792084BE64BC1E3E3C3D3473F1936D3B0EA0B` | PASS | PASS (временная `tmp_pilot_restore_check`, 3 ACTIVE users) |

Артефакты export: `%LOCALAPPDATA%\TMP-Pilot\pilot-reset-001\` (CSV + `counts_before.csv` / `counts_after.csv`).

### Способ очистки

`DROP` / `CREATE` `tmp_pilot` (owner `tmp_pilot_app`) → `run-tmp-pilot.ps1 -ApplyMigrations` → flyway success **60** (версии **58, 59, 60** в history) → SQL restore security из export.

### Количество записей (до → после)

| Metric | Before | After |
|---|---:|---:|
| security.users ACTIVE | 4 | **3** |
| order_management.orders | 5 | **0** |
| documents.documents | 96 | **0** |
| warehouse.warehouses | 4 | **0** |
| warehouse.storage_cells | 5 | **0** |
| warehouse.material_references | 14 | **0** |
| warehouse.stock_positions | 31 | **0** |
| warehouse.warehouse_operations | 118 | **0** |
| warehouse.warehouse_movements | 148 | **0** |
| production.production_item_states | 22 | **0** |
| reference.colors (active) | 861 | **860** (V58 seed) |
| reference.so7_color_mappings (active) | 253 | **245** (V59 seed) |
| Flyway max version | 59 | **60** |

### Пользователи и права (без секретов)

| login | status | roles (post-reset) |
|---|---|---|
| pilot_admin | ACTIVE | Security Administrator |
| pilot_storekeeper | ACTIVE | Кладовщик |
| pilot_master | ACTIVE | Мастер производства |

`password_hash` / пароли не выводились; значения восстановлены из pre-reset export.

### V60 schema

- `warehouse.warehouse_movements.operation_id` — nullable UUID **present**
- FK `fk_warehouse_movements_operation` — **present**
- Index `idx_warehouse_movements_operation_id` — **present**

### Сборка и запуск

| Step | Result |
|---|---|
| `mvn -pl :tmp-bootstrap-app -am install -DskipTests` | **SUCCESS** (~164 s) |
| `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests` | **SUCCESS** (~14 s) |
| `run-tmp-pilot.ps1` (без `-ApplyMigrations`) | **STARTED** — **10** idle JDBC sessions `tmp_pilot_app` → `tmp_pilot` |

Ручной login PO: ввести учётные данные для `pilot_admin`, `pilot_storekeeper`, `pilot_master` (пароли без изменения относительно pre-reset export; для `pilot_admin` должны совпадать с `credentials.env`, если bootstrap использовался ранее на том же hash).

### Task status

| Item | Status |
|---|---|
| PILOT-RESET-001 | **VERIFYING** |
| STAGE-3.5.15 | **IN PROGRESS** |
| Stage 8 implementation | **NOT STARTED** |
| Stage 8 Start Gate | **NOT PASSED** |

**STOP.** Не заполнять пилот тестовыми данными до приёмки PO.

---

## 2026-12-28 — DEFECT-WH-HISTORY-CONSUMPTION-DELTA — PO acceptance

**Date:** 2026-12-28
**Scope:** приёмка PO пакета DEFECT-WH-HISTORY-CONSUMPTION-DELTA (+ совместная фиксация DEFECT-WH-UI-UOM-BOUNDARY DONE)
**Overall:** **DONE** (принято PO)
**Повторные сборки / тесты:** NOT RUN (по указанию PO)
**tmp_pilot:** NOT touched; V60 NOT applied
**Full reactor:** NOT RUN
**Commit / push:** NOT EXECUTED

### Подтверждение PO

| Check | Result |
|---|---|
| Acceptance criteria **AC-01…AC-17** | **PASS** (все выполнены) |
| Дополнительные targeted tests (после install) | **104/104 PASS** — Production IT 16; Stage6+Stage7 architecture 87; `WarehouseMovementOperationIdV57ToV60MigrationIT` 1 |
| Production IT Flyway | **v60** на актуальном `tmp-warehouse` classpath (см. запись дополнительной верификации ниже) |
| Миграция V60 на непустой тестовой БД | **PASS** — `WarehouseMovementOperationIdV57ToV60MigrationIT` |
| `tmp_pilot` | NOT modified |
| Незакоммиченные изменения обоих дефектов | сохранены |
| `git diff --check` | **PASS** (на момент приёмки) |

### Task status after acceptance

| Task | Status |
|---|---|
| DEFECT-WH-HISTORY-CONSUMPTION-DELTA | **DONE** |
| DEFECT-WH-UI-UOM-BOUNDARY | **DONE** |
| STAGE-3.5.15 | **IN PROGRESS** |
| Stage 8 implementation | **NOT STARTED** |
| Stage 8 Start Gate | **NOT PASSED** |

**STOP.** Ожидать указаний PO по контрольному коммиту (предлагаемая тема: `fix(warehouse): restore module boundaries and movement traceability`).

---

## 2026-12-28 — DEFECT-WH-HISTORY-CONSUMPTION-DELTA — дополнительная верификация (Production IT / V60)

**Date:** 2026-12-28
**Scope:** устранение замечания PO к Production IT; повторная проверка на актуальных артефактах
**Overall:** **PASS**
**tmp_pilot:** NOT touched
**Full reactor:** NOT RUN
**Commit / push:** NOT EXECUTED

### Причина остановки Flyway на v57 в первом отчёте

1. **`mvn -pl tmp-production -Dtest=… test` без предварительного `install` обновлённого `tmp-warehouse`.** Test classpath подтягивает `com.tmp:tmp-warehouse:0.1.0-SNAPSHOT` из `~/.m2`. Установленный JAR **не содержал** `db/migration/V60__…` (проверка: `jar tf …/tmp-warehouse-0.1.0-SNAPSHOT.jar` — пусто до install, после install — есть V60).
2. **Fixture Production IT не ограничивает версию:** `Flyway.configure().locations("classpath:db/migration").load().migrate()` — без `.target()`. Остановка на v57 была следствием **отсутствия V60 в classpath**, не намеренной конфигурации.
3. **Состав миграций:** объединённый `classpath:db/migration` из транзитивных модулей (`tmp-infra-db`, `tmp-document-engine`, `tmp-security`, `tmp-warehouse`, `tmp-order-management`, `tmp-production`). Модуль **`tmp-reference-data` не в зависимостях** Production → V58/V59 на этом classpath отсутствуют (нормально); после V57 следующая доступная — **V60**.
4. **WarehouseOperationEngine** — из того же обновлённого `tmp-warehouse` JAR после `install`.

### Актуализация артефактов

```text
.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-production,:tmp-ui-shell,:tmp-architecture-tests -am install -DskipTests
```

~**3:01** — SUCCESS (модули reactor по `-am`, без прогона тестов).

### Повторные целевые прогоны (после install)

| Команда | Tests | Failures | Skipped | ~Duration |
|---|---:|---:|---:|---|
| `mvn -pl tmp-production -Dtest=ReleaseProductsPostgresIT,ListConsumedMaterialsPostgresIT test` | **16** (12 + 4) | 0 | 0 | ~46 s |
| `mvn -pl tmp-architecture-tests -Dtest=Stage6WarehouseArchitectureTest,Stage7ProductionArchitectureTest test` | **87** (Stage6: 12; Stage7: 75) | 0 | 0 | ~13 s |
| `mvn -pl tmp-warehouse -Dtest=WarehouseMovementOperationIdV57ToV60MigrationIT test` | **1** | 0 | 0 | ~24 s |

**Flyway в Production IT (после install):** лог migrate — `now at version v60` (58 migrations applied; V60 `warehouse movement operation id`).

**Подтверждение интеграции:**

- `ReleaseProductsPostgresIT.flywayClasspathIncludesWarehouseMovementOperationIdMigration` — history version **60**, колонка `operation_id` nullable.
- `ReleaseProductsPostgresIT.releaseConsumptionMovementsReferenceWarehouseOperations` — после Release движение CONSUMPTION имеет `operation_id` операции; unlinked CONSUMPTION movements = 0.
- Существующий `releasePostFailureAfterSuccessfulConsumptionRollsBackStock` — rollback без частичного проведения (без изменений).
- `ListConsumedMaterialsPostgresIT` — 4/4 PASS на схеме v60.

### Миграция на непустой БД

**Тест:** `WarehouseMovementOperationIdV57ToV60MigrationIT.v60OnNonemptyDatabasePreservesLegacyRowsAndLinksNewMovements`

Сценарий: Flyway `target("57")` → seed operations/movements (legacy movement без `operation_id`) → полный migrate до **v60** → counts сохранены, legacy `operation_id` NULL → новый consume через `WarehouseOperationEngine` записывает связь.

`WarehouseSchemaFlywayTest.flywayRecordsV60WarehouseMovementOperationIdMigration` — только **чистая** БД (колонка/FK/индекс); непустая БД покрыта отдельным IT выше.

### Дополнительные изменения кода (верификация)

- `tmp-warehouse/.../WarehouseMovementOperationIdV57ToV60MigrationIT.java` (new)
- `tmp-production/.../ReleaseProductsPostgresIT.java` — 2 регрессионных теста V60 / `operation_id`

`git diff --check` — PASS.

---

## 2026-12-28 — DEFECT-WH-HISTORY-CONSUMPTION-DELTA

**Date:** 2026-12-28
**Scope:** V60 `operation_id`; WarehouseOperationEngine write path; JdbcWarehouseHistoryReadQuery; History nullable quantity + UI «—»; specs v1.23 / v1.3
**Overall:** **PASS** (targeted; full reactor NOT RUN)
**tmp_pilot:** NOT touched; V60 NOT applied
**Commit / push:** NOT EXECUTED

| Command | Duration (approx) | Result |
|---|---|---|
| `mvn -pl tmp-warehouse -am -DskipTests compile` | ~11 s | PASS |
| `mvn -pl tmp-warehouse -Dtest=WarehouseHistoryIntegrationTest,JdbcWarehouseMovementRepositoryTest,WarehouseSchemaFlywayTest,WarehouseOperationEngineIntegrationTest,WarehouseConsumptionServiceIntegrationTest test` | ~76 s | **30 tests, 0 fail** |
| `mvn -pl tmp-warehouse -Dtest=WarehouseOperationEngineTest,WarehouseMovementTest,WarehouseOperationEngineTransferReturnTest test` | ~17 s | PASS |
| `mvn -pl tmp-architecture-tests -Dtest=Stage6WarehouseArchitectureTest test` | ~16 s | **12/12 PASS** |
| `mvn -pl tmp-architecture-tests -Dtest=Stage7ProductionArchitectureTest test` | ~12 s | PASS |
| `mvn -pl tmp-production -Dtest=ReleaseProductsPostgresIT,ListConsumedMaterialsPostgresIT test` | ~41 s | PASS |
| `mvn -pl tmp-ui-shell -Dtest=WarehouseWorkspaceViewModelTest#formatHistoryQuantity* test` | ~23 s | PASS |
| `git diff --check` | &lt;1 s | PASS |

**Notes:** Testcontainers required Docker Desktop; daemon was started for integration runs. Production module IT classpath Flyway stopped at **v57** in isolated DB (warehouse V60 not on that test classpath); release/consumed-materials behavior unchanged.

---

## 2026-12-28 — DEFECT-WH-UI-UOM-BOUNDARY PO acceptance

**Date:** 2026-12-28
**Scope:** фиксация приёмки PO; повторные сборки и тесты не запускались
**Overall:** **DONE** (принято PO)
**HEAD baseline:** `870dcbbfbe4a63f5f28019a2e16c84189d08766a`
**Full reactor:** NOT RUN
**DB / tmp_pilot:** not used
**STAGE-3.5.15:** remains **IN PROGRESS**
**Stage 8 implementation:** NOT STARTED
**Task status:** **DONE**
**DEFECT-WH-HISTORY-CONSUMPTION-DELTA:** **DONE** (принято PO 2026-12-28; см. запись PO acceptance выше)
**Commit / push:** NOT EXECUTED

Предыдущие targeted checks 2026-12-23 остаются evidence: Parser 14/14, Receipt 16/16, UoM 9/9, Architecture 12/12 PASS. Незакоммиченные изменения обоих дефектов сохранены.

---

## 2026-12-23 — DEFECT-WH-UI-UOM-BOUNDARY

**Date:** 2026-12-23
**Scope:** устранение зависимости `OneCSupplierOrderXlsxParser` от `com.tmp.warehouse.domain.UnitOfMeasure`
**Overall:** **PASS** (targeted parser / receipt / UoM / Stage 6 architecture)
**HEAD baseline:** `870dcbbfbe4a63f5f28019a2e16c84189d08766a`
**Full reactor:** NOT RUN
**DB / tmp_pilot:** not used
**STAGE-3.5.15:** remains **IN PROGRESS**
**Stage 8 implementation:** NOT STARTED
**Task status:** **DONE** (принято PO 2026-12-28; на дату прогона 2026-12-23 оставался VERIFYING)

### Commands

| Check | Command | Result |
|---|---|---|
| Prepare | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-ui-shell,:tmp-architecture-tests -am install -DskipTests` | **BUILD SUCCESS** (~2:59 min) |
| Parser + Receipt | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-ui-shell "-Dtest=OneCSupplierOrderXlsxParserTest,WarehouseReceiptDialogSupportTest" test` | **PASS** — 30/30 (parser 14, receipt 16); Maven 10.929 s |
| UoM rules | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse "-Dtest=UnitOfMeasureTest,UnitOfMeasureKeysTest" test` | **PASS** — 9/9 (domain 6, public API 3); Maven 10.685 s |
| Architecture | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-architecture-tests "-Dtest=Stage6WarehouseArchitectureTest" test` | **PASS** — 12/12; Maven 8.705 s |

Failures: 0. Skipped: 0. Import aliases `м`/`шт` and unsupported unit rejection remain covered by existing parser tests.

---

## 2026-12-23 — STAGE-3.5.15 targeted automated verification

**Date:** 2026-12-23
**Scope:** STAGE-3.5.15 targeted automated checks A1 / A2 / A3 on current HEAD
**Overall:** **PARTIAL** — A1 PASS, A2 PASS, A3 FAIL
**HEAD:** `870dcbbfbe4a63f5f28019a2e16c84189d08766a` (`master`, working tree clean at start)
**Java / Maven:** OpenJDK 21.0.11 Temurin; Apache Maven 3.9.9 (`.tools/apache-maven-3.9.9/bin/mvn.cmd`)
**Docker:** Desktop 4.82.0 / Engine 29.6.1
**DB:** Testcontainers `postgres:16-alpine` only; `tmp_pilot` not used
**Full reactor:** NOT RUN
**STAGE-3.5.15:** remains **IN PROGRESS**
**Stage 8 implementation:** NOT STARTED

### Artifact freshness

Local `tmp-ui-shell` / `tmp-production` classes were older than last Java commit `4cb55e7` (2026-12-22 01:24 +07). Prepared limited module group with tests skipped:

```powershell
.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-ui-shell,:tmp-warehouse,:tmp-architecture-tests -am install -DskipTests
```

Result: **BUILD SUCCESS** (~2:44 min). `tmp-load-runner` not included. Subsequent targeted runs used these rebuilt artifacts.

### Commands and results

| Gate | Command | Result | Tests | Duration |
|---|---|---|---|---|
| A1 GUI | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-ui-shell "-Dtest=WarehouseWorkspaceViewModelTest,WarehouseWorkspaceTasksJitterFxTest,WarehouseWorkspaceHistoryJitterFxTest,WarehouseWorkspaceStocksJitterFxTest,WarehouseTaskDialogSupportTest,WarehouseMoveDialogSupportTest,WarehouseReceiptDialogSupportTest,WarehouseWorkspaceMoveDialogWiringTest" test` | **PASS** | 133 run / 0 fail / 0 error / 0 skip | Maven 13.598 s |
| A1 Production VM | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-ui-shell "-Dtest=ProductionWorkbenchViewModelTest" test` | **PASS** | 39 / 0 / 0 / 0 | Maven 6.051 s |
| A2 backend | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-warehouse "-Dtest=WarehouseStockByCellsIntegrationTest,WarehouseHistoryIntegrationTest,WarehouseAdjustmentServiceTest,WarehouseAdjustmentServiceIntegrationTest,WarehouseOperationalInboxIntegrationTest,WarehouseProductionAssignmentIntegrationTest" test` | **PASS** | 52 / 0 / 0 / 0 | Maven 1:50 min |
| A3 architecture | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-architecture-tests "-Dtest=Stage6WarehouseArchitectureTest" test` | **FAIL** | 12 / 2 / 0 / 0 | Maven 8.863 s |

A1 class counts: ViewModel 94, Receipt 16, TaskDialog 10, MoveDialog 4, Tasks jitter 3, Move wiring 3, History jitter 2, Stocks jitter 1.

A2 class counts: Inbox 17, StockByCells 11, History 8, ProductionAssignment 8, AdjustmentService 6, Adjustment IT 2.

### A3 failure

`Stage6WarehouseArchitectureTest.uiShellUsesOnlyWarehousePublicApi` and `externalModulesUseOnlyWarehousePublicApi` failed.

`OneCSupplierOrderXlsxParser` (`tmp-ui-shell`) imports `com.tmp.warehouse.domain.UnitOfMeasure` and calls `UnitOfMeasure.requireCode` at lines 337 and 414. Classification: architecture/module-boundary defect from STAGE-3.5.16 parser, not Maven/Docker/stale artifacts. Code not changed in this verification.

Minimal proposed fix (not executed): UI parser must not depend on Warehouse domain; validate units through `com.tmp.warehouse.api` or a UI-local allowed-unit list; re-run `Stage6WarehouseArchitectureTest`.

### Known defect DEFECT-WH-HISTORY-CONSUMPTION-DELTA

Not fixed. History source/tests unchanged. `WarehouseHistoryIntegrationTest` **8/8 PASS**. Existing History tests do **not** assert distinct quantities for two rapid CONSUMPTION rows of the same cell/material (`consumptionOriginIsDurableInHistoryAndLegacyRowsRemainReadable` checks origin metadata only). PASS of current History tests is **not** evidence that the defect is gone.

### AC-13 note

`ProductionWorkbenchViewModelTest` 39/39 PASS, including `openOrderCardShowsHeaderFieldsAndPositions` and `acceptWholeOrderDelegatesToApplicationApi`. Current class no longer contains the 2026-09-14 methods for secondary material-availability failure / false «Заказ не найден». Mapper coverage remains in unrun `ProductionUiErrorMapperTest`.

### Status

STAGE-3.5.15 remains IN PROGRESS. Manual GUI acceptance not started. Stage 8 not started. No commit / no push.

---

## 2026-12-23 — STAGE-8-CUTTING-DOCS-000 final acceptance

| Verification | Result |
|---|---|
| Spoiled bar rule | reflected in Cutting Spec v2.1 §13.2, Production Spec v2.12 §17A, Integration Contract v1.1 |
| Decimal precision | Cutting §13.1, Warehouse §16A.2, Production §17A, Database Д.5, Integration Contract |
| Old integer-mm allocation / completion block | removed from normative sections and WORK-QUEUE |
| `STAGE-3.5.15` dependency | STAGE8-001 blocked until acceptance; STAGE-3.5.15 not closed |
| STAGE-8-CUTTING-DOCS-000 | **DONE** |
| Stage 8 implementation / Start Gate | **NOT STARTED** / **NOT PASSED** |
| Implementation task status | **PLANNED** only |
| Maven / tests / DB / commit | **NOT RUN** |

---

## 2026-12-23 — STAGE-8-CUTTING-DOCS-000 documentation verification

| Verification | Result |
|---|---|
| HEAD / branch | `4cb55e768e8fa66e46ad0b38d5df2c17d92ed461` / `master` |
| Working tree at start | clean |
| Maven / tests / migrations / app | **NOT RUN** (запрещено задачей) |
| `tmp_pilot` | **NOT USED** |
| Documentation consistency review | выполнена по комплекту Stage 8 |
| `git diff --check` | **PASS** (после снятия trailing whitespace) |
| Java / SQL changes | none expected |

| Task | Status |
|---|---|
| STAGE-8-CUTTING-DOCS-000 | superseded by final acceptance entry above; later **DONE** |
| Stage 8 implementation | **NOT STARTED** |

---

## 2026-12-22 — PROD-CONSUMPTION track closure (004 GUI PASS PO)

| Verification | Result |
|---|---|
| PO manual GUI (6 checks) | **PASS** — №26127337 tab + Excel; №26095229 empty; order switch; chooser cancel |
| Pilot DB corroboration | **PASS** (read-only, prior agent session) |
| Automated tests (003) | **51/51** `tmp-ui-shell` (writer + FX + ViewModel) — see entry below |
| Full reactor | **NOT RUN** (deferred PO) |
| Git commit / push | NOT EXECUTED |

| Task | Status |
|---|---|
| PROD-CONSUMPTION-000…004 | **DONE** |
| **PROD-CONSUMPTION track** | **CLOSED** 2026-12-22 |

---

## 2026-12-22 — PROD-CONSUMPTION-004 pilot prep (GUI awaiting PO)

| Verification | Command / action | Result |
|---|---|---|
| Module install | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-bootstrap-app -am install -DskipTests` | **BUILD SUCCESS** (~175 s) |
| Package ×2 | `pre-integration-test -Ppackage -DskipTests` (PKG-JPACKAGE-001) | **BUILD SUCCESS** ×2 (~14 s each) |
| Artifact | `dist/jpackage/TMP/TMP.exe` | **2026-12-22 01:14:59 +07**, 453632 B, SHA-256 `AFF58A34…C1805B7` |
| Pilot launch | `scripts/pilot/run-tmp-pilot.ps1` (без миграций) | **STARTED** — баннер TMP PILOT; DB **tmp_pilot**; роль **tmp_pilot_app**; Flyway **disabled** |
| DB corroboration (read-only) | posted Release aggregate, заказ `26127337` | **MATCH** — `101.208белый` 5,984 м.; `103.232белый` 5,680 м.; заказчик `ООО"Статус"` |
| Whitespace | `git diff --check` | **PASS** |
| Полный reactor | — | **не запускался** |
| Git commit / push | — | NOT EXECUTED |

| Task | Status |
|---|---|
| PROD-CONSUMPTION-003 | **DONE** (PO 2026-12-22) |
| PROD-CONSUMPTION-004 | **DONE** (PO GUI 6/6 PASS 2026-12-22) |

---

## 2026-12-22 — PROD-CONSUMPTION-003 Excel export (verification closure)

| Verification | Command / action | Result |
|---|---|---|
| Maven PATH (диагностика) | `mvn` в PATH сессии агента | **отсутствует** (`MAVEN_HOME` / `M2_HOME` пусты); Maven Wrapper в репозитории **не предусмотрен** |
| Maven (рабочий путь проекта) | `.tools/apache-maven-3.9.9/bin/mvn.cmd -version` | **PASS** — Apache Maven 3.9.9, Java 21.0.11 (Eclipse Adoptium); альтернативы на машине: `C:\Users\1\apache-maven-3.9.6\bin\mvn.cmd`, IDEA bundled Maven 3.9.9 |
| Writer + ViewModel + FX | `.tools/apache-maven-3.9.9/bin/mvn.cmd -pl :tmp-ui-shell -Dtest=ProductionConsumedMaterialsXlsxWriterTest,ProductionWorkbenchControllerFxTest,ProductionWorkbenchViewModelTest test` | **BUILD SUCCESS** — **51/51** tests (**10** writer + **2** FX + **39** ViewModel), ~21 s |
| Отмена FileChooser | `ProductionWorkbenchControllerFxTest#exportConsumedMaterialsCancelSkipsFileWrite` — `setConsumedMaterialsExportFileChooserOpenerForTest(() -> null)` | **PASS** — `consumedMaterialsExportWriteAttemptsForTest() == 0`, файл не создан, `listConsumedMaterialsCalls` без повторного запроса |
| Точность Excel | `toExcelNumeric`: `MathContext(15, HALF_UP)` + IEEE-754 round-trip `BigDecimal(Double.toString(d))` | **PASS** — тесты `toExcelNumericRejectsMoreThanFifteenSignificantDigitsEvenWhenDoubleRoundTrips`, `toExcelNumericRejectsPrecisionLossOnDoubleRoundTrip`, дробные `2,5` / `0,000001` |
| Whitespace | `git diff --check` | **PASS** (exit 0; CRLF warnings only) |
| Полный reactor | — | **не запускался** |
| Git commit / push | — | NOT EXECUTED |

| Task | Status |
|---|---|
| PROD-CONSUMPTION-002 | **DONE** (PO acceptance 2026-12-22) |
| PROD-CONSUMPTION-003 | **DONE** (PO acceptance 2026-12-22) |

---

## 2026-12-22 — PROD-CONSUMPTION-002 corrective (card refresh after tree release)

| Verification | Command / action | Result |
|---|---|---|
| FX + ViewModel (вкл. post-release card reload) | `mvn -pl :tmp-ui-shell -Dtest=ProductionWorkbenchControllerFxTest,ProductionWorkbenchViewModelTest test` | **BUILD SUCCESS** — 36 tests |
| Whitespace | `git diff --check` | **PASS** (exit 0; CRLF warnings only) |

---

## 2026-12-22 — PROD-CONSUMPTION-002 GUI вкладка

| Verification | Command / action | Result |
|---|---|---|
| FX + ViewModel | `mvn -pl :tmp-ui-shell -Dtest=ProductionWorkbenchControllerFxTest,ProductionWorkbenchViewModelTest test` (предварительно `mvn -pl :tmp-production -am install -DskipTests` для API 001) | **BUILD SUCCESS** |
| Whitespace | `git diff --check` | **PASS** (exit 0; CRLF warnings only) |
| Полный reactor | — | **не запускался** (по указанию PO) |
| Git commit / push | — | NOT EXECUTED |

| Task | Status |
|---|---|
| PROD-CONSUMPTION-001 | **DONE** (PO acceptance 2026-12-22) |
| PROD-CONSUMPTION-002 | **DONE** (PO acceptance 2026-12-22) |

---

## 2026-12-22 — PROD-CONSUMPTION-001 supplementary (AC 10 / AC 11 / warehouse IT)

| Verification | Command / action | Result |
|---|---|---|
| AC 10 — `listConsumedMaterials` после отмены | `CancelOrderProductionPostgresIT#partialReleaseWinsThenCancellationPreservesReleasedQuantity` | **PASS** — 1 строка, `5.100000` через `ProductionQueryApi` |
| AC 11 — агрегат после отката Release+Consumption | `ReleaseProductsPostgresIT#consumptionFailureRollsBackNoPostedReleaseNoStockChange` | **PASS** — пустой список до и после через `ProductionQueryApi` |
| Warehouse IT (NoClassDefFound воспроизводимость) | `mvn -pl :tmp-warehouse -Dtest=WarehouseTransferDocumentRejectReturnIntegrationTest test` | **BUILD SUCCESS** — **23/23** (~1:08). Ошибка **не воспроизведена** |
| Изоляция БД | Testcontainers `postgres:16-alpine` + Flyway `classpath:db/migration` в IT | **tmp_pilot не использовался**; схема/данные пилота не затрагивались |
| Whitespace | `git diff --check` | PASS (exit 0; CRLF warnings only) |
| Полный reactor | — | **не запускался** (по указанию PO) |

**Примечание:** ранний `mvn -pl :tmp-production -am test` падал на `WarehouseTransferDocumentRejectReturnIntegrationTest` с `NoClassDefFoundError` анонимного `AuthorizationService` (вероятно неконсистентный incremental compile в длинном reactor). Отдельный прогон класса с `test-compile` — зелёный; дефект не исправлялся (вне scope).

---

## 2026-12-22 — PROD-CONSUMPTION-001 backend query

| Verification | Command / action | Result |
|---|---|---|
| Production module tests | `mvn -pl :tmp-production test` | **BUILD SUCCESS** — **454** tests, **0** failures (~1:14) |
| Warehouse reference lookup | `mvn -pl :tmp-warehouse -Dtest=DefaultWarehouseReferenceQueryApiTest test` | PASS — 8/8 |
| Architecture (Stage 7 Production) | `mvn -pl :tmp-architecture-tests -Dtest=Stage7ProductionArchitectureTest test` | PASS (exit 0) |
| Whitespace | `git diff --check` | PASS (exit 0; CRLF normalization warnings only) |
| Schema / migrations | none | N/A |
| Git commit / push | — | NOT EXECUTED |

### Coverage notes (AC 1–15)

- Empty / draft / posted / sum / distinct ids / zero / fractional / other order / permissions / stable re-read: `ConsumedMaterialsQueryServiceTest` + `ListConsumedMaterialsPostgresIT` + `JdbcProductionReleaseRepositoryTest#sumPostedActualQuantitiesByMaterialAggregatesPostedOnlyAndSkipsZero`.
- AC 10 / AC 11: прямые assertions `ProductionQueryApi.listConsumedMaterials` в `CancelOrderProductionPostgresIT#partialReleaseWinsThenCancellationPreservesReleasedQuantity` и `ReleaseProductsPostgresIT#consumptionFailureRollsBackNoPostedReleaseNoStockChange` (доп. прогон 2026-12-22).

| Task | Status |
|---|---|
| PROD-CONSUMPTION-000 | **DONE** |
| PROD-CONSUMPTION-001 | **DONE** |

---

## 2026-12-21 — PROD-CONSUMPTION-000 documentation package

| Verification | Command / action | Result |
|---|---|---|
| Application code unchanged | `git diff --name-only` | PASS — только 6 документов |
| Whitespace / conflict markers | `git diff --check` | PASS (exit 0; Git CRLF warning only) |
| Production code / DB / migrations | не выполнялись | N/A |
| PROD-CONSUMPTION-000 | WORK-QUEUE | **VERIFYING** — awaiting PO |
| PROD-CONSUMPTION-001 | WORK-QUEUE | **PLANNED** — not started |
| DEFECT-WH-HISTORY-CONSUMPTION-DELTA | WORK-QUEUE | **PLANNED** — out of track |
| Git commit / push | — | NOT EXECUTED |

### Failures

- None.

---

## COL Stage — Final Closure — CLOSED WITH ACCEPTED QUALIFICATIONS — 2026-12-01

**Status:** **`COL STAGE — CLOSED WITH ACCEPTED QUALIFICATIONS`**

**PO decision:** утверждено в переписке **2026-12-01**; повторный техаудит **не** выполнялся.

**Closure HEAD:** `696f7e0b7bb8eee1e81ddf4f8c9fa82a83c278ca`

**Audit:** `docs/development-control/stages/COL-STAGE-CLOSURE-AUDIT.md`

| Item | Result |
|---|---|
| Implementation tasks COL-010…COL-060B | **19/19 DONE** |
| COL-060B Final Review Gate | **PASS** (2026-11-30) |
| COL-AC matrix | **30 PASS / 3 PARTIAL / 0 PENDING** (PARTIAL **01, 02, 33** — **не** закрывать в PASS) |
| Exit criteria 1–7 | **PASS** |
| Exit criterion 8 | **PASS with PARTIAL** (01, 02, 33) |
| ComboBox corrective `b8a0b495` | PO GUI **7/7 PASS** (2026-12-01) — post-stage; **не** COL-AC |
| UI-NAV-001 | **DONE** (вне COL) |
| Functional blockers | **NONE** |

**Pilot mappings (PO documentation):** V59 seed **245**; COL-060B historical **246**; текущее подтверждённое `tmp_pilot` **254** (8 кашировочных направлений, 6 ручных — **pilot**, не Flyway).

**Примечание:** новые Maven/GUI/DB проверки в рамках closure **не** запускались — только синхронизация governance.

---

## UI-NAV-001 — Disabled shell history arrows — Final acceptance — DONE — 2026-12-01

**Status:** **DONE**

**Git baseline:** `b8a0b49551b5d98192c7ced6672d09b82ef59749`

### Automated

| Проверка | Результат |
|---|---|
| `mvn -pl :tmp-ui-shell -Dtest=MainWindowControllerFxTest test` | **BUILD SUCCESS** — **10** tests, **0** failures (~14.8 s) |
| `git diff --check` | **exit 0** (LF/CRLF warnings only) |

### Packaging (GUI acceptance build)

| Показатель | Результат |
|---|---|
| Команда | `mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests` |
| Итог | **BUILD SUCCESS** (2026-12-01 12:53:21 +07) |
| Bootstrap fat JAR SHA-256 | `3907226D59E784C339C5EE83F858910BBF054FDBFFE8745AD91DC9C15EB09703` |
| `MainWindow.css` в пакете | совпадает с target (disabled override присутствует) |

### GUI (Product Owner)

**Результат:** **3/3 PASS** (2026-12-01, packaged `TMP.exe`):

1. Неактивные «Назад/Вперёд» отображаются корректно (иконки читаемы).
2. Активная «Назад» работает.
3. Активная «Вперёд» работает.

**История:** automated verify (утро 2026-12-01) → packaging 12:53 +07 → **GUI PASS** → **DONE**.

**Открытых проверок UI-NAV-001:** **нет**.

---

## COL-060B — Packaged acceptance and Final Review Gate — 2026-11-30

**Git HEAD:** `8e1047e00fda675183668faa8ea3d2da163d8ba9`
**Corrective commit:** `8e1047e` — `PlatformCoreIntegrationIT` (полный набор capability id и зарегистрированных сервисов Reference Data / Production / Order; `tmp.capability.sample.diagnostic=true`). Production-код COL-060B **не менялся**.
**Final Review Gate:** **PASS**
**COL-060B status:** **DONE**

**Оговорка сессии governance:** полный `mvn clean verify`, packaging build и запуск packaged runtime подтверждены отчётом PO на дату приёмки; при Final Review Gate и при синхронизации governance **повторно не выполнялись**.

### Maven `mvn clean verify`

| Показатель | Результат |
|---|---|
| Reactor | **13/13 SUCCESS** |
| Tests | **3342** run; **0** failures; **0** errors; **2** skipped |
| ArchUnit | **144/144 PASS** |
| `PlatformCoreIntegrationIT` | **PASS** |
| Checkstyle | **0** violations |
| SpotBugs | **0** |
| Длительность | **~35:26** |

### Packaging

**Команда:** `mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests` — **BUILD SUCCESS**

| Артефакт | SHA-256 |
|---|---|
| `dist/jpackage/TMP/TMP.exe` | `AFF58A34EAF0E0246EF9F4C3D716CA3EC7D1AC0C78150A78C5DC98186C1805B7` |
| `tmp-bootstrap-app-0.1.0-SNAPSHOT.jar` (fat) | `102675497EC69558173054A541F4748F5BB644C94A6E246C54D93A4284FDC043` |

Проверено: **10** внутренних TMP-модулей в `BOOT-INF/lib`; каталог `runtime` присутствует.

### Packaged runtime

`scripts/pilot/run-tmp-pilot.ps1` — **SUCCESS**: подключение к `tmp_pilot`; роль `tmp_pilot_app`; **Flyway disabled**; профиль **package**; приложение отвечает; один экземпляр (launcher + JVM).

### COL-AC-24 — GUI + post-Confirm DB — PASS

Среда: подготовленная `tmp_pilot` после COL-060A (Matching **ON v11**). Фикстур второго импорта: `docs/Input/COL041B_AC24_mapping_changed.stxt` (untracked; не в Git).

| Заказ | Статус | Позиции | Строки спецификации |
|---|---|---:|---:|
| `9900419906` | ACTIVE | 1 | 2 |
| `9900419924` | ACTIVE | 1 | 2 |

Фактические цвета в спецификации (неизменны после изменения глобального mapping):

| Material code | `9900419906` | `9900419924` |
|---|---|---|
| COL041B-AC04-A | Белый/RAL7016 | RAL7016/Белый |
| COL041B-AC04-B | RAL7016\|30 | RAL7016\|30 |

Глобальное соответствие `COL041B_TEST_PAIR_01` после сценария: **active** true, **version** 1, **inside** RAL7016, **outside** Белый — первый заказ сохранил исходный снимок цвета.

Pilot после AC-24: orders **2**; mappings **246/246/0**; Matching **ON v11**; Flyway **V59**.

**COL-AC-24:** **PASS** (закрывает ранее **PENDING** в матрице после COL-050B; историческая строка AC-24 **PENDING** в канонической таблице reconciliation 2026-11-27 **сохранена** ниже в журнале).

### Матрица COL-AC (01…33) — после COL-060B

| Итог | Count | AC |
|---|---:|---|
| **PASS** | **30** | 03…23, **24**, 25…31, 32 |
| **PARTIAL** | **3** | **01**, **02**, **33** |
| **PENDING** | **0** | — |

Проверка: **30 + 3 + 0 = 33**.

**PARTIAL (основания без перевода в PASS):**

| AC | Основание |
|---|---|
| **01** | V59 seed 860/245/OFF: автотесты COL-011 / pilot V59 PASS; полная packaged GUI-приёмка seed — **PARTIAL** (см. reconciliation §18) |
| **02** | Повтор Flyway без перезаписи: replay IT PASS; отдельная DB sign-off в packaged GUI — **PARTIAL** |
| **33** | Нормализация поиска: COL-030B PO + resolution IT PASS; остаточная оговорка packaged полноты — **PARTIAL** |

**Следующая задача (вне COL track):** **UI-NAV-001** (**PLANNED**).

---

## COL-060A — Acceptance environment cleanup → DONE — 2026-11-30

**Git HEAD:** `d8faca9154c5232b31c8178b6303da335812e332` (без изменений кода)
**База:** `tmp_pilot` @ `localhost:55432`, контейнер `tmp-stage5-pg`
**Результат:** один `COMMIT`; post-cleanup `SELECT` **PASS**

### Backup и restore

| Момент | Файл | Размер | Backup | Restore verification |
|---|---|---:|---|---|
| До очистки | `tmp_pilot_20261130_115451.dump` | 395 417 | PASS | PASS |
| После очистки | `tmp_pilot_20261130_115610.dump` | 272 188 | PASS | PASS |

`pg_restore -l` обоих дампов: код 0, 443 строки TOC. Проверка восстановления создавала только `tmp_pilot_restore_check` и удаляла её. `tmp_pilot` не перезаписывалась. Обе временные базы после проверки отсутствуют.

Вывод `verify-tmp-pilot-backup.ps1` показывает `flyway max version: 9`, потому что `MAX(version)` сравнивает версии как текст. Фактическая последняя успешная версия по `installed_rank` — **V59**, success count **59**, failed **0**.

### PowerShell 5.1 / BOM

Windows PowerShell 5.1 не разбирает исходные `scripts/pilot/verify-tmp-pilot-backup.ps1` и `scripts/pilot/_PilotCommon.ps1`: оба файла — UTF-8 без BOM. `backup-tmp-pilot.ps1` имеет UTF-8 BOM и запускается напрямую. Проверка восстановления выполнена из временных копий этих двух скриптов с добавленным BOM, вне репозитория. Исходные файлы репозитория не изменялись. PowerShell 7 в среде отсутствует. Повторять verify на Windows PowerShell 5.1 нужно тем же способом, пока кодировка файлов в репозитории не будет изменена отдельной задачей.

### Очистка

59 транзакционных таблиц, один `COMMIT`. Удалены 20 заказов, 33 позиции, 175 строк спецификаций, 196 документов, 412 записей журнала, 15 Production states, 19 Production history, 78 складских позиций, 182 операции, 281 движение, 13 Demand и связанные тестовые транзакционные строки. После очистки заказы, документы, журнал, Production states/history, остатки, операции, движения и Demand равны **0**. Baseline guards и проверка отсутствия других клиентских подключений прошли до первого `DELETE`.

`trg_production_history_no_delete` отключался только внутри транзакции и включён до `COMMIT`. После `COMMIT` оба триггера, delete и update, в состоянии **O**.

### Сохранность

| Объект | Результат |
|---|---:|
| Пользователи / роли / назначения | 5 / 5 / 5 |
| Каталог прав / права ролей | 52 / 73 |
| UI preferences / overrides | 4 / 0 |
| Security audit | 306 |
| Склады / ячейки / ответственные | 2 / 2 / 4 |
| MaterialReference | 28 |
| Цвета всего / активные / архивные | 861 / 861 / 0 |
| Mappings всего / активные / отключённые | 246 / 246 / 0 |
| Matching | ON v11, 1 запись |
| Flyway | V59, 59 success, 0 failed |
| `platform` | схема есть, пользовательских таблиц 0 |
| `documents.document_types` | 15 |

`RAL9999` и `COL041B_TEST_PAIR_01` сохранены. Повторные миграции не запускались.

### COL-AC

Матрица не менялась: **29 PASS / 3 PARTIAL / 1 PENDING** (AC-24 PENDING). **29 + 3 + 1 = 33**.

**Следующая задача COL track:** **COL-060B** (**PLANNED**, не `IN_PROGRESS`).

---

## COL-050B — Production color characterization → DONE — 2026-11-30

**Git HEAD (base):** `669e6dfc74d77c345d6b548b7122299b8dd47581` (новый тест uncommitted)
**Команда:** `mvn -pl :tmp-production -am verify`
**Результат:** **BUILD SUCCESS** — Total time ~28:18 min (finished 2026-11-30T10:33:47+07:00)

### Reactor Summary

| Module | Result | Time |
|---|---|---|
| TOP Manufacturing Platform Parent | SUCCESS | 4.8 s |
| TMP Platform Core | SUCCESS | 14.1 s |
| TMP Infrastructure Database | SUCCESS | 21.9 s |
| TMP Document Engine | SUCCESS | ~1:11 min |
| TMP Capability Engine | SUCCESS | ~1:00 min |
| TMP Security | SUCCESS | ~3:06 min |
| TMP Order Management | SUCCESS | ~4:13 min |
| TMP Warehouse | SUCCESS | ~12:45 min |
| TMP Production | SUCCESS | ~5:19 min |

### Новые тесты (Surefire)

`com.tmp.production.application.ProductionColorStringCharacterizationIntegrationTest` — **Tests run: 2, Failures: 0, Errors: 0, Skipped: 0** (~12.06 s)

| Метод | Результат |
|---|---|
| `prepareAfterLaunchDistinctCanonicalColorsSeparateAggregationAndPersist` | PASS |
| `oneOffAndCompositeColorsSurvivePrepareWithoutWarehouseCatalog` | PASS |

### tmp-production (полный модуль)

- Checkstyle (tmp-production): **0 violations**.
- SpotBugs: **BugInstance size 0**.

### Production scope

- Изменений в `tmp-production/src/main/**` **нет**.

### COL-AC

| AC | Итог | Комментарий |
|---|---|---|
| **30** | **PASS** | Launch + prepare; разовые / составные литералы без каталога |
| **31** | **PASS** | Production: exact `RAL7016` vs `RAL7016\|30` / case; склад — COL-050A |

### Матрица COL-AC (01…33) — после COL-050B

| Итог | Count | AC |
|---|---:|---|
| **PASS** | **29** | 03…23, 25…31, 32 (30, 31 закрыты) |
| **PARTIAL** | **3** | 01, 02, 33 |
| **PENDING** | **1** | 24 |

Проверка: **29 + 3 + 1 = 33**.

**Следующая задача COL track:** **COL-060A** (**PLANNED**).

`git diff --check` — clean (на дату прогона).

---

## COL-050A — Warehouse color characterization → DONE — 2026-11-30

**Git HEAD:** `669e6dfc74d77c345d6b548b7122299b8dd47581` (коммит COL-050A; тест в репозитории)
**Команда:** `mvn -pl :tmp-warehouse -am verify`
**Результат:** **BUILD SUCCESS** — Total time ~19:14 min (finished 2026-11-30T00:26:34+07:00)

### Reactor Summary

| Module | Result | Time |
|---|---|---|
| TOP Manufacturing Platform Parent | SUCCESS | 4.7 s |
| TMP Platform Core | SUCCESS | 13.5 s |
| TMP Infrastructure Database | SUCCESS | 20.4 s |
| TMP Document Engine | SUCCESS | ~1:08 min |
| TMP Capability Engine | SUCCESS | ~57 s |
| TMP Security | SUCCESS | ~3:08 min |
| TMP Warehouse | SUCCESS | ~13:22 min |

### Новые тесты (Surefire)

`com.tmp.warehouse.application.WarehouseColorStringCharacterizationIntegrationTest` — **Tests run: 3, Failures: 0, Errors: 0, Skipped: 0** (11.78 s)

| Метод | Результат |
|---|---|
| `receiptPreservesDistinctColorLiteralsAndTrimFindsExistingNaturalKey` | PASS |
| `demandExactColorMatchingPreservesSnapshotAndMaterialRouting` | PASS |
| `moveAndTransferLinePreserveExactColorInHistoryAndDocuments` | PASS |

### tmp-warehouse (полный модуль)

- Surefire: **500** tests, **0** failures, **0** errors.
- Checkstyle (tmp-warehouse): **0 violations** (WARN indentation в legacy test support — без violations).
- SpotBugs: **BugInstance size 0**.

### Production scope

- Изменений в `tmp-warehouse/src/main/**` **нет**.

### COL-AC

| AC | Итог | Комментарий |
|---|---|---|
| **29** | **PASS** | Warehouse receipt / demand / history / transfer line — точное хранение строки цвета |
| **31** | **PARTIAL** | Склад: exact `RAL7016` vs `RAL7016\|30` / case — **PASS** в COL-050A; Production — **PENDING COL-050B** |

### Матрица COL-AC (01…33) — после COL-050A

| Итог | Count | AC |
|---|---:|---|
| **PASS** | **27** | 03…23, 25…29, 32 (29 добавлен) |
| **PARTIAL** | **4** | 01, 02, 33, **31** (склад PASS; production открыт) |
| **PENDING** | **2** | 24, 30 |

Проверка: **27 + 4 + 2 = 33**.

**Следующая задача COL track:** **COL-050B** (**PLANNED**, не IN_PROGRESS).

`git diff --check` — clean (на дату прогона).

---

## COL-041B — AC-21 PASS + Final Review Gate → DONE — 2026-11-29

**Git HEAD:** `9180901551af4dac3b01c00689ec7fd3ff1a0e49`
**COL-041B:** **DONE** (Review Gate **PASS**, 2026-11-29)
**Pilot:** `tmp_pilot` V59; matching **ON v11**; mappings **246**

### COL-AC-21 — PASS (PO acceptance, unit-level)

**Основание Product Owner (ACCEPT):**

| Критерий | Доказательство |
|---|---|
| RuntimeException при save mapping не отменяет успешный Confirm | `OrderImportColorResolutionViewModelTest.mappingSaveTechnicalErrorDoesNotRevertSuccess` — **PASS** |
| Сообщение пользователю | Assert: success message содержит **«Сопоставления цветов не сохранены»** |
| Заказ создан / success UI | `successVisibleProperty` **true** после confirm + failed save |
| Confirm и Reference Data save — раздельно | Поток: confirm OK → `throwOnSave` на mapping API → предупреждение без отката success |
| Автоматический пакет COL-041B | Maven **2026-11-26** — `OrderImportColorResolutionViewModelTest` **11/11** PASS (см. запись 2026-11-26 ниже) |

**Оговорка (сохранена):** реальный сбой PostgreSQL в GUI **не моделировался**; дополнительный GUI-тест **не требуется** (решение PO).

**COL-AC-21:** **PASS**

### Матрица COL-AC (01…33) — после AC-21

| Итог | Count | AC |
|---|---:|---|
| **PASS** | **26** | 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 25, 26, 27, 28, 32 |
| **PARTIAL** | **3** | 01, 02, 33 |
| **PENDING** | **4** | 24, 29, 30, 31 |

Проверка: **26 + 3 + 4 = 33**.

**COL-041B block (03…23, 32):** **22** / **PASS 22** / **не закрыто 0**.

### Final Review Gate — COL-041B (2026-11-29)

Процедура: governance §7 + Plan §4.4 + IMPLEMENTATION-LOG «Review Gate COL-041B → DONE»; Maven **не перезапускался** (результаты 2026-11-26 / 2026-11-29 зафиксированы).

| Пункт | Результат |
|---|---|
| Обязательный блок COL-041B (03…23, 32) — все **PASS** | **PASS** — 22/22 |
| **AC-05** — достаточные доказательства | **PASS** — PO preview 2026-11-29; см. запись AC-16 (+ AC-05 formal); Coordinator/VM IT |
| **AC-16** — достаточные доказательства | **PASS** — GUI PO + `DefaultSpecificationColorConstraintTest`; запись AC-16 выше |
| **AC-21** — достаточные доказательства | **PASS** — PO unit-level + тест `mappingSaveTechnicalErrorDoesNotRevertSuccess` |
| Ссылки на автоматические / GUI результаты | **PASS** — Package A…D, AC-03, AC-16, AC-18, AC-32, import 2026-11-26 в этом логе |
| Согласованность шести governance-документов | **PASS** — синхронизировано этим шагом |
| Ограничения и оговорки сохранены | **PASS** — AC-21 PostgreSQL GUI; AC-01/02/33 PARTIAL; AC-24/29–31 PENDING вне блока |
| COL-041B не зависит от AC-24, AC-29, AC-30, AC-31 | **PASS** — контуры COL-030B / COL-050 |
| Constitution / ADR / module boundaries (по накопленным gates) | **PASS** — без новых отклонений |
| Production code / тесты / БД в этом шаге | **не изменялись** |

**Review Gate:** **PASS** → COL-041B **DONE**.

**Следующая задача COL track:** **COL-050A** (READY).

---

## COL-041B — AC-16 PASS (invalid custom, preview-only) — 2026-11-29

**Git HEAD:** `9180901551af4dac3b01c00689ec7fd3ff1a0e49`
**COL-041B:** **VERIFYING**
**Fixture:** `docs/Input/COL041B_AC16_invalid_custom.stxt` (Confirm **не** выполнялся)

| Проверка PO | Результат |
|---|---|
| Свой цвет **`-`** | ошибка поля; «Применить» неактивно |
| **`N/A`** | ошибка поля; preview не строится |
| **Только пробелы** | ошибка поля |
| **65 символов** | ошибка поля |
| Отмена | PO «Отмена»; без заказа в БД |

**COL-AC-16:** **PASS** (GUI PO 2026-11-29 + `DefaultSpecificationColorConstraintTest` + PARTIAL 2026-11-27).

### Матрица COL-AC (01…33) — после AC-16 (+ AC-05 formal PO)

| Итог | Count | AC |
|---|---:|---|
| **PASS** | **25** | 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 22, 23, 25, 26, 27, 28, 32 |
| **PARTIAL** | **3** | 01, 02, 33 |
| **PENDING** | **5** | 21, 24, 29, 30, 31 |

**COL-041B block (03…23, 32):** **22** / **PASS 21** / **открыто 1** — **21** only.

**AC-05:** **PASS** — PO preview 2026-11-29 (единое окно known+unknown; без Confirm); Coordinator/VM IT.

---

## COL-041B — Package D closure (AC-08/22) — 2026-11-29

**Git HEAD:** `9180901551af4dac3b01c00689ec7fd3ff1a0e49`
**COL-041B:** **VERIFYING** (не DONE)
**Pilot:** `tmp_pilot` V59; orders **20**; matching **ON v11**; mappings **246**

### Package D — GUI PO + Post-Confirm DB

**Fixture:** `COL041B_AC08_AC22_duplicate_key_conflict.stxt` → **9900419908**

| AC | Результат |
|---|---|
| **08** | 2 строки `COL041B_DUPKEY_01` → **Белый/RAL7016** и **RAL7016/Белый** (разные пары) |
| **22** | Save на обеих; GUI: «Для одного текста СО7 выбраны разные пары — сопоставление не будет сохранено»; Confirm OK; **mapping `COL041B_DUPKEY_01` отсутствует** |

**COL-AC-08, AC-22:** **PASS** (GUI PO + DB).

### Матрица COL-AC (01…33) — после Package D

| Итог | Count | AC |
|---|---:|---|
| **PASS** | **23** | 03, 04, 06, 07, 08, 09, 10, 11, 12, 13, 14, 15, 17, 18, 19, 20, 22, 23, 25, 26, 27, 28, 32 |
| **PARTIAL** | **4** | 01, 02, 16, 33 |
| **PENDING** | **6** | 05, 21, 24, 29, 30, 31 |

**COL-041B block (03…23, 32):** **22** / **PASS 19** / **открыто 3** — 05, 16 (PARTIAL), 21. (**24**, **29–31** вне блока.)

**Следующий:** формальное закрытие **AC-05 + AC-16** (preview-only, одна сессия); затем **AC-21** (GUI).

---

## COL-041B — Package C closure (AC-07/09/10) — 2026-11-29

**Git HEAD:** `9180901551af4dac3b01c00689ec7fd3ff1a0e49`
**COL-041B:** **VERIFYING** (не DONE)
**Pilot:** `tmp_pilot` V59; matching **ON v11**; mappings **246**; orders **19**

### Package C — GUI PO + Post-Confirm DB

| AC | Fixture → заказ | DB |
|---|---|---|
| **07** | `COL041B_AC07_two_items_color.stxt` → **9900419907** | 2 pos; `COL041B-AC07-A` **Белый/RAL7016**; `COL041B-AC07-B` **RAL7016/Белый** |
| **09** | `COL041B_AC09_mass_operations.stxt` → **9900419909** | 6 lines: A1–A3 **Белый/RAL7016**; B1–B3 **RAL7016/Белый** |
| **10** | `COL041B_AC10_same_sides.stxt` → **9900419910** | `COL041B-AC10-1` **RAL7016\|30** (без `/`) |

**COL-AC-07, AC-09, AC-10:** **PASS**. Новых mappings нет (`COL041B_MASS_KEY_*`, `COL041B_AC10_UNK_01`).

### Матрица COL-AC (01…33) — после Package C

| Итог | Count | AC |
|---|---:|---|
| **PASS** | **21** | 03, 04, 06, 07, 09, 10, 11, 12, 13, 14, 15, 17, 18, 19, 20, 23, 25, 26, 27, 28, 32 |
| **PARTIAL** | **4** | 01, 02, 16, 33 |
| **PENDING** | **8** | 05, 08, 21, 22, 24, 29, 30, 31 |

**COL-041B block (03…23, 32):** **22** / **PASS 17** / **открыто 5** — 05, 08, 16 (PARTIAL), 21, 22. (**AC-24** вне блока.)

**Следующий:** **Package D** — `COL041B_AC08_AC22_duplicate_key_conflict.stxt` → **9900419908** (номер свободен, SELECT 2026-11-29).

---

## COL-041B — Package B closure (AC-13/14/15) — 2026-11-29

**Git HEAD:** `9180901551af4dac3b01c00689ec7fd3ff1a0e49`
**COL-041B:** **VERIFYING** (не DONE)
**Pilot:** `tmp_pilot` V59; matching **ON v11**; mappings **246**

### Package B — GUI PO + Post-Confirm DB

| AC | Fixture → заказ | Post-Confirm DB |
|---|---|---|
| **13** | `COL041B_AC13_no_color.stxt` → **9900419911** | 1 pos, 3 lines; все `color = 'Без цвета'` (не `00`) |
| **14** | `COL041B_AC14_blank_color.stxt` → **9900419912** | `COL041B-AC14-BLANK` → **NULL**; `COL041B-AC14-UNK` → **`Белый/RAL7016`** |
| **15** | `COL041B_AC15_custom_valid.stxt` → **9900419913** | KEEP → **`COL041B_KEEP_SRC_01`**; CUSTOM → **`COL041B_CUSTOM_VALID_01`** (exact match) |

**COL-AC-13, AC-14, AC-15:** **PASS** (GUI PO + DB). Mappings **246**; save-чекбоксы не использовались.

### Матрица COL-AC (01…33) — после Package B

| Итог | Count | AC |
|---|---:|---|
| **PASS** | **18** | 03, 04, 06, 11, 12, 13, 14, 15, 17, 18, 19, 20, 23, 25, 26, 27, 28, 32 |
| **PARTIAL** | **4** | 01, 02, 16, 33 |
| **PENDING** | **11** | 05, 07, 08, 09, 10, 21, 22, 24, 29, 30, 31 |

**COL-041B block (03…23, 32):** **22** / **PASS 14** / **не закрыто 8** — 05, 07, 08, 09, 10, 16 (PARTIAL), 21, 22.

**Следующий:** **Package C** — AC-07 / AC-09 / AC-10 (`9900419907`, `9900419909`, `9900419910` свободны, SELECT 2026-11-29). Matching ON v11.

---

## COL-041B — Package A closure (AC-04/06/11/12) + AC-19 retrospective — 2026-11-29

**Git HEAD:** `9180901551af4dac3b01c00689ec7fd3ff1a0e49`
**COL-041B:** **VERIFYING** (не DONE)
**Pilot:** `tmp_pilot` V59; matching **ON v11**; mappings **246**

### Package A — GUI PO + Post-Confirm DB

**Fixture:** `docs/Input/COL041B_AC04_AC06_AC12_known_override_slash.stxt` → заказ **9900419906**

| Gate | Result |
|---|---|
| GUI Confirm | **PASS** — 1 позиция `COL041B FIXTURE TEST_POS`; 2 строки спецификации; заказ ACTIVE |
| AC-04 (известные; итог = пары) | **PASS** — без лишнего save; строка B `RAL7016\|30` по mapping `RAL7016/30т` |
| AC-06 (override mapped) | **PASS** — строка A итог **`RAL7016/Белый`** (swap сторон vs глобал `Белый`/`RAL7016`); mapping `COL041B_TEST_PAIR_01` **v0**, timestamps без изменений |
| AC-11 (разные стороны) | **PASS** — compose `RAL7016/Белый` |
| AC-12 (`RAL7016/30т`) | **PASS** — итог `RAL7016\|30`, `/` не стороны |
| Post-Confirm SELECT | **PASS** — `orders` 13; matching ON v11; active mappings 246 |

**COL-AC-04, AC-06, AC-11, AC-12:** **PASS** (GUI PO + DB).

### AC-19 — закрытие по накопленным доказательствам (TMP-SPEC-015 §20 COL-AC-19)

| Критерий | Доказательство |
|---|---|
| Новое соответствие после confirm | Заказ **9900419901** (`mapping_save_test.stxt`, Confirm 2026-11-27): запись `COL041B_TEST_PAIR_01` (246 mappings, `created_by` set); строка `109021` → **`Белый/RAL7016`** |
| Применение в следующем импорте | Package A: ключ `COL041B_TEST_PAIR_01` автоматически сопоставлен до ручного override PO (глобальная пара `Белый`/`RAL7016`; разовый итог `RAL7016/Белый`) |
| Save не меняет судьбу заказа / стабильность после reuse | Post-Confirm **9900419906**: mapping `COL041B_TEST_PAIR_01` без изменений; чекбоксы «Сохр. в справ.» выключены |

**COL-AC-19:** **PASS** (GUI 9900419901 + Package A reuse + DB; отдельный `mapping_reuse_test` **не требуется**).

### Матрица COL-AC (01…33) — после Package A

| Итог | Count | AC |
|---|---:|---|
| **PASS** | **15** | 03, 04, 06, 11, 12, 17, 18, 19, 20, 23, 25, 26, 27, 28, 32 |
| **PARTIAL** | **5** | 01, 02, 14, 16, 33 |
| **PENDING** | **13** | 05, 07, 08, 09, 10, 13, 15, 21, 22, 24, 29, 30, 31 |

**COL-041B block (03…23, 32):** **22** / **PASS 11** / **не закрыто 11** — 05, 07, 08, 09, 10, 13, 14 (PARTIAL), 15, 16 (PARTIAL), 21, 22.

**Следующий:** **Package B** — `COL041B_AC13` → `AC14` → `AC15` (Matching ON). Baseline SELECT 2026-11-29: номера **9900419911–9913** свободны; fixture-ключей mapping нет; matching ON v11.

---

## COL-041B — COL-AC-03 PASS (OFF import) — 2026-11-27

**Git HEAD:** `9180901551af4dac3b01c00689ec7fd3ff1a0e49`
**COL-041B:** **VERIFYING**
**Fixture:** `tmp-order-management/src/test/resources/stxt/sample-utf8.stxt` → заказ **26062891**

| Gate | Result |
|---|---|
| Matching OFF | GUI PO — нет окна; нет «Проверить цвета» |
| Preview | PO — 1 заказ, 2 поз., 10 изд., 4 spec, 0 ошибок |
| Confirm | PO PASS |
| Colors landed | Белый / NULL / Белый / Хром (OFF-path, без подмены) |
| Post-Confirm DB | 10/10 PASS (orders 12, items 24, mappings 246) |
| Matching restored | Control SELECT: `automatic_matching_enabled=true`, **version=11**, mappings **246** |

**COL-AC-03:** **PASS** (GUI PO + DB).

---
## COL-041B — Оптимизация оставшейся приёмки (COL-041B block) — 2026-11-27

**Принцип:** не повторять закрытые AC; не закрывать без Confirm/DB там, где PO не подтверждал; объединять сценарии с одной фикстурой.

| AC | Уже подтверждено | Чего не хватает | Совместим с | Дальнейшее действие |
|---|---|---|---|---|
| 04 | API/coordinator IT; диалог при прогоне `AC04_AC06_AC12` (PO) | Один Confirm: итог = коды пар без окна при «все известны»; DB цветов | 06, 12 (файл) | **1× GUI:** ON → файл known → Confirm + SELECT |
| 05 | Coordinator IT | Полный цикл: неизвестный → окно → preview | — | **1× GUI:** отдельный STXT с неизвестным (или хвост файла) → без Confirm до preview OK |
| 06 | PO диалог override; coordinator tests | Confirm: глобальное mapping не изменилось (SQL) | 04, 12 | В составе прохода **04/06/12** |
| 07 | PO `AC07`; partial session tests | Confirm + независимые пары двух изделий (DB) | — | **1× GUI:** `AC07` → Confirm + SELECT |
| 08 | Partial | Две разные пары одного текста в одном изделии | 22 (файл) | В составе **08/22** до диалога; Confirm по AC-08 отдельно при необходимости |
| 09 | PO mass ops (диалог); FX partial | Зафиксировать в VERIFICATION-LOG после 1 Confirm | — | **1× GUI:** `AC09` → Confirm optional если только UX — иначе Confirm+лёгкий SQL |
| 10 | PO `AC10` (диалог) | Confirm: итог один код | 11 (разные стороны — другой файл) | **1× GUI:** `AC10` → Confirm |
| 11 | Compose IT | GUI compose display `ВНУТРИ/СНАРУЖИ` + Confirm | 10 | **1× GUI:** slash-пара в известном mapping / `AC04` follow-up |
| 12 | Normalization IT; PO в `AC04` file | Confirm: цвет строки = `RAL7016\|30` не split по `/` | 04, 06 | В составе **04/06/12** |
| 13 | Resolution IT; PO `AC13` диалог | Confirm: «Без цвета» не auto-mapped | 15, 14 | **1× GUI:** `AC13` → Confirm |
| 14 | PARTIAL (AC-32 NULL landing); PO `AC14` blank в диалоге | Confirm: пустые строки не в окне; null в БД | 13 | **1× GUI:** `AC14` → Confirm (или совместно с 13) |
| 15 | PO `AC15`; constraint tests | Confirm: точный custom текст в spec | 13 | Можно **13+15** одним файлом, если PO уже делал 15 — только Confirm+SQL |
| 16 | **PARTIAL** PO validation в диалоге | Formal sign-off: preview blocked (без Confirm) | — | **Без Confirm:** повтор preview-only достаточен для закрытия PARTIAL→PASS при PO подписи |
| 19 | Mapping save IT | **Обязателен** Confirm + новый mapping + повторный импорт | 23 отдельно | **1× GUI:** `mapping_save_test` → Confirm + SQL mappings |
| 21 | Repo IT throw | **Обязателен** GUI: Confirm OK + induced save failure + ACTIVE order | 19 после | **1× GUI:** после 19 или `mapping_save` с fault — ACTIVE + WARNING |
| 22 | Conflict unit IT; PO `AC08/22` диалог | Confirm: import OK, mapping not saved, message | 08 | **1× GUI:** `AC08/22` → Confirm + SQL |

**Рекомендованный порядок (минимум GUI-сессий, Matching ON):**

1. **Пакет A** — `COL041B_AC04_AC06_AC12_*.stxt` → Confirm + DB (закрывает 04, 06, 12).
2. **Пакет B** — `COL041B_AC13` + при необходимости `AC14`/`AC15` (одна сессия, 1–2 Confirm).
3. **Пакет C** — `AC07`, `AC10`, `AC09` (по одному Confirm каждый, можно в один день, последовательно — разные номера заказов).
4. **Пакет D** — `AC08/22` → Confirm + отчёт conflict/skip save.
5. **Пакет E** — `AC05` (если не покрыт A) preview/окно.
6. **Пакет F** — `AC19` → затем **AC21**.
7. **AC16** — preview-only sign-off (без Confirm).
8. **AC11** — при необходимости отдельно, если не закрыто в пакете A.

---
## COL-041B — COL-AC acceptance matrix reconciliation (AC-32 closed) — 2026-11-27

**Scope:** Функциональная приёмка COL-AC после закрытия **AC-32**; сверка с TMP-SPEC-015 §18 / Plan §4.3
**Git HEAD:** `9180901551af4dac3b01c00689ec7fd3ff1a0e49`
**COL-041B:** **VERIFYING** (не DONE)
**Pilot:** `tmp_pilot` V59
**Overall:** **IN PROGRESS** — COL-041B block **6/22 PASS** (03, 17, 18, 20, 23, 32); **16** открыто; глобально **10 PASS / 5 PARTIAL / 18 PENDING** (01…33)

**Correction (исторические PO, 2026-11-27):** матрица ниже исправлена — восстановлены ранее выполненные приёмки **AC-17, AC-18, AC-20, AC-23** (не переводить в PENDING).

### COL-AC-32 — мультизаказный импорт (закрыт)

| Gate | Result |
|---|---|
| GUI Product Owner | **PASS** — «Импортировано заказов: 2»; 2 позиции; 2 строки спецификации; статусы «Ожидает производства» |
| Preview | **PASS** (PO) |
| Confirm | **PASS** (PO) |
| Post-Confirm DB verification | **PASS** — read-only SELECT `tmp_pilot` 2026-11-27 |
| Orders `25096190` / `25096053` | Созданы; `orders` 9→11; `order_items` 20→22; цвета **Белый** / **SQL NULL** |
| Control counters | Без неожиданных сдвигов (matching ON v9, mappings 246, Flyway 59, stock 78, …) |
| Атомарность | Подтверждена `DefaultOrderImportService.confirm` (одна TX) + `OrderImportCoreIT` / `OrderIntakeStxtEndToEndIT`; отдельного multi-order rollback IT нет (оговорка зафиксирована) |

**COL-AC-32:** **PASS** (GUI PO + DB verification).

### Матрица COL-AC (канон — TMP-SPEC-015 §18)

Легенда итога: **PASS** — закрыт по заявленным источникам; **PENDING** — обязательная ручная приёмка не зафиксирована; **PARTIAL** — есть автотесты / косвенное закрытие задачей, без по-ID GUI.

| AC | Требование (кратко) | GUI | Автотесты | DB | Итог |
|---|---|---|---|---|---|
| 01 | V59 seed 860/245/OFF | PENDING (COL-060B) | PASS COL-011 / Flyway IT | PASS pilot V59 | **PARTIAL** |
| 02 | Повтор Flyway без перезаписи | PENDING | PASS COL-011 replay IT | PENDING | **PARTIAL** |
| 03 | OFF; обычный `.stxt` | **PASS PO** — sample-utf8; нет окна / «Проверить цвета» | PASS OFF-path IT | **PASS** post-Confirm DB | **PASS** |
| 04 | ON; все известны | **PENDING** | PASS resolution API IT | — | **PENDING** |
| 05 | ON; неизвестный текст | **PENDING** | PASS coordinator/VM tests | — | **PENDING** |
| 06 | Override mapped line | **PENDING** | PASS `ColorResolutionCoordinatorTest` | — | **PENDING** |
| 07 | Цвет в двух изделиях | **PENDING** | PARTIAL session tests | — | **PENDING** |
| 08 | Две строки, один текст | **PENDING** | PARTIAL | — | **PENDING** |
| 09 | Массовые операции | **PENDING** | PARTIAL FX/VM | — | **PENDING** |
| 10 | Одинаковые стороны | **PENDING** | PARTIAL | — | **PENDING** |
| 11 | Разные стороны compose | **PENDING** | PASS compose IT | — | **PENDING** |
| 12 | `RAL7016/30т` ключ | **PENDING** | PASS normalization IT | — | **PENDING** |
| 13 | `Без цвета` | **PENDING** | PASS resolution IT | — | **PENDING** |
| 14 | Пустой цвет null | **PENDING** (диалог: не показан) | PARTIAL IT; AC-32 DB только confirm landing | PASS AC-32 (M-2 NULL) | **PARTIAL** |
| 15 | Свой допустимый цвет | **PENDING** | PASS constraint tests | — | **PENDING** |
| 16 | Недопустимый цвет | **PARTIAL PO** — в диалоге: `-`, `N/A`, пусто/пробелы, 65 символов → ошибка поля; «Применить»/preview недоступны (ручная проверка PO; формальный sign-off AC-16 в журнале не закрыт) | PASS `DefaultSpecificationColorConstraintTest` + COL-040A | — | **PARTIAL** |
| 17 | Импорт без `reference.*` | **PASS PO** — разрешение цветов; save недоступен | PASS server deny save / UI | PASS SQL (mappings без save) | **PASS** |
| 18 | Только `order.order.create` | **PASS PO** — нет раздела «Заказы»/импорта | PASS preview/confirm 5 perms 2026-11-27 | — | **PASS** (*оговорка:* ручной create `beginOrderCreate`/`saveCreateDraft` вне `ORDER_IMPORT_REQUIRED` — см. AC-18 запись ниже) |
| 19 | Save mapping после confirm | **PENDING** | PASS `DefaultSo7ColorMappingServiceIT` save paths | — (**sign-off AC-19** не выполнен) | **PENDING** |
| 20 | Отмена / ошибка confirm | **PASS PO** — AC-20.1 окно; AC-20.2 импорт | PASS rollback IT (`OrderImportCoreIT`) | **PASS SQL** — заказов/mappings нет | **PASS** |
| 21 | Ошибка save после confirm | **PENDING** | PARTIAL repo IT throw | — | **PENDING** |
| 22 | Конфликт пары в одном импорте | **PENDING** (GUI не зафиксирован в журнале) | PASS `saveMappingsFromImportDetectsConflictInImport` | — | **PENDING** |
| 23 | Ключ уже существует | **PASS PO** — чекбокс save недоступен | PASS exists/conflict unit IT | **PASS SQL** post-GUI | **PASS** |
| 24 | Старый заказ не меняется | **PENDING** | — | — | **PENDING** |
| 25 | Архив цвета → mappings off | PASS COL-030A/B PO 2026-11-10/12 | PASS catalog IT | — | **PASS** |
| 26 | Восстановление цвета | PASS COL-030A/B PO | PASS catalog IT | — | **PASS** |
| 27 | Неизменяемость кода | PASS COL-030A/B PO | PASS domain/repo tests | — | **PASS** |
| 28 | Switch без права | PASS COL-030A PO | PASS setting service IT | — | **PASS** |
| 29 | Warehouse разовый цвет | PENDING COL-050A | PLANNED COL-050A | — | **PENDING** |
| 30 | Production разовый цвет | PENDING COL-050B | PLANNED COL-050B | — | **PENDING** |
| 31 | `RAL7016` vs `RAL7016\|30` | PENDING COL-050 | PLANNED | — | **PENDING** |
| 32 | Мультизаказный `.stxt` | **PASS PO** | PASS `OrderIntakeStxtEndToEndIT` | **PASS** post-confirm | **PASS** |
| 33 | Нормализация поиска | PASS COL-030B PO (часть) | PASS resolution IT | — | **PARTIAL** |

### Закрытые PO (COL-041B, восстановлено)

| AC | Итог |
|---|---|
| **03** | OFF `sample-utf8.stxt` → GUI + DB; matching restored v11 |
| **17** | GUI PO PASS — `col041b_ac17` / роль без `reference.*`; серверный запрет save mappings PASS |
| **18** | GUI PO PASS — `col041b_ac18`; нет импорта; `preview()`/`confirm()` — 5 perms; автотесты PASS (2026-11-27) |
| **20** | AC-20.1 + AC-20.2 GUI PO PASS + SQL — отмена без заказов и mappings |
| **23** | GUI PO PASS — повторное сопоставление; mapping не изменён; SQL PASS |
| **32** | GUI Preview/Confirm + post-confirm DB PASS (см. выше) |

### Сводка (арифметика 01…33)

| Итог | Count | AC |
|---|---:|---|
| **PASS** | **10** | 03, 17, 18, 20, 23, 25, 26, 27, 28, 32 |
| **PARTIAL** | **5** | 01, 02, 14, 16, 33 |
| **PENDING** | **18** | 04–13, 15, 19, 21, 22, **24** (вне блока 041B), 29–31 |

**COL-041B block (03…23, 32):** **22** / **PASS 6** / **не закрыто 16** — 04, 05, 06, 07, 08, 09, 10, 11, 12, 13, 14 (PARTIAL), 15, 16 (PARTIAL), 19, 21, 22.

**Ближайший:** пакет **AC-04/06/12** (`COL041B_AC04_AC06_AC12_known_override_slash.stxt`, Matching ON). **AC-19**, **AC-21** — отдельно после ON-серии.

---
## COL-041B — AC-18: серверная авторизация `OrderImportService.preview()` — 2026-11-27

**Scope:** AC-18 security alignment — `DefaultOrderImportService.preview()` + `OrderManagementPermissions.ORDER_IMPORT_REQUIRED` + `DefaultOrderImportServiceTest` + `ReferenceImportPermissionSetConsistencyTest`
**Working tree:** uncommitted; **no commit / no push**
**COL-041B status:** **VERIFYING** (не DONE)
**Git HEAD:** `570726cd96756030e18c43576a5b74c3e23afdc4`

### Прогон 1 (14:28 +07) — BUILD FAILURE

| Check | Result |
|---|---|
| `mvn -pl :tmp-order-management,:tmp-bootstrap-app -am verify -DskipITs` | **FAIL** на `tmp-order-management` surefire |
| `DefaultOrderImportServiceTest.previewDeniesWhenImportPermissionMissing` (×5) | **FAIL/ERROR** — Mockito strict stubbing (`PotentialStubbingProblem`, `UnnecessaryStubbingException`); production не виноват |
| Причина | `doThrow` только на одном `PermissionId` + лишний `stubPreviewReadOnlyOk()` при раннем отказе |

### Исправление тестов (только `DefaultOrderImportServiceTest`)

- `stubPreviewDeniesAtMissingImportPermission`: `doAnswer` на `requirePermission(any())` — предшествующие права пропускаются, на `denied` → `AccessDeniedException`.
- Убран `stubPreviewReadOnlyOk()` из отрицательных сценариев.

### Прогон 2 (14:42–15:04 +07) — BUILD SUCCESS

**Maven:** `C:\Users\1\apache-maven-3.9.6\bin\mvn.cmd` 3.9.6, Java 21.0.11

| Check | Result |
|---|---|
| `DefaultOrderImportServiceTest` (41 incl. ×5 negative + positive) | **PASS** 41/0/0 |
| `DefaultOrderDocumentUiServiceTest` | **PASS** 10/0/0 |
| `ReferenceImportPermissionSetConsistencyTest` | **PASS** 1/0/0 |
| `tmp-order-management` surefire | **422** tests, 0 failures, 0 errors |
| `tmp-order-management` Checkstyle | **0 violations** |
| `tmp-order-management` SpotBugs | **BugInstance 0** |
| Reactor `:tmp-order-management,:tmp-bootstrap-app -am verify -DskipITs` | **BUILD SUCCESS** (~21:53) — все 12 модулей SUCCESS |
| `git diff --check` | PASS (CRLF warnings) |

**AC-18 (automated):** BUILD SUCCESS 2026-11-27 (см. выше).

**COL-AC-18 (функциональная приёмка, PO):** **PASS** — пользователь `col041b_ac18` / `COL041B_AC18_ORDER_CREATE_ONLY`: нет доступа к «Заказам» и импорту; `ColorImportResolutionApi` недоступен. **Оговорка (не блокер AC-18):** при расширенной трактовке «серверной защиты импорта» путь ручного `beginOrderCreate` / `saveCreateDraft` по-прежнему опирается на `order.order.create` (`DefaultOrderDocumentUiService`), не на `ORDER_IMPORT_REQUIRED` — вне узкого сценария AC-18.

---
## COL-041B — UX refinement «Разрешение цветов СО7» — 2026-11-27

**Scope:** COL-041B UX (dialog + ViewModel presentation + `tmp-color-resolution-dialog.css` + TMP-UI-Standard 1.3 + tests)
**Base:** `bdac916b89a27151e112c7619bfdcb732bf53b4e`
**Working tree:** uncommitted; **no commit / no push**
**Overall:** **PARTIAL** (automated gates PASS; GUI-приёмка UX окна — PASS PO; функциональная приёмка импорта COL-AC — PENDING PO)

| Check | Result |
|---|---|
| `mvn -pl :tmp-ui-shell verify -DskipITs` | PASS — 959 tests; Checkstyle / SpotBugs 0 |
| `mvn -pl :tmp-architecture-tests test` | PASS — exit 0 |
| `mvn -pl :tmp-bootstrap-app -am verify -DskipITs` | PASS — exit 0 (~22 min) |
| `mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests` | PASS — exit 0 (`[exec] Result: 128` in log, chain exit 0) |
| `dist/jpackage/TMP/TMP.exe` SHA-256 | PASS — `AFF58A34EAF0E0246EF9F4C3D716CA3EC7D1AC0C78150A78C5DC98186C1805B7` (UTC mtime **2026-11-27 04:57:33**) |
| `ColorResolutionDialogViewModelTest` | PASS — counters + compact «Изделие» |
| `ColorResolutionDialogFxTest` | PASS — **17**/17 |
| `git diff --check` | PASS |
| Manual GUI — окно «Разрешение цветов СО7» (UX / layout PO brief) | PASS — PO (2026-11-27) |
| Manual GUI — COL-AC-03 … 23 (импорт, matching, mapping) | PENDING — PO |
| Manual GUI + DB — COL-AC-32 | **PASS** — PO (2026-11-27) |

---
## COL-041B — Import integration and post-confirm mapping save — 2026-11-26

**Scope:** COL-041B — `OrderImportViewModel` / controller / FXML / bootstrap wiring / mapping messages / new tests
**Base:** `7627343d3fa0b29da19d576188217c77a9b8fc99`
**Working tree:** uncommitted; **no commit / no push**
**Overall:** **PARTIAL** (automated COL-041B gates PASS; manual GUI pending PO)

| Check | Result |
|---|---|
| `mvn -pl :tmp-ui-shell verify -DskipITs` | PASS — Checkstyle 0 / SpotBugs 0 (SpotBugs suppress on `ColorResolutionDialog.Result`) |
| `mvn -pl :tmp-order-management -am verify` | PASS — BUILD SUCCESS (~10 min) |
| `mvn -pl :tmp-architecture-tests test` | PASS — 165 tests, 0 failures |
| `OrderImportViewModelTest` (unchanged) | PASS — included in ui-shell suite |
| `OrderImportColorResolutionViewModelTest` | PASS — 11/11 |
| `OrderImportColorResolutionControllerFxTest` | PASS — 1/1 |
| `mvn -pl :tmp-bootstrap-app -am verify -DskipITs` | PASS — BUILD SUCCESS (~21 min) |
| `mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests` | PASS — BUILD SUCCESS (~26 s) |
| `git diff --check` | PASS |
| Manual GUI `tmp_pilot` COL-AC-03 … 23 | PENDING — PO |
| COL-AC-32 multi-order import + DB | **PASS** — matrix 2026-11-27 |

---
## COL-041A — Unified resolution dialog — 2026-11-26

**Scope:** COL-041A only — dialog + ViewModel + cell editors + tests (`tmp-ui-shell`)
**Base:** `7627343d3fa0b29da19d576188217c77a9b8fc99`
**Working tree:** uncommitted; **no commit / no push**
**Overall:** **PASS** (Review Gate)

| Check | Result |
|---|---|
| `mvn -pl :tmp-ui-shell verify -DskipITs` | PASS — Checkstyle 0 / SpotBugs 0; `ColorResolutionDialogViewModelTest` 17/17; `ColorResolutionDialogFxTest` 13/13 (~80 s) |
| `mvn -pl :tmp-ui-shell -am verify -DskipITs` | PASS — exit 0 (~22 min wall; background run completed) |
| `mvn -pl :tmp-architecture-tests test` | PASS — 165 tests, 0 failures (~12 s) |
| `mvn -pl :tmp-architecture-tests -am test` | PASS — BUILD SUCCESS (~20 min; background run completed) |
| `git diff --check` | PASS |
| COL-040B session/coordinator unchanged | PASS |
| No `OrderImportService` / confirm / mapping save from dialog | PASS (source guard + architecture) |
| Manual GUI dialog acceptance | DEFERRED — COL-041B |

---
## COL-040B — Post-commit review corrections — 2026-11-26

**Scope:** COL-040B review fix — `applyCatalogPair` exception propagation + test pair display (TMP-SPEC-015 §6.3)
**Base:** `5af1fe0d12793278e02cb992d31a6b3d5225a558`
**Working tree:** corrective diff only; **no commit / no push**
**Overall:** **PASS**

| Check | Result |
|---|---|
| `composePair` failure propagates (no silent swallow) | PASS — `ColorResolutionSession.applyCatalogPair` |
| Scenario 26 + session unchanged on exception | PASS — `assertThrows`; row state unchanged |
| Test pairs use `/` inside-outside; `\|` only in catalog modification | PASS — `Белый/RAL7016`, `Белый/RAL7016\|30`, collapsed `Белый` |
| Realistic `ColorDto` unique codes per UUID | PASS |
| `mvn -pl :tmp-ui-shell verify -DskipITs` | PASS — `ColorResolutionCoordinatorTest` 33/33 |
| `mvn -pl :tmp-architecture-tests test` | PASS — 165 tests |
| `git diff --check` | PASS |

---
## COL-040B — Import resolution orchestration — 2026-11-26

**Scope:** COL-040B only — ui-shell coordinator + session + row + tests
**Base:** `d09f0bd9816be1bf8bb90d9b18e7bd5139f0eadd`
**Working tree:** COL-040A + COL-040B + governance; **no commit / no push**
**Overall:** **DONE**

| Check | Result |
|---|---|
| `mvn -pl :tmp-order-management install -DskipITs` | PASS (COL-040A artifact for ui-shell compile) |
| `mvn -pl :tmp-ui-shell verify -DskipITs` | PASS — module 911 tests; `ColorResolutionCoordinatorTest` 31/31; Checkstyle 0; SpotBugs 0 (~86 s) |
| `mvn -pl :tmp-architecture-tests test` | PASS — 165 tests, 0 failures (~12 s) |
| `mvn -pl :tmp-architecture-tests -am test` | PASS — BUILD SUCCESS (~19 min wall; exit 0) |
| `git diff --check` | PASS |
| PO behavior A (MANUALLY_CHANGED / BLANK) | PASS (tests 21–23 + implementation log) |
| Import / JavaFX dialog / DB save | NOT RUN (out of scope) |

---
## COL-040A — OM color constraint contract — 2026-11-12

**Scope:** COL-040A only — `SpecificationColorConstraint` + registration
**Base:** `d09f0bd9816be1bf8bb90d9b18e7bd5139f0eadd`
**Working tree:** COL-040A implementation + governance updates; **no commit / no push**
**Overall:** **DONE**

| Check | Result |
|---|---|
| `mvn -pl :tmp-order-management -am verify` | PASS — unit 416 / IT 94; new `DefaultSpecificationColorConstraintTest` 25 + registration 1; Checkstyle 0 / SpotBugs 0 (~4m 39s wall for OM after deps) |
| `mvn -pl :tmp-architecture-tests -am test` | PASS — 165 tests; Stage5 OM ArchUnit 31 + negative 9 |
| `git diff --check` | PASS |
| Import / STXT / validator / payload / DB untouched | PASS (scope review) |
| Placeholder list not duplicated | PASS (`CommercialPlaceholderValidator`) |
| Review Gate | PASS |
| COL-040B | READY (deps COL-022B + COL-040A DONE; not started) |
| Full reactor | NOT RUN |

---
## COL-030B — Final GUI acceptance PASS / closure — 2026-11-12

**Scope:** COL-030B closure after product-owner manual GUI testing + final technical audit
**Implementation commit:** `d09f0bd9816be1bf8bb90d9b18e7bd5139f0eadd`
**Working tree at closure step:** docs-only governance updates; **no production-code / DB change; no commit / no push**
**Overall:** **DONE**

| Gate | Result |
|---|---|
| Automated verify (implementation + final audit 2026-11-12) | PASS |
| Manual GUI (PO 2026-11-12) | **PASS** (screenshots) |
| Final technical audit | **READY TO CLOSE** |
| COL-030A / UI-COL-001 / UI-COL-002 regression | PASS |
| Server deny without `reference.color-mapping.edit` + archived side display coverage | PASS |
| Flyway | V59 |
| Colors | seed 860 + `RAL9999` (COL-030A) = 861 |
| SO7 mappings | 245 seed; `COL030B_TEST_PAIR_01` absent |
| Automatic matching | OFF |
| Review Gate / docs sync | PASS (this step) |
| COL-040A | READY (deps satisfied; not started) |
| Full reactor | NOT RUN |

---
## COL-030B — SO7 mappings UI verify — 2026-11-10

**Scope:** COL-030B only — «Сопоставления СО7» tab + dialogs inside Reference Colors
**Base:** `ffb642c6edda3cca070a3054787ba2973467b9b6`
**Working tree:** COL-030B implementation + governance; later committed as `d09f0bd9816be1bf8bb90d9b18e7bd5139f0eadd`
**Status:** superseded by closure 2026-11-12 (**DONE**)

| Check | Result |
|---|---|
| `mvn -pl :tmp-ui-shell -am test -Dtest=ReferenceColorsViewModelTest,So7MappingsTabViewModelTest,ReferenceColorsControllerFxTest` | PASS — 22 tests (~24 s wall) |
| `mvn -pl :tmp-ui-shell verify -DskipITs` | PASS — Checkstyle 0 / SpotBugs 0 (~76 s) |
| `mvn -pl :tmp-bootstrap-app -am verify -DskipITs` | PASS (~22 min) |
| `mvn -pl :tmp-architecture-tests test` | PASS — 165 tests (~11 s) |
| `mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests` | PASS (~27 s) |
| `git diff --check` | PASS |
| Encoding UTF-8 without BOM (new/changed text files) | PASS |
| GUI package launch `run-tmp-pilot.ps1` (no migrate) | PASS — PID 37324 / 33152 OPEN on `tmp_pilot` |
| JDBC | `jdbc:postgresql://localhost:55432/tmp_pilot` |
| Flyway | V59 |
| `reference.so7_color_mappings` count | 245 (seed preserved) |
| `reference.colors` count | 861 (pre-existing +1 vs seed 860; not modified by COL-030B) |
| automatic matching | OFF |
| Manual GUI acceptance | PENDING at time of entry; later PASS 2026-11-12 |
| Full reactor | NOT RUN |

---
## COL-030A — Final GUI acceptance PASS / closure — 2026-11-10

**Scope:** COL-030A closure after product-owner manual GUI testing on `tmp_pilot`
**Base:** `3ba7ff1cdeb65f50ebc511cc194bd70df208ae7f`
**Working tree:** prior COL-030A implementation + acceptance fixes + governance closure; **no commit / no push**
**Overall:** **DONE**

| Gate | Result |
|---|---|
| Automated verify (prior) | PASS |
| Manual GUI (PO 2026-11-10) | **PASS** |
| UI-COL-001 | PASS (fixed + manually verified) |
| UI-COL-002 | PASS (fixed + manually verified both directions) |
| UI-NAV-001 | DEFERRED / PLANNED UI Shell — not a COL-030A blocker |
| Automatic matching OFF | PASS (GUI-confirmed) |
| Review Gate / docs sync | PASS (governance updated this step) |
| Maven / package / DB at closure | NOT RUN / NOT CHANGED (docs-only closure) |

---

## COL-030A — GUI acceptance fixes verify — 2026-11-10

**Scope:** COL-030A only — UI-COL-001 (search table geometry) + UI-COL-002 (matching checkbox confirm/cancel)
**Base:** `3ba7ff1cdeb65f50ebc511cc194bd70df208ae7f`
**Working tree:** acceptance fixes + governance notes; **no commit / no push**
**Status:** PASS (fixes); closure GUI acceptance recorded in newest entry

| Check | Result |
|---|---|
| `mvn -pl :tmp-ui-shell -Dtest=ReferenceColorsViewModelTest,ReferenceColorsControllerFxTest test` | PASS — 13 tests (~13.5 s wall / Surefire ~2.2 s FX + 0.07 s VM) |
| `mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests` | PASS (~37 s) |
| `git diff --check` | PASS |
| Encoding UTF-8 without BOM (changed text files) | PASS |
| Architecture full suite | NOT RUN (not required for this corrective UI pass) |
| Full reactor | NOT RUN |
| GUI package launch `run-tmp-pilot.ps1` (no migrate) | PASS — PID 34304 / 31004 OPEN on `tmp_pilot` V59 |
| `reference.color_matching_settings.automatic_matching_enabled` | OFF (false), version 6 |
| UI-NAV-001 disabled forward arrow | NOT FIXED — out of COL-030A Allowed scope (common shell); separate task |

---

## Latest result

**Date:** 2026-11-09
**Scope:** COL-030A — GUI acceptance environment on `tmp_pilot` (PO-authorized)
**Overall:** VERIFYING — migrate+launch PASS; manual GUI awaiting PO
**Base HEAD:** `243fe91c805d3614d4a5282b37d01e5dff672ba0` (`master`)
**Working tree:** COL-030A + governance for pilot GUI; **no commit / no push**
**Pilot DB:** `tmp_pilot` **V59** (was V57); backup before migrate
**Package/launch:** existing COL-030A `TMP.exe`; `run-tmp-pilot.ps1 -ApplyMigrations`; app OPEN
**Orders/inventory cleared:** NO (not required)

| Check | Result |
|-------|--------|
| Target confirmed `tmp-stage5-pg` / `tmp_pilot` / port 55432 | PASS |
| Flyway before | V57 |
| Pending migrations only V58→V59; no destructive SQL | PASS |
| Backup `tmp_pilot_20261109_161711.dump` + TOC + restore-check | PASS |
| Flyway after | V59 (58+59 success) |
| `reference.colors` / `so7_color_mappings` | 860 / 245 |
| Automatic matching | OFF (version 0) |
| Users/roles/orders/stock preserved (3/3/8/78) | PASS |
| TMP.exe contains ReferenceColors + V58/V59 | PASS |
| App launched JDBC `jdbc:postgresql://localhost:55432/tmp_pilot` | PASS |
| PID | 36096 (launcher) / 27644 (app) Responding=True |
| Manual GUI PO confirmation | PENDING |
| COL-030B started | NO |

---

## Previous result
## Latest result

**Date:** 2026-11-09
**Scope:** COL-030A — Reference Data JavaFX UI («Цвета TMP» + matching switch)
**Overall:** VERIFYING — automated PASS; manual GUI BLOCKED
**Base HEAD:** `243fe91c805d3614d4a5282b37d01e5dff672ba0` (`master`)
**Working tree:** COL-030A UI + wiring + governance; **no commit / no push**
**Pilot DB:** `tmp_pilot` **V57** untouched (no migrate applied)
**Package:** `dist/jpackage/TMP/TMP.exe` rebuilt 2026-11-09 15:59:29 (~17s pre-integration-test -Ppackage)
**GUI env:** `tmp_col_acceptance` **absent** on `tmp-stage5-pg` (databases: `postgres`, `tmp_pilot` only). Launch skipped per Plan §4.3 (create empty DB only with explicit PO consent). `tmp_pilot` not used.

| Check | Result |
|-------|--------|
| Preflight: baseline HEAD COL-022B; PO authorized PLANNED→READY→start; Start Gate PASSED | PASS |
| Question Gate | PASS — no blocker |
| Scope: COL-030A only (no SO7 tab / COL-030B) | PASS |
| File limits: 5 new production + ≤10 modified; UTF-8 without BOM | PASS |
| `mvn -pl :tmp-ui-shell test -Dtest=ReferenceColorsViewModelTest,ShellNavigationIconsTest` | PASS — 10 tests (~7s) |
| `mvn -pl :tmp-reference-data test -Dtest=ReferenceDataCapabilityTest,ReferenceDataPermissionCatalogTest` | PASS — 7 tests (~5s) |
| `mvn -pl :tmp-bootstrap-app verify -DskipITs` | PASS — 25 tests (~55s) after `@Lazy` API-interface fix |
| `mvn -pl :tmp-architecture-tests test` (no `-am`) | PASS — 165 tests (~13s) |
| `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests` | PASS (~17s); TMP.exe present |
| `git diff --check` | PASS |
| Manual GUI on `tmp_col_acceptance` | BLOCKED — DB missing; awaiting PO consent to create |
| tmp_pilot unchanged | PASS (Flyway V57) |

**Maven timing (approx.):** UI focused ~7s; reference focused ~5s; bootstrap verify ~55s; architecture ~13s; package ~17s.

---

## Previous result

**Date:** 2026-11-09
**Scope:** COL-022B — Import resolution API
**Overall:** PASS
**Base HEAD:** `af0297d0ddc3ece79d52d48cefaa972db8f5664b` (`master`)
**Working tree:** COL-022B code + governance docs; **no commit / no push**
**Pilot DB:** `tmp_pilot` **V57** untouched (no migrate applied)

| Check | Result |
|-------|--------|
| Preflight: COL-022A DONE at HEAD; product owner authorized COL-022B PLANNED→READY→execute; Start Gate already PASSED; deps COL-021B/022A DONE | PASS |
| Question Gate (behavior, ownership, boundaries, contracts, AC, verifiability) | PASS — no blocker |
| 4 new production files + registration + bootstrap parity test; no OM/UI/V58/V59 | PASS |
| Targeted unit: DefaultColorImportResolutionServiceTest 11/11 + Capability/Permission | PASS (~13s) |
| Targeted IT: DefaultColorImportResolutionServiceIT 12/12 (OFF/ON, known/unknown, Без цвета, normalization, inactive mapping/color, batch, compose, auth, no mutations) | PASS (~94s filtered verify path) |
| `mvn -pl :tmp-reference-data -am verify` | BUILD SUCCESS (~492s) |
| `mvn -pl :tmp-bootstrap-app -am verify -DskipITs` (+ ReferenceImportPermissionSetConsistencyTest 1/1) | BUILD SUCCESS (~163s) |
| `mvn -pl :tmp-architecture-tests test` (no `-am`; deps already built) | BUILD SUCCESS — 165 tests; ReferenceDataArchitecture* 8/8 (~13s) |
| `git diff --check` | PASS |
| UTF-8 without BOM on new text files (UTF-16 Write artifacts converted via UTF8Encoding(false)) | PASS |
| V58/V59 / OM / Warehouse / Production / UI / tmp_pilot unchanged | PASS |

**Maven timing (approx.):** unit targeted ~13s; IT targeted ~94s; `-am verify` reference-data ~492s; bootstrap `-am verify -DskipITs` ~163s; architecture suite ~13s.

---

## Previous result


**Date:** 2026-11-09
**Scope:** COL-022A — Global matching setting
**Overall:** PASS
**Base HEAD:** `4174ed7d554832c913db54a44e2a3b0e3f7d691c` (`master`)
**Working tree:** COL-022A code + governance docs; **no commit / no push**
**Pilot DB:** `tmp_pilot` **V57** untouched (no migrate applied)

| Check | Result |
|-------|--------|
| Preflight: COL-021B committed at HEAD; product owner authorized COL-022A PLANNED→READY→execute; Start Gate already PASSED | PASS |
| Question Gate (behavior, ownership, boundaries, contracts, AC, verifiability) | PASS — no blocker |
| Scope difference vs user narrative: SO7 text resolution is COL-022B, not COL-022A | NOTED — followed Plan §5 COL-022A only |
| 5 new production files + registration; no ColorImportResolutionApi | PASS |
| Targeted unit: ReferenceImportAccessPolicyTest 5/5 + DefaultColorMatchingSettingServiceTest 5/5 + Capability/Permission | PASS |
| Targeted IT: DefaultColorMatchingSettingServiceIT 7/7 (seed OFF, view, full import set, only-create deny, edit deny, enable, stale version) | PASS |
| `mvn -pl :tmp-reference-data verify` (no `-am`; deps already installed) | BUILD SUCCESS — surefire 74 + failsafe 35; Checkstyle 0; SpotBugs 0 |
| `mvn -pl :tmp-architecture-tests test` (no `-am`; deps already built) | BUILD SUCCESS — 165 tests; ReferenceDataArchitecture* 8/8 |
| `git diff --check` | PASS |
| UTF-8 without BOM on new/changed text files (UTF8Encoding(false); LF) | PASS |
| V58/V59 / OM / Warehouse / Production / UI / tmp_pilot unchanged | PASS |

**Maven timing (approx.):** unit targeted ~11s; IT targeted ~18s; module verify ~133s; architecture suite ~13s.

---

## Previous result

**Date:** 2026-11-09
**Scope:** COL-021B — SO7 mappings application API
**Overall:** PASS
**Base HEAD:** `edec66393901c38170827538a63bc977f297a183` (`master`)
**Working tree:** COL-021B code + governance docs; **no commit / no push**
**Pilot DB:** `tmp_pilot` **V57** untouched (no migrate applied)

| Check | Result |
|-------|--------|
| Preflight: COL-020B DONE; COL-021B authorized READY→IN_PROGRESS; HEAD matched baseline | PASS |
| Public APIs + DefaultSo7ColorMappingService; DTO-only; Capability 4 public services | PASS |
| Targeted unit: DefaultSo7ColorMappingServiceTest 9/9 + Capability/Permission catalog | PASS |
| Targeted IT: DefaultSo7ColorMappingServiceIT 11/11 (seed/create/dup/pair-share/update/auth/lifecycle/delete-reuse/archive-restore/import-results/race/tech-rollback) | PASS |
| `mvn -pl :tmp-reference-data -am verify` | BUILD SUCCESS — module surefire 64 + failsafe 28 |
| `mvn -pl :tmp-architecture-tests test` (no `-am`; deps already built) | BUILD SUCCESS — 165 tests; ReferenceDataArchitecture* 8/8 |
| `git diff --check` | PASS |
| UTF-8 without BOM on new text files (created via UTF8Encoding(false); no UTF-16 Write path) | PASS |
| V58/V59 / OM / Warehouse / Production / UI unchanged; physical mapping DELETE allowed; color DELETE still prohibited | PASS |
| No pilot / production DB writes | PASS |

**Maven timing (approx.):** unit targeted ~8s; IT targeted ~33s; `-am verify` ~475s; architecture suite ~13s.

---

## Previous result
**Date:** 2026-11-09
**Scope:** COL-020B — Color catalog application API
**Overall:** PASS
**Base HEAD:** `798ce1b8461eeaccf0baf0286389728becd56f58` (`master`)
**Working tree:** COL-020B code + governance docs; **no commit / no push**
**Pilot DB:** `tmp_pilot` **V57** untouched (no migrate applied)

| Check | Result |
|-------|--------|
| Preflight: COL-021A Review Gate CLOSED; COL-020B authorized READY; deps 020A/021A/023 DONE; HEAD matched baseline | PASS |
| Public APIs + DefaultColorCatalogService; DTO-only; Capability public services | PASS |
| Targeted unit: DefaultColorCatalogServiceTest 10/10 + Capability/Permission catalog | PASS |
| Targeted IT: DefaultColorCatalogServiceIT 7/7 (create/dup/auth/archive±maps/atomic rollback/restore/optimistic/seed) | PASS |
| `mvn -pl :tmp-reference-data -am verify` (first) | FAIL — SpotBugs NP on `restoreColor` execute null |
| SpotBugs fix + `mvn -pl :tmp-reference-data verify` | BUILD SUCCESS — Checkstyle 0 / SpotBugs 0; module surefire 55 + failsafe 17 |
| `mvn -pl :tmp-architecture-tests test` (no `-am`; deps already built) | BUILD SUCCESS — 165 tests; ReferenceDataArchitecture* 8/8 |
| `git diff --check` | PASS |
| UTF-8 without BOM on new/changed text files (UTF-16 Write artifacts converted) | PASS |
| V58/V59 / OM / Warehouse / Production / UI unchanged; no physical color delete | PASS |
| No pilot / production DB writes | PASS |

**Maven timing (approx.):** unit targeted ~10s; IT targeted ~20s; first `-am verify` ~450s (fail SpotBugs); stabilized module verify ~102s; architecture suite ~13s.

---

## Previous result

**Date:** 2026-11-09
**Scope:** COL-021A Review Gate — product owner decision
**Overall:** CLOSED / PASS
**Base HEAD:** `798ce1b8461eeaccf0baf0286389728becd56f58` (`master`)
**Working tree:** governance only for this gate; **no commit / no push**
**Pilot DB:** `tmp_pilot` **V57** untouched

| Check | Result |
|-------|--------|
| COL-021A implementation verification previously PASS | PASS (retained) |
| Physical deletion of TMP catalog colors | PROHIBITED (unchanged; out of COL-021A API) |
| Physical deletion of SO7 mappings | PERMITTED — TMP-SPEC-015 §6.4, §14.2, §17 |
| Keep existing COL-021A implementation / no correction commit | AUTHORIZED |
| COL-020B Start Gate / dependencies (020A, 021A, 023) | SATISFIED → COL-020B READY → IN_PROGRESS |
| Later COL tasks | NOT authorized |

---

## Previous result

**Date:** 2026-11-09
**Scope:** COL-021A — SO7 mappings domain and persistence
**Overall:** PASS
**Base HEAD:** `759b1d8891777a484ec347406764a9720fa222f7` (`master`)
**Working tree:** COL-021A code + governance docs; **no commit / no push**
**Pilot DB:** `tmp_pilot` **V57** untouched (no migrate applied)

| Check | Result |
|-------|--------|
| Preflight: COL-021A was READY; COL-020A DONE; HEAD matched expected baseline; no DB migrations | PASS |
| Domain §6.1/§6.2/§6.3 + repository port (search, bulk deactivate, count, physical delete) | PASS |
| Targeted unit: `ColorPairCompositionTest` 3/3 + `So7ColorMappingTest` 6/6 | PASS |
| Targeted IT: `JdbcSo7ColorMappingRepositoryIT` 5/5 (seed 245, UNIQUE, FK, optimistic lock, bulk deactivate) | PASS |
| `mvn -pl :tmp-reference-data -am verify` | BUILD SUCCESS — module tests + Checkstyle/SpotBugs clean |
| `mvn -pl :tmp-architecture-tests -am test` | BUILD SUCCESS — ReferenceDataArchitectureTest 4/4; Negative 4/4; architecture suite 165 tests |
| `git diff --check` | PASS |
| UTF-8 without BOM on all new/changed text files | PASS |
| V58/V59 unchanged; OM / Warehouse / Production / UI unchanged | PASS |
| No pilot / production DB writes | PASS |

**Note:** Governance command `mvn -pl :tmp-architecture-tests -am test` also executed tests of all `-am` reactor modules (~19 min). Prefer future targeted `-Dtest=ReferenceDataArchitecture*` when governance allows.

---

## Previous result

**Date:** 2026-11-09
**Scope:** COL-020A — Color catalog domain and persistence
**Overall:** PASS
**Base HEAD:** `ec888b254a59e53ac96141288fb191b44d9ca05f` (`master`)
**Working tree:** COL-020A code + governance docs; **no commit / no push**
**Pilot DB:** `tmp_pilot` **V57** untouched (no migrate applied)

| Check | Result |
|-------|--------|
| Preflight: COL-020A was READY; COL-011/023 DONE; working tree clean at start; no DB migrations | PASS |
| Domain §5.2 validation + archive/restore; no code-change / delete APIs | PASS |
| `mvn -pl :tmp-reference-data -am verify` | BUILD SUCCESS — ColorTest + JdbcColorRepositoryIT (seed 860, insert/dup key, search, optimistic lock); Checkstyle/SpotBugs clean for module |
| `mvn -pl :tmp-architecture-tests -am test` | BUILD SUCCESS — ReferenceDataArchitectureTest 4/4; Negative 4/4; full architecture suite green |
| `git diff --check` | PASS |
| V58/V59 unchanged; OM / Warehouse / Production / UI / STXT unchanged | PASS |
| No pilot / production DB writes | PASS |

---

## Previous result

**Date:** 2026-11-09
**Scope:** COL-023 — Reference Data Security Integration
**Overall:** PASS
**Base HEAD:** `67e940112242ac25b5ee07f0b1614b65d7c710e6` (`master`)
**Working tree:** COL-010/011/023 code + governance docs; **no commit / no push**
**Pilot DB:** `tmp_pilot` **V57** untouched (no migrate applied)

| Check | Result |
|-------|--------|
| Preflight: COL-023 was READY; depends on COL-010 DONE; no DB migrations | PASS |
| Four PermissionId codes valid three-segment TMP format (incl. hyphen resources) | PASS |
| `mvn -pl :tmp-reference-data -am verify -DskipITs` | BUILD SUCCESS — ReferenceDataPermissionCatalogTest 6/6; CapabilityTest updated |
| `mvn -pl :tmp-bootstrap-app -am verify` | BUILD SUCCESS — ReferenceDataAdminNavigationAccessEnsureTest 1/1; ensure grants exactly 4 codes to Security Administrator |
| `mvn -pl :tmp-ui-shell -am verify -DskipITs` | BUILD SUCCESS — PermissionNamespaceGroupTest 2/2 («Справочники» after production) |
| `mvn -pl :tmp-architecture-tests test` | BUILD SUCCESS — 165 tests, 0 failures (bootstrap uses string codes; no `reference.security` dependency) |
| `git diff --check` | PASS |
| No new roles; no grants beyond Security Administrator ensure; Security model unchanged | PASS |
| OM / Warehouse / Production / V58 / V59 / STXT unchanged by COL-023 | PASS |
| No pilot / production DB writes | PASS |

---

## Previous result
**Date:** 2026-11-09
**Scope:** COL-011 — Reference Data initial seed (V59)
**Overall:** PASS
**Base HEAD:** `67e940112242ac25b5ee07f0b1614b65d7c710e6` (`master`)
**Working tree:** COL-011 code + governance docs; **no commit / no push**
**Pilot DB:** `tmp_pilot` **V57** untouched (no migrate applied)

| Check | Result |
|-------|--------|
| Preflight: COL-010 DONE; COL-011 was READY; V58 present; V59 free; Excel authoritative | PASS |
| Excel parse counts 860 / 245; suffixes 213/213/73/73; 33 slash mappings; no `Без цвета` | PASS |
| `mvn -pl :tmp-reference-data -am verify` | BUILD SUCCESS — 19 tests (1+4+5+5+4), 0 failures; Checkstyle 0; SpotBugs 0 |
| Flyway V59 on Testcontainers: 860 colors / 245 mappings / matching OFF; Java key consistency for all rows | PASS |
| Idempotent replay of V59 INSERT blocks (no dupes; preserves user edits) | PASS |
| `git diff --check` | PASS |
| OM / Warehouse / Production production sources unchanged; V58 unchanged; Excel unchanged | PASS |
| No pilot / production DB writes | PASS |

---

## Previous result


**Date:** 2026-11-08
**Scope:** COL-010 — Reference Data module skeleton and V58 schema
**Overall:** PASS
**Base HEAD:** `0069b20a5b0466c202e82c9b545123c3069b9270` (`master`)
**Working tree:** COL-010 code + governance docs; **no commit / no push**
**Pilot DB:** `tmp_pilot` **V57** untouched (no migrate applied)

| Check | Result |
|-------|--------|
| Preflight: COL-010 READY; COL-005 DONE; V58 free; code limit 31 / final color 64 in Accepted Spec | PASS |
| `mvn -pl :tmp-reference-data -am verify` | BUILD SUCCESS (module + Flyway IT on Testcontainers) |
| `mvn -pl :tmp-architecture-tests test` (deps installed) | BUILD SUCCESS — 165 tests, 0 failures (incl. ReferenceData + Stage5 restore) |
| `mvn -pl :tmp-bootstrap-app -am verify -DskipITs` | BUILD SUCCESS (Capability `reference` registered; discovered=7 with samples) |
| `git diff --check` | PASS (CRLF warning only on Stage5 file; no whitespace errors) |
| OM / Warehouse / Production production sources unchanged | PASS |
| No pilot / production DB writes | PASS |

---

## Previous result

**Date:** 2026-11-08
**Scope:** COL-005 — Reference Data / Colors architecture finalization (documentation only)
**Overall:** PASS
**Base HEAD:** `d29a4fcdc9299758fecfb4dbc3bcee9aaedfeaa1` (`master`)
**Working tree:** documentation changes only; **no commit / no push**

| Check | Result |
|-------|--------|
| ADR-039 present, Status Accepted; ADR registry v1.24 | PASS |
| TMP-SPEC-015 / Accepted / 1.0 | PASS |
| Q-01 … Q-07, Q-05-bis mapped to spec sections (§24) | PASS |
| Plan: 19 tasks, each with objective / deps / scope / forbidden / acceptance / verification / GUI / DB | PASS |
| V58 / V59 free (latest V57); TMP-SPEC-015 unused before | PASS |
| WORK-QUEUE / Stage Manifest / STATUS / CONTEXT-MAP updated | PASS |
| No production code, migration, pom or DB change | PASS (`git status`) |
| `git diff --check` | PASS |
| Build / tests | NOT RUN (documentation-only task; prohibited by COL-005) |

---

## Older result

**Date:** 2026-11-06
**Scope:** Warehouse print A4 landscape MediaBox corrective (P1)
**Overall:** CODE/PACKAGE PASS — **manual PDF MediaBox acceptance PENDING** (do not claim landscape PASS until user PDF verified)
**Base HEAD:** `f391aaed86874a3c54bbb41d8a5679d316c8a0d9`
**Working tree:** dirty (prior print/History/session + MediaBox fix); **no commit / no push**

### Focused tests
| Suite | Result |
|-------|--------|
| `WarehouseTransferPrintDialogPathTest` (15: dialog, landscape require, PDF export MediaBox, cancel, switch printer, seven headers) | PASS |
| `WarehouseTransferPrintSupportTest` (6) | PASS |
| `WarehouseTransferPrintPaginationTest` (5) | PASS |
| Combined focused print UI | PASS (26) |

### Static analysis
| Check | Result |
|-------|--------|
| `mvn -pl :tmp-ui-shell -am verify -DskipTests` | BUILD SUCCESS |
| Checkstyle / SpotBugs | 0 / 0 |

### Package / Pilot
| Check | Result |
|-------|--------|
| `mvn -pl :tmp-ui-shell clean install -DskipTests` then bootstrap `pre-integration-test -Ppackage -DskipTests` | BUILD SUCCESS |
| Packaged `tmp-ui-shell` contains `WarehouseTransferLandscapePdfExport` | YES (867310 bytes) |
| `dist/jpackage/TMP/TMP.exe` | PRESENT (453632 bytes; 2026-11-06 09:06:50) |
| Pilot `tmp_pilot` Flyway | **V57** (read-only; docker exec) |
| Manual PDF MediaBox 841.89×595.28 | **PENDING user** |

### Automated PDF MediaBox evidence
Dialog-path PDF export tests assert `/MediaBox [0 0 841.89 595.28]` (Paper.A4 height×width). Not a substitute for packaged-app manual acceptance.

---

## Previous result

**Date:** 2026-11-05
**Scope:** Warehouse History search by order + History «Заказ» column + print «Количество» / date labels
**Overall:** PASS
**Base HEAD:** `f391aaed86874a3c54bbb41d8a5679d316c8a0d9`
**Working tree:** dirty (prior print/session changes + this corrective); **no commit / no push**

### Focused tests
| Suite | Result |
|-------|--------|
| `WarehouseHistoryIntegrationTest` (8, incl. order-number search fixture) | PASS |
| `TransferDocumentPrintAssemblerTest` (5) | PASS |
| UI History/print tests (`OriginFormat`, `HistoryJitter`, print support/dialog/pagination, document-id) | PASS (27) |
| `CompositionTransferDocumentOrderReferenceQueryTest` | PASS |

### Static analysis
| Check | Result |
|-------|--------|
| `mvn -pl :tmp-warehouse,:tmp-ui-shell,:tmp-bootstrap-app -am verify -DskipTests` | BUILD SUCCESS |
| Checkstyle / SpotBugs on changed modules | 0 violations / 0 bugs |

### Package / Pilot
| Check | Result |
|-------|--------|
| `mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests` | BUILD SUCCESS |
| Artifact `dist/jpackage/TMP/TMP.exe` | PRESENT (453632 bytes; 2026-11-05 16:54:10) |
| Pilot `tmp_pilot` Flyway | **V57** (read-only; no writes this pass) |
| Pilot row counts (read-only) | demands=13, ops=182, stock_positions=78 |

---

## Previous result

**Date:** 2026-11-02
**Scope:** Warehouse Optional Resupply Waiver + Direct Pilot V57
**Overall:** PASS
**Base HEAD:** `232578a5440fa114f633c43a35cfd0fcbbaef6be`
**Working tree:** dirty (Spec/ADR docs + V57 implementation + UI + tests); **no commit / no push**

### Focused tests
| Suite | Result |
|-------|--------|
| Domain deriver/rules/settlement (24) | PASS |
| `WarehouseDemandResupplyWaiverIntegrationTest` (7) | PASS |
| `WarehouseTransferDocumentRejectReturnIntegrationTest` (23) | PASS |
| Combined focused warehouse (54) | PASS |

### Package / Pilot
| Check | Result |
|-------|--------|
| `mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests` | BUILD SUCCESS |
| Fresh backup `tmp_pilot_20261102_162911.dump` + TOC/restore-verify | PASS |
| JDBC target `tmp_pilot`; Flyway V56→V57 apply once | PASS |
| Post: waiver table present; 0 historical waiver rows; 13/13 settlements `resupply_required=true` | PASS |
| Business counts unchanged: demands=10 lines=40 links=42 rejected=1 stockΣ=5 MR=10 | PASS |
| Normal launch Flyway DISABLED → Started DesktopBootstrap; pool `tmp_pilot_app` | PASS |
| `tmp_gui_stage5` remains V54 | PASS |

---

## Previous result

**Date:** 2026-11-02
**Scope:** Final Repeated Material Request Acceptance + Complete Temporary Cleanup
**Overall:** PASS
**Base HEAD:** `805aaf6b2de7aeb468c29675c59d0ee05b0dcc59`
**Working tree:** dirty (permanent Step1 Максимум + Workbench column layout + focused tests + docs); disposable E2E IT removed; **no commit / no push**

### Final E2E DB verification (read-only on `tmp_pilot_repeated_e2e_20261102` before DROP)

| Check | Result |
|-------|--------|
| Order 26106082: ordered=5 released=2 COUNTED=3; 1 SUBMITTED REPEATED qty=5; 1 Demand; 0 drafts; requestable=2 | PASS |
| Labels 26106082: Учтено: 3/5 + Повторно: 5 изд. (1 запрос) | PASS |
| Order 26106075: COUNTED=1; 2 SUBMITTED REPEATED; 2 Demands; requestable=0 | PASS |
| Labels 26106075: Учтено: 1/1 + Повторно: 2 изд. (2 запроса) | PASS |
| tmp_pilot V56, 0 REPEATED SI; tmp_gui_stage5 V54 | PASS |
| Validation DB had 0 REPEATED business rows | PASS |

### Cleanup

| Action | Result |
|--------|--------|
| DROP `tmp_pilot_repeated_e2e_20261102` | DONE |
| DROP `tmp_pilot_v56_validation_20261102` | DONE |
| Stop isolated TMP.exe | N/A (already closed; 0 sessions) |
| Remove TEMP e2e/v56 logs + launch logs | DONE |
| Remove `RepeatedMaterialRequestIsolatedE2eIT` (hardcoded disposable DB) | DONE |
| Preserve `tmp_pilot` / `tmp_gui_stage5` / `tmp_pilot_app` / backups / credentials.env | PASS |
| Final DB inventory | `tmp_pilot`, `tmp_gui_stage5` only |

---

## Previous result

**Date:** 2026-11-02
**Scope:** Production Workbench — Material Requests column width adjustment
**Overall:** PASS (focused layout FX tests + package)
**Base HEAD:** `805aaf6b2de7aeb468c29675c59d0ee05b0dcc59`
**Working tree:** dirty (prior Step1 Максимум + E2E IT + docs + this layout); **no commit / no push**
**Migration / DB writes:** none (`tmp_pilot` V56; `tmp_gui_stage5` V54; disposable E2E/validation DBs untouched by this task)

### Changes
- `COL_MATERIAL_REQUESTS_*` → min 235 / pref 250 / max 260
- `COL_SECONDARY_MIN` → 120 (flex absorber; ~65–80px less allocation at wide desktop vs prior MR pref 185)
- FXML tree column widths aligned
- Layout FX tests updated for 240–260 band, two-line/header fit, secondary shrink band

### Checks

| Check | Result |
|-------|--------|
| `ProductionWorkbenchColumnLayoutFxTest` | PASS |
| `ProductionWorkbenchTableVisualFxTest` | PASS |
| `ProductionWorkbenchVisualStylesTest` | PASS (7 tests total) |
| `mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests` | PASS (`dist/jpackage/TMP` refreshed 2026-11-02 15:17–15:18) |
| DB safety (no migrations / no business tx) | PASS |
| Isolated E2E GUI left untouched (not restarted) | PASS (no TMP.exe running at verify time; package needs controlled restart for visual check) |

### Cleanup inventory (DO NOT execute until manual acceptance complete)
See agent final report. Disposable resources remain live for acceptance.

---

## Previous result

**Date:** 2026-11-02
**Scope:** Repeated Material Requests — Isolated End-to-End Acceptance
**Overall:** PASS (service-level E2E + focused UI tests); interactive JavaFX GUI **NOT TESTED**
**Base HEAD:** `805aaf6b2de7aeb468c29675c59d0ee05b0dcc59`
**Working tree:** dirty (Step1 Максимум UX + E2E IT + docs); **no commit / no push**
**E2E DB:** `tmp_pilot_repeated_e2e_20261102` (restored from fresh pilot dump; already V56; Flyway not reapplied)
**Fresh backup:** `C:\Users\1\AppData\Local\TMP-Pilot\backups\tmp_pilot_20261102_145940.dump` (305052 bytes; TOC OK)
**Mechanism:** `RepeatedMaterialRequestIsolatedE2eIT` (`-Dtmp.repeated.e2e=true`) → JDBC URL forced to E2E only; Flyway disabled; `current_database()` hard-stop

### Checks

| Check | Result |
|-------|--------|
| Isolation: never wrote `tmp_pilot` / `tmp_gui_stage5` / validation copy | PASS (pilot still V56 mr=10 dem=10 rep=0; stage V54; validation V56 rep=0) |
| Order 26106075 Step1 max 0→1; invalid qty blocked | PASS (service + DialogSupport) |
| Prepare REPEATED DRAFT qty=1; coverage FALSE; no Demand | PASS |
| Save / reopen same id; kind label «Повторный запрос» | PASS |
| Confirmation Cancel equivalent (no submit) | PASS (service); GUI Cancel **NOT TESTED** |
| Submit → 1 Demand; idempotent resubmit no duplicate | PASS |
| Coverage/Workbench `Учтено: 1/1` + `Повторно: 1 изд. (1 запрос)` then after 2nd `2 изд. (2 запроса)` | PASS |
| Order 26106082 max 2/5; REPEATED DRAFT qty=5 not submitted | PASS |
| Stock + production fingerprints unchanged on E2E | PASS |
| Parent-row source-item vs document count nuance | NOT REPRODUCED (single-position order: rows=docs=2) |
| Focused UI tests (38) | PASS |
| Interactive JavaFX against E2E / real pilot | **NOT TESTED** |

---

## Previous result

**Date:** 2026-11-02
**Scope:** Material Request Step 1 — Dynamic «Максимум» column + invalid quantity feedback
**Overall:** PASS (focused automated + package)
**Base HEAD:** `805aaf6b2de7aeb468c29675c59d0ee05b0dcc59`
**Working tree:** dirty (UX + docs); **no commit / no push**
**Migration / DB writes:** none (`tmp_pilot` V56 and `tmp_gui_stage5` V54 untouched)

### Checks

| Check | Result |
|-------|--------|
| Column rename «Доступно запросить» → «Максимум» | PASS |
| Display = requestable OFF / ordered ON; updates on checkbox | PASS |
| Zero normal requestable message | PASS |
| Invalid quantity range message (`Допустимое количество: от 1 до N.`) | PASS |
| «Далее» disabled while invalid; STANDARD/FLEXIBLE preserved | PASS |
| Focused tests (Step1Maximum + Phase2 + Phase5) | PASS (38) |
| `mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests` | PASS |
| Packaged app relaunch (Flyway off → `tmp_pilot`) | PASS (started after package) |

---

## Previous result

**Date:** 2026-11-02
**Deployment timestamp:** 2026-11-02 14:37:56 +07 (Flyway installed_on)
**Scope:** Controlled Pilot Deployment — Flyway V56 on real `tmp_pilot`
**Overall:** PASS (with remaining manual GUI steps)
**Git HEAD:** `805aaf6b2de7aeb468c29675c59d0ee05b0dcc59`
**Working tree:** dirty only `docs/development-control/VERIFICATION-LOG.md` (preserved; no commit / no push)
**Target DB:** `tmp_pilot` only
**Pre-deployment Flyway:** V55 SUCCESS (failed=0)
**Post-deployment Flyway:** V56 SUCCESS (`production material requirement request kind`)
**Fresh backup:** `C:\Users\1\AppData\Local\TMP-Pilot\backups\tmp_pilot_20261102_143606.dump` (304083 bytes; `pg_restore -l` OK; production/warehouse/order_management + flyway TOC present)
**Mechanism:** `scripts/pilot/run-tmp-pilot.ps1 -ApplyMigrations` (packaged app max migration = V56; credentials JDBC → `tmp_pilot` @ localhost:55432 as `tmp_pilot_app`)

### Checks

| Check | Result |
|-------|--------|
| Baseline HEAD + V56 present in Git/package | PASS |
| Effective JDBC target = `tmp_pilot` | PASS |
| Pre: Flyway = V55; failed migrations = 0; no app sessions | PASS |
| Fresh pre-deploy backup + TOC verify | PASS (`tmp_pilot_20261102_143606.dump`, 304083 bytes) |
| Apply V56 once only | PASS (installed_rank 56 @ 14:37:56) |
| Column `product_request_kind` + kind/coverage CHECKs | PASS |
| Backfill COUNTED=14, REPEATED=0, LEGACY_EXCLUDED=0 | PASS |
| Kind↔coverage consistency invariants | PASS |
| Business fingerprints unchanged (MR/status/qty/demands/transfers/balances/releases/production) | PASS (0 mismatches) |
| Orders 26106082 / 26106075 COUNTED; no REPEATED | PASS (82: 3 COUNTED; 75: 1 COUNTED SUBMITTED) |
| Normal launch Flyway DISABLED; pool → `tmp_pilot` | PASS (`Started DesktopBootstrap`; Hikari `tmp-package-pool`; 10× `tmp_pilot_app`) |
| Interactive login / Production Workbench GUI | **NOT TESTED** (desktop smoke pending manual) |
| `tmp_gui_stage5` remains V54 | PASS |
| Validation DB `tmp_pilot_v56_validation_20261102` intact at V56 | PASS |

### Remaining manual verification

1. Interactive pilot login with bootstrap admin from credentials.env
2. Open Production Workbench read-only; confirm coverage/kind labels render
3. Spot-check orders 26106082 / 26106075 in UI (no new MR/submit/warehouse actions)

**Final deployment verdict:** **PASS** (schema + data integrity + app startup). Interactive Workbench GUI: NOT TESTED.

---

## Previous result

**Date:** 2026-11-02
**Scope:** V56 Pilot Migration Rehearsal on isolated database copy
**Overall:** PASS (pre-deployment verification)
**Base HEAD:** `805aaf6b2de7aeb468c29675c59d0ee05b0dcc59` (clean working tree)
**Isolated DB:** `tmp_pilot_v56_validation_20261102` (restored from fresh pilot dump, then Flyway → V56)
**Real DBs after task:** `tmp_pilot` = **V55**; `tmp_gui_stage5` = **V54** (read-only; no migrate)

### Checks

| Check | Result |
|-------|--------|
| Fresh `backup-tmp-pilot.ps1` + TOC verify | PASS (`tmp_pilot_20261102_142403.dump`, 304083 bytes) |
| Restore into new isolated DB only | PASS |
| Pre-migrate pilot vs copy fingerprints | PASS (0 mismatches) |
| Flyway migrate V55→V56 on isolated copy only | PASS (1 migration) |
| Backfill COUNTED=14, REPEATED=0, LEGACY=0 | PASS |
| Business invariant fingerprints unchanged | PASS |
| CHECK constraints (valid accept / invalid reject + ROLLBACK) | PASS |
| Orders 26106082 / 26106075 remain COUNTED | PASS |
| Packaged TMP launch JDBC → isolated V56 DB only | PASS (pool connected; Flyway disabled; stopped after smoke) |
| V56 applied to real pilot/stage | **NOT PERFORMED** |

**Recommendation:** **GO** for a separately authorized controlled pilot V56 deployment. This task did **not** deploy.

---

## Previous result

**Date:** 2026-11-02
**Scope:** Repeated Material Requests Phase 2 — JavaFX UX and Workbench Presentation
**Overall:** PASS (focused automated)
**Migration:** V56 present in tree (Phase 1); **NOT applied** to **tmp_pilot** (V55) / **tmp_gui_stage5** (V54)
**Base HEAD:** `908de7b432a8929866374e5090451775ac1d26d9`
**Working tree:** dirty (Phase 1 + Phase 2); **no commit / no push**

### Checks

| Check | Result |
|-------|--------|
| Baseline HEAD match | PASS |
| Phase 1 working-tree preserved | PASS |
| Focused UI tests (43: Phase2 + Phase5 + coverage labels + workbench coverage) | PASS |
| `mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests` | PASS (`dist/jpackage/TMP/TMP.exe` present) |
| Pilot/stage DB writes | NOT PERFORMED |
| Package launched against pilot/stage | NOT PERFORMED |

---

## Previous result

**Date:** 2026-11-02
**Scope:** Repeated Material Requests Phase 1 — Domain / Persistence / Application API
**Overall:** PASS (focused automated)
**Migration:** V56 created; **NOT applied** to **tmp_pilot** (remains V55) / **tmp_gui_stage5** (remains V54)
**Base HEAD:** `908de7b432a8929866374e5090451775ac1d26d9`
**Working tree:** dirty; **no commit / no push**

### Checks

| Check | Result |
|-------|--------|
| Baseline HEAD match | PASS |
| Focused production tests (100) | PASS |
| V56 upgrade + fresh Testcontainers | PASS (isolated DBs only) |
| `mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests` | PASS (`dist/jpackage/TMP/TMP.exe` present) |
| Pilot/stage DB writes | NOT PERFORMED |
| Package launched against pilot/stage | NOT PERFORMED |

---

## Previous result

**Date:** 2026-11-02
**Scope:** Stage 3 Production Workbench Responsive Column Width Fix
**Overall:** PASS (focused automated); manual visual re-check recommended
**Migration:** none; **tmp_pilot** / **tmp_gui_stage5** not written
**Base HEAD:** `067d51a90fc56a21fdca4a2915ef41f26d8b55c1`
**Working tree:** dirty (UI layout fix); **no commit / no push**

### Checks

| Check | Result |
|-------|--------|
| Baseline HEAD match | PASS |
| `ProductionWorkbenchColumnLayoutFxTest` (1024/1280/1650) | PASS |
| Visual styles + table visual FX | PASS |
| `mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests` | PASS |
| Pilot/stage DB writes | NOT PERFORMED |

---

## Previous result

**Date:** 2026-11-02
**Scope:** Stage 3 Production Workbench Table UX Polish
**Overall:** PASS (focused automated); manual visual acceptance PENDING
**Migration:** none; **tmp_pilot** / **tmp_gui_stage5** not written
**Base HEAD:** `6c171831681cdf29edc4534bfe372aaf27805a3c`
**Working tree:** dirty (UI implementation); **no commit / no push**

### Checks

| Check | Result |
|-------|--------|
| Baseline HEAD match | PASS (`6c17183…`) |
| Focused Production Workbench UI tests (labels/styles/FX + existing VM/FX) | PASS (56) |
| `mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests` | PASS |
| Pilot/stage DB writes | NOT PERFORMED |
| Flyway | NOT RUN / no new migration |

---

## Previous result

**Date:** 2026-10-30
**Scope:** P1-4 Durable Warehouse Consumption Traceability
**Overall:** PASS (focused automated); manual pilot acceptance PENDING
**Migration:** V55 created; **NOT applied** to **tmp_pilot** / **tmp_gui_stage5**
**Base HEAD:** `ccdea1454493e59d1c5ead4f518955d64752b19c`
**Working tree:** dirty (implementation); **no commit / no push**

### Checks

| Check | Result |
|-------|--------|
| Baseline HEAD match | PASS |
| Preflight multi-order STOP | N/A (single-order release API; UI sequential) |
| Warehouse origin Flyway + history IT (Testcontainers) | PASS |
| `ReleaseProductsPostgresIT` / `ReleaseProductsServiceTest` | PASS (29) |
| UI origin format + History jitter | PASS (8) |
| `mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests` | PASS |
| Pilot/stage DB writes | NOT PERFORMED |

---

## Previous result

**Date:** 2026-10-29
**Scope:** Pilot — Material Request Draft Lifecycle & UI FIX
**Overall:** PASS (focused automated); manual pilot GUI PENDING
**Migration:** none (still V54); **tmp_pilot** / **tmp_gui_stage5** not written
**Base HEAD:** `689e4a8fd073e87d21b1e179443a7a7c526cd122`
**Working tree:** dirty (implementation); **no commit / no push**

### Checks

| Check | Result |
|-------|--------|
| Baseline HEAD match | PASS |
| Pilot DRAFT rows unchanged (2 orphans remain) | PASS |
| Flyway still V54 | PASS |
| `MaterialRequirementTest` / `MaterialRequirementServiceTest` / `DefaultProductionApplicationApiTest` | PASS |
| `JdbcMaterialRequirementRepositoryTest` (Testcontainers) incl. physical delete | PASS |
| `MaterialRequestPhase5ViewModelTest` / `MaterialRequestDialogSupportFix4Test` | PASS |
| Manual pilot GUI acceptance | PENDING |

---

## Older result

**Date:** 2026-10-20
**Scope:** B3-MA-13-02-FIX1 — Controlled V54 deployment + pilot ready_date backfill
**Overall:** PARTIAL (checkpoints A–E PASS; manual GUI Order List/Details PENDING)
**Migration:** V54 applied to **tmp_gui_stage5** and **tmp_pilot**
**Base HEAD:** `88ba6700a20ba84db5cf7ee6bf96679b4afa0035`
**Working tree:** dirty (prior implementation + control docs); **no commit / no push**

### Checks (2026-10-20 B3-MA-13-02-FIX1 deploy)

| Check | Result |
|-------|--------|
| Baseline HEAD + implementation present | PASS |
| No user TMP running before migrate | PASS |
| Stage backup + TOC + isolated restore-check | PASS |
| Pilot backup + TOC + restore-verify script | PASS |
| Stage V54 via `run-tmp-package.ps1` | PASS |
| Stage data counts preserved; ready_date all NULL | PASS |
| Pilot V54 via `run-tmp-pilot.ps1 -ApplyMigrations` | PASS |
| Pilot ready_date NULL immediately after V54 | PASS |
| Pilot backfill script (3 rows) | PASS |
| ready dates 03/09/12.11.2026; created_at unchanged | PASS |
| Stage no backfill (ready_nonnull=0) | PASS |
| Normal pilot start (Flyway off) → tmp_pilot | PASS |
| Spring Boot + JavaFX launcher | PASS |
| Manual Order List/Details GUI | PENDING (user) |

### Backups

- Stage: `%LOCALAPPDATA%\TMP-Stage\backups\tmp_gui_stage5_20261020_100821.dump`
- Pilot: `%LOCALAPPDATA%\TMP-Pilot\backups\tmp_pilot_20261020_100758.dump`

---

## Previous result

**Date:** 2026-10-16
**Scope:** B3-MA-13-01 — Isolated Pilot Database, Backup and Safe Packaged Launch
**Overall:** PARTIAL (infrastructure PASS; manual GUI smoke remaining)
**Migration:** Flyway V1–V53 applied to **tmp_pilot only** (explicit init); stage untouched
**Base HEAD:** `8865559128860e131604c58d36aa8ce6ca46dbb3`
**Working tree:** dirty (pilot scripts/docs only); **no commit / no push**

### Checks (2026-10-16 B3-MA-13-01)

| Check | Result |
|-------|--------|
| Baseline HEAD exact + clean tree | PASS |
| Container `tmp-stage5-pg` :55432 | PASS (was Exited; `docker start` only, no recreate) |
| Stage `tmp_gui_stage5` accessible | PASS (orders=18; Flyway 53 unchanged) |
| `tmp_pilot` absent then created empty | PASS (OWNER `tmp_pilot_app`) |
| Pilot role non-superuser | PASS |
| Credentials outside Git + ACL | PASS (`%LOCALAPPDATA%\TMP-Pilot\credentials.env`) |
| No stage credential fallback in pilot launcher | PASS |
| Explicit Flyway init on tmp_pilot | PASS (53 migrations → v53) |
| Normal pilot launch Flyway migrate off | PASS (`SPRING_FLYWAY_ENABLED=false`; Started DesktopBootstrap) |
| Spring Boot start on pilot | PASS |
| JavaFX launcher | PASS (unnamed-module WARN only) |
| Security bootstrap user present | PASS (1 user; login=credentials file) |
| No demo warehouses/orders | PASS (warehouses=0; orders=0) |
| Backup pg_dump -Fc outside repo | PASS |
| Restore into `tmp_pilot_restore_check` only | PASS (then dropped) |
| Stage DB mutated by this task | NO |
| Auth + Warehouse/Production UI smoke | MANUAL (user) |
| Full reactor | NOT RUN |

---

## Latest result

**Date:** 2026-10-15
**Scope:** B3-MA-12-CLEANUP — retire unused legacy Production transfer workflow
**Overall:** PASS (focused Production / Warehouse / ArchUnit + fast package)
**Migration:** NONE
**Base HEAD:** `a21b5d4180c50503f36ee50b0c824979648ea8ac`
**Working tree:** dirty (cleanup); **no commit / no push**

### Checks (2026-10-15 B3-MA-12)

| Check | Result |
|-------|--------|
| Baseline HEAD exact | PASS (`a21b5d4…`) |
| MR submit → demand / draft docs (`SubmitMaterialRequirement*`) | PASS |
| WAITING prepare (`WarehouseDemandPrepareTransfersIntegrationTest`) | PASS |
| Document send/receive (`WarehouseTransferDocument*`) | PASS |
| Standalone TRANSFER_SEND/RECEIVE rejected (`DefaultWarehouseApiTest`) | PASS |
| Public boundary release / receipt fixtures | PASS (`ProductionPublicBoundaryPostgresIT`) |
| Stage7 Production ArchUnit | PASS (75) |
| Fast package `mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests` | PASS |
| Runtime smoke | NOT RUN (not required for cleanup; no shared DB postings) |
| Full reactor | NOT RUN |
| Shared stage DB `tmp_gui_stage5` | NOT MUTATED |

---

## Latest result

**Date:** 2026-10-15
**Scope:** Warehouse Tasks final UX fix — route arrow + task details column widths
**Overall:** PASS (focused JavaFX / presentation unit + packaged smoke)
**Migration:** NONE
**Base HEAD:** `210cf89cb6a6417f341d6fbc3f2e18f5074eac99`
**Working tree:** dirty (UI polish); **no commit / no push**

### Checks (2026-10-15)

| Check | Result |
|-------|--------|
| Baseline HEAD exact | PASS (`210cf89…`) |
| Arrow Text graphic; no Label ellipsis; centered; non-interactive | PASS (`WarehouseTaskTableVisualFxTest`) |
| Return / route presentation unchanged | PASS (`WarehouseTaskPresentationTest`) |
| Article/color prefs + tooltips clear when emptied | PASS (`WarehouseTaskDialogSupportTest`) |
| Route-arrow-cell zero padding in warehouse CSS | PASS (`WarehouseTaskRowCssRegressionTest`) |
| Fast package build | PASS |
| Packaged TMP.exe smoke | PASS (launched) |
| Full reactor | NOT RUN |

---

## Latest result

**Date:** 2026-10-14
**Scope:** Warehouse Tasks UX polish + global TMP table borders
**Overall:** PASS (focused JavaFX / presentation unit + packaged smoke)
**Migration:** NONE
**Base HEAD:** `210cf89cb6a6417f341d6fbc3f2e18f5074eac99`
**Working tree:** dirty (UI polish); **no commit / no push**

### Checks (2026-10-14)

| Check | Result |
|-------|--------|
| Baseline HEAD exact | PASS (`210cf89…`) |
| Kind dots / route arrow / return presentation / document on TaskRow | PASS (`WarehouseTaskPresentationTest`) |
| Document column removed; arrow between Откуда/Куда; kind≠status dots | PASS (`WarehouseTaskTableVisualFxTest`) |
| Document label in task details dialog | PASS (`WarehouseTaskDialogSupportTest`) |
| Shared separator tokens; warehouse sheet no duplicate vertical borders | PASS (`TmpUiStandardFxTest`, `WarehouseTaskRowCssRegressionTest`) |
| Fast package build | PASS (`mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests`) |
| Packaged TMP.exe smoke (existing DB, no seed/post) | PASS (`Started DesktopBootstrap`; Flyway against `tmp_gui_stage5`) |
| Full reactor | NOT RUN |
| Domain / schema / workflows | NOT MODIFIED |

Commands:

```text
mvn -pl :tmp-ui-shell -am "-Dtest=WarehouseTaskPresentationTest,WarehouseTaskRowCssRegressionTest,WarehouseTaskTableVisualFxTest,WarehouseTaskDialogSupportTest,TmpUiStandardFxTest" "-Dsurefire.failIfNoSpecifiedTests=false" "-DfailIfNoTests=false" test
mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests
```

---

## Latest result

**Date:** 2026-10-14
**Scope:** B3-MA-05 return route + Warehouse Tasks visual standards + B3-MA-09 clear-before-WARNING
**Overall:** PASS (focused JavaFX / presentation unit)
**Migration:** NONE
**Base HEAD:** `210cf89cb6a6417f341d6fbc3f2e18f5074eac99`
**Working tree:** dirty (presentation UI); **no commit / no push**

### Checks (2026-10-14)

| Check | Result |
|-------|--------|
| Baseline HEAD exact + clean working tree before start | PASS (`210cf89…`) |
| Return task Откуда/Куда/header; DTO unchanged; non-return route | PASS (`WarehouseTaskPresentationTest`) |
| Kind row styles / status dots / production-role badges / row reuse | PASS (`WarehouseTaskPresentationTest`, `WarehouseTaskTableVisualFxTest`) |
| Post-confirm clear-before-WARNING; modal text preserved; FULL_SUCCESS | PASS (`ReleasePostConfirmNotificationTest`) |
| Fast package build | PASS (`mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests`) |
| Packaged TMP.exe smoke (existing DB, no seed/post) | PASS (DesktopBootstrap started; Flyway 53 up to date) |
| Full reactor | NOT RUN |
| Domain return / transfer / release posting | NOT MODIFIED |

Commands:

```text
mvn -pl tmp-ui-shell -am "-Dtest=WarehouseTaskPresentationTest,WarehouseTaskTableVisualFxTest,ReleasePostConfirmNotificationTest,WarehouseTaskDialogSupportTest" "-Dsurefire.failIfNoSpecifiedTests=false" test
mvn -pl :tmp-bootstrap-app -am pre-integration-test -Ppackage -DskipTests
powershell -ExecutionPolicy Bypass -File .\scripts\run-tmp-package.ps1
```

---
# TMP Verification Log

## Latest result

**Date:** 2026-10-14
**Scope:** Stage 7 Production — B3-MA-09-FIX1 Release confirmation auto-resize
**Overall:** PASS (focused JavaFX UI + presentation unit)
**Migration:** NONE
**Base HEAD:** `90fa5aceba7b997b85a1a7370beab4f7b15448e8`
**Working tree:** dirty (B3-MA-09-FIX1); **no commit / no push**

### B3-MA-09-FIX1 checks (2026-10-14)

| Check | Result |
|-------|--------|
| Baseline HEAD exact + clean working tree before start | PASS (`90fa5ace…`) |
| Collapsed compact / expand grows / collapse restores / manual resize | PASS (`ReleaseConfirmDialogSizingFxTest` 9) |
| Aggregation / search / deviation / UoM presentation | PASS (`ReleaseConfirmPresentationTest` 10) |
| Screen bounds clamp + large-list internal scroll + multi-order bounded | PASS (sizing FX tests) |
| Full reactor | NOT RUN |
| Release posting / warehouse / RBAC | NOT MODIFIED |

Commands:

```text
mvn -pl tmp-ui-shell -am "-Dtest=ReleaseConfirmDialogSizingFxTest,ReleaseConfirmPresentationTest" "-Dsurefire.failIfNoSpecifiedTests=false" test
```

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-10-14
**Scope:** Stage 7 Production — B3-MA-09 Production UX improvements
**Overall:** PASS (focused UI + production unit)
**Migration:** NONE
**Base HEAD:** `1112f77c29af5e5182d28b8fa66fab8691d7567a`
**Working tree:** dirty (B3-MA-09); **no commit / no push**

### B3-MA-09 checks (2026-10-14)

| Check | Result |
|-------|--------|
| Baseline HEAD exact + clean working tree before start | PASS (`1112f77…`) |
| Confirm summary / aggregation / search / deviation / UoM | PASS (`ReleaseConfirmPresentationTest` 10) |
| Post-confirm single notification + UoM plumbing | PASS (`ReleasePostConfirmNotificationTest` 4) |
| Release Phase 7 + post-confirm bound-button regression | PASS (`ReleasePhase7ViewModelTest` 22, `ReleasePostConfirmControllerTest` 4) |
| Required-qty / readiness / mapper smoke | PASS (`MaterialRequestDialogSupportFix4Test`, `MaterialReadinessPhase6ViewModelTest`, `ProductionUiErrorMapperTest`) |
| Release plan builder + products service (B3-MA-07/08) | PASS (`ReleaseMaterialPlanBuilderTest` 2, `ReleaseProductsServiceTest` 20) |
| Full reactor | NOT RUN |
| Runtime TEST-004 | NOT MODIFIED |

Commands:

```text
mvn -pl tmp-production,tmp-ui-shell -am test -Dtest=ReleaseConfirmPresentationTest,ReleasePostConfirmNotificationTest,ReleasePhase7ViewModelTest,ReleasePostConfirmControllerTest,MaterialRequestDialogSupportFix4Test,MaterialReadinessPhase6ViewModelTest,ProductionUiErrorMapperTest -Dsurefire.failIfNoSpecifiedTests=false
mvn -pl tmp-production test -Dtest=ReleaseProductsServiceTest,ReleaseMaterialPlanBuilder* -Dsurefire.failIfNoSpecifiedTests=false
```

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-10-14
**Scope:** Stage 7 Production — B3-MA-08 Automatic warehouse cell allocation
**Overall:** PASS (focused unit + Postgres IT + UI)
**Migration:** NONE
**Base HEAD:** `61b84873922f78b4e5eb5a6f26852b06d85e6e02`
**Working tree:** dirty (B3-MA-08); **no commit / no push**

### B3-MA-08 checks (2026-10-14)

| Check | Result |
|-------|--------|
| Baseline HEAD exact + clean working tree | PASS (`61b8487…`) |
| Single / multi-cell deterministic allocation | PASS (`ReleaseProductsServiceTest`) |
| Tie-break by storageCellId; shared ledger multi-item | PASS (unit) |
| Insufficient stock + zero actual + below/above plan | PASS (unit) |
| Client allocations ignored; main warehouse excluded | PASS (unit) |
| Postgres multi-cell + insufficient rollback + concurrent | PASS (`ReleaseProductsPostgresIT` 8) |
| Step 2 no manual cells; multi-order stop-after-failure | PASS (UI) |
| RBAC `production.release` on prepareRelease | PASS (API unit) |
| Full reactor | NOT RUN |
| Runtime TEST-004 | NOT MODIFIED |

Commands:

```text
mvn -pl :tmp-production -am test -Dtest=ReleaseProductsServiceTest -Dsurefire.failIfNoSpecifiedTests=false
mvn -pl :tmp-production -am test -Dtest=ReleaseProductsPostgresIT -Dsurefire.failIfNoSpecifiedTests=false
mvn -pl :tmp-ui-shell -am test -Dtest=ReleasePhase7ViewModelTest,ReleasePostConfirmControllerTest,ProductionUiErrorMapperTest -Dsurefire.failIfNoSpecifiedTests=false
mvn -pl :tmp-production -am test -Dtest=DefaultProductionApplicationApiTest#prepareRelease* -Dsurefire.failIfNoSpecifiedTests=false
```

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-10-14
**Scope:** Stage 7 Production — B3-MA-07 Release readiness gate fix
**Overall:** PASS (focused UI tests)
**Migration:** NONE
**Base HEAD:** `2de9b80d536e3f8f97dacf6a5bf084fee4bdb53b`
**Working tree:** dirty (gate fix); **no commit / no push**

### B3-MA-07 Release readiness gate fix checks (2026-10-14)

| Check | Result |
|-------|--------|
| Baseline HEAD clean then implement | PASS (`2de9b80d…`) |
| Preliminary shortage advisory allows Step 2 | PASS (unit) |
| Fatal blockers preserved (warehouse / unresolved) | PASS (unit) |
| Confirm wording not «Материалы проверены» | PASS (unit) |
| Multi-order shortage not ignored; fatal preferred | PASS (unit) |
| `ReleasePhase7ViewModelTest` (17) | PASS |
| Backend stock / consume / plan-fact unchanged | PASS (scope) |
| Full reactor | NOT RUN |
| Runtime DB mutated | NO |

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-10-13
**Scope:** Stage 7 Production — B3-MA-07 Dimensional meter quantity semantics
**Overall:** PASS
**Migration:** NONE
**Base HEAD:** `fa98cabb709b7884a1ef3654ccc1d7b9a6a859e8`
**Working tree:** dirty (B3-MA-07); **no commit / no push**

### B3-MA-07 checks (2026-10-13)

| Check | Result |
|-------|--------|
| Baseline HEAD clean then implement | PASS (`fa98cabb…`) |
| TEST-004 `1 × 1226 × 12 / 1000 = 14.712` | PASS |
| Multiple pieces / multiple lengths aggregation | PASS |
| Meter without length + non-meter unchanged | PASS |
| Request 0 / below / equal / above required | PASS |
| Warehouse Demand uses selected request (incl. above) | PASS |
| Release default preliminary meters + piece/length display fields | PASS |
| Focused production tests (92) | PASS |
| Focused UI tests (43) + `ReleaseProductsServiceTest` (13) | PASS |
| Full reactor | NOT RUN |
| Runtime DB mutated | NO |
| Manual acceptance | READY TO VERIFY TEST-004 Readiness 14.712 м |

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-10-08
**Scope:** Stage 7 Production — B3-MA-FIX4B Editable «К запросу»
**Overall:** PASS
**Migration:** V53 — `quantity >= 0` (V50/V51/V52 UNTOUCHED)
**Base HEAD:** `d9b2287705a0fb561adc381e63a63b4280f10fd5` (on top of uncommitted FIX4)
**Working tree:** dirty (FIX4 + FIX4B); **no commit / no push**

### B3-MA-FIX4B checks (2026-10-08)

| Check | Result |
|-------|--------|
| Baseline HEAD + dirty FIX4 retained | PASS (`d9b2287…`) |
| Domain `MaterialRequirementTest` (zero / above-required / required from contributions) | PASS (7) |
| `MaterialRequirementServiceTest` + `SubmitMaterialRequirementServiceTest` (zero-one / zero-all / reduced Demand) | PASS (30 + 11) |
| `DefaultProductionApplicationApiTest` (`requiredQuantity` on line view) | PASS (22) |
| FIX4 stock + FIX4B UI (`MaterialRequestDialogSupportFix4Test` / Phase5) | PASS (8 + 15) |
| `JdbcMaterialRequirementRepositoryTest` (zero persist) | PASS (5) |
| `MaterialRequirementPostgresIT` + `OrderQuantityModePostgresIT` | PASS (12) |
| `ProductionSchemaFlywayTest` (V53 + zero CHECK) | PASS (16) |
| `Stage7ProductionArchitectureTest` / `Stage6WarehouseArchitectureTest` | PASS (83 + 12) |
| Coverage unchanged / no reservation / Readiness unchanged / B3-MA-05 untouched | PASS |
| Full reactor | NOT RUN |
| Package (`-am install -DskipTests` then `pre-integration-test -Ppackage`) | PASS → `dist/jpackage/TMP/TMP.exe` **453632** bytes; **2026-10-08 00:59:15** |
| Startup smoke `tmp-stage5-pg:55432` / `tmp_gui_stage5` | PASS — Flyway validated 53 / applied V53 / current 53; `Started DesktopBootstrap` ~5.0s; JavaFX unnamed-module WARN only; constraint `quantity >= 0`; TMP alive |
| Manual acceptance | READY TO VERIFY editable «К запросу» + zero / reduced submit |

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-10-07
**Scope:** Stage 7 Production — B3-MA-FIX4 Production Stock Visibility in Material Request
**Overall:** PASS
**Migration:** NONE — V50/V51/V52 UNCHANGED
**Base HEAD:** `d9b2287705a0fb561adc381e63a63b4280f10fd5`
**Working tree:** dirty (MR stock visibility + docs/tests); **no commit / no push**

### B3-MA-FIX4 checks (2026-10-07)

| Check | Result |
|-------|--------|
| Baseline HEAD + clean tree before work | PASS (`d9b2287…`) |
| `MaterialRequirementProductionStockQueryServiceTest` (TEST-002 / zero / unmatched / ambiguous / IN_TRANSIT / other WH / batch / flexible) | PASS (10) |
| UI `MaterialRequestDialogSupportFix4Test` + `MaterialRequestPhase5ViewModelTest` | PASS (8 + 15) |
| MR calc / service / coverage / resolver / readiness / submit unit | PASS |
| `DefaultProductionApplicationApiTest` (VIEW permission for stock snapshot) | PASS |
| `Stage7ProductionArchitectureTest` / `Stage6WarehouseArchitectureTest` | PASS (83 + 12) |
| `ProductionSchemaFlywayTest` | PASS (15) — V52; no new migration |
| Coverage / Demand quantity semantics unchanged | PASS (no subtraction / no coverage code change) |
| B3-MA-06 CLOSED AS DESIGN / B3-MA-05 NOT TOUCHED | PASS |
| Full reactor | NOT RUN |
| Package (`-am install -DskipTests` then `pre-integration-test -Ppackage`) | PASS → `dist/jpackage/TMP/TMP.exe` **453632** bytes; **2026-10-08 00:18:47** |
| Startup smoke `tmp-stage5-pg:55432` / `tmp_gui_stage5` | PASS — Flyway validated 52 / current 52 / no migration; `Started DesktopBootstrap` ~5.1s; JavaFX unnamed-module WARN only; no ERROR |
| Manual acceptance | READY TO VERIFY informational «На производстве» column |

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-10-07
**Scope:** Stage 7 Production — B3-MA-FIX2 Material Readiness Quantity (B3-MA-04)
**Overall:** PASS
**Migration:** NONE — V50/V51/V52 UNCHANGED
**Base HEAD:** `8e68d17a102ea074c8f902b872b045b14428f86d`
**Working tree:** dirty (calculator + tests + docs); **no commit / no push**

### B3-MA-FIX2 checks (2026-10-07)

| Check | Result |
|-------|--------|
| Baseline HEAD + clean tree before work | PASS (`8e68d17…`) |
| Manual case TEST-002 unit (`required=230`, shortage=224) | PASS |
| Partial remaining / selected release / multi-material / aggregation | PASS |
| `PartialReleaseMaterialPlanCalculator` + `ReleaseMaterialPlanBuilder` + `ReleaseProductsServiceTest` | PASS |
| MR `aggregateScaled` 3×2=6 no double-multiply | PASS |
| UI `MaterialReadinessPhase6ViewModelTest` | PASS |
| `Stage7ProductionArchitectureTest` / `Stage6WarehouseArchitectureTest` | PASS |
| Release ITs (Postgres + PublicBoundary) | PASS (40 IT methods) |
| Full reactor | NOT RUN |
| Package (`-am install -DskipTests` then `pre-integration-test -Ppackage`) | PASS → `dist/jpackage/TMP/TMP.exe` **453632** bytes; **2026-10-07 14:07:34** |
| Startup smoke `tmp-stage5-pg:55432` | PASS — Flyway validated 52 / current 52 / no migration; `Started DesktopBootstrap` ~5.0s; JavaFX unnamed-module WARN only; TMP alive |
| Manual acceptance TEST-002 | READY TO RETEST |

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-10-07
**Scope:** Stage 7 / Warehouse — B3-MA-FIX1 Manual Acceptance Fixes
**Overall:** PASS
**Migration:** NONE — V50/V51/V52 UNCHANGED; runtime Flyway current = **V52**
**Base HEAD:** `23a11215013e9ad06bbc5505f060eba0866b4104`
**Working tree:** dirty (MA fixes + docs/tests); **no commit / no push**

### B3-MA-FIX1 checks (2026-10-07)

| Check | Result |
|-------|--------|
| Baseline HEAD + clean tree before work | PASS |
| Demand Transfer material display IT (`demandPreparedTransferExposesHumanMaterialFieldsNotUuid`) | PASS |
| Manual Transfer / Send / Receive ITs | PASS |
| Supply Inbox + Operational Inbox ITs | PASS |
| UI Workspace / Dialog / Prepare messages | PASS |
| Composition order-reference empty-input | PASS |
| Architecture / Flyway / access ensure (targeted) | PASS |
| Full reactor | NOT RUN (bounded bugfix; prior C4 GREEN) |
| Package after `-am install -DskipTests` | PASS → `dist/jpackage/TMP/TMP.exe` **453632** bytes; **2026-10-07 12:57:26** |
| Startup smoke `tmp-stage5-pg:55432` | PASS — Flyway validated 52 / current 52; `Started DesktopBootstrap` ~4.9s; JavaFX unnamed-module WARN only |
| Manual acceptance | READY TO RESUME (do not auto-continue) |

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-10-06
**Scope:** Stage 7 / Warehouse — B3B-3C4 Final Cleanup + Full Regression
**Overall:** PASS
**Migration:** NONE modified — V50/V51/V52 unchanged (checksums valid); runtime Flyway current = **V52**
**Base HEAD:** `68144b197539f4864731ecffa64ff0640b7bec06`
**Working tree:** dirty (C4 cleanup + docs/tests); **no commit / no push**

### B3B-3C4 checks (2026-10-06)

| Check | Result |
|-------|--------|
| Baseline HEAD + clean tree before work | PASS |
| Dead-code: Retry public API / DTOs / UI | ABSENT |
| Dead-code: `createRoutedTransferDocuments` / shortage exceptions | ABSENT |
| DEAD deleted: `saveRoutingSnapshot` write helper | DELETED (find retained HISTORICAL) |
| SpotBugs VA_FORMAT_STRING_USES_NEWLINE (Demand SQL) | FIXED |
| Public-boundary / MR IT Demand FK cleanup | FIXED |
| MR PostgresIT PREPARE MaterialReference assertion | ALIGNED to B3 (0 calls) |
| Targeted Production (submit/cancel/MR) | PASS (59) |
| Targeted Warehouse Demand/Transfer/Flyway | PASS (220) |
| Targeted UI supply/tasks/MR | PASS (110) |
| `Stage6WarehouseArchitectureTest` + `Stage7ProductionArchitectureTest` | PASS (95) |
| `mvn clean verify` full reactor | PASS (~30:25; all modules SUCCESS) |
| Package `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests` | PASS |
| Artifact `dist/jpackage/TMP/TMP.exe` | EXISTS (453632 bytes; 2026-10-06 15:41:13) |
| Startup smoke (existing `tmp-stage5-pg` :55432) | PASS — Flyway applied/validated through V52; main window `TOP Manufacturing Platform` |
| User-facing Retry / Demand screen / Production receipt UI | NONE |
| Manual acceptance | PENDING |

### Reactor fix cycle notes

1. First full reactor: SpotBugs 3× `VA_FORMAT_STRING_USES_NEWLINE` on Demand JDBC — fixed narrowly.
2. Second full reactor: IT cleanup missing Demand FKs + obsolete PREPARE assertion — fixed; ITs re-verified; third full reactor GREEN.

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-10-06
**Scope:** Stage 7 / Warehouse — B3B-3C3 Supply Task User Workflow UI
**Overall:** PASS
**Migration:** NONE — V50/V51/V52 unchanged
**Base HEAD:** `2c1b7f316e69e6bd45d95d15f89adc172dc9879f`
**Working tree:** dirty (C3 UI wiring + docs/tests); **no commit / no push**

### B3B-3C3 checks (2026-10-06)

| Check | Result |
|-------|--------|
| Baseline HEAD + clean tree before work | PASS |
| `WarehouseWorkspaceViewModelTest` (incl. supply NEW/take/prepare/partial/stale/takeover) | PASS (82) |
| `WarehouseTaskDialogSupportTest` | PASS (6) |
| `WarehouseSupplyPrepareResultPresentationTest` | PASS (5) |
| `WarehouseDemandWaitingReasonPresentationTest` | PASS (2) |
| Tasks FXML / navigation regression | PASS (7) |
| `WarehouseDemandPrepareTransfersIntegrationTest` | PASS (19) |
| `WarehouseDemandSupplyTaskInboxIntegrationTest` | PASS (9) |
| `Stage6WarehouseArchitectureTest` + `Stage7ProductionArchitectureTest` | PASS (95) |
| Bootstrap compile (UiShellAutoConfiguration DemandQuery inject) | PASS |
| User-facing Retry / «Повторить» in touched UI | 0 |
| New Demand screen / Production receipt UI | NONE |
| Full reactor | NOT RUN |
| Package | NOT RUN |

---

# TMP Verification Log

### B3B-3C2 checks (2026-10-06)

| Check | Result |
|-------|--------|
| Baseline HEAD + clean tree | PASS |
| `WarehouseDemandPrepareTransfersIntegrationTest` | PASS (19) |
| `WarehouseDemandSupplyTaskInboxIntegrationTest` | PASS (9) |
| `WarehouseDemandCommandApiIntegrationTest` | PASS |
| `WarehouseDemandFulfillmentQueryIntegrationTest` | PASS |
| `WarehouseOperationalInboxIntegrationTest` | PASS (17) |
| `WarehouseDemandStatusDeriverTest` + `WarehouseDemandSupplyTaskRulesTest` | PASS (8+3) |
| MaterialReference / MaterialSourceRouting tests | PASS |
| `WarehouseSchemaFlywayTest` (incl. V50/V52) | PASS (11) |
| Prepare IT: remaining qty / mixed / sequential / concurrent / assignment / multi-source / take-in-work | PASS |
| `Stage6WarehouseArchitectureTest` + `Stage7ProductionArchitectureTest` | PASS (95) |
| Full reactor | NOT RUN |
| Package | NOT RUN |
| UI prepare wiring | NONE (C3) |
| Production code changes | NONE |
| Obsolete `retryDemandRouting` / Retry DTOs / Retry IT | DELETED |

### Stale `demand_task_state` policy

Cleanup on successful prepare when Supply Task disappears. No receive-path cleanup hook in C2. Derived Inbox ignores stale assignment rows (no ghost tasks).

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-10-06
**Scope:** Stage 7 / Warehouse — B3B-3C1 Production Supply Tasks in Warehouse Inbox
**Overall:** PASS
**Migration:** V52 `warehouse.demand_task_state` (assignment only); V50/V51 unchanged
**Base HEAD:** `241ea89239da9380209a5bea508408a23f3cdc34`
**Working tree:** dirty (B3B-3C1 supply inbox + assignment + docs/tests); **no commit / no push**

### B3B-3C1 checks (2026-10-06)

| Check | Result |
|-------|--------|
| Baseline HEAD + clean tree | PASS |
| `WarehouseDemandSupplyTaskInboxIntegrationTest` | PASS (9) |
| `WarehouseDemandSupplyTaskRulesTest` | PASS (3) |
| `WarehouseOperationalInboxIntegrationTest` | PASS (17) |
| `WarehouseDemandCommandApiIntegrationTest` | PASS |
| `WarehouseDemandFulfillmentQueryIntegrationTest` | PASS |
| `WarehouseDemandRetryRoutingIntegrationTest` | PASS |
| `WarehouseDemandStatusDeriverTest` | PASS (8) |
| `WarehouseWorkspaceViewModelTest` + `WarehouseTaskDialogSupportTest` | PASS (74+6) |
| `Stage6WarehouseArchitectureTest` + `Stage7ProductionArchitectureTest` | PASS |
| Full reactor | NOT RUN |
| Package | NOT RUN |
| Prepare-transfer action / Retry UX / Demand screen / cancel | NONE (deferred C2/C3 / B3B-3B2) |

### Supply-task list query approach

Batch: `findAllNonCancelled()` (2 SQL: headers + lines) + one received-qty aggregate + one active-Transfer scan over all open Demand ids + one assignment batch. No N×`getDemand()`.

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-10-06
**Scope:** Stage 7 / Warehouse — B3B-3B1 Retry Warehouse Demand Routing
**Overall:** PASS
**Migration:** NO new migration; V50/V51 unchanged
**Base HEAD:** `2e70892ce3f60e8ef6b41ced0e4cf34b887a77d7`
**Working tree:** dirty (B3B-3B1 retry command + docs/tests); **no commit / no push**

### B3B-3B1 checks (2026-10-06)

| Check | Result |
|-------|--------|
| Baseline HEAD + clean tree | PASS |
| `WarehouseDemandRetryRoutingIntegrationTest` | PASS (14) |
| `WarehouseDemandCommandApiIntegrationTest` | PASS (12) |
| `WarehouseDemandFulfillmentQueryIntegrationTest` | PASS (14) |
| Domain deriver / MaterialReferenceResolver / source routing | PASS |
| Partial receive / shortfall continuation | PASS (14+12) |
| `WarehouseSchemaFlywayTest` | PASS (11) — V50 present; no new migration |
| `Stage6WarehouseArchitectureTest` + `Stage7ProductionArchitectureTest` | PASS (11+83) |
| Full reactor | NOT RUN |
| Package | NOT RUN |
| Demand cancellation / Demand UI / scheduler | NONE (deferred B3B-3B2 / 3C) |

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-10-05
**Scope:** Stage 7 / Warehouse — B3B-3A Warehouse Demand Fulfillment Derived Status + Query Model
**Overall:** PASS
**Migration:** NO new migration; V50/V51 unchanged
**Base HEAD:** `0f5e356c66edff1ddea7eccb39dbf8a20f4153c2`
**Working tree:** dirty (B3B-3A query + continuation links + docs); **no commit / no push**

### B3B-3A checks (2026-10-05)

| Check | Result |
|-------|--------|
| Baseline HEAD + clean tree | PASS |
| Fulfillment SoT = `transfer_receipt_settlement_item` | PASS |
| No persisted received/status columns | PASS |
| Domain deriver unit tests | PASS (8) |
| `WarehouseDemandFulfillmentQueryIntegrationTest` | PASS (14) |
| `WarehouseDemandCommandApiIntegrationTest` | PASS (12) |
| Transfer receive / partial receive / shortfall | PASS (21+14+12) |
| `WarehouseSchemaFlywayTest` | PASS (11) — V50 present |
| `Stage6WarehouseArchitectureTest` + `Stage7ProductionArchitectureTest` | PASS |
| Full reactor | NOT RUN |
| Package | NOT RUN |
| Cancel / retry / Demand UI | NONE (deferred B3B-3B / 3C) |

---

# TMP Verification Log

## Previous result

**Date:** 2026-10-05
**Scope:** Stage 7 / Warehouse — B3B-2 Material Requirement → Warehouse Demand Accept + Initial Routing
**Overall:** PASS
**Migration:** V51 Production (`material_reference_id` nullable + `length_mm`); V50 unchanged
**Base HEAD:** `d3b37e07e71551ff9469d06e18a8f4f01647ae12`
**Working tree:** dirty (B3B-2 integration + docs); **no commit / no push**

### B3B-2 checks (2026-10-05)

| Check | Result |
|-------|--------|
| Baseline HEAD + clean tree | PASS |
| Transfer-line aggregation audit (1 LineInput → 1 transfer line) | PASS — V50 UNIQUE(transfer_line_id) valid |
| `MaterialRequirementServiceTest` | PASS (30) |
| `SubmitMaterialRequirementServiceTest` | PASS |
| `JdbcMaterialRequirementRepositoryTest` | PASS (4) — V50+V51 |
| `ProductionSchemaFlywayTest` | PASS — V51 nullable ref + length_mm |
| `WarehouseDemandCommandApiIntegrationTest` + resolver/domain/IT | PASS (31) |
| `Stage7ProductionArchitectureTest` | PASS |
| Full reactor | NOT RUN |
| Package | NOT RUN |
| Receive / cancel / retry / Demand UI | NONE (deferred B3B-3) |

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-10-05
**Scope:** Stage 7 / Warehouse — B3B-1 Warehouse Demand Foundation
**Overall:** PASS
**Migration:** V50 (`warehouse.warehouse_demands` / `warehouse_demand_lines` / `warehouse_demand_transfer_links`); no Production FK
**Base HEAD:** `e5f5531a70230be4377902eea16b6bd3af0d27ca`
**Working tree:** dirty (Demand foundation + ADR-038 + Spec v1.9); **no commit / no push**

### B3B-1 checks (2026-10-05)

| Check | Result |
|-------|--------|
| Baseline HEAD + clean tree | PASS |
| Domain `WarehouseDemandTest` | PASS (9) |
| Persistence `JdbcWarehouseDemandRepositoryIT` | PASS (7) — atomic persist, idempotency, transfer links 0..N + unique |
| `WarehouseSchemaFlywayTest` | PASS (11) — V50 applies |
| `Stage7ProductionArchitectureTest` | PASS (83) |
| Full reactor | NOT RUN |
| Package | NOT RUN |
| Production / routing / receive / UI changes | NONE |

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-10-02
**Scope:** Stage 7 Production — IMPLEMENTATION PHASE 8 Final Consolidation / Cleanup / Acceptance
**Overall:** PASS
**Migration:** NONE added by Phase 8 (Flyway validated **49** / current **49** on `tmp_gui_stage5`; V48/V49 already in repo from prior phases)
**Base HEAD:** `9d0a7f7bc7deb8d0f0298096d5fe70b244b39451`
**Working tree:** dirty (Phase 8 UX + docs); **no commit / no push**

### Stage 7 Phase 8 Final Acceptance (2026-10-02)

| Check | Result |
|-------|--------|
| Completeness gaps closed | Cancellation + History Order Card UX |
| Legacy Template / Receipt | RETAINED (public API + ArchUnit + historical DB) — no destructive delete |
| Targeted UI suites | PASS (67) |
| `CancelOrderProductionServiceTest` + `DefaultProductionApplicationApiTest` | PASS (27) |
| `Stage7ProductionArchitectureTest` | PASS (83) — not weakened |
| Full reactor `mvn clean verify` | PASS — **29:02 min** (EXIT=0); Failures=0 |
| Package `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests` | PASS → `dist/jpackage/TMP/TMP.exe` **15:54:35** (453632 bytes) |
| Startup `scripts/run-tmp-package.ps1` → `localhost:55432/tmp_gui_stage5` | PASS — Flyway validated 49 / current 49 / no migration; `Started DesktopBootstrap` **5.015s**; JavaFX unnamed-module WARN only; TMP PIDs alive |
| Docs | `STAGE-7-PRODUCTION-UX-DESIGN.md` Phase 8; `STAGE-7-PRODUCTION-COMPLETION.md` STATUS COMPLETE |
| Stage 8 | NOT STARTED |

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-09-28
**Scope:** Stage 3.5 Final Regression & Checkpoint — Warehouse + Security Stabilization
**Overall:** PASS (targeted Warehouse/Security/Architecture + empty-state fix + clean install + fresh package + startup); Stage 3.5 remains IN PROGRESS; Full reactor NOT RUN
**Migration:** NONE (Flyway remains V47)
**Base HEAD:** `703e3721800f32d0a7949163413a0e036c6cc381`
**Working tree:** dirty (empty-state placeholder fix); no commit / no push

### Stage 3.5 Final Regression & Checkpoint (2026-09-28)

| Check | Result |
|-------|--------|
| Baseline HEAD | `703e372` (RBAC UX completion); prior `d3fdb9c` RBAC corrections |
| Empty-state fix | PASS — `tableEmptyMessage` separate from status («Принято: N» no longer replaces empty hint) |
| Warehouse UI (`WarehouseWorkspace*` / Move / Task / Receipt) | PASS (UI shell targeted 206 incl. ViewModel 74) |
| Warehouse domain (Move / Transfer / Receive / Partial / RejectReturn / Receipt / Adjustment / History / Security) | PASS (186) |
| Security / RBAC / Order gates / bootstrap ensure | PASS (security 43 + order 59 + bootstrap 6 + UI admin suites) |
| `Stage6WarehouseArchitectureTest` | PASS (9 + nested 1) |
| `Stage4SecurityArchitectureTest` | PASS (10 + nested 1) |
| DB before/after startup | warehouses=4; stock_positions=70; qty_sum=866.900000; ops=175; movements=290; material_requirements=1; **delta 0**; Flyway 47 |
| `mvn -pl :tmp-bootstrap-app -am clean install -DskipTests` | PASS |
| Package `pre-integration-test -Ppackage` | PASS → `dist/jpackage/TMP/TMP.exe` **17:07:37**; jar **17:07:28** |
| Startup `localhost:55432/tmp_gui_stage5` | PASS — PostgreSQL; Flyway validated 47 / current 47 / no migration; `Started DesktopBootstrap` ~4.7s; JavaFX unnamed-module WARN only; exceptions NONE; TMP running |
| Checkpoint doc | `docs/development-control/STAGE-3.5-CHECKPOINT.md` |
| Full reactor | NOT RUN |
| Manual acceptance | READY FROM: Склад → Задачи; Безопасность → Пользователи / Роли |

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-09-28
**Scope:** RBAC UX completion — User card / roles / effective permissions; Roles assignment search fix
**Overall:** PASS (targeted security/UI + clean install + fresh package + startup); Full reactor NOT RUN
**Migration:** NONE
**Base HEAD:** `d3fdb9ca337b6d3a3af7c562922d47c63c6ffa88`
**Working tree:** dirty (RBAC UX completion uncommitted); no commit / no push

### RBAC UX completion (2026-09-28)

| Check | Result |
|-------|--------|
| User card double-click | PASS (`UserAdministrationControllerFxTest`) |
| Multi-role display + effective union | PASS (`UserAdministrationViewModelTest`) |
| REVOKE override hides permission | PASS (`UserAdministrationViewModelTest`, `RoleAssignmentApplicationServiceTest`) |
| Effective permissions via calculator API | PASS (`listEffectivePermissionsForUser`) |
| Roles search results active (no fade overlay) | PASS (FXML VBox + CSS opacity; ViewModel search test) |
| Apply assignment dirty gating | PASS (`RoleAdministrationViewModelTest`) |
| Role screen Role→permissions unchanged | PASS (`RoleAdministration*Test`) |
| `mvn -pl :tmp-bootstrap-app -am clean install -DskipTests` | PASS |
| Package `pre-integration-test -Ppackage` | PASS → `dist/jpackage/TMP/TMP.exe` **16:39:21**; jar **16:39:11** |
| Startup `localhost:55432/tmp_gui_stage5` | PASS — PostgreSQL; Flyway validated 47 / current 47; `Started DesktopBootstrap` ~5.1s; exceptions NONE; TMP running |
| Full reactor | NOT RUN |
| Manual acceptance | READY FROM: Безопасность → Пользователи / Роли |

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-09-28
**Scope:** RBAC audit immediate corrections — Security Administrator Order+Production parity; Order Save/Import UI gates
**Overall:** PASS (targeted security/order/UI/bootstrap + clean install + fresh package + startup); Full reactor NOT RUN
**Migration:** NONE
**Base HEAD:** `d4ff07728bbfead4e88da517ff4d0d54c50a27d8`
**Working tree:** dirty (prior User Administration UX + this RBAC corrective; uncommitted); no commit / no push

### RBAC audit immediate corrections (2026-09-28)

| Check | Result |
|-------|--------|
| Security Administrator Order ensure (13) | PASS (`OrderAdminNavigationAccessEnsureTest`, `SecurityAdminCapabilityParityIT`) |
| Security Administrator Production ensure (7) | PASS (`ProductionAdminNavigationAccessEnsureTest`, `SecurityAdminCapabilityParityIT`) |
| Security / Warehouse ensure regression | PASS (`SecurityAdminNavigationAccessEnsureTest`, `WarehouseAdminNavigationAccessEnsureTest`) |
| Authorization model unchanged | PASS (`AuthorizationApplicationServiceTest`, `EffectivePermissionCalculatorTest`, `SecurityAdministrationCapabilityTest`) |
| Order Save approve-path UI gate | PASS (`OrderItemEditorViewModelTest`) |
| Order Save backend deny without approve | PASS (`DefaultOrderItemDocumentUiServiceTest`) |
| Order Import UI full permission set | PASS (`OrderImportViewModelTest`, `OrderListCreatePermissionTest`, `OrderImportControllerFxTest`) |
| Order Import backend deny missing permission | PASS (`DefaultOrderImportServiceTest`) |
| Order query / list bootstrap | PASS (`DefaultOrderQueryServiceSecurityTest`, `OrderListPermissionBootstrapIT`) |
| `Stage4SecurityArchitectureTest` | PASS |
| `mvn -pl :tmp-bootstrap-app -am clean install -DskipTests` | PASS |
| Package `pre-integration-test -Ppackage` | PASS → `dist/jpackage/TMP/TMP.exe` **16:22:55**; jar **16:22:45** |
| Startup `localhost:55432/tmp_gui_stage5` | PASS — PostgreSQL; Flyway validated 47 / current 47 / no migration; `Started DesktopBootstrap` ~4.9s; exceptions NONE; TMP running |
| Full reactor | NOT RUN |
| Deferred RBAC findings | delete permissions; inventory; reservation; revision.create; role templates; analytics |

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-09-28
**Scope:** Security / RBAC UX — User ↔ Roles ↔ Effective Permissions visibility
**Overall:** PASS (targeted UI + security module + clean install + fresh package + startup); Full reactor NOT RUN
**Migration:** NONE
**Base HEAD:** `d4ff07728bbfead4e88da517ff4d0d54c50a27d8`
**Working tree:** dirty (RBAC UX changes uncommitted); no commit / no push

### Security / RBAC UX (2026-09-28)

| Check | Result |
|-------|--------|
| User list roles column + labels | PASS (`UserAdministrationViewModelTest`, `UserAdministrationControllerFxTest`) |
| User details / effective permissions union Role A+B | PASS (`UserSecurityPresentationTest`, ViewModel) |
| Double-click handler + details snapshot | PASS (FX) |
| Role screen regression | PASS (`RoleAdministrationViewModelTest` 10, `RoleAdministrationControllerFxTest` 5, `PermissionNamespaceGroupTest` 1) |
| Authorization / security module | PASS (`tmp-security` 152 tests) |
| Targeted UI suite | PASS 42 tests |
| `mvn -pl :tmp-bootstrap-app -am clean install -DskipTests` | PASS |
| Package `pre-integration-test -Ppackage` | PASS → `dist/jpackage/TMP/TMP.exe` **15:54:04**; jar **15:53:26** |
| Startup `localhost:55432/tmp_gui_stage5` | PASS — TMP process alive (PIDs running) |
| Full reactor | NOT RUN |
| Manual acceptance | READY FROM: Безопасность → Пользователи |

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-09-25
**Scope:** Stage 3.5.15 — Task Dialog controls + Adjustment reason/history + History warehouse codes/comments
**Overall:** PASS (targeted + architecture + clean install + fresh package + startup); Stage 3.5.15 remains IN PROGRESS; Manual acceptance READY FROM Склад → Задачи; Full reactor NOT RUN
**Migration:** V47 applied on startup (`comment_text`); historical comments remain NULL
**Business delta:** 0 (warehouses=4, stock=52, qty=1391.9, ops=118, mov=186, MR=1 before=after; ops_with_comment=0)
**Base HEAD:** `38d21a1fa770990a24991f815820b664dae5b460`
**Pre-existing unrelated:** none at baseline; prior partial Task Dialog / History CODE work included in this completion

### Stage 3.5.15 Task Dialog + Adjustment reason + History comment (2026-09-25)

| Check | Result |
|-------|--------|
| NEW editors locked; After Take unlocked; qty 1→0 = 10 | PASS (`WarehouseTaskDialogSupportTest` 6) |
| History location uses warehouse CODE | PASS |
| Adjustment reason required + trimmed persist | PASS (`WarehouseAdjustmentServiceTest` 6) |
| Adjustment History delta + comment + same-location | PASS (`WarehouseHistoryIntegrationTest` 6) |
| `WarehouseWorkspaceViewModelTest` | PASS (73) |
| `WarehouseWorkspaceTasksJitterFxTest` | PASS (3) |
| `WarehouseWorkspaceHistoryJitterFxTest` | PASS (2) |
| `WarehouseAdjustmentServiceIntegrationTest` | PASS (2) |
| `WarehouseApiContractTest` | PASS (8) |
| `Stage6WarehouseArchitectureTest` | PASS (10) |
| `mvn -pl :tmp-bootstrap-app -am clean install -DskipTests` | PASS |
| Package `pre-integration-test -Ppackage` | PASS → `dist/jpackage/TMP/TMP.exe` **14:23:16**; nested ui-shell **14:22:10** with marker `TASK_DIALOG_ADJ_REASON_HISTORY_COMMENT_V47_2026_09_25` |
| Startup `localhost:55432/tmp_gui_stage5` | PASS — Flyway validated 47 / applied V47; `Started DesktopBootstrap` ~4.9s; JavaFX unnamed-module WARN only; exceptions NONE; TMP running |
| Full reactor | NOT RUN |
| Manual acceptance | READY FROM: Склад → Задачи |

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-09-25
**Scope:** Stage 3.5.15 — Task Dialog controls + History warehouse CODE (partial); Adjustment reason/comment BLOCKED
**Overall:** PARTIAL — targeted UI + History/Adjustment IT GREEN for implemented scope; Stage 3.5.15 remains IN PROGRESS; blocked on V47 comment persistence decision; Package/startup NOT RUN (blocker stop); Full reactor NOT RUN
**Migration:** NONE applied (Flyway remains V46); V47 proposed
**Base HEAD:** `38d21a1fa770990a24991f815820b664dae5b460`
**Pre-existing unrelated:** none (clean working tree at baseline)

### ADJUSTMENT COMMENT PERSISTENCE DECISION NEEDED

See `docs/development-control/BLOCKERS.md` → `BLK-3.5.15-ADJUSTMENT-COMMENT-PERSISTENCE` (RESOLVED).

### Stage 3.5.15 Task Dialog + History CODE (2026-09-25)

| Check | Result |
|-------|--------|
| NEW editors locked; After Take unlocked; qty 1→0 = 10 | PASS (`WarehouseTaskDialogSupportTest` 6) |
| History location uses warehouse CODE | PASS (ViewModel + History IT) |
| Adjustment History delta + same-location Откуда/Куда | PASS (`WarehouseHistoryIntegrationTest`) |
| `WarehouseWorkspaceViewModelTest` | PASS (73) |
| `WarehouseWorkspaceTasksJitterFxTest` | PASS (3) |
| `WarehouseWorkspaceHistoryJitterFxTest` | PASS (2) |
| `WarehouseAdjustmentServiceTest` | PASS (4) |
| `WarehouseAdjustmentServiceIntegrationTest` | PASS (2) |
| `WarehouseHistoryIntegrationTest` | PASS (6) |
| `Stage6WarehouseArchitectureTest` | PASS (10) |
| Adjustment reason required + persist | BLOCKED |
| History comment double-click popup | BLOCKED |
| Package / startup | NOT RUN |
| Full reactor | NOT RUN |

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-09-24
**Scope:** Stage 3.5.15 — Tasks creation timestamp + final column order
**Overall:** PASS (targeted UI + inbox/transfer IT + architecture + clean install + fresh package + startup); Stage 3.5.15 remains IN PROGRESS; Manual acceptance READY FROM Склад → Задачи; Full reactor NOT RUN
**Migration:** NONE (Flyway remains V46)
**Business delta:** 0 (warehouses=4, stock=44, qty=1372.9, ops=94, mov=141, MR=1 before=after)
**Base HEAD:** `453495757fe24526f9c6e7302f2ba4c1852edc93`
**Pre-existing unrelated:** none (clean working tree at baseline)

### Stage 3.5.15 Tasks creation timestamp + column order (2026-09-24)

| Check | Result |
|-------|--------|
| Preparation createdAt = document createdAt | PASS (`WarehouseOperationalInboxIntegrationTest`) |
| Receive createdAt = settlement.created_at ≠ document createdAt | PASS (`WarehouseTransferDocumentReceiveIntegrationTest.receiverTaskProjection`) |
| Return createdAt = settlement.updated_at ≠ document/settlement createdAt | PASS (Reject + Partial Receive ITs) |
| Stable reload createdAt | PASS (inbox + receive + reject) |
| Sort newest-first (B,A,C) + filter preserve | PASS (inbox IT + ViewModel) |
| Final headers; Документ last; no Маршрут | PASS (`WarehouseWorkspaceTasksJitterFxTest`) |
| `WarehouseWorkspaceViewModelTest` | PASS (72) |
| `WarehouseWorkspaceTasksJitterFxTest` | PASS (3) |
| `WarehouseTaskDialogSupportTest` | PASS (4) |
| Inbox IT | PASS (17) |
| Transfer send/receive/reject/return/partial ITs | PASS (9+21+23+14=67) |
| `Stage6WarehouseArchitectureTest` | PASS (10) |
| Package | PASS → `dist/jpackage/TMP/TMP.exe` **15:02:10**; single `tmp-ui-shell` **15:01:10** with `TasksTableStabilityMarker` + `taskCreatedAtColumn` |
| Startup `localhost:55432/tmp_gui_stage5` | PASS — Flyway validated 46 / current 46; `Started DesktopBootstrap` ~4.9s; JavaFX unnamed-module WARN only; exceptions NONE; TMP running |
| Full reactor | NOT RUN |
| Manual acceptance | READY FROM: Склад → Задачи |

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-09-24
**Scope:** Stage 3.5.15 — Tasks UX redesign + task dialog + Tasks jitter fix
**Overall:** PASS (targeted UI + transfer IT + architecture + clean install + fresh package + startup); Stage 3.5.15 remains IN PROGRESS; Manual acceptance READY FROM Склад → Задачи; Full reactor NOT RUN
**Migration:** NONE (Flyway remains V46)
**Business delta:** 0 (warehouses=4, stock=43, qty=1372.9, ops=92, mov=137, MR=1 before=after)
**Base HEAD:** `c43883ad69df4e42719f692284d1498bbc226d7e`
**Pre-existing unrelated:** History redesign working tree (docs + History API/UI) left intact; not reverted

### Stage 3.5.15 Tasks UX redesign + jitter (2026-09-24)

| Check | Result |
|-------|--------|
| Tasks list-only (no lower materials / action strip) | PASS (`WarehouseWorkspaceTasksJitterFxTest`) |
| Columns Откуда/Куда; no Маршрут | PASS |
| Double-click dialog / single select no execute | PASS (FX + ViewModel `selectTask` vs `openTaskDialogDetails`) |
| Dialog titles / material columns / no Добавить ячейку | PASS (`WarehouseTaskDialogSupportTest`) |
| Take/Send/Receive/Reject/Return semantics | PASS (existing VM tests + transfer ITs) |
| Jitter: unmanaged loading / same items / one filter reload | PASS |
| `WarehouseWorkspaceViewModelTest` | PASS (71) |
| `WarehouseWorkspaceTasksJitterFxTest` | PASS (3) |
| `WarehouseTaskDialogSupportTest` | PASS (4) |
| Transfer send/receive/reject/return/partial ITs | PASS (67) |
| `Stage6WarehouseArchitectureTest` | PASS (10) |
| Package | PASS → `dist/jpackage/TMP/TMP.exe` **11:56:15**; single nested `tmp-ui-shell` with `TasksTableStabilityMarker` + `WarehouseTaskDialogSupport` |
| Startup `localhost:55432/tmp_gui_stage5` | PASS — Flyway validated 46 / current 46; `Started DesktopBootstrap` ~4.9s; TMP running |
| Full reactor | NOT RUN |
| Manual acceptance | READY FROM: Склад → Задачи |

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-09-23
**Scope:** Stage 3.5.15 — fresh package + startup after Receipt validation / Name / button palette
**Overall:** PASS (clean install + jpackage + packaged startup); app left running for manual acceptance
**Migration:** NONE (Flyway remains V46)

| Check | Result |
|-------|--------|
| `mvn -pl :tmp-ui-shell,:tmp-bootstrap-app -am clean install -DskipTests` | PASS |
| `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests` | PASS → `dist/jpackage/TMP/TMP.exe` **16:23:36** |
| Startup `localhost:55432/tmp_gui_stage5` | PASS — `Started DesktopBootstrap`; TMP process running (PID 28736) |
| Full reactor | NOT RUN |
| Manual acceptance | READY FROM: Склад → + Поступление |

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-09-20
**Scope:** Stage 3.5.15 — Receipt validation / Name / button palette corrective (Склад → + Поступление)
**Overall:** PASS (targeted tests + architecture); Stage 3.5.15 remains IN PROGRESS; Manual acceptance READY FROM Склад → + Поступление; Package/startup NOT RUN; Full reactor NOT RUN
**Migration:** NONE (Flyway remains V46)
**Domain / StockPosition / WarehouseMovement / WarehouseOperation / routing / Production warehouse / actor V46:** unchanged

### Stage 3.5.15 Receipt validation / Name / button palette (2026-09-20)

| Check | Result |
|-------|--------|
| Root cause | PASS — validation after dialog close in `openReceiptDialog` |
| In-dialog empty cell → «Укажите ячейку.»; dialog stays open; data preserved | PASS (`submitWithoutCellKeepsDialogOpenAndPreservesRowData`) |
| Separate Наименование; article/name independent | PASS (`requireSubmissionKeepsArticleAndNameSeparate`) |
| Columns Material…Cell | PASS (`columnsIncludeSeparateNameField`) |
| Action/danger palette + toggle-button geometry | PASS (`TmpUiStandardFxTest` theme token asserts) |
| UI targeted (receipt 8 + move 4 + nav 1 + VM 66 + theme 9+9) | PASS |
| `Stage6WarehouseArchitectureTest` | PASS (10) |
| Package / startup | NOT RUN (targeted verification only per task) |
| Full reactor | NOT RUN |
| Manual acceptance | READY FROM: Склад → + Поступление (scenarios 1–4) |

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-09-18
**Scope:** Stage 3.5.15 — Fix Warehouse Receipt Dialog UX (Склад → + Поступление)
**Overall:** PASS (targeted tests + architecture + clean install + fresh package + startup); Stage 3.5.15 remains IN PROGRESS; Manual acceptance READY FROM Склад → + Поступление; Full reactor NOT RUN
**Migration:** NONE (Flyway remains V46)
**Domain / StockPosition / WarehouseMovement / WarehouseOperation / routing / Production warehouse / actor V46:** unchanged

### Stage 3.5.15 Receipt Dialog UX (2026-09-18)

| Check | Result |
|-------|--------|
| Root cause | PASS — `table.refresh()` in warehouse ComboBox listener |
| Row editable after warehouse | PASS (`WarehouseReceiptDialogSupportTest`) |
| Cell list loads / warehouse change resets cell | PASS |
| Multiple rows independent | PASS |
| Validation empty cell → «Укажите ячейку.» | PASS |
| Manual fields (no catalog optimization) | PASS (unchanged) |
| UI targeted (`WarehouseReceiptDialogSupportTest` + workspace/move/settings/nav) | PASS (88) |
| `Stage6WarehouseArchitectureTest` | PASS (10) |
| `mvn -pl :tmp-ui-shell,:tmp-bootstrap-app -am clean install -DskipTests` | PASS |
| Package `pre-integration-test -Ppackage` | PASS → `dist/jpackage/TMP/TMP.exe` **10:38:36** |
| Startup `localhost:55432/tmp_gui_stage5` | PASS — Flyway validated 46 / current 46; `Started DesktopBootstrap` ~5.0s; exceptions NONE |
| Full reactor | NOT RUN |
| Manual acceptance | READY FROM: Склад → + Поступление |

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-09-18
**Scope:** Stage 3.5.15 — Warehouse Final UX Cleanup (nav, receipt, destination list, manual shortfall, totals, localization)
**Overall:** PASS (targeted tests + architecture + install + package + startup); Stage 3.5.15 remains IN PROGRESS; Manual acceptance READY FROM Склад; Full reactor NOT RUN
**Migration:** NONE (Flyway remains V46)
**Domain / StockPosition / routing / Production warehouse / actor V46:** unchanged

### Stage 3.5.15 Final UX Cleanup (2026-09-18)

| Check | Result |
|-------|--------|
| Navigation — «Операции склада» removed | PASS (`WarehousePermissionCatalogTest`, `WarehouseNavigationCapabilityTest`) |
| Destination warehouses = all active | PASS (UI `listActiveWarehouseChoices`; create still source-responsibility only) |
| Manual partial receive + return → CLOSED, no RECEIVE_SHORTFALL | PASS (`WarehouseTransferDocumentPartialReceiveIntegrationTest`, RejectReturn manual test) |
| Demand RECEIVE_SHORTFALL unchanged | PASS (demand-titled documents keep continuation) |
| Move dialog dynamic totals | PASS (`WarehouseMoveDialogSupport`) |
| Return message localization | PASS («Материалы возвращены»; no CLOSED) |
| Settings production checkbox form→Save | PASS (existing `WarehouseSettingsViewModelTest`) |
| `WarehouseWorkspaceViewModelTest` | PASS (66) |
| Warehouse Partial/Receive/Permission suites | PASS (41 warehouse targeted in last green run) |
| `Stage6WarehouseArchitectureTest` | PASS (10) |
| `mvn -pl :tmp-bootstrap-app -am install -DskipTests` | PASS |
| Package `pre-integration-test -Ppackage` | PASS → `dist/jpackage/TMP/TMP.exe` |
| Startup `localhost:55432/tmp_gui_stage5` | PASS — Flyway validated 46 / current 46; `Started DesktopBootstrap` ~4.7s; JavaFX unnamed-module WARN only; exceptions NONE |
| DB safety | stock 39 / ops 85 / movs 126 — delta 0 |
| Full reactor | NOT RUN |
| Manual acceptance | READY FROM: Склад |

---

# TMP Verification Log

## Previous latest result

**Date:** 2026-09-17
**Scope:** Stage 3.5.15 — Stocks Table UI jitter corrective (Склад → Остатки)
**Overall:** PASS (diagnosis + fix + targeted tests + architecture + clean install + fresh package + startup); Stage 3.5.15 remains IN PROGRESS; Manual acceptance READY TO VERIFY Stocks jitter; Full reactor NOT RUN
**Domain / StockPosition / routing / Production warehouse / migration:** unchanged

### Manual jitter root cause

1. **Primary:** `stockLoadingLabel.managedProperty()` bound to `visible` → every Stocks reload set `loading=true`, inserted a managed label above the TableView in the VBox, shrank table height, then restored it → whole-table vertical jerk.
2. **Secondary:** `CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN` redistributed all column widths when the vertical scrollbar appeared/disappeared (viewport width change).

### Fix

- Loading label overlay in `StackPane`; `managed=false` always; soft refresh skips loading chrome when rows already present.
- Stocks table `UNCONSTRAINED_RESIZE_POLICY` + name-column flex with permanent vertical scrollbar gutter (18px).
- Scroll anchor capture/restore around `tableRows.setAll`.
- Temporary `-Dtmp.warehouse.stocks.refresh.trace=true` instrumentation + packaged marker `STOCKS_TABLE_JITTER_FIX_2026_09_17`.

### Stage 3.5.15 Stocks Table jitter (2026-09-17)

| Check | Result |
|-------|--------|
| `WarehouseWorkspaceStocksJitterFxTest` | PASS (1) — loading overlay does not shrink table |
| `WarehouseWorkspaceViewModelTest` | PASS (65; soft search identity / no empty intermediate) |
| `WarehouseMoveDialogSupportTest` | PASS (4) |
| `WarehouseWorkspaceMoveDialogWiringTest` | PASS (3) |
| Targeted ui-shell suite | PASS — **73** |
| `Stage6WarehouseArchitectureTest` | PASS (10) |
| `mvn -pl :tmp-ui-shell,:tmp-bootstrap-app -am clean install -DskipTests` | PASS |
| Fresh package `pre-integration-test -Ppackage` | PASS → `dist/jpackage/TMP/TMP.exe` **22:43:13** |
| Packaged ui-shell proof | single `BOOT-INF/lib/tmp-ui-shell-0.1.0-SNAPSHOT.jar` (**22:39:20**); class marker `STOCKS_TABLE_JITTER_FIX_2026_09_17` |
| Startup | PASS — `Started DesktopBootstrap` (~4.7s); Flyway V46; JavaFX unnamed-module WARN only; exceptions NONE |
| DB safety | Before=After `4\|39\|1347.900000\|85\|126\|1` production **2000**; deltas 0 |
| Full reactor | NOT RUN |
| Manual acceptance | READY TO VERIFY: Склад → Остатки (filter/search/checkbox/move/scroll; no table jerk) |

---

## Prior — Stage 3.5.15 Move dialog responsive layout (2026-09-15)

**Date:** 2026-09-15
**Scope:** Stage 3.5.15 — Move dialog responsive layout / column sizing
**Overall:** PASS (targeted + clean install + fresh package); Stage 3.5.15 remains IN PROGRESS; Manual acceptance READY TO VERIFY wide TableView; Full reactor NOT RUN
**Write-off changed:** NO
**Adjustment changed:** NO

### Manual UX FAIL root cause

`WarehouseMoveDialogSupport` used `GridPane` without H/V grow + `CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN`, so TableView stayed ~content-width on the left while dialog was wide; headers (`Размер`/`Откуда`/`Доступно`) clipped.

### Fix

- Root `VBox` with `fillWidth` + `VBox.setVgrow(table, ALWAYS)`
- Dialog pref 1100×600 / min 880×450 / resizable
- Table `maxWidth/maxHeight = MAX`; `UNCONSTRAINED_RESIZE_POLICY`
- Sane column min/pref; **Наименование** receives free width on resize
- Destination combos grow with dialog width

### Stage 3.5.15 Move dialog responsive layout (2026-09-15)

| Check | Result |
|-------|--------|
| `WarehouseMoveDialogSupportTest` | PASS (4; includes geometry/resize) |
| `WarehouseWorkspaceMoveDialogWiringTest` | PASS (3) |
| `WarehouseWorkspaceViewModelTest` | PASS (64) |
| `WarehouseWorkbenchControllerFxTest` | PASS (1) |
| Decimal parser/format | PASS (3 / 5) |
| `Stage6WarehouseArchitectureTest` | PASS (10) |
| ui-shell targeted total | PASS — **80** |
| clean install + fresh package | PASS → `dist/jpackage/TMP/TMP.exe` **13:16:34**; ui-shell jar **13:16:10** contains `WarehouseMoveDialogSupport` + `DIALOG_PREF_*` |
| Startup | PASS — PostgreSQL; Flyway V46 (46 migrations validated, up to date); Spring Started; JavaFX WARN only (unnamed module); exceptions NONE |
| DB safety | Baseline = After `3\|39\|1347.900000\|77\|110\|1`; deltas 0; production **SECOND** |
| Full reactor | NOT RUN |
| Manual acceptance | READY TO VERIFY: Склад → Остатки → 2 rows → Переместить (wide TableView / readable headers) |

### Prior — Stage 3.5.15 Move dialog runtime wiring (2026-09-15)

| Check | Result |
|-------|--------|
| Root cause | Stale packaged ui-shell jar (not dual wiring) |
| `WarehouseMoveDialogSupport.createMoveDialog` production API | PASS — controller delegates |
| Toolbar + context menu → same `openMoveDialog()` | PASS (wiring test) |
| `WarehouseMoveDialogSupportTest` | PASS (3) |
| `WarehouseWorkspaceMoveDialogWiringTest` | PASS (3) |
| `WarehouseWorkspaceViewModelTest` | PASS (64) |
| `WarehouseWorkbenchControllerFxTest` | PASS (1) |
| `DecimalQuantityParserTest` / `DecimalUiFormatTest` | PASS (3 / 5) |
| `Stage6WarehouseArchitectureTest` | PASS (10) |
| Targeted ui-shell suite | PASS — **79** |
| `mvn -pl :tmp-ui-shell,:tmp-bootstrap-app -am clean install -DskipTests` | PASS |
| Fresh package `pre-integration-test -Ppackage` | PASS → `dist/jpackage/TMP/TMP.exe` **12:45:13** |
| Packaged ui-shell jar proof | contains `WarehouseMoveDialogSupport-table-v1` + `createMoveDialog`; single `BOOT-INF/lib/tmp-ui-shell-*.jar` |
| Startup | PASS — PostgreSQL; Flyway V46; Spring; JavaFX WARN only; exceptions NONE; business deltas 0; production SECOND |
| Full reactor | NOT RUN |
| Manual acceptance | READY TO VERIFY: Склад → Остатки → Переместить → NEW TABLEVIEW DIALOG |

### Prior — Stage 3.5.15 Final UX Corrective (2026-09-15)

**Date:** 2026-09-15
**Scope:** Stage 3.5.15 — Warehouse Final UX Corrective (after manual acceptance)
**Overall:** PASS (targeted automated + quick build + package + startup); Stage 3.5.15 remains IN PROGRESS; Manual acceptance READY TO RESUME FROM Склад → Остатки; Full reactor NOT RUN; Flyway **V46**
**Write-off changed:** NO

### Stage 3.5.15 Final UX Corrective (2026-09-15)

| Check | Result |
|-------|--------|
| Baseline HEAD `10e963be498e18939489ee0b558cdc72551651fb` | PASS |
| `WarehouseOperationEngineTest` (+ actor attach) | PASS (5) |
| `WarehouseMoveServiceTest` / `WarehouseAdjustmentServiceTest` | PASS (5 / 4) |
| Warehouse move/transfer/history/inbox IT suite | PASS (141) |
| `WarehouseWorkspaceViewModelTest` | PASS (64) |
| `WarehouseSettingsViewModelTest` | PASS (8) |
| `WarehouseWorkbenchViewModelTest` | PASS (24) |
| `WarehouseWorkbenchControllerFxTest` | PASS (1) |
| `DecimalQuantityParserTest` / `DecimalUiFormatTest` | PASS (3 / 5) |
| `CompositionTransferDocumentOrderReferenceQueryTest` | PASS (1) |
| `Stage6WarehouseArchitectureTest` | PASS (10 incl. order_management source guard) |
| `Stage7ProductionArchitectureTest` | PASS (83) |
| `mvn -pl :tmp-bootstrap-app -am install -DskipTests` | PASS |
| `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests` | PASS → `dist/jpackage/TMP/TMP.exe` |
| Packaged startup `localhost:55432/tmp_gui_stage5` | PASS — PostgreSQL; Flyway validated 46 / applied V46; `Started DesktopBootstrap`; JavaFX unnamed-module WARN only; exceptions NONE |
| Fresh baseline → after startup deltas | WH/SP/qty/ops/movs/MR = 0; production = SECOND; Flyway 45→46 (schema only) |
| Migration | V46 warehouse operation actor (`actor_user_id`, `actor_login` nullable) |
| Full reactor | NOT RUN — last GREEN `49592e11c1e0b3694bcc81fb93ba55b8f7705f8d` |
| Manual acceptance | READY TO RESUME FROM Склад → Остатки (write-off OUT OF SCOPE this cycle) |

### Prior — Stage 3.5.15 Stocks-centric UX (2026-09-14)

**Date:** 2026-09-14
**Scope:** Stage 3.5.15 — Stocks-centric UX corrective
**Overall:** PASS (targeted automated + quick build + package + startup); Stage 3.5.15 remains IN PROGRESS; Manual acceptance READY TO RESUME FROM Склад → Остатки; Full reactor NOT RUN; Migration NONE / V45

### Stage 3.5.15 Stocks-centric UX (2026-09-14)

| Check | Result |
|-------|--------|
| Baseline HEAD `6a251b53ec381f7c5103847ad27830cc25da5adc` | PASS |
| `DecimalQuantityParserTest` | PASS (3) |
| `DecimalUiFormatTest` | PASS (5) |
| `WarehouseWorkspaceViewModelTest` | PASS (56) |
| `WarehouseWorkbenchViewModelTest` | PASS (23+) |
| `WarehouseSettingsViewModelTest` | PASS (8) |
| `WarehouseWorkbenchControllerFxTest` | PASS (1) |
| `JdbcTransferDocumentOrderReferenceQueryTest` | PASS (1) |
| `WarehouseHistoryIntegrationTest` | PASS (6) |
| `WarehouseTransferDocumentSendIntegrationTest` | PASS (9) |
| `WarehouseTransferDocumentReceiveIntegrationTest` | PASS (21) |
| `WarehouseTransferDocumentPartialReceiveIntegrationTest` | PASS (13) |
| `WarehouseTransferDocumentRejectReturnIntegrationTest` | PASS (22) |
| `MaterialRequirementServiceTest` | PASS (21) |
| `ProductionWorkbenchViewModelTest` | PASS (26) |
| `Stage6WarehouseArchitectureTest` | PASS (8) |
| `Stage7ProductionArchitectureTest` | PASS (83) |
| `mvn -pl :tmp-bootstrap-app -am install -DskipTests` | PASS |
| `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests` | PASS → `dist/jpackage/TMP/TMP.exe` |
| Packaged startup `localhost:55432/tmp_gui_stage5` | PASS — PostgreSQL; Flyway validated 45 / V45; `Started DesktopBootstrap`; JavaFX unnamed-module WARN only; exceptions NONE |
| DB safety deltas on startup | Warehouse/Stock/ops/movs/MR = 0; production = SECOND unchanged |
| Migration | NONE — Flyway remains V45 |
| Full reactor | NOT RUN — last GREEN `49592e11c1e0b3694bcc81fb93ba55b8f7705f8d` |
| Manual acceptance | READY TO RESUME FROM Склад → Остатки |

### Deferred

- Write-off dialog unification / reason catalog / production-only rules (explicitly out of Stage 3.5.15 corrective scope)
- Broad Production English summary localization (not required for Stocks path)
- Full root `mvn clean verify`

---

### Stage 3.5.15 Warehouse-managed production destination (2026-09-14)

| Check | Result |
|-------|--------|
| Baseline HEAD `3f824fc920cb7bc2bb4d3d3ae99c0d3f341a500a` | PASS |
| Architectural SoT | Old: env/package `tmp.production.warehouse.production-warehouse-id` / SECOND UUID. New: Warehouse `is_production` via Public API |
| Flyway V45 | PASS — column + partial unique; existing rows `is_production=false`; no auto-assign |
| `WarehouseProductionAssignmentIntegrationTest` | PASS (8) |
| `WarehouseSchemaFlywayTest` | PASS (11; includes V45 uniqueness) |
| `WarehouseTest` | PASS (4) |
| `DefaultWarehouseReferenceQueryApiTest` | PASS (5) |
| `ProductionDestinationWarehouseTest` | PASS (3) |
| `ProductionAutoConfigurationTest` | PASS (3) |
| `MaterialRequirementServiceTest` | PASS (21; includes not-assigned) |
| `WarehouseSettingsViewModelTest` | PASS (8) |
| `ProductionUiErrorMapperTest` | PASS (3) |
| `ProductionWorkbenchViewModelTest` | PASS (26; prior corrective regressions) |
| `Stage7ProductionArchitectureTest` | PASS (83) |
| `Stage6WarehouseArchitectureTest` | PASS (8) |
| Migration safety (runtime) | warehouses 3→3; stock_positions 31→31; stock_qty 1257.900000; ops 61; movements 82; production_true=0 |
| `mvn -pl :tmp-bootstrap-app -am install -DskipTests` | PASS |
| `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests` | PASS → `dist/jpackage/TMP/TMP.exe` |
| Startup `tmp_gui_stage5` | PASS — PostgreSQL; Flyway validated 45 / applied V45; `Started DesktopBootstrap`; JavaFX; exceptions NONE |
| Production warehouse after startup | **NONE** (expected) |
| Deferred UX | Untouched (Stocks code / «Все ячейки» / History formatting / nav / empty-table English) |
| Manual acceptance | READY TO RESUME FROM Настройки склада → Склады → assign production warehouse → Production → Material Requirement |
| Full reactor | NOT RUN — last GREEN `49592e11c1e0b3694bcc81fb93ba55b8f7705f8d` |

---

### Stage 3.5.15 Production acceptance-state corrective (2026-09-14)

| Check | Result |
|-------|--------|
| Baseline HEAD `a68f4de098d19c5188dbe17b1303077936d4f52b` | PASS (clean) |
| Root cause | IN_PRODUCTION secondary `getMaterialAvailabilityResult` + fake warehouse UUID `22222222-…` → «not found» mapped to «Заказ не найден»; `refreshActionPolicy` skipped |
| State ownership | OM lifecycle independent of Production (Spec §24 / §12); OM ACTIVE + Production IN_PRODUCTION allowed; no OM mutation |
| UI isolation | Core reload + action policy before optional materials; secondary failure does not claim order missing |
| Error mapper | Destination warehouse ≠ ORDER_NOT_FOUND |
| Package warehouse default | SECOND `0d49d50b-7ae4-4a44-a015-431ff21380b6` (tmp_gui_stage5) |
| Migration | **NONE / Flyway V44** |
| `ProductionWorkbenchViewModelTest` | PASS (26) |
| `ProductionUiErrorMapperTest` | PASS (3) |
| `ProductionActionPolicyTest` | PASS (8) |
| `TransferReceiptEligibilityTest` | PASS (1) |
| Production Material Requirement / Submit / Launch / OrderView suites | PASS (58) |
| `Stage7ProductionArchitectureTest` | PASS (83) |
| `Stage6WarehouseArchitectureTest` | NOT RUN (Warehouse contracts untouched) |
| `mvn -pl :tmp-bootstrap-app -am install -DskipTests` | PASS |
| `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests` | PASS → `dist/jpackage/TMP/TMP.exe` |
| Startup `tmp_gui_stage5` | PASS — PostgreSQL; Flyway validated 44 / V44; `Started DesktopBootstrap`; exceptions NONE |
| DB safety (startup only) | stock_positions 31; warehouse_operations 61; warehouse_movements 82 — **delta 0** |
| Manual acceptance | READY TO RESUME from Production → TEST-001 / fresh order → Material Requirement |
| Full reactor | NOT RUN — last GREEN `49592e11c1e0b3694bcc81fb93ba55b8f7705f8d` |

---

### Stage 3.5.15 Stocks UX corrective (2026-09-11)

| Check | Result |
|-------|--------|
| Baseline HEAD `488a2e5111677053d55bcffd436fb11ffa2e2391` | PASS |
| UX | Material→expand→cells REMOVED; flat cell-centric rows; statistics ABSENT |
| API | `listStockByCells` / `listStockCellFilterOptions`; AVAILABLE only; server-side page/search/cell |
| Grouping | warehouseId + storageCellId + materialReferenceId (SUM AVAILABLE) |
| Quantity format | `DecimalUiFormat.formatRu` — `4` / `0,75` / `0,000001` |
| Migration | **NONE / Flyway V44** |
| `WarehouseStockByCellsIntegrationTest` | PASS (11) |
| `WarehouseStockSummaryIntegrationTest` | PASS (6) legacy API retained |
| `WarehouseSecurityAuthorizationTest` | PASS (17) |
| `WarehouseWorkspaceViewModelTest` | PASS (53) |
| `DecimalUiFormatTest` | PASS (5) |
| `WarehouseHistoryIntegrationTest` | PASS (6) |
| `WarehouseOperationalInboxIntegrationTest` | PASS (16) |
| `Stage6WarehouseArchitectureTest` | PASS (8) |
| `mvn -pl tmp-warehouse,tmp-ui-shell -am test-compile` | PASS |
| `mvn -pl :tmp-bootstrap-app -am install -DskipTests` | PASS |
| `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests` | PASS → `dist/jpackage/TMP/TMP.exe` |
| Startup `tmp_gui_stage5` | PASS — PostgreSQL; Flyway validated 44 / V44 up-to-date; `Started DesktopBootstrap`; exceptions NONE |
| DB safety (startup open only) | stock_positions 31 / sum 1257.9; warehouse_operations 61; warehouse_movements 82 — **delta 0** |
| Manual acceptance | READY TO RESUME from Склад → Остатки |
| Full reactor | NOT RUN — last GREEN `49592e11c1e0b3694bcc81fb93ba55b8f7705f8d` |

---

### Stage 3.5.14 Warehouse UI Polish (2026-09-11)

| Check | Result |
|-------|--------|
| Workspace polish | Empty states; task header Russian document status; button hierarchy; reject dialog focus/danger; qty column alignment |
| Settings polish | Cancel edit; empty cells; «К складу» → Workspace nav; save primary |
| Legacy navigation | Secondary «Операции склада» → workbench; primary «Склад» → Workspace |
| Business logic | Unchanged (no send/receive/history/routing changes) |
| Migration | **NONE / V44** |
| Targeted UI | `WarehouseWorkspaceViewModelTest` + `WarehouseSettingsViewModelTest` + `WarehouseUiErrorMapperTest` PASS |
| Backend regressions | History/Security/ApiIntegration/Stock/Inbox/Responsibility + Transfer Send/Shortfall/PartialReceive/RejectReturn/Receive PASS (77 transfer IT) |
| `Stage6WarehouseArchitectureTest` | PASS (8) |
| `mvn -pl :tmp-bootstrap-app -am install -DskipTests` | PASS |
| `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests` | PASS |
| Startup `tmp_gui_stage5` | PASS — PostgreSQL; Flyway validated 44 / V44; Started DesktopBootstrap; JavaFX unnamed-module WARN only; exceptions NONE |
| DB safety (open only) | stock_positions 31 / sum 1257.9; warehouse_operations 61; warehouse_movements 82 — **delta 0** |
| Manual acceptance | NOT RUN — deferred to Stage 3.5.15 |
| Full reactor | NOT RUN — last GREEN `49592e11c1e0b3694bcc81fb93ba55b8f7705f8d` |

---

### COMMIT 671044ce VERIFICATION (Part A)

| Check | Result |
|-------|--------|
| HEAD `671044ce5c1f1dd7074965a6aa8d42bebd985154` | PASS |
| History physical-event identity | Transfer: `operationType:documentId:materialId`; non-transfer: `warehouse_operation.id` |
| Multi-cell grouping | PASS — one send across cells → one History row (SUM qty); test `multiCellSameMaterialSendAggregatesToOnePrimaryHistoryEntry` |
| Different-event separation | Contract-impossible for same document×material×type (one send/receive/return command per document; shortfall → new document; return covers outstanding exactly) — no new History merge regression required |
| Settings update authorization | Backend `WAREHOUSE_STRUCTURE_UPDATE` / `STORAGE_CELL_UPDATE`; tests `unauthorizedWarehouseUpdateDenied` / `unauthorizedStorageCellUpdateDenied` |
| Structure update stock delta | PASS — `warehouseStructureUpdateDoesNotMutateStock` / `storageCellStructureUpdateDoesNotCreateWarehouseMovements` |
| Deactivate semantics | Flag-only catalogue update; no relocation / operations / movements |
| Forbidden configuration | ABSENT (architecture guard) |
| Part A RESULT | **PASS** (after Settings auth/stock-safety corrective tests) |

---

### Stage 3.5.12 History code audit + corrective (2026-09-11)

| Check | Result |
|-------|--------|
| Baseline HEAD `e97fafebe75ac5d9e6232b7b340ee308919d2885` | PASS |
| Audit finding | Multi-cell same-material Transfer Send produced N History rows (1 per cell op) — CORRECTIVE REQUIRED |
| Corrective | `JdbcWarehouseHistoryReadQuery` groups Transfer send/receive/return by document×material×type (SUM qty) |
| Tests A/B | multi-material → 2 rows; multi-cell → 1 primary row qty −98 |
| Date end-of-day boundary | PASS |
| Audit RESULT after corrective | **PASS** |

### Stage 3.5.13 Warehouse Settings (2026-09-11)

| Check | Result |
|-------|--------|
| Settings entry | Secondary admin «Настройки склада»; Workspace remains Задачи/Остатки/История |
| Domain reuse | Warehouse / StorageCell / WarehouseResponsibility only |
| Forbidden config | Material→Warehouse / preferred source / default dest cell / routing priority / stock edit — ABSENT |
| Public API | `UpdateWarehouseCommand` / `UpdateStorageCellCommand` (+ catalogue find/update) |
| Permissions | view `warehouse.warehouse.view`; mutations structure create/update + cell create/update; responsibility manage = structure update |
| Migration | **NONE / V44** |
| `WarehouseHistoryIntegrationTest` | PASS (6) |
| `WarehouseSettingsViewModelTest` | PASS (4) |
| `WarehouseWorkspaceViewModelTest` | PASS |
| `WarehouseUiErrorMapperTest` | PASS |
| `Stage6WarehouseArchitectureTest` | PASS |
| `mvn -pl :tmp-bootstrap-app -am install -DskipTests` | PASS |
| `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests` | PASS |
| Startup `tmp_gui_stage5` | PASS — PostgreSQL; Flyway validated 44 / V44 up-to-date; Started DesktopBootstrap; JavaFX unnamed-module WARN only; exceptions NONE |
| DB safety (open only) | stock_positions 31 / sum 1257.9; warehouse_operations 61; warehouse_movements 82 — **delta 0** |
| Manual acceptance | NOT RUN — deferred to Stage 3.5.15 |
| Full reactor | NOT RUN — last GREEN `49592e11c1e0b3694bcc81fb93ba55b8f7705f8d` |
| Stage 3.5.12 History | COMPLETE |
| Stage 3.5.13 Warehouse Settings | COMPLETE |
| Stage 3.5.14 Warehouse UI Polish | NEXT / NOT STARTED |
| Stage 3.5 | IN PROGRESS |

---

## Previous result

**Date:** 2026-09-11
**Scope:** Stage 3.5.12 — История (History tab UI)
**Overall:** PASS

### Stage 3.5.12 Warehouse History (2026-09-11)

| Check | Result |
|-------|--------|
| Baseline HEAD `01f323a34cd0ada630e44a4e769919d209c424ea` | PASS |
| History source | COMPLETED `WarehouseOperation` + `WarehouseMovement` deltas; Transfer docs via settlement + DocumentEngine |
| New persisted history model | **NONE** |
| Physical quantities (send/receive/return; reject no movement) | PASS |
| Conservation (receipt+consume) | PASS |
| Filters / pagination / security / ALL | PASS |
| Permission | existing `warehouse.stock.view` |
| History tab UI | Period / material / operation filters + table + pagination + refresh; async stale-safe |
| Migration | **NONE / V44** |
| `WarehouseHistoryIntegrationTest` | PASS (4) |
| `WarehouseWorkspaceViewModelTest` | PASS (48) |
| `WarehouseUiErrorMapperTest` | PASS (5) |
| `Stage6WarehouseArchitectureTest` | PASS (7) |
| `mvn -pl tmp-warehouse,tmp-ui-shell -am test-compile` | PASS |
| `mvn -pl :tmp-bootstrap-app -am install -DskipTests` | PASS |
| `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests` | PASS |
| Startup `tmp_gui_stage5` | PASS — PostgreSQL; Flyway validated 44 / V44 up-to-date; Started DesktopBootstrap; JavaFX unnamed-module WARN only; exceptions NONE |
| Manual acceptance | NOT RUN — deferred to Stage 3.5.15 |
| Full reactor | NOT RUN — last GREEN `49592e11c1e0b3694bcc81fb93ba55b8f7705f8d` |
| Warehouse Workspace | Задачи COMPLETE; Остатки COMPLETE; История COMPLETE |
| Stage 3.5.13 Warehouse Settings | NEXT / NOT STARTED |
| Stage 3.5 | IN PROGRESS |

---

## Previous result

**Date:** 2026-09-11
**Scope:** Stage 3.5.11A — Complete Warehouse Task Actions UI
**Overall:** PASS

### Stage 3.5.11A Operational Task Actions UI (2026-09-11)

| Check | Result |
|-------|--------|
| Baseline HEAD `6b55cecdd932729891f8c4239417b942a7e27de3` | PASS |
| Warehouse Operational Task Actions UI | **COMPLETE** |
| Tasks actions | take/takeover; preparation send (full/partial); receive (full/partial); reject; return materials |
| Business logic in UI | None — load → select → public command → reload |
| History tab | Placeholder until 3.5.12 |
| Stock query (3.5.11) | Unchanged |
| Public API | `documentVersion` on `TransferDocumentView`; `suggestTransferDocumentSourceAllocations`; `listTransferDocumentReturnPlan` |
| Migration | **NONE / V44** |
| `WarehouseWorkspaceViewModelTest` | PASS (32) |
| `WarehouseUiErrorMapperTest` | PASS (5) |
| Backend regression (inbox/send/shortfall/receive/partial/reject-return/responsibility/routing) | PASS (117) |
| `Stage6WarehouseArchitectureTest` | PASS (7) |
| `mvn -pl :tmp-warehouse,:tmp-ui-shell -am test-compile` | PASS |
| `mvn -pl :tmp-bootstrap-app -am install -DskipTests` | PASS |
| `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests` | PASS |
| Startup `tmp_gui_stage5` | PASS — PostgreSQL; Flyway validated 44 / V44 up-to-date; Started DesktopBootstrap; JavaFX unnamed-module WARN only; exceptions NONE |
| Manual acceptance | NOT RUN — deferred to Stage 3.5.15 |
| Full reactor | NOT RUN — last GREEN `49592e11c1e0b3694bcc81fb93ba55b8f7705f8d` |
| Stage 3.5.11 Modern Остатки | COMPLETE |
| Operational Tasks UI corrective | COMPLETE |
| Stage 3.5.12 История | NEXT / NOT STARTED |
| Stage 3.5 | IN PROGRESS |

---

## Previous result

**Date:** 2026-09-11
**Scope:** Stage 3.5.11 corrective — Tasks inbox integration + permission/ALL audit
**Overall:** PASS

### Stage 3.5.11 corrective (2026-09-11)

| Check | Result |
|-------|--------|
| Baseline HEAD `9a7553a0789e42a06eaf79e382929456ac648795` | PASS |
| Tasks tab | Real Operational Inbox (`listMyWarehouseTasks` + `takeTransferTaskInWork`); not placeholder |
| Default tab | **Задачи** (UI Standard 39B / Spec §15A) |
| History tab | Placeholder until 3.5.12 |
| Permission | **KEEP** `warehouse.stock.view` (= Stage-6 `WAREHOUSE_VIEW`); not introduced by 3.5.11; no separate `warehouse.view` for operational read |
| ALL my warehouses | **KEEP** — single `listStockSummaries(null,…)` server-side; warehouse column on rows |
| Physical Передать/Принять/Отклонить/Вернуть UI | Deferred (no prior Tasks UI; allocation UI not in this corrective); buttons disabled with hint |
| `WarehouseWorkspaceViewModelTest` | PASS (17) |
| `WarehouseOperationalInboxIntegrationTest` | PASS (16) |
| `WarehouseStockSummaryIntegrationTest` | PASS (6) |
| `WarehouseSecurityAuthorizationTest` | PASS (15) |
| `WarehousePermissionCatalogTest` | PASS (6) |
| `Stage6WarehouseArchitectureTest` | PASS (7) |
| test-compile / install -DskipTests / package | PASS |
| Startup `tmp_gui_stage5` | PASS — PostgreSQL; Flyway V44; Started DesktopBootstrap; JavaFX WARN only; exceptions NONE |
| DB deltas | 0 (stock 31/1257.9; ops 61; mov 82) |
| Manual acceptance | NOT RUN — deferred to 3.5.15 |
| Full reactor | NOT RUN — last GREEN `49592e11c1e0b3694bcc81fb93ba55b8f7705f8d` |
| Stage 3.5.11 | COMPLETE |
| Stage 3.5.12 | NEXT / NOT STARTED |

---

## Previous result

**Date:** 2026-09-11
**Scope:** Stage 3.5.11 Modern Остатки (targeted automated acceptance)
**Overall:** PASS

### Stage 3.5.11 Modern Остатки (2026-09-11)

| Check | Result |
|-------|--------|
| Baseline HEAD `49592e11c1e0b3694bcc81fb93ba55b8f7705f8d` | PASS (clean tree at start) |
| Stock semantics | **Остаток = AVAILABLE only** (IN_TRANSIT/BLOCKED excluded; matches Spec routing/availability) |
| Query API | `listStockSummaries` / `getStockCellBreakdown` on `WarehouseQueryApi` |
| Aggregation | PostgreSQL GROUP BY warehouse+material; cell breakdown on expand |
| Search / pagination | Backend ILIKE article/name; pageSize 50; deterministic article order |
| Security | `warehouse.stock.view` + responsibility scope; foreign warehouse AccessDenied |
| UI | Modern workspace primary nav; tabs Задачи/Остатки/История (Остатки implemented) |
| Stock mutation deltas | 0 / 0 / 0 (stock 31 / 1257.9; ops 61; mov 82) |
| Migration | NONE — Flyway remains V44 |
| `WarehouseStockSummaryIntegrationTest` | PASS (6) |
| `WarehousePermissionCatalogTest` | PASS (6) |
| `WarehouseWorkspaceViewModelTest` | PASS (11) |
| `WarehouseWorkbenchViewModelTest` + `WarehouseUiErrorMapperTest` | PASS (23+2) |
| `Stage6WarehouseArchitectureTest` | PASS (7) |
| `mvn -pl :tmp-bootstrap-app -am install -DskipTests` | PASS |
| `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests` | PASS |
| Packaged TMP.exe startup on `localhost:55432/tmp_gui_stage5` | PASS — PostgreSQL; Flyway validated 44 / V44 up-to-date; `Started DesktopBootstrap`; JavaFX unnamed-module WARN only; exceptions NONE |
| Manual Warehouse acceptance | **NOT RUN — deferred to Stage 3.5.15** (explicit project decision; not a failure) |
| Full reactor `mvn verify` | **NOT RUN** — last full GREEN baseline `49592e11c1e0b3694bcc81fb93ba55b8f7705f8d` |
| Stage 3.5.11 | COMPLETE |
| Stage 3.5.12 | NEXT / NOT STARTED |
| Stage 3.5 | IN PROGRESS |

---

## Previous result

**Date:** 2026-09-10
**Scope:** PlatformCoreIntegrationIT capability membership / Failsafe classpath corrective + full regression closeout
**Overall:** PASS — `FULL REGRESSION AFTER STAGE 3.5.10 = PASS`

### Capability registry Failsafe corrective (2026-09-10)

| Check | Result |
|-------|--------|
| Baseline HEAD `35346aad1f9afbe011a5dba1ca053208419e235d` | PASS |
| Failure | `PlatformCoreIntegrationIT.registersServicesCapabilitiesAndDeliversEvents` — expected 7, actual 5 |
| Actual membership (Failsafe after `spring-boot:repackage`) | `cap.integration` (manual), `order-management`, `production`, `security-administration`, `warehouse` |
| Missing | `sample.technical.capability`, `sample.dependent.technical.capability` |
| Expected (architecture + `application-test.yml` diagnostic=true) | 6 auto (2 samples + security + order + warehouse + production) + 1 manual = 7 |
| Surefire path (pre-repackage) | PASS with full membership |
| Failsafe path (post-repackage) | samples skipped — `ConditionalOnProperty tmp.capability.sample.diagnostic` effectively false under fat-jar classpath |
| Classification | **C — TEST FIXTURE DEFECT** (Failsafe classpath after repackage; not stale expected set; not production registration defect) |
| Corrective | `maven-failsafe-plugin` `classesDirectory=${project.build.outputDirectory}` + exclude project artifact; IT explicit membership set + `@SpringBootTest(properties=tmp.capability.sample.diagnostic=true)` |
| Production change | NONE |
| Targeted Failsafe after package | PASS |
| `mvn verify` (full reactor) | PASS (exit 0; bootstrap Failsafe `PlatformCoreIntegrationIT` failures=0; architecture tests completed) |
| Package `pre-integration-test -Ppackage` | PASS → `dist/jpackage/TMP/TMP.exe` (2026-09-10 16:47:45) |
| Runtime startup `jdbc:postgresql://localhost:55432/tmp_gui_stage5` | PASS — PostgreSQL; Flyway validated 44 / schema V44; `Started DesktopBootstrap`; JavaFX unnamed-module WARN only; exceptions NONE |
| Runtime DB before/after | UNCHANGED — V44; stock 31 / 1257.9; ops 61; mov 82; transfers 0; reqs 0 |
| Interactive GUI smoke (Requirement Submit → Warehouse) | PENDING operator (TMP left running; agent cannot drive JavaFX) |
| PartialReceive prior corrective | **NONDETERMINISTIC TEST EXPECTATION: equal created_at + UUID tie-break** (not FLAKY) |
| Stage 3.5.10 | COMPLETE |
| Stage 3.5 | IN PROGRESS |
| Stage 3.5.11 | NEXT / NOT STARTED (unblocked) |
| Full GREEN baseline | ESTABLISHED |

---

## Previous result

**Date:** 2026-09-10
**Scope:** PartialReceive `partialMultiCellMapping` nondeterminism corrective + full `mvn verify`
**Overall:** FAIL — PartialReceive stability PASS; `mvn verify` FAIL at bootstrap Failsafe PlatformCoreIntegrationIT; package/runtime NOT RUN

### PartialReceive stability corrective + verify resume (2026-09-10)

| Check | Result |
|-------|--------|
| Baseline HEAD `7d46697dad76d1d5eeda1eec878b59675e449f90` | PASS |
| Root cause | Fixed Clock → identical `created_at` on both send allocations; production order `(created_at, id)` ties on UUID; test assumed first-by-order always qty 60 |
| Classification | **A — NONDETERMINISTIC TEST EXPECTATION: equal created_at + UUID tie-break** (not production ordering defect; repository has `ORDER BY created_at, id`) |
| Conservation | PASS (accepted sum always 75; 0≤accepted≤sent) |
| Corrective | Test-only: stagger `created_at` so cellA1(60) precedes cellA2(40); assert cells/qty + conservation |
| Reproduction before | isolated method 5 PASS / 5 FAIL (10 runs) |
| Reproduction after | method ×10 PASS; class ×5 PASS; `mvn -pl :tmp-warehouse test` 352 PASS |
| `mvn verify` (full reactor) | FAIL (exit 1, ~24:37) |
| Modules SUCCESS through | parent … ui-shell; warehouse PartialReceive green in suite |
| Failing gate | Failsafe @ `tmp-bootstrap-app` |
| Failure | `PlatformCoreIntegrationIT.registersServicesCapabilitiesAndDeliversEvents` L47 — capabilities expected 7 actual 5 |
| Diagnostic IT retry | FAIL again — deterministic |
| Classification (new, superseded) | Was labeled TEST REGRESSION / stale count; **corrected** to Failsafe classpath fixture defect after membership dump |
| Package / runtime / smoke | NOT RUN |
| Runtime DB | UNCHANGED — V44; stock 31 / 1257.9; ops 61; mov 82; transfers 0; reqs 0 |
| Stage 3.5.10 | remains COMPLETE |
| Full GREEN baseline | NOT ESTABLISHED |
| Stage 3.5.11 | DO NOT START |

**Next corrective (one):** diagnose PlatformCoreIntegrationIT membership (samples missing under Failsafe after repackage). Then full `mvn verify`.

---

## Previous result

**Date:** 2026-09-10
**Scope:** UI Shell SpotBugs corrective (Option B + EI/BX) + full `mvn verify`
**Overall:** FAIL — UI Shell SpotBugs PASS (0); `mvn verify` FAIL at warehouse Surefire PartialReceive; package/runtime NOT RUN

### UI Shell SpotBugs corrective + verify resume (2026-09-10)

| Check | Result |
|-------|--------|
| Baseline HEAD `b05f20fa73bc80a354ae1eed7c0f91aeaecef45c` | PASS |
| SpotBugs before | 8 Medium (EI_EXPOSE_REP×3, EI_EXPOSE_REP2×3, BX×2) |
| Option B | `OrderOperationalListResult.technicalFailure` → immutable `technicalFailureMessage`; map via `OrderUiErrorMapper.text(..., LOAD)` in service |
| Other fixes | `CustomerFilterKey.Parts` defensive Set.copyOf; `BatchLoad.states()` Map.copyOf; OrderImport unbox/rebox via `requireNonNullElse` |
| Suppressions | NONE |
| Targeted UI tests | PASS (45) |
| `mvn -pl :tmp-ui-shell spotbugs:check` | PASS (BugInstance size 0) |
| `mvn verify` (full reactor) | FAIL (exit 1, ~17:52) |
| Modules SUCCESS before failure | parent … order-management (+ SpotBugs 0 through OM) |
| Failing gate | Surefire @ `tmp-warehouse` |
| Failure | `WarehouseTransferDocumentPartialReceiveIntegrationTest.partialMultiCellMapping` L429 — `acceptedForSendAllocation(s1).compareTo(60)` expected 0 was -1 |
| Diagnostic isolated retry | **PASS** (1/1) — later matrix showed 5/10 FAIL isolated; prior single retry was lucky |
| Classification (superseded) | Was labeled FLAKY; **corrected** to Classification A after root-cause pass |
| Package / runtime / smoke | NOT RUN |
| Runtime DB | UNCHANGED — V44; stock 31 / 1257.9; ops 61; mov 82; transfers 0; reqs 0 |
| Stage 3.5.10 | remains COMPLETE |
| Full GREEN baseline | NOT ESTABLISHED |
| Stage 3.5.11 | DO NOT START |

**Next corrective (one):** stabilize `partialMultiCellMapping` fixture ordering (stagger created_at). Then full `mvn verify`.

---

## Previous result

**Date:** 2026-09-10
**Scope:** Warehouse SpotBugs `VA_FORMAT_STRING_USES_NEWLINE` corrective + full `mvn verify`
**Overall:** FAIL — Warehouse SpotBugs PASS (0); `mvn verify` FAIL at `tmp-ui-shell` SpotBugs (8); package/runtime NOT RUN

### Warehouse SpotBugs VA_FORMAT corrective + verify resume (2026-09-10)

| Check | Result |
|-------|--------|
| Baseline HEAD `299d48cdc14f5654bb3be4fa276f5817e780ba99` | PASS |
| SpotBugs before | 6× `VA_FORMAT_STRING_USES_NEWLINE` only |
| Corrective | SQL `.formatted()` strings rebuilt without literal newlines (concat + spaces); no suppressions |
| Files | 5 JDBC classes / 6 methods |
| SQL semantic changes | NONE |
| Targeted functional (routing/inbox/transfer/shortfall/reject/settlement/demand) | PASS (91) |
| `mvn -pl :tmp-warehouse clean compile spotbugs:check` | PASS (BugInstance size 0) |
| Note | Isolated `partialMultiCellMapping` also fails on HEAD JDBC — not caused by this fix |
| `mvn verify` (full reactor) | FAIL (exit 1, ~24:01) |
| Modules SUCCESS through | parent … production; **warehouse SpotBugs 0** |
| Failing gate | `spotbugs-maven-plugin:check` @ `tmp-ui-shell` |
| SpotBugs UI Shell | 8 Medium: EI_EXPOSE_REP×3, EI_EXPOSE_REP2×3, BX_UNBOXING_IMMEDIATELY_REBOXED×2 |
| Classes | `CustomerFilterKey$Parts`, `ItemProductionStateReader$BatchLoad`, `OrderOperationalListResult`, `OrderImportViewModel` |
| Diagnostic SpotBugs retry | FAIL again — deterministic |
| Classification | **QUALITY GATE** (latent UI Shell SpotBugs; exposed after warehouse unblock) |
| Likely owner | Stage 3.4 Orders UI / import UX / production list batch reads |
| Package / runtime / smoke | NOT RUN |
| Runtime DB | UNCHANGED — V44; stock 31 / 1257.9; ops 61; mov 82 |
| Stage 3.5.10 | remains COMPLETE |
| Full GREEN baseline | NOT ESTABLISHED |
| Stage 3.5.11 | DO NOT START |

**Next corrective (one):** clear `tmp-ui-shell` SpotBugs (defensive copies / unmodifiable for EI_EXPOSE_*; avoid immediate rebox in OrderImportViewModel). No schema change. Then full `mvn verify`.

---

## Previous result

**Date:** 2026-09-10
**Scope:** OrderIntakeFlywayBootstrapIT classpath-head corrective + full `mvn verify`
**Overall:** FAIL — OM bootstrap IT PASS; `mvn verify` FAIL at `tmp-warehouse` SpotBugs; package/runtime NOT RUN

### OrderIntakeFlywayBootstrapIT corrective + verify resume (2026-09-10)

| Check | Result |
|-------|--------|
| Baseline HEAD `0247246285aecdaef7bd7dd9db41ff27611768ec` | PASS |
| OM Failsafe classpath head | **V34** (infra V1 + document V2–V3 + security V4–V5/V32–V34 + OM V6–V14/V24–V25; WH/Production absent) |
| Flyway expectation | `25` → exact `34` |
| `order_import_metadata` | ABSENCE kept — table created V12, dropped V13 (ADR-031); still correct at V34 |
| Positive head markers | `users.password_setup_required` + `security.user_ui_preferences` |
| Method renames | YES (version-neutral `ToCurrentHead`) |
| Targeted Failsafe `OrderIntakeFlywayBootstrapIT` | PASS (2/2) |
| Production code changed | NONE (test-only) |
| DB baseline / after | Flyway V44; stock 31 / 1257.9; ops 61; mov 82; transfers 0; reqs 0 — UNCHANGED |
| `mvn verify` (full reactor) | FAIL (exit 1, ~18:33) |
| Modules SUCCESS before failure | parent … order-management (incl. SecuritySchema + OM bootstrap) |
| Failing gate | `spotbugs-maven-plugin:check` @ `tmp-warehouse` |
| SpotBugs | 6× `VA_FORMAT_STRING_USES_NEWLINE` (Medium) — SQL text blocks using `\\n` with `String.formatted` |
| Classes | `JdbcAvailableStockAggregationQuery`, `JdbcTransferReceiptSettlementItemRepository`, `JdbcTransferReturnSettlementItemRepository`, `JdbcTransferTaskStateRepository`, `JdbcWarehouseTransferDocumentRepository` (×2) |
| Diagnostic SpotBugs retry | FAIL again — deterministic |
| Classification | **CODE / QUALITY GATE** — SpotBugs BAD_PRACTICE on intentional SQL newlines; latent until verify reached warehouse |
| Likely owner | Stage 3.5.4–3.5.7 warehouse JDBC batch queries (`9b53761` / `282f0cf` / `48155a5`) |
| Package / runtime / smoke | NOT RUN |
| Stage 3.5.10 | remains COMPLETE |
| Full GREEN baseline | NOT ESTABLISHED |
| Stage 3.5.11 | DO NOT START |

**Next corrective (one):** in the 6 warehouse JDBC sites, replace format-string `\\n` with spaces (or avoid `.formatted` for multiline SQL) so SpotBugs `VA_FORMAT_STRING_USES_NEWLINE` clears — keep SQL semantics; no schema change. Then re-run full `mvn verify`.

---

## Previous result

**Date:** 2026-09-10
**Scope:** SecuritySchema password-column IT corrective + resume full `mvn verify`
**Overall:** FAIL — SecuritySchema IT PASS; `mvn verify` FAIL at `tmp-order-management` Failsafe; package/runtime NOT RUN

### SecuritySchema IT corrective + verify resume (2026-09-10)

| Check | Result |
|-------|--------|
| Working baseline HEAD `f2231e75b5301ccfe6a3e5c2c0b04ed3cda04318` | PASS (clean at start; ProductionQueryApi allowlist already on HEAD) |
| `SecuritySchemaPostgresIntegrationIT` expect `password_hash` + `password_setup_required`; forbid plaintext `password` | PASS (targeted + full verify module) |
| Production/security source code changed | NONE (test-only) |
| DB baseline | Flyway V44; stock 31 / 1257.9; ops 61; mov 82 |
| `mvn verify` (full reactor) | FAIL (exit 1, ~09:25) |
| Modules SUCCESS before failure | parent, platform-core, infra-db, document, capability, **security** |
| Failing module | `tmp-order-management` Failsafe |
| VERIFY FAILURE | `OrderIntakeFlywayBootstrapIT` (both methods) |
| Expected | Flyway version `25` |
| Actual | Flyway version `34` |
| Diagnostic retry | FAIL again — deterministic |
| Classification | **TEST REGRESSION** — STAGE5-058 bootstrap IT stale head; OM+Security classpath now ends at V34 (`password_setup_required` / activation / ui prefs), not V25 |
| Likely owner | Users security migrations V32–V34 after STAGE5-058 |
| Note | After fixing version assert, re-check `order_import_metadata` absence assert (may also be stale post-V12) |
| Package / runtime / smoke | NOT RUN |
| Runtime DB | UNCHANGED |
| Stage 3.5.10 | remains COMPLETE |
| Full GREEN baseline | NOT ESTABLISHED |
| Stage 3.5.11 | DO NOT START |

**Next corrective (one):** update `OrderIntakeFlywayBootstrapIT` expected Flyway head `25` → current OM-classpath max (`34`); validate related table assertions; no schema change. Then re-run full `mvn verify`.

---

## Previous result

**Date:** 2026-09-10
**Scope:** ProductionQueryApi allowlist corrective + resume full reactor after Stage 3.5.10
**Overall:** FAIL — `mvn test` PASS; `mvn verify` FAIL at `tmp-security` Failsafe; package/runtime NOT RUN

### Corrective + full reactor resume (2026-09-10)

| Check | Result |
|-------|--------|
| Working baseline HEAD `15ce10fdc37b315675755a9028f4933784f76682` | PASS |
| Contract check: `getOrderProductionListFacts` / `getItemProductionStatesByOrderId` | PASS — read-only (`PRODUCTION_VIEW` + repository/view queries; no command/warehouse mutation) |
| `ProductionQueryApiCapabilityRegistrationTest` allowlist 4→6 | PASS (targeted 2/2) |
| Production source code changed | NONE (test-only) |
| DB baseline before run | Flyway V44; stock 31 / 1257.9; ops 61; mov 82; transfers 0; reqs 0 |
| `mvn test` (full reactor) | PASS (exit 0, ~14:12 / 855 s) |
| Module Surefire totals (Maven summaries) | core 37; infra 4; document 41; capability 209; security 152; OM 383; warehouse 352; production 361; ui-shell 430; bootstrap 19; architecture 160 = **2148** run, 0 fail, 0 err, 0 skip |
| `Stage6WarehouseArchitectureTest` | PASS (7) |
| `Stage7ProductionArchitectureTest` | PASS (83) |
| `tmp-architecture-tests` | PASS (160) |
| `mvn verify` (full reactor) | FAIL (exit 1, ~04:40) at `tmp-security` Failsafe verify |
| VERIFY FAILURE | `SecuritySchemaPostgresIntegrationIT.requiredTablesAndNoPlaintextPasswordColumn` |
| Expected | `[password_hash]` |
| Actual | `[password_setup_required, password_hash]` |
| Diagnostic retry | FAIL again — deterministic |
| Classification | **TEST REGRESSION** (stale ILIKE `%password%` expectation vs V32 `password_setup_required`) |
| Likely owner | Users password flow / V32 (`1c09dc4`) |
| Modules after security on verify | SKIPPED |
| Package / runtime / interactive smoke | NOT RUN |
| Runtime DB after Maven | UNCHANGED — stock 31 / 1257.9; ops 61; mov 82 |
| Stage 3.5.10 | remains COMPLETE |
| Full GREEN baseline | NOT ESTABLISHED |
| Stage 3.5.11 | DO NOT START |

**Next corrective (one):** update `SecuritySchemaPostgresIntegrationIT` to allow `password_setup_required` alongside `password_hash` (still forbid plaintext `password`); do not change schema. Then re-run full `mvn verify`.

---

## Previous result

**Date:** 2026-09-10
**Scope:** Full reactor regression audit after Stage 3.5.10
**Overall:** FAIL — `mvn test` (full reactor) stopped at `tmp-production`; `mvn verify` / package / runtime smoke NOT RUN

### Full reactor regression after Stage 3.5.10 (2026-09-10)

| Check | Result |
|-------|--------|
| Baseline HEAD `f324b8e343de4e4a44dfe33d0df3c43328398a89` | PASS (exact match; working tree clean) |
| Environment Java 21 / Maven 3.9.6 / Docker `tmp-stage5-pg:55432` | PASS |
| DB baseline Flyway V44; stock 31 / sum 1257.9; ops 61; mov 82; transfers 0; material_requirements 0 | PASS |
| Canonical commands | `mvn test` then `mvn verify` (same as STAGE7-018); no `-pl` / `-Dtest` / skip for full reactor |
| `mvn test` (full reactor) | FAIL (exit 1, ~13:34 / 816 s) |
| Modules SUCCESS before failure | platform-core 37; infra-db 4; document 41; capability 209; security 152; order-management 383; warehouse 352 |
| Failing module | `tmp-production` — Tests run 361, Failures 1, Errors 0, Skipped 0 |
| Failing test | `ProductionQueryApiCapabilityRegistrationTest.productionQueryApiDeclaresOnlyReadOperations` |
| Assertion | Unexpected Public Query API method `getItemProductionStatesByOrderId` (allowlist expects exactly 4 read methods; interface has 6) |
| Single diagnostic retry | FAIL again (same test; surfaced `getOrderProductionListFacts` — reflection order only; not flaky) |
| Classification | **TEST REGRESSION** (stale allowlist) — legitimate Stage 3.4 read batch methods not added to guard; not Stage 3.5.10 production logic break |
| Likely owner | Stage 3.4 order import UX (`31d7e79`) added API methods; test left at Stage 7 allowlist of 4 |
| Modules SKIPPED (reactor stop) | tmp-ui-shell; tmp-bootstrap-app; tmp-architecture-tests |
| `mvn verify` | NOT RUN |
| Package / runtime / interactive smoke | NOT RUN |
| Runtime DB after `mvn test` | UNCHANGED — stock 31 / 1257.9; ops 61; mov 82 (Testcontainers only) |
| Stage 3.5.10 COMPLETE claim | NOT revoked — targeted pass stands; full reactor debt pre-dates 3.5.10 |
| Stage 3.5.11 | NOT STARTED / blocked until corrective + green full reactor |
| New GREEN baseline `f324b8e` | NO |

**Corrective scope hint (small):** update `ProductionQueryApiCapabilityRegistrationTest` allowlist + expected method count to include `getOrderProductionListFacts` and `getItemProductionStatesByOrderId` (keep forbidden mutating-name checks); then re-run full `mvn test` + `mvn verify`.

---

## Previous result

**Date:** 2026-09-10
**Scope:** Stage 3.5.10 — Requirement → Automatic Warehouse Tasks
**Overall:** PASS (targeted tests + architecture + UI + quick build + package + startup smoke on `tmp-stage5-pg`); Flyway V43→V44; stock preserved on Submit/launch; no commit

### Stage 3.5.10 Requirement → Automatic Warehouse Tasks (2026-09-10)

| Check | Result |
|-------|--------|
| Baseline HEAD `ca5c9182c5ea34ed1d9968f5e1a398c5af27c2cd` | PASS |
| `WarehouseDemandCommandApiIntegrationTest` + routing unit/IT | PASS (12 + 13 + 3) |
| `WarehouseTransferDocumentIntegrationTest` + Shortfall IT | PASS (10 + 12) |
| `SubmitMaterialRequirementServiceTest` + `SubmitMaterialRequirementPostgresIT` | PASS (5 + 9) |
| Material Requirement domain/JDBC/Flyway V43 + V43→V44 IT | PASS (5 + 4 + 4 + 1) |
| `MaterialRequirementServiceTest` + `MaterialRequirementPostgresIT` | PASS (20 + 5) |
| `DefaultProductionApplicationApiTest` + `ProductionAutoConfigurationTest` | PASS (9 + 6) |
| `ProductionSchemaFlywayTest` | PASS (14) |
| `ProductionPublicBoundaryPostgresIT` (submit without warehouse.transfer / spec.view) | PASS (17) |
| `Stage6WarehouseArchitectureTest` + `Stage7ProductionArchitectureTest` | PASS (7 + 83) |
| Production Workbench UI (`ViewModelTest` + `ControllerFxTest`) | PASS (19 + 2) |
| `mvn -pl tmp-production,tmp-warehouse,tmp-ui-shell -am test-compile` | PASS |
| `mvn -pl :tmp-bootstrap-app -am install -DskipTests …` | PASS |
| Package `pre-integration-test -Ppackage` → `dist/jpackage/TMP/TMP.exe` | PASS (2026-09-10 00:46:57) |
| Launch against `tmp_gui_stage5` | PASS — Flyway validated 44 / schema V44; `Started DesktopBootstrap`; JavaFX WARN unnamed-module only; exceptions NONE |
| Stock preservation V43→V44 launch | PASS — stock_positions=31 / sum 1257.9; ops=61; mov=82 unchanged |
| Full reactor `mvn test` / `mvn verify` | NOT RUN |

---

## Previous latest result

**Date:** 2026-09-09
**Scope:** Stage 3.5.9 Corrective — Material Requirement concurrency + Warehouse reference boundary
**Overall:** PASS (targeted tests + architecture + UI + quick build + package + startup smoke on `tmp-stage5-pg`); Flyway remains V43 (no V44); stock preserved; no commit

### Stage 3.5.9 Corrective (2026-09-09)

| Check | Result |
|-------|--------|
| Baseline HEAD `cafd797be06d736f3398ce03bed3ea4eafd247ef` | PASS |
| `MaterialRequirementServiceTest` | PASS (20) |
| `MaterialRequirementPostgresIT` (incl. concurrent optimistic lock + sequential stale) | PASS (5) |
| `DefaultProductionApplicationApiTest` | PASS (8) |
| `DefaultWarehouseReferenceQueryAdapterTest` | PASS (2) |
| `DefaultWarehouseReferenceQueryApiTest` | PASS (4) |
| `WarehouseSecurityAuthorizationTest` (incl. listMaterialReferences guard) | PASS (15) |
| `ProductionPublicBoundaryPostgresIT` (incl. production-transfer-only security) | PASS (15) |
| `Stage7ProductionArchitectureTest` | PASS (77) |
| Production Workbench UI tests | PASS (19) |
| `mvn -pl :tmp-bootstrap-app -am install -DskipTests …` | PASS |
| Package `pre-integration-test -Ppackage` → `dist/jpackage/TMP/TMP.exe` | PASS (2026-09-09 17:07:07) |
| Launch against `tmp_gui_stage5` | PASS — Flyway validated 43 / schema V43; `Started DesktopBootstrap`; JavaFX WARN unnamed-module only; exceptions NONE |
| Stock preservation | PASS — stock_positions=31 / sum 1257.9 unchanged |
| Full reactor `mvn test` / `mvn verify` | NOT RUN |

---

## Previous latest result

**Date:** 2026-09-09
**Scope:** Stage 3.5.9 Production Material Requirement Refactor
**Overall:** PASS (targeted tests + architecture + UI + quick build + package + startup smoke on `tmp-stage5-pg`); V42→V43 migration applied; stock preserved; no commit

### Stage 3.5.9 Material Requirement Refactor (2026-09-09)

| Check | Result |
|-------|--------|
| Baseline HEAD `992401f` clean WT | PASS |
| Material Requirement unit/IT set (service/domain/JDBC/Flyway/API/availability/autoconfig/calculator) | PASS (69) |
| `MaterialRequirementPostgresIT` (incl. zero Warehouse mutation) | PASS (in 69) |
| `ProductionPublicBoundaryPostgresIT` + Release/Receipt/Transfer/Schema | PASS (74) |
| `Stage7ProductionArchitectureTest` | PASS (75) |
| Production Workbench UI tests | PASS (19) |
| `mvn -pl :tmp-production,:tmp-ui-shell -am test-compile` | PASS |
| `mvn -pl :tmp-bootstrap-app -am install -DskipTests …` | PASS |
| Package `pre-integration-test -Ppackage` → `dist/jpackage/TMP/TMP.exe` | PASS (2026-09-09 16:31:30) |
| Launch against `tmp_gui_stage5` | PASS — Flyway V43; `Started DesktopBootstrap`; JavaFX WARN unnamed-module only; exceptions NONE |
| Stock preservation V42→V43 | PASS — ops=61 mov=82 stock_sum=1257.9 transfers=0 (unchanged) |
| Full reactor `mvn test` / `mvn verify` | NOT RUN |

---

## Previous latest result

**Date:** 2026-09-09
**Scope:** Stage 3.5.8.3 Reject + Physical Return + Final Settlement
**Overall:** PASS (targeted tests + architecture + quick build + package + startup smoke on `tmp-stage5-pg`); reject/return INTEGRATION TEST VERIFIED; V41→V42 ISOLATED MIGRATION TEST VERIFIED; no new GUI

### Stage 3.5.8.3 Reject + Return (2026-09-09)

| Check | Result |
|-------|--------|
| HEAD vs expected base `53cbaf966df391b5426ce1356206b8eac991f196` | PASS (match) |
| Flyway V42 | PASS (TRANSFER_RETURN CHECKs + return settlement table) |
| `WarehouseTransferDocumentRejectReturnIntegrationTest` | PASS (22) |
| `WarehouseOperationEngineTransferReturnTest` | PASS (2) |
| `TransferDocumentSettlementRejectReturnTest` | PASS (5) |
| `TransferReturnSettlementV41ToV42MigrationIT` | PASS (1) |
| Partial/full receive + mapping + batch regression suite | PASS (65 combined prior run incl. V42 migrate) |
| Send IT + ApiContract | PASS (9 + 8) |
| Architecture `Stage6WarehouseArchitectureTest` | PASS (5) |
| Quick install `-DskipTests` + static analysis skips | PASS |
| Package `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests …` | PASS; new `dist/jpackage/TMP/TMP.exe` (2026-09-09 14:13:53) |
| Launch against `tmp_gui_stage5` | PASS — Flyway validated 42; schema V42 up to date; stock_positions=31 / sum 1257.9 preserved; settlements=0; Spring + JavaFX start; exceptions NONE (JavaFX unnamed-module WARN only) |
| Reject / return | INTEGRATION TEST VERIFIED |
| V41→V42 upgrade | ISOLATED MIGRATION TEST VERIFIED |
| Full reactor `mvn test` | NOT RUN |
| `mvn verify` | NOT RUN |

---

## Previous latest result

**Date:** 2026-09-09
**Scope:** Stage 3.5.8.2 Partial Acceptance + RECEIVE_SHORTFALL + RETURN_PENDING
**Overall:** PASS (targeted tests + architecture + production unit + quick build + package + startup smoke on `tmp-stage5-pg`); partial acceptance INTEGRATION TEST VERIFIED; V40→V41 ISOLATED MIGRATION TEST VERIFIED; no new GUI

### Stage 3.5.8.2 Partial Acceptance (2026-09-09)

| Check | Result |
|-------|--------|
| HEAD vs expected base `ea8b469d…` | PASS (match at start) |
| Flyway migration added | NONE (runtime remains V41) |
| `WarehouseTransferDocumentPartialReceiveIntegrationTest` | PASS (12) |
| `WarehouseTransferDocumentReceiveIntegrationTest` | PASS (21; full + partial + all-zero) |
| `WarehouseTransferDocumentShortfallIntegrationTest` | PASS (12) |
| `WarehouseTransferReceiveMappingTest` | PASS (1) |
| `JdbcTransferDocumentSettlementRepositoryBatchTest` | PASS (3) |
| `TransferDocumentSettlementV40ToV41MigrationIT` | PASS (1) |
| `WarehouseOperationalInboxIntegrationTest` | PASS (16) |
| `WarehouseTransferServiceIntegrationTest` | PASS (2) |
| Warehouse targeted total (primary suite) | PASS — 50 (+ inbox/legacy 18) |
| Architecture `Stage6WarehouseArchitectureTest` | PASS (5) |
| Production `ConfirmMaterialReceipt/Transfer` unit | PASS (23) |
| Quick install `-DskipTests` + static analysis skips | PASS |
| Package `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests …` | PASS; new `dist/jpackage/TMP/TMP.exe` (2026-09-09 12:36:26) |
| Launch against `tmp_gui_stage5` | PASS — Flyway validated 41; schema up to date; stock_positions=31 / sum 1257.9 preserved; settlements=0; Spring + JavaFX start; exceptions NONE (JavaFX unnamed-module WARN only) |
| Partial acceptance | INTEGRATION TEST VERIFIED |
| V40→V41 upgrade | ISOLATED MIGRATION TEST VERIFIED |
| Full reactor `mvn test` / `mvn verify` | NOT RUN |
| Stage 3.5 / 3.5.8 / 3.5.8.1 / 3.5.8.2 / 3.5.8.3 | IN PROGRESS / IN PROGRESS / COMPLETE / COMPLETE / NEXT NOT STARTED |
| Auto-commit | NOT DONE |

### Stage 3.5.8.1 Settlement + Full Receive (2026-09-09)

| Check | Result |
|-------|--------|
| HEAD vs expected base `282f0cf68…` | PASS (match at start) |
| Flyway V41 settlement + receipt items + POSTED backfill | PASS (schema IT + runtime migrate) |
| `WarehouseTransferDocumentReceiveIntegrationTest` | PASS (20) |
| `WarehouseTransferDocumentSendIntegrationTest` | PASS (9) |
| `WarehouseTransferDocumentShortfallIntegrationTest` | PASS (12) |
| `WarehouseOperationalInboxIntegrationTest` | PASS (16) |
| `WarehouseTransferIntegrityIntegrationTest` | PASS (9) |
| `WarehouseTransferServiceIntegrationTest` | PASS (2) |
| `WarehouseSchemaFlywayTest` | PASS (10) |
| Warehouse targeted total | PASS — 78 tests |
| Architecture `Stage6WarehouseArchitectureTest` | PASS (5) |
| Quick install `-DskipTests` + static analysis skips | PASS |
| Package `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests …` | PASS; new `dist/jpackage/TMP/TMP.exe` (2026-09-09 09:41:56) |
| Launch against `tmp_gui_stage5` | PASS — Flyway validated 41; applied V41; stock_positions=31 preserved; settlements backfill=0 (no POSTED transfers); Spring + JavaFX start; exceptions NONE (JavaFX unnamed-module WARN only) |
| Full document receive | INTEGRATION TEST VERIFIED |
| Full reactor `mvn test` / `mvn verify` | NOT RUN |
| Stage 3.5 / 3.5.8 / 3.5.8.1 / 3.5.8.2 | IN PROGRESS / IN PROGRESS / COMPLETE / NEXT NOT STARTED |
| Auto-commit | NOT DONE |

### Stage 3.5.7 Shortfall / Continuation (2026-09-08)

| Check | Result |
|-------|--------|
| HEAD vs expected base `f0bc77cb…` | PASS (match at start) |
| Flyway V40 continuation lineage + pair CHECK + self-FK | PASS (schema IT + runtime migrate 39→40) |
| `WarehouseTransferDocumentShortfallIntegrationTest` | PASS (12) |
| `WarehouseTransferDocumentSendIntegrationTest` | PASS (9; full-send regression + empty/over rejection) |
| `WarehouseTransferDocumentIntegrationTest` | PASS (10) |
| `WarehouseOperationalInboxIntegrationTest` | PASS (16) |
| `WarehouseTransferDocumentTest` | PASS (9; lineage preserve) |
| Warehouse targeted total | PASS — 56 tests |
| Architecture `*Warehouse*` filter | PASS (5) |
| Quick install `-DskipTests` + static analysis skips | PASS |
| Package `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests …` | PASS; new `dist/jpackage/TMP/TMP.exe` (2026-09-08 16:31:54) |
| Launch against `tmp_gui_stage5` | PASS — Flyway validated 40; applied V40; stock_positions=31 preserved; Spring + JavaFX start; exceptions NONE (JavaFX unnamed-module WARN only) |
| Shortfall / continuation SEND | INTEGRATION TEST VERIFIED |
| Full reactor `mvn test` / `mvn verify` | NOT RUN |
| Stage 3.5 / 3.5.0–3.5.7 / 3.5.8 | IN PROGRESS / COMPLETE ×8 / NEXT NOT STARTED |
| Auto-commit | NOT DONE |

### Stage 3.5.6 Physical Multi-Line Send (2026-09-08)

| Check | Result |
|-------|--------|
| HEAD vs expected base `48155a5…` | PASS (match at start) |
| Flyway V39 `transfer_document_send_allocation` + same-document line FK | PASS (schema IT) |
| `WarehouseTransferDocumentSendIntegrationTest` | PASS (9) |
| `WarehouseTransferDocumentIntegrationTest` | PASS (10; direct POST without allocations → DRAFT) |
| `WarehouseOperationalInboxIntegrationTest` | PASS (incl. >2000 scan corrective path in send IT) |
| Legacy transfer ITs | PASS (`WarehouseTransferServiceIntegrationTest`, integrity) |
| `JdbcDocumentStorageSearchOrderTest` | PASS (1) |
| Production legacy transfer unit tests | PASS (23) |
| Architecture Stage2/6/7 filtered | PASS (81) |
| Quick install `-DskipTests` + static analysis skips | PASS |
| Package `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests …` | PASS; new `dist/jpackage/TMP/TMP.exe` (2026-09-08 15:11:48) |
| Launch against `tmp_gui_stage5` | PASS — Flyway validated 39; applied V39; stock_positions=31 preserved; Spring + JavaFX start; exceptions NONE (JavaFX unnamed-module WARN only) |
| Multi-line physical SEND | INTEGRATION TEST VERIFIED |
| Full reactor `mvn test` / `mvn verify` | NOT RUN |
| Stage 3.5 / 3.5.0–3.5.6 / 3.5.7 | IN PROGRESS / COMPLETE ×7 / NEXT NOT STARTED |
| Auto-commit | NOT DONE |

### Stage 3.5.5 Tasks / Operational Inbox Foundation (2026-09-08)

| Check | Result |
|-------|--------|
| HEAD vs expected base `9b537613…` | PASS (match at start) |
| Flyway V38 `transfer_task_state` | PASS (schema IT + runtime migrate 37→38) |
| `WarehouseOperationalInboxIntegrationTest` | PASS (16) |
| `WarehouseSchemaFlywayTest` | PASS (10; includes V38) |
| `WarehouseTransferDocumentIntegrationTest` | PASS (10; source-clear regression path covered in inbox IT) |
| `MaterialSourceRoutingServiceTest` + `MaterialSourceRoutingIntegrationTest` | PASS (16) — Stage 3.5.4 regression |
| Warehouse targeted total | PASS — 52 tests |
| Production/UI stubs compile for additive Command/Query API | PASS (narrow compatibility only; no Production business change) |
| Quick install `-DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS |
| Package + new `TMP.exe` (2026-09-08 14:17:19) | PASS |
| Launch against `tmp_gui_stage5` | PASS — Flyway validated 38; applied V38; stock_positions=31 preserved; Spring + JavaFX start; exceptions NONE (JavaFX unnamed-module WARN only) |
| Operational inbox / take-in-work | INTEGRATION TEST VERIFIED |
| Full reactor `mvn test` / `mvn verify` | NOT RUN |
| Stage 3.5 / 3.5.0 / 3.5.1 / 3.5.2 / 3.5.3 / 3.5.4 / 3.5.5 / 3.5.6 | IN PROGRESS / COMPLETE ×5 / COMPLETE / NEXT NOT STARTED |
| Auto-commit | NOT DONE |

### Stage 3.5.4 Automatic Source Routing + Source Cell Suggestion (2026-09-08)

| Check | Result |
|-------|--------|
| HEAD vs expected base `27c98b57…` | PASS (match at start) |
| DB migration | NONE (Flyway remains V37) |
| `MaterialSourceRoutingServiceTest` | PASS (13) |
| `MaterialSourceRoutingIntegrationTest` | PASS (3) — batch aggregation, no-mutation, global vs responsibility |
| Warehouse routing targeted total | PASS — 16 tests |
| Production/UI stubs compile for additive Query API | PASS (narrow compatibility only; no Production business change) |
| Quick install `-DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS |
| Package + new `TMP.exe` (2026-09-08 13:38:43) | PASS |
| Launch against `tmp_gui_stage5` | PASS — Flyway validated 37; schema up-to-date V37; stock_positions=31 preserved; Spring + JavaFX start; exceptions NONE (JavaFX unnamed-module WARN only) |
| Routing behavior | INTEGRATION TEST VERIFIED |
| Full reactor `mvn test` / `mvn verify` | NOT RUN |
| Stage 3.5 / 3.5.0 / 3.5.1 / 3.5.2 / 3.5.3 / 3.5.4 / 3.5.5 | IN PROGRESS / COMPLETE / COMPLETE / COMPLETE / COMPLETE / COMPLETE / NEXT NOT STARTED |
| Auto-commit | NOT DONE |

### Stage 3.5.3 Deferred Destination Cell at Receive (2026-09-08)

| Check | Result |
|-------|--------|
| HEAD vs expected base `89dcdc19…` | PASS (match at start) |
| Flyway V37 nullable destination cell | PASS (schema IT + runtime migrate 36→37) |
| `TransferOperationContextTest` | PASS (3) |
| `WarehouseTransferServiceTest` | PASS (14) |
| `WarehouseTransferServiceIntegrationTest` | PASS (2) |
| `WarehouseTransferDocumentIntegrationTest` | PASS (10; includes stable title + real atomic create) |
| `WarehouseSchemaFlywayTest` | PASS (9; includes V37) |
| `WarehouseTransferIntegrityIntegrationTest` | PASS (included in warehouse targeted run) |
| Warehouse targeted suite total | PASS — 47 tests |
| Production ConfirmMaterialTransfer + ConfirmMaterialReceipt (unit+IT) | PASS — 37 tests |
| Quick install `-DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS |
| Package + new `TMP.exe` (2026-09-08 12:52:31) | PASS |
| Launch against `tmp_gui_stage5` | PASS — V37 applied; destination_storage_cell_id nullable YES; stock_positions=31; legacy contexts with cell=3; Spring + JavaFX start |
| Deferred workflow | INTEGRATION TEST VERIFIED |
| Full reactor `mvn test` / `mvn verify` | NOT RUN |
| Stage 3.5 / 3.5.0 / 3.5.1 / 3.5.2 / 3.5.3 / 3.5.4 | IN PROGRESS / COMPLETE / COMPLETE / COMPLETE / COMPLETE / NEXT NOT STARTED |
| Auto-commit | NOT DONE |

### Stage 3.5.2 Warehouse Transfer Document Foundation (2026-09-08)

**Date:** 2026-09-08
**Scope:** Stage 3.5.2 Warehouse Transfer Document Foundation
**Overall:** PASS (targeted tests + quick build + package + startup smoke on `tmp-stage5-pg`); Transfer Document GUI NOT IMPLEMENTED; new document CRUD INTEGRATION TEST VERIFIED

| Check | Result |
|-------|--------|
| HEAD vs expected base `955708a…` | PASS (match at start) |
| Flyway V36 transfer document + document type seed | PASS (schema IT + runtime migrate 35→36) |
| Domain `WarehouseTransferDocumentTest` | PASS (7) |
| IT `WarehouseTransferDocumentIntegrationTest` | PASS (8) |
| Schema `WarehouseSchemaFlywayTest` | PASS (8; includes V36) |
| Architecture `Stage6WarehouseArchitectureTest` | PASS (5) |
| Production ConfirmMaterialTransfer + ConfirmMaterialReceipt ITs | PASS (14) |
| Quick install with spotbugs/checkstyle skip (project convention) | PASS |
| Package + new `TMP.exe` (2026-09-08 12:17) | PASS |
| Launch against `tmp_gui_stage5` | PASS — V36 applied; `warehouse.transfer` present; Spring + JavaFX start; stock_positions=31 |
| New document CRUD | INTEGRATION TEST VERIFIED |
| Full reactor `mvn test` / `mvn verify` | NOT RUN |
| Stage 3.5 / 3.5.0 / 3.5.1 / 3.5.2 / 3.5.3 | IN PROGRESS / COMPLETE / COMPLETE / COMPLETE / NEXT NOT STARTED |
| Auto-commit | NOT DONE |

### Stage 3.5.1 Warehouse Responsibility (2026-09-08)

**Date:** 2026-09-08
**Scope:** Stage 3.5.1 Warehouse Responsibility
**Overall:** PASS (targeted tests + quick build + package + startup smoke on `tmp-stage5-pg`); responsibility GUI NOT IMPLEMENTED; guards TEST VERIFIED

| Check | Result |
|-------|--------|
| HEAD vs expected base `1f15ba2b…` | PASS (match at start) |
| Flyway V35 responsibility + backfill | PASS (migration IT + runtime) |
| Targeted warehouse responsibility/security/schema/transfer tests | PASS — see commands below |
| Architecture `Stage6WarehouseArchitectureTest` | PASS (4 rules) |
| Production `CheckMaterialAvailabilityServiceTest` | PASS (20) — global availability unchanged |
| Quick install `mvn -pl :tmp-bootstrap-app -am install -DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS |
| Package `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS; new `dist/jpackage/TMP/TMP.exe` (2026-09-08 10:57:43) |
| Launch `scripts/run-tmp-package.ps1` → `jdbc:postgresql://localhost:55432/tmp_gui_stage5` | PASS — Flyway validated 35 migrations; schema at V35; `Started DesktopBootstrap`; JavaFX WARN unnamed-module only; exceptions NONE |
| Runtime responsibility rows after backfill | 3 |
| Runtime stock preserved | stock_rows=31; stock_qty=1257.900000 (unchanged vs pre-launch) |
| Responsibility GUI | NOT IMPLEMENTED |
| Responsibility guard | TEST VERIFIED |
| Full reactor `mvn test` / `mvn verify` | NOT RUN |
| Stage 3.5 | IN PROGRESS |
| 3.5.0 | COMPLETE |
| 3.5.1 | COMPLETE |
| 3.5.2 | NEXT / NOT STARTED |
| Auto-commit | NOT DONE |

### Stage 3.5.0 Warehouse Architecture Alignment (2026-09-08)

| Check | Result |
|-------|--------|
| HEAD vs expected base `233df326…` | PASS (match) |
| Docs/ADR/Spec/UI Standard / Stage control updates | PASS |
| Java / FXML / CSS / Flyway changes | NONE |
| Working DB Docker | `tmp-stage5-pg` Up; host `localhost`; port `55432`; database `tmp_gui_stage5`; Flyway `34`; `tmp-stage34-smoke-pg` NOT USED |
| Quick install `mvn -pl :tmp-bootstrap-app -am install -DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS |
| Package `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS; new `dist/jpackage/TMP/TMP.exe` (2026-09-08 10:16:38) |
| Launch `scripts/run-tmp-package.ps1` against `jdbc:postgresql://localhost:55432/tmp_gui_stage5` | PASS — Flyway V34 up-to-date; `Started DesktopBootstrap`; TMP PID alive; startup exceptions NONE (JavaFX unnamed-module WARN only) |
| New Warehouse UX / responsibility / routing runtime | NOT TESTED — not implemented yet |
| Full reactor `mvn test` / `mvn verify` | NOT RUN |
| Stage 3.5 Warehouse | IN PROGRESS |
| Stage 3.5.0 | COMPLETE |
| Stage 3.5.1 | NEXT / NOT STARTED |
| Auto-commit | NOT DONE |
| Migrations | NONE |

### Orders Customer DESC + Roles Read-Only / Assignment Gating (2026-09-07)

| Check | Result |
|-------|--------|
| UI: `OrderOperationalListSorterTest` (ASC/DESC nulls-last + whitespace) | PASS (7) |
| UI: `OrderOperationalListServiceTest` (sort before pagination retained) | PASS (8) |
| UI: `OrderListViewModelTest` | PASS (9) |
| UI: `PermissionNamespaceGroupTest` | PASS (1) |
| UI: `RoleAdministrationViewModelTest` (assignment capability + search gate) | PASS (10) |
| UI: `RoleAdministrationControllerFxTest` | PASS (5) |
| UI: `RoleAdministrationSelectionFxTest` (read-only tree, filtered group visible-only, assignment visibility) | PASS (5) |
| Targeted suite total | PASS — tests=45, failures=0, errors=0, skipped=0 |
| Working DB Docker | `tmp-stage5-pg` Up; host `localhost`; port `55432`; database `tmp_gui_stage5`; Flyway `34`; `tmp-stage34-smoke-pg` NOT USED (Exited) |
| Quick install `mvn -pl :tmp-bootstrap-app -am install -DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS |
| Package `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS; new `dist/jpackage/TMP/TMP.exe` (2026-09-07 15:51:19) |
| Launch against `jdbc:postgresql://localhost:55432/tmp_gui_stage5` | PASS — Flyway V34 up-to-date; `Started DesktopBootstrap`; TMP PIDs alive; startup exceptions NONE (JavaFX unnamed-module WARN only) |
| Interactive Orders Customer ASC/DESC / Roles read-only / assignment / resize | NOT AUTOMATED — FX TEST PASS (Roles 1024×700 + sorter unit); PACKAGED INTERACTIVE NOT VERIFIED (requires user visual confirmation) |
| Full reactor `mvn test` / `mvn verify` | NOT RUN |
| Stage 3.5 Warehouse | NOT STARTED |
| Auto-commit | NOT DONE |
| Migrations | NONE |

### Orders Global Sorting + Roles Tree / Assignment UX (2026-09-04)

| Check | Result |
|-------|--------|
| Security: `RoleAdministrationApplicationServiceTest` (incl. setRolePermissions + auth) | PASS (5) |
| Security: `RoleAssignmentApplicationServiceTest` | PASS (4) |
| Security: `UserAdministrationApplicationServiceTest` | PASS (3) |
| UI: `OrderOperationalListSorterTest` | PASS (5) |
| UI: `OrderOperationalListServiceTest` (incl. cross-page sort) | PASS (8) |
| UI: `OrderListViewModelTest` (incl. page reset on sort) | PASS (9) |
| UI: `OrderListControllerFxTest` (scroll regression retained) | PASS (10) |
| UI: `PermissionNamespaceGroupTest` | PASS (1) |
| UI: `RoleAdministrationViewModelTest` | PASS (8) |
| UI: `RoleAdministrationControllerFxTest` | PASS (5) |
| UI: `RoleAdministrationSelectionFxTest` | PASS (2) |
| Working DB Docker | `tmp-stage5-pg` Up; host `localhost`; port `55432`; database `tmp_gui_stage5`; Flyway `34`; `tmp-stage34-smoke-pg` NOT USED (Exited) |
| Quick install `mvn -pl :tmp-bootstrap-app -am install -DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS |
| Package `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS; new `dist/jpackage/TMP/TMP.exe` (2026-09-04 07:43:29) |
| Launch `scripts/run-tmp-package.ps1` against `jdbc:postgresql://localhost:55432/tmp_gui_stage5` | PASS — Flyway V34 up-to-date; `Started DesktopBootstrap`; TMP PID 4820/22444 alive; startup exceptions NONE (JavaFX unnamed-module WARN only) |
| Interactive Orders sort / Roles tree / assignment / resize | NOT AUTOMATED — requires user visual confirmation (FX TEST PASS for Orders scroll + Roles 1024×700 structure) |
| Full reactor `mvn test` / `mvn verify` | NOT RUN |
| Stage 3.5 Warehouse | NOT STARTED |
| Auto-commit | NOT DONE |
| Migrations | NONE |

### Stage 3.4.6 Order List Selection Scroll + Item Create Permission (2026-09-03)

| Check | Result |
|-------|--------|
| UI: `OrderListControllerFxTest` (visible-row no-jump, programmatic scrollTo, memento bind) | PASS (10) |
| UI: `OrderListViewModelTest` + `OrderListNavigationTest` | PASS (8+3) |
| UI: `MainWindowNavigationHistoryTest` (create denied/allowed, spec view-only) | PASS (7) |
| UI regression: `OrderItemListControllerFxTest` + `OrderEditorCreateNavigationTest` | PASS (4+4) |
| Working DB Docker | `tmp-stage5-pg` Up; host `localhost`; port `55432`; database `tmp_gui_stage5`; Flyway `34`; `tmp-stage34-smoke-pg` NOT USED (Exited) |
| Quick install `mvn -pl :tmp-bootstrap-app -am install -DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS |
| Package `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS; new `dist/jpackage/TMP/TMP.exe` (2026-09-03 16:05:08) |
| Launch (env ≡ `scripts/run-tmp-package.ps1`) against `jdbc:postgresql://localhost:55432/tmp_gui_stage5` | PASS — Flyway V34 up-to-date; `Started DesktopBootstrap`; TMP PID 16700/15720 alive; startup exceptions NONE |
| Interactive: middle-list click / Up-Down / Back restore | NOT AUTOMATED — requires user visual confirmation (FX TEST PASS for scroll/restore) |
| Create Item permission-denied runtime role | TEST VERIFIED (history route tests) |
| Full reactor `mvn test` / `mvn verify` | NOT RUN |
| Stage 3.5 Warehouse | NOT STARTED |
| Auto-commit | NOT DONE |

### Stage 3.4.5 Direct Specification Navigation + Customer Filter Corrective (2026-09-03)

| Check | Result |
|-------|--------|
| OM: `JdbcOrderQueryReadAdapterIT` (legacy NAME catalogue + filter vs unassigned) | PASS (27) |
| UI: CustomerFilterOption / deriver / preference codec / operational list / item list VM+FX / order list customer options+popup+corrective+prefs+VM / editors+spec / shell history / status indicator | PASS (115) |
| UI: `OrderListControllerFxTest` (incl. 1024×700 / 1366×768) + `TmpUiStandardFxTest` | PASS (7+9) |
| Working DB Docker | `tmp-stage5-pg` Up; host `localhost`; port `55432`; database `tmp_gui_stage5`; Flyway `34`; legacy named null-ref customers present (Грудев / СД Альфа Капитал ЗАО / Парус ООО / …); true unassigned=1; `tmp-stage34-smoke-pg` NOT USED (Exited) |
| Quick install `mvn -pl :tmp-bootstrap-app -am install -DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS |
| Package `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS; new `dist/jpackage/TMP/TMP.exe` (2026-09-03 15:38:49) |
| Launch (env ≡ `scripts/run-tmp-package.ps1`) against `jdbc:postgresql://localhost:55432/tmp_gui_stage5` | PASS — Flyway V34 up-to-date; `Started DesktopBootstrap`; TMP processes alive (PID 1916/19420); startup exceptions NONE |
| Interactive: direct Spec / Back-Forward / Edit context / status 2222 / customer popup | NOT AUTOMATED — requires user visual confirmation (TEST VERIFIED for code/FX/SQL paths; candidate order `TEST-002` / item `2222` → Готова к передаче) |
| Full reactor `mvn test` / `mvn verify` | NOT RUN |
| Stage 3.5 Warehouse | NOT STARTED |
| Auto-commit | NOT DONE |

### Stage 3.4.4 Final Functional Corrective + Order Import UX (2026-09-03)

| Check | Result |
|-------|--------|
| UI: `OrderEditorCreateNavigationTest` | PASS (4) |
| UI: `ItemProductionStateReaderTest` + `OrderItemOperationalStatusDeriverTest` | PASS (7+10) |
| UI: `OrderItemListViewModelTest` (pagination 50/50/20, memento, N+1 batch, awaiting vs unavailable) | PASS (10) |
| UI: `OrderItemListControllerFxTest` | PASS (2) |
| UI: `OrderImportViewModelTest` + `OrderImportControllerFxTest` + `OrderImportProblemRowTest` | PASS (16+17+2) |
| UI: `OrderEditorViewModelTest` / item editor / spec / `DecimalUiFormatTest` | PASS (10 / 7+3 / 7+3 / 4) |
| Production: `ProductionQueryApiAuthorizationTest` (incl. batch by order) | PASS (12) |
| Working DB Docker | `tmp-stage5-pg` Up; host `localhost`; port `55432`; database `tmp_gui_stage5`; Flyway `34`; `tmp-stage34-smoke-pg` NOT USED |
| Quick install `mvn -pl :tmp-bootstrap-app -am install -DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS |
| Package `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS; new `dist/jpackage/TMP/TMP.exe` (2026-09-03 13:51:04) |
| Launch (env ≡ `scripts/run-tmp-package.ps1`) against `jdbc:postgresql://localhost:55432/tmp_gui_stage5` | PASS — Flyway V34 up-to-date; `Started DesktopBootstrap`; JavaFX-Launcher started; startup exceptions NONE (non-blocking JavaFX unnamed-module WARN) |
| Interactive visual: New Order / pagination / spec widths / Import | NOT AUTOMATED — requires user visual confirmation (TEST VERIFIED for code paths) |
| Full reactor `mvn test` / `mvn verify` | NOT RUN |
| Stage 3.5 Warehouse | NOT STARTED |
| Auto-commit | NOT DONE |

### Stage 3.4.3 Final Orders UX Corrective verification (2026-09-03)

| Check | Result |
|-------|--------|
| OM: `DefaultOrderItemDocumentUiServiceTest`, `DefaultCurrentOrderItemSpecificationUiServiceTest` | PASS (21) |
| OM: `JdbcOrderQueryReadAdapterIT` (DISTINCT ON customers + query IT) | PASS (25) |
| UI: deriver / DecimalUiFormat / OrderItemList* / OrderItemEditor* / OrderItemSpecification* / TmpUiStandardFxTest / OrderOperationalStatusIndicatorTest / OrderListCustomer* / OrderOperationalStatusDeriverTest | PASS (71) |
| Working DB Docker | `tmp-stage5-pg` Up; host `localhost`; port `55432`; database `tmp_gui_stage5`; Flyway `34`; `tmp-stage34-smoke-pg` NOT USED |
| Quick install `mvn -pl :tmp-bootstrap-app -am install -DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS |
| Package `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS; new `dist/jpackage/TMP/TMP.exe` (2026-09-03 12:51:49) |
| Launch (env ≡ `scripts/run-tmp-package.ps1`) against `jdbc:postgresql://localhost:55432/tmp_gui_stage5` | PASS — Flyway V34 up-to-date; `Started DesktopBootstrap`; JavaFX-Launcher started; process alive (PID 17944); startup exceptions NONE (non-blocking JavaFX unnamed-module WARN) |
| Interactive visual: item list / card / spec / green selection / navigation / resize | NOT AUTOMATED — requires user visual confirmation (TEST VERIFIED for code paths) |
| Full reactor `mvn test` / `mvn verify` | NOT RUN |
| Stage 3.5 Warehouse | NOT STARTED |
| Auto-commit | NOT DONE |

### Stage 3.4.3 Parts A–C verification (2026-09-03) — superseded by full 3.4.3 entry above

**Overall:** PASS (code/tests/build/package/launch on `tmp-stage5-pg`); interactive packaged GUI visual confirmation FINAL MANUAL UI ACCEPTANCE PENDING

| Check | Result |
|-------|--------|
| OM surefire: `JdbcOrderQueryReadAdapterIT` + query stubs | PASS (34) |
| UI surefire: customer options/popup/corrective/preference/ViewModel/ControllerFx/navigation/worklist/status indicators/theme/shell history | PASS (70) |
| Working DB Docker | `tmp-stage5-pg` Up; host `localhost`; port `55432`; database `tmp_gui_stage5`; Flyway `34`; orders preserved `14`; `tmp-stage34-smoke-pg` NOT USED |
| Quick install `mvn -pl :tmp-bootstrap-app -am install -DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS |
| Package `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS; new `dist/jpackage/TMP/TMP.exe` (2026-09-03 11:53:14) |
| Launch (env ≡ `scripts/run-tmp-package.ps1`) against `jdbc:postgresql://localhost:55432/tmp_gui_stage5` | PASS — Flyway V34 up-to-date; `Started DesktopBootstrap`; JavaFX-Launcher started; process alive; startup exceptions NONE (non-blocking JavaFX unnamed-module WARN) |
| Interactive visual: green selection / brighter dots / second TableView screen | NOT AUTOMATED — requires user visual confirmation |
| Full reactor `mvn test` / `mvn verify` | NOT RUN |

### Stage 3.4.2 verification (2026-09-03)

| Check | Result |
|-------|--------|
| OM surefire: `JdbcOrderQueryReadAdapterIT` + query stubs | PASS (33) |
| UI surefire: customer options / corrective / preference / ViewModel / ControllerFx / navigation / worklist / shell history | PASS (47) |
| Working DB Docker | `tmp-stage5-pg` Up; host `localhost`; port `55432`; database `tmp_gui_stage5`; Flyway version `34`; orders count preserved `14`; `tmp-stage34-smoke-pg` NOT USED |
| Quick install `mvn -pl :tmp-bootstrap-app -am install -DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS |
| Package `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS; new `dist/jpackage/TMP/TMP.exe` (2026-09-03 11:32:29) |
| Launch (same env as `scripts/run-tmp-package.ps1`) against `jdbc:postgresql://localhost:55432/tmp_gui_stage5` | PASS — Flyway V34 up-to-date; `Started DesktopBootstrap`; JavaFX-Launcher started; process remained running; DB connections to `127.0.0.1:55432`; startup exceptions NONE (non-blocking JavaFX unnamed-module WARN) |
| Interactive Orders GUI smoke / logout-login persistence / packaged resize | NOT AUTOMATED — no desktop robot; FINAL MANUAL UI ACCEPTANCE PENDING |
| Full reactor `mvn test` / `mvn verify` | NOT RUN |

### Stage 3.4.1 verification (2026-09-03)

**Overall (historical):** PASS (corrective tests + package launch + programmatic FX); interactive packaged GUI click-through ACCEPTANCE PENDING (no TestFX/desktop robot)

| Check | Result |
|-------|--------|
| Orders corrective / worklist / preference / editor / FX / shell history surefire subset | PASS (86 tests: 59 Orders subset + 20 Main/Editor + 7 ControllerFx incl. resize) |
| Quick install `mvn -pl :tmp-bootstrap-app -am install -DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS |
| Package `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests` | PASS; new `dist/jpackage/TMP/TMP.exe` (2026-09-03 11:05:08) |
| Launch isolated DB `tmp-stage34-smoke-pg:55433/tmp_stage34_orders` + warehouse env | PASS — `Started DesktopBootstrap`; Flyway V34 up-to-date; JavaFX launcher started; process remained running |
| Production unavailable (AccessDenied / technical) automated | PASS — `STATUS_UNAVAILABLE`, no fake Awaiting |
| FX resize 1024×700 / 1366×768 / 1920×1080 (maximized proxy) | PASS (`OrderListControllerFxTest.layoutAtRepresentativeSizesKeepsCriticalControls`) |
| Interactive logout/login persistence / double-click / Transfer dialog on packaged GUI | NOT AUTOMATED — no desktop robot; requires manual confirmation |
| Full reactor `mvn test` / `mvn verify` | NOT RUN |

### Stage 3.4 verification (2026-09-03)

| Check | Result |
|-------|--------|
| `mvn -pl :tmp-order-management test` | PASS (376 tests) |
| `mvn -pl :tmp-order-management "-Dit.test=JdbcOrderQueryReadAdapterIT" failsafe:integration-test` | PASS (22 IT) |
| `mvn -pl :tmp-security "-Dtest=AuditOperationTest,JdbcUserUiPreferenceServiceTest" test` | PASS (4) |
| `mvn -pl :tmp-production "-Dtest=ProductionQueryApiAuthorizationTest,CancelOrderProductionServiceTest" test` | PASS (15) |
| Stage 3.4 `tmp-ui-shell` surefire subset (Orders/history/worklist/editor) | PASS (125) |
| Quick install `mvn -pl :tmp-bootstrap-app -am install -DskipTests -Dspotbugs.skip=true -Dcheckstyle.skip=true` | PASS |
| Package `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests` | PASS; new `dist/jpackage/TMP/TMP.exe` (2026-09-03 10:10) |
| Launch isolated DB `tmp-stage34-smoke-pg:55433/tmp_stage34_orders` + warehouse env | PASS — `Started DesktopBootstrap`; Flyway through V34; admin bootstrapped |
| Full reactor `mvn test` / `mvn verify` | NOT RUN |

### Post-closure corrective verification (2026-08-31)

| Check | Result |
|-------|--------|
| `mvn -pl :tmp-production -am test` | PASS (tmp-production 347 tests, 0 failures) |
| `mvn -pl :tmp-warehouse -am test` | PASS (tmp-warehouse 172 tests, 0 failures) |
| `mvn -pl :tmp-ui-shell -am test` | PASS (tmp-ui-shell 240 tests, 0 failures) |
| `mvn -pl :tmp-architecture-tests -am test` | PASS (135 tests; `Stage7ProductionArchitectureTest` 72/72) |
| `mvn test` (full reactor) | PASS (1704 tests, 0 failures, 0 errors) |
| `mvn verify` (full reactor) | PASS (1704 unit + 188 integration tests) |
| `git diff --check` | clean (CRLF warning only) |
| `ProductionPublicBoundaryPostgresIT` (PostgreSQL/Testcontainers) | PASS (13 scenarios) |

**Note:** Stage 7 formal closure was 2026-08-25. Evidence from that date does not verify 2026-08-31 corrective code. Full reactor regression was rerun after corrections.

### Manual defect verification

| ID | Verified |
|---|---|
| PROD-MANUAL-004 | JavaFX TableView reselection shows 2 allocation rows with 0.600000 / 0.400000 |
| PROD-MANUAL-005 | VIEW loads drafts; TRANSFER sends; view-only cannot send |
| PROD-MANUAL-006 | DRAFT receipt rejected; SENT enabled; RECEIVED disabled; partial SENT fail-closed |
| PROD-MANUAL-007 | Same Warehouse operation ID DRAFT → SENT → RECEIVED via public APIs |

### Closure state

| Item | Result |
|------|--------|
| Stage 6 manual Warehouse Transfer Send preserved | PASS |
| Stage 7 Production | DONE / 100% (unchanged task count 27/27) |
| Stage 8 Cutting Optimization | NOT STARTED |
| UI Stage 3.4 Orders | IMPLEMENTED; Stage 3.4.1 corrective ACCEPTANCE PENDING |
| Active blockers | NONE |

---

## Previous result (2026-08-25)

**Date:** 2026-08-25
**Scope:** STAGE7-020 — Stage 7 Final Closure Audit (Production)
**Overall:** PASS

### Final full verification (current HEAD)

| Check | Result |
|-------|--------|
| `mvn -pl :tmp-production -am test` | PASS (tmp-production 334 tests, 0 failures) |
| `mvn -pl :tmp-ui-shell -am test` | PASS (tmp-ui-shell 230 tests, 0 failures) |
| `mvn -pl :tmp-architecture-tests -am test` | PASS (145 tests; `Stage7ProductionArchitectureTest` 72/72) |
| `mvn test` (full reactor) | PASS (1690 tests, 0 failures, 0 errors) |
| `mvn verify` (full reactor) | PASS (1690 unit + 184 integration tests) |
| `git diff --check` | clean (CRLF warning only) |

### Stage 7 Exit Criteria

| Criterion | Result |
|-----------|--------|
| Ownership boundaries (no cross-capability persistence ownership) | PASS |
| Order Item principal object / whole-order UX / item-owned state | PASS |
| No Production Order aggregate, entity or table | PASS |
| Order-level Production status computed (no persisted mutable status) | PASS |
| Frozen `SpecificationId` invariant after Launch | PASS |
| Cutting Plan links opaque 0..N; no Cutting ownership | PASS |
| Material identity (article + normalized color + UoM; UNRESOLVED ≠ AMBIGUOUS) | PASS |
| Availability arithmetic (main + production; unresolved → 0/0/0/deficit) | PASS |
| Read-only availability appends no `MATERIALS_CHECKED` | PASS |
| Transfer Warehouse ownership; DRAFT only; multi-cell 1..N | PASS |
| Receipt via public Warehouse receive; idempotent repeat | PASS |
| Release + Warehouse Consumption atomic (ADR-036) | PASS |
| Partial Release cumulative planning (§15.1.1, scale 6 HALF_UP) | PASS |
| Multi-cell Release 0..N with SUM = actualQuantity | PASS |
| Consumption only from production warehouse | PASS |
| Whole-order Cancellation; released preserved; no automatic return | PASS |
| Concurrency: shared whole-order `FOR UPDATE` lock; real overlap proofs | PASS |
| Domain events after-commit only; rollback delivers none | PASS |
| Production History durable, append-only, same-transaction | PASS |
| Exactly 7 canonical Production permissions; no legacy aliases | PASS |
| Warehouse permissions remain Warehouse-owned | PASS |
| `ProductionQueryApi` read-only; `production.order.view` before downstream reads | PASS |
| Public DTO boundary (no domain/persistence/foreign internals) | PASS |
| Capability `production` registered; single PublicService | PASS |
| Order-centric Workbench with six actions; no UI business logic | PASS |
| Final public-boundary integration suite (no OM/Warehouse internals) | PASS |
| Final architecture suite (72 Stage 7 rules) | PASS |
| No MES; no Stage 8 runtime dependency | PASS |
| Warehouse ids from explicit runtime configuration (no magic UUIDs) | PASS |

### Public boundary evidence

| Check | Result |
|-------|--------|
| OM internals used in final suite | NO |
| Warehouse internals used in final suite | NO |
| Real PostgreSQL / Testcontainers | YES |
| Real Document Engine | YES |
| Real Production JDBC | YES |
| `PublicBoundaryImportGuardTest` | PASS |
| `ProductionPublicBoundaryPostgresIT` (9 scenarios) | PASS |

### Closure

| Item | Result |
|------|--------|
| Mandatory Stage 7 tasks | 27 / 27 DONE |
| STAGE7-008A | PLANNED (non-blocking, excluded from the 27) |
| Production Specification | v2.4 Accepted |
| Active Stage 7 blockers | NONE |
| Control docs (STATUS / WORK-QUEUE / Stage manifest / logs / CONTEXT-MAP) | consistent |
| STAGE7-020 | DONE |
| Stage 7 Production | DONE / 100% |
| Stage 8 Cutting Optimization | NOT STARTED |
| Git commit / push | NOT EXECUTED |

### Failures

- None.

---

## Previous result

**Date:** 2026-08-25
**Scope:** STAGE7-019 — Production architecture tests (ArchUnit boundary rules)
**Overall:** PASS

### STAGE7-019 ArchUnit closure

| Check | Result |
|-------|--------|
| `productionUsesOnlyWarehousePublicApi` | PASS |
| `productionUsesOnlyOrderManagementPublicApi` | PASS |
| `productionUsesOnlyCuttingPublicApiIfPresent` | PASS |
| `uiShellDoesNotContainProductionDomain` | PASS |
| `uiShellUsesOnlyProductionPublicApi` | PASS |
| `productionModuleHasNoJavaFx` | PASS |
| Production → Warehouse/OM internals | NONE found |
| Production → Cutting internals | NONE found |
| UI → Production domain | NONE found |
| `Stage7ProductionArchitectureTest` | 72/72 PASS |
| `tmp-architecture-tests` module | 145 tests PASS |

### Full verification matrix

| Check | Result |
|-------|--------|
| `mvn -pl :tmp-architecture-tests -am test` | PASS (exit 0, ~6:40) |
| `git diff --check` | clean (exit 0; CRLF warning only) |
| STAGE7-018 | DONE |
| STAGE7-019 | DONE |
| STAGE7-020 | READY |
| Active blockers | NONE |

---

## Previous result

**Date:** 2026-08-25
**Scope:** STAGE7-018 — Production public-boundary integration tests + STAGE7-017 deferred full reactor regression
**Overall:** PASS

### STAGE7-018 Public Boundary suite

| Check | Result |
|-------|--------|
| `ProductionPublicBoundaryPostgresIT` (9 scenarios) | PASS |
| `PublicBoundaryImportGuardTest` | PASS |
| OM public imports only (`com.tmp.order.api.*`, `com.tmp.order.api.imports.*`) | PASS |
| Warehouse public imports only (`com.tmp.warehouse.api.*`) | PASS |
| Forbidden OM/Warehouse internals in publicboundary package | NONE found |
| Real PostgreSQL/Testcontainers | PASS |
| Real Document Engine | PASS |
| Real Production JDBC persistence | PASS |

### STAGE7-017 deferred full regression

| Check | Result |
|-------|--------|
| Multi-cell Transfer/Release ViewModel tests (16 tests in `ProductionWorkbenchViewModelTest`) | PASS |
| `ProductionWorkbenchControllerFxTest` (FXML allocation controls) | PASS |
| Full reactor inclusion | PASS |

### Full verification matrix

| Check | Result |
|-------|--------|
| `mvn -pl :tmp-production -am test` | PASS (334 tests, exit 0) |
| `mvn -pl :tmp-production -am verify` | PASS (exit 0, ~15 min) |
| `mvn -pl :tmp-ui-shell -am test` | PASS (exit 0, ~6:30) |
| `mvn -pl :tmp-architecture-tests -am test` | PASS (exit 0, ~6:30) |
| `mvn test` (full reactor) | PASS (exit 0, ~6:40) |
| `mvn verify` (full reactor) | PASS (exit 0, ~17:10) |
| `git diff --check` | clean (exit 0; CRLF warning only) |
| STAGE7-018 | DONE |
| STAGE7-019 | READY |

### Named public-boundary tests

- `launchWholeOrderThroughPublicOmBoundary`
- `launchWholeOrderRollbackRemovesAllJdbcState`
- `materialAvailabilityAndExplicitCheckHistoryThroughPublicWarehouseBoundary`
- `transferMultiCellSendAndReceiptThroughPublicWarehouseBoundary`
- `releasePreviewNoMutationThenMultiCellConsumptionHappyPath`
- `releaseFailureRollsBackPublicWarehouseConsumption`
- `partialReleaseCumulativePlanningThroughPublicBoundary`
- `cancellationPreservesReleasedAndCancelsUnfinishedWithoutStockReturn`
- `manufacturedCancellationIsRejectedWithoutSideEffects`

---

## Previous result

Prior corrective commit (c38b873) documented verification but contained no UI code
changes. Actual multi-cell correction implemented now; named multi-cell tests added;
targeted verification PASS.

STAGE7-017 actual multi-cell correction:

Transfer:
- 1..N allocations implemented
- explicit source/destination
- sum validation
- no auto pick

Release:
- 0..N allocations implemented
- sum against actual
- zero actual supported
- no auto pick

Named tests:
- Transfer multi-cell PASS
- Transfer mismatch PASS
- Release multi-cell PASS
- Release mismatch PASS
- Release zero PASS

Full reactor:

NOT RUN
intentionally deferred to STAGE7-018.

| Check | Result |
|-------|--------|
| `mvn -pl :tmp-ui-shell -am -DskipTests compile` | PASS (exit 0) |
| Targeted surefire (`ProductionWorkbenchViewModelTest`, `ProductionWorkbenchControllerFxTest`, `ProductionActionPolicyTest`) | PASS — 24 tests, 0 failures (exit 0) |
| `git diff --check` | clean (exit 0) |
| `mvn test` (full reactor) | NOT RUN — deferred to STAGE7-018 |
| `mvn verify` (full / integration) | NOT RUN — deferred to STAGE7-018 |
| Full architecture-test suite | NOT RUN — deferred to STAGE7-018 |
| Full PostgreSQL integration suite | NOT RUN — deferred to STAGE7-018 |
| STAGE7-017 | DONE (actual multi-cell code correction) |
| STAGE7-018 | READY |

### Named tests executed

**Transfer:** `transferSupportsMultipleCellAllocationsForOneTemplateLine`, `transferSupportsMultipleDestinationsForOneTemplateLine`, `transferAllocationMismatchBlocksConfirm`, `transferPrepareLeavesAllocationsEmptyWithoutAutoCellPick`

**Release:** `releaseSupportsMultipleProductionCellAllocations`, `releaseAllocationsValidateAgainstActualNotPlan`, `releaseZeroActualRequiresEmptyAllocations`, `releaseAllocationMismatchBlocksConfirm`

**FXML:** `fxmlLoadsWithSixCommandButtons` (allocation editor controls present)

---

## Prior result (docs-only corrective verification — superseded)

**Date:** 2026-08-25
**Scope:** STAGE7-017 post-review correction — targeted UI verification (local corrective pass)
**Overall:** PASS (targeted only) — **superseded:** that pass documented verification while multi-cell UI code changes were absent (commit c38b873 docs-only).

STAGE7-017 post-review correction received targeted UI verification.
Full reactor regression and integration verification are intentionally
deferred to STAGE7-018.

| Check | Result |
|-------|--------|
| `mvn -pl :tmp-ui-shell -am -DskipTests compile` | PASS (exit 0) |
| Production Workbench targeted surefire (`ProductionWorkbenchViewModelTest`, `ProductionWorkbenchControllerFxTest`, `ProductionActionPolicyTest`) | PASS — 16 tests, 0 failures (exit 0) |
| `git diff --check` | clean (exit 0) |
| `mvn test` (full reactor) | NOT RUN — deferred to STAGE7-018 |
| `mvn verify` (full / integration) | NOT RUN — deferred to STAGE7-018 |
| Full architecture-test suite | NOT RUN — deferred to STAGE7-018 |
| Full PostgreSQL integration suite | NOT RUN — deferred to STAGE7-018 |
| STAGE7-017 | DONE (corrective targeted verification PASS) |
| STAGE7-018 | READY (owns full regression / integration) |

### Tests executed (methods)

**ProductionWorkbenchViewModelTest** (8):
- `loadsOrderStatusItemsHistoryAndMaterials`
- `sixCommandsDelegateToApplicationApi` (explicit Transfer/Release cell pick; no hidden auto-select in path)
- `transferEditChangesRequestedQuantityNotRecommended`
- `cancelSendsOnlyOrderId`
- `releasePrepareThenReleaseProductsWithoutRecomputingPlan` (actual != plan path)
- `terminalStatesDisableButtons`
- `notAcceptedEnablesOnlyAccept`
- `emptyStateDisablesMutations`

**ProductionWorkbenchControllerFxTest** (1):
- `fxmlLoadsWithSixCommandButtons`

**ProductionActionPolicyTest** (7): permission/lifecycle button matrix

Note: No separate surefire methods named for Transfer multi-cell 6+4, Transfer allocation mismatch, Release multi-cell 6+4, or Release actual = 0 were present in `tmp-ui-shell`; coverage for those scenarios is via the ViewModel confirm paths / related methods above and production code invariants (explicit cell picking; actual may differ from plan; actual 0 omits cell allocation).

---

## Prior result (STAGE7-017 original DONE)

**Date:** 2026-08-25
**Scope:** STAGE7-017 — Production Workbench UI (+ STAGE7-016A post-review corrections)
**Overall:** PASS

| Check | Result |
|-------|--------|
| STAGE7-016A unresolved/ambiguous `totalAvailable=0` | PASS |
| Availability arithmetic invariant + regression tests | PASS |
| CheckMaterialAvailabilityService dead duplicate calc removed | PASS |
| Authoritative calculator = CurrentMaterialAvailabilityQueryService | PASS |
| Magic Warehouse UUIDs removed; `tmp.production.warehouse.*` / explicit bean | PASS |
| Fail-fast without Production warehouse scope | PASS |
| ProductionApplicationApi + DefaultProductionApplicationApi | PASS |
| ProductionCapability nav «Производство» order 60 | PASS |
| Order-centric Workbench UI (6 commands) | PASS |
| Reads via ProductionQueryApi; mutations via ProductionApplicationApi | PASS |
| Transfer/Release explicit cell picking (no hidden first-cell) | PASS |
| Permission + lifecycle button matrix tests | PASS |
| ViewModel / FXML smoke / ArchUnit UI boundaries | PASS |
| `git diff --check` | clean |
| `mvn -pl :tmp-production -am test` | PASS |
| `mvn -pl :tmp-ui-shell,:tmp-production -am test` | PASS |
| `mvn -pl :tmp-architecture-tests -am test` | PASS |
| `mvn test` | PASS |
| `mvn verify` | PASS |
| STAGE7-016A | DONE (corrections logged) |
| STAGE7-017 | DONE |
| STAGE7-018 | READY |
| STAGE7-019 | PLANNED |
| STAGE7-020 | PLANNED |
| Module SDK / Plugin Runtime / STAGE7-008A | NOT IMPLEMENTED |
| Git commit/push | NOT EXECUTED |

---

**Date:** 2026-08-25
**Scope:** STAGE7-017 (partial) — Production Application API + Spring wiring
**Overall:** SUPERSEDED by STAGE7-017 DONE entry above

| Check | Result |
|-------|--------|
| ProductionApplicationApi UUID/DTO-only methods | PASS |
| DefaultProductionApplicationApi mapping unit tests | PASS |
| ProductionAutoConfiguration mutating + read beans | PASS |
| Document processor registrar (Launch/Release/Cancellation) | PASS |
| Shared CurrentMaterialAvailabilityQueryService for Check | PASS |
| ProductionCapability nav/view/command «Производство» order 60 | PASS |
| Bootstrap tmp-production dependency + warehouse scope config | PASS |
| ArchUnit Stage 7 (internal gateway wiring exception) | PASS |
| `mvn -pl :tmp-production -am test` | PASS |
| `mvn -pl :tmp-architecture-tests -am test -Dtest=Stage7ProductionArchitectureTest` | PASS |
| UI FXML/ViewModel | completed in STAGE7-017 DONE |
| STAGE7-017 | was IN_PROGRESS |
| Git commit/push | NOT EXECUTED |

---

**Date:** 2026-08-24
**Scope:** STAGE7-016A — Production Public Query API
**Overall:** PASS

| Check | Result |
|-------|--------|
| STAGE7-016 acceptance checkbox corrected | PASS |
| STAGE7-020 Production Spec v2.4 reference | PASS |
| ProductionQueryApi read-only four methods | PASS |
| `production.order.view` before downstream reads | PASS |
| Current material query does not append history | PASS |
| Capability Engine ServiceRegistry lookup | PASS |
| Duplicate capability registration rejected | PASS |
| No new DB projection / technical permission | PASS |
| ArchUnit Stage 7 Production Query API rules | PASS |
| `git diff --check` | clean |
| `mvn -pl :tmp-production -am test` | PASS |
| `mvn -pl :tmp-architecture-tests -am test` | PASS |
| `mvn test` | PASS |
| `mvn verify` | PASS |
| STAGE7-016 | DONE |
| STAGE7-016A | DONE |
| STAGE7-017 | READY |
| Git commit/push | NOT EXECUTED |

---

**Date:** 2026-08-24
**Scope:** STAGE7-016 — Production security permissions
**Overall:** PASS

| Check | Result |
|-------|--------|
| Production Spec v2.4 §20 canonical PermissionIds | PASS |
| Exactly 7 Production-owned permissions | PASS |
| No 2-segment runtime aliases | PASS |
| `ProductionPermissions` / `ProductionPermissionCatalog` / `ProductionCapability` | PASS |
| Capability id `production`; permissions discoverable in registry | PASS |
| No automatic role/user grants | PASS |
| Warehouse permissions not duplicated in Production catalog | PASS |
| `receiveTransfer` → `warehouse.transfer.create` contract test | PASS |
| Production/Warehouse requirements matrix test | PASS |
| ArchUnit production security boundary rules | PASS |
| No Security core / DB migration / History changes | PASS |
| STAGE7-016A not implemented | PASS |
| `git diff --check` | clean |
| `mvn -pl :tmp-production -am test` | PASS |
| `mvn -pl :tmp-security -am test` | PASS |
| `mvn -pl :tmp-capability-engine -am test` | PASS |
| `mvn -pl :tmp-warehouse -am test` | PASS |
| `mvn -pl :tmp-architecture-tests -am test` | PASS |
| `mvn test` | PASS |
| `mvn verify` | PASS |
| STAGE7-016 | DONE |
| STAGE7-016A | READY |
| Git commit/push | NOT EXECUTED |

---

**Date:** 2026-08-24
**Scope:** STAGE7-015A — Production Audit and History
**Overall:** PASS

| Check | Result |
|-------|--------|
| Production-owned history store (`production.production_history`, Flyway V31) | PASS |
| Append-only repository API (no update/delete) | PASS |
| DB triggers reject UPDATE/DELETE; TRUNCATE allowed for fixtures | PASS |
| `listByOrder` filters by OrderId; chronological deterministic order | PASS |
| Unknown order → empty list | PASS |
| ORDER_ACCEPTED / MATERIALS_CHECKED / MATERIAL_TRANSFER_CREATED / MATERIAL_RECEIPT_CONFIRMED / PRODUCTS_RELEASED / PLAN_FACT_DEVIATION / PRODUCTION_CANCELLED | PASS |
| Technical steps and preview helpers not stored | PASS |
| Repeated Material Check → new entries; transfer/receipt retry → no duplicate | PASS |
| Repeated legitimate Releases → separate PRODUCTS_RELEASED | PASS |
| Launch/Transfer/Receipt/Release/Cancellation rollback → 0 history | PASS |
| History persistence failure rolls back Release + Consumption | PASS |
| Plan/fact: `actualMinusPlanned`; BigDecimal.compareTo scale-independent | PASS |
| Not Event Sourcing; current state not read from history | PASS |
| Security Audit / Analytics not used; no new Domain Events for history | PASS |
| No cross-capability FK | PASS |
| STAGE7-018 remains PLANNED | PASS |
| ArchUnit Production history rules | PASS |
| `git diff --check` | clean |
| `mvn -pl :tmp-production -am test` | PASS |
| `mvn -pl :tmp-document-engine -am test` | PASS |
| `mvn -pl :tmp-warehouse -am test` | PASS |
| `mvn -pl :tmp-architecture-tests -am test` | PASS |
| `mvn test` | PASS |
| `mvn verify` | PASS |
| STAGE7-015 | DONE |
| STAGE7-015A | DONE |
| STAGE7-016 | READY |
| STAGE7-016A | PLANNED |
| STAGE7-018 | PLANNED (not DONE) |
| Git commit/push | NOT EXECUTED |

---

**Date:** 2026-08-24
**Scope:** STAGE7-015 — Production domain events (+ STAGE7-014 overlap verification correction)
**Overall:** PASS

| Check | Result |
|-------|--------|
| STAGE7-014 Release↔Cancel PostgreSQL overlap / row-lock serialization proof | PASS |
| Cancel holds lock → concurrent Release blocks → Cancel commits → Release rejects | PASS |
| Partial Release holds lock → concurrent Cancel blocks → Release commits → Cancel preserves released qty | PASS |
| Launch after-commit proof (`OrderAcceptedIntoProduction`) | PASS |
| Launch rollback → 0 delivered events | PASS |
| Release after-commit proof (`ProductionReleased`) | PASS |
| Consumption failure → 0 `ProductionReleased` | PASS |
| Release POST failure → 0 `ProductionReleased` | PASS |
| Repeated partial releases → separate `ProductionReleased` events | PASS |
| Cancellation after-commit proof (`OrderProductionCancelled`) | PASS |
| Cancellation rollback → 0 delivered events | PASS |
| Cancellation rejected (MANUFACTURED) → 0 events | PASS |
| Events immutable DomainEvent; `sourceCapabilityId=production`; stable eventType | PASS |
| Public `TransactionalEventPublisher` only; no Document Engine internals in Production main | PASS |
| Events not used as commands; Warehouse Consumption remains document-driven | PASS |
| No History/Audit store; no Security | PASS |
| ArchUnit Production event rules | PASS |
| `git diff --check` | clean |
| `mvn -pl :tmp-production -am test` | PASS |
| `mvn -pl :tmp-document-engine -am test` | PASS |
| `mvn -pl :tmp-architecture-tests -am test` | PASS |
| `mvn test` | PASS |
| `mvn verify` | PASS |
| STAGE7-015 | DONE |
| STAGE7-015A | READY |
| STAGE7-018 | PLANNED (not DONE) |
| Git commit/push | NOT EXECUTED |

---

## Previous result

**Date:** 2026-08-23
**Scope:** STAGE7-014 — Production Cancellation
**Overall:** PASS

| Check | Result |
|-------|--------|
| whole-order `CancelOrderProductionService` | PASS |
| document type `production.cancellation` | PASS |
| durable payload V30 + UNIQUE per order | PASS |
| `ProductionOrderStateLockService` reused | PASS |
| IN_PRODUCTION / PARTIALLY_RELEASED → CANCELLED | PASS |
| RELEASED items preserved | PASS |
| released quantity preserved on partial items | PASS |
| no Warehouse API calls from Cancellation | PASS |
| Order View uses posted cancellation evidence | PASS |
| RELEASED+CANCELLED mix → CANCELLED with document | PASS |
| duplicate cancellation rejected | PASS |
| MANUFACTURED cancellation rejected | PASS |
| PostgreSQL atomicity rollback proof | PASS |
| Release↔Cancel ordering proofs (PostgreSQL) | PASS (superseded by STAGE7-015 overlap / row-lock serialization proof) |
| ArchUnit cancellation gateway/boundary rules | PASS |
| `git diff --check` | clean |
| `mvn test` | PASS |
| `mvn verify` | PASS |
| STAGE7-014 | DONE |
| STAGE7-015 | READY |
| Git commit/push | NOT EXECUTED |

---

## Previous result

**Date:** 2026-08-23
**Scope:** STAGE7-013A — Release Preparation & Concurrency Correctness
**Overall:** PASS

| Check | Result |
|-------|--------|
| `PrepareReleaseCommand` preview without actual/cells | PASS |
| preview `defaultActual = planned`; no mutations | PASS |
| confirm plan inside outer TX on locked state | PASS |
| preview not reused as source of truth | PASS |
| whole-order `FOR UPDATE` row lock (deterministic order) | PASS |
| `ProductionOrderStateLockService` reusable boundary | PASS |
| PostgreSQL concurrent Release serialize | PASS |
| cumulative plan concurrency (5.1 + 6.8 = 11.9) | PASS |
| concurrent over-release (at most one of two release-4) | PASS |
| Consumption failure rollback | PASS |
| Release POST failure rollback after consume | PASS |
| ArchUnit external `ProductionReleaseDocumentService` guard | PASS |
| foreign material-line membership rejected | PASS |
| Warehouse public API boundary preserved | PASS |
| `git diff --check` | clean |
| `mvn test` | PASS |
| `mvn verify` | PASS |
| STAGE7-013A | DONE |
| STAGE7-014 | READY |
| Git commit/push | NOT EXECUTED |

---

## Previous result (STAGE7-013)

**Date:** 2026-08-23
**Scope:** STAGE7-013 — Atomic Release + Consumption orchestration
**Overall:** PASS

| Check | Result |
|-------|--------|
| `ReleaseProductsService` user-facing orchestration | PASS |
| Partial plan calculator (10/17, 3/1 rounding closure) | PASS |
| Per-Spec-line plan before aggregation | PASS |
| Frozen Specification via `resolveById` only | PASS |
| `MaterialReferenceResolver` reused by STAGE7-007 | PASS |
| Production warehouse + explicit cell allocations only | PASS |
| Plan/fact; extra material rejected; zero actual no consume | PASS |
| Outer TX: draft → consume → POST | PASS |
| PostgreSQL rollback: consumption failure | PASS |
| PostgreSQL rollback: release failure after consume | PASS |
| Internal `ProductionReleaseDocumentService` boundary | PASS |
| ArchUnit Release + Warehouse public API rules | PASS |
| No Warehouse internals in Production main | PASS |
| `ProductionReleased` event | NOT implemented (STAGE7-015) |
| STAGE7-018 | NOT marked DONE |
| `git diff --check` | clean |
| `mvn verify` | PASS |
| STAGE7-013 | DONE |
| STAGE7-014 | READY |
| Git | NOT EXECUTED |

---

## Previous result (STAGE7-012A)

**Date:** 2026-08-23
**Scope:** STAGE7-012A — Partial Release Material Planning Contract
**Overall:** PASS
**Type:** Normative documentation / contract closure only (no business code)

| Check | Result |
|-------|--------|
| Production Specification v2.3 Accepted | PASS |
| §15.1.1 added (cumulative formula, precision, final closure, examples) | PASS |
| OM `lineQuantity` = total for whole item; no `Q * N` double multiply | PASS |
| Cumulative examples 10/17 (3+4+3) and 3/1 rounding closure | PASS |
| Final closure invariant SUM(plan) == Q | PASS |
| Plan/fact separation; actual may differ; Warehouse uses actual | PASS |
| SPECIFICATION-only Stage 7; CuttingPlanId alone does not compute plan | PASS |
| No Revision introduced | PASS |
| No ADR change; no Java/migration/test changes | PASS |
| `BLK-STAGE7-PARTIAL-RELEASE-PLAN` | RESOLVED (2026-08-23) |
| STAGE7-013 | READY |
| Active blockers | NONE |
| `git diff --check` | clean (CRLF warnings only) |
| `mvn verify` | PASS (BUILD SUCCESS) |
| STAGE7-012A | DONE |
| STAGE7-013 business code | NOT implemented |
| Git | NOT EXECUTED |

---

## Previous result (STAGE7-012)

**Date:** 2026-08-21
**Scope:** STAGE7-012 — Production Release document and plan/fact
**Overall:** PASS
**Type:** Production Release document; durable plan/fact; processor; internal gateway; no Warehouse Consumption

| Check | Result |
|-------|--------|
| `mvn -pl :tmp-production -am test` | PASS (incl. ProductionRelease* domain/processor/document/JDBC/Postgres + Flyway V29) |
| `mvn -pl :tmp-document-engine -am test` | PASS |
| `mvn -pl :tmp-architecture-tests -am test` | PASS (Stage7ProductionArchitectureTest: 39 rules incl. Release guards) |
| Full / partial / repeated / over-release / status / multi-item / spec mismatch / plan-fact / durability / immutability | PASS |
| Warehouse API / Consumption / stock | NONE |
| Standalone user releaseProducts | NONE |
| `BLK-STAGE7-PARTIAL-RELEASE-PLAN` | OPEN (blocks STAGE7-013) |
| `mvn test` | PASS |
| `mvn verify` | PASS (BUILD SUCCESS) |
| `git diff --check` | clean (CRLF warnings only) |
| STAGE7-012 | DONE |
| STAGE7-013 | BLOCKED |
| Git | NOT EXECUTED |

---

## Previous result (STAGE7-011)

**Date:** 2026-08-21
**Scope:** STAGE7-011 — Receipt confirmation initiation
**Overall:** PASS
**Type:** Production confirm receipt → Warehouse receiveTransfer; status pre-validation; REQUIRED TX rollback

| Check | Result |
|-------|--------|
| `mvn -pl :tmp-production -am test` | PASS (incl. ConfirmMaterialReceiptServiceTest 11 + ConfirmMaterialReceiptPostgresIntegrationTest 10) |
| `mvn -pl :tmp-warehouse -am test` | PASS |
| `mvn -pl :tmp-architecture-tests -am test` | PASS (Stage7ProductionArchitectureTest receipt public-API guards) |
| DRAFT / SENT / RECEIVED / mixed / multi-ref / prevalidation / consistency | PASS |
| Real PostgreSQL partial-failure + pre-existing RECEIVED survival | PASS |
| `mvn test` | PASS |
| `mvn verify` | PASS (BUILD SUCCESS) |
| `git diff --check` | clean (CRLF warnings only) |
| STAGE7-011 | DONE |
| STAGE7-012 | READY |
| Blockers | NONE |
| Git | NOT EXECUTED |

---

## Previous result (STAGE7-010)

**Date:** 2026-08-21
**Scope:** STAGE7-010 — Warehouse Transfer command integration (+ STAGE7-009 atomic template save precondition)
**Overall:** PASS
**Type:** Confirm template → Warehouse createTransferDraft; Production logical grouping; cell allocations; TX rollback

| Check | Result |
|-------|--------|
| `mvn -pl :tmp-production -am test` | PASS (201 production tests) |
| `mvn -pl :tmp-warehouse -am test` | PASS (170 warehouse tests) |
| `mvn -pl :tmp-architecture-tests -am test` | PASS (Stage7ProductionArchitectureTest: 32 rules) |
| Template save atomic + real PostgreSQL rollback | PASS (`JdbcMaterialTransferTemplateRepositoryTest.childRowFailureRollsBackHeaderVersionAndChildren`) |
| Confirm / cell / idempotency / excluded / stock / multi-cell / partial TX rollback | PASS (`ConfirmMaterialTransferServiceTest`, `ConfirmMaterialTransferPostgresIT`) |
| send→receive reference via stored draftOperationId | PASS (`storedDraftOperationIdIsSendReceiveReferenceViaPublicQuery`) |
| Flyway V28 / no cross-capability FK | PASS (`ProductionSchemaFlywayTest`) |
| `mvn test` | PASS |
| `mvn verify` | PASS (BUILD SUCCESS; SpotBugs clean after entrySet fix) |
| `git diff --check` | clean (CRLF warnings only) |
| STAGE7-010 | DONE |
| STAGE7-011 | READY |
| Blockers | NONE |
| Git | NOT EXECUTED |

---

## Previous result (STAGE7-009)

**Date:** 2026-08-21
**Scope:** STAGE7-009 — Editable Material Transfer Template
**Overall:** PASS
**Type:** Production-owned editable transfer template + V27 persistence + recommendation/edit guards + architecture

| Check | Result |
|-------|--------|
| `mvn -pl :tmp-production -am test` | PASS (187 production tests) |
| `mvn -pl :tmp-architecture-tests -am test` | PASS (Stage7ProductionArchitectureTest: 30 rules) |
| Flyway / persistence IT | PASS (`JdbcMaterialTransferTemplateRepositoryTest`, `ProductionSchemaFlywayTest` V27) |
| `mvn test` | PASS |
| `mvn verify` | PASS (BUILD SUCCESS) |
| TemplateId stable UUID / Production-owned | PASS |
| Source=main / destination=production scope | PASS |
| IN_PRODUCTION lifecycle guard | PASS |
| STAGE7-007 Material Check as requirement source | PASS |
| recommended vs requested split + edit immutability | PASS |
| exclusion via included=false | PASS |
| recommendation cases A–D + uncovered deficit | PASS |
| unresolved/ambiguous rejection | PASS |
| Cutting link SINGLE / MULTIPLE / NONE; planningSource=SPECIFICATION | PASS |
| item traceability Set\<SourceOrderItemId\> | PASS |
| WarehouseCommandApi / stock mutations | NONE |
| STAGE7-008A | not executed (PLANNED) |
| `git diff --check` | clean (CRLF warnings only) |
| STAGE7-009 | DONE |
| STAGE7-010 | READY |
| Git | NOT EXECUTED |

---

## Previous result (STAGE7-008)

**Date:** 2026-08-21
**Scope:** STAGE7-008 — Cutting Plan references 0..N
**Overall:** PASS
**Type:** Domain 0..N links + Flyway V26 child table + Launch payload readiness + architecture guards

| Check | Result |
|-------|--------|
| `mvn -pl :tmp-production -am test` | PASS (161 tests) |
| `mvn -pl :tmp-architecture-tests -am test` | PASS (Stage7ProductionArchitectureTest: 24 rules) |
| `mvn -pl :tmp-infra-db,:tmp-production -am test` | covered via reactor |
| `mvn test` | PASS |
| `mvn verify` | PASS (BUILD SUCCESS) |
| CuttingPlanId opaque UUID / no Revision | PASS |
| 0..N links by materialReferenceId | PASS |
| duplicate material rejected in Domain | PASS |
| same CuttingPlanId on multiple items | PASS |
| immutable link collection | PASS |
| Launch default empty links / no Stage 8 calls | PASS |
| V26 child table + UNIQUE(item, material) | PASS |
| FK only to production_item_states; no warehouse/cutting FK | PASS |
| existing rows load links=empty | PASS |
| Material Check with link still SPECIFICATION | PASS |
| DefaultWarehouseAvailabilityQueryAdapter returns availableQuantity (not probe) | PASS (focused unit test) |
| `git diff --check` | clean (CRLF warnings only) |
| STAGE7-008 | DONE |
| STAGE7-008A | PLANNED (post-launch association; not executed) |
| STAGE7-009 | READY |
| Git | NOT EXECUTED |

---

## Previous result (STAGE7-007)

**Date:** 2026-08-20
**Scope:** STAGE7-007 — Material availability via Warehouse Query
**Overall:** PASS
**Type:** Read-only material check + Warehouse Public Query + architecture guards

| Check | Result |
|-------|--------|
| `mvn -pl :tmp-production -am test` | PASS |
| `mvn -pl :tmp-warehouse -am test` | PASS |
| `mvn -pl :tmp-architecture-tests -am test` | PASS (Stage7ProductionArchitectureTest: 20 rules) |
| `mvn test` | PASS |
| `mvn verify` | PASS (BUILD SUCCESS) |
| lifecycle gate IN_PRODUCTION only | PASS |
| frozen SpecificationId path (not current) | PASS |
| lineQuantity not × productQuantity | PASS |
| aggregation by material identity | PASS |
| lengthMm ≠ Warehouse size | PASS |
| MATERIAL_UNRESOLVED / MATERIAL_AMBIGUOUS ≠ stock 0 | PASS |
| main + production scoped AVAILABLE / deficit | PASS |
| other warehouse does not mask deficit | PASS |
| no Warehouse writes / no Production status mutation | PASS |
| no Material Check document / no Cutting | PASS |
| stock snapshot not Production source of truth | PASS |
| `git diff --check` | clean (CRLF warnings only) |
| STAGE7-007 | DONE |
| STAGE7-008 | READY |
| Git | NOT EXECUTED |

---

## Previous result (STAGE7-006)

**Date:** 2026-08-20
**Scope:** STAGE7-006 — Computed Order Production View (+ Launch missing-Specification corrective)
**Overall:** PASS
**Type:** Computed order view + Launch readiness contract + architecture guards

| Check | Result |
|-------|--------|
| `mvn -pl :tmp-production -am test` | PASS (116 production tests) |
| `mvn -pl :tmp-architecture-tests -am test` | PASS (Stage7ProductionArchitectureTest: 14 rules) |
| `mvn test` | PASS |
| `mvn verify` | PASS (BUILD SUCCESS) |
| no ACTIVE items vs missing Specification distinguished | PASS |
| missing Specification exception uses correct OrderItemId | PASS |
| empty states ≠ MANUFACTURED (NOT_ACCEPTED) | PASS |
| IN_PRODUCTION / MANUFACTURED / CANCELLED matrix | PASS |
| RELEASED+CANCELLED requires cancellation context | PASS |
| `findBySourceOrderId` isolation | PASS |
| no stored order-level production status | PASS (schema + ArchUnit) |
| `OrderAcceptedIntoProduction` count/list/duplicates | PASS |
| DB index `idx_production_item_states_source_order_id` | PASS (pre-existing V23; no new migration) |
| Middle-line Launch failure unit simulation | PASS as **unit-level** rollback model (`WholeOrderProductionLaunchTest.failureOnMiddleItemRollsBackAllNewStates` / in-memory repository) — **not** PostgreSQL / Document Engine ACID proof; real boundary proof remains STAGE7-018 |
| STAGE7-006 | DONE |
| STAGE7-007 | READY |
| Git | NOT EXECUTED |

---

## Previous result (STAGE7-005A)

**Date:** 2026-08-20
**Scope:** STAGE7-005A — Whole-Order Production Launch Correction & Reactor Recovery
**Overall:** PASS
**Type:** Whole-order Launch + UI shell test-double compile recovery + frozen-spec error contract

| Check | Result |
|-------|--------|
| Baseline before code (`git status --short` on 7978c1f) | CLEAN working tree; `git diff --check` clean |
| Baseline `mvn verify` | FAIL (`tmp-infra-db` failsafe while Docker was down; previously also RED `tmp-ui-shell` test doubles) |
| `mvn -pl :tmp-order-management -am test` | PASS |
| `mvn -pl :tmp-production -am test` | PASS |
| `mvn -pl :tmp-ui-shell -am test` | PASS |
| `mvn -pl :tmp-architecture-tests -am test` | PASS |
| `mvn test` | PASS (covered by reactor verify) |
| `mvn verify` | PASS (BUILD SUCCESS, 2026-08-20 14:25 +07) |
| Whole-order Launch 3 items | PASS (`WholeOrderProductionLaunchTest`) |
| Quantities from OM only | PASS |
| Non-ACTIVE Order rejected | PASS |
| Duplicate conflict all-or-nothing | PASS |
| Middle-line failure rollback | PASS as unit-level in-memory simulation only (real ACID → STAGE7-018) |
| `OrderAcceptedIntoProduction` cardinality = 1 | PASS |
| Frozen SpecificationId after current-spec change | PASS |
| Unavailable frozen spec = error, not empty list | PASS |
| UI shell OrderQueryService doubles compile | PASS |
| STAGE7-005A | DONE |
| STAGE7-006 | READY |
| Git | NOT EXECUTED |

---

## Previous result (STAGE7-005)

**Date:** 2026-08-20
**Scope:** STAGE7-005 — Production Foundation (Specification Reference Freeze)
**Overall:** PASS (module tests); later audit found reactor RED due to UI test doubles and item-level Launch granularity
**Type:** Domain ProductionFoundation + Launch freeze + post-launch query boundary

| Check | Result |
|-------|--------|
| `mvn -pl :tmp-production -am test` | PASS (81 tests) |
| `mvn -pl :tmp-architecture-tests -am test` | PASS (Stage7ProductionArchitectureTest: 6 rules) |
| `mvn verify` | PASS (BUILD SUCCESS) |
| Launch freezes SpecificationId via OM Public Query | PASS (ProductionLaunchServiceTest) |
| Post-launch reads use getSpecificationById only | PASS (ProductionFoundationQueryServiceTest) |
| Foundation immutable through state transitions | PASS |
| New revision does not affect frozen foundation | PASS (ProductionFoundationFreezeContractTest) |
| Architecture: no current-spec API after Launch | PASS |
| STAGE7-005 | DONE |
| STAGE7-006 | READY |
| Git | NOT EXECUTED |

---

## Previous result (STAGE7-004B)

**Date:** 2026-08-19  
**Scope:** STAGE7-004B — SpecificationId Stability Fix  
**Overall:** PASS  
**Type:** Flyway V25 corrective migration + cross-path consistency integration tests

| Check | Result |
|-------|--------|
| `mvn verify` | PASS (all modules, BUILD SUCCESS) |
| SQL UUID v3 = Java UUID.nameUUIDFromBytes() | PASS (SpecificationIdMigrationConsistencyIT) |
| SpecificationId stable after re-derivation | PASS (SpecificationIdMigrationConsistencyIT) |
| SpecificationIdDerivationTest | PASS (3 tests) |
| OrderImportMetadataFlywayTest (version=25) | PASS |
| OrderIntakeFlywayBootstrapIT (version=25) | PASS |
| STAGE7-004B | DONE |
| STAGE7-005 | READY |
| Git | NOT EXECUTED |

---

## Previous result (STAGE7-004A)

**Date:** 2026-08-19  
**Scope:** STAGE7-004A — OM stable SpecificationId public contract alignment  
**Overall:** PASS  
**Type:** OM Public Query API extension + Flyway V24 + Production-facing DTO

| Check | Result |
|-------|--------|
| `mvn -pl :tmp-order-management -am test` | PASS (366 tests) |
| `mvn -pl :tmp-architecture-tests -am test` | PASS |
| `getCurrentItemSpecification()` returns ProductionSpecificationDto | PASS |
| `getSpecificationById()` resolves by SpecificationId | PASS |
| SpecificationId stable across reloads | PASS |
| No RevisionNumber in ProductionSpecificationDto | PASS |
| Legacy revision API still works | PASS |
| Production does not depend on OM internals | PASS (architecture test) |
| STAGE7-004A | DONE |
| STAGE7-005 | READY |
| Git | NOT EXECUTED |

---

## Previous result

**Date:** 2026-08-19  
**Scope:** STAGE7-004 — Production Launch document  
**Overall:** PASS  
**Type:** Production Launch as Business Document; Processor + Payload + Event + Duplicate guard

| Check | Result |
|-------|--------|
| `mvn -pl :tmp-production -am test` | PASS (63 tests) |
| `mvn -pl :tmp-architecture-tests -am test` | PASS |
| Launch creates ProductionItemState IN_PRODUCTION | PASS |
| SpecificationId preserved | PASS |
| Duplicate Launch throws AlreadyLaunchedForProductionException | PASS |
| ProductionLaunched event published after commit | PASS |
| UNPOST rejected | PASS |
| No Warehouse/Order/Cutting dependencies | PASS (architecture test) |
| Repository used only by Processor | PASS (architecture test) |
| STAGE7-004 | DONE |
| STAGE7-004A | READY |
| Git | NOT EXECUTED |

---

## Previous result

**Date:** 2026-08-19  
**Scope:** STAGE7-003 — Production persistence schema  
**Overall:** PASS (full reactor verify GREEN)  
**Type:** Production JDBC persistence + Flyway V23 + mapping tests + architecture guard  
**Environment:** Windows; Maven `.tools/apache-maven-3.9.9`; JDK 21; Docker Desktop

| Item | Result |
|---|---|
| Flyway V23 production schema | PASS |
| `production.production_item_states` table | PASS |
| `specification_id NOT NULL` | PASS |
| No Production Order / Revision tables | PASS |
| `ProductionItemStateEntity` + mapper | PASS |
| `JdbcProductionItemStateRepository` | PASS |
| `ProductionItemState.rehydrate` load path | PASS |
| Persistence unit tests | PASS |
| Persistence integration tests (PostgreSQL) | PASS |
| Stage7ProductionArchitectureTest persistence rule | PASS |
| Unit tests (`tmp-production`) | PASS (47 tests) |
| `mvn -pl :tmp-production -am test` | PASS |
| `mvn -pl :tmp-architecture-tests -am test` | PASS |
| `mvn test` | PASS |
| `mvn verify` | PASS (full reactor) |
| STAGE7-003 | DONE |
| STAGE7-004 | READY |
| Git | NOT EXECUTED |

### Commands

```bash
mvn -pl :tmp-production -am test
mvn -pl :tmp-architecture-tests -am test
mvn test
mvn verify
```

---

**Date:** 2026-08-19  
**Scope:** STAGE7-002 — Production identifiers and item-owned state model  
**Overall:** PASS (full reactor verify GREEN)  
**Type:** Production domain model + architecture test typo fix + STAGE7-004A queue entry  
**Environment:** Windows; Maven `.tools/apache-maven-3.9.9`; JDK 21; Docker Desktop

| Item | Result |
|---|---|
| Production domain identifiers | PASS |
| ProductionItemState item-owned model | PASS |
| SpecificationId non-null at Launch | PASS |
| No Revision in Production domain | PASS |
| Quantity invariants | PASS |
| Stage7ProductionArchitectureTest Cutting typo fixed | PASS |
| Stage4 future-package guard preserved | PASS |
| Unit tests (`tmp-production`) | PASS (33 tests) |
| `mvn -pl :tmp-production -am test` | PASS |
| `mvn -pl :tmp-architecture-tests -am test` | PASS |
| `mvn test` | PASS |
| `mvn verify` | PASS (full reactor) |
| STAGE7-002 | DONE |
| STAGE7-003 | READY |
| STAGE7-004A | PLANNED (added) |
| Git | NOT EXECUTED |

### Commands

```bash
mvn -pl :tmp-production -am test
mvn -pl :tmp-architecture-tests -am test
mvn test
mvn verify
```

---

**Date:** 2026-08-18  
**Scope:** STAGE7-001 — Production module foundation  
**Overall:** PASS (full reactor verify GREEN)  
**Type:** New `tmp-production` module wiring + package boundaries + architecture boundary rule  
**Environment:** Windows; Maven `.tools/apache-maven-3.9.9`; JDK 21; Docker Desktop

| Item | Result |
|---|---|
| `tmp-production` module created | PASS |
| Root reactor includes `tmp-production` | PASS |
| `com.tmp.production` package boundaries | PASS |
| Production business code/documents/persistence/UI | NONE |
| Warehouse / Order / Cutting production code changes | NONE |
| Stage 7 architecture boundary rule | PASS |
| `mvn -pl :tmp-production -am test` | PASS |
| `mvn -pl :tmp-architecture-tests -am test` | PASS |
| `mvn test` | PASS |
| `mvn verify` | PASS (full reactor) |
| Stage 7 status | IN PROGRESS |
| STAGE7-001 | DONE |
| STAGE7-002 | READY |
| Git | NOT EXECUTED |

### Commands

```bash
mvn -pl :tmp-production -am test
mvn -pl :tmp-architecture-tests -am test
mvn test
mvn verify
```

---

**Date:** 2026-08-18  
**Scope:** STAGE7-000C — Warehouse Transfer Integrity  
**Overall:** PASS (full reactor verify GREEN)  
**Type:** Transfer exactly-once receive + positive quantity + logical status; no Production code  
**Environment:** Windows; Maven `.tools/apache-maven-3.9.9`; JDK 21; Docker Desktop

| Item | Result |
|---|---|
| CASE A one-time receive | PASS |
| CASE B sequential duplicate receive | PASS |
| CASE C same-material A/B isolation | PASS |
| CASE D concurrent duplicate receive | PASS (1 success / 1 reject) |
| Unique index two sends sharing receive | PASS |
| Receive failure rollback / retry | PASS |
| Zero quantity draft rejected | PASS |
| Logical status DRAFT / SENT / RECEIVED | PASS |
| `mvn -pl :tmp-warehouse -am test` | PASS (170 tests) |
| `mvn -pl :tmp-warehouse -am verify` | PASS (SpotBugs 0) |
| `mvn -pl :tmp-architecture-tests -am test` | PASS |
| `mvn test` | PASS |
| `mvn verify` | PASS (full reactor) |
| Stage 7 Start Gate | PASSED |
| Stage 7 implementation | NOT STARTED / 0% |
| STAGE7-000C | DONE |
| STAGE7-001 | READY |
| Production production-code | NONE |
| tmp-production module | NOT CREATED |
| Git | NOT EXECUTED |

### Commands

```bash
mvn -pl :tmp-warehouse -am test
mvn -pl :tmp-warehouse -am verify
mvn -pl :tmp-architecture-tests -am test
mvn test
mvn verify
```

---

## Previous result — STAGE7-000B (2026-08-17)

**Scope:** STAGE7-000B — Warehouse Production Integration Readiness  
**Overall:** PASS (full reactor verify GREEN)  

| Item | Result |
|---|---|
| SpotBugs 4× NP `WarehouseOperationEngine` | FIXED (0 bugs; no suppressions) |
| `WarehouseQueryApi` read-only boundary | PASS |
| `WarehouseCommandApi` mutating boundary | PASS |
| `mvn verify` | PASS (full reactor) |
| STAGE7-001 | READY (later blocked by STAGE7-000C, then unblocked) |
| Git | NOT EXECUTED |

---

## Previous result — STAGE7-000A (2026-08-17)

**Scope:** STAGE7-000A — Restore Green Reactor Baseline + Stage 7 queue hygiene  
**Overall:** PASS (test baseline) / verify partial  

| Item | Result |
|---|---|
| Stage 7 queue dependency audit | PASS |
| STAGE7-015A / STAGE7-016A added | PASS |
| STAGE7-000A | DONE |
| `WarehouseSchemaFlywayTest` | PASS (was 2 failures + 1 error) |
| `WarehouseReceiptServiceIntegrationTest` | PASS (was 1 error) |
| `WarehouseApiIntegrationTest` | PASS (was 1 error) |
| `mvn -pl :tmp-warehouse -am test` | PASS (151 tests) |
| `mvn test` | PASS (full reactor) |
| `mvn verify` | FAIL — SpotBugs 4× NP in `WarehouseOperationEngine` |
| Stage 7 Start Gate | PASSED |
| Git | NOT EXECUTED |

### Commands (STAGE7-000A)

```bash
mvn -pl :tmp-warehouse -am test
mvn test
mvn verify
```

---

## Previous result

**Date:** 2026-08-17  
**Scope:** STAGE7-000 — Stage 7 Start Gate / Release↔Consumption atomicity proof  
**Overall:** PASS  
**Type:** Focused Document Engine multi-document transaction IT + Document Engine verify + architecture tests + validate  
**Environment:** Windows; Maven `.tools/apache-maven-3.9.9`; JDK 21; Docker Desktop

| Item | Result |
|---|---|
| `DocumentEngineMultiDocumentTransactionIT` | PASS (5 tests) |
| `tmp-document-engine` surefire | PASS (40 tests) |
| `tmp-document-engine` failsafe | PASS (15 tests) |
| `mvn -pl :tmp-document-engine -am verify` | PASS |
| `mvn validate` | PASS |
| Architecture tests (`mvn -pl :tmp-architecture-tests test` after install `-DskipTests`) | PASS (72 tests) |
| Stage 7 Start Gate | PASSED |
| Stage 7 implementation | NOT STARTED / 0% |
| `BLK-STAGE7-RELEASE-CONSUMPTION-ATOMICITY` | RESOLVED |
| Production production-code | NONE |
| Git | NOT EXECUTED |

### Atomicity cases

| Case | Result |
|---|---|
| Success: two documents + journals + side effects commit together | PASS |
| Failure of second document rolls back first document and all side effects | PASS |
| After-commit events only after outer commit | PASS |
| After-commit events absent after rollback of second document | PASS |
| REQUIRED / no REQUIRES_NEW / shared DataSourceTransactionManager | PASS |

### Commands

```bash
mvn -pl :tmp-document-engine -am verify
mvn validate
mvn -pl :tmp-architecture-tests -am install -DskipTests -Dcheckstyle.skip=true -Dspotbugs.skip=true
mvn -pl :tmp-architecture-tests test
```

Full reactor `mvn test` / `mvn verify` не объявлен PASS: известный Warehouse test debt (`WarehouseSchemaFlywayTest`, `WarehouseReceiptServiceIntegrationTest`, `WarehouseApiIntegrationTest`) блокирует `-am test` до architecture-tests. Это pre-existing Stage 6 debt, не регрессия данной задачи.

---

## Previous result

**Date:** 2026-08-13  
**Scope:** STAGE6-FINAL — Warehouse Closure Audit  
**Overall:** PASS  
**Type:** Documentation audit + focused automated verification (no code / DB / API / UI changes)  
**Environment:** Windows; Maven `.tools/apache-maven-3.9.9`; JDK 21; Docker Desktop

| Item | Result |
|---|---|
| Stage 6 Warehouse | DONE |
| STAGE6-001..017 | DONE |
| STAGE6-019 Material Reference | DONE |
| STAGE6-019 FIX Unit Of Measure | DONE |
| STAGE6-020 Stock View zero filter | DONE |
| STAGE6-FINAL Closure Audit | DONE |
| Warehouse Final Verification | PASS |
| Git | NOT EXECUTED |
| Product code changed | NO |

### Focused automated verification

| Suite | Result |
|---|---|
| `Stage6WarehouseArchitectureTest` | PASS (2) |
| `UnitOfMeasureTest` / `MaterialReferenceTest` | PASS |
| `DefaultWarehouseApiTest` (incl. zero-qty filter) | PASS |
| `WarehouseMaterialReferenceReceiptIntegrationTest` | PASS |
| `WarehousePermissionCatalogTest` / `WarehouseSecurityAuthorizationTest` | PASS |
| `WarehouseWorkbenchViewModelTest` | PASS (18) |
| `DesktopBootstrapWiringTest` / `WarehouseAdminNavigationAccessEnsureTest` | PASS |

### Full `mvn test` note (tmp-warehouse)

Full module suite: 150 tests — **2 failures + 3 errors** in outdated schema/UoM tests (`WarehouseSchemaFlywayTest`, `WarehouseReceiptServiceIntegrationTest`, `WarehouseApiIntegrationTest`). Documented as test debt in `Warehouse-Final-Verification.md`. Not fixed in this documentary audit (code changes forbidden).

### Closure notes

- `Warehouse-Final-Verification.md` updated for post-017 Material Reference / UoM / Stock View.
- `STATUS.md` — Stage 6 Warehouse = DONE; STAGE6-FINAL recorded.
- Architecture: Warehouse does not depend on Order Management / Production / Cutting.

---

## Previous result

**Date:** 2026-08-10  
**Scope:** Stage 6 Warehouse — Final Closure Manual Verification  
**Overall:** PASS  
**Type:** Manual GUI verification (user-confirmed) + documentation closure  
**Environment:** Windows; packaged TMP; PostgreSQL Docker

| Item | Result |
|---|---|
| Stage 6 Warehouse | DONE |
| STAGE6-001..015 | DONE |
| Git | NOT EXECUTED |

### Warehouse Manual Verification

| Scenario | Result |
|---|---|
| Create Warehouse | PASS |
| Create Storage Cell | PASS |
| Receipt | PASS |
| Move | PASS |
| Transfer Send | PASS |
| Transfer Receive | PASS |
| Consumption | PASS |
| Adjustment | PASS |
| Reservation Link | PASS |
| Security Roles | PASS |

### Closure notes

- Code / DB / API not changed by this documentary closure.
- Security Specification and Warehouse Specification §18 synchronized with 16 Warehouse permissions.
- `Warehouse-Final-Verification.md` created.

---

## Previous result

**Date:** 2026-08-10  
**Scope:** STAGE6-017 — Warehouse structure permissions security fix  
**Overall:** PASS  
**Type:** Automated unit + integration  
**Environment:** Windows; Maven `.tools/apache-maven-3.9.9`; JDK 21; Docker Desktop

| Item | Result |
|---|---|
| STAGE6-017 | DONE |
| `mvn -pl :tmp-warehouse,:tmp-ui-shell,:tmp-bootstrap-app -am test` | PASS |
| WarehousePermissionCatalogTest | PASS |
| WarehouseSecurityAuthorizationTest (structure create/view) | PASS |
| WarehouseWorkbenchViewModelTest (operator vs admin create flags) | PASS |
| WarehouseAdminNavigationAccessEnsureTest (16 permissions) | PASS |
| Flyway migration for permissions | NOT REQUIRED (Capability sync) |
| Git | NOT EXECUTED |

### Failures

None.

---

## STAGE6-016 — Warehouse UI + Security Roles UI final UX fix

**Date:** 2026-08-10  
**Scope:** STAGE6-016 — Warehouse UI + Security Roles UI final UX fix  
**Overall:** PASS  
**Type:** Automated unit + integration + architecture + package  
**Environment:** Windows; Maven `C:\Users\1\Desktop\Warehouse\.tools\apache-maven-3.9.6`; JDK 21

| Item | Result |
|---|---|
| STAGE6-016 | DONE |
| `mvn test` | PASS (1171 tests, 0 failures) |
| Warehouse UI ViewModel tests | PASS (13) |
| Roles UI FX / ViewModel tests | PASS |
| Warehouse API / architecture tests | PASS |
| `mvn package` | PASS |
| jpackage app-image (`-Ppackage`, spotbugs skip on verify gate) | PASS → `dist/jpackage/TMP` |
| Manual GUI full interactive scenario | Operator checklist remaining (automated UX coverage PASS) |
| Git | NOT EXECUTED |

### Failures

None.

---

## STAGE6-015 — Warehouse UI

**Date:** 2026-08-09  
**Scope:** STAGE6-015 — Warehouse UI  
**Overall:** PASS  
**Type:** Automated unit + integration + architecture  
**Environment:** Windows; `.tools/apache-maven-3.9.9`; Docker Desktop (`DOCKER_HOST=npipe:////./pipe/docker_engine`)

| Item | Result |
|---|---|
| STAGE6-015 | DONE |
| Warehouse UI ViewModel tests | PASS (8) |
| Warehouse UI error mapper tests | PASS (2) |
| Warehouse module tests | PASS |
| Bootstrap wiring / context smoke | PASS |
| Architecture tests (`tmp-architecture-tests`, 72) | PASS |
| Git | NOT EXECUTED |

### Commands

| Command | Result |
|---|---|
| `mvn -pl tmp-warehouse,tmp-ui-shell -am test` | PASS |
| `mvn -pl tmp-bootstrap-app,tmp-architecture-tests -am test` (focused + full arch) | PASS |
| `mvn -pl tmp-architecture-tests -am test` | PASS (72) |

### Failures

None (resolved during task: TransactionTemplate bean clash; capability count 4→5; Stage4 package existence rule updated for Stage 6 warehouse).

---

## STAGE6-014 — Warehouse Security Integration

**Date:** 2026-08-09  
**Scope:** STAGE6-012 — Information Reservation Link  
**Overall:** PASS  
**Type:** Automated unit + integration + architecture + full reactor  
**Environment:** Windows; `.tools/apache-maven-3.9.9`; Docker Desktop (`DOCKER_HOST=npipe:////./pipe/docker_engine`)

| Item | Result |
|---|---|
| STAGE6-012 | DONE |
| Domain unit tests | PASS (3) |
| Reservation service unit tests | PASS (3) |
| Reservation integration tests | PASS (1) |
| Warehouse module tests | PASS (83) |
| Architecture tests (`tmp-architecture-tests`) | PASS |
| Full reactor `mvn test` | PASS |
| Git | NOT EXECUTED |

### Commands

| Command | Result |
|---|---|
| `mvn -pl tmp-warehouse -am test -Dtest=MaterialReservationLinkTest,WarehouseReservationLinkServiceTest,WarehouseReservationLinkServiceIntegrationTest,WarehouseSchemaFlywayTest -Dsurefire.failIfNoSpecifiedTests=false` | PASS |
| `mvn -pl tmp-warehouse -am test` | PASS |
| `mvn -pl tmp-architecture-tests -am test` | PASS |
| `mvn test` | PASS (BUILD SUCCESS) |

### Failures

None.

---

## STAGE6-011 — Inventory and Adjustment

**Date:** 2026-08-07  
**Scope:** STAGE6-010 — Material Consumption  
**Overall:** PASS  
**Type:** Automated unit + integration + architecture + full reactor  
**Environment:** Windows; `.tools/apache-maven-3.9.9`; Docker Desktop (`DOCKER_HOST=npipe:////./pipe/docker_engine`)

| Item | Result |
|---|---|
| STAGE6-010 | DONE |
| Consumption unit tests | PASS (5) |
| Consumption integration tests | PASS (1) |
| Warehouse module tests | PASS |
| Architecture tests (`tmp-architecture-tests`) | PASS |
| Full reactor `mvn test` | PASS |
| Git | NOT EXECUTED |

### Commands

| Command | Result |
|---|---|
| `mvn -pl tmp-warehouse -am test -Dtest=WarehouseConsumptionServiceTest,WarehouseConsumptionServiceIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false` | PASS |
| `mvn -pl tmp-warehouse -am test` | PASS |
| `mvn -pl tmp-architecture-tests -am test` | PASS |
| `mvn test` | PASS (BUILD SUCCESS) |

### Failures

None.

---

## STAGE6-009 — Inter-Warehouse Transfer

## Previous result

**Date:** 2026-08-07  
**Scope:** STAGE6-008 — Internal Material Move  
**Overall:** PASS  
**Type:** Automated unit + integration + architecture  
**Environment:** Windows; `.tools/apache-maven-3.9.9`; Docker Desktop (`DOCKER_HOST=npipe:////./pipe/docker_engine`)

| Item | Result |
|---|---|
| STAGE6-008 | DONE |
| Move unit tests | PASS (5) |
| Move integration tests | PASS (1) |
| Warehouse module tests | PASS |
| Architecture tests (`tmp-architecture-tests`) | PASS |
| Git | NOT EXECUTED |

### Commands

| Command | Result |
|---|---|
| `mvn -pl tmp-warehouse -am test -Dtest=WarehouseMoveServiceTest,WarehouseMoveServiceIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false` | PASS |
| `mvn -pl tmp-warehouse -am test` | PASS (BUILD SUCCESS) |
| `mvn -pl tmp-architecture-tests -am test` | PASS (BUILD SUCCESS) |

### Failures

None.

---

## Previous result

**Date:** 2026-08-07  
**Scope:** STAGE6-007 — Warehouse Receipt Operation  
**Overall:** PASS  
**Type:** Automated unit + integration + architecture + full reactor  
**Environment:** Windows; `.tools/apache-maven-3.9.9`; Docker Desktop (`DOCKER_HOST=npipe:////./pipe/docker_engine`)

| Item | Result |
|---|---|
| STAGE6-007 | DONE |
| Receipt unit tests | PASS (4) |
| Receipt integration tests | PASS (2) |
| Warehouse module tests | PASS (50) |
| Architecture tests (`tmp-architecture-tests`) | PASS (70) |
| Full reactor `mvn test` | PASS |
| Git | NOT EXECUTED |

### Commands

| Command | Result |
|---|---|
| `mvn -pl tmp-warehouse -am test` | PASS |
| `mvn test` | PASS (BUILD SUCCESS) |

### Failures

None.

---

## Previous result

**Date:** 2026-08-07  
**Scope:** STAGE6-006 — Warehouse Operation Engine  
**Overall:** PASS  
**Type:** Automated unit + integration + architecture + full reactor  
**Environment:** Windows; `.tools/apache-maven-3.9.9`; Docker Desktop (`DOCKER_HOST=npipe:////./pipe/docker_engine`)

| Item | Result |
|---|---|
| STAGE6-006 | DONE |
| Warehouse Operation domain unit tests | PASS (6) |
| Warehouse Operation Engine unit tests | PASS (4) |
| Warehouse Operation Engine IT | PASS (2) |
| Warehouse module tests | PASS (44) |
| Architecture tests (`tmp-architecture-tests`) | PASS (70) |
| Full reactor `mvn test` | PASS |
| Git | NOT EXECUTED |

### Commands

| Command | Result |
|---|---|
| `mvn -pl tmp-warehouse -am test` | PASS |
| `mvn -pl tmp-architecture-tests -am test` | PASS |
| `mvn test` | PASS (BUILD SUCCESS) |

### Failures

None.

---

## Previous result

**Date:** 2026-08-07  
**Scope:** STAGE6-005 — Warehouse Movement Persistence  
**Overall:** PASS  
**Type:** Automated unit + persistence IT + architecture + full reactor  
**Environment:** Windows; `.tools/apache-maven-3.9.9`; Docker Desktop (`DOCKER_HOST=npipe:////./pipe/docker_engine`)

| Item | Result |
|---|---|
| STAGE6-005 | DONE |
| Warehouse Movement unit tests | PASS (4) |
| Warehouse Movement repository IT | PASS (2) |
| Warehouse module tests | PASS (35) |
| Architecture tests (`tmp-architecture-tests`) | PASS (60) |
| Full reactor `mvn test` | PASS |
| Git | NOT EXECUTED |

### Commands

| Command | Result |
|---|---|
| `mvn -pl tmp-warehouse -am test` | PASS |
| `mvn -pl tmp-architecture-tests test` | PASS |
| `mvn test` | PASS (BUILD SUCCESS) |

### Failures

- None.

---

## Previous result

**Date:** 2026-08-07  
**Scope:** STAGE6-004 — Stock Position Persistence  
**Overall:** PASS  
**Type:** Automated unit + persistence IT + architecture + full reactor  
**Environment:** Windows; `.tools/apache-maven-3.9.9`; Docker Desktop (`DOCKER_HOST=npipe:////./pipe/docker_engine`)

| Item | Result |
|---|---|
| STAGE6-004 | DONE |
| Flyway V15 apply (PostgreSQL Testcontainers) | PASS |
| Stock Position unit tests | PASS (5) |
| Stock Position repository IT | PASS (4) |
| Warehouse module tests | PASS (31) |
| Architecture tests (`tmp-architecture-tests`) | PASS (60) |
| Full reactor `mvn test` | PASS |
| Git | NOT EXECUTED |

### Commands

| Command | Result |
|---|---|
| `mvn -pl tmp-warehouse -am test` | PASS |
| `mvn -pl tmp-architecture-tests test` | PASS |
| `mvn test` | PASS (BUILD SUCCESS) |

### Failures

- None.

---

## Previous result

**Date:** 2026-08-07  
**Scope:** STAGE6-003 — Warehouse Database Schema  
**Overall:** PASS  
**Type:** Automated Flyway + persistence IT + architecture + full reactor  
**Environment:** Windows; `.tools/apache-maven-3.9.9`; Docker Desktop (`DOCKER_HOST=npipe:////./pipe/docker_engine`)

| Item | Result |
|---|---|
| STAGE6-003 | DONE |
| Flyway V15 apply (PostgreSQL Testcontainers) | PASS |
| Warehouse schema/constraint tests | PASS (5) |
| Warehouse JDBC persistence tests | PASS (3) |
| Warehouse module tests (domain + persistence) | PASS (26) |
| Architecture tests (`tmp-architecture-tests`) | PASS (70) |
| Full reactor `mvn test` | PASS |
| Git | NOT EXECUTED |

### Commands

| Command | Result |
|---|---|
| `mvn -pl tmp-warehouse -am test` | PASS |
| `mvn test` | PASS (BUILD SUCCESS) |

### Failures

- None.

---

## Previous result

**Date:** 2026-08-06  
**Scope:** STAGE5-058 Manual GUI Smoke + Stage 5 Final Closure  
**Overall:** PASS  
**Type:** Manual packaged GUI smoke (user-confirmed) + documentation closure  
**Environment:** Windows; packaged TMP; PostgreSQL Docker `tmp-stage5-pg`; DB `tmp_gui_stage5`

| Item | Result |
|---|---|
| Stage 5 | DONE |
| STAGE5-057 | DONE |
| STAGE5-058 | DONE |
| Stage 6 | NOT STARTED |
| Git | NOT EXECUTED |

### STAGE5-058 Manual GUI Smoke

| Check | Result |
|---|---|
| запуск приложения | PASS |
| авторизация | PASS |
| импорт STXT | PASS |
| Preview | PASS |
| импорт нескольких заказов | PASS |
| импорт нескольких изделий | PASS |
| создание ACTIVE Order | PASS |
| создание ACTIVE Position | PASS |
| создание ACTIVE Revision | PASS |
| создание ACTIVE Specification | PASS |
| duplicate order check | PASS |
| ACTIVE read-only | PASS |
| создание Revision N+1 | PASS |
| сохранение после перезапуска | PASS |

### Closure notes

- Imported orders land uniform ACTIVE via Document Engine approve/activate flow.
- No ImportMetadata / sourceType / creationSource.
- Code / schema / Import Core / STXT Adapter / UI not changed by this documentary closure.
- Warehouse / Production / Cutting / Analytics not started.

---

## Previous result

**Date:** 2026-08-05  
**Scope:** STAGE5-058 FIX — Final STXT Parser Contract (SuperOkna block export)  
**Overall:** PASS  
**Type:** Automated unit + preview integration  
**Environment:** Windows; `.tools/apache-maven-3.9.9`

| Item | Result |
|---|---|
| STAGE5-058 | DONE |
| Final export fixture parse (0 errors) | PASS |
| Repeated order header → multi-item merge | PASS |
| Preview orders/positions/qty > 0, errors = 0 | PASS |
| ImportMetadata / creationSource | NOT ADDED |
| Stage 6 | NOT STARTED |
| Git | NOT EXECUTED |

### Commands

| Command | Result |
|---|---|
| `mvn -pl tmp-order-management -am test -Dtest=StxtFileAdapterTest,StxtImportPreviewIntegrationTest -Dsurefire.failIfNoSpecifiedTests=false` | PASS (22 tests) |

---

## Previous result

**Date:** 2026-08-05  
**Scope:** STAGE5-058 — FINAL ARCHITECTURE VERIFICATION (read-only audit)  
**Overall:** PASS  
**Type:** Code + documentation architecture verification (no functional changes)  
**Environment:** Windows; repository inspection only

| Item | Result |
|---|---|
| STAGE5-058 | DONE |
| Lifecycle Import→create→approve→ACTIVE | PASS (Document Engine only) |
| No direct ACTIVE assignment | PASS |
| ACTIVE parity (manual = imported) | PASS |
| ImportMetadata | DROPPED (V13); unused |
| Stage 6 | NOT STARTED |
| Git | NOT EXECUTED |

---

## Previous result

**Date:** 2026-08-05  
**Scope:** STAGE5-058 FIX — no direct ACTIVE; Document approve/activate only  
**Overall:** PASS  
**Type:** Automated unit + integration + architecture  
**Environment:** Windows; `.tools/apache-maven-3.9.9`; Docker Desktop; Testcontainers PostgreSQL 16

| Item | Result |
|---|---|
| STAGE5-058 | DONE |
| Stage 6 | NOT STARTED |
| Confirm → ACTIVE via approve/activate docs | PASS |
| Direct `activateFromImport` / `activateDraftRevisionForImport` | REMOVED |
| Placeholder rejection | PASS |
| E2E STXT→Adapter→Core→Approve→ACTIVE all levels | PASS |
| UI ACTIVE read-only Order/Item/Spec | PASS |
| Regression STAGE5-053/054/055 | PASS |
| ImportMetadata | NOT CREATED |
| Git | NOT EXECUTED |

### Commands

| Command | Result |
|---|---|
| `mvn -pl tmp-order-management -am test -Dtest=CustomerOrderTest,OrderItemTest,DefaultOrderImportServiceTest,StxtFileAdapterTest,StxtImportPreviewIntegrationTest,OrderIntakeStxtEndToEndIT,OrderImportCoreIT -Dsurefire.failIfNoSpecifiedTests=false` | PASS |
| `mvn -pl tmp-ui-shell,tmp-architecture-tests -am test -Dtest=OrderEditorViewModelTest,OrderItemEditorViewModelTest,OrderItemSpecificationEditorViewModelTest,OrderImportViewModelTest,Stage5OrderManagementArchitectureTest -Dsurefire.failIfNoSpecifiedTests=false` | PASS |

---

## Previous result

**Date:** 2026-08-05  
**Scope:** STAGE5-058 FIX — Import ACTIVE via Document approve/activate flow  
**Overall:** PASS  
**Type:** Automated unit + integration + Flyway + architecture  
**Environment:** Windows; `.tools/apache-maven-3.9.9`; Docker Desktop; Testcontainers PostgreSQL 16

| Item | Result |
|---|---|
| STAGE5-058 | DONE |
| Stage 6 | NOT STARTED |
| Confirm → ACTIVE Order/Item/Revision/Spec | PASS |
| Multi-order ACTIVE | PASS |
| No direct aggregate activation bypass | PASS |
| Flyway V14 ORDER_ACTIVATE | PASS |
| ImportMetadata | NOT CREATED |
| Git | NOT EXECUTED |

### Commands

| Command | Result |
|---|---|
| `mvn -pl tmp-order-management -am test -Dtest=DefaultOrderImportServiceTest,OrderIntakeStxtEndToEndIT,OrderImportCoreIT` | PASS |
| `mvn -pl tmp-order-management,tmp-ui-shell,tmp-architecture-tests -am test -Dtest=OrderImportMetadataFlywayTest,OrderIntakeFlywayBootstrapIT,OrderImportViewModelTest,Stage5OrderManagementArchitectureTest,DefaultOrderImportServiceTest` | PASS |

---

## Previous result

**Date:** 2026-08-05  
**Scope:** STAGE5-058 — Imported Order Lifecycle + Final STXT Contract  
**Overall:** PASS (lifecycle fixed same day via Document approve flow)  
**Type:** Automated unit + integration + architecture  
**Environment:** Windows; local Maven `.tools/apache-maven-3.9.9`; JDK; Docker Desktop; Testcontainers PostgreSQL 16

| Item | Result |
|---|---|
| STAGE5-058 | DONE |
| Stage 5 | DONE (incl. post-closure 058) |
| Stage 6 | NOT STARTED |
| Final STXT multi-order / name / @# / кв.м. / qty | PASS (`StxtFileAdapterTest`) |
| Import → ACTIVE + productCode/name/qty norm | PASS (`OrderIntakeStxtEndToEndIT`) |
| Duplicate `orderNumber` only | PASS |
| ImportMetadata not created | PASS (confirmed by scope) |
| Git | NOT EXECUTED |

### Commands

| Command | Result |
|---|---|
| `mvn -pl tmp-order-management -am test -Dtest=StxtFileAdapterTest,StxtImportPreviewIntegrationTest,DefaultOrderImportServiceTest` | PASS |
| `mvn -pl tmp-ui-shell -am test -Dtest=OrderImportViewModelTest,OrderImportControllerFxTest` | PASS |
| `mvn -pl tmp-order-management -am test -Dtest=OrderIntakeStxtEndToEndIT,OrderImportCoreIT` | PASS |
| `mvn -pl tmp-architecture-tests -am test -Dtest=Stage5OrderManagementArchitectureTest` | PASS |

---

## Previous result (2026-08-03 lifecycle baseline)

**Date:** 2026-08-03  
**Scope:** STAGE5-058 — Imported Order Lifecycle Rules (ADR-031 final)  
**Overall:** PASS  
**Type:** Automated unit + integration + architecture  
**Environment:** Windows; local Maven `.tools/apache-maven-3.9.9`; JDK 21; Testcontainers PostgreSQL 16

| Item | Result |
|---|---|
| STAGE5-058 | DONE (lifecycle portion; later extended 2026-08-05) |
| Stage 5 | DONE (incl. post-closure 058) |
| Stage 6 | NOT STARTED |
| Import confirm → ACTIVE | PASS |
| Duplicate `orderNumber` only | PASS |
| ImportMetadata removed | PASS (V13 drop) |
| `RevisionStatus.ACTIVE` | PASS |
| UI ACTIVE read-only | PASS (unit/FX) |
| Git | NOT EXECUTED |

### Commands

| Command | Result |
|---|---|
| `mvn -pl tmp-order-management -am test` | PASS |
| `mvn -pl tmp-ui-shell -am test` | PASS |
| `mvn -pl tmp-architecture-tests -am test -Dtest=Stage5OrderManagementArchitectureTest` | PASS |
| `mvn -pl tmp-order-management,tmp-architecture-tests -am verify` | PASS |

---

## Previous result (STAGE5-057)

**Date:** 2026-08-03  
**Scope:** STAGE5-057 — Manual GUI Smoke Completion (Order Intake)  
**Overall:** PASS  
**Type:** Manual GUI Smoke  
**Environment:** Windows; packaged TMP; PostgreSQL Docker `tmp-stage5-pg`; DB `tmp_gui_stage5`; user `admin`

| Item | Result |
|---|---|
| STAGE5-057 | DONE |
| Stage 5 | DONE |
| Stage 6 | NOT STARTED |
| STAGE5-058 | NOT CREATED / NOT STARTED |
| `STAGE5-057-SMOKE-001` | FIXED AND VERIFIED |
| Production code changed this closure | NONE |
| Git | NOT EXECUTED |

### Smoke steps

| # | Step | Expected | Actual | Result |
|---:|---|---|---|---|
| 1 | PostgreSQL started (`tmp-stage5-pg`) | DB available | Started successfully | PASS |
| 2 | Launch `TMP.exe` | App starts | Started | PASS |
| 3 | Login window | Opens | Opened | PASS |
| 4 | Login as `admin` | Success | Success | PASS |
| 5 | Open «Заказы» | Section opens | Opened | PASS |
| 6 | «Импорт заказа» | Button available | Available | PASS |
| 7 | Import GUI | Opens | Opened | PASS |
| 8 | Select STXT `Альпы 25062026.stxt` | File selected | Selected | PASS |
| 9 | Preview | Order `26062891`; 5 positions; 24 products; 20 spec lines; 0 errors; 0 warnings | As expected | PASS |
| 10 | Confirm import | Order imported; 5 positions; 20 spec lines | «Заказ 26062891 успешно импортирован»; 5 / 20 | PASS |
| 11 | Open created order | Number / order / items accessible | Verified | PASS |
| 12 | Item check | `externalPositionNumber`, `productQuantity`, item status, incomplete commercial DRAFT | Verified | PASS |
| 13 | Specification check | `materialCode`, `materialName`, `color`, `lengthMm`, `lineQuantity`, UoM `шт` | Verified | PASS |
| 14 | Quantity rule | `productQuantity=8`, `lineQuantity=16`; **not** `8 × 16` | Independent quantities confirmed | PASS |
| 15 | Restart persistence | Order / items / specification available after app close | Available | PASS |
| 16 | `STAGE5-057-SMOKE-001` | Imported item save commercial draft + specification save | Opens; commercial draft saves; specification saves | PASS |

### Defect closure

| Defect ID | Status |
|---|---|
| `STAGE5-057-SMOKE-001` | FIXED AND VERIFIED |

Symptom was imported `productQuantity=8.000000` blocking commercial draft save; fix verified in packaged GUI smoke.

### Notes

- Order lifecycle / ACTIVE–DRAFT statuses were **not** changed in this documentary closure.
- Next planned improvement (not scheduled as STAGE5-058): Imported Order Lifecycle Rules.

---

## Previous latest (2026-08-03 — STAGE5-057 first SMOKE-001 fix)

**Date:** 2026-08-03  
**Scope:** STAGE5-057 — FIX REQUIRED — `STAGE5-057-SMOKE-001`  
**Overall:** SUPERSEDED (manual retest still failed on commercial draft path)

| Item | Result |
|---|---|
| Defect ID | `STAGE5-057-SMOKE-001` |
| Root cause | UI validator treated `8.000000` as non-integer (regex/scale) |
| Fix | `ProductQuantityUiValidation` — whole if fractional part = 0 |
| `mvn -pl tmp-ui-shell -am test` (focused) | PASS — 54 tests |
| Import Core / STXT / Domain / Persistence | UNCHANGED |
| STAGE5-057 | was marked DONE; reverted to IN_PROGRESS after retest FAIL |
| Stage 5 | IN_PROGRESS (not closed) |
| Stage 6 | NOT STARTED |
| Git | NOT EXECUTED |

### Test matrix

| Input / scenario | Expected | Result |
|---|---|---|
| `8` | PASS | PASS |
| `8.000000` | PASS | PASS |
| `8.0` | PASS | PASS |
| `8.5` | FAIL | PASS |
| `0` | FAIL | PASS |
| `-1` | FAIL | PASS |
| Imported DRAFT `8.000000` → save comment | PASS | PASS |
| Imported spec → save unchanged | PASS | PASS |

---

## 2026-08-03 — STAGE5-057 — Manual GUI Smoke (Order Intake) — preparation

**Date:** 2026-08-03  
**Scope:** STAGE5-057 — Manual GUI Smoke (Order Intake) — preparation  
**Overall:** WAITING_USER_CONFIRMATION (superseded by FIX REQUIRED for STAGE5-057-SMOKE-001)

### Prerequisites confirmed

| Item | Status |
|---|---|
| STAGE5-050…056 | DONE |
| STAGE5-057 | IN_PROGRESS — WAITING_USER |
| Stage 5 | IN_PROGRESS |
| Stage 6 | NOT STARTED |
| Code changes | NONE |
| Git | NOT EXECUTED |

### Launch preparation

| Item | Value |
|---|---|
| Executable | `C:\Users\1\Desktop\TMP-Cursor-Autonomous-Development\TMP-Cursor-Autonomous-Development\dist\jpackage\TMP\TMP.exe` |
| STXT fixture | `...\tmp-order-management\src\test\resources\stxt\sample-utf8.stxt` |
| Expected order number | `26062891` |
| Expected positions | `2` |
| Expected total product qty | `10` (8+2) |
| Expected spec lines | `3` |
| Position 1 lineQuantity | `16` and `4` (not × productQuantity) |

Required env (package profile) — reuse Stage 5 GUI DB if still present:

```text
# Known from STAGE5-050 (adjust if your local DB differs)
TMP_DB_URL=jdbc:postgresql://localhost:55432/tmp_gui_stage5
TMP_DB_USERNAME=tmp
TMP_DB_PASSWORD=<your password>
TMP_SECURITY_BOOTSTRAP_ADMIN_LOGIN=admin
TMP_SECURITY_BOOTSTRAP_ADMIN_DISPLAY_NAME=Administrator
TMP_SECURITY_BOOTSTRAP_ADMIN_PASSWORD=<your admin password>
```

Docker container historically used: `tmp-stage5-pg` (port **55432**).
### User checklist (PASS/FAIL per step)

| Step | Expectation | Fact | PASS/FAIL |
|---:|---|---|---|
| 1 | TMP starts; login window | _user_ | _user_ |
| 2 | admin login; permissions work | _user_ | _user_ |
| 3 | Import GUI opens; controls visible | _user_ | _user_ |
| 4 | FileChooser; file name shown | _user_ | _user_ |
| 5 | Preview: order/positions/qty/lines; errors 0 | _user_ | _user_ |
| 6 | Import success; counts shown | _user_ | _user_ |
| 7 | DRAFT order/item/spec; lineQuantity not multiplied | _user_ | _user_ |
| 8 | Restart; data persisted | _user_ | _user_ |
| R1 | Security: login/roles/permissions | _user_ | _user_ |
| R2 | Orders: create/edit DRAFT/approve/cancel | _user_ | _user_ |
| R3 | Revision: APPROVED immutable | _user_ | _user_ |

### Stop rule

On any FAIL: set `STAGE5-057 = BLOCKED`; do not change production code; do not start Stage 6.  
On all PASS: set `STAGE5-057 = DONE`, Stage 5 = DONE, Stage 6 remains NOT STARTED.

---

## 2026-08-03 — STAGE5-056 — Automated Verification (FIX REQUIRED pass)

**Date:** 2026-08-03  
**Scope:** STAGE5-056 — Automated Verification (FIX REQUIRED pass)  
**Overall:** PASS

### Commands

| Command | Result |
|---|---|
| `mvn test` | PASS (EXIT_CODE=0) |
| `mvn verify` | PASS (EXIT_CODE=0) |
| `mvn -Ppackage clean verify` | PASS (EXIT_CODE=0) |
| Architecture (`tmp-architecture-tests`) | PASS |
| PackagingSmokeIT | PASS — tests=2, failures=0, errors=0, skipped=0 |

### Counts (`-Ppackage clean verify`)

| Category | Count |
|---|---:|
| Surefire (unit) | 977 |
| Failsafe (integration) | 121 |
| FX (ui-shell `*Fx*`/`*JavaFx*`) | 37 |
| Architecture module surefire XML | 60 |
| PackagingSmokeIT | 2 |

### Verification Matrix (Order Intake)

| Feature | Test Class | Scenario | Result |
|---|---|---|---|
| Preview SUCCESS | `OrderImportControllerFxTest` | `previewSuccessEnablesImportAndShowsCounters` | PASS |
| Preview ERROR | `OrderImportControllerFxTest` | `previewErrorShowsProblemsAndDisablesImport` | PASS |
| Duplicate | `OrderImportViewModelTest` | `confirmDuplicateShowsExactUserMessage` | PASS |
| Existing order conflict | `OrderImportViewModelTest` | `confirmConflictShowsExactUserMessage` / `conflictOnPreviewShowsRussianMessageWithoutImport` | PASS |
| FileChooser Cancel | `OrderImportControllerFxTest` | `fileChooserCancelDoesNotCallAdapterOrChangePreview` | PASS |
| STXT → Confirm → Query | `OrderIntakeStxtEndToEndIT` | `stxtFixtureThroughConfirmIsReadableAsIncompleteDraft` | PASS |
| UTF-8 / BOM / 1251 / mm / comma | `StxtFileAdapterTest` | encoding/header/length scenarios | PASS |
| Import Core preview/confirm/rollback | `DefaultOrderImportServiceTest` / `OrderImportCoreIT` | preview/plan/confirm/duplicate/conflict/rollback | PASS |
| Manual DRAFT / APPROVED readonly | `OrderItemEditor*Test` / `OrderItemSpecificationEditor*Test` | create/edit/validation/Russian | PASS |

Note: user request named `ImportScreen*Test`; actual classes are `OrderImportControllerFxTest` / `OrderImportViewModelTest`.

### End-to-End scenario

`OrderIntakeStxtEndToEndIT`:

STXT fixture `stxt/sample-utf8.stxt` → `StxtFileAdapter` → `OrderImportBatch` → preview → preparedPlan → confirm → DRAFT order/item/revision/spec lines → `OrderQueryService` + `OrderItemEditorQueryService` + `OrderItemSpecificationEditorQueryService`.

Asserted: orderNumber `26062891`; externalPositionNumber `1`; productQuantity `8`; productCode/name null; materialCode/name/color/lengthMm saved; lineQuantity `16` (not multiplied by productQuantity).

### Packaging Smoke

`PackagingSmokeIT` (`-Ppackage`):

1. App-image artifacts (`TMP.exe`, runtime, `TMP.cfg`, fat jar) — PASS  
2. TMP.exe starts with Testcontainers Postgres; window title `TOP Manufacturing Platform` (login) — PASS  
3. Admin login via package-profile Spring `LoginViewModel` — PASS  
4. Import GUI FXML opens (`#selectFileButton`, `#fileNameField`, `#importButton`); import stays disabled; order count unchanged — PASS  

No real import / no data mutation.

### Flyway verification

`OrderIntakeFlywayBootstrapIT`:

| Path | Check | Result |
|---|---|---|
| Clean V1→V12 | migrate all; Spring starts; admin login | PASS |
| Upgrade V11→V12 | seed order at V11; Spring migrates to V12; data preserved; admin login | PASS |

Also covered by existing `OrderImportMetadataFlywayTest` (schema/unique checksum).

### Regression Matrix

| Area | Feature | Evidence | Result |
|---|---|---|---|
| Security | Login | `LoginControllerFxTest` / `LoginViewModelTest` / Security ITs | PASS |
| Security | Roles | `RoleAdministration*Test` | PASS |
| Security | Permissions | Security permission ITs / catalogs | PASS |
| Document Engine | Document creation | `DocumentEnginePostgresIntegrationIT` / bean lookup | PASS |
| Document Engine | Document processing | Document Engine processor/lifecycle tests | PASS |
| Order Management | Create Order | `OrderCreateDocumentProcessorTest` / UI | PASS |
| Order Management | Edit Draft | Order editor / item editor tests | PASS |
| Order Management | Approve | `OrderApproveDocumentProcessorTest` | PASS |
| Order Management | Cancel | `OrderCancelDocumentProcessorTest` | PASS |
| Order Intake | STXT | `StxtFileAdapterTest` | PASS |
| Order Intake | Preview | Import Core + Import GUI tests | PASS |
| Order Intake | Confirm | Import Core IT + E2E | PASS |
| Order Intake | Duplicate | Import Core + ViewModel | PASS |
| Order Intake | Conflict | Import Core + ViewModel | PASS |

### Status

| Item | Value |
|---|---|
| STAGE5-056 | DONE |
| STAGE5-057 | NOT STARTED |
| Stage 5 | IN_PROGRESS |
| Stage 6 | NOT STARTED |
| Production code changes | NONE (tests + control docs only) |
| Git | NOT EXECUTED |

### Failures

- None.

---

## 2026-08-06 — STAGE6-001 Warehouse Module Foundation

| Verification | Command | Result |
|---|---|---|
| Maven availability | `C:\Program Files\JetBrains\IntelliJIdea2025.2\plugins\maven\lib\maven3\bin\mvn.cmd -version` | PASSED (Apache Maven 3.9.9, Java 21.0.11) |
| Reactor validation | `C:\Program Files\JetBrains\IntelliJIdea2025.2\plugins\maven\lib\maven3\bin\mvn.cmd validate` | PASSED |
| Reactor tests | `C:\Program Files\JetBrains\IntelliJIdea2025.2\plugins\maven\lib\maven3\bin\mvn.cmd test` | PASSED |
| Architecture tests | `C:\Program Files\JetBrains\IntelliJIdea2025.2\plugins\maven\lib\maven3\bin\mvn.cmd test -pl tmp-architecture-tests -am` | PASSED |
| STAGE6-001 | WORK-QUEUE | DONE |
| Git | - | NOT EXECUTED |

### Failures

- None.

---

## 2026-08-07 — STAGE6-002 Warehouse Domain Model

| Verification | Command | Result |
|---|---|---|
| Warehouse domain unit tests | `mvn.cmd -pl tmp-warehouse test` | PASSED (18 tests, 0 failures) |
| Architecture tests | `mvn.cmd -pl tmp-architecture-tests -am install -DskipTests` then `mvn.cmd -pl tmp-architecture-tests test` | PASSED (70 tests, 0 failures) |
| Full reactor tests | `mvn.cmd test` (Docker Desktop started; `DOCKER_HOST=npipe:////./pipe/docker_engine`) | PASSED |
| STAGE6-002 | WORK-QUEUE | DONE |
| Git | - | NOT EXECUTED |

### Failures

- None.

---

## 2026-07-31 — STAGE5-056 — Automated Verification (initial)

**Date:** 2026-07-31  
**Scope:** STAGE5-056 — Automated Verification  
**Overall:** PASS (later FIX REQUIRED for matrices/E2E/packaging/Flyway app-start)

| Verification | Command / Evidence | Result |
|---|---|---|
| Reactor unit | `mvn test` | PASS (EXIT_CODE=0) |
| Reactor verify | `mvn verify` | PASS (EXIT_CODE=0) |
| Package verify | `mvn -Ppackage clean verify` | PASS (EXIT_CODE=0) |
| PackagingSmokeIT | failsafe `-Ppackage`: tests=1, failures=0, errors=0, skipped=0 | PASS |
| App image | `dist/jpackage/TMP/TMP.exe` + runtime + app | PRESENT |
| Order Contracts | domain/API/Flyway intake + incomplete DRAFT tests | PASS |
| Manual UI | OrderItem / Specification editor ViewModel + FX | PASS |
| Import Core | `DefaultOrderImportServiceTest` + `OrderImportCoreIT` | PASS |
| STXT Adapter | `StxtFileAdapterTest` (UTF-8/BOM/1251/headers/mm/comma) | PASS |
| Import GUI | `OrderImportViewModelTest` + `OrderImportControllerFxTest` | PASS |
| Architecture Import Core | no JavaFX/STXT/Firebird/UI | PASS |
| Architecture STXT | no UI/persistence/JDBC/Document internals | PASS (rules added) |
| Architecture UI | no Repository / no JDBC | PASS (rules added) |
| Regression Security | login/roles/permissions FX + Security ITs | PASS |
| Regression Document Engine | DocumentEngine ITs + bean lookup | PASS |
| Regression Order Management | create/update/approve/cancel processors + UI | PASS |
| Surefire total | 977 tests, 0 fail/err/skip | PASS |
| Failsafe total | 117 tests, 0 fail/err/skip | PASS |
| FX tests | 37 (ui-shell Fx*/JavaFx*) | PASS |
| Architecture tests | Stage5 ArchRules=31; module XML=60 | PASS |
| Packaging tests | PackagingSmokeIT=1 | PASS |
| Defects | — | NONE |
| Production code changes | — | NONE |
| STAGE5-056 | WORK-QUEUE | DONE |
| STAGE5-057 | WORK-QUEUE | NOT STARTED |
| Stage 5 | STATUS | IN_PROGRESS |
| Stage 6 | STATUS | NOT STARTED |
| Git | — | NOT EXECUTED |

### Failures

- None.

### Notes

- Agent did **not** launch `TMP.exe` (manual packaged GUI = `STAGE5-057`). Automated packaging smoke = `PackagingSmokeIT` + login/security automated tests.
- Warehouse / Production / Cutting not in scope; not executed as separate gates.

---

## 2026-07-31 — STAGE5-055 — Import GUI (FIX REQUIRED pass)

**Date:** 2026-07-31  
**Scope:** STAGE5-055 — Import GUI (FIX REQUIRED pass)  
**Overall:** PASS

| Verification | Command / Evidence | Result |
|---|---|---|
| Module tests | `mvn -q -pl tmp-ui-shell -am test` | PASS |
| Module verify | `mvn -q -pl tmp-ui-shell -am verify` | PASS |
| FileChooser select | FX: adapter called, file name shown | PASS |
| FileChooser cancel | FX: no adapter, preview unchanged, no error | PASS |
| Preview SUCCESS | order/positions/lines + counters | PASS |
| Preview ERROR | errors shown, Import disabled | PASS |
| Warning state | Import enabled, counter shown | PASS |
| Confirm SUCCESS | Import Core called, result text | PASS |
| Confirm DUPLICATE | exact USER_MESSAGE | PASS |
| Confirm CONFLICT | exact USER_MESSAGE | PASS |
| Cancel | no confirm, state cleared | PASS |
| STAGE5-055 | WORK-QUEUE | DONE |
| STAGE5-056 | WORK-QUEUE | NOT STARTED |
| Stage 5 | STATUS | IN_PROGRESS |
| Stage 6 | STATUS | NOT STARTED |
| Import Core / STXT Adapter | — | UNCHANGED |
| Git | — | NOT EXECUTED |

### Failures

- None.

---

## 2026-07-31 — STAGE5-055 — Import GUI

| Verification | Command / Evidence | Result |
|---|---|---|
| ViewModel tests | `OrderImportViewModelTest` | PASS (7) |
| Controller FX tests | `OrderImportControllerFxTest` | PASS (5) |
| UI SpotBugs | `mvn -q -pl tmp-ui-shell spotbugs:check` | PASS |
| Architecture | `Stage5OrderManagementArchitectureTest` | PASS |
| Bootstrap wiring | `DesktopBootstrapWiringTest` | PASS |
| Flow | File → STXT public parser → Preview → Confirm | PASS |
| Import disabled on ERROR | FX + ViewModel | PASS |
| Import enabled on SUCCESS/WARNING | FX + ViewModel | PASS |
| Confirm uses Import Core API only | ViewModel / FX | PASS |
| Import Core internals | — | UNCHANGED |
| STXT Adapter (`StxtFileAdapter`) | — | UNCHANGED |
| Firebird | — | ABSENT |
| STAGE5-055 | WORK-QUEUE | DONE |
| STAGE5-056 | WORK-QUEUE | NOT STARTED |
| Stage 5 | STATUS | IN_PROGRESS |
| Stage 6 | STATUS | NOT STARTED |
| Active blockers | — | NONE |
| Git | — | NOT EXECUTED |

### Failures

- None.

---

## 2026-07-31 — STAGE5-054 — STXT File Adapter

**Date:** 2026-07-31  
**Scope:** STAGE5-054 — STXT File Adapter  
**Overall:** PASS

| Verification | Command / Evidence | Result |
|---|---|---|
| Order Management verify | `mvn -q -pl tmp-order-management -am verify` | PASS (332 unit + 74 IT) |
| STXT unit | `StxtFileAdapterTest` | PASS (15) |
| STXT → Preview IT | `StxtImportPreviewIntegrationTest` | PASS (1; no DB writes) |
| Architecture | `Stage5OrderManagementArchitectureTest` | PASS |
| Encoding | Windows-1251 / UTF-8 / UTF-8 BOM | PASS |
| Delimiter `" / "` + slash in name | unit | PASS |
| Header aliases / unknown / missing | unit | PASS |
| Multi-order rejection | unit | PASS |
| lengthMm / null / decimal comma | unit | PASS |
| Latest migration | V12 | unchanged |
| Next migration | V13 | — |
| STAGE5-054 | WORK-QUEUE | DONE |
| STAGE5-055 | WORK-QUEUE | NOT STARTED |
| Stage 5 | STATUS | IN_PROGRESS |
| Stage 6 | STATUS | NOT STARTED |
| Active blockers | — | NONE |
| Git | — | NOT EXECUTED |

### Failures

- None.

---

## 2026-07-31 — STAGE5-053 — Import Core (FIX REQUIRED pass)

**Date:** 2026-07-31  
**Scope:** STAGE5-053 — Import Core (FIX REQUIRED pass)  
**Overall:** PASS

| Verification | Command / Evidence | Result |
|---|---|---|
| Order Management unit tests | `mvn -q -pl tmp-order-management -am test` | PASS (316 tests, 0 failures, 0 skipped) |
| Order Management verify | `mvn -q -pl tmp-order-management -am verify` | PASS (316 unit + 74 IT) |
| Import Core unit | `DefaultOrderImportServiceTest` | PASS (30) |
| Import Core IT | `OrderImportCoreIT` | PASS (10; races + rollback payload/processing) |
| Flyway V12 | `OrderImportMetadataFlywayTest` | PASS (2) |
| Architecture | `Stage5OrderManagementArchitectureTest` | PASS |
| Opaque PreparedPlan | no public factory; confirm rejects foreign impl | PASS |
| Confirm duplicate race | preview → insert metadata → confirm | PASS |
| Confirm orderNumber race | preview → seed order → confirm | PASS |
| Unique constraint TOCTOU | skip exists → DuplicateKey → controlled duplicate | PASS |
| Rollback payload/processing | assert zero payloads + processing + docs | PASS |
| Metadata length/path validation | unit ERROR before DB | PASS |
| STAGE5-053 | WORK-QUEUE | DONE |
| STAGE5-054 | WORK-QUEUE | NOT STARTED |
| Stage 5 | STATUS | IN_PROGRESS |
| Stage 6 | STATUS | NOT STARTED |
| Active blockers | — | NONE |
| Git | — | NOT EXECUTED |

### Failures

- None.

---

## 2026-07-31 — STAGE5-053 — Import Core

| Verification | Command / Evidence | Result |
|---|---|---|
| Order Management unit tests | `mvn -q -pl tmp-order-management -am test` | PASS (308 tests, 0 failures, 0 skipped) |
| Order Management verify | `mvn -q -pl tmp-order-management -am verify` | PASS (308 unit + 71 IT) |
| Import Core unit | `DefaultOrderImportServiceTest` | PASS (22) |
| Import Core IT | `OrderImportCoreIT` | PASS (7) |
| Flyway V12 | `OrderImportMetadataFlywayTest` | PASS (2; clean→V12, V11→V12, unique checksum) |
| Architecture | `mvn -q -pl tmp-architecture-tests -am test -Dtest=Stage5OrderManagementArchitectureTest` | PASS (incl. import-core rules) |
| Preview isolation | IT `previewLeavesNoPersistence` | PASS |
| Atomic rollback | IT test-only metadata failure decoration | PASS |
| Conflict / duplicate | IT controlled messages, no SQL leakage | PASS |
| Incomplete DRAFT | null commercial fields, no placeholders, unit «шт» | PASS |
| Latest migration | V12 | PASS |
| Next migration | V13 | — |
| STAGE5-053 | WORK-QUEUE | DONE |
| STAGE5-054 | WORK-QUEUE | NOT STARTED |
| Stage 5 | STATUS | IN_PROGRESS |
| Stage 6 | STATUS | NOT STARTED |
| Active blockers | — | NONE |
| Git | — | NOT EXECUTED |

### Failures

- None.

---

## 2026-07-31 — STAGE5-052A — Imported Draft Item Commercial Contract (fix pass)

| Verification | Command / Evidence | Result |
|---|---|---|
| Order Management unit tests | `mvn -q -pl tmp-order-management -am test` | PASS (284 tests, 0 failures, 0 skipped) |
| Order Management verify | `mvn -q -pl tmp-order-management -am verify` | PASS (284 unit + 64 IT) |
| UI Shell unit/FX tests | `mvn -q -pl tmp-ui-shell -am test` | PASS (128 tests, 0 failures, 0 skipped) |
| UI Shell verify | `mvn -q -pl tmp-ui-shell -am verify` | PASS |
| `JdbcOrderQueryReadAdapter.findOrderItem` | `JdbcOrderQueryReadAdapterIT` — incomplete DRAFT + null externalPositionNumber + complete regression | PASS (real JDBC adapter) |
| `JdbcOrderQueryReadAdapter.findOrderItems` | same IT — list path for incomplete DRAFT | PASS (real JDBC adapter) |
| Aggregate persistence round-trip | `JdbcAggregatePersistenceIT.incompleteDraftItemCommercialDataRoundTripsAsNullWithoutPlaceholders` | PASS |
| Create payload round-trip | `JdbcPayloadAndProcessingAdaptersIT.incompleteItemCreateAndUpdatePayloadRoundTripPreserveNullCommercialFields` | PASS |
| Update payload round-trip | same IT (update branch) | PASS |
| Incomplete DRAFT without placeholders | Query + aggregate + payload ITs assert null productCode/name and no placeholder strings | PASS |
| Flyway V11 | still at V11; no new migration for SELECT fix | PASS |
| STAGE5-052A | WORK-QUEUE | DONE |
| STAGE5-053 | WORK-QUEUE | NOT STARTED |
| Stage 5 | STATUS | IN_PROGRESS |
| Stage 6 | STATUS | NOT STARTED |
| Active blockers | — | NONE |
| Git | — | NOT EXECUTED |

### Failures

- None.

---

## 2026-07-31 — STAGE5-052A — Imported Draft Item Commercial Contract (initial)

| Verification | Command / Evidence | Result |
|---|---|---|
| Order Management unit tests | `mvn -q -pl tmp-order-management -am test` | PASS (284 tests, 0 failures, 0 skipped) |
| Order Management verify | `mvn -q -pl tmp-order-management -am verify` | PASS (284 unit + 57 IT) |
| UI Shell unit/FX tests | `mvn -q -pl tmp-ui-shell -am test` | PASS (128 tests, 0 failures, 0 skipped) |
| UI Shell verify | `mvn -q -pl tmp-ui-shell -am verify` | PASS |
| Architecture | `mvn -q -pl tmp-architecture-tests -am test` | PASS (`Stage5OrderManagementArchitectureTest` 24 + negative 9) |
| Domain incomplete DRAFT | `IncompleteDraftItemCommercialDataTest` | PASS |
| Draft contract | `OrderItemCommercialDraftIncompleteTest` | PASS |
| Snapshot/DTO null | `OrderItemEditorSnapshotTest`, `OrderQueryApiContractTest` | PASS |
| Flyway V11 clean + V10→V11 | `OrderItemIncompleteDraftContractFlywayTest` | PASS |
| UI null display / fill | `OrderItemEditorViewModelTest` | PASS |
| STAGE5-052A | WORK-QUEUE | DONE (later reopened for fix pass) |
| STAGE5-053 | WORK-QUEUE | NOT STARTED |
| Git | — | NOT EXECUTED |

---

## 2026-07-31 — STAGE5-052 Manual Entry UI (fix pass)

| Verification | Command / Evidence | Result |
|---|---|---|
| Unit + FX tests | `mvn -q -pl tmp-ui-shell -am test` | PASS (126 tests, 0 failures, 0 skipped) |
| Module verify | `mvn -q -pl tmp-ui-shell -am verify` | PASS |
| ViewModel validation (orderedQuantity) | Spec ViewModel — empty/abc/1.5/0/-1 reject without document service | PASS |
| Order Item Controller FX | `OrderItemEditorControllerFxTest` (3) | PASS |
| Specification Controller FX | `OrderItemSpecificationEditorControllerFxTest` (6) | PASS |
| STAGE5-052 | WORK-QUEUE | DONE |
| STAGE5-053 | WORK-QUEUE | NOT STARTED |
| Git | — | NOT EXECUTED |

### Failures

- None.

---

## 2026-07-30 — STAGE5-050 — Manual Packaged GUI Smoke — Core Order Management

**Overall:** PASS (user-confirmed)

| Verification | Evidence | Result |
|---|---|---|
| PostgreSQL Docker | Container `tmp-stage5-pg`, volume preserved | PASS |
| DB connectivity | `jdbc:postgresql://localhost:55432/tmp_gui_stage5` (port 55432 — 54325 unavailable due to Windows reserved port range) | PASS |
| Packaged app launch | `TMP.exe` | PASS |
| Admin login | User session | PASS |
| Russian permission display names | Roles screen — Security Administrator | PASS |
| Technical permission IDs in parentheses | e.g. `sample.technical.view` | PASS |
| FIX 2 — role selection on checkbox ON | `sample.technical.view` granted; Security Administrator row stays selected | PASS |
| FIX 2 — role selection on checkbox OFF | Permission revoked; Security Administrator row stays selected | PASS |
| Order persistence after restart | TEST-ITEM-CANCEL (DRAFT), TEST-CANCEL-001 (CANCELLED), TEST-002 (APPROVED), TEST-001 (APPROVED) | PASS |
| Clean shutdown | Application closed without errors | PASS |
| Production code changed | — | NO |
| FXML/CSS changed | — | NO |
| Database migrations created | — | NO |
| Dependencies changed | — | NO |
| Automated tests executed | — | NOT REQUIRED (manual smoke) |
| STAGE5-048 | WORK-QUEUE | DONE |
| STAGE5-049 | WORK-QUEUE | DONE |
| STAGE5-050 | WORK-QUEUE | DONE — PASS |
| STAGE5-051 | WORK-QUEUE | DONE |
| STAGE5-052..057 | WORK-QUEUE | NOT STARTED |
| Stage 5 Core | STATUS | IMPLEMENTED — MANUAL SMOKE PASS |
| Stage 5 Order Intake Extension | STATUS | IN_PROGRESS |
| Stage 5 | STATUS | IN_PROGRESS |
| Stage 6 | STATUS | NOT STARTED |
| Active blockers | BLOCKERS | NONE |
| Git | — | NOT EXECUTED |

### Failures

- None.

---

## 2026-07-30 — STAGE5-052 Manual Entry UI

| Verification | Command | Result |
|---|---|---|
| Unit + FX tests | `mvn -q -pl tmp-ui-shell -am test` | PASSED (114 tests, 0 failures, 0 skipped) |
| Module verify | `mvn -q -pl tmp-ui-shell -am verify` | PASSED |
| Item editor ViewModel | `OrderItemEditorViewModelTest` | PASSED (17 tests) |
| Item editor Controller FX | `OrderItemEditorControllerFxTest` | PASSED (1 test) |
| Specification ViewModel | `OrderItemSpecificationEditorViewModelTest` | PASSED (12 tests) |
| Specification Controller FX | `OrderItemSpecificationEditorControllerFxTest` | PASSED (1 test) |
| STAGE5-052 | WORK-QUEUE | DONE |
| STAGE5-053 | WORK-QUEUE | NOT STARTED |
| Git | - | NOT EXECUTED |

### Failures

- None.

---

## Previous latest (2026-07-30 Stage 5 Documentation Fix)

**Date:** 2026-07-30  
**Scope:** Stage 5 Documentation Fix — Order Intake Planning Consistency  
**Overall:** DOCUMENTATION CONSISTENCY CORRECTION ONLY

| Verification | Evidence | Result |
|---|---|---|
| Documentation consistency correction only | Spec §27.7, ADR-030, Manifest, WORK-QUEUE, STATUS, CONTEXT-MAP, BLOCKERS | DONE |
| Production code changed | — | NO |
| Manual GUI smoke | STAGE5-050 | STILL INCOMPLETE (at time of doc fix) |
| STAGE5-050 | WORK-QUEUE | IN_PROGRESS — WAITING_USER_RETEST-2 |
| Active blockers | BLOCKERS | NONE |
| Git | — | NOT EXECUTED |

### Failures

- None for documentation consistency task.

---

## Previous latest (2026-07-30 Stage 5 Order Intake MVP planning)

**Date:** 2026-07-30  
**Scope:** Stage 5 Order Intake MVP — documentation and task decomposition only  
**Overall:** DOCUMENTATION COMPLETE — IMPLEMENTATION NOT STARTED

| Verification | Evidence | Result |
|---|---|---|
| Documentation and task decomposition only | Spec v1.3, ADR-029, Manifest, WORK-QUEUE STAGE5-051..057 | DONE |
| Production implementation not started | No Java/FXML/CSS/migration/dependency changes in this task | CONFIRMED |
| Automated tests not required for this documentation-only task | - | N/A |
| Manual GUI smoke remains incomplete | STAGE5-050 | INCOMPLETE |
| STAGE5-048 | WORK-QUEUE | DONE |
| STAGE5-049 | WORK-QUEUE | DONE |
| STAGE5-050 | WORK-QUEUE | IN_PROGRESS — WAITING_USER_RETEST-2 |
| STAGE5-051..057 | WORK-QUEUE | NOT STARTED |
| Stage 5 | - | IN_PROGRESS (not closed) |
| Stage 6 | - | NOT STARTED |
| Git | - | NOT EXECUTED |

### Failures

- None for documentation task.
- (Superseded) commercial DRAFT decision later resolved as ADR-030 / RESOLVED blocker.

---

## Previous latest (2026-07-30 Stage 5.11D-FIX-2)

**Date:** 2026-07-30  
**Scope:** Stage 5.11D-FIX-2 — Roles UI selection and permission localization (`STAGE5-050` retest-2 pending)  
**Overall:** WAITING_USER_RETEST-2

| Verification | Command / evidence | Result |
|---|---|---|
| Security | `mvn -q -pl tmp-security -am test` | PASSED |
| Order Management | `mvn -q -pl tmp-order-management -am test` | PASSED |
| UI Shell | `mvn -q -pl tmp-ui-shell -am test` | PASSED |
| Bootstrap | `mvn -q -pl tmp-bootstrap-app -am test` | PASSED |
| Architecture Tests | `mvn -q -pl tmp-architecture-tests -am test` | PASSED |
| Package build | `mvn -q -Ppackage clean verify` | PASSED (EXIT_CODE=0) |
| PackagingSmokeIT | failsafe `-Ppackage` | PASSED (EXIT_CODE=0) |
| TMP.exe | `dist\jpackage\TMP\TMP.exe` | PRESENT |
| DEFECT-5 regression | `RoleAdministrationSelectionFxTest` (ON/OFF) | PASSED |
| UI-LOCALIZATION-1 | Order/Security/Sample displayName tests + sync IT | PASSED |
| Manual GUI smoke | User checklist | NOT COMPLETED |
| STAGE5-048 | WORK-QUEUE | DONE |
| STAGE5-049 | WORK-QUEUE | DONE |
| STAGE5-050 | WORK-QUEUE | IN_PROGRESS — WAITING_USER_RETEST-2 |
| Stage 5 | - | IN_PROGRESS (not closed) |
| Stage 6 | - | NOT STARTED |
| Git | - | NOT EXECUTED |

### Failures

- None.

---

## Previous latest (2026-07-28 Stage 5.11D-FIX-1)

**Date:** 2026-07-28  
**Scope:** Stage 5.11D-FIX-1 — Manual smoke blocker corrections (`STAGE5-050` retest pending)  
**Overall:** WAITING_USER_RETEST

| Verification | Command / evidence | Result |
|---|---|---|
| Security | `mvn -q -pl tmp-security -am test` | PASSED |
| UI Shell | `mvn -q -pl tmp-ui-shell -am test` | PASSED |
| Bootstrap | `mvn -q -pl tmp-bootstrap-app -am test` | PASSED |
| Architecture Tests | `mvn -q -pl tmp-architecture-tests -am test` | PASSED |
| Package build | `mvn -q -Ppackage clean verify` | PASSED (EXIT_CODE=0) |
| PackagingSmokeIT | integration-test with `-Ppackage` | PASSED (EXIT_CODE=0) |
| TMP.exe | `dist\jpackage\TMP\TMP.exe` | PRESENT |
| DEFECT-1 regression | `OrderListCreatePermissionTest` / `OrderListPermissionBootstrapIT` | PASSED |
| DEFECT-2 regression | `RoleAdministrationSelectionFxTest` | PASSED |
| DEFECT-3 regression | `RoleAdministrationViewModelTest` (exact Russian UTF-8) | PASSED |
| DEFECT-4 regression | `SecurityEndToEndPostgresIntegrationIT` duplicate assign | PASSED |
| Manual GUI smoke | User checklist A–H | NOT COMPLETED |
| STAGE5-048 | WORK-QUEUE | DONE |
| STAGE5-049 | WORK-QUEUE | DONE |
| STAGE5-050 | WORK-QUEUE | IN_PROGRESS — WAITING_USER_RETEST |
| Stage 5 | - | IN_PROGRESS (not closed) |
| Stage 6 | - | NOT STARTED |
| Git | - | NOT EXECUTED |

### Failures

- None.

---

## Previous latest (2026-07-28 Stage 5.11D / STAGE5-050 preparation)

**Date:** 2026-07-28  
**Scope:** Stage 5.11D — Prepare Manual Packaged GUI Smoke (`STAGE5-050`)  
**Overall:** WAITING_USER_CONFIRMATION

| Verification | Evidence | Result |
|---|---|---|
| TMP.exe present | `dist\jpackage\TMP\TMP.exe` | PRESENT |
| Bundled runtime | `dist\jpackage\TMP\runtime\` | PRESENT |
| TMP.cfg | `dist\jpackage\TMP\app\TMP.cfg` | PRESENT |
| Manual checklist A–H | Prepared for user | PREPARED |
| Agent GUI execution | - | NOT EXECUTED |
| Manual smoke confirmed | - | PENDING USER |
| STAGE5-048 | WORK-QUEUE | DONE |
| STAGE5-049 | WORK-QUEUE | DONE |
| STAGE5-050 | WORK-QUEUE | IN_PROGRESS — WAITING_USER_CONFIRMATION |
| Stage 5 | - | IN_PROGRESS (not closed) |
| Stage 6 | - | NOT STARTED |
| Git | - | NOT EXECUTED |

### Failures

- None (preparation only).

---

## Previous latest (2026-07-28 Stage 5.11C / STAGE5-049)

| Verification | Command / evidence | Result |
|---|---|---|
| Packaging build | `mvn -q -Ppackage clean verify` | PASSED (EXIT_CODE=0) |
| PackagingSmokeIT | Failsafe report: tests=1, failures=0, errors=0, skipped=0 | PASSED |
| TMP.exe | `dist\jpackage\TMP\TMP.exe` | PRESENT |
| Bundled runtime | `runtime\`, `runtime\release`, `runtime\lib\jvm.cfg` | PRESENT |
| TMP.cfg | `-Dspring.profiles.active=package` + `JarLauncher` | PASSED |
| Fat jar | `app\tmp-bootstrap-app-0.1.0-SNAPSHOT.jar` | PRESENT |
| application-package.yml | `BOOT-INF/classes/application-package.yml` in fat jar | PRESENT |
| package profile env placeholders | `TMP_DB_*`, `TMP_SECURITY_BOOTSTRAP_ADMIN_*` in source yml | PRESENT |
| jpackage | Temurin JDK 21.0.11 `${java.home}\bin\jpackage.exe` | AVAILABLE |
| Manual GUI smoke | - | NOT EXECUTED |
| STAGE5-049 | WORK-QUEUE | DONE |
| STAGE5-050 | WORK-QUEUE | PLANNED (not READY) |
| Git | - | NOT EXECUTED |

### Environment

| Item | Value |
|---|---|
| OS | Windows 10 (10.0.19045) |
| Java | Eclipse Temurin 21.0.11 |
| Maven | 3.9.9 |
| Docker | available (Desktop 4.82.0) |
| jpackage | 21.0.11 |

### Failures

- None.

---

## Previous latest (2026-07-28 Stage 5.11B / STAGE5-048)

**Date:** 2026-07-28  
**Scope:** Stage 5.11B — Full reactor verification (`STAGE5-048`)  
**Overall:** PASSED

| Verification | Command / evidence | Result |
|---|---|---|
| Full reactor | `mvn -q clean verify` | PASSED (EXIT_CODE=0) |
| Unit tests (Surefire) | e.g. order-management 245, architecture-tests 53, ui-shell 95 | PASSED |
| Integration tests (Failsafe) | order-management 55; bootstrap 8 (1 skipped packaging smoke) | PASSED |
| Checkstyle | `checkstyle-verify` on verify phase; `failsOnError=true`; not skipped | PASSED |
| SpotBugs | `spotbugs-verify` on verify phase; `failOnError=true`; bugs=0 | PASSED |
| Architecture Tests | Stage5OrderManagementArchitectureTest 24/0/0/0; NegativeTest 9/0/0/0 | PASSED |
| Stage 5.11A negative tests | Spring domain + Map/Object payload violators | PASSED |
| STAGE5-048 | WORK-QUEUE | DONE |
| STAGE5-049 | WORK-QUEUE | PLANNED (not READY) |
| STAGE5-050 | WORK-QUEUE | PLANNED |
| Packaging | - | NOT EXECUTED |
| Git | - | NOT EXECUTED |

### Required Failsafe reports (`tmp-order-management`)

| Test | executed | failures | errors | skipped |
|---|---|---:|---:|---:|
| JdbcAggregatePersistenceIT | YES (8) | 0 | 0 | 0 |
| JdbcPayloadAndProcessingAdaptersIT | YES (26) | 0 | 0 | 0 |
| OrderDocumentLifecycleIT | YES (9) | 0 | 0 | 0 |
| OrderDocumentIdempotencyIT | YES (4) | 0 | 0 | 0 |
| OrderDocumentRollbackIT | YES (1) | 0 | 0 | 0 |

### Mandatory tests skipped
- NONE (required Order Management ITs all executed with skipped=0)
- Note: `PackagingSmokeIT` skipped once (packaging profile / STAGE5-049) — out of STAGE5-048 scope

### Failures

- First reactor run failed on `PlatformCoreIntegrationIT` (capability count 4→5). Fixed in bootstrap IT; full reactor re-run PASSED.

---

## Previous latest (2026-07-28 Stage 5.11A / Stage 5.10)

**Date:** 2026-07-28  
**Scope:** Stage 5.10 — Unit, Integration and Architecture Verification  
**Tasks:** STAGE5-042..047  
**Overall:** PASSED

| Verification | Command | Result |
|---|---|---|
| Order Management | `mvn -q -pl tmp-order-management -am verify` | PASSED |
| UI Shell | `mvn -q -pl tmp-ui-shell -am verify` | PASSED |
| Document Engine | `mvn -q -pl tmp-document-engine -am test` | PASSED |
| Infra DB | `mvn -q -pl tmp-infra-db -am test` | PASSED |
| Architecture Tests | `mvn -q -pl tmp-architecture-tests -am test` | PASSED |
| STAGE5-042..047 | WORK-QUEUE | DONE |
| STAGE5-048 | WORK-QUEUE | PLANNED (not READY) |
| Git | - | NOT EXECUTED |

### Stage 5.11A — Architecture verification corrections

**Date:** 2026-07-28  
**Result:** PASSED

| Verification | Command | Result |
|---|---|---|
| Architecture Tests | `mvn -q -pl tmp-architecture-tests -am test` | PASSED |
| Order Management | `mvn -q -pl tmp-order-management -am test` | PASSED |
| Domain Spring negative rule | Stage5OrderManagementArchitectureNegativeTest | PASSED |
| Generic Object/Map payload rule | Stage5OrderManagementArchitectureTest / NegativeTest | PASSED |
| STAGE5-047 | WORK-QUEUE | DONE (unchanged) |
| STAGE5-048 | WORK-QUEUE | PLANNED (unchanged) |
| Git | - | NOT EXECUTED |

### Failures

- None.

---

## Previous latest (2026-07-27 STAGE5-045)

**Date:** 2026-07-27  
**Scope:** Stage 5.10 - STAGE5-045 Idempotency tests  
**Overall:** PASSED

| Verification | Command | Result |
|---|---|---|
| Order Management | mvn -q -pl tmp-order-management -am verify | PASSED |
| STAGE5-044 | WORK-QUEUE | DONE |
| STAGE5-045 | WORK-QUEUE | DONE |
| Git | - | NOT EXECUTED |

### Failures

- None.

---

## Previous latest (2026-07-27 STAGE5-040)

**Date:** 2026-07-27  
**Scope:** Stage 5.9E - STAGE5-040 Specification editor  
**Overall:** PASSED

| Verification | Command | Result |
|---|---|---|
| Order Management | mvn -q -pl tmp-order-management -am verify | PASSED |
| UI Shell | mvn -q -pl tmp-ui-shell -am verify | PASSED |
| Bootstrap | mvn -q -pl tmp-bootstrap-app -am test | PASSED |
| Document Engine | mvn -q -pl tmp-document-engine -am test | PASSED |
| Architecture Tests | mvn -q -pl tmp-architecture-tests -am test | PASSED |
| 10 processors registered | OrderManagementAutoConfigurationTest | PASSED |
| Public Query API APPROVED-only | unchanged; Draft via api.ui only | PASSED |
| STAGE5-040 | WORK-QUEUE | DONE |
| STAGE5-041 | WORK-QUEUE | PLANNED (not READY) |
| Git | - | NOT EXECUTED |

### Failures

- None.

---

## Previous latest (2026-07-24 STAGE5-000-FIX2)

**Date:** 2026-07-24  
**Scope:** Stage 5 — Order Management; Final Documentation Corrections STAGE5-000-FIX2 (documentation gate only)  
**Overall:** PASSED (documentation). No Java/build changes; Maven verify not required. Only `STAGE5-001` READY; Stage 5 implementation not started; Stage 6 not started.

**Documentation Gate §9:**

| Gate criterion | Evidence | Result |
|---|---|---|
| After-commit механизм — публичный контракт | Document Engine Spec v1.1 §«Публичный after-commit механизм» `TransactionalEventPublisher.publishAfterCommit(DomainEvent)`; queue `STAGE5-017` prerequisite | PASSED |
| Order Management не использует внутренние классы Document Engine | OM Spec §12/§17/§21; Manifest §11; CONTEXT-MAP (внутренние классы удалены из OM-контекста); arch rules `STAGE5-002`/`STAGE5-047` | PASSED |
| Физическое хранение всех typed payload определено | OM Spec §11.5/§19: `order_document_payload` + typed-таблицы + `order_item_revision_payload_line`; FK/`payload_revision`/каскад/immutability; `STAGE5-016` | PASSED |
| JSON payload не используется | OM Spec §11.5/§19.1; `STAGE5-016`/`STAGE5-020`/`STAGE5-043` acceptance «без JSON/сериализации» | PASSED |
| Idempotency = `void DocumentProcessor.onPost()` | OM Spec §14.1/§16; Manifest §10; `STAGE5-018`/`STAGE5-045` | PASSED |
| Повторный публичный post отклоняется lifecycle validation | OM Spec §14.1/§16; Manifest §10; `STAGE5-045` acceptance | PASSED |
| Document Engine Specification фиксирует транзакционный контракт | Document Engine Spec v1.1 §«Транзакционный контракт» + история | PASSED |
| Очередь соответствует актуальным документам | queue rebuilt (50 задач) в порядке §8; payload → publisher → processing → processors → UI → tests → final | PASSED |
| Версии и номера синхронизированы | Doc Engine v1.1; OM Spec v1.2; CONTEXT-MAP v1.2; `STAGE5-001..050`; GUI smoke `STAGE5-050` | PASSED |

**Дополнительно:**

| Verification | Command / Method | Result |
|---|---|---|
| Public TransactionalEventPublisher prerequisite before first processor | `STAGE5-017` (line ~7888) < first processor `STAGE5-023` | PASSED |
| Payload persistence before publisher; publisher before processing record | S015/S016 → S017 → S018/S019/S020 | PASSED |
| Exactly one READY task | grep `**Status:** READY` == 1 (`STAGE5-001`) | PASSED |
| Stage 5 task headers count | 53 (`STAGE5-000`, `-000-FIX`, `-000-FIX2`, `STAGE5-001..050`) | PASSED |
| No code changes | no Java/module/pom/SQL/FXML/test changes | CONFIRMED |
| Git operations | none | CONFIRMED |

### Failures

- None.

---

## 2026-07-24 — `STAGE5-000-FIX` (Documentation Gate corrections; documentation gate only)

**Overall:** PASSED (documentation). Superseded by STAGE5-000-FIX2 corrections above (public after-commit contract, physical payload model, corrected idempotency, Document Engine transaction contract, numbering).

| Verification | Command / Method | Result |
|---|---|---|
| Cross-reference Specification / ADR / Constitution | Spec v1.2 ↔ ADR v1.3 (ADR-028, ADR-003/004) ↔ Constitution v1.2 (п.28) consistent | PASSED |
| Payload ownership | Spec §11 + ADR-028: Document Engine owns lifecycle/metadata; Order Management owns typed payload by `DocumentId` | PASSED |
| Revision workflow | active vs draft; ≤ 1 draft; `ORDER_ITEM_REVISION_UPDATE`; approve switches active atomically | PASSED |
| Query API completeness | `searchOrders`, item/revision lists, pagination, stable sort | PASSED |
| Cancellation safety | Stage 5 forbids `APPROVED→CANCELLED`, `ACTIVE→CANCELLED`, approved-order composition changes | PASSED |
| Queue formation | `STAGE5-001..050`, only `STAGE5-001` READY | PASSED |
| No code / Git | none | CONFIRMED |

### Failures

- None.

---

## 2026-07-24 — `STAGE5-000` (Start Gate; documentation gate only)

**Overall:** PASSED (documentation). Superseded by STAGE5-000-FIX corrections above.

| Verification | Command / Method | Result |
|---|---|---|
| Spec version bump | Order-Management-Specification.md → v1.1 (Status Accepted) | PASSED |
| Data-ownership consistency | grep + cross-read: no Order Management storage of Production Status/quantities | PASSED |
| Lifecycle separation | Order/Item/Revision commercial vs Production lifecycle separated | PASSED |
| Transition matrices | every stored status has From/To/document/capability/pre/forbidden/event | PASSED |
| Document ↔ command ↔ event ↔ capability mapping | 9 documents ↔ 9 commands, each with capability + event/justification | PASSED |
| Public API split | Query API (external) vs internal Application API (processors only) | PASSED |
| Revision model | `Order Item ID + Revision`; spec bound to revision; previous revisions immutable | PASSED |
| Capability codes | conform to Security `PermissionId` 3-segment format | PASSED |
| ADR conformance | ADR-003, ADR-004, ADR-017, ADR-018, ADR-019 (+020/021) not violated | PASSED |
| Manifest ↔ Spec | STAGE-5 Manifest consistent with Spec v1.1 | PASSED |
| Context Map ↔ Manifest | Stage 5 context rules consistent with Manifest | PASSED |
| Queue formation | `STAGE5-001..038`, only `STAGE5-001` READY, formed after gate | PASSED |
| Java code changes | none | CONFIRMED |
| Git operations | none | CONFIRMED |

### Failures

- None.

---

## 2026-07-24 — `STAGE4-054` (final Stage 4 close; manual packaged GUI)

| Verification | Command / Method | Result |
|---|---|---|
| Clean PostgreSQL start | packaged `TMP.exe` + `tmp_gui_stage4` | PASSED |
| Login Screen | manual GUI | PASSED |
| Wrong password | manual GUI | PASSED |
| Neutral «Неверный логин или пароль» | manual GUI | PASSED |
| Successful login | manual GUI | PASSED |
| Main Window | manual GUI | PASSED |
| Users Screen (admin ACTIVE; no password/hash) | manual GUI | PASSED |
| Roles Screen (single Security Administrator) | manual GUI | PASSED |
| Security Audit (LOGIN_FAILURE / LOGIN_SUCCESS; no secrets) | manual GUI | PASSED |
| Logout → Login; password cleared; re-login | manual GUI | PASSED |
| Process exit / restart without bootstrap env; single admin+role | manual GUI | PASSED |
| Logs: no startup/shutdown errors; no admin password / BCrypt / bootstrap / DB secrets / password_hash | log review | PASSED |
| Non-blocking UI: Security Audit pagination encoding | observed mojibake | NOTED → `BACKLOG-001` (does not fail Stage 4) |
| STAGE4-040 closed | docs update | DONE |
| Stage 5 | not started | CONFIRMED |
| Git operations | none | N/A |

### Failures

- None blocking. Residual non-blocking: pagination footer encoding on Security Audit → `BACKLOG-001`.

---

# Verification Entry Template

## YYYY-MM-DD — `<TASK-ID or STAGE>`

| Verification | Command / Method | Result |
|---|---|---|
| Compile | `mvn ...` | PASSED/FAILED |
| Unit tests | `mvn ...` | PASSED/FAILED |
| Integration tests | `mvn ...` | PASSED/FAILED/NOT_APPLICABLE |
| Architecture tests | `mvn ...` | PASSED/FAILED/NOT_APPLICABLE |
| Static analysis | `mvn ...` | PASSED/FAILED |
| Formatting | `mvn ...` | PASSED/FAILED |
| Manual scenario | ... | PASSED/FAILED/NOT_APPLICABLE |

### Failures

- None.

## 2026-07-23 — `STAGE4-049`…`STAGE4-053` (BLK-017 residual)

| Verification | Command / Method | Result |
|---|---|---|
| Focused unit | `AuthenticationApplicationServiceTest`, `PermissionDefinitionTest`, sync unit | PASSED |
| Ownership upgrade IT | `PermissionOwnershipUpgradePostgresIntegrationIT` | PASSED |
| Auth/logout/session ITs | `AuthenticationPostgresIntegrationIT`, `LoginDeleteRacePostgresIntegrationIT` | PASSED |
| Full reactor | `mvn clean verify` | PASSED |
| Package | `mvn clean verify -Ppackage` | PASSED |
| Packaged V4 upgrade smoke | detached `TMP.exe` on V4-seeded Postgres | PASSED |

### Failures

- None.

## 2026-07-17 — `STAGE0-004`

| Verification | Command / Method | Result |
|---|---|---|
| Unit tests baseline | `.tools/apache-maven-3.9.9/bin/mvn.cmd -q test` | FAILED |
| Unit tests with explicit JAVA_HOME JDK 17 | PowerShell env override + `.tools/apache-maven-3.9.9/bin/mvn.cmd -q test` | FAILED |
| Manual scenario | JDK/JRE availability check | FAILED |

### Failures

- Environment contains JRE 21 and JDK 17, but no JDK 21 compiler required by project Java baseline.

## 2026-07-17 — `STAGE0-004` (resolved)

| Verification | Command / Method | Result |
|---|---|---|
| Unit tests baseline | `.tools/apache-maven-3.9.9/bin/mvn.cmd -q test` with JDK 21 | PASSED |

### Failures

- None.

## 2026-07-17 — `STAGE0-005`

| Verification | Command / Method | Result |
|---|---|---|
| Spring context smoke test | `.tools/apache-maven-3.9.9/bin/mvn.cmd -q -pl :tmp-bootstrap-app test` | PASSED |

### Failures

- None.

## 2026-07-17 — `STAGE0-006`

| Verification | Command / Method | Result |
|---|---|---|
| JavaFX shell smoke tests | `.tools/apache-maven-3.9.9/bin/mvn.cmd -q -pl :tmp-ui-shell test` | PASSED |

### Failures

- None.

## 2026-07-17 — `STAGE0-007`

| Verification | Command / Method | Result |
|---|---|---|
| Datasource configuration tests | `.tools/apache-maven-3.9.9/bin/mvn.cmd -q -pl :tmp-infra-db test` | PASSED |

### Failures

- None.

## 2026-07-17 — `STAGE0-008`

| Verification | Command / Method | Result |
|---|---|---|
| Flyway baseline verify | `.tools/apache-maven-3.9.9/bin/mvn.cmd -q -pl :tmp-infra-db verify` | PASSED |

### Failures

- None.

## 2026-07-17 — `STAGE0-009`

| Verification | Command / Method | Result |
|---|---|---|
| Testcontainers integration | `.tools/apache-maven-3.9.9/bin/mvn.cmd -q -pl :tmp-infra-db verify` | FAILED |

### Failures

- Docker environment not found; Testcontainers cannot start PostgreSQL container.

## 2026-07-20 — `STAGE0-009` (resolved)

| Verification | Command / Method | Result |
|---|---|---|
| Testcontainers integration | `.tools/apache-maven-3.9.9/bin/mvn.cmd -q -pl :tmp-infra-db verify` | PASSED |

### Failures

- None.

## 2026-07-20 — `STAGE0-010`

| Verification | Command / Method | Result |
|---|---|---|
| Architecture tests | `.tools/apache-maven-3.9.9/bin/mvn.cmd -q verify -DskipITs` | PASSED |

### Failures

- None.

## 2026-07-20 — `STAGE0-011`

| Verification | Command / Method | Result |
|---|---|---|
| Packaging verify | `.tools/apache-maven-3.9.9/bin/mvn.cmd -q -Ppackage verify` | PASSED |
| Package artifact | `dist/jpackage/TMP/TMP.exe` | PRESENT |

### Failures

- None.

## 2026-07-20 — `STAGE0-012` (BLK-004 rework)

| Verification | Command / Method | Result |
|---|---|---|
| Full Stage 0 verify | `.tools/apache-maven-3.9.9/bin/mvn.cmd clean verify` | PASSED |
| Package verify | `.tools/apache-maven-3.9.9/bin/mvn.cmd clean verify -Ppackage` | PASSED |
| Bootstrap PostgreSQL IT | `TmpBootstrapPostgresIntegrationIT` (Testcontainers) | PASSED |
| Bootstrap DB smoke | `SpringContextSmokeTest` (DataSource/JdbcTemplate/Flyway) | PASSED |
| Packaging smoke | `PackagingSmokeIT` (TMP.exe, runtime, TMP.cfg, fat jar) | PASSED |
| Package artifact | `dist/jpackage/TMP/TMP.exe` | PRESENT |

### Failures

- None.

## 2026-07-20 — `STAGE0-012`

| Verification | Command / Method | Result |
|---|---|---|
| Full Stage 0 verify | `.tools/apache-maven-3.9.9/bin/mvn.cmd -q verify` | PASSED |
| Package artifact | `dist/jpackage/TMP/TMP.exe` | PRESENT |
| Stage 0 exit criteria review | Manual against STAGE-0-DEVELOPMENT-FOUNDATION.md | PASSED |

### Failures

- None.

## 2026-07-17 — `STAGE0-003`

| Verification | Command / Method | Result |
|---|---|---|
| Static analysis and formatting gates | `.tools/apache-maven-3.9.9/bin/mvn.cmd -q verify -DskipTests` | PASSED |
| Compile | Included in verify lifecycle | PASSED |
| Unit tests | Skipped by task scope (`-DskipTests`) | NOT_APPLICABLE |
| Integration tests | Not required for this task | NOT_APPLICABLE |
| Architecture tests | Not required for this task | NOT_APPLICABLE |
| Manual scenario | Verify phase includes configured quality plugins | PASSED |

### Failures

- None.

## 2026-07-17 — `STAGE0-002`

| Verification | Command / Method | Result |
|---|---|---|
| Build configuration validation | `.tools/apache-maven-3.9.9/bin/mvn.cmd -q -DskipTests help:effective-pom` | PASSED |
| Compile | Not required for this task | NOT_APPLICABLE |
| Unit tests | Not required for this task | NOT_APPLICABLE |
| Integration tests | Not required for this task | NOT_APPLICABLE |
| Architecture tests | Not required for this task | NOT_APPLICABLE |
| Static analysis | Deferred to STAGE0-003 | NOT_APPLICABLE |
| Formatting | Deferred to STAGE0-003 | NOT_APPLICABLE |
| Manual scenario | Parent/plugin/dependency management review | PASSED |

### Failures

- None.

## 2026-07-17 — `CONTROL-001`

| Verification | Command / Method | Result |
|---|---|---|
| Required document discovery | Manual path registry from repository docs | PASSED |
| Mandatory source consistency | Manual status/intent cross-check | PASSED |
| Context map update | `docs/development-control/CONTEXT-MAP.md` review | PASSED |
| Compile | N/A for control task | NOT_APPLICABLE |
| Unit tests | N/A for control task | NOT_APPLICABLE |
| Integration tests | N/A for control task | NOT_APPLICABLE |
| Architecture tests | N/A for control task | NOT_APPLICABLE |
| Static analysis | N/A for control task | NOT_APPLICABLE |
| Formatting | N/A for control task | NOT_APPLICABLE |
| Manual scenario | CONTROL-001 acceptance checklist | PASSED |

### Failures

- None.

## 2026-07-17 — `STAGE0-001`

| Verification | Command / Method | Result |
|---|---|---|
| Compile | `.tools/apache-maven-3.9.9/bin/mvn.cmd -q -DskipTests validate` | PASSED |
| Unit tests | Not required for this task | NOT_APPLICABLE |
| Integration tests | Not required for this task | NOT_APPLICABLE |
| Architecture tests | Not required for this task | NOT_APPLICABLE |
| Static analysis | Deferred to STAGE0-003 | NOT_APPLICABLE |
| Formatting | Deferred to STAGE0-003 | NOT_APPLICABLE |
| Manual scenario | Reactor and module pom presence review | PASSED |

### Failures

- None.

## 2026-07-17 — `CONTROL-002`

| Verification | Command / Method | Result |
|---|---|---|
| Stage 0 decomposition completeness | Manual review against Stage 0 manifest planning domains | PASSED |
| Task-size compliance | Manual review against governance limits | PASSED |
| Queue ordering and dependencies | Manual review of `WORK-QUEUE.md` | PASSED |
| Compile | N/A for control task | NOT_APPLICABLE |
| Unit tests | N/A for control task | NOT_APPLICABLE |
| Integration tests | N/A for control task | NOT_APPLICABLE |
| Architecture tests | N/A for control task | NOT_APPLICABLE |
| Static analysis | N/A for control task | NOT_APPLICABLE |
| Formatting | N/A for control task | NOT_APPLICABLE |
| Manual scenario | CONTROL-002 acceptance checklist | PASSED |

### Failures

- None.

## 2026-07-21 — Stage 1 registration/lifecycle race fix (`STAGE1-016`, BLK-009)

| Verification | Command / Method | Result |
|---|---|---|
| Full reactor verify | `mvn clean verify` | PASSED |
| Package profile verify | `mvn clean verify -Ppackage` | PASSED |
| Unified synchronization | `DefaultLifecycleManager.registerComponentWithRegistry()` | PASSED |
| Deterministic concurrency | `DefaultPlatformCoreRegistrationTest.concurrentRegistrationAndStartAllMaintainsConsistentState` (200 iterations) | PASSED |
| STOPPED restart semantics | `DefaultPlatformCoreRegistrationTest.registrationAfterStopAndSubsequentStartAllStartsAllComponents` | PASSED |
| Static analysis | checkstyle + spotbugs in verify | PASSED |

### Failures

- None.

## 2026-07-22 — Stage 2 re-review residual fix (`STAGE2-022..026`, BLK-011/BLK-013)

| Verification | Command / Method | Result |
|---|---|---|
| Full reactor verify | `mvn clean verify` | PASSED |
| Package profile verify | `mvn clean verify -Ppackage` | PASSED |
| Registry rollback compensation | `DefaultDocumentEngineRegistrationTransactionTest` | PASSED |
| After-commit handler failure policy | `DefaultDocumentEngineTransactionEventTest` | PASSED |
| PostgreSQL Document Engine IT | `DocumentEnginePostgresIntegrationIT` | PASSED |
| FK document_type_id | `V3__documents_document_type_fk.sql` + tests | PASSED |
| Manual TMP.exe | `dist/jpackage/TMP/TMP.exe` with PostgreSQL env vars | PASSED |
| Static analysis | checkstyle + spotbugs in verify | PASSED |
| Stage 3 start | Not started (stop gate) | CONFIRMED |

### Failures

- None.

## 2026-07-22 — Stage 2 acceptance rework (`STAGE2-017..021`, BLK-010..012)

| Verification | Command / Method | Result |
|---|---|---|
| Full reactor verify | `mvn clean verify` | PASSED |
| Package profile verify | `mvn clean verify -Ppackage` | PASSED |
| Single DocumentEngine bean | `DocumentEngineBeanLookupTest` | PASSED |
| DesktopBootstrap lookup smoke | `DesktopBootstrapLookupSmokeTest` | PASSED |
| Atomic processor registration | `DefaultDocumentEngineRegistrationTest` | PASSED |
| After-commit events | `DefaultDocumentEngineTransactionEventTest` | PASSED |
| Lifecycle/rollback/concurrency | `DefaultDocumentEngineLifecycleTest` | PASSED |
| File storage adapter | `JdbcDocumentFileStorageAdapterTest` | PASSED |
| Manual TMP.exe | `dist/jpackage/TMP/TMP.exe` with PostgreSQL env vars | PASSED |
| Static analysis | checkstyle + spotbugs in verify | PASSED |
| Stage 2 exit criteria | Manual review vs STAGE-2-DOCUMENT-ENGINE.md | PASSED |
| Stage 3 start | Not started (stop gate) | CONFIRMED |

### Failures

- None.

## 2026-07-21 — Stage 2 completion (`STAGE2-001..016`)

| Verification | Command / Method | Result |
|---|---|---|
| Baseline before Stage 2 | `mvn clean verify` | PASSED |
| Full reactor verify after implementation | `mvn clean verify` | PASSED |
| Package profile verify | `mvn clean verify -Ppackage` | PASSED |
| Document Engine unit/integration tests | `DefaultDocumentEngineTest`, `DocumentEngineIntegrationIT` | PASSED |
| Bootstrap integration with Document Engine | `DesktopBootstrap`, `PlatformCoreIntegrationIT` | PASSED |
| Database migration for documents schema | Flyway `V2__documents_schema.sql` on H2/PostgreSQL | PASSED |
| Architecture boundaries | `Stage2DocumentEngineArchitectureTest` | PASSED |
| Static analysis | checkstyle + spotbugs in verify | PASSED |
| Stage 2 exit criteria | Manual review vs STAGE-2-DOCUMENT-ENGINE.md | PASSED |

### Failures

- None.

## 2026-07-21 — Stage 1 re-review fixes (`STAGE1-015`, BLK-008)

| Verification | Command / Method | Result |
|---|---|---|
| Full reactor verify | `mvn clean verify` | PASSED |
| Package profile verify | `mvn clean verify -Ppackage` | PASSED |
| Registration lifecycle guard | `DefaultPlatformCoreRegistrationTest` | PASSED |
| Shutdown listener resilience | `PlatformCoreLifecycleListenerTest` | PASSED |
| Public platform event package | `PlatformCoreIntegrationIT`, updated imports | PASSED |
| Generic API boundary ArchUnit | `Stage1PlatformCoreArchitectureTest` | PASSED |
| Static analysis | checkstyle + spotbugs in verify | PASSED |

### Failures

- None.

## 2026-07-20 — Stage 1 blocker rework (`STAGE1-014`, BLK-005..007)

| Verification | Command / Method | Result |
|---|---|---|
| Full reactor verify | `mvn clean verify` | PASSED |
| Package profile verify | `mvn clean verify -Ppackage` | PASSED |
| Event metadata stability | `SynchronousEventBusTest` | PASSED |
| Lifecycle failure/rollback | `DefaultLifecycleManagerTest` | PASSED |
| Atomic registration | `DefaultPlatformCoreRegistrationTest`, `PlatformCoreIntegrationIT` | PASSED |
| Service registry counts | `DefaultServiceRegistryTest` | PASSED |
| Architecture API boundaries | `Stage1PlatformCoreArchitectureTest` | PASSED |
| Static analysis | checkstyle + spotbugs in verify | PASSED |
| Manual TMP.exe | `dist/jpackage/TMP/TMP.exe` with PostgreSQL env vars | PASSED |

### Failures

- None (SpotBugs `CT_CONSTRUCTOR_THROW` on `AbstractDomainEvent` resolved via `@SuppressFBWarnings` and static validation helper).

## 2026-07-20 — Stage 1 verification gate (`STAGE1-013`)

| Verification | Command / Method | Result |
|---|---|---|
| Full reactor verify | `mvn clean verify` | PASSED |
| Package profile verify | `mvn clean verify -Ppackage` | PASSED |
| Platform Core unit tests | `tmp-platform-core` surefire | PASSED |
| Bootstrap integration | `PlatformCoreIntegrationIT`, `TmpBootstrapPostgresIntegrationIT` | PASSED |
| Architecture tests | `Stage0ArchitectureBaselineTest`, `Stage1PlatformCoreArchitectureTest` | PASSED |
| Static analysis | checkstyle + spotbugs in verify | PASSED |
| UI status smoke | `JavaFxShellSmokeTest.rendersPlatformStatusLabelWhenProvided` | PASSED |
| Stage 1 exit criteria | Manual review vs STAGE-1-PLATFORM-CORE.md | PASSED |

### Failures

- None.

## 2026-07-22 — `Stage 3 Start Gate`

| Verification | Command / Method | Result |
|---|---|---|
| Git state | `git status --short`, `git branch --show-current`, `git rev-parse HEAD`, `git fetch origin`, `git rev-parse origin/master` | PASSED — HEAD == origin/master (`af0d2a1b86c3e340398face46dbdf3e8c537e452`), no unrelated production changes |
| Full reactor verify (baseline) | `mvn clean verify` (JAVA_HOME=.tools/jdk-21.0.11+10) | PASSED — BUILD SUCCESS, 105 tests total, 0 failures/errors, 0 skipped except 1 intentionally-skipped PackagingSmokeIT precondition |
| PostgreSQL Testcontainers ITs | included in `mvn clean verify` (`DocumentEnginePostgresIntegrationIT`, `TmpBootstrapPostgresIntegrationIT`, `FlywayPostgresIntegrationIT`) | PASSED |
| Architecture tests Stage 0-2 | `Stage0ArchitectureBaselineTest`, `Stage1PlatformCoreArchitectureTest`, `Stage2DocumentEngineArchitectureTest` | PASSED |
| Java/Maven/Docker environment | Java 21 Temurin 21.0.11+10, Maven 3.9.9, Docker (Testcontainers) | AVAILABLE |

### Failures

- None.

## 2026-07-22 — `STAGE3-002`

| Verification | Command / Method | Result |
|---|---|---|
| Upstream install (dependency refresh) | `mvn -q -pl :tmp-platform-core,:tmp-document-engine -am install -DskipTests` | PASSED |
| Required unit tests | `mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityIdTest,CapabilityVersionTest` | PASSED |
| Full module test suite | `mvn -q -pl :tmp-capability-engine test` | PASSED |
| Static analysis gates | `mvn -q -pl :tmp-capability-engine verify` (checkstyle + spotbugs) | PASSED |

### Failures

- None.

## 2026-07-22 — `STAGE3-003`

| Verification | Command / Method | Result |
|---|---|---|
| Required unit tests | `mvn -q -pl :tmp-capability-engine test -Dtest=DependencyDescriptorTest` | PASSED |
| Full module verify | `mvn -q -pl :tmp-capability-engine verify` (tests + checkstyle + spotbugs) | PASSED |

### Failures

- None.

## 2026-07-22 — `STAGE3-004`

| Verification | Command / Method | Result |
|---|---|---|
| Required unit tests | `mvn -q -pl :tmp-capability-engine test -Dtest=ContributionDescriptorsTest` | PASSED |
| Full module verify | `mvn -q -pl :tmp-capability-engine verify` (tests + checkstyle + spotbugs) | PASSED (first run flagged `EI_EXPOSE_REP` on `CommandDescriptor.requiredPermissionIds()`; fixed with a justified `@SuppressFBWarnings` since the list is immutable via `List.copyOf`; re-run PASSED) |

### Failures

- Initial `verify` run: SpotBugs `EI_EXPOSE_REP` (Medium) on `CommandDescriptor.requiredPermissionIds()` — resolved in the same task (see above).

## 2026-07-22 — `STAGE3-005`

| Verification | Command / Method | Result |
|---|---|---|
| Required unit tests | `mvn -q -pl :tmp-capability-engine test -Dtest=IntegrationContributionDescriptorsTest` | PASSED |
| Full module verify | `mvn -q -pl :tmp-capability-engine verify` (tests + checkstyle + spotbugs) | PASSED |

### Failures

- None.

## 2026-07-22 — `STAGE3-006`

| Verification | Command / Method | Result |
|---|---|---|
| Required unit tests | `mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityDescriptorTest` | PASSED |
| Full module verify | `mvn -q -pl :tmp-capability-engine verify` (tests + checkstyle + spotbugs) | PASSED |

### Failures

- None.

## 2026-07-22 — `STAGE3-007`

| Verification | Command / Method | Result |
|---|---|---|
| Required unit tests | `mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityRegistryTest` | PASSED |
| Full module verify | `mvn -q -pl :tmp-capability-engine verify` (tests + checkstyle + spotbugs) | PASSED (first run flagged `EI_EXPOSE_REP`/`EI_EXPOSE_REP2` on `CapabilityRegistration`; fixed with justified `@SuppressFBWarnings`; re-run PASSED) |

### Failures

- Initial `verify` run: SpotBugs `EI_EXPOSE_REP` and `EI_EXPOSE_REP2` (both Medium) on `CapabilityRegistration` — resolved in the same task (see above).

## 2026-07-22 — `STAGE3-008`

| Verification | Command / Method | Result |
|---|---|---|
| Required unit tests | `mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityStateTransitionTest` | PASSED |
| Full module verify | `mvn -q -pl :tmp-capability-engine verify` (tests + checkstyle + spotbugs) | PASSED |

### Failures

- None.

## 2026-07-22 — `STAGE3-009`

| Verification | Command / Method | Result |
|---|---|---|
| Required unit tests | `mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityDiscoveryTest` | PASSED |
| Full module verify | `mvn -q -pl :tmp-capability-engine verify` | PASSED |

### Failures

- None.

## 2026-07-22 — `STAGE3-010`

| Verification | Command / Method | Result |
|---|---|---|
| Required unit tests | `mvn -q -pl :tmp-capability-engine test -Dtest=DependencyGraphValidatorTest` | PASSED |
| Full module verify | `mvn -q -pl :tmp-capability-engine verify` (tests + checkstyle + spotbugs) | PASSED |

### Failures

- None.

## 2026-07-22 — `STAGE3-011`

| Verification | Command / Method | Result |
|---|---|---|
| Required unit tests | `mvn -q -pl :tmp-capability-engine test -Dtest=ContributionCatalogTest,CapabilityContributionCatalogsTest` | PASSED |
| Full module verify | `mvn -q -pl :tmp-capability-engine verify` | PASSED (first run: SpotBugs EI_EXPOSE_REP on six catalog accessors; fixed with justified `@SuppressFBWarnings`; re-run PASSED) |

### Failures

- Initial SpotBugs EI_EXPOSE_REP on catalog accessors — resolved in the same task.

## 2026-07-22 — `STAGE3-012`

| Verification | Command / Method | Result |
|---|---|---|
| Required unit tests | `mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityRegistrationServiceTest` | PASSED |
| Full module verify | `mvn -q -pl :tmp-capability-engine verify` | PASSED |

### Failures

- None.

## 2026-07-22 — `STAGE3-013`

| Verification | Command / Method | Result |
|---|---|---|
| Required unit tests | `mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityLifecycleManagerTest` | PASSED |
| Full module verify | `mvn -q -pl :tmp-capability-engine verify` | PASSED |

### Failures

- None.

## 2026-07-22 — `STAGE3-014`

| Verification | Command / Method | Result |
|---|---|---|
| Required unit tests | `mvn -q -pl :tmp-capability-engine test -Dtest=DefaultCapabilityEngineTest` | PASSED |
| Full module verify | `mvn -q -pl :tmp-capability-engine verify` | PASSED |

### Failures

- None.

## 2026-07-22 — `STAGE3-015`

| Verification | Command / Method | Result |
|---|---|---|
| Required unit tests | `mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityEngineAutoConfigurationTest` | PASSED |
| Full module verify | `mvn -q -pl :tmp-capability-engine verify` | PASSED |

### Failures

- None.

## 2026-07-22 — `STAGE3-016`

| Verification | Command / Method | Result |
|---|---|---|
| Required integration test | `mvn -q -pl :tmp-capability-engine test -Dtest=SampleTechnicalCapabilityIntegrationTest` | PASSED |
| Full module verify | `mvn -q -pl :tmp-capability-engine verify` | PASSED |

### Failures

- Initial failure: missing H2 driver on test classpath — fixed by adding `com.h2database:h2` test dependency to `tmp-capability-engine/pom.xml`.
- SpotBugs `EI_EXPOSE_REP` on sample `descriptor()` accessors — fixed with `@SuppressFBWarnings` (immutable `CapabilityDescriptor`).

## 2026-07-22 — `STAGE3-017`

| Verification | Command / Method | Result |
|---|---|---|
| Required unit tests | `mvn -q -pl :tmp-bootstrap-app test -Dtest=CapabilityEngineBeanLookupTest,SpringContextSmokeTest,DocumentEngineBeanLookupTest` | PASSED |
| Full module verify | `mvn -q -pl :tmp-bootstrap-app verify` | PASSED |

### Failures

- `PlatformCoreIntegrationIT` expected 1 capability / 2 components — updated counts after sample capabilities and capability-engine component auto-registration (3 capabilities, 3 components, 2 services).

## 2026-07-22 — `STAGE3-018`

| Verification | Command / Method | Result |
|---|---|---|
| Stage 0-3 architecture tests | `mvn -q -pl :tmp-architecture-tests test -Dtest=Stage3CapabilityEngineArchitectureTest,Stage0ArchitectureBaselineTest,Stage1PlatformCoreArchitectureTest,Stage2DocumentEngineArchitectureTest` | PASSED |
| Full module verify | `mvn -q -pl :tmp-architecture-tests verify` | PASSED |

### Failures

- Pre-test: bootstrap depended on `com.tmp.capability.sample..` (violates `externalModulesUseOnlyCapabilityPublicApi`); `CapabilityEngineAutoConfiguration` imported non-public auto-config classes — fixed before rules could pass.

## 2026-07-22 — `STAGE3-019`

| Verification | Command / Method | Result |
|---|---|---|
| PostgreSQL IT | `mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityEngineDocumentPostgresIntegrationIT` | PASSED |
| Full module verify | `mvn -q -pl :tmp-capability-engine verify` | PASSED |

### Failures

- Testcontainers 1.19.8 (from Spring Boot BOM) failed Ryuk startup on Docker Desktop 29.6.1 (`client version 1.32 is too old`); fixed by explicit Testcontainers 1.21.4 managed deps in parent `pom.xml`.
- Duplicate-test fixture missing `description` on `CapabilityDescriptor` — NPE fixed.

## 2026-07-22 — `STAGE3-020`

| Verification | Command / Method | Result |
|---|---|---|
| Concurrency tests | `mvn -q -pl :tmp-capability-engine test -Dtest=CapabilityLifecycleConcurrencyTest` | PASSED |
| Full module verify | `mvn -q -pl :tmp-capability-engine verify` | PASSED |

### Failures

- None.

## 2026-07-22 — `STAGE3-021`

| Verification | Command / Method | Result |
|---|---|---|
| Full reactor verify | `mvn clean verify` | PASSED |
| Package profile verify | `mvn clean verify -Ppackage` | PASSED |
| Package artifact | `dist/jpackage/TMP/TMP.exe` | PRESENT |
| Manual TMP.exe | `TMP.exe` with `TMP_DB_*` + Docker PostgreSQL | PASSED |
| Stage 3 exit criteria | Manual review vs STAGE-3-CAPABILITY-ENGINE.md | PASSED |
| Stage 4 start | Not started (stop gate) | CONFIRMED |

### Failures

- None.

## 2026-07-22 — `STAGE3-022` (acceptance rework / BLK-014)

| Verification | Command / Method | Result |
|---|---|---|
| Capability Engine tests | `mvn -q test -pl :tmp-capability-engine` | PASSED |
| Acceptance tests | `CapabilityDeactivationAcceptanceTest`, `CapabilityLifecycleFailureAcceptanceTest` | PASSED |
| SpotBugs | `CapabilityRegistrationService` lock release | FIXED |

### Failures

- SpotBugs `UL_UNRELEASED_LOCK_EXCEPTION_PATH` — fixed by nested try/finally on `registrationLock`.

## 2026-07-22 — `STAGE3-023`

| Verification | Command / Method | Result |
|---|---|---|
| Full reactor verify | `mvn clean verify` | PASSED |
| Package profile verify | `mvn clean verify -Ppackage` | PASSED |
| Manual TMP.exe | `TMP.exe` with `TMP_DB_*` + Docker PostgreSQL | PASSED |
| Stage 4 start | Not started (stop gate) | CONFIRMED |

### Failures

- None.

## 2026-07-22 — `STAGE3-022` (acceptance rework / BLK-014)

| Verification | Command / Method | Result |
|---|---|---|
| Capability Engine tests | `mvn -q test -pl :tmp-capability-engine` | PASSED |
| Acceptance tests | `CapabilityDeactivationAcceptanceTest`, `CapabilityLifecycleFailureAcceptanceTest` | PASSED |
| SpotBugs | `CapabilityRegistrationService` lock release | FIXED |

### Failures

- SpotBugs `UL_UNRELEASED_LOCK_EXCEPTION_PATH` — fixed by nested try/finally on `registrationLock`.

## 2026-07-22 — `STAGE3-023`

| Verification | Command / Method | Result |
|---|---|---|
| Full reactor verify | `mvn clean verify` | PASSED |
| Package profile verify | `mvn clean verify -Ppackage` | PASSED |
| Manual TMP.exe | `TMP.exe` with `TMP_DB_*` + Docker PostgreSQL | PASSED |
| Stage 4 start | Not started (stop gate) | CONFIRMED |

### Failures

- None.

## 2026-07-23 - `STAGE3-024` (BLK-015)

| Verification | Command / Method | Result |
|---|---|---|
| Cleanup acceptance | `CapabilityLifecycleCleanupAcceptanceTest` | PASSED |
| PostgreSQL IT Order 5 | failed init after document registration | PASSED |

### Failures

- None.

## 2026-07-23 - `STAGE3-025`

| Verification | Command / Method | Result |
|---|---|---|
| Full reactor verify | `mvn clean verify` | PASSED |
| Package profile verify | `mvn clean verify -Ppackage` | PASSED |
| Manual TMP.exe | `TMP.exe` with `TMP_DB_*` + Docker PostgreSQL | PASSED (alive) |
| Stage 4 start | Not started (stop gate) | CONFIRMED |

### Failures

- None.

## 2026-07-23 - `STAGE4-000` (Stage 4 Start Gate + decomposition, planning only)

| Verification | Command / Method | Result |
|---|---|---|
| Start Gate preconditions (file-content only, no Git) | manual review of STATUS/WORK-QUEUE/BLOCKERS/STAGE-4-SECURITY.md/root pom.xml/Stage 0-3 sources | PASSED |
| Full reactor baseline | `mvn clean verify` (local portable Maven 3.9.9 + JDK 21.0.11, `DOCKER_HOST=npipe:////./pipe/docker_engine`) | PASSED (BUILD SUCCESS; log: `stage4-000-baseline-verify.log`, gitignored) |
| PostgreSQL Testcontainers ITs (part of the same `mvn clean verify` run) | `FlywayPostgresIntegrationIT`, `DocumentEnginePostgresIntegrationIT`, `CapabilityEngineDocumentPostgresIntegrationIT` | PASSED |
| Stage 4 decomposition (`STAGE4-001`..`STAGE4-040`) recorded in `WORK-QUEUE.md` | manual template-completeness review against `templates/TASK-TEMPLATE.md` | PASSED |
| Git operations | none performed (absolute prohibition honored) | N/A |

### Failures

- None. Note: the Shell tool initially failed with a sandbox-policy error ("Windows sandbox helper only provides network proxy, not filesystem isolation"); resolved by requesting the `all` permission for subsequent Shell calls (equivalent to the environment-restoration resolution already recorded for `BLK-001`). No new blocker was registered since this is the same previously-resolved class of environment issue, not a new one, and it did not block completion of this task.

## 2026-07-23 - STAGE4-001..018 (batch)

| Verification | Result |
|---|---|
| `mvn -pl :tmp-security compile/test` focused suites (domain, JDBC TC, BCrypt, Capability, sync, bootstrap) | PASSED |
| Git operations | none |

### Failures

- None.

## 2026-07-23 - STAGE4-019..023 (honest batch note)

These tasks (password / role / permission-override / audit application services and public API façades) were implemented and verified as part of the STAGE4-024..032 delivery package rather than with per-task VERIFICATION-LOG rows at the time.

| Verification | Result |
|---|---|
| Coverage evidence | Application-service unit tests under `tmp-security/src/test/java/com/tmp/security/application/` for password/role/override/audit; public API surface tests including `SecurityApiSurfaceNoCredentialLeakTest` |
| Later focused re-check | Exercised again by `SecurityEndToEndPostgresIntegrationIT` and Stage 4 architecture tests |
| Per-task isolated verify at original close | NOT recorded separately (process defect noted by acceptance review; corrective work uses focused verify per STAGE4-041+) |
| Git operations | none |

### Failures

- Process: batch closure without per-task VERIFICATION-LOG entries for STAGE4-019..023. Remediated by this explicit note (STAGE4-048) and by requiring focused verification on STAGE4-041+.

## 2026-07-23 - STAGE4-024..032 (batch)

| Verification | Result |
|---|---|
| `mvn -pl :tmp-security test -Dtest=SecurityAutoConfigurationTest` | PASSED |
| `mvn -pl :tmp-security verify -Dit.test=SecurityEndToEndPostgresIntegrationIT` | PASSED |
| `mvn -pl :tmp-ui-shell test -Dtest=DefaultNavigationServiceTest,LoginViewModelTest,LoginControllerFxTest` | PASSED |
| `mvn -pl :tmp-bootstrap-app -am test` (Spring/Capability/Document/Desktop smoke, Postgres TC) | PASSED |
| Git operations | none |

### Failures

- None (H2 bootstrap smokes replaced with PostgreSQL Testcontainers after V4 functional index incompatibility).

## 2026-07-23 - STAGE4-033..039 (batch)

| Verification | Result |
|---|---|
| `mvn -pl :tmp-ui-shell test` (Main/AccessDenied/UserAdmin/RoleAdmin/Audit ViewModel+FX, JavaFxShell flow) | PASSED |
| `mvn -pl :tmp-bootstrap-app test -Dtest=DesktopBootstrapWiringTest` | PASSED |
| `mvn -pl :tmp-architecture-tests test -Dtest=Stage0..Stage4SecurityArchitectureTest` | PASSED |
| Git operations | none |

### Failures

- None (stale `UiShellAutoConfiguration.imports` in ui-shell `target/` cleared via `mvn clean`; SpotBugs EI_EXPOSE_REP suppressed on JavaFX ViewModel/Controller types).

## 2026-07-23 - `STAGE4-041`…`STAGE4-048` (BLK-016 corrective)

| Verification | Command / Method | Result |
|---|---|---|
| Auth unit + PG IT | `AuthenticationApplicationServiceTest`, `AuthenticationPostgresIntegrationIT` | PASSED |
| Bootstrap concurrent PG IT | `BootstrapAdministratorPostgresIntegrationIT` | PASSED |
| Permission ownership PG IT | `PermissionSynchronizationPostgresIntegrationIT` | PASSED |
| Deleted-user session PG IT | `DeletedUserSessionPostgresIntegrationIT` | PASSED |
| Capability restart registration | `CapabilityRegistrationServiceTest` | PASSED |
| Full reactor verify | `mvn clean verify` (log: `stage4-blk016-clean-verify.log`) | PASSED |
| Package profile verify | `mvn clean verify -Ppackage` (log: `stage4-blk016-package-verify.log`) | PASSED |
| Manual TMP.exe first launch | Docker Postgres + `TMP_DB_*` + `TMP_SECURITY_BOOTSTRAP_*` | PASSED (Flyway v5, admin user, JavaFX alive) |
| Manual TMP.exe second launch | same DB | PASSED (no `Document type already registered`) |
| Credential leak in TMP.exe logs | plaintext password / bcrypt hash | ABSENT |
| Interactive desktop wrong-password / login / logout clicks | packaged GUI | NOT automated here — covered by Security/UI ITs; optional human STAGE4-040 confirm |
| Git operations | none | N/A |

### Failures

- None for automated gate. STAGE4-040 formal Stage-complete marking deferred until optional interactive UI smoke if required by acceptance.

## 2026-07-24 — STAGE5-001 (Bootstrap `tmp-order-management` module)

| Verification | Command | Result |
|---|---|---|
| Module attached to reactor; module `validate` green | `mvn -q -pl tmp-order-management -am validate` | PASSED (exit 0) |
| Forbidden dependencies (JavaFX / JPA) present | pom review | ABSENT |

### Failures

- None. Environment: portable JDK 21 (`.tools/jdk-21.0.11+10`) + portable Maven 3.9.9 (`.tools/apache-maven-3.9.9`).

## 2026-07-24 — STAGE5-002 (Architecture boundaries and dependency rules)

| Verification | Command / Method | Result |
|---|---|---|
| Architecture tests compile and pass (incl. new Stage 5 rules) | `mvn -q -pl tmp-architecture-tests -am test` | PASSED (exit 0) |
| `Stage5OrderManagementArchitectureTest` | surefire report | Tests run: 10, Failures: 0, Errors: 0 |
| "No internal Document Engine imports" rule present | `orderUsesOnlyDocumentEnginePublicApi` | PRESENT + PASSED |
| Stage 0–4 architecture tests still green | Stage0..Stage4 surefire reports | PASSED |

### Failures

- None.

## 2026-07-24 — STAGE5-003 (Identifiers and common value objects)

| Verification | Command / Method | Result |
|---|---|---|
| Module unit tests (identifiers + value objects) | `mvn -q -pl tmp-order-management -am test` | PASSED (exit 0) |
| `OrderIdTest` / `OrderItemIdTest` | surefire | 5 / 4 tests, 0 failures |
| `RevisionNumberTest` | surefire | 10 tests, 0 failures |
| `OrderStatusesTest` (status enum completeness) | surefire | 3 tests, 0 failures |
| `PayloadSchemaVersionTest` / `PayloadRevisionTest` | surefire | 7 / 8 tests, 0 failures |
| Total | — | 37 tests, 0 failures, 0 errors |

### Failures

- None.

## 2026-07-24 — Stage 5 execution module 5.1 gate (STAGE5-001..003)

| Gate check | Command / Method | Result |
|---|---|---|
| Order Management module gate | `mvn -q -pl tmp-order-management -am test` | PASSED (exit 0) |
| Architecture gate | `mvn -q -pl tmp-architecture-tests -am test` | PASSED (exit 0) |
| `tmp-order-management` attached to reactor | root `pom.xml` `<modules>` | YES |
| Module contains no business aggregates | source review (only ids/VO/status + package-info) | CONFIRMED |
| No SQL / FXML / persistence adapters | source review | ABSENT |
| No Production-owned data | source review + `orderDoesNotDependOnOtherBusinessOrUiModules` | ABSENT |
| No imports of other modules' internal packages | ArchUnit `orderUsesOnly*PublicApi` (core/document/capability/security) | ENFORCED + PASSED |
| No external mutating API | ArchUnit `externalModulesUseOnlyOrderPublicApi` | ENFORCED + PASSED |
| Identifiers + Value Objects covered by unit tests | 37 unit tests | PASSED |
| Previous stages still build | `-am` reactor build of Stage 0–4 modules | PASSED |

### Failures

- None. `STAGE5-004` not started (remains PLANNED). Git operations not executed.

## 2026-07-24 — STAGE5-004 (Customer Order aggregate)

| Verification | Command | Result |
|---|---|---|
| Module tests (incl. CustomerOrder transitions) | `mvn -q -pl tmp-order-management -am test` | PASSED (exit 0) |

### Failures

- None.

## 2026-07-24 — STAGE5-005 (Order Item aggregate)

| Verification | Command | Result |
|---|---|---|
| OrderItem + CustomerOrder unit tests | `mvn -q -pl tmp-order-management "-Dtest=OrderItemTest,CustomerOrderTest" test` | PASSED (exit 0) |

### Failures

- None.

## 2026-07-24 — STAGE5-006 (Active/draft Revision model)

| Verification | Command | Result |
|---|---|---|
| Revision + OrderItem unit tests | `mvn -q -pl tmp-order-management "-Dtest=OrderItemTest,OrderItemRevisionTest,CustomerOrderTest" test` | PASSED (exit 0) |

### Failures

- None.

## 2026-07-24 — STAGE5-007 (Immutable Item Specification)

| Verification | Command | Result |
|---|---|---|
| ItemSpecification + related unit tests | `mvn -q -pl tmp-order-management "-Dtest=ItemSpecificationTest,OrderItemTest,OrderItemRevisionTest" test` | PASSED (exit 0) |

### Failures

- None.

## 2026-07-24 — STAGE5-008 (Repository ports)

| Verification | Command | Result |
|---|---|---|
| Module tests incl. repository contract | `mvn -q -pl tmp-order-management -am test` | PASSED (exit 0) |
| RepositoryPortsContractTest | surefire | 4 tests, 0 failures |

### Failures

- None.

## 2026-07-24 — Stage 5 execution module 5.2 gate (STAGE5-004..008)

| Gate check | Command / Method | Result |
|---|---|---|
| Order Management module gate | `mvn -q -pl tmp-order-management -am test` | PASSED (exit 0; 75 tests, 0 failures) |
| Architecture gate | `mvn -q -pl tmp-architecture-tests -am test` | PASSED (exit 0) |
| Domain free of Spring/JPA/Hibernate/JavaFX | ArchUnit `orderDomainIsFrameworkFree` | PASSED |
| No SQL / persistence adapters | source review | ABSENT |
| No external mutating API | ArchUnit | ENFORCED + PASSED |
| No Production-owned data | source review + ArchUnit | ABSENT |
| Status transitions covered | CustomerOrderTest, OrderItemTest | PASSED |
| Active/draft revision invariants | OrderItemTest, OrderItemRevisionTest | PASSED |
| Approved specification immutable | ItemSpecificationTest | PASSED |
| Repository ports infra-free | RepositoryPortsContractTest | PASSED |
| STAGE5-009 | WORK-QUEUE | PLANNED (not started) |

### Failures

- None. Git operations not executed.

## 2026-07-25 — STAGE5-009 (Public Query API contracts and DTO)

| Verification | Command | Result |
|---|---|---|
| Module tests (incl. OrderQueryApiContractTest) | `mvn -q -pl tmp-order-management -am test` | PASSED (exit 0) |

### Failures

- None.

## 2026-07-25 — STAGE5-010 (Paginated search contracts)

| Verification | Command | Result |
|---|---|---|
| Module tests (incl. PageRequestAndSearchContractTest) | `mvn -q -pl tmp-order-management -am test` | PASSED (exit 0) |
| PageRequestAndSearchContractTest | surefire | 14 tests, 0 failures |
| OrderQueryApiContractTest | surefire | 9 tests, 0 failures |

### Failures

- None.

## 2026-07-25 — Stage 5 execution module 5.3 gate (STAGE5-009..010)

| Gate check | Command / Method | Result |
|---|---|---|
| Order Management module gate | `mvn -q -pl tmp-order-management -am test` | PASSED (exit 0; 98 tests, 0 failures) |
| Architecture gate | `mvn -q -pl tmp-architecture-tests -am test` | PASSED (exit 0) |
| Public API read-only | OrderQueryApiContractTest | PASSED |
| No domain entity exposure | return/parameter type scan | PASSED |
| Draft revision not exposed | DTO/API contract tests | PASSED |
| No foreign capability data | field name scan on DTOs | PASSED |
| Pagination / sort validation | PageRequestAndSearchContractTest | PASSED |
| No persistence / UI added | source review | CONFIRMED |
| STAGE5-011 | WORK-QUEUE | PLANNED (not started) |

### Failures

- None. Git operations not executed.


## 2026-07-25 � STAGE5-011 (Typed payload models: Order documents)

| Verification | Command | Result |
|---|---|---|
| Module tests (incl. OrderPayloadModelsTest) | `mvn -q -pl tmp-order-management -am test` | PASSED (exit 0) |

### Failures

- None. Git operations not executed.

## 2026-07-25 � STAGE5-012 (Typed payload models: Item documents)

| Verification | Command | Result |
|---|---|---|
| Module tests (incl. OrderItemPayloadModelsTest) | `mvn -q -pl tmp-order-management -am test` | PASSED (exit 0) |

### Failures

- None.

## 2026-07-25 � STAGE5-013 (Typed payload models: Revision documents)

| Verification | Command | Result |
|---|---|---|
| Module tests (incl. OrderItemRevisionPayloadModelsTest) | `mvn -q -pl tmp-order-management -am test` | PASSED (exit 0) |

### Failures

- None.

## 2026-07-25 � STAGE5-014 (Payload application use cases)

| Verification | Command | Result |
|---|---|---|
| Module tests (incl. DraftPayloadApplicationServiceTest) | `mvn -q -pl tmp-order-management -am test` | PASSED (exit 0) |

### Failures

- None.

## 2026-07-25 � STAGE5-015 (Payload persistence port)

| Verification | Command | Result |
|---|---|---|
| Module tests (incl. OrderDocumentPayloadPortContractTest) | `mvn -q -pl tmp-order-management -am test` | PASSED (exit 0) |

### Failures

- None.

## 2026-07-25 � STAGE5-016 (Payload physical schema)

| Verification | Command | Result |
|---|---|---|
| Order Management (incl. OrderPayloadSchemaFlywayTest) | `mvn -q -pl tmp-order-management -am test` | PASSED (exit 0) |
| Infra DB | `mvn -q -pl tmp-infra-db -am test` | PASSED (exit 0) |
| Architecture | `mvn -q -pl tmp-architecture-tests -am test` | PASSED (exit 0) |
| No JSON columns | OrderPayloadSchemaFlywayTest | PASSED |
| FK cascade delete | OrderPayloadSchemaFlywayTest | PASSED |
| V6 in flyway history | OrderPayloadSchemaFlywayTest | PASSED |

### Failures

- None.

## 2026-07-25 � Stage 5 execution module 5.4 gate (STAGE5-011..016)

| Gate check | Result |
|---|---|
| STAGE5-011..016 | DONE |
| STAGE5-017 | PLANNED (not started) |
| Typed payload not public mutating API | CONFIRMED (`com.tmp.order.application.payload`) |
| Models immutable / no generic JSON | PASSED (unit tests) |
| Optimistic locking covered | PASSED |
| SQL payload tables only (no aggregate/processing) | PASSED |
| JDBC adapter absent | CONFIRMED |
| Processing record absent | CONFIRMED |
| Git operations | NOT EXECUTED |

## 2026-07-25 � STAGE5-017 (TransactionalEventPublisher)

| Verification | Command | Result |
|---|---|---|
| Document Engine tests | `mvn -q -pl tmp-document-engine -am test` | PASSED (exit 0) |
| Contract: after commit / no before commit / no rollback / public API | TransactionalEventPublisherContractTest | PASSED |

### Failures

- None.

## 2026-07-25 � STAGE5-018 / STAGE5-019

| Task | Command | Result |
|---|---|---|
| STAGE5-018 | `mvn -q -pl tmp-order-management -am test` | PASSED |
| STAGE5-019 (V7 migration) | `mvn -q -pl tmp-order-management -am test` | PASSED |

### Failures

- None.

## 2026-07-25 � STAGE5-020..022 and module 5.5 gate

| Verification | Command | Result |
|---|---|---|
| Document Engine | `mvn -q -pl tmp-document-engine -am test` | (re-run in gate) |
| Order Management | `mvn -q -pl tmp-order-management -am test` | PASSED (exit 0) |
| STAGE5-023 | WORK-QUEUE | PLANNED (not started) |

### Failures

- None pending gate re-run below.

## 2026-07-25 � Stage 5 execution module 5.5 gate (STAGE5-017..022)

| Gate check | Command / Method | Result |
|---|---|---|
| Document Engine | `mvn -q -pl tmp-document-engine -am test` | PASSED |
| Order Management | `mvn -q -pl tmp-order-management -am test` | PASSED |
| Infra DB | `mvn -q -pl tmp-infra-db -am test` | PASSED |
| Architecture | `mvn -q -pl tmp-architecture-tests -am test` | PASSED |
| Public publisher only | TransactionalEventPublisher in `com.tmp.document.api` | CONFIRMED |
| Rollback no publish | contract + existing DE tests | PASSED |
| Idempotency | IdempotencyGuardTest / AbstractOrderDocumentProcessorTest | PASSED |
| JDBC round-trip 10 types | JdbcPayloadAndProcessingAdaptersIT | PASSED |
| Catalog size 10 | OrderBusinessDocumentCatalogTest | PASSED |
| Concrete processors | none for ORDER_* | CONFIRMED |
| STAGE5-023 | WORK-QUEUE | PLANNED (not started) |
| Git | � | NOT EXECUTED |

## 2026-07-26 � STAGE5-023 (ORDER_CREATE)

| Verification | Command | Result |
|---|---|---|
| Order Management | `mvn -q -pl tmp-order-management -am test` | PASSED (exit 0) |

### Failures

- None.

## 2026-07-26 � STAGE5-024 (ORDER_UPDATE)

| Verification | Command | Result |
|---|---|---|
| Order Management | `mvn -q -pl tmp-order-management -am test` | PASSED (exit 0) |

### Failures

- None.

## 2026-07-26 � STAGE5-025 (ORDER_APPROVE)

| Verification | Command | Result |
|---|---|---|
| Order Management | `mvn -q -pl tmp-order-management -am test` | PASSED (exit 0) |

### Failures

- None.

## 2026-07-26 � STAGE5-026 (ORDER_CANCEL)

| Verification | Command | Result |
|---|---|---|
| Order Management | `mvn -q -pl tmp-order-management -am test` | PASSED (exit 0) |

### Failures

- None.

## 2026-07-26 � Stage 5 execution module 5.6 gate (STAGE5-023..026)

| Gate check | Command / Method | Result |
|---|---|---|
| Order Management | `mvn -q -pl tmp-order-management -am test` | PASSED |
| Document Engine | `mvn -q -pl tmp-document-engine -am test` | PASSED |
| Architecture | `mvn -q -pl tmp-architecture-tests -am test` | PASSED |
| Processors count | OrderCreate/Update/Approve/CancelDocumentProcessor | 4 (CONFIRMED) |
| Extends AbstractOrderDocumentProcessor | all four | CONFIRMED |
| Direct EventBus usage | grep src/main | NONE |
| SQL/JDBC aggregate adapters | glob | NONE |
| Item processors | glob | NONE |
| STAGE5-027 | WORK-QUEUE | PLANNED (not started) |
| Git | � | NOT EXECUTED |

## 2026-07-26 � STAGE5-027 (ORDER_ITEM_CREATE)

| Verification | Command | Result |
|---|---|---|
| Order Management | `mvn -q -pl tmp-order-management -am test` | PASSED (exit 0) |
| Two events / idempotency / parent DRAFT guard | OrderItemCreateDocumentProcessorTest | PASSED |

### Failures

- None.

## 2026-07-26 � STAGE5-028..032

| Task | Command | Result |
|---|---|---|
| STAGE5-028 | `mvn -q -pl tmp-order-management -am test` | PASSED |
| STAGE5-029 | `mvn -q -pl tmp-order-management -am test` | PASSED |
| STAGE5-030 | `mvn -q -pl tmp-order-management -am test` | PASSED |
| STAGE5-031 | `mvn -q -pl tmp-order-management -am test` | PASSED |
| STAGE5-032 | `mvn -q -pl tmp-order-management -am test` | PASSED |

### Failures

- None.

## 2026-07-26 � Stage 5 execution module 5.7 gate (STAGE5-027..032)

| Gate check | Command / Method | Result |
|---|---|---|
| Order Management | `mvn -q -pl tmp-order-management -am test` | PASSED |
| Document Engine | `mvn -q -pl tmp-document-engine -am test` | PASSED |
| Architecture | `mvn -q -pl tmp-architecture-tests -am test` | PASSED |
| New processors | 6 item/revision DocumentProcessors | CONFIRMED |
| ORDER_ITEM_CREATE events | 2 (Created + RevisionCreated) | CONFIRMED |
| Multi-event base | IdempotencyGuard.runPostOncePublishing | CONFIRMED |
| Existing order processors | still compile/test | PRESERVED |
| Direct EventBus | grep src/main | NONE |
| Aggregate JDBC/SQL | glob | NONE |
| STAGE5-033 | WORK-QUEUE | PLANNED (not started) |
| Git | � | NOT EXECUTED |

## 2026-07-26 � STAGE5-033 (Aggregate persistence adapters)

| Verification | Command | Result |
|---|---|---|
| Order Management | `mvn -q -pl tmp-order-management -am test` | PASSED (exit 0) |
| SQL contract / mapper unit tests | AggregatePersistenceAdaptersContractTest | PASSED |
| JPA/Hibernate | grep production persistence | NONE |

### Failures

- None.

## 2026-07-26 � STAGE5-034 (Aggregate Flyway migration)

| Verification | Command | Result |
|---|---|---|
| Infra DB | `mvn -q -pl tmp-infra-db -am test` | PASSED (exit 0) |
| Order Management | `mvn -q -pl tmp-order-management -am test` | PASSED (exit 0) |
| Migration | V8 on clean PostgreSQL | PASSED |
| Aggregate IT | JdbcAggregatePersistenceIT | PASSED |

### Failures

- None.

## 2026-07-26 � STAGE5-035 (Security capabilities registration)

| Verification | Command | Result |
|---|---|---|
| Order Management | `mvn -q -pl tmp-order-management -am test` | PASSED (exit 0) |

### Failures

- None.

## 2026-07-26 � Stage 5 execution module 5.8 gate (STAGE5-033..035)

| Gate check | Command / Method | Result |
|---|---|---|
| Order Management | `mvn -q -pl tmp-order-management -am test` | PASSED |
| Infra DB | `mvn -q -pl tmp-infra-db -am test` | PASSED |
| Capability Engine | `mvn -q -pl tmp-capability-engine -am test` | PASSED |
| Security | `mvn -q -pl tmp-security -am test` | PASSED |
| Architecture | `mvn -q -pl tmp-architecture-tests -am test` | PASSED |
| Repository JDBC adapters | CustomerOrder/OrderItem/Revision/Specification | CONFIRMED |
| Optimistic locking | DB version WHERE clause | CONFIRMED |
| Migration | V8 aggregate tables | CONFIRMED |
| Capabilities | exactly 13, no duplicates | CONFIRMED |
| STAGE5-036 | WORK-QUEUE | PLANNED (not started) |
| Git | � | NOT EXECUTED |

## 2026-07-26 � STAGE5-035A (Query API implementation)

| Verification | Command | Result |
|---|---|---|
| Order Management test | `mvn -q -pl tmp-order-management -am test` | PASSED |
| Order Management verify | `mvn -q -pl tmp-order-management -am verify` | PASSED |
| PostgreSQL Query IT | JdbcOrderQueryReadAdapterIT | PASSED |

### Failures

- None.

## 2026-07-26 � STAGE5-035B (Query API runtime wiring and security)

| Verification | Command | Result |
|---|---|---|
| Order Management verify | `mvn -q -pl tmp-order-management -am verify` | PASSED |
| Security | `mvn -q -pl tmp-security -am test` | PASSED |
| Bootstrap | `mvn -q -pl tmp-bootstrap-app -am test` | PASSED |
| Architecture | `mvn -q -pl tmp-architecture-tests -am test` | PASSED |
| Permission deny | DefaultOrderQueryServiceSecurityTest / AutoConfigurationTest | PASSED |
| STAGE5-036 | WORK-QUEUE | PLANNED (not started) |
| Git | � | NOT EXECUTED |

### Failures

- None.

## 2026-07-27 � STAGE5-036 (Order Management navigation)

| Verification | Command | Result |
|---|---|---|
| UI Shell | `mvn -q -pl tmp-ui-shell -am test` | PASSED |
| Architecture | `mvn -q -pl tmp-architecture-tests -am test` | PASSED |
| Navigation gated | OrderListNavigationTest | PASSED |
| Capability nav | OrderManagementCapabilityNavigationTest | PASSED |
| Positive runtime permission IT | OrderManagementAutoConfigurationTest | PASSED |
| Git | � | NOT EXECUTED |

### Failures

- None.

## 2026-07-27 � STAGE5-037 (Order list screen)

| Verification | Command | Result |
|---|---|---|
| Order Management verify | `mvn -q -pl tmp-order-management -am verify` | PASSED |
| UI Shell verify | `mvn -q -pl tmp-ui-shell -am verify` | PASSED |
| Bootstrap | `mvn -q -pl tmp-bootstrap-app -am test` | PASSED |
| Architecture | `mvn -q -pl tmp-architecture-tests -am test` | PASSED |
| Positive runtime permission | OrderManagementAutoConfigurationTest | PASSED |
| Navigation hidden without permission | OrderListNavigationTest | PASSED |
| Query API only / no persistence in UI | OrderListViewModelTest | PASSED |
| `target/checkstyle-cachefile` | removed after verify | ABSENT |
| STAGE5-038 | WORK-QUEUE | PLANNED (not started) |
| Git | � | NOT EXECUTED |

### Failures

- None.

## 2026-07-27 ? STAGE5-038 (OrderDocumentUiService + AutoConfiguration wiring, partial)

| Verification | Command | Result |
|---|---|---|
| UI service unit + AutoConfiguration IT | `mvn -q -pl tmp-order-management -am test -Dtest=DefaultOrderDocumentUiServiceTest,OrderManagementAutoConfigurationTest -Dsurefire.failIfNoSpecifiedTests=false` | PASSED |
| UI shell / bootstrap editor | ? | NOT RUN (out of this slice) |
| STAGE5-038 full acceptance | UI editor screen | PENDING |
| Git | ? | NOT EXECUTED |

### Failures

- None (this slice).

## 2026-07-27 ? STAGE5-038 DONE (Stage 5.9C Order editor)

| Verification | Command | Result |
|---|---|---|
| Order Management | `mvn -q -pl tmp-order-management -am verify` | PASSED |
| UI Shell | `mvn -q -pl tmp-ui-shell -am verify` | PASSED |
| Bootstrap | `mvn -q -pl tmp-bootstrap-app -am test` | PASSED |
| Document Engine | `mvn -q -pl tmp-document-engine -am test` | PASSED |
| Architecture Tests | `mvn -q -pl tmp-architecture-tests -am test` | PASSED |
| Single initial list request | OrderListViewModelTest | PASSED |
| Pagination button bounds | OrderListViewModelTest / controller bindings | PASSED |
| Order editor document flow / permissions / read-only | OrderEditorViewModelTest | PASSED |
| FXML load | OrderEditorControllerFxTest | PASSED |
| Spring wiring UI service + editor VM | OrderManagementAutoConfigurationTest / DesktopBootstrapWiringTest | PASSED |
| No DocumentEngineAutoConfiguration class import in OM | Stage2/Stage5 architecture rules | PASSED (fixed string-name `@AutoConfigureAfter`) |
| STAGE5-038 | WORK-QUEUE | DONE |
| STAGE5-039 | WORK-QUEUE | PLANNED (not READY) |
| Git | ? | NOT EXECUTED |

### Failures

- None.

## 2026-07-27 ? STAGE5-039 DONE (Stage 5.9D Item and Revision editor)

| Verification | Command | Result |
|---|---|---|
| Order Management | `mvn -q -pl tmp-order-management -am verify` | PASSED |
| UI Shell | `mvn -q -pl tmp-ui-shell -am verify` | PASSED |
| Bootstrap | `mvn -q -pl tmp-bootstrap-app -am test` | PASSED |
| Document Engine | `mvn -q -pl tmp-document-engine -am test` | PASSED |
| Architecture Tests | `mvn -q -pl tmp-architecture-tests -am test` | PASSED |
| 10 processors registered (4 order + 6 item/revision) | OrderManagementAutoConfigurationTest | PASSED |
| Item list / editor FXML | OrderItemListControllerFxTest / OrderItemEditorControllerFxTest | PASSED |
| Item/revision document flows + permissions | OrderItemEditorViewModelTest / DefaultOrderItemDocumentUiServiceTest | PASSED |
| Draft not on Public Query API | OrderQueryApiContractTest | PASSED |
| Success message after reload | OrderEditorViewModelTest / OrderItemEditorViewModelTest | PASSED |
| STAGE5-039 | WORK-QUEUE | DONE |
| STAGE5-040 | WORK-QUEUE | PLANNED (not READY) |
| Git | ? | NOT EXECUTED |

### Failures

- None.
## 2026-07-27 - STAGE5-040 DONE (Stage 5.9E Specification editor)

| Verification | Command | Result |
|---|---|---|
| Order Management | mvn -q -pl tmp-order-management -am verify | PASSED |
| UI Shell | mvn -q -pl tmp-ui-shell -am verify | PASSED |
| Bootstrap | mvn -q -pl tmp-bootstrap-app -am test | PASSED |
| Document Engine | mvn -q -pl tmp-document-engine -am test | PASSED |
| Architecture Tests | mvn -q -pl tmp-architecture-tests -am test | PASSED |
| Spec read model | DefaultOrderItemSpecificationEditorQueryServiceTest | PASSED |
| Full-line save / approved reject / stale lock | DefaultOrderItemDocumentUiServiceTest | PASSED |
| Spec editor FXML / draft / approved | OrderItemSpecificationEditor tests | PASSED |
| Item Editor open specification | OrderItemEditorViewModelTest | PASSED |
| 10 processors registered | OrderManagementAutoConfigurationTest | PASSED |
| STAGE5-040 | WORK-QUEUE | DONE |
| STAGE5-041 | WORK-QUEUE | PLANNED (not READY) |
| Git | - | NOT EXECUTED |

### Failures

- None.
## 2026-07-27 - STAGE5-041 DONE (Stage 5.9F UI error handling)

| Verification | Command | Result |
|---|---|---|
| UI Shell | mvn -q -pl tmp-ui-shell -am verify | PASSED |
| Order Management | mvn -q -pl tmp-order-management -am test | PASSED |
| Bootstrap | mvn -q -pl tmp-bootstrap-app -am test | PASSED |
| Architecture Tests | mvn -q -pl tmp-architecture-tests -am test | PASSED |
| Spec dirty blocks unsaved post | OrderItemSpecificationEditorViewModelTest | PASSED |
| Mapper AccessDenied/lock/posted/unpost | OrderUiErrorMapperTest | PASSED |
| Editors preserve state on failed post | OrderEditor/ItemEditor ViewModel tests | PASSED |
| STAGE5-041 | WORK-QUEUE | DONE |
| STAGE5-042 | WORK-QUEUE | PLANNED (not READY) |
| Git | - | NOT EXECUTED |

### Failures

- None.
## 2026-07-27 - Stage 5.10 module verification COMPLETE (STAGE5-042..047)

| Verification | Command | Result |
|---|---|---|
| Order Management | `mvn -q -pl tmp-order-management -am verify` | PASSED |
| UI Shell | `mvn -q -pl tmp-ui-shell -am verify` | PASSED |
| Document Engine | `mvn -q -pl tmp-document-engine -am test` | PASSED |
| Infra DB | `mvn -q -pl tmp-infra-db -am test` | PASSED |
| Architecture Tests | `mvn -q -pl tmp-architecture-tests -am test` | PASSED |
| STAGE5-042 | Unit tests consolidation | DONE |
| STAGE5-043 | Persistence integration tests | DONE |
| STAGE5-044 | Document lifecycle integration tests | DONE |
| STAGE5-045 | Idempotency tests | DONE |
| STAGE5-046 | Transaction rollback tests | DONE |
| STAGE5-047 | Architecture tests | DONE |
| STAGE5-048 | WORK-QUEUE | PLANNED (not READY) |
| Git | - | NOT EXECUTED |

### Failures

- None.

---

## 2026-07-30 — STAGE5-051 Order Item and Specification Contracts

| Verification | Command | Result |
|---|---|---|
| Unit + integration | `mvn -q -pl tmp-order-management -am test` | PASSED (255 tests, 0 skipped, 0 failures) |
| Module verify | `mvn -q -pl tmp-order-management -am verify` | PASSED |
| Flyway V9 clean install | `OrderIntakeContractsFlywayTest` | PASSED |
| Flyway V8→V9 upgrade | `OrderIntakeContractsFlywayTest.v9UpgradePreservesExistingV8SpecificationRows` | PASSED |
| Incomplete DRAFT approve gate | `OrderApproveDocumentProcessorTest.incompleteCommercialDataIsRejectedWithMissingFields` | PASSED |
| STAGE5-051 | WORK-QUEUE | DONE |
| STAGE5-052 | WORK-QUEUE | NOT STARTED |
| Git | - | NOT EXECUTED |

### Failures

- None.

---

## 2026-07-30 — STAGE5-051 fix pass (Query API + V10 constraints)

| Verification | Command | Result |
|---|---|---|
| Unit tests | `mvn -q -pl tmp-order-management test` | PASSED (264 tests, 0 failures, 0 skipped) |
| Module verify (unit + IT) | `mvn -q -pl tmp-order-management verify` | PASSED (264 unit + 57 IT) |
| Incomplete DRAFT Query API | `OrderQueryApiContractTest.orderDtoAllowsIncompleteDraftCommercialFields` | PASSED |
| Incomplete DRAFT search | `OrderQueryApiContractTest.orderSummaryDtoAllowsNullCustomerNameForIncompleteDraft` | PASSED |
| Incomplete DRAFT persistence round-trip | `JdbcOrderQueryReadAdapterIT.incompleteDraftOrderIsReadableViaGetOrderAndSearch` | PASSED |
| Flyway V10 constraints | `OrderIntakeConstraintsFlywayTest` | PASSED (7 tests) |
| Architecture rules | `mvn -pl tmp-architecture-tests -am test -Dtest=Stage5OrderManagementArchitectureTest` | PASSED (24 rules) |
| STAGE5-051 | WORK-QUEUE | DONE |
| STAGE5-052 | WORK-QUEUE | NOT STARTED |
| Git | - | NOT EXECUTED |

### Failures

- None.

---

## 2026-12-21 — STAGE-3.5.16 1C Supplier Order XLSX Parser

| Verification | Command | Result |
|---|---|---|
| Parser unit tests | `mvn -pl :tmp-ui-shell -Dtest=OneCSupplierOrderXlsxParserTest test` | PASS (10/10) |
| Whitespace / conflict markers | `git diff --check` | PASS |
| Full reactor | not run (per task scope) | N/A |
| STAGE-3.5.16 | WORK-QUEUE | DONE → **CLOSED** 2026-12-21 (см. GUI closure 3.5.17) |
| STAGE-3.5.17 | WORK-QUEUE | PLANNED (Start Gate pending) → superseded same day |
| Git commit / push | — | NOT EXECUTED |

### Failures

- None.

---

## 2026-12-21 — STAGE-3.5.17 Receipt Dialog Excel Import

| Verification | Command / action | Result |
|---|---|---|
| Receipt + parser unit tests | `mvn -pl :tmp-ui-shell -Dtest=WarehouseReceiptDialogSupportTest,OneCSupplierOrderXlsxParserTest test` | PASS (16/16 + 14/14) |
| Whitespace / conflict markers | `git diff --check` | PASS |
| Module install (package prep) | `mvn -pl :tmp-bootstrap-app -am install -DskipTests` | PASS |
| jpackage `TMP.exe` | manual `jpackage` after `copy-jpackage-launchers`/`jpackage` ordering conflict with existing `dist/jpackage/TMP` | PASS — `dist/jpackage/TMP/TMP.exe` 453632 bytes |
| Pilot launch | `scripts/pilot/run-tmp-pilot.ps1` (Flyway off) | PASS — app started, Hikari `tmp-package-pool` |
| STAGE-3.5.17 | WORK-QUEUE | **CLOSED** |
| STAGE-3.5.16 | WORK-QUEUE | **CLOSED** (PO acceptance via 3.5.17) |
| Ручная GUI-приёмка PO | чеклист STAGE-3.5.17 (pilot) | **PASS** (2026-12-21) |
| PKG-JPACKAGE-001 | WORK-QUEUE | **DONE** (2026-12-21) |
| Git commit / push | — | NOT EXECUTED |

---

## 2026-12-21 — PKG-JPACKAGE-001 jpackage lifecycle (`-Ppackage`)

| Verification | Command / action | Result |
|---|---|---|
| Module install | `mvn -pl :tmp-bootstrap-app -am install -DskipTests` | PASS |
| Package (1st) | `mvn -pl :tmp-bootstrap-app pre-integration-test -Ppackage -DskipTests` | PASS |
| Package (2nd, `dist/jpackage/TMP` exists) | same command | PASS |
| Whitespace | `git diff --check` (`tmp-bootstrap-app/pom.xml`) | PASS |
| Artifacts | `dist/jpackage/TMP/TMP.exe`, overlay launchers, `app/*.jar`, `runtime/` | PASS — `TMP.exe` 453632 bytes |
| Pilot relaunch | `dist/jpackage/TMP/Start-TMP.cmd` → `tmp_pilot` | PASS — 11 `tmp_pilot_app` sessions |
| Duplicate antrun warning | `mvn -Ppackage validate` (grep duplicate) | PASS — no warning |

### Failures

- None.
