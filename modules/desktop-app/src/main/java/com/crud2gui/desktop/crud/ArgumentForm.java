package com.crud2gui.desktop.crud;

import com.crud2gui.crud.runtime.CrudRuntime.Argument;
import com.crud2gui.crud.runtime.CrudRuntime.ObjectState;
import com.crud2gui.crud.runtime.CrudRuntime.Operation;
import com.crud2gui.crud.runtime.CrudRuntime.Parameter;
import com.crud2gui.crud.runtime.CrudRuntime.ValueType;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/** Formulario generado a partir de los parametros de un constructor o metodo. */
final class ArgumentForm extends GridPane {

    /** Datos de los objetos existentes que el formulario necesita. */
    interface Objects {
        List<ObjectState> compatible(ValueType type);

        /** Crea un objeto nuevo del tipo pedido; {@code null} si se cancela. */
        Integer create(ValueType type);
    }

    private final List<Supplier<Argument>> readers = new ArrayList<>();

    ArgumentForm(Operation operation, List<Argument> initial, Objects objects) {
        setHgap(12);
        setVgap(10);
        for (int i = 0; i < operation.parameters().size(); i++) {
            Parameter parameter = operation.parameters().get(i);
            Argument value = i < initial.size() ? initial.get(i) : Argument.none();
            Label label = new Label(parameter.name() + " : " + parameter.type().display());
            label.setMinWidth(Region.USE_PREF_SIZE);
            add(label, 0, i);
            javafx.scene.Node control = control(parameter.type(), value, objects, "crud-arg-" + i);
            add(control, 1, i);
        }
    }

    List<Argument> arguments() {
        return readers.stream().map(Supplier::get).toList();
    }

    private javafx.scene.Node control(ValueType type, Argument value, Objects objects, String id) {
        switch (type.kind()) {
            case BOOLEAN -> {
                CheckBox box = new CheckBox();
                box.setId(id);
                box.setSelected(Boolean.parseBoolean(value.text()));
                readers.add(() -> Argument.of(Boolean.toString(box.isSelected())));
                return box;
            }
            case ENUM -> {
                ComboBox<String> box = new ComboBox<>();
                box.setId(id);
                box.getItems().addAll(type.options());
                box.setValue(value.text());
                readers.add(() -> box.getValue() == null ? Argument.none() : Argument.of(box.getValue()));
                return box;
            }
            case DATE -> {
                DatePicker picker = new DatePicker(date(value.text()));
                picker.setId(id);
                readers.add(() -> picker.getValue() == null ? Argument.none()
                        : Argument.of(picker.getValue().toString()));
                return picker;
            }
            case OBJECT -> {
                return objectSelector(type, value, objects, id);
            }
            case COLLECTION -> {
                ListView<ObjectState> list = new ListView<>();
                list.setId(id);
                list.setPrefSize(280, 110);
                list.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
                list.getItems().addAll(objects.compatible(type.element()));
                list.setCellFactory(view -> new ListCell<>() {
                    @Override protected void updateItem(ObjectState item, boolean empty) {
                        super.updateItem(item, empty);
                        setText(empty || item == null ? null : item.label());
                    }
                });
                list.setPlaceholder(new Label("No hay objetos compatibles: se enviará vacía."));
                readers.add(() -> new Argument(null, list.getSelectionModel().getSelectedItems().stream()
                        .map(ObjectState::id).toList()));
                return list;
            }
            case UNSUPPORTED -> {
                readers.add(Argument::none);
                return new Label("Tipo no soportado: se enviará null.");
            }
            default -> {
                TextField field = new TextField(value.text() == null || "null".equals(value.text())
                        ? "" : value.text());
                field.setId(id);
                field.setPrefWidth(280);
                readers.add(() -> Argument.of(field.getText()));
                return field;
            }
        }
    }

    private javafx.scene.Node objectSelector(ValueType type, Argument value, Objects objects, String id) {
        ComboBox<ObjectState> box = new ComboBox<>();
        box.setId(id);
        box.setPrefWidth(280);
        box.setPromptText("(ninguno)");
        box.setConverter(new StringConverter<>() {
            @Override public String toString(ObjectState state) { return state == null ? "" : state.label(); }
            @Override public ObjectState fromString(String text) { return null; }
        });
        Function<Integer, Void> reload = selected -> {
            box.getItems().setAll(objects.compatible(type));
            box.getItems().stream().filter(o -> java.util.Objects.equals(o.id(), selected)).findFirst()
                    .ifPresent(box::setValue);
            return null;
        };
        reload.apply(value.references().isEmpty() ? null : value.references().get(0));
        Button create = new Button("+ Nuevo");
        create.setId(id + "-new");
        create.setOnAction(event -> {
            Integer created = objects.create(type);
            if (created != null) {
                reload.apply(created);
            }
        });
        readers.add(() -> box.getValue() == null ? Argument.none() : Argument.reference(box.getValue().id()));
        return new HBox(8, box, create);
    }

    private static LocalDate date(String text) {
        try {
            return text == null ? null : LocalDate.parse(text);
        } catch (DateTimeParseException exception) {
            return null;
        }
    }
}
