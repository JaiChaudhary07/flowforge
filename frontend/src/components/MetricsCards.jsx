export function MetricsCards({ metrics }) {
  if (!metrics) return null;

  const cards = [
    { label: "Total Jobs", value: metrics.total, tone: "neutral" },
    { label: "Pending", value: metrics.pending, tone: "pending" },
    { label: "Running", value: metrics.running, tone: "running" },
    { label: "Completed", value: metrics.completed, tone: "completed" },
    { label: "DLQ", value: metrics.dlq, tone: "dlq" },
  ];

  return (
    <section className="metrics-grid">
      {cards.map((card) => (
        <div key={card.label} className={`metric-card metric-${card.tone}`}>
          <span className="metric-label">{card.label}</span>
          <strong className="metric-value">{card.value}</strong>
        </div>
      ))}
    </section>
  );
}
