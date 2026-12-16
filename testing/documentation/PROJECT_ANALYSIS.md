# KINETRA – Project Analysis

## 1. Workspace Structure
- **Android Application**: `C:\Users\sabs7\AndroidStudioProjects\kinetra\app`
  - Package / Application ID: `com.kinetra.app`
  - Main Activity: `com.kinetra.app.MainActivity`
  - SDK Config: `compileSdk = 34`, `minSdk = 24`, `targetSdk = 34`, JVM 17
  - Stack: Kotlin, Jetpack Compose, Retrofit2, OkHttp3, MapLibre Native, AndroidX Health Connect, FusedLocationProviderClient, BLE GATT
- **Web Application**: `C:\Users\sabs7\AndroidStudioProjects\kinetra\web-app`
  - Stack: React 18+, TypeScript, Vite 6.4.6, Tailwind CSS, Axios, Lucide React
  - Routes: `/welcome`, `/signin`, `/signup`, `/forgot-password`, `/`, `/track`, `/routes`, `/routes/:routeId`, `/history`, `/goals`, `/achievements`, `/ai-coach`, `/devices`, `/community`, `/community/clubs/:clubId`, `/community/challenges`, `/events`, `/events/:eventId`, `/organizer`, `/profile`, `/profile/edit`, `/notifications`, `/settings`, `/help`
- **PHP Backend**: `C:\Users\sabs7\AndroidStudioProjects\kinetra-backend` (mirrored to `C:\xampp\htdocs\kinetra-backend`)
  - Stack: PHP 8.5+ (PDO), Apache 2.4 (XAMPP), MySQL / MariaDB 10.11
- **Local Python AI Service**: `C:\Users\sabs7\AndroidStudioProjects\kinetra\ai-service`
  - Stack: Python 3.14, FastAPI, Pydantic, Uvicorn, NumPy, Pandas, Scikit-learn (`LinearRegression`, `IsolationForest`), Pytest (zero external LLM/Gemini keys required)
- **Database**: `kinetra_db` (30 tables in MariaDB 10.11.16)
