# PrintFast — Campus Print Centre Android App & PHP/MySQL API

Android (Java + XML) and PHP/MySQL system for managing campus print requests between **Staff Requesters** and **Print Operators**.

## Hosted API & Test Credentials
- **Hosted API Base URL**: `http://printfastcampus.atwebpages.com/api/`
- **Credentials**: See [requirements.txt](requirements.txt) for the two preconfigured accounts (`staff_requester` and `print_operator`).

## Repository Structure
- `app/` — Android Studio project (Java + XML, Material 3, Retrofit 2, OkHttp, `PdfRenderer` viewer)
- `apk/app-debug.apk` — Installable Android APK
- `backend/api/` — PHP REST API (`auth_login.php`, `list_jobs.php`, `submit_job.php`, `edit_job.php`, `cancel_job.php`, `update_status.php`, `download_pdf.php`, `register_requester.php`, `health.php`, `config.example.php`)
- `backend/database/schema_and_seed.sql` — MySQL schema (`users`, `print_requests`) and preconfigured accounts
- `backend/erd/erd.md` & `backend/erd/erd.svg` — Entity Relationship Diagram (keys, cardinalities, soft-delete rules)
- `backend/uploads/` — Protected PDF upload directory (direct access blocked by `.htaccess`)
- `requirements.txt` — Hosted API URL and test credentials for assessment

## Setup Note
Copy `backend/api/config.example.php` to `backend/api/config.php` and fill in your AwardSpace MySQL credentials before deploying to PHP hosting. (`backend/api/config.php` is excluded from Git to keep database passwords private.)
