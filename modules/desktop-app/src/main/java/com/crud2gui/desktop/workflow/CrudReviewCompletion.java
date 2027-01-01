package com.crud2gui.desktop.workflow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Verifies that a saved CRUD review resolves every confirmation in the current report. */
public final class CrudReviewCompletion {
    private static final Logger LOGGER = LoggerFactory.getLogger(CrudReviewCompletion.class);
    private static final ObjectMapper JSON = new ObjectMapper();

    private CrudReviewCompletion() {
    }

    public static boolean isComplete(WorkflowContext workflow, Path reportPath) {
        Path reviewPath = workflow.getRecordedCrudReview();
        if (reportPath == null || reviewPath == null
                || !Files.isRegularFile(reportPath) || !Files.isReadable(reportPath)
                || !Files.isRegularFile(reviewPath) || !Files.isReadable(reviewPath)
                || !workflow.hasCurrentValidationProvenance()) {
            return false;
        }
        try {
            String reportHash = WorkflowFileHashes.calculate(reportPath);
            String storedReportHash = workflow.getFileHash(reportPath);
            String reviewHash = workflow.getFileHash(reviewPath);
            if (storedReportHash == null || !storedReportHash.equals(reportHash)
                    || reviewHash == null
                    || !reviewHash.equals(WorkflowFileHashes.calculate(reviewPath))) {
                return false;
            }

            JsonNode report = JSON.readTree(reportPath.toFile());
            JsonNode review = JSON.readTree(reviewPath.toFile());
            if (!report.path("valid").asBoolean(false)
                    || !report.path("crudConfirmations").isArray()
                    || review.path("version").asInt(-1) != 1
                    || !reportHash.equals(review.path("reportHash").asText())
                    || !workflow.getReviewScope().equals(review.path("context").asText())
                    || !samePath(review.path("validationReport").asText(null), reportPath)
                    || !samePath(review.path("javaModel").asText(null), workflow.getSelectedJavaModel())
                    || !review.path("decisions").isArray()
                    || review.path("decisions").size() != report.path("crudConfirmations").size()) {
                return false;
            }

            JsonNode model = JSON.readTree(workflow.getSelectedJavaModel().toFile());
            for (int i = 0; i < report.path("crudConfirmations").size(); i++) {
                JsonNode confirmation = report.path("crudConfirmations").get(i);
                JsonNode decision = review.path("decisions").get(i);
                String selected = decision.path("selected").asText();
                if (!confirmation.equals(decision.path("confirmation")) || selected.isBlank()
                        || !isValidSelection(confirmation, selected, model)) {
                    return false;
                }
            }
            return true;
        } catch (IOException | RuntimeException exception) {
            LOGGER.warn("CRUD_REVIEW_STATUS_ERROR | No se pudo verificar la revisión CRUD.", exception);
            return false;
        }
    }

    private static boolean isValidSelection(JsonNode confirmation, String selected, JsonNode model) {
        return switch (confirmation.path("type").asText()) {
            case "RELATIONSHIP_KIND" -> {
                JsonNode options = confirmation.path("options");
                boolean found = false;
                boolean supportedKind = switch (selected) {
                    case "ASSOCIATION", "COMPOSITION", "AGGREGATION" -> true;
                    default -> false;
                };
                if (supportedKind && options.isArray()) {
                    for (JsonNode option : options) {
                        if (selected.equals(option.asText())) {
                            found = true;
                            break;
                        }
                    }
                }
                yield found;
            }
            case "MANAGER_SELECTION" -> {
                boolean found = false;
                JsonNode types = model.path("types");
                if (types.isArray()) {
                    for (JsonNode type : types) {
                        if ("CLASS".equals(type.path("kind").asText())
                                && selected.equals(type.path("id").asText())) {
                            found = true;
                            break;
                        }
                    }
                }
                yield found;
            }
            default -> false;
        };
    }

    private static boolean samePath(String stored, Path current) {
        return stored != null && current != null
                && Path.of(stored).toAbsolutePath().normalize().equals(current.toAbsolutePath().normalize());
    }
}
