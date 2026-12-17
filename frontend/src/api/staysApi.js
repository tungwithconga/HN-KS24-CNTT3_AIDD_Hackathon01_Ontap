async function request(url, options) {
  const response = await fetch(url, options);
  const data = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(data.error || `Request failed (${response.status})`);
  return data;
}
const json = (method, body) => ({ method, headers: { "Content-Type": "application/json" }, body: JSON.stringify(body) });
export const fetchHealth = () => request("/api/health");
export const fetchStays = ({ name = "", status = "" } = {}) => {
  const params = new URLSearchParams(); if (name.trim()) params.set("name", name.trim()); if (status) params.set("status", status);
  return request(`/api/stays?${params}`);
};
export const createStay = (body) => request("/api/stays", json("POST", body));
export const cancelStay = (id) => request(`/api/stays/${id}`, { method: "DELETE" });
export const rescheduleStay = (id, newDate) => request(`/api/stays/${id}/reschedule`, json("PUT", { newDate }));
export const fetchHistory = (id) => request(`/api/stays/${id}/history`);
export const completeStay = (id, loyaltyCode) => request(`/api/stays/${id}/complete`, json("POST", { loyaltyCode }));
export const fetchReport = (date) => request(`/api/stays/report?date=${encodeURIComponent(date)}`);
