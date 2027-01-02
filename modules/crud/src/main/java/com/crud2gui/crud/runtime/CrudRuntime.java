package com.crud2gui.crud.runtime;

import java.util.List;

/**
 * Ejecuta el codigo del alumno a peticion de la interfaz CRUD.
 *
 * <p>Solo intercambia identificadores y valores simples, nunca objetos del alumno, para que la
 * implementacion pueda trasladarse a otro proceso sin cambiar la interfaz grafica.</p>
 */
public interface CrudRuntime extends AutoCloseable {

    /** Clases que se pueden manejar, con sus constructores, metodos y atributos. */
    List<TypeDescriptor> types();

    /** Avisos detectados al cargar el codigo. */
    List<String> warnings();

    CallResult create(String type, String constructorId, List<Argument> arguments);

    CallResult invoke(int objectId, String methodId, List<Argument> arguments);

    /** Estado actual de todos los objetos conocidos, por orden de aparicion. */
    List<ObjectState> snapshot();

    /** Objetos que desapareceran al eliminar el indicado: el mismo y sus partes por composicion. */
    List<Integer> deletionImpact(int objectId);

    /** Elimina un objeto y sus partes solo si ningun otro objeto los referencia. */
    CallResult delete(int objectId);

    @Override
    void close();

    /** Categoria de un valor, suficiente para elegir el control con el que se introduce. */
    enum ValueKind { INTEGER, DECIMAL, BOOLEAN, CHARACTER, TEXT, ENUM, DATE, OBJECT, COLLECTION, UNSUPPORTED }

    /**
     * @param typeName nombre binario del tipo Java
     * @param options constantes si es un enumerado
     * @param element tipo de los elementos si es una coleccion
     */
    record ValueType(ValueKind kind, String typeName, String display, boolean primitive,
                     List<String> options, ValueType element) { }

    record Parameter(String name, ValueType type) { }

    record Operation(String id, String name, String signature, List<Parameter> parameters,
                     ValueType returnType) { }

    record FieldDescriptor(String name, ValueType type) { }

    /**
     * @param assignableTo nombres de la propia clase, sus superclases e interfaces
     * @param instantiable {@code false} para clases abstractas e interfaces
     */
    record TypeDescriptor(String name, String simpleName, boolean instantiable, List<String> assignableTo,
                          List<Operation> constructors, List<Operation> methods, List<FieldDescriptor> fields) { }

    /** Valor de un argumento: texto, referencias a objetos o nulo. */
    record Argument(String text, List<Integer> references) {
        public static Argument of(String text) {
            return new Argument(text, List.of());
        }

        public static Argument reference(Integer... ids) {
            return new Argument(null, List.of(ids));
        }

        public static Argument none() {
            return new Argument(null, List.of());
        }
    }

    /**
     * @param reference objeto referenciado, si el atributo es un objeto
     * @param elements objetos o valores contenidos, si el atributo es una coleccion
     * @param setterId metodo que permite modificarlo, o {@code null} si es de solo lectura
     */
    record FieldState(String name, ValueType type, String value, Integer reference,
                      List<Element> elements, String setterId) { }

    record Element(String value, Integer reference) { }

    record ObjectState(int id, String type, String label, List<FieldState> fields) { }

    /**
     * @param createdId objeto creado por un constructor
     * @param changed si el estado observable de algun objeto ha cambiado
     */
    record CallResult(boolean ok, String returnValue, Integer returnReference, String console,
                      String error, Integer createdId, boolean changed) { }
}
