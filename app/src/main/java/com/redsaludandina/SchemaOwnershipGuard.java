package com.redsaludandina;

import java.util.Locale;
import java.util.Set;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.EnvironmentAware;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Flyway es el único dueño del esquema: cada módulo lo versiona en {@code db/migration/<modulo>}. Si alguien
 * activa {@code ddl-auto} (por ejemplo con SPRING_JPA_HIBERNATE_DDL_AUTO=update en la tarea ECS), Hibernate
 * reescribe las columnas según las entidades: en Aurora convirtió todo String a varchar(255) y rompió los TEXT
 * del outbox y de la historia clínica. Este guardián impide arrancar en ese caso.
 *
 * Solo se permiten {@code none} y {@code validate}, que no modifican el esquema. Es un BeanFactoryPostProcessor
 * para comprobarlo antes de crear cualquier bean: si esperara al EntityManagerFactory, Hibernate ya habría
 * alterado las tablas.
 */
@Component
class SchemaOwnershipGuard implements BeanFactoryPostProcessor, EnvironmentAware {

    static final String DDL_AUTO = "spring.jpa.hibernate.ddl-auto";
    static final String HBM2DDL_AUTO = "spring.jpa.properties.hibernate.hbm2ddl.auto";
    private static final Set<String> READ_ONLY = Set.of("none", "validate");

    private Environment environment;

    @Override
    public void setEnvironment(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) {
        verify();
    }

    void verify() {
        requireReadOnly(DDL_AUTO);
        requireReadOnly(HBM2DDL_AUTO);
    }

    private void requireReadOnly(String property) {
        String value = environment.getProperty(property, "none").strip().toLowerCase(Locale.ROOT);
        if (!READ_ONLY.contains(value)) {
            throw new IllegalStateException(property + "=" + value + " no está permitido: el esquema lo administra"
                    + " Flyway. Quita esa configuración (o la variable de entorno equivalente).");
        }
    }
}
