
import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import api from "../api/api";
import "./TopCandidates.css";

function TopCandidates() {
    const [overallCandidates, setOverallCandidates] = useState([]);
    const [categoryCandidates, setCategoryCandidates] = useState([]);
    const [categories, setCategories] = useState([]);
    const [selectedCategory, setSelectedCategory] = useState("");

    const [loadingOverall, setLoadingOverall] = useState(true);
    const [loadingCategory, setLoadingCategory] = useState(false);
    const [error, setError] = useState("");

    // Fetch category-wise candidates
    const fetchCategoryCandidates = async (category) => {
        if (!category) return;

        try {
            setLoadingCategory(true);
            setError("");

            const response = await api.get(
                "/candidates/top/category",
                {
                    params: {
                        category: category,
                        limit: 5
                    }
                }
            );

            setCategoryCandidates(response.data);
        } catch (err) {
            console.error("Category error:", err);
            setError("Unable to load category-wise candidates.");
            setCategoryCandidates([]);
        } finally {
            setLoadingCategory(false);
        }
    };

    // Load initial data
    useEffect(() => {
        const loadInitialData = async () => {
            try {
                setError("");

                const [topResponse, candidateResponse] = await Promise.all([
                    api.get("/candidates/top", {
                        params: { limit: 5 }
                    }),
                    api.get("/candidates")
                ]);

                setOverallCandidates(topResponse.data);

                const uniqueCategories = [
                    ...new Set(
                        candidateResponse.data
                            .map(candidate => candidate.category)
                            .filter(category => category)
                    )
                ].sort();

                setCategories(uniqueCategories);

                if (uniqueCategories.length > 0) {
                    const firstCategory = uniqueCategories[0];

                    setSelectedCategory(firstCategory);

                    const categoryResponse = await api.get(
                        "/candidates/top/category",
                        {
                            params: {
                                category: firstCategory,
                                limit: 5
                            }
                        }
                    );

                    setCategoryCandidates(categoryResponse.data);
                }

            } catch (err) {
                console.error("Initial loading error:", err);
                setError("Unable to load top candidates. Check the backend.");
            } finally {
                setLoadingOverall(false);
            }
        };

        loadInitialData();
    }, []);

    // Handle category selection
    const handleCategoryChange = (event) => {
        const category = event.target.value;

        setSelectedCategory(category);
        fetchCategoryCandidates(category);
    };

    // Display candidate table
    const renderCandidateTable = (candidates) => {
        if (!candidates || candidates.length === 0) {
            return <p>No classified candidates available.</p>;
        }

        return (
            <div className="table-container">
                <table className="candidate-table">
                    <thead>
                        <tr>
                            <th>Rank</th>
                            <th>Candidate Name</th>
                            <th>Email</th>
                            <th>Category</th>
                            <th>Primary Skills</th>
                            <th>AI Score</th>
                            <th>Match Score</th>
                        </tr>
                    </thead>

                    <tbody>
                        {candidates.map((candidate, index) => (
                            <tr key={candidate.id}>
                                <td>#{index + 1}</td>
                                <td>{candidate.name || "Unnamed"}</td>
                                <td>{candidate.email || "-"}</td>
                                <td>{candidate.category || "-"}</td>

                                <td>
                                    {candidate.skills?.length > 0
                                        ? candidate.skills.slice(0, 5).join(", ")
                                        : "No skills available"}
                                </td>

                                <td>
                                    {candidate.overallScore != null
                                        ? `${Number(candidate.overallScore).toFixed(2)}%`
                                        : "Not Available"}
                                </td>
                                <td>
                                    {candidate.matchScore != null
                                        ? `${candidate.matchScore}%`
                                        : "Not Available"}
                                </td>
                            </tr>
                        ))}
                    </tbody>
                </table>
            </div>
        );
    };

    return (
        <div className="dashboard-page">

            <div className="dashboard-header">
                <div>
                    <h1>Top Candidates</h1>
                </div>

                <Link to="/" className="back-link">
                    ← Back to Home
                </Link>
            </div>

            {error && (
                <div className="error-message">
                    {error}
                </div>
            )}

            {/* Overall Top Candidates */}
            <section className="candidate-section">

                <h2>Overall Top 5 Candidates</h2>

                {loadingOverall ? (
                    <p>Loading overall top candidates...</p>
                ) : (
                    renderCandidateTable(overallCandidates)
                )}

            </section>

            {/* Category-wise Top Candidates */}
            <section className="candidate-section">

                <h2>Category-wise Top 5 Candidates</h2>

                <div className="category-filter">

                    <label htmlFor="categorySelect">
                        Select Candidate Category
                    </label>

                    <select
                        id="categorySelect"
                        value={selectedCategory}
                        onChange={handleCategoryChange}
                    >
                        <option value="">Select Category</option>

                        {categories.map(category => (
                            <option key={category} value={category}>
                                {category}
                            </option>
                        ))}
                    </select>

                </div>

                {loadingCategory ? (
                    <p>Loading category-wise candidates...</p>
                ) : (
                    renderCandidateTable(categoryCandidates)
                )}

            </section>

        </div>
    );
}

export default TopCandidates;
