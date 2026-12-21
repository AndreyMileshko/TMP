package com.tmp.production.application;

import com.tmp.production.api.ProductionQueryApi;
import com.tmp.production.application.port.WarehouseReferenceQueryPort;
import com.tmp.production.application.port.WarehouseReferenceQueryPort.MaterialReferenceEntry;
import com.tmp.production.domain.ConsumedMaterialReferenceUnresolvedException;
import com.tmp.production.domain.PostedReleaseMaterialConsumptionAggregate;
import com.tmp.production.domain.SourceOrderId;
import com.tmp.production.domain.repository.ProductionReleaseRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Read-only aggregate of consumed materials from posted Production Releases (Production Spec §15.4).
 */
public final class ConsumedMaterialsQueryService {

    private final ProductionReleaseRepository releaseRepository;
    private final WarehouseReferenceQueryPort warehouseReferences;

    public ConsumedMaterialsQueryService(
            ProductionReleaseRepository releaseRepository,
            WarehouseReferenceQueryPort warehouseReferences) {
        this.releaseRepository = Objects.requireNonNull(releaseRepository, "releaseRepository");
        this.warehouseReferences =
                Objects.requireNonNull(warehouseReferences, "warehouseReferences");
    }

    public List<ProductionQueryApi.ConsumedMaterialLineView> listByOrder(SourceOrderId sourceOrderId) {
        Objects.requireNonNull(sourceOrderId, "sourceOrderId");
        List<PostedReleaseMaterialConsumptionAggregate> aggregates =
                releaseRepository.sumPostedActualQuantitiesByMaterial(sourceOrderId);
        if (aggregates.isEmpty()) {
            return List.of();
        }
        List<UUID> materialIds =
                aggregates.stream()
                        .map(a -> a.materialReferenceId().value())
                        .distinct()
                        .toList();
        Map<UUID, MaterialReferenceEntry> catalog =
                warehouseReferences.getMaterialReferencesByIds(materialIds);

        List<ProductionQueryApi.ConsumedMaterialLineView> lines = new ArrayList<>();
        for (PostedReleaseMaterialConsumptionAggregate aggregate : aggregates) {
            UUID materialId = aggregate.materialReferenceId().value();
            MaterialReferenceEntry reference = catalog.get(materialId);
            if (reference == null) {
                throw new ConsumedMaterialReferenceUnresolvedException(materialId);
            }
            BigDecimal consumed = aggregate.consumedQuantity();
            if (consumed.compareTo(BigDecimal.ZERO) == 0) {
                continue;
            }
            lines.add(
                    new ProductionQueryApi.ConsumedMaterialLineView(
                            materialId,
                            reference.article(),
                            reference.name(),
                            reference.color(),
                            reference.unitOfMeasure(),
                            consumed));
        }
        lines.sort(consumedMaterialsLineComparator());
        return List.copyOf(lines);
    }

    static Comparator<ProductionQueryApi.ConsumedMaterialLineView> consumedMaterialsLineComparator() {
        return Comparator.comparing(ProductionQueryApi.ConsumedMaterialLineView::article)
                .thenComparing(ProductionQueryApi.ConsumedMaterialLineView::color)
                .thenComparing(ProductionQueryApi.ConsumedMaterialLineView::unitOfMeasure)
                .thenComparing(ProductionQueryApi.ConsumedMaterialLineView::materialReferenceId);
    }
}