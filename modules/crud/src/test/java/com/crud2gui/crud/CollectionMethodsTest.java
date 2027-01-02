package com.crud2gui.crud;

import com.crud2gui.crud.runtime.CrudRuntime.Operation;
import com.crud2gui.crud.runtime.CrudRuntime.Parameter;
import com.crud2gui.crud.runtime.CrudRuntime.TypeDescriptor;
import com.crud2gui.crud.runtime.CrudRuntime.ValueKind;
import com.crud2gui.crud.runtime.CrudRuntime.ValueType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CollectionMethodsTest {

    private static final ValueType USER = type(ValueKind.OBJECT, "p.Usuario", "Usuario");
    private static final ValueType PRODUCT = type(ValueKind.OBJECT, "p.Producto", "Producto");
    private static final ValueType TEXT = type(ValueKind.TEXT, "java.lang.String", "String");

    @Test
    void aMethodReceivingAnElementWithOtherDataDoesNotCreateElements() {
        Operation add = operation("addUsuario", USER);
        Operation create = operation("crearUsuario", TEXT, TEXT);
        Operation addProduct = operation("addProducto2Usuario", PRODUCT, USER);
        TypeDescriptor platform = new TypeDescriptor("p.Plataforma", "Plataforma", true,
                List.of("p.Plataforma"), List.of(), List.of(add, create, addProduct), List.of());

        CollectionMethods methods = CollectionMethods.of(platform, "usuarios", USER, null);

        assertEquals(List.of(add), methods.adders());
        assertEquals(List.of(create), methods.factories());
    }

    private static ValueType type(ValueKind kind, String name, String display) {
        return new ValueType(kind, name, display, false, List.of(), null);
    }

    private static Operation operation(String name, ValueType... parameters) {
        return new Operation(name, name, name, List.of(parameters).stream()
                .map(p -> new Parameter("p", p)).toList(), TEXT);
    }
}
