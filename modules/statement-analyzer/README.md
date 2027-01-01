# statementAnalyzer

Clientes de modelos de lenguaje que, a partir del **enunciado de una practica** (TXT) y de un **prompt**,
devuelven un JSON con el modelo de clases. Ese JSON se compara mas adelante con el que el `parser`
extrae del codigo Java real.

Proveedores actuales: **Gemini** (remoto) y **Ollama** (local, p. ej. `qwen3:8b`).

El modelo esperado incluye `expectedManagerId` cuando el enunciado designa explícitamente una clase gestora; si no, el campo es `null`. Esta expectativa se mantiene separada de `analysis`, que corresponde a la detección del código.
El prompt de referencia `src/test/resources/prompts/prompt-v7.txt` incluye ese campo
en el esquema y exige que coincida con un id de `types` cuando no sea `null`. v7
ordena las reglas por evidencia y aclara que las firmas distintas son sobrecargas
salvo que una etapa indique que una reemplaza a otra. v5 y v6 se conservan para
reproducir análisis anteriores.
El visor utiliza `expectedManagerId` para resaltar la gestora y organizar el diagrama.
Tras actualizar el prompt, vuelve a seleccionarlo y genera de nuevo el modelo:
los JSON anteriores no se modifican automaticamente.

## Tipo de relacion desde el enunciado

El tipo se decide por lo que declara el texto, segun las reglas del prompt: composicion si el
enunciado la declara (tambien cuando la anuncia para las relaciones que enumera una seccion),
agregacion solo si se declara expresamente y asociacion en los demas casos y para los enumerados.
El enunciado puede usar «composicion» en un sentido mas amplio que UML, y entonces diferir de lo
extraido del codigo, que sigue un criterio conservador (ante la duda, asociacion; ver el
[README del extractor](../java-model-extractor/README.md#composicion-o-asociacion)). Cuando ambos
difieren, el tipo se elige en la revision del modelo CRUD, antes de generarlo. El criterio y un
ejemplo estan en el apartado 7.3.4 de la
[memoria](../../docs/memoria/PFG-CRUD2GUI-Memoria.md).

## Multiplicidad desde el enunciado

El [prompt de referencia v7](src/test/resources/prompts/prompt-v7.txt) y su
[copia para el escritorio](../../data/4-prompt/prompt-v7.txt) usan un criterio conservador:

* Para una referencia individual, `0..1` por defecto. Solo se pide `1` cuando el
  enunciado impone inequívocamente su obligatoriedad, por ejemplo, «todo socio debe
  tener una ficha».
* Para arrays y colecciones, `0..*` por defecto. Otros mínimos o límites requieren
  una exigencia expresa del enunciado.
* Ni la composición, ni recibir el objeto en un constructor, ni una inicialización
  de ejemplo bastan para exigir un mínimo de uno. El parámetro puede ser `null`;
  la existencia de un setter tampoco decide la obligatoriedad.
* La multiplicidad `0..1` no convierte la clase o el atributo en elementos
  `optional`: ese campo indica si el elemento forma parte opcional del contrato.

Es una regla del prompt, no un posprocesado que rebaje automáticamente las
multiplicidades devueltas por el LLM. La salida debe revisarse, especialmente si
el texto sí exige una referencia obligatoria. Los prompts históricos se conservan
sin cambios para reproducir análisis anteriores.

Vuelve a seleccionar el prompt v7 actualizado y genera de nuevo el modelo esperado,
o revisa manualmente el existente. Los JSON ya guardados no se reescriben y el
extractor de Java aplica su propia inferencia conservadora, sin conocer el enunciado.

## Estructura

| Clase | Papel |
|---|---|
| `ModelClient` | Interfaz: `provider()`, `listModels()`, `generate(modelo, prompt, enunciado, opciones)` |
| `GeminiClient` | `GET /v1beta/models` (paginado) y `POST /v1beta/models/{modelo}:generateContent` |
| `OllamaClient` | `GET /api/tags` y `POST /api/chat` |
| `StatementAnalyzer` | Lee los dos ficheros, llama al cliente y exige un objeto JSON valido |
| `StatementAnalyzerMain` | Linea de comandos (`list` y `analyze`) |
| `ModelClients` | Crea el cliente a partir del nombre del proveedor |

Para anadir otro proveedor basta con implementar `ModelClient` y registrarlo en `ModelClients`.

## Configuracion

| Variable | Uso | Por defecto |
|---|---|---|
| `GEMINI_API_KEY` | Clave de Gemini (tambien se lee de un fichero `.env` del directorio actual) | obligatoria |
| `OLLAMA_BASE_URL` | URL base de Ollama, sin `/api/...` | `http://localhost:11434` |
| `OLLAMA_NUM_CTX` | Ventana de contexto en tokens | `32768` |
| `STATEMENT_ANALYZER_GEMINI_MODEL` | ID predeterminado para Gemini, configurado en el `.env.public` raíz | `gemini-3.5-flash-lite` |
| `STATEMENT_ANALYZER_OLLAMA_MODEL` | ID predeterminado para Ollama, configurado en el `.env.public` raíz | `qwen3:8b` |
| `STATEMENT_ANALYZER_GROQ_MODEL` | ID predeterminado para Groq, configurado en el `.env.public` raíz | sin valor predeterminado |

La interfaz de escritorio también usa estos valores para preseleccionar el modelo después de consultar los disponibles, cuando no puede restaurar un modelo guardado en el workflow y el ID configurado está presente en la respuesta del proveedor. El selector muestra el nombre descriptivo del modelo, pero la comparación y las peticiones usan su ID.

Los valores no secretos del analizador se centralizan en el `.env.public` de la raíz del repositorio. Las claves API permanecen en `.env.private` o en variables exportadas del sistema.

La precedencia para elegir el modelo es:

1. Segundo argumento del script, si se proporciona.
2. Variable exportada en el entorno del proceso (`STATEMENT_ANALYZER_GEMINI_MODEL`, `STATEMENT_ANALYZER_OLLAMA_MODEL` o `STATEMENT_ANALYZER_GROQ_MODEL`). También se aceptan `GEMINI_MODEL`, `OLLAMA_MODEL` y `GROQ_MODEL` por compatibilidad.
3. Valor correspondiente en el `.env.public` raíz.
4. Valor predeterminado del script para Gemini u Ollama. Groq requiere un modelo explícito o `GROQ_MODEL`.

Si una variable exportada y la misma variable de `.env.public` tienen valores distintos, prevalece la exportada. Para cambiar el modelo habitualmente, edita el `.env.public` raíz; para una ejecución puntual, pasa el modelo como segundo argumento.

## Uso

Este modulo debe estar listado en el `pom.xml` raiz (`<module>statementAnalyzer</module>`).

```bash
cd statementAnalyzer

# modelos disponibles
mvn -q compile exec:java -Dexec.args="list gemini"
mvn -q compile exec:java -Dexec.args="list ollama"

# analizar un enunciado (la salida por defecto es output/<proveedor>-<modelo>.json)
mvn -q compile exec:java -Dexec.args="analyze gemini gemini-3.5-flash-lite src/test/resources/prompt.txt src/test/resources/statement.txt"
mvn -q compile exec:java -Dexec.args="analyze ollama qwen3:8b src/test/resources/prompt.txt src/test/resources/statement.txt"
```

El script `script/run-analyze-statement.sh` aplica la misma configuración de modelos y permite sobrescribirla con su segundo argumento:

```bash
./script/run-analyze-statement.sh gemini gemini-2.5-flash
./script/run-analyze-statement.sh ollama qwen3:8b
```

Sin una ruta de salida explicita, los resultados se guardan en `output/<proveedor>-<modelo>/`, por ejemplo
`output/gemini-gemini-3.5-flash-lite/`.

Opciones: `--temperature=0.1` y `--thinking=low|none` (`none` no envia `thinkingConfig`).

## Tests

```bash
mvn test                      # unitarios, sin red: servidor HTTP falso
mvn test -Dllm.tests=true     # ademas, contra Gemini y Ollama reales (consumen cuota / tiempo)
```

Las pruebas reales usan `src/test/resources/prompt.txt` y `statement.txt` y dejan el resultado en `output/`.
Eligen modelo con `GEMINI_MODEL` y `OLLAMA_MODEL`; si falta la clave, Ollama no responde o el modelo no
esta disponible, se omiten en vez de fallar.

## Detalles que conviene conocer

* **No hay que escapar nada a mano.** El escapado de `prompt_esc` / `statement_esc` de Postman lo hace Jackson.
* **El ":" de `modelo:generateContent`** se concatena en la URL; nunca se usa `URI.resolve`, que lo leeria como esquema.
  El identificador del modelo se valida (`gemini-x` o `models/gemini-x`) para que no pueda alterar la ruta.
* **`thinkingLevel`** es de la serie Gemini 3. Los Gemini 2.5 usan `thinkingBudget` y rechazan `thinkingLevel`
  con un 400: para ellos, `--thinking=none`.
* **Ollama recorta el prompt en silencio** si no cabe en el contexto. Por eso se fija `num_ctx`, y el resultado
  informa de los tokens de entrada para detectarlo. El prompt + enunciado de ejemplo son ~65.000 caracteres.
* **Reintentos**: 3 intentos con espera exponencial ante 429/500/502/503/504. No se reintentan 4xx ni timeouts.
* Si la respuesta no es un objeto JSON valido (o trae texto antes o despues) se guarda tal cual en
  `<salida>.invalid.txt` para no perder la llamada.

## Javadoc

Ejecuta `script/generate-javadoc.sh` para generar la documentación HTML, incluidas las clases package-private, y copiarla a `docs/`. El índice es `docs/index.html`.
