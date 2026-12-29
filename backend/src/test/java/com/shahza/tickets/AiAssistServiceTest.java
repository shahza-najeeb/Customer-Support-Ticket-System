package com.shahza.tickets;
import com.shahza.tickets.domain.Enums;
import com.shahza.tickets.service.AiAssistService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class AiAssistServiceTest {
  private final AiAssistService ai = new AiAssistService(false);
  @Test void billingKeywordsClassifyAsBilling() {
    var c = ai.classify("Refund please", "I was charged twice, invoice shows duplicate payment");
    assertEquals(Enums.Category.BILLING, c.category());
    assertTrue(c.confidence() > 0.5);
  }
  @Test void urgentWordsRaisePriority() {
    var c = ai.classify("App down", "Urgent outage, cannot work, error on every screen");
    assertEquals(Enums.Priority.URGENT, c.priority());
    assertEquals(Enums.Category.TECHNICAL, c.category());
  }
  @Test void unknownTextFallsBackToGeneralLow() {
    var c = ai.classify("Hello", "Just saying thanks for the newsletter");
    assertEquals(Enums.Category.GENERAL, c.category());
    assertEquals(Enums.Priority.LOW, c.priority());
    assertEquals(0.0, c.confidence());
  }
  @Test void summaryAndReplyAreGenerated() {
    String summary = ai.summarize("Login issue", "Password reset link expired. I tried twice today.");
    assertTrue(summary.startsWith("Login issue"));
    String reply = ai.suggestReply(Enums.Category.ACCOUNT, "Shahza Najeeb");
    assertTrue(reply.contains("Hi Shahza"));
  }
}
