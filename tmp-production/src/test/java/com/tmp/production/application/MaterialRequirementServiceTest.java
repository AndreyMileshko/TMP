package com.tmp.production.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tmp.production.application.port.OrderSpecificationQueryPort;
import com.tmp.production.application.port.OrderSpecificationQueryPort.ResolvedMaterialLine;
import com.tmp.production.application.port.OrderSpecificationQueryPort.ResolvedSpecification;
import com.tmp.production.application.port.WarehouseReferenceQueryPort;
import com.tmp.production.application.port.WarehouseReferenceQueryPort.MaterialReferenceEntry;
import com.tmp.production.application.port.WarehouseReferenceQueryPort.WarehouseReferenceEntry;
import com.tmp.production.domain.CuttingPlanLinks;
import com.tmp.production.domain.MaterialRequirement;
import com.tmp.production.domain.MaterialRequirementId;
import com.tmp.production.domain.MaterialRequirementLine;
import com.tmp.production.domain.MaterialRequirementLineContribution;
import com.tmp.production.domain.MaterialRequirementLineId;
import com.tmp.production.domain.MaterialRequirementNotAllowedException;
import com.tmp.production.domain.MaterialRequirementNotDeletableException;
import com.tmp.production.domain.MaterialRequirementOptimisticLockException;
import com.tmp.production.domain.MaterialRequirementSelectionException;
import com.tmp.production.domain.MaterialRequirementSourceItem;
import com.tmp.production.domain.MaterialRequirementSourceItemKey;
import com.tmp.production.domain.MaterialRequirementStatus;
import com.tmp.production.domain.ProductRequestKind;
import com.tmp.production.domain.InvalidProductionDestinationWarehouseException;
import com.tmp.production.domain.OrderProductionViewStatus;
import com.tmp.production.domain.OrderQuantityModeSetting;
import com.tmp.production.domain.ProductionFoundation;
import com.tmp.production.domain.ProductionItemState;
import com.tmp.production.domain.ProductionQuantity;
import com.tmp.production.domain.ProductionQuantityMode;
import com.tmp.production.domain.ProductionStatus;
import com.tmp.production.domain.SourceOrderId;
import com.tmp.production.domain.SourceOrderItemId;
import com.tmp.production.domain.SpecificationId;
import com.tmp.production.domain.repository.MaterialRequirementRepository;
import com.tmp.production.domain.repository.MaterialRequirementRepository.SubmittedRepeatedProductRequestStats;
import com.tmp.production.domain.repository.OrderQuantityModeRepository;
import com.tmp.production.domain.repository.ProductionItemStateRepository;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MaterialRequirementServiceTest {

    private static final Instant T0 = Instant.parse("2026-09-09T10:00:00Z");
    private static final UUID PROD_WAREHOUSE = UUID.fromString("00000000-0000-4000-8000-000000000002");
    private static final UUID OTHER_WAREHOUSE = UUID.fromString("00000000-0000-4000-8000-000000000003");

    private InMemoryItemRepository itemRepository;
    private InMemoryRequirementRepository requirementRepository;
    private InMemoryQuantityModeRepository quantityModeRepository;
    private TrackingSpecificationQuery specificationQuery;
    private TrackingWarehouseQuery warehouseQuery;
    private MaterialRequirementCoverageService coverageService;
    private MaterialRequirementService service;
    private SourceOrderId orderId;

    @BeforeEach
    void setUp() {
        itemRepository = new InMemoryItemRepository();
        requirementRepository = new InMemoryRequirementRepository();
        quantityModeRepository = new InMemoryQuantityModeRepository();
        specificationQuery = new TrackingSpecificationQuery();
        warehouseQuery = new TrackingWarehouseQuery();
        warehouseQuery.warehouses =
                List.of(
                        new WarehouseReferenceEntry(PROD_WAREHOUSE, "PROD", "Production", true),
                        new WarehouseReferenceEntry(OTHER_WAREHOUSE, "OTHER", "Other", true));

        ProductionOrderViewService viewService = new ProductionOrderViewService(itemRepository);
        ProductionFoundationQueryService foundationQuery =
                new ProductionFoundationQueryService(specificationQuery);
        coverageService =
                new MaterialRequirementCoverageService(viewService, requirementRepository);
        service =
                new MaterialRequirementService(
                        viewService,
                        foundationQuery,
                        new ProductionDestinationWarehouse(PROD_WAREHOUSE),
                        warehouseQuery,
                        requirementRepository,
                        quantityModeRepository,
                        coverageService,
                        Clock.fixed(T0, ZoneOffset.UTC));
        orderId = SourceOrderId.generate();
    }

    @Test
    void preparesRequirementForOneSelectedItem() {
        SourceOrderItemId itemId = SourceOrderItemId.generate();
        SpecificationId specId = SpecificationId.generate();
        launchItem(orderId, itemId, specId);
        specificationQuery.byIdSpec =
                Optional.of(spec(specId, itemId, List.of(materialLine("MAT-A", "WHITE", "PCS", 10))));
        UUID materialId = UUID.randomUUID();
        warehouseQuery.materialReferences =
                List.of(reference(materialId, "MAT-A", "Catalog A", "WHITE", "PCS"));

        MaterialRequirement requirement =
                service.prepareMaterialRequirement(List.of(MaterialRequirementProductSelection.of(orderId, itemId)));

        assertEquals(PROD_WAREHOUSE, requirement.destinationWarehouseId());
        assertEquals(1, requirement.lines().size());
        MaterialRequirementLine line = requirement.lines().getFirst();
        assertEquals(0, line.quantity().compareTo(BigDecimal.TEN));
        assertEquals("MAT-A", line.materialName());
        assertTrue(line.materialReferenceId().isEmpty());
        assertTrue(line.sourceOrderItemIds().contains(itemId));
        assertEquals(0, warehouseQuery.availableQuantityCalls.get());
        assertEquals(0, warehouseQuery.findMaterialReferencesCalls.get());
    }

    @Test
    void prepareRejectsWhenProductionWarehouseNotAssigned() {
        SourceOrderItemId itemId = SourceOrderItemId.generate();
        SpecificationId specId = SpecificationId.generate();
        launchItem(orderId, itemId, specId);
        specificationQuery.byIdSpec =
                Optional.of(spec(specId, itemId, List.of(materialLine("MAT-A", "WHITE", "PCS", 10))));
        ProductionOrderViewService viewService = new ProductionOrderViewService(itemRepository);
        MaterialRequirementService noneAssigned =
                new MaterialRequirementService(
                        viewService,
                        new ProductionFoundationQueryService(specificationQuery),
                        new ProductionDestinationWarehouse(Optional::empty),
                        warehouseQuery,
                        requirementRepository,
                        quantityModeRepository,
                        new MaterialRequirementCoverageService(viewService, requirementRepository),
                        Clock.fixed(T0, ZoneOffset.UTC));
        InvalidProductionDestinationWarehouseException ex =
                assertThrows(
                        InvalidProductionDestinationWarehouseException.class,
                        () -> noneAssigned.prepareMaterialRequirement(List.of(MaterialRequirementProductSelection.of(orderId, itemId))));
        assertEquals(
                InvalidProductionDestinationWarehouseException.NOT_ASSIGNED_MESSAGE, ex.getMessage());
    }

    @Test
    void preparesRequirementForMultipleSelectedItems() {
        SourceOrderItemId itemA = SourceOrderItemId.generate();
        SourceOrderItemId itemB = SourceOrderItemId.generate();
        SpecificationId specA = SpecificationId.generate();
        SpecificationId specB = SpecificationId.generate();
        launchItem(orderId, itemA, specA);
        launchItem(orderId, itemB, specB);
        specificationQuery.byIdResolver =
                id -> {
                    if (id.equals(specA)) {
                        return Optional.of(
                                spec(specA, itemA, List.of(materialLine("MAT-A", "WHITE", "PCS", 4))));
                    }
                    if (id.equals(specB)) {
                        return Optional.of(
                                spec(specB, itemB, List.of(materialLine("MAT-B", "BLACK", "PCS", 6))));
                    }
                    return Optional.empty();
                };
        warehouseQuery.materialReferences =
                List.of(
                        reference(UUID.randomUUID(), "MAT-A", "A", "WHITE", "PCS"),
                        reference(UUID.randomUUID(), "MAT-B", "B", "BLACK", "PCS"));

        MaterialRequirement requirement =
                service.prepareMaterialRequirement(List.of(MaterialRequirementProductSelection.of(orderId, itemA), MaterialRequirementProductSelection.of(orderId, itemB)));

        assertEquals(2, requirement.lines().size());
        assertEquals(0, warehouseQuery.availableQuantityCalls.get());
    }

    @Test
    void aggregatesSameMaterialAcrossSelectedItems() {
        SourceOrderItemId itemA = SourceOrderItemId.generate();
        SourceOrderItemId itemB = SourceOrderItemId.generate();
        SpecificationId specA = SpecificationId.generate();
        SpecificationId specB = SpecificationId.generate();
        launchItem(orderId, itemA, specA);
        launchItem(orderId, itemB, specB);
        specificationQuery.byIdResolver =
                id -> {
                    if (id.equals(specA)) {
                        return Optional.of(
                                spec(specA, itemA, List.of(materialLine("MAT-X", "WHITE", "PCS", 5))));
                    }
                    if (id.equals(specB)) {
                        return Optional.of(
                                spec(specB, itemB, List.of(materialLine("MAT-X", "WHITE", "PCS", 7))));
                    }
                    return Optional.empty();
                };
        warehouseQuery.materialReferences =
                List.of(reference(UUID.randomUUID(), "MAT-X", "X", "WHITE", "PCS"));

        MaterialRequirementLine line =
                service.prepareMaterialRequirement(List.of(MaterialRequirementProductSelection.of(orderId, itemA), MaterialRequirementProductSelection.of(orderId, itemB))).lines().getFirst();

        assertEquals(0, line.quantity().compareTo(BigDecimal.valueOf(12)));
        assertEquals(2, line.sourceOrderItemIds().size());
        assertTrue(line.sourceOrderItemIds().contains(itemA));
        assertTrue(line.sourceOrderItemIds().contains(itemB));
    }

    @Test
    void unselectedItemContributesNothing() {
        SourceOrderItemId selected = SourceOrderItemId.generate();
        SourceOrderItemId unselected = SourceOrderItemId.generate();
        SpecificationId selectedSpec = SpecificationId.generate();
        SpecificationId unselectedSpec = SpecificationId.generate();
        launchItem(orderId, selected, selectedSpec);
        launchItem(orderId, unselected, unselectedSpec);
        specificationQuery.byIdResolver =
                id -> {
                    if (id.equals(selectedSpec)) {
                        return Optional.of(
                                spec(
                                        selectedSpec,
                                        selected,
                                        List.of(materialLine("MAT-S", "WHITE", "PCS", 3))));
                    }
                    if (id.equals(unselectedSpec)) {
                        return Optional.of(
                                spec(
                                        unselectedSpec,
                                        unselected,
                                        List.of(materialLine("MAT-U", "BLACK", "PCS", 99))));
                    }
                    return Optional.empty();
                };
        warehouseQuery.materialReferences =
                List.of(
                        reference(UUID.randomUUID(), "MAT-S", "S", "WHITE", "PCS"),
                        reference(UUID.randomUUID(), "MAT-U", "U", "BLACK", "PCS"));

        MaterialRequirement requirement =
                service.prepareMaterialRequirement(List.of(MaterialRequirementProductSelection.of(orderId, selected)));

        assertEquals(1, requirement.lines().size());
        assertEquals("MAT-S", requirement.lines().getFirst().materialCode());
        assertEquals(0, requirement.lines().getFirst().quantity().compareTo(BigDecimal.valueOf(3)));
    }

    @Test
    void rejectsEmptySelection() {
        SourceOrderItemId itemId = SourceOrderItemId.generate();
        launchItem(orderId, itemId, SpecificationId.generate());

        assertThrows(
                MaterialRequirementSelectionException.class,
                () -> service.prepareMaterialRequirement(List.of()));
        assertEquals(0, warehouseQuery.availableQuantityCalls.get());
    }

    @Test
    void rejectsDuplicateCrossOrderSelection() {
        SourceOrderItemId itemId = SourceOrderItemId.generate();
        SpecificationId specId = SpecificationId.generate();
        launchItem(orderId, itemId, specId, 5L);
        specificationQuery.byIdSpec =
                Optional.of(
                        spec(
                                specId,
                                itemId,
                                BigDecimal.valueOf(5),
                                List.of(materialLine("MAT-D", "WHITE", "PCS", 1))));
        warehouseQuery.materialReferences =
                List.of(reference(UUID.randomUUID(), "MAT-D", "D", "WHITE", "PCS"));

        MaterialRequirementSelectionException ex =
                assertThrows(
                        MaterialRequirementSelectionException.class,
                        () ->
                                service.prepareMaterialRequirement(
                                        List.of(
                                                MaterialRequirementProductSelection.of(
                                                        orderId, itemId),
                                                MaterialRequirementProductSelection.of(
                                                        orderId, itemId))));
        assertTrue(ex.getMessage().contains("Duplicate"));
    }

    @Test
    void rejectsSelectionWhereOrderIdDoesNotOwnItem() {
        SourceOrderId orderA = SourceOrderId.generate();
        SourceOrderId orderB = SourceOrderId.generate();
        SourceOrderItemId itemOnB = SourceOrderItemId.generate();
        SpecificationId specB = SpecificationId.generate();
        launchItem(orderA, SourceOrderItemId.generate(), SpecificationId.generate(), 3L);
        launchItem(orderB, itemOnB, specB, 4L);
        specificationQuery.byIdSpec =
                Optional.of(
                        spec(
                                specB,
                                itemOnB,
                                BigDecimal.valueOf(4),
                                List.of(materialLine("MAT-O", "WHITE", "PCS", 1))));
        warehouseQuery.materialReferences =
                List.of(reference(UUID.randomUUID(), "MAT-O", "O", "WHITE", "PCS"));

        assertThrows(
                MaterialRequirementSelectionException.class,
                () ->
                        service.prepareMaterialRequirement(
                                List.of(
                                        MaterialRequirementProductSelection.of(
                                                orderA, itemOnB))));
    }

    @Test
    void rejectsItemFromAnotherOrder() {
        SourceOrderItemId localItem = SourceOrderItemId.generate();
        launchItem(orderId, localItem, SpecificationId.generate());
        SourceOrderId otherOrder = SourceOrderId.generate();
        SourceOrderItemId foreignItem = SourceOrderItemId.generate();
        launchItem(otherOrder, foreignItem, SpecificationId.generate());

        assertThrows(
                MaterialRequirementSelectionException.class,
                () -> service.prepareMaterialRequirement(List.of(MaterialRequirementProductSelection.of(orderId, foreignItem))));
    }

    @Test
    void rejectsReleasedAndCancelledItems() {
        SourceOrderItemId releasedItem = SourceOrderItemId.generate();
        SourceOrderItemId activeItem = SourceOrderItemId.generate();
        launchItem(orderId, releasedItem, SpecificationId.generate());
        launchItem(orderId, activeItem, SpecificationId.generate());
        ProductionItemState released =
                itemRepository.findBySourceOrderId(orderId).stream()
                        .filter(state -> state.sourceOrderItemId().equals(releasedItem))
                        .findFirst()
                        .orElseThrow();
        itemRepository.save(
                ProductionItemState.rehydrate(
                        released.foundation(),
                        ProductionStatus.RELEASED,
                        released.orderedQuantity(),
                        released.launchedQuantity(),
                        ProductionQuantity.zero(),
                        released.orderedQuantity(),
                        null,
                        T0));

        assertThrows(
                MaterialRequirementSelectionException.class,
                () -> service.prepareMaterialRequirement(List.of(MaterialRequirementProductSelection.of(orderId, releasedItem))));

        SourceOrderId mixedOrder = SourceOrderId.generate();
        SourceOrderItemId stillActive = SourceOrderItemId.generate();
        SourceOrderItemId cancelled = SourceOrderItemId.generate();
        launchItem(mixedOrder, stillActive, SpecificationId.generate());
        launchItem(mixedOrder, cancelled, SpecificationId.generate());
        itemRepository.save(
                itemRepository.findBySourceOrderId(mixedOrder).stream()
                        .filter(state -> state.sourceOrderItemId().equals(cancelled))
                        .findFirst()
                        .orElseThrow()
                        .cancel(T0));

        assertThrows(
                MaterialRequirementSelectionException.class,
                () ->
                        service.prepareMaterialRequirement(
                                List.of(
                                        MaterialRequirementProductSelection.of(
                                                mixedOrder, cancelled))));
    }

    @Test
    void changesQuantityWithinRequiredBound() {
        MaterialRequirement requirement = prepareSimpleRequirement(BigDecimal.valueOf(28));
        MaterialRequirementLineId lineId = requirement.lines().getFirst().lineId();

        MaterialRequirement edited =
                service.changeQuantity(
                        requirement.requirementId(),
                        lineId,
                        BigDecimal.valueOf(25),
                        requirement.version());

        assertEquals(0, edited.lines().getFirst().quantity().compareTo(BigDecimal.valueOf(25)));
        assertEquals(
                0, edited.lines().getFirst().requiredQuantity().compareTo(BigDecimal.valueOf(28)));
        assertEquals(1L, edited.version());
    }

    @Test
    void saveDraftQuantitiesUpdatesAllLinesInOneSave() {
        MaterialRequirement requirement = prepareSimpleRequirement(BigDecimal.valueOf(28));
        MaterialRequirementLineId lineId = requirement.lines().getFirst().lineId();

        MaterialRequirement edited =
                service.saveDraftQuantities(
                        requirement.requirementId(),
                        Map.of(lineId, BigDecimal.valueOf(11)),
                        requirement.version());

        assertEquals(0, edited.lines().getFirst().quantity().compareTo(BigDecimal.valueOf(11)));
        assertEquals(1L, edited.version());
        assertTrue(requirementRepository.findById(requirement.requirementId()).isPresent());
    }

    @Test
    void deleteDraftRemovesPersistedRequirement() {
        MaterialRequirement requirement = prepareSimpleRequirement(BigDecimal.TEN);

        service.deleteDraft(requirement.requirementId(), requirement.version());

        assertTrue(requirementRepository.findById(requirement.requirementId()).isEmpty());
    }

    @Test
    void deleteDraftRejectsSubmittedRequirement() {
        MaterialRequirement requirement = prepareSimpleRequirement(BigDecimal.TEN);
        MaterialRequirement submitted =
                requirement.submit("user-1", Instant.parse("2026-09-09T12:00:00Z"));
        MaterialRequirement persisted = requirementRepository.save(submitted);

        assertThrows(
                MaterialRequirementNotDeletableException.class,
                () -> service.deleteDraft(requirement.requirementId(), persisted.version()));
        assertTrue(requirementRepository.findById(requirement.requirementId()).isPresent());
    }

    @Test
    void rejectsStaleExpectedVersionOnChange() {
        MaterialRequirement requirement = prepareSimpleRequirement(BigDecimal.TEN);
        MaterialRequirementLineId lineId = requirement.lines().getFirst().lineId();

        assertThrows(
                MaterialRequirementOptimisticLockException.class,
                () ->
                        service.changeQuantity(
                                requirement.requirementId(),
                                lineId,
                                BigDecimal.valueOf(30),
                                requirement.version() + 1));
    }

    @Test
    void rejectsUnknownRequirementOnChange() {
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        service.changeQuantity(
                                MaterialRequirementId.generate(),
                                MaterialRequirementLineId.generate(),
                                BigDecimal.TEN,
                                0L));
    }

    @Test
    void rejectsUnknownLineOnChange() {
        MaterialRequirement requirement = prepareSimpleRequirement(BigDecimal.TEN);

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        service.changeQuantity(
                                requirement.requirementId(),
                                MaterialRequirementLineId.generate(),
                                BigDecimal.TEN,
                                requirement.version()));
    }

    @Test
    void acceptsZeroBelowEqualAndAboveRequiredRejectsNegative() {
        MaterialRequirement requirement = prepareSimpleRequirement(BigDecimal.TEN);
        MaterialRequirementLineId lineId = requirement.lines().getFirst().lineId();

        MaterialRequirement zeroed =
                service.changeQuantity(
                        requirement.requirementId(),
                        lineId,
                        BigDecimal.ZERO,
                        requirement.version());
        assertEquals(0, zeroed.lines().getFirst().quantity().compareTo(BigDecimal.ZERO));
        assertEquals(0, zeroed.lines().getFirst().requiredQuantity().compareTo(BigDecimal.TEN));

        MaterialRequirement above =
                service.changeQuantity(
                        zeroed.requirementId(),
                        lineId,
                        BigDecimal.valueOf(11),
                        zeroed.version());
        assertEquals(0, above.lines().getFirst().quantity().compareTo(BigDecimal.valueOf(11)));
        assertEquals(0, above.lines().getFirst().requiredQuantity().compareTo(BigDecimal.TEN));

        assertThrows(
                IllegalArgumentException.class,
                () ->
                        service.changeQuantity(
                                above.requirementId(),
                                lineId,
                                BigDecimal.valueOf(-1),
                                above.version()));
    }

    @Test
    void prepareSucceedsWithoutWarehouseMaterialReference() {
        SourceOrderItemId itemId = SourceOrderItemId.generate();
        SpecificationId specId = SpecificationId.generate();
        launchItem(orderId, itemId, specId);
        specificationQuery.byIdSpec =
                Optional.of(
                        spec(specId, itemId, List.of(materialLine("UNKNOWN", "WHITE", "PCS", 1))));
        warehouseQuery.materialReferences = List.of();

        MaterialRequirement requirement =
                service.prepareMaterialRequirement(
                        List.of(MaterialRequirementProductSelection.of(orderId, itemId)));

        assertEquals(1, requirement.lines().size());
        assertTrue(requirement.lines().getFirst().materialReferenceId().isEmpty());
        assertEquals("UNKNOWN", requirement.lines().getFirst().materialCode());
        assertEquals(0, warehouseQuery.availableQuantityCalls.get());
        assertEquals(0, warehouseQuery.findMaterialReferencesCalls.get());
    }

    @Test
    void prepareSucceedsWhenWarehouseCatalogHasAmbiguousMatches() {
        SourceOrderItemId itemId = SourceOrderItemId.generate();
        SpecificationId specId = SpecificationId.generate();
        launchItem(orderId, itemId, specId);
        specificationQuery.byIdSpec =
                Optional.of(spec(specId, itemId, List.of(materialLine("AMB", "WHITE", "PCS", 1))));
        warehouseQuery.materialReferences =
                List.of(
                        reference(UUID.randomUUID(), "AMB", "A1", "WHITE", "PCS"),
                        reference(UUID.randomUUID(), "AMB", "A2", "WHITE", "PCS"));

        MaterialRequirement requirement =
                service.prepareMaterialRequirement(
                        List.of(MaterialRequirementProductSelection.of(orderId, itemId)));

        assertEquals(1, requirement.lines().size());
        assertTrue(requirement.lines().getFirst().materialReferenceId().isEmpty());
        assertEquals(0, warehouseQuery.availableQuantityCalls.get());
        assertEquals(0, warehouseQuery.findMaterialReferencesCalls.get());
    }

    @Test
    void prepareDoesNotCallAvailableQuantity() {
        prepareSimpleRequirement(BigDecimal.TEN);
        assertEquals(0, warehouseQuery.availableQuantityCalls.get());
        assertEquals(0, warehouseQuery.findMaterialReferencesCalls.get());
        assertTrue(warehouseQuery.getWarehouseCalls.get() >= 1);
    }

    @Test
    void prepareDoesNotResolveMaterialReferenceEvenWhenCatalogMatches() {
        SourceOrderItemId itemId = SourceOrderItemId.generate();
        SpecificationId specId = SpecificationId.generate();
        launchItem(orderId, itemId, specId);
        specificationQuery.byIdSpec =
                Optional.of(
                        spec(specId, itemId, List.of(materialLine("MAT-001", "White", "шт", 2))));
        UUID materialId = UUID.randomUUID();
        warehouseQuery.materialReferences =
                List.of(reference(materialId, "MAT-001", "Mat 001", "White", "шт."));

        MaterialRequirement requirement =
                service.prepareMaterialRequirement(
                        List.of(MaterialRequirementProductSelection.of(orderId, itemId)));

        assertEquals(1, requirement.lines().size());
        assertTrue(requirement.lines().getFirst().materialReferenceId().isEmpty());
        assertEquals("MAT-001", requirement.lines().getFirst().materialCode());
        assertEquals(0, warehouseQuery.availableQuantityCalls.get());
        assertEquals(0, warehouseQuery.findMaterialReferencesCalls.get());
    }

    @Test
    void prepareDoesNotFailWhenCanonicalUomCollapsesDistinctReferences() {
        SourceOrderItemId itemId = SourceOrderItemId.generate();
        SpecificationId specId = SpecificationId.generate();
        launchItem(orderId, itemId, specId);
        specificationQuery.byIdSpec =
                Optional.of(
                        spec(specId, itemId, List.of(materialLine("MAT-001", "White", "шт", 1))));
        warehouseQuery.materialReferences =
                List.of(
                        reference(UUID.randomUUID(), "MAT-001", "A", "White", "шт."),
                        reference(UUID.randomUUID(), "MAT-001", "B", "White", "шт"));

        MaterialRequirement requirement =
                service.prepareMaterialRequirement(
                        List.of(MaterialRequirementProductSelection.of(orderId, itemId)));

        assertEquals(1, requirement.lines().size());
        assertTrue(requirement.lines().getFirst().materialReferenceId().isEmpty());
        assertEquals(0, warehouseQuery.availableQuantityCalls.get());
        assertEquals(0, warehouseQuery.findMaterialReferencesCalls.get());
    }

    @Test
    void usesFrozenSpecificationIdNotCurrent() {
        SourceOrderItemId itemId = SourceOrderItemId.generate();
        SpecificationId frozenSpecA = SpecificationId.generate();
        SpecificationId currentSpecB = SpecificationId.generate();
        ProductionItemState launched = launchItem(orderId, itemId, frozenSpecA, 1L);
        assertEquals(frozenSpecA, launched.foundation().specificationId());

        specificationQuery.byIdResolver =
                id -> {
                    if (id.equals(frozenSpecA)) {
                        return Optional.of(
                                spec(
                                        frozenSpecA,
                                        itemId,
                                        BigDecimal.valueOf(5),
                                        List.of(materialLine("MAT-A", "WHITE", "PCS", 10))));
                    }
                    return Optional.empty();
                };
        specificationQuery.currentForLaunchSpec =
                Optional.of(
                        spec(
                                currentSpecB,
                                itemId,
                                BigDecimal.valueOf(5),
                                List.of(materialLine("MAT-CURRENT", "BLACK", "PCS", 999))));
        warehouseQuery.materialReferences =
                List.of(
                        reference(UUID.randomUUID(), "MAT-A", "A", "WHITE", "PCS"),
                        reference(UUID.randomUUID(), "MAT-CURRENT", "C", "BLACK", "PCS"));

        MaterialRequirement requirement =
                service.prepareMaterialRequirement(List.of(MaterialRequirementProductSelection.of(orderId, itemId)));

        assertEquals(0, specificationQuery.resolveCurrentCalls.get());
        assertTrue(specificationQuery.resolveByIdCalls.get() >= 1);
        assertTrue(specificationQuery.resolveByIdArgs.contains(frozenSpecA));
        assertFalse(specificationQuery.resolveByIdArgs.contains(currentSpecB));
        assertEquals(1, requirement.lines().size());
        assertEquals("MAT-A", requirement.lines().getFirst().materialCode());
        assertEquals(0, requirement.lines().getFirst().quantity().compareTo(BigDecimal.TEN));
    }

    @Test
    void multipliesPerProductNormByRequestedProductQuantity() {
        SourceOrderItemId itemId = SourceOrderItemId.generate();
        SpecificationId specId = SpecificationId.generate();
        launchItem(orderId, itemId, specId, 5L);
        specificationQuery.byIdSpec =
                Optional.of(
                        spec(
                                specId,
                                itemId,
                                BigDecimal.valueOf(5),
                                List.of(materialLine("MAT-Q", "WHITE", "PCS", 10))));
        warehouseQuery.materialReferences =
                List.of(reference(UUID.randomUUID(), "MAT-Q", "Q", "WHITE", "PCS"));

        MaterialRequirement requirement =
                service.prepareMaterialRequirement(List.of(MaterialRequirementProductSelection.of(orderId, itemId)));
        MaterialRequirementLine line = requirement.lines().getFirst();

        assertEquals(0, line.quantity().compareTo(BigDecimal.valueOf(50)));
        assertEquals(5L, requirement.sourceItems().getFirst().requestedProductQuantity());
    }

    @Test
    void persistedModelHasOnlyOneQuantityField() {
        MaterialRequirement requirement = prepareSimpleRequirement(BigDecimal.TEN);
        MaterialRequirementLine line = requirement.lines().getFirst();

        Set<String> quantityRelatedFields =
                Arrays.stream(MaterialRequirementLine.class.getDeclaredFields())
                        .map(Field::getName)
                        .filter(
                                name -> {
                                    String lower = name.toLowerCase(Locale.ROOT);
                                    return lower.contains("quantity")
                                            || lower.contains("available")
                                            || lower.contains("recommended")
                                            || lower.contains("requested")
                                            || lower.contains("deficit");
                                })
                        .collect(Collectors.toCollection(LinkedHashSet::new));
        assertEquals(Set.of("quantity"), quantityRelatedFields);
        assertEquals(0, line.quantity().compareTo(BigDecimal.TEN));
    }

    @Test
    void destinationOnlyNoMainWarehouse() {
        MaterialRequirement requirement = prepareSimpleRequirement(BigDecimal.TEN);

        assertEquals(PROD_WAREHOUSE, requirement.destinationWarehouseId());
        Set<String> methodNames =
                Arrays.stream(MaterialRequirement.class.getMethods())
                        .map(Method::getName)
                        .collect(Collectors.toSet());
        assertFalse(methodNames.contains("sourceWarehouseId"));
        assertFalse(methodNames.contains("mainWarehouseId"));
        Set<String> fieldNames =
                Arrays.stream(MaterialRequirement.class.getDeclaredFields())
                        .map(Field::getName)
                        .collect(Collectors.toSet());
        assertFalse(fieldNames.contains("sourceWarehouseId"));
        assertFalse(fieldNames.contains("mainWarehouseId"));
    }

    @Test
    void rejectsWhenOrderNotInProduction() {
        MaterialRequirementNotAllowedException ex =
                assertThrows(
                        MaterialRequirementNotAllowedException.class,
                        () ->
                                service.prepareMaterialRequirement(List.of(MaterialRequirementProductSelection.of(orderId, SourceOrderItemId.generate()))));
        assertEquals(OrderProductionViewStatus.NOT_ACCEPTED, ex.viewStatus());
    }

    @Test
    void flexiblePrepareAcceptsWithinRequestableAndRejectsOutside() {
        SourceOrderItemId itemId = SourceOrderItemId.generate();
        SpecificationId specId = SpecificationId.generate();
        launchItem(orderId, itemId, specId, 6L);
        quantityModeRepository.save(orderId, ProductionQuantityMode.FLEXIBLE, 0L);
        specificationQuery.byIdSpec =
                Optional.of(
                        spec(
                                specId,
                                itemId,
                                BigDecimal.valueOf(6),
                                List.of(materialLine("MAT-F", "WHITE", "PCS", 1))));
        warehouseQuery.materialReferences =
                List.of(reference(UUID.randomUUID(), "MAT-F", "F", "WHITE", "PCS"));

        for (long qty : List.of(1L, 3L, 6L)) {
            MaterialRequirement prepared =
                    service.prepareMaterialRequirement(
                            List.of(MaterialRequirementProductSelection.of(orderId, itemId, qty)));
            assertEquals(qty, prepared.sourceItems().getFirst().requestedProductQuantity());
        }

        for (long qty : List.of(0L, -1L, 7L)) {
            assertThrows(
                    MaterialRequirementSelectionException.class,
                    () ->
                            service.prepareMaterialRequirement(
                                    List.of(
                                            MaterialRequirementProductSelection.of(
                                                    orderId, itemId, qty))));
        }
    }

    @Test
    void preparesOneCrossOrderRequirementWithMixedModesAndProvenance() {
        SourceOrderId orderA = SourceOrderId.generate();
        SourceOrderId orderB = SourceOrderId.generate();
        SourceOrderId orderC = SourceOrderId.generate();
        SourceOrderItemId itemA = SourceOrderItemId.generate();
        SourceOrderItemId itemB = SourceOrderItemId.generate();
        SourceOrderItemId itemC = SourceOrderItemId.generate();
        SpecificationId specA = SpecificationId.generate();
        SpecificationId specB = SpecificationId.generate();
        SpecificationId specC = SpecificationId.generate();
        launchItem(orderA, itemA, specA, 10L);
        launchItem(orderB, itemB, specB, 6L);
        launchItem(orderC, itemC, specC, 5L);
        quantityModeRepository.save(orderB, ProductionQuantityMode.FLEXIBLE, 0L);

        UUID materialId = UUID.randomUUID();
        warehouseQuery.materialReferences =
                List.of(reference(materialId, "MAT-X", "X", "WHITE", "M"));
        specificationQuery.byIdResolver =
                id -> {
                    if (id.equals(specA)) {
                        return Optional.of(
                                spec(
                                        specA,
                                        itemA,
                                        BigDecimal.TEN,
                                        List.of(materialLine("MAT-X", "WHITE", "M", 4))));
                    }
                    if (id.equals(specB)) {
                        return Optional.of(
                                spec(
                                        specB,
                                        itemB,
                                        BigDecimal.valueOf(6),
                                        List.of(materialLine("MAT-X", "WHITE", "M", 4))));
                    }
                    if (id.equals(specC)) {
                        return Optional.of(
                                spec(
                                        specC,
                                        itemC,
                                        BigDecimal.valueOf(5),
                                        List.of(materialLine("MAT-X", "WHITE", "M", 4))));
                    }
                    return Optional.empty();
                };

        MaterialRequirement requirement =
                service.prepareMaterialRequirement(
                        List.of(
                                MaterialRequirementProductSelection.of(orderA, itemA),
                                MaterialRequirementProductSelection.of(orderB, itemB, 3L),
                                MaterialRequirementProductSelection.of(orderC, itemC)));

        assertEquals(1, requirementRepository.findById(requirement.requirementId()).stream().count());
        assertEquals(3, requirement.sourceItems().size());
        Map<SourceOrderItemId, Long> productQtys =
                requirement.sourceItems().stream()
                        .collect(
                                Collectors.toMap(
                                        MaterialRequirementSourceItem::sourceOrderItemId,
                                        MaterialRequirementSourceItem::requestedProductQuantity));
        assertEquals(10L, productQtys.get(itemA));
        assertEquals(3L, productQtys.get(itemB));
        assertEquals(5L, productQtys.get(itemC));
        assertEquals(1, requirement.lines().size());
        MaterialRequirementLine line = requirement.lines().getFirst();
        // 4m/product × (10+3+5) products
        assertEquals(0, line.quantity().compareTo(BigDecimal.valueOf(72)));
        assertEquals(3, line.contributions().size());
        Map<SourceOrderItemId, BigDecimal> contributionQtys =
                line.contributions().stream()
                        .collect(
                                Collectors.toMap(
                                        MaterialRequirementLineContribution::sourceOrderItemId,
                                        MaterialRequirementLineContribution::contributedMaterialQuantity));
        assertEquals(0, contributionQtys.get(itemA).compareTo(BigDecimal.valueOf(40)));
        assertEquals(0, contributionQtys.get(itemB).compareTo(BigDecimal.valueOf(12)));
        assertEquals(0, contributionQtys.get(itemC).compareTo(BigDecimal.valueOf(20)));
    }

    @Test
    void reopenDraftViaFindByIdPreservesIdentityStatusVersionAndQuantities() {
        MaterialRequirement prepared = prepareSimpleRequirement(BigDecimal.valueOf(40));
        MaterialRequirement reloaded =
                service.findById(prepared.requirementId()).orElseThrow();

        assertEquals(prepared.requirementId(), reloaded.requirementId());
        assertEquals(MaterialRequirementStatus.DRAFT, reloaded.status());
        assertEquals(prepared.version(), reloaded.version());
        assertEquals(prepared.sourceItems().size(), reloaded.sourceItems().size());
        assertEquals(
                prepared.sourceItems().getFirst().requestedProductQuantity(),
                reloaded.sourceItems().getFirst().requestedProductQuantity());
        assertEquals(
                0,
                prepared.lines().getFirst().quantity().compareTo(reloaded.lines().getFirst().quantity()));
    }

    @Test
    void modeChangeDoesNotReinterpretExistingFlexibleDraft() {
        SourceOrderItemId itemId = SourceOrderItemId.generate();
        SpecificationId specId = SpecificationId.generate();
        launchItem(orderId, itemId, specId, 10L);
        quantityModeRepository.save(orderId, ProductionQuantityMode.FLEXIBLE, 0L);
        specificationQuery.byIdSpec =
                Optional.of(
                        spec(
                                specId,
                                itemId,
                                BigDecimal.TEN,
                                List.of(materialLine("MAT-M", "WHITE", "PCS", 1))));
        warehouseQuery.materialReferences =
                List.of(reference(UUID.randomUUID(), "MAT-M", "M", "WHITE", "PCS"));

        MaterialRequirement draft =
                service.prepareMaterialRequirement(
                        List.of(MaterialRequirementProductSelection.of(orderId, itemId, 4L)));
        assertEquals(4L, draft.sourceItems().getFirst().requestedProductQuantity());

        quantityModeRepository.save(orderId, ProductionQuantityMode.STANDARD, 1L);

        MaterialRequirement reloaded = service.findById(draft.requirementId()).orElseThrow();
        assertEquals(4L, reloaded.sourceItems().getFirst().requestedProductQuantity());
        assertEquals(MaterialRequirementStatus.DRAFT, reloaded.status());
    }

    @Test
    void manualMaterialEditPreservesSourceProductQuantity() {
        SourceOrderItemId itemId = SourceOrderItemId.generate();
        SpecificationId specId = SpecificationId.generate();
        launchItem(orderId, itemId, specId, 10L);
        specificationQuery.byIdSpec =
                Optional.of(
                        spec(
                                specId,
                                itemId,
                                BigDecimal.TEN,
                                List.of(materialLine("MAT-E", "WHITE", "M", 4))));
        warehouseQuery.materialReferences =
                List.of(reference(UUID.randomUUID(), "MAT-E", "E", "WHITE", "M"));

        MaterialRequirement prepared =
                service.prepareMaterialRequirement(List.of(MaterialRequirementProductSelection.of(orderId, itemId)));
        assertEquals(10L, prepared.sourceItems().getFirst().requestedProductQuantity());
        assertEquals(0, prepared.lines().getFirst().quantity().compareTo(BigDecimal.valueOf(40)));

        BigDecimal required = prepared.lines().getFirst().requiredQuantity();
        BigDecimal reduced = required.subtract(BigDecimal.ONE);
        MaterialRequirement edited =
                service.changeQuantity(
                        prepared.requirementId(),
                        prepared.lines().getFirst().lineId(),
                        reduced,
                        prepared.version());

        MaterialRequirement reloaded = service.findById(edited.requirementId()).orElseThrow();
        assertEquals(0, reloaded.lines().getFirst().quantity().compareTo(reduced));
        assertEquals(0, reloaded.lines().getFirst().requiredQuantity().compareTo(required));
        assertEquals(10L, reloaded.sourceItems().getFirst().requestedProductQuantity());
    }

    @Test
    void repeatedPrepareAllowedWhenRequestableZeroAndPersistsRepeatedKind() {
        SourceOrderItemId itemId = SourceOrderItemId.generate();
        SpecificationId specId = SpecificationId.generate();
        launchItem(orderId, itemId, specId, 5L);
        specificationQuery.byIdSpec =
                Optional.of(
                        spec(
                                specId,
                                itemId,
                                BigDecimal.valueOf(5),
                                List.of(materialLine("MAT-R", "WHITE", "PCS", 2))));
        warehouseQuery.materialReferences =
                List.of(reference(UUID.randomUUID(), "MAT-R", "R", "WHITE", "PCS"));

        MaterialRequirement counted =
                service.prepareMaterialRequirement(
                        List.of(MaterialRequirementProductSelection.of(orderId, itemId)));
        requirementRepository.markSubmitted(counted.submit("u1", T0));
        assertEquals(
                0L,
                coverageService
                        .coverageFor(itemRepository.findBySourceOrderId(orderId).getFirst())
                        .requestableProductQuantity());

        MaterialRequirement repeated =
                service.prepareMaterialRequirement(
                        List.of(
                                MaterialRequirementProductSelection.repeated(
                                        orderId, itemId, 5L)));
        assertEquals(ProductRequestKind.REPEATED, repeated.sourceItems().getFirst().productRequestKind());
        assertFalse(repeated.sourceItems().getFirst().countsTowardProductCoverage());
        assertEquals(5L, repeated.sourceItems().getFirst().requestedProductQuantity());
        assertEquals(0, repeated.lines().getFirst().quantity().compareTo(BigDecimal.TEN));

        MaterialRequirement edited =
                service.saveDraftQuantities(
                        repeated.requirementId(),
                        Map.of(repeated.lines().getFirst().lineId(), BigDecimal.valueOf(8)),
                        repeated.version());
        MaterialRequirement reopened = service.findById(edited.requirementId()).orElseThrow();
        assertEquals(ProductRequestKind.REPEATED, reopened.sourceItems().getFirst().productRequestKind());
        assertEquals(5L, reopened.sourceItems().getFirst().requestedProductQuantity());
    }

    @Test
    void repeatedRejectsAboveOrderedAndStandardCountedStillForbidsExplicitQty() {
        SourceOrderItemId itemId = SourceOrderItemId.generate();
        SpecificationId specId = SpecificationId.generate();
        launchItem(orderId, itemId, specId, 5L);
        specificationQuery.byIdSpec =
                Optional.of(
                        spec(
                                specId,
                                itemId,
                                BigDecimal.valueOf(5),
                                List.of(materialLine("MAT-R2", "WHITE", "PCS", 1))));
        warehouseQuery.materialReferences =
                List.of(reference(UUID.randomUUID(), "MAT-R2", "R2", "WHITE", "PCS"));

        assertThrows(
                MaterialRequirementSelectionException.class,
                () ->
                        service.prepareMaterialRequirement(
                                List.of(
                                        MaterialRequirementProductSelection.repeated(
                                                orderId, itemId, 6L))));

        assertThrows(
                MaterialRequirementSelectionException.class,
                () ->
                        service.prepareMaterialRequirement(
                                List.of(
                                        MaterialRequirementProductSelection.of(
                                                orderId, itemId, 3L))));

        MaterialRequirement standardRepeated =
                service.prepareMaterialRequirement(
                        List.of(
                                MaterialRequirementProductSelection.repeated(
                                        orderId, itemId, 3L)));
        assertEquals(ProductRequestKind.REPEATED, standardRepeated.sourceItems().getFirst().productRequestKind());
        assertEquals(3L, standardRepeated.sourceItems().getFirst().requestedProductQuantity());
    }

    @Test
    void mixedCountedAndRepeatedPrepareInOneRequirement() {
        SourceOrderItemId countedItem = SourceOrderItemId.generate();
        SourceOrderItemId repeatedItem = SourceOrderItemId.generate();
        SpecificationId countedSpec = SpecificationId.generate();
        SpecificationId repeatedSpec = SpecificationId.generate();
        launchItem(orderId, countedItem, countedSpec, 4L);
        launchItem(orderId, repeatedItem, repeatedSpec, 4L);
        quantityModeRepository.save(orderId, ProductionQuantityMode.FLEXIBLE, 0L);
        UUID materialId = UUID.randomUUID();
        warehouseQuery.materialReferences =
                List.of(reference(materialId, "MAT-MX", "MX", "WHITE", "PCS"));
        specificationQuery.byIdResolver =
                id -> {
                    if (id.equals(countedSpec)) {
                        return Optional.of(
                                spec(
                                        countedSpec,
                                        countedItem,
                                        BigDecimal.valueOf(4),
                                        List.of(materialLine("MAT-MX", "WHITE", "PCS", 1))));
                    }
                    return Optional.of(
                            spec(
                                    repeatedSpec,
                                    repeatedItem,
                                    BigDecimal.valueOf(4),
                                    List.of(materialLine("MAT-MX", "WHITE", "PCS", 1))));
                };

        MaterialRequirement prepared =
                service.prepareMaterialRequirement(
                        List.of(
                                MaterialRequirementProductSelection.of(orderId, countedItem, 2L),
                                MaterialRequirementProductSelection.repeated(
                                        orderId, repeatedItem, 4L)));
        assertEquals(2, prepared.sourceItems().size());
        Map<SourceOrderItemId, ProductRequestKind> kinds = new LinkedHashMap<>();
        for (MaterialRequirementSourceItem item : prepared.sourceItems()) {
            kinds.put(item.sourceOrderItemId(), item.productRequestKind());
        }
        assertEquals(ProductRequestKind.COUNTED, kinds.get(countedItem));
        assertEquals(ProductRequestKind.REPEATED, kinds.get(repeatedItem));
    }

    @Test
    void repeatedAllowedOnPartiallyReleasedUpToOrderedQuantity() {
        SourceOrderItemId itemId = SourceOrderItemId.generate();
        SpecificationId specId = SpecificationId.generate();
        ProductionItemState launched = launchItem(orderId, itemId, specId, 5L);
        itemRepository.save(launched.release(ProductionQuantity.positive(2), T0));
        specificationQuery.byIdSpec =
                Optional.of(
                        spec(
                                specId,
                                itemId,
                                BigDecimal.valueOf(5),
                                List.of(materialLine("MAT-PR", "WHITE", "PCS", 1))));
        warehouseQuery.materialReferences =
                List.of(reference(UUID.randomUUID(), "MAT-PR", "PR", "WHITE", "PCS"));

        MaterialRequirement repeated =
                service.prepareMaterialRequirement(
                        List.of(
                                MaterialRequirementProductSelection.repeated(
                                        orderId, itemId, 5L)));
        assertEquals(5L, repeated.sourceItems().getFirst().requestedProductQuantity());
        assertEquals(ProductRequestKind.REPEATED, repeated.sourceItems().getFirst().productRequestKind());
    }

    @Test
    void repeatedRejectedForReleasedAndCancelled() {
        SourceOrderItemId activeItem = SourceOrderItemId.generate();
        SourceOrderItemId releasedItem = SourceOrderItemId.generate();
        SourceOrderItemId cancelledItem = SourceOrderItemId.generate();
        launchItem(orderId, activeItem, SpecificationId.generate(), 3L);
        ProductionItemState released =
                launchItem(orderId, releasedItem, SpecificationId.generate(), 3L);
        itemRepository.save(released.release(ProductionQuantity.positive(3), T0));
        ProductionItemState cancelled =
                launchItem(orderId, cancelledItem, SpecificationId.generate(), 3L);
        itemRepository.save(cancelled.cancel(T0));

        assertThrows(
                MaterialRequirementSelectionException.class,
                () ->
                        service.prepareMaterialRequirement(
                                List.of(
                                        MaterialRequirementProductSelection.repeated(
                                                orderId, releasedItem, 1L))));
        assertThrows(
                MaterialRequirementSelectionException.class,
                () ->
                        service.prepareMaterialRequirement(
                                List.of(
                                        MaterialRequirementProductSelection.repeated(
                                                orderId, cancelledItem, 1L))));
    }

    private MaterialRequirement prepareSimpleRequirement(BigDecimal quantity) {
        SourceOrderItemId itemId = SourceOrderItemId.generate();
        SpecificationId specId = SpecificationId.generate();
        launchItem(orderId, itemId, specId, 1L);
        specificationQuery.byIdSpec =
                Optional.of(
                        spec(
                                specId,
                                itemId,
                                BigDecimal.ONE,
                                List.of(
                                        materialLine(
                                                "MAT-Z",
                                                "WHITE",
                                                "PCS",
                                                quantity.longValue()))));
        warehouseQuery.materialReferences =
                List.of(reference(UUID.randomUUID(), "MAT-Z", "Z", "WHITE", "PCS"));
        return service.prepareMaterialRequirement(List.of(MaterialRequirementProductSelection.of(orderId, itemId)));
    }

    private ProductionItemState launchItem(
            SourceOrderId order, SourceOrderItemId itemId, SpecificationId specId) {
        return launchItem(order, itemId, specId, 1L);
    }

    private ProductionItemState launchItem(
            SourceOrderId order,
            SourceOrderItemId itemId,
            SpecificationId specId,
            long orderedQuantity) {
        ProductionFoundation foundation = ProductionFoundation.freeze(order, itemId, specId, T0);
        return itemRepository.save(
                ProductionItemState.launch(
                        foundation,
                        ProductionQuantity.positive(orderedQuantity),
                        T0,
                        CuttingPlanLinks.empty()));
    }

    private static ResolvedSpecification spec(
            SpecificationId specId, SourceOrderItemId itemId, List<ResolvedMaterialLine> lines) {
        return spec(specId, itemId, BigDecimal.TEN, lines);
    }

    private static ResolvedSpecification spec(
            SpecificationId specId,
            SourceOrderItemId itemId,
            BigDecimal orderedQuantity,
            List<ResolvedMaterialLine> lines) {
        return new ResolvedSpecification(specId, itemId, orderedQuantity, lines);
    }

    private static ResolvedMaterialLine materialLine(
            String code, String color, String unit, long quantity) {
        return new ResolvedMaterialLine(code, code, color, null, BigDecimal.valueOf(quantity), unit);
    }

    private static MaterialReferenceEntry reference(
            UUID id, String article, String name, String color, String unit) {
        return new MaterialReferenceEntry(id, article, name, color, "", unit);
    }

    private static final class InMemoryItemRepository implements ProductionItemStateRepository {
        private final Map<String, ProductionItemState> store = new ConcurrentHashMap<>();

        @Override
        public ProductionItemState save(ProductionItemState state) {
            store.put(
                    state.sourceOrderId()
                            + ":"
                            + state.sourceOrderItemId()
                            + ":"
                            + state.specificationId(),
                    state);
            return state;
        }

        @Override
        public Optional<ProductionItemState> findByIdentity(
                SourceOrderId sourceOrderId,
                SourceOrderItemId sourceOrderItemId,
                SpecificationId specificationId) {
            return Optional.ofNullable(
                    store.get(sourceOrderId + ":" + sourceOrderItemId + ":" + specificationId));
        }

        @Override
        public List<ProductionItemState> findBySourceOrderId(SourceOrderId sourceOrderId) {
            return store.values().stream()
                    .filter(state -> state.sourceOrderId().equals(sourceOrderId))
                    .toList();
        }
    }

    private static final class InMemoryQuantityModeRepository implements OrderQuantityModeRepository {
        private final Map<SourceOrderId, OrderQuantityModeSetting> store = new ConcurrentHashMap<>();

        @Override
        public Optional<OrderQuantityModeSetting> findBySourceOrderId(SourceOrderId sourceOrderId) {
            return Optional.ofNullable(store.get(sourceOrderId));
        }

        @Override
        public OrderQuantityModeSetting lockForRelease(SourceOrderId sourceOrderId) {
            return findBySourceOrderId(sourceOrderId)
                    .orElseGet(() -> OrderQuantityModeSetting.defaultFor(sourceOrderId));
        }

        @Override
        public Map<SourceOrderId, OrderQuantityModeSetting> findBySourceOrderIds(
                Collection<SourceOrderId> sourceOrderIds) {
            Map<SourceOrderId, OrderQuantityModeSetting> result = new LinkedHashMap<>();
            for (SourceOrderId id : sourceOrderIds) {
                OrderQuantityModeSetting setting = store.get(id);
                if (setting != null) {
                    result.put(id, setting);
                }
            }
            return Map.copyOf(result);
        }

        @Override
        public OrderQuantityModeSetting save(
                SourceOrderId sourceOrderId,
                ProductionQuantityMode quantityMode,
                long expectedVersion) {
            OrderQuantityModeSetting existing = store.get(sourceOrderId);
            long currentVersion = existing == null ? 0L : existing.version();
            if (currentVersion != expectedVersion) {
                throw new IllegalStateException("stale quantity mode version");
            }
            OrderQuantityModeSetting saved =
                    new OrderQuantityModeSetting(sourceOrderId, quantityMode, expectedVersion + 1);
            store.put(sourceOrderId, saved);
            return saved;
        }
    }

    private static final class InMemoryRequirementRepository implements MaterialRequirementRepository {
        private final Map<MaterialRequirementId, MaterialRequirement> store =
                new ConcurrentHashMap<>();

        @Override
        public MaterialRequirement save(MaterialRequirement requirement) {
            MaterialRequirement existing = store.get(requirement.requirementId());
            if (existing != null && existing.version() != requirement.version()) {
                throw new MaterialRequirementOptimisticLockException(
                        requirement.requirementId(), requirement.version());
            }
            MaterialRequirement saved =
                    MaterialRequirement.rehydrate(
                            requirement.requirementId(),
                            requirement.destinationWarehouseId(),
                            requirement.createdAt(),
                            requirement.updatedAt(),
                            existing == null ? 0L : requirement.version() + 1,
                            requirement.status(),
                            requirement.submittedAt().orElse(null),
                            requirement.submittedBy().orElse(null),
                            requirement.sourceItems(),
                            requirement.lines());
            store.put(saved.requirementId(), saved);
            return saved;
        }

        @Override
        public Optional<MaterialRequirement> findById(MaterialRequirementId id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public Optional<MaterialRequirement> findByIdForUpdate(MaterialRequirementId id) {
            return findById(id);
        }

        @Override
        public MaterialRequirement markSubmitted(MaterialRequirement requirement) {
            MaterialRequirement existing = store.get(requirement.requirementId());
            if (existing == null || existing.version() != requirement.version()) {
                throw new MaterialRequirementOptimisticLockException(
                        requirement.requirementId(), requirement.version());
            }
            MaterialRequirement saved =
                    MaterialRequirement.rehydrate(
                            requirement.requirementId(),
                            requirement.destinationWarehouseId(),
                            requirement.createdAt(),
                            requirement.updatedAt(),
                            requirement.version() + 1,
                            requirement.status(),
                            requirement.submittedAt().orElse(null),
                            requirement.submittedBy().orElse(null),
                            requirement.sourceItems(),
                            requirement.lines());
            store.put(saved.requirementId(), saved);
            return saved;
        }

        @Override
        public Map<MaterialRequirementSourceItemKey, Long> sumSubmittedProductQuantities(
                Collection<MaterialRequirementSourceItemKey> keys) {
            Map<MaterialRequirementSourceItemKey, Long> sums = new LinkedHashMap<>();
            for (MaterialRequirementSourceItemKey key : keys) {
                sums.put(key, 0L);
            }
            for (MaterialRequirement requirement : store.values()) {
                if (requirement.status() != com.tmp.production.domain.MaterialRequirementStatus.SUBMITTED) {
                    continue;
                }
                for (var item : requirement.sourceItems()) {
                    if (!item.countsTowardProductCoverage()) {
                        continue;
                    }
                    MaterialRequirementSourceItemKey key =
                            MaterialRequirementSourceItemKey.of(
                                    item.sourceOrderId(), item.sourceOrderItemId());
                    if (keys.contains(key)) {
                        sums.merge(key, item.requestedProductQuantity(), Long::sum);
                    }
                }
            }
            return sums;
        }

        @Override
        public Map<MaterialRequirementSourceItemKey, SubmittedRepeatedProductRequestStats>
                sumSubmittedRepeatedProductRequests(
                        Collection<MaterialRequirementSourceItemKey> keys) {
            Map<MaterialRequirementSourceItemKey, SubmittedRepeatedProductRequestStats> result =
                    new LinkedHashMap<>();
            for (MaterialRequirementSourceItemKey key : keys) {
                result.put(key, SubmittedRepeatedProductRequestStats.zero());
            }
            Map<MaterialRequirementSourceItemKey, Long> qty = new LinkedHashMap<>();
            Map<MaterialRequirementSourceItemKey, java.util.Set<MaterialRequirementId>> docs =
                    new LinkedHashMap<>();
            for (MaterialRequirement requirement : store.values()) {
                if (requirement.status()
                        != com.tmp.production.domain.MaterialRequirementStatus.SUBMITTED) {
                    continue;
                }
                for (var item : requirement.sourceItems()) {
                    if (item.productRequestKind()
                            != com.tmp.production.domain.ProductRequestKind.REPEATED) {
                        continue;
                    }
                    MaterialRequirementSourceItemKey key =
                            MaterialRequirementSourceItemKey.of(
                                    item.sourceOrderId(), item.sourceOrderItemId());
                    if (!keys.contains(key)) {
                        continue;
                    }
                    qty.merge(key, item.requestedProductQuantity(), Long::sum);
                    docs.computeIfAbsent(key, ignored -> new java.util.LinkedHashSet<>())
                            .add(requirement.requirementId());
                }
            }
            for (MaterialRequirementSourceItemKey key : keys) {
                result.put(
                        key,
                        new SubmittedRepeatedProductRequestStats(
                                qty.getOrDefault(key, 0L),
                                docs.getOrDefault(key, java.util.Set.of()).size()));
            }
            return result;
        }

        @Override
        public Map<SourceOrderId, Long> countSubmittedRepeatedRequirementDocumentsByOrders(
                Collection<SourceOrderId> orderIds) {
            Map<SourceOrderId, Long> result = new LinkedHashMap<>();
            for (SourceOrderId orderId : orderIds) {
                result.put(orderId, 0L);
            }
            Map<SourceOrderId, java.util.Set<MaterialRequirementId>> docs = new LinkedHashMap<>();
            for (MaterialRequirement requirement : store.values()) {
                if (requirement.status()
                        != com.tmp.production.domain.MaterialRequirementStatus.SUBMITTED) {
                    continue;
                }
                for (var item : requirement.sourceItems()) {
                    if (item.productRequestKind()
                            != com.tmp.production.domain.ProductRequestKind.REPEATED) {
                        continue;
                    }
                    if (!result.containsKey(item.sourceOrderId())) {
                        continue;
                    }
                    docs.computeIfAbsent(
                                    item.sourceOrderId(), ignored -> new java.util.LinkedHashSet<>())
                            .add(requirement.requirementId());
                }
            }
            for (Map.Entry<SourceOrderId, java.util.Set<MaterialRequirementId>> entry :
                    docs.entrySet()) {
                result.put(entry.getKey(), (long) entry.getValue().size());
            }
            return result;
        }

        @Override
        public List<MaterialRequirement> findByIds(Collection<MaterialRequirementId> ids) {
            return ids.stream().map(store::get).filter(java.util.Objects::nonNull).toList();
        }

        @Override
        public List<MaterialRequirement> findBySourceOrderItemIds(
                Collection<SourceOrderItemId> itemIds) {
            Set<SourceOrderItemId> wanted = Set.copyOf(itemIds);
            return store.values().stream()
                    .filter(
                            requirement ->
                                    requirement.sourceItems().stream()
                                            .anyMatch(
                                                    item ->
                                                            wanted.contains(
                                                                    item.sourceOrderItemId())))
                    .toList();
        }

        @Override
        public List<MaterialRequirement> findDraftsNewestFirst() {
            return store.values().stream()
                    .filter(requirement -> requirement.status() == MaterialRequirementStatus.DRAFT)
                    .sorted(
                            (a, b) -> {
                                int byCreated = b.createdAt().compareTo(a.createdAt());
                                if (byCreated != 0) {
                                    return byCreated;
                                }
                                return b.requirementId()
                                        .value()
                                        .compareTo(a.requirementId().value());
                            })
                    .toList();
        }

        @Override
        public void deleteDraft(MaterialRequirementId id, long expectedVersion) {
            MaterialRequirement existing = store.get(id);
            if (existing == null || existing.version() != expectedVersion) {
                throw new MaterialRequirementOptimisticLockException(id, expectedVersion);
            }
            if (existing.status() != MaterialRequirementStatus.DRAFT) {
                throw new MaterialRequirementNotDeletableException(
                        id,
                        "Material requirement can be deleted only in DRAFT status, was "
                                + existing.status());
            }
            store.remove(id);
        }
    }

    private static final class TrackingSpecificationQuery implements OrderSpecificationQueryPort {
        Optional<ResolvedSpecification> byIdSpec = Optional.empty();
        Optional<ResolvedSpecification> currentForLaunchSpec = Optional.empty();
        java.util.function.Function<SpecificationId, Optional<ResolvedSpecification>> byIdResolver;
        final AtomicInteger resolveByIdCalls = new AtomicInteger();
        final AtomicInteger resolveCurrentCalls = new AtomicInteger();
        final List<SpecificationId> resolveByIdArgs = new CopyOnWriteArrayList<>();

        @Override
        public Optional<ResolvedSpecification> resolveCurrentForLaunch(
                SourceOrderItemId sourceOrderItemId) {
            resolveCurrentCalls.incrementAndGet();
            return currentForLaunchSpec;
        }

        @Override
        public Optional<ResolvedSpecification> resolveById(SpecificationId specificationId) {
            resolveByIdCalls.incrementAndGet();
            resolveByIdArgs.add(specificationId);
            if (byIdResolver != null) {
                return byIdResolver.apply(specificationId);
            }
            return byIdSpec;
        }
    }

    private static final class TrackingWarehouseQuery implements WarehouseReferenceQueryPort {
        List<WarehouseReferenceEntry> warehouses = List.of();
        List<MaterialReferenceEntry> materialReferences = List.of();
        final AtomicInteger getWarehouseCalls = new AtomicInteger();
        final AtomicInteger findMaterialReferencesCalls = new AtomicInteger();
        final AtomicInteger availableQuantityCalls = new AtomicInteger();

        @Override
        public Optional<WarehouseReferenceEntry> getWarehouse(UUID warehouseId) {
            getWarehouseCalls.incrementAndGet();
            return warehouses.stream()
                    .filter(entry -> entry.warehouseId().equals(warehouseId))
                    .findFirst();
        }

        @Override
        public Optional<WarehouseReferenceEntry> findProductionWarehouse() {
            return Optional.empty();
        }

        @Override
        public List<MaterialReferenceEntry> findMaterialReferencesByIdentity(
                String article, String color, String unitOfMeasure) {
            findMaterialReferencesCalls.incrementAndGet();
            String colorKey = color == null ? "" : color.trim();
            return materialReferences.stream()
                    .filter(
                            entry ->
                                    entry.article().equals(article)
                                            && entry.color().trim().equals(colorKey)
                                            && com.tmp.warehouse.api.UnitOfMeasureKeys.equalForKey(
                                                    entry.unitOfMeasure(), unitOfMeasure))
                    .toList();
        }

        @Override
        public java.util.Map<UUID, MaterialReferenceEntry> getMaterialReferencesByIds(
                java.util.Collection<UUID> materialReferenceIds) {
            if (materialReferenceIds == null || materialReferenceIds.isEmpty()) {
                return java.util.Map.of();
            }
            java.util.Map<UUID, MaterialReferenceEntry> result = new java.util.LinkedHashMap<>();
            for (UUID id : materialReferenceIds) {
                if (id == null) {
                    continue;
                }
                materialReferences.stream()
                        .filter(entry -> entry.materialReferenceId().equals(id))
                        .findFirst()
                        .ifPresent(entry -> result.put(id, entry));
            }
            return java.util.Map.copyOf(result);
        }
    }
}
