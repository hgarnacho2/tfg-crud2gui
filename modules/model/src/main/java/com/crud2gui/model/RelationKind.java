package com.crud2gui.model;

/**
 * Tipos de relación entre dos tipos del proyecto, según la semántica UML estricta.
 *
 * <p><strong>Nota sobre la terminología:</strong> Los nombres de estos enums siguen la especificación
 * UML (Unified Modeling Language), no la sintaxis Java. Por ejemplo, {@code REALIZATION} corresponde
 * a la palabra clave Java {@code implements}. Esta elección permite que el modelo sea independiente
 * del lenguaje de programación y se alinee con diagramas UML estándar.</p>
 */
public enum RelationKind {
    /** Herencia ({@code extends} en Java): línea continua con triángulo vacío en diagrama UML. */
    INHERITANCE,
    
    /** Realización de interfaz ({@code implements} en Java): línea discontinua con triángulo vacío
     * en diagrama UML. En UML se llama "REALIZATION", aunque en Java decimos "implementa". */
    REALIZATION,
    
    /** Composición: la parte la crea el todo y no se recibe de fuera (rombo relleno en UML). */
    COMPOSITION,
    
    /** Agregación: la parte se recibe de fuera (rombo vacío en UML). */
    AGGREGATION,
    
    /** Asociación: atributo sin evidencia de relación todo-parte (línea simple en UML). */
    ASSOCIATION
}
