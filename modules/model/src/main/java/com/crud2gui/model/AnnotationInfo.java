package com.crud2gui.model;

/**
 * Representa en el metamodelo una anotación Java aplicada a un tipo o a uno de sus miembros.
 *
 * <p>En Java, una anotación es una marca declarativa que comienza con {@code @} y añade
 * metadatos a una declaración. Por ejemplo, {@code @Override} indica que un método sobrescribe
 * otro, mientras que {@code @Deprecated} señala que un elemento está obsoleto. El compilador,
 * herramientas de análisis o bibliotecas pueden consultar esos metadatos para aplicar reglas o
 * comportamientos específicos; la anotación por sí sola no cambia la lógica del método.</p>
 *
 * <p>Este tipo conserva únicamente el nombre de la anotación encontrado en el código. No almacena
 * sus argumentos o valores ni determina qué significado tiene para la aplicación. Por ejemplo,
 * {@code @Column(name = "email")} se representa por {@code Column}; no se conserva
 * {@code name = "email"} ni se interpreta esa configuración. Así se pueden reconocer las
 * anotaciones presentes en los tipos y miembros del modelo sin acoplar el metamodelo a una
 * biblioteca concreta.</p>
 *
 * <p>Estos metadatos podrían servir para mejorar la generación del CRUD: por ejemplo,
 * una anotación de identificador podría ayudar a determinar la clave del objeto, una anotación de
 * validación podría aportar restricciones a un formulario y una anotación de relación podría
 * orientar cómo representar un campo asociado. </p>
 *
 * <p>Se define como {@code record} porque es un objeto de datos con un único componente,
 * {@code name}; Java genera automáticamente su constructor, el acceso al componente y los
 * métodos de igualdad(equals será true si name es igual) y representación (toString) 
 * automáticamente.</p>
 *
 * @param name nombre de la anotacion tal como se escribio, sin la arroba
 */
public record AnnotationInfo(String name) { }
