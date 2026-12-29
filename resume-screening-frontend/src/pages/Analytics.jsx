import { useEffect, useMemo, useState } from "react";
import { Link } from "react-router-dom";
import api from "../api/api";
import "./Analytics.css";

function Analytics() {
    const [candidates, setCandidates] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    useEffect(() => {
        let active = true;

        const loadCandidates = async () => {
            try {
                const response = await api.get("/candidates");

                if (!Array.isArray(response.data)) {
                    throw new Error("The server returned an invalid candidate list.");
                }

                if (active) {
                    setCandidates(response.data);
                    setError("");
                }
            } catch (err) {
                if (active) {
                    setError(
                        err.response?.data?.message ||
                        err.message ||
                        "Unable to load screening analytics."
                    );
                }
            } finally {
                if (active) setLoading(false);
            }
        };

        loadCandidates();

        return () => {
            active = false;
        };
    }, []);

    const analytics = useMemo(() => {
        const categories = candidates.reduce((counts, candidate) => {
            const category = candidate.category?.trim();

            if (category && category.toLowerCase() !== "not classified") {
                counts[category] = (counts[category] || 0) + 1;
            }

            return counts;
        }, {});

        const scoredCandidates = candidates.filter(candidate =>
            candidate.matchScore != null &&
            candidate.matchScore !== "" &&
            Number.isFinite(Number(candidate.matchScore))
        );

        const confidenceBands = [
            {
                label: "Strong match",
                range: "80–100%",
                count: scoredCandidates.filter(candidate =>
                    Number(candidate.matchScore) >= 80
                ).length,
                tone: "strong"
            },
            {
                label: "Good match",
                range: "60–79%",
                count: scoredCandidates.filter(candidate =>
                    Number(candidate.matchScore) >= 60 &&
                    Number(candidate.matchScore) < 80
                ).length,
                tone: "good"
            },
            {
                label: "Developing match",
                range: "0–59%",
                count: scoredCandidates.filter(candidate =>
                    Number(candidate.matchScore) < 60
                ).length,
                tone: "developing"
            }
        ];

        return {
            categories: Object.entries(categories)
                .map(([label, count]) => ({ label, count }))
                .sort((a, b) =>
                    b.count - a.count || a.label.localeCompare(b.label)
                )
                .slice(0, 6),

            categoryCount: Object.keys(categories).length,
            confidenceBands
        };
    }, [candidates]);

    const maxCategoryCount = Math.max(
        1,
        ...analytics.categories.map(category => category.count)
    );

    return (
        <div className="analytics-page">
            <header className="analytics-header">
                <div>
                    <h1>Analytics overview</h1>
                </div>

                <Link to="/" className="analytics-back-link">
                    ← Dashboard
                </Link>
            </header>

            {error && (
                <div className="analytics-error" role="alert">
                    {error}
                </div>
            )}

            {loading ? (
                <div className="analytics-loading">
                    Loading screening insights...
                </div>
            ) : (
                <>
                    <section
                        className="analytics-kpis"
                        aria-label="Screening overview"
                    >
                        <article className="analytics-kpi">
                            <span>Total candidates</span>
                            <strong>{candidates.length}</strong>
                         </article>

                        <article className="analytics-kpi amber">
                            <span>Job domains</span>
                            <strong>{analytics.categoryCount}</strong>
                        </article>
                    </section>

                    <section className="analytics-panels">
                        <article className="analytics-panel">
                            <div className="analytics-panel-heading">
                                <div>
                                    <h2>Candidates by domain</h2>
                                    <p>
                                        Distribution across classified job domains
                                    </p>
                                </div>

                                <span className="analytics-panel-icon">
                                    01
                                </span>
                            </div>

                            {analytics.categories.length ? (
                                <div className="analytics-bars">
                                    {analytics.categories.map(category => (
                                        <div
                                            className="analytics-bar-row"
                                            key={category.label}
                                        >
                                            <div className="analytics-bar-label">
                                                <span>{category.label}</span>
                                                <strong>{category.count}</strong>
                                            </div>

                                            <div className="analytics-bar-track">
                                                <div
                                                    className="analytics-bar-fill domain"
                                                    style={{
                                                        width: `${
                                                            category.count /
                                                            maxCategoryCount *
                                                            100
                                                        }%`
                                                    }}
                                                />
                                            </div>
                                        </div>
                                    ))}
                                </div>
                            ) : (
                                <p className="analytics-empty">
                                    Domain insights will appear after candidates
                                    are classified.
                                </p>
                            )}
                        </article>

                        <article className="analytics-panel">
                            <div className="analytics-panel-heading">
                                <div>
                                    <h2>Match Score</h2>
                                    <p>
                                        Candidate distribution by AI Match Score
                                    </p>
                                </div>

                                <span className="analytics-panel-icon teal">
                                    02
                                </span>
                            </div>

                            <div className="analytics-bars">
                                {analytics.confidenceBands.map(band => (
                                    <div
                                        className="analytics-bar-row"
                                        key={band.label}
                                    >
                                        <div className="analytics-bar-label">
                                            <span>
                                                {band.label}
                                                <small>{band.range}</small>
                                            </span>

                                            <strong>{band.count}</strong>
                                        </div>

                                        <div className="analytics-bar-track">
                                            <div
                                                className={`analytics-bar-fill ${band.tone}`}
                                                style={{
                                                    width: scoredCandidatesPercentage(
                                                        band.count,
                                                        candidates
                                                    )
                                                }}
                                            />
                                        </div>
                                    </div>
                                ))}
                            </div>
                        </article>
                    </section>

                    {analytics.categoryCount > analytics.categories.length && (
                        <p className="analytics-footnote">
                            Showing the six most represented job domains.
                        </p>
                    )}
                </>
            )}
        </div>
    );
}

function scoredCandidatesPercentage(count, candidates) {
    const scoredCount = candidates.filter(candidate =>
        candidate.matchScore != null &&
        candidate.matchScore !== "" &&
        Number.isFinite(Number(candidate.matchScore))
    ).length;

    return scoredCount
        ? `${count / scoredCount * 100}%`
        : "0%";
}

export default Analytics;