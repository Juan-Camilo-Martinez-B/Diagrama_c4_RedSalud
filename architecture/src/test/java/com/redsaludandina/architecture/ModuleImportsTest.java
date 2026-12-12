package com.redsaludandina.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModule;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Revisa los {@code import} del código fuente de cada módulo contra el modelo de Spring Modulith.
 *
 * Cada import se resuelve al MÓDULO dueño del tipo importado, no a un paquete: si cruza a otro módulo, el
 * tipo debe estar en una interfaz con nombre que el módulo de origen declaró en su
 * {@code allowedDependencies}. Complementa a ModularityTest, que trabaja sobre bytecode: el compilador copia
 * las constantes ({@code static final}) en quien las usa, así que un {@code import static} de una
 * constante de otro módulo no deja rastro en el bytecode, pero sí en el código fuente. También prohíbe los
 * comodines ({@code .*}) hacia otro módulo, porque esconden qué tipos se usan.
 */
class ModuleImportsTest {

    private static final Pattern PACKAGE = Pattern.compile("^package\\s+([\\w.]+)\\s*;", Pattern.MULTILINE);
    private static final Pattern IMPORT = Pattern.compile(
            "^import\\s+(?:static\\s+)?(" + Pattern.quote(Modules.BASE_PACKAGE) + "\\.[\\w.]+?)(\\.\\*)?\\s*;",
            Pattern.MULTILINE);

    /** Surefire ejecuta las pruebas desde la carpeta del módulo architecture; los demás módulos son hermanos. */
    private static final Path REPOSITORY_ROOT = Path.of("..").toAbsolutePath().normalize();

    private static final ApplicationModules MODULES = Modules.all();
    private static final List<SourceImport> IMPORTS = readImports();

    @Test
    @DisplayName("Se leen los imports de los ocho módulos")
    void readsTheSourcesOfEveryModule() {
        Set<String> modulesWithSources = IMPORTS.stream().map(SourceImport::sourceModule)
                .map(ApplicationModule::getName).collect(Collectors.toSet());
        Set<String> expected = MODULES.stream().map(ApplicationModule::getName).collect(Collectors.toSet());

        assertThat(modulesWithSources).containsExactlyInAnyOrderElementsOf(expected);
    }

    @Test
    @DisplayName("Los imports solo cruzan a otro módulo por una interfaz con nombre declarada")
    void importsCrossModulesOnlyThroughDeclaredInterfaces() {
        List<String> violations = IMPORTS.stream()
                .filter(sourceImport -> !sourceImport.wildcard())
                .map(ModuleImportsTest::violationOf)
                .flatMap(Optional::stream)
                .toList();

        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("No hay imports con comodín hacia otro módulo")
    void noWildcardImportsAcrossModules() {
        List<String> violations = IMPORTS.stream()
                .filter(SourceImport::wildcard)
                .filter(sourceImport -> !MODULES.getModuleForPackage(sourceImport.target())
                        .map(sourceImport.sourceModule()::equals).orElse(false))
                .map(sourceImport -> sourceImport.describe("importa con comodín " + sourceImport.target() + ".*"))
                .toList();

        assertThat(violations).isEmpty();
    }

    private static Optional<String> violationOf(SourceImport sourceImport) {
        String typeName = topLevelTypeOf(sourceImport.target());
        Optional<ApplicationModule> target = MODULES.getModuleByType(typeName);
        if (target.isEmpty()) {
            return Optional.of(sourceImport.describe("importa " + typeName + ", que no pertenece a ningún módulo"));
        }
        if (target.get().equals(sourceImport.sourceModule()) || isAllowed(sourceImport.sourceModule(), target.get(),
                typeName)) {
            return Optional.empty();
        }
        return Optional.of(sourceImport.describe("importa " + typeName + " del módulo " + target.get().getName()
                + " sin declararlo en allowedDependencies"));
    }

    private static boolean isAllowed(ApplicationModule source, ApplicationModule target, String typeName) {
        return target.getType(typeName)
                .map(type -> source.getAllowedDependencies(MODULES).stream()
                        .anyMatch(allowed -> allowed.getTargetModule().equals(target)
                                && allowed.getTargetNamedInterface().contains(type)))
                .orElse(false);
    }

    /**
     * Nombre de la clase de primer nivel de un import: corta en el primer segmento que empieza en mayúscula,
     * así sirve para clases anidadas ({@code a.b.Outer.Inner}) y para imports estáticos ({@code a.b.Type.CONST}).
     */
    private static String topLevelTypeOf(String importedName) {
        StringBuilder typeName = new StringBuilder();
        for (String segment : importedName.split("\\.")) {
            typeName.append(typeName.isEmpty() ? "" : ".").append(segment);
            if (Character.isUpperCase(segment.charAt(0))) {
                break;
            }
        }
        return typeName.toString();
    }

    private static List<SourceImport> readImports() {
        try (Stream<Path> mavenModules = Files.list(REPOSITORY_ROOT)) {
            return mavenModules.map(directory -> directory.resolve("src/main/java"))
                    .filter(Files::isDirectory)
                    .flatMap(ModuleImportsTest::javaFilesIn)
                    .flatMap(ModuleImportsTest::importsOf)
                    .toList();
        } catch (IOException failure) {
            throw new UncheckedIOException("No se pudo leer el código fuente de los módulos", failure);
        }
    }

    private static Stream<Path> javaFilesIn(Path sourceRoot) {
        try (Stream<Path> files = Files.walk(sourceRoot)) {
            return files.filter(file -> file.toString().endsWith(".java")).toList().stream();
        } catch (IOException failure) {
            throw new UncheckedIOException("No se pudo recorrer " + sourceRoot, failure);
        }
    }

    /** Los archivos fuera de todo módulo (la raíz de composición de app) no tienen límites que revisar. */
    private static Stream<SourceImport> importsOf(Path file) {
        String source = read(file);
        Matcher packageMatcher = PACKAGE.matcher(source);
        Optional<ApplicationModule> sourceModule = packageMatcher.find()
                ? MODULES.getModuleForPackage(packageMatcher.group(1)) : Optional.empty();
        if (sourceModule.isEmpty()) {
            return Stream.empty();
        }
        return IMPORT.matcher(source).results().map(match -> new SourceImport(REPOSITORY_ROOT.relativize(file),
                sourceModule.get(), match.group(1), match.group(2) != null));
    }

    private static String read(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException failure) {
            throw new UncheckedIOException("No se pudo leer " + file, failure);
        }
    }

    /** Un import de com.redsaludandina encontrado en un archivo fuente, con el módulo al que pertenece el archivo. */
    private record SourceImport(Path file, ApplicationModule sourceModule, String target, boolean wildcard) {

        String describe(String problem) {
            return file + " (módulo " + sourceModule.getName() + ") " + problem;
        }
    }
}
