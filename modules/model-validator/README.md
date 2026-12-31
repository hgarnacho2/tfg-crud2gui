# Model Validator

Compara un modelo esperado derivado del enunciado con el modelo extraido de la implementacion Java. Depende del esquema comun `crud2gui-model`, no del extractor ni del cliente LLM.

Desde la raiz del repositorio:

```bash
modules/model-validator/script/run.sh \
  modules/statement-analyzer/output/gemini-gemini-3.5-flash-lite/model-esperado.json \
  modules/java-model-extractor/output/model_yyyyMMdd_HHmmss.json
```

En cada ejecución, el script y `ModelComparisonMain` leen `modules/model-validator/conf/validation-options.json`; así la selección persiste sin repetir opciones en la línea de comandos. El archivo actual valida las declaraciones de clases y omite interfaces, enums, modificadores abstractos, relaciones, atributos, constructores, métodos y operaciones. Para una excepción puntual se puede pasar `--config=fichero.json`. La configuración es parcial: las claves omitidas permanecen activadas. El ejemplo `validation-options.example.json` muestra otra combinación:

```json
{
  "types": {
    "classes": true,
    "interfaces": true,
    "enums": false
  },
  "relationships": true,
  "attributes": false
}
```

Las opciones disponibles son `types.classes`, `types.interfaces`, `types.enums`, `types.records`, `types.annotations`, `types.abstractness`, `relationships`, `attributes`, `constructors`, `methods`, `enumConstants` y `collectionOperations`. `types.abstractness` controla solo la comprobación del modificador `ABSTRACT`; `types.classes` controla la presencia, tipo, visibilidad y modificadores de las clases. La configuración efectiva queda registrada en `validationOptions` dentro del informe.

El primer archivo es el modelo esperado; el segundo, el modelo de la solucion Java. Las clases del modelo extraido que contienen un metodo `main` se identifican con el hallazgo informativo `LAUNCHER_EXCLUDED` y se excluyen de la validacion de dominio y del CRUD; si tambien aparecen en el esperado, no producen un falso `MISSING_CLASS`. Se ignoran los metadatos de ejecucion; las clases y atributos de dominio no contemplados en el modelo esperado invalidan la comparacion. Las discrepancias entre `ASSOCIATION`, `AGGREGATION` y `COMPOSITION` se reportan como decisiones pendientes (`PENDING_CONFIRMATION`), no como errores estructurales. Otros desacuerdos de tipo de relacion, como herencia frente a asociacion, siguen invalidando la comparacion. `VALID` indica que no hay incumplimientos estructurales.

La inferencia de multiplicidad es conservadora: el prompt v7 usa `0..1` para referencias
individuales salvo obligatoriedad expresa del enunciado, y el extractor Java usa `0..1`
porque no demuestra la ausencia de `null`. Una asignación desde un parámetro de constructor
ya no basta para extraer `1`. Arrays y colecciones reconocidas se extraen como `0..*`.
Esto no cambia la comparación del validador: con relaciones activadas, una multiplicidad
esperada explícita distinta de la extraída sigue generando `RELATION_MULTIPLICITY`.
Si el esperado exige `1`, revisa tanto ese requisito como las limitaciones de inferencia
del código; una extracción conservadora no demuestra por sí sola que el programa permita
`null`. Para aplicar las reglas nuevas, regenera los modelos afectados y vuelve a validar;
los informes y modelos guardados no se actualizan automáticamente.

Al comprobar métodos requeridos, también se consideran los métodos heredados de superclases e interfaces cuando son accesibles desde el tipo.

Los getters y setters públicos que coinciden en nombre y tipo con un atributo se reconocen como accesores implícitos y no se marcan como métodos adicionales. Un atributo privado esperado sin getter público genera una advertencia `MISSING_GETTER`.

Para cada atributo privado esperado de tipo colección, el validador requiere operaciones públicas de alta y baja. Reconoce `List`, `Set` y `Collection`, además de `Queue` y `Deque` (incluidas implementaciones habituales), y `Map` y sus implementaciones habituales. Comprueba que la firma del método público sea compatible y que su propio cuerpo modifique directamente el atributo correspondiente; no exige un nombre concreto para el método envoltorio ni sigue llamadas a métodos auxiliares.

- En `List`, `Set` y `Collection`, el método de alta acepta un elemento y el cuerpo invoca `add` sobre el atributo. En `List` también se admite `add(indice, elemento)`.
- En `Queue` y `Deque`, el cuerpo puede invocar `add` u `offer`; para `Deque` también `addFirst`, `addLast`, `offerFirst`, `offerLast` o `push`.
- En `Map<K,V>`, el método de alta puede aceptar `V` o `(K,V)`, y el cuerpo debe invocar `put`/`putIfAbsent` con dos argumentos sobre el atributo.
- La baja exige un único parámetro del tipo del elemento almacenado; en `Map<K,V>` exige `V`, aunque el método utilice su clave internamente para eliminar la entrada. El cuerpo debe invocar directamente `remove` (también se admite `removeIf` para colecciones).

Si falta un alta o una baja compatible para una colección, el aviso `MISSING_COLLECTION_OPERATION` separa la explicación del requisito y muestra un ejemplo con la firma, el tipo concreto del elemento y la llamada sobre el atributo afectado. El CRUD requiere recibir el elemento ya instanciado para el alta: para una colección de `Sesion`, un método `anadirSesion(String texto)` que construye la sesión internamente puede ser válido en Java, pero no satisface este contrato. Se puede conservar y añadir una sobrecarga `anadirSesion(Sesion sesion)` que modifique directamente la colección. Para la baja de colecciones distintas de `Map`, el ejemplo recibe el elemento y llama a `remove(elemento)`. Los métodos por identificador pueden conservarse como auxiliares adicionales, pero no satisfacen el requisito de baja del CRUD; ya no se infieren identificadores por nombres de atributos ni por coincidencia con sus tipos. Los métodos adicionales no invalidan el modelo y pueden aparecer como hallazgos informativos. Los avisos ampliados se incorporan a los nuevos informes; los informes ya guardados deben volver a generarse validando los modelos.

En el alta y la baja de colecciones distintas de `Map`, el mensaje solo describe una relación si el
elemento es un tipo del proyecto presente en la implementación y existe una relación extraída
que coincida en clase origen, clase destino y atributo contenedor. En ese caso muestra esas
clases, el atributo y la multiplicidad, y explica que el CRUD no podrá añadir o eliminar vínculos entre
objetos mediante ese atributo, no que falte la relación estructural.
Se muestran `0..N` y `1..N` para `0..*` (o `*`) y `1..*`, respectivamente; se conservan
los límites finitos y, si existe la relación pero falta su multiplicidad, se indica «no
determinada», sin asumir un mínimo obligatorio. Sin una relación de dominio coincidente
(por ejemplo, en `List<String>`), el mensaje describe únicamente el atributo contenedor y
el tipo de sus elementos, y explica que el CRUD no podrá añadir o eliminar elementos de ese atributo.
Esta distinción solo afecta al texto: no cambia las reglas de validación.
Después se explica el método público compatible, el ejemplo de código y la posibilidad de
conservar otros métodos de alta o baja. En la baja se muestra `removeTipo(Tipo elemento)`
con una llamada directa a `atributo.remove(elemento)`. Debe existir esa baja compatible aunque
se ofrezcan también otras variantes por identificador.
La vista de escritorio separa «Ejemplo:» del código y presenta este último en su insignia.

La llamada debe referirse al atributo correcto y tener una aridad compatible. No se conserva el cuerpo fuente ni se demuestra que todas las rutas de ejecución muten la colección o que el argumento sea el parámetro recibido; se comprueba la presencia de la llamada directa. Los modelos Java generados con una versión anterior del extractor carecen de esta evidencia y deben regenerarse. Para colecciones no privadas, `source.warnings` puede indicar operaciones con `OPERACIONES_LISTA: Clase.atributo(add,remove)`. No se valida el estado por defecto.

El informe incluye `managerSelection`, separado de `result` y `valid`: compara el `expectedManagerId` del enunciado con la candidata detectada, y muestra alternativas, confianza, ambigüedades, override manual y `requiresConfirmation`. Si el enunciado es ambiguo, el analizador deja `expectedManagerId` en `null` y añade `AMBIGUO: Gestora: ...`; el informe usa `AMBIGUOUS_EXPECTATION` y solicita confirmación. Estas discrepancias no invalidan el contrato estructural; una elección manual se proporciona durante la extracción con `--manager=id`.

Además de mostrar el resultado y los hallazgos en consola, el script guarda un informe por ejecución en `modules/model-validator/output/validation_<modelo>_<fecha>_<hora>.json`; conserva los informes anteriores y añade un sufijo si ya existe un informe con el mismo nombre. El nombre del modelo se obtiene del fichero esperado. El informe incluye las rutas de entrada, `valid` (validez estructural), `readyForCrud`, `relationshipDecisions`, `crudConfirmations`, la selección de gestora, el recuento por severidad y todos los hallazgos. `crudConfirmations` enumera los elementos que bloquean el CRUD y cuándo resolverlos: las relaciones (`RELATIONSHIP_KIND`) se determinan durante `CRUD_GENERATION`; la selección de gestora, si es ambigua o no fiable, se revisa en `BEFORE_CRUD_GENERATION`. `readyForCrud` solo es `true` cuando la estructura es válida y no quedan confirmaciones pendientes. Al ejecutar directamente `ModelComparisonMain`, se puede indicar una ruta de informe como tercer argumento; si se omite, aplica el mismo patrón en `output/` del directorio actual.

Los elementos opcionales deben aparecer en el modelo esperado y marcarse en `source.warnings`: `OPCIONAL: Clase`, `OPCIONAL: Clase.atributo` o `OPCIONAL: Clase.metodo(Tipo)`. Si están declarados como opcionales, pueden faltar en la implementación; si aparecen, se validan normalmente. Para un campo cuyo concepto y tipo son obligatorios pero cuyo nombre no se fija, se puede añadir `NOMBRE_ATRIBUTO_NO_ESPECIFICADO: Clase.nombreCanonico`; el validador acepta un único campo compatible con otro nombre y lo informa como `INFO`, sin relajar la comprobación del tipo ni de sus accesores.

Por defecto no instala dependencias; usa `--install` para instalarlas antes de comparar.

## Javadoc

Ejecuta `script/generate-javadoc.sh` para generar la documentación HTML, incluidas las clases package-private, y copiarla a `docs/`. El índice es `docs/index.html`.