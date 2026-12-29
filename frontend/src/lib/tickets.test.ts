import { describe, expect, it } from "vitest";
import { classify, demoTickets, filterTickets, isSlaBreached } from "./tickets";
describe("classify", () => {
  it("classifies billing text", () => {
    expect(classify("Refund", "charged twice, invoice payment").category).toBe("BILLING");
  });
  it("raises urgent priority", () => {
    expect(classify("App down", "urgent outage, cannot work").priority).toBe("URGENT");
  });
  it("falls back to general", () => {
    expect(classify("Hello", "thanks").category).toBe("GENERAL");
  });
});
describe("filter and SLA", () => {
  it("filters by search and status", () => {
    expect(filterTickets(demoTickets, "refund", "ALL")).toHaveLength(1);
    expect(filterTickets(demoTickets, "", "OPEN")).toHaveLength(1);
  });
  it("detects breached SLA only for unresolved tickets", () => {
    expect(demoTickets.some((t) => isSlaBreached(t))).toBe(true);
    expect(isSlaBreached({ ...demoTickets[1], status: "RESOLVED" })).toBe(false);
  });
});
