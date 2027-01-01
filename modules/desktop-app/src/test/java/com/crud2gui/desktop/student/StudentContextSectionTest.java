package com.crud2gui.desktop.student;

import com.crud2gui.desktop.student.sections.StudentContextSection;
import com.crud2gui.desktop.student.sections.ModelValidationSection;
import com.crud2gui.desktop.workflow.ValidationStatus;
import com.crud2gui.desktop.workflow.WorkflowFileHashes;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StudentContextSectionTest {

    @TempDir
    Path directory;

    @BeforeAll
    static void startJavaFx() throws Exception {
        CompletableFuture<Void> started = new CompletableFuture<>();
        try {
            Platform.startup(() -> started.complete(null));
        } catch (IllegalStateException alreadyStarted) {
            Platform.runLater(() -> started.complete(null));
        }

        started.get(10, TimeUnit.SECONDS);
        Platform.setImplicitExit(false);
    }

    @Test
    void displaysRegisteredReviewHashChangesAndMissingFile() throws Exception {
        Path state = directory.resolve("workflow.json");
        Path report = Files.writeString(directory.resolve("report.json"), "{}");
        Path review = Files.writeString(directory.resolve("modelo-revisado-crud.json"), "{}");
        StudentWorkflowContext workflow = new StudentWorkflowContext(state);
        workflow.recordValidationReport(report, ValidationStatus.PENDING_REVIEW);
        workflow.recordCrudReview(review);
        Files.writeString(review, "changed");
        StudentWorkflowContext restored = new StudentWorkflowContext(state);
        onFx(() -> {
            StudentContextSection section = new StudentContextSection(restored);
            assertEquals("modelo-revisado-crud.json",
                    label(section, "student-context-stage-crud-file").getText());
            assertEquals("JSON / JAVA", label(section, "student-context-stage-crud-type").getText());
            assertEquals("CRUD", ((Label) section.lookup("#student-context-stage-crud")
                    .lookup(".workflow-context-stage-title")).getText());
            assertEquals("MODELO REVISADO PARA CRUD",
                    label(section, "student-context-stage-crud-model-badge").getText());
            Label generated = label(section, "student-context-stage-crud-generated-badge");
            assertEquals("CRUD GENERADO", generated.getText());
            assertEquals("Todavía no se ha generado el CRUD",
                    label(section, "student-context-stage-crud-generated-status").getText());
            assertSame(label(section, "student-context-stage-crud-generated-status"),
                    ((HBox) generated.getParent()).getChildren().get(1));
            assertFalse(((Button) section.lookup("#student-context-stage-crud-reveal")).isDisabled());
            assertEquals("GENERADO", label(section, "student-context-stage-crud-origin").getText());
            assertNotNull(section.lookup("#student-context-stage-crud-hash"));
            assertNotNull(section.lookup("#student-context-stage-crud-changed"));
            assertNull(section.lookup("#student-context-crud-validation-file"));
            assertNull(section.lookup("#student-context-stage-crud-path"));
            Files.delete(review);
            section.refresh();
            assertEquals("NO SE HA PODIDO CARGAR",
                    label(section, "student-context-stage-crud-unavailable").getText());
            assertTrue(((Button) section.lookup("#student-context-stage-crud-reveal")).isDisabled());
            return null;
        });
    }

    @Test
    void showsInputBadgeOnlyWhenCodeFolderIsAvailable() throws Exception {
        StudentWorkflowContext workflow = new StudentWorkflowContext(directory.resolve("empty-workflow.json"));
        Path codeFolder = Files.createDirectory(directory.resolve("source"));
        onFx(() -> {
            StudentContextSection section = new StudentContextSection(workflow);
            assertEquals("Todavía no se ha generado el CRUD",
                    label(section, "student-context-stage-crud-generated-status").getText());
            assertNull(section.lookup("#student-context-stage-code-folder-origin"));
            assertNull(section.lookup("#student-context-stage-validation-report-origin"));
            workflow.selectCodeFolder(codeFolder);
            section.refresh();
            assertEquals("ENTRADA", label(section, "student-context-stage-code-folder-origin").getText());
            workflow.selectCodeFolder(null);
            section.refresh();
            assertNull(section.lookup("#student-context-stage-code-folder-origin"));
            return null;
        });
    }

    @Test
    void rendersCodeFlowAndReferenceModelFromStudentWorkflow() throws Exception {
        Path codeFolder = Files.createDirectory(directory.resolve("src"));
        // Crea un archivo de código de ejemplo y modelos de flujo de trabajo
        Files.writeString(codeFolder.resolve("Example.java"), "class Example {}");
        Path codeModel = Files.writeString(directory.resolve("modelo-codigo.json"), "{}");
        Path validModel = Files.writeString(directory.resolve("modelo-valido.json"), "{}");
        Path validationReport = directory.resolve("validacion.json");
        String sourceHash = WorkflowFileHashes.calculate(codeFolder);
        String generatedModelHash = WorkflowFileHashes.calculate(codeModel);
        ObjectMapper mapper = new ObjectMapper();
        ObjectNode report = mapper.createObjectNode();
        report.put("valid", true);
        report.put("readyForCrud", true);
        report.put("actualModel", codeModel.toAbsolutePath().normalize().toString());
        report.put("expectedModel", validModel.toAbsolutePath().normalize().toString());
        ObjectNode provenance = report.putObject("sourceProvenance");
        provenance.put("status", "VERIFIED");
        provenance.put("sourceFolder", codeFolder.toAbsolutePath().normalize().toString());
        provenance.put("generatedModel", codeModel.toAbsolutePath().normalize().toString());
        provenance.put("actualModel", codeModel.toAbsolutePath().normalize().toString());
        provenance.put("expectedModel", validModel.toAbsolutePath().normalize().toString());
        provenance.put("sourceHashAtExtraction", sourceHash);
        provenance.put("sourceHashAtValidation", sourceHash);
        provenance.put("modelHashAtExtraction", generatedModelHash);
        provenance.put("actualModelHashAtValidation", generatedModelHash);
        provenance.put("expectedModelHashAtValidation", WorkflowFileHashes.calculate(validModel));
        mapper.writeValue(validationReport.toFile(), report);
        StudentWorkflowContext workflow = new StudentWorkflowContext(directory.resolve("workflow.json"));
        workflow.selectCodeFolder(codeFolder);
        workflow.recordCodeModel(codeModel, sourceHash, generatedModelHash);
        workflow.selectInferredModel(validModel);
        workflow.recordValidationReport(validationReport, ValidationStatus.READY_FOR_CRUD);

        onFx(() -> {
            StudentContextSection section = new StudentContextSection(workflow);
            StackPane root = new StackPane(section);
            Scene scene = new Scene(root, 1200, 900);
            scene.getStylesheets().add(Objects.requireNonNull(
                    getClass().getResource("/styles/app.css")).toExternalForm());
            root.resize(1200, 900);
            root.applyCss();
            root.layout();

            Label codeTitle = label(section, "student-context-code-lane-title");
            assertEquals("CÓDIGO FUENTE", codeTitle.getText());
            assertEquals(20, codeTitle.getFont().getSize(), 0.01);
            assertEquals(15, label(section, "student-context-code-lane-description").getFont().getSize(), 0.01);
            assertEquals(15, label(section, "student-context-reference-lane-description").getFont().getSize(), 0.01);
            assertEquals("src", label(section, "student-context-stage-code-folder-file").getText());
            assertEquals("ENTRADA", label(section, "student-context-stage-code-folder-origin").getText());
            String folderHash = workflow.getFileHash(codeFolder);
            assertEquals(folderHash.substring(folderHash.length() - 8),
                    label(section, "student-context-stage-code-folder-hash").getText());
            assertEquals("Huella SHA-256 completa: " + folderHash,
                    label(section, "student-context-stage-code-folder-hash").getTooltip().getText());
            assertEquals(14, label(section, "student-context-stage-code-folder-path").getFont().getSize(), 0.01);
                assertEquals(codeFolder.toAbsolutePath().normalize().toString(),
                    label(section, "student-context-stage-code-folder-path").getText());
            assertEquals("modelo-codigo.json", label(section, "student-context-stage-code-model-file").getText());
            assertEquals("GENERADO", label(section, "student-context-stage-code-model-origin").getText());
            String codeModelHash = workflow.getFileHash(codeModel);
            assertEquals(codeModelHash.substring(codeModelHash.length() - 8),
                    label(section, "student-context-stage-code-model-hash").getText());
            assertEquals("Huella SHA-256 completa: " + codeModelHash,
                    label(section, "student-context-stage-code-model-hash").getTooltip().getText());
                assertEquals(codeModel.toAbsolutePath().normalize().getParent().toString(),
                    label(section, "student-context-stage-code-model-path").getText());
            assertEquals("validacion.json", label(section, "student-context-stage-validation-report-file").getText());
            assertEquals("GENERADO", label(section, "student-context-stage-validation-report-origin").getText());
                assertEquals(validationReport.toAbsolutePath().normalize().getParent().toString(),
                    label(section, "student-context-stage-validation-report-path").getText());
            assertEquals("Listo para CRUD", label(section, "student-context-validation-status").getText());
                assertEquals("✓", label(section, "student-context-validation-status-icon").getText());
            HBox statusBadge = (HBox) section.lookup("#student-context-validation-status-badge");
            assertTrue(statusBadge.getStyleClass().contains("workflow-validation-status-ready-for-crud"));
            assertEquals(Color.TRANSPARENT, statusBadge.getBackground().getFills().get(0).getFill());
            assertEquals(Insets.EMPTY, statusBadge.getPadding());
            assertEquals("modelo-valido.json", label(section, "student-context-stage-valid-model-file").getText());
            assertEquals("SELECCIONADO", label(section, "student-context-stage-valid-model-origin").getText());
            Button revealModel = (Button) section.lookup("#student-context-stage-code-model-reveal");
            assertNotNull(revealModel);
            assertTrue(revealModel.isVisible());
            assertFalse(revealModel.isDisabled());
            assertEquals("Mostrar en la carpeta contenedora", revealModel.getTooltip().getText());
            assertEquals(28, revealModel.getWidth(), 0.01);
            assertFalse(((Button) section.lookup("#student-context-stage-code-folder-reveal")).isDisabled());
            assertFalse(((Button) section.lookup("#student-context-validation-input-code-reveal")).isDisabled());
            Button pending = (Button) section.lookup("#student-context-stage-crud-reveal");
            assertFalse(pending.isVisible());
            assertFalse(pending.isManaged());
            assertEquals("CODIGO", label(section, "student-context-validation-input-code-badge").getText());
                assertEquals(11, label(section, "student-context-validation-input-code-badge").getFont().getSize(), 0.01);
            assertEquals("modelo-codigo.json", label(section, "student-context-validation-input-code-file").getText());
            assertNull(section.lookup("#student-context-validation-input-code-origin"));
                assertEquals(13, label(section, "student-context-validation-input-code-file").getFont().getSize(), 0.01);
            assertEquals("ENUNCIADO", label(section, "student-context-validation-input-statement-badge").getText());
                assertEquals(11, label(section, "student-context-validation-input-statement-badge").getFont().getSize(), 0.01);
            assertEquals("modelo-valido.json",
                    label(section, "student-context-validation-input-statement-file").getText());
            String validationCodeHash = workflow.getFileHash(codeModel);
            assertEquals(validationCodeHash.substring(validationCodeHash.length() - 8),
                    label(section, "student-context-validation-input-code-hash").getText());
            String validationStatementHash = workflow.getFileHash(validModel);
            assertEquals(validationStatementHash.substring(validationStatementHash.length() - 8),
                    label(section, "student-context-validation-input-statement-hash").getText());
                assertEquals(13, label(section, "student-context-validation-input-statement-file").getFont().getSize(), 0.01);
            assertNotNull(section.lookup("#student-context-validation-arrow"));
                    assertNotNull(section.lookup("#student-context-reference-arrow"));
                    assertNotNull(section.lookup("#student-context-crud-arrow"));
                    VBox codeFolderStage = (VBox) section.lookup("#student-context-stage-code-folder");
                VBox validation = (VBox) section.lookup("#student-context-stage-validation-report");
                VBox crud = (VBox) section.lookup("#student-context-stage-crud");
                    assertEquals(codeFolderStage.getWidth(),
                    ((VBox) section.lookup("#student-context-stage-valid-model")).getWidth(), 1);
                    assertTrue(validation.getWidth() > codeFolderStage.getWidth() * 1.8);
                    assertEquals(validation.getWidth(), crud.getWidth(), 1);
            return null;
        });
    }

    @Test
    void showsRestoredManualModelsAlongsideGeneratedModelAndMissingFiles() throws Exception {
        Path state = directory.resolve("student-manual.json");
        Path generated = Files.writeString(directory.resolve("generado.json"), "{}");
        Path selected = Files.writeString(directory.resolve("seleccionado.json"), "{}");
        Path reference = Files.writeString(directory.resolve("referencia.json"), "{}");
        StudentWorkflowContext workflow = new StudentWorkflowContext(state);
        workflow.recordCodeModel(generated);
        workflow.selectJavaModel(selected);
        workflow.selectInferredModel(reference);
        StudentWorkflowContext restored = new StudentWorkflowContext(state);

        onFx(() -> {
            StudentContextSection section = new StudentContextSection(restored);
            assertEquals("seleccionado.json", label(section, "student-context-stage-code-model-file").getText());
            assertEquals("SELECCIONADO", label(section, "student-context-stage-code-model-origin").getText());
            assertEquals("generado.json", label(section, "student-context-code-model-generated-file").getText());
            assertEquals("SELECCIONADO", label(section, "student-context-validation-input-code-origin").getText());
            assertEquals("SELECCIONADO", label(section, "student-context-validation-input-statement-origin").getText());
            Files.delete(selected);
            section.refresh();
            VBox codeModel = (VBox) section.lookup("#student-context-stage-code-model");
            assertEquals("NO SE HA PODIDO CARGAR",
                    ((Label) codeModel.lookup(".workflow-context-unavailable")).getText());
            assertTrue(((Button) codeModel.lookup("#student-context-stage-code-model-reveal")).isDisabled());
            return null;
        });
    }

    @Test
    void marksMissingGeneratedArtifactsWhenRestoringContext() throws Exception {
        Path state = directory.resolve("student-missing-generated.json");
        Path folder = Files.createDirectory(directory.resolve("missing-source"));
        Path generated = Files.writeString(directory.resolve("missing-generated.json"), "{}");
        Path reference = Files.writeString(directory.resolve("missing-reference.json"), "{}");
        Path report = Files.writeString(directory.resolve("missing-report.json"), "{}");
        StudentWorkflowContext workflow = new StudentWorkflowContext(state);
        workflow.selectCodeFolder(folder);
        workflow.recordCodeModel(generated);
        workflow.selectInferredModel(reference);
        workflow.recordValidationReport(report, ValidationStatus.READY_FOR_CRUD);
        var artifacts = java.util.Map.of("code-folder", folder, "code-model", generated,
                "valid-model", reference, "validation-report", report);
        for (Path artifact : artifacts.values()) {
            Files.delete(artifact);
        }
        StudentWorkflowContext restored = new StudentWorkflowContext(state);
        assertNull(restored.getSelectedCodeFolder());
        assertNull(restored.getGeneratedCodeModel());
        assertNull(restored.getValidationReport());
        onFx(() -> {
            StudentContextSection section = new StudentContextSection(restored);
            for (var artifact : artifacts.entrySet()) {
                String id = "student-context-stage-" + artifact.getKey();
                assertEquals(artifact.getValue().getFileName().toString(), label(section, id + "-file").getText());
                assertEquals("NO SE HA PODIDO CARGAR", label(section, id + "-unavailable").getText());
                VBox stage = (VBox) section.lookup("#" + id);
                HBox header = (HBox) stage.getChildren().get(0);
                Label unavailable = label(section, id + "-unavailable");
                assertSame(header, unavailable.getParent());
                assertEquals(artifact.getKey().equals("validation-report") ? 4 : 3, stage.getChildren().size());
                assertEquals(header.getChildren().indexOf(section.lookup("#" + id + "-hash")) + 1,
                        header.getChildren().indexOf(unavailable));
            }
            for (Path artifact : artifacts.values()) {
                if (artifact.equals(folder)) {
                    Files.createDirectory(artifact);
                } else {
                    Files.writeString(artifact, "{}");
                }
            }
            section.refresh();
            assertTrue(section.lookupAll(".workflow-context-unavailable").isEmpty());
            return null;
        });
    }

    @Test
    void warnsWhenARegisteredFileChangesBeforeTheContextIsReloaded() throws Exception {
        Path state = directory.resolve("student-changed.json");
        Path model = Files.writeString(directory.resolve("changed-model.json"), "original");
        StudentWorkflowContext context = new StudentWorkflowContext(state);
        context.recordCodeModel(model);
        Files.writeString(model, "modified");
        StudentWorkflowContext restored = new StudentWorkflowContext(state);

        onFx(() -> {
            StudentContextSection section = new StudentContextSection(restored);
            Label changed = label(section, "student-context-stage-code-model-changed");
            assertEquals("MODIFICADO", changed.getText());
            assertTrue(changed.getTooltip().getText().contains("huella registrada"));
            return null;
        });
    }

    @Test
    void studentValidationSectionOffersOutputFolderButton() throws Exception {
        StudentWorkflowContext workflow = new StudentWorkflowContext(directory.resolve("workflow.json"));

        onFx(() -> {
            ModelValidationSection section = new ModelValidationSection(workflow);
            StackPane root = new StackPane(section);
            Scene scene = new Scene(root, 1200, 900);
            scene.getStylesheets().add(Objects.requireNonNull(
                    getClass().getResource("/styles/app.css")).toExternalForm());
            root.resize(1200, 900);
            root.applyCss();

            Button openFolder = (Button) section.lookup("#model-validation-open-output-folder");
            assertNotNull(openFolder);
            assertEquals("Abrir carpeta de salida", openFolder.getText());
            return null;
        });
    }

    private static Label label(StudentContextSection section, String id) {
        return (Label) section.lookup("#" + id);
    }

    private static <T> T onFx(Callable<T> action) throws Exception {
        CompletableFuture<T> result = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                result.complete(action.call());
            } catch (Throwable failure) {
                result.completeExceptionally(failure);
            }
        });
        return result.get(10, TimeUnit.SECONDS);
    }
}