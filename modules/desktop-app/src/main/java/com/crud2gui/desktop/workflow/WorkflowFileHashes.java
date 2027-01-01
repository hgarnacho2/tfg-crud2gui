package com.crud2gui.desktop.workflow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Registra y verifica las huellas SHA-256 de los archivos asociados a un contexto de trabajo.
 *
 * <p>La clase conserva un mapa entre las rutas absolutas normalizadas y un digest SHA-256
 * completo: para archivos representa su contenido y para carpetas de código resume sus fuentes
 * Java. El digest se captura cuando una ruta se incorpora por primera vez y se puede serializar
 * dentro de la propiedad JSON {@code fileHashes}.
 * Al volver a cargar el contexto, {@link #detectChanges(Path...)} calcula de nuevo la huella
 * de los archivos disponibles y registra cuáles ya no coinciden con la referencia guardada.</p>
 *
 * <p>Los archivos se leen en bloques, sin cargarlos enteros en memoria. Para una carpeta de
 * código, se calcula una huella agregada a partir de las rutas relativas y el contenido de todos
 * sus archivos {@code .java}, incluidos los de subcarpetas. La ordenación de las rutas hace que
 * el resultado sea determinista y permite detectar modificaciones, altas, bajas y renombrados.
 * La clase no modifica los archivos originales ni sustituye automáticamente una huella de
 * referencia al detectar una diferencia. Si una ruta no está disponible, se omite la comparación;
 * su disponibilidad debe comprobarla el contexto.</p>
 *
 * <p>Las instancias están destinadas a ser utilizadas por un único contexto de trabajo y no
 * son seguras para acceso concurrente.</p>
 */
public final class WorkflowFileHashes {

    /** Huellas de referencia, indexadas por ruta absoluta normalizada. */
    private final Map<Path, String> hashes = new LinkedHashMap<>();
    /** Rutas que no coincidieron con su huella durante la última comparación. */
    private Set<Path> changedFiles = Set.of();

    /** Devuelve una copia independiente, incluida la última comparación de cambios. */
    public WorkflowFileHashes copy() {
        WorkflowFileHashes copy = new WorkflowFileHashes();
        copy.hashes.putAll(hashes);
        copy.changedFiles = Set.copyOf(changedFiles);
        return copy;
    }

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
     * Añade a la referencia las huellas de los archivos y carpetas actualmente registrados.
     *
     * <p>Las rutas se normalizan y deduplican. Para un archivo regular, calcula su SHA-256; para
     * una carpeta, calcula una huella agregada de sus archivos Java. Solo se calcula una huella
     * cuando todavía no existe una referencia para esa ruta; las rutas nulas y las rutas que no
     * sean archivos regulares ni carpetas se omiten. Las huellas existentes se conservan aunque
     * el contenido haya cambiado, para que guardar otros datos del contexto no borre la
     * referencia original. Las referencias de rutas que ya no están registradas se eliminan.</p>
     *
     * <p>El mapa solo se actualiza cuando se han procesado todas las rutas correctamente.</p>
     *
     * @param files rutas registradas; las carpetas se hashean usando sus archivos {@code .java}
     *              y las rutas nulas se omiten
     * @throws IOException si no se puede leer un archivo que necesite una huella o recorrer una carpeta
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
            if (hash == null) {
                hash = hashPath(normalized);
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
     * Comprueba si el contenido de los archivos y carpetas registrados coincide con su referencia.
     *
     * <p>Los archivos regulares se comparan con su SHA-256; las carpetas se comparan mediante
     * la huella agregada de sus archivos Java. Solo se comparan rutas con una referencia
     * guardada. Las rutas se normalizan y deduplican. Las rutas ausentes o que no sean archivos
     * regulares ni carpetas se omiten y no se marcan como modificadas; el contexto puede informar
     * por separado de que no están disponibles. El conjunto de diferencias se reemplaza al
     * finalizar correctamente la comparación.</p>
     *
     * @param files rutas registradas que se comprobarán
     * @throws IOException si no se puede leer un archivo o recorrer una carpeta con huella guardada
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
            if (expectedHash != null) {
                String actualHash = hashPath(file);
                if (actualHash != null && !expectedHash.equals(actualHash)) {
                    detectedChanges.add(file);
                }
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
     * Registra una nueva referencia de una entrada utilizada en una generacion correcta.
     * Conserva el aviso si el archivo ya difiere del contenido utilizado.
     *
     * @param file archivo de entrada
     * @param hash SHA-256 del contenido realmente utilizado
     * @throws IOException si no puede comprobarse el archivo actual
     */
    public void recordGenerationInput(Path file, String hash) throws IOException {
        if (file == null || hash == null || !hash.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException("La entrada y su huella SHA-256 deben ser validas.");
        }
        Path normalized = normalize(file);
        String currentHash = calculate(normalized);
        Set<Path> changes = new LinkedHashSet<>(changedFiles);
        if (hash.equals(currentHash)) {
            changes.remove(normalized);
        } else {
            changes.add(normalized);
        }
        hashes.put(normalized, hash);
        changedFiles = Set.copyOf(changes);
    }

    /** Calcula la huella de un texto UTF-8 tal como se cargo para una generacion. */
    public static String calculateUtf8(String text) {
        return HexFormat.of().formatHex(newSha256().digest(text.getBytes(StandardCharsets.UTF_8)));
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
     * Calcula una huella SHA-256 nueva para un archivo regular o una carpeta de código Java.
     *
     * <p>En el caso de un archivo, la huella se obtiene de su contenido. Para una carpeta,
     * se calcula a partir de las rutas relativas y el contenido de sus archivos {@code .java},
     * incluidos los de las subcarpetas.</p>
     *
     * @param path ruta del archivo o de la carpeta que se quiere calcular
     * @return huella SHA-256 expresada como 64 caracteres hexadecimales en minúsculas
     * @throws IllegalArgumentException si {@code path} es {@code null}
     * @throws IOException si la ruta no está disponible, no es un archivo regular ni una
     *                      carpeta, o no se puede leer su contenido
     */
    public static String calculate(Path path) throws IOException {
        if (path == null) {
            throw new IllegalArgumentException("La ruta que se va a calcular no puede ser nula.");
        }
        String hash = hashPath(normalize(path));
        if (hash == null) {
            throw new IOException("La ruta no es un archivo ni una carpeta disponibles: " + path);
        }
        return hash;
    }

    /**
     * Escribe las huellas actuales en la propiedad {@code fileHashes} del objeto JSON.
     *
     * <p>Cada clave es la ruta absoluta normalizada de un archivo o carpeta registrada y cada
     * valor es su digest hexadecimal completo. El método reemplaza el valor de esa propiedad si
     * ya existía.</p>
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
        MessageDigest digest = newSha256();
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
     * Calcula una huella agregada de los archivos Java de una carpeta.
     *
     * <p>Se ordenan por ruta relativa normalizada con separadores {@code /}. Para cada archivo
     * se incorpora al digest la longitud y el texto UTF-8 de su ruta, seguidos de su SHA-256.
     * De esta forma el resultado también cambia al añadir, eliminar o renombrar un archivo.</p>
     *
     * @param directory carpeta de código fuente que se recorrerá
     * @return SHA-256 agregado, en hexadecimal y en minúsculas
     * @throws IOException si no se puede recorrer la carpeta o leer uno de sus archivos Java
     */
    private static String sha256JavaSources(Path directory) throws IOException {
        MessageDigest digest = newSha256();
        digest.update("java-source-folder\0".getBytes(StandardCharsets.UTF_8));

        try (Stream<Path> paths = Files.walk(directory)) {
            for (Path file : paths
                    .filter(WorkflowFileHashes::hasJavaExtension)
                    .sorted(Comparator.comparing(path -> relativePath(directory, path)))
                    .toList()) {
                BasicFileAttributes attributes = Files.readAttributes(file, BasicFileAttributes.class);
                if (!attributes.isRegularFile()) {
                    continue;
                }
                if (!Files.isReadable(file)) {
                    throw new IOException("No se puede leer el archivo Java: " + file);
                }
                byte[] relativePath = relativePath(directory, file).getBytes(StandardCharsets.UTF_8);
                digest.update(ByteBuffer.allocate(Integer.BYTES).putInt(relativePath.length).array());
                digest.update(relativePath);
                digest.update(HexFormat.of().parseHex(sha256(file)));
            }
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    /**
     * Calcula el digest de una ruta según su tipo.
     *
     * @param path archivo regular o carpeta que se procesará
     * @return SHA-256 del archivo, huella agregada de la carpeta o {@code null} si no existe
     *         una ruta procesable
     * @throws IOException si falla la lectura del archivo o el recorrido de la carpeta
     */
    private static String hashPath(Path path) throws IOException {
        if (Files.isRegularFile(path)) {
            return sha256(path);
        }
        if (Files.isDirectory(path)) {
            return sha256JavaSources(path);
        }
        return null;
    }

    /**
     * Indica si el nombre de la ruta termina en la extensión Java, sin distinguir mayúsculas.
     */
    private static boolean hasJavaExtension(Path path) {
        Path fileName = path.getFileName();
        return fileName != null && fileName.toString().toLowerCase(Locale.ROOT).endsWith(".java");
    }

    /**
     * Obtiene una ruta relativa con separadores estables, independiente del sistema operativo.
     */
    private static String relativePath(Path directory, Path file) {
        return directory.relativize(file).toString().replace('\\', '/');
    }

    /**
     * Crea una instancia SHA-256 o informa de que el proveedor no está disponible.
     *
     * @return digest SHA-256 inicializado
     * @throws IllegalStateException si la plataforma Java no proporciona SHA-256
     */
    private static MessageDigest newSha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 no está disponible", exception);
        }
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
