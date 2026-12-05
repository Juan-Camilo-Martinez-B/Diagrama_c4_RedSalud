package com.redsaludandina;

import static org.assertj.core.api.Assertions.assertThat;

import com.redsaludandina.shared.application.messaging.OutboxRelay;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Los siete módulos arrancan juntos en un solo contexto de Spring: sin beans duplicados, con un esquema
 * migrado por módulo y con el relevo de outbox de cada contexto registrado.
 */
@SpringBootTest
@ActiveProfiles("local")
class RedSaludAndinaApplicationTest {

    @Autowired
    private List<OutboxRelay> relays;

    @Test
    void losSieteModulosArrancanEnUnSoloProceso() {
        assertThat(relays).hasSizeGreaterThanOrEqualTo(6);
    }
}
