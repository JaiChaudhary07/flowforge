import { StatusBadge } from "./StatusBadge";

export function JobTable({ jobs, filter, search, onFilterChange, onSearchChange, onSelect, onCancel, onRetry }) {
  const filters = ["", "PENDING", "RUNNING", "COMPLETED", "CANCELLED", "DLQ"];

  return (
    <section className="card">
      <div className="table-header">
        <h2>Jobs ({jobs.length})</h2>
        <div className="filter-group">
          <input
            className="search-input"
            type="search"
            value={search}
            onChange={(e) => onSearchChange(e.target.value)}
            placeholder="Search type, payload, ID..."
          />
          {filters.map((f) => (
            <button
              key={f || "ALL"}
              className={`chip ${filter === f ? "active" : ""}`}
              onClick={() => onFilterChange(f)}
            >
              {f || "ALL"}
            </button>
          ))}
        </div>
      </div>

      {jobs.length === 0 ? (
        <p className="empty-state">No jobs found.</p>
      ) : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>ID</th>
                <th>Type</th>
                <th>Priority</th>
                <th>Status</th>
                <th>Retries</th>
                <th>Duration</th>
                <th>Updated</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {jobs.map((job) => (
                <tr key={job.id}>
                  <td>
                    <button className="link-btn" onClick={() => onSelect(job.id)}>
                      {job.id.slice(0, 8)}...
                    </button>
                  </td>
                  <td>{job.type}</td>
                  <td>{job.priority}</td>
                  <td><StatusBadge status={job.status} /></td>
                  <td>{job.retryCount} / {job.maxRetries}</td>
                  <td className="mono">{job.durationMs != null ? `${job.durationMs} ms` : "—"}</td>
                  <td>{new Date(job.updatedAt).toLocaleTimeString()}</td>
                  <td className="actions-cell">
                    {(job.status === "PENDING" || job.status === "RUNNING") && (
                      <button className="btn btn-sm btn-danger" onClick={() => onCancel(job.id)}>
                        Cancel
                      </button>
                    )}
                    {(job.status === "DLQ" || job.status === "FAILED" || job.status === "CANCELLED") && (
                      <button className="btn btn-sm btn-secondary" onClick={() => onRetry(job.id)}>
                        Retry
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
  );
}
