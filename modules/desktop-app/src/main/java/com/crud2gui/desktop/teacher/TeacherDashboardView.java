package com.crud2gui.desktop.teacher;

import com.crud2gui.authenticator.entraid.AuthenticatedUser;
import com.crud2gui.desktop.teacher.sections.CrudSection;
import com.crud2gui.desktop.teacher.sections.TeacherContextSection;
import com.crud2gui.desktop.teacher.sections.ModelFromStatementSection;
import com.crud2gui.desktop.teacher.sections.ModelFromCodeSection;
import com.crud2gui.desktop.teacher.sections.ModelValidationSection;
import com.crud2gui.desktop.teacher.sections.StatementSection;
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
 * Pantalla del perfil docente con los flujos de enunciado y modelos.
 *
 * <p>Muestra un menú lateral de secciones y sustituye el contenido central sin abrir
 * nuevas ventanas. Las páginas se crean al visitarlas por primera vez y se reutilizan
 * hasta que se reinicia el contexto de trabajo.</p>
 */
public final class TeacherDashboardView extends BorderPane {

    /** Secciones disponibles en la navegación del panel docente. */
    private enum TeacherSection {
        CONTEXT("Contexto"),
        STATEMENT("Enunciado"),
        MODEL_FROM_STATEMENT("Modelo desde Enunciado"),
        MODEL_FROM_CODE("Modelo desde Código"),
        MODEL_VALIDATION("Validar modelos"),
        CRUD("CRUD");

        /** Texto visible de la sección en el menú lateral. */
        private final String label;

        /**
         * Crea una sección con el texto que se muestra en el menú lateral.
         *
         * @param label nombre visible de la sección
         */
        TeacherSection(String label) {
            this.label = label;
        }

        /**
         * Devuelve el texto que se muestra en el menú lateral.
         *
         * @return nombre visible de la sección
         */
        public String label() {
            return label;
        }
    }

    /** Sección activa; al cambiar se actualiza el contenido central. */
    private final ObjectProperty<TeacherSection> selectedSection =
            new SimpleObjectProperty<>(TeacherSection.CONTEXT);
    /** Caché de las páginas ya creadas para conservar su estado al navegar. */
    private final Map<TeacherSection, Node> pages = new EnumMap<>(TeacherSection.class);
    /** Contenedor desplazable donde se muestra la página activa. */
    private final ScrollPane scroll = new ScrollPane();
    /** Contexto de trabajo persistente compartido por las secciones. */
    private final TeacherWorkflowContext workflow;

    /**
     * Crea el panel docente con el contexto de trabajo asociado a la cuenta.
     *
     * @param user usuario autenticado
     * @param onSignOut acción que se ejecuta al cerrar sesión
     * @throws NullPointerException si {@code user} o {@code onSignOut} son {@code null}
     */
    public TeacherDashboardView(AuthenticatedUser user, Runnable onSignOut) {
        this(user, onSignOut, new TeacherWorkflowContext(Objects.requireNonNull(user, "user").objectId()));
    }

    /**
     * Crea el panel docente usando el contexto de trabajo ya resuelto por la navegación.
     *
     * @param user usuario autenticado
     * @param onSignOut acción que se ejecuta al cerrar sesión
     * @param workflow contexto de trabajo que usarán las secciones
     * @throws NullPointerException si algún argumento es {@code null}
     */
    public TeacherDashboardView(AuthenticatedUser user, Runnable onSignOut, TeacherWorkflowContext workflow) {
        Objects.requireNonNull(user, "user");
        Objects.requireNonNull(onSignOut, "onSignOut");
        this.workflow = Objects.requireNonNull(workflow, "workflow");
        getStyleClass().add("dashboard-root");
        setLeft(UiComponents.dashboardSidebar("Panel docente",
                UiComponents.currentUserCard(user, "docente", onSignOut),
                List.of(TeacherSection.values()), TeacherSection::label, selectedSection));

        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("dashboard-scroll");
        setCenter(scroll);

        selectedSection.addListener((observable, oldValue, newValue) -> showSection(newValue));
        showSection(selectedSection.get());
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
        TeacherSection currentSection = selectedSection.get();
        pages.clear();
        scroll.setContent(null);
        if (currentSection == TeacherSection.CONTEXT) {
            showSection(TeacherSection.CONTEXT);
        } else {
            selectedSection.set(TeacherSection.CONTEXT);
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
    private void showSection(TeacherSection section) {
        scroll.setFitToHeight(section == TeacherSection.STATEMENT
            || section == TeacherSection.MODEL_FROM_STATEMENT
                || section == TeacherSection.MODEL_FROM_CODE);
        Node page = pages.computeIfAbsent(section, this::createPage);
        if (page instanceof ModelFromStatementSection modelFromStatement) {
            modelFromStatement.refreshStatementInput();
        } else if (page instanceof TeacherContextSection context) {
            context.refresh();
        } else if (page instanceof ModelValidationSection validation) {
            validation.refreshModelSelections();
        } else if (page instanceof CrudSection crud) {
            crud.refresh();
        }
        scroll.setContent(page);
    }

    /**
     * Construye la página correspondiente a una sección.
     *
     * @param section sección solicitada
     * @return nueva página vinculada al contexto de trabajo
     */
    private Node createPage(TeacherSection section) {
        return switch (section) {
            case CONTEXT -> new TeacherContextSection(workflow,
                    UiComponents.resetContextButton("docente", this::resetContext));
            case STATEMENT -> new StatementSection(workflow);
            case MODEL_FROM_STATEMENT -> new ModelFromStatementSection(workflow);
            case MODEL_FROM_CODE -> new ModelFromCodeSection(workflow);
            case MODEL_VALIDATION -> new ModelValidationSection(workflow);
            case CRUD -> new CrudSection(workflow);
        };
    }
}
