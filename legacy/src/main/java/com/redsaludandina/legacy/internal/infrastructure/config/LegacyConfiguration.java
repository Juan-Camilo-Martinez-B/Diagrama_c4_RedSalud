package com.redsaludandina.legacy.internal.infrastructure.config;

import com.redsaludandina.identity.api.client.AccessChecker;
import com.redsaludandina.identity.api.client.HttpAccessChecker;
import com.redsaludandina.shared.infrastructure.web.BearerTokens;
import com.redsaludandina.legacy.internal.application.command.RecordHistoryReadHandler;
import com.redsaludandina.legacy.internal.application.command.RefreshClinicalHistoryHandler;
import com.redsaludandina.legacy.internal.application.port.HistoryReadModelReader;
import com.redsaludandina.legacy.internal.application.port.HistoryReadModelWriter;
import com.redsaludandina.legacy.internal.application.port.LegacyHistorySource;
import com.redsaludandina.legacy.internal.application.query.GetClinicalHistoryHandler;
import com.redsaludandina.legacy.internal.infrastructure.persistence.LegacyOutboxRecord;
import com.redsaludandina.legacy.internal.infrastructure.persistence.LegacyOutboxRepository;
import com.redsaludandina.shared.application.UnitOfWork;
import com.redsaludandina.shared.application.messaging.EventBusPort;
import com.redsaludandina.shared.application.messaging.OutboxPort;
import com.redsaludandina.shared.application.messaging.OutboxRecorder;
import com.redsaludandina.shared.application.messaging.OutboxRelay;
import com.redsaludandina.shared.infrastructure.messaging.EventSerializer;
import com.redsaludandina.shared.infrastructure.persistence.outbox.JpaOutbox;
import java.time.Clock;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Cableado de los casos de uso de Integración con el legado; recibe solo PUERTOS de la ACL.
 *
 * Composition Root de los casos de uso de legacy: recibe los puertos que publica AclConfiguration, el
 * cliente de identity (HttpAccessChecker) y el outbox del contexto (ClinicalRead).
 */
@Configuration
public class LegacyConfiguration {

    static final String CONTEXT = "legacy";

    /**
     * El cliente de identity no se publica como bean: en el monolito (módulo app) legacy y episode viven en el
     * mismo contexto de Spring y dos beans "accessChecker" chocarían.
     */
    @Bean
    RecordHistoryReadHandler recordHistoryReadHandler(@Value("${redsalud.identity.base-url}") String identityBaseUrl,
                                                      LegacyOutboxRepository outbox, EventSerializer serializer,
                                                      UnitOfWork unitOfWork, Clock clock) {
        AccessChecker accessChecker = new HttpAccessChecker(identityBaseUrl, BearerTokens::current);
        return new RecordHistoryReadHandler(accessChecker, unitOfWork,
                new OutboxRecorder(CONTEXT, outbox(outbox, serializer), clock), clock);
    }

    @Bean
    RefreshClinicalHistoryHandler refreshClinicalHistoryHandler(HistoryReadModelWriter readModel,
                                                                LegacyHistorySource legacy, Clock clock,
                                                                @Value("${redsalud.legacy.ttl:PT24H}") Duration ttl) {
        return new RefreshClinicalHistoryHandler(readModel, legacy, ttl, clock);
    }

    @Bean
    GetClinicalHistoryHandler getClinicalHistoryHandler(HistoryReadModelReader readModel, Clock clock) {
        return new GetClinicalHistoryHandler(readModel, clock);
    }

    @Bean
    OutboxRelay legacyOutboxRelay(LegacyOutboxRepository outbox, EventSerializer serializer, EventBusPort bus,
                                  Clock clock) {
        return new OutboxRelay(outbox(outbox, serializer), bus, clock);
    }

    private static OutboxPort outbox(LegacyOutboxRepository repository, EventSerializer serializer) {
        return new JpaOutbox<>(repository, LegacyOutboxRecord::new, serializer);
    }
}
