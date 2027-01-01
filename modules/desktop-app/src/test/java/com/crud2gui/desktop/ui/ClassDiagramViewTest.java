package com.crud2gui.desktop.ui;

import com.crud2gui.model.MethodInfo;
import com.crud2gui.model.ProjectModel;
import com.crud2gui.model.Relation;
import com.crud2gui.model.RelationKind;
import com.crud2gui.model.TypeInfo;
import com.crud2gui.model.TypeKind;
import com.crud2gui.model.TypeRef;
import com.crud2gui.model.Visibility;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClassDiagramViewTest {

    @Test
    void drawsCompositionDiamondOutsideTheOwnerCard() throws Exception {
        try {
            Platform.startup(() -> { });
        } catch (IllegalStateException alreadyStarted) {
            // El toolkit ya lo ha iniciado otro test.
        }
        List<TypeInfo> types = java.util.stream.Stream.of("A", "B")
                .map(name -> new TypeInfo("demo." + name, name, "demo", TypeKind.CLASS, Visibility.PUBLIC,
                        List.of(), null, null, List.of(), List.of(), List.of(), null, null, false, List.of(),
                        List.of(), List.of(), List.of(), false))
                .toList();
        ProjectModel model = new ProjectModel("1", null, null, types, List.of(
                new Relation(RelationKind.COMPOSITION, "demo.A", "demo.B", "b", null, null, null)), null);
        FutureTask<Void> task = new FutureTask<>(() -> {
            ClassDiagramView diagram = new ClassDiagramView();
            diagram.setModel(model, "demo.A");
            Scene scene = new Scene(new VBox(diagram), 1300, 900);
            scene.getRoot().applyCss();
            scene.getRoot().layout();
            scene.getRoot().layout();
            Node owner = diagram.lookup("#uml-class-card-0");
            var bounds = owner.getBoundsInParent();
            var pixels = diagram.getChildrenUnmodifiable().getFirst().snapshot(null, null).getPixelReader();
            // Punto del interior del rombo, fuera del trazo de la línea.
            var color = pixels.getColor((int) bounds.getMaxX() + 15, (int) bounds.getCenterY() + 4);
            assertEquals(javafx.scene.paint.Color.web("#087e65"), color);
            return null;
        });
        Platform.runLater(task);
        task.get(20, TimeUnit.SECONDS);
    }

    @Test
    void keepsTopMarginEqualToSideMarginWithStyledCards() throws Exception {
        try {
            Platform.startup(() -> { });
        } catch (IllegalStateException alreadyStarted) {
            // El toolkit ya lo ha iniciado otro test.
        }
        List<MethodInfo> methods = java.util.stream.IntStream.range(0, 40)
                .mapToObj(i -> new MethodInfo("metodo" + i, new TypeRef("void", "void", false, List.of(), 0),
                        Visibility.PUBLIC, List.of(), List.of(), List.of(), List.of(), true, null, null, false,
                        List.of()))
                .toList();
        TypeInfo type = new TypeInfo("demo.Socio", "Socio", "demo", TypeKind.CLASS, Visibility.PUBLIC, List.of(),
                null, null, List.of(), List.of(), List.of(), null, null, false, List.of(), List.of(), methods,
                List.of(), false);
        ProjectModel model = new ProjectModel("1", null, null, List.of(type), List.of(), null);
        FutureTask<Void> task = new FutureTask<>(() -> {
            ClassDiagramView diagram = new ClassDiagramView();
            diagram.setModel(model);
            ScrollPane scroll = new ScrollPane(diagram);
            scroll.prefViewportHeightProperty().bind(diagram.prefHeightProperty());
            Scene scene = new Scene(new VBox(scroll), 1300, 900);
            scene.getStylesheets().add(getClass().getResource("/styles/app.css").toExternalForm());
            scene.getRoot().applyCss();
            scene.getRoot().layout();
            scene.getRoot().layout();
            Node card = diagram.lookup("#uml-class-card-0");
            assertEquals(120, card.getLayoutX(), 1);
            assertEquals(120, card.getLayoutY(), 1);
            return null;
        });
        Platform.runLater(task);
        task.get(20, TimeUnit.SECONDS);
    }

    @Test
    void labelsInheritanceInSpanishAndPreservesRelationDetails() {
        assertEquals("Herencia", ClassDiagramView.relationLabel(
                new Relation(RelationKind.INHERITANCE, "child", "parent", null, null, null, null)));
        assertEquals("productos  0..*", ClassDiagramView.relationLabel(
                new Relation(RelationKind.ASSOCIATION, "owner", "product", "productos", "0..*", null, null)));
    }
}
