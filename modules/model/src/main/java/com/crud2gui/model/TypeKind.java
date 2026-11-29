package com.crud2gui.model;

/**
 * Tipo de declaración Java. Categoría fundamental de un {@link TypeInfo} en el
 * modelo del proyecto.
 *
 * <p><strong>Propósito:</strong> Permite clasificar tipos según su naturaleza
 * semántica en Java. Esta clasificación es esencial para:</p>
 * <ul>
 *   <li>Validación de modelos: restricciones específicas por tipo</li>
 *   <li>Generación de CRUD: ciertos tipos (ej: anotaciones) no generan interfaz</li>
 *   <li>Análisis de relaciones: ciertos tipos no pueden ser puntos de relación</li>
 *   <li>Rendering visual: cada tipo se representa distinto en diagramas</li>
 * </ul>
 *
 * <p><strong>Mapeo de modificadores especiales:</strong></p>
 * <ul>
 *   <li>Las clases abstractas se representan como {@code CLASS} con el modificador
 *       {@link Modifier#ABSTRACT} (no existe {@code ABSTRACT_CLASS})</li>
 *   <li>Los interfaces son siempre públicos implícitamente en Java, pero se
 *       respeta la visibilidad explícita si se declara</li>
 * </ul>
 *
 * <p><strong>Notas de implementación:</strong></p>
 * <ul>
 *   <li>Un tipo tiene SOLO un {@code TypeKind} (excluyente)</li>
 *   <li>Las clases internas herdan el {@code TypeKind} del contenedor (ej:
 *       una clase interna anidada en una interfaz sigue siendo {@code CLASS})</li>
 *   <li>Las anotaciones pueden implementar interfaces, pero son fundamentalmente
 *       diferentes de {@code INTERFACE}: generan {@code @interface}, no {@code interface}</li>
 *   <li>Los records se distinguen de {@code CLASS} porque sus
 *       componentes se derivan automáticamente de los parámetros del constructor compacto</li>
 * </ul>
 */
public enum TypeKind {
    /**
     * Clase concreta o abstracta.
     *
     * <p><strong>Sintaxis:</strong> {@code public [abstract] class MiClase { }}</p>
     *
     * <p><strong>Ejemplos:</strong></p>
     * <ul>
     *   <li>{@code class Empleado { }} → Clase concreta</li>
     *   <li>{@code abstract class Animal { void hacerSonido(); }} → Clase abstracta
     *       (detectada con modificador {@link Modifier#ABSTRACT})</li>
     *   <li>{@code class Persona { class Direccion { } }} → Clase contenedora
     *       (Persona es CLASS; Direccion es también CLASS, con enclosingType="Persona")</li>
     * </ul>
     */
    CLASS,

    /**
     * Interfaz Java.
     *
     * <p><strong>Sintaxis:</strong> {@code public interface MiInterfaz { }}</p>
     *
     * <p><strong>Reglas implícitas de Java capturadas en TypeInfo:</strong></p>
     * <ul>
     *   <li>Todos los métodos son implícitamente {@code abstract}. Sin embargo, 
     *       {@link MethodInfo} marca explícitamente
     *       si es {@code abstract}, no dependemos de tipo</li>
     *   <li>Todos los campos son implícitamente {@code public static final}</li>
     * </ul>
     */
    INTERFACE,

    /**
     * Enumeración (enum).
     *
     * <p><strong>Sintaxis:</strong> {@code public enum MiEnum { CONSTANTE1, CONSTANTE2; }}</p>
     *
     * <p><strong>Ejemplos:</strong></p>
     * <ul>
     *   <li>{@code enum Prioridad { BAJA, MEDIA, ALTA; }} → Enum simple</li>
     * </ul>
     *
     * <p><strong>Especificidades del modelo:</strong></p>
     * <ul>
     *   <li>Las constantes se almacenan en {@link TypeInfo#enumConstants()}</li>
     *   <li>Un enum puede tener constructor privado (capturado en {@link ConstructorInfo}
     *       con visibilidad PRIVATE)</li>
     *   <li>Puede implementar interfaces</li>
     * </ul>
     */
    ENUM,

    /**
     * Record.
     *
     * <p><strong>Sintaxis:</strong> {@code public record MiRecord(String nombre, int edad) { }}</p>
     *
     * <p><strong>Ejemplos:</strong></p>
     * <ul>
     *   <li>{@code record Persona(String nombre, int edad) { }} → Record simple
     *       (nombre y edad son campos finales automáticos)</li>
     *   <li>{@code record Empleado(String id, Departamento depto) { }} → Record
     *       con relación (depto genera Relation hacia Departamento)</li>
     *   <li>{@code record Punto(double x, double y) { public double distancia() { ... } }}
     *       → Record con método personalizado</li>
     * </ul>
     *
     * <p><strong>Especificidades del modelo:</strong></p>
     * <ul>
     *   <li>Los componentes del record (parámetros del constructor compacto) se
     *       almacenan en {@link TypeInfo#fields()} como {@link FieldInfo} con
     *       visibilidad PRIVATE y modificador FINAL automático</li>
     *   <li>Genera automáticamente {@code equals()}, {@code hashCode()}, {@code toString()}
     *       y un constructor canónico</li>
     *   <li>Los métodos explícitos se capturan en {@link TypeInfo#methods()} normalmente</li>
     *   <li>Es inmutable por diseño (todos los campos son final)</li>
     * </ul>
     *
     * <p><strong>Comportamiento en validación:</strong></p>
     * <ul>
     *   <li>Los validadores deben respetar la inmutabilidad (no esperar setters)</li>
     *   <li>Los componentes son esenciales; faltar uno invalida el record</li>
     * </ul>
     */
    RECORD,

    /**
     * Declaración de anotación ({@code @interface}).
     *
     * <p><strong>Sintaxis:</strong> {@code public @interface MiAnotacion { ... }}</p>
     *
     * <p><strong>Ejemplos:</strong></p>
     * <ul>
     *   <li>{@code @interface Deprecated { }} → Anotación simple, sin elementos</li>
     *   <li>{@code @interface ForeignKey { String table(); String column() default "id"; }}
     *       → Anotación con elementos obligatorios y opcionales</li>
     *   <li>{@code @interface Componente { Class<?> tipo(); }} → Anotación con
     *       elemento de tipo Class</li>
     * </ul>
     *
     * <p><strong>Especificidades del modelo:</strong></p>
     * <ul>
     *   <li>Los elementos de la anotación se almacenan como {@link MethodInfo}
     *       en {@link TypeInfo#methods()}</li>
     *   <li>Es un tipo especial que no puede implementarse ni instanciarse directamente</li>
     *   <li>Se usa para aplicar metadatos a otros tipos, campos, métodos, etc.</li>
     * </ul>
     *
     * <p><strong>Comportamiento en validación y CRUD:</strong></p>
     * <ul>
     *   <li>Las anotaciones NO generan interfaz CRUD (no son entidades)</li>
     *   <li>Se validan sus elementos, pero no sus instancias</li>
     *   <li>Se usam comúnmente en especificaciones para marcar restricciones
     *       (ej: {@code @Entity}, {@code @Column}, {@code @Validable})</li>
     * </ul>
     */
    ANNOTATION
}
