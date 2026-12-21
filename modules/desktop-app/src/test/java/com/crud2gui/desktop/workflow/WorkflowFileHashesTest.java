package com.crud2gui.desktop.workflow;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkflowFileHashesTest {

    @TempDir
    Path directory;

    @Test
    void hashesJavaSourcesRecursivelyAndIgnoresOtherFiles() throws Exception {
        Path sourceFolder = Files.createDirectory(directory.resolve("src"));
        Path packageFolder = Files.createDirectories(sourceFolder.resolve("example"));
        Path source = Files.writeString(packageFolder.resolve("Example.java"), "class Example {}");
        WorkflowFileHashes captured = capture(sourceFolder);
        String initialHash = WorkflowFileHashes.calculate(sourceFolder);

        assertTrue(captured.get(sourceFolder).matches("[0-9a-f]{64}"));
        assertTrue(initialHash.matches("[0-9a-f]{64}"));
        Files.writeString(sourceFolder.resolve("README.txt"), "not part of the Java source hash");
        assertFalse(changed(captured, sourceFolder));

        Files.writeString(source, "class Example { int value; }");
        assertTrue(changed(captured, sourceFolder));
        assertFalse(initialHash.equals(WorkflowFileHashes.calculate(sourceFolder)));
    }

    @Test
    void detectsAddedRemovedAndRenamedJavaSources() throws Exception {
        Path sourceFolder = Files.createDirectory(directory.resolve("src"));
        Path original = Files.writeString(sourceFolder.resolve("Original.java"), "class Original {}");
        WorkflowFileHashes captured = capture(sourceFolder);

        Path added = Files.writeString(sourceFolder.resolve("Added.java"), "class Added {}");
        assertTrue(changed(captured, sourceFolder));
        Files.delete(added);

        Files.delete(original);
        assertTrue(changed(captured, sourceFolder));

        Files.writeString(original, "class Original {}");
        Path renamed = sourceFolder.resolve("Renamed.java");
        Files.move(original, renamed);
        assertTrue(changed(captured, sourceFolder));
    }

    private WorkflowFileHashes capture(Path sourceFolder) throws IOException {
        WorkflowFileHashes hashes = new WorkflowFileHashes();
        hashes.capture(sourceFolder);
        ObjectNode stored = new ObjectMapper().createObjectNode();
        hashes.write(stored);
        WorkflowFileHashes restored = new WorkflowFileHashes();
        restored.read(stored.path("fileHashes"));
        return restored;
    }

    private boolean changed(WorkflowFileHashes hashes, Path sourceFolder) throws IOException {
        hashes.detectChanges(sourceFolder);
        return hashes.isChanged(sourceFolder);
    }
}
