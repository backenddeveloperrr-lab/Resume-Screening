
import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import api from "../api/api";
import "./BatchHistory.css";

function BatchHistory() {
    const [batches, setBatches] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    useEffect(() => {
        const fetchBatches = async () => {
            try {
                const response = await api.get("/batches");
                setBatches(response.data);
            } catch (err) {
                console.error("Batch history error:", err);
                setError("Unable to load batch history.");
            } finally {
                setLoading(false);
            }
        };

        fetchBatches();
    }, []);

    const formatDate = (date) => {
        if (!date) return "Not available";

        return new Date(date).toLocaleString();
    };

    return (
        <div className="batch-history-page">

            <div className="batch-history-header">
                <div>
                    <h1>Upload History</h1>
                </div>

                <Link to="/" className="back-link">
                    ← Back to Home
                </Link>
            </div>

            {loading && (
                <p className="batch-loading">Loading batches...</p>
            )}

            {error && (
                <p className="batch-error">{error}</p>
            )}

            {!loading && !error && batches.length === 0 && (
                <div className="empty-batches">
                    <h2>No upload history found</h2>
                    <p>Upload resumes to create your first batch.</p>

                    <Link to="/upload-resumes">
                        Upload Resumes
                    </Link>
                </div>
            )}

            {!loading && !error && batches.length > 0 && (
                <div className="batch-list">

                    {batches.map((batch) => (
                        <div className="batch-card" key={batch.id}>

                            <div className="batch-card-top">
                                <div>
                                    <h2>{batch.batchName}</h2>
                                    <p>
                                        Batch ID: {batch.id}
                                    </p>
                                </div>

                                <span className={`batch-status ${
                                    (batch.status || "").toLowerCase()
                                }`}>
                                    {batch.status}
                                </span>
                            </div>

                            <div className="batch-information">

                                <div>
                                    <strong>{batch.totalResumes ?? 0}</strong>
                                    <span>Total Resumes</span>
                                </div>

                                <div>
                                    <strong>{batch.successful ?? 0}</strong>
                                    <span>Successful</span>
                                </div>

                                <div>
                                    <strong>{batch.failed ?? 0}</strong>
                                    <span>Failed</span>
                                </div>

                                <div>
                                    <strong>{batch.needsReview ?? 0}</strong>
                                    <span>Needs Review</span>
                                </div>

                            </div>

                            <div className="batch-card-bottom">
                                <span>
                                    Uploaded: {formatDate(batch.uploadedAt)}
                                </span>

                                <Link to={`/batches/${batch.id}`}>
                                    View Batch →
                                </Link>
                            </div>

                        </div>
                    ))}

                </div>
            )}

        </div>
    );
}

export default BatchHistory;
