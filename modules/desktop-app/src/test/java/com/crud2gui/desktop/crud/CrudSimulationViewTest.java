package com.crud2gui.desktop.crud;

import com.crud2gui.crud.runtime.CrudRuntime.Argument;
import com.crud2gui.crud.runtime.LocalCrudRuntime;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class CrudSimulationViewTest {
    @TempDir Path directory;

    @BeforeAll
    static void startJavaFx() throws Exception {
        CompletableFuture<Void> started = new CompletableFuture<>();
        try {
            Platform.startup(() -> started.complete(null));
        } catch (IllegalStateException alreadyStarted) {
            started.complete(null);
        }
        started.get(10, TimeUnit.SECONDS);
    }

    @Test
    void managesObjectsAndCollectionsOnlyThroughStudentMethods() throws Exception {
        Files.writeString(directory.resolve("Club.java"), """
                package demo;
                import java.util.ArrayList;
                import java.util.Collections;
                import java.util.List;
                public class Club {
                    private final List<Socio> socios = new ArrayList<>();
                    public void alta(Socio socio) { socios.add(socio); }
                    public void crearSocio(String email) { socios.add(new Socio(email)); }
                    public void eliminarSocio(String email) { socios.removeIf(s -> s.getEmail().equals(email)); }
                    public List<Socio> getSocios() { return Collections.unmodifiableList(socios); }
                }
                """);
        Files.writeString(directory.resolve("Socio.java"), """
                package demo;
                public class Socio {
                    private String email;
                    public Socio(String email) { this.email = email; }
                    public String getEmail() { return email; }
                    public void setEmail(String email) { this.email = email; }
                }
                """);
        try (LocalCrudRuntime runtime = new LocalCrudRuntime(directory, Set.of())) {
            CompletableFuture<Void> done = new CompletableFuture<>();
            Platform.runLater(() -> {
                try {
                    CrudSimulationView view = new CrudSimulationView(runtime, null, "demo.Club",
                            (title, operation, initial, objects) ->
                                    java.util.Optional.of(List.of(Argument.of("ana@uned.es"))),
                            message -> true);
                    new Scene(view);

                    fire(view, "#crud-new-Club");
                    fire(view, "#crud-create-socios");
                    assertEquals("Socio #2 · ana@uned.es",
                            ((Button) view.lookup("#crud-element-socios-0")).getText());

                    fire(view, "#crud-element-socios-0");
                    assertNotNull(view.lookup("#crud-edit-email"));
                    fire(view, "#crud-delete");
                    assertTrue(history(view).get(0).startsWith("✖ Eliminar"));

                    fire(view, "#crud-object-1");
                    fire(view, "#crud-remove-socios-0");
                    assertNull(view.lookup("#crud-element-socios-0"));

                    fire(view, "#crud-object-2");
                    fire(view, "#crud-delete");
                    assertNull(view.lookup("#crud-object-2"));
                    assertNull(view.lookup("#crud-detail-title"));
                    done.complete(null);
                } catch (Throwable failure) {
                    done.completeExceptionally(failure);
                }
            });
            done.get(30, TimeUnit.SECONDS);
        }
    }

    private static void fire(CrudSimulationView view, String selector) {
        view.applyCss();
        view.layout();
        Button button = (Button) view.lookup(selector);
        assertNotNull(button, selector + " " + view.lookupAll(".label").stream()
                .map(node -> ((Label) node).getText()).toList());
        button.fire();
    }

    @SuppressWarnings("unchecked")
    private static List<String> history(CrudSimulationView view) {
        return ((ListView<String>) view.lookup("#crud-history")).getItems();
    }
}
