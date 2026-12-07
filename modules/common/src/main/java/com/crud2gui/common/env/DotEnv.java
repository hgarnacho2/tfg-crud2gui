package com.crud2gui.common.env;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Lee ficheros {@code .env} y resuelve configuración desde variables de entorno,
 * propiedades Java y ficheros públicos y privados del proyecto.
 *
 * <p>Para {@link #getStringVar(String, String)}, la precedencia efectiva, de mayor a menor,
 * es: variable de entorno del sistema, propiedad Java, {@code .env.private},
 * {@code .env.public} y valor predeterminado. Los ficheros se cargan primero en el orden
 * público y después privado, por lo que el privado sobrescribe claves repetidas.</p>
 *
 * <p>Al combinar ficheros, se procesan en el orden recibido y los posteriores
 * sobrescriben las claves anteriores.</p>
 *
 * <p>Las propiedades Java se establecen al iniciar la JVM con opciones como
 * {@code -DCLAVE=valor}, antes de {@code -jar} o del nombre de la clase principal.
 * No son argumentos de {@code main(String[])}: si se colocan después del JAR o de la clase,
 * llegan a {@code args} y no a {@link System#getProperty(String)}. En un IDE deben configurarse
 * como argumentos de la máquina virtual.</p>
 *
 * <pre>{@code java -DCLAVE=valor -jar app.jar}</pre>
 */
public final class DotEnv {

    private DotEnv() { }

    private static final List<String> SENSITIVE_KEY_MARKERS = List.of(
            "KEY", 
            "TOKEN", 
            "SECRET", 
            "PASSWORD", 
            "CREDENTIAL", 
            "PRIVATE", 
            "LOGIN", 
            "AUTH", 
            "ACCESS", 
            "SIGNATURE", 
            "ENCRYPTION", 
            "API"
    );

    private static Boolean debugEnabledCache = null;

    /**
     * Comprueba si el modo de depuración está activado y almacena el resultado para este proceso.
     * La primera consulta busca {@code DOTENV_DEBUG} en el entorno del sistema, las propiedades
     * Java y los ficheros del proyecto, en ese orden.
     *
     * @return {@code true} si el primer valor encontrado es {@code true}, sin distinguir mayúsculas
     */
    private static boolean isDebugEnabled() {
        if (debugEnabledCache != null) {
            return debugEnabledCache;
        }

        String val = System.getenv("DOTENV_DEBUG");

        if (val == null || val.isBlank()) {
            val = System.getProperty("DOTENV_DEBUG");
        }

        if (val == null || val.isBlank()) {
            try {
                Path resolvedDir = resolveProjectDefaultsDir();
                Map<String, String> map = loadDefaultsIn(resolvedDir);
                val = map.get("DOTENV_DEBUG");
            } catch (Exception ignored) { }
        }

        debugEnabledCache = "true".equalsIgnoreCase(val);
        return debugEnabledCache;
    }

    /**
     * Escribe un mensaje de diagnóstico cuando {@code DOTENV_DEBUG} está activado.
     *
     * @param message mensaje que se registra
     */
    private static void logDebug(String message) {
        if (isDebugEnabled()) {
            System.out.println("[DotEnv] [DEBUG] " + message);
        }
    }

    /**
     * Resuelve una propiedad de texto siguiendo su precedencia de configuración.
     * Busca primero en las variables de entorno del sistema, después en propiedades Java
     * {@code -D}, luego en {@code .env.private} y {@code .env.public}, y finalmente usa el valor
     * predeterminado. Ambos valores de entorno y de Java se ignoran si son nulos o están en blanco.
     * Los ficheros se combinan leyendo primero {@code .env.public} y después
     * {@code .env.private}; por eso, si una clave aparece en ambos, prevalece la privada.
     * Los valores encontrados en las fuentes se devuelven sin espacios exteriores; el valor
     * predeterminado se devuelve tal como se proporciona. Si la clave privada repetida está en
     * blanco, se considera ausente y se usa el valor predeterminado, no el público.
     *
     * @param clave nombre de la propiedad
     * @param defaultValue valor de reserva si ninguna fuente proporciona un valor no vacío
     * @return valor configurado o {@code defaultValue}
     */
    public static String getStringVar(String clave, String defaultValue) {
        //Leemos del sistema operativo y de las propiedades Java primero
        String envVal = System.getenv(clave);
        if (envVal != null && !envVal.isBlank()) {
            logDebug("Clave '" + clave + "' encontrada en variable de entorno del S.O. Valor: '"
                    + diagnosticValue(clave, envVal) + "'");
            return envVal.trim();
        }
        //Leemos de las propiedades Java (-D)
        String propVal = System.getProperty(clave);
        if (propVal != null && !propVal.isBlank()) {
            logDebug("Clave '" + clave + "' encontrada en propiedad del sistema Java (-D). Valor: '"
                    + diagnosticValue(clave, propVal) + "'");
            return propVal.trim();
        }

        try {
            //Leemos de los ficheros del proyecto .env.public y .env.private
            Path resolvedDir = resolveProjectDefaultsDir();
            Path publicFile = resolvedDir.resolve(".env.public");
            Path privateFile = resolvedDir.resolve(".env.private");

            logDebug("Consultando ficheros de entorno en directorio base: " + resolvedDir.toAbsolutePath());
            logDebug("  -> Buscando public: " + publicFile.toAbsolutePath() + " (Existe: " + Files.exists(publicFile) + ")");
            logDebug("  -> Buscando private: " + privateFile.toAbsolutePath() + " (Existe: " + Files.exists(privateFile) + ")");

            Map<String, String> dotEnvMap = load(publicFile, privateFile);
            if (dotEnvMap.containsKey(clave)) {
                String val = dotEnvMap.get(clave);
                if (val != null && !val.isBlank()) {
                    logDebug("Clave '" + clave + "' encontrada con éxito. Valor: '"
                            + diagnosticValue(clave, val) + "'");
                    return val.trim();
                }
            } else {
                logDebug("Clave '" + clave + "' no está presente en los ficheros consultados.");
            }
        } catch (IOException e) {
            logDebug("Error leyendo los ficheros de entorno para la clave '" + clave + "': " + e.getMessage());
        }

        logDebug("Clave '" + clave + "' no encontrada en ninguna fuente. Aplicando valor por defecto: "
                + diagnosticValue(clave, defaultValue));
        return defaultValue;
    }

    /**
     * Prepara un valor para su inclusión en mensajes de diagnóstico, ocultándolo cuando el nombre
     * de la clave indica que puede contener información sensible.
     *
     * @param key nombre de la clave asociada al valor
     * @param value valor que se va a mostrar
     * @return {@code "null"} si el valor es nulo, {@code "<hidden>"} si la clave parece sensible
     *         o el valor sin espacios al principio ni al final en los demás casos
     */
    static String diagnosticValue(String key, String value) {
        if (value == null) {
            return "null";
        }
        String normalizedKey = key == null ? "" : key.toUpperCase(Locale.ROOT);
        // Si la clave contiene cualquiera de los marcadores de sensibilidad, ocultamos el valor
        boolean sensitive = SENSITIVE_KEY_MARKERS.stream().anyMatch(normalizedKey::contains);
        return sensitive ? "<hidden>" : value.trim();
    }

    /**
     * Resuelve una propiedad como booleano usando {@link #getStringVar(String, String)}.
     * Aplica la misma precedencia de fuentes. Si no encuentra un valor no vacío, devuelve el
     * predeterminado; de lo contrario, aplica {@link Boolean#parseBoolean(String)}, que solo
     * considera {@code true} (sin distinguir mayúsculas) como verdadero y convierte cualquier
     * otro valor no vacío en {@code false}.
     *
     * @param clave nombre de la propiedad
     * @param defaultValue valor usado si la clave no está configurada
     * @return valor booleano resuelto
     */
    public static boolean getBooleanVar(String clave, boolean defaultValue) {
        String val = getStringVar(clave, null);
        if (val != null) {
            return Boolean.parseBoolean(val);
        }
        return defaultValue;
    }

    /**
     * Carga y combina una secuencia de ficheros {@code .env}.
     * Los ficheros inexistentes se ignoran; si una clave se repite, prevalece el último valor.
     *
     * @param files rutas de los ficheros en orden de precedencia
     * @return mapa con las claves combinadas, vacío si {@code files} es {@code null}
     * @throws IOException si no se puede leer alguno de los ficheros existentes
     */
    public static Map<String, String> load(Path... files) throws IOException {
        Map<String, String> mergedValues = new LinkedHashMap<>();
        if (files == null) {
            return mergedValues;
        }
        for (Path file : files) {
            mergedValues.putAll(loadSingle(file));
        }
        return mergedValues;
    }

    /**
     * Carga {@code .env.public} y después {@code .env.private} desde un directorio.
     * El fichero privado es opcional y sus claves sobrescriben las públicas.
     *
     * @param baseDir directorio que contiene los ficheros
     * @return mapa con los valores combinados
     * @throws IOException si un fichero existente no se puede leer
     */
    public static Map<String, String> loadDefaultsIn(Path baseDir) throws IOException {
        Path publicFile = baseDir.resolve(".env.public");
        Path privateFile = baseDir.resolve(".env.private");
        return load(publicFile, privateFile);
    }

    /**
     * Busca la configuración en los recursos empaquetados o ascendiendo desde {@code user.dir}.
     * Se detiene al encontrar {@code .env.public} o la raíz de un proyecto Maven multimódulo;
     * si no encuentra ninguna, usa el directorio actual.
     *
     * @return directorio donde buscar los ficheros de configuración
     */
    private static Path resolveProjectDefaultsDir() {
        try {
            var resourceUrl = DotEnv.class.getClassLoader().getResource(".env.public");
            if (resourceUrl != null) {
                Path resourcePath = Path.of(resourceUrl.toURI());
                if (Files.isRegularFile(resourcePath)) {
                    return resourcePath.getParent();
                }
            }
        } catch (Exception ignored) { }
        
        Path current = Path.of(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();
        while (current != null) {
            Path publicFile = current.resolve(".env.public");
            Path rootPom = current.resolve("pom.xml");
            
            if (Files.exists(publicFile) || (Files.exists(rootPom) && Files.exists(current.resolve("modules")))) {
                if (Files.exists(publicFile)) {
                    return current;
                }
                return current;
            }
            current = current.getParent();
        }
        
        return Path.of(".").toAbsolutePath().normalize();
    }

    /**
     * Detecta el directorio del proyecto y carga sus ficheros de configuración predeterminados.
     *
     * @return mapa combinado de {@code .env.public} y {@code .env.private}
     * @throws IOException si un fichero existente no se puede leer
     */
    public static Map<String, String> loadProjectDefaults() throws IOException {
        Path resolvedDir = resolveProjectDefaultsDir();
        return loadDefaultsIn(resolvedDir);
    }

    /**
     * Interpreta un fichero {@code .env}: ignora líneas vacías y comentarios, admite el prefijo
     * {@code export}, elimina BOM y comillas envolventes, y separa cada clave en el primer {@code =}.
     *
     * @param file ruta del fichero; si no es un fichero regular, se devuelve un mapa vacío
     * @return valores encontrados en el fichero
     * @throws IOException si no se puede leer un fichero regular
     */
    private static Map<String, String> loadSingle(Path file) throws IOException {
        if (!Files.isRegularFile(file)) {
            return Map.of();
        }
        Map<String, String> values = new LinkedHashMap<>();
        for (String raw : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            String line = raw.replace("\uFEFF", "").strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (line.startsWith("export ")) {
                line = line.substring("export ".length()).stripLeading();
            }
            int equals = line.indexOf('=');
            if (equals <= 0) {
                continue;
            }
            String key = line.substring(0, equals).strip();
            String value = line.substring(equals + 1).strip();
            if (value.length() >= 2
                    && ((value.startsWith("\"") && value.endsWith("\""))
                    || (value.startsWith("'") && value.endsWith("'")))) {
                value = value.substring(1, value.length() - 1);
            }
            values.put(key, value);
        }
        return values;
    }
}