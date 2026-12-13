package com.example.vtracer.tracing.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TraceEventTest {

  @Test
  void createsEnterEvent() {
    TraceEvent event = TraceEvent.enter(7L, "com.example.Foo", "bar", 123L);

    assertThat(event.getThreadId()).isEqualTo(7L);
    assertThat(event.getClassName()).isEqualTo("com.example.Foo");
    assertThat(event.getMethodName()).isEqualTo("bar");
    assertThat(event.getMethodSignature()).isEqualTo("com.example.Foo.bar");
    assertThat(event.getTimestamp()).isEqualTo(123L);
    assertThat(event.getType()).isEqualTo(TraceEvent.Type.ENTER);
    assertThat(event.isEnter()).isTrue();
    assertThat(event.isExit()).isFalse();
  }

  @Test
  void createsExitEvent() {
    TraceEvent event = TraceEvent.exit(8L, "A", "b", 456L);

    assertThat(event.getType()).isEqualTo(TraceEvent.Type.EXIT);
    assertThat(event.isEnter()).isFalse();
    assertThat(event.isExit()).isTrue();
    assertThat(event.getMethodSignature()).isEqualTo("A.b");
  }

  @Test
  void rendersReadableToString() {
    TraceEvent event = TraceEvent.enter(1L, "C", "m", 2L);

    assertThat(event.toString()).contains("thread=1", "method=C.m", "type=ENTER", "timestamp=2");
  }
}
