package com.redsaludandina;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** Recorrido completo de una cuenta por HTTP, con la base real (H2) y las cuentas locales en memoria. */
@SpringBootTest
@ActiveProfiles("local")
class AccountApiTest {

    private static final String LOCAL_CODE = "000000";

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void signUpConfirmLoginRefreshAndLogout() throws Exception {
        String id = signUp("ana@example.com", "Clave-segura-2026");
        login("ana@example.com", "Clave-segura-2026").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        send("/auth/sign-up/" + id + "/confirmation", "{\"code\": \"111111\"}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_CODE"));

        confirm(id).andExpect(status().isNoContent());
        confirm(id).andExpect(status().isNoContent());

        String session = login("ANA@example.com", "Clave-segura-2026").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = "{\"refreshToken\": \"" + JsonPath.read(session, "$.refreshToken") + "\"}";
        send("/auth/refresh", token).andExpect(status().isOk()).andExpect(jsonPath("$.accessToken").isNotEmpty());
        send("/auth/logout", token).andExpect(status().isNoContent());
        send("/auth/refresh", token).andExpect(status().isUnauthorized());
    }

    @Test
    void theSameEmailAnswersTheSameAndThePasswordCanBeRecovered() throws Exception {
        confirm(signUp("luis@example.com", "Clave-segura-2026")).andExpect(status().isNoContent());
        confirm(signUp("luis@example.com", "Clave-segura-2026")).andExpect(status().isConflict());

        send("/auth/password-recovery", "{\"email\": \"luis@example.com\"}").andExpect(status().isAccepted());
        send("/auth/password-recovery", "{\"email\": \"nadie@example.com\"}").andExpect(status().isAccepted());
        send("/auth/password-reset", """
                {"email": "luis@example.com", "code": "000000", "newPassword": "Clave-nueva-2026"}
                """).andExpect(status().isNoContent());

        login("luis@example.com", "Clave-segura-2026").andExpect(status().isUnauthorized());
        login("luis@example.com", "Clave-nueva-2026").andExpect(status().isOk());
    }

    @Test
    void aUserCannotAskAboutAnother() throws Exception {
        String body = """
                {"userId": "med-1", "resource": "EPISODE", "patientId": "pac-1", "centerId": "centro-a"}
                """;
        mvc.perform(post("/api/access-checks").header("X-User-Id", "pac-2").contentType(MediaType.APPLICATION_JSON)
                .content(body)).andExpect(status().isForbidden());
        mvc.perform(post("/api/access-checks").header("X-User-Id", "med-1").contentType(MediaType.APPLICATION_JSON)
                .content(body)).andExpect(status().isNoContent());
    }

    private String signUp(String email, String password) throws Exception {
        return JsonPath.read(send("/auth/sign-up", credentials("email", email, password))
                .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString(), "$.signUpId");
    }

    private ResultActions confirm(String id) throws Exception {
        return send("/auth/sign-up/" + id + "/confirmation", "{\"code\": \"" + LOCAL_CODE + "\"}");
    }

    private ResultActions login(String user, String password) throws Exception {
        return send("/auth/login", credentials("user", user, password));
    }

    private static String credentials(String field, String value, String password) {
        return "{\"%s\": \"%s\", \"password\": \"%s\"}".formatted(field, value, password);
    }

    private ResultActions send(String path, String body) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
