# Architecture Overview

This document describes the overall architecture, design patterns, and data flow of the Vibe Task Tracker.

---

## System Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                     Browser / Frontend                       │
│  (public/index.html — JavaScript, HTML, CSS)                │
└────────────────────┬────────────────────────────────────────┘
                     │
        HTTP/REST    │  (fetch API)
                     │
                     ▼
┌─────────────────────────────────────────────────────────────┐
│                  Spring Boot Backend (Port 3000)             │
│  ├─ @RestController layers (/api/jobs, /api/tasks)         │
│  ├─ GlobalExceptionHandler (error responses)                │
│  ├─ Service layer (business logic)                          │
│  ├─ Repository layer (data access)                          │
│  └─ Model layer (POJOs, Records)                            │
└────────────────────┬────────────────────────────────────────┘
                     │
                     ▼
        ┌───────────────────────────┐
        │  In-Memory Data Store     │
        │  (ConcurrentHashMap)      │
        │  ✓ JobApplications        │
        │  ✓ Tasks                  │
        └───────────────────────────┘
```

---

## Core Components

### 1. Frontend (Vanilla JavaScript SPA)

```
public/index.html
├── HTML Structure (semantic markup)
├── CSS Styling (inline, responsive design)
└── JavaScript
    ├── State management
    ├── API communication (fetch)
    ├── Event handling (form, buttons, filters)
    ├── DOM rendering (template literals)
    └── Error handling
```

**Responsibilities:**
- User interface (form input, status filters)
- API communication manager
- Real-time list updates and filtering
- Error display and validation feedback

---

### 2. REST API Layer

**Endpoint Structure:**
```
POST   /api/jobs               → Create application
GET    /api/jobs               → List all (with optional status filter)
GET    /api/jobs/{id}          → Get single
PUT    /api/jobs/{id}          → Update (partial)
PATCH  /api/jobs/{id}/status   → Change status only
DELETE /api/jobs/{id}          → Delete

POST   /api/tasks              → Create task
GET    /api/tasks              → List all
GET    /api/tasks/{id}         → Get single
PUT    /api/tasks/{id}         → Update
DELETE /api/tasks/{id}         → Delete
```

**HTTP Status Codes:**
- `200` — OK (GET, PUT, PATCH)
- `201` — Created (POST)
- `204` — No Content (DELETE)
- `400` — Bad Request (input validation failures)
- `404` — Not Found (resource doesn't exist)
- `500` — Internal Server Error (unhandled exceptions)

**Request/Response Format:**
```
Request:
  Content-Type: application/json
  Body: JSON object

Response:
  Content-Type: application/json
  Body: JSON object or array
  
Error Response:
  { "error": "Human-readable message" }
```

---

### 3. Controller Layer

**Package:** `com.vibetracker.controller`

```
JobApplicationController
├── HTTP Request/Response handling
├── Input validation (company, role, status)
├── Error throwing (ResponseStatusException)
└── Dependency: JobApplicationRepository

TaskController
├── Similar patterns to JobApplicationController
└── Dependency: TaskRepository

GlobalExceptionHandler
├── Catches all exceptions
├── Formats error responses
└── Returns consistent (error, status code) pairs
```

**Design Pattern:** Constructor Injection
```java
@RestController
public class JobApplicationController {
    private final JobApplicationRepository repository;
    
    // Constructor injection — never @Autowired field injection
    public JobApplicationController(JobApplicationRepository repository) {
        this.repository = repository;
    }
}
```

---

### 4. Service Layer (Optional)

Currently minimal. Controllers call repositories directly. If business logic grows:

```java
@Service
public class JobApplicationService {
    private final JobApplicationRepository repository;
    
    public JobApplication create(String company, String role, String notes) {
        // Validate, enrich, log, etc.
        return repository.save(new JobApplication(company, role, notes));
    }
}
```

---

### 5. Repository Layer

**Package:** `com.vibetracker.repository`

```
JobApplicationRepository
├── Store: ConcurrentHashMap<String, JobApplication>
├── Methods:
│   ├── findAll(status) — Returns sorted list
│   ├── findById(id) — Returns Optional
│   ├── save(app) — Create/update
│   └── deleteById(id) — Remove
└── Sorting: Always by appliedAt descending (newest first)

TaskRepository
├── Similar structure to JobApplicationRepository
└── Store: ConcurrentHashMap<String, Task>
```

**Why ConcurrentHashMap?**
- Thread-safe without explicit synchronization
- O(1) average lookup, insertion, deletion
- In-memory, so perfect for workshop (no DB complexity)

**Note:** This is *not* a JPA/Spring Data repository. For production, replace with:
```java
public interface JobApplicationRepository extends JpaRepository<JobApplication, String> {
    List<JobApplication> findByStatus(JobApplicationStatus status);
}
```

---

### 6. Model Layer

**Package:** `com.vibetracker.model`

```
JobApplication (POJO)
├── id (String, UUID)
├── company (String)
├── role (String)
├── status (JobApplicationStatus enum)
├── notes (String)
├── appliedAt (Instant)
├── updatedAt (Instant)
└── All getters/setters

JobApplicationStatus (Enum)
├── APPLIED
├── INTERVIEW
├── OFFER
└── REJECTED

Task (POJO)
├── id (String, UUID)
├── title (String)
├── description (String)
├── completed (boolean)
├── createdAt (Instant)
├── updatedAt (Instant)
└── All getters/setters
```

**Design Choices:**
- **UUID (String):** Unique, distributed-friendly, no database required
- **Instant:** UTC timestamps, serializes to ISO-8601 in JSON
- **Enums:** Type-safe status values; compiler prevents typos
- **All fields final where possible:** Immutability within bounds

---

## Data Flow

### Creating a Job Application

```
1. Frontend (UI)
   ↓
   User fills form: company="Acme", role="Backend", notes="Referral"
   User clicks "Add Application"
   ↓

2. Frontend (JavaScript)
   ↓
   form.submit event → validateInputs() → api.create(company, role, notes)
   ↓

3. Network (HTTP)
   ↓
   POST /api/jobs
   Content-Type: application/json
   {"company": "Acme", "role": "Backend", "notes": "Referral"}
   ↓

4. Backend (Controller)
   ↓
   JobApplicationController.create()
   ├─ Parse JSON body → Map<String, String>
   ├─ Extract company, role, notes
   ├─ Validate (non-empty company and role)
   └─ Call repository.save(new JobApplication(...))
   ↓

5. Backend (Repository)
   ↓
   JobApplicationRepository.save()
   ├─ Generate UUID id
   ├─ Set status = APPLIED, appliedAt = now, updatedAt = now
   ├─ Store in ConcurrentHashMap
   └─ Return application object
   ↓

6. Backend (Controller Response)
   ↓
   ResponseEntity.status(201).body(application)
   ↓

7. Network (HTTP)
   ↓
   HTTP 201 Created
   Content-Type: application/json
   {
     "id": "550e8400-e29b-41d4-a716-446655440000",
     "company": "Acme",
     "role": "Backend",
     "status": "APPLIED",
     "notes": "Referral",
     "appliedAt": "2026-04-05T11:35:42Z",
     "updatedAt": "2026-04-05T11:35:42Z"
   }
   ↓

8. Frontend (JavaScript)
   ↓
   Response.json() → api.create() returns application object
   ├─ Form reset
   ├─ loadApplications(currentFilter) — fetch and re-render
   └─ UI updates with new card in list
```

---

### Changing Application Status

```
1. Frontend (UI)
   ↓
   User clicks status dropdown on card
   Selects "INTERVIEW"
   ↓

2. Frontend (JavaScript)
   ↓
   select.change event → api.updateStatus(id, "INTERVIEW")
   ↓

3. Network (HTTP)
   ↓
   PATCH /api/jobs/{id}/status
   Content-Type: application/json
   {"status": "INTERVIEW"}
   ↓

4. Backend (Controller)
   ↓
   JobApplicationController.updateStatus()
   ├─ Parse status from body
   ├─ Validate (required, valid enum)
   ├─ Call parseStatus("INTERVIEW", true) → JobApplicationStatus.INTERVIEW
   └─ Call repository.findById(id) → update status → repository.save()
   ↓

5. Backend (Repository)
   ↓
   application.setStatus(INTERVIEW)
   application.setUpdatedAt(now)
   store.put(id, application) — overwrite in map
   Return updated application object
   ↓

6. Network (HTTP Response)
   ↓
   HTTP 200 OK
   {...updated application with new status...}
   ↓

7. Frontend (JavaScript)
   ↓
   loadApplications(currentFilter) — re-render list
   └─ Card color changes based on new status
```

---

### Filtering Applications

```
1. Frontend (UI)
   ↓
   User clicks "Interview" tab
   ↓

2. Frontend (JavaScript)
   ↓
   button.click event → loadApplications("INTERVIEW")
   ↓

3. Network (HTTP)
   ↓
   GET /api/jobs?status=INTERVIEW
   ↓

4. Backend (Controller)
   ↓
   JobApplicationController.getAll(status="INTERVIEW")
   ├─ parseStatus("INTERVIEW", false) → JobApplicationStatus.INTERVIEW
   └─ Call repository.findAll(INTERVIEW)
   ↓

5. Backend (Repository)
   ↓
   JobApplicationRepository.findAll(INTERVIEW)
   ├─ Stream all applications from map
   ├─ Filter: a.getStatus() == INTERVIEW
   ├─ Sort: by appliedAt descending
   └─ Return List<JobApplication>
   ↓

6. Network (HTTP Response)
   ↓
   HTTP 200 OK
   [
     {...app1 with status=INTERVIEW...},
     {...app2 with status=INTERVIEW...}
   ]
   ↓

7. Frontend (JavaScript)
   ↓
   renderApplications(filteredList) — update DOM with only matching cards
```

---

## Error Handling Flow

```
1. User submits form with empty company field
   ↓
   
2. Frontend JavaScript: no validation (relies on backend)
   POST /api/jobs with {"role": "Backend", notes: ""}
   ↓

3. Backend Controller
   JobApplicationController.create()
   ├─ Extract body.get("company") → null
   ├─ Check: if (company == null || company.trim().isEmpty())
   └─ throw new ResponseStatusException(400, "company is required")
   ↓

4. GlobalExceptionHandler catches ResponseStatusException
   @ExceptionHandler(ResponseStatusException.class)
   public ResponseEntity<Map<String, String>> handleResponseStatus(ex)
   ├─ Extract status code: 400
   ├─ Extract reason: "company is required"
   └─ Return ResponseEntity.status(400).body({"error": "company is required"})
   ↓

5. HTTP Response
   HTTP 400 Bad Request
   {"error": "company is required"}
   ↓

6. Frontend JavaScript
   if (!response.ok) {
     const {error} = await response.json()
     alert(`Error: ${error}`)
   }
   ↓

7. User sees: "Error: company is required"
```

---

## Concurrency & Thread Safety

### Design Approach

```
┌─────────────────────────────────────┐
│  Tomcat Thread Pool (10-20 threads) │
│  Each HTTP request = one thread     │
└────────────┬────────────────────────┘
             │
         Each thread might call:
         │
         ├─ JobApplicationRepository.findAll()
         ├─ JobApplicationRepository.save()
         ├─ JobApplicationRepository.findById()
         └─ JobApplicationRepository.deleteById()
             │
             ▼
         ConcurrentHashMap
         (Thread-safe, no locking needed)
```

**Why ConcurrentHashMap?**
- Multiple threads access the store simultaneously (concurrent HTTP requests)
- `ConcurrentHashMap` uses segment-level locking (fine-grained)
- No explicit `synchronized` blocks needed
- O(1) average performance

**Example Thread Safety:**
```java
// Thread 1: GET /api/jobs?status=INTERVIEW
// Thread 2: POST /api/jobs
// Thread 3: PATCH /api/jobs/{id}/status

// All three call repository methods simultaneously
// ConcurrentHashMap handles thread safety internally
```

---

## Performance Characteristics

| Operation | Time | Space | Notes |
|-----------|------|-------|-------|
| Create application | O(1) | O(1) | Hashmap insert |
| Get by ID | O(1) | O(1) | Hashmap lookup |
| List all | O(n) | O(n) | Scan + sort by appliedAt |
| Filter by status | O(n) | O(m) | Scan + filter + sort (m = matches) |
| Delete | O(1) | O(1) | Hashmap remove |
| Update | O(1) | O(1) | Hashmap get + put |

**For 1000 applications:**
- Get by ID: < 1ms
- List all: 5-10ms (due to sort)
- Filter: 2-5ms (depends on filter selectivity)

**Scale Limits:**
- In-memory limit: ~100MB per 10k applications
- Practical limit: ~50k applications before notice slowdown
- For production: switch to database (PostgreSQL, MongoDB, etc.)

---

## Extension Points

### Adding a New Endpoint

```java
@RestController
@RequestMapping("/api/jobs")
public class JobApplicationController {

    // New: Search by company name
    @GetMapping("/search")
    public List<JobApplication> searchByCompany(@RequestParam String query) {
        return repository.findAll(null).stream()
            .filter(app -> app.getCompany().toLowerCase().contains(query.toLowerCase()))
            .toList();
    }
}
```

### Adding Business Logic

```java
@Service
public class JobApplicationService {
    
    public JobApplicationStats getStats() {
        List<JobApplication> all = repository.findAll(null);
        return new JobApplicationStats(
            all.size(),
            all.stream().filter(a -> a.getStatus() == INTERVIEW).count(),
            // etc.
        );
    }
}
```

### Switching to Database

```java
// Replace in-memory repository:
public interface JobApplicationRepository extends JpaRepository<JobApplication, String> {
    List<JobApplication> findByStatus(JobApplicationStatus status);
}

// Spring Data handles SQL, transactions, connection pooling
```

---

## Configuration & Properties

**`src/main/resources/application.properties`**

```properties
# Server
server.port=3000
spring.application.name=vibe-task-tracker

# Logging
logging.level.com.vibetracker=DEBUG
logging.level.org.springframework.web=INFO

# Future: database
# spring.datasource.url=jdbc:postgresql://localhost:5432/vibe
# spring.jpa.hibernate.ddl-auto=update
```

---

## Deployment

### Local Development
```bash
./mvnw spring-boot:run
# http://localhost:3000
```

### Build JAR
```bash
./mvnw clean package
java -jar target/vibe-task-tracker-1.0.0.jar
```

### Docker (Future)
```dockerfile
FROM eclipse-temurin:21-jdk
COPY target/vibe-task-tracker.jar app.jar
ENTRYPOINT ["java","-jar","app.jar"]
```

---

## Next Steps for Scale

1. **Database:** PostgreSQL with Spring Data JPA
2. **Validation:** Bean Validation (@Valid, @NotBlank)
3. **Authentication:** Spring Security + Entra ID
4. **Caching:** Redis for frequently accessed data
5. **Async:** CompletableFuture, @Async for long operations
6. **Monitoring:** Application Insights, structured logging
7. **Testing:** Unit tests (JUnit 5), integration tests (@WebMvcTest)
