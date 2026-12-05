package com.redsaludandina.insights.internal.infrastructure.persistence;

import com.redsaludandina.insights.internal.application.port.UsageIndicatorRepository;
import com.redsaludandina.insights.internal.domain.analytics.UsageIndicator;
import java.time.YearMonth;
import java.util.Optional;

/**
 * Adaptador de escritura del puerto UsageIndicatorRepository (tabla insights.usage_indicator, una fila por
 * centro y mes). Lo usa IndicatorProjection.
 */
public final class JpaUsageIndicatorRepository implements UsageIndicatorRepository {

    private final UsageIndicatorJpaRepository jpa;

    public JpaUsageIndicatorRepository(UsageIndicatorJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<UsageIndicator> find(String centerId, YearMonth period) {
        return jpa.findById(UsageIndicatorEntity.idOf(centerId, period.toString())).map(UsageIndicatorEntity::toDomain);
    }

    @Override
    public void save(UsageIndicator indicator) {
        jpa.save(UsageIndicatorEntity.fromDomain(indicator));
    }
}
