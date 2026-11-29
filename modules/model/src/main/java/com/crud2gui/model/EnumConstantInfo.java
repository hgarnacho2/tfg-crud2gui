package com.crud2gui.model;

/**
 * Información de una constante declarada en un tipo {@code enum}.
 *
 * <p>Cada instancia representa un valor concreto de la enumeración y se incluye en
 * {@link TypeInfo#enumConstants()} para que el modelo pueda conservarlo, mostrarlo como parte de
 * los valores del enum y compararlo con los valores esperados. Este descriptor guarda el nombre y,
 * si existe, la documentación Javadoc asociada; no representa argumentos de constructor ni el
 * comportamiento que pudiera tener la constante.</p>
 *
 * <p>Se define como {@code record} porque contiene un conjunto fijo de datos y no necesita
 * identidad ni ciclo de vida propios. Java genera el constructor y los métodos de acceso,
 * igualdad y representación correspondientes.</p>
 *
 * @param name    identificador de la constante tal como está declarado en el enum, por ejemplo
 *                {@code ACTIVO}
 * @param javadoc documentación asociada a la constante, o {@code null} si no tiene comentario
 */
public record EnumConstantInfo(String name, JavadocInfo javadoc) { }
