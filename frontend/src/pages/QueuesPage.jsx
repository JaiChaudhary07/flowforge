import { useCallback, useEffect, useState } from "react";
import { clearDlq, fetchDlqJobs, fetchStreams, requeueDlqJob, retryAllDlq } from "../api/monitoringApi";
import { StatusBadge } from "../components/StatusBadge";

export function QueuesPage({ onSelectJob, onChanged }) {
  const [streams, setStreams] = useState([]);
  const [dlqJobs, setDlqJobs] = useState([]);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState("");
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    try {
      setError("");
      const [s, d] = await Promise.all([fetchStreams(), fetchDlqJobs()]);
      setStreams(s);
      setDlqJobs(d);
    } catch (err) {
      setError(err.message);
    }
  }, []);

  useEffect(() => {
    load();
    const timer = setInterval(load, 4000);
    return () => clearInterval(timer);
  }, [load]);

  async function handleRetryAll() {
    setBusy(true);
    setNotice("");
    setError("");
    try {
      const res = await retryAllDlq();
      setNotice(`Requeued ${res.requeuedCount} job(s) back to priority queues.`);
      await load();
      onChanged?.();
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  async function handleClearAll() {
    if (!window.confirm("Delete all DLQ jobs from MySQL and clear the Redis DLQ stream?")) {
      return;
    }
    setBusy(true);
    setNotice("");
    setError("");
    try {
      const res = await clearDlq();
      setNotice(`Cleared ${res.deletedCount} DLQ job(s).`);
      await load();
      onChanged?.();
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  async function handleRequeueOne(id) {
    setNotice("");
    setError("");
    try {
      await requeueDlqJob(id);
      setNotice(`Requeued job ${id.slice(0, 8)}...`);
      await load();
      onChanged?.();
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <div className="stack">
      {error && <div className="error-box">{error}</div>}
      {notice && <div className="success-box">{notice}</div>}

      <section className="card">
        <div className="table-header">
          <h2>Redis Streams Inspector</h2>
          <button className="btn btn-sm btn-secondary" onClick={load}>Refresh</button>
        </div>
        <div className="streams-grid">
          {streams.map((stream) => (
            <div key={stream.streamKey} className="stream-card">
              <div className="stream-head">
                <strong>{stream.name}</strong>
                <span className="mono muted-sm">{stream.streamKey}</span>
              </div>
              <div className="stream-stats">
                <span>Length: <strong>{stream.length}</strong></span>
                <span>Pending: <strong>{stream.pending}</strong></span>
              </div>
              {stream.recentEntries.length === 0 ? (
                <p className="empty-state">No entries yet.</p>
              ) : (
                <ul className="entry-list">
                  {stream.recentEntries.map((entry) => (
                    <li key={entry.id} className="entry-item">
                      <span className="mono muted-sm">{entry.id}</span>
                      <span className="mono entry-fields">{JSON.stringify(entry.fields)}</span>
                    </li>
                  ))}
                </ul>
              )}
            </div>
          ))}
        </div>
      </section>

      <section className="card">
        <div className="table-header">
          <h2>Dead Letter Queue ({dlqJobs.length})</h2>
          <div className="actions-cell">
            <button
              className="btn btn-sm btn-primary"
              onClick={handleRetryAll}
              disabled={busy || dlqJobs.length === 0}
            >
              Retry All DLQ
            </button>
            <button
              className="btn btn-sm btn-danger"
              onClick={handleClearAll}
              disabled={busy || dlqJobs.length === 0}
            >
              Clear DLQ
            </button>
          </div>
        </div>
        {dlqJobs.length === 0 ? (
          <p className="empty-state">DLQ is empty. Great job!</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Type</th>
                  <th>Priority</th>
                  <th>Status</th>
                  <th>Last Error</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {dlqJobs.map((job) => (
                  <tr key={job.id}>
                    <td>
                      <button className="link-btn" onClick={() => onSelectJob(job.id)}>
                        {job.id.slice(0, 8)}...
                      </button>
                    </td>
                    <td>{job.type}</td>
                    <td>{job.priority}</td>
                    <td><StatusBadge status={job.status} /></td>
                    <td className="error-text">{job.lastError || "—"}</td>
                    <td>
                      <button className="btn btn-sm btn-secondary" onClick={() => handleRequeueOne(job.id)}>
                        Retry
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}
