# AI Task Manager

A Java 17 + Spring Boot task management application with AI-powered task suggestion and breakdown capabilities.

AI development transcript:
https://chatgpt.com/share/6a0e915d-e4d0-83ea-8018-c05f20f54a35

This project was built as part of a backend engineering take-home assessment focused on:
- REST API design
- Spring Boot architecture
- AI integration
- Validation and testing
- Agentic AI-assisted software development

---

# Features

## CRUD Task Management

Supports complete task lifecycle management:

- Create tasks
- View all tasks
- View a single task
- Update tasks
- Delete tasks

Each task contains:

- `id`
- `title`
- `description`
- `dueDate`
- `priority`
- `status`

---

## AI-Powered Endpoints

### `POST /tasks/suggest`

Converts natural language into a structured task object.

### Example Input

```text
remind me to submit the project requirements to Professor IV before this Friday
```

### Example Output

```json
{
  "title": "Submit Project Requirements",
  "description": "Submit project requirements to Professor IV",
  "dueDate": "2026-05-22",
  "priority": "HIGH",
  "status": "TODO"
}
```

The generated task is **not automatically persisted**.

Instead:
1. The AI response is displayed
2. The task form is auto-populated
3. The user reviews/modifies it
4. The user explicitly saves it

This avoids unsafe automatic persistence from LLM-generated output.

---

### `POST /tasks/{id}/breakdown`

Generates actionable subtasks for an existing task.

### Example Output

```json
{
  "subtasks": [
    "Gather all required documents",
    "Draft the requirements document",
    "Review the document for completeness",
    "Submit the final version"
  ]
}
```

---

# Tech Stack

| Technology | Purpose |
|---|---|
| Java 17 | Language |
| Spring Boot 3.5.x | Backend framework |
| Spring MVC | REST APIs |
| Spring Data JPA | Persistence |
| H2 Database | In-memory database |
| Jackson | JSON serialization/deserialization |
| JUnit 5 | Testing |
| Mockito | Unit mocking |
| OpenAI API | AI integration |

---

# Architecture

The application follows a layered MVC architecture with a dedicated AI integration layer.

```text
Controller Layer
    ↓
Service Layer
    ↓
Repository Layer
    ↓
H2 Database

AI Controller
    ↓
AI Service
    ↓
LlmClient abstraction
    ↓
OpenAI API
```

---

# Package Structure

```text
com.eulerity.taskmanager
│
├── ai
│   ├── LlmClient
│   ├── OpenAiLlmClient
│   ├── LlmRequest
│   ├── LlmResponse
│   └── JsonObjectExtractor
│
├── config
│   └── LlmConfig
│
├── controller
│   ├── TaskController
│   ├── AiTaskController
│   ├── ApiError
│   └── GlobalExceptionHandler
│
├── domain
│   ├── Task
│   ├── Priority
│   └── Status
│
├── dto
│   ├── TaskRequest
│   ├── TaskResponse
│   ├── SuggestRequest
│   ├── SuggestResponse
│   └── BreakdownResponse
│
├── exception
│   ├── TaskNotFoundException
│   └── LlmClientException
│
├── repository
│   └── TaskRepository
│
└── service
    ├── TaskService
    └── AiTaskSuggestionService
```

---

# Design Decisions

## Why DTOs?

DTOs were used to:
- isolate API contracts from persistence models
- validate incoming requests
- prevent exposing JPA entities directly
- provide cleaner response shapes

---

## Why Separate AI Layer?

AI functionality was intentionally separated from CRUD functionality.

This provides:
- cleaner architecture
- easier testing
- easier future model replacement
- clear separation between deterministic logic and probabilistic AI behavior

---

## Why Use `LlmClient` Abstraction?

The AI service depends on an interface rather than directly depending on OpenAI.

Benefits:
- easy mocking in tests
- decoupled AI provider implementation
- future extensibility

---

## Why AI Suggestions Are Not Auto-Saved

LLM output can be:
- incorrect
- hallucinated
- incomplete

Therefore:
- AI endpoints only generate suggestions
- the user must explicitly review and save

This keeps persistence deterministic and safe.

---

# Validation Strategy

Validation exists at multiple layers.

## Request Validation

Bean Validation is used on incoming DTOs.

Examples:
- title required
- max title length
- max description length
- priority required

---

## AI Output Validation

AI responses are validated through:
- JSON extraction
- DTO deserialization
- enum validation
- structured parsing

Malformed or invalid AI responses fail safely.

---

# JSON Extraction Strategy

LLMs sometimes return:

```text
Sure! Here's the JSON:

{ ... }

Let me know if you'd like changes.
```

To handle this safely, the application uses a custom:

```text
JsonObjectExtractor
```

It:
- extracts the first JSON object
- supports nested braces
- supports escaped quotes
- ignores prose outside JSON

---

# Error Handling

Centralized exception handling is implemented using:

```text
@RestControllerAdvice
```

Errors return consistent JSON responses.

### Example

```json
{
  "status": 404,
  "error": "Not Found",
  "message": "Task not found with id: 10",
  "path": "/tasks/10"
}
```

---

# AI Failure Handling

AI provider failures return:

```text
502 Bad Gateway
```

instead of generic 500 errors.

Internal exception details are logged server-side while clients receive safe generic messages.

---

# Frontend

A lightweight frontend is included at:

```text
src/main/resources/static/index.html
```

Built using:
- plain HTML
- embedded CSS
- vanilla JavaScript
- Fetch API

The UI supports:
- viewing and managing tasks
- triggering AI task suggestions
- displaying the structured AI JSON output before saving
- auto-populating the task form from the AI response

No frontend framework or build tooling is required.

---

# Running the Application

## Prerequisites

- Java 17
- Internet access

---

## Configure OpenAI API Key

Set your API key as an environment variable.

### macOS/Linux

```bash
export OPENAI_API_KEY=your_api_key
```

### Windows

```bash
set OPENAI_API_KEY=your_api_key
```

---

## Important Note

The application still starts without an API key.

- CRUD endpoints work normally
- AI endpoints will return an error until a key is configured

---

# Start the Application

```bash
./mvnw spring-boot:run
```

Then open:

```text
http://localhost:8080
```

---

# Run Tests

```bash
./mvnw test
```

---

# H2 Database Console

Available at:

```text
http://localhost:8080/h2-console
```

JDBC URL:

```text
jdbc:h2:mem:taskdb
```

Username:

```text
sa
```

Password:

```text
leave blank
```

---

# API Endpoints

## CRUD

| Method | Endpoint |
|---|---|
| POST | `/tasks` |
| GET | `/tasks` |
| GET | `/tasks/{id}` |
| PUT | `/tasks/{id}` |
| DELETE | `/tasks/{id}` |

---

## AI

| Method | Endpoint |
|---|---|
| POST | `/tasks/suggest` |
| POST | `/tasks/{id}/breakdown` |

---

# Example Requests

## Create Task

```http
POST /tasks
```

```json
{
  "title": "Prepare presentation",
  "description": "Prepare quarterly review presentation",
  "dueDate": "2026-05-25",
  "priority": "HIGH",
  "status": "TODO"
}
```

---

## AI Suggest

```http
POST /tasks/suggest
```

```json
{
  "input": "remind me to submit project requirements before Friday"
}
```

---

# Testing Strategy

The project contains:

## Unit Tests

- `TaskServiceTest`
- `AiTaskSuggestionServiceTest`

These validate:
- business logic
- happy paths for each `TaskService` method
- AI parsing
- AI relative date correction
- validation rules
- failure scenarios

---

## Integration Tests

- `TaskControllerIntegrationTest`
- `AiTaskControllerIntegrationTest`

These validate:
- Spring Boot wiring
- real HTTP endpoints
- H2 integration
- validation responses
- AI endpoint behavior

---

# Tradeoffs and Limitations

## Frontend Event Handling

The frontend currently uses inline `onclick` handlers for dashboard actions.

This keeps the UI simple for take-home scope, but event delegation with data attributes would be safer and more scalable in production.

---

## AI Date Interpretation

Relative dates like:
- "this Friday"
- "tomorrow"

are resolved using prompt instructions, the current date, and deterministic backend correction for common relative dates.

This guards against common LLM temporal mistakes before the structured task response is returned.

---

## No Authentication

Authentication and authorization were intentionally excluded to match assignment scope.

---

# AI Development Workflow

This project was intentionally built using an agentic AI workflow.

The development process involved:
- architecture discussions
- iterative prompt refinement
- code generation
- validation
- debugging
- testing feedback loops
- tradeoff analysis

The included transcript demonstrates:
- directing the model
- correcting implementation issues
- refining architecture decisions
- validating generated code

---

# Submission Notes

- No API keys are included in the repository
- The project builds and runs with a single command
- All tests pass successfully (`28` tests passing with `./mvnw test`)
- The AI transcript is included separately as required by the assignment
