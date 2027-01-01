package com.crud2gui.javamodelextractor;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.crud2gui.model.*;


/**
 * Pruebas del analizador sobre tres proyectos de ejemplo en {@code src/test/resources/fixtures}:
 * {@code tienda} (abstractas, enums, interfaces, genericos, clases internas y records),
 * {@code redsocial} (la practica de la asignatura, en paquete por defecto) y {@code roto}
 * (un fichero con errores de sintaxis).
 */
class ProjectParserTest {

    private static final Path FIXTURES = Path.of("src/test/resources/fixtures");
    private static ProjectModel tienda;
    private static ProjectModel redSocial;

    /** Analiza los proyectos de ejemplo una sola vez para todas las pruebas. */
    @BeforeAll
    static void parseFixtures() throws Exception {
        tienda = new ProjectParser().parse(FIXTURES.resolve("tienda"));
        redSocial = new ProjectParser().parse(FIXTURES.resolve("redsocial"));
    }

    /** Busca un tipo por id; falla la prueba si no existe. */
    private static TypeInfo type(ProjectModel m, String id) {
        return m.types().stream().filter(t -> t.id().equals(id)).findFirst()
                .orElseThrow(() -> new AssertionError("No existe el tipo " + id));
    }

    /** Busca un atributo por nombre; falla la prueba si no existe. */
    private static FieldInfo field(TypeInfo t, String name) {
        return t.fields().stream().filter(f -> f.name().equals(name)).findFirst()
                .orElseThrow(() -> new AssertionError("No existe el campo " + name));
    }

    /** Busca un metodo por nombre; falla la prueba si no existe. */
    private static MethodInfo method(TypeInfo t, String name) {
        return t.methods().stream().filter(m -> m.name().equals(name)).findFirst()
                .orElseThrow(() -> new AssertionError("No existe el metodo " + name));
    }

    /** Se encuentran los 9 tipos (incluidos los internos) y se ignora la carpeta target. */
    @Test
    void encuentraTodosLosTiposEIgnoraTarget() {
        List<String> ids = tienda.types().stream().map(TypeInfo::id).collect(Collectors.toList());
        assertEquals(9, ids.size(), ids.toString());
        assertTrue(ids.contains("com.tienda.Tienda.Linea"));
        assertTrue(ids.contains("com.tienda.Tienda.Resumen"));
        assertFalse(ids.contains("com.tienda.Ignorado"));
    }

    /** El modelo producido al analizar codigo Java se puede serializar conforme al esquema comun. */
    @Test
    void modeloExtraidoCumpleElEsquemaJson() {
        assertDoesNotThrow(() -> ModelIO.toJson(tienda));
    }

    /** Clase abstracta: modificadores, javadoc de tipo y de constructor, y metodo abstracto. */
    @Test
    void claseAbstractaConJavadoc() {
        TypeInfo p = type(tienda, "com.tienda.Producto");
        assertEquals(TypeKind.CLASS, p.kind());
        assertTrue(p.modifiers().contains(Modifier.ABSTRACT));
        assertEquals("Producto generico de la tienda.", p.javadoc().description());
        assertTrue(p.javadoc().tags().containsKey("author"));
        assertEquals("src/main/java/com/tienda/Producto.java", p.location().file());

        assertEquals(2, p.constructors().get(0).parameters().size());
        assertEquals(2, p.constructors().get(0).javadoc().tags().get("param").size());

        MethodInfo m = method(p, "printCaracteristicas");
        assertEquals(Visibility.PROTECTED, m.visibility());
        assertTrue(m.modifiers().contains(Modifier.ABSTRACT));
        assertFalse(m.hasBody());
    }

    /** Un atributo cuyo tipo esta en el proyecto se resuelve a su nombre completo. */
    @Test
    void tipoDelProyectoResueltoEnCampo() {
        FieldInfo estado = field(type(tienda, "com.tienda.Producto"), "estado");
        assertTrue(estado.type().projectType());
        assertEquals("com.tienda.T_Estado", estado.type().qualifiedName());
    }

    /** Un enum conserva sus constantes. */
    @Test
    void enumConstantes() {
        TypeInfo e = type(tienda, "com.tienda.T_Estado");
        assertEquals(TypeKind.ENUM, e.kind());
        assertEquals(3, e.enumConstants().size());
    }

    /** Herencia, realizacion de interfaz y reglas implicitas de los miembros de una interfaz. */
    @Test
    void herenciaEInterfaz() {
        TypeInfo r = type(tienda, "com.tienda.ProductoRopa");
        assertEquals("com.tienda.Producto", r.superclass().qualifiedName());
        assertEquals("com.tienda.Imprimible", r.interfaces().get(0).qualifiedName());

        TypeInfo i = type(tienda, "com.tienda.Imprimible");
        assertEquals(TypeKind.INTERFACE, i.kind());
        MethodInfo imprimir = method(i, "imprimir");
        assertEquals(Visibility.PUBLIC, imprimir.visibility());
        assertTrue(imprimir.modifiers().contains(Modifier.ABSTRACT));
    }

    /** Genericos, mapas y arrays se representan con sus argumentos y dimensiones. */
    @Test
    void genericosYArrays() {
        TypeInfo u = type(tienda, "com.tienda.Usuario");
        FieldInfo productos = field(u, "productos");
        assertEquals("List<Producto>", productos.type().display());
        assertTrue(productos.type().arguments().get(0).projectType());
        assertFalse(productos.type().projectType());
        assertTrue(productos.initializedInline());

        assertEquals("Map<String, Producto>", field(u, "indice").type().display());
        FieldInfo destacados = field(u, "destacados");
        assertEquals("Producto[]", destacados.type().display());
        assertEquals(1, destacados.type().arrayDimensions());
    }

    /** Las clases internas conservan su contenedor y los records exponen sus componentes. */
    @Test
    void tiposInternosYRecords() {
        TypeInfo linea = type(tienda, "com.tienda.Tienda.Linea");
        assertEquals("com.tienda.Tienda", linea.enclosingType());
        assertTrue(linea.modifiers().contains(Modifier.STATIC));

        TypeInfo resumen = type(tienda, "com.tienda.Tienda.Resumen");
        assertEquals(TypeKind.RECORD, resumen.kind());
        assertEquals(2, resumen.fields().size());
    }

    /** Se distingue el lanzador (con main) del resto de clases. */
    @Test
    void detectaMain() {
        assertTrue(type(tienda, "com.tienda.Lanzador").hasMainMethod());
        assertFalse(type(tienda, "com.tienda.Tienda").hasMainMethod());
    }

    /** Un fichero con errores de sintaxis genera un aviso y no impide analizar los demas. */
    @Test
    void ficherosConErroresGeneranAvisoSinAbortar() throws Exception {
        ProjectModel m = new ProjectParser().parse(FIXTURES.resolve("roto"));
        assertFalse(m.source().warnings().isEmpty());
        assertNotNull(type(m, "Bueno"));
    }

    /** La practica de la asignatura, en paquete por defecto, se analiza correctamente. */
    @Test
    void paquetePorDefectoYPracticaRedSocial() {
        TypeInfo profesional = type(redSocial, "PerfilProfesional");
        assertEquals("Perfil", profesional.superclass().qualifiedName());

        TypeInfo perfil = type(redSocial, "Perfil");
        FieldInfo posts = field(perfil, "posts");
        assertEquals("ArrayList<Post>", posts.type().display());
        assertTrue(posts.type().arguments().get(0).projectType());
        assertEquals("Biografia", field(perfil, "biografia").type().qualifiedName());

        TypeInfo bio = type(redSocial, "Biografia");
        assertFalse(field(bio, "fechaDeNacimiento").type().projectType()); // java.util.Date

        assertNotNull(method(type(redSocial, "MiRed"), "anadirPerfil").javadoc());
        assertTrue(type(redSocial, "EjemploEtapa3").hasMainMethod());
    }

    /** El parser clasifica relaciones UML usando herencia, atributos y evidencia del codigo. */
    @Test
    void calculaRelacionesUmlConEvidencias() throws Exception {
        ProjectModel demo = new ProjectParser().parse(FIXTURES.resolve("demo"));

        Relation inheritance = relation(demo, "com.demo.ClaseHijo1", "com.demo.ClasePadre1", null);
        assertEquals(RelationKind.INHERITANCE, inheritance.kind());

        Relation realization = relation(tienda, "com.tienda.ProductoRopa", "com.tienda.Imprimible", null);
        assertEquals(RelationKind.REALIZATION, realization.kind());

        Relation memberAssociation = relation(demo, "com.demo.ClaseGestora", "com.demo.ClasePadre1", "objetoMiembro");
        assertEquals(RelationKind.ASSOCIATION, memberAssociation.kind());
        assertTrue(memberAssociation.evidence().assignedFromParameter());
        assertEquals(Confidence.LOW, memberAssociation.confidence());

        // Se crea con new, pero otro constructor tambien lo recibe: ante la duda, asociacion.
        Relation createdAndReceived = relation(demo, "com.demo.ClaseRelacion2", "com.demo.ClaseHijo1",
                "objetoCompuesto");
        assertEquals(RelationKind.ASSOCIATION, createdAndReceived.kind());
        assertTrue(createdAndReceived.evidence().createdWithNew());
        assertTrue(createdAndReceived.evidence().assignedFromParameter());
        assertEquals(Confidence.LOW, createdAndReceived.confidence());

        Relation collection = relation(demo, "com.demo.ClaseGestora", "com.demo.ClaseRelacionN", "relaciones");
        assertEquals(RelationKind.ASSOCIATION, collection.kind());
        assertEquals("0..*", collection.multiplicity());
        assertEquals(Confidence.LOW, collection.confidence());

        assertTrue(demo.relations().stream().noneMatch(r -> r.from().equals("com.demo.ClaseRelacion4")
                && r.to().equals("com.demo.ClaseHijo1")));
        assertEquals("com.demo.ClaseHijo1", method(type(demo, "com.demo.ClaseRelacion4"),
                "obtenerSumaAtributos").parameters().get(0).type().qualifiedName());

        Relation post = relation(redSocial, "Perfil", "Post", "posts");
        assertEquals(RelationKind.COMPOSITION, post.kind());
        assertTrue(post.evidence().createdWithNew());

        Relation association = relation(tienda, "com.tienda.Usuario", "com.tienda.Producto", "destacados");
        assertEquals(RelationKind.ASSOCIATION, association.kind());
        assertEquals("0..*", association.multiplicity());
    }

    @Test
    void conservaFirmasSinCrearRelacionesPorUsos(@TempDir Path directory) throws Exception {
        Files.writeString(directory.resolve("Usuario.java"), """
                package demo;
                class Usuario {
                    Usuario(Parametro parametro) {}
                    Retorno operar(Parametro parametro) {
                        Local local = new Local();
                        return null;
                    }
                }
                class Parametro {}
                class Retorno {}
                class Local {}
                """);
        ProjectModel model = new ProjectParser().parse(directory);
        TypeInfo usuario = type(model, "demo.Usuario");
        assertEquals("demo.Parametro", usuario.constructors().get(0).parameters().get(0).type().qualifiedName());
        MethodInfo operar = method(usuario, "operar");
        assertEquals("demo.Parametro", operar.parameters().get(0).type().qualifiedName());
        assertEquals("demo.Retorno", operar.returnType().qualifiedName());
        assertTrue(model.relations().isEmpty());
        assertDoesNotThrow(() -> ModelIO.toJson(model));
    }

    @Test
    void composicionSoloSiElPropietarioCreaYNuncaRecibeElObjeto(@TempDir Path directory) throws Exception {
        Files.writeString(directory.resolve("Duenio.java"), """
                package demo;
                import java.util.ArrayList;
                import java.util.List;
                import java.util.Objects;
                class Duenio {
                    private List<Propio> propios = new ArrayList<>();
                    private List<Mixto> mixtos = new ArrayList<>();
                    private List<Copiado> copiados = new ArrayList<>();
                    private Exigido exigido = new Exigido();
                    void crear() { propios.add(new Propio()); mixtos.add(new Mixto()); }
                    void consultar(Propio p) { propios.contains(p); propios.remove(p); }
                    void anadir(Mixto m) { mixtos.add(m); }
                    void copiar(List<Copiado> otros) {
                        copiados.add(new Copiado());
                        copiados = new ArrayList<>(otros);
                    }
                    void cambiar(Exigido e) { this.exigido = Objects.requireNonNull(e); }
                }
                class Propio {}
                class Mixto {}
                class Copiado {}
                class Exigido {}
                """);

        ProjectModel model = new ProjectParser().parse(directory);

        assertEquals(RelationKind.COMPOSITION,
                relation(model, "demo.Duenio", "demo.Propio", "propios").kind());
        for (String[] target : new String[][] {{"demo.Mixto", "mixtos"}, {"demo.Copiado", "copiados"},
                {"demo.Exigido", "exigido"}}) {
            Relation relation = relation(model, "demo.Duenio", target[0], target[1]);
            assertEquals(RelationKind.ASSOCIATION, relation.kind(), target[1]);
            assertTrue(relation.evidence().createdWithNew(), target[1]);
        }
    }

    @Test
    void argumentoGenericoDeUnNewNoImplicaComposicion(@TempDir Path directory) throws Exception {
        Files.writeString(directory.resolve("Biblioteca.java"), """
                package demo;
                import java.util.ArrayList;
                import java.util.List;
                class Biblioteca {
                    private List<Libro> libros = new ArrayList<Libro>();
                    private List<Socio> socios = new ArrayList<Socio>();
                    void alta() { socios.add(new Socio()); }
                }
                class Libro {}
                class Socio {}
                """);

        ProjectModel model = new ProjectParser().parse(directory);

        assertEquals(RelationKind.ASSOCIATION,
                relation(model, "demo.Biblioteca", "demo.Libro", "libros").kind());
        assertEquals(RelationKind.COMPOSITION,
                relation(model, "demo.Biblioteca", "demo.Socio", "socios").kind());
    }

    @Test
    void extraeMutacionesDirectasDeAtributosDeColeccion(@TempDir Path directory) throws Exception {
        Files.writeString(directory.resolve("Manager.java"), """
                package demo;
                import java.util.ArrayList;
                import java.util.List;
                class Manager {
                    private List<Usuario> usuarios = new ArrayList<>();
                    public void addUser(Usuario usuario) {
                        if (usuario != null) usuarios.add(usuario);
                    }
                    public void addConThis(Usuario usuario) { this.usuarios.add(usuario); }
                    public void addEnLambda(Usuario usuario) {
                        Runnable accion = () -> usuarios.add(usuario);
                    }
                    public void addLocal(Usuario usuario) {
                        List<Usuario> usuarios = new ArrayList<>();
                        usuarios.add(usuario);
                    }
                    public void addViaGetter(Usuario usuario) { getUsuarios().add(usuario); }
                    public List<Usuario> getUsuarios() { return usuarios; }
                }
                class Usuario {}
                """);

        ProjectModel model = new ProjectParser().parse(directory);
        TypeInfo manager = type(model, "demo.Manager");

        assertEquals(List.of(new CollectionOperationCall("usuarios", "add", 1)),
                method(manager, "addUser").collectionOperations());
        assertEquals(List.of(new CollectionOperationCall("usuarios", "add", 1)),
                method(manager, "addConThis").collectionOperations());
        assertTrue(method(manager, "addEnLambda").collectionOperations().isEmpty());
        assertTrue(method(manager, "addLocal").collectionOperations().isEmpty());
        assertTrue(method(manager, "addViaGetter").collectionOperations().isEmpty());
        assertDoesNotThrow(() -> ModelIO.toJson(model));
    }

    @Test
    void enumRecibidoEnConstructorNoImplicaMultiplicidadObligatoria() throws Exception {
        ProjectModel practice = parse("practica-2023");

        Relation state = relation(practice, "Producto", "T_Estado", "estado");

        assertEquals(RelationKind.ASSOCIATION, state.kind());
        assertEquals("0..1", state.multiplicity());
    }

    @Test
    void recibirReferenciaEnConstructorNoDemuestraQueSeaObligatoria(@TempDir Path directory) throws Exception {
        Files.writeString(directory.resolve("Socio.java"), """
                package demo;
                import java.util.Objects;
                class Socio {
                    private Ficha ficha;
                    Socio(Ficha ficha) { this.ficha = ficha; }
                }
                class SocioMutable {
                    private Ficha ficha = new Ficha();
                    SocioMutable() {}
                    SocioMutable(Ficha ficha) {
                        this.ficha = ficha;
                        Objects.requireNonNull(this.ficha);
                    }
                    public void setFicha(Ficha ficha) { this.ficha = ficha; }
                }
                class Ficha {}
                """);

        ProjectModel model = new ProjectParser().parse(directory);

        for (String owner : List.of("demo.Socio", "demo.SocioMutable")) {
            Relation ficha = relation(model, owner, "demo.Ficha", "ficha");
            assertEquals("0..1", ficha.multiplicity());
            assertTrue(ficha.evidence().assignedFromParameter());
        }
        Relation mutable = relation(model, "demo.SocioMutable", "demo.Ficha", "ficha");
        assertTrue(mutable.evidence().createdWithNew());
        assertTrue(mutable.evidence().initializedInline());
        assertTrue(mutable.evidence().exposedBySetter());
    }

    @Test
    void practica2023V2ProponeAsociacionSiElObjetoCreadoTambienSeRecibe() throws Exception {
        ProjectModel practice = parse("practica-2023-v2");

        for (Relation relation : List.of(
                relation(practice, "PlataformaCompraVenta", "Usuario", "usuarios"),
                relation(practice, "Usuario", "Producto", "productos"))) {
            assertEquals(RelationKind.ASSOCIATION, relation.kind());
            assertTrue(relation.evidence().createdWithNew());
            assertTrue(relation.evidence().assignedFromParameter());
        }
    }

    /** El detector generaliza a colecciones variadas, jerarquias, ciclos y gestores sin colecciones. */
    @Test
    void detectaGestorasEnProyectosEstructuralmenteDistintos() throws Exception {
        assertManager("manager-biblioteca", "fixtures.biblioteca.Biblioteca");
        assertManager("manager-hospital", "fixtures.hospital.Hospital");

        ProjectModel university = parse("manager-universidad");
        assertEquals("fixtures.universidad.University", university.analysis().managerClass().id());

        assertManager("manager-game", "fixtures.game.Game");
        ProjectModel game = parse("manager-game");
        assertTrue(game.analysis().entryPoints().contains("fixtures.game.GameLauncher"));
        assertFalse(game.analysis().alternatives().stream()
            .anyMatch(candidate -> candidate.id().equals("fixtures.game.GameLauncher")));

        ProjectModel portfolio = parse("manager-portfolio");
        assertEquals("fixtures.portfolio.Portfolio", portfolio.analysis().managerClass().id());
    }

    /** Los ejemplos conocidos siguen detectandose y un override manual sustituye la heuristica. */
    @Test
    void managerRegressionYOverrideManual() throws Exception {
        ProjectModel demo = parse("demo");
        assertEquals("com.demo.ClaseGestora", demo.analysis().managerClass().id());
        assertEquals("MiRed", redSocial.analysis().managerClass().id());
        assertTrue(demo.analysis().alternatives().stream()
            .filter(candidate -> candidate.score() == 8.428571428571429)
            .allMatch(candidate -> candidate.confidence() == Confidence.LOW));

        ProjectModel forced = new ProjectParser().parse(FIXTURES.resolve("demo"), "com.demo.ClasePadre1");
        assertEquals("com.demo.ClasePadre1", forced.analysis().managerClass().id());
        assertTrue(forced.analysis().manualOverride());
    }

    @Test
    void cargaPesosYUmbralesDesdeConfiguracionExterna() throws Exception {
        Path configFile = Files.createTempFile("manager-analysis", ".json");
        Files.writeString(configFile,
                "{\"weights\":{\"reachability\":2.5},\"confidence\":{\"mediumGap\":2.0}}");

        ManagerDetectorConfig config = ManagerDetectorConfig.load(configFile);

        assertEquals(2.5, config.reachabilityWeight);
        assertEquals(7.0, config.rootWeight);
        assertEquals(2.0, config.mediumConfidenceGap);
        assertEquals(4.0, config.highConfidenceGap);
    }

    private static void assertManager(String fixture, String expectedId) throws Exception {
        ProjectModel model = parse(fixture);
        assertEquals(expectedId, model.analysis().managerClass().id(),
                () -> "Razones: " + model.analysis().managerClass().reasons());
    }

    private static ProjectModel parse(String fixture) throws Exception {
        return new ProjectParser().parse(FIXTURES.resolve(fixture));
    }

    private static Relation relation(ProjectModel model, String from, String to, String via) {
        return model.relations().stream()
                .filter(r -> r.from().equals(from) && r.to().equals(to) && java.util.Objects.equals(r.via(), via))
                .findFirst().orElseThrow(() -> new AssertionError("No existe la relacion " + from + " -> " + to
                        + " via " + via));
    }
}
