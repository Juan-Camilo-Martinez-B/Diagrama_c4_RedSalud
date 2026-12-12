package com.redsaludandina.identity.internal.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.redsaludandina.identity.internal.domain.service.AccessPolicy;
import com.redsaludandina.shared.domain.BusinessRuleException;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Pruebas unitarias del dominio de autorización (sin Spring ni base de datos): una por rol, más el caso
 * "usuario sin perfil" y la invariante de atributos obligatorios.
 */
class RoleTest {

    private static final ClinicalResource EPISODE = new ClinicalResource("episode/1", "pac-1", "centro-a", null);
    private static final AccessPolicy POLICY = new AccessPolicy();

    private static boolean allowed(User user, ClinicalResource resource) {
        return POLICY.evaluate(Optional.of(user), resource).allowed();
    }

    @Test
    void aPatientOnlySeesTheirOwnHistory() {
        assertThat(allowed(new User("pac-1", Role.PATIENT, new AccessAttributes(null, null, Set.of())), EPISODE)).isTrue();
        assertThat(allowed(new User("pac-2", Role.PATIENT, new AccessAttributes(null, null, Set.of())), EPISODE)).isFalse();
    }

    @Test
    void aRuralDoctorNeedsTheSameCenterAndARelationWithThePatient() {
        User related = new User("med-1", Role.RURAL_DOCTOR, new AccessAttributes("centro-a", null, Set.of("pac-1")));
        User otherCenter = new User("med-2", Role.RURAL_DOCTOR, new AccessAttributes("centro-b", null, Set.of("pac-1")));
        User unrelated = new User("med-3", Role.RURAL_DOCTOR, new AccessAttributes("centro-a", null, Set.of()));

        assertThat(allowed(related, EPISODE)).isTrue();
        assertThat(allowed(otherCenter, EPISODE)).isFalse();
        assertThat(allowed(unrelated, EPISODE)).isFalse();
    }

    @Test
    void aSpecialistNeedsTheRequiredSpecialty() {
        User cardiologist = new User("esp-1", Role.SPECIALIST, new AccessAttributes(null, "Cardiología", Set.of("pac-1")));
        ClinicalResource dermatology = new ClinicalResource("episode/1", "pac-1", "centro-a", "Dermatología");

        assertThat(allowed(cardiologist, EPISODE)).isTrue();
        assertThat(allowed(cardiologist, dermatology)).isFalse();
    }

    @Test
    void anAdministratorNeverReadsClinicalData() {
        User admin = new User("admin-1", Role.ADMINISTRATOR, new AccessAttributes(null, null, Set.of()));

        assertThat(allowed(admin, EPISODE)).isFalse();
        assertThat(POLICY.evaluate(Optional.of(admin), EPISODE).reason()).contains("administrativo");
    }

    @Test
    void networkManagersAndAuditorsNeverReadClinicalData() {
        User manager = new User("ges-1", Role.NETWORK_MANAGER, new AccessAttributes(null, null, Set.of()));
        User auditor = new User("aud-1", Role.AUDITOR, new AccessAttributes(null, null, Set.of()));

        assertThat(allowed(manager, EPISODE)).isFalse();
        assertThat(POLICY.evaluate(Optional.of(manager), EPISODE).reason()).contains("gestor de red");
        assertThat(allowed(auditor, EPISODE)).isFalse();
        assertThat(POLICY.evaluate(Optional.of(auditor), EPISODE).reason()).contains("auditor");
    }

    @Test
    void aUserWithoutProfileIsDeniedAndIncompleteProfilesAreInvalid() {
        assertThat(POLICY.evaluate(Optional.empty(), EPISODE).allowed()).isFalse();
        assertThatThrownBy(() -> new User("med-9", Role.RURAL_DOCTOR, new AccessAttributes(null, null, Set.of())))
                .isInstanceOf(BusinessRuleException.class);
    }
}
