# Changelog

All notable changes to this project are documented here.

## [Unreleased]

### Added
- Defense demo script `docs/答辩演示脚本.md/.docx`: 10-minute demo flow, step-by-step click paths, Q&A talking points, troubleshooting, 5-minute cut and seed data quick reference.
- Open-source repository files: LICENSE, CONTRIBUTING, SECURITY, CODE_OF_CONDUCT, issue/PR templates, CI.
- Environment-based configuration for DB password, JWT secret, CORS and frontend API base URL.
- `.env.example` for backend/frontend.

### Changed
- Real upload materials moved outside the repository; `.gitignore` rewritten in UTF-8.
- Security scan: DB/JWT hardcoded secrets removed; remaining default student password documented.
- Final wrap-up (2026-12-29): acceptance confirmed by the user; GitHub publishing and defense slides are intentionally skipped.

## [2.6.2] - 2026-12-28

### Fixed
- Top-bar notification bell showed "暂无消息" despite an unread badge: `LayoutView.vue` now reads the paginated `records` array from `GET /api/notifications?page=1&size=8` (CR-2026-018).

### Changed
- Objection handling moved from administrators to the student's department counselor (role=2): `GET /api/objections` returns only the counselor's department appeals and `PUT /api/objections/{id}/handle` is rejected across departments with 403; admins and students get 403 (CR-2026-018).
- New objections now notify only active counselors of the student's department; `/notices` is open to counselors (appeal handling only) while admins keep publicity batches/export; home page and notification routing updated by role.
- 27 test classes / 229 tests, instruction coverage 71.5%, branch coverage 55.6%. Documentation baseline updated to requirement spec v2.17, feasibility v2.6, test report v2.11, CR-2026-001-018.


## [2.6.1] - 2026-12-28

### Changed
- Renamed the user-facing term "异议" (objection) to "申诉" (appeal) across frontend copy, backend notifications/operation logs, seed SQL labels and all current documentation (CR-2026-017). The rule is unchanged: only the student applicant can submit an appeal for their own application while it is under publicity. Internal table `objection`, API `/api/objections`, class names and notification type codes are unchanged.
- Documentation baseline updated to requirement spec v2.16, feasibility v2.5, test report v2.10, CR-2026-001-017.

## [2.6.0] - 2026-12-28

### Added
- Configurable project options (CR-2026-016): new `project_option` table for project categories and amount tiers (label + amount), `project.amount_label` snapshot column, and 4 admin-only APIs `GET/POST /api/project-options`, `PUT/DELETE /api/project-options/{id}`.
- In-dialog option management in the admin project form: create/edit/delete categories and amount tiers without leaving the project dialog.

### Changed
- Project category and amount tier are now dropdowns; selecting a tier fills the project amount; existing projects keep category/amount label/amount snapshots when options are edited or deleted.
- Renamed the UI label "项目类型" to "流程类型" (scholarship review vs. poverty certification).
- Interface count 57 → 61, controller 13 → 14, table 13 → 14; 27 test classes / 225 tests, instruction coverage 71.3%, branch coverage 55.5%.
- Documentation baseline updated to requirement spec v2.15, feasibility v2.4, test report v2.9, CR-2026-001-016.

## [2.5.1] - 2026-12-23

### Security
- Hardened login captcha: SVG characters rendered as 5x7 dot-matrix `<path>` with rotation/noise instead of plaintext `<text>` (CR-2026-015).
- Added in-memory login rate limits: IP ≤ 12/min, account ≤ 4/min, captcha IP ≤ 20/min; over-limit returns HTTP 429.
- Added admin unlock endpoint `PUT /api/users/{id}/unlock` and UI button/tag for locked accounts; `UserVO` exposes failed attempts and lock expiry.

### Fixed
- Notification ghost sending: notifications now register `afterCommit` and are batch-inserted in a `REQUIRES_NEW` transaction, so rolled-back business transactions send nothing; notifications list is now paginated (`GET /api/notifications?page=&size=`, page size capped at 50).
- Application query table columns fit 1440px (combined GPA/rank, removed fixed operation column); "My applications" shows full submit time and adds a detail entry for every row; statistics chart cards no longer leave blank space; print title varies by project type.
- Unified copy to project-configured publicity days (default 5 workdays); fixed audit.py baseline and made `--strict` exit non-zero on stale baselines/missing deliverables so the CI gate works.
- Mobile debugging now uses explicit `start-dev.ps1 -Lan` switch; LAN CORS origins are applied only to the process and no longer persisted into `.env.local`.

## [2.5.0] - 2026-12-21

### Added
- In-app notification center (CR-2026-010): notification table, 4 APIs, bell with unread polling, messages for 6 event types.
- Export/print enhancements (CR-2026-011): filterable application export, notice-list export, print view, materials ZIP download.
- Project form configuration enhancements (CR-2026-012): text/textarea/number/date/select fields, options_json, reorder, server-side extra_json validation.
- Flow parameterization (CR-2026-013): per-project `publicity_days` (1–15, default 5) and `need_publicity` (0/1) with direct approval for non-publicity projects.
- Login protection (CR-2026-014): failed-attempt counter, 15-minute lock after 5 failures, SVG captcha after 3 failures, reset/unlock on success/reset/password change.
- UI refresh: role-based dashboard, redesigned shell/navigation, design tokens, SVG charts, dialogs/empty states/skeleton tables, dark theme and accessibility improvements, responsive mobile-web layout.
- Testing hardening: 5 `@WebMvcTest` controller slices, JWT interceptor edge cases, quota concurrency and batch-review transaction tests; CI instruction coverage gate (≥ 50%).

### Changed
- Interface count 49 → 56 (57 after CR-2026-015); table 12 → 13; page 13 → 15.
- Documentation baseline updated to requirement spec v2.14, feasibility v2.3, test report v2.8, CR-2026-001-015; 25 test classes / 211 tests, instruction coverage 70.6%, branch coverage 54.8%.

## [2.4.0] - 2026-12-14

### Added
- Student management for administrators (CR-2026-005): paged student list, class transfer, disable/enable, delete only when no application/objection/poverty_cert history.
- `user.status` (0 active / 1 disabled); disabled accounts get 403 on login and existing tokens.
- Operation log actions: 学生转班 / 停用学生 / 启用学生 / 删除学生.
- 6 new unit tests for `UserServiceImpl`; total 74 tests, instruction coverage 52.7%.

### Changed
- Interface count 41 → 45; requirement baseline v2.4; test report v2.6; feasibility report v2.1.
- Pagination endpoints now three: applications, logs, users.

## [2.3.0] - 2026-12-07

### Added
- Manual quota allocation by department (CR-2026-004); sum must equal project total.
- Machine rule precheck for scholarship applications (CR-2026-002), advisory only.
- Organization delete for empty classes/departments (CR-2026-003).
- Student Excel import; statistics dashboard; operation log page; Swagger.
- 68 backend unit tests with JaCoCo coverage (instruction 51.3%).

### Changed
- Replaced class-level quota allocation with department-level manual allocation.
- Replaced review scoring with teacher-entered A/B/C for poverty certification (CR-2026-001).
- Documentation baseline updated to v2.3; RePPIT and feasibility report rewritten.

## [2.0.0] - 2026-12-02

### Added
- Requirement baseline v2: 3 roles, 5 states, 12 tables.
- Poverty certification flow with final level A/B/C.
- Scholarship online materials.

### Removed
- Review group, review scoring, `review` table, `role=1`, status 1.

## [1.0.0] - 2026-11-16

### Added
- Initial course project: auth, projects, quotas, applications, notices, objections, export, stats.
