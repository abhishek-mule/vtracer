package com.example.vtracer.analysis.flamegraph.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class ThreadFlameGraphTest {

  @Test
  void createsOneGraphPerThread() {
    ThreadFlameGraph graphs = new ThreadFlameGraph();

    FlameGraph first = graphs.getOrCreateFlameGraph(1L);
    FlameGraph second = graphs.getOrCreateFlameGraph(1L);
    FlameGraph other = graphs.getOrCreateFlameGraph(2L);

    assertThat(first).isSameAs(second);
    assertThat(first).isNotSameAs(other);
    assertThat(graphs.getFlameGraphsByThread()).hasSize(2);
  }

  @Test
  void mergesAllThreadGraphs() {
    ThreadFlameGraph graphs = new ThreadFlameGraph();
    graphs.getOrCreateFlameGraph(1L).addSample(List.of("A", "B"), 10);
    graphs.getOrCreateFlameGraph(2L).addSample(List.of("A", "B"), 5);
    graphs.getOrCreateFlameGraph(2L).addSample(List.of("A", "C"), 3);

    FlameGraph merged = graphs.merge();

    assertThat(merged.getFoldedStacks()).containsEntry("A;B", 15L).containsEntry("A;C", 3L);
    assertThat(merged.getTotalTime()).isEqualTo(18);
  }
}
