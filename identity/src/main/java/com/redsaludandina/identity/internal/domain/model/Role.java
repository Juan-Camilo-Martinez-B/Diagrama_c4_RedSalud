package com.redsaludandina.identity.internal.domain.model;

/**
 * Rol del usuario. Cada rol sabe qué atributos exige y cómo decide el acceso a un recurso clínico
 * (Caso §5: autorización por rol Y atributo).
 *
 * <ul>
 *   <li>Paciente: solo su propia historia.</li>
 *   <li>Médico rural: recursos de SU centro y de pacientes con los que tiene relación de atención.</li>
 *   <li>Especialista: recursos de su especialidad (si el recurso exige una) y de pacientes relacionados.</li>
 *   <li>Gestor de red: opera la red (agenda, interconsultas, indicadores; Caso RF-07 y RF-10), sin acceso
 *   clínico.</li>
 *   <li>Auditor: revisa quién vio qué (Caso RF-08), sin acceso clínico.</li>
 *   <li>Administrativo: nunca accede a datos clínicos.</li>
 * </ul>
 * Toda denegación queda auditada; los roles sin acceso clínico explican por qué en la razón.
 *
 * Patrón: Strategy implementado con enum (cada constante sobreescribe {@code evaluate}). Evita un switch
 * por rol y mantiene la complejidad ciclomática bajo el límite de Checkstyle (5). Probado en RoleTest.
 */
public enum Role {

    PATIENT {
        @Override
        boolean acceptsAttributes(AccessAttributes attributes) {
            return true;
        }

        @Override
        AccessDecision evaluate(User user, ClinicalResource resource) {
            return user.id().equals(resource.patientId())
                    ? AccessDecision.allow("Es su propia historia clínica")
                    : AccessDecision.deny("Un paciente solo accede a su propia historia clínica");
        }
    },

    RURAL_DOCTOR {
        @Override
        boolean acceptsAttributes(AccessAttributes attributes) {
            return attributes.center().isPresent();
        }

        @Override
        AccessDecision evaluate(User user, ClinicalResource resource) {
            return user.attributes().belongsTo(resource.centerId())
                    ? requireRelation(user, resource)
                    : AccessDecision.deny("El recurso es de otro centro");
        }
    },

    SPECIALIST {
        @Override
        boolean acceptsAttributes(AccessAttributes attributes) {
            return attributes.declaredSpecialty().isPresent();
        }

        @Override
        AccessDecision evaluate(User user, ClinicalResource resource) {
            return user.attributes().coversSpecialty(resource.requiredSpecialty())
                    ? requireRelation(user, resource)
                    : AccessDecision.deny("El recurso es de otra especialidad");
        }
    },

    NETWORK_MANAGER {
        @Override
        boolean acceptsAttributes(AccessAttributes attributes) {
            return true;
        }

        @Override
        AccessDecision evaluate(User user, ClinicalResource resource) {
            return AccessDecision.deny("Un gestor de red opera la red y no tiene acceso clínico");
        }
    },

    AUDITOR {
        @Override
        boolean acceptsAttributes(AccessAttributes attributes) {
            return true;
        }

        @Override
        AccessDecision evaluate(User user, ClinicalResource resource) {
            return AccessDecision.deny("Un auditor revisa el registro de accesos, no los datos clínicos");
        }
    },

    ADMINISTRATOR {
        @Override
        boolean acceptsAttributes(AccessAttributes attributes) {
            return true;
        }

        @Override
        AccessDecision evaluate(User user, ClinicalResource resource) {
            return AccessDecision.deny("Un rol administrativo no tiene acceso clínico");
        }
    };

    /**
     * Invariante del perfil: qué atributos son obligatorios para el rol (lo usa el constructor de User).
     */
    abstract boolean acceptsAttributes(AccessAttributes attributes);

    /**
     * Regla de acceso del rol sobre un recurso clínico. Siempre devuelve una razón.
     */
    abstract AccessDecision evaluate(User user, ClinicalResource resource);

    /**
     * Regla común a médico rural y especialista: debe existir relación de atención con el paciente.
     */
    private static AccessDecision requireRelation(User user, ClinicalResource resource) {
        return user.attributes().isRelatedTo(resource.patientId())
                ? AccessDecision.allow("Tiene relación de atención con el paciente")
                : AccessDecision.deny("No tiene relación de atención con el paciente");
    }
}
