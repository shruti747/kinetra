# KINETRA AI Fitness Intelligence (`ai-service`)

Internal FastAPI + Gemini AI microservice for analyzing real authenticated KINETRA user fitness telemetry.

## Windows Setup (PowerShell)

```powershell
cd C:\Users\sabs7\AndroidStudioProjects\kinetra\ai-service
py -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install --upgrade pip
pip install -r requirements.txt
Copy-Item .env.example .env
```

Edit `.env` and configure:
- `GEMINI_API_KEY`: Your Gemini API key from Google AI Studio (NOT your Google OAuth Client ID).
- `GEMINI_MODEL`: Default `gemini-2.5-flash`.
- `AI_SERVICE_INTERNAL_TOKEN`: Shared secret matching `AI_SERVICE_INTERNAL_TOKEN` in `kinetra-backend/.env` or `config/secrets.local.php`.

## Run Locally (Internal Only)

```powershell
uvicorn app.main:app --host 127.0.0.1 --port 8001
```

Verify health:

```powershell
Invoke-RestMethod http://127.0.0.1:8001/health
```

## Run Automated Tests

```powershell
pytest -v
```
