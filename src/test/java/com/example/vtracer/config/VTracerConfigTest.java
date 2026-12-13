package com.example.vtracer.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.vtracer.config.VTracerConfig.OutputFormat;
import com.example.vtracer.util.TimeUtils;
import java.nio.file.Path;
import java.nio.file.Paths;
import net.bytebuddy.description.method.MethodDescription;
import net.bytebuddy.description.type.TypeDescription;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;

class VTracerConfigTest {

  @Test
  void usesDocumentedDefaultsWhenNoArgumentsAreGiven() {
    VTracerConfig config = VTracerConfig.parse(null);

    assertThat(config.isEnabled()).isTrue();
    assertThat(config.getInitialSampleRate()).isEqualTo(0.05);
    assertThat(config.getTargetOverhead()).isEqualTo(0.02);
    assertThat(config.getBufferSize()).isEqualTo(65536);
    assertThat(config.getMaxStackDepth()).isEqualTo(512);
    assertThat(config.getOutputFormat()).isEqualTo(OutputFormat.FOLDED);
    assertThat(config.getReportIntervalSeconds()).isEqualTo(60);
    assertThat(config.getOutputDir()).isEqualTo(Paths.get(System.getProperty("java.io.tmpdir"), "vtracer"));
    assertThat(config.getClassIncludePattern()).isNull();
    assertThat(config.getClassExcludePattern()).isNull();
    assertThat(config.getMethodIncludePattern().pattern()).isEqualTo(".*");
  }

  @Test
  void treatsEmptyArgumentsLikeDefaults() {
    VTracerConfig config = VTracerConfig.parse("   ");

    assertThat(config.isEnabled()).isTrue();
    assertThat(config.getInitialSampleRate()).isEqualTo(0.05);
  }

  @Test
  void parsesEverySupportedArgument() {
    VTracerConfig config =
        VTracerConfig.parse(
            "enabled=false,sampleRate=0.25,targetOverhead=0.1,bufferSize=1024,"
                + "classInclude=com\\.example\\..*,classExclude=com\\.example\\.internal\\..*,"
                + "output=/tmp/vtracer-out,format=json,reportInterval=15");

    assertThat(config.isEnabled()).isFalse();
    assertThat(config.getInitialSampleRate()).isEqualTo(0.25);
    assertThat(config.getTargetOverhead()).isEqualTo(0.1);
    assertThat(config.getBufferSize()).isEqualTo(1024);
    assertThat(config.getClassIncludePattern().pattern()).isEqualTo("com\\.example\\..*");
    assertThat(config.getClassExcludePattern().pattern()).isEqualTo("com\\.example\\.internal\\..*");
    assertThat(config.getOutputDir()).isEqualTo(Paths.get("/tmp/vtracer-out"));
    assertThat(config.getOutputFormat()).isEqualTo(OutputFormat.JSON);
    assertThat(config.getReportIntervalSeconds()).isEqualTo(15);
  }

  @Test
  void ignoresMalformedPairsAndTrimsWhitespace() {
    VTracerConfig config = VTracerConfig.parse(" broken , sampleRate = 0.5 ,empty=,novalue");

    assertThat(config.getInitialSampleRate()).isEqualTo(0.5);
    assertThat(config.getOutputFormat()).isEqualTo(OutputFormat.FOLDED);
  }

  @Test
  void keepsEqualsSignsInsideValues() {
    VTracerConfig config = VTracerConfig.parse("classInclude=foo=bar");

    assertThat(config.getClassIncludePattern().pattern()).isEqualTo("foo=bar");
  }

  @Test
  void rejectsInvalidSampleRates() {
    assertThatThrownBy(() -> VTracerConfig.builder().initialSampleRate(-0.01))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("Sample rate");
    assertThatThrownBy(() -> VTracerConfig.builder().initialSampleRate(1.01))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("Sample rate");
  }

  @Test
  void rejectsInvalidTargetOverhead() {
    assertThatThrownBy(() -> VTracerConfig.builder().targetOverhead(-0.1))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("Target overhead");
    assertThatThrownBy(() -> VTracerConfig.builder().targetOverhead(2.0))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("Target overhead");
  }

  @Test
  void onlyAcceptsPowerOfTwoBufferSizes() {
    assertThat(VTracerConfig.builder().bufferSize(1).build().getBufferSize()).isEqualTo(1);
    assertThat(VTracerConfig.builder().bufferSize(2).build().getBufferSize()).isEqualTo(2);
    assertThat(VTracerConfig.builder().bufferSize(4096).build().getBufferSize()).isEqualTo(4096);

    assertThatThrownBy(() -> VTracerConfig.builder().bufferSize(0))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("power of 2");
    assertThatThrownBy(() -> VTracerConfig.builder().bufferSize(3))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("power of 2");
  }

  @Test
  void classMatcherExcludesJdkAndAgentClassesByDefault() {
    VTracerConfig config = VTracerConfig.builder().build();

    assertThat(config.getClassMatcher().matches(new TypeDescription.ForLoadedType(String.class)))
        .isFalse();
    assertThat(config.getClassMatcher().matches(new TypeDescription.ForLoadedType(TimeUtils.class)))
        .isFalse();
    assertThat(config.getClassMatcher().matches(new TypeDescription.ForLoadedType(Assertions.class)))
        .isTrue();
  }

  @Test
  void classMatcherHonoursIncludeAndExcludePatterns() {
    VTracerConfig included =
        VTracerConfig.builder().classInclude("org\\.assertj\\..*").build();
    assertThat(included.getClassMatcher().matches(new TypeDescription.ForLoadedType(Assertions.class)))
        .isTrue();

    VTracerConfig excluded =
        VTracerConfig.builder().classExclude("org\\.assertj\\..*").build();
    assertThat(excluded.getClassMatcher().matches(new TypeDescription.ForLoadedType(Assertions.class)))
        .isFalse();
  }

  @Test
  void methodMatcherAcceptsConcreteMethodsOnly() throws Exception {
    VTracerConfig config = VTracerConfig.builder().build();
    var matcher = config.getMethodMatcher();

    assertThat(matcher.matches(new MethodDescription.ForLoadedMethod(String.class.getMethod("length"))))
        .isTrue();
    assertThat(matcher.matches(new MethodDescription.ForLoadedMethod(Runnable.class.getMethod("run"))))
        .isFalse();
    assertThat(
            matcher.matches(
                new MethodDescription.ForLoadedMethod(System.class.getMethod("currentTimeMillis"))))
        .isFalse();
    assertThat(
            matcher.matches(
                new MethodDescription.ForLoadedConstructor(
                    String.class.getDeclaredConstructor())))
        .isFalse();
  }

  @Test
  void builderAllowsOverridingOutputSettings() {
    Path output = Paths.get("/tmp/output");

    VTracerConfig config =
        VTracerConfig.builder()
            .enabled(false)
            .classInclude("a.*")
            .classExclude("b.*")
            .methodInclude("c.*")
            .maxStackDepth(64)
            .outputDir(output)
            .outputFormat(OutputFormat.JSON)
            .reportIntervalSeconds(5)
            .build();

    assertThat(config.isEnabled()).isFalse();
    assertThat(config.getClassIncludePattern().pattern()).isEqualTo("a.*");
    assertThat(config.getClassExcludePattern().pattern()).isEqualTo("b.*");
    assertThat(config.getMethodIncludePattern().pattern()).isEqualTo("c.*");
    assertThat(config.getMaxStackDepth()).isEqualTo(64);
    assertThat(config.getOutputDir()).isEqualTo(output);
    assertThat(config.getOutputFormat()).isEqualTo(OutputFormat.JSON);
    assertThat(config.getReportIntervalSeconds()).isEqualTo(5);
  }
}
