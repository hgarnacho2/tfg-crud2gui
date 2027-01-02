# CRUD2GUI

## Memoria del Trabajo Fin de Grado

**Universidad Nacional de Educación a Distancia**

Generación automática de interfaces gráficas para apoyar el aprendizaje de la programación orientada a objetos.

| Datos académicos | Información |
| --- | --- |
| Autor | Pendiente de completar |
| Titulación | Pendiente de completar |
| Tutor/a | Pendiente de completar |
| Curso académico y convocatoria | Pendiente de completar |
| Estado | Borrador inicial |

## Resumen

*Pendiente: sintetizar el problema, los objetivos, la solución desarrollada y los resultados obtenidos.*

**Palabras clave:** CRUD2GUI; programación orientada a objetos; Java; JavaFX; generación de interfaces.

## Abstract

*Pending: English version of the final summary.*

## Índice provisional

- [1. Introducción](#1-introducción)
- [2. Objetivos y alcance](#2-objetivos-y-alcance)
- [3. Estado del arte](#3-estado-del-arte)
- [4. Metodología y planificación](#4-metodología-y-planificación)
- [5. Análisis de requisitos](#5-análisis-de-requisitos)
- [6. Diseño y arquitectura](#6-diseño-y-arquitectura)
- [7. Implementación](#7-implementación)
- [8. Pruebas y evaluación](#8-pruebas-y-evaluación)
- [9. Distribución y uso](#9-distribución-y-uso)
- [10. Conclusiones y trabajo futuro](#10-conclusiones-y-trabajo-futuro)
- [Bibliografía](#bibliografía)
- [Anexos](#anexos)

*Estructura provisional: adaptar a la normativa y a las indicaciones de tutorización.*

## 1. Introducción

### 1.1. Contexto y motivación

CRUD2GUI es una aplicación desarrollada para apoyar a estudiantes y docentes de la Universidad Nacional de Educación a Distancia (UNED) que cursan la asignatura **FUNDAMENTOS DE INFORMÁTICA** (I.MECÁNICA / I.TECNOLOGÍAS INDUSTRIALES / I.ENERGÍA 68901097).

La motivación principal radica en proporcionar una herramienta que facilite tanto la docencia como el aprendizaje de la programación orientada a objetos (OOP) mediante:

- **Validación automática** de las prácticas obligatorias de la asignatura.
- **Simulación interactiva** de las soluciones desarrolladas por los alumnos.
- **Generación automática de interfaces gráficas** basadas en modelos de clases, eliminando la complejidad de la construcción manual de GUIs y permitiendo que los estudiantes se concentren en la lógica orientada a objetos.
- **Análisis inteligente** de código fuente usando tecnología de LLM (Large Language Models) para detectar desviaciones respecto a los requisitos del enunciado.

### 1.2. Planteamiento del problema

La enseñanza de la programación orientada a objetos presenta varios desafíos en entornos de educación a distancia:

1. **Falta de retroalimentación inmediata:** Los estudiantes envían sus soluciones, pero la evaluación manual de modelos de clases requiere tiempo significativo de los docentes.

2. **Dificultad en validar modelos conceptuales:** Es complejo para los estudiantes entender si su diseño orientado a objetos responde adecuadamente a los requisitos especificados en el enunciado de la práctica.

3. **Interacción limitada con los modelos:** Aunque los estudiantes escriben código, carecen de un mecanismo intuitivo para interactuar con sus objetos en tiempo de ejecución (crear, modificar, consultar, eliminar).

4. **Sobrecarga docente en validación:** Los docentes deben revisar manualmente cada envío, extraer clases de código fuente, compilarlas y probar que se ajusten a los requisitos.

CRUD2GUI aborda estos problemas proporcionando:
- Extracción automática de modelos desde enunciados (mediante LLM) y desde código Java.
- Comparación estructurada entre el modelo esperado y el implementado.
- Interfaz CRUD generada automáticamente para interactuar con instancias de clases reales.
- Automatización del ciclo validación-prueba-retroalimentación.

### 1.3. Estructura de la memoria

*Pendiente de desarrollar.*

## 2. Objetivos y alcance

### 2.1. Objetivo general

Desarrollar una aplicación de apoyo educativo que automatice la validación, simulación y prueba de las prácticas obligatorias de programación orientada a objetos en la asignatura FUNDAMENTOS DE INFORMÁTICA de la UNED, mediante la generación automática de interfaces gráficas CRUD y el análisis inteligente de modelos de clases.

### 2.2. Objetivos específicos

#### Para docentes:

- Inferir automáticamente, mediante un LLM, un modelo de clases que represente una solución al problema planteado en el enunciado de la práctica.

- Seleccionar el código fuente Java de la solución de un alumno y obtener de él un modelo de clases que pueda compararse con el modelo inferido desde el enunciado.

- Validar automáticamente el modelo extraído del código del alumno comparándolo con el modelo inferido desde el enunciado, para determinar si cumple los requisitos estructurales de la práctica. El resultado debe indicar si el modelo es válido y detallar las divergencias detectadas.

- Cuando el modelo de la solución del alumno sea válido, generar una interfaz gráfica de usuario con operaciones CRUD sobre las clases Java analizadas. El docente podrá utilizarla para probar la solución y comprobar su comportamiento.

#### Para estudiantes:

- Cargar el código fuente Java de su solución para obtener automáticamente el modelo de clases correspondiente.

- Validar ese modelo comparándolo con el modelo de referencia inferido desde el enunciado en el perfil docente y proporcionado por el profesor. El resultado debe indicar si cumple los requisitos estructurales y, si no los cumple, informar de las divergencias detectadas.

- Cuando el modelo de la solución sea válido, obtener una interfaz gráfica de usuario con operaciones CRUD sobre las clases Java de su solución, para probarla e interactuar con sus objetos sin tener que desarrollar una interfaz manualmente.

### 2.3. Alcance y limitaciones

#### Alcance

CRUD2GUI se plantea como una aplicación de escritorio de apoyo a docentes y estudiantes de **Fundamentos de Informática** de la UNED (68901097). Está orientada a las prácticas obligatorias de programación orientada a objetos de la asignatura, no al análisis general de cualquier proyecto Java ni a la generación de aplicaciones web.

El flujo comprende la extracción del texto de un enunciado en PDF y su análisis mediante un modelo de lenguaje (LLM) accesible por API para proponer un modelo de clases de referencia. Por otra vía, la aplicación analiza estáticamente los archivos fuente Java de la solución para obtener un modelo con sus tipos, atributos, métodos y relaciones. La comparación de ambos modelos permite comprobar los requisitos estructurales de la etapa evaluada e informar de las divergencias detectadas. En el perfil de estudiante, la referencia para esa comparación la proporciona el docente, tal como se describe en el apartado 2.2.

El proyecto prevé generar una interfaz gráfica CRUD a partir del modelo extraído de una solución válida, una vez resueltas las confirmaciones que puedan quedar pendientes, como la selección de la clase gestora. La interfaz se utilizará para probar la solución con instancias reales de sus clases: crear objetos mediante los constructores disponibles, identificarlos y consultar su estado, modificar los atributos que admitan cambios y simular su eliminación.

#### Restricciones y limitaciones

- **Formato y organización de las prácticas.** El análisis del enunciado requiere un PDF con texto extraíble; no incluye reconocimiento óptico de caracteres (OCR). Se parte de prácticas organizadas en etapas incrementales: cada etapa amplía la anterior y la parte opcional se entiende como una extensión de la obligatoria. Por tanto, la solución debe compararse con una referencia que corresponda a la etapa y a la parte que se quiere evaluar.
- **Identificadores y fragmentos de código.** Se espera que el enunciado y sus ejemplos mantengan una nomenclatura coherente. Los nombres, las firmas y los tipos exigidos deben respetarse, incluidas las mayúsculas y minúsculas cuando corresponda. Una solución puede ser conceptualmente equivalente y, aun así, no superar la validación si cambia un identificador obligatorio. Las inconsistencias del propio enunciado pueden dar lugar a avisos, pero no se garantiza que el análisis las detecte todas.
- **Patrón de clase gestora.** Las prácticas contempladas incluyen una clase que coordina o administra otras clases u objetos. Su detección en el código se basa en indicios y puede requerir confirmación. Las clases lanzadoras, aunque se puedan reconocer durante la extracción, no se prevén como elementos del dominio sobre los que se generará la interfaz. El modelo puede representar distintos tipos de relaciones y multiplicidades, así como interfaces, enumeraciones y clases abstractas; poder representar un tipo no implica que la interfaz pueda crear instancias de él. En particular, el diseño previsto no ofrecerá la creación directa de instancias de clases abstractas ni de clases que solo declaren un constructor privado sin parámetros. Este último criterio es una heurística del proyecto para reconocer posibles *singleton*, no una prueba de que exista una única instancia.
- **Validez estructural y comportamiento.** La calidad del modelo inferido depende de la claridad del enunciado y de la respuesta del LLM. La comparación comprueba la estructura descrita en los modelos, pero no demuestra que los métodos se comporten correctamente ni sustituye las pruebas funcionales o la evaluación docente.
- **Simulación sin persistencia.** El CRUD previsto trabajará con objetos en memoria, sin guardarlos en una base de datos ni conservar su estado entre ejecuciones. La operación de eliminación será lógica: marcará el objeto como eliminado en la simulación, sin destruirlo de inmediato. El recolector de basura de Java podrá recuperar su memoria cuando el objeto deje de ser alcanzable.

## 3. Estado del arte

### 3.1. Herramientas de apoyo al aprendizaje de la orientación a objetos

Entre las herramientas relacionadas con la evaluación de prácticas de programación orientada a objetos destaca [**OOPGrader**](https://github.com/oopgrader/oopgrader), un proyecto académico de código abierto para evaluar programas Java a partir de un modelo de solución definido por el docente. El docente proporciona los programas, el modelo esperado y, cuando se evalúa el comportamiento, una batería de pruebas JUnit. La herramienta analiza el modelo y el código, calcula una calificación configurable y produce comentarios detallados por entrega; también genera un fichero de notas que puede importarse en un sistema de gestión del aprendizaje como Moodle. Su complemento para Eclipse contempla tanto el uso docente como la validación del modelo por parte del estudiante [1].

OOPGrader constituye una referencia especialmente próxima a CRUD2GUI en cuanto a la comparación de soluciones y la retroalimentación educativa. Ambos plantean ayudar al docente a revisar diseños orientados a objetos y ofrecer al estudiante información sobre su solución. La diferencia principal está en el origen y uso del modelo esperado: OOPGrader parte de un modelo preparado previamente por el docente y añade evaluación basada en pruebas; CRUD2GUI plantea inferir el modelo desde el enunciado y facilitar la exploración interactiva de las clases mediante una interfaz generada.

### 3.2. Análisis de código y generación de interfaces

También existen herramientas de modelado que cubren partes del proceso. [**Visual Paradigm**](https://www.visual-paradigm.com/features/ai-uml-class-diagram-chatbot/) ofrece un chatbot de IA que genera diagramas UML de clases editables a partir de descripciones en lenguaje natural. El usuario puede revisar y refinar el resultado y utilizar el ecosistema de Visual Paradigm para documentar el modelo; en la edición de escritorio también se pueden generar esqueletos de código y realizar ingeniería inversa desde código fuente [2]. Se parece a CRUD2GUI en que puede convertir una descripción textual en una representación de clases y trabajar con código. Se diferencia en que su finalidad es el modelado general: las funciones descritas no comparan automáticamente la solución de un alumno con los requisitos de una práctica ni generan una GUI CRUD para probarla.

[**StarUML**](https://docs.staruml.io/user-guide/language-support/) proporciona funciones de generación de código y de ingeniería inversa para diversos lenguajes, entre ellos Java. En el flujo inverso se selecciona una carpeta de fuentes para crear elementos de modelo UML y, según las opciones, diagramas de estructura; en el flujo de generación se parte de un modelo UML para producir archivos fuente [3]. Se parece a CRUD2GUI en el paso de obtener una estructura de clases a partir de Java. No infiere el modelo a partir del enunciado, no evalúa entregas ni ofrece la interfaz CRUD interactiva planteada por el proyecto.

En el ámbito de las interfaces, [**JavaFX CRUD Generator**](https://github.com/saulhidalgoaular/javafx-crud-generator) es un proyecto de código abierto que genera un panel CRUD para una clase proporcionada junto con un proveedor de datos. Su documentación contempla datos en memoria y la integración con proveedores basados en tecnologías como JPA, Hibernate o MyBatis [4]. Se parece a CRUD2GUI en la generación de una interfaz para crear, consultar, modificar y eliminar instancias. Su alcance es más acotado: parte de una clase ya disponible y no incluye el análisis del enunciado, la extracción y validación del modelo ni los flujos diferenciados de docente y estudiante.

### 3.3. Comparativa y aportación del proyecto

La tabla resume las capacidades relevantes y hace explícitos los puntos de contacto y las diferencias respecto a [CRUD2GUI](https://github.com/hgarnacho/tfg-crud2gui). La comparación es funcional y se basa en la documentación consultada; no pretende equiparar la madurez, el propósito ni el grado de implementación de los productos.

| Herramienta | Funcionalidad principal | Similitudes con CRUD2GUI | Diferencias respecto a CRUD2GUI |
| --- | --- | --- | --- |
| [OOPGrader](https://github.com/oopgrader/oopgrader) | Evalúa programas Java contra un modelo de solución docente; puede ejecutar pruebas JUnit y genera notas y feedback detallado. | Comparte el contexto educativo con CRUD2GUI, la comparación de diseños de los alumnos y la generación de retroalimentación. | Requiere que el docente prepare el modelo esperado; está orientado a calificar diseño y comportamiento, no a inferir el modelo desde el enunciado ni a generar una GUI CRUD. |
| [Visual Paradigm](https://www.visual-paradigm.com/features/ai-uml-class-diagram-chatbot/) | Genera diagramas de clases editables inferidos desde lenguaje natural y permite trabajar con modelos y código mediante sus herramientas de escritorio. | Puede partir de una descripción textual, producir un modelo de clases y conectarlo con código fuente. | Es una herramienta general de modelado; no realiza el flujo de validación de prácticas, no permite validar o comparar modelos ni genera un interfaz CRUD interactivo que permita interactar con objetos de las clases definidas en el modelo. |
| [StarUML](https://docs.staruml.io/user-guide/language-support/) | Genera código desde modelos UML y crea modelos a partir de código fuente, incluido Java. | Comparte la ingeniería inversa de Java y la representación de clases. | No obtiene el modelo esperado desde un enunciado ni evalúa entregas; tampoco genera una interfaz CRUD para que el alumno interactúe con su solución. Solo genera las firmas de lós metodos CRUD, pero no implementa su lógica. Se utiliza principalmente para modelar aplicaciones Java. |
| [JavaFX CRUD Generator](https://github.com/saulhidalgoaular/javafx-crud-generator) | Genera paneles CRUD para una clase y un proveedor de datos. | Comparte la generación de interfaz para operar sobre instancias de clases. | Parte de una clase ya definida; no analiza enunciados ni código para validar modelos, y no incorpora el flujo educativo de docente y estudiante. Requiere persistencia, y necesita un JPA como Hibernate o MyBatis.|
| [CRUD2GUI](https://github.com/hgarnacho/tfg-crud2gui) | Integra el análisis del enunciado, la extracción del modelo Java, su comparación y la generación de una GUI en un contexto educativo. | — | Su propuesta se distingue por integrar capacidades que las herramientas consultadas ofrecen por separado o con objetivos diferentes. Permite interactuar sobre objetos reales de las clases del modelo en memoria, sin persistencia.|

En conclusión, sí existen alternativas y referencias cercanas a las funciones de CRUD2GUI. OOPGrader es especialmente relevante para la corrección de programas y la retroalimentación, mientras que StarUML y Visual Paradigm ofrecen capacidades de modelado e ingeniería inversa. La posible diferenciación de CRUD2GUI está en integrar capacidades que estas herramientas cubren por separado en un flujo dirigido a prácticas de programación orientada a objetos: partir del enunciado, obtener y validar el modelo de la solución y facilitar la interacción con ella mediante una interfaz generada. Esta integración busca conectar el análisis de requisitos con la validación y la experimentación práctica del estudiante.

Esta conclusión se limita a las herramientas y documentación consultadas y no pretende demostrar que no exista ninguna otra solución con funcionalidades similares. Asimismo, la tabla describe el alcance funcional de CRUD2GUI; el grado de implementación y validación de cada capacidad debe documentarse en los capítulos de implementación y pruebas.

## 4. Metodología y planificación

### 4.1. Proceso de desarrollo

*Pendiente de desarrollar.*

### 4.2. Planificación e hitos

*Pendiente de desarrollar.*

### 4.3. Seguimiento y gestión de riesgos

*Pendiente de desarrollar.*

## 5. Análisis de requisitos

### 5.1. Perfiles de usuario y casos de uso

CRUD2GUI define dos perfiles de usuario diferenciados, cada uno con objetivos, necesidades y flujos de trabajo específicos. Ambos perfiles interactúan con la misma aplicación, pero con distintos puntos de entrada y funcionalidades priorizadas.

#### 5.1.1. Perfil 1: Docente

**Descripción del perfil:**
El docente es un miembro del equipo académico de la asignatura FUNDAMENTOS DE INFORMÁTICA que diseña prácticas obligatorias, establece criterios de validación y evalúa las soluciones aportadas por estudiantes.

**Características:**
- Responsable de diseñar enunciados de práctica que especifiquen modelos de clases esperados.
- Define los patrones y características comunes que deben seguir los enunciados (estructura, vocabulario, formato).
- Necesita herramientas para validar que las soluciones estudiantiles se ajusten a los requisitos planteados.
- Busca automatizar el proceso de evaluación para reducir tiempo de revisión manual.

**Objetivos funcionales del docente:**

1. **Generar una referencia de solución modelo:**
   - Cargar un enunciado de práctica en PDF.
   - Usar CRUD2GUI para extraer automáticamente el modelo esperado (clases, atributos, métodos) mediante LLM.
   - Obtener una representación estructurada del modelo conceptual que el estudiante debe implementar.
   - Usar la GUI generada para validar interactivamente que el modelo inferido es correcto.

2. **Crear una GUI de referencia para los estudiantes:**
   - Proporcionar a los estudiantes una interfaz CRUD generada automáticamente basada en el modelo del enunciado.
   - Permitir que los estudiantes interactúen con ejemplos de uso sin implementar la GUI ellos mismos.
   - Facilitar la comprensión de cómo deben comportarse sus objetos en tiempo de ejecución.

3. **Validar soluciones estudiantiles:**
   - Cargar el código fuente Java aportado por un estudiante.
   - Comparar automáticamente el modelo extraído del código contra el modelo inferido del enunciado.
   - Recibir un reporte detallado de divergencias (clases faltantes, atributos adicionales, tipos incompatibles, etc.).
   - Evaluar la conformidad sin necesidad de revisión manual línea por línea del código.

4. **Generar retroalimentación estructurada:**
   - Usar los reportes de validación para proporcionar retroalimentación clara y específica a estudiantes.
   - Señalar exactamente qué elementos del modelo no coinciden con los requisitos.
   - Permitir que los estudiantes comprendan dónde corregir sus implementaciones.

**Casos de uso del docente:**

| Caso de Uso | Descripción | Requisitos Funcionales |
|---|---|---|
| **CU-D1: Preparar práctica desde enunciado** | El docente carga un PDF con el enunciado de una práctica y genera el modelo esperado. | RF-1 (inferir modelo desde PDF con LLM) |
| **CU-D2: Validar modelo inferido** | El docente interactúa con la GUI generada para verificar que el modelo extraído es correcto. | RF-4 (interfaz CRUD) |
| **CU-D3: Compartir GUI referencia** | El docente proporciona a estudiantes la GUI generada como herramienta de validación. | RF-4 (interfaz CRUD) |
| **CU-D4: Evaluar solución estudiantil** | El docente carga código Java de un estudiante y compara su modelo contra el esperado. | RF-2 (extraer modelo de código) + RF-3 (validar modelos) |
| **CU-D5: Revisar reporte de validación** | El docente analiza el reporte de divergencias para evaluar conformidad de la solución. | RF-3 (generar reporte) |

---

#### 5.1.2. Perfil 2: Estudiante

**Descripción del perfil:**
El estudiante es un alumno de la asignatura FUNDAMENTOS DE INFORMÁTICA que debe desarrollar soluciones de programación orientada a objetos siguiendo especificaciones de prácticas obligatorias.

**Características:**
- Debe implementar modelos de clases que satisfagan los requisitos del enunciado de la práctica.
- Busca validar que su solución es correcta antes de entregarla.
- Necesita interactuar con sus objetos en tiempo de ejecución para probar comportamientos.
- Carece de experiencia en desarrollo de interfaces gráficas y necesita enfocarse en la lógica OOP.

**Objetivos funcionales del estudiante:**

1. **Cargar y validar su código:**
   - Proporcionar a CRUD2GUI las clases Java que ha desarrollado.
   - Recibir un análisis automático que indique si su modelo satisface los requisitos.
   - Obtener un reporte de errores o divergencias para identificar qué corregir.

2. **Probar su solución de forma interactiva:**
   - Generar una GUI automáticamente desde sus clases sin necesidad de programar interfaz.
   - Interactuar con instancias reales de sus objetos mediante la interfaz CRUD.
   - Crear objetos, consultar sus estados, modificar atributos y eliminar objetos.

3. **Entender desviaciones de requisitos:**
   - Recibir retroalimentación clara sobre qué elementos de su modelo no coinciden con lo esperado.
   - Comprender exactamente cuáles son los atributos faltantes, métodos incorrectos o tipos de datos incompatibles.
   - Saber cómo corregir su implementación.

4. **Comparar su solución contra una referencia:**
   - Acceder a una GUI generada por el docente basada en el modelo esperado (si el docente la proporciona).
   - Interactuar con la referencia para comprender el comportamiento esperado.
   - Usar esa referencia como patrón para validar que su propia solución es equivalente.

**Casos de uso del estudiante:**

| Caso de Uso | Descripción | Requisitos Funcionales |
|---|---|---|
| **CU-E1: Cargar código para validación** | El estudiante proporciona sus clases Java a CRUD2GUI para análisis. | RF-2 (extraer modelo de código) |
| **CU-E2: Revisar reporte de validación** | El estudiante lee el reporte de divergencias para identificar errores en su modelo. | RF-3 (generar reporte) |
| **CU-E3: Generar GUI de prueba** | El estudiante genera automáticamente una interfaz CRUD desde sus clases. | RF-4 (interfaz CRUD) |
| **CU-E4: Interactuar con sus objetos** | El estudiante usa la GUI para crear objetos, consultar, modificar y eliminar instancias. | RF-4 (CRUD operations) |
| **CU-E5: Comparar contra referencia** | El estudiante compara la GUI de su solución con la GUI de referencia proporcionada por docente. | RF-4 (interfaz CRUD) |
| **CU-E6: Iterar y mejorar** | El estudiante corrige su código, recarga en CRUD2GUI y valida nuevamente. | RF-2, RF-3 (ciclo iterativo) |

---

#### 5.1.3. Flujos de trabajo integrados

**Flujo de trabajo del docente (preparación de práctica):**

```
1. Docente carga enunciado PDF
   ↓
2. Docente obtiene modelo esperado mediante LLM (RF-1) o carga un JSON local
   ↓
3. Docente valida modelo en GUI generada (RF-4: CRUD)
   ↓
4. Docente ajusta modelo si es necesario
   ↓
5. Docente proporciona GUI referencia a estudiantes
   ↓
6. Estudiantes descargan GUI referencia
```

En la sección «Modelo desde Enunciado», ambas vías parten de seleccionar un archivo de texto como contexto de la práctica. La generación automática requiere además un prompt y un LLM; la carga de un modelo local permite omitir esas dos selecciones. En ambos casos, el modelo se revisa y confirma antes de ofrecerse como referencia para la comparación.

**Flujo de trabajo del estudiante (desarrollo y validación):**

```
1. Estudiante desarrolla clases Java
   ↓
2. Estudiante carga código en CRUD2GUI
   ↓
3. CRUD2GUI extrae modelo del código (RF-2: análisis estático)
   ↓
4. CRUD2GUI valida contra modelo esperado (RF-3: comparación)
   ↓
5. Estudiante recibe reporte de divergencias
   ↓
6. Estudiante genera GUI CRUD de prueba (RF-4: interfaz)
   ↓
7. Estudiante interactúa con sus objetos
   ↓
8. Estudiante compara con GUI referencia del docente
   ↓
9. Si hay divergencias: corrige código → vuelve a paso 2
   Si es correcto: entrega solución
```

**Flujo de evaluación del docente (revisión de soluciones):**

```
1. Docente recibe código estudiantil
   ↓
2. Docente carga código en CRUD2GUI
   ↓
3. CRUD2GUI extrae modelo del código (RF-2)
   ↓
4. CRUD2GUI compara contra modelo esperado (RF-3)
   ↓
5. Docente recibe reporte automático de conformidad
   ↓
6. Docente proporciona retroalimentación basada en reporte
   ↓
7. Decisión: Aprobado / Requiere correcciones
```

**Representación gráfica de los flujos por perfil:**

```mermaid
flowchart LR
    subgraph EST["Flujo del alumno"]
        direction TB
        COD["Carpeta de código Java"] --> MODCOD["Modelo obtenido del código"]
        REF["Modelo de referencia<br/>proporcionado por el docente"] --> VAL["Validación de modelos<br/>e informe de resultados"]
        MODCOD --> VAL
        VAL --> CRUD["CRUD<br/>funcionalidad prevista"]
    end

    subgraph DOC["Flujo del docente"]
        direction TB
        subgraph REFERENCIA["Preparación del modelo de referencia"]
            direction TB
            PDF["Enunciado original<br/>PDF"] --> TXT["Texto extraído"]
            TXT --> FILT["Texto filtrado"]
            FILT --> INF["Modelo inferido<br/>del enunciado"]
            INF --> REV["Modelo revisado<br/>y confirmado"]
        end
        subgraph SOLUCION["Análisis de la solución"]
            direction TB
            CODDOC["Carpeta de código Java"] --> MODDOC["Modelo obtenido<br/>del código"]
        end
        REV --> VALDOC["Validación de modelos<br/>e informe de resultados"]
        MODDOC --> VALDOC
        VALDOC --> CRUDDOC["CRUD<br/>funcionalidad prevista"]
    end

    classDef entrada fill:#E8F3FF,stroke:#3B82F6,color:#17324D,stroke-width:1.5px
    classDef proceso fill:#E6F6F1,stroke:#009879,color:#123D35,stroke-width:1.5px
    classDef resultado fill:#FFF3D6,stroke:#D99A00,color:#4A3510,stroke-width:1.5px
    classDef pendiente fill:#F1F3F5,stroke:#7B8794,color:#374151,stroke-dasharray:5 4
    class COD,REF,PDF,CODDOC entrada
    class MODCOD,TXT,FILT,INF,REV,MODDOC proceso
    class VAL,VALDOC resultado
    class CRUD,CRUDDOC pendiente
```

En ambos perfiles, la validación necesita el modelo obtenido del código y un modelo de referencia. El flujo docente añade la preparación y confirmación de este último a partir del enunciado. El bloque CRUD se muestra como continuación prevista, de acuerdo con el estado indicado en las pantallas de contexto.

---

#### 5.1.4. Matriz de funcionalidades por perfil

| Funcionalidad | Docente | Estudiante | Prioridad |
|---|:---:|:---:|---|
| Inferir modelo desde enunciado PDF (RF-1) | ✅ Sí | ❌ No | Alta |
| Extraer modelo desde código Java (RF-2) | ✅ Sí | ✅ Sí | Alta |
| Validar modelos y generar reportes (RF-3) | ✅ Sí | ✅ Sí | Alta |
| Generar interfaz CRUD (RF-4) | ✅ Sí | ✅ Sí | Alta |
| Comparar GUIs referencia y solución (RF-4 + análisis) | Implícita | ✅ Sí | Media |
| Autenticación y gestión de sesiones | ✅ Sí | ✅ Sí | Alta |
| Gestión de proyectos/envíos | ✅ Sí | ✅ Sí | Media |
| Generación de reportes detallados | ✅ Sí | ✅ Sí | Alta |

### 5.2. Requisitos funcionales

CRUD2GUI implementa cuatro funcionalidades nucleares que conforman el flujo de trabajo principal:

#### RF-1: Inferir un Modelo de Clases Válido a partir de un Enunciado con LLM

**Descripción:** Partiendo de un enunciado de práctica obligatoria en formato PDF que sigue patrones y características comunes establecidas por el equipo docente, la aplicación:

1. Extrae el texto del documento PDF y lo convierte a texto plano estructurado.
2. Aplica un proceso de optimización que elimina información redundante o no relevante para el modelo.
3. Envía una petición a un servicio LLM (Large Language Model) con un prompt estructurado.
4. Recibe y comprueba una respuesta en formato JSON estructurado como propuesta de modelo de referencia.
5. Permite al docente revisar, editar y confirmar el modelo obtenido. La corrección del formato no garantiza por sí sola que el modelo resuelva el enunciado.

**Vía alternativa:** El docente puede cargar un modelo JSON local compatible con `ProjectModel`, sin seleccionar prompt, proveedor ni modelo LLM. En esta vía se mantiene la selección del texto del enunciado como contexto, aunque la lectura del JSON no lo necesita técnicamente. El modelo local pasa por la misma revisión y confirmación que el generado automáticamente.

**Entrada:** Archivo PDF con enunciado de práctica para el procesamiento inicial; la sección de obtención del modelo utiliza un archivo de texto seleccionado y, según la vía, un prompt y un LLM o un archivo JSON local.

**Salida:** Modelo de referencia `ProjectModel` en JSON, revisado y confirmado por el docente.

#### RF-2: Obtener un Modelo partiendo de Código Fuente Java

**Descripción:** La aplicación admite como entrada un conjunto de clases Java que resuelven el problema planteado en el enunciado. Mediante análisis estático del código fuente:

1. Parsea ficheros `.java` o `.class`.
2. Extrae definiciones de clases, atributos, métodos, tipos de datos y anotaciones.
3. Mapea los elementos extraídos a instancias del modelo de dominio (clases `Statement`, `Transaction`, etc.).
4. Genera un modelo estructurado equivalente que puede compararse con el modelo inferido del enunciado.

**Entrada:** Código fuente Java (.java files o .class compilados).  
**Salida:** Instancia de modelo extraída de las definiciones de clases.

#### RF-3: Validar el Modelo del Código Fuente contra un Modelo Válido del Enunciado

**Descripción:** La aplicación permite contrastar dos modelos y determinar la conformidad entre:

1. El modelo extraído del código fuente Java aportado como solución.
2. El modelo válido inferido del enunciado de la práctica.

La validación genera un reporte detallado que incluye:
- Divergencias estructurales (clases faltantes, atributos adicionales, tipos incompatibles).
- Conformidad con patrones esperados.
- Recomendaciones para correcciones.

**Entrada:** Dos instancias de modelo (Statement).  
**Salida:** Reporte de validación con divergencias e indicadores de conformidad.

#### RF-4: Construir una Interfaz CRUD en función de un Modelo Válido

**Patrón de las prácticas:** En las prácticas obligatorias de programación orientada a objetos que aborda CRUD2GUI se repite una forma de organizar las responsabilidades: una **clase gestora** actúa como nexo del modelo de dominio. Coordina los objetos de otras clases y puede mantener referencias o colecciones de ellos. Por ejemplo, en una práctica sobre una biblioteca, una clase `Biblioteca` podría administrar los libros y coordinar sus préstamos. Este papel no debe confundirse con el de una **clase lanzadora**, cuyo método `main` sirve para iniciar o probar una etapa de la práctica, no para gestionar los objetos del dominio.

La generación de la interfaz tomará la gestora identificada como punto de partida para organizar la interacción con los objetos de la solución. El generador dispondrá también de las clases y sus relaciones para determinar sobre qué objetos ofrecer las operaciones CRUD. Las clases lanzadoras no serán objeto de esas operaciones. La representación de la gestora se describe en el apartado 6.3.1 y su detección en el apartado 7.2.

**Descripción:** Basándose en un modelo validado, la aplicación genera automáticamente una interfaz gráfica interactiva (CRUD — Create, Read, Update, Delete) que permite:

1. **Creación (Create):** Instanciar objetos reales de las clases existentes en el modelo, utilizando cualquiera de los constructores disponibles.
   - Interfaz dinámica que adapta campos según el constructor seleccionado.
   - Validación de tipos de entrada.

2. **Consulta (Read):** Consultar todos los objetos instanciados en un momento dado.
   - Listado de objetos con identificador único y estado actual.
   - Vista detallada de propiedades de cada objeto.

3. **Modificación (Update):** Establecer el valor de los atributos de cada uno de los objetos instanciados.
   - Interfaz para edición de propiedades.
   - Validación de tipos y restricciones de negocio.

4. **Eliminación (Delete):** Simular la destrucción de los objetos previamente instanciados.
   - Confirmación de operación.
   - Actualización automática de referencias si aplica.

**Entrada:** Modelo de clases (`ProjectModel`) extraído del código Java y validado, sin confirmaciones pendientes para el CRUD.  
**Salida:** Interfaz gráfica JavaFX funcionalmente completa para interacción CRUD.

### 5.3. Requisitos no funcionales

*Pendiente de desarrollar.*

## 6. Diseño y arquitectura

### 6.1. Arquitectura general

*Pendiente de desarrollar.*

### 6.2. Organización en módulos Maven

CRUD2GUI está organizado como un proyecto Maven multi-módulo que separa responsabilidades en componentes independientes reutilizables. La estructura refleja la arquitectura funcional del sistema y facilita pruebas, mantenimiento y evolución.

#### 6.2.1. Módulos componentes

**1. `common` — Utilidades compartidas**
- **Funcionalidad:** Clases y métodos reutilizables independientes de dominios específicos.
- **Dependencias:** Ninguno de los otros módulos.
- **Contenido típico:** Gestión de variables de entorno (`DotEnv`), utilidades de conversión, manejo de excepciones.
- **Entrada:** Código cliente que necesita utilidades.
- **Salida:** Funciones auxiliares, configuración centralizada.

**2. `authenticator` — Autenticación e identidad**
- **Funcionalidad:** Gestiona la autenticación con Microsoft Entra ID mediante MSAL4J.
- **Dependencias:** `common`.
- **Responsabilidad:** 
  - Coordinar con MSAL4J el inicio de sesión interactivo con Microsoft Entra ID.
  - Transformar los claims del ID token devuelto por MSAL en el objeto `AuthenticatedUser`.
  - Mantener la integración independiente de JavaFX mediante una acción que presenta la URL de autorización.
- **Entrada:** Solicitudes de autenticación y acción de la interfaz para presentar la autorización.
- **Salida:** Objeto `AuthenticatedUser` con identidad y roles; los tokens no se exponen a la interfaz.

**3. `model` — Definición del modelo de datos**
- **Funcionalidad:** Define las clases del modelo de dominio (`Statement`, `Transaction`, etc.).
- **Dependencias:** `common`.
- **Responsabilidad:** 
  - Especificar estructura de datos y validaciones básicas.
  - Facilitar interoperabilidad entre extractores, analizadores y validadores.
- **Entrada:** Ninguna (definición estática).
- **Salida:** Clases modelo que otros módulos consumen.

**4. `statement-text-extractor` — Extracción de texto de PDF**
- **Funcionalidad:** Extrae texto legible de documentos PDF de extractos bancarios.
- **Dependencias:** `common`, `model`.
- **Responsabilidad:** 
  - Parsear ficheros PDF.
  - Extraer y normalizar texto de transacciones.
  - Retornar texto estructurado listo para análisis.
- **Entrada:** Ruta a fichero PDF, configuración de filtrado (variable `FILTER_STATEMENT_TEXT`).
- **Salida:** Texto de transacciones normalizado.

**5. `statement-analyzer` — Análisis con LLM**
- **Funcionalidad:** Transforma texto de transacciones en instancias del modelo usando un LLM (Gemini, Groq o similar).
- **Dependencias:** `common`, `model`.
- **Responsabilidad:** 
  - Invocar API de LLM con prompts específicos.
  - Parsear respuesta JSON retornada.
  - Mapear campos a instancias de `Statement`.
  - Gestión de reintentos y errores.
- **Entrada:** Texto de transacciones, configuración de LLM (clave API, endpoint, modelo).
- **Salida:** Instancias de `Statement` pobladas.

**6. `java-model-extractor` — Extracción desde código Java**
- **Funcionalidad:** Genera instancias del modelo desde definiciones de clases Java mediante análisis estático.
- **Dependencias:** `common`, `model`.
- **Responsabilidad:** 
  - Parsear ficheros `.java` o `.class`.
  - Extraer atributos, tipos, anotaciones.
  - Mapear a estructuras de `Statement`/`Transaction`.
- **Entrada:** Ruta a código Java o ficheros compilados.
- **Salida:** Instancias de `Statement` extraídas del código.

**7. `model-validator` — Validación y comparación**
- **Funcionalidad:** Compara dos modelos y genera un reporte de diferencias.
- **Dependencias:** `common`, `model`.
- **Responsabilidad:** 
  - Comparar estructura y contenido de dos modelos.
  - Generar reporte detallado de divergencias.
  - Validar coherencia del modelo.
- **Entrada:** Dos instancias de `Statement` o modelos.
- **Salida:** Reporte de validación con divergencias identificadas.

**8. `desktop-app` — Interfaz gráfica con JavaFX**
- **Funcionalidad:** Orquesta el flujo de trabajo de usuario mediante paneles interactivos.
- **Dependencias:** `common`, `authenticator`, `model`, `statement-text-extractor`, `statement-analyzer`, `java-model-extractor`, `model-validator`, `crud`.
- **Responsabilidad:** 
  - Presentar interfaz gráfica con JavaFX.
  - Gestionar flujo de autenticación y autorización.
  - Invocar módulos extractores/analizadores en respuesta a acciones del usuario.
  - Presentar resultados, errores y estado de operaciones.
  - Gestionar contexto de trabajo persistente del usuario.
- **Entrada:** Acciones del usuario (clic, entrada de formulario, selección de fichero).
- **Salida:** Interfaz actualizada, ficheros generados, reportes de validación.

**9. `crud` — Simulación CRUD sobre el código Java**
- **Funcionalidad:** Compila y carga los fuentes de una solución y opera con sus objetos; no depende de JavaFX.
- **Dependencias:** `model`.
- **Responsabilidad:** Crear objetos, consultar su estado, invocar métodos, eliminar referencias y reconocer los métodos que modifican cada colección.
- **Entrada:** Carpeta de código Java y relaciones de composición revisadas.
- **Salida:** Descripción de tipos, estado de los objetos y resultado de cada operación.

#### 6.2.2. Topología de dependencias

```mermaid
graph TD
    A["<b>🖥️ desktop-app</b><br/>(Orquestador / GUI)"]
    
    subgraph SERVICIOS["<b>CAPA SERVICIOS</b>"]
        B1["🔐 authenticator<br/>Gestión de identidad<br/>+ Entra ID"]
        B2["📊 model<br/>Definiciones<br/>de dominio"]
        B3["✓ model-validator<br/>Validación y<br/>comparación"]
    end
    
    subgraph PROCESADORES["<b>CAPA PROCESADORES</b>"]
        C1["📄 statement-text-<br/>extractor<br/>PDF → Texto"]
        C2["🤖 statement-<br/>analyzer<br/>LLM<br/>Texto → Modelo"]
        C3["💻 java-model-<br/>extractor<br/>Código → Modelo"]
        C4["🧩 crud<br/>Simulación de<br/>objetos"]
    end
    
    D["<b>⚙️ common</b><br/><small>Utilidades compartidas</small><br/>DotEnv • PdfTextExtractor • ..."]
    
    A -->|orquesta| B1
    A -->|orquesta| B2
    A -->|orquesta| B3
    A -->|orquesta| C1
    A -->|orquesta| C2
    A -->|orquesta| C3
    A -->|orquesta| C4
    C4 --> B2
    
    B1 --> D
    B2 --> D
    B3 --> D
    C1 --> D
    C2 --> D
    C3 --> D
    
    style A fill:#1e3a8a,stroke:#3b82f6,stroke-width:3px,color:#fff
    style SERVICIOS fill:none,stroke:#60a5fa,stroke-width:2px
    style B1 fill:#1e40af,stroke:#60a5fa,stroke-width:2px,color:#fff
    style B2 fill:#1e40af,stroke:#60a5fa,stroke-width:2px,color:#fff
    style B3 fill:#1e40af,stroke:#60a5fa,stroke-width:2px,color:#fff
    style PROCESADORES fill:none,stroke:#22c55e,stroke-width:2px
    style C1 fill:#15803d,stroke:#22c55e,stroke-width:2px,color:#fff
    style C2 fill:#15803d,stroke:#22c55e,stroke-width:2px,color:#fff
    style C3 fill:#15803d,stroke:#22c55e,stroke-width:2px,color:#fff
    style D fill:#7c2d12,stroke:#ea580c,stroke-width:3px,color:#fff
```

**Características de la arquitectura:**

| Aspecto | Descripción |
|---------|-------------|
| ✅ **Sin ciclos** | Dependencias directas hacia capas inferiores |
| 📦 **Independencia** | Extractores/analizadores reutilizables |
| 🎯 **Orquestación clara** | `desktop-app` coordina todas las capas |
| 🔧 **Base estable** | `common` proporciona servicios transversales |
| 📈 **Separación visual** | Capas Servicios y Procesadores bien diferenciadas |

#### 6.2.3. Flujos entrada-salida por módulo

| Módulo | Entrada | Salida | Dependencias |
|--------|---------|--------|--------------|
| `common` | — | Utilidades, configuración | — |
| `authenticator` | Solicitud sesión, URL callback | `AuthenticatedUser`, tokens | `common` |
| `model` | — | Clases modelo (`Statement`, `Transaction`) | `common` |
| `statement-text-extractor` | Ruta PDF | Texto transacciones normalizado | `common`, `model` |
| `statement-analyzer` | Texto transacciones | Instancias `Statement` | `common`, `model` |
| `java-model-extractor` | Ruta código Java | Instancias `Statement` | `common`, `model` |
| `model-validator` | 2× instancias modelo | Reporte diferencias | `common`, `model` |
| `desktop-app` | Acciones usuario | UI actualizada, ficheros | Todos menos sí mismo |
| `crud` | Código Java, composiciones | Tipos, objetos y resultados | `model` |

### 6.3. Modelo de datos y flujos de información

#### 6.3.1. Entidades principales

El modelo de dominio en CRUD2GUI opera en dos niveles:

**Nivel 1: `Statement` (Enunciado como texto)**
- **Concepto:** Representa el enunciado de una práctica como un **texto narrativo**. Es la especificación en lenguaje natural de lo que el estudiante debe implementar, extraída de un PDF o documento.

- **Atributos:** 
  - Texto completo del enunciado (párrafos con requisitos)
  - Origen (ruta del PDF)
  - Metadatos de filtrado (secciones incluidas/excluidas)
  - Fecha de procesamiento

- **Responsabilidad:** Almacenar el enunciado en forma legible antes de pasarlo al analizador LLM. Facilita la comparación entre la especificación textual y la implementación.

---

**Nivel 2: `ProjectModel` (Modelo de clases estructurado en JSON)**

`ProjectModel` es la representación común del modelo de clases, tanto si se infiere del enunciado con un LLM como si se extrae de los fuentes Java. Su formato de intercambio se define en [project-model-v1.schema.json](../modules/model/src/main/resources/com/crud2gui/model/project-model-v1.schema.json), un recurso del módulo `model` escrito según la especificación **JSON Schema Draft 7**. Este contrato permite que el analizador, el extractor, el visor y el comparador trabajen con la misma estructura aunque los datos procedan de procesos distintos.

**Ejemplo mínimo conforme al esquema (sin tipos ni relaciones):**

```json
{
  "schemaVersion": "1.0",
  "expectedManagerId": null,
  "source": {
    "root": null,
    "generatedAt": null,
    "filesParsed": 0,
    "warnings": []
  },
  "types": [],
  "relations": [],
  "analysis": null
}
```

**Componentes de `ProjectModel`:**

| Componente | Responsabilidad |
|------------|-----------------|
| **schemaVersion** | Identifica la versión del formato. Este esquema solo acepta la cadena `"1.0"`. |
| **types[]** | Declaraciones de clases, interfaces, enumeraciones, `record` y tipos de anotación. Incluye sus miembros, su visibilidad y, si están disponibles, el Javadoc y la ubicación en el código. |
| **relations[]** | Relaciones de herencia, realización, composición, agregación o asociación. Cada vínculo identifica el origen y el destino y registra la confianza, así como la multiplicidad y la evidencia cuando están disponibles. |
| **expectedManagerId** | Identificador simple de la clase gestora designada en el enunciado; `null` si no se puede establecer una designación explícita e inequívoca. |
| **analysis** | Resultados del análisis del código: gestora seleccionada, candidatas alternativas, puntos de entrada y si la selección fue manual. Puede ser `null`. |
| **source** | Metadatos de procedencia: ruta de origen y fecha de generación cuando están disponibles, número de ficheros y avisos. |

**Estructura de las clases del metamodelo.** `ProjectModel` agrupa los tipos, las relaciones, los datos de procedencia y los resultados del análisis. Cada `TypeInfo` contiene sus miembros y utiliza `TypeRef` para describir referencias a tipos, incluidos genéricos y arrays. Las relaciones conectan tipos mediante sus identificadores; no guardan referencias directas a los objetos `TypeInfo`.

```mermaid
classDiagram
    direction TB

    class ProjectModel {
        String schemaVersion
        String expectedManagerId
    }
    class SourceInfo
    class TypeInfo
    class FieldInfo
    class ConstructorInfo
    class MethodInfo
    class ParameterInfo
    class EnumConstantInfo
    class TypeRef
    class Relation
    class Evidence
    class Analysis
    class ManagerCandidate
    class AnnotationInfo
    class JavadocInfo
    class Location
    class TypeKind {
        <<enumeration>>
    }
    class RelationKind {
        <<enumeration>>
    }
    class Visibility {
        <<enumeration>>
    }
    class Modifier {
        <<enumeration>>
    }
    class Confidence {
        <<enumeration>>
    }
    class ModelIO {
        <<utility>>
    }
    class ProjectModelSchema {
        <<utility>>
    }

    ProjectModel "1" --> "0..1" SourceInfo : source
    ProjectModel "1" --> "0..*" TypeInfo : types
    ProjectModel "1" --> "0..*" Relation : relations
    ProjectModel "1" --> "0..1" Analysis : analysis

    TypeInfo "1" --> "0..*" FieldInfo : fields
    TypeInfo "1" --> "0..*" ConstructorInfo : constructors
    TypeInfo "1" --> "0..*" MethodInfo : methods
    TypeInfo "1" --> "0..*" EnumConstantInfo : enumConstants
    TypeInfo --> TypeKind : kind
    TypeInfo --> Visibility : visibility
    TypeInfo --> Modifier : modifiers
    TypeInfo --> TypeRef : superclass / interfaces
    TypeInfo --> AnnotationInfo : annotations
    TypeInfo --> JavadocInfo : javadoc
    TypeInfo --> Location : location

    FieldInfo --> TypeRef : type
    FieldInfo --> Visibility : visibility
    FieldInfo --> Modifier : modifiers
    FieldInfo --> AnnotationInfo : annotations
    FieldInfo --> JavadocInfo : javadoc
    FieldInfo --> Location : location
    ConstructorInfo --> ParameterInfo : parameters
    ConstructorInfo --> TypeRef : thrown
    ConstructorInfo --> AnnotationInfo : annotations
    ConstructorInfo --> JavadocInfo : javadoc
    ConstructorInfo --> Location : location
    MethodInfo --> TypeRef : returnType / thrown
    MethodInfo --> ParameterInfo : parameters
    MethodInfo --> Visibility : visibility
    MethodInfo --> Modifier : modifiers
    MethodInfo --> AnnotationInfo : annotations
    MethodInfo --> JavadocInfo : javadoc
    MethodInfo --> Location : location
    ParameterInfo --> TypeRef : type
    EnumConstantInfo --> JavadocInfo : javadoc
    TypeRef --> TypeRef : arguments

    Relation --> RelationKind : kind
    Relation --> Confidence : confidence
    Relation --> Evidence : evidence
    Relation ..> TypeInfo : from / to (identificadores)

    Analysis --> ManagerCandidate : managerClass / alternatives
    Analysis ..> TypeInfo : entryPoints (identificadores)
    ManagerCandidate --> Confidence : confidence
    ManagerCandidate ..> TypeInfo : id
    TypeRef ..> TypeInfo : qualifiedName si es tipo del proyecto

    ModelIO ..> ProjectModel : lee / escribe
    ModelIO ..> ProjectModelSchema : valida el JSON
```

*Clases de datos del módulo `model` y principales relaciones entre ellas.*

Las flechas continuas representan componentes incluidos en el modelo; las discontinuas indican referencias mediante identificadores o nombres, no asociaciones directas entre objetos. `ModelIO` y `ProjectModelSchema` son utilidades del módulo para serializar, deserializar y validar el contrato JSON; no son datos contenidos en `ProjectModel`.

**Reglas del formato.** Las seis claves de la raíz deben estar presentes, aunque algunas admitan `null`. El esquema rechaza claves no declaradas en la raíz y en los objetos de estructura fija. También restringe valores como la visibilidad (`PUBLIC`, `PROTECTED`, `PACKAGE` o `PRIVATE`) y la confianza (`HIGH`, `MEDIUM` o `LOW`). Las definiciones reutilizables evitan describir el mismo dato varias veces: por ejemplo, `TypeRef` se emplea en atributos, parámetros y retornos, y admite argumentos genéricos anidados y dimensiones de arrays. Así, `List<Libro>` conserva por separado el tipo de la colección y la referencia a `Libro`.

**Modificadores capturados en el metamodelo.** El enum `Modifier` registra propiedades de tipos y miembros que afectan a la validación y visualización:
- **ABSTRACT**: Tipos y métodos abstractos. Se ignora en comparaciones de validación (una clase abstracta en el enunciado puede implementarse como concreta en la solución). Se visualiza en el diagrama UML.
- **STATIC**: Miembros estáticos. Afecta a la validación: métodos estáticos no se consideran instanciables.
- **FINAL**: Tipos y miembros no heredables ni sobrescribibles. Se extrae pero no afecta actualmente a validación o visualización.

Otros modificadores (synchronized, native, transient, volatile, default) no se utilizan en la extracción, validación ni visualización actual, por lo que se omiten del metamodelo para mantenerlo enfocado en las decisiones arquitectónicas del CRUD. Aunque Java 8+ permite métodos con implementación en interfaces (default methods), esta característica no es necesaria para analizar la estructura de las clases del modelo: la comparación de métodos en `model-validator` se basa en la firma (nombre, visibilidad, parámetros, retorno) y los modificadores que afectan instanciabilidad (ABSTRACT, STATIC), no en si un método tiene implementación por defecto.


**Uso y alcance de la validación.** En el flujo docente de inferencia, la aplicación incorpora el esquema al *prompt* para indicar al LLM qué formato debe devolver. Al recibir la respuesta, `ProjectModelSchema` comprueba el JSON antes de que `ModelIO` lo convierta en un objeto Java. Esta comprobación detecta errores de formato, pero no determina si el modelo satisface el enunciado. Por ejemplo, el esquema exige que `from` y `to` sean cadenas no vacías, pero no comprueba que esos identificadores aparezcan en `types`. De igual modo, el ejemplo vacío anterior cumple el esquema, pero eso no lo convierte en una solución válida para una práctica. La comparación con el modelo de referencia es responsabilidad de `model-validator` (véase el apartado 7.4).

**Representación de la clase gestora.** La gestora se representa como un tipo de `types`, con sus atributos, métodos y relaciones. Lo que cambia según el origen del modelo es cómo se señala ese papel:

- **Modelo inferido del enunciado:** `expectedManagerId` referencia el identificador de la clase a la que el texto atribuye explícitamente la coordinación. El LLM no debe asignar este papel solo por el nombre de una clase. Si la designación es ambigua, el identificador queda en `null` y se registra un aviso.
- **Modelo extraído del código:** `analysis.managerClass` guarda el identificador Java de la clase seleccionada (`id`, cualificado con el paquete cuando existe), su puntuación (`score`), su nivel de confianza (`confidence`) y los motivos (`reasons`). `analysis.alternatives` recoge las demás candidatas, `entryPoints` registra las clases con `main` y `manualOverride` indica si la elección se fijó manualmente.

Esta separación permite distinguir la gestora **esperada** según el enunciado de la gestora **detectada** en la solución Java. El visor de diagramas resalta la clase identificada y la usa como referencia para organizar el diagrama.

---

**Flujo de transformación:**

```
  PDF / Documento
      ↓
  StatementExtractor (extrae texto)
      ↓
  Statement (texto narrativo del enunciado)
      ↓
  StatementAnalyzer (invoca LLM)
      ↓
  LLM genera JSON con estructura de clases
      ↓
  ProjectModel (JSON validado contra schema)
      ↓
  Desktop-app: presenta en interfaz gráfica y diagrama
```

---

**Comparación de modelos:**

Cuando se cargan dos modelos (ej: desde PDF y desde código Java), el `model-validator` los compara a nivel de `types`, `fields`, `methods` y `relations`, generando un reporte de divergencias.

#### 6.3.2. Flujos de información por caso de uso

**Flujo 1: Cargar desde PDF (extracto bancario)**

```
Usuario selecciona PDF
        ↓
desktop-app → statement-text-extractor
        ↓
Extrae texto de transacciones
        ↓
desktop-app → statement-analyzer (LLM)
        ↓
Genera instancias Statement/Transaction
        ↓
desktop-app almacena en contexto
        ↓
GUI presenta extrato con transacciones visuales
```

**Flujo 2: Cargar desde código Java**

```
Usuario selecciona archivo .java o .class
        ↓
desktop-app → java-model-extractor
        ↓
Parsea estructura de clases/atributos
        ↓
Genera instancias Statement (atributos como Transactions)
        ↓
desktop-app almacena en contexto
        ↓
GUI presenta modelo extraído
```

**Flujo 3: Validar/Comparar modelos**

```
Usuario solicita validación
        ↓
desktop-app carga modelos en contexto (ej: PDF + código)
        ↓
desktop-app → model-validator
        ↓
Compara estructura y contenido
        ↓
Genera reporte de divergencias
        ↓
GUI presenta reporte visual
```

#### 6.3.3. Ciclo de vida de datos en sesión

1. **Autenticación:** Usuario inicia sesión → `authenticator` obtiene `AuthenticatedUser`
2. **Contexto de trabajo:** `desktop-app` crea/recupera contexto persistente del usuario
3. **Cargas:** Usuario aporta recursos (PDF, código) → módulos extractores generan modelos
4. **Transformación:** Analizadores (LLM o estáticos) generan instancias del modelo
5. **Persistencia:** Modelos se almacenan en contexto (fichero JSON o caché)
6. **Comparación:** Validador compara modelos cargados
7. **Visualización:** GUI presenta resultados
8. **Cierre:** Contexto se persiste; sesión se cierra

#### 6.3.4. Serialización y persistencia

- **Formato:** JSON (utilizado por `statement-analyzer` al parsear respuesta de LLM)
- **Almacenamiento:** Contexto de trabajo se persiste en fichero local (ruta configurable)
- **Secretos:** No se almacenan tokens ni credenciales en contexto persistente
- **Acceso:** Solo el usuario autenticado puede acceder a su contexto (identificación por `AuthenticatedUser`)

### 6.4. Diseño de la interfaz

*Pendiente de desarrollar.*

### 6.5. Diseño del sistema de autenticación

#### 6.5.1. Proveedor de identidad y separación de responsabilidades

CRUD2GUI utiliza Microsoft Entra ID como proveedor externo de identidad. La autenticación se integra mediante Microsoft Authentication Library for Java (MSAL4J), que permite ejecutar el flujo de acceso sin implementar un servicio propio de contraseñas. Esta elección permite delegar la identificación de los usuarios en una plataforma especializada y utilizar los roles de aplicación para diferenciar los perfiles de alumno y docente.

La solución distingue entre **autenticación**, que establece la identidad del usuario, y **autorización**, que determina las funcionalidades a las que puede acceder. La obtención de una identidad no implica por sí sola el acceso a un panel: la aplicación comprueba los roles recibidos antes de seleccionar el área de trabajo.

El módulo Maven `authenticator` encapsula la configuración, la comunicación con Entra ID y la obtención de la identidad. No depende directamente de JavaFX. El módulo `desktop-app` presenta el acceso, comunica los estados de espera y error y decide qué panel mostrar. La presentación de la URL de autorización se proporciona al autenticador mediante una acción, de modo que el servicio no necesita conocer los controles gráficos utilizados.

#### 6.5.2. Flujo de acceso para un cliente público de escritorio

La aplicación se configura como un **cliente público**, ya que un ejecutable distribuido a los usuarios no puede custodiar de forma confidencial un secreto de cliente. Por este motivo, el acceso no utiliza un `client secret` ni requiere almacenar contraseñas de usuario en los ficheros de configuración de CRUD2GUI.

El flujo interactivo utiliza un código de autorización con PKCE (*Proof Key for Code Exchange*), gestionado por MSAL4J, y los ámbitos de identidad de OpenID Connect. PKCE vincula el código de autorización con la solicitud que lo originó, reduciendo el riesgo de que un código interceptado pueda canjearse desde otro cliente. El retorno se realiza mediante una dirección HTTP de loopback, cuyo valor predeterminado es `http://localhost`; este callback pertenece al equipo local y no es un servidor remoto de CRUD2GUI.

En este contexto, «callback local» no se refiere a una función de Java, sino a una dirección HTTP de retorno que apunta al propio equipo. Durante el inicio de sesión, MSAL4J espera localmente esa redirección; después de autenticar al usuario, el navegador vuelve a `localhost` con un código de autorización temporal. MSAL4J recibe ese código y lo intercambia con Entra ID por los tokens. Por tanto, no es necesario publicar un servidor de CRUD2GUI en Internet: el retorno se gestiona en el equipo donde se ejecuta la aplicación.

La secuencia de acceso es la siguiente:

1. El usuario solicita iniciar sesión desde la pantalla de acceso.
2. El autenticador inicia la operación interactiva y entrega la URL de autorización a la interfaz.
3. Según `AZURE_AUTH_BROWSER`, la aplicación presenta la página de Microsoft en un `WebView` JavaFX integrado (`webview`) o la abre en el navegador predeterminado del sistema (`system`). Las credenciales se introducen en la página de Microsoft, no en un formulario propio de CRUD2GUI.
4. Tras la interacción con el proveedor, el flujo retorna al callback local y MSAL4J completa la adquisición de tokens.
5. El autenticador transforma los datos de identidad del ID token en un objeto `AuthenticatedUser`, que contiene la identidad y los roles, sin entregar el token a los paneles.
6. La aplicación comprueba el perfil y abre el panel correspondiente o, si existe un contexto de trabajo guardado, permite conservarlo o reiniciarlo antes de continuar.

La ejecución es asíncrona para mantener operativa la interfaz mientras se realiza el acceso. Los resultados se trasladan al hilo de JavaFX antes de modificar los controles.

#### 6.5.3. Perfiles de acceso y sesión

Los perfiles se representan mediante los roles de aplicación `alumno` y `docente`. Su definición y asignación corresponden a la configuración de Entra ID; no se deducen del nombre ni de la dirección de correo del usuario. Si una cuenta dispone de ambos roles, la implementación actual prioriza el panel docente. Una cuenta sin ninguno de los roles reconocidos no da lugar a la apertura de estos paneles.

La identidad permite asociar el contexto de trabajo al usuario autenticado. Este contexto conserva referencias a los ficheros utilizados en las distintas etapas y debe distinguirse de la sesión de autenticación y de la caché de tokens. Mantener un contexto guardado no sustituye un nuevo inicio de sesión.

El cierre de sesión contempla dos operaciones: retirar las cuentas de la caché MSAL en memoria y solicitar el cierre de la sesión web en Microsoft. Si no se puede confirmar el cierre remoto, la aplicación vuelve a la pantalla de acceso y presenta una advertencia, sin afirmar que la sesión de Microsoft haya finalizado correctamente.

#### 6.5.4. Alcance y limitaciones de seguridad

La presentación del navegador durante el acceso se realiza en dos modos configurable (ver sección 7.6.3.1):

- **Modo `webview`**: Integra la página de Microsoft en una ventana embebida dentro de CRUD2GUI. Ofrece una experiencia unificada pero puede tener limitaciones con características de seguridad avanzadas (SSO, MFA, acceso condicional) dependiendo de las capacidades del `WebView` en el entorno de ejecución.

- **Modo `system`**: Abre la página de Microsoft en el navegador predeterminado del sistema operativo. Ofrece mejor compatibilidad con SSO, MFA y políticas de acceso condicional, pero requiere que el usuario cambie de aplicación y no permite confirmar remotamente que el cierre de sesión en Microsoft se completó.

El modo se selecciona con `AZURE_AUTH_BROWSER` (`webview` o `system`) y, si no se configura, se usa `webview`. Ambos modos deben validarse con las políticas del tenant de despliegue antes de usar CRUD2GUI en un entorno institucional.

La selección del panel por roles se realiza en el cliente de escritorio. No debe interpretarse como una autorización independiente aplicada por un servidor. Si se incorporan servicios remotos protegidos, estos deberán verificar los tokens y los permisos correspondientes en su propia frontera de acceso.

#### 6.5.5. Posible integración con la identidad institucional de la UNED

Durante el uso de una cuenta institucional de la UNED se ha observado el acceso al portal de cuenta de Microsoft, `myaccount.microsoft.com`. Esta observación evidencia la presencia de dicha cuenta en el entorno de identidad organizacional de Microsoft Entra ID. No permite, por sí sola, determinar el mecanismo de autenticación de todos los servicios de la universidad ni descartar la existencia de otros sistemas de identidad o de federación.

La utilización de Entra ID y MSAL4J en CRUD2GUI proporciona una base tecnológica alineada con ese entorno. No obstante, la compatibilidad tecnológica no equivale a una integración institucional ya realizada. La configuración actual utiliza un registro de aplicación y un tenant propios del entorno de desarrollo; no se ha verificado el acceso desde CRUD2GUI con identidades de la UNED.

Una posible integración requeriría registrar la aplicación en el tenant institucional o autorizar una aplicación configurada para admitir cuentas de otras organizaciones, según el modelo y las políticas que la universidad permita. Cambiar únicamente `AZURE_TENANT_ID` no garantiza el acceso: también deben ser coherentes el registro de aplicación, los tipos de cuenta admitidos, la URI de retorno y los permisos y consentimientos exigidos.

Además, sería necesario verificar las políticas institucionales de autenticación multifactor y acceso condicional. En particular, debería evaluarse la compatibilidad del `WebView` integrado y la conveniencia de utilizar el navegador del sistema para el acceso institucional.

La autenticación con una cuenta universitaria tampoco asignaría automáticamente los roles `alumno` o `docente` definidos por CRUD2GUI. Su asignación o su correspondencia con información institucional requeriría un acuerdo de configuración y autorización específico. Por tanto, la vinculación con la identidad de la UNED se plantea como una posibilidad de evolución, pendiente de autorización, configuración y validación institucional, y no como una funcionalidad actualmente acreditada.

## 7. Implementación

### 7.1. Tecnologías y entorno de desarrollo

#### 7.1.1. Gestión de configuración y variables de entorno

CRUD2GUI implementa un sistema centralizado de gestión de variables de entorno mediante la clase `DotEnv` (en el módulo `common`), que proporciona una **cascada de precedencia clara** para resolver configuración desde múltiples fuentes.

**Motivación:**

Separar configuración de código fuente es un patrón esencial para aplicaciones empresariales:
- Permitir distintas configuraciones en desarrollo, testing y producción sin recompilación
- Proteger secretos (claves API, credenciales) evitando versionarlos en Git
- Facilitar despliegues en diferentes entornos (máquinas locales, CI/CD, servidores)
- Permitir que cada desarrollador personalice su entorno sin afectar a otros

**Cascada de precedencia (orden de resolución):**

Cuando se consulta una variable (por ejemplo, `DotEnv.getStringVar("GEMINI_API_KEY", defaultValue)`), las fuentes se consideran en este orden efectivo, de mayor a menor prioridad:

1. **Variables de entorno del S.O.** (máxima prioridad)
   ```bash
   export GEMINI_API_KEY=xyz123
   ```

2. **Propiedades Java (`-D`)**
   ```bash
   java -DGEMINI_API_KEY=xyz123 App
   ```

3. **Fichero `.env.private`** (local y no versionado; prevalece sobre el público si repite una clave)
   ```bash
   GEMINI_API_KEY=valor-local
   GROQ_API_KEY=valor-local
   ```

4. **Fichero `.env.public`** (configuración pública, normalmente versionada)
   ```bash
   FILTER_STATEMENT_TEXT=true
   AZURE_AUTH_BROWSER=webview
   ```

5. **Valor por defecto en código** (mínima prioridad)
   ```java
   DotEnv.getStringVar("AZURE_REDIRECT_URI", "http://localhost:8080/callback")
   ```

Aunque la prioridad efectiva de `.env.private` es mayor, `DotEnv` carga primero `.env.public` y luego `.env.private`; por eso las claves privadas sobrescriben las públicas repetidas. Las variables del sistema y las propiedades Java nulas, vacías o compuestas solo por espacios se omiten. Si el valor resultante de los ficheros está vacío, se utiliza el valor predeterminado. Por tanto, una clave vacía en `.env.private` que también exista en `.env.public` sobrescribe ese valor público y hace que se aplique el predeterminado; no se recupera el valor público. Los valores encontrados en los ficheros .env se devuelven sin espacios exteriores; el valor predeterminado se devuelve tal como se proporciona.

Para `getBooleanVar`, se aplica la misma precedencia. Si ninguna fuente aporta un valor no vacío, se devuelve el predeterminado; si lo hay, únicamente `true` (sin distinguir mayúsculas) se interpreta como verdadero y cualquier otro valor no vacío como falso.

**Estructura de ficheros:**

```
crud2gui/
├── .env.public        ← Versionar en Git (configuración pública)
├── .env.private       ← No versionar (secretos locales, en .gitignore)
└── [resto del proyecto]
```

**Contenido de `.env.public` (ejemplo):**

```bash
# Configuración pública. Se versiona en Git.
FILTER_STATEMENT_TEXT=true
STATEMENT_FILTER_CONFIG_PATH=modules/statement-text-extractor/config/statement-filter-rules.json
STATEMENT_ANALYZER_GEMINI_MODEL=gemini-3.5-flash-lite
AZURE_CLIENT_ID=cb1ed692-ecef-4a08-b47a-c5292b8b7f86
AZURE_TENANT_ID=crud2gui.onmicrosoft.com
AZURE_AUTH_BROWSER=webview
DOTENV_DEBUG=false
```

**Contenido de `.env.private` (ejemplo):**

```bash
# Secretos privados. No se versiona (en .gitignore).
GEMINI_API_KEY=
GROQ_API_KEY=
```

**Métodos principales de DotEnv:**

| Método | Uso |
|--------|-----|
| `getStringVar(clave, defaultValue)` | Lee variable de texto, aplicando cascada de precedencia |
| `getBooleanVar(clave, defaultValue)` | Lee variable booleana (true/false) |
| `load(Path...)` | Carga y combina múltiples ficheros `.env` |
| `loadDefaultsIn(dir)` | Carga `.env.public` y `.env.private` de un directorio |
| `loadProjectDefaults()` | Auto-detecta directorio del proyecto y carga su configuración |

**Resolución automática del directorio base:**

La clase `DotEnv.resolveProjectDefaultsDir()` detecta automáticamente dónde están los ficheros `.env`:

1. Buscar en recursos empaquetados (si se está ejecutando desde JAR)
2. Ascender desde `user.dir` buscando `.env.public`
3. Detectar raíz de proyecto Maven (presencia de `pom.xml` + carpeta `modules/`)
4. Fallback al directorio actual

Esto permite ejecutar la aplicación desde cualquier ubicación del árbol de directorios del proyecto sin especificar manualmente la ruta a los ficheros de configuración.

**Modo debug (`DOTENV_DEBUG`):**

Cuando se configura `DOTENV_DEBUG=true` (en cualquier fuente), se activan logs de diagnóstico que muestran dónde se resolvió cada variable:

```
[DotEnv] [DEBUG] Clave 'GEMINI_API_KEY' encontrada en variable de entorno del S.O. Valor: '<redacted>'
[DotEnv] [DEBUG] Consultando ficheros de entorno en directorio base: /home/user/crud2gui
[DotEnv] [DEBUG]   -> Buscando public: /home/user/crud2gui/.env.public (Existe: true)
[DotEnv] [DEBUG]   -> Buscando private: /home/user/crud2gui/.env.private (Existe: true)
[DotEnv] [DEBUG] Clave 'FILTER_STATEMENT_TEXT' encontrada con éxito. Valor: 'true'
```

Obsérvese que valores sensibles (que contienen `KEY`, `TOKEN`, `SECRET`, `PASSWORD`, `CREDENTIAL` o `PRIVATE` en su nombre) se redactan automáticamente como `<redacted>` en logs, protegiendo información sensible.

**Variables principales configurables:**

| Variable | Fichero | Tipo | Propósito |
|----------|---------|------|-----------|
| `FILTER_STATEMENT_TEXT` | `.env.public` | boolean | Activar/desactivar filtrado de enunciados |
| `STATEMENT_ANALYZER_GEMINI_MODEL` | `.env.public` | string | Modelo Gemini a usar en análisis |
| `AZURE_CLIENT_ID` | `.env.public` | UUID | ID de aplicación registrada en Entra ID |
| `AZURE_TENANT_ID` | `.env.public` | string | Dominio del tenant Entra ID |
| `AZURE_AUTH_BROWSER` | `.env.public` | enum | `webview` (embebido) o `system` (navegador del S.O.) |
| `AZURE_SCOPES` | `.env.public` | string | Ámbitos OAuth solicitados (default: `openid profile email`) |
| `GEMINI_API_KEY` | `.env.private` | string | Clave API de Gemini (secreto) |
| `GROQ_API_KEY` | `.env.private` | string | Clave API de Groq (secreto) |
| `DOTENV_DEBUG` | `.env.public` | boolean | Activar logs de diagnóstico de DotEnv |

**Parametrización: opciones para personalizar configuración:**

**Opción 1: Variables de entorno del S.O.** (máxima prioridad)

```bash
export GEMINI_API_KEY="production-key"
export DOTENV_DEBUG=true
java -jar app.jar
```

Ideal para CI/CD, overrides en máquinas de producción, y tests.

**Opción 2: Propiedades Java (`-D`)** (prioridad inferior a variables de entorno y superior a ficheros `.env`)

```bash
java -DGEMINI_API_KEY=production-key -DDOTENV_DEBUG=false -jar app.jar
```

Las opciones `-D` se pasan a la JVM al iniciar la aplicación, antes de `-jar` o del nombre de la clase principal. No son argumentos de `main(String[] args)`: si se escriben después del JAR o de la clase, se reciben en `args` y `System.getProperty()` no las encuentra. En una configuración de lanzamiento de un IDE se introducen como argumentos de la máquina virtual (por ejemplo, `vmArgs` en VS Code), no como argumentos del programa.

Útil cuando se necesita configurar varias propiedades de la JVM desde la línea de comandos.

**Opción 3: Fichero `.env.private`** (local, no versionado)

```bash
# .env.private (no se versionará)
GEMINI_API_KEY=local-dev-key
GROQ_API_KEY=local-dev-key
```

Ideal para desarrollo local: cada desarrollador configura sus propios secretos sin afectar a otros.

**Opción 4: Fichero `.env.public`** (compartido por equipo, versionado)

```bash
# .env.public (se versionará en Git)
FILTER_STATEMENT_TEXT=true
AZURE_CLIENT_ID=cb1ed692-ecef-4a08-b47a-c5292b8b7f86
```

Ideal para configuración compartida por el equipo (IDs públicas, rutas, flags de comportamiento).

**Formato de ficheros `.env`:**

Los ficheros `.env` siguen este formato:

```bash
# Comentarios (comenzan con #; se ignoran)

# Variables simples
KEY=valor

# Se recortan los espacios exteriores del valor
KEY = valor

# Solo se ignoran comentarios en líneas completas
# El texto después de un valor no se elimina como comentario inline
KEY_WITH_SUFFIX=valor # este texto forma parte del valor

# Comillas se elimina el primer y último carácter (preservan espacios)
CONFIG_PATH="/path/with spaces/file.json"

# Compatible con shell: prefix export
export KEY=valor
```

**Uso en el código:**

Ejemplos de lectura de variables en módulos de CRUD2GUI:

```java
// En AuthenticatorConfig.java
String clientId = DotEnv.getStringVar("AZURE_CLIENT_ID", "");
String tenantId = DotEnv.getStringVar("AZURE_TENANT_ID", "");

// En GeminiClient.java
String key = DotEnv.getStringVar("GEMINI_API_KEY", null);
if (key == null) {
    throw new RuntimeException("GEMINI_API_KEY no configurada");
}

// En Main.java (statement-text-extractor)
boolean filterEnabled = DotEnv.getBooleanVar("FILTER_STATEMENT_TEXT", true);
String configPath = DotEnv.getStringVar("STATEMENT_FILTER_CONFIG_PATH", "default.json");
```

**Conclusión:**

El sistema `DotEnv` proporciona una solución robusta y flexible para gestión de configuración, permitiendo que desarrolladores, testers y operadores personalicen el comportamiento de CRUD2GUI sin modificar código fuente, manteniendo secretos protegidos y siguiendo mejores prácticas de twelve-factor methodology.

### 7.2. Extracción del modelo desde el código fuente Java

El módulo `java-model-extractor` transforma una carpeta con los fuentes de una solución Java en un `ProjectModel`, la misma estructura de datos que se utiliza para representar el modelo de referencia obtenido del enunciado (véase el apartado 6.3.1). La extracción se realiza mediante **análisis estático**: no necesita compilar ni ejecutar la solución y no consulta al LLM. La comparación con el enunciado se realiza posteriormente, en el módulo `model-validator`.

Para interpretar el código se utiliza **JavaParser**, una biblioteca de análisis sintáctico de Java incorporada mediante la dependencia Maven `com.github.javaparser:javaparser-core`. Un *parser* o analizador sintáctico reconoce la estructura del código según la gramática del lenguaje y la representa mediante objetos que pueden recorrerse y consultarse. El nombre de paquete `com.github.javaparser` pertenece a la biblioteca y fue elegido por sus autores; su uso no implica conectarse a GitHub ni enviar los fuentes a un servicio remoto.

JavaParser construye un **árbol de sintaxis abstracta**, denominado **AST** por sus siglas en inglés (*Abstract Syntax Tree*). Este árbol representa elementos como clases, atributos, métodos, sentencias y expresiones, y las relaciones de contención entre ellos. A diferencia de buscar palabras o patrones en el texto, permite distinguir una declaración de atributo de una variable local, o una llamada a un método de su declaración. Aunque los nodos pueden conservar ubicaciones y comentarios, el objetivo del árbol es representar la estructura del programa, no reproducir su presentación textual.

Un AST es un representación de la estructura de un programas. Permite trabajar con la estructura del código en lugar de tratarlo como texto. Por ejemplo:

Identificar clases, atributos, métodos y sus tipos.
Distinguir una declaración de una llamada a un método.
Recorrer las relaciones de contención entre elementos.
Analizar o transformar código sin ejecutarlo.

En CRUD2GUI, se utiliza para extraer información del código Java y construir el ProjectModel. Cada lenguaje necesita un analizador que conozca su sintaxis, y la estructura concreta de sus nodos depende del lenguaje y de la herramienta utilizada. **JavaParser es una biblioteca específica para analizar código Java**, mientras que el AST es la representación que esta biblioteca genera a partir de ese código.

En CRUD2GUI, la relación entre ambos es, por tanto: **fichero fuente Java → JavaParser → AST → extracción de información → `ProjectModel`**. Por ejemplo, al analizar una clase con un atributo y un método, JavaParser crea nodos para sus declaraciones; el extractor consulta esos nodos para incorporar los datos relevantes al modelo. El apartado 7.2.1 muestra un ejemplo concreto de código y su árbol simplificado.

El AST no debe confundirse con `ProjectModel`: el primero es la representación sintáctica que proporciona JavaParser; el segundo es el modelo de clases de CRUD2GUI, que selecciona información del AST, incorpora las relaciones derivadas y se intercambia en JSON. JavaParser no ejecuta el código, no es un LLM y no sustituye al compilador ni verifica por sí solo la corrección funcional de la solución.

**El papel de `ProjectParser`: coordinación del análisis del proyecto**

`ProjectParser` recibe una carpeta con código Java y devuelve un modelo que describe su estructura. Actúa como coordinador: reparte el trabajo entre las clases especializadas y reúne sus resultados, en lugar de realizar por sí mismo todas las operaciones de extracción.

Por ejemplo, si la carpeta contiene `Persona.java`, `Asignatura.java` y `Escuela.java`, el proceso que coordina es el siguiente:

1. **Localizar los fuentes.** Solicita a `FolderScanner` los archivos `.java` de la carpeta y sus subcarpetas.
2. **Obtener los AST.** Utiliza JavaParser para analizar cada archivo y representar su estructura sintáctica.
3. **Registrar los tipos.** Construye un `TypeIndex` con los tipos encontrados, antes de extraer sus miembros y resolver sus referencias.
4. **Extraer los detalles.** Prepara el contexto de cada fichero y encarga a `FileTypeExtractor` obtener atributos, constructores, métodos y demás información de los tipos. `TypeResolver` ayuda a identificar las referencias a otros tipos.
5. **Analizar las relaciones y la gestora.** Invoca a `RelationAnalyzer` y `ManagerDetector` para completar la información del modelo.
6. **Reunir el resultado.** Construye y devuelve un `ProjectModel` con los tipos, las relaciones, el análisis de la gestora y los datos de procedencia y avisos.

La distinción entre la biblioteca y el coordinador es la siguiente:

| Componente | Responsabilidad |
|------------|-----------------|
| JavaParser | Analizar la sintaxis de cada archivo y producir un AST. |
| `ProjectParser` | Coordinar el análisis del proyecto completo y construir su `ProjectModel`. |

`ProjectParser` no ejecuta la solución ni guarda el JSON: devuelve un objeto Java. La serialización y la validación contra el esquema corresponden a una fase posterior, descrita en el apartado 7.2.4.

#### 7.2.1. Localización, lectura e indexación de los tipos

`FolderScanner` recorre de forma recursiva la carpeta seleccionada y localiza los ficheros `.java`, sin exigir una estructura como `src/main/java`. El paquete se obtiene de la declaración `package` de cada fichero, no de su ruta. Se excluyen los directorios ocultos, las carpetas de salida o dependencias configuradas —como `target` y `build`— y los ficheros `module-info.java` y `package-info.java`.

**Ejemplo de código y AST.** Considérese la siguiente clase:

```java
class Persona {
    private String nombre;

    public String getNombre() {
        return nombre;
    }
}
```

JavaParser permite consultar la clase `Persona`, su atributo privado `nombre` de tipo `String` y su método público `getNombre`, sin parámetros y con retorno `String`. También representa el cuerpo del método y su sentencia `return`. Un esquema simplificado del AST es:

```text
CompilationUnit
└── ClassOrInterfaceDeclaration: Persona
    ├── FieldDeclaration: private
    │   └── VariableDeclarator: nombre
    │       └── ClassOrInterfaceType: String
    └── MethodDeclaration: public getNombre()
        ├── ClassOrInterfaceType: String (retorno)
        └── BlockStmt
            └── ReturnStmt
                └── NameExpr: nombre
```

El esquema omite nodos y propiedades auxiliares. `CompilationUnit` representa la unidad de compilación del fichero; `ClassOrInterfaceDeclaration`, una clase o interfaz; `FieldDeclaration`, una declaración de atributos; y `VariableDeclarator`, cada variable de esa declaración. `MethodDeclaration` representa un método y `ReturnStmt`, una sentencia de retorno. Todos ellos derivan de `Node`; interfaces como `NodeWithAnnotations`, `NodeWithJavadoc` y `NodeWithModifiers` ofrecen acceso a propiedades compartidas por distintos tipos de nodo.

`ProjectParser` organiza el trabajo en dos pasadas: primero averigua **qué tipos existen** y después extrae **cómo están definidos y a qué tipos hacen referencia**. No son dos lecturas completas de los archivos: la segunda pasada reutiliza los AST conservados en memoria durante la primera.

**Primera pasada: lectura e indexación**

Su objetivo es construir un catálogo de los tipos declarados en el proyecto, antes de intentar resolver las referencias entre ellos:

1. JavaParser lee cada fichero en UTF-8, con el nivel de lenguaje configurado para Java 21, y obtiene su AST.
2. `ProjectParser` conserva cada AST disponible junto con la ruta relativa del fichero.
3. Recorre las declaraciones de tipos de primer nivel y, recursivamente, sus tipos anidados, y registra sus identificadores en `TypeIndex`. El identificador incluye el paquete y, si corresponde, el tipo contenedor; por ejemplo, `biblioteca.Biblioteca.Prestamo`.

**Resultado:** los AST disponibles y un índice que permite buscar tipos por su nombre completo o simple. En esta fase todavía no se construyen los `TypeInfo` con sus atributos y métodos. Los problemas de lectura o sintaxis se registran como avisos, sin impedir el procesamiento de los demás ficheros; si JavaParser proporciona un AST pese a los problemas, se conserva para continuar el análisis.

**Segunda pasada: extracción de tipos y miembros**

Con el índice completo de los tipos encontrados, se recorren las declaraciones de los AST conservados:

1. `ProjectParser` prepara el `ResolutionContext` de cada fichero con su paquete y sus imports. Este contexto aporta la información necesaria para interpretar los nombres de tipos; al recorrer tipos anidados, el extractor incorpora también los tipos contenedores.
2. `FileTypeExtractor` crea una entrada `TypeInfo` por cada declaración admitida: clase, interfaz, enumeración, `record` o tipo de anotación. Registra la visibilidad, los modificadores, los atributos, los constructores y las firmas de los métodos, además de la superclase, las interfaces y, cuando existen, las anotaciones, el Javadoc y la ubicación en el fuente.
3. Durante esa extracción, `TypeResolver` convierte cada tipo del AST en un `TypeRef` del modelo y consulta `TypeIndex` junto con `ResolutionContext` para determinar si se refiere a un tipo del proyecto. Para los nombres simples, busca primero en los tipos contenedores, los imports explícitos, el paquete y los imports con asterisco; como último recurso acepta un nombre simple solo si aparece una vez en el índice. Para los nombres cualificados comprueba el identificador completo y también puede resolver el prefijo de un tipo contenedor, como una clase interna. El `TypeRef` conserva el nombre simple, los argumentos genéricos y las dimensiones de los arrays; cuando identifica un tipo del proyecto, añade su identificador cualificado y lo marca como propio. Los tipos externos, desconocidos o ambiguos conservan su nombre en la referencia, pero no se identifican como tipos del proyecto.

`TypeResolver` no compila el código ni necesita resolver las dependencias externas del proyecto. Su función es reconocer de forma determinista las referencias a tipos declarados en los fuentes analizados, para que la extracción y el análisis posterior de relaciones puedan distinguirlas de los tipos de bibliotecas o de los nombres que no se han podido resolver. Por ejemplo, si `List` no está declarado en el proyecto, en `List<Persona>[]` se conserva `List` como contenedor no perteneciente al proyecto mientras `Persona` se resuelve como tipo del proyecto; el modelo mantiene además el argumento genérico y la dimensión del array. En los comodines se conserva el tipo de la cota (`T` en `? extends T` o `? super T`), aunque no se registra si era una cota `extends` o `super`; si no hay cota, se representa como `?`.

En esta segunda pasada se distinguen dos preguntas:

- **Cómo está definido cada tipo:** se describe su estructura declarada. Por ejemplo, si es una clase o una interfaz, si es pública o abstracta, qué atributos tiene y con qué visibilidad, qué constructores y métodos declara, qué parámetros reciben, qué devuelven y de qué tipos hereda. No se trata de comprobar qué hace el programa al ejecutarse, sino de representar las declaraciones presentes en el código.
- **A qué tipos hace referencia:** se identifican los tipos que aparecen en esas declaraciones, por ejemplo, el tipo de un atributo, de un parámetro o del retorno de un método, la superclase o las interfaces implementadas. No basta con copiar un nombre como `Persona`: se intenta determinar qué tipo concreto designa en ese fichero y si pertenece al proyecto analizado.

Por ejemplo:

```java
package escuela;

import personas.Persona;

public class Escuela {
    private Persona directora;

    public Persona getDirectora() {
        return directora;
    }
}
```

En cuanto a **su definición**, se registra que `escuela.Escuela` es una clase pública, que declara un atributo privado llamado `directora` y un método público `getDirectora` sin parámetros y con retorno `Persona`.

En cuanto a **sus referencias**, el contexto indica que el nombre `Persona` procede del import `personas.Persona`. Si este tipo está registrado en `TypeIndex`, el resolutor identifica tanto el tipo del atributo como el retorno del método con el tipo del proyecto `personas.Persona`, en lugar de confundirlo con otra clase del mismo nombre. Si ese import apunta a un tipo que no figura en el índice, la referencia se conserva como externa o no resuelta, sin inventar una clase del proyecto.

**Resultado:** la lista de tipos y miembros del modelo, con sus referencias a tipos interpretadas. Esta información permite que, en la fase posterior, `RelationAnalyzer` derive relaciones entre los tipos del proyecto, como la asociación de `Escuela` con `Persona` por el atributo `directora`. Después se analiza la clase gestora y se ensambla el `ProjectModel`.

**Por qué se separan las dos pasadas**

Indexar los tipos antes de extraer sus miembros permite resolver las referencias sin depender del orden de lectura de los archivos. Por ejemplo, si `Escuela.java` declara `private Persona directora;` y `Persona` está definida en otro fichero del proyecto, la primera pasada ya habrá registrado ambos tipos. Al extraer el atributo de `Escuela`, el resolutor puede identificar `Persona` aunque todavía no se hayan extraído sus atributos y métodos. Lo mismo permite tratar referencias mutuas entre clases.

El AST permite, además, distinguir usos que tienen efectos distintos sobre el modelo: un atributo representa una referencia que la clase conserva, mientras que un parámetro de un método indica, por sí solo, un uso del tipo, no que la clase lo almacene.

En el ejemplo, `FileTypeExtractor` transforma la declaración de `Persona` en un `TypeInfo`, el atributo `nombre` en un `FieldInfo` y el método `getNombre` en un `MethodInfo`. Como la clase no declara `public`, su visibilidad es de paquete; el atributo conserva la visibilidad privada y el método, la pública. El extractor registra la firma del método y que tiene cuerpo, pero no lo ejecuta ni comprueba que devuelva el valor esperado. Esta clase recibe las declaraciones ya parseadas, delega la resolución de tipos en `TypeResolver` y extrae recursivamente los tipos anidados; el cálculo de las relaciones UML corresponde a `RelationAnalyzer`.

#### 7.2.2. Obtención de relaciones y construcción del modelo

Una vez extraídos los tipos, `RelationAnalyzer` construye las relaciones UML entre los tipos del proyecto a partir de las declaraciones y de determinados usos del código:

| Evidencia en el código | Representación en el modelo |
|------------------------|-----------------------------|
| Una clase extiende otra, una interfaz extiende otra o un tipo implementa una interfaz del proyecto. | Herencia o realización, según la declaración. |
| Un atributo referencia un tipo del proyecto, directamente o como argumento genérico. | Composición solo si la clase propietaria crea el objeto con `new` y no se detecta que además lo reciba de fuera; en cualquier otro caso, asociación (véase el criterio siguiente). |

##### Cómo se determina si es composición o asociación

El extractor adopta un **criterio conservador: ante la duda, propone asociación**. La composición afirma que la parte depende del todo, y el código solo permite sostenerlo cuando el propietario fabrica el objeto y no lo admite desde el exterior. Para cada par formado por un atributo y un tipo del proyecto referenciado por él, la relación es de composición solo si se cumplen **las dos** condiciones:

1. La clase propietaria crea con `new` ese tipo, o una de sus subclases, y vincula el objeto al atributo.
2. No se detecta que la clase propietaria reciba además ese objeto por parámetro para guardarlo en el atributo.

En cualquier otro caso es de asociación. La **agregación no se infiere nunca desde el código**, porque el código Java no permite distinguirla de forma fiable de una asociación.

El `new` se busca en el inicializador del atributo, en las asignaciones al atributo, en los argumentos de las llamadas sobre él y en las variables locales que después se le asignan o pasan. La recepción de fuera se detecta cuando un parámetro (o un alias local suyo) se asigna al atributo, también a través de `Objects.requireNonNull`, `copyOf`, un operador condicional o el constructor de una clase externa al proyecto (`new ArrayList<>(libros)`), o se le incorpora mediante `add`, `addAll`, `addFirst`, `addLast`, `offer`, `offerFirst`, `offerLast`, `push`, `put`, `putIfAbsent` o `set`. Consultar o eliminar (`contains`, `remove`) no cuenta como recibir.

| Lo que se observa en el código | Ejemplo | Resultado |
|--------------------------------|---------|-----------|
| Se crea con `new` y no se recibe de fuera | `private FichaSocio ficha = new FichaSocio();` | Composición |
| Se crea con `new` dentro del propietario a partir de datos simples | `sesiones.add(new Sesion(texto));` | Composición |
| Se crea con `new` y además se recibe por parámetro | `ficha = new FichaSocio();` y `this.ficha = ficha;` | Asociación |
| Solo se recibe por parámetro | `void setFicha(FichaSocio ficha) { this.ficha = ficha; }` | Asociación |

Solo cuenta el tipo que se instancia, no sus argumentos genéricos: `new ArrayList<Libro>()` crea la lista, no libros, y por sí solo da una asociación.

Si el tipo referenciado es una enumeración, la relación es siempre de asociación.

Cada relación por atributo incluye además un nivel de confianza (`confidence`) y la evidencia observada (`evidence`):

| Situación | Tipo de relación | Confianza |
|-----------|------------------|-----------|
| Creación con `new` sin recepción desde fuera | Composición | `HIGH` |
| Creación con `new` y también recepción por parámetro | Asociación | `LOW` |
| No se detecta creación, o el destino es una enumeración | Asociación | `LOW` |

La evidencia registra si hay creación con `new`, asignación desde un parámetro, inicialización en la declaración y asignación mediante un método *setter* público. **Solo los dos primeros indicios deciden el tipo de relación**. La herencia y la realización no siguen este criterio: se obtienen directamente de las declaraciones `extends` e `implements`.

**Limitaciones.** Se trata de un análisis estático sintáctico que no ejecuta el programa ni sigue el ciclo de vida de los objetos:

- No detecta como composición los objetos creados en otra clase o mediante métodos fábrica, aunque conceptualmente pertenezcan al propietario.
- Propone asociación para composiciones legítimas que también admiten el objeto desde fuera.
- El seguimiento de variables locales es limitado: considera su valor inicial y los alias simples, no las asignaciones posteriores.
- No detecta la recepción cuando los elementos de un parámetro se recorren para añadirlos uno a uno (`for`, `forEach`), ni considera que un *getter* entregue la referencia al exterior.
- Basta con que la expresión asignada al atributo, o pasada en una llamada sobre él, contenga un `new` del tipo destino. Por ejemplo, `this.ficha = buscar(new FichaSocio())` se interpreta como composición aunque `buscar` devuelva otro objeto.

##### Revisión del tipo de relación antes de generar el CRUD

El tipo inferido es una propuesta que se puede cambiar antes de generar el CRUD. Cuando el tipo extraído del código difiere del indicado en el modelo del enunciado (entre asociación, agregación y composición), la validación no lo considera un error definitivo: lo marca como pendiente y, en la revisión del modelo CRUD, el docente elige cuál de los dos se aplica. Esa decisión se refleja en el diagrama y se guarda con la revisión, sin modificar los modelos extraídos. Si ambos modelos coinciden no se plantea la elección; para cambiarlo, se corrige el modelo del enunciado en su paso de revisión y se vuelve a validar.

Para las relaciones por atributo, el extractor también estima la multiplicidad. Una colección reconocida o un array da lugar a `0..*`. Para una referencia individual, como `Libro libro`, la multiplicidad es `0..1` por defecto y se propone `1` si se detecta que un constructor asigna al atributo una referencia recibida como parámetro. Estas multiplicidades describen lo que el extractor deduce de la declaración y de las asignaciones; no son restricciones que compruebe en tiempo de ejecución.

**Ejemplo.** Supóngase que `Biblioteca` declara `private final List<Libro> libros = new ArrayList<>();` y que su método `registrar(Libro libro)` añade a la lista el objeto recibido mediante `libros.add(libro)`. Si `Libro` está declarado en los fuentes analizados, el extractor registra `Biblioteca` y `Libro` en `types`. El atributo conserva `List` como tipo y `Libro` como argumento genérico. En `relations` se obtiene una asociación de `Biblioteca` a `Libro` con multiplicidad `0..*`: `new ArrayList<>()` crea el contenedor, no los libros. La firma de `registrar` conserva el tipo de su parámetro, sin generar una relación adicional por su uso.

Finalmente, el extractor detecta la clase gestora y reúne los resultados en el `ProjectModel`: los tipos y sus miembros en `types`, las relaciones en `relations`, el análisis de la gestora en `analysis` y los datos de procedencia y avisos en `source`. El modelo se puede guardar en JSON para visualizar el diagrama de clases y compararlo después con el modelo de referencia. El resultado describe la estructura observable en los fuentes, no garantiza que la solución compile ni que su comportamiento sea correcto.

Los diagramas del modelo del enunciado y del código muestran las relaciones estructurales. Los tipos de parámetros y retornos se conservan en las firmas, pero sus usos no generan relaciones adicionales.

#### 7.2.3. Identificación de la clase gestora

`ManagerDetector` utiliza los tipos y relaciones ya extraídos y consulta el AST para obtener indicios adicionales. En el ejemplo anterior, `Biblioteca` es candidata porque conserva una colección de `Libro`; la llamada a `add` aporta un indicio adicional de que la utiliza para gestionar esos objetos. Esta detección no usa el modelo del enunciado ni su gestora esperada: ambas se contrastan más adelante, durante la validación (apartado 7.4).

Para estimar qué tipos coordina cada candidata, el detector construye un grafo dirigido a partir de las relaciones de composición, agregación y asociación derivadas de atributos. Para medir el alcance, el grafo permite seguir una referencia a un tipo abstracto hasta sus subclases o implementaciones. Los usos en parámetros, retornos o variables locales no contribuyen al alcance estructural.

**Selección de candidatas.** El detector solo puntúa clases concretas y `record` que tengan al menos un atributo no estático que haga referencia a un tipo del proyecto y una relación saliente de composición, agregación o asociación con un tipo del modelo. Quedan fuera las clases abstractas, las interfaces, las enumeraciones, las clases con `main`, las clases de prueba y las utilidades que solo mantienen referencias estáticas al dominio.

**Criterios de puntuación.** La puntuación es la suma de las siguientes contribuciones, con los pesos predeterminados de [manager-analysis.json](../modules/java-model-extractor/src/main/resources/manager-analysis.json):

La configuración predeterminada actual de ese fichero es:

```json
{
  "weights": {
    "reachability": 10.0,
    "root": 7.0,
    "collections": 4.0,
    "collectionUsage": 3.0,
    "entryPoint": 1.0
  },
  "confidence": {
    "highGap": 4.0,
    "mediumGap": 1.5,
    "highMinimumScore": 8.0
  }
}
```

La correspondencia entre cada campo del JSON y el algoritmo es:

| Campo JSON | Valor | Qué configura |
|------------|------:|---------------|
| `weights.reachability` | `10.0` | **Alcance estructural.** Multiplica la proporción de los demás tipos concretos del dominio alcanzables directa o indirectamente desde la candidata; su aportación máxima es 10 puntos. |
| `weights.root` | `7.0` | **Posición como raíz.** Añade 7 puntos si ningún tipo externo al componente de la candidata apunta hacia él en el grafo de atributos. Las referencias cíclicas se agrupan antes de comprobarlo. |
| `weights.collections` | `4.0` | **Colecciones del dominio.** Añade 4 puntos por atributo no estático que contiene colecciones de tipos del proyecto. Solo se cuentan dos como máximo, por lo que la aportación máxima es 8 puntos. |
| `weights.collectionUsage` | `3.0` | **Uso de las colecciones.** Añade 3 puntos por colección distinta del dominio sobre la que opera el código, por ejemplo, al añadir o consultar elementos o recorrerla con `for-each`. Se cuentan como máximo dos, hasta 6 puntos. |
| `weights.entryPoint` | `1.0` | **Instanciación desde un punto de entrada o una prueba.** Añade 1 punto si la candidata se crea directamente con `new` dentro de un método `main` o de prueba. |
| `confidence.highMinimumScore` | `8.0` | Puntuación total mínima que debe alcanzar una candidata para recibir confianza `HIGH`. |
| `confidence.highGap` | `4.0` | Diferencia mínima de puntuación respecto a la candidata vecina para recibir confianza `HIGH`. Para la candidata mejor puntuada se compara con la segunda. |
| `confidence.mediumGap` | `1.5` | Diferencia mínima respecto a las candidatas vecinas para recibir confianza `MEDIUM` cuando no se cumplen los umbrales de `HIGH`. Si solo hay una candidata, se usa su propia puntuación como diferencia. |

**Elección y confianza.** Se propone la candidata con mayor puntuación. Si varias empatan, el orden lexicográfico del identificador resuelve la selección automática, pero el empate da una confianza baja. Con los umbrales predeterminados, la primera candidata tiene confianza alta (`HIGH`) si su puntuación es de al menos 8 puntos y aventaja a la segunda en al menos 4; si no cumple ambas condiciones, pero la diferencia es de al menos 1,5, la confianza es media (`MEDIUM`). En los demás casos es baja (`LOW`). Cuando solo hay una candidata se utiliza su propia puntuación como diferencia. Estos niveles expresan la fuerza de los indicios, no una probabilidad de acierto. El extractor también permite fijar la gestora manualmente.

Si no hay candidatas estructurales, pero el modelo contiene tipos, el detector registra una selección de respaldo con puntuación cero y confianza baja: elige el primer tipo que no sea de prueba o, si todos lo son, el primero de la lista. Si el modelo está vacío, no propone ninguna gestora.

#### 7.2.4. Validación del JSON extraído contra el esquema

La información obtenida por `FileTypeExtractor` se contrasta con el contrato JSON **después de construir el modelo y serializarlo**, no dentro del extractor. `ProjectParser.parse()` devuelve un objeto Java `ProjectModel`; esta llamada, por sí sola, no valida todavía su representación JSON.

**Visión general del flujo**

```text
Código fuente Java
        ↓
JavaParser → AST
        ↓
Extracción de tipos y miembros: FileTypeExtractor y TypeResolver
        ↓
Obtención de relaciones y gestora: RelationAnalyzer y ManagerDetector
        ↓
ProjectModel ensamblado por ProjectParser
        ↓
ModelIO.toJson(model): serialización mediante Jackson
        ↓
JSON serializado
        ↓
ProjectModelSchema.validate(json)
        ↓
Contraste con project-model-v1.schema.json
        ↓
Si cumple el esquema: devolución del JSON y guardado
Si no lo cumple: excepción y cancelación del guardado
```

**Jackson y la conversión entre objetos Java y JSON.** Jackson es una biblioteca de Java que realiza el mapeo entre objetos Java y documentos JSON. En este proyecto, `ModelIO` utiliza un `ObjectMapper` de Jackson para recorrer el `ProjectModel` y sus objetos anidados, y generar el JSON sin construirlo manualmente. A la inversa, el mismo mapper puede leer el JSON y reconstruir un `ProjectModel`.

En la serialización, `ModelIO.toJson(model)` invoca `ObjectMapper.writeValueAsString(model)`. La configuración del mapper produce JSON con sangría e incluye también los campos cuyo valor es `null`, para que la salida conserve las propiedades requeridas por el contrato. 

Después, `ProjectModelSchema.validate(json)` contrasta la cadena resultante con el esquema. Esta validación utiliza [json-schema-validator](https://github.com/networknt/json-schema-validator) para comprobar que el JSON cumple todas las restricciones del esquema JSON Schema Draft 7:
- Campos obligatorios presentes
- Tipos de datos JSON correctos (string, number, boolean, object, array)
- Valores enumerados válidos (por ejemplo, visibilidad `PUBLIC`, `PROTECTED`, `PACKAGE` o `PRIVATE`)
- Restricciones de longitud, formato y estructura

**JSON Schema Draft 7: especificación utilizada.** JSON Schema es un estándar abierto (publicado en [json-schema.org](https://json-schema.org)) que define un lenguaje de esquemas JSON para validar la estructura, tipos de datos y restricciones de documentos JSON sin necesidad de deserializarlos a objetos Java. Draft 7 es una versión estable ampliamente soportada que fue publicada en 2018 y proporciona las siguientes capacidades:

- **Propiedades requeridas vs opcionales**: Define qué campos DEBEN estar presentes y cuáles son opcionales
- **Tipos de datos**: Especifica el tipo JSON esperado (string, number, boolean, array, object, null)
- **Restricciones de forma**: 
  - Longitud (minLength, maxLength para strings)
  - Tamaño de arrays (minItems, maxItems)
  - Valores numéricos (minimum, maximum)
  - Enumeraciones (enum: valores permitidos)
  - Expresiones regulares (pattern)
- **Esquemas anidados**: Define recursivamente la estructura de objetos anidados (properties) y elementos de arrays (items)
- **Claves desconocidas**: Puede rechazar propiedades no declaradas (additionalProperties: false)
- **Composición de esquemas**: Permite combinar esquemas (allOf para "debe cumplir todos", anyOf para "al menos uno", oneOf para "exactamente uno")
- **Descriptores**: Incluye campos informativos (title, description) para documentar el propósito de cada propiedad

En CRUD2GUI, el archivo `project-model-v1.schema.json` define:
- Que `ProjectModel` es un objeto con campos obligatorios: `schemaVersion`, `types`, `relationships`, `manager`, `analysis`
- Que `types` es un array con al menos un elemento, donde cada elemento es un objeto `TypeInfo`
- Que cada `TypeInfo` contiene `id` (string no vacío), `kind` (enum: CLASS, INTERFACE, ENUM), `visibility` (enum), `modifiers` (array), `fields` (array), `methods` (array), `constructors` (array)
- Restricciones similares para campos anidados: `FieldInfo`, `MethodInfo`, `ParameterInfo`, `TypeRef`, etc.

**Ventaja de la validación con esquema:** Esta aproximación separa la responsabilidad de validación de formato (JSON Schema) de la responsabilidad de deserialización (Jackson). El esquema detecta errores a nivel de estructura antes de intentar convertir el JSON a objetos Java, proporcionando mensajes de error claros y específicos sobre qué restricción incumple el JSON (por ejemplo, "field 'schemaVersion' is missing" o "value 'INVALID' is not in enum [PUBLIC, PROTECTED, PACKAGE, PRIVATE]"). Si el esquema pasa, se garantiza que Jackson puede proceder sin sorpresas.

Si el JSON cumple el esquema, `validate()` finaliza sin excepciones. Si incumple alguna restricción, `validate()` lanza una `IOException` con los detalles de validación (qué regla falló, en qué propiedad, etc.).

**ProjectModelSchema: validación exhaustiva de conformidad del JSON.** La clase `ProjectModelSchema` es una utilidad que encapsula la validación de conformidad JSON y la provisión del esquema canónico. Sus métodos principales son:

- `jsonSchema()`: Devuelve el contenido del archivo `project-model-v1.schema.json` como cadena UTF-8. Este esquema se incluye típicamente en prompts a LLMs para indicarles qué formato debe devolver.
- `validate(String json)`: Valida que el contenido JSON cumple todas las restricciones del esquema Draft 7, sin deserializarlo. Lanza `IOException` si hay incumplimiento.
- `loadSchema()`: Carga y compila el esquema una única vez (inicializador estático) para reutilizarlo en todas las validaciones posteriores, optimizando rendimiento.

**Flujo de validación en cadena de tres capas.** La arquitectura de validación separa responsabilidades en tres fases:

```
FASE 1: Formato y Estructura (ProjectModelSchema.validate)
  ↓
  Detecta: JSON inválido, tipos incorrectos, campos faltantes, 
           valores enum inválidos, restricciones incumplidas
  ↓
FASE 2: Conversión de Tipos (ModelIO.fromJson con Jackson)
  ↓
  Detecta: Valores que no se pueden convertir a tipos Java,
           fechas malformadas, números fuera de rango, etc.
  ↓
FASE 3: Lógica Semántica (ModelValidator.compare)
  ↓
  Detecta: Referencias cruzadas inválidas (ej: type.id no existe en types),
           inconsistencias entre tipos esperados y actuales,
           restricciones de negocio (ej: relación from→to no válida)
```

**¿Qué SÍ valida ProjectModelSchema?** La validación del esquema comprueba:

1. **Sintaxis JSON**: que la cadena contiene JSON bien formado (paréntesis, comillas, comas correctas)
2. **Estructura de objeto**: que el raíz del JSON es un objeto, no un array, null ni valor primitivo
3. **Campos obligatorios**: presencia de las 5 claves requeridas en la raíz: `schemaVersion`, `types`, `relationships`, `manager`, `analysis`
4. **Tipos de datos JSON**: 
   - `schemaVersion`: string (no número, no null)
   - `types`: array (no string, no object)
   - `relationships`: array
   - `manager`: object con propiedad `id` de tipo string
   - etc.
5. **Restricciones de longitud y tamaño**:
   - `schemaVersion`: string no vacío
   - `types`: array con al menos 1 elemento
   - `id` de un tipo: string no vacío
   - etc.
6. **Valores enumerados válidos**:
   - `kind`: solo CLASS, INTERFACE, ENUM
   - `visibility`: solo PUBLIC, PROTECTED, PACKAGE, PRIVATE
   - `confidence` (en analysis): solo HIGH, MEDIUM, LOW
   - `modifiers`: solo ABSTRACT, STATIC, FINAL
7. **Claves desconocidas**: rechaza propiedades adicionales en la raíz (ej: `{"unknown": ...}` causa validación fallida)
8. **Estructuras anidadas**: aplica recursivamente las mismas reglas a TypeInfo, FieldInfo, MethodInfo, ParameterInfo, TypeRef, etc.

**¿Qué NO valida ProjectModelSchema?** La validación del esquema **deliberadamente NO** comprueba:

1. **Referencias semánticas**: que el `id` referenciado en un `TypeRef` existe realmente en la colección `types`
2. **Consistencia de relaciones**: que el `from` y `to` de una `Relationship` son tipos válidos presentes en `types`
3. **Restricciones de negocio**: que una clase abstracta debe tener al menos un método abstracto, que una interfaz debe tener al menos un método abstracto, etc.
4. **Lógica del modelo**: que la clase designada en `manager` es compatible con los métodos del flujo esperado
5. **Propiedades en objetos anidados**: Jackson está configurado con `additionalProperties: false` en la raíz, pero dentro de objetos anidados permite propiedades desconocidas (Yaml: adicional permisividad para facilitar extensiones futuras)

Estas validaciones más profundas son responsabilidad de `ModelValidator` al comparar el modelo esperado con el obtenido.

**Ejemplos de mensajes de error de validación.** Cuando `ProjectModelSchema.validate(json)` detecta un incumplimiento, lanza `IOException` con un mensaje que detalla todos los errores encontrados. Ejemplos reales:

```
Ejemplo 1: Falta campo requerido
Entrada JSON: {"types": [{...}], "relationships": [], ...}  // Falta 'schemaVersion'
Excepción:
  El JSON no cumple el esquema ProjectModel 1.0:
  $['schemaVersion']: is missing but it is required

Ejemplo 2: Tipo de datos incorrecto
Entrada JSON: {"schemaVersion": true, "types": [...], ...}  // true es boolean, no string
Excepción:
  El JSON no cumple el esquema ProjectModel 1.0:
  $['schemaVersion']: boolean value found, but a string is required

Ejemplo 3: Array vacío donde se requiere mínimo
Entrada JSON: {"schemaVersion": "1.0", "types": [], ...}  // array vacío pero requiere minItems: 1
Excepción:
  El JSON no cumple el esquema ProjectModel 1.0:
  $['types']: array is empty but a minimum length of 1 is required

Ejemplo 4: Valor no en enumeración
Entrada JSON: {"types": [{"kind": "RECORD", ...}], ...}  // RECORD no está en [CLASS, INTERFACE, ENUM]
Excepción:
  El JSON no cumple el esquema ProjectModel 1.0:
  $.types[0]['kind']: does not have a value in the enumeration [CLASS, INTERFACE, ENUM]

Ejemplo 5: Propiedad desconocida en raíz
Entrada JSON: {..., "unknownField": "value"}
Excepción:
  El JSON no cumple el esquema ProjectModel 1.0:
  $: is not valid under any of the given schemas

Ejemplo 6: Campo anidado con tipo incorrecto
Entrada JSON: {"types": [{"fields": [{"type": 123}]}], ...}  // type debe ser TypeRef object, no number
Excepción:
  El JSON no cumple el esquema ProjectModel 1.0:
  $.types[0].fields[0]['type']: integer value found, but an object is required

Ejemplo 7: Multiple errores simultáneos
Entrada JSON: {"types": [], "visibility": "INVALID"}  // array vacío + visibilidad no es enum válido + no raíz válida
Excepción:
  El JSON no cumple el esquema ProjectModel 1.0:
  $['types']: array is empty but a minimum length of 1 is required; 
  $['visibility']: does not have a value in the enumeration [PUBLIC, PROTECTED, PACKAGE, PRIVATE];
  $ is not valid under any of the given schemas
```

**Integración en flujos de entrada y salida.** `ProjectModelSchema` se utiliza en dos puntos críticos:

1. **Entrada (flujo LLM)**: Cuando el docente solicita inferencia de modelo desde un enunciado:
   - `ProjectModelSchema.jsonSchema()` incluye el esquema en el prompt enviado al LLM
   - Después de recibir la respuesta, `ProjectModelSchema.validate(response)` valida el JSON antes de deserializarlo
   - Solo si pasa validación, `ModelIO.fromJson()` convierte el JSON a `ProjectModel`

2. **Salida (flujo de guardado)**: Cuando se guarda un modelo inferido o extraído:
   - `ModelIO.toJson(model)` serializa el `ProjectModel` a JSON
   - `ProjectModelSchema.validate(json)` valida el JSON producido
   - Solo si pasa validación, se devuelve el JSON y se guarda en archivo
   - Si falla, se lanza `IOException` y el archivo nunca se guarda

Esta validación garantiza que todos los `ProjectModel` persistidos en disco cumplen el contrato del esquema versión 1.0.

**Responsabilidades y flujo de control:** `toJson()` propaga cualquier `IOException` que lance `validate()`. Esto significa que `ModelIO.toJson()` solo devuelve el JSON si la validación termina correctamente; si falla, lanza la excepción hacia quien la invoca. El archivo **nunca se guarda** si la validación incumple el esquema, impidiendo que se persista un JSON inválido.

Jackson se ocupa de la conversión de objetos a JSON; la validación de estructura y restricciones corresponde al JSON Schema y `ProjectModelSchema`, no al mapper.

**Flujo de validación en cadena (3 capas).** El procesamiento de un modelo atraviesa tres capas de validación, cada una responsable de detectar problemas en su nivel:

```
Respuesta del LLM (texto JSON)
        ↓
[1] ProjectModelSchema.validate(String)  ← Detecta errores de FORMATO/ESTRUCTURA
        ↓ (si pasa)
[2] ModelIO.fromJson(String)              ← Detecta errores de TIPO/VALOR Java
        ↓ (si pasa)
[3] ModelValidator.compare(...)           ← Detecta errores de LÓGICA/SEMÁNTICA
        ↓ (si pasa)
Modelo listo para usar
```

**Fase 1: Formato y Estructura (ProjectModelSchema.validate)**
- Detecta: JSON inválido, tipos incorrectos, campos faltantes, valores enum inválidos, restricciones incumplidas
- Lanza: `IOException` con detalles de cada incumplimiento
- No valida: si los IDs referenciados existen, si las relaciones son consistentes, lógica de negocio

**Fase 2: Conversión de Tipos (ModelIO.fromJson con Jackson)**
- Detecta: Valores que no se pueden convertir a tipos Java, fechas malformadas, números fuera de rango
- Lanza: `JsonMappingException` si Jackson no puede deserializar
- No valida: si el JSON cumple el esquema (eso ya lo validó la fase 1), lógica semántica

**Fase 3: Lógica Semántica (ModelValidator.compare)**
- Detecta: Referencias cruzadas inválidas (ej: type.id no existe en types), inconsistencias entre tipos esperados y actuales, restricciones de negocio (ej: relación from→to no válida)
- Lanza: `ValidationException` si el modelo no cumple las reglas de negocio
- No valida: formato JSON (eso ya lo validaron las fases 1 y 2)

Este diseño de tres capas separa responsabilidades: formato (esquema), tipos (Jackson) y lógica (validador semántico). Un error en cualquier capa se detecta y se comunica al usuario sin intentar procesar más.

**Ejemplo práctico del flujo.** Supongamos que el LLM devuelve este JSON (intencionalmente erróneo en cada fase):

```json
{
  "schemaVersion": "1.0",
  "types": [{
    "id": "Usuario",
    "kind": "CLASS",
    "visibility": "PUBLIC",
    "modifiers": [],
    "fields": [],
    "methods": [],
    "constructors": []
  }],
  "relationships": [{
    "id": "rel1",
    "kind": "EXTENDS",
    "from": "Usuario",
    "to": "NonExistentClass"
  }],
  "manager": {"id": "Usuario"},
  "analysis": {"confidence": "HIGH", "reasons": []}
}
```

Este JSON pasa las fases 1 y 2 (formato correcto, tipos Jackson válidos), pero falla en fase 3 porque `NonExistentClass` no existe en `types`. `ModelValidator.compare()` detecta esta inconsistencia y lanza una excepción indicando que la relación referencia un tipo inexistente.

Por el contrario, si el LLM devuelve:

```json
{
  "schemaVersion": "1.0",
  "types": [],  // Array vacío, falta 'Usuario'
  ...
}
```

Falla en **fase 1** (antes de intentar deserializar) porque el esquema requiere `minItems: 1` en `types`. `ProjectModelSchema.validate()` lanza `IOException` indicando "array is empty but a minimum length of 1 is required".

Y si devuelve:

```json
{
  "schemaVersion": "1.0",
  "types": [{
    ...
    "fields": [{"type": 123}]  // Tipo incorrecto: number en lugar de TypeRef object
  }],
  ...
}
```

Falla en **fase 2** cuando Jackson intenta deserializar el campo `type` como `TypeRef` (un objeto) pero encuentra un número. Jackson lanza `JsonMappingException`.

Para la operación inversa, `ModelIO.read()` y `ModelIO.fromJson()` usan `ObjectMapper.readValue(...)` para crear el modelo Java a partir del contenido JSON y comprobar la compatibilidad de la versión mayor de `schemaVersion`. En el flujo de respuesta del LLM, la aplicación valida además el JSON con `ProjectModelSchema` antes de deserializarlo. Así, la conversión y la validación son responsabilidades separadas.

**Gestión de versiones del esquema.** Cada `ProjectModel` declarado en JSON incluye un campo `schemaVersion` que registra el formato utilizado al serializarlo. La aplicación usa una **estrategia de compatibilidad por versión mayor**: solo se rechaza un JSON si su versión mayor difiere de la versión actual. Esto permite cambios menores sin romper compatibilidad hacia atrás, ya que las versiones antiguas pueden ignorar los campos nuevos introducidos en versiones futuras.

**¿Por qué solo el número mayor?** La semántica de versionado distingue entre cambios mayores y menores:
- **Mayor (1.X)**: Cambios que rompen compatibilidad → rechazo obligatorio
- **Menor (X.5)**: Cambios que mantienen compatibilidad (nuevos campos, funcionalidad adicional) → permite lectura hacia atrás

Ejemplo: App v1.0 lee JSON v1.5 generado por una versión futura. Aunque Jackson deserializa desconociendo los campos nuevos de v1.5, la aplicación sigue siendo funcional porque la estructura base es idéntica. Sin embargo, app v1.0 rechazaría JSON v2.0 porque un cambio mayor indica un cambio fundamental incompatible.

Concretamente, `ProjectModel.CURRENT_SCHEMA` está definido como `"1.0"`. Cuando se deserializa (en `read()` o `fromJson()`), el método `validateSchemaVersion()` extrae el número mayor de ambas versiones y compara que sean iguales. Si coinciden, la deserialización procede; si difieren, se lanza `IOException` indicando incompatibilidad. Este control ocurre **antes** de cualquier acceso a los campos del modelo, garantizando que solo se trabaja con formatos reconocidos.

Ejemplos de validación:
- JSON versión `1.0` leído por app versión `1.0` → ✅ Validado (mismo mayor)
- JSON versión `1.5` leído por app versión `1.0` → ✅ Validado (mismo mayor, cambio menor ignorado)
- JSON versión `1.99` leído por app versión `1.0` → ✅ Validado (mismo mayor)
- JSON versión `2.0` leído por app versión `1.0` → ❌ Rechazado (mayor distinto, incompatible)
- JSON versión `0.9` leído por app versión `1.0` → ❌ Rechazado (mayor distinto)
- JSON con `schemaVersion: null` → ❌ Rechazado (versión ausente)

Además, Jackson está configurado con `FAIL_ON_UNKNOWN_PROPERTIES = false`, lo que permite que versiones antiguas de la aplicación deserialicen JSON producido por versiones futuras sin fallar: simplemente ignoran los campos nuevos. Esta tolerancia, combinada con la validación de versión mayor, ofrece un balance entre seguridad y flexibilidad para la evolución del esquema.

**Ventajas de intercambiar el modelo mediante JSON.** La serialización no es necesaria para manipular `ProjectModel` mientras permanece como objeto Java en memoria. Se vuelve útil cuando el modelo debe cruzar los límites de la aplicación: por ejemplo, la respuesta del LLM llega como texto, el extractor puede guardar un archivo y el comparador puede cargar los modelos esperado y obtenido. JSON proporciona un formato textual, legible e independiente de las clases Java, que facilita guardar, inspeccionar y compartir el modelo entre componentes o procesos. El contrato de `ProjectModel` permite que cada componente reconstruya y utilice el mismo modelo sin tener que intercambiar objetos Java ni procesar manualmente cadenas JSON. El flujo típico es `ProjectModel` → `ModelIO.toJson()` → JSON para guardar o transferir → `ModelIO.fromJson()` o `ModelIO.read()` → `ProjectModel`.

#### 7.2.5. Jackson y la serialización/deserialización de ProjectModel

**¿Jackson admite directamente ProjectModel?** Sí. Jackson es una biblioteca de reflexión que puede serializar y deserializar cualquier clase Java cuya estructura sea compatible con JSON (tipos primitivos, strings, listas, maps, records, POJOs). `ProjectModel` es un `record` Java que declara sus componentes como `String`, `SourceInfo`, `List<TypeInfo>`, `List<Relation>` y `Analysis`. Todos estos tipos están a su vez formados por campos también compatibles con JSON (strings, enums, números, booleanos, listas anidadas, etc.). Por tanto, Jackson puede procesar `ProjectModel` sin necesidad de anotaciones adicionales ni configuración especial para la serializacion.

**Configuración de ObjectMapper.** `ModelIO` define un único `ObjectMapper` reutilizable configurado con tres opciones críticas:

```java
private static final ObjectMapper MAPPER = new ObjectMapper()
        .enable(SerializationFeature.INDENT_OUTPUT)
        .setSerializationInclusion(JsonInclude.Include.ALWAYS)
        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
```

- **`INDENT_OUTPUT`**: Genera JSON con sangría (tabulaciones y saltos de línea) para mejorar la legibilidad. Sin esta opción, el JSON sería una sola línea compacta, difícil de inspeccionar en archivos o logs. Ejemplo de diferencia:
  ```
  // Sin sangría (compacto)
  {"schemaVersion":"1.0","types":[{"id":"Person","kind":"CLASS"}]}
  
  // Con sangría (legible)
  {
    "schemaVersion" : "1.0",
    "types" : [ {
      "id" : "Person",
      "kind" : "CLASS"
    } ]
  }
  ```

- **`JsonInclude.Include.ALWAYS`**: Incluye en la salida todos los campos del modelo, incluso aquellos cuyo valor es `null`. Esto preserva la estructura completa del contrato JSON y permite que un deserializador sepa si un campo está ausente o explícitamente nulo. Ejemplo: si `expectedManagerId` es `null`, la salida JSON será `"expectedManagerId" : null` en lugar de omitir la clave. Esto es importante para que los validadores de esquema y consumidores externos puedan reconocer la presencia del campo aunque su valor sea nulo.

- **`FAIL_ON_UNKNOWN_PROPERTIES = false`**: Al deserializar, Jackson ignora las propiedades JSON que no correspondan con campos de `ProjectModel`. Esta configuración facilita la compatibilidad hacia atrás: un JSON generado por una versión futura de la aplicación podría incluir campos nuevos que versiones antiguas no conocen. Con esta opción, la versión antigua puede seguir deserializando el JSON sin error; simplemente ignora los campos desconocidos. En cambio, si esta opción fuera `true`, Jackson lanzaría una excepción al encontrar una propiedad no declarada, bloqueando la lectura de formatos evolucionados.

**Serialización de ProjectModel a JSON.** Cuando se invoca `ModelIO.toJson(ProjectModel model)`:

1. Jackson recorre el `ProjectModel` y sus componentes anidados (types, relations, analysis, etc.)
2. Cada componente se convierte a su equivalente JSON:
   - `String` → string JSON (ej: `"1.0"`)
   - `List<TypeInfo>` → array JSON (ej: `[ { ... }, { ... } ]`)
   - `Enum` (ej: `TypeKind.CLASS`) → string JSON con el nombre del enum (ej: `"CLASS"`)
   - `boolean` → boolean JSON (ej: `true`)
   - `SourceInfo`, `Analysis` y otros tipos complejos → objetos JSON anidados
3. El resultado es una cadena JSON con sangría que respeta la configuración anterior
4. Esta cadena se pasa a `ProjectModelSchema.validate(json)` para comprobar que cumple el contrato
5. Solo si la validación pasa, se devuelve la cadena o se guarda en un archivo

Ejemplo de un `ProjectModel` serializado (fragmento):
```json
{
  "schemaVersion" : "1.0",
  "expectedManagerId" : "Manager",
  "source" : {
    "origin" : "JAVA_CODE",
    "timestamp" : "2025-01-15T10:30:00",
    "tool" : "java-model-extractor-v1"
  },
  "types" : [ {
    "id" : "Person",
    "kind" : "CLASS",
    "visibility" : "PUBLIC",
    "fields" : [ {
      "id" : "name",
      "type" : {
        "id" : "String",
        "isArray" : false
      },
      "visibility" : "PRIVATE"
    } ]
  } ],
  "relations" : [ {
    "id" : "Person-extends-Object",
    "kind" : "EXTENDS",
    "from" : "Person",
    "to" : "Object"
  } ],
  "analysis" : {
    "managerClass" : {
      "id" : "Manager",
      "score" : 15.5,
      "confidence" : "HIGH",
      "reasons" : [ "Punto de entrada detectado", "Instancia de colecciones" ]
    },
    "alternatives" : [ ],
    "entryPoints" : [ "Manager" ],
    "manualOverride" : false
  }
}
```

**Deserialización de JSON a ProjectModel.** Cuando se invoca `ModelIO.fromJson(String json)` o `ModelIO.read(Path file)`:

1. Jackson lee el contenido JSON y lo parsea en una estructura interna
2. Recorre la estructura y busca campos que correspondan con los componentes de `ProjectModel`
3. Convierte cada campo JSON a su tipo Java correspondiente:
   - string JSON → `String` Java
   - número JSON → `double` o `int` según sea necesario
   - boolean JSON → `boolean` Java
   - null JSON → valor `null` del campo
   - array JSON → `List<...>` Java (crea una lista mutable que luego el constructor compacto convierte a inmutable)
   - objeto JSON → instancia del tipo correspondiente (ej: `TypeInfo`, `SourceInfo`, `Analysis`)
   - string enum → valor del enum (ej: `"CLASS"` → `TypeKind.CLASS`)
4. Luego, el constructor compacto de `ProjectModel` normaliza las listas `null` a listas vacías inmutables
5. Después, `validateSchemaVersion()` comprueba que el `schemaVersion` del modelo deserializado sea compatible
6. Se devuelve el `ProjectModel` tipado

Ejemplo de deserialización:
```
JSON de entrada: { "schemaVersion": "1.0", "types": [ ... ], ... }
                        ↓
Jackson deserializa cada propiedad
                        ↓
ProjectModel model = new ProjectModel(
  "1.0",                    // schemaVersion
  "Manager",                // expectedManagerId
  sourceInfo,               // source (SourceInfo deserializado)
  typesList,                // types (List<TypeInfo> deserializado)
  relationsList,            // relations (List<Relation> deserializado)
  analysisObject            // analysis (Analysis deserializado)
)
                        ↓
Constructor compacto normaliza listas nulas
                        ↓
validateSchemaVersion verifica compatibilidad de versión
                        ↓
Retorna ProjectModel tipado listo para usar
```

**Anotaciones Jackson en el metamodelo.** `ProjectModel` y sus tipos anidados no utilizan anotaciones Jackson excepto en una clase:

- **`Analysis`**: Declara `@JsonIgnoreProperties(ignoreUnknown = true)`. Esta anotación es redundante con la configuración global `FAIL_ON_UNKNOWN_PROPERTIES = false` del `ObjectMapper`, pero documenta explícitamente la intención: las propiedades desconocidas deben ignorarse. Otros tipos (`TypeInfo`, `FieldInfo`, `MethodInfo`, etc.) no llevan anotaciones; Jackson deduce automáticamente los nombres JSON a partir de los nombres de los componentes del record o del POJO.

- **Sin `@JsonProperty`**: No se usa esta anotación porque los nombres Java de los componentes ya coinciden con las claves JSON esperadas (ej: `schemaVersion` en Java → `"schemaVersion"` en JSON). Jackson, por defecto, utiliza el nombre del campo/componente como clave JSON, en modo camel-case o snake-case según la configuración del mapper (por defecto mantiene el nombre como está).

- **Sin `@JsonSerialize` / `@JsonDeserialize`**: Tampoco se utilizan serializadores/deserializadores personalizados. Jackson sabe cómo procesar enums (los convierte a string con su nombre), fechas (mediante `ISO8601` si son `Instant` o tipos similares), y tipos primitivos/colecciones sin intervención.

**Garantías y limitaciones.** Jackson ofrece las siguientes garantías:

✅ **Serializa correctamente** cualquier `ProjectModel` a JSON válido siempre que todos sus campos sean serializables (strings, enums, listas, objetos Java simples).

✅ **Deserializa correctamente** JSON que cumpla la estructura esperada, incluidos valores `null`, arrays vacíos y propiedades anidadas profundas.

✅ **Tolera propiedades desconocidas** en deserialización si está configurado con `FAIL_ON_UNKNOWN_PROPERTIES = false`.

✅ **Convierte enums automáticamente** de string JSON a valor enum Java sin anotaciones especiales.

❌ **No valida restricciones de negocio** (ej: "el `from` de una relación debe referir un tipo que existe en `types`"). Eso lo hace `ProjectModelSchema.validate()`.

❌ **No verifica referencias cruzadas** (ej: que un `TypeRef` apunte a un tipo real del modelo). Eso lo hace `ModelValidator.compare()`.

❌ **No revisa que valores obligatorios no sean nulos** (si un campo puede ser `null` en Java, Jackson no lo rechaza aunque el esquema lo marque como requerido). Por eso se valida siempre con `ProjectModelSchema` antes de permitir que se use un modelo en flujos importantes.

**Ciclo de serialización, persistencia, validación y deserialización**

```mermaid
flowchart TD
    subgraph Emision["EMISION DEL MODELO"]
        MioModel["ProjectModel<br/>objeto Java"]
        MioSerialize["ModelIO.toJson<br/>Jackson serializa"]
        MioSchema["ProjectModelSchema.validate<br/>comprueba el esquema"]
        MioValid{"¿JSON válido?"}
        MioJson["JSON validado"]
        MioWrite["ModelIO.write o guardado<br/>en fichero JSON"]
        MioError["IOException<br/>no se devuelve ni se guarda"]

        MioModel --> MioSerialize --> MioSchema --> MioValid
        MioValid -->|"si"| MioJson
        MioValid -->|"no"| MioError
        MioJson --> MioWrite
    end

    subgraph Recepcion["RECEPCION DEL MODELO"]
        MioFile["Fichero JSON"]
        MioLlm["Respuesta JSON del LLM"]
        MioInputSchema["ProjectModelSchema.validate<br/>validacion explicita en este flujo"]
        MioDeserialize["ModelIO.read o fromJson<br/>Jackson deserializa"]
        MioConsumer["ProjectModel tipado<br/>para el componente consumidor"]

        MioFile --> MioDeserialize
        MioLlm --> MioInputSchema --> MioDeserialize
        MioDeserialize --> MioConsumer
    end

    MioWrite --> MioFile
```

*El productor serializa y valida el JSON antes de guardarlo; el consumidor lo reconstruye como un objeto `ProjectModel`. En la ruta de respuesta del LLM, la aplicación valida explícitamente el JSON antes de deserializarlo. `read()` y `fromJson()` comprueban la versión mayor, pero no validan por sí solos el documento completo contra el esquema.*

`ModelIO.write()` realiza internamente la serialización y validación de `toJson()` antes de escribir el resultado en UTF-8.

**Anotaciones Jackson en el metamodelo.** Jackson suele deducir los nombres JSON a partir de los componentes de un `record`. La anotación `@JsonProperty("...")` permite fijar explícitamente una clave cuando difiere del nombre Java o se desea dejarla declarada como parte del contrato. En `Analysis` no es necesaria porque los nombres de sus componentes ya coinciden con las claves JSON. La anotación `@JsonIgnoreProperties(ignoreUnknown = true)` que sí utiliza esta clase se describe a continuación.

La anotación `@JsonIgnoreProperties(ignoreUnknown = true)` de `Analysis` indica que, al deserializar, las propiedades que no estén representadas por sus componentes se pueden ignorar. `ModelIO` configura además el `ObjectMapper` para ignorar propiedades desconocidas de forma global. Esta tolerancia facilita leer objetos que incluyan claves adicionales, pero no equivale a validar el contrato: cuando se llama explícitamente a `ProjectModelSchema.validate`, las propiedades no declaradas en el esquema se rechazan.

**Detalle de clases y colaboraciones**

El siguiente diagrama amplía esta visión general y muestra las clases participantes, los datos intermedios y las colaboraciones auxiliares:

<!-- mermaid-checked: quoted labels and arrows, safe labels, closed subgraphs, unique IDs -->
```mermaid
flowchart TD
    subgraph JexEntradas["ENTRADAS"]
        JexMain["Main<br/>Linea de comandos"]
        JexDesktop["ModelFromCodeSection<br/>Interfaz JavaFX"]
    end

    subgraph JexExtraccion["JAVA-MODEL-EXTRACTOR - ANALISIS ESTATICO"]
        JexProject["ProjectParser<br/>Orquesta las fases y ensambla el modelo"]
        JexScanner["FolderScanner<br/>Localiza los ficheros .java"]
        JexParser["JavaParser<br/>Analiza la sintaxis del codigo"]
        JexAst["CompilationUnit / AST"]
        JexIndex["TypeIndex<br/>Registro de tipos del proyecto"]
        JexContext["ResolutionContext<br/>Paquete, imports y tipos contenedores"]
        JexResolver["TypeResolver<br/>Resuelve referencias de tipos"]
        JexExtractor["FileTypeExtractor<br/>Extrae tipos y miembros"]
        JexRelations["RelationAnalyzer<br/>Deriva relaciones UML"]
        JexManager["ManagerDetector<br/>Detecta la clase gestora"]
        JexConfig["ManagerDetectorConfig<br/>Configura pesos y umbrales"]
    end

    subgraph JexModelo["MODEL - SERIALIZACION Y VALIDACION"]
        JexResult["ProjectModel<br/>types, relations, analysis y source"]
        JexIo["ModelIO.toJson<br/>Jackson serializa el modelo a JSON"]
        JexValidator["ProjectModelSchema.validate<br/>Comprueba el JSON serializado"]
        JexSchema["project-model-v1.schema.json<br/>Contrato JSON Schema Draft 7"]
    end

    JexSaved["Guardado del JSON validado"]
    JexError["IOException<br/>Se cancela el guardado"]

    JexMain --> JexProject
    JexDesktop --> JexProject
    JexProject --> JexScanner
    JexScanner -->|"ficheros fuente"| JexParser
    JexParser --> JexAst
    JexAst -->|"pasada 1: indexacion"| JexIndex
    JexAst -->|"pasada 2: extraccion"| JexExtractor
    JexAst -.-> JexContext
    JexIndex -.-> JexResolver
    JexContext -.-> JexResolver
    JexResolver -.-> JexExtractor
    JexExtractor -->|"tipos y miembros"| JexRelations
    JexAst -.-> JexRelations
    JexResolver -.-> JexRelations
    JexRelations -->|"tipos y relaciones"| JexManager
    JexAst -.-> JexManager
    JexResolver -.-> JexManager
    JexConfig -.-> JexManager
    JexManager -->|"resultados reunidos por ProjectParser"| JexResult
    JexResult --> JexIo
    JexIo -->|"JSON pendiente de validar"| JexValidator
    JexSchema -.-> JexValidator
    JexValidator -->|"cumple: toJson devuelve el JSON"| JexSaved
    JexValidator -->|"incumple el esquema"| JexError

    classDef entrada fill:#1e3a8a,stroke:#3b82f6,stroke-width:2px,color:#fff
    classDef extractor fill:#15803d,stroke:#22c55e,stroke-width:2px,color:#fff
    classDef auxiliar fill:#bbf7d0,stroke:#16a34a,stroke-width:2px,color:#14532d
    classDef externo fill:#e5e7eb,stroke:#6b7280,stroke-width:2px,color:#1f2937
    classDef modelo fill:#1e40af,stroke:#60a5fa,stroke-width:2px,color:#fff
    classDef contrato fill:#f3e8ff,stroke:#a78bfa,color:#581c87
    classDef correcto fill:#dcfce7,stroke:#16a34a,stroke-width:2px,color:#14532d
    classDef error fill:#ffedd5,stroke:#ea580c,stroke-width:2px,color:#9a3412
    class JexMain,JexDesktop entrada
    class JexProject,JexScanner,JexExtractor,JexRelations,JexManager extractor
    class JexIndex,JexContext,JexResolver,JexConfig auxiliar
    class JexParser,JexAst externo
    class JexResult,JexIo,JexValidator modelo
    class JexSchema contrato
    class JexSaved correcto
    class JexError error
    style JexEntradas fill:none,stroke:#60a5fa,stroke-width:2px
    style JexExtraccion fill:none,stroke:#22c55e,stroke-width:2px
    style JexModelo fill:none,stroke:#60a5fa,stroke-width:2px
```

*Diagrama de extracción del modelo desde código Java y validación contra JSON Schema.*

**Leyenda de procedencia:** los nodos grises corresponden a la biblioteca externa JavaParser: la clase `JavaParser` y la estructura `CompilationUnit` que contiene el AST. El verde claro identifica las clases auxiliares propias: `TypeIndex`, `ResolutionContext`, `TypeResolver` y `ManagerDetectorConfig`. Las demás clases propias mantienen los colores de su módulo o función. Los nodos de guardado y cancelación representan resultados del proceso, no clases.

Las flechas continuas representan el flujo principal de procesamiento; las discontinuas indican datos o colaboraciones auxiliares, no relaciones de herencia. `ProjectParser` coordina las fases, prepara el índice y el contexto de resolución y ensambla el resultado; el diagrama no implica que cada clase invoque directamente a la siguiente.

La primera pasada obtiene los AST de JavaParser y registra los tipos en `TypeIndex`. En la segunda, `FileTypeExtractor` consulta `TypeResolver`, que utiliza ese índice y `ResolutionContext` para interpretar las referencias. `RelationAnalyzer` y `ManagerDetector` aprovechan también los AST y el resolutor; este último detector utiliza además `ManagerDetectorConfig`. Solo después de reunir los resultados en `ProjectModel` se pasa a la serialización y validación del módulo `model`.

El esquema representa el contrato del formato, no una dependencia del parser: se aplica sobre el JSON serializado. La bifurcación final distingue el guardado de un JSON conforme de la cancelación mediante una excepción si incumple el contrato.

La comprobación utiliza el [esquema canónico de ProjectModel](../modules/model/src/main/resources/com/crud2gui/model/project-model-v1.schema.json), definido con JSON Schema Draft 7. Verifica los campos obligatorios, los tipos de datos JSON, los valores enumerados y las demás restricciones declaradas en el contrato. La serialización incluye los valores `null` cuando corresponde: un campo obligatorio que admite `null` debe estar presente, aunque no contenga un valor.

**JSON Schema Draft 7** (también denominado Draft-07) es una versión de la especificación que define cómo describir y validar documentos JSON. El campo `$schema` del fichero identifica esa versión para que el validador interprete correctamente las palabras clave del contrato, como `type`, `properties`, `required`, `$ref` y `oneOf`. Esta versión de la especificación no debe confundirse con `schemaVersion: "1.0"`: Draft 7 corresponde al estándar utilizado para escribir el esquema, mientras que `"1.0"` identifica la versión del formato `ProjectModel` de CRUD2GUI.

La operación [ModelIO.toJson()](../modules/model/src/main/java/com/crud2gui/model/ModelIO.java) solo devuelve la cadena después de que `ProjectModelSchema.validate()` termine correctamente. Si el JSON incumple el esquema, se lanza una `IOException` con los detalles de validación y el flujo no continúa al guardado. En la línea de comandos, la salida muestra `Schema validado: CRUD2GUI ProjectModel 1.0` y `Validación: correcta` únicamente después de que `toJson()` haya devuelto el JSON; si la validación falla, no se muestran esas confirmaciones ni se guarda el modelo. La comprobación está integrada en las dos entradas de la aplicación:

- **Línea de comandos:** `Main` obtiene el modelo con `ProjectParser`, llama a `ModelIO.toJson(model)` y, tras la validación correcta, escribe el resultado con `CREATE_NEW` para no sobrescribir un fichero existente.
- **Interfaz de escritorio:** `ModelFromCodeSection` obtiene el modelo, llama a `ModelIO.toJson(model)` y escribe el archivo únicamente si la serialización y su validación han terminado correctamente.

Se distinguen, por tanto, dos comprobaciones con objetivos diferentes:

| Comprobación | Qué determina | Qué no garantiza |
| --- | --- | --- |
| Validación contra JSON Schema | Que la representación del modelo cumple el contrato de intercambio. | Que la extracción sea semánticamente correcta o que el código cumpla el enunciado. |
| Comparación mediante `model-validator` | Las coincidencias y divergencias estructurales respecto al modelo de referencia. | Que los métodos se comporten correctamente al ejecutarse. |

Esta separación permite rechazar un formato incompatible antes de guardarlo sin confundir la conformidad del JSON con la evaluación de la solución del estudiante.

### 7.3. Procesamiento de enunciados

El tratamiento inicial del PDF se realiza en la sección «Enunciado», donde se extrae y filtra su texto. La sección docente `ModelFromStatementSection` utiliza un archivo de texto como entrada y organiza la obtención del modelo de referencia en seis pasos: **Seleccionar texto → Seleccionar prompt → Seleccionar LLM → Obtener modelo → Revisar modelo → Diagrama de clases**.

Esta secuencia representa la vía de generación automática, pero no obliga a completar todos los pasos intermedios: también se permite importar un modelo previamente preparado.

#### 7.3.1. Generación automática mediante LLM

El docente selecciona el texto del enunciado, un archivo de prompt y un proveedor con un modelo LLM disponible. La aplicación incorpora al prompt el esquema canónico de `ProjectModel` y ejecuta el análisis en segundo plano mediante `StatementAnalyzer`. Antes de guardar la respuesta como modelo, comprueba su formato con `ProjectModelSchema` y la deserializa con `ModelIO`.

Si la respuesta no es JSON válido o no es compatible con el formato esperado, se muestra el error y el texto recibido para poder inspeccionarlo; no se habilitan la revisión ni el diagrama como si se hubiera obtenido un modelo correcto. Una respuesta compatible se guarda en un archivo JSON y se presenta en el visor. Esta comprobación de formato no verifica la correspondencia semántica con los requisitos del enunciado.

#### 7.3.2. Carga de un modelo local

Después de cargar el texto de referencia, el docente puede acceder directamente al paso «Obtener modelo» y pulsar «Trabajar con modelo local». No necesita seleccionar un prompt ni configurar un LLM, y esta operación no envía una petición a un proveedor.

La aplicación comprueba que el archivo seleccionado tenga extensión `.json`, sea legible y pueda deserializarse como `ProjectModel` mediante `ModelIO`. Si la carga falla, comunica el error y no habilita una revisión nueva. El archivo local no se convierte en un modelo confirmado por el mero hecho de poder leerse: el docente debe revisarlo y confirmarlo expresamente.

La selección del texto en esta vía conserva el contexto de la práctica; no implica que la aplicación contraste automáticamente el contenido del JSON con ese texto.

#### 7.3.3. Revisión y confirmación comunes

Las dos vías muestran el resultado en `JsonEditorViewer`, en modo de solo lectura en el paso de obtención y con edición en el paso «Revisar modelo». El editor permite alternar entre árbol y texto. Al pulsar «Confirmar modelo», la aplicación deserializa el JSON editado y guarda una copia revisada, sin sobrescribir el archivo original. Solo entonces se habilita el diagrama y el modelo confirmado se ofrece como referencia para la validación.

Los cambios en el prompt o en el LLM invalidan los resultados generados a partir de esas entradas, pero no un modelo cargado desde un archivo local ni su revisión. Cambiar el texto del enunciado sí invalida el modelo asociado, para evitar conservar una referencia de otra práctica. La distinción entre ambos orígenes se mantiene en el contexto persistente del docente (apartado 7.7).

#### 7.3.4. Determinación del tipo de relación desde el enunciado

A diferencia del análisis del código (apartado 7.2.2), en el enunciado no hay instrucciones `new` que observar: el tipo de relación se decide por **lo que declara el texto**. El LLM aplica las reglas incluidas en el prompt:

| Lo que indica el enunciado | Tipo de relación |
|----------------------------|------------------|
| Declara que la relación es de composición. Si una sección la anuncia, se aplica a las relaciones concretas que enumera, aunque no se repita el término. | Composición |
| Declara expresamente que es de agregación. | Agregación |
| El destino es una enumeración. | Asociación |
| Cualquier otra referencia a una clase del proyecto. | Asociación; si la semántica es dudosa, con confianza `LOW` y un aviso `AMBIGUO` |

La confianza es `HIGH` cuando el texto declara la semántica, `MEDIUM` cuando se deduce de un ejemplo y `LOW` cuando es dudosa.

**Ejemplo (práctica del gimnasio).** Las tres relaciones por atributo se obtienen como composición porque el enunciado las denomina así:

| Relación | Texto del enunciado |
|----------|---------------------|
| `Socio → FichaSocio` | «encapsular la ficha como una clase independiente y relacionarla con el socio mediante composición» |
| `Socio → Sesion` | «Se trata de relaciones de composición dado que las sesiones forman parte del socio como uno de sus atributos» |
| `MiGym → Socio` | «Lo mismo para el problema de composición entre MiGym y Socio» |

**Diferencia con el criterio UML.** Este enunciado emplea «composición» en un sentido amplio, el de que un objeto tenga como atributo otros objetos, y la menciona incluso para atributos de tipo `Date` o `String`. En UML, la composición implica además que la parte depende del todo. El modelo del enunciado refleja lo que declara el texto, por lo que puede diferir del modelo extraído del código, que sigue un criterio conservador: si en la solución la ficha, las sesiones o los socios se reciben también desde fuera de su propietario, la relación se extrae como asociación. En ese caso la validación pide al docente que elija el tipo en la revisión del modelo CRUD, antes de generarlo (apartado 7.2.2).

Estas reglas son instrucciones al LLM, no un algoritmo determinista: la respuesta puede no respetarlas y el docente debe revisarla antes de confirmar el modelo.

### 7.4. Validación de modelos

El informe de validación contrasta la gestora esperada con la seleccionada en el código cuando el enunciado la especifica. Una discrepancia, una expectativa ambigua o una detección de baja confianza pueden dejar pendiente una revisión de la gestora antes de generar la interfaz. Por ello, el informe distingue entre `valid` (el modelo cumple los requisitos estructurales) y `readyForCrud` (además, no quedan confirmaciones pendientes). Un modelo puede ser estructuralmente válido sin estar todavía preparado para generar el CRUD.

### 7.5. Aplicación de escritorio y simulación CRUD

La sección CRUD de la aplicación tiene dos pasos: revisar el modelo (confirmar relaciones y clase gestora) y **simular el CRUD**. El segundo se habilita solo cuando la revisión está completa o el modelo ya estaba preparado.

#### 7.5.1. Estrategia: ejecutar el código del alumno

No se genera código fuente para cada solución. La aplicación compila los fuentes con `javax.tools`, los carga en un *class loader* propio y construye la interfaz en tiempo de ejecución. El modelo revisado aporta la semántica (gestora, composiciones, métodos que modifican colecciones) y el código aporta el comportamiento.

Todo ello está en el módulo `crud`, separado de JavaFX. La interfaz `CrudRuntime` solo intercambia identificadores de objeto y valores simples; la implementación actual, `LocalCrudRuntime`, se ejecuta en el mismo proceso que la aplicación. Así podrá sustituirse por otra que ejecute el código en un proceso aparte sin rehacer las pantallas.

**Los cambios de estado solo se hacen llamando a constructores y métodos del alumno.** La reflexión se usa únicamente para leer. Con ello se respetan sus validaciones: si un método rechaza un duplicado, la interfaz lo refleja.

#### 7.5.2. Operaciones CRUD en la interfaz

| Operación | Cómo se ofrece |
|---|---|
| Crear | «+ Crear» por cada clase instanciable; formulario generado a partir del constructor elegido. La gestora (★) aparece primero. |
| Leer | Lista de objetos (`Usuario#1`) y panel con atributos, colecciones y enlaces para navegar entre objetos. |
| Modificar | «Editar» en los atributos con setter (el resto, 🔒) y botones para invocar los métodos. |
| Eliminar | Confirmación previa. Se rechaza si otros objetos referencian al eliminado; las partes de una composición se eliminan con el todo. |

Un historial muestra cada operación, su resultado, las excepciones y la salida por consola.

#### 7.5.3. Relaciones entre objetos

- **0..1 o 1:** el formulario permite elegir un objeto compatible (incluidas subclases), crear uno nuevo o, si es opcional, dejarlo sin valor.
- **Colecciones (0..N):** «Añadir» (objeto existente), «Crear y añadir» (a partir de sus datos) y «Quitar» por elemento.

Los métodos de cada colección se identifican primero por la evidencia del modelo (llaman a `add` o `remove` sobre el atributo) y, en su defecto, por su nombre y parámetros. Un método que recibe un elemento junto a otros datos no se considera un alta. Si no se encuentra ninguno, la colección es de solo lectura; si un método se ejecuta sin cambiar nada (duplicado o elemento inexistente), se avisa.

#### 7.5.4. Limitaciones

- La eliminación es simulada: la aplicación descarta sus referencias, Java no destruye objetos explícitamente.
- Cada operación tiene un límite de 5 segundos, pero un bucle infinito no puede interrumpirse desde el mismo proceso, y `System.exit` cerraría la aplicación. Solo debe ejecutarse código de confianza.
- No hay aislamiento de seguridad ni entrada por teclado (`System.in` está vacío).
- Requiere un JDK y que el código compile; no se admiten dependencias externas.
- La identificación por nombres de los métodos de colección es heurística.

Como trabajo futuro, se plantea ejecutar el código en un proceso Java sin interfaz gráfica, que permitiría detenerlo y reiniciarlo.

### 7.6. Implementación de la autenticación

#### 7.6.1. Componentes y dependencias

La implementación se encuentra en el paquete `com.crud2gui.authenticator.entraid`, dentro del módulo `authenticator`. Su dependencia principal es `com.microsoft.azure:msal4j`, cuya versión declarada actualmente es `1.19.1`. El módulo utiliza Jackson para interpretar los datos JSON de identidad y depende de `common` para resolver la configuración mediante `DotEnv`.

| Componente | Responsabilidad |
| --- | --- |
| `AuthenticatorConfig` | Representa la configuración inmutable, comprueba los parámetros obligatorios y valida que el retorno sea una URI HTTP de loopback. |
| `EntraIdAuthenticator` | Construye el cliente público MSAL, inicia el acceso interactivo, permite limpiar su caché y obtiene la URL de cierre de sesión. |
| `IdTokenClaims` | Lee el payload del ID token obtenido en el flujo MSAL y transforma sus claims en la identidad de la aplicación. |
| `AuthenticatedUser` | Transporta el identificador de usuario, nombre, tenant, roles y expiración disponibles, sin exponer el token. |
| `LoginController` | Coordina la vista de acceso con el autenticador y comunica el resultado a la aplicación de escritorio. |
| `Crud2GuiDesktopApp` | Selecciona el panel según los roles y coordina la elección de contexto y el cierre de sesión. |

`IdTokenClaims` no realiza una validación criptográfica independiente de la firma del JWT. Su función es interpretar los datos recibidos del flujo de MSAL; no constituye un verificador general de tokens ni debe utilizarse para aceptar tokens de procedencia arbitraria.

#### 7.6.2. Configuración de acceso

`AuthenticatorConfig.fromEnvironment()` obtiene los parámetros de `DotEnv`. La resolución sigue la precedencia descrita en el apartado 7.1.1: variables de entorno del sistema, propiedades Java (`-D`), valores de `.env.private`, valores de `.env.public` y, finalmente, los valores predeterminados. Para combinar los ficheros, se carga primero `.env.public` y después `.env.private`, por lo que las claves privadas sobrescriben las públicas si se repiten.

| Variable | Finalidad | Valor predeterminado |
| --- | --- | --- |
| `AZURE_CLIENT_ID` | Identifica el registro de la aplicación en Entra ID. | Obligatoria, sin valor predeterminado. |
| `AZURE_TENANT_ID` | Identifica el tenant mediante su ID o dominio. | Obligatoria, sin valor predeterminado. |
| `AZURE_REDIRECT_URI` | Establece el callback HTTP de loopback. | `http://localhost` |
| `AZURE_SCOPES` | Define los ámbitos solicitados, separados por espacios o comas. | `openid profile email` |

La aplicación de escritorio admite además `AZURE_AUTH_BROWSER=webview|system`, con `webview` como valor predeterminado. Esta opción pertenece a la presentación de la interfaz y no modifica el protocolo OAuth utilizado por MSAL4J.

El identificador de cliente y el del tenant son parámetros públicos, no credenciales secretas. La memoria documenta sus funciones sin reproducir los valores concretos del entorno. La configuración de esta autenticación no requiere contraseñas ni secretos de cliente.

La externalización de estos parámetros en los ficheros `.env.public` y `.env.private` evita acoplar la configuración al código y facilita reutilizar el módulo `authenticator` en los distintos componentes del proyecto. Ninguno de esos ficheros debe incluir contraseñas de usuario ni un secreto de cliente.

En Entra ID es necesario registrar la aplicación como cliente público de escritorio, configurar la URI de retorno y definir y asignar los roles `alumno` y `docente`. La configuración local debe ser coherente con ese registro.

Para las pruebas del TFG se creó un tenant de Microsoft Entra ID (antes Azure Active Directory) independiente de cualquier suscripción de Azure y sin coste. En el portal aparece como **Entra ID Demo**, con dominio principal `crud2gui.onmicrosoft.com`. En ese directorio se registró **CRUD2GUI** como aplicación de inquilino único (*single tenant*), por lo que admite la autenticación de identidades de ese directorio. El registro establece la relación de confianza con la plataforma de identidad de Microsoft, que verifica las credenciales; CRUD2GUI no solicita ni almacena las contraseñas. La aplicación empresarial correspondiente se crea para administrar las asignaciones de usuarios y roles. El identificador de aplicación se configura localmente como `AZURE_CLIENT_ID` y el tenant mediante `AZURE_TENANT_ID`; la memoria no reproduce sus valores.

En el registro de aplicación se definieron los roles **Alumno** y **Docente**, habilitados para asignarse a usuarios o grupos. Después, desde **Aplicaciones empresariales > CRUD2GUI > Usuarios y grupos**, se asignó el rol Alumno a la cuenta de prueba «Alumno UNED» y el rol Docente a «Docente UNED». Tras la autenticación, Entra ID incluye los roles asignados en el token de identidad y la aplicación los utiliza para determinar el perfil y seleccionar el panel; el nombre o el correo de la cuenta no determinan por sí mismos el perfil.

##### Evidencias de configuración en Azure

![Página de bienvenida de Azure con la opción de iniciar una prueba gratuita.](img/image-1794360360026.png)

*Figura 7.1. Página de bienvenida de Azure desde la que se inicia el entorno de prueba.*

![Listado de aplicaciones empresariales con el registro CRUD2GUI localizado.](img/image-1794360063730.png)

*Figura 7.2. Aplicación empresarial CRUD2GUI localizada en el tenant de pruebas; se muestra su identificador de aplicación.*

![Información general de la aplicación empresarial CRUD2GUI.](img/image-1794360446914.png)

*Figura 7.3. Vista general de CRUD2GUI con sus propiedades e identificadores.*

![Roles de aplicación Alumno y Docente definidos para CRUD2GUI.](img/image-1794362283935.png)

*Figura 7.4. Roles de aplicación habilitados para asignación a usuarios o grupos.*

![Selector de roles durante la asignación de un usuario a la aplicación empresarial.](img/image-1794361236274.png)

*Figura 7.5. Selector de roles disponible al asignar usuarios a la aplicación empresarial.*

![Usuarios de prueba y roles asignados a CRUD2GUI.](img/image-1794361185978.png)

*Figura 7.6. Asignaciones de las cuentas de prueba a los roles Alumno y Docente en CRUD2GUI.*

#### 7.6.3. Acceso asíncrono e integración gráfica

`EntraIdAuthenticator` construye una `PublicClientApplication` con la autoridad del tenant configurado. El método `authenticate()` devuelve un `CompletableFuture<AuthenticatedUser>` y utiliza `InteractiveRequestParameters` con `Prompt.LOGIN`, los ámbitos configurados y un tiempo de espera del callback de 180 segundos.

La acción `OpenBrowserAction` presenta la autorización según el modo configurado. En `webview`, se conecta con `LoginView.showEmbeddedBrowser`; en `system`, utiliza `HostServices.showDocument` para abrir el navegador predeterminado. `LoginController` muestra el estado de espera y procesa la finalización mediante `Platform.runLater`, evitando bloquear el hilo gráfico durante la operación. Si se produce un error de acceso, se restablece la vista con un estado de fallo; si la configuración inicial no es válida, se informa del problema sin iniciar el flujo.

La integración del navegador se limita a presentar la URL de autorización: la aplicación no interpreta parámetros OAuth ni extrae códigos o tokens de la URL. En modo `webview`, la acción sustituye el formulario por un `WebView` JavaFX y carga allí la página de Microsoft. En modo `system`, se solicita a JavaFX que abra la URL en el navegador predeterminado. En ambos casos MSAL4J gestiona el callback loopback y el canje del código de autorización.

Después de la autenticación, Entra ID redirige el navegador a la URI HTTP de loopback configurada, normalmente `http://localhost`. MSAL4J espera ese retorno y procesa el callback local para completar el flujo y el canje del código de autorización; dicho callback no es un endpoint remoto ni un servidor funcional de CRUD2GUI. `SystemBrowserOptions` configura las plantillas `auth_success_page.html` y `auth_error_page.html` como mensajes de respuesta del callback. El contenido de éxito se completa con un texto según el navegador elegido: en `system` indica que se vuelva a CRUD2GUI y se cierre la pestaña; en `webview` indica que la aplicación continuará. MSAL4J se encarga del protocolo y la aplicación recibe el resultado asíncrono como una identidad, sin inspeccionar el contenido de la página ni exponer el token al controlador de acceso.

La lectura de identidad utiliza `oid` o, en su defecto, `sub` como identificador. También obtiene los claims disponibles de nombre de usuario, nombre visible, tenant, roles y expiración. Las plantillas `auth_success_page.html` y `auth_error_page.html` se utilizan para presentar el resultado del callback; no sustituyen la página de identificación alojada por Microsoft.

#### 7.6.3.1. Modos de presentación del navegador

La clase `AuthenticationBrowserMode` define dos estrategias para presentar la página de identificación de Microsoft:

**Modo WEBVIEW (embebido):**

El navegador se integra dentro de la ventana de CRUD2GUI como un componente `WebView` JavaFX.

- **Implementación:** `LoginView.showEmbeddedBrowser()` sustituye el formulario de inicio por un `WebView` que carga la URL de autorización. El usuario interactúa con la página de Microsoft sin abandonar la aplicación.
- **Ventajas:** Experiencia integrada, no requiere cambiar de aplicación, el usuario percibe un flujo continuo.
- **Limitaciones:** 
  - El soporte de características de seguridad avanzadas (SSO, MFA, acceso condicional) depende de las capacidades del `WebView` en el entorno de ejecución.
  - La validación de certificados SSL y algunos plugins del navegador pueden no estar disponibles.
  - Políticas de seguridad del tenant que requieren navegador específico o versión pueden no cumplirse.
- **Casos de uso:** Entornos internos, pruebas, usuarios con conexión confiable.

**Modo SYSTEM (navegador predeterminado):**

La aplicación delega la presentación al navegador predeterminado del sistema operativo.

- **Implementación:** `Crud2GuiDesktopApp.getHostServices().showDocument()` abre la URL en el navegador del usuario. CRUD2GUI permanece en segundo plano esperando el retorno al callback loopback.
- **Ventajas:**
  - Aprovecha todas las capacidades del navegador instalado: SSO, MFA, certificados cliente, extensiones, gestor de contraseñas.
  - Mejor compatibilidad con políticas de acceso condicional y autenticación multifactor.
  - Soporta navegadores específicos que el entorno institucional requiera.
- **Limitaciones:**
  - El usuario cambia de aplicación, posible distracción.
  - No se puede confirmar que el navegador completó el cierre de sesión (ver sección 7.6.4).
  - Requiere que el navegador esté correctamente configurado en el sistema.
- **Casos de uso:** Entornos institucionales o de producción con requisitos de seguridad avanzados.

**Configuración:**

La variable de entorno `AZURE_AUTH_BROWSER` selecciona el modo:
- `webview` (valor predeterminado si se omite)
- `system`

La clase `AuthenticationBrowserMode.parse()` normaliza la entrada y `fromEnvironment()` consulta la configuración durante el inicio de la aplicación. Un valor inválido provoca una excepción que se reporta en el formulario de login como error de configuración.

**Implicaciones para Entra ID:**

Ambos modos utilizan el mismo protocolo OAuth y PKCE gestionados por MSAL4J. La diferencia es solo en la presentación de la interfaz de usuario. Las páginas de éxito y error se personalizan según el modo: en `system` se recomienda cerrar la pestaña y volver a CRUD2GUI; en `webview` se indica que la aplicación continuará automáticamente.

#### 7.6.4. Cierre de sesión

El método `clearAccounts()` elimina las cuentas de la caché MSAL en memoria. Esta limpieza no basta para cerrar la sesión web del proveedor, por lo que se solicita también el cierre remoto a Entra ID.

En modo `webview`, `LogoutView` carga el endpoint de cierre con `AZURE_REDIRECT_URI` y confirma el resultado al detectar la navegación de retorno; si no se produce en 120 segundos, vuelve al acceso con una advertencia. En modo `system`, la aplicación abre el endpoint sin URI de retorno y vuelve al acceso inmediatamente: no puede observar la navegación ni confirmar que el navegador externo haya completado el cierre. La implementación actual no incorpora persistencia de la caché MSAL en disco ni debe confundirse esa caché con los ficheros del contexto de trabajo.

### 7.7. Gestión del contexto de trabajo

El contexto de trabajo conserva el estado de cada usuario a través de múltiples sesiones de la aplicación. Permite que un alumno o un docente reinicien su sesión sin perder las referencias a los ficheros utilizados en las etapas de extracción de código, análisis de modelos y validación.

#### 7.7.1. Interfaz y abstracción del contexto

La interfaz `WorkflowContext` define el contrato común que deben cumplir todos los contextos, independientemente del perfil del usuario. Sus responsabilidades principales son:

- Gestionar las rutas seleccionadas en cada etapa: carpeta de código fuente, modelos Java, modelos del enunciado y reportes de validación.
- Distinguir entre selecciones manuales y sugerencias automáticas generadas por la aplicación.
- Invalidar dependencias cuando cambia una entrada (por ejemplo, al cambiar la carpeta de código, invalidar los modelos derivados).
- Proporcionar métodos de consulta que solo retornan rutas válidas: archivos regulares, legibles y existentes.

Las operaciones principales de `WorkflowContext` son:

| Método | Responsabilidad |
| --- | --- |
| `selectCodeFolder(Path)` | Registra la carpeta de código fuente. Invalida modelos derivados y reportes. |
| `recordCodeModel(Path)` | Registra un modelo JSON generado desde análisis de código. |
| `selectJavaModel(Path)`, `selectInferredModel(Path)` | Marcan una selección manual del usuario. |
| `getSelectedJavaModel()`, `getSelectedInferredModel()` | Devuelven la ruta del modelo seleccionado si es válida. |
| `recordValidationReport(Path, ValidationStatus)` | Registra el resultado y estado de la última validación. |
| `getValidationReport()`, `getValidationStatus()` | Recuperan el reporte y su estado persistido. |

Además del contrato común, `TeacherWorkflowContext` dispone de operaciones específicas para el modelo del enunciado:

| Método | Responsabilidad |
| --- | --- |
| `recordGeneratedStatementModel(Path)` | Registra un modelo obtenido mediante LLM, pendiente de confirmación. |
| `recordLocalStatementModel(Path)` | Registra un modelo importado desde un JSON local, independiente del prompt y del LLM. |
| `isStatementModelLocal()` | Identifica el origen local para aplicar las reglas de invalidación. |
| `recordConfirmedStatementModel(Path)` | Registra la copia revisada y la ofrece como referencia para validar. |

#### 7.7.2. Persistencia del contexto

Las implementaciones concretas `StudentWorkflowContext` y `TeacherWorkflowContext` persisten el estado en archivos JSON utilizando Jackson. El contexto de cada usuario se almacena en una carpeta privada bajo la carpeta del usuario del sistema operativo, identificado por el identificador de objeto (OID) de su cuenta.

**Ubicación y nombre de archivo:**

```
${HOME}/.crud2gui/student-workflows/${SHA256(userId)}.json
${HOME}/.crud2gui/teacher-workflows/${SHA256(userId)}.json
```

El identificador se hashea con SHA-256 para evitar exponer directamente el OID del usuario en el nombre del archivo. El archivo JSON contiene un versionado para permitir evoluciones futuras del formato de persistencia.

**Estructura del archivo de contexto:**

```json
{
  "version": 1,
  "codeFolder": "/ruta/absoluta/carpeta/codigo",
  "codeModel": "/ruta/absoluta/modelo/generado.json",
  "selectedJavaModel": "/ruta/absoluta/modelo/java.json",
  "javaModelManual": true,
  "selectedInferredModel": "/ruta/absoluta/modelo/enunciado.json",
  "inferredModelManual": false,
  "validationReport": "/ruta/absoluta/reporte/validacion.json",
  "validationStatus": "READY_FOR_CRUD",
  "fileHashes": {
    "/ruta/absoluta/modelo/generado.json": "44136fa355b3678a1146ad16f7e8649e94fb4fc21fe77e8310c060f61caaff8a"
  }
}
```

El objeto `fileHashes` asocia cada archivo registrado con su huella SHA-256 y también puede
contener la huella agregada de la carpeta de código. Al cargar el contexto, se vuelve a calcular
la huella correspondiente y se compara con la guardada para detectar cambios.
Los contextos de prueba anteriores que no incluyen este objeto se ignoran.

La carpeta de código seleccionada también se registra en `fileHashes`. Su huella agregada se
calcula a partir de las rutas relativas y del SHA-256 del contenido de todos los archivos
`.java` encontrados recursivamente. Las rutas se ordenan de forma determinista antes del
cálculo, de modo que se detectan cambios de contenido, archivos añadidos o eliminados y
renombrados. Los archivos que no sean Java no intervienen en esta huella. Al volver a cargar
el contexto se repite el cálculo; la huella original se conserva como referencia si se detectan
cambios.

**Campos específicos del contexto docente:**

En el contexto docente también se guardan las entradas de la inferencia, el modelo obtenido y su revisión. Por ejemplo, un modelo importado y posteriormente confirmado incorpora estos campos:

```json
{
  "selectedStatementText": "/ruta/absoluta/enunciado.txt",
  "generatedStatementModel": "/ruta/absoluta/modelo-local.json",
  "statementModelLocal": true,
  "confirmedStatementModel": "/ruta/absoluta/modelo-local-revisado.json"
}
```

El campo `statementModelLocal` conserva la procedencia incluso después de confirmar el modelo. Su valor es `false` para un modelo generado mediante LLM. Es un campo opcional del formato de versión 1: si no aparece en un contexto anterior, se interpreta como `false`, sin intentar deducir el origen a partir del nombre del archivo. Se persisten referencias y procedencia, no las modificaciones del editor que todavía no se hayan guardado.

**Procesos de persistencia:**

- **Lectura (`load()`):** Al construir un contexto, se carga el archivo si existe. La versión se comprueba; si no coincide, se registra una advertencia y se ignora el archivo. Las excepciones de lectura se registran como advertencias y la aplicación continúa con un contexto vacío.

- **Escritura (`persist()`):** Cada modificación de estado dispara una persistencia. Se utiliza un archivo temporal en el mismo directorio que se renombra atómicamente al archivo destino, reduciendo el riesgo de corrupción si el proceso se interrumpe. Si el sistema no soporta renombrado atómico, se utiliza un renombrado convencional con reemplazo. Las excepciones se registran como advertencias y se intenta limpiar el archivo temporal.

**Validación de rutas:**

Los métodos de consulta (`getSelectedJavaModel()`, `getValidationReport()`, etc.) verifican que las rutas retornadas apunten a archivos regulares, legibles y existentes. Si una ruta almacenada ya no es válida (archivo eliminado, permisos revocados), se retorna `null`. Esta validación se realiza en tiempo de lectura, no en tiempo de persistencia, permitiendo que los usuarios eliminen archivos sin necesidad de actualizar el contexto.

#### 7.7.3. Ciclo de vida del contexto en la aplicación

El contexto se crea y se gestiona en el siguiente flujo:

1. **Autenticación exitosa:** `Crud2GuiDesktopApp.showAuthenticatedArea()` crea una instancia `StudentWorkflowContext` o `TeacherWorkflowContext` pasando el identificador de objeto del usuario autenticado.

2. **Selección de contexto:** Si `hasSavedContext()` retorna verdadero, se presenta `WorkflowContextChoiceView`. El usuario puede:
   - **Mantener contexto:** Continúa inmediatamente al panel con el contexto restaurado.
   - **Reiniciar contexto:** Llama a `reset()` para limpiar todas las referencias guardadas, luego abre el panel.

3. **Operación en el panel:** Las secciones del panel (`StudentDashboardView`, secciones específicas como `ModelFromCodeSection`) reciben el contexto como parámetro constructor y lo utilizan para:
   - Cargar y presentar las rutas guardadas.
   - Actualizar el contexto cuando el usuario selecciona archivos o genera modelos.
   - Invalidar dependencias cuando cambian entradas clave.

4. **Cierre de sesión:** Al cerrar sesión, el contexto persiste su estado final. La próxima autenticación del usuario recuperará ese contexto si aún existe y es válido.

**Invariantes del contexto:**

- Un cambio en la carpeta de código invalida: modelos generados, selecciones de Java si no son manuales, selecciones de enunciado y reportes.
- Una nueva selección manual de modelo invalida: reportes de validación.
- Un reporte nuevo captura el estado de validación (`ValidationStatus`) de ese momento.
- Cambiar el prompt, el proveedor o el modelo LLM invalida el modelo del enunciado generado mediante LLM, su revisión y la validación dependiente. Si el origen es local, conserva esos resultados.
- Cambiar el texto del enunciado invalida el modelo asociado y sus resultados dependientes, incluido el caso de origen local.
- Sustituir un modelo local por otro generado mediante LLM restablece la dependencia respecto al prompt y al LLM. Reiniciar el contexto elimina también la marca de origen local, sin borrar los archivos.

#### 7.7.4. Integración con las secciones del panel

Cada sección de trabajo recibe el contexto en su constructor. Por ejemplo:

```java
new ModelFromCodeSection(workflow)
new ModelValidationSection(workflow)
new CrudSection(workflow)
```

Las secciones leen el contexto para inicializar su estado (mostrar rutas guardadas) y lo modifican cuando el usuario actúa:
- Selección de carpeta: `workflow.selectCodeFolder(path)`
- Generación de modelo: `workflow.recordCodeModel(path)`
- Selección manual: `workflow.selectJavaModel(path)` o `workflow.selectInferredModel(path)`
- Finalización de validación: `workflow.recordValidationReport(path, status)`

La abstracción mediante `WorkflowContext` permite que nuevas secciones se integren sin conocer detalles de persistencia o estructura de archivos.

#### 7.7.5. Limitaciones y consideraciones de seguridad

- Los archivos de contexto almacenan rutas absolutas de carpetas locales. Su portabilidad entre máquinas o usuarios es limitada.
- El hasheo del OID en el nombre de archivo protege la privacidad del usuario en un directorio compartido, pero no cifra el contenido. Las rutas absolutas se guardan en texto plano.
- No existe cifrado del archivo de contexto. Para entornos con requisitos de seguridad elevados, podría considerarse cifrar el archivo o limitar sus permisos al usuario propietario.
- El contexto no persiste la sesión de autenticación; es independiente de la caché MSAL. Mantener un contexto guardado no dispensa de volver a autenticarse.

## 8. Implementación de la interfaz con JavaFX

La interfaz de usuario de CRUD2GUI está construida con JavaFX, el framework moderno de Java para aplicaciones de escritorio. Este capítulo documenta cómo se estructuran las vistas, controladores y la navegación entre pantallas, incluyendo la integración con la autenticación y el contexto de trabajo.

### 8.0. Decisiones arquitectónicas: JavaFX y ausencia de FXML

#### 8.0.1. ¿Por qué JavaFX?

Se eligió **JavaFX** como framework de interfaz gráfica por las siguientes razones:

1. **Framework moderno nativo de Java**: JavaFX es el sucesor oficial de Swing, optimizado para aplicaciones desktop modernas con soporte para CSS, animaciones y efectos.

2. **Desacoplamiento de módulos**: La arquitectura de CRUD2GUI separa el módulo `authenticator` (que no depende de JavaFX) del módulo `desktop-app` (que implementa la interfaz). Esta separación permite reutilizar el autenticador en otros contextos (CLI, web, etc.) sin dependencias de frameworks de UI.

3. **Interfaz altamente dinámica**: CRUD2GUI requiere cambios frecuentes de estructura en runtime:
   - `LoginView` reemplaza formulario ↔ `WebView` (navegador embebido) ↔ formulario de nuevo
   - `DashboardView` intercambia secciones dinámicamente sin reconstruir la ventana
   - Secciones cargan modelos y reportes dinámicamente según estado del usuario
   
   JavaFX facilita estos cambios mediante `scene.setRoot()` y `getChildren().setAll()`, operaciones triviales que serían complejas con otros frameworks.

4. **Facilita testing**: Las vistas son clases Java normales que extienden contenedores JavaFX estándar. No requieren herramientas especiales para testing; se pueden instanciar y verificar directamente:
   ```java
   @Test
   void testLoginViewCreation() {
       LoginView view = new LoginView();
       assertTrue(view.getChildren().size() > 0);
   }
   ```

5. **Integración con contexto de trabajo**: El patrón de inyección de `WorkflowContext` en constructores es natural en Java, permitiendo que cada vista acceda a estado persistido sin overhead de reflexión:
   ```java
   public ModelFromCodeSection(WorkflowContext workflow) {
       this.workflow = workflow;
       Path folder = workflow.getSelectedCodeFolder();
   }
   ```

#### 8.0.2. ¿Por qué NO FXML?

FXML es un lenguaje XML declarativo para definir interfaces JavaFX. CRUD2GUI deliberadamente **no usa FXML**, por las siguientes razones:

1. **Interfaz altamente dinámica incompatible con XML**: FXML se diseñó para interfaces relativamente estáticas. Los cambios dinámicos frecuentes de CRUD2GUI requerirían:
   - Cargar/descargar múltiples archivos FXML en runtime
   - Lógica de controlador para gestionar transiciones
   - Switch statements para seleccionar qué FXML mostrar
   
   El enfoque 100% Java actual es más simple y eficiente.

2. **Inyección de dependencias compleja**: Con FXML, inyectar `WorkflowContext` requeriría complejidad adicional. Con Java puro, el constructor simplifica todo.

3. **Performance**: FXML requiere parseo XML y reflexión en tiempo de ejecución. El enfoque Java puro es más directo (compilación a bytecode sin pasos intermedios).

4. **Type-safety en compilación**: Con Java puro, los errores de creación de UI se detectan en tiempo de compilación. Con FXML, muchos errores aparecen en runtime.

5. **Testing sin overhead**: Instanciar vistas para testing es trivial en Java. Con FXML, los tests requerirían `FXMLLoader` y reflexión.

6. **Patrón UiComponents mitiga verbosidad**: Para reducir la verbosidad de código Java, CRUD2GUI implementó una **factoría de componentes** (`UiComponents`) que encapsula la creación de controles estándar, proporcionando brevedad similar a FXML sin sacrificar control, type-safety y testabilidad.

**Conclusión**: La ausencia de FXML es una decisión deliberada que prioriza **flexibilidad dinámica, testabilidad y type-safety** sobre **prototipado visual rápido**, apropiado para una aplicación con interfaz altamente dinámica como CRUD2GUI.

### 8.1. Arquitectura general de la interfaz

La aplicación JavaFX sigue un patrón de capas basado en componentes visuales que se reemplazan dinámicamente en la `Scene` principal:

1. **Punto de entrada (`Crud2GuiDesktopApp`)**: Extiende `javafx.application.Application` y coordina todo el ciclo de vida de la interfaz.
2. **Vistas (`*View`)**: Clases que extienden contenedores JavaFX (`VBox`, `BorderPane`, etc.) y componen la estructura visual.
3. **Controladores (`*Controller`)**: Clases que actúan como intermediarias entre las vistas y la lógica de negocio (autenticación, contexto, operaciones).
4. **Paneles de usuario (`*DashboardView`)**: Vistas especializadas para alumnos y docentes que contienen secciones navegables.
5. **Secciones (`*Section`)**: Componentes reutilizables dentro de cada panel que implementan funcionalidades específicas (contexto, modelos, validación, CRUD).

### 8.2. Flujo de navegación y cambio de raíz de escena

La navegación en CRUD2GUI no utiliza múltiples ventanas. En su lugar, reemplaza dinámicamente el nodo raíz (`root`) de la `Scene` compartida. Este patrón simplifica la gestión de estado y permite transiciones fluidas:

```
Crud2GuiDesktopApp.start(stage)
    ↓ Crea Scene con LoginView
    ↓ 
Crud2GuiDesktopApp.configureLogin()
    ↓ Lee configuración de Entra ID, construye autenticador
    ↓ 
LoginController espera resultado de autenticación
    ↓ [Éxito] AuthenticatedUser con roles
    ↓
Crud2GuiDesktopApp.showAuthenticatedArea()
    ↓ Selecciona workflow (TeacherWorkflowContext o StudentWorkflowContext)
    ↓
Crud2GuiDesktopApp.showContextChoice()
    ↓ ¿Tiene contexto guardado?
    ├─→ [No] → Abre DashboardView directamente
    └─→ [Sí] → WorkflowContextChoiceView (conservar o reiniciar)
        ↓
        DashboardView (TeacherDashboardView o StudentDashboardView)
        ↓ Contiene menú lateral + contenido central (secciones)
```

Cada transición reemplaza `scene.setRoot(newView)`, preservando la `Stage` y la `Scene`, pero no el estado visual anterior (a menos que la vista lo mantenga internamente, como en `DashboardView` con su mapa de secciones).

### 8.3. Punto de entrada: `Crud2GuiDesktopApp`

**Responsabilidades principales:**

- Construir la ventana inicial y cargar hoja de estilos.
- Coordinar la lectura de variables de entorno y configuración de Entra ID.
- Gestionar transiciones entre login, selección de contexto y paneles de usuario.
- Orquestar el cierre de sesión y retorno al login.

**Métodos clave:**

| Método | Responsabilidad |
| --- | --- |
| `start(Stage)` | Crea `LoginView` con `Scene`, aplica estilos, inicia la interfaz. |
| `configureLogin()` | Lee `AuthenticatorConfig`, crea `EntraIdAuthenticator`, configura `LoginController`. |
| `showAuthenticatedArea()` | Selecciona workflow según roles del usuario, decide si mostrar selección de contexto. |
| `showContextChoice()` | Muestra `WorkflowContextChoiceView` si hay contexto guardado, o abre `DashboardView` directamente. |
| `signOut()` | Limpia caché MSAL, llama a logout remoto de Microsoft, retorna al login. |
| `returnToLogin()` | Restaura `LoginView` y muestra alerta si el logout remoto no se confirmó. |

**Modos de autenticación:** Se controlan mediante dos constantes que personalizan los mensajes de éxito:

- `SYSTEM_BROWSER_SUCCESS_MESSAGE`: "Ya puedes volver a CRUD2GUI y cerrar esta pestaña." — para navegador del SO.
- `WEBVIEW_SUCCESS_MESSAGE`: "La aplicación continuará automáticamente." — para navegador embebido.

### 8.4. Vista de login: `LoginView` y `LoginController`

**`LoginView` (VBox):**

Presenta el formulario de acceso con controles de estado progresivo:

- **Estado inicial:** Botón "Iniciar sesión con Microsoft", mensaje de bienvenida.
- **Durante autenticación:** Botón deshabilitado, indicador de progreso visible, mensaje "Iniciando autenticación...".
- **Fallo de autenticación:** Restaura formulario, habilita botón, muestra mensaje de error.
- **Autenticación exitosa (sin rol):** Restaura formulario, advierte que la cuenta no tiene rol Alumno ni Docente.
- **Navegador embebido:** Reemplaza formulario por `WebView` que carga la URL de autorización de Entra ID.

![Vista JavaFX de acceso a CRUD2GUI con el mensaje mostrado tras un intento de inicio de sesión fallido.](img/inicio-sesion-javafx-error.png)

*Figura 8.2. Pantalla de acceso a CRUD2GUI en JavaFX tras un fallo de autenticación.*

La vista no conoce detalles de MSAL ni la configuración de Entra ID; delega toda la lógica de autenticación en `LoginController`.

**`LoginController`:**

Intermedia entre la vista, el autenticador MSAL y la navegación:

- Vincula el botón de acceso a la invocación del autenticador.
- Captura el resultado de autenticación (`AuthenticatedUser` o excepción).
- Llama a `showAuthenticatedArea()` si la autenticación es exitosa.
- Invoca `showFailure()` en la vista si falla.

#### Conceptos de autenticación y autorización

**OAuth 2.0**

OAuth 2.0 es un estándar de autorización delegada (RFC 6749) que permite a una aplicación obtener acceso limitado a un recurso protegido en nombre de un usuario, sin recibir sus credenciales. Define cuatro roles: el propietario del recurso (normalmente, el usuario), el cliente que solicita el acceso (CRUD2GUI), el servidor de autorización que autentica al usuario y emite tokens (Microsoft Entra ID) y el servidor de recursos que expone la API protegida. El cliente presenta a esa API un *access token*, limitado a la audiencia y los permisos solicitados mediante *scopes*. OAuth 2.0 describe la autorización, pero por sí solo no define cómo obtiene el cliente información normalizada sobre la identidad del usuario.

Los scopes predeterminados de CRUD2GUI son `openid profile email`. En la implementación actual, el módulo utiliza el ID token para construir la identidad y no consume el *access token* para invocar una API protegida.

**OpenID Connect**

OpenID Connect (OIDC) añade una capa de identidad sobre OAuth 2.0. El cliente solicita autenticación incluyendo el scope `openid` y recibe un *ID token* en formato JWT firmado por el proveedor de identidad, con *claims* sobre la autenticación y el usuario, como su identificador o nombre. Si se han asignado roles de aplicación, Entra ID puede incluirlos en el claim `roles`. CRUD2GUI lee esos roles para seleccionar el panel de Docente o Alumno; si no hay ninguno de los dos, muestra un aviso y no abre esos paneles.

**PKCE**

PKCE (*Proof Key for Code Exchange*, RFC 7636) refuerza el flujo de código de autorización, especialmente en clientes públicos —como las aplicaciones de escritorio— que no pueden proteger un secreto de cliente. En lugar de confiar en un secreto compartido estático, vincula cada código de autorización a una prueba temporal generada para ese inicio de sesión:

1. MSAL4J genera un valor aleatorio llamado *code verifier*.
2. Calcula a partir de él un *code challenge* (mediante SHA-256) y lo incluye en la solicitud de autorización.
3. Entra ID devuelve el código de autorización a la URI de loopback registrada. El *code verifier* no se incluye en esa redirección del navegador.
4. Para canjear el código, MSAL4J envía el *code verifier* al endpoint de tokens. Entra ID comprueba que corresponde al *code challenge* inicial y, si coincide, completa el canje.

Así, interceptar únicamente el código no basta para completar el canje: también sería necesario conocer el *code verifier*.

| Estándar | Pregunta que responde | Elemento principal |
| --- | --- | --- |
| OAuth 2.0 | ¿A qué recurso y con qué permisos puede acceder el cliente? | *Access token* y *scopes* |
| OpenID Connect | ¿Quién se ha autenticado? | *ID token* |
| PKCE | ¿Cómo se vincula el canje del código con la solicitud inicial? | *Code verifier* y *code challenge* |

#### Flujo de autenticación paso a paso

La autenticación utiliza MSAL4J como cliente público y el flujo OAuth 2.0 Authorization Code con PKCE, junto con OpenID Connect para obtener la identidad.

```mermaid
sequenceDiagram
    actor Usuario
    participant App as "CRUD2GUI (JavaFX)"
    participant Auth as "EntraIdAuthenticator / MSAL4J"
    participant Entra as "Microsoft Entra ID"

    App->>Auth: Lee la configuración y crea el autenticador al arrancar
    Usuario->>App: Pulsa Iniciar sesión con Microsoft
    App->>Auth: Inicia authenticate de forma asíncrona
    Auth-->>App: Proporciona la URL de autorización mediante browserAction
    App->>Entra: Presenta el acceso en WebView o navegador del sistema
    Usuario->>Entra: Introduce sus credenciales en Microsoft
    Note over Usuario,Entra: Las credenciales no pasan por CRUD2GUI
    Entra-->>Auth: Redirige a localhost con el código de autorización
    Auth->>Entra: Intercambia el código conforme al flujo PKCE
    Entra-->>Auth: Devuelve el resultado con el ID token

    alt Autenticación correcta
        Auth->>Auth: Extrae los claims y crea AuthenticatedUser
        Auth-->>App: Completa el future con identidad y roles, no con el token
        App->>App: Platform.runLater procesa el resultado en el hilo JavaFX
        alt Tiene rol docente, con prioridad si posee ambos roles
            App->>App: Abre el panel docente
        else Tiene rol alumno
            App->>App: Abre el panel de alumno
        else No tiene un rol admitido
            App->>App: Muestra un aviso y no abre un panel
        end
    else Se produce un error
        Auth-->>App: Completa el future con el error
        App->>App: Restaura el formulario y muestra el fallo
    end
```

*Figura 8.1. Secuencia de autenticación interactiva en CRUD2GUI.*

El proceso se desarrolla en las siguientes etapas:

1. **Preparación de la aplicación.** Al iniciar CRUD2GUI, `Crud2GuiDesktopApp` lee y valida la configuración (`AZURE_CLIENT_ID`, `AZURE_TENANT_ID`, URI de retorno y scopes) y crea `EntraIdAuthenticator`. El cliente se configura como público: no se almacena un secreto de cliente.
2. **Inicio solicitado por el usuario.** Al pulsar «Iniciar sesión con Microsoft», `LoginController` muestra el estado de espera y llama a `authenticate()` sin bloquear el hilo de JavaFX.
3. **Creación de la solicitud.** `EntraIdAuthenticator` configura la petición interactiva de MSAL4J con el tenant, los scopes y el callback HTTP de loopback. MSAL4J prepara el flujo de autorización con PKCE y solicita que se presente la URL de acceso.
4. **Presentación del acceso.** La acción proporcionada por la aplicación carga esa URL en el `WebView` integrado (modo predeterminado) o la abre en el navegador del sistema (`AZURE_AUTH_BROWSER=system`). El usuario introduce sus credenciales en la página de Microsoft; CRUD2GUI no las recibe.
5. **Retorno a la aplicación.** Tras autenticar al usuario, Entra ID redirige el navegador a la URI de loopback con el código de autorización. MSAL4J atiende ese callback local y completa el intercambio del código conforme al flujo PKCE.
6. **Obtención de la identidad.** Cuando MSAL4J completa la operación, `EntraIdAuthenticator` entrega el ID token a `IdTokenClaims`, que extrae identificador, nombre de usuario, nombre visible, tenant y roles para construir un `AuthenticatedUser`. El módulo no entrega el token a la interfaz.
7. **Actualización de la interfaz y selección del perfil.** El resultado asíncrono vuelve al hilo de JavaFX. `Crud2GuiDesktopApp` abre el panel docente si está asignado ese rol; en caso contrario, abre el panel de alumno si corresponde. Si la identidad no tiene ninguno, se muestra un aviso y no se abre un panel de esos perfiles.
8. **Tratamiento de errores.** Si falla el inicio de sesión, el callback o la lectura de la identidad, el controlador restaura el formulario y muestra el estado de error. El callback tiene un tiempo máximo de espera de 180 segundos.

La aplicación confía en el resultado de autenticación de MSAL4J; `IdTokenClaims` decodifica los claims para mapearlos, pero no verifica por sí misma la firma del JWT. Por ello, esa clase no debe emplearse para validar tokens arbitrarios. Los scopes predeterminados son `openid profile email`.

#### Aplicación pública y papel de MSAL4J en CRUD2GUI

CRUD2GUI se configura como cliente público y no almacena un secreto de cliente. MSAL4J (*Microsoft Authentication Library for Java*), la biblioteca de Microsoft para integrar la autenticación en aplicaciones Java, coordina la solicitud interactiva, el callback de loopback y el canje del código. La aplicación anfitriona decide cómo presentar la URL: por defecto en el `WebView` de JavaFX o, si se configura, en el navegador del sistema. Tras completar el flujo, CRUD2GUI utiliza el ID token para crear `AuthenticatedUser`; no expone los tokens a la interfaz.

La dependencia utilizada es `com.microsoft.azure:msal4j`, declarada en el `pom.xml` del módulo `authenticator`. MSAL4J mantiene su caché de cuentas y tokens en memoria en esta configuración, sin persistirla al cerrar la aplicación. Aunque la biblioteca permite solicitar tokens desde la caché, este flujo concreto realiza una autenticación interactiva con `Prompt.LOGIN`; no implementa una renovación silenciosa.

### 8.5. Paneles de usuario: `StudentDashboardView` y `TeacherDashboardView`

**Estructura general (`BorderPane`):**

```
┌─────────────────────────────────┐
│ Dashboard [Alumno/Docente]      │
├──────────┬──────────────────────┤
│ Sidebar  │   Contenido central  │
│ (LEFT)   │       (CENTER)       │
│          │  (ScrollPane)        │
├──────────┼──────────────────────┤
│          │  Sección activa      │
│          │  (StudentSection o   │
│          │   TeacherSection)    │
└──────────┴──────────────────────┘
```

**Componentes:**

1. **Sidebar izquierdo** (`UiComponents.dashboardSidebar`):
   - Título del panel.
   - Tarjeta de usuario autenticado (nombre, rol, botón de cierre de sesión).
   - Menú de navegación con todas las secciones disponibles.

2. **Contenido central** (`ScrollPane`):
   - Contiene la sección actualmente seleccionada.
   - Se actualiza sin destruir las secciones anteriores (se cachean en un mapa).

**Enumeración de secciones:**

**`StudentSection` (enum):**
- `CONTEXT("Contexto")`: Gestión del contexto de trabajo.
- `MODEL_FROM_CODE("Modelo desde Código")`: Generación automática de modelos.
- `MODEL_VALIDATION("Validar modelos")`: Validación de modelos.
- `CRUD("CRUD")`: Operaciones CRUD sobre entidades.

**`TeacherSection` (enum):**
- `CONTEXT("Contexto")`: Gestión del contexto de trabajo.
- `STATEMENT("Enunciado")`: Edición del enunciado del ejercicio.
- `MODEL_FROM_STATEMENT("Modelo desde Enunciado")`: Extracción de modelos del enunciado.
- `MODEL_FROM_CODE("Modelo desde Código")`: Generación de modelos desde código.
- `MODEL_VALIDATION("Validar modelos")`: Validación de modelos.
- `CRUD("CRUD")`: Operaciones CRUD.

**Gestión del ciclo de vida de secciones:**

```java
private final Map<StudentSection, Node> pages = new EnumMap<>(StudentSection.class);

private void showSection(StudentSection section) {
    Node page = pages.computeIfAbsent(section, this::createSection);
    if (page instanceof StudentContextSection context) {
        context.refresh();  // Actualiza datos persistidos
    }
    content.setContent(page);
}
```

Cada sección se crea una sola vez y se reutiliza. Métodos como `refresh()` permiten que la sección recargue datos del contexto sin reconstruirse completamente. Esta estrategia mejora el rendimiento y mantiene la coherencia del estado visual.

### 8.6. Secciones: estructura y extensibilidad

**Concepto de sección:**

Una sección es un componente visual que implementa una funcionalidad dentro del panel de usuario. Todas extienden contenedores JavaFX estándar (`VBox`, `GridPane`, etc.) y reciben una instancia de `WorkflowContext` (o su subclase según el perfil).

**Secciones principales:**

1. **`StudentContextSection` / `TeacherContextSection`**: Muestran el contexto actual (carpeta de código, modelos seleccionados) y permiten seleccionar nuevas rutas.
2. **`ModelFromCodeSection`**: Permite al usuario seleccionar una carpeta de código fuente y genera un modelo JSON automáticamente.
3. **`ModelFromStatementSection`** (solo docente): Permite seleccionar el texto de un enunciado y obtener su modelo mediante LLM o cargar un JSON local, para revisarlo y confirmarlo.
4. **`ModelValidationSection`**: Carga dos modelos (referencia e inferido), los compara y muestra el reporte de validación.
5. **`CrudSection`**: Interfaz CRUD para manipular entidades del modelo seleccionado.

**Patrón de inicialización:**

```java
public class ModelFromCodeSection extends VBox {
    private final WorkflowContext workflow;
    
    public ModelFromCodeSection(WorkflowContext workflow) {
        this.workflow = Objects.requireNonNull(workflow);
        // Leer estado del contexto
        Path currentCodeFolder = workflow.getSelectedCodeFolder();
        // Construir interfaz con base en estado actual
        // Registrar listeners para cambios del usuario
    }
}
```

**Comunicación con el contexto de trabajo:**

Cada sección lee del contexto en su construcción para inicializar su estado, y lo modifica cuando el usuario realiza acciones:

- **Lectura:** `workflow.getSelectedCodeFolder()`, `workflow.getSelectedJavaModel()`, etc.
- **Escritura:** `workflow.selectCodeFolder(path)`, `workflow.recordCodeModel(path)`, etc.

La interfaz `WorkflowContext` actúa como un mediador que garantiza consistencia entre secciones sin necesidad de coordinación directa.

#### 8.6.1. Navegación y requisitos del modelo del enunciado

Las tarjetas numeradas permiten acceder a cada paso sin ejecutar su acción. **Un paso accesible no equivale a un paso completado**: al cargar correctamente el texto del paso 1 se habilita el acceso a los pasos 2, 3 y 4, pero no se marcan como realizados.

| Acción o paso | Condición de disponibilidad |
| --- | --- |
| Acceder a «Seleccionar prompt», «Seleccionar LLM» y «Obtener modelo» | Haber cargado el texto del paso 1. |
| «Trabajar con modelo local» | Haber cargado el texto; no requiere prompt ni LLM. |
| «Obtener modelo mediante LLM» | Texto y prompt no vacíos, proveedor seleccionado y cliente disponible con un modelo LLM seleccionado. |
| «Revisar modelo» | Haber obtenido o cargado un modelo compatible y abierto su editor. |
| «Diagrama de clases» | Haber confirmado y guardado la copia revisada del modelo. |

Durante la generación automática se bloquean las acciones de generación y carga local y la navegación a los pasos de entrada. Al terminar, se recalcula su disponibilidad. Quitar la selección del proveedor o del modelo, o actualizar la lista de modelos, deshabilita la generación mediante LLM mientras falte una selección válida, sin bloquear por ello la vía local.

Cambiar el prompt o el LLM conserva el visor y el editor de un modelo local ya cargado, sin descartar las modificaciones en curso. Esta conservación dentro de la sección no implica guardar automáticamente esas modificaciones para otra ejecución.

#### 8.6.2. Resumen de la petición y visores JSON

El paso «Obtener modelo» explica las dos alternativas. El bloque «Petición al LLM» aclara que prompt y LLM son necesarios solo para generación automática y que la vía local permite omitir los pasos 2 y 3.

Sus valores se presentan como badges verdes cuando están seleccionados y naranjas con el texto «Sin seleccionar» cuando están pendientes. El aviso se refiere a los datos de la petición automática, no a un error que impida cargar un JSON local. En los badges de prompt y enunciado, el nombre del archivo aparece en negrita y la carpeta contenedora se muestra debajo, en gris y sin negrita.

El visor JSON ofrece pestañas de árbol y texto. Cuando el árbol supera la altura disponible, utiliza desplazamiento vertical interno; la barra dispone de ancho y contraste explícitos para facilitar su identificación y se oculta cuando no es necesaria.

### 8.7. Componentes reutilizables: `UiComponents`

La clase `UiComponents` proporciona métodos factoría para crear controles y contenedores estándar, garantizando consistencia visual y reduciendo duplicación:

| Método | Propósito |
| --- | --- |
| `label(text, styleClasses)` | Crea `Label` con clases CSS. |
| `actionButton(text, styleClasses, action)` | Crea `Button` con acción vinculada. |
| `progressIndicator(visible, styleClasses)` | Crea indicador de progreso. |
| `hBox(styleClasses, nodes)` | Crea `HBox` con nodos. |
| `vBox(styleClasses, nodes)` | Crea `VBox` con nodos. |
| `dashboardSidebar(title, userCard, sections, labelExtractor, selectedProperty)` | Crea menú lateral con navegación. |
| `currentUserCard(user, roleLabel, onSignOut)` | Crea tarjeta de usuario con información y botón de logout. |

Estos métodos encapsulan estilos, layouting y propiedades recomendadas, simplificando la construcción de nuevas secciones.

### 8.8. Integración de WebView para autenticación embebida

Cuando el modo de autenticación es `WEBVIEW` (valor predeterminado), `LoginView` carga en un componente `WebView` la URL de autorización generada por MSAL4J. También puede configurarse el modo `SYSTEM`, que abre esa URL en el navegador predeterminado del sistema:

```java
public void showEmbeddedBrowser(URL authorizationUrl) {
    Platform.runLater(() -> {
        WebView webView = new WebView();
        webView.setContextMenuEnabled(false);
        webView.setMinSize(0, 0);
        VBox.setVgrow(webView, Priority.ALWAYS);
        getChildren().setAll(webView);
        webView.getEngine().load(authorizationUrl.toExternalForm());
    });
}
```

**Consideraciones:**

- La actualización de WebView se programa en el hilo de JavaFX usando `Platform.runLater()` para garantizar thread-safety.
- WebView desactiva menú contextual (clic derecho) para mejorar la experiencia.
- El retorno a la URI HTTP de loopback lo atiende MSAL4J; la `WebView` solo presenta la página de Microsoft y navega por la redirección. No es un servidor implementado por la vista.
- En modo `SYSTEM`, la aplicación delega la apertura de la URL al navegador del sistema. El resultado de la autenticación sigue llegando a MSAL4J mediante el callback de loopback.

### 8.9. Mecanismo de cierre de sesión y navegación de retorno

El cierre de sesión involucra varias fases:

1. **Fase 1 - Limpieza local:**
   ```java
   authenticator.clearAccounts().whenComplete((ignored, cacheFailure) -> { ... });
   ```
   Elimina la caché MSAL en memoria. Si falla, retorna al login con advertencia.

2. **Fase 2 - Cierre remoto:**
   - **Modo SYSTEM:** Abre navegador del SO con `getHostServices().showDocument()`, no espera confirmación.
   - **Modo WEBVIEW:** `LogoutView` carga el endpoint de cierre y espera navegación de retorno (timeout 120s).

3. **Fase 3 - Retorno al login:**
   ```java
   scene.setRoot(new LoginView());
   configureLogin(...);  // Reinicia flujo de autenticación
   ```

## 9. Pruebas y evaluación

### 9.1. Estrategia de pruebas

Para el flujo de obtención del modelo del enunciado se combinan pruebas de la sección JavaFX y pruebas del contexto persistente:

- [ModelFromStatementSectionTest](../modules/desktop-app/src/test/java/com/crud2gui/desktop/teacher/sections/ModelFromStatementSectionTest.java) ejecuta las acciones en el hilo de JavaFX y utiliza archivos temporales. El proveedor LLM simulado permite comprobar los estados de la interfaz y el tratamiento de respuestas sin depender de un servicio externo.
- [TeacherWorkflowContextTest](../modules/desktop-app/src/test/java/com/crud2gui/desktop/teacher/TeacherWorkflowContextTest.java) verifica la escritura y recuperación del contexto, así como la conservación e invalidación de los resultados según sus dependencias.

Estas pruebas focalizadas no constituyen una evaluación completa de la aplicación ni una medida de la calidad de las inferencias de un LLM real. La estrategia general del resto de funcionalidades queda pendiente de desarrollar.

### 9.2. Casos de prueba y evidencias

Los casos relevantes para las dos vías de obtención del modelo incluyen:

| Caso | Resultado comprobado |
| --- | --- |
| Cargar el texto sin seleccionar un prompt | Los pasos 2, 3 y 4 quedan accesibles; los pasos posteriores no se marcan como completados. |
| Seleccionar o quitar un modelo LLM | La generación automática se habilita solo con sus entradas completas y se deshabilita al quitar una selección necesaria. |
| Cargar un JSON local sin prompt ni LLM | Se permite revisar y confirmar el modelo; el diagrama se habilita después de la confirmación. |
| Seleccionar un archivo local no válido | Se muestra el error y no se habilita una revisión nueva. |
| Cambiar prompt o LLM con un modelo local cargado | Se conserva el editor, la referencia local y, si existe, su revisión. |
| Recuperar un contexto con un modelo local confirmado | Se restaura su origen y se mantienen las reglas de conservación ante cambios del LLM. |
| Cambiar el texto del enunciado | Se invalidan el modelo asociado, su revisión y la validación dependiente. |
| Sustituir el modelo local por uno generado automáticamente | Los cambios posteriores del LLM vuelven a invalidar el resultado. |
| Mostrar archivos en el resumen de la petición | La carpeta aparece en gris y con peso normal; el nombre del archivo conserva la negrita. |

La ejecución focalizada se reproduce desde la raíz del proyecto con:

```powershell
mvn -pl 'modules\desktop-app' -am '-Dtest=ModelFromStatementSectionTest,TeacherWorkflowContextTest' '-Dsurefire.failIfNoSpecifiedTests=false' test
```

Maven Surefire genera las evidencias de ejecución en `modules/desktop-app/target/surefire-reports`. Estos informes son resultados de compilación y pruebas, no documentos permanentes de la memoria.

### 9.3. Resultados y limitaciones

La ejecución focalizada registrada para estos cambios terminó con `BUILD SUCCESS` y código de salida 0: **22 pruebas ejecutadas, sin fallos, errores ni omisiones**. Corresponden a 13 pruebas de `ModelFromStatementSectionTest` y 9 de `TeacherWorkflowContextTest`.

El resultado respalda la navegación alternativa, el control de requisitos de la generación automática y la persistencia de las dependencias del modelo local. No demuestra que un modelo importado satisfaga el enunciado ni que un LLM real produzca modelos correctos; tampoco sustituye una revisión visual de la interfaz en distintas resoluciones o una evaluación de usabilidad. La evaluación global del proyecto y sus resultados restantes quedan pendientes.

## 9. Distribución y uso

### 9.1. Requisitos de ejecución

*Pendiente de desarrollar.*

### 9.2. Compilación y empaquetado

*Pendiente de desarrollar.*

### 9.3. Instalación y guía de uso

*Pendiente de desarrollar.*

## 10. Conclusiones y trabajo futuro

### 10.1. Grado de cumplimiento de los objetivos

*Pendiente de desarrollar.*

### 10.2. Conclusiones

*Pendiente de desarrollar.*

### 10.3. Líneas de trabajo futuro

*Pendiente de desarrollar.*

## Bibliografía

[1] OOPGrader, «OOPGrader: Model-Based Automatic Grading of Object Oriented Programming Assignments», repositorio de código fuente y documentación. Disponible en: <https://github.com/oopgrader/oopgrader>. Consulta: 17 de noviembre de 2026.

[2] Visual Paradigm, «AI Chatbot for UML Class Diagrams». Disponible en: <https://www.visual-paradigm.com/features/ai-uml-class-diagram-chatbot/>. Consulta: 17 de noviembre de 2026.

[3] StarUML, «Language Support», documentación oficial. Disponible en: <https://docs.staruml.io/user-guide/language-support/>. Consulta: 17 de noviembre de 2026.

[4] S. Hidalgo, «JavaFX CRUD Generator», repositorio de código fuente y documentación. Disponible en: <https://github.com/saulhidalgoaular/javafx-crud-generator>. Consulta: 17 de noviembre de 2026.

## Anexos

### Anexo A. Manual de usuario

*Pendiente de desarrollar.*

### Anexo B. Manual de desarrollo

*Pendiente de desarrollar.*

### Anexo C. Evidencias complementarias

*Pendiente de desarrollar.*