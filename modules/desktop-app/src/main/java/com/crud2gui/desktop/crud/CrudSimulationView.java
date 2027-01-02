package com.crud2gui.desktop.crud;

import com.crud2gui.crud.CollectionMethods;
import com.crud2gui.crud.runtime.CrudRuntime;
import com.crud2gui.crud.runtime.CrudRuntime.Argument;
import com.crud2gui.crud.runtime.CrudRuntime.CallResult;
import com.crud2gui.crud.runtime.CrudRuntime.Element;
import com.crud2gui.crud.runtime.CrudRuntime.FieldState;
import com.crud2gui.crud.runtime.CrudRuntime.ObjectState;
import com.crud2gui.crud.runtime.CrudRuntime.Operation;
import com.crud2gui.crud.runtime.CrudRuntime.TypeDescriptor;
import com.crud2gui.crud.runtime.CrudRuntime.ValueKind;
import com.crud2gui.crud.runtime.CrudRuntime.ValueType;
import com.crud2gui.desktop.ui.UiComponents;
import com.crud2gui.model.ProjectModel;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Explorador de objetos: crearlos, ver su estado, invocar sus metodos y eliminarlos.
 *
 * <p>Todas las operaciones llaman al codigo del alumno a traves de {@link CrudRuntime}.</p>
 */
public final class CrudSimulationView extends VBox {

    /** Pide los argumentos de una operacion; vacio si se cancela. */
    interface Prompter {
        Optional<List<Argument>> prompt(String title, Operation operation, List<Argument> initial,
                                        ArgumentForm.Objects objects);
    }

    private final CrudRuntime runtime;
    private final ProjectModel model;
    private final Prompter prompter;
    private final Predicate<String> confirm;
    private final Map<String, TypeDescriptor> types = new LinkedHashMap<>();
    private final String manager;
    private final VBox explorer = new VBox(6);
    private final VBox detail = new VBox(14);
    private final ListView<String> history = new ListView<>();
    private List<ObjectState> objects = List.of();
    private Integer selected;

    public CrudSimulationView(CrudRuntime runtime, ProjectModel model, String managerId) {
        this(runtime, model, managerId, CrudSimulationView::dialog, CrudSimulationView::alert);
    }

    CrudSimulationView(CrudRuntime runtime, ProjectModel model, String managerId,
                       Prompter prompter, Predicate<String> confirm) {
        super(12);
        this.runtime = runtime;
        this.model = model;
        this.prompter = prompter;
        this.confirm = confirm;
        runtime.types().forEach(type -> types.put(type.name(), type));
        manager = types.keySet().stream().filter(name -> name.replace('$', '.').equals(managerId))
                .findFirst().orElse(null);
        runtime.warnings().forEach(warning -> getChildren().add(text("⚠ " + warning, "crud-warning")));
        explorer.getStyleClass().add("crud-panel");
        explorer.setMinWidth(240);
        explorer.setPrefWidth(260);
        detail.getStyleClass().add("crud-panel");
        detail.setId("crud-detail");
        HBox.setHgrow(detail, Priority.ALWAYS);
        history.setId("crud-history");
        history.setPrefHeight(170);
        history.setPlaceholder(new Label("Aquí aparecerán las operaciones y la salida por consola."));
        getChildren().addAll(new HBox(12, explorer, detail),
                UiComponents.label("Historial y consola", List.of("validation-block-title")), history);
        render();
    }

    private void render() {
        objects = runtime.snapshot();
        if (selected != null && object(selected) == null) {
            selected = null;
        }
        renderExplorer();
        renderDetail();
    }

    private void renderExplorer() {
        explorer.getChildren().setAll(UiComponents.label("Clases", List.of("validation-block-title")));
        types.values().stream().filter(TypeDescriptor::instantiable)
                .sorted(Comparator.comparing((TypeDescriptor type) -> !type.name().equals(manager))
                        .thenComparing(TypeDescriptor::simpleName))
                .forEach(type -> {
                    boolean isManager = type.name().equals(manager);
                    Label name = text((isManager ? "★ " : "") + type.simpleName(), "crud-type-name");
                    Region space = new Region();
                    HBox.setHgrow(space, Priority.ALWAYS);
                    Button create = button("+ Crear", "crud-new-" + type.simpleName(),
                            () -> createObject(type));
                    HBox row = new HBox(8, name, space, create);
                    row.getStyleClass().add("crud-type-row");
                    explorer.getChildren().add(row);
                });
        explorer.getChildren().add(UiComponents.label("Objetos (" + objects.size() + ")",
                List.of("validation-block-title")));
        if (objects.isEmpty()) {
            explorer.getChildren().add(text(manager == null ? "Crea el primer objeto."
                    : "Empieza creando la clase gestora (★).", "crud-muted"));
        }
        for (ObjectState state : objects) {
            Button item = button(state.label(), "crud-object-" + state.id(), () -> select(state.id()));
            item.getStyleClass().add("crud-object");
            if (java.util.Objects.equals(selected, state.id())) {
                item.getStyleClass().add("crud-object-selected");
            }
            item.setMaxWidth(Double.MAX_VALUE);
            explorer.getChildren().add(item);
        }
    }

    private void renderDetail() {
        detail.getChildren().clear();
        ObjectState state = selected == null ? null : object(selected);
        if (state == null) {
            detail.getChildren().add(text("Selecciona un objeto para ver su estado y sus métodos.", "crud-muted"));
            return;
        }
        TypeDescriptor type = types.get(state.type());
        Label title = UiComponents.label(state.label(), List.of("validation-block-title"));
        title.setId("crud-detail-title");
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        Button delete = button("Eliminar objeto", "crud-delete", () -> deleteObject(state));
        delete.getStyleClass().add("crud-danger");
        detail.getChildren().add(new HBox(8, title, space, delete));

        GridPane attributes = new GridPane();
        attributes.setHgap(14);
        attributes.setVgap(8);
        int row = 0;
        for (FieldState field : state.fields()) {
            if (field.type().kind() == ValueKind.COLLECTION) {
                continue;
            }
            attributes.add(text(field.name() + " : " + field.type().display(), "crud-attribute"), 0, row);
            attributes.add(value(field.value(), field.reference(), "crud-value-" + field.name()), 1, row);
            attributes.add(editor(state, type, field), 2, row++);
        }
        if (row > 0) {
            detail.getChildren().addAll(text("Estado", "crud-subtitle"), attributes);
        }
        state.fields().stream().filter(field -> field.type().kind() == ValueKind.COLLECTION)
                .forEach(field -> detail.getChildren().add(collection(state, type, field)));

        if (type != null && !type.methods().isEmpty()) {
            FlowPane methods = new FlowPane(8, 8);
            for (Operation method : type.methods()) {
                Button run = button(method.signature(), "crud-method-" + method.name(),
                        () -> run(state, method, List.of()));
                methods.getChildren().add(run);
            }
            detail.getChildren().addAll(text("Métodos", "crud-subtitle"), methods);
        }
    }

    private Node editor(ObjectState state, TypeDescriptor type, FieldState field) {
        Operation setter = type == null ? null : type.methods().stream()
                .filter(method -> method.id().equals(field.setterId())).findFirst().orElse(null);
        if (setter == null) {
            Label locked = text("🔒", "crud-muted");
            locked.setTooltip(new Tooltip("Solo lectura: la clase no ofrece un setter para este atributo."));
            return locked;
        }
        Argument current = field.reference() != null ? Argument.reference(field.reference())
                : Argument.of("null".equals(field.value()) ? null : field.value());
        return button("Editar", "crud-edit-" + field.name(), () -> run(state, setter, List.of(current)));
    }

    private Node collection(ObjectState state, TypeDescriptor type, FieldState field) {
        ValueType element = field.type().element();
        CollectionMethods operations = type == null ? new CollectionMethods(List.of(), List.of(), List.of())
                : CollectionMethods.of(type, field.name(), element, model);
        VBox box = new VBox(6, text(field.name() + " : " + field.type().display()
                + " (" + field.elements().size() + ")", "crud-subtitle"));
        box.getStyleClass().add("crud-collection");
        for (int i = 0; i < field.elements().size(); i++) {
            Element item = field.elements().get(i);
            HBox row = new HBox(8, value(item.value(), item.reference(), "crud-element-" + field.name() + "-" + i));
            Region space = new Region();
            HBox.setHgrow(space, Priority.ALWAYS);
            row.getChildren().add(space);
            for (Operation remover : operations.removers()) {
                String caption = operations.removers().size() == 1 ? "Quitar" : "Quitar · " + remover.name();
                row.getChildren().add(button(caption, "crud-remove-" + field.name() + "-" + i,
                        () -> removeElement(state, element, item, remover)));
            }
            row.getStyleClass().add("crud-element");
            box.getChildren().add(row);
        }
        if (field.elements().isEmpty()) {
            box.getChildren().add(text("Sin elementos.", "crud-muted"));
        }
        HBox actions = new HBox(8);
        operations.adders().forEach(method -> actions.getChildren().add(button(
                "Añadir · " + method.name(), "crud-add-" + field.name(),
                () -> changeCollection(state, method, List.of()))));
        operations.factories().forEach(method -> actions.getChildren().add(button(
                "Crear y añadir · " + method.name(), "crud-create-" + field.name(),
                () -> changeCollection(state, method, List.of()))));
        if (!actions.getChildren().isEmpty()) {
            box.getChildren().add(actions);
        }
        if (operations.isReadOnly()) {
            box.getChildren().add(text("🔒 Solo lectura: no se han encontrado métodos para modificarla.",
                    "crud-muted"));
        }
        return box;
    }

    private Node value(String value, Integer reference, String id) {
        if (reference != null && object(reference) != null) {
            Button link = button(object(reference).label(), id, () -> select(reference));
            link.getStyleClass().add("crud-link");
            return link;
        }
        Label label = text(value, "crud-value");
        label.setId(id);
        return label;
    }

    private void select(int id) {
        selected = id;
        render();
    }

    private void createObject(TypeDescriptor type) {
        Integer created = newObject(type);
        if (created != null) {
            selected = created;
        }
        render();
    }

    private Integer newObject(TypeDescriptor type) {
        if (type.constructors().isEmpty()) {
            log("✖ " + type.simpleName() + " no tiene constructores accesibles.");
            return null;
        }
        Operation constructor = choose("Constructor de " + type.simpleName(), type.constructors(),
                Operation::signature);
        if (constructor == null) {
            return null;
        }
        Optional<List<Argument>> arguments = arguments("Crear " + type.simpleName(), constructor, List.of());
        if (arguments.isEmpty()) {
            return null;
        }
        CallResult result = runtime.create(type.name(), constructor.id(), arguments.get());
        report("new " + constructor.signature(), result);
        objects = runtime.snapshot();
        return result.createdId();
    }

    private Optional<List<Argument>> arguments(String title, Operation operation, List<Argument> initial) {
        if (operation.parameters().isEmpty()) {
            return Optional.of(List.of());
        }
        return prompter.prompt(title, operation, initial, new ArgumentForm.Objects() {
            @Override public List<ObjectState> compatible(ValueType type) {
                return runtime.snapshot().stream()
                        .filter(state -> types.containsKey(state.type())
                                && types.get(state.type()).assignableTo().contains(type.typeName()))
                        .toList();
            }

            @Override public Integer create(ValueType type) {
                List<TypeDescriptor> concrete = types.values().stream()
                        .filter(c -> c.instantiable() && c.assignableTo().contains(type.typeName()))
                        .toList();
                TypeDescriptor chosen = choose("Tipo de " + type.display(), concrete, TypeDescriptor::simpleName);
                return chosen == null ? null : newObject(chosen);
            }
        });
    }

    private CallResult run(ObjectState state, Operation method, List<Argument> initial) {
        Optional<List<Argument>> arguments = arguments(state.label() + " · " + method.name(), method, initial);
        if (arguments.isEmpty()) {
            render();
            return null;
        }
        return invoke(state, method, arguments.get());
    }

    private CallResult invoke(ObjectState state, Operation method, List<Argument> arguments) {
        CallResult result = runtime.invoke(state.id(), method.id(), arguments);
        report(state.label() + " → " + method.name() + "()", result);
        render();
        return result;
    }

    private void changeCollection(ObjectState state, Operation method, List<Argument> initial) {
        warnIfUnchanged(run(state, method, initial));
    }

    private void removeElement(ObjectState state, ValueType element, Element item, Operation remover) {
        ObjectState target = item.reference() == null ? null : object(item.reference());
        Optional<List<Argument>> known = CollectionMethods.removalArguments(remover, element,
                item.reference(), item.value(), target);
        warnIfUnchanged(known.isPresent() ? invoke(state, remover, known.get()) : run(state, remover, List.of()));
    }

    private void warnIfUnchanged(CallResult result) {
        if (result != null && result.ok() && !result.changed()) {
            log("⚠ El método se ejecutó, pero no cambió ningún objeto (p. ej. duplicado o no encontrado).");
        }
    }

    private void deleteObject(ObjectState state) {
        List<Integer> impact = runtime.deletionImpact(state.id());
        String names = String.join("\n", impact.stream().map(this::object).filter(java.util.Objects::nonNull)
                .map(ObjectState::label).toList());
        if (!confirm.test("Se eliminarán estos objetos (incluidas sus partes por composición):\n\n" + names)) {
            return;
        }
        CallResult result = runtime.delete(state.id());
        report("Eliminar " + state.label(), result);
        render();
    }

    private void report(String operation, CallResult result) {
        StringBuilder entry = new StringBuilder(result.ok() ? "✔ " : "✖ ").append(operation);
        if (result.returnValue() != null) {
            entry.append(" = ").append(result.returnValue());
        }
        if (result.error() != null) {
            entry.append("  —  ").append(result.error());
        }
        if (!result.console().isBlank()) {
            entry.append('\n').append(result.console().stripTrailing());
        }
        log(entry.toString());
    }

    private void log(String entry) {
        history.getItems().add(0, entry);
        history.scrollTo(0);
    }

    private ObjectState object(Integer id) {
        return objects.stream().filter(state -> java.util.Objects.equals(state.id(), id)).findFirst().orElse(null);
    }

    private <T> T choose(String title, List<T> options, java.util.function.Function<T, String> caption) {
        if (options.size() <= 1) {
            return options.isEmpty() ? null : options.get(0);
        }
        Map<String, T> captions = new LinkedHashMap<>();
        options.forEach(option -> captions.put(caption.apply(option), option));
        List<String> names = new ArrayList<>(captions.keySet());
        ChoiceDialog<String> dialog = new ChoiceDialog<>(names.get(0), names);
        dialog.setTitle(title);
        dialog.setHeaderText(title);
        return dialog.showAndWait().map(captions::get).orElse(null);
    }

    private static Optional<List<Argument>> dialog(String title, Operation operation, List<Argument> initial,
                                                   ArgumentForm.Objects objects) {
        ArgumentForm form = new ArgumentForm(operation, initial, objects);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText(operation.signature());
        dialog.setResizable(true);
        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        return dialog.showAndWait().filter(ButtonType.OK::equals).map(ignored -> form.arguments());
    }

    private static boolean alert(String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.OK, ButtonType.CANCEL);
        alert.setHeaderText("Confirmar eliminación");
        return alert.showAndWait().filter(ButtonType.OK::equals).isPresent();
    }

    private static Button button(String caption, String id, Runnable action) {
        Button button = new Button(caption);
        button.setId(id);
        button.setMnemonicParsing(false);
        button.setOnAction(event -> action.run());
        return button;
    }

    private static Label text(String value, String style) {
        Label label = new Label(value);
        label.getStyleClass().add(style);
        label.setWrapText(true);
        return label;
    }
}
