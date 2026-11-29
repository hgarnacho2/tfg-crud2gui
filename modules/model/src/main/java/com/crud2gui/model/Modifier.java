package com.crud2gui.model;

/**
 * Modificadores de Java distintos de la visibilidad, que se expresa con {@link Visibility}.
 *
 * <p>Este enum cataloga los modificadores Java que describen propiedades del código más allá
 * del nivel de acceso (público, protegido, paquete, privado). Se utiliza en el metamodelo para
 * anotar tipos, miembros y constructores con metadatos extraídos por análisis estático.</p>
 *
 * <p>Los modificadores se agrupan en categorías según su ámbito:</p>
 * <ul>
 *   <li><strong>Tipos y herencia:</strong> {@link #ABSTRACT}, {@link #FINAL}</li>
 *   <li><strong>Duración y ámbito:</strong> {@link #STATIC}</li>
 * </ul>
 *
 * <p>En el contexto del análisis de código fuente, estos modificadores se extraen de la declaración
 * de tipos y miembros para enriquecer el metamodelo con información semántica. Por ejemplo:
 * <ul>
 *   <li>Un método marcado como {@code ABSTRACT} en una interfaz se documenta para indicar que no
 *       tiene implementación por defecto.</li>
 *   <li>Un método marcado como {@code STATIC} se excluye del análisis de instanciabilidad.</li>
 * </ul>
 * </p>
 *
 * <p><strong>Uso en validación y visualización:</strong>
 * <ul>
 *   <li>{@link #ABSTRACT} afecta a la validación (se ignora en comparaciones) y visualización en 
 *       {@link com.crud2gui.desktop.ui.ClassDiagramView}.</li>
 *   <li>{@link #STATIC} afecta a la validación (detecta métodos no instanciables).</li>
 *   <li>La generación del CRUD se centra en tipos concretos instanciables, independientemente
 *       de estos modificadores.</li>
 * </ul>
 * </p>
 *
 * <p><strong>Nota:</strong> Los modificadores de visibilidad ({@code public}, {@code protected},
 * {@code private}) no se incluyen aquí; se gestionan con la enumeración {@link Visibility}.</p>
 *
 * @see Visibility para modificadores de acceso
 * @see TypeInfo para tipos que pueden portar estos modificadores
 * @see FieldInfo para campos que pueden portar estos modificadores
 * @see MethodInfo para métodos que pueden portar estos modificadores
 */
public enum Modifier {
    /** Clase o metodo abstracto. */
    ABSTRACT,
    /** Miembro de clase (estatico). */
    STATIC,
    /** No puede reasignarse, heredarse o sobrescribirse. */
    FINAL
}
