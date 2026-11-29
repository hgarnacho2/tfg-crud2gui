package com.crud2gui.model;

import java.util.List;
import java.util.Map;

/**
 * Representación estructurada de la documentación Javadoc asociada a un elemento del modelo.
 *
 * <p>Un comentario Javadoc es el comentario de documentación de Java que comienza con
 * {@code /**}. Este tipo separa su texto descriptivo de las etiquetas de bloque, como
 * {@code @param}, {@code @return}, {@code @author} o {@code @throws}. Las etiquetas se agrupan
 * por nombre y se conservan todas sus apariciones, para que la documentación pueda transportarse
 * junto con el elemento sin mezclarla con su estructura o comportamiento.</p>
 *
 * <p>Se define como {@code record} porque contiene un conjunto fijo de datos y no necesita
 * identidad ni ciclo de vida propios. Java genera sus accesores y métodos de igualdad y
 * representación.</p>
 *
 * @param description texto descriptivo anterior a las etiquetas de bloque, sin incluirlas; puede
 *                    ser {@code null} si no está disponible
 * @param tags        mapa de nombre de etiqueta (sin {@code @}) a sus valores; puede contener varias
 *                    apariciones de una misma etiqueta. En {@code param}, cada valor incluye el
 *                    nombre del parámetro y su descripción
 */
public record JavadocInfo(String description, Map<String, List<String>> tags) {

    /**
     * Constructor canónico compacto. Si el mapa de etiquetas es {@code null}, lo reemplaza por un
     * mapa vacío inmutable; en otro caso, crea una copia inmutable del mapa.
     *
     * @param description texto descriptivo del comentario
     * @param tags etiquetas de bloque y sus valores
     */
    public JavadocInfo {
        tags = tags == null ? Map.of() : Map.copyOf(tags);
    }
}
