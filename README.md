# Smart Productivity Management System — Backend MVP

Stack: Java 17, Spring Boot 3.3, Spring Security, JWT, Spring Data JPA, PostgreSQL.

## Included
- JWT registration/login and BCrypt password hashing
- Roles: ADMIN, MANAGER, EMPLOYEE, AUDITOR
- Goal create/list/review
- KPI create/list
- Progress submission and supervisor approval
- Individual productivity calculation using KPI weights
- Score lookup and dispute raise/resolve

## Setup
1. Install Java 17+, Maven 3.8+ and PostgreSQL.
2. Create database:
   `CREATE DATABASE smart_productivity;`
3. Update `src/main/resources/application.properties` or environment variables `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`.
4. Run `mvn spring-boot:run`. API runs at `http://localhost:8080`.

For local testing, register an account, then promote it to ADMIN directly in PostgreSQL:
`UPDATE app_users SET role='ADMIN' WHERE email='admin@example.com';`
Log in again to get a token with the updated role. Public registration always creates EMPLOYEE users.

## Example API sequence
1. `POST /api/auth/register`
   `{"fullName":"Demo Admin","email":"admin@example.com","password":"Password@123","employeeCode":"E001"}`
2. Promote user to ADMIN in local DB, then `POST /api/auth/login`:
   `{"email":"admin@example.com","password":"Password@123"}`
3. Add header to protected calls: `Authorization: Bearer <token>`
4. `POST /api/kpis` (ADMIN):
   `{"name":"Files Processed","description":"Files processed","unit":"files","direction":"HIGHER_IS_BETTER","targetValue":40,"weight":1,"applicableRole":"EMPLOYEE"}`
5. `POST /api/goals` (ADMIN/MANAGER):
   `{"title":"Improve file disposal","description":"Quarterly goal","ownerId":1,"period":"2026-Q4","targetValue":40,"unit":"files","weight":1,"startDate":"2026-10-01","endDate":"2026-12-31"}`
6. `POST /api/progress` (employee):
   `{"goalId":1,"kpiId":1,"actualValue":35,"remarks":"Processed assigned files","evidenceReference":"sample.csv","period":"2026-Q4"}`
7. `PUT /api/progress/1/review` (MANAGER/ADMIN):
   `{"approved":true,"comment":"Verified"}`
8. `POST /api/productivity/employee/1/calculate?period=2026-Q4` (MANAGER/ADMIN)
9. `GET /api/productivity/employee/1?period=2026-Q4`
10. `POST /api/productivity/scores/1/disputes`:
   `{"reason":"An approved KPI update is missing."}`

## Important scope notes
This is a runnable academic MVP foundation, not a production-ready government system. It currently calculates an individual score from the average of approved progress submissions for each KPI, then applies KPI weights. Team/organisation aggregation, CSV e-Office import, notifications, PDF/Excel exports, persistent audit events, KPI configuration versioning, minimum-sample rules and complete organisation-hierarchy authorisation remain to be implemented. Before using real data, add strict object-level access checks, audit logging, database migrations and production secrets management.
