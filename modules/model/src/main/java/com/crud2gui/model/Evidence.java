package com.crud2gui.model;

/**
 * Señales detectadas en el código fuente que respaldan la clasificación de una {@link Relation} 
 * según su tipo.
 *
 * <p>Se guardan junto a la relación para conservar qué indicios encontró el análisis estático y
 * permitir aplicar distintos criterios de interpretación, por ejemplo, uno UML estricto o uno
 * adaptado al curso, sin volver a analizar el código. Estas señales no son por sí solas la
 * relación ni una prueba absoluta de su semántica. Un valor {@code false} significa que el
 * analizador no detectó ese indicio; no demuestra que la situación no pueda darse en ejecución.
 * Algunos tipos de relación no se deducen de atributos y pueden llevar todas las señales a
 * {@code false}.</p>
 *
 * <p>Se define como {@code record} porque agrupa un conjunto fijo de indicadores booleanos y no
 * tiene identidad ni ciclo de vida propios. Java genera sus accesores y métodos de igualdad y
 * representación.</p>
 *
 * @param createdWithNew        se detectó una creación con {@code new} de un objeto del tipo
 *                              relacionado asociado al atributo
 * @param assignedFromParameter se detectó que un objeto del tipo relacionado llega desde un
 *                              parámetro y se asigna al atributo o se utiliza sobre él
 * @param initializedInline     el atributo tiene una expresión de inicialización en su propia
 *                              declaración; no implica necesariamente que use {@code new}
 * @param exposedBySetter       se detectó un método público cuyo nombre empieza por {@code set}
 *                              que expone el atributo asignándole un parámetro compatible
 */
public record Evidence(boolean createdWithNew, boolean assignedFromParameter,
                       boolean initializedInline, boolean exposedBySetter) { }
