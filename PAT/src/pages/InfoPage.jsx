import { useEffect, useState } from "react";
import { ArrowLeft, Sun, Moon } from "lucide-react";
import { apiJson } from "../services/api";
import { CardSkeleton, EmptyState } from "../components/Skeletons";

const infoData = {
  announcements: { title: "Announcements & Circulars", subtitle: "Latest campus placement news and policy updates", icon: "📢" },
  companies: { title: "Recruiting Partners", subtitle: "Profiles of active hiring companies", icon: "🏢" },
  drives: { title: "Drive Schedules", subtitle: "Upcoming campus recruitment calendars", icon: "📅" },
  partnerships: { title: "Our Partnerships", subtitle: "Strategic industry-academia MoUs", icon: "🤝" },
  global: { title: "Global Footprints", subtitle: "Placement reach across cities and sectors", icon: "🌍" },
};

export default function InfoPage({ infoKey, onGoHome, dark, onToggleTheme }) {
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const d = infoData[infoKey] || infoData.announcements;

  useEffect(() => {
    let active = true;
    apiJson(`/api/content/${infoKey}`)
      .then((data) => {
        if (active) setItems(Array.isArray(data) ? data : []);
      })
      .catch(() => {
        if (active) setItems([]);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => { active = false; };
  }, [infoKey]);

  return (
    <div>
      <header className="top-nav">
        <div className="brand-link" onClick={onGoHome}>
          <div className="brand-mark">P</div>
          <span>PAT Career OS</span>
        </div>
        <div className="top-nav-links">
          <button className="btn-secondary" onClick={onGoHome}>
            <ArrowLeft size={15} /> Back to Home
          </button>
          <button className="icon-btn" onClick={onToggleTheme}>
            {dark ? <Sun size={17} /> : <Moon size={17} />}
          </button>
        </div>
      </header>

      <div className="section-wrap">
        <div className="page-head">
          <div>
            <h1>{d.icon} {d.title}</h1>
            <p>{d.subtitle}</p>
          </div>
        </div>

        {loading ? (
          <CardSkeleton count={3} />
        ) : items.length === 0 ? (
          <EmptyState
            icon={d.icon}
            title={`No ${d.title} published yet`}
            description="Placement coordinators will post updates here shortly."
            actionLabel="Return Home"
            onAction={onGoHome}
          />
        ) : (
          <div className="stack-md">
            {items.map((item) => (
              <div className="panel-card" key={item.id}>
                <h3 style={{ marginBottom: 8 }}>{item.title}</h3>
                <p className="muted-text" style={{ fontSize: 14, lineHeight: 1.65 }}>
                  {item.body || ""}
                </p>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
