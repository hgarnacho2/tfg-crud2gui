package com.crud2gui.desktop.student.sections;

import com.crud2gui.desktop.student.StudentWorkflowContext;
import com.crud2gui.desktop.ui.Section;
import com.crud2gui.desktop.ui.UiComponents;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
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
 * Presenta el contexto de trabajo del alumno como un diagrama del flujo de código y validación.
 *
 * <p>La vista organiza los ficheros de código Java y el modelo generado en una rama, y el modelo de
 * referencia en otra. Ambas convergen en el informe de validación y continúan hacia la etapa
 * CRUD. Muestra las rutas registradas, el origen de los archivos, sus huellas disponibles y las
 * diferencias detectadas al recuperar el contexto. No modifica el estado del flujo: lee
 * {@link StudentWorkflowContext} y reconstruye la presentación cuando se llama a
 * {@link #refresh()}.</p>
 *
 * <p>Como los controles y conectores pertenecen a JavaFX, la instancia debe crearse y actualizarse
 * en el hilo de la aplicación JavaFX.</p>
 */
public final class StudentContextSection extends Section {

    /** Contexto consultado para representar los archivos y el estado del flujo. */
    private final StudentWorkflowContext workflow;
    /** Capa decorativa que contiene las flechas entre las etapas. */
    private final Pane connectorLayer = new Pane();
    /** Contenedor de las ramas y etapas del diagrama. */
    private final VBox flowContent = new VBox();
    /** Etapas indexadas por identificador para calcular los conectores. */
    private final Map<String, VBox> stages = new LinkedHashMap<>();
    /** Superpone el contenido y los conectores y actualiza sus posiciones al distribuirlos. */
    private final StackPane diagram = new StackPane() {
        /**
         * Distribuye el contenido y actualiza las líneas para que unan las posiciones actuales
         * de las etapas del diagrama.
         */
        @Override
        protected void layoutChildren() {
            super.layoutChildren();
            layoutTree(flowContent);
            drawConnectors();
        }
    };

    /**
     * Crea la vista del contexto y dibuja su estado actual.
     *
     * @param workflow contexto de trabajo del alumno que proporciona rutas, estado y huellas
     * @throws NullPointerException si {@code workflow} es {@code null}
     */
    public StudentContextSection(StudentWorkflowContext workflow) {
        super("Contexto", "Contexto", "Ficheros asociados al flujo de código y validación.");
        this.workflow = Objects.requireNonNull(workflow, "workflow");
        initialize();
    }

    /**
     * Crea la vista del contexto con una acción de reinicio en la cabecera.
     *
     * @param workflow contexto de trabajo del alumno que proporciona rutas, estado y huellas
     * @param resetButton botón configurado por el panel para reiniciar el contexto
     * @throws NullPointerException si el contexto o el botón son {@code null}
     */
    public StudentContextSection(StudentWorkflowContext workflow, Button resetButton) {
        super("Contexto", "Contexto", "Ficheros asociados al flujo de código y validación.", resetButton);
        this.workflow = Objects.requireNonNull(workflow, "workflow");
        getChildren().get(0).getStyleClass().add("context-section-header");
        initialize();
    }

    /** Prepara las capas del diagrama y construye su contenido inicial. */
    private void initialize() {
        diagram.setId("student-context-diagram");
        diagram.getStyleClass().add("workflow-context-diagram");
        connectorLayer.setId("student-context-connectors");
        connectorLayer.setMouseTransparent(true);
        flowContent.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        diagram.getChildren().setAll(connectorLayer, flowContent);
        VBox.setVgrow(diagram, Priority.ALWAYS);
        getChildren().add(diagram);
        refresh();
    }

    /**
     * Reconstruye las ramas, etapas, insignias y conectores usando el estado actual del contexto.
     *
     * <p>Se debe llamar después de que cambie el contexto para reflejar sus nuevas rutas,
     * selecciones, estado de validación o huellas.</p>
     */
    public void refresh() {
        stages.clear();
        VBox codeLane = lane("CÓDIGO FUENTE", "Fuentes Java y modelo generado");
        Label codeLaneTitle = (Label) codeLane.getChildren().get(0);
        codeLaneTitle.setId("student-context-code-lane-title");
        codeLaneTitle.getStyleClass().add("student-context-code-lane-title");
        Label codeLaneDescription = (Label) codeLane.getChildren().get(1);
        codeLaneDescription.setId("student-context-code-lane-description");
        codeLaneDescription.getStyleClass().add("student-context-lane-description");
        addStage(codeLane, "code-folder", "Clases de código Java", "CARPETA",
                workflow.getRecordedCodeFolder(), "Todavía no se ha seleccionado una carpeta.");
        Path generatedModel = workflow.getRecordedCodeModel();
        Path selectedModel = selectedJavaModel();
        boolean manualModel = workflow.isJavaModelManual() && selectedModel != null;
        Path displayedModel = manualModel ? selectedModel : generatedModel;
        VBox codeModel = stage("code-model", manualModel ? "Modelo de código seleccionado"
                : "Modelo de datos obtenido del código", "JSON", displayedModel,
                "Todavía no se ha generado ni seleccionado un modelo.", null);
        if (displayedModel != null) {
            addStageBadge(codeModel, "code-model", manualModel ? "SELECCIONADO" : "GENERADO");
            addStageHashBadge(codeModel, "code-model", displayedModel);
        }
        if (manualModel && generatedModel != null && !generatedModel.equals(selectedModel)) {
            codeModel.getChildren().add(UiComponents.contextSecondaryFile(
                "student-context-code-model-generated", "GENERADO", generatedModel,
                workflow.getFileHash(generatedModel), workflow.isFileChanged(generatedModel)));
        }
        codeLane.getChildren().add(codeModel);
        Path validationReport = workflow.getRecordedValidationReport();
        VBox validation = stage("validation-report", "Validación del modelo", "INFORME JSON",
            validationReport, "Todavía no se ha generado el informe.", null);
        if (validationReport != null) {
            addStageBadge(validation, "validation-report", "GENERADO");
            addStageHashBadge(validation, "validation-report", validationReport);
        }
        javafx.scene.layout.HBox validationHeader = (javafx.scene.layout.HBox) validation.getChildren().get(0);
        validationHeader.setMaxWidth(Double.MAX_VALUE);
        Region headerSpacer = new Region();
        javafx.scene.layout.HBox.setHgrow(headerSpacer, Priority.ALWAYS);
        validationHeader.getChildren().addAll(headerSpacer, UiComponents.validationStatusBadge(
            workflow.getValidationStatus(), "student-context-validation-status"));
        validation.getChildren().add(validationInputs());
        Path review = workflow.getRecordedCrudReview();
        VBox crud = stage("crud", "CRUD", "JSON / JAVA", review,
            "Todavía no se ha guardado la revisión CRUD.", null);
        crud.getChildren().setAll(crud.getChildren().get(0),
                UiComponents.contextCrudRows("student-context-stage-crud", review));
        if (review != null) {
            addStageBadge(crud, "crud", "GENERADO");
            addStageHashBadge(crud, "crud", review);
        }

        VBox referenceLane = lane("MODELO DE REFERENCIA", "Modelo de datos válido para la comparación");
        Label referenceLaneTitle = (Label) referenceLane.getChildren().get(0);
        referenceLaneTitle.getStyleClass().add("student-context-reference-lane-title");
        Label referenceLaneDescription = (Label) referenceLane.getChildren().get(1);
        referenceLaneDescription.setId("student-context-reference-lane-description");
        referenceLaneDescription.getStyleClass().add("student-context-lane-description");
        Path referenceModel = selectedInferredModel();
        VBox reference = stage("valid-model", "Modelo de datos válido", "JSON",
                referenceModel, "Todavía no se ha seleccionado un modelo válido.", null);
        if (referenceModel != null) {
            if (workflow.isInferredModelManual()) {
                addStageBadge(reference, "valid-model", "SELECCIONADO");
            }
            addStageHashBadge(reference, "valid-model", referenceModel);
        }
        referenceLane.getChildren().add(reference);

        GridPane branches = new GridPane();
        branches.setHgap(20);
        branches.setVgap(20);
        branches.getStyleClass().add("workflow-context-branches");
        ColumnConstraints codeColumn = new ColumnConstraints();
        codeColumn.setPercentWidth(50);
        codeColumn.setHgrow(Priority.ALWAYS);
        ColumnConstraints referenceColumn = new ColumnConstraints();
        referenceColumn.setPercentWidth(50);
        referenceColumn.setHgrow(Priority.ALWAYS);
        branches.getColumnConstraints().setAll(codeColumn, referenceColumn);
        GridPane.setHgrow(codeLane, Priority.ALWAYS);
        GridPane.setHgrow(referenceLane, Priority.ALWAYS);
        GridPane.setFillWidth(codeLane, true);
        GridPane.setFillWidth(referenceLane, true);
        branches.add(codeLane, 0, 0);
        branches.add(referenceLane, 1, 0);
        branches.add(validation, 0, 1);
        GridPane.setColumnSpan(validation, 2);
        GridPane.setHgrow(validation, Priority.ALWAYS);
        GridPane.setFillWidth(validation, true);
        branches.add(crud, 0, 2);
        GridPane.setColumnSpan(crud, 2);
        GridPane.setHgrow(crud, Priority.ALWAYS);
        GridPane.setFillWidth(crud, true);
        codeLane.setMaxWidth(Double.MAX_VALUE);
        referenceLane.setMaxWidth(Double.MAX_VALUE);
        validation.setMaxWidth(Double.MAX_VALUE);
        crud.setMaxWidth(Double.MAX_VALUE);
        flowContent.getChildren().setAll(branches);
        StackPane.setAlignment(flowContent, Pos.TOP_LEFT);
        StackPane.setAlignment(connectorLayer, Pos.TOP_LEFT);
        diagram.requestLayout();
    }

    /**
     * Crea una columna visual para agrupar etapas relacionadas del flujo.
     *
     * @param title título de la rama
     * @param description explicación breve de su contenido
     * @return columna con encabezado, descripción y estilo de rama del contexto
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
     * Añade a una rama una etapa de entrada, su insignia de origen y, si está registrada, su
     * huella y estado de modificación.
     *
     * @param lane rama que recibirá la etapa
     * @param id identificador base de la etapa y de sus controles
     * @param title título visible de la etapa
     * @param type tipo de artefacto mostrado, por ejemplo {@code CARPETA} o {@code JSON}
     * @param file ruta del artefacto; {@code null} representa una entrada aún no seleccionada
     * @param emptyMessage texto que se muestra cuando no hay artefacto
     */
    private void addStage(VBox lane, String id, String title, String type, Path file, String emptyMessage) {
        VBox input = stage(id, title, type, file, emptyMessage, null);
        if (file != null) {
            addStageBadge(input, id, "ENTRADA");
            addStageHashBadge(input, id, file);
        }
        lane.getChildren().add(input);
    }

    /**
     * Añade a una rama una etapa que incluye detalles visuales adicionales.
     *
     * <p>Esta sobrecarga no asigna automáticamente insignias de origen ni de huella; se utiliza
     * cuando la etapa necesita una composición específica.</p>
     *
     * @param lane rama que recibirá la etapa
     * @param id identificador base de la etapa y de sus controles
     * @param title título visible de la etapa
     * @param type tipo de artefacto mostrado
     * @param file ruta del artefacto, o {@code null} si todavía no está disponible
     * @param emptyMessage texto que se muestra cuando no hay artefacto
     * @param details nodo opcional con información complementaria
     */
    private void addStage(VBox lane, String id, String title, String type, Path file,
                          String emptyMessage, Node details) {
        lane.getChildren().add(stage(id, title, type, file, emptyMessage, details));
    }

    /**
     * Construye las dos filas que identifican los modelos usados como entradas de validación.
     *
     * @return columna con los modelos de código y de referencia, sus insignias y accesos al archivo
     */
    private VBox validationInputs() {
        VBox inputs = new VBox(6,
                validationInput("CODIGO", "code", selectedJavaModel(), workflow.isJavaModelManual()),
                validationInput("ENUNCIADO", "statement", selectedInferredModel(), workflow.isInferredModelManual()));
        inputs.getStyleClass().add("workflow-context-validation-inputs");
        return inputs;
    }

    /**
     * Crea una fila de entrada de validación con nombre, huella, origen manual y disponibilidad.
     *
     * @param label texto de la categoría de entrada
     * @param id identificador que distingue la entrada de código de la de enunciado
     * @param model ruta del modelo asociado, o {@code null} si no hay selección
     * @param manual {@code true} si el usuario eligió explícitamente el modelo
     * @return fila con la categoría, el archivo y sus indicadores
     */
    private HBox validationInput(String label, String id, Path model, boolean manual) {
        Label badge = new Label(label);
        badge.setId("student-context-validation-input-" + id + "-badge");
        badge.getStyleClass().addAll("workflow-context-input-badge", "workflow-context-input-" + id);
        Label fileName = new Label(model == null ? "Sin modelo seleccionado" : filename(model));
        fileName.setId("student-context-validation-input-" + id + "-file");
        fileName.getStyleClass().add("workflow-context-input-file");
        fileName.setWrapText(true);
        fileName.setMinWidth(0);
        HBox row = new HBox(8, badge, fileName,
            UiComponents.revealFileButton("student-context-validation-input-" + id + "-reveal", model));
        addValidationInputHashBadges(row, id, model);
        if (model != null) {
            if (manual) {
                row.getChildren().add(UiComponents.contextOriginBadge(
                    "student-context-validation-input-" + id + "-origin", "SELECCIONADO"));
            }
            if (!Files.isRegularFile(model) || !Files.isReadable(model)) {
                row.getChildren().add(UiComponents.contextUnavailableLabel());
            }
        }
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    /**
     * Inserta junto al nombre de un modelo su huella guardada y el aviso de modificación, si
     * corresponde.
     *
     * <p>Los indicadores se insertan antes del botón que abre la carpeta contenedora.</p>
     *
     * @param row fila de validación que recibirá los indicadores
     * @param id identificador de la entrada, usado para generar IDs estables
     * @param model ruta cuyo estado de huella se consulta
     */
    private void addValidationInputHashBadges(HBox row, String id, Path model) {
        String hash = workflow.getFileHash(model);
        if (hash != null) {
            row.getChildren().add(row.getChildren().size() - 1,
                UiComponents.contextFileHashBadge("student-context-validation-input-" + id + "-hash", hash));
        }
        if (workflow.isFileChanged(model)) {
            row.getChildren().add(row.getChildren().size() - 1,
                UiComponents.contextFileChangedBadge("student-context-validation-input-" + id + "-changed"));
        }
    }

    /**
     * Obtiene el modelo Java que debe mostrarse en la vista.
     *
     * <p>Si la selección es manual, devuelve la ruta registrada incluso si ya no está disponible,
     * para que el diagrama pueda señalarla. En otro caso utiliza la referencia al último
     * modelo generado, aunque el archivo ya no esté disponible.</p>
     *
     * @return ruta del modelo seleccionado o sugerido, o {@code null} si no hay ninguna
     */
    private Path selectedJavaModel() {
        return workflow.isJavaModelManual() ? workflow.getRecordedJavaModel() : workflow.getRecordedCodeModel();
    }

    /**
     * Obtiene el modelo de referencia que debe mostrarse en la vista.
     *
     * <p>Si la selección es manual, devuelve la ruta registrada incluso si ya no está disponible,
     * para que el diagrama pueda señalarla. En otro caso utiliza la sugerencia disponible del
     * contexto.</p>
     *
     * @return ruta del modelo de referencia seleccionado o sugerido, o {@code null} si no hay ninguna
     */
    private Path selectedInferredModel() {
        return workflow.isInferredModelManual()
                ? workflow.getRecordedInferredModel() : workflow.getSelectedInferredModel();
    }

    /**
     * Añade a la cabecera de una etapa una insignia que identifica el origen de su artefacto.
     *
     * @param stage etapa cuya cabecera recibirá la insignia
     * @param id identificador base de la etapa
     * @param text estado de origen aceptado por {@link UiComponents#contextOriginBadge(String, String)}
     */
    private void addStageBadge(VBox stage, String id, String text) {
        HBox header = (HBox) stage.getChildren().get(0);
        header.getChildren().add(UiComponents.contextOriginBadge("student-context-stage-" + id + "-origin", text));
    }

    /**
     * Añade a la cabecera de una etapa la huella abreviada y el aviso de modificación, cuando
     * el contexto dispone de esa información.
     *
     * @param stage etapa cuya cabecera recibirá los indicadores
     * @param id identificador base de la etapa
     * @param file ruta del archivo o carpeta cuya huella se consulta
     */
    private void addStageHashBadge(VBox stage, String id, Path file) {
        HBox header = (HBox) stage.getChildren().get(0);
        Node unavailable = header.lookup("#student-context-stage-" + id + "-unavailable");
        header.getChildren().remove(unavailable);
        String hash = workflow.getFileHash(file);
        if (hash != null) {
            header.getChildren().add(UiComponents.contextFileHashBadge(
                "student-context-stage-" + id + "-hash", hash));
        }
        if (workflow.isFileChanged(file)) {
            header.getChildren().add(UiComponents.contextFileChangedBadge(
                "student-context-stage-" + id + "-changed"));
        }
        if (unavailable != null) {
            header.getChildren().add(unavailable);
        }
    }

    /**
     * Construye una etapa del diagrama con encabezado, artefacto, ruta y detalles opcionales.
     *
     * <p>La etapa se registra por su identificador para que el cálculo de conectores pueda
     * localizarla después del layout.</p>
     *
     * @param id identificador único de la etapa dentro del diagrama
     * @param title título visible
     * @param type etiqueta del tipo de artefacto
     * @param file ruta del artefacto, o {@code null} si está pendiente
     * @param emptyMessage mensaje para una etapa sin artefacto
     * @param details nodo opcional con información adicional
     * @return contenedor de la etapa con sus controles visuales
     */
    private VBox stage(String id, String title, String type, Path file, String emptyMessage, Node details) {
        Label marker = UiComponents.contextStageTypeBadge("student-context-stage-" + id + "-type", type);
        Label heading = new Label(title);
        heading.getStyleClass().add("workflow-context-stage-title");
        javafx.scene.layout.HBox header = new javafx.scene.layout.HBox(10, marker, heading);
        header.setAlignment(Pos.CENTER_LEFT);

        Label artifact = new Label(file == null ? emptyMessage : filename(file));
        artifact.setId("student-context-stage-" + id + "-file");
        artifact.getStyleClass().add(file == null
                ? "workflow-context-stage-empty" : "workflow-context-stage-file");
        artifact.setWrapText(true);
        Path locationPath = file == null ? null : file.toAbsolutePath().normalize();
        if (locationPath != null && !"CARPETA".equals(type) && locationPath.getParent() != null) {
            locationPath = locationPath.getParent();
        }
        Label location = new Label(locationPath == null ? "" : locationPath.toString());
        location.setId("student-context-stage-" + id + "-path");
        location.getStyleClass().add("workflow-context-stage-path");
        location.setWrapText(true);
        location.setVisible(file != null);
        location.setManaged(file != null);

        artifact.setMinWidth(0);
        artifact.setMaxWidth(Double.MAX_VALUE);
        javafx.scene.layout.HBox.setHgrow(artifact, Priority.ALWAYS);
        javafx.scene.layout.HBox artifactRow = new javafx.scene.layout.HBox(8, artifact,
            UiComponents.revealFileButton("student-context-stage-" + id + "-reveal", file));
        artifactRow.setAlignment(Pos.CENTER_LEFT);
        VBox block = new VBox(8, header, artifactRow, location);
        block.setId("student-context-stage-" + id);
        block.getStyleClass().add("workflow-context-stage");
        if (file == null) {
            block.getStyleClass().add("workflow-context-stage-pending");
        } else if (!("CARPETA".equals(type) ? Files.isDirectory(file) : Files.isRegularFile(file))
                || !Files.isReadable(file)) {
            Label unavailable = UiComponents.contextUnavailableLabel();
            unavailable.setId("student-context-stage-" + id + "-unavailable");
            header.getChildren().add(unavailable);
        }
        if (details != null) {
            block.getChildren().add(details);
        }
        block.setMaxWidth(Double.MAX_VALUE);
        stages.put(id, block);
        return block;
    }

    /**
     * Redibuja las flechas que conectan las etapas después de un cambio de layout.
     *
     * <p>No dibuja nada mientras el diagrama carezca de escena o de etapas registradas.</p>
     */
    private void drawConnectors() {
        if (diagram.getScene() == null || stages.isEmpty()) {
            return;
        }
        List<Node> connectors = new ArrayList<>();
        addVerticalArrow(connectors, "code-folder", "code-model", "student-context-code-model-arrow");
        addVerticalArrow(connectors, "code-model", "validation-report", "student-context-validation-arrow");
        addVerticalArrow(connectors, "valid-model", "validation-report", "student-context-reference-arrow");
        addVerticalArrow(connectors, "validation-report", "crud", "student-context-crud-arrow");
        connectorLayer.getChildren().setAll(connectors);
    }

    /**
     * Añade una flecha vertical entre dos etapas registradas.
     *
     * @param connectors lista de formas a la que se añadirá la flecha
     * @param fromId identificador de la etapa de origen
     * @param toId identificador de la etapa de destino
     * @param connectorId identificador de la forma creada
     */
    private void addVerticalArrow(List<Node> connectors, String fromId, String toId, String connectorId) {
        Bounds from = bounds(stages.get(fromId));
        Bounds to = bounds(stages.get(toId));
        double x = from.getMinX() + from.getWidth() / 2;
        double tipY = to.getMinY() - 1;
        double headLength = 9;
        double headHalfWidth = 6;
        connectors.add(connectorPath(connectorId,
                new MoveTo(x, from.getMaxY()),
                new LineTo(x, tipY),
                new MoveTo(x - headHalfWidth, tipY - headLength),
                new LineTo(x, tipY),
                new LineTo(x + headHalfWidth, tipY - headLength)));
    }

    /**
     * Crea una forma de JavaFX para un conector decorativo del diagrama.
     *
     * @param id identificador de la forma
     * @param elements segmentos y puntos que definen su geometría
     * @return ruta con el estilo de conector, sin relleno ni captura de eventos del ratón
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
     * Convierte los límites locales de un nodo al sistema de coordenadas de la capa de conectores.
     *
     * @param node nodo del que se obtendrán los límites
     * @return límites del nodo expresados en las coordenadas de {@code connectorLayer}
     */
    private Bounds bounds(Node node) {
        return connectorLayer.sceneToLocal(node.localToScene(node.getBoundsInLocal()));
    }

    /**
     * Ejecuta el layout del nodo y recorre recursivamente sus descendientes.
     *
     * <p>Se usa antes de calcular los conectores para disponer de los límites actualizados de cada
     * etapa anidada.</p>
     *
     * @param parent raíz del subárbol que se organizará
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
     * Obtiene el nombre final de una ruta para mostrarlo en una etapa.
     *
     * @param path ruta del artefacto, o {@code null}
     * @return nombre del último componente, {@code pendiente} si la ruta es nula o la ruta misma
     *         si no tiene nombre final
     */
    private static String filename(Path path) {
        if (path == null) {
            return "pendiente";
        }
        Path name = path.getFileName();
        return name == null ? path.toString() : name.toString();
    }
}