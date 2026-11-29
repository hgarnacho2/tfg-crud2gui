package com.crud2gui.model;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Validador y proveedor del esquema JSON para {@link ProjectModel}.
 *
 * <p>Esta clase hace 2 cosas respecto a la validación de modelos:</p>
 * <ol>
 *   <li><strong>Provisión del esquema:</strong> Proporciona el esquema JSON para incluirlo
 *       en prompts de LLM, asegurando que las respuestas sigan un formato estructurado que
 *       sea compatible con el esquema.
 *   </li>
 *   <li><strong>Validación de conformidad:</strong> Valida que una respuesta JSON de un componente
 *       (LLM, deserializador, usuario) cumpla la estructura y tipos esperados <em>antes</em> de
 *       intentar deserializarla con {@link ModelIO} o despues de serializarla.</li>
 * </ol>
 *
 * <p><strong>Ubicación del esquema:</strong></p>
 * <p>El archivo {@code project-model-v1.schema.json} está empaquetado junto a esta clase
 * en {@code modules/model/src/main/resources/com/crud2gui/model/}. Se carga una sola vez
 * durante la inicialización de la clase y se reutiliza compilado para cada validación.</p>
 *
 * <p><strong>Flujo de validación típico:</strong></p>
 * <pre>
 * // 1. Incluir el esquema en la petición al LLM
 * String schema = ProjectModelSchema.jsonSchema();
 * String prompt = "Dada esta estructura JSON: " + schema + "...";
 * String llmResponse = llm.send(prompt);
 *
 * // 2. Validar antes de deserializar
 * try {
 *     ProjectModelSchema.validate(llmResponse);
 *     // Ahora es seguro deserializar
 *     ProjectModel model = ModelIO.fromJson(llmResponse);
 * } catch (IOException e) {
 *     // La respuesta no cumple el esquema JSON
 *     System.err.println("Validación fallida: " + e.getMessage());
 * }
 * </pre>
 *
 * <p><strong>Especificación del esquema:</strong></p>
 * <p>El esquema utiliza JSON Schema Draft 7 y define:</p>
 * <ul>
 *   <li>Propiedades requeridas en la raíz: {@code schemaVersion}, {@code types}, {@code relationships}, etc.</li>
 *   <li>Tipos de datos esperados: strings no vacíos, booleanos, arrays de objetos tipados.</li>
 *   <li>Restricciones de visibilidad: enum {@code PUBLIC}, {@code PROTECTED}, {@code PACKAGE}, {@code PRIVATE}.</li>
 *   <li>Restricciones de confianza: enum {@code HIGH}, {@code MEDIUM}, {@code LOW}.</li>
 *   <li>Restricciones de modificadores: enum de valores como {@code ABSTRACT}, {@code STATIC}, {@code FINAL}.</li>
 *   <li>Validación de estructuras anidadas: tipos genéricos ({@code TypeRef}), arrays con dimensiones, etc.</li>
 *   <li>Claves no permitidas: rechaza propiedades desconocidas en la raíz y en objetos de estructura fija.</li>
 * </ul>
 *
 * <p><strong>¿Qué valida y qué NO valida?</strong></p>
 * <table border="1">
 *   <tr>
 *     <th>Aspecto</th>
 *     <th>Validado</th>
 *     <th>NO Validado</th>
 *   </tr>
 *   <tr>
 *     <td>Estructura JSON</td>
 *     <td>✓ Presencia de claves requeridas</td>
 *     <td>✗ Lógica semántica entre tipos</td>
 *   </tr>
 *   <tr>
 *     <td>Tipos de datos</td>
 *     <td>✓ Tipos JSON (string, boolean, array)</td>
 *     <td>✗ Validez de referencias (ej: type.id existe en types)</td>
 *   </tr>
 *   <tr>
 *     <td>Enumeraciones</td>
 *     <td>✓ Valores como ABSTRACT, PUBLIC, HIGH</td>
 *     <td>✗ Combinaciones inválidas (ej: ABSTRACT + STATIC)</td>
 *   </tr>
 *   <tr>
 *     <td>Restricciones de forma</td>
 *     <td>✓ Strings no vacíos, arrays no vacíos</td>
 *     <td>✗ Consistencia de relaciones (ej: from→to en relationship)</td>
 *   </tr>
 *   <tr>
 *     <td>Claves desconocidas</td>
 *     <td>✓ Rechaza propiedades no declaradas</td>
 *     <td>✗ Propiedades adicionales en objetos anidados (permisivo)</td>
 *   </tr>
 * </table>
 *
 * <p><strong>Versionado del esquema:</strong></p>
 * <p>El esquema es versión 1.0 ({@code project-model-v1.schema.json}). Los cambios de versión
 * se gestionan en {@link ProjectModel#CURRENT_SCHEMA}. Cuando se modifica el metamodelo:</p>
 * <ul>
 *   <li>Cambios menores (nuevos campos opcionales) → versión menor (1.1, 1.2)</li>
 *   <li>Cambios mayores (campos requeridos nuevos, tipos modificados) → versión mayor (2.0)</li>
 * </ul>
 * <p>La deserialización en {@link ModelIO} valida la compatibilidad de versiones mayores.</p>
 *
 * <p><strong>Integración con otros componentes:</strong></p>
 * <ul>
 *   <li><strong>Generación de prompts (statement-analyzer):</strong> Llama a {@link #jsonSchema()} 
 *       para incluir la estructura esperada en prompts a LLMs (OpenAI, Gemini, Ollama, etc.).</li>
 *   <li><strong>Validación de respuestas (desktop-app, ModelFromStatementSection):</strong>
 *       Valida la respuesta JSON del LLM antes de pasarla a {@link ModelIO#fromJson(String)}.</li>
 *   <li><strong>Deserialización segura (ModelIO):</strong> Después de {@link #validate(String)},
 *       {@link ModelIO} puede confiar en que el JSON tiene estructura válida y procede con
 *       conversión de tipos Java y validaciones semánticas adicionales.</li>
 * </ul>
 *
 * <p><strong>Ejemplo de mensaje de error de validación:</strong></p>
 * <pre>
 * El JSON no cumple el esquema ProjectModel 1.0:
 *   - $['schemaVersion']: string value found, but a string is required; 
 *   - $['types']: array is empty but a minimum length of 1 is required; 
 *   - $['manager']['id']: string value found, but a string is required
 * </pre>
 *
 * @see ProjectModel para la definición del metamodelo
 * @see ModelIO para deserialización segura después de validación
 * @see com.crud2gui.statementanalyzer para generación de prompts que incluyen este esquema
 */
public final class ProjectModelSchema {

    /** Nombre del esquema empaquetado junto a esta clase. */
    private static final String RESOURCE = "project-model-v1.schema.json";

    /** Conversor JSON utilizado para analizar las respuestas como árboles de nodos. */
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** Esquema compilado una vez al inicializar la clase y reutilizado en cada validación. */
    private static final JsonSchema SCHEMA = loadSchema();

    /** Impide crear instancias de esta clase de utilidades estáticas. */
    private ProjectModelSchema() { }

    /**
     * Lee el esquema JSON versionado que puede incluirse en una petición al LLM.
     *
     * <p>Este método carga el archivo {@code project-model-v1.schema.json} empaquetado con la clase
     * y lo devuelve como cadena UTF-8. El esquema sigue JSON Schema Draft 7 y describe la estructura
     * esperada para {@link ProjectModel}, incluyendo:</p>
     * <ul>
     *   <li>Propiedades requeridas: schemaVersion, types, relationships, manager, manager analysis</li>
     *   <li>Restricciones de tipos: string no vacío, booleano, array de objetos tipados</li>
     *   <li>Restricciones de enumeraciones: visibilidad, confianza, modificadores</li>
     *   <li>Restricciones de claves: rechaza propiedades desconocidas en la raíz</li>
     * </ul>
     *
     * <p><strong>Uso típico en generación de prompts:</strong></p>
     * <pre>
     * String schema = ProjectModelSchema.jsonSchema();
     * String prompt = "Genera un modelo JSON que cumpla este esquema: " + schema;
     * String llmResponse = llamarAlLLM(prompt);
     * </pre>
     *
     * <p>El esquema se carga una sola vez en memoria durante la inicialización de la clase
     * (via {@link #loadSchema()}) para optimizar posteriores llamadas a este método.</p>
     *
     * @return contenido UTF-8 del esquema JSON de {@link ProjectModel} versión 1.0;
     *         nunca es nulo
     * @throws IOException si no se encuentra el recurso {@code project-model-v1.schema.json}
     *                     o no se puede leer del classpath
     *
     * @see #validate(String) para validar si una respuesta JSON cumple este esquema
     * @see com.crud2gui.statementanalyzer.client.OllamaClient#analyze(String)
     * @see com.crud2gui.statementanalyzer.client.GeminiClient#analyze(String)
     * @see com.crud2gui.statementanalyzer.client.GroqClient#analyze(String)
     */
    public static String jsonSchema() throws IOException {
        try (InputStream input = ProjectModelSchema.class.getResourceAsStream(RESOURCE)) {
            if (input == null) {
                throw new IOException("No se encuentra el recurso " + RESOURCE);
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /**
     * Valida que una cadena JSON contiene un objeto conforme al esquema {@link ProjectModel} 1.0
     * sin intentar deserializarlo a Java.
     *
     * <p><strong>Propósito:</strong> Detectar errores de formato, estructura y tipos JSON
     * <em>antes</em> de intentar deserializar con {@link ModelIO#fromJson(String)}.
     * Esta separación permite proporcionar mensajes de error claros para problemas de formato
     * (responsabilidad de este método) versus problemas semánticos (responsabilidad de ModelIO).</p>
     *
     * <p><strong>Qué se valida:</strong></p>
     * <ul>
     *   <li>✓ Sintaxis JSON válida (paréntesis, comillas, comas correctas)</li>
     *   <li>✓ Estructura de objeto (no es array, null ni valor primitivo)</li>
     *   <li>✓ Presencia de claves requeridas (schemaVersion, types, relationships, etc.)</li>
     *   <li>✓ Tipos de datos JSON (string, number, boolean, array, object)</li>
     *   <li>✓ Restricciones de longitud (strings no vacíos, arrays con al menos 1 elemento)</li>
     *   <li>✓ Restricciones de enumeración (visibilidad: PUBLIC|PROTECTED|PACKAGE|PRIVATE)</li>
     *   <li>✓ Restricciones de claves desconocidas (rechaza propiedades no declaradas en raíz)</li>
     * </ul>
     *
     * <p><strong>Qué NO se valida (responsabilidad de ModelIO/ModelValidator):</strong></p>
     * <ul>
     *   <li>✗ Referencias semánticas: type.id existe en types (TypeInfo)</li>
     *   <li>✗ Consistencia de relaciones: from y to son tipos válidos</li>
     *   <li>✗ Restricciones de negocio: una clase abstracta debe tener al menos un método abstracto</li>
     *   <li>✗ Lógica de modelo: el atributo {@code manager} contiene un tipo válido</li>
     * </ul>
     *
     * <p><strong>Flujo de error en cadena:</strong></p>
     * <pre>
     * Respuesta del LLM
     *   ↓
     * [1] ProjectModelSchema.validate(String)  ← Errores de formato/estructura
     *   ↓
     * [2] ModelIO.fromJson(String)              ← Errores de tipo/valor Java
     *   ↓
     * [3] ModelValidator.compare(...)           ← Errores de lógica/semántica
     * </pre>
     *
     * <p><strong>Ejemplo de respuesta válida:</strong></p>
     * <pre>
     * {
     *   "schemaVersion": "1.0",
     *   "types": [{
     *     "id": "Usuario",
     *     "kind": "CLASS",
     *     "visibility": "PUBLIC",
     *     "modifiers": [],
     *     "fields": [],
     *     "methods": [],
     *     "constructors": []
     *   }],
     *   "relationships": [],
     *   "manager": {"id": "Usuario"},
     *   "analysis": {"confidence": "HIGH", "reasons": []}
     * }
     * // Pasa validación ✓
     * </pre>
     *
     * <p><strong>Ejemplos de errores detectados:</strong></p>
     * <pre>
     * // ERROR 1: Falta propiedad requerida
     * {"types": [...], ...}  // Falta 'schemaVersion'
     * → IOException: ...no tiene la propiedad 'schemaVersion'...
     *
     * // ERROR 2: Tipo incorrecto
     * {"schemaVersion": true, ...}  // debería ser string
     * → IOException: ...boolean value found, but a string is required...
     *
     * // ERROR 3: Array vacío donde se requiere al menos uno
     * {"types": [], ...}
     * → IOException: ...array is empty but a minimum length of 1 is required...
     *
     * // ERROR 4: Valor de enumeración inválido
     * {"visibility": "INVALID", ...}
     * → IOException: ...does not have a value in the enumeration...
     *
     * // ERROR 5: Propiedad desconocida en raíz
     * {..., "unknown": "value"}
     * → IOException: ...is not valid under any of the given schemas...
     * </pre>
     *
     * @param json cadena que contiene presuntamente un objeto JSON conforme al esquema
     *             ProjectModel 1.0
     * @throws IOException si el texto no es JSON válido, no contiene un objeto JSON,
     *                     o el objeto no cumple las restricciones del esquema
     *
     * @see ProjectModelSchema#jsonSchema() para obtener el esquema a incluir en prompts
     * @see ModelIO#fromJson(String) para deserialización segura después de validación
     * @see ModelIO#validateSchemaVersion(ProjectModel) para validación de compatibilidad de versiones
     *
     * @example
     * <pre>
     * String llmResponse = ...;
     * try {
     *     ProjectModelSchema.validate(llmResponse);
     *     ProjectModel model = ModelIO.fromJson(llmResponse);
     *     // Continuar con uso del modelo
     * } catch (IOException formatError) {
     *     // Error de formato/estructura JSON
     *     log.error("Respuesta del LLM invalida: " + formatError.getMessage());
     * }
     * </pre>
     */
    public static void validate(String json) throws IOException {
        JsonNode instance = MAPPER.readTree(json);
        if (instance == null || !instance.isObject()) {
            throw new IOException("El JSON del ProjectModel debe ser un objeto");
        }
        Set<ValidationMessage> errors = SCHEMA.validate(instance);
        if (!errors.isEmpty()) {
            String details = errors.stream()
                    .map(ValidationMessage::getMessage)
                    .sorted()
                    .collect(Collectors.joining("; "));
            throw new IOException("El JSON no cumple el esquema ProjectModel 1.0: " + details);
        }
    }

    /**
     * Carga y compila el esquema JSON desde el recurso empaquetado usando JSON Schema Draft 7.
     *
     * <p><strong>Inicialización:</strong> Este método se invoca una única vez en el inicializador
     * estático de la clase (campo {@code SCHEMA}) y el esquema compilado se reutiliza para todas
     * las validaciones posteriores. Esto optimiza el rendimiento al evitar recargar y recompilar
     * el esquema en cada llamada a {@link #validate(String)}.</p>
     *
     * <p><strong>Ubicación del recurso:</strong> El archivo {@code project-model-v1.schema.json}
     * reside en {@code modules/model/src/main/resources/com/crud2gui/model/} y se empaqueta
     * en el JAR del módulo model. Se carga usando {@link Class#getResourceAsStream(String)}
     * con la misma clave que esta clase.</p>
     *
     * <p><strong>Especificación utilizada:</strong> JSON Schema Draft 7, que proporciona
     * capacidades como:</p>
     * <ul>
     *   <li>Propiedades requeridas vs opcionales</li>
     *   <li>Restricciones de tipo (string, number, boolean, array, object)</li>
     *   <li>Restricciones de longitud (minLength, maxLength, minItems, maxItems)</li>
     *   <li>Restricciones de forma (enum, pattern, format)</li>
     *   <li>Esquemas anidados (properties, items para arrays)</li>
     *   <li>Composición de esquemas (allOf, anyOf, oneOf)</li>
     *   <li>Restricción de propiedades desconocidas (additionalProperties: false)</li>
     * </ul>
     *
     * <p><strong>Gestión de errores:</strong> Si el recurso no se encuentra o no se puede leer
     * durante la inicialización de la clase, se lanza {@link ExceptionInInitializerError},
     * que detiene la carga de la clase y proporciona un diagnóstico claro del problema.</p>
     *
     * @return esquema compilado listo para validar instancias JSON mediante
     *         {@link JsonSchema#validate(JsonNode)}
     * @throws ExceptionInInitializerError si el recurso no existe, no se puede leer o no es
     *                                     un esquema JSON válido; esta excepción envuelve la
     *                                     {@link IOException} original
     *
     * @see #SCHEMA campo estático que almacena el esquema compilado
     * @see #RESOURCE nombre del recurso JSON Schema que se carga
     */
    private static JsonSchema loadSchema() {
        try (InputStream input = ProjectModelSchema.class.getResourceAsStream(RESOURCE)) {
            if (input == null) {
                throw new IOException("No se encuentra el recurso " + RESOURCE);
            }
            return JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V7).getSchema(input);
        } catch (IOException exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }
}