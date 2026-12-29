package com.shahza.tickets.service;
import com.shahza.tickets.domain.Enums;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.*;

/**
 * AI assistance without an external API key.
 * Categorization uses transparent keyword scoring (a small TF-style matcher):
 * every matched keyword adds weight, the highest-scoring category wins.
 * Summary is extractive (first meaningful sentences). Suggested reply is a
 * category-aware template the agent edits before sending.
 * Set app.ai.llm-enabled=true to plug a real LLM provider in later;
 * the interface (this class) stays the same.
 */
@Service
public class AiAssistService {
  private final boolean llmEnabled;
  public AiAssistService(@Value("${app.ai.llm-enabled:false}") boolean llmEnabled) {
    this.llmEnabled = llmEnabled;
  }
  public boolean isLlmEnabled() { return llmEnabled; }

  private static final Map<Enums.Category, Map<String, Integer>> KEYWORDS = Map.of(
    Enums.Category.BILLING, Map.of("refund",3,"invoice",3,"charged",3,"payment",2,"billing",3,"price",1,"subscription",2,"cancel",1),
    Enums.Category.TECHNICAL, Map.of("error",3,"crash",3,"bug",3,"broken",2,"login fails",3,"not working",2,"timeout",2,"500",2),
    Enums.Category.ACCOUNT, Map.of("password",3,"account",2,"profile",2,"email change",3,"locked",2,"two factor",2,"2fa",2),
    Enums.Category.ORDER, Map.of("order",3,"delivery",3,"shipping",3,"tracking",2,"package",2,"arrived",1,"damaged",2)
  );
  private static final List<String> URGENT_WORDS = List.of("urgent","asap","immediately","down","outage","cannot work","blocked","critical");

  public record Classification(Enums.Category category, Enums.Priority priority, double confidence, Map<Enums.Category,Integer> scores) {}

  public Classification classify(String title, String description) {
    String text = (title + " " + description).toLowerCase(Locale.ROOT);
    Map<Enums.Category,Integer> scores = new EnumMap<>(Enums.Category.class);
    KEYWORDS.forEach((cat, words) -> {
      int score = 0;
      for (var e : words.entrySet()) if (text.contains(e.getKey())) score += e.getValue();
      scores.put(cat, score);
    });
    var best = scores.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow();
    int total = scores.values().stream().mapToInt(Integer::intValue).sum();
    Enums.Category category = best.getValue() == 0 ? Enums.Category.GENERAL : best.getKey();
    double confidence = total == 0 ? 0.0 : Math.round(best.getValue() * 100.0 / total) / 100.0;
    boolean urgent = URGENT_WORDS.stream().anyMatch(text::contains);
    Enums.Priority priority = urgent ? Enums.Priority.URGENT
        : best.getValue() >= 5 ? Enums.Priority.HIGH
        : best.getValue() >= 2 ? Enums.Priority.MEDIUM : Enums.Priority.LOW;
    return new Classification(category, priority, confidence, scores);
  }

  public String summarize(String title, String description) {
    String clean = description.strip().replaceAll("\\s+", " ");
    String[] sentences = clean.split("(?<=[.!?])\\s+");
    StringBuilder sb = new StringBuilder();
    for (String s : sentences) {
      if (sb.length() + s.length() > 240) break;
      if (!sb.isEmpty()) sb.append(" ");
      sb.append(s);
      if (sb.length() > 120) break;
    }
    if (sb.isEmpty()) sb.append(clean.length() > 240 ? clean.substring(0, 240) + "…" : clean);
    return title.strip() + " — " + sb;
  }

  public String suggestReply(Enums.Category category, String customerName) {
    String first = customerName == null || customerName.isBlank() ? "there" : customerName.split(" ")[0];
    String body = switch (category) {
      case BILLING -> "I have reviewed the charge on your account and I am checking the billing details now. I will confirm the refund/adjustment status shortly.";
      case TECHNICAL -> "Sorry you are hitting this issue. I am reproducing it on our side and will update you with the next step as soon as I have a result.";
      case ACCOUNT -> "I can help you regain access to your account. Please confirm the email linked to the account so I can verify and proceed securely.";
      case ORDER -> "I have checked your order status and I am following up with the delivery team. I will share the latest tracking update shortly.";
      case GENERAL -> "Thanks for reaching out. I am looking into this and will get back to you with an update shortly.";
    };
    return "Hi " + first + ", thanks for contacting support. " + body + " — Support Team";
  }
}
