package com.crud2gui.desktop.student;

import com.crud2gui.desktop.workflow.WorkflowContext;
import com.crud2gui.desktop.workflow.ValidationStatus;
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
 * <p>El contexto conserva rutas a la carpeta de código, a los modelos generados o
 * seleccionados y al informe de validación, junto con las selecciones manuales y el
 * estado de validación. También guarda las huellas SHA-256 de los archivos registrados y
 * una huella agregada de los archivos Java de la carpeta de código seleccionada. Al cargar
 * el contexto, compara esas referencias con el contenido actual para detectar modificaciones,
 * archivos Java añadidos o eliminados y cambios de nombre.</p>
 *
 * <p>El estado se almacena como JSON bajo {@code ~/.crud2gui/student-workflows/};
 * el nombre del archivo deriva del SHA-256 del identificador de usuario. Los archivos
 * referenciados no se copian, modifican ni eliminan al guardar o reiniciar el contexto.</p>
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
    private final WorkflowFileHashes fileHashes = new WorkflowFileHashes();
    /** Carpeta de código fuente seleccionada por el alumno. */
    private Path codeFolder;
    /** Último modelo de código generado por el flujo. */
    private Path codeModel;
    /** Modelo de código elegido para validar, generado o seleccionado manualmente. */
    private Path selectedJavaModel;
    /** Modelo de referencia elegido para validar. */
    private Path selectedInferredModel;
    /** Último informe de validación generado. */
    private Path validationReport;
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
     * <p>La respuesta no depende de que los archivos referenciados sigan existiendo.</p>
     *
     * @return {@code true} si hay estado guardado que ofrecer al iniciar el flujo
     */
    public boolean hasSavedContext() {
        return codeFolder != null || codeModel != null || selectedJavaModel != null
                || selectedInferredModel != null || validationReport != null
                || javaModelManual || inferredModelManual;
    }

    /**
     * Limpia las rutas y opciones del flujo, y persiste el contexto vacío.
     *
     * <p>No elimina la carpeta de código ni los archivos generados o seleccionados.</p>
     */
    public void reset() {
        codeFolder = null;
        codeModel = null;
        selectedJavaModel = null;
        selectedInferredModel = null;
        clearValidationReport();
        javaModelManual = false;
        inferredModelManual = false;
        persist();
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

    /**
     * Registra el modelo JSON generado desde el código fuente.
     *
     * <p>Si no hay una selección Java manual, el modelo generado pasa a ser la selección
     * activa. También invalida el informe de validación y el modelo de referencia anteriores.</p>
     *
     * @param path ruta del modelo generado, o {@code null} para quitarlo
     */
    @Override
    public void recordCodeModel(Path path) {
        codeModel = normalize(path);
        clearValidationReport();
        if (!javaModelManual) {
            selectedJavaModel = codeModel;
        }
        selectedInferredModel = null;
        inferredModelManual = false;
        persist();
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
     * @param path ruta del informe generado, o {@code null} para eliminarlo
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
        validationReport = normalize(path);
        validationStatus = validationReport == null ? ValidationStatus.NOT_VALIDATED
                : Objects.requireNonNull(status, "status");
        persist();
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

    /**
     * Obtiene la huella SHA-256 de referencia guardada para un archivo.
     *
     * @param file ruta del archivo
     * @return huella hexadecimal completa o {@code null} si no se registró una
     */
    @Override
    public String getFileHash(Path file) {
        return fileHashes.get(file);
    }

    /**
     * Indica si el contenido del archivo difiere de su huella al cargar el contexto.
     *
     * @param file ruta del archivo
     * @return {@code true} si se detectó una diferencia durante la carga
     */
    @Override
    public boolean isFileChanged(Path file) {
        return fileHashes.isChanged(file);
    }

    /**
     * Obtiene el estado persistido de validación si el informe sigue disponible.
     *
     * @return estado guardado, o {@link ValidationStatus#NOT_VALIDATED} si no hay informe utilizable
     */
    @Override
    public ValidationStatus getValidationStatus() {
        return getValidationReport() == null ? ValidationStatus.NOT_VALIDATED : validationStatus;
    }

    /** Elimina la referencia al informe y devuelve su estado a {@link ValidationStatus#NOT_VALIDATED}. */
    private void clearValidationReport() {
        validationReport = null;
        validationStatus = ValidationStatus.NOT_VALIDATED;
    }

    /**
     * Carga el estado JSON si existe, es compatible y contiene las huellas requeridas.
     *
     * <p>Después de leer las rutas y huellas, compara el contenido de los archivos disponibles
     * con sus valores de referencia. Los errores de lectura se registran para diagnóstico,
     * y la aplicación continúa con el estado que haya podido recuperar.</p>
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
            selectedJavaModel = readPath(root, "selectedJavaModel");
            selectedInferredModel = readPath(root, "selectedInferredModel");
            validationReport = readPath(root, "validationReport");
            validationStatus = readValidationStatus(root);
            javaModelManual = root.path("javaModelManual").asBoolean(false);
            inferredModelManual = root.path("inferredModelManual").asBoolean(false);
            // Lee las huellas de los archivos registrados y detecta cambios en los archivos disponibles.
            fileHashes.read(root.path("fileHashes"));
            fileHashes.detectChanges(codeFolder, codeModel, selectedJavaModel,
                    selectedInferredModel, validationReport);
        } catch (IOException | RuntimeException exception) {
            LOGGER.warn("STUDENT_CONTEXT_READ_ERROR | No se pudo cargar el contexto del alumno.", exception);
        }
    }

    /**
     * Obtiene el estado de validación guardado o lo deriva del informe si no está almacenado.
     *
     * @param root objeto JSON del contexto
     * @return estado válido guardado, estado derivado del informe o {@code UNKNOWN}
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
     * Lee el campo {@code valid} del informe y lo convierte a un estado del flujo.
     *
     * @param reportFile ruta del informe
     * @return estado derivado del informe, {@code NOT_VALIDATED} si no hay ruta o
     *         {@code UNKNOWN} si no se puede interpretar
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
     * <p>Los errores se registran; no se propagan al flujo de interfaz.</p>
     */
    private void persist() {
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
            writePath(root, "selectedJavaModel", selectedJavaModel);
            writePath(root, "selectedInferredModel", selectedInferredModel);
            writePath(root, "validationReport", validationReport);
            root.put("validationStatus", validationStatus.name());
            root.put("javaModelManual", javaModelManual);
            root.put("inferredModelManual", inferredModelManual);
            fileHashes.capture(codeFolder, codeModel, selectedJavaModel,
                    selectedInferredModel, validationReport);
            fileHashes.write(root);
            temporary = Files.createTempFile(parent, stateFile.getFileName().toString(), ".tmp");
            MAPPER.writerWithDefaultPrettyPrinter().writeValue(temporary.toFile(), root);
            try {
                Files.move(temporary, stateFile, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, stateFile, StandardCopyOption.REPLACE_EXISTING);
            }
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
     * @param path ruta que se comprobará
     * @return la misma ruta si es utilizable o {@code null} en caso contrario
     */
    private static Path usable(Path path) {
        return path != null && Files.isRegularFile(path) && Files.isReadable(path) ? path : null;
    }
}
