package com.example.vtracer.reporting;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.vtracer.analysis.calltree.CallTreeAnalyzer.CallTree;
import com.example.vtracer.analysis.calltree.CallTreeAnalyzer.CallTree.Node;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JsonReporterTest {

  @TempDir Path tempDir;

  private final ObjectMapper objectMapper = new ObjectMapper();

  @Test
  void writesCallTreeAsJson() throws Exception {
    CallTree tree = treeWithOneChild();
    JsonReporter reporter = new JsonReporter(tempDir);

    reporter.reportSync(tree);

    Path report = onlyFileEndingWith(".json");
    JsonNode root = objectMapper.readTree(Files.readString(report));
    JsonNode firstRoot = root.get("roots").get(0);

    assertThat(firstRoot.get("method").asText()).isEqualTo("A.root");
    assertThat(firstRoot.get("className").asText()).isEqualTo("A");
    assertThat(firstRoot.get("methodName").asText()).isEqualTo("root");
    assertThat(firstRoot.get("threadId").asLong()).isEqualTo(1L);
    assertThat(firstRoot.get("totalTimeNs").asLong()).isEqualTo(100);
    assertThat(firstRoot.get("children")).hasSize(1);
    assertThat(firstRoot.get("children").get(0).get("method").asText()).isEqualTo("B.child");
  }

  @Test
  void reportAsyncWritesTheSameReport() throws Exception {
    JsonReporter reporter = new JsonReporter(tempDir);

    reporter.reportAsync(treeWithOneChild()).join();

    JsonNode root = objectMapper.readTree(Files.readString(onlyFileEndingWith(".json")));
    assertThat(root.get("roots")).hasSize(1);
  }

  @Test
  void escapesSpecialCharacters() throws Exception {
    Node node = new Node("A.\"quoted\"\\path\nline", "A", "m\tname", 0, 1L);
    node.setEndTime(10);
    node.setSelfTime(10);
    CallTree tree = new CallTree();
    tree.addRoot(node);

    new JsonReporter(tempDir).reportSync(tree);

    JsonNode parsed = objectMapper.readTree(Files.readString(onlyFileEndingWith(".json")));
    assertThat(parsed.get("roots").get(0).get("method").asText())
        .isEqualTo("A.\"quoted\"\\path\nline");
    assertThat(parsed.get("roots").get(0).get("methodName").asText()).isEqualTo("m\tname");
  }

  @Test
  void doesNotThrowWhenOutputDirectoryIsAFile() throws Exception {
    Path notADirectory = tempDir.resolve("not-a-directory");
    Files.writeString(notADirectory, "file");

    new JsonReporter(notADirectory).reportSync(treeWithOneChild());
  }

  private Path onlyFileEndingWith(String suffix) throws Exception {
    try (Stream<Path> files = Files.list(tempDir)) {
      List<Path> matches = files.filter(path -> path.toString().endsWith(suffix)).toList();
      assertThat(matches).hasSize(1);
      return matches.get(0);
    }
  }

  private static CallTree treeWithOneChild() {
    Node root = new Node("A.root", "A", "root", 0, 1L);
    root.setEndTime(100);
    root.setSelfTime(60);
    Node child = new Node("B.child", "B", "child", 10, 1L);
    child.setEndTime(50);
    child.setSelfTime(40);
    root.addChild(child);

    CallTree tree = new CallTree();
    tree.addRoot(root);
    return tree;
  }
}
