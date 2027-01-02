package com.crud2gui.crud.runtime;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Stream;

/**
 * Ejecutor dentro del mismo proceso: compila los fuentes y actua sobre ellos por reflexion.
 *
 * <p>Las modificaciones se hacen siempre llamando a constructores y metodos del alumno; la
 * reflexion sobre atributos privados solo se usa para leer. Un bucle infinito deja el ejecutor
 * inservible y {@code System.exit} cierra la aplicacion.</p>
 */
public final class LocalCrudRuntime implements CrudRuntime {

    /** Tiempo maximo de cada llamada al codigo del alumno. */
    private static final int TIMEOUT_SECONDS = 5;

    /** Carpeta temporal con las clases compiladas. */
    private final Path classes;
    /** Cargador propio, aislado del classpath de la aplicacion. */
    private final URLClassLoader loader;
    /** Descripcion de cada clase utilizable, indexada por su nombre binario. */
    private final Map<String, TypeDescriptor> descriptors = new LinkedHashMap<>();
    /** Constructores y metodos invocables, indexados como {@code clase::firma}. */
    private final Map<String, Executable> executables = new LinkedHashMap<>();
    /** Objetos registrados por su identificador, en orden de registro. */
    private final Map<Integer, Object> objects = new LinkedHashMap<>();
    /** Indice inverso por identidad, sin usar {@code equals} ni {@code hashCode} del alumno. */
    private final Map<Object, Integer> ids = new IdentityHashMap<>();
    /** Atributos de composicion, como {@code paquete.Clase#atributo}. */
    private final Set<String> compositions;
    /** Avisos detectados al cargar el codigo. */
    private final List<String> warnings = new ArrayList<>();
    /** Hilo unico que ejecuta el codigo del alumno para poder limitar su duracion. */
    private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "crud-runtime");
        thread.setDaemon(true);
        return thread;
    });
    /** Identificador que recibira el siguiente objeto; no se reutilizan. */
    private int nextId = 1;
    /** Indica que una llamada supero el tiempo maximo y no se admiten mas. */
    private boolean blocked;

    /**
     * Compila y carga los fuentes de una carpeta.
     *
     * @param sources carpeta con los ficheros {@code .java} del alumno
     * @param compositions atributos cuya relacion es de composicion, como {@code paquete.Clase#atributo}
     * @throws IOException si no hay fuentes o no compilan
     */
    public LocalCrudRuntime(Path sources, Set<String> compositions) throws IOException {
        this.compositions = Set.copyOf(compositions);
        classes = Files.createTempDirectory("crud2gui-classes-");
        URLClassLoader created = null;
        try {
            List<Path> files = javaFiles(sources);
            Charset charset = charsetOf(files);
            compile(files, charset);
            for (Path file : files) {
                if (Files.readString(file, charset).contains("System.exit(")) {
                    warnings.add("El código llama a System.exit: ejecutar ese método cerrará la aplicación.");
                    break;
                }
            }
            created = new URLClassLoader(new URL[] {classes.toUri().toURL()},
                    ClassLoader.getPlatformClassLoader());
            loader = created;
            loadClasses();
        } catch (IOException | RuntimeException | LinkageError exception) {
            if (created != null) {
                created.close();
            }
            deleteRecursively(classes);
            worker.shutdownNow();
            throw exception instanceof IOException io ? io
                    : new IOException("No se pudo cargar el código: " + exception, exception);
        }
    }

    /**
     * Devuelve las clases utilizables; no incluye enumerados, excepciones ni lanzadoras.
     *
     * @return descripcion de cada clase, ordenada por nombre binario
     */
    @Override
    public List<TypeDescriptor> types() {
        return List.copyOf(descriptors.values());
    }

    /**
     * Devuelve los avisos detectados al cargar el codigo.
     *
     * @return copia de los avisos, vacia si no hay ninguno
     */
    @Override
    public List<String> warnings() {
        return List.copyOf(warnings);
    }

    /**
     * Crea un objeto llamando a un constructor del alumno.
     *
     * @param type nombre binario de la clase
     * @param constructorId identificador del constructor
     * @param arguments un argumento por cada parametro, en orden
     * @return resultado de la llamada, con el identificador del objeto creado si tiene exito
     */
    @Override
    public synchronized CallResult create(String type, String constructorId, List<Argument> arguments) {
        if (!(executables.get(type + "::" + constructorId) instanceof Constructor<?> constructor)) {
            return failure("Constructor no disponible: " + constructorId);
        }
        return call(constructor, arguments, constructor::newInstance, true);
    }

    /**
     * Invoca un metodo del alumno sobre un objeto registrado.
     *
     * @param objectId objeto sobre el que se invoca
     * @param methodId identificador del metodo
     * @param arguments un argumento por cada parametro, en orden
     * @return valor devuelto, salida por consola, error y si cambio el estado
     */
    @Override
    public synchronized CallResult invoke(int objectId, String methodId, List<Argument> arguments) {
        Object target = objects.get(objectId);
        if (target == null) {
            return failure("El objeto ya no existe.");
        }
        if (!(executables.get(target.getClass().getName() + "::" + methodId) instanceof Method method)) {
            return failure("Método no disponible: " + methodId);
        }
        return call(method, arguments, values -> method.invoke(target, values), false);
    }

    /**
     * Lee el estado actual de todos los objetos, incluidos los creados internamente por el codigo.
     *
     * @return estado de cada objeto, o una lista vacia si el ejecutor esta bloqueado
     */
    @Override
    public synchronized List<ObjectState> snapshot() {
        if (blocked) {
            return List.of();
        }
        discover();
        List<ObjectState> states = new ArrayList<>();
        objects.forEach((id, object) -> states.add(state(id, object)));
        return states;
    }

    /**
     * Calcula los objetos que desaparecerian al eliminar uno, siguiendo sus composiciones.
     *
     * @param objectId objeto que se quiere eliminar
     * @return identificadores afectados, empezando por el indicado; vacio si no existe
     */
    @Override
    public synchronized List<Integer> deletionImpact(int objectId) {
        if (blocked || !objects.containsKey(objectId)) {
            return List.of();
        }
        discover();
        Set<Integer> impact = new LinkedHashSet<>();
        Deque<Integer> pending = new ArrayDeque<>(List.of(objectId));
        while (!pending.isEmpty()) {
            int id = pending.pop();
            if (!impact.add(id)) {
                continue;
            }
            Object object = objects.get(id);
            for (Field field : instanceFields(object.getClass())) {
                String key = field.getDeclaringClass().getName().replace('$', '.') + "#" + field.getName();
                if (compositions.contains(key)) {
                    references(read(field, object)).forEach(part -> pending.push(ids.get(part)));
                }
            }
        }
        return List.copyOf(impact);
    }

    /**
     * Deja de conservar un objeto y sus partes, salvo que otros objetos los referencien.
     *
     * @param objectId objeto que se quiere eliminar
     * @return resultado correcto, o un error que indica quien lo referencia
     */
    @Override
    public synchronized CallResult delete(int objectId) {
        List<Integer> impact = deletionImpact(objectId);
        if (impact.isEmpty()) {
            return failure("El objeto ya no existe.");
        }
        Set<String> referrers = new LinkedHashSet<>();
        objects.forEach((ownerId, owner) -> {
            if (impact.contains(ownerId)) {
                return;
            }
            for (Field field : instanceFields(owner.getClass())) {
                for (Object referenced : references(read(field, owner))) {
                    if (impact.contains(ids.get(referenced))) {
                        referrers.add(label(ownerId, owner) + " (" + field.getName() + ")");
                    }
                }
            }
        });
        if (!referrers.isEmpty()) {
            return failure("No se puede eliminar mientras esté referenciado. Quítalo antes con los "
                    + "métodos de: " + String.join(", ", referrers));
        }
        impact.forEach(id -> ids.remove(objects.remove(id)));
        return new CallResult(true, null, null, "", null, null, true);
    }

    /** Detiene el hilo de ejecucion, cierra el cargador y borra las clases compiladas. */
    @Override
    public void close() {
        worker.shutdownNow();
        try {
            loader.close();
        } catch (IOException ignored) {
            // Los ficheros temporales que sigan abiertos los eliminara el sistema.
        }
        deleteRecursively(classes);
    }

    // Compilacion y carga

    /**
     * Busca los fuentes a compilar, sin tests ni {@code module-info.java}.
     *
     * @param sources carpeta raiz del codigo
     * @return ficheros ordenados por ruta
     * @throws IOException si no se puede leer la carpeta o no contiene fuentes
     */
    private static List<Path> javaFiles(Path sources) throws IOException {
        try (Stream<Path> walk = Files.walk(sources)) {
            List<Path> files = walk.filter(path -> path.toString().endsWith(".java"))
                    .filter(path -> !sources.relativize(path).toString().replace('\\', '/')
                            .matches("(.*/)?src/test/.*"))
                    .filter(path -> !path.getFileName().toString().equals("module-info.java"))
                    .sorted().toList();
            if (files.isEmpty()) {
                throw new IOException("No hay ficheros Java en " + sources);
            }
            return files;
        }
    }

    /**
     * Compila los fuentes en la carpeta temporal, conservando los nombres de los parametros.
     *
     * @param files ficheros a compilar
     * @param charset codificacion de los ficheros
     * @throws IOException si no hay compilador o el codigo no compila
     */
    private void compile(List<Path> files, Charset charset) throws IOException {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new IOException("Se necesita un JDK para compilar el código del alumno.");
        }
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        try (StandardJavaFileManager manager =
                     compiler.getStandardFileManager(diagnostics, Locale.getDefault(), charset)) {
            List<String> options = List.of("-d", classes.toString(), "-parameters", "-proc:none",
                    "-classpath", classes.toString());
            if (!compiler.getTask(null, manager, diagnostics, options, null,
                    manager.getJavaFileObjectsFromPaths(files)).call()) {
                StringBuilder message = new StringBuilder("El código no compila:");
                diagnostics.getDiagnostics().stream().filter(d -> d.getKind() == Diagnostic.Kind.ERROR)
                        .limit(8).forEach(d -> message.append('\n')
                                .append(d.getSource() == null ? ""
                                        : Path.of(d.getSource().toUri()).getFileName() + ":" + d.getLineNumber() + " ")
                                .append(d.getMessage(Locale.getDefault())));
                throw new IOException(message.toString());
            }
        }
    }

    /**
     * Elige la codificacion de los fuentes.
     *
     * @param files ficheros a comprobar
     * @return UTF-8, o windows-1252 si algun fichero no es UTF-8 valido
     * @throws IOException si algun fichero no se puede leer
     */
    private static Charset charsetOf(List<Path> files) throws IOException {
        for (Path file : files) {
            try {
                Files.readString(file, StandardCharsets.UTF_8);
            } catch (CharacterCodingException exception) {
                return Charset.forName("windows-1252");
            }
        }
        return StandardCharsets.UTF_8;
    }

    /**
     * Carga las clases compiladas, sin inicializarlas, y describe las utilizables.
     *
     * @throws IOException si alguna clase no se puede cargar
     */
    private void loadClasses() throws IOException {
        List<String> names;
        try (Stream<Path> walk = Files.walk(classes)) {
            names = walk.filter(path -> path.toString().endsWith(".class"))
                    .map(path -> classes.relativize(path).toString())
                    .map(path -> path.substring(0, path.length() - ".class".length())
                            .replace('\\', '.').replace('/', '.'))
                    .sorted().toList();
        }
        List<Class<?>> loaded = new ArrayList<>();
        for (String name : names) {
            try {
                loaded.add(Class.forName(name, false, loader));
            } catch (ClassNotFoundException exception) {
                throw new IOException("No se pudo cargar " + name, exception);
            }
        }
        loaded.stream()
                .filter(type -> !type.isAnonymousClass() && !type.isLocalClass() && !type.isSynthetic()
                        && !type.isEnum() && !type.isAnnotation() && !isLauncher(type)
                        && !Throwable.class.isAssignableFrom(type))
                .forEach(type -> descriptors.put(type.getName(), describe(type)));
    }

    /**
     * Indica si una clase solo sirve para arrancar el programa.
     *
     * @param type clase a examinar
     * @return {@code true} si declara {@code main} y no tiene atributos de instancia
     */
    private static boolean isLauncher(Class<?> type) {
        boolean main = Arrays.stream(type.getDeclaredMethods()).anyMatch(method -> method.getName().equals("main")
                && Modifier.isStatic(method.getModifiers()));
        return main && Arrays.stream(type.getDeclaredFields())
                .allMatch(field -> Modifier.isStatic(field.getModifiers()));
    }

    /**
     * Describe una clase: constructores y metodos no privados (incluidos los heredados del
     * proyecto), atributos de instancia y supertipos.
     *
     * @param type clase cargada
     * @return descripcion sin referencias a clases Java
     */
    private TypeDescriptor describe(Class<?> type) {
        boolean instantiable = !type.isInterface() && !Modifier.isAbstract(type.getModifiers())
                && (type.getEnclosingClass() == null || Modifier.isStatic(type.getModifiers()));
        List<Operation> constructors = new ArrayList<>();
        if (instantiable) {
            Arrays.stream(type.getDeclaredConstructors())
                    .filter(c -> !c.isSynthetic() && !Modifier.isPrivate(c.getModifiers()))
                    .sorted(Comparator.comparingInt((Constructor<?> c) -> c.getParameterCount())
                            .thenComparing(LocalCrudRuntime::id))
                    .forEach(c -> constructors.add(operation(type, c, type.getSimpleName())));
        }
        Map<String, Method> methods = new LinkedHashMap<>();
        for (Class<?> current = type; isProject(current); current = current.getSuperclass()) {
            Arrays.stream(current.getDeclaredMethods())
                    .filter(m -> !m.isSynthetic() && !m.isBridge() && !Modifier.isStatic(m.getModifiers())
                            && !Modifier.isPrivate(m.getModifiers()) && !Modifier.isAbstract(m.getModifiers()))
                    .sorted(Comparator.comparing(LocalCrudRuntime::id))
                    .forEach(m -> methods.putIfAbsent(id(m), m));
        }
        List<Operation> operations = methods.values().stream()
                .map(m -> operation(type, m, m.getName())).toList();
        List<FieldDescriptor> fields = instanceFields(type).stream()
                .map(f -> new FieldDescriptor(f.getName(), valueType(f.getGenericType()))).toList();
        Set<String> assignable = new LinkedHashSet<>();
        supertypes(type, assignable);
        return new TypeDescriptor(type.getName(), type.getSimpleName(), instantiable, List.copyOf(assignable),
                List.copyOf(constructors), operations, fields);
    }

    /**
     * Acumula los nombres de una clase, sus superclases e interfaces.
     *
     * @param type clase de partida; puede ser {@code null}
     * @param names conjunto donde se anaden los nombres
     */
    private static void supertypes(Class<?> type, Set<String> names) {
        if (type == null) {
            return;
        }
        names.add(type.getName());
        supertypes(type.getSuperclass(), names);
        for (Class<?> parent : type.getInterfaces()) {
            supertypes(parent, names);
        }
    }

    /**
     * Genera el identificador de un constructor o metodo a partir de su firma.
     *
     * @param executable constructor o metodo
     * @return nombre ({@code <init>} para constructores) y tipos de los parametros
     */
    private static String id(Executable executable) {
        return (executable instanceof Constructor<?> ? "<init>" : executable.getName()) + "("
                + String.join(",", Arrays.stream(executable.getParameterTypes()).map(Class::getName).toList()) + ")";
    }

    /**
     * Registra un constructor o metodo como invocable y lo describe.
     *
     * @param owner clase desde la que se invocara
     * @param executable constructor o metodo
     * @param name nombre que se muestra en la firma
     * @return descripcion de la operacion
     */
    private Operation operation(Class<?> owner, Executable executable, String name) {
        executable.trySetAccessible();
        executables.put(owner.getName() + "::" + id(executable), executable);
        List<Parameter> parameters = Arrays.stream(executable.getParameters())
                .map(p -> new Parameter(p.getName(), valueType(p.getParameterizedType()))).toList();
        ValueType returns = executable instanceof Method method && method.getReturnType() != void.class
                ? valueType(method.getGenericReturnType()) : null;
        String signature = name + "(" + String.join(", ", parameters.stream()
                .map(p -> p.type().display() + " " + p.name()).toList()) + ")"
                + (returns == null ? "" : " : " + returns.display());
        return new Operation(id(executable), name, signature, parameters, returns);
    }

    /**
     * Traduce un tipo Java a la categoria que entiende la interfaz.
     *
     * @param generic tipo, con sus argumentos genericos si los tiene
     * @return categoria, nombre, opciones de un enumerado y tipo de los elementos de una coleccion
     */
    private ValueType valueType(Type generic) {
        Class<?> raw = rawClass(generic);
        ValueKind kind;
        List<String> options = List.of();
        ValueType element = null;
        String display = raw.getSimpleName();
        if (raw == int.class || raw == Integer.class || raw == long.class || raw == Long.class
                || raw == short.class || raw == Short.class || raw == byte.class || raw == Byte.class
                || raw == BigInteger.class) {
            kind = ValueKind.INTEGER;
        } else if (raw == double.class || raw == Double.class || raw == float.class || raw == Float.class
                || raw == BigDecimal.class) {
            kind = ValueKind.DECIMAL;
        } else if (raw == boolean.class || raw == Boolean.class) {
            kind = ValueKind.BOOLEAN;
        } else if (raw == char.class || raw == Character.class) {
            kind = ValueKind.CHARACTER;
        } else if (raw == String.class) {
            kind = ValueKind.TEXT;
        } else if (raw == LocalDate.class || raw == java.util.Date.class) {
            kind = ValueKind.DATE;
        } else if (raw.isEnum()) {
            kind = ValueKind.ENUM;
            options = Arrays.stream(raw.getEnumConstants()).map(c -> ((Enum<?>) c).name()).toList();
        } else if (Collection.class.isAssignableFrom(raw) && !isProject(raw)) {
            kind = ValueKind.COLLECTION;
            element = generic instanceof ParameterizedType type
                    ? valueType(type.getActualTypeArguments()[0]) : valueType(Object.class);
            display = raw.getSimpleName() + "<" + element.display() + ">";
        } else if (isProject(raw)) {
            kind = ValueKind.OBJECT;
        } else {
            kind = ValueKind.UNSUPPORTED;
        }
        return new ValueType(kind, raw.getName(), display, raw.isPrimitive(), options, element);
    }

    /**
     * Obtiene la clase de un tipo generico.
     *
     * @param type tipo a reducir
     * @return su clase, o {@code Object} si no se puede determinar
     */
    private static Class<?> rawClass(Type type) {
        if (type instanceof Class<?> raw) {
            return raw;
        }
        if (type instanceof ParameterizedType parameterized) {
            return rawClass(parameterized.getRawType());
        }
        if (type instanceof WildcardType wildcard) {
            return rawClass(wildcard.getUpperBounds()[0]);
        }
        return Object.class;
    }

    /**
     * Indica si una clase pertenece al codigo del alumno.
     *
     * @param type clase a comprobar; puede ser {@code null}
     * @return {@code true} si la ha cargado este ejecutor
     */
    private boolean isProject(Class<?> type) {
        return type != null && type.getClassLoader() == loader;
    }

    // Invocacion

    /** Llamada reflexiva a un constructor o metodo. */
    private interface Invocation {
        /**
         * Ejecuta la llamada.
         *
         * @param values argumentos ya convertidos
         * @return objeto creado o valor devuelto
         * @throws ReflectiveOperationException si la llamada falla
         */
        Object run(Object[] values) throws ReflectiveOperationException;
    }

    /**
     * Ejecuta una llamada: convierte los argumentos, captura consola y errores, registra los
     * objetos devueltos y comprueba si cambio el estado.
     *
     * @param executable constructor o metodo
     * @param arguments argumentos recibidos de la interfaz
     * @param invocation llamada reflexiva
     * @param construction indica si se esta creando un objeto
     * @return resultado de la llamada
     */
    private CallResult call(Executable executable, List<Argument> arguments, Invocation invocation,
                            boolean construction) {
        if (blocked) {
            return failure("La ejecución anterior no terminó. Reinicia la simulación.");
        }
        Object[] values;
        try {
            values = convert(executable, arguments);
        } catch (IllegalArgumentException exception) {
            return failure(exception.getMessage());
        }
        List<ObjectState> before = snapshot();
        ByteArrayOutputStream console = new ByteArrayOutputStream();
        Object result = null;
        String error = null;
        try {
            result = execute(() -> invocation.run(values), console);
        } catch (TimeoutException exception) {
            blocked = true;
            error = "El método no ha terminado en " + TIMEOUT_SECONDS + " segundos. Reinicia la simulación.";
        } catch (ExecutionException exception) {
            Throwable cause = exception.getCause() instanceof InvocationTargetException target
                    ? target.getCause() : exception.getCause();
            error = cause.getClass().getSimpleName() + (cause.getMessage() == null ? "" : ": " + cause.getMessage());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            error = "Ejecución interrumpida.";
        }
        String output = console.toString(Charset.defaultCharset());
        if (blocked) {
            return new CallResult(false, null, null, output, error, null, false);
        }
        Integer reference = null;
        String returned = null;
        if (error == null && result != null) {
            if (isProject(result.getClass()) && !(result instanceof Enum<?>)) {
                reference = register(result);
                returned = label(reference, result);
            } else {
                references(result).forEach(this::register);
                returned = describeValue(result);
            }
        } else if (error == null && executable instanceof Method method && method.getReturnType() != void.class) {
            returned = "null";
        }
        boolean changed = !before.equals(snapshot());
        return new CallResult(error == null, returned, reference, output, error,
                construction ? reference : null, changed);
    }

    /**
     * Ejecuta una tarea en el hilo del alumno con tiempo limite, redirigiendo su consola y dejando
     * vacia la entrada estandar.
     *
     * @param task llamada al codigo del alumno
     * @param console destino de lo que escriba
     * @return valor devuelto por la tarea
     * @throws InterruptedException si se interrumpe la espera
     * @throws ExecutionException si la tarea lanza una excepcion
     * @throws TimeoutException si supera el tiempo maximo
     */
    private Object execute(Callable<Object> task, ByteArrayOutputStream console)
            throws InterruptedException, ExecutionException, TimeoutException {
        PrintStream out = System.out;
        PrintStream err = System.err;
        InputStream in = System.in;
        Thread[] runner = new Thread[1];
        System.setOut(new PrintStream(new Router(runner, console, out), true, Charset.defaultCharset()));
        System.setErr(new PrintStream(new Router(runner, console, err), true, Charset.defaultCharset()));
        System.setIn(new ByteArrayInputStream(new byte[0]));
        try {
            return worker.submit(() -> {
                runner[0] = Thread.currentThread();
                return task.call();
            }).get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } finally {
            System.setOut(out);
            System.setErr(err);
            System.setIn(in);
        }
    }

    /** Desvia a la consola simulada solo lo que escribe el hilo que ejecuta el codigo del alumno. */
    private static final class Router extends OutputStream {
        /** Hilo del alumno; se rellena cuando empieza la tarea. */
        private final Thread[] runner;
        /** Destino de la salida del hilo del alumno. */
        private final OutputStream captured;
        /** Salida real, para el resto de hilos. */
        private final OutputStream original;

        /**
         * Crea el desvio de un flujo de salida.
         *
         * @param runner contenedor del hilo cuya salida se captura
         * @param captured destino de ese hilo
         * @param original destino de los demas
         */
        private Router(Thread[] runner, OutputStream captured, OutputStream original) {
            this.runner = runner;
            this.captured = captured;
            this.original = original;
        }

        /**
         * Elige el destino segun el hilo que escribe.
         *
         * @return flujo capturado o el original
         */
        private OutputStream target() {
            return Thread.currentThread() == runner[0] ? captured : original;
        }

        /**
         * Escribe un byte en el destino del hilo actual.
         *
         * @param value byte a escribir
         * @throws IOException si falla el destino
         */
        @Override
        public void write(int value) throws IOException {
            target().write(value);
        }

        /**
         * Escribe un bloque de bytes en el destino del hilo actual.
         *
         * @param bytes datos
         * @param offset posicion inicial
         * @param length numero de bytes
         * @throws IOException si falla el destino
         */
        @Override
        public void write(byte[] bytes, int offset, int length) throws IOException {
            target().write(bytes, offset, length);
        }
    }

    /**
     * Convierte todos los argumentos a los tipos de los parametros.
     *
     * @param executable constructor o metodo de destino
     * @param arguments argumentos recibidos
     * @return valores listos para la llamada
     * @throws IllegalArgumentException si no coincide el numero o algun valor no es valido
     */
    private Object[] convert(Executable executable, List<Argument> arguments) {
        java.lang.reflect.Parameter[] parameters = executable.getParameters();
        if (parameters.length != arguments.size()) {
            throw new IllegalArgumentException("Número de argumentos incorrecto.");
        }
        Object[] values = new Object[parameters.length];
        for (int i = 0; i < parameters.length; i++) {
            try {
                values[i] = convert(parameters[i].getParameterizedType(), arguments.get(i));
            } catch (RuntimeException exception) {
                throw new IllegalArgumentException("Valor no válido para «" + parameters[i].getName() + "».");
            }
        }
        return values;
    }

    /**
     * Convierte un argumento: texto a valor simple o referencias a objetos registrados.
     *
     * @param generic tipo del parametro
     * @param argument argumento recibido
     * @return valor convertido, o {@code null} si esta vacio y el tipo lo admite
     * @throws RuntimeException si el valor no es compatible con el tipo
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private Object convert(Type generic, Argument argument) {
        Class<?> type = rawClass(generic);
        ValueKind kind = valueType(generic).kind();
        String text = argument.text();
        if (kind == ValueKind.COLLECTION) {
            Collection<Object> items = Set.class.isAssignableFrom(type) ? new LinkedHashSet<>() : new ArrayList<>();
            argument.references().forEach(id -> items.add(Objects.requireNonNull(objects.get(id))));
            if (!type.isInstance(items)) {
                throw new IllegalArgumentException();
            }
            return items;
        }
        if (!argument.references().isEmpty()) {
            Object object = Objects.requireNonNull(objects.get(argument.references().get(0)));
            if (!type.isInstance(object)) {
                throw new IllegalArgumentException();
            }
            return object;
        }
        if (text == null || (text.isBlank() && kind != ValueKind.TEXT)) {
            if (type.isPrimitive()) {
                throw new IllegalArgumentException();
            }
            return null;
        }
        return switch (kind) {
            case TEXT -> text;
            case INTEGER -> integer(type, text.trim());
            case DECIMAL -> decimal(type, text.trim().replace(',', '.'));
            case BOOLEAN -> Boolean.valueOf(text.trim());
            case CHARACTER -> text.charAt(0);
            case ENUM -> Enum.valueOf((Class) type, text);
            case DATE -> date(type, LocalDate.parse(text.trim()));
            default -> throw new IllegalArgumentException();
        };
    }

    /**
     * Convierte un texto al tipo entero indicado.
     *
     * @param type tipo entero, primitivo o envoltorio
     * @param text numero en texto
     * @return valor numerico
     * @throws NumberFormatException si el texto no es valido o esta fuera de rango
     */
    private static Object integer(Class<?> type, String text) {
        if (type == long.class || type == Long.class) {
            return Long.valueOf(text);
        }
        if (type == short.class || type == Short.class) {
            return Short.valueOf(text);
        }
        if (type == byte.class || type == Byte.class) {
            return Byte.valueOf(text);
        }
        if (type == BigInteger.class) {
            return new BigInteger(text);
        }
        return Integer.valueOf(text);
    }

    /**
     * Convierte un texto al tipo decimal indicado.
     *
     * @param type tipo decimal
     * @param text numero con punto decimal
     * @return valor numerico
     * @throws NumberFormatException si el texto no es valido
     */
    private static Object decimal(Class<?> type, String text) {
        if (type == float.class || type == Float.class) {
            return Float.valueOf(text);
        }
        if (type == BigDecimal.class) {
            return new BigDecimal(text);
        }
        return Double.valueOf(text);
    }

    /**
     * Adapta una fecha al tipo del parametro.
     *
     * @param type {@code LocalDate} o {@code java.util.Date}
     * @param date fecha introducida
     * @return la fecha en el tipo pedido
     */
    private static Object date(Class<?> type, LocalDate date) {
        if (type == LocalDate.class) {
            return date;
        }
        return java.util.Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    // Registro y lectura de objetos

    /**
     * Asigna un identificador a un objeto si aun no lo tiene.
     *
     * @param object objeto del alumno
     * @return identificador del objeto
     */
    private int register(Object object) {
        return ids.computeIfAbsent(object, key -> {
            int id = nextId++;
            objects.put(id, key);
            return id;
        });
    }

    /** Registra los objetos que el codigo ha creado internamente y son alcanzables por sus atributos. */
    private void discover() {
        Deque<Object> pending = new ArrayDeque<>(objects.values());
        Set<Object> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        while (!pending.isEmpty()) {
            Object object = pending.poll();
            if (!visited.add(object)) {
                continue;
            }
            register(object);
            for (Field field : instanceFields(object.getClass())) {
                pending.addAll(references(read(field, object)));
            }
        }
    }

    /**
     * Extrae los objetos del alumno contenidos en un valor.
     *
     * @param value objeto, coleccion, mapa o array; puede ser {@code null}
     * @return objetos del proyecto, sin enumerados
     */
    private List<Object> references(Object value) {
        return items(value).stream()
                .filter(item -> item != null && isProject(item.getClass()) && !(item instanceof Enum<?>))
                .toList();
    }

    /**
     * Indica si un valor es un array, coleccion o mapa que se puede recorrer con seguridad.
     *
     * @param value valor a comprobar
     * @return {@code false} para colecciones o mapas definidos por el alumno
     */
    private boolean isContainer(Object value) {
        return value != null && (value.getClass().isArray()
                || (value instanceof Collection<?> || value instanceof Map<?, ?>) && !isProject(value.getClass()));
    }

    /**
     * Devuelve los elementos de un valor; de un mapa, solo sus valores.
     *
     * @param value contenedor o valor suelto
     * @return sus elementos, el propio valor si no es un contenedor o nada si es {@code null}
     */
    private List<Object> items(Object value) {
        List<Object> items = new ArrayList<>();
        if (!isContainer(value)) {
            if (value != null) {
                items.add(value);
            }
        } else if (value instanceof Collection<?> collection) {
            items.addAll(collection);
        } else if (value instanceof Map<?, ?> map) {
            items.addAll(map.values());
        } else {
            for (int i = 0; i < Array.getLength(value); i++) {
                items.add(Array.get(value, i));
            }
        }
        return items;
    }

    /**
     * Reune los atributos de instancia de una clase y de sus superclases del proyecto.
     *
     * @param type clase a examinar
     * @return atributos, primero los heredados
     */
    private List<Field> instanceFields(Class<?> type) {
        List<Field> fields = new ArrayList<>();
        for (Class<?> current = type; isProject(current); current = current.getSuperclass()) {
            fields.addAll(0, Arrays.stream(current.getDeclaredFields())
                    .filter(f -> !Modifier.isStatic(f.getModifiers()) && !f.isSynthetic()).toList());
        }
        return fields;
    }

    /**
     * Lee un atributo, aunque sea privado.
     *
     * @param field atributo
     * @param object objeto que lo contiene
     * @return valor actual
     * @throws IllegalStateException si no se permite el acceso
     */
    private static Object read(Field field, Object object) {
        try {
            field.setAccessible(true);
            return field.get(object);
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException(exception);
        }
    }

    /**
     * Construye la foto del estado de un objeto.
     *
     * @param id identificador del objeto
     * @param object objeto a leer
     * @return etiqueta y valores de sus atributos
     */
    private ObjectState state(int id, Object object) {
        List<FieldState> fields = new ArrayList<>();
        TypeDescriptor descriptor = descriptors.get(object.getClass().getName());
        for (Field field : instanceFields(object.getClass())) {
            Object value = read(field, object);
            ValueType type = valueType(field.getGenericType());
            boolean many = isContainer(value);
            Integer reference = !many && value != null ? ids.get(value) : null;
            List<Element> elements = many ? items(value).stream()
                    .map(item -> new Element(describeValue(item), item == null ? null : ids.get(item))).toList()
                    : List.of();
            fields.add(new FieldState(field.getName(), type,
                    many ? elements.size() + " elementos" : describeValue(value), reference, elements,
                    setterId(descriptor, field.getName(), type)));
        }
        return new ObjectState(id, object.getClass().getName(), label(id, object), fields);
    }

    /**
     * Busca el setter de un atributo que no sea una coleccion.
     *
     * @param descriptor clase del objeto; puede ser {@code null}
     * @param field nombre del atributo
     * @param type tipo del atributo
     * @return identificador de {@code setAtributo} con ese tipo, o {@code null} si no hay
     */
    private static String setterId(TypeDescriptor descriptor, String field, ValueType type) {
        if (descriptor == null || type.kind() == ValueKind.COLLECTION) {
            return null;
        }
        String setter = "set" + Character.toUpperCase(field.charAt(0)) + field.substring(1);
        return descriptor.methods().stream()
                .filter(m -> m.name().equals(setter) && m.parameters().size() == 1
                        && m.parameters().get(0).type().typeName().equals(type.typeName()))
                .map(Operation::id).findFirst().orElse(null);
    }

    /**
     * Convierte un valor en texto para mostrarlo.
     *
     * @param value valor a representar
     * @return etiqueta si es un objeto registrado; en otro caso, su representacion simple
     */
    private String describeValue(Object value) {
        if (value == null) {
            return "null";
        }
        Integer id = ids.get(value);
        if (id != null) {
            return label(id, value);
        }
        if (value instanceof java.util.Date date) {
            return java.time.Instant.ofEpochMilli(date.getTime()).atZone(ZoneId.systemDefault())
                    .toLocalDate().toString();
        }
        if (value instanceof Enum<?> constant) {
            return constant.name();
        }
        if (isContainer(value)) {
            return String.join(", ", items(value).stream().map(this::describeValue).toList());
        }
        // No se llama a toString() del alumno fuera de una ejecucion controlada.
        return isProject(value.getClass()) ? value.getClass().getSimpleName() : String.valueOf(value);
    }

    /**
     * Nombre legible del objeto a partir de su atributo mas identificativo.
     *
     * @param id identificador del objeto
     * @param object objeto a nombrar
     * @return clase e identificador, seguidos del valor de ese atributo si lo hay
     */
    private String label(int id, Object object) {
        List<Field> fields = instanceFields(object.getClass());
        Field identifying = null;
        for (String name : List.of("nombre", "titulo", "name", "title", "email", "codigo", "id")) {
            identifying = fields.stream().filter(f -> f.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
            if (identifying != null) {
                break;
            }
        }
        if (identifying == null) {
            identifying = fields.stream().filter(f -> f.getType() == String.class).findFirst().orElse(null);
        }
        String text = object.getClass().getSimpleName() + " #" + id;
        Object value = identifying == null ? null : read(identifying, object);
        return value == null || isProject(value.getClass()) ? text : text + " · " + value;
    }

    /**
     * Crea un resultado fallido sin consola ni cambios.
     *
     * @param message motivo del error
     * @return resultado de error
     */
    private static CallResult failure(String message) {
        return new CallResult(false, null, null, "", message, null, false);
    }

    /**
     * Borra una carpeta temporal; ignora lo que no se pueda eliminar.
     *
     * @param directory carpeta a borrar
     */
    private static void deleteRecursively(Path directory) {
        try (Stream<Path> walk = Files.walk(directory)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
        } catch (IOException ignored) {
            // Carpeta temporal: no afecta a la simulacion.
        }
    }
}
