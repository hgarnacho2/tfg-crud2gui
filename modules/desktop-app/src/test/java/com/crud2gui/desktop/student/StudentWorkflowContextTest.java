package com.crud2gui.desktop.student;

import com.crud2gui.desktop.workflow.ValidationStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StudentWorkflowContextTest {

    @TempDir
    Path directory;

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
        assertEquals(ValidationStatus.PENDING_REVIEW, restored.getValidationStatus());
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
