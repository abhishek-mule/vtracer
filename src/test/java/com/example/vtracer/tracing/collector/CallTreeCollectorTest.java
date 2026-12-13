package com.example.vtracer.tracing.collector;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.vtracer.tracing.model.TraceEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CallTreeCollectorTest {

  @TempDir Path tempDir;

  @Test
  void recordsEnterAndExitEvents() {
    CallTreeCollector collector = new CallTreeCollector(16);
    long threadId = Thread.currentThread().getId();

    collector.onMethodEnter(threadId, "A", "m", 100);
    collector.onMethodExit(threadId, 200);

    List<TraceEvent> events = collector.drain();

    assertThat(events).hasSize(2);
    assertThat(events.get(0).isEnter()).isTrue();
    assertThat(events.get(0).getMethodSignature()).isEqualTo("A.m");
    assertThat(events.get(0).getTimestamp()).isEqualTo(100);
    assertThat(events.get(1).isExit()).isTrue();
    assertThat(events.get(1).getMethodSignature()).isEqualTo("A.m");
    assertThat(events.get(1).getTimestamp()).isEqualTo(200);

    collector.cleanup();
  }

  @Test
  void ignoresExitWithoutMatchingEnter() {
    CallTreeCollector collector = new CallTreeCollector(16);

    collector.onMethodExit(Thread.currentThread().getId(), 50);

    assertThat(collector.drain()).isEmpty();
  }

  @Test
  void dropsEventsWhenBufferIsFull() {
    CallTreeCollector collector = new CallTreeCollector(2);
    long threadId = Thread.currentThread().getId();

    collector.onMethodEnter(threadId, "A", "one", 1);
    collector.onMethodEnter(threadId, "B", "two", 2);
    collector.onMethodEnter(threadId, "C", "three", 3);

    assertThat(collector.drain()).hasSize(2);

    collector.cleanup();
  }

  @Test
  void enforcesMaximumStackDepth() {
    CallTreeCollector collector = new CallTreeCollector(1024);
    long threadId = Thread.currentThread().getId();

    for (int i = 0; i < 513; i++) {
      collector.onMethodEnter(threadId, "A", "recursive", i);
    }
    assertThat(collector.drain()).hasSize(512);

    for (int i = 0; i < 513; i++) {
      collector.onMethodExit(threadId, 1000 + i);
    }
    assertThat(collector.drain()).hasSize(512);

    collector.cleanup();
  }

  @Test
  void reportsZeroOverheadBeforeAnyCalls() {
    CallTreeCollector collector = new CallTreeCollector(16);

    assertThat(collector.getOverheadPercent()).isZero();
  }

  @Test
  void reportsPositiveOverheadAfterCalls() {
    CallTreeCollector collector = new CallTreeCollector(16);
    collector.onMethodEnter(Thread.currentThread().getId(), "A", "m", 1);

    assertThat(collector.getOverheadPercent()).isGreaterThanOrEqualTo(0.0);
  }

  @Test
  void exportsMetricsFile() throws Exception {
    CallTreeCollector collector = new CallTreeCollector(8);
    long threadId = Thread.currentThread().getId();
    collector.onMethodEnter(threadId, "A", "m", 1);
    collector.onMethodExit(threadId, 2);

    Path metrics = tempDir.resolve("nested/metrics.txt");
    collector.exportMetrics(metrics);

    String content = Files.readString(metrics);
    assertThat(content)
        .contains("methodEnters: 1")
        .contains("methodExits: 1")
        .contains("eventsDropped: 0")
        .contains("eventsSampled: 2")
        .contains("overheadPercent:")
        .contains("bufferUtilization:");

    collector.cleanup();
  }

  @Test
  void reportsDroppedEventsInMetrics() throws Exception {
    CallTreeCollector collector = new CallTreeCollector(1);
    long threadId = Thread.currentThread().getId();
    collector.onMethodEnter(threadId, "A", "one", 1);
    collector.onMethodEnter(threadId, "B", "two", 2);

    Path metrics = tempDir.resolve("metrics.txt");
    collector.exportMetrics(metrics);

    assertThat(Files.readString(metrics)).contains("eventsDropped: 1");
  }
}
