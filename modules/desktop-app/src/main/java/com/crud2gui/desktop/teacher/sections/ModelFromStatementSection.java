package com.crud2gui.desktop.teacher.sections;

import com.crud2gui.common.env.DotEnv;
import com.crud2gui.common.path.OutputDirectoryResolver;
import com.crud2gui.desktop.ui.JsonEditorViewer;
import com.crud2gui.desktop.ui.ClassDiagramView;
import com.crud2gui.desktop.ui.UiComponents;
import com.crud2gui.desktop.ui.Section;
import com.crud2gui.desktop.ui.FileDialogs;
import com.crud2gui.desktop.teacher.TeacherWorkflowContext;
import com.crud2gui.desktop.workflow.WorkflowFileHashes;
import com.crud2gui.model.ModelIO;
import com.crud2gui.model.ProjectModel;
import com.crud2gui.model.ProjectModelSchema;
import com.crud2gui.statementanalyzer.client.ModelClient;
import com.crud2gui.statementanalyzer.client.ModelClientProvider;
import com.crud2gui.statementanalyzer.exception.InvalidModelOutputException;
import com.crud2gui.statementanalyzer.model.AnalysisResult;
import com.crud2gui.statementanalyzer.model.ModelClients;
import com.crud2gui.statementanalyzer.model.GenerationOptions;
import com.crud2gui.statementanalyzer.model.ModelInfo;
import com.crud2gui.statementanalyzer.prompt.StatementAnalyzer;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.StandardOpenOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;

/** Sección para generar un modelo de clases a partir de un enunciado. */
public final class ModelFromStatementSection extends Section {

    private static final String PROJECT_MODEL_SCHEMA_MARKER = "{{PROJECT_MODEL_JSON_SCHEMA}}";
    private static final PseudoClass MISSING = PseudoClass.getPseudoClass("missing");

    private final Function<Window, File> chooseTextFile;
    private final Function<Window, File> choosePromptFile;
    private final TeacherWorkflowContext workflow;
    private Path selectedStatementPath;
    private boolean statementInputManual;
    private boolean loadingModels;
    private final Label selectedTextName = UiComponents.labelWithGraphic(
            "Ningún texto filtrado seleccionado.", List.of("statement-file-name"),
            UiComponents.label("TXT", List.of("statement-file-badge", "statement-neutral-badge")), 12);
    private final Label selectedFile = UiComponents.label(
            "Selecciona el fichero de texto filtrado para comenzar.", List.of("statement-file-path"));
    private final VBox selectedTextCard = UiComponents.vBox(List.of("statement-file-card"), selectedTextName,
            selectedFile);
    private final TextArea statementText = UiComponents.textArea(false, true, 16, List.of("statement-text"));
    private final Label status = UiComponents.statusLabel("model-statement-status");
    private final Label selectedPromptName = UiComponents.labelWithGraphic(
            "Ningún prompt seleccionado.", List.of("statement-file-name"),
            UiComponents.label("TXT", List.of("statement-file-badge", "statement-neutral-badge")), 12);
    private final Label selectedPromptFile = UiComponents.label(
            "Selecciona el fichero con las instrucciones para inferir el modelo.",
            List.of("statement-file-path"));
    private final VBox selectedPromptCard = UiComponents.vBox(List.of("statement-file-card"), selectedPromptName,
            selectedPromptFile);
    private final TextArea promptText = UiComponents.textArea(false, true, 16, List.of("statement-prompt-text"));
    private final Label promptStatus = UiComponents.statusLabel("model-statement-prompt-status");
    private final ComboBox<ModelClientProvider> providerSelector = new ComboBox<>();
    private final ComboBox<ModelInfo> modelSelector = new ComboBox<>();
    private final Button refreshModelsButton = UiComponents.actionButton(
            "Actualizar modelos", List.of("statement-select"), this::refreshModels);
    private final Label modelStatus = UiComponents.statusLabel("model-statement-llm-status");
    private ModelClient selectedClient;
    private final BiFunction<Window, Path, File> chooseOutputFolder;
    private final Function<Window, File> chooseLocalModelFile;
    private Path outputFolder;
        private Path reviewOutputFolder;
    private final Label outputFilename = UiComponents.labelWithGraphic("Modelo inferido del enunciado",
            List.of("statement-file-name"), UiComponents.label("JSON", List.of("statement-file-badge")), 12);
    private final Label outputFolderLabel = UiComponents.label("",
            List.of("statement-file-path", "statement-output-folder"));
        private final Label reviewOutputFilename = UiComponents.labelWithGraphic("Modelo revisado",
            List.of("statement-file-name"), UiComponents.label("JSON", List.of("statement-file-badge")), 12);
        private final Label reviewOutputFolderLabel = UiComponents.label("", List.of("statement-file-path"));
    private final Button changeOutputFolderButton = UiComponents.actionButton("Cambiar carpeta de salida",
            List.of("statement-change-folder", "secondary-button"), this::changeOutputFolder);
    private final Button openOutputFolderButton = UiComponents.actionButton("Abrir carpeta de salida",
            List.of("statement-open-folder", "secondary-button"), this::openOutputFolder);
        private final Button changeReviewOutputFolderButton = UiComponents.actionButton("Cambiar carpeta de salida",
            List.of("statement-change-folder", "secondary-button"), this::changeReviewOutputFolder);
        private final Button openReviewOutputFolderButton = UiComponents.actionButton("Abrir carpeta de salida",
            List.of("statement-open-folder", "secondary-button"), this::openReviewOutputFolder);
    private final Label requestProvider = requestValue("model-statement-request-provider");
    private final Label requestModel = requestValue("model-statement-request-model");
    private final Label requestPrompt = requestValue("model-statement-request-prompt");
    private final Label requestStatement = requestValue("model-statement-request-statement");
    private final Button generateModelButton = UiComponents.actionButton(
            "Obtener modelo mediante LLM", List.of("statement-select"), this::generateModel);
    private final Button useLocalModelButton = UiComponents.actionButton(
            "Trabajar con modelo local", List.of("statement-select", "secondary-button"), this::useLocalModel);
    private final Label generationStatus = UiComponents.statusLabel("model-statement-generation-status");
    private final Label diagramStatus = UiComponents.statusLabel("model-statement-diagram-status");
    private final Label generationOutputPath = UiComponents.label(
            "", List.of("statement-file-path", "model-generation-output-path"), true);
    private final StackPane generatedModel = new StackPane();
    private final TextArea generatedModelRaw = UiComponents.textArea(
            false, false, 20, List.of("model-json-result"));
    private final ClassDiagramView classDiagram = new ClassDiagramView();
    private final ScrollPane diagramScroll = new ScrollPane(classDiagram);
    private final StackPane editorHost = new StackPane();
    private final Button confirmModelButton = UiComponents.actionButton(
            "Confirmar modelo", List.of("statement-select"), this::confirmModel);
    private final Label refineStatus = UiComponents.statusLabel("model-statement-refine-status");
    private JsonEditorViewer generatedModelViewer;
    private JsonEditorViewer modelEditor;
    private Path generatedModelPath;
    // TextArea normaliza CRLF; la generación debe conservar el contenido original del archivo.
    private String loadedPrompt = "";
    private boolean localModelLoaded;
    private boolean generationBusy;
    private final List<Button> steps;
    private final List<VBox> panels;

    /** Crea la sección con un selector de archivos de texto. */
    public ModelFromStatementSection() {
        this(owner -> chooseTextFile(owner, "Seleccionar texto filtrado del enunciado"),
                owner -> chooseTextFile(owner, "Seleccionar prompt de análisis"),
                (owner, current) -> FileDialogs.chooseDirectory(owner, current, "Carpeta de salida del modelo"),
                ModelClients.providers(), defaultOutputDirectory());
    }

    public ModelFromStatementSection(TeacherWorkflowContext workflow) {
        this(owner -> chooseTextFile(owner, "Seleccionar texto filtrado del enunciado"),
                owner -> chooseTextFile(owner, "Seleccionar prompt de análisis"),
                (owner, current) -> FileDialogs.chooseDirectory(owner, current, "Carpeta de salida del modelo"),
                ModelClients.providers(), defaultOutputDirectory(), workflow);
    }

    ModelFromStatementSection(Function<Window, File> chooseTextFile) {
        this(chooseTextFile, owner -> chooseTextFile(owner, "Seleccionar prompt de análisis"),
                (owner, current) -> FileDialogs.chooseDirectory(owner, current, "Carpeta de salida del modelo"),
                ModelClients.providers(), defaultOutputDirectory());
    }

    ModelFromStatementSection(Function<Window, File> chooseTextFile,
            Function<Window, File> choosePromptFile) {
        this(chooseTextFile, choosePromptFile, ModelClients.providers(),
                defaultOutputDirectory());
    }

    ModelFromStatementSection(Function<Window, File> chooseTextFile,
            Function<Window, File> choosePromptFile,
            List<ModelClientProvider> providers, Path outputDirectory) {
        this(chooseTextFile, choosePromptFile,
                (owner, current) -> FileDialogs.chooseDirectory(owner, current, "Carpeta de salida del modelo"),
                providers, outputDirectory);
    }

    ModelFromStatementSection(Function<Window, File> chooseTextFile,
            Function<Window, File> choosePromptFile,
            BiFunction<Window, Path, File> chooseOutputFolder,
            List<ModelClientProvider> providers, Path outputDirectory) {
        this(chooseTextFile, choosePromptFile, chooseOutputFolder, providers, outputDirectory, null);
    }

    ModelFromStatementSection(Function<Window, File> chooseTextFile,
            Function<Window, File> choosePromptFile,
            BiFunction<Window, Path, File> chooseOutputFolder,
            List<ModelClientProvider> providers, Path outputDirectory,
            TeacherWorkflowContext workflow) {
        this(chooseTextFile, choosePromptFile, chooseOutputFolder, providers,
                outputDirectory, workflow, ModelJsonSelection::chooseJson);
    }

    ModelFromStatementSection(Function<Window, File> chooseTextFile,
            Function<Window, File> choosePromptFile,
            BiFunction<Window, Path, File> chooseOutputFolder,
            List<ModelClientProvider> providers, Path outputDirectory,
            TeacherWorkflowContext workflow, Function<Window, File> chooseLocalModelFile) {
        super("MODELO DESDE ENUNCIADO", "Modelo desde Enunciado",
                "Generación de un modelo de clases a partir del texto filtrado de un enunciado.");
        setMinHeight(Region.USE_PREF_SIZE);
        this.chooseTextFile = Objects.requireNonNull(chooseTextFile, "chooseTextFile");
        this.choosePromptFile = Objects.requireNonNull(choosePromptFile, "choosePromptFile");
        this.chooseOutputFolder = Objects.requireNonNull(chooseOutputFolder, "chooseOutputFolder");
        this.chooseLocalModelFile = Objects.requireNonNull(chooseLocalModelFile, "chooseLocalModelFile");
        this.workflow = workflow;
        this.outputFolder = Objects.requireNonNull(outputDirectory, "outputDirectory")
                .toAbsolutePath().normalize();
        this.reviewOutputFolder = this.outputFolder;
        Button selectTextButton = UiComponents.actionButton("Seleccionar texto filtrado",
                List.of("statement-select"), this::selectTextFile);
        selectTextButton.setId("model-statement-select-text");
        selectedTextCard.setId("model-statement-text-card");
        selectedFile.setId("model-statement-source");
        statementText.setId("model-statement-text");
        statementText.setVisible(false);
        statementText.setManaged(false);
        Button selectPromptButton = UiComponents.actionButton("Seleccionar prompt",
                List.of("statement-select"), this::selectPromptFile);
        selectPromptButton.setId("model-statement-select-prompt");
        selectedPromptCard.setId("model-statement-prompt-card");
        selectedPromptFile.setId("model-statement-prompt-source");
        promptText.setId("model-statement-prompt-text");
        promptText.setVisible(false);
        promptText.setManaged(false);
        providerSelector.setId("model-statement-provider");
        styleSelector(providerSelector);
        providerSelector.setPromptText("Seleccionar cliente");
        providerSelector.setMaxWidth(Double.MAX_VALUE);
        providerSelector.setItems(FXCollections.observableArrayList(providers));
        providerSelector.setConverter(new StringConverter<>() {
            @Override
            public String toString(ModelClientProvider provider) {
                return provider == null ? "" : provider.displayName();
            }

            @Override
            public ModelClientProvider fromString(String value) {
                return null;
            }
        });
        modelSelector.setId("model-statement-model");
        styleSelector(modelSelector);
        modelSelector.setPromptText("Seleccionar modelo");
        modelSelector.setMaxWidth(Double.MAX_VALUE);
        modelSelector.setDisable(true);
        modelSelector.setConverter(new StringConverter<>() {
            @Override
            public String toString(ModelInfo model) {
                return model == null ? "" : model.displayName();
            }

            @Override
            public ModelInfo fromString(String value) {
                return null;
            }
        });
        refreshModelsButton.setId("model-statement-refresh-models");
        refreshModelsButton.setDisable(true);
        modelStatus.setText(providerSelector.getItems().isEmpty()
                ? "No hay clientes LLM registrados."
                : "Selecciona un cliente para consultar sus modelos.");
        generateModelButton.setId("model-statement-generate-model");
        useLocalModelButton.setId("model-statement-use-local-model");
        changeOutputFolderButton.setId("model-statement-change-output-folder");
        openOutputFolderButton.setId("model-statement-open-output-folder");
        changeReviewOutputFolderButton.setId("model-statement-change-review-output-folder");
        openReviewOutputFolderButton.setId("model-statement-open-review-output-folder");
        outputFilename.setId("model-statement-output-filename");
        outputFolderLabel.setId("model-statement-output-folder");
        reviewOutputFilename.setId("model-statement-review-output-filename");
        reviewOutputFolderLabel.setId("model-statement-review-output-folder");
        generationOutputPath.setId("model-statement-generation-output-path");
        updateOutputFolderLabel();
        updateReviewOutputSettings();
        generatedModel.setId("model-statement-generated-json");
        generatedModel.setMinHeight(0);
        generatedModel.setPrefHeight(480);
        generatedModel.setMaxHeight(Double.MAX_VALUE);
        generatedModel.setVisible(false);
        generatedModel.setManaged(false);
        generatedModelRaw.setId("model-statement-generated-json-raw");
        generatedModelRaw.setVisible(false);
        generatedModelRaw.setManaged(false);

        VBox statementContent = new VBox(14,
                UiComponents.panelHeading("Seleccionar texto del enunciado",
                        "Selecciona el fichero de texto filtrado generado en la sección Enunciado."),
                selectTextButton, selectedTextCard, statementText, status);
        VBox.setVgrow(statementText, Priority.ALWAYS);
        VBox.setVgrow(statementContent, Priority.ALWAYS);
        VBox statementPanel = UiComponents.surface(statementContent);
        statementPanel.maxHeightProperty().bind(javafx.beans.binding.Bindings
                .when(statementText.managedProperty())
                .then(Double.MAX_VALUE).otherwise(Region.USE_PREF_SIZE));
        StackPane.setAlignment(statementPanel, javafx.geometry.Pos.TOP_LEFT);
        VBox promptContent = new VBox(14,
                UiComponents.panelHeading("Seleccionar prompt",
                        "Selecciona el fichero de texto con las instrucciones para inferir el modelo."),
                selectPromptButton, selectedPromptCard, promptText, promptStatus);
        VBox.setVgrow(promptText, Priority.ALWAYS);
        VBox.setVgrow(promptContent, Priority.ALWAYS);
        VBox promptPanel = UiComponents.surface(promptContent);
        promptPanel.maxHeightProperty().bind(javafx.beans.binding.Bindings
                .when(promptText.managedProperty())
                .then(Double.MAX_VALUE).otherwise(Region.USE_PREF_SIZE));
        StackPane.setAlignment(promptPanel, javafx.geometry.Pos.TOP_LEFT);
        VBox llmPanel = UiComponents.surface(new VBox(14,
                UiComponents.panelHeading("Seleccionar LLM",
                        "Selecciona un proveedor y consulta los modelos disponibles. Opcional si usas un modelo local."),
                fieldTitle("Cliente", "model-statement-provider-title"),
                providerSelector, refreshModelsButton,
                fieldTitle("Modelo", "model-statement-model-title"),
                modelSelector, modelStatus));
        VBox requestSummary = new VBox(8,
                UiComponents.panelHeading("Petición al LLM",
                        "Prompt y LLM necesarios solo para generación automática. "
                                + "Para un modelo local puedes omitir los pasos 2 y 3."),
                requestRow("Cliente", requestProvider),
                requestRow("Modelo", requestModel),
                requestRow("Prompt", requestPrompt),
                requestRow("Enunciado", requestStatement));
        requestSummary.getStyleClass().add("model-request-summary");
        HBox generationActions = new HBox(8, generateModelButton, useLocalModelButton);
        VBox generationContent = new VBox(14,
                UiComponents.panelHeading("Obtener modelo",
                        "Genera el modelo mediante un LLM o carga un modelo JSON local."),
                requestSummary, UiComponents.outputSettings(outputFilename, outputFolderLabel,
                    changeOutputFolderButton, openOutputFolderButton),
            generationActions, generationOutputPath,
                generatedModel, generationStatus);
        VBox.setVgrow(generatedModel, Priority.ALWAYS);
        VBox.setVgrow(generationContent, Priority.ALWAYS);
        VBox generationPanel = UiComponents.surface(generationContent);
        editorHost.setId("model-statement-editor-host");
        editorHost.setMinHeight(480);
        confirmModelButton.setId("model-statement-confirm-model");
        VBox refineContent = new VBox(14,
                UiComponents.panelHeading("Revisar modelo",
                        "Revisa y edita el modelo obtenido. Al confirmarlo se guardará una copia validada."),
            UiComponents.outputSettings(reviewOutputFilename, reviewOutputFolderLabel,
                changeReviewOutputFolderButton, openReviewOutputFolderButton),
                editorHost, confirmModelButton, refineStatus);
        VBox.setVgrow(editorHost, Priority.ALWAYS);
        VBox.setVgrow(refineContent, Priority.ALWAYS);
        VBox refinePanel = UiComponents.surface(refineContent);
        classDiagram.setId("model-statement-class-diagram-view");
        diagramScroll.setId("model-statement-class-diagram-scroll");
        diagramScroll.setPannable(true);
        diagramScroll.setFitToWidth(false);
        diagramScroll.setFitToHeight(false);
        diagramScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        diagramScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        diagramScroll.prefViewportHeightProperty().bind(classDiagram.prefHeightProperty());
        diagramScroll.setMinHeight(Region.USE_PREF_SIZE);
        diagramScroll.setMaxHeight(Region.USE_PREF_SIZE);
        VBox diagramContent = new VBox(14,
                UiComponents.panelHeading("Diagrama de clases UML",
                        "La clase gestora se sitúa en el centro; las relaciones enlazan las clases del modelo."),
                diagramScroll, classDiagram.relationshipLegend(), diagramStatus);
        VBox.setVgrow(diagramScroll, Priority.ALWAYS);
        VBox.setVgrow(diagramContent, Priority.ALWAYS);
        VBox diagramPanel = UiComponents.surface(diagramContent);
        panels = List.of(
                statementPanel,
                promptPanel,
                llmPanel,
                generationPanel,
                refinePanel,
                diagramPanel);

        steps = List.of(
                UiComponents.stepButton(0, "SELECCIONAR TEXTO", "Enunciado filtrado", this::showStep),
                UiComponents.stepButton(1, "SELECCIONAR PROMPT", "Prompt de análisis", this::showStep),
                UiComponents.stepButton(2, "SELECCIONAR LLM", "Modelo de lenguaje", this::showStep),
                UiComponents.stepButton(3, "OBTENER MODELO", "Generación del modelo", this::showStep),
                UiComponents.stepButton(4, "REVISAR MODELO", "Edición del modelo", this::showStep),
                UiComponents.stepButton(5, "DIAGRAMA DE CLASES", "Representación visual", this::showStep));
        HBox flow = new HBox(8,
                steps.get(0), UiComponents.arrowConnector(UiComponents.Direction.RIGHT),
                steps.get(1), UiComponents.arrowConnector(UiComponents.Direction.RIGHT),
                steps.get(2), UiComponents.arrowConnector(UiComponents.Direction.RIGHT),
                steps.get(3), UiComponents.arrowConnector(UiComponents.Direction.RIGHT),
                steps.get(4), UiComponents.arrowConnector(UiComponents.Direction.RIGHT),
                steps.get(5));
        flow.getStyleClass().add("statement-flow");
        flow.getStyleClass().add("model-statement-flow");
        flow.setMaxHeight(Region.USE_PREF_SIZE);
        flow.setMaxWidth(Region.USE_PREF_SIZE);
        StackPane panelHost = new StackPane();
        panelHost.getChildren().addAll(panels);
        VBox.setVgrow(panelHost, Priority.ALWAYS);
        getChildren().addAll(flow, panelHost);
        for (int i = 1; i < steps.size(); i++) {
            steps.get(i).setDisable(true);
        }
        String savedProviderId = workflow == null ? null : workflow.getSelectedModelProviderId();
        ModelClientProvider restoredProvider = savedProviderId == null ? null
                : providerSelector.getItems().stream()
                        .filter(provider -> provider.id().equals(savedProviderId))
                        .findFirst().orElse(null);
        if (restoredProvider != null) {
            providerSelector.setValue(restoredProvider);
        }
        providerSelector.setOnAction(event -> {
            if (workflow != null) {
                ModelClientProvider selectedProvider = providerSelector.getValue();
                workflow.selectModelProvider(selectedProvider == null ? null : selectedProvider.id());
            }
            refreshModels();
        });
        modelSelector.valueProperty().addListener((observable, previous, selected) -> {
            updateModelSelection();
            if (workflow != null && !loadingModels) {
                workflow.selectModel(selected == null ? null : selected.id());
            }
        });
        if (providerSelector.getItems().isEmpty()) {
            showStatus(modelStatus, "No hay clientes LLM registrados.", true);
        } else if (savedProviderId != null && restoredProvider == null) {
            showStatus(modelStatus, "El proveedor guardado ya no está disponible. Selecciona otro.", false);
        }
        updateGenerationStepAvailability();
        updateRequestSummary();
        showStep(0);
        if (workflow != null) {
            statementInputManual = workflow.isStatementTextManual();
            Path restoredInput = workflow.getSelectedStatementText();
            if (restoredInput != null) {
                loadStatementText(restoredInput, statementInputManual);
            }
            Path restoredPrompt = workflow.getSelectedPromptFile();
            if (restoredPrompt != null) {
                loadPromptFile(restoredPrompt, false);
            }
        }
        if (restoredProvider != null) {
            refreshModels();
        } else {
            restoreSavedModelOutput();
        }
    }

    private static VBox placeholderPanel(String title, String description) {
        return UiComponents.surface(new VBox(14,
                UiComponents.panelHeading(title, description)));
    }

    private static Label fieldTitle(String text, String id) {
        Label title = UiComponents.label(text, List.of("model-llm-field-title"));
        title.setId(id);
        return title;
    }

    private static Label requestValue(String id) {
        Label value = UiComponents.label("", List.of("model-request-field-value"));
        value.setId(id);
        value.setWrapText(true);
        value.setMinWidth(0);
        HBox.setHgrow(value, Priority.ALWAYS);
        updateRequestValue(value, null);
        return value;
    }

    private static void updateRequestValue(Label value, String text) {
        value.setGraphic(null);
        value.setContentDisplay(ContentDisplay.LEFT);
        value.setText(text == null ? "Sin seleccionar" : text);
        value.pseudoClassStateChanged(MISSING, text == null);
    }

    private static void updateRequestFileValue(Label value, String filename, String folder) {
        updateRequestValue(value, filename == null ? null : filename + "\n" + folder);
        if (filename != null) {
            Label name = UiComponents.label(filename, List.of("model-request-file-name"), true);
            Label path = UiComponents.label(folder, List.of("model-request-file-path"), true);
            value.setGraphic(new VBox(0, name, path));
            value.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        }
    }

    private static HBox requestRow(String title, Label value) {
        Label fieldTitle = UiComponents.label(title, List.of("model-request-field-title"));
        fieldTitle.setMinWidth(100);
        HBox row = new HBox(10, fieldTitle, value);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static <T> void styleSelector(ComboBox<T> selector) {
        selector.getStyleClass().add("model-llm-selector");
        selector.setCellFactory(list -> new ListCell<>() {
            {
                getStyleClass().add("model-llm-selector-cell");
            }

            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : selector.getConverter().toString(item));
            }
        });
    }

    private static File chooseTextFile(Window owner, String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Archivos de texto", "*.txt", "*.TXT"));
        return chooser.showOpenDialog(owner);
    }

    private static Path defaultOutputDirectory() {
        return resolveStatementOutputDirectory(DotEnv.getStringVar("STATEMENT_MODEL_OUTPUT_DIR", null));
    }

    private static Path resolveStatementOutputDirectory(String configuredPath) {
        return OutputDirectoryResolver.resolve(Path.of(""),
                root -> Files.isRegularFile(root.resolve("modules/statement-analyzer/pom.xml")),
                Path.of("modules/statement-analyzer/output"), configuredPath);
    }

    private void showStep(int index) {
        if (steps.get(index).isDisabled()) {
            return;
        }
        showStepPanels(panels, steps, index);
        if (index == 5) {
            Platform.runLater(() -> {
                diagramScroll.applyCss();
                diagramScroll.layout();
                diagramScroll.setHvalue(diagramScroll.getHmin());
                diagramScroll.setVvalue(diagramScroll.getVmin());
            });
        }
    }

    private void selectTextFile() {
        File file = chooseTextFile.apply(getScene() == null ? null : getScene().getWindow());
        if (file == null) {
            return;
        }
        loadStatementText(file.toPath(), true);
    }

    public void refreshStatementInput() {
        if (workflow == null || statementInputManual) {
            return;
        }
        Path suggested = workflow.getSelectedStatementText();
        if (!Objects.equals(selectedStatementPath, suggested)) {
            if (suggested == null) {
                selectedStatementPath = null;
                statementText.clear();
                statementText.setVisible(false);
                statementText.setManaged(false);
                selectedTextName.setText("Ningún texto filtrado seleccionado.");
                selectedFile.setText("Selecciona el fichero de texto filtrado para comenzar.");
                selectedTextCard.pseudoClassStateChanged(SELECTED, false);
                invalidateGeneratedModel();
                updateRequestSummary();
                steps.get(0).pseudoClassStateChanged(COMPLETED, false);
                updateGenerationStepAvailability();
            } else {
                loadStatementText(suggested, false);
            }
        }
    }

    private void loadStatementText(Path path, boolean manual) {
        try {
            Path normalizedPath = path.toAbsolutePath().normalize();
            String text = Files.readString(normalizedPath, StandardCharsets.UTF_8);
            statementText.setText(text);
            statementText.positionCaret(0);
            statementText.setVisible(true);
            statementText.setManaged(true);
            selectedStatementPath = normalizedPath;
            statementInputManual = manual;
            selectedTextName.setText(normalizedPath.getFileName().toString());
            selectedFile.setText(normalizedPath.getParent().toString());
            selectedTextCard.pseudoClassStateChanged(SELECTED, true);
            if (manual && workflow != null) {
                workflow.selectStatementText(normalizedPath);
            }
            updateRequestSummary();
            invalidateGeneratedModel();
            showStatus(status, "Texto del enunciado cargado correctamente. "
                    + "Puedes continuar con el paso 2: Seleccionar prompt, "
                    + "el paso 3: Seleccionar LLM o el paso 4: Obtener modelo para cargar un JSON local.", false);
            steps.get(0).pseudoClassStateChanged(COMPLETED, true);
            updateGenerationStepAvailability();
        } catch (IOException | SecurityException exception) {
            logger.error("MODEL_STATEMENT_TEXT_READ_ERROR | No se pudo leer el texto del enunciado.", exception);
            showStatus(status, "No se pudo leer el fichero seleccionado. Comprueba que sea un archivo de texto UTF-8.",
                    true);
        }
    }

    private void selectPromptFile() {
        File file = choosePromptFile.apply(getScene() == null ? null : getScene().getWindow());
        if (file == null) {
            return;
        }
        loadPromptFile(file.toPath(), true);
    }

    /**
     * Lee el prompt UTF-8 y actualiza su tarjeta y visor.
     * Restaurar una ruta guardada no invalida el modelo generado anteriormente.
     *
     * @param path   archivo de prompt que se leerá
     * @param manual {@code true} si el usuario acaba de elegir el archivo
     */
    private void loadPromptFile(Path path, boolean manual) {
        try {
            Path normalizedPath = path.toAbsolutePath().normalize();
            String text = Files.readString(normalizedPath, StandardCharsets.UTF_8);
            loadedPrompt = text;
            promptText.setText(text);
            promptText.positionCaret(0);
            promptText.setVisible(true);
            promptText.setManaged(true);
            selectedPromptName.setText(normalizedPath.getFileName().toString());
            selectedPromptFile.setText(normalizedPath.getParent().toString());
            selectedPromptCard.pseudoClassStateChanged(SELECTED, true);
            updateRequestSummary();
            if (manual && workflow != null) {
                workflow.selectPromptFile(normalizedPath);
            }
            if (!localModelLoaded) {
                invalidateGeneratedModel();
            }
            showStatus(promptStatus, "Prompt cargado correctamente. "
                    + "Puedes continuar con el paso 3: Seleccionar LLM.", false);
            steps.get(1).pseudoClassStateChanged(COMPLETED, true);
            updateGenerationStepAvailability();
        } catch (IOException | SecurityException exception) {
            logger.error("MODEL_STATEMENT_PROMPT_READ_ERROR | No se pudo leer el prompt seleccionado.", exception);
            showStatus(promptStatus,
                    "No se pudo leer el fichero seleccionado. Comprueba que sea un archivo de texto UTF-8.",
                    true);
        }
    }

    private void refreshModels() {
        ModelClientProvider provider = providerSelector.getValue();
        selectedClient = null;
        loadingModels = true;
        try {
            modelSelector.getItems().clear();
            modelSelector.setValue(null);
        } finally {
            loadingModels = false;
        }
        modelSelector.setDisable(true);
        updateModelSelection();
        refreshModelsButton.setDisable(provider == null);
        if (provider == null) {
            showStatus(modelStatus, "Selecciona un cliente para consultar sus modelos.", false);
            return;
        }
        providerSelector.setDisable(true);
        refreshModelsButton.setDisable(true);
        showStatus(modelStatus, "Consultando los modelos disponibles en " + provider.displayName() + "...", false);
        runTask(() -> {
            ModelClient client = provider.createClient();
            return new AvailableModels(client, client.listModels());
        }, available -> {
            selectedClient = available.client();
            modelSelector.setItems(FXCollections.observableArrayList(available.models()));
            modelSelector.setDisable(available.models().isEmpty());
            if (available.models().isEmpty()) {
                showStatus(modelStatus, "El cliente no tiene modelos disponibles.", false);
            } else {
                String savedModelId = workflow == null ? null : workflow.getSelectedModelId();
                ModelInfo restoredModel = savedModelId == null ? null
                        : available.models().stream()
                                .filter(model -> model.id().equals(savedModelId))
                                .findFirst().orElse(null);
                String defaultModelId = configuredDefaultModelId(provider.id());
                ModelInfo defaultModel = defaultModelId.isBlank() ? null
                        : available.models().stream()
                                .filter(model -> model.id().equals(defaultModelId))
                                .findFirst().orElse(null);
                if (restoredModel != null) {
                    modelSelector.setValue(restoredModel);
                } else if (defaultModel != null) {
                    modelSelector.setValue(defaultModel);
                    if (savedModelId != null) {
                        showStatus(modelStatus,
                                "El modelo guardado ya no está disponible; se ha seleccionado el predeterminado.",
                                false);
                    }
                } else if (savedModelId != null && !defaultModelId.isBlank()) {
                    showStatus(modelStatus, "El modelo guardado y el predeterminado ('" + defaultModelId
                            + "') no están disponibles. Selecciona otro.", false);
                } else if (savedModelId != null) {
                    showStatus(modelStatus, "El modelo guardado ya no está disponible. Selecciona otro.", false);
                } else if (!defaultModelId.isBlank()) {
                    showStatus(modelStatus, "El modelo predeterminado ('" + defaultModelId
                            + "') no está disponible. Selecciona otro.", false);
                } else {
                    showStatus(modelStatus, "Se encontraron " + available.models().size()
                            + " modelos. Selecciona uno.", false);
                }
            }
            restoreSavedModelOutput();
        }, failure -> {
            selectedClient = null;
            String detail = failure.getMessage() == null ? failure.getClass().getSimpleName() : failure.getMessage();
            showStatus(modelStatus, "No se pudieron consultar los modelos: " + detail, true);
            restoreSavedModelOutput();
        }, () -> {
            providerSelector.setDisable(false);
            refreshModelsButton.setDisable(providerSelector.getValue() == null);
        });
    }

    private static String configuredDefaultModelId(String providerId) {
        String setting = switch (providerId) {
            case "gemini" -> "STATEMENT_ANALYZER_GEMINI_MODEL";
            case "ollama" -> "STATEMENT_ANALYZER_OLLAMA_MODEL";
            case "groq" -> "STATEMENT_ANALYZER_GROQ_MODEL";
            default -> null;
        };
        return setting == null ? "" : DotEnv.getStringVar(setting, "");
    }

    private void restoreSavedModelOutput() {
        if (workflow == null || localModelLoaded && modelEditor != null) {
            return;
        }
        Path reviewedPath = workflow.getSuggestedInferredModel();
        boolean reviewed = reviewedPath != null;
        Path modelPath = reviewed ? reviewedPath : workflow.getGeneratedStatementModel();
        if (modelPath == null) {
            return;
        }
        try {
            String json = Files.readString(modelPath, StandardCharsets.UTF_8);
            ProjectModel projectModel = ModelIO.fromJson(json);
            invalidateGeneratedModel();
            boolean viewerOpened = showGeneratedModel(modelPath, json);
            outputFilename.setText(modelPath.getFileName().toString());
            outputFolderLabel.setText(modelPath.getParent().toString());
            steps.get(3).setDisable(false);
            steps.get(3).pseudoClassStateChanged(COMPLETED, true);
            if (viewerOpened) {
                showStatus(generationStatus, "Modelo inferido restaurado desde: " + modelPath, false);
            }
            openModelEditor(modelPath);
            if (modelEditor == null) {
                return;
            }
            localModelLoaded = workflow.isStatementModelLocal();
            if (reviewed) {
                classDiagram.setModel(projectModel);
                steps.get(4).pseudoClassStateChanged(COMPLETED, true);
                steps.get(5).setDisable(false);
                steps.get(5).pseudoClassStateChanged(COMPLETED, true);
                showStatus(refineStatus, "Modelo revisado restaurado desde: " + modelPath, false);
                showStatus(diagramStatus, "Diagrama disponible para el modelo revisado.", false);
            }
        } catch (IOException | RuntimeException exception) {
            showStatus(generationStatus, "No se pudo restaurar el modelo guardado. "
                    + "Vuelve a generarlo o selecciona un JSON local.", true);
        }
    }

    private void updateModelSelection() {
        ModelClientProvider provider = providerSelector.getValue();
        ModelInfo model = modelSelector.getValue();
        boolean selected = provider != null
                && selectedClient != null
                && model != null;
        steps.get(2).pseudoClassStateChanged(COMPLETED, selected);
        updateGenerationStepAvailability();
        updateRequestSummary();
        if (!localModelLoaded) {
            invalidateGeneratedModel();
        }
        if (selected) {
            showStatus(modelStatus, "Modelo de lenguaje seleccionado. "
                    + "Puedes continuar con el paso 4: Obtener modelo.\nCliente: " + provider.displayName()
                    + " | Modelo: " + model.displayName() + ".", false);
        }
    }

    private void updateRequestSummary() {
        ModelClientProvider provider = providerSelector.getValue();
        ModelInfo model = modelSelector.getValue();
        updateRequestValue(requestProvider, provider == null ? null : provider.displayName());
        updateRequestValue(requestModel, model == null ? null : model.displayName());
        updateRequestFileValue(requestPrompt, selectedPromptCard.getPseudoClassStates().contains(SELECTED)
                ? selectedPromptName.getText() : null, selectedPromptFile.getText());
        updateRequestFileValue(requestStatement, selectedTextCard.getPseudoClassStates().contains(SELECTED)
                ? selectedTextName.getText() : null, selectedFile.getText());
    }

    private void updateGenerationStepAvailability() {
        boolean hasLlmModel = providerSelector.getValue() != null
                && selectedClient != null && modelSelector.getValue() != null;
        boolean hasStatement = selectedTextCard.getPseudoClassStates().contains(SELECTED);
        boolean hasLlmInputs = hasStatement && !statementText.getText().isBlank()
                && selectedPromptCard.getPseudoClassStates().contains(SELECTED)
                && !promptText.getText().isBlank() && hasLlmModel;
        generateModelButton.setDisable(generationBusy || !hasLlmInputs);
        useLocalModelButton.setDisable(generationBusy || !hasStatement);
        for (int index = 1; index <= 3; index++) {
            steps.get(index).setDisable(generationBusy || !hasStatement);
        }
    }

    private void invalidateGeneratedModel() {
        localModelLoaded = false;
        steps.get(4).setDisable(true);
        steps.get(5).setDisable(true);
        steps.get(3).pseudoClassStateChanged(COMPLETED, false);
        steps.get(4).pseudoClassStateChanged(COMPLETED, false);
        modelEditor = null;
        generatedModelPath = null;
        editorHost.getChildren().clear();
        showStatus(refineStatus, "", false);
        generatedModel.getChildren().clear();
        generatedModelRaw.clear();
        generatedModelViewer = null;
        generatedModel.setVisible(false);
        generatedModel.setManaged(false);
        classDiagram.setModel(null);
        showStatus(diagramStatus, "", false);
        outputFilename.setText("Modelo inferido del enunciado");
        updateOutputFolderLabel();
        updateReviewOutputSettings();
        generationOutputPath.setText("");
        showStatus(generationStatus, "", false);
    }

    private void generateModel() {
        ModelClientProvider provider = providerSelector.getValue();
        ModelInfo model = modelSelector.getValue();
        if (provider == null || selectedClient == null || model == null) {
            showStatus(generationStatus, "Selecciona un cliente y un modelo LLM antes de iniciar el análisis.", true);
            return;
        }
        String prompt = loadedPrompt;
        String statement = statementText.getText();
        if (prompt.isBlank() || statement.isBlank()) {
            showStatus(generationStatus,
                    "El prompt y el enunciado deben contener texto antes de iniciar el análisis.", true);
            return;
        }
        String requestPrompt;
        try {
            requestPrompt = includeProjectModelSchema(prompt);
        } catch (IOException exception) {
            showStatus(generationStatus, "No se pudo cargar el esquema JSON del modelo: "
                    + exception.getMessage(), true);
            return;
        }

        invalidateGeneratedModel();
        generationBusy = true;
        updateGenerationControls();
        showStatus(generationStatus, "Analizando enunciado con " + provider.id()
                + " (" + model.id() + ")...", false);
        ModelClient client = selectedClient;
        Path usedPrompt = workflow == null ? null : workflow.getSelectedPromptFile();
        String usedPromptHash = WorkflowFileHashes.calculateUtf8(prompt);
        Path resultPath = outputPath(outputFolder, model.id());
        runTask(() -> {
            AnalysisResult result = new StatementAnalyzer(client)
                    .analyze(model.id(), requestPrompt, statement, GenerationOptions.defaults());
            String prettyJson = result.prettyJson();
            ProjectModel projectModel;
            try {
                ProjectModelSchema.validate(prettyJson);
                projectModel = ModelIO.fromJson(prettyJson);
                prettyJson = ModelIO.toJson(projectModel);
            } catch (IOException exception) {
                throw new InvalidModelOutputException(exception.getMessage(), result.response(), exception);
            }
            Path resultDirectory = resultPath.toAbsolutePath().normalize().getParent();
            Files.createDirectories(resultDirectory);
            Files.writeString(resultPath, prettyJson + System.lineSeparator(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            return new GeneratedModel(result, projectModel, prettyJson,
                    resultPath.toAbsolutePath().normalize());
        }, result -> {
            boolean viewerOpened = showGeneratedModel(result.outputPath(), result.prettyJson());
            outputFilename.setText(result.outputPath().getFileName().toString());
            outputFolderLabel.setText(result.outputPath().getParent().toString());
            if (viewerOpened) {
                showStatus(generationStatus, successSummary(result.analysis().response()), false);
            }
            steps.get(3).pseudoClassStateChanged(COMPLETED, true);
            if (workflow != null) {
                try {
                    workflow.recordGeneratedStatementModel(result.outputPath(), usedPrompt, usedPromptHash);
                } catch (IOException exception) {
                    logger.error("MODEL_STATEMENT_PROMPT_HASH_ERROR | No se pudo registrar la huella del prompt.",
                            exception);
                    showStatus(generationStatus, "El modelo se ha guardado, pero no se pudo registrar"
                            + " la huella del prompt: " + exception.getMessage(), true);
                    return;
                }
            }
            openModelEditor(result.outputPath());
        }, failure -> {
            logger.error("MODEL_STATEMENT_GENERATION_ERROR | No se pudo generar el modelo.", failure);
            if (failure instanceof InvalidModelOutputException invalidOutput) {
                showRawGeneratedModel(invalidOutput.rawText());
            }
            String detail = failure.getMessage() == null
                    ? failure.getClass().getSimpleName()
                    : failure.getMessage();
            showStatus(generationStatus, "No se pudo obtener un JSON válido: " + detail, true);
        }, () -> {
            generationBusy = false;
            updateGenerationControls();
        });
    }

    static String includeProjectModelSchema(String prompt) throws IOException {
        String schema = ProjectModelSchema.jsonSchema();
        if (prompt.contains(PROJECT_MODEL_SCHEMA_MARKER)) {
            return prompt.replace(PROJECT_MODEL_SCHEMA_MARKER, schema);
        }
        return prompt.stripTrailing() + "\n\nJSON Schema canónico de ProjectModel 1.0:\n```json\n"
                + schema + "\n```";
    }

    private void useLocalModel() {
        File file = chooseLocalModelFile.apply(getScene() == null ? null : getScene().getWindow());
        if (file == null) {
            return;
        }
        Path candidate = file.toPath().toAbsolutePath().normalize();
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".json")
                || !Files.isRegularFile(candidate) || !Files.isReadable(candidate)) {
            showStatus(generationStatus, "Selecciona un archivo JSON local accesible.", true);
            return;
        }

        String json;
        try {
            json = Files.readString(candidate, StandardCharsets.UTF_8);
            ModelIO.fromJson(json);
        } catch (IOException | RuntimeException exception) {
            logger.error("MODEL_STATEMENT_LOCAL_MODEL_ERROR | No se pudo cargar el modelo local.", exception);
            String detail = exception.getMessage() == null
                    ? exception.getClass().getSimpleName()
                    : exception.getMessage();
            showStatus(generationStatus, "No se pudo cargar el modelo local. Comprueba que el JSON sea válido: "
                    + detail, true);
            return;
        }

        invalidateGeneratedModel();
        boolean viewerOpened = showGeneratedModel(candidate, json);
        outputFilename.setText(candidate.getFileName().toString());
        outputFolderLabel.setText(candidate.getParent().toString());
        generationOutputPath.setText("Modelo local: " + candidate);
        openModelEditor(candidate);
        if (modelEditor == null) {
            return;
        }
        localModelLoaded = true;
        steps.get(3).pseudoClassStateChanged(COMPLETED, true);
        if (workflow != null) {
            workflow.recordLocalStatementModel(candidate);
        }
        if (viewerOpened) {
            showStatus(generationStatus,
                    "Modelo local cargado correctamente. Puedes continuar con el paso 5: Revisar modelo.", false);
        }
    }

    private boolean showGeneratedModel(Path modelPath, String json) {
        try {
            generatedModelViewer = new JsonEditorViewer(modelPath, false);
            generatedModelViewer.getView().setId("model-statement-generated-model-viewer");
            generatedModelRaw.setVisible(false);
            generatedModelRaw.setManaged(false);
            generatedModel.getChildren().setAll(generatedModelViewer.getView());
            generatedModel.setVisible(true);
            generatedModel.setManaged(true);
            return true;
        } catch (IOException | RuntimeException exception) {
            logger.error("MODEL_STATEMENT_JSON_VIEWER_ERROR | No se pudo mostrar el modelo generado.", exception);
            showRawGeneratedModel(json);
            showStatus(generationStatus, "El JSON se generó, pero no se pudo abrir en el visor: "
                    + exception.getMessage(), true);
            return false;
        }
    }

    private void showRawGeneratedModel(String json) {
        generatedModelViewer = null;
        generatedModelRaw.setText(json);
        generatedModelRaw.positionCaret(0);
        generatedModelRaw.setVisible(true);
        generatedModelRaw.setManaged(true);
        generatedModel.getChildren().setAll(generatedModelRaw);
        generatedModel.setVisible(true);
        generatedModel.setManaged(true);
    }

    JsonEditorViewer generatedModelViewer() {
        return generatedModelViewer;
    }

    private void updateGenerationControls() {
        providerSelector.setDisable(generationBusy);
        modelSelector.setDisable(generationBusy || modelSelector.getItems().isEmpty());
        refreshModelsButton.setDisable(generationBusy || providerSelector.getValue() == null);
        steps.get(0).setDisable(generationBusy);
        updateGenerationStepAvailability();
    }

    private String successSummary(com.crud2gui.statementanalyzer.model.ModelResponse response) {
        double seconds = response.elapsed().toMillis() / 1000.0;
        return "Análisis completado. Puedes continuar con el paso 5: Revisar modelo.\nModelo: "
                + response.provider() + "/" + response.model()
                + " | " + String.format(Locale.getDefault(), "%.1f", seconds) + " s"
                + " | tokens entrada/salida: " + tokenCount(response.inputTokens())
                + "/" + tokenCount(response.outputTokens())
                + " | Estado de la petición: "
                + (response.finishReason() == null ? "desconocido" : response.finishReason());
    }

    private void openModelEditor(Path modelPath) {
        try {
            modelEditor = new JsonEditorViewer(modelPath);
        } catch (IOException | RuntimeException exception) {
            logger.error("MODEL_STATEMENT_EDITOR_ERROR | No se pudo abrir el modelo en el editor.", exception);
            showStatus(refineStatus, "No se pudo abrir el modelo en el editor: " + exception.getMessage(), true);
            return;
        }
        modelEditor.setSaveVisible(false);
        generatedModelPath = modelPath;
        String configuredReviewOutput = DotEnv.getStringVar("STATEMENT_REVIEW_OUTPUT_DIR", null);
        reviewOutputFolder = configuredReviewOutput == null
                ? modelPath.toAbsolutePath().normalize().getParent()
                : resolveStatementOutputDirectory(configuredReviewOutput);
        updateReviewOutputSettings();
        editorHost.getChildren().setAll(modelEditor.getView());
        showStatus(refineStatus, "Edita el modelo si es necesario y pulsa «Confirmar modelo».", false);
        steps.get(4).setDisable(false);
    }

    private void confirmModel() {
        if (modelEditor == null || generatedModelPath == null) {
            return;
        }
        Path confirmedPath = reviewOutputPath();
        try {
            String json = modelEditor.currentJson();
            ProjectModel projectModel = ModelIO.fromJson(json);
            json = ModelIO.toJson(projectModel);
            Files.createDirectories(confirmedPath.getParent());
            Files.writeString(confirmedPath, json + System.lineSeparator(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            classDiagram.setModel(projectModel);
        } catch (IOException | RuntimeException exception) {
            logger.error("MODEL_STATEMENT_CONFIRM_ERROR | No se pudo confirmar el modelo.", exception);
            String detail = exception.getMessage() == null
                    ? exception.getClass().getSimpleName()
                    : exception.getMessage();
            showStatus(refineStatus, "El modelo no es válido: " + detail, true);
            steps.get(4).pseudoClassStateChanged(COMPLETED, false);
            steps.get(5).setDisable(true);
            return;
        }
        reviewOutputFolder = confirmedPath.getParent();
        reviewOutputFilename.setText(confirmedPath.getFileName().toString());
        reviewOutputFolderLabel.setText(reviewOutputFolder.toString());
        showStatus(diagramStatus, "Diagrama de clases generado correctamente. Flujo completado.", false);
        showStatus(refineStatus, "Modelo confirmado y guardado en: " + confirmedPath
                + "\nPuedes continuar con el paso 6: Diagrama de clases.", false);
        if (workflow != null) {
            workflow.recordConfirmedStatementModel(confirmedPath);
        }
        steps.get(4).pseudoClassStateChanged(COMPLETED, true);
        steps.get(5).setDisable(false);
    }

    static Path validatedPath(Path modelPath) {
        String name = modelPath.getFileName().toString();
        int extension = name.lastIndexOf('.');
        String validated = extension > 0
                ? name.substring(0, extension) + "-revisado" + name.substring(extension)
                : name + "-revisado.json";
        return modelPath.resolveSibling(validated);
    }

    private static String tokenCount(Integer count) {
        return count == null ? "N/D" : count.toString();
    }

    private Path outputPath(Path folder, String model) {
        String sourceName = selectedStatementPath.getFileName().toString();
        int sourceExtension = sourceName.lastIndexOf('.');
        String sourceBase = sourceExtension > 0 ? sourceName.substring(0, sourceExtension) : sourceName;
        if (sourceBase.startsWith("texto-")) {
            sourceBase = sourceBase.substring("texto-".length());
        }
        String safeModel = model.replaceAll("[^A-Za-z0-9._-]", "_");
        String filename = "modelo-" + sourceBase + "-" + safeModel + ".json";
        return uniqueOutputPath(folder.resolve(filename));
    }

    private void changeOutputFolder() {
        File folder = chooseOutputFolder.apply(getScene() == null ? null : getScene().getWindow(), outputFolder);
        if (folder != null) {
            outputFolder = folder.toPath().toAbsolutePath().normalize();
            updateOutputFolderLabel();
            showStatus(generationStatus, "Carpeta de salida actualizada. Los resultados anteriores no se han movido.",
                    false);
        }
    }

    private void changeReviewOutputFolder() {
        File folder = chooseOutputFolder.apply(getScene() == null ? null : getScene().getWindow(), reviewOutputFolder);
        if (folder != null) {
            reviewOutputFolder = folder.toPath().toAbsolutePath().normalize();
            updateReviewOutputSettings();
            showStatus(refineStatus,
                    "La copia confirmada se guardará en la carpeta seleccionada. Los archivos existentes no se mueven.",
                    false);
        }
    }

    private void openOutputFolder() {
        Path folder = outputFolder;
        openOutputFolder(folder, () -> {
        },
                failure -> showStatus(generationStatus, "No se pudo abrir la carpeta de salida: " + folder, true),
                () -> {
                });
    }

    private void openReviewOutputFolder() {
        Path folder = reviewOutputFolder;
        openOutputFolder(folder, () -> { },
                failure -> showStatus(refineStatus, "No se pudo abrir la carpeta de salida: " + folder, true),
                () -> { });
    }

    private Path reviewOutputPath() {
        Path previouslyConfirmed = workflow == null ? null : workflow.getSuggestedInferredModel();
        Path preferredPath = generatedModelPath.equals(previouslyConfirmed)
                ? generatedModelPath
                : validatedPath(generatedModelPath);
        return uniqueOutputPath(reviewOutputFolder.resolve(preferredPath.getFileName()));
    }

    private void updateReviewOutputSettings() {
        reviewOutputFolderLabel.setText(reviewOutputFolder.toString());
        if (generatedModelPath == null) {
            reviewOutputFilename.setText("Modelo revisado");
            return;
        }
        reviewOutputFilename.setText(reviewOutputPath().getFileName().toString());
    }

    private void updateOutputFolderLabel() {
        outputFolderLabel.setText(outputFolder.toString());
        ModelInfo model = modelSelector.getValue();
        if (selectedStatementPath == null || selectedClient == null || model == null) {
            outputFilename.setText("Modelo inferido del enunciado");
            return;
        }
        outputFilename.setText(outputPath(outputFolder, model.id())
                .getFileName().toString());
    }

    private record GeneratedModel(AnalysisResult analysis, ProjectModel projectModel,
            String prettyJson, Path outputPath) {
    }

    private record AvailableModels(ModelClient client, List<ModelInfo> models) {
    }
}
