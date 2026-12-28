# UmaStar — DESIGN.md

> Midnight Equestrian Luxury · Cinematic 3D Camera Fly-through · Modern Logistics SaaS
> Synchronized with `frontend/` implementation (`Next.js 16.4.6` · `Tailwind CSS v4` · `Three.js`). See also [AGENTS.md](./AGENTS.md).

## 1. Creative direction

UmaStar is a cross-border racehorse transport platform. Its visual identity should feel like a premium equestrian brand and its authenticated product should behave like dependable logistics software.

**Source of truth for UI:** the team's Figma file (`KZYnel5MBMEK6j1ijsvDh2`), role pages. When this document and Figma disagree, Figma wins and this document is updated.

**Design thesis:** The public website tells a cinematic story of care, precision and movement across borders. The application turns that promise into clear, efficient workflows. Keep these two experiences distinct but recognizable as one brand.

- Brand attributes: refined, confident, protective, international, precise.
- Visual language: midnight blue, champagne silver, ivory, editorial typography, controlled lighting, generous whitespace, realistic materials.
- Signature motif: thin orbital arcs and route lines, used as quiet visual accents rather than decoration everywhere.
- Copywriting language: natural **Vietnamese** across both the public landing page and authenticated UI; keep the English tagline **Beyond borders. With care.** only on hero/brand touchpoints where explicitly retained.
- Never use generic neon cyberpunk, excessive gold, gaming-style HUDs, translucent effects outside the app shell described in §7.2, or animation on every component; never expose internal developer jargon (`JWT`, `Zustand`, `Mock`, `Three.js`) in public or user-facing UI.
- Do not claim certifications, unverified customer counts, live GPS telemetry, or guarantees without verified data.

## 2. Design tokens

### 2.1 Brand palette

| Name | HEX | Use |
| --- | --- | --- |
| Obsidian Night | `#080D16` | Cinematic backgrounds, video transitions |
| Midnight Navy | `#101828` | Primary brand, sidebar, primary actions |
| Steel Blue | `#24354B` | Secondary surfaces, depth, map panels |
| Champagne Silver | `#C9B79C` | Brand highlight, route arcs, CTA on dark |
| Pearl Ivory | `#F4F1EB` | Editorial backgrounds, light app canvas |
| Porcelain | `#FFFFFF` | Light cards, forms and tables |

Champagne is a muted warm metallic accent, not yellow gold. In operational UI, use it sparingly. It is not an appropriate text color on white. Use dark text on champagne fills.

### 2.2 Semantic theme tokens and implementation contract

The canonical implementation source is `frontend/styles/tokens.css`, mapped to Tailwind CSS v4 utilities via `@theme inline` in `frontend/app/globals.css`. Define brand primitives once and derive semantic aliases from them. Keep visual changes aligned with these approved tokens; any drift must be deliberate and documented here.

| Primitive | Approved value |
| --- | --- |
| `--uma-obsidian` | `#080D16` |
| `--uma-midnight` | `#101828` |
| `--uma-steel` | `#24354B` |
| `--uma-champagne` | `#C9B79C` |
| `--uma-ivory` | `#F4F1EB` |
| `--uma-white` | `#FFFFFF` |

| Semantic token | Light (default app) | Dark / cinematic (public site) |
| --- | --- | --- |
| `--background` | `var(--uma-ivory)` | `var(--uma-obsidian)` |
| `--foreground` | `var(--uma-midnight)` | `var(--uma-ivory)` |
| `--card` | `var(--uma-white)` | `var(--uma-midnight)` |
| `--card-foreground` | `var(--uma-midnight)` | `var(--uma-ivory)` |
| `--muted` | `#e8e4dd` | `var(--uma-steel)` |
| `--muted-foreground` | `#526174` | `#a8b5c7` |
| `--border` | `#c9c4bb` | `#344359` |
| `--border-subtle` | `#d8d4cd` | `#24354b` |
| `--input` | `#c9c4bb` | `#344359` |
| `--primary` | `var(--uma-midnight)` | `var(--uma-champagne)` |
| `--primary-foreground` | `var(--uma-ivory)` | `var(--uma-obsidian)` |
| `--secondary` | `var(--uma-steel)` | `var(--uma-steel)` |
| `--secondary-foreground` | `var(--uma-white)` | `var(--uma-white)` |
| `--accent` | `var(--uma-champagne)` | `var(--uma-champagne)` |
| `--accent-foreground` | `var(--uma-obsidian)` | `var(--uma-obsidian)` |
| `--accent-text` | `#806b50` | `var(--uma-champagne)` |
| `--destructive` | `#8c2f2f` | `#fca5a5` |
| `--ring` | `var(--uma-steel)` | `var(--uma-champagne)` |
| `--sidebar` | `rgb(244 241 235 / 55%)` | `var(--uma-midnight)` |
| `--sidebar-foreground` | `var(--uma-midnight)` | `var(--uma-ivory)` |
| `--journey-surface` | `var(--uma-midnight)` | `var(--uma-midnight)` |

- Scope dark/cinematic overrides to `[data-theme="dark"]` and `[data-theme="cinematic"]` (used by `frontend/app/(public)/layout.tsx` and the left brand panel of `frontend/app/(auth)/layout.tsx`).
- Mapped into Tailwind CSS v4 via `@theme inline` in `frontend/app/globals.css`. Use semantic utilities (`bg-primary text-primary-foreground`, `bg-card text-card-foreground`, `bg-journey text-journey-foreground`, `border-border`, `border-border-subtle`, `text-accent-text`).
- Never hardcode hex/rgb/oklch literals or arbitrary Tailwind palette classes inside feature components; keep shared palette definitions in `frontend/styles/tokens.css` (note: remaining 2D fallback canvas helpers in `globe-canvas-2d.tsx` and `flight-backdrop-2d.ts` should converge onto `readUmaThreePalette()` when updated).
- Three.js reads computed CSS variables from `[data-theme="cinematic"]` / `:root` through `readUmaThreePalette()` in `frontend/lib/three/token-adapter.ts` without scattered literals.
- Never use light champagne (`#c9b79c`) as text on white/ivory surfaces; use `--accent-text` (`#806b50`) on light surfaces.

### 2.3 Operational statuses

Desaturated, WCAG-oriented light pairs and dark overrides defined in `frontend/styles/tokens.css` and consumed by `frontend/components/ui/status-badge.tsx`:

| Semantic meaning | Light foreground / background / border | Dark foreground / background / border |
| --- | --- | --- |
| Completed / Delivered / Ready (`success`) | `#1f6f4a` / `#eaf3ec` / `#b8d9c2` | `#86efac` / `#14532d` / `#166534` |
| In transit / Approved (`info`) | `#2b4c7e` / `#e8eef7` / `#bdd0ea` | `#bfdbfe` / `#172554` / `#1e3a8a` |
| Pending approval / Maintenance (`warning`) | `#8a5b12` / `#f7eedd` / `#e4cc9f` | `#fde68a` / `#451a03` / `#78350f` |
| Emergency / Rejected / Locked (`danger`) | `#8c2f2f` / `#f7e7e6` / `#e2b9b7` | `#fca5a5` / `#450a0a` / `#7f1d1d` |
| Inspection / Under review (`inspection`) | `#5b4b8a` / `#efebf7` / `#cfc4e8` | `#ddd6fe` / `#3b0764` / `#581c87` |
| Draft / Inactive / Neutral (`neutral`) | `#475569` / `#f1f5f9` / `#cbd5e1` | `#cbd5e1` / `#1e293b` / `#334155` |

Expose these tokens via `--status-*-fg`, `--status-*-bg`, and `--status-*-border`. Mapped explicitly in `frontend/lib/format.ts`. Always pair a Vietnamese label with color; no icon, as in Figma (`StatusBadge` in `components/ui/status-badge.tsx`); omit internal enum codes (`showCode={false}`) on end-user operational screens unless an audit view specifically requires them.

## 3. Typography, geometry and layout

- Display: **Playfair Display** (`--font-playfair`, Georgia fallback). Brand wordmark, hero, public storytelling and auth showcase panel; loaded with `latin` + `vietnamese` subsets in `frontend/app/layout.tsx`.
- UI: **Be Vietnam Pro** (`--font-be-vietnam-pro`). Navigation, labels, tables, forms and body text (`latin` + `vietnamese` subsets).
- Mono: **JetBrains Mono** (`--font-jetbrains-mono`). Order codes, microchip numbers, timestamps, costs and tabular metrics (`latin` + `vietnamese` subsets).
- Display hero: `clamp(44px, 7vw, 112px)`, line-height 0.98–1.10, normal/medium weight. Mobile 38–52px as space permits.
- Editorial heading: 44–72px desktop; 32–42px mobile. App page title: 28px / 600. UI section title: 18–22px / 600.
- UI body: 14–16px, line-height 1.5–1.7. Labels: 12–14px; uppercase editorial eyebrows only, not all UI labels.
- Tabular numerals (`.tabular-nums`) for costs, distance, timestamps, KPI values. Keep Vietnamese copy readable; avoid tight tracking on diacritics.
- Spacing: 4, 8, 12, 16, 24, 32, 48, 64, 96, 128px. Public gutters `clamp(24px, 7vw, 112px)`. App content max width `1440px`.
- Public cards: 4–12px radius, understated borders. App cards: 12px (`rounded-xl`); controls: 8–10px (`rounded-lg` / `rounded-[10px]`).
- Authenticated shells: see §7.2. No top bar on desktop. App content max width `1360px`; touch targets `44px` minimum.
- Use `lucide-react` line icons; no mixed icon families. Use `44px` minimum touch targets (`min-h-[44px]`) for primary navigation and mobile controls.

## 4. Public website — immersive camera fly-through

Implemented in `frontend/app/(public)/page.tsx`, `frontend/app/(public)/landing.css`, and `frontend/components/landing/flight-world.tsx`. Follows the continuous 5-station Three.js fly-through on `[data-theme="cinematic"]` with automatic 2D canvas fallback.

### 4.1 Continuous scene architecture

- One fixed, full-viewport Three.js canvas (`canvasRef` in `FlightWorld`) paired with a **separate** 2D fallback canvas (`fallbackCanvasRef`) plus `createStarfield2DRenderer` (`frontend/lib/three/flight-backdrop-2d.ts`) when WebGL is unavailable or context-lost.
- Five stations spaced along the negative Z axis (`STEP_Z = 48`, camera offset `VIEW_Z = 16`). Smoothly interpolates camera travel toward scroll progress, naturally reversing when scrolling up, with zero scroll-jacking.
- Scoped inside `.uma-landing` in `frontend/app/(public)/landing.css`: midnight/obsidian background, champagne orbital accents, sparse particle starfield, and depth fog. Keep all interactive copy and CTAs in semantic HTML above the canvas.
- **Minimal fixed navigation (`.uma-topbar`)**: brand mark (`UmaBrandMark` + `UmaStar.`) on the left, **one single CTA** (`Đăng nhập ngay` → `/login`) on the right (plus mobile drawer toggle), and floating chapter badge `.uma-flight-status` (`01 / 05` .. `05 / 05`). Intentional omission: no Standard-view mode toggle, no header chapter link clutter, and no progress bar overlay (per `frontend/AGENTS.md`).

### Scene 01 — Khởi hành (`#home`)

Full-viewport Cloudinary video (`APP_CONFIG.heroVideoUrl` via `CloudinaryVideo`) fading seamlessly into the 3D world as the user scrolls toward chapter 02. Minimal gradient header `.uma-topbar` above.

- Copy: eyebrow `Vận chuyển ngựa đua xuyên quốc gia`; headline `Beyond borders. With care.`; supporting copy in natural Vietnamese.
- Scroll cue `Cuộn để khám phá hành trình` links smoothly to `#care`. No video pause toggle overlay or competing hero buttons; `LandingPreloader` (`GallopingHorseLoader`) covers initial mount and waits until hero video `readyState >= 2` (with a 6.5s fallback timeout so navigation never stalls).

### Scene 02 — Nghệ thuật chăm sóc (`#care`)

Headline `Mỗi chú ngựa. Một hành trình riêng.` Displays Cloudinary care footage framed inside the 3D scene (`FramedStageVideo` with `APP_CONFIG.careVideoUrl`) alongside 3 numbered `CARE_FEATURES` rows (`01`–`03`) covering microchip/photo records, legal/quarantine transparency, and real-time Escort monitoring.

### Scene 03 — Mạng lưới xuyên biên giới (`#network`)

Headline `Kết nối xuyên quốc gia. Chính xác từng chặng.` Renders a Three.js globe (`buildEarthGlobe` in `frontend/lib/three/build-earth-globe.ts`) textured with `/textures/earth-umastar.jpg`, `/textures/earth-normal.jpg`, and `/textures/earth-specular.jpg`, ringed by champagne orbital arcs and illustrative routes starting/connecting through Vietnam (`TP.HCM–Dubai`, `Hà Nội–Paris`, `Hà Nội–Tokyo`, `TP.HCM–Sydney` in `frontend/const/landing-data.ts`). When WebGL is unavailable, switches cleanly to `<GlobeCanvas2D />`.

- All Vietnam maps/globes **must include both Hoàng Sa and Trường Sa archipelagos** alongside the mainland (`frontend/const/globe-geo.ts` & `frontend/AGENTS.md`).
- Explicit disclaimer badge: `Tuyến đường minh họa · Không phải dữ liệu chuyến thực tế.`
- Supports pointer drag and keyboard arrow rotation (`←` / `→`) plus `Đặt lại góc nhìn` reset button; never blocks vertical page touch scrolling.

### Scene 04 — Quy trình 4 bước (`#journey`)

Headline `Hành trình chuẩn mực từ lúc khởi tạo.` Pairs `FramedStageVideo` (`APP_CONFIG.journeyVideoUrl`) with the 4 operational stages in `JOURNEY_STEPS`: `01 / LẬP YÊU CẦU` (`Đăng ký & Báo giá`), `02 / PHÁP LÝ` (`Hồ sơ & Kiểm dịch`), `03 / VẬN HÀNH` (`Điều phối & Theo dõi`), `04 / BÀN GIAO` (`Nghiệm thu tại đích`).

### Scene 05 — Vận hành tin cậy (`#contact`)

Headline `Những chiến mã xuất sắc. Những chuyến đi an toàn.` Dual CTAs: `Tạo tài khoản khách hàng` (`/register`) and `Đăng nhập cổng vận hành` (`/login`). Static semantic footer `.uma-foot` with links to `/login`, `/register`, and `#home` (`Lên đầu trang ↑`) — no fabricated metrics, awards, or partner logos.

## 5. Motion choreography and interaction contract

| Interaction | Implementation / behavior |
| --- | --- |
| Button / CTA hover | `duration-150` / `0.2s ease`, border/fill color swap |
| Scroll-linked 3D | Continuous camera lerp along Z-axis (`FlightWorld`), reverses naturally on scroll up |
| Globe interaction | Drag + keyboard `←` `→` rotation with explicit reset (`Đặt lại góc nhìn`) |
| Preloader gate | `LandingPreloader` with `GallopingHorseLoader`, unlocks on hero `readyState >= 2` or 6.5s timeout |
| Reduced motion | `useReducedMotion()` sets `autoPlay={!reducedMotion}` on videos and disables scroll/transition animations via `@media (prefers-reduced-motion: reduce)` |

Native scroll remains active (scrollbar visually hidden only inside `.uma-landing`); `prefers-reduced-motion` disables autoplay video and animated transitions.

## 6. Media and 3D engineering

### 6.1 Cloudinary video & preloading

- Video URLs are centralized in `frontend/lib/config.ts` (`APP_CONFIG.heroVideoUrl`, `careVideoUrl`, `journeyVideoUrl`, overridable via `NEXT_PUBLIC_*_VIDEO_URL` env vars) and rendered through shared `CloudinaryVideo` and `FramedStageVideo` components.
- Videos run `muted`, `loop`, `playsInline`, `autoPlay={!reducedMotion}`, without an independent play/pause overlay button.
- `LandingPreloader` locks body scroll until `heroVideoRef` signals ready (`onReady` / `onLoadedData`) or hits the 6.5s safety timer so users do not see unstyled SVG/backdrop flash before footage starts.

### 6.2 Three.js architecture & file boundaries

- **Earth textures**: `/public/textures/earth-umastar.jpg`, `/public/textures/earth-normal.jpg`, `/public/textures/earth-specular.jpg` (no `.glb` 3D horse sculpture in the current build).
- **WebGL safety (per `frontend/AGENTS.md`)**: probe `canvas.getContext("webgl2" | "webgl")` and check `!gl.isContextLost()` before instantiating `THREE.WebGLRenderer`; dispose all geometries, textures, materials and RAF/event listeners on unmount; keep `<canvas>` for WebGL strictly separate from `<canvas>` for 2D fallback (`GlobeCanvas2D` & `flight-backdrop-2d.ts`).
- **Actual frontend module boundaries**:
  - Three.js logic & palette adapter: `frontend/lib/three/build-earth-globe.ts`, `frontend/lib/three/flight-backdrop-2d.ts`, `frontend/lib/three/token-adapter.ts`
  - Landing orchestrators & media: `frontend/app/(public)/page.tsx`, `frontend/components/landing/flight-world.tsx`, `framed-stage-video.tsx`, `cloudinary-video.tsx`, `globe-canvas-2d.tsx`, `landing-preloader.tsx`, `galloping-horse-loader.tsx`, `pivot-group.tsx`, `uma-brand-mark.tsx`
  - Props interfaces (split from components): `frontend/interfaces/*.ts`
  - Static copy & geo data: `frontend/const/landing-data.ts`, `frontend/const/globe-geo.ts`

### 6.3 Quality budgets (targets, not measured results)

- Keep heavy video and Three.js chunks (`dynamic(..., { ssr: false })`) isolated to `(public)` so `(auth)` and `(app)` stay lightweight.
- Verify every TypeScript/Next.js edit with `npx tsc --noEmit`, `npm run lint`, and `npm run build` in `frontend/`.

## 7. Authentication & Authenticated App Shell

### 7.1 Split-screen Auth (`frontend/app/(auth)/layout.tsx`)

- Desktop (`lg:grid-cols-2`): left brand showcase in dark `[data-theme="cinematic"]` (`UmaStar` wordmark, `Beyond borders. With care.`, multi-role overview); right operational form on light Pearl Ivory (`--background`) supporting `/login`, `/register`, `/forgot-password`, and `/reset-password`. Mobile hides the left panel and shows a compact `UmaStar` mark above the form.

### 7.2 Authenticated App (`frontend/app/(app)/`)

Web roles: Logistics Manager, Transport Specialist, Fleet Coordinator, Customer. **Driver and Escort are a separate React Native app** and get no web workspace.

- **Staff shell (Manager, Specialist, Coordinator)**, `components/layout/staff-shell.tsx`: full-viewport horse backdrop (`--app-backdrop`, `public/images/app-backdrop.jpg`), one large ivory panel (`.uma-glass`, radius 24px, inset 40px on desktop), light `224px` sidebar with grouped items inside the panel, notification button and name chip top-right. Cards inside the panel are translucent white with white borders; dialogs stay opaque. From `lg` up the page itself never scrolls: the panel fits the viewport and only the content area (and the sidebar, if too tall) scrolls.
- **Customer area**, `app/(customer)/my/`: its own route group and navigation, no staff shell. See "Customer" below.
- Dark `journey` surface is reserved for the single most urgent or live item on a screen.
- Navigation lives in `frontend/lib/navigation.ts` and follows the Figma sidebars.

### Role-specific treatment

| Role | Planned / Figma experience | 3D policy |
| --- | --- | --- |
| Logistics Manager | KPI, booking/approval queue, route-change & emergency cost approvals, handover sign-off & revenue/OTD reports, locations & staff CRUD, vehicle/regulation oversight | No 3D in core operational flow |
| Transport Specialist | Horse records, legal/quarantine documents, checklist | No 3D |
| Fleet & Route Coordinator | Route planning, vehicle assignments, stops, stage progress | 2D map primary; optional pitched overview only |
| Vehicle Driver / Escort | React Native app (not in `frontend/`) | No 3D |
| Customer | Booking, documents, trip progress, notifications | 2D map + timeline always primary |

### Tracking and maps

Use actual trip legs and timestamps. Distinguish planned vs completed vs current reported progress and explicitly show milestone source without fabricating live GPS data.

## 8. Responsive and accessibility rules

- Mobile first for Driver, Escort, and Customer workflows. Public landing renders full 3D camera fly-through on capable viewports and stacked/2D fallback when WebGL is absent or `prefers-reduced-motion` is set.
- Tailwind v4 breakpoints; touch targets `>= 44px` on mobile triggers and sidebar items (`min-h-[44px]`).
- Maintain `focus-visible` outline (`outline: 2px solid var(--ring)`), accessible `aria-label` on icon buttons, and WCAG AA contrast across operational surfaces.

## 9. Implementation status & workflow

- **Completed in `frontend/`**: Design tokens (`styles/tokens.css`, `app/globals.css`), root fonts (`app/layout.tsx`), public 3D landing (`app/(public)/`), split auth routes (`app/(auth)/`), shared UI primitives (`components/ui/`), Zustand auth/toast stores, and starter `(app)/dashboard` + `(app)/profile`.
- **In progress / Next**: Build out role-specific screens under `frontend/app/(app)/` matching Figma designs and backend API contracts (`/orders`, `/regulations`, `/trips`, `/vehicles`, `/locations`, `/users`), and remove remaining starter dev text/unused `docs/v3` references from `tokens.css`, `card.tsx`, and `dashboard/page.tsx`.

## 10. Instructions for AI coding agents

1. Treat `../docs/FA26_SWP391.xlsx`, `../BE/UmaStar/PROJECT_SPEC.md`, and backend API contracts as authoritative for business scope; use this document + [AGENTS.md](./AGENTS.md) for visual and architectural conventions.
2. Before editing `frontend/` UI, read `frontend/AGENTS.md`, `frontend/styles/tokens.css`, `frontend/app/globals.css`, and existing `frontend/components/ui/*` primitives.
3. Enforce clean separation: max 1 React component per file, props interfaces in `frontend/interfaces/`, Three.js math/scene construction in `frontend/lib/three/`, route-scoped CSS next to the route.
4. Keep developer terminology (`JWT`, `Zustand`, `Three.js`, internal enum tokens) out of visible user-facing strings.
5. Keep public landing `(public)` and authenticated `(app)` shells isolated; verify WebGL context safely and keep dual `<canvas>` fallback intact.
6. After any `frontend/` edit, verify with `npx tsc --noEmit`, `npm run lint`, and `npm run build` in `frontend/`.

## 11. Acceptance checklist

- [x] Brand palette, Tailwind v4 `@theme inline`, and `Playfair Display` / `Be Vietnam Pro` / `JetBrains Mono` fonts configured in `styles/tokens.css`, `app/globals.css`, and `app/layout.tsx`.
- [x] Public 3D camera fly-through (`FlightWorld`) implemented in Vietnamese with Cloudinary media, `LandingPreloader`, and WebGL-safe dual-canvas `GlobeCanvas2D` fallback.
- [x] Vietnam mainland plus Hoàng Sa and Trường Sa islands included in `const/globe-geo.ts`; illustrative routes clearly labeled.
- [x] `Card`, `Button`, `StatusBadge`, and `AuthLayout` implemented using semantic tokens.
- [ ] Replace remaining hardcoded fallback canvas colors in `globe-canvas-2d.tsx` / `flight-backdrop-2d.ts` and clean up `docs/v3` comments & starter dev notes in `dashboard/page.tsx`.
- [ ] Decide/sync desktop topbar removal (`app-shell.tsx`) if removing the 64px top header to match updated Figma screens, and implement role routes (`/orders`, `/regulations`, `/trips`, `/vehicles`, `/locations`, `/users`).

**Definition of success:** UmaStar feels refined and distinctive before sign-in and crisp, reliable, and role-accurate after sign-in.

## Incidents (Manager)

Redesigned at the user's request; it differs from the Figma frames 03/03c. List: pending route-change proposals first, filters for status, severity and type. Detail: incident card, before/after proposal card, a floating action card whose buttons follow the incident state (`OPEN → HANDLING → RESOLVED`), and a timeline. Reasons and resolution notes are asked in a dialog. Only the dashboard keeps the top-right notification and name chip.

## Documents (Manager)

Redesigned at the user's request; it differs from the Figma frames. List: orders with rejected or missing documents first, then by departure; days left before departure; filtering covers every order, not just one page. Detail: summary card, one tab per horse with the number of unapproved documents, and the shared `ListTable` with problem documents on top. Read-only for the Manager.

## Locations and users (Manager)

Redesigned at the user's request: adding and editing happen in dialogs (there are no `/locations/new` or `/users/new` pages), hiding a location or deactivating / locking an account asks for confirmation, countries show a flag from `flag-icons`.

## Reports (Manager)

Redesigned at the user's request: one currency at a time (never summed), gross profit = quoted price minus actual cost over orders that have an actual cost, quick period presets, an over-quote table and an on-time table by transport type.

## Fleet Coordinator: planning (frames 02, 02b, 03, 04, 04b–04g)

Routes: `/planning`, `/planning/[id]`, `/trips`, `/trips/[id]/map`. Differences from Figma:

- No rule or explanation boxes (AGENTS.md §5.8). The confirm card lists only what is still missing.
- The backend has no trip code, so a trip is shown as order code plus trip number.
- Frames 02b (order detail) and 04 (planning) are one screen, `/planning/[id]`; see map-based planning below.
- The route map is the shared `RouteMap`, not the dotted drawing.

Missing backend APIs are listed in [BACKEND_GAPS.md](./BACKEND_GAPS.md).

## Fleet Coordinator: tracking (frames 05, 05b–05e)

Routes: `/trips/[id]/tracking` once a trip has departed, `/trips/[id]/map` for both planned and running trips. Differences from Figma:

- Manual milestone (05b) is a dialog, not a page. The "manual" checkbox is gone: the server marks it by itself.
- Handover and health log are read-only dialogs. A handover has no document code.
- Each stop has "Bỏ qua" or "Hoàn tác" when the server allows that change (`PATCH /trips/{id}/stops/{stopId}/status`); a reason is required.
- The handover button appears only once the trip is delivered.
- The map draws the planned stops and the current position. A proposed route cannot be drawn: route changes have no coordinates.

## Fleet Coordinator: incidents (frames 06, 06b, 06c, 07)

The Coordinator shares the Manager's incident pages; approve and reject stay with the Manager. Reporting (06c) and proposing a route change (07) are dialogs. Not built because the backend has no API for them: the internal handling note, and the distance and cost comparison of frame 07.

## Fleet Coordinator: overview and vehicles (frames 01, 08, 09)

`/dashboard` renders `CoordinatorOverview`; `/vehicles` is shared with the Manager and gains add, edit and delete for the Coordinator. Vehicle add/edit is a dialog, not frame 09's page; the rule boxes, the "next steps" box and the four count tiles of frame 08 are left out (the counts stay in the page description). Notifications and profile are the shared pages.

## Fleet Coordinator: map-based planning (`/planning/[id]?leg=`)

Redesigned at the user's request; one screen per order replaces frames 02b and 04. The side panel has two tabs: "Lộ trình" (legs, with the care requirements on top) and "Đơn hàng" (dates, papers, horses, people in charge). Opening an order creates nothing: with no leg yet, the map shows the order's two ends and "Tạo chặng đầu tiên" creates the first one. Legs that have departed open the tracking screen. The map is the main surface: click or search to add a stop, or insert one between two stops from the list ("Thêm điểm dừng"), drag a pin to move it, click a line to switch leg. Each trip of the order is one leg card in the side panel (stops, vehicle cards, times, crew, confirm); changes save at once. A new leg starts with its origin and destination filled in. Moving the leg's times moves its stops in proportion. Vehicles and people booked on an overlapping trip are disabled with "Trùng lịch". The confirm button stays pinned at the bottom of the panel.

## Transport Specialist (frames 01–04, 02b–02f, 03b)

Routes: `/dashboard`, `/documents`, `/documents/[id]`, `/regulations`, `/horses`, plus read-only `/orders/[id]` and `/orders/[id]/journey`. Differences from Figma, most of them requested by the user:

- No rule or explanation boxes (AGENTS.md §5.8), no "read only" chip.
- `/documents/[id]` follows the order detail layout (also for the Manager): documents grouped by horse with every detail inline, and a floating progress card. No document detail page or popup.
- Upload, agency submission and result (frame 02c) are dialogs, as is the regulation form (frame 03b).
- Country flags sit next to country and city names.
- The journey screen uses the shared `RouteMap`; customs milestones show only passed or not yet.
- The backend lets a Specialist read and act on every order; the web only shows the assigned ones.

## Customer (`/my`)

Redesigned at the user's request; it replaces the Figma CUSTOMER page (kept in Figma for reference). Customers who sign in or open a staff URL are sent to `/my`.

- **Two surfaces.** Home and a single trip open on a cinematic dark hero that continues the landing page (hero video on Home, orbits on a trip); everything that is work (booking, documents, horses, account) is an ivory sheet with a short title. At the user's request the sheet sits on the fixed horse backdrop (`.uma-backdrop`, `app-backdrop.jpg`), visible on both sides from tablet width up.
- **Signature: the journey line** (`components/customer/journey-line.tsx`). One champagne arc, solid where passed and dotted ahead. Before departure its nodes are the order stages, afterwards the real stops. It is drawn from reported stops, never from invented GPS.
- **No card stacks.** Sections use `Folio`: name on the left, content on the right, separated by hairlines. Horses sit in arched frames; without a photo the brand line mark is shown.
- **One order, one page** (`/my/orders/[id]`): progress, tasks, handover, map, stops, health, horses, booking details. It refreshes every minute while in transit.
- Text is 15–18px and targets are at least 44px. Phones get a bottom tab bar. The top menu stays in view while scrolling: transparent at the top of the page; once scrolled it carries the matching slice of the backdrop sky, so it blends with both sides.
- Booking and editing an order is a page (`/my/orders/new`, `/my/orders/[id]/edit`) because of its length; everything else is a dialog. Handover rating is optional and never preselected.
- Backend rules enforced in `lib/customer-rules.ts`: 3 days' notice, 1–5 photos per horse, no overlapping bookings, no international trip into the home country, edit only while `PENDING`, cancel until `DOC_PROCESSING`, upload only `MISSING` / `REJECTED` documents while `DOC_PROCESSING`.
- Sample data is separate from the staff's (`const/mock-customer.ts`), so an order booked in sample mode does not reach the Manager.
