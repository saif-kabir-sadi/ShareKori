# ShareKori

A social resource-sharing platform where students and learners share notes and study files via drag-and-drop, earn points for contributing, spend points to unlock others' resources, request needed notes on a social news feed, connect with peers, and stay safe under admin moderation.

## Core Features

- **Drag-and-Drop Resource Sharing**: Upload PDFs, slides, docs, and images with tags, subjects, and point costs.
- **Point Economy**: Earn 50 points at signup and 20 for each resource upload. A successful paid unlock credits the uploader 5 points and gives the buyer lasting access to the resource. Re-downloads are free. Fulfilling a note request includes the upload reward plus any bounty, which the platform credits to the fulfiller without charging the requester.
- **Social News Feed & Connections**: Connect with peers, browse a unified feed of shared resources and note requests, and fulfill requests directly.
- **Role-Based Access (`USER` & `ADMIN`)**: Full admin dashboard to view platform metrics, inspect reports, warn users for vulgar/inappropriate uploads, hide/delete content, and suspend/ban accounts.

## Tech Stack

- **Backend**: Java 21, Spring Boot 4.0.10, Spring Data JPA, Spring Security (JWT), Gradle
- **Frontend**: React (Vite), Tailwind CSS, React Router, Axios
- **Database**: PostgreSQL. The integration suite defaults to H2 and can also run against PostgreSQL.

## Local setup on Windows

Run the setup commands in PowerShell.

### 1. Install the prerequisites

- Install a Java 21 JDK. Set `JAVA_HOME` to the JDK directory and verify with `java -version`. The project includes the Gradle wrapper.
- Install Node.js 22.12 or later with npm. Verify with `node --version` and `npm.cmd --version`. [Vite requirements](https://vite.dev/guide/)
- Install and start PostgreSQL with its command-line tools. PostgreSQL 17.9 was used for verification. Add PostgreSQL's `bin` directory to `PATH` if PowerShell cannot find `psql`. [PostgreSQL Windows installer](https://www.postgresql.org/download/windows/)

### 2. Clone the repository and create the database

```powershell
git clone https://github.com/saif-kabir-sadi/ShareKori.git
Set-Location .\ShareKori
psql -h localhost -U postgres -d postgres
```

At the `psql` prompt, create the application role and set its password when `\password` prompts you. Keep that password for the backend setup.

```sql
CREATE ROLE sharekori LOGIN;
\password sharekori
CREATE DATABASE sharekori_db OWNER sharekori;
\q
```

Use the default PostgreSQL port `5432` for this example. For a server on a different port, pass `-p` to `psql` and use the same port in the JDBC URL. [psql reference](https://www.postgresql.org/docs/17/app-psql.html)

### 3. Start the backend

In the first PowerShell window, set the backend environment in the same session that runs Gradle. Use the application role password from step 2 and choose a separate password for the first admin account.

```powershell
Set-Location .\backend
$env:DB_URL = 'jdbc:postgresql://localhost:5432/sharekori_db'
$env:DB_USERNAME = 'sharekori'
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Database password' -AsSecureString)).Password
$env:SERVER_PORT = '8080'
$env:CORS_ALLOWED_ORIGINS = 'http://localhost:5173'
$env:UPLOAD_DIR = Join-Path (Get-Location).Path 'uploads'

$jwtBytes = [byte[]]::new(48)
$random = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try { $random.GetBytes($jwtBytes) } finally { $random.Dispose() }
$env:JWT_SECRET = [Convert]::ToBase64String($jwtBytes)

$env:ADMIN_USERNAME = 'sharekori_admin'
$env:ADMIN_EMAIL = 'admin@sharekori.local'
$env:ADMIN_FULL_NAME = 'ShareKori Admin'
$env:ADMIN_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Admin password' -AsSecureString)).Password

.\gradlew.bat bootRun
```

The backend creates the upload directory and uses `JPA_DDL_AUTO=update` by default for local development. The upload directory must be writable by the backend process. Keep its contents with the database when backing up or moving an instance. The upload limit is 25 MB per file.

The startup seeder creates the admin on a database with no admin account, provided the configured username and email are available. On an existing database, sign in with the admin already stored there. Changing the seed environment variables only affects future seeding. Keep the chosen admin credentials and the JWT secret available for subsequent runs. Changing the JWT secret invalidates existing sessions.

From another PowerShell window, check that the API is up.

```powershell
(Invoke-RestMethod 'http://localhost:8080/api/health').data.status
```

It should return `UP`.

#### Backend environment reference

| Setting | Local value or purpose |
| --- | --- |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | JDBC URL and credentials for the application role |
| `SERVER_PORT` | `8080` |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173`. Use the exact frontend origin, including the port. |
| `UPLOAD_DIR` | `uploads` under the backend working directory unless an absolute path is provided |
| `JWT_SECRET`, `JWT_EXPIRATION_MS` | Deployment-specific signing secret and token lifetime. The default lifetime is `86400000` ms. |
| `ADMIN_USERNAME`, `ADMIN_EMAIL`, `ADMIN_FULL_NAME`, `ADMIN_PASSWORD` | Identity and password for the first admin |
| `JPA_DDL_AUTO` | `update` for local development |

### 4. Start the frontend

Open a second PowerShell window at the checkout root while the backend is running.

```powershell
Set-Location .\frontend
Copy-Item .env.example .env
npm.cmd ci
npm.cmd run dev -- --strictPort
```

Open [http://localhost:5173](http://localhost:5173). The example `.env` points to `http://localhost:8080/api`. If you change the backend port, update `VITE_API_BASE_URL` in `.env` and restart Vite. If you change the frontend origin, set `CORS_ALLOWED_ORIGINS` in the backend terminal and restart the backend as well.

Sign in with `sharekori_admin` and the admin password chosen in step 3. Open **Admin Dashboard** in the sidebar or visit [http://localhost:5173/admin](http://localhost:5173/admin). The dashboard shows platform totals, recent activity, the reports queue, and the Users and Resources sections. Use **Register** for regular student accounts.

## Demo walkthrough

Use two student accounts and the seeded admin on your local instance.

1. Register student A and share a small UTF-8 `.txt` file with a 15-point cost. Student A should have 70 points after uploading.
2. Register student B, find the file in **Explore Notes**, and unlock it. Student B should have 35 points and can download it again for free. Student A receives a 5-point royalty.
3. As student B, send a connection request from **Connections** → **Discover People**. Accept it as student A, then confirm that the post appears under **My Connections** in the feed.
4. As student A, post a note request with a 15-point bounty. Fulfill it as student B by uploading a file. Student B receives 20 upload points and the 15-point bounty.
5. As student B, report the original resource from the **News Feed**. Sign in as admin, open the pending report under **Reports Queue**, and select **Warn Uploader & Hide Resource**. The file should leave the student feed and search. Sign in as student A and acknowledge the warning.

## Tests and builds

In a PowerShell window at the checkout root, run the backend integration tests on H2 and build the executable JAR.

```powershell
Set-Location .\backend
.\gradlew.bat test bootJar
```

The executable JAR is in `backend/build/libs/`. For the PostgreSQL integration suite, use a separate disposable database. The test profile creates and drops its tables. After creating `sharekori_test` with `CREATE DATABASE sharekori_test OWNER sharekori;`, run the following from `backend` with the application role's password.

```powershell
$env:SHAREKORI_TEST_DB_URL = 'jdbc:postgresql://localhost:5432/sharekori_test'
$env:SHAREKORI_TEST_DB_DRIVER = 'org.postgresql.Driver'
$env:SHAREKORI_TEST_DB_USERNAME = 'sharekori'
$env:SHAREKORI_TEST_DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Test database password' -AsSecureString)).Password
.\gradlew.bat test
```

From the checkout's `frontend` directory, run the frontend checks.

```powershell
npm.cmd run lint
npm.cmd run build
```

Vite writes the production bundle to `frontend/dist/` and uses the API URL configured at build time. See [frontend/README.md](frontend/README.md) for the frontend commands and local build preview.

## Project Structure

```text
ShareKori/
├── backend/          # Spring Boot (Gradle) REST API
├── frontend/         # React (Vite + Tailwind) SPA
└── docs/
    └── ROADMAP.md    # Step-by-step build plan & ordered prompts
```

## Build Roadmap

See [docs/ROADMAP.md](docs/ROADMAP.md) for the complete 9-step build plan, database architecture, Git workflow, and step-by-step prompts.
