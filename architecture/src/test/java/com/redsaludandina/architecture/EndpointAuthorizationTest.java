package com.redsaludandina.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.FileSystemResource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Acceso por grupo de Cognito: cada endpoint declara qué grupos lo usan y solo puede nombrar grupos que
 * existen en el pool. Así un endpoint nuevo no queda abierto por olvido, ni cerrado por un grupo mal escrito.
 *
 * Los grupos son los actores del caso de negocio y se leen del catálogo del aprovisionador
 * (tools/cognito-provisioner/src/main/resources/application.yml), la misma fuente con la que se crean en el
 * pool: no hay una segunda lista que mantener.
 */
class EndpointAuthorizationTest {

    private static final Path PROVISIONER_CATALOG = Path.of("../tools/cognito-provisioner/src/main/resources/application.yml");

    private static final Set<String> COGNITO_GROUPS = cognitoGroups();

    private static final List<Class<? extends java.lang.annotation.Annotation>> MAPPINGS = List.of(GetMapping.class,
            PostMapping.class, PutMapping.class, PatchMapping.class, DeleteMapping.class, RequestMapping.class);

    private static final Pattern GROUP = Pattern.compile("'GROUP_([^']+)'");

    @Test
    @DisplayName("Todo endpoint REST declara con @PreAuthorize quién puede usarlo")
    void everyEndpointDeclaresItsGroups() {
        methods().that().areDeclaredInClassesThat().areAnnotatedWith(RestController.class)
                .and().arePublic().or().arePackagePrivate()
                .should(beAnEndpointWithPreAuthorizeOrNotAnEndpoint())
                .check(Modules.classes());
    }

    @Test
    @DisplayName("@PreAuthorize solo nombra grupos que existen en Cognito")
    void preAuthorizeOnlyNamesExistingGroups() {
        List<String> unknown = Modules.classes().stream()
                .flatMap(type -> type.getMethods().stream())
                .filter(method -> method.isAnnotatedWith(PreAuthorize.class))
                .flatMap(method -> groupsIn(method.getAnnotationOfType(PreAuthorize.class).value()).stream()
                        .filter(group -> !COGNITO_GROUPS.contains(group))
                        .map(group -> method.getFullName() + " -> " + group))
                .toList();

        assertThat(unknown).as("Grupos que no existen en el pool de Cognito").isEmpty();
    }

    private static ArchCondition<JavaMethod> beAnEndpointWithPreAuthorizeOrNotAnEndpoint() {
        return new ArchCondition<>("declarar @PreAuthorize si es un endpoint") {
            @Override
            public void check(JavaMethod method, ConditionEvents events) {
                boolean endpoint = MAPPINGS.stream().anyMatch(method::isAnnotatedWith);
                if (endpoint && !method.isAnnotatedWith(PreAuthorize.class)) {
                    events.add(SimpleConditionEvent.violated(method, method.getFullName() + " no declara @PreAuthorize"));
                }
            }
        };
    }

    @Test
    @DisplayName("El catálogo de Cognito declara los grupos")
    void theCatalogDeclaresGroups() {
        assertThat(COGNITO_GROUPS).contains("medicos-rurales", "especialistas", "auditores");
    }

    private static Set<String> cognitoGroups() {
        try {
            StandardEnvironment environment = new StandardEnvironment();
            new YamlPropertySourceLoader().load("catalog", new FileSystemResource(PROVISIONER_CATALOG))
                    .forEach(environment.getPropertySources()::addLast);
            Set<String> groups = new HashSet<>();
            for (int index = 0; environment.containsProperty("provisioner.groups[" + index + "].name"); index++) {
                groups.add(environment.getProperty("provisioner.groups[" + index + "].name"));
            }
            return Set.copyOf(groups);
        } catch (IOException failure) {
            throw new UncheckedIOException("No se pudo leer el catálogo de Cognito", failure);
        }
    }

    private static List<String> groupsIn(String expression) {
        Matcher matcher = GROUP.matcher(expression);
        return matcher.results().map(result -> result.group(1)).toList();
    }
}
