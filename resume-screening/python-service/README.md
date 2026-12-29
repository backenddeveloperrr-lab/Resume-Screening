# Local Resume Processing API

This FastAPI service parses PDF/DOCX resumes locally. It does not assign a general candidate score without a job description. When a job description is supplied, it calculates one role-match score from TF-IDF text similarity and explicit skill overlap, with matched and missing skills shown as evidence. It makes no external LLM/API calls and does not access MySQL; Spring Boot remains the persistence owner.

## Run on Windows PowerShell

```powershell
cd python-service
python -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -r requirements.txt
python -m uvicorn app.main:app --host 127.0.0.1 --port 8000
```

Optional: install the spaCy English model locally (`python -m spacy download en_core_web_sm`) to improve name/entity extraction. The service does not download a model at startup and falls back to local regex/line heuristics when it is absent. Scanned-image PDFs are not OCR'd; they are reported as unreadable rather than silently misclassified.

## Endpoints

- `GET /health`
- `POST /api/resumes/process` — multipart `file`, optional `job_description`; response remains compatible with Spring's existing `ResumeProcessingResponse`.
- `POST /api/resumes/process-text` — JSON `{ "resumeText": "..." }`, retained for the existing `/ai/extract-test` backend route.
- `POST /api/resumes/extract-text` — multipart `file`, returns extracted text for the existing resume text test route.
- `POST /api/match` — multipart `file` and required `job_description`; returns TF-IDF/skill match score.

Spring batch processing accepts an optional JSON body on `POST /resumes/process-batch/{batchId}`:

```json
{"jobDescription": "Java developer with Spring Boot and SQL experience"}
```

Without that body, resumes receive a short evidence summary and no overall score. With it, each resume receives a role-specific score that can be used to compare candidates.

The Spring property `python.service.base-url` defaults to `http://localhost:8000`.

