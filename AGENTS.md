# AGENTS.md

This file contains context and conventions for AI agents working on the
`coding-agent` Kotlin Multiplatform project.

## Project overview

This project defines a generic `CodingAgent` interface and provides several backends:

- `core` — shared interfaces and process abstractions.
- `opencode` — HTTP backend for OpenCode, plus distribution download/install logic.
- `pi` — process-based backend for the Pi coding agent CLI using JSONL RPC.
- `example-jvm` — small JVM CLI demonstrating the APIs.

All library modules are published to Maven Central as `dev.ktool:coding-agent-<module>:<version>`.

## Build and test

Run the full build and test suite:

```bash
./gradlew build
```

Run tests for a specific module:

```bash
./gradlew :core:test
./gradlew :opencode:test
./gradlew :pi:test
./gradlew :example-jvm:test
```

Run the example CLI:

```bash
./gradlew :example-jvm:run --args="demo"
./gradlew :example-jvm:run --args="opencode 'Refactor this function'"
./gradlew :example-jvm:run --args="pi 'Write a unit test'"
```

## Module structure

Library modules are located under `libraries/` and application modules under `applications/`.
Gradle discovers them automatically in `settings.gradle.kts`:

```kotlin
val projectTypeDirs = listOf("libraries", "applications", "integrations")
```

Do not add an explicit `include(...)` in `settings.gradle.kts` for new modules; place them in the
appropriate directory and the build will pick them up.

## Coding conventions

- Use Kotlin official code style (`kotlin.code.style=official` in `gradle.properties`).
- Prefer `commonMain` implementations for shared logic; use `jvmMain`/`nativeMain`/`posixMain`/`mingwMain`
  only for platform-specific code.
- Keep the `core` module backend-agnostic. Do not add provider-specific serialization or UI concepts
  to `core`.
- Use `public` visibility only when needed; internal helpers should be `internal`.
- Document public API with KDoc.
- Add new functionality to the common source set first, then add platform-specific implementations only
  when required.

## Adding a new backend

1. Create a new directory under `libraries/` or `integrations/`.
2. Add a `build.gradle.kts` that:
   - Applies the Kotlin Multiplatform plugin.
   - Declares `api(project(":core"))` in `commonMain.dependencies`.
   - Declares backend dependencies (Ktor, npm wrappers, etc.) in the appropriate source sets.
   - Copies the Maven publishing block from `libraries/core/build.gradle.kts` and updates the
     `description`.
3. Implement `CodingAgent` in `commonMain/kotlin/dev/ktool/codingagent/<backend>/`.
4. Add backend-specific DTOs, exceptions, and installation/distribution classes as needed.
5. Add tests in `src/jvmTest/kotlin/dev/ktool/codingagent/<backend>/`.
6. Reference the backend from the example CLI if it makes sense.

## Testing

Tests use **Kotest** with the JUnit5 runner. Use the BDD helpers from `dev.ktool:kotest-bdd` for
feature-style tests.

Example test command:

```bash
./gradlew :core:jvmTest
```

When adding a new public API or fixing a bug, add or update tests in the affected module.

## Common pitfalls

- `settings.gradle.kts` scans directories automatically. Do not manually add `include(...)` unless you
  are adding a top-level project type.
- Native process integration is incomplete in some places (`pi` has a native stub that throws at
  runtime). Only implement it if you are working on native support.
- The `AgentRequest.parameters` field is intentionally a `Map<String, JsonElement>` escape-hatch; do
  not add provider-specific fields to `AgentRequest` unless they are genuinely cross-backend.
- Streaming is opt-in via `AgentRequest.streaming`; backends must still support the non-streaming
  `execute(request)` method.

## Key files

| File | Purpose |
|------|---------|
| `libraries/core/src/commonMain/kotlin/dev/ktool/codingagent/CodingAgent.kt` | Core interface and streaming helpers. |
| `libraries/core/src/commonMain/kotlin/dev/ktool/codingagent/AgentRequest.kt` | Request type. |
| `libraries/core/src/commonMain/kotlin/dev/ktool/codingagent/AgentResult.kt` | Result type. |
| `libraries/core/src/commonMain/kotlin/dev/ktool/codingagent/AgentEvent.kt` | Streaming event types. |
| `libraries/core/src/commonMain/kotlin/dev/ktool/codingagent/AgentDistribution.kt` | Distribution/install base class. |
| `libraries/opencode/src/commonMain/kotlin/dev/ktool/codingagent/opencode/OpenCodeHttpAgent.kt` | OpenCode HTTP agent. |
| `libraries/pi/src/commonMain/kotlin/dev/ktool/codingagent/pi/PiAgent.kt` | Pi RPC agent. |
| `docs/specs/001-streaming-events-api.md` | Streaming API design spec. |

## Communication and publishing

- Keep the README and this file updated when changing project structure, build configuration, or public
  API.
- Library modules publish to Maven Central via `com.vanniktech.maven.publish`. Coordinate version bumps
  in `gradle.properties`.
- Do not commit secrets or signing keys.
