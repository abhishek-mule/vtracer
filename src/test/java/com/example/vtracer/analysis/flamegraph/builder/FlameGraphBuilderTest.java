package com.example.vtracer.analysis.flamegraph.builder;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.vtracer.analysis.calltree.CallTreeAnalyzer.CallTree;
import com.example.vtracer.analysis.calltree.CallTreeAnalyzer.CallTree.Node;
import com.example.vtracer.analysis.flamegraph.model.FlameGraph;
import com.example.vtracer.analysis.flamegraph.model.ThreadFlameGraph;
import org.junit.jupiter.api.Test;

class FlameGraphBuilderTest {

  @Test
  void emitsOneStackPerNodeWithSelfTime() {
    Node root = completeNode("A.root", 0, 100);
    root.setSelfTime(20);
    Node child = completeNode("B.child", 10, 30);
    child.setSelfTime(20);
    root.addChild(child);

    CallTree tree = new CallTree();
    tree.addRoot(root);

    FlameGraph graph = FlameGraphBuilder.build(tree);

    assertThat(graph.getFoldedStacks())
        .containsEntry("A.root", 20L)
        .containsEntry("A.root;B.child", 20L);
    assertThat(graph.getTotalTime()).isEqualTo(40);
  }

  @Test
  void skipsIncompleteNodes() {
    Node incomplete = new Node("A.open", "A", "open", 0, 1L);
    incomplete.setSelfTime(10);

    CallTree tree = new CallTree();
    tree.addRoot(incomplete);

    assertThat(FlameGraphBuilder.build(tree).getFoldedStacks()).isEmpty();
  }

  @Test
  void buildsPerThreadGraphsAndMergesThem() {
    Node first = completeNode("A.one", 0, 10);
    first.setSelfTime(10);
    Node second = new Node("B.two", "B", "two", 0, 2L);
    second.setEndTime(20);
    second.setSelfTime(20);

    CallTree tree = new CallTree();
    tree.addRoot(first);
    tree.addRoot(second);

    ThreadFlameGraph perThread = FlameGraphBuilder.buildPerThread(tree);

    assertThat(perThread.getFlameGraphsByThread()).containsKeys(1L, 2L);
    assertThat(perThread.merge().getFoldedStacks())
        .containsEntry("A.one", 10L)
        .containsEntry("B.two", 20L);
  }

  private static Node completeNode(String signature, long start, long end) {
    String[] parts = signature.split("\\.");
    Node node = new Node(signature, parts[0], parts[1], start, 1L);
    node.setEndTime(end);
    return node;
  }
}
