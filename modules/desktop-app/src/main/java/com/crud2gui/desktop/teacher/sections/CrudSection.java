package com.crud2gui.desktop.teacher.sections;

import com.crud2gui.desktop.ui.Section;
import com.crud2gui.desktop.ui.UiComponents;
import com.crud2gui.desktop.workflow.ValidationStatus;
import com.crud2gui.desktop.workflow.WorkflowContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.stage.Window;

import java.io.File;
import java.nio.file.Path;
import java.util.function.Function;

/**
 * Presenta el paso del flujo docente en el que se selecciona el modelo Java validado para el CRUD.
 *
 * <p>Cuando recibe un {@link WorkflowContext}, solo marca el paso como completado si el informe
 * sigue vigente y el modelo seleccionado coincide con el modelo Java validado. Esta sección
 * controla la selección y la condición para continuar; no genera por sí misma archivos CRUD.</p>
 */
public class CrudSection extends Section {

    /**
     * Crea la sección con el selector de archivos JSON predeterminado y sin un contexto de flujo.
     *
     * <p>Sin contexto no se puede comprobar el estado de validación ni exigir que el modelo
     * coincida con uno validado.</p>
     */
    public CrudSection() {
        this(ModelJsonSelection::chooseJson, null);
    }

    /**
     * Crea la sección asociada al contexto de trabajo del docente.
     *
     * <p>El contexto se usa para restaurar el modelo Java activo y comprobar que la validación
     * continúa vigente al seleccionarlo.</p>
     *
     * @param workflow contexto que proporciona el modelo seleccionado y el estado de validación
     */
    public CrudSection(WorkflowContext workflow) {
        this(ModelJsonSelection::chooseJson, workflow);
    }

    /**
     * Crea, para uso interno del paquete, una sección con un selector de archivos personalizado.
     *
     * @param chooseFile función que abre el selector de JSON para la ventana indicada
     */
    CrudSection(Function<Window, File> chooseFile) {
        this(chooseFile, null);
    }

    /**
     * Construye la sección e instala el selector de modelo y la comprobación de validación.
     *
     * <p>Al seleccionar un archivo, si hay contexto exige que el informe esté en estado
     * {@link ValidationStatus#READY_FOR_CRUD} y que el archivo coincida con el modelo Java
     * validado. Si la comprobación falla, muestra una indicación y no completa el paso.</p>
     *
     * @param chooseFile función que abre el selector de archivos JSON
     * @param workflow contexto de validación; puede ser {@code null} si no se requiere la comprobación
     */
    private CrudSection(Function<Window, File> chooseFile, WorkflowContext workflow) {
        super("CRUD", "CRUD", "");
        Button step = UiComponents.stepButton(0, "MODELO VALIDADO", "Modelo fuente Java", ignored -> { });
        step.setId("crud-step-model");
        step.pseudoClassStateChanged(SELECTED, true);
        step.setMaxWidth(Region.USE_PREF_SIZE);
        Label validationGate = UiComponents.statusLabel("crud-validation-gate");
        boolean validationReady = workflow == null
                || workflow.getValidationStatus() == ValidationStatus.READY_FOR_CRUD;
        validationGate.setText(workflow == null ? "" : validationReady
                ? "El informe vigente permite continuar con este modelo."
                : "Vuelve a validar el modelo y confirma que los ficheros de código Java no han cambiado.");
        ModelJsonSelection model = new ModelJsonSelection("crud-model", "Modelo validado",
                "JSON validado extraído de los ficheros de código Java.",
                selected -> {
                    if (workflow != null) {
                        Path validatedModel = workflow.getSelectedJavaModel();
                        if (workflow.getValidationStatus()
                                != ValidationStatus.READY_FOR_CRUD
                                || validatedModel == null
                                || selected == null
                                || !validatedModel.equals(selected.toAbsolutePath().normalize())) {
                            validationGate.setText(
                                    "El modelo seleccionado no coincide con un informe vigente. Vuelve a validar.");
                            return;
                        }
                        validationGate.setText("El informe vigente permite continuar con este modelo.");
                    }
                    step.pseudoClassStateChanged(COMPLETED, true);
                }, chooseFile);
        if (workflow != null) {
            model.setRestoredFile(workflow.getSelectedJavaModel(), workflow.isJavaModelManual());
        }
        getChildren().addAll(step, validationGate, UiComponents.surface(model));
    }
}