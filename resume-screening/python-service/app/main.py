
from __future__ import annotations

import io
import re
from pathlib import Path
from typing import Any

import pymupdf as fitz
import numpy as np
import pandas as pd
import pdfplumber
import spacy
from docx import Document
from fastapi import Body, FastAPI, File, Form, HTTPException, Request, UploadFile
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics.pairwise import cosine_similarity

app = FastAPI(title="Local Resume Screening Service", version="1.0.0")

# Load a locally installed spaCy model if present; never download at runtime.
try:
    NLP = spacy.load("en_core_web_sm")
    SPACY_MODEL_LOADED = True
except (OSError, ImportError):
    NLP = spacy.blank("en")
    SPACY_MODEL_LOADED = False

SKILL_ALIASES = {
    "java": ("java", "core java"), "python": ("python",),
    "javascript": ("javascript", "js"), "typescript": ("typescript", "ts"),
    "c": ("c", "ansi c", "c programming"), "c++": ("c++", "cpp"),
    "c#": ("c#", "c sharp"), "go": ("golang", "go language"),
    "rust": ("rust",), "kotlin": ("kotlin",), "scala": ("scala",),
    "swift": ("swift",), "php": ("php",), "ruby": ("ruby",),
    "r": ("r programming", "r language"), "bash": ("bash", "shell scripting"),
    "spring boot": ("spring boot",), "spring": ("spring framework", "spring"),
    "hibernate": ("hibernate",), "jpa": ("jpa",), "django": ("django",),
    "flask": ("flask",), "fastapi": ("fastapi", "fast api"),
    "asp.net": ("asp.net", "asp net"), ".net": (".net", "dotnet"),
    "react": ("react", "react.js", "reactjs"), "angular": ("angular",),
    "vue": ("vue", "vue.js", "vuejs"), "node.js": ("node.js", "nodejs"),
    "express": ("express", "express.js", "expressjs"),
    "html": ("html",), "css": ("css",), "sass": ("sass", "scss"),
    "mysql": ("mysql",), "postgresql": ("postgresql", "postgres"),
    "mongodb": ("mongodb", "mongo db"), "oracle": ("oracle database", "oracle db"),
    "redis": ("redis",), "sqlite": ("sqlite",), "sql": ("sql",),
    "sql server": ("sql server", "microsoft sql server",),
    "dynamodb": ("dynamodb", "dynamo db"), "elasticsearch": ("elasticsearch", "elastic search"),
    "aws": ("aws", "amazon web services"), "azure": ("azure", "microsoft azure"),
    "gcp": ("gcp", "google cloud platform"), "docker": ("docker",),
    "kubernetes": ("kubernetes", "k8s"), "terraform": ("terraform",),
    "linux": ("linux",), "git": ("git",), "github": ("github",),
    "jenkins": ("jenkins",), "github actions": ("github actions",),
    "ci/cd": ("ci/cd", "continuous integration", "continuous delivery"),
    "rest api": ("rest api", "restful api", "rest apis", "restful apis"),
    "graphql": ("graphql",), "microservices": ("microservices", "microservice architecture"),
    "maven": ("maven",), "gradle": ("gradle",), "apache kafka": ("apache kafka", "kafka"),
    "pandas": ("pandas",), "numpy": ("numpy",), "scikit-learn": ("scikit-learn", "scikit learn"),
    "machine learning": ("machine learning", "ml"), "deep learning": ("deep learning",),
    "natural language processing": ("natural language processing", "nlp"),
    "tensorflow": ("tensorflow",), "pytorch": ("pytorch",),
    "power bi": ("power bi", "powerbi"), "tableau": ("tableau",),
    "excel": ("excel", "microsoft excel"), "data analysis": ("data analysis", "data analytics"),
    "data visualization": ("data visualization",), "matplotlib": ("matplotlib",),
    "seaborn": ("seaborn",), "pytest": ("pytest",), "junit": ("junit",),
    "selenium": ("selenium",), "cypress": ("cypress",), "postman": ("postman",),
    "jira": ("jira",), "agile": ("agile", "scrum"),
    "network security": ("network security",), "penetration testing": ("penetration testing",),
    "ethical hacking": ("ethical hacking",), "wireshark": ("wireshark",),
    "powershell": ("powershell", "power shell"),
}

LOCATION_TERMS = (
    "india", "united states", "usa", "united kingdom", "uk", "canada", "australia",
    "mumbai", "bengaluru", "bangalore", "new delhi", "delhi", "pune", "hyderabad",
    "chennai", "kolkata", "ahmedabad", "jaipur", "lucknow", "noida", "gurugram",
    "gurgaon", "kochi", "thiruvananthapuram", "indore", "bhopal", "nagpur", "surat",
    "meerut", "pandharpur", "kolhapur", "mohali", "indapur",
    "vadodara", "chandigarh", "visakhapatnam", "patna", "coimbatore", "mysuru",
    "karnataka", "maharashtra", "telangana", "tamil nadu", "west bengal", "gujarat",
    "rajasthan", "uttar pradesh", "kerala", "california", "new york", "texas", "london",
    "toronto", "vancouver", "sydney", "melbourne", "singapore", "dubai",
)

PHONE_CANDIDATE = re.compile(r"(?<!\w)\+?\d(?:[\d ().-]{6,}\d)(?!\w)")
DATE_RANGE = re.compile(r"\b(?:19|20)\d{2}\s*[-–/to]+\s*(?:19|20)\d{2}\b", re.I)
ACTION_EVIDENCE = re.compile(
    r"\b(?:built|developed|designed|implemented|created|automated|optimized|improved|"
    r"reduced|increased|deployed|analyzed|integrated|delivered|launched|solved)\b", re.I
)
EDUCATION_DEGREE = re.compile(
    r"\b(?:bachelor(?:'s)?|master(?:'s)?|associate(?:'s)?|doctor(?:ate)?|ph\.?d\.?|"
    r"b\.?\s?tech\.?|m\.?\s?tech\.?|b\.?\s?sc\.?|m\.?\s?sc\.?|b\.?\s?com\.?|"
    r"m\.?\s?com\.?|b\.?\s?a\.?|m\.?\s?a\.?|b\.?\s?e\.?|m\.?\s?e\.?|mba|"
    r"diploma|high school|senior secondary|higher secondary|secondary school|"
    r"10th|12th|ssc|hsc|matriculation|matric|intermediate|10\s*\+\s*2|"
    r"class\s*(?:10|12|x|xii)|grade\s*(?:10|12|x|xii))\b", re.I
)
INSTITUTION_WORDS = re.compile(r"\b(?:university|universities|college|institute|school|polytechnic|academy)\b", re.I)
JOB_TITLE_WORDS = re.compile(
    r"\b(?:engineer|developer|programmer|analyst|manager|consultant|intern|designer|"
    r"architect|lead|director|specialist|associate|officer|scientist|administrator|"
    r"technician|researcher|accountant|executive|coordinator|professor|teacher|"
    r"devops|tester|qa|recruiter|sales|marketing)\b", re.I
)
EXPERIENCE_ACTION = re.compile(
    r"\b(?:built|managed|led|oversaw|worked|responsible|created|developed|designed|"
    r"implemented|maintained|supported|collaborated|coordinated|delivered|analyzed|"
    r"automated|optimized|reduced|increased|deployed|integrated|achieved|improved)\b", re.I
)
DATE_PERIOD = re.compile(
    r"\b(?:(?:jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|"
    r"jul(?:y)?|aug(?:ust)?|sep(?:tember)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)\s+)?"
    r"(?:19|20)\d{2}\s*(?:[-–]|\bto\b)\s*(?:(?:jan(?:uary)?|feb(?:ruary)?|"
    r"mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|sep(?:tember)?|"
    r"oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)\s+)?(?:19|20)\d{2}|"
    r"(?:19|20)\d{2}\s*(?:[-–]|\bto\b)\s*(?:present|current|now)", re.I
)

SECTION_NAMES = {
    "education": ("education", "academic", "qualification", "educational background", "academic qualifications"),
    "experience": ("experience", "professional experience", "work experience", "employment", "employment history", "work history", "internship", "internship experience"),
    "projects": ("project", "projects", "personal projects", "academic projects", "project experience", "selected projects"),
    "skills": ("skills", "key skills", "core skills", "technical skills", "technical skills and tools", "skills and technologies", "skills & technologies", "technologies", "technical expertise", "technical proficiencies", "skill set", "technology stack", "technical stack", "programming languages", "core competencies"),
    "profile": ("profile", "professional profile", "about me", "about", "summary", "professional summary", "career summary", "career objective", "objective"),
    "certifications": ("certifications", "certificates", "licenses", "licenses and certifications", "certification"),
    "achievements": ("achievements", "awards", "honors", "honours", "accomplishments"),
}

OTHER_RESUME_HEADERS = {
    "summary", "professional summary", "career summary", "career objective", "objective",
    "profile", "professional profile", "certifications", "certificates", "licenses",
    "achievements", "awards", "publications", "volunteer experience", "interests",
    "references", "personal details", "additional information", "activities",
}


def extract_pdf(data: bytes) -> str:
    pages: list[str] = []
    try:
        with fitz.open(stream=data, filetype="pdf") as pdf:
            pages = [page.get_text("text") for page in pdf]
    except Exception as exc:
        raise ValueError(f"Invalid or unreadable PDF: {exc}") from exc

    text = "\n".join(page for page in pages if page)

    if len(text.strip()) < 30:
        try:
            with pdfplumber.open(io.BytesIO(data)) as pdf:
                alternate = "\n".join(page.extract_text() or "" for page in pdf.pages)
            if len(alternate.strip()) > len(text.strip()):
                text = alternate
        except Exception:
            pass

    return text


def extract_text(filename: str, data: bytes) -> str:
    suffix = Path(filename).suffix.lower()

    if suffix == ".pdf":
        text = extract_pdf(data)

    elif suffix == ".docx":
        try:
            document = Document(io.BytesIO(data))
            chunks = [paragraph.text for paragraph in document.paragraphs]

            for table in document.tables:
                chunks.extend(" ".join(cell.text for cell in row.cells) for row in table.rows)

            text = "\n".join(chunks)

        except Exception as exc:
            raise ValueError(f"Invalid or unreadable DOCX: {exc}") from exc

    else:
        raise ValueError("Only PDF and DOCX resumes are supported by the Python service.")

    text = re.sub(r"[\x00-\x08\x0b\x0c\x0e-\x1f]", " ", text)

    if not text.strip():
        raise ValueError("No readable text found. Scanned PDFs require OCR and are not supported yet.")

    return text[:200_000]


def lines(text: str) -> list[str]:
    return [
        re.sub(r"\s+", " ", line).strip(" •\t-|*")
        for line in text.splitlines()
        if line.strip()
    ]


def section_lines(text: str, section: str) -> list[str]:
    content = lines(text)
    start = None
    section_content: list[str] = []

    for index, line in enumerate(content):
        matched_section, inline_content = _match_section_header(line)

        if matched_section == section:
            start = index + 1

            if inline_content:
                section_content.append(inline_content)

            break

    if start is None:
        return []

    for line in content[start:]:
        matched_section, inline_content = _match_section_header(line)

        if matched_section is not None:
            if (
                    section == "projects"
                    and matched_section == "skills"
                    and re.match(
                r"^(?:technologies?|tech\s*stack|tools|environment)\s*[:|—–-]",
                line,
                re.I
            )
            ):
                section_content.append(line)
                continue

            break

        if _is_other_resume_header(line):
            break

        section_content.append(line)

    return section_content


def _normalize_heading(line: str) -> str:
    value = re.sub(r"^\s*(?:#{1,6}\s*|\d+[.)]\s*)", "", line)
    return re.sub(r"[*_`]", "", value).strip().lower().strip(" :|-–—")


def _match_section_header(line: str) -> tuple[str | None, str | None]:
    value = re.sub(r"^\s*(?:#{1,6}\s*|\d+[.)]\s*)", "", line)
    value = re.sub(r"[*_`]", "", value).strip()
    normalized = value.lower().strip(" :|-–—")

    for section, aliases in SECTION_NAMES.items():
        for alias in sorted(aliases, key=len, reverse=True):
            if normalized == alias:
                return section, None

            match = re.match(
                r"^" + re.escape(alias) + r"\s*(?::|\||—|–|-)\s*(.+)$",
                value,
                re.I
            )

            if match:
                return section, match.group(1).strip()

    return None, None


def _is_other_resume_header(line: str) -> bool:
    normalized = _normalize_heading(line)
    return normalized in OTHER_RESUME_HEADERS


def extract_skills(text: str) -> list[str]:
    explicit_skill_lines = section_lines(text, "skills")
    search_text = "\n".join(explicit_skill_lines) if explicit_skill_lines else text
    normalized = search_text.lower()

    alias_to_skill = {
        alias: skill
        for skill, aliases in SKILL_ALIASES.items()
        for alias in aliases
    }

    found = set()

    for skill, aliases in SKILL_ALIASES.items():
        for alias in aliases:
            pattern = r"(?<![\w+#])" + re.escape(alias) + r"(?![\w+#])"

            if re.search(pattern, normalized):
                found.add(skill)
                break

    ignored_skill_labels = {
        "skills", "technical skills", "programming languages", "languages",
        "frameworks", "frameworks and libraries", "frameworks & libraries", "libraries",
        "databases", "tools", "developer tools",
        "cloud platforms", "operating systems", "technologies", "technology",
        "core competencies", "proficient", "proficiency", "beginner", "intermediate",
        "advanced", "expert", "years of experience", "soft skills",
        "communication", "teamwork", "leadership", "problem solving",
    }

    for line in explicit_skill_lines:
        value = line.split(":", 1)[1] if ":" in line else line
        value = re.sub(r"\([^)]*\)", "", value)

        for token in re.split(r"[,;|•·]+", value):
            candidate = re.sub(r"\s+", " ", token).strip(" .:/\\-").lower()
            words = candidate.split()

            if (
                    candidate in ignored_skill_labels
                    or not 1 <= len(words) <= 4
                    or len(candidate) > 40
                    or not re.search(r"[a-z]", candidate)
                    or re.search(r"\d|@|https?://", candidate)
            ):
                continue

            embedded_aliases = {
                alias for alias in alias_to_skill
                if re.search(
                    r"(?<![\w+#])" + re.escape(alias) + r"(?![\w+#])",
                    candidate
                )
            }

            if len(embedded_aliases) > 1:
                continue

            found.add(alias_to_skill.get(candidate, candidate))

    return sorted(found)


def extract_education(text: str) -> list[dict[str, Any]]:
    education_lines = section_lines(text, "education")

    if not education_lines:
        return []

    groups: list[list[str]] = []
    current: list[str] = []
    has_degree = False

    for line in education_lines:
        if EDUCATION_DEGREE.search(line) and has_degree:
            groups.append(current)
            current = []
            has_degree = False

        current.append(line)
        has_degree = has_degree or bool(EDUCATION_DEGREE.search(line))

    if current:
        groups.append(current)

    result: list[dict[str, Any]] = []

    for group in groups:
        combined = " ".join(group)
        degree_line = next(
            (line for line in group if EDUCATION_DEGREE.search(line)),
            None
        )

        if not degree_line and len(combined) < 8:
            continue

        year_range = DATE_PERIOD.search(combined) or DATE_RANGE.search(combined)
        year_match = re.search(r"\b(19\d{2}|20\d{2})\b", combined)

        range_end_year = (
            re.search(r"(?:19|20)\d{2}$", year_range.group(0))
            if year_range else None
        )

        graduation_year = (
            int(range_end_year.group(0))
            if range_end_year
            else int(year_match.group(1)) if year_match else None
        )

        marks_value, marks_type = _extract_marks(combined)
        education_level = _education_level(combined)

        college_line = next(
            (line for line in group if INSTITUTION_WORDS.search(line)),
            None
        )

        college_match = re.search(
            r"\b((?:[A-Z][\w&.'-]*\s+){0,7}"
            r"(?:University|Universities|College|Institute|School|Polytechnic|Academy)"
            r"(?:\s+of\s+[A-Z][\w&.'-]*){0,5})\b",
            combined,
            re.I
        )

        college = college_line or (
            college_match.group(1).strip() if college_match else None
        )

        degree_source = degree_line or group[0]
        degree = DATE_PERIOD.sub("", degree_source)
        degree = DATE_RANGE.sub("", degree)

        degree = re.sub(
            r"\b\d{1,3}(?:\.\d+)?\s*(?:%|percent|cgpa|gpa)\b",
            "",
            degree,
            flags=re.I
        )

        degree = re.sub(
            r"\b(?:percentage|marks|score|aggregate)\s*[:=-]?\s*"
            r"\d{1,3}(?:\.\d+)?\s*%?",
            "",
            degree,
            flags=re.I
        )

        degree = degree.strip(" ,;|-–—")[:180]

        if college and college in degree:
            degree = degree.replace(college, "").strip(" ,;|-–—")

        branch_match = re.search(
            r"\b(?:major(?:ing)?\s+in|speciali[sz]ation\s+in|"
            r"branch(?:\s+of)?|in)\s+(.+)$",
            degree,
            re.I
        )

        branch = (
            branch_match.group(1).strip(" ,;|-–—")
            if branch_match else None
        )

        if branch:
            branch = re.split(
                r"\s+(?:at|from)\s+",
                branch,
                maxsplit=1,
                flags=re.I
            )[0].strip(" ,;|-–—")

        result.append({
            "degree": degree or degree_source[:180],
            "branch": branch,
            "college": college,
            "educationLevel": education_level,
            "graduationYear": graduation_year,
            "percentageOrCgpa": marks_value,
            "marksType": marks_type,
        })

        if len(result) >= 10:
            break

    return result


def _education_level(value: str) -> str | None:
    normalized = re.sub(r"[^a-z0-9+]+", " ", value.lower())

    if re.search(
            r"\b(?:12th|class 12|grade 12|class xii|grade xii|hsc|"
            r"higher secondary|senior secondary|intermediate|10\s*\+\s*2|plus two|puc)\b",
            normalized
    ):
        return "12TH"

    if re.search(
            r"\b(?:10th|class 10|grade 10|class x|grade x|ssc|"
            r"matriculation|matric|secondary school|sslc)\b",
            normalized
    ):
        return "10TH"

    if re.search(r"\b(?:diploma|polytechnic)\b", normalized):
        return "DIPLOMA"

    if re.search(
            r"\b(?:master(?:s)?|m\s*tech|m\s*sc|m\s*com|m\s*a|"
            r"m\s*e|mba|mca|postgraduate|post graduate|pg)\b",
            normalized
    ):
        return "MASTERS"

    if re.search(
            r"\b(?:bachelor(?:s)?|b\s*tech|b\s*sc|b\s*com|b\s*a|"
            r"b\s*e|bca|bba|undergraduate|graduation|graduate)\b",
            normalized
    ):
        return "BACHELORS"

    if re.search(r"\b(?:doctorate|phd|ph d)\b", normalized):
        return "DOCTORATE"

    return None


def _extract_marks(value: str) -> tuple[float | None, str | None]:
    percentage_patterns = (
        r"(?<![\d.])(\d{1,3}(?:\.\d+)?)\s*(?:%|percent\b)",
        r"\b(?:percentage|percentage marks|aggregate percentage|overall percentage)"
        r"\s*[:=\-]?\s*(\d{1,3}(?:\.\d+)?)\b",
    )

    for pattern in percentage_patterns:
        match = re.search(pattern, value, re.I)

        if match:
            mark = float(match.group(1))

            if 0 <= mark <= 100:
                return mark, "PERCENTAGE"

    cgpa_patterns = (
        r"\b(?:cgpa|gpa)\s*[:=\-]?\s*(\d{1,2}(?:\.\d+)?)\b",
        r"\b(\d{1,2}(?:\.\d+)?)\s*(?:cgpa|gpa)\b",
    )

    for pattern in cgpa_patterns:
        match = re.search(pattern, value, re.I)

        if match:
            return float(match.group(1)), "CGPA"

    return None, None


def extract_experience(text: str) -> list[dict[str, Any]]:
    experience_lines = section_lines(text, "experience")

    groups: list[list[str]] = []
    current: list[str] = []

    for line in experience_lines:
        is_new_header = _looks_like_job_header(line)
        current_has_header = any(_looks_like_job_header(part) for part in current)
        current_has_date = any(
            DATE_PERIOD.search(part) or DATE_RANGE.search(part)
            for part in current
        )

        if current and is_new_header and (current_has_header or current_has_date):
            groups.append(current)
            current = []

        current.append(line)

    if current:
        groups.append(current)

    result: list[dict[str, Any]] = []

    for group in groups:
        combined = " ".join(group)

        if len(combined) < 12:
            continue

        title_line = next(
            (line for line in group if _looks_like_job_header(line)),
            None
        )

        title, company = (
            _split_job_header(title_line)
            if title_line else (None, None)
        )

        if not company:
            labeled_company = next(
                (
                    re.sub(
                        r"^\s*(?:company|employer)\s*[:|-]\s*",
                        "",
                        line,
                        flags=re.I
                    )
                    for line in group
                    if re.match(
                    r"^\s*(?:company|employer)\s*[:|-]",
                    line,
                    re.I
                )
                ),
                None
            )

            company = labeled_company

        if not company:
            company = next(
                (
                    line.strip(" ,;|-–—")
                    for line in group
                    if line != title_line
                       and not (DATE_PERIOD.search(line) or DATE_RANGE.search(line))
                       and not ACTION_EVIDENCE.search(line)
                       and not JOB_TITLE_WORDS.search(line)
                       and not re.search(r"\b(?:company|employer)\s*[:|-]", line, re.I)
                       and len(line) <= 100
                ),
                None
            )

        duration_match = next(
            (
                DATE_PERIOD.search(line) or DATE_RANGE.search(line)
                for line in group
                if DATE_PERIOD.search(line) or DATE_RANGE.search(line)
            ),
            None
        )

        duration = duration_match.group(0) if duration_match else None

        description_lines = [
            line for line in group
            if line != title_line
               and line != company
               and not (duration and line.strip() == duration)
        ]

        description = " ".join(description_lines).strip()[:1500] or None
        kind = "INTERNSHIP" if "intern" in combined.lower() else "FULL_TIME"

        result.append({
            "companyName": company,
            "jobTitle": title,
            "duration": duration,
            "description": description,
            "experienceType": kind
        })

        if len(result) >= 12:
            break

    return result


def _looks_like_job_header(line: str) -> bool:
    if (
            len(line) > 130
            or len(line.split()) > 14
            or EXPERIENCE_ACTION.search(line)
            or line.rstrip().endswith((".", ","))
    ):
        return False

    return bool(
        JOB_TITLE_WORDS.search(line)
        or re.search(r"\bat\s+\w", line, re.I)
    )


def _split_job_header(line: str) -> tuple[str | None, str | None]:
    date_match = DATE_PERIOD.search(line) or DATE_RANGE.search(line)

    header = (
        line[:date_match.start()].strip(" ,;|-–—")
        if date_match else line.strip(" ,;|-–—")
    )

    at_match = re.search(r"\b(?:at|with)\s+(.+)$", header, re.I)

    if at_match:
        company = at_match.group(1).strip(" ,;|-–—")
        return header[:at_match.start()].strip(" ,;|-–—") or None, company or None

    dash_match = re.search(r"\s+[|–—-]\s+", header)

    if dash_match:
        left = header[:dash_match.start()].strip(" ,;|-–—")
        right = header[dash_match.end():].strip(" ,;|-–—")

        if JOB_TITLE_WORDS.search(left):
            return left or None, right or None

        if JOB_TITLE_WORDS.search(right):
            return right or None, left or None

    parts = [
        part.strip(" ,;|-–—")
        for part in re.split(r"\s*[|,]\s*", header)
        if part.strip(" ,;|-–—")
    ]

    title_part = next(
        (part for part in parts if JOB_TITLE_WORDS.search(part)),
        None
    )

    company_part = next(
        (part for part in parts if part != title_part and not JOB_TITLE_WORDS.search(part)),
        None
    )

    return title_part or header or None, company_part


# ============================================================
# UPDATED PROJECT EXTRACTION
# ============================================================

def extract_projects(text: str) -> list[dict[str, Any]]:
    """
    Extract identifiable project titles and their descriptions.
    Avoid treating normal description sentences as project titles.
    """

    project_lines = section_lines(text, "projects")

    result: list[dict[str, Any]] = []
    current: dict[str, Any] | None = None
    seen_titles: dict[str, int] = {}

    for line in project_lines:
        cleaned = line.strip(" •\t-|:*_").strip()

        if not cleaned:
            continue

        if re.fullmatch(
                r"(?:link\s+to\s+)?(?:project|github|github\s+repository|"
                r"live\s+demo|demo|source\s+code)(?:\s*\d+)?",
                cleaned,
                re.I
        ):
            continue

        tech_match = re.match(
            r"^(?:technologies?|tech\s*stack|tools|environment)"
            r"\s*[:|\-]\s*(.+)$",
            cleaned,
            re.I
        )

        if tech_match:
            if current is not None:
                current["_technology_lines"].append(
                    tech_match.group(1).strip()
                )
            continue

        title = _project_title(cleaned)

        if title:
            if current is not None:
                _finalize_project_entry(current, result, seen_titles)

            current = {
                "projectName": title,
                "_description": [],
                "_technology_lines": []
            }

            continue

        if current is not None:
            current["_description"].append(cleaned)

    if current is not None:
        _finalize_project_entry(current, result, seen_titles)

    return result


def _finalize_project_entry(
        entry: dict[str, Any],
        result: list[dict[str, Any]],
        seen_titles: dict[str, int]
) -> None:

    name = entry["projectName"].strip()

    if not name or re.fullmatch(r"project\s*\d*", name, re.I):
        return

    description = " ".join(entry["_description"]).strip()[:2000]
    technology_text = " ".join(entry["_technology_lines"])

    # Prefer explicitly labelled project technologies.
    source_text = technology_text if technology_text else description

    technologies = sorted(set(extract_skills(source_text)))

    title_key = re.sub(r"\W+", " ", name.casefold()).strip()

    if title_key in seen_titles:
        previous = result[seen_titles[title_key]]

        if description:
            previous["description"] = " ".join(
                filter(
                    None,
                    (previous["description"], description)
                )
            )[:2000]

        previous["technologies"] = sorted(
            set(previous["technologies"]) | set(technologies)
        )

        return

    result.append({
        "projectName": name[:160],
        "technologies": technologies,
        "description": description,
        "role": None
    })

    seen_titles[title_key] = len(result) - 1


def _project_title(line: str) -> str | None:
    """Return a project title only when the line looks like a title."""

    original = line.strip(" •\t-|:*_").strip()

    if not original:
        return None

    numbered_title = bool(
        re.match(r"^\s*\d+[.)]\s*", original)
    )

    value = re.sub(
        r"^\s*\d+[.)]\s*",
        "",
        original
    ).strip()

    explicit = re.match(
        r"^project\s*\d*\s*[:.-]\s*(.+)$",
        value,
        re.I
    )

    explicit_title = bool(explicit)

    if explicit:
        value = explicit.group(1).strip()

    if (
            len(value) < 4
            or len(value) > 120
            or len(value.split()) > 14
    ):
        return None

    if (
            ACTION_EVIDENCE.search(value)
            or re.search(r"\d{4}|https?://", value)
            or value.endswith((".", ",", ";", ":"))
    ):
        return None

    if re.search(
            r"\b(?:using|with|for|which|that|where|when|by|through|"
            r"allows|provides|enables|developed|created|implemented|"
            r"designed|built|is|was|were|has|have)\b",
            value,
            re.I
    ):
        return None

    if re.match(
            r"^(?:technologies?|tech\s*stack|tools|description|"
            r"role|responsibilities|environment)\s*[:|-]",
            value,
            re.I
    ):
        return None

    if re.fullmatch(
            r"(?:link\s+to\s+)?(?:project|github|github\s+repository|"
            r"live\s+demo|demo|source\s+code)(?:\s*\d+)?",
            value,
            re.I
    ):
        return None

    if numbered_title or explicit_title:
        return value

    words = re.findall(
        r"[A-Za-z][A-Za-z0-9+#.]*",
        value
    )

    significant_words = [
        word for word in words
        if word.lower() not in {
            "a", "an", "and", "or", "the",
            "to", "of", "for", "in", "on", "with"
        }
    ]

    title_case_words = [
        word for word in significant_words
        if (
                word.isupper()
                or (
                        word[0].isupper()
                        and word[1:].islower()
                )
        )
    ]

    if len(title_case_words) < 2:
        return None

    return value


def extract_contacts(text: str) -> dict[str, str | None]:
    email = re.search(
        r"[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}",
        text,
        re.I
    )

    phone = next(
        (
            match for match in PHONE_CANDIDATE.finditer(text)
            if not DATE_RANGE.search(match.group(0))
        ),
        None
    )

    doc = NLP(text[:20_000])

    person = _extract_header_name(text)

    if not person:
        person = next(
            (
                ent.text for ent in doc.ents
                if ent.label_ == "PERSON" and _is_name_candidate(ent.text)
            ),
            None
        )

    if not person:
        person = next(
            (
                line for line in lines(text)[:8]
                if _is_name_candidate(line)
            ),
            None
        )

    location = _extract_location(text, doc)

    return {
        "name": person,
        "email": email.group(0) if email else None,
        "phone": phone.group(0).strip() if phone else None,
        "location": location
    }


def _is_name_candidate(value: str) -> bool:
    candidate = re.sub(r"\s+", " ", value).strip(" ,:-")
    words = candidate.split()

    if not 1 <= len(words) <= 4 or not re.search(r"[A-Za-z]", candidate):
        return False

    if PHONE_CANDIDATE.search(candidate) or DATE_RANGE.search(candidate):
        return False

    if re.search(r"\d|@|https?://", candidate):
        return False

    if not re.fullmatch(
            r"[A-Za-z][A-Za-z.'’-]*(?:\s+[A-Za-z][A-Za-z.'’-]*){0,3}",
            candidate
    ):
        return False

    return (
            not _is_other_resume_header(candidate)
            and candidate.lower() not in {
                "resume", "curriculum vitae", "professional summary",
                "career objective", "skills", "technical skills",
                "education", "experience", "projects",
            }
    )


def _extract_header_name(text: str) -> str | None:
    for line in text.splitlines()[:8]:
        candidate = re.split(
            r"\s{2,}|[|•]",
            line.strip(),
            maxsplit=1
        )[0]

        candidate = candidate.strip(" ,:-")

        if _is_name_candidate(candidate):
            return candidate

    return None


def _extract_location(text: str, doc: Any) -> str | None:
    header_lines: list[str] = []
    header_end = 0
    nonempty_line_count = 0

    for raw_line in text.splitlines(keepends=True):
        if not raw_line.strip():
            header_end += len(raw_line)
            continue

        if (
                _match_section_header(raw_line)[0] is not None
                or _is_other_resume_header(raw_line)
                or nonempty_line_count >= 20
        ):
            break

        header_lines.append(
            re.sub(r"\s+", " ", raw_line).strip(" •\t-|*")
        )

        header_end += len(raw_line)
        nonempty_line_count += 1

    label_pattern = re.compile(
        r"^(?:current\s+)?(?:location|address|city|based\s+in)\s*[:|-]\s*(.+)$",
        re.I
    )

    for index, line in enumerate(header_lines):
        if re.search(r"\b(?:willing|open)\s+to\s+relocate\b", line, re.I):
            continue

        match = label_pattern.match(line)

        if match:
            cleaned = _clean_location(match.group(1))

            if cleaned:
                return cleaned

        if (
                line.lower().rstrip(":") in {"location", "address", "city"}
                and index + 1 < len(header_lines)
        ):
            cleaned = _clean_location(header_lines[index + 1])

            if cleaned:
                return cleaned

    for line in header_lines:
        if re.search(r"\b(?:willing|open)\s+to\s+relocate\b", line, re.I):
            continue

        for segment in re.split(r"[|•]", line):
            matches = [
                match
                for place in LOCATION_TERMS
                if (
                    match := re.search(
                        r"(?<![\w])" + re.escape(place) + r"(?![\w])",
                        segment,
                        re.I
                    )
                )
            ]

            if not matches:
                continue

            place_match = min(
                matches,
                key=lambda match: (match.start(), -len(match.group(0)))
            )

            place = place_match.group(0)
            prefix = segment[:place_match.start()]

            if re.search(r"\b(?:role|position)\s+in\s+$", prefix, re.I):
                return place

            if JOB_TITLE_WORDS.search(segment) or len(segment.split()) > 10:
                continue

            if not any(character.isalpha() for character in prefix):
                segment = segment[place_match.start():]

            cleaned = _clean_location(segment)

            if cleaned:
                return cleaned

    for entity in getattr(doc, "ents", ()):
        if entity.label_ not in {"GPE", "LOC", "FAC"} or entity.start_char >= header_end:
            continue

        line_start = text.rfind("\n", 0, entity.start_char) + 1
        line_end = text.find("\n", entity.end_char)

        entity_line = text[
            line_start:line_end if line_end >= 0 else len(text)
        ]

        if not re.search(r"\b(?:willing|open)\s+to\s+relocate\b", entity_line, re.I):
            cleaned = _clean_location(entity.text)

            if cleaned:
                return cleaned

    return None


def _clean_location(value: str) -> str | None:
    if not isinstance(value, str):
        return None

    candidate = re.split(r"[|•;]", value, maxsplit=1)[0].strip(" ,:-")

    candidate = re.sub(
        r"[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}",
        "",
        candidate,
        flags=re.I
    )

    phone = PHONE_CANDIDATE.search(candidate)

    if phone:
        candidate = candidate[:phone.start()].strip(" ,:-")

    candidate = re.sub(
        r"(?<!\d)\d{5,6}(?:-\d{4})?\s*$",
        "",
        candidate
    )

    candidate = re.sub(r"\s+", " ", candidate).strip(" ,:-–—")
    candidate = candidate.strip()[:100]

    if len(candidate) < 2 or re.search(r"\d|@|https?://", candidate):
        return None

    return candidate


ALLOWED_DOMAINS = (
    "Data Science",
    "Data Analytics",
    "MERN Stack Developer",
    "Java Full Stack Developer",
    "Python Full Stack Developer",
    "Azure Cloud Developer",
    "AWS Cloud Developer",
)


def extract_profile_text(text: str) -> str:
    return " ".join(section_lines(text, "profile"))


def classify_domain(
        text: str,
        skills: list[str],
        projects: list[dict[str, Any]]
) -> tuple[str | None, list[str]]:

    profile = extract_profile_text(text).lower()

    explicit_patterns = (
        ("Java Full Stack Developer", r"\bjava\s+full[ -]?stack(?:\s+developer)?\b"),
        ("MERN Stack Developer", r"\bmern(?:\s+stack)?(?:\s+developer)?\b"),
        ("Python Full Stack Developer", r"\bpython\s+full[ -]?stack(?:\s+developer)?\b"),
        ("Data Science", r"\bdata\s+scientist|data\s+science\b"),
        ("Data Analytics", r"\bdata\s+analyst|data\s+analytics?\b"),
        ("Azure Cloud Developer", r"\bazure\s+cloud\s+developer\b|\bazure\s+developer\b"),
        ("AWS Cloud Developer", r"\baws\s+cloud\s+developer\b|\baws\s+developer\b"),
    )

    for domain, pattern in explicit_patterns:
        if re.search(pattern, profile, re.I):
            return domain, ["Explicit domain stated in Profile/About Me section."]

    skill_set = {skill.lower() for skill in skills}

    for project in projects:
        skill_set.update(
            str(item).lower()
            for item in project.get("technologies", [])
            if item
        )

    evidence: dict[str, list[str]] = {
        domain: [] for domain in ALLOWED_DOMAINS
    }

    if "aws" in skill_set or "amazon web services" in skill_set:
        evidence["AWS Cloud Developer"].append("AWS cloud technology")

    if "azure" in skill_set or any(
            item.startswith("azure ") for item in skill_set
    ):
        evidence["Azure Cloud Developer"].append("Azure cloud technology")

    if {"mongodb", "express", "node.js", "react"}.issubset(skill_set):
        evidence["MERN Stack Developer"].extend(
            ["MongoDB", "Express", "React", "Node.js"]
        )

    if (
            "java" in skill_set
            and (
            "spring boot" in skill_set
            or "hibernate" in skill_set
            or "jpa" in skill_set
    )
    ):
        evidence["Java Full Stack Developer"].extend(
            ["Java", "Spring Boot/Hibernate/JPA"]
        )

    if (
            "python" in skill_set
            and any(x in skill_set for x in ("django", "fastapi", "flask"))
            and any(
        x in skill_set
        for x in ("react", "angular", "vue", "html", "css", "javascript")
    )
    ):
        evidence["Python Full Stack Developer"].extend(
            ["Python backend framework", "Frontend technology"]
        )

    if (
            "python" in skill_set
            and any(
        x in skill_set
        for x in (
                "machine learning", "deep learning",
                "tensorflow", "pytorch", "scikit-learn"
        )
    )
    ):
        evidence["Data Science"].extend(
            ["Python", "Machine learning/deep learning technology"]
        )

    if (
            ("sql" in skill_set or "mysql" in skill_set or "postgresql" in skill_set)
            and any(
        x in skill_set
        for x in (
                "excel", "power bi", "tableau",
                "data analysis", "data visualization"
        )
    )
    ):
        evidence["Data Analytics"].extend(
            ["SQL/database", "Analytics or visualization tool"]
        )

    ranked = sorted(
        (
            (len(items), domain, items)
            for domain, items in evidence.items()
            if items
        ),
        reverse=True
    )

    if not ranked:
        return None, []

    if len(ranked) > 1 and ranked[0][0] == ranked[1][0]:
        return None, ["Conflicting domain evidence; classification withheld."]

    return ranked[0][1], ranked[0][2]


def extract_certifications(text: str) -> list[str]:
    values = []

    for line in section_lines(text, "certifications"):
        cleaned = line.strip(" •\t-|*")

        if cleaned and not re.fullmatch(
                r"certifications?|certificates?|licenses?",
                cleaned,
                re.I
        ):
            values.append(cleaned[:240])

    return list(dict.fromkeys(values))[:20]


def extract_achievements(text: str) -> list[str]:
    values = []

    for line in section_lines(text, "achievements"):
        cleaned = line.strip(" •\t-|*")

        if cleaned:
            values.append(cleaned[:240])

    return list(dict.fromkeys(values))[:20]


def dimension(
        name: str,
        weight: int,
        score: float | None,
        evidence: list[str]
) -> dict[str, Any]:

    return {
        "dimension": name,
        "weight": weight,
        "score": score,
        "status": "ASSESSED" if score is not None else "INSUFFICIENT_EVIDENCE",
        "reason": evidence[0] if evidence else "Insufficient explicit resume evidence.",
        "evidence": evidence[:5]
    }


def _description_text(value: Any) -> str:
    return value.strip() if isinstance(value, str) else ""


TECHNOLOGY_FRAMEWORK_SKILLS = {
    "spring boot", "spring", "hibernate", "jpa", "django", "flask", "fastapi",
    "asp.net", ".net", "react", "angular", "vue", "node.js", "express", "sass",
    "scikit-learn", "tensorflow", "pytorch", "pandas", "numpy", "power bi", "tableau",
    "matplotlib", "seaborn", "docker", "kubernetes", "terraform", "jenkins",
    "github actions", "apache kafka", "graphql", "microservices",
}

DOMAIN_SKILL_REQUIREMENTS = {
    "Data Science": {"python", "machine learning", "deep learning", "scikit-learn", "tensorflow", "pytorch", "pandas", "numpy", "natural language processing"},
    "Data Analytics": {"sql", "mysql", "postgresql", "excel", "power bi", "tableau", "data analysis", "data visualization", "matplotlib", "seaborn"},
    "MERN Stack Developer": {"mongodb", "express", "react", "node.js"},
    "Java Full Stack Developer": {"java", "spring boot", "spring", "hibernate", "jpa", "react", "angular", "mysql", "postgresql"},
    "Python Full Stack Developer": {"python", "django", "fastapi", "flask", "react", "angular", "vue", "html", "css", "javascript"},
    "Azure Cloud Developer": {"azure", "azure devops", "azure functions", "azure app service", "azure virtual machines", "kubernetes"},
    "AWS Cloud Developer": {"aws", "ec2", "s3", "lambda", "iam", "vpc", "rds", "eks", "cloudformation"},
}


def _academic_percentage(
        education: list[dict[str, Any]]
) -> tuple[float | None, list[str]]:

    values = []
    evidence = []

    for record in education:
        if not isinstance(record, dict) or record.get("marksType") != "PERCENTAGE":
            continue

        value = record.get("percentageOrCgpa")

        if isinstance(value, (int, float)) and 0 <= float(value) <= 100:
            values.append(float(value))
            evidence.append(
                f"{record.get('educationLevel') or 'Education'}: {float(value):g}%"
            )

    if not values:
        return None, []

    return round(sum(values) / len(values), 2), evidence


def evaluate(
        extracted: dict[str, Any],
        primary_domain: str | None = None,
        domain_evidence: list[str] | None = None
) -> dict[str, Any]:

    skills = list(dict.fromkeys(extracted.get("skills") or []))
    projects = extracted.get("projects") or []
    experience = extracted.get("experience") or []
    certifications = extracted.get("certifications") or []
    education = extracted.get("education") or []

    project_skill_set = {
        str(technology).lower()
        for project in projects
        if isinstance(project, dict)
        for technology in project.get("technologies", [])
        if technology
    }

    resume_skill_set = set(skills)
    required_for_domain = DOMAIN_SKILL_REQUIREMENTS.get(primary_domain or "", set())

    relevant_skills = (
        sorted(resume_skill_set & required_for_domain)
        if required_for_domain
        else sorted(resume_skill_set)
    )

    domain_relevant_skills = (
        sorted((resume_skill_set | project_skill_set) & required_for_domain)
        if required_for_domain
        else relevant_skills
    )

    framework_skills = sorted(
        set(relevant_skills) & TECHNOLOGY_FRAMEWORK_SKILLS
    )

    core_skills = sorted(
        set(relevant_skills) - set(framework_skills)
    )

    project_texts = [
        _description_text(project.get("description"))
        for project in projects
        if isinstance(project, dict)
    ]

    experience_texts = [
        _description_text(item.get("description"))
        for item in experience
        if isinstance(item, dict)
    ]

    project_actions = sum(
        bool(ACTION_EVIDENCE.search(value))
        for value in project_texts
    )

    detailed_projects = sum(
        len(value) >= 60
        for value in project_texts
    )

    project_technology_count = len({
        technology
        for project in projects
        if isinstance(project, dict)
        for technology in project.get("technologies", [])
    })

    action_count = len(
        ACTION_EVIDENCE.findall(
            " ".join(project_texts + experience_texts)
        )
    )

    has_measurable_impact = bool(
        re.search(
            r"\b\d+(?:\.\d+)?\s*(?:%|percent|users|customers|ms|seconds|hours)\b",
            " ".join(project_texts + experience_texts),
            re.I
        )
    )

    academic_score, academic_evidence = _academic_percentage(education)

    dimensions = [
        dimension(
            "TECHNICAL_SKILLS",
            20,
            min(85.0, 30.0 + 9.0 * min(len(core_skills), 6))
            if core_skills else None,
            [f"{len(core_skills)} distinct programming, database, or core skills identified"]
            if core_skills else []
        ),

        dimension(
            "TECHNOLOGIES_FRAMEWORKS",
            15,
            min(85.0, 30.0 + 11.0 * min(len(framework_skills), 5))
            if framework_skills else None,
            [f"{len(framework_skills)} distinct frameworks, libraries, or platform technologies identified"]
            if framework_skills else []
        ),

        dimension(
            "PROJECT_QUALITY",
            20,
            min(
                90.0,
                30.0
                + 10.0 * min(len(projects), 3)
                + 7.0 * min(detailed_projects, 3)
                + 4.0 * min(project_technology_count, 5)
            ) if projects else None,
            [
                f"{len(projects)} titled projects; "
                f"{detailed_projects} detailed; "
                f"{project_technology_count} distinct project technologies"
            ] if projects else []
        ),

        dimension(
            "DOMAIN_SPECIALIZATION",
            15,
            min(
                85.0,
                30.0
                + 10.0 * min(len(domain_relevant_skills), 5)
                + (10.0 if domain_evidence else 0.0)
            ) if primary_domain else None,
            (
                    [f"Domain: {primary_domain}"]
                    + [f"Relevant technology: {item}" for item in domain_relevant_skills[:4]]
            ) if primary_domain else []
        ),

        dimension(
            "PROBLEM_SOLVING",
            10,
            min(
                85.0,
                30.0
                + 12.0 * min(action_count, 4)
                + (7.0 if has_measurable_impact else 0.0)
            ) if action_count else None,
            [
                f"{action_count} action statements identified"
                + (" with measurable impact" if has_measurable_impact else "")
            ] if action_count else []
        ),

        dimension(
            "CERTIFICATIONS_LEARNING",
            10,
            min(85.0, 40.0 + 15.0 * min(len(certifications), 3))
            if certifications else None,
            [f"{len(certifications)} certification records extracted"]
            if certifications else []
        ),

        dimension(
            "ACADEMIC_PERFORMANCE",
            10,
            academic_score,
            academic_evidence if academic_evidence else []
        ),
    ]

    assessed = [
        (item["score"], item["weight"])
        for item in dimensions
        if item["score"] is not None
    ]

    assessed_weight = sum(weight for _, weight in assessed)

    overall = (
        round(
            sum(score * weight for score, weight in assessed) / assessed_weight,
            2
        )
        if assessed_weight else None
    )

    confidence = (
        "HIGH" if assessed_weight >= 80
        else "MEDIUM" if assessed_weight >= 50
        else "LOW"
    )

    return {
        "overallScore": overall,
        "evaluationConfidence": confidence,
        "evidenceCoverage": float(assessed_weight),
        "primaryDomain": primary_domain,
        "secondaryDomain": None,
        "otherDomains": [],
        "dimensionScores": dimensions,

        "technicalSkills": [
            {
                "name": skill,
                "level": "BASIC",
                "evidence": "Explicitly identified in resume text."
            }
            for skill in skills
        ],

        "projectsEvaluation": [
            {
                "projectName": project["projectName"],
                "complexity": "Not enough implementation detail to assess.",
                "problemSolved": project["description"] or "Not specified",
                "technologies": project["technologies"],
                "individualContribution": project["role"] or "Not specified",
                "practicalValue": "Not specified in resume.",
                "evaluationReason": (
                    "Rule-based summary of extracted resume text; "
                    "verify against the original resume."
                )
            }
            for project in projects
        ],

        "domainAnalysis": {
            "primaryDomain": primary_domain,
            "secondaryDomain": None,
            "otherDomains": [],
            "supportingEvidence": (domain_evidence or [])[:10]
        },

        "certifications": certifications,
        "achievements": extracted.get("achievements") or [],
        "strengths": (
            [f"{len(skills)} distinct technical skills and technologies identified"]
            if skills else []
        ),
        "improvementAreas": [],
        "missingInformation": [
            item["dimension"].replace("_", " ")
            for item in dimensions
            if item["score"] is None
        ],
        "finalAssessment": (
            "Rule-based screening support only; "
            "verify extracted details and scores manually."
        ),
    }


def build_result(
        text: str,
        job_description: str | None = None
) -> dict[str, Any]:

    contacts = extract_contacts(text)
    skills = extract_skills(text)
    edu = extract_education(text)
    exp = extract_experience(text)
    projects = extract_projects(text)
    certifications = extract_certifications(text)
    achievements = extract_achievements(text)

    extracted = {
        **contacts,
        "skills": skills,
        "education": edu,
        "experience": exp,
        "projects": projects,
        "certifications": certifications,
        "achievements": achievements
    }

    primary_domain, domain_evidence = classify_domain(
        text,
        skills,
        projects
    )

    evaluation = evaluate(
        extracted,
        primary_domain,
        domain_evidence
    )

    result = {
        "success": True,
        **extracted,
        "primaryCategory": primary_domain,
        "matchScore": None,
        "classificationStatus": (
            "COMPLETED" if primary_domain else "NEEDS_REVIEW"
        ),
        "processingStatus": "COMPLETED",
        "overallScore": evaluation["overallScore"],
        "evaluationConfidence": evaluation["evaluationConfidence"],
        "evidenceCoverage": evaluation["evidenceCoverage"],
        "primaryDomain": primary_domain,
        "evaluation": evaluation
    }

    if job_description and job_description.strip():
        result["jobMatch"] = match_text(text, job_description)

    return result


def build_file_result(
        filename: str,
        data: bytes,
        job_description: str | None = None
) -> dict[str, Any]:

    try:
        text = extract_text(filename, data)

    except ValueError as exc:
        return {
            "success": False,
            "processingStatus": "FAILED",
            "processingWarning": str(exc)[:1000]
        }

    return build_result(text, job_description)


def match_text(
        resume_text: str,
        job_description: str
) -> dict[str, Any]:

    if not job_description.strip():
        raise ValueError("Job description cannot be empty.")

    vectorizer = TfidfVectorizer(
        stop_words="english",
        ngram_range=(1, 2),
        max_features=20_000
    )

    matrix = vectorizer.fit_transform([
        resume_text,
        job_description
    ])

    score = float(
        cosine_similarity(matrix[0:1], matrix[1:2])[0, 0]
    )

    resume_terms = set(extract_skills(resume_text))
    required_terms = set(extract_skills(job_description))

    matched = sorted(resume_terms & required_terms)
    missing = sorted(required_terms - resume_terms)

    skill_score = (
        len(matched) / len(required_terms)
        if required_terms else score
    )

    combined = float(
        np.clip((0.7 * score + 0.3 * skill_score) * 100, 0, 100)
    )

    return {
        "matchScore": round(combined, 2),
        "textSimilarity": round(score * 100, 2),
        "matchedSkills": matched,
        "missingSkills": missing,
        "method": (
            "TF-IDF cosine similarity plus explicit skill overlap; "
            "no generative AI."
        ),
        "notice": (
            "This score is decision support, not an employment decision."
        )
    }


# ============================================================
# FASTAPI ENDPOINTS
# ============================================================

@app.get("/health")
def health() -> dict[str, str]:
    return {
        "status": "ok",
        "nlp": (
            "spacy-en_core_web_sm"
            if SPACY_MODEL_LOADED
            else "spacy-blank-plus-regex"
        )
    }


@app.post("/api/resumes/process")
async def process_resume(
        file: UploadFile = File(...),
        job_description: str | None = Form(default=None)
) -> dict[str, Any]:

    filename = file.filename or "resume"
    data = await file.read()

    if len(data) > 15 * 1024 * 1024:
        raise HTTPException(
            status_code=413,
            detail="Resume exceeds 15 MB service limit."
        )

    return build_file_result(filename, data, job_description)


@app.post("/api/resumes/process-text")
async def process_resume_text(
        payload: dict[str, str]
) -> dict[str, Any]:

    text = payload.get("resumeText", "")

    if not text.strip():
        raise HTTPException(
            status_code=422,
            detail="Resume text cannot be empty."
        )

    return build_result(text[:200_000])


@app.post("/api/resumes/process-text-form")
async def process_resume_text_form(
        resume_text: str = Form(...)
) -> dict[str, Any]:

    if not resume_text.strip():
        raise HTTPException(
            status_code=422,
            detail="Resume text cannot be empty."
        )

    return build_result(resume_text[:200_000])


@app.post("/api/resumes/process-text-plain")
async def process_resume_text_plain(
        resume_text: str = Body(..., media_type="text/plain")
) -> dict[str, Any]:

    if not resume_text.strip():
        raise HTTPException(
            status_code=422,
            detail="Resume text cannot be empty."
        )

    return build_result(resume_text[:200_000])


@app.post("/api/resumes/process-file")
async def process_resume_file(
        request: Request,
        filename: str,
        job_description: str | None = None
) -> dict[str, Any]:

    data = await request.body()

    if len(data) > 15 * 1024 * 1024:
        raise HTTPException(
            status_code=413,
            detail="Resume exceeds 15 MB service limit."
        )

    return build_file_result(filename, data, job_description)


@app.post("/api/resumes/extract-file")
async def extract_resume_file(
        request: Request,
        filename: str
) -> dict[str, str]:

    try:
        return {
            "text": extract_text(filename, await request.body())
        }

    except ValueError as exc:
        raise HTTPException(
            status_code=422,
            detail=str(exc)
        ) from exc


@app.post("/api/resumes/extract-text")
async def extract_resume_text(
        file: UploadFile = File(...)
) -> dict[str, str]:

    try:
        return {
            "text": extract_text(
                file.filename or "resume",
                await file.read()
            )
        }

    except ValueError as exc:
        raise HTTPException(
            status_code=422,
            detail=str(exc)
        ) from exc


@app.post("/api/match")
async def match_resume(
        file: UploadFile = File(...),
        job_description: str = Form(...)
) -> dict[str, Any]:

    filename = file.filename or "resume"
    data = await file.read()

    try:
        resume_text = extract_text(filename, data)
        return match_text(resume_text, job_description)

    except ValueError as exc:
        raise HTTPException(
            status_code=422,
            detail=str(exc)
        ) from exc
