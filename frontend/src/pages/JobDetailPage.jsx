import { useEffect, useState } from "react";
import { cancelJob, fetchJob, retryJob } from "../api/jobsApi";
import { StatusBadge } from "../components/StatusBadge";

export function JobDetailPage({ jobId, onBack }) {
  const [job, setJob] = useState(null);
  const [error, setError] = useState("");
  const [copied, setCopied] = useState(false);

  async function load() {
    try {
      setError("");
      setJob(await fetchJob(jobId));
    } catch (err) {
      setError(err.message);
    }
  }

  useEffect(() => {
    load();
  }, [jobId]);

  async function handleAction(fn) {
    try {
      setError("");
      setJob(await fn(jobId));
    } catch (err) {
      setError(err.message);
    }
  }

  function copyAsCurl() {
    if (!job) return;
    const baseUrl = import.meta.env.VITE_API_BASE_URL || window.location.origin;
    const body = JSON.stringify({
      type: job.type,
      priority: job.priority,
      maxRetries: job.maxRetries,
      payload: job.payload,
    });
    const cmd = `curl -X POST "${baseUrl}/api/jobs" -H "Content-Type: application/json" -H "X-API-Key: ff_live_YOUR_API_KEY" -d '${body.replace(/'/g, "'\\''")}'`;
    navigator.clipboard.writeText(cmd).then(() => {
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    });
  }

  return (
    <section className="card">
      <div className="table-header">
        <div className="actions-cell">
          <button className="btn btn-secondary" onClick={onBack}>← Back</button>
          <button className="btn btn-secondary" onClick={copyAsCurl} disabled={!job}>
            {copied ? "Copied cURL!" : "Copy as cURL"}
          </button>
        </div>
        <h2>Job Details</h2>
      </div>
      {error && <div className="error-box">{error}</div>}
      {!job ? (
        <p className="empty-state">Loading...</p>
      ) : (
        <div className="detail-grid">
          <div><span className="metric-label">ID</span><p className="mono">{job.id}</p></div>
          <div><span className="metric-label">Status</span><p><StatusBadge status={job.status} /></p></div>
          <div><span className="metric-label">Type</span><p>{job.type}</p></div>
          <div><span className="metric-label">Priority</span><p>{job.priority}</p></div>
          <div><span className="metric-label">Retries</span><p>{job.retryCount} / {job.maxRetries}</p></div>
          <div><span className="metric-label">Duration</span><p className="mono">{job.durationMs != null ? `${job.durationMs} ms` : "—"}</p></div>
          <div><span className="metric-label">Created</span><p>{new Date(job.createdAt).toLocaleString()}</p></div>
          <div><span className="metric-label">Updated</span><p>{new Date(job.updatedAt).toLocaleString()}</p></div>
          <div className="span-full">
            <span className="metric-label">Payload</span>
            <pre className="payload-box">{job.payload || "(empty)"}</pre>
          </div>
          {job.result && (
            <div className="span-full">
              <span className="metric-label">Result</span>
              <pre className="payload-box result-box">{job.result}</pre>
            </div>
          )}
          {job.lastError && (
            <div className="span-full">
              <span className="metric-label">Last Error</span>
              <pre className="payload-box error-pre">{job.lastError}</pre>
            </div>
          )}
          <div className="span-full actions-cell">
            {(job.status === "PENDING" || job.status === "RUNNING") && (
              <button className="btn btn-danger" onClick={() => handleAction(cancelJob)}>
                Cancel Job
              </button>
            )}
            {(job.status === "DLQ" || job.status === "FAILED" || job.status === "CANCELLED") && (
              <button className="btn btn-primary" onClick={() => handleAction(retryJob)}>
                Retry Job
              </button>
            )}
            <button className="btn btn-secondary" onClick={load}>Refresh</button>
          </div>
        </div>
      )}
    </section>
  );
}
