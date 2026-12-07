export const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || "").replace(/\/$/, "");

export function apiUrl(path) {
  if (!path) return API_BASE_URL;
  if (path.startsWith("http://") || path.startsWith("https://")) return path;
  return `${API_BASE_URL}${path.startsWith("/") ? path : "/" + path}`;
}

export function resolveAssetUrl(path) {
  if (!path || path === "uploaded") return null;
  if (path.startsWith("http://") || path.startsWith("https://")) return path;
  return apiUrl(path);
}

export function getStoredUser() {
  try {
    const raw = localStorage.getItem("pat_user");
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function saveStoredUser(user) {
  if (user) localStorage.setItem("pat_user", JSON.stringify(user));
  else localStorage.removeItem("pat_user");
}

let refreshPromise = null;

async function tryRefreshToken() {
  const user = getStoredUser();
  if (!user?.refreshToken) return null;

  if (!refreshPromise) {
    refreshPromise = fetch(apiUrl("/api/auth/refresh"), {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ refreshToken: user.refreshToken }),
    })
      .then(async (res) => {
        if (!res.ok) return null;
        const data = await res.json();
        const updated = {
          ...user,
          ...data,
          userId: data.userId ?? data.id ?? user.userId,
        };
        saveStoredUser(updated);
        return updated.token;
      })
      .catch(() => null)
      .finally(() => {
        refreshPromise = null;
      });
  }
  return refreshPromise;
}

export async function apiFetch(path, options = {}, _retry = false) {
  const user = getStoredUser();
  const headers = new Headers(options.headers || {});

  if (!(options.body instanceof FormData) && !headers.has("Content-Type") && options.method && options.method !== "GET") {
    headers.set("Content-Type", "application/json");
  }
  if (user?.token && !headers.has("Authorization")) {
    headers.set("Authorization", `Bearer ${user.token}`);
  }

  const res = await fetch(apiUrl(path), { ...options, headers });

  if (res.status === 401 && !_retry && !path.includes("/api/auth/")) {
    const newToken = await tryRefreshToken();
    if (newToken) {
      headers.set("Authorization", `Bearer ${newToken}`);
      return apiFetch(path, { ...options, headers }, true);
    }
  }

  return res;
}

export async function apiJson(path, options = {}) {
  const res = await apiFetch(path, options);
  const contentType = res.headers.get("content-type") || "";
  const payload = contentType.includes("application/json")
    ? await res.json().catch(() => ({}))
    : { message: await res.text().catch(() => "") };

  if (!res.ok) {
    throw new Error(payload.message || payload.error || `Request failed (${res.status})`);
  }
  return payload;
}

export async function downloadFile(path, filename) {
  const res = await apiFetch(path, { method: "GET" });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || "Download failed");
  }
  const blob = await res.blob();
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(url);
}
