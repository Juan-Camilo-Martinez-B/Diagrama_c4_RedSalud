# ADR-001 — Un servicio por contexto

## Estado

Aceptado.

## Contexto

RedSalud Andina atiende 14 centros y 9 especialistas. Cada contexto de negocio tiene su modelo, su esquema y su ritmo de cambio. El caso pide reutilizar al menos el 80 % del dominio si aparece un canal nuevo. La señalización de video queda fuera: su latencia (≤ 300 ms) es otro atributo de calidad.

## Decisión

Hay siete servicios desplegables: identidad, agenda, episodio, receta, interconsulta, legado e insights. Cada uno es un proceso, un JAR ejecutable (`*-boot.jar`) y un esquema Flyway. El núcleo compartido (`shared`) aporta reloj, transacción, outbox e inbox. No es un contexto.

Dentro del servicio el código se parte en dos:

- `api`: los controladores HTTP. Es lo único que habla con el exterior.
- `internal`: aplicación, dominio e infraestructura. No está en el classpath de los demás servicios.

El único contrato Java entre servicios es `identity-api`, el cliente de `POST /api/access-checks`. Episodio y legado dependen de ese JAR, no del servicio de identidad.

El resto de la colaboración es por eventos del lenguaje publicado. En local cada outbox hace `POST /api/events` a los suscriptores. En AWS el mismo outbox publica en SQS FIFO. El dominio no elige el transporte.

ArchUnit, en el módulo `architecture`, rompe el build si la API depende del dominio o de la infraestructura, si un servicio usa el interior de otro, si el dominio depende de Spring o JPA, si una consulta toca el lado de escritura, o si la capa anticorrupción sale de legado. Desde el [ADR-005](ADR-005-spring-modulith.md), los límites entre módulos los verifica Spring Modulith a partir de las dependencias que cada módulo declara, y ArchUnit se queda con las capas internas.

## Consecuencias

Un servicio se despliega y se reinicia sin los otros. Un canal nuevo reutiliza los mismos comandos. Sacar un contexto a otro repositorio es llevar su módulo y su esquema.
