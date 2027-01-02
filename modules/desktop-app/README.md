# CRUD2GUI Desktop App

Aplicacion JavaFX de escritorio que presenta el estado de autenticacion de CRUD2GUI. La autenticacion la delega al modulo `authenticator` y permite presentar el flujo de MSAL4J con PKCE y callback loopback en un WebView integrado o en el navegador predeterminado del sistema.

Desde la raiz del repositorio, ejecuta:

```bash
modules/desktop-app/script/run.sh
```

Por defecto, el script no instala dependencias y requiere que los snapshots actuales estén
instalados en Maven. Usa `--install` para compilar e instalar `desktop-app` y las dependencias
del reactor (incluidos el modelo y los extractores) antes de arrancar. No ejecuta `clean`: en
Windows puede fallar al borrar archivos de `target` que otro proceso tenga abiertos. Los errores
de compilacion o instalacion detienen el arranque. `--no-install` se conserva como alias.
Opciones:

```bash
modules/desktop-app/script/run.sh --install
modules/desktop-app/script/run.sh --debug
modules/desktop-app/script/run.sh --debug --install
```

`--debug` muestra la salida `INFO` de Maven y activa el logging de diagnóstico de MSAL.

El punto de entrada es `com.crud2gui.desktop.Crud2GuiDesktopApp`. El plugin de JavaFX permite
el acceso nativo de `javafx.graphics` para evitar la advertencia de acceso restringido del JDK.
En Windows, el perfil Maven `windows-renderer` también pasa `-Dprism.order=sw` a la JVM de la
aplicacion. Con JDK 23 o superior, Maven activa el perfil `jdk-23-unsafe-warning` y usa
`--sun-misc-unsafe-memory-access=allow` para silenciar el aviso del uso interno de `Unsafe`
por JavaFX 21.0.2. Esta opción solo silencia el aviso; actualizar JavaFX es la solución para
eliminar ese uso obsoleto. En VS Code utiliza la configuracion "CRUD2GUI Desktop" de
`.vscode/launch.json`, que aplica el acceso nativo y, en Windows, el renderizado por software.
Para otros arranques manuales en Windows, incluye `-Dprism.order=sw` en los argumentos de la JVM,
no en los de la aplicacion.

El renderizado por software evita la ruta de texturas Direct3D (`D3DTexture.getContext`)
que fallo al volver a acceder despues del cierre de sesion; no modifica la autenticacion
y puede aumentar el uso de CPU. La opcion debe aplicarse antes de iniciar JavaFX, por lo
que requiere reiniciar la aplicacion. Maven permite cambiarla con `-Dprism.order=...` o
desactivar el perfil con `-P!windows-renderer`; en VS Code se modifica `vmArgs`.

La ventana muestra si el inicio de sesion se completo y el perfil `Alumno` o `Docente`. Si la cuenta se autentica pero no tiene ninguno de esos roles, la ventana indica que no tiene acceso asignado. No se muestran ni almacenan contrasenas o tokens.

La configuracion de Entra se lee desde las variables `AZURE_*` de `.env.public` o desde variables de entorno/propiedades Java con mayor precedencia. `AZURE_AUTH_BROWSER` admite `webview` o `system` y usa `webview` por defecto. El navegador del sistema suele integrarse mejor con SSO, MFA y Conditional Access. Al completar el acceso, la página del callback indica que se vuelva a CRUD2GUI y se cierre la pestaña en modo `system`; en modo `webview`, indica que la aplicación continuará automáticamente.

## Organización de la interfaz

Los paneles de alumno y docente incluyen "Cerrar sesion". Se retira el panel y se vacia la cache
MSAL en memoria. En modo `webview`, el cierre remoto solo se considera confirmado cuando Microsoft
redirige a `AZURE_REDIRECT_URI`, que debe estar registrada; si falla la red o pasan 120 segundos,
se vuelve al acceso con un aviso. En modo `system`, se abre el cierre de Microsoft en el navegador
predeterminado y se vuelve al acceso inmediatamente con un aviso, porque la aplicación no puede
observar cuándo termina ese navegador externo. No se cierran sesiones de otros navegadores.
Cada inicio de sesion solicita `prompt=login`; Microsoft decide el metodo de autenticacion
(contrasena, passkey, MFA o politicas del tenant).

* `Crud2GuiDesktopApp`: punto de entrada JavaFX y creación del `Stage`.
* `login/LoginView`: controles y estados visuales del login.
* `login/LoginController`: coordina la acción de login y actualiza la vista al completarse `authenticator`.
* `ui/UiComponents`: crea textos secundarios y botones de accion con clases CSS.
* `src/main/resources/styles/app.css`: sustituye los records `TextStyle` y `ButtonStyle`. Define `.text-muted`, `.action-button` y la variante `.login-button`. Tambien establece el cursor de los botones y su estado `:disabled`.

La hoja CSS se carga una vez en la escena y se mantiene al cambiar de vista. Para crear una variante visual, anade una clase CSS y asignala con `getStyleClass().add(...)`. Propiedades como `maxWidth`, `defaultButton` y las acciones siguen configurandose en Java. Los estilos especificos restantes de las vistas no se han migrado.

Los paneles de alumno y docente comparten la tarjeta de cuenta de `UiComponents`, con avatar,
nombre, perfil y cierre de sesion, sin un encabezado redundante. El perfil y el boton usan
texto de 12px de alto contraste. La cuenta permanece al pie cuando hay espacio; con poca
altura, la barra lateral permite desplazarse para acceder a la navegacion y a la tarjeta
sin superponerlas.
La pantalla «Contexto» incluye «Reiniciar contexto»: tras confirmar, vacía y persiste las selecciones del
perfil, cancela tareas de sección en curso y reconstruye las páginas para que no queden datos
visuales antiguos. No elimina archivos de entrada ni resultados; si no se puede persistir el
reinicio, la aplicación lo comunica y advierte que los datos anteriores podrían reaparecer
al abrirla de nuevo.

Las siguientes áreas funcionales pueden añadirse como vistas y controladores separados sin mezclar su navegación con la lógica de autenticación.

### Dashboards y paginas

`StudentDashboardView` y `TeacherDashboardView` componen la barra lateral y el area central.
Los enums privados `StudentDashboardView.StudentSection` y `TeacherDashboardView.TeacherSection` definen las opciones del menu;
`UiComponents.dashboardSidebar` crea sus enlaces y sincroniza la seleccion con el dashboard,
sin construir paginas.

La misma factoria construye toda la barra para ambos perfiles: contenedor, cabecera con
logo UNED, menu y tarjeta de cuenta. Los dashboards solo proporcionan el nombre del panel,
la tarjeta de cuenta y las opciones de navegacion. El layout y los estados visuales del
menu se definen en CSS, sin duplicar su construccion en los dashboards.

Cada perfil tiene una carpeta `sections` con una clase por pagina. Cada pagina construye
su propia cabecera mediante `UiComponents.sectionHeader` y su contenido. Los componentes
visuales compartidos de un perfil permanecen en un helper de ese perfil, no en el dashboard.
Las paginas se crean al visitarlas por primera vez y se conservan al navegar. Las acciones
que cambian de pagina reciben callbacks del dashboard; no crean otros dashboards.
Los datos de practicas del docente se comparten entre resumen y practicas para reflejar
los borradores nuevos sin descartar las instancias de las paginas.

### Enunciados del docente

`teacher/sections/StatementSection` muestra tres tarjetas numeradas conectadas por flechas:
**Seleccionar PDF → Extraer texto → Filtrar texto**. Las tarjetas abren el panel del paso
sin ejecutar su accion y resaltan el paso activo y los completados.
Las tarjetas tienen una altura uniforme de 76 px. En las tres secciones con pasos,
el flujo conserva su ancho preferido, alineado a la izquierda, sin estirarse en
ventanas grandes. Cada tarjeta tiene un ancho preferido de 260 px; los flujos con
mas pasos ocupan el ancho correspondiente a su numero de tarjetas.

Inicialmente solo esta disponible el primero. Elegir un PDF habilita el segundo paso,
pero mantiene abierto el primero para previsualizar el documento. El visor local usa PDFBox
en segundo plano, con anterior/siguiente, contador de paginas y zoom del 50 al 150 %.
Renderiza solo una pagina, limita la resolucion y cierra el archivo tras cada carga.
La altura del visor se ajusta a la hoja completa y al zoom; si supera la ventana,
se utiliza el desplazamiento general de la seccion.
No permite seleccionar texto. Los errores del visor se muestran sin bloquear el flujo.
El boton del segundo paso usa `StatementExtractor.extractText(Path)` en un hilo auxiliar y muestra
el texto de solo lectura. Una extraccion correcta habilita el tercer paso, sin ocultar
el resultado extraido. El tercer panel permite ejecutar `StatementFilter.filter(String)`
con las reglas predeterminadas del modulo: inicio en Introduccion, omision de Requisitos
previos y fin en Fechas y normas de entrega. No modifica el texto original.
Si no se reconoce la estructura, muestra un aviso y el original sin marcar el filtrado
como completado. Ambos resultados se pueden seleccionar y copiar.

Se puede volver a los pasos habilitados sin perder datos. Elegir otro PDF invalida la
extraccion y el filtrado; repetir la extraccion invalida el filtro. Cancelar el selector
conserva el estado. Durante el procesamiento se bloquean acciones y navegacion, y se
muestra progreso. Los errores permiten reintentar. No se realiza OCR ni se envian documentos
a servicios externos. El estado se conserva al navegar por el
dashboard. El modulo extractor hereda Java 21 del proyecto padre.

Las carpetas de salida se configuran independientemente en `.env.public`:
`STATEMENT_TEXT_OUTPUT_DIR` para el texto extraído y `STATEMENT_FILTERED_OUTPUT_DIR` para el
filtrado. Si están vacías, el texto extraído se guarda junto al PDF y el filtrado junto al
texto extraído. Las rutas pueden ser absolutas o relativas a la raíz del proyecto; si no
se encuentra la raíz, se usa el directorio de trabajo. Cada carpeta se puede cambiar
antes de su operación. Para `enunciado.pdf`, el paso 2 guarda `texto-enunciado.txt` y el paso 3 guarda
`texto-enunciado-filtrado.txt`, ambos en UTF-8. El destino se muestra durante el proceso y
la ruta generada aparece solo en el mensaje final inferior, tras guardar
correctamente. Los archivos existentes no se sobrescriben: se añade un sufijo al nombre.
Cancelar conserva los resultados. Cambiar la carpeta no mueve archivos anteriores;
seleccionar otro PDF restablece los destinos configurados. No se guarda un TXT vacio si
el PDF no contiene texto. Si el filtro no reconoce la estructura, guarda el original
en el archivo `-filtrado.txt` con un aviso explicito.
La configuracion de salida aparece dentro de los pasos 2 y 3, justo despues de su
subtitulo; el paso 1 se dedica al PDF. El boton secundario «Cambiar carpeta de salida»
permite modificar el destino. Debajo del mensaje final, «Abrir carpeta de salida»
abre ese destino en el explorador del sistema y comunica los errores de apertura.

### Visor del texto del enunciado

Los pasos de Enunciado, Modelo desde enunciado y Modelo desde codigo muestran su estado
al pie del panel. Al completar un paso, el mensaje confirma la accion e indica
«Puedes continuar con el paso X: Nombre del paso». El ultimo paso indica «Flujo completado».
Los detalles de archivos generados, avisos y estadisticas se conservan debajo de esa indicacion.

En «Enunciado >> Modelo», el visor inferior permanece oculto y no ocupa espacio hasta
que se selecciona y carga correctamente un fichero de texto. Cancelar o un error de
lectura conserva la previsualizacion anterior, si la habia.
El panel inicial queda compacto y alineado arriba; al cargar el texto aprovecha la
altura disponible para el visor.
El paso «Seleccionar prompt» sigue el mismo comportamiento: visor oculto y panel
compacto hasta cargar el fichero correctamente. Entonces el visor ocupa la altura
disponible y la etiqueta inferior confirma que se puede continuar con el paso 3:
Seleccionar LLM. Cancelar o un error de lectura conserva el prompt anterior, si lo habia.
Al cargar el texto del paso 1 se habilita el acceso a los pasos 2, 3 y 4, sin marcarlos como
completados. Se puede cargar un modelo local en el paso 4 sin seleccionar prompt ni LLM;
el texto se conserva como contexto del enunciado.
El boton «Obtener modelo mediante LLM» solo se habilita con texto y prompt no vacios,
cliente y modelo disponibles; se deshabilita de nuevo al quitar la seleccion o actualizar la lista.
Cambiar el prompt o el LLM no descarta un modelo local ni su revision. Su origen local se
conserva al recuperar el trabajo guardado. Cambiar el texto del enunciado si invalida el modelo.
El resumen «Peticion al LLM» muestra badges verdes para los datos seleccionados y naranjas
con «Sin seleccionar» para las entradas pendientes. Los badges de prompt y enunciado muestran
el nombre en negrita y, debajo, la carpeta contenedora en gris y sin negrita. Una aclaracion
indica que prompt y LLM son necesarios solo para generacion automatica, no para la via local.
Si el LLM devuelve una respuesta con JSON incorrecto o incompatible con el modelo,
el visor muestra el texto original sin modificarlo. La etiqueta inferior conserva
el error y los pasos de revisión y diagrama permanecen bloqueados; esa respuesta no se guarda
como un modelo valido. Se puede volver a pulsar «Obtener modelo» para reintentar.
El JSON inferido se guarda con el patrón `modelo-<nombre-texto-filtrado-sin-prefijo>-<id-modelo>.json`, por ejemplo
`modelo-enunciado_practica_23-filtrado-gemini-3.5-flash-lite.json`. Se conserva la subcarpeta
actual por proveedor y modelo; si ya existe un fichero con ese nombre, se añade un sufijo
numérico para no sobrescribirlo. Los caracteres del ID no válidos en nombres de fichero
se sustituyen por `_`. Tras generarlo, la tarjeta de destino muestra el nombre del archivo y
su carpeta real, sin repetir la ruta completa en otra etiqueta.
Con un JSON valido se habilita el paso 5 «Revisar modelo», que abre el JSON generado en el
editor `JsonEditorViewer` (paquete `com.crud2gui.desktop.ui`). «Confirmar modelo» valida el JSON editado,
lo guarda como copia `<nombre>-revisado.json` y habilita el paso 6
«Diagrama de clases» con el modelo confirmado.

Las carpetas predeterminadas se configuran en `.env.public`:

- `STATEMENT_MODEL_OUTPUT_DIR`: modelos inferidos; por defecto `modules/statement-analyzer/output`.
- `STATEMENT_REVIEW_OUTPUT_DIR`: modelos revisados; vacía por defecto, guarda junto al modelo original.
- `JAVA_MODEL_OUTPUT_DIR`: modelos extraídos del código; por defecto `modules/java-model-extractor/output`.
- `VALIDATION_REPORT_OUTPUT_DIR`: informes; por defecto `modules/model-validator/output`.

Se admiten rutas absolutas y relativas; las relativas se resuelven desde la raíz del proyecto
o, si no se encuentra, desde el directorio de trabajo. Sin configurar los destinos de modelos
inferidos, código o informes se conservan sus rutas anteriores, o `output` si no se encuentra
la raíz. La carpeta del informe no modifica la ubicación de `validation-options.json`.
También pueden establecerse mediante propiedades Java o variables de entorno del sistema,
con la precedencia habitual de `DotEnv`. Los selectores de carpeta permiten cambiar el destino
para el trabajo actual.

### Seleccion de codigo del docente

El panel docente comienza en «Enunciado»; las secciones «Resumen», «Practicas», «Revisiones» y «Modelos»
se han retirado de su navegacion. El panel del estudiante no cambia.

En «Codigo >> Modelo», una tarjeta compacta indica inicialmente que no hay carpeta
seleccionada. El arbol y su estado de carga permanecen ocultos hasta seleccionar una
carpeta valida; cancelar el selector conserva el estado anterior.
El panel de seleccion tambien permanece compacto hasta seleccionar la carpeta.
El arbol de la carpeta seleccionada ocupa la altura disponible
y permite desplazarse con la rueda y las barras. Las carpetas aparecen expandidas.
Al seleccionar un fichero, el visor `JavaCodeViewer` muestra su contenido
a la derecha en solo lectura, con numeros de linea y resaltado de sintaxis para `.java`.
Los ficheros con extension `.java` se resaltan en verde y negrita.
Tras cargar el contenido, un mensaje verde confirma la seleccion e indica que se puede
continuar al paso 2: Obtener modelo.
El paso «Obtener modelo» muestra la tarjeta de destino JSON y permite cambiar o abrir
la carpeta de salida. Guarda cada resultado como `modelo-<carpeta-de-codigo>.json`,
añadiendo un sufijo numérico si ya existe, sin sobrescribir los anteriores. La ruta
predeterminada se configura con `JAVA_MODEL_OUTPUT_DIR` en `.env.public`
y usa `modules/java-model-extractor/output`. Las rutas relativas se resuelven desde la raíz
del proyecto; también se admiten rutas absolutas. Si no se encuentra la raíz, las rutas
relativas se resuelven desde el directorio de trabajo. Sin configuración, se conserva el
destino anterior (o `output` en el directorio de trabajo si no se encuentra la raíz).
El panel permanece compacto y alineado arriba hasta obtener y guardar el modelo.
Entonces el visor JSON ocupa la altura disponible y el estado inferior indica la
ruta guardada y que se puede continuar con el diagrama. Si falla la escritura, el
paso no se completa y se muestra el error.
Las insignias TXT y FOLDER de las secciones de modelos usan el mismo estilo gris
que la insignia PDF.

En ambos flujos de modelos, el visor del diagrama conserva la altura completa del
modelo, sin ajustarla a la pantalla ni recortar las clases. Si supera la ventana,
se utiliza el desplazamiento vertical general de la pagina, tambien con la rueda
sobre el diagrama. El visor mantiene su desplazamiento horizontal cuando es necesario.

### Revisar modelo CRUD

En docente y alumno, el primer paso «Revisar modelo CRUD» muestra el nombre y la carpeta
del JSON del modelo Java en revisión, presenta su diagrama y solicita las confirmaciones pendientes del informe, incluidas las
relaciones y la clase gestora. Solo se habilita con una validación válida y procedencia
verificada: el código, el modelo Java generado y el modelo del enunciado deben seguir
coincidiendo con sus huellas de validación. «Pendiente de revisión» identifica
confirmaciones pendientes; después de guardar todas las decisiones verificables, el estado
cambia a «Revisión CRUD completada». «Procedencia no verificada» exige volver a extraer y validar.

Las decisiones se guardan mediante «Guardar revisión» en `data/10-model-crud-review`,
en un JSON cuyo nombre deriva del informe de validación y termina en `-revisado-crud.json`.
Cada guardado crea un archivo nuevo y registra su ruta y huella en el contexto de trabajo.
La etapa CRUD del diagrama muestra el modelo revisado. Conserva la huella y avisa si el modelo
está modificado o no se puede cargar. Al volver a entrar solo se recupera si su huella, el
informe y sus entradas siguen vigentes.
El informe original no se modifica. Si aparece una
confirmación de tipo aún no compatible, se muestra y se impide guardar hasta que exista
soporte para resolverla.

### Simular CRUD

El segundo paso, «Simular CRUD», se habilita cuando la revisión está completa (o el modelo ya
estaba listo para CRUD). Compila el código Java seleccionado y permite trabajar con objetos
reales de sus clases:

- A la izquierda, las clases instanciables (la gestora con ★ primero) con «+ Crear», y la lista
  de objetos con identificador (`Usuario#1`). Si hay varios constructores se elige uno.
- A la derecha, el estado del objeto seleccionado: atributos, colecciones, enlaces a los objetos
  relacionados y botones para invocar sus métodos.
- «Editar» aparece en los atributos con setter; el resto es de solo lectura (🔒). La aplicación
  nunca modifica atributos por reflexión: todo cambio pasa por el código del alumno.
- En relaciones 0..1 se elige un objeto compatible, se crea uno nuevo o se deja sin valor. En
  colecciones hay «Añadir» (objeto existente), «Crear y añadir» y «Quitar», según los métodos
  de la clase. Si no hay ninguno, la colección es de solo lectura.
- «Eliminar objeto» pide confirmación, se rechaza si otros objetos lo referencian y arrastra las
  partes de sus composiciones. La aplicación deja de conservar el objeto; Java no destruye
  instancias explícitamente.
- «Historial y consola» muestra cada operación, su resultado, las excepciones y la salida de
  `System.out`. «Reiniciar simulación» descarta los objetos y vuelve a compilar.

El código se ejecuta dentro del proceso de CRUD2GUI (módulo `crud`), con un límite de 5 segundos
por operación. Un bucle que no termina no puede detenerse y obliga a reiniciar la simulación (puede
requerir reiniciar la aplicación), y un `System.exit` cierra la aplicación: ejecuta solo código de
confianza. Se necesita un JDK, no solo un JRE.

### Continuidad de los flujos docentes

El panel docente conserva el contexto del trabajo entre sesiones en
`%USERPROFILE%/.crud2gui/teacher-workflows/<SHA-256(id)>.json`, con un archivo distinto por
cuenta autenticada. El identificador de Entra se usa para derivar el nombre del archivo y no
se guarda en claro. El estado guarda referencias a archivos e IDs de proveedor/modelo, no
copias de los documentos.

El texto filtrado correctamente es la entrada sugerida para «Enunciado >> Modelo»; si no
hay uno, se sugiere el texto extraído. La validación propone el último modelo Java generado
y el último modelo del enunciado confirmado. Las rutas que el usuario elige manualmente se
recuerdan y tienen prioridad hasta que cambia la entrada de su flujo. Si una ruta ya no
existe, no se carga y se puede seleccionar otro archivo. Cambiar de PDF, carpeta Java o
texto de enunciado invalida las salidas dependientes de esa entrada.

En «Contexto» del docente y del alumno, las tarjetas muestran el texto y los modelos seleccionados, con etiquetas
que distinguen la selección manual de los resultados generados. Si ambos son distintos, se
conserva también la referencia al resultado generado. Una selección manual no implica que se
conozca el origen del archivo. Si una selección ya no está disponible, se muestra un aviso. Para un
modelo del enunciado de un contexto anterior sin información de origen se indica «ORIGEN DESCONOCIDO».
En el contexto docente, el texto extraído muestra «GENERADO» o «SELECCIONADO» si se ha elegido
manualmente como entrada. El PDF original y las carpetas de código seleccionadas en los
contextos docente y alumno muestran «ENTRADA».
La huella del prompt se actualiza al completar correctamente una generación mediante LLM,
usando el texto cargado que se envió en esa petición. Así, «MODIFICADO» desaparece si el
archivo sigue coincidiendo con el prompt utilizado en el nuevo modelo. Guardar el contexto,
cambiar de enunciado o una generación fallida no renueva esa referencia. Si el prompt cambia
después de cargarse, incluso durante la petición, el aviso se conserva: vuelve a seleccionarlo
y a generar el modelo. Las huellas de los demás archivos no se sustituyen por esta operación.
La generación conserva el texto original del archivo, incluidos los saltos de línea CRLF
de Windows: la huella no se calcula desde el visor JavaFX, que normaliza esos saltos.
Al recuperar o refrescar «Contexto», tanto docente como alumno conservan las referencias
registradas aunque ya no estén disponibles. Cada archivo o carpeta que falte, no pueda
leerse o tenga un tipo distinto del esperado muestra el badge «NO SE HA PODIDO CARGAR»,
incluidos los resultados generados, el prompt y las referencias secundarias.
En las tarjetas, el badge se sitúa en la cabecera después de las huellas y los avisos
de modificación, sin añadir una línea. El prompt mantiene el aviso en su propia fila.
Solo las etapas sin una referencia registrada muestran «Todavía no se ha...».
El aviso desaparece al recuperar el archivo y refrescar la vista. Las rutas no disponibles
se muestran para identificarlas, pero no se ofrecen como entradas utilizables del flujo.
Se conservan la ruta y la huella histórica para identificar la entrada utilizada, sin
presentarlas como prueba de disponibilidad. Recupera el archivo o selecciona otro prompt;
no se elimina el modelo generado previamente por la ausencia del prompt.
Después de actualizar la aplicación, cierra las instancias abiertas antes de reinstalar
dependencias con Maven y vuelve a arrancarla. Sustituir JAR mientras Java los está utilizando
puede provocar errores como `ZipFile invalid LOC header (bad signature)`, aunque los archivos
actuales sean válidos.
La carpeta de código también conserva una huella SHA-256 agregada de los archivos `.java`
que contiene, incluidos los de sus subcarpetas. El cálculo ordena las rutas relativas e incorpora
el contenido de cada fuente, por lo que al reanudar el contexto se detectan modificaciones,
archivos añadidos o eliminados y cambios de nombre. Los archivos que no sean Java no forman
parte de esta huella.
Los informes de validación disponibles muestran «GENERADO», además de su estado de validación.
Al extraer un modelo desde código, se guarda la huella SHA-256 de los ficheros de código Java y del 
JSON generado; la extracción se cancela si los ficheros de código Java cambian mientras se analizan. 
El informe de validación registra esas huellas junto con las rutas de ambos modelos y sus huellas al 
validar. Si el modelo no procede de la carpeta registrada, o cualquiera de esas entradas cambia, el
informe no queda «Listo para CRUD» y la vista muestra el estado de procedencia. Al reanudar el
contexto se vuelven a comprobar las huellas antes de permitir usar el modelo en el flujo CRUD.
Los informes anteriores a esta comprobación, o los modelos seleccionados manualmente sin
procedencia registrada, quedan pendientes de revisión.

Esta comprobación asegura la identidad de las entradas estructurales; no verifica el
comportamiento del código Java, que solo se compila y ejecuta en «Simular CRUD».

En el detalle de relaciones, la insignia «Se confirmará al generar el CRUD» ajusta su ancho
al contenido, manteniendo el ajuste de línea si falta espacio. Los hallazgos muestran el
mensaje guardado en cada informe: para ver explicaciones nuevas del validador hay que
volver a validar los modelos con la versión actualizada.
En los avisos `MISSING_COLLECTION_OPERATION` se muestra
un título legible: «Clase.colección: falta un método compatible con el CRUD para añadir
elementos» o «Clase.colección: falta un método de eliminación compatible con el CRUD».
La ruta técnica del informe JSON se conserva sin cambios. Las líneas `Ejemplo: ...` muestran
el código en una insignia de fuente monoespaciada (Consolas), ajustada al contenido y con
salto de línea si falta ancho. El resto de la explicación conserva la fuente habitual.
Este formato también se aplica a informes existentes que ya contengan esas líneas.
La vista omite las líneas en blanco de esos avisos y conserva únicamente el espaciado normal
entre las frases y el ejemplo, sin modificar el informe guardado.
Las insignias de severidad del informe conservan el ancho necesario para mostrar
`ERROR`, `WARNING` o `INFO` completos; los mensajes largos se ajustan en el espacio restante.

También se recuerdan el proveedor LLM y el modelo seleccionados. Al retomar, se consulta de
nuevo el catálogo del proveedor y solo se restaura el modelo si sigue disponible; si no,
queda sin seleccionar para que se pueda elegir otro.
Al volver a «Modelo desde Enunciado» se restauran el JSON revisado, si existe, o el último
JSON generado, y se actualizan los pasos correspondientes. Cambiar el texto, el prompt, el
proveedor o el modelo invalida esa salida en el contexto; los archivos físicos anteriores
se conservan.

Al entrar en el panel docente, si existe un contexto guardado, se puede continuar con él
o elegir «Reiniciar contexto de trabajo». Cerrar el diálogo conserva el contexto anterior.
El reinicio limpia las referencias persistidas, pero no elimina los PDF, TXT ni modelos
generados en disco.

## Javadoc

Ejecuta `script/generate-javadoc.sh` para generar la documentación HTML, incluidas las clases package-private, y copiarla a `docs/`. El índice es `docs/index.html`.