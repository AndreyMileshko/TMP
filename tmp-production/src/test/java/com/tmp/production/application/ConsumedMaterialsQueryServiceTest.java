package com.tmp.production.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tmp.production.api.ProductionQueryApi;
import com.tmp.production.application.port.WarehouseReferenceQueryPort;
import com.tmp.production.application.port.WarehouseReferenceQueryPort.MaterialReferenceEntry;
import com.tmp.production.domain.ConsumedMaterialReferenceUnresolvedException;
import com.tmp.production.domain.MaterialReferenceId;
import com.tmp.production.domain.PostedReleaseMaterialConsumptionAggregate;
import com.tmp.production.domain.ProductionRelease;
import com.tmp.production.domain.SourceOrderId;
import com.tmp.production.domain.repository.ProductionReleaseRepository;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ConsumedMaterialsQueryServiceTest {

    private static final SourceOrderId ORDER = SourceOrderId.generate();

    @Test
    void emptyWhenNoPostedConsumption() {
        ConsumedMaterialsQueryService service =
                new ConsumedMaterialsQueryService(new StubReleaseRepository(List.of()), catalog(Map.of()));

        assertTrue(service.listByOrder(ORDER).isEmpty());
    }

    @Test
    void aggregatesQuantitiesAndSortsDisplayFields() {
        UUID materialA = UUID.randomUUID();
        UUID materialB = UUID.randomUUID();
        List<PostedReleaseMaterialConsumptionAggregate> aggregates =
                List.of(
                        new PostedReleaseMaterialConsumptionAggregate(
                                MaterialReferenceId.of(materialA), new BigDecimal("5.0")),
                        new PostedReleaseMaterialConsumptionAggregate(
                                MaterialReferenceId.of(materialB), new BigDecimal("2")));

        ConsumedMaterialsQueryService service =
                new ConsumedMaterialsQueryService(
                        new StubReleaseRepository(aggregates),
                        catalog(
                                Map.of(
                                        materialA,
                                        new MaterialReferenceEntry(
                                                materialA, "B-ART", "B name", "RED", "", "м"),
                                        materialB,
                                        new MaterialReferenceEntry(
                                                materialB, "A-ART", "A name", "WHITE", "", "шт."))));

        List<ProductionQueryApi.ConsumedMaterialLineView> lines = service.listByOrder(ORDER);
        assertEquals(2, lines.size());
        assertEquals("A-ART", lines.get(0).article());
        assertEquals(0, lines.get(0).consumedQuantity().compareTo(new BigDecimal("2")));
        assertEquals("B-ART", lines.get(1).article());
        assertEquals(0, lines.get(1).consumedQuantity().compareTo(new BigDecimal("5.0")));
    }

    @Test
    void distinctMaterialReferenceIdsAreSeparateRows() {
        UUID id1 = UUID.fromString("00000000-0000-4000-8000-000000000011");
        UUID id2 = UUID.fromString("00000000-0000-4000-8000-000000000012");
        ConsumedMaterialsQueryService service =
                new ConsumedMaterialsQueryService(
                        new StubReleaseRepository(
                                List.of(
                                        new PostedReleaseMaterialConsumptionAggregate(
                                                MaterialReferenceId.of(id1), BigDecimal.ONE),
                                        new PostedReleaseMaterialConsumptionAggregate(
                                                MaterialReferenceId.of(id2), BigDecimal.ONE))),
                        catalog(
                                Map.of(
                                        id1,
                                        new MaterialReferenceEntry(
                                                id1, "SAME", "One", "WHITE", "1000", "м"),
                                        id2,
                                        new MaterialReferenceEntry(
                                                id2, "SAME", "Two", "WHITE", "2000", "м"))));

        List<ProductionQueryApi.ConsumedMaterialLineView> lines = service.listByOrder(ORDER);
        assertEquals(2, lines.size());
        assertEquals(id1, lines.get(0).materialReferenceId());
        assertEquals(id2, lines.get(1).materialReferenceId());
    }

    @Test
    void failClosedWhenWarehouseReferenceMissing() {
        UUID missing = UUID.randomUUID();
        ConsumedMaterialsQueryService service =
                new ConsumedMaterialsQueryService(
                        new StubReleaseRepository(
                                List.of(
                                        new PostedReleaseMaterialConsumptionAggregate(
                                                MaterialReferenceId.of(missing), BigDecimal.ONE))),
                        catalog(Map.of()));

        ConsumedMaterialReferenceUnresolvedException ex =
                assertThrows(
                        ConsumedMaterialReferenceUnresolvedException.class,
                        () -> service.listByOrder(ORDER));
        assertEquals(missing, ex.materialReferenceId());
    }

    @Test
    void sortOrderIsArticleColorUnitThenId() {
        UUID idLow = UUID.fromString("00000000-0000-4000-8000-000000000001");
        UUID idHigh = UUID.fromString("00000000-0000-4000-8000-000000000002");
        ConsumedMaterialsQueryService service =
                new ConsumedMaterialsQueryService(
                        new StubReleaseRepository(
                                List.of(
                                        new PostedReleaseMaterialConsumptionAggregate(
                                                MaterialReferenceId.of(idHigh), BigDecimal.ONE),
                                        new PostedReleaseMaterialConsumptionAggregate(
                                                MaterialReferenceId.of(idLow), BigDecimal.ONE))),
                        catalog(
                                Map.of(
                                        idLow,
                                        new MaterialReferenceEntry(
                                                idLow, "ART", "L", "BLUE", "", "м"),
                                        idHigh,
                                        new MaterialReferenceEntry(
                                                idHigh, "ART", "L", "BLUE", "", "м"))));

        List<ProductionQueryApi.ConsumedMaterialLineView> lines = service.listByOrder(ORDER);
        assertEquals(idLow, lines.get(0).materialReferenceId());
        assertEquals(idHigh, lines.get(1).materialReferenceId());
    }

    private static WarehouseReferenceQueryPort catalog(Map<UUID, MaterialReferenceEntry> entries) {
        return new WarehouseReferenceQueryPort() {
            @Override
            public Optional<WarehouseReferenceQueryPort.WarehouseReferenceEntry> getWarehouse(
                    UUID warehouseId) {
                return Optional.empty();
            }

            @Override
            public Optional<WarehouseReferenceQueryPort.WarehouseReferenceEntry>
                    findProductionWarehouse() {
                return Optional.empty();
            }

            @Override
            public List<MaterialReferenceEntry> findMaterialReferencesByIdentity(
                    String article, String color, String unitOfMeasure) {
                return List.of();
            }

            @Override
            public Map<UUID, MaterialReferenceEntry> getMaterialReferencesByIds(
                    Collection<UUID> materialReferenceIds) {
                if (materialReferenceIds == null || materialReferenceIds.isEmpty()) {
                    return Map.of();
                }
                Map<UUID, MaterialReferenceEntry> found = new java.util.LinkedHashMap<>();
                for (UUID id : materialReferenceIds) {
                    MaterialReferenceEntry entry = entries.get(id);
                    if (entry != null) {
                        found.put(id, entry);
                    }
                }
                return Map.copyOf(found);
            }
        };
    }

    private static final class StubReleaseRepository implements ProductionReleaseRepository {

        private final List<PostedReleaseMaterialConsumptionAggregate> aggregates;

        StubReleaseRepository(List<PostedReleaseMaterialConsumptionAggregate> aggregates) {
            this.aggregates = List.copyOf(aggregates);
        }

        @Override
        public ProductionRelease saveDraft(ProductionRelease release) {
            throw new UnsupportedOperationException();
        }

        @Override
        public ProductionRelease markPosted(ProductionRelease release) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<ProductionRelease> findByDocumentId(UUID documentId) {
            return Optional.empty();
        }

        @Override
        public List<PostedReleaseMaterialConsumptionAggregate> sumPostedActualQuantitiesByMaterial(
                SourceOrderId sourceOrderId) {
            return aggregates;
        }
    }
}