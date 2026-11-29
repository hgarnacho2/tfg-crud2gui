package com.crud2gui.model;

import java.util.List;

/**
 * Referencia tipada a una clase, interfaz, enum u otro tipo declarado en Java.
 * Captura la estructura completa de un tipo incluyendo genéricos y arrays,
 * resolviendo completamente la anotación del tipo en la ubicación del código.
 *
 * <p><strong>Propósito arquitectónico:</strong> {@code TypeRef} es el mecanismo
 * central para representar referencias entre tipos en el modelo de proyecto.
 * Aparece en:</p>
 * <ul>
 *   <li>{@link TypeInfo#superclass()}: superclase declarada con {@code extends}</li>
 *   <li>{@link TypeInfo#interfaces()}: interfaces implementadas con {@code implements}
 *       o extendidas con {@code extends} en interfaz</li>
 *   <li>{@link FieldInfo#type()}: tipo de un atributo</li>
 *   <li>{@link ParameterInfo#type()}: tipo de un parámetro</li>
 *   <li>{@link MethodInfo#returnType()}: tipo retornado por un método</li>
 *   <li>{@link TypeRef#arguments()}: argumentos genéricos anidados (recursivo)</li>
 * </ul>
 *
 * <p><strong>Generación de relaciones:</strong> Las relaciones entre tipos se
 * infieren DIRECTAMENTE de {@code TypeRef}. Para cada atributo de tipo {@code TypeRef}:</p>
 * <ul>
 *   <li>Si {@code projectType=true} y es colección (ej: {@code List<Usuario>}):
 *       genera {@link Relation} con {@code kind=AGGREGATION}</li>
 *   <li>Si {@code projectType=true} y es tipo simple (ej: {@code Usuario}):
 *       genera {@link Relation} con {@code kind=ASSOCIATION}</li>
 *   <li>Si {@code projectType=false} (tipo externo): NO genera relación</li>
 * </ul>
 *
 * <p><strong>Resolución completa:</strong> A diferencia de una anotación de tipo
 * en código fuente que podría ser {@code Usuario} o {@code com.empresa.Usuario},
 * {@code TypeRef} resuelve el nombre COMPLETO mediante análisis de imports y
 * contexto de paquete. Esto permite identificar unívocamente el tipo referenciado.</p>
 *
 * <p><strong>Notas de implementación:</strong></p>
 * <ul>
 *   <li>Un tipo primitivo (ej: {@code int}, {@code double}, {@code boolean}) tiene
 *       {@code projectType=false} y {@code qualifiedName=null} (no es instanciable)</li>
 *   <li>Un tipo externo (ej: {@code java.util.List}, {@code org.springframework.stereotype.Service})
 *       tiene {@code projectType=false} pero {@code qualifiedName} resuelto</li>
 *   <li>Un tipo del proyecto (ej: {@code com.empresa.Usuario}) tiene {@code projectType=true}
 *       y {@code qualifiedName} coincide con {@link TypeInfo#id()}</li>
 *   <li>Los argumentos genéricos se resuelven recursivamente: {@code Map<String, List<Usuario>>}
 *       genera argumentos con 2 elementos, el segundo siendo recursivo</li>
 * </ul>
 *
 * <p><strong>Ejemplos de descomposición:</strong></p>
 * <table border="1">
 *   <tr>
 *     <th>Tipo en código</th>
 *     <th>name</th>
 *     <th>qualifiedName</th>
 *     <th>projectType</th>
 *     <th>arguments</th>
 *     <th>arrayDimensions</th>
 *   </tr>
 *   <tr>
 *     <td>{@code int}</td>
 *     <td>{@code "int"}</td>
 *     <td>{@code null}</td>
 *     <td>{@code false}</td>
 *     <td>{@code []}</td>
 *     <td>{@code 0}</td>
 *   </tr>
 *   <tr>
 *     <td>{@code String}</td>
 *     <td>{@code "String"}</td>
 *     <td>{@code "java.lang.String"}</td>
 *     <td>{@code false}</td>
 *     <td>{@code []}</td>
 *     <td>{@code 0}</td>
 *   </tr>
 *   <tr>
 *     <td>{@code Usuario}</td>
 *     <td>{@code "Usuario"}</td>
 *     <td>{@code "com.empresa.Usuario"}</td>
 *     <td>{@code true}</td>
 *     <td>{@code []}</td>
 *     <td>{@code 0}</td>
 *   </tr>
 *   <tr>
 *     <td>{@code List<Usuario>}</td>
 *     <td>{@code "List"}</td>
 *     <td>{@code "java.util.List"}</td>
 *     <td>{@code false}</td>
 *     <td>{@code [TypeRef("Usuario", "com.empresa.Usuario", true, [], 0)]}</td>
 *     <td>{@code 0}</td>
 *   </tr>
 *   <tr>
 *     <td>{@code Map<String, Usuario[]>}</td>
 *     <td>{@code "Map"}</td>
 *     <td>{@code "java.util.Map"}</td>
 *     <td>{@code false}</td>
 *     <td>{@code [TypeRef("String", "java.lang.String", false, [], 0), TypeRef("Usuario", "com.empresa.Usuario", true, [], 1)]}</td>
 *     <td>{@code 0}</td>
 *   </tr>
 *   <tr>
 *     <td>{@code String[][]}</td>
 *     <td>{@code "String"}</td>
 *     <td>{@code "java.lang.String"}</td>
 *     <td>{@code false}</td>
 *     <td>{@code []}</td>
 *     <td>{@code 2}</td>
 *   </tr>
 * </table>
 *
 * <p><strong>Uso en validación:</strong> {@link ModelValidator} usa {@code TypeRef}
 * para:</p>
 * <ul>
 *   <li>Rastrear si una relación referencia un tipo válido del proyecto</li>
 *   <li>Validar que colecciones esperadas (multiplicidad) usen tipos parametrizados</li>
 *   <li>Detectar divergencias entre tipos esperados y reales</li>
 * </ul>
 *
 * @param name            nombre simple del tipo tal como se escribió en el código fuente,
 *                        por ejemplo {@code List}, {@code Usuario}, {@code int} o {@code double}.
 *                        Este es el nombre más cercano al código original
 * @param qualifiedName   nombre completamente cualificado si el tipo está declarado en el
 *                        proyecto o en librerías externas (ej: {@code com.empresa.Usuario},
 *                        {@code java.util.List}, {@code java.lang.String}). Es {@code null}
 *                        para tipos primitivos ({@code int}, {@code boolean}, etc.) que no
 *                        tienen nombre cualificado en Java. <strong>Garantía:</strong>
 *                        Si {@code projectType=true}, entonces {@code qualifiedName} coincide
 *                        exactamente con algún {@link TypeInfo#id()} del proyecto
 * @param projectType     {@code true} si y solo si el tipo está declarado dentro del proyecto
 *                        analizado (es decir, existe un {@link TypeInfo} con {@code id}
 *                        igual a este {@code qualifiedName}). Solo los tipos del proyecto
 *                        generan aristas ({@link Relation}) en el grafo. Los tipos externos
 *                        (JDK, librerías) siempre tienen {@code projectType=false} incluso
 *                        si {@code qualifiedName} se resuelve. <strong>Implicación:</strong>
 *                        CRUD solo genera interfaz para tipos con {@code projectType=true}
 * @param arguments       lista de {@code TypeRef} que representan los argumentos de tipo
 *                        genéricos. Para {@code List<Usuario>}, contiene un elemento:
 *                        {@code TypeRef("Usuario", "com.empresa.Usuario", true, [], 0)}.
 *                        Para {@code Map<String, Usuario>}, contiene dos elementos en orden.
 *                        Para tipos no parametrizados (ej: {@code String}, {@code Usuario}),
 *                        esta lista está vacía. Los argumentos se resuelven recursivamente,
 *                        permitiendo tipos complejos como {@code Map<String, List<Usuario>>}
 * @param arrayDimensions número de dimensiones de array. {@code String[]} tiene 1,
 *                        {@code String[][]]} tiene 2, {@code Usuario} (no array) tiene 0.
 *                        Las dimensiones se aplican DESPUÉS de los argumentos genéricos:
 *                        {@code Usuario[] lista} es un array de Usuario, no Usuario con
 *                        componentes array
 */
public record TypeRef(String name, String qualifiedName, boolean projectType,
                      List<TypeRef> arguments, int arrayDimensions) {

    /**
     * Normaliza los argumentos genéricos: {@code null} se convierte en una lista vacia inmutable.
     */
    public TypeRef {
        arguments = arguments == null ? List.of() : List.copyOf(arguments);
    }

    /**
     * Devuelve el texto para mostrar el tipo en un diagrama de clases o interfaz gráfica.
     *
     * <p><strong>Formato de salida:</strong></p>
     * <ul>
     *   <li>Tipos simples: nombre simple sin cualificación (ej: {@code Usuario}, {@code String})</li>
     *   <li>Genéricos: nombre + argumentos entre {@code <...>}
     *       (ej: {@code List<Usuario>}, {@code Map<String, Producto>})</li>
     *   <li>Arrays: nombre + {@code []} repetido por cada dimensión
     *       (ej: {@code String[]}, {@code Usuario[][]}, {@code List<Usuario>[]}</li>
     *   <li>Combinado: genéricos + arrays (ej: {@code Map<String, Usuario>[]}</li>
     * </ul>
     *
     * <p><strong>Ejemplos de salida:</strong></p>
     * <ul>
     *   <li>{@code TypeRef("int", null, false, [], 0).display()} → {@code "int"}</li>
     *   <li>{@code TypeRef("List", "java.util.List", false, [TypeRef("Usuario", ...)], 0).display()}
     *       → {@code "List<Usuario>"}</li>
     *   <li>{@code TypeRef("Usuario", "com.empresa.Usuario", true, [], 1).display()}
     *       → {@code "Usuario[]"}</li>
     *   <li>{@code TypeRef("Map", "java.util.Map", false, [TypeRef("String", ...), TypeRef("Usuario", ...)], 0).display()}
     *       → {@code "Map<String, Usuario>"}</li>
     * </ul>
     *
     * <p><strong>Notas de implementación:</strong></p>
     * <ul>
     *   <li>Solo usa {@code name}, no {@code qualifiedName} (mantiene visualización legible)</li>
     *   <li>Argumentos se resuelven recursivamente (permite anidar genéricos profundamente)</li>
     *   <li>Los arrays se representan como {@code []}, no {@code ...} ni abreviaturas</li>
     * </ul>
     *
     * @return representación legible del tipo, lista para mostrar en diagrama de clases
     *         (ej: {@code List<Usuario>}, {@code Map<String, Producto>}, {@code int[]},
     *         {@code Usuario[][]})
     */
    public String display() {
        StringBuilder sb = new StringBuilder(name);
        if (!arguments.isEmpty()) {
            sb.append('<');
            for (int i = 0; i < arguments.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(arguments.get(i).display());
            }
            sb.append('>');
        }
        for (int i = 0; i < arrayDimensions; i++) sb.append("[]");
        return sb.toString();
    }
}
