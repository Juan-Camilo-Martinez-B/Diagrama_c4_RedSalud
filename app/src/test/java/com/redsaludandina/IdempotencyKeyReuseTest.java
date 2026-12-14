package com.redsaludandina;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Reutilizar una Idempotency-Key con otro lote responde 422 (ADR-003). Se prueba con el monolito completo:
 * el advice de episode y el genérico de shared conviven, y solo aquí se ve cuál de los dos gana.
 */
@SpringBootTest
@ActiveProfiles("local")
class IdempotencyKeyReuseTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void aReusedKeyWithAnotherBatchAnswers422() throws Exception {
        mvc.perform(sync("01JZ0000000000000000000001")).andExpect(status().isCreated());

        mvc.perform(sync("01JZ0000000000000000000002"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));
    }

    private static MockHttpServletRequestBuilder sync(String episodeId) {
        return post("/episodes/sync").header("Idempotency-Key", "reused-key").header("X-User-Id", "med-1")
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"centerId": "centro-a", "items": [{"changeId": "c1", "aggregateId": "%1$s", "sequence": 1,
                         "type": "OPEN_EPISODE", "episodeId": "%1$s", "patientId": "pac-1"}]}
                        """.formatted(episodeId));
    }
}
