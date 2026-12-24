import { apiRequest } from "./client";

export function fetchJobs(status, q) {
  const params = new URLSearchParams();
  if (status) params.set("status", status);
  if (q && q.trim()) params.set("q", q.trim());
  const query = params.toString();
  return apiRequest(`/api/jobs${query ? `?${query}` : ""}`);
}

export function fetchJob(id) {
  return apiRequest(`/api/jobs/${id}`);
}

export function createJob(payload) {
  return apiRequest("/api/jobs", {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export function cancelJob(id) {
  return apiRequest(`/api/jobs/${id}/cancel`, { method: "POST" });
}

export function retryJob(id) {
  return apiRequest(`/api/jobs/${id}/retry`, { method: "POST" });
}
