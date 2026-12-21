package com.crud2gui.model;

import java.util.List;

/**
 * Información de la declaración de un método perteneciente a un tipo del proyecto.
 *
 * <p>Describe la firma del método y sus metadatos: tipo de retorno, visibilidad, modificadores,
 * parámetros, excepciones declaradas, anotaciones, documentación y ubicación. También indica si
 * existe un cuerpo de implementación y conserva evidencia acotada de llamadas directas de alta o
 * baja sobre atributos de colección, sin almacenar las sentencias ni el cuerpo completo.</p>
 *
 * <p>Se define como {@code record} porque agrupa un conjunto fijo de datos sin identidad ni ciclo
 * de vida propios. Java genera sus accesores y métodos de igualdad y representación; las listas se
 * copian al construirlo para evitar modificaciones externas.</p>
 *
 * @param name        nombre del método tal como está declarado
 * @param returnType  referencia al tipo devuelto; {@code void} se representa con un {@link TypeRef}
 *                    cuyo nombre es {@code void}; {@code null} si el tipo no está disponible
 * @param visibility  visibilidad del método; {@code null} si el modelo no puede determinarla
 * @param modifiers   modificadores como {@code abstract}, {@code static} o {@code default}
 * @param parameters  parámetros de la declaración, en orden; cada uno incluye su nombre, tipo y
 *                    si es varargs
 * @param thrown      tipos de las excepciones declaradas explícitamente en {@code throws}
 * @param annotations anotaciones aplicadas al método; se conserva el nombre de cada una, no sus
 *                    argumentos
 * @param hasBody     {@code true} si la declaración contiene un cuerpo de implementación;
 *                    {@code false} para métodos abstractos o declaraciones sin cuerpo
 * @param javadoc     documentación asociada al método, o {@code null} si no existe o no está disponible
 * @param location    archivo y línea de la declaración, o {@code null} si se desconoce la ubicación
 * @param optional    {@code true} si el modelo esperado marca el método como opcional y el
 *                    validador no debe exigirlo; no significa que retorne {@code Optional}
 * @param collectionOperations llamadas directas de mutación sobre atributos de colección detectadas
 *                    en el cuerpo; puede estar vacía si no hay evidencia o no se analizó
 */
public record MethodInfo(String name, TypeRef returnType, Visibility visibility, List<Modifier> modifiers,
                         List<ParameterInfo> parameters, List<TypeRef> thrown,
                         List<AnnotationInfo> annotations, boolean hasBody,
                         JavadocInfo javadoc, Location location, boolean optional,
                         List<CollectionOperationCall> collectionOperations) {

    /**
     * Crea la información del método sin especificar su opcionalidad.
     * Delega en el constructor canónico compacto y establece {@code optional} en {@code false}.
     * La evidencia de operaciones de colección queda vacía.
     *
     */
    public MethodInfo(String name, TypeRef returnType, Visibility visibility, List<Modifier> modifiers,
                      List<ParameterInfo> parameters, List<TypeRef> thrown,
                      List<AnnotationInfo> annotations, boolean hasBody,
                      JavadocInfo javadoc, Location location) {
        this(name, returnType, visibility, modifiers, parameters, thrown, annotations,
                hasBody, javadoc, location, false, List.of());
    }

    /**
     * Constructor compatible con modelos que especifican la opcionalidad pero no evidencia del cuerpo.
     *
     * @param name nombre declarado del método
     * @param returnType tipo devuelto, o {@code null} si se desconoce
     * @param visibility visibilidad declarada
     * @param modifiers modificadores declarados
     * @param parameters parámetros declarados
     * @param thrown excepciones declaradas
     * @param annotations anotaciones declaradas
     * @param hasBody indica si existe cuerpo
     * @param javadoc documentación asociada
     * @param location ubicación del método
     * @param optional indica si el método es opcional en el modelo esperado
     */
    public MethodInfo(String name, TypeRef returnType, Visibility visibility, List<Modifier> modifiers,
                      List<ParameterInfo> parameters, List<TypeRef> thrown,
                      List<AnnotationInfo> annotations, boolean hasBody,
                      JavadocInfo javadoc, Location location, boolean optional) {
        this(name, returnType, visibility, modifiers, parameters, thrown, annotations,
                hasBody, javadoc, location, optional, List.of());
    }

    /**
     * Constructor canónico compacto. Recibe implícitamente los componentes del record; sustituye
     * las listas {@code null} por listas vacías inmutables y copia las demás para evitar
     * modificaciones externas.
     *
     * @param name nombre del método
     * @param returnType tipo devuelto, o {@code null} si no está disponible
     * @param visibility visibilidad, o {@code null} si se desconoce
     * @param modifiers modificadores; {@code null} se normaliza a una lista vacía
     * @param parameters parámetros; {@code null} se normaliza a una lista vacía
     * @param thrown excepciones declaradas; {@code null} se normaliza a una lista vacía
     * @param annotations anotaciones; {@code null} se normaliza a una lista vacía
     * @param hasBody {@code true} si contiene un cuerpo de implementación
     * @param javadoc documentación asociada, o {@code null} si no existe
     * @param location archivo y línea de la declaración, o {@code null} si se desconoce
     * @param optional {@code true} si el modelo esperado marca el método como opcional
     * @param collectionOperations llamadas de colección detectadas en el cuerpo
     */
    public MethodInfo {
        modifiers = modifiers == null ? List.of() : List.copyOf(modifiers);
        parameters = parameters == null ? List.of() : List.copyOf(parameters);
        thrown = thrown == null ? List.of() : List.copyOf(thrown);
        annotations = annotations == null ? List.of() : List.copyOf(annotations);
        collectionOperations = collectionOperations == null ? List.of() : List.copyOf(collectionOperations);
    }
}
