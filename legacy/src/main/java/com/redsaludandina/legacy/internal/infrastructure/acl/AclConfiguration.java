package com.redsaludandina.legacy.internal.infrastructure.acl;

import com.redsaludandina.legacy.internal.application.port.HistoryReadModelReader;
import com.redsaludandina.legacy.internal.application.port.HistoryReadModelWriter;
import com.redsaludandina.legacy.internal.application.port.LegacyHistorySource;
import com.redsaludandina.legacy.internal.infrastructure.acl.adapter.LegacyHistoryAdapter;
import com.redsaludandina.legacy.internal.infrastructure.acl.adapter.ResilientLegacyHistorySource;
import com.redsaludandina.legacy.internal.infrastructure.acl.readmodel.CachingHistoryReadModelReader;
import com.redsaludandina.legacy.internal.infrastructure.acl.readmodel.CachingHistoryReadModelWriter;
import com.redsaludandina.legacy.internal.infrastructure.acl.readmodel.InProcessSharedHistoryCache;
import com.redsaludandina.legacy.internal.infrastructure.acl.readmodel.SharedHistoryCache;
import com.redsaludandina.legacy.internal.infrastructure.acl.readmodel.TwoLevelHistoryCache;
import com.redsaludandina.legacy.internal.infrastructure.acl.client.db.LegacyDbClient;
import com.redsaludandina.legacy.internal.infrastructure.acl.client.soap.LegacySoapClient;
import com.redsaludandina.legacy.internal.infrastructure.acl.job.JobStateRepository;
import com.redsaludandina.legacy.internal.infrastructure.acl.job.NightlyMaterializationJob;
import com.redsaludandina.legacy.internal.infrastructure.acl.readmodel.HistoryReadModelJpaRepository;
import com.redsaludandina.legacy.internal.infrastructure.acl.readmodel.HistoryReadModelQueryRepository;
import com.redsaludandina.legacy.internal.infrastructure.acl.readmodel.JpaHistoryReadModelReader;
import com.redsaludandina.legacy.internal.infrastructure.acl.readmodel.JpaHistoryReadModelWriter;
import com.redsaludandina.legacy.internal.infrastructure.acl.translator.CanonicalTranslator;
import com.zaxxer.hikari.HikariDataSource;
import java.time.Clock;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;
import tools.jackson.databind.json.JsonMapper;

/**
 * Cableado de la capa anticorrupción. Hacia afuera solo publica PUERTOS del núcleo
 * ({@link LegacyHistorySource} y el modelo de lectura); sus clientes, su modelo y su traductor no
 * salen de aquí.
 *
 * Composición de la ACL (de afuera hacia adentro):
 * - LegacyDbClient: Hikari en modo SOLO LECTURA, pool de 5, timeout de 6 s.
 * - LegacyHistoryAdapter + CanonicalTranslator: consulta y traducción al modelo canónico.
 * - ResilientLegacyHistorySource: circuit breaker alrededor del adaptador (Decorator).
 * - TwoLevelHistoryCache: Caffeine local + SharedHistoryCache (ElastiCache en AWS).
 * - Caching*ReadModel*: Decorators que añaden caché a los adaptadores JPA del modelo de lectura.
 * - NightlyJobSchedule: job nocturno por SOAP, deshabilitado hasta que exista el WSDL.
 */
@Configuration
public class AclConfiguration {

    private static final Logger LOG = LoggerFactory.getLogger(AclConfiguration.class);
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Bean(destroyMethod = "close")
    LegacyDbClient legacyDbClient(@Value("${redsalud.legacy.db.url}") String url,
                                  @Value("${redsalud.legacy.db.user:}") String user,
                                  @Value("${redsalud.legacy.db.password:}") String password) {
        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setPoolName("legacy-read-only");
        dataSource.setJdbcUrl(url);
        dataSource.setUsername(user);
        dataSource.setPassword(password);
        dataSource.setReadOnly(true);
        dataSource.setMaximumPoolSize(5);
        dataSource.setConnectionTimeout(Duration.ofSeconds(LegacyDbClient.TIMEOUT_SECONDS).toMillis());
        return new LegacyDbClient(dataSource);
    }

    @Bean
    CanonicalTranslator canonicalTranslator() {
        return new CanonicalTranslator();
    }

    @Bean
    LegacyHistorySource legacyHistorySource(LegacyDbClient client, CanonicalTranslator translator) {
        return ResilientLegacyHistorySource.around(new LegacyHistoryAdapter(client, translator));
    }

    @Bean
    SharedHistoryCache sharedHistoryCache() {
        return new InProcessSharedHistoryCache();
    }

    @Bean
    TwoLevelHistoryCache historyCache(SharedHistoryCache shared) {
        return new TwoLevelHistoryCache(shared);
    }

    @Bean
    HistoryReadModelWriter historyReadModelWriter(HistoryReadModelJpaRepository jpa, TwoLevelHistoryCache cache) {
        return new CachingHistoryReadModelWriter(new JpaHistoryReadModelWriter(jpa, JSON), cache);
    }

    @Bean
    HistoryReadModelReader historyReadModelReader(HistoryReadModelQueryRepository queries, TwoLevelHistoryCache cache) {
        return new CachingHistoryReadModelReader(new JpaHistoryReadModelReader(queries, JSON), cache);
    }

    @Bean
    NightlyJobSchedule nightlyJobSchedule(ObjectProvider<LegacySoapClient> soap, CanonicalTranslator translator,
                                          HistoryReadModelWriter readModel, JobStateRepository state, Clock clock,
                                          @Value("${redsalud.legacy.ttl:PT24H}") Duration ttl,
                                          @Value("${redsalud.legacy.job.enabled:false}") boolean enabled) {
        return new NightlyJobSchedule(soap, enabled,
                client -> new NightlyMaterializationJob(client, translator, readModel, state, clock, ttl));
    }

    /** Dispara el job nocturno si está habilitado y existe el cliente SOAP (pendiente del WSDL). */
    public static class NightlyJobSchedule {

        private final ObjectProvider<LegacySoapClient> soap;
        private final boolean enabled;
        private final java.util.function.Function<LegacySoapClient, NightlyMaterializationJob> jobFactory;

        NightlyJobSchedule(ObjectProvider<LegacySoapClient> soap, boolean enabled,
                           java.util.function.Function<LegacySoapClient, NightlyMaterializationJob> jobFactory) {
            this.soap = soap;
            this.enabled = enabled;
            this.jobFactory = jobFactory;
        }

        /**
         * Cron configurable (redsalud.legacy.job.cron, 02:00 por defecto). No hace nada si el job está
         * deshabilitado o si no hay un bean LegacySoapClient.
         */
        @Scheduled(cron = "${redsalud.legacy.job.cron:0 0 2 * * *}")
        public void run() {
            LegacySoapClient client = soap.getIfAvailable();
            if (!enabled || client == null) {
                return;
            }
            LOG.info("Job nocturno del legado: {} historiales rematerializados", jobFactory.apply(client).run());
        }
    }
}
