
import { BrowserRouter, Routes, Route } from "react-router-dom";

import Dashboard from "./pages/Dashboard";
import CandidateDetails from "./pages/CandidateDetails";
import TopCandidates from "./pages/TopCandidates";
import UploadResumes from "./pages/UploadResumes";
import BatchHistory from "./pages/BatchHistory";
import BatchDetails from "./pages/BatchDetails";
import Analytics from "./pages/Analytics";
import AppLayout from "./components/AppLayout";
import "./App.css";

function App() {
    return (
        <BrowserRouter>
            <AppLayout>
                <Routes>
                    <Route path="/" element={<Dashboard />} />
                    <Route path="/candidates/:id" element={<CandidateDetails />} />
                    <Route path="/batches/:id" element={<BatchDetails />} />
                    <Route path="/top-candidates" element={<TopCandidates />} />
                    <Route path="/analytics" element={<Analytics />} />
                    <Route path="/upload-resumes" element={<UploadResumes />} />
                    <Route path="/batch-history" element={<BatchHistory />} />
                </Routes>
            </AppLayout>
        </BrowserRouter>
    );
}

export default App;
