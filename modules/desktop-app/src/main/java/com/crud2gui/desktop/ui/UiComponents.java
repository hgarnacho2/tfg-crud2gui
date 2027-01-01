package com.crud2gui.desktop.ui;

import com.crud2gui.authenticator.entraid.AuthenticatedUser;
import com.crud2gui.desktop.workflow.ValidationStatus;

import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.control.Alert;
import javafx.scene.control.Tooltip;
import javafx.scene.control.ProgressIndicator;
import javafx.stage.Window;

import java.util.List;
import java.awt.Desktop;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.IntConsumer;
import javafx.beans.property.ObjectProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Proporciona factorías para construir los controles y las composiciones visuales compartidas
 * por las vistas de CRUD2GUI.
 *
 * <p>Centraliza la configuración repetida de etiquetas, botones, tarjetas, barras de navegación,
 * indicadores y paneles. Asigna clases CSS para mantener los estilos separados de la construcción
 * de la interfaz y recibe callbacks para que las vistas o controladores propietarios decidan qué
 * hacer ante una acción. No coordina la navegación ni implementa lógica de autenticación o de
 * negocio.
 *
 * <p>Los controles JavaFX deben crearse y modificarse en el hilo de la aplicación JavaFX. Sus
 * propiedades visuales se completan mediante las hojas de estilo y, cuando corresponde, mediante
 * la configuración adicional de la vista que los utiliza. Cada método de factoría crea una nueva
 * instancia, salvo que su descripción indique que compone instancias recibidas como argumentos.
 */
public final class UiComponents {

    private static final Logger LOGGER = LoggerFactory.getLogger(UiComponents.class);

    /**
     * Resuelve la ruta de un archivo cuando se solicita su consulta.
     */
    @FunctionalInterface
    public interface FilePathSupplier {
        /**
         * Obtiene la ruta actual sin conservar una resolución anterior.
         *
         * @return ruta no nula del archivo que se desea mostrar
         * @throws IOException si no se puede resolver el archivo
         * @throws InvalidPathException si la ruta configurada no es válida
         */
        Path get() throws IOException;
    }

    /**
     * Direcciones disponibles para orientar el conector visual entre pasos de un flujo.
     */
    public enum Direction {
        UP, DOWN, LEFT, RIGHT
    }

    /**
     * Impide crear instancias: esta clase solo ofrece métodos y tipos de utilidad estáticos.
     */
    private UiComponents() {
    }

    /**
     * Crea una insignia que identifica el tipo de archivo o resultado de una etapa del contexto.
     *
     * @param id identificador de la etiqueta
     * @param type tipo de archivo o resultado que se mostrará
     * @return insignia con un tooltip que explica el significado de su etiqueta
     */
    public static Label contextStageTypeBadge(String id, String type) {
        Label badge = new Label(type);
        badge.setId(id);
        badge.getStyleClass().add("workflow-context-stage-type");
        Tooltip tooltip = new Tooltip("Tipo de archivo o resultado asociado a esta etapa: " + type + ".");
        tooltip.setStyle("-fx-font-size: 12px;");
        badge.setTooltip(tooltip);
        badge.setAccessibleText("Tipo de archivo o resultado: " + type);
        return badge;
    }

    /**
     * Crea una insignia que identifica el origen de un archivo o carpeta del contexto.
     *
     * <p>El texto determina tanto la etiqueta como la explicación del tooltip. Se admiten
     * {@code ENTRADA}, {@code GENERADO}, {@code SELECCIONADO} y {@code ORIGEN DESCONOCIDO}.
     *
     * @param id identificador de la etiqueta para pruebas, accesibilidad o estilos específicos
     * @param text estado de origen que se mostrará
     * @return insignia con el estilo de origen y un tooltip explicativo
     * @throws IllegalArgumentException si {@code text} no corresponde a un origen conocido
     */
    public static Label contextOriginBadge(String id, String text) {
        Label badge = new Label(text);
        badge.setId(id);
        badge.getStyleClass().add("workflow-context-origin-badge");
        String explanation = switch (text) {
            case "ENTRADA" -> "Archivo o carpeta seleccionado como entrada inicial del flujo.";
            case "GENERADO" -> "Archivo generado por la aplicación en esta etapa.";
            case "SELECCIONADO" -> "Archivo elegido manualmente (también podría haberse generado previamente con la aplicación).";
            case "ORIGEN DESCONOCIDO" -> "El contexto guardado no contiene información sobre el origen de este modelo.";
            default -> throw new IllegalArgumentException("Estado de contexto desconocido: " + text);
        };
        Tooltip tooltip = new Tooltip(explanation);
        tooltip.setStyle("-fx-font-size: 12px;");
        badge.setTooltip(tooltip);
        return badge;
    }

    /**
     * Crea una insignia compacta para la huella SHA-256 de un archivo del contexto.
     *
     * <p>La etiqueta muestra los últimos ocho caracteres del digest; el tooltip conserva y
     * presenta la huella completa.
     *
     * @param id identificador de la etiqueta
     * @param hash huella SHA-256 completa que se mostrará abreviada y en el tooltip
     * @return insignia con la huella abreviada, tooltip y texto accesible
     */
    public static Label contextFileHashBadge(String id, String hash) {
        String abbreviated = hash.substring(Math.max(0, hash.length() - 8));
        Label badge = new Label(abbreviated);
        badge.setId(id);
        badge.getStyleClass().add("workflow-context-hash-badge");
        Tooltip tooltip = new Tooltip("Huella SHA-256 completa: " + hash);
        tooltip.setStyle("-fx-font-size: 12px;");
        badge.setTooltip(tooltip);
        badge.setAccessibleText("Huella SHA-256 completa: " + hash);
        return badge;
    }

    /**
     * Crea una insignia que avisa de que el contenido de un archivo difiere de su referencia.
     *
     * <p>El tooltip aclara que la huella original guardada en el contexto no se sustituye.
     *
     * @param id identificador de la etiqueta
     * @return insignia «MODIFICADO» con explicación y texto accesible
     */
    public static Label contextFileChangedBadge(String id) {
        Label badge = new Label("MODIFICADO");
        badge.setId(id);
        badge.getStyleClass().add("workflow-context-file-changed-badge");
        Tooltip tooltip = new Tooltip("El contenido no coincide con la huella registrada en el contexto. "
                + "La huella original se conserva.");
        tooltip.setStyle("-fx-font-size: 12px;");
        badge.setTooltip(tooltip);
        badge.setAccessibleText("El archivo ha cambiado desde que se guardó en el contexto");
        return badge;
    }

    /**
     * Crea el mensaje que se muestra cuando un archivo referenciado por el contexto no está
     * disponible.
     *
     * @return etiqueta con una indicación y un tooltip para recuperar o sustituir el archivo
     */
    public static Label contextUnavailableLabel() {
        Label label = new Label("NO SE HA PODIDO CARGAR");
        label.getStyleClass().add("workflow-context-unavailable");
        Tooltip tooltip = new Tooltip("El archivo o la carpeta registrados ya no existen, no se pueden leer "
                + "o no tienen el tipo esperado. Recupera el archivo o selecciona otro.");
        tooltip.setStyle("-fx-font-size: 12px;");
        label.setTooltip(tooltip);
        label.setAccessibleText(label.getText() + ". " + tooltip.getText());
        return label;
    }

    /** Crea las filas del modelo revisado y del futuro CRUD generado en el contexto. */
    public static VBox contextCrudRows(String id, Path model) {
        Label modelBadge = new Label("MODELO REVISADO PARA CRUD");
        modelBadge.setId(id + "-model-badge");
        modelBadge.getStyleClass().addAll("workflow-context-input-badge", "workflow-context-input-code");
        Label fileName = new Label(model == null ? "Todavía no se ha revisado el modelo." : model.getFileName().toString());
        fileName.setId(id + "-file");
        fileName.getStyleClass().add("workflow-context-input-file");
        fileName.setWrapText(true);
        fileName.setMinWidth(0);
        HBox modelRow = new HBox(8, modelBadge, fileName, revealFileButton(id + "-reveal", model));
        modelRow.setAlignment(Pos.CENTER_LEFT);
        Label generatedBadge = new Label("CRUD GENERADO");
        generatedBadge.setId(id + "-generated-badge");
        generatedBadge.getStyleClass().addAll("workflow-context-input-badge", "workflow-context-input-statement");
        Label generatedStatus = new Label("Todavía no se ha generado el CRUD");
        generatedStatus.setId(id + "-generated-status");
        generatedStatus.getStyleClass().add("workflow-context-input-file");
        generatedStatus.setWrapText(true);
        generatedStatus.setMinWidth(0);
        HBox generatedRow = new HBox(8, generatedBadge, generatedStatus);
        generatedRow.setAlignment(Pos.CENTER_LEFT);
        return new VBox(6, modelRow, generatedRow);
    }

    /**
     * Construye la fila secundaria de un contexto con el origen, nombre, ruta y acciones del
     * archivo.
     *
     * <p>La huella y la indicación de modificación son opcionales. La ruta mostrada corresponde
     * a la carpeta contenedora; el botón permite localizar el archivo en el explorador del sistema.
     *
     * @param id prefijo de los identificadores asignados a los controles hijos
     * @param badgeText estado de origen aceptado por {@link #contextOriginBadge(String, String)}
     * @param file archivo al que se refiere la fila
     * @param hash huella completa que se mostrará, o {@code null} si no hay huella
     * @param changed {@code true} para mostrar el aviso de contenido modificado
     * @return composición vertical con la fila de controles y la ruta de la carpeta
     */
    public static VBox contextSecondaryFile(String id, String badgeText, Path file, String hash, boolean changed) {
        Label name = new Label(file.getFileName().toString());
        name.setId(id + "-file");
        name.getStyleClass().add("workflow-context-input-file");
        name.setWrapText(true);
        name.setMinWidth(0);
        HBox row = new HBox(8, contextOriginBadge(id + "-origin", badgeText), name);
        if (hash != null) {
            row.getChildren().add(contextFileHashBadge(id + "-hash", hash));
        }
        if (changed) {
            row.getChildren().add(contextFileChangedBadge(id + "-changed"));
        }
        row.getChildren().add(revealFileButton(id + "-reveal", file));
        if (!Files.isRegularFile(file) || !Files.isReadable(file)) {
            Label unavailable = contextUnavailableLabel();
            unavailable.setId(id + "-unavailable");
            row.getChildren().add(unavailable);
        }
        row.setAlignment(Pos.CENTER_LEFT);
        Label path = new Label(file.toAbsolutePath().normalize().getParent().toString());
        path.setId(id + "-path");
        path.getStyleClass().add("workflow-context-stage-path");
        path.setWrapText(true);
        return new VBox(4, row, path);
    }

    /**
     * Crea un botón que intenta mostrar un archivo en su carpeta contenedora.
     *
     * <p>La acción se adapta al sistema operativo. Si el archivo es nulo o no existe al crear el
     * botón, este queda oculto o deshabilitado según corresponda. Los errores que ocurran al
     * ejecutar la acción se registran y se presentan en un diálogo.
     *
     * @param id identificador del botón
     * @param file archivo que se desea localizar; puede ser {@code null}
     * @return botón de exploración configurado con icono, tooltip y texto accesible
     */
    public static Button revealFileButton(String id, Path file) {
        SVGPath icon = new SVGPath();
        icon.setContent("M1 4 L6 4 L8 6 L17 6 L17 16 L1 16 Z");
        icon.getStyleClass().add("workflow-context-folder-icon");
        icon.setMouseTransparent(true);
        Button button = new Button();
        button.setId(id);
        button.setGraphic(icon);
        button.getStyleClass().add("workflow-context-reveal-button");
        button.setAccessibleText("Mostrar en la carpeta contenedora");
        Tooltip tooltip = new Tooltip("Mostrar en la carpeta contenedora");
        tooltip.setStyle("-fx-font-size: 12px;");
        button.setTooltip(tooltip);
        button.setMinSize(28, 28);
        button.setPrefSize(28, 28);
        button.setMaxSize(28, 28);
        button.setVisible(file != null);
        button.setManaged(file != null);
        button.setDisable(file == null || !Files.exists(file));
        button.setOnAction(event -> {
            try {
                Path target = file.toAbsolutePath().normalize();
                if (!Files.exists(target)) {
                    throw new IOException("El archivo o la carpeta ya no existe: " + target);
                }
                if (System.getProperty("os.name", "").startsWith("Windows")) {
                    new ProcessBuilder("explorer.exe", "/select,", target.toString()).start();
                    return;
                }
                if (!Desktop.isDesktopSupported()) {
                    throw new IOException("El sistema no permite abrir el explorador de archivos.");
                }
                Desktop desktop = Desktop.getDesktop();
                if (desktop.isSupported(Desktop.Action.BROWSE_FILE_DIR)) {
                    desktop.browseFileDirectory(target.toFile());
                } else if (desktop.isSupported(Desktop.Action.OPEN)) {
                    Path folder = target.getParent();
                    desktop.open((folder == null ? target : folder).toFile());
                } else {
                    throw new IOException("El sistema no permite abrir el explorador de archivos.");
                }
            } catch (IOException | UnsupportedOperationException | IllegalArgumentException | SecurityException exception) {
                LOGGER.warn("FILE_REVEAL_ERROR | No se pudo mostrar la ruta {}.", file, exception);
                Alert alert = new Alert(Alert.AlertType.ERROR);
                if (button.getScene() != null && button.getScene().getWindow() != null) {
                    alert.initOwner(button.getScene().getWindow());
                }
                alert.setTitle("Explorador de archivos");
                alert.setHeaderText("No se pudo mostrar el archivo o la carpeta");
                alert.setContentText(exception.getMessage());
                alert.show();
            }
        });
        return button;
    }

    /**
     * Crea un visor desplegable de archivos UTF-8, cerrado y de solo lectura.
     * Resuelve y lee el archivo en cada apertura; no interpreta ni valida su formato.
     * Ante errores de ruta o lectura, oculta el texto, muestra el mensaje indicado
     * y registra la excepción. Una apertura posterior permite recuperarse del error.
     *
     * @param id identificador del panel; sus hijos usan los sufijos
     *           {@code -path}, {@code -content} y {@code -error}
     * @param title título del desplegable
     * @param pathSupplier proveedor de la ruta, evaluado al abrir en el hilo de JavaFX
     * @param errorMessage mensaje visible cuando no se puede leer el archivo
     * @return desplegable con ruta, visor sin ajuste de líneas y mensaje de error
     */
    public static TitledPane fileContentPane(String id, String title,
            FilePathSupplier pathSupplier, String errorMessage) {
        Objects.requireNonNull(pathSupplier, "pathSupplier");
        TextArea content = textArea(false, false, 18, List.of("file-content-text"));
        content.setId(id + "-content");
        Label source = label("", List.of("file-content-path"));
        source.setId(id + "-path");
        Label error = statusLabel(id + "-error");
        error.pseudoClassStateChanged(PseudoClass.getPseudoClass("error"), true);
        TitledPane pane = new TitledPane(title, new VBox(10, source, content, error));
        pane.setId(id);
        pane.getStyleClass().add("file-content");
        pane.setExpanded(false);
        pane.expandedProperty().addListener((observable, previous, expanded) -> {
            if (!expanded) {
                return;
            }
            content.clear();
            source.setText("");
            error.setText("");
            try {
                Path path = pathSupplier.get();
                content.setText(Files.readString(path, StandardCharsets.UTF_8));
                content.positionCaret(0);
                source.setText(path.toString());
                content.setVisible(true);
                content.setManaged(true);
            } catch (IOException | InvalidPathException | SecurityException exception) {
                content.setVisible(false);
                content.setManaged(false);
                error.setText(errorMessage);
                LOGGER.error("FILE_CONTENT_READ_ERROR | No se pudo leer el archivo del visor {}.", id, exception);
            }
        });
        return pane;
    }

    /**
     * Envuelve un contenido en una tarjeta con fondo blanco, borde y esquinas redondeadas.
     *
     * @param content nodo que se incorpora como hijo de la tarjeta
     * @return contenedor vertical con 20 píxeles de margen interior y radio de 7 píxeles
     */
    public static VBox surface(Node content) {
        VBox surface = new VBox(content);
        surface.getStyleClass().add("ui-surface");
        surface.setPadding(new Insets(20));
        return surface;
    }

    /**
     * Crea una cabecera de panel con título destacado y subtítulo secundario.
     *
     * @param titleText título del panel
     * @param subtitleText descripción breve del panel
     * @return contenedor vertical con 8 píxeles de separación entre los textos
     */
    public static VBox panelHeading(String titleText, String subtitleText) {
        return panelHeading(titleText, subtitleText, 16, 8);
    }

    /**
     * Crea una cabecera con tamaño de título y separación configurables.
     *
     * @param titleText título del panel
     * @param subtitleText descripción breve del panel
     * @param titleSize tamaño del título en píxeles
     * @param spacing separación entre título y descripción en píxeles
     * @return contenedor vertical con los textos y dimensiones indicados
     */
    public static VBox panelHeading(
            String titleText, String subtitleText, double titleSize, double spacing) {
        Label title = new Label(titleText);
        title.getStyleClass().add("panel-heading-title");
        title.setStyle("-fx-font-size: " + titleSize + "px;");
        Label subtitle = mutedText(subtitleText);
        subtitle.getStyleClass().add("panel-subtitle");
        return new VBox(spacing, title, subtitle);
    }

    /**
     * Crea los controles de destino que permanecen dentro de su panel.
     *
     * @param nameLabel nombre del archivo de salida con insignia TXT
     * @param folderLabel ruta completa del archivo de salida
     * @param changeButton botón para cambiar el destino
     * @return selector de carpeta del panel
     */
    public static VBox outputSettings(Label nameLabel, Label folderLabel, Button changeButton) {
        return outputSettings(nameLabel, folderLabel, changeButton, null);
    }

    /**
     * Construye la tarjeta de destino y las acciones para cambiarlo o, opcionalmente, abrirlo.
     *
     * @param nameLabel etiqueta con el nombre del archivo de salida
     * @param folderLabel etiqueta con la ruta del archivo
     * @param changeButton botón que permite seleccionar otro destino
     * @param openButton botón opcional para abrir la carpeta de salida
     * @return composición con los detalles del destino y sus botones de acción
     */
    public static VBox outputSettings(Label nameLabel, Label folderLabel, Button changeButton, Button openButton) {
        folderLabel.setMaxWidth(Double.MAX_VALUE);
        VBox card = vBox(List.of("statement-file-card"), nameLabel, folderLabel);
        card.pseudoClassStateChanged(PseudoClass.getPseudoClass("selected"), true);
        Node actions = openButton == null ? changeButton : hBox(List.of("statement-output-actions"),
                changeButton, openButton);
        if (actions instanceof HBox buttons) {
            buttons.setSpacing(8);
        }
        return vBox(List.of("statement-output-settings"), card, actions);
    }

    /**
     * Crea la tarjeta de cuenta compartida por los paneles.
     *
     * @param user identidad autenticada cuyo nombre se muestra
     * @param profile perfil mostrado y nombre alternativo si la identidad no contiene nombre
     * @param onSignOut accion de cierre de sesion
     * @return tarjeta con avatar, nombre, perfil y boton de cierre
     */
    public static VBox currentUserCard(AuthenticatedUser user, String profile, Runnable onSignOut) {
        SVGPath icon = new SVGPath();
        icon.setContent("M8 0 A4 4 0 1 0 8 8 A4 4 0 1 0 8 0 M0 18 C0 8 16 8 16 18 Z");
        icon.getStyleClass().add("current-user-icon");
        icon.setMouseTransparent(true);
        StackPane avatar = new StackPane(icon);
        avatar.getStyleClass().add("current-user-avatar");
        String displayName = user.displayName() == null || user.displayName().isBlank()
                ? user.username() : user.displayName();
        Label name = label(displayName == null || displayName.isBlank() ? profile : displayName,
                List.of("current-user-name"));
        Label role = label("Perfil " + profile, List.of("current-user-role"));
        VBox details = vBox(List.of("current-user-details"), name, role);
        details.setMinWidth(0);
        HBox.setHgrow(details, Priority.ALWAYS);
        HBox identity = hBox(List.of("current-user-identity"), avatar, details);
        Button signOut = actionButton("Cerrar sesión", List.of("sign-out-button"), () -> {
            Window owner = identity.getScene() == null ? null : identity.getScene().getWindow();
            if (ConfirmationDialog.confirm(owner, "Confirmar cierre de sesión",
                    "¿Quieres cerrar la sesión?", "Se cerrará tu sesión de CRUD2GUI y Microsoft.",
                    "Cerrar sesión", "Cancelar")) {
                onSignOut.run();
            }
        });
        return vBox(List.of("current-user-card"), identity, signOut);
    }

    /** Crea la acción de reinicio situada en la cabecera del contexto. */
    public static Button resetContextButton(String profile, Runnable action) {
        Button button = actionButton("Reiniciar contexto",
                List.of("secondary-button", "section-header-action", "reset-context-button"), action);
        button.setId(profile + "-reset-context");
        return button;
    }

    /**
     * Anade la cuenta al pie de la barra y permite desplazarla cuando falta altura.
     *
     * @param sidebar contenedor con la cabecera y los botones de navegacion
     * @param accountCard tarjeta de la cuenta activa
     * @return barra desplazable que conserva la altura natural de sus controles
     */
    private static ScrollPane scrollableSidebar(VBox sidebar, VBox accountCard) {
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        sidebar.getChildren().addAll(spacer, accountCard);
        sidebar.setMinHeight(Region.USE_PREF_SIZE);
        ScrollPane scroll = new ScrollPane(sidebar);
        scroll.getStyleClass().add("dashboard-sidebar");
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setMinHeight(0);
        return scroll;
    }

    /**
     * Construye la barra completa compartida por todos los perfiles, con logo UNED,
     * cabecera, enlaces y cuenta. Notifica la seleccion sin construir las paginas.
     *
     * @param <S> tipo que identifica las secciones
     * @param workspace nombre del panel mostrado junto al logo
     * @param accountCard tarjeta de la cuenta activa
     * @param sections secciones disponibles, en orden de presentacion
     * @param sectionLabel funcion que obtiene el texto de cada enlace
     * @param selectedSection propiedad compartida con el dashboard para navegar
     * @return barra desplazable con cabecera, enlaces y cuenta
     * @throws NullPointerException si el recurso del logo no existe
     */
    public static <S> ScrollPane dashboardSidebar(String workspace, VBox accountCard,
            List<S> sections, Function<S, String> sectionLabel, ObjectProperty<S> selectedSection) {
        VBox branding = vBox(List.of("current-user-details"),
                label("CRUD2GUI", List.of("sidebar-brand-name")),
                label(workspace, List.of("current-user-role")));
        branding.setMinWidth(0);
        HBox.setHgrow(branding, Priority.ALWAYS);
        ImageView logo = new ImageView(new Image(Objects.requireNonNull(
                UiComponents.class.getResource("/uned.png"), "No se encontro el logo de la UNED")
                .toExternalForm()));
        logo.setFitWidth(36);
        logo.setFitHeight(36);
        logo.setPreserveRatio(true);
        logo.setSmooth(true);
        logo.setAccessibleText("UNED");
        logo.getStyleClass().add("sidebar-uned-logo");
        StackPane frame = new StackPane(logo);
        frame.getStyleClass().add("sidebar-logo-frame");
        HBox header = hBox(List.of("sidebar-branding"), frame, branding);
        return createDashboardSidebar(header, accountCard, sections, sectionLabel, selectedSection);
    }

    /**
     * Compone el contenedor y sincroniza los enlaces con la seleccion del dashboard.
     *
     * @param <S> tipo que identifica las secciones
     * @param header cabecera ya construida
     * @param accountCard tarjeta de la cuenta
     * @param sections secciones ordenadas
     * @param sectionLabel funcion que obtiene sus etiquetas
     * @param selectedSection seleccion compartida con el dashboard
     * @return barra lateral completa y desplazable
     */
    private static <S> ScrollPane createDashboardSidebar(Node header, VBox accountCard,
            List<S> sections, Function<S, String> sectionLabel, ObjectProperty<S> selectedSection) {
        VBox sidebar = vBox(List.of("sidebar-content"), header);
        PseudoClass selected = PseudoClass.getPseudoClass("selected");
        boolean firstSection = true;
        for (S section : sections) {
            Button button = new Button(sectionLabel.apply(section));
            button.getStyleClass().add("sidebar-navigation-button");
            if (firstSection) {
                VBox.setMargin(button, new Insets(8, 0, 0, 0));
                firstSection = false;
            }
            Runnable updateSelection = () -> button.pseudoClassStateChanged(
                    selected, Objects.equals(section, selectedSection.get()));
            button.setOnAction(event -> selectedSection.set(section));
            selectedSection.addListener((observable, previous, current) -> updateSelection.run());
            updateSelection.run();
            sidebar.getChildren().add(button);
        }
        return scrollableSidebar(sidebar, accountCard);
    }

    /**
     * Crea un contenedor horizontal con la clase CSS {@code hbox} y las clases indicadas.
     * La separacion, alineacion y demas propiedades visuales se pueden definir en CSS.
     *
     * @param styleClasses clases CSS adicionales; puede ser una lista vacia, pero no {@code null}
     * @param children nodos hijos, en el orden en que se incorporan al contenedor
     * @return contenedor horizontal con los hijos y las clases proporcionados
     */
    public static HBox hBox(List<String> styleClasses, Node... children) {
        HBox box = new HBox(children);
        box.getStyleClass().add("hbox");
        box.getStyleClass().addAll(styleClasses);
        return box;
    }

    /**
     * Crea una insignia de estado de validación con símbolo, nombre visible e identificadores
     * estables para las etiquetas y el contenedor.
     *
     * @param status estado de validación que determina el símbolo, texto y clases CSS
     * @param labelId identificador de la etiqueta de estado; se usa como base para los demás IDs
     * @return insignia horizontal alineada a la izquierda y ajustada a su ancho preferido
     * @throws NullPointerException si {@code status} o {@code labelId} es {@code null}
     */
    public static HBox validationStatusBadge(ValidationStatus status, String labelId) {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(labelId, "labelId");
        String statusStyle = status.name().toLowerCase(Locale.ROOT).replace('_', '-');
        Label icon = label(status.symbol(), List.of("workflow-validation-status-icon"));
        icon.setId(labelId + "-icon");
        Label text = label(status.displayName(), List.of("workflow-validation-status-label"));
        text.setId(labelId);
        text.setWrapText(true);
        HBox badge = hBox(List.of("workflow-validation-status", "workflow-validation-status-" + statusStyle),
                icon, text);
        badge.setId(labelId + "-badge");
        badge.setAlignment(Pos.CENTER_LEFT);
        badge.setMaxWidth(Region.USE_PREF_SIZE);
        return badge;
    }

    /**
     * Crea un contenedor vertical con la clase CSS {@code vbox} y las clases indicadas.
     * La separacion, alineacion y demas propiedades visuales se pueden definir en CSS.
     *
     * @param styleClasses clases CSS adicionales; puede ser una lista vacia, pero no {@code null}
     * @param children nodos hijos, en el orden en que se incorporan al contenedor
     * @return contenedor vertical con los hijos y las clases proporcionados
     */
    public static VBox vBox(List<String> styleClasses, Node... children) {
        VBox box = new VBox(children);
        box.getStyleClass().add("vbox");
        box.getStyleClass().addAll(styleClasses);
        return box;
    }

    /**
     * Crea una etiqueta para informacion secundaria con la clase CSS {@code text-muted}.
     * El color, el tamano de fuente y el ajuste de linea se definen en la hoja de estilos.
     *
     * @param value texto que muestra la etiqueta
     * @return etiqueta con el estilo de texto secundario
     */
    public static Label mutedText(String value) {
        return label(value, List.of("text-muted"));
    }

    /**
     * Crea una etiqueta y le asigna las clases CSS indicadas, ademas de {@code label}.
     *
     * @param text texto que muestra la etiqueta
     * @param styleClasses clases CSS adicionales; puede ser una lista vacia, pero no {@code null}
     * @return etiqueta con el texto y las clases proporcionados
     */
    public static Label label(String text, List<String> styleClasses) {
        Label label = new Label(text);
        label.getStyleClass().addAll(styleClasses);
        return label;
    }

    /**
     * Crea una etiqueta con ocultación opcional cuando no contiene texto.
     *
     * @param text texto que muestra la etiqueta
     * @param styleClasses clases CSS adicionales
     * @param hideWhenEmpty si la etiqueta debe ocultarse y dejar de reservar espacio al vaciarse;
     *                      en ese caso, visible y managed quedan vinculadas
     * @return etiqueta con el texto, los estilos y el comportamiento indicados
     */
    public static Label label(String text, List<String> styleClasses, boolean hideWhenEmpty) {
        Label label = label(text, styleClasses);
        if (hideWhenEmpty) {
            label.visibleProperty().bind(label.textProperty().isNotEmpty());
            label.managedProperty().bind(label.visibleProperty());
        }
        return label;
    }

    /**
     * Crea un mensaje de panel que no reserva espacio mientras está vacío.
     *
     * @param id identificador de la etiqueta
     * @return etiqueta inicialmente vacía, con estilo de estado y ancho máximo disponible
     */
    public static Label statusLabel(String id) {
        Label label = label("", List.of("text-muted", "status-message"), true);
        label.setId(id);
        label.setMaxWidth(Double.MAX_VALUE);
        return label;
    }

    /**
     * Crea una etiqueta con gráfico que puede ocupar el ancho disponible.
     *
     * @param text texto de la etiqueta
     * @param styleClasses clases CSS adicionales de la etiqueta
     * @param graphic nodo que acompaña al texto, por ejemplo una insignia o un icono
     * @param graphicTextGap separación entre el gráfico y el texto, en píxeles
     * @return etiqueta con gráfico y sin límite de ancho máximo
     */
    public static Label labelWithGraphic(
            String text, List<String> styleClasses, Node graphic, double graphicTextGap) {
        Label label = label(text, styleClasses);
        label.setGraphic(graphic);
        label.setGraphicTextGap(graphicTextGap);
        label.setMaxWidth(Double.MAX_VALUE);
        return label;
    }

    /**
     * Crea un área de texto con edición, ajuste de línea, altura y estilos configurables.
     *
     * @param editable si el usuario puede modificar el contenido
     * @param wrapText si las líneas se ajustan al ancho disponible
     * @param prefRowCount número preferido de filas visibles
     * @param styleClasses clases CSS adicionales; puede ser una lista vacia, pero no {@code null}
     * @return área de texto inicialmente vacía con la configuración indicada
     */
    public static TextArea textArea(
            boolean editable, boolean wrapText, int prefRowCount, List<String> styleClasses) {
        TextArea area = new TextArea();
        area.setEditable(editable);
        area.setWrapText(wrapText);
        area.setPrefRowCount(prefRowCount);
        area.getStyleClass().addAll(styleClasses);
        return area;
    }

    /**
     * Crea un boton con la clase CSS {@code action-button} y conecta su activacion a una accion.
     * La accion se ejecuta en el hilo de JavaFX cuando se activa el boton, no al crearlo.
     *
     * @param label texto que muestra el boton
     * @param styleClasses clases CSS adicionales; puede ser una lista vacia, pero no {@code null}
     * @param action accion que ejecuta el boton; no debe ser {@code null} ni bloquear la interfaz
     * @return boton configurado con su accion y sus clases CSS
     */
    public static Button actionButton(String label, List<String> styleClasses, Runnable action) {
        Button button = new Button(label);
        button.setOnAction(event -> action.run());
        button.getStyleClass().add("action-button");
        button.getStyleClass().addAll(styleClasses);
        return button;
    }

    /**
     * Crea una tarjeta de navegación numerada con título, descripción y acción de selección.
     *
     * @param index posición del paso, empezando en cero
     * @param title título de la tarjeta
     * @param description explicación breve del paso
     * @param onSelect acción invocada con el índice al seleccionar la tarjeta
     * @return botón accesible por ratón y teclado
     */
    public static Button stepButton(int index, String title, String description, IntConsumer onSelect) {
        Objects.requireNonNull(onSelect, "onSelect");
        Label number = label(Integer.toString(index + 1), List.of("statement-step-number"));
        Label titleLabel = label(title, List.of("statement-step-title"));
        Label descriptionLabel = label(description, List.of("statement-step-description"));
        titleLabel.setMaxWidth(Double.MAX_VALUE);
        descriptionLabel.setMaxWidth(Double.MAX_VALUE);
        VBox labels = vBox(List.of("statement-step-labels"),
                titleLabel, descriptionLabel);
        labels.setMinWidth(0);
        labels.setMaxWidth(Double.MAX_VALUE);
        labels.setMaxHeight(Region.USE_PREF_SIZE);
        HBox graphic = new HBox(8, number, labels);
        graphic.getStyleClass().add("statement-step-graphic");
        graphic.setMaxHeight(Region.USE_PREF_SIZE);
        Button button = new Button();
        button.setGraphic(graphic);
        button.setAccessibleText("Paso " + (index + 1) + ": " + title);
        button.getStyleClass().add("statement-step");
        button.setId("statement-step-" + (index + 1));
        button.setMinWidth(0);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setPrefWidth(260);
        HBox.setHgrow(button, Priority.ALWAYS);
        button.setOnAction(event -> onSelect.accept(index));
        return button;
    }

    /**
     * Crea un indicador de progreso indeterminado con el estado inicial de visibilidad indicado.
     * Inicializa {@code visible} y {@code managed} con el mismo valor para que, si esta oculto,
     * no reserve espacio. Las dos propiedades no quedan vinculadas para cambios posteriores.
     *
     * @param visible si el indicador se muestra y participa inicialmente en el layout
     * @param styleClasses clases CSS adicionales a {@code progress-indicator};
     *                     puede ser una lista vacia, pero no {@code null}
     * @return indicador de progreso con el estado inicial y las clases proporcionados
     */
    public static ProgressIndicator progressIndicator(
            boolean visible, List<String> styleClasses) {
        return progressIndicator(visible, styleClasses, false);
    }

    /**
     * Crea un indicador con sincronización opcional entre visibilidad y participación en el layout.
     *
     * @param visible visibilidad inicial del indicador
     * @param styleClasses clases CSS adicionales a {@code progress-indicator};
     *                     puede ser una lista vacia, pero no {@code null}
     * @param bindManagedToVisible si {@code managed} debe seguir los cambios de {@code visible};
     *                             si es falso, solo se igualan sus valores iniciales
     * @return indicador configurado con sus estilos y la sincronización solicitada
     */
    public static ProgressIndicator progressIndicator(
            boolean visible, List<String> styleClasses, boolean bindManagedToVisible) {
        ProgressIndicator progress = new ProgressIndicator();
        progress.setVisible(visible);
        progress.setManaged(visible);
        if (bindManagedToVisible) {
            progress.managedProperty().bind(progress.visibleProperty());
        }
        progress.getStyleClass().add("progress-indicator");
        progress.getStyleClass().addAll(styleClasses);
        return progress;
    }

    /**
     * Crea la cabecera con la seccion actual, el titulo y la descripcion.
     *
     * @param sectionName nombre de la seccion seleccionada en el menu
     * @param titleText titulo principal
     * @param subtitleText descripcion de la seccion
     * @return contenedor vertical de la cabecera
     */
    public static VBox sectionHeader(String sectionName, String titleText, String subtitleText) {
        Label breadCrumb = label("CRUD2GUI  /  " + sectionName, List.of("section-breadcrumb"));
        Label title = label(titleText, List.of("section-title"));
        Label subtitle = label(subtitleText, List.of("section-subtitle"));
        return new VBox(6, breadCrumb, title, subtitle);
    }

    /**
     * Crea una cabecera con los textos a la izquierda y un boton de accion a la derecha.
     * Para una cabecera sin boton, utiliza la sobrecarga de tres parametros.
     * La vista que llama al metodo configura el texto, el estilo y la accion del boton.
     *
     * @param sectionName nombre que aparece en la ruta de la cabecera
     * @param titleText titulo principal
     * @param subtitleText descripcion de la seccion
     * @param actionButton boton previamente configurado; no debe ser {@code null}
     * @return contenedor horizontal con los textos y el boton
     * @throws NullPointerException si el boton es {@code null}
     */
    public static HBox sectionHeader(
            String sectionName, String titleText, String subtitleText, Button actionButton) {
        Objects.requireNonNull(actionButton, "actionButton");
        VBox heading = sectionHeader(sectionName, titleText, subtitleText);
        heading.setMinWidth(0);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        actionButton.setMinWidth(Region.USE_PREF_SIZE);
        return hBox(List.of("section-header"), heading, spacer, actionButton);
    }

    /**
     * Crea un conector decorativo cuya forma indica la dirección del siguiente paso.
     *
     * @param direction orientación del conector
     * @return panel transparente a los eventos del ratón que contiene la flecha
     */
    public static StackPane arrowConnector(Direction direction) {
        SVGPath arrow = new SVGPath();

        switch (direction) {
            case RIGHT:
                arrow.setContent("M 3 3 L 11 11 L 3 19");
                break;
            case LEFT:
                arrow.setContent("M 11 3 L 3 11 L 11 19");
                break;
            case DOWN:
                arrow.setContent("M 3 3 L 11 11 L 19 3");
                break;
            case UP:
                arrow.setContent("M 3 11 L 11 3 L 19 11");
                break;
        }

        arrow.getStyleClass().add("statement-connector-arrow");

        StackPane connector = new StackPane(arrow);
        connector.getStyleClass().add("statement-connector");
        connector.setMouseTransparent(true);

        return connector;
    }

    

}
