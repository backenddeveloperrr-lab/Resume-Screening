
import { useRef, useState } from "react";
import { Link } from "react-router-dom";
import api from "../api/api";
import "./UploadResumes.css";

function UploadResumes() {
    const [files, setFiles] = useState([]);
    const [loading, setLoading] = useState(false);
    const [message, setMessage] = useState("");
    const [error, setError] = useState("");
    const [uploadedCount, setUploadedCount] = useState(0);
    const [processingSummary, setProcessingSummary] = useState("");
    const [dragging, setDragging] = useState(false);
    const [batchId, setBatchId] = useState(null);

    const fileInputRef = useRef(null);

    const addFiles = (newFiles) => {
        const selected = Array.from(newFiles);
        const combined = [...files, ...selected];

        if (combined.length > 100) {
            setError("Maximum 100 resumes are allowed.");
            return;
        }

        const validFiles = selected.filter(file =>
            /\.(pdf|doc|docx)$/i.test(file.name)
        );

        if (validFiles.length !== selected.length) {
            setError("Only PDF, DOC and DOCX files are allowed.");
        } else {
            setError("");
        }

        setFiles(prev => [...prev, ...validFiles].slice(0, 100));
        setMessage("");
        setProcessingSummary("");
        setBatchId(null);
    };

    const handleFileChange = (event) => {
        addFiles(event.target.files);
        event.target.value = "";
    };

    const removeFile = (index) => {
        setFiles(prev => prev.filter((_, i) => i !== index));
        setError("");
    };

    const handleUpload = async () => {
        if (files.length === 0) {
            setError("Please select at least one resume.");
            return;
        }

        const formData = new FormData();

        files.forEach(file => {
            formData.append("files", file);
        });

        let uploadCompleted = false;

        try {
            setLoading(true);
            setError("");
            setMessage("");
            setProcessingSummary("");
            setBatchId(null);

            // Step 1: Upload resumes and receive batch ID
            const uploadResponse = await api.post(
                "/resumes/upload",
                formData
            );

            const newBatchId = uploadResponse.data.batchId;
            const count = uploadResponse.data.totalResumes ?? files.length;
            const batchName = uploadResponse.data.batchName;

            if (!newBatchId) {
                throw new Error(
                    "Upload succeeded, but the server did not return a batch ID."
                );
            }

            uploadCompleted = true;

            setBatchId(newBatchId);
            setUploadedCount(count);
            setFiles([]);

            setMessage(
                `Batch ${batchName} uploaded. AI processing started...`
            );

            // Step 2: Process only this uploaded batch
            const processingResponse = await api.post(
                `/resumes/process-batch/${newBatchId}`
            );

            const result = processingResponse.data;

            const successful = result.successful ?? 0;
            const failed = result.failed ?? 0;
            const needsReview = result.needsReview ?? 0;
            const totalProcessed = result.totalProcessed ?? count;

            setMessage("Upload and AI processing completed!");

            setProcessingSummary(
                `Batch ID: ${newBatchId} | ` +
                `Total processed: ${totalProcessed} | ` +
                `Successful: ${successful} | ` +
                `Failed: ${failed} | ` +
                `Needs review: ${needsReview}`
            );

        } catch (err) {
            console.error("Resume processing error:", err);

            const serverMessage =
                typeof err.response?.data === "string"
                    ? err.response.data
                    : err.response?.data?.message;

            if (uploadCompleted) {
                setMessage("Resumes uploaded successfully.");
                setError(
                    serverMessage ||
                    err.message ||
                    "Files were uploaded, but AI processing failed."
                );
            } else {
                setError(
                    serverMessage ||
                    err.message ||
                    "Resume upload failed. Please try again."
                );
            }

        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="upload-page">

            <div className="upload-page-header">
                <div>
                    <span className="upload-subtitle">
                        RESUME SCREENING SYSTEM
                    </span>

                    <h1>Upload Resumes</h1>

                    <p>
                        Upload candidate resumes and let the system
                        analyze and classify them automatically.
                    </p>
                </div>

                <div>
                    <Link to="/" className="back-link">
                        ← Back to Home
                    </Link>

                    <div className="upload-limit">
                        <span>UPLOAD LIMIT</span>
                        <strong>100 Resumes</strong>
                    </div>
                </div>
            </div>

            <div className="upload-stats">

                <div className="upload-stat-card">
                    <span className="stat-icon">📄</span>
                    <div>
                        <h3>{files.length}</h3>
                        <p>Selected Resumes</p>
                    </div>
                </div>

                <div className="upload-stat-card">
                    <span className="stat-icon">☁️</span>
                    <div>
                        <h3>100</h3>
                        <p>Maximum Per Upload</p>
                    </div>
                </div>

                <div className="upload-stat-card">
                    <span className="stat-icon">✓</span>
                    <div>
                        <h3>{uploadedCount}</h3>
                        <p>Last Upload Successful</p>
                    </div>
                </div>

            </div>

            <section className="upload-main-card">

                <div className="upload-card-heading">
                    <div>
                        <h2>Upload Candidate Files</h2>
                        <p>
                            Select files from your computer or drag them here.
                        </p>
                    </div>
                </div>

                <div
                    className={`upload-dropzone ${dragging ? "dragging" : ""}`}
                    onDragOver={(event) => {
                        event.preventDefault();
                        setDragging(true);
                    }}
                    onDragLeave={() => setDragging(false)}
                    onDrop={(event) => {
                        event.preventDefault();
                        setDragging(false);
                        addFiles(event.dataTransfer.files);
                    }}
                >
                    <div className="upload-cloud-icon">
                        <span>☁</span>
                        <div>↑</div>
                    </div>

                    <h3>Drag & Drop Your Resumes Here</h3>

                    <p>or browse files from your computer</p>

                    <button
                        type="button"
                        className="browse-button"
                        onClick={() => fileInputRef.current?.click()}
                        disabled={loading}
                    >
                        Browse Files
                    </button>

                    <input
                        ref={fileInputRef}
                        type="file"
                        multiple
                        accept=".pdf,.doc,.docx"
                        onChange={handleFileChange}
                        hidden
                    />

                    <div className="upload-file-info">
                        Supported formats: PDF, DOC, DOCX
                    </div>
                </div>

                {files.length > 0 && (
                    <div className="upload-selected-section">

                        <div className="selected-heading">
                            <div>
                                <h3>Selected Files</h3>
                                <p>
                                    {files.length} resume(s) ready for upload
                                </p>
                            </div>

                            <button
                                type="button"
                                className="clear-files-button"
                                onClick={() => setFiles([])}
                                disabled={loading}
                            >
                                Clear All
                            </button>
                        </div>

                        <div className="upload-file-list">
                            {files.map((file, index) => (
                                <div
                                    className="upload-file-item"
                                    key={`${file.name}-${index}`}
                                >
                                    <div className="file-details">
                                        <span className="file-pdf-icon">📄</span>
                                        <div>
                                            <strong>{file.name}</strong>
                                            <small>
                                                {(file.size / 1024).toFixed(1)} KB
                                            </small>
                                        </div>
                                    </div>

                                    <button
                                        type="button"
                                        className="remove-file-button"
                                        onClick={() => removeFile(index)}
                                        disabled={loading}
                                        aria-label={`Remove ${file.name}`}
                                    >
                                        ×
                                    </button>
                                </div>
                            ))}
                        </div>

                        <button
                            type="button"
                            className="final-upload-button"
                            onClick={handleUpload}
                            disabled={loading || files.length === 0}
                        >
                            {loading
                                ? "Uploading & Processing..."
                                : `Upload ${files.length} Resumes`}
                        </button>

                    </div>
                )}

                {message && (
                    <div className="upload-message-success">
                        ✓ {message}

                        <p>{uploadedCount} resume(s) uploaded successfully.</p>

                        {batchId && (
                            <p>Batch ID: {batchId}</p>
                        )}

                        {processingSummary && (
                            <p>{processingSummary}</p>
                        )}
                    </div>
                )}

                {error && (
                    <div className="upload-message-error">
                        {error}
                    </div>
                )}

            </section>

        </div>
    );
}

export default UploadResumes;
