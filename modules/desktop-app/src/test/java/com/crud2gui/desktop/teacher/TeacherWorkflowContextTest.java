package com.crud2gui.desktop.teacher;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.crud2gui.desktop.workflow.ValidationStatus;
import com.crud2gui.desktop.workflow.WorkflowFileHashes;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TeacherWorkflowContextTest {

    @TempDir
    Path directory;

    @Test
    void persistsReviewHashAndInvalidatesItWhenValidationChanges() throws Exception {
        Path state = directory.resolve("workflow.json");
        Path report = Files.writeString(directory.resolve("report.json"), "{}");
        Path review = Files.writeString(directory.resolve("review.json"), "original");
        TeacherWorkflowContext context = new TeacherWorkflowContext(state);
        context.recordValidationReport(report, ValidationStatus.PENDING_REVIEW);
        context.recordCrudReview(review);
        String hash = context.getFileHash(review);
        context.recordValidationReport(report, ValidationStatus.PENDING_REVIEW);
        assertEquals(review, context.getRecordedCrudReview());
        Files.writeString(review, "changed");
        TeacherWorkflowContext restored = new TeacherWorkflowContext(state);
        assertEquals(review, restored.getRecordedCrudReview());
        assertEquals(hash, restored.getFileHash(review));
        assertTrue(restored.isFileChanged(review));
        Files.writeString(report, "{\"changed\":true}");
        restored.recordValidationReport(report, ValidationStatus.PENDING_REVIEW);
        assertNull(restored.getRecordedCrudReview());
        assertNull(new TeacherWorkflowContext(state).getRecordedCrudReview());
        assertTrue(Files.exists(review));
        Path replacement = Files.writeString(directory.resolve("replacement.json"), "{}");
        restored.recordCrudReview(replacement);
        restored.recordValidationReport(report, ValidationStatus.PENDING_REVIEW);
        assertEquals(replacement, restored.getRecordedCrudReview());
    }

    @Test
    void persistsSuggestionsAndManualValidationSelections() throws Exception {
        Path stateFile = directory.resolve("workflow.json");
        Path extracted = Files.writeString(directory.resolve("statement.txt"), "statement");
        Path filtered = Files.writeString(directory.resolve("statement-filtered.txt"), "filtered");
        Path inferred = Files.writeString(directory.resolve("inferred-validated.json"), "{}");
        Path generated = Files.writeString(directory.resolve("inferred-generated.json"), "{}");
        Path javaModel = Files.writeString(directory.resolve("java.json"), "{}");
        Path manualJavaModel = Files.writeString(directory.resolve("manual-java.json"), "{}");
        Path validationReport = Files.writeString(directory.resolve("validation-report.json"),
            "{\"valid\":true,\"readyForCrud\":true}");
        Path prompt = Files.writeString(directory.resolve("prompt.txt"), "instructions");

        TeacherWorkflowContext context = new TeacherWorkflowContext(stateFile);
        context.recordExtractedText(extracted);
        assertEquals(extracted, context.getSuggestedStatementText());
        context.recordFilteredText(filtered);
        context.selectPromptFile(prompt);
        context.selectModelProvider("fake-provider");
        context.selectModel("fake-model");
        context.recordGeneratedStatementModel(generated);
        context.recordConfirmedStatementModel(inferred);
        context.recordCodeModel(javaModel);
        context.selectJavaModel(manualJavaModel);
        context.recordValidationReport(validationReport);

        TeacherWorkflowContext restored = new TeacherWorkflowContext(stateFile);

        assertEquals(filtered, restored.getSelectedStatementText());
        assertEquals(extracted, restored.getExtractedText());
        assertEquals(filtered, restored.getFilteredText());
        assertEquals(generated, restored.getGeneratedStatementModel());
        assertEquals(inferred, restored.getSelectedInferredModel());
        assertEquals(validationReport, restored.getValidationReport());
        assertEquals(ValidationStatus.PROVENANCE_UNVERIFIED, restored.getValidationStatus());
        assertEquals(prompt, restored.getSelectedPromptFile());
        assertEquals("fake-provider", restored.getSelectedModelProviderId());
        assertEquals("fake-model", restored.getSelectedModelId());
        assertEquals(manualJavaModel, restored.getSelectedJavaModel());
        assertEquals(javaModel, restored.getSuggestedJavaModel());
    }

    @Test
    void persistsAndRestoresSelectedCodeFolder() throws Exception {
        Path stateFile = directory.resolve("workflow.json");
        Path codeFolder = Files.createDirectory(directory.resolve("src"));
        Path source = Files.writeString(codeFolder.resolve("Example.java"), "class Example {}");
        TeacherWorkflowContext context = new TeacherWorkflowContext(stateFile);

        context.selectCodeFolder(codeFolder);
        String originalHash = context.getFileHash(codeFolder);
        assertTrue(originalHash.matches("[0-9a-f]{64}"));
        Files.writeString(source, "class Example { int changed; }");

        TeacherWorkflowContext restored = new TeacherWorkflowContext(stateFile);
        assertEquals(codeFolder, restored.getSelectedCodeFolder());
        assertEquals(originalHash, restored.getFileHash(codeFolder));
        assertTrue(restored.isFileChanged(codeFolder));
    }

    @Test
    void storesAccountContextInHashedFileUnderTeacherWorkflowsDirectory() throws Exception {
        String originalUserHome = System.getProperty("user.home");
        System.setProperty("user.home", directory.toString());
        try {
            TeacherWorkflowContext context = new TeacherWorkflowContext("test-account");
            context.selectModelProvider("fake-provider");
            TeacherWorkflowContext defaultContext = new TeacherWorkflowContext();
            defaultContext.selectModelProvider("default-provider");

            Path workflowDirectory = directory.resolve(".crud2gui").resolve("teacher-workflows");
            assertTrue(Files.isDirectory(workflowDirectory));
            try (Stream<Path> stateFiles = Files.list(workflowDirectory)) {
                List<Path> files = stateFiles.toList();
                assertEquals(2, files.size());
                assertTrue(files.stream().allMatch(stateFile ->
                        stateFile.getFileName().toString().matches("[0-9a-f]{64}\\.json")
                                && Files.isRegularFile(stateFile)));
            }
        } finally {
            if (originalUserHome == null) {
                System.clearProperty("user.home");
            } else {
                System.setProperty("user.home", originalUserHome);
            }
        }
    }

    @Test
    void ignoresOldVersionOneContextWithoutFileHashes() throws Exception {
        Path stateFile = directory.resolve("old-teacher-workflow.json");
        Path oldPdf = Files.writeString(directory.resolve("old-statement.pdf"), "test");
        Files.writeString(stateFile, "{\"version\":1,\"statementPdf\":\""
                + oldPdf.toString().replace("\\", "\\\\") + "\"}");

        TeacherWorkflowContext context = new TeacherWorkflowContext(stateFile);

        assertFalse(context.hasSavedContext());
        assertNull(context.getStatementPdf());
    }

    @Test
    void onlySuggestsConfirmedInferredModelsAndFallsBackToExtractedText() throws Exception {
        Path stateFile = directory.resolve("workflow.json");
        Path extracted = Files.writeString(directory.resolve("statement.txt"), "statement");
        Path generated = Files.writeString(directory.resolve("generated.json"), "{}");
        TeacherWorkflowContext context = new TeacherWorkflowContext(stateFile);

        context.recordExtractedText(extracted);
        context.recordGeneratedStatementModel(generated);

        assertEquals(extracted, context.getSuggestedStatementText());
        assertNull(context.getSuggestedInferredModel());
        assertNull(context.getSelectedInferredModel());
    }

    @Test
    void changingStatementInputClearsAnOldManualExpectedModel() throws Exception {
        Path stateFile = directory.resolve("workflow.json");
        Path firstInput = Files.writeString(directory.resolve("first.txt"), "first");
        Path secondInput = Files.writeString(directory.resolve("second.txt"), "second");
        Path oldModel = Files.writeString(directory.resolve("old-validated.json"), "{}");
        TeacherWorkflowContext context = new TeacherWorkflowContext(stateFile);

        context.selectStatementText(firstInput);
        context.selectInferredModel(oldModel);
        context.selectStatementText(secondInput);

        assertNull(context.getSelectedInferredModel());
        assertNull(context.getSuggestedInferredModel());
        assertEquals(secondInput, context.getSelectedStatementText());
    }

    @Test
    void changingValidatedModelsClearsValidationStatus() throws Exception {
        Path stateFile = directory.resolve("workflow.json");
        Path javaModel = Files.writeString(directory.resolve("java.json"), "{}");
        Path report = Files.writeString(directory.resolve("report.json"),
                "{\"valid\":true,\"readyForCrud\":true}");
        TeacherWorkflowContext context = new TeacherWorkflowContext(stateFile);
        context.recordValidationReport(report, ValidationStatus.READY_FOR_CRUD);

        context.selectJavaModel(javaModel);

        assertNull(context.getValidationReport());
        assertEquals(ValidationStatus.NOT_VALIDATED, context.getValidationStatus());
    }

    @Test
    void marksValidationPendingWhenJavaSourcesChangeAfterValidation() throws Exception {
        Path stateFile = directory.resolve("workflow.json");
        Path codeFolder = Files.createDirectory(directory.resolve("src"));
        Path source = Files.writeString(codeFolder.resolve("Example.java"), "class Example {}");
        Path codeModel = Files.writeString(directory.resolve("code-model.json"), "{}");
        Path expectedModel = Files.writeString(directory.resolve("expected-model.json"), "{}");
        Path reportFile = directory.resolve("validation-report.json");
        String sourceHash = WorkflowFileHashes.calculate(codeFolder);
        String codeModelHash = WorkflowFileHashes.calculate(codeModel);

        ObjectNode report = new ObjectMapper().createObjectNode();
        report.put("valid", true);
        report.put("readyForCrud", true);
        report.put("actualModel", codeModel.toAbsolutePath().normalize().toString());
        report.put("expectedModel", expectedModel.toAbsolutePath().normalize().toString());
        ObjectNode provenance = report.putObject("sourceProvenance");
        provenance.put("status", "VERIFIED");
        provenance.put("sourceFolder", codeFolder.toAbsolutePath().normalize().toString());
        provenance.put("generatedModel", codeModel.toAbsolutePath().normalize().toString());
        provenance.put("actualModel", codeModel.toAbsolutePath().normalize().toString());
        provenance.put("expectedModel", expectedModel.toAbsolutePath().normalize().toString());
        provenance.put("sourceHashAtExtraction", sourceHash);
        provenance.put("sourceHashAtValidation", sourceHash);
        provenance.put("modelHashAtExtraction", codeModelHash);
        provenance.put("actualModelHashAtValidation", codeModelHash);
        provenance.put("expectedModelHashAtValidation", WorkflowFileHashes.calculate(expectedModel));
        new ObjectMapper().writeValue(reportFile.toFile(), report);

        TeacherWorkflowContext context = new TeacherWorkflowContext(stateFile);
        context.selectCodeFolder(codeFolder);
        context.recordCodeModel(codeModel, sourceHash, codeModelHash);
        context.selectInferredModel(expectedModel);
        context.recordValidationReport(reportFile, ValidationStatus.READY_FOR_CRUD);
        assertEquals(ValidationStatus.READY_FOR_CRUD, context.getValidationStatus());

        Files.writeString(source, "class Example { int changed; }");

        assertEquals(ValidationStatus.PROVENANCE_UNVERIFIED, context.getValidationStatus());
    }

    @Test
    void changingPromptClearsAnOldManualExpectedModel() throws Exception {
        Path stateFile = directory.resolve("workflow.json");
        Path statement = Files.writeString(directory.resolve("statement.txt"), "statement");
        Path oldModel = Files.writeString(directory.resolve("old-validated.json"), "{}");
        Path prompt = Files.writeString(directory.resolve("prompt.txt"), "new prompt");
        TeacherWorkflowContext context = new TeacherWorkflowContext(stateFile);

        context.selectStatementText(statement);
        context.selectInferredModel(oldModel);
        context.selectPromptFile(prompt);

        assertNull(context.getSelectedInferredModel());
        assertNull(context.getSuggestedInferredModel());
    }

    @Test
    void preservesPersistedLocalModelAndValidationWhenLlmInputsChange() throws Exception {
        Path stateFile = directory.resolve("workflow.json");
        Path statement = Files.writeString(directory.resolve("statement.txt"), "Enunciado.");
        Path local = Files.writeString(directory.resolve("local.json"), "{}");
        Path confirmed = Files.writeString(directory.resolve("local-reviewed.json"), "{}");
        Path prompt = Files.writeString(directory.resolve("prompt.txt"), "Instrucciones.");
        Path report = Files.writeString(directory.resolve("report.json"), "{\"valid\":true,\"readyForCrud\":true}");
        TeacherWorkflowContext context = new TeacherWorkflowContext(stateFile);
        context.selectStatementText(statement);
        context.recordLocalStatementModel(local);
        context.recordConfirmedStatementModel(confirmed);
        context.recordValidationReport(report, ValidationStatus.READY_FOR_CRUD);

        TeacherWorkflowContext restored = new TeacherWorkflowContext(stateFile);
        restored.selectPromptFile(prompt);
        restored.selectModelProvider("fake");
        restored.selectModel("fake-model");
        restored = new TeacherWorkflowContext(stateFile);
        assertTrue(restored.isStatementModelLocal());
        assertEquals(local, restored.getGeneratedStatementModel());
        assertEquals(confirmed, restored.getSuggestedInferredModel());
        assertEquals(report, restored.getValidationReport());

        restored.selectStatementText(Files.writeString(directory.resolve("other.txt"), "Otro enunciado."));
        restored = new TeacherWorkflowContext(stateFile);
        assertFalse(restored.isStatementModelLocal());
        assertNull(restored.getGeneratedStatementModel());
        assertNull(restored.getSuggestedInferredModel());
        assertNull(restored.getValidationReport());
    }

    @Test
    void replacingLocalModelWithGeneratedModelRestoresLlmInputInvalidation() throws Exception {
        Path stateFile = directory.resolve("workflow.json");
        Path local = Files.writeString(directory.resolve("local.json"), "{}");
        Path generated = Files.writeString(directory.resolve("generated.json"), "{}");
        TeacherWorkflowContext context = new TeacherWorkflowContext(stateFile);
        context.recordLocalStatementModel(local);
        context.recordGeneratedStatementModel(generated);

        TeacherWorkflowContext restored = new TeacherWorkflowContext(stateFile);
        assertFalse(restored.isStatementModelLocal());
        restored.selectModel("different-model");
        assertNull(restored.getGeneratedStatementModel());
    }

    @Test
    void resetClearsPersistedContextWithoutDeletingGeneratedFiles() throws Exception {
        Path stateFile = directory.resolve("workflow.json");
        Path pdf = Files.writeString(directory.resolve("statement.pdf"), "not deleted");
        Path prompt = Files.writeString(directory.resolve("prompt.txt"), "instructions");
        TeacherWorkflowContext context = new TeacherWorkflowContext(stateFile);
        context.selectStatementPdf(pdf);
        context.selectPromptFile(prompt);
        context.selectModelProvider("groq");
        context.selectModel("qwen/qwen3.8-27b");

        assertTrue(context.hasSavedContext());
        context.reset();

        TeacherWorkflowContext restored = new TeacherWorkflowContext(stateFile);
        assertFalse(restored.hasSavedContext());
        assertNull(restored.getStatementPdf());
        assertNull(restored.getSelectedPromptFile());
        assertNull(restored.getSelectedModelProviderId());
        assertNull(restored.getSelectedModelId());
        assertTrue(Files.exists(pdf));
    }

    @Test
    void successfulGenerationUpdatesThePromptHashAndClearsItsChangedState() throws Exception {
        Path state = directory.resolve("prompt-generation.json");
        Path prompt = Files.writeString(directory.resolve("prompt.txt"), "original");
        Path model = Files.writeString(directory.resolve("model.json"), "{}");
        TeacherWorkflowContext context = new TeacherWorkflowContext(state);
        context.selectPromptFile(prompt);
        String originalHash = context.getFileHash(prompt);
        Files.writeString(prompt, "nuevo");
        context = new TeacherWorkflowContext(state);
        assertTrue(context.isFileChanged(prompt));
        context.selectStatementText(Files.writeString(directory.resolve("otro.txt"), "otro enunciado"));
        assertEquals(originalHash, context.getFileHash(prompt));

        context.recordGeneratedStatementModel(model, prompt, WorkflowFileHashes.calculateUtf8("nuevo"));

        assertEquals(WorkflowFileHashes.calculate(prompt), context.getFileHash(prompt));
        assertFalse(context.isFileChanged(prompt));
        TeacherWorkflowContext restored = new TeacherWorkflowContext(state);
        assertFalse(restored.isFileChanged(prompt));
        assertEquals(context.getFileHash(prompt), restored.getFileHash(prompt));
        Files.writeString(prompt, "modificado otra vez");
        assertTrue(new TeacherWorkflowContext(state).isFileChanged(prompt));
    }

    @Test
    void generationDoesNotHidePromptEditsMadeAfterItsContentWasLoaded() throws Exception {
        Path state = directory.resolve("prompt-edited-during-generation.json");
        Path prompt = Files.writeString(directory.resolve("prompt.txt"), "contenido utilizado");
        Path model = Files.writeString(directory.resolve("model.json"), "{}");
        TeacherWorkflowContext context = new TeacherWorkflowContext(state);
        context.selectPromptFile(prompt);
        String usedHash = WorkflowFileHashes.calculateUtf8("contenido utilizado");
        Files.writeString(prompt, "edicion posterior");

        context.recordGeneratedStatementModel(model, prompt, usedHash);

        assertEquals(usedHash, context.getFileHash(prompt));
        assertTrue(context.isFileChanged(prompt));
        assertTrue(new TeacherWorkflowContext(state).isFileChanged(prompt));
    }

    @Test
    void persistsTheInitialFileHashWithoutRecalculatingItOnLaterChanges() throws Exception {
        Path stateFile = directory.resolve("workflow.json");
        Path pdf = Files.writeString(directory.resolve("statement.pdf"), "abc");
        Path prompt = Files.writeString(directory.resolve("prompt.txt"), "instructions");
        TeacherWorkflowContext context = new TeacherWorkflowContext(stateFile);

        context.selectStatementPdf(pdf);
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                context.getFileHash(pdf));

        Files.writeString(pdf, "changed");
        context.selectPromptFile(prompt);

        TeacherWorkflowContext restored = new TeacherWorkflowContext(stateFile);
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                restored.getFileHash(pdf));
        assertTrue(restored.isFileChanged(pdf));
        assertFalse(restored.isFileChanged(prompt));
        assertNull(restored.getFileHash(directory));
    }
}