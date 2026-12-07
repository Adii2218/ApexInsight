import { state } from "./state.js";

export async function api(path, options = {}) {
  const headers = {
    "X-ApexInsight-Request": "1",
    ...(state.csrfToken ? { "X-ApexInsight-CSRF": state.csrfToken } : {}),
    ...(options.body ? { "Content-Type": "application/json" } : {}),
    ...(options.headers || {})
  };
  const response = await fetch(path, { credentials: "same-origin", ...options, headers });
  const result = response.status === 204 ? null : await response.json().catch(() => null);
  if (!response.ok) throw new Error(result?.error || `Request failed (${response.status}).`);
  return result;
}
