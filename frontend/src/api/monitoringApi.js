import { apiRequest } from "./client";

export function fetchMetrics() {
  return apiRequest("/api/monitoring/metrics");
}

export function fetchStreams() {
  return apiRequest("/api/monitoring/streams");
}

export function fetchDlqJobs() {
  return apiRequest("/api/monitoring/dlq");
}

export function requeueDlqJob(id) {
  return apiRequest(`/api/monitoring/dlq/${id}/requeue`, { method: "POST" });
}

export function retryAllDlq() {
  return apiRequest("/api/monitoring/dlq/retry-all", { method: "POST" });
}

export function clearDlq() {
  return apiRequest("/api/monitoring/dlq", { method: "DELETE" });
}
