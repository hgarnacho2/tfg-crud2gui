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
 * // 4. AGGREGATION: Agregación (el todo no crea/destruye las partes)
 * class Equipo {
 *   private List&lt;Jugador&gt; jugadores;  // ← Equipo agrupa Jugadores existentes
 * }                                       // ← Los Jugadores pueden existir sin Equipo
 * → Relación: Equipo AGGREGATION Jugador
 *
 * // 5. ASSOCIATION: Asociación (solo referencia sin propiedad)
 * class Persona {
 *   private Empresa empleador;           // ← Persona solo referencia Empresa
 * }                                       // ← Sin propiedad ni responsabilidad
 * → Relación: Persona ASSOCIATION Empresa
 * </pre>
 *
 * <p><strong>Diferencia clave entre AGGREGATION y COMPOSITION:</strong></p>
 * <ul>
 *   <li><strong>COMPOSITION:</strong> El padre es responsable de crear y destruir las partes.
 *       Ejemplo: Casa y Habitaciones (una Habitacion no puede existir sin su Casa)</li>
 *   <li><strong>AGGREGATION:</strong> El padre solo agrupa partes que ya existen.
 *       Ejemplo: Equipo y Jugadores (un Jugador puede cambiar de Equipo o estar en ninguno)</li>
 * </ul>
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
    
    /** Agregación: la parte se recibe de fuera (rombo vacío en UML).
     * Ejemplo: Equipo agrupa Jugadores que pueden existir independientemente. */
    AGGREGATION,
    
    /** Asociación: atributo sin evidencia de relación todo-parte (línea simple en UML).
     * Ejemplo: Persona referencia Empresa sin propiedad ni ciclo de vida compartido. */
    ASSOCIATION
}
