import io
import unittest

import pymupdf
from docx import Document
from fastapi.testclient import TestClient

from app.main import app, build_result, extract_contacts, extract_skills, extract_text, match_text


class ResumeProcessingTests(unittest.TestCase):
    def test_extracts_core_resume_fields_from_text(self):
        text = """Alex Morgan
alex@example.com
Phone: +91 98765 43210
Location: Pune, Maharashtra, India
Skills
Java, Spring Boot, MySQL, Python
Education
BSc Computer Science 2022
Projects
Resume matching platform using Python and scikit-learn
"""
        result = build_result(text)
        self.assertEqual("Alex Morgan", result["name"])
        self.assertEqual("alex@example.com", result["email"])
        self.assertEqual("+91 98765 43210", result["phone"])
        self.assertEqual("Pune, Maharashtra, India", result["location"])
        self.assertIn("java", result["skills"])
        self.assertIn("python", result["skills"])
        self.assertTrue(result["education"])
        self.assertEqual([], result["projects"])
        self.assertEqual(7, len(result["evaluation"]["dimensionScores"]))

    def test_phone_and_graduation_year_are_not_used_as_candidate_name(self):
        contacts = extract_contacts("Phone: +91 98765 43210\nGraduation: 2020 - 2024")
        self.assertIsNone(contacts["name"])
        self.assertEqual("+91 98765 43210", contacts["phone"])
        self.assertIsNone(extract_contacts("Graduation: 2020 - 2024")["phone"])

    def test_location_is_cleaned_from_contact_line(self):
        contacts = extract_contacts("Aarav Deshmukh\nPune, Maharashtra | +91 90000 00001 | aarav@example.com")
        self.assertEqual("Pune, Maharashtra", contacts["location"])

    def test_recognizes_common_skill_aliases(self):
        skills = extract_skills("NodeJS, K8s, PostgreSQL, RESTful APIs, Amazon Web Services, GitHub Actions")
        self.assertEqual(
            {"node.js", "kubernetes", "postgresql", "rest api", "aws", "github", "github actions"},
            set(skills),
        )
        self.assertNotIn("nodejs", skills)
        self.assertNotIn("restful apis", skills)

    def test_keeps_unlisted_skills_from_an_explicit_skills_section(self):
        skills = extract_skills("Skills\nFigma, Jira Service Management, dbt\nEducation\nBSc 2022")
        self.assertIn("figma", skills)
        self.assertIn("jira service management", skills)
        self.assertIn("dbt", skills)

    def test_skills_section_excludes_tools_mentioned_only_in_project_prose(self):
        result = build_result("Skills: Python, SQL\nProjects\nBuilt a React dashboard with Docker")
        self.assertEqual({"python", "sql"}, set(result["skills"]))

    def test_extracts_college_and_branch_from_education_record(self):
        result = build_result(
            "Education\nBachelor of Science in Computer Science, 2017 - 2021\n"
            "State University of Example\nCGPA: 8.4"
        )
        education = result["education"]
        self.assertEqual(1, len(education))
        self.assertEqual("State University of Example", education[0]["college"])
        self.assertEqual("Computer Science", education[0]["branch"])
        self.assertEqual(2021, education[0]["graduationYear"])

    def test_groups_experience_details_and_extracts_employers(self):
        result = build_result(
            "## Work Experience\n"
            "Senior Software Engineer at Acme Inc | Jan 2021 - Dec 2023\n"
            "Built service APIs and improved response time by 30 percent.\n"
            "Data Analyst, Contoso Ltd, 2019 - 2020\n"
            "Analyzed sales data and delivered monthly reports."
        )
        experience = result["experience"]
        self.assertEqual(2, len(experience))
        self.assertEqual("Acme Inc", experience[0]["companyName"])
        self.assertIn("Built service APIs", experience[0]["description"])
        self.assertEqual("Contoso Ltd", experience[1]["companyName"])

    def test_groups_project_bullets_under_two_project_titles(self):
        result = build_result(
            "Projects\n"
            "1. Inventory Tracker\n"
            "Built a stock management tool using Python and MySQL.\n"
            "Reduced manual work by 20 percent.\n"
            "2. Expense Dashboard\n"
            "Developed a React dashboard with SQL reporting.\n"
            "Added interactive charts for monthly spending.\n"
            "Skills\nPython, MySQL, React, SQL"
        )
        projects = result["projects"]
        self.assertEqual(2, len(projects))
        self.assertEqual(["Inventory Tracker", "Expense Dashboard"],
                         [project["projectName"] for project in projects])
        self.assertIn("Reduced manual work", projects[0]["description"])
        self.assertIn("interactive charts", projects[1]["description"])

    def test_real_resume_layout_groups_link_labels_and_wrapped_project_text(self):
        text = """PROJECTS
HealthMind – Agentic AI Quality & Health Assistant
Link to Project
Architected a privacy-first coaching agent using LangGraph and FastAPI, leveraging a local Ollama backbone
paired with Sentence Transformers for semantic memory retrieval. Designed and integrated a modular RAG
pipeline to ground model responses in structured history.
ASTRA – Agentic OSINT & Predictive Anomaly Detection
Link to Project
Developed a robust multi-agent orchestration framework designed to autonomously analyze structured event
streams and open-source intelligence data.
End-to-End Agentic Code Assistant & Search Bot
Link to Project
Engineered a production-ready, multi-node workflow using LangGraph that autonomously evaluates problem
statements to decide between local vector memory and live web search.
EDUCATION
"""
        projects = build_result(text)["projects"]
        self.assertEqual(3, len(projects))
        self.assertEqual(
            [
                "HealthMind – Agentic AI Quality & Health Assistant",
                "ASTRA – Agentic OSINT & Predictive Anomaly Detection",
                "End-to-End Agentic Code Assistant & Search Bot",
            ],
            [project["projectName"] for project in projects],
        )
        self.assertTrue(all("Link to Project" not in project["description"] for project in projects))
        self.assertIn("Sentence Transformers", projects[0]["description"])

    def test_sparse_evidence_does_not_get_a_perfect_score(self):
        result = build_result("Jordan Lee\nJava and Python developer")
        self.assertLess(result["overallScore"], 100)
        self.assertLess(result["evidenceCoverage"], 100)

    def test_education_range_uses_completion_year(self):
        result = build_result("Education\nBachelor of Science 2020 - 2024")
        self.assertEqual(2024, result["education"][0]["graduationYear"])

    def test_job_match_has_score_and_skill_explanations(self):
        result = match_text("Java Spring Boot MySQL", "Java Spring Boot and MySQL engineer")
        self.assertGreater(result["matchScore"], 0)
        self.assertIn("java", result["matchedSkills"])
        self.assertIn("missingSkills", result)

    def test_extracts_docx_text(self):
        document = Document()
        document.add_paragraph("DOCX resume with Python and project experience")
        output = io.BytesIO()
        document.save(output)
        extracted = extract_text("resume.docx", output.getvalue())
        self.assertIn("Python", extracted)

    def test_health_and_text_processing_routes(self):
        client = TestClient(app)
        self.assertEqual(200, client.get("/health").status_code)
        response = client.post("/api/resumes/process-text", json={"resumeText": "Python developer with Java project experience"})
        self.assertEqual(200, response.status_code)
        self.assertTrue(response.json()["success"])
        form_response = client.post("/api/resumes/process-text-form", data={"resume_text": "Python developer with Java project experience"})
        self.assertEqual(200, form_response.status_code)
        self.assertTrue(form_response.json()["success"])
        plain_response = client.post("/api/resumes/process-text-plain", content="Python developer with Java project experience", headers={"Content-Type": "text/plain"})
        self.assertEqual(200, plain_response.status_code)
        self.assertTrue(plain_response.json()["success"])

    def test_pdf_processing_route(self):
        pdf = pymupdf.open()
        page = pdf.new_page()
        page.insert_text((72, 72), "Taylor Engineer\ntaylor@example.com\nJava Spring Boot MySQL")
        data = pdf.tobytes()
        pdf.close()
        client = TestClient(app)
        response = client.post("/api/resumes/process", files={"file": ("resume.pdf", data, "application/pdf")})
        self.assertEqual(200, response.status_code, response.text)
        self.assertEqual("taylor@example.com", response.json()["email"])
        raw_response = client.post("/api/resumes/process-file?filename=resume.pdf", content=data, headers={"Content-Type": "application/pdf"})
        self.assertEqual(200, raw_response.status_code, raw_response.text)
        self.assertEqual("taylor@example.com", raw_response.json()["email"])


    def test_extracts_bachelors_and_masters_percentages_separately(self):
        result = build_result(
            "Education\nB.Tech Computer Science 2020 - 2024\nABC College\n78.5%\n"
            "M.Tech Computer Science 2024 - 2026\nXYZ University\n82%"
        )
        self.assertEqual(["BACHELORS", "MASTERS"],
                         [item["educationLevel"] for item in result["education"]])
        self.assertEqual([78.5, 82.0],
                         [item["percentageOrCgpa"] for item in result["education"]])
        self.assertEqual(["PERCENTAGE", "PERCENTAGE"],
                         [item["marksType"] for item in result["education"]])

    def test_cgpa_and_raw_marks_are_not_misread_as_percentages(self):
        cgpa = build_result("Education\nBachelor of Science 2020 - 2024\nCGPA: 8.4")
        raw = build_result("Education\nBachelor of Science 2020 - 2024\nMarks: 780/1000")
        self.assertEqual((8.4, "CGPA"),
                         (cgpa["education"][0]["percentageOrCgpa"], cgpa["education"][0]["marksType"]))
        self.assertIsNone(raw["education"][0]["percentageOrCgpa"])
        self.assertIsNone(raw["education"][0]["marksType"])

    def test_project_extraction_does_not_create_artificial_projects(self):
        result = build_result(
            "Projects\nBuilt a small application using Python and MySQL.\n"
            "Worked on APIs and database queries.\nSkills\nPython, MySQL"
        )
        self.assertEqual([], result["projects"])

    def test_project_technologies_are_kept_with_their_project(self):
        result = build_result(
            "Projects\n1. Inventory Tracker\nBuilt a stock tool.\n"
            "Technologies: Python, MySQL\n2. Expense Dashboard\n"
            "Created an analytics dashboard.\nTech Stack: React, SQL\n"
            "Skills\nPython, MySQL, React, SQL"
        )
        self.assertEqual(2, len(result["projects"]))
        self.assertEqual({"python", "mysql"}, set(result["projects"][0]["technologies"]))
        self.assertEqual({"react", "sql"}, set(result["projects"][1]["technologies"]))
        self.assertNotIn("Technologies:", result["projects"][0]["description"])

    def test_explicit_profile_domain_wins_over_unrelated_skills(self):
        result = build_result(
            "About Me\nJava Full Stack Developer with cloud exposure.\n"
            "Skills\nJava, Spring Boot, Hibernate, Python, AWS"
        )
        self.assertEqual("Java Full Stack Developer", result["primaryDomain"])

    def test_domain_inference_uses_only_approved_domains(self):
        result = build_result("Profile\nBackend engineer\nSkills\nPython, Machine Learning, TensorFlow")
        self.assertEqual("Data Science", result["primaryDomain"])
        self.assertIn(result["primaryDomain"], {
            "Data Science", "Data Analytics", "MERN Stack Developer",
            "Java Full Stack Developer", "Python Full Stack Developer",
            "Azure Cloud Developer", "AWS Cloud Developer"
        })

    def test_academic_performance_is_an_evaluation_dimension(self):
        result = build_result("Education\nB.Tech Computer Science 2020 - 2024\n78%")
        dimensions = {item["dimension"]: item for item in result["evaluation"]["dimensionScores"]}
        self.assertEqual(78.0, dimensions["ACADEMIC_PERFORMANCE"]["score"])
        self.assertEqual(10, dimensions["ACADEMIC_PERFORMANCE"]["weight"])

    def test_certifications_are_extracted_from_their_section(self):
        result = build_result("Certifications\nAWS Certified Cloud Practitioner\nPython Fundamentals Certificate\nSkills\nPython")
        self.assertEqual(2, len(result["certifications"]))



    def test_all_seven_approved_domains_can_be_inferred(self):
        cases = {
            "Data Science": "Profile\nDeveloper\nSkills\nPython, Machine Learning, TensorFlow",
            "Data Analytics": "Profile\nAnalyst\nSkills\nSQL, Excel, Power BI",
            "MERN Stack Developer": "Profile\nDeveloper\nSkills\nMongoDB, Express, React, Node.js",
            "Java Full Stack Developer": "Profile\nDeveloper\nSkills\nJava, Spring Boot, Hibernate",
            "Python Full Stack Developer": "Profile\nDeveloper\nSkills\nPython, Django, React",
            "Azure Cloud Developer": "Profile\nCloud engineer\nSkills\nAzure, Azure Functions",
            "AWS Cloud Developer": "Profile\nCloud engineer\nSkills\nAWS, S3, EC2",
        }
        for expected, resume_text in cases.items():
            with self.subTest(domain=expected):
                self.assertEqual(expected, build_result(resume_text)["primaryDomain"])



if __name__ == "__main__":
    unittest.main()

