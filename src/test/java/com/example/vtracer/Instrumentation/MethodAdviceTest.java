package com.example.vtracer.Instrumentation;

import static org.assertj.core.api.Assertions.assertThatCode;

import org.junit.jupiter.api.Test;

class MethodAdviceTest {

  @Test
  void enterIsANoOpWhenTheAgentIsNotRunning() {
    org.assertj.core.api.Assertions.assertThat(MethodAdvice.enter("A", "m")).isZero();
  }

  @Test
  void exitIsANoOpWithoutAStartedCall() {
    assertThatCode(() -> MethodAdvice.exit(0L, null)).doesNotThrowAnyException();
    assertThatCode(() -> MethodAdvice.exit(123L, null)).doesNotThrowAnyException();
  }
}
