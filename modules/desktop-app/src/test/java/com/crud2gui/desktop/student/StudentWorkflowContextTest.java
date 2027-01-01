package com.crud2gui.desktop.student;

import com.crud2gui.desktop.workflow.ValidationStatus;
import com.crud2gui.desktop.workflow.WorkflowFileHashes;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StudentWorkflowContextTest {

    @TempDir
    Path directory;

    @Test
    void persistsReviewHashAndInvalidatesItWhenValidationChanges() throws Exception {
        Path state = directory.resolve("workflow.json");
        Path report = Files.writeString(directory.resolve("report.json"), "{}");
        Path review = Files.writeString(directory.resolve("review.json"), "original");
        StudentWorkflowContext context = new StudentWorkflowContext(state);
        context.recordValidationReport(report, ValidationStatus.PENDING_REVIEW);
        context.recordCrudReview(review);
        String hash = context.getFileHash(review);
        context.recordValidationReport(report, ValidationStatus.PENDING_REVIEW);
        assertEquals(review, context.getRecordedCrudReview());
        Files.writeString(review, "changed");
        StudentWorkflowContext restored = new StudentWorkflowContext(state);
        assertEquals(review, restored.getRecordedCrudReview());
        assertEquals(hash, restored.getFileHash(review));
        assertTrue(restored.isFileChanged(review));
        restored.selectInferredModel(Files.writeString(directory.resolve("new-model.json"), "{}"));
        assertNull(restored.getRecordedCrudReview());
        assertNull(new StudentWorkflowContext(state).getRecordedCrudReview());
        assertTrue(Files.exists(review));
    }

    @Test
    void keepsPreviousReviewWhenContextCannotBePersisted() throws Exception {
        Path state = directory.resolve("workflow.json");
        Path first = Files.writeString(directory.resolve("first.json"), "{}");
        Path second = Files.writeString(directory.resolve("second.json"), "{\"new\":true}");
        StudentWorkflowContext context = new StudentWorkflowContext(state);
        context.recordCrudReview(first);
        String originalHash = context.getFileHash(first);
        Files.delete(state);
        Files.createDirectory(state);
        assertThrows(IOException.class, () -> context.recordCrudReview(second));
        assertEquals(first, context.getRecordedCrudReview());
        assertEquals(originalHash, context.getFileHash(first));
        assertNull(context.getFileHash(second));
    }

    @Test
    void restoresSelectedModelsAndResetKeepsModelFiles() throws Exception {
        Path stateFile = directory.resolve("student-workflow.json");
        Path codeFolder = Files.createDirectory(directory.resolve("src"));
        Path javaModel = Files.writeString(directory.resolve("java-model.json"), "{}");
        Path expectedModel = Files.writeString(directory.resolve("expected-model.json"), "{}");
        Path validationReport = Files.writeString(directory.resolve("validation-report.json"),
            "{\"valid\":true,\"readyForCrud\":false}");
        StudentWorkflowContext context = new StudentWorkflowContext(stateFile);

        context.selectCodeFolder(codeFolder);
        context.recordCodeModel(javaModel);
        context.selectInferredModel(expectedModel);
        context.recordValidationReport(validationReport, ValidationStatus.PENDING_REVIEW);

        StudentWorkflowContext restored = new StudentWorkflowContext(stateFile);
        assertTrue(restored.hasSavedContext());
        assertEquals(codeFolder, restored.getSelectedCodeFolder());
        assertEquals(javaModel, restored.getGeneratedCodeModel());
        assertEquals(javaModel, restored.getSelectedJavaModel());
        assertEquals(expectedModel, restored.getSelectedInferredModel());
        assertEquals(validationReport, restored.getValidationReport());
        assertEquals(ValidationStatus.PROVENANCE_UNVERIFIED, restored.getValidationStatus());
        assertFalse(restored.isJavaModelManual());
        assertTrue(restored.isInferredModelManual());

        restored.reset();

        StudentWorkflowContext reset = new StudentWorkflowContext(stateFile);
        assertFalse(reset.hasSavedContext());
        assertNull(reset.getSelectedJavaModel());
        assertNull(reset.getSelectedInferredModel());
        assertEquals(ValidationStatus.NOT_VALIDATED, reset.getValidationStatus());
        assertTrue(Files.exists(javaModel));
        assertTrue(Files.exists(expectedModel));
    }

    @Test
    void distinguishesPendingConfirmationsFromChangedProvenance() throws Exception {
        Path folder = Files.createDirectory(directory.resolve("verified-source"));
        Path source = Files.writeString(folder.resolve("Example.java"), "class Example {}");
        Path model = Files.writeString(directory.resolve("verified-model.json"), "{}");
        Path expected = Files.writeString(directory.resolve("verified-reference.json"), "{}");
        Path report = directory.resolve("verified-report.json");
        String sourceHash = WorkflowFileHashes.calculate(folder);
        String modelHash = WorkflowFileHashes.calculate(model);
        var json = new ObjectMapper().createObjectNode();
        json.put("valid", true);
        json.put("readyForCrud", false);
        json.put("actualModel", model.toString());
        json.put("expectedModel", expected.toString());
        json.putArray("crudConfirmations");
        var provenance = json.putObject("sourceProvenance");
        provenance.put("status", "VERIFIED");
        provenance.put("sourceFolder", folder.toString());
        provenance.put("generatedModel", model.toString());
        provenance.put("actualModel", model.toString());
        provenance.put("expectedModel", expected.toString());
        provenance.put("sourceHashAtExtraction", sourceHash);
        provenance.put("sourceHashAtValidation", sourceHash);
        provenance.put("modelHashAtExtraction", modelHash);
        provenance.put("actualModelHashAtValidation", modelHash);
        provenance.put("expectedModelHashAtValidation", WorkflowFileHashes.calculate(expected));
        new ObjectMapper().writeValue(report.toFile(), json);
        StudentWorkflowContext context = new StudentWorkflowContext(directory.resolve("student-verified.json"));
        context.selectCodeFolder(folder);
        context.recordCodeModel(model, sourceHash, modelHash);
        context.selectInferredModel(expected);
        context.recordValidationReport(report, ValidationStatus.PENDING_REVIEW);
        assertEquals(ValidationStatus.PENDING_REVIEW, context.getValidationStatus());
        Path review = directory.resolve("review.json");
        var storedReview = new ObjectMapper().createObjectNode();
        storedReview.put("version", 1);
        storedReview.put("context", context.getReviewScope());
        storedReview.put("validationReport", report.toString());
        storedReview.put("reportHash", WorkflowFileHashes.calculate(report));
        storedReview.put("javaModel", model.toString());
        storedReview.putArray("decisions");
        new ObjectMapper().writeValue(review.toFile(), storedReview);
        context.recordCrudReview(review);
        assertEquals(ValidationStatus.CRUD_REVIEW_COMPLETE, context.getValidationStatus());
        Files.writeString(review, "changed");
        assertEquals(ValidationStatus.PENDING_REVIEW, context.getValidationStatus());
        Files.writeString(source, "class Example { int changed; }");
        assertEquals(ValidationStatus.PROVENANCE_UNVERIFIED, context.getValidationStatus());
    }

    @Test
    void persistsTheInitialFileHashWithoutRecalculatingItOnLaterChanges() throws Exception {
        Path stateFile = directory.resolve("student-workflow.json");
        Path model = Files.writeString(directory.resolve("model.json"), "abc");
        Path reference = Files.writeString(directory.resolve("reference.json"), "{}");
        StudentWorkflowContext context = new StudentWorkflowContext(stateFile);

        context.recordCodeModel(model);
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                context.getFileHash(model));

        Files.writeString(model, "changed");
        context.selectInferredModel(reference);

        StudentWorkflowContext restored = new StudentWorkflowContext(stateFile);
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                restored.getFileHash(model));
        assertTrue(restored.isFileChanged(model));
        assertFalse(restored.isFileChanged(reference));
        assertNull(restored.getFileHash(directory));
    }

    @Test
    void persistsAndDetectsChangesInTheJavaSourceFolder() throws Exception {
        Path stateFile = directory.resolve("student-source-folder.json");
        Path sourceFolder = Files.createDirectory(directory.resolve("source"));
        Path source = Files.writeString(sourceFolder.resolve("Example.java"), "class Example {}");
        StudentWorkflowContext context = new StudentWorkflowContext(stateFile);

        context.selectCodeFolder(sourceFolder);
        String originalHash = context.getFileHash(sourceFolder);
        assertTrue(originalHash.matches("[0-9a-f]{64}"));

        Files.writeString(source, "class Example { int changed; }");
        Files.writeString(sourceFolder.resolve("Added.java"), "class Added {}");
        StudentWorkflowContext restored = new StudentWorkflowContext(stateFile);

        assertEquals(originalHash, restored.getFileHash(sourceFolder));
        assertTrue(restored.isFileChanged(sourceFolder));
    }

    @Test
    void ignoresOldVersionOneContextWithoutFileHashes() throws Exception {
        Path stateFile = directory.resolve("old-student-workflow.json");
        Path oldModel = Files.writeString(directory.resolve("old-model.json"), "{}");
        Files.writeString(stateFile, "{\"version\":1,\"codeModel\":\""
                + oldModel.toString().replace("\\", "\\\\") + "\"}");

        StudentWorkflowContext context = new StudentWorkflowContext(stateFile);

        assertFalse(context.hasSavedContext());
        assertNull(context.getGeneratedCodeModel());
    }
}
