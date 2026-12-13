package com.example.vtracer.analysis.flamegraph.export;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.vtracer.analysis.flamegraph.model.FlameGraph;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FoldedStackExporterTest {

  @TempDir Path tempDir;

  @Test
  void exportsSamplesInFoldedFormat() throws Exception {
    FlameGraph graph = new FlameGraph();
    graph.addSample(List.of("A", "B"), 5_000_000);
    graph.addSample(List.of("A", "C"), 1_000_000);

    Path output = tempDir.resolve("nested/dir/graph.folded");
    FoldedStackExporter.export(graph, output);

    assertThat(output).exists();
    assertThat(Files.readAllLines(output))
        .containsExactlyInAnyOrder("A;B 5", "A;C 1");
  }

  @Test
  void dropsSamplesSmallerThanOneMillisecond() throws Exception {
    FlameGraph graph = new FlameGraph();
    graph.addSample(List.of("A"), 999_999);

    Path output = tempDir.resolve("small.folded");
    FoldedStackExporter.export(graph, output);

    assertThat(Files.readAllLines(output)).isEmpty();
  }

  @Test
  void exportsCustomTimeUnitsWithHeader() throws Exception {
    FlameGraph graph = new FlameGraph();
    graph.addSample(List.of("A"), 2_000_000_000L);

    Path nanos = tempDir.resolve("graph-ns.folded");
    FoldedStackExporter.exportWithUnit(graph, nanos, "ns");
    assertThat(Files.readAllLines(nanos))
        .containsExactly("# Flame graph data", "# Time unit: ns", "A 2000000000");

    Path micros = tempDir.resolve("graph-us.folded");
    FoldedStackExporter.exportWithUnit(graph, micros, "us");
    assertThat(Files.readAllLines(micros)).contains("A 2000000");

    Path millis = tempDir.resolve("graph-ms.folded");
    FoldedStackExporter.exportWithUnit(graph, millis, "ms");
    assertThat(Files.readAllLines(millis)).contains("A 2000");

    Path seconds = tempDir.resolve("graph-s.folded");
    FoldedStackExporter.exportWithUnit(graph, seconds, "s");
    assertThat(Files.readAllLines(seconds)).contains("A 2");

    Path unknown = tempDir.resolve("graph-unknown.folded");
    FoldedStackExporter.exportWithUnit(graph, unknown, "ticks");
    assertThat(Files.readAllLines(unknown)).contains("A 2000000000");
  }
}
