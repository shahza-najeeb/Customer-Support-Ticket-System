export type Status = "OPEN" | "IN_PROGRESS" | "WAITING_ON_CUSTOMER" | "RESOLVED" | "CLOSED";
export type Priority = "LOW" | "MEDIUM" | "HIGH" | "URGENT";
export type Category = "BILLING" | "TECHNICAL" | "ACCOUNT" | "ORDER" | "GENERAL";
export interface Ticket {
  id: number; title: string; description: string; status: Status; priority: Priority;
  category: Category; customer: string; assignee?: string; slaDueAt: string;
  aiSummary: string; aiSuggestedReply: string; createdAt: string;
  comments: { author: string; body: string; internalNote?: boolean }[];
}
const KEYWORDS: Record<Category, Record<string, number>> = {
  BILLING: { refund: 3, invoice: 3, charged: 3, payment: 2, billing: 3, subscription: 2 },
  TECHNICAL: { error: 3, crash: 3, bug: 3, broken: 2, "not working": 2, timeout: 2 },
  ACCOUNT: { password: 3, account: 2, profile: 2, locked: 2, "2fa": 2 },
  ORDER: { order: 3, delivery: 3, shipping: 3, tracking: 2, package: 2, damaged: 2 },
  GENERAL: {},
};
const URGENT = ["urgent", "asap", "immediately", "down", "outage", "cannot work", "blocked", "critical"];
/** Mirrors the backend AiAssistService keyword scoring for instant demo feedback. */
export function classify(title: string, description: string): { category: Category; priority: Priority; confidence: number } {
  const text = `${title} ${description}`.toLowerCase();
  const scores = (Object.keys(KEYWORDS) as Category[]).map((cat) => ({
    cat,
    score: Object.entries(KEYWORDS[cat]).reduce((s, [w, weight]) => s + (text.includes(w) ? weight : 0), 0),
  }));
  const best = scores.reduce((a, b) => (b.score > a.score ? b : a));
  const total = scores.reduce((s, x) => s + x.score, 0);
  const urgent = URGENT.some((w) => text.includes(w));
  return {
    category: best.score === 0 ? "GENERAL" : best.cat,
    priority: urgent ? "URGENT" : best.score >= 5 ? "HIGH" : best.score >= 2 ? "MEDIUM" : "LOW",
    confidence: total === 0 ? 0 : Math.round((best.score / total) * 100) / 100,
  };
}
export function slaHours(priority: Priority): number {
  return { URGENT: 4, HIGH: 8, MEDIUM: 24, LOW: 72 }[priority];
}
export function isSlaBreached(t: Ticket, now = new Date()): boolean {
  return t.status !== "RESOLVED" && t.status !== "CLOSED" && new Date(t.slaDueAt) < now;
}
export function filterTickets(tickets: Ticket[], q: string, status: Status | "ALL"): Ticket[] {
  const needle = q.trim().toLowerCase();
  return tickets.filter((t) =>
    (status === "ALL" || t.status === status) &&
    (!needle || `${t.title} ${t.description} ${t.customer}`.toLowerCase().includes(needle)));
}
export const demoTickets: Ticket[] = [
  { id: 1, title: "Charged twice for subscription", description: "I was charged twice this month and need a refund for the duplicate payment.",
    status: "IN_PROGRESS", priority: "HIGH", category: "BILLING", customer: "Demo Customer", assignee: "Asha Agent",
    slaDueAt: new Date(Date.now() + 5 * 3600e3).toISOString(),
    aiSummary: "Charged twice for subscription — duplicate payment, refund requested.",
    aiSuggestedReply: "Hi Demo, thanks for contacting support. I have reviewed the charge and I am checking the billing details now.",
    createdAt: new Date(Date.now() - 3 * 3600e3).toISOString(),
    comments: [{ author: "Asha Agent", body: "Checking with billing team.", internalNote: true }] },
  { id: 2, title: "App crashes on login", description: "Error and crash every time I login. Urgent, I cannot work.",
    status: "OPEN", priority: "URGENT", category: "TECHNICAL", customer: "Demo Customer",
    slaDueAt: new Date(Date.now() - 1 * 3600e3).toISOString(),
    aiSummary: "App crashes on login — urgent, customer blocked.",
    aiSuggestedReply: "Hi Demo, sorry you are hitting this issue. I am reproducing it on our side now.",
    createdAt: new Date(Date.now() - 5 * 3600e3).toISOString(), comments: [] },
  { id: 3, title: "Order delivery delayed", description: "My order tracking stopped updating and the package has not arrived.",
    status: "WAITING_ON_CUSTOMER", priority: "MEDIUM", category: "ORDER", customer: "Demo Customer", assignee: "Asha Agent",
    slaDueAt: new Date(Date.now() + 20 * 3600e3).toISOString(),
    aiSummary: "Order delivery delayed — tracking stale.",
    aiSuggestedReply: "Hi Demo, I have checked your order status and I am following up with the delivery team.",
    createdAt: new Date(Date.now() - 26 * 3600e3).toISOString(),
    comments: [{ author: "Asha Agent", body: "Could you confirm the delivery address?" }] },
  { id: 4, title: "Password reset link expired", description: "My account password reset link keeps expiring and 2fa is locked.",
    status: "OPEN", priority: "MEDIUM", category: "ACCOUNT", customer: "Priya Nair",
    slaDueAt: new Date(Date.now() + 10 * 3600e3).toISOString(),
    aiSummary: "Password reset link expired — account access blocked by 2FA.",
    aiSuggestedReply: "Hi Priya, I have sent a fresh secure reset link and unlocked the 2FA step for you.",
    createdAt: new Date(Date.now() - 2 * 3600e3).toISOString(), comments: [] },
  { id: 5, title: "Invoice copy for last quarter", description: "Please share the billing invoice copies for our finance records.",
    status: "RESOLVED", priority: "LOW", category: "BILLING", customer: "Rahul Menon", assignee: "Asha Agent",
    slaDueAt: new Date(Date.now() + 40 * 3600e3).toISOString(),
    aiSummary: "Invoice copies requested for finance records.",
    aiSuggestedReply: "Hi Rahul, the invoice copies are attached. Let us know if you need anything else.",
    createdAt: new Date(Date.now() - 50 * 3600e3).toISOString(),
    comments: [{ author: "Asha Agent", body: "Invoices shared by email." }] },
  { id: 6, title: "Damaged package received", description: "The order package arrived damaged and the item inside is broken.",
    status: "IN_PROGRESS", priority: "HIGH", category: "ORDER", customer: "Sneha Pillai", assignee: "Asha Agent",
    slaDueAt: new Date(Date.now() + 6 * 3600e3).toISOString(),
    aiSummary: "Damaged package received — replacement or refund needed.",
    aiSuggestedReply: "Hi Sneha, sorry about the damage. I am arranging a replacement shipment today.",
    createdAt: new Date(Date.now() - 8 * 3600e3).toISOString(), comments: [] },
];
