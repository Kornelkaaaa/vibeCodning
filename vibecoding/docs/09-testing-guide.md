# Testing Guide

This guide covers testing the Vibe Task Tracker API and frontend.

---

## Running Tests

### Unit Tests

Run all unit tests:
```bash
./mvnw test
```

Run tests for a specific class:
```bash
./mvnw test -Dtest=JobApplicationControllerTests
./mvnw test -Dtest=TaskControllerTests
```

Run a specific test method:
```bash
./mvnw test -Dtest=JobApplicationControllerTests#testCreateValidApplication
```

### With Output

To see detailed test output and failures:
```bash
./mvnw test -X
```

---

## Test Files

| File | Coverage |
|------|----------|
| `src/test/java/com/vibetracker/VibeTaskTrackerApplicationTests.java` | Application startup smoke test |
| `src/test/java/com/vibetracker/controller/TaskControllerTests.java` | Task CRUD endpoints |

**Future tests to add:**
- `JobApplicationControllerTests.java` — Job application CRUD endpoints
- `JobApplicationRepositoryTests.java` — Repository filtering and sorting
- Integration tests for database operations

---

## Manual API Testing

### Prerequisites

Start the application:
```bash
./mvnw spring-boot:run
```

The API runs at `http://localhost:3000` (frontend at the same URL).

---

### Using cURL

#### List all applications
```bash
curl http://localhost:3000/api/jobs
```

**Expected response:**
```json
[]
```
(Empty array if no applications exist yet.)

#### Create an application
```bash
curl -X POST http://localhost:3000/api/jobs \
  -H "Content-Type: application/json" \
  -d '{
    "company": "Acme Corp",
    "role": "Backend Engineer",
    "notes": "Referred by Alice"
  }'
```

**Expected response (201 Created):**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "company": "Acme Corp",
  "role": "Backend Engineer",
  "status": "APPLIED",
  "notes": "Referred by Alice",
  "appliedAt": "2026-04-05T11:35:42.123Z",
  "updatedAt": "2026-04-05T11:35:42.123Z"
}
```

Save the `id` for use in subsequent requests.

#### Get a single application
```bash
curl http://localhost:3000/api/jobs/{id}
```

(Replace `{id}` with the UUID from the create response.)

#### List applications filtered by status
```bash
curl "http://localhost:3000/api/jobs?status=INTERVIEW"
```

**Expected response:**
```json
[]
```
(Empty if no interviews scheduled yet.)

#### Update application details (PUT)
```bash
curl -X PUT http://localhost:3000/api/jobs/{id} \
  -H "Content-Type: application/json" \
  -d '{
    "notes": "Follow-up email sent"
  }'
```

**Expected response (200 OK):**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "company": "Acme Corp",
  "role": "Backend Engineer",
  "status": "APPLIED",
  "notes": "Follow-up email sent",
  "appliedAt": "2026-04-05T11:35:42.123Z",
  "updatedAt": "2026-04-05T11:36:15.456Z"
}
```

Note that `updatedAt` is now newer.

#### Change status (PATCH)
```bash
curl -X PATCH http://localhost:3000/api/jobs/{id}/status \
  -H "Content-Type: application/json" \
  -d '{"status": "INTERVIEW"}'
```

**Expected response (200 OK):**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "company": "Acme Corp",
  "role": "Backend Engineer",
  "status": "INTERVIEW",
  "notes": "Follow-up email sent",
  "appliedAt": "2026-04-05T11:35:42.123Z",
  "updatedAt": "2026-04-05T11:36:20.789Z"
}
```

#### Delete an application
```bash
curl -X DELETE http://localhost:3000/api/jobs/{id}
```

**Expected response (204 No Content):**
(No JSON body — just the 204 status code.)

Verify deletion:
```bash
curl http://localhost:3000/api/jobs/{id}
```

**Expected response (404 Not Found):**
```json
{
  "error": "Application not found"
}
```

---

### Using VS Code REST Client

Install the **REST Client** extension (`humao.rest-client`).

Create a file named `api-test.http` in the project root:

```http
### Variables
@hostname = localhost:3000
@applicationId =

### 1. Create a new application
POST http://@hostname/api/jobs
Content-Type: application/json

{
  "company": "Acme Corp",
  "role": "Backend Engineer",
  "notes": "Referred by Alice"
}

### 2. List all applications
GET http://@hostname/api/jobs

### 3. List by status
GET http://@hostname/api/jobs?status=APPLIED

### 4. Get single (set @applicationId after step 1)
GET http://@hostname/api/jobs/@applicationId

### 5. Update notes
PUT http://@hostname/api/jobs/@applicationId
Content-Type: application/json

{
  "notes": "Scheduled for technical interview"
}

### 6. Change status
PATCH http://@hostname/api/jobs/@applicationId/status
Content-Type: application/json

{
  "status": "INTERVIEW"
}

### 7. Another status change
PATCH http://@hostname/api/jobs/@applicationId/status
Content-Type: application/json

{
  "status": "OFFER"
}

### 8. Delete application
DELETE http://@hostname/api/jobs/@applicationId

### 9. Verify deletion (should return 404)
GET http://@hostname/api/jobs/@applicationId
```

**How to use:**
1. Open the file in VS Code.
2. Click **Send Request** above each endpoint.
3. Responses appear in the right panel.
4. After step 1, copy the `id` from the response and set `@applicationId` at the top.

---

### Using Postman

1. **Create a collection** named "Vibe Task Tracker"
2. **Add requests:**

| Method | URL | Notes |
|--------|-----|-------|
| POST | `http://localhost:3000/api/jobs` | Create application (Body: JSON) |
| GET | `http://localhost:3000/api/jobs` | List all |
| GET | `http://localhost:3000/api/jobs?status=INTERVIEW` | Filter by status |
| GET | `http://localhost:3000/api/jobs/{id}` | Get single |
| PUT | `http://localhost:3000/api/jobs/{id}` | Update details (Body: JSON) |
| PATCH | `http://localhost:3000/api/jobs/{id}/status` | Change status (Body: JSON) |
| DELETE | `http://localhost:3000/api/jobs/{id}` | Delete |

---

## Test Coverage Checklist

### Functional Tests (Happy Path)

- [ ] **POST /api/jobs:** Create with all fields
- [ ] **POST /api/jobs:** Create with optional `notes` omitted
- [ ] **GET /api/jobs:** List all applications
- [ ] **GET /api/jobs?status=X:** Filter by each status (APPLIED, INTERVIEW, OFFER, REJECTED)
- [ ] **GET /api/jobs/{id}:** Retrieve single application
- [ ] **PUT /api/jobs/{id}:** Update company only
- [ ] **PUT /api/jobs/{id}:** Update role only
- [ ] **PUT /api/jobs/{id}:** Update notes only
- [ ] **PUT /api/jobs/{id}:** Update multiple fields
- [ ] **PATCH /api/jobs/{id}/status:** Change from APPLIED to INTERVIEW
- [ ] **PATCH /api/jobs/{id}/status:** Change from INTERVIEW to OFFER
- [ ] **PATCH /api/jobs/{id}/status:** Change to REJECTED
- [ ] **DELETE /api/jobs/{id}:** Delete existing application
- [ ] **Verify 404:** Attempting to GET/UPDATE/DELETE non-existent ID

### Error Cases (Sad Path)

- [ ] **POST /api/jobs:** Missing `company` field → 400
- [ ] **POST /api/jobs:** Empty `company` field → 400
- [ ] **POST /api/jobs:** Missing `role` field → 400
- [ ] **POST /api/jobs:** Empty `role` field → 400
- [ ] **GET /api/jobs?status=INVALID:** Invalid status → 400
- [ ] **PUT /api/jobs/{id}:** Empty `company` when provided → 400
- [ ] **PUT /api/jobs/{id}:** Empty `role` when provided → 400
- [ ] **PATCH /api/jobs/{id}/status:** Missing `status` field → 400
- [ ] **PATCH /api/jobs/{id}/status:** Invalid status value → 400
- [ ] **GET /api/jobs/{nonexistent}:** Non-existent ID → 404
- [ ] **PUT /api/jobs/{nonexistent}:** Non-existent ID → 404
- [ ] **PATCH /api/jobs/{nonexistent}/status:** Non-existent ID → 404
- [ ] **DELETE /api/jobs/{nonexistent}:** Non-existent ID → 404

### UI Tests (Manual)

- [ ] **Frontend loads** at `http://localhost:3000`
- [ ] **Add form** accepts company, role, notes
- [ ] **Status filter tabs** filter the list correctly
- [ ] **Status dropdown** in each card updates status in real-time
- [ ] **Delete button** removes application from list
- [ ] **Edit fields** update on blur or change
- [ ] **Timestamps** display correctly (applied date shown)
- [ ] **No errors** in browser console

---

## Continuous Integration

When you add these tests to CI/CD (GitHub Actions, GitLab CI, etc.):

```yaml
- name: Run tests
  run: ./mvnw test

- name: Build JAR
  run: ./mvnw package -DskipTests
```

---

## Performance Testing

For basic load testing, use **Apache JMeter** or **curl in a loop**:

```bash
for i in {1..100}; do
  curl -X POST http://localhost:3000/api/jobs \
    -H "Content-Type: application/json" \
    -d "{\"company\": \"Company $i\", \"role\": \"Role $i\"}"
done
```

Or use the Vibe Coding Workshop's load testing capability (if available).

---

## Debugging Failed Tests

### View logs
```bash
./mvnw test -l /tmp/test.log
```

### Run with verbose output
```bash
./mvnw test -X -e
```

### Run a single test in isolation
```bash
./mvnw test -Dtest=JobApplicationControllerTests#testCreateValidApplication -X
```

---

## Next Steps

- Add unit tests for `JobApplicationRepositoryTests` (filtering, sorting)
- Add integration tests using `@WebMvcTest` and `MockMvc`
- Add frontend integration tests (Selenium, Playwright, Cypress)
- Set up CI/CD pipeline to run tests automatically on PR
