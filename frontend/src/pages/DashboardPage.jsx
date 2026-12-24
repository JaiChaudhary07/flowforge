import { useCallback, useEffect, useState } from "react";
import { cancelJob, createJob, fetchJobs, retryJob } from "../api/jobsApi";
import { fetchMetrics } from "../api/monitoringApi";
import { JobForm } from "../components/JobForm";
import { JobTable } from "../components/JobTable";
import { MetricsCards } from "../components/MetricsCards";
import { Navbar } from "../components/Navbar";
import { useJobStream } from "../hooks/useJobStream";
import { ApiKeysPage } from "./ApiKeysPage";
import { JobDetailPage } from "./JobDetailPage";
import { QueuesPage } from "./QueuesPage";

export function DashboardPage({ user, onLogout }) {
  const [tab, setTab] = useState("jobs");
  const [jobs, setJobs] = useState([]);
  const [metrics, setMetrics] = useState(null);
  const [filter, setFilter] = useState("");
  const [search, setSearch] = useState("");
  const [selectedJobId, setSelectedJobId] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  const refresh = useCallback(async () => {
    try {
      const [jobsData, metricsData] = await Promise.all([
        fetchJobs(filter, search),
        fetchMetrics(),
      ]);
      setJobs(jobsData);
      setMetrics(metricsData);
    } catch (err) {
      setError(err.message);
    }
  }, [filter, search]);

  useEffect(() => {
    refresh();
  }, [refresh]);

  const handleWsEvent = useCallback(() => {
    refresh();
  }, [refresh]);

  const { connected } = useJobStream(handleWsEvent, true);

  async function handleSubmit(payload) {
    setBusy(true);
    setError("");
    try {
      await createJob(payload);
      await refresh();
    } finally {
      setBusy(false);
    }
  }

  async function handleCancel(id) {
    try {
      setError("");
      await cancelJob(id);
      await refresh();
    } catch (err) {
      setError(err.message);
    }
  }

  async function handleRetry(id) {
    try {
      setError("");
      await retryJob(id);
      await refresh();
    } catch (err) {
      setError(err.message);
    }
  }

  function openJob(id) {
    setSelectedJobId(id);
    setTab("jobs");
  }

  return (
    <div className="app-shell">
      <Navbar user={user} connected={connected} onLogout={onLogout} />
      <main className="container">
        {error && <div className="error-box">{error}</div>}
        <MetricsCards metrics={metrics} />

        <nav className="tab-bar">
          <button
            className={`tab-btn ${tab === "jobs" ? "active" : ""}`}
            onClick={() => { setTab("jobs"); setSelectedJobId(null); }}
          >
            Jobs
          </button>
          <button
            className={`tab-btn ${tab === "queues" ? "active" : ""}`}
            onClick={() => { setTab("queues"); setSelectedJobId(null); }}
          >
            Queues &amp; DLQ {metrics?.dlq > 0 ? `(${metrics.dlq})` : ""}
          </button>
          <button
            className={`tab-btn ${tab === "apikeys" ? "active" : ""}`}
            onClick={() => { setTab("apikeys"); setSelectedJobId(null); }}
          >
            API Keys &amp; SDK
          </button>
        </nav>

        {tab === "queues" && (
          <QueuesPage onSelectJob={openJob} onChanged={refresh} />
        )}

        {tab === "apikeys" && <ApiKeysPage />}

        {tab === "jobs" && (
          selectedJobId ? (
            <JobDetailPage
              jobId={selectedJobId}
              onBack={() => {
                setSelectedJobId(null);
                refresh();
              }}
            />
          ) : (
            <>
              <JobForm onSubmit={handleSubmit} busy={busy} />
              <JobTable
                jobs={jobs}
                filter={filter}
                search={search}
                onFilterChange={setFilter}
                onSearchChange={setSearch}
                onSelect={openJob}
                onCancel={handleCancel}
                onRetry={handleRetry}
              />
            </>
          )
        )}
      </main>
    </div>
  );
}
