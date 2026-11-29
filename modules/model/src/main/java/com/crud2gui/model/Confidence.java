package com.crud2gui.model;

/**
 * Nivel de confianza asignado a una inferencia del análisis estático.
 *
 * <p>Se utiliza, por ejemplo, para indicar cuánto respaldo tienen un tipo de
 * {@link Relation relación entre tipos} o una candidata a clase gestora
 * ({@link ManagerCandidate}). No es una probabilidad ni una puntuación numérica: resume la
 * solidez de la evidencia disponible y la fiabilidad de la inferencia.
 *
 * <p>Se define como enumeración porque el modelo admite un conjunto cerrado de niveles
 * ({@code HIGH}, {@code MEDIUM} y {@code LOW}). Esto evita representar la confianza con cadenas
 * o valores arbitrarios y garantiza que los resultados del análisis y el contrato JSON usen uno
 * de los niveles reconocidos.</p>
 */
public enum Confidence {
    /** La evidencia respalda claramente el resultado; no implica que sea infalible. */
    HIGH,
    /** Hay indicios favorables, pero la evidencia presenta cierta ambigüedad o es menos concluyente. */
    MEDIUM,
    /** La evidencia es débil o insuficiente; conviene revisar el resultado manualmente. */
    LOW
}
