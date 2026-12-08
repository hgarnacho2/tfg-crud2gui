package com.crud2gui.desktop.workflow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Registra y verifica las huellas SHA-256 de los archivos asociados a un contexto de trabajo.
 *
 * <p>La clase conserva un mapa entre las rutas absolutas normalizadas y el digest SHA-256
 * completo del contenido de cada archivo. El digest se captura cuando una ruta se incorpora
 * por primera vez y se puede serializar dentro de la propiedad JSON {@code fileHashes}.
 * Al volver a cargar el contexto, {@link #detectChanges(Path...)} calcula de nuevo la huella
 * de los archivos disponibles y registra cuáles ya no coinciden con la referencia guardada.</p>
 *
 * <p>Las huellas se calculan leyendo los archivos en bloques, sin cargarlos enteros en memoria.
 * La clase no modifica los archivos originales, no calcula hashes de carpetas y no sustituye
 * automáticamente una huella de referencia cuando detecta una diferencia. Si un archivo no
 * está disponible, se omite la comparación; su disponibilidad debe comprobarla el contexto.</p>
 *
 * <p>Las instancias están destinadas a ser utilizadas por un único contexto de trabajo y no
 * son seguras para acceso concurrente.</p>
 */
public final class WorkflowFileHashes {

    /** Huellas de referencia, indexadas por ruta absoluta normalizada. */
    private final Map<Path, String> hashes = new LinkedHashMap<>();
    /** Rutas que no coincidieron con su huella durante la última comparación. */
    private Set<Path> changedFiles = Set.of();

    /**
     * Carga las huellas de referencia desde un nodo JSON.
     *
     * <p>La operación reemplaza el estado actual. Si el nodo no es un objeto, el estado queda
     * vacío. Se aceptan únicamente entradas con valor hexadecimal en minúsculas de 64
     * caracteres; los valores que no cumplen ese formato se descartan.</p>
     *
     * @param storedHashes objeto JSON que relaciona rutas con sus huellas; puede ser
     *                     {@code null} o no ser un objeto
     * @throws java.nio.file.InvalidPathException si una clave no puede convertirse en ruta
     */
    public void read(JsonNode storedHashes) {
        hashes.clear();
        changedFiles = Set.of();
        if (storedHashes == null || !storedHashes.isObject()) {
            return;
        }
        storedHashes.fields().forEachRemaining(entry -> {
            String hash = entry.getValue().asText(null);
            if (hash != null && hash.matches("[0-9a-f]{64}")) {
                hashes.put(normalize(Path.of(entry.getKey())), hash);
            }
        });
    }

    /**
     * Añade a la referencia las huellas de los archivos actualmente registrados.
     *
     * <p>Las rutas se normalizan y deduplican. Solo se calcula una huella cuando la ruta apunta
     * a un archivo regular que aún no tiene una referencia; las carpetas y las rutas nulas se
     * omiten. Las huellas ya existentes se conservan aunque el contenido haya cambiado, para
     * que guardar otros datos del contexto no borre la evidencia de esa diferencia. Las
     * referencias de rutas que ya no están registradas se eliminan.</p>
     *
     * <p>El mapa solo se actualiza cuando se han procesado todas las rutas correctamente.</p>
     *
     * @param files rutas de archivo registradas; las carpetas y rutas nulas se omiten
     * @throws IOException si no se puede leer un archivo regular que necesite una huella
     */
    public void capture(Path... files) throws IOException {
        Set<Path> registeredFiles = new LinkedHashSet<>();
        for (Path file : files) {
            if (file != null) {
                registeredFiles.add(normalize(file));
            }
        }

        Map<Path, String> updated = new LinkedHashMap<>();
        for (Path normalized : registeredFiles) {
            String hash = hashes.get(normalized);
            if (hash == null && Files.isRegularFile(normalized)) {
                hash = sha256(normalized);
            }
            if (hash != null) {
                updated.put(normalized, hash);
            }
        }
        Set<Path> retainedChanges = new LinkedHashSet<>(changedFiles);
        retainedChanges.retainAll(updated.keySet());
        hashes.clear();
        hashes.putAll(updated);
        changedFiles = Set.copyOf(retainedChanges);
    }

    /**
     * Comprueba si el contenido de los archivos registrados coincide con su referencia.
     *
     * <p>Solo se comparan archivos regulares para los que ya exista una huella guardada.
     * Las rutas se normalizan y deduplican. Los archivos ausentes o que no sean regulares
     * se omiten y no se marcan como modificados; el contexto puede informar por separado
     * de que no están disponibles. El conjunto de diferencias se reemplaza al finalizar
     * correctamente la comparación.</p>
     *
     * @param files rutas registradas que se comprobarán
     * @throws IOException si no se puede leer un archivo regular que tenga una huella guardada
     */
    public void detectChanges(Path... files) throws IOException {
        Set<Path> registeredFiles = new LinkedHashSet<>();
        for (Path file : files) {
            if (file != null) {
                registeredFiles.add(normalize(file));
            }
        }

        Set<Path> detectedChanges = new LinkedHashSet<>();
        for (Path file : registeredFiles) {
            String expectedHash = hashes.get(file);
            if (expectedHash != null && Files.isRegularFile(file)
                    && !expectedHash.equals(sha256(file))) {
                detectedChanges.add(file);
            }
        }
        changedFiles = Set.copyOf(detectedChanges);
    }

    /**
     * Obtiene la huella SHA-256 de referencia guardada para una ruta.
     *
     * <p>No vuelve a leer el archivo ni calcula un digest nuevo.</p>
     *
     * @param file ruta que se consultará; puede ser {@code null}
     * @return digest hexadecimal de 64 caracteres o {@code null} si no hay una referencia
     */
    public String get(Path file) {
        return file == null ? null : hashes.get(normalize(file));
    }

    /**
     * Indica si la última comparación detectó que una ruta difiere de su huella guardada.
     *
     * <p>El resultado no se calcula en esta consulta: depende de una llamada previa y
     * satisfactoria a {@link #detectChanges(Path...)}. Una ruta nula, no registrada o sin
     * comparación previa devuelve {@code false}.</p>
     *
     * @param file ruta que se consultará; puede ser {@code null}
     * @return {@code true} si el contenido no coincide con la referencia
     */
    public boolean isChanged(Path file) {
        return file != null && changedFiles.contains(normalize(file));
    }

    /**
     * Escribe las huellas actuales en la propiedad {@code fileHashes} del objeto JSON.
     *
     * <p>Cada clave es la ruta absoluta normalizada del archivo y cada valor es su digest
     * hexadecimal completo. El método reemplaza el valor de esa propiedad si ya existía.</p>
     *
     * @param root objeto JSON que recibirá las huellas
     * @throws NullPointerException si {@code root} es {@code null}
     */
    public void write(ObjectNode root) {
        ObjectNode storedHashes = root.objectNode();
        hashes.forEach((path, hash) -> storedHashes.put(path.toString(), hash));
        root.set("fileHashes", storedHashes);
    }

    /**
     * Calcula el SHA-256 del contenido de un archivo mediante lectura en bloques.
     *
     * @param file archivo regular que se leerá
     * @return digest completo como 64 caracteres hexadecimales en minúsculas
     * @throws IOException si el archivo no se puede abrir o leer
     * @throws IllegalStateException si la plataforma Java no proporciona SHA-256
     */
    private static String sha256(Path file) throws IOException {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 no está disponible", exception);
        }

        try (InputStream input = Files.newInputStream(file)) {
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = input.read(buffer)) != -1) {
                digest.update(buffer, 0, bytesRead);
            }
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    /**
     * Convierte una ruta en absoluta y elimina sus componentes redundantes.
     *
     * @param path ruta que se normalizará
     * @return ruta absoluta normalizada; no resuelve enlaces simbólicos
     */
    private static Path normalize(Path path) {
        return path.toAbsolutePath().normalize();
    }
}
