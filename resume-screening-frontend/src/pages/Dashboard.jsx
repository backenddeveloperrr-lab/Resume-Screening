
import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import api from "../api/api";
import "./Dashboard.css";

// Get education marks by education level
const getEducationMarks = (education, level) => {
    if (!Array.isArray(education)) {
        return { display: "Not available", percentage: null };
    }

    const schoolRecord = education
        .filter(item => {
            if (level === "SSC" && item.educationLevel) return item.educationLevel === "10TH";
            if (level === "HSC" && item.educationLevel) return item.educationLevel === "12TH";
            if (level === "DIPLOMA" && item.educationLevel) return item.educationLevel === "DIPLOMA";

            const degree = (item.degree || "").toLowerCase().trim();

            if (level === "SSC") {
                return /\b(ssc|10th|tenth|sslc|matriculation|secondary school)\b/.test(degree);
            }

            if (level === "HSC") {
                return /\b(hsc|12th|twelfth|higher secondary|intermediate|puc)\b/.test(degree);
            }

            if (level === "DIPLOMA") {
                return /\bdiploma\b/.test(degree);
            }

            return false;
        })
        .sort((a, b) =>
            Number(b.graduationYear || 0) -
            Number(a.graduationYear || 0)
        );

    const record = schoolRecord[0];

    if (!record || record.percentageOrCgpa == null) {
        return { display: "Not available", percentage: null };
    }

    if (record.marksType === "PERCENTAGE") {
        return {
            display: `${record.percentageOrCgpa}%`,
            percentage: Number(record.percentageOrCgpa)
        };
    }

    if (record.marksType === "CGPA") {
        return {
            display: `${record.percentageOrCgpa} CGPA`,
            percentage: null
        };
    }

    return { display: "Not available", percentage: null };
};

// Bachelor's/Graduation percentage
const getGraduationData = (education) => {
    if (!Array.isArray(education)) return { display: "Not Available", percentage: null };

    const record = education
        .filter(item => {
            if (item.educationLevel) return item.educationLevel === "BACHELORS";
            const degree = (item.degree || "").toLowerCase();
            return /bachelor|degree|b\.?\s*sc|b\.?\s*e|b\.?\s*tech|bca|bba/.test(degree);
        })
        .sort((a, b) => Number(b.graduationYear || 0) - Number(a.graduationYear || 0))[0];

    if (!record || record.percentageOrCgpa == null) return { display: "Not Available", percentage: null };
    if (record.marksType === "PERCENTAGE") return { display: `${record.percentageOrCgpa}%`, percentage: Number(record.percentageOrCgpa) };
    if (record.marksType === "CGPA") return { display: "Not Available", percentage: null };

    return { display: "Not Available", percentage: null };
};

const getMastersData = (education) => {
    if (!Array.isArray(education)) return { display: "Not Available", percentage: null };

    const record = education
        .filter(item => {
            if (item.educationLevel) return item.educationLevel === "MASTERS";
            const degree = (item.degree || "").toLowerCase();
            return /master|m\.?\s*sc|m\.?\s*e|m\.?\s*tech|mba|mca|postgraduate/.test(degree);
        })
        .sort((a, b) => Number(b.graduationYear || 0) - Number(a.graduationYear || 0))[0];

    if (!record || record.percentageOrCgpa == null) return { display: "Not Available", percentage: null };
    if (record.marksType === "PERCENTAGE") return { display: `${record.percentageOrCgpa}%`, percentage: Number(record.percentageOrCgpa) };
    if (record.marksType === "CGPA") return { display: "Not Available", percentage: null };

    return { display: "Not Available", percentage: null };
};

// Attach all education marks to candidates
const attachEducationMarks = async (candidateList) => {
    return Promise.all(
        candidateList.map(async candidate => {
            try {
                const response = await api.get(
                    `/candidates/${candidate.id}/details`
                );

                const education = response.data.education;

                const graduation = getGraduationData(education);
                const masters = getMastersData(education);
                const ssc = getEducationMarks(education, "SSC");
                const hsc = getEducationMarks(education, "HSC");
                const diploma = getEducationMarks(education, "DIPLOMA");

                return {
                    ...candidate,
                    graduationMarks: graduation.display,
                    graduationPercentage: graduation.percentage,
                    mastersMarks: masters.display,
                    mastersPercentage: masters.percentage,
                    sscMarks: ssc.display,
                    sscPercentage: ssc.percentage,
                    hscMarks: hsc.display,
                    hscPercentage: hsc.percentage,
                    diplomaMarks: diploma.display,
                    diplomaPercentage: diploma.percentage
                };

            } catch (error) {
                console.error("Education loading failed:", error);

                return {
                    ...candidate,
                    graduationMarks: "Not Available",
                    graduationPercentage: null,
                    mastersMarks: "Not Available",
                    mastersPercentage: null,
                    sscMarks: "Not available",
                    sscPercentage: null,
                    hscMarks: "Not available",
                    hscPercentage: null,
                    diplomaMarks: "Not available",
                    diplomaPercentage: null
                };
            }
        })
    );
};

// Check percentage range
const matchesMarksRange = (marks, range) => {
    if (marks == null) return false;

    switch (range) {
        case "80":
            return marks >= 80 && marks <= 100;
        case "60":
            return marks >= 60 && marks < 80;
        case "40":
            return marks >= 40 && marks < 60;
        case "0":
            return marks >= 0 && marks < 40;
        default:
            return true;
    }
};

function Dashboard() {
    const [candidates, setCandidates] = useState([]);
    const [allCandidates, setAllCandidates] = useState([]);

    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    const [selectedLocation, setSelectedLocation] = useState("");
    const [selectedMatchScore, setSelectedMatchScore] = useState("");
    const [selectedMarks, setSelectedMarks] = useState("");
    const [selectedSscMarks, setSelectedSscMarks] = useState("");
    const [selectedHscMarks, setSelectedHscMarks] = useState("");
    const [selectedDiplomaMarks, setSelectedDiplomaMarks] = useState("");
    const [selectedDomain, setSelectedDomain] = useState("");

    const [filterApplied, setFilterApplied] = useState(false);
    const [downloadingId, setDownloadingId] = useState(null);

    // Load candidates
    useEffect(() => {
        let active = true;

        const fetchCandidates = async () => {
            try {
                const response = await api.get("/candidates");

                const enrichedCandidates =
                    await attachEducationMarks(response.data);

                if (active) {
                    setAllCandidates(enrichedCandidates);
                    setCandidates(enrichedCandidates);
                    setError("");
                }
            } catch (err) {
                if (active) {
                    setError(
                        err.response?.data?.message ||
                        "Unable to load candidates. Check whether the backend is running."
                    );
                }
            } finally {
                if (active) setLoading(false);
            }
        };

        fetchCandidates();

        return () => {
            active = false;
        };
    }, []);

    // Available locations
    const locations = [
        ...new Set(
            allCandidates
                .map(candidate => candidate.location)
                .filter(location => location && location.trim() !== "")
                .map(location => location.split(",")[0].trim())
        )
    ].sort();

    // Available domains
    const domains = [
        ...new Set(
            allCandidates
                .map(candidate => candidate.category)
                .filter(category => category && category.trim() !== "")
        )
    ].sort();

    // Refresh candidates
    const loadCandidates = async () => {
        try {
            setLoading(true);
            setError("");

            const response = await api.get("/candidates");

            const enrichedCandidates =
                await attachEducationMarks(response.data);

            setAllCandidates(enrichedCandidates);
            setCandidates(enrichedCandidates);

            setSelectedLocation("");
            setSelectedMatchScore("");
            setSelectedMarks("");
            setSelectedSscMarks("");
            setSelectedHscMarks("");
            setSelectedDiplomaMarks("");
            setSelectedDomain("");
            setFilterApplied(false);

        } catch (err) {
            setError(
                err.response?.data?.message ||
                "Unable to load candidates."
            );
        } finally {
            setLoading(false);
        }
    };

    // Download original uploaded resume
    const downloadResume = async (candidateId) => {
        try {
            setDownloadingId(candidateId);
            setError("");

            const response = await api.get(
                `/candidates/${candidateId}/resume`,
                { responseType: "blob" }
            );

            const contentType =
                response.headers["content-type"] || "";

            const disposition =
                response.headers["content-disposition"] || "";

            let fileName = `candidate-${candidateId}-resume`;

            const encodedMatch = disposition.match(
                /filename\*=UTF-8''([^;]+)/i
            );

            const normalMatch = disposition.match(
                /filename="?([^";]+)"?/i
            );

            if (encodedMatch) {
                fileName = decodeURIComponent(encodedMatch[1]);
            } else if (normalMatch) {
                fileName = normalMatch[1];
            } else if (contentType.includes("pdf")) {
                fileName += ".pdf";
            } else if (contentType.includes("wordprocessingml")) {
                fileName += ".docx";
            } else if (contentType.includes("msword")) {
                fileName += ".doc";
            } else {
                fileName += ".pdf";
            }

            const blob = new Blob([response.data], {
                type: contentType || "application/octet-stream"
            });

            const downloadUrl = window.URL.createObjectURL(blob);

            const link = document.createElement("a");
            link.href = downloadUrl;
            link.download = fileName;

            document.body.appendChild(link);
            link.click();
            link.remove();

            window.URL.revokeObjectURL(downloadUrl);

        } catch (err) {
            console.error("Resume download failed:", err);
            setError("Unable to download this candidate's resume.");
        } finally {
            setDownloadingId(null);
        }
    };

    // Apply all selected filters
    const applyFilter = () => {
        let filtered = [...allCandidates];

        if (selectedLocation) {
            filtered = filtered.filter(candidate =>
                candidate.location &&
                candidate.location.split(",")[0].trim() === selectedLocation
            );
        }

        if (selectedMatchScore) {
            filtered = filtered.filter(candidate =>
                matchesMarksRange(
                    candidate.matchScore == null
                        ? null
                        : Number(candidate.matchScore),
                    selectedMatchScore
                )
            );
        }

        if (selectedMarks) {
            filtered = filtered.filter(candidate =>
                matchesMarksRange(
                    candidate.graduationPercentage,
                    selectedMarks
                )
            );
        }

        if (selectedSscMarks) {
            filtered = filtered.filter(candidate =>
                matchesMarksRange(
                    candidate.sscPercentage,
                    selectedSscMarks
                )
            );
        }

        if (selectedHscMarks) {
            filtered = filtered.filter(candidate =>
                matchesMarksRange(
                    candidate.hscPercentage,
                    selectedHscMarks
                )
            );
        }

        if (selectedDiplomaMarks) {
            filtered = filtered.filter(candidate =>
                matchesMarksRange(
                    candidate.diplomaPercentage,
                    selectedDiplomaMarks
                )
            );
        }

        if (selectedDomain) {
            filtered = filtered.filter(candidate =>
                candidate.category === selectedDomain
            );
        }

        setCandidates(filtered);
        setFilterApplied(true);
        setError("");
    };

    // Clear filters
    const clearFilters = () => {
        setSelectedLocation("");
        setSelectedMatchScore("");
        setSelectedMarks("");
        setSelectedSscMarks("");
        setSelectedHscMarks("");
        setSelectedDiplomaMarks("");
        setSelectedDomain("");

        setCandidates(allCandidates);
        setFilterApplied(false);
        setError("");
    };

    const totalCandidates = candidates.length;

    const getPrimarySkills = (skills) => {
        if (!skills || skills.length === 0) {
            return "No skills available";
        }

        return skills.slice(0, 5).join(", ");
    };

    return (
        <div className="dashboard-page">

            <div className="dashboard-header">
                <div className="dashboard-brand">
                    <div>
                        <h1>Resume Screening Dashboard</h1>
                    </div>
                </div>

                <div className="dashboard-brand-mark">
                    <img
                        src="/asvora.webp"
                        alt="ASVORA Technologies LLP"
                    />
                </div>

                <div className="dashboard-actions">
                    <span className="quick-actions-label">QUICK ACTIONS</span>
                    <Link to="/upload-resumes" className="navigation-button quick-action-primary">
                        Upload Resumes
                    </Link>
                    <Link to="/batch-history" className="navigation-button">
                        Upload History
                    </Link>
                    <Link to="/top-candidates" className="navigation-button">
                        Top Candidates
                    </Link>
                    <Link to="/analytics" className="navigation-button">
                        Screening Analytics
                    </Link>
                    <button onClick={loadCandidates}>
                        Refresh
                    </button>
                </div>
            </div>

            <div className="dashboard-stats">
                <div className="stat-card">
                    <h3>Total Candidates</h3>
                    <h2>{totalCandidates}</h2>
                </div>
            </div>

            <div className="filter-section">
                <h2>Filter Candidates</h2>

                <div className="filter-controls">

                    <div>
                        <label>Location</label>
                        <select
                            value={selectedLocation}
                            onChange={e => setSelectedLocation(e.target.value)}
                        >
                            <option value="">All Locations</option>
                            {locations.map(location => (
                                <option key={location} value={location}>
                                    {location}
                                </option>
                            ))}
                        </select>
                    </div>

                    <div>
                        <label>Match Score</label>
                        <select
                            value={selectedMatchScore}
                            onChange={e => setSelectedMatchScore(e.target.value)}
                        >
                            <option value="">All Match Scores</option>
                            <option value="80">80–100%</option>
                            <option value="60">60–79%</option>
                            <option value="40">40–59%</option>
                            <option value="0">0–39%</option>
                        </select>
                    </div>

                    <div>
                        <label>Graduation Percentage</label>
                        <select
                            value={selectedMarks}
                            onChange={e => setSelectedMarks(e.target.value)}
                        >
                            <option value="">All Marks (including CGPA)</option>
                            <option value="80">80–100%</option>
                            <option value="60">60–79%</option>
                            <option value="40">40–59%</option>
                            <option value="0">0–39%</option>
                        </select>
                    </div>

                    <div>
                        <label>10th Marks (SSC)</label>
                        <select
                            value={selectedSscMarks}
                            onChange={e => setSelectedSscMarks(e.target.value)}
                        >
                            <option value="">All SSC Marks</option>
                            <option value="80">80–100%</option>
                            <option value="60">60–79%</option>
                            <option value="40">40–59%</option>
                            <option value="0">0–39%</option>
                        </select>
                    </div>

                    <div>
                        <label>12th Marks (HSC)</label>
                        <select
                            value={selectedHscMarks}
                            onChange={e => setSelectedHscMarks(e.target.value)}
                        >
                            <option value="">All HSC Marks</option>
                            <option value="80">80–100%</option>
                            <option value="60">60–79%</option>
                            <option value="40">40–59%</option>
                            <option value="0">0–39%</option>
                        </select>
                    </div>

                    <div>
                        <label>Diploma Marks</label>
                        <select
                            value={selectedDiplomaMarks}
                            onChange={e => setSelectedDiplomaMarks(e.target.value)}
                        >
                            <option value="">All Diploma Marks</option>
                            <option value="80">80–100%</option>
                            <option value="60">60–79%</option>
                            <option value="40">40–59%</option>
                            <option value="0">0–39%</option>
                        </select>
                    </div>

                    <div>
                        <label>Domain</label>
                        <select
                            value={selectedDomain}
                            onChange={e => setSelectedDomain(e.target.value)}
                        >
                            <option value="">All Domains</option>
                            {domains.map(domain => (
                                <option key={domain} value={domain}>
                                    {domain}
                                </option>
                            ))}
                        </select>
                    </div>

                    <button onClick={applyFilter}>
                        Apply Filters
                    </button>

                    <button onClick={clearFilters}>
                        Clear Filters
                    </button>

                </div>

                {filterApplied && (
                    <p>Filters applied successfully.</p>
                )}
            </div>

            {error && (
                <div className="error-message">
                    {error}
                </div>
            )}

            <div className="candidate-section">
                <h2>Candidate List</h2>

                {loading ? (
                    <p>Loading candidates...</p>
                ) : candidates.length === 0 ? (
                    <p>No candidates found.</p>
                ) : (
                    <div className="table-container">
                        <table className="candidate-table">

                            <thead>
                                <tr>
                                    <th>ID</th>
                                    <th>Candidate Name</th>
                                    <th>Email</th>
                                    <th>Location</th>
                                    <th>Domain</th>
                                    <th>10th Marks (SSC)</th>
                                    <th>12th Marks (HSC)</th>
                                    <th>Diploma Marks</th>
                                    <th>Bachelor's Percentage</th>
                                    <th>Master's Percentage</th>
                                    <th>Primary Skills</th>
                                    <th>AI Score</th>
                                    <th>Resume</th>
                                </tr>
                            </thead>

                            <tbody>
                                {candidates.map(candidate => (
                                    <tr key={candidate.id}>
                                        <td>{candidate.id}</td>

                                        <td>
                                            <Link to={`/candidates/${candidate.id}`}>
                                                {candidate.name || "Unnamed"}
                                            </Link>
                                        </td>

                                        <td>{candidate.email || "-"}</td>

                                        <td>
                                            {candidate.location || "Not available"}
                                        </td>

                                        <td>
                                            {candidate.category || "Not Classified"}
                                        </td>

                                        <td>{candidate.sscMarks}</td>

                                        <td>{candidate.hscMarks}</td>

                                        <td>{candidate.diplomaMarks}</td>

                                        <td>{candidate.graduationMarks}</td>
                                        <td>{candidate.mastersMarks}</td>

                                        <td>
                                            {getPrimarySkills(candidate.skills)}
                                        </td>

                                        <td>
                                            {candidate.overallScore != null
                                                ? `${Number(candidate.overallScore).toFixed(2)}%`
                                                : "Not Available"}
                                        </td>

                                        <td>
                                            <button
                                                onClick={() => downloadResume(candidate.id)}
                                                disabled={downloadingId === candidate.id}
                                            >
                                                {downloadingId === candidate.id
                                                    ? "Downloading..."
                                                    : "Download"}
                                            </button>
                                        </td>
                                    </tr>
                                ))}
                            </tbody>

                        </table>
                    </div>
                )}
            </div>
        </div>
    );
}

export default Dashboard;
