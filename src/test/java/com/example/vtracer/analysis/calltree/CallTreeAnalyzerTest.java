package com.example.vtracer.analysis.calltree;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.vtracer.analysis.calltree.CallTreeAnalyzer.CallTree;
import com.example.vtracer.tracing.model.TraceEvent;
import java.util.List;
import org.junit.jupiter.api.Test;

class CallTreeAnalyzerTest {

  private final CallTreeAnalyzer analyzer = new CallTreeAnalyzer();

  @Test
  void buildsNestedTreeFromEnterAndExitEvents() {
    long thread = 1L;
    List<TraceEvent> events =
        List.of(
            TraceEvent.enter(thread, "A", "root", 0),
            TraceEvent.enter(thread, "B", "child", 10),
            TraceEvent.exit(thread, "B", "child", 30),
            TraceEvent.exit(thread, "A", "root", 100));

    CallTree tree = analyzer.buildTree(events);

    assertThat(tree.getRoots()).hasSize(1);
    CallTree.Node root = tree.getRoots().get(0);
    assertThat(root.getMethodSignature()).isEqualTo("A.root");
    assertThat(root.getStartTime()).isZero();
    assertThat(root.getEndTime()).isEqualTo(100);
    assertThat(root.getTotalTime()).isEqualTo(100);
    assertThat(root.isComplete()).isTrue();
    assertThat(root.getChildren()).hasSize(1);
    assertThat(root.getChildren().get(0).getMethodSignature()).isEqualTo("B.child");
    assertThat(root.getChildren().get(0).getTotalTime()).isEqualTo(20);
  }

  @Test
  void buildsIndependentRootsPerThread() {
    List<TraceEvent> events =
        List.of(
            TraceEvent.enter(1L, "A", "one", 0),
            TraceEvent.exit(1L, "A", "one", 5),
            TraceEvent.enter(2L, "B", "two", 0),
            TraceEvent.exit(2L, "B", "two", 7));

    CallTree tree = analyzer.buildTree(events);

    assertThat(tree.getRoots()).hasSize(2);
    assertThat(tree.getRoots())
        .extracting(CallTree.Node::getMethodSignature)
        .containsExactlyInAnyOrder("A.one", "B.two");
  }

  @Test
  void ignoresUnmatchedExitEvents() {
    CallTree tree = analyzer.buildTree(List.of(TraceEvent.exit(1L, "A", "missing", 1)));

    assertThat(tree.getRoots()).isEmpty();
  }

  @Test
  void closesNodeEvenWhenExitNamesDiffer() {
    CallTree tree =
        analyzer.buildTree(
            List.of(
                TraceEvent.enter(1L, "A", "entry", 0),
                TraceEvent.exit(1L, "B", "other", 10)));

    assertThat(tree.getRoots()).hasSize(1);
    assertThat(tree.getRoots().get(0).getEndTime()).isEqualTo(10);
    assertThat(tree.getRoots().get(0).isComplete()).isTrue();
  }

  @Test
  void leavesUnmatchedEnterIncomplete() {
    CallTree tree = analyzer.buildTree(List.of(TraceEvent.enter(1L, "A", "open", 0)));

    assertThat(tree.getRoots()).hasSize(1);
    assertThat(tree.getRoots().get(0).isComplete()).isFalse();
  }

  @Test
  void supportsRecursiveCalls() {
    List<TraceEvent> events =
        List.of(
            TraceEvent.enter(1L, "A", "recursive", 0),
            TraceEvent.enter(1L, "A", "recursive", 2),
            TraceEvent.exit(1L, "A", "recursive", 5),
            TraceEvent.exit(1L, "A", "recursive", 10));

    CallTree tree = analyzer.buildTree(events);

    CallTree.Node root = tree.getRoots().get(0);
    assertThat(root.getChildren()).hasSize(1);
    assertThat(root.getChildren().get(0).getMethodSignature()).isEqualTo("A.recursive");
    assertThat(root.getTotalTime()).isEqualTo(10);
    assertThat(root.getChildren().get(0).getTotalTime()).isEqualTo(3);
  }
}
