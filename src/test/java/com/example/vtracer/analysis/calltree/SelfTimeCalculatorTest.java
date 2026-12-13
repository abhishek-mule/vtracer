package com.example.vtracer.analysis.calltree;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.vtracer.analysis.calltree.CallTreeAnalyzer.CallTree;
import com.example.vtracer.tracing.model.TraceEvent;
import java.util.List;
import org.junit.jupiter.api.Test;

class SelfTimeCalculatorTest {

  private final CallTreeAnalyzer analyzer = new CallTreeAnalyzer();
  private final SelfTimeCalculator calculator = new SelfTimeCalculator();

  @Test
  void subtractsChildTimeFromParentTime() {
    CallTree tree =
        analyzer.buildTree(
            List.of(
                TraceEvent.enter(1L, "A", "root", 0),
                TraceEvent.enter(1L, "B", "first", 10),
                TraceEvent.exit(1L, "B", "first", 30),
                TraceEvent.enter(1L, "C", "second", 40),
                TraceEvent.exit(1L, "C", "second", 100),
                TraceEvent.exit(1L, "A", "root", 100)));

    calculator.calculate(tree);

    CallTree.Node root = tree.getRoots().get(0);
    assertThat(root.getSelfTime()).isEqualTo(20);
    assertThat(root.getChildren().get(0).getSelfTime()).isEqualTo(20);
    assertThat(root.getChildren().get(1).getSelfTime()).isEqualTo(60);
  }

  @Test
  void incompleteNodesHaveNoSelfTime() {
    CallTree tree = analyzer.buildTree(List.of(TraceEvent.enter(1L, "A", "open", 0)));

    calculator.calculate(tree);

    assertThat(tree.getRoots().get(0).getSelfTime()).isZero();
  }

  @Test
  void clampsNegativeSelfTimeToZero() {
    CallTree.Node root = new CallTree.Node("A.root", "A", "root", 0, 1L);
    CallTree.Node child = new CallTree.Node("B.child", "B", "child", 0, 1L);
    root.addChild(child);

    root.setEndTime(10);
    child.setEndTime(50);

    CallTree tree = new CallTree();
    tree.addRoot(root);

    calculator.calculate(tree);

    assertThat(root.getSelfTime()).isZero();
  }
}
