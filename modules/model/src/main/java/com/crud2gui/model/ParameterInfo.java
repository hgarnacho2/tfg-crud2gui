package com.crud2gui.model;

/**
 * Parámetro formal de un método o constructor en el metamodelo.
 *
 * <p>Registra la información de un parámetro individual, capturada
 * durante el análisis estático del código fuente con JavaParser. Se utiliza para representar
 * tanto parámetros ordinarios como parámetros de aridad variable (varargs). 
 * Los varargs son siempre los últimos en la lista de parámetros y se indican con tres puntos ({@code ...}).</p>
 *
 * <p><strong>Estructura del parámetro:</strong></p>
 * <ul>
 *   <li><strong>name:</strong> Identificador del parámetro en el código fuente
 *       (por ejemplo, {@code "cantidad"}, {@code "elementos"}). En varargs, es el nombre
 *       antes de los puntos suspensivos.</li>
 *   <li><strong>type:</strong> Tipo del parámetro, representado como {@link TypeRef}.
 *       En el caso de varargs, {@code type} es el tipo de cada elemento individual
 *       (no un array). Por ejemplo, en {@code void mostrar(String... mensajes)},
 *       {@code type} sería {@code String}, no {@code String[]}</li>
 *   <li><strong>varargs:</strong> Booleano que indica si el parámetro es de aridad variable.
 *       {@code true} para varargs, {@code false} para parámetros ordinarios.</li>
 * </ul>
 *
 * <p><strong>Ejemplos de representación:</strong></p>
 * <pre>
 * // Parámetro ordinario
 * void guardar(Producto p);
 * → ParameterInfo(name="p", type=TypeRef("Producto", ...), varargs=false)
 *
 * // Parámetros ordinarios con tipos genéricos
 * void procesar(List&lt;Usuario&gt; usuarios, Map&lt;String, Producto&gt; datos);
 * → ParameterInfo(name="usuarios", type=TypeRef("List", args=[Usuario]), varargs=false)
 * → ParameterInfo(name="datos", type=TypeRef("Map", args=[String, Producto]), varargs=false)
 *
 * // Varargs: múltiples argumentos del mismo tipo
 * void mostrar(String... mensajes);
 * → ParameterInfo(name="mensajes", type=TypeRef("String", ...), varargs=true)
 *
 * // Mezcla: parámetros ordinarios y varargs (varargs siempre al final)
 * void registrar(Usuario usuario, Producto... items);
 * → ParameterInfo(name="usuario", type=TypeRef("Usuario", ...), varargs=false)
 * → ParameterInfo(name="items", type=TypeRef("Producto", ...), varargs=true)
 * </pre>
 *
 * <p><strong>Uso en el metamodelo:</strong></p>
 * <ul>
 *   <li>Almacenado en {@link MethodInfo#parameters()} para métodos y constructores.</li>
 *   <li>Utilizado por {@code com.crud2gui.modelvalidator.ModelValidator} para comparar
 *       firmas de métodos entre modelos esperado y actual.</li>
 *   <li>Contribuye a la generación de código CRUD: parámetros ordinarios se mapean
 *       directamente, mientras que varargs facilitan operaciones sobre colecciones.</li>
 *   <li>Visualizado en {@code com.crud2gui.desktop.ui.ClassDiagramView} como parte
 *       de la firma de métodos en el diagrama UML.</li>
 * </ul>
 *
 * <p><strong>Notas de extracción:</strong></p>
 * <ul>
 *   <li>El order de parámetros en esta lista coincide con el order en la declaración del método.</li>
 *   <li>En métodos sobrecargados, cada sobrecarga tiene su propia lista de {@code ParameterInfo}.</li>
 *   <li>Parámetros sintéticos (como el implícito {@code this} en métodos internos) se excluyen.</li>
 *   <li>Los tipos genéricos y argumentos se preservan completos en {@code type}.</li>
 * </ul>
 *
 * @param name    nombre formal del parámetro en la firma del método o constructor
 * @param type    tipo del parámetro; para varargs, es el tipo de cada elemento individual
 *                (no un array). Puede incluir argumentos genéricos anidados.
 * @param varargs {@code true} si es un parámetro de aridad variable ({@code Tipo...}),
 *                {@code false} para parámetros ordinarios. Los varargs siempre deben
 *                aparecer al final de la lista de parámetros (restricción Java).
 *
 * @see TypeRef para más detalles sobre la representación de tipos
 * @see MethodInfo para métodos que portan estos parámetros
 * @see {@code com.crud2gui.javamodelextractor.FileTypeExtractor} para la extracción de parámetros
 */
public record ParameterInfo(String name, TypeRef type, boolean varargs) { }
