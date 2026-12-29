
import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import api from "../api/api";
import "./CandidateDetails.css";

function CandidateDetails() {
    const { id } = useParams();

    const [candidate, setCandidate] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    useEffect(() => {
        const loadCandidate = async () => {
            try {
                setLoading(true);
                setError("");
                const response = await api.get(`/candidates/${id}/details`);
                setCandidate(response.data);
            } catch (err) {
                console.error("Error loading candidate:", err);
                setError("Unable to load candidate details.");
            } finally {
                setLoading(false);
            }
        };

        loadCandidate();
    }, [id]);

    const formatMarks = (edu) => {
        if (edu.percentageOrCgpa == null) return "Not available";
        if (edu.marksType === "PERCENTAGE") return `${edu.percentageOrCgpa}%`;
        if (edu.marksType === "CGPA") return `${edu.percentageOrCgpa} CGPA`;
        return edu.percentageOrCgpa;
    };

    const experienceList = candidate?.experience || [];

    const internships = experienceList.filter(
        exp => exp.experienceType === "INTERNSHIP"
    );

    const fullTimeExperience = experienceList.filter(
        exp => exp.experienceType === "FULL_TIME"
    );

    const apprenticeships = experienceList.filter(
        exp => exp.experienceType === "APPRENTICESHIP"
    );

    const otherExperience = experienceList.filter(
        exp => exp.experienceType === "OTHER" || !exp.experienceType
    );

    const renderExperienceCards = (list) => (
        list.length > 0
            ? list.map((exp, index) => (
                <div className="detail-card" key={index}>
                    <h3>{exp.jobTitle || "Job title not available"}</h3>
                    <p><strong>Company:</strong> {exp.companyName || "Not available"}</p>
                    <p><strong>Duration:</strong> {exp.duration || "Not available"}</p>
                    <p className="description">
                        {exp.description || "No description available."}
                    </p>
                </div>
            ))
            : <p>No records available.</p>
    );

    if (loading) {
        return (
            <div className="details-message">
                Loading candidate details...
            </div>
        );
    }

    if (error || !candidate) {
        return (
            <div className="details-message">
                <p>{error || "Candidate not found."}</p>
                <Link to="/">Back to Dashboard</Link>
            </div>
        );
    }

    return (
        <div className="details-page">

            <Link to="/" className="back-link">
                ← Back to Dashboard
            </Link>

            <div className="candidate-profile-header">
                <div>
                    <h1>{candidate.name || "Name not available"}</h1>
                    <p>{candidate.category || "Category not available"}</p>
                </div>

                <span className="candidate-id">
                    Candidate ID: {candidate.id}
                </span>
            </div>

            {/* PERSONAL INFORMATION */}

            <section className="details-section">
                <h2>Personal Information</h2>

                <div className="details-grid">
                    <div>
                        <strong>Email</strong>
                        <p>{candidate.email || "Not available"}</p>
                    </div>

                    <div>
                        <strong>Phone</strong>
                        <p>{candidate.phone || "Not available"}</p>
                    </div>

                    <div>
                        <strong>Location</strong>
                        <p>{candidate.location || "Not available"}</p>
                    </div>

                    <div>
                        <strong>Category</strong>
                        <p>{candidate.category || "Not available"}</p>
                    </div>

                    <div>
                        <strong>AI Score</strong>
                        <p>
                            {candidate.overallScore != null
                                ? `${Number(candidate.overallScore).toFixed(2)}%`
                                : "Not Available"}
                        </p>
                    </div>

                    <div>
                        <strong>Master's Percentage</strong>
                        <p>
                            {candidate.mastersPercentage != null
                                ? `${candidate.mastersPercentage}%`
                                : "Not Available"}
                        </p>
                    </div>
                </div>
            </section>

            {/* SKILLS */}

            <section className="details-section">
                <h2>Skills ({candidate.skills?.length || 0})</h2>

                <div className="skills-list">
                    {candidate.skills?.length > 0
                        ? candidate.skills.map((skill, index) => (
                            <span className="skill-tag" key={index}>
                                {skill}
                            </span>
                        ))
                        : <p>No skills available.</p>}
                </div>
            </section>

            {/* EDUCATION */}

            <section className="details-section">
                <h2>Education ({candidate.education?.length || 0})</h2>

                <p>
                    <strong>Master's Percentage:</strong>{" "}
                    {candidate.mastersPercentage != null
                        ? `${candidate.mastersPercentage}%`
                        : "Not Available"}
                </p>

                {candidate.education?.length > 0
                    ? candidate.education.map((edu, index) => (
                        <div className="detail-card" key={index}>
                            <h3>{edu.degree || "Degree not available"}</h3>
                            <p><strong>College:</strong> {edu.college || "Not available"}</p>
                            <p><strong>Branch:</strong> {edu.branch || "Not available"}</p>
                            <p><strong>Education Level:</strong> {edu.educationLevel || "Not classified"}</p>
                            <p><strong>Graduation Year:</strong> {edu.graduationYear ?? "Not Available"}</p>
                            <p><strong>Marks / CGPA:</strong> {formatMarks(edu)}</p>
                        </div>
                    ))
                    : <p>No education details available.</p>}
            </section>

            {/* INTERNSHIPS */}

            <section className="details-section">
                <h2>Internships ({internships.length})</h2>
                {renderExperienceCards(internships)}
            </section>

            {/* FULL-TIME EXPERIENCE */}

            <section className="details-section">
                <h2>Full-Time Experience ({fullTimeExperience.length})</h2>
                {renderExperienceCards(fullTimeExperience)}
            </section>

            {/* APPRENTICESHIPS */}

            <section className="details-section">
                <h2>Apprenticeships ({apprenticeships.length})</h2>
                {renderExperienceCards(apprenticeships)}
            </section>

            {/* OTHER EXPERIENCE */}

            <section className="details-section">
                <h2>Other Experience ({otherExperience.length})</h2>
                {renderExperienceCards(otherExperience)}
            </section>

            {/* PROJECTS */}

            <section className="details-section">
                <h2>Projects ({candidate.projects?.length || 0})</h2>

                {candidate.projects?.length > 0
                    ? candidate.projects.map((project, index) => (
                        <div className="detail-card" key={index}>
                            <h3>{project.projectName || "Project name not available"}</h3>

                            <p><strong>Role:</strong> {project.role || "Not available"}</p>

                            <p className="description">
                                {project.description || "No description available."}
                            </p>

                            <strong>Technologies:</strong>

                            <div className="skills-list">
                                {project.technologies?.length > 0
                                    ? project.technologies.map((technology, techIndex) => (
                                        <span className="skill-tag" key={techIndex}>
                                            {technology}
                                        </span>
                                    ))
                                    : <span>Not available</span>}
                            </div>
                        </div>
                    ))
                    : <p>No project details available.</p>}
            </section>

        </div>
    );
}

export default CandidateDetails;
