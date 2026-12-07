package com.crud2gui.model;

import java.util.List;

/**
 * <p>Elemento Raíz del metamodelo de un proyecto</p>
 * 
 * <p>Se compone de:</p>
 * <ol>
 *   <li><strong>Tipos (nodos)</strong> {@code TypeInfo} → son las clases, interfaces, enumeraciones y otros tipos declarados en el proyecto</li>
 *   <li><strong>Relaciones (aristas)</strong> {@code Relation} → representan las conexiones entre los tipos, como herencia, implementación o asociaciones</li>
 *   <li><strong>Análisis</strong> {@code Analysis} → contiene información derivada del proyecto, como la candidata a clase gestora y otros resultados del
 *     análisis estático</li>
 * </ol>
 *
 * <p><strong>Uso dual: Código + LLM</strong></p>
 * <p>{@code ProjectModel} es el formato de intercambio universal en CRUD2GUI. Se genera de DOS formas diferentes:</p>
 * <ol>
 *   <li><strong>Desde código Java (análisis estático):</strong>
 *       <br/>{@code com.crud2gui.javamodelextractor.ProjectParser} escanea archivos {@code .java},
 *       construye el AST con JavaParser, y genera {@code ProjectModel} directamente como objetos Java.
 *       Los datos son extraídos con alta confianza (tipos explícitos, declaraciones visibles).
 *       <br/>Flujo: Código Java → JavaParser (AST) → Análisis relaciones/tipos → {@code new ProjectModel(...)} → ModelIO.toJson()
 *   </li>
 *   <li><strong>Desde enunciado PDF + LLM (análisis generativo):</strong>
 *       <br/>El docente carga un PDF con la especificación. El LLM (Claude, GPT, etc.) lee el PDF y genera
 *       {@code ProjectModel} en formato JSON (siguiendo {@link ProjectModelSchema}). Jackson deserializa
 *       el JSON a un {@code ProjectModel} tipado.
 *       <br/>Flujo: PDF → Texto → LLM → JSON (cumple schema) → Validación → ModelIO.fromJson() → {@code ProjectModel}
 *   </li>
 * </ol>
 *
 * <p><strong>Serialización/Deserialización (JSON):</strong></p>
 * {@code ProjectModel} es una instancia de {@code record} y se serializa automáticamente por Jackson.
 * {@link ModelIO} maneja la conversión bidireccional:
 * <ul>
 *   <li>{@code ModelIO.toJson(ProjectModel)} → Serializa a JSON y valida contra {@link ProjectModelSchema}</li>
 *   <li>{@code ModelIO.fromJson(String)} → Deserializa JSON a {@code ProjectModel} tipado</li>
 *   <li>El JSON actúa como contrato entre componentes: lo importante es que esté validado contra el esquema</li>
 * </ul>
 *
 * <p><strong>Validación del esquema:</strong></p>
 * Cuando el {@code ProjectModel} se serializa con {@code ModelIO.toJson()}, el JSON generado se valida
 * automáticamente contra {@link ProjectModelSchema}. Cuando se deserializa desde fuentes no confiables
 * (como respuestas de LLM), debe validarse explícitamente:
 * <pre>
 * // JSON de un LLM (no confiable)
 * String llmJson = obtenerDelLLM();
 * 
 * // Validar explícitamente antes de deserializar
 * ProjectModelSchema.validate(llmJson);
 * ProjectModel model = ModelIO.fromJson(llmJson);
 * </pre>
 *
 * <p><strong>Ubicación e índices (root):</strong></p>
 * El campo {@code source.root()} es la carpeta analizada (en el caso de código) o {@code null}
 * (en el caso de LLM, que genera desde PDF sin carpeta). Los componentes pueden usarlo para debugging.
 *
 * <p><strong>Compatibilidad de versiones:</strong></p>
 * El campo {@code schemaVersion} permite evolución del formato. Jackson ignora propiedades desconocidas,
 * facilitando que versiones antiguas del código lean JSON generado por versiones futuras (siempre que
 * el número mayor no cambie). Ver {@link ModelIO#validateSchemaVersion(ProjectModel)}.
 *
 * <p><strong>Clases relacionadas:</strong></p>
 * <ul>
 *   <li>{@link ModelIO}: serialización/deserialización</li>
 *   <li>{@link ProjectModelSchema}: validación del JSON</li>
 *   <li>{@code com.crud2gui.javamodelextractor.ProjectParser}: generación desde código</li>
 *   <li>{@code com.crud2gui.desktop.teacher.sections.ModelFromStatementSection}: generación desde LLM</li>
 *   <li>{@link SourceInfo}: metadatos de origen</li>
 * </ul>
 * 
 * @param schemaVersion versión del formato; la versión mayor debe coincidir al leer
 * @param expectedManagerId id simple de la clase gestora exigida por el enunciado, o {@code null} si no se especifica
 * @param source        origen y metadatos de la generación (carpeta raíz, timestamp, avisos de opcionalidad)
 * @param types         tipos declarados en el proyecto
 * @param relations     relaciones entre los tipos calculadas por el parser
 * @param analysis      resultados calculados, incluida la candidata a clase gestora
 *
 */
public record ProjectModel(String schemaVersion, String expectedManagerId, SourceInfo source, List<TypeInfo> types,
                           List<Relation> relations, Analysis analysis) {

    /** Version actual del esquema JSON. */
    public static final String CURRENT_SCHEMA = "1.0";

    /** Mantiene compatibilidad con callers que aun no proporcionan una gestora esperada. */
    public ProjectModel(String schemaVersion, SourceInfo source, List<TypeInfo> types,
                        List<Relation> relations, Analysis analysis) {
        this(schemaVersion, null, source, types, relations, analysis);
    }

    /**
     * Constructor compacto que normaliza las listas de tipos y relaciones.
     * Normaliza las listas: {@code null} se convierte en una lista vacia inmutable.
     */
    public ProjectModel {
        // Normaliza las listas de tipos y relaciones: null se convierte en lista vacia inmutable
        //List.of() crea una lista vacia inmutable
        types = types == null ? List.of() : List.copyOf(types);
        relations = relations == null ? List.of() : List.copyOf(relations);
    }
}
