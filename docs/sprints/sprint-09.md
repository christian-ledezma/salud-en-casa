# Sprint 9 — Calificación e historial

> Archivo del sprint cerrado, movido desde `plan.md` el 2026-11-29 sin cambiar su
> contenido. El estado vivo del proyecto está en `plan.md`.

**Objetivo del sprint.** Ambas partes se califican, la reputación se construye y
cada usuario consulta su actividad.

**Objetivo específico.** 5 · Evaluación, calificación y registro histórico centralizado.

**Puntos:** 38. Eran 22; el 2026-11-25 entraron HT-32 y HU-41, de 5 puntos cada una, en el sprint en curso; el 2026-11-27 HU-30 subió de 3 a 5 puntos, y el 2026-11-29 HU-33 subió de 4 a 8.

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

### HU-33 · Consultar el registro centralizado `[x]` — 2026-11-29 — 8 puntos

> Como **administrador**, quiero **ver todas las solicitudes y atenciones de la
> plataforma**, para **supervisar la operación**.

**Decisiones del autor (2026-11-29).**
- **Vistas:** dos, «Solicitudes» y «Atenciones». Una solicitud que llegó a acuerdo aparece solo en «Atenciones».
- **Detalle:** de solo lectura.
- **Filtros:** dos botones con menú, «Estado» y «Fechas», este último con los atajos y el calendario de HU-32. Filtra la fecha que
  muestra la tarjeta.
- **Monto de una solicitud:** el presupuesto en la tarjeta, y las ofertas en el detalle.
- **Entrada:** sección «Supervisión» en Inicio.
- **Cancelación:** se ve quién canceló y cuándo, sin el motivo.
- **Estimación:** sube de 4 a 8 puntos.

Registrado en `docs/decisions.md`, 2026-11-29. Prototipo aprobado: tableros G1 a G6 del lienzo «HU-29 a HU-33».

**Criterios de aceptación**

- [x] Dado que abro el registro, cuando lo consulto, entonces veo solicitudes y
      atenciones con estado, participantes y montos. **Verificado con el experimento SQL**: como administrador, las 44
      solicitudes del remoto salieron repartidas en 34 sin acuerdo y 10 atenciones, ninguna en las dos vistas. Cada atención trae
      su monto congelado y el estado de su pago, y cada solicitud trae su presupuesto, sus ofertas y la última oferta. En el
      cliente, `aRequestShowsItsPatientItsProfessionalAndItsBudget`, `aRequestWithoutBudgetSaysSo`,
      `anAttentionSaysWhereItsPaymentStandsFromOutside`, `theDetailOfARequestTellsItsOffers` y los mapeadores.
- [x] Dado que filtro por estado o por rango de fechas, cuando aplico el filtro,
      entonces los resultados se ajustan. **Verificado con el experimento**:
      - el filtro de estado sobre `status`;
      - el de fechas sobre `card_at`: noviembre dio 8 atenciones, 5 de ellas completadas;
      - el borde del rango incluye el primer instante y excluye el último.

      En el cliente, `eachViewKeepsItsOwnStatus`, `theDatesApplyToBothViews`, `theNextPageAsksForTheQueryOfTheListOnScreen`,
      `aChangedFilterStartsTheListAgain`, `aRefreshUnderWayDoesNotUndoANewFilter`, `theStatusMenuOffersOnlyTheStatusesOfItsView`
      y `theDateMenuHasTheShortcutsAndOpensTheCalendar`.
- [x] Dado que soy administrador, cuando abro cualquier registro, entonces no veo
      el contenido de las conversaciones. **Verificado con el experimento** (INV-12):
      - el administrador leyó 0 de los 4 mensajes de la tabla;
      - ninguna de las dos vistas tiene columnas de mensajes, motivos ni contactos;
      - intentar escribir por ellas falla;
      - el paciente, el profesional y una sesión anónima no leen ninguna fila.

      En el cliente, `theDetailSaysWhoCancelledButNotWhy` muestra quién canceló y el aviso de que la conversación y el motivo son
      de las partes.

**Experimento SQL (2026-11-29).** Un solo bloque, como el administrador, `ledezma.aramayo.73` y `chris.ledezma.s`, con la
migración aplicada en la misma transacción y `rollback` al final. Dieciocho resultados, todos los esperados. Sin residuo. Después
se aplicó con `db push`.

**Mutaciones.** Trece, todas muertas:
- la línea de tiempo sin la cancelación o fuera de orden;
- la marca del pago que ignora el estado de la atención;
- un estado o un pago desconocido leído en lugar de rechazado;
- las dos vistas compartiendo el estado;
- las fechas ignoradas;
- la página siguiente con la consulta actual y no la leída;
- la relectura vieja conservada;
- la tarjeta sin el profesional;
- la tarjeta con los rótulos del profesional;
- quién canceló oculto;
- el aviso de privacidad quitado.

**Resultado (2026-11-29).** `./gradlew build` terminó sin error: **1453 pruebas, 0 fallos, 0 omitidas**. `ktlintCheck` no tuvo
hallazgos y `lint` no tuvo errores. La historia dejó 28 pruebas más que HU-32. Lint marcó que la enumeración de la vista viajaba en
la ruta sin `@Keep`, que el dominio no puede llevar; la ruta pasó a llevar un booleano. Quedan dos avisos `MissingQuantity` de los
dos plurales nuevos, iguales a los 27 que ya tiene el proyecto.

**Qué no cubre ninguna prueba.**
- La consulta a PostgREST (filtros, orden y rango), que comprobó el experimento sobre las mismas columnas y no una prueba del
  cliente.
- El texto recortado dentro de su contenedor, que se miró en las vistas previas en claro, oscuro, al 200 % y en el detalle.
- Lo que el administrador podría leer consultando la tabla `services` fuera de la aplicación (ver el límite en
  `docs/decisions.md`).

**Recorrido del autor (2026-11-29).** Aun sin ser una historia crítica, el autor la recorrió en el emulador con la cuenta del
administrador, siguiendo los diez pasos que se le entregaron:
- la sección «Supervisión» del Inicio;
- las dos vistas con sus filtros de estado y de fechas, y el calendario;
- «Ver más registros»;
- el detalle de una solicitud cancelada con sus ofertas y el de una atención cancelada con quién canceló, sin el motivo;
- la repetición con la letra al máximo y el tema oscuro.

Lo informó **sin observaciones**, y con eso se cerró la historia.

**Lo que quedó en el remoto.** Solo la migración `hu33_admin_registry`, con sus dos vistas. El registro es de solo lectura, así que
el recorrido no cambió ningún dato.

**Requisitos:** RF-13.3, RN-11, INV-12.

## Incremento del sprint

El sistema está funcionalmente completo: buscar, solicitar, negociar, comunicar,
atender, pagar, calificar y consultar. **Listo para validación con usuarios reales.**

## Retrospectiva

> El Sprint 9 se ejecutó del **25/11/2026** al **29/11/2026**.

**Qué entregó el sprint.**
- **Calificación:** las dos partes se califican una sola vez por atención (HU-29, HU-30), y la reputación del profesional es la
  única pública.
- **Historial:** cada uno consulta sus atenciones. El paciente ve lo que calificó (HU-31). El profesional ve lo que cobró, con
  un filtro de fechas (HU-32).
- **Registro centralizado:** el administrador consulta toda la operación sin leer las conversaciones (HU-33).
- **Negociación y servicios:** «Mis servicios» escala con un selector del catálogo (HT-32), y una oferta puede marcarse como la
  última (HU-41).

**Velocidad.** Siete historias y 38 puntos en cinco días. El primer día es el mismo del cierre del Sprint 8. El sprint terminó
porque se agotó el alcance, no el plazo. Por eso los 38 puntos miden lo planificado y lo que entró, no la capacidad.

**Qué se aprendió.**

1. **El alcance creció un 73 % dentro del sprint, siempre en la planificación de una historia.** El sprint empezó con 22 puntos y
   terminó con 38:
   - HT-32 y HU-41 entraron el 2026-11-25;
   - HU-30 subió de 3 a 5 puntos;
   - HU-33 subió de 4 a 8 puntos, porque la estimación original suponía una sola lista y el autor eligió dos vistas con filtros.

   Ningún punto se agregó después de programar, porque cada decisión se presentó como pregunta con recomendación. Lo que falta es
   estimar mejor al planificar el sprint: las historias de consulta parecían pequeñas por ser de solo lectura. Al final cargaron
   cada filtro, cada estado vacío y cada vista previa.
2. **Una regla se extrae cuando aparece su segundo uso, no antes.** HU-32 escribió la marca del pago y el calendario de rango
   para el profesional. HU-33 los necesitó para el administrador, y recién ahí se extrajeron: `paymentMarkOf` y
   `DayRangePickerDialog`. Así hubo un solo cambio y probado por dos pantallas, en vez de una abstracción adivinada en HU-32.
3. **Lo que se ve solo en el dispositivo sigue existiendo.** El recorrido de HU-32 encontró dos defectos que ni las pruebas ni
   las vistas previas mostraban:
   - un resumen que se confundía con las tarjetas;
   - la línea de fechas del calendario, que se desplazaba con cada toque.

   El calendario es un diálogo, y el catálogo de capturas no lo dibuja. Un diálogo nuevo se recorre en el emulador aunque la
   historia no sea crítica.
4. **Un contraste se mide antes de afirmarlo.** En HU-32 se dijo que el verde del texto mantenía su contraste sobre el relleno
   nuevo, y medía 4,36:1, bajo el 4,5:1 que pide el texto normal. Se corrigió con `onPositiveContainer` (7,6:1 en claro y 7,98:1
   en oscuro). El dato venía de suponer y no de calcular.
5. **El análisis estático ve lo que una prueba no puede ver.** En HU-33, lint marcó que la ruta llevaba una enumeración sin
   `@Keep`. Una compilación minificada la habría ofuscado, y ninguna prueba corre minificada. Los argumentos de una ruta quedan en
   tipos primitivos.
6. **Una vista restringe lo que la aplicación pide, no lo que la base permite.** Las vistas del registro no tienen columnas de
   mensajes ni de motivos, pero la política `services_select_admin` todavía deja al administrador leer el motivo en la tabla
   directamente. Se declaró como límite en `docs/decisions.md`, 2026-11-29, en vez de darlo por cerrado: la frontera real es la
   política, y cerrarla exige permisos por columna que tocan a todos los roles.

**Verificación de cierre.**
- `./gradlew build` en verde: **1453 pruebas, 0 fallos, 0 omitidas**, 195 más que al cierre del Sprint 8.
- Los experimentos SQL de cada historia, con `rollback` y sin residuo, están anotados en cada una.
- Las seis migraciones del sprint están aplicadas en el remoto con `db push`.
- Las siete historias se recorrieron en el emulador, y las tres críticas (HU-41, HU-29 y HU-30) pidieron ese recorrido.

**Pendientes del autor:**
- **Reproducibilidad desde cero (2026-11-30).** Hecha con Docker: `supabase db reset` aplicó las 67 migraciones y
  `supabase db diff --linked --schema public` no encontró diferencias contra el remoto. Al terminar se borraron la pila y las
  imágenes de Supabase, y Docker volvió a su estado inicial: 1 imagen ajena, sin volúmenes y `Docker.raw` en 255 MB.
- **Control de acceso de cierre.** Falta entrar a Google Cloud con las dos cuentas propietarias y a Supabase con sus dos
  miembros, y revisar la fecha de la prueba de facturación, que vence el 2027-01-18.
