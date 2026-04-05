# Contributing Guide

This guide is for workshop participants who want to extend or modify the Vibe Task Tracker.

---

## Setup for Development

### Prerequisites
- Java 21+
- Maven 3.3.4+ (bundled as `mvnw`)
- Git
- A text editor or IDE (VS Code, IntelliJ)

### Clone & Prepare
```bash
git clone https://github.com/your-repo/vibe-task-tracker.git
cd vibe-task-tracker

# Build
./mvnw clean install

# Run
./mvnw spring-boot:run

# Open http://localhost:3000
```

---

## Project Structure

```
vibe-task-tracker/
├── .github/
│   ├── copilot-instructions.md        # Coding rules for GitHub Copilot
│   └── agents/                        # Agent profiles (api-dev, code-reviewer, etc.)
├── docs/                              # All documentation
│   ├── 01-ask-mode.md
│   ├── 02-plan-mode.md
│   ├── 03-agent-mode.md
│   ├── 04-copilot-instructions.md
│   ├── 05-agent-profiles.md
│   ├── 06-mcp-tooling.md
│   ├── 07-job-tracker.md              # Job Application feature
│   ├── 08-api-error-reference.md      # Error codes & messages
│   ├── 09-testing-guide.md            # Testing & QA
│   ├── 10-frontend-guide.md           # Frontend architecture
│   └── 11-architecture-overview.md    # System design
├── public/
│   └── index.html                     # Frontend (HTML + CSS + JS)
├── src/
│   ├── main/java/com/vibetracker/
│   │   ├── VibeTaskTrackerApplication.java    # Spring Boot entry point
│   │   ├── controller/
│   │   │   ├── JobApplicationController.java
│   │   │   ├── TaskController.java
│   │   │   ├── HealthController.java
│   │   │   ├── FaviconController.java
│   │   │   └── GlobalExceptionHandler.java
│   │   ├── model/
│   │   │   ├── JobApplication.java
│   │   │   ├── JobApplicationStatus.java
│   │   │   └── Task.java
│   │   └── repository/
│   │       ├── JobApplicationRepository.java
│   │       └── TaskRepository.java
│   └── test/java/com/vibetracker/
│       ├── VibeTaskTrackerApplicationTests.java
│       └── controller/TaskControllerTests.java
├── pom.xml                            # Maven configuration
├── mvnw / mvnw.cmd                    # Maven wrapper (no separate install)
├── README.md                          # Main project overview
├── PLAN.md                            # Example AI-generated plan
├── RECREATE-PROMPT.md                 # Prompt to recreate this project
└── .gitignore                         # (Git ignores)
```

---

## Coding Conventions

All conventions are documented in `.github/copilot-instructions.md`. Here's a quick summary:

### Java Code Style

**File Naming:**
- Classes: `PascalCase` (e.g., `JobApplicationController.java`)
- Packages: `lowercase.lowercase` (e.g., `com.vibetracker.controller`)

**Code Formatting:**
- **Constructor Injection:** Always; never use `@Autowired` on fields
- **Final Variables:** Prefer `final` for immutability
- **Method Size:** Keep methods small (one responsibility per method)
- **Comments:** Explain *why*, not *what*

**Example:**
```java
@RestController
@RequestMapping("/api/jobs")
public class JobApplicationController {
    
    // ✓ Constructor injection
    private final JobApplicationRepository repository;
    
    public JobApplicationController(JobApplicationRepository repository) {
        this.repository = repository;
    }
    
    // ✓ Small method, clear purpose
    @GetMapping
    public List<JobApplication> getAll(@RequestParam(required = false) String status) {
        JobApplicationStatus parsed = parseStatus(status, false);
        return repository.findAll(parsed);
    }
    
    // ✓ Private helper extracted for reuse
    private JobApplicationStatus parseStatus(String value, boolean required) {
        // ...
    }
}
```

### Records & POJOs

```java
// Option 1: Record (Java 16+) — preferable for simple data
public record JobStats(int total, int interviews, int offers) {}

// Option 2: POJO with explicit getters/setters (used here)
public class JobApplication {
    private String id;
    private String company;
    // ... getters/setters
}
```

### HTTP Status Codes

- `200 OK` — Success (GET, PUT, PATCH)
- `201 CREATED` — Created (POST)
- `204 NO CONTENT` — Deleted (DELETE)
- `400 BAD REQUEST` — Validation error
- `404 NOT FOUND` — Resource missing
- `500 INTERNAL SERVER ERROR` — Unexpected error

```java
// ✓ Correct status codes
@PostMapping
public ResponseEntity<JobApplication> create(@RequestBody Map<String, String> body) {
    return ResponseEntity.status(HttpStatus.CREATED).body(app);
}

@DeleteMapping("/{id}")
@ResponseStatus(HttpStatus.NO_CONTENT)
public void delete(@PathVariable String id) { }

// ✗ Wrong
throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Invalid input");
// ✓ Right
throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid input");
```

---

## Common Tasks

### Add a New API Endpoint

1. **Plan:** What does it do? What HTTP method? What's the path?
   
   Example: `GET /api/jobs/stats` — return counts per status

2. **Add route to controller:**
   ```java
   @GetMapping("/stats")
   public Map<String, Long> getStats() {
       List<JobApplication> all = repository.findAll(null);
       return Map.of(
           "APPLIED", all.stream().filter(a -> a.getStatus() == APPLIED).count(),
           "INTERVIEW", all.stream().filter(a -> a.getStatus() == INTERVIEW).count(),
           "OFFER", all.stream().filter(a -> a.getStatus() == OFFER).count(),
           "REJECTED", all.stream().filter(a -> a.getStatus() == REJECTED).count()
       );
   }
   ```

3. **Test with cURL:**
   ```bash
   curl http://localhost:3000/api/jobs/stats
   ```

4. **Update frontend** (if needed):
   ```javascript
   async function loadStats() {
       const response = await fetch('/api/jobs/stats');
       const stats = await response.json();
       console.log(stats);
   }
   ```

---

### Add a New Field to Job Application

1. **Edit model** (`JobApplication.java`):
   ```java
   public class JobApplication {
       private String id;
       private String company;
       private String role;
       private String salaryRange;  // NEW
       // ... rest of fields
       
       // Constructor
       public JobApplication(String company, String role, String notes, String salaryRange) {
           this.id = UUID.randomUUID().toString();
           this.company = company;
           this.role = role;
           this.salaryRange = salaryRange;  // NEW
           // ...
       }
       
       // Getter/Setter
       public String getSalaryRange() { return salaryRange; }
       public void setSalaryRange(String salaryRange) { this.salaryRange = salaryRange; }
   }
   ```

2. **Update controller** (`JobApplicationController.java`):
   ```java
   @PostMapping
   public ResponseEntity<JobApplication> create(@RequestBody Map<String, String> body) {
       // ... existing validation ...
       String salary = body.get("salaryRange");  // NEW
       JobApplication app = new JobApplication(company, role, notes, salary);
       return ResponseEntity.status(HttpStatus.CREATED).body(repository.save(app));
   }
   ```

3. **Update frontend** (`public/index.html`):
   ```html
   <!-- Add input to form -->
   <input id="salary" type="text" placeholder="Salary range (optional)" />
   
   <!-- Add to card display -->
   <p class="salary">${app.salaryRange}</p>
   
   <!-- Update form submission -->
   const salary = document.getElementById('salary').value.trim();
   await api.create(company, role, notes, salary);
   ```

---

### Write a Test

**Unit Test Example** (`src/test/java/com/vibetracker/controller/JobApplicationControllerTests.java`):

```java
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class JobApplicationControllerTests {
    
    @Test
    public void testCreateValidApplication() {
        // Arrange
        JobApplicationRepository repo = new JobApplicationRepository();
        JobApplicationController controller = new JobApplicationController(repo);
        Map<String, String> body = new HashMap<>();
        body.put("company", "Acme Corp");
        body.put("role", "Backend Engineer");
        
        // Act
        ResponseEntity<JobApplication> response = controller.create(body);
        
        // Assert
        assertEquals(201, response.getStatusCodeValue());
        assertEquals("Acme Corp", response.getBody().getCompany());
    }
    
    @Test
    public void testCreateMissingCompany() {
        // Arrange
        JobApplicationRepository repo = new JobApplicationRepository();
        JobApplicationController controller = new JobApplicationController(repo);
        Map<String, String> body = new HashMap<>();
        body.put("role", "Backend Engineer");  // Missing company
        
        // Act & Assert
        assertThrows(ResponseStatusException.class, () -> controller.create(body));
    }
}
```

Run it:
```bash
./mvnw test -Dtest=JobApplicationControllerTests
```

---

### Debug an Issue

1. **Check logs:**
   ```bash
   ./mvnw spring-boot:run | grep ERROR
   ```

2. **Use debugger in VS Code:**
   - Install Extension Pack for Java
   - Set breakpoint, then click Run → Start Debugging
   - Step through code

3. **Check API responses:**
   ```bash
   curl -i http://localhost:3000/api/jobs  # Include headers (-i)
   ```

4. **Browser console:**
   - Open DevTools (F12)
   - Check Console tab for JavaScript errors
   - Check Network tab for failed requests

---

### Run Compilation Check

```bash
./mvnw clean compile
```

No errors means the code compiles (but doesn't run yet).

---

### Build for Deployment

```bash
# Create a JAR file
./mvnw clean package -DskipTests

# JAR is in target/
java -jar target/vibe-task-tracker-1.0.0.jar
```

---

## GitHub Copilot Workflow

### Ask Mode (Learning)

You want to understand how something works? Ask Copilot:

1. Open Copilot Chat (Ctrl+I)
2. Type: `How does the JobApplicationController validate company names?`
3. Copilot explains the code based on `.github/copilot-instructions.md`

### Plan Mode (Planning)

You want to add a feature? Use Plan mode:

1. Type: `Plan an endpoint to export all jobs as CSV`
2. Copilot creates a step-by-step plan referencing your conventions
3. Review & refine the plan with Copilot
4. Once satisfied, switch to Agent mode

### Agent Mode (Implementation)

Let Copilot implement the plan:

1. Paste the plan into Agent mode
2. Copilot edits files, runs tests, fixes errors
3. You review and approve changes
4. Copilot submits as a commit/PR

---

## Code Review Checklist

Before submitting a PR, verify:

- [ ] Code compiles: `./mvnw clean compile`
- [ ] Tests pass: `./mvnw test`
- [ ] No unused imports
- [ ] Constructor injection (no `@Autowired` fields)
- [ ] Proper HTTP status codes (201 for POST, 204 for DELETE, etc.)
- [ ] Error handling via `ResponseStatusException` or `@ExceptionHandler`
- [ ] Comments explain *why*, not *what*
- [ ] Variable/method names in `camelCase`, classes in `PascalCase`
- [ ] Frontend changes reflected in backend API (if applicable)
- [ ] No hardcoded values (magic numbers, API keys)

---

## Useful Commands

```bash
# Compile
./mvnw clean compile

# Test
./mvnw test

# Run app
./mvnw spring-boot:run

# Build JAR
./mvnw clean package

# Format code (if plugin configured)
./mvnw spring-javaformat:apply

# Check dependencies
./mvnw dependency:tree

# Run specific test
./mvnw test -Dtest=TaskControllerTests#testGetTask
```

---

## Troubleshooting

### Port 3000 Already in Use
```bash
# Find process on port 3000
lsof -i :3000  # macOS/Linux
netstat -ano | findstr :3000  # Windows

# Kill it
kill -9 <PID>  # macOS/Linux
taskkill /PID <PID> /F  # Windows
```

### Maven Wrapper Not Found
```bash
# On Windows
mvn clean compile  # Use `mvn` if `mvnw` doesn't work

# Or re-download wrapper
curl https://raw.githubusercontent.com/apache/maven-wrapper/master/.mvn/maven-wrapper.jar -o .mvn/maven-wrapper.jar
```

### Tests Fail
```bash
# Run with verbose output
./mvnw test -X

# Run single test in isolation
./mvnw test -Dtest=JobApplicationControllerTests -DforkMode=never
```

### Frontend Not Updating
- Hard refresh browser: Ctrl+Shift+R (or Cmd+Shift+R on Mac)
- Check public/index.html is being served (check Network tab in DevTools)
- Ensure Spring Boot is running

---

## Resources

- **Spring Boot Docs:** https://spring.io/projects/spring-boot
- **Java 21 Guide:** https://openjdk.org/projects/jdk/21/
- **REST Best Practices:** https://restfulapi.net/
- **HTTP Status Codes:** https://httpwg.org/specs/rfc9110.html#status.codes
- **This Project:** Check `.github/copilot-instructions.md` for all conventions

---

## Getting Help

- **Stuck on an error?** Post the full error message in a chat/forum
- **Want feedback?** Open a PR with your changes; describe what you did
- **Have an idea?** File an issue describing the feature
- **Questions?** Ask Copilot in Ask mode first, then ask the team

---

## Appreciation

Thank you for contributing to Vibe Task Tracker! Your improvements help make this workshop more valuable for everyone. 🎉
