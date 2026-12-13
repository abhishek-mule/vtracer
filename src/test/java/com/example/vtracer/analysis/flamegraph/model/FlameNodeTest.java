package com.example.vtracer.analysis.flamegraph.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class FlameNodeTest {

  @Test
  void accumulatesSelfTime() {
    FlameNode node = new FlameNode("A.m");

    node.addSelfTime(10);
    node.addSelfTime(5);

    assertThat(node.getSelfTime()).isEqualTo(15);
    assertThat(node.getMethodSignature()).isEqualTo("A.m");
  }

  @Test
  void createsAndReusesChildren() {
    FlameNode root = new FlameNode("root");

    FlameNode first = root.getOrCreateChild("child");
    FlameNode second = root.getOrCreateChild("child");

    assertThat(first).isSameAs(second);
    assertThat(root.getChildren()).containsExactly(first);
  }

  @Test
  void totalTimeIncludesChildrenRecursively() {
    FlameNode root = new FlameNode("root");
    root.addSelfTime(5);
    FlameNode child = root.getOrCreateChild("child");
    child.addSelfTime(7);
    child.getOrCreateChild("grandchild").addSelfTime(11);

    assertThat(root.getTotalTime()).isEqualTo(23);
    assertThat(child.getTotalTime()).isEqualTo(18);
  }
}
