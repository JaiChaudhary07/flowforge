export function Navbar({ user, connected, onLogout }) {
  return (
    <header className="navbar">
      <div className="navbar-brand">
        <span className="brand-dot" />
        <h1>FlowForge</h1>
        <span className={`ws-pill ${connected ? "online" : "offline"}`}>
          {connected ? "Live" : "Reconnecting"}
        </span>
      </div>
      <div className="navbar-actions">
        <span className="user-label">{user?.name} ({user?.email})</span>
        <button className="btn btn-secondary" onClick={onLogout}>Sign out</button>
      </div>
    </header>
  );
}
