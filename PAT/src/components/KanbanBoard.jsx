import { useState, useEffect } from "react";
import { apiJson, resolveAssetUrl } from "../services/api";
import { useToast } from "../context/ToastContext";
import { EmptyState, CardSkeleton } from "./Skeletons";
import { FileText, Clock, Sparkles, ArrowRight, GripVertical } from "lucide-react";

const STAGE_META = [
  { key: "APPLIED", label: "Applied", color: "#64748b" },
  { key: "SHORTLISTED", label: "Shortlisted", color: "#3b82f6" },
  { key: "TEST", label: "Aptitude / Coding", color: "#8b5cf6" },
  { key: "TECH_1", label: "Tech Interview 1", color: "#6366f1" },
  { key: "TECH_2", label: "Tech Interview 2", color: "#ec4899" },
  { key: "HR", label: "HR Round", color: "#f59e0b" },
  { key: "OFFER", label: "Offer Rolled Out", color: "#10b981" },
  { key: "REJECTED", label: "Rejected", color: "#ef4444" },
];

export default function KanbanBoard({ drives = [], initialDriveId = null }) {
  const toast = useToast();
  const [selectedDriveId, setSelectedDriveId] = useState(initialDriveId || (drives[0]?.id ?? ""));
  const [cards, setCards] = useState([]);
  const [auditLogs, setAuditLogs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [draggingId, setDraggingId] = useState(null);
  const [dragOverStage, setDragOverStage] = useState(null);

  useEffect(() => {
    if (initialDriveId) setSelectedDriveId(initialDriveId);
    else if (!selectedDriveId && drives.length > 0) setSelectedDriveId(drives[0].id);
  }, [initialDriveId, drives]);

  async function loadBoard() {
    setLoading(true);
    try {
      const qs = selectedDriveId ? `?driveId=${selectedDriveId}` : "";
      const data = await apiJson(`/api/pipeline/board${qs}`);
      setCards(Array.isArray(data.cards) ? data.cards : []);
      setAuditLogs(Array.isArray(data.auditLogs) ? data.auditLogs : []);
    } catch (err) {
      toast.error(err.message || "Failed to load Kanban pipeline");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadBoard();
  }, [selectedDriveId]);

  async function moveCard(applicationId, targetStage) {
    const prevCards = [...cards];
    setCards((cur) =>
      cur.map((c) => (c.applicationId === applicationId ? { ...c, kanbanStage: targetStage } : c))
    );
    try {
      const updated = await apiJson(`/api/pipeline/applications/${applicationId}/stage`, {
        method: "PUT",
        body: JSON.stringify({ kanbanStage: targetStage, note: `Moved to ${targetStage}` }),
      });
      setCards((cur) => cur.map((c) => (c.applicationId === applicationId ? updated : c)));
      toast.success(`Candidate moved to ${targetStage.replace("_", " ")} & notified`);
      loadBoard();
    } catch (err) {
      setCards(prevCards);
      toast.error(err.message || "Failed to update pipeline stage");
    }
  }

  return (
    <div className="stack-lg">
      <div className="toolbar-row">
        <div className="toolbar-group">
          <label className="inline-label">Filter Drive:</label>
          <select
            className="select-input"
            value={selectedDriveId}
            onChange={(e) => setSelectedDriveId(e.target.value)}
          >
            <option value="">All Drives</option>
            {drives.map((d) => (
              <option key={d.id} value={d.id}>
                {d.company} — {d.role}
              </option>
            ))}
          </select>
        </div>
        <button className="btn-secondary" onClick={loadBoard}>
          Refresh Board
        </button>
      </div>

      {loading ? (
        <CardSkeleton count={2} />
      ) : cards.length === 0 ? (
        <EmptyState
          icon="🗂️"
          title="No candidates in this pipeline yet"
          description="As students apply to this drive, their cards will appear here for drag-and-drop stage progression."
        />
      ) : (
        <div className="kanban-scroll">
          <div className="kanban-board">
            {STAGE_META.map((col) => {
              const colCards = cards.filter((c) => (c.kanbanStage || "APPLIED") === col.key);
              const isOver = dragOverStage === col.key;
              return (
                <div
                  key={col.key}
                  className={`kanban-col ${isOver ? "kanban-col-over" : ""}`}
                  onDragOver={(e) => {
                    e.preventDefault();
                    setDragOverStage(col.key);
                  }}
                  onDragLeave={() => setDragOverStage(null)}
                  onDrop={(e) => {
                    e.preventDefault();
                    setDragOverStage(null);
                    const appId = Number(e.dataTransfer.getData("text/plain") || draggingId);
                    if (appId) moveCard(appId, col.key);
                    setDraggingId(null);
                  }}
                >
                  <div className="kanban-col-head" style={{ borderTopColor: col.color }}>
                    <span className="kanban-col-title">{col.label}</span>
                    <span className="kanban-count">{colCards.length}</span>
                  </div>

                  <div className="kanban-cards">
                    {colCards.map((c) => {
                      const resumeLink = resolveAssetUrl(c.resumeUrl);
                      return (
                        <div
                          key={c.applicationId}
                          className="kanban-card"
                          draggable
                          onDragStart={(e) => {
                            setDraggingId(c.applicationId);
                            e.dataTransfer.setData("text/plain", String(c.applicationId));
                          }}
                          onDragEnd={() => {
                            setDraggingId(null);
                            setDragOverStage(null);
                          }}
                        >
                          <div className="kanban-card-top">
                            <div>
                              <div className="kanban-name">{c.studentName}</div>
                              <div className="kanban-sub">{c.company} {c.department ? `• ${c.department}` : ""}</div>
                            </div>
                            <GripVertical size={14} className="muted-icon" />
                          </div>

                          <div className="kanban-badges">
                            {c.cgpa && <span className="pill pill-indigo">CGPA {c.cgpa}</span>}
                            {c.atsScore != null && (
                              <span className="pill pill-emerald">
                                <Sparkles size={11} /> ATS {c.atsScore}%
                              </span>
                            )}
                            <span className={`pill ${c.verificationStatus === "VERIFIED" ? "pill-emerald" : "pill-amber"}`}>
                              {c.verificationStatus || "PENDING"}
                            </span>
                          </div>

                          <div className="kanban-card-actions">
                            <select
                              className="mini-select"
                              value={c.kanbanStage || "APPLIED"}
                              onChange={(e) => moveCard(c.applicationId, e.target.value)}
                              title="Move candidate stage"
                            >
                              {STAGE_META.map((s) => (
                                <option key={s.key} value={s.key}>
                                  → {s.label}
                                </option>
                              ))}
                            </select>

                            {resumeLink && (
                              <a href={resumeLink} target="_blank" rel="noreferrer" className="mini-link" title="View Resume">
                                <FileText size={13} /> CV
                              </a>
                            )}
                          </div>
                        </div>
                      );
                    })}
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      )}

      {auditLogs.length > 0 && (
        <div className="panel-card">
          <div className="panel-card-header">
            <h3>
              <Clock size={16} /> Pipeline Audit Trail
            </h3>
            <span className="muted-text">{auditLogs.length} recent transitions</span>
          </div>
          <div className="audit-list">
            {auditLogs.slice(0, 10).map((log) => (
              <div key={log.id} className="audit-item">
                <div className="audit-flow">
                  <span className="pill pill-muted">{log.fromStage}</span>
                  <ArrowRight size={13} />
                  <span className="pill pill-indigo">{log.toStage}</span>
                  <span className="audit-meta">App #{log.applicationId} • by {log.changedByEmail || "system"}</span>
                </div>
                <span className="audit-time">
                  {log.createdAt ? new Date(log.createdAt).toLocaleString() : ""}
                </span>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}
