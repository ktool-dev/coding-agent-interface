# Coding Agent

A Kotlin Multiplatform interface for coding agents with pluggable backends. Use the same
`CodingAgent` API whether you are talking to an [OpenCode](https://github.com/opencode-ai/opencode)
server over HTTP, running the [Pi](https://github.com/earendil-works/pi-coding-agent) CLI in RPC
mode, or building your own backend.

## Modules

| Module | Description |
|--------|-------------|
| `libraries/core` | Generic `CodingAgent` interface, request/result types, process lifecycle, installation/distribution, and shared exceptions. |
| `libraries/opencode` | OpenCode backend. Downloads and starts OpenCode distributions and provides an HTTP `CodingAgent` implementation. |
| `libraries/pi` | Pi backend. Installs the `@earendil-works/pi-coding-agent` npm package locally and runs `pi --mode rpc` for request/response and streaming. |
| `applications/example-jvm` | Example CLI demonstrating the request/response and streaming APIs with `demo`, `opencode`, and `pi` backends. |

## Core API

The `CodingAgent` interface is the entry point. It provides both a synchronous-style request/response
method and a streaming method that emits events such as text deltas and tool calls.

```kotlin
interface CodingAgent {
    suspend fun execute(request: AgentRequest): AgentResult
    fun executeStream(request: AgentRequest): Flow<AgentEvent>
}
```

### Request/response

```kotlin
val agent: CodingAgent = OpenCodeHttpAgent()
val result = agent.execute(AgentRequest(prompt = "Refactor this class"))
println(result.text)
println(result.sessionId) // reuse in a follow-up request
```

### Streaming

```kotlin
agent.executeStream(AgentRequest(prompt = "Refactor this class", streaming = true))
    .collect { event ->
        when (event) {
            is AgentEvent.TextDelta -> print(event.delta)
            is AgentEvent.ToolCallStarted -> println("[tool started] ${event.name}")
            is AgentEvent.ToolCallFinished -> println("[tool finished] ${event.result}")
            is AgentEvent.ReasoningDelta -> print("[thinking] ${event.delta}")
            is AgentEvent.Status -> println("[status] ${event.message}")
            is AgentEvent.Finished -> println("[finished] ${event.result.sessionId}")
        }
    }
```

Collect a stream into a plain result with the `toAgentResult()` helper.

```kotlin
val result = agent.executeStream(request).toAgentResult()
```

## Running the example

The `applications/example-jvm` CLI can run against a demo backend, OpenCode, or Pi.

```bash
# In-memory demo backend
./gradlew :example-jvm:run --args="demo"

# OpenCode server (requires a running server at OPENCODE_BASE_URL)
./gradlew :example-jvm:run --args="opencode 'Refactor this function'"

# Pi CLI (requires `pi` on PATH or set PI_EXECUTABLE)
./gradlew :example-jvm:run --args="pi 'Write a unit test'"
```

Environment variables:

- `OPENCODE_BASE_URL` — OpenCode server base URL (defaults to `http://127.0.0.1:4096`).
- `PI_EXECUTABLE` — Pi CLI executable (defaults to `pi`).

## Building and testing

```bash
./gradlew build
./gradlew test
```

Run tests for a single module:

```bash
./gradlew :core:test
./gradlew :opencode:test
./gradlew :pi:test
```

## Adding a new backend

1. Create a new module under `libraries/` (or `integrations/`). The module name becomes the Gradle
   project name automatically.
2. Add `api(project(":core"))` to `commonMain.dependencies`.
3. Implement `CodingAgent` and any backend-specific distribution/install logic.
4. Add tests under `src/commonTest` or `src/jvmTest` using Kotest.
5. Register the module with Maven publishing by copying the `mavenPublishing` block from an existing
   library.

See `libraries/opencode` and `libraries/pi` for reference implementations.

## Project structure

```text
├── applications/
│   └── example-jvm/          # Example CLI application
├── libraries/
│   ├── core/                  # Core multiplatform API
│   ├── opencode/              # OpenCode backend
│   └── pi/                    # Pi backend
├── docs/
│   └── specs/                 # Design specs
├── build.gradle.kts
├── settings.gradle.kts
└── gradle/libs.versions.toml
```

## Design notes

- The core module is backend-agnostic. It intentionally avoids UI concepts and provider-specific
  serialization.
- `executeStream` has a default implementation that delegates to `execute`, so existing backends
  continue to work without change.
- `AgentRequest.parameters` is a backend-escape-hatch for provider-specific options such as
  `temperature` or `maxTokens` without polluting the core type.

## License

Apache License, Version 2.0
