import { useMemo, useState } from "react";
import { classify, demoTickets, filterTickets, isSlaBreached, slaHours,
  type Category, type Priority, type Status, type Ticket } from "./lib/tickets";

const DEMO = import.meta.env.VITE_DEMO_MODE !== "false";
const API = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080";
const STATUSES: Status[] = ["OPEN", "IN_PROGRESS", "WAITING_ON_CUSTOMER", "RESOLVED", "CLOSED"];

export default function App() {
  const [tickets, setTickets] = useState<Ticket[]>(demoTickets);
  const [selectedId, setSelectedId] = useState(1);
  const [q, setQ] = useState("");
  const [statusFilter, setStatusFilter] = useState<Status | "ALL">("ALL");
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [comment, setComment] = useState("");
  const [notice, setNotice] = useState(DEMO ? "Demo mode: sample data, AI classification runs locally." : `Connected to ${API}`);

  const visible = useMemo(() => filterTickets(tickets, q, statusFilter), [tickets, q, statusFilter]);
  const selected = tickets.find((t) => t.id === selectedId) ?? visible[0];
  const preview = title || description ? classify(title, description) : null;
  const stats = {
    total: tickets.length,
    open: tickets.filter((t) => t.status === "OPEN").length,
    resolved: tickets.filter((t) => t.status === "RESOLVED" || t.status === "CLOSED").length,
    breached: tickets.filter((t) => isSlaBreached(t)).length,
  };

  function createTicket() {
    if (!title.trim() || !description.trim()) { setNotice("Title and description are required."); return; }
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
    setNotice(`Ticket created. AI classified it as ${c.category} / ${c.priority} (${Math.round(c.confidence * 100)}% confidence).`);
  }
  function patch(id: number, change: Partial<Ticket>) {
    setTickets(tickets.map((t) => (t.id === id ? { ...t, ...change } : t)));
  }
  function addComment() {
    if (!selected || !comment.trim()) return;
    patch(selected.id, { comments: [...selected.comments, { author: "Asha Agent", body: comment }] });
    setComment("");
  }

  return (
    <main className="layout">
      <header>
        <div><h1>Support Ticket System</h1><p>Customers raise tickets · agents resolve · AI assists</p></div>
        <span className="badge">{DEMO ? "Demo mode" : "Live API"}</span>
      </header>
      <section className="stats" aria-label="Ticket stats">
        <div className="card"><strong>{stats.total}</strong><span>Total</span></div>
        <div className="card"><strong>{stats.open}</strong><span>Open</span></div>
        <div className="card"><strong>{stats.resolved}</strong><span>Resolved</span></div>
        <div className="card danger"><strong>{stats.breached}</strong><span>SLA breached</span></div>
      </section>
      <p className="notice" role="status">{notice}</p>
      <section className="grid">
        <div className="card">
          <h2>New ticket</h2>
          <label>Title<input value={title} onChange={(e) => setTitle(e.target.value)} placeholder="e.g. Refund for duplicate charge" /></label>
          <label>Description<textarea value={description} onChange={(e) => setDescription(e.target.value)} rows={4} placeholder="Describe the issue…" /></label>
          {preview && <p className="ai">AI preview: <b>{preview.category}</b> · {preview.priority} · {Math.round(preview.confidence * 100)}% confidence</p>}
          <button onClick={createTicket}>Create ticket</button>
          <h2>Tickets</h2>
          <div className="row">
            <input aria-label="Search tickets" value={q} onChange={(e) => setQ(e.target.value)} placeholder="Search…" />
            <select aria-label="Filter by status" value={statusFilter} onChange={(e) => setStatusFilter(e.target.value as Status | "ALL")}>
              <option value="ALL">All statuses</option>
              {STATUSES.map((s) => <option key={s} value={s}>{s.replaceAll("_", " ")}</option>)}
            </select>
          </div>
          {visible.length === 0 && <p className="muted">No tickets match. Try clearing the search.</p>}
          <ul className="list">
            {visible.map((t) => (
              <li key={t.id}>
                <button className={selected?.id === t.id ? "ticket active" : "ticket"} onClick={() => setSelectedId(t.id)}>
                  <span><b>#{t.id} {t.title}</b><small>{t.category} · {t.status.replaceAll("_", " ")} · {t.assignee ?? "Unassigned"}</small></span>
                  <span className={`pill ${t.priority.toLowerCase()}`}>{t.priority}</span>
                  {isSlaBreached(t) && <span className="pill urgent">SLA</span>}
                </button>
              </li>
            ))}
          </ul>
        </div>
        <div className="card">
          {selected ? (<>
            <h2>#{selected.id} {selected.title}</h2>
            <p>{selected.description}</p>
            <p className="muted">Customer: {selected.customer} · Assignee: {selected.assignee ?? "Unassigned"} · SLA due {new Date(selected.slaDueAt).toLocaleString()}</p>
            <div className="ai-box"><h3>AI summary</h3><p>{selected.aiSummary}</p>
              <h3>Suggested reply</h3><p>{selected.aiSuggestedReply}</p>
              <button onClick={() => setComment(selected.aiSuggestedReply)}>Use suggested reply</button></div>
            <div className="row">
              <label>Status<select value={selected.status} onChange={(e) => patch(selected.id, { status: e.target.value as Status })}>
                {STATUSES.map((s) => <option key={s} value={s}>{s.replaceAll("_", " ")}</option>)}</select></label>
              <label>Priority<select value={selected.priority} onChange={(e) => patch(selected.id, { priority: e.target.value as Priority })}>
                {(["LOW", "MEDIUM", "HIGH", "URGENT"] as Priority[]).map((p) => <option key={p}>{p}</option>)}</select></label>
              <label>Category<select value={selected.category} onChange={(e) => patch(selected.id, { category: e.target.value as Category })}>
                {(["BILLING", "TECHNICAL", "ACCOUNT", "ORDER", "GENERAL"] as Category[]).map((c) => <option key={c}>{c}</option>)}</select></label>
              <button onClick={() => patch(selected.id, { assignee: "Asha Agent", status: selected.status === "OPEN" ? "IN_PROGRESS" : selected.status })}>Assign to me</button>
            </div>
            <h3>Comments</h3>
            {selected.comments.length === 0 && <p className="muted">No comments yet.</p>}
            <ul className="comments">{selected.comments.map((c, i) => (
              <li key={i}><b>{c.author}</b>{c.internalNote ? " (internal)" : ""}: {c.body}</li>))}</ul>
            <label>Reply<textarea value={comment} onChange={(e) => setComment(e.target.value)} rows={3} /></label>
            <button onClick={addComment}>Add comment</button>
          </>) : <p className="muted">Select a ticket.</p>}
        </div>
      </section>
    </main>
  );
}
