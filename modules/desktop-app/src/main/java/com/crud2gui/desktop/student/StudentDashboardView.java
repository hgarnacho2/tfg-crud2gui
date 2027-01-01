package com.crud2gui.desktop.student;

import com.crud2gui.authenticator.entraid.AuthenticatedUser;
import com.crud2gui.desktop.student.sections.CrudSection;
import com.crud2gui.desktop.student.sections.StudentContextSection;
import com.crud2gui.desktop.student.sections.ModelFromCodeSection;
import com.crud2gui.desktop.student.sections.ModelValidationSection;
import com.crud2gui.desktop.ui.ConfirmationDialog;
import com.crud2gui.desktop.ui.Section;
import com.crud2gui.desktop.ui.UiComponents;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.stage.Window;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Compone el panel del alumno y conserva sus páginas al cambiar de sección.
 *
 * <p>Muestra un menú lateral y sustituye el contenido central sin abrir nuevas
 * ventanas. Las páginas se crean al visitarlas por primera vez y se reutilizan
 * hasta que se reinicia el contexto de trabajo.</p>
 */
public final class StudentDashboardView extends BorderPane {

    /** Sección activa; al cambiar se actualiza el contenido central. */
    private final ObjectProperty<StudentSection> selectedSection = new SimpleObjectProperty<>();
    /** Caché de las páginas ya creadas para conservar su estado al navegar. */
    private final Map<StudentSection, Node> pages = new EnumMap<>(StudentSection.class);
    /** Contenedor desplazable donde se muestra la página activa. */
    private final ScrollPane content = new ScrollPane();
    /** Contexto de trabajo persistente compartido por las secciones. */
    private final StudentWorkflowContext workflow;

    /**
     * Monta la navegación con el contexto de trabajo asociado a la cuenta
     * y muestra la sección Contexto.
     *
     * @param user identidad autenticada
     * @param onSignOut acción de cierre de sesión
     * @throws NullPointerException si {@code user} o {@code onSignOut} son {@code null}
     */
    public StudentDashboardView(AuthenticatedUser user, Runnable onSignOut) {
        this(user, onSignOut, new StudentWorkflowContext(Objects.requireNonNull(user, "user").objectId()));
    }

    /**
     * Crea el panel alumno usando el contexto de trabajo ya resuelto por la navegación.
     *
     * @param user identidad autenticada
     * @param onSignOut acción de cierre de sesión
     * @param workflow contexto de trabajo que usarán las secciones
     * @throws NullPointerException si algún argumento es {@code null}
     */
    public StudentDashboardView(AuthenticatedUser user, Runnable onSignOut, StudentWorkflowContext workflow) {
        Objects.requireNonNull(user, "user");
        Objects.requireNonNull(onSignOut, "onSignOut");
        this.workflow = Objects.requireNonNull(workflow, "workflow");
        getStyleClass().add("dashboard-root");
        setLeft(UiComponents.dashboardSidebar("Panel alumno",
                UiComponents.currentUserCard(user, "alumno", onSignOut),
                List.of(StudentSection.values()), StudentSection::label, selectedSection));

        content.setFitToWidth(true);
        content.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        content.getStyleClass().add("dashboard-scroll");
        setCenter(content);
        selectedSection.addListener((observable, previous, current) -> showSection(current));
        selectedSection.set(StudentSection.CONTEXT);
    }

    /**
     * Tras la confirmación del usuario, cancela las tareas en curso, vacía el contexto,
     * descarta las páginas creadas y vuelve a la sección Contexto.
     * Avisa con un error si el reinicio no puede guardarse; no elimina archivos del disco.
     */
    private void resetContext() {
        Window owner = getScene() == null ? null : getScene().getWindow();
        if (!ConfirmationDialog.confirm(owner, "Reiniciar contexto",
                "¿Quieres comenzar con un contexto vacío?",
                "Se limpiarán las referencias y selecciones guardadas y se cancelarán las tareas en curso. "
                        + "Los archivos del disco no se eliminarán.",
                "Reiniciar", "Cancelar")) {
            return;
        }

        Section.cancelActiveTasks();
        boolean persisted = workflow.resetAndPersist();
        StudentSection currentSection = selectedSection.get();
        pages.clear();
        content.setContent(null);
        if (currentSection == StudentSection.CONTEXT) {
            showSection(StudentSection.CONTEXT);
        } else {
            selectedSection.set(StudentSection.CONTEXT);
        }
        if (!persisted) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            if (owner != null) {
                alert.initOwner(owner);
            }
            alert.setTitle("No se pudo guardar el reinicio");
            alert.setHeaderText("El contexto se ha vaciado en esta sesión, pero no se pudo guardar el cambio.");
            alert.setContentText("Al volver a abrir la aplicación, podrían reaparecer los datos anteriores.");
            alert.showAndWait();
        }
    }

    /**
     * Muestra la página de una sección, creándola si es necesario, y actualiza
     * sus datos cuando dependen del contexto de trabajo.
     *
     * @param section sección que se mostrará
     */
    private void showSection(StudentSection section) {
        content.setFitToHeight(section == StudentSection.CONTEXT || section == StudentSection.MODEL_FROM_CODE);
        Node page = pages.computeIfAbsent(section, this::createSection);
        if (page instanceof StudentContextSection context) {
            context.refresh();
        } else if (page instanceof ModelValidationSection validation) {
            validation.refreshModelSelections();
        } else if (page instanceof CrudSection crud) {
            crud.refresh();
        }
        content.setContent(page);
    }

    /**
     * Construye la página correspondiente a una sección.
     *
     * @param section sección solicitada
     * @return nueva página vinculada al contexto de trabajo
     */
    private Node createSection(StudentSection section) {
        return switch (section) {
            case CONTEXT -> new StudentContextSection(workflow,
                    UiComponents.resetContextButton("alumno", this::resetContext));
            case MODEL_FROM_CODE -> new ModelFromCodeSection(workflow);
            case MODEL_VALIDATION -> new ModelValidationSection(workflow);
            case CRUD -> new CrudSection(workflow);
        };
    }

    /**
     * Secciones disponibles en el menú del alumno, en orden de presentación.
     * 
     * Cada sección representa una funcionalidad diferente del panel del estudiante
     * y proporciona un nombre visible para mostrarse en la interfaz de usuario.
     */
    private enum StudentSection {
        CONTEXT("Contexto"),        
        MODEL_FROM_CODE("Modelo desde Código"),
        MODEL_VALIDATION("Validar modelos"),
        CRUD("CRUD");

        /** Texto visible de la sección en el menú lateral. */
        private final String label;

        /**
         * Construye una sección del menú del estudiante.
         * 
         * @param label el nombre visible en el menú
         */
        StudentSection(String label) {
            this.label = label;
        }

        /**
         * Obtiene el nombre visible en el menú y en la ruta de la cabecera.
         * 
         * @return el nombre de la sección para mostrar en la interfaz de usuario
         */
        private String label() {
            return label;
        }
    }
}
