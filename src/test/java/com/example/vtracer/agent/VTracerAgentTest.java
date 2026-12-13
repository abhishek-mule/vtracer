package com.example.vtracer.agent;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.vtracer.agent.VTracerAgent.VTracerContext;
import com.example.vtracer.config.VTracerConfig;
import com.example.vtracer.config.VTracerConfig.OutputFormat;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VTracerAgentTest {

  @TempDir Path tempDir;

  @Test
  void hasNoContextBeforeInitialization() {
    assertThat(VTracerAgent.getContext()).isNull();
  }

  @Test
  void disabledAgentDoesNotInitializeContext() {
    VTracerAgent.premain("enabled=false", null);

    assertThat(VTracerAgent.getContext()).isNull();
  }

  @Test
  void contextExposesConfiguredComponents() {
    VTracerConfig config =
        VTracerConfig.builder().outputDir(tempDir).outputFormat(OutputFormat.JSON).build();

    VTracerContext context = VTracerContext.create(config);

    assertThat(context.getConfig()).isSameAs(config);
    assertThat(context.getCollector()).isNotNull();
    assertThat(context.getSampler().getSampleRate()).isEqualTo(config.getInitialSampleRate());
    assertThat(context.isRunning()).isTrue();

    context.shutdown(1, TimeUnit.SECONDS);

    assertThat(context.isRunning()).isFalse();
  }

  @Test
  void shutdownFlushesCollectedEventsToJson() throws Exception {
    VTracerConfig config =
        VTracerConfig.builder().outputDir(tempDir).outputFormat(OutputFormat.JSON).build();
    VTracerContext context = VTracerContext.create(config);

    recordOneCall(context);

    context.shutdown(1, TimeUnit.SECONDS);

    assertThat(filesEndingWith(".json")).hasSize(1);
  }

  @Test
  void shutdownFlushesCollectedEventsToFoldedFile() throws Exception {
    VTracerConfig config =
        VTracerConfig.builder().outputDir(tempDir).outputFormat(OutputFormat.FOLDED).build();
    VTracerContext context = VTracerContext.create(config);

    recordOneCall(context);

    context.shutdown(1, TimeUnit.SECONDS);

    List<Path> reports = filesEndingWith(".folded");
    assertThat(reports).hasSize(1);
    assertThat(Files.readString(reports.get(0))).contains("A.m 5");
  }

  private static void recordOneCall(VTracerContext context) {
    long threadId = Thread.currentThread().getId();
    context.getCollector().onMethodEnter(threadId, "A", "m", 100);
    context.getCollector().onMethodExit(threadId, 5_000_100);
  }

  private List<Path> filesEndingWith(String suffix) throws Exception {
    try (Stream<Path> files = Files.list(tempDir)) {
      return files.filter(path -> path.toString().endsWith(suffix)).toList();
    }
  }
}
