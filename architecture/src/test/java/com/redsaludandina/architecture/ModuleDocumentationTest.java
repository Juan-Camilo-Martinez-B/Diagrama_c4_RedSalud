package com.redsaludandina.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.docs.Documenter;
import org.springframework.modulith.docs.Documenter.DiagramOptions;
import org.springframework.modulith.docs.Documenter.DiagramOptions.DiagramStyle;
import org.springframework.modulith.docs.Documenter.Options;

/**
 * Genera la documentación de los módulos a partir del código y la guarda en docs/modulith.
 *
 * Produce el diagrama C4 de componentes de todos los módulos y uno por módulo (PlantUML), el canvas de
 * cada módulo (AsciiDoc: API expuesta, beans, eventos publicados y escuchados) y un documento que los
 * agrupa. Como sale del mismo modelo que verifica ModularityTest, los diagramas no se desactualizan: si
 * cambian los límites, el archivo cambia y el cambio queda visible en el pull request.
 */
class ModuleDocumentationTest {

    /** Surefire ejecuta las pruebas desde la carpeta del módulo architecture. */
    private static final Path OUTPUT_FOLDER = Path.of("..", "docs", "modulith").toAbsolutePath().normalize();

    @Test
    @DisplayName("Genera los diagramas C4 y los canvas de los módulos en docs/modulith")
    void writesModuleDocumentation() {
        DiagramOptions diagrams = DiagramOptions.defaults().withStyle(DiagramStyle.C4);

        new Documenter(Modules.all(), Options.defaults().withOutputFolder(OUTPUT_FOLDER.toString()))
                .writeModulesAsPlantUml(diagrams)
                .writeIndividualModulesAsPlantUml(diagrams)
                .writeModuleCanvases()
                .writeAggregatingDocument(diagrams, Documenter.CanvasOptions.defaults());

        assertThat(OUTPUT_FOLDER.resolve("components.puml")).exists();
    }
}
