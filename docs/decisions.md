# decisions.md — Salud en Casa

Registro de decisiones técnicas. Cada entrada anota la fecha, el contexto, la
decisión y sus consecuencias.

**Cuándo escribir aquí.** Al tomar cualquier decisión que un lector futuro no
pueda deducir leyendo el código. Si dentro de seis meses alguien puede preguntar
«¿por qué está hecho así?», la respuesta va aquí.

**Cómo escribir.** Un bloque por decisión, con la fecha en el título. Nunca se
borra una entrada: si una decisión se revierte, se agrega una entrada nueva que
la supersede y se marca la anterior.

---

## 2026-09-05 · Kotlin Multiplatform con núcleo compartido e interfaz nativa — SUPERADA

> **Superada por la entrada del 2026-09-10.** Se conserva porque documenta el
> razonamiento original y el motivo del cambio.

**Contexto.** El proyecto debe entregar una aplicación Android correcta y, en una
fase posterior, extenderse a iOS. El equipo tiene experiencia previa en Kotlin.

**Decisión.** Estructurar el proyecto como Kotlin Multiplatform desde el inicio,
con el dominio y los datos en el módulo `shared` y la interfaz en `androidApp`.
La versión 1 solo entrega Android.

**Razonamiento.** Estructurarlo así al inicio cuesta cerca de dos días de
configuración de Gradle. Adaptar a multiplataforma una aplicación Android
monolítica ya construida implica reescribir la capa de datos completa.

**Consecuencia adicional, y la más relevante.** El módulo `shared` no puede
importar `androidx.compose` ni `android.content`: no compila. La regla de
dependencia de la arquitectura limpia deja de ser una convención sostenida por
disciplina y pasa a ser una restricción verificada por el compilador. Esto se
comprueba en cada envío mediante la compilación del objetivo de iOS.

---

## 2026-09-05 · Supabase como plataforma de servicios de respaldo

**Contexto.** El sistema necesita base de datos, autenticación con Google,
comunicación en tiempo real, almacenamiento de archivos y lógica de servidor.

**Decisión.** Usar Supabase, que integra los cinco componentes y expone
automáticamente una API sobre el esquema.

**Razonamiento.** Sin la API generada, el proyecto debería construir un servidor
intermedio completo con autenticación, autorización y puntos de acceso por cada
entidad: entre seis y ocho semanas que no aportan valor diferencial. El costo es
de USD 25 mensuales fijos en producción, con respaldos diarios incluidos.

**Consecuencia.** La decisión es reversible. Supabase es PostgreSQL estándar: la
base se exporta íntegra con las herramientas nativas del motor. Si en el futuro
se necesita lógica compleja de servidor, se agrega un servicio propio conectado a
la misma base; la arquitectura crece, no se reemplaza.

---

## 2026-09-05 · PostgreSQL con PostGIS y no una base documental

**Contexto.** El sistema resuelve de forma permanente la consulta «qué
profesionales disponibles hay dentro de un radio de esta ubicación».

**Decisión.** PostgreSQL con la extensión PostGIS, con índice GIST sobre las dos
columnas geográficas del esquema.

**Razonamiento.** Una base documental no dispone de consultas geoespaciales: la
solución habitual codifica las ubicaciones como geohash, consulta rangos, trae de
más y filtra en el dispositivo. Ese enfoque paga lecturas que descarta, falla en
los bordes de las celdas y es incómodo de defender. PostGIS lo resuelve en una
consulta indexada, exacta y sin costo adicional. A esto se suma que el dominio es
relacional: la integridad referencial entre solicitud, oferta, servicio, pago y
calificación es un requisito del negocio.

---

## 2026-09-05 · Búsqueda por cercanía dentro de la base de datos

**Contexto.** Existe la alternativa de resolver la búsqueda de profesionales
cercanos con el servicio de búsqueda por proximidad del proveedor de mapas.

**Decisión.** Resolverla siempre con PostGIS. El servicio del proveedor de mapas
se usa únicamente para dibujar el mapa y para geocodificar direcciones.

**Razonamiento.** El servicio de búsqueda por proximidad del proveedor pertenece a
una categoría de precios superior, a USD 32 por millar de llamadas. Con doscientas
búsquedas diarias, el costo mensual superaría varias veces el de toda la
infraestructura del proyecto. PostGIS resuelve la misma consulta sin costo por
llamada.

**Consecuencia operativa.** Places API no se habilita en el proyecto de Google
Cloud, para eliminar la posibilidad de un uso accidental.

---

## 2026-09-05 · Seguridad a nivel de fila en la misma migración que crea la tabla

**Contexto.** Las políticas de acceso pueden escribirse junto con la tabla o en
una migración posterior.

**Decisión.** Cada tabla se crea junto con sus políticas, en la misma migración.
Ninguna tabla llega a existir sin política.

**Razonamiento.** Si la seguridad se pospone, el desarrollo se acostumbra a que
todas las consultas funcionen sin restricción. El día que se habilitan las
políticas, media aplicación deja de funcionar y la reacción natural es
desactivarlas «temporalmente». Ese estado temporal es el mecanismo por el cual se
filtran los datos.

**Consecuencia.** La autorización no depende del comportamiento correcto del
cliente. Aunque alguien descompile la aplicación y use el token directamente
contra la API, la base de datos no entrega filas ajenas.

---

## 2026-09-05 · La clave anónima puede residir en la aplicación

**Contexto.** El cliente móvil necesita una clave para identificar el proyecto.

**Decisión.** La aplicación incluye únicamente la clave anónima. La clave de
servicio jamás sale del entorno de servidor.

**Razonamiento.** La clave anónima no otorga acceso a nada por sí sola:
identifica el proyecto, y quien concede o deniega es la política de seguridad a
nivel de fila. Es contraintuitivo y conviene poder explicarlo en la defensa. La
clave de servicio, en cambio, omite todas las políticas.

---

## 2026-09-05 · Credential Manager y no la API anterior de Google Sign-In

**Contexto.** Existen dos formas de implementar el ingreso con Google en Android.

**Decisión.** Credential Manager con el intercambio de token de identidad,
utilizando un nonce.

**Razonamiento.** La API anterior está deprecada y será retirada del SDK. Google
separó explícitamente la autenticación de la autorización. Adoptar la interfaz
vigente evita una deuda técnica con fecha de vencimiento anunciada. Además, el
componente nativo resuelve el ingreso en dos toques, lo que responde a la
resistencia de los usuarios a gestionar contraseñas recogida en el relevamiento.

**Detalle que conviene recordar.** El identificador de cliente que la aplicación
Android entrega a Credential Manager es el **Web**, no el de Android. La
aplicación solicita un token destinado a su servidor, y el servidor es Supabase.

---

## 2026-09-08 · Solo el proyecto de desarrollo en esta etapa

**Contexto.** El plan inicial contemplaba crear los proyectos de desarrollo y de
producción al comenzar.

**Decisión.** Crear únicamente el proyecto de desarrollo, en el nivel gratuito. El
de producción se crea al aproximarse la validación con usuarios reales.

**Razonamiento.** El proyecto de producción cuesta USD 25 mensuales y no se
necesita hasta el Sprint 10. Crearlo al inicio implica pagar entre cuatro y seis
meses de un servicio sin uso.

**Consecuencia.** Los proyectos gratuitos se pausan tras una semana sin actividad.
Durante el desarrollo activo esto no ocurre; si el proyecto queda inactivo, se
reactiva desde el panel sin pérdida de datos.

---

## 2026-09-08 · Sin publicación en la tienda y distribución por App Distribution

**Contexto.** Google Play exige cuenta de desarrollador de tipo organización para
las aplicaciones de salud, lo que requiere número D-U-N-S con un trámite que puede
extenderse hasta treinta días.

**Decisión.** La publicación queda fuera de alcance en esta fase. La distribución
a los participantes de la validación se realiza mediante App Distribution.

**Razonamiento.** Permite ejecutar la validación con usuarios reales sin depender
del trámite, conservando la instalación controlada y la recolección de reportes de
fallos. El trámite del D-U-N-S se inicia con anticipación respecto de la fecha
prevista de publicación, no ahora.

---

## 2026-09-08 · El detalle de la atención vive en la conversación

**Contexto.** Cada atención necesita dejar registro de lo realizado. Un registro
clínico estructurado con diagnóstico implicaría una tabla adicional con semántica
de solo agregar, autoría y fecha, por tratarse de un registro con valor legal.

**Decisión.** En esta fase, el detalle de lo realizado se registra en la
conversación de la solicitud. El registro clínico estructurado queda fuera de
alcance.

**Razonamiento.** Un campo de texto editable no sirve para un diagnóstico: un
`UPDATE` sobrescribe sin dejar rastro, no guarda autoría ni momento, y admite un
solo registro por atención. Hacerlo bien exige una tabla propia, que excede el
alcance de esta fase.

**Condición que debe respetarse.** No dispersar el detalle de la atención en
campos improvisados de otras tablas. Mientras viva solo en la conversación,
incorporar después una tabla vinculada al servicio es puramente aditivo. Si
apareciera un campo suelto «para salir del paso», la migración posterior
arrastraría registros sin autoría, sin fecha y sin garantía de no haber sido
alterados.

**Restricción asociada.** Como la conversación contiene el detalle de la atención,
es información sensible. El rol administrador queda excluido de la tabla de
mensajes mediante política.

---

## 2026-09-08 · Sin pasarela de pagos, con abstracción preparada

**Contexto.** Integrar una pasarela real en Bolivia exige empresa constituida con
NIT y afiliación bancaria, con plazos de meses. No es viable para el alcance
actual.

**Decisión.** El pago ocurre fuera de la aplicación, en efectivo o por
transferencia directa. La aplicación lo registra mediante confirmación de ambas
partes y acumula la comisión adeudada por el profesional.

**Razonamiento.** Permite sostener el modelo de comisiones sin la pasarela, y
otorga propósito real y demostrable al rol de administrador financiero definido
en los requisitos. Es además honesto: no simula una pasarela inexistente.

**Preparación para la fase siguiente.** La tabla `payments` contempla desde ahora
los campos `method`, `provider` y `external_reference`, además de una máquina de
estados. Incorporar una pasarela consistirá en agregar una función de servidor que
reciba su notificación. **No requiere cambio de esquema.**

> **Reemplazada en parte el 2026-11-22.** La plataforma ya no acumula comisión: se financia con la
> suscripción del profesional, cobrada por Google Play. El pago de la atención sigue fuera de la
> aplicación y con confirmación mutua. Ver la entrada de esa fecha.

---

## 2026-09-09 · Identificadores en inglés, documentos en español

**Contexto.** El modelo de datos presentaba una inconsistencia: nombres de tabla
en inglés con nombres de columna en español.

**Decisión.** Todo identificador de código y de esquema se escribe en inglés.
Los documentos del proyecto —`plan.md`, `requirements.md`, `decisions.md`,
`README.md`— se escriben en español.

**Razonamiento.** Una convención mixta es difícil de defender y genera fricción
permanente al escribir consultas. El inglés para identificadores coincide con la
práctica del ecosistema y con la del proyecto previo del autor. El español para
los documentos responde a que son evidencia académica que revisa el tribunal.

**Consecuencia.** Las columnas del modelo se renombraron antes de escribir la
primera migración: `nombre_completo` pasa a `full_name`, `estado_verificacion` a
`verification_status`, `monto_bob` a `amount_bob`, y así con el resto. El mapeo
completo está en `.claude/rules/glosario.md`. Hacerlo ahora no tiene costo; después
de la primera migración lo habría tenido.

---

## 2026-09-09 · Valores de enumerado en mayúsculas también en la base de datos

**Contexto.** PostgreSQL admite cualquier convención para los valores de un tipo
enumerado.

**Decisión.** Los valores se escriben en `SCREAMING_SNAKE_CASE`, igual que las
constantes de enumerado de Kotlin.

**Razonamiento.** La correspondencia con las constantes del lenguaje es directa y
elimina una capa de conversión entre el modelo de dominio y el de transporte. Se
aparta de la convención habitual en PostgreSQL, que suele usar minúsculas, y esa
desviación se acepta deliberadamente a cambio de la consistencia con el código.

---

## 2026-09-09 · Sprints de dos semanas con velocidad medida, no supuesta — SUPERADA EN PARTE

> **La duración quedó superada por la entrada del 2026-09-14**, que la corrige a
> una semana con el tramo real medido. Lo demás de esta entrada sigue vigente: la
> capacidad estimada, la velocidad medida en vez de supuesta y el traslado de
> historias como mecanismo de ajuste. Se conserva porque documenta el
> razonamiento original.

**Contexto.** El proyecto sigue SCRUM y requiere planificación por sprints.

**Decisión.** Sprints de dos semanas. La capacidad inicial se estima entre veinte
y veinticinco puntos, pero la velocidad real se **mide** al cerrar el Sprint 1 y
la planificación de los siguientes se ajusta con ese valor.

**Razonamiento.** Una velocidad supuesta que no se contrasta convierte la
planificación en una ficción. El traslado de una historia al sprint siguiente no
es un fracaso: es el mecanismo de ajuste de SCRUM, y su registro en las
retrospectivas es evidencia directa del carácter iterativo del desarrollo.

---

## 2026-09-09 · El agente no ejecuta operaciones de git

**Contexto.** El desarrollo se apoya en un agente que crea y modifica archivos.

**Decisión.** El agente nunca ejecuta un comando de git. El autor gestiona el
control de versiones de forma manual. Al terminar una tarea, el agente informa qué
archivos creó, modificó o eliminó.

**Razonamiento.** El historial del repositorio es evidencia académica del
desarrollo incremental. El autor debe conservar control total sobre qué se
versiona, cuándo y con qué mensaje, para que ese historial refleje su propio
proceso y no una secuencia generada.

**Alcance.** Editar `.gitignore` sí está permitido: es configuración del proyecto,
no una operación sobre el historial.

---

## 2026-09-09 · Internacionalización desde el primer día

**Contexto.** El producto se lanza únicamente en español. Traducirlo no está
previsto en esta fase.

**Decisión.** Ningún texto visible se escribe en el código. Todo proviene de
recursos de cadenas con claves en inglés, con `values/` como reserva y `values-es/`
como idioma inicial, desde el Sprint 0.

**Razonamiento.** El costo de hacerlo desde el inicio es prácticamente nulo: la
misma cantidad de texto, en otro archivo. El costo de introducirlo después es
recorrer cada pantalla del proyecto extrayendo literales, con el riesgo de omitir
alguno. Agregar un idioma pasa a ser traducir un archivo.

**Consecuencia sobre el dominio.** Los tipos de resultado de la capa de dominio
transportan **tipos de error**, no frases. Un caso de uso devuelve
`RequestError.ProfessionalNotVerified`, no un texto. La capa de presentación
traduce ese tipo a una clave de recurso.

Esto se aparta del patrón `Error(message: String)` del proyecto previo del autor.
El motivo es que una frase en la capa de dominio la ata a un idioma y a una
presentación: el dominio no debe conocer los recursos de Android, y la misma
condición de error puede necesitar presentarse distinto en cada pantalla.

---

## 2026-09-09 · La suite de pruebas pasa completa en cada iteración

**Contexto.** Es habitual acumular pruebas deshabilitadas o marcadas como
ignoradas, con la intención de corregirlas más adelante.

**Decisión.** Ninguna historia se cierra con una prueba en rojo. No existe la
prueba deshabilitada temporalmente, la ignorada por anotación ni la comentada.

**Razonamiento.** Una suite con pruebas apagadas deja de ser una red de seguridad:
nadie distingue entre lo que está roto y lo que está pendiente, y el equipo se
acostumbra a ver rojo. Si una prueba falla, o el código está mal y se corrige, o la
prueba expresaba mal la regla y se corrige la prueba explicando por qué.

**Criterio complementario sobre qué se prueba.** Una prueba vale por el error que
puede atrapar, no por la línea que ejecuta. Se escriben pruebas para reglas de
negocio, casos límite exactos, condiciones de carrera, políticas de seguridad,
atomicidad de operaciones y datos congelados. No se escriben para elevar un
porcentaje de cobertura ni para verificar que un simulador fue invocado.

---

## 2026-09-09 · Dirección visual y correcciones de contraste

**Contexto.** Se adoptó como referencia visual un kit de interfaz para
aplicaciones de salud, con una paleta basada en un teal profundo.

**Decisión.** Se conserva la dirección visual de la referencia —teal primario,
tarjetas de radio amplio, encabezado con degradado, navegación flotante,
tipografía Inter—. Las pantallas se diseñan a partir de los requisitos; la
referencia no dicta los flujos.

**Correcciones necesarias.** La verificación de contraste de la paleta detectó dos
combinaciones que no cumplen los criterios de accesibilidad:

- **`#FFA600` sobre blanco: 1,96:1.** El ámbar no puede usarse como color de texto
  ni de icono pequeño sobre fondo claro. Se usa como relleno, con texto oscuro
  encima. En particular, el número de la calificación va en tinta oscura, no en
  ámbar.
- **Blanco sobre `#1A8F33`: 4,23:1.** Insuficiente para texto de tamaño normal. El
  verde de estado se oscurece a `#15782B`, que alcanza 5,59:1.

El teal primario `#1A6F8F` con texto blanco alcanza 5,73:1 y se conserva sin cambio.

**Por qué importa aquí más que en otro producto.** Una parte relevante de los
usuarios serán adultos mayores o sus familiares. El contraste y el tamaño mínimo
de texto no son un requisito formal a cumplir: son condición de uso.

**Ubicación del material.** Las imágenes de referencia viven en
`docs/design/references/`, no en los recursos de la aplicación, porque son
documentación y no material del producto. Las fotografías de personas del kit no
se usan en la aplicación.

---

## 2026-09-10 · Abandono de Kotlin Multiplatform: Android exclusivamente

**Supersede la decisión del 2026-09-05 sobre Kotlin Multiplatform.**

**Contexto.** La estructura multiplataforma se adoptó para preservar la
portabilidad a iOS a costo marginal. Durante el Sprint 0 aparecieron dos datos que
no estaban disponibles al decidir.

El primero es práctico: la configuración de Gradle y de los conjuntos de fuentes
resultó considerablemente más costosa de lo estimado. La cifra de «dos días» del
razonamiento original corresponde a alguien con experiencia previa en la
tecnología, no a la primera vez.

El segundo es de fondo, y pesa más: **el alcance declarado del proyecto es
Android**. Sostener ante un tribunal una arquitectura multiplataforma cuando el
alcance no contempla una segunda plataforma exige justificar complejidad que el
problema no pide. El motivo real —ahorrar trabajo en una fase futura que no forma
parte del proyecto— es una razón de conveniencia, no de ingeniería.

**Decisión.** El proyecto es exclusivamente Android, en un único módulo Gradle
`:app`, con paquetes por característica. Se elimina el módulo compartido, el
objetivo de compilación de iOS y toda dependencia elegida por ser portable.

**Momento del cambio.** Se tomó antes de escribir la capa de datos, el catálogo de
versiones y las migraciones. El costo de revertir fue prácticamente nulo: recrear
el proyecto desde la plantilla estándar de Android conservando el `applicationId` y
las huellas de firma, que es lo único que ata la aplicación a los servicios
externos ya configurados. Ninguna configuración de Supabase, Google Cloud o
Firebase debió rehacerse.

**Consecuencia que hay que asumir.** La regla de dependencia de la arquitectura
limpia deja de estar garantizada por el compilador. En un solo módulo, nada impide
técnicamente que la capa de presentación importe la de datos. La garantía se
sustituye por dos mecanismos explícitos: reglas de análisis estático que verifican
las importaciones de `domain/` y de `presentation/`, y la prueba transversal
`domainLayerHasNoPlatformImports`. Es una garantía más débil, y por eso se
documenta como tal en lugar de fingir que el resultado es equivalente.

**Nota para la defensa.** Revisar una decisión cuando aparecen datos que no se
tenían al tomarla es criterio de ingeniería, no inconsistencia. La alternativa
—sostener una decisión que ya se sabe desalineada con el alcance— habría sido peor.

---

## 2026-09-10 · Sin base de datos local en esta fase

**Contexto.** El stack inicial incluía Room para caché local. Al revisar la
trazabilidad se detectó que **ningún requisito de `docs/requirements.md` exige
operación sin conexión**, y que un criterio de aceptación de la historia HU-03 la
daba por supuesta sin respaldo.

**Decisión.** Se elimina Room del alcance. `DataStore` cubre la sesión y las
preferencias del usuario. El criterio de aceptación sin respaldo se retiró de HU-03.

**Razonamiento.** Es el mismo error que la adopción de multiplataforma: agregar
una pieza porque podría ser útil, sin un requisito que la exija. Configurar una
base de datos local, sus entidades, sus objetos de acceso y su estrategia de
sincronización es trabajo real que no sirve a ningún requisito declarado.

**Vía de incorporación posterior.** Registrado como FA-08 en
`docs/requirements.md`. Si aparece la necesidad, primero se agrega el requisito y
después la implementación. No al revés.

---

## 2026-09-10 · Solo dependencias en versión estable

**Contexto.** Las plantillas de Android Studio proponen por omisión versiones de
vista previa de Compose y de Material 3.

**Decisión.** Ninguna dependencia en versión `alpha`, `beta`, `rc` ni `SNAPSHOT`.
El catálogo de versiones se revisa en HT-03 y toda versión de vista previa se
reemplaza por la estable vigente.

**Razonamiento.** El proyecto se defiende dentro de varios meses. Una API en
desarrollo puede cambiar entre sprints, y una migración forzada a mitad del
desarrollo consume tiempo que no aporta al producto. La estabilidad de las
dependencias es una condición de reproducibilidad, que es un atributo de calidad
exigible en la defensa.

---

## 2026-09-10 · Prototipado por sprint, no por adelantado

**Contexto.** La historia técnica del sistema de diseño incluía prototipar en
Figma los seis flujos del producto dentro del Sprint 0. Era el criterio más caro
del sprint, no era trabajo de código, y podía bloquear el cierre de la fundación
por un motivo ajeno a la arquitectura.

**Decisión.** El Sprint 0 implementa el tema y los componentes base. **Las
pantallas se prototipan al planificar el sprint que las construye**, no antes.

**Razonamiento.** Prototipar seis flujos por adelantado produce trabajo que se
rehace: el diseño de un flujo se beneficia de lo aprendido construyendo el
anterior. Distribuir el prototipado por sprint es además más consistente con un
desarrollo que se declara incremental e iterativo.

---

## 2026-09-10 · Diagramas versionados en Mermaid, no imágenes

**Contexto.** La documentación de arquitectura exigía diagramas sin fijar dónde
viven ni en qué notación.

**Decisión.** Los diagramas viven en `docs/architecture/`, escritos en **Mermaid
dentro de archivos Markdown**. Un archivo por diagrama: componentes, paquetes,
secuencia de autenticación y despliegue.

**Razonamiento.** Un diagrama en texto se versiona, se compara entre revisiones y
se renderiza en el repositorio. Una imagen exportada queda desactualizada en
silencio y no permite ver qué cambió. Como los diagramas son evidencia de tesis,
que su evolución sea trazable tiene valor adicional.

---

## 2026-09-11 · `namespace` y `applicationId` difieren de forma deliberada

**Contexto.** Al recrear el proyecto desde la plantilla de Android, Android Studio
fijó `namespace = bo.saludencasa.app` y ubicó las fuentes bajo
`app/src/main/java/bo/saludencasa/app/`, mientras la documentación acordaba
`bo.saludencasa` como paquete base.

**Decisión.** Se corrige el proyecto, no los documentos.

| Propiedad | Valor | Motivo |
|---|---|---|
| `applicationId` | `bo.saludencasa.app` | Inmutable. Las huellas SHA-1, los identificadores OAuth y `google-services.json` están atados a él |
| `namespace` | `bo.saludencasa` | Se corrige. Ningún servicio externo lo utiliza |

**Razonamiento.** Al momento de detectarlo existían cuatro archivos fuente. Cuando
existan `core/`, `di/`, `navigation/`, `features/` y sus pruebas, mover el paquete
sería un refactor de cientos de archivos. Corregir la documentación habría sido más
barato hoy y más caro después.

**Sobre la divergencia.** Que ambos valores difieran es válido y habitual en el
complemento de compilación de Android: el `namespace` define la raíz de los
paquetes y de la clase de recursos generada; el `applicationId` identifica la
aplicación ante la tienda y los servicios. **El `applicationId` no se cambia
nunca**, porque hacerlo invalidaría toda la configuración externa ya cerrada en
HT-02.

---

## 2026-09-11 · `google-services.json` se excluye del control de versiones

**Contexto.** El archivo contiene la clave de API de Firebase y la configuración
del proyecto. RNF-06 establece que ninguna credencial figura en el control de
versiones, y su criterio de verificación es la revisión del historial del
repositorio.

**Decisión.** El archivo se **excluye**. El `README.md` documenta cómo obtenerlo
desde la consola de Firebase.

**Razonamiento.** La clave que contiene está restringida y es extraíble de
cualquier paquete de aplicación, de modo que el riesgo es bajo. Pero mantener
RNF-06 sin excepciones es más simple de sostener que introducir una categoría de
«credencial que sí se versiona», que obligaría a justificar el límite cada vez.

El argumento en contra sería la reproducibilidad: sin el archivo el proyecto no
compila desde una copia limpia. Ese argumento no aplica aquí, porque el proyecto
tampoco compila sin `local.properties`, que contiene las claves de Supabase y de
Mapas. Excluirlo no introduce una barrera nueva.

**Consecuencia operativa.** El archivo se ubica en `app/`, que es donde lo busca
el complemento de Google Services. Estaba en la raíz del proyecto, donde no lo
lee ningún complemento.

---

## 2026-09-11 · Color dinámico desactivado

**Contexto.** La plantilla de Android habilita el color dinámico de Material You,
que desde Android 12 deriva la paleta del fondo de pantalla del dispositivo.

**Decisión.** Se desactiva. El parámetro se fija en `false` o se elimina.

**Razonamiento.** El color dinámico reemplaza la paleta completa en tiempo de
ejecución. Con `docs/design-system.md` fijando el teal `#1A6F8F` y dos
correcciones de contraste verificadas —el ámbar que no puede llevar texto sobre
fondo claro y el verde que debe oscurecerse—, dejarlo activo anularía HT-06
completo y haría inverificable el punto 9 de la Definición de Terminado.

En una aplicación de salud con usuarios adultos mayores, el contraste no es una
preferencia estética: es condición de uso. No puede quedar a merced del fondo de
pantalla que cada persona tenga configurado.

---

## 2026-09-11 · Un solo número de versión de Java en todo el proyecto: 17

**Contexto.** Al ejecutar HT-01 aparecieron tres números distintos de máquina
virtual de Java conviviendo en el mismo proyecto. El archivo
`gradle/gradle-daemon-jvm.properties`, que Android Studio genera de forma
automática, exigía la versión 25 para el proceso que ejecuta Gradle. El `README.md`
y la etapa de preparación de HT-08 declaraban 17. La plantilla dejaba
`compileOptions` en 11.

Las dos primeras cifras designan la máquina virtual sobre la que corre la
herramienta de compilación; la tercera designa el código intermedio que se
produce. Son cosas distintas y pueden diferir sin que nada falle, que es
precisamente lo que las hacía difíciles de detectar.

**Decisión.** Las tres se unifican en **17**: el proceso de Gradle, el objetivo de
`compileOptions` y de `jvmTarget`, y el JDK que declara el `README.md` y que usará
la integración continua.

**Razonamiento.** El problema no era de funcionamiento sino de reproducibilidad,
que es un atributo de calidad exigible en la defensa y el mismo criterio que ya
motivó exigir dependencias en versión estable. Con dos números conviviendo, la
integración continua de HT-08 se habría configurado con JDK 17 mientras el archivo
del daemon pedía 25: el resultado es una descarga silenciosa de otra máquina
virtual en cada ejecución, o un fallo, según cómo quedara configurado el flujo. Un
proyecto que se levanta desde cero siguiendo su propio `README.md` no debería
depender de esa resolución implícita.

Se eligió 17 y no 25 porque es la versión que ya declaraban los documentos, porque
es de soporte prolongado, y porque el plugin de compilación de Android en su
versión 9.3.2 la acepta sin restricción. Se verificó ejecutando `./gradlew build`
completo con el daemon fijado en 17.

**Consecuencia.** `gradle/gradle-daemon-jvm.properties` queda versionado con
`toolchainVersion=17` y las direcciones de descarga correspondientes para cada
sistema operativo. Quien clone el proyecto obtiene la misma máquina virtual sin
instalarla a mano: si no la tiene, Gradle la descarga. El archivo se regenera con
`./gradlew updateDaemonJvm --jvm-version=<version>` y **nunca se edita a mano**,
porque las direcciones de descarga van atadas a la versión.

**Qué vigilar.** Android Studio puede volver a generar este archivo con la versión
de su máquina virtual incorporada al actualizarse. Si reaparece un número distinto
de 17, es eso y no un cambio deliberado.

---

## 2026-09-11 · La version de Kotlin la fija la dependencia mas nueva, no la plantilla

**Contexto.** La plantilla de Android Studio dejo Kotlin en 2.2.10. Al declarar el
catalogo de HT-03 con las versiones estables vigentes, la compilacion fallo:

```
Class 'kotlin.Unit' was compiled with an incompatible version of Kotlin.
The actual metadata version is 2.4.0, but the compiler version 2.2.0 can read
versions up to 2.3.0.
```

El origen resulto ser `com.google.maps.android:maps-compose:8.6.0`, que arrastra
`kotlin-stdlib:2.4.10`. Una biblioteca compilada con Kotlin 2.4 no puede
consumirse desde un compilador 2.2: cada compilador lee metadatos hasta una
version menor por encima de la suya.

**Decision.** Kotlin pasa a **2.4.20**, la estable vigente. La version deja de ser
un valor heredado de la plantilla y pasa a ser una **cota inferior** impuesta por
la dependencia mas moderna del catalogo.

**Razonamiento.** La alternativa era congelar `maps-compose` en una version
anterior para no mover Kotlin. Eso habria cambiado un problema visible por uno
latente: la siguiente dependencia que se actualice vuelve a romper la compilacion,
y el proyecto acumula versiones antiguas por una razon que nadie recuerda. Subir
el compilador es la correccion en la causa.

**Como se verifico.** Se cablearon temporalmente las once dependencias del
catalogo —Supabase, Koin, Mapas, Credential Manager, DataStore, Coil y el
complemento de serializacion— y se compilo el proyecto completo. Con Kotlin 2.2.10
fallaba; con 2.4.20 compila. El cableado temporal se revirtio despues: cada
historia declara lo que necesita.

**Consecuencia y regla que queda.** Antes de agregar una dependencia al catalogo,
comprobar con que version de Kotlin fue compilada. Si exige una superior, se sube
Kotlin en el mismo cambio, nunca se fija la dependencia en una version vieja para
evitarlo. El sintoma es siempre el mismo mensaje de metadatos incompatibles.

---

## 2026-09-11 · La ficha publica del profesional es una vista, no una politica

**Contexto.** Tres requisitos tiran en direcciones opuestas sobre la misma fila.
RF-02.6 y RF-06.3 exigen que cualquier usuario vea el nombre, la foto, la tarifa
y la reputacion de un profesional. RN-06 y RF-08.6 exigen que el telefono
permanezca oculto hasta que se acepte una oferta. INV-13 exige que nadie lea
filas ajenas.

La seguridad a nivel de fila resuelve filas, no columnas: una politica que
permita leer la fila de un profesional permite leer **todas** sus columnas,
telefono incluido. Y los privilegios por columna de PostgreSQL son por rol, no
por fila, de modo que quitar `phone` al rol autenticado se lo quitaria tambien a
cada usuario sobre su propia fila.

**Decision.** La fila de `profiles` es privada: se lee solo por su dueno, por el
administrador, y por la contraparte una vez que existe un servicio entre ambos.
La ficha publica se sirve por la vista `professional_directory`, que **no
contiene las columnas de contacto**.

**Razonamiento.** El telefono no queda oculto por una condicion que alguien pueda
relajar mas adelante, sino porque no esta en la proyeccion. Es una garantia
estructural: para filtrarlo habria que anadir deliberadamente la columna a la
vista, lo que se ve en la revision de una migracion.

**Detalle que hay que entender antes de tocarla.** La vista se declara
`security_invoker = false`, es decir, se ejecuta con los privilegios de su dueno
y no aplica las politicas de las tablas base. Es intencional: debe leer filas que
el llamante no puede leer por si mismo. Lo que hace de filtro es su propia
clausula `where`, que exige `verification_status = 'APPROVED'` y `profiles.active`
y con ello materializa INV-07. **Anadir una columna de contacto a esta vista es
una fuga de datos**, no un cambio cosmetico.

**Consecuencia.** La busqueda por cercania devuelve el mismo conjunto de columnas
publicas. La revelacion del contacto es una politica aparte sobre `profiles`,
condicionada a `shares_service_with()`, que existe desde la migracion que crea
`services` porque es la condicion de la que depende.

---

## 2026-09-11 · La reputacion vive en `profiles`, no en `professionals` — SUPERADA

> **Superada por la entrada del 2026-10-01 sobre la reputación por rol.** Esta
> entrada describió con precisión el costo de la alternativa —«el paciente
> necesitaría una columna paralela en `patients` y el disparador de recálculo
> tendría que decidir a cuál escribir según el rol del destinatario»— y ese costo
> es exactamente el que se paga ahora. Lo que cambió no es el razonamiento sino su
> premisa: era correcto mientras una persona tuviera un solo rol. Con rol múltiple,
> una sola columna mezcla la reputación como paciente con la reputación como
> profesional, y `reviews_select_visible` haría pública la primera. Se conserva
> porque documenta por qué la forma simple era la correcta en su momento.

**Contexto.** El glosario nombra `averageRating` sin fijar en que tabla reside, y
la lectura natural es ponerla en `professionals`, que es donde la muestra la
ficha publica.

**Decision.** `average_rating` y `total_reviews` son columnas de `profiles`.

**Razonamiento.** La calificacion es de ida y vuelta: RF-12.2 hace que el
profesional califique al paciente, y HU-30 pide que otro profesional vea la
reputacion de ese paciente antes de acudir a un domicilio. Si la reputacion
viviera en `professionals`, el paciente necesitaria una columna paralela en
`patients` y el disparador de recalculo tendria que decidir a cual escribir segun
el rol del destinatario. En `profiles` hay una sola columna, un solo disparador y
ninguna rama.

Es ademas coherente con INV-01: `profiles` es la identidad de toda persona, y la
reputacion es un atributo de la persona, no del rol que desempena en una
atencion.

**Que se queda en `professionals`.** `total_services`, el numero de atenciones
prestadas, porque solo tiene sentido para quien las presta. Lo incrementa un
disparador cuando un servicio pasa a `COMPLETED`, no el cliente.

---

## 2026-09-11 · La CLI de Supabase es dependencia del proyecto, y se trabaja contra el proyecto remoto

**Contexto.** Las migraciones de HT-04 necesitaban aplicarse y verificarse. La
via que documenta Supabase para desarrollo es levantar la pila completa en local
con Docker y reconstruirla con `supabase db reset`. La maquina de desarrollo
tiene Docker instalado pero el demonio detenido, y la pila local descarga varios
gigabytes de imagenes.

**Decision.** Dos partes.

Primero, la CLI se instala como **dependencia de desarrollo del proyecto**
(`npm install supabase --save-dev`) con su version exacta fijada en
`package.json`, y se invoca con `npx supabase`. No se instala de forma global.

Segundo, en esta etapa el esquema se aplica y se verifica **contra el proyecto
remoto de desarrollo**, con `npx supabase db push`. El entorno local con Docker
queda fuera de alcance.

**Razonamiento.** Una CLI global es una version distinta en cada maquina y en
integracion continua, que es justo el problema que el catalogo de versiones
resuelve para las dependencias de Android. Fijarla en `package.json` la somete a
la misma regla de reproducibilidad.

Sobre el entorno local: el proyecto remoto de desarrollo ya existe desde HT-02,
es gratuito y es donde la aplicacion se conecta de todos modos. Levantar ademas
una pila local no aporta nada que el proyecto necesite hoy, y si aporta varios
gigabytes y una fuente mas de divergencia entre entornos.

**Consecuencia que hay que asumir.** El criterio de HT-04 que pedia que
`supabase db reset` reconstruyera la base completa queda **aplazado**, no
cumplido. Es el criterio que demuestra que las migraciones reconstruyen el
esquema desde cero, y esa es una propiedad que conviene poder ensenar en la
defensa. Se recupera cuando exista el entorno local o el proyecto de produccion,
y hasta entonces figura como pendiente en `plan.md` en lugar de darse por bueno.

**Consecuencia operativa.** `npx supabase db push` se ejecuta siempre primero con
`--dry-run`. Contra un proyecto remoto no hay deshacer: una migracion aplicada no
se edita, se corrige con otra.

---

## 2026-09-12 · Guardias de escritura contra el propio dueño de la fila, distinguidas por profundidad de disparador

**Contexto.** Una revisión de seguridad detectó que `profiles_update_own` y
`professionals_update_own` solo verifican de quién es la fila, nunca qué
columnas cambian. Nada impedía que un paciente o un profesional escribiera a
mano `average_rating`, `total_reviews`, `active` o `total_services`: un
profesional podía inflar su propia reputación, restaurar su `active` después de
que un administrador lo desactivara, o inflar el número de atenciones que
exhibe en su ficha pública. Encontró también que `messages_update_patient` y
`messages_update_professional` permiten al destinatario reescribir el
`content` de un mensaje, no solo su `read_at`: la conversación es donde vive el
detalle de la atención (RF-09.3, FA-01), así que una integridad débil ahí
compromete el registro completo.

**Decisión.** Dos mecanismos distintos, elegidos por si hace falta o no un
paso alrededor de la comprobación.

Para `profiles` y `professionals`, un disparador `before update` que rechaza el
cambio de esas columnas, salvo cuando el llamante es administrador o la
escritura llega anidada dentro de otro disparador propio.

Para `messages`, un privilegio por columna: se revoca `update` por completo al
rol `authenticated` y se concede solo sobre `read_at`. No hace falta disparador
porque INV-12 ya excluye a cualquier administrador de esta tabla, y ninguna
función interna escribe en ella: no hay cascada que distinguir.

**Razonamiento.** `recalculate_reputation()` e `increment_total_services()` son
disparadores `security definer` que escriben exactamente esas columnas de
`profiles` y `professionals`, y lo hacen desde dentro de una solicitud de un
paciente o profesional común: calificar o marcar un servicio completado.
`auth.uid()` no cambia dentro de una función `security definer`, solo cambia el
rol para efectos de privilegio. Una guardia que solo comprobara
`not is_admin()` habría bloqueado también esa escritura legítima, porque
`is_admin()` es falso en ambos casos: en el intento de fraude y en el
recálculo real.

`pg_trigger_depth()` los distingue sin ambigüedad. Una escritura directa del
cliente alcanza el disparador de guardia en profundidad 1. La escritura de
`recalculate_reputation()` la alcanza en profundidad 2, porque ya viene
ejecutándose desde dentro del disparador `after insert` que la tabla
`reviews` disparó primero. Ningún rol que el cliente controla puede insertarse
entre esos dos niveles: los disparadores son objetos del esquema, no algo que
`authenticated` pueda adjuntar por su cuenta.

**Por qué `messages` no necesita lo mismo.** No hay ninguna función que escriba
en `messages` desde otro disparador, y no hay ningún administrador al que haya
que dejar pasar. El privilegio por columna resuelve el caso completo sin la
complejidad de una guardia con profundidad.

**Consecuencia.** Ninguna migración aplicada se editó. La corrección es una
migración nueva, `harden_self_service_columns`, sobre columnas que ya existían
desde `identity` y `requests`.

---

## 2026-09-12 · El nonce viaja en dos formas, y la sesión se guarda en DataStore

**Contexto.** HT-05 conecta Credential Manager con Supabase. Dos detalles de esa
cadena no se deducen leyendo el código y cuestan horas de diagnóstico cuando se
equivocan, porque el error que devuelven no dice qué pasó.

**El nonce tiene dos valores, no uno.** Google incrusta en el token de identidad
el resumen SHA-256 del nonce, mientras que Supabase lo verifica contra el valor
crudo. Entregar la misma cadena a los dos lados produce un token que Supabase
rechaza sin explicar el motivo.

**Decisión.** El nonce se modela como un tipo con dos propiedades, `raw` y
`hashed`, cada una nombrada por el destino al que va. No existe un constructor
público que permita armar uno inconsistente, y una prueba unitaria fija el
resumen contra un vector conocido. Intercambiarlos deja de ser posible por
descuido: hay que escribir el nombre equivocado a propósito.

**La sesión se guarda en DataStore, no en el almacenamiento por omisión de la
biblioteca.** El cliente de Supabase trae su propio gestor de sesión, que en
Android se apoya en otra dependencia de preferencias.

**Decisión.** Se implementa `SessionManager` sobre DataStore.

**Razonamiento.** `docs/decisions.md` ya fijó que DataStore es el único
almacenamiento local de esta fase, y que no hay base de datos local porque ningún
requisito exige operar sin conexión. Aceptar el gestor por omisión habría metido
una segunda biblioteca de almacenamiento por la puerta de atrás, para guardar el
mismo dato, sin ningún requisito que la pidiera. Es el mismo criterio que descartó
Room y la estructura multiplataforma.

**Consecuencia.** RF-01.6 —la sesión sobrevive a un reinicio y el token se renueva
solo— depende de tres opciones del cliente que están escritas de forma explícita
en `CoreModule` aunque sean las de por omisión: `sessionManager`,
`autoLoadFromStorage` y `alwaysAutoRefresh`. Se escriben porque un requisito
depende de que sigan así, no porque haga falta activarlas.

---

## 2026-09-12 · La profundidad de disparador dentro de una cláusula `WHEN` no es la misma que dentro del cuerpo de la función

**Contexto.** La entrada anterior de este mismo día afirma que una escritura
directa del cliente alcanza el disparador de guardia en profundidad 1, y la
escritura anidada de `recalculate_reputation()` o `increment_total_services()`
lo alcanza en profundidad 2. Esa cifra era correcta para código que llama
`pg_trigger_depth()` dentro del **cuerpo** de la función del disparador, que es
donde se probó en su momento. Los disparadores de `harden_self_service_columns`
la llaman en la cláusula `WHEN`, no en el cuerpo, y ahí Postgres reporta un
número menos: la escritura directa llega en profundidad 0, la anidada en
profundidad 1. La condición `pg_trigger_depth() <= 1`, escrita para el número de
profundidad equivocado, seguía siendo verdadera para la escritura anidada
legítima y la bloqueaba: calificar a alguien o completar un servicio fallaba con
`reputation_and_active_status_are_managed_by_the_server` o
`total_services_is_maintained_by_the_server`, en un sistema que ya estaba
aplicado al proyecto remoto.

Lo encontró el revisor automático de GitHub en el pull request #1. No se aceptó
por su palabra: se verificó con un experimento propio contra la base de datos
remota, con tablas temporales y disparadores anidados de prueba, antes de tocar
nada. `docs/decisions.md` documenta el fundamento del diseño, y una entrada con
un número equivocado en su razonamiento es peor que no tener la entrada.

**Decisión.** Se deja esta entrada nueva en vez de editar la anterior. La
anterior registra fielmente qué se pensaba y por qué en el momento de escribir
la migración original; esta registra qué resultó cierto al verificarlo y qué
corrigió. Borrar o reescribir la primera perdería esa secuencia, que es
justamente el ciclo de inspección y adaptación que SCRUM pide documentar.

La corrección en sí —cambiar `<= 1` por `<= 0` en las dos cláusulas `WHEN`— vive
en una migración nueva, `close_lifecycle_and_visibility_gaps`, junto con el
resto de la respuesta a esa revisión.

**Consecuencia.** Cualquier disparador futuro que necesite distinguir una
escritura directa de una anidada debe decidir, antes de escribir la condición,
si `pg_trigger_depth()` se lee dentro de la cláusula `WHEN` o dentro del cuerpo
de la función, porque el número correcto no es el mismo en los dos lugares.

---

## 2026-09-12 · Respuesta a la revisión del pull request #1: qué se corrigió y qué queda como deuda

**Contexto.** El revisor automático de GitHub señaló 24 observaciones sobre la
rama `ht-05-supabase-client`. Veintiuna se corrigieron —listadas en la entrada de
HT-05 en `plan.md`—, casi todas en la migración `close_lifecycle_and_visibility_gaps`
más dos correcciones en `GoogleAuthClient`. Tres quedan deliberadamente sin
corregir.

**Decisión y razonamiento, por cada deuda:**

- **La franja de disponibilidad no se valida al crear una solicitud agendada**
  (RF-07.3). Validar contra `availability_slots` en el momento de la inserción
  exige decidir cómo se comparan un horario semanal declarado y una fecha
  concreta, con zona horaria y semántica de excepciones que hoy no existen en
  ningún lado del esquema. Es trabajo de la historia que construya la
  programación de citas, no una corrección de revisión.
- **No existe flujo de integración continua** que mapee los secretos del
  repositorio a variables de entorno para `local.properties`. El criterio de
  aceptación de HT-05 lo da por hecho porque copia la redacción de RNF-06, pero
  este proyecto no tiene todavía ningún flujo de trabajo en `.github/workflows/`:
  se decidió no improvisar uno solo para cerrar esta observación, porque
  configurar integración continua es una decisión de alcance propia, no un
  efecto colateral de una revisión de código.
- **La operación atómica de RF-08.5** —aceptar una oferta crea el servicio y el
  pago pendiente en una sola operación— todavía no existe. La migración de esta
  revisión cierra el camino que la sustituía sin querer: ya no es posible poner
  una oferta o una solicitud en `ACCEPTED` con una escritura directa del
  cliente. No abre el camino correcto, porque construir esa función junto con el
  caso de uso y la pantalla que la use es alcance de la historia de negociación
  (HU-14 a HU-19), no de esta corrección. Mientras esa historia no exista, la
  aceptación de una oferta simplemente no es posible desde el cliente, lo cual es
  correcto: tampoco hay pantalla que la ofrezca todavía.

**Consecuencia.** Las tres quedan pendientes de una historia futura que las
declare como su propio criterio de aceptación. Ninguna se marca como resuelta en
`plan.md`.

---

## 2026-09-12 · Sistema de diseño: roles sin hueco en Material 3, e íconos y carga de imagen aplazados

**Contexto.** HT-06 implementa el tema a partir de `docs/design-system.md`. Dos
tipos de brecha aparecieron entre lo que el documento fija y lo que Material 3 o
las bibliotecas del proyecto ya cubren.

**Radios sin hueco en `Shapes`.** Material 3 expone cinco roles
(`extraSmall`/`small`/`medium`/`large`/`extraLarge`); el documento fija ocho
radios distintos. Los cinco que coinciden en cantidad se mapean directamente
(campo de formulario, botón, tarjeta de contenido, hoja inferior). La tarjeta
destacada de 24 dp, la píldora y el avatar circular no tienen rol propio.

**Decisión.** Un objeto adicional, `ExtraShapes`, junto a `Shapes` en
`ui/theme/Shape.kt`, con esos tres radios. Se expone desde `SaludEnCasaTheme`
igual que la tipografía y los colores de estado, no como una constante suelta en
cada pantalla que la use.

**`SaludEnCasaTheme` pasó de función a `object`.** Necesitaba exponer `spacing`,
`statusColors` y `extraShapes` junto a la función que envuelve el contenido.
`operator fun invoke` permite las dos cosas con el mismo nombre —
`SaludEnCasaTheme { contenido }` sigue envolviendo la pantalla,
`SaludEnCasaTheme.spacing.screenMargin` lee el token— exactamente como
`MaterialTheme` ya lo hace en la propia biblioteca de Compose. No es un patrón
inventado para este proyecto.

**Deuda reconocida — iconografía.** El apartado 6 de `docs/design-system.md` pide
Material Symbols, redondeado, grosor 400. Los ocho componentes usan
`material-icons-core` (el conjunto núcleo de Material Icons, no `-extended`, por
RNF-03) porque ningún ícono en ellos es contenido real todavía: son la prueba de
que el tema funciona, no una pantalla que un usuario vaya a ver. El cambio al
conjunto correcto queda para cuando una pantalla real los consuma.

**Deuda reconocida — carga de imagen.** `ProfessionalCard` incorpora
`coil-compose`, ya exigido por `.claude/rules/compose.md` para toda fotografía de
perfil, pero sin motor de red (`coil-network-ktor3`, el que combina con el motor
de Ktor que ya usa Supabase). Ningún código del proyecto hace todavía una petición
HTTP de imagen real: sin motor, Coil cae a su estado de marcador de posición en
vez de fallar, así que la ausencia no bloquea esta historia. El motor se agrega
cuando una historia real cargue una fotografía desde una URL.

**Consecuencia.** Ambas deudas quedan registradas aquí y en la nota de HT-06 en
`plan.md`, para que la historia que primero necesite un ícono de Material Symbols
o una fotografía real no las descubra de nuevo desde cero.

---

## 2026-09-12 · La regla de texto escrito en el código se verifica con pruebas JVM, no con un módulo de reglas de ktlint

**Contexto.** HT-07 exige una regla de análisis estático que señale texto visible
escrito directamente en el código, más la prueba `everyStringKeyUsedInCodeExistsInAllLocales`.
ktlint no ofrece una regla de este tipo, y escribir una regla propia de ktlint o de
Detekt exige un artefacto Kotlin separado del que depende `:app`, porque el
mecanismo de extensión de ambas herramientas se distribuye como una biblioteca de
reglas independiente, no como código dentro del módulo que se analiza.

**Decisión.** Tres pruebas JUnit en `app/src/test/java/bo/saludencasa/i18n/`, que
leen el árbol de código fuente y los `strings.xml` directamente del disco con
expresiones regulares, sin depender de Robolectric ni del sistema de recursos de
Android:

- `StringResourcesTest.everyStringKeyUsedInCodeExistsInAllLocales` — toda clave
  `R.string.*` referenciada desde Kotlin existe en cada `values*/strings.xml` de
  idioma (se excluyen calificadores que no son de idioma, como `values-night`).
- `StringResourcesTest.noVisibleTextIsHardcodedInScreens` — ninguna llamada a
  `Text(...)`, `contentDescription = "..."`, `Toast.makeText(...)` o
  `showSnackbar(...)` recibe una cadena literal. Los componibles anotados con
  `@Preview` quedan excluidos del barrido: solo se ejecutan en la herramienta de
  vista previa, nunca en la aplicación instalada, así que sus datos de ejemplo no
  son texto visible al usuario real.
- `DomainErrorModelingTest.domainErrorsCarryTypesNotMessages` — ningún tipo cuyo
  nombre termina en `Error` declara un campo `message: String`, y no aparece la
  construcción `Error("...")` con una frase literal, el patrón que
  `.claude/rules/i18n.md` prohíbe de forma explícita.

**Razonamiento.** El proyecto es de un solo módulo Gradle por decisión registrada
(2026-09-10, reversión de Kotlin Multiplatform) y no tiene overhead de Detekt ni
de un `ruleset` propio de ktlint todavía. Agregar ese andamiaje solo para esta
regla habría sido exactamente la «biblioteca sin requisito que la exija» que la
disciplina de alcance prohíbe: una prueba de JUnit, que el proyecto ya ejecuta con
`./gradlew test` en cada iteración, cumple el mismo propósito sin una dependencia
nueva ni un módulo adicional.

**Consecuencia.** El barrido de texto hardcodeado es una lista fija de patrones
(`Text(`, `contentDescription`, `Toast.makeText`, `showSnackbar`), no un análisis
semántico completo del árbol de sintaxis: no detecta, por ejemplo, texto
concatenado a mano o pasado a un componible propio con un nombre distinto a esos
cuatro. Si HT-08 incorpora Detekt u otra herramienta de análisis estático más
completa, esta prueba puede retirarse a favor de la regla equivalente; hasta
entonces, es la red de seguridad vigente y cualquier patrón nuevo de texto visible
que se detecte en revisión se agrega a `hardcodedVisibleTextPatterns` en
`StringResourcesTest.kt`.

---

## 2026-09-12 · Firebase Crashlytics como panel de monitoreo, y lo que eso obliga a cambiar en la compilación

**Contexto.** HT-08 exige que «un error provocado deliberadamente aparezca en el
panel de monitoreo», pero ningún documento del proyecto nombraba una herramienta:
ni `docs/requirements.md`, que no tiene un requisito de monitoreo, ni `plan.md`,
que solo describe el criterio. Las dos candidatas reales eran Firebase
Crashlytics y Sentry.

**Decisión.** Firebase Crashlytics, con `firebase-bom` y `firebase-crashlytics`,
sin `firebase-analytics`.

**Razonamiento.** Firebase ya es parte del proyecto desde HT-02: la consola está
creada, `app/google-services.json` existe, y el Sprint 10 distribuye la
aplicación por App Distribution, del mismo proveedor, para recoger reportes de
fallos de los participantes de la validación. Crashlytics vive en esa misma
consola y no cuesta nada sin límite de eventos. Sentry se configuraba con un solo
DSN —más cómodo, porque habría entrado por el mismo mecanismo de
`local.properties` y `BuildConfig` que HT-05 ya montó, sin tocar
`google-services.json`—, pero suma un tercer proveedor externo junto a Supabase y
Google, con cuenta propia y un plan gratuito acotado a cinco mil eventos
mensuales. La disciplina de alcance del proyecto empuja a no sumar proveedores
cuando uno ya presente resuelve lo mismo.

`firebase-analytics` queda fuera a propósito: Crashlytics no lo exige, solo
enriquece los rastros con eventos previos al fallo, y RNF-03 limita el paquete a
25 MB. Verificado tras integrarlo: 19 MB en depuración y 14 MB en publicación sin
ofuscación, de modo que el margen sigue siendo cómodo.

**Consecuencia, y es la que conviene recordar.** Los complementos
`com.google.gms.google-services` y `com.google.firebase.crashlytics` leen
`app/google-services.json` **en tiempo de compilación**. Desde esta historia, un
clon sin ese archivo **ya no compila**, cuando antes sí lo hacía. Es un cambio
real en la puesta en marcha y contrasta de forma deliberada con `local.properties`,
cuya ausencia el proyecto tolera a propósito para que el fallo aparezca en
ejecución, donde es legible. Aquí se aceptó lo contrario porque el error de
Gradle nombra el archivo que falta, así que sigue siendo accionable. El
`README.md` lo advierte en la sección de puesta en marcha.

De ahí se sigue el cuarto secreto del repositorio, `GOOGLE_SERVICES_JSON`: el
flujo de integración continua reconstruye ese archivo decodificándolo desde
base64, junto con los tres valores que ya escribía en `local.properties`. El paso
falla de forma explícita si el secreto está ausente, porque sin esa comprobación
el error que aparece más adelante es el del complemento de Google Services, que
no dice nada útil sobre su causa.

**Dónde queda la verificación.** Que las cinco etapas del flujo concluyan y que
el fallo llegue al panel son los dos criterios que el agente no puede cerrar:
exigen cargar los secretos, hacer un envío y mirar la consola. Quedan marcados
como pendientes del autor en `plan.md`, con el procedimiento en el `README.md`.

---

## 2026-09-12 · Los objetos de valor compartidos viven en `core/vo/`

**Contexto.** HU-01 introduce `Email`, `PhoneNumber` y `PersonName`. Ninguno
pertenece a una sola característica: `Email` y `PersonName` llegan con la
identidad que entrega Google y los volverá a usar el perfil, y `PhoneNumber` lo
pide RF-02.1, que es del perfil, no de la autenticación. La estructura de
`.claude/rules/arquitectura.md` solo preveía `features/<feature>/domain/vo/`.

**Decisión.** Los objetos de valor que comparten varias características viven en
`core/vo/`. Los que pertenecen a una sola siguen en su `domain/vo/`.

**Razonamiento.** La alternativa era dejarlos en `features/auth/domain/vo/` y que
el perfil importara el dominio de la autenticación para obtener un número de
teléfono. Eso convierte a la autenticación en dueña de un concepto que no es
suyo, y la dependencia que crea no expresa ninguna relación real entre las dos
características: la próxima que necesite un teléfono heredaría la misma
importación arbitraria. `core/` ya es el lugar de lo transversal.

**Consecuencia.** `core/vo/` es código de dominio aunque no esté bajo un
`domain/`, así que la regla que mantiene el dominio libre de plataforma tuvo que
ampliarse para alcanzarlo: `ArchitectureRulesTest.domainLayerHasNoPlatformImports`
ahora recorre los archivos con un segmento `domain` en su ruta **y** los de
`core/vo/`. Se comprobó que la ampliación sirve de algo poniendo un archivo sonda
en `core/vo/` que importaba `android.util.Log`, viendo fallar la regla, y
borrándolo. Sin esa ampliación, `core/vo/` habría sido el único paquete puro del
proyecto sin nadie que lo vigilara.

---

## 2026-09-12 · Credential Manager vive en la presentación, y el modelo de vista recibe la petición como función

**Contexto.** Obtener el token de identidad de Google exige un `Context` de
actividad: Credential Manager levanta el selector de cuentas sobre ella. El
dominio no puede conocer Android, y un modelo de vista que guarde una actividad
la sobrevive y la filtra.

**Decisión.** `GoogleCredentialClient` vive en
`features/auth/presentation/` y devuelve el token con su nonce en crudo.
`WelcomeViewModel` no lo inyecta: recibe la petición como
`suspend () -> GoogleCredentialResult`, y la pantalla —que sí tiene
`LocalContext`— es quien la construye.

**Razonamiento.** Es lo que pide la tarea técnica de HU-01, y además resuelve dos
cosas de una vez. El modelo de vista queda sin una sola importación de Android,
de modo que sus pruebas corren en la máquina virtual de Java sin emulador: la
prueba de que cancelar el selector no deja error en pantalla —criterio de
aceptación de HU-01— es una prueba unitaria corriente, no una prueba
instrumentada. Y el `Context` nunca se guarda, solo se usa dentro de la llamada.

**Consecuencia.** El intercambio del token con Supabase sí atraviesa el caso de
uso y el repositorio, como corresponde. Queda saldada la deuda que HT-05 había
reconocido: ya no hay ningún modelo de vista consumiendo un cliente de
infraestructura. `GoogleAuthClient`, que hacía las dos mitades a la vez, se
eliminó.

---

## 2026-09-12 · El cierre de sesión sin conexión limpia la sesión guardada

**Contexto.** RF-01.7 exige que, tras cerrar sesión, la aplicación vuelva a pedir
el ingreso. El cliente de Supabase cierra sesión con alcance local por omisión,
pero envía igual la petición al servidor, y si esa petición no llega —sin red—
la excepción sube y la sesión guardada **queda intacta**. Al reabrir, la persona
sigue dentro sin haberlo pedido.

**Decisión.** Cuando el cierre de sesión falla por transporte, `AuthRepository`
llama a `clearSession()` y lo informa como éxito.

**Razonamiento.** El alcance del cierre ya era local: lo único que la petición al
servidor añade es revocar el token de refresco de este dispositivo, y ese token
se descarta igual al limpiar el almacenamiento. Devolver un error y dejar la
sesión abierta habría sido fiel a la biblioteca y falso frente al usuario, que
pulsó «Cerrar sesión» y vería su cuenta al volver.

**Consecuencia.** Un fallo de transporte al cerrar sesión no se le muestra a
nadie. Cualquier otra excepción sí llega como `AuthError.Unexpected` y la
pantalla la muestra con su reintento.

---

## 2026-09-12 · El número de teléfono se guarda con su código de país

**Contexto.** RF-02.1 pide registrar un teléfono. En Bolivia se escribe de ocho
dígitos y nadie antepone el código de país al dictarlo.

**Decisión.** `PhoneNumber` acepta las dos formas al escribir y guarda siempre la
forma cualificada, `+591` seguido de los ocho dígitos.

**Razonamiento.** Un número de ocho dígitos sin código de país es ambiguo en
cuanto exista un segundo país, y reescribir filas guardadas entonces es peor que
cualificarlas ahora. El costo hoy es una constante en un objeto de valor.

**Consecuencia.** El código del país solo se retira cuando lo que queda es un
número nacional completo, para que `59112345` —ocho dígitos, número válido— no
se mutile hasta quedar inválido. Ese caso tiene su prueba. Cuando el producto
alcance otro país, el cambio es sustituir la constante por el país de la
dirección, no migrar los datos.

---

## 2026-09-13 · El tiempo de espera agotado se reconoce aparte de las demás fallas de transporte

**Contexto.** `AuthRepository` traducía las excepciones de supabase-kt a tipos de
`AuthError` atrapando `HttpRequestException`, que es la excepción con que la
biblioteca envuelve las fallas de red. La revisión del pull request #2 llevó a
leer su fuente: `KtorSupabaseHttpClient` **relanza `HttpRequestTimeoutException`
sin envolverla** y solo envuelve las demás. Las dos son hermanas —ambas heredan
de `IOException`—, así que una jamás alcanza al `catch` de la otra.

**Decisión.** El mapeo de excepción a `AuthError` vive en
`data/mapper/AuthErrorMapper.kt` y reconoce las dos formas por separado.

**Razonamiento.** Con el `catch` anterior, un tiempo de espera agotado caía en la
rama genérica y salía como `AuthError.Unexpected`. Eso tenía dos costos, y el
segundo es el grave. El visible: con una conexión lenta —el caso corriente en el
terreno— la persona leía «Ocurrió un error inesperado» en lugar de «No hay
conexión», justo la vaguedad que `.claude/rules/compose.md` prohíbe. El
invisible: el respaldo del cierre de sesión sin conexión, decidido el
2026-09-12, vive en la rama de red, de modo que la sesión guardada **no se
limpiaba** cuando la falta de conexión se manifestaba como tiempo agotado en vez
de como rechazo inmediato. La conducta que este mismo registro prometía no se
cumplía en la mitad de los casos.

**Consecuencia.** El mapeo se extrajo a una función `internal` en lugar de vivir
dentro de los `catch` del repositorio, precisamente para que tenga prueba propia:
`AuthErrorMapperTest`. Se comprobó que la prueba tiene dientes revirtiendo el
mapeo al anterior y viéndola fallar. La rama de `RestException` queda sin prueba
porque construir una exige un `HttpResponse` de Ktor, y fabricarlo pediría una
dependencia de prueba nueva para un solo caso; se anota como deuda menor.

---

## 2026-09-13 · Cada transición del grafo elimina el destino que deja, no el de arranque

**Contexto.** El grafo de navegación de HU-01 reemplazaba la pila con
`popUpTo(graph.startDestinationId) { inclusive = true }`. Copilot lo señaló en el
pull request #2 y el fuente de Navigation 2.10.1 lo confirma: cuando `popUpTo`
apunta a un destino que ya no está en la pila, `NavControllerImpl` **ignora el
pop entero** —«Better to ignore the popBackStack than accidentally popping the
entire stack»—.

**Decisión.** `replaceCurrentWith` elimina el destino que la transición abandona,
leído de `currentDestination`, en vez del destino de arranque.

**Razonamiento.** La primera transición, de arranque a bienvenida, eliminaba el
destino de arranque; a partir de ahí ninguna otra encontraba su objetivo y la
pila crecía. Ingresar dejaba la bienvenida debajo de la cuenta, y cerrar sesión
dejaba la cuenta debajo de la bienvenida, una entrada más por cada ciclo. El
retroceso desde «Mi cuenta» llevaba a la bienvenida en lugar de salir de la
aplicación.

**Razonamiento sobre lo que el revisor exageró.** Copilot afirmó que el
retroceso podía «revelar datos de la cuenta tras cerrar sesión». No podía:
`AccountViewModel` conserva `SignedOut` como último valor emitido y `stateIn` lo
reproduce al volver, así que la pantalla mostraba el indicador de carga y
rebotaba sola. El defecto era real; el daño que describía, no. Se corrigió por
el defecto, no por el daño.

**Consecuencia.** La corrección no tiene prueba automática: fijarla exige una
prueba instrumentada con `TestNavHostController`, y el proyecto todavía no tiene
nada bajo `androidTest`. Queda anotada como deuda en `plan.md`, HU-01.

---

## 2026-09-13 · El estado de fallo del cierre de sesión ofrece dos salidas, no una

**Contexto.** El botón del estado de fallo de «Mi cuenta» decía «Reintentar» y
solo descartaba el error, sin volver a intentar nada. Lo señaló Copilot en el
pull request #2 y contradice `.claude/rules/compose.md`: «Los controles dicen
exactamente qué ocurre al pulsarlos».

**Decisión.** «Reintentar» vuelve a ejecutar el cierre de sesión, y se agrega un
control secundario, «Seguir con la sesión abierta», que descarta el error.

**Razonamiento.** Cablear «Reintentar» al cierre de sesión y nada más habría
dejado a la persona encerrada en la pantalla de error mientras el fallo
persistiera, sin forma de volver a su cuenta. Dos acciones distintas necesitan
dos controles, y cada etiqueta dice exactamente lo que hace.

**Consecuencia.** `AccountViewModel` y `SignOutUseCase` pasaron de no tener
ninguna prueba a tener `AccountViewModelTest`, que fija el contrato en que se
apoya el botón: pedir otra vez alcanza al repositorio una segunda vez, y el
fallo solo se borra cuando la operación tiene éxito. Esa prueba **no** atrapa el
cableado del botón en sí, que es lo que estaba roto; para eso hace falta una
prueba de Compose sobre `AccountContent`. Queda anotado como deuda.

---

## 2026-09-13 · La elección del rol se escribe con una función almacenada — SUPERADA EN PARTE

> **Superada en parte por la entrada del 2026-10-01 sobre el rol múltiple.** Sigue
> vigente lo esencial: la escritura del rol es una transacción atómica en una
> función `security invoker`, por el motivo que esta entrada explica. Lo que deja de
> valer es «el rol se elige una vez»: `assign_my_role` pasa a ser `add_my_role`, el
> disparador `profiles_guard_role` desaparece, y la regla triplicada que el párrafo
> de consecuencia describe pasa a ser «un rol no se agrega dos veces» en lugar de
> «el rol se elige una vez».

**Contexto.** HU-02 tiene que escribir dos cosas: el rol en `profiles` y la fila
de `patients` o de `professionals`. Desde el cliente son dos peticiones, y
`patients_insert_own` exige que el rol ya esté escrito, así que además tienen un
orden obligatorio.

**Decisión.** Una función almacenada, `assign_my_role(p_role user_role)`, hace
las dos escrituras en una sola transacción. Es `security invoker`.

**Razonamiento.** Si la segunda escritura fallara, la persona quedaría con un
rol sin la fila que lo sostiene, la aplicación la enviaría a la pantalla de un
rol cuyo registro no existe, y nada volvería a intentarlo: la pregunta no se
repite porque el rol ya está puesto. Es el primero de los tres casos que
`.claude/rules/supabase.md` reserva para una función de servidor, la transacción
atómica que el cliente no puede garantizar, y el mismo motivo por el que
`.claude/rules/testing.md` exige `failedAcceptanceLeavesNoPartialRecord` para la
aceptación de una oferta.

La función es `security invoker` y no `security definer` porque no necesita
saltarse ninguna política: cada una de sus escrituras ya la permite la política
del propio usuario. Aporta atomicidad y nada más. Una función definidora que no
la necesita es un agujero sin razón de existir.

**Consecuencia.** `ProfileRepository` hace una sola llamada y tiene una sola
superficie de error. La regla que RF-01.4 y RF-01.5 expresan —el rol se elige
una vez y nunca es `ADMIN`— queda escrita tres veces, y a propósito: en el caso
de uso, en la función, y en el disparador `profiles_guard_role` que ya existía.
La del caso de uso evita la petición inútil; las otras dos son la garantía.

---

## 2026-09-13 · El tipo y la tarifa del profesional pasan a ser nulos

**Contexto.** `professionals.professional_type` y `professionals.base_rate_bob`
se crearon `not null`, y `base_rate_bob` además con `check (> 0)`, de modo que
no admiten un valor de relleno. El esquema daba por supuesto que la fila del
profesional nace completa. El plan del proyecto dice otra cosa: RF-01.4 pide el
rol antes que cualquier otra funcionalidad, en HU-02, y RF-02.2 pone el tipo y
la tarifa en el perfil profesional, que HU-04 recoge en el sprint siguiente.

**Decisión.** Ambas columnas admiten nulo, y la restricción
`professionals_approved_profile_is_complete` impide que un profesional sin tipo
o sin tarifa alcance `verification_status = 'APPROVED'`.

**Razonamiento.** La alternativa era inventar un tipo y una tarifa en nombre de
la persona al elegir el rol, o pedirle en HU-02 datos que la historia no pide y
que HU-04 va a volver a pedirle. Ninguna de las dos es aceptable: la primera
escribe un dato que nadie declaró, y la segunda adelanta alcance de otro sprint.

Aflojar una columna abre un hueco, así que se cierra en la misma migración. La
restricción no es una comodidad: `professional_directory` y
`search_nearby_professionals` filtran por `APPROVED`, de modo que amarrar la
completitud a ese estado deja INV-07 sostenido por el motor y no por la
disciplina de quien programe la pantalla de verificación.

**Consecuencia.** La historia de verificación del Sprint 3 no necesita
comprobar en el cliente que el perfil esté completo antes de aprobar: si lo
intenta con datos faltantes, la base de datos lo rechaza. Un profesional
incompleto existe, pero es invisible para todo el producto.

---

## 2026-09-13 · El rol que se elige es un tipo distinto del rol que se tiene

> **Vigente, con la premisa de su contexto cambiada el 2026-10-01.** `profiles.role`
> ya no existe: los roles de una persona viven en `profile_roles` y el activo en
> `profiles.active_role`. La decisión se sostiene entera de todos modos, y el rol
> múltiple la refuerza: `AssignableRole` es ahora lo que recibe `AddRoleUseCase`, y
> es el único lugar donde habría que agregar `ADMIN` para que llegue a ofrecerse.
> `adminRoleIsNeverSelfAssignable` sigue vigilando ese archivo sin un cambio.

**Contexto.** `profiles.role` admite tres valores —`PATIENT`, `PROFESSIONAL` y
`ADMIN`—, pero RF-01.5 dice que el administrador nunca se autoasigna, y el
criterio de aceptación de HU-02 lo dice como interfaz: «el rol de administrador
nunca aparece como opción».

**Decisión.** `UserRole` tiene los tres valores, porque un perfil puede tener
cualquiera de ellos. `AssignableRole` tiene dos, y es el tipo que recibe
`ChooseRoleUseCase` y con el que la pantalla construye sus opciones.

**Razonamiento.** Con un solo enumerado, no ofrecer `ADMIN` es una condición que
alguien escribe en la pantalla y que otro puede borrar sin que nada se queje.
Con dos tipos, ofrecerlo exige agregarlo a `AssignableRole`, que es un cambio
deliberado y visible en la revisión. La prueba `adminRoleIsNeverSelfAssignable`
vigila exactamente ese archivo.

**Consecuencia.** La pantalla recorre `AssignableRole.entries` en vez de filtrar
una lista, así que agregar un rol elegible en el futuro es agregar una constante
y sus dos cadenas, sin tocar la pantalla.

---

## 2026-09-13 · El arranque resuelve sesión y rol juntos, y el ingreso vuelve al arranque — SUPERADA EN PARTE

> **Superada en parte por la entrada del 2026-10-01 sobre el rol múltiple.** Sigue
> vigente todo el razonamiento: un solo lugar decide el destino, el ingreso vuelve
> al arranque, y un rol que no se puede leer no es un rol que falta. Lo que cambia
> es el dato que el arranque lee: en vez de un rol único lee el conjunto de roles y
> el rol activo, y manda a elegir cuando el conjunto está vacío. Los cinco caminos
> de `StartupViewModelTest` se conservan.

**Contexto.** RF-01.4 exige que quien no tiene rol lo elija antes de acceder a
cualquier otra funcionalidad. Hasta HU-01 el arranque solo miraba la sesión y
enviaba a la bienvenida o a la pantalla principal.

**Decisión.** `StartupViewModel` resuelve sesión y rol y devuelve un único
destino: bienvenida, elección de rol, pantalla principal, o un error con
«Reintentar». `WelcomeScreen`, al terminar el ingreso, navega de vuelta al
arranque en lugar de a la pantalla principal.

**Razonamiento.** Quien acaba de ingresar puede ser alguien que entra por
primera vez o alguien que ya eligió su rol hace meses, y la bienvenida no tiene
forma de distinguirlos sin repetir la consulta que el arranque ya sabe hacer.
Repartir la decisión en dos pantallas es como se desincronizan: basta con que
una de las dos deje de mirar el rol para que RF-01.4 se rompa en ese camino y no
en el otro. Volver al arranque cuesta un indicador de carga y deja un solo lugar
que decide.

**Razonamiento sobre el error.** Un rol que no se puede leer no es un rol que
falta. Si la consulta falla por red, suponer «no hay rol» pondría a alguien que
ya eligió frente a la pregunta otra vez, y la base de datos rechazaría su
respuesta con `role_already_assigned`. El arranque se detiene y ofrece
reintentar.

**Consecuencia.** La pantalla de arranque deja de ser solo un indicador de carga
y pasa a tener estado de error, que es también lo que la Definición de Terminado
pide para cualquier pantalla que cargue datos. `StartupViewModelTest` fija los
cinco caminos.

---

## 2026-09-13 · La fotografía se muestra; reemplazarla espera a que exista Storage

**Contexto.** RF-02.1 incluye la fotografía entre lo que el paciente registra y
edita, y el primer criterio de HU-03 pide ver «la fotografía que trajo Google».
El disparador `handle_new_user()` ya guarda esa dirección en
`profiles.photo_url` desde el primer ingreso, de modo que el dato existe. Lo que
no existe es Storage: ninguna migración ha creado un contenedor, y
`docs/decisions.md` del 2026-09-12 dejó Coil sin motor de red porque nada hacía
todavía una petición de imagen real.

**Decisión.** HU-03 dibuja la fotografía que trajo Google y no permite
reemplazarla. Se agrega `coil-network-ktor3`, que reutiliza el cliente Ktor que
supabase-kt ya trae. Reemplazarla entra con RF-04.1, en el Sprint 3, que es la
historia que obliga a que Storage exista de verdad.

**Razonamiento.** Permitir reemplazarla convertiría a HU-03 en la primera
historia con Storage, y eso no es un campo más: es un contenedor con sus
políticas sobre `storage.objects`, un selector de imágenes, compresión en el
cliente —que `.claude/rules/compose.md` exige— y una decisión sobre URL firmada
frente a URL pública que la regla de Supabase solo contesta para los documentos
de verificación. Esa decisión condiciona también la ficha pública del
profesional del Sprint 4, donde una lista de resultados necesitaría una URL
firmada por cada tarjeta. Tomarla de paso, dentro de una historia de formulario,
es como se elige mal.

**Consecuencia.** El motor de red de Coil deja de estar pendiente: la aplicación
hace ahora una petición real a `googleusercontent.com`, que figura en
`docs/architecture/components.md`. Queda anotado en `plan.md`, HU-03, que el
criterio de reemplazar la fotografía se cierra con la historia de verificación.

---

## 2026-09-13 · El perfil se lee tal como está guardado; el objeto de valor cuida la escritura

**Contexto.** `PersonName` exige entre 2 y 80 caracteres y rechaza dígitos, pero
`handle_new_user()` copia en `full_name` lo que entrega Google sin pasar por el
objeto de valor. Un perfil puede sostener legítimamente un nombre que el objeto
de valor rechazaría.

**Decisión.** `UserProfile.fullName` es la cadena guardada, sin validar. La
validación ocurre al escribir: `SaveProfileUseCase` construye `PersonName`,
`PhoneNumber` y `BirthDate`, y el repositorio recibe un `ProfileUpdate` que solo
contiene objetos de valor.

**Razonamiento.** Leer el nombre a través del objeto de valor lo habría
convertido en nulo, la pantalla habría mostrado un campo vacío y la persona
habría sobrescrito su nombre real con lo que recordara en ese momento. Perder el
dato al leer es distinto de rechazarlo al escribir: HU-01 aceptó perderlo en
`AuthSession` porque ahí el dato era decorativo y la sesión era lo que
importaba; aquí el dato **es** la pantalla.

La regla no se relaja: ningún valor entra al sistema sin pasar por su objeto de
valor. Lo que cambia es que la puerta está en la escritura, que es la única por
la que el cliente puede escribir, y no en la lectura, que refleja filas que el
disparador escribió antes de que la regla existiera.

**Consecuencia.** `ProfileMapperTest` fija que un nombre con un dígito llega
entero, y que un rol desconocido o una fecha ilegible cuestan ese campo y nunca
el perfil completo: la persona tiene que poder abrir la pantalla y corregirlo.

---

## 2026-09-13 · El nombre sale de «Mi cuenta» y vive en «Mi perfil»

**Contexto.** «Mi cuenta» mostraba el nombre y el correo que venían de la sesión
de Supabase, es decir, de los metadatos de Google. HU-03 hace editable el nombre
en `profiles.full_name`. Desde el momento en que alguien lo edita, las dos
pantallas mostrarían nombres distintos.

**Decisión.** «Mi cuenta» deja de mostrar el nombre y conserva el correo. El
nombre pasa a «Mi perfil», que es donde se edita y de donde sale la fila de
`profiles`.

**Razonamiento.** El correo identifica la cuenta de Google con la que se
ingresó, no se edita en ninguna parte y por lo tanto no puede divergir. El
nombre sí. Mantenerlo en dos pantallas con dos orígenes distintos habría hecho
que alguien editara su nombre, volviera a «Mi cuenta», viera el anterior y
concluyera que no se guardó. La alternativa —que «Mi cuenta» también leyera
`profiles`— obligaba a recargarla al volver de «Mi perfil», que es mecanismo
para sostener una duplicación que no hace falta.

**Consecuencia.** Nada mutable queda duplicado entre las dos pantallas. «Mi
cuenta» es la sesión: correo, rol, cerrar sesión. «Mi perfil» es lo que la
aplicación guarda de la persona. La clave `auth_account_name_unavailable` se
eliminó de ambos idiomas al quedar sin uso.

---

## 2026-09-13 · La fecha de nacimiento se elige con el selector de Material 3

**Contexto.** `patients.birth_date` es una fecha con la restricción
`birth_date < current_date`. Había dos formas de pedirla: un campo de texto con
un formato fijo que el objeto de valor analiza, o el selector de fecha de
Material 3.

**Decisión.** El selector de Material 3, con `selectableDates` limitado a fechas
anteriores a hoy. Obliga a `@OptIn(ExperimentalMaterial3Api::class)`.

**Razonamiento.** Un campo de texto fija un formato en el código —`dd/MM/aaaa`—
que ningún traductor puede cambiar, y contradice la regla de
`.claude/rules/i18n.md` de que las fechas se formatean con las utilidades de la
plataforma según la configuración regional. El selector es regional por
construcción, permite escribir la fecha además de navegarla, y expresa la
restricción de la columna en el propio control en vez de dejarla para el mensaje
de error.

**Sobre la anotación.** La regla del proyecto prohíbe dependencias en versión
`alpha`, `beta`, `rc` o `SNAPSHOT`; Material 3 está en versión estable y lo
experimental es la marca de una API dentro de ella. Se acepta de forma
deliberada y acotada a este control. Si esa API cambiara en una versión
posterior, el cambio queda contenido en `BirthDateField`.

**Consecuencia.** La restricción de la columna queda expresada dos veces, y en
capas distintas: el selector impide elegir una fecha futura y
`BirthDate.create` la rechaza igual. `BirthDateTest` fija los límites exactos,
incluido hoy mismo, que es el borde que la columna rechaza.

---

## 2026-09-14 · Guardar el perfil también es una sola transacción — SUPERADA EN PARTE

> **Superada en parte por la entrada del 2026-10-01 sobre el rol múltiple.** Sigue
> vigente que `save_my_profile` es una transacción única y que el servidor —no el
> cliente— decide qué columnas se escriben, que es lo que hace que un argumento
> enviado por error se ignore en vez de escribirse. Lo que cambia es el dato con el
> que decide: en vez de `profiles.role` lee `profiles.active_role`, de modo que
> alguien con los dos roles edita el rol en el que está.

**Contexto.** `saveProfile` enviaba dos peticiones: una a `profiles` y otra a
`patients`. Lo señaló el revisor automático en el pull request #3. Una conexión
que se cortara entre las dos dejaba el nombre y el teléfono guardados, las
columnas del paciente sin guardar, y la pantalla informando que el guardado había
fallado.

**Decisión.** La migración `20260914043306_save_profile_atomically` agrega
`save_my_profile`, que hace las dos escrituras en una transacción. El cliente
hace una sola llamada. La función lee el rol del servidor en vez de recibirlo del
cliente.

**Razonamiento.** Es el mismo remedio y el mismo motivo que la entrada del
2026-09-13 sobre `assign_my_role`, y no haberlo visto aquí una historia después
fue una incoherencia, no un matiz: el proyecto había construido una función
almacenada por este problema exacto y luego escribió el caso siguiente con dos
peticiones.

El daño era menor que en la elección del rol, y conviene decirlo con precisión
porque el revisor lo describió peor de lo que era: este guardado es una
sobrescritura completa de las dos filas, así que **reintentar lo repara**,
mientras que un rol a medio asignar no se reparaba nunca. El problema real es
quien no reintenta, porque la pantalla le dijo que había fallado y en el servidor
quedó la mitad escrita.

Que el rol lo lea el servidor no es un detalle de implementación: un profesional
no tiene fila en `patients` y esas columnas no son suyas. Decidir por el rol
guardado significa que un argumento enviado por error se ignora en vez de
escribirse, que es más fuerte que confiar en que el cliente mande nulos.

**Consecuencia.** El guardado pasó de tres peticiones a dos —la función y la
relectura que redibuja la pantalla—. Queda una ventana menor: si la relectura
falla después de una escritura correcta, la pantalla informa un fallo que no
ocurrió. Se repara sola al reintentar, porque la escritura es idempotente, y se
deja así a propósito antes que devolver la fila desde la función y duplicar el
transformador.

---

## 2026-09-14 · La ruta no lleva tipos de dominio, y el rol se muestra donde ya se carga

**Contexto.** `AccountRoute` llevaba `val role: UserRole` para que «Mi cuenta»
pudiera mostrar el rol sin una consulta más. El revisor del pull request #3
señaló que `.claude/rules/compose.md` exige que los argumentos de ruta sean
identificadores y nunca objetos serializados, y que así el formato de la pila de
retroceso quedaba atado al enumerado del dominio.

**Decisión.** `AccountRoute` vuelve a ser un `data object`, igual que
`StartupDestination.Home`, y la etiqueta del rol se muestra en «Mi perfil».

**Razonamiento.** La corrección obvia era pasar `role.name` como cadena y
convertirla en el límite de la navegación, pero eso deja una conversión que puede
fallar dentro de la capa de presentación y un rol anulable que la pantalla tiene
que contemplar. Mover la etiqueta sale más barato y además corrige algo que
estaba mal colocado: «Mi perfil» ya carga el perfil entero, de modo que ya conoce
el rol sin pedir nada, y el rol vive en `profiles`, que es lo que esa pantalla
muestra.

Es la continuación de la entrada del 2026-09-13 sobre el nombre. La línea es la
misma: «Mi cuenta» es la sesión de Google —el correo, cerrar sesión— y «Mi
perfil» es lo que la aplicación guarda de la persona. El rol estaba del lado
equivocado de esa línea y el revisor lo encontró por otro camino.

**Consecuencia.** `navigation/` deja de importar `features/profile/domain/`.
Cuando el Sprint 4 introduzca pantallas principales distintas por rol,
`StartupDestination.Home` volverá a necesitar el dato; entonces se agrega, con
una pantalla que lo consuma de verdad.

---

## 2026-09-14 · La duración del sprint se corrige a una semana con el dato medido

> Supera en parte la entrada del 2026-09-09, que declaraba dos semanas.

**Contexto.** El marco declaraba sprints de dos semanas. Al registrar en la
retrospectiva las fechas reales del Sprint 1 —del 11 al 14 de septiembre de
2026— resultó que había durado cuatro días. La declaración y la práctica no
coincidían.

**Decisión.** La duración declarada pasa a **una semana**. El rango de capacidad
de veinte a veinticinco puntos se conserva, porque los 21 puntos medidos caen
dentro de él; lo que cambia es la unidad a la que se refiere.

**Razonamiento.** SCRUM pide que la duración del sprint sea fija y conocida, y un
marco declarado que nadie sigue es más difícil de defender que una duración corta
bien registrada. Corregir la declaración para que coincida con lo que se hace es
además el propio mecanismo de inspección y adaptación: el dato apareció al medir,
y la planificación se ajustó con él.

**Razonamiento sobre lo que el 21 no dice.** El Sprint 1 terminó cuando se agotó
el alcance, no cuando se agotó el plazo, de modo que su velocidad no mide la
capacidad: mide lo que se planificó. Es un piso, no un techo. Por eso el traslado
de HU-06 al Sprint 3 se apoya sobre todo en la otra razón registrada en la
retrospectiva —HU-05 vale 13 puntos e introduce mapa, permisos de ubicación y
geocodificación, ninguno tocado antes— y no sobre la comparación de 21 contra 24.

**Consecuencia.** El Sprint 2 será la primera medición que diga algo sobre la
capacidad, porque se cerrará por tiempo y no por alcance. Hasta entonces el rango
de veinte a veinticinco sigue siendo una estimación, no un valor medido.

## 2026-09-14 · El perfil profesional entra en `save_my_profile`, y la firma anterior se elimina — SUPERADA EN PARTE

> **Superada en parte por la entrada del 2026-10-01 sobre el rol múltiple.** La
> firma de once argumentos y el motivo de no partirla en dos funciones siguen
> vigentes. Lo que cambia es la rama: el `if v_role = 'PATIENT' ... elsif` pasa a
> leer `active_role`. La advertencia sobre «function is not unique» sigue siendo la
> razón por la que la firma se reemplaza en el sitio y no se agrega otra al lado.

**Contexto.** HU-04 agrega seis columnas de `professionals` al formulario de «Mi
perfil». Escribirlas con una segunda petición reproduce exactamente el defecto
que encontró la revisión del pull request 3: una conexión que se corta entre las
dos peticiones deja media persona guardada mientras la pantalla informa que el
guardado falló.

**Decisión.** `save_my_profile` recibe los argumentos del profesional y, según el
rol que lee del servidor, escribe `patients` o `professionals` dentro de la misma
transacción. La firma anterior de cinco argumentos se elimina en la misma
migración.

**Razonamiento.** Una función aparte para el profesional volvería a ser dos
peticiones. Dejar además la firma vieja al lado de la nueva no produce una
sobrecarga sino una ambigüedad: PostgREST resuelve una función almacenada por los
argumentos que recibe, y una llamada con los cinco originales encajaría en las
dos. PostgreSQL responde a eso con «function is not unique», no eligiendo una.

`available_now` queda deliberadamente fuera de la función. Es la decisión de la
entrada siguiente.

**Consecuencia.** La lista de argumentos crece a once y seguirá creciendo si el
perfil gana campos. Es el precio de que guardar el perfil sea una sola operación
atómica, y se paga una vez por historia. Si algún día el perfil se parte en
varias pantallas, cada una tendrá su propia función, no su propia petición suelta.

---

## 2026-09-14 · La disponibilidad inmediata se escribe sola, fuera del formulario

**Contexto.** RF-02.5 pide que el profesional indique si está disponible para
atención inmediata **en este momento**, y el criterio de HU-04 dice que al cambiar
el interruptor el estado se refleje de inmediato. El resto de la pantalla es un
formulario que se confirma con «Guardar cambios».

**Decisión.** El interruptor escribe `professionals.available_now` por su cuenta,
con una actualización directa que permite `professionals_update_own`, y no viaja
dentro de `save_my_profile`. La pantalla muestra el valor nuevo antes de que el
servidor conteste y lo devuelve a su lugar, con un mensaje, si la escritura falla.

**Razonamiento.** Son dos cosas distintas. El formulario declara lo que el
profesional ofrece; el interruptor declara si está disponible ahora, y obligarlo a
pulsar «Guardar cambios» para dejar de recibir trabajo es exactamente el momento en
que no va a hacerlo. Llevarlo dentro del guardado tendría además un efecto peor:
un formulario enviado desde una pantalla que lleva minutos abierta reescribiría la
disponibilidad con el valor que tenía cuando se abrió, deshaciendo un cambio hecho
segundos antes.

Mostrarlo antes de la confirmación del servidor no es una comodidad: un
interruptor que tarda en moverse se lee como un interruptor que no funciona, y la
persona lo vuelve a pulsar. Lo que no es aceptable es dejarlo encendido si la
escritura falló, porque le diría que está recibiendo trabajo cuando el servidor
sostiene lo contrario; por eso el fallo lo devuelve a su valor anterior y explica
qué pasó.

**Consecuencia.** `.claude/rules/supabase.md` manda resolver con una consulta del
cliente lo que las políticas ya permiten, y esta lo es: una columna, una fila
propia, sin nada que coordinar. No hace falta una función almacenada.

---

## 2026-09-14 · `AmountBob` nace en `core/vo/` y `CoverageRadiusKm` en la característica

**Contexto.** HU-04 introduce los dos objetos de valor a la vez, y hoy los usa
una sola característica: el perfil. La regla del 2026-09-12 dice que lo
compartido vive en `core/vo/` y lo propio en el `domain/vo/` de su característica.

**Decisión.** `AmountBob` va a `core/vo/`. `CoverageRadiusKm` va a
`features/profile/domain/vo/`, junto a `BirthDate`.

**Razonamiento.** El dinero no es del perfil. `request_offers.amount_bob`,
`services.final_amount_bob` y las tres columnas de `payments` son el mismo
concepto, y cuando lleguen sus características —Sprint 6 y Sprint 8— ninguna
debería importar el dominio del perfil para obtener un monto. Es el caso que la
entrada del 2026-09-12 describe: colocarlo en una característica la convierte en
dueña de algo que no le pertenece.

El radio de cobertura sí es del profesional. RF-06.1 habla de un radio de
búsqueda configurable, pero ese es el radio que elige el paciente al buscar, no el
que declara el profesional: coinciden en la unidad y no en el concepto. Adelantar
una abstracción común a los dos sería suponer que van a compartir reglas, y todavía
no hay una segunda regla que mirar.

**Consecuencia.** Si HU-11 descubre que el radio de búsqueda tiene exactamente los
mismos límites y el mismo comportamiento, moverlo a `core/vo/` será un cambio de
paquete. Inventar hoy la abstracción y descubrir que no sirven igual costaría más.

---

## 2026-09-14 · Un monto viaja como el texto exacto del número, no como número de JSON

**Contexto.** `base_rate_bob` es `numeric(10,2)` y llega desde PostgREST como un
número de JSON. Al escribirlo, la forma evidente era construir el elemento JSON a
partir del `BigDecimal` y dejar que kotlinx lo serializara.

**Decisión.** `BigDecimalSerializer` lee el literal textual del número que llega y
escribe `toPlainString()` como cadena de JSON. El servidor convierte esa cadena al
tipo del argumento, que es el mismo camino que ya recorre la fecha de nacimiento
para llegar a un argumento `date`.

**Razonamiento.** Se comprobó con una prueba antes de confiar en la forma
evidente, y falló: kotlinx serializa un `JsonPrimitive` numérico intentando primero
`Long` y después `Double`, de modo que `120.00` sale como `120.0`. Con dos
decimales y diez dígitos el valor sobrevive, así que el defecto es inofensivo hoy
y es el hábito equivocado para el camino que van a reutilizar las ofertas y los
pagos. El literal sin comillas que lo evitaría es una API experimental, y
`CLAUDE.md` no admite depender de una.

Al leer ocurre lo simétrico: decodificar como `Double` y construir el `BigDecimal`
desde ahí pierde la escala guardada, y la pantalla mostraría `120.0` para una
columna que contiene `120.00`.

**Consecuencia.** Toda columna monetaria del proyecto usa este serializador en
ambas direcciones. `ProfileDtoTest` fija las dos mitades del contrato: qué forma
tiene lo que entra y qué forma tiene lo que sale.

---

## 2026-09-14 · El perfil público lee la vista, y su estado vacío es INV-07 a la vista

**Contexto.** RF-02.6 pide que el paciente consulte el perfil público del
profesional, y el criterio 4 de HU-04 pide ver publicado lo que se guardó. La
proyección pública ya existe desde HT-04: la vista `professional_directory`, que
filtra `verification_status = 'APPROVED'` y `profiles.active` y no contiene
ninguna columna de contacto.

**Decisión.** La pantalla lee únicamente esa vista. Cuando no devuelve fila, no
muestra un error: muestra un estado que dice que el perfil todavía no está
publicado y por qué.

**Razonamiento.** Leer la tabla `professionals` habría mostrado el perfil siempre,
y habría enseñado al profesional una ficha que ningún paciente puede ver. La vista
es lo que el paciente lee, así que es lo que la pantalla tiene que leer para que
la vista previa signifique algo.

Que la vista no devuelva nada no es una falla de lectura. Es INV-07 funcionando:
un profesional sin verificación aprobada no existe para nadie más. Presentarlo
como error mandaría a la persona a revisar su conexión sobre una conexión que
funciona. La vista se otorga a `authenticated` como un todo y no filtra por quien
consulta, de modo que lo que ve el profesional en su vista previa es fila por fila
lo que verá un paciente.

**Consecuencia.** La misma pantalla sirve a HU-12 en el Sprint 4, cuando la
búsqueda le dé al paciente un identificador con el que llegar. Mientras tanto, el
estado con contenido solo se puede ver en un dispositivo si existe un profesional
aprobado, y aprobar es trabajo del administrador, que llega en el Sprint 3 (HU-09).
Los servicios declarados y los comentarios que RF-02.6 también menciona esperan a
HU-10 y al Sprint 9.

---

## 2026-09-15 · La dirección se escribe con una consulta del cliente, no con una función almacenada

**Contexto.** HU-03 y HU-04 guardan el perfil llamando a `save_my_profile`, y lo
natural era continuar el patrón con un `save_my_address`. La dirección, además,
tiene una trampa conocida: PostGIS construye el punto con longitud primero y
latitud después, y `.claude/rules/supabase.md` advierte que invertirlas no produce
ningún error.

**Decisión.** La dirección se inserta y se corrige con las consultas del cliente
que PostgREST ya expone sobre `addresses`, protegidas por las políticas que HT-04
creó. No se agrega función almacenada.

**Razonamiento.** `.claude/rules/supabase.md` reserva las funciones de servidor
para tres casos: transacciones atómicas que el cliente no puede garantizar,
operaciones privilegiadas y recepción de notificaciones externas. Guardar una
dirección es una sola fila: no hay nada que coordinar. Y la regla cierra con «si
algo puede resolverse con una consulta del cliente respetando las políticas, se
resuelve así; no se crea una función de servidor por comodidad».

Quedaban dos argumentos a favor de la función y ninguno resistió. El primero era
la regla de que la primera dirección sea la principal, que parecía exigir leer
antes de escribir dentro de la misma transacción; se resolvió mejor con un
disparador, porque así vale para toda fila que llegue a la tabla y no solo para
las que pasan por este camino. El segundo era contener el orden de las
coordenadas; se resolvió concentrando la construcción del punto en una única
función de transformación, `Coordinate.toEwkt()`, con una prueba que falla si
alguien invierte el par. La prueba es mejor defensa que la función: una función
también puede recibir los argumentos cambiados.

**Consecuencia.** HU-06, que agrega elegir entre varias direcciones y eliminarlas,
sigue el mismo camino y no hereda una función que mantener. La comprobación de que
PostgREST acepta el punto se hizo antes de escribir el cliente, consultando
`json_populate_record` sobre el tipo de la tabla, que es exactamente la ruta que
PostgREST usa para convertir el JSON en fila.

---

## 2026-09-15 · El punto viaja como texto y se lee desde una vista

**Contexto.** `addresses.location` es `geography(Point, 4326)`. No hay forma de
JSON para un valor de PostGIS: al escribir hay que darle algo que su función de
entrada sepa leer, y al leer PostgREST devuelve la codificación hexadecimal que
PostGIS guarda en disco, del estilo `0101000020E6100000…`.

**Decisión.** Al escribir, el punto sale como el texto `SRID=4326;POINT(lon lat)`.
Al leer, la aplicación no consulta la tabla sino la vista `my_addresses`, que
proyecta el mismo punto como `latitude` y `longitude`.

**Razonamiento.** La alternativa al leer era decodificar el hexadecimal en el
cliente, que es escribir un lector de un formato binario ajeno para obtener dos
números que la base ya sabe calcular. La vista cuesta diez líneas de SQL y deja al
cliente sin ninguna noción de PostGIS.

La vista se declara `security_invoker = true`, al revés que
`professional_directory`. Las dos decisiones son coherentes con lo que cada vista
existe para hacer: el directorio muestra filas ajenas y por eso ignora las
políticas de quien consulta; `my_addresses` muestra las filas propias, así que
`addresses_select_own` tiene que seguir decidiendo (INV-13). Se comprobó con `set
local role authenticated` y el identificador de cada perfil: cada uno ve solo su
dirección.

El texto del punto se escribe con siete decimales y configuración regional raíz.
Sin lo primero, una coordenada cercana al origen saldría en notación científica;
sin lo segundo, un teléfono configurado en español escribiría la coma decimal, y
PostGIS lee la coma como el separador entre dos puntos de una geometría. Ninguna
de las dos cosas produce un error legible.

**Consecuencia.** Toda lectura de direcciones pasa por la vista, incluida la de
HU-06. Si alguna vez hace falta otro dato geográfico en el cliente, se agrega a la
vista y no se decodifica nada.

---

## 2026-09-15 · La geocodificación la resuelve el geocodificador de la plataforma

**Contexto.** RF-03.3 pide convertir entre dirección escrita y coordenadas. El
proveedor de mapas vende ese servicio por llamada, y la entrada del 2026-09-05
sobre la búsqueda por cercanía ya dejó dicho que su servicio de proximidad se paga
a un precio que el proyecto no puede sostener.

**Decisión.** Se usa `android.location.Geocoder`, el geocodificador que trae
Android, en las dos direcciones. El proveedor de mapas se usa solo para dibujar.

**Razonamiento.** El geocodificador de la plataforma no cobra al proyecto por
llamada y es el que la propia regla de internacionalización implica al pedir que
los formatos se resuelvan con las utilidades de la plataforma. Su costo es otro: no
existe en un dispositivo sin los servicios de Google, y `Geocoder.isPresent()` lo
dice. Por eso la pantalla trata «este dispositivo no sabe nombrar puntos» como un
estado en el que se sigue trabajando escribiendo la dirección a mano, y no como un
fallo.

La interfaz cambió en API 33, que introdujo la variante con escucha y marcó como
obsoleta la que bloquea. Con `minSdk 26` hay que sostener las dos: la nueva se
anota con `@RequiresApi` para que el análisis estático vea que las llamadas están
protegidas, y la vieja corre fuera del hilo principal.

**Consecuencia.** RF-03.3 pide además no repetir la consulta. La copia duradera es
la columna `address_text`, que es lo que hace que reabrir una dirección guardada no
consulte nada; el repositorio guarda además en memoria lo ya preguntado, con la
coordenada redondeada a unos cinco decimales, porque dos puntos separados por un
metro son la misma puerta.

**Corrección del mismo día, encontrada en el emulador.** El geocodificador devuelve
vacío de vez en cuando sin error ninguno: el mismo punto que no supo nombrar
contestó «Ayacucho 166» minutos después. La pantalla trataba esa respuesta como si
no hubiera pasado nada, y el resultado era peor que un fallo declarado: el marcador
señalaba un sitio y la dirección escrita seguía describiendo el anterior, sin que
nadie lo advirtiera. Guardar así deja una fila cuya ubicación y cuyo texto no
coinciden, y es el texto lo que lee la contraparte para llegar.

Borrar la línea tampoco es la respuesta, porque en un dispositivo sin
geocodificador esa línea es la dirección entera y la escribió la persona. Así que
se conserva y se avisa. Vale igual para una respuesta que trae ciudad pero no
calle, que produce exactamente el mismo desajuste con otra forma.

---

## 2026-09-15 · La clave de Mapas viaja por el manifiesto

**Contexto.** RNF-06 manda que ningún secreto viva en el código fuente, y el
proyecto ya lee tres claves desde `local.properties` y las publica como campos de
`BuildConfig`. El SDK de Mapas no lee `BuildConfig`: busca un `meta-data` llamado
`com.google.android.geo.API_KEY` dentro del manifiesto.

**Decisión.** `MAPS_API_KEY` se lee de `local.properties` con la misma función
`secret()` que las demás, pero se entrega como marcador de posición del manifiesto
en vez de como campo de `BuildConfig`.

**Razonamiento.** Es la única forma de dársela al SDK sin escribirla en un archivo
versionado. La consecuencia de no ponerla es visible y no rompe la compilación: el
marcador queda vacío, la aplicación arranca, y el mapa dibuja una cuadrícula en
blanco mientras el registro dice `Authorization failure`. Eso es preferible a un
error de Gradle que impida compilar una copia limpia del repositorio, que es el
mismo criterio que ya se aplicó a las claves de Supabase.

**Consecuencia.** `README.md` suma la variable a la lista de claves que hay que
poner antes de compilar, y habilitar «Maps SDK for Android» en el proyecto de
Google Cloud pasa a ser un paso de puesta en marcha. Se comprobó que la clave que
trae `app/google-services.json` no sirve para esto: el SDK responde
`Authorization failure` porque esa clave no tiene habilitado ese servicio.

---

## 2026-09-15 · La primera dirección se decide bloqueando la fila del perfil

**Contexto.** El disparador `addresses_first_is_primary` comprueba si la persona
ya tiene alguna dirección y, si no, marca la que entra como principal. La
revisión del pull request #4 señaló que esa comprobación no está serializada:
dos inserciones simultáneas del mismo perfil ven las dos que no hay ninguna,
reclaman las dos el distintivo, y una pierde contra el índice único parcial
`idx_addresses_profile_primary`.

**Decisión.** El disparador bloquea la fila del perfil —`select 1 from
public.profiles where id = new.profile_id for update`— antes de comprobar.

**Razonamiento.** No se puede bloquear la fila que se quiere contar, porque
todavía no existe; hay que bloquear algo que sí existe y que identifique a la
misma persona, y el perfil es esa fila. Dos inserciones de la misma persona se
ponen en fila, la segunda ve la primera y no reclama nada. El bloqueo dura lo que
la transacción y no alcanza a los perfiles de nadie más, de modo que dos personas
registrando su dirección a la vez no se estorban.

Se descartaron dos alternativas. Un bloqueo consultivo, `pg_advisory_xact_lock`,
no depende de permisos sobre otra tabla, pero introduce un espacio de nombres de
identificadores numéricos que hay que documentar y respetar en cada uso futuro, y
el proyecto no tiene ninguno todavía. Capturar la violación de unicidad y
reintentar convierte un caso raro en código que se ejecuta siempre y que hay que
probar. El bloqueo de fila es una línea y se lee.

Se comprobó antes de escribirlo que el bloqueo funciona con las políticas
puestas: con `set local role authenticated` y las credenciales del profesional,
la consulta devuelve su fila y la bloquea.

**Consecuencia.** Lo que fallaba no era la invariante sino el guardado: el índice
único siempre impidió que hubiera dos direcciones principales. Corregir la
carrera cambia un fallo intermitente sin explicación por una espera de
milisegundos. HU-06, que agrega elegir entre varias direcciones, hereda el mismo
disparador ya serializado.

---

## 2026-09-15 · Rediseño de la pantalla de bienvenida sin cifras reales ni fotografía del kit

**Contexto.** El autor pidió, fuera del flujo normal de una historia de usuario,
rediseñar `WelcomeScreen` a partir de una referencia visual (`startup.svg`) que
él mismo aportó, reconociendo de entrada que el pedido «tal vez se sale de las
normas»: una cabecera con degradado, una insignia de calificación («4.9
Valoración»), una insignia de disponibilidad («40+ profesionales») con un punto
verde parpadeante, una fotografía circular de una paciente y una profesional, y
enlaces a «Términos y condiciones» / «Política de privacidad» que la aplicación
todavía no tiene. Ninguna historia de `plan.md` pide estas cifras ni esos
enlaces, así que la Disciplina de alcance de `CLAUDE.md` los habría rechazado
por defecto; el autor autorizó explícitamente la excepción al elegir, entre las
opciones planteadas, incluir el diseño completo como contenido de mercadeo.

**Decisión.** Se reconstruyó `WelcomeScreen` siguiendo la referencia, con tres
salvedades que si se sostienen sin autorización expresa:

1. **La fotografía de la referencia no se usa.** El archivo SVG traía incrustada
   una fotografía de una paciente y una profesional que resultó ser del mismo
   tipo que ya prohíbe `docs/design-system.md`, sección «Fotografías de
   personas»: material de un kit de terceros, de licencia no verificada. Se
   sustituyó por un círculo decorativo con un corazón de Material Symbols, sin
   representar a ninguna persona real. El autor pidió después una animación de
   latido en vez de un icono fijo; el resultado es `PulsingHeartIcon`
   (`ui/components/`), con un pulso de dos tiempos («lub-dub») en vez de una
   respiración genérica, que también respeta «Quitar animaciones».
2. **«4.9 Valoración» y «40+ profesionales» son texto de mercadeo fijo**, en
   `values-es/strings.xml` y `values/strings.xml`, no una cifra calculada desde
   `reviews` ni desde `professional_directory`. No se presentan como si
   estuvieran leyendo la base, y ninguna prueba las trata como tales.
3. **Los enlaces legales son texto, no controles.** No hay pantalla de
   términos ni de política de privacidad todavía, así que no reaccionan al
   toque: `.claude/rules/compose.md` exige que un control diga lo que hace al
   pulsarlo, y un enlace sin destino incumpliría esa regla si se viera como uno.
   El día que esa pantalla exista, dejan de ser `Text` y pasan a serlo.

De la referencia también salieron tres componentes nuevos, pensados para
reutilizarse: `AvailabilityDot` y `PulsingHeartIcon` (`ui/components/`), que
comparten la comprobación de «Quitar animaciones» del sistema
(`core/util/MotionPreference.kt`), y el parámetro `leadingIcon` agregado a
`PrimaryButton` para el logotipo de Google, con valor por omisión nulo para no
afectar los ocho usos existentes. Ese logotipo se dibuja sobre un círculo blanco
fijo —nunca `MaterialTheme.colorScheme.surface`— porque la marca de Google se
diseña para fondo claro sin importar el tema de la aplicación que lo aloja; sin
el círculo, la «G» se pierde contra el teal del botón. El patrón completo de la
cabecera queda documentado en `docs/design-system.md`, sección 5, «Cabecera de
bienvenida con degradado», para las próximas pantallas que el autor mencionó
que vendrán.

**Razonamiento.** Verificar en el emulador con el tamaño de fuente del sistema
al 200 % reveló un defecto real, no solo cosmético: la primera versión fijaba la
altura de la cabecera con un cálculo en `dp` a partir del alto de pantalla, y con
texto más grande —o con una pantalla angosta, probado con `wm size` en 360 dp de
ancho— la insignia de calificación crecía lo suficiente para encajarse contra el
círculo decorativo, dejando asomar solo la punta del icono. La cabecera se
reescribió para que `Column` mida su propio contenido con espaciado en vez de
posiciones absolutas calculadas para el tamaño de reposo: crece con el texto en
lugar de solaparlo. `.claude/rules/compose.md` exige verificar toda pantalla al
200 %; este hallazgo es la razón concreta de por qué esa regla existe.

**Consecuencia.** El copy de bienvenida cambió (`auth_welcome_title` pasa de
«Atención de salud en tu casa» a «Salud en Casa», y el subtítulo se reescribió
para coincidir con la referencia), así que cualquier historia futura que cite
ese texto literal debe releerlo. Los enlaces legales quedan como deuda visible:
en cuanto exista una historia de términos y política de privacidad, hay que
volver a `WelcomeLegalFooter` en `WelcomeScreen.kt` y convertirlos en controles
reales.

---

## 2026-09-15 · HU-06: marcar como principal vuelve a leer la lista, y el cuarto criterio no agrega código

**Contexto.** HU-06 extiende la característica de direcciones de HU-05 —hasta
entonces limitada a una sola, siempre la principal— para listar varias,
marcar cualquiera como principal y eliminarlas. Dos preguntas de diseño no
tenían una respuesta evidente, y una tercera resultó no ser una pregunta de
diseño en absoluto.

**Decisión 1. Marcar una dirección como principal se implementa como un
`PATCH` de un solo campo (`PrimaryAddressRow`, solo `is_primary`), y el
resultado que ve la pantalla se obtiene volviendo a pedir la lista completa,
no calculando en el cliente cuál otra fila dejó de ser principal.**

**Razonamiento.** Quién deja de ser principal ya lo decide
`addresses_unmark_previous_primary`, el disparador que existe desde HT-04.
Repetir esa regla en Kotlin —"busca la fila que hoy es principal y ponle
`false`"— crearía una segunda fuente de verdad que puede desincronizarse de
la primera, y es exactamente el tipo de optimismo que ya causó una carrera en
HU-05 con la primera dirección. Releer la lista tras un `PATCH` exitoso es
más lento en un salto de red, pero el mismo principio ya rige
`AddressRepository.saveAddress`, que redibuja desde la fila que devolvió el
servidor y no desde el texto que se escribió: es la forma establecida de este
proyecto de tratar al servidor como la verdad.

**Consecuencia.** `AddressListViewModel.onSetPrimaryClick` no tiene ninguna
lógica de reordenamiento; su única responsabilidad tras un éxito es llamar a
`load()` de nuevo. Cualquier característica futura que también dependa de
qué dirección es la principal debe seguir el mismo patrón: pedir el dato, no
inferirlo de una respuesta parcial.

**Decisión 2. Eliminar una dirección exige un paso de confirmación explícito
en el modelo de vista (`confirmingDeleteId`), separado del identificador que
efectivamente se está borrando (`pendingId`).**

**Razonamiento.** El criterio de aceptación dice «cuando confirmo, entonces
desaparece», lo que implica que existe un paso previo que no borra nada. Sin
un estado propio para «esperando confirmación», la única forma de exigirlo
sería un diálogo controlado enteramente por la capa de presentación sin que
el modelo de vista supiera de él, lo que habría dejado sin probar con JUnit
la regla de negocio más importante del criterio: que un toque en «Eliminar»
por sí solo nunca llega al repositorio.

**Decisión 3. El cuarto criterio —«un profesional sin dirección principal no
aparece en búsquedas»— no se implementa: ya lo garantiza el esquema desde que
HT-04 se aplicó, y esta historia no le agrega código.**

**Razonamiento.** `search_nearby_professionals` une `professionals` con
`addresses` mediante `join ... on a.profile_id = pro.id and a.is_primary`. Al
ser una unión interna, un profesional sin ninguna fila con `is_primary =
true` no genera fila de resultado, sin que haga falta ningún `where` que lo
excluya a propósito. RN-02 —«la búsqueda considera únicamente la dirección
principal»— ya estaba resuelta por el mismo motivo. El único trabajo real de
esta historia sobre este criterio fue confirmarlo leyendo la función en
`20260911120600_functions.sql`, no escribir nada nuevo.

**Consecuencia.** Nadie debe reabrir este criterio al construir HU-11 (la
búsqueda por cercanía, Sprint 4) esperando encontrar una condición de
visibilidad pendiente: la condición ya está en la función que HU-11 va a
consumir. Si HU-11 alguna vez necesita relajar esta regla —por ejemplo, para
degradarse a la ciudad declarada cuando no hay dirección principal—, es un
cambio de `search_nearby_professionals`, no de `addresses`.

**Nota sobre la verificación de este criterio.** No se comprobó con un
experimento nuevo contra la base remota, como sí hicieron HU-04 y HU-05 para
invariantes de esta clase: las consultas de solo lectura contra el proyecto
quedaron bloqueadas por el clasificador de modo automático de la sesión que
implementó esta historia, a mitad de una comprobación de la fila de un
profesional (motivo indicado por la herramienta: «Production Reads»). La
verificación queda como procedimiento para el autor en `plan.md`, historia
HU-06, «Verificación pendiente del autor».

---

## 2026-09-16 · Marcar como principal no escribía nada

**Contexto.** El autor probó HU-06 apenas se entregó y reportó que «marcar
como principal» no funcionaba, ni desde la aplicación ni comprobándolo por
SQL, y pidió reproducir el error hasta la raíz antes de corregirlo.

**Decisión.** `SupabaseAddressDataSource.setPrimary` deja de mandar un objeto
`@Serializable` (`PrimaryAddressRow`, ya eliminado) y construye el cuerpo del
`PATCH` con el operador `update({ set("is_primary", true) })` del SDK, igual
que `SupabaseProfileDataSource.setAvailableNow` desde HU-04.

**Razonamiento.** La reproducción, hecha con `npx supabase db query --linked`
dentro de transacciones con `rollback` sobre las direcciones de prueba que el
autor ya había creado, descartó primero la base: los tres disparadores de
`addresses` estaban bien definidos y en el orden correcto, y un
`update ... set is_primary = true` directo funcionaba tanto con privilegios
completos como simulando al usuario autenticado con `set local role
authenticated` y `set local request.jwt.claims`. El problema estaba en el
cliente. `install(Postgrest)`, en `CoreModule`, no recibe el
`Json { encodeDefaults = true }` que ese mismo archivo construye para
`DataStoreSessionManager` — no hay ninguna línea que lo conecte—, así que cae
al serializador propio de supabase-kt
(`KotlinXSerializer(Json { ignoreUnknownKeys = true })`), con
`encodeDefaults` en `false`, el valor de la biblioteca. `PrimaryAddressRow`
declaraba `isPrimary: Boolean = true`; como el valor codificado coincidía con
el valor por omisión declarado, kotlinx.serialization lo omitía del cuerpo.
El `PATCH` viajaba como `{}`: ninguna columna cambiaba, y
`addresses_unmark_previous_primary` —que solo se dispara en
`update of is_primary`— nunca se evaluaba. Se confirmó con una prueba JVM
desechable antes de tocar el código: codificar `PrimaryAddressRow(isPrimary =
true)` con el `Json` real de producción daba `{}`. La prueba se retiró junto
con la clase, una vez aplicada la corrección.

Se descartó simplemente quitarle el valor por omisión a `isPrimary` — habría
bastado para arreglar este caso puntual— porque el operador `update({ set(...)
})` no depende en absoluto de `encodeDefaults`: escribe directo a un mapa de
`JsonElement`, así que ninguna futura propiedad con un valor por omisión que
coincida con el valor real puede volver a desaparecer del cuerpo. Es además el
patrón que ya existía en el proyecto para una actualización parcial de una
sola columna.

**Consecuencia.** Ninguna otra escritura del proyecto depende hoy de un valor
por omisión que kotlinx.serialization pueda omitir: `AddressRow.reference` no
declara uno, y los campos de `SaveProfileParams` viajan como argumentos
nombrados de `save_my_profile`, cuyo valor por omisión vive en la firma SQL de
la función, no en la fila. Pero cualquier característica futura que escriba
una fila parcial desde un objeto serializable —no una llamada a función—
tiene que evitar declarar un valor por omisión en la propiedad que va a
cambiar, o preferir directamente `update({ set(...) })`. Vale la pena, en
algún momento sin apuro, decidir si `install(Postgrest)` debería recibir de
forma explícita el `Json` de `CoreModule` para que ambos coincidan de raíz;
no se hizo aquí porque cambiar la configuración global del cliente para
corregir un solo campo era más alcance del que este defecto pedía.

---

## 2026-09-16 · Guardar una dirección vuelve a la lista

**Contexto.** El autor pidió que, tras guardar una dirección, la aplicación
fuera directamente a «Mis direcciones» en vez de quedarse en el formulario
mostrando «Dirección guardada.».

**Decisión.** `AddressScreen` recibe `onSaved: () -> Unit` y lo dispara con
`LaunchedEffect(uiState)` en cuanto el estado llega a `SaveStatus.Saved`; el
grafo de navegación lo conecta con `navController.popBackStack()`.

**Razonamiento.** Es el mismo patrón que `WelcomeScreen.onSignedIn` y
`RoleSelectionScreen.onRoleAssigned` ya usan para navegar tras un resultado
asíncrono, así que no hacía falta inventar uno nuevo. `popBackStack()` y no
`navigate(AddressListRoute)`: `AddressRoute` solo se alcanza hoy desde
`AddressListRoute`, que ya está debajo en la pila, y navegar hacia adelante
apilaría una segunda copia de la lista en vez de volver a la que ya estaba
abierta.

**Consecuencia.** Si alguna vez `AddressRoute` se vuelve alcanzable desde otra
pantalla que no sea la lista, esta decisión habría que revisarla.

> **Corregida el mismo día.** La primera versión de esta decisión conectaba
> `onSaved` con `popBackStack()`. El autor probó guardar una tercera
> dirección con dos ya registradas y la lista, al volver, seguía mostrando
> solo las dos anteriores. Ver la entrada siguiente.

---

## 2026-09-16 · La lista de direcciones no se refrescaba al volver de guardar

**Contexto.** Con el ajuste anterior ya aplicado —`onSaved` navegando de
vuelta a la lista—, el autor probó guardar una tercera dirección teniendo ya
dos registradas y la lista, al volver, seguía mostrando solo las dos
anteriores. Pidió que lo mismo se revisara para editar.

**Decisión.** `onSaved` deja de usar `navController.popBackStack()` y pasa a
`navController.navigate(AddressListRoute) { popUpTo(AddressListRoute) {
inclusive = true } }`.

**Razonamiento.** `popBackStack()` vuelve a la entrada de `AddressListRoute`
que ya estaba en la pila desde antes de abrir el formulario, y Navigation
Compose conserva el `AddressListViewModel` de esa entrada mientras no se
destruye. Ese modelo de vista carga la lista una sola vez, en su `init`, así
que volver a él no la actualiza: sigue mostrando la foto de cuando se abrió
la pantalla, sin la dirección que se acaba de guardar ni el cambio que se
acaba de editar. Sacar la entrada vieja de la pila con `popUpTo(...) {
inclusive = true }` y volver a navegar a la misma ruta crea una entrada
nueva, con un `AddressListViewModel` recién creado que carga la lista
completa por primera vez —ya con el cambio adentro—, en vez de reutilizar uno
que nunca se enteró de que algo cambió.

**Consecuencia.** El mismo `onSaved` cubre agregar y editar, así que ambos
flujos quedan corregidos con un solo cambio. Cualquier pantalla futura de
este proyecto que vuelva a una lista después de crear o editar uno de sus
elementos debe recordar este mismo problema: un modelo de vista de Compose
Navigation no se entera solo de que la pantalla a la que pertenece volvió a
primer plano.

---

## 2026-10-01 · El rol deja de ser único: `profile_roles` y `active_role`

**Contexto.** Una reunión con la contraparte del negocio pidió que una misma
persona sea paciente y profesional y alterne entre ambos, como un conductor de
inDrive o Uber alterna entre conducir y viajar. El proyecto llevaba desde el
Sprint 1 con lo contrario escrito en cinco lugares: la columna escalar
`profiles.role`, el disparador `profiles_guard_role`, la función `assign_my_role`,
las dos políticas de inserción de `patients` y `professionals`, y
`save_my_profile`.

**Decisión.** Los roles de una persona viven en `profile_roles(profile_id, role)`,
de solo agregar. El rol en el que está vive en `profiles.active_role`.
`profiles.role` se elimina.

**Razonamiento.** Se evaluaron tres formas. Un arreglo `roles user_role[]` en
`profiles` es la más rápida de escribir y la peor de consultar: no hay clave
foránea que valide sus elementos, y la restricción «el rol activo es uno de los
que tengo» pasaría a ser un disparador. Tres columnas booleanas —`is_patient`,
`is_professional`— obligan a una migración cada vez que aparece un rol. La tabla de
pertenencia da una clave primaria sobre la que apoyar la integridad del rol activo
y una política de seguridad propia, que es donde este proyecto prefiere que vivan
las garantías.

`profiles.role` **se elimina en lugar de conservarse** como «rol principal»
denormalizado. Dos fuentes de verdad para el mismo hecho divergen, y la copia que
nadie lee se queda obsoleta sin que nada falle. Es el «campo suelto para salir del
paso» que la entrada del 2026-09-08 prohíbe.

**Qué resultó más barato de lo estimado.** La estimación inicial fue que habría
que reescribir las políticas de las quince tablas. Al leer el esquema efectivo
resultaron ser **dos**: `patients_insert_own` y `professionals_insert_own`, más el
ayudante `is_admin()`. Todo lo demás resuelve por pertenencia —`patient_id =
auth.uid()`, `professional_id = auth.uid()`, o la existencia de una fila en
`professionals`—, de modo que `services`, `payments`, `messages`, `reviews` y
`request_offers` sobrevivieron sin tocarse. El dato cambió la decisión de cuándo
hacerlo: con ese costo, hacerlo ahora es más barato que convivir con el modelo
viejo un sprint más.

**Consecuencia.** `add_my_role` reemplaza a `assign_my_role` y deja el rol nuevo
como activo. El disparador `profiles_guard_role` desaparece, porque la regla que
hacía cumplir —un rol no se cambia— dejó de ser la regla; la que queda —un rol no
se agrega dos veces— la hace cumplir la clave primaria de `profile_roles`. La
autoasignación de administrador pasa a morir en el `with check` de la política de
inserción, que es un lugar más fuerte que un disparador porque no admite excepción
por `is_admin()`.

---

## 2026-10-01 · La seguridad se decide por posesión del rol, nunca por rol activo

**Contexto.** Con dos roles por persona aparece la pregunta de si las políticas de
seguridad deben mirar `active_role`. La lectura intuitiva dice que sí: si estoy en
modo paciente, no debería poder escribir como profesional.

**Decisión.** Ninguna política de seguridad lee `active_role`. Las políticas
deciden por posesión del rol y por pertenencia de la fila. `active_role` es estado
de presentación.

**Razonamiento.** Una política que mirara el rol activo no impediría nada. Quien
tiene ambos roles cambia de rol cuando quiere —es justamente la funcionalidad que
se está construyendo—, así que la restricción se saltaría cambiando de rol y
repitiendo la petición. Sería teatro de seguridad: coste de implementación y
mantenimiento a cambio de una garantía que no existe. Lo que sí es una frontera
real es la posesión, y esa no se puede eludir desde el cliente.

**Por qué entonces vive en el servidor y no en `DataStore`.** Porque es
continuidad, no seguridad: el rol activo debe sobrevivir a una reinstalación y ser
el mismo en otro dispositivo. `DataStore` cubre sesión y preferencias de este
dispositivo, y el rol en el que alguien trabaja no es una preferencia de
dispositivo.

**Consecuencia.** La separación queda explícita y conviene que siga así: cuando el
Sprint 5 escriba la bandeja del profesional, el filtro por rol activo es un `where`
de la consulta o una condición de la pantalla, nunca una política. Y la matriz de
permisos de `docs/requirements.md` sección 7 se lee por rol activo para lo que la
aplicación muestra, y por posesión para lo que la base de datos permite.

---

## 2026-10-01 · El rol activo lo garantiza una clave foránea compuesta

**Contexto.** `profiles.active_role` tiene que ser uno de los roles que la persona
tiene en `profile_roles`. Un `check` no sirve: no puede consultar otra tabla.

**Decisión.** `profiles` declara
`foreign key (id, active_role) references profile_roles(profile_id, role)`, que
apunta a la clave primaria de esa tabla. La columna admite nulo hasta que se elige
el primer rol.

**Razonamiento.** Las alternativas eran un disparador `before update` que
consultara `profile_roles`, o una validación en el caso de uso. El disparador es
código que hay que mantener y probar para expresar algo que el motor ya sabe hacer;
la validación en el caso de uso no es una garantía, porque la API REST permite el
`PATCH` directo sin pasar por la aplicación.

Que la columna admita nulo no abre un hueco: con `match simple`, que es el
comportamiento por omisión, la restricción se satisface cuando alguna columna de la
clave es nula, y eso es exactamente lo que se quiere mientras la persona no tenga
ningún rol.

Es el mismo criterio que INV-10 aplica a los pagos, donde el total iguala la suma
de la comisión y el monto del profesional por una restricción del motor y no por
una validación de la aplicación.

**Consecuencia.** El cambio de rol no necesita función almacenada ni validación
previa: una actualización directa de la columna es imposible de corromper. Y la
prueba `activeRoleMustBeOneOfTheHeldRoles` vigila el lado del dominio, donde
`ProfileRoles` modela la misma regla para que un estado imposible no sea
representable en memoria.

---

## 2026-10-01 · El cambio de rol se escribe con una consulta del cliente

**Contexto.** Las dos escrituras de rol anteriores del proyecto —elegir el rol y
guardar el perfil— son funciones almacenadas, por atomicidad. Cambiar de rol
parece el caso siguiente de la misma serie.

**Decisión.** Cambiar de rol es una actualización directa de `profiles.active_role`
a través de `profiles_update_own`. No hay función almacenada.

**Razonamiento.** Es una sola columna de una sola tabla: no hay nada que pueda
quedar a medias, así que la atomicidad que justificaba las otras dos funciones no
aplica. Y la única regla que había que garantizar —que el rol sea uno de los que la
persona tiene— ya la impone la clave foránea compuesta. Una función almacenada aquí
sería ceremonia: `.claude/rules/supabase.md` reserva las funciones de servidor para
tres casos y este no es ninguno. Es el mismo razonamiento de la entrada del
2026-09-15 sobre guardar una dirección con una consulta del cliente.

**La escritura usa `update { set(...) }` y no un objeto serializable.** El proyecto
ya pagó este defecto en HU-06, el 2026-09-16: `install(Postgrest)` no recibe
`encodeDefaults = true`, de modo que un campo cuyo valor coincide con su valor por
omisión desaparece del cuerpo de la petición y el `PATCH` que viaja es `{}`. Un rol
activo es un enumerado sin valor por omisión, así que hoy no caería en la trampa,
pero el patrón se mantiene porque la razón para preferirlo no depende del tipo.

**Consecuencia.** `SwitchActiveRoleUseCase` valida que el rol se tenga antes de
escribir, igual que `AddRoleUseCase` valida que no se tenga. Esa validación evita
la petición inútil; la garantía sigue siendo del motor.

---

## 2026-10-01 · La reputación se separa por rol

**Contexto.** `average_rating` y `total_reviews` vivían en `profiles` desde el
2026-09-11, con el argumento de que la reputación es un atributo de la persona.
Con rol múltiple, el promedio del profesional arrastraría las calificaciones que
recibió como paciente. Peor: `reviews_select_visible` hace pública toda reseña cuyo
destinatario esté en `professional_directory`, sin mirar de qué lado del servicio
estuvo, de modo que las reseñas recibidas como paciente se volverían públicas en
cuanto esa persona fuera aprobada como profesional. RF-12.4 solo hace pública la
reputación del profesional.

**Decisión.** `average_rating` y `total_reviews` bajan a `patients` y a
`professionals`. `recalculate_reputation()` deriva el lado desde `services` y
escribe en la tabla correspondiente. `reviews_select_visible` exige que el
destinatario haya sido el profesional de ese servicio.

**Razonamiento.** La entrada de 2026-09-11 describió el costo de esta forma con
precisión —«el paciente necesitaría una columna paralela en `patients` y el
disparador de recálculo tendría que decidir a cuál escribir según el rol del
destinatario»— y lo descartó por complejidad innecesaria. Lo era, con un rol por
persona. Con dos, ese costo compra una corrección que antes no hacía falta y ahora
sí: la alternativa es una fuga de datos que contradice un requisito escrito.

El lado se deriva de `services` y no de `profile_roles` porque lo que define en qué
rol se recibió una calificación es la atención concreta, no los roles que la
persona tiene hoy. Alguien puede recibir una reseña como paciente y activar el rol
profesional al mes siguiente; la reseña no cambia de lado por eso.

**Consecuencia.** `professional_directory` y `search_nearby_professionals` leen la
reputación de `professionals`. Los guardias de columnas gestionadas por el servidor
se reparten: `profiles` conserva el de `active`, y `patients` gana el suyo, que
antes no tenía porque no tenía columnas que proteger. RN-14 recoge la regla en
`docs/requirements.md`.

---

## 2026-10-01 · El domicilio y la base profesional son direcciones distintas

**Contexto.** `professional_covers()` y `search_nearby_professionals()` usan la
única dirección `is_primary` de la persona como centro de su radio de cobertura.
Para alguien con un solo rol eso es correcto. Para alguien con dos, el domicilio
donde quiere ser atendido y la base desde la que cubre una zona colapsan en la
misma fila, y no hay forma de expresar que son distintas.

**Decisión.** `addresses` gana `is_professional_base`, con índice único parcial y
disparador de desmarcado, espejo exacto de los de `is_primary`. Las dos funciones
de cercanía pasan a usar la columna nueva.

**Razonamiento.** La alternativa era conservar una sola dirección principal para
ambos roles y anotar la limitación como trabajo futuro. Se descartó porque la
cercanía es el eje del producto: RF-06.1 y RN-02 dependen de qué punto es el centro
del radio, y dejar ese punto ambiguo compromete la historia de búsqueda del
Sprint 4, que es la que el proyecto todavía no ha podido demostrar.

La columna se agrega en lugar de reutilizar `is_primary` con otro significado según
el rol, que habría sido más barato y mucho peor: el mismo dato significando dos
cosas según quién lo lea es como se construye un esquema que nadie puede razonar.

**El relleno preserva el comportamiento actual.** La migración marca como base la
dirección principal de quien tiene el rol profesional. Sin eso, la columna nacería
vacía y todo profesional aprobado desaparecería de las búsquedas en el instante de
aplicarla, porque la unión que lo encuentra es interna.

**Consecuencia.** El cuarto criterio de HU-06 cambia de enunciado —«sin dirección
principal» pasa a «sin base profesional»— y lo sigue garantizando el mismo `join`
interno, sin código nuevo. RN-02 se reescribe. La pantalla de direcciones ofrece la
marca solo a quien tiene el rol profesional, de modo que un paciente no ve un
control que no significa nada para él.

---

## 2026-10-01 · El cambio de modelo entra como Sprint 2.5 y suspende el Sprint 3

**Contexto.** La reunión que cambió el modelo de rol ocurrió con el Sprint 3 ya
iniciado y HU-06 en curso, a falta de su verificación en dispositivo. Había que
decidir dónde entra el trabajo sin falsear la cronología de un documento que es
evidencia académica.

**Decisión.** Un sprint nuevo, numerado 2.5, que suspende el Sprint 3. Las
historias usan los números siguientes libres —HU-34 a HU-36 y HT-16— sin renumerar
nada.

**Razonamiento.** Meter el refactor dentro del Sprint 3 habría mezclado dos
objetivos de sprint distintos y dejado su retrospectiva sin poder decir nada útil
sobre ninguno. Ponerlo después del Sprint 3 habría significado escribir HU-07 dos
veces, porque la verificación ramifica por rol y con rol múltiple el conjunto de
documentos pasa a ser la unión de los roles que la persona tenga.

El número 2.5 expresa la dependencia y no la fecha: el trabajo pertenece al bloque
de perfiles que cerró el Sprint 2, y toda historia del Sprint 3 en adelante lo
presupone. SCRUM admite repriorizar el Product Backlog en cualquier momento; lo que
no admite es cambiar el alcance del sprint en curso sin dejarlo explícito, y de ahí
que el Sprint 3 quede suspendido en el documento en vez de simplemente continuar.

**Los números de historia no se reasignan.** Insertar HU-06a o correr HU-07 a
HU-33 un lugar habría roto todas las referencias cruzadas de este archivo, que ya
está entregado. El número es un identificador, no un orden de ejecución, y el plan
lo dice de forma explícita.

**Consecuencia.** HU-06 no se traslada por tercera vez: se queda en el Sprint 3 y
se cierra al reanudarlo. La velocidad del Sprint 2.5 se mide aparte, lo que da por
fin la ocasión de cerrar un sprint por plazo que la retrospectiva del Sprint 2
reclamaba, porque este sprint tiene una fecha de corte que no depende de agotar el
alcance.

---

## 2026-10-02 · Una subconsulta dentro de una política obedece a las políticas de la tabla que consulta

**Contexto.** Los experimentos SQL de HT-16 destaparon dos defectos del mismo
origen, uno preexistente y otro introducido ese mismo día.

`request_offers_insert_participants` validaba el hilo de una contraoferta con
`exists (select 1 from public.request_offers parent ...)`. Una expresión de
política que consulta su propia relación hace que PostgreSQL levante `42P17`,
«infinite recursion detected in policy», de modo que la política estaba rota para
**toda** inserción, no solo para la autonegociación. Llegó con la migración
correctiva del 2026-09-12 y nadie lo notó porque emitir una oferta es alcance del
Sprint 6 y nunca se había insertado ninguna.

`reviews_select_visible`, reescrita ese día para que solo fueran públicas las
reseñas recibidas como profesional, expresó la condición como
`exists (select 1 from public.services s ...)`. Esa subconsulta corre bajo las
políticas de `services`, y `services_select_participants` solo muestra un servicio
a su paciente o a su profesional. Para un tercero —el público de una reseña
pública— no devolvía nada, así que ninguna reseña era pública.

**Decisión.** Cuando una política necesita mirar otra tabla, la consulta va en una
función `security definer` que devuelve un booleano, o en una vista
`security_invoker = false`. Nunca como subconsulta directa dentro de la política.
Se crean `offer_continues_thread` y `was_the_professional_of` con ese patrón.

**Razonamiento.** Las dos alternativas evaluadas fueron relajar las políticas de
`services` y de `request_offers` para que el tercero pudiera leerlas, o mover la
pregunta a una función definidora. La primera es inaceptable: abriría filas
completas —montos, partes, identificadores— para contestar un booleano, y rompería
INV-13 por una comodidad de implementación.

Una función definidora es segura aquí porque devuelve exactamente un `boolean` y
nada más: de qué lado de un servicio estuvo alguien, o si una oferta padre
pertenece al mismo hilo. No entrega una fila, ni un monto, ni un identificador, y
quien llama ya conoce los datos que pasa como argumentos. `professional_directory`
funcionaba desde el principio por esta misma razón: es `security_invoker = false`,
así que corre con los privilegios de su dueño.

**Lo que delató el primer defecto, y conviene no olvidar.** El experimento probaba
las dos inserciones, la ilegítima y la legítima, y las dos fallaron con el mismo
`SQLSTATE`. Un rechazo de política y un error de recursión no son el mismo
resultado, y solo uno estaba previsto. Un experimento que hubiera comprobado
únicamente que la inserción ilegítima fallaba habría dado por buena una política
inservible. Una prueba de seguridad tiene que demostrar que **discrimina**, no solo
que deniega.

**Consecuencia.** Toda política futura que necesite consultar otra tabla sigue este
patrón. Las vigentes que ya lo hacen —`professional_services_select_public`,
`availability_slots_select_public`, las de `messages`, las de `payments` y las de
`services`— quedan por revisar con este criterio al llegar a su sprint; las dos
primeras son seguras porque consultan `professional_directory`, que es la vista
definidora. Las correcciones viven en
`20261002135541_fix_offer_policy_recursion` y
`20261002135908_fix_public_review_visibility`, que son migraciones nuevas porque
las que contenían los defectos ya estaban aplicadas.

---

## 2026-10-02 · Una fila de acciones que crece envuelve, y el control segmentado lleva etiquetas cortas

**Contexto.** La verificación en dispositivo del Sprint 2.5 encontró dos defectos
de disposición que ninguna prueba del proyecto podía atrapar.

Agregar «Usar como base profesional» como cuarta acción de la lista de direcciones
hizo que «Editar» y «Eliminar» **dejaran de componerse**. No quedaron recortadas
fuera de pantalla: desaparecieron del árbol de vistas, comprobado con
`uiautomator dump`. El `Row` que las contenía no envuelve, y una dirección pasó a
ser imposible de editar o eliminar, rompiendo dos criterios de HU-06 desde una
historia distinta.

Y el control segmentado del cambio de rol se rompía al 200 % de tamaño de fuente:
«Profesional de salud» desbordaba su segmento y se salía de la píldora.

**Decisión.** La fila de acciones pasa a `FlowRow`. El control segmentado recibe
etiquetas cortas propias —«Paciente» y «Profesional»— mediante
`UserRole.shortLabelRes()`, distintas de las que usa «Mi perfil».

**Razonamiento.** Lo del control segmentado no era una sorpresa:
`docs/design-system.md`, apartado 5, ya advierte que no admite etiquetas largas al
ancho de un teléfono, y es exactamente la razón por la que HU-04 eligió un grupo de
opciones para el tipo de profesional. Lo correcto era respetar esa guía dándole
etiquetas que quepan, no reemplazar el componente. Son inequívocas bajo un
encabezado que ya dice «Estás usando la aplicación como».

Se descartó acortar `profile_role_professional`, que es la etiqueta de «Mi perfil»
y ahí sí debe decir «Profesional de salud»: un control estrecho necesita una
etiqueta corta, y un título no.

`FlowRow` es API estable de Compose desde hace varias versiones, así que no
introduce la dependencia de una API en desarrollo que `CLAUDE.md` prohíbe.

**Consecuencia.** Toda fila de acciones cuyo número de elementos dependa de una
condición —y la de direcciones ya depende de tres— envuelve. Y la lección general
queda anotada: **el proyecto no tiene pruebas de interfaz**, de modo que un defecto
de disposición solo aparece mirando el dispositivo. La deuda de `androidTest` se
arrastra desde el Sprint 1 y ahora tiene dos ejemplos concretos de lo que deja
pasar, que es un argumento mejor que el que tenía.

---

## 2026-10-03 · Un criterio no se anota como «no verificable» sin haberlo intentado contra el entorno

**Contexto.** La verificación en dispositivo del Sprint 2.5 cerró doce de dieciséis
criterios el 2026-10-02 y declaró los otros cuatro no demostrables. Al día
siguiente, tres de los cuatro se verificaron sin escribir una línea de código.

- «El cambio de rol que falla» se había descartado porque exigía «provocar una
  caída de red a mitad de la petición». La provoca
  `adb shell cmd connectivity airplane-mode enable`, más
  `cmd wifi set-wifi-enabled disabled` porque el wifi del emulador no cae con el
  modo avión solo.
- «La elección de rol en el primer ingreso» se había descartado porque exigía «una
  cuenta de Google nueva». `adb shell dumpsys account` mostró que el emulador ya
  tenía una segunda, que nunca había ingresado a la aplicación.
- «La lista de direcciones de un paciente puro» se había descartado porque «la
  cuenta usada tiene los dos roles». Era cierto de esa cuenta, no del proyecto: la
  segunda, eligiendo «Paciente», lo demuestra.

**Decisión.** Antes de anotar un criterio como no demostrable, se intenta una vez
contra el entorno real y se registra qué comando o qué recurso faltó. «No
verificable» pasa a ser una conclusión con evidencia, no una estimación.

**Razonamiento.** Los tres motivos se dedujeron leyendo el código y los datos, que
es donde sí estaba la respuesta a «¿la regla se cumple?» pero no a «¿puedo
demostrarla?». La segunda pregunta es sobre el entorno —qué cuentas hay, qué
permite `adb`, qué estado admite el emulador— y no se contesta desde el código.
Deducirla ahí produce un falso negativo barato de cometer y caro de detectar: el
criterio queda sin marcar, la historia sin cerrar, y el sprint arrastra una deuda
que no existe.

El costo de la comprobación es asimétrico y eso cierra el argumento: intentarlo
cuesta un comando, y equivocarse cuesta evidencia que el tribunal va a echar en
falta.

**Consecuencia.** Los tres criterios quedaron marcados el 2026-10-03 con el
procedimiento que los demostró. El cuarto —«agregar dos veces el mismo rol»— se
cerró el 2026-10-04, y su historia confirma la regla una cuarta vez. Se había
dado por no demostrable porque no tiene gesto en la aplicación, lo cual es cierto,
pero la conclusión que se sacó —que por tanto no era demostrable— no lo era: solo
significaba que no era un criterio de interfaz. El camino existía en el CLI desde
siempre, `supabase db query`, y se había dado por ausente al leer una salida de
`--help` truncada en la mitad de la lista de subcomandos.

Las dos mitades del experimento confirmaron lo que se esperaba:
`select public.add_my_role('PATIENT')` levanta `P0001: role_already_held` en la
línea 30 de la función, y el `insert` directo contra la tabla levanta `23505`
contra `profile_roles_pkey`. `profile_roles` quedó con una sola fila para esa
persona, con el mismo `created_at` antes y después.

**Y hacían falta las dos.** `add_my_role` rechaza antes de llegar a la tabla, de
modo que llamarla sola prueba el guardia de la función y no la clave primaria, que
es lo que sostiene el invariante cuando alguien entra por PostgREST sin pasar por
la función. Es el mismo criterio que la entrada del 2026-10-02 fija para las
pruebas de política: hay que demostrar que **discrimina**, no solo que deniega. El
procedimiento concreto, con el comando y sus trampas de comillas, quedó en
`.claude/rules/testing.md`.

**Y una consecuencia para la deuda de `androidTest`.** Verificar que a un paciente
puro no se le ofrece la base profesional obligó a demostrar a mano que la acción
faltaba por rol y no por disposición —con una segunda dirección, que compone tres
acciones sin perder ninguna, y con la cuenta de doble rol como contraste en la
misma compilación—. Es la pregunta que una prueba de interfaz responde sola, y el
tercer ejemplo concreto de lo que esa deuda deja pasar. Ver la entrada del
2026-10-02 sobre la fila de acciones.

---

## 2026-10-03 · Eliminar una dirección marcada: el motor promueve si queda una, la persona elige si quedan varias

**Contexto.** La verificación de HU-06 del 2026-10-03 reprodujo el defecto que el
Sprint 2.5 había dejado anotado como sospecha. Con «Trabajo» como principal y
«Consultorio» sin marcar, eliminar «Trabajo» dejó a «Consultorio» como única
dirección y sin la marca. `addresses_first_is_primary` solo se dispara al
insertar, de modo que nada promueve a nadie al eliminar, y la persona queda con
direcciones y sin ninguna principal. Es el estado en el que estaban las filas del
autor.

`is_professional_base` tiene la misma forma y consecuencias peores. La unión de
`search_nearby_professionals` con `addresses` es interna, así que perder la base
saca al profesional de toda búsqueda **sin que nada se lo diga**: no recibe
solicitudes y la aplicación no tiene dónde explicárselo.

**Decisión.** Dos disparadores sobre `addresses`, en
`20261003120000_preserve_marked_addresses_on_delete`:

- `addresses_promote_last_address`, `after delete`: si la fila borrada llevaba
  alguna marca y queda **exactamente una** dirección, esa la hereda. Las dos
  marcas viajan juntas, porque quien se queda con una sola dirección no tiene
  nada que elegir sobre ninguna.
- `addresses_guard_marked_delete`, `before delete`: si la fila borrada lleva
  alguna marca y quedan **dos o más**, levanta `address_needs_successor`. La
  persona elige la heredera antes de eliminar.

El cliente resuelve la elección antes de escribir: `DeleteAddressUseCase` lee la
lista, y si hay que elegir devuelve `SuccessorRequired` sin tocar nada. La
pantalla pregunta, y con la respuesta traslada las marcas a la elegida y recién
entonces elimina.

**Razonamiento.** La alternativa evaluada fue promover siempre, con un criterio
automático —la más antigua, o la más cercana—. Se descartó por lo que significa
cada marca. La dirección principal es dónde te atienden, y cualquiera de las
tuyas es candidata; **la base profesional es desde dónde cubres tu zona**, y
elegirla por ti te pone en resultados de búsqueda centrados en una dirección que
nunca declaraste para eso. Promover en silencio una base equivocada es un defecto
peor que el que se está corrigiendo, porque llega hasta el paciente.

Con una sola superviviente no hay nada que elegir, así que ahí sí decide el motor:
preguntar una cosa cuya respuesta es única es un paso de más.

**Por qué el guardia está en el motor y no solo en la pantalla.** Quien pase por
la pantalla nunca lo ve: el cliente traslada la marca primero, de modo que la fila
que se elimina ya no la lleva. Dispara para todo lo demás, y PostgREST expone la
tabla tenga o no la aplicación una pantalla para ella. Es el mismo criterio que
INV-10 aplica a los pagos: la garantía es una restricción del motor, y lo que hay
en el cliente es la experiencia, no la garantía.

**El caso que casi rompe la eliminación de cuentas.** `addresses.profile_id`
referencia a `profiles` con `on delete cascade`, y la acción referencial corre
**después** de que la fila padre desaparece. Sin cuidado, eliminar una cuenta con
tres direcciones abortaría al llegar a la principal, porque el guardia vería dos
supervivientes y levantaría la excepción. Los dos disparadores comprueban que el
perfil siga existiendo, y la ausencia es justo lo que distingue una cascada de
alguien eliminando una dirección suya. RF-01.7 pide esa eliminación de cuenta.

**Verificado el 2026-10-04**, tras aplicar la migración. Los dos disparadores
discriminan: con un superviviente promueve —la dirección insertada sin la marca
quedó con `is_primary = true`—, con dos levanta `address_needs_successor`, y con
el perfil en vías de desaparecer no hace ninguna de las dos, de modo que eliminar
una cuenta con tres direcciones sigue funcionando. El relleno dejó cero personas
con direcciones y sin principal, y ninguna base profesional inventada. Las tres
pruebas corrieron dentro de transacciones con `rollback` y no dejaron residuo.

**Un efecto del relleno sobre datos reales.** La principal del autor quedó en la
dirección que tenía marcada como base profesional, porque era la más antigua y el
relleno marca esa. Es lo correcto según el criterio elegido —reproducir lo que
`addresses_first_is_primary` habría hecho— y a la vez semánticamente incómodo:
nadie quiere que su domicilio sea su oficina. Se corrige con un toque en la
aplicación. Vale como recordatorio de que un relleno acierta con la regla y no
necesariamente con la intención, y de que por eso conviene que sea reversible
desde la interfaz.

**El relleno corrige `is_primary` y deliberadamente no `is_professional_base`.**
Se marca como principal la dirección más antigua de quien tenga direcciones y
ninguna principal, que es la que `addresses_first_is_primary` habría marcado:
reproduce lo que debió pasar en vez de inventar una elección. Para la base no hay
equivalente, por la misma razón que arriba. Un profesional sin base simplemente no
aparece, que es lo que el cuarto criterio de HU-36 ya enuncia.

---

## 2026-10-04 · El borrado de una dirección marcada se serializa con el bloqueo que ya existía

**Contexto.** La revisión de HU-06 encontró que `addresses_guard_marked_delete` y
`promote_last_address` no estaban serializados contra
`first_address_is_primary`. Con una sola dirección marcada, eliminarla y crear
otra a la vez deja a la persona con la nueva y sin ninguna principal: el guardia
cuenta cero supervivientes, la inserción concurrente todavía ve la vieja y no
marca la nueva, y el borrado confirma después.

**Decisión.** Los dos disparadores de borrado toman el mismo bloqueo sobre la
fila de `profiles` que `first_address_is_primary` toma desde el 2026-09-15, en
`20261004090000_serialize_marked_address_delete`.

**Razonamiento.** No es un defecto nuevo: es el del 2026-09-15 visto desde el
otro lado. Aquella corrección serializó dos inserciones entre sí, y la lectura
que la justificó —no se puede bloquear una fila que todavía no existe, así que el
punto de encuentro es la fila del perfil— vale igual para una inserción contra un
borrado. Elegir otro mecanismo aquí habría dejado dos formas distintas de
proteger el mismo invariante.

Con el bloqueo, quien llegue segundo ve el resultado del primero y decide bien:
si el borrado gana, la inserción ya no ve ninguna dirección y marca la nueva; si
gana la inserción, el guardia ve una superviviente y la promueve.

**El bloqueo es `for no key update`, no `for update`.** Los dos sirven para
serializar, porque ambos entran en conflicto consigo mismos y entre sí, que es lo
único que esta corrección necesita. La diferencia está en lo que **no** bloquean:
`for update` choca con el `for key share` que toma toda inserción con clave
foránea contra `profiles` —mensajes, reseñas, `profile_roles`, documentos de
verificación, dispositivos—, de modo que eliminar una dirección detendría
inserciones que no tienen nada que ver hasta confirmar. `for no key update` las
deja pasar.

`first_address_is_primary` sigue con `for update` desde el 2026-09-15 y las dos
formas se serializan igual entre sí, así que la corrección no exige tocarla.
Queda anotado que, si alguna vez se la reescribe por otro motivo, el modo que le
corresponde es el mismo.

**Y resuelve un segundo detalle sin tratarlo aparte.** `select id into
v_survivor` no es estricto, de modo que una inserción colada entre el guardia y
el disparador posterior lo habría hecho elegir una fila arbitraria. Es la misma
carrera, así que la cierra el mismo bloqueo.

**El bloqueo reemplaza a la comprobación de existencia del perfil**, que distingue
una cascada desde `profiles` de la eliminación de una dirección suelta. `perform`
deja `found`, así que una sola sentencia bloquea cuando el perfil está y delata la
cascada cuando no. Esa distinción sigue siendo necesaria: sin ella, eliminar una
cuenta con tres direcciones aborta al llegar a la principal y RF-01.7 deja de
funcionar.

**Esta corrección no se puede verificar con el método habitual.** Las pruebas de
disparador del proyecto corren dentro de una transacción que termina en
`rollback`, y una carrera entre dos transacciones no se reproduce dentro de una
sola. Se sostiene por lectura del código y por la revisión, no por experimento, y
conviene decirlo en vez de dejar suponer que se probó como las demás.

**Lo que esto dice del método.** El defecto no lo encontró ninguna prueba ni
ningún experimento: lo encontró leer el código nuevo junto al que ya existía. Una
corrección que reproduce un invariante ya protegido en otro camino tiene que
mirar primero cómo se protegió allí, porque el mecanismo existente suele ser la
respuesta y porque dos mecanismos distintos para el mismo invariante divergen.

---

## 2026-10-04 · Recorrer la pantalla a mano deja de exigirse en toda historia

**Contexto.** El punto 11 de la Definición de Terminado pedía demostrar
manualmente cada historia en un dispositivo real. En la práctica fue el paso que
más veces bloqueó un cierre, y no por el producto: el emulador falló cuatro veces
seguidas el 2026-10-04 —dos SIGSEGV, un cuelgue del hilo principal de QEMU y una
cuarta caída al reintentar con renderizado por software—, y cada caída se llevó la
cuenta de Google que hacía falta para ingresar, porque la instantánea guardada del
AVD es anterior. HU-06 llegó a tener el escenario montado y se cayó en el toque
siguiente.

**Decisión.** El recorrido manual se gradúa en tres niveles, enumerados en
`plan.md`, «Cuándo hace falta un dispositivo»:

- **Dispositivo físico**, solo para lo que un emulador no representa con
  fidelidad: cámara real, GPS en exteriores, entrega de notificaciones push, y la
  validación con usuarios del Sprint 10.
- **Emulador**, solo para historias críticas: las que rompen el flujo central o
  pierden datos si fallan **y** cuya corrección depende de cómo se compone la
  pantalla.
- **Ninguno** para el resto, que queda cubierto por pruebas unitarias,
  experimentos SQL y previsualizaciones.

A cambio, el punto 9 de la Definición de Terminado pasa de pedir que la pantalla
«se vea correcta» a exigir **previsualización en claro, en oscuro y con la fuente
al 200 %**, en toda pantalla y sin excepción.

**Razonamiento.** La pregunta que decide es qué atrapa un recorrido manual que no
atrape otra cosa. La respuesta es estrecha: defectos de **composición** —texto
recortado, filas que desaparecen del árbol de vistas— e integraciones de
plataforma que no se pueden simular. Las reglas de negocio las cubren las pruebas
unitarias; las políticas y los disparadores, los experimentos SQL. Exigir el
recorrido para todo pagaba el costo completo por una franja estrecha de hallazgos.

Las previsualizaciones cubren la mayor parte de esa franja a coste casi nulo, y
hay evidencia de que es la franja correcta: los tres defectos de disposición que
lleva el proyecto —los dos del Sprint 2.5 y el recorte del diálogo de HU-06—
aparecen los tres en esas tres configuraciones.

**Lo que esto acepta a cambio, dicho sin adornos.** Los defectos de disposición se
van a encontrar más tarde o no se van a encontrar. Dos de los tres citados se
hallaron recorriendo a mano, no por previsualización, así que la cobertura no es
equivalente. El riesgo queda aceptado de forma consciente, y lo que lo cerraría de
verdad es la suite de `app/src/androidTest`, declarada desde el Sprint 0 y todavía
vacía. Mientras siga vacía, este cambio sube el riesgo.

**Qué lo haría revisable.** Si aparece un defecto de disposición en una historia
que esta regla eximió de recorrido, la regla está mal calibrada y la historia
correspondiente sube de nivel. Conviene anotarlo en la retrospectiva del sprint en
que ocurra en vez de tratarlo como un defecto más.

---

## 2026-10-05 · HU-07 agrega `OTHER` al enum `document_type` y una columna `caption`

**Contexto.** HU-07 debe pedir los documentos fijos por rol (identidad, selfie,
título, matrícula o carnet de estudiante), y además dar a toda persona la opción
de adjuntar algo más que crea pertinente para su verificación. El esquema
original solo tenía seis valores en `document_type` y ninguna forma de que el
administrador supiera para qué sirve ese adjunto cuando llega.

**Decisión.** Se agrega el valor `OTHER` al enum `document_type` y una columna
`caption text` a `verification_documents`, con un `check` biconditional que
exige `caption` cuando el tipo es `OTHER` y lo prohíbe en los seis tipos fijos.
La restricción `unique (profile_id, document_type)` se conserva, así que cada
persona puede llevar **un** adjunto opcional. La leyenda tiene longitud de 1 a
120 caracteres (restricción de la base más objeto de valor `DocumentCaption` del
dominio).

El enum se amplía por el patrón de renombrar y recrear que usó la migración
`20260912110000` sobre `device_platform`: `alter type ... add value` no se puede
usar en la misma transacción que las restricciones que dependen del valor nuevo,
y la migración se aplica dentro de una.

**Razonamiento.** Agregar `OTHER` sin leyenda convertiría el adjunto en una
foto suelta que el administrador de HU-09 no puede juzgar. Agregarlo como tabla
separada duplicaría el ciclo de revisión por el `review_status` y las políticas
de `storage.objects`, y el adjunto es exactamente la misma pieza —una imagen
privada revisable— que los seis fijos: la tabla ya hecha lo acomoda, el enum
cambia a siete valores, y la columna `caption` solo se activa en el séptimo.

Un solo adjunto por persona se eligió frente a varios porque la deuda del
alcance manda. Si en el futuro resulta estrecho, pasar a un índice único parcial
que excluya `OTHER` es una migración ulterior, no un rediseño.

**Consecuencia.** `.claude/rules/glosario.md` incorpora `OTHER` como valor del
enum y `caption` como columna. El dominio tiene `DocumentCaption` como objeto
de valor y dos variantes nuevas en `VerificationError`: `CaptionRequired` y
`CaptionNotAllowed`, para que la aplicación rechace la combinación errónea
antes de que viaje al servidor. La pantalla muestra el adjunto `OTHER` como una
sección aparte, con un campo de una línea para la leyenda.

---

## 2026-10-05 · HU-07 cierra el hueco de `verification_documents_insert_own`

**Contexto.** La política `verification_documents_insert_own` de HT-04 solo
exigía `profile_id = auth.uid()`. Nada impedía al dueño insertar su propia fila
con `status = 'APPROVED'`, `reviewed_by = su propio id` y `reviewed_at = now()`:
el disparador `guard_document_review` era `before update` y no veía la fila
nueva. Un usuario podía por tanto autoconcederse una verificación aprobada
antes de que un administrador la revisara, lo que vulnera RF-04.4 y vacía la
razón de ser de HU-09.

**Decisión.** La migración de HU-07 reemplaza la política por una que exige
`status = 'PENDING'`, `reviewed_by is null`, `reviewed_at is null` y
`rejection_reason is null` en el `with check` del `insert`. El dueño sigue
pudiendo insertar su fila, pero solo con los valores que una revisión no ha
asignado todavía.

**Razonamiento.** El trigger `guard_document_review` cubría el `update`, no el
`insert`. Agregar un `before insert` paralelo era otra opción, pero la política
dice **quién** puede escribir **qué**, que es exactamente lo que estaba mal, y
no un rodeo. La corrección queda donde el agujero vivía.

**Consecuencia.** El experimento SQL de HU-07 ejercita el discriminador: un
insert con `status = 'APPROVED'` debe fallar; uno con `status = 'PENDING'` y
los demás campos nulos debe pasar. Las dos variantes son necesarias: una
política que solo deniega sin confirmar que acepta el caso correcto no prueba
que discrimina.

---

## 2026-10-05 · El molde `security definer` booleano se difiere a su primer consumidor real

**Contexto.** El criterio del 2026-10-02 dice que a partir de ahora toda
política que cruce a `profile_roles` tiene que llamar a una función
`security definer stable` que devuelva booleano, en lugar de insertar un
`exists (select 1 from public.profile_roles ...)` como subconsulta directa.
La primera versión de la migración de HU-07 incorporaba `public.has_role` y
la invocaba desde la política de insert de `storage.objects` del bucket
`verification-documents`, con la condición `has_role('PATIENT') or
has_role('PROFESSIONAL')`.

**Decisión.** Esa versión se retiró en la revisión de la misma fecha. La
política de insert queda como las demás: `bucket_id = 'verification-documents'
and (storage.foldername(name))[1] = auth.uid()::text`. La función `has_role`
no se incluye en la migración.

**Razonamiento.** Ninguna política de HU-07 necesita cruzar a `profile_roles`
en el motor. El contenedor es por carpeta propia, y la fila es por posesión
de `profile_id`. La restricción adicional «solo pueden subir PATIENT o
PROFESSIONAL» no responde a ningún requisito; una cuenta ADMIN que sube
archivos a su propia carpeta no daña nada, porque su fila sigue necesitando
pasar las políticas de `verification_documents` y HU-09 nunca revisa esos
archivos. Agregar la función y luego inventar una condición para usarla era
abstracción especulativa justo del tipo que `CLAUDE.md` prohíbe. La regla del
2026-10-02 sigue en pie: la primera política que de verdad necesite cruzar a
`profile_roles` crea `has_role` en la misma migración, con el molde que ya
usa `is_admin()`.

**Consecuencia.** La migración `20261005120000_verification_documents_storage.sql`
no crea la función. Las dos políticas antiguas (`patients_insert_own`,
`professionals_insert_own`) tampoco se tocan: funcionan y no están rotas. La
primera historia que lo necesite —probablemente HU-09— es la que agrega
`has_role` y los dos ejemplos de `fix_offer_policy_recursion` y
`fix_public_review_visibility` son su molde directo.

---

## 2026-10-05 · HU-07: ruta de Storage, orden de escritura y compresión en el cliente

**Contexto.** HU-07 es la primera historia que necesita Supabase Storage. El
contenedor es privado (RF-04.3 y `.claude/rules/supabase.md`); un archivo
nunca viaja por URL pública. HU-07 no muestra miniatura ni abre el archivo
para el dueño, de modo que la decisión sobre la vigencia de la URL firmada
se posterga a la primera historia que la consuma (HU-08 u HU-09).

**Decisión.**

- **Ruta del objeto:** `<profile_id>/<document_type>.jpg`. La política de
  `storage.objects` del bucket `verification-documents` enforce la posesión
  por carpeta con `(storage.foldername(name))[1] = auth.uid()::text`. La
  restricción `verification_documents_storage_path_matches_owner` lo repite
  en el motor para la fila, y
  `verification_documents_storage_path_unique` impide que dos filas apunten
  al mismo archivo.
- **Orden al subir:** `VerificationRepository.uploadDocument` escribe
  primero la fila (upsert por `(profile_id, document_type)`) y después el
  objeto (upsert por `name`). El orden inverso dejaba objetos huérfanos: si
  la fila fallaba, las políticas `update_own`/`delete_own` de
  `storage.objects` —que exigen una fila `PENDING` que apunte al archivo—
  bloqueaban cualquier reintento sobre ese tipo. Con fila-primero una red
  intermitente deja la fila en `PENDING` sin archivo; el siguiente intento
  pasa limpio porque los dos upserts son idempotentes.
- **Compresión en el cliente:** JPEG, lado largo 1600 px (reescalado con
  `createScaledBitmap` después de un `inSampleSize` para no quedarse en
  potencias de 2), calidad 80 con escalera adaptativa 80 → 70 → 60 → 50
  hasta caber en 2 MiB; rotación aplicada desde la etiqueta EXIF antes de
  recomprimir. Si al bajar a 50 no cabe, `DocumentImageCompressor` devuelve
  `TooLarge` y la pantalla pide una foto menor. Todo corre en
  `Dispatchers.Default` para que el hilo de UI no se bloquee en una foto de
  12 MP.

**Razonamiento.** Un documento de identidad con 1600 px en el lado largo
conserva cada dígito legible al 100 %, y la escalera de calidad baja la
compresión en vez de la resolución. Rotar antes de reencoder evita el
defecto clásico de una foto de carnet guardada «de lado». Fila-primero es la
inversión que hizo falta tras ver que `storage.objects.update_own` depende
de una fila `PENDING` existente: con objeto-primero, un fallo intermedio
dejaba al usuario sin posibilidad de reintentar.

**Consecuencia.** `DocumentImageCompressor` vive en
`features/verification/presentation/` como colaborador de plataforma
—mismo molde que `GoogleCredentialClient`—, de modo que el modelo de vista
nunca ve un `Uri` ni un `Bitmap`. Se agrega al catálogo
`androidx.exifinterface:exifinterface:1.4.1`, única dependencia nueva de la
historia; el resto del catálogo ya cubría la cámara y la galería a través de
`androidx.activity`.

---

## 2026-10-05 · HU-08: un profesional entra como PENDING, sin excepción

**Contexto.** La política `professionals_insert_own` comprobaba el rol y la
identidad, pero no el estado. El disparador `guard_verification_status` solo
actúa sobre `UPDATE`. Con la lectura de las migraciones, una cuenta con rol
PROFESSIONAL podía insertar su fila ya en `APPROVED`, con tipo y tarifa, y
entrar en búsquedas sin revisión. El hallazgo llegó de una revisión de
esquema, no de una prueba, y se comprobó contra el proyecto remoto dentro de
una transacción con `rollback`: la inserción `APPROVED` pasó, y no quedó
residuo.

**Decisión.** La migración `20261005130000` exige `verification_status =
'PENDING'` en la política de inserción. El caso positivo (`PENDING`) pasa y el
negativo (`APPROVED`) se rechaza con `42501`.

**Razonamiento.** Un disparador que solo mira `UPDATE` deja sin defensa la
creación de la fila, que es justo el primer paso de la persona. INV-07 pide que
solo un administrador convierta a un profesional en `APPROVED`; eso queda
garantizado por la política de inserción y por el disparador de actualización
juntos, no por la aplicación.

**Consecuencia.** HU-09 debe proveer el único camino a `APPROVED`, y ese camino
no puede ser una escritura directa del dueño. Hoy no existe política de
actualización de administrador sobre `professionals`; HU-09 la agrega o usa una
función `security definer` con `set search_path = ''`.

---

## 2026-10-05 · HU-08: un rechazado se reabre con la política y el disparador, sin función

**Contexto.** El criterio 2 pide volver a subir un documento rechazado. Hasta
ahora la fila era inmutable para el dueño: `update_own` exigía `PENDING`, la
restricción `unique (profile_id, document_type)` impedía una fila nueva, y el
disparador `guard_document_review` rechazaba cualquier cambio de `status` que
no hiciera el administrador.

**Decisión.** Se resolvió en la misma migración `20261005130000`, con dos
piezas:

- `update_own` acepta filas `PENDING` o `REJECTED`, y su cláusula `with check`
  exige que la fila resultante sea `PENDING` con `reviewed_by`, `reviewed_at` y
  `rejection_reason` en nulo. El dueño no puede escribir una decisión propia.
- `guard_document_review` deja pasar una única transición de no administrador:
  `REJECTED` a `PENDING`.

El cliente envía en su upsert `status = PENDING` y los campos de revisión en
nulo, de modo que la misma escritura reabre la fila y sube el objeto de
Storage.

**Razonamiento.** Se evaluó una función `security definer` que reabriera la
fila. Descartada: el disparador omite solo a los administradores, así que la
función seguiría chocando con el mismo guardia, y habría que relajar ese
guardia de todos modos. Con el cambio en la política, la excepción queda
acotada a la transición exacta y el dueño sigue sin poder decidir nada.

Las tres denegaciones se verificaron contra el proyecto remoto: reabrir con el
motivo conservado se rechaza por la política (`42501`), aprobarse desde
`REJECTED` se rechaza por el disparador, y reabrir sin borrar el motivo está
cubierto por el mismo `with check`.

**Consecuencia.** Almacenamiento no cambia: sus políticas comprueban que la
fila esté en `PENDING`, y tras la reapertura lo está. La unicidad sobre
`(profile_id, document_type)` se conserva, y el upsert la usa como antes.

---

## 2026-10-05 · HU-08: el distintivo aparece en el perfil propio, nunca en la vista de contraparte

**Contexto.** RF-04.6 pide el distintivo visible para la contraparte. La vista
de contraparte no existe todavía: llega con la búsqueda (HU-11). La autorización
del autor para esta historia fue solo el perfil propio.

**Decisión.** `ProfessionalDetails` expone `isVerified`, derivado de
`professionals.verification_status = 'APPROVED'`. El encabezado del perfil lo
muestra solo cuando la persona actúa como profesional. El distintivo no pasa
por la vista pública ni por ningún campo nuevo de base de datos.

**Razonamiento.** El dato ya existe en la fila del profesional y el dueño puede
leerlo con `professionals_select_own`. Una vista nueva o una columna en
`professional_directory` no aportaban nada para el perfil propio y habrían
abierto una superficie que HU-11 debe revisar de cualquier modo.

**Deuda registrada, no corregida.** `professionals_select_counterpart` expone la
fila completa de `professionals` a quien tenga un servicio compartido, incluido
el estado `PENDING` o `REJECTED`. Eso contradice la intención de RF-04.6 para
la vista de contraparte. Se corrige cuando HU-11 defina qué ve la contraparte;
no se toca antes porque ninguna pantalla lo muestra hoy.

---

## 2026-10-05 · HU-08: verificación en dispositivo fuera de alcance

**Contexto.** HU-08 no es crítica ni de criticidad alta según la tabla de
«Cuándo hace falta un dispositivo» en `plan.md`.

**Decisión.** La historia se cierra con pruebas unitarias, con los experimentos
SQL de política sobre el proyecto remoto y con las previsualizaciones en claro,
oscuro y al 200 %, como exige la Definición de Terminado.

**Razonamiento.** La conducta nueva vive en las políticas, que se verificaron
en la base, y en la capa de datos, que se prueba en JVM. Ninguna depende de
cómo se compone la pantalla.

---

## 2026-10-06 · HU-09: el panel de revisión vive en la aplicación, no en una web

**Contexto.** La tarea técnica de HU-09 en `plan.md` decía «panel administrativo
web mínimo», y `CLAUDE.md` declara que el producto es exclusivamente Android. Las
dos frases no pueden ser verdad a la vez.

**Decisión.** El administrador revisa desde pantallas de Compose dentro de la
aplicación, en `features/verification`. No hay panel web. La entrada es un botón
de «Mi cuenta» visible solo para quien tiene el rol `ADMIN`.

**Razonamiento.** Las pantallas reutilizan el tema, las cadenas, Koin y la
navegación que ya existen, y no suman stack, alojamiento ni costo (RNF-10). Una
web habría contradicho el alcance declarado y habría exigido su propio manejo de
la clave anónima y su propia forma de probarse. Tampoco se creó un
`features/admin`: habría tenido que importar la capa `data` de `verification`,
que `ArchitectureRulesTest` prohíbe, o duplicar lo que esa capa sabe del bucket y
de la tabla.

**Consecuencia.** La tarea técnica de `plan.md` se corrigió. Un administrador no
tiene perfil, direcciones ni documentos propios, de modo que «Mi cuenta» le
muestra solo la cola de revisión y cerrar sesión.

---

## 2026-10-06 · HU-09: una sola puerta hacia APPROVED, y la custodia el motor

**Contexto.** La decisión del 2026-10-05 dejó anotado que HU-09 debía proveer el
único camino a `verification_status = 'APPROVED'`, y que ese camino no podía ser
una escritura directa. `professionals` no tiene política de actualización para el
administrador.

**Decisión.** La función `approve_professional_verification(uuid)`, `security
definer` con `search_path` fijo, es la única puerta. Comprueba que quien llama
sea administrador, que la persona tenga el rol profesional y un perfil completo,
y que **todo** documento requerido esté aprobado. No se agregó la política
`professionals_update_admin` y no se le agregará. Otra función,
`required_document_types(uuid)`, calcula qué documentos debe tener aprobados una
persona, y no se concede a `authenticated`.

**Razonamiento.** Con una política de actualización, el administrador podría
aprobar a un profesional con cero documentos y INV-07 quedaría sujeto a una
comprobación del cliente. La función fija la regla de completitud donde no se
puede saltar. `required_document_types` queda sin permiso de ejecución porque
revelaría, para cualquier identificador, si esa persona es profesional y de qué
tipo.

**El conjunto requerido existe dos veces, a propósito.** Vive en
`VerificationChecklist` (Kotlin), que **predice** y decide si se ofrece el botón,
y en `required_document_types` (SQL), que **decide**. Si divergen, el motor nunca
aprueba a alguien de más: rechaza con un error tipado. Lo que sostiene la
paridad es `RequiredDocumentsParityTest`, que lee la migración desde disco y
falla si un lado cambia sin el otro. Se escribió con arreglos literales para que
esa prueba pueda leerlos.

**Descartado.** Promoción automática al aprobarse el último documento: obligaba a
relajar `guard_verification_status` para escrituras anidadas y quitaba al
administrador el acto explícito que pide el criterio («cuando confirmo»). Pasar
la lista requerida como parámetro: el cliente mandaría un arreglo vacío y la
comprobación quedaría vacía. Una tabla `required_documents`: tabla, política y
una consulta más para siete valores de un enumerado.

**La revisión de código ajustó la función** en `20261006130000`. Toma
`for update` sobre la fila de `professionals` **antes** de leer el tipo y los
documentos: sin el bloqueo, un administrador podía rechazar el título después de
que otro hiciera la comprobación y antes de que escribiera, y la escritura dejaba
`APPROVED` sobre un documento ya rechazado. Con el bloqueo, el disparador de
degradación espera, y al reanudarse vuelve a evaluar el estado y degrada. Es un
argumento sobre el orden de los bloqueos: **no se ejercitó** con dos conexiones,
porque un experimento SQL de una sola conexión no puede intercalarlas. Devuelve
`void`, porque el `APPROVED` constante que devolvía nadie lo leía, y se retiró la
comprobación del rol, que la existencia de la fila de `professionals` ya implica
(`professionals_insert_own` exige el rol). `required_document_types` pasó a
`security invoker`, pues solo la llaman funciones que ya corren como propietario.

**Consecuencia.** Quedó verificado contra el remoto que la función rechaza a quien
no es administrador, incluido el propio profesional, y que rechaza mientras falte
un documento requerido y acepta cuando se aprueba el último.

---

## 2026-10-06 · HU-09: el motor firma el veredicto y degrada al profesional

**Contexto.** El administrador ya podía escribir veredictos: `verification_documents`
tenía las políticas `select_admin` y `update_admin`, y el guardia de revisión
excluye al administrador. Pero la política `update_admin` solo pedía `is_admin()`,
así que el cliente decidía quién firmaba y cuándo, y aprobar un documento antes
rechazado violaba `rejection_reason_matches_status` si olvidaba limpiar el motivo.

**Decisión.** Tres piezas en la migración `20261006120000`:

- Un disparador `before update`, solo cuando escribe un administrador, sella
  `reviewed_by` y `reviewed_at` y limpia el motivo al aprobar. El cliente envía
  únicamente `status` y, al rechazar, `rejection_reason`. **La primera versión
  disparaba solo ante un cambio de `status`**, de modo que un administrador aún
  podía reescribir `reviewed_by` y `reviewed_at` sobre una fila cuyo estado no
  cambiaba, y el comentario afirmaba lo contrario. La migración `20261006130000`
  lo amplía: sin veredicto nuevo, esos dos campos conservan su valor.
- Un disparador `after update of status` baja a `PENDING` al profesional que
  estaba `APPROVED` cuando un documento **requerido** deja de estarlo. El adjunto
  opcional `OTHER` no baja a nadie.
- Una restricción de 1 a 300 caracteres sobre `rejection_reason`, espejo del
  objeto de valor `RejectionReason`. Hasta ahora una cadena vacía pasaba.

**Razonamiento.** Sin el segundo disparador, rechazar un título después de la
promoción deja a la persona en las búsquedas, que es exactamente lo que INV-07
prohíbe, y el agujero es alcanzable desde la pantalla que esta historia agrega.
Sellar en el motor evita además un `reviewed_at` con el reloj del teléfono.

**Consecuencia.** La política `update_admin` no se endureció: permite escribir
cualquier columna, y lo que acota el daño real son `storage_path_matches_owner` y
`storage_path_unique` de HU-07. No hay requisito que pida más, así que se deja
anotado como limitación aceptada. Al reabrir un documento, el dueño sobrescribe la
fila, de modo que el historial de veredictos anteriores no se conserva (FA-13).

---

## 2026-10-06 · HU-09: el rol ADMIN es exclusivo, y por eso no hay cláusula contra la autorrevisión

**Contexto.** Al revisar el esquema apareció un hueco: una cuenta con `ADMIN` y
`PROFESSIONAL` podía aprobar sus propios documentos y promoverse. La primera
propuesta fue cerrarlo con `profile_id <> auth.uid()` en la política, en la
función y en las vistas.

**Decisión.** El autor decidió que el rol de administrador sea exclusivo: quien lo
tiene no tiene ningún otro rol. El disparador `guard_admin_role_exclusivity`, antes
de insertar en `profile_roles`, rechaza con `admin_role_is_exclusive` tanto agregar
otro rol a un administrador como agregar `ADMIN` a quien ya tiene otro. No es
retroactivo.

**Razonamiento.** Con la exclusividad, un administrador no tiene documentos que
revisar y la autorrevisión es imposible por construcción. Agregar además la
cláusula contra la autorrevisión sería defensa para un caso que no puede ocurrir,
que es lo que `CLAUDE.md` prohíbe, y duplicaría la regla en tres sitios.
`ProfileRoles.addable` queda vacío para un administrador, de modo que la pantalla
no le ofrece «activar paciente» una acción que la base rechazaría.

**Consecuencia.** La cuenta administradora de pruebas se preparó fuera de la
aplicación, con la clave de servicio, en una sola transacción con guardas que
abortan si el estado no es el esperado.

**Hueco encontrado en la revisión de código y cerrado el mismo día.**
`profile_roles_insert_admin` permitía a un administrador insertar roles a otras
personas, incluido `ADMIN` a una cuenta recién creada sin ningún rol, donde la
exclusividad no lo impide. Una cuenta de administrador robada fabricaba así otro
administrador persistente. Ningún código del cliente usaba la política, de modo
que la migración `20261006130000` la elimina y conceder `ADMIN` vuelve a ser una
operación manual con la clave de servicio, como dice RF-01.5, hasta que HT-17 dé
ese poder únicamente al super administrador.

---

## 2026-10-06 · HU-09: dos vistas con `security_invoker` en lugar de un embed

**Contexto.** La cola y el encabezado del revisado juntan `verification_documents`,
`profiles`, `profile_roles` y `professionals`. Un embed de PostgREST habría
evitado crear vistas.

**Decisión.** `document_review_queue` y `document_review_profiles`, ambas con
`security_invoker = true`.

**Razonamiento.** `profiles` es ambiguo desde `verification_documents`: hay dos
claves foráneas hacia ella, `profile_id` y `reviewed_by`, la misma trampa que HU-03
ya pagó con `my_roles`. Con `security_invoker`, quien decide qué filas salen son
las políticas de administrador que ya existen, de modo que INV-13 sigue
resolviéndose en las políticas y no en la vista. Con `security_invoker = false` las
vistas habrían expuesto los documentos de todo el mundo.

**La revisión de código quitó dos columnas que ningún código leía**
(`storage_path` de la cola y `photo_url` del revisado): una vista no expone más de
lo que consume. Se recrearon en `20261006130000`.

**Consecuencia.** Para quien no es administrador devuelven únicamente filas
propias. Verificado contra el remoto: el administrador ve los cinco documentos
pendientes de otra persona, un tercero ve cero, y el dueño ve los suyos.

---

## 2026-10-06 · HU-09: la URL firmada del documento vale cinco minutos

**Contexto.** HU-07 eliminó `GetSignedDocumentUrlUseCase` anotando que reaparecería
cuando una historia posterior la pidiera, y dejó sin decidir la vigencia.

**Decisión.** Cinco minutos. Se pide al abrir el detalle y de nuevo con cada
reintento de la imagen; nunca se guarda en estado persistente.

**Razonamiento.** Alcanza para mirar un documento y es demasiado corta para que un
enlace copiado sirva a quien lo reciba. `compose.md` exige URL firmada para toda
imagen del almacenamiento privado, y `supabase.md` prohíbe la pública.

**Consecuencia.** Si la imagen no carga, la pantalla ofrece reintentar, que pide
una URL nueva. La política `verification_documents_storage_select_admin` ya
existía; se verificó que el administrador lee los objetos reales del bucket y que
un tercero no lee ninguno.

---

## 2026-10-06 · HU-09: cambiar el tipo profesional retira la verificación

**Contexto.** La revisión de código encontró, por dos caminos independientes, que un
profesional ya `APPROVED` podía cambiar su `professional_type` desde su propia
pantalla de perfil y conservar el estado. `required_document_types` depende del
tipo, pero la degradación automática solo reaccionaba a un cambio de `status` de un
documento. Un estudiante aprobado con su carnet pasaba a médico sin matrícula, o una
enfermera aprobada con la matrícula de su profesión pasaba a médico con ella, y
seguía en `professional_directory` y en la búsqueda por cercanía. Se **reprodujo**
contra el remoto antes de corregir: tras el cambio el estado seguía `APPROVED` y el
directorio devolvía 1 fila.

**Decisión.** `guard_verification_status` degrada a `PENDING` cuando el tipo cambia
estando `APPROVED`. Se descartó rechazar el cambio de tipo: el profesional que se
equivocó de tipo debe poder corregirlo, y que vuelva a revisión es la consecuencia
natural.

**Razonamiento.** La degradación vive en el mismo guardia que ya custodia
`verification_status`, no en un disparador aparte: los disparadores corren por orden
alfabético y uno anterior al guardia sería rechazado por él.

**Consecuencia.** Tras la corrección el mismo experimento devuelve `PENDING` y 0 filas
en el directorio. Su control: editar el perfil sin cambiar el tipo conserva
`APPROVED`. El profesional sigue sin poder escribir su propio `APPROVED`.

---

## 2026-10-06 · HU-09: tras cada escritura el expediente se relee

**Contexto.** El estado del profesional lo deciden disparadores de la base: la
promoción lo sube y el rechazo de un documento requerido lo baja.

**Decisión.** Tras cada veredicto o promoción, la pantalla relee el expediente en vez
de corregir su estado local. Una escritura que tuvo éxito cierra los diálogos aunque
la relectura falle; el error se muestra fuera de ellos.

**Razonamiento.** Una segunda copia de esa regla en la pantalla es como las dos
terminarían divergiendo. Cerrar el diálogo aunque falle la relectura evita que el
administrador crea que su rechazo no se guardó y lo repita: el segundo intento no
cambia el estado, así que el sello conserva la marca del primero.

**Consecuencia.** El estado se toma después de la suspensión de la relectura, no antes:
una URL firmada que llegó mientras tanto se perdería al copiar un estado anterior.

---

## 2026-10-06 · HU-09: la cola pagina por desplazamiento, y una fila ilegible falla la página

**Contexto.** RNF-08 exige toda lista paginada. La cola se ordena por `created_at` y
`id`, y se pide de 20 en 20.

**Decisión.**

- Una fila con un tipo de documento o una fecha que esta versión no entiende hace
  fallar la página; no se descarta. Descartarla haría que una página llena parezca
  corta, y una página corta es la única señal de que la cola terminó.
- Al agregar una página se eliminan las filas ya listadas. Un documento reabierto
  conserva su fecha de creación y retrocede en la cola, así que el desplazamiento
  puede devolver una fila que ya está, y dos filas con la misma clave bloquean un
  `LazyColumn`.
- Un `refresh` cancela la página siguiente que esté en camino. Al volver del detalle
  se dispara un `refresh` y casi a la vez el pie pide la página siguiente; si esa
  respuesta llegaba después, se pegaba sobre la primera página nueva y las filas
  intermedias desaparecían de la lista.

**Razonamiento.** La paginación por cursor sobre `(created_at, id)` evitaría el
desplazamiento, pero con un solo administrador y una cola corta no justifica la
consulta más compleja. Queda como trabajo futuro si la cola crece.

**Consecuencia.** La prueba de la carrera se comprobó por mutación: sin la
cancelación falla, y con ella pasa.

---

## 2026-10-06 · HU-09: las imágenes de los documentos no se guardan en el disco del teléfono

**Contexto.** Coil guarda en disco por omisión lo que descarga. La URL firmada vale
cinco minutos, pero esa vigencia protege el enlace, no la copia local: las fotos de
carnet, rostro y título de todos los revisados se acumularían en el caché de la
aplicación y sobrevivirían a la URL.

**Decisión.** La imagen del documento se pide con `diskCachePolicy` desactivado. Queda
el caché de memoria, que no sobrevive al proceso.

**Razonamiento.** El modelo de amenaza incluye el teléfono del administrador perdido o
robado, y son documentos de identidad. Costo: cada apertura vuelve a descargar.

**Consecuencia.** Es la primera imagen del proyecto que viene de un bucket privado, y
queda como la regla para cualquier otra: una imagen sensible no se cachea en disco.

---

## 2026-10-06 · HT-17 planificada: super administrador por invitación, con la identidad fuera del repositorio

**Contexto.** El autor quiere un `SUPER_ADMIN` sembrado, único con potestad de
promover administradores, y que ni un administrador ni un super administrador
tengan otro rol. RF-01.5 dice hoy que el rol «se otorga de forma manual».

**Decisión.** Es una historia técnica propia, **posterior a HU-09**, con requisitos
nuevos RF-01.9 y RF-01.10. HU-09 sigue con la concesión manual, que es lo que
RF-01.5 pide hoy. El flujo acordado es una **invitación por correo**: el super
administrador invita una dirección y, al primer ingreso, `handle_new_user` (que ya
es `security definer` y ya tiene el correo) consume la invitación e inserta el rol,
de modo que la cuenta nunca pasa por la pantalla de elección de rol.

**Razonamiento.** Promover una cuenta ya existente choca con dos reglas que ya
rigen: RF-01.4 empuja a toda cuenta nueva a elegir paciente o profesional antes de
cualquier otra cosa, y `profile_roles` es de solo agregar (FA-09). Quien ingrese y
toque «paciente» queda inelegible para siempre sin la clave de servicio, y un
protocolo del tipo «ingresa pero no toques nada» falla con el tiempo. `SUPER_ADMIN`
se agrega como cuarto valor de `user_role` renombrando y recreando el tipo, como ya
se hizo con `document_type`. No hereda nada del administrador: no lee documentos.

**La identidad no se versiona.** Qué cuenta es super administradora se instala una
sola vez con la clave de servicio, tecleando el valor en la terminal. El esquema
viaja en la migración y la identidad no: es la línea que ya traza
`20260911120700_seed_data.sql` («reference data, not test data»). Se descartó
leer el correo con `current_setting`, porque `supabase db reset` produciría un
proyecto sin super administrador sin que nada falle.

**Consecuencia.** HT-17 retira `profile_roles_insert_admin`. No hay revocación:
conceder `ADMIN` es irreversible sin la clave de servicio, y hay que decirlo antes.

---

## 2026-10-06 · HU-09: sin dispositivo, y lo que queda sin comprobar

**Contexto.** HU-09 no figura en «Cuándo hace falta un dispositivo» ni cumple las
dos condiciones de criticidad.

**Decisión.** Se cierra con pruebas, con experimentos SQL contra el remoto y con las
previsualizaciones en claro, oscuro y al 200 %.

**Qué no se comprobó, dicho sin rodeos.** Que la imagen de un documento se dibuje
de verdad en pantalla a partir de la URL firmada es la primera imagen del proyecto
que viene de un bucket privado. Lo cubren la política de Storage verificada en el
remoto y los estados de la pantalla, pero no el dibujo real con Coil. Tampoco se
corrió `supabase db reset`: no hay entorno local con Docker (HT-04 aplazado) y
ejecutarlo contra el remoto borraría los datos de prueba.

---

## 2026-10-08 · Los sprints cierran por fecha de corte de 7 días corridos, desde el Sprint 4

**Contexto.** Cuatro retrospectivas seguidas (Sprints 1, 2, 2.5 y 3) terminaron con la
misma frase: el sprint cerró porque se agotó el alcance y no el plazo, así que los
puntos entregados miden lo planificado y no la capacidad. En cada una se propuso cerrar
la siguiente por fecha de corte, y en ninguna se escribió la fecha. El Sprint 3 entregó
21 de sus 24 puntos en dos días de trabajo efectivo, tras 21 en cuatro, 21 en dos y 23 en cuatro:
una serie que no permite proyectar nada.

**Decisión.** Desde el Sprint 4, cada sprint tiene una fecha de corte de **7 días
corridos desde su primer día**, contados ese día inclusive. Al llegar la fecha el sprint
se cierra: lo que no esté terminado según la Definición de Terminado se traslada y lo
terminado se cuenta. La fecha se escribe en `plan.md` el primer día del sprint.

**Razonamiento.** Con alcance fijo y plazo variable, el tiempo se adapta al trabajo y el
número que sale mide el plan. Con plazo fijo y alcance variable, el número que sale es
la cantidad de trabajo terminado por unidad de tiempo, que es la velocidad. El plazo se
fija en siete días porque es corto para obligar a que el alcance ceda y largo para que
una historia de 13 puntos, como HU-11, quepa entera. Lo decidió el autor.

**Consecuencia.** La retrospectiva del Sprint 4 es la primera que puede decir algo sobre
capacidad. Una historia que no cierre a tiempo se traslada tal cual, sin recortar su
Definición de Terminado para que quepa: recortarla es el atajo que esta regla existe
para impedir.

---

## 2026-10-08 · Las pruebas de interfaz corren en la JVM, y lo que no alcanzan a ver

**Contexto.** `app/src/androidTest` estaba vacío desde el Sprint 0 con sus dependencias
declaradas, y el proyecto acumulaba cinco defectos de disposición —dos en el Sprint 2.5,
el diálogo de HU-06, el chip de HU-07— que una prueba de interfaz al 200 % de fuente
habría atrapado. La retrospectiva del Sprint 3 dejó la elección abierta: escribir la
primera prueba, o aceptar por escrito seguir sin ella.

**Decisión.** Se escriben, y **no en `androidTest` sino en `app/src/test`**, con
Robolectric 4.17 y `graphicsMode=NATIVE`. Siete pruebas sobre cuatro pantallas, que al
200 % de fuente y en un teléfono de 320 dp afirman que cada control se alcanza, se
muestra y no se sale de los bordes.

**Razonamiento.** La integración continua corre `staticAnalysis`, `test` y
`assembleDebug`, todas en la JVM, y no levanta ningún emulador. Una prueba en
`androidTest` no se ejecutaría nunca de forma automática, y el emulador es justo el
paso que el 2026-10-04 se dejó de exigir por haber bloqueado cierres sin aportar
hallazgos proporcionales. Una prueba que no corre no es un control. En `app/src/test`
corre en cada `./gradlew test`, en segundos, y en la CI. 320 dp es el ancho más angosto
que Android todavía envía y el único en el que el defecto de HU-07 se reproduce.

**`graphicsMode=NATIVE` no es un detalle.** Con el modo por omisión, Robolectric no
mide texto: el chip de estado medía 3 dp de ancho y cualquier aserción de disposición
era ruido. Se descubrió al ver esa cifra en el mensaje de fallo. Con gráficos nativos
las medidas son reales.

**Qué atrapan, comprobado por mutación el 2026-10-08.** Poner los dos botones de
veredicto en un `Row` en vez de un `FlowRow` deja «Rechazar documento» fuera de la
pantalla y la prueba falla. Quitar el desplazamiento vertical del detalle vuelve
inalcanzable el pie y fallan dos.

**Qué NO atrapan, y es la parte que importa.** El texto recortado **dentro** de su
propio contenedor. Compose mide ese `Text` al ancho que el contenedor le da, de modo
que ni los límites recortados ni los sin recortar ni la semántica delatan el recorte:
se comprobó con un `Text` de veinte caracteres forzado a 60 dp, y las dos medidas
devolvieron 60 dp. Esa es exactamente la forma de dos de los cinco defectos históricos
—el rótulo del control segmentado y el chip—, así que **la revisión de las
previsualizaciones sigue siendo obligatoria y no queda reemplazada**. Dos pruebas que
escribí para cubrir esa forma pasaban con y sin el defecto, y se descartaron en vez de
dejarlas: una prueba que no puede fallar es la que `testing.md` manda no escribir.

**Descartado.** Pruebas de captura de pantalla con Roborazzi, que sí verían el recorte
porque comparan píxeles: exigen imágenes de referencia versionadas que alguien tiene que
aprobar a ojo y regenerar en cada cambio intencional de interfaz, o sea el mismo trabajo
manual de mirar la previsualización más binarios en el repositorio. Queda nombrada como
la única vía automática que cerraría ese hueco, si el autor decide pagar ese costo.
El complemento de capturas del Android Gradle Plugin queda fuera por ser experimental.

**Consecuencia.** La función de contenido de cada pantalla pasa de `private` a
`internal`, que es lo que `compose.md` ya suponía al decir que es «la que se previsualiza
y se prueba». `androidTest` sigue vacío a propósito y `connectedAndroidTest` no ejecuta
nada; la tabla de `testing.md` y el `README.md` lo dicen. Toda pantalla nueva lleva su
prueba al 200 %.

---

## 2026-10-08 · El entorno local de Supabase existe, y cierra lo que HT-04 aplazó

**Contexto.** `CLAUDE.md` exige que `supabase db reset` reconstruya la base completa sin
errores al cerrar cada sprint que toque el esquema. Nunca se había corrido: HT-04 aplazó
el entorno local y la alternativa, correrlo contra el remoto, habría borrado los datos de
prueba que sostienen la evidencia de HU-07. El Sprint 3 cerró con veintiséis migraciones
que nadie había aplicado desde cero.

**Decisión.** Se levanta el entorno local con Docker. En `supabase/config.toml` se
desactiva `[analytics]`, porque los contenedores de analítica y de `vector` nunca
alcanzaban un estado sano en esta máquina y hacían fallar `supabase start`, mientras que
el esquema, las políticas y los disparadores —lo único que un reset existe para
reconstruir— no los necesitan.

**Resultado, 2026-10-08.** `supabase db reset` recrea la base y aplica las **26
migraciones** sin un solo error. El catálogo del esquema reconstruido desde cero y el del
proyecto remoto coinciden exactamente: 16 tablas, 0 sin seguridad a nivel de fila, 67
políticas, 12 funciones `security definer` con `search_path` fijo, 0 políticas de
administrador sobre `messages`, 12 tipos de servicio. Y `supabase db diff --linked
--schema public` responde **«No schema changes found»**: el remoto no tiene deriva
respecto de lo que producen las migraciones.

**Razonamiento.** La reproducibilidad es un atributo de calidad exigible en la defensa, y
hasta hoy era una afirmación sin respaldo. El diff estructural es más fuerte que el
recuento: cubre tipos de columna y restricciones, no solo las garantías que se cuentan.

**Consecuencia.** `db reset` sin `--linked` actúa solo sobre lo local, y
`db reset --linked` no se corre nunca: borraría el proyecto remoto. El entorno queda
documentado en `README.md`, que ahora pide Docker como requisito opcional, y la
verificación entra en la tabla de `testing.md`. Los sprints 4 a 9 pueden ejercitar sus
políticas en local antes de tocar el remoto.

---

## 2026-10-08 · La cola de revisión lista personas, no documentos

**Contexto.** HU-09 entregó la cola con una tarjeta por documento. Un profesional
requiere cinco, de modo que una sola persona ocupaba cinco tarjetas y el administrador
recorría una lista cuya longitud no decía cuánta gente esperaba. Con dos personas en
el remoto la cola ya tenía nueve tarjetas.

**Decisión.** Una tarjeta por persona, con nombre, correo y cantidad de documentos
pendientes, y nada más. La agrupación la hace el motor, en la vista nueva
`document_review_subject_queue`; la vista `document_review_queue`, de una fila por
documento, se elimina en la misma migración porque ya nadie la consume. La cola admite
búsqueda por nombre o correo, filtro por rol y elección del orden por antigüedad.

**Razonamiento.** Agrupar en el cliente no servía: la paginación parte el conjunto, los
documentos de una persona pueden caer a caballo de dos páginas y el contador de la
primera tarjeta mentiría hasta que la lista llegara al final. El motor cuenta sobre el
conjunto entero y la página pasa a ser una página de personas.

Tres detalles de la vista tienen razón propia:

- **`search_text`, una columna concatenada de nombre y correo**, en vez de buscar en dos
  columnas con `or`. Dentro de una expresión lógica el cliente entrecomilla todo valor
  que lleve punto, coma, dos puntos o paréntesis, y un término de búsqueda por correo
  siempre lleva punto. Con una sola columna el filtro es un `ilike` suelto, que no pasa
  por ese entrecomillado. El comodín es `*`, el que entiende PostgREST; un `%` llegaría
  al motor como literal.
- **`held_roles` se calcula con una subconsulta correlacionada**, no con un `join` a
  `profile_roles`: el `join` multiplicaría las filas de documentos por los roles de la
  persona y el `count(*)` quedaría inflado. La columna no se muestra en la tarjeta; es
  lo que el filtro por rol compara.
- **`security_invoker = true`**, como en las otras dos vistas de revisión. Es lo que
  sostiene INV-13 aquí: se comprobó en local que el profesional y la paciente ven
  únicamente su propia fila y que solo el administrador ve las dos.

**Consecuencia.** La ruta del detalle deja de llevar el tipo de documento: la tarjeta
nombra una persona, así que la pantalla elige qué abrir y abre el primer documento que
nadie respondió todavía (`DocumentReviewDossier.firstTypeToShow`). El orden de la cola
dejó de ser fijo, de modo que el subtítulo ya no promete «del más antiguo al más
reciente». `onClearFilters` no toca el orden: el orden no esconde a nadie, así que no es
un filtro.

---

## 2026-10-08 · El veredicto del administrador se escribe en una sola sentencia

**Contexto.** La pantalla de detalle ahora permite marcar varios documentos y aprobarlos
o rechazarlos juntos. Un bucle de escrituras de a una puede detenerse a la mitad y dejar
media revisión aplicada, que es exactamente lo que INV-05 prohíbe para `services` y
`payments` y lo que el criterio de atomicidad de `testing.md` existe para atrapar.

**Decisión.** Toda la selección viaja en un solo `update` con `document_type in (...)`
sobre el perfil revisado. PostgreSQL lo hace atómico sin que el cliente intervenga, los
disparadores `verification_documents_stamp_review` y
`sync_professional_verification` son por fila y sellan cada una, y el repositorio exige
que la cantidad de filas devueltas iguale la cantidad pedida: una denegación de política
actualiza cero filas sin levantar excepción, y una cuenta corta significa que el
veredicto solo alcanzó a parte de lo pedido.

**Razonamiento.** No hace falta una función de servidor: la regla de `supabase.md` dice
que si una consulta del cliente respeta las políticas, se resuelve así. Esta las respeta,
porque la política de administrador es la misma para una fila que para cinco. Se
comprobó en local que un solo `update` de tres documentos los deja sellados con el uuid
del administrador, y que un profesional no puede escribir el veredicto sobre su propio
expediente ni en una sentencia de varias filas.

**Consecuencia.** Solo se puede marcar un documento que exista. Un casillero vacío de la
lista de requeridos no tiene fila que actualizar, así que enviarlo haría que el motor
escribiera menos documentos de los pedidos y el repositorio reportaría una denegación
sobre un veredicto correcto. De ahí `DocumentReviewDossier.selectableTypes`. Los botones
de veredicto por documento, debajo del visor, desaparecen: queda una sola manera de
emitir un veredicto, y las marcas se limpian tras una escritura exitosa para que el
siguiente toque no decida sobre papeles ya resueltos. Tras un fallo se conservan, porque
nada se decidió y volver a marcarlo todo sería trabajo perdido.

---

## 2026-10-08 · Un solo motivo de rechazo para toda la selección

**Contexto.** El motivo de rechazo es obligatorio y el usuario rechazado lo lee en su
aplicación (RF-07). Al rechazar varios documentos a la vez hay que decidir si se pide uno
por documento o uno compartido.

**Decisión.** Un solo diálogo pide el motivo y el mismo texto se escribe en todos los
documentos marcados.

**Razonamiento.** Un motivo por documento obliga a tantos diálogos como documentos y
rompe lo que la entrada anterior acaba de conseguir: serían varias sentencias, y si la
tercera falla las dos primeras ya están escritas. El caso real tampoco lo pide: los
documentos de una misma tanda se rechazan casi siempre por lo mismo, una foto ilegible o
un archivo que no corresponde. Quien quiera precisar un motivo distinto marca un solo
documento y lo rechaza solo.

**Consecuencia.** El texto de apoyo del diálogo es un plural con cantidad, para que diga
«en el documento rechazado» o «el mismo motivo en los 3 documentos rechazados» según lo
marcado, y no una frase que miente en uno de los dos casos.

---

## 2026-10-08 · Dos piezas de interfaz que la revisión dejó

**Contexto.** Las dos pantallas de revisión necesitaban un botón de volver, que ninguna
pantalla del proyecto tenía: hasta hoy la vuelta era el gesto del sistema, o un botón
«Cancelar» que solo aparecía en los estados de error y vacío.

**Decisión.** Un componente compartido `ScreenHeader`, con la flecha de volver, el
título y un subtítulo opcional. La flecha es `Icons.AutoMirrored.Filled.ArrowBack`,
porque en una configuración regional de derecha a izquierda tiene que apuntar al otro
lado y la `Filled.ArrowBack` llana no gira.

Para los criterios de la cola, **`FilterChip` dentro de un `FlowRow`, no
`SegmentedControl`**. A 320 dp y al 200 % de fuente tres rótulos compartiendo una fila
tienen que envolverse, y el control segmentado los recorta: ese recorte fue el primero de
los cinco defectos de disposición del proyecto. Se comprobó por mutación: cambiar el
`FlowRow` del grupo de chips por un `Row` deja «Más recientes primero» fuera de la
pantalla y la prueba de interfaz falla.

**Razonamiento.** La alternativa era un `TopAppBar` de Material 3 en estas dos pantallas
y en ninguna otra, lo que habría dejado dos encabezados distintos en la misma
aplicación. `ScreenHeader` se compone dentro del `LazyColumn` o de la columna que ya
existe, así que no cambia el comportamiento de desplazamiento de nada.

**Consecuencia.** Una nota de mecánica para las pruebas de interfaz: **un `LazyColumn` no
compone nada por debajo del pliegue**, de modo que una tarjeta que el encabezado y los
criterios empujaron fuera de la vista no está en el árbol semántico y
`assertFitsTheScreen` no puede desplazarse hasta ella por su texto. La prueba mueve la
lista al índice de la tarjeta primero, con `performScrollToIndex`. No es un defecto de la
pantalla, y confundirlo con uno cuesta una tarde.

---

## 2026-10-09 · El documento se abre a pantalla completa, con zoom propio

**Contexto.** La previsualización del detalle es un recuadro 4:3 del ancho de la
pantalla. Los documentos se guardan comprimidos a 1600 px de lado largo, de modo que en
ese recuadro un número de matrícula o la letra chica de un título **no se leen**. El
criterio de aceptación «veo la imagen y los datos del usuario» se cumplía de forma
aparente: la imagen estaba, pero no servía para decidir, que es para lo que el
administrador la abre.

**Decisión.** Al pulsar la previsualización se abre un `Dialog` a pantalla completa con
la imagen sobre el fondo oscuro, con pinza para acercar, arrastre para recorrer, doble
toque que alterna entre ajustada y 2,5x, y un botón de cerrar. **Sin biblioteca nueva:**
los gestos son `detectTransformGestures` y `detectTapGestures` de Compose, y la
transformación se aplica con `graphicsLayer`.

**Razonamiento.** La disciplina de alcance pregunta qué requisito exige una biblioteca
de zoom, y la respuesta es ninguno: la aritmética que hace falta son seis líneas, y una
dependencia más es una versión más que vigilar hasta la defensa.

Tres detalles tienen razón propia:

- **El recorte del desplazamiento es la regla que importa.** A escala s el contenido mide
  el contenedor por s, así que el centro puede viajar la mitad de ese excedente en cada
  dirección. Sin ese límite un arrastre rápido empuja el documento fuera de la pantalla y
  **nada lo trae de vuelta** salvo cerrar el visor. A la escala ajustada el excedente es
  cero y la imagen vuelve al centro por construcción, no por un recorte.
- **El desplazamiento crece con el zoom** (`offset * (nueva / anterior)`), para que el
  punto bajo los dedos se quede donde está en vez de deslizarse hacia el centro. Sin eso
  el zoom pelea con la mano.
- **La misma `ImageRequest` en la previsualización y en el visor**, de modo que el mapa de
  bits sale de la caché en memoria de Coil y no se descarga dos veces. La caché en disco
  sigue desactivada: la decisión del 2026-10-06 sobre no dejar documentos de identidad
  en el disco del administrador no cambia porque la imagen ahora se agrande.

**Consecuencia.** La aritmética vive en una función pura, `ImageTransform.transformedBy`,
y por eso tiene pruebas en la máquina virtual de Java: los dos topes de zoom, que la
imagen ajustada no se mueva, que el arrastre se detenga en el borde exacto, que uno
interior se siga tal cual, que al desacercar vuelva al centro, y que el desplazamiento
escale con el zoom. Se comprobaron por mutación: quitar el recorte deja pasar el
arrastre al vacío, y quitar los topes y la proporción del desplazamiento rompe cuatro.

Dos cosas que el visor **no** hace, por no haberlas pedido nadie: rotar, y pasar al
documento siguiente deslizando. Quedan como trabajo posible.

**Un hallazgo que vale anotar.** La primera versión fallaba su propia prueba con
«expected Offset(0.0, 0.0) but was Offset(0.0, 0.0)»: `coerceIn(-0f, 0f)` devuelve
**cero negativo**, que no es igual a cero positivo y hace que un `data class` de estado
se declare cambiado sin haber cambiado. Se corrigió expresando la regla en vez de la
aritmética: a la escala ajustada se devuelve una transformación centrada y no se recorta
nada.

---

## 2026-10-09 · La cola es de trabajo pendiente, no de documentos pendientes

**Contexto.** El autor recorrió el circuito completo: subió los cinco documentos con su
cuenta de rol doble y los aprobó con la cuenta administradora. El profesional **no quedó
verificado**, su ficha pública seguía diciendo que no está publicada, y en el panel del
administrador ya no aparecía nada sobre esa persona.

Dos cosas distintas se cruzaron ahí. Que aprobar documentos no verifique al profesional
**es a propósito**: la promoción es un acto explícito del administrador custodiado por el
motor, decisión del 2026-10-06, y el mensaje de la ficha es correcto porque INV-07 solo
publica a un profesional `APPROVED` y activo. Lo que estaba mal era otra cosa: **el botón
«Verificar profesional» vive solo en el expediente, y la única puerta al expediente era
una cola que listaba únicamente a personas con documentos `PENDING`.** Al aprobar el
último documento la persona salía de la cola y el acto que cierra la historia se volvía
inalcanzable.

El hueco es anterior a la reagrupación del 2026-10-08 —la vista de una fila por documento
filtraba igual por `status = 'PENDING'`—, pero el veredicto en lote lo volvió trivial de
pisar: antes se aprobaba de a uno y el botón aparecía con el último; ahora los cinco
desaparecen de un toque. El botón sí se ofrece inmediatamente después de aprobar, porque
la pantalla relee el expediente, pero es una ventana que se cierra al volver atrás.

**Decisión.** La cola deja de significar «documentos pendientes» y pasa a significar
**«trabajo pendiente del administrador»**. Incluye también al profesional con todos sus
documentos requeridos aprobados que todavía no está verificado, y la tarjeta dice qué se
le pide: «Listo para verificar», la cantidad de documentos pendientes, o las dos cosas.

**Razonamiento.** Se descartó promover de forma automática al aprobarse el último
documento requerido, que era lo más simple y habría cabido en un disparador espejo del que
ya degrada. Revierte la decisión del 2026-10-06 y tiene un costo concreto: un documento
aprobado por error publicaría al profesional en el acto, sin que nadie mire el expediente
completo. También se descartó una pantalla de búsqueda de personas aparte: resolvería
esto y más, pero ningún requisito la pide todavía.

Cuatro detalles de la implementación tienen razón propia:

- **Quién espera el acto se calcula en una función `security definer`**,
  `professionals_awaiting_verification()`, porque la condición necesita
  `required_document_types`, que deliberadamente no tiene permiso de ejecución para
  `authenticated`: ejecutarla dice si un uuid dado tiene el rol profesional y de qué tipo.
  El `is_admin()` va **como filtro y no como excepción**, para que la vista siga
  funcionando para cualquiera que lee sus propios documentos pendientes. Se comprobó en
  local que esa persona, llamando la función directamente, recibe cero identificadores.
- **Las condiciones replican las de `approve_professional_verification`, tarifa incluida.**
  Una tarjeta que prometiera un acto que el motor rechaza con
  `professional_profile_incomplete` mandaría al administrador a un callejón sin salida, y
  esa persona está esperando su propio perfil, no una revisión. Queda una asimetría
  conocida: `DocumentReviewDossier.canApproveProfessional` no mira la tarifa, porque el
  expediente no la trae, así que el botón puede ofrecerse y el motor negarse. Eso ya era
  así y la pantalla muestra el error; el que no se equivoca de más es la cola.
- **Una sola tarjeta por persona.** Alguien puede estar en los dos conjuntos a la vez: con
  todos los requeridos aprobados y el adjunto opcional todavía pendiente. La unión de
  identificadores es lo que lo mantiene en una tarjeta, porque dos filas con la misma
  clave rompen la lista. Verificado en local: tres personas, tres filas.
- **`waiting_since` reemplaza a `oldest_pending_at`.** Para un documento es cuándo se
  subió; para el acto de verificar es cuándo se aprobó el último requerido, que es cuándo
  el turno pasó a ser del administrador. Una columna con dos significados es como se
  podre un modelo de lectura, así que el nombre dejó de decir «pendiente».

**Consecuencia.** El subtítulo de la cola y su estado vacío dejan de hablar de documentos.
Y queda anotado algo sobre las pruebas:
`approvingTheLastRequiredDocumentOffersTheProfessionalApproval` estaba en verde todo este
tiempo. Cubre que la pantalla ofrezca el botón, **no que exista un camino hasta esa
pantalla**: la prueba nunca se va de la pantalla y el administrador sí. Una prueba de
pantalla no es una prueba de recorrido, y este hueco es el ejemplo.

## 2026-10-09 · HU-10: el catálogo y los servicios declarados viven en `features/catalog/`

**Contexto.** HU-10 pide que el profesional declare qué tipos de atención presta y a qué
precio. Las dos tablas que eso necesita —`service_types`, el catálogo de la plataforma, y
`professional_services`, la unión profesional–tipo— existen desde el Sprint 0 con sus
políticas, de modo que la historia no agrega esquema. Lo que había que decidir es de qué
característica son.

**Decisión.** Un paquete nuevo, `features/catalog/`, dueño de las dos tablas. RF-02.3 es un
requisito de perfil, pero el catálogo es dato de plataforma que el administrador mantiene
(RF-05.1), no dato del perfil de nadie.

**Razonamiento.** HU-11 filtra la búsqueda por tipo de servicio, HU-12 muestra los
servicios en la ficha pública y HU-13 pide el tipo al crear una solicitud. Las tres
necesitan leer el catálogo. Si viviera en `features/profile/`, las tres tendrían que
pedírselo a una característica que no es su dueña, y el nombre del Sprint 4 —«Catálogo y
búsqueda por cercanía»— dejaría de corresponder a ninguna parte del código. La regla de
capas lo permite: una característica puede consumir el caso de uso o la interfaz de
repositorio de otra, lo que no puede es importar su capa `data`.

**Consecuencia.** `GetMyDeclaredServicesUseCase` es la puerta de HU-10; HU-11 y HU-13
entrarán por un caso de uso propio del mismo paquete cuando lo necesiten, no por el
repositorio. La pantalla «Mis servicios» se alcanza desde la sección profesional de «Mi
perfil», que ya está condicionada al rol activo `PROFESSIONAL`: declarar un servicio es
una afirmación que un paciente no puede hacer, igual que la disponibilidad inmediata.

---

## 2026-10-09 · HU-10: el catálogo y lo declarado llegan en dos lecturas, no en un embed

**Contexto.** La pantalla necesita dos cosas a la vez: los servicios que el profesional ya
declaró, con el nombre de cada tipo, y los tipos que le quedan por declarar. PostgREST
permite traerlo en una sola petición incrustando `service_types` dentro de
`professional_services`.

**Decisión.** Dos lecturas, `service_types` completo y `professional_services` propio, que
el repositorio empareja. Sin embed.

**Razonamiento.** La pantalla necesita el catálogo entero de todos modos, porque la segunda
sección es justamente lo que falta por declarar: un embed traería el nombre de los tipos ya
declarados y seguiría faltando una segunda petición por los otros. Son doce filas de dato
de referencia. Se suma lo que ya pesó el 2026-10-06 al elegir dos vistas en lugar de un
embed: la forma de la respuesta de un embed depende de la política de la tabla incrustada,
y una fila que la política esconde desaparece sin avisar.

**Consecuencia.** Y aquí ese riesgo aparece igual, porque `service_types_select_all` filtra
por `active`: un tipo que el administrador desactive deja de tener fila contra la que
emparejar, y el servicio declarado sobre él **desaparece de la pantalla** en lugar de
dibujarse como una tarjeta sin nombre ni duración. La fila sigue en la base y la búsqueda
sigue sin devolverlo, porque `search_nearby_professionals` también exige `ps.active` y la
unión con el catálogo. Queda anotado porque es observable: el profesional vería un servicio
menos sin que nada se lo explique. Cubrir eso exige decidir qué pasa con un tipo retirado
del catálogo, que es trabajo de la pantalla de administración del catálogo y no existe hoy.

---

## 2026-10-09 · HU-10: quitar un servicio declarado es un `delete`, no `active = false`

**Contexto.** Los criterios de HU-10 piden declarar un servicio y que el tipo repetido se
rechace. No piden corregir el precio ni retirar un tipo. Con solo esas dos operaciones, un
precio mal escrito queda publicado para siempre: el criterio del rechazo cierra la única
puerta que quedaría para arreglarlo. `professional_services` tiene además una columna
`active` que invita a un retiro blando.

**Decisión.** La historia incluye las tres operaciones —declarar, corregir el precio y
quitar—, y quitar es un `delete` de la fila. `active` se queda en su valor por omisión y
nadie la escribe.

**Razonamiento.** Las tres caben sin tocar el esquema: `professional_services_write_own` es
`for all`. El retiro blando no sirve aquí, porque el índice único es sobre
`(professional_id, service_type_id)` y no sobre las filas activas: una fila apagada
bloquearía volver a declarar ese mismo tipo, de modo que «quitar» haría imposible
«declarar» otra vez. Nada apunta a una fila de `professional_services` —
`service_requests.service_type_id` referencia el catálogo, no la declaración—, así que el
borrado no deja huérfanos ni toca histórico: INV-05 protege `services` y `payments`, que
son otra cosa.

**Consecuencia.** `active` queda como columna sin escritor. Es el interruptor de «ahora
mismo no presto esto» que ningún requisito pide; el profesional que quiere dejar de
aparecer apaga su disponibilidad inmediata (RF-02.5) o quita el servicio. Si algún día se
pide la pausa por tipo, se agrega con su requisito y su historia, y entonces el índice
único hay que revisarlo primero.

---

## 2026-10-09 · HU-10: el tipo repetido se rechaza en tres capas, y cada una por su razón

**Contexto.** El tercer criterio de HU-10 es un rechazo: agregar dos veces el mismo tipo no
se permite.

**Decisión.** Lo garantiza el índice único del motor. Encima, el caso de uso lo rechaza
antes de escribir, la pantalla no ofrece un tipo ya declarado, y el transformador de
errores traduce la violación del índice a `CatalogError.ServiceAlreadyDeclared`.

**Razonamiento.** El índice es la única garantía real y es lo que se verificó contra el
proyecto remoto. Las otras tres no son copias de la regla, son tres cosas distintas: la
pantalla no invita a un acto que va a fracasar, el caso de uso evita el viaje y devuelve un
tipo de error accionable en vez de un nombre de restricción, y el transformador cubre lo
único que queda después de todo eso: la carrera entre la lectura del caso de uso y su
escritura, o un segundo dispositivo.

**Consecuencia.** El transformador se agarra del nombre literal
`professional_services_professional_id_service_type_id_key`, porque PostgREST entrega el
detalle de la violación en el cuerpo de la respuesta y `supabase-kt` lo arrastra como
mensaje de la excepción. Es el mismo asidero que ya se usa para los `raise` de plpgsql, con
la misma fragilidad: si el nombre cambia, el rechazo se degrada a «error inesperado». Lo
sostiene `CatalogErrorMapperTest`, que además comprueba que la restricción del precio de la
misma tabla **no** se confunde con el duplicado.

---

## 2026-10-09 · HU-10: el estado vacío es un bloque de la pantalla, no una variante del estado

**Contexto.** El punto 10 de la Definición de Terminado exige resolver los cuatro estados,
y `.claude/rules/compose.md` los muestra como cuatro variantes de una jerarquía sellada,
que es lo que hacen `AddressListUiState` y `QueueListState`.

**Decisión.** `MyServicesUiState` tiene tres variantes —`Loading`, `Failed` y `Content`— y
el estado vacío se dibuja dentro de `Content`.

**Razonamiento.** Un profesional sin nada declarado sigue necesitando el catálogo en
pantalla: es su única salida de ese estado. Una variante `Empty` tendría que cargar el
catálogo, el editor abierto, el indicador de escritura en curso y el aviso de error, es
decir todo lo que `Content` ya lleva menos la lista. Dos variantes idénticas salvo una lista
vacía es la duplicación que la regla no pide; lo que la regla pide es que el estado esté
resuelto, y lo está, con su propia previsualización y su propia prueba de interfaz.

**Consecuencia.** La prueba
`withNothingDeclaredTheEmptyBlockAndTheCatalogAreBothReachable` es la que fija esto: si
alguien convierte el bloque en una pantalla aparte y se lleva el catálogo, falla.

---

## 2026-10-09 · El ayudante de disposición gana una variante que no desplaza, y un diálogo abre otra raíz

**Contexto.** `assertFitsTheScreen` desplaza antes de medir, porque toda pantalla del
proyecto es desplazable y exigir que un control esté a la vista sin desplazar marcaría como
defecto una disposición correcta (2026-10-08). El contenido de un `AlertDialog` no desplaza:
`performScrollTo` falla ahí con «no parent layout with a Scroll SemanticsAction», que no
dice nada de la disposición. Y un diálogo abierto es una segunda ventana, de modo que
`onRoot()` encuentra dos nodos y se niega a elegir.

**Decisión.** `LargeFont.kt` gana `assertFitsTheScreenWithoutScrolling`, para un control
cuyo contenedor no desplaza, y la medición del borde de la pantalla toma la primera de las
raíces.

**Razonamiento.** Hacer tolerante a `assertFitsTheScreen` habría sido más corto y habría
apagado justamente la mutación que HT-18 verificó: quitarle el desplazamiento a una pantalla
tiene que seguir fallando. Dos funciones explícitas dicen cuál de las dos cosas se está
afirmando. La primera raíz es la pantalla; la ventana del diálogo abarca el mismo ancho, y
el ancho es el eje del que hablan las dos aserciones.

**Consecuencia, y es la parte incómoda.** Al escribir estas pruebas se intentó la mutación
«los dos botones de la tarjeta en un `Row` en vez de un `FlowRow`» esperando que fallara,
y **pasó**. Es el punto ciego del 2026-10-08 en vivo: la etiqueta se recorta dentro de su
propio botón, Compose la mide al ancho que el contenedor le da, y ni los límites ni la
semántica delatan nada. El `FlowRow` se queda porque es la disposición correcta, pero
**ninguna prueba lo sostiene** y el comentario del código lo dice con esas palabras. Lo que
sí se verificó por mutación: quitarle el desplazamiento a la lista hace fallar cuatro de las
seis pruebas, y que una acción deje de componerse hace fallar la suya.

Se intentó además un `verticalScroll` en el contenido de los dos diálogos, por el
antecedente de HU-06. Se quitó: sin él, a 320 dp y 200 % de fuente **no se recorta nada**, y
dejarlo habría sido programación defensiva sin prueba que la sostenga. Además lo empeoraba:
con el desplazamiento puesto, la pantalla deja de poder recortar y la prueba pierde la única
señal que tiene. Sin él, `assertIsDisplayed` sobre el motivo del rechazo es lo que avisaría
si el contenido del diálogo creciera.

---

## 2026-10-09 · Los nombres del catálogo de servicios se acentúan con una migración nueva

**Contexto.** Los doce tipos de atención se sembraron el 2026-09-11 sin acentos
(«Consulta medica general», «Aplicacion de inyectables»). HU-10 es la primera historia que
los muestra a un usuario: aparecen en la pantalla del profesional y, desde HU-11 y HU-12,
en los resultados de búsqueda y en la ficha pública.

**Decisión.** Una migración nueva que actualiza nombre y descripción de los doce. La
semilla original no se toca.

**Razonamiento.** Una migración aplicada no se edita, así que el arreglo es una migración
nueva. El `update` se busca por el nombre antiguo, de modo que no encuentra nada una vez
aplicado y una base reconstruida desde cero llega al mismo estado: la semilla escribe los
nombres sin acento y esta migración los corrige después, siempre en ese orden.

**Consecuencia.** El catálogo es dato, no recurso de cadenas, y viaja en español desde la
base. La regla de internacionalización no lo alcanza y **no hay vía para traducirlo**: el
día que exista `values-en/`, los nombres de los tipos seguirán en español. Traducirlos
exigiría una tabla de traducciones del catálogo, que ningún requisito pide. Queda anotado
aquí y no se agrega.

---

## 2026-10-09 · Una animación infinita no cuelga la prueba de interfaz

**Contexto.** HU-11 pide movimiento tipo Uber: anillos de radar que laten mientras la
búsqueda corre. Toda pantalla nueva lleva una prueba de disposición obligatoria que compone
la función de contenido con Robolectric, y una animación infinita es exactamente lo que puede
impedir que el reloj de Compose quede en reposo: `assertIsDisplayed` espera ese reposo y se
quedaría esperando para siempre. El proyecto nunca se había topado con esto porque
`AvailabilityDot`, su única animación infinita, solo vive en la pantalla de bienvenida, que no
tiene prueba.

**Decisión.** Se comprobó antes de diseñar nada, con un sondeo que compuso `AvailabilityDot` y
un `CircularProgressIndicator` indeterminado bajo `createComposeRule`: **la prueba pasa, en
15 s**. Compose instala en las pruebas una política que cancela las animaciones infinitas, de
modo que el reloj llega al reposo. No hace falta apagar el movimiento en la prueba ni manejar
el reloj a mano.

**Razonamiento.** Era una premisa de diseño y no un detalle: si el reloj se hubiera colgado, el
radar habría tenido que vivir detrás del slot del mapa y la tarjeta de resultado no habría
podido llevar el punto de disponibilidad. Comprobarlo costó una prueba de quince líneas y
evitó diseñar alrededor de un problema inexistente.

**Consecuencia.** La cobertura vale solo para lo que pasa por `withInfiniteAnimationFrameNanos`,
es decir `rememberInfiniteTransition` y `infiniteRepeatable`. Un bucle escrito a mano
—`LaunchedEffect { while (true) { withFrameNanos ... } }`, o un `delay` en bucle— **no está
cubierto y sí colgaría la prueba**. Toda animación continua de este proyecto se escribe con
`rememberInfiniteTransition`. El sondeo se borró después de leer su resultado: probar el
comportamiento de una biblioteca ajena no es trabajo de esta suite, y su regresión se
manifestaría como una prueba colgada, que es un síntoma ruidoso y no silencioso.

---

## 2026-10-09 · HU-11: la ubicación del profesional se publica con la resolución de una manzana

**Contexto.** El primer criterio de HU-11 pide ver a los profesionales sobre un mapa, y
`search_nearby_professionals` no devuelve ninguna coordenada: devuelve `distance_m`. La tabla
`addresses` no admite lectura ajena por política, de modo que el marcador no tiene de dónde
salir si no se agrega el punto a lo que la función proyecta. Y la base profesional puede ser
la propia casa: RN-02 solo exige que sea una dirección propia marcada como tal.

**Decisión.** La función devuelve `base_latitude` y `base_longitude` **redondeados a tres
decimales** —unos 110 m a esta latitud, una manzana—, devuelve `distance_m` **redondeada a la
centena de metros**, y **encaja el radio pedido a décimas de kilómetro**. El orden se sigue
calculando con la distancia exacta, con desempate por `id`. El filtro sigue usando el punto
exacto: se redondea lo que sale, no lo que decide quién entra.

**Razonamiento.** La resolución con la que se publica un punto es la del canal más fino que se
expone, y aquí hay tres canales sobre el mismo punto. `distance_m` viajaba exacta, y
`p_latitude`, `p_longitude` y `p_radius_km` son parámetros libres de una función con
`grant execute to authenticated`: tres llamadas desde tres orígenes trilateran la base al
metro, y una búsqueda binaria sobre el radio llega al mismo sitio sola. Redondear solo el
marcador habría sido cosmético, porque el curioso usa el mejor de los tres canales; se
cuantizan los tres a la misma rejilla o no se cuantiza ninguno. Se consideró dejarlo todo
exacto y registrarlo como riesgo asumido, y se descartó porque el mapa no necesita la puerta
para hacer su trabajo: necesita la manzana.

**Consecuencia.** La plataforma no publica la ubicación de un profesional con mejor resolución
que una manzana, por ningún canal, mientras no exista un trato entre las partes. Dos
profesionales de la misma manzana comparten marcador, y el agrupador los junta. La lista puede
mostrar «a 1,2 km» dos veces seguidas, y por eso el desempate por `id` pasa de conveniente a
obligatorio: con la distancia redondeada los empates son frecuentes, y sin segunda clave la
paginación por desplazamiento repite o se salta filas. La distancia cero pasa a ser un valor
posible, y la interfaz la dice como «menos de 100 m», nunca como «0 m».

> **Corregida el 2026-10-11.** Los canales eran cuatro, no tres: faltaba la
> respuesta binaria con el origen como parámetro libre, que la cuantización del
> radio no podía cerrar. Ver la entrada de esa fecha.

---

## 2026-10-09 · HU-11: la contraparte lee la proyección pública, no la fila del profesional

**Contexto.** Deuda registrada el 2026-10-05 y asignada a HU-11 por la retrospectiva del
Sprint 3. `professionals_select_counterpart` concede lectura de la **fila completa** de
`professionals` a quien comparta un servicio, `verification_status` incluido, de modo que la
contraparte podía ver un `PENDING` o un `REJECTED`. Contradice la intención de RF-04.6, que
quiere que un perfil verificado exhiba un distintivo, no que exhiba su expediente.

**Decisión.** Se retira la política. La contraparte lee `professional_directory`, que por
construcción solo contiene profesionales `APPROVED` y activos y no lleva teléfono ni correo.
`profiles_select_counterpart` se queda: es la que revela nombre, foto y teléfono tras aceptar
una oferta (RN-06, RF-08.6).

**Razonamiento.** La seguridad a nivel de fila resuelve filas y no columnas, así que no hay
forma de permitir la lectura de la fila y esconderle `verification_status`: o se lee entera o
no se lee. Y la proyección pública ya tiene lo que la contraparte necesita. Que la pertenencia
a esa vista **sea** la verificación es además la forma estructural de RF-04.6: el distintivo
no depende de una condición que alguien pueda relajar, sino de que la fila exista en la
proyección.

**Consecuencia.** Si un profesional con una atención en curso quedara inactivo o perdiera la
verificación, su contraparte dejaría de verlo en la proyección pública, y le quedarían el
nombre y la foto por `profiles_select_counterpart`. Hoy ninguna pantalla lo muestra y ninguna
historia lo necesita; el Sprint 7, que construye la conversación, tendrá que decidir qué ve
cada parte de la otra con una atención viva. Queda anotado, y no resuelto por adelantado.

---

## 2026-10-09 · La tarjeta de profesional no muestra un cero donde no hay calificaciones

**Contexto.** `ProfessionalCard` se construyó en el Sprint 0 a partir de
`docs/design-system.md` y HU-11 es su primer consumidor real. Recibía `rating: Double` no
nulo y dibujaba siempre el `RatingBadge`. En la base, `professionals.average_rating` vale
`0.00` mientras nadie haya calificado, de modo que **todo profesional nuevo habría aparecido
en los resultados con una estrella y un 0.0**: la peor calificación posible, presentada como
si alguien la hubiera dado.

**Decisión.** `rating` pasa a ser `Double?` y la tarjeta recibe además la etiqueta que ocupa
su lugar cuando no hay calificaciones. Quien decide es la pantalla, con la regla que importa:
el distintivo se dibuja solo cuando `totalReviews` es mayor que cero, y no cuando el promedio
es distinto de cero.

**Razonamiento.** La regla no puede vivir en el componente, porque el componente no sabe
cuántas calificaciones sostienen el promedio; y no puede derivarse del promedio, porque un
promedio de cero es indistinguible de la ausencia de promedio. El texto tampoco puede vivir
en el componente: la tarjeta no llama a `stringResource` para nada —recibe la distancia y la
tarifa ya formateadas, y la descripción de contenido desde quien la usa— y romper eso por una
cadena habría metido recursos de Android en un componente que hoy es puro.

**Consecuencia.** Es un cambio en un componente del sistema de diseño, de modo que alcanza a
todo consumidor futuro: la ficha de HU-12 y el historial del Sprint 9 heredan la misma
decisión. `docs/design-system.md`, sección 5, lo recoge en la glosa del distintivo de
calificación. Y queda la regla general detrás: **un promedio sin votos no se presenta como un
promedio**, que es la misma razón por la que la insignia de la pantalla de bienvenida dice en
su comentario que su cifra es texto de mercadeo y no un dato leído.

---

## 2026-10-09 · HU-11: el mapa es una tarjeta de la página, no el fondo de la pantalla

**Contexto.** El autor pidió movimiento y disposición al estilo de Uber o InDrive, donde el
mapa ocupa la pantalla entera y los controles flotan encima. Así se construyó primero: un
`Box` con el mapa al fondo y una columna flotante con la cabecera, el origen, el selector de
modo y las fichas de filtro.

**Decisión.** Se cambió por **una sola página que desplaza**, con el mapa como una tarjeta de
`Spacing.mapHeight` entre los filtros y los resultados. Es la forma que ya tienen la cola de
HU-09 y el catálogo de HU-10, y la misma del mapa de dirección de HU-05.

**Razonamiento.** La prueba obligatoria al 200 % de fuente sobre un teléfono de 320 dp lo
tumbó antes de que nadie lo mirara: la columna flotante **no desplaza**, y a ese tamaño de
fuente la cabecera, la insignia de origen, el selector y las dos filas de fichas suman más
que el alto de la pantalla, de modo que los controles de abajo quedaban recortados contra el
borde. Es exactamente la clase de defecto que este proyecto ya encontró cinco veces, y la
disposición flotante lo volvía estructural en vez de accidental. Darle al mapa la altura
sobrante con `weight(1f)` tampoco servía: con los filtros crecidos el mapa se habría quedado
en nada.

**Consecuencia.** El idioma visual de Uber se conserva donde de verdad vive, que es el
movimiento —el radar sobre el punto del paciente, el círculo del radio creciendo con un
resorte, los pines con la tarifa, la burbuja de grupo— y no en que el mapa sea el fondo. El
puente con `WelcomeScreen` queda en la insignia flotante del origen, que es la misma receta de
`ExtraShapes.featuredCard` sobre un contenedor de color. `docs/design-system.md` recoge el
mapa de búsqueda con esta forma.

---

## 2026-10-09 · Una ficha de Material no puede con el nombre de un tipo de servicio

**Contexto.** El filtro por tipo de servicio de HU-11 se construyó como una fila de
`FilterChip` que desplaza de lado, que es lo que hace cualquier aplicación de búsqueda. La
prueba obligatoria al 200 % de fuente sobre un teléfono de 320 dp midió la ficha del tipo más
largo del catálogo, «Colocación y control de vía venosa»: **470 dp**.

**Decisión.** Se le puso un tope de ancho; se volvió a medir; y **se cambió el control**. El
tipo de servicio se elige en un grupo de opciones exclusivas —`RadioOptionGroup`— plegado por
omisión, que es lo que el sistema de diseño reserva para más opciones de las que un segmento o
una ficha pueden sostener.

**Razonamiento.** El tope acotó la ficha a 240 dp, de modo que la prueba de disposición volvió
a pasar, y **eso era lo engañoso**: con el ancho acotado la etiqueta se midió igual en una sola
línea de 32,5 dp de alto, es decir que el nombre siguió entero dentro de una caja donde no
cabe. 240 dp al 200 % de fuente dan para unos dieciséis caracteres y el nombre tiene treinta y
cuatro: más de la mitad quedaba oculta **dentro de la propia ficha**, que es la única clase de
defecto de disposición que ninguna aserción sobre límites puede ver. Las fichas se conservan
donde sus etiquetas son cortas por naturaleza: los tres radios y «Disponibles ahora».

**Cómo se supo, y qué enseña del método.** No lo encontró una prueba: lo encontró **medir**.
La primera aserción que se escribió comparaba la altura de la ficha contra los 32 dp que
Material le da en reposo, y pasaba —al 200 % de fuente una sola línea ya los supera—. Se
mutó el código fijando la etiqueta a una línea y **la prueba siguió pasando**, que es la
señal de que afirmaba algo que no sostenía. La aserción que quedó compara la opción larga
contra una opción corta del mismo árbol: si la etiqueta envolvió, su fila es más alta; si se
quedó en una línea, las dos miden lo mismo. Mutada otra vez, ahora falla, y lo dice con un
número: «Both rows are 48.0.dp tall».

**Consecuencia.** Es la comparación relativa, y no la medida absoluta, lo que permite afirmar
algo sobre el recorte interior. Queda como la forma de escribir esta clase de aserción en el
proyecto. Y queda la regla de producto: **ninguna etiqueta que venga del catálogo entra en una
ficha de Material**, porque los nombres del catálogo son frases y no palabras.

---

## 2026-10-09 · HU-11: el modo mapa o lista vive en el estado, y el agrupamiento acepta una API experimental

**Contexto.** Dos decisiones menores de HU-11 que no son evidentes al leer el código.

**Decisión.**

- **El modo vive en el estado de interfaz**, no en un `rememberSaveable` de la pantalla, y
  cambiarlo **no vuelve a buscar**.
- **El agrupamiento de marcadores usa `Clustering` de `maps-compose-utils`**, que está marcada
  `@MapsComposeExperimentalApi` dentro de una versión estable, con el `@OptIn` acotado al
  archivo del mapa.

**Razonamiento.** El modo tiene que estar en el estado para que la función de contenido sea
una función pura de él: con el modo escondido dentro de la pantalla, ni la previsualización ni
la prueba de disposición podrían exigir el modo mapa, y es en ese modo donde vive la mitad de
la pantalla. Que cambiar de modo no busque de nuevo es una regla con prueba: los dos modos
dibujan los mismos resultados, así que una petición ahí es una petición de más y un parpadeo.

Sobre el agrupamiento: la regla del proyecto prohíbe versiones `alpha`, `beta`, `rc` y
`SNAPSHOT`, no las anotaciones de adhesión explícita, y el proyecto ya usa `@OptIn` para
corrutinas y para `FlowRow`. La anotación además es de nivel advertencia, de modo que sin el
`@OptIn` el código compilaría **con una advertencia nueva**, que la Definición de Terminado
prohíbe: ponerla no es una concesión, es el requisito. `maps-compose-utils` entra con el mismo
`version.ref` que `maps-compose`, para que las dos no puedan separarse.

**Consecuencia.** Si `Clustering` cambia de forma en una versión posterior, el daño está
acotado a `ProfessionalSearchMap.kt`, y el respaldo es dibujar marcadores llanos: el
agrupamiento es tarea técnica de `plan.md`, no criterio de aceptación. Y el pin se captura a
mapa de bits, de modo que nada dentro de él puede animarse: el punto de disponibilidad va fijo
en el pin y late solo en la tarjeta.

---

## 2026-10-09 · Las capturas de pantalla salen de las previsualizaciones, fuera de la suite

**Contexto.** Antes de rediseñar la interfaz hacía falta una imagen de cada pantalla
tal como está hoy, con datos de ejemplo, y poder repetirla después para comparar.

**Decisión.** `app/src/test/java/bo/saludencasa/ui/ScreenCatalog.kt` compone cada
previsualización existente con Robolectric y la guarda como PNG en
`app/build/screenshots/`, o en el directorio que se indique con
`-Pscreenshots=<directorio>`. Se ejecuta solo a pedido, con
`./gradlew testDebugUnitTest -Pscreenshots --tests "*ScreenCatalog*"`, y la
ejecución normal de pruebas la excluye.

**Razonamiento.** Las previsualizaciones ya tienen los estados de ejemplo de cada
pantalla, así que invocarlas por reflexión evita duplicar datos de prueba. No se
agregó Paparazzi ni Roborazzi: Robolectric con `graphicsMode=NATIVE`, que el
proyecto ya usa, basta para dibujar la vista en un mapa de bits. Queda fuera de la
suite porque no verifica nada, y una prueba que no puede fallar por una razón real
no pertenece a ella.

**Consecuencia.** La captura usa un teléfono de 411 por 891 dp y muestra solo lo
que cabe en esa altura, no el contenido que queda bajo el pliegue. La tipografía no
es Inter sino la de la plataforma, por la misma razón que en las pruebas de interfaz
(2026-10-08). El mapa de Google no se dibuja en la máquina virtual de Java. Una
previsualización nueva entra sola al catálogo si su nombre termina en `Preview`; una
pantalla nueva hay que agregarla a la lista de archivos.

---

## 2026-10-11 · HU-12: los comentarios de la ficha se leen de una proyección, no de la tabla

**Contexto.** HU-12 lista los comentarios que recibió un profesional.
`reviews_select_visible` ya dice exactamente cuáles son públicos —visibles,
recibidos del lado profesional de esa atención, y sobre alguien que el directorio
lleva—, de modo que una consulta del cliente contra `public.reviews` parecía
bastar.

**Decisión.** Los comentarios se leen de una vista nueva,
`professional_reviews`, con `security_invoker = false`, y el cliente nunca
consulta la tabla.

**Razonamiento.** No basta, porque `reviews_select_own` es una **segunda política
permisiva** sobre la misma tabla: quien es destinatario de la calificación también
puede leerla. La seguridad a nivel de fila une sus políticas permisivas con un
`or`, así que el único lector que es a la vez el sujeto de la ficha y quien la
abre —un profesional mirando su propia vista previa— lee estrictamente más que un
paciente.

Medido contra este proyecto el 2026-10-11, dentro de una transacción terminada en
`rollback`: con dos calificaciones dirigidas a la misma persona de doble rol, un
tercero vio solo la recibida como profesional, y la persona misma vio las dos,
incluida la recibida como paciente. Eso es INV-17 roto en la pantalla que existe
para mostrar lo que ve un paciente, y ningún filtro del cliente lo repara: decidir
de qué lado de una atención estuvo alguien exige leer `public.services`, que un
tercero no ve.

Se descartó filtrar en el cliente por imposible, y se descartó estrechar
`reviews_select_own`, que existe para que cada quien vea sus propias
calificaciones en su historial y no es la que está mal.

**Consecuencia.** La regla vive donde `professional_directory` ya guarda la suya:
en una proyección que corre con los privilegios de su dueño y cuyo `where` es la
regla misma, idéntica para todo lector. La vista no proyecta `author_id`. Cuando
el Sprint 9 construya la escritura de calificaciones, la lectura pública ya no
dependerá de qué políticas tenga la tabla.

---

## 2026-10-11 · HU-12: el comentario dice qué se dijo y cuándo, nunca quién lo dijo

**Contexto.** La lista de comentarios de una ficha suele mostrar quién escribió
cada uno. Ninguna política deja hoy a un tercero leer `profiles.full_name` de otro
paciente: `profiles_select_counterpart` solo abre esa fila a quien comparte una
atención.

**Decisión.** El comentario se muestra anónimo: estrellas, texto y fecha.

**Razonamiento.** Mostrar el nombre exigiría una proyección pública nueva de
`profiles` para los autores de calificaciones visibles, es decir exponer al
paciente que calificó ante cualquier usuario autenticado, a cambio de nada que el
criterio de aceptación pida: RF-02.6 y RF-12.4 hablan de los comentarios
recibidos, no de su autoría. Es también lo que hacen Uber e InDrive del lado del
pasajero.

**Consecuencia.** `professional_reviews` no proyecta `author_id`, de modo que la
decisión está sostenida por el esquema y no por la disciplina de la pantalla.
Revertirla es una migración, no un cambio de interfaz.

---

## 2026-10-11 · HU-12: la fecha del comentario es relativa y la da la plataforma

**Contexto.** Una lista de comentarios necesita fechar cada uno. El proyecto ya
formatea fechas absolutas con `DateTimeFormatter.ofLocalizedDate` en el perfil
propio.

**Decisión.** La fecha del comentario se muestra en forma relativa —«Hace 2
meses»— con una función propia que reparte la antigüedad en cinco tramos y cuatro
`plurals`, **no** con `android.text.format.DateUtils`.

**Razonamiento.** En una reputación lo que importa es la antigüedad, no el día: la
diferencia entre un comentario de la semana pasada y uno de hace tres años es la
información, y una fecha absoluta obliga al lector a calcularla.

`DateUtils.getRelativeTimeSpanString` se escribió primero, por ser el formateador
de la plataforma que `.claude/rules/i18n.md` prefiere para fechas. **Se descartó al
mirar la previsualización:** pasada una semana deja de ser relativo y devuelve una
fecha absoluta —«Sep 29, 2026» para un comentario de doce días—, de modo que casi
todo comentario real habría salido fechado y no envejecido. Compilar no es mirar, y
esta es la tercera vez que el proyecto lo comprueba.

La función propia reparte en minutos, horas, días, meses y años, y la frase vive en
`plurals` de `values-es/` y `values/`, que es como la regla de internacionalización
pide resolver un conteo.

**Consecuencia.** El cálculo es puro y recibe el instante **y** el ahora, de modo
que los bordes de los cinco tramos tienen prueba unitaria; la frase se arma en la
capa de presentación, que es la única que conoce los recursos. Por debajo de una
hora no se cuenta nada: un comentario de dos minutos y uno de once son el mismo
comentario.

---

## 2026-10-11 · HU-12: las calificaciones son una característica propia, y el catálogo gana la lectura del visitante

**Contexto.** HU-12 necesita dos lecturas que no existían: los comentarios de un
profesional y los servicios que declaró. El glosario ya nombraba `Review`, y
`features/catalog` ya era dueña de `professional_services`.

**Decisión.** Los comentarios viven en `features/reviews/`, una característica
nueva, y la lectura de los servicios de otro profesional se agrega a
`features/catalog` como `getServicesOf(professionalId)` con su propio resultado,
`ProfessionalServicesResult`.

**Razonamiento.** Las calificaciones son un concepto del dominio con vida propia:
HU-29 y HU-30 construirán su escritura, y meterlas dentro de `features/profile`
obligaría a moverlas entonces. El catálogo, en cambio, ya es dueño de la tabla, y
HU-11 fijó el precedente de que otra característica le pide lo suyo **por un caso
de uso**, nunca por su repositorio ni por su capa de datos.

El resultado del visitante es propio y no `DeclaredServicesResult` porque este
último transporta `DeclaredServices`, con el catálogo entero y los tipos por
declarar: cosas del dueño, ruido en una ficha ajena.

**Consecuencia.** `PublicProfileViewModel` inyecta tres casos de uso, dos de ellos
de otras características, que es lo que las reglas de arquitectura permiten y el
análisis estático verifica. `SupabaseCatalogDataSource.findMyServices` pasó a
llamarse `findServicesOf`: siempre recibió un identificador ajeno, y el nombre
decía lo contrario.

---

## 2026-10-11 · Una vista de definidor sobre una sola tabla se puede escribir, y hay que quitarle el permiso a mano

**Contexto.** `professional_reviews` se creó con `security_invoker = false` para
que su `where` fuera la regla para todo lector, con `revoke all … from anon` y
`grant select … to authenticated`. Era la forma que `professional_directory` ya
tenía, y pasó las cuatro pruebas de política, que miraban la lectura.

**Decisión.** Toda vista de definidor del proyecto revoca explícitamente la
escritura a `authenticated`, no solo a `anon`.

**Razonamiento.** La vista resultó **auto-actualizable**: una sola tabla, sin
`join`, sin agregados, sin `distinct`, con la subconsulta confinada al `where`.
PostgreSQL encamina por ella un `update` o un `delete`, y como corre con los
privilegios de su dueño esa escritura **nunca enfrenta la seguridad de fila** de
`public.reviews`. Supabase concede todo a `authenticated` sobre un objeto nuevo,
de modo que no quitárselo es concedérselo.

Medido el 2026-10-11, dentro de una transacción con `rollback`: un profesional
autenticado reescribió con `update` la calificación que había recibido —puntaje y
texto— y el disparador `reviews_recalculate_reputation` le recalculó el promedio
público a 5,00. Un `delete` con el mismo filtro borra un comentario incómodo.
`reviews` no tiene política de `update` ni de `delete` a propósito, y la vista
pasaba por encima de las dos.

Las otras cinco vistas se auditaron y ninguna estaba expuesta, por dos razones
distintas: `my_addresses` es auto-actualizable pero `security_invoker = true`, así
que una escritura sigue enfrentando las políticas; `professional_directory` corre
como su dueño pero une dos tablas, y eso la vuelve de solo lectura para el motor.
`professional_reviews` fue la primera en combinar las dos condiciones.

**Consecuencia.** Lo que protegía a las vistas anteriores era una coincidencia de
su forma, no una decisión. Desde hoy, una vista nueva con `security_invoker =
false` lleva su `revoke all … from anon, authenticated` seguido del `grant select`,
y **la prueba de política que la acompaña incluye un intento de escritura**, no
solo lecturas: las cuatro pruebas de lectura de HU-12 pasaron sin ver nada.

---

## 2026-10-11 · HU-11: el cuarto canal era la respuesta misma, y la cuantización no lo cerraba

**Contexto.** La entrada del 2026-10-09 enumeró tres canales sobre el punto de la
base profesional —el marcador, la distancia devuelta y el borde del radio pedido—
y los cuantizó a una rejilla de ~110 m. La frase que la cerraba, «se cuantizan los
tres a la misma rejilla o no se cuantiza ninguno», es correcta en su principio. El
inventario no lo era.

**Decisión.** La función deja de tocar el punto exacto una vez lo ha leído: lo
encaja en la rejilla una sola vez, y ese punto encajado —el mismo que el marcador
publica— decide quién entra, qué distancia sale y en qué orden salen las filas. El
punto exacto sobrevive solo en un prefiltro con holgura, para no perder el índice.

**Razonamiento.** Hay un cuarto canal que no es un número que la función devuelva:
**es la respuesta misma**. `p_latitude` y `p_longitude` son parámetros `double
precision` libres, de modo que en vez de fijar el origen y mover el radio —la
dirección que el encaje protege— se fija el radio y se mueve el origen. Con el
radio en 5,0 km, que el encaje vuelve exactamente 5000 m y por tanto **conocido**,
una bisección sobre el origen encuentra un punto que está a 5000 m exactos de la
base, y por tres puntos de una circunferencia pasa una sola: su centro es la base,
al metro. Unas veinte llamadas.

Medido el 2026-10-10 contra este proyecto: con el radio fijo, un origen a 4999 m de
la base devolvía al profesional y uno a 5001 m no. El borde era nítido al metro. Y
había un camino más barato todavía: el segundo `st_dwithin`, el de
`coverage_radius_km`, nunca se encajó, y ese radio es público en
`professional_directory`, de modo que conociéndolo basta **un** punto del borde en
lugar de tres.

**El error de razonamiento, dicho con todas las letras.** Encajar `p_radius_km` a
la décima no cierra esto y nunca pudo: deja el radio en un valor discreto pero
**conocido**, y un radio conocido es todo lo que la trilateración necesita cuando
el origen es continuo. Lo que acota la resolución no es redondear lo que sale, sino
que todo lo que la función afirma hable del mismo punto publicado.

**Consecuencia.** El borde que un llamante puede encontrar es ahora la
circunferencia alrededor de un punto que la primera llamada ya le dio, y el momento
en que dos filas intercambian su orden revela la mediatriz de dos marcadores
públicos. Ninguno de los cuatro canales dice nada nuevo. Verificado el 2026-10-11:
medido desde el punto exacto, 4999 m y 5001 m devuelven lo mismo —el borde
desapareció de ahí—; medido desde el nodo publicado, 4999 devuelve y 5001 no. Lo
mismo con el radio de cobertura.

El costo era el índice, y está resuelto sin perderlo: `st_dwithin` sobre una
expresión calculada no puede usar `idx_addresses_location`, así que la columna
intacta conserva un prefiltro con 100 m de holgura —media diagonal de una celda son
79 m como mucho, en el ecuador, donde el grado de longitud es más largo— y el punto
encajado decide después. Con 500 profesionales sintéticos: `Index Scan using
idx_addresses_location`, `Index Cond: location && _st_expand(..., 5100)`, 1,7 ms.

Queda una regla general, que vale más que el arreglo: **cuantizar lo que una
función devuelve no acota lo que un parámetro libre puede sondear.** Mientras un
predicado binario dependa de un punto exacto y el llamante controle una coordenada
continua, ese punto es recuperable, por muchos decimales que se recorten a la
salida.

---

## 2026-10-12 · HU-13: cómo nace, cómo expira y cómo se lee una solicitud inmediata

**Contexto.** La tabla `service_requests`, el disparador que congela el snapshot
de ubicación (INV-03) y el guard de ciclo de vida que ya permite la
auto-cancelación (RF-07.6) existen desde el Sprint 0. Faltaba el mecanismo de
expiración (RF-07.5) —nada poblaba ni barría `expires_at`, y no había `pg_cron`,
ni tabla de configuración, ni Edge Functions—, un camino de creación que congelara
el snapshot y fijara el vencimiento, y toda la capa de cliente.

**Decisiones.**

1. **El plazo vive en una tabla `platform_settings` de una sola fila**, no como
   constante en una función. RF-07.5 lo llama «configurable»; la lectura honesta de
   eso es un dato, no un número recompilado. La fila única la fija una clave
   primaria booleana. La comisión del Sprint 8 agregará una columna aquí en vez de
   inventar un segundo mecanismo. Valor inicial: 30 minutos.
2. **La solicitud inmediata solo nace por `create_immediate_request`, una función
   `security definer`.** Lee la dirección que el paciente eligió, congela de ella el
   snapshot (ubicación, texto, ciudad, referencia) y fija `expires_at` desde el
   plazo. Se endureció `service_requests_insert_own` a `modality <> 'IMMEDIATE'`:
   como la función de definidor omite las políticas, eso no la bloquea, pero cierra
   la inserción directa de una inmediata con una ubicación y un vencimiento que el
   cliente podría falsear. Difiere del patrón de direcciones —inserción directa con
   EWKT— porque allí la política basta para la integridad y aquí no: el snapshot y
   el plazo son del servidor. Es el mismo molde que la aceptación atómica de RF-08.5
   necesitará. El presupuesto viaja como **texto** y se castea adentro: PostgREST
   mapea un número JSON a un argumento `numeric` a través de un `double`, y el dinero
   leído de un `double` no es el que se tecleó.
3. **La expiración la escribe un job de `pg_cron` cada minuto**, no una lectura
   derivada. «Queda expirada» (RF-07.5) es una transición de estado real que el
   paciente ve, no un estado calculado. El job corre sin `auth.uid()`, que
   `guard_request_lifecycle` deja pasar por su primera rama. Solo toca las
   `IMMEDIATE` + `PUBLISHED` vencidas **sin ofertas**: una que ya recibió una oferta
   es una negociación, no una abandonada. Se descartó la expiración perezosa porque
   no deja un `EXPIRED` real, y la Edge Function porque es más piezas que el job.
4. **El inbox del profesional se endureció con `expires_at > now()`.** El barrido
   corre una vez por minuto; sin el guard de tiempo una vencida seguiría en el inbox
   hasta un minuto. El guard cierra esa ventana; el job sigue escribiendo el
   `EXPIRED` real.
5. **`my_service_requests` es una vista de definidor (`security_invoker = false`)
   cuyo `where` es la regla**, como `professional_directory`. Una vista de invocador
   aplicaría `service_types_select_all` al `join`, de modo que un tipo del catálogo
   que un administrador desactivara haría **desaparecer la solicitud propia del
   paciente** de su lista. El definidor lee el nombre del tipo por encima de esa
   política; `auth.uid()` sigue devolviendo al llamante, así que el filtro de
   propiedad es honesto. El `join` la hace no auto-actualizable, y el `revoke` nombra
   a `authenticated`, no solo a `anon` (supabase.md).

**Consecuencia.** El proyecto incorpora `pg_cron` por primera vez; si el proyecto
remoto restringe `create extension`, habilitarlo queda como paso manual del autor,
con el `cron.schedule` re-ejecutable aparte. `platform_settings` queda como el lugar
de la configuración de plataforma, que el Sprint 8 reutilizará. La creación directa
de una solicitud `IMMEDIATE` desde el cliente queda cerrada; la `SCHEDULED` sigue
abierta para que HU-16 decida su camino. Las pruebas de política de esta historia
—incluida la de escritura sobre la vista y el experimento del barrido— se corren
contra el remoto y se anotan en `plan.md`.

---

## 2026-10-13 · HU-14: el tiempo real de la bandeja es un aviso sin datos, no la fila

**Contexto.** La bandeja del profesional debe actualizarse sin que recargue
(RF-07.4). Es la primera característica en tiempo real del proyecto. Supabase
Realtime transmite filas de tabla, y la fila de `service_requests` lleva el
snapshot exacto (`location` como PostGIS, `address_text`, `reference`,
`patient_id`): entregarla por el socket a todo profesional que cubra la zona,
antes de que acepte, contradice RF-08.6 y la doctrina de privacidad de HU-11.

**Decisión.** La bandeja se lee por la RPC de definidor `immediate_inbox`, que
proyecta tipo, ciudad, descripción, presupuesto y la distancia desde la base
redondeada a 100 m, sin ubicación exacta ni identidad del paciente. El tiempo real
es un **Broadcast sin datos** desde un trigger en `service_requests` a un tema
compartido (`immediate_inbox`), con una política en `realtime.messages` que solo
deja escuchar a un profesional aprobado; el cliente re-consulta la RPC en cada
aviso.

**Razonamiento.** Se descartó Postgres Changes directo porque supabase-kt 3.8.0
—a diferencia del cliente JS— **no expone el filtro de columnas por suscripción**:
su `postgresChangeFlow` solo acepta `table` y `filter` por fila. Y la RLS de
Realtime sobre Postgres Changes se evalúa contra el registro del WAL, que la
política del inbox necesita con `location` para filtrar por cobertura; es decir, o
`location` viaja por el socket (fuga), o se quita de la publicación y el profesional
deja de recibir eventos. El Broadcast desde trigger rompe esa disyuntiva: el aviso
no lleva nada (`'{}'::jsonb`), la RPC —que ya filtra por cobertura, tipo, estado y
tiempo— decide qué se ve, y la autorización de escucha vive en `realtime.messages`,
no en las columnas. El tema es compartido (no dirigido) porque computar los
profesionales que cubren cada solicitud sería un fan-out innecesario a esta escala:
cada re-consulta ya viene filtrada, y pingear a todos cuesta una consulta barata.
La distancia se redondea a 100 m como en HU-11, aunque aquí el origen es la base
fija del profesional y no un parámetro libre, de modo que el canal de bisección de
HU-11 no aplica y el redondeo es defensa en profundidad. `realtime.messages` ya
tiene RLS habilitada por la plataforma, así que la migración solo agrega la
política (supautils lo permite a `postgres`); un `alter table ... enable rls`
fallaría por no ser dueño y abortaría la transacción.

**Consecuencia.** El proyecto usa Realtime por primera vez, con el patrón
«aviso + re-consulta» que HU-18 reutilizará para el hilo de ofertas. De paso se
corrigió una regresión de HU-13: al recrear `service_requests_select_inbox` para
el guard de tiempo, se había perdido la exclusión `patient_id <> auth.uid()`
(RN-13/INV-16); la migración de HU-14 restituye ambos guards. El toque de fila en
la bandeja queda reservado para HU-17 (ofertar); HU-14 solo muestra.

---

## 2026-10-13 · Identidad de marca: el logo se redibuja en vectores y se armoniza con el tema

**Contexto.** La aplicación seguía con el ícono de la plantilla de Android, el robot
verde: el último resto de la plantilla después de que HT-06 retirara su paleta y su
tipografía. El autor entregó el logo como una imagen JPG de 1254 px, con el nombre, una
línea cardio y la leyenda «conectando pacientes con profesionales de salud donde lo
necesiten». Pidió el ícono con el dibujo solo y un arranque animado donde la línea cardio
sea lo principal, sin la leyenda en ningún caso.

**Decisión.** El dibujo se redibuja en vectores a partir de la imagen y se publica en
la variante B, que el autor aprobó el 2026-10-13: casa y cruz en `#1A6F8F`, el `primary`
del tema, y corazón en verde menta `#22A07E`. El nombre no se compone con una fuente:
es un vector con los contornos de Inter Bold.

**Razonamiento.**

- **Redibujar y no vectorizar de forma automática.** El trazado automático de una imagen
  JPG produce contornos con ruido, y un ícono se muestra a 48 dp. Se midieron las
  posiciones sobre la imagen, se corrigió la simetría respecto del eje del techo y se dejó
  un solo grosor de trazo. Superpuesto al original, coincide. El paso de azul a verde
  donde el corazón se une con la base de la casa se conserva como un tramo corto con
  degradado.
- **Por qué la variante B y no la fiel.** El verde del original, `#34B98E`, tiene un
  contraste de 2,48:1 sobre blanco, por debajo del 3:1 que pide un gráfico. El
  `#22A07E` llega a 3,28:1. El azul se reemplazó por el `primary` del tema para que el
  arranque y las pantallas se lean como una sola cosa. En oscuro, casa y corazón pasan a
  `#7FC5DE` —el `primary` oscuro— y `#5FD3AE`, con 9,6:1 y 10:1 sobre `#0E1518`.
- **El nombre como imagen y no como texto.** Por dos razones:
  - Inter llega como fuente descargable, y en el arranque en frío puede no estar lista
    en los primeros cuadros: el nombre aparecería en la fuente de reserva y cambiaría a
    mitad de la animación.
  - Un logotipo no crece con el tamaño de fuente del sistema. Compuesto como texto, al
    200 % no cabe en 320 dp.

  Los contornos se obtuvieron dando forma al texto con HarfBuzz sobre Inter Bold, con
  su ajuste entre pares de letras. Inter tiene licencia SIL OFL, que permite convertir
  los glifos en contornos. La imagen lleva `app_name` como descripción de contenido.
- **El ícono adaptativo basta.** Con `minSdk = 26`, el ícono de `mipmap-anydpi` cubre
  todas las versiones, así que los diez `.webp` de la plantilla se eliminan. La versión
  monocroma sirve a los íconos temáticos de Android 13. El dibujo cabe en un círculo de
  radio 32 sobre el lienzo de 108, dentro de la zona segura de 66 dp.

**Consecuencia.** La fuente de verdad del dibujo es
`docs/design/brand/salud-en-casa-mark.svg`. Los vectores de `res/drawable` se generan a
partir de él: cambiar el logo es regenerarlos, no retocar rutas a mano. Los colores y las
medidas de la marca quedan en `docs/design-system.md`, sección 9. El verde de la línea
cardio entra al tema como `BrandColors.heartbeat`, porque ningún rol de Material 3 lo
lleva.

---

## 2026-10-13 · La pantalla de arranque: el sistema muestra el logo y la aplicación lo anima

**Contexto.** Desde Android 12, el sistema dibuja su propio splash al abrir una
aplicación desde el lanzador. No se puede reemplazar ni desactivar: solo admite un ícono
centrado sobre un color sólido, sin texto. El nombre y la línea cardio no pueden vivir
ahí. El autor compartió cómo lo resolvió en WhosIn: el fondo de la ventana del mismo
color que la primera pantalla, `windowDisablePreview` para que el sistema no dibuje nada,
y la animación en Compose.

**Decisión.** El sistema muestra el logo centrado sobre el fondo de la aplicación, y
`StartupScreen` lo recoge en ese mismo lugar para animarlo:

1. El logo se asienta.
2. Aparece el nombre.
3. La línea cardio se traza de izquierda a derecha.

La navegación espera ese primer trazo solo al abrir la aplicación.

**Razonamiento.**

- **Sin `windowDisablePreview`.** Desde Android 12 el sistema la ignora cuando la
  aplicación se abre desde el lanzador. En Android 8 a 11 sí se aplica, y deja el toque
  sin respuesta hasta el primer cuadro: parece que la aplicación no abrió.
- **Sin `androidx.core:core-splashscreen`.** Ningún requisito la exige, y lo que haría
  se resuelve con recursos:
  - El tema `Theme.SaludEnCasa.Starting` lleva el logo en el fondo de la ventana para
    Android 8 a 11.
  - En `values-v31` declara el mismo logo como ícono del splash del sistema.

  `MainActivity` cambia a `Theme.SaludEnCasa` antes de su primer cuadro. Sin ese cambio,
  el logo quedaría detrás de toda pantalla y asomaría cada vez que la actividad se recrea.
- **El logo no salta.** El splash de Android 12 dibuja el ícono a 288 dp y lo centra en
  la ventana. El fondo de la ventana de 8 a 11 usa la misma medida. La pantalla mide
  cuánto dista el lugar del logo del centro de la ventana y lo arranca desde ahí.
- **Que parezca un monitor.** La línea avanza a velocidad horizontal constante, no a lo
  largo del trazo: el pico se dibuja casi de golpe, como en un electrocardiograma. Tiene
  onda P, complejo QRS y onda T. Si la carga dura más que el primer trazo, el barrido
  sigue y borra justo delante de lo que dibuja. El logo late dos veces seguidas cuando la
  cabeza cruza el pico.
- **Cómo se anima.** El trazo de entrada es una animación finita sobre un `Animatable`,
  que el reloj de prueba maneja. El barrido repetido es `rememberInfiniteTransition`,
  por la regla del 2026-10-09: una animación infinita escrita a mano colgaría las
  pruebas de interfaz.
- **RNF-02 y la espera.** RNF-02 mide el arranque en frío hasta el primer cuadro, y la
  animación no lo retrasa. Lo que sí hace es retener la pantalla de arranque hasta
  1,75 s cuando la sesión se resuelve antes: es el costo de que la línea se vea completa,
  y el autor lo aprobó.
  - La espera no se repite al volver del ingreso, porque `StartupRoute.playIntro` llega
    en `false`.
  - Desaparece con «quitar animaciones», donde esperar un trazo que no se dibuja sería
    pura demora.

**Consecuencia.** La pantalla de arranque deja de ser solo un indicador de carga: es la
primera pantalla de marca. Hay tres cosas que una prueba unitaria no ve y que solo un
recorrido en emulador puede confirmar:
- que el logo no salta entre el splash y la animación;
- que el fondo de la ventana de Android 8 a 11 se ve igual que el splash del sistema;
- que la actividad recreada no muestra el logo.

---

## 2026-10-14 · La pantalla de bienvenida: continúa el arranque y solo dice lo que es cierto

**Contexto.** Con la marca terminada en HT-19, la bienvenida del 2026-09-15 quedó
desfasada:
- un «+» como ícono provisional;
- el nombre escrito dos veces;
- dos insignias con cifras fijas, «4.9 Valoración» y «40+ profesionales disponibles
  en tu zona», que el propio código anotaba como texto publicitario;
- texto justificado;
- un pie legal que parecía un enlace y no respondía.

En oscuro la pantalla no pintaba su fondo, así que la vista previa y el catálogo
la mostraban con el título casi invisible. Se presentaron tres propuestas
visuales. El autor eligió la A, con cuatro observaciones:
- el botón de Google con el mismo color en los dos modos;
- el círculo de la G simétrico a cualquier tamaño de fuente;
- botones de Términos y condiciones y de Política de privacidad;
- nada anclado al pie.

**Decisión.** La bienvenida muestra la marca del arranque, el eslogan, tres
puntos de valor que la aplicación cumple y el ingreso. Todo va en una sola
columna desplazable. La marca entra desde donde la dejó el arranque.

**Razonamiento.**

- **Sin cifras inventadas.** En una aplicación de salud, mostrar a quien entra
  por primera vez una calificación y una disponibilidad que no salen de ningún
  dato resta la confianza que el producto necesita. Los tres puntos que las
  reemplazan describen lo que ya existe:
  - la verificación documental (HU-07 a HU-09);
  - la búsqueda por cercanía (HU-11);
  - el rol doble (Sprint 2.5).
- **La entrada empieza donde terminó el arranque.**
  - **Geometría.** `settledStartupBrand` dice dónde deja el cuadro final del
    arranque cada parte de la marca. La bienvenida mide dónde quedan las suyas y
    anima la diferencia. La función vive junto a `StartupContent`, y
    `StartupBrandGeometryTest` la compara con el diseño real: si alguien mueve la
    marca del arranque sin moverla ahí, la prueba falla antes de que la marca dé
    un salto.
  - **Sin fundido.** Entre el arranque y la bienvenida se quita el fundido de la
    navegación, porque mostraría la marca dos veces.
  - **Tamaño.** La marca de la bienvenida es la del arranque al 82 %, de modo que
    la entrada solo la achica y la mueve.
- **El botón de Google en turquesa de marca en los dos modos.** El `primary`
  oscuro, `#7FC5DE`, es un celeste que desentona con la marca. `#1A6F8F` sobre
  `#0E1518` tiene 3,26:1, suficiente para un control, y el texto blanco sobre el
  botón, 5,65:1. Vive en `BrandColors` porque ningún rol de Material 3 se mantiene
  igual en los dos esquemas con ese tono.
- **`PrimaryButton` crece con su etiqueta.** Medía exactamente 56 dp. Al 200 %,
  «Continuar con Google» pasa a dos líneas, y la segunda quedaba cortada dentro
  del botón, la clase de recorte que ninguna prueba de límites ve. Ahora 56 dp es
  el mínimo. La prueba exige más de 56 dp, que es lo único que un botón de alto
  fijo no puede medir.
- **Nada anclado.** Lo pidió el autor. Con la columna centrada cuando cabe, en un
  teléfono habitual el botón queda a la vista sin desplazar. Al 200 % se llega a
  él desplazando, como a todo lo demás.
- **Términos y Privacidad son botones sin destino.** El autor los quiere en la
  pantalla aunque sus páginas todavía no existan. Quedan conectados a funciones
  vacías desde `WelcomeScreen`. Cuando la historia de esas páginas exista, solo
  falta pasarles la navegación.
- **Con la fuente al 150 % o más, el ícono de cada punto pasa arriba del texto.**
  Al costado, a 320 dp, «Profesionales» no cabe en el tercio de ancho que queda y
  se parte a mitad de palabra.

**Consecuencia.**
- **Componentes:** `PulsingHeartIcon` queda sin uso y se elimina.
  `AvailabilityDot` sigue vivo en la búsqueda.
- **Textos:** se retiran las claves de las insignias, de los dos puntos
  anteriores y del pie legal.
- **Sistema de diseño:** la sección 5 de `docs/design-system.md` describe la
  pantalla nueva.
- **Recorrido en emulador:** era necesario, porque una prueba de límites no ve el
  salto de la marca entre el arranque y la bienvenida. El autor lo hizo y lo
  confirmó el 2026-10-15: la marca no salta y el ingreso lleva donde debe.

---

## 2026-10-14 · HU-15: el solapamiento de franjas lo rechaza un trigger con OVERLAPS, no una restricción EXCLUDE

**Contexto.** La tabla `availability_slots` existe desde el Sprint 1 con
`end_time > start_time` y un único por `(professional_id, day_of_week,
start_time, end_time)`. Lo que no cubre es un cruce parcial —por ejemplo,
`10:00-12:00` y `11:00-13:00` del mismo profesional el mismo día—, que
contradice el horario declarado. HU-15 necesita que esa contradicción no
pueda persistir.

**Decisión.** Un trigger `BEFORE INSERT OR UPDATE` sobre
`availability_slots` llama a `reject_overlapping_slot()`, que usa el
operador nativo `OVERLAPS` sobre `time` y lanza `errcode = '23505'` con el
mensaje `availability_slot_overlaps`. No se agrega la extensión
`btree_gist`.

**Razonamiento.** La alternativa canónica es una restricción `EXCLUDE
USING GIST (professional_id with =, day_of_week with =, timerange with
&&)`, pero PostgreSQL no trae un `timerange` nativo y los operadores de
igualdad sobre `uuid` y `smallint` combinados con `&&` sobre un rango
exigen `btree_gist`. Agregar una extensión y crear un tipo de rango de
hora para prevenir un cruce de intervalos sencillos es un camino largo
para un problema corto: el trigger son diez líneas, usa `OVERLAPS` que ya
existe para `time`, y el código del error `23505` deja que el mapeador
del cliente —que ya traducía el único existente a la misma clase de
error— reciba ambos por el mismo canal sin que la interfaz tenga que
distinguir «duplicado exacto» de «cruce parcial». La función es
`security definer` con `search_path = ''` porque el trigger la ejecuta
en el contexto del llamante autenticado, y restringir el `search_path`
evita que una tabla con nombre colisionado en otro esquema entre al
`exists` por accidente. La verificación de ambos lados —el adyacente
`12:00-13:00` sí entra, el `11:00-13:00` sobre `10:00-12:00` no—
discrimina en lugar de solo denegar, como lo pide el proceso del
proyecto.

**Consecuencia.** La característica de disponibilidad del profesional
termina sin agregar extensiones nuevas al esquema. Si en el futuro
`availability_slots` necesita franjas que crucen la medianoche, el
operador `OVERLAPS` sobre `time` seguirá siendo insuficiente (una franja
sería dos tramos) y conviene reabrir la decisión. Por ahora el ISO de día
semanal 1-7 impone que una franja termina el mismo día.

---

## 2026-10-15 · Las pantallas de búsqueda y perfil: el tema completo, la tarjeta que se toca entera y el boliviano con su símbolo

**Contexto.** El autor pidió mejorar «Profesionales cerca» y «Perfil público» en
sus dos modos, con propuestas antes del código. Se le presentaron dos por pantalla
y una corrección común al tema, y pidió aplicar las mejoras directamente sobre
`master`. Se aplicaron las recomendadas, la A de cada pantalla. Las capturas
mostraban cuatro problemas:
- tonos lilas en fichas seleccionadas y en el avatar sin foto, en una aplicación
  sin violeta;
- los montos como «BOB 120.00», con el código ISO y decimales que nadie escribe;
- en la búsqueda, la disponibilidad como una línea suelta entre dos tarjetas, y
  un solo botón pequeño como forma de abrir la ficha;
- en la ficha, nueve líneas centradas una debajo de otra, con las cifras dentro
  de frases.

**Decisión.** El tema define todo rol que lee un componente. `formatBob` usa el
símbolo «Bs» y omite los decimales de un monto entero. La tarjeta de profesional se
toca entera y lleva la disponibilidad dentro. La ficha tiene una cabecera con
cifras, píldoras y servicios en tarjetas.

**Razonamiento.**

- **El lila venía del tema, no de las pantallas.** `lightColorScheme` y
  `darkColorScheme` completan cada rol que no se les pasa con la paleta de base de
  Material 3, que es violeta. `FilterChip` seleccionado lee `secondaryContainer`,
  los menús leen `surfaceContainer` y el avatar leía `surfaceVariant`, y ninguno
  estaba definido. Corregir cada pantalla habría dejado el defecto esperando al
  próximo componente; se definen los roles, en los dos esquemas, derivados del
  turquesa.
- **El símbolo de Bolivia, sea cual sea el idioma del teléfono.** El formateador de
  la plataforma muestra el símbolo que la configuración regional conoce para la
  moneda, y fuera de `es-BO` esa es «BOB». Se conserva el formateador, que decide
  el orden y los separadores (`.claude/rules/i18n.md`), y solo se le cambia el
  símbolo por el que Bolivia usa, «Bs», que se toma de `Currency` con `es-BO` y no
  se escribe a mano.
- **Sin decimales cuando el monto es entero.** Las tarifas son montos redondos, y
  «,00» en cada tarjeta es ruido. Un monto con centavos los conserva, porque
  quitárselos sería mostrar otro precio. Lo fija `MoneyFormatTest`.
- **La tarjeta se toca entera.** El único punto de entrada era un botón de 48 dp en
  la esquina, y el lugar natural donde tocar es el nombre. El chevrón queda como
  señal y lleva la descripción de contenido. La consecuencia en las pruebas es que
  la tarjeta pasa a ser un solo botón y su semántica se fusiona: una prueba que mide
  un texto de la tarjeta tiene que buscarlo en el árbol sin fusionar, o mide la
  tarjeta.
- **La disponibilidad dentro de la tarjeta.** Esto deroga la regla de
  `docs/design-system.md` que la quería «debajo de la tarjeta, y nunca dentro».
  Esa regla venía de una tarjeta con la foto a sangre, en la que no había lugar;
  fuera, la línea quedaba a la misma distancia de la tarjeta de arriba que de la de
  abajo.
- **La foto pasa a un avatar a la izquierda.** La columna de la foto a sangre
  usaba `fillMaxHeight` dentro de una lista perezosa, que no le da un alto que
  llenar: la columna medía lo que medían las iniciales y no el alto de la tarjeta,
  así que no llegaba a sangrar por el borde. El avatar con iniciales tiene tamaño
  propio y sirve de marcador de posición mientras la foto carga.
- **La ficha con cifras y sin cero.** La calificación, los años y las atenciones
  pasan a tres cifras en la cabecera, donde se comparan de un vistazo. Sin
  calificaciones no se dibuja el distintivo: un promedio de cero sobre ninguna
  calificación no es un mal profesional (2026-10-09). La prueba
  `aProfessionalNobodyHasRatedShowsNoScoreInsteadOfAZero` lo fija también en la
  ficha, donde hasta hoy no tenía prueba.
- **Con la fuente al 150 % o más, lo que va lado a lado se apila.** Las cifras y el
  precio de cada servicio. Es el mismo umbral de la bienvenida (2026-10-14), y por
  la misma razón: a 320 dp un tercio del ancho no sostiene una etiqueta de dos
  palabras al 200 %.
- **Textos.** El título pasa a «Perfil del profesional», porque quien lo lee es el
  paciente y «público» habla desde el punto de vista del dueño. «Disponible para
  atención inmediata» pasa a «Disponible ahora», el mismo texto de la búsqueda. La
  duración se dice en horas cuando pasa de 60 minutos.

**Consecuencia.**
- **Tema:** todo rol nuevo que lea un componente se define en los dos esquemas en
  `SaludEnCasaTheme.kt`, y su contraste se anota en `docs/design-system.md`,
  sección 1. `StatusColors` gana el contenedor positivo y su texto.
- **Componentes:** `ProfessionalCard` cambia su firma: `onClick` para la tarjeta,
  `availableNowText` y `openContentDescription`, y deja de recibir un icono de
  acción. `AvailabilityPill` es nuevo. `ProfileAvatar` acepta un nombre para
  dibujar las iniciales.
- **Textos:** se retiran las tres pluralizaciones de la ficha que decían la cifra y
  su etiqueta en una sola frase; las cifras nuevas separan el número de la
  etiqueta.
- **Previsualizaciones:** las de las dos pantallas en claro, en oscuro y al 200 %
  las abrió el autor y se ven correctas; lo confirmó el 2026-10-15. El recorte
  dentro de una píldora o de una columna de cifras no lo ve ninguna prueba, así
  que mirarlas era la única vía.

---

## 2026-10-15 · HU-16: las horas que se pueden agendar las calcula una sola función del motor

**Contexto.** RF-07.3 pide una solicitud agendada «dentro de la disponibilidad
declarada». Esta validación quedó como deuda el 2026-09-12, porque comparar un
horario semanal con una fecha concreta exige decidir la zona horaria y qué
significa «dentro». Hasta hoy el cliente podía insertar una solicitud `SCHEDULED`
directamente, y la política solo comprobaba quién era el paciente. El autor
decidió en la planificación:
- crear la solicitud por una función de servidor;
- que la atención completa, con su duración estimada, quepa en una franja;
- no reservar el horario al solicitar;
- exigir que la dirección esté dentro de la cobertura del profesional;
- ofrecer hasta 14 días, en pasos de 30 minutos, con 2 horas de anticipación
  mínima;
- ofrecer solo los servicios que el profesional declaró;
- vencer la solicitud a la hora de la cita;
- usar una sola bandeja, con una insignia para la agendada.

**Decisión.** `bookable_start_times(profesional, servicio)` es el único lugar donde
vive la regla. La pantalla dibuja lo que devuelve, y `create_scheduled_request`
acepta una hora solo si esa misma función la lista.

**Razonamiento.**

- **Una regla, una copia.** Se comparó con calcular las horas en Kotlin a partir de
  las franjas y repetir la regla en SQL. Esa variante daba pruebas JVM de los bordes,
  pero a cambio de dos copias que hay que mantener alineadas, y además de depender
  del reloj del teléfono. Con la función, el servidor decide con su propio reloj y
  la pantalla no puede ofrecer algo que la creación rechace salvo que el tiempo pase
  entre las dos. Los bordes (las 2 h, el día 14, la grilla desde las 9:15, el final
  de la franja) se prueban con experimentos SQL contra el remoto, anotados en
  `plan.md`.
- **La zona es siempre `America/La_Paz`.** Las franjas son horas de reloj sin zona,
  declaradas por alguien que atiende en Bolivia. Bolivia no tiene horario de verano.
  Usar la zona del teléfono correría la cita de día en un emulador en UTC o en un
  teléfono configurado en otro país. El cliente solo usa la zona para mostrar una
  `scheduled_at` ya guardada; la función le entrega también la fecha y la hora
  locales de cada inicio, así que la pantalla no convierte nada.
- **La atención completa cabe en una sola franja.** Una franja de 9:00 a 12:00 y un
  servicio de 60 minutos dan como última hora las 11:00. Dos franjas contiguas no se
  suman: es una limitación del producto, no un defecto, y se resuelve declarando una
  sola franja.
- **Pedir no es reservar.** Dos pacientes pueden pedir la misma hora. Ocultarla
  exigiría leer solicitudes de terceros y permitiría bloquear la agenda de un
  profesional con pedidos que no se concretan. El choque se resuelve al aceptar una
  oferta, en HU-19.
- **La cobertura se decide contra la base redondeada.** El paciente elige la
  dirección y puede guardarla en cualquier punto. Si «fuera de cobertura» se
  decidiera contra la base exacta, esa respuesta sería el canal de bisección que el
  2026-10-11 se cerró en la búsqueda. Se decide contra el punto que el mapa ya
  publica. El experimento lo distingue con dos direcciones a menos de 31 m de
  diferencia.
- **Ninguna solicitud se escribe directo.** Con las dos modalidades creadas por
  función, se elimina `service_requests_insert_own`.
- **Ninguna solicitud se reescribe después de creada, salvo para cancelarla.**
  `service_requests_update_own` dejaba cambiar `scheduled_at` después de crear la
  solicitud, lo que anulaba toda la validación, y el mismo hueco existía para
  `expires_at` en las inmediatas. Se revoca `UPDATE` sobre la tabla y se concede
  solo sobre `status`, como se hizo con `messages` el 2026-09-12.
- **Vence a la hora de la cita.** `expires_at` es la propia `scheduled_at`, y el
  barrido la marca `EXPIRED` aunque tenga ofertas: una negociación que pasó la hora
  ya no tiene nada que acordar.
- **Una sola bandeja.** `immediate_inbox` se reemplaza por `request_inbox`, porque
  su tipo de retorno crece y su nombre ya no describe lo que devuelve. La rama
  agendada se elige por destinatario y no por cobertura, con la misma proyección:
  sin la ubicación exacta ni la identidad del paciente.

**Consecuencia.**
- **Exposición conocida.** `service_requests_select_addressee` sigue dejando al
  profesional destinatario leer la fila completa por la API, incluida la dirección
  exacta, antes de que se acepte nada. No se retira ahora porque
  `request_offers_insert_participants` la necesita para encontrar la fila. HU-17
  debe llevar esa lectura a una función de definidor y retirar la política.
- **Para HU-17.** La política de ofertas exige `professional_covers` también para
  la agendada, que se decide contra la base exacta. Entre la base exacta y la
  redondeada caben unos 80 m en los que una solicitud creada podría no admitir
  oferta. HU-17 debe decidir la rama agendada por `professional_id`.
- **Para HU-19.** La aceptación debe rechazar un choque de horario con otra atención
  ya acordada del mismo profesional, y cerrar las ofertas `PROPOSED` de una
  solicitud que venció.
- **Nombres desfasados.** El tema `immediate_inbox`, la función
  `notify_immediate_inbox` y el job `expire_immediate_requests` ahora también
  cubren las agendadas. Renombrarlos toca el cliente y el job, y se deja para cuando
  haga falta tocarlos por otra razón.
- **Aviso compartido.** Una solicitud agendada avisa a todos los profesionales
  aprobados, aunque va dirigida a uno. El aviso no lleva datos, así que solo cuesta
  una consulta. Si algún día pesa, el remedio es un tema por profesional.
- **Corrección de HU-15.** `findMySlots` no filtraba por `professional_id`. Las dos
  políticas de lectura de `availability_slots` se suman, así que «Mi
  disponibilidad» mezclaba las franjas de todo profesional aprobado. La revisión del
  pull request #7 lo señaló y se descartó por error. Ahora el filtro va explícito.
  Es la misma trampa que el catálogo documenta para `professional_services`.

## 2026-10-15 · La franja horaria se declara en la pantalla, y el día se lee en español

**Contexto.** El autor usó «Mi disponibilidad» y encontró dos cosas. La primera: el
alta de una franja abría un diálogo con **dos** `TimePicker` de Material 3, uno
para el inicio y otro para el fin, apilados dentro del mismo cuadro. Dos relojes
de esfera superpuestos en una ventana modal es la forma menos amable de decir
«de nueve a doce», y son además dos controles que el propio producto ya había
resuelto de otra manera en HU-16. La segunda: los nombres de los días salían en
inglés.

**Decisión.** El diálogo de alta desaparece. Cada día del listado lleva su propio
editor, que se abre en el mismo sitio donde está el botón «Agregar franja» de ese
día, y las dos horas se eligen con la fila de píldoras que el sistema de diseño ya
define para el carrusel de fecha y hora. El nombre del día pasa a ser un recurso
de cadenas.

**Razonamiento.**

- **El día deja de ser un dato que se elige.** En el diálogo había que volver a
  elegirlo con una fila de fichas circulares, aunque se hubiera llegado ahí desde
  el botón de un día concreto. El editor pertenece al día bajo el que aparece, de
  modo que el dato no se puede equivocar y la pantalla pierde un control entero.
- **Las horas se eligen con el control que el producto ya aprobó.** HU-16 presenta
  las horas agendables como píldoras en una fila que se detiene en cada una, con el
  rótulo Mañana, Tarde o Noche desplazándose junto a ellas; el autor aprobó esa
  forma. Un `TimePicker` de esfera es más preciso de lo que el dominio necesita:
  una franja se declara en medias horas, que es además el paso con el que
  `bookable_start_times` recorre la franja. La fila comparte componente con la
  pantalla de agendar —`TimeChipRow` en `ui/components/`— para que las dos no se
  separen, y `PartOfDay` baja a `core/vo/` porque ya no es de la característica de
  solicitudes.
- **El fin sigue al inicio en vez de esperar al rechazo.** La fila de «Hasta» solo
  ofrece horas posteriores al inicio elegido, y mover el inicio más allá del fin
  arrastra el fin media hora por delante. La regla `end_time > start_time` sigue
  estando en el motor y en el caso de uso; lo que cambia es que la pantalla ya no
  deja componer el error. `SlotTimesTest` y
  `aStartMovedPastTheEndCarriesTheEndWithIt` lo fijan.
- **El día se lee de los recursos y no del calendario de la plataforma.** La
  aplicación está en español cualquiera sea el idioma del teléfono: `values/` es
  español y `values-es/` también. `DayOfWeek.getDisplayName` sigue al teléfono, así
  que en un teléfono en inglés los siete títulos salían «Monday», «Tuesday», dentro
  de una pantalla por lo demás en español. Un día de la semana es el valor de un
  enumerado, y `.claude/rules/i18n.md` dice que la presentación de un enumerado se
  traduce con una clave de recurso. La prueba
  `theDayNameIsTheSpanishOneFromTheResources` lo sostiene: Robolectric corre en
  inglés, de modo que volver al calendario de la plataforma la pone en rojo.
- **El diálogo de eliminar se queda.** Borrar una franja es destructivo y el icono
  de la papelera está a un toque de distancia en cada fila. Confirmarlo cuesta un
  toque y evita perder una franja declarada; no es el caso del alta, donde el
  diálogo solo estorbaba.

**Consecuencia.**
- `AvailabilityUiState.Content` deja de llevar un `SlotDialog` con dos variantes y
  pasa a llevar un `SlotDraft` y la franja por eliminar, que son dos cosas
  independientes y pueden describirse por separado.
- Se retiran las claves `availability_add_dialog_title` y `availability_day_label`;
  `schedule_part_*` pasa a `common_part_*`, porque las tres las usan ahora dos
  pantallas.
- **La hora sigue siendo de la plataforma, pero de 0 a 24.** Se le presentó al autor
  que en un teléfono en inglés se leía «9:00 AM» dentro de una pantalla en español.
  Eligió conservar el formateador de la plataforma con la configuración regional
  activa y fijar el reloj de 24 horas; ver la entrada siguiente.
- La pantalla pinta su propio fondo, como la bienvenida (2026-10-14), de modo que
  su previsualización oscura se ve como el teléfono.

---

## 2026-10-15 · La hora se lee de 0 a 24, aunque el teléfono prefiera AM/PM

**Contexto.** Al corregir «Mi disponibilidad» quedó a la vista que las horas
siguen el idioma del teléfono: en uno en inglés, una franja se leía «9:00 AM –
12:00 PM» dentro de una pantalla que por lo demás está en español, y lo mismo
pasaba con la hora de una cita en la pantalla de agendar. Se le presentaron al
autor las dos salidas: dejarlo como manda `.claude/rules/i18n.md` —el formateador
de la plataforma con la configuración regional activa— o fijar todo a `es-BO`,
como ya se hizo con el símbolo del boliviano el 2026-10-15.

**Decisión.** Se conserva el formateador de la plataforma y la configuración
regional del teléfono, que es lo que decide el separador y el orden, y se fija
solo el **ciclo del reloj**: la hora va de 0 a 24 siempre.

**Razonamiento.**

- **Lo que estorbaba no era la región, era el ciclo.** El orden y los separadores
  de una hora apenas cambian entre configuraciones regionales; lo que cambia, y lo
  que se leía mal, es el «AM/PM». Fijar la configuración regional entera a `es-BO`
  habría resuelto el síntoma arrastrando una decisión mucho mayor, y habría
  contradicho la regla de i18n en todas las fechas, no solo en las horas.
- **El cambio es de una letra, y es la que ICU reserva para esto.** El esqueleto
  pasa de `j` —«la hora que prefiera esta configuración regional»— a `H`, que es la
  de 0 a 24. El patrón lo sigue generando `DateFormat.getBestDateTimePattern`, así
  que el separador y el orden los sigue poniendo la plataforma.
- **Es lo que se lee en Bolivia**, y el público de la aplicación incluye adultos
  mayores: «14:00» no se confunde con «2:00», y una franja de atención declarada
  con AM/PM es un error caro para el profesional que la publica.
- **Alcance.** Toca `formatTime` y `formatAppointment`, de modo que cae sobre las
  franjas de disponibilidad, el carrusel de horas agendables y la hora de la cita
  en la bandeja y en el historial de solicitudes. Las fechas no cambian.

**Consecuencia.**
- `.claude/rules/i18n.md` anota la excepción en su tabla de formatos: la hora lleva
  `H` y nunca `j`.
- `AppointmentFormatTest.theHourIsTheTwentyFourHourOneWhateverTheDeviceLocale` y
  `theAppointmentCarriesTheSameTwentyFourHourClock` lo sostienen en inglés y en
  español; volver a `j` las pone en rojo, y se comprobó mutando el código.
- Las pruebas de interfaz comparan contra `formatTime`, así que siguen valiendo sin
  tocarlas: afirman lo que la pantalla muestre, no un texto escrito a mano.

---

## 2026-10-15 · Notificaciones push: a quién, con qué y cuándo

**Contexto.** Al cerrar el Sprint 5 el autor preguntó si las notificaciones push
para el profesional debían haber llegado con HU-13 y HU-16. No: el plan las tenía
en HU-20, en el Sprint 6, y el Sprint 5 cumplió lo que pedía, que es el tiempo real
**con la bandeja abierta**. Pero la revisión encontró dos huecos en el plan:

- **La cita agendada no avisaba a nadie.** RF-09.4 hablaba solo de la solicitud
  inmediata, y la lista de RF-09.5 no incluía la cita. El profesional se enteraba de
  una cita dirigida a él únicamente abriendo la bandeja.
- **HU-20 declaraba RF-09.5 sin ningún criterio que lo cubriera.** Al cerrarla, el
  requisito habría quedado como cumplido sin estarlo, y tres de sus cuatro eventos
  ni siquiera existen hasta el Sprint 7.

El autor pidió además notificaciones push donde convenga, para el paciente y para
el profesional.

**Decisión.** Las notificaciones se reparten por evento, cada una en la historia
donde nace ese evento, y HU-20 construye el canal y va primero en el Sprint 6.
RF-09 pasa de cinco a trece requisitos. FA-11 entra en el alcance como HU-37.

| Evento | Recibe | Historia |
|---|---|---|
| Solicitud inmediata en radio | Profesional | HU-20 |
| Cita agendada | Profesional destinatario | HU-20 |
| Cita cancelada por el paciente | Profesional destinatario | HU-20 |
| Solicitud vencida sin acuerdo | Paciente | HU-20 |
| Oferta recibida | Paciente | HU-17 |
| Contraoferta recibida | La contraparte | HU-18 |
| Oferta aceptada | La contraparte | HU-19 |
| Mensaje nuevo | La contraparte | HU-21 |
| Llegada y atención completada | Paciente | HU-23 |
| Atención cancelada | La contraparte | HU-24 |
| Paciente confirmó el pago | Profesional | HU-25 |
| Pago en disputa | Paciente | HU-26 |
| Disputa resuelta | Ambos | HU-28 |
| Veredicto de un documento | Quien lo subió | HU-37 |
| Profesional verificado | Profesional | HU-37 |

**Razonamiento.**

- **Por qué estos eventos y no otros.** Se notifica lo que exige que la persona
  actúe o lo que cambia algo ya acordado con ella. Por eso entra la cancelación de
  una cita (el profesional había reservado ese tiempo), y por eso no entran una
  calificación recibida ni una oferta ajena aceptada sobre la misma solicitud: la
  primera no pide nada y la segunda ya desaparece de la bandeja. El recordatorio
  previo a una cita sí sería útil, pero exige decidir la anticipación y un trabajo
  programado, así que queda como FA-14.
- **Cada aviso, en la historia de su evento.** Un evento que no existe no se puede
  notificar. Concentrar los quince en HU-20 la habría obligado a esperar al
  Sprint 8, o a cerrarla con criterios imposibles de verificar, que es exactamente
  lo que le pasaba a RF-09.5.
- **Ningún texto escrito por un usuario en la notificación (RF-09.10).** La
  conversación guarda el detalle de la atención (RF-09.3) y la descripción de una
  solicitud suele decir qué le pasa al paciente. Un aviso pasa por los servidores
  de Google y se lee en la pantalla bloqueada de un teléfono que en muchas casas es
  compartido. INV-12 impide al administrador leer los mensajes, y sería
  incoherente mostrárselos a quien tenga el teléfono en la mano. La misma regla
  alcanza a los motivos de cancelación y de rechazo: también son texto libre.
- **Mensajes de datos, no de notificación.** Si el servidor escribiera el texto,
  tendría que elegir un idioma, y la regla de i18n exige que todo texto visible
  salga de los recursos. El servidor envía el tipo de evento y los
  identificadores, y el teléfono compone el texto en su idioma. De paso, eso hace
  cumplir RF-09.10 por construcción: no hay campo de texto libre que llenar.
- **Por rol que se tiene, no por rol activo (RF-09.11).** Es lo que dice INV-15:
  nada decide por el rol activo. Y el propósito de HU-20 es no perder
  oportunidades por no estar mirando, lo que incluye estar mirando como paciente.
  Quien no quiere avisos de profesional apaga su disponibilidad inmediata, o el
  canal en el sistema. Al tocar el aviso se activa el rol que corresponde, porque
  la pantalla de destino solo existe en ese rol.
- **Los destinatarios los decide el motor, con la regla de la bandeja.** Si la
  función de servidor calculara a quién avisar, habría dos copias de la regla de
  `request_inbox`, y la segunda podría avisar a quien no puede ver la solicitud, o
  al propio paciente con doble rol (INV-16). Además, INV-08 prohíbe filtrar
  distancias fuera del motor.
- **El identificador de dispositivo se registra por función de definidor.**
  `device_tokens.token` es único y la política solo deja ver las filas propias. En
  un teléfono compartido, la segunda cuenta chocaría contra la fila invisible de la
  primera y los avisos de la primera seguirían llegando a ese teléfono.
- **Costo.** Cloud Messaging no cobra por mensaje, y el plan gratuito de funciones
  de servidor de Supabase cubre con holgura el volumen de la validación del
  Sprint 10. RNF-10 no cambia.

**Consecuencia.**

- `docs/requirements.md`: RF-09.4 y RF-09.5 reescritos, RF-09.6 a RF-09.13
  nuevos; FA-11 incorporado; FA-14 y FA-15 nuevos.
- `plan.md`: HU-20 pasa de 5 a 8 puntos, va primero en el Sprint 6 y el sprint
  sube de 26 a 29 puntos. HU-37 (3 puntos) entra al final del Sprint 7, que sube de
  23 a 26. HU-17, HU-18, HU-19, HU-21, HU-23, HU-24, HU-25, HU-26 y HU-28 ganan un
  criterio cada una, sin cambiar sus puntos: conectan un evento al canal y no
  construyen nada propio. La retrospectiva del Sprint 6 dirá si esa estimación
  aguanta.
- HU-20 es la primera función de servidor del proyecto. La cuenta de servicio de
  Firebase recibe el mismo trato que la clave de servicio de Supabase (INV-14).
- Solo HU-20 exige dispositivo físico. Las historias que después suman un evento
  verifican destinatarios y contenido con experimentos y pruebas.
- `.claude/rules/testing.md` gana la sección «Notificaciones», con cuatro pruebas
  obligatorias.
- El mecanismo concreto de disparo desde el motor hacia la función de servidor no
  se decide aquí: se decide al planificar HU-20 y se registra en su propia entrada.

---

## 2026-10-16 · HU-20: el motor decide y encola, la función de servidor solo entrega

**Contexto.** La entrada del 2026-10-15 dejó para la planificación de HU-20 cómo
pasa un evento del motor a la función de servidor que habla con Cloud Messaging.
Las condiciones ya estaban fijadas: los destinatarios los decide el motor con la
regla de la bandeja (INV-08), el aviso no lleva texto escrito por un usuario
(RF-09.10), y HU-19 exige que una aceptación revertida no notifique a nadie.

**Decisión.** Un trigger `after` en `service_requests` arma el cuerpo completo
—evento, identificadores y la lista de destinatarios con sus dispositivos— y lo
encola con `net.http_post` de `pg_net` hacia la función `send-push`, que solo
autentica, firma y entrega. El autor la eligió el 2026-10-16 entre tres opciones.

**Razonamiento.**

- **`pg_net` encola dentro de la transacción.** La petición es una fila en
  `net.http_request_queue` que un proceso aparte despacha después del `commit`. Un
  `rollback` la borra junto con todo lo demás, de modo que «una aceptación fallida
  no notifica» se cumple por construcción y no por disciplina. Se descartó una
  tabla de salida barrida por `pg_cron` porque el aviso tardaría hasta un minuto,
  mucho para una solicitud inmediata que vence en treinta, y porque agrega una
  tabla con su política que ningún requisito pide. Se descartaron los Database
  Webhooks del panel porque envían la fila entera —ubicación exacta, dirección,
  identidad del paciente— y obligan a la función a decidir los destinatarios: dos
  copias de la regla y una fuga.
- **El cuerpo lo arma una función aparte, `request_push_body`.** El trigger solo
  elige el evento, lee los secretos y encola. Así los experimentos verifican
  destinatarios y contenido sin secretos y sin enviar nada, y el experimento de
  extremo a extremo lee la fila que quedó en la cola.
- **Una sola copia de la regla de cobertura.** `professional_covers` estaba atada a
  `auth.uid()` y el trigger necesita preguntar por otros profesionales. Su cuerpo
  pasó a `professional_covers_for(p_professional_id, ...)`, que **ningún cliente
  puede ejecutar**: con un profesional y un punto libres sería el oráculo de
  bisección sobre la base exacta del 2026-10-11. `professional_covers` conserva su
  firma y su respuesta y delega con `auth.uid()`; pasó a `security definer` porque
  una función de invocador no puede llamar a otra que el invocador no puede
  ejecutar. Las tres tablas que lee eran de lectura propia, así que la respuesta
  para el mismo llamante no cambia, y las dos políticas que la usan tampoco.
- **`available_now` solo en el aviso de la inmediata.** Los destinatarios son la
  bandeja menos quien apagó su disponibilidad: es la forma de no recibir avisos de
  profesional sin perder la bandeja (entrada del 2026-10-15). La cita agendada va a
  su destinatario si sigue en `professional_directory`; su cancelación le llega
  siempre, verificado o no, porque había reservado ese tiempo.
- **Un aviso nunca tumba la transacción del negocio.** El trigger atrapa cualquier
  error y lo deja como `warning`. Sin Vault configurado —un `db reset` local— no
  hace nada. Perder un aviso es recuperable: la bandeja y «Mis solicitudes» siguen
  diciendo la verdad. Perder la solicitud no lo es.
- **El secreto compartido vive en Vault y en los secretos de la función.** La
  función se despliega con `verify_jwt = false` y compara la cabecera
  `x-webhook-secret` en tiempo constante. La cuenta de servicio de Firebase está
  solo en los secretos de la función (INV-14). La clave de servicio de Supabase la
  provee la plataforma a la función y se usa solo para borrar los dispositivos que
  Cloud Messaging declara dados de baja.
- **La función filtra claves por lista permitida.** Si un cambio futuro del SQL
  agregara un campo de texto libre al cuerpo, no llegaría al teléfono. Es la
  segunda línea de RF-09.10; la primera es que el SQL nunca lo pone.
- **Firma con WebCrypto, sin dependencias.** Firmar un JWT RS256 y canjearlo por
  un token OAuth son treinta líneas; una biblioteca de Google para eso es peso y
  cadena de suministro en la primera función del proyecto.

**Consecuencia.** El proyecto incorpora `pg_net`, Vault y su primera función de
servidor. Toda historia que agregue un evento —HU-17, HU-18, HU-19, HU-21, HU-23 a
HU-26, HU-28 y HU-37— lo agrega en `request_push_body` o en una función hermana,
en su trigger y en el teléfono; la función de servidor solo cambia si aparece una
clave nueva en la lista permitida. `pg_net` no reintenta: un envío fallido se
pierde y su respuesta queda un tiempo en `net._http_response`. Los secretos se
cargan a mano, con el procedimiento de `README.md`, y nunca se versionan.

---

## 2026-10-16 · HU-20: el teléfono se identifica por su instalación, y el aviso se abre en la bandeja

**Contexto.** El cliente nunca había registrado un dispositivo. Faltaba decidir con
qué identificador, cómo se cede en un teléfono compartido, qué se ve en la
pantalla bloqueada, cuándo se pide el permiso y adónde lleva el aviso cuando
todavía no existe una pantalla de la solicitud.

**Decisiones.**

1. **El identificador es el ID de instalación de Firebase (FID).**
   `firebase-messaging` 25.1.0 deprecó `getToken`, `onNewToken` y `deleteToken`, y
   avisa que el campo `token` del envío se retirará. La versión que trae el BOM del
   proyecto (25.1.3) registra por FID con la meta-data
   `firebase_messaging_installation_id_enabled`, `register()`, `onRegistered` y
   `unregister()`. El bytecode de 25.1.3 confirma que `register()` vuelve a
   entregar el FID en `onRegistered` aunque ya esté en caché, así que llamarlo al
   llegar a la pantalla principal basta para que la cuenta que acaba de ingresar
   lo reclame. La columna `device_tokens.token` guarda el FID y no se renombra.
2. **El dispositivo se escribe solo por `register_my_device` y
   `unregister_my_device`.** El FID es único y la política solo deja ver las filas
   propias, así que la segunda cuenta de un teléfono compartido chocaba contra una
   fila invisible. La función de definidor la reasigna a quien ingresó último
   (RF-09.12). Se retiraron las políticas y los permisos de escritura directa: de
   paso, el error de unicidad de una inserción directa delataba que un FID ajeno
   existe.
3. **El cierre de sesión retira el dispositivo antes de cerrar la sesión.** Sin
   sesión no hay JWT para llamar a la función. Después se llama a `unregister()`
   aunque la llamada haya fallado sin conexión: el FID dado de baja hace que Cloud
   Messaging responda que ya no existe, y la función borra la fila. También se
   retiran los avisos que siguen en la bandeja del sistema: la persona que tome el
   teléfono después los leería ahí. Si el servidor rechaza el cierre de sesión y
   la persona sigue dentro, el teléfono se vuelve a registrar.
4. **Segunda barrera en el teléfono.** El aviso lleva el identificador de su
   destinatario. El teléfono no muestra nada si no hay sesión o si la sesión es de
   otra cuenta. Cubre el cierre de sesión sin conexión, que el servidor no se
   entera, y la ventana entre el ingreso de una cuenta y su registro.
5. **En la pantalla bloqueada se ve una versión reservada.** Con el teléfono
   bloqueado el aviso dice solo qué pasó —«Nueva solicitud cerca», «Tu solicitud
   venció»— y el tipo de servicio aparece al desbloquear. El tipo puede delatar qué
   le pasa al paciente, que es lo que la entrada del 2026-10-15 quiso proteger.
6. **El permiso se pide cuando hace falta, con explicación previa.** Al
   profesional, la primera vez que abre la bandeja; al paciente, al volver de
   publicar o agendar. Si responde «Ahora no» o niega el permiso, la aplicación no
   vuelve a preguntar, y la bandeja y «Mis solicitudes» funcionan igual (RF-09.13).
7. **Un solo canal, «Solicitudes».** Cada historia crea el canal de su evento,
   igual que cada una conecta su evento. Un canal que no envía nada sería un
   interruptor en los ajustes del sistema que no hace nada. El catálogo de canales
   vive en un solo enumerado.
8. **Tocar el aviso abre la bandeja con la fila resaltada.** No existe todavía una
   pantalla de la solicitud: la construye HU-17, y entonces el aviso pasará a
   abrirla. Si la solicitud ya no está —la tomó otro, venció, se canceló—, la
   bandeja lo dice. La cancelación de una cita abre la bandeja sin resaltar nada,
   porque una cancelada nunca está ahí. El vencimiento abre «Mis solicitudes». Si
   el aviso es del rol que no está activo, primero se activa ese rol (RF-09.11).
   La cuenta se reconstruye debajo del destino, porque lee el rol activo una sola
   vez y quedaría mostrando el anterior. La búsqueda de la fila lee hasta cinco
   páginas (RNF-08), porque un toque tardío puede apuntar más abajo de la
   primera.

9. **La función de servidor poda un dispositivo solo ante `UNREGISTERED`.** Un
   `project_id` equivocado también responde 404, y podar por el código de estado
   borraría todos los dispositivos con el primer envío.

**Consecuencia.** La sesión arranca el registro y el cierre de sesión lo detiene;
el servicio de mensajería solo guarda el FID que recibe y lo sube. El tag de cada
aviso es su solicitud, de modo que el aviso siguiente de la misma solicitud
reemplaza al anterior. `InboxRoute` y `MyRequestsRoute` ganan un argumento cada
una.

---

## 2026-10-18 · HT-22: los servicios de Google se rehacen en un proyecto con dos dueños

**Contexto.** El proyecto de Google Cloud `salud-en-casa-508102` tenía un único
propietario, `salud.en.casa.73@gmail.com`. Desde el 2026-10-16 esa cuenta quedó
atrapada en la verificación en dos pasos, sin vía de recuperación que funcione, y
ninguna otra cuenta tiene acceso al proyecto. De ese proyecto dependen:

- Firebase, con Crashlytics, Cloud Messaging y App Distribution;
- los clientes OAuth del ingreso con Google;
- la clave de Maps.

HU-20 necesita una clave de cuenta de servicio que solo se genera desde la consola.
Lo que ya está desplegado sigue funcionando, pero nada se puede cambiar.

**Decisión.** Todo lo que el proyecto usa de Google se configura de cero en un
proyecto nuevo, creado con una cuenta accesible y con **dos propietarios** desde el
primer día. El autor lo eligió el 2026-10-18 frente a dos alternativas: migrar solo
Firebase o esperar la recuperación.

**Razonamiento.**

- **Migrar solo Firebase dejaba una trampa para el Sprint 10.** El ingreso con
  Google y Maps quedarían en un proyecto que nadie puede modificar. Publicar exige
  registrar la huella de la clave de publicación en el cliente OAuth Android, y
  eso sería imposible justo antes de la validación con usuarios. Además, la
  facturación de Maps quedaría en una cuenta que nadie ve.
- **Esperar no tiene plazo.** Para cuentas personales de Gmail, el flujo de
  recuperación es la única vía y su resultado no depende del proyecto.
- **La huella de depuración no puede reutilizarse.** Google exige que cada
  combinación de paquete y huella SHA-1 de un cliente OAuth sea única entre todos
  los proyectos, y la huella actual está registrada en el proyecto bloqueado.
  Por eso la compilación de depuración pasa a firmarse con una clave propia del
  proyecto, fuera del repositorio, que `local.properties` declara en
  `DEBUG_KEYSTORE_FILE`. Sin esa propiedad, como en integración continua, se firma
  con la clave de siempre. La clave de subida para publicar se genera en la misma
  migración, para que HT-10 no encuentre el mismo bloqueo.
- **El `applicationId` no cambia.** `bo.saludencasa.app` se registra en el
  proyecto nuevo; lo que cambia son las huellas.
- **El ingreso migra sin corte.** Supabase acepta varios identificadores de
  cliente separados por coma, con el web primero. Durante la transición acepta el
  nuevo y el viejo; el viejo se retira cuando todo dispositivo de prueba tenga la
  compilación nueva. Las cuentas existentes se conservan porque Supabase
  identifica a cada persona por el identificador estable de su cuenta de Google y
  vincula por correo verificado. Igual se comprueba midiendo, antes de retirar el
  identificador viejo: el número de usuarios no debe subir y cada cuenta conserva
  sus roles.
- **La pantalla de consentimiento pasa a producción.** El proyecto viejo estaba en
  modo de prueba, donde solo ingresan los usuarios de una lista. Con los permisos
  básicos (`openid`, `email`, `profile`) y sin logotipo, publicarla no exige la
  verificación de Google, y la validación del Sprint 10 tiene usuarios que no
  estarían en ninguna lista.
- **Nunca más un solo dueño.** Dos cuentas propietarias del proyecto y
  administradoras de la facturación, cada una con verificación en dos pasos por
  al menos tres vías: app autenticadora, llave de acceso y códigos de respaldo
  guardados en el gestor de contraseñas. Las mismas medidas se aplican a Supabase
  y a GitHub. Al cerrar cada sprint se comprueba que las dos cuentas entran.

**Consecuencia.**

- El proyecto `salud-en-casa-508102` queda huérfano. Sus clientes, su clave de Maps
  y su registro de la aplicación siguen activos, pero ya nada nuevo los usa. Si
  algún día se recupera la cuenta, se eliminan.
- Crashlytics empieza su historial de cero. Lo verificado en HT-08 sigue escrito en
  `plan.md`.
- Para instalar la compilación nueva hay que desinstalar la anterior en cada
  dispositivo, porque cambió la firma. Eso solo borra la sesión guardada.
- HU-20 se completa con la cuenta de servicio del proyecto nuevo.
- El procedimiento completo se le entregó al autor fuera del repositorio. En
  `plan.md` constan los pasos y su verificación, nunca los secretos.

---

---

## 2026-10-23 · HT-23: el mapa es para pedir atención ahora y la lista para agendar

**Contexto.** El autor revisó el flujo del paciente al terminar HU-20. El mapa con
el radar, construido en HU-11 para buscar profesionales, terminaba en la ficha y en
«Agendar cita»: agendar costaba cinco pantallas y unos siete toques. La solicitud
inmediata, en cambio, se publicaba desde un formulario que no mostraba a nadie, y
después la aplicación saltaba a «Mis solicitudes». El mapa le respondía a la
pregunta de quien agenda, «¿quién hay cerca?», cuando quien agenda pregunta «¿con
quién?», y quien tiene una urgencia, que sí pregunta quién está cerca ahora, no lo
veía.

**Decisión.** El mapa con el radar pasa a ser la pantalla de la atención inmediata,
y la búsqueda para agendar queda en lista. El autor decidió cuatro puntos:

1. «Atención ahora» es una sola pantalla: arriba el mapa, debajo el formulario y
   «Pedir atención» fijo al pie. Al publicar, la misma pantalla pasa a «Buscando
   profesional». Se descartó la hoja inferior arrastrable, porque al 200 % de
   fuente y en 320 dp el formulario no cabe en ella. Se descartó también conservar
   el formulario aparte, porque deja las mismas dos pantallas.
2. «Agendar una cita» es una lista. Cada tarjeta lleva «Agendar», que abre la
   pantalla de agendar con el servicio del filtro ya elegido, y tocar la tarjeta
   sigue abriendo la ficha. Se descartó meter el agendamiento dentro de la ficha:
   ahorra una pantalla más, pero reescribe las dos pantallas más grandes del
   proyecto, y la lista con la acción directa ya logra el ahorro mayor.
3. El inicio del paciente muestra primero dos tarjetas: «Atención ahora» y «Agendar
   una cita». Se descartó la barra de navegación inferior: toca la navegación de los
   tres roles y no la pide ningún requisito.
4. Quien tiene una inmediata activa y vuelve a «Atención ahora» ve esa solicitud, no
   un formulario nuevo. Así no publica dos veces sin darse cuenta, y es el lugar
   donde HU-17 mostrará las ofertas.

**Razonamiento.**

- **El mapa de «Atención ahora» no tiene chips de radio.** Quién recibe la inmediata
  no lo decide un radio elegido por el paciente, sino la cobertura de cada
  profesional (RF-07.2). Los chips sugerirían un control que no existe. El mapa
  busca con 10 km, el mayor de los tres radios, con «disponible ahora» y con el
  servicio elegido. `search_nearby_professionals` ya exige que la cobertura del
  profesional alcance el punto, así que los pines son, en la práctica, quienes
  recibirán el aviso. No son exactamente los mismos, porque el aviso no tiene el
  tope de 10 km: por eso la pantalla dice «disponibles cerca» y no promete a quién
  le llega.
- **El mapa se centra en la dirección elegida en el formulario, no siempre en la
  principal.** La solicitud se publica alrededor de esa dirección, y mostrar a los
  disponibles alrededor de otra sería mostrar a otras personas.
- **Que nadie esté disponible no impide publicar.** La disponibilidad cambia en
  minutos, y la solicitud dura el plazo de `platform_settings`. Un profesional que
  se conecta después la ve en su bandeja.
- **La solicitud activa se lee con una sola fila de `my_service_requests`, filtrada
  en la consulta** por modalidad inmediata y estado publicado o en negociación. Leer
  la primera página de la lista y buscar ahí fallaría con quien tiene veinte
  solicitudes posteriores a la inmediata.
- **RF-06 queda cumplido entre las dos pantallas.** El mapa y el filtro por
  disponibilidad inmediata viven en «Atención ahora». La lista, el radio y el tipo de
  servicio viven en «Agendar una cita». La función del motor, el orden por distancia
  y la exclusión de quien no está verificado o activo no cambian, así que los
  experimentos y las pruebas de HU-11 siguen valiendo.
- **El permiso de notificaciones se pide en «Buscando profesional».** Es el momento
  en que el aviso tiene sentido, y cumple lo decidido el 2026-10-16: al paciente se
  le pide después de publicar.

**Consecuencia.**

- `CreateRequestRoute` y su pantalla se retiran, y en su lugar quedan
  `ImmediateCareRoute`, `ImmediateCareScreen` e `ImmediateCareViewModel`.
- La búsqueda pierde el modo mapa, la selección de un pin y el filtro «Disponibles
  ahora». `SearchCriteria.availableNowOnly` sigue en el dominio, porque lo usa
  «Atención ahora».
- `ScheduleAppointmentRoute` recibe un servicio opcional.
- HU-17 mostrará las ofertas en el estado «Buscando profesional» de «Atención
  ahora», y en «Mis solicitudes» para las agendadas.

---

## 2026-10-23 · HU-17: el profesional oferta desde una pantalla de la solicitud, y la primera oferta mueve la solicitud a negociación

**Contexto.** HU-17 hace que un profesional emita una oferta sobre una solicitud
publicada y que el paciente la vea. No existía nada de ofertas en el cliente: ni
dominio, ni datos, ni interfaz, ni evento de aviso. El motor sí tenía la tabla
`request_offers` con su monto, su mensaje, el disparador de solo agregar y la
política de inserción. HU-17 además debía saldar dos deudas que HU-16 dejó
anotadas (`2026-10-15`, cierre de HU-16).

**Decisión.**

1. **El profesional oferta desde una pantalla de detalle de la solicitud.** La fila
   de la bandeja, hasta hoy de solo lectura, se vuelve tocable y abre `MakeOfferRoute`:
   el detalle de la solicitud más el formulario de oferta (monto y mensaje), con
   «Enviar oferta» al pie.
2. **El paciente ve sus ofertas en una pantalla de la solicitud.** `NegotiationRoute`
   lista las ofertas recibidas, de solo lectura en esta historia. Se abre desde «Mis
   solicitudes», desde el estado «Buscando profesional» de «Atención ahora» y desde el
   aviso de oferta. HU-18 le suma contraofertar y HU-19, aceptar; por eso la pantalla
   se llama «Negotiation» desde ya.
3. **«Sin recargar» se resuelve con Broadcast sin datos, por paciente.** Un disparador
   en `request_offers` emite una señal vacía al tema privado `patient_offers:<id del
   paciente>`, y la pantalla re-consulta. Es el mismo patrón del `2026-10-13`: mantener
   el dato fuera del socket y dejar que la consulta del cliente filtre y proyecte. La
   política de `realtime.messages` autoriza a cada paciente solo su propio tema,
   comparando `realtime.topic()` con `'patient_offers:' || auth.uid()`.
4. **La primera oferta mueve la solicitud de `PUBLISHED` a `NEGOTIATING`.** Lo hace un
   disparador de definidor al insertar la oferta. Para que el guardia de ciclo de vida
   (`2026-09-12`, `guard_request_lifecycle`) no lo rechace, se amplía el guardia para
   admitir esa transición: hasta hoy solo dejaba pasar `→CANCELLED` desde `PUBLISHED` o
   `NEGOTIATING`.

**Deudas de HU-16 saldadas.**

- **La lectura del destinatario se lleva a un definidor y se retira
  `service_requests_select_addressee`.** Esa política dejaba al profesional
  destinatario de una agendada leer por la API la fila entera —ubicación exacta,
  dirección, referencia e identidad del paciente— antes de aceptar nada, violando
  RF-08.6. La decisión de si un profesional puede ofertar pasa a
  `professional_may_offer_on(request_id)`, un definidor que responde un booleano sobre
  el propio `auth.uid()` sin devolver ubicación ni identidad, calcado de
  `offer_continues_thread`. Con eso la política de inserción deja de leer
  `service_requests` en su rama profesional, y la política se puede retirar sin romper
  la oferta. El paciente conserva `select_own` y la inmediata, `select_inbox`.
- **La rama agendada decide por destinatario, no por cobertura.** La creación de una
  cita decide la cobertura contra la base redondeada a tres decimales (`2026-10-11`,
  el canal de bisección), y la política de ofertas la decidía contra la base exacta,
  así que una dirección a unos 80 m del borde creaba una solicitud sobre la que el
  profesional destinatario no podía ofertar. Ahora la rama agendada de
  `professional_may_offer_on` exige `modality = 'SCHEDULED'` y `professional_id =
  auth.uid()`, sin re-medir cobertura: ya se decidió al crear. La cobertura queda solo
  en la rama inmediata. De paso se cierra una brecha de seguridad que la política no
  nombraba: como no miraba `professional_id`, cualquier profesional que cubriera el
  punto podía ofertar sobre una agendada dirigida a otro.

**El aviso de oferta.** Se suma el evento `OFFER_RECEIVED` al canal de `2026-10-16`.
Un disparador en `request_offers` (solo cuando el emisor es el profesional) encola el
push con el patrón de `queue_request_push`. El cuerpo lleva el tipo de servicio y el
monto (`amountBob`), nunca el mensaje de la oferta (RF-09.10): el monto es un dato
estructurado, como la distancia, no texto escrito por una persona. `request_push_body`
gana un tercer parámetro, el identificador de la oferta, y se reescribe entero con las
cinco ramas, porque la prueba de paridad solo mira la última migración que lo define.

**Razonamiento.** La pantalla de detalle (y no una hoja sobre la fila) es donde HU-18
y HU-19 agregarán el hilo y la aceptación sin rehacer la navegación, y es lo que la
decisión de HT-23 (`2026-10-23`) anticipaba. El Broadcast se prefiere a Postgres
Changes por lo ya dicho el `2026-10-13`: supabase-kt no expone el filtro por columna, y
meter la fila en el socket obligaría a exponer la oferta por el canal. Mover la lectura
a un definidor es el remedio estándar de una política que filtra por un dato sensible,
ya usado en `professional_covers` y `offer_continues_thread`. Ampliar el guardia en vez
de puentearlo mantiene una sola puerta para los cambios de estado: `ACCEPTED` y el
cambio de `professional_id` siguen reservados a la operación atómica de HU-19.

**Consecuencia.**

- Nace `features/offers/` en el cliente, con `MakeOfferScreen` y `NegotiationScreen`.
- `request_offers_insert_participants` deja de leer `service_requests` en la rama
  profesional; `service_requests_select_addressee` desaparece. HU-19 y HU-21 tendrán
  que abrirse sus propias vías de lectura para el profesional, sin reponer esa política.
- `guard_request_lifecycle` admite `PUBLISHED → NEGOTIATING` desde el cliente dueño; es
  inocuo, porque no asigna profesional ni crea servicio.
- La caducidad de una oferta (`request_offers.expires_at`) sigue sin llenarse: ningún
  criterio de HU-17 la pide. Queda como posible trabajo futuro.

---

## 2026-10-24 · HU-17, dos correcciones tras el recorrido: el presupuesto numérico y el motor de Ktor

**Contexto.** Al probar HU-17 en el emulador, publicar una inmediata o agendar una
cita llevaba a la pantalla de «error inesperado». El rastro mostró dos problemas
independientes, ninguno del servidor (los experimentos SQL seguían en verde).

**Decisión.**

1. **`ServiceRequestDto.suggestedBudgetBob` pasa de `String?` a `BigDecimal` con
   `BigDecimalSerializer`.** PostgREST devuelve una columna `numeric` como número JSON
   sin comillas (`80.00`), y el campo tipado como texto fallaba al decodificar
   (`JsonDecodingException`) en cuanto una solicitud llevaba monto. El repositorio lo
   mapeaba a `Unexpected`, de ahí la pantalla de error. Afectaba a las dos pantallas,
   porque ambas leen `my_service_requests`. Era un defecto latente, previo a HU-17: no
   se notaba porque las solicitudes de prueba no tenían presupuesto. `InboxRequestDto`
   ya usaba el serializador por esta misma razón. Se agregó una prueba que decodifica
   un JSON con el monto como número.
2. **El motor HTTP de Ktor pasa de `ktor-client-android` a `ktor-client-okhttp`.** El
   motor Android de Ktor no soporta WebSocket, así que Realtime nunca conectaba
   («Engine doesn't support WebSocketCapability») y el «sin recargar» no podía
   cumplirse en vivo. OkHttp sí lo soporta. Era un defecto previo —la bandeja de HU-16
   ya dependía de Realtime y degradaba en silencio—, pero HU-17 lo expone porque el
   paciente ahora se suscribe a sus ofertas.

**Razonamiento.** Ambos son del cliente y del empaquetado, no del dominio ni del
esquema. El serializador tolera número o texto, de modo que no importa cómo PostgREST
rinda el `numeric`. El cambio de motor es el mínimo que habilita WebSocket sin tocar la
configuración del cliente Supabase.

**Consecuencia.**

- Archivos: `features/requests/data/model/RequestDto.kt`,
  `features/requests/data/mapper/RequestMapper.kt` (y su prueba),
  `gradle/libs.versions.toml`.
- El «sin recargar» (criterio 2) queda habilitado por OkHttp; su lógica de cliente ya
  estaba cubierta por las pruebas de ViewModel con Turbine. Falta la comprobación en
  dispositivo, con una oferta entrante, que queda con el recorrido del autor.

---

## 2026-10-27 · HU-18: el hilo es lineal y por turnos, y el rechazo lo cierra

**Contexto.** HU-17 dejó la negociación en un solo sentido: el profesional emite una
oferta y el paciente la lee. HU-18 le da la respuesta al paciente, el hilo completo a las
dos partes, el aviso al lado que corresponda y la posibilidad de rechazar. El motor ya
tenía casi todo lo necesario —`parent_offer_id`, `status`, la rama `issuer = 'PATIENT'` de
la política de inserción escrita el 2026-10-02 y nunca ejercitada, el guardia de solo
agregar— y la revisión de ese material encontró tres huecos que la historia tiene que
cerrar antes de poder apoyarse en él.

**Decisión.**

1. **Una pantalla de hilo por profesional, compartida por los dos roles.**
   `OfferThreadRoute(requestId, professionalId)` muestra la cadena en orden cronológico
   con el emisor de cada oferta, el formulario de contraoferta y «Rechazar».
   `NegotiationScreen` pasa de lista plana de ofertas a lista de hilos, una tarjeta por
   profesional, y es la que abre el hilo. Quien abre el hilo sabe qué lado es porque
   `professional_id` de la cadena es su propio identificador o no lo es; INV-16 garantiza
   que nunca es ambas cosas.
2. **El hilo es lineal y por turnos.** Una oferta solo puede contestar a la **última** de
   su cadena, y esa última tiene que estar en `PROPOSED`. Lo decide
   `offer_continues_thread`, que gana un cuarto argumento con el emisor esperado del
   padre: la contraoferta del paciente contesta a una del profesional, y la respuesta del
   profesional, a una del paciente.
3. **Rechazar marca la oferta y nada más.** `status = 'REJECTED'` sobre esa fila; la
   solicitud se queda en `NEGOTIATING`. «Sigue publicada para otros profesionales» ya era
   cierto sin tocarla: `request_inbox` y `professional_may_offer_on` admiten `PUBLISHED` y
   `NEGOTIATING` por igual. Rechaza **la contraparte del emisor**, de modo que el
   profesional también puede rechazar una contraoferta. Y el rechazo **cierra esa
   cadena**: con el padre obligado a estar en `PROPOSED`, nadie la continúa, y como cada
   profesional tiene una sola primera oferta, el rechazado no abre otra. La solicitud
   sigue abierta a los demás, que es lo que el criterio nombra.
4. **El aviso de contraoferta es un evento propio, `COUNTER_OFFER_RECEIVED`, con
   destinatario variable.** El disparador decide por la fila: `parent_offer_id` nulo es
   `OFFER_RECEIVED` y va al paciente; con padre es `COUNTER_OFFER_RECEIVED` y va a la
   contraparte del emisor. El cuerpo lleva el tipo de servicio, el monto y —nuevo— el
   `professionalId`, que es con lo que el teléfono abre el hilo correcto. Nunca el mensaje
   (RF-09.10).
5. **El profesional tiene su tema espejo de Realtime,** `professional_offers:<su id>`, con
   su política sobre `realtime.messages`. Un solo disparador avisa al tema de la
   contraparte según quién emitió, y también al cambiar el estado, para que el rechazo se
   vea sin recargar.

**Seis huecos que se cierran de paso.** Los tres primeros los traía la historia; los
tres últimos los encontró la revisión de cierre del 2026-10-27, y todos son de la misma
clase: una regla que la pantalla prometía y el motor no exigía.

- **`request_offers_update_participants` tenía `with check (true)`.** Cualquiera de los
  dos participantes podía escribir cualquier estado salvo `ACCEPTED` —incluso devolver una
  oferta rechazada a `PROPOSED`— y también `expires_at`. HU-18 es la primera historia que
  escribe `status` desde el cliente, así que la política se reemplaza por una que solo
  admite `PROPOSED → REJECTED` y solo a la contraparte del emisor, y el guardia de solo
  agregar congela además `expires_at`. No estorba a HU-19: la aceptación atómica irá en un
  definidor, que no pasa por políticas.
- **La rama profesional de la inserción no miraba el padre.** La respuesta del profesional
  a una contraoferta entraba por su rama sin validar nada, porque
  `offer_continues_thread` exigía que el padre fuera del profesional. Con el cuarto
  argumento, cada rama valida el padre que le corresponde.
- **Nada impedía dos primeras ofertas del mismo profesional.** Solo lo evitaba
  `alreadyOffered` en la pantalla, y la copia ya prometía la regla («Solo puedes hacer una
  oferta»). Ahora la política la exige, con el definidor
  `professional_already_offered_on`.
- **La política de inserción no miraba `status` ni `expires_at`.** Los dos guardias que
  reservan `ACCEPTED` a la operación atómica son `before update`, así que un cliente podía
  insertar una oferta **ya aceptada** y rodear por completo la transacción que HU-19 va a
  construir. Una oferta nace `PROPOSED` y sin vencimiento, y eso lo exige ahora el
  `with check`.
- **La fecha de la oferta la ponía el cliente.** El hilo se lee en el orden en que el
  motor lo registró, de modo que el reloj tiene que ser del motor: un disparador
  `before insert` sella `created_at` cuando hay un llamante, y deja la suya a un definidor
  o al barrido, que no lo tienen. Sin eso, quien insertaba podía reordenar el hilo que ve
  la contraparte. De paso, `guard_offer_is_append_only` congela también el `id`.
- **Las reglas del hilo eran una lectura seguida de una escritura.** Con dos escritores a
  la vez las dos lecturas pasan, y quedaban dos hijos del mismo padre —un hilo
  ramificado— o dos primeras ofertas del mismo profesional. Dos índices únicos parciales
  son lo que las hace ciertas: uno sobre `parent_offer_id`, que deja una sola respuesta
  por oferta, y otro sobre `(request_id, professional_id)` para las filas sin padre. La
  política sigue explicando la regla; el índice es el que la sostiene.

**Razonamiento.** La pantalla de hilo se prefiere a mostrar cada cadena dentro de la
negociación porque contraofertar obliga a elegir con quién se negocia, y eso es una
pantalla: la lista queda legible con tres profesionales, el hilo queda legible con diez
ofertas, y HU-19 pone «Aceptar» en el mismo lugar donde está el monto que se acepta. Que
la misma pantalla sirva a los dos roles sale de que la cadena es la misma fila a fila, y
que el lado se deduzca del `professional_id` evita consultar el rol activo para algo que
el dato ya dice. El turno único no es una comodidad de interfaz: sin él las dos partes
pueden responder a la misma oferta y el «hilo» deja de ser uno. El evento aparte, en vez
de aflojar el rol de `OFFER_RECEIVED`, es lo que RF-09.5 nombra —«oferta recibida,
contraoferta recibida y oferta aceptada»—, deja distinto el texto de cada uno y conserva
la correspondencia 1 a 1 que vigila `NotificationEventParityTest`. El tema por persona
repite el patrón del 2026-10-23 y mantiene la política de Realtime sin consultar tablas,
que es justo lo que un tema por solicitud obligaría a hacer. Los dos definidores nuevos
van en funciones y no en subconsultas de la política para no releer `request_offers`
dentro de su propia política: es la recursión del 2026-10-02.

**Consecuencia.**

- `offer_continues_thread(uuid, uuid, uuid)` desaparece; queda la de cuatro argumentos.
  Cualquier política futura sobre el hilo la usa con el emisor que espera.
- `request_offers` conserva tres políticas: las dos de lectura, la de inserción y la de
  rechazo. No hay política de borrado, porque el hilo es evidencia (INV-06).
- `my_request_offers` devuelve además `parent_offer_id` y `status`. El profesional no gana
  ninguna función: lee su propia cadena por la API, que es lo que su política de lectura
  ya permitía, y esa lectura no trae ningún dato del paciente (RF-08.6).
- `request_push_body` queda con seis ramas y hay que reescribirla entera otra vez cuando
  aparezca la séptima, porque la prueba de paridad solo mira la última migración que la
  define.
- `send-push` gana `professionalId` en su lista permitida, así que la función hay que
  redesplegarla; sin eso el aviso llega sin con qué abrir el hilo.
- La caducidad de una oferta sigue sin llenarse y ahora además queda congelada. Si HU-19
  la necesita, la llenará su definidor.

---

## 2026-10-27 · HT-24: las ofertas aparecen donde el paciente ya espera, y el profesional oferta y negocia en una sola pantalla

**Contexto.** El autor recorrió HU-18 en emuladores. Funcionaba, pero negociar costaba
demasiadas pantallas: el paciente pasaba por «Buscando profesional», «Ofertas recibidas» y
el hilo; el profesional por «Hacer una oferta», «Oferta enviada» y otra vez la bandeja para
llegar al hilo. El mensaje era obligatorio, el paciente podía contraofertar por debajo de lo
que ya había propuesto, y en «Atención ahora» una cuenta de prueba veía solo «Consultorio»
bajo «Dónde necesitas la atención»: era el alias de su única dirección, y la pantalla
mostraba solo el alias, así que se leía como un tipo de lugar y no como una casa.

**Decisión.**

1. **Las ofertas aparecen solas en «Buscando profesional»,** como tarjetas tipo InDrive:
   nombre, calificación, distancia, el monto sobre la mesa y de quién es el turno. Tocar una
   abre el hilo con ese profesional. «Ofertas recibidas» desaparece: cada aviso de oferta
   abre directo el hilo de ese profesional, y «Mis solicitudes» lleva a la espera si la
   inmediata sigue activa, o al hilo si es una agendada en negociación. Un hilo rechazado
   sale de la espera, como en InDrive; sigue en el motor y en su hilo.
2. **El profesional oferta y negocia en una sola pantalla.** La fila de la bandeja abre el
   detalle de la solicitud con el formulario de la primera oferta; al enviarla, esa misma
   pantalla pasa a ser la negociación y la respuesta del paciente aparece ahí. «Hacer una
   oferta» y «Oferta enviada» desaparecen.
3. **El paciente nunca contraoferta por debajo de lo que ya ofreció:** el mínimo es el mayor
   entre su presupuesto sugerido y su propuesta más alta en ese hilo. El presupuesto cuenta
   porque es su primera oferta, como el precio que publica el pasajero en InDrive; el
   mínimo es por hilo y no global, porque cada profesional negocia aparte. Lo dice la
   pantalla y lo exige el motor con `guard_patient_counter_floor`. Solo para el paciente.
4. **El selector de dirección muestra el alias y la calle,** bajo «¿Dónde te atendemos?»,
   con «Agregar otra dirección» en el mismo lugar. Vale para «Atención ahora» y para
   «Agendar».
5. **El aviso de una solicitud para el profesional abre la solicitud, no la bandeja.** Cambia
   la decisión del 2026-10-16 («el aviso se abre en la bandeja»): con la pantalla única, si
   la solicitud ya no está disponible, esa pantalla lo dice, y el resaltado de la bandeja
   (`InboxHighlight`, `FindInboxRequestUseCase`) deja de tener uso y se retira.
6. **El mensaje de la oferta y de la contraoferta es opcional,** por pedido del autor.
   Modifica el criterio 1 de HU-17, que pedía «monto y mensaje».

**La distancia de la tarjeta.** Es la del **punto publicado** de la base del profesional
—la base redondeada a la cuadrícula de 0,001°, la misma que la búsqueda dibuja— a la
ubicación de la solicitud, redondeada a la centena de metros. No abre un canal nuevo
(2026-10-11): el punto ya es público y el origen es la dirección del propio paciente, no un
parámetro libre. Es la distancia a la base, no a donde está el profesional en ese momento,
que el sistema no guarda. Y sale solo mientras el profesional está en
`professional_directory`: uno desactivado ya no tiene un punto publicado, así que tampoco
distancia.

**Razonamiento.** El paciente ya está mirando la espera cuando llega una oferta: mostrarla
ahí es eliminar el paso, no esconderlo. El hilo se conserva como pantalla porque es donde se
contraoferta, se rechaza y, desde HU-19, se acepta, y porque su historial es un criterio de
HU-18. Del lado del profesional la pantalla de detalle, el formulario y el hilo eran tres
vistas de lo mismo, la solicitud que está negociando, y fundirlas es lo que hace el conductor
en InDrive: oferta y espera en el mismo lugar. Se prefirió no poner contraoferta y rechazo
sobre la tarjeta misma, que habría ahorrado una pantalla más, porque esconde el historial y
duplica la lógica del hilo en dos modelos de vista. HT-24 va como historia técnica y no
dentro de HU-18, como HT-23 en su momento, porque cambia un criterio de una historia
cerrada, agrega una regla de negocio y retira pantallas: mezclarlo borraría la evidencia de
qué se construyó en cada una.

**Consecuencia.**

- Se retiran `MakeOfferScreen`, `NegotiationScreen`, sus modelos de vista y sus rutas, el
  destino `NotificationDestination.Negotiation`, el resaltado de la bandeja y
  `InboxRoute.highlightRequestId`.
- `my_request_offers` devuelve además la distancia y el presupuesto; `my_service_requests`,
  el `professional_id` de una agendada; el aviso `OFFER_RECEIVED` lleva el `professionalId`.
- `OfferError.MessageRequired` desaparece y nace `OfferError.BelowMinimum`.
- HU-19 pone «Aceptar» en el hilo, y puede ponerlo también sobre la tarjeta de la espera.
- **La señal de ofertas es un flujo compartido por tema.** La espera y el hilo que se abre
  desde ella escuchan el mismo tema, y el cliente de Supabase les entrega el mismo canal: el
  que se cerraba primero lo cortaba para el otro. La fuente de datos guarda un flujo por tema
  en el alcance de la aplicación, que se suscribe con el primero que escucha y se va con el
  último.
- **La ruta dice de qué lado se negocia:** toda entrada del profesional llega sin
  `professionalId` (la bandeja, el aviso de una solicitud y el de una contraoferta), y toda
  entrada del paciente llega con el del profesional. Así la pantalla escucha por su lado desde
  antes de leer nada.

---

## 2026-10-29 · HU-19: la aceptación es una operación atómica en un definidor, y la atención es una pantalla propia

**Contexto.** Aceptar una oferta tiene que marcar la oferta aceptada, mover la solicitud a
aceptada, crear el servicio y crear el pago pendiente, todo o nada (RF-08.5). El cliente no
puede garantizar esa transacción. Además, al aceptarse se revelan los datos de contacto de la
contraparte (RN-06, RF-08.6) y hay que avisar a quien hizo la oferta aceptada (RF-09.5), con
la garantía de que el aviso no sale si la transacción se revierte. Tres cosas estaban sin
resolver antes de escribir una línea: cómo deja el guardia de ciclo de vida pasar la
transición que reserva para esta historia, cómo se fija el desglose del pago cuando la
comisión es un porcentaje configurable (RN-08) y dónde vive «la atención» que los dos criterios
nombran como destino.

**Decisión.** La aceptación es una función de servidor `security definer`, `accept_offer`. El
pago nace con su desglose calculado y congelado al aceptar, con una columna nueva y
configurable en `platform_settings` (valor inicial 10 %). «La atención» es una pantalla
dedicada y mínima, `features/services`, a la que llevan el hilo aceptado, la tarjeta aceptada
de «Mis solicitudes» y el aviso `OFFER_ACCEPTED`. «Aceptar» va en el hilo, junto a «Rechazar»,
con un diálogo de confirmación.

**Razonamiento.**

- **El guardia reconoce la operación por la existencia del servicio, no por una bandera.**
  `guard_request_lifecycle` seguía rechazando todo `→ ACCEPTED` y todo cambio de
  `professional_id` mientras hubiera un llamante autenticado, y un definidor no cambia
  `auth.uid()`. Se amplió para admitir esa transición **solo si ya existe un `services` para
  esa solicitud**, que `accept_offer` inserta antes de actualizar la solicitud en la misma
  transacción. Nadie salvo ese definidor puede insertar un servicio (la tabla no tiene política
  de insert), así que esa existencia es prueba infalsificable de que corre la operación
  atómica. Se descartó una variable de sesión (`set local`) porque la propia política de
  cancelación del paciente le deja actualizar su solicitud: podría fijar la bandera y escribir
  `ACCEPTED` por su cuenta. Atar el estado a una fila real, y no a un permiso, mantiene además
  la protección contra la solicitud que «nace ACCEPTED» que HU-18 dejó anotada.
- **La comisión se calcula y se congela al aceptar.** El desglose del pago (`total`,
  `platform_fee_bob`, `professional_amount_bob`) lo congela `guard_payment_is_frozen` desde que
  la fila nace, y la fila nace al aceptar. Si se dejara la comisión en cero ahora para
  calcularla en el Sprint 8 (RF-11.1), el guardia impediría corregirla después: habría que
  relajarlo, debilitando INV-05. Por eso la columna configurable entra aquí, que es la primera
  vez que se escribe un desglose, y no en el Sprint 8 como adelantaba el comentario de
  `platform_settings`. `professional_amount_bob` se calcula como `total - fee`, no como otro
  redondeo, para que INV-10 (`total = fee + professional`) sea exacto.
- **La atención es una pantalla propia, no un modo del hilo.** El requisito la nombra como
  destino («abro la atención», «me lleva a la atención»), es la base sobre la que construyen
  HU-21 (conversación) y HU-23 (avance), y los datos de contacto —sensibles, revelados recién
  ahora— quedan en su propia pantalla posterior al acuerdo en vez de recargar la pantalla de
  negociación con un modo muy distinto. No es un paso de más: es la pantalla de la que trata la
  historia. Una sola llamada, `my_attention`, un definidor que arma la fila con la contraparte
  relativa a `auth.uid()`, concentra en un lugar auditado la lógica de «la otra parte» y la
  reserva a quien es parte del servicio.
- **«Aceptar» en el hilo, con diálogo.** Refleja el flujo de rechazo ya existente, deja leer la
  oferta y su mensaje completos antes de comprometer dinero, y evita un contrato por toque
  accidental desde la tarjeta de la espera, que conserva solo «es tu turno» y abre el hilo.

**Consecuencia.**

- Migración `20261029120000_accept_an_offer.sql`: columna `platform_fee_percent`, función
  `accept_offer`, `guard_request_lifecycle` reescrito, `my_attention`, `OFFER_ACCEPTED` en
  `request_push_body` (reescrito entero, siete ramas) y el trigger `queue_acceptance_push`
  `after insert on services`. El aviso se encola dentro de la transacción, de modo que un
  `rollback` descarta la fila de `pg_net` (criterio 7). `send-push` no se redespliega:
  `OFFER_ACCEPTED` solo usa claves que ya pasa.
- Nace la característica `features/services` con `Attention`, `IServiceRepository`,
  `GetAttentionUseCase`, `AttentionScreen`/`AttentionViewModel` y su módulo de Koin.
- `AcceptOfferUseCase` y `IOfferRepository.acceptOffer`; el hilo gana «Aceptar» y su diálogo.
- `NotificationEvent` y `PushPayload` ganan `OFFER_ACCEPTED`; `NotificationDestination` gana
  `Attention`, al que llevan el aviso y la tarjeta aceptada de «Mis solicitudes».
- La doble aceptación la cierra la unicidad de `services.request_id` y `offer_id`: un solo
  ganador, el resto choca contra la restricción. Una solicitud aceptada deja de ser ofertable.

**Corrección tras el recorrido (2026-10-30).** El autor recorrió la aceptación por ambos
lados. La pantalla de la atención mostraba una ficha propia del profesional con su teléfono y
un botón de llamar. Se cambió: la atención ya no tiene teléfono ni llamada, y el paciente ve
al profesional abriendo la **ficha pública que ya existe** (`PublicProfileScreen`), en vez de
una vista nueva. El profesional ve el **nombre del paciente**, que antes estaba oculto en la
bandeja. `my_attention` deja de devolver el teléfono (migración
`20261030120000_attention_without_phone.sql`). Con esto, el «dato de contacto que antes no era
visible» de RN-06 es la identidad de la contraparte —el nombre del paciente para el
profesional—, y la coordinación del servicio pasa por la conversación de HU-21, no por un
número de teléfono. Reutilizar la ficha pública respeta además los límites entre
características: la atención navega a la pantalla que ya existe en vez de copiar sus
componentes.

---

## 2026-10-30 · HT-25: una pantalla de inicio con barra de navegación, los mismos cuatro destinos para los dos roles

**Contexto.** `AccountScreen` era la pantalla de después del ingreso y apilaba hasta ocho
botones del mismo peso; el rol activo decidía cuáles. El autor pidió una barra inferior
típica de aplicación móvil y una pantalla de inicio con la marca, y el diseño se cerró con
él en cinco vueltas de prototipo entre el 2026-10-29 y el 2026-10-30. `docs/design-system.md`
especificaba una píldora flotante de tres destinos solo con iconos, y
`FloatingNavigationBar` la implementaba desde el Sprint 0 sin que ninguna pantalla la
usara.

**Decisión.** Un shell, `HomeShell` en `HomeRoute`, con cabecera, cuerpo por destino y una
barra anclada con rótulos: **Inicio, Ajustes, Solicitudes y Cuenta**, iguales para paciente
y profesional. El administrador no lleva barra.

**Razonamiento.**

1. **La barra vive en el shell, no en una pantalla.** Una barra dibujada solo en Inicio
   desaparece en cuanto se usa. Las pantallas de detalle —la ficha, el hilo, agendar,
   una dirección— se abren encima a pantalla completa y la tapan, como antes.
2. **Anclada y con rótulos, no flotante con iconos.** Parte de los usuarios son adultos
   mayores, y un icono sin rótulo hay que aprenderlo. La flotante, además, tapa la última
   fila de una lista si no se le reserva el espacio.
3. **Los mismos cuatro destinos para los dos roles.** Los eligió el autor. Lo que cambia
   con el rol es el contenido de cada uno, no la barra, así que cambiar de rol no mueve
   los destinos de lugar. Se descartó «Buscar» como destino del paciente: abría la misma
   ruta que «Agendar cita», `ProfessionalSearchRoute`, y era el mismo botón dos veces.
4. **Ajustes reúne lo que se configura una vez y se vuelve a cambiar**: la verificación,
   los servicios, la disponibilidad y las direcciones. **Cuenta**, la identidad y la
   sesión. «Mis servicios» gana una entrada propia; antes solo se llegaba desde «Mi
   perfil». Las pantallas legales no van, porque no tienen destino todavía (2026-10-14).
5. **El administrador, sin barra.** Tiene un destino real, la cola de revisión; Material
   pide de tres a cinco.
6. **El cambio de rol y el cierre de sesión, en un menú sobre las iniciales.** Se alcanza
   desde los cuatro destinos, y no gasta alto en el cuerpo, que al 200 % es lo escaso. El
   rol queda a la vista como una píldora en la línea del saludo, bajo las iniciales,
   porque decide qué contiene cada destino. «Cerrar sesión» queda además al pie de Cuenta,
   que es donde se la busca.
7. **«Solicitudes» y no «Pedidos», con el rótulo que se achica para caber.** El autor
   eligió la palabra. Once caracteres no caben en una columna de unos 75 dp al 200 %, y
   el recorte dentro del propio contenedor es la forma de defecto que ninguna prueba de
   límites ve (2026-10-08). El rótulo usa `TextAutoSize` y se achica hasta caber, **nunca
   por debajo del tamaño que tiene al 100 %**: así no contradice la regla de responder al
   tamaño de fuente del sistema, solo deja de crecer donde no hay ancho. La prueba lo lee
   en su `TextLayoutResult`.
8. **Texto un escalón más chico en las filas, y los nombres largos en dos líneas.** Lo
   pidió el autor para prevenir desbordes. Los títulos de fila usan `labelLarge` y sus
   detalles `labelSmall`; el nombre de un tipo de servicio envuelve una vez y termina en
   puntos suspensivos, de modo que una fila nunca empuja al resto fuera de la pantalla. Al
   150 % o más el monto baja debajo del título, la regla de la ficha del profesional.
9. **«Disponible ahora», discreto y en el teal del tema.** El autor observó que el verde
   no armonizaba. El verde de estado queda para lo aprobado y lo completado; un
   interruptor de presencia no es una aprobación. Es una fila de 48 dp sobre `surface`.
10. **El movimiento del referente del autor, con variantes propias.** El autor pidió
    animaciones al estilo de otra aplicación suya: círculos decorativos que flotan,
    entrada en cascada y un indicador que se estira con rebote. Las variantes: un anillo
    entre los círculos, que además respira; tres periodos que no comparten pulso; y el
    icono del destino que pasa de contorno a relleno. Todo queda quieto con «quitar
    animaciones». Los círculos son solo de Inicio.
11. **Las listas que pasan a ser pestañas se leen al reanudarse.** Antes «Mis solicitudes»
    y la bandeja se creaban cada vez que se abrían; como pestañas viven lo que vive el
    shell. Se leen otra vez en cada reanudación, sin borrar la lista si la lectura falla,
    la regla que la bandeja ya seguía con sus señales. Inicio hace lo mismo.
12. **Un atajo que falla se oculta.** «En curso» del paciente es un atajo a lo que
    «Solicitudes» siempre alcanza. Si su lectura falla, conserva lo que mostraba o no se
    dibuja, en vez de poner un error en la pantalla de inicio.
13. **Sin contadores en la barra.** No hay de dónde sacar el número sin una consulta nueva
    en el shell; queda como trabajo futuro.

**Consecuencia.** `AccountRoute`, `AccountScreen` y `FloatingNavigationBar` desaparecen;
`AccountViewModel` queda como el modelo de vista del shell y gana `reloadRoles`, porque
sin rol no hay barra que dibujar. `InboxScreen` y `MyRequestsScreen` aceptan `onBack` nulo
para ir dentro del shell sin cabecera propia, y siguen existiendo como rutas sueltas para
los avisos y los flujos que ya las abrían. La cabecera va sobre el fondo de la aplicación
y no sobre `surface`: `MainActivity` aplica el margen de las barras del sistema por fuera
de la navegación, y una cabecera blanca dejaría una franja del otro color bajo la barra de
estado. La sección 5 de `docs/design-system.md` se reescribe.

---

## 2026-11-03 · HU-21: la conversación pagina por cursor, el motor sella sus fechas y el teléfono calla el aviso de la conversación abierta

**Contexto.** La tabla `messages` existe desde el Sprint 1 con sus políticas: las dos partes
leen y escriben desde que existe el servicio, solo el destinatario toca `read_at` y nadie más
lee, tampoco el administrador (INV-12). Al planificar HU-21 aparecieron cinco huecos: se podía
escribir en una atención cancelada; `created_at` y `read_at` los fijaba el cliente; el nombre
de quien escribe no tenía cómo llegar al teléfono; nada sabía si la conversación estaba abierta;
y el teléfono tiene un solo aviso por solicitud. El autor decidió el 2026-11-03 cuatro puntos y
aprobó el prototipo el mismo día.

**Decisión.**

1. **Pantalla propia**, abierta desde la atención con «Abrir conversación». El aviso la abre
   con la atención debajo. Lo eligió el autor.
2. **Se escribe mientras la atención no esté cancelada.** Cancelada, solo se lee; completada,
   sigue abierta. Lo exige la política de inserción, no la pantalla. Lo eligió el autor.
3. **Con el teléfono bloqueado el aviso dice solo «Mensaje nuevo»**; desbloqueado, el nombre
   de quien escribe y el tipo de servicio. Nunca el contenido. Lo eligió el autor.
4. **Paginación por cursor `(created_at, id)`, no por desplazamiento.** Es la única lista del
   proyecto que pagina así.
5. **El motor sella `created_at` al insertar y `read_at` la primera vez que se marca**, y no
   deja cambiarla ni borrarla después. Se marca leído con `mark_conversation_read`, que corre
   con los permisos de quien llama.
6. **El aviso de la conversación abierta lo descarta el teléfono**, no el servidor.
7. **El aviso de mensaje tiene su propio espacio en la bandeja del sistema** y su propio canal,
   «Mensajes».
8. **El mensaje nace con un identificador que genera el teléfono.**

**Razonamiento.**

- **Por cursor.** El desplazamiento cuenta filas sobre una lista cuya cabeza se mueve con cada
  mensaje. Repite filas, que la bandeja ya tolera, y sobre todo **salta las que faltan**: si
  mientras el teléfono estaba en segundo plano llegaron más mensajes que una página, el tramo
  del medio no se carga nunca y nada lo delata. El cursor se ancla a un mensaje real en las dos
  direcciones: los anteriores al más viejo que se tiene y los posteriores al más nuevo. El `id`
  desempata dos mensajes con la misma hora; sin él, el gemelo del ancla se saltaría. En una
  conversación que guarda el detalle de una atención (RF-09.3), un mensaje perdido sin aviso es
  un defecto serio.
- **El motor sella las fechas.** El orden del hilo y el cursor dependen de `created_at`; si la
  pone el cliente, un mensaje puede nacer en el pasado y desordenarlo. `read_at` es lo que el
  remitente ve como «Leído», y el destinatario podía escribir cualquier fecha o borrarla. Es la
  misma razón que `stamp_offer_created_at` (2026-10-27). Marcar leído con una función de
  invocador, y no con un `update` directo, evita que el cliente mande una fecha que el motor
  tendría que ignorar; y al ser de invocador las políticas siguen decidiendo, sin abrir una
  puerta de definidor.
- **Se cierra al cancelar y no al completar.** El pago se confirma después de completar
  (HU-25, HU-26) y las partes pueden necesitar coordinarlo; en una cancelada no queda nada que
  coordinar. Los mensajes son de solo agregar, así que mantenerla abierta no altera lo escrito.
- **Sin nombre con el teléfono bloqueado.** Es la regla de 2026-10-16, punto 5: el tipo de
  servicio no se ve bloqueado porque puede delatar qué le pasa al paciente, y el nombre de un
  profesional de salud delata lo mismo en un teléfono compartido. El nombre de quien escribe es
  un dato de su perfil, no texto de un mensaje: RF-09.10 sigue en pie.
- **El teléfono calla el aviso.** Solo el teléfono sabe qué pantalla está en primer plano; el
  servidor tendría que adivinarlo con presencia de tiempo real, que se pierde con la red. La
  pantalla se declara abierta mientras está reanudada y deja de estarlo al pausarse, de modo que
  la aplicación en segundo plano con la conversación encima sigue recibiendo avisos. La regla
  queda en `ResolveIncomingNotificationUseCase`, junto a la barrera del destinatario, y se
  prueba en la máquina virtual.
- **Espacio de aviso propio.** El aviso de cada solicitud usa la solicitud como etiqueta, y un
  mensaje habría reemplazado en silencio al de «oferta aceptada». Un canal propio deja silenciar
  los mensajes sin silenciar las solicitudes.
- **Identificador del teléfono.** Si el envío falla por la red después de que el motor lo
  guardó, el reintento choca contra la clave primaria en vez de duplicar el mensaje, y ese
  choque se lee como enviado.

**Consecuencia.**

- Migración `conversation`: índice `(request_id, created_at desc, id desc)`;
  `stamp_message_created_at` y `stamp_message_read_at`; las dos políticas de inserción exigen un
  servicio no cancelado; `mark_conversation_read`; `notify_conversation` envía un Broadcast sin
  datos al tema privado `conversation:<request_id>`, al insertar y al leer por primera vez, y
  `conversation_listen` deja escucharlo solo a las dos partes; `request_push_body` pasa a cuatro
  parámetros, con `p_message_id`, y suma `MESSAGE_RECEIVED`; `queue_message_push` encola el aviso
  dentro de la transacción. La versión de tres parámetros se borra, porque dos firmas volverían
  ambigua la llamada de tres argumentos.
- `send-push` agrega `senderName` a su lista de claves y se vuelve a desplegar.
- Nace `features/conversation`. Lee su encabezado con `GetAttentionUseCase`, sin una función de
  servidor nueva. El ciclo del canal privado pasa a un ayudante de `core/network` que comparten
  la conversación y las ofertas.
- El repositorio de notificaciones sabe qué conversación está abierta; al entrar se retira el
  aviso de esa conversación de la bandeja del sistema.
- No se construyen adjuntos, el indicador de «escribiendo», la edición ni el borrado de mensajes,
  ni el contador de no leídos: ningún requisito los pide.

**Decidido al construir (2026-11-03).**

- **Las páginas se leen con `conversation_page`, una función de invocador, y no con un filtro de
  PostgREST.** El filtro que PostgREST sabe escribir (`created_at.lt … or … id.lt`) no recorre el
  índice en orden: el plan de ejecución mostró que lee todos los mensajes anteriores y los ordena
  para quedarse con la página. La comparación por fila `(created_at, id) < (…)` usa el índice y se
  detiene en el límite, pero PostgREST no la expresa. De paso, la fecha del cursor viaja como
  parámetro y no dentro de la URL, donde el `+` de la zona y los microsegundos eran un riesgo. Al
  ser de invocador, las políticas de lectura siguen decidiendo.
- **«Leído» se refresca recorriendo desde mi último mensaje sin leer.** La señal no trae datos, y
  pedir solo lo posterior al más nuevo nunca devolvería una fila que ya está en pantalla. Mientras
  mi último mensaje siga sin leer, el recorrido empieza en el inicio de su instante —el
  identificador nulo, que el motor ordena antes que cualquier otro—, de modo que una sola consulta
  trae lo nuevo y la lectura, incluso si la conversación es un único mensaje mío.
- **La señal de lectura es una por sentencia y por conversación**, no una por fila: marcar treinta
  mensajes leídos es un solo `update` y habría enviado treinta avisos.
- **El aviso de mensaje llega a la contraparte del servicio esté o no en el directorio**, como la
  cancelación de una cita: es parte de un acuerdo cerrado.
- **El espacio del aviso es también el código de petición del `PendingIntent`.** Dos avisos de la
  misma solicitud comparten la URI de la intención, y Android los habría tratado como el mismo: con
  `FLAG_UPDATE_CURRENT`, tocar el de «oferta aceptada» habría abierto el mensaje.
- **La prueba `rejectsAnUnknownEvent` se corrigió, no se apagó.** Usaba `MESSAGE_RECEIVED` como
  ejemplo de evento inexistente, y esta historia lo volvió real: la prueba expresaba mal la regla,
  porque dependía de un nombre que algún día iba a existir. Ahora usa uno que no puede serlo.
- **La prueba de que un mensaje largo envuelve exige una línea entera más.** La versión «más alta
  que la burbuja corta» siguió pasando con el texto forzado a una línea: una sola línea mide 70 px
  con un texto y 66 con otro. Mutar el código es lo que lo mostró, como en HU-11 (2026-10-09).

---

## 2026-11-03 · HT-26: el profesional encuentra sus atenciones en «Solicitudes», y el control segmentado achica su rótulo

**Contexto.** Al recorrer HU-21, el autor no encontró cómo volver a una solicitud aceptada desde el
lado del profesional. `request_inbox` solo devuelve solicitudes publicadas o en negociación, así que
la aceptada sale de la bandeja, y las únicas entradas a la atención eran el hilo en el momento de
aceptar y el aviso `OFFER_ACCEPTED`. La lista del profesional estaba en HU-32, en el Sprint 9. Sin
ella, la conversación de HU-21 y las acciones de HU-22 y HU-23 quedaban inalcanzables. La
planificación de HU-21 no lo vio: revisó cómo se entra a la conversación desde la atención, no cómo
se llega a la atención.

**Decisión.** El autor eligió el 2026-11-03:

1. **«Solicitudes» del profesional gana un control con dos vistas**, «Disponibles» y «Mis atenciones».
2. **La lista muestra todas sus atenciones, con su estado**, de la más reciente a la más antigua.
3. **Es una historia propia, HT-26.**

**Razonamiento.**

- **En «Solicitudes».** Es donde el paciente ya encuentra sus aceptadas, y no agrega un destino a la
  barra, que HT-25 fijó en cuatro e iguales para los dos roles. Se descartó un bloque en Inicio: es
  otra consulta en una pantalla que al 200 % ya es larga, y dejaría al profesional buscando en un
  lugar distinto del que usa el paciente.
- **Todas, no solo las activas.** Una completada sigue abierta para coordinar el pago y una cancelada
  se puede leer (2026-11-03, HU-21). Con solo las activas, esas conversaciones quedarían inalcanzables
  hasta el Sprint 9.
- **Solo las que atiende como profesional.** La reputación y el historial son por rol (INV-17), y las
  que recibe como paciente ya están en su «Mis solicitudes». Por eso la función filtra por
  `professional_id` y no por «soy parte».
- **Por desplazamiento, no por cursor.** Una atención nueva entra pocas veces, y una repetida se
  descarta por identificador, como en la bandeja. Lo que obligó al cursor en la conversación —una
  cabeza que se mueve con cada mensaje y un hueco invisible— no se da aquí, y el índice
  `(professional_id, created_at desc)` ya existe.
- **Sin señal de tiempo real.** La lista se lee al reanudarse, como las otras pestañas (2026-10-30).
  Una atención nueva ya avisa con `OFFER_ACCEPTED`.
- **El rótulo del control se achica hasta caber.** `docs/design-system.md` advierte que el control no
  admite etiquetas largas, y su recorte fue el primer defecto de disposición del proyecto
  (2026-10-02). A 320 dp y 200 % cada segmento mide unos 136 dp, y ninguna palabra que nombre estas
  dos vistas cabe a ese tamaño. Se aplica lo de la barra (2026-10-30, HT-25): una línea que se achica,
  nunca por debajo de su tamaño al 100 %. Ninguna otra pantalla usa hoy el control.
- **La fila de la lista es un modelo propio, `AttentionSummary`.** Lleva solo lo que la tarjeta muestra:
  ni el identificador ni la foto del paciente salen del motor. Reutilizar `Attention` habría obligado a
  darle una hora de cita que su pantalla no recibe.
- **`AttentionMapper` lee la fecha con `OffsetDateTime`.** Usaba `Instant.parse`, que no toma el
  `+00:00` de PostgREST en todas las versiones de Android: la tarjeta abriría una atención que falla
  con «error inesperado». Es la convención de los otros mapeadores.

**Consecuencia.** Migración `my_attentions_as_professional`. HU-32 ya no
construye la lista: agrega el ingreso, la comisión, el resumen y el filtro de fechas sobre ella. El
título del destino para el profesional pasa a «Solicitudes», porque «Solicitudes de mi zona» no
describe la segunda vista.

---

## 2026-11-03 · HU-22: el registro de lo realizado es un mensaje marcado, y solo el profesional lo escribe con la atención en curso o completada

**Contexto.** RF-09.3 y la decisión del 2026-09-08 ponen el detalle de la atención en la conversación,
y prohíben un campo suelto en otra tabla. Desde HU-21 un mensaje ya guarda autor y fecha y ningún
cliente puede editarlo ni borrarlo, pero un registro escrito como mensaje común no se distingue de «ya
llegué». Tres hechos condicionaron el plan: ninguna atención podía estar en curso antes de HU-23, no hay
ningún profesional estudiante en el remoto, y la tarjeta del paciente solo abría la atención en `ACCEPTED`.

**Decisión.** El autor eligió el 2026-11-03, y aprobó el prototipo el mismo día:

1. **Un mensaje marcado.** `messages.is_work_record`, que el motor solo deja poner al profesional de esa
   atención. Se dibuja como una tarjeta con su rótulo. El texto sigue en `content`.
2. **Se registra con la atención en curso o completada.** Con solo «en curso», quien marcara completada
   antes de escribir ya no podría dejar constancia. Antes de llegar se rechaza, porque registraría algo que
   todavía no ocurrió. Un mensaje común conserva la regla de HU-21.
3. **El estudiante ve un aviso:** que describa lo que hizo sin incluir un diagnóstico.
4. **HU-22 va antes que HU-23**, y se recorre poniendo a mano una atención de prueba en curso.

**Razonamiento.**

- **Por qué la marca no contradice la condición del 2026-09-08.** Esa condición prohíbe dispersar el detalle
  en campos de otras tablas, porque se migraría sin autoría, sin fecha y sin garantía de no haber sido
  alterado. La marca no guarda detalle: el detalle sigue en una fila con esas tres garantías. Y la vuelve
  más aditiva: FA-01 podrá copiar lo marcado a su tabla, mientras que un mensaje común no se puede separar
  de la coordinación.
- **Marca de sí o no, no un enumerado.** Hay dos clases de mensaje y ningún requisito pide una tercera.
- **La marca no se puede cambiar después.** Los clientes solo actualizan `read_at`, por la concesión de
  columna de 2026-09-12. Importa porque la contraparte sí puede actualizar la fila para marcarla leída: sin esa
  concesión, un paciente convertiría en registro un mensaje del profesional, o al revés.
- **Corregir es agregar otro registro.** No hay edición, porque un registro editable no serviría de
  constancia; la barra lo avisa antes de guardar.
- **Un registro rechazado no cierra la conversación.** `MessageError.WorkRecordNotAllowed` es distinto de
  `ConversationClosed`, y la cabecera se vuelve a consultar. Leer ese rechazo como «cerrada» habría sido falso,
  porque los mensajes comunes siguen permitidos.
- **Con el tipo de profesional desconocido, se muestra el aviso.** Si falla la lectura del perfil, a un
  enfermero le sobra una línea por un momento; a un estudiante, perderla le quitaría la única advertencia que
  tiene. El perfil solo se lee cuando se puede registrar.
- **El modo vive en la barra de mensajes**, no en una hoja aparte: reutiliza el manejo del teclado y el
  reintento que ya funcionan. Con fuente grande y el teclado abierto, la barra se desplaza dentro de su alto,
  para que guardar siga alcanzable.
- **Un registro reintentado sigue siendo registro**, y vuelve al campo en modo registro si el texto era
  inválido. Perder la marca en esos caminos dejaría una constancia convertida en un mensaje común con el
  mismo identificador.
- **Sin evento nuevo.** Un registro llega como `MESSAGE_RECEIVED`: «te escribió», nunca el contenido
  (RF-09.10). `request_push_body` no se reescribe.
- **La tarjeta del paciente abre la atención también en `IN_PROGRESS` y `COMPLETED`.** Lo pide el segundo criterio.
  `CANCELLED` queda para HU-24, porque una cita cancelada antes de aceptarse no tiene atención que abrir. La
  lista completa sigue siendo de HU-31.

**Límite que se declara.** RN-03 no se hace cumplir: un texto libre no se puede filtrar de forma fiable. El
criterio del estudiante se cumple porque nadie tiene un campo de diagnóstico en esta fase (FA-01), y el aviso
informa, no impide. La responsabilidad clínica es del profesional (RN-12).

**Consecuencia.** Migración `work_record_messages`. Un profesional que registra después de completar la
atención también le genera un aviso al paciente.

---

## 2026-11-04 · HU-23: el avance lo marca el profesional en la atención, el motor sella y arrastra lo demás, y la atención dice a dónde ir

**Contexto.** Los guardias de `services` existen desde el Sprint 1 y conocen el orden de los estados y quién los
mueve, pero nada los usaba. Al planificar aparecieron tres problemas. Cualquiera de las dos partes podía reescribir
cualquier columna de su servicio: se comprobó que un paciente cambiaba la hora de inicio. El estado de la solicitud
no seguía al de la atención, de modo que la tarjeta del paciente decía «Aceptada» con la atención en curso. Y la
pantalla de la atención no mostraba la dirección, la hora de la cita ni lo pedido: el profesional tenía que preguntar
a dónde ir por la conversación.

**Decisión.** El autor eligió el 2026-11-04:

1. **Se marca en la atención**, con un botón fijo al pie que cambia según el estado.
2. **Las dos marcas piden confirmación.** Ninguna se deshace, y la llegada avisa al paciente.
3. **Sin regla de horario para una cita.** Un límite bloquearía justo a quien llega antes de hora.
4. **El paciente lo ve al instante**, con una señal sin datos en un tema privado propio.
5. **El profesional ve la dirección exacta solo con la atención asignada o en curso.** Al completarse o cancelarse,
   solo la ciudad; lo exige `my_attention`. El paciente siempre ve la suya.
6. **La pantalla se rediseñó**, en dos vueltas de prototipo: una tarjeta con quién, cuándo, dónde y cuánto, la línea
   de tiempo del avance y lo pedido. Sin degradado en la cabecera.

**Razonamiento.**

- **Por qué el cliente actualiza la fila y no llama a una función.** Las políticas y los guardias ya deciden, y
  `.claude/rules/supabase.md` reserva las funciones para lo que una consulta no pueda resolver. Lo que tiene que ser
  atómico son los efectos, y un disparador corre dentro de la misma transacción.
- **Por qué la solicitud la mueve un disparador.** Así no hay forma de mover la atención sin mover la solicitud. El
  guardia solo lo admite si el servicio ya está en ese estado: esa fila es la prueba, como la del 2026-10-29.
- **Por qué se limitan las columnas.** Las fechas son la constancia de cuándo ocurrió la atención, y escribirlas no
  podía quedar en manos de un cliente. Quedan `status` y las tres de cancelación que HU-24 usa.
- **Un tema propio y no el de la conversación.** Se planificó reutilizarlo, y se descartó al implementar: el cliente
  entrega un mismo canal por tema (`docs/decisions.md`, 2026-10-27, HT-24), de modo que salir de la conversación cortaría
  la señal de la atención que queda debajo. Lo escuchan las mismas dos partes, con `attention_listen`.
- **Marcar dos veces no hace nada.** Un reintento tras perder la respuesta no sella otra hora ni avisa otra vez: los
  efectos solo ocurren si el estado cambió. Por eso reintentar es seguro.
- **Si otro cambió el estado, la pantalla se relee.** `ServiceError.AttentionChanged` es el motor rechazando el salto;
  no se le pide nada a la persona, salvo que tampoco se pueda releer. Un diálogo abierto sobre un paso que ya pasó se
  cierra: el mismo botón habría confirmado el paso siguiente.
- **Por qué el motor oculta la dirección y no la pantalla.** Una dirección unida a información de salud no debe
  acumularse en el historial de otra persona, y un filtro en el teléfono no lo impediría. La ciudad se conserva.
- **«Cómo llegar» abre la aplicación de mapas del teléfono**, con una intención `geo:`. No usa ningún servicio de pago.
- **El aviso de atención completada abre la atención y no dice «confirma el pago»**, porque esa acción no existe hasta
  HU-25. Esa parte del último criterio se termina de cumplir ahí.
- **No se verifica la ubicación al marcar la llegada ni se exige un registro para completar.** Lo primero exigiría
  seguir al profesional (FA-05), y HU-22 permite registrar después.

**Consecuencia.** Migración `service_progress`. Cancelar sigue sin arrastrar la solicitud: es trabajo de HU-24. El
subtítulo de la conversación se actualiza al volver a ella, no en vivo.

---

## 2026-11-04 · HT-27: una atención aparece una sola vez, las tarjetas dicen lo mismo a los dos lados y las listas se actualizan al deslizar

**Contexto.** Al recorrer HU-22, el autor no encontró en «Mis solicitudes» la atención que el aviso sí le abría: la
tarjeta decía «Aceptada», no mostraba fecha y quedaba debajo de solicitudes canceladas. Cada lista tenía además su
propia tarjeta, y el paciente perdía en Inicio el acceso a lo que acababa de acordar. Buscar y elegir el orden se
descartaron como FA-16.

**Decisión.** El autor eligió el 2026-11-04, con el prototipo aprobado:

1. **Una tarjeta aceptada pasa a «Mis atenciones» y sale de «Mis solicitudes».** Cada atención se ve una sola vez.
2. **Inicio tiene la fila «Tu atención» en los dos roles:** la que está en curso y, si no hay, la próxima asignada.
3. **«Mis solicitudes» muestra primero lo abierto** y, dentro de cada grupo, lo más reciente. Esto corrige el plan, que
   decía no agregar un orden. «Mis atenciones» conserva el de RF-13.4.
4. **Una sola tarjeta, `ServiceCard`, en las tres listas.** «Disponibles» muestra la distancia y la ciudad en lugar de la
   contraparte, porque todavía no hay acuerdo.
5. **La fecha es la de la cita; si no hay, la de inicio; antes de iniciar, la del acuerdo.** Y dice cuál es.
6. **El precio acordado reemplaza al sugerido**, y cada monto lleva su rótulo.

**Razonamiento.**

- **Se filtra por si existe un servicio, no por el estado.** Con el estado, una atención cancelada en HU-24 quedaría
  con la solicitud en `CANCELLED` y aparecería en las dos vistas.
- **`has_attention` e `is_open` viven en la vista** porque PostgREST filtra y ordena por columna, no por expresión. Y
  ordenar en el teléfono no sirve con una lista paginada (RNF-08).
- **`my_attentions` reemplaza a `my_attentions_as_professional`, con un parámetro de rol**, en lugar de sumar una función
  casi idéntica. El parámetro solo elige entre filas propias: las dos ramas comparan con `auth.uid()`, y `ADMIN` o nulo
  no devuelven nada. El plan había nombrado `my_attentions_as_patient`; se cambió al implementar.
- **El modelo de vista de «Mis atenciones» lleva como clave el lado.** Los dos roles comparten el almacén de la pantalla
  de inicio: sin clave, quien cambia de rol seguiría leyendo la lista del otro lado.
- **Deslizar relee la primera página y descarta el resto.** Así ninguna tarjeta queda con datos viejos, que era lo que
  el autor pidió; lo demás vuelve con «Ver más». Una página que venía en camino se cancela, para no caer sobre la lista
  nueva con un desplazamiento que ya no vale.
- **Un fallo al deslizar se dice; al volver a la pantalla, no.** Quien desliza pidió algo y merece la respuesta. Por eso
  el aviso encabeza la lista, donde está el dedo, y se retira con la siguiente lectura correcta.
- **Las listas no se actualizan en vivo.** Un tema por persona agregaría un disparador y una política para ganar poco: el
  aviso ya llega, la atención abierta ya se actualiza sola, y al volver se relee. «Disponibles» conserva su señal.
- **Deslizar también es una acción de accesibilidad**, porque con un lector de pantalla el gesto no siempre está
  disponible.
- **«Bs 150» lleva un espacio que no se parte**, puesto en el formateador: un monto no queda cortado entre dos líneas.
- **Las iniciales no crecen con la fuente**, porque el círculo tampoco. El nombre siempre está escrito al lado, a
  tamaño completo.
- **La fecha se escribe siempre completa.** El prototipo mostraba «Hoy, 10:02», pero exigiría un reloj en cada tarjeta
  y la pantalla de la atención tampoco lo hace; se dejó igual en las dos.

**Consecuencia.** HU-24 abre las atenciones canceladas desde «Mis atenciones» y `NegotiationEntry.Attention` desaparece,
porque nada de «Mis solicitudes» lleva ya a una atención. HU-31 agrega la calificación sobre esta lista. Una aplicación
instalada antes de esta migración deja de leer «Mis atenciones» hasta actualizarse.

## 2026-11-04 · HT-28: aceptar una oferta inmediata desde donde se comparan

**Contexto.** Al revisar HT-27, el autor sintió que aceptar seguía costando demasiados pasos: tarjeta, oferta, «Aceptar» y
confirmar. Pidió evaluar «Aceptar» en la lista y fusionar la pantalla intermedia.

**Decisión.** El autor aprobó el 2026-11-04, con el prototipo:

1. **«Aceptar» con su monto en cada oferta, no en la lista.** La tarjeta de la lista representa la solicitud y puede tener
   varias ofertas, de modo que ahí no diría a quién ni por cuánto.
2. **La pantalla de ofertas se conserva**, porque es donde llegan en vivo y se comparan. Se le quita «Ver mis solicitudes», y
   la confirmación se mantiene: aceptar congela el monto y crea el pago.
3. **«Negociar» a la vista, junto a «Aceptar».** Tocar la tarjeta también abre la negociación, pero sin el botón habría que
   adivinarlo.
4. **«Mis solicitudes» dice cuántas ofertas tiene una inmediata abierta**, con `open_offer_count`.

**Razonamiento.**

- **La oferta queda fijada al abrir el diálogo.** La lista se reemplaza con cada señal, y el monto que se confirma tiene que
  ser el que se leyó. Si cambió, el motor la rechaza y la pantalla lo dice, sin elegir otra por su cuenta.
- **El rechazo del motor dice «Esta oferta cambió»; la falta de conexión, no.** Sin conexión nada cambió, y decirlo mandaría a
  buscar una diferencia que no existe.
- **`offersRead` deja una rueda durante la primera lectura.** Sin ella, quien llega desde una tarjeta con «2 ofertas» leería
  «Buscando profesional» hasta que responda. Leer primero y entrar después lo evitaba sin un campo nuevo, pero la señal de una
  oferta que llega durante esa lectura se perdía: la pantalla solo escucha estando en la espera.
- **Se cuentan las negociaciones, no las ofertas:** la última de cada cadena, propuesta y sin respuesta. Una contraoferta no
  suma, y es lo mismo que la pantalla apila.
- **El contador no se limita en el motor a las solicitudes abiertas.** Aceptar no toca las demás ofertas, que siguen `PROPOSED`
  y ya no se pueden aceptar, así que «las demás ofertas se cerrarán» es cierto en efecto y no en su estado. La regla de qué
  tarjeta lo muestra va en `ServiceRequest.showsOfferCount`, que también deja fuera las agendadas: ya nombran a su profesional.
- **La confirmación del hilo también cambió de texto.** Decía «verás los datos de contacto», que dejó de ser cierto el
  2026-10-30, cuando se quitó el teléfono. Solo el de la tarjeta nombra al profesional: en el hilo, quien acepta puede ser el
  profesional, que aún no conoce el nombre del paciente.
- **Los botones se apilan con cualquier fuente agrandada, no por medición.** Es la misma regla de `badgeFitsBesideTitle`, y un
  texto que envuelve dentro del botón a 320 dp sigue siendo legible.

**Consecuencia.** El cliente pide `open_offer_count`, de modo que la migración va antes que la aplicación: una versión nueva sin
ella no lee «Mis solicitudes» ni la solicitud activa. Las citas agendadas no cambian. Se retiró la línea de cuántas propuestas
lleva una negociación, que el prototipo aprobado no incluye; sigue viéndose en el hilo.

## 2026-11-04 · HU-24: cancelar una atención y cerrar su conversación a los 7 días

**Contexto.** RF-10.3 deja cancelar a cualquiera de las partes antes de terminar, con un motivo. El criterio pide que el pago no
quede pendiente, pero `payment_status` no tenía un estado para eso. HU-23 había dejado escribibles las columnas de cancelación
sin cambiar el estado. Además, el autor decidió el mismo día que la conversación de una atención completada admita mensajes solo
durante 7 días.

**Decisión.** El autor eligió el 2026-11-04, con el prototipo aprobado:

1. **El pago pasa a un estado nuevo, `CANCELLED`,** en la misma transacción. Se descartó dejarlo en `PENDING`, porque cada lectura
   futura tendría que cruzarlo con el servicio, y reutilizar `DISPUTED`, porque RF-11.5 lo reserva para confirmaciones que no
   coinciden y lo manda al administrador.
2. **El motivo es texto libre, de hasta 300 caracteres.** Se descartaron las opciones predefinidas: exigen un catálogo traducido
   y ningún requisito las pide.
3. **«Cancelar atención» va al final del contenido, como botón con recuadro.** El prototipo lo dibujaba como texto y el autor lo
   pidió más notorio al aprobarlo.
4. **La atención cancelada no ofrece buscar otro profesional.** Queda como FA-17.

**Razonamiento.**

- **El motor sella quién y cuándo.** El cliente solo escribe el estado y el motivo, como ya ocurre con las fechas de inicio y
  fin. Se retiraron `cancelled_by` y `cancelled_at` de los permisos, de modo que la comprobación del autor ya no hace falta.
- **El motivo se escribe una sola vez.** Antes, cualquiera de las dos partes podía reescribirlo, también en una atención ya
  cancelada, porque la política deja actualizar la fila a las dos. Repetir la misma cancelación no hace nada, así que un reintento
  es seguro; si las dos partes cancelan a la vez, la segunda relee y ve la de la primera.
- **Un servicio cancelable siempre tiene el pago en `PENDING`,** porque confirmar exige un servicio completado. Por eso el estado
  nuevo admite la restricción de que no haya confirmaciones. Cancelar en curso anula el pago entero: RF-10.3 no prevé un cobro
  parcial aunque el profesional ya haya viajado.
- **Dos migraciones.** PostgreSQL no deja usar un valor de enumerado en la transacción que lo agrega, y el experimento corre dentro
  de una, de modo que el valor tiene que estar aplicado antes.
- **Los 7 días viven solo en el motor.** Lo deciden `conversation_is_open` y `conversation_writable_until`, que usan las políticas
  y `my_attention`. El teléfono recibe la respuesta y no calcula con su reloj, que puede estar mal.
- **Sin temporizador en la pantalla.** Si el plazo vence con la conversación abierta, el motor rechaza el envío y aparece el aviso
  de solo lectura. El mensaje queda como no enviado, igual que al cancelarse con la pantalla abierta.
- **El aviso lleva quién canceló y el servicio, nunca el motivo** (RF-09.10). El motivo está en la atención que abre.
- **El administrador puede leer el motivo,** porque ya lee la fila de `services`. INV-12 protege los mensajes, no esta columna.
- **La tarjeta de «Mis atenciones» no cambia.** Ya abre las canceladas y su píldora lo dice; agregar la fecha de cancelación exigía
  reescribir `my_attentions` sin que nadie lo pidiera.
- **El diálogo baja hasta el error.** Al 200 % en una pantalla chica el campo queda bajo el pliegue, y un rechazo que no se ve parece
  un botón que no responde.

**Consecuencia.** La migración va antes que la aplicación: una versión nueva sin ella no lee ninguna atención, porque `my_attention`
ya no trae las columnas que espera. HU-25 y HU-26 no cambian, y HU-27 y HU-28 pueden excluir los pagos cancelados por su estado. La
entrada de HT-27 anunciaba que `NegotiationEntry.Attention` desaparecería aquí: ya había desaparecido en esa misma historia. La
solicitud `05adae36` no se puede cancelar: quedó `COMPLETED` con el servicio `IN_PROGRESS` antes de HU-23, y el motor rechaza ese
salto.

## 2026-11-04 · HT-29: contraofertar el monto de la oferta vigente la acepta

**Contexto.** Al probar la negociación durante HU-24, el autor vio que una contraoferta con el mismo monto de la oferta que responde
deja la negociación abierta, aunque las dos partes ya estén de acuerdo. El remoto tenía 2 así, de ese mismo día, las dos ya en solicitudes aceptadas.

**Decisión.** El autor eligió el 2026-11-04, con el prototipo aprobado:

- **Ese monto no se envía: abre la confirmación de «Aceptar».** Al confirmar se ejecuta `accept_offer`, sin crear otra oferta. Al
  volver, el formulario sigue con lo escrito. Vale para los dos lados.
- **El mínimo del paciente va primero.** Si la oferta vigente está por debajo de su mínimo, escribir ese monto sigue mostrando el
  error del mínimo, y aceptarla sigue siendo con el botón. Se le propuso comparar primero con la oferta vigente; prefirió mantener
  una sola respuesta para todo monto bajo el mínimo.
- **El mensaje escrito no se envía, y la confirmación lo avisa** solo si hay uno, con la conversación de la atención como lugar donde
  escribirlo. Publicarlo solo habría metido una escritura en `messages` y un segundo aviso dentro de `accept_offer`.

**Razonamiento.** Decidieron además, por ser técnicas:

- **Es el caso de uso el que compara, y devuelve `CounterOfferResult.AcceptsTheOffer`.** No es un tipo de error: nada salió mal. Es un
  resultado aparte de `OfferSubmitResult` porque la primera oferta, que también usa ese, no tiene oferta vigente con la cual comparar.
- **Se compara con `compareTo`.** `150` y `150.00` son el mismo monto y `BigDecimal.equals` los da por distintos, porque mira la escala.
- **La regla también está en el motor, y responde solo a las partes.** `guard_counter_differs_from_the_offer` corre antes que la
  política de inserción. Sin el filtro por parte, cualquiera que tuviera el identificador de una oferta podía probar montos hasta dar
  con el suyo: el experimento lo reprodujo al quitarlo, con la etiqueta del guardia para el monto correcto y la denegación de la
  política para los demás. Es la misma precaución que `guard_patient_counter_floor`.
- **La etiqueta del motor no se traduce a un error de la aplicación.** Esta versión compara contra la misma lectura de la que saca la
  oferta que responde, y una oferta no cambia, así que nunca llega al motor con ese monto. Solo llegaría una versión anterior ya instalada,
  y escribir un caso para eso sería defender algo que esta versión no hace.
- **El cuerpo de la confirmación ahora se desplaza.** El texto más largo, al 200 % en una pantalla chica, no cabe, y `AlertDialog` no
  desplaza su contenido por su cuenta. Lo aprovecha también la confirmación de las tarjetas de oferta, porque es el mismo diálogo.

**Consecuencia.** Las 2 contraofertas que ya repiten su monto se quedan como están (INV-06); ninguna espera respuesta. Siguen siendo contraofertas los montos que se cruzan, como un paciente que ofrece
más de lo que pide el profesional, y una primera oferta igual al presupuesto no acepta nada, porque el presupuesto no es una oferta: si
alguno de los dos molesta, es otra historia.

**Hallazgo: ninguna prueba de diálogo medía el 200 %.** Al mirar la captura del diálogo de esta historia, salió con la letra normal.
`setContentAtDoubleFontScale` subía la escala con `LocalDensity`, y un diálogo es otra ventana, que toma su densidad de la configuración.
El ayudante ahora fija también `RuntimeEnvironment.setFontScale(2f)`, y `LargeFontTest` lo vigila. Con la escala real pasó esto:

- **El diálogo del precio de «Mis servicios» tenía un defecto real:** el campo quedaba fuera de la vista y sin forma de llegar a él, de
  modo que a 320 dp y 200 % no se podía declarar un servicio. Ahora su contenido se desplaza y baja hasta el rechazo. Se corrigió aquí
  porque corregir el ayudante dejaba esa prueba en rojo, y ninguna historia se cierra así.
- **HU-24 anotó que su prueba de «el diálogo baja hasta el error» no podía fallar.** Esta era la causa, y ahora sí falla al quitar ese
  desplazamiento, así que volvió a afirmarlo.

## 2026-11-05 · HU-37: el veredicto de un documento y la verificación aprobada avisan sin pertenecer a una solicitud

**Contexto.** Todo aviso hasta esta historia era de una solicitud: `request_push_body` y `PushSubject` (`requestId`, `recipientRole`,
`serviceTypeName`) están armados alrededor de una. El veredicto de un documento y la aprobación de un profesional no lo son: son del
perfil completo, con los mismos documentos para los roles que la persona tenga.

**Decisión.** Generalizar el único canal en vez de abrir uno aparte:

- **`requestId`, `recipientRole` y `serviceTypeName` pasan a ser opcionales en `PushSubject`.** `request_push_body` gana `p_profile_id`,
  `p_document_count` y `p_status`, y la lectura de la solicitud que todo evento anterior exigía se mueve detrás de una rama. Sigue
  siendo una sola función, vigilada por `NotificationEventParityTest` como las demás; dos funciones habrían repetido el mecanismo de
  envío y el test que lo cuida.
- **Abrir la verificación nunca cambia el rol activo.** La casilla responde a todos los roles que la persona tenga, no a uno: con
  `recipientRole` nulo, `OpenNotificationUseCase` no intenta el cambio.
- **El aviso dice solo la cantidad, nunca cuáles.** «Tus 3 documentos fueron aprobados» en vez de nombrar cada tipo, con un recurso de
  plurales. Nombrarlos habría exigido una lista que se lea bien combinada en cualquier cantidad y en los dos idiomas, y la pantalla ya
  dice el detalle al abrirse.

**Razonamiento.** Decidieron además, por ser técnicas:

- **Un disparador por sentencia, no por fila, en `verification_documents`.** Un veredicto conjunto es una sola actualización sobre
  varias filas (`ApproveDocumentsUseCase` y `RejectDocumentsUseCase` escriben un único estado para toda la selección), así que el
  disparador agrupa por `profile_id` con `referencing old table / new table`, igual que `notify_conversation_read`: de otro modo,
  aprobar tres documentos a la vez avisaría tres veces.
- **El motivo del rechazo no tiene llave.** `request_push_body` nunca lo lee para este evento; no es que se filtre y se descarte, es que
  no hay canal por el que pudiera salir (RF-09.10).
- **La aprobación del profesional es un disparador por fila sobre `professionals`,** no una llamada dentro de
  `approve_professional_verification`: sigue el mismo patrón que `queue_acceptance_push` en `services`, y responde a la transición de
  estado sin importar quién la escriba.
- **El identificador que distingue dos avisos pendientes pasa a ser el destinatario cuando no hay solicitud.** La URI del toque y la
  etiqueta de la notificación usaban `requestId`; sin uno, usan `recipientId`, de modo que un segundo veredicto del mismo perfil
  reemplaza al primero en vez de apilarse.
- **Canal propio, `VERIFICATION`.** A diferencia de los tres existentes, no sigue ni una solicitud ni un servicio.

**Consecuencia.** Todo evento nuevo que no sea de una solicitud puede apoyarse en los mismos campos opcionales en vez de abrir otro
mecanismo. `request_push_body` acumula ahora trece ramas; sigue reescribiéndose entera por el mismo motivo de siempre.

## 2026-11-22 · La plataforma deja la comisión por atención y se financia con la suscripción del profesional

**Contexto.** Hasta hoy la plataforma retenía un porcentaje configurable del monto acordado (RN-08, 10 %
inicial), que `accept_offer` calculaba y congelaba en `payments.platform_fee_bob` desde HU-19, y el
Sprint 8 planificaba el saldo de comisiones del profesional (HU-27) y su liquidación por el administrador
(HU-28). El autor cambió el modelo de negocio: la plataforma se financia con una suscripción que paga
solo el profesional, y el paciente no le paga nada. El cambio llega antes de empezar el Sprint 8, y la
comisión vive solo en el motor: el cliente no tiene una línea de código que la lea.

**Decisión.** Las tomó el autor el 2026-11-22:

- **El monto de la atención es íntegro del profesional.** La plataforma no retiene parte de él.
- **Se conserva la confirmación mutua del pago de la atención y su disputa** (HU-25, HU-26, RF-11.2 a
  RF-11.5). El administrador resuelve las disputas; ya no liquida nada.
- **Sin suscripción vigente, el profesional pierde la visibilidad y las ofertas nuevas.** No aparece en
  búsquedas, no recibe solicitudes en su bandeja ni sus avisos, no se le agenda una cita y no hace una
  primera oferta. Lo ya iniciado sigue: una negociación abierta y una atención acordada terminan.
- **Un interruptor de la plataforma y 30 días de prueba.** `platform_settings.subscription_required`
  activa la exigencia, apagado por omisión; cada profesional recibe 30 días de prueba al aprobarse su
  verificación.
- **La suscripción se cobra solo con la facturación de Google Play,** al publicar en la tienda. No se
  construye un cobro por QR ni por transferencia.

**Razonamiento.**

- **Conservar el pago de la atención.** Sostiene el objetivo específico 4, «controles de confirmación y
  validación mutua de pagos», sin reescribirlo ante el tribunal, y sigue siendo útil sin comisión: el pago
  ocurre fuera de la aplicación, y la confirmación mutua es la constancia que las dos partes tienen de él.
- **Por qué Play Billing y no otro medio.** Lo que el profesional compra son funciones de la aplicación
  —aparecer en búsquedas, recibir solicitudes, ofertar—, que la política de pagos de Google Play trata
  como servicio digital: una aplicación distribuida por Play tiene que cobrarlo con su sistema de
  facturación. El pago de la atención es un servicio físico prestado en el domicilio, y para esos la
  política prohíbe usar Play Billing; por eso sigue fuera de la aplicación, como hasta hoy. Un cobro por QR
  habría que retirarlo al publicar, porque la política no deja guiar dentro de la aplicación hacia otro
  medio de pago de un servicio digital. Bolivia figura entre los países admitidos para cuenta de
  comerciante, y el pago llega en dólares por transferencia desde Estados Unidos. Google retiene su tarifa
  de servicio sobre la suscripción; el porcentaje se confirma en Play Console al publicar.
- **Un ajuste en `platform_settings` y no una biblioteca de indicadores.** La regla la hace cumplir el
  motor, como la verificación (INV-07): un indicador en el cliente no controla nada, porque quien concede
  es la política (INV-13). `platform_settings` ya es el lugar de lo configurable —la ventana de la
  solicitud y, hasta hoy, la comisión—, y no hay dos modelos de negocio que tengan que convivir, de modo que
  un sistema de indicadores sería abstracción especulativa. Se descartó Firebase Remote Config por eso.
- **Por qué el interruptor y la prueba.** Sin la cuenta de Play nadie puede pagar, y el piloto del
  Sprint 10 corre por App Distribution. Con el interruptor apagado el piloto funciona como hoy. Con el
  interruptor encendido, la prueba de 30 días deja demostrar la regla de vigencia sin Play, y es además lo
  que recibe cada profesional nuevo en producción.
- **El precio no vive en la base.** Con Play Billing el precio del producto lo fija Play Console, por país;
  copiarlo en `platform_settings` sería una segunda fuente que se desincroniza.
- **Retirar las columnas de la comisión en vez de dejarlas en cero.** Una columna que vale cero en toda
  fila es un dato que hay que explicar y defender, y la restricción `total = comisión + profesional` se
  volvería trivial. Las filas del remoto son de prueba y sus experimentos están anotados en `plan.md`
  (HU-19, HT-29). Quitar una columna del modelo no es corregir un pago (INV-05): ningún monto acordado
  cambia.

**Consecuencia.**

- El Sprint 8 se replanifica: HT-30 retira la comisión del motor, HU-25 y HU-26 confirman el pago sin
  desglose, HU-28 queda en resolver disputas, y HU-38 agrega la vigencia del profesional con el interruptor
  y la prueba. HU-27 se retira.
- Un Sprint 11, después de la validación, publica en Google Play (FA-03 entra al alcance, condicionado a
  la cuenta de organización con D-U-N-S) y cobra la suscripción con Play Billing. La compra la verifica una
  función de servidor contra la API de Google Play —el caso 3 que `supabase.md` reserva para la recepción
  de notificaciones externas—, y las notificaciones en tiempo real de Play informan renovaciones y
  cancelaciones. La biblioteca de facturación de Google Play entra como dependencia en ese sprint,
  exigida por RF-14.4, y la credencial de la cuenta de servicio de Google vive solo en los secretos del
  servidor.
- **Play App Signing cambia la huella con la que se firma la versión de la tienda.** Su SHA-1 tiene que
  registrarse en el identificador OAuth de Android y en Firebase, o el ingreso con Google deja de
  funcionar en esa versión. El `applicationId` no cambia.
- **Riesgo.** Si la cuenta de organización no llega antes de la defensa, la compra no se demuestra; la
  regla de vigencia sí, con la prueba de 30 días y el interruptor encendido.
- Reemplaza la entrada del 2026-09-08 en lo que dice de la comisión, y la viñeta del 2026-10-29 sobre la
  comisión congelada al aceptar. La viñeta sigue valiendo para el resto del desglose: el pago nace al
  aceptar y su monto queda congelado desde ese momento.

## 2026-11-22 · `plan.md` guarda solo lo vigente, y las reglas cargan por ruta

**Contexto.** `plan.md` llegó a 543 KB y 8000 líneas: superaba el límite de lectura, de modo
que la instrucción de leerlo al inicio de cada sesión ya no se podía cumplir, y cada consulta
costaba buscar a ciegas. Además, las seis reglas de `.claude/rules/` se cargaban en todas las
sesiones, unos 100 KB, aunque `CLAUDE.md` decía que cargaban solo con los archivos que les
corresponden: Claude Code carga de forma condicional solo las reglas con un encabezado
`paths:`, y ninguna lo tenía.

**Decisión.**

- Cada sprint cerrado se movió completo, sin cambiar el texto, a `docs/sprints/sprint-NN.md`.
  `plan.md` conserva el marco, la Definición de Terminado, el índice, un resumen de cada sprint
  cerrado con sus historias y su enlace, lo pendiente sin sprint (HT-17), el sprint activo y
  los que faltan. Al cerrar un sprint se repite el movimiento.
- Las seis reglas llevan `paths:`, con los globs que su propia primera línea ya declaraba.
- `docs/decisions.md` no se divide.

**Razonamiento.**

- **Mover y no resumir.** Los sprints cerrados son evidencia académica: los experimentos SQL
  anotados con su fecha cumplen pruebas obligatorias (`testing.md`). Resumirlos los perdería;
  moverlos los conserva y saca de la lectura diaria lo que solo se consulta cuando se cita. Se
  comprobó que cada línea no vacía del original está en algún archivo nuevo.
- **`decisions.md` no se divide porque el código lo cita por ruta y fecha.** Los comentarios
  dicen «`docs/decisions.md`, AAAA-MM-DD»; repartirlo en varios archivos rompería esas citas.
  Nunca se lee entero: el índice por fecha sale de una búsqueda de `^## 20`.
- **Las citas «`plan.md`, HU-NN» siguen resolviendo.** La lista de sprints cerrados nombra cada
  historia y su archivo.

**Consecuencia.** Al planificar, ninguna regla se carga sola, porque todavía no se tocó un
archivo que coincida: `CLAUDE.md` pide leer a mano `testing.md` y, si hace falta, el glosario.
El glosario sigue pesando 41 KB por cada archivo Kotlin o SQL que se toca; recortar su columna
de uso sería el próximo ahorro, y no se hizo para no perder contexto que solo él reúne.

## 2026-11-22 · HT-30: el pago es el monto acordado, y el motor lo exige al insertarlo

**Contexto.** Al retirar la comisión (entrada de esta misma fecha), `payments.total_amount_bob` dejó de tener una
restricción que lo atara a algo: INV-10 decía «total = comisión + monto del profesional», y de esa suma ya no queda
nada. Había que decidir qué dice INV-10 ahora y cómo se hace cumplir, y qué hacer con el estado `SETTLED`, que
existía solo para liquidar comisiones.

**Decisión.** Las tomó el autor el 2026-11-22:

- **INV-10 pasa a decir que el total del pago iguala `services.final_amount_bob`,** y lo hace cumplir un disparador
  `before insert` en el motor, `payments_guard_total_matches_service`. Al actualizar sigue el guardia de congelado,
  que ya impedía cambiar `total_amount_bob`.
- **`payment_status` se recrea sin `SETTLED`,** y con él salen `settled_at` y su restricción.

**Razonamiento.**

- **Disparador y no convención.** Hoy solo `accept_offer` inserta pagos, así que la regla se cumpliría sola. Pero la
  regla que sostiene el dinero es del motor y no de quien llame (CLAUDE.md, INV-10), y HU-28 o una pasarela (FA-02)
  podrían agregar otro escritor. Se probó que discrimina: un total igual al del servicio pasa y uno distinto se rechaza.
- **Conservar `total_amount_bob` en vez de leerlo del servicio.** Un pago que no dice cuánto registra no sirve a una
  pasarela, que reporta el monto que cobró; y el disparador convierte la duplicación en un dato que no puede
  desviarse. El motor impide además que el servicio cambie su monto (INV-04), de modo que la igualdad no se rompe
  después.
- **Recrear el tipo en vez de prohibir el valor.** PostgreSQL no borra un valor de un enumerado. Dejarlo habría
  obligado al guardia a prohibirlo para siempre y al cliente a modelar o ignorar un estado que nunca ocurre. Es el
  mismo camino que `document_type` (2026-10-05) y `device_platform` (2026-09-12), y es barato ahora: ninguna de las 7
  filas del remoto lo tenía.
- **Retirar las columnas y no ponerlas en cero.** Ya razonado en la entrada de la comisión.

**Consecuencia.** El enumerado de Kotlin de HU-25 nace sin `SETTLED`. HU-28 decide qué estado deja «no se pagó», que
hoy `payment_status` no tiene. `guard_payment_confirmation` se reescribió entera sin su rama de liquidación, como en
HU-24, para que la última migración que la define sea también la vigente. El administrador sigue pudiendo escribir
cualquier estado que la restricción admita: HU-28 lo acota.

## 2026-11-23 · HU-25: el paciente confirma que pagó, una vez, y el motor sella cuándo

**Contexto.** RF-11.2 pide que el paciente confirme el pago indicando el medio, y RF-09.7 que al profesional
le llegue un aviso. La guarda de pagos ya dejaba al paciente escribir su lado, pero con tres huecos: el teléfono
ponía la fecha, el paciente podía deshacer su confirmación, y nada exigía el medio.

**Decisión.** Las tomó el autor el 2026-11-23:

- **Se confirma en la pantalla de la atención,** con «Confirmar que pagué» fijo al pie cuando la atención está
  completada y el pago pendiente, y un diálogo con el monto y el medio. No hay pantalla de pago propia.
- **Medios: efectivo y QR o transferencia,** sin uno preseleccionado. La pasarela no se ofrece (FA-02).
- **La confirmación es definitiva.** Un desacuerdo se resuelve con la disputa (HU-26, HU-28), no editando.
- **El aviso lleva el nombre del paciente, el monto y el medio,** y abre la atención.
- **El profesional ve la confirmación bajo el monto, sin botón:** «Confirmar que cobré» es HU-26.
- **El pago no entra en la línea de tiempo,** que sigue siendo el ciclo de la atención.

**Razonamiento.**

- **Escritura directa y no una función.** Igual que marcar llegada y cancelar: el cliente envía el estado y el
  medio, y el motor sella la hora con `stamp_payment_confirmation`, como `stamp_service_progress`.
- **La guarda decide por transición, no por columna.** El paciente solo pasa de `PENDING` a `PATIENT_CONFIRMED`
  con `CASH` o `DIRECT_QR`; nadie escribe la hora ni los campos de pasarela. El profesional solo mueve el estado
  hacia `BOTH_CONFIRMED`: el disparador que sella la hora actúa sobre cualquier paso a `PATIENT_CONFIRMED`, y sin
  esa regla el profesional habría podido fabricar la confirmación del paciente. Lo encontró el diseño de los
  experimentos, antes de aplicar la migración.
- **La cancelación pasa antes que las reglas de las partes.** `cancel_payment_with_service` corre con los claims
  de quien cancela, así que la guarda la ve como escrita por esa parte; sin el paso previo, la regla nueva del
  paciente habría rechazado su propia cancelación.
- **El aviso se encola con `after update` y no con `after update of patient_confirmed_at`.** Esa columna la pone
  otro disparador y nunca va en el `SET` del cliente, y una lista `OF` solo se dispara con las columnas que la
  sentencia nombra: el aviso no habría salido nunca.
- **El aviso nombra también el tipo de servicio.** El texto aprobado no lo llevaba, y
  `NotificationContentTest.theLockScreenVersionNeverShowsTheServiceType` lo exige para todo aviso de una
  solicitud: el profesional puede tener varias atenciones con el mismo paciente. La regla es anterior a esta
  historia, así que se corrigió el texto y no la prueba: «Ana Quispe confirmó que te pagó Bs 35,00 en efectivo
  por Aplicación de inyectables. Confirma el cobro.».
- **`paymentMethod` entra a la lista de `send-push`.** La función solo deja pasar claves conocidas
  (2026-10-16), así que el medio exige volver a desplegarla.

**Consecuencia.** HU-26 parte de una guarda que ya admite el paso del profesional a `BOTH_CONFIRMED`, y sella su
hora del mismo modo. La señal en vivo de la atención también suena al cambiar el pago. `request_push_body` sigue
reescribiéndose entera, ahora con catorce eventos.

## 2026-11-24 · HU-26: el profesional responde una vez a lo que declaró el paciente

**Contexto.** RF-11.3 pide que el profesional confirme haber recibido el pago, y RF-11.5 que, si las
confirmaciones no coinciden, el pago quede en disputa para el administrador. La guarda de HU-25 ya admitía el paso
del profesional a `BOTH_CONFIRMED`, pero no sellaba su hora y cerraba toda escritura de `DISPUTED`
(`dispute_requires_the_guarded_resolution_path`), a la espera de esta regla.

**Decisión.** Las tomó el autor el 2026-11-24:

- **Dos botones al pie** cuando el paciente ya confirmó: «Confirmar que cobré» y «No recibí el pago», con borde
  rojo. Cada uno abre su diálogo, y los dos son definitivos.
- **La disputa no lleva motivo.** El hecho es el desacuerdo, y el administrador no lee texto libre fuera de la
  conversación.
- **El profesional responde solo después del paciente.** Con el pago pendiente no hay dos confirmaciones que
  contrastar. El paciente que nunca confirma queda para HU-28.
- **Avisos: solo al paciente, cuando queda en disputa.** Nadie recibe aviso cuando confirman ambos: la atención
  abierta se relee sola. RF-09.7 se corrigió en ese sentido.
- **`payments.disputed_at`**, sellada por el motor, para que HU-28 muestre cuándo se abrió.
- **El profesional lee que el monto es íntegro suyo** bajo el chip del cobro (RF-11.1, INV-10).

**Razonamiento.**

- **Escritura directa, como en HU-25.** El cliente envía solo el estado; `stamp_payment_confirmation` sella
  `professional_confirmed_at` al pasar a `BOTH_CONFIRMED` y `disputed_at` al pasar a `DISPUTED`, siempre desde
  `PATIENT_CONFIRMED`. Nadie escribe esas horas: lo rechaza la guarda.
- **La guarda decide por transición.** Del profesional solo admite `PATIENT_CONFIRMED` → `BOTH_CONFIRMED` o
  `DISPUTED`; cualquier otro origen es `professional_answers_a_patient_confirmed_payment_once`, que el cliente lee
  como «la atención cambió» y relee. Eso deja una sola respuesta: confirmado no pasa a disputa, ni disputa a
  confirmado; deshacerlo es del administrador.
- **`professional_confirmed_at` sigue significando «cobró».** Reutilizarla para la disputa la habría hecho decir dos
  cosas opuestas según el estado, y la resolución de HU-28 habría borrado cuál de las dos fue.
- **`confirmations_match_status` exige en cada estado exactamente las horas que alcanzó.** Una disputa tiene la del
  paciente y la propia, nunca la del profesional. HU-28 la reescribirá cuando defina cómo queda un pago resuelto.
- **El aviso no necesita volver a desplegar `send-push`.** Lleva nombre, monto y tipo de servicio, claves que la
  función ya deja pasar.

**Consecuencia.** El ciclo de confirmación queda completo del lado de las partes; lo que falta es del
administrador. HU-28 parte de pagos en `DISPUTED` con `disputed_at`, y tiene que decidir dos cosas: cómo queda un
pago resuelto en cada sentido, y qué hacer con el que el paciente nunca confirma. `request_push_body` sigue
reescribiéndose entera, ahora con quince eventos.

## 2026-11-24 · HU-28: el pago se declara en cualquier orden y el administrador resuelve la disputa una vez

**Contexto.** RF-11.7 pide que el administrador revise los pagos en disputa y los resuelva en cualquiera de los dos
sentidos, dejando registro. Al planificarla, el autor observó que el orden de HU-25 y HU-26 bloqueaba sin necesidad:
el profesional que ya cobró tenía que esperar a que el paciente hablara primero. Además, la guarda dejaba pasar al
administrador sin revisar nada, de modo que podía reescribir cualquier pago.

**Decisión.** Las tomó el autor el 2026-11-24:

- **Declara primero quien sea.** Si es el paciente, el profesional confirma o niega, como en HU-26. Si es el
  profesional, elige el medio, su parte queda cerrada y al paciente le llega un aviso para aceptarlo; el paciente no
  puede negarlo. El cambio va dentro de HU-28, que pasa de 3 a 8 puntos.
- **El profesional no declara primero que no cobró.** El paciente que nunca confirma queda como FA-21.
- **Dos estados finales para la resolución:** `RESOLVED_PAID` y `RESOLVED_NOT_PAID`, con `resolved_at` y
  `resolved_by` sellados por el motor. «No pagado» es un registro final: la plataforma no cobra ni vuelve a pedir.
- **La resolución es definitiva,** con un diálogo antes, y sin nota del administrador.
- **El administrador llega desde su Inicio** a la lista de disputas, de la más antigua a la más reciente, y de ahí al
  detalle, donde ve el correo de las dos partes para preguntarles; nunca la conversación.
- **A cada parte le llega «Pago revisado»** con el sentido. Al administrador no se le avisa una disputa nueva.

**Razonamiento.**

- **Un estado propio para el cobro declarado primero.** `PROFESSIONAL_CONFIRMED` lleva solo la hora del profesional;
  al aceptar, el motor sella la del paciente y el pago llega a `BOTH_CONFIRMED`. INV-09 sigue en pie: ninguna
  declaración sola cierra el pago, y el profesional no puede pasar su propio cobro a `BOTH_CONFIRMED`.
- **Una resolución no es una confirmación.** Darla por pagada con `BOTH_CONFIRMED` habría dicho que las dos partes
  coincidieron, y devolverla a `PENDING` habría reescrito la historia (INV-05) y repetido la disputa sin fin.
- **El tipo se rehace, no se extiende.** `ALTER TYPE ... ADD VALUE` no deja usar el valor nuevo en la transacción
  que lo agrega, y los experimentos corren dentro de `begin … rollback`. Como en HT-30, se rehace el tipo; antes salen
  `my_attention`, que lo devuelve, y `payments_notify_change`, que es `after update of status`.
- **El administrador deja de saltarse la guarda.** Ahora solo pasa `DISPUTED` a una de las dos resoluciones, sin
  tocar el medio ni ninguna hora. Lo encontró la planificación: desde el primer esquema, `is_admin()` devolvía la fila
  tal como llegara.
- **La lista es una vista con el filtro de `is_admin()`.** Corre con los permisos de quien consulta, que ya dejan al
  administrador leer cada tabla; el filtro impide que una parte lea por ella el correo de la otra. No es
  auto-actualizable, y aun así se le quita todo a `authenticated` salvo `select`.
- **«Pago revisado» va en dos envíos.** `recipientRole` es uno por cuerpo, y cada parte lo abre con su rol. El sentido
  viaja en `status`, una clave que `send-push` ya deja pasar: no hay que volver a desplegarla.
- **Aceptar el cobro no lleva diálogo.** Solo da la razón a lo que ya quedó registrado.
- **«Se pagó» y «No se pagó» tienen el mismo peso visual,** para no inclinar al administrador.

**Consecuencia.** El ciclo de confirmación queda completo para las partes y para el administrador. HU-31 y HU-32
filtran por estado: `BOTH_CONFIRMED`, `PROFESSIONAL_CONFIRMED` y `RESOLVED_PAID` son pagos cobrados.
`request_push_body` sigue reescribiéndose entera, ahora con diecisiete eventos.

## 2026-11-24 · HU-38: la vigencia la decide el motor donde empieza algo nuevo, y lo ya iniciado sigue

**Contexto.** RF-14.5 pide que el profesional sin suscripción vigente no aparezca en búsquedas, no reciba solicitudes
ni sus avisos, no se le agende una cita y no haga una primera oferta, mientras sus negociaciones abiertas y atenciones
acordadas siguen. La propuesta de `plan.md` era sumar la vigencia a las reglas que ya filtran al profesional. Al
planificar se vio que esas reglas están también en el camino de lo ya iniciado: la política de inserción de ofertas
llama a `professional_may_offer_on` en **toda** oferta del profesional, contraofertas incluidas, y
`professional_directory` lo leen la ficha, los nombres en las ofertas del paciente, los avisos y las calificaciones.

**Decisión.** Las tomó el autor el 2026-11-24:

- **La bandeja del profesional vencido conserva las solicitudes en las que ya ofertó.** Solo se ocultan las nuevas.
- **La ficha sigue visible.** «Agendar cita» muestra el aviso que ya existe de «sin horarios», y crear la cita se
  rechaza como `professional_unavailable`: el paciente no se entera de la suscripción del profesional.
- **El interruptor se enciende y se apaga por SQL**, para el recorrido y la demostración, y cada cambio se anota en
  `plan.md`. El vencimiento se muestra corriendo por SQL el fin de la prueba, y después se restaura.
- **Con el interruptor apagado el profesional no ve nada de la suscripción.**
- **«Mi suscripción» es una pantalla propia**, que se abre desde una fila del Inicio y otra de Configuración; HU-39
  le agregará la compra.
- **La primera oferta se rechaza con su motivo, y la bandeja del vencido lo avisa arriba.**
- **La fila del Inicio es neutra mientras vale y toma el tono de pendiente al vencer.** Sin aviso previo (FA-20).

**Razonamiento.**

- **Una regla propia, consultada solo donde empieza algo nuevo.** `professional_has_valid_subscription` la leen la
  búsqueda, la bandeja, los destinatarios del aviso, los horarios reservables y la creación de la cita. Ponerla en el
  directorio o en `professional_covers_for` habría cortado las contraofertas de un hilo abierto y vaciado los nombres
  del profesional en las ofertas que el paciente todavía puede aceptar.
- **La primera oferta, por un disparador y no por la política.** Una política rechaza con el error genérico de
  seguridad por fila; el disparador `before insert`, que corre antes que el `with check`, nombra `subscription_expired`
  y la aplicación puede decir por qué. Solo mira las filas del profesional sin `parent_offer_id`.
- **Nadie consulta la vigencia ajena.** La función se revoca a los clientes; el profesional lee la suya con
  `my_subscription`, un definidor fijado a `auth.uid()`.
- **Los períodos, solo el motor (INV-18).** `subscription_periods` tiene una única política, de lectura propia, y se
  revocan las escrituras a los clientes. La prueba la crea un disparador en la transición a `APPROVED`, una por
  profesional por un índice único parcial: una segunda aprobación, después de que un documento lo devolvió a
  `PENDING`, no la renueva. Los ya aprobados la reciben contada desde la migración.
- **`subscription_source` nace con `TRIAL` solo.** `PLAY_BILLING` entra en el Sprint 11 con su compra; agregar un
  valor después no obliga a rehacer el tipo, porque ninguna transacción lo usará en la misma migración.
- **El interruptor como dato, no como migración.** Encenderlo para una demostración y apagarlo después no es un cambio
  de esquema, y una migración por cada cambio dejaría que `db reset` reprodujera el último que quedó.
- **Apagado, nada que mostrar.** Una fecha de fin que no cambia nada le diría al profesional algo falso; la prueba
  igual se crea al aprobarse (RF-14.2).

**Consecuencia.** El Sprint 10 corre con el interruptor apagado. Los profesionales que se aprueben durante el piloto
tendrán la prueba vencida cuando se encienda el cobro: HU-39 decide si les da una nueva al activarlo. Una solicitud
agendada a un profesional que vence antes de responder no recibe oferta y expira a la hora de la cita, como cualquier
cita sin acuerdo.

## 2026-11-25 · El entorno local se levanta reducido y se borra entero al terminar

**Contexto.** El cierre del Sprint 8 pedía `db reset` y `db diff --linked`, con Docker. El autor lo encendió con dos
condiciones: cuidar la memoria del equipo, que tiene 8 GB, de los que Docker toma 4; y que al terminar no quedara nada
de la prueba en Docker, cuyo peso no debía pasar de los 708,5 MB con que empezó. El `README.md` decía lo contrario:
levantar sin Studio, conservar las imágenes, de unos 6 GB, porque se descargan una vez, y no usar nunca
`docker image prune -a` con la pila detenida.

**Decisión.** La pila local se levanta con `-x studio,postgres-meta,logflare,vector,imgproxy,mailpit`. Al terminar se
corre `supabase stop --no-backup` y se borran por nombre solo las imágenes de `public.ecr.aws/supabase/`, con `docker
rmi`.

**Razonamiento.**

- **Lo que queda es lo que las migraciones necesitan.** La base, `gotrue`, `storage-api` y `realtime` crean los
  esquemas `auth`, `storage` y `realtime`, sobre los que las migraciones escriben políticas. PostgREST y Kong sostienen
  la API. `edge-runtime` es donde corre `db diff`. Lo excluido solo sirve a la interfaz web o a los registros. Así son
  siete contenedores y 5,8 GB de imágenes.
- **Borrar por nombre y no con `prune`.** `docker image prune -a` borra también las imágenes de otros proyectos; ese
  día había una, `welcome-to-docker`, que no es de Salud en Casa. `--no-backup` se lleva los volúmenes de datos, que
  son de prueba y se recrean en el siguiente `start`.
- **Se acepta volver a descargar.** El entorno local se usa una vez por sprint, al cerrarlo, y el disco del equipo
  importa más que los minutos de descarga. El disco virtual pasó de 4,8 GB a 255 MB en unos 40 segundos, cuando Docker
  Desktop devolvió los bloques liberados.

**Consecuencia.** El `README.md` describe las dos formas: la habitual, que conserva las imágenes, y esta, que no deja
nada. La regla de no usar `prune -a` con la pila detenida sigue en pie.

---

## 2026-11-25 · HT-32: «Mis servicios» muestra lo declarado y abre el catálogo en un selector

**Contexto.** El autor pidió revisar «Mis servicios» porque el catálogo, hoy de 12 tipos, puede crecer mucho. HU-10 había
dejado lo declarado y lo que falta declarar en una sola lista de tarjetas de 165 a 210 dp, con un diálogo de precio por
cada «Declarar» y una recarga completa de la pantalla después de cada uno. Con 4 servicios declarados, el catálogo ni
asomaba en la primera pantalla, y no había búsqueda. Se presentaron dos prototipos en el lienzo «Mis servicios —
prototipos de lista escalable»: A, una pantalla con dos pestañas y búsqueda, y B, una lista corta y un selector del
catálogo. El autor eligió B el 2026-11-25 y aprobó el plan y el prototipo ese día.

**Decisión.**

1. **La pantalla principal muestra solo lo declarado**, en filas de unos 72 dp. El precio es un botón que abre el diálogo
   de siempre, de modo que cambiarlo cuesta un toque; la descripción y «Quitar servicio» viven en la fila expandida. Un
   botón «Agregar servicios» queda fijo al pie, fuera de la lista.
2. **El catálogo se abre en un selector a pantalla completa**, con búsqueda por nombre sin distinguir tildes ni
   mayúsculas, una sola lista alfabética de lo que falta declarar y selección múltiple.
3. **Lo elegido se declara en un solo `insert`, al precio de referencia que el caso de uso lee del catálogo**, nunca de
   la pantalla. Las filas nuevas quedan marcadas «Nuevo» y un aviso pide revisar sus precios.
4. **El catálogo se lee completo y se filtra en el teléfono, con el tope de lectura en 500** (antes 100).
5. **El selector es un estado de `MyServicesViewModel`**, no una ruta aparte. El botón atrás lo cierra a él y no a la
   pantalla.
6. **Lo escrito reemplaza el contenido en su sitio**, sin pasar por «Cargando».
7. **Una negativa que dice que el catálogo se movió** (`ServiceAlreadyDeclared` o `ServiceTypeUnavailable`) se contesta
   releyendo con el selector abierto: lo elegido que sigue ofrecido queda elegido, el resto se descarta y la pantalla
   lo dice.
8. **La búsqueda de la lista principal aparece solo con más de 8 declarados.** Por debajo no recorta nada, aunque tenga
   texto.

**Razonamiento.**

- *Uno solo por escritura y todo o nada.* Un `insert` de varias filas es una sola sentencia: si un tipo ya estaba
  declarado, el índice único la rechaza entera y no queda ninguno de los otros. Medio lote declarado con un error sobre
  la otra mitad era peor que fallar limpio. **Verificado el 2026-11-25 contra el remoto**, dentro de una transacción con
  `rollback`, como un profesional sin servicios: el `insert` de tres tipos con uno ya declarado falló con
  `unique_violation` y dejó 0 de los otros dos, y el control, los mismos dos sin el repetido, dejó 2. El profesional no
  quedó con filas después.
- *El precio sale del catálogo que el caso de uso relee.* La pantalla no tiene cómo mandar un precio; lo que el
  profesional ve en el selector es lo que el caso de uso va a declarar, y el caso de uso lo lee otra vez antes de
  escribir. Un tipo que dejó el catálogo mientras el selector estaba abierto se rechaza con `ServiceTypeUnavailable`: la
  clave foránea no mira `service_types.active`, y sin esa comprobación se declararía un tipo que ningún paciente puede
  buscar.
- *Declarar al precio de referencia sin confirmar cada uno.* RF-05.1 pedía que el profesional confirmara un número en
  vez de inventarlo; con 6 servicios eran 6 diálogos y 6 recargas. Lo que se conserva de esa intención es que el número
  nunca lo inventa la pantalla y que revisarlo cuesta un toque; lo que se pierde es la confirmación individual, y la
  marca «Nuevo» con el aviso es lo que la compensa. **Es la decisión del autor, tomada con esa alternativa delante.**
- *Filtrar en el teléfono, con tope.* El catálogo es dato de referencia que mantiene el administrador y la pantalla ya lo
  leía entero en una consulta. Con el tope en 100 y el catálogo creciendo, los tipos pasados del 100.º, por orden de
  nombre, habrían desaparecido sin un error, y un filtro local sobre una lectura con tope da falsos «sin resultados»,
  que es el argumento de FA-16. Se sube a 500 (unos 80 KB) y se anota FA-22: pasado de unos 300 tipos la búsqueda se
  mueve al motor, con paginación. La lista de la pantalla sigue siendo una lectura acotada, así que RNF-08 se cumple;
  lo que no es hoy es una lista paginada.
- *Un estado de la misma pantalla.* Una ruta aparte habría pedido devolver los identificadores declarados para marcar
  «Nuevo» y volver a leer la lista al regresar. Con un solo estado, declarar relee una vez y cierra el selector.
  `LoadedServices` guarda el estado de desplazamiento y la fila abierta por encima del cambio entre lista y selector,
  para que cerrar el selector devuelva la lista donde estaba.
- *Sin «Cargando» al escribir.* Una lista de quince filas leída desde arriba obliga a bajar de nuevo. `reread` cambia el
  contenido en su sitio y solo `load()`, el de la primera carga y el de «Reintentar», pasa por «Cargando». La prueba
  `aWriteNeverPassesThroughTheLoadingState` lo fija.
- *Releer con el selector abierto cuando el catálogo se movió.* Reintentar con la misma selección fallaría igual.
  Descartar de la selección lo que ya no se ofrece es lo único que deja un segundo toque con salida.

**Alternativas descartadas.**

- **A, dos pestañas.** Más barata y sin pantalla nueva, pero el catálogo plano vuelve a ser largo pasada unas 30 o 40
  entradas, y declarar seguía siendo un diálogo por servicio.
- **Categorías en el selector.** Eran 8 puntos y una migración con una columna nueva en `service_types` y una línea en
  RF-05.1; el autor las descartó (5 puntos). Sin ellas no hay cambio de esquema. Las categorías servirían también a los
  selectores del paciente (FA-23).
- **Pedir el precio de cada servicio tras elegir.** Conserva la confirmación, pero le quita al selector la mayor parte
  de su ventaja.
- **Buscar en el motor, con paginación.** Escala sin tope, pero suma una función SQL con búsqueda sin tildes, cursor y
  carga por páginas. Se difiere a FA-22.

**Consecuencia.**

- `DeclareServiceUseCase`, `ServiceEditor.Declaring` y el diálogo de precio al declarar desaparecen; el diálogo de precio
  sigue solo para cambiar el precio de un servicio ya declarado. Se conservan las decisiones del 2026-10-09: lo declarado
  y lo que falta se leen en dos lecturas, y el estado vacío es un bloque de la pantalla y no una variante. La prueba que
  protegía ese bloque, `withNothingDeclaredTheEmptyBlockAndTheCatalogAreBothReachable`, ahora mira «Agregar servicios».
- `CatalogError` gana `ServiceTypeUnavailable` y `NothingSelected`. El texto de `ServiceAlreadyDeclared` dejó de mandar
  «a la lista de arriba», que ya no existe.
- El tema define `inverseSurface` e `inverseOnSurface`, que el aviso pasajero lee. Antes los completaba Material.
- El subtítulo pasó a «Declara qué atenciones prestas y a qué precio.»; «Quitar servicio» va en el color de error, como
  los destructivos de la cuenta; la duración se muestra corta («45 min», «1 h», «4 h») con un espacio sin salto, y la
  oración larga de la tarjeta se retiró.
- `GroupedRow` y `SearchField` son componentes compartidos. Las vistas previas de «Mis servicios» van sobre un `Surface`
  con el fondo del tema: la aplicación lo pinta con su `Scaffold` y una vista previa no, y en oscuro el texto claro
  quedaba sobre blanco.

## 2026-11-25 · HU-41: una oferta marcada como la última solo se acepta o se rechaza

**Contexto.** El autor pidió una casilla en el hilo de negociación para que cualquiera de las dos partes diga «este es
mi último precio». La otra parte, al recibirla, solo puede aceptarla o rechazarla. Hasta aquí una negociación seguía
mientras alguno respondiera con otro monto, y ninguna parte tenía cómo cerrar la conversación sin rechazar.

**Decisión.**

1. **`request_offers.is_final`**, un booleano que nace en `false` y queda fijo con el resto de la oferta.
2. **Un disparador antes de insertar rechaza la respuesta a una última oferta** con `final_offer_admits_no_counter`.
   Aceptar y rechazar no cambian.
3. **La casilla va solo en el hilo**: en la primera oferta del profesional y en cada contraoferta de los dos. No va al
   publicar la solicitud.
4. **El aviso push no cambia** (FA-24), y **enviar una última oferta no pide confirmación**: el texto bajo la casilla
   y el botón «Enviar última oferta» avisan antes de enviar.

**Razonamiento.**

- *Fija como el resto de la oferta.* Una última oferta que se pudiera desmarcar sería un farol que el motor ayuda a
  hacer. INV-06 ya congela el monto y el mensaje, y la marca es parte de lo que se ofreció.
- *Un disparador y no una condición en la política.* Igual que en HT-29, la política solo sabe negar con el error
  genérico de seguridad a nivel de fila, y la regla tiene que valer para cualquier cliente y no solo para esta
  pantalla. El caso real es una versión instalada antes de HU-41, que no lee la marca y sigue mostrando «Contraofertar».
  El error con nombre solo lo recibe una de las dos partes del hilo, como en `guard_counter_differs_from_the_offer`,
  para no darle a nadie más un canal sobre el hilo ajeno.
- *No hay carrera que atender en la pantalla.* El plan suponía que la otra parte podía mandar su última oferta
  mientras la persona escribía una contraoferta. Eso no puede pasar: el hilo va por turnos, y cuando es el turno de
  uno el otro no puede agregar nada. Además la marca se fija al insertar la oferta y la pantalla la lee junto con ella.
  Por eso el modelo de vista no relee ante este error, y se retiró el criterio 7 del plan. El comentario de la migración
  ya aplicada todavía nombra esa carrera, y no se editó porque una migración aplicada no se edita. El nombre del disparador lo ordena antes de las otras guardas de inserción, que corren por
  orden de nombre, así que una contraoferta a una última oferta oye esta razón y no la del piso.
- *Aceptar y rechazar no se tocan.* Responder una última oferta es exactamente lo que ya hacían `accept_offer` y la
  política de rechazo, así que cambiarlos solo agregaría código.
- *Solo en el hilo.* Marcar el presupuesto al publicar exigiría que el profesional pudiera aceptar una solicitud sin
  ofertar, y `accept_offer` trabaja sobre una oferta. El paciente que no quiere pasar de 50 contraoferta 50 con la
  casilla marcada: un paso más, sin operación nueva. **Lo eligió el autor con esa alternativa delante.**
- *El aviso queda como está.* Cambiar su título exige redefinir `request_push_body` otra vez, y el hilo muestra la marca
  al abrirlo. **Decisión del autor.**

**Alternativas descartadas.**

- **Marcar el presupuesto de la solicitud como final.** Es otra historia, de unos 8 puntos más.
- **Un diálogo de confirmación al enviar.** Protege contra un toque accidental, a costa de un paso más en cada oferta
  final; enviar una contraoferta común tampoco se confirma.
- **Ocultar el botón «Contraofertar» solo en la pantalla.** Cualquier otro cliente podría seguir negociando, y la
  pantalla que pierde la carrera no sabría por qué la rechazaron.

**Consecuencia.**

- `my_request_offers` devuelve `is_final`, así que se borró y se creó de nuevo. El profesional lo lee directo de la
  tabla.
- `OfferThread.canCounter` decide si «Contraofertar» aparece. `SubmitCounterOfferUseCase` rechaza sin red la respuesta
  a una última oferta, con `OfferError.FinalOfferAdmitsNoCounter`, aunque la pantalla nunca le ofrezca ese camino. Es la
  regla del dominio, igual que el piso del paciente.
- RN-05 sigue valiendo: responder con el mismo monto es aceptar. Ante una última oferta ya no hay formulario, así que
  esa regla no se cruza con esta.

## 2026-11-26 · HU-29: el paciente califica desde una tarjeta de la atención, una sola vez, y el autor no se lee de la tabla

**Contexto.** `reviews` existe desde el Sprint 0 con sus políticas, su unicidad por servicio y autor, el rango de 1 a 5
y el disparador que recalcula la reputación, y la ficha ya muestra los comentarios por `professional_reviews`
(HU-12). Lo que faltaba era la pantalla para escribir una calificación y dos cosas del motor: nada impedía que un
cliente pusiera su propia fecha ni la dejara oculta, y la tabla se podía leer entera, con el autor de cada
calificación.

**Decisión.**

1. **La calificación vive en una tarjeta de la atención completada**, con cinco estrellas. Tocar una abre
   «Calificar la atención» con esa estrella ya elegida, el comentario y el envío al pie. Después, la atención muestra
   «Tu calificación» y no ofrece cambiarla.
2. **El comentario es opcional** (hasta 1000 caracteres, contados por puntos de código como `char_length`); las
   estrellas no.
3. **Enviar pide confirmación**, porque la calificación es permanente y pública.
4. **Sin plazo** para calificar, **sin aviso push** al profesional (FA-25), y **el profesional no ve en su atención lo
   que le calificaron**. La marca «Por calificar» de «Mis atenciones» la trae HU-31.
5. **El servicio y el destinatario salen de la atención** tal como el motor la lee para quien llama, nunca de la
   pantalla: `SubmitReviewUseCase` relee, y rechaza lo que no sea el paciente de una atención completada y aún no
   calificada, antes de llegar a la red.
6. **Migración `hu29_rate_the_professional`:** un disparador sella `created_at` y deja `visible` en verdadero para
   quien llama; `my_attention` devuelve la calificación propia (puntaje, comentario, fecha); y la tabla `reviews`
   solo la lee su autor, además del administrador.

**Razonamiento.**

- *Tarjeta y pantalla aparte, y no el formulario dentro de la atención.* `AttentionScreen` ya pasa de 2000 líneas y
  lleva los botones del pago al pie; un teclado sobre eso, al 200 % de fuente y a 320 dp, no deja ver qué se escribe.
  La pantalla propia la reutiliza HU-30 para la otra dirección. Cinco estrellas de 48 dp son 240 dp, lo que deja la
  tarjeta a 320 dp, así que **no crecen con la fuente**.
- *La estrella vacía es un contorno.* El conjunto de iconos del proyecto no trae uno, y una estrella rellena en gris
  distinguiría la elegida de la vacía solo por el color. Se dibuja un vector propio. Se vio al abrir la vista previa,
  que es lo que las pruebas de interfaz no ven.
- *Los errores del motor se traducen sin errores con nombre.* Una atención completada ya no puede cancelarse, así que
  los rechazos de la política solo los ve un cliente desactualizado. La unicidad (`reviews_service_id_author_id_key`)
  dice «Ya calificaste» y el rechazo de seguridad a nivel de fila dice «No puedes calificar esta atención».
- *El disparador solo actúa con quien llama.* Igual que `stamp_offer_created_at`: un definidor o la clave de
  servicio, que no tienen quien llama, conservan lo suyo. Ocultar una calificación es un acto de moderación y es de
  ellos. Medido: un insert con `created_at` de 2020 y `visible = false` quedó con la fecha de hoy y visible.
- *El autor no se lee de la tabla.* **Esto lo encontró el experimento y lo decidió el autor.** Con las dos políticas de
  lectura que tenía `reviews`, cualquier usuario veía todas las calificaciones públicas de un profesional con su
  `author_id`, y el profesional calificado veía quién lo calificó: el paciente de esa atención, por su `service_id`.
  La decisión del 2026-10-11 («sin su autor») la sostenía la proyección, pero la tabla seguía contestando. Se
  retiraron `reviews_select_visible` y el brazo del destinatario de `reviews_select_own`: la ficha lee por
  `professional_reviews` y `my_attention` lee como definidor, así que ninguna pantalla leía la tabla como quien llama.
  Importa más por HU-30, donde el profesional califica a ese mismo paciente: ver antes lo que recibió invita a la
  represalia.
- *El profesional no ve la calificación que recibió.* Mostrarla en su atención la ataría al paciente con nombre.

**Alternativas descartadas.**

- **Todo en la pantalla de la atención.** El formulario competiría con los botones del pago y con el teclado.
- **Un diálogo para elegir las estrellas y el comentario.** A 320 dp el diálogo deja unos 230 dp, y cinco estrellas de
  48 dp no caben.
- **Un plazo de 7 o 30 días.** Agrega una regla al motor y otra a la pantalla que ningún requisito pide (RN-10 solo
  exige que esté completada).
- **Dejar la lectura directa de `reviews` y documentarla.** Era lo que decidió HU-12, pero el texto «sin tu nombre»
  prometía más de lo que el motor garantizaba.

**Consecuencia.** Mientras HU-30 no exista, la tarjeta y «Tu calificación» solo aparecen del lado del paciente
(`canRate` exige `iAmThePatient`), aunque `my_attention` ya devuelve la calificación propia de cualquiera de los dos
lados. Quien cambie la lectura de `reviews` debe saber que el cliente **nunca** la consulta directamente.

---

## 2026-11-27 · HU-30: el profesional califica al paciente con la misma pantalla y los demás profesionales ven solo su promedio

**Contexto.** HU-29 dejó la pantalla de calificar, el motor y la lectura propia listos para los dos lados: la política
de inserción ya admitía al profesional sobre el paciente de su atención, la unicidad y el rango son los mismos, y el
disparador de reputación ya mantenía `patients.average_rating` aparte de `professionals.average_rating` (INV-17). Lo que
faltaba era decirle al profesional, donde decide si va a un domicilio, cómo ha sido calificado ese paciente.

**Decisión.**

1. **El profesional califica con la misma tarjeta, la misma pantalla y las mismas reglas que el paciente** (comentario
   opcional de hasta 1000 caracteres, confirmación, sin plazo, sin aviso push). Solo cambian los textos, que le dicen que
   el paciente no verá la calificación y que otros profesionales verán solo el promedio.
2. **Los profesionales ven el promedio y el total de calificaciones del paciente**, en la tarjeta de la bandeja, en
   «Solicitudes cerca de ti» del Inicio y en el detalle antes de ofertar. Sin calificaciones dice «Paciente sin
   calificaciones», nunca un cero. **El comentario no lo lee nadie más que su autor y el administrador.**
3. **El paciente no ve** la calificación que recibió ni su propia reputación en la aplicación.
4. **Una migración**, `hu30_patient_reputation_in_the_inbox`: `request_inbox` e `inbox_request` devuelven
   `patient_rating` y `patient_total_reviews`, y siguen sin devolver quién es el paciente.

**Razonamiento.**

- *Solo el promedio.* RF-12.4 y RN-14 hacen pública la reputación del profesional y ninguna otra. Lo que un profesional
  escribe de un paciente suele tocar su casa o su salud, así que mostrarlo a cualquier profesional cercano expondría
  información sensible, y exigiría una vista nueva con su propio experimento de privacidad.
- *El paciente no lo ve, por el argumento de HU-29 en espejo.* Si viera lo que le calificaron, o su promedio con una sola
  calificación, sabría quién lo calificó y cómo, y eso invita a la represalia, igual que a la inversa.
- *Los dos lados comparten pantalla.* `canRate` ya no exige ser el paciente, y el lado lo decide `iAmThePatient`. Se
  reutilizó todo lo de HU-29, incluidas sus pruebas, que en tres casos cambiaron de sentido: donde decían «el profesional
  no puede calificar» ahora dicen que sí puede.
- *El promedio sale de `patients`, no se recalcula.* Es lo que el disparador existente mantiene, y el experimento midió
  que la calificación de un profesional mueve esa reputación y deja intacta la suya como profesional, aunque tenga los dos
  roles.
- *Las funciones se eliminan y se crean otra vez* porque cambia lo que devuelven, como `my_attention` en HU-29. Los
  cuerpos son los vigentes con `left join patients` y las dos columnas, de modo que un paciente sin fila no saca la
  solicitud de la bandeja.
- *Un conteo sin promedio hace ilegible la fila.* Es un desajuste de contrato, no un paciente que adivinar: el
  transformador la descarta y el repositorio informa un error, como con un estado desconocido.

**Límite conocido.** Un paciente que lea su propia fila de `patients` con una consulta hecha a mano ve su promedio, y con una
sola calificación ese promedio es la calificación misma. La aplicación nunca lo muestra y no revela quién lo calificó: solo
lo haría si tuvo una única atención, y entonces ya sabe con quién fue. Cerrarlo exige permisos por columna sobre una tabla
que la aplicación lee para el perfil, un cambio mayor que esta historia. **Decisión del autor al aprobar el plan:** se deja
y se documenta (FA-27).

**Alternativas descartadas.**

- **Mostrar también los comentarios sin su autor.** Da más contexto, pero expone lo escrito sobre una persona y su domicilio
  a cualquier profesional de la zona.
- **Solo en el detalle, o solo en la tarjeta.** El detalle deja decidir tarde y la tarjeta deja sin ver al abrirla.
- **Comentario obligatorio para el profesional.** Serviría a las disputas, pero agrega fricción a cada cierre y haría la
  regla distinta de la del paciente.

---

## 2026-11-28 · HU-31: el historial del paciente es «Mis atenciones», y la tarjeta dice qué calificó o qué falta calificar

**Contexto.** HU-31 pide que el paciente vea sus atenciones con fecha, profesional, servicio, monto, estado y su
calificación, paginadas de la más reciente a la más antigua, y que el monto no cambie si el profesional cambia su tarifa.
Al planificar se comprobó que «Mis atenciones» (HT-26, HT-27) ya cubre todo salvo la calificación: lista todas las atenciones
en cualquier estado, de 20 en 20, con el monto congelado, y cada tarjeta abre la atención, donde está la conversación. HU-29
dejó además dicho que la marca «Por calificar» la traía esta historia (2026-11-26).

**Decisión.** El autor aprobó el 2026-11-28, con el prototipo:

1. **El historial es «Mis atenciones».** No hay una pantalla ni una consulta nuevas.
2. **La tarjeta lleva una marca:** las estrellas propias con «Tu calificación» si ya calificó; «Por calificar» si la atención
   está completada y no tiene calificación suya; nada si está asignada, en curso o cancelada.
3. **Vale para los dos lados.** El profesional ve la que él dio al paciente, con las mismas reglas.
4. **Toda la tarjeta abre la atención**, también la marcada «Por calificar». No hay un botón propio.
5. **Migración `hu31_my_rating_in_my_attentions`:** `my_attentions` devuelve `my_rating`.

**Razonamiento.**

- *Una sola lista.* HT-27 fijó que cada atención se ve una sola vez y en un solo lugar. Un «Historial» aparte repetiría la
  consulta y obligaría a explicar en qué se distingue de «Mis atenciones»; ningún criterio pide separar lo activo de lo pasado.
- *La marca se decide en el dominio.* `AttentionSummary.reviewMark` da `Rated`, `ToRate` o `None`, de modo que la pantalla
  solo dibuja y la regla («solo una completada se puede calificar») se prueba sin pantalla. La calificación gana sobre el
  estado: una atención calificada nunca dice «Por calificar».
- *Solo la calificación propia.* La unión con `reviews` se ata a `author_id = auth.uid()`, como `my_attention` (HU-29): lo que la
  otra parte calificó de quien lee nunca sale por esta función (INV-17). La función es de definidor porque `reviews` solo la
  lee su autor.
- *`my_active_attention` no cambia.* Devuelve atenciones asignadas o en curso, que todavía no se pueden calificar; la fila de
  Inicio no necesita la marca.
- *Una calificación fuera de 1 a 5 hace ilegible la fila.* Es un desajuste de contrato, como un estado desconocido (HU-30): el
  transformador la descarta y el repositorio informa un error, en lugar de dibujar una cantidad inventada de estrellas.
- *Un tercer espacio en la tarjeta común.* `ServiceCard` gana la ranura `review`, antes del monto, y no usa `footer`, que queda
  después y que HU-30 ya ocupa con la reputación del paciente. El monto sigue siendo lo último que se lee, como en el resto de
  las listas.
- *Sin botón «Calificar».* Una tarjeta ya táctil con un segundo destino dentro cuesta con el lector de pantalla y al 200 %, y
  «Calificar la atención» necesita una estrella ya elegida, que en la lista no existe.
- *El monto congelado se demuestra en el motor.* Nada del código cliente puede garantizar INV-04; lo garantiza que ningún
  cliente pueda escribir `final_amount_bob`. El experimento cambió la tarifa base y el precio de referencia de cada servicio
  del profesional y la lista siguió devolviendo los mismos montos; el paciente y el profesional intentaron reescribir
  `services` y el motor lo negó con «permission denied».

**Límite que se declara.** El tope de 100 por página se sostiene en el cuerpo de la función, pero el remoto tiene diez
atenciones: el experimento pidió un límite de un millón y recibió diez, así que lo que prueba es que no falla, no que corte
en 100. Lo mismo pasa con las páginas largas: el desplazamiento mayor que la lista devuelve cero filas.

**Consecuencia.** Una aplicación instalada antes de esta migración sigue leyendo la lista, porque `my_rating` tiene valor por
omisión en el transformador; solo no muestra la marca. HU-32 agrega los ingresos sobre la misma lista.

---

## 2026-11-28 · HU-32: los ingresos del profesional se leen sobre «Mis atenciones», con un filtro de fechas y dos sumas del motor

**Contexto.** HU-32 pide que el profesional vea cada atención con su monto y el estado de su pago, el total del período y un
historial paginado y filtrable por rango de fechas (RF-13.2, RF-13.4, RNF-08). HT-26 ya había dejado escrito que esta historia
no construye la lista, sino que agrega el ingreso, el resumen y el filtro sobre «Mis atenciones» (2026-11-03). La comisión que esa
entrada nombraba ya no existe desde el 2026-11-22: el monto es íntegro del profesional (INV-10).

**Decisión.** El autor eligió el 2026-11-28, con el prototipo (tableros F1 a F5):

1. **Sobre «Mis atenciones» del profesional.** El filtro y una tarjeta de resumen son las primeras filas de la lista y se
   desplazan con ella. La lista del paciente no cambia.
2. **El resumen tiene dos cifras: «Cobrado» y «Por cobrar».** Cobrado es lo que HU-28 llamó así: `PROFESSIONAL_CONFIRMED`,
   `BOTH_CONFIRMED` y `RESOLVED_PAID`. Por cobrar es lo completado con el pago `PENDING`, `PATIENT_CONFIRMED` o `DISPUTED`. Quedan
   fuera las canceladas, las que todavía no se hicieron y las `RESOLVED_NOT_PAID`.
3. **El filtro son atajos:** «Todo», «Este mes», «Mes anterior» y «Elegir fechas», que abre el calendario de rango de Material 3.
   Empieza en «Todo».
4. **La fecha que filtra es la que muestra la tarjeta:** la cita; si no hay, el inicio; antes de iniciar, el acuerdo (HT-27).
5. **En una completada, el rótulo «Acordado» se reemplaza por el estado del pago:** «Cobrado», «Por cobrar», «Por confirmar»,
   «En revisión» o «No pagado».
6. **Solo el profesional ve el estado del pago en la tarjeta.**
7. **Migración `hu32_income_and_date_range`:** `my_attentions` recibe `p_from` y `p_to` y devuelve `payment_status`;
   `my_income(p_from, p_to)` devuelve `collected_bob` y `to_collect_bob`.

**Razonamiento.**

- *Sobre la lista que ya existe.* No suma un destino a la barra, que HT-25 fijó en cuatro, y no deja dos lugares con las mismas
  atenciones. Se descartaron una pantalla «Mis ingresos», que duplicaba la lista, y un bloque en Inicio, que alargaba una
  pantalla ya larga al 200 % (la razón por la que HT-26 tampoco lo puso ahí).
- *Las sumas viven en el motor.* La lista es de 20 en 20 (RNF-08): sumar en el teléfono las tarjetas cargadas daría un total
  falso en cuanto hubiera una segunda página. `my_income` agrega en una sola fila.
- *Dos cifras y no una.* Quien lleva el control de su trabajo independiente necesita saber cuánto le deben, no solo cuánto
  entró. Sumar todo lo acordado de las completadas habría contado como ingreso una atención que el administrador resolvió como no
  pagada.
- *Una sola regla para la tarjeta y el resumen.* `AttentionSummary.paymentMark` la expresa en el dominio y `my_income` en el
  motor. Que coincidan lo comprueba el experimento, que sumó la lista con la regla del dominio y obtuvo lo mismo que la función.
  Solo una atención completada lleva marca: el pago existe desde el acuerdo, en `PENDING`, y «Por cobrar» en una asignada contaría
  trabajo no hecho.
- *Por qué un rótulo y no una píldora.* El monto y su estado se leen juntos, y la tarjeta no crece al 200 % ni pone dos píldoras
  que compiten con «Por calificar» de HU-31. El verde de «Cobrado» es el de estado, `#15782B`, que alcanza el contraste para
  texto normal; «No pagado» usa el color de error; los demás, el texto secundario. El ámbar no lleva texto (`compose.md`).
- *Empieza en «Todo».* La lista es también el camino a las atenciones asignadas y en curso (HT-26). Si empezara en «Este mes»,
  una cita agendada para el mes próximo desaparecería.
- *La fecha de la tarjeta.* Lo que se ve es lo que filtra: nadie encuentra en el rango una tarjeta con una fecha fuera de él. La
  fecha de finalización dejaría fuera las asignadas y las canceladas, y la de cobro todo lo pendiente.
- *El rango se arma en La Paz.* Las fechas del producto se muestran siempre en `America/La_Paz` (2026-10-15, HU-16), así que el
  día elegido empieza a la medianoche de La Paz, no a la del teléfono ni a la de UTC. Los dos días elegidos cuentan: el motor
  recibe desde el primero, incluido, hasta la medianoche del día siguiente al último, excluida.
- *La página siguiente pide el mismo rango.* El modelo de vista guarda el rango con que leyó la primera página. Si el mes cambia
  entre una página y otra, «Ver más» sigue la lista que está en pantalla y no mezcla dos meses.
- *La página y las sumas se leen juntas.* Si una de las dos falla, falla la lectura, como antes: un resumen que no corresponde a
  las tarjetas de abajo, o tarjetas sin resumen, dirían algo falso. Una relectura que venía en camino cuando se eligió otro
  filtro se descarta, para no devolver el rango anterior.
- *Un rango vacío no es una lista vacía.* «No tienes atenciones en estas fechas» deja el filtro a la vista y ofrece «Ver todo».
  «Todavía no tienes atenciones» queda para quien nunca atendió.
- *Las dos funciones son de definidor.* `service_requests` no tiene una política que deje al profesional leer una solicitud
  inmediata ya aceptada, la razón por la que `my_attentions` ya lo era. Las dos comparan con `auth.uid()`, y `my_income` solo
  suma las atenciones en que quien lee es el profesional, nunca las que recibe como paciente (INV-17). Ninguna escribe nada.
- *El calendario es a pantalla completa.* Es el patrón de la muestra oficial de `DateRangePicker`: una fila con «Cerrar» y
  «Aplicar», y el calendario debajo, sin la línea de fechas que se desplazaba (ver «Cambios tras el recorrido del autor»). «Aplicar» se activa solo con las dos fechas. Se pueden elegir días futuros, porque una cita
  agendada cae en el futuro.
- *Una aplicación instalada sigue funcionando.* Los dos parámetros nuevos tienen valor por omisión, de modo que la llamada con
  tres argumentos sigue llegando a la función.

**Cambios tras el recorrido del autor (2026-11-29).** El autor hizo dos observaciones y eligió la opción recomendada en cada
una:

- *El resumen se confundía con las tarjetas.* Ahora tiene el relleno `secondaryContainer` del tema, con el texto en
  `onSecondaryContainer` y el ícono de pagos junto al título. El color de fondo distingue sin agregar altura, así que al 200 % la
  tarjeta no crece. Sobre ese relleno, el verde de estado de la tarjeta (`#15782B`) da 4,36:1 en claro, por debajo del 4,5:1 que
  pide el texto normal. Por eso «Cobrado» usa en el resumen el verde profundo `onPositiveContainer` del tema: 7,6:1 en claro y
  8:1 en oscuro. En la tarjeta blanca, el rótulo sigue con el verde de estado (5,6:1). Se descartaron un borde sin relleno, que
  distingue menos en oscuro, y un título «Atenciones» que empujaba las tarjetas al 200 %.
- *El texto del calendario se desplazaba.* Material 3 pone bajo el título una línea «Fecha de inicio – Fecha de fin» que cambia
  de largo con cada toque, y un lápiz para escribir las fechas a mano. Las dos se quitaron (`headline = null`,
  `showModeToggle = false`). Queda el título «Elige las fechas» sobre el calendario. El rango se ve resaltado en el calendario, y
  al aplicarlo queda escrito en el atajo y en el resumen.

**Límite que se declara.** El remoto no tiene ningún pago en disputa ni por confirmar, así que «En revisión» y «Por confirmar» se
verifican con pruebas de dominio, de interfaz y vistas previas, no en el recorrido. El experimento sí comprobó que un cobro
declarado mueve las sumas, dentro de la transacción que se deshizo.

**Consecuencia.** El Sprint 9 queda con el historial de los dos lados. HU-33, el registro del administrador, no reutiliza
`my_income`, que es de quien lee.

---

## 2026-11-29 · HU-33: el registro del administrador tiene dos vistas, filtra en el motor y no muestra conversaciones, motivos ni contactos

**Contexto.** HU-33 pide que el administrador vea las solicitudes y atenciones de la plataforma con estado, participantes y
montos, que pueda filtrarlas por estado y por fechas, y que nunca vea el contenido de las conversaciones (RF-13.3, RN-11, INV-12).
El administrador ya tenía políticas de lectura sobre cada tabla y ninguna sobre `messages`. La historia se había estimado en 4
puntos cuando era una lista.

**Decisión.** El autor eligió el 2026-11-29, con el prototipo (tableros G1 a G6):

1. **Dos vistas, «Solicitudes» y «Atenciones».** Una solicitud que llegó a acuerdo aparece solo en «Atenciones».
2. **Un detalle de solo lectura**, con la línea de tiempo, el pago y, en una solicitud, sus ofertas.
3. **Los filtros son dos botones con menú**, «Estado: …» y «Fechas: …». El de fechas tiene los atajos y el calendario de HU-32.
4. **Filtra la fecha que muestra la tarjeta.**
5. **Una solicitud muestra su presupuesto en la tarjeta**, y en el detalle cuántas ofertas recibió y el monto de la última.
6. **Se entra desde una sección nueva «Supervisión» en Inicio**, debajo de «Por revisar».
7. **De una cancelación se ve quién y cuándo, nunca el motivo.**
8. **La historia sube de 4 a 8 puntos.**
9. **Migración `hu33_admin_registry`:** las vistas `admin_request_registry` y `admin_attention_registry`.

**Razonamiento.**

- *Dos vistas y no una lista.* Una solicitud y una atención tienen estados distintos, y «Cancelada» existe en los dos. Con una
  sola lista el filtro de estado mezclaría dos juegos. Cada vista recuerda su propio estado; las fechas son una sola para las dos.
  Separarlas es además la regla de HT-27: cada atención se ve una sola vez.
- *Vistas con los permisos de quien consulta y el filtro `is_admin()`.* Es el patrón de `payment_dispute_queue` (HU-28): las
  políticas ya dejan leer al administrador, y el filtro impide que otra persona lea por la vista lo que no es suyo. Se les quita
  todo a `anon` y `authenticated` salvo `select`. No son auto-actualizables (tienen uniones), y el experimento lo comprobó
  intentando escribir por ellas.
- *Nada de la conversación, ni del motivo, ni del contacto.* Las vistas no tienen columnas de mensajes, ni el motivo de cancelación,
  ni correos ni teléfonos; el experimento lo comprueba en el catálogo. La cola de disputas muestra el correo porque ahí el
  administrador tiene que preguntar; aquí solo supervisa. El detalle dice quién canceló y cuándo, porque eso es lo que se supervisa
  (quién cancela y en qué momento del ciclo); el motivo es un texto libre escrito para la otra parte y puede contener datos de
  salud, que es lo que INV-12 protege.
- *Filtrar en el motor.* La lista es de 20 en 20 (RNF-08): filtrar en el teléfono daría falsos «sin resultados». PostgREST filtra
  por columna y no por expresión, así que cada vista expone `card_at`, la fecha de la tarjeta, como columna.
- *Orden por creación.* De lo más reciente a lo más antiguo (RF-13.4), con el identificador como desempate para que dos filas
  creadas en el mismo instante no cambien de página.
- *El pago visto desde afuera.* La regla de qué está pagado o pendiente es la de HU-32, ahora una función pura
  (`paymentMarkOf`) que usan las dos historias. Los rótulos cambian: «Pagado», «Pago pendiente», «Pago por confirmar», «En disputa»
  y «No pagado», porque «Cobrado» y «Por cobrar» hablan desde el profesional.
- *Botones con menú y no atajos en línea.* Al 200 % y 320 dp, cinco estados y cuatro atajos en línea ocupaban unas seis líneas
  antes de la primera tarjeta. Cada botón dice lo que está aplicado.
- *El calendario es uno solo.* Pasó de `IncomeHeaderItems` a `ui/components/DayRangePickerDialog`, y sus textos de
  `my_attentions_period_*` a `date_filter_*`, para que las dos historias usen el mismo sin copiarlo.
- *Una segunda persona en la tarjeta común.* `ServiceCard` gana `secondPerson`, con el mismo ícono, para nombrar al paciente y al
  profesional en dos líneas.
- *Una relectura vieja se descarta.* Si el administrador cambia un filtro mientras una lectura viene en camino, esa lectura no
  vuelve a pintar el filtro anterior; la página siguiente pide la consulta con la que se leyó la lista en pantalla.
- *8 puntos.* Dos vistas con dos filtros, una pantalla de detalle, una entrada en Inicio y dos vistas del motor con su experimento
  superan lo que HU-32, de 5 puntos, hizo sobre una lista que ya existía.

**Límite que se declara.** La política `services_select_admin` deja al administrador leer la columna del motivo si consulta la
tabla directamente, fuera de la aplicación. La decisión se cumple en lo que la aplicación y las vistas muestran. Cerrarlo en el motor
exigiría privilegios por columna sobre `services`, que afectan a todos los roles; queda como trabajo posible.

**Consecuencia.** El Sprint 9 tiene sus historias completas. El calendario y los atajos de fechas son un componente compartido.

---

## Plantilla para entradas nuevas

```
## AAAA-MM-DD · Título breve de la decisión

**Contexto.** Qué situación obligó a decidir.

**Decisión.** Qué se decidió, en una frase.

**Razonamiento.** Por qué esta opción y no otra. Si se descartaron alternativas,
cuáles y por qué.

**Consecuencia.** Qué implica esto para el resto del sistema. Qué queda
condicionado a partir de ahora.
```
