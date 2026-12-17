# PawCare Clinic

Internal pet boarding management app built with Java 17 / Spring Boot 3 / MySQL 8 and React + Vite.

## Requirements
- Java 17 or newer
- Gradle (or use the included Gradle wrapper)
- MySQL 8
- Node.js 18 or newer

## Setup
1. Create a local `.env` from `.env.example` and set your own MySQL credentials. Never commit `.env`.
2. From this directory, import `database/init.sql` into MySQL. It resets `pawcare_db` and inserts the 9 exam fixtures.
3. Run backend from `backend/`: `./gradlew bootRun` (Windows: `gradlew.bat bootRun`). The config imports `../.env` when present.
4. In another terminal, run frontend from `frontend/`: `npm install` then `npm run dev`.
5. Open `http://localhost:5173`; backend health endpoint is `http://localhost:8080/api/health`.

Default business date: `PAWCARE_TODAY=2026-12-20`. Change it only through the environment when explicitly testing another business date; do not change the required default.

## API overview
- `GET /api/stays?name=&status=`
- `POST /api/stays`
- `DELETE /api/stays/{id}`
- `PUT /api/stays/{id}/reschedule` with `{ "newDate": "YYYY-MM-DD" }`
- `GET /api/stays/{id}/history`
- `POST /api/stays/{id}/complete` with optional `{ "loyaltyCode": "PAW10" }`
- `GET /api/stays/report?date=YYYY-MM-DD`

See `docs/requirements.md` and `submission.md` for rules, edge cases and the agent diff review.
