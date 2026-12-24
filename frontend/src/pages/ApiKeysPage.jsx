import { useEffect, useState } from "react";
import { createApiKey, fetchApiKeys, revokeApiKey } from "../api/apiKeysApi";

export function ApiKeysPage() {
  const [keys, setKeys] = useState([]);
  const [name, setName] = useState("");
  const [freshKey, setFreshKey] = useState(null);
  const [lang, setLang] = useState("curl");
  const [copied, setCopied] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function load() {
    try {
      setError("");
      setKeys(await fetchApiKeys());
    } catch (err) {
      setError(err.message);
    }
  }

  useEffect(() => {
    load();
  }, []);

  async function handleCreate(e) {
    e.preventDefault();
    setBusy(true);
    setError("");
    try {
      const created = await createApiKey(name.trim());
      setFreshKey(created.rawKey);
      setName("");
      await load();
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  async function handleRevoke(id) {
    setError("");
    try {
      await revokeApiKey(id);
      await load();
    } catch (err) {
      setError(err.message);
    }
  }

  function copyText(text, label) {
    navigator.clipboard.writeText(text).then(() => {
      setCopied(label);
      setTimeout(() => setCopied(""), 2000);
    });
  }

  const displayKey = freshKey || "ff_live_YOUR_API_KEY";
  const baseUrl = import.meta.env.VITE_API_BASE_URL || window.location.origin;

  const snippets = {
    curl: `curl -X POST "${baseUrl}/api/jobs" \\
  -H "Content-Type: application/json" \\
  -H "X-API-Key: ${displayKey}" \\
  -d '{"type":"email","priority":"HIGH","maxRetries":3,"payload":"{\\"to\\":\\"dev@example.com\\"}"}'`,
    javascript: `const res = await fetch("${baseUrl}/api/jobs", {
  method: "POST",
  headers: {
    "Content-Type": "application/json",
    "X-API-Key": "${displayKey}",
  },
  body: JSON.stringify({
    type: "email",
    priority: "HIGH",
    maxRetries: 3,
    payload: JSON.stringify({ to: "dev@example.com", subject: "Hello" }),
  }),
});
const job = await res.json();
console.log("Enqueued:", job.id, job.status);`,
    python: `import json, requests

res = requests.post(
    "${baseUrl}/api/jobs",
    headers={"X-API-Key": "${displayKey}"},
    json={
        "type": "email",
        "priority": "HIGH",
        "maxRetries": 3,
        "payload": json.dumps({"to": "dev@example.com", "subject": "Hello"}),
    },
)
print(res.status_code, res.json())`,
  };

  return (
    <div className="stack">
      {error && <div className="error-box">{error}</div>}

      {freshKey && (
        <div className="success-box key-banner">
          <div>
            <strong>Copy your new API key now — it won&apos;t be shown again:</strong>
            <div className="mono key-value">{freshKey}</div>
          </div>
          <button className="btn btn-sm btn-primary" onClick={() => copyText(freshKey, "key")}>
            {copied === "key" ? "Copied!" : "Copy Key"}
          </button>
        </div>
      )}

      <form className="card job-form" onSubmit={handleCreate}>
        <h2>Create API Key</h2>
        <div className="inline-form">
          <input
            value={name}
            onChange={(e) => setName(e.target.value)}
            required
            placeholder="e.g. Order Service, Local CLI, GitHub Actions"
          />
          <button className="btn btn-primary" type="submit" disabled={busy}>
            {busy ? "Creating..." : "Generate Key"}
          </button>
        </div>
      </form>

      <section className="card">
        <h2>API Keys</h2>
        {keys.length === 0 ? (
          <p className="empty-state">No API keys yet. Generate one above to integrate from scripts or services.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Name</th>
                  <th>Prefix</th>
                  <th>Status</th>
                  <th>Created</th>
                  <th>Last Used</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {keys.map((k) => (
                  <tr key={k.id}>
                    <td>{k.name}</td>
                    <td className="mono">{k.keyPrefix}</td>
                    <td>
                      <span className={`badge ${k.active ? "badge-completed" : "badge-cancelled"}`}>
                        {k.active ? "ACTIVE" : "REVOKED"}
                      </span>
                    </td>
                    <td>{new Date(k.createdAt).toLocaleString()}</td>
                    <td>{k.lastUsedAt ? new Date(k.lastUsedAt).toLocaleString() : "Never"}</td>
                    <td>
                      {k.active && (
                        <button className="btn btn-sm btn-danger" onClick={() => handleRevoke(k.id)}>
                          Revoke
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <section className="card">
        <div className="table-header">
          <h2>Quick Integration Snippets</h2>
          <div className="filter-group">
            {["curl", "javascript", "python"].map((item) => (
              <button
                key={item}
                className={`chip ${lang === item ? "active" : ""}`}
                onClick={() => setLang(item)}
              >
                {item === "curl" ? "cURL" : item === "javascript" ? "JavaScript" : "Python"}
              </button>
            ))}
            <button
              className="btn btn-sm btn-secondary"
              onClick={() => copyText(snippets[lang], "snippet")}
            >
              {copied === "snippet" ? "Copied!" : "Copy Code"}
            </button>
          </div>
        </div>
        <pre className="payload-box mono">{snippets[lang]}</pre>
      </section>
    </div>
  );
}
