package com.crud2gui.crud;

import com.crud2gui.crud.runtime.CrudRuntime.Argument;
import com.crud2gui.crud.runtime.CrudRuntime.FieldState;
import com.crud2gui.crud.runtime.CrudRuntime.ObjectState;
import com.crud2gui.crud.runtime.CrudRuntime.Operation;
import com.crud2gui.crud.runtime.CrudRuntime.Parameter;
import com.crud2gui.crud.runtime.CrudRuntime.TypeDescriptor;
import com.crud2gui.crud.runtime.CrudRuntime.ValueType;
import com.crud2gui.model.MethodInfo;
import com.crud2gui.model.ProjectModel;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Metodos de una clase que modifican una de sus colecciones.
 *
 * <p>Se usa primero la evidencia del modelo (el metodo llama a {@code add} o {@code remove} sobre el
 * atributo) y, si no la hay, el nombre y los tipos de sus parametros.</p>
 *
 * @param adders reciben un elemento ya existente
 * @param factories crean el elemento a partir de sus datos
 * @param removers quitan un elemento
 */
public record CollectionMethods(List<Operation> adders, List<Operation> factories, List<Operation> removers) {

    private static final Pattern ADD = Pattern.compile("^(add|anadir|agregar|crear|registrar|nuevo|insertar)");
    private static final Pattern REMOVE = Pattern.compile("^(remove|delete|eliminar|borrar|quitar)");
    private static final List<String> MODEL_ADD = List.of("add", "addAll", "addFirst", "addLast", "put",
            "putIfAbsent", "offer", "push");
    private static final List<String> MODEL_REMOVE = List.of("remove", "removeIf", "removeAll", "removeFirst",
            "removeLast", "poll", "pop");

    public boolean isReadOnly() {
        return adders.isEmpty() && factories.isEmpty() && removers.isEmpty();
    }

    public static CollectionMethods of(TypeDescriptor type, String field, ValueType element, ProjectModel model) {
        List<Operation> adders = new ArrayList<>();
        List<Operation> factories = new ArrayList<>();
        List<Operation> removers = new ArrayList<>();
        for (Operation method : type.methods()) {
            List<String> calls = modelCalls(type, method, field, model);
            boolean adds = calls.stream().anyMatch(MODEL_ADD::contains);
            boolean removes = calls.stream().anyMatch(MODEL_REMOVE::contains);
            if (!adds && !removes && element != null && mentions(method, field, element)) {
                String name = normalize(method.name());
                // Recibir un elemento junto a otros datos es operar sobre el, no darlo de alta
                boolean operatesOnElement = method.parameters().size() > 1 && method.parameters().stream()
                        .anyMatch(p -> p.type().typeName().equals(element.typeName()));
                adds = !operatesOnElement && ADD.matcher(name).find();
                removes = REMOVE.matcher(name).find();
            }
            if (removes && !method.parameters().isEmpty()) {
                removers.add(method);
            } else if (adds) {
                boolean existing = element != null && method.parameters().size() == 1
                        && method.parameters().get(0).type().typeName().equals(element.typeName());
                (existing ? adders : factories).add(method);
            }
        }
        return new CollectionMethods(List.copyOf(adders), List.copyOf(factories), List.copyOf(removers));
    }

    /**
     * Completa los argumentos de un metodo de borrado con los datos del elemento elegido.
     *
     * @return vacio si algun parametro no se puede deducir y hay que pedirlo
     */
    public static Optional<List<Argument>> removalArguments(Operation method, ValueType element,
                                                            Integer reference, String value,
                                                            ObjectState target) {
        List<Argument> arguments = new ArrayList<>();
        for (Parameter parameter : method.parameters()) {
            if (parameter.type().typeName().equals(element.typeName())) {
                arguments.add(reference != null ? Argument.reference(reference) : Argument.of(value));
                continue;
            }
            if (target == null) {
                return Optional.empty();
            }
            String name = normalize(parameter.name());
            FieldState match = target.fields().stream()
                    .filter(field -> normalize(field.name()).equals(name))
                    .findFirst()
                    .or(() -> target.fields().stream()
                            .filter(field -> name.startsWith(normalize(field.name())))
                            .findFirst())
                    .orElse(null);
            if (match == null || match.reference() != null) {
                return Optional.empty();
            }
            arguments.add(Argument.of(match.value()));
        }
        return Optional.of(arguments);
    }

    private static List<String> modelCalls(TypeDescriptor type, Operation method, String field, ProjectModel model) {
        if (model == null) {
            return List.of();
        }
        List<String> calls = new ArrayList<>();
        for (String owner : type.assignableTo()) {
            String id = owner.replace('$', '.');
            model.types().stream().filter(info -> id.equals(info.id()))
                    .flatMap(info -> info.methods().stream())
                    .filter(info -> sameSignature(info, method))
                    .flatMap(info -> info.collectionOperations().stream())
                    .filter(call -> call.field().equals(field))
                    .forEach(call -> calls.add(call.method()));
        }
        return calls;
    }

    private static boolean sameSignature(MethodInfo info, Operation method) {
        return info.name().equals(method.name()) && info.parameters().size() == method.parameters().size();
    }

    /** El nombre o los parametros del metodo aluden al tipo del elemento o al atributo. */
    private static boolean mentions(Operation method, String field, ValueType element) {
        if (method.parameters().stream().anyMatch(p -> p.type().typeName().equals(element.typeName()))) {
            return true;
        }
        String name = normalize(method.name());
        String simple = normalize(element.display());
        String plural = normalize(field);
        String singular = plural.replaceFirst("(es|s)$", "");
        return name.contains(simple) || name.contains(plural)
                || singular.length() > 2 && name.contains(singular);
    }

    private static String normalize(String text) {
        return Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
    }
}
