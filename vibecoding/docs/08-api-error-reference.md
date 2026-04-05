# API Error Reference

This document outlines all possible error responses from the Vibe Task Tracker API.

## Error Response Format

All errors are returned as JSON with a consistent structure:

```json
{
  "error": "Human-readable error message"
}
```

The HTTP status code indicates the category of error. **All errors are handled by `GlobalExceptionHandler`**, ensuring consistent response format across all endpoints.

---

## HTTP Status Codes

| Status | Name | Meaning |
|--------|------|---------|
| `400` | Bad Request | Invalid input, missing fields, or invalid enum values |
| `404` | Not Found | Resource does not exist |
| `500` | Internal Server Error | Unexpected server error (stack trace is never exposed) |

---

## Job Application API Errors

### GET /api/jobs

#### 400 Bad Request — Invalid Status Filter

```http
GET /api/jobs?status=INVALID
```

**Response:**
```json
{
  "error": "Invalid status. Must be one of: APPLIED, INTERVIEW, OFFER, REJECTED"
}
```

**Cause:** The `status` query parameter contains an invalid value.

**Fix:** Use one of the valid statuses: `APPLIED`, `INTERVIEW`, `OFFER`, `REJECTED` (case-insensitive).

---

### GET /api/jobs/{id}

#### 404 Not Found — Application Does Not Exist

```http
GET /api/jobs/invalid-uuid-123
```

**Response:**
```json
{
  "error": "Application not found"
}
```

**Cause:** No application exists with the given ID.

**Fix:** Verify the UUID is correct. Use `GET /api/jobs` first to list all applications and find the correct ID.

---

### POST /api/jobs

#### 400 Bad Request — Missing Required Field (company)

```http
POST /api/jobs
Content-Type: application/json

{
  "role": "Backend Engineer"
}
```

**Response:**
```json
{
  "error": "company is required"
}
```

**Cause:** The request body does not include the `company` field.

**Fix:** Include a non-empty `company` value in the request body.

#### 400 Bad Request — Empty company Field

```http
POST /api/jobs
Content-Type: application/json

{
  "company": "   ",
  "role": "Backend Engineer"
}
```

**Response:**
```json
{
  "error": "company is required"
}
```

**Cause:** The `company` field is empty or contains only whitespace.

**Fix:** Provide a non-empty company name (whitespace is trimmed).

#### 400 Bad Request — Missing Required Field (role)

```http
POST /api/jobs
Content-Type: application/json

{
  "company": "Acme Corp"
}
```

**Response:**
```json
{
  "error": "role is required"
}
```

**Cause:** The request body does not include the `role` field.

**Fix:** Include a non-empty `role` value in the request body.

#### 400 Bad Request — Empty role Field

```http
POST /api/jobs
Content-Type: application/json

{
  "company": "Acme Corp",
  "role": "   "
}
```

**Response:**
```json
{
  "error": "role is required"
}
```

**Cause:** The `role` field is empty or contains only whitespace.

**Fix:** Provide a non-empty role (whitespace is trimmed).

---

### PUT /api/jobs/{id}

#### 404 Not Found — Application Does Not Exist

```http
PUT /api/jobs/invalid-uuid-123
Content-Type: application/json

{
  "company": "New Company"
}
```

**Response:**
```json
{
  "error": "Application not found"
}
```

**Cause:** No application exists with the given ID.

**Fix:** Use `GET /api/jobs` to find a valid application ID.

#### 400 Bad Request — Empty company Field

```http
PUT /api/jobs/valid-uuid
Content-Type: application/json

{
  "company": ""
}
```

**Response:**
```json
{
  "error": "company must not be empty"
}
```

**Cause:** If `company` is provided, it cannot be empty.

**Fix:** Either omit the `company` field, or provide a non-empty value.

#### 400 Bad Request — Empty role Field

```http
PUT /api/jobs/valid-uuid
Content-Type: application/json

{
  "role": "   "
}
```

**Response:**
```json
{
  "error": "role must not be empty"
}
```

**Cause:** If `role` is provided, it cannot be empty.

**Fix:** Either omit the `role` field, or provide a non-empty value.

---

### PATCH /api/jobs/{id}/status

#### 404 Not Found — Application Does Not Exist

```http
PATCH /api/jobs/invalid-uuid-123
Content-Type: application/json

{
  "status": "INTERVIEW"
}
```

**Response:**
```json
{
  "error": "Application not found"
}
```

**Cause:** No application exists with the given ID.

**Fix:** Use `GET /api/jobs` to find a valid application ID.

#### 400 Bad Request — Missing status Field

```http
PATCH /api/jobs/valid-uuid
Content-Type: application/json

{}
```

**Response:**
```json
{
  "error": "status is required"
}
```

**Cause:** The request body does not include the `status` field.

**Fix:** Include a valid `status` value in the request body.

#### 400 Bad Request — Empty status Field

```http
PATCH /api/jobs/valid-uuid
Content-Type: application/json

{
  "status": "   "
}
```

**Response:**
```json
{
  "error": "status is required"
}
```

**Cause:** The `status` field is empty or contains only whitespace.

**Fix:** Provide a non-empty status (whitespace is trimmed).

#### 400 Bad Request — Invalid status Value

```http
PATCH /api/jobs/valid-uuid
Content-Type: application/json

{
  "status": "ACCEPTED"
}
```

**Response:**
```json
{
  "error": "Invalid status. Must be one of: APPLIED, INTERVIEW, OFFER, REJECTED"
}
```

**Cause:** The `status` value is not a valid enum value.

**Fix:** Use one of [APPLIED, INTERVIEW, OFFER, REJECTED] (case-insensitive).

---

### DELETE /api/jobs/{id}

#### 404 Not Found — Application Does Not Exist

```http
DELETE /api/jobs/invalid-uuid-123
```

**Response:**
```json
{
  "error": "Application not found"
}
```

**Cause:** No application exists with the given ID.

**Fix:** Use `GET /api/jobs` to find a valid application ID before deleting.

---

## Task Tracker API Errors

The Task API (`/api/tasks`) follows the same error patterns as the Job Application API. Refer to the above examples, replacing `/api/jobs` with `/api/tasks` and adjusting field names as needed (`title`, `description` for tasks vs. `company`, `role` for applications).

---

## Testing Error Responses

### Using cURL

Test an invalid status filter:
```bash
curl -X GET "http://localhost:3000/api/jobs?status=INVALID"
```

Test POST with missing field:
```bash
curl -X POST "http://localhost:3000/api/jobs" \
  -H "Content-Type: application/json" \
  -d '{"role": "Backend Engineer"}'
```

Test PATCH with non-existent ID:
```bash
curl -X PATCH "http://localhost:3000/api/jobs/nonexistent-id/status" \
  -H "Content-Type: application/json" \
  -d '{"status": "INTERVIEW"}'
```

### Using VS Code REST Client

Create a `.http` or `.rest` file:
```http
### List with invalid status
GET http://localhost:3000/api/jobs?status=INVALID

### Create with missing company
POST http://localhost:3000/api/jobs
Content-Type: application/json

{
  "role": "Backend Engineer"
}

### Update non-existent app
PATCH http://localhost:3000/api/jobs/no-such-id/status
Content-Type: application/json

{
  "status": "INTERVIEW"
}
```

---

## Summary

- **Input validation is strict:** Empty strings, missing required fields, and invalid enums all return `400 Bad Request`.
- **Case-insensitive enums:** Status values like "interview", "INTERVIEW", "Interview" are all accepted.
- **Whitespace is trimmed:** Spaces around field values are automatically trimmed before validation.
- **Consistent error format:** All errors use the `{ "error": "message" }` JSON structure.
- **No stack traces:** All errors are caught and formatted by `GlobalExceptionHandler` — stack traces are never exposed.
