export function StatSkeleton({ count = 4 }) {
  return (
    <div className="stat-grid">
      {Array.from({ length: count }).map((_, i) => (
        <div key={i} className="stat-card skeleton-card">
          <div className="skeleton skeleton-line w-40" />
          <div className="skeleton skeleton-num" />
          <div className="skeleton skeleton-line w-70" />
        </div>
      ))}
    </div>
  );
}

export function CardSkeleton({ count = 3 }) {
  return (
    <div className="stack-md">
      {Array.from({ length: count }).map((_, i) => (
        <div key={i} className="panel-card">
          <div className="skeleton skeleton-line w-50" style={{ height: 18, marginBottom: 12 }} />
          <div className="skeleton skeleton-line w-85" style={{ marginBottom: 8 }} />
          <div className="skeleton skeleton-line w-65" />
        </div>
      ))}
    </div>
  );
}

export function EmptyState({ icon, title, description, actionLabel, onAction }) {
  return (
    <div className="empty-state-box">
      <div className="empty-state-icon">{icon}</div>
      <h3>{title}</h3>
      <p>{description}</p>
      {actionLabel && onAction && (
        <button className="btn-primary" onClick={onAction}>
          {actionLabel}
        </button>
      )}
    </div>
  );
}
