package com.crud2gui.desktop.teacher.sections;

import com.crud2gui.desktop.teacher.TeacherWorkflowContext;
import com.crud2gui.desktop.ui.Section;
import com.crud2gui.desktop.ui.UiComponents;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.PathElement;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Representa el contexto de trabajo docente como un diagrama de etapas y archivos.
 *
 * <p>Organiza el modelo de referencia y el código fuente en dos ramas que confluyen en
 * la validación y continúan hacia la revisión CRUD. Muestra las selecciones, su origen,
 * las huellas disponibles y los avisos de archivos modificados o inaccesibles. El
 * contexto se consulta sin modificarlo; {@link #refresh()} reconstruye su presentación.
 *
 * <p>La vista y sus actualizaciones deben ejecutarse en el hilo de JavaFX.
 */
public final class TeacherContextSection extends Section {

    private final TeacherWorkflowContext workflow;
    private final Pane connectorLayer = new Pane();
    private final VBox flowContent = new VBox();
    private final Map<String, VBox> stages = new LinkedHashMap<>();
    private final StackPane diagram = new StackPane() {
        /** Distribuye las etapas antes de redibujar los conectores con sus posiciones actuales. */
        @Override
        protected void layoutChildren() {
            super.layoutChildren();
            layoutTree(flowContent);
            drawConnectors();
        }
    };

    /**
     * Crea la vista sin acción adicional en la cabecera.
     *
     * @param workflow contexto que proporciona los archivos y el estado del flujo docente
     * @throws NullPointerException si el contexto es {@code null}
     */
    public TeacherContextSection(TeacherWorkflowContext workflow) {
        super("CONTEXTO", "Contexto", "Ficheros asociados a las etapas del trabajo docente.");
        this.workflow = Objects.requireNonNull(workflow, "workflow");
        initialize();
    }

    /**
     * Crea la vista con una acción de reinicio en la cabecera.
     *
     * @param workflow contexto que proporciona los archivos y el estado del flujo docente
     * @param resetButton botón configurado por el panel para reiniciar el contexto
     * @throws NullPointerException si el contexto o el botón son {@code null}
     */
    public TeacherContextSection(TeacherWorkflowContext workflow, Button resetButton) {
        super("CONTEXTO", "Contexto", "Ficheros asociados a las etapas del trabajo docente.", resetButton);
        this.workflow = Objects.requireNonNull(workflow, "workflow");
        getChildren().get(0).getStyleClass().add("context-section-header");
        initialize();
    }

    /** Prepara las capas del diagrama y construye su contenido inicial. */
    private void initialize() {
        diagram.setId("teacher-context-diagram");
        diagram.getStyleClass().add("workflow-context-diagram");
        connectorLayer.setId("teacher-context-connectors");
        connectorLayer.setMouseTransparent(true);
        flowContent.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        diagram.getChildren().setAll(connectorLayer, flowContent);
        VBox.setVgrow(diagram, Priority.ALWAYS);
        getChildren().add(diagram);
        refresh();
    }

    /**
     * Reconstruye las ramas, etapas e indicadores a partir del contexto actual y solicita
     * una nueva distribución de los conectores.
     */
    public void refresh() {
        stages.clear();
        VBox statement = lane("MODELO DE REFERENCIA", "Modelo de datos válido para la validación");
        addStage(statement, "statement-pdf", "Enunciado original", "PDF", workflow.getRecordedStatementPdf(),
            "Todavía no se ha seleccionado un PDF.");
        Path extractedText = workflow.getRecordedExtractedText();
        Path filteredText = workflow.getRecordedFilteredText();
        Path selectedText = workflow.getSelectedStatementText();
        boolean manualText = workflow.isStatementTextManual() && selectedText != null;
        VBox extracted = stage("statement-extracted", "Texto del enunciado", "TXT", extractedText,
            "Todavía no se ha extraído el texto.", null);
        if (extractedText != null) {
            addStageBadge(extracted, "statement-extracted",
                manualText && selectedText.equals(extractedText) ? "SELECCIONADO" : "GENERADO", extractedText);
        }
        statement.getChildren().add(extracted);

        boolean manualFiltered = manualText && !selectedText.equals(extractedText);
        Path displayedText = manualFiltered ? selectedText : filteredText;
        VBox filtered = stage("statement-filtered", "Texto filtrado", "TXT", displayedText,
            "Todavía no se ha generado ni seleccionado el texto filtrado.", null);
        if (displayedText != null) {
            addStageBadge(filtered, "statement-filtered", manualFiltered ? "SELECCIONADO" : "GENERADO",
                displayedText);
        }
        if (manualFiltered && filteredText != null && !filteredText.equals(selectedText)) {
            filtered.getChildren().add(UiComponents.contextSecondaryFile(
                "teacher-context-statement-filtered-generated", "GENERADO", filteredText,
                workflow.getFileHash(filteredText), workflow.isFileChanged(filteredText)));
        }
        statement.getChildren().add(filtered);
        VBox inferredModel = stage("statement-model", "Modelo inferido del enunciado", "JSON",
            workflow.getRecordedGeneratedStatementModel(), "Todavía no se ha generado el modelo.", null);
        if (workflow.getRecordedGeneratedStatementModel() != null) {
            addStageBadge(inferredModel, "statement-model",
                !workflow.isStatementModelOriginKnown() ? "ORIGEN DESCONOCIDO"
                    : workflow.isStatementModelLocal() ? "SELECCIONADO" : "GENERADO",
                workflow.getRecordedGeneratedStatementModel());
        }
        inferredModel.getChildren().add(promptInput(workflow.getSelectedPromptFile()));
        statement.getChildren().add(inferredModel);
        statement.getChildren().add(modelStage("statement-refined-model", "Modelo revisado del enunciado",
            "Modelo del enunciado seleccionado", workflow.getRecordedConfirmedStatementModel(),
            workflow.getSelectedInferredModel(), workflow.isInferredModelManual(),
            "Todavía no se ha confirmado ni seleccionado un modelo."));

        VBox code = lane("CÓDIGO FUENTE", "Fuentes Java y modelo generado");
        addStage(code, "code-folder", "Clases de código Java", "CARPETA", workflow.getRecordedCodeFolder(),
            "Todavía no se ha seleccionado una carpeta.");
        code.getChildren().add(modelStage("code-model", "Modelo obtenido del código", "Modelo de código seleccionado",
            workflow.getRecordedCodeModel(), workflow.getSelectedJavaModel(), workflow.isJavaModelManual(),
            "Todavía no se ha generado ni seleccionado un modelo."));

        Path validationReport = workflow.getRecordedValidationReport();
        VBox validation = stage("validation-report", "Validación de modelos", "INFORME JSON",
            validationReport, "Todavía no se ha generado el informe.", null);
        if (validationReport != null) {
            // Añade la insignia de estado de validación y la insignia de origen del informe
            addStageBadge(validation, "validation-report", "GENERADO", validationReport);
        }
        HBox validationHeader = (HBox) validation.getChildren().get(0);
        validationHeader.setMaxWidth(Double.MAX_VALUE);
        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);
        validationHeader.getChildren().addAll(headerSpacer, UiComponents.validationStatusBadge(
            workflow.getValidationStatus(), "teacher-context-validation-status"));
        validation.getChildren().add(validationInputs());
        Path review = workflow.getRecordedCrudReview();
        VBox crud = stage("crud", "CRUD", "JSON / JAVA", review,
                "Todavía no se ha guardado la revisión CRUD.", null);
        crud.getChildren().setAll(crud.getChildren().get(0),
                UiComponents.contextCrudRows("teacher-context-stage-crud", review));
        if (review != null) {
            addStageBadge(crud, "crud", "GENERADO", review);
        }

        GridPane branches = new GridPane();
        branches.setHgap(20);
        branches.getStyleClass().add("workflow-context-branches");
        ColumnConstraints statementColumn = new ColumnConstraints();
        statementColumn.setPercentWidth(50);
        statementColumn.setHgrow(Priority.ALWAYS);
        ColumnConstraints codeColumn = new ColumnConstraints();
        codeColumn.setPercentWidth(50);
        codeColumn.setHgrow(Priority.ALWAYS);
        branches.getColumnConstraints().setAll(statementColumn, codeColumn);
        GridPane.setHgrow(statement, Priority.ALWAYS);
        GridPane.setHgrow(code, Priority.ALWAYS);
        GridPane.setFillWidth(statement, true);
        GridPane.setFillWidth(code, true);
        branches.add(statement, 0, 0);
        branches.add(code, 1, 0);
        statement.setMaxWidth(Double.MAX_VALUE);
        code.setMaxWidth(Double.MAX_VALUE);
        Region mergeArea = new Region();
        mergeArea.setId("teacher-context-merge-area");
        mergeArea.setMinHeight(40);
        mergeArea.setPrefHeight(48);
        VBox.setVgrow(mergeArea, Priority.ALWAYS);
        Region outputGap = new Region();
        outputGap.setId("teacher-context-output-gap");
        outputGap.setMinHeight(24);
        outputGap.setPrefHeight(28);
        flowContent.getChildren().setAll(branches, mergeArea, validation, outputGap, crud);
        StackPane.setAlignment(flowContent, Pos.TOP_LEFT);
        StackPane.setAlignment(connectorLayer, Pos.TOP_LEFT);
        diagram.requestLayout();
    }

    /**
     * Crea la cabecera y el contenedor de una rama del diagrama.
     *
     * @param title título visible de la rama
     * @param description explicación del contenido de la rama
     * @return contenedor al que se pueden añadir las etapas
     */
    private VBox lane(String title, String description) {
        Label heading = new Label(title);
        heading.getStyleClass().add("workflow-context-lane-title");
        Label subtitle = new Label(description);
        subtitle.getStyleClass().add("workflow-context-lane-description");
        VBox lane = new VBox(22, heading, subtitle);
        lane.getStyleClass().add("workflow-context-lane");
        return lane;
    }

    /**
     * Compone las filas de los modelos de código y enunciado empleados para validar.
     *
     * @return contenedor de las entradas de validación
     */
    private VBox validationInputs() {
        VBox inputs = new VBox(6,
            validationInput("MODELO OBTENIDO DEL CODIGO", "code",
                workflow.isJavaModelManual() ? workflow.getSelectedJavaModel() : workflow.getRecordedCodeModel(),
                workflow.isJavaModelManual()),
            validationInput("MODELO INFERIDO DEL ENUNCIADO", "statement",
                workflow.isInferredModelManual() ? workflow.getSelectedInferredModel()
                    : workflow.getRecordedConfirmedStatementModel(),
                workflow.isInferredModelManual()));
        inputs.getStyleClass().add("workflow-context-validation-inputs");
        return inputs;
    }

    /**
     * Construye la fila del prompt con su nombre, localización y avisos disponibles.
     *
     * @param prompt ruta del prompt seleccionado, o {@code null} si no se ha seleccionado
     * @return fila informativa del prompt
     */
    private HBox promptInput(Path prompt) {
        Label badge = new Label("PROMPT");
        badge.setId("teacher-context-model-prompt-badge");
        badge.getStyleClass().addAll("workflow-context-input-badge", "workflow-context-input-prompt");
        Label fileName = new Label(prompt == null ? "Sin prompt seleccionado" : filename(prompt));
        fileName.setId("teacher-context-model-prompt-file");
        fileName.getStyleClass().add("workflow-context-input-file");
        fileName.setWrapText(true);
        fileName.setMinWidth(0);
        HBox row = new HBox(8, badge, fileName, UiComponents.revealFileButton(
            "teacher-context-model-prompt-reveal", prompt));
        addInputHashBadges(row, "model-prompt", prompt);
        if (prompt != null && (!Files.isRegularFile(prompt) || !Files.isReadable(prompt))) {
            Label unavailable = UiComponents.contextUnavailableLabel();
            unavailable.setId("teacher-context-model-prompt-unavailable");
            row.getChildren().add(unavailable);
        }
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    /**
     * Construye una fila para uno de los modelos de entrada de la validación.
     *
     * @param text texto de la insignia que identifica el modelo
     * @param id identificador de la entrada, usado en los identificadores de sus controles
     * @param model ruta del modelo, o {@code null} si no hay selección
     * @param manual indica si el modelo se seleccionó manualmente
     * @return fila con el modelo y sus indicadores de disponibilidad y huella
     */
    private HBox validationInput(String text, String id, Path model, boolean manual) {
        Label badge = new Label(text);
        badge.setId("teacher-context-validation-input-" + id + "-badge");
        badge.getStyleClass().addAll("workflow-context-input-badge", "workflow-context-input-" + id);
        Label fileName = new Label(model == null ? "Sin modelo seleccionado" : filename(model));
        fileName.setId("teacher-context-validation-input-" + id + "-file");
        fileName.getStyleClass().add("workflow-context-input-file");
        fileName.setWrapText(true);
        fileName.setMinWidth(0);
        HBox row = new HBox(8, badge, fileName, UiComponents.revealFileButton(
            "teacher-context-validation-input-" + id + "-reveal", model));
        addInputHashBadges(row, "validation-input-" + id, model);
        if (model != null) {
            if (manual) {
                row.getChildren().add(UiComponents.contextOriginBadge(
                    "teacher-context-validation-input-" + id + "-origin", "SELECCIONADO"));
            }
            if (!Files.isRegularFile(model) || !Files.isReadable(model)) {
                row.getChildren().add(UiComponents.contextUnavailableLabel());
            }
        }
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    /**
     * Añade a una fila las insignias de huella y modificación disponibles para un archivo.
     *
     * @param row fila de entrada que recibe las insignias
     * @param id identificador usado para los controles añadidos
     * @param file archivo al que corresponde la huella, o {@code null}
     */
    private void addInputHashBadges(HBox row, String id, Path file) {
        String hash = workflow.getFileHash(file);
        if (hash != null) {
            row.getChildren().add(row.getChildren().size() - 1,
                UiComponents.contextFileHashBadge("teacher-context-" + id + "-hash", hash));
        }
        if (workflow.isFileChanged(file)) {
            row.getChildren().add(row.getChildren().size() - 1,
                UiComponents.contextFileChangedBadge("teacher-context-" + id + "-changed"));
        }
    }

    /**
     * Añade a la cabecera de una etapa el origen y los indicadores de huella del archivo.
     *
     * @param stage bloque de la etapa
     * @param id identificador de la etapa
     * @param text origen que se mostrará en la insignia
     * @param file archivo asociado a la etapa
     */
    private void addStageBadge(VBox stage, String id, String text, Path file) {
        HBox header = (HBox) stage.getChildren().get(0);
        Node unavailable = header.lookup("#teacher-context-stage-" + id + "-unavailable");
        header.getChildren().remove(unavailable);
        header.getChildren().add(UiComponents.contextOriginBadge("teacher-context-stage-" + id + "-origin", text));
        String hash = workflow.getFileHash(file);
        if (hash != null) {
            header.getChildren().add(UiComponents.contextFileHashBadge(
                "teacher-context-stage-" + id + "-hash", hash));
        }
        if (workflow.isFileChanged(file)) {
            header.getChildren().add(UiComponents.contextFileChangedBadge(
                "teacher-context-stage-" + id + "-changed"));
        }
        if (unavailable != null) {
            header.getChildren().add(unavailable);
        }
    }

    /**
     * Crea una etapa de modelo, priorizando la selección manual cuando existe y mostrando
     * también el modelo generado si es diferente.
     *
     * @param id identificador de la etapa
     * @param generatedTitle título para el modelo generado
     * @param selectedTitle título para el modelo seleccionado manualmente
     * @param generated ruta del modelo generado, o {@code null}
     * @param selected ruta del modelo seleccionado, o {@code null}
     * @param manual indica si la selección es manual
     * @param emptyMessage texto que se muestra si no hay modelo
     * @return bloque de la etapa de modelo
     */
    private VBox modelStage(String id, String generatedTitle, String selectedTitle, Path generated, Path selected,
                            boolean manual, String emptyMessage) {
        boolean selectedManually = manual && selected != null;
        Path displayed = selectedManually ? selected : generated;
        VBox result = stage(id, selectedManually ? selectedTitle : generatedTitle, "JSON", displayed, emptyMessage, null);
        if (displayed != null) {
            addStageBadge(result, id, selectedManually ? "SELECCIONADO" : "GENERADO", displayed);
        }
        if (selectedManually && generated != null && !generated.equals(selected)) {
            result.getChildren().add(UiComponents.contextSecondaryFile(
                "teacher-context-" + id + "-generated", "GENERADO", generated,
                workflow.getFileHash(generated), workflow.isFileChanged(generated)));
        }
        return result;
    }

    /**
     * Añade a una rama una etapa de entrada y marca su origen cuando tiene archivo.
     *
     * @param lane rama que recibe la etapa
     * @param id identificador de la etapa
     * @param title título visible
     * @param type tipo de archivo o carpeta mostrado en la insignia
     * @param file archivo o carpeta de entrada, o {@code null}
     * @param emptyMessage texto que se muestra si no hay archivo
     */
    private void addStage(VBox lane, String id, String title, String type, Path file, String emptyMessage) {
        VBox input = stage(id, title, type, file, emptyMessage, null);
        if (file != null) {
            addStageBadge(input, id, "ENTRADA", file);
        }
        lane.getChildren().add(input);
    }

    /**
     * Crea y registra una etapa con su archivo, ubicación, acción para abrir la carpeta
     * e indicación de estado pendiente o archivo inaccesible.
     *
     * @param id identificador de la etapa y clave usada por los conectores
     * @param title título visible
     * @param type tipo de archivo o carpeta mostrado en la insignia
     * @param file ruta asociada a la etapa, o {@code null}
     * @param emptyMessage texto que se muestra si no hay archivo
     * @param details descripción adicional opcional, o {@code null}
     * @return bloque visual de la etapa
     */
    private VBox stage(String id, String title, String type, Path file, String emptyMessage, String details) {
        Label marker = UiComponents.contextStageTypeBadge("teacher-context-stage-" + id + "-type", type);
        Label heading = new Label(title);
        heading.getStyleClass().add("workflow-context-stage-title");
        HBox header = new HBox(10, marker, heading);
        header.setAlignment(Pos.CENTER_LEFT);

        Label artifact = new Label(file == null ? emptyMessage : filename(file));
        artifact.setId("teacher-context-stage-" + id + "-file");
        artifact.getStyleClass().add(file == null
            ? "workflow-context-stage-empty" : "workflow-context-stage-file");
        artifact.setWrapText(true);
        Path locationPath = file == null ? null : file.toAbsolutePath().normalize();
        if (locationPath != null && !"CARPETA".equals(type) && locationPath.getParent() != null) {
            locationPath = locationPath.getParent();
        }
        Label location = new Label(locationPath == null ? "" : locationPath.toString());
        location.setId("teacher-context-stage-" + id + "-path");
        location.getStyleClass().add("workflow-context-stage-path");
        location.setWrapText(true);
        location.setVisible(file != null);
        location.setManaged(file != null);

        artifact.setMinWidth(0);
        artifact.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(artifact, Priority.ALWAYS);
        HBox artifactRow = new HBox(8, artifact, UiComponents.revealFileButton(
            "teacher-context-stage-" + id + "-reveal", file));
        artifactRow.setAlignment(Pos.CENTER_LEFT);
        VBox block = new VBox(8, header, artifactRow, location);
        block.setId("teacher-context-stage-" + id);
        block.getStyleClass().add("workflow-context-stage");
        if (file == null) {
            block.getStyleClass().add("workflow-context-stage-pending");
        } else if (!("CARPETA".equals(type) ? Files.isDirectory(file) : Files.isRegularFile(file))
                || !Files.isReadable(file)) {
            Label unavailable = UiComponents.contextUnavailableLabel();
            unavailable.setId("teacher-context-stage-" + id + "-unavailable");
            header.getChildren().add(unavailable);
        }
        if (details != null) {
            Label detail = new Label(details);
            detail.getStyleClass().add("workflow-context-stage-details");
            detail.setWrapText(true);
            block.getChildren().add(detail);
        }
        block.setMaxWidth(Double.MAX_VALUE);
        stages.put(id, block);
        return block;
    }

    /**
     * Redibuja las flechas entre etapas, la unión de las ramas y la conexión hacia CRUD
     * usando las posiciones actuales del diagrama.
     */
    private void drawConnectors() {
        if (diagram.getScene() == null || stages.isEmpty()) {
            return;
        }
        List<Node> connectors = new ArrayList<>();
        addVerticalArrow(connectors, "statement-pdf", "statement-extracted", "statement-pdf-text");
        addVerticalArrow(connectors, "statement-extracted", "statement-filtered", "statement-text-filtered");
        addVerticalArrow(connectors, "statement-filtered", "statement-model", "statement-filtered-model");
        addVerticalArrow(connectors, "statement-model", "statement-refined-model", "statement-refined-model");
        addVerticalArrow(connectors, "code-folder", "code-model", "code-folder-model");

        Bounds statementModel = bounds(stages.get("statement-refined-model"));
        Bounds codeModel = bounds(stages.get("code-model"));
        Bounds validation = bounds(stages.get("validation-report"));
        Bounds mergeArea = bounds(diagram.lookup("#teacher-context-merge-area"));
        double joinX = validation.getMinX() + validation.getWidth() / 2;
        double joinY = mergeArea.getMinY() + mergeArea.getHeight() / 2;
        connectors.add(branchToMerge("teacher-context-merge-statement", statementModel, joinX, joinY));
        connectors.add(branchToMerge("teacher-context-merge-code", codeModel, joinX, joinY));
        connectors.add(verticalArrow("teacher-context-validation-arrow", joinX, joinY,
                validation.getMinY()));
        Bounds crud = bounds(stages.get("crud"));
        connectors.add(verticalArrow("teacher-context-crud-arrow",
                validation.getMinX() + validation.getWidth() / 2, validation.getMaxY(), crud.getMinY()));

        Circle junction = new Circle(joinX, joinY, 4, Color.web("#087e65"));
        junction.setId("teacher-context-merge-junction");
        junction.setMouseTransparent(true);
        connectors.add(junction);
        connectorLayer.getChildren().setAll(connectors);
    }

    /**
     * Añade a la lista una flecha vertical entre dos etapas registradas.
     *
     * @param connectors lista que recibe la flecha
     * @param fromId identificador de la etapa de origen
     * @param toId identificador de la etapa de destino
     * @param connectorId sufijo del identificador visual de la flecha
     */
    private void addVerticalArrow(List<Node> connectors, String fromId, String toId, String connectorId) {
        Bounds from = bounds(stages.get(fromId));
        Bounds to = bounds(stages.get(toId));
        connectors.add(verticalArrow("teacher-context-arrow-" + connectorId,
                to.getMinX() + to.getWidth() / 2, from.getMaxY(), to.getMinY()));
    }

    /**
     * Traza la línea que une una rama con el punto de convergencia.
     *
     * @param id identificador visual de la línea
     * @param source límites de la etapa de origen en coordenadas de la capa de conectores
     * @param joinX coordenada horizontal de la unión
     * @param joinY coordenada vertical de la unión
     * @return línea de conexión de la rama
     */
    private javafx.scene.shape.Path branchToMerge(String id, Bounds source, double joinX, double joinY) {
        double sourceX = source.getMinX() + source.getWidth() / 2;
        javafx.scene.shape.Path path = connectorPath(id,
                new MoveTo(sourceX, source.getMaxY()),
                new LineTo(sourceX, joinY),
                new LineTo(joinX, joinY));
        path.getStyleClass().add("workflow-context-merge-connector");
        return path;
    }

    /**
     * Crea una flecha vertical con punta en el extremo inferior.
     *
     * @param id identificador visual de la flecha
     * @param x coordenada horizontal de la línea
     * @param startY coordenada vertical de inicio
     * @param endY coordenada vertical del destino
     * @return trazado de la flecha
     */
    private javafx.scene.shape.Path verticalArrow(String id, double x, double startY, double endY) {
        double tipY = endY - 1;
        double headLength = 9;
        double headHalfWidth = 6;
        return connectorPath(id,
                new MoveTo(x, startY),
                new LineTo(x, tipY),
                new MoveTo(x - headHalfWidth, tipY - headLength),
                new LineTo(x, tipY),
                new LineTo(x + headHalfWidth, tipY - headLength));
    }

    /**
     * Crea un trazado decorativo con el estilo común de los conectores.
     *
     * @param id identificador visual del trazado
     * @param elements segmentos y movimientos que definen su geometría
     * @return trazado configurado para no interceptar eventos del ratón
     */
    private javafx.scene.shape.Path connectorPath(String id, PathElement... elements) {
        javafx.scene.shape.Path path = new javafx.scene.shape.Path(elements);
        path.setId(id);
        path.getStyleClass().add("workflow-context-connector");
        path.setFill(Color.TRANSPARENT);
        path.setStroke(Color.web("#087e65"));
        path.setStrokeWidth(2.5);
        path.setStrokeLineCap(StrokeLineCap.ROUND);
        path.setStrokeLineJoin(StrokeLineJoin.ROUND);
        path.setMouseTransparent(true);
        return path;
    }

    /**
     * Convierte los límites de un nodo al sistema de coordenadas de la capa de conectores.
     *
     * @param node nodo cuyos límites se necesitan
     * @return límites expresados en coordenadas de la capa de conectores
     */
    private Bounds bounds(Node node) {
        return connectorLayer.sceneToLocal(node.localToScene(node.getBoundsInLocal()));
    }

    /**
     * Distribuye recursivamente un nodo y sus descendientes antes de calcular los conectores.
     *
     * @param parent raíz del subárbol que se va a distribuir
     */
    private void layoutTree(Parent parent) {
        parent.layout();
        for (Node child : parent.getChildrenUnmodifiable()) {
            if (child instanceof Parent nested) {
                layoutTree(nested);
            }
        }
    }

    /**
     * Obtiene el nombre visible de una ruta, conservando la ruta completa si no tiene nombre.
     *
     * @param path ruta que se va a mostrar, o {@code null}
     * @return nombre del archivo, representación de la ruta o {@code pendiente} si es nula
     */
    private static String filename(Path path) {
        if (path == null) {
            return "pendiente";
        }
        Path name = path.getFileName();
        return name == null ? path.toString() : name.toString();
    }
}