package com.crud2gui.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Lee y escribe instancias de {@link ProjectModel} en formato JSON.
 *
 * <p>El JSON se genera con sangria e incluye las propiedades cuyo valor es {@code null}; al
 * escribirlo en un fichero, se usa UTF-8. Antes de devolverlo o escribirlo, comprueba su estructura
 * con {@link ProjectModelSchema#validate(String)}. Al deserializar, ignora las propiedades
 * desconocidas y comprueba que la version mayor del esquema sea compatible; no valida el documento
 * de entrada contra el esquema completo.</p>
 *
 * <p>Los modulos que se ejecutan dentro de la misma aplicacion pueden compartir directamente el
 * objeto {@link ProjectModel}. La conversion a JSON resulta util cuando la informacion debe persistirse 
 * o transmitirse en forma de texto, como al guardar un fichero o recibir la respuesta de un LLM.
 * Si vemos los modulos como cajas negras, el JSON actua como el medio de comunicacion estandarizado 
 * entre ellos, posibilitando el uso de ficheros como entrada o salida del módulo.
 * El modulo productor entrega una representacion independiente de los objetos Java y el consumidor
 * la reconstruye como un {@code ProjectModel} tipado. El esquema define el contrato de esa
 * representacion: la serializacion valida el JSON generado, mientras que quien recibe JSON debe
 * invocar {@link ProjectModelSchema#validate(String)} antes de deserializarlo si necesita comprobar
 * el contrato completo.</p>
 */
public final class ModelIO {

    /**
     * Instancia reutilizable de {@link ObjectMapper} de Jackson que maneja la conversion entre
     * {@link ProjectModel} y JSON.
     *
     * <p>Las configuraciones aplicadas son:</p>
     * <ul>
     *   <li>{@link SerializationFeature#INDENT_OUTPUT}: Genera JSON con sangria para legibilidad
     *       en ficheros y visualizacion. Sin esta opcion, el JSON seria una sola linea compacta.</li>
     *   <li>{@link JsonInclude#ALWAYS}: Incluye todas las propiedades, incluso aquellas cuyo valor
     *       es {@code null}. Esto preserva la estructura completa del contrato JSON
     *       ({@link ProjectModelSchema}), permitiendo que un campo obligatorio que admite {@code null}
     *       aparezca en la salida aunque no tenga valor.</li>
     *   <li>{@code FAIL_ON_UNKNOWN_PROPERTIES} en {@code false}: Al leer JSON, ignora las
     *       propiedades que no correspondan con los componentes del {@code record}. Esto facilita la
     *       compatibilidad: un JSON generado por una version futura del formato puede incluir campos
     *       nuevos sin impedir que versiones anteriores lo deserialicen.</li>
     * </ul>
     *
     * <p>El mapper se reutiliza en todos los metodos de serializacion y deserializacion, mejorando
     * el rendimiento al evitar crear instancias nuevas.</p>
     */
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT)
            .setSerializationInclusion(JsonInclude.Include.ALWAYS)
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    /** Impide crear instancias de esta clase de utilidades estaticas. */
    private ModelIO() { }

    /**
     * Convierte el modelo a JSON, valida el resultado JSON contra el esquema y lo escribe en UTF-8.
     *
     * <p>Si el fichero ya existe, su contenido se sobrescribe.</p>
     *
     * @param model modelo a guardar
     * @param file  fichero de destino
     * @throws IOException si el modelo no se puede serializar, el JSON no cumple el esquema o no se
     *                     puede escribir el fichero
     */
    public static void write(ProjectModel model, Path file) throws IOException {
        Files.writeString(file, toJson(model), StandardCharsets.UTF_8);
    }

    /**
     * Serializa el modelo a JSON para guardarlo o intercambiarlo con otro componente, con sangria
     * e incluyendo tambien los campos cuyo valor es {@code null}.
     *
     * <p>El JSON resultante se valida con {@link ProjectModelSchema#validate(String)} antes de
     * devolverse.</p>
     *
     * @param model modelo a serializar
     * @return el JSON con sangria y todos los campos, incluidos los nulos
     * @throws IOException si el modelo no se puede serializar o el JSON resultante no cumple el
     *                     esquema
     */
    public static String toJson(ProjectModel model) throws IOException {
        // Convertimos el modelo a JSON con sangria y todos los campos, incluidos los nulos
        String json = MAPPER.writeValueAsString(model);
        // Validamos el JSON generado contra el esquema antes de devolverlo
        // Si no valida, ProjectModelSchema.validate lanzara una IOException
        ProjectModelSchema.validate(json);
        return json;
    }

    /**
     * Lee y deserializa un modelo desde un fichero JSON.
     *
     * <p>Ignora las propiedades desconocidas y comprueba que la version mayor del esquema sea
     * compatible con la version actual. No valida el fichero contra el esquema JSON completo.</p>
     *
     * @param file fichero JSON
     * @return el modelo leido
     * @throws IOException si no se puede leer o deserializar el fichero, o si la version mayor del
     *                     esquema no coincide con {@link ProjectModel#CURRENT_SCHEMA}
     */
    public static ProjectModel read(Path file) throws IOException {
        // Leemos el contenido del fichero y lo deserializamos en un modelo Java tipado
        ProjectModel model = MAPPER.readValue(Files.readAllBytes(file), ProjectModel.class);
        // Comprobamos que la version mayor del esquema sea compatible con la version actual del modelo
        // antes de devolver el modelo
        validateSchemaVersion(model);
        return model;
    }

    /**
     * Deserializa una cadena JSON recibida de otro componente como un modelo Java tipado.
     *
     * <p>Este metodo asume que el productor envia JSON valido y compatible con la version mayor del esquema:
     * valida la compatibilidad de versión mayor y la sintaxis JSON/tipos Java, pero <strong>no
     * valida el documento contra el esquema JSON completo</strong>. Esta responsabilidad se
     * asume solo cuando el productor (quien generó el JSON) lo validó previamente mediante
     * {@link #toJson(ProjectModel)} o {@link #write(ProjectModel, Path)}.</p>
     *
     * <p>Si el JSON proviene de una fuente no confiable (ej., respuesta de LLM, entrada de
     * usuario, red), debe llamarse explícitamente a {@link ProjectModelSchema#validate(String)}
     * <strong>antes</strong> de invocar este metodo.</p>
     *
     * <p>El metodo ignora las propiedades desconocidas, facilitando la compatibilidad hacia
     * atras cuando el esquema evoluciona e incluye campos nuevos.</p>
     *
     * <p><strong>Validaciones realizadas:</strong></p>
     * <ul>
     *   <li>Sintaxis JSON (Jackson falla si es malformado)</li>
     *   <li>Tipos Java (Jackson falla si no coinciden con {@code ProjectModel})</li>
     *   <li>Compatibilidad de version mayor mediante {@link #validateSchemaVersion(ProjectModel)}</li>
     *   <li>Restricciones de negocio: campos obligatorios, valores enumerados, formato</li>
     * </ul>
     *
     * @param json contenido JSON
     * @return modelo leido y tipado como {@code ProjectModel}
     * @throws IOException si el JSON no se puede deserializar o su version mayor no es compatible
     * @see #read(Path) para leer desde fichero con la misma estrategia
     * @see ProjectModelSchema#validate(String) para validacion completa del esquema
     */
    public static ProjectModel fromJson(String json) throws IOException {
        // Deserializa el JSON a ProjectModel y valida la version mayor del esquema
        ProjectModel model = MAPPER.readValue(json, ProjectModel.class);
        validateSchemaVersion(model);
        return model;
    }

    /**
     * Valida que el modelo declare una versión de esquema compatible con la actual.
     *
     * <p>Implementa compatibilidad por <strong>versión mayor</strong>: solo rechaza JSON cuyo
     * número mayor difiera de {@link ProjectModel#CURRENT_SCHEMA}. Los cambios menores (ej., 1.0
     * vs 1.5) son compatibles, ya que Jackson ignora las propiedades desconocidas y la aplicación
     * puede seguir usando el modelo aunque le falten campos nuevos introducidos en versiones futuras.</p>
     *
     * <p><strong>Ejemplos:</strong></p>
     * <ul>
     *   <li>App v1.0 lee JSON v1.0 -> Validado (mismo mayor)</li>
     *   <li>App v1.0 lee JSON v1.5 -> Validado (mismo mayor, ignorados campos nuevos)</li>
     *   <li>App v1.0 lee JSON v2.0 -> IOException (mayor distinto, incompatible)</li>
     *   <li>App v1.0 lee JSON null -> IOException (versión ausente)</li>
     * </ul>
     *
     * @param model modelo deserializado cuya versión se va a comprobar
     * @throws IOException si {@code schemaVersion} es {@code null} o su componente mayor
     *                     no coincide con el componente mayor de {@link ProjectModel#CURRENT_SCHEMA}
     */
    private static void validateSchemaVersion(ProjectModel model) throws IOException {
        String found = model.schemaVersion();
        String expectedMajor = ProjectModel.CURRENT_SCHEMA.split("\\.")[0];
        // Extrae el componente mayor de found (e.g., "1" de "1.0", "1" de "1.5", "2" de "2.0")
        // y compara con el esperado. Solo se rechaza si el mayor difiere o está ausente.
        if (found == null || !found.split("\\.")[0].equals(expectedMajor)) {
            throw new IOException("Version de esquema no compatible: " + found
                    + " (se esperaba " + ProjectModel.CURRENT_SCHEMA + ")");
        }
    }
}
