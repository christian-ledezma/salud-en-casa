# plan.md — Salud en Casa

Estado de trabajo del proyecto. Léelo al inicio de cada sesión.

## Objetivo del producto

Una aplicación Android que permita a un paciente encontrar un profesional de salud
verificado cerca de su domicilio, negociar la tarifa, coordinar la atención,
registrar el pago y calificar el servicio. Y que permita al profesional
independiente acceder a trabajo sin depender de su promoción personal.

## Cómo usar este archivo

- Trabaja únicamente el **sprint activo**. No comiences el siguiente.
- Dentro del sprint, trabaja **una historia a la vez**, en el orden listado.
- Cada historia es un **incremento vertical**: migración si corresponde, dominio,
  datos, presentación y pruebas. Deja algo que un usuario pueda usar.
- Una historia está terminada cuando cumple la Definición de Terminado.
- Al cerrar un sprint, registra las decisiones no evidentes en `docs/decisions.md`
  y completa la retrospectiva.
- **Al cerrar un sprint, su sección se mueve completa a `docs/sprints/sprint-NN.md`**
  y aquí queda su resumen en «Sprints cerrados»: fechas, incremento, historias y el
  enlace. Se mueve sin cambiar el texto; solo se agrega el encabezado del archivo.

**Qué contiene este archivo y qué no.** Aquí vive lo que rige el trabajo de hoy: el
marco, la Definición de Terminado, el índice, el sprint activo y los que faltan. El
detalle de un sprint cerrado —criterios marcados, experimentos SQL, retrospectiva—
está en su archivo de `docs/sprints/`, y se abre solo cuando una tarea lo cita. Ese
corte se hizo el 2026-11-22, cuando este archivo superaba los 500 KB y ya no se podía
leer al inicio de una sesión.

Leyenda de estado: `[ ]` no iniciado, `[~]` en curso, `[x]` terminado.

---

## Marco SCRUM aplicado

Proyecto académico de un solo desarrollador. Los roles de SCRUM se cumplen de
forma reducida y así se documenta.

| Elemento | Cómo se aplica aquí |
|---|---|
| **Product Owner** | El autor, con la validación del docente tutor y de la contraparte del negocio |
| **Scrum Master** | El autor. Las ceremonias se autoadministran |
| **Equipo de desarrollo** | El autor |
| **Duración del sprint** | 1 semana. Se declaró en dos semanas al planificar y se corrigió al cerrar el Sprint 1 con el tramo real medido. Ver la retrospectiva de ese sprint |
| **Product Backlog** | El índice de historias de este archivo, ordenado por dependencia y valor |
| **Sprint Backlog** | Las historias del sprint activo, con sus tareas técnicas |
| **Sprint Planning** | Al inicio de cada sprint: seleccionar historias y descomponer en tareas |
| **Daily** | Registro breve diario de avance y obstáculos |
| **Sprint Review** | Demostración del incremento al final de cada sprint |
| **Retrospectiva** | Qué funcionó, qué no, qué cambiar. Se anota al cierre de cada sprint |
| **Incremento** | Cada sprint entrega funcionalidad usable, nunca una capa horizontal |

### Estimación

Puntos de historia en escala Fibonacci (1, 2, 3, 5, 8, 13). La velocidad no se
supone: se **mide** al terminar el Sprint 1 y se ajusta la planificación de los
siguientes con el valor real. La capacidad inicial estimada es de **20 a 25 puntos
por sprint**; si la velocidad medida resulta menor, la historia de menor prioridad
se traslada al sprint siguiente. Ese traslado no es un fracaso: es el mecanismo
de ajuste de SCRUM y debe quedar documentado en la retrospectiva.

**El rango vale por sprint de una semana.** Se escribió cuando el sprint se
declaraba de dos, y el Sprint 1 entregó 21 puntos en cuatro días. Al corregir la
duración se mantuvieron los números porque el dato medido cae dentro del rango;
lo que cambió es la unidad a la que se refiere.

### Diseño previo a cada sprint

Antes de programar las pantallas de un sprint, se prototipan **solo las de ese
sprint**. No se prototipa la aplicación completa por adelantado: el diseño de un
flujo se beneficia de lo aprendido construyendo el anterior, y prototipar seis
flujos en el Sprint 0 es trabajo que se rehace.

El prototipado es la primera actividad del Sprint Planning y no bloquea el cierre
del sprint anterior.

### Definición de Terminado

Una historia está terminada cuando **todo** lo siguiente se cumple:

1. Sus criterios de aceptación están verificados y marcados.
2. La migración correspondiente está aplicada y la seguridad a nivel de fila
   habilitada en toda tabla nueva.
3. Los casos de uso tienen prueba unitaria, y las pruebas obligatorias que
   `.claude/rules/testing.md` asigna a la característica existen.
4. **La suite completa pasa. Sin pruebas deshabilitadas, ignoradas ni comentadas.**
5. `./gradlew build` y `./gradlew test` concluyen sin error.
6. El análisis estático no reporta hallazgos nuevos.
7. **Ningún texto visible escrito en el código.** Todas las claves usadas existen
   en `values-es/` y en `values/`.
8. **Ningún color, medida ni tipografía escrita en una pantalla.** Todo desde el tema.
9. La pantalla tiene previsualización en esquema claro, en oscuro y con el tamaño
   de fuente al 200 %, y se ve correcta en las tres.
10. Los cuatro estados de la pantalla están resueltos: cargando, vacío, con
    contenido y error.
11. **Si la historia es crítica**, su recorrido se demostró en el emulador; **si es
    de criticidad alta**, en un dispositivo físico. El resto no exige ninguno de
    los dos. Ver «Cuándo hace falta un dispositivo».
12. Las decisiones no evidentes están registradas en `docs/decisions.md`.

> **Sobre el punto 4.** Una prueba en rojo no se apaga. O el código está mal y se
> corrige, o la prueba expresaba mal la regla y se corrige la prueba explicando por
> qué. Una prueba intermitente es un defecto, no una molestia.

> **Sobre el punto 9.** Las tres previsualizaciones sustituyen a la inspección
> manual que el punto 11 pedía antes para toda historia. Son el control que
> compensa haber dejado de recorrer cada pantalla a mano, así que no son opcionales
> ni siquiera en una pantalla sencilla: es donde se atrapan los recortes de texto y
> las filas que dejan de componerse.

> **Sobre el control de versiones.** El agente **nunca ejecuta comandos de git**.
> Al terminar una historia informa qué archivos creó o modificó, y el autor decide
> qué versiona.

---

## Cuándo hace falta un dispositivo

Recorrer una pantalla a mano es caro y frágil: depende de que la máquina sostenga
un emulador, de que haya una cuenta de Google viva en él y de que nada se caiga a
medias. Hasta el 2026-10-04 la Definición de Terminado lo exigía para **toda**
historia, y en la práctica se convirtió en el paso que más veces bloqueó un cierre
sin aportar hallazgos proporcionales. Desde esa fecha se gradúa en tres niveles.
Registrado en `docs/decisions.md`, 2026-10-04.

### Criticidad alta — dispositivo físico

Solo lo que un emulador **no puede representar con fidelidad**:

- Cámara real y compresión de la imagen capturada (HU-07).
- Ubicación por GPS en exteriores y su precisión (HU-05, HU-11).
- Entrega efectiva de notificaciones push (HU-20). Solo HU-20: las historias
  que después agregan un evento al mismo canal —HU-17, HU-18, HU-19, HU-21, HU-23,
  HU-24, HU-25, HU-26, HU-28 y HU-37— verifican destinatarios y contenido con
  experimentos SQL y pruebas, y no repiten la demostración en el teléfono.
- La validación con usuarios reales del Sprint 10, que por definición ocurre ahí.
- La compra de la suscripción con Google Play (HU-39): la hoja de compra la dibuja la
  tienda, y solo aparece en una versión instalada desde un canal de Play Console.

Nada más entra aquí. Si la duda es «¿se ve bien?», no es criticidad alta.

### Criticidad crítica — emulador

Una historia es crítica cuando cumple **las dos** condiciones:

1. Su fallo rompe el flujo central del negocio, o pierde o corrompe datos.
2. Su corrección depende de cómo se **compone** la pantalla, no solo de la lógica,
   de modo que una prueba unitaria no puede atraparla.

Con el alcance actual, eso son:

| Historia | Por qué |
|---|---|
| HU-01, HU-02 | Primer ingreso y elección de rol: si fallan, nadie entra |
| HU-05, HU-06 | Mapa, permisos y geocodificador; y la eliminación de direcciones, que borra datos |
| HU-11 | Búsqueda por cercanía, que es la pantalla que sostiene el producto |
| HU-17, HU-18, HU-19, HU-41 | Negociación y aceptación: hay dinero y un contrato de por medio |
| HU-25, HU-26 | Confirmación de pagos (INV-09) |
| HU-29, HU-30 | Calificación, que es irreversible |

**HU-06 es la única que cierra con este requisito incumplido.** Está en la tabla
porque elimina direcciones, y se cerró el 2026-10-04 —el mismo día que se escribió
esta regla— sin recorrido en emulador, después de que el emulador fallara cuatro
veces. La historia lo dice en su propio apartado. Se deja así y no se retoca la
tabla para que encaje: ajustar el criterio hasta que lo ya hecho cumpla es
exactamente lo que vacía una Definición de Terminado.

### Todo lo demás

No exige emulador ni dispositivo. Lo cubren las pruebas unitarias, los
experimentos SQL de política y disparador, y las tres previsualizaciones del punto
9 de la Definición de Terminado.

### Lo que esto acepta a cambio

**Los defectos de disposición se van a encontrar más tarde, o no se van a
encontrar.** El Sprint 2.5 halló dos recorriendo pantallas a mano, y HU-06 un
tercero, de modo que la clase de defecto es real y frecuente en este proyecto. Lo
que compensa es el punto 9, que pasa de recomendación a obligación en las tres
configuraciones, y lo que lo compensaría de verdad es la suite de
`app/src/androidTest`, que sigue vacía. Mientras siga vacía, este cambio aumenta
el riesgo de forma consciente: está aceptado, no ignorado.

> **Contraejemplo del 2026-10-09, anotado porque el tribunal puede preguntarlo.**
> HU-09 **no** está en ninguno de los dos niveles de arriba: el panel del administrador
> no rompe el flujo central del paciente ni mueve dinero. El autor lo recorrió de todos
> modos con las dos cuentas, y el recorrido encontró un defecto que **ninguna prueba
> podía ver**: el botón que verifica al profesional quedaba sin puerta en cuanto se
> aprobaba el último documento, porque la cola no listaba a nadie con todo aprobado. No
> era un defecto de disposición —era de recorrido—, y no se agrega HU-09 a la tabla por
> esto: lo que el caso muestra es que las dos categorías de arriba cubren «qué pantallas
> hay que mirar» y no cubren «qué caminos hay que caminar». La respuesta a eso no es una
> tabla más larga, es recorrer el incremento de cada sprint de punta a punta antes de
> cerrarlo. Ver «El hueco del 09/10» en el Sprint 3.

---

## Índice de sprints

| # | Sprint | Objetivo específico | Puntos | Estado | Detalle |
|---|---|---|---|---|---|
| 0 | Fundación técnica | 1 · Arquitectura | — | `[x]` | [`sprint-00.md`](docs/sprints/sprint-00.md) |
| 1 | Ingreso e identidad | 2 · Perfiles | 21 | `[x]` | [`sprint-01.md`](docs/sprints/sprint-01.md) |
| 2 | Perfiles y ubicación | 2 · Perfiles | 21 | `[x]` | [`sprint-02.md`](docs/sprints/sprint-02.md) |
| 2.5 | Rol múltiple con rol activo | 2 · Perfiles | 23 | `[x]` | [`sprint-02-5.md`](docs/sprints/sprint-02-5.md) |
| 3 | Verificación de usuarios | 2 · Perfiles | 24 | `[x]` | [`sprint-03.md`](docs/sprints/sprint-03.md) |
| 4 | Catálogo y búsqueda por cercanía | 3 · Coordinación | 23 | `[x]` | [`sprint-04.md`](docs/sprints/sprint-04.md) |
| 5 | Solicitudes de atención | 3 · Coordinación | 24 | `[x]` | [`sprint-05.md`](docs/sprints/sprint-05.md) |
| 6 | Avisos y negociación de tarifas | 3 · Coordinación | 42 | `[x]` | [`sprint-06.md`](docs/sprints/sprint-06.md) |
| 7 | Comunicación y ciclo del servicio | 3 · Coordinación | 56 | `[x]` | [`sprint-07.md`](docs/sprints/sprint-07.md) |
| 8 | Pago de la atención y vigencia del profesional | 4 · Pagos | 29 | `[x]` | [`sprint-08.md`](docs/sprints/sprint-08.md) |
| 9 | Calificación e historial | 5 · Evaluación | 34 | `[ ]` | Abajo, sprint activo |
| 10 | Validación con usuarios reales | 6 · Pruebas | — | `[ ]` | Abajo |
| 11 | Publicación y suscripción en Google Play | 4 · Pagos | Por estimar | `[ ]` | Abajo |

**El modelo de negocio cambió el 2026-11-22.** La plataforma dejó la comisión por
atención y se financia con una suscripción que paga solo el profesional, cobrada con
la facturación de Google Play (`docs/decisions.md`, esa fecha). El Sprint 8 se
replanificó antes de empezar, y el Sprint 11 se agregó porque la compra exige
publicar en la tienda, que es lo último antes de producción.

**El Sprint 0 cerró el 2026-10-15** con sus doce historias técnicas terminadas.
Fue el sprint que recibió el trabajo de fundación que apareció más tarde —HT-19,
HT-20 y HT-21 entraron ahí en octubre—; cerrado el sprint, una historia técnica
nueva entra en el sprint en curso y con sus puntos, que es lo que pide la
retrospectiva del Sprint 5.

**Primer incremento demostrable:** Sprint 1. **Ciclo completo de negocio de punta a
punta:** Sprint 8. **Sistema completo:** Sprint 9. **Suscripción cobrada en la
tienda:** Sprint 11.

---

## Decisiones tomadas al planificar

Ya acordadas. Su razonamiento completo está en `docs/decisions.md`.

- **El orden de los sprints sigue el ciclo de vida de una atención.** Identidad,
  ubicación, búsqueda, solicitud, negociación, comunicación, pago, calificación.
  No hay forma de invertirlo sin romper dependencias.

- **Identificadores en inglés, documentos en español.** Todo nombre de clase,
  tabla, columna y enumerado va en inglés. `plan.md`, `requirements.md` y
  `decisions.md` van en español porque son evidencia académica.

- **Android exclusivamente, un solo módulo Gradle.** No hay multiplataforma. El
  alcance del proyecto declara Android, y toda complejidad que no sirva a ese
  alcance es una carga que además hay que defender. La estructura es la de
  paquetes por característica sobre un único módulo `:app`.

- **La regla de dependencia se sostiene por convención y análisis estático.** Al
  no haber módulos separados, nada impide técnicamente que la capa de presentación
  importe la de datos. La verificación es una prueba transversal que revisa las
  importaciones de `domain/` y una regla del análisis estático.

- **Sin base de datos local.** Ningún requisito exige operación sin conexión.
  DataStore cubre la sesión y las preferencias. Si aparece la necesidad, primero
  se agrega el requisito y luego la implementación.

- **Solo dependencias en versión estable.** Ninguna `alpha`, `beta`, `rc` ni
  `SNAPSHOT`. El proyecto se defiende dentro de varios meses y una API en
  desarrollo puede cambiar entre sprints.

- **Seguridad a nivel de fila en la misma migración que crea la tabla.** Nunca
  después. Postergarla lleva a habilitarla cuando media aplicación ya depende de
  no tenerla, y el resultado es desactivarla «temporalmente».

- **La búsqueda por cercanía se resuelve con PostGIS.** Nunca con un servicio
  externo de búsqueda por proximidad: con 200 búsquedas diarias, ese servicio
  costaría más que toda la infraestructura del proyecto.

- **El detalle de la atención vive en la conversación de la solicitud.** El
  registro clínico estructurado queda fuera de alcance (FA-01). La condición para
  que su incorporación posterior sea aditiva es no dispersar ese detalle en campos
  improvisados de otras tablas.

- **Sin pasarela para el pago de la atención.** Se paga fuera de la aplicación y se
  registra con confirmación mutua, íntegro para el profesional. El modelo ya
  contempla `method`, `provider` y `external_reference` para incorporar una pasarela
  sin cambio de esquema (FA-02).

- **La plataforma se financia con la suscripción del profesional.** Desde el
  2026-11-22, en lugar de la comisión por atención. Se cobra solo con la facturación
  de Google Play; el motor decide la vigencia, con un interruptor en
  `platform_settings` y 30 días de prueba al aprobarse la verificación.

- **La validación se distribuye por App Distribution; la tienda llega al final.** El
  Sprint 10 corre por App Distribution con el cobro apagado. La publicación en Google
  Play, condicionada a la cuenta de organización con D-U-N-S, es el Sprint 11 (FA-03,
  incorporado el 2026-11-22).

- **El administrador no accede a la conversación.** Su política excluye la tabla
  de mensajes, porque ahí reside el detalle clínico de la atención (RN-11, INV-12).

- **El agente nunca ejecuta comandos de git.** El autor gestiona el repositorio de
  forma manual. Al cerrar una historia, el agente informa qué archivos creó o
  modificó.

- **Internacionalización desde el primer día.** Ningún texto visible se escribe en
  el código. La estructura de recursos existe desde el Sprint 0, de modo que
  agregar un idioma sea traducir un archivo y no recorrer el proyecto.

- **La suite de pruebas pasa completa en cada iteración.** Sin pruebas
  deshabilitadas ni ignoradas. Las pruebas se escriben por el error que atrapan,
  no por la cobertura que producen.

---

## Sprints cerrados

Cada sprint cerrado vive completo en `docs/sprints/`, con sus criterios, experimentos
y retrospectiva. Aquí queda lo necesario para ubicarlo: fechas, incremento e
historias. Una cita como «plan.md, HU-24» se resuelve buscando la historia en esta
lista y abriendo su archivo.

### Sprint 0 — Fundación técnica

**Incremento.** Una prueba de humo con un botón que autentica con Google, crea el perfil en la base de datos y muestra el identificador obtenido. Es código desechable: se elimina en HU-01.

- HT-01 · Repositorio, proyecto y estructura `[x]`
- HT-02 · Servicios externos configurados `[x]`
- HT-03 · Catálogo de versiones `[x]`
- HT-04 · Esquema de base de datos `[x]` — último criterio cerrado el 2026-10-09
- HT-05 · Cliente de Supabase, secretos e inyección de dependencias `[x]`
- HT-06 · Sistema de diseño `[x]`
- HT-07 · Estructura de internacionalización `[x]`
- HT-08 · Integración continua, análisis estático y monitoreo `[x]`
- HT-09 · Documentación de arquitectura `[x]`
- HT-19 · Identidad de marca: ícono y arranque `[x]` — 2026-10-13
- HT-20 · La bienvenida con la marca `[x]` — 2026-10-14
- HT-21 · La búsqueda y la ficha del profesional `[x]` — 2026-10-15

Detalle completo: [`docs/sprints/sprint-00.md`](docs/sprints/sprint-00.md).

### Sprint 1 — Ingreso e identidad

El Sprint 1 se ejecutó del **11/09/2026** al **14/09/2026**.

**Incremento.** Un usuario nuevo ingresa con Google, elige ser paciente, completa su perfil y lo ve persistido al reabrir la aplicación. **Primera demostración a la contraparte.**

- HU-01 · Ingresar con cuenta de Google `[x]` — 8 puntos
- HU-02 · Elegir mi rol `[x]` — 5 puntos
- HU-03 · Completar mis datos básicos `[x]` — 8 puntos

Detalle completo: [`docs/sprints/sprint-01.md`](docs/sprints/sprint-01.md).

### Sprint 2 — Perfiles y ubicación

El Sprint 2 se ejecutó del **14/09/2026** al **15/09/2026**.

**Incremento.** Un profesional publica su perfil con tarifa y radio, y registra su domicilio sobre el mapa. La consulta de cercanía en la base de datos ya lo encuentra.

- HU-04 · Publicar mi perfil profesional `[x]` — 8 puntos
- HU-05 · Registrar mi dirección en el mapa `[x]` — 13 puntos

Detalle completo: [`docs/sprints/sprint-02.md`](docs/sprints/sprint-02.md).

### Sprint 2.5 — Rol múltiple con rol activo

El Sprint 2.5 se ejecutó del **01/10/2026** al **04/10/2026**.

**Incremento.** Una persona con una sola cuenta de Google pide atención como paciente, cambia de rol con un control en «Mi cuenta», y queda registrada como profesional con su propia base de cobertura. **Enunciado con cuidado para no repetir el error del Sprint 2:** no promete que las búsquedas la encuentren, porque eso sigue dependiendo de la aprobación del administrador, que llega con HU-09.

- HU-34 · Tener más de un rol `[x]` — 8 puntos
- HT-16 · Cerrar los huecos que el rol múltiple destapa `[x]` — 5 puntos
- HU-35 · Cambiar de rol con un switch `[x]` — 5 puntos
- HU-36 · Separar mi domicilio de mi base profesional `[x]` — 5 puntos

Detalle completo: [`docs/sprints/sprint-02-5.md`](docs/sprints/sprint-02-5.md).

### Sprint 3 — Verificación de usuarios

El Sprint 3 se ejecutó del **01/10/2026** al **06/10/2026**.

**Incremento.** Un profesional carga su título, el administrador lo aprueba, y el profesional pasa a ser visible en las búsquedas. **El circuito de confianza queda cerrado.**

- HU-06 · Administrar mis direcciones `[x]` — 3 puntos
- HU-07 · Cargar mis documentos de verificación `[x]` — 8 puntos
- HU-08 · Conocer el estado de mi verificación `[x]` — 3 puntos
- HU-09 · Revisar documentos pendientes `[x]` — 10 puntos
- HT-18 · Primera prueba de interfaz y entorno local reproducible `[x]` — 2026-10-08

Detalle completo: [`docs/sprints/sprint-03.md`](docs/sprints/sprint-03.md).

### Sprint 4 — Catálogo y búsqueda por cercanía

El Sprint 4 se ejecutó del **09/10/2026** al **11/10/2026**.

**Incremento.** Un paciente abre la aplicación, ve en el mapa a los profesionales verificados que están a menos de cinco kilómetros de su casa, ordenados por distancia y con su tarifa, filtra por el tipo de atención que necesita, y abre la ficha de uno para ver su biografía, sus servicios con sus precios y su distintivo de verificado. **El diferenciador central del producto queda demostrado.**

- HU-10 · Declarar los servicios que presto `[x]` — 5 puntos
- HU-11 · Buscar profesionales cerca de mi domicilio `[x]` — 13 puntos
- HU-12 · Consultar la ficha de un profesional `[x]` — 5 puntos

Detalle completo: [`docs/sprints/sprint-04.md`](docs/sprints/sprint-04.md).

### Sprint 5 — Solicitudes de atención

El Sprint 5 se ejecutó del **12/10/2026** al **15/10/2026**.

**Incremento.** Un paciente publica una solicitud inmediata y el profesional la ve aparecer en su bandeja sin recargar. Otro paciente agenda una cita para el jueves.

- HU-13 · Solicitar atención inmediata `[x]` — 8 puntos
- HU-14 · Ver las solicitudes de mi zona `[x]` — 8 puntos
- HU-15 · Declarar mi disponibilidad horaria `[x]` — 3 puntos
- HU-16 · Agendar una cita `[x]` — 5 puntos

Detalle completo: [`docs/sprints/sprint-05.md`](docs/sprints/sprint-05.md).

### Sprint 6 — Avisos y negociación de tarifas

El Sprint 6 se ejecutó del **16/10/2026** al **30/10/2026**.

**Incremento.** Una solicitud publicada dispara una notificación a los profesionales cercanos, y una cita agendada, a su destinatario; uno oferta y al paciente le llega el aviso, el paciente contraoferta y al profesional le llega el suyo, el profesional acepta y el servicio queda creado con su pago pendiente. Nadie tuvo que estar mirando la aplicación. **El mecanismo distintivo del producto está completo.**

- HT-23 · Pedir atención y agendar en menos pasos `[x]` — 8 puntos
- HT-22 · Servicios de Google en un proyecto con dos dueños `[x]` — 5 puntos
- HU-20 · Recibir avisos de solicitudes `[x]` — 8 puntos
- HU-17 · Ofertar por una solicitud `[x]` — 5 puntos
- HU-18 · Contraofertar `[x]` — 8 puntos
- HT-24 · Negociar en menos pasos `[x]` — 8 puntos
- HU-19 · Aceptar una oferta `[x]` — 8 puntos

Detalle completo: [`docs/sprints/sprint-06.md`](docs/sprints/sprint-06.md).

### Sprint 7 — Comunicación y ciclo del servicio

El Sprint 7 se ejecutó del **30/10/2026** al **05/11/2026**.

**Incremento.** Las partes conversan, el profesional registra lo realizado, marca llegada y finalización, y la atención queda lista para el pago. Cada paso le llega a la contraparte como notificación, y el veredicto de cada documento le llega a quien lo subió.

- HT-25 · La pantalla de inicio y la barra de navegación `[x]` — 8 puntos
- HU-21 · Conversar sobre la atención `[x]` — 10 puntos
- HT-26 · Mis atenciones: el profesional vuelve a lo que acordó `[x]` — 3 puntos
- HU-22 · Registrar lo realizado en la atención `[x]` — 5 puntos
- HU-23 · Marcar el avance de la atención `[x]` — 8 puntos
- HT-27 · Las listas se actualizan y las tarjetas dicen lo mismo a los dos lados `[x]` — 8 puntos
- HT-28 · Aceptar una oferta desde donde se comparan `[x]` — 3 puntos
- HU-24 · Cancelar una atención `[x]` — 5 puntos
- HT-29 · Contraofertar el mismo monto acepta la oferta `[x]` — 3 puntos
- HU-37 · Enterarme del veredicto de mi verificación `[x]` — 3 puntos

Detalle completo: [`docs/sprints/sprint-07.md`](docs/sprints/sprint-07.md).

### Sprint 8 — Pago de la atención y vigencia del profesional

El Sprint 8 se ejecutó del **22/11/2026** al **25/11/2026**.

**Incremento.** Una atención se completa, ambas partes confirman su pago, íntegro para el profesional, y el administrador resuelve las disputas. **El ciclo de negocio de la atención está completo de punta a punta.** La visibilidad del profesional depende de una suscripción vigente, demostrable con la prueba de 30 días y el interruptor encendido. La compra de la suscripción llega en el Sprint 11.

- HT-30 · Retirar la comisión del modelo `[x]` — 3 puntos
- HU-25 · Confirmar que pagué `[x]` — 5 puntos
- HU-26 · Confirmar que cobré `[x]` — 5 puntos
- ~~HU-27 · Consultar mi saldo de comisiones~~ — retirada el 2026-11-22
- HU-28 · Resolver las disputas de pago y confirmar en cualquier orden `[x]` — 8 puntos
- HU-38 · Saber hasta cuándo aparezco ante los pacientes `[x]` — 8 puntos

Detalle completo: [`docs/sprints/sprint-08.md`](docs/sprints/sprint-08.md).

---

## Pendiente sin sprint

### HT-17 · Super administrador que concede el rol de administrador `[ ]`

> Como **autor del sistema**, quiero **un super administrador que sea el único que
> concede el rol de administrador**, para **que un administrador no pueda fabricar otro
> ni haya que tocar la base con la clave de servicio cada vez**.

**Estimación.** Por hacer en el Sprint Planning del sprint en que entre; no se estima
aquí porque no es parte de los 24 puntos del Sprint 3.

**Requisitos nuevos:** RF-01.10 (RF-01.9 ya rige desde HU-09).

**Decisiones ya tomadas el 2026-10-06** (razonamiento en `docs/decisions.md`):

- **`SUPER_ADMIN` es un cuarto valor de `user_role`**, agregado renombrando y recreando el
  tipo, como se hizo con `document_type`. No hereda nada del administrador: no lee
  documentos ni conversaciones. Es exclusivo, igual que `ADMIN`.
- **Flujo por invitación de correo, no por promoción directa.** El super administrador
  invita una dirección; `handle_new_user`, que ya es `security definer` y ya conoce el
  correo, consume la invitación al primer ingreso e inserta el rol. Así la cuenta nunca
  pasa por la pantalla de elección de rol, que es la trampa: `profile_roles` es de solo
  agregar y quien elija «paciente» queda inelegible para siempre.
- **La identidad no se versiona.** La migración crea el mecanismo y ningún dato personal.
  Quién es super administrador se instala una vez con la clave de servicio, tecleando el
  valor en la terminal, con un procedimiento documentado con marcadores.
- **No hay revocación**: conceder `ADMIN` es irreversible sin la clave de servicio (FA-09).

**Hecho ya en HU-09 y que esta historia no repite:** la exclusividad del rol `ADMIN` y la
eliminación de `profile_roles_insert_admin`.

**Tareas técnicas previstas.** Valor `SUPER_ADMIN` · tabla de invitaciones de solo agregar,
con seguridad por fila solo para el super administrador · extensión de `handle_new_user` ·
pantalla de invitación para ese rol · experimentos de política con su control · prueba de
que el super administrador no lee documentos ni mensajes.

**Dato para quien la tome:** la cuenta reservada para este rol tiene hoy 3 direcciones de
prueba y rol de paciente, así que hay que limpiarla en la misma sesión en que se le
concede el rol. Una cuenta con perfil y sin rol queda atrapada en la pantalla de elección
de rol hasta que se le concede otro.

---

# Sprint 9 — Calificación e historial

**Objetivo del sprint.** Ambas partes se califican, la reputación se construye y
cada usuario consulta su actividad.

**Objetivo específico.** 5 · Evaluación, calificación y registro histórico centralizado.

**Puntos:** 34. Eran 22; el 2026-11-25 entraron HT-32 y HU-41, de 5 puntos cada una, en el sprint en curso, y el 2026-11-27 HU-30 subió de 3 a 5 puntos.

### HT-32 · «Mis servicios» escala: lista corta y selector del catálogo `[x]` — 2026-11-25 — 5 puntos

> Como **profesional**, quiero **encontrar y declarar varios servicios de un catálogo
> grande sin recorrer una lista interminable**, para **configurar lo que presto en pocos
> pasos**.

**Origen.** El 2026-11-25 el autor pidió revisar «Mis servicios»: hoy el catálogo tiene 12
tipos y puede crecer mucho. Cada tipo es una tarjeta de 165 a 210 dp con su propio diálogo
de precio y su propia recarga, no hay búsqueda, y con 4 declarados el catálogo ni asoma en
la primera pantalla. Se presentaron dos prototipos —A, una pantalla con dos pestañas, y B,
lista corta y selector del catálogo— y el autor eligió B.

**Decisiones del autor (2026-11-25).** Entra en el Sprint 9. El catálogo se lee completo
una vez y se filtra en el teléfono, con el tope de lectura en 500. **Sin categorías:** con
ellas eran 8 puntos, con una migración y una columna nueva en `service_types`; sin ellas
no hay cambio de esquema. Los servicios elegidos se declaran al precio de referencia del
catálogo y el profesional lo cambia después.

**Alcance**

- **Pantalla principal.** Lo declarado, en filas compactas de unos 72 dp. El precio es un
  botón que abre el diálogo actual, a un toque; la descripción y «Quitar servicio» viven
  en la fila expandida. «Agregar servicios» queda fijo al pie. La búsqueda de la lista
  aparece solo con más de 8 declarados.
- **Selector del catálogo.** A pantalla completa, como estado de la misma pantalla y del
  mismo `MyServicesViewModel`: búsqueda por nombre sin distinguir tildes ni mayúsculas,
  una sola lista alfabética de lo que falta declarar, selección múltiple y «Declarar N
  servicios».
- **Después de declarar.** Las filas nuevas quedan marcadas «Nuevo» y un aviso dice que
  revise sus precios. La marca vive en la pantalla y no se guarda.

**Decisiones técnicas, a veto del autor**

- `DeclareServicesUseCase` reemplaza a `DeclareServiceUseCase`: declarar uno es declarar
  una lista de uno. Relee el estado y toma el precio del catálogo, nunca de la pantalla.
- Un solo `insert` de varias filas, que es atómico: si un tipo ya estaba declarado, no
  entra ninguno. El índice único de `professional_services` sigue siendo la garantía.
- Tope de lectura de 100 a 500. Con el catálogo en 100, lo que pasara de ahí se cortaría
  en silencio y el filtro daría falsos «sin resultados» (el mismo argumento de FA-16).
  Cuando el catálogo pase de unos 300 tipos, la búsqueda se mueve al motor con paginación.
- Sin migración y sin tabla nueva: INV-02 no se toca.

**Fuera de esta historia.** Los selectores de tipo de servicio del paciente (el filtro de
la búsqueda y «Atención ahora») tienen el mismo problema de escala. Se anota en
`docs/requirements.md`, «Fuera de alcance», al cerrar.

**Requisitos:** RF-02.3, RF-05.1, RNF-08.

**Prototipo.** Lienzo «Mis servicios — prototipos de lista escalable», tableros B1 a B5:
la lista, el selector, el selector en oscuro con búsqueda, después de declarar, y el
selector al 200 % a 320 dp. **Aprobado por el autor el 2026-11-25**, ya sin categorías: B2, B3 y B5 se
actualizaron a una sola lista alfabética antes de programar.

**Criterios de aceptación**

- [x] Dado que declaré servicios, cuando abro «Mis servicios», entonces los veo en filas
      compactas con su duración y su precio, y «Agregar servicios» está siempre a la vista.
      **Verificado.** `theNameTheDurationAndThePriceOfADeclaredServiceStayOnScreen` y
      `theAddButtonStaysOnScreenWithoutScrolling` (a 320 dp y al 200 %), y la vista previa al
      claro, al oscuro y al 200 %, abiertas: el precio baja bajo el nombre en vez de apretarlo.
- [x] Dado que toco el precio de un servicio, cuando lo cambio, entonces se guarda con el
      diálogo de hoy. **Verificado** por `confirmingANewPriceWritesItAndReadsTheListAgain` y
      `aRefusedPriceKeepsTheDialogOpenWithTheNumberThatWasTyped`, que conserva el número tecleado,
      y por `thePriceDialogKeepsItsFieldItsRefusalAndBothActionsOnScreen` al 200 %.
- [x] Dado que expando un servicio, cuando lo leo, entonces veo su descripción y «Quitar
      servicio», que sigue pidiendo confirmación. **Verificado** por
      `anOpenRowKeepsItsDescriptionAndItsRemoveActionOnScreen`,
      `removingAServiceWritesNothingUntilItIsConfirmed` y
      `theRemovalConfirmationKeepsItsQuestionAndBothActionsOnScreen`.
- [x] Dado que abro el selector, cuando busco «medica», entonces aparece «Consulta médica
      general», y no aparece ningún tipo que ya declaré. **Verificado** por
      `CatalogFilterTest.findsATypeWhoseNameHasAnAccentWithoutTypingIt`, que **se mutó**: sin quitar
      las marcas de acento falla, y por `typingNarrowsWhatIsOfferedAndNeverOffersADeclaredType`.
- [x] Dado que elijo varios tipos, cuando declaro, entonces todos quedan declarados a su
      precio de referencia del catálogo, la lista los marca «Nuevo» y el aviso pide revisar
      los precios. **Verificado** por `DeclareServicesUseCaseTest.declaresEveryChosenTypeInOneWriteAtItsCatalogReferencePrice`
      (una sola escritura, al precio del catálogo y no al de otro servicio del profesional), por
      `declaringTheChosenTypesWritesOnceClosesTheSelectorAndMarksTheNewRows`,
      `theDeclarationNoticeIsConsumedOnceShown` y `theNoticeOfWhatWasDeclaredShowsAndIsReportedAsShown`.
- [x] Dado que uno de los elegidos ya estaba declarado, cuando declaro, entonces no se
      declara ninguno, la selección conserva lo que sigue disponible y la pantalla dice qué
      pasó. **El criterio se afinó al programarlo**: decía «la selección se conserva», pero
      conservar un tipo que ya no se ofrece haría fallar igual el segundo toque, así que el
      selector relee y descarta de la selección lo que ya no está. **Verificado con experimento
      SQL el 2026-11-25** contra el remoto, dentro de una transacción con `rollback` y como un
      profesional sin servicios: el `insert` de tres tipos con uno ya declarado falló con
      `unique_violation` y dejó **0** de los otros dos, y el control, los mismos dos sin el
      repetido, dejó **2**, así que el control discrimina. Sin residuo después (0 filas). En el
      cliente: `refusesTheWholeSelectionWhenOneTypeIsAlreadyDeclaredAndWritesNothing` con su par
      `declaresTheSameTypeOnItsOwnWhenTheDuplicateIsLeftOut`,
      `refusesATypeThatLeftTheCatalogAndWritesNothing` y
      `aTypeDeclaredElsewhereKeepsTheSelectorOpenWithTheRestChosenAndSaysWhy`, que además declara
      de nuevo para probar que no queda atrapado. La primera y la última se **mutaron**: sin la
      comprobación de duplicados y sin podar la selección fallan.
- [x] Dado que no elegí nada, cuando miro el botón del selector, entonces no se puede
      pulsar y dice qué falta. **Verificado** por
      `theConfirmButtonStaysOnScreenAndIsDisabledUntilSomethingIsChosen`,
      `confirmingWithNothingChosenWritesNothing` y `refusesAnEmptySelectionWithoutEvenReadingTheCatalog`.
- [x] Dado que no declaré ningún servicio, cuando abro la pantalla, entonces veo el bloque
      vacío y «Agregar servicios». **Verificado** por
      `withNothingDeclaredTheEmptyBlockAndTheAddButtonAreBothReachable`, que ocupa el lugar de la
      de HU-10.
- [x] Dado que el selector está abierto, cuando uso el botón atrás, entonces se cierra el
      selector y no la pantalla. **Verificado** por
      `theBackGestureClosesTheSelectorAndDoesNotLeaveTheScreen`, que **se mutó**: con la guarda
      apagada falla.
- [x] Dado que el catálogo tiene más de 100 tipos, cuando abro el selector, entonces los
      veo todos, hasta 500. **Verificado por revisión de la consulta**, no por prueba:
      `MAX_SERVICE_TYPES` pasó de 100 a 500 en `SupabaseCatalogDataSource`, y el límite lo pone
      PostgREST, que ninguna prueba de la máquina virtual de Java alcanza. El catálogo real tiene
      12 tipos. Pasado de unos 300, FA-22.
- [x] Dado el 200 % de fuente y un teléfono de 320 dp, cuando uso las dos pantallas, entonces
      cada control se alcanza, se muestra y no se sale de los bordes. **Verificado** por las 17
      pruebas de `MyServicesScreenLargeFontTest`, y **mirando** las vistas previas a 320 dp al
      200 %, que es lo que esas pruebas no ven: el precio baja bajo el nombre, «Quitar servicio»
      queda alineado con la descripción, «Declarar 2 servicios» se parte en dos líneas sin
      perderse, y «45 min» ya no se parte entre el número y la unidad.

**Resultado (2026-11-25).** `./gradlew build` terminó sin error: **1289 pruebas, 0 fallos, 0 omitidas**, y
`ktlintCheck` sin hallazgos. La historia aportó 7 de `DeclareServicesUseCaseTest`, 7 de `CatalogFilterTest`,
18 de `MyServicesViewModelTest` y 17 de `MyServicesScreenLargeFontTest`. No es crítica según «Cuándo hace
falta un dispositivo» (no mueve dinero ni rompe el flujo central): no pidió emulador.

**Recorrido del autor (2026-11-25).** Aun sin exigirlo la historia, el autor la recorrió en el emulador con la
cuenta del profesional aprobado, siguiendo los diez pasos que se le entregaron al cerrar: la lista con sus 4
servicios, expandir una fila, cambiar un precio, abrir el selector, buscar con y sin tilde, elegir y volver con
el botón atrás, declarar dos servicios con su aviso y su marca «Nuevo», quitarlos y devolver el precio, y
repetir con la fuente al máximo y el tema oscuro. Pidió cerrar la historia sin reportar hallazgos. Es evidencia
de recorrido, que es la que las pruebas de interfaz no dan.

**Qué no cubre ninguna prueba.** El tope de 500 (arriba), la animación del aviso pasajero y la disposición
real con la tipografía Inter, que en la máquina virtual de Java es la de la plataforma. Para esto último
valen las vistas previas, abiertas con `ScreenCatalog`.

**Lo que no se miró en pantalla.** El diálogo del precio al 200 %. El recorrido del autor pasó por el cambio de
precio, así que ese diálogo sí se vio en el emulador con la letra normal; con la letra al máximo el recorrido
repitió la lista y el selector, no el diálogo. El renderizador de capturas
(`ScreenCatalog`) dibuja la ventana principal y un diálogo es otra ventana, así que las capturas de
«Cambiando un precio» y «Precio rechazado al 200 %» muestran la lista y no el diálogo; a 411 dp, además,
esas dos y cuatro de otras pantallas ni siquiera terminaron. El diálogo no cambió respecto de HT-29 salvo
que ya solo sirve para cambiar un precio, y lo cubre
`thePriceDialogKeepsItsFieldItsRefusalAndBothActionsOnScreen`, que pasa; pero esa prueba no ve el texto
recortado dentro de su contenedor, que es justo lo que habría que mirar.

**Deuda reconocida.** Los selectores del paciente (FA-23) y la búsqueda en el motor (FA-22) quedaron
anotados en `docs/requirements.md`.

### HU-41 · Marcar una oferta como la última `[x]` — 2026-11-25 — 5 puntos

> Como **paciente o profesional**, quiero **marcar una oferta como la última**, para que **la otra
> parte solo pueda aceptarla o rechazarla y la negociación no siga**.

**Origen.** El 2026-11-25 el autor lo pidió así: si el paciente quiere pagar 50 y no seguir
negociando, marca la casilla, y al profesional le llega esa oferta y solo puede aceptarla o
rechazarla. Lo mismo del lado del profesional. La opción está disponible en cualquier momento de la negociación.

**Decisiones del autor (2026-11-25).** La casilla está **solo en el hilo**: en la primera oferta del
profesional y en cada contraoferta de los dos, no al publicar la solicitud. Ponerla al publicar
exigiría que el profesional pudiera aceptar una solicitud sin ofertar, y esa operación no existe.
El aviso push **no cambia por ahora** (FA-24). Al enviar **no hay diálogo de confirmación**: el
texto bajo la casilla y el botón «Enviar última oferta» avisan antes de enviar.

**Decisiones técnicas, a veto del autor**

- `request_offers.is_final`, que nace en `false` y queda fija con el resto de la oferta (INV-06).
- Un disparador antes de insertar rechaza la respuesta a una última oferta con un error con nombre,
  y solo para las dos partes del hilo, como la guarda de HT-29. La política de inserción no cambia.
- `accept_offer` y el rechazo no cambian: aceptar o rechazar una última oferta es lo de siempre.

**Requisitos:** RF-08.7, RN-15, RN-05, INV-06.

**Criterios de aceptación**

- [x] Dado que hago la primera oferta o una contraoferta, cuando marco «Es mi última oferta» y la
      envío, entonces queda marcada, en cualquier ronda y desde cualquiera de los dos lados.
      **Verificado con experimento SQL el 2026-11-25** contra el remoto, con la migración dentro de
      la misma transacción y `rollback`: la primera oferta final del profesional, su contraoferta final
      y la contraoferta final del paciente entraron. En el cliente,
      `aFirstOfferMarkedAsFinalLeavesWithTheMark`, `aCounterOfferMarkedAsFinalLeavesWithTheMark`,
      `theMarkOfTheFirstOfferTravelsWithIt` y `aSentCounterOfferLeavesWithTheMarkAndClearsIt`. Además,
      `cancellingTheCounterOfferClearsTheMark`: una marca olvidada en un formulario cerrado haría final la
      siguiente contraoferta.
- [x] Dado que la oferta en la mesa es la última de la otra parte, cuando la abro, entonces solo
      puedo aceptarla o rechazarla: «Contraofertar» no aparece. **Verificado** por
      `theOtherSidesFinalOfferLeavesOnlyAcceptAndReject` (al 200 %, a 320 dp),
      `theOtherSidesFinalOfferNeverOpensTheCounterForm` y
      `OfferMapperTest.aFinalOfferOnTheTableLeavesTheTurnButNoCounter`, con su par
      `anOfferThatIsNotFinalLeavesTheCounterOpen`.
- [x] Dado cualquier cliente, cuando intenta responder una última oferta con otro monto,
      entonces el motor lo rechaza con un error propio, y una oferta común sigue admitiendo respuesta.
      **Verificado con el mismo experimento**: responder la última oferta del profesional (como
      paciente), la del paciente (como profesional) y una primera oferta final dio
      `final_offer_admits_no_counter` las tres veces; el control, una contraoferta a una oferta común,
      entró. Un tercero que intentó la misma respuesta recibió el error genérico de seguridad a nivel
      de fila y no el nombrado, así que la guarda no abre un canal sobre el hilo ajeno. En el cliente,
      `aFinalOfferOnTheTableIsNeverAnsweredWithAnAmount`, `theProfessionalCannotAnswerThePatientsFinalOffer`
      y `OfferErrorMapperTest.anAnswerToAFinalOfferSaysSo`.
- [x] Dado que una oferta ya se envió, cuando alguien intenta quitarle o ponerle la marca,
      entonces se rechaza. **Verificado con el mismo experimento**: el paciente al desmarcar, y el dueño
      de la base, que pasa por encima de toda política, al desmarcar y al marcar, recibieron
      `issued_offer_cannot_be_edited`.
- [x] Dado una última oferta, cuando miro el hilo o la tarjeta de oferta del paciente,
      entonces dice «Última oferta». **Verificado** por `theOtherSidesFinalOfferLeavesOnlyAcceptAndReject`
      (insignia y estado), `myOwnFinalOfferIsWaitedOnAndSaysSo` y
      `aFinalOfferOnTheCardIsAcceptedOrViewedButNotNegotiated`, donde la tarjeta ofrece «Aceptar» y «Ver
      negociación», no «Negociar».
- [x] Dado una última oferta, cuando la acepto, entonces se crea la atención con su pago, como
      hoy; cuando la rechazo, el hilo se cierra y la solicitud sigue abierta para otros. **Verificado con
      el mismo experimento**: `accept_offer` sobre la última oferta del profesional dejó 1 servicio, y el
      profesional rechazó la última oferta del paciente actualizando 1 fila. `accept_offer` y el rechazo
      no cambiaron.
- **Retirado al programar (2026-11-25):** «Dado que escribo una contraoferta, cuando la otra parte
      manda antes su última oferta, entonces la mía se rechaza…». Esa carrera no existe: el hilo va
      por turnos, y en mi turno la otra parte no puede agregar nada. La marca se fija al insertar la
      oferta y la pantalla la lee con ella. Lo que sí queda es el rechazo del motor para cualquier otro
      cliente (criterio 3). Ver `docs/decisions.md`, 2026-11-25, HU-41.
- [x] Dado el 200 % de fuente y un teléfono de 320 dp, cuando uso la casilla y respondo una
      última oferta, entonces cada control se alcanza, se muestra y no se sale de los bordes.
      **Verificado** por `theFinalOfferMarkIsReachableOnTheFirstOfferFormAndTheRowTogglesIt` (la fila
      entera marca la casilla), `aMarkedCounterOfferSaysItIsTheLastOnItsButton` y las dos de arriba, y
      **mirando** las vistas previas a 320 dp en claro, oscuro y 200 %: «Enviando la última», «Última
      oferta recibida» y «Ofertas, última oferta». Al 200 % el texto de apoyo de la casilla envuelve en
      tres líneas y «Enviar última oferta» en dos, sin recortarse.

**Experimento SQL (2026-11-25).** Un solo bloque, como el paciente `ledezma.aramayo.73` y el profesional
`chris.ledezma.s` sobre tres solicitudes agendadas creadas dentro de la transacción, con la migración
aplicada en la misma transacción y `rollback` al final. Catorce resultados, todos los esperados. Sin
residuo después (0 solicitudes del experimento). Después se aplicó con `db push`.

**Mutaciones.** Sin la comprobación del caso de uso, con `canCounter` igual a `isMyTurn` y sin borrar la
marca al cancelar, fallaron siete pruebas: las dos del caso de uso, la del transformador, las dos del
modelo de vista y las dos de interfaz. Se restauró el código.

**Resultado (2026-11-25).** `./gradlew build` terminó sin error: **1305 pruebas, 0 fallos, 0 omitidas**, y
`ktlintCheck` sin hallazgos. La historia aportó 16 pruebas.

**Qué no cubre ninguna prueba.** El aviso push, que no cambió (FA-24). Una versión instalada antes de
HU-41 no lee la marca: mostraría «Contraofertar», el motor la rechazaría y ella lo diría como «error
inesperado», porque su traductor de errores no conoce la etiqueta. Con una sola versión instalada en los
emuladores no se da.

**Recorrido del autor (2026-11-25).** La historia es crítica, así que pidió emulador. El autor la recorrió
con dos emuladores, el paciente `ledezma.aramayo.73` y el profesional `chris.ledezma.s`, siguiendo los nueve
pasos que se le entregaron:
- una primera oferta común y una contraoferta del paciente marcada como la última, que el profesional solo
  pudo aceptar o rechazar, y rechazó;
- una primera oferta del profesional marcada como la última, que en la tarjeta del paciente ofrecía «Aceptar»
  y «Ver negociación» pero no «Negociar»;
- la repetición con la letra al máximo y el tema oscuro.

Lo informó **sin observaciones**, y con eso se cerró la historia.

### HU-29 · Calificar al profesional `[x]` — 2026-11-26 — 5 puntos

> Como **paciente**, quiero **calificar la atención recibida**, para **ayudar a
> otros pacientes a decidir**.

**Origen.** Es la historia que cierra lo que HU-12 dejó abierto: la ficha ya mostraba los comentarios, pero el
remoto no tenía ninguno y no podía tenerlo.

**Decisiones del autor (2026-11-26).** La calificación vive en una **tarjeta de la atención completada**; tocar una
estrella abre la pantalla «Calificar la atención» con esa estrella ya elegida. El **comentario es opcional**. Enviar
**pide confirmación**, porque es permanente y pública. **Sin plazo.** **Sin aviso push** al profesional (FA-25), y
**el profesional no ve** lo que le calificaron. La marca «Por calificar» de «Mis atenciones» la trae HU-31. Y, ya
programando, **se cierra la lectura directa de `reviews`** (ver «Lo que encontró el experimento»).

**Decisiones técnicas, a veto del autor**

- Una migración, `hu29_rate_the_professional`: un disparador sella `created_at` y `visible`; `my_attention` devuelve la
  calificación propia; `reviews` solo la lee su autor. La política de inserción y el recálculo de la reputación no
  cambian.
- `SubmitReviewUseCase` relee la atención y toma el servicio y el destinatario de ella, nunca de la pantalla.
- Sin errores con nombre en el motor: la unicidad dice «Ya calificaste» y el rechazo de seguridad dice «No puedes
  calificar esta atención».
- `RateAttentionRoute(requestId, rating)` y su pantalla están pensadas para que HU-30 las reutilice.

**Requisitos:** RF-12.1, RF-12.3, RN-10, INV-11, INV-13.

**Prototipo.** Lienzo «HU-29 — Calificar al profesional», tableros C1 a C7. **Aprobado por el autor el 2026-11-26.**
Dos diferencias con lo aprobado, ambas al programar: la estrella vacía es un contorno y no un relleno gris, y se
quitó del tablero C4 la fecha relativa de «Enviada hace un momento».

**Criterios de aceptación**

- [x] Dada una atención completada que no califiqué, cuando la abro, entonces veo la tarjeta, elijo de una a cinco
      estrellas y escribo un comentario si quiero. **Verificado** por
      `theRatingCardOfACompletedAttentionKeepsItsFiveStarsOnScreen` y `tappingAStarOnTheCardOpensTheRatingWithThatStar`
      (a 320 dp y al 200 %), `theStarTappedOnTheAttentionArrivesAlreadyChosen` y
      `theSubmitButtonIsOffUntilAStarIsChosenAndTheLabelWaitsForIt`. Sin estrellas el envío no se pulsa.
- [x] Dado que envío, cuando confirmo, entonces se guarda y la atención muestra «Tu calificación» sin opción de
      cambiarla. **Verificado** por `sendingAsksForConfirmationFirstAndSendsNothingYet`,
      `confirmingSendsTheRatingOnceAndLeavesTheScreen`, `aSecondTapOnConfirmWhileTheFirstIsInFlightSendsNothingMore` y
      `anAttentionAlreadyRatedShowsWhatIRatedAndNoStarsToTap`. Con el experimento: `my_attention` devolvió 4 estrellas, el
      comentario y el año de la fecha.
- [x] Dado que ya califiqué esa atención, cuando intento calificar de nuevo, entonces se rechaza. **Verificado con
      experimento SQL el 2026-11-26** contra el remoto: el segundo insert del mismo autor y servicio dio `23505`. En el
      cliente, `anAttentionAlreadyRatedIsNotRatedTwiceAndNothingIsSent`,
      `aSecondRatingOfTheSameAttentionSaysItWasAlreadyRated` y `canRate`, que no la ofrece de nuevo.
- [x] Dado que la atención fue cancelada o no terminó, cuando intento calificar, entonces se rechaza. **Verificado con
      el mismo experimento**: sobre una atención cancelada, el insert dio `42501`. En el cliente,
      `anAttentionThatIsNotCompletedIsNeverRated` (asignada, en curso y cancelada) y `noOneRatesAnAttentionThatIsNotCompleted`.
- [x] Dado que califico, cuando otro paciente abre la ficha del profesional, entonces ve mi comentario. **Verificado con
      el experimento**: un tercero leyó **2** filas de `professional_reviews` del profesional. **Recorrido en el
      emulador el 2026-11-26**, que es lo que HU-12 dejó pendiente: el comentario se vio en la ficha sin el nombre del autor.
- [x] Dado que registro mi calificación, cuando se guarda, entonces el promedio y el total de **calificaciones** del
      profesional se recalculan sin intervención de la aplicación. **Verificado con el experimento**: de `0.00` y `0` pasó
      a `4.00` y `1` con la primera, y a `2.50` y `2` con una segunda de 1 estrella. **Corrección al criterio original**: el
      total de *atenciones* no cambia con la calificación, porque ya se contó al completarse la atención.
- [x] Dado que un cliente intenta fijar la fecha o esconder la calificación, cuando inserta, entonces el motor lo
      ignora. **Criterio agregado al programar.** **Verificado con el experimento**: un insert con `created_at` de 2020 y
      `visible = false` quedó con el año actual y visible.
- [x] Dado cualquier cliente, cuando intenta calificar una atención ajena, nombrar a otro destinatario o escribir como
      otra persona, entonces se rechaza. **Verificado con el experimento**: un tercero, un destinatario distinto y un autor
      falsificado dieron `42501` los tres. Fuera de rango, `6` estrellas y un comentario de 1001 caracteres dieron `23514`.
      El control, una calificación de 1 estrella sin comentario, entró.
- [x] Dado que alguien quiere cambiar o borrar una calificación enviada, cuando lo intenta, entonces no pasa. **Verificado
      con el experimento**: el autor actualizó **0** filas y borró **0** (no hay política de actualización ni de borrado).
- [x] Dado que no soy el autor, cuando leo la tabla `reviews`, entonces no veo la calificación ni su autor. **Criterio
      agregado al programar.** **Verificado con el experimento**: antes del cambio un tercero leía 2 filas con su `author_id` y
      el profesional calificado leía la del paciente; después, ambos leen **0**, el autor lee las suyas (**2**) y el profesional
      sigue viendo **2** por su proyección pública. La calificación del paciente no vuelve al profesional por `my_attention`
      (`my_rating` vacío).
- [x] Dado el 200 % de fuente y un teléfono de 320 dp, cuando uso las dos pantallas, entonces cada control se alcanza, se
      muestra y no se sale de los bordes. **Verificado** por las 9 pruebas de `RateAttentionScreenLargeFontTest` y las 5
      nuevas de `AttentionScreenLargeFontTest`, y **mirando** las vistas previas a 320 dp al 200 %: las cinco estrellas caben
      en la tarjeta y no crecen, el título y el nombre se parten sin perderse, y el contenido largo se desplaza bajo el botón fijo.

**Lo que encontró el experimento.** Con las políticas que tenía `reviews`, cualquier usuario autenticado leía todas las
calificaciones públicas de un profesional **con su `author_id`**, y el profesional calificado leía **quién** lo calificó.
La decisión de HU-12 («sin su autor») la sostenía la proyección y no la tabla. Se preguntó al autor y se cerró en esta
misma migración, aún sin aplicar. Ver `docs/decisions.md`, 2026-11-26, HU-29.

**Experimento SQL (2026-11-26).** Un solo bloque, como el paciente `ledezma.aramayo.73` y el profesional
`chris.ledezma.s` sobre sus atenciones reales, con la migración aplicada en la misma transacción y `rollback` al final.
Veinte resultados, todos los esperados, y **dos corridas**: la primera midió la lectura abierta de la tabla y la segunda,
con la migración completa, la cerró. Sin residuo después (0 calificaciones, 0 en el total del profesional). Después se
aplicó con `db push`.

**Mutaciones.** Trece, cada una con su prueba que la mata: sin la comprobación de que se puede calificar, sin la de que ya
se calificó, enviando el identificador equivocado, `canRate` sin el lado del paciente y sin el estado completado, el modelo de
vista sin la guarda de la confirmación y confirmando de una vez, aceptando una estrella fuera de rango, el traductor sin la
unicidad, el transformador conservando el comentario en blanco, el selector enviando la estrella equivocada, la tarjeta
mostrada al profesional y el límite del comentario subido a 1001. **Una sobrevivió la primera vez**: las pruebas del
comentario usaban la propia constante, así que subirla no las rompía y el motor sí habría rechazado 1001. Se agregó
`theLimitIsTheOneThatTheCheckOnTheColumnEnforces`, con el número escrito, y la mutación murió.

**Resultado (2026-11-26).** `./gradlew build` terminó sin error: **1366 pruebas, 0 fallos, 0 omitidas**, y `ktlintCheck` y `lint`
sin hallazgos. La historia aportó 61 pruebas.

**Qué no cubre ninguna prueba.** El texto recortado dentro de su contenedor, que se miró en las vistas previas. La
fecha de la pantalla, que en la máquina virtual de Java sale en inglés. El teclado abierto sobre el comentario, que no
existe en Robolectric. Y la disposición real con la tipografía Inter.

**Lo que el diseño dejó sin ver.** Al enviar, la pantalla vuelve a la atención y la relee al reanudarse; no hay aviso
pasajero de «Calificación enviada», porque la propia tarjeta «Tu calificación» lo dice. La unicidad desde dos teléfonos
a la vez se verificó en el motor, no en un recorrido.

**Recorrido del autor (2026-11-26).** La historia es crítica («Calificación, que es irreversible»), así que pidió
emulador. El autor la recorrió con dos emuladores, el paciente `ledezma.aramayo.73` y el profesional `chris.ledezma.s`,
siguiendo los quince pasos que se le entregaron: la tarjeta de cinco estrellas de contorno en la atención completada, la
pantalla con la estrella tocada ya elegida y su etiqueta, el comentario, la confirmación con su «Volver», «Tu calificación»
sin estrellas para tocar, la calificación sin comentario, la ficha del profesional, la atención cancelada sin tarjeta, la
atención del profesional sin tarjeta, y la repetición con la letra al máximo, el tema oscuro y sin red. **Cambió algunas
de las atenciones nombradas por otras**, y lo hizo completo. Lo informó **sin observaciones**, y con eso se cerró la
historia.

**Lo que quedó en el remoto.** Tres calificaciones, de tres atenciones distintas del mismo profesional: 4 estrellas con
comentario (Aplicación de inyectables, Bs 35,00), 5 estrellas sin comentario (Aplicación de inyectables, Bs 55,00) y 3
estrellas con comentario (Curación de heridas, Bs 95,00). Todas visibles, y el motor recalculó solo el promedio del
profesional a **4,00** con **3** calificaciones, que es lo que da (4 + 5 + 3) / 3. Son evidencia y no se limpian: el motor
no deja borrarlas, a propósito. Son 3 y no las 2 de la guía porque el autor calificó una atención más de las previstas.

### HU-30 · Calificar al paciente `[x]` — 2026-11-27 — 5 puntos

> Como **profesional**, quiero **calificar al paciente atendido**, para **que otros
> profesionales tengan referencia antes de acudir a un domicilio**.

**Origen.** Era de 3 puntos. Al planificar, el autor eligió que la reputación se vea en la tarjeta de la bandeja y en el
detalle antes de ofertar, y eso cambia dos funciones del motor y las tres pantallas donde el profesional decide: subió a 5.

**Decisiones del autor (2026-11-27).** La reputación se ve en la **tarjeta de la bandeja** (también en «Solicitudes cerca de
ti» del Inicio) y en el **detalle** antes de ofertar. Los otros profesionales ven **solo el promedio y el total**; el
comentario lo leen únicamente su autor y el administrador. **El paciente no ve** lo que recibió ni su propia reputación. El
flujo de calificar es **el mismo de HU-29**, con otros textos. Y, al aprobar el plan, **se deja** que el paciente pueda leer
su propio promedio con una consulta a mano (FA-27).

**Decisiones técnicas, a veto del autor**

- Una migración, `hu30_patient_reputation_in_the_inbox`: `request_inbox` e `inbox_request` devuelven `patient_rating` y
  `patient_total_reviews`, y siguen sin devolver quién es el paciente. La política de inserción y el recálculo no cambian.
- `canRate` admite los dos lados y `iAmThePatient` decide los textos. Se reutiliza `RateAttentionScreen`.
- `PatientReputation` en los modelos de la bandeja y del detalle; sin calificaciones es «Paciente sin calificaciones», nunca un cero.

**Requisitos:** RF-12.2, INV-11, INV-13, INV-17, RN-14.

**Prototipo.** Lienzo «HU-29 y HU-30 — Calificaciones», tableros D1 a D4. **Aprobado por el autor el 2026-11-27.** Una
diferencia con lo aprobado, al programar: en la tarjeta de la bandeja la línea de reputación va al pie, bajo el presupuesto
y no sobre la descripción, porque `ServiceCard` es la tarjeta de todas las listas y su pie ya admite un contenido propio.

**Criterios de aceptación**

- [x] Dada una atención completada que no califiqué, como profesional, cuando la abro, entonces veo «¿Cómo fue atender a…?»,
      elijo de una a cinco estrellas y escribo un comentario si quiero. **Verificado** por
      `theProfessionalOfACompletedAttentionIsAskedHowItWasToAttendThePatient` (a 320 dp y al 200 %),
      `theProfessionalIsToldThePatientWillNotSeeTheRatingAndWhatOthersWillSee`,
      `theProfessionalsConfirmationSaysWhatOtherProfessionalsWillSee` y su par sin comentario,
      `theProfessionalsRatingTravelsToThePatientOfTheAttention` y `theProfessionalRatesThePatientOfTheAttention`.
- [x] Dado que intento calificarme a mí mismo, cuando se procesa, entonces se rechaza. **Verificado con experimento SQL el
      2026-11-27** contra el remoto: por la política dio `42501` y como dueño de la base, que pasa por encima de toda política,
      la restricción `author_is_not_recipient` dio `23514`.
- [x] Dado que califico, cuando otro profesional recibe una solicitud de ese paciente, entonces ve su reputación. **Verificado
      con el mismo experimento**: antes de calificar, la bandeja y el detalle dijeron `0.00` y `0` calificaciones; después de la
      primera, `4.00` y `1`; con una segunda de 2 estrellas, `3.00` y `2`. En el cliente,
      `aRatedPatientReachesTheModelWithTheirAverageAndCount`, `aRatedPatientReachesTheDetailWithTheirAverageAndCount`,
      `theCardSaysHowManyTimesAndHowWellThePatientWasRated`, `theDetailBeforeOfferingSaysHowThePatientHasBeenRated` y
      `theRequestsNearbySayHowTheirPatientsWereRated`. Un paciente sin calificaciones dice «Paciente sin calificaciones» y no
      un cero (`aPatientNobodyRatedSaysSoInsteadOfShowingAZero`).
- [x] Dado que un profesional califica a un paciente, cuando se recalcula, entonces cambia la reputación del paciente y nunca la
      del profesional como profesional. **Verificado con el experimento** (INV-17): el total de `patients` del paciente pasó de 0
      a 1 y el de `professionals` del profesional siguió en 3; el profesional como paciente siguió en 0.
- [x] Dado que soy el paciente, cuando leo lo que recibí, entonces no lo veo. **Verificado con el experimento**: el paciente leyó
      **0** filas de `reviews` sobre él, `my_attention` le devolvió `my_rating` vacío y la proyección pública, 0 filas. El profesional
      sí leyó la suya (`my_rating` = 4, 2 filas, las que escribió). **Límite conocido** (FA-27): su propia fila de `patients`
      sigue legible con una consulta a mano.
- [x] Dado cualquier cliente, cuando abre la bandeja o el detalle, entonces no recibe quién es el paciente. **Verificado con el
      experimento**: ni `request_inbox` ni `inbox_request` devuelven una columna con el identificador ni el nombre del paciente, y un
      tercero que abre el detalle recibe **0** filas y no ve la solicitud en su bandeja.
- [x] Dado una calificación del profesional, cuando se intenta duplicarla, calificar una atención cancelada, a un tercero o con
      un puntaje fuera de rango, entonces se rechaza. **Verificado con el mismo experimento**: duplicado `23505`, cancelada `42501`,
      tercero `42501`, destinatario equivocado `42501` y 6 estrellas `23514`. El control, una segunda atención con 2 estrellas y
      sin comentario, entró.
- [x] Dado el 200 % de fuente y un teléfono de 320 dp, cuando uso la tarjeta, el detalle y la calificación del profesional,
      entonces cada control se alcanza, se muestra y no se sale de los bordes. **Verificado** por las pruebas de interfaz de la
      bandeja, el detalle, el Inicio y la atención, y **mirando** las vistas previas: la insignia baja a su propia línea y el texto
      envuelve sin recortarse en el detalle y en la calificación del profesional.

**Experimento SQL (2026-11-27).** Un solo bloque, como el profesional `chris.ledezma.s` y el paciente `ledezma.aramayo.73` sobre sus
atenciones reales y una solicitud agendada creada dentro de la transacción, con la migración aplicada en la misma transacción y
`rollback` al final. Veinticinco resultados, todos los esperados. Sin residuo después (3 calificaciones, 0 solicitudes del
experimento, el total del paciente en 0). Después se aplicó con `db push`.

**Mutaciones.** Ocho, cada una con su prueba que la mata: `canRate` de nuevo solo del paciente, un conteo sin promedio aceptado, un
paciente sin calificaciones contado como calificado, la tarjeta, el detalle y el Inicio sin la reputación, y los textos del paciente
mostrados al profesional en la tarjeta y en la confirmación.

**Resultado (2026-11-27).** `./gradlew build` terminó sin error: **1385 pruebas, 0 fallos, 0 omitidas**, y `ktlintCheck` y `lint` sin
hallazgos. La historia dejó 19 pruebas más que HU-29: agregó 22 y reemplazó 3 que decían «el profesional
no califica».

**Qué no cubre ninguna prueba.** El texto recortado dentro de su contenedor, que se miró en las vistas previas; el diálogo de la
confirmación, que el renderizador de capturas no dibuja; y que la reputación vista por «otro profesional» sea de otro: en el
remoto hay un solo profesional aprobado, así que el recorrido lo hace la misma cuenta.

**Recorrido del autor (2026-11-27).** La historia es crítica («Calificación, que es irreversible»), así que pidió emulador. El
autor la recorrió con dos emuladores, el profesional `chris.ledezma.s` y el paciente `ledezma.aramayo.73`, siguiendo los trece pasos
que se le entregaron: la tarjeta «¿Cómo fue atender a…?», la pantalla con sus textos para el profesional, la confirmación, «Tu
calificación», la atención del paciente sin rastro de lo recibido, la cita agendada, y la reputación en «Solicitudes cerca de ti», en
la tarjeta de la bandeja y en el detalle, con la letra al máximo y el tema oscuro. Lo informó **sin observaciones**, y con eso se
cerró la historia.

**Lo que quedó en el remoto.** Una calificación nueva, del profesional al paciente: **4 estrellas con comentario, sobre la atención de
Aplicación de inyectables de Bs 55,00**. Es otra de las que se indicaron (Bs 45,00 del 24 de noviembre): el autor cambió una atención
por otra. El motor recalculó solo la reputación del paciente a **4,00** con **1** calificación, y la del profesional como profesional
siguió en **4,00** con **3**, que es lo que exige INV-17. Son evidencia y no se limpian.

### HU-31 · Consultar mi historial de atenciones `[x]` — 2026-11-28 — 5 puntos

> Como **paciente**, quiero **ver todas las atenciones que recibí**, para
> **consultar lo que se hizo y volver a contactar a quien me atendió bien**.

**Decisiones del autor (2026-11-28).** El historial es «Mis atenciones», que ya existía (HT-26, HT-27); la tarjeta gana la marca de
la calificación (estrellas propias, «Por calificar» o nada), vale para los dos lados y toda la tarjeta abre la atención. Registrado en
`docs/decisions.md`, 2026-11-28. Prototipo aprobado: tableros E1 a E3 de «HU-29 a HU-31».

**Criterios de aceptación**

- [x] Dado que tuve atenciones, cuando abro mi historial, entonces las veo con
      fecha, profesional, servicio, monto, estado y mi calificación. **Verificado con el experimento SQL**: la lista del paciente
      devolvió las 10 atenciones con monto y estado, y `my_rating` en las 3 que calificó (5, 4 y 3) y vacío en las demás, ninguna
      de ellas sin completar. En el cliente, `theRatingOfTheReaderReachesTheSummary`,
      `aCompletedAttentionWithoutMyRatingIsToRate`, `aCompletedAttentionShowsTheRatingGivenInsteadOfToRate`,
      `anAttentionThatCannotBeRatedYetHasNoMark` y `aRatedAttentionShowsMyStarsAndAnUnratedOneSaysItIsToRate`.
- [x] Dado que abro una atención del historial, cuando la consulto, entonces accedo
      a su conversación, donde está el detalle de lo realizado. **Ya cumplido por HT-26 y HT-27**, que hacen que cada tarjeta abra
      la atención y esta tenga «Conversación» en cualquier estado (`tappingACardOpensItsAttention`).
- [x] El historial está paginado y ordenado de la más reciente a la más antigua. **Verificado con el experimento**: 0 pares fuera
      de orden, un límite de 2 devolvió 2 filas y un desplazamiento enorme devolvió 0. **Límite**: con solo 10 atenciones en el
      remoto, el tope de 100 por página no se pudo demostrar cortando, solo que un límite de un millón no falla.
- [x] Dado que un profesional cambia su tarifa, cuando consulto una atención
      pasada, entonces el monto no cambia. **Verificado con el experimento** (`historicalServiceKeepsItsFrozenAmountAfterRateChange`,
      INV-04): se sumaron 500 a la tarifa base y al precio de referencia de cada servicio del profesional, y los diez montos de la lista
      fueron idénticos. El paciente y el profesional intentaron reescribir `final_amount_bob` y el motor respondió «permission denied»
      a los dos; después, 0 servicios con el monto cambiado.
- [x] El profesional ve en su lista la calificación que él dio, y nunca la que recibió. **Verificado con el experimento** (INV-17): el
      profesional leyó `my_rating` solo en la atención que él calificó (4) y vacío en las otras dos que el paciente calificó, y el
      paciente que pidió el lado del profesional leyó 0 filas, igual que el profesional que pidió el del paciente y un tercero.
- [x] Dado el 200 % de fuente y un teléfono de 320 dp, cuando uso la lista, entonces cada control se alcanza, se muestra y no se sale de
      los bordes. **Verificado** por `aRatedAttentionShowsMyStarsAndAnUnratedOneSaysItIsToRate` y **mirando** las vistas previas en
      claro, oscuro y al 200 %: las estrellas, «Tu calificación» y «Por calificar» caben dentro de la tarjeta y el rótulo baja a su
      propia línea cuando no cabe junto a las estrellas.

**Experimento SQL (2026-11-28).** Un solo bloque, como `ledezma.aramayo.73` y `chris.ledezma.s` sobre sus atenciones reales, con la
migración aplicada en la misma transacción y `rollback` al final. Diecisiete resultados, todos los esperados. Sin residuo. Después se
aplicó con `db push`. No fue necesario crear datos: el remoto ya tenía atenciones completadas, canceladas y asignadas, con y sin
calificación.

**Mutaciones.** Diez, todas muertas: «Por calificar» para cualquier estado, el estado comprobado antes que la calificación, el rango del
mapeador sin comprobar o con sus extremos corridos (0 a 5 y 1 a 6), la calificación descartada por el mapeador, las estrellas
quitadas, «Por calificar» sin dibujar, la tarjeta que ignora la marca y la ranura sin invocar.

**Resultado (2026-11-28).** `./gradlew build` terminó sin error: **1393 pruebas, 0 fallos, 0 omitidas**, y `ktlintCheck` y `lint` sin
hallazgos. La historia dejó 8 pruebas más que HU-30: 3 del dominio, 3 del mapeador y 2 de interfaz.

**Qué no cubre ninguna prueba.** El texto recortado dentro de su contenedor, que se miró en las vistas previas. Y el tope de 100 por
página, que el remoto no tiene filas para demostrar. El catálogo de capturas dejó seis vistas previas sin renderizar (diálogos y
botones en espera de otras pantallas); no son de esta historia y ya eran un límite del renderizador.

**Recorrido del autor (2026-11-28).** Aun sin ser una historia crítica, el autor la recorrió con dos emuladores, el paciente `ledezma.aramayo.73` y el profesional `chris.ledezma.s`, siguiendo los catorce pasos que se le entregaron: las estrellas propias en las completadas calificadas, «Por calificar» en las otras, las canceladas y asignadas sin marca, la calificación de una atención desde su tarjeta y el regreso a la lista, la conversación de una atención cancelada, el monto congelado tras cambiar la tarifa del profesional, la lista del profesional con la calificación que él dio y ninguna de las que recibió, y la letra al máximo con el tema oscuro. Lo informó **sin observaciones**, y con eso se cerró la historia.

**Lo que quedó en el remoto.** Una calificación nueva, del paciente al profesional: **5 estrellas sobre la atención de Aplicación de inyectables de Bs 45,00 del 4 de noviembre (09:14)**, que estaba «Por calificar». Con ella el profesional queda con **4 calificaciones** como profesional, y las de Bs 35,00 (4), Bs 55,00 (5), Bs 95,00 (3) y Bs 45,00 (5) dan un promedio de **4,25**. Sin calificar por el paciente queda solo la de Bs 45,00 del 4 de noviembre a las 00:42. La reputación del paciente sigue en 4,00 con 1. Son evidencia y no se limpian.

**Requisitos:** RF-13.1, RF-13.4, RNF-08, INV-04.

### HU-32 · Consultar mi historial e ingresos `[x]` — 2026-11-29 — 5 puntos

> Como **profesional**, quiero **ver mis atenciones con su detalle económico**,
> para **llevar el control de mi trabajo independiente**.

**Decisiones del autor (2026-11-28).** Los ingresos van sobre «Mis atenciones» del profesional: el filtro y un resumen con
«Cobrado» y «Por cobrar» son las primeras filas de la lista. El filtro tiene los atajos «Todo», «Este mes», «Mes anterior» y
«Elegir fechas», y empieza en «Todo». Filtra por la fecha que muestra la tarjeta. En una completada, el estado del pago reemplaza
al rótulo «Acordado», y solo lo ve el profesional. Registrado en `docs/decisions.md`, 2026-11-28. Prototipo aprobado: tableros F1 a
F5 del lienzo «HU-29 a HU-32».

**Criterios de aceptación**

- [x] Dado que atendí pacientes, cuando abro mi historial, entonces veo cada
      atención con su monto y el estado de su pago. **Verificado con el experimento SQL**: `my_attentions` devolvió el estado del
      pago de las diez atenciones del profesional. En el cliente, `PaymentMarkTest` recorre los ocho estados del pago, y
      `eachCompletedCardSaysWhereItsPaymentStands` muestra «Cobrado», «Por confirmar», «En revisión» y «No pagado» en lugar de
      «Acordado» al 200 %. `thePatientsCardSaysNothingAboutThePayment` comprueba que la tarjeta del paciente no cambia.
- [x] Dado que abro mi historial, cuando consulto el resumen, entonces veo el total
      del período. **Verificado con el experimento**: `my_income` devolvió Bs 175,00 cobrado y Bs 55,00 por cobrar en todo el
      historial y en noviembre, y cero en octubre, que solo tiene canceladas. La misma regla aplicada a las filas de la lista dio las
      mismas dos sumas. Un cobro declarado dentro de la transacción las movió a Bs 230,00 y cero, y subir 500 a todas las tarifas no
      las cambió (INV-04). El paciente, un tercero y una sesión anónima no leen nada. En el cliente,
      `theProfessionalReadsTheSumsWithTheFirstPage`, `choosingThisMonthAsksTheListAndTheSumsForTheSameDays` y
      `aFailedSumFailsTheReadInsteadOfShowingNoIncome`.
- [x] El historial está paginado y filtrable por rango de fechas. **Verificado con el experimento**: noviembre devolvió 8
      atenciones y octubre 2, ninguna fuera del rango. El borde del rango cuenta el primer instante y excluye el último. La llamada
      con tres argumentos de una aplicación ya instalada sigue devolviendo las diez. El tope de 100 se mantiene. En el cliente:
      - `IncomePeriodTest`: los atajos, el mes anterior de enero, el último día de cada mes y el rango en La Paz;
      - `theNextPageAsksForTheRangeOfTheListOnScreen`;
      - `aRangeWithoutAttentionsKeepsTheFilter`;
      - `aRefreshUnderWayDoesNotUndoANewFilter`;
      - `applyWaitsForTheSecondDay` y `aRangeWithoutAttentionsOffersToSeeEverything`.

**Experimento SQL (2026-11-28).** Un solo bloque, como `chris.ledezma.s` y `ledezma.aramayo.73` sobre sus atenciones reales, con la
migración aplicada en la misma transacción y `rollback` al final. Diecisiete resultados, todos los esperados. Sin residuo. Después
se aplicó con `db push`.

**Mutaciones.** Dieciséis, todas muertas:
- `PROFESSIONAL_CONFIRMED` contado como por cobrar;
- la marca en cualquier estado;
- la disputa como «Por cobrar»;
- el mes anterior igual al actual;
- el último día excluido;
- el fin de mes fijo en 30;
- un estado de pago desconocido leído como nulo;
- la página siguiente sin rango;
- las sumas pedidas para todo;
- el paciente leyendo ingresos;
- la relectura vieja que no se descarta;
- el rango vacío convertido en «sin atenciones»;
- la tarjeta del paciente con el pago;
- la tarjeta que ignora el rótulo;
- «Aplicar» con una sola fecha;
- «Ver todo» que no pide nada.

La primera versión de la primera mutación no compiló, porque el `when` exhaustivo ya impide olvidar un estado. Se reescribió para
mover el estado de grupo. «Aplicar» con una sola fecha sobrevivió en la primera pasada: ninguna prueba elegía un solo día. Por eso
se agregó `applyWaitsForTheSecondDay`.

**Resultado (2026-11-28).** `./gradlew build` terminó sin error: **1425 pruebas, 0 fallos, 0 omitidas**. `ktlintCheck` no tuvo
hallazgos y `lint` no tuvo errores; sus 96 avisos son anteriores y ninguno cae en lo que tocó la historia. La historia dejó 32
pruebas más que HU-31: 13 del dominio, 4 del mapeador, 7 del modelo de vista y 8 de interfaz.

**Qué no cubre ninguna prueba.**
- El texto recortado dentro de su contenedor, que se miró en las vistas previas del profesional en claro, oscuro, al 200 % y con
  un rango vacío.
- El calendario a pantalla completa, que el catálogo de capturas no dibuja porque es un diálogo. Que su texto ya no se desplace
  se confirma en el emulador. Lo cubren
  `choosingDatesOpensTheCalendarThatNeedsBothDays` y `applyWaitsForTheSecondDay`, que pulsan los días con su acción de clic: bajo
  Robolectric, un toque inyectado no llega a la ventana del diálogo.
- «Por confirmar» y «En revisión» en el remoto, que no tiene pagos en esos estados.

**Recorrido del autor (2026-11-29).** El autor recorrió la historia con dos emuladores, el profesional `chris.ledezma.s` y el
paciente `ledezma.aramayo.73`, y dejó dos observaciones:
- El resumen se confundía con las tarjetas de las atenciones.
- Al elegir fechas, la línea «Fecha de inicio – Fecha de fin» del calendario se desplazaba con cada toque, en fuente normal y en
  grande.

Eligió la opción recomendada en las dos:
- El resumen tiene ahora el relleno celeste del tema y el ícono de pagos.
- El calendario quedó sin esa línea y sin el lápiz de escribir las fechas.

Como el verde de «Cobrado» no alcanzaba el contraste sobre el relleno en claro (4,36:1), en el resumen usa el verde profundo del
tema (7,6:1). Las vistas previas se miraron otra vez en claro, oscuro y al 200 %. Registrado en `docs/decisions.md`, 2026-11-28,
HU-32, «Cambios tras el recorrido del autor».

Después volvió a recorrer los dos cambios en el emulador, en fuente normal y al 200 %, y los informó **sin observaciones**. Con
eso se cerró la historia.

**Lo que quedó en el remoto.** Solo la migración `hu32_income_and_date_range`. El recorrido no confirmó cobros ni cambió datos.
La atención de Aplicación de inyectables de Bs 55,00 sigue con el pago pendiente, disponible para un próximo recorrido de pago.

**Requisitos:** RF-13.2, RF-13.4, RNF-08.

### HU-33 · Consultar el registro centralizado `[ ]` — 4 puntos

> Como **administrador**, quiero **ver todas las solicitudes y atenciones de la
> plataforma**, para **supervisar la operación**.

**Criterios de aceptación**

- [ ] Dado que abro el registro, cuando lo consulto, entonces veo solicitudes y
      atenciones con estado, participantes y montos.
- [ ] Dado que filtro por estado o por rango de fechas, cuando aplico el filtro,
      entonces los resultados se ajustan.
- [ ] Dado que soy administrador, cuando abro cualquier registro, entonces no veo
      el contenido de las conversaciones.

**Requisitos:** RF-13.3, RN-11, INV-12.

## Incremento del sprint

El sistema está funcionalmente completo: buscar, solicitar, negociar, comunicar,
atender, pagar, calificar y consultar. **Listo para validación con usuarios reales.**

## Retrospectiva

_Completar al cerrar el sprint._

---

# Sprint 10 — Validación con usuarios reales

**Objetivo del sprint.** Validar el sistema con pacientes y profesionales reales y
producir la evidencia empírica del informe.

**Objetivo específico.** 6 · Ejecutar las pruebas finales con datos reales.

Este sprint no agrega funcionalidad. Contiene tareas de validación y las
correcciones que surjan de ella.

## Tareas

### HT-10 · Preparación de la distribución `[ ]`

Versión firmada, verificación de la autenticación con la clave de publicación,
configuración de App Distribution y del grupo de evaluadores.

- [ ] La versión firmada autentica correctamente con Google
- [ ] Los evaluadores reciben la invitación y pueden instalar
- [ ] La pantalla de consentimiento de OAuth está **en producción**. Google lo exige
      con una página principal y una política de privacidad publicadas, y la
      política es también el destino del botón «Política de privacidad» de la
      bienvenida, que hoy no lleva a ningún lado. El texto lo redacta y revisa el
      autor. Viene de HT-22: hasta el 2026-10-23 el ingreso funcionaba en «Prueba»
      con la lista de usuarios de prueba vacía, pero nada garantiza que Google lo
      siga permitiendo. Debe quedar hecho antes de HT-13.
- [ ] `platform_settings.subscription_required` está apagado en el remoto durante el
      piloto. Por App Distribution nadie puede comprar la suscripción, y con el cobro
      encendido los profesionales desaparecerían al vencer su prueba (HU-38).

### HT-11 · Datos iniciales `[ ]`

Catálogo de tipos de servicio poblado e incorporación manual de entre veinte y
treinta profesionales reales.

- [ ] Al menos veinte profesionales verificados y georreferenciados
- [ ] Cobertura de los tipos de servicio previstos

> Sin oferta disponible no hay nada que probar. Es trabajo de campo, no de
> programación, y determina el resultado de la validación más que cualquier
> decisión técnica.

### HT-12 · Instrumentación de métricas `[ ]`

Registro de los eventos necesarios para calcular los indicadores.

- [ ] Los eventos permiten reconstruir cada indicador de la tabla siguiente

### HT-13 · Ejecución de la prueba `[ ]`

Período de uso real con seguimiento de incidencias.

- [ ] Consentimiento informado firmado por los participantes
- [ ] Al menos doce participantes activos durante el período
- [ ] Registro de incidencias mantenido

### HT-14 · Corrección de defectos `[ ]`

Resolución de los fallos detectados.

- [ ] Los defectos bloqueantes están corregidos y verificados

### HT-15 · Informe de resultados `[ ]`

Análisis de métricas, contraste con los requisitos no funcionales y redacción del
capítulo de validación.

- [ ] Cada indicador tiene su valor medido
- [ ] Cada requisito no funcional está contrastado contra su criterio

## Indicadores a medir

| Indicador | Requisito que verifica |
|---|---|
| Tiempo desde publicación hasta primera oferta, mediana y percentil 90 | RF-07, RF-08 |
| Proporción de solicitudes que alcanzan acuerdo | RF-08 |
| Número de rondas de negociación hasta el acuerdo | RF-08.2 |
| Proporción de profesionales notificados dentro del radio | RF-09.4, RN-02 |
| Latencia de la búsqueda por cercanía | RNF-01 |
| Tiempo de arranque en frío | RNF-02 |
| Tamaño de la aplicación descargada | RNF-03 |
| Puntaje SUS por rol | RNF-07 |

---

# Sprint 11 — Publicación y suscripción en Google Play

**Objetivo del sprint.** La aplicación se publica en Google Play y el profesional
compra y renueva su suscripción desde ella.

**Objetivo específico.** 4 · Controles de confirmación y validación mutua de pagos.

**Puntos:** por estimar en su Sprint Planning. Las historias de abajo son la propuesta
del 2026-11-22, al cambiar el modelo de negocio (`docs/decisions.md`, esa fecha).

**Condición de entrada.** La cuenta de organización de Google Play, con su número
D-U-N-S, y el perfil de pagos de comerciante en Bolivia. Sin ellas el sprint no puede
empezar: Play Billing solo se prueba con una versión subida a un canal de prueba de
Play Console. **Si no llegan antes de la defensa, la compra no se demuestra**, y la
regla de vigencia se muestra con la prueba de 30 días (HU-38).

### HT-31 · Publicar en el canal de prueba interna `[ ]`

- [ ] La aplicación está en el canal de prueba interna de Play Console, con su ficha,
      su clasificación de contenido, la declaración de seguridad de los datos y la
      política de privacidad publicada (la de HT-10).
- [ ] **La huella SHA-1 de la clave de firma de Play App Signing está registrada** en
      el identificador OAuth de Android y en Firebase. Google firma la versión de la
      tienda con su propia clave, y sin esa huella el ingreso con Google falla solo en
      esa versión. El `applicationId` no cambia.
- [ ] El perfil de pagos de comerciante está creado. El país del perfil no se cambia
      después, y el pago llega en dólares por transferencia desde Estados Unidos.

### HU-39 · Suscribirme desde la aplicación `[ ]`

> Como **profesional**, quiero **suscribirme y renovar desde la aplicación**, para
> **seguir apareciendo ante los pacientes sin hacer trámites aparte**.

- [ ] Dado que soy profesional, cuando abro mi suscripción, entonces veo el plan con
      el precio que dice Google Play y me suscribo con la hoja de compra de la tienda.
- [ ] Dado que compro, cuando la compra se completa, entonces mi período queda vigente
      solo después de que el servidor la verificó con Google Play.
- [ ] Dado que un cliente envía un token de compra que Google no reconoce, cuando el
      servidor lo verifica, entonces no se crea ningún período.
- [ ] Dado que soy paciente, cuando uso la aplicación, entonces nunca veo una compra.

**Requisitos:** RF-14.1, RF-14.4, RF-14.7, INV-18.

**Tareas técnicas.** La biblioteca de facturación de Google Play, en versión estable y
en `gradle/libs.versions.toml`, exigida por RF-14.4. Una función de servidor que
verifica el token con la API de Google Play, reconoce la compra y crea el período con
origen `PLAY_BILLING`; la credencial de la cuenta de servicio vive solo en los secretos
de Supabase (INV-14). Probada con cuentas de prueba de licencia, que no pagan.

### HU-40 · Renovaciones y cancelaciones `[ ]`

> Como **profesional**, quiero **que mi suscripción refleje lo que hago en Google
> Play**, para **no perder visibilidad por una renovación ni conservarla tras
> cancelar**.

- [ ] Dado que mi suscripción se renueva, cuando Google Play lo informa, entonces mi
      vigencia se extiende sin abrir la aplicación.
- [ ] Dado que cancelo o Google reembolsa la compra, cuando lo informa, entonces mi
      vigencia termina cuando corresponde y no antes.
- [ ] Dado que el aviso de Google llega dos veces, cuando se procesa, entonces no
      duplica el período.

**Requisitos:** RF-14.4, RF-14.5, RF-14.7, INV-18.

**Tareas técnicas.** Las notificaciones en tiempo real de Google Play, por Cloud
Pub/Sub, hacia una función de servidor: el caso 3 que `supabase.md` reserva para la
recepción de notificaciones externas. Verificar que el costo siga dentro de RNF-10.

## Incremento del sprint

La aplicación está en Google Play y la plataforma cobra la suscripción del
profesional. **El modelo de negocio funciona de punta a punta.**

## Retrospectiva

_Completar al cerrar el sprint._

---

## Retrospectiva final

_Completar al cerrar el proyecto. Incluir la evolución de la velocidad por sprint,
que es evidencia directa del carácter incremental e iterativo del desarrollo._
