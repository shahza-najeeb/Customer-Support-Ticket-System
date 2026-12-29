package com.shahza.tickets.service;
import com.shahza.tickets.domain.Enums;
import java.time.*;
/** First-response/resolution SLA window per priority, in hours. */
public final class SlaPolicy {
  private SlaPolicy() {}
  public static Duration windowFor(Enums.Priority priority) {
    return switch (priority) {
      case URGENT -> Duration.ofHours(4);
      case HIGH -> Duration.ofHours(8);
      case MEDIUM -> Duration.ofHours(24);
      case LOW -> Duration.ofHours(72);
    };
  }
  public static Instant dueAt(Enums.Priority priority, Instant from) {
    return from.plus(windowFor(priority));
  }
}
