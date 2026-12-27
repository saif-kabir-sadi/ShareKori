# ShareKori

A social resource-sharing platform where students and learners share notes and study files via drag-and-drop, earn points for contributing, spend points to unlock others' resources, request needed notes on a social news feed, connect with peers, and stay safe under admin moderation.

## Core Features

- **Drag-and-Drop Resource Sharing**: Upload PDFs, slides, docs, and images with tags, subjects, and point costs.
- **Point Economy**: Earn 50 points at signup and 20 for each resource upload. A successful paid unlock credits the uploader 5 points and gives the buyer lasting access to the resource. Re-downloads are free. Fulfilling a note request includes the upload reward plus any bounty, which the platform credits to the fulfiller without charging the requester.
- **Social News Feed & Connections**: Connect with peers, browse a unified feed of shared resources and note requests, and fulfill requests directly.
- **Role-Based Access (`USER` & `ADMIN`)**: Full admin dashboard to view platform metrics, inspect reports, warn users for vulgar/inappropriate uploads, hide/delete content, and suspend/ban accounts.

## Tech Stack

- **Backend**: Spring Boot 3 (Gradle), Spring Data JPA, Spring Security (JWT), PostgreSQL
- **Frontend**: React (Vite), Tailwind CSS, React Router, Axios
- **Database**: PostgreSQL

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
