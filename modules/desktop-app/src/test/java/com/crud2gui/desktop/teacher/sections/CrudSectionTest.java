package com.crud2gui.desktop.teacher.sections;

import com.crud2gui.desktop.teacher.TeacherWorkflowContext;
import com.crud2gui.desktop.ui.ClassDiagramView;
import com.crud2gui.desktop.workflow.ValidationStatus;
import com.crud2gui.desktop.workflow.WorkflowFileHashes;
import com.crud2gui.model.ModelIO;
import com.crud2gui.model.RelationKind;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class CrudSectionTest {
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
    void reviewsVerifiedModelAndRestoresDecisionsWithoutChangingReport() throws Exception {
        Fixture fixture = fixture(true);
        Path output = directory.resolve("reviews");
        String originalReport = Files.readString(fixture.report);
        onFx(() -> {
            CrudSection section = new CrudSection(fixture.workflow, output);
            assertNotNull(((javafx.scene.control.ScrollPane) section.lookup("#crud-diagram-scroll")).getContent());
            Button save = (Button) section.lookup("#crud-save-review");
            assertTrue(save.isDisabled());
            assertTrue(section.lookup("#crud-step-simulation").isDisabled());
            assertEquals(fixture.workflow.getSelectedJavaModel().getFileName().toString(),
                    ((Label) section.lookup("#crud-model-filename")).getText());
            assertFalse(section.lookup("#crud-validation-gate").isVisible());
            @SuppressWarnings("unchecked")
            ComboBox<String> relationship = (ComboBox<String>) section.lookup("#crud-confirmation-0");
            Label relationshipExplanation = (Label) section.lookup("#crud-confirmation-0-explanation");
            @SuppressWarnings("unchecked")
            ComboBox<String> manager = (ComboBox<String>) section.lookup("#crud-confirmation-1");
            assertEquals(java.util.List.of("ASSOCIATION", "COMPOSITION"), relationship.getItems());
            assertTrue(relationshipExplanation.getText().contains("enunciado indica Composición"));
            assertTrue(relationshipExplanation.getText().contains("código se ha inferido como Asociación"));
            assertTrue(relationshipExplanation.getText().contains("propiedad fuerte"));
            assertTrue(relationshipExplanation.getText().contains("borrar un extremo no elimina en cascada"));
            assertTrue(relationshipExplanation.getText().contains("borrado en cascada en la simulación CRUD"));
            relationship.setValue("COMPOSITION");
            assertTrue(save.isDisabled());
            manager.setValue("demo.Owner");
            assertFalse(save.isDisabled());
            save.fire();
            assertFalse(section.lookup("#crud-step-simulation").isDisabled());
            assertTrue(((Label) section.lookup("#crud-review-status")).getText().            contains("guardada"));
            relationship.setValue("ASSOCIATION");
            assertTrue(((Label) section.lookup("#crud-review-status")).getText().contains("sin guardar"));
            section.refresh();
            assertEquals("ASSOCIATION", relationship.getValue());
            save.fire();
            assertTrue(((Label) section.lookup("#crud-review-status")).getText().contains("guardada"));
            return null;
        });
        Path first = output.resolve("modelo-report-revisado-crud.json");
        Path saved = output.resolve("modelo-report-revisado-crud_1.json");
        assertTrue(Files.exists(first));
        assertEquals(saved, fixture.workflow.getRecordedCrudReview());
        assertEquals(WorkflowFileHashes.calculate(saved), fixture.workflow.getFileHash(saved));
        TeacherWorkflowContext restoredWorkflow = new TeacherWorkflowContext(directory.resolve("state.json"));
        assertEquals(saved, restoredWorkflow.getRecordedCrudReview());
        assertEquals(ValidationStatus.CRUD_REVIEW_COMPLETE, restoredWorkflow.getValidationStatus());
        var stored = new ObjectMapper().readTree(saved.toFile());
        assertEquals("ASSOCIATION", stored.path("decisions").get(0).path("selected").asText());
        assertEquals("demo.Owner", stored.path("decisions").get(1).path("selected").asText());
        assertEquals(originalReport, Files.readString(fixture.report));
        assertEquals(ValidationStatus.CRUD_REVIEW_COMPLETE, fixture.workflow.getValidationStatus());
        onFx(() -> {
            CrudSection restored = new CrudSection(fixture.workflow, output);
            assertEquals("ASSOCIATION", ((ComboBox<?>) restored.lookup("#crud-confirmation-0")).getValue());
            assertEquals("demo.Owner", ((ComboBox<?>) restored.lookup("#crud-confirmation-1")).getValue());
            return null;
        });
        Files.writeString(fixture.source, "class Owner { int changed; }");
        assertEquals(ValidationStatus.PROVENANCE_UNVERIFIED, fixture.workflow.getValidationStatus());
        onFx(() -> {
            CrudSection blocked = new CrudSection(fixture.workflow, output);
            assertNull(blocked.lookup("#crud-class-diagram"));
            assertTrue(((Label) blocked.lookup("#crud-validation-gate")).getText().contains("Vuelve a extraer"));
            return null;
        });
    }

    @Test
    void showsSelectedDecisionsInTheDiagram() throws Exception {
        Fixture fixture = fixture(true);
        String originalModel = Files.readString(fixture.workflow.getSelectedJavaModel());
        onFx(() -> {
            CrudSection section = new CrudSection(fixture.workflow, directory.resolve("diagram-reviews"));
            ClassDiagramView diagram = (ClassDiagramView)
                    ((javafx.scene.control.ScrollPane) section.lookup("#crud-diagram-scroll")).getContent();
            @SuppressWarnings("unchecked")
            ComboBox<String> relationship = (ComboBox<String>) section.lookup("#crud-confirmation-0");
            @SuppressWarnings("unchecked")
            ComboBox<String> manager = (ComboBox<String>) section.lookup("#crud-confirmation-1");
            relationship.setValue("COMPOSITION");
            assertEquals(RelationKind.COMPOSITION, diagram.getModel().relations().get(0).kind());
            manager.setValue("demo.Item");
            assertEquals("demo.Item", diagram.getManagerTypeId());
            assertEquals(RelationKind.COMPOSITION, diagram.getModel().relations().get(0).kind());
            return null;
        });
        assertEquals(originalModel, Files.readString(fixture.workflow.getSelectedJavaModel()));
    }

    @Test
    void blocksSavingIfSourcesChangeAfterTheDiagramWasLoaded() throws Exception {
        Fixture fixture = fixture(true);
        Path output = directory.resolve("stale-reviews");
        onFx(() -> {
            CrudSection section = new CrudSection(fixture.workflow, output);
            @SuppressWarnings("unchecked")
            ComboBox<String> relationship = (ComboBox<String>) section.lookup("#crud-confirmation-0");
            @SuppressWarnings("unchecked")
            ComboBox<String> manager = (ComboBox<String>) section.lookup("#crud-confirmation-1");
            relationship.setValue("ASSOCIATION");
            manager.setValue("demo.Owner");
            Files.writeString(fixture.source, "class Owner { int changed; }");
            ((Button) section.lookup("#crud-save-review")).fire();
            assertTrue(((Label) section.lookup("#crud-review-status")).getText().contains("han cambiado"));
            assertFalse(Files.exists(output));
            return null;
        });
    }

    @Test
    void allowsVerifiedModelWithNoPendingQuestions() throws Exception {
        Fixture fixture = fixture(false);
        onFx(() -> {
            CrudSection section = new CrudSection(fixture.workflow, directory.resolve("ready-reviews"));
            assertNotNull(((javafx.scene.control.ScrollPane) section.lookup("#crud-diagram-scroll")).getContent());
            assertNull(section.lookup("#crud-confirmation-0"));
            Button save = (Button) section.lookup("#crud-save-review");
            assertFalse(save.isDisable());
            save.fire();
            assertEquals(ValidationStatus.CRUD_REVIEW_COMPLETE, fixture.workflow.getValidationStatus());
            return null;
        });
    }

    @Test
    void blocksUnknownConfirmationsWithoutHidingTheDiagram() throws Exception {
        Fixture fixture = fixture(true);
        ObjectMapper mapper = new ObjectMapper();
        ObjectNode report = (ObjectNode) mapper.readTree(fixture.report.toFile());
        report.withArray("crudConfirmations").addObject().put("type", "UNSUPPORTED_REVIEW");
        mapper.writeValue(fixture.report.toFile(), report);
        onFx(() -> {
            CrudSection section = new CrudSection(fixture.workflow, directory.resolve("unknown-reviews"));
            assertNotNull(section.lookup("#crud-diagram-scroll"));
            assertTrue(section.lookup("#crud-confirmation-2").isDisabled());
            assertTrue(section.lookup("#crud-save-review").isDisabled());
            return null;
        });
    }

    @Test
    void stopsReviewIfTheWorkflowValidationBecomesInvalid() throws Exception {
        Fixture fixture = fixture(false);
        onFx(() -> {
            CrudSection section = new CrudSection(fixture.workflow, directory.resolve("invalid-reviews"));
            assertNotNull(section.lookup("#crud-diagram-scroll"));
            fixture.workflow.recordValidationReport(fixture.report, ValidationStatus.INVALID);
            ((Button) section.lookup("#crud-save-review")).fire();
            assertTrue(((Label) section.lookup("#crud-review-status")).getText().contains("han cambiado"));
            section.refresh();
            assertNull(section.lookup("#crud-diagram-scroll"));
            assertTrue(((Label) section.lookup("#crud-validation-gate")).getText().contains("Primero"));
            return null;
        });
    }

    @Test
    void usesReportNameWithoutDuplicatingPrefixOrReviewSuffix() throws Exception {
        String reportName = "modelo-src__modelo-enunciado_practica_23-filtrado_10-gemini-3.5-flash-lite-revisado.json";
        Fixture fixture = fixture(false, reportName);
        Path output = directory.resolve("output");
        onFx(() -> {
            ((Button) new CrudSection(fixture.workflow, output).lookup("#crud-save-review")).fire();
            return null;
        });
        assertEquals(output.resolve(reportName.replace(".json", "-crud.json")),
                fixture.workflow.getRecordedCrudReview());
    }

    @Test
    void isolatesContextsAndAvoidsCollisionsForReviewedReportWithSuffix() throws Exception {
        Fixture fixture = fixture(true, "modelo-ejemplo-revisado_1.json");
        TeacherWorkflowContext other = new TeacherWorkflowContext(directory.resolve("other-state.json"));
        Path folder = fixture.workflow.getSelectedCodeFolder();
        Path actual = fixture.workflow.getSelectedJavaModel();
        other.selectCodeFolder(folder);
        other.recordCodeModel(actual, WorkflowFileHashes.calculate(folder), WorkflowFileHashes.calculate(actual));
        other.recordConfirmedStatementModel(fixture.workflow.getSelectedInferredModel());
        other.recordValidationReport(fixture.report, ValidationStatus.PENDING_REVIEW);
        Path output = directory.resolve("output");
        onFx(() -> {
            CrudSection first = new CrudSection(fixture.workflow, output);
            @SuppressWarnings("unchecked")
            ComboBox<String> relationship = (ComboBox<String>) first.lookup("#crud-confirmation-0");
            @SuppressWarnings("unchecked")
            ComboBox<String> manager = (ComboBox<String>) first.lookup("#crud-confirmation-1");
            relationship.setValue("ASSOCIATION");
            manager.setValue("demo.Owner");
            ((Button) first.lookup("#crud-save-review")).fire();
            other.recordCrudReview(fixture.workflow.getRecordedCrudReview());
            CrudSection second = new CrudSection(other, output);
            assertNull(((ComboBox<?>) second.lookup("#crud-confirmation-0")).getValue());
            assertTrue(((Label) second.lookup("#crud-review-status")).getText().contains("contexto actual"));
            @SuppressWarnings("unchecked")
            ComboBox<String> otherRelationship = (ComboBox<String>) second.lookup("#crud-confirmation-0");
            @SuppressWarnings("unchecked")
            ComboBox<String> otherManager = (ComboBox<String>) second.lookup("#crud-confirmation-1");
            otherRelationship.setValue("COMPOSITION");
            otherManager.setValue("demo.Owner");
            ((Button) second.lookup("#crud-save-review")).fire();
            return null;
        });
        assertEquals(output.resolve("modelo-ejemplo-revisado_1-crud.json"),
                fixture.workflow.getRecordedCrudReview());
        assertEquals(output.resolve("modelo-ejemplo-revisado_1-crud_1.json"),
                other.getRecordedCrudReview());
        assertEquals("ASSOCIATION", new ObjectMapper().readTree(fixture.workflow.getRecordedCrudReview().toFile())
                .path("decisions").get(0).path("selected").asText());
    }

    @Test
    void refusesToRestoreModifiedOrMissingReview() throws Exception {
        Fixture fixture = fixture(false);
        Path output = directory.resolve("output");
        onFx(() -> {
            ((Button) new CrudSection(fixture.workflow, output).lookup("#crud-save-review")).fire();
            return null;
        });
        Path saved = fixture.workflow.getRecordedCrudReview();
        Files.writeString(saved, "{}");
        onFx(() -> {
            CrudSection section = new CrudSection(fixture.workflow, output);
            assertTrue(((Label) section.lookup("#crud-review-status")).getText().contains("ha cambiado"));
            return null;
        });
        Files.delete(saved);
        onFx(() -> {
            CrudSection section = new CrudSection(fixture.workflow, output);
            assertTrue(((Label) section.lookup("#crud-review-status")).getText().contains("no está disponible"));
            return null;
        });
        assertEquals(saved, fixture.workflow.getRecordedCrudReview());
    }

    @Test
    void reportsFailureWhenReviewCannotBeRegistered() throws Exception {
        Fixture fixture = fixture(false);
        Path state = directory.resolve("state.json");
        Files.delete(state);
        Files.createDirectory(state);
        Path output = directory.resolve("output");
        onFx(() -> {
            CrudSection section = new CrudSection(fixture.workflow, output);
            ((Button) section.lookup("#crud-save-review")).fire();
            assertTrue(((Label) section.lookup("#crud-review-status")).getText()
                    .contains("no se pudo registrar"));
            return null;
        });
        assertNull(fixture.workflow.getRecordedCrudReview());
        assertTrue(Files.exists(output.resolve("modelo-report-revisado-crud.json")));
    }

    private Fixture fixture(boolean pending) throws Exception {
        return fixture(pending, "report.json");
    }

    private Fixture fixture(boolean pending, String reportName) throws Exception {
        Path sourceFolder = Files.createDirectory(directory.resolve("src"));
        Path source = Files.writeString(sourceFolder.resolve("Owner.java"), "class Owner {}");
        String basic = """
                {"schemaVersion":"1.0","expectedManagerId":"Owner",
                 "source":{"filesParsed":1,"warnings":[]},
                 "types":[{"id":"demo.Owner","name":"Owner","packageName":"demo","kind":"CLASS",
                   "visibility":"PUBLIC","modifiers":[],"hasMainMethod":false,"fields":[],
                   "constructors":[],"methods":[],"enumConstants":[],"interfaces":[]},
                  {"id":"demo.Item","name":"Item","packageName":"demo","kind":"CLASS",
                   "visibility":"PUBLIC","modifiers":[],"hasMainMethod":false,"fields":[],
                   "constructors":[],"methods":[],"enumConstants":[],"interfaces":[]}],
                 "relations":[{"kind":"ASSOCIATION","from":"demo.Owner","to":"demo.Item","via":"items",
                   "confidence":"HIGH"}],
                 "analysis":null}
                """;
        String model = ModelIO.toJson(ModelIO.fromJson(basic));
        Path actual = Files.writeString(directory.resolve("actual.json"), model);
        Path expected = Files.writeString(directory.resolve("expected.json"), model);
        Path report = directory.resolve(reportName);
        String sourceHash = WorkflowFileHashes.calculate(sourceFolder);
        String modelHash = WorkflowFileHashes.calculate(actual);
        ObjectNode json = new ObjectMapper().createObjectNode();
        json.put("valid", true);
        json.put("readyForCrud", !pending);
        json.put("actualModel", actual.toString());
        json.put("expectedModel", expected.toString());
        var confirmations = json.putArray("crudConfirmations");
        if (pending) {
            ObjectNode relation = confirmations.addObject();
            relation.put("type", "RELATIONSHIP_KIND");
            relation.put("from", "demo.Owner");
            relation.put("to", "demo.Item");
            relation.put("via", "items");
            relation.put("expectedKind", "COMPOSITION");
            relation.put("inferredKind", "ASSOCIATION");
            relation.putArray("options").add("ASSOCIATION").add("COMPOSITION");
            ObjectNode manager = confirmations.addObject();
            manager.put("type", "MANAGER_SELECTION");
            manager.put("expectedManagerId", "demo.Owner");
            manager.putObject("selectedManager").put("id", "demo.Owner");
        }
        ObjectNode provenance = json.putObject("sourceProvenance");
        provenance.put("status", "VERIFIED");
        provenance.put("sourceFolder", sourceFolder.toString());
        provenance.put("generatedModel", actual.toString());
        provenance.put("actualModel", actual.toString());
        provenance.put("expectedModel", expected.toString());
        provenance.put("sourceHashAtExtraction", sourceHash);
        provenance.put("sourceHashAtValidation", sourceHash);
        provenance.put("modelHashAtExtraction", modelHash);
        provenance.put("actualModelHashAtValidation", modelHash);
        provenance.put("expectedModelHashAtValidation", WorkflowFileHashes.calculate(expected));
        new ObjectMapper().writeValue(report.toFile(), json);
        TeacherWorkflowContext workflow = new TeacherWorkflowContext(directory.resolve("state.json"));
        workflow.selectCodeFolder(sourceFolder);
        workflow.recordCodeModel(actual, sourceHash, modelHash);
        workflow.recordConfirmedStatementModel(expected);
        workflow.recordValidationReport(report, pending ? ValidationStatus.PENDING_REVIEW : ValidationStatus.READY_FOR_CRUD);
        return new Fixture(workflow, report, source);
    }

    private static <T> T onFx(Callable<T> action) throws Exception {
        CompletableFuture<T> result = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                result.complete(action.call());
            } catch (Throwable exception) {
                result.completeExceptionally(exception);
            }
        });
        return result.get(15, TimeUnit.SECONDS);
    }

    private record Fixture(TeacherWorkflowContext workflow, Path report, Path source) { }
}
