package com.example.vtracer.reporting;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.vtracer.analysis.calltree.CallTreeAnalyzer.CallTree;
import com.example.vtracer.analysis.calltree.CallTreeAnalyzer.CallTree.Node;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FlameGraphReporterTest {

  @TempDir Path tempDir;

  @Test
  void writesSingleFoldedFlameGraph() throws Exception {
    new FlameGraphReporter(tempDir).reportSync(tree());

    Path report = onlyFileEndingWith(".folded");
    assertThat(report.getFileName().toString()).startsWith("flamegraph-");
    assertThat(Files.readAllLines(report))
        .containsExactlyInAnyOrder("A.root 5", "A.root;B.child 3");
  }

  @Test
  void writesPerThreadAndMergedFlameGraphs() throws Exception {
    CallTree tree = tree();
    Node secondRoot = new Node("C.other", "C", "other", 0, 2L);
    secondRoot.setEndTime(2_000_000);
    secondRoot.setSelfTime(2_000_000);
    tree.addRoot(secondRoot);

    new FlameGraphReporter(tempDir, true).reportSync(tree);

    assertThat(filesEndingWith(".folded"))
        .anyMatch(path -> path.getFileName().toString().startsWith("flamegraph-thread-1-"))
        .anyMatch(path -> path.getFileName().toString().startsWith("flamegraph-thread-2-"))
        .anyMatch(path -> path.getFileName().toString().startsWith("flamegraph-merged-"));
  }

  @Test
  void reportAsyncWritesFlameGraph() throws Exception {
    new FlameGraphReporter(tempDir).reportAsync(tree()).join();

    assertThat(onlyFileEndingWith(".folded")).exists();
  }

  @Test
  void doesNotThrowWhenOutputDirectoryIsAFile() throws Exception {
    Path notADirectory = tempDir.resolve("not-a-directory");
    Files.writeString(notADirectory, "file");

    new FlameGraphReporter(notADirectory).reportSync(tree());
  }

  private List<Path> filesEndingWith(String suffix) throws Exception {
    try (Stream<Path> files = Files.list(tempDir)) {
      return files.filter(path -> path.toString().endsWith(suffix)).toList();
    }
  }

  private Path onlyFileEndingWith(String suffix) throws Exception {
    List<Path> matches = filesEndingWith(suffix);
    assertThat(matches).hasSize(1);
    return matches.get(0);
  }

  private static CallTree tree() {
    Node root = new Node("A.root", "A", "root", 0, 1L);
    root.setEndTime(8_000_000);
    root.setSelfTime(5_000_000);
    Node child = new Node("B.child", "B", "child", 1_000_000, 1L);
    child.setEndTime(4_000_000);
    child.setSelfTime(3_000_000);
    root.addChild(child);

    CallTree tree = new CallTree();
    tree.addRoot(root);
    return tree;
  }
}
