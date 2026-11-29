package com.crud2gui.model;

/**
 * ==================================
 * Arista del grafo de tipos
 * ==================================
 * 
 * Representa una relación entre dos tipos del proyecto. Las relaciones son la información
 * secundaria del modelo: mientras que {@link TypeInfo} representa los nodos (clases, interfaces, enumeraciones),
 * {@code Relation} representa las aristas (herencia, implementación, asociación, agregación, composición).
 *
 * <p><strong>Estructura de una relación:</strong></p>
 * <ul>
 *   <li><strong>Origen y destino:</strong> dos identificadores de tipos (normalmente clases), {@code from} y {@code to}</li>
 *   <li><strong>Tipo:</strong> la semántica de la conexión ({@code INHERITANCE}, {@code REALIZATION}, {@code ASSOCIATION}, {@code AGGREGATION}, {@code COMPOSITION})</li>
 *   <li><strong>Atributo intermediario:</strong> el campo Java que origina la asociación (ej: un atributo de tipo Person en Empresa)</li>
 *   <li><strong>Multiplicidad:</strong> cuántas instancias pueden participar (ej: {@code 0..1} en un extremo de una asociación)</li>
 *   <li><strong>Confianza:</strong> grado de certidumbre en la clasificación de la relación (HIGH, MEDIUM, LOW)</li>
 *   <li><strong>Evidencia:</strong> los hechos que sustentan por qué se clasificó así la relación</li>
 * </ul>
 *
 * <p><strong>Tipos de relación ({@link RelationKind}):</strong></p>
 * <ul>
 *   <li>{@code INHERITANCE}: herencia de clase ({@code extends} en Java)</li>
 *   <li>{@code REALIZATION}: implementación de interfaz ({@code implements} en Java; llamado "realización" en UML)</li>
 *   <li>{@code ASSOCIATION}: asociación simple (Empresa tiene Empleado; relación débil, sin ciclo de vida compartido)</li>
 *   <li>{@code AGGREGATION}: agregación (Departamento agrupa Empleado; relación de propiedad compartida)</li>
 *   <li>{@code COMPOSITION}: composición (Casa contiene Habitación; relación de ciclo de vida, el todo crea y destruye las partes)</li>
 * </ul>
 *
 * <p><strong>Ejemplo de relaciones en un modelo de personas y empresas:</strong></p>
 * <pre>
 * // Clase: Person
 * class Person { ... }
 * 
 * // Clase: Empresa, con atributo que asocia
 * class Empresa {
 *   private Person gerente;              // ← origen de relación ASSOCIATION
 *   private List&lt;Person&gt; empleados;    // ← origen de relación AGGREGATION
 * }
 * 
 * // Relación inferida por el analizador:
 * new Relation(
 *   ASSOCIATION,             // kind: Empresa se asocia con Person
 *   "Empresa",               // from: origen
 *   "Person",                // to: destino
 *   "gerente",               // via: el atributo que crea la asociación
 *   "1",                     // multiplicity: cada Empresa tiene 1 gerente
 *   HIGH,                    // confidence: fuerte confianza (tipo explícito)
 *   Evidence(...)            // evidence: el atributo y su tipo
 * )
 * </pre>
 *
 * <p><strong>Propósito en el análisis estático:</strong></p>
 * Las relaciones se calculan después de haber extraído todos los tipos. El análisis identifica:
 * <ul>
 *   <li><strong>Herencia/implementación:</strong> mediante la inspección del AST ({@code extends}, {@code implements}) → {@code INHERITANCE} o {@code REALIZATION}</li>
 *   <li><strong>Asociaciones:</strong> mediante el análisis de atributos (el tipo de un campo define el destino) → {@code ASSOCIATION}, {@code AGGREGATION} o {@code COMPOSITION}</li>
 *   <li><strong>Multiplicidad:</strong> detectando si el atributo es un {@code List}, {@code Set}, array, etc., versus un tipo simple</li>
 *   <li><strong>Confianza:</strong> basada en si la información es explícita (ej: tipo declarado) o inferida (ej: nombre de variable)</li>
 * </ul>
 *
 * <p><strong>Significado de {@code via}:</strong></p>
 * Para herencia ({@code INHERITANCE}) e implementación ({@code REALIZATION}), el campo {@code via} es {@code null}
 * porque la relación no tiene un intermediario. Para asociaciones ({@code ASSOCIATION}), agregación ({@code AGGREGATION})
 * y composición ({@code COMPOSITION}), {@code via} contiene el nombre del atributo Java que origina la relación
 * (ej: {@code "gerente"}, {@code "empleados"}). Esta información es útil para vincular la relación con el atributo
 * correspondiente en {@link TypeInfo}.
 *
 * <p><strong>Significado de {@code multiplicity}:</strong></p>
 * La multiplicidad describe cuántas instancias del tipo destino pueden asociarse con una instancia del tipo origen.
 * Ejemplos en UML:
 * <ul>
 *   <li>{@code null}: no aplica (usado en herencia, implementación)</li>
 *   <li>{@code "1"}: relación 1-a-1 (cada Empresa tiene exactamente 1 gerente)</li>
 *   <li>{@code "0..1"}: cero o uno (cada Persona puede tener como máximo 1 jefe)</li>
 *   <li>{@code "0..*"}: cero o más (cada Empresa puede tener varios empleados)</li>
 *   <li>{@code "*"}: sinónimo de {@code "0..*"}</li>
 * </ul>
 * Se infiere detectando si el atributo es una colección (List, Set, Collection) o un tipo simple.
 *
 * <p><strong>Significado de {@code confidence} y {@code evidence}:</strong></p>
 * La confianza indica cuán fuerte es la evidencia de que la relación es del tipo indicado. {@code Evidence}
 * almacena los hechos que respaldan esa clasificación (ej: si el tipo está explícitamente declarado,
 * si se dedujo del nombre de la variable, si se encontró una anotación, etc.). Estos datos permiten
 * que un usuario o validador revise por qué se tomó cierta decisión.
 *
 * <p><strong>Uso típico en la aplicación:</strong></p>
 * Las relaciones se utilizan para:
 * <ul>
 *   <li>Renderizar el diagrama de clases visual (nodos = tipos, aristas = relaciones)</li>
 *   <li>Detectar estructuras de datos (ej: identificar si una clase gestiona colecciones)</li>
 *   <li>Validar modelos (ej: comparar relaciones esperadas vs. reales al evaluar una solución estudiantil)</li>
 *   <li>Análisis de alcance (ej: identificar qué tipos están conectados, componentes independientes, etc.)</li>
 * </ul>
 *
 * <p><strong>Notas de implementación:</strong></p>
 * Este {@code record} es inmutable y se serializa a JSON como parte de {@link ProjectModel}.
 * Todos sus campos son accesibles mediante getters generados automáticamente por el record.
 * Para inspeccionar o modificar una relación, es necesario crear una instancia nueva (patrón inmutable).
 *
 * @param kind         {@link RelationKind} que especifica la semántica: {@code INHERITANCE} (herencia),
 *                     {@code REALIZATION} (interfaz), {@code ASSOCIATION} (asociación),
 *                     {@code AGGREGATION} (agregación), {@code COMPOSITION} (composición)
 * @param from         identificador simple del tipo origen (ej: {@code "Empresa"}). Debe coincidir
 *                     con el {@code id} de algún {@link TypeInfo} en el modelo
 * @param to           identificador simple del tipo destino (ej: {@code "Person"}). Debe coincidir
 *                     con el {@code id} de algún {@link TypeInfo} en el modelo o ser un tipo
 *                     predefinido (ej: {@code "Object"})
 * @param via          nombre del atributo Java que origina la relación (ej: {@code "gerente"},
 *                     {@code "empleados"}). Solo tiene sentido para {@code ASSOCIATION},
 *                     {@code AGGREGATION} y {@code COMPOSITION}. Es {@code null} para {@code INHERITANCE}
 *                     e {@code REALIZATION} porque la herencia no tiene atributo intermediario
 * @param multiplicity cadena que indica la multiplicidad en el extremo destino según UML
 *                     (ej: {@code "1"}, {@code "0..1"}, {@code "0..*"}). Es {@code null} cuando
 *                     no aplica (herencia, implementación). Se deduce del tipo del atributo:
 *                     si es {@code List}, {@code Set}, array, etc. → {@code "0..*"}; si es un tipo simple → {@code "1"}
 * @param confidence   {@link Confidence} que valora la fiabilidad de la clasificación
 *                     (HIGH si el tipo es explícito, MEDIUM si se deduce del nombre, LOW si es ambiguo)
 * @param evidence     {@link Evidence} que agrupa los hechos que respaldan la clasificación
 *                     (ej: "tipo declarado explícitamente", "deducido como colección", "encontrado modifier final")
 *
 * @see RelationKind para los tipos de relación disponibles
 * @see Confidence para los niveles de confianza
 * @see Evidence para la estructura de hechos que respaldan la clasificación
 * @see TypeInfo para la definición de tipos (nodos del grafo)
 * @see ProjectModel para el metamodelo completo que contiene tipos y relaciones
 */
public record Relation(RelationKind kind, String from, String to, String via,
                       String multiplicity, Confidence confidence, Evidence evidence) { }
