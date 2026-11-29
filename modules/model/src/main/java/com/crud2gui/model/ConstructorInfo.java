package com.crud2gui.model;

import java.util.List;

/**
 * Información de un constructor declarado en un tipo del proyecto.
 *
 * <p>Este objeto conserva los datos de la firma del constructor que interesan al metamodelo:
 * visibilidad, parámetros, excepciones declaradas, anotaciones, documentación Javadoc y ubicación
 * en el código. No contiene el cuerpo ni representa la lógica de inicialización.</p>
 *
 * <p>Se define como {@code record} porque es un objeto de datos con un conjunto fijo de componentes
 * y sin identidad o ciclo de vida propios. Java genera sus accesores y métodos de igualdad y
 * representación; además, las listas se copian al construirlo para que no puedan modificarse desde
 * fuera.</p>
 *
 * @param visibility  visibilidad declarada del constructor, incluida la visibilidad de paquete
 *                    cuando no tiene modificador de acceso; {@code null} si se desconoce
 * @param parameters  parámetros de la declaración en su orden original; cada uno incluye nombre,
 *                    tipo e indicación de varargs
 * @param thrown      tipos de las excepciones declaradas explícitamente en la cláusula
 *                    {@code throws}; no representa todas las excepciones que el cuerpo podría lanzar
 * @param annotations anotaciones aplicadas al constructor; cada elemento conserva el nombre de la
 *                    anotación, no sus argumentos
 * @param javadoc     documentación asociada al constructor, o {@code null} si no existe o no está
 *                    disponible
 * @param location    archivo y línea de la declaración en el código fuente, o {@code null} si no
 *                    se conoce la ubicación
 */
public record ConstructorInfo(Visibility visibility, List<ParameterInfo> parameters,
                              List<TypeRef> thrown, List<AnnotationInfo> annotations,
                              JavadocInfo javadoc, Location location) {

    /**
     * Constructor canónico compacto. Recibe implícitamente los componentes declarados en el
     * encabezado del record y normaliza sus listas antes de que Java los asigne al objeto. 
     * Normaliza las listas: {@code null} se convierte en una lista vacía inmutable.
     */
    public ConstructorInfo {
        //list.of se utiliza para crear listas vacías inmutables cuando se recibe null
        //List.copyOf se utiliza para crear copias inmutables de las listas recibidas
        parameters = parameters == null ? List.of() : List.copyOf(parameters);
        thrown = thrown == null ? List.of() : List.copyOf(thrown);
        annotations = annotations == null ? List.of() : List.copyOf(annotations);
    }
}
