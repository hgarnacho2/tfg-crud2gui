package com.crud2gui.model;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Resultados derivados del análisis del proyecto que complementan la información estructural
 * extraída del código. No representan declaraciones Java adicionales: resumen decisiones y señales
 * que otras partes de la aplicación pueden usar para identificar la clase que coordina la lógica
 * del proyecto, mostrar candidatas alternativas y reconocer sus posibles puntos de entrada.
 *
 * <p>La clase gestora se determina normalmente mediante una heurística que puntúa los tipos
 * candidatos y conserva las razones de la elección. La selección también puede fijarse
 * explícitamente; en ese caso se indica que prevaleció la elección manual. Si el proyecto no
 * contiene tipos candidatos, {@code managerClass} puede ser {@code null}. Los puntos de entrada se
 * registran por separado y no implican que sean clases gestoras.</p>
 *
 * <p>Las listas se normalizan al construirse: un valor {@code null} se convierte en una lista vacía
 * inmutable y las listas recibidas se copian para evitar modificaciones externas.</p>
 *
 * <p>Se define como {@code record} porque agrupa un conjunto fijo de resultados que se transporta
 * entre módulos, sin necesidad de mantener estado mutable. Sus componentes son de solo lectura y 
 * Java genera el acceso a ellos, además de los métodos de igualdad y representación 
 * (equals será true si todos los componentes son iguales), 
 * evitando código repetitivo para este objeto de datos.</p>
 *
 * <p>Jackson utiliza el nombre de cada componente como clave JSON.
 * {@link JsonIgnoreProperties} permite ignorar propiedades desconocidas al deserializar. Esto
 * facilita leer JSON que incluya campos adicionales; no sustituye la validación estricta del
 * esquema cuando esta se requiere.</p>
 *
 * @param managerClass   candidata seleccionada como clase gestora, con puntuación, confianza y
 *                       razones; {@code null} si no se pudo determinar una candidata
 * @param alternatives   otras candidatas consideradas, ordenadas por puntuación descendente; la
 *                       candidata seleccionada no se repite en esta lista
 * @param entryPoints    identificadores de los tipos que declaran un método {@code main}; pueden
 *                       existir varios o ninguno y son independientes de la selección de gestora
 * @param manualOverride {@code true} cuando la clase gestora se fijó explícitamente y sustituyó la
 *                       selección heurística; {@code false} cuando se mantuvo la heurística
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Analysis(ManagerCandidate managerClass,
                       List<ManagerCandidate> alternatives,
                       List<String> entryPoints,
                       boolean manualOverride) {

    /**
     * Constructor canónico compacto. Recibe implícitamente los componentes declarados en el
     * encabezado del record y normaliza sus listas antes de que Java los asigne al objeto. 
     * Si se reciben null, se convierten en listas vacías inmutables.
     *
     * @param managerClass candidata seleccionada como clase gestora, o {@code null} si no se
     *                     determinó ninguna
     * @param alternatives candidatas alternativas; {@code null} se convierte en una lista vacía
     *                     y cualquier lista recibida se copia como inmutable
     * @param entryPoints  identificadores de tipos con método {@code main}; {@code null} se
     *                     convierte en una lista vacía y cualquier lista recibida se copia como inmutable
     * @param manualOverride {@code true} si la selección de la clase gestora se fijó manualmente
     */
    public Analysis {
        //list.of se utiliza para crear listas vacías inmutables cuando se recibe null
        //List.copyOf se utiliza para crear copias inmutables de las listas recibidas
        alternatives = alternatives == null ? List.of() : List.copyOf(alternatives);
        entryPoints = entryPoints == null ? List.of() : List.copyOf(entryPoints);
    }
}
