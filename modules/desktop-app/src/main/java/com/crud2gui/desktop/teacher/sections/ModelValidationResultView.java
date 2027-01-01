package com.crud2gui.desktop.teacher.sections;

import com.crud2gui.desktop.ui.UiComponents;
import com.crud2gui.desktop.workflow.ValidationStatus;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.nio.file.Path;
import java.util.List;

/**
 * Construye una vista JavaFX de solo lectura para presentar el informe JSON de validación.
 *
 * <p>La vista resume si la estructura del modelo es válida y si está lista para generar el
 * CRUD. También organiza la procedencia del código, los recuentos, la clase gestora, las
 * decisiones sobre relaciones, las confirmaciones y los hallazgos en secciones diferenciadas.
 * Los datos se leen del informe recibido; esta clase no ejecuta la validación ni modifica el
 * archivo.</p>
 *
 * <p>Cuando el informe no incluye alguna sección, se muestra un mensaje o un valor
 * predeterminado en lugar de omitir silenciosamente esa parte de la vista.</p>
 */
final class ModelValidationResultView extends VBox {

    /**
     * Crea la vista a partir del informe de validación y muestra dónde se guardó.
     *
     * @param report contenido JSON del informe que se presentará
     * @param reportFile ruta del archivo del informe, utilizada para mostrar su ubicación
     */
    ModelValidationResultView(JsonNode report, Path reportFile) {
        super(14);
        setId("model-validation-result-view");
        getStyleClass().add("model-validation-result");

        boolean valid = report.path("valid").asBoolean();
        boolean readyForCrud = report.path("readyForCrud").asBoolean();
        ValidationStatus status = report.has("valid")
                ? ValidationStatus.fromReport(valid, readyForCrud) : ValidationStatus.UNKNOWN;
        if (valid && (report.path("sourceProvenance").isObject()
                && !"VERIFIED".equals(report.path("sourceProvenance").path("status").asText())
                || report.path("findings").isArray() && java.util.stream.StreamSupport
                    .stream(report.path("findings").spliterator(), false)
                    .anyMatch(finding -> finding.path("code").asText().startsWith("SOURCE_PROVENANCE_")))) {
            status = ValidationStatus.PROVENANCE_UNVERIFIED;
        }
        // Presenta el resultado, la procedencia y el resumen antes del detalle de decisiones y hallazgos.
        //Obtiene la lista de nodos y añade los elementos de la lista al VBox principal.
        getChildren().addAll(outcome(valid, status), sourceProvenance(report.path("sourceProvenance")),
                summary(report.path("summary")),
                manager(report.path("managerSelection")), relationships(report.path("relationshipDecisions")),
                confirmations(report.path("crudConfirmations")), findings(report.path("findings")));

        Label reportLocation = UiComponents.statusLabel("model-validation-report-path");
        reportLocation.setText("Validación completada. Informe guardado en "
                + reportFile.toAbsolutePath().normalize());
        getChildren().add(reportLocation);
    }

    /**
     * Construye el encabezado con el resultado estructural y el estado de preparación para CRUD.
     *
     * @param valid {@code true} si la validación estructural del modelo fue satisfactoria
     * @param status estado de preparación del informe para continuar con el CRUD
     * @return banner con el icono, el resultado y el estado de preparación
     */
    private static HBox outcome(boolean valid, ValidationStatus status) {
        Label icon = UiComponents.label(valid ? "✓" : "!", List.of("model-validation-outcome-icon"));
        Label title = UiComponents.label(valid ? "Estructura válida" : "Hay errores estructurales",
                List.of("model-validation-outcome-title"));
        title.setId("model-validation-outcome-title");
        Label subtitle = UiComponents.label(valid
                ? "El modelo Java cumple los requisitos estructurales configurados."
                : "Revisa los errores antes de continuar con la generación del CRUD.",
                List.of("model-validation-outcome-subtitle"));
        subtitle.setWrapText(true);
        subtitle.setMaxWidth(Double.MAX_VALUE);
        VBox details = new VBox(4, title, subtitle);
        HBox.setHgrow(details, Priority.ALWAYS);
        HBox readiness = UiComponents.validationStatusBadge(status, "model-validation-readiness");
        HBox banner = UiComponents.hBox(List.of("model-validation-outcome",
                valid ? "model-validation-outcome-valid" : "model-validation-outcome-invalid"),
                icon, details, readiness);
        banner.setId("model-validation-outcome");
        return banner;
    }

    /**
     * Crea el resumen numérico de errores, avisos e información del informe.
     *
     * @param summary nodo JSON con los recuentos de cada nivel
     * @return fila con los tres indicadores
     */
    private static HBox summary(JsonNode summary) {
        return UiComponents.hBox(List.of("model-validation-summary"),
                metric("Errores", summary.path("errors").asInt(), "model-validation-metric-errors"),
                metric("Avisos", summary.path("warnings").asInt(), "model-validation-metric-warnings"),
                metric("Información", summary.path("info").asInt(), "model-validation-metric-info"));
    }

    /**
     * Construye la sección que explica si el modelo validado puede vincularse con sus fuentes Java.
     *
     * <p>Muestra el estado de procedencia, las rutas y las huellas disponibles. Si el informe
     * no contiene procedencia, informa de que no se puede comprobar ese vínculo.</p>
     *
     * @param provenance nodo JSON con el estado y los datos de procedencia
     * @return panel plegable con el detalle de procedencia
     */
    private static TitledPane sourceProvenance(JsonNode provenance) {
        VBox details = new VBox(6);
        if (provenance.isMissingNode() || provenance.isEmpty()) {
            details.getChildren().add(UiComponents.mutedText(
                    "Este informe no contiene una huella que vincule los ficheros de código Java con el modelo validado."));
        } else {
            String status = provenance.path("status").asText("UNKNOWN");
            details.getChildren().add(UiComponents.label(provenanceStatus(status),
                    List.of("model-validation-provenance-status")));
            addProvenanceValue(details, "Carpeta Java", provenance.path("sourceFolder").asText(null));
            addProvenanceValue(details, "Modelo extraído", provenance.path("generatedModel").asText(null));
            addProvenanceValue(details, "Huella al extraer", shortHash(
                    provenance.path("sourceHashAtExtraction").asText(null)));
            addProvenanceValue(details, "Huella al validar", shortHash(
                    provenance.path("sourceHashAtValidation").asText(null)));
        }
        TitledPane pane = detailsPane("Procedencia del código", details,
                !"VERIFIED".equals(provenance.path("status").asText()));
        pane.setId("model-validation-source-provenance");
        return pane;
    }

    /**
     * Añade una fila de procedencia únicamente si el valor existe y no está en blanco.
     *
     * @param details contenedor al que se añadirá la fila
     * @param label nombre visible del dato
     * @param value valor que se mostrará
     */
    private static void addProvenanceValue(VBox details, String label, String value) {
        if (value != null && !value.isBlank()) {
            Label item = UiComponents.label(label + ": " + value, List.of("model-validation-detail"));
            item.setWrapText(true);
            details.getChildren().add(item);
        }
    }

    /**
     * Abrevia una huella mostrando como máximo sus primeros 16 caracteres.
     *
     * @param hash huella completa, o {@code null}
     * @return prefijo de la huella o {@code null} si no se proporcionó
     */
    private static String shortHash(String hash) {
        return hash == null ? null : hash.substring(0, Math.min(16, hash.length()));
    }

    /**
     * Convierte los estados internos de procedencia en mensajes legibles para la vista.
     *
     * @param status código de estado incluido en el informe
     * @return explicación en español para los estados conocidos, o el código recibido
     */
    private static String provenanceStatus(String status) {
        return switch (status) {
            case "VERIFIED" -> "Verificada: Los ficheros de código Java no han cambiado desde la extracción.";
            case "CHANGED_AFTER_VALIDATION" -> "Desactualizada: Los ficheros de código Java o modelos cambiaron después de validar.";
            case "MISMATCH" -> "Inconsistencia: El modelo validado no corresponde a los ficheros de código Java actuales. (Probablemente debido a cambios en el código fuente)";
            case "UNTRACKED" -> "Sin verificar: no se pudo vincular el modelo a una carpeta de código Java.";
            default -> status;
        };
    }

    /**
     * Construye un indicador individual con un recuento y su descripción.
     *
     * @param title descripción del recuento
     * @param value cantidad que se mostrará
     * @param styleClass clase CSS específica del indicador
     * @return contenedor visual del indicador
     */
    private static VBox metric(String title, int value, String styleClass) {
        Label count = UiComponents.label(Integer.toString(value), List.of("model-validation-metric-count"));
        Label description = UiComponents.label(title, List.of("model-validation-metric-title"));
        VBox metric = UiComponents.vBox(List.of("model-validation-metric", styleClass), count, description);
        metric.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(metric, Priority.ALWAYS);
        return metric;
    }

    /**
     * Construye la sección que compara la clase gestora esperada con la inferida desde el código.
     *
     * <p>Incluye el estado, el nivel de confianza y la puntuación cuando están disponibles,
     * además de los motivos y las clases candidatas alternativas incluidos en el informe.</p>
     *
     * @param manager nodo JSON con la selección y el análisis de la clase gestora
     * @return contenedor con la comparación y sus detalles
     */
    private static VBox manager(JsonNode manager) {
        JsonNode selected = manager.path("selectedManager");
        String selectedId = selected.path("id").asText("No detectada");
        String expectedId = manager.path("expectedManagerId").asText("No especificada");
        String status = manager.path("status").asText("Sin datos");
        String confidence = selected.path("confidence").asText("-");
        double score = selected.path("score").asDouble(-1.0);
        
        Label title = UiComponents.label("Clase gestora", List.of("model-validation-block-title"));
        
        // Comparison badges row
        HBox comparisonRow = new HBox(12);
        comparisonRow.getStyleClass().add("model-validation-manager-comparison-row");
        
        // Expected/Inferred from statement
        VBox expectedBox = new VBox(4);
        expectedBox.getStyleClass().add("model-validation-manager-class-box");
        Label expectedLabel = UiComponents.label("Inferida desde el enunciado", 
                List.of("model-validation-manager-class-label"));
        Label expectedValue = UiComponents.label(expectedId, 
                List.of("model-validation-manager-class-value"));
        expectedBox.getChildren().addAll(expectedLabel, expectedValue);
        
        // Selected/Inferred from code
        VBox selectedBox = new VBox(4);
        selectedBox.getStyleClass().add("model-validation-manager-class-box");
        Label selectedLabel = UiComponents.label("Inferida desde el código", 
                List.of("model-validation-manager-class-label"));
        Label selectedValue = UiComponents.label(selectedId, 
                List.of("model-validation-manager-class-value"));
        selectedBox.getChildren().addAll(selectedLabel, selectedValue);
        
        comparisonRow.getChildren().addAll(expectedBox, selectedBox);
        
        // Badges row (status, confidence, score)
        HBox badgesRow = new HBox(8);
        badgesRow.getStyleClass().add("model-validation-manager-badges");
        
        // Status badge
        Label statusBadge = UiComponents.label(statusDisplayName(status), 
                List.of("model-validation-status-badge", "model-validation-status-" + status.toLowerCase()));
        badgesRow.getChildren().add(statusBadge);
        
        // Confidence badge
        if (!"-".equals(confidence)) {
            String confidenceIcon = confidenceIcon(confidence);
            String confidenceLevel = confidence.equals("HIGH") ? "ALTO" : confidence.equals("MEDIUM") ? "MEDIO" : "BAJO";
            String confidenceDisplay = confidenceIcon + " Nivel de certeza: " + confidenceLevel;
            Label confidenceBadge = UiComponents.label(confidenceDisplay, 
                    List.of("model-validation-confidence-badge", "model-validation-confidence-" + confidence.toLowerCase()));
            badgesRow.getChildren().add(confidenceBadge);
        }
        
        // Score badge (if available)
        if (score >= 0) {
            String scoreDisplay = "Puntuación: " + String.format("%.2f", score);
            Label scoreLabel = UiComponents.label(scoreDisplay, 
                    List.of("model-validation-score-value"));
            badgesRow.getChildren().add(scoreLabel);
        }
        
        VBox content = UiComponents.vBox(List.of("model-validation-manager"), title, comparisonRow, badgesRow);

        JsonNode reasons = selected.path("reasons");
        if (reasons.isArray() && !reasons.isEmpty()) {
            content.getChildren().add(UiComponents.label("Motivos de la selección",
                    List.of("model-validation-subheading")));
            for (JsonNode reason : reasons) {
                Label item = UiComponents.label("· " + reason.asText(), List.of("model-validation-detail"));
                item.setWrapText(true);
                content.getChildren().add(item);
            }
        }

        JsonNode alternatives = manager.path("alternatives");
        if (alternatives.isArray() && !alternatives.isEmpty()) {
            content.getChildren().add(UiComponents.label("Otras candidatas",
                    List.of("model-validation-subheading")));
            VBox alternativesContainer = new VBox(8);
            alternativesContainer.getStyleClass().add("model-validation-alternatives-container");
            
            for (JsonNode alternative : alternatives) {
                String altId = alternative.path("id").asText("No identificada");
                String altConfidence = alternative.path("confidence").asText("-");
                double altScore = alternative.path("score").asDouble(-1.0);
                
                HBox alternativeRow = new HBox(8);
                alternativeRow.getStyleClass().add("model-validation-alternative-row");
                
                // Class name badge
                Label classNameBadge = UiComponents.label(altId, 
                        List.of("model-validation-alternative-class-badge"));
                alternativeRow.getChildren().add(classNameBadge);
                
                // Confidence badge with score
                if (!"-".equals(altConfidence)) {
                    String confidenceIcon = confidenceIcon(altConfidence);
                    String confidenceLevel = altConfidence.equals("HIGH") ? "ALTO" : altConfidence.equals("MEDIUM") ? "MEDIO" : "BAJO";
                    String confidenceDisplay = confidenceIcon + " " + confidenceLevel + " (" + String.format("%.2f", altScore) + ")";
                    Label confidenceBadge = UiComponents.label(confidenceDisplay, 
                            List.of("model-validation-alternative-confidence-badge", "model-validation-confidence-" + altConfidence.toLowerCase()));
                    alternativeRow.getChildren().add(confidenceBadge);
                }
                
                alternativesContainer.getChildren().add(alternativeRow);
            }
            content.getChildren().add(alternativesContainer);
        }
        content.setId("model-validation-manager");
        return content;
    }

    /**
     * Construye la sección con las decisiones de validación para las relaciones entre clases.
     *
     * <p>Para cada relación muestra las clases relacionadas, el atributo intermedio, el tipo
     * esperado según el enunciado, el inferido desde el código y su estado.</p>
     *
     * @param decisions nodo JSON con las decisiones de relaciones
     * @return panel plegable con las relaciones o un mensaje si no hay decisiones
     */
    private static TitledPane relationships(JsonNode decisions) {
        VBox rows = new VBox(8);
        if (!decisions.isArray() || decisions.isEmpty()) {
            rows.getChildren().add(UiComponents.mutedText("No hay decisiones de relaciones pendientes."));
        } else {
            for (JsonNode decision : decisions) {
                Label relation = UiComponents.label(decision.path("from").asText() + " → "
                        + decision.path("to").asText(), List.of("model-validation-relation-title"));
                Label propertyBadge = UiComponents.label("ATRIBUTO",
                        List.of("model-validation-relation-attribute-badge"));
                Label propertyValue = UiComponents.label(decision.path("via").asText("-"),
                        List.of("model-validation-detail"));
                HBox property = UiComponents.hBox(List.of("model-validation-relation-property"),
                        propertyBadge, propertyValue);
                VBox kinds = new VBox();
                kinds.getStyleClass().add("model-validation-relation-kinds");
                kinds.getChildren().addAll(
                        relationKindGroup("ENUNCIADO",
                                relationKindName(decision.path("expectedKind").asText()),
                                "enunciado", "statement"),
                        relationKindGroup("CÓDIGO", relationKindName(decision.path("inferredKind").asText()),
                                "code", "source"),
                        relationStatusBadge(relationStatus(decision.path("status").asText())));
                VBox details = UiComponents.vBox(
                        List.of("model-validation-relation-details"), relation, property, kinds);
                HBox.setHgrow(details, Priority.ALWAYS);
                rows.getChildren().add(UiComponents.hBox(List.of("model-validation-relation"), details));
            }
        }
        TitledPane pane = detailsPane("Avisos de relaciones entre clases (" + arraySize(decisions) + ")", rows,
                true);
        pane.setId("model-validation-relationships");
        return pane;
    }

    /**
     * Agrupa visualmente el origen de una clasificación de relación y su nombre legible.
     *
     * @param origin etiqueta del origen, por ejemplo, enunciado o código
     * @param kind nombre legible del tipo de relación
     * @param originStyle sufijo CSS que identifica el estilo del origen
     * @param kindStyle sufijo CSS que identifica el estilo del tipo de relación
     * @return fila con la etiqueta del origen y el tipo de relación
     */
    private static HBox relationKindGroup(String origin, String kind, String originStyle, String kindStyle) {
        Label badge = UiComponents.label(origin,
                List.of("model-validation-relation-origin-badge", "model-validation-relation-origin-" + originStyle));
        Label value = UiComponents.label(kind,
                List.of("model-validation-relation-kind-value", "model-validation-relation-kind-" + kindStyle));
        return UiComponents.hBox(List.of("model-validation-relation-kind-group"), badge, value);
    }

    private static Label relationStatusBadge(String status) {
        Label state = UiComponents.label(status,
                List.of("model-validation-severity", "model-validation-severity-warning",
                        "model-validation-relation-status-badge"));
        state.setWrapText(true);
        state.setMaxWidth(Region.USE_PREF_SIZE);
        return state;
    }

    /**
     * Traduce el identificador interno del tipo de relación a su nombre en español.
     *
     * @param kind identificador del tipo de relación
     * @return nombre legible para tipos conocidos, o el identificador original
     */
    private static String relationKindName(String kind) {
        return switch (kind) {
            case "ASSOCIATION" -> "Asociación";
            case "COMPOSITION" -> "Composición";
            case "AGGREGATION" -> "Agregación";
            case "INHERITANCE" -> "Herencia";
            case "REALIZATION" -> "Realización";
            default -> kind;
        };
    }

    /**
     * Traduce el estado interno de una decisión de relación a un mensaje de interfaz.
     *
     * @param status estado de la decisión
     * @return mensaje legible para estados conocidos, o el estado original
     */
    private static String relationStatus(String status) {
        return switch (status) {
            case "PENDING_CONFIRMATION" -> "Se confirmará al generar el CRUD";
            default -> status;
        };
    }

    /**
     * Traduce el estado de selección de la clase gestora a un texto explicativo.
     *
     * @param status código de estado de la selección
     * @return descripción en español para estados conocidos, o el código original
     */
    private static String statusDisplayName(String status) {
        return switch (status) {
            case "MATCH" -> "✓ Las clases gestoras coinciden";
            case "MISMATCH" -> "⚠ Mismatch: detectada diferente a la esperada";
            case "NOT_DETECTED" -> "✗ Clase gestora no detectada";
            case "NOT_SPECIFIED" -> "? Clase gestora no especificada en el enunciado";
            case "AMBIGUOUS_EXPECTATION" -> "⚡ Especificación ambigua del enunciado";
            case "EXPECTED_TYPE_MISSING" -> "✗ Clase esperada falta en el enunciado";
            case "DETECTED_TYPE_MISSING" -> "✗ Clase detectada falta en el código";
            default -> status;
        };
    }

    /**
     * Traduce el nivel interno de confianza a una etiqueta visual en español.
     *
     * @param confidence nivel de confianza
     * @return etiqueta con el icono correspondiente, o el valor original si no se reconoce
     */
    private static String confidenceDisplayName(String confidence) {
        return switch (confidence) {
            case "HIGH" -> "🎯 ALTO";
            case "MEDIUM" -> "⚠ MEDIO";
            case "LOW" -> "❌ BAJO";
            default -> confidence;
        };
    }

    /**
     * Obtiene el icono asociado al nivel de confianza.
     *
     * @param confidence nivel de confianza
     * @return icono para niveles conocidos, o una cadena vacía si no se reconoce
     */
    private static String confidenceIcon(String confidence) {
        return switch (confidence) {
            case "HIGH" -> "🎯";
            case "MEDIUM" -> "⚠";
            case "LOW" -> "❌";
            default -> "";
        };
    }

    /**
     * Construye la sección que lista las confirmaciones pendientes para continuar el flujo.
     *
     * @param confirmations nodo JSON con las confirmaciones del informe
     * @return panel plegable con las confirmaciones o un mensaje si no hay ninguna
     */
    private static TitledPane confirmations(JsonNode confirmations) {
        VBox rows = new VBox(8);
        if (!confirmations.isArray() || confirmations.isEmpty()) {
            rows.getChildren().add(UiComponents.mutedText("No hay confirmaciones pendientes."));
        } else {
            int index = 0;
            for (JsonNode confirmation : confirmations) {
                Label badge = UiComponents.label(confirmationBadge(confirmation),
                        List.of("model-validation-severity", "model-validation-severity-warning",
                                "model-validation-confirmation-badge"));
                badge.setId("model-validation-confirmation-" + index + "-badge");

                Label title = UiComponents.label(confirmationTitle(confirmation),
                        List.of("model-validation-finding-path"));
                title.setId("model-validation-confirmation-" + index + "-title");
                Label context = UiComponents.label(confirmationContext(confirmation),
                        List.of("model-validation-finding-code"));
                context.setId("model-validation-confirmation-" + index + "-context");
                Label message = UiComponents.label(confirmationDescription(confirmation),
                        List.of("model-validation-finding-message"));
                message.setId("model-validation-confirmation-" + index + "-message");
                title.setWrapText(true);
                message.setWrapText(true);

                VBox detail = UiComponents.vBox(List.of("model-validation-finding-detail"),
                        title, context, message);
                HBox.setHgrow(detail, Priority.ALWAYS);
                HBox row = UiComponents.hBox(
                        List.of("model-validation-finding", "model-validation-confirmation"), badge, detail);
                row.setId("model-validation-confirmation-" + index);
                rows.getChildren().add(row);
                index++;
            }
        }
        TitledPane pane = detailsPane("Confirmaciones pendientes necesarias para generar el CRUD (" + arraySize(confirmations) + ")",
                rows, true);
        pane.setId("model-validation-confirmations");
        return pane;
    }

    private static String confirmationBadge(JsonNode confirmation) {
        return confirmation.path("type").asText().equals("RELATIONSHIP_KIND") ? "RELACIÓN" : "WARNING";
    }

    private static String confirmationTitle(JsonNode confirmation) {
        return switch (confirmation.path("type").asText()) {
            case "RELATIONSHIP_KIND" -> {
                String from = confirmation.path("from").asText("");
                String to = confirmation.path("to").asText("");
                String via = confirmation.path("via").asText("");
                String relation = from.isBlank() || to.isBlank()
                        ? "Relación entre clases" : from + " → " + to;
                yield via.isBlank() ? relation : relation + " a través del atributo " + via;
            }
            case "MANAGER_SELECTION" -> {
                String expected = confirmation.path("expectedManagerId").asText("");
                String selected = confirmation.path("selectedManager").path("id").asText("");
                if (confirmation.path("status").asText().equals("MISMATCH")) {
                    yield "Clase gestora: " + displayOrFallback(expected, "sin especificar")
                            + " → " + displayOrFallback(selected, "ninguna detectada");
                }
                yield "Selección de la clase gestora";
            }
            default -> "Decisión pendiente";
        };
    }

    private static String confirmationContext(JsonNode confirmation) {
        return switch (confirmation.path("type").asText()) {
            case "RELATIONSHIP_KIND" -> "RELATIONSHIP_KIND · CRUD_GENERATION";
            case "MANAGER_SELECTION" -> "MANAGER_SELECTION · BEFORE_CRUD_GENERATION";
            default -> "CONFIRMATION · BEFORE_CRUD_GENERATION";
        };
    }

    private static String confirmationDescription(JsonNode confirmation) {
        return switch (confirmation.path("type").asText()) {
            case "RELATIONSHIP_KIND" -> relationshipConfirmationDescription(confirmation);
            case "MANAGER_SELECTION" -> managerConfirmationDescription(confirmation);
            default -> "Hay una decisión pendiente que debes revisar antes de generar el CRUD.";
        };
    }

    private static String relationshipConfirmationDescription(JsonNode confirmation) {
        String from = confirmation.path("from").asText("");
        String to = confirmation.path("to").asText("");
        String via = confirmation.path("via").asText("");
        String relation = from.isBlank() || to.isBlank()
                ? "la relación entre clases"
                : "la relación entre «" + from + "» y «" + to + "»";
        if (!via.isBlank()) relation += " (atributo «" + via + "»)";

        String expectedKind = relationKindName(confirmation.path("expectedKind").asText(""));
        String inferredKind = relationKindName(confirmation.path("inferredKind").asText(""));
        if (expectedKind.isBlank() || inferredKind.isBlank()) {
            return "Confirma el tipo de " + relation + " antes de generar el CRUD.";
        }
        return "Para " + relation + ", el enunciado indica «" + expectedKind
                + "» y el análisis del código infiere «" + inferredKind
                + "». Confirma qué tipo usar al generar el CRUD.";
    }

    private static String managerConfirmationDescription(JsonNode confirmation) {
        String status = confirmation.path("status").asText();
        String expected = confirmation.path("expectedManagerId").asText("");
        String selected = confirmation.path("selectedManager").path("id").asText("");
        return switch (status) {
            case "MISMATCH" -> "El enunciado indica «" + displayOrFallback(expected, "sin especificar")
                    + "», pero el análisis del código propone «" + displayOrFallback(selected, "ninguna")
                    + "» como clase gestora. Confirma cuál usar antes de generar el CRUD.";
            case "NOT_DETECTED" -> "No se pudo identificar una clase gestora en el código. Revísala o "
                    + "selecciónala antes de generar el CRUD.";
            case "AMBIGUOUS_EXPECTATION" -> "El enunciado no identifica de forma inequívoca la clase gestora"
                    + (selected.isBlank() ? "." : "; el análisis propone «" + selected + "».")
                    + " Confirma la selección antes de generar el CRUD.";
            case "NOT_SPECIFIED" -> "El enunciado no especifica la clase gestora"
                    + (selected.isBlank() ? "." : "; el análisis propone «" + selected + "».")
                    + " Confirma la selección antes de generar el CRUD.";
            case "EXPECTED_TYPE_MISSING" -> "La clase gestora indicada por el enunciado («"
                    + displayOrFallback(expected, "sin nombre") + "») no aparece en el modelo esperado. "
                    + "Revisa la selección antes de generar el CRUD.";
            case "DETECTED_TYPE_MISSING" -> "La clase gestora propuesta por el análisis («"
                    + displayOrFallback(selected, "sin nombre") + "») no aparece en el modelo Java. "
                    + "Confirma qué clase usar antes de generar el CRUD.";
            case "MATCH" -> "El enunciado y el código apuntan a «"
                    + displayOrFallback(expected, "la misma clase") + "», pero la detección requiere "
                    + "confirmación. Verifica la selección antes de generar el CRUD.";
            default -> "Revisa la clase gestora propuesta antes de generar el CRUD.";
        };
    }

    private static String displayOrFallback(String value, String fallback) {
        return value.isBlank() ? fallback : value;
    }

    /**
     * Construye la sección de hallazgos con su severidad, ubicación, código y mensaje.
     *
     * <p>El panel se expande inicialmente cuando hay hallazgos para facilitar su revisión.</p>
     *
     * @param findings nodo JSON con los hallazgos del informe
     * @return panel con los hallazgos o un mensaje si no se encontraron
     */
    private static TitledPane findings(JsonNode findings) {
        VBox rows = new VBox(8);
        if (!findings.isArray() || findings.isEmpty()) {
            rows.getChildren().add(UiComponents.mutedText("No se encontraron hallazgos."));
        } else {
            for (JsonNode finding : findings) {
                String severity = finding.path("severity").asText("INFO").toLowerCase();
                Label badge = UiComponents.label(finding.path("severity").asText(),
                        List.of("model-validation-severity", "model-validation-severity-" + severity));
                badge.setMinWidth(Region.USE_PREF_SIZE);
                Label path = UiComponents.label(findingTitle(finding),
                        List.of("model-validation-finding-path"));
                Label code = UiComponents.label(finding.path("code").asText(),
                        List.of("model-validation-finding-code"));
                path.setWrapText(true);
                VBox detail = UiComponents.vBox(List.of("model-validation-finding-detail"),
                        path, code, findingMessage(finding));
                detail.setMinWidth(0);
                HBox.setHgrow(detail, Priority.ALWAYS);
                rows.getChildren().add(UiComponents.hBox(List.of("model-validation-finding"), badge, detail));
            }
        }
        TitledPane pane = detailsPane("Informe de la validación (" + arraySize(findings) + ")", rows,
                findings.isArray() && !findings.isEmpty());
        pane.setId("model-validation-findings");
        return pane;
    }

    private static String findingTitle(JsonNode finding) {
        String path = finding.path("path").asText();
        if (!finding.path("code").asText().equals("MISSING_COLLECTION_OPERATION")) {
            return path;
        }
        int operationSeparator = path.lastIndexOf('.');
        if (operationSeparator <= 0) {
            return path;
        }
        String collection = path.substring(0, operationSeparator);
        if (!collection.contains(".")) {
            return path;
        }
        return switch (path.substring(operationSeparator + 1)) {
            case "add" -> collection + ": falta un método compatible con el CRUD para añadir elementos";
            case "remove" -> collection + ": falta un método de eliminación compatible con el CRUD";
            default -> path;
        };
    }

    private static Node findingMessage(JsonNode finding) {
        String text = finding.path("message").asText();
        String examplePrefix = "Ejemplo: ";
        if (!finding.path("code").asText().equals("MISSING_COLLECTION_OPERATION")
                || text.lines().noneMatch(line -> line.startsWith(examplePrefix)
                        && !line.substring(examplePrefix.length()).isBlank())) {
            return findingMessageText(text);
        }

        VBox content = new VBox(4);
        content.getStyleClass().add("model-validation-finding-message-group");
        for (String line : text.split("\\R", -1)) {
            if (line.isBlank()) continue;
            if (line.startsWith(examplePrefix) && !line.substring(examplePrefix.length()).isBlank()) {
                content.getChildren().add(findingMessageText("Ejemplo:"));
                Label example = UiComponents.label(line.substring(examplePrefix.length()),
                        List.of("model-validation-finding-example"));
                example.setWrapText(true);
                example.setMinWidth(0);
                example.setMaxWidth(Region.USE_PREF_SIZE);
                example.setMinHeight(Region.USE_PREF_SIZE);
                content.getChildren().add(example);
            } else {
                content.getChildren().add(findingMessageText(line));
            }
        }
        return content;
    }

    private static Label findingMessageText(String text) {
        Label message = UiComponents.label(text, List.of("model-validation-finding-message"));
        message.setWrapText(true);
        message.setMinHeight(Region.USE_PREF_SIZE);
        return message;
    }

    /**
     * Crea un panel plegable para agrupar una sección de la vista del informe.
     *
     * @param title título visible de la sección
     * @param content nodo JavaFX que contiene su contenido
     * @param expanded {@code true} para mostrar inicialmente el contenido desplegado
     * @return panel configurado con el título, contenido y estado de expansión indicados
     */
    private static TitledPane detailsPane(String title, Node content, boolean expanded) {
        TitledPane pane = new TitledPane(title, content);
        pane.getStyleClass().add("model-validation-details");
        pane.setExpanded(expanded);
        return pane;
    }

    /**
     * Devuelve el número de elementos de un nodo JSON si representa una matriz.
     *
     * @param node nodo JSON que se va a consultar
     * @return número de elementos si el nodo es una matriz; en otro caso, {@code 0}
     */
    private static int arraySize(JsonNode node) {
        return node.isArray() ? node.size() : 0;
    }
}