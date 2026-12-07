# ShareKori — Step-by-Step Build Roadmap & Prompt Playbook

This roadmap breaks **ShareKori** into 9 clean, independently testable steps. Complete one step, verify it works, and commit/push to Git before starting the next.

---

## Architecture Overview

- **Backend (`backend/`)**: Spring Boot 3 (Gradle), Java 17+, Spring Data JPA, Spring Security (Stateless JWT), PostgreSQL
- **Frontend (`frontend/`)**: React + Vite + Tailwind CSS + React Router + Axios
- **Core Entities**:
  - `User` (`USER` / `ADMIN`, points balance, warning count, account status)
  - `Resource` (uploaded files/notes metadata, subject, tags, point cost, download count, status)
  - `ResourceAccess` (tracks unlocked resources per user so re-downloads are free)
  - `PointTransaction` (append-only audit ledger for all point credits/debits)
  - `NoteRequest` (feed posts requesting specific notes with optional bounty points)
  - `Connection` (social friend/add requests: `PENDING`, `ACCEPTED`, `REJECTED`)
  - `Report` & `Warning` (content moderation & admin warning history)

---

## Git Workflow (After Every Step)

```bash
git status
git add .
git commit -m "<commit message for the step>"
git push origin main
```

---

## Step-by-Step Plan & Ready-to-Use Prompts

### Step 1 — Backend Foundation & PostgreSQL Setup
**Goal**: Working Spring Boot Gradle project with PostgreSQL connection, standard API response wrapper, global exception handler, CORS, and health check.

**Prompt to give**:
> Step 1 of ShareKori: Initialize a clean Spring Boot 3 (Gradle) backend inside `d:\Project-uni\ShareKori\backend` using Java 17, Spring Web, Spring Data JPA, Spring Validation, and PostgreSQL driver. Configure `application.yml` with environment-variable placeholders for PostgreSQL (`sharekori_db`) and file upload settings. Create a clean package structure (`config`, `entity`, `repository`, `service`, `controller`, `dto`, `exception`), a generic `ApiResponse<T>` record, a `GlobalExceptionHandler` for validation and custom exceptions, CORS config for `http://localhost:5173`, and a `GET /api/health` endpoint. Keep the codebase simple, clean, and optimized. Verify the Gradle build compiles cleanly.

**Git commit**: `feat(backend): initialize Spring Boot Gradle project with PostgreSQL and core structure`

---

### Step 2 — Auth, Roles (`USER` & `ADMIN`) & Point Ledger
**Goal**: Registration, login, JWT security, role protection, starter bonus points (+50), and seeded admin user.

**Prompt to give**:
> Step 2 of ShareKori: Implement authentication and roles in `backend/`. Add `User` entity (`id`, `username`, `email`, `passwordHash`, `fullName`, `bio`, `role` [USER/ADMIN], `points`, `warningCount`, `status` [ACTIVE/WARNED/SUSPENDED/BANNED], `createdAt`) and `PointTransaction` entity (`id`, `user`, `amount`, `type`, `referenceId`, `description`, `createdAt`) with proper DB indexes. Configure Spring Security with stateless JWT auth, BCrypt password encoding, and `@EnableMethodSecurity`. Build `POST /api/auth/register` (gives +50 signup bonus points recorded in `PointTransaction`), `POST /api/auth/login` (blocks BANNED/SUSPENDED users with clear message), `GET /api/auth/me`, and `GET /api/points/history` (paginated). Seed a default `ADMIN` account on startup if none exists. Use Java record DTOs everywhere.

**Git commit**: `feat(auth): add JWT authentication, USER/ADMIN roles, and point ledger`

---

### Step 3 — Resource Upload, Streaming Download & Atomic Point Economy
**Goal**: Secure file upload/download, point rewards on upload, atomic point deduction to unlock others' notes, and paginated search.

**Prompt to give**:
> Step 3 of ShareKori: Implement resource sharing and the point economy in `backend/`. Create `Resource` and `ResourceAccess` (unique on `user_id, resource_id`) entities with indexes. Build a safe local `FileStorageService` that validates file extensions/MIME types (PDF, DOCX, PPTX, TXT, PNG, JPG, ZIP), enforces max file size, stores files under `uploads/` with UUID filenames (preventing path traversal), and streams downloads via `UrlResource`. Implement:
> - `POST /api/resources` (multipart file + title, description, subject, tags, pointCost) — awards uploader +20 points atomically
> - `GET /api/resources` (paginated, filter by subject/search query, uses `@EntityGraph` to avoid N+1, includes `unlockedByCurrentUser` flag)
> - `GET /api/resources/{id}`
> - `POST /api/resources/{id}/unlock` (atomic `@Transactional` check & deduction so points can never go negative, prevents double charging, awards uploader +5 royalty points, logs `PointTransaction`)
> - `GET /api/resources/{id}/download` (only allowed if uploader, already unlocked, pointCost == 0, or ADMIN)
> - `DELETE /api/resources/{id}` (owner or ADMIN only)

**Git commit**: `feat(resources): implement file upload, streaming download, and atomic point economy`

---

### Step 4 — Social Connections, Note Requests & News Feed API
**Goal**: Social friend/add system, posting note requests, fulfilling requests for bonus points, and a unified paginated News Feed.

**Prompt to give**:
> Step 4 of ShareKori: Add social features and the news feed in `backend/`. Create `Connection` entity (`requester`, `addressee`, `status` [PENDING/ACCEPTED/REJECTED], unique pair constraint) and `NoteRequest` entity (`requester`, `title`, `description`, `subject`, `bountyPoints`, `status` [OPEN/FULFILLED/CLOSED], `createdAt`). Implement:
> - Connections API: send request, accept/reject request, remove connection, list my connections, list pending requests, and user discovery/profile endpoint (`GET /api/users`, `GET /api/users/{id}`).
> - Note Requests API: create a note request, list open requests (paginated), and fulfill a request by uploading a resource (links `fulfilledRequestId`, marks request `FULFILLED`, awards bonus points to fulfiller).
> - Unified News Feed API: `GET /api/feed?scope=all|connections&page=0&size=10` returning a clean paginated feed of active shared resources and open note requests sorted by newest first, avoiding N+1 queries.

**Git commit**: `feat(social): add connections, note request board, and paginated news feed API`

---

### Step 5 — Content Reports, User Warnings & Admin Management APIs
**Goal**: Users can report vulgar/inappropriate notes; admins have full dashboard stats, warning workflow, content removal, and user status control.

**Prompt to give**:
> Step 5 of ShareKori: Add content moderation and admin management APIs in `backend/`. Create `Report` (`reporter`, `resource`, `reason`, `status` [PENDING/REVIEWED/DISMISSED], `createdAt`) and `Warning` (`user`, `admin`, `resource` nullable, `reason`, `severity` [LOW/MEDIUM/HIGH], `acknowledged`, `createdAt`) entities. Implement:
> - User endpoints: `POST /api/resources/{id}/report`, `GET /api/warnings/me`, `PATCH /api/warnings/{id}/acknowledge`.
> - Admin endpoints under `/api/admin/**` secured with `@PreAuthorize("hasRole('ADMIN')")`:
>   - `GET /api/admin/dashboard` (total users, active resources, pending reports, total downloads, recent activity)
>   - `GET /api/admin/users` (paginated + search), `PATCH /api/admin/users/{id}/status` (ACTIVE/SUSPENDED/BANNED), `POST /api/admin/users/{id}/warn` (creates warning, increments `warningCount`, optionally auto-hides offending resource)
>   - `GET /api/admin/resources` (paginated, all statuses), `PATCH /api/admin/resources/{id}/status` (ACTIVE/HIDDEN/DELETED)
>   - `GET /api/admin/reports` (paginated, filter by status), `PATCH /api/admin/reports/{id}` (resolve/dismiss, optional one-click warn uploader + hide resource)

**Git commit**: `feat(admin): add reporting system, warning workflow, and admin moderation APIs`

---

### Step 6 — Frontend Foundation, Auth UI & App Shell
**Goal**: Clean React + Vite + Tailwind app with Axios JWT client, AuthContext, route guards, Login/Register pages, and main layout shell.

**Prompt to give**:
> Step 6 of ShareKori: Initialize a React + Vite + Tailwind CSS frontend inside `d:\Project-uni\ShareKori\frontend` with `react-router-dom`, `axios`, and `lucide-react`. Set up a clean modular structure (`src/api`, `src/context`, `src/components`, `src/pages`). Build:
> - Centralized Axios instance (`VITE_API_BASE_URL` defaulting to `http://localhost:8080/api`) with JWT Authorization interceptor and 401 handling.
> - `AuthContext` storing user profile, role, live point balance, and `refreshUser()` helper.
> - `ProtectedRoute` and `AdminRoute` guards.
> - Clean, modern responsive App Shell (top navbar with live point badge, role badge, logout; sidebar navigation for News Feed, Explore Notes, Share Note, Note Requests, Connections, Point History, and Admin Dashboard for admins) plus a visible Warning Alert Banner if the user has unacknowledged warnings.
> - Login and Register pages with validation and clear error states.

**Git commit**: `feat(frontend): initialize React Tailwind app with auth flow and app shell`

---

### Step 7 — Drag-and-Drop Resource Upload, Explore & Point Unlock UI
**Goal**: Smooth drag-and-drop file sharing, resource discovery with search/filters, point unlocking, file download, and point ledger history.

**Prompt to give**:
> Step 7 of ShareKori: Build the Resource Sharing & Point Economy UI in `frontend/`. Create:
> - A reusable `DragDropUploader` component supporting drag-and-drop and click-to-browse, drag-over visual feedback, file type/size validation, selected file preview, and real Axios upload progress bar.
> - `ShareResourcePage` using `DragDropUploader` with title, description, subject, tags, and point cost fields (shows "+20 pts earned!" toast/confirmation and refreshes point balance).
> - `ExploreResourcesPage` with debounced search, subject filter, pagination, resource cards showing uploader, subject, file type/size, point cost, download count, and Locked vs Unlocked badge.
> - Unlock & Download flow: clicking Unlock confirms point deduction, calls unlock API, updates live points immediately, and triggers secure blob file download.
> - `PointHistoryPage` displaying the user's transaction history (+ green / - red) cleanly.

**Git commit**: `feat(frontend): add drag-and-drop upload, resource explorer, and point unlock UI`

---

### Step 8 — Social News Feed, Note Requests & Connections UI
**Goal**: Unified social feed, posting & fulfilling note requests, connecting with peers, and reporting inappropriate notes.

**Prompt to give**:
> Step 8 of ShareKori: Build the Social News Feed, Note Requests, and Connections UI in `frontend/`. Create:
> - `FeedPage` (home page) with `All` vs `My Connections` toggle, displaying both newly shared resources and open note requests in clean social cards, with quick actions (Unlock/Download, Report, or "Fulfill Request" which opens the drag-and-drop upload modal linked to that request).
> - `NoteRequestsPage` to browse open/fulfilled requests and post a new note request.
> - `ConnectionsPage` with tabs for My Connections, Pending Requests (Accept/Reject), and Discover People (search users + Add Connection button), plus a clean `UserProfilePage` showing a user's bio and shared notes.
> - Reusable `ReportModal` allowing users to report vulgar/inappropriate resources with a reason.

**Git commit**: `feat(frontend): build social news feed, note request board, and connections UI`

---

### Step 9 — Admin Dashboard UI & Final Polish
**Goal**: Full admin moderation console, warning acknowledgment modal, end-to-end verification, and production-ready README.

**Prompt to give**:
> Step 9 of ShareKori: Build the Admin Dashboard UI in `frontend/` and do a final optimization & verification pass. Create `AdminDashboardPage` (accessible only to `ADMIN`) with:
> - Overview KPI cards (Total Users, Total Resources, Pending Reports, Total Downloads).
> - Reports Queue tab: review reported resources with one-click "Warn Uploader & Hide Resource" or "Dismiss" actions.
> - Users Management tab: search users, see points, warning count, and status; actions to Warn (modal with reason + severity), Suspend, Ban, or Reactivate.
> - Resources Management tab: inspect all resources and Hide/Restore/Delete inappropriate ones.
> - Ensure warned users see a clear Warning Banner/Modal where they can read the admin's warning reason and click "Acknowledge".
> Finally, verify backend build and frontend production build (`npm run build`), check for any console warnings or broken links, and update `README.md` with exact setup & run instructions.

**Git commit**: `feat(admin-ui): build admin moderation dashboard and complete final polish`
