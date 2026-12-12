# ADR-005 — Límites por módulo con Spring Modulith

## Estado

Aceptado. Complementa al ADR-001.

## Contexto

Los siete contextos ya corren como un monolito modular (un JAR, un proceso). Los límites entre ellos se comprobaban con ArchUnit sobre **paquetes escritos a mano**: listas de contextos, de dominios y de API repetidas en cada prueba, y un predicado (`SlicesOf`) que decidía por prefijo de paquete si una clase era "de otro servicio". Ese enfoque tiene tres problemas:

- El mapa de contextos (quién puede hablar con quién) no estaba escrito en ningún lado del código; se deducía de las reglas.
- Un módulo nuevo quedaba fuera de las reglas hasta que alguien actualizara las listas.
- El núcleo compartido (`shared`) era abierto: cualquier módulo podía usar cualquier clase suya, incluida la configuración interna.

## Cómo lo resuelven en la industria

Revisamos cómo estructuran el monolito modular equipos que lo usan a escala:

- **Shopify** (Packwerk): cada componente expone una API pública y declara sus dependencias en un archivo por paquete; una herramienta estática corta el PR si un componente usa algo privado de otro o algo no declarado. En su retrospectiva concluyen que lo valioso son las **dependencias declaradas**, no volver público todo lo que alguien necesita.
- **Kamil Grzybek** (modular monolith con DDD): cada módulo es un contexto delimitado con su esquema; lo compartido se limita a bloques de construcción técnicos y a los **eventos de integración** que viajan por el bus.
- **Shared Kernel** (Milan Jovanović y la guía de patrones de monolitos modulares): el núcleo compartido debe ser pequeño y estable; prueba práctica: si quitar un tipo solo rompería un módulo, ese tipo no va en el núcleo. Los eventos de integración son el contrato que se comparte; los eventos de dominio quedan dentro del módulo.
- **Spring Modulith**: el paquete base de un módulo es su API; para exponer más se usan **interfaces con nombre** (`@NamedInterface`) y el consumidor las pide explícitamente en `allowedDependencies` (`modulo :: interfaz`).

## Decisión

1. **Spring Modulith define qué es un módulo**: cada subpaquete directo de `com.redsaludandina` (`shared`, `identity`, `scheduling`, `episode`, `prescription`, `referral`, `legacy`, `insights`). El modelo sale del bytecode, no de listas.
2. **Cada módulo declara sus dependencias** en su `package-info.java` con `@ApplicationModule(allowedDependencies = …)`. El mapa de contextos queda escrito en código:

   | Módulo | Puede usar |
   | --- | --- |
   | identity | `shared :: domain, application, cqrs, messaging, events, messaging-infrastructure, outbox` |
   | scheduling | igual que identity |
   | episode | lo anterior + `shared :: web` + `identity :: client` |
   | prescription | lo de identity + `shared :: inbox, web` |
   | referral | lo de identity + `shared :: inbox` |
   | legacy | lo de identity + `shared :: web` + `identity :: client` |
   | insights | `shared :: domain, application, cqrs, messaging, events, inbox` (solo consume eventos) |
   | shared | nada |

3. **El núcleo compartido no es abierto.** Se parte en nueve interfaces con nombre, agrupadas como recomiendan las fuentes anteriores:

   | Grupo | Interfaces | Paquete |
   | --- | --- | --- |
   | Bloques de dominio y aplicación | `domain`, `application`, `cqrs`, `messaging` | `shared.domain`, `shared.application`, `shared.application.cqrs`, `shared.application.messaging` |
   | Lenguaje Publicado (eventos de integración) | `events` | `shared.event` |
   | Bloques de infraestructura | `messaging-infrastructure`, `outbox`, `inbox`, `web` | `shared.infrastructure.*` |

   Quedan **internos** la configuración de AWS (`shared.infrastructure.aws`), el cableado (`shared.infrastructure.config`) y la unidad de trabajo de Spring (`shared.infrastructure.persistence`). Ningún módulo de negocio puede referenciarlos.

4. **Identidad publica un solo contrato**: `identity.api.client` es la interfaz con nombre `client`. Es lo único de identidad que episodio y legado pueden usar.
5. **Las pruebas se derivan del modelo de módulos** (módulo `architecture`):
   - `ModularityTest`: `ApplicationModules.verify()` (ciclos, acceso al interior de otro módulo, dependencias no declaradas).
   - `ModuleImportsTest`: lee los `import` del código fuente y resuelve cada uno al **módulo** dueño del tipo; si cruza de módulo, el tipo debe estar en una interfaz con nombre declarada. Atrapa lo que el bytecode no muestra: constantes que el compilador copia (`import static`) e imports con comodín.
   - `CqrsAndHexagonalTest` y `AntiCorruptionLayerTest`: las reglas de capas se generan **por módulo** a partir del modelo; ninguna prueba escribe a mano la lista de contextos.
   - `ModuleDocumentationTest`: genera los diagramas C4 y el canvas de cada módulo en `docs/modulith/`.

Spring Modulith se usa solo para **verificación estructural y documentación**. En tiempo de ejecución no cambia nada: el outbox, el inbox y la idempotencia siguen como en el ADR-003.

## Alternativas descartadas

- **`shared` como módulo abierto (`Type.OPEN`)**: lo más simple, pero vuelve público todo el núcleo; es el problema que Shopify describe con la "privacidad" sin dependencias declaradas.
- **Mover cada evento al módulo que lo publica** (`scheduling.api.event.SlotBooked`, …): es lo que más facilita sacar un módulo a un servicio, pero hoy `PublishedLanguage` y el serializador viven en `shared` y crearían un ciclo `shared → módulos`. Queda como evolución: cada módulo registraría sus eventos y `shared :: events` desaparecería.
- **Event Publication Registry de Spring Modulith en lugar del outbox propio**: fuera de alcance; cambiaría el ADR-003.

## Consecuencias

- Agregar una dependencia entre módulos exige tocar el `package-info` del módulo: el cambio queda visible y revisable en el PR, y el diagrama de `docs/modulith/` cambia con él.
- Un módulo nuevo queda cubierto por todas las reglas sin editar las pruebas.
- Si un módulo empieza a usar una pieza interna de `shared`, el build falla y obliga a decidir si esa pieza es parte del contrato (nueva interfaz con nombre) o no.

## Fuentes

- Shopify Engineering — [Enforcing Modularity in Rails Apps with Packwerk](https://shopify.engineering/enforcing-modularity-rails-apps-packwerk) y [A Packwerk Retrospective](https://shopify.engineering/a-packwerk-retrospective).
- InfoQ — [Design of a Modular Monolith Using DDD (Kamil Grzybek)](https://www.infoq.com/news/2019/09/design-ddd-modular-monolith).
- Milan Jovanović — [Shared Kernel Pattern in Modular Monoliths](https://milanjovanovic.tech/blog/shared-kernel-pattern-modular-monolith).
- Spring Modulith — [Reference documentation](https://docs.spring.io/spring-modulith/reference/) (módulos, interfaces con nombre y `allowedDependencies`).
