package com.crud2gui.model;

import java.util.List;

/**
 * Información de la declaración de un método perteneciente a un tipo del proyecto.
 *
 * <p>Describe la firma del método y sus metadatos: tipo de retorno, visibilidad, modificadores,
 * parámetros, excepciones declaradas, anotaciones, documentación y ubicación. También indica si
 * existe un cuerpo de implementación, pero no conserva las sentencias de ese cuerpo. El modelo
 * utiliza esta información para representar métodos en el diagrama y comparar las declaraciones
 * esperadas con las encontradas en el código.</p>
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
 */
public record MethodInfo(String name, TypeRef returnType, Visibility visibility, List<Modifier> modifiers,
                         List<ParameterInfo> parameters, List<TypeRef> thrown,
                         List<AnnotationInfo> annotations, boolean hasBody,
                         JavadocInfo javadoc, Location location, boolean optional) {

    /**
     * Crea la información del método sin especificar su opcionalidad.
     * Delega en el constructor canónico compacto y establece {@code optional} en {@code false}.
     * Establece la opcionalidad en {@code false} por defecto.
     *
     */
    public MethodInfo(String name, TypeRef returnType, Visibility visibility, List<Modifier> modifiers,
                      List<ParameterInfo> parameters, List<TypeRef> thrown,
                      List<AnnotationInfo> annotations, boolean hasBody,
                      JavadocInfo javadoc, Location location) {
        this(name, returnType, visibility, modifiers, parameters, thrown, annotations,
                hasBody, javadoc, location, false);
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
     */
    public MethodInfo {
        modifiers = modifiers == null ? List.of() : List.copyOf(modifiers);
        parameters = parameters == null ? List.of() : List.copyOf(parameters);
        thrown = thrown == null ? List.of() : List.copyOf(thrown);
        annotations = annotations == null ? List.of() : List.copyOf(annotations);
    }
}
