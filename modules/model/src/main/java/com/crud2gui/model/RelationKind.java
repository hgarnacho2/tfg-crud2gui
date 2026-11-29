package com.crud2gui.model;

/**
 * Tipos de relación entre dos tipos del proyecto, según la semántica UML estricta.
 *
 * <p><strong>Nota importante sobre la dirección de las relaciones:</strong></p>
 * <p>Las relaciones en el modelo son <strong>ESTRICTAMENTE UNIDIRECCIONALES</strong>. Se generan
 * <strong>SOLO desde el origen hacia el destino</strong>, basándose en los atributos detectados
 * en el código. No se generan las relaciones inversas automáticamente.</p>
 * <p>Ejemplo en la vida real (perspectiva académica):</p>
 * <pre>
 * // Código Java:
 * class Departamento { List&lt;Empleado&gt; empleados; }
 * class Empleado { Departamento departamento; }
 * 
 * // Relaciones generadas por el analizador (SOLO UNA dirección por atributo):
 * - Relation(AGGREGATION, "Departamento", "Empleado", "empleados", ...)
 * - Relation(ASSOCIATION, "Empleado", "Departamento", "departamento", ...)
 * 
 * El analizador genera una relación POR CADA ATRIBUTO que referencia otro tipo.
 * Si Departamento tiene atributo 'empleados' → genera relación Departamento→Empleado.
 * Si Empleado tiene atributo 'departamento' → genera relación Empleado→Departamento.
 * 
 * El hecho de que haya relaciones en AMBAS direcciones es COINCIDENCIA del código,
 * no automático: depende de que AMBOS tipos tengan atributos hacia el otro.
 * </pre>
 *
 * <p><strong>Ejemplos muy simples de cada tipo de relación:</strong></p>
 * <pre>
 * // 1. INHERITANCE: Herencia (extends)
 * class Coche extends Vehiculo { }
 * → Relación: Coche INHERITANCE Vehiculo
 *
 * // 2. REALIZATION: Implementación de interfaz (implements)
 * class ArrayList implements List { }
 * → Relación: ArrayList REALIZATION List
 *
 * // 3. COMPOSITION: Composición (el todo crea y destruye las partes)
 * class Casa {
 *   private Habitacion[] habitaciones;  // ← Casa crea las Habitaciones
 * }                                      // ← Cuando Casa se destruye, desaparecen
 * → Relación: Casa COMPOSITION Habitacion
 *
 * // 4. AGGREGATION: Agregación (relación "contiene" pero sin ciclo de vida)
 * class Equipo {
 *   private List&lt;Jugador&gt; jugadores;  // ← Equipo CONTIENE Jugadores
 * }                                       // ← Los Jugadores pueden existir sin Equipo
 * → Relación: Equipo AGGREGATION Jugador
 *
 * // 5. ASSOCIATION: Asociación (referencia sin relación "contiene")
 * class Empleado {
 *   private Departamento departamento;  // ← Empleado REFERENCIA su Departamento
 * }                                      // ← Desde Empleado hacia Departamento: ASSOCIATION
 * class Departamento {
 *   private List&lt;Empleado&gt; empleados;  // ← Departamento CONTIENE Empleados
 * }                                       // ← Desde Departamento hacia Empleado: AGGREGATION
 * → Relación bidireccional: Empleado ASSOCIATION Departamento + Departamento AGGREGATION Empleado
 * </pre>
 *
 * <p><strong>Diferencia clave: AGGREGATION vs ASSOCIATION</strong></p>
 * <p>Ambas permiten que la parte exista sin el todo, pero con semánticas diferentes.
 * Recuerda: las relaciones son UNIDIRECCIONALES y se generan POR CADA ATRIBUTO:</p>
 * <ul>
 *   <li><strong>AGGREGATION (Contiene, pero débilmente):</strong>
 *       <ul>
 *         <li>Semántica: "El TODO CONTIENE las PARTES"</li>
 *         <li>Se genera cuando un tipo tiene un atributo que es una colección ({@code List}, {@code Set}, etc.)</li>
 *         <li>Ejemplo: Departamento tiene atributo {@code List<Empleado> empleados} 
 *             → genera Relation(AGGREGATION, "Departamento", "Empleado", "empleados", ...)</li>
 *         <li>Lógica: "Departamento y Empleados" = unidad conceptual</li>
 *         <li>Símbolo UML: ◇ (rombo vacío)</li>
 *       </ul>
 *   </li>
 *   <li><strong>ASSOCIATION (Solo referencia, sin "contención"):</strong>
 *       <ul>
 *         <li>Semántica: "El OBJETO REFERENCIA otro OBJETO"</li>
 *         <li>Se genera cuando un tipo tiene un atributo simple (no colección) a otro tipo</li>
 *         <li>Ejemplo: Empleado tiene atributo {@code Departamento departamento} 
 *             → genera Relation(ASSOCIATION, "Empleado", "Departamento", "departamento", ...)</li>
 *         <li>Lógica: Empleado solo referencia, sin gestionar nada</li>
 *         <li>Símbolo UML: ─ (línea simple)</li>
 *       </ul>
 *   </li>
 * </ul>
 *
 * <p><strong>Regla práctica para distinguirlas:</strong></p>
 * <ul>
 *   <li>¿El atributo es una COLECCIÓN ({@code List}, {@code Set}, array)? → AGGREGATION</li>
 *   <li>¿El atributo es un TIPO SIMPLE (un solo objeto)? → ASSOCIATION</li>
 *   <li>Nota: Las relaciones bidireccionales son CASUALIDAD, no automático. Se generan
 *       solo si AMBOS tipos tienen atributos hacia el otro. Si solo Departamento tiene
 *       Empleados (pero Empleado no tiene referencia a Departamento), solo habrá UNA relación.</li>
 * </ul>
 *
 * <p><strong>Comparativa de las 5 relaciones:</strong></p>
 * <pre>
 * INHERITANCE:   Coche extends Vehiculo             → ES UN (unidireccional por herencia)
 * REALIZATION:   ArrayList implements List          → IMPLEMENTA (unidireccional por interfaz)
 * COMPOSITION:   Casa has Habitaciones              → CONTIENE y CONTROLA ciclo de vida (atributo colección)
 * AGGREGATION:   Departamento has Empleados         → CONTIENE (atributo List/Set/Collection)
 * ASSOCIATION:   Empleado has Departamento          → REFERENCIA (atributo tipo simple)
 * 
 * NOTA CLAVE: Las relaciones se generan SOLO desde el tipo con atributo hacia el destino.
 * Si AMBOS tipos tienen atributos hacia el otro, habrá DOS relaciones (una por cada atributo).
 * Si solo uno tiene atributo, habrá UNA sola relación.
 * </pre>
 */
public enum RelationKind {
    /** Herencia ({@code extends} en Java): línea continua con triángulo vacío en diagrama UML. */
    INHERITANCE,
    
    /** Realización de interfaz ({@code implements} en Java): línea discontinua con triángulo vacío
     * en diagrama UML. En UML se llama "REALIZATION", aunque en Java decimos "implementa". */
    REALIZATION,
    
    /** Composición: la parte la crea el todo y no se recibe de fuera (rombo relleno en UML).
     * Ejemplo: Casa contiene Habitaciones que no pueden existir sin la Casa. Hay una dependencia 
     * fuerte entre el todo y la parte. DEpendencia existencial
    */
    COMPOSITION,
    
    /** Agregación: relación "contiene" pero sin ciclo de vida (rombo vacío en UML).
     * Ejemplo: Equipo contiene Jugadores pero los Jugadores pueden existir sin Equipo.
     * Diferencia con ASSOCIATION: hay semántica de "contención", solo que sin responsabilidad. */
    AGGREGATION,
    
    /** Asociación: referencia sin semántica de "contención" (línea simple en UML).
     * Ejemplo: Persona referencia Pasaporte, pero no es una relación "Persona contiene Pasaporte".
     * Diferencia con AGGREGATION: es solo una referencia de un objeto a otro, sin relación todo-parte. */
    ASSOCIATION
}
