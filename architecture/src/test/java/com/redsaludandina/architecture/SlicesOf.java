package com.redsaludandina.architecture;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import java.util.List;

/**
 * Predicados de ArchUnit sobre los paquetes de cada servicio.
 *
 * Lo usa CqrsAndHexagonalTest#servicesOnlyMeetThroughThePublishedContract.
 */
final class SlicesOf {

    private static final String BASE = "com.redsaludandina.";
    private static final List<String> CONTEXTS =
            List.of("identity", "scheduling", "episode", "prescription", "referral", "legacy", "insights");
    /** Único contrato Java que un servicio puede usar de otro: el cliente HTTP de Identidad. */
    private static final String PUBLISHED_CONTRACT = BASE + "identity.api.client";

    private SlicesOf() {
    }

    static DescribedPredicate<JavaClass> anotherServiceExceptItsContract(String context) {
        return DescribedPredicate.describe("clases de otro servicio, fuera de su contrato publicado",
                type -> belongsToAnotherService(type.getPackageName(), context)
                        && !type.getPackageName().startsWith(PUBLISHED_CONTRACT));
    }

    private static boolean belongsToAnotherService(String packageName, String context) {
        return CONTEXTS.stream().filter(other -> !other.equals(context))
                .anyMatch(other -> packageName.startsWith(BASE + other + "."));
    }
}
