
import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import api from "../api/api";
import "./BatchDetails.css";

function BatchDetails() {
    const { id } = useParams();

    const [batch, setBatch] = useState(null);
    const [resumes, setResumes] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    useEffect(() => {
        const fetchBatchDetails = async () => {
            try {
                const [batchResponse, resumesResponse] = await Promise.all([
                    api.get(`/batches/${id}`),
                    api.get(`/batches/${id}/resumes`)
                ]);

                setBatch(batchResponse.data);
                setResumes(resumesResponse.data);
            } catch (err) {
                console.error("Batch details error:", err);
                setError("Unable to load batch details.");
            } finally {
                setLoading(false);
            }
        };

        fetchBatchDetails();
    }, [id]);

    const formatDate = (date) => {
        if (!date) return "Not available";
        return new Date(date).toLocaleString();
    };

    return (
        <div className="batch-details-page">

            <div className="batch-details-header">
                <div>
                    <h1>Batch Details</h1>
                    <p>View resumes uploaded in this batch.</p>
                </div>

                <Link to="/batch-history" className="back-link">
                    ← Back to Upload History
                </Link>
            </div>

            {loading && <p>Loading batch details...</p>}

            {error && <p className="batch-details-error">{error}</p>}

            {!loading && !error && batch && (
                <>
                    <div className="batch-summary-card">
                        <h2>{batch.batchName}</h2>
                        <p>Batch ID: {batch.id}</p>
                        <p>Status: <strong>{batch.status}</strong></p>
                        <p>Uploaded: {formatDate(batch.uploadedAt)}</p>

                        <div className="batch-summary-counts">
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
                    </div>

                    <div className="batch-resumes-section">
                        <h2>Uploaded Resumes ({resumes.length})</h2>

                        {resumes.length === 0 ? (
                            <p>No resumes found in this batch.</p>
                        ) : (
                            <div className="batch-resumes-table-wrapper">
                                <table className="batch-resumes-table">
                                    <thead>
                                        <tr>
                                            <th>ID</th>
                                            <th>File Name</th>
                                            <th>Candidate</th>
                                            <th>Processing Status</th>
                                            <th>Uploaded At</th>
                                        </tr>
                                    </thead>

                                    <tbody>
                                        {resumes.map((resume) => (
                                            <tr key={resume.id}>
                                                <td>{resume.id}</td>
                                                <td>{resume.fileName}</td>
                                                <td>
                                                    {resume.candidateId ? (
                                                        <Link to={`/candidates/${resume.candidateId}`}>
                                                            {resume.candidateName || "View Candidate"}
                                                        </Link>
                                                    ) : (
                                                        "Not available"
                                                    )}
                                                </td>
                                                <td>{resume.processingStatus}</td>
                                                <td>{formatDate(resume.uploadedAt)}</td>
                                            </tr>
                                        ))}
                                    </tbody>
                                </table>
                            </div>
                        )}
                    </div>
                </>
            )}

        </div>
    );
}

export default BatchDetails;
