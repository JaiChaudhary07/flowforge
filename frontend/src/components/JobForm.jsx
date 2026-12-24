import { useState } from "react";

const PRESETS = {
  email: {
    type: "email",
    priority: "HIGH",
    payload: JSON.stringify(
      { to: "dev@flowforge.local", subject: "Welcome!", body: "Hello from FlowForge." },
      null,
      2
    ),
  },
  report: {
    type: "report",
    priority: "DEFAULT",
    payload: JSON.stringify(
      { title: "Weekly Sales Summary", values: [120, 340, 290, 510, 405] },
      null,
      2
    ),
  },
  "queue-snapshot": {
    type: "report",
    priority: "LOW",
    payload: JSON.stringify({ title: "Live Queue Status Report" }, null, 2),
  },
  webhook: {
    type: "webhook",
    priority: "HIGH",
    payload: JSON.stringify(
      { url: "http://localhost:8080/v3/api-docs", method: "GET" },
      null,
      2
    ),
  },
  "dlq-test": {
    type: "email",
    priority: "HIGH",
    payload: JSON.stringify({ simulateFail: true }, null, 2),
  },
};

export function JobForm({ onSubmit, busy }) {
  const [type, setType] = useState("email");
  const [priority, setPriority] = useState("HIGH");
  const [maxRetries, setMaxRetries] = useState(3);
  const [payload, setPayload] = useState(PRESETS.email.payload);
  const [error, setError] = useState("");

  function applyPreset(key) {
    const preset = PRESETS[key];
    setType(preset.type);
    setPriority(preset.priority);
    setPayload(preset.payload);
    setError("");
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setError("");
    try {
      await onSubmit({
        type: type.trim(),
        priority,
        maxRetries: Number(maxRetries),
        payload,
      });
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <form className="card job-form" onSubmit={handleSubmit}>
      <div className="table-header" style={{ marginBottom: 4 }}>
        <h2>Submit Job</h2>
        <div className="filter-group">
          <button type="button" className="chip" onClick={() => applyPreset("email")}>Email</button>
          <button type="button" className="chip" onClick={() => applyPreset("report")}>Report (Stats)</button>
          <button type="button" className="chip" onClick={() => applyPreset("queue-snapshot")}>Queue Snapshot</button>
          <button type="button" className="chip" onClick={() => applyPreset("webhook")}>Webhook (GET)</button>
          <button type="button" className="chip" onClick={() => applyPreset("dlq-test")}>Simulate Fail</button>
        </div>
      </div>
      {error && <div className="error-box">{error}</div>}
      <div className="form-row">
        <label>
          Type
          <input value={type} onChange={(e) => setType(e.target.value)} required placeholder="email, report, webhook" />
        </label>
        <label>
          Priority
          <select value={priority} onChange={(e) => setPriority(e.target.value)}>
            <option value="HIGH">HIGH</option>
            <option value="DEFAULT">DEFAULT</option>
            <option value="LOW">LOW</option>
          </select>
        </label>
        <label>
          Max Retries
          <input
            type="number"
            min={0}
            max={10}
            value={maxRetries}
            onChange={(e) => setMaxRetries(e.target.value)}
          />
        </label>
      </div>
      <label>
        <span>
          Payload (JSON) — add <code>{"{\"simulateFail\":true}"}</code> to test DLQ retries
        </span>
        <textarea rows={4} className="mono" value={payload} onChange={(e) => setPayload(e.target.value)} />
      </label>
      <button className="btn btn-primary" type="submit" disabled={busy}>
        {busy ? "Submitting..." : "Enqueue Job"}
      </button>
    </form>
  );
}
