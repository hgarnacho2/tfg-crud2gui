package com.crud2gui.desktop.student;

import com.crud2gui.desktop.workflow.WorkflowContext;
import com.crud2gui.desktop.workflow.ValidationStatus;
import com.crud2gui.desktop.workflow.CrudReviewCompletion;
import com.crud2gui.desktop.workflow.WorkflowFileHashes;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

/**
 * Mantiene y persiste el estado del flujo de modelos de una cuenta de alumno.
 *
 * <p>Conserva las rutas de la carpeta Java, los modelos de código y de referencia, el informe
 * de validación y las selecciones manuales o automáticas. También guarda el estado de validación,
 * las huellas SHA-256 de los archivos registrados y las huellas que vinculan el modelo extraído
 * con sus fuentes Java. Cuando se carga el contexto, compara las referencias disponibles con
 * los archivos actuales para detectar cambios, adiciones, eliminaciones y renombrados.</p>
 *
 * <p>El estado se almacena en un archivo JSON bajo {@code ~/.crud2gui/student-workflows/}.
 * El nombre del archivo se deriva del SHA-256 del identificador de usuario, que no se guarda
 * en claro. Al cambiar una entrada que afecta a la validación, se invalida el informe asociado.
 * Las rutas son referencias: guardar o reiniciar el contexto no copia, modifica ni elimina los
 * archivos referenciados.</p>
 *
 * <p>Los errores de lectura, escritura y comprobación de procedencia se registran en el log;
 * cuando es posible, el flujo continúa con el estado disponible o marca la validación como
 * desconocida o pendiente de revisión.</p>
 */
public final class StudentWorkflowContext implements WorkflowContext {

    /** Registrador de errores de lectura, escritura y limpieza del contexto. */
    private static final Logger LOGGER = LoggerFactory.getLogger(StudentWorkflowContext.class);
    /** Serializador JSON compartido por todas las instancias de esta clase. */
    private static final ObjectMapper MAPPER = new ObjectMapper();
    /**
     * Versión del formato JSON aceptado por este contexto.
     * Los archivos de prueba anteriores también se descartan si no incluyen {@code fileHashes}.
     */
    private static final int VERSION = 1;

    /** Ruta del archivo JSON donde se conserva el estado de esta cuenta. */
    private final Path stateFile;
    /** Huellas de referencia y diferencias detectadas para los archivos del contexto. */
    private WorkflowFileHashes fileHashes = new WorkflowFileHashes();
    /** Carpeta de código fuente seleccionada por el alumno. */
    private Path codeFolder;
    /** Último modelo de código generado por el flujo. */
    private Path codeModel;
    /** Huella de los ficheros de código Java usados para generar {@link #codeModel}. */
    private String codeModelSourceHash;
    /** Huella del JSON generado al extraer esas fuentes. */
    private String codeModelContentHash;
    /** Modelo de código elegido para validar, generado o seleccionado manualmente. */
    private Path selectedJavaModel;
    /** Modelo de referencia elegido para validar. */
    private Path selectedInferredModel;
    /** Último informe de validación generado. */
    private Path validationReport;
    private Path crudReview;
    /** Estado asociado al último informe de validación. */
    private ValidationStatus validationStatus = ValidationStatus.NOT_VALIDATED;
    /** Indica si el modelo Java activo fue seleccionado manualmente. */
    private boolean javaModelManual;
    /** Indica si el modelo de referencia activo fue seleccionado manualmente. */
    private boolean inferredModelManual;

    /**
     * Crea el contexto persistente asociado a una cuenta.
     *
     * <p>El identificador no se guarda en claro: su SHA-256 se utiliza para derivar
     * el nombre del archivo de estado.</p>
     *
     * @param userId identificador estable de la cuenta autenticada
     * @throws NullPointerException si {@code userId} es {@code null}
     */
    public StudentWorkflowContext(String userId) {
        this(stateFileFor(userId));
    }

    /**
     * Crea un contexto que lee y escribe en el archivo indicado.
     *
     * <p>Este constructor, de visibilidad de paquete, permite aislar el estado en pruebas.</p>
     *
     * @param stateFile ruta del JSON de estado
     * @throws NullPointerException si {@code stateFile} es {@code null}
     */
    StudentWorkflowContext(Path stateFile) {
        this.stateFile = Objects.requireNonNull(stateFile, "stateFile").toAbsolutePath().normalize();
        load();
    }

    /**
     * Indica si hay alguna ruta o selección manual guardada en el contexto.
     *
     * <p>Solo comprueba si el estado contiene alguna ruta o selección; no comprueba que los
     * archivos referenciados sigan existiendo ni que puedan leerse.</p>
     *
     * @return {@code true} si hay estado guardado que ofrecer al iniciar el flujo
     */
    public boolean hasSavedContext() {
        return codeFolder != null || codeModel != null || selectedJavaModel != null
                || selectedInferredModel != null || validationReport != null || crudReview != null
                || javaModelManual || inferredModelManual;
    }

    /**
     * Limpia las rutas y opciones del flujo, y persiste el contexto vacío.
     *
     * <p>No elimina la carpeta de código ni los archivos generados o seleccionados.</p>
     */
    public void reset() {
        resetAndPersist();
    }

    /**
     * Limpia el contexto y devuelve si el estado vacío pudo persistirse.
     * No elimina los archivos asociados a las rutas registradas.
     */
    public boolean resetAndPersist() {
        codeFolder = null;
        codeModel = null;
        codeModelSourceHash = null;
        codeModelContentHash = null;
        selectedJavaModel = null;
        selectedInferredModel = null;
        clearValidationReport();
        javaModelManual = false;
        inferredModelManual = false;
        return persist();
    }

    /**
     * Registra la carpeta de código fuente activa.
     *
     * <p>Si la ruta cambia, invalida los modelos y el informe que dependían de la carpeta
     * anterior. Una selección Java manual se conserva, pero se invalida el modelo de
     * referencia y el estado de validación.</p>
     *
     * @param path carpeta fuente, o {@code null} para quitarla
     */
    @Override
    public void selectCodeFolder(Path path) {
        Path selected = normalize(path);
        if (!Objects.equals(codeFolder, selected)) {
            codeFolder = selected;
            codeModel = null;
            codeModelSourceHash = null;
            codeModelContentHash = null;
            if (!javaModelManual) {
                selectedJavaModel = null;
            }
            selectedInferredModel = null;
            inferredModelManual = false;
            clearValidationReport();
            persist();
        }
    }

    /**
     * Obtiene la carpeta fuente guardada si todavía existe y es legible.
     *
     * @return ruta absoluta de la carpeta disponible, o {@code null} en caso contrario
     */
    @Override
    public Path getSelectedCodeFolder() {
        return codeFolder != null && Files.isDirectory(codeFolder) && Files.isReadable(codeFolder)
                ? codeFolder : null;
    }

    /** @return carpeta registrada para mostrar su referencia, aunque no esté disponible */
    public Path getRecordedCodeFolder() {
        return codeFolder;
    }

    /** @return modelo generado registrado, sin comprobar su disponibilidad */
    public Path getRecordedCodeModel() {
        return codeModel;
    }

    /** @return informe registrado, sin comprobar su disponibilidad */
    public Path getRecordedValidationReport() {
        return validationReport;
    }

    /**
     * Registra el modelo JSON generado desde el código fuente.
     *
     * <p>Si no hay una selección Java manual, el modelo generado pasa a ser la selección
     * activa. No registra huellas de procedencia. También invalida el informe de validación
     * y el modelo de referencia anteriores. Si hay una selección manual, esta se conserva.</p>
     *
     * @param path ruta del modelo generado, o {@code null} para quitarlo
     */
    @Override
    public void recordCodeModel(Path path) {
        recordCodeModel(path, null);
    }

    /**
     * Registra el modelo generado y la huella de los ficheros de código Java que lo originaron.
     *
     * <p>Delega en la variante que recibe ambas huellas, dejando sin registrar la del modelo.
     * Al registrar el modelo se invalida el informe de validación anterior y se persiste el
     * cambio. Si no hay selección manual, el modelo generado pasa a ser el modelo Java activo.</p>
     *
     * @param path ruta del modelo generado, o {@code null} para quitarlo
     * @param sourceHash huella SHA-256 de los ficheros de código Java, o {@code null} si no está disponible
     */
    @Override
    public void recordCodeModel(Path path, String sourceHash) {
        recordCodeModel(path, sourceHash, null);
    }

    /**
     * Registra el modelo generado junto con las huellas de sus fuentes Java y de su contenido.
     *
     * <p>Si no hay una selección manual, el modelo pasa a ser la selección activa para validar.
     * También invalida el informe anterior y la selección del modelo de referencia, y persiste
     * el nuevo estado del contexto. Las huellas se guardan como referencia; este método no las
     * recalcula ni comprueba que correspondan al contenido actual.</p>
     *
     * @param path ruta del modelo generado, o {@code null} para quitarlo
     * @param sourceHash huella SHA-256 de los ficheros de código Java usados, o {@code null} si no está disponible
     * @param modelHash huella SHA-256 del JSON generado, o {@code null} si no está disponible
     */
    @Override
    public void recordCodeModel(Path path, String sourceHash, String modelHash) {
        codeModel = normalize(path);
        codeModelSourceHash = sourceHash;
        codeModelContentHash = modelHash;
        clearValidationReport();
        if (!javaModelManual) {
            selectedJavaModel = codeModel;
        }
        selectedInferredModel = null;
        inferredModelManual = false;
        persist();
    }

    /**
     * Devuelve la huella del JSON generado y guardada en el contexto del alumno.
     *
     * <p>Sobrescribe el valor predeterminado de la interfaz, que devuelve {@code null},
     * para que el flujo pueda verificar el modelo generado frente al archivo actual.</p>
     *
     * @return huella SHA-256 del JSON generado, o {@code null} si no se registró
     */
    @Override
    public String getGeneratedCodeModelHash() {
        return codeModelContentHash;
    }

    /**
     * Devuelve la huella de los ficheros de código Java guardada al generar el modelo.
     *
     * <p>Sobrescribe el valor predeterminado de la interfaz, que devuelve {@code null},
     * y permite comprobar que los ficheros de código Java actuales siguen correspondiendo al modelo.</p>
     *
     * @return huella SHA-256 de los ficheros de código Java, o {@code null} si no se registró
     */
    @Override
    public String getCodeModelSourceHash() {
        return codeModelSourceHash;
    }

    /**
     * Obtiene el modelo Java activo si apunta a un archivo regular y legible.
     *
     * @return ruta del modelo activo o {@code null} si no está disponible
     */
    @Override
    public Path getSelectedJavaModel() {
        return usable(selectedJavaModel);
    }

    /**
     * Obtiene la selección Java guardada sin comprobar su disponibilidad.
     *
     * @return ruta registrada, incluso si el archivo ya no existe o no es legible
     */
    public Path getRecordedJavaModel() {
        return selectedJavaModel;
    }

    /**
     * Obtiene el último modelo generado desde código, aunque haya una selección manual activa.
     *
     * @return modelo generado disponible o {@code null} si el archivo no es utilizable
     */
    @Override
    public Path getGeneratedCodeModel() {
        return usable(codeModel);
    }

    /**
     * Indica si el modelo Java activo está controlado por una selección manual.
     *
     * @return {@code true} si la selección manual prevalece sobre la sugerencia generada
     */
    @Override
    public boolean isJavaModelManual() {
        return javaModelManual;
    }

    /**
     * Guarda una selección manual de modelo Java.
     *
     * <p>La selección manual prevalece sobre futuros modelos generados. Si {@code path}
     * es {@code null}, se elimina la ruta seleccionada, pero se mantiene el modo manual.</p>
     *
     * @param path archivo JSON seleccionado, o {@code null} para quitar la selección
     */
    @Override
    public void selectJavaModel(Path path) {
        selectedJavaModel = normalize(path);
        javaModelManual = true;
        clearValidationReport();
        persist();
    }

    /**
     * Obtiene el modelo de referencia activo si apunta a un archivo regular y legible.
     *
     * @return ruta del modelo disponible o {@code null} si no hay uno utilizable
     */
    @Override
    public Path getSelectedInferredModel() {
        return usable(selectedInferredModel);
    }

    /**
     * Obtiene la selección de referencia guardada sin comprobar su disponibilidad.
     *
     * @return ruta registrada, incluso si el archivo ya no existe o no es legible
     */
    public Path getRecordedInferredModel() {
        return selectedInferredModel;
    }

    /**
     * Indica si el modelo de referencia activo está controlado por una selección manual.
     *
     * @return {@code true} si la selección manual prevalece sobre la sugerencia disponible
     */
    @Override
    public boolean isInferredModelManual() {
        return inferredModelManual;
    }

    /**
     * Guarda una selección manual del modelo de referencia.
     *
     * <p>La selección manual prevalece sobre futuras sugerencias. Si {@code path} es
     * {@code null}, se elimina la ruta, pero se mantiene el modo manual.</p>
     *
     * @param path archivo JSON seleccionado, o {@code null} para quitar la selección
     */
    @Override
    public void selectInferredModel(Path path) {
        selectedInferredModel = normalize(path);
        inferredModelManual = true;
        clearValidationReport();
        persist();
    }

    /**
     * Registra un informe de validación y obtiene su estado leyendo el propio informe.
     *
     * <p>Si no se puede interpretar el informe, el estado queda como {@link ValidationStatus#UNKNOWN}.
     * Pasar {@code null} quita la referencia al informe y deja el estado como
     * {@link ValidationStatus#NOT_VALIDATED}.</p>
     *
     * @param path ruta del informe generado, o {@code null} para quitar la referencia
     */
    @Override
    public void recordValidationReport(Path path) {
        Path normalized = normalize(path);
        recordValidationReport(normalized, readReportStatus(normalized));
    }

    /**
     * Registra el informe de validación y el estado calculado durante la validación.
     *
     * @param path ruta del informe generado, o {@code null} para eliminarlo
     * @param status estado asociado al informe; se ignora si {@code path} es {@code null}
     * @throws NullPointerException si {@code path} no es {@code null} y {@code status} es {@code null}
     */
    @Override
    public void recordValidationReport(Path path, ValidationStatus status) {
        Path normalized = normalize(path);
        if (!Objects.equals(validationReport, normalized) || !isRecordedReportUnchanged(normalized)) {
            crudReview = null;
        }
        validationReport = normalized;
        validationStatus = validationReport == null ? ValidationStatus.NOT_VALIDATED
                : Objects.requireNonNull(status, "status");
        if (usable(normalized) != null) {
            try {
                fileHashes.recordGenerationInput(normalized, WorkflowFileHashes.calculate(normalized));
            } catch (IOException | RuntimeException exception) {
                LOGGER.warn("STUDENT_VALIDATION_REPORT_HASH_ERROR | No se pudo registrar la huella del informe.",
                        exception);
            }
        }
        persist();
    }

    private boolean isRecordedReportUnchanged(Path report) {
        if (crudReview == null) {
            return true;
        }
        try {
            return report != null && Objects.equals(fileHashes.get(report), WorkflowFileHashes.calculate(report));
        } catch (IOException | RuntimeException exception) {
            LOGGER.warn("STUDENT_VALIDATION_REPORT_HASH_ERROR | No se pudo comprobar el informe.", exception);
            return false;
        }
    }

    /**
     * Obtiene el informe guardado si todavía es un archivo regular y legible.
     *
     * @return ruta del informe disponible o {@code null} si no existe o no es legible
     */
    @Override
    public Path getValidationReport() {
        return usable(validationReport);
    }

    @Override
    public Path getRecordedCrudReview() {
        return crudReview;
    }

    @Override
    public void recordCrudReview(Path path) throws IOException {
        Path normalized = normalize(Objects.requireNonNull(path, "path"));
        if (usable(normalized) == null) {
            throw new IOException("La revisión CRUD no es un archivo legible: " + normalized);
        }
        Path previous = crudReview;
        WorkflowFileHashes previousHashes = fileHashes.copy();
        crudReview = normalized;
        try {
            fileHashes.recordGenerationInput(normalized, WorkflowFileHashes.calculate(normalized));
            if (fileHashes.isChanged(normalized) || !persist()) {
                throw new IOException("No se pudo registrar la revisión CRUD en el contexto del alumno.");
            }
        } catch (IOException | RuntimeException exception) {
            crudReview = previous;
            fileHashes = previousHashes;
            throw exception;
        }
    }

    @Override
    public String getReviewScope() {
        return WorkflowFileHashes.calculateUtf8(stateFile.toString());
    }

    /**
     * Obtiene la huella SHA-256 de referencia guardada para un archivo o carpeta registrada.
     *
     * <p>No vuelve a calcular la huella; devuelve la capturada o cargada en el contexto.</p>
     *
     * @param file ruta del archivo o carpeta; puede ser {@code null}
     * @return huella hexadecimal completa o {@code null} si no hay una referencia guardada
     */
    @Override
    public String getFileHash(Path file) {
        return fileHashes.get(file);
    }

    /**
     * Indica si el contenido del archivo o carpeta difiere de su huella de referencia.
     *
     * <p>Consulta las diferencias detectadas al cargar o comparar el contexto; no calcula una
     * huella nueva en esta llamada.</p>
     *
     * @param file ruta del archivo o carpeta; puede ser {@code null}
     * @return {@code true} si la última comparación detectó un cambio
     */
    @Override
    public boolean isFileChanged(Path file) {
        return fileHashes.isChanged(file);
    }

    /**
     * Obtiene el estado de validación vigente si el informe sigue disponible.
     *
     * <p>Si el informe es válido, comprueba que siga vinculado a los ficheros de código Java
     * y modelos actuales. Si no puede confirmar esa procedencia, devuelve
     * {@link ValidationStatus#PROVENANCE_UNVERIFIED}.</p>
     *
     * @return estado vigente, o {@link ValidationStatus#NOT_VALIDATED} si no hay informe utilizable
     */
    @Override
    public ValidationStatus getValidationStatus() {
        if (getValidationReport() == null) {
            return ValidationStatus.NOT_VALIDATED;
        }
        if ((validationStatus == ValidationStatus.READY_FOR_CRUD || validationStatus == ValidationStatus.PENDING_REVIEW)
                && !hasCurrentValidationProvenance()) {
            return ValidationStatus.PROVENANCE_UNVERIFIED;
        }
        if ((validationStatus == ValidationStatus.READY_FOR_CRUD || validationStatus == ValidationStatus.PENDING_REVIEW)
                && CrudReviewCompletion.isComplete(this, validationReport)) {
            return ValidationStatus.CRUD_REVIEW_COMPLETE;
        }
        return validationStatus;
    }

    /**
     * Comprueba que el informe de validación sigue vinculado a los ficheros de código Java y modelos
     * actuales.
     *
     * <p>Verifica el estado de procedencia del informe, las rutas guardadas y las huellas
     * registradas al extraer y validar. Además, calcula de nuevo las huellas de la carpeta Java,
     * del modelo generado y del modelo de referencia y las compara con las incluidas en el
     * informe. Ante datos ausentes, discrepancias o errores de lectura, la procedencia no se
     * considera vigente.</p>
     *
     * @return {@code true} solo si se confirma que el informe corresponde a los archivos actuales
     */
    @Override
    public boolean hasCurrentValidationProvenance() {
        try {
            JsonNode report = MAPPER.readTree(validationReport.toFile());
            JsonNode provenance = report.path("sourceProvenance");
            if (!"VERIFIED".equals(provenance.path("status").asText())
                    || codeFolder == null || codeModel == null
                    || !samePath(provenance.path("sourceFolder").asText(null), codeFolder)
                    || !samePath(provenance.path("generatedModel").asText(null), codeModel)
                    || !samePath(provenance.path("actualModel").asText(null), codeModel)
                    || !samePath(report.path("actualModel").asText(null), codeModel)
                    || !samePath(report.path("expectedModel").asText(null), getSelectedInferredModel())
                    || !Objects.equals(getSelectedJavaModel(), codeModel)
                    || !samePath(provenance.path("expectedModel").asText(null), getSelectedInferredModel())
                    || !Objects.equals(codeModelSourceHash,
                            provenance.path("sourceHashAtExtraction").asText(null))
                    || !Objects.equals(codeModelContentHash,
                            provenance.path("modelHashAtExtraction").asText(null))) {
                return false;
            }
            return Objects.equals(provenance.path("sourceHashAtValidation").asText(null),
                            WorkflowFileHashes.calculate(codeFolder))
                    && Objects.equals(provenance.path("actualModelHashAtValidation").asText(null),
                            WorkflowFileHashes.calculate(codeModel))
                    && Objects.equals(provenance.path("expectedModelHashAtValidation").asText(null),
                            WorkflowFileHashes.calculate(getSelectedInferredModel()));
        } catch (IOException | RuntimeException exception) {
            LOGGER.warn("STUDENT_VALIDATION_PROVENANCE_ERROR | No se pudo verificar el origen del modelo.",
                    exception);
            return false;
        }
    }

    /**
     * Compara una ruta almacenada con una ruta actual tras convertir ambas a rutas absolutas
     * normalizadas.
     *
     * @param stored ruta serializada en el informe
     * @param current ruta actual del contexto
     * @return {@code true} si ambas rutas existen y son iguales después de normalizarlas
     */
    private static boolean samePath(String stored, Path current) {
        return stored != null && current != null
                && Path.of(stored).toAbsolutePath().normalize().equals(current.toAbsolutePath().normalize());
    }

    /**
     * Invalida el informe asociado al contexto y restablece su estado.
     *
     * <p>Elimina la ruta y asigna {@link ValidationStatus#NOT_VALIDATED}; no borra el archivo
     * del informe.</p>
     */
    private void clearValidationReport() {
        validationReport = null;
        crudReview = null;
        validationStatus = ValidationStatus.NOT_VALIDATED;
    }

    /**
     * Carga el estado JSON si existe, es compatible y contiene las huellas requeridas.
     *
     * <p>Después de leer las rutas y huellas, compara el contenido de los archivos disponibles
     * con sus valores de referencia. Si el archivo no existe, conserva el estado inicial; si su
     * versión no es compatible o faltan las huellas requeridas, lo ignora. Los errores de lectura
     * se registran para diagnóstico y la aplicación continúa con el estado que haya podido
     * recuperar.</p>
     */
    private void load() {
        if (!Files.isRegularFile(stateFile)) {
            return;
        }
        try {
            JsonNode root = MAPPER.readTree(stateFile.toFile());
            if (root == null || root.path("version").asInt(-1) != VERSION
                    || !root.path("fileHashes").isObject()) {
                LOGGER.warn("STUDENT_CONTEXT_VERSION | Se ignora un contexto de alumno incompatible.");
                return;
            }
            codeFolder = readPath(root, "codeFolder");
            codeModel = readPath(root, "codeModel");
            codeModelSourceHash = root.path("codeModelSourceHash").asText(null);
            codeModelContentHash = root.path("codeModelContentHash").asText(null);
            selectedJavaModel = readPath(root, "selectedJavaModel");
            selectedInferredModel = readPath(root, "selectedInferredModel");
            validationReport = readPath(root, "validationReport");
            crudReview = readPath(root, "crudReview");
            validationStatus = readValidationStatus(root);
            javaModelManual = root.path("javaModelManual").asBoolean(false);
            inferredModelManual = root.path("inferredModelManual").asBoolean(false);
            // Lee las huellas de los archivos registrados y detecta cambios en los archivos disponibles.
            fileHashes.read(root.path("fileHashes"));
            fileHashes.detectChanges(codeFolder, codeModel, selectedJavaModel,
                    selectedInferredModel, validationReport, crudReview);
        } catch (IOException | RuntimeException exception) {
            LOGGER.warn("STUDENT_CONTEXT_READ_ERROR | No se pudo cargar el contexto del alumno.", exception);
        }
    }

    /**
     * Obtiene el estado de validación guardado o lo deriva del informe si no está almacenado.
     *
     * <p>Si el valor persistido no coincide con un estado conocido, devuelve
     * {@link ValidationStatus#UNKNOWN}. Si el campo no está presente, intenta leer el informe
     * asociado.</p>
     *
     * @param root objeto JSON del contexto
     * @return estado reconocido, estado derivado del informe o {@link ValidationStatus#UNKNOWN}
     */
    private ValidationStatus readValidationStatus(JsonNode root) {
        String stored = root.path("validationStatus").asText(null);
        if (stored != null) {
            try {
                return ValidationStatus.valueOf(stored);
            } catch (IllegalArgumentException ignored) {
                return ValidationStatus.UNKNOWN;
            }
        }
        return readReportStatus(validationReport);
    }

    /**
     * Lee los campos {@code valid} y {@code readyForCrud} del informe y deriva el estado del flujo.
     *
     * <p>Devuelve {@link ValidationStatus#NOT_VALIDATED} si no hay ruta y
     * {@link ValidationStatus#UNKNOWN} si el informe no tiene el formato esperado o no se puede
     * leer.</p>
     *
     * @param reportFile ruta del informe que se leerá
     * @return estado derivado del informe, {@link ValidationStatus#NOT_VALIDATED} si no hay ruta,
     *         o {@link ValidationStatus#UNKNOWN} si no se puede interpretar
     */
    private ValidationStatus readReportStatus(Path reportFile) {
        if (reportFile == null) {
            return ValidationStatus.NOT_VALIDATED;
        }
        try {
            JsonNode report = MAPPER.readTree(reportFile.toFile());
            if (report == null || !report.isObject() || !report.has("valid")) {
                return ValidationStatus.UNKNOWN;
            }
            return ValidationStatus.fromReport(report.path("valid").asBoolean(),
                    report.path("readyForCrud").asBoolean());
        } catch (IOException | RuntimeException exception) {
            return ValidationStatus.UNKNOWN;
        }
    }

    /**
     * Serializa el estado y las huellas en un archivo temporal y lo reemplaza de forma atómica
     * cuando el sistema de archivos lo permite.
     *
     * <p>También persiste las huellas de los ficheros de código Java usadas para generar el modelo y del
     * JSON resultante. Se utilizan al cargar el contexto para comprobar que ambos siguen
     * correspondiéndose con los archivos actuales.</p>
     *
     * <p>Antes de escribir, captura las huellas que falten para las rutas registradas. El archivo
     * se escribe primero en una ubicación temporal y luego reemplaza al anterior, mediante un
     * movimiento atómico cuando el sistema de archivos lo permite. Los errores se registran y no
     * se propagan al flujo de interfaz.</p>
     */
    private boolean persist() {
        Path parent = stateFile.getParent();
        Path temporary = null;
        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }
            ObjectNode root = MAPPER.createObjectNode();
            root.put("version", VERSION);
            writePath(root, "codeFolder", codeFolder);
            writePath(root, "codeModel", codeModel);
            root.put("codeModelSourceHash", codeModelSourceHash);
            root.put("codeModelContentHash", codeModelContentHash);
            writePath(root, "selectedJavaModel", selectedJavaModel);
            writePath(root, "selectedInferredModel", selectedInferredModel);
            writePath(root, "validationReport", validationReport);
            writePath(root, "crudReview", crudReview);
            root.put("validationStatus", validationStatus.name());
            root.put("javaModelManual", javaModelManual);
            root.put("inferredModelManual", inferredModelManual);
            fileHashes.capture(codeFolder, codeModel, selectedJavaModel,
                    selectedInferredModel, validationReport, crudReview);
            fileHashes.write(root);
            temporary = Files.createTempFile(parent, stateFile.getFileName().toString(), ".tmp");
            MAPPER.writerWithDefaultPrettyPrinter().writeValue(temporary.toFile(), root);
            try {
                Files.move(temporary, stateFile, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, stateFile, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException | RuntimeException exception) {
            LOGGER.warn("STUDENT_CONTEXT_WRITE_ERROR | No se pudo guardar el contexto del alumno.", exception);
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException cleanupFailure) {
                    LOGGER.debug("STUDENT_CONTEXT_CLEANUP_ERROR | No se pudo eliminar el archivo temporal.",
                            cleanupFailure);
                }
            }
            return false;
        }
    }

    /**
     * Deriva la ruta privada del JSON a partir del SHA-256 del identificador de usuario.
     *
     * @param userId identificador estable de la cuenta
     * @return ruta bajo {@code ~/.crud2gui/student-workflows/}
     * @throws NullPointerException si {@code userId} es {@code null}
     * @throws IllegalStateException si el entorno Java no dispone de SHA-256
     */
    private static Path stateFileFor(String userId) {
        Objects.requireNonNull(userId, "userId");
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(userId.getBytes(StandardCharsets.UTF_8));
            return Path.of(System.getProperty("user.home"), ".crud2gui", "student-workflows",
                    HexFormat.of().formatHex(digest) + ".json");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 no está disponible", exception);
        }
    }

    /**
     * Lee una ruta no nula del objeto JSON y la normaliza como ruta absoluta.
     *
     * @param root objeto JSON que contiene las propiedades del contexto
     * @param field nombre del campo de ruta
     * @return ruta absoluta normalizada o {@code null} si el campo falta o es nulo
     * @throws java.nio.file.InvalidPathException si el valor almacenado no tiene un formato de ruta válido
     */
    private static Path readPath(JsonNode root, String field) {
        return root.hasNonNull(field) ? Path.of(root.get(field).asText()).toAbsolutePath().normalize() : null;
    }

    /**
     * Escribe una ruta como cadena JSON o como valor JSON nulo.
     *
     * @param root objeto JSON que recibe la propiedad
     * @param field nombre de la propiedad
     * @param path ruta que se escribirá
     */
    private static void writePath(ObjectNode root, String field, Path path) {
        if (path == null) {
            root.putNull(field);
        } else {
            root.put(field, path.toString());
        }
    }

    /**
     * Convierte una ruta en absoluta y normalizada, conservando {@code null}.
     *
     * @param path ruta original
     * @return ruta absoluta normalizada o {@code null}
     */
    private static Path normalize(Path path) {
        return path == null ? null : path.toAbsolutePath().normalize();
    }

    /**
     * Comprueba que una ruta apunte a un archivo regular, existente y legible.
     *
     * @param path ruta que se comprobará; puede ser {@code null}
     * @return la misma ruta si apunta a un archivo regular legible, o {@code null} si no está disponible
     */
    private static Path usable(Path path) {
        return path != null && Files.isRegularFile(path) && Files.isReadable(path) ? path : null;
    }
}
