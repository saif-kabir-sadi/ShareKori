# ShareKori frontend

Start PostgreSQL and the backend using the [root setup guide](../README.md#local-setup-on-windows). The frontend uses Node.js 22.12 or later with npm.

From the `frontend` directory in PowerShell:

```powershell
Copy-Item .env.example .env
npm.cmd ci
npm.cmd run dev -- --strictPort
```

Open [http://localhost:5173](http://localhost:5173). `.env.example` sets `VITE_API_BASE_URL=http://localhost:8080/api`. Set a different API URL in `.env` before starting Vite or building. The frontend origin must appear in the backend's `CORS_ALLOWED_ORIGINS` setting.

Run checks and build the static bundle:

```powershell
npm.cmd run lint
npm.cmd run build
```

To check the built bundle locally, stop the development server and run `npm.cmd run preview -- --port 5173 --strictPort`. The preview uses the same origin and API URL baked into `dist/`. For a static deployment, serve `dist/` and configure a fallback to `index.html` for app routes such as `/admin`.

See the [demo walkthrough](../README.md#demo-walkthrough) for the student and admin flows.
