import { useState, useEffect, useRef } from "react";
import { Bell, CheckCheck } from "lucide-react";
import { apiJson } from "../services/api";

export default function NotificationBell() {
  const [open, setOpen] = useState(false);
  const [unread, setUnread] = useState(0);
  const [items, setItems] = useState([]);
  const wrapRef = useRef(null);

  async function loadNotifications() {
    try {
      const data = await apiJson("/api/notifications");
      setUnread(data.unreadCount || 0);
      setItems(Array.isArray(data.items) ? data.items : []);
    } catch {
      /* ignore unauthenticated */
    }
  }

  useEffect(() => {
    let active = true;
    apiJson("/api/notifications")
      .then((data) => {
        if (!active) return;
        setUnread(data.unreadCount || 0);
        setItems(Array.isArray(data.items) ? data.items : []);
      })
      .catch(() => {
        /* ignore */
      });
    const timer = setInterval(() => {
      apiJson("/api/notifications")
        .then((data) => {
          if (!active) return;
          setUnread(data.unreadCount || 0);
          setItems(Array.isArray(data.items) ? data.items : []);
        })
        .catch(() => {
          /* ignore */
        });
    }, 25000);
    return () => {
      active = false;
      clearInterval(timer);
    };
  }, []);

  useEffect(() => {
    function handleOutside(e) {
      if (wrapRef.current && !wrapRef.current.contains(e.target)) {
        setOpen(false);
      }
    }
    document.addEventListener("mousedown", handleOutside);
    return () => document.removeEventListener("mousedown", handleOutside);
  }, []);

  async function markRead(id) {
    try {
      await apiJson(`/api/notifications/${id}/read`, { method: "PUT" });
      setItems((prev) => prev.map((n) => (n.id === id ? { ...n, isRead: true } : n)));
      setUnread((prev) => Math.max(0, prev - 1));
    } catch {
      /* ignore */
    }
  }

  async function markAllRead() {
    try {
      await apiJson("/api/notifications/read-all", { method: "PUT" });
      setItems((prev) => prev.map((n) => ({ ...n, isRead: true })));
      setUnread(0);
    } catch {
      /* ignore */
    }
  }

  return (
    <div className="notif-wrap" ref={wrapRef}>
      <button
        className="icon-btn"
        onClick={() => {
          setOpen((o) => !o);
          if (!open) loadNotifications();
        }}
        title="Notifications"
      >
        <Bell size={18} />
        {unread > 0 && <span className="notif-dot">{unread > 9 ? "9+" : unread}</span>}
      </button>

      {open && (
        <div className="notif-popover">
          <div className="notif-header">
            <span>Notifications</span>
            {unread > 0 && (
              <button className="text-btn" onClick={markAllRead}>
                <CheckCheck size={14} /> Mark all read
              </button>
            )}
          </div>
          <div className="notif-list">
            {items.length === 0 ? (
              <div className="notif-empty">You're all caught up.</div>
            ) : (
              items.slice(0, 12).map((n) => (
                <div
                  key={n.id}
                  className={`notif-row ${n.isRead ? "read" : "unread"}`}
                  onClick={() => !n.isRead && markRead(n.id)}
                >
                  <div className="notif-row-top">
                    <span className={`pill pill-muted`}>{n.type || "INFO"}</span>
                    <span className="notif-time">
                      {n.createdAt ? new Date(n.createdAt).toLocaleDateString() : ""}
                    </span>
                  </div>
                  <div className="notif-title">{n.title}</div>
                  <div className="notif-msg">{n.message}</div>
                </div>
              ))
            )}
          </div>
        </div>
      )}
    </div>
  );
}
