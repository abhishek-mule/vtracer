package com.example.vtracer.analysis.flamegraph.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class FlameGraphTest {

  @Test
  void mergesIdenticalStacksAndAccumulatesTime() {
    FlameGraph graph = new FlameGraph();

    graph.addSample(List.of("A", "B"), 10);
    graph.addSample(List.of("A", "B"), 15);

    assertThat(graph.getFoldedStacks()).containsEntry("A;B", 25L);
    assertThat(graph.getTotalTime()).isEqualTo(25);
  }

  @Test
  void ignoresEmptyStacksAndZeroWeights() {
    FlameGraph graph = new FlameGraph();

    graph.addSample(List.of(), 10);
    graph.addSample(List.of("A"), 0);

    assertThat(graph.getFoldedStacks()).isEmpty();
    assertThat(graph.getTotalTime()).isZero();
  }

  @Test
  void keepsDistinctStacksSeparate() {
    FlameGraph graph = new FlameGraph();

    graph.addSample(List.of("A", "B"), 10);
    graph.addSample(List.of("A", "C"), 20);

    assertThat(graph.getFoldedStacks()).hasSize(2).containsEntry("A;B", 10L).containsEntry("A;C", 20L);
    assertThat(graph.getTotalTime()).isEqualTo(30);
  }
}
