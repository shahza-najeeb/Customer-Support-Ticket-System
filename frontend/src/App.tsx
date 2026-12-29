import { useEffect, useMemo, useRef, useState } from "react";
import { classify, demoTickets, filterTickets, isSlaBreached, slaHours,
  type Category, type Priority, type Status, type Ticket } from "./lib/tickets";

const DEMO = import.meta.env.VITE_DEMO_MODE !== "false";
const API = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080";
const STATUSES: Status[] = ["OPEN", "IN_PROGRESS", "WAITING_ON_CUSTOMER", "RESOLVED", "CLOSED"];
const PRIORITIES: Priority[] = ["LOW", "MEDIUM", "HIGH", "URGENT"];
const CATEGORIES: Category[] = ["BILLING", "TECHNICAL", "ACCOUNT", "ORDER", "GENERAL"];

const STATUS_META: Record<Status, { label: string; color: string; soft: string }> = {
  OPEN: { label: "Open", color: "#2563eb", soft: "#dbeafe" },
  IN_PROGRESS: { label: "In progress", color: "#7c3aed", soft: "#ede9fe" },
  WAITING_ON_CUSTOMER: { label: "Waiting on customer", color: "#d97706", soft: "#fef3c7" },
  RESOLVED: { label: "Resolved", color: "#059669", soft: "#d1fae5" },
  CLOSED: { label: "Closed", color: "#64748b", soft: "#e2e8f0" },
};
const PRIORITY_META: Record<Priority, { color: string; soft: string; icon: string }> = {
  LOW: { color: "#16a34a", soft: "#dcfce7", icon: "●" },
  MEDIUM: { color: "#ca8a04", soft: "#fef9c3", icon: "●●" },
  HIGH: { color: "#ea580c", soft: "#ffedd5", icon: "●●●" },
  URGENT: { color: "#dc2626", soft: "#fee2e2", icon: "●●●●" },
};
const CATEGORY_META: Record<Category, { color: string; soft: string; icon: string }> = {
  BILLING: { color: "#db2777", soft: "#fce7f3", icon: "💳" },
  TECHNICAL: { color: "#0891b2", soft: "#cffafe", icon: "🛠" },
  ACCOUNT: { color: "#7c3aed", soft: "#ede9fe", icon: "👤" },
  ORDER: { color: "#d97706", soft: "#fef3c7", icon: "📦" },
  GENERAL: { color: "#475569", soft: "#e2e8f0", icon: "💬" },
};

function useAnimatedNumber(value: number) {
  const [shown, setShown] = useState(0);
  const prev = useRef(0);
  useEffect(() => {
    const from = prev.current; const start = performance.now();
    let raf = 0;
    const tick = (now: number) => {
      const p = Math.min(1, (now - start) / 600);
      setShown(Math.round(from + (value - from) * (1 - Math.pow(1 - p, 3))));
      if (p < 1) raf = requestAnimationFrame(tick); else prev.current = value;
    };
    raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
  }, [value]);
  return shown;
}

function StatCard({ icon, label, value, gradient, hint }: {
  icon: string; label: string; value: number; gradient: string; hint: string;
}) {
  const shown = useAnimatedNumber(value);
  return (
    <div className="stat-card" style={{ background: gradient }}>
      <div className="stat-icon" aria-hidden="true">{icon}</div>
      <div><strong>{shown}</strong><span>{label}</span><small>{hint}</small></div>
    </div>
  );
}

function Donut({ tickets }: { tickets: Ticket[] }) {
  const total = Math.max(1, tickets.length);
  let offset = 25;
  const segments = STATUSES.map((s) => {
    const count = tickets.filter((t) => t.status === s).length;
    const pct = (count / total) * 100;
    const seg = { s, count, pct, dash: `${pct} ${100 - pct}`, offset };
    offset -= pct;
    return seg;
  }).filter((x) => x.count > 0);
  return (
    <div className="chart-card">
      <h3>Tickets by status</h3>
      <div className="donut-wrap">
        <svg viewBox="0 0 42 42" className="donut" role="img" aria-label="Ticket status distribution">
          <circle cx="21" cy="21" r="15.915" fill="none" stroke="#eef2f7" strokeWidth="5" />
          {segments.map((seg) => (
            <circle key={seg.s} cx="21" cy="21" r="15.915" fill="none"
              stroke={STATUS_META[seg.s].color} strokeWidth="5"
              strokeDasharray={seg.dash} strokeDashoffset={seg.offset}
              className="donut-seg" />
          ))}
          <text x="21" y="20" textAnchor="middle" className="donut-total">{tickets.length}</text>
          <text x="21" y="25.5" textAnchor="middle" className="donut-label">tickets</text>
        </svg>
        <ul className="legend">
          {STATUSES.map((s) => (
            <li key={s}><i style={{ background: STATUS_META[s].color }} />
              {STATUS_META[s].label}<b>{tickets.filter((t) => t.status === s).length}</b></li>
          ))}
        </ul>
      </div>
    </div>
  );
}

function PriorityBars({ tickets }: { tickets: Ticket[] }) {
  const max = Math.max(1, ...PRIORITIES.map((p) => tickets.filter((t) => t.priority === p).length));
  return (
    <div className="chart-card">
      <h3>Tickets by priority</h3>
      {PRIORITIES.map((p) => {
        const count = tickets.filter((t) => t.priority === p).length;
        return (
          <div className="bar-row" key={p}>
            <span className="bar-label" style={{ color: PRIORITY_META[p].color }}>{p}</span>
            <div className="bar-track">
              <div className="bar-fill" style={{
                width: `${(count / max) * 100}%`,
                background: `linear-gradient(90deg, ${PRIORITY_META[p].color}99, ${PRIORITY_META[p].color})`,
              }} />
            </div>
            <b>{count}</b>
          </div>
        );
      })}
      <p className="muted small">SLA targets: Urgent 4h · High 8h · Medium 24h · Low 72h</p>
    </div>
  );
}

function slaText(t: Ticket): string {
  const ms = new Date(t.slaDueAt).getTime() - Date.now();
  const hrs = Math.round(Math.abs(ms) / 3600e3);
  if (t.status === "RESOLVED" || t.status === "CLOSED") return "SLA met ✓";
  return ms < 0 ? `SLA breached ${hrs}h ago` : `SLA due in ${hrs}h`;
}

export default function App() {
  const [tickets, setTickets] = useState<Ticket[]>(demoTickets);
  const [selectedId, setSelectedId] = useState(1);
  const [q, setQ] = useState("");
  const [statusFilter, setStatusFilter] = useState<Status | "ALL">("ALL");
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [comment, setComment] = useState("");
  const [notice, setNotice] = useState(DEMO ? "Demo mode: sample data, AI classification runs locally." : `Connected to ${API}`);
  const [toastKey, setToastKey] = useState(0);

  const visible = useMemo(() => filterTickets(tickets, q, statusFilter), [tickets, q, statusFilter]);
  const selected = tickets.find((t) => t.id === selectedId) ?? visible[0];
  const preview = title || description ? classify(title, description) : null;
  const stats = {
    total: tickets.length,
    open: tickets.filter((t) => t.status === "OPEN").length,
    resolved: tickets.filter((t) => t.status === "RESOLVED" || t.status === "CLOSED").length,
    breached: tickets.filter((t) => isSlaBreached(t)).length,
  };

  function notify(msg: string) { setNotice(msg); setToastKey((k) => k + 1); }

  function createTicket() {
    if (!title.trim() || !description.trim()) { notify("⚠ Title and description are required."); return; }
    const c = classify(title, description);
    const t: Ticket = {
      id: Math.max(0, ...tickets.map((x) => x.id)) + 1, title, description,
      status: "OPEN", priority: c.priority, category: c.category, customer: "Demo Customer",
      slaDueAt: new Date(Date.now() + slaHours(c.priority) * 3600e3).toISOString(),
      aiSummary: `${title} — ${description.slice(0, 140)}`,
      aiSuggestedReply: "Thanks for contacting support. We are looking into this and will update you shortly.",
      createdAt: new Date().toISOString(), comments: [],
    };
    setTickets([t, ...tickets]); setSelectedId(t.id); setTitle(""); setDescription("");
    setStatusFilter("ALL"); setQ("");
    notify(`🎉 Ticket #${t.id} created. AI classified it as ${c.category} / ${c.priority} (${Math.round(c.confidence * 100)}% confidence).`);
  }
  function patch(id: number, change: Partial<Ticket>, msg?: string) {
    setTickets(tickets.map((t) => (t.id === id ? { ...t, ...change } : t)));
    if (msg) notify(msg);
  }
  function addComment() {
    if (!selected || !comment.trim()) return;
    patch(selected.id, { comments: [...selected.comments, { author: "Asha Agent", body: comment }] },
      `💬 Reply added to ticket #${selected.id}.`);
    setComment("");
  }

  return (
    <main className="layout">
      <header className="hero">
        <div className="hero-blob blob-a" aria-hidden="true" />
        <div className="hero-blob blob-b" aria-hidden="true" />
        <div className="hero-text">
          <p className="eyebrow">🎧 Customer Support · AI-assisted</p>
          <h1>Support Ticket System</h1>
          <p>Customers raise tickets · agents resolve · AI assists with categorisation,
            summaries and suggested replies.</p>
          <p className="demo-hint">Demo accounts: agent@demo.local · customer@demo.local · admin@demo.local</p>
        </div>
        <span className="badge-live">{DEMO ? "✨ Demo mode" : "🟢 Live API"}</span>
      </header>

      <section className="stats" aria-label="Ticket stats">
        <StatCard icon="🎫" label="Total tickets" value={stats.total} hint="all time"
          gradient="linear-gradient(135deg,#6366f1,#8b5cf6)" />
        <StatCard icon="📥" label="Open" value={stats.open} hint="needs attention"
          gradient="linear-gradient(135deg,#0ea5e9,#2563eb)" />
        <StatCard icon="✅" label="Resolved" value={stats.resolved} hint="done & dusted"
          gradient="linear-gradient(135deg,#10b981,#059669)" />
        <StatCard icon="⏰" label="SLA breached" value={stats.breached} hint="act fast"
          gradient="linear-gradient(135deg,#f43f5e,#dc2626)" />
      </section>

      <section className="charts">
        <Donut tickets={tickets} />
        <PriorityBars tickets={tickets} />
      </section>

      <p key={toastKey} className="notice toast" role="status">{notice}</p>

      <section className="grid">
        <div className="panel">
          <h2>✏️ New ticket</h2>
          <p className="muted small">Type an issue — AI suggests category &amp; priority live as you type.</p>
          <label>Title
            <input value={title} onChange={(e) => setTitle(e.target.value)}
              placeholder="e.g. Refund for duplicate charge" />
          </label>
          <label>Description
            <textarea value={description} onChange={(e) => setDescription(e.target.value)}
              rows={4} placeholder="Describe the issue…" />
          </label>
          {preview && (
            <div className="ai-preview" aria-live="polite">
              <div className="ai-preview-head">
                <span>🤖 AI preview</span>
                <span className="chip" style={{ background: CATEGORY_META[preview.category].soft, color: CATEGORY_META[preview.category].color }}>
                  {CATEGORY_META[preview.category].icon} {preview.category}
                </span>
                <span className="chip" style={{ background: PRIORITY_META[preview.priority].soft, color: PRIORITY_META[preview.priority].color }}>
                  {preview.priority}
                </span>
              </div>
              <div className="confidence">
                <div className="confidence-track">
                  <div className="confidence-fill" style={{ width: `${Math.round(preview.confidence * 100)}%` }} />
                </div>
                <span>{Math.round(preview.confidence * 100)}% confidence</span>
              </div>
            </div>
          )}
          <button className="btn-primary" onClick={createTicket}>Create ticket</button>

          <h2 className="tickets-heading">🎫 Tickets <span className="count-badge">{visible.length}</span></h2>
          <div className="search-row">
            <input aria-label="Search tickets" value={q} onChange={(e) => setQ(e.target.value)}
              placeholder="🔍 Search title, description, customer…" />
          </div>
          <div className="filter-chips" role="group" aria-label="Filter by status">
            <button className={statusFilter === "ALL" ? "fchip active" : "fchip"}
              onClick={() => setStatusFilter("ALL")}>All</button>
            {STATUSES.map((s) => (
              <button key={s}
                className={statusFilter === s ? "fchip active" : "fchip"}
                style={statusFilter === s ? { background: STATUS_META[s].color, borderColor: STATUS_META[s].color, color: "#fff" } : undefined}
                onClick={() => setStatusFilter(s)}>
                <i style={{ background: STATUS_META[s].color }} />{STATUS_META[s].label}
              </button>
            ))}
          </div>
          <select className="sr-only" aria-label="Filter by status" value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value as Status | "ALL")}>
            <option value="ALL">All statuses</option>
            {STATUSES.map((s) => <option key={s} value={s}>{STATUS_META[s].label}</option>)}
          </select>
          {visible.length === 0 && (
            <div className="empty">
              <div aria-hidden="true">🗂️</div>
              <p>No tickets match. Try clearing the search or picking another status.</p>
              <button className="btn-ghost" onClick={() => { setQ(""); setStatusFilter("ALL"); }}>Clear filters</button>
            </div>
          )}
          <ul className="list">
            {visible.map((t) => (
              <li key={t.id}>
                <button className={selected?.id === t.id ? "ticket active" : "ticket"}
                  style={{ borderLeftColor: PRIORITY_META[t.priority].color }}
                  onClick={() => setSelectedId(t.id)}>
                  <span className="avatar" aria-hidden="true">
                    {t.customer.split(" ").map((w) => w[0]).slice(0, 2).join("")}
                  </span>
                  <span className="ticket-main">
                    <b>#{t.id} {t.title}</b>
                    <small>{t.customer} · {t.assignee ?? "Unassigned"} · {slaText(t)}</small>
                    <span className="chip-row">
                      <span className="chip" style={{ background: STATUS_META[t.status].soft, color: STATUS_META[t.status].color }}>
                        {STATUS_META[t.status].label}
                      </span>
                      <span className="chip" style={{ background: CATEGORY_META[t.category].soft, color: CATEGORY_META[t.category].color }}>
                        {CATEGORY_META[t.category].icon} {t.category}
                      </span>
                      {isSlaBreached(t) && <span className="chip sla-chip">⏰ SLA breached</span>}
                    </span>
                  </span>
                  <span className="pill" style={{ background: PRIORITY_META[t.priority].soft, color: PRIORITY_META[t.priority].color }}>
                    {t.priority}
                  </span>
                </button>
              </li>
            ))}
          </ul>
        </div>

        <div className="panel detail">
          {selected ? (<>
            <div className="detail-head">
              <span className="avatar big" aria-hidden="true">
                {selected.customer.split(" ").map((w) => w[0]).slice(0, 2).join("")}
              </span>
              <div>
                <h2>#{selected.id} {selected.title}</h2>
                <p className="muted small">
                  {selected.customer} · Assignee: {selected.assignee ?? "Unassigned"} ·
                  {" "}Opened {new Date(selected.createdAt).toLocaleString()}
                </p>
              </div>
            </div>
            <div className="chip-row big-chips">
              <span className="chip" style={{ background: STATUS_META[selected.status].soft, color: STATUS_META[selected.status].color }}>
                {STATUS_META[selected.status].label}
              </span>
              <span className="chip" style={{ background: PRIORITY_META[selected.priority].soft, color: PRIORITY_META[selected.priority].color }}>
                {PRIORITY_META[selected.priority].icon} {selected.priority} priority
              </span>
              <span className="chip" style={{ background: CATEGORY_META[selected.category].soft, color: CATEGORY_META[selected.category].color }}>
                {CATEGORY_META[selected.category].icon} {selected.category}
              </span>
              <span className={isSlaBreached(selected) ? "chip sla-chip" : "chip sla-ok"}>
                ⏰ {slaText(selected)} · due {new Date(selected.slaDueAt).toLocaleString()}
              </span>
            </div>
            <p className="description">{selected.description}</p>

            <div className="ai-box">
              <h3>🤖 AI summary</h3>
              <p>{selected.aiSummary}</p>
              <h3>💡 Suggested reply</h3>
              <p>{selected.aiSuggestedReply}</p>
              <button className="btn-ai" onClick={() => { setComment(selected.aiSuggestedReply); notify("💡 Suggested reply copied into the reply box — edit and send."); }}>
                Use suggested reply
              </button>
            </div>

            <div className="row">
              <label>Status
                <select value={selected.status}
                  onChange={(e) => patch(selected.id, { status: e.target.value as Status },
                    `🔄 Ticket #${selected.id} moved to ${STATUS_META[e.target.value as Status].label}.`)}>
                  {STATUSES.map((s) => <option key={s} value={s}>{STATUS_META[s].label}</option>)}
                </select>
              </label>
              <label>Priority
                <select value={selected.priority}
                  onChange={(e) => patch(selected.id, { priority: e.target.value as Priority },
                    `⚡ Ticket #${selected.id} priority set to ${e.target.value}.`)}>
                  {PRIORITIES.map((p) => <option key={p}>{p}</option>)}
                </select>
              </label>
              <label>Category
                <select value={selected.category}
                  onChange={(e) => patch(selected.id, { category: e.target.value as Category })}>
                  {CATEGORIES.map((c) => <option key={c}>{c}</option>)}
                </select>
              </label>
            </div>
            <div className="quick-actions">
              <button className="btn-primary"
                onClick={() => patch(selected.id,
                  { assignee: "Asha Agent", status: selected.status === "OPEN" ? "IN_PROGRESS" : selected.status },
                  `🙋 Ticket #${selected.id} assigned to you.`)}>
                🙋 Assign to me
              </button>
              <button className="btn-resolve"
                onClick={() => patch(selected.id, { status: "RESOLVED" },
                  `✅ Ticket #${selected.id} resolved. Nice work!`)}>
                ✅ Resolve ticket
              </button>
            </div>

            <h3>💬 Conversation</h3>
            {selected.comments.length === 0 && <p className="muted">No comments yet — say hello 👋</p>}
            <ul className="comments">
              {selected.comments.map((c, i) => (
                <li key={i} className={c.internalNote ? "bubble internal" : "bubble"}>
                  <span className="avatar small" aria-hidden="true">
                    {c.author.split(" ").map((w) => w[0]).slice(0, 2).join("")}
                  </span>
                  <span><b>{c.author}</b>{c.internalNote ? " · internal note 🔒" : ""}<br />{c.body}</span>
                </li>
              ))}
            </ul>
            <label>Reply
              <textarea value={comment} onChange={(e) => setComment(e.target.value)} rows={3}
                placeholder="Write a friendly reply…" />
            </label>
            <button className="btn-primary" onClick={addComment}>Add comment</button>
          </>) : (
            <div className="empty"><div aria-hidden="true">👈</div><p>Select a ticket to see details.</p></div>
          )}
        </div>
      </section>

      <footer className="footer">
        Built with Java Spring Boot · React · TypeScript · AI assist — by Shahza Najeeb M K ·
        {" "}<a href="https://github.com/shahza-najeeb/Customer-Support-Ticket-System">GitHub</a>
      </footer>
    </main>
  );
}
