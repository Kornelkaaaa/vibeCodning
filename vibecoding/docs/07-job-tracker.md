# Job Application Tracker

A feature built on top of the Vibe Task Tracker scaffold. Tracks job applications through the hiring pipeline.

## What was built

| File | Purpose |
|------|---------|
| `src/main/java/com/vibetracker/model/JobApplicationStatus.java` | Enum with 4 statuses: `APPLIED`, `INTERVIEW`, `OFFER`, `REJECTED` |
| `src/main/java/com/vibetracker/model/JobApplication.java` | POJO model with `id`, `company`, `role`, `status`, `notes`, `appliedAt`, `updatedAt` |
| `src/main/java/com/vibetracker/repository/JobApplicationRepository.java` | In-memory store using `ConcurrentHashMap`, supports filtering by status |
| `src/main/java/com/vibetracker/controller/JobApplicationController.java` | REST controller at `/api/jobs` |
| `public/index.html` | Vanilla JS frontend — replaced the original task tracker |

---

## API Endpoints

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/api/jobs` | List all applications. Optional `?status=APPLIED` filter |
| `GET` | `/api/jobs/{id}` | Get a single application |
| `POST` | `/api/jobs` | Create a new application |
| `PUT` | `/api/jobs/{id}` | Update company, role, or notes |
| `PATCH` | `/api/jobs/{id}/status` | Change the status only |
| `DELETE` | `/api/jobs/{id}` | Delete an application |

### POST /api/jobs — request body
```json
{
  "company": "Acme Corp",
  "role": "Backend Engineer",
  "notes": "Applied via LinkedIn"
}
```

### PATCH /api/jobs/{id}/status — request body
```json
{ "status": "INTERVIEW" }
```

Valid status values: `APPLIED`, `INTERVIEW`, `OFFER`, `REJECTED`

---

## How it was built — step by step

### Step 1 — Status enum (`JobApplicationStatus.java`)
Defines the four pipeline stages as an enum. Using an enum instead of a plain string means the compiler catches typos and the API rejects invalid values with a clear 400 error.

### Step 2 — Model (`JobApplication.java`)
Plain POJO following the same conventions as `Task.java`:
- `UUID` generated on construction
- Status defaults to `APPLIED` — every new application starts here
- `appliedAt` and `updatedAt` are `Instant` (UTC timestamps)

### Step 3 — Repository (`JobApplicationRepository.java`)
Same `ConcurrentHashMap` pattern as `TaskRepository`. The `findAll` method accepts a nullable status — `null` means "return everything", a specific value filters the stream.

### Step 4 — Controller (`JobApplicationController.java`)
Follows the same `@RestController` / `@RequestMapping` pattern. Key design choices:
- `PATCH /{id}/status` is a dedicated endpoint so the UI only needs to send one field when changing status
- `parseStatus()` is a private helper used by both the filter query param and the PATCH body, avoiding duplicated validation logic

### Step 5 — Frontend (`public/index.html`)
- Two-row add form: company + role on row 1, notes + submit on row 2
- Filter tabs across the top (All / Applied / Interview / Offer / Rejected)
- Each job card shows company, role, a colour-coded status `<select>` (change directly in the list), optional notes, and applied date
- Status colour legend: blue = applied, yellow = interview, green = offer, red = rejected
- Summary bar at the bottom counts totals per status

---

## Running the app

```bash
./mvnw spring-boot:run
```

Open `http://localhost:3000` — requires Java 21+.
