/**
 * Define el metamodelo compartido de un proyecto Java: sus tipos, miembros, relaciones y resultados
 * derivados del análisis. Este paquete establece el contrato de datos que permite a los distintos
 * módulos intercambiar la misma representación del proyecto.
 *
 * <p>{@link com.crud2gui.model.ProjectModel} es la raíz del modelo y agrupa:</p>
 * <ul>
 *   <li>los datos de origen y generación ({@link com.crud2gui.model.SourceInfo});</li>
 *   <li>los tipos Java y sus miembros, representados por {@link com.crud2gui.model.TypeInfo},
 *       {@link com.crud2gui.model.FieldInfo}, {@link com.crud2gui.model.ConstructorInfo} y
 *       {@link com.crud2gui.model.MethodInfo};</li>
 *   <li>las relaciones entre tipos ({@link com.crud2gui.model.Relation}), junto con su evidencia
 *       y nivel de confianza;</li>
 *   <li>los resultados calculados, como la clase gestora candidata y los puntos de entrada
 *       ({@link com.crud2gui.model.Analysis}).</li>
 * </ul>
 *
 * <p>El modelo contiene tanto información estructural extraída del código como metadatos de origen
 * y resultados inferidos; por ello, no todos sus datos corresponden directamente a declaraciones
 * Java. Sus objetos de valor se implementan principalmente como {@code record} y {@code enum}, y
 * normalizan sus colecciones para evitar modificaciones externas.</p>
 *
 * <p>{@link com.crud2gui.model.ModelIO} lee y escribe el modelo como JSON. El contrato de ese JSON,
 * incluida su versión, está definido por {@link com.crud2gui.model.ProjectModelSchema}. El módulo
 * no depende de un parser concreto ni de la interfaz gráfica: el extractor Java y el analizador de
 * enunciados producen este metamodelo, mientras que el validador y la aplicación de escritorio lo
 * consumen.</p>
 */
package com.crud2gui.model;
