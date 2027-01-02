package com.crud2gui.crud.runtime;

import com.crud2gui.crud.runtime.CrudRuntime.Argument;
import com.crud2gui.crud.runtime.CrudRuntime.CallResult;
import com.crud2gui.crud.runtime.CrudRuntime.FieldState;
import com.crud2gui.crud.runtime.CrudRuntime.ObjectState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class LocalCrudRuntimeTest {
    @TempDir Path directory;

    private LocalCrudRuntime runtime() throws IOException {
        Files.writeString(directory.resolve("Shop.java"), """
                package demo;
                import java.util.ArrayList;
                import java.util.List;
                public class Shop {
                    private String nombre;
                    private List<Item> items = new ArrayList<>();
                    public Shop(String nombre) { this.nombre = nombre; }
                    public void setNombre(String nombre) { this.nombre = nombre; }
                    public void add(Item item) { if (!items.contains(item)) items.add(item); }
                    public void create(int id) { items.add(new Item(id)); }
                    public void fail() { System.out.println("antes"); throw new IllegalStateException("boom"); }
                }
                """);
        Files.writeString(directory.resolve("Item.java"), """
                package demo;
                public class Item {
                    private int id;
                    public Item(int id) { this.id = id; }
                }
                """);
        Files.writeString(directory.resolve("Main.java"), """
                package demo;
                public class Main { public static void main(String[] args) { } }
                """);
        return new LocalCrudRuntime(directory, Set.of("demo.Shop#items"));
    }

    private static int shop(CrudRuntime runtime) {
        return runtime.create("demo.Shop", "<init>(java.lang.String)", List.of(Argument.of("Uno"))).createdId();
    }

    @Test
    void createsInvokesDiscoversAndReadsStateThroughStudentCode() throws Exception {
        try (LocalCrudRuntime runtime = runtime()) {
            assertEquals(List.of("demo.Item", "demo.Shop"),
                    runtime.types().stream().map(CrudRuntime.TypeDescriptor::name).toList());
            int shop = shop(runtime);
            assertTrue(runtime.invoke(shop, "create(int)", List.of(Argument.of("7"))).changed());

            ObjectState owner = runtime.snapshot().get(0);
            ObjectState item = runtime.snapshot().get(1);
            assertEquals("demo.Item", item.type());
            assertNull(field(item, "id").setterId());
            assertEquals("setNombre(java.lang.String)", field(owner, "nombre").setterId());
            assertEquals(item.id(), field(owner, "items").elements().get(0).reference());

            CallResult repeated = runtime.invoke(shop, "add(demo.Item)", List.of(Argument.reference(item.id())));
            assertTrue(repeated.ok());
            assertFalse(repeated.changed());

            CallResult failed = runtime.invoke(shop, "fail()", List.of());
            assertFalse(failed.ok());
            assertEquals("IllegalStateException: boom", failed.error());
            assertTrue(failed.console().contains("antes"));

            assertFalse(runtime.invoke(shop, "create(int)", List.of(Argument.of("x"))).ok());
        }
    }

    @Test
    void deletesCompositePartsWithTheOwnerButNotReferencedObjects() throws Exception {
        try (LocalCrudRuntime runtime = runtime()) {
            int shop = shop(runtime);
            runtime.invoke(shop, "create(int)", List.of(Argument.of("1")));
            int item = runtime.snapshot().get(1).id();

            CallResult refused = runtime.delete(item);
            assertFalse(refused.ok());
            assertTrue(refused.error().contains("items"));

            assertEquals(List.of(shop, item), runtime.deletionImpact(shop));
            assertTrue(runtime.delete(shop).ok());
            assertTrue(runtime.snapshot().isEmpty());
        }
    }

    @Test
    void reportsCompilationErrors() throws Exception {
        Files.writeString(directory.resolve("Broken.java"), "class Broken {");

        IOException error = assertThrows(IOException.class, () -> new LocalCrudRuntime(directory, Set.of()));

        assertTrue(error.getMessage().contains("Broken.java"));
    }

    private static FieldState field(ObjectState state, String name) {
        return state.fields().stream().filter(f -> f.name().equals(name)).findFirst().orElseThrow();
    }
}
