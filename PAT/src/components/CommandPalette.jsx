import { useState, useEffect, useMemo } from "react";
import { Search, Command, Moon, Sun, LogOut, ArrowRight } from "lucide-react";

export default function CommandPalette({ open, onClose, items = [], onToggleTheme, dark, onLogout }) {
  if (!open) return null;
  return (
    <CommandPaletteInner
      onClose={onClose}
      items={items}
      onToggleTheme={onToggleTheme}
      dark={dark}
      onLogout={onLogout}
    />
  );
}

function CommandPaletteInner({ onClose, items, onToggleTheme, dark, onLogout }) {
  const [query, setQuery] = useState("");

  useEffect(() => {
    function onKeyDown(e) {
      if (e.key === "Escape") {
        onClose(false);
      }
    }
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [onClose]);

  const allItems = useMemo(() => {
    const systemActions = [
      {
        id: "sys-theme",
        label: dark ? "Switch to Light Mode" : "Switch to Dark Mode",
        group: "Appearance",
        icon: dark ? <Sun size={15} /> : <Moon size={15} />,
        action: () => { onToggleTheme(); onClose(false); },
      },
      {
        id: "sys-logout",
        label: "Sign Out of PAT Career OS",
        group: "Account",
        icon: <LogOut size={15} />,
        action: () => { onLogout(); onClose(false); },
      },
    ];
    return [...items, ...systemActions];
  }, [items, dark, onToggleTheme, onLogout, onClose]);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return allItems.slice(0, 12);
    return allItems.filter(
      (it) =>
        it.label.toLowerCase().includes(q) ||
        (it.group || "").toLowerCase().includes(q) ||
        (it.subtitle || "").toLowerCase().includes(q)
    );
  }, [query, allItems]);

  return (
    <div className="cmd-backdrop" onClick={() => onClose(false)}>
      <div className="cmd-modal" onClick={(e) => e.stopPropagation()}>
        <div className="cmd-input-row">
          <Search size={18} className="muted-icon" />
          <input
            autoFocus
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Jump to workspace tab, drive, student, or action..."
          />
          <kbd className="kbd-chip">ESC</kbd>
        </div>

        <div className="cmd-results">
          {filtered.length === 0 ? (
            <div className="cmd-empty">No matching commands or records.</div>
          ) : (
            filtered.map((item) => (
              <button
                key={item.id}
                className="cmd-item"
                onClick={() => {
                  item.action();
                  onClose(false);
                }}
              >
                <span className="cmd-item-left">
                  <span className="cmd-item-icon">{item.icon || <Command size={14} />}</span>
                  <span>
                    <span className="cmd-item-label">{item.label}</span>
                    {item.subtitle && <span className="cmd-item-sub">{item.subtitle}</span>}
                  </span>
                </span>
                <span className="cmd-item-right">
                  {item.group && <span className="cmd-group">{item.group}</span>}
                  <ArrowRight size={14} />
                </span>
              </button>
            ))
          )}
        </div>
      </div>
    </div>
  );
}
