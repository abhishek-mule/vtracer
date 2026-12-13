package com.example.vtracer.tracing.sampling;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

class AdaptiveSamplerTest {

  @Test
  void alwaysSamplesAtFullRateAndNeverAtZeroRate() {
    assertThat(new AdaptiveSampler(1.0, 0.02).shouldSample(0)).isTrue();
    assertThat(new AdaptiveSampler(0.0, 0.02).shouldSample(0)).isFalse();
  }

  @Test
  void refusesToSampleBeyondMaximumStackDepth() {
    AdaptiveSampler sampler = new AdaptiveSampler(1.0, 0.02);

    assertThat(sampler.shouldSample(511)).isTrue();
    assertThat(sampler.shouldSample(512)).isFalse();
  }

  @Test
  void reducesRateWhenOverheadIsHigh() {
    AdaptiveSampler sampler = new AdaptiveSampler(0.10, 0.02);

    sampler.adjust(0.10);

    assertThat(sampler.getSampleRate()).isCloseTo(0.07, within(1e-9));
  }

  @Test
  void increasesRateWhenOverheadIsLow() {
    AdaptiveSampler sampler = new AdaptiveSampler(0.10, 0.02);

    sampler.adjust(0.001);

    assertThat(sampler.getSampleRate()).isCloseTo(0.11, within(1e-9));
  }

  @Test
  void keepsRateWhenOverheadIsWithinTargetRange() {
    AdaptiveSampler sampler = new AdaptiveSampler(0.10, 0.02);

    sampler.adjust(0.02);

    assertThat(sampler.getSampleRate()).isCloseTo(0.10, within(1e-9));
  }

  @Test
  void neverReducesBelowMinimumRate() {
    AdaptiveSampler sampler = new AdaptiveSampler(0.001, 0.02);

    sampler.adjust(1.0);

    assertThat(sampler.getSampleRate()).isCloseTo(0.001, within(1e-9));
  }

  @Test
  void neverIncreasesAboveFullRate() {
    AdaptiveSampler sampler = new AdaptiveSampler(1.0, 0.02);

    sampler.adjust(0.0);

    assertThat(sampler.getSampleRate()).isCloseTo(1.0, within(1e-9));
  }
}
