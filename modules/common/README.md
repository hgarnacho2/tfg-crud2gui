# Common

Librería Maven con utilidades compartidas por los módulos de CRUD2GUI. Actualmente ofrece configuración desde ficheros `.env` y extracción de texto de PDF; no contiene interfaz gráfica.

## DotEnv

`com.crud2gui.common.env.DotEnv` lee ficheros UTF-8 con entradas `CLAVE=valor`. Admite líneas vacías, comentarios que empiezan por `#`, el prefijo `export` y comillas simples o dobles alrededor del valor. No interpreta sustituciones de variables ni comentarios al final de una línea.

Para resolver una variable, `getStringVar` y `getBooleanVar` aplican esta precedencia efectiva,
de mayor a menor:

1. Variable de entorno del sistema.
2. Propiedad Java (`-DCLAVE=valor`).
3. `.env.private`.
4. `.env.public`.
5. Valor predeterminado recibido por el método.

Aunque `.env.private` tiene mayor precedencia, los ficheros se leen en el orden `.env.public` y después `.env.private`; por eso las claves privadas sobrescriben las públicas cuando se repiten. En `load`, se procesan los ficheros en el orden recibido y prevalece la última aparición de cada clave. Los ficheros inexistentes se ignoran.

Las variables de entorno y las propiedades Java nulas o en blanco se omiten. Si el valor resuelto desde los ficheros está vacío o solo contiene espacios, se usa el valor predeterminado. En particular, una clave vacía en `.env.private` sobrescribe una clave pública del mismo nombre y hace que se use el valor predeterminado, no el valor público. Los valores encontrados en los ficheros .env se devuelven sin espacios exteriores; el valor predeterminado se devuelve tal como se proporciona.

`getBooleanVar` aplica la misma precedencia: si no encuentra un valor no vacío, devuelve su valor predeterminado; si lo encuentra, solo interpreta `true` (sin distinguir mayúsculas) como `true`. Cualquier otro valor no vacío se convierte en `false`.

`loadDefaultsIn` carga `.env.public` y `.env.private` desde un directorio; `loadProjectDefaults` busca la configuración en los recursos del classpath o en el proyecto Maven a partir de `user.dir`.

```java
import com.crud2gui.common.env.DotEnv;

import java.util.Map;

String clientId = DotEnv.getStringVar("AZURE_CLIENT_ID", "");
boolean debug = DotEnv.getBooleanVar("DOTENV_DEBUG", false);
Map<String, String> config = DotEnv.loadProjectDefaults();
```

La depuración se activa con `DOTENV_DEBUG=true` y se evalúa una vez por proceso. No guardes secretos en `.env.public`; usa `.env.private`, excluido de Git.

## PDF

`com.crud2gui.common.pdf.PdfTextExtractor` extrae el texto digital de un PDF ordenándolo por posición. No realiza OCR, por lo que un PDF compuesto solo por imágenes no produce texto mediante este extractor.

```java
import com.crud2gui.common.pdf.PdfTextExtractor;

import java.nio.file.Path;

Path pdfPath = Path.of("documento.pdf");
String text = PdfTextExtractor.extractText(pdfPath);
Path txt = PdfTextExtractor.extractText(pdfPath, Path.of("salida/documento.txt"));
Path sibling = PdfTextExtractor.siblingTxtPath(pdfPath);
```

La variante que recibe una salida crea las carpetas necesarias, escribe UTF-8 y devuelve la ruta absoluta normalizada. Las rutas de entrada y salida, una vez normalizadas, deben ser distintas. PDFBox es una dependencia opcional de `common`: cada módulo que use `PdfTextExtractor` debe declarar PDFBox en su propio `pom.xml`.

## Estructura

```text
common/
├── pom.xml
├── script/
│   ├── install.sh
│   ├── test.sh
│   └── verify.sh
└── src/
    ├── main/
    │   └── java/com/crud2gui/common/
    │       ├── env/
    │       │   └── DotEnv.java
    │       └── pdf/
    │           └── PdfTextExtractor.java
    └── test/
        └── java/com/crud2gui/common/
            ├── env/
            │   └── DotEnvTest.java
            └── pdf/
                └── PdfTextExtractorTest.java
```

Desde la raíz del repositorio:

```bash
modules/common/script/test.sh
modules/common/script/verify.sh
modules/common/script/install.sh
```

`modules/common/script/generate-javadoc.sh` genera la documentación HTML del módulo, incluidas
las clases package-private, y la copia a `modules/common/docs/`. El índice es `docs/index.html`.