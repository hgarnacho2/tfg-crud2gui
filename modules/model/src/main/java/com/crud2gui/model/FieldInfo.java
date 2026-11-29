package com.crud2gui.model;

import java.util.List;

/**
 * Información de un atributo declarado en un tipo del proyecto. El tipo puede ser una clase, 
 * una interfaz o un {@code record} o un enum.
 * Los componentes de un {@code record} también se representan como atributos en el metamodelo.
 *
 * <p>Describe el nombre y tipo del atributo, su acceso y los metadatos asociados que el modelo
 * necesita para comparar la estructura del proyecto, mostrarla en el diagrama y analizar indicios
 * de relaciones entre tipos. No contiene el valor del atributo ni representa su comportamiento en
 * tiempo de ejecución.</p>
 *
 * <p>Se define como {@code record} porque reúne un conjunto fijo de datos sin identidad ni ciclo
 * de vida propios. Java genera sus accesores y métodos de igualdad y representación. Las listas de
 * modificadores y anotaciones se copian al construirlo para evitar que se alteren desde fuera.</p>
 *
 * @param name              identificador del atributo tal como aparece en el tipo
 * @param type              referencia al tipo del atributo, incluidos genéricos y dimensiones de array
 * @param visibility        visibilidad del atributo; {@code null} si el modelo no puede determinarla. 
 *                          Puede ser {@code public}, {@code protected}, {@code package} o {@code private}
 * @param modifiers         modificadores como {@code static} o {@code final}
 * @param initializedInline {@code true} si hay una expresión inicializadora en la declaración del
 *                          atributo. Por ejemplo, tanto {@code campo = null} como
 *                          {@code campo = new Cliente()} activan esta señal. Durante el análisis
 *                          posterior, {@code RelationAnalyzer} inspecciona el inicializador y los
 *                          cuerpos de constructores y métodos para calcular por separado
 *                          {@link Evidence#createdWithNew()}: si encuentra una creación con
 *                          {@code new} compatible con el tipo asociado, la registra como indicio.
 *                          Por tanto, {@code initializedInline} no activa ni determina por sí solo
 *                          esa señal ni la relación: para destinos que no son enums, la heurística
 *                          propone composición si detecta la creación y asociación si no; los
 *                          enums se clasifican como asociación.
 * @param annotations       anotaciones aplicadas al atributo; cada elemento conserva el nombre,
 *                          pero no los argumentos de la anotación
 * @param javadoc           documentación Javadoc asociada, o {@code null} si no existe o no está disponible
 * @param location          archivo y línea de la declaración, o {@code null} si no se conoce la ubicación
 * @param optional          {@code true} si el modelo esperado marca el atributo como opcional; el
 *                          validador no lo exige en la implementación. No significa que su tipo
 *                          sea {@code Optional}
 */
public record FieldInfo(String name, TypeRef type, Visibility visibility, List<Modifier> modifiers,
                        boolean initializedInline, List<AnnotationInfo> annotations,
                        JavadocInfo javadoc, Location location, boolean optional) {

    /**
     * Sobrecarga del constructor canónico compacto.
     * Crea la información de un atributo cuando no se especifica su opcionalidad.
     * Delega en el constructor canónico compacto y establece {@code optional} en {@code false}
     */
    public FieldInfo(String name, TypeRef type, Visibility visibility, List<Modifier> modifiers,
                     boolean initializedInline, List<AnnotationInfo> annotations,
                     JavadocInfo javadoc, Location location) {
        this(name, type, visibility, modifiers, initializedInline, annotations, javadoc, location, false);
    }

    /**
     * Constructor canónico compacto: recibe implícitamente los componentes del record y normaliza
     * las listas antes de que Java los asigne al objeto.
     *
     * @param modifiers modificadores; {@code null} se sustituye por una lista vacía y, en otro
     *                  caso, se copia a una lista inmutable
     * @param annotations anotaciones; {@code null} se sustituye por una lista vacía y, en otro
     *                    caso, se copia a una lista inmutable
     */
    public FieldInfo {
        modifiers = modifiers == null ? List.of() : List.copyOf(modifiers);
        annotations = annotations == null ? List.of() : List.copyOf(annotations);
    }
}
