# Changelog

All notable changes to this project are documented here.

## [Unreleased]

### Added
- Open-source repository files: LICENSE, CONTRIBUTING, SECURITY, CODE_OF_CONDUCT, issue/PR templates, CI.
- Environment-based configuration for DB password, JWT secret, CORS and frontend API base URL.
- `.env.example` for backend/frontend.

### Changed
- Real upload materials moved outside the repository; `.gitignore` rewritten in UTF-8.
- Security scan: DB/JWT hardcoded secrets removed; remaining default student password documented.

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
