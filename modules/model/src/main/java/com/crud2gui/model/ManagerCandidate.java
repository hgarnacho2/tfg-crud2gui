package com.crud2gui.model;

import java.util.List;

/**
 * Resultado de evaluar un tipo del proyecto como posible clase gestora.
 *
 * <p>El análisis estático guarda esta información para la candidata seleccionada y para
 * otras alternativas en {@link Analysis}. La puntuación ordena las candidatas según los criterios
 * heurísticos configurados; la confianza expresa por separado qué tan clara es la elección frente
 * a otras candidatas. Ninguna de las dos constituye una probabilidad ni garantiza que el tipo sea
 * realmente la clase gestora. Las razones permiten explicar las señales consideradas.</p>
 *
 * <p>Se define como {@code record} porque reúne un conjunto fijo de datos descriptivos, sin
 * identidad ni ciclo de vida propios. Java genera sus accesores y métodos de igualdad y
 * representación.</p>
 *
 * @param id         identificador del {@link TypeInfo} evaluado
 * @param score      puntuación heurística total; una puntuación mayor suele situar la candidata
 *                   más arriba en el orden de selección, pero no es una probabilidad
 * @param confidence nivel cualitativo de confianza asignado por el análisis; es distinto de la
 *                   puntuación y puede depender de la separación respecto a otras candidatas
 * @param reasons    explicaciones legibles de las señales que respaldan la puntuación o de una
 *                   selección manual
 */
public record ManagerCandidate(String id, double score, Confidence confidence, List<String> reasons) {

    /**
     * Constructor canónico compacto. Sustituye una lista de razones {@code null} por una lista
     * vacía inmutable y copia cualquier lista recibida para evitar modificaciones externas.
     *
     * @param id identificador del tipo candidato
     * @param score puntuación heurística
     * @param confidence nivel cualitativo de confianza
     * @param reasons razones asociadas a la evaluación; {@code null} se normaliza a una lista vacía
     */
    public ManagerCandidate {
        reasons = reasons == null ? List.of() : List.copyOf(reasons);
    }
}
