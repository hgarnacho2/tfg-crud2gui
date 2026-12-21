package com.crud2gui.model;

/**
 * Evidencia estructurada de una llamada directa a una operación de colección dentro de un método.
 *
 * <p>No conserva el cuerpo ni las expresiones fuente. Registra únicamente el atributo receptor,
 * el nombre invocado y el número de argumentos.</p>
 *
 * @param field atributo que recibe la llamada
 * @param method nombre del método invocado sobre el atributo
 * @param argumentCount número de argumentos de la llamada
 */
public record CollectionOperationCall(String field, String method, int argumentCount) {
    public CollectionOperationCall {
        if (field == null || method == null || field.isBlank() || method.isBlank() || argumentCount < 0) {
            throw new IllegalArgumentException("La evidencia de operación de colección no es válida.");
        }
    }
}
