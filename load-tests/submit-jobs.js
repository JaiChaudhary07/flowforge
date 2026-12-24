import http from "k6/http";
import { check, sleep } from "k6";

const BASE_URL = __ENV.BASE_URL || "http://localhost:8080";
const EMAIL = __ENV.EMAIL || "loadtest@flowforge.local";
const PASSWORD = __ENV.PASSWORD || "password123";

export const options = {
  stages: [
    { duration: "10s", target: 10 },
    { duration: "30s", target: 25 },
    { duration: "10s", target: 0 },
  ],
  thresholds: {
    http_req_failed: ["rate<0.02"],
    http_req_duration: ["p(95)<500"],
  },
};

export function setup() {
  const registerPayload = JSON.stringify({
    name: "Load Tester",
    email: EMAIL,
    password: PASSWORD,
  });
  http.post(`${BASE_URL}/api/auth/register`, registerPayload, {
    headers: { "Content-Type": "application/json" },
  });

  const loginRes = http.post(
    `${BASE_URL}/api/auth/login`,
    JSON.stringify({ email: EMAIL, password: PASSWORD }),
    { headers: { "Content-Type": "application/json" } }
  );
  check(loginRes, { "logged in": (r) => r.status === 200 });
  return { token: loginRes.json("token") };
}

export default function (data) {
  const priorities = ["HIGH", "DEFAULT", "LOW"];
  const priority = priorities[Math.floor(Math.random() * priorities.length)];

  const payload = JSON.stringify({
    type: "email",
    payload: JSON.stringify({ to: `user-${__VU}-${__ITER}@flowforge.local` }),
    priority,
    maxRetries: 3,
  });

  const res = http.post(`${BASE_URL}/api/jobs`, payload, {
    headers: {
      "Content-Type": "application/json",
      Authorization: `Bearer ${data.token}`,
    },
  });

  check(res, {
    "job accepted (201)": (r) => r.status === 201,
  });

  sleep(0.2);
}
