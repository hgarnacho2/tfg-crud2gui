package com.crud2gui.model;

import java.util.List;

/**
 * Referencia tipada a una clase, interfaz, enum u otro tipo declarado en Java,
 * incluyendo genéricos y arrays completamente resueltos.
 *
 * <p><strong>Para qué sirve:</strong> Capturar información necesaria para inferir
 * multiplicidad (colecciones → 0..*, Optional → 0..1), resolver genéricos anidados
 * recursivamente, generar relaciones (solo tipos con {@code projectType=true}), y
 * validar modelos respetando tipos complejos.</p>
 *
 * <p><strong>Diferencia con Relation:</strong> TypeRef es el <strong>dato bruto</strong>
 * ("field has type List&lt;Usuario&gt;"), mientras que Relation es el <strong>análisis</strong>
 * ("Empresa → Usuario via empleados, multiplicity 0..*"). Sin TypeRef, perderías multiplicidad
 * e información de genéricos/arrays.</p>
 *
 * <p><strong>Ejemplos de uso real:</strong></p>
 * <table border="1">
 *   <tr>
 *     <th>Atributo</th>
 *     <th>TypeRef estructura</th>
 *     <th>Multiplicidad</th>
 *     <th>Relación</th>
 *   </tr>
 *   <tr>
 *     <td>{@code private Usuario gerente;}</td>
 *     <td>TypeRef("Usuario", ..., true, [], 0)</td>
 *     <td>1</td>
 *     <td>Empresa → Usuario (ASSOCIATION)</td>
 *   </tr>
 *   <tr>
 *     <td>{@code private List<Usuario> empleados;}</td>
 *     <td>TypeRef("List", ..., false, [Usuario TypeRef], 0)</td>
 *     <td>0..* (detecta List)</td>
 *     <td>Empresa → Usuario (AGGREGATION)</td>
 *   </tr>
 *   <tr>
 *     <td>{@code private Optional<Usuario> director;}</td>
 *     <td>TypeRef("Optional", ..., false, [Usuario TypeRef], 0)</td>
 *     <td>0..1 (detecta Optional)</td>
 *     <td>Empresa → Usuario (ASSOCIATION)</td>
 *   </tr>
 *   <tr>
 *     <td>{@code private Usuario[] junta;}</td>
 *     <td>TypeRef("Usuario", ..., true, [], 1)</td>
 *     <td>0..* (arrayDimensions=1)</td>
 *     <td>Empresa → Usuario (AGGREGATION)</td>
 *   </tr>
 * </table>
 *
 * <p><strong>Notas:</strong> Tipos primitivos ({@code int}) tienen {@code projectType=false}
 * y {@code qualifiedName=null}. Genéricos se resuelven recursivamente (ej: {@code Map<String, List<Usuario>>}
 * extrae Usuario desde dentro). Solo tipos con {@code projectType=true} generan relaciones.</p>
 *
 * @param name            nombre simple (ej: {@code List}, {@code Usuario}, {@code int})
 * @param qualifiedName   nombre completo o {@code null} para primitivos
 * @param projectType     {@code true} solo si declarado en el proyecto (crítico para generar Relation)
 * @param arguments       parámetros genéricos recursivos
 * @param arrayDimensions dimensiones de array (0 = no array, 1 = [], 2 = [][])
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
