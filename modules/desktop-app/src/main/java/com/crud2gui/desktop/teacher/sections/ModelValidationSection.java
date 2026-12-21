package com.crud2gui.desktop.teacher.sections;

import com.crud2gui.common.env.DotEnv;
import com.crud2gui.common.path.OutputDirectoryResolver;
import com.crud2gui.modelvalidator.ModelComparisonMain;
import com.crud2gui.modelvalidator.ValidationOptions;
import com.crud2gui.desktop.workflow.WorkflowFileHashes;
import com.crud2gui.desktop.workflow.WorkflowContext;
import com.crud2gui.desktop.ui.Section;
import com.crud2gui.desktop.ui.FileDialogs;
import com.crud2gui.desktop.ui.UiComponents;
import com.crud2gui.desktop.ui.ValidationOptionsView;
import com.crud2gui.desktop.workflow.ValidationStatus;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import javafx.beans.binding.Bindings;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.BiFunction;
import java.util.function.Supplier;

public class ModelValidationSection extends Section {

    private final List<Button> steps;
    private final List<VBox> panels;
    private final WorkflowContext workflow;
    private ModelJsonSelection sourceSelection;
    private ModelJsonSelection inferredSelection;
        private final BiFunction<Window, Path, File> chooseOutputFolder;
        private Path outputFolder;
        private Path actualModelFile;
        private Path expectedModelFile;
        private final Label outputName = UiComponents.labelWithGraphic("Informe JSON",
            List.of("statement-file-name"), UiComponents.label("JSON", List.of("statement-file-badge")), 12);
        private final Label outputPath = UiComponents.label("", List.of("statement-file-path"));
        private final Button changeFolder = UiComponents.actionButton("Cambiar carpeta de salida",
            List.of("statement-change-folder", "secondary-button"), this::changeOutputFolder);
        private final Button openFolder = UiComponents.actionButton("Abrir carpeta de salida",
            List.of("statement-open-folder", "secondary-button"), this::openOutputFolder);
        private final Button validateModels = UiComponents.actionButton("Validar modelos",
            List.of("statement-select"), () -> compareModels(actualModelFile, expectedModelFile));
    private final Label validationStatus = UiComponents.statusLabel("model-validation-status");
    private final StackPane resultHost = new StackPane();
    private final ValidationOptionsView optionsView;

    public ModelValidationSection() {
        this((WorkflowContext) null);
    }

    public ModelValidationSection(WorkflowContext workflow) {
        this(ModelJsonSelection::chooseJson, workflow);
    }

    public ModelValidationSection(String breadcrumb, WorkflowContext workflow) {
        this(breadcrumb, ModelJsonSelection::chooseJson, ModelValidationSection::defaultReportOutputDirectory,
                (owner, current) -> FileDialogs.chooseDirectory(
                        owner, current, "Carpeta de salida de los informes de validación"), workflow);
    }

    private ModelValidationSection(Function<Window, File> chooseFile, WorkflowContext workflow) {
        this(chooseFile, ModelValidationSection::defaultReportOutputDirectory, workflow);
    }

    private ModelValidationSection(Function<Window, File> chooseFile, Supplier<Path> reportOutputDirectory,
                                  WorkflowContext workflow) {
        this(chooseFile, reportOutputDirectory, (owner, current) -> FileDialogs.chooseDirectory(
                owner, current, "Carpeta de salida de los informes de validación"), workflow);
    }

    ModelValidationSection(Function<Window, File> chooseFile) {
        this(chooseFile, ModelValidationSection::defaultReportOutputDirectory, (WorkflowContext) null);
    }

    ModelValidationSection(Function<Window, File> chooseFile, Supplier<Path> reportOutputDirectory) {
        this(chooseFile, reportOutputDirectory, (owner, current) -> FileDialogs.chooseDirectory(
            owner, current, "Carpeta de salida de los informes de validación"), null);
        }

        ModelValidationSection(Function<Window, File> chooseFile, Supplier<Path> reportOutputDirectory,
            BiFunction<Window, Path, File> chooseOutputFolder) {
        this(chooseFile, reportOutputDirectory, chooseOutputFolder, null);
        }

        private ModelValidationSection(Function<Window, File> chooseFile, Supplier<Path> reportOutputDirectory,
            BiFunction<Window, Path, File> chooseOutputFolder, WorkflowContext workflow) {
            this("VALIDAR MODELOS", chooseFile, reportOutputDirectory, chooseOutputFolder, workflow);
        }

        private ModelValidationSection(String breadcrumb, Function<Window, File> chooseFile,
                                      Supplier<Path> reportOutputDirectory,
                                      BiFunction<Window, Path, File> chooseOutputFolder,
                                      WorkflowContext workflow) {
            super(breadcrumb, "Validar modelos",
            "Selecciona los modelos JSON de código y enunciado para preparar su validación.");
        Objects.requireNonNull(chooseFile, "chooseFile");
        this.workflow = workflow;
        outputFolder = Objects.requireNonNull(reportOutputDirectory.get(), "reportOutputDirectory")
            .toAbsolutePath().normalize();
        this.chooseOutputFolder = Objects.requireNonNull(chooseOutputFolder, "chooseOutputFolder");
        optionsView = new ValidationOptionsView(loadInitialOptions());
        outputPath.setText(outputFolder.toString());
        outputPath.setId("model-validation-output-path");
        outputName.setId("model-validation-output-name");
        changeFolder.setId("model-validation-change-output-folder");
        openFolder.setId("model-validation-open-output-folder");
        validateModels.setId("model-validation-run");
        validateModels.setDisable(true);
        steps = List.of(
                UiComponents.stepButton(0, "MODELO FUENTE JAVA", "Modelo extra\u00eddo del c\u00f3digo", this::showStep),
                UiComponents.stepButton(1, "MODELO INFERIDO ENUNCIADO", "Modelo del enunciado", this::showStep),
                UiComponents.stepButton(2, "RESULTADO DE LA VALIDACI\u00d3N", "Resultado", this::showStep));
        steps.get(0).setId("model-validation-step-java");
        steps.get(1).setId("model-validation-step-statement");
        steps.get(2).setId("model-validation-step-result");
        steps.get(1).setDisable(true);
        steps.get(2).setDisable(true);

        sourceSelection = new ModelJsonSelection("model-validation-java",
                "Modelo fuente Java", "JSON extra\u00eddo de los fuentes Java.", selected -> {
                    actualModelFile = selected;
                    if (workflow != null) {
                        workflow.selectJavaModel(selected);
                    }
                    invalidateResult();
                    expectedModelFile = inferredSelection.getSelectedFile();
                    updateSelectionState();
            }, chooseFile,
            "Modelo cargado correctamente. Puedes continuar con el paso 2: Modelo inferido enunciado.");
        inferredSelection = new ModelJsonSelection("model-validation-statement",
                "Modelo inferido enunciado", "JSON del modelo inferido a partir del enunciado.",
            selected -> {
                invalidateResult();
                actualModelFile = sourceSelection.getSelectedFile();
                expectedModelFile = selected;
                if (workflow != null) {
                    workflow.selectInferredModel(selected);
                }
                updateSelectionState();
            }, chooseFile,
            "Modelo inferido cargado correctamente. Puedes continuar con el paso 3: Resultado de la validación.");
        Label resultTitle = UiComponents.label("Resultado de la validación", List.of("validation-block-title"));
        resultTitle.setId("model-validation-result-title");
        VBox resultGroup = new VBox(14, resultTitle, resultHost);
        resultGroup.visibleProperty().bind(Bindings.isNotEmpty(resultHost.getChildren()));
        resultGroup.managedProperty().bind(resultGroup.visibleProperty());
        VBox result = UiComponents.vBox(List.of("model-validation-result-panel"),
            UiComponents.label("Configuración del validador", List.of("validation-block-title")), optionsView,
            UiComponents.label("Salida", List.of("validation-block-title")),
                UiComponents.outputSettings(outputName, outputPath, changeFolder, openFolder),
            validateModels, validationStatus, resultGroup);
        VBox sourcePanel = UiComponents.surface(sourceSelection);
        VBox inferredPanel = UiComponents.surface(inferredSelection);
        VBox.setVgrow(sourceSelection, Priority.ALWAYS);
        VBox.setVgrow(inferredSelection, Priority.ALWAYS);
        sourceSelection.setMaxHeight(Double.MAX_VALUE);
        inferredSelection.setMaxHeight(Double.MAX_VALUE);
        panels = List.of(sourcePanel, inferredPanel, UiComponents.surface(result));
        for (VBox panel : panels) {
            panel.setMaxHeight(Double.MAX_VALUE);
            StackPane.setAlignment(panel, javafx.geometry.Pos.TOP_LEFT);
        }
        HBox flow = new HBox(8,
                steps.get(0), UiComponents.arrowConnector(UiComponents.Direction.RIGHT),
                steps.get(1), UiComponents.arrowConnector(UiComponents.Direction.RIGHT), steps.get(2));
        flow.getStyleClass().addAll("statement-flow", "model-statement-flow");
        flow.setMaxWidth(Region.USE_PREF_SIZE);
        StackPane panelHost = new StackPane();
        panelHost.getChildren().addAll(panels);
        VBox.setVgrow(panelHost, Priority.ALWAYS);
        getChildren().addAll(flow, panelHost);
        showStep(0);
        if (workflow != null) {
            sourceSelection.setRestoredFile(workflow.getSelectedJavaModel(), workflow.isJavaModelManual());
            inferredSelection.setRestoredFile(workflow.getSelectedInferredModel(),
                    workflow.isInferredModelManual());
            refreshModelSelections();
            restoreValidationReport();
        }
    }

    private void restoreValidationReport() {
        Path reportFile = workflow.getValidationReport();
        if (reportFile == null || actualModelFile == null || expectedModelFile == null) {
            return;
        }
        try {
            JsonNode loadedReport = new ObjectMapper().readTree(reportFile.toFile());
            if (loadedReport == null || !loadedReport.isObject()) {
                throw new IOException("El informe guardado no contiene un objeto JSON.");
            }
            ObjectNode report = (ObjectNode) loadedReport;
            refreshSourceProvenance(report);
            outputName.setText(reportFile.getFileName().toString());
            outputPath.setText(reportFile.toAbsolutePath().normalize().getParent().toString());
            resultHost.getChildren().setAll(new ModelValidationResultView(report, reportFile));
            workflow.recordValidationReport(reportFile, statusFromReport(report));
            steps.get(2).setDisable(false);
            steps.get(2).pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("completed"), true);
            showStatus(validationStatus, "Informe de validación restaurado.", false);
            showStep(2);
        } catch (IOException | RuntimeException exception) {
            workflow.recordValidationReport(reportFile, ValidationStatus.UNKNOWN);
            showStatus(validationStatus, "No se pudo restaurar el informe guardado. "
                    + "Puedes volver a ejecutar la validación.", true);
        }
    }

    public void refreshModelSelections() {
        if (workflow == null) {
            return;
        }
        sourceSelection.setSuggestedFile(workflow.getSelectedJavaModel());
        inferredSelection.setSuggestedFile(workflow.getSelectedInferredModel());
        Path selectedActual = sourceSelection.getSelectedFile();
        Path selectedExpected = inferredSelection.getSelectedFile();
        if (!Objects.equals(actualModelFile, selectedActual)
                || !Objects.equals(expectedModelFile, selectedExpected)) {
            invalidateResult();
        }
        actualModelFile = selectedActual;
        expectedModelFile = selectedExpected;
        updateSelectionState();
    }

    private void updateSelectionState() {
        steps.get(0).pseudoClassStateChanged(COMPLETED, actualModelFile != null);
        steps.get(1).setDisable(actualModelFile == null);
        steps.get(1).pseudoClassStateChanged(COMPLETED, expectedModelFile != null);
        boolean canValidate = actualModelFile != null && expectedModelFile != null;
        steps.get(2).setDisable(!canValidate);
        validateModels.setDisable(!canValidate);
    }

    private void compareModels(Path actualModel, Path expectedModel) {
        actualModelFile = actualModel;
        expectedModelFile = expectedModel;
        Path destination = outputFolder;
        ValidationOptions options = optionsView.getOptions();
        SourceContext sourceContext = workflow == null ? null : new SourceContext(
                workflow.getSelectedCodeFolder(), workflow.getGeneratedCodeModel(),
                workflow.getCodeModelSourceHash(), workflow.getGeneratedCodeModelHash());
        setBusy(true);
        steps.get(2).setDisable(true);
        steps.get(2).pseudoClassStateChanged(COMPLETED, false);
        resultHost.getChildren().clear();
        if (workflow != null) {
            workflow.recordValidationReport(null, ValidationStatus.NOT_VALIDATED);
        }
        showStatus(validationStatus, "Comparando los modelos y generando el informe...", false);
        runTask(() -> {
            Path reportFile = validationReportPath(actualModel, expectedModel, destination);
            SourceSnapshot before = snapshot(sourceContext, actualModel, expectedModel);
            ObjectNode report = ModelComparisonMain.compareFiles(expectedModel, actualModel,
                    options, reportFile);
            if (sourceContext != null) {
                SourceSnapshot after = snapshot(sourceContext, actualModel, expectedModel);
                appendSourceProvenance(report, sourceContext, actualModel, expectedModel, before, after);
                new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(reportFile.toFile(), report);
            }
            return new ValidationOutput(report, reportFile);
        }, output -> {
            outputName.setText(output.reportFile().getFileName().toString());
            outputPath.setText(output.reportFile().toAbsolutePath().normalize().getParent().toString());
            resultHost.getChildren().setAll(new ModelValidationResultView(output.report(), output.reportFile()));
            if (workflow != null) {
                workflow.recordValidationReport(output.reportFile(), statusFromReport(output.report()));
            }
            showStatus(validationStatus, "", false);
            steps.get(2).setDisable(false);
            steps.get(2).pseudoClassStateChanged(COMPLETED, true);
            showStep(2);
        }, failure -> {
            Label error = UiComponents.label("No se pudo completar la validación: "
                    + Objects.toString(failure.getMessage(), "Error inesperado."),
                    List.of("model-validation-error"));
            error.setWrapText(true);
            resultHost.getChildren().setAll(error);
            showStatus(validationStatus, "La validación no pudo completarse.", true);
            steps.get(2).setDisable(false);
            showStep(2);
        }, () -> setBusy(false));
    }

    private static ValidationStatus statusFromReport(JsonNode report) {
        return report.has("valid")
                ? ValidationStatus.fromReport(report.path("valid").asBoolean(),
                        report.path("readyForCrud").asBoolean())
                : ValidationStatus.UNKNOWN;
    }

    private void refreshSourceProvenance(ObjectNode report) throws IOException {
        JsonNode provenance = report.path("sourceProvenance");
        if (provenance.isMissingNode()) {
            if (workflow != null && report.path("valid").asBoolean()) {
                report.put("readyForCrud", false);
                report.withArray("findings").addObject()
                        .put("severity", "WARNING")
                        .put("code", "SOURCE_PROVENANCE_UNVERIFIED")
                        .put("path", "sourceProvenance")
                        .put("message", "El informe no conserva la huella de los ficheros de código Java ni su vínculo con el modelo "
                                + "validado. No se puede confirmar que el código actual sea el que se analizó. "
                                + "Vuelve a extraer el modelo desde la carpeta Java y a validarlo para comprobar "
                                + "su procedencia antes de generar el CRUD.");
                report.with("summary").put("warnings", report.path("summary").path("warnings").asInt() + 1);
            }
            return;
        }

        String sourceFolder = provenance.path("sourceFolder").asText(null);
        String generatedModel = provenance.path("generatedModel").asText(null);
        String actualModel = report.path("actualModel").asText(null);
        String expectedModel = report.path("expectedModel").asText(null);
        boolean matches = false;
        try {
            Path currentCodeFolder = workflow == null ? null : workflow.getSelectedCodeFolder();
            Path currentGeneratedModel = workflow == null ? null : workflow.getGeneratedCodeModel();
            Path currentJavaModel = workflow == null ? null : workflow.getSelectedJavaModel();
            Path currentExpectedModel = workflow == null ? null : workflow.getSelectedInferredModel();
            matches = "VERIFIED".equals(provenance.path("status").asText())
                    && sourceFolder != null && generatedModel != null
                    && samePath(generatedModel, actualModel)
                    && samePath(sourceFolder, currentCodeFolder == null ? null : currentCodeFolder.toString())
                    && samePath(generatedModel,
                            currentGeneratedModel == null ? null : currentGeneratedModel.toString())
                    && samePath(actualModel, currentJavaModel == null ? null : currentJavaModel.toString())
                    && samePath(expectedModel, currentExpectedModel == null ? null : currentExpectedModel.toString())
                    && Objects.equals(provenance.path("sourceHashAtExtraction").asText(null),
                            workflow.getCodeModelSourceHash())
                    && Objects.equals(provenance.path("modelHashAtExtraction").asText(null),
                            workflow.getGeneratedCodeModelHash())
                    && sameHash(sourceFolder, provenance.path("sourceHashAtValidation").asText(null))
                    && sameHash(actualModel, provenance.path("actualModelHashAtValidation").asText(null))
                    && sameHash(expectedModel, provenance.path("expectedModelHashAtValidation").asText(null));
        } catch (IOException | RuntimeException exception) {
            logger.warn("VALIDATION_PROVENANCE_CHECK_ERROR | No se pudo comprobar la vigencia del informe.",
                    exception);
        }
        if (!matches) {
            ((ObjectNode) provenance).put("status", "CHANGED_AFTER_VALIDATION");
            report.put("readyForCrud", false);
            report.withArray("findings").addObject()
                    .put("severity", "WARNING")
                    .put("code", "SOURCE_PROVENANCE_CHANGED")
                    .put("path", "sourceProvenance")
                    .put("message", "Los ficheros de código Java o los modelos cambiaron desde la validación. Vuelve a extraer y validar.");
            report.with("summary").put("warnings", report.path("summary").path("warnings").asInt() + 1);
        }
    }

    private static SourceSnapshot snapshot(SourceContext context, Path actualModel, Path expectedModel)
            throws IOException {
        return new SourceSnapshot(
                context == null || context.sourceFolder() == null
                        ? null : WorkflowFileHashes.calculate(context.sourceFolder()),
                WorkflowFileHashes.calculate(actualModel),
                WorkflowFileHashes.calculate(expectedModel));
    }

    private static void appendSourceProvenance(ObjectNode report, SourceContext context, Path actualModel,
                                               Path expectedModel, SourceSnapshot before, SourceSnapshot after) {
        boolean generatedModelSelected = context.sourceFolder() != null && context.generatedModel() != null
                && samePath(context.generatedModel().toString(), actualModel.toString());
        boolean inputsStable = before.equals(after);
        boolean sourceMatchesExtraction = context.sourceHash() != null
                && context.sourceHash().equals(after.sourceHash());
        boolean modelMatchesExtraction = context.modelHash() != null
                && context.modelHash().equals(after.actualModelHash());
        boolean verified = generatedModelSelected && inputsStable && sourceMatchesExtraction
                && modelMatchesExtraction;

        ObjectNode provenance = report.putObject("sourceProvenance");
        provenance.put("status", verified ? "VERIFIED" : context.sourceFolder() == null
                ? "UNTRACKED" : "MISMATCH");
        putPath(provenance, "sourceFolder", context.sourceFolder());
        putPath(provenance, "generatedModel", context.generatedModel());
        putPath(provenance, "actualModel", actualModel);
        putPath(provenance, "expectedModel", expectedModel);
        putHash(provenance, "sourceHashAtExtraction", context.sourceHash());
        putHash(provenance, "sourceHashAtValidation", after.sourceHash());
        putHash(provenance, "modelHashAtExtraction", context.modelHash());
        putHash(provenance, "actualModelHashAtValidation", after.actualModelHash());
        putHash(provenance, "expectedModelHashAtValidation", after.expectedModelHash());
        provenance.put("validationInputsStable", inputsStable);

        if (!verified) {
            report.put("readyForCrud", false);
            report.withArray("findings").addObject()
                    .put("severity", "WARNING")
                    .put("code", "SOURCE_PROVENANCE_UNVERIFIED")
                    .put("path", "sourceProvenance")
                    .put("message", "No se puede confirmar que el código Java actual sea el origen exacto del modelo validado.");
            report.with("summary").put("warnings", report.path("summary").path("warnings").asInt() + 1);
        }
    }

    private static boolean sameHash(String path, String expectedHash) throws IOException {
        return path != null && expectedHash != null
                && expectedHash.equals(WorkflowFileHashes.calculate(Path.of(path)));
    }

    private static boolean samePath(String first, String second) {
        return first != null && second != null
                && Path.of(first).toAbsolutePath().normalize().equals(Path.of(second).toAbsolutePath().normalize());
    }

    private static void putPath(ObjectNode object, String key, Path path) {
        if (path == null) {
            object.putNull(key);
        } else {
            object.put(key, path.toAbsolutePath().normalize().toString());
        }
    }

    private static void putHash(ObjectNode object, String key, String value) {
        if (value == null) {
            object.putNull(key);
        } else {
            object.put(key, value);
        }
    }

    private Path validationReportPath(Path actualModel, Path expectedModel, Path destination) {
        String fileName = modelBaseName(actualModel) + "__" + modelBaseName(expectedModel) + ".json";
        return uniqueOutputPath(destination.resolve(fileName));
    }

    private static String modelBaseName(Path modelFile) {
        String fileName = modelFile.getFileName().toString();
        int extension = fileName.lastIndexOf('.');
        return extension > 0 ? fileName.substring(0, extension) : fileName;
    }

    private void setBusy(boolean busy) {
        optionsView.setDisable(busy);
        changeFolder.setDisable(busy);
        openFolder.setDisable(busy);
        validateModels.setDisable(busy || expectedModelFile == null || actualModelFile == null);
        panels.get(0).setDisable(busy);
        panels.get(1).setDisable(busy);
    }

    private void changeOutputFolder() {
        File folder = chooseOutputFolder.apply(getScene() == null ? null : getScene().getWindow(), outputFolder);
        if (folder != null) {
            outputFolder = folder.toPath().toAbsolutePath().normalize();
            outputName.setText("Informe JSON");
            outputPath.setText(outputFolder.toString());
            showStatus(validationStatus, "Carpeta de salida actualizada. Los informes anteriores no se han movido.",
                    false);
        }
    }

    private void openOutputFolder() {
        Path folder = outputFolder;
        openOutputFolder(folder, () -> setBusy(true),
                failure -> showStatus(validationStatus,
                        "No se pudo abrir la carpeta de salida: " + folder, true),
                () -> setBusy(false));
    }

    private void invalidateResult() {
        validateModels.setDisable(true);
        steps.get(2).setDisable(true);
        steps.get(2).pseudoClassStateChanged(COMPLETED, false);
        resultHost.getChildren().clear();
        showStatus(validationStatus, "", false);
    }

    private static Path defaultReportOutputDirectory() {
        return resolveReportOutputDirectory(DotEnv.getStringVar("VALIDATION_REPORT_OUTPUT_DIR", null));
    }

    private static Path resolveReportOutputDirectory(String configuredPath) {
        return OutputDirectoryResolver.resolve(Path.of(System.getProperty("user.dir")),
                root -> Files.isDirectory(root.resolve("modules/model-validator")),
                Path.of("modules/model-validator/output"), configuredPath);
    }

    private ValidationOptions loadInitialOptions() {
        Path config = resolveReportOutputDirectory(null).resolveSibling("conf").resolve("validation-options.json");
        try {
            return Files.isRegularFile(config)
                    ? ValidationOptions.fromJson(new ObjectMapper().readTree(config.toFile()))
                    : ValidationOptions.loadDefault();
        } catch (IOException | IllegalArgumentException exception) {
            logger.warn("VALIDATION_CONFIG_ERROR | No se pudo cargar la configuración del validador.", exception);
            showStatus(validationStatus, "No se pudo cargar la configuración inicial. Todas las comprobaciones están activadas.",
                    true);
            return ValidationOptions.defaults();
        }
    }

    private record SourceContext(Path sourceFolder, Path generatedModel, String sourceHash, String modelHash) { }

    private record SourceSnapshot(String sourceHash, String actualModelHash, String expectedModelHash) { }

    private record ValidationOutput(ObjectNode report, Path reportFile) { }

    private void showStep(int index) {
        if (steps.get(index).isDisabled()) {
            return;
        }
        showStepPanels(panels, steps, index);
    }
}