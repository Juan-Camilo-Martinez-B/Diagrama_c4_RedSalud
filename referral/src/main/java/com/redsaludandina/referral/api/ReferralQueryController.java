package com.redsaludandina.referral.api;

import com.redsaludandina.referral.internal.application.query.ListPendingAlertsQuery;
import com.redsaludandina.referral.internal.application.query.PendingReferralView;
import com.redsaludandina.shared.application.cqrs.QueryHandler;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lado de lectura de Interconsulta: las alertas pendientes del centro.
 *
 * GET /referrals/alerts?centerId=... → ListPendingAlertsHandler → JpaReferralReadModel.
 */
@RestController
public class ReferralQueryController {

    private final QueryHandler<ListPendingAlertsQuery, List<PendingReferralView>> listPendingAlerts;

    public ReferralQueryController(QueryHandler<ListPendingAlertsQuery, List<PendingReferralView>> listPendingAlerts) {
        this.listPendingAlerts = listPendingAlerts;
    }

    @PreAuthorize("hasAnyAuthority('GROUP_gestores-red')")
    @GetMapping("/referrals/alerts")
    List<PendingReferralView> alerts(@RequestParam String centerId) {
        return listPendingAlerts.handle(new ListPendingAlertsQuery(centerId));
    }
}
