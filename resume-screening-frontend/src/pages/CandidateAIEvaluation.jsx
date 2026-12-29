
import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import api from "../api/api";
import "./CandidateDetails.css";

function CandidateAIEvaluation() {
    const { id } = useParams();

    const [candidate, setCandidate] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    useEffect(() => {
        const fetchCandidate = async () => {
            try {
                setLoading(true);
                const response = await api.get(`/candidates/${id}/details`);
                setCandidate(response.data);
            } catch (err) {
                console.error("Error loading evaluation:", err);
                setError("Unable to load candidate evaluation.");
            } finally {
                setLoading(false);
            }
        };

        fetchCandidate();
    }, [id]);

    const evaluation = candidate?.aiEvaluation || {};
    const domain = evaluation.domainAnalysis || {};

    const rawScore = Number(evaluation.overallScore);
    const overallScore = Number.isFinite(rawScore)
        ? Math.max(0, Math.min(100, rawScore))
        : null;

    const primaryDomain =
        domain.primaryDomain || evaluation.primaryDomain || "Not available";

    const summary =
        domain.analysis || "Evaluation summary is not available.";

    const dimensions = (evaluation.dimensionScores || [])
        .filter(item =>
            item.status === "ASSESSED" &&
            item.score !== null &&
            item.score !== undefined &&
            Number.isFinite(Number(item.score))
        )
        .slice(0, 4);

    const confidence = evaluation.evaluationConfidence;

    const formatScore = value => {
        if (value === null || value === undefined || value === "") {
            return "N/A";
        }

        const number = Number(value);
        return Number.isFinite(number) ? `${number.toFixed(1)}%` : "N/A";
    };

    const formatName = value => {
        if (!value) return "Evaluation";

        return String(value)
            .replace(/([A-Z])/g, " $1")
            .replace(/[_-]/g, " ")
            .trim();
    };

    if (loading) {
        return <div className="ai-page-state">Loading evaluation...</div>;
    }

    if (error || !candidate) {
        return (
            <div className="ai-page-state">
                {error || "Candidate not found."}
                <br />
                <Link to="/candidates">Back to Candidates</Link>
            </div>
        );
    }

    return (
        <div className="ai-page">

            <div className="ai-page-top">
                <Link to="/candidates" className="ai-back-link">
                    ← Back to Candidates
                </Link>
            </div>

            <main className="ai-report">

                <header className="ai-editorial-header">
                    <h1>{candidate.name || "Candidate"}</h1>

                    <div className="ai-candidate-reference">
                        <span>Candidate ID</span>
                        <strong>#{candidate.id}</strong>
                    </div>
                </header>

                <div className="ai-divider" />

                <section className="ai-feature-section">

                    <div className="ai-score-area">
                        <div
                            className="ai-score-ring"
                            style={{
                                background: overallScore === null
                                    ? "#e6edf5"
                                    : `conic-gradient(
                                        #2563eb ${overallScore * 3.6}deg,
                                        #e6edf5 ${overallScore * 3.6}deg
                                    )`
                            }}
                        >
                            <div className="ai-score-ring-inner">
                                <strong>
                                    {overallScore === null
                                        ? "N/A"
                                        : overallScore.toFixed(1)}
                                </strong>
                                <span>AI SCORE</span>
                            </div>
                        </div>

                        <div className="ai-score-description">
                            <h2>Overall Score</h2>
                            <p>AI-based candidate evaluation</p>
                        </div>
                    </div>

                    <div className="ai-primary-domain">
                        <span>Primary Domain</span>
                        <h2>{primaryDomain}</h2>
                    </div>

                </section>

                {confidence !== null && confidence !== undefined && (
                    <div className="ai-confidence-strip">
                        <span>Evaluation Confidence</span>
                        <strong>{formatScore(confidence)}</strong>
                    </div>
                )}

                <section className="ai-content-section">
                    <h2>Evaluation Scores</h2>

                    {dimensions.length > 0 ? (
                        <div className="ai-dimension-list">
                            {dimensions.map((item, index) => {
                                const score = Math.max(
                                    0,
                                    Math.min(100, Number(item.score))
                                );

                                return (
                                    <div
                                        className="ai-dimension-item"
                                        key={`${item.dimension || item.name || "dimension"}-${index}`}
                                    >
                                        <div className="ai-dimension-heading">
                                            <span>
                                                {formatName(
                                                    item.dimension ||
                                                    item.name ||
                                                    `Dimension ${index + 1}`
                                                )}
                                            </span>
                                            <strong>{formatScore(item.score)}</strong>
                                        </div>

                                        <div className="ai-progress-track">
                                            <div
                                                className="ai-progress-fill"
                                                style={{ width: `${score}%` }}
                                            />
                                        </div>
                                    </div>
                                );
                            })}
                        </div>
                    ) : (
                        <p className="ai-empty-text">
                            Evaluation scores are not available.
                        </p>
                    )}
                </section>

                <section className="ai-content-section ai-summary-section">
                    <h2>Evaluation Summary</h2>
                    <p className="ai-editorial-summary">{summary}</p>
                </section>

            </main>
        </div>
    );
}

export default CandidateAIEvaluation;
