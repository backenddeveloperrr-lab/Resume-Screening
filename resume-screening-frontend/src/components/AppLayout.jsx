import { useLocation } from "react-router-dom";

function AppLayout({ children }) {
    const location = useLocation();
    const pageTitle = location.pathname === "/"
        ? "Dashboard"
        : location.pathname.startsWith("/upload-resumes")
            ? "Upload resumes"
            : location.pathname.startsWith("/batch-history")
                ? "Upload history"
                : location.pathname.startsWith("/top-candidates")
                    ? "Top candidates"
                    : location.pathname.startsWith("/analytics")
                        ? "Analytics"
                        : location.pathname.startsWith("/batches/")
                            ? "Batch details"
                            : "Candidate profile";

    return (
        <div className="app-shell">
            <main className="app-main">
                <header className="app-topbar">
                    <div className="topbar-title">
                        <span className="topbar-kicker">ASVORA · RESUME INTELLIGENCE</span>
                        <strong>{pageTitle}</strong>
                    </div>
                </header>
                <div className="app-content">
                    {children}
                </div>
            </main>
        </div>
    );
}

export default AppLayout;
