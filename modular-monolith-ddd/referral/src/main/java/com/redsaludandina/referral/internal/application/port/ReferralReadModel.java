package com.redsaludandina.referral.internal.application.port;

import com.redsaludandina.referral.internal.application.query.PendingReferralView;
import java.util.List;

/** Lado de lectura de Interconsulta (puerto de salida). */
public interface ReferralReadModel {

    List<PendingReferralView> withPendingAlerts(String centerId);
}
