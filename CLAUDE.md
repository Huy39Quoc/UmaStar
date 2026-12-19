# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project overview

UmaStar is a cross-border racehorse transport platform. This repository contains a Next.js frontend in `frontend/` and a Spring Boot REST API in `BE/UmaStar/`. Frontend API configuration defaults to `http://localhost:8080/api/v1`; the backend's API prefix and auth contract are documented in `BE/UmaStar/AUTH_FRONTEND_GUIDE.md`.

## Commands

Run frontend commands from `frontend/` (Node.js >=20.9):

```bash
npm install
npm run dev
npx next typegen
npx tsc --noEmit
npm run lint
npm run build
npm run start
```

There are no dedicated frontend test scripts in `frontend/package.json`; use typecheck, lint, and build for the checks currently defined. `npm run dev` serves the app at `http://localhost:3000`.

Run backend commands from `BE/UmaStar/` (Java 17, Maven wrapper):

```powershell
.\mvnw.cmd spring-boot:run
.\mvnw.cmd test
.\mvnw.cmd -Dtest=UmaStarApplicationTests test
.\mvnw.cmd package
```

The backend expects its environment/database configuration as described by `src/main/resources/application.properties` and its local `.env` setup. Do not use Maven `clean` unless removing/renaming files or changing `pom.xml`; it can invalidate IDE build artifacts. After Java/resource changes, run the documentation generator from this module when present: `java scripts/SyncDocs.java`.

## Architecture

### Frontend (`frontend/`)

Next.js 16 App Router with React 19, Tailwind CSS v4, TypeScript strict mode, Zustand, and Three.js/React Three Fiber. Route groups separate public storytelling (`app/(public)`), authentication (`app/(auth)`), and signed-in operations (`app/(app)`). The public landing is a cinematic 3D fly-through; authenticated screens use an operational shell, role-aware navigation, and shared UI primitives.

Keep boundaries purposeful: pages and route-specific styles live with App Router routes; HTTP concerns belong in `api/`, feature orchestration/fallbacks in `services/`, client state in `stores/`, reusable hooks in `hooks/`, and Three.js scene/rendering utilities in `lib/three/`. API/domain types live in `types/`; component prop interfaces live in `interfaces/`. `const/` includes static and mock data. `styles/tokens.css` is the design-token source mapped by `app/globals.css` into Tailwind theme utilities. See `frontend/README.md` and `frontend/DESIGN.md` for current route and design implementation details.

Frontend data flow: components/pages call service functions; services coordinate the HTTP client/API modules and stores, with optional mock-data fallback controlled by `NEXT_PUBLIC_USE_MOCK=true`. The HTTP client handles auth token refresh coordination and normalizes API errors. API DTO/enums should stay aligned with backend contracts.

### Backend (`BE/UmaStar/`)

Java 17 Spring Boot REST API using Spring MVC, Spring Security/JWT, Spring Data JPA, PostgreSQL, Bean Validation, and springdoc OpenAPI. Source is under `src/main/java/umastar`. The intended flow is controller (DTO boundary) → service (business rules/transactions/authorization) → repository (persistence); mapper converts DTO/entity data. Entities/enums model users and customers, horses, transport orders, trips/stops/assignments, vehicles, regulations, incidents, and related operational records. Shared error handling is in `exception/`; security and application setup are in `security/` and `config/`.

See `BE/UmaStar/AGENTS.md` for backend-specific rules and `AUTH_FRONTEND_GUIDE.md` for auth/API contracts. Do not return JPA entities directly from API endpoints. Use UTC `Instant` for timestamps and LAZY relationships; avoid `@Data` on entities. Configuration is environment-driven through `application.properties` placeholders.

## Repository-specific constraints

- For frontend work, read `frontend/AGENTS.md` and the relevant parts of `frontend/DESIGN.md`. User-facing copy should be natural Vietnamese; do not expose implementation terms. Keep route CSS beside its route and keep Three.js implementation out of React orchestration components.
- Any Vietnam map/globe must show mainland Vietnam plus both Hoàng Sa and Trường Sa. WebGL setup must probe context availability/loss before creating the renderer, and 2D fallback must use a separate canvas.
- After frontend code changes, run `npx tsc --noEmit`, `npm run lint`, and `npm run build` from `frontend/`.
- For backend source/resource changes, follow `BE/UmaStar/AGENTS.md`: run `./mvnw test` (Windows: `mvnw.cmd test`) and `java scripts/SyncDocs.java`; update business/roadmap documentation as applicable.
- There are no `.cursor/rules/`, `.cursorrules`, or `.github/copilot-instructions.md` files in this checkout at initialization.

## Current implementation boundary

The frontend has a working public landing/auth foundation and starter dashboard/profile; the design documentation says role-specific operation routes are still planned/incomplete. Treat the actual code and backend API contracts as authoritative when extending those workflows.
