package com.example.vtracer.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

class TimeUtilsTest {

  @Test
  void convertsNanosecondsToSmallerUnits() {
    assertThat(TimeUtils.nanosToMillis(1_500_000L)).isEqualTo(1L);
    assertThat(TimeUtils.nanosToMicros(1_500L)).isEqualTo(1L);
    assertThat(TimeUtils.nanosToSeconds(1_500_000_000L)).isCloseTo(1.5, within(1e-9));
  }

  @Test
  void convertsZeroAndNegativeValues() {
    assertThat(TimeUtils.nanosToMillis(0L)).isZero();
    assertThat(TimeUtils.nanosToMicros(0L)).isZero();
    assertThat(TimeUtils.nanosToSeconds(0L)).isZero();
    assertThat(TimeUtils.nanosToMillis(-2_000_000L)).isEqualTo(-2L);
  }

  @Test
  void formatsNanosecondsWithTheMostReadableUnit() {
    assertThat(TimeUtils.formatNanos(999L)).isEqualTo("999ns");
    assertThat(TimeUtils.formatNanos(1_500L)).isEqualTo("1.50µs");
    assertThat(TimeUtils.formatNanos(1_500_000L)).isEqualTo("1.50ms");
    assertThat(TimeUtils.formatNanos(1_500_000_000L)).isEqualTo("1.50s");
  }

  @Test
  void usesNanosecondsBelowTheMicrosecondBoundary() {
    assertThat(TimeUtils.formatNanos(1_000L)).isEqualTo("1.00µs");
    assertThat(TimeUtils.formatNanos(999_999L)).isEqualTo("1000.00µs");
  }
}
