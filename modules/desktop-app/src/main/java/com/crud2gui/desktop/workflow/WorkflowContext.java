package com.crud2gui.desktop.workflow;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Estado que comparten los flujos de extracción de código y validación de modelos.
 *
 * <p>Las implementaciones conservan las rutas seleccionadas y las huellas SHA-256 de los
 * archivos registrados. La carpeta de código se representa mediante una huella agregada de
 * sus archivos Java. También determinan qué modelos dependientes deben invalidarse cuando
 * cambia una entrada. Las rutas que devuelven los métodos de consulta solo se consideran
 * disponibles mientras apunten a archivos regulares y legibles o, en el caso de la carpeta de
 * código, a un directorio accesible.</p>
 */
public interface WorkflowContext {

    /**
     * Registra la carpeta de código fuente activa.
     *
     * <p>Al cambiar la carpeta, la implementación puede invalidar modelos generados
     * o selecciones que dependan de la carpeta anterior.</p>
     *
     * @param path carpeta fuente, o {@code null} para quitarla
     */
    void selectCodeFolder(Path path);

    /**
     * Obtiene la carpeta de código fuente seleccionada y guardada.
     *
     * @return ruta de la carpeta guardada, o {@code null} si no hay ninguna disponible
     */
    Path getSelectedCodeFolder();

    /**
     * Registra el modelo JSON obtenido al analizar código fuente.
     * Si no hay una selección Java manual, queda disponible para la validación.
     *
     * @param path ruta del modelo generado, o {@code null} para quitar el modelo generado
     */
    void recordCodeModel(Path path);

    /**
     * Registra el modelo junto con la huella de los ficheros de código Java usadas para generarlo.
     *
     * @param path modelo JSON generado
     * @param sourceHash huella SHA-256 de los ficheros de código Java en el momento de la extracción
     */
    default void recordCodeModel(Path path, String sourceHash) {
        recordCodeModel(path);
    }

    /**
     * Registra el modelo junto con las huellas de los ficheros de código Java y del JSON generado.
     *
     * @param path modelo JSON generado
     * @param sourceHash huella SHA-256 de los ficheros de código Java al extraer
     * @param modelHash huella SHA-256 del JSON recién generado
     */
    default void recordCodeModel(Path path, String sourceHash, String modelHash) {
        recordCodeModel(path, sourceHash);
    }

    /** @return huella de los ficheros de  usada al generar el modelo, si se registró */
    default String getCodeModelSourceHash() {
        return null;
    }

    /** @return huella del JSON generado al extraer los ficheros de código Java, si se registró */
    default String getGeneratedCodeModelHash() {
        return null;
    }

    /**
     * Obtiene el último modelo JSON generado desde la carpeta de código.
     *
     * @return modelo generado disponible o, por defecto, el modelo Java seleccionado
     */
    default Path getGeneratedCodeModel() {
        return getSelectedJavaModel();
    }

    /**
     * Obtiene el modelo Java seleccionado para la validación o su sugerencia disponible.
     *
     * @return ruta absoluta de un archivo regular y legible, o {@code null} si no hay uno
     */
    Path getSelectedJavaModel();

    /**
     * Indica si el modelo Java se controla mediante una selección manual.
     *
     * @return {@code true} si la selección manual prevalece sobre la sugerencia generada
     */
    boolean isJavaModelManual();

    /**
     * Guarda la selección manual del modelo Java para la validación.
     *
     * <p>Usar {@code null} elimina la ruta seleccionada, pero mantiene el estado manual
     * para que una sugerencia automática no la sustituya.</p>
     *
     * @param path archivo JSON seleccionado, o {@code null} para quitar la selección
     */
    void selectJavaModel(Path path);

    /**
     * Obtiene el modelo del enunciado seleccionado para la validación o su sugerencia disponible.
     *
     * @return ruta absoluta de un archivo regular y legible, o {@code null} si no hay uno
     */
    Path getSelectedInferredModel();

    /**
     * Indica si el modelo del enunciado se controla mediante una selección manual.
     *
     * @return {@code true} si la selección manual prevalece sobre la sugerencia disponible
     */
    boolean isInferredModelManual();

    /**
     * Guarda la selección manual del modelo del enunciado para la validación.
     *
     * <p>Usar {@code null} elimina la ruta seleccionada, pero mantiene el estado manual
     * para que una sugerencia automática no la sustituya.</p>
     *
     * @param path archivo JSON seleccionado, o {@code null} para quitar la selección
     */
    void selectInferredModel(Path path);

    /** Registra el JSON generado por la última validación, o {@code null} para invalidarlo. */
    void recordValidationReport(Path path);

    /** Registra el JSON y el estado de validación que le corresponde. */
    default void recordValidationReport(Path path, ValidationStatus status) {
        recordValidationReport(path);
    }

    /** @return informe de validación disponible o {@code null} si todavía no se ha generado */
    Path getValidationReport();

    /**
     * Obtiene la huella SHA-256 capturada al registrar un archivo o la carpeta de código.
     *
     * <p>Para la carpeta de código, la huella resume las rutas relativas y el contenido de sus
     * archivos Java.</p>
     *
     * @param file ruta del archivo o de la carpeta de código
     * @return huella hexadecimal completa o {@code null} si no se ha capturado
     */
    default String getFileHash(Path file) {
        return null;
    }

    /**
     * Indica si el contenido de un archivo o de la carpeta de código difiere de la huella
     * persistida al cargar el contexto.
     *
     * @param file ruta del archivo o de la carpeta de código
     * @return {@code true} si se detectó una diferencia
     */
    default boolean isFileChanged(Path file) {
        return false;
    }

    /** @return estado persistido del último informe disponible */
    default ValidationStatus getValidationStatus() {
        return getValidationReport() == null ? ValidationStatus.NOT_VALIDATED : ValidationStatus.UNKNOWN;
    }

    /** Comprueba que fuentes y modelos corresponden al informe de validación vigente. */
    default boolean hasCurrentValidationProvenance() {
        return false;
    }

    /** Identificador estable y no identificativo del contexto para aislar sus revisiones CRUD. */
    String getReviewScope();

    /** Ruta histórica de la revisión CRUD, incluso cuando el archivo ya no esté disponible. */
    Path getRecordedCrudReview();

    /** Registra y persiste una revisión CRUD guardada y su huella. */
    void recordCrudReview(Path path) throws IOException;
}