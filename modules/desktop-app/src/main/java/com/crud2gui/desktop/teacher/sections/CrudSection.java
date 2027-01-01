package com.crud2gui.desktop.teacher.sections;

import com.crud2gui.common.path.OutputDirectoryResolver;
import com.crud2gui.desktop.ui.ClassDiagramView;
import com.crud2gui.desktop.ui.Section;
import com.crud2gui.desktop.ui.UiComponents;
import com.crud2gui.desktop.workflow.ValidationStatus;
import com.crud2gui.desktop.workflow.WorkflowContext;
import com.crud2gui.desktop.workflow.WorkflowFileHashes;
import com.crud2gui.model.ModelIO;
import com.crud2gui.model.ProjectModel;
import com.crud2gui.model.ProjectModelSchema;
import com.crud2gui.model.Relation;
import com.crud2gui.model.RelationKind;
import com.crud2gui.model.TypeKind;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Primer paso del CRUD: revisión del modelo Java validado y sus decisiones pendientes. */
public class CrudSection extends Section {
    private static final ObjectMapper JSON = new ObjectMapper();
    private final WorkflowContext workflow;
    private final Path outputDirectory;
    private final Label gate = UiComponents.statusLabel("crud-validation-gate");
    private final Label status = UiComponents.statusLabel("crud-review-status");
    private final VBox content = new VBox(16);
    private final List<Choice> choices = new ArrayList<>();
    private Path reportPath;
    private String reportHash;
    private Button save;

    public CrudSection() {
        this(null);
    }

    public CrudSection(WorkflowContext workflow) {
        this(workflow, OutputDirectoryResolver.resolve(Path.of(System.getProperty("user.dir")),
                root -> Files.isDirectory(root.resolve("modules").resolve("desktop-app")),
                Path.of("data", "10-model-crud-review"), null));
    }

    CrudSection(WorkflowContext workflow, Path outputDirectory) {
        super("CRUD", "CRUD", "Revisa el modelo validado y confirma las decisiones necesarias.");
        this.workflow = workflow;
        this.outputDirectory = Objects.requireNonNull(outputDirectory).toAbsolutePath().normalize();
        Button step = UiComponents.stepButton(0, "REVISAR MODELO CRUD", "Diagrama y decisiones", ignored -> { });
        step.setId("crud-step-review");
        step.pseudoClassStateChanged(SELECTED, true);
        step.setMaxWidth(Region.USE_PREF_SIZE);
        content.setId("crud-review-content");
        getChildren().addAll(step, gate, content);
        refresh();
    }

    /** Vuelve a verificar el informe y su procedencia al entrar en la sección. */
    public final void refresh() {
        if (reportPath != null && workflow != null && canReview(workflow.getValidationStatus())
                && reportPath.equals(workflow.getValidationReport())
                && workflow.hasCurrentValidationProvenance()) {
            try {
                if (reportHash.equals(WorkflowFileHashes.calculate(reportPath))) {
                    return;
                }
            } catch (IOException exception) {
                logger.warn("CRUD_REVIEW_REFRESH_ERROR | No se pudo comprobar el informe.", exception);
            }
        }
        content.getChildren().clear();
        choices.clear();
        reportPath = null;
        reportHash = null;
        save = null;
        ValidationStatus validation = workflow == null ? ValidationStatus.NOT_VALIDATED
                : workflow.getValidationStatus();
        if (!canReview(validation)) {
            showStatus(gate, validation == ValidationStatus.PROVENANCE_UNVERIFIED
                    ? "No se puede comprobar que la validación corresponda al código y modelos actuales. "
                        + "Vuelve a extraer el modelo Java y a validarlo."
                    : "Primero debes disponer de un modelo Java validado que satisfaga los requisitos del enunciado.",
                    true);
            return;
        }
        try {
            Path modelPath = workflow.getSelectedJavaModel();
            Path currentReport = workflow.getValidationReport();
            if (modelPath == null || currentReport == null || workflow.getSelectedCodeFolder() == null
                    || !workflow.hasCurrentValidationProvenance()) {
                throw new IOException("No se puede verificar la procedencia de la validación.");
            }
            String hash = WorkflowFileHashes.calculate(currentReport);
            JsonNode report = JSON.readTree(currentReport.toFile());
            if (report == null || !report.isObject() || !report.path("valid").isBoolean()
                    || !report.path("valid").booleanValue() || !report.path("crudConfirmations").isArray()) {
                throw new IOException("El informe no contiene una validación válida y sus confirmaciones.");
            }
            String modelJson = Files.readString(modelPath, StandardCharsets.UTF_8);
            ProjectModelSchema.validate(modelJson);
            ProjectModel model = ModelIO.fromJson(modelJson);
            if (!hash.equals(WorkflowFileHashes.calculate(currentReport))
                    || !workflow.hasCurrentValidationProvenance()) {
                throw new IOException("Los archivos cambiaron mientras se cargaba la validación.");
            }
            reportPath = currentReport;
            reportHash = hash;
            showStatus(gate, "", false);
            content.getChildren().add(modelCard(modelPath));
            ClassDiagramView diagram = new ClassDiagramView();
            diagram.setId("crud-class-diagram");
            diagram.setModel(model);
            ScrollPane diagramScroll = new ScrollPane(diagram);
            diagramScroll.setId("crud-diagram-scroll");
            diagramScroll.setFitToHeight(false);
            diagramScroll.setPannable(true);
            diagramScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            diagramScroll.prefViewportHeightProperty().bind(diagram.prefHeightProperty());
            diagramScroll.setMinHeight(Region.USE_PREF_SIZE);
            diagramScroll.setMaxHeight(Region.USE_PREF_SIZE);
            content.getChildren().addAll(UiComponents.label("Diagrama del modelo Java", List.of("validation-block-title")),
                    diagramScroll, diagram.relationshipLegend(),
                    UiComponents.label("Cuestiones pendientes de confirmar", List.of("validation-block-title")));
            addConfirmations(report.path("crudConfirmations"), model);
            String detectedManager = diagram.getManagerTypeId();
            choices.forEach(choice -> choice.selector().valueProperty().addListener(
                    (observable, previous, current) -> showDecisions(diagram, model, detectedManager)));
            save = UiComponents.actionButton("Guardar revisión", List.of("statement-select"), this::save);
            save.setId("crud-save-review");
            status.setText("");
            content.getChildren().addAll(save, status);
            restore();
            updateSave();
        } catch (IOException | RuntimeException exception) {
            logger.warn("CRUD_REVIEW_LOAD_ERROR | No se pudo cargar la revisión.", exception);
            content.getChildren().clear();
            showStatus(gate, "No se puede cargar el modelo validado: " + exception.getMessage()
                    + ". Vuelve a extraer y validar.", true);
        }
    }

    private static VBox modelCard(Path modelPath) {
        Label filename = UiComponents.labelWithGraphic(modelPath.getFileName().toString(),
                List.of("statement-file-name"),
                UiComponents.label("JSON", List.of("statement-file-badge")), 12);
        filename.setId("crud-model-filename");
        filename.setWrapText(true);
        Label folder = UiComponents.label(modelPath.toAbsolutePath().getParent().toString(),
                List.of("statement-file-path"));
        folder.setId("crud-model-path");
        folder.setWrapText(true);
        VBox card = UiComponents.vBox(List.of("statement-file-card"), filename, folder);
        card.pseudoClassStateChanged(SELECTED, true);
        return card;
    }

    private void addConfirmations(JsonNode confirmations, ProjectModel model) throws IOException {
        if (confirmations.isEmpty()) {
            content.getChildren().add(UiComponents.mutedText("No hay cuestiones pendientes de confirmar."));
            return;
        }
        int index = 0;
        for (JsonNode confirmation : confirmations) {
            String type = confirmation.path("type").asText();
            String description;
            List<String> options = new ArrayList<>();
            if ("RELATIONSHIP_KIND".equals(type)) {
                String from = confirmation.path("from").asText();
                String to = confirmation.path("to").asText();
                String via = confirmation.path("via").asText();
                if (from.isBlank() || to.isBlank() || via.isBlank() || !confirmation.path("options").isArray()) {
                    throw new IOException("La confirmación de relación está incompleta.");
                }
                description = from + " → " + to + " · atributo " + via + " (enunciado: "
                        + optionName(confirmation.path("expectedKind").asText()) + "; código: "
                        + optionName(confirmation.path("inferredKind").asText()) + ")";
                for (JsonNode option : confirmation.path("options")) {
                    String value = option.asText();
                    if (List.of("ASSOCIATION", "COMPOSITION", "AGGREGATION").contains(value)
                            && !options.contains(value)) {
                        options.add(value);
                    }
                }
            } else if ("MANAGER_SELECTION".equals(type)) {
                description = "Selecciona la clase gestora que utilizará el CRUD. Enunciado: "
                        + confirmation.path("expectedManagerId").asText("sin especificar")
                        + "; código: " + confirmation.path("selectedManager").path("id").asText("sin detectar");
                model.types().stream().filter(typeInfo -> typeInfo.kind() == TypeKind.CLASS)
                        .map(typeInfo -> typeInfo.id()).filter(Objects::nonNull).distinct().forEach(options::add);
            } else {
                description = "Esta confirmación requiere una revisión que todavía no está implementada: "
                        + (type.isBlank() ? "(sin tipo)" : type) + ". " + confirmation;
                Label unsupported = UiComponents.label(description, List.of("model-validation-finding-message"));
                unsupported.setWrapText(true);
                ComboBox<String> unavailable = new ComboBox<>();
                unavailable.setDisable(true);
                unavailable.setPromptText("Confirmación no compatible");
                unavailable.setId("crud-confirmation-" + index);
                choices.add(new Choice(confirmation.deepCopy(), unavailable));
                content.getChildren().add(UiComponents.surface(new VBox(8, unsupported, unavailable)));
                index++;
                continue;
            }
            if (options.isEmpty()) {
                throw new IOException("No hay opciones válidas para la confirmación: " + description);
            }
            Label label = UiComponents.label(description,
                    List.of("model-validation-finding-message", "model-validation-pending-badge"));
            label.setWrapText(true);
            ComboBox<String> selector = new ComboBox<>();
            selector.setId("crud-confirmation-" + index);
            selector.setPromptText("Selecciona una opción");
            selector.getItems().addAll(options);
            selector.setConverter(new StringConverter<>() {
                @Override public String toString(String value) { return value == null ? "" : optionName(value); }
                @Override public String fromString(String value) { return value; }
            });
            selector.valueProperty().addListener((observable, previous, current) -> {
                showStatus(status, "Hay cambios sin guardar.", false);
                updateSave();
            });
            choices.add(new Choice(confirmation.deepCopy(), selector));
            content.getChildren().add(UiComponents.surface(new VBox(8, label, selector)));
            index++;
        }
    }

    /** Refleja en el diagrama las decisiones elegidas, sin modificar el archivo del modelo. */
    private void showDecisions(ClassDiagramView diagram, ProjectModel model, String detectedManager) {
        List<Relation> relations = new ArrayList<>(model.relations());
        String manager = detectedManager;
        for (Choice choice : choices) {
            String selected = choice.selector().getValue();
            if (selected == null) {
                continue;
            }
            JsonNode confirmation = choice.confirmation();
            if ("MANAGER_SELECTION".equals(confirmation.path("type").asText())) {
                manager = selected;
            } else if ("RELATIONSHIP_KIND".equals(confirmation.path("type").asText())) {
                relations.replaceAll(relation -> matches(relation, confirmation)
                        ? new Relation(RelationKind.valueOf(selected), relation.from(), relation.to(),
                                relation.via(), relation.multiplicity(), relation.confidence(), relation.evidence())
                        : relation);
            }
        }
        diagram.updateModel(new ProjectModel(model.schemaVersion(), model.expectedManagerId(), model.source(),
                model.types(), relations, model.analysis()), manager);
    }

    private static boolean matches(Relation relation, JsonNode confirmation) {
        return simpleName(relation.from()).equals(simpleName(confirmation.path("from").asText()))
                && simpleName(relation.to()).equals(simpleName(confirmation.path("to").asText()))
                && confirmation.path("via").asText().equals(relation.via());
    }

    private static String simpleName(String id) {
        return id == null ? "" : id.substring(Math.max(id.lastIndexOf('.'), id.lastIndexOf('$')) + 1);
    }

    private static String optionName(String value) {
        return switch (value) {
            case "ASSOCIATION" -> "Asociación";
            case "COMPOSITION" -> "Composición";
            case "AGGREGATION" -> "Agregación";
            default -> value;
        };
    }

    private static boolean canReview(ValidationStatus validation) {
        return validation == ValidationStatus.READY_FOR_CRUD || validation == ValidationStatus.PENDING_REVIEW
                || validation == ValidationStatus.CRUD_REVIEW_COMPLETE;
    }

    private void restore() throws IOException {
        Path file = workflow.getRecordedCrudReview();
        if (file == null) {
            return;
        }
        if (!Files.isRegularFile(file) || !Files.isReadable(file)) {
            showStatus(status, "La revisión registrada no está disponible. Puedes guardar una nueva.", true);
            return;
        }
        JsonNode stored;
        try {
            if (!hasExpectedReviewHash(file)) {
                return;
            }
            stored = JSON.readTree(file.toFile());
            if (!hasExpectedReviewHash(file)) {
                return;
            }
        } catch (IOException exception) {
            logger.warn("CRUD_REVIEW_READ_ERROR | No se pudo leer la revisión {}.", file, exception);
            showStatus(status, "No se pudo leer la revisión registrada. Puedes guardar una nueva.", true);
            return;
        }
        if (stored == null || !reportHash.equals(stored.path("reportHash").asText())
                || !workflow.getReviewScope().equals(stored.path("context").asText())
                || !stored.path("decisions").isArray() || stored.path("decisions").size() != choices.size()) {
            showStatus(status, "La revisión guardada no corresponde al informe o contexto actual. "
                    + "Puedes guardar una nueva.", true);
            return;
        }
        for (int i = 0; i < choices.size(); i++) {
            JsonNode decision = stored.path("decisions").get(i);
            Choice choice = choices.get(i);
            String selected = decision.path("selected").asText();
            if (!choice.confirmation().equals(decision.path("confirmation"))
                    || !choice.selector().getItems().contains(selected)) {
                showStatus(status, "La revisión guardada contiene una decisión incompatible. "
                        + "Puedes guardar una nueva.", true);
                return;
            }
        }
        for (int i = 0; i < choices.size(); i++) {
            choices.get(i).selector().setValue(stored.path("decisions").get(i).path("selected").asText());
        }
        showStatus(status, "Revisión recuperada: " + file, false);
    }

    private boolean hasExpectedReviewHash(Path file) throws IOException {
        String expected = workflow.getFileHash(file);
        if (expected == null || !expected.equals(WorkflowFileHashes.calculate(file))) {
            showStatus(status, "La revisión registrada ha cambiado o no tiene huella; no se ha cargado. "
                    + "Puedes guardar una nueva.", true);
            return false;
        }
        return true;
    }

    private Path nextReviewPath() {
        String reportName = reportPath.getFileName().toString();
        int extension = reportName.lastIndexOf('.');
        String name = extension > 0 ? reportName.substring(0, extension) : reportName;
        if (!name.startsWith("modelo-")) {
            name = "modelo-" + name;
        }
        if (!name.matches(".*-revisado(?:_\\d+)?$")) {
            name += "-revisado";
        }
        return uniqueOutputPath(outputDirectory.resolve(name + "-crud.json"));
    }

    private void updateSave() {
        if (save != null) {
            save.setDisable(choices.stream().anyMatch(choice -> choice.selector().getValue() == null));
        }
    }

    private void save() {
        Path temporary = null;
        Path saved = null;
        try {
            if (!canReview(workflow.getValidationStatus())
                    || !reportPath.equals(workflow.getValidationReport())
                    || !reportHash.equals(WorkflowFileHashes.calculate(reportPath))
                    || !workflow.hasCurrentValidationProvenance()) {
                throw new IOException("La validación o sus entradas han cambiado. Vuelve a validar.");
            }
            ObjectNode review = JSON.createObjectNode();
            review.put("version", 1);
            review.put("context", workflow.getReviewScope());
            review.put("validationReport", reportPath.toString());
            review.put("reportHash", reportHash);
            review.put("javaModel", workflow.getSelectedJavaModel().toString());
            var decisions = review.putArray("decisions");
            for (Choice choice : choices) {
                String value = choice.selector().getValue();
                if (value == null || !choice.selector().getItems().contains(value)) {
                    throw new IOException("Confirma todas las decisiones antes de guardar.");
                }
                ObjectNode decision = decisions.addObject();
                decision.set("confirmation", choice.confirmation());
                decision.put("selected", value);
            }
            Files.createDirectories(outputDirectory);
            temporary = Files.createTempFile(outputDirectory, "review-", ".tmp");
            JSON.writerWithDefaultPrettyPrinter().writeValue(temporary.toFile(), review);
            if (!canReview(workflow.getValidationStatus())
                    || !reportPath.equals(workflow.getValidationReport())
                    || !reportHash.equals(WorkflowFileHashes.calculate(reportPath))
                    || !workflow.hasCurrentValidationProvenance()) {
                throw new IOException("La validación o sus entradas cambiaron durante el guardado.");
            }
            Path target = nextReviewPath();
            Files.move(temporary, target);
            saved = target;
            workflow.recordCrudReview(saved);
            showStatus(status, "Revisión guardada: " + saved, false);
        } catch (IOException | RuntimeException exception) {
            logger.error("CRUD_REVIEW_SAVE_ERROR | No se pudo guardar la revisión.", exception);
            showStatus(status, saved == null ? "No se pudo guardar la revisión: " + exception.getMessage()
                    : "El archivo se guardó en " + saved + ", pero no se pudo registrar en el contexto: "
                            + exception.getMessage(), true);
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException exception) {
                    logger.warn("CRUD_REVIEW_TEMP_CLEANUP_ERROR | No se pudo borrar {}", temporary, exception);
                }
            }
        }
    }

    private record Choice(JsonNode confirmation, ComboBox<String> selector) { }
}
