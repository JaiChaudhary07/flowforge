import { apiRequest } from "./client";

export function fetchApiKeys() {
  return apiRequest("/api/api-keys");
}

export function createApiKey(name) {
  return apiRequest("/api/api-keys", {
    method: "POST",
    body: JSON.stringify({ name }),
  });
}

export function revokeApiKey(id) {
  return apiRequest(`/api/api-keys/${id}`, {
    method: "DELETE",
  });
}
