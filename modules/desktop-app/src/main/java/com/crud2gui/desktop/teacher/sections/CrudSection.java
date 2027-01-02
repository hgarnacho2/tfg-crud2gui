package com.crud2gui.desktop.teacher.sections;

import com.crud2gui.common.path.OutputDirectoryResolver;
import com.crud2gui.crud.runtime.CrudRuntime;
import com.crud2gui.crud.runtime.LocalCrudRuntime;
import com.crud2gui.desktop.crud.CrudSimulationView;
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
import javafx.scene.layout.HBox;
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
import java.util.Set;
import java.util.stream.Collectors;

/** Sección CRUD: revisión del modelo Java validado y simulación con el código del alumno. */
public class CrudSection extends Section {
    /** Lector y escritor de los informes y las revisiones. */
    private static final ObjectMapper JSON = new ObjectMapper();
    /** Contexto de trabajo del usuario; {@code null} si la sección no tiene ninguno. */
    private final WorkflowContext workflow;
    /** Carpeta donde se guardan las revisiones. */
    private final Path outputDirectory;
    /** Mensaje que explica por qué no se puede revisar el modelo. */
    private final Label gate = UiComponents.statusLabel("crud-validation-gate");
    /** Estado de la revisión y de su guardado. */
    private final Label status = UiComponents.statusLabel("crud-review-status");
    /** Panel del paso de revisión. */
    private final VBox content = new VBox(16);
    /** Confirmaciones del informe con su selector. */
    private final List<Choice> choices = new ArrayList<>();
    /** Informe de validación cargado; {@code null} si no hay ninguno. */
    private Path reportPath;
    /** Huella del informe en el momento de cargarlo. */
    private String reportHash;
    /** Botón de guardado; {@code null} mientras no haya un modelo cargado. */
    private Button save;
    /** Panel del paso de simulación. */
    private final VBox simulation = new VBox(12);
    /** Botones de los dos pasos. */
    private final List<Button> steps;
    /** Modelo Java en revisión. */
    private ProjectModel model;
    /** Clase gestora detectada, usada si no se elige otra. */
    private String detectedManager;
    /** Ejecutor de la simulación abierta; {@code null} si no hay ninguna. */
    private CrudRuntime runtime;
    /** Identifica las entradas de la simulación, para reiniciarla solo si cambian. */
    private String simulationKey;

    /** Crea la sección sin contexto de trabajo. */
    public CrudSection() {
        this(null);
    }

    /**
     * Crea la sección, con las revisiones en {@code data/10-model-crud-review}.
     *
     * @param workflow contexto de trabajo del usuario; puede ser {@code null}
     */
    public CrudSection(WorkflowContext workflow) {
        this(workflow, OutputDirectoryResolver.resolve(Path.of(System.getProperty("user.dir")),
                root -> Files.isDirectory(root.resolve("modules").resolve("desktop-app")),
                Path.of("data", "10-model-crud-review"), null));
    }

    /**
     * Crea la sección indicando la carpeta de las revisiones.
     *
     * @param workflow contexto de trabajo del usuario; puede ser {@code null}
     * @param outputDirectory carpeta donde guardar las revisiones
     */
    CrudSection(WorkflowContext workflow, Path outputDirectory) {
        super("CRUD", "CRUD", "Revisa el modelo validado y confirma las decisiones necesarias.");
        this.workflow = workflow;
        this.outputDirectory = Objects.requireNonNull(outputDirectory).toAbsolutePath().normalize();
        Button step = UiComponents.stepButton(0, "REVISAR MODELO CRUD", "Diagrama y decisiones", ignored -> { });
        step.setId("crud-step-review");
        step.setMaxWidth(Region.USE_PREF_SIZE);
        step.setOnAction(event -> showStep(0));
        Button simulate = UiComponents.stepButton(1, "SIMULAR CRUD", "Crear y manipular objetos", ignored -> { });
        simulate.setId("crud-step-simulation");
        simulate.setMaxWidth(Region.USE_PREF_SIZE);
        simulate.setOnAction(event -> openSimulation());
        steps = List.of(step, simulate);
        content.setId("crud-review-content");
        simulation.setId("crud-simulation-content");
        getChildren().addAll(new HBox(12, step, simulate), gate, content, simulation);
        showStep(0);
        refresh();
    }

    /**
     * Muestra el panel de un paso y oculta el otro.
     *
     * @param index 0 para la revisión, 1 para la simulación
     */
    private void showStep(int index) {
        showStepPanels(List.of(content, simulation), steps, index);
    }

    /** Habilita la simulación solo con un modelo cargado y listo para CRUD. */
    private void updateSteps() {
        ValidationStatus validation = workflow == null ? null : workflow.getValidationStatus();
        steps.get(1).setDisable(model == null || validation != ValidationStatus.READY_FOR_CRUD
                && validation != ValidationStatus.CRUD_REVIEW_COMPLETE);
    }

    /** Compila el código del alumno y abre el explorador; reutiliza la simulación si nada ha cambiado. */
    private void openSimulation() {
        refresh();
        if (steps.get(1).isDisabled()) {
            return;
        }
        showStep(1);
        Set<String> compositions = reviewedRelations().stream()
                .filter(relation -> relation.kind() == RelationKind.COMPOSITION && relation.via() != null)
                .map(relation -> relation.from().replace('$', '.') + "#" + relation.via())
                .collect(Collectors.toSet());
        String manager = reviewedManager();
        String key = reportHash + compositions + manager;
        if (!key.equals(simulationKey)) {
            startSimulation(key, compositions, manager);
        }
    }

    /**
     * Cierra la simulación anterior y compila el código en segundo plano.
     *
     * @param key identificador de las entradas; descarta cargas que hayan quedado obsoletas
     * @param compositions atributos de composición, como {@code paquete.Clase#atributo}
     * @param manager identificador de la clase gestora; puede ser {@code null}
     */
    private void startSimulation(String key, Set<String> compositions, String manager) {
        closeSimulation();
        simulationKey = key;
        Path sources = workflow.getSelectedCodeFolder();
        ProjectModel reviewed = model;
        simulation.getChildren().setAll(UiComponents.mutedText("Compilando el código…"));
        runTask(() -> new LocalCrudRuntime(sources, compositions), loaded -> {
            if (!key.equals(simulationKey)) {
                loaded.close();
                return;
            }
            runtime = loaded;
            Button restart = UiComponents.actionButton("Reiniciar simulación", List.of("statement-select"),
                    () -> startSimulation(key, compositions, manager));
            restart.setId("crud-restart");
            simulation.getChildren().setAll(restart, new CrudSimulationView(loaded, reviewed, manager));
        }, failure -> {
            simulationKey = null;
            Label error = UiComponents.label("No se puede iniciar la simulación: " + failure.getMessage(),
                    List.of("model-validation-finding-message"));
            error.setId("crud-simulation-error");
            error.setWrapText(true);
            simulation.getChildren().setAll(error);
        }, () -> { });
    }

    /** Libera el ejecutor y vacía el panel de simulación. */
    private void closeSimulation() {
        if (runtime != null) {
            runtime.close();
            runtime = null;
        }
        simulationKey = null;
        simulation.getChildren().clear();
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
        model = null;
        closeSimulation();
        showStep(0);
        updateSteps();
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
            this.model = model;
            detectedManager = diagram.getManagerTypeId();
            choices.forEach(choice -> choice.selector().valueProperty().addListener(
                    (observable, previous, current) -> showDecisions(diagram)));
            save = UiComponents.actionButton("Guardar revisión", List.of("statement-select"), this::save);
            save.setId("crud-save-review");
            status.setText("");
            content.getChildren().addAll(save, status);
            restore();
            updateSave();
            updateSteps();
        } catch (IOException | RuntimeException exception) {
            logger.warn("CRUD_REVIEW_LOAD_ERROR | No se pudo cargar la revisión.", exception);
            content.getChildren().clear();
            model = null;
            updateSteps();
            showStatus(gate, "No se puede cargar el modelo validado: " + exception.getMessage()
                    + ". Vuelve a extraer y validar.", true);
        }
    }

    /**
     * Crea la tarjeta con el nombre y la carpeta del modelo.
     *
     * @param modelPath fichero JSON del modelo Java
     * @return tarjeta lista para mostrar
     */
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

    /**
     * Añade un selector por cada confirmación pendiente; las de tipo desconocido quedan
     * deshabilitadas e impiden guardar.
     *
     * @param confirmations lista {@code crudConfirmations} del informe
     * @param model modelo Java, del que salen las posibles clases gestoras
     * @throws IOException si una confirmación está incompleta o no tiene opciones válidas
     */
    private void addConfirmations(JsonNode confirmations, ProjectModel model) throws IOException {
        if (confirmations.isEmpty()) {
            content.getChildren().add(UiComponents.mutedText("No hay cuestiones pendientes de confirmar."));
            return;
        }
        int index = 0;
        for (JsonNode confirmation : confirmations) {
            String type = confirmation.path("type").asText();
            String description;
            String explanation = null;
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
                explanation = relationshipExplanation(confirmation, options);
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
            VBox confirmationCard = new VBox(8, label);
            if (explanation != null) {
                Label explanationLabel = UiComponents.label(explanation,
                        List.of("crud-confirmation-explanation", "text-muted"));
                explanationLabel.setId("crud-confirmation-" + index + "-explanation");
                explanationLabel.setWrapText(true);
                explanationLabel.setMaxWidth(Double.MAX_VALUE);
                confirmationCard.getChildren().add(explanationLabel);
            }
            confirmationCard.getChildren().add(selector);
            content.getChildren().add(UiComponents.surface(confirmationCard));
            index++;
        }
    }

    private static String relationshipExplanation(JsonNode confirmation, List<String> options) {
        String expected = confirmation.path("expectedKind").asText();
        String inferred = confirmation.path("inferredKind").asText();
        StringBuilder explanation = new StringBuilder("El enunciado indica ")
                .append(optionName(expected))
                .append(", pero el código se ha inferido como ")
                .append(optionName(inferred))
                .append(". Esta diferencia importa porque define la propiedad y el ciclo de vida de los objetos relacionados.");
        for (String option : options) {
            explanation.append("\n")
                    .append(optionName(option))
                    .append(": ")
                    .append(relationshipEffect(option));
        }
        explanation.append("\nLa elección se reflejará en el diagrama y determinará el alcance del borrado en cascada en la simulación CRUD. Elige la semántica que corresponda al dominio.");
        return explanation.toString();
    }

    private static String relationshipEffect(String kind) {
        return switch (kind) {
            case "ASSOCIATION" -> "solo establece un vínculo: borrar un extremo no elimina en cascada el objeto del otro.";
            case "COMPOSITION" -> "expresa propiedad fuerte: al borrar el objeto contenedor, también se eliminan sus partes; referencias externas pueden impedirlo.";
            case "AGGREGATION" -> "es una relación todo-parte débil: las partes conservan su independencia y no se eliminan al borrar el todo.";
            default -> "";
        };
    }

    /** Refleja en el diagrama las decisiones elegidas, sin modificar el archivo del modelo. */
    private void showDecisions(ClassDiagramView diagram) {
        diagram.updateModel(new ProjectModel(model.schemaVersion(), model.expectedManagerId(), model.source(),
                model.types(), reviewedRelations(), model.analysis()), reviewedManager());
    }

    /**
     * Aplica los tipos de relación elegidos a las relaciones del modelo.
     *
     * @return copia de las relaciones con las decisiones aplicadas
     */
    private List<Relation> reviewedRelations() {
        List<Relation> relations = new ArrayList<>(model.relations());
        for (Choice choice : choices) {
            String selected = choice.selector().getValue();
            JsonNode confirmation = choice.confirmation();
            if (selected != null && "RELATIONSHIP_KIND".equals(confirmation.path("type").asText())) {
                relations.replaceAll(relation -> matches(relation, confirmation)
                        ? new Relation(RelationKind.valueOf(selected), relation.from(), relation.to(),
                                relation.via(), relation.multiplicity(), relation.confidence(), relation.evidence())
                        : relation);
            }
        }
        return relations;
    }

    /**
     * Obtiene la clase gestora que se usará.
     *
     * @return la elegida en la revisión o, si no hay elección, la detectada
     */
    private String reviewedManager() {
        return choices.stream()
                .filter(choice -> "MANAGER_SELECTION".equals(choice.confirmation().path("type").asText()))
                .map(choice -> choice.selector().getValue())
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(detectedManager);
    }

    /**
     * Comprueba si una confirmación se refiere a una relación, comparando nombres simples.
     *
     * @param relation relación del modelo
     * @param confirmation confirmación del informe
     * @return {@code true} si coinciden origen, destino y atributo
     */
    private static boolean matches(Relation relation, JsonNode confirmation) {
        return simpleName(relation.from()).equals(simpleName(confirmation.path("from").asText()))
                && simpleName(relation.to()).equals(simpleName(confirmation.path("to").asText()))
                && confirmation.path("via").asText().equals(relation.via());
    }

    /**
     * Quita el paquete y la clase contenedora de un identificador.
     *
     * @param id identificador de un tipo; puede ser {@code null}
     * @return nombre simple, o cadena vacía
     */
    private static String simpleName(String id) {
        return id == null ? "" : id.substring(Math.max(id.lastIndexOf('.'), id.lastIndexOf('$')) + 1);
    }

    /**
     * Traduce un tipo de relación para mostrarlo.
     *
     * @param value nombre del tipo de relación u otra opción
     * @return nombre en español, o el mismo valor si no es un tipo de relación
     */
    private static String optionName(String value) {
        return switch (value) {
            case "ASSOCIATION" -> "Asociación";
            case "COMPOSITION" -> "Composición";
            case "AGGREGATION" -> "Agregación";
            default -> value;
        };
    }

    /**
     * Indica si un estado de validación permite revisar el modelo.
     *
     * @param validation estado de la validación
     * @return {@code true} si está listo, pendiente de revisión o ya revisado
     */
    private static boolean canReview(ValidationStatus validation) {
        return validation == ValidationStatus.READY_FOR_CRUD || validation == ValidationStatus.PENDING_REVIEW
                || validation == ValidationStatus.CRUD_REVIEW_COMPLETE;
    }

    /**
     * Recupera la última revisión guardada si no ha cambiado y corresponde al informe actual.
     *
     * @throws IOException si no se puede acceder al contexto o a la revisión
     */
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

    /**
     * Compara la huella de una revisión con la registrada y avisa si no coinciden.
     *
     * @param file fichero de la revisión
     * @return {@code true} si coinciden
     * @throws IOException si no se puede leer el fichero
     */
    private boolean hasExpectedReviewHash(Path file) throws IOException {
        String expected = workflow.getFileHash(file);
        if (expected == null || !expected.equals(WorkflowFileHashes.calculate(file))) {
            showStatus(status, "La revisión registrada ha cambiado o no tiene huella; no se ha cargado. "
                    + "Puedes guardar una nueva.", true);
            return false;
        }
        return true;
    }

    /**
     * Genera la ruta de una revisión nueva a partir del nombre del informe.
     *
     * @return ruta que no sobrescribe revisiones anteriores
     */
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

    /** Habilita el guardado solo cuando todas las decisiones tienen valor. */
    private void updateSave() {
        if (save != null) {
            save.setDisable(choices.stream().anyMatch(choice -> choice.selector().getValue() == null));
        }
    }

    /**
     * Guarda las decisiones en un fichero nuevo y lo registra en el contexto, comprobando antes y
     * después de escribir que la validación no haya cambiado. Los errores se muestran en pantalla.
     */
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
            updateSteps();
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

    /**
     * Confirmación pendiente y el control donde se decide.
     *
     * @param confirmation confirmación tal como figura en el informe
     * @param selector desplegable con las opciones
     */
    private record Choice(JsonNode confirmation, ComboBox<String> selector) { }
}
