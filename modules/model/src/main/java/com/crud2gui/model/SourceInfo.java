package com.crud2gui.model;

import java.util.List;

/**
 * Metadatos de auditoría del análisis estático y informacion de elementos opcionales.
 *
 * <p><strong>Propósito principal:</strong> Almacena información sobre dónde y cuándo se generó
 * un modelo ({@link ProjectModel}), y proporciona un mecanismo para que los docentes declaren
 * elementos opcionales en sus especificaciones. El módulo {@code com.crud2gui.modelvalidator}
 * consume estos avisos al comparar modelos esperados con implementaciones reales de estudiantes.</p>
 *
 * <p><strong>Uso típico en CRUD2GUI:</strong></p>
 * <ol>
 *   <li><strong>Generación (en el analizador estático):</strong>
 *       El {@code ProjectParser} crea un {@code SourceInfo} cuando analiza un proyecto Java.
 *       Los {@code warnings} se generan cuando hay ficheros con errores de sintaxis u otros
 *       problemas que no detienen el análisis pero deben registrarse.</li>
 *   <li><strong>Declaración de opcionalidad (en enunciados docentes):</strong>
 *       El docente usa patrones especiales en los avisos para declarar qué elementos son opcionales
 *       en la solución estudiantil. El validador luego respeta esta flexibilidad.</li>
 *   <li><strong>Validación (en ModelValidator):</strong>
 *       El {@code ModelValidator.validate()} lee los avisos del modelo esperado (docente) para
 *       extraer qué clases, métodos y atributos pueden faltar. Esto permite evaluaciones flexibles.</li>
 * </ol>
 *
 * <p><strong>Patrones de opcionalidad soportados:</strong></p>
 * Los avisos pueden contener directivas especiales que el validador interpreta:
 * <ul>
 *   <li><strong>{@code "OPCIONAL: NombreClase"}</strong>
 *       <br/>La clase especificada puede faltar completamente en la solución del estudiante.
 *       <br/>Ejemplo: {@code "OPCIONAL: Logger"}</li>
 *   <li><strong>{@code "OPCIONAL: NombreClase.atributo"}</strong>
 *       <br/>El atributo especificado puede faltar en la clase.
 *       <br/>Ejemplo: {@code "OPCIONAL: Empresa.saldo"}</li>
 *   <li><strong>{@code "OPCIONAL: NombreClase.metodo()"}</strong>
 *       <br/>El método especificado puede faltar en la clase.
 *       <br/>Ejemplo: {@code "OPCIONAL: Usuario.validar()"} o {@code "OPCIONAL: Empleado.calcularSalario()"}</li>
 *   <li><strong>{@code "NOMBRE_ATRIBUTO_NO_ESPECIFICADO: NombreClase.atributo"}</strong>
 *       <br/>El nombre del atributo no fue fijado en la especificación, pero su tipo sí.
 *       <br/>Permite que el estudiante use nombres diferentes pero con el mismo tipo.</li>
 *   <li><strong>{@code "OPERACIONES_LISTA: NombreClase.atributo(...)"}</strong>
 *       <br/>Define operaciones esperadas sobre colecciones (add, remove, etc.).</li>
 * </ul>
 *
 * <p><strong>Ejemplo de uso en un enunciado:</strong></p>
 * <pre>
 * // Especificación docente con elementos opcionales:
 * List<String> warnings = List.of(
 *     "OPCIONAL: Auditoria",           // Clase completa es opcional
 *     "OPCIONAL: Empresa.registroVentas",  // Atributo opcional
 *     "OPCIONAL: Producto.validar()",      // Método opcional
 *     "NOMBRE_ATRIBUTO_NO_ESPECIFICADO: Empleado.departamento"
 * );
 * SourceInfo source = new SourceInfo("/proyectos/empresa", "2024-11-29T...", 15, warnings);
 * ProjectModel esperado = new ProjectModel(..., source, tipos, relaciones, ...);
 *
 * // Durante la validación:
 * ModelValidator.Result resultado = ModelValidator.validate(esperado, actual);
 * // Si la solución del estudiante falta:
 * // - Clase Auditoria completa → no es error (OPCIONAL)
 * // - Atributo Empresa.registroVentas → no es error (OPCIONAL)
 * // - Método Producto.validar() → no es error (OPCIONAL)
 * // - Atributo Empleado con nombre diferente pero mismo tipo → se mapea automáticamente
 * </pre>
 *
 * <p><strong>Notas de implementación:</strong></p>
 * <ul>
 *   <li>Los avisos se normalizan en el constructor compacto: {@code null} se convierte en
 *       {@code List.of()} (lista vacía inmutable).</li>
 *   <li>Los patrones se definen como expresiones regulares en {@code ModelValidator}
 *       ({@code OPTIONAL_METHOD}, {@code OPTIONAL_FIELD}, etc.) para máxima flexibilidad.</li>
 *   <li>El campo {@code root} es la ruta absoluta donde se ejecutó el análisis (útil para debugging).</li>
 *   <li>El campo {@code generatedAt} es un timestamp ISO-8601 que permite auditoría temporal
 *       de cuándo se generó el modelo.</li>
 * </ul>
 *
 * @param root        ruta absoluta de la carpeta raíz analizada (ej: {@code /home/user/proyecto})
 * @param generatedAt marca de tiempo ISO-8601 de cuándo se ejecutó el análisis
 *                    (ej: {@code 2024-11-29T18:06:22.653+01:00})
 * @param filesParsed número de ficheros {@code .java} encontrados y parseados correctamente
 *                    (incluye solo archivos sin errores fatales de sintaxis)
 * @param warnings    lista de avisos generados durante el análisis. Pueden incluir:
 *                    <ul>
 *                      <li>Errores de sintaxis en ficheros (no fatales, el análisis continúa)</li>
 *                      <li>Clases o tipos no resueltos</li>
 *                      <li><strong>Directivas de opcionalidad</strong> (patrones especiales
 *                          para declarar elementos opcionales: {@code "OPCIONAL: ..."}, etc.)</li>
 *                    </ul>
 *
 * @see ProjectModel para el modelo completo que contiene este {@code SourceInfo}
 * @see {@code com.crud2gui.modelvalidator.ModelValidator} para la lógica que consume estos avisos
 * @see {@code com.crud2gui.javamodelextractor.ProjectParser} para el generador de {@code SourceInfo}
 */
public record SourceInfo(String root, String generatedAt, int filesParsed, List<String> warnings) {

    /**
     * Normaliza los avisos: {@code null} se convierte en una lista vacía inmutable.
     *
     * <p>Este constructor compacto garantiza que {@code this.warnings()} nunca sea {@code null},
     * simplificando la lógica de consumidores.</p>
     */
    public SourceInfo {
        warnings = warnings == null ? List.of() : List.copyOf(warnings);
    }
}
