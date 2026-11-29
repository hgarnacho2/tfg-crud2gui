package com.crud2gui.model;

/**
 * Tipos de relación entre dos tipos del proyecto, según la semántica UML estricta.
 *
 * <p><strong>Nota sobre la terminología:</strong> Los nombres de estos enums siguen la especificación
 * UML (Unified Modeling Language), no la sintaxis Java. Por ejemplo, {@code REALIZATION} corresponde
 * a la palabra clave Java {@code implements}. Esta elección permite que el modelo sea independiente
 * del lenguaje de programación y se alinee con diagramas UML estándar.</p>
 *
 * <p><strong>Ejemplos muy simples de cada tipo de relación:</strong></p>
 * <pre>
 * // 1. INHERITANCE: Herencia (extends)
 * class Coche extends Vehiculo { }
 * → Relación: Coche INHERITANCE Vehiculo
 *
 * // 2. REALIZATION: Implementación de interfaz (implements)
 * class ArrayList implements List { }
 * → Relación: ArrayList REALIZATION List
 *
 * // 3. COMPOSITION: Composición (el todo crea y destruye las partes)
 * class Casa {
 *   private Habitacion[] habitaciones;  // ← Casa crea las Habitaciones
 * }                                      // ← Cuando Casa se destruye, desaparecen
 * → Relación: Casa COMPOSITION Habitacion
 *
 * // 4. AGGREGATION: Agregación (relación "contiene" pero sin ciclo de vida)
 * class Equipo {
 *   private List&lt;Jugador&gt; jugadores;  // ← Equipo CONTIENE Jugadores
 * }                                       // ← Los Jugadores pueden existir sin Equipo
 * → Relación: Equipo AGGREGATION Jugador
 *
 * // 5. ASSOCIATION: Asociación (referencia sin relación "contiene")
 * class Empleado {
 *   private Departamento departamento;  // ← Empleado REFERENCIA Departamento
 * }                                      // ← No es "Empleado contiene Departamento"
 * → Relación: Empleado ASSOCIATION Departamento
 * </pre>
 *
 * <p><strong>Diferencia clave: AGGREGATION vs ASSOCIATION</strong></p>
 * <p>Ambas permiten que la parte exista sin el todo, pero con semánticas diferentes:</p>
 * <ul>
 *   <li><strong>AGGREGATION (Contiene, pero débilmente):</strong>
 *       <ul>
 *         <li>Semántica: "El TODO CONTIENE las PARTES"</li>
 *         <li>Ejemplo: Equipo CONTIENE Jugadores (un todo con múltiples partes)</li>
 *         <li>Lógica: "Equipo y Jugadores" = unidad conceptual (un Equipo es un grupo de Jugadores)</li>
 *         <li>Símbolo UML: ◇ (rombo vacío)</li>
 *       </ul>
 *   </li>
 *   <li><strong>ASSOCIATION (Solo referencia, sin "contención"):</strong>
 *       <ul>
 *         <li>Semántica: "El OBJETO REFERENCIA otro OBJETO" (como dos cosas independientes)</li>
 *         <li>Ejemplo: Empleado REFERENCIA Departamento (dos entidades separadas, no una "unidad")</li>
 *         <li>Lógica: "Empleado" y "Departamento" son completamente independientes (Empleado es una persona, Departamento es una unidad organizativa)</li>
 *         <li>Símbolo UML: ─ (línea simple)</li>
 *       </ul>
 *   </li>
 * </ul>
 *
 * <p><strong>Regla práctica para distinguirlas:</strong></p>
 * <ul>
 *   <li>¿Puedes decir "El TODO CONTIENE las PARTES"? → AGGREGATION (Equipo contiene Jugadores)</li>
 *   <li>¿Es solo una referencia de un objeto a otro sin relación "contiene"? → ASSOCIATION (Empleado trabaja en Departamento)</li>
 * </ul>
 *
 * <p><strong>Comparativa de las 5 relaciones:</strong></p>
 * <pre>
 * INHERITANCE:   Coche extends Vehiculo        → ES UN
 * REALIZATION:   ArrayList implements List     → IMPLEMENTA
 * COMPOSITION:   Casa tiene Habitaciones       → CONTIENE y CONTROLA ciclo de vida
 * AGGREGATION:   Equipo tiene Jugadores        → CONTIENE pero NO controla ciclo de vida
 * ASSOCIATION:   Empleado trabaja en Departamento → REFERENCIA (sin semántica de "contiene")
 * </pre>
 */
public enum RelationKind {
    /** Herencia ({@code extends} en Java): línea continua con triángulo vacío en diagrama UML. */
    INHERITANCE,
    
    /** Realización de interfaz ({@code implements} en Java): línea discontinua con triángulo vacío
     * en diagrama UML. En UML se llama "REALIZATION", aunque en Java decimos "implementa". */
    REALIZATION,
    
    /** Composición: la parte la crea el todo y no se recibe de fuera (rombo relleno en UML).
     * Ejemplo: Casa contiene Habitaciones que no pueden existir sin la Casa. */
    COMPOSITION,
    
    /** Agregación: relación "contiene" pero sin ciclo de vida (rombo vacío en UML).
     * Ejemplo: Equipo contiene Jugadores pero los Jugadores pueden existir sin Equipo.
     * Diferencia con ASSOCIATION: hay semántica de "contención", solo que sin responsabilidad. */
    AGGREGATION,
    
    /** Asociación: referencia sin semántica de "contención" (línea simple en UML).
     * Ejemplo: Persona referencia Pasaporte, pero no es una relación "Persona contiene Pasaporte".
     * Diferencia con AGGREGATION: es solo una referencia de un objeto a otro, sin relación todo-parte. */
    ASSOCIATION
}
