package com.crud2gui.desktop.teacher.sections;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.crud2gui.authenticator.entraid.AuthenticatedUser;
import com.crud2gui.desktop.teacher.TeacherDashboardView;
import com.crud2gui.desktop.teacher.TeacherWorkflowContext;
import com.crud2gui.desktop.workflow.ValidationStatus;
import com.crud2gui.desktop.workflow.WorkflowFileHashes;
import com.crud2gui.desktop.teacher.sections.TeacherContextSection;
import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TeacherModelSectionsTest {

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
    void configuredReportDirectoryDoesNotChangeValidationOptionsLocation() throws Exception {
        Assumptions.assumeTrue(System.getenv("VALIDATION_REPORT_OUTPUT_DIR") == null
                || System.getenv("VALIDATION_REPORT_OUTPUT_DIR").isBlank());
        Path configDirectory = Files.createDirectories(directory.resolve("modules/model-validator/conf"));
        Files.writeString(configDirectory.resolve("validation-options.json"), "{\"methods\": false}");
        Path reportDirectory = directory.resolve("other/reports");
        Path unrelatedConfig = Files.createDirectories(directory.resolve("other/conf"));
        Files.writeString(unrelatedConfig.resolve("validation-options.json"), "{\"methods\": true}");
        String oldDirectory = System.getProperty("user.dir");
        String oldOutput = System.getProperty("VALIDATION_REPORT_OUTPUT_DIR");
        try {
            System.setProperty("user.dir", directory.toString());
            System.setProperty("VALIDATION_REPORT_OUTPUT_DIR", reportDirectory.toString());
            onFx(() -> {
                ModelValidationSection section = new ModelValidationSection();
                attach(section);
                assertEquals(reportDirectory.toString(),
                        ((Label) section.lookup("#model-validation-output-path")).getText());
                assertFalse(((javafx.scene.control.CheckBox)
                        section.lookup("#validation-option-methods")).isSelected());
                return null;
            });
        } finally {
            System.setProperty("user.dir", oldDirectory);
            if (oldOutput == null) System.clearProperty("VALIDATION_REPORT_OUTPUT_DIR");
            else System.setProperty("VALIDATION_REPORT_OUTPUT_DIR", oldOutput);
        }
    }

    @Test
        void selectsBothModelsRunsValidationAndDisplaysReport() throws Exception {
                String expectedJson = """
                                {
                                    "schemaVersion": "1.0",
                                    "expectedManagerId": "Owner",
                                    "source": { "filesParsed": 1, "warnings": [] },
                                    "types": [{
                                        "id": "demo.Owner", "name": "Owner", "packageName": "demo",
                                        "kind": "CLASS", "visibility": "PUBLIC", "modifiers": [],
                                        "hasMainMethod": false, "fields": [], "constructors": [],
                                        "methods": [], "enumConstants": [], "interfaces": []
                                    }],
                                    "relations": []
                                }
                                """;
                String actualJson = """
                                {
                                    "schemaVersion": "1.0",
                                    "expectedManagerId": "Owner",
                                    "source": { "filesParsed": 1, "warnings": [] },
                                    "types": [{
                                        "id": "demo.Owner", "name": "Owner", "packageName": "demo",
                                        "kind": "CLASS", "visibility": "PUBLIC", "modifiers": [],
                                        "hasMainMethod": false, "fields": [], "constructors": [],
                                        "methods": [], "enumConstants": [], "interfaces": []
                                    }],
                                    "relations": [],
                                    "analysis": {
                                        "managerClass": { "id": "demo.Owner", "score": 1.0,
                                            "confidence": "HIGH", "reasons": ["Clase principal del dominio"] },
                                        "alternatives": [], "entryPoints": [], "manualOverride": false
                                    }
                                }
                                """;
                Path source = Files.writeString(directory.resolve("source.json"), actualJson);
                Path inferred = Files.writeString(directory.resolve("inferred.json"), expectedJson);
                Path reportDirectory = directory.resolve("reports");
                Path initialDirectory = directory.resolve("initial-reports");
                AtomicReference<File> folderSelection = new AtomicReference<>();
                CompletableFuture<Void> validationFinished = new CompletableFuture<>();
                AtomicReference<ModelValidationSection> sectionReference = new AtomicReference<>();
        AtomicReference<File> selection = new AtomicReference<>(source.toFile());
        onFx(() -> {
                        ModelValidationSection section = new ModelValidationSection(owner -> selection.get(),
                                        () -> initialDirectory, (owner, current) -> folderSelection.get());
                    sectionReference.set(section);
            attach(section);
                assertEquals("Selecciona los modelos JSON de código y enunciado para preparar su validación.",
                    ((Label) section.lookup(".section-subtitle")).getText());
            Button first = button(section, "model-validation-step-java");
            Button second = button(section, "model-validation-step-statement");
            Button result = button(section, "model-validation-step-result");
                assertEquals("Modelo extra\u00eddo del c\u00f3digo",
                    ((Label) first.lookup(".statement-step-description")).getText());
                assertEquals("RESULTADO DE LA VALIDACI\u00d3N",
                    ((Label) result.lookup(".statement-step-title")).getText());
                assertEquals("JSON extra\u00eddo de los fuentes Java.",
                    ((Label) section.lookup("#model-validation-java").lookup(".panel-subtitle")).getText());
                assertEquals("Ning\u00fan archivo seleccionado.",
                    ((Label) section.lookup("#model-validation-java-filename")).getText());
            assertTrue(second.isDisabled());
            assertTrue(result.isDisabled());
            assertFalse(button(section, "model-validation-run").getParent().getParent().isVisible());
            button(section, "model-validation-java-select").fire();
            assertFalse(second.isDisabled());
            assertTrue(first.getPseudoClassStates().contains(PseudoClass.getPseudoClass("completed")));
                ModelJsonSelection sourceSelection =
                    (ModelJsonSelection) section.lookup("#model-validation-java");
                assertTrue(sourceSelection.lookup("#model-validation-java-preview").isVisible());
                assertFalse(((javafx.scene.control.TextArea) sourceSelection.lookup(".code")).isEditable());
                assertEquals("Modelo cargado correctamente. Puedes continuar con el paso 2: Modelo inferido enunciado.",
                    ((Label) sourceSelection.lookup("#model-validation-java-status")).getText());
                Label filename = (Label) sourceSelection.lookup("#model-validation-java-filename");
                assertTrue(filename.getGraphic().getStyleClass().contains("statement-neutral-badge"));
            second.fire();
            assertFalse(section.lookup("#model-validation-java").getParent().isVisible());
            assertTrue(section.lookup("#model-validation-statement").getParent().isVisible());
            selection.set(inferred.toFile());
            button(section, "model-validation-statement-select").fire();
            assertEquals(source, ((ModelJsonSelection) section.lookup("#model-validation-java")).getSelectedFile());
            assertEquals(inferred,
                    ((ModelJsonSelection) section.lookup("#model-validation-statement")).getSelectedFile());
            assertTrue(second.getPseudoClassStates().contains(PseudoClass.getPseudoClass("completed")));
                ModelJsonSelection inferredSelection =
                    (ModelJsonSelection) section.lookup("#model-validation-statement");
                assertTrue(inferredSelection.lookup("#model-validation-statement-preview").isVisible());
                assertFalse(((javafx.scene.control.TextArea) inferredSelection.lookup(".code")).isEditable());
                assertEquals("Modelo inferido cargado correctamente. Puedes continuar con el paso 3: Resultado de la validación.",
                    ((Label) inferredSelection.lookup("#model-validation-statement-status")).getText());
            assertFalse(result.isDisabled());
            assertFalse(Files.exists(initialDirectory));
            assertFalse(Files.exists(reportDirectory));
            assertNull(section.lookup("#model-validation-result-view"));
            result.fire();
            assertNotNull(section.lookup("#model-validation-options"));
            assertEquals("Informe JSON", ((Label) section.lookup("#model-validation-output-name")).getText());
            assertFalse(section.lookup("#model-validation-result-title").getParent().isManaged());
            var methodsOption = (javafx.scene.control.CheckBox) section.lookup("#validation-option-methods");
            methodsOption.setSelected(true);
            assertTrue(button(section, "model-validation-run").getParent().getParent().isVisible());
            assertEquals("Validar modelos", button(section, "model-validation-run").getText());
            button(section, "model-validation-change-output-folder").fire();
            assertEquals(initialDirectory.toString(),
                    ((Label) section.lookup("#model-validation-output-path")).getText());
            folderSelection.set(reportDirectory.toFile());
            button(section, "model-validation-change-output-folder").fire();
            assertEquals(reportDirectory.toString(),
                    ((Label) section.lookup("#model-validation-output-path")).getText());
                Button openOutputFolder = button(section, "model-validation-open-output-folder");
                assertEquals("Abrir carpeta de salida", openOutputFolder.getText());
                assertTrue(openOutputFolder.isVisible());
            result.disabledProperty().addListener((observable, wasDisabled, isDisabled) -> {
                if (!isDisabled) {
                    validationFinished.complete(null);
                }
            });
            button(section, "model-validation-run").fire();
            assertTrue(result.isDisabled());
            assertTrue(section.lookup("#model-validation-options").isDisabled());
            return null;
        });
        validationFinished.get(20, TimeUnit.SECONDS);
        onFx(() -> {
            ModelValidationSection section = sectionReference.get();
            Button result = button(section, "model-validation-step-result");
            assertFalse(result.isDisabled());
            assertTrue(result.getPseudoClassStates().contains(PseudoClass.getPseudoClass("completed")));
            var reportView = section.lookup("#model-validation-result-view");
            assertNotNull(reportView);
                section.getScene().getRoot().applyCss();
                var resultPanel = (javafx.scene.layout.VBox) section.lookup(".model-validation-result-panel");
                assertEquals(14, resultPanel.getSpacing());
                assertEquals(14, ((ModelJsonSelection) section.lookup("#model-validation-java")).getSpacing());
                assertEquals(14, ((ModelJsonSelection) section.lookup("#model-validation-statement")).getSpacing());
                Label savedStatus = (Label) reportView.lookup("#model-validation-report-path");
                assertTrue(savedStatus.getStyleClass().contains("status-message"));
                assertTrue(savedStatus.isWrapText());
                assertEquals(15, savedStatus.getFont().getSize());
                assertEquals(javafx.scene.paint.Color.web("#e4f3ec"),
                    savedStatus.getBackground().getFills().get(0).getFill());
                assertEquals(16, ((Label) reportView.lookup(".model-validation-block-title")).getFont().getSize());
                var accordion = (javafx.scene.control.TitledPane) reportView.lookup("#model-validation-findings");
                assertTrue(accordion.getText().startsWith("Informe de la validación ("));
                assertEquals(16, accordion.getFont().getSize());
                assertEquals(6, accordion.getBorder().getStrokes().get(0).getRadii().getTopLeftHorizontalRadius());
                assertTrue(accordion.lookup(".title .text") instanceof javafx.scene.text.Text);
                assertTrue(((javafx.scene.text.Text) accordion.lookup(".title .text")).getFont().getStyle()
                    .contains("Bold"));
                assertEquals(16, ((javafx.scene.text.Text) accordion.lookup(".title .text")).getFont().getSize());
                var confirmations = (javafx.scene.control.TitledPane)
                    reportView.lookup("#model-validation-confirmations");
                assertEquals(16, ((javafx.scene.text.Text) confirmations.lookup(".title .text"))
                    .getFont().getSize());
                assertEquals("No hay confirmaciones pendientes.",
                    ((Label) confirmations.lookup(".text-muted")).getText());
                var relationships = (javafx.scene.control.TitledPane)
                    reportView.lookup("#model-validation-relationships");
                var relationshipsTitle = (javafx.scene.text.Text) relationships.lookup(".title .text");
                assertTrue(relationships.getText().startsWith("Avisos de relaciones entre clases ("));
                assertTrue(relationships.isExpanded());
                assertEquals(16, relationshipsTitle.getFont().getSize());
            assertEquals("Estructura válida",
                    ((Label) reportView.lookup("#model-validation-outcome-title")).getText());
            assertEquals("Listo para CRUD",
                    ((Label) reportView.lookup("#model-validation-readiness")).getText());
            assertTrue(((Label) reportView.lookup("#model-validation-report-path")).getText()
                    .contains(reportDirectory.toString()));
                assertFalse(button(section, "model-validation-run").isDisabled());
                assertEquals("source__inferred.json",
                    ((Label) section.lookup("#model-validation-output-name")).getText());
                assertEquals(reportDirectory.toAbsolutePath().normalize().toString(),
                    ((Label) section.lookup("#model-validation-output-path")).getText());
                assertEquals(directory.toAbsolutePath().normalize().toString(),
                    ((Label) section.lookup("#model-validation-java-path")).getText());
                assertEquals(directory.toAbsolutePath().normalize().toString(),
                    ((Label) section.lookup("#model-validation-statement-path")).getText());
                assertFalse(Files.exists(initialDirectory));
            return null;
        });
        try (var reports = Files.list(reportDirectory)) {
            Path report = reports.findFirst().orElseThrow();
            assertTrue(Files.readString(report).contains("\"readyForCrud\" : true"));
            var json = new com.fasterxml.jackson.databind.ObjectMapper().readTree(report.toFile());
            assertTrue(json.path("validationOptions").path("methods").asBoolean());
        }
        Path newDestination = directory.resolve("new-reports");
        CompletableFuture<Void> repeatedValidation = new CompletableFuture<>();
        onFx(() -> {
            ModelValidationSection section = sectionReference.get();
            Button result = button(section, "model-validation-step-result");
            result.disabledProperty().addListener((observable, previous, disabled) -> {
                if (!disabled) {
                    repeatedValidation.complete(null);
                }
            });
            folderSelection.set(newDestination.toFile());
            ((javafx.scene.control.CheckBox) section.lookup("#validation-option-methods")).setSelected(false);
            button(section, "model-validation-change-output-folder").fire();
            button(section, "model-validation-run").fire();
            assertTrue(button(section, "model-validation-change-output-folder").isDisabled());
            return null;
        });
        repeatedValidation.get(20, TimeUnit.SECONDS);
        try (var reports = Files.list(newDestination)) {
            Path report = reports.findFirst().orElseThrow();
            var json = new com.fasterxml.jackson.databind.ObjectMapper().readTree(report.toFile());
            assertFalse(json.path("validationOptions").path("methods").asBoolean());
        }
        CompletableFuture<Void> thirdValidation = new CompletableFuture<>();
        onFx(() -> {
            ModelValidationSection section = sectionReference.get();
            button(section, "model-validation-step-result").disabledProperty()
                    .addListener((observable, previous, disabled) -> {
                        if (!disabled) thirdValidation.complete(null);
                    });
            button(section, "model-validation-run").fire();
            return null;
        });
        thirdValidation.get(20, TimeUnit.SECONDS);
        onFx(() -> {
            String expectedName = "source__inferred_1.json";
            assertEquals(expectedName, ((Label) sectionReference.get().lookup("#model-validation-output-name")).getText());
            assertEquals(newDestination.toAbsolutePath().normalize().toString(),
                    ((Label) sectionReference.get().lookup("#model-validation-output-path")).getText());
            assertTrue(Files.isRegularFile(newDestination.resolve(expectedName)));
            return null;
        });
        try (var reports = Files.list(reportDirectory)) {
            assertEquals(1, reports.count());
        }
    }

    @Test
    void validationReportBindsTheGeneratedModelToUnchangedJavaSources() throws Exception {
        String oldOutput = System.getProperty("VALIDATION_REPORT_OUTPUT_DIR");
        Path reportDirectory = directory.resolve("provenance-reports");
        System.setProperty("VALIDATION_REPORT_OUTPUT_DIR", reportDirectory.toString());
        try {
            Path sourceFolder = Files.createDirectory(directory.resolve("provenance-src"));
            Files.writeString(sourceFolder.resolve("Owner.java"), "package demo; public class Owner {}");
            String modelJson = """
                    {
                      "schemaVersion": "1.0",
                      "expectedManagerId": "Owner",
                      "source": { "filesParsed": 1, "warnings": [] },
                      "types": [{
                        "id": "demo.Owner", "name": "Owner", "packageName": "demo",
                        "kind": "CLASS", "visibility": "PUBLIC", "modifiers": [],
                        "hasMainMethod": false, "fields": [], "constructors": [],
                        "methods": [], "enumConstants": [], "interfaces": []
                      }],
                      "relations": [],
                      "analysis": {
                        "managerClass": { "id": "demo.Owner", "score": 1.0,
                          "confidence": "HIGH", "reasons": ["Clase principal del dominio"] },
                        "alternatives": [], "entryPoints": [], "manualOverride": false
                      }
                    }
                    """;
            modelJson = com.crud2gui.model.ModelIO.toJson(com.crud2gui.model.ModelIO.fromJson(modelJson));
            Path actualModel = Files.writeString(directory.resolve("generated-model.json"), modelJson);
            Path expectedModel = Files.writeString(directory.resolve("expected-model.json"), modelJson);
            TeacherWorkflowContext workflow = new TeacherWorkflowContext(directory.resolve("provenance-workflow.json"));
            workflow.selectCodeFolder(sourceFolder);
            workflow.recordCodeModel(actualModel, WorkflowFileHashes.calculate(sourceFolder),
                    WorkflowFileHashes.calculate(actualModel));
            workflow.recordConfirmedStatementModel(expectedModel);

            CompletableFuture<Void> validationFinished = new CompletableFuture<>();
            AtomicReference<ModelValidationSection> sectionReference = new AtomicReference<>();
            onFx(() -> {
                ModelValidationSection section = new ModelValidationSection(workflow);
                sectionReference.set(section);
                attach(section);
                button(section, "model-validation-step-result").disabledProperty()
                        .addListener((observable, previous, disabled) -> {
                            if (!disabled) validationFinished.complete(null);
                        });
                button(section, "model-validation-run").fire();
                return null;
            });
            validationFinished.get(20, TimeUnit.SECONDS);

            var report = new ObjectMapper().readTree(workflow.getValidationReport().toFile());
            assertTrue(report.path("readyForCrud").asBoolean());
            assertEquals("VERIFIED", report.path("sourceProvenance").path("status").asText());
            assertEquals(ValidationStatus.READY_FOR_CRUD, workflow.getValidationStatus());
            onFx(() -> {
                assertNotNull(sectionReference.get().lookup("#model-validation-source-provenance"));
                CrudSection crud = new CrudSection(workflow);
                assertNotNull(crud.lookup("#crud-model-filename"));
                return null;
            });

            Files.writeString(sourceFolder.resolve("Owner.java"),
                    "package demo; public class Owner { int changed; }");
            assertEquals(ValidationStatus.PROVENANCE_UNVERIFIED, workflow.getValidationStatus());
        } finally {
            if (oldOutput == null) {
                System.clearProperty("VALIDATION_REPORT_OUTPUT_DIR");
            } else {
                System.setProperty("VALIDATION_REPORT_OUTPUT_DIR", oldOutput);
            }
        }
    }

        @Test
        void validationResultUsesTheSameStatusIndicatorAsContext() throws Exception {
            var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            var reports = java.util.Map.of(
                    ValidationStatus.READY_FOR_CRUD, "{\"valid\":true,\"readyForCrud\":true}",
                    ValidationStatus.PENDING_REVIEW, "{\"valid\":true,\"readyForCrud\":false}",
                    ValidationStatus.INVALID, "{\"valid\":false,\"readyForCrud\":false}",
                    ValidationStatus.UNKNOWN, "{}");
            onFx(() -> {
                for (var entry : reports.entrySet()) {
                    var view = new ModelValidationResultView(mapper.readTree(entry.getValue()), directory.resolve("report.json"));
                    attach(view);
                    ValidationStatus status = entry.getKey();
                    var badge = view.lookup("#model-validation-readiness-badge");
                    assertTrue(badge.getStyleClass().contains("workflow-validation-status"));
                    assertEquals(status.displayName(), ((Label) view.lookup("#model-validation-readiness")).getText());
                    assertEquals(status.symbol(), ((Label) view.lookup("#model-validation-readiness-icon")).getText());
                    if (status == ValidationStatus.PENDING_REVIEW) {
                        Label icon = (Label) view.lookup("#model-validation-readiness-icon");
                        assertEquals(Color.web("#FFA500"),
                                icon.getBackground().getFills().get(0).getFill());
                    }
                }
                var unverified = new ModelValidationResultView(mapper.readTree("""
                    {"valid":true,"readyForCrud":false,"sourceProvenance":{"status":"MISMATCH"}}
                    """), directory.resolve("unverified-report.json"));
                assertEquals(ValidationStatus.PROVENANCE_UNVERIFIED.displayName(),
                        ((Label) unverified.lookup("#model-validation-readiness")).getText());
                return null;
            });
        }

        @Test
        void showsTheSourceOfEachRelationshipKind() throws Exception {
                var report = new com.fasterxml.jackson.databind.ObjectMapper().readTree("""
                                {
                                    "valid": true,
                                    "readyForCrud": false,
                                    "summary": {"errors": 0, "warnings": 1, "info": 0},
                                    "managerSelection": {},
                                    "relationshipDecisions": [{
                                        "from": "Usuario",
                                        "to": "Producto",
                                        "via": "productos",
                                        "expectedKind": "COMPOSITION",
                                        "inferredKind": "ASSOCIATION",
                                        "status": "PENDING_CONFIRMATION"
                                    }],
                                    "crudConfirmations": [],
                                    "findings": []
                                }
                                """);

                onFx(() -> {
                        ModelValidationResultView view = new ModelValidationResultView(report, directory.resolve("report.json"));
                        attach(view);

                        Label warningCount = (Label) view.lookup(
                            ".model-validation-metric-warnings .model-validation-metric-count");
                        assertEquals(javafx.scene.paint.Color.web("#c25a00"), warningCount.getTextFill());
                        var relationships = (javafx.scene.control.TitledPane) view.lookup("#model-validation-relationships");
                        assertEquals("ATRIBUTO", ((Label) relationships.lookup(
                            ".model-validation-relation-attribute-badge")).getText());
                        assertEquals("productos", ((Label) relationships.lookup(".model-validation-detail"))
                            .getText());
                        var relationDetails = (VBox) relationships.lookup(".model-validation-relation-details");
                        assertEquals(6, relationDetails.getSpacing());
                        var kinds = (VBox) relationships.lookup(".model-validation-relation-kinds");
                        assertEquals(3, kinds.getChildren().size());
                        var expectedKindRow = (HBox) kinds.getChildren().get(0);
                        assertEquals("ENUNCIADO", ((Label) expectedKindRow.lookup(
                            ".model-validation-relation-origin-enunciado")).getText());
                        var codeKindRow = (HBox) kinds.getChildren().get(1);
                        assertEquals("CÓDIGO", ((Label) codeKindRow.lookup(
                            ".model-validation-relation-origin-code")).getText());
                        var pendingBadge = (Label) kinds.getChildren().get(2);
                        assertEquals("Se confirmará al generar el CRUD", pendingBadge.getText());
                        assertTrue(pendingBadge.getStyleClass().contains("model-validation-severity-warning"));
                        assertEquals(pendingBadge.prefWidth(-1), pendingBadge.getWidth(), 1);
                    assertEquals("ENUNCIADO", ((Label) kinds.lookup(".model-validation-relation-origin-enunciado"))
                        .getText());
                    assertEquals("Composición", ((Label) kinds.lookup(".model-validation-relation-kind-statement"))
                        .getText());
                    assertEquals("CÓDIGO", ((Label) kinds.lookup(".model-validation-relation-origin-code"))
                        .getText());
                    assertEquals("Asociación", ((Label) kinds.lookup(".model-validation-relation-kind-source"))
                        .getText());
                        return null;
                });
        }

        @Test
        void rendersCollectionExamplesAsMonospacedBadges() throws Exception {
            String addExample = "public void anadirElemento(Sesion elemento) { sesiones.add(elemento); }";
            String removeExample = "public boolean removeSesion(Sesion elemento) { return sesiones.remove(elemento); }";
            String relation = "La clase Socio implementa una relación de multiplicidad 0..N con la clase Sesion,"
                    + " mediante el atributo sesiones, que actúa como contenedor de elementos de dicha clase.";
            String explanation = "Puedes tener otros métodos que añadan objetos a ese contenedor de otras formas,"
                    + " pero el CRUD automático necesita que exista un método con estas características para"
                    + " poder añadir vínculos entre objetos mediante este atributo.";
            String removeExplanation = "Puedes tener otros métodos que eliminen objetos de ese contenedor de otras formas,"
                    + " pero el CRUD automático necesita que exista un método con estas características para poder"
                    + " eliminar vínculos entre objetos mediante este atributo.";
            ObjectNode report = new ObjectMapper().createObjectNode();
            var findings = report.putArray("findings");
            findings.addObject().put("severity", "ERROR").put("path", "Socio.sesiones.add")
                    .put("code", "MISSING_COLLECTION_OPERATION")
                    .put("message", relation
                            + "\n \t\nNo se ha encontrado un método compatible para añadir objetos a ese atributo contenedor,"
                            + " por lo que el CRUD no podrá añadir vínculos entre objetos mediante este atributo."
                            + "\n\nPara poder añadir vínculos entre objetos mediante este atributo,"
                            + " debe existir un método público que reciba como"
                            + " único parámetro un objeto de la clase Sesion y lo añada al contenedor."
                            + "\n\nEjemplo: " + addExample + "\n" + explanation);
            findings.addObject().put("severity", "ERROR").put("path", "Socio.sesiones.remove")
                    .put("code", "MISSING_COLLECTION_OPERATION")
                    .put("message", relation
                            + "\n\nNo se ha encontrado un método compatible para eliminar objetos de ese atributo contenedor,"
                            + " por lo que el CRUD no podrá eliminar vínculos entre objetos mediante este atributo."
                            + "\n\nPara poder eliminar vínculos entre objetos mediante este atributo,"
                            + " debe existir un método público de instancia que reciba como"
                            + " único parámetro un objeto de la clase Sesion y lo elimine directamente del contenedor."
                            + "\r\n\r\nEjemplo: " + removeExample + "\n" + removeExplanation);

            onFx(() -> {
                var view = new ModelValidationResultView(report, directory.resolve("report.json"));
                ScrollPane scroll = new ScrollPane(view);
                scroll.setFitToWidth(true);
                attach(scroll);

                var panel = (javafx.scene.control.TitledPane) view.lookup("#model-validation-findings");
                var rows = (VBox) panel.getContent();
                for (int i = 0; i < rows.getChildren().size(); i++) {
                    var row = rows.getChildren().get(i);
                    Label title = (Label) row.lookup(".model-validation-finding-path");
                    assertEquals(i == 0
                            ? "Socio.sesiones: falta un método compatible con el CRUD para añadir elementos"
                            : "Socio.sesiones: falta un método de eliminación compatible con el CRUD",
                            title.getText());
                    assertEquals(i == 0 ? "Socio.sesiones.add" : "Socio.sesiones.remove",
                            findings.get(i).path("path").asText());
                    Label example = (Label) row.lookup(".model-validation-finding-example");
                    assertNotNull(example);
                    assertEquals(i == 0 ? addExample : removeExample, example.getText());
                    assertEquals(javafx.scene.text.Font.font("Consolas").getFamily(), example.getFont().getFamily());
                    assertNotNull(example.getBackground());
                    assertTrue(example.getPadding().getLeft() > 0);
                    assertEquals(example.prefWidth(-1), example.getWidth(), 1);
                }
                var firstMessage = (VBox) rows.getChildren().get(0).lookup(".model-validation-finding-message-group");
                assertEquals(relation, ((Label) firstMessage.getChildren().get(0)).getText());
                assertEquals(6, firstMessage.getChildren().size());
                assertTrue(firstMessage.getChildren().stream()
                        .map(Label.class::cast).noneMatch(label -> label.getText().isBlank()));
                assertEquals("Ejemplo:", ((Label) firstMessage.getChildren().get(3)).getText());
                assertEquals(explanation, ((Label) firstMessage.getChildren().get(5)).getText());
                var removeMessage = (VBox) rows.getChildren().get(1).lookup(".model-validation-finding-message-group");
                assertEquals(6, removeMessage.getChildren().size());
                assertEquals(relation, ((Label) removeMessage.getChildren().get(0)).getText());
                assertEquals("Ejemplo:", ((Label) removeMessage.getChildren().get(3)).getText());
                assertEquals(removeExplanation, ((Label) removeMessage.getChildren().get(5)).getText());
                assertTrue(removeMessage.getChildren().stream()
                        .map(Label.class::cast).noneMatch(label -> label.getText().isBlank()));

                var root = view.getScene().getRoot();
                root.resize(520, 800);
                root.layout();
                for (var row : rows.getChildren()) {
                    Label example = (Label) row.lookup(".model-validation-finding-example");
                    var message = (VBox) row.lookup(".model-validation-finding-message-group");
                    assertTrue(example.getWidth() < example.prefWidth(-1));
                    assertTrue(example.getWidth() <= message.getWidth());
                    assertTrue(example.getHeight() >= example.prefHeight(example.getWidth()) - 1,
                            "El código debe disponer de altura para ajustarse al ancho sin recortarse");
                }
                return null;
            });
        }

        @Test
        void preservesTechnicalTitlesForOtherFindingsAndUnknownCollectionOperations() throws Exception {
            ObjectNode report = new ObjectMapper().createObjectNode();
            var findings = report.putArray("findings");
            String[] paths = {"Socio.sesiones.remove", "Socio.sesiones.clear", "Socio", "Socio.add"};
            for (int i = 0; i < paths.length; i++) {
                findings.addObject().put("severity", "ERROR").put("path", paths[i])
                        .put("code", i == 0 ? "OTHER_FINDING" : "MISSING_COLLECTION_OPERATION")
                        .put("message", "Detalle del hallazgo.");
            }
            onFx(() -> {
                var view = new ModelValidationResultView(report, directory.resolve("titles-report.json"));
                var panel = (javafx.scene.control.TitledPane) view.lookup("#model-validation-findings");
                var rows = (VBox) panel.getContent();
                for (int i = 0; i < paths.length; i++) {
                    assertEquals(paths[i], ((Label) rows.getChildren().get(i)
                            .lookup(".model-validation-finding-path")).getText());
                }
                return null;
            });
        }

        @Test
        void keepsSeverityBadgesReadableWithLongFindings() throws Exception {
            ObjectNode report = new ObjectMapper().createObjectNode();
            var findings = report.putArray("findings");
            for (String severity : new String[] {"ERROR", "WARNING", "INFO"}) {
                findings.addObject().put("severity", severity).put("path", "Socio.sesiones.remove")
                        .put("code", "MISSING_COLLECTION_OPERATION")
                        .put("message", "Requisito de baja: debe ser un método de instancia público con un único"
                                + " parámetro de tipo Sesion y cuyo cuerpo elimine directamente de la colección sesiones."
                                + "\nEjemplo: public boolean eliminarElemento(Sesion elemento) { return sesiones.remove(elemento); }"
                                + "\nPuedes tener otros métodos que eliminen objetos de ese contenedor de otras formas,"
                                + " pero el CRUD automático necesita que exista un método público de instancia"
                                + " que reciba el objeto del tipo almacenado para poder eliminar vínculos entre objetos.");
            }

            onFx(() -> {
                var view = new ModelValidationResultView(report, directory.resolve("report.json"));
                ScrollPane scroll = new ScrollPane(view);
                scroll.setFitToWidth(true);
                attach(scroll);
                var root = view.getScene().getRoot();
                for (int width : new int[] {1200, 520}) {
                    root.resize(width, 800);
                    root.layout();
                    var panel = (javafx.scene.control.TitledPane) view.lookup("#model-validation-findings");
                    var rows = (VBox) panel.getContent();
                    for (var row : rows.getChildren()) {
                        Label badge = (Label) row.lookup(".model-validation-severity");
                        assertEquals(badge.prefWidth(-1), badge.getWidth(), 1,
                                badge.getText() + " debe conservar el ancho necesario a " + width + " px");
                        var detail = row.lookup(".model-validation-finding-detail");
                        assertTrue(detail.getBoundsInParent().getMinX() >= badge.getBoundsInParent().getMaxX(),
                                "El detalle no debe solaparse con el badge");
                    }
                }
                return null;
            });
        }

        @Test
        void preservesFindingsWithoutCollectionCodeExamples() throws Exception {
            String[] messages = {
                    "Un aviso anterior sin ejemplo.",
                    "Texto con saltos.\nEjemplo: esta línea no es código de una operación de colección."
            };
            ObjectNode report = new ObjectMapper().createObjectNode();
            var findings = report.putArray("findings");
            for (int i = 0; i < messages.length; i++) {
                findings.addObject().put("severity", "ERROR").put("path", "Socio")
                        .put("code", i == 0 ? "MISSING_COLLECTION_OPERATION" : "OTHER_FINDING")
                        .put("message", messages[i]);
            }

            onFx(() -> {
                var view = new ModelValidationResultView(report, directory.resolve("report.json"));
                attach(view);
                var panel = (javafx.scene.control.TitledPane) view.lookup("#model-validation-findings");
                var rows = (VBox) panel.getContent();
                for (int i = 0; i < rows.getChildren().size(); i++) {
                    var row = rows.getChildren().get(i);
                    assertNull(row.lookup(".model-validation-finding-example"));
                    assertEquals(messages[i], ((Label) row.lookup(".model-validation-finding-message")).getText());
                }
                return null;
            });
        }

        @Test
        void presentsPendingConfirmationsLikeWarningFindings() throws Exception {
            var report = new ObjectMapper().readTree("""
                    {
                        "valid": true,
                        "readyForCrud": false,
                        "summary": {"errors": 0, "warnings": 0, "info": 0},
                        "managerSelection": {},
                        "relationshipDecisions": [],
                        "crudConfirmations": [
                            {
                                "type": "RELATIONSHIP_KIND",
                                "stage": "CRUD_GENERATION",
                                "status": "PENDING_CONFIRMATION",
                                "from": "Usuario",
                                "to": "Producto",
                                "via": "productos",
                                "expectedKind": "COMPOSITION",
                                "inferredKind": "ASSOCIATION"
                            },
                            {
                                "type": "MANAGER_SELECTION",
                                "stage": "BEFORE_CRUD_GENERATION",
                                "status": "MISMATCH",
                                "expectedManagerId": "AlmacenLenya",
                                "selectedManager": {"id": "AlmacenLenyaV2"}
                            }
                        ],
                        "findings": []
                    }
                    """);

            onFx(() -> {
                ModelValidationResultView view = new ModelValidationResultView(report, directory.resolve("report.json"));
                attach(view);
                var confirmations = (javafx.scene.control.TitledPane)
                        view.lookup("#model-validation-confirmations");
                var relationship = confirmations.lookup("#model-validation-confirmation-0");
                var relationshipBadge = (Label) relationship.lookup(".model-validation-confirmation-badge");
                var relationshipTitle = (Label) relationship.lookup("#model-validation-confirmation-0-title");
                var relationshipContext = (Label) relationship.lookup("#model-validation-confirmation-0-context");
                var relationshipText = (Label) relationship.lookup("#model-validation-confirmation-0-message");
                assertEquals("RELACIÓN", relationshipBadge.getText());
                assertTrue(relationshipBadge.getStyleClass().contains("model-validation-severity"));
                assertTrue(relationshipBadge.getStyleClass().contains("model-validation-severity-warning"));
                assertEquals("Usuario → Producto a través del atributo productos", relationshipTitle.getText());
                assertEquals("RELATIONSHIP_KIND · CRUD_GENERATION", relationshipContext.getText());
                assertTrue(relationshipText.getText().contains("Usuario"));
                assertTrue(relationshipText.getText().contains("productos"));
                assertTrue(relationshipText.getText().contains("Composición"));
                assertTrue(relationshipText.getText().contains("Asociación"));
                assertFalse(relationshipText.getText().contains("RELATIONSHIP_KIND"));

                var manager = confirmations.lookup("#model-validation-confirmation-1");
                assertEquals("WARNING",
                        ((Label) manager.lookup(".model-validation-confirmation-badge")).getText());
                assertEquals("Clase gestora: AlmacenLenya → AlmacenLenyaV2",
                        ((Label) manager.lookup("#model-validation-confirmation-1-title")).getText());
                assertEquals("MANAGER_SELECTION · BEFORE_CRUD_GENERATION",
                        ((Label) manager.lookup("#model-validation-confirmation-1-context")).getText());
                String managerText = ((Label) manager.lookup("#model-validation-confirmation-1-message")).getText();
                assertTrue(managerText.contains("AlmacenLenya"));
                assertTrue(managerText.contains("AlmacenLenyaV2"));
                assertFalse(managerText.contains("MANAGER_SELECTION"));
                return null;
            });
        }

        @Test
        void changingSourceModelKeepsSelectedExpectedModelAndEnablesResultStep() throws Exception {
        Path source = Files.writeString(directory.resolve("source.json"), "{}");
        Path replacement = Files.writeString(directory.resolve("source-replacement.json"), "{}");
        Path inferred = Files.writeString(directory.resolve("inferred.json"), "{}");
        AtomicReference<File> selection = new AtomicReference<>(source.toFile());

        onFx(() -> {
            ModelValidationSection section = new ModelValidationSection(owner -> selection.get(),
                () -> directory, (owner, current) -> null);
            attach(section);

            button(section, "model-validation-java-select").fire();
            button(section, "model-validation-step-statement").fire();
            selection.set(inferred.toFile());
            button(section, "model-validation-statement-select").fire();
            assertFalse(button(section, "model-validation-step-result").isDisabled());

            button(section, "model-validation-step-java").fire();
            selection.set(replacement.toFile());
            button(section, "model-validation-java-select").fire();

            assertEquals(replacement, ((ModelJsonSelection) section.lookup("#model-validation-java"))
                .getSelectedFile());
            assertEquals(inferred, ((ModelJsonSelection) section.lookup("#model-validation-statement"))
                .getSelectedFile());
            assertFalse(button(section, "model-validation-step-result").isDisabled());
            assertFalse(button(section, "model-validation-run").isDisabled());
            return null;
        });
        }

        @Test
        void configuresEveryValidatorOptionVisually() throws Exception {
        onFx(() -> {
            var initial = com.crud2gui.modelvalidator.ValidationOptions.defaults();
            var editor = new com.crud2gui.desktop.ui.ValidationOptionsView(initial);
            attach(editor);
            assertEquals(initial, editor.getOptions());
            var controls = editor.lookupAll(".check-box");
            assertEquals(12, controls.size());
            controls.forEach(control -> ((javafx.scene.control.CheckBox) control).setSelected(false));
            assertEquals(new com.crud2gui.modelvalidator.ValidationOptions(false, false, false, false,
                    false, false, false, false, false, false, false, false), editor.getOptions());
            assertEquals(com.crud2gui.modelvalidator.ValidationOptions.defaults(), initial);
            return null;
        });
    }

    @Test
    void crudRequiresAValidatedModel() throws Exception {
        onFx(() -> {
            CrudSection section = new CrudSection(new TeacherWorkflowContext(directory.resolve("empty-crud.json")));
            attach(section);
            assertTrue(((Label) section.lookup("#crud-validation-gate")).getText()
                    .contains("Primero debes disponer"));
            assertNull(section.lookup("#crud-class-diagram"));
            assertNull(section.lookup("#crud-save-review"));
            return null;
        });
    }

    @Test
    void teacherMenuOpensAndCachesBothSections() throws Exception {
        onFx(() -> {
            AuthenticatedUser user = new AuthenticatedUser("teacher", "teacher", "Docente", null,
                    Set.of("docente"), null);
            TeacherDashboardView dashboard = new TeacherDashboardView(user, () -> { });
            attach(dashboard);
            Button context = navigation(dashboard, "Contexto");
            Button validation = navigation(dashboard, "Validar modelos");
            Button crud = navigation(dashboard, "CRUD");
            ScrollPane content = (ScrollPane) dashboard.getCenter();
            Node contextPage = content.getContent();
            assertTrue(contextPage instanceof TeacherContextSection);
            context.fire();
            assertSame(contextPage, content.getContent());
            validation.fire();
            Node validationPage = content.getContent();
            assertTrue(validationPage instanceof ModelValidationSection);
            crud.fire();
            Node crudPage = content.getContent();
            assertTrue(crudPage instanceof CrudSection);
            assertNotNull(crudPage.lookup("#crud-step-review"));
            validation.fire();
            assertSame(validationPage, content.getContent());
            crud.fire();
            assertSame(crudPage, content.getContent());
            return null;
        });
    }

        @Test
        void displaysRegisteredReviewHashChangesAndMissingFile() throws Exception {
            Path state = directory.resolve("review-workflow.json");
            Path report = Files.writeString(directory.resolve("review-report.json"), "{}");
            Path review = Files.writeString(directory.resolve("review.json"), "{}");
            TeacherWorkflowContext workflow = new TeacherWorkflowContext(state);
            workflow.recordValidationReport(report, ValidationStatus.PENDING_REVIEW);
            workflow.recordCrudReview(review);
            Files.writeString(review, "changed");
            TeacherWorkflowContext restored = new TeacherWorkflowContext(state);
            onFx(() -> {
                TeacherContextSection section = new TeacherContextSection(restored);
                assertEquals("review.json", ((Label) section.lookup("#teacher-context-stage-crud-file")).getText());
                assertEquals("JSON / JAVA", ((Label) section.lookup("#teacher-context-stage-crud-type")).getText());
                assertEquals("CRUD", ((Label) section.lookup("#teacher-context-stage-crud")
                        .lookup(".workflow-context-stage-title")).getText());
                assertEquals("MODELO REVISADO PARA CRUD",
                        ((Label) section.lookup("#teacher-context-stage-crud-model-badge")).getText());
                Label generated = (Label) section.lookup("#teacher-context-stage-crud-generated-badge");
                assertEquals("CRUD GENERADO", generated.getText());
                Label generatedStatus = (Label) section.lookup("#teacher-context-stage-crud-generated-status");
                assertEquals("Todavía no se ha generado el CRUD", generatedStatus.getText());
                assertSame(generatedStatus, ((HBox) generated.getParent()).getChildren().get(1));
                assertFalse(((Button) section.lookup("#teacher-context-stage-crud-reveal")).isDisabled());
                assertEquals("GENERADO", ((Label) section.lookup("#teacher-context-stage-crud-origin")).getText());
                assertNotNull(section.lookup("#teacher-context-stage-crud-hash"));
                assertNotNull(section.lookup("#teacher-context-stage-crud-changed"));
                assertNull(section.lookup("#teacher-context-crud-validation-file"));
                assertNull(section.lookup("#teacher-context-stage-crud-path"));
                Files.delete(review);
                section.refresh();
                assertEquals("NO SE HA PODIDO CARGAR",
                        ((Label) section.lookup("#teacher-context-stage-crud-unavailable")).getText());
                assertTrue(((Button) section.lookup("#teacher-context-stage-crud-reveal")).isDisabled());
                return null;
            });
        }

        @Test
        void rendersWorkflowFilesInSeparateContextBranches() throws Exception {
        Path pdf = Files.writeString(directory.resolve("enunciado.pdf"), "pdf");
        Path extracted = Files.writeString(directory.resolve("enunciado.txt"), "texto");
        Path filtered = Files.writeString(directory.resolve("enunciado-filtrado.txt"), "filtrado");
        Path prompt = Files.writeString(directory.resolve("prompt-v6.txt"), "instrucciones");
        Path inferred = Files.writeString(directory.resolve("modelo-enunciado.json"), "{}");
        Path refined = Files.writeString(directory.resolve("modelo-enunciado-validated.json"), "{}");
        Path codeFolder = Files.createDirectory(directory.resolve("src"));
        // Create a dummy Java file in the code folder to simulate code presence
        Files.writeString(codeFolder.resolve("Example.java"), "class Example {}");
        Path codeModel = Files.writeString(directory.resolve("modelo-codigo.json"), "{}");
        Path report = Files.writeString(directory.resolve("validacion.json"),
            "{\"valid\":true,\"readyForCrud\":true}");
        TeacherWorkflowContext workflow = new TeacherWorkflowContext(directory.resolve("workflow.json"));
        workflow.selectStatementPdf(pdf);
        workflow.recordExtractedText(extracted);
        workflow.recordFilteredText(filtered);
        workflow.selectPromptFile(prompt);
        workflow.recordGeneratedStatementModel(inferred);
        workflow.recordConfirmedStatementModel(refined);
        workflow.selectCodeFolder(codeFolder);
        workflow.recordCodeModel(codeModel);
        workflow.recordValidationReport(report, ValidationStatus.READY_FOR_CRUD);

        onFx(() -> {
            TeacherContextSection section = new TeacherContextSection(workflow);
            StackPane root = new StackPane(section);
            new Scene(root, 1200, 900);
            root.resize(1200, 900);
            root.applyCss();
            root.layout();
            assertEquals("enunciado.pdf",
                ((Label) section.lookup("#teacher-context-stage-statement-pdf-file")).getText());
            assertEquals("ENTRADA",
                ((Label) section.lookup("#teacher-context-stage-statement-pdf-origin")).getText());
            String pdfHash = workflow.getFileHash(pdf);
            Label pdfHashBadge = (Label) section.lookup("#teacher-context-stage-statement-pdf-hash");
            assertEquals(pdfHash.substring(pdfHash.length() - 8), pdfHashBadge.getText());
            assertEquals("Huella SHA-256 completa: " + pdfHash, pdfHashBadge.getTooltip().getText());
            HBox pdfHeader = (HBox) ((VBox) section.lookup("#teacher-context-stage-statement-pdf"))
                    .getChildren().get(0);
            assertTrue(pdfHeader.getChildren().indexOf(section.lookup("#teacher-context-stage-statement-pdf-origin"))
                    < pdfHeader.getChildren().indexOf(pdfHashBadge));
            assertEquals(pdf.toAbsolutePath().normalize().getParent().toString(),
                ((Label) section.lookup("#teacher-context-stage-statement-pdf-path")).getText());
            assertEquals("enunciado.txt",
                ((Label) section.lookup("#teacher-context-stage-statement-extracted-file")).getText());
            assertEquals("GENERADO",
                ((Label) section.lookup("#teacher-context-stage-statement-extracted-origin")).getText());
            assertEquals("enunciado-filtrado.txt",
                ((Label) section.lookup("#teacher-context-stage-statement-filtered-file")).getText());
            assertEquals("GENERADO",
                ((Label) section.lookup("#teacher-context-stage-statement-filtered-origin")).getText());
            assertEquals("modelo-enunciado.json",
                ((Label) section.lookup("#teacher-context-stage-statement-model-file")).getText());
            assertEquals("GENERADO",
                ((Label) section.lookup("#teacher-context-stage-statement-model-origin")).getText());
            assertEquals("modelo-enunciado-validated.json",
                ((Label) section.lookup("#teacher-context-stage-statement-refined-model-file")).getText());
            assertEquals("GENERADO",
                ((Label) section.lookup("#teacher-context-stage-statement-refined-model-origin")).getText());
            assertNull(section.lookup("#teacher-context-validation-input-code-origin"));
            assertNull(section.lookup("#teacher-context-validation-input-statement-origin"));
            assertEquals("Procedencia no verificada",
                ((Label) section.lookup("#teacher-context-validation-status")).getText());
                assertEquals("!", ((Label) section.lookup("#teacher-context-validation-status-icon")).getText());
                VBox validationStage = (VBox) section.lookup("#teacher-context-stage-validation-report");
                assertSame(validationStage.getChildren().get(0),
                    section.lookup("#teacher-context-validation-status-badge").getParent());
            VBox refinedModelStage = (VBox) section.lookup("#teacher-context-stage-statement-refined-model");
            assertEquals("Modelo revisado del enunciado",
                    ((Label) refinedModelStage.lookup(".workflow-context-stage-title")).getText());
                VBox inferredModelStage = (VBox) section.lookup("#teacher-context-stage-statement-model");
                assertEquals("PROMPT",
                    ((Label) inferredModelStage.lookup("#teacher-context-model-prompt-badge")).getText());
                assertEquals("prompt-v6.txt",
                    ((Label) inferredModelStage.lookup("#teacher-context-model-prompt-file")).getText());
            assertEquals("src",
                ((Label) section.lookup("#teacher-context-stage-code-folder-file")).getText());
            assertEquals("ENTRADA",
                ((Label) section.lookup("#teacher-context-stage-code-folder-origin")).getText());
            String codeFolderHash = workflow.getFileHash(codeFolder);
            Label codeFolderHashBadge =
                (Label) section.lookup("#teacher-context-stage-code-folder-hash");
            assertEquals(codeFolderHash.substring(codeFolderHash.length() - 8), codeFolderHashBadge.getText());
            assertEquals("Huella SHA-256 completa: " + codeFolderHash, codeFolderHashBadge.getTooltip().getText());
            assertEquals(codeFolder.toAbsolutePath().normalize().toString(),
                ((Label) section.lookup("#teacher-context-stage-code-folder-path")).getText());
            assertEquals(((VBox) section.lookup("#teacher-context-stage-statement-pdf")).getWidth(),
                    ((VBox) section.lookup("#teacher-context-stage-code-folder")).getWidth(), 1);
            assertEquals("modelo-codigo.json",
                ((Label) section.lookup("#teacher-context-stage-code-model-file")).getText());
            assertEquals(codeModel.toAbsolutePath().normalize().getParent().toString(),
                ((Label) section.lookup("#teacher-context-stage-code-model-path")).getText());
            assertEquals("validacion.json",
                ((Label) section.lookup("#teacher-context-stage-validation-report-file")).getText());
            assertEquals("GENERADO",
                ((Label) section.lookup("#teacher-context-stage-validation-report-origin")).getText());
            for (String stage : java.util.List.of("statement-pdf", "statement-extracted", "statement-filtered",
                    "statement-model", "statement-refined-model", "code-folder", "code-model",
                    "validation-report")) {
                Button reveal = (Button) section.lookup("#teacher-context-stage-" + stage + "-reveal");
                assertNotNull(reveal);
                assertTrue(reveal.isVisible());
                assertFalse(reveal.isDisabled());
            }
            assertFalse(((Button) section.lookup("#teacher-context-stage-crud-reveal")).isManaged());
            assertFalse(((Button) section.lookup("#teacher-context-validation-input-code-reveal")).isDisabled());
            assertFalse(((Button) section.lookup("#teacher-context-validation-input-statement-reveal")).isDisabled());
            Label codeBadge = (Label) section.lookup("#teacher-context-validation-input-code-badge");
            Label statementBadge = (Label) section.lookup("#teacher-context-validation-input-statement-badge");
            assertEquals("MODELO OBTENIDO DEL CODIGO", codeBadge.getText());
            assertEquals("MODELO INFERIDO DEL ENUNCIADO", statementBadge.getText());
            assertTrue(codeBadge.getStyleClass().contains("workflow-context-input-badge"));
            assertTrue(statementBadge.getStyleClass().contains("workflow-context-input-badge"));
            assertEquals("modelo-codigo.json",
                ((Label) section.lookup("#teacher-context-validation-input-code-file")).getText());
            assertEquals("modelo-enunciado-validated.json",
                ((Label) section.lookup("#teacher-context-validation-input-statement-file")).getText());
            String validationCodeHash = workflow.getFileHash(codeModel);
            assertEquals(validationCodeHash.substring(validationCodeHash.length() - 8),
                ((Label) section.lookup("#teacher-context-validation-input-code-hash")).getText());
            String validationStatementHash = workflow.getFileHash(refined);
            assertEquals(validationStatementHash.substring(validationStatementHash.length() - 8),
                ((Label) section.lookup("#teacher-context-validation-input-statement-hash")).getText());
            assertTrue(((Label) section.lookup("#teacher-context-stage-crud-file")).getText()
                .contains("Todavía no se ha revisado"));
            assertNull(section.lookup(".teacher-context-convergence"));
                assertTrue(section.lookup("#teacher-context-merge-code").getBoundsInLocal().getHeight()
                    > section.lookup("#teacher-context-merge-statement").getBoundsInLocal().getHeight());
                assertNotNull(section.lookup("#teacher-context-merge-junction"));
                assertNotNull(section.lookup("#teacher-context-validation-arrow"));
                assertNull(section.lookup(".teacher-context-arrow-head"));
            return null;
        });
        }

    @Test
    void showsRestoredManualInputsAndReportsMissingFiles() throws Exception {
        Path state = directory.resolve("manual-workflow.json");
        Path text = Files.writeString(directory.resolve("manual.txt"), "texto");
        Path localModel = Files.writeString(directory.resolve("local.json"), "{}");
        Path codeModel = Files.writeString(directory.resolve("codigo-manual.json"), "{}");
        Path reference = Files.writeString(directory.resolve("referencia-manual.json"), "{}");
        TeacherWorkflowContext workflow = new TeacherWorkflowContext(state);
        workflow.selectStatementText(text);
        workflow.recordLocalStatementModel(localModel);
        workflow.selectJavaModel(codeModel);
        workflow.selectInferredModel(reference);
        TeacherWorkflowContext restored = new TeacherWorkflowContext(state);

        onFx(() -> {
            TeacherContextSection section = new TeacherContextSection(restored);
            assertEquals("manual.txt",
                ((Label) section.lookup("#teacher-context-stage-statement-filtered-file")).getText());
            assertEquals("SELECCIONADO",
                ((Label) section.lookup("#teacher-context-stage-statement-filtered-origin")).getText());
            assertEquals("SELECCIONADO",
                ((Label) section.lookup("#teacher-context-stage-statement-model-origin")).getText());
            assertEquals("codigo-manual.json",
                ((Label) section.lookup("#teacher-context-stage-code-model-file")).getText());
            assertEquals("referencia-manual.json",
                ((Label) section.lookup("#teacher-context-stage-statement-refined-model-file")).getText());
            for (String id : java.util.List.of("code-model", "statement-refined-model")) {
                assertEquals("SELECCIONADO",
                    ((Label) section.lookup("#teacher-context-stage-" + id + "-origin")).getText());
            }
            for (String id : java.util.List.of("code", "statement")) {
                assertEquals("SELECCIONADO",
                    ((Label) section.lookup("#teacher-context-validation-input-" + id + "-origin")).getText());
            }
            Files.delete(text);
            section.refresh();
            VBox filtered = (VBox) section.lookup("#teacher-context-stage-statement-filtered");
            assertEquals("NO SE HA PODIDO CARGAR",
                ((Label) filtered.lookup(".workflow-context-unavailable")).getText());
            assertTrue(((Button) filtered.lookup("#teacher-context-stage-statement-filtered-reveal")).isDisabled());
            return null;
        });
    }

    @Test
    void keepsGeneratedFilesVisibleWhenDifferentInputsAreSelected() throws Exception {
        Path extracted = Files.writeString(directory.resolve("extraido.txt"), "texto");
        Path filtered = Files.writeString(directory.resolve("filtrado.txt"), "filtrado");
        Path manualText = Files.writeString(directory.resolve("manual.txt"), "texto");
        Path generatedModel = Files.writeString(directory.resolve("generado.json"), "{}");
        Path manualModel = Files.writeString(directory.resolve("manual.json"), "{}");
        Path reviewedModel = Files.writeString(directory.resolve("revisado.json"), "{}");
        Path manualReference = Files.writeString(directory.resolve("referencia.json"), "{}");
        TeacherWorkflowContext workflow = new TeacherWorkflowContext(directory.resolve("workflow-inputs.json"));
        workflow.recordExtractedText(extracted);
        workflow.recordFilteredText(filtered);
        workflow.selectStatementText(manualText);
        workflow.recordCodeModel(generatedModel);
        workflow.selectJavaModel(manualModel);
        workflow.recordConfirmedStatementModel(reviewedModel);
        workflow.selectInferredModel(manualReference);

        onFx(() -> {
            TeacherContextSection section = new TeacherContextSection(workflow);
            assertEquals("manual.txt",
                ((Label) section.lookup("#teacher-context-stage-statement-filtered-file")).getText());
            assertEquals("filtrado.txt",
                ((Label) section.lookup("#teacher-context-statement-filtered-generated-file")).getText());
            assertEquals("GENERADO",
                ((Label) section.lookup("#teacher-context-statement-filtered-generated-origin")).getText());
            assertEquals("manual.json",
                ((Label) section.lookup("#teacher-context-stage-code-model-file")).getText());
            assertEquals("generado.json",
                ((Label) section.lookup("#teacher-context-code-model-generated-file")).getText());
            assertEquals("revisado.json",
                ((Label) section.lookup("#teacher-context-statement-refined-model-generated-file")).getText());
            assertEquals("GENERADO",
                ((Label) section.lookup("#teacher-context-statement-refined-model-generated-origin")).getText());
            workflow.selectStatementText(filtered);
            section.refresh();
            assertNull(section.lookup("#teacher-context-statement-filtered-generated-file"));
            workflow.selectStatementText(extracted);
            section.refresh();
            assertEquals("SELECCIONADO",
                ((Label) section.lookup("#teacher-context-stage-statement-extracted-origin")).getText());
            assertEquals("GENERADO",
                ((Label) section.lookup("#teacher-context-stage-statement-filtered-origin")).getText());
            return null;
        });
    }

    @Test
    void labelsGeneratedExtractedTextAndLeavesEmptyStageUnlabelled() throws Exception {
        TeacherWorkflowContext workflow = new TeacherWorkflowContext(directory.resolve("extracted-workflow.json"));
        Path extracted = Files.writeString(directory.resolve("extraido.txt"), "texto");
        onFx(() -> {
            TeacherContextSection section = new TeacherContextSection(workflow);
            assertNull(section.lookup("#teacher-context-stage-statement-extracted-origin"));
            workflow.recordExtractedText(extracted);
            section.refresh();
            assertEquals("extraido.txt",
                ((Label) section.lookup("#teacher-context-stage-statement-extracted-file")).getText());
            assertEquals("GENERADO",
                ((Label) section.lookup("#teacher-context-stage-statement-extracted-origin")).getText());
            return null;
        });
    }

    @Test
    void clearsPromptModifiedBadgeAfterSuccessfulRegeneration() throws Exception {
        Path state = directory.resolve("regenerated-prompt.json");
        Path prompt = Files.writeString(directory.resolve("prompt.txt"), "original");
        Path model = Files.writeString(directory.resolve("model.json"), "{}");
        TeacherWorkflowContext workflow = new TeacherWorkflowContext(state);
        workflow.selectPromptFile(prompt);
        workflow.recordGeneratedStatementModel(model);
        Files.writeString(prompt, "actualizado");
        TeacherWorkflowContext restored = new TeacherWorkflowContext(state);

        onFx(() -> {
            TeacherContextSection section = new TeacherContextSection(restored);
            assertNotNull(section.lookup("#teacher-context-model-prompt-changed"));
            restored.recordGeneratedStatementModel(model, prompt,
                    com.crud2gui.desktop.workflow.WorkflowFileHashes.calculateUtf8("actualizado"));
            section.refresh();
            assertNull(section.lookup("#teacher-context-model-prompt-changed"));
            return null;
        });
    }

    @Test
    void marksAChangedPdfWhenRestoringTheTeacherContext() throws Exception {
        Path state = directory.resolve("teacher-changed.json");
        Path pdf = Files.writeString(directory.resolve("changed-statement.pdf"), "original");
        TeacherWorkflowContext context = new TeacherWorkflowContext(state);
        context.selectStatementPdf(pdf);
        Files.writeString(pdf, "modified");
        TeacherWorkflowContext restored = new TeacherWorkflowContext(state);

        onFx(() -> {
            TeacherContextSection section = new TeacherContextSection(restored);
            Label changed = (Label) section.lookup("#teacher-context-stage-statement-pdf-changed");
            assertEquals("MODIFICADO", changed.getText());
            assertTrue(changed.getTooltip().getText().contains("huella registrada"));
            return null;
        });
    }

    @Test
    void preservesUnknownModelOriginInOlderContext() throws Exception {
        Path state = directory.resolve("old-workflow.json");
        Path model = Files.writeString(directory.resolve("model.json"), "{}");
        TeacherWorkflowContext workflow = new TeacherWorkflowContext(state);
        workflow.recordGeneratedStatementModel(model);
        ObjectMapper mapper = new ObjectMapper();
        ObjectNode stored = (ObjectNode) mapper.readTree(state.toFile());
        stored.remove("statementModelLocal");
        mapper.writeValue(state.toFile(), stored);

        TeacherWorkflowContext restored = new TeacherWorkflowContext(state);
        restored.selectCodeFolder(Files.createDirectory(directory.resolve("source")));
        TeacherWorkflowContext reloaded = new TeacherWorkflowContext(state);
        onFx(() -> {
            TeacherContextSection section = new TeacherContextSection(reloaded);
            assertEquals("ORIGEN DESCONOCIDO",
                ((Label) section.lookup("#teacher-context-stage-statement-model-origin")).getText());
            return null;
        });
    }

    @Test
    void marksMissingPromptOnRestoreAndClearsWarningWhenItBecomesAvailable() throws Exception {
        Path state = directory.resolve("missing-prompt-workflow.json");
        Path prompt = Files.writeString(directory.resolve("missing-prompt.txt"), "instructions");
        TeacherWorkflowContext workflow = new TeacherWorkflowContext(state);
        workflow.selectPromptFile(prompt);
        String originalHash = workflow.getFileHash(prompt);
        Files.delete(prompt);
        TeacherWorkflowContext restored = new TeacherWorkflowContext(state);

        onFx(() -> {
            TeacherContextSection section = new TeacherContextSection(restored);
            Label unavailable = (Label) section.lookup("#teacher-context-model-prompt-unavailable");
            assertNotNull(unavailable);
            assertEquals("NO SE HA PODIDO CARGAR", unavailable.getText());
            assertSame(section.lookup("#teacher-context-model-prompt-file").getParent(), unavailable.getParent());
            assertTrue(unavailable.getTooltip().getText().contains("selecciona otro"));
            assertEquals("missing-prompt.txt",
                    ((Label) section.lookup("#teacher-context-model-prompt-file")).getText());
            assertEquals(originalHash, restored.getFileHash(prompt));
            assertNull(section.lookup("#teacher-context-model-prompt-changed"));
            assertTrue(((Button) section.lookup("#teacher-context-model-prompt-reveal")).isDisabled());

            Files.createDirectory(prompt);
            section.refresh();
            assertNotNull(section.lookup("#teacher-context-model-prompt-unavailable"));
            Files.delete(prompt);
            Files.writeString(prompt, "instructions");
            section.refresh();
            assertNull(section.lookup("#teacher-context-model-prompt-unavailable"));
            assertFalse(((Button) section.lookup("#teacher-context-model-prompt-reveal")).isDisabled());
            return null;
        });
    }

    @Test
    void marksRegisteredArtifactsThatCannotBeLoadedWhenRestoringContext() throws Exception {
        Path state = directory.resolve("missing-artifacts.json");
        Path pdf = Files.writeString(directory.resolve("statement.pdf"), "pdf");
        Path folder = Files.createDirectory(directory.resolve("java-source"));
        Path extracted = Files.writeString(directory.resolve("extracted.txt"), "text");
        Path filtered = Files.writeString(directory.resolve("filtered.txt"), "text");
        Path generated = Files.writeString(directory.resolve("generated.json"), "{}");
        Path confirmed = Files.writeString(directory.resolve("confirmed.json"), "{}");
        Path code = Files.writeString(directory.resolve("code.json"), "{}");
        Path report = Files.writeString(directory.resolve("report.json"), "{}");
        TeacherWorkflowContext workflow = new TeacherWorkflowContext(state);
        workflow.selectStatementPdf(pdf);
        workflow.selectCodeFolder(folder);
        workflow.recordExtractedText(extracted);
        workflow.recordFilteredText(filtered);
        workflow.recordGeneratedStatementModel(generated);
        workflow.recordConfirmedStatementModel(confirmed);
        workflow.recordCodeModel(code);
        workflow.recordValidationReport(report, ValidationStatus.READY_FOR_CRUD);
        var artifacts = java.util.Map.of(
                "statement-pdf", pdf, "code-folder", folder, "statement-extracted", extracted,
                "statement-filtered", filtered, "statement-model", generated,
                "statement-refined-model", confirmed, "code-model", code, "validation-report", report);
        for (Path artifact : artifacts.values()) {
            Files.delete(artifact);
        }
        TeacherWorkflowContext restored = new TeacherWorkflowContext(state);
        assertNull(restored.getStatementPdf());
        assertNull(restored.getSelectedCodeFolder());
        assertNull(restored.getGeneratedStatementModel());
        assertNull(restored.getValidationReport());

        onFx(() -> {
            TeacherContextSection section = new TeacherContextSection(restored);
            attach(section);
            for (var artifact : artifacts.entrySet()) {
                String prefix = "#teacher-context-stage-" + artifact.getKey();
                assertEquals(artifact.getValue().getFileName().toString(),
                        ((Label) section.lookup(prefix + "-file")).getText());
                Label unavailable = (Label) section.lookup(prefix + "-unavailable");
                assertEquals("NO SE HA PODIDO CARGAR", unavailable.getText());
                assertNotNull(unavailable.getBackground());
                VBox stage = (VBox) section.lookup(prefix);
                HBox header = (HBox) stage.getChildren().get(0);
                assertSame(header, unavailable.getParent());
                assertEquals(java.util.Set.of("statement-model", "validation-report").contains(artifact.getKey())
                        ? 4 : 3, stage.getChildren().size());
                assertEquals(header.getChildren().indexOf(section.lookup(prefix + "-hash")) + 1,
                        header.getChildren().indexOf(unavailable));
                assertFalse(section.lookup(prefix).getStyleClass().contains("workflow-context-stage-pending"));
                assertTrue(((Button) section.lookup(prefix + "-reveal")).isDisabled());
            }
            for (String id : java.util.List.of("code", "statement")) {
                assertEquals("NO SE HA PODIDO CARGAR", ((Label) section.lookup(
                        "#teacher-context-validation-input-" + id + "-file").getParent()
                        .lookup(".workflow-context-unavailable")).getText());
            }
            Files.createDirectory(pdf);
            Files.writeString(folder, "not a directory");
            section.refresh();
            assertNotNull(section.lookup("#teacher-context-stage-statement-pdf-unavailable"));
            assertNotNull(section.lookup("#teacher-context-stage-code-folder-unavailable"));
            Files.delete(pdf);
            Files.delete(folder);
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
    void marksMissingManualAndSecondaryArtifactsAfterReload() throws Exception {
        Path state = directory.resolve("missing-secondary.json");
        Path filtered = Files.writeString(directory.resolve("filtered-secondary.txt"), "text");
        Path text = Files.writeString(directory.resolve("manual-secondary.txt"), "text");
        Path generated = Files.writeString(directory.resolve("generated-secondary.json"), "{}");
        Path code = Files.writeString(directory.resolve("manual-code-secondary.json"), "{}");
        Path confirmed = Files.writeString(directory.resolve("confirmed-secondary.json"), "{}");
        Path reference = Files.writeString(directory.resolve("manual-reference-secondary.json"), "{}");
        TeacherWorkflowContext workflow = new TeacherWorkflowContext(state);
        workflow.recordFilteredText(filtered);
        workflow.selectStatementText(text);
        workflow.recordCodeModel(generated);
        workflow.selectJavaModel(code);
        workflow.recordConfirmedStatementModel(confirmed);
        workflow.selectInferredModel(reference);
        for (Path artifact : java.util.List.of(filtered, text, generated, code, confirmed, reference)) {
            Files.delete(artifact);
        }
        TeacherWorkflowContext restored = new TeacherWorkflowContext(state);
        onFx(() -> {
            TeacherContextSection section = new TeacherContextSection(restored);
            for (String id : java.util.List.of("statement-filtered", "code-model", "statement-refined-model")) {
                assertEquals("NO SE HA PODIDO CARGAR", ((Label) section.lookup(
                        "#teacher-context-stage-" + id + "-unavailable")).getText());
                assertEquals("NO SE HA PODIDO CARGAR", ((Label) section.lookup(
                        "#teacher-context-" + id + "-generated-unavailable")).getText());
            }
            return null;
        });
    }

    @Test
    void showsPromptBadgeAndEmptyStateWhenNoPromptIsSelected() throws Exception {
        TeacherWorkflowContext workflow = new TeacherWorkflowContext(directory.resolve("empty-workflow.json"));
        TeacherContextSection section = onFx(() -> {
            TeacherContextSection created = new TeacherContextSection(workflow);
            StackPane root = new StackPane(created);
            Scene scene = new Scene(root, 1200, 900);
            scene.getStylesheets().add(TeacherModelSectionsTest.class.getResource("/styles/app.css").toExternalForm());
            root.applyCss();
            root.layout();
            return created;
        });

        onFx(() -> {
            assertNull(section.lookup("#teacher-context-stage-statement-pdf-origin"));
            assertNull(section.lookup("#teacher-context-stage-code-folder-origin"));
            assertNull(section.lookup("#teacher-context-stage-validation-report-origin"));
            VBox inferredModelStage = (VBox) section.lookup("#teacher-context-stage-statement-model");
            Label stageTitle = (Label) inferredModelStage.lookup(".workflow-context-stage-title");
            assertEquals(Color.web("#75837d"), stageTitle.getTextFill());
            Label stageType = (Label) inferredModelStage.lookup(".workflow-context-stage-type");
            assertEquals(Color.web("#75837d"), stageType.getTextFill());
            assertEquals(Color.web("#e8eeeb"), stageType.getBackground().getFills().get(0).getFill());
                Label promptBadge = (Label) inferredModelStage.lookup("#teacher-context-model-prompt-badge");
                assertEquals("PROMPT", promptBadge.getText());
                assertEquals(Color.web("#75837d"), promptBadge.getTextFill());
            assertEquals("Sin prompt seleccionado",
                    ((Label) inferredModelStage.lookup("#teacher-context-model-prompt-file")).getText());
            assertNull(section.lookup("#teacher-context-model-prompt-unavailable"));
            assertTrue(section.lookupAll(".workflow-context-unavailable").isEmpty());
            Button revealPrompt = (Button) inferredModelStage.lookup("#teacher-context-model-prompt-reveal");
            assertFalse(revealPrompt.isVisible());
            assertFalse(revealPrompt.isManaged());
                VBox validationStage = (VBox) section.lookup("#teacher-context-stage-validation-report");
                assertEquals(Color.web("#75837d"), ((Label) validationStage.lookup(
                    "#teacher-context-validation-input-code-badge")).getTextFill());
                assertEquals(Color.web("#75837d"), ((Label) validationStage.lookup(
                    "#teacher-context-validation-input-statement-badge")).getTextFill());
            return null;
        });
    }

    @Test
    void validationRestoresLatestModelsFromWorkflowContext() throws Exception {
        Path statement = Files.writeString(directory.resolve("filtered.txt"), "statement");
        Path javaModel = Files.writeString(directory.resolve("java-model.json"), "{}");
        Path inferredModel = Files.writeString(directory.resolve("inferred-model-validated.json"), "{}");
        Path validationReport = Files.writeString(directory.resolve("validation-report.json"),
            "{\"valid\":true,\"readyForCrud\":true}");
        TeacherWorkflowContext workflow = new TeacherWorkflowContext(directory.resolve("workflow.json"));
        workflow.recordFilteredText(statement);
        workflow.recordCodeModel(javaModel);
        workflow.recordConfirmedStatementModel(inferredModel);
        workflow.recordValidationReport(validationReport, ValidationStatus.READY_FOR_CRUD);

        onFx(() -> {
            ModelFromStatementSection inference = new ModelFromStatementSection(workflow);
            attach(inference);
                assertEquals(statement.getParent().toString(),
                    ((Label) inference.lookup("#model-statement-source")).getText());
            assertEquals(inferredModel, workflow.getSuggestedInferredModel());

            ModelValidationSection section = new ModelValidationSection(workflow);
            attach(section);

            ModelJsonSelection source = (ModelJsonSelection) section.lookup("#model-validation-java");
            ModelJsonSelection inferred = (ModelJsonSelection) section.lookup("#model-validation-statement");
            assertEquals(javaModel, source.getSelectedFile());
            assertEquals(inferredModel, inferred.getSelectedFile());
            assertEquals(validationReport, workflow.getValidationReport());
            assertEquals(ValidationStatus.PROVENANCE_UNVERIFIED, workflow.getValidationStatus());
            assertFalse(button(section, "model-validation-run").isDisabled());
                assertNotNull(section.lookup("#model-validation-result-view"));
                assertEquals(validationReport.getFileName().toString(),
                    ((Label) section.lookup("#model-validation-output-name")).getText());
                assertEquals(validationReport.getParent().toString(),
                    ((Label) section.lookup("#model-validation-output-path")).getText());
                assertTrue(button(section, "model-validation-step-result").getPseudoClassStates()
                    .contains(PseudoClass.getPseudoClass("completed")));
                assertFalse(button(section, "model-validation-step-result").isDisabled());
                    assertTrue(section.lookup("#model-validation-result-view").isVisible());
            return null;
        });
    }

    @Test
    void expandsModelJsonPreviewToFillAvailableVerticalSpace() throws Exception {
        Path model = Files.writeString(directory.resolve("model.json"), "{\"root\":{\"value\":\"model\"}}");

        onFx(() -> {
            ModelValidationSection section = new ModelValidationSection(owner -> model.toFile());
            StackPane root = new StackPane(section);
            new Scene(root, 1200, 800);
            root.resize(1200, 800);
            root.applyCss();
            root.layout();
            button(section, "model-validation-java-select").fire();
            root.layout();

            StackPane panelHost = (StackPane) section.getChildren().get(2);
            VBox panel = (VBox) panelHost.getChildren().get(0);
            ModelJsonSelection selection = (ModelJsonSelection) section.lookup("#model-validation-java");
            VBox preview = (VBox) selection.lookup("#model-validation-java-preview");
            var editor = selection.lookup(".json-editor");
            assertTrue(panelHost.getHeight() > 500);
            assertEquals(panelHost.getHeight(), panel.getHeight(), 1);
            assertTrue(preview.getHeight() > 300);
            assertTrue(editor.getBoundsInParent().getHeight() > 300);
            return null;
        });
    }

    private static void attach(Node section) {
        StackPane root = new StackPane(section);
        Scene scene = new Scene(root, 1200, 800);
        scene.getStylesheets().add(TeacherModelSectionsTest.class.getResource("/styles/app.css").toExternalForm());
        root.applyCss();
        root.layout();
    }

    private static Button button(Node root, String id) {
        return (Button) root.lookup("#" + id);
    }

    private static Button navigation(Node root, String text) {
        return root.lookupAll(".sidebar-navigation-button").stream()
                .map(Button.class::cast).filter(button -> text.equals(button.getText())).findFirst().orElseThrow();
    }

    private static <T> T onFx(Callable<T> action) throws Exception {
        CompletableFuture<T> result = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                result.complete(action.call());
            } catch (Throwable error) {
                result.completeExceptionally(error);
            }
        });
        return result.get(10, TimeUnit.SECONDS);
    }
}