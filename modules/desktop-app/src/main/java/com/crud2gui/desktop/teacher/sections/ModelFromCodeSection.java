package com.crud2gui.desktop.teacher.sections;

import com.crud2gui.desktop.ui.JavaCodeViewer;
import com.crud2gui.desktop.ui.ClassDiagramView;
import com.crud2gui.desktop.ui.JsonEditorViewer;
import com.crud2gui.desktop.ui.FileDialogs;
import com.crud2gui.desktop.ui.Section;
import com.crud2gui.desktop.ui.UiComponents;
import com.crud2gui.desktop.workflow.WorkflowFileHashes;
import com.crud2gui.desktop.workflow.WorkflowContext;
import com.crud2gui.javamodelextractor.JavaModelOutput;
import com.crud2gui.javamodelextractor.ProjectParser;
import com.crud2gui.model.ManagerCandidate;
import com.crud2gui.model.ModelIO;
import com.crud2gui.model.ProjectModel;
import com.crud2gui.model.TypeInfo;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.StandardOpenOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.BiFunction;

/**
 * Sección del flujo docente que selecciona una carpeta Java, extrae su modelo de clases y muestra
 * tanto el JSON resultante como su diagrama UML.
 *
 * <p>La extracción se ejecuta en segundo plano. La sección verifica que los ficheros de código Java no cambien
 * durante el análisis, guarda el modelo en la carpeta de salida y, si se proporciona un
 * {@link WorkflowContext}, registra el modelo y sus huellas para vincularlo con el código de
 * origen. Si el análisis detecta varias candidatas igualmente puntuadas para la clase gestora,
 * permite elegir cuál mostrar en el diagrama.</p>
 *
 * <p>Esta clase gestiona la interfaz y coordina la extracción; el análisis del código Java y la
 * serialización del modelo se delegan a {@link ProjectParser} y {@link ModelIO}.</p>
 */
public class ModelFromCodeSection extends Section {

    private final Function<Window, File> chooseCodeFolder;
    private final BiFunction<Window, Path, File> chooseOutputFolder;
    private final WorkflowContext workflow;
    private Path outputFolder;
    private final Label outputFilename = UiComponents.labelWithGraphic("Modelo JSON",
            List.of("statement-file-name"), UiComponents.label("JSON", List.of("statement-file-badge")), 12);
    private final Label outputFolderLabel =
            UiComponents.label("", List.of("statement-file-path", "statement-output-folder"));
    private final Button changeOutputFolderButton = UiComponents.actionButton("Cambiar carpeta de salida",
            List.of("statement-change-folder", "secondary-button"), this::changeOutputFolder);
    private final Button openOutputFolderButton = UiComponents.actionButton("Abrir carpeta de salida",
            List.of("statement-open-folder", "secondary-button"), this::openOutputFolder);
    private final Button selectFolderButton =
            UiComponents.actionButton("Seleccionar carpeta", List.of("statement-select"),
                    this::selectFolder);
    private final Button extractModelButton =
            UiComponents.actionButton("Obtener modelo", List.of("statement-select"),
                    this::extractModel);
    private final Label selectedFolderName = UiComponents.labelWithGraphic(
            "Ninguna carpeta seleccionada.", List.of("statement-file-name"),
            UiComponents.label("FOLDER", List.of("statement-file-badge", "statement-neutral-badge")), 12);
    private final Label selectedFolderPath =
            UiComponents.label("Selecciona la carpeta que contiene los ficheros Java.",
                    List.of("statement-file-path"));
    private final Label folderTreeStatus = UiComponents.label(
            "Selecciona una carpeta para ver su contenido.", List.of("statement-file-path"));
    private final TreeView<FolderEntry> folderTree = new TreeView<>();
    private final JavaCodeViewer codeViewer = new JavaCodeViewer();
    private final HBox codeBrowser = new HBox(12, folderTree, codeViewer);
    private final VBox selectedFolderCard =
            UiComponents.vBox(List.of("statement-file-card"), selectedFolderName, selectedFolderPath,
                    folderTreeStatus, codeBrowser);
    private final Label selectionStatus = UiComponents.statusLabel("model-code-selection-status");
    private final Label extractionStatus = UiComponents.statusLabel("model-code-extraction-status");
    private final Label diagramStatus = UiComponents.statusLabel("model-code-diagram-status");
    private final StackPane generatedModel = new StackPane();
    private JsonEditorViewer generatedModelViewer;
    private final ClassDiagramView classDiagram = new ClassDiagramView();
    private final ScrollPane diagramScroll = new ScrollPane(classDiagram);
    private final Label managerSelectionPrompt = UiComponents.label(
            "Hay empate entre las candidatas a clase gestora. Selecciona una:",
            List.of("model-llm-field-title"));
    private final ComboBox<ManagerCandidate> managerSelector = new ComboBox<>();
    private final List<Button> steps;
    private final List<VBox> panels;
    private Path sourceFolder;
    private boolean extracting;
    private boolean loadingFolderContents;

    /**
     * Crea la sección con los selectores de carpetas predeterminados y sin contexto persistente.
     */
    public ModelFromCodeSection() {
        this("MODELO DESDE CÓDIGO",
            owner -> FileDialogs.chooseDirectory(owner, null, "Seleccionar carpeta con código Java"),
            (owner, current) -> FileDialogs.chooseDirectory(owner, current, "Seleccionar carpeta de salida"),
            defaultOutputDirectory(), null);
    }

    /**
     * Crea la sección con los selectores predeterminados y el contexto de trabajo indicado.
     *
     * <p>Si el contexto contiene una carpeta de código y un modelo generado disponibles, se
     * restauran al inicializar la sección.</p>
     *
     * @param workflow contexto que conserva las selecciones y registra el modelo generado;
     *                 puede ser {@code null}
     */
    public ModelFromCodeSection(WorkflowContext workflow) {
        this("MODELO DESDE CÓDIGO",
            owner -> FileDialogs.chooseDirectory(owner, null, "Seleccionar carpeta con código Java"),
            (owner, current) -> FileDialogs.chooseDirectory(owner, current, "Seleccionar carpeta de salida"),
            defaultOutputDirectory(), workflow);
    }

    /**
     * Crea la sección con una ruta de navegación personalizada y un contexto de trabajo.
     *
     * @param breadcrumb texto de navegación de la sección
     * @param workflow contexto que conserva las selecciones y registra el modelo generado;
     *                 puede ser {@code null}
     */
    public ModelFromCodeSection(String breadcrumb, WorkflowContext workflow) {
        this(breadcrumb, owner -> FileDialogs.chooseDirectory(owner, null, "Seleccionar carpeta con código Java"),
                (owner, current) -> FileDialogs.chooseDirectory(owner, current, "Seleccionar carpeta de salida"),
                defaultOutputDirectory(), workflow);
    }

    /**
     * Crea la sección con un selector de carpetas de código sustituible.
     *
     * <p>Constructor de paquete utilizado para inyectar selectores, por ejemplo, en pruebas.</p>
     *
     * @param chooseCodeFolder función que abre el selector de carpeta Java
     */
    ModelFromCodeSection(Function<Window, File> chooseCodeFolder) {
        this("MODELO DESDE CÓDIGO", chooseCodeFolder,
                (owner, current) -> FileDialogs.chooseDirectory(owner, current, "Seleccionar carpeta de salida"),
                defaultOutputDirectory(), null);
    }

    /**
     * Crea la sección con selectores de entrada y salida sustituibles y una carpeta de salida inicial.
     *
     * <p>Constructor de paquete utilizado para controlar los diálogos y las rutas en pruebas.</p>
     *
     * @param chooseCodeFolder función que abre el selector de carpeta Java
     * @param chooseOutputFolder función que abre el selector de carpeta de salida, recibiendo
     *                           la ventana propietaria y la carpeta actual
     * @param outputDirectory carpeta inicial donde se guardarán los modelos
     */
    ModelFromCodeSection(Function<Window, File> chooseCodeFolder,
                        BiFunction<Window, Path, File> chooseOutputFolder, Path outputDirectory) {
        this("MODELO DESDE CÓDIGO", chooseCodeFolder, chooseOutputFolder, outputDirectory, null);
    }

    /**
     * Inicializa controles, acciones y paneles para los tres pasos de extracción del modelo.
     *
     * @param breadcrumb texto de navegación mostrado por la sección
     * @param chooseCodeFolder función que permite escoger la carpeta con código Java
     * @param chooseOutputFolder función que permite escoger dónde guardar el JSON generado
     * @param outputDirectory carpeta de salida inicial
     * @param workflow contexto opcional para restaurar y registrar el estado del flujo
     * @throws NullPointerException si alguno de los selectores o {@code outputDirectory} es nulo
     */
    private ModelFromCodeSection(String breadcrumb, Function<Window, File> chooseCodeFolder,
                        BiFunction<Window, Path, File> chooseOutputFolder, Path outputDirectory,
                        WorkflowContext workflow) {
        super(breadcrumb, "Modelo desde Código",
                "Extracción de un modelo de clases a partir de código fuente Java.");
        this.chooseCodeFolder = Objects.requireNonNull(chooseCodeFolder, "chooseCodeFolder");
        this.chooseOutputFolder = Objects.requireNonNull(chooseOutputFolder, "chooseOutputFolder");
        this.workflow = workflow;
        outputFolder = Objects.requireNonNull(outputDirectory, "outputDirectory").toAbsolutePath().normalize();
        outputFilename.setId("model-code-output-filename");
        outputFolderLabel.setId("model-code-output-folder");
        outputFolderLabel.setText(outputFolder.toString());
        changeOutputFolderButton.setId("model-code-change-output-folder");
        openOutputFolderButton.setId("model-code-open-output-folder");
        setMinHeight(0);

        selectFolderButton.setId("model-code-select-folder");
        extractModelButton.setId("model-code-extract-model");
        extractModelButton.setDisable(true);
        selectedFolderCard.setId("model-code-selected-folder");
        folderTreeStatus.setVisible(false);
        folderTreeStatus.setManaged(false);
        generatedModel.setId("model-code-generated-json");
        generatedModel.setMinHeight(0);
        generatedModel.setPrefHeight(480);
        generatedModel.setMaxHeight(Double.MAX_VALUE);
        generatedModel.setVisible(false);
        generatedModel.setManaged(false);
        folderTree.setId("model-code-folder-tree");
        folderTree.getStyleClass().add("model-code-folder-tree");
        folderTree.setShowRoot(true);
        folderTree.setEditable(false);
        folderTree.setFixedCellSize(28);
        folderTree.setMinHeight(140);
        folderTree.setPrefHeight(300);
        folderTree.setMaxHeight(Double.MAX_VALUE);
        folderTree.setCellFactory(ignored -> new TreeCell<>() {
            /**
             * Actualiza el texto y el estilo de la celda para la entrada de carpeta o archivo.
             *
             * @param entry entrada representada por esta celda
             * @param empty indica que la celda no contiene una entrada
             */
            @Override
            protected void updateItem(FolderEntry entry, boolean empty) {
                super.updateItem(entry, empty);
                setText(empty || entry == null ? null
                        : entry.name() + (entry.directory() ? File.separator : ""));
                pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("java-source"),
                        !empty && entry != null && !entry.directory() && entry.name().endsWith(".java"));
            }
        });
        folderTree.getSelectionModel().selectedItemProperty().addListener((observable, previous, selected) -> {
            if (selected != null && !selected.getValue().directory()) {
                codeViewer.showFile(selected.getValue().path());
            }
        });
        codeViewer.setId("model-code-viewer");
        codeViewer.setMinSize(0, 140);
        codeViewer.setPrefHeight(300);
        codeViewer.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        HBox.setHgrow(codeViewer, Priority.ALWAYS);
        folderTree.setMinWidth(220);
        folderTree.setPrefWidth(300);
        codeBrowser.setId("model-code-browser");
        codeBrowser.setMinHeight(140);
        codeBrowser.setPrefHeight(300);
        codeBrowser.setMaxHeight(Double.MAX_VALUE);
        setCodeBrowserVisible(false);
        VBox.setVgrow(codeBrowser, Priority.ALWAYS);
        VBox.setVgrow(selectedFolderCard, Priority.ALWAYS);
        folderTreeStatus.setId("model-code-folder-tree-status");

        VBox selectContent = new VBox(14,
                UiComponents.panelHeading("Seleccionar código",
                        "Selecciona la carpeta que contiene los ficheros Java de la aplicación."),
                selectFolderButton, selectedFolderCard, selectionStatus);
        VBox.setVgrow(selectContent, Priority.ALWAYS);
        VBox selectPanel = UiComponents.surface(selectContent);
        selectPanel.maxHeightProperty().bind(javafx.beans.binding.Bindings
                .when(codeBrowser.managedProperty())
                .then(Double.MAX_VALUE).otherwise(Region.USE_PREF_SIZE));
        StackPane.setAlignment(selectPanel, javafx.geometry.Pos.TOP_LEFT);

        VBox extractionContent = new VBox(14,
                UiComponents.panelHeading("Obtener modelo",
                        "Analiza los ficheros Java y genera un modelo JSON compatible con el modelo del enunciado."),
                UiComponents.outputSettings(outputFilename, outputFolderLabel,
                    changeOutputFolderButton, openOutputFolderButton),
                extractModelButton, generatedModel, extractionStatus);
        VBox.setVgrow(generatedModel, Priority.ALWAYS);
        VBox.setVgrow(extractionContent, Priority.ALWAYS);
        VBox extractionPanel = UiComponents.surface(extractionContent);
        extractionPanel.maxHeightProperty().bind(javafx.beans.binding.Bindings
                .when(generatedModel.managedProperty())
                .then(Double.MAX_VALUE).otherwise(Region.USE_PREF_SIZE));
        StackPane.setAlignment(extractionPanel, javafx.geometry.Pos.TOP_LEFT);

        classDiagram.setId("model-code-class-diagram-view");
        managerSelector.setId("model-code-manager-selector");
        managerSelector.getStyleClass().add("model-llm-selector");
        managerSelector.setMaxWidth(Double.MAX_VALUE);
        managerSelector.setConverter(new StringConverter<>() {
            /**
             * Convierte una candidata a la etiqueta que se muestra en el selector.
             *
             * @param candidate candidata a clase gestora
             * @return nombre legible de la clase y su nivel de confianza, o cadena vacía si es nula
             */
            @Override
            public String toString(ManagerCandidate candidate) {
                return candidate == null ? "" : managerOptionLabel(candidate);
            }

            /**
             * No permite convertir texto introducido por el usuario en una candidata.
             *
             * @param value texto que se intentaría convertir
             * @return siempre {@code null}, ya que el selector solo admite opciones predefinidas
             */
            @Override
            public ManagerCandidate fromString(String value) {
                return null;
            }
        });
        managerSelector.valueProperty().addListener((observable, previous, selected) -> {
            if (selected != null) {
                classDiagram.setModel(classDiagram.getModel(), selected.id());
            }
        });
        managerSelectionPrompt.setId("model-code-manager-selection-prompt");
        managerSelectionPrompt.setVisible(false);
        managerSelectionPrompt.setManaged(false);
        diagramScroll.setId("model-code-class-diagram-scroll");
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
                        "Representación visual del modelo extraído del código."),
                managerSelectionPrompt, managerSelector,
                diagramScroll, classDiagram.relationshipLegend(), diagramStatus);
        VBox.setVgrow(diagramScroll, Priority.ALWAYS);
        VBox.setVgrow(diagramContent, Priority.ALWAYS);
        VBox diagramPanel = UiComponents.surface(diagramContent);
        minHeightProperty().bind(javafx.beans.binding.Bindings
                .when(diagramPanel.managedProperty())
                .then(Region.USE_PREF_SIZE).otherwise(0));

        panels = List.of(selectPanel, extractionPanel, diagramPanel);
        steps = List.of(
                UiComponents.stepButton(0, "SELECCIONAR CÓDIGO", "Carpeta de código Java", this::showStep),
                UiComponents.stepButton(1, "OBTENER MODELO", "Extracción del modelo", this::showStep),
                UiComponents.stepButton(2, "DIAGRAMA DE CLASES", "Representación visual", this::showStep));
        HBox flow = new HBox(8,
                steps.get(0), UiComponents.arrowConnector(UiComponents.Direction.RIGHT),
                steps.get(1), UiComponents.arrowConnector(UiComponents.Direction.RIGHT),
                steps.get(2));
        flow.getStyleClass().add("statement-flow");
        flow.getStyleClass().add("model-statement-flow");
        flow.setMaxHeight(Region.USE_PREF_SIZE);
        flow.setMaxWidth(Region.USE_PREF_SIZE);

        StackPane panelHost = new StackPane();
        panelHost.getChildren().addAll(panels);
        VBox.setVgrow(panelHost, Priority.ALWAYS);
        getChildren().addAll(flow, panelHost);
        steps.get(1).setDisable(true);
        steps.get(2).setDisable(true);
        showStep(0);
        restoreCodeFolder();
    }

    /**
     * Muestra el panel del paso indicado si dicho paso está habilitado.
     *
     * <p>Al abrir el diagrama, desplaza su visor al inicio para mostrarlo desde la esquina
     * superior izquierda.</p>
     *
     * @param index índice del paso que se quiere mostrar
     */
    private void showStep(int index) {
        if (steps.get(index).isDisabled()) {
            return;
        }
        showStepPanels(panels, steps, index);
        if (index == 2) {
            Platform.runLater(() -> {
                diagramScroll.applyCss();
                diagramScroll.layout();
                diagramScroll.setHvalue(diagramScroll.getHmin());
                diagramScroll.setVvalue(diagramScroll.getVmin());
            });
        }
    }

    /**
     * Abre el selector de carpeta Java y muestra la carpeta elegida.
     *
     * <p>Si se cancela el diálogo no cambia la selección. Si la ruta elegida no es una carpeta,
     * presenta un error en el estado de selección.</p>
     */
    private void selectFolder() {
        File folder = chooseCodeFolder.apply(getScene() == null ? null : getScene().getWindow());
        if (folder == null) {
            return;
        }
        if (!folder.isDirectory()) {
            showStatus(selectionStatus, "La ruta seleccionada no es una carpeta.", true);
            return;
        }
        showCodeFolder(folder.toPath().toAbsolutePath().normalize(), true);
    }

    /**
     * Restaura la carpeta guardada en el contexto si todavía existe y es legible.
     */
    private void restoreCodeFolder() {
        if (workflow == null) {
            return;
        }
        Path savedFolder = workflow.getSelectedCodeFolder();
        if (savedFolder != null && Files.isDirectory(savedFolder) && Files.isReadable(savedFolder)) {
            showCodeFolder(savedFolder, false);
        }
    }

    /**
     * Actualiza la interfaz para una carpeta de código y carga su árbol de contenido en segundo plano.
     *
     * <p>Si la carpeta acaba de seleccionarse, la registra en el contexto e invalida el modelo
     * generado anteriormente. Si se está restaurando una selección guardada, intenta restaurar
     * también el modelo una vez cargado el árbol.</p>
     *
     * @param selectedFolder carpeta Java que se mostrará
     * @param persistSelection {@code true} para guardar la selección en el contexto e invalidar
     *                         el modelo anterior; {@code false} para restaurarla
     */
    private void showCodeFolder(Path selectedFolder, boolean persistSelection) {
        sourceFolder = selectedFolder;
        if (persistSelection && workflow != null) {
            workflow.selectCodeFolder(sourceFolder);
        }
            Path folderName = sourceFolder.getFileName();
            selectedFolderName.setText(folderName == null || folderName.toString().isBlank()
                    ? sourceFolder.toString() : folderName.toString());
        selectedFolderPath.setText(sourceFolder.toString());
        selectedFolderCard.setVisible(true);
        selectedFolderCard.setManaged(true);
        selectedFolderCard.pseudoClassStateChanged(SELECTED, true);
        if (persistSelection) {
            invalidateModel();
        }
        folderTree.setRoot(null);
        codeViewer.clear();
        setCodeBrowserVisible(true);
        folderTreeStatus.setVisible(true);
        folderTreeStatus.setManaged(true);
        folderTreeStatus.setText("Leyendo contenido de la carpeta...");
        showStatus(selectionStatus, persistSelection
            ? "Leyendo contenido de la carpeta seleccionada..."
            : "Leyendo contenido de la carpeta guardada...", false);
        steps.get(0).pseudoClassStateChanged(COMPLETED, true);
        steps.get(1).setDisable(false);
        loadingFolderContents = true;
        updateControls();
        runTask(() -> readFolderTree(selectedFolder), root -> {
            TreeItem<FolderEntry> treeRoot = toTreeItem(root);
            expandTree(treeRoot);
            folderTree.setRoot(treeRoot);
            folderTreeStatus.setText("Contenido de la carpeta cargado.");
            showStatus(selectionStatus,
                    "Carpeta de código fuente seleccionada. Puedes continuar con el paso 2: Obtener modelo.", false);
        }, failure -> {
            logger.error("MODEL_CODE_FOLDER_TREE_ERROR | No se pudo leer el contenido de la carpeta.", failure);
            String detail = failure.getMessage() == null
                    ? failure.getClass().getSimpleName() : failure.getMessage();
            folderTreeStatus.setText("No se pudo mostrar el contenido: " + detail);
            showStatus(selectionStatus, "Carpeta seleccionada, pero no se pudo mostrar su contenido: "
                    + detail + ". Puedes intentar obtener el modelo en el paso 2.", true);
        }, () -> {
            loadingFolderContents = false;
            updateControls();
            if (folderTree.getRoot() != null && !persistSelection) {
                restoreGeneratedModel();
            }
        });
    }

    /**
     * Restaura el JSON del último modelo generado y actualiza su visor y diagrama.
     *
     * <p>Si el modelo no está disponible o no se puede leer o interpretar, deja un mensaje que
     * invita a volver a extraerlo.</p>
     */
    private void restoreGeneratedModel() {
        Path modelPath = workflow == null ? null : workflow.getGeneratedCodeModel();
        if (modelPath == null) {
            return;
        }
        try {
            String json = Files.readString(modelPath, StandardCharsets.UTF_8);
            ProjectModel model = ModelIO.fromJson(json);
            showGeneratedModel(modelPath);
            if (generatedModelViewer == null) {
                return;
            }
            outputFilename.setText(modelPath.getFileName().toString());
            outputFolderLabel.setText(modelPath.getParent().toString());
            configureManagerSelection(model);
            steps.get(1).pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("completed"), true);
            steps.get(2).setDisable(false);
            steps.get(2).pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("completed"), true);
            showStatus(extractionStatus, "Modelo generado restaurado desde: " + modelPath, false);
        } catch (IOException | RuntimeException exception) {
            showStatus(extractionStatus,
                    "No se pudo restaurar el modelo guardado. Vuelve a obtener el modelo.", true);
        }
    }

    /**
     * Extrae el modelo de la carpeta Java seleccionada y coordina las actualizaciones de interfaz.
     *
     * <p>La tarea calcula la huella de los ficheros de código Java antes y después del análisis, rechaza una
     * extracción si no encuentra archivos o tipos Java, y cancela si los ficheros de código Java cambian durante
     * el proceso. Si termina correctamente, guarda un JSON nuevo, registra sus huellas en el
     * contexto cuando existe y prepara el diagrama y las candidatas de clase gestora.</p>
     *
     * <p>La llamada no hace nada si no hay carpeta seleccionada o si ya hay una carga o extracción
     * en curso. Los errores se registran y se presentan en el estado de extracción.</p>
     */
    private void extractModel() {
        if (sourceFolder == null || extracting || loadingFolderContents) {
            return;
        }
        Path folder = sourceFolder;
        Path destination = outputFolder;
        invalidateModel();
        extracting = true;
        updateControls();
        showStatus(extractionStatus, "Analizando los ficheros Java de la carpeta seleccionada...", false);

        runTask(() -> {
            String sourceHashBefore = WorkflowFileHashes.calculate(folder);
            ProjectModel model = new ProjectParser().parse(folder);
            if (model.source().filesParsed() == 0) {
                throw new IOException("No se encontraron ficheros .java en la carpeta seleccionada.");
            }
            if (model.types().isEmpty()) {
                throw new IOException("No se pudieron extraer tipos Java de los ficheros encontrados.");
            }
            String sourceHashAfter = WorkflowFileHashes.calculate(folder);
            if (!sourceHashBefore.equals(sourceHashAfter)) {
                throw new IOException("La carpeta Java cambió durante la extracción. Vuelve a obtener el modelo.");
            }
            String json = ModelIO.toJson(model);
            Files.createDirectories(destination);
            Path resultPath = uniqueOutputPath(destination.resolve(JavaModelOutput.fileName(folder)));
            Files.writeString(resultPath, json, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
            String modelHash = WorkflowFileHashes.calculate(resultPath);
            return new ExtractedModel(model, json, resultPath, sourceHashAfter, modelHash);
        }, result -> {
            showGeneratedModel(result.outputPath());
            if (workflow != null) {
                workflow.recordCodeModel(result.outputPath(), result.sourceHash(), result.modelHash());
            }
            configureManagerSelection(result.model());
            String warnings = result.model().source().warnings().isEmpty()
                    ? "" : " Se encontraron " + result.model().source().warnings().size() + " aviso(s).";
            showStatus(extractionStatus,
                    "Modelo obtenido correctamente. Puedes continuar con el paso 3: Diagrama de clases.\n"
                    + result.model().types().size()
                    + " tipo(s) en " + result.model().source().filesParsed() + " fichero(s)." + warnings
                    + "\nResultado: " + result.outputPath(), false);
            steps.get(1).pseudoClassStateChanged(COMPLETED, true);
            steps.get(2).setDisable(false);
        }, failure -> {
            logger.error("MODEL_CODE_EXTRACTION_ERROR | No se pudo obtener o guardar el modelo.", failure);
            String detail = failure.getMessage() == null
                    ? failure.getClass().getSimpleName() : failure.getMessage();
            showStatus(extractionStatus, "No se pudo obtener el modelo: " + detail, true);
        }, () -> {
            extracting = false;
            updateControls();
        });
    }

    /**
     * Abre el visor del JSON generado y actualiza su nombre, ubicación y visibilidad.
     *
     * <p>Si no se puede crear el visor, registra el error y deja la interfaz sin actualizar.</p>
     *
     * @param modelPath ruta del modelo JSON que se mostrará
     */
    private void showGeneratedModel(Path modelPath) {
        try {
            generatedModelViewer = new JsonEditorViewer(modelPath, false);
        } catch (IOException exception) {
            logger.error("MODEL_CODE_VIEWER_ERROR | No se pudo mostrar el modelo generado.", exception);
            return;
        }
        outputFilename.setText(modelPath.getFileName().toString());
        outputFolderLabel.setText(modelPath.toAbsolutePath().normalize().getParent().toString());
        generatedModel.getChildren().setAll(generatedModelViewer.getView());
        generatedModel.setVisible(true);
        generatedModel.setManaged(true);
    }

    /**
     * Devuelve el visor asociado al modelo generado, principalmente para comprobar la vista.
     *
     * @return visor actual, o {@code null} si todavía no se ha mostrado un modelo
     */
    JsonEditorViewer generatedModelViewer() {
        return generatedModelViewer;
    }

    /**
     * Invalida el modelo y el diagrama visibles, y restablece los controles de extracción.
     *
     * <p>No elimina archivos de salida ni borra directamente las referencias del contexto.</p>
     */
    private void invalidateModel() {
        steps.get(2).setDisable(true);
        steps.get(1).pseudoClassStateChanged(COMPLETED, false);
        steps.get(2).pseudoClassStateChanged(COMPLETED, false);
        generatedModel.getChildren().clear();
        generatedModelViewer = null;
        showStatus(extractionStatus, "", false);
        generatedModel.setVisible(false);
        generatedModel.setManaged(false);
        classDiagram.setModel(null);
        showStatus(diagramStatus, "", false);
        managerSelector.getItems().clear();
        managerSelector.setValue(null);
        managerSelector.setVisible(false);
        managerSelector.setManaged(false);
        managerSelectionPrompt.setVisible(false);
        managerSelectionPrompt.setManaged(false);
    }

    /**
     * Configura el diagrama y el selector cuando hay varias candidatas a clase gestora empatadas.
     *
     * <p>La candidata detectada se usa como selección inicial si forma parte del empate.
     * Si no hay empate, el selector y su indicación permanecen ocultos.</p>
     *
     * @param model modelo extraído que contiene el análisis de clase gestora
     */
    private void configureManagerSelection(ProjectModel model) {
        List<ManagerCandidate> candidates = managerCandidates(model);
        double highestScore = candidates.stream()
                .mapToDouble(ManagerCandidate::score)
                .max()
                .orElse(Double.NaN);
        List<ManagerCandidate> tiedCandidates = candidates.stream()
                .filter(candidate -> Double.compare(candidate.score(), highestScore) == 0)
                .toList();
        boolean tie = tiedCandidates.size() > 1;
        ManagerCandidate detected = model.analysis() == null ? null : model.analysis().managerClass();
        classDiagram.setModel(model, detected == null ? null : detected.id());
        showStatus(diagramStatus, "Diagrama de clases generado correctamente. Flujo completado.", false);
        managerSelector.setItems(FXCollections.observableArrayList(tiedCandidates));
        managerSelector.setVisible(tie);
        managerSelector.setManaged(tie);
        managerSelectionPrompt.setVisible(tie);
        managerSelectionPrompt.setManaged(tie);

        if (tie && detected != null && tiedCandidates.stream().anyMatch(candidate -> candidate.id().equals(detected.id()))) {
            managerSelector.setValue(detected);
        } else {
            managerSelector.setValue(null);
        }
    }

    /**
     * Reúne, deduplica y ordena la candidata a clase gestora detectada y sus alternativas.
     *
     * @param model modelo cuyo análisis aporta las candidatas
     * @return candidatas con identificador, ordenadas por puntuación descendente y luego por ID
     */
    private static List<ManagerCandidate> managerCandidates(ProjectModel model) {
        if (model.analysis() == null || model.analysis().managerClass() == null) {
            return List.of();
        }
        List<ManagerCandidate> candidates = new ArrayList<>();
        candidates.add(model.analysis().managerClass());
        candidates.addAll(model.analysis().alternatives());
        return candidates.stream()
                .filter(candidate -> candidate.id() != null)
                .collect(java.util.stream.Collectors.toMap(
                        ManagerCandidate::id, candidate -> candidate, (first, ignored) -> first,
                        java.util.LinkedHashMap::new))
                .values().stream()
                .sorted(Comparator.comparingDouble(ManagerCandidate::score).reversed()
                        .thenComparing(ManagerCandidate::id))
                .toList();
    }

    /**
     * Construye la etiqueta de una candidata para mostrarla en el selector.
     *
     * <p>Usa el nombre de tipo si es único en el modelo; si hay nombres repetidos o no se encuentra
     * el tipo, muestra el identificador. Añade el nivel de confianza de la candidata.</p>
     *
     * @param candidate candidata que se representará
     * @return nombre o identificador de clase seguido de su nivel de confianza
     */
    private String managerOptionLabel(ManagerCandidate candidate) {
        TypeInfo type = classDiagram.getModel() == null ? null : classDiagram.getModel().types().stream()
                .filter(item -> item.id().equals(candidate.id()))
                .findFirst()
                .orElse(null);
        String name = type == null || type.name() == null ? candidate.id() : type.name();
        if (type != null) {
            String simpleName = name;
            if (classDiagram.getModel().types().stream()
                    .filter(item -> simpleName.equals(item.name()))
                    .count() > 1) {
                name = candidate.id();
            }
        }
        return name + " — certeza " + switch (candidate.confidence()) {
            case HIGH -> "alta";
            case MEDIUM -> "media";
            case LOW -> "baja";
        };
    }

    /**
     * Habilita o deshabilita acciones según haya una carga o extracción en curso.
     */
    private void updateControls() {
        boolean busy = extracting || loadingFolderContents;
        selectFolderButton.setDisable(busy);
        extractModelButton.setDisable(busy || sourceFolder == null);
        changeOutputFolderButton.setDisable(busy);
        openOutputFolderButton.setDisable(busy);
        steps.get(0).setDisable(busy);
        steps.get(1).setDisable(busy || sourceFolder == null);
    }

    /**
     * Muestra u oculta conjuntamente el árbol de archivos y el visor de código fuente.
     *
     * @param visible {@code true} para mostrar y gestionar el navegador
     */
    private void setCodeBrowserVisible(boolean visible) {
        codeBrowser.setVisible(visible);
        codeBrowser.setManaged(visible);
        folderTree.setVisible(visible);
        folderTree.setManaged(visible);
    }

    /**
     * Lee recursivamente el contenido de una carpeta para construir el árbol del navegador.
     *
     * <p>Ordena primero las subcarpetas y luego los archivos, ambos alfabéticamente sin distinguir
     * mayúsculas. No sigue enlaces simbólicos a directorios.</p>
     *
     * @param directory carpeta cuyo contenido se leerá
     * @return entrada raíz con sus subcarpetas y archivos
     * @throws IOException si no se puede listar alguna carpeta
     */
    private static FolderEntry readFolderTree(Path directory) throws IOException {
        List<Path> children;
        try (var entries = Files.list(directory)) {
            children = entries.sorted(Comparator
                    .comparing((Path path) -> !Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS))
                    .thenComparing(path -> path.getFileName().toString(), String.CASE_INSENSITIVE_ORDER))
                    .toList();
        }
        List<FolderEntry> childEntries = new ArrayList<>(children.size());
        for (Path child : children) {
            boolean childDirectory = Files.isDirectory(child, LinkOption.NOFOLLOW_LINKS);
            childEntries.add(childDirectory
                    ? readFolderTree(child)
                    : new FolderEntry(child.getFileName().toString(), child, false, List.of()));
        }
        String name = directory.getFileName() == null ? directory.toString() : directory.getFileName().toString();
        return new FolderEntry(name, directory, true, childEntries);
    }

    /**
     * Convierte una entrada del árbol de archivos en un nodo JavaFX con sus descendientes.
     *
     * @param entry entrada que se convertirá
     * @return nodo JavaFX equivalente
     */
    private static TreeItem<FolderEntry> toTreeItem(FolderEntry entry) {
        TreeItem<FolderEntry> item = new TreeItem<>(entry);
        entry.children().stream().map(ModelFromCodeSection::toTreeItem).forEach(item.getChildren()::add);
        return item;
    }

    /**
     * Expande recursivamente un nodo y todos sus descendientes en el árbol JavaFX.
     *
     * @param item nodo que se expandirá
     */
    private static void expandTree(TreeItem<FolderEntry> item) {
        item.setExpanded(true);
        item.getChildren().forEach(ModelFromCodeSection::expandTree);
    }

    /**
     * Representa una carpeta o archivo del árbol mostrado en el navegador de código.
     *
     * @param name nombre visible de la entrada
     * @param path ruta correspondiente en el sistema de archivos
     * @param directory {@code true} si la entrada representa una carpeta
     * @param children entradas hijas; una copia inmutable evita cambios posteriores
     */
    private record FolderEntry(String name, Path path, boolean directory, List<FolderEntry> children) {
        /**
         * Sustituye la lista de descendientes por una copia inmutable.
         */
        private FolderEntry {
            children = List.copyOf(children);
        }
    }

    /**
     * Obtiene la carpeta predeterminada para guardar modelos Java extraídos.
     *
     * @return directorio predeterminado definido por {@link JavaModelOutput}
     */
    private static Path defaultOutputDirectory() {
        return JavaModelOutput.defaultDirectory();
    }

    /**
     * Abre el selector de carpeta de salida y actualiza la ruta si el usuario elige otra.
     *
     * <p>Los modelos ya generados no se mueven al cambiar la carpeta.</p>
     */
    private void changeOutputFolder() {
        File folder = chooseOutputFolder.apply(getScene() == null ? null : getScene().getWindow(), outputFolder);
        if (folder != null) {
            outputFolder = folder.toPath().toAbsolutePath().normalize();
            outputFolderLabel.setText(outputFolder.toString());
            showStatus(extractionStatus, "Carpeta de salida actualizada. Los resultados anteriores no se han movido.",
                    false);
        }
    }

    /**
     * Solicita abrir la carpeta de salida actual en el explorador del sistema.
     *
     * <p>Si no se puede abrir, registra el error y lo muestra en el estado de extracción.</p>
     */
    private void openOutputFolder() {
        Path folder = outputFolder;
        openOutputFolder(folder, () -> { }, failure -> {
                    logger.error("MODEL_CODE_OPEN_OUTPUT_ERROR | No se pudo abrir la carpeta de salida.", failure);
                    showStatus(extractionStatus, "No se pudo abrir la carpeta de salida: " + folder, true);
                }, () -> { });
    }

    /**
     * Agrupa los resultados de una extracción antes de actualizarlos en la interfaz.
     *
     * @param model modelo de clases extraído
     * @param json representación JSON serializada del modelo
     * @param outputPath ruta del archivo JSON guardado
     * @param sourceHash huella de los ficheros de código Java tras completar el análisis
     * @param modelHash huella del archivo JSON generado
     */
    private record ExtractedModel(ProjectModel model, String json, Path outputPath, String sourceHash,
                                  String modelHash) { }
}
