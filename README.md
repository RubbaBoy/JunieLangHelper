# JunieIDEHelper

An IntelliJ plugin that hosts a Spring Boot server and provides functionality to trigger Grammar-Kit's code generation actions programmatically.

## Overview

JunieIDEHelper is designed to help AI models interact with IntelliJ IDEA to generate parser and lexer code using the Grammar-Kit plugin. It provides HTTP endpoints that allow external systems to trigger the "Generate Parser Code" and "Run JFlex Generator" actions programmatically, without needing to interact with the IDE's user interface.

## Features

- Hosts a Spring Boot server on port 8090 (configurable via `application.properties`)
- Provides HTTP endpoints for triggering Grammar-Kit's code generation actions
- Automatically starts the server when the plugin is loaded
- Handles file opening and action execution in the IDE

## Requirements

- IntelliJ IDEA 2025.1 or later
- Grammar-Kit plugin installed in the IDE
- Java 21 or later

## Installation

1. Download the latest release from the [Releases](https://github.com/yourusername/JunieIDEHelper/releases) page
2. In IntelliJ IDEA, go to Settings > Plugins > Install Plugin from Disk
3. Select the downloaded .zip file
4. Restart IntelliJ IDEA

## Usage

Once the plugin is installed and IntelliJ IDEA is running, the Spring Boot server will start automatically. You can then use the HTTP endpoints to trigger Grammar-Kit's code generation actions.

### Generate Parser Code

To generate parser code from a .bnf file, send a POST request to the `/api/grammar-kit/generate-parser` endpoint with the full path to the .bnf file in the request body:

```bash
curl -X POST -H "Content-Type: text/plain" --data "/path/to/your/grammar.bnf" http://localhost:8090/api/grammar-kit/generate-parser
```

> Note: The server port (8090) can be configured in `src/main/resources/application.properties`.

### Run JFlex Generator

To run the JFlex generator for a .flex file, send a POST request to the `/api/grammar-kit/run-jflex` endpoint with the full path to the .flex file in the request body:

```bash
curl -X POST -H "Content-Type: text/plain" --data "/path/to/your/lexer.flex" http://localhost:8090/api/grammar-kit/run-jflex
```

> Note: The server port (8090) can be configured in `src/main/resources/application.properties`.

## API Documentation

For detailed API documentation, see the [API Documentation](docs/api.md).

## Development

### Building from Source

1. Clone the repository
2. Open the project in IntelliJ IDEA
3. Build the project using Gradle:

```bash
./gradlew build
```

### Running the Plugin

1. Run the plugin in a development instance of IntelliJ IDEA:

```bash
./gradlew runIde
```

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## Acknowledgements

- [IntelliJ Platform SDK](https://plugins.jetbrains.com/docs/intellij/welcome.html)
- [Grammar-Kit Plugin](https://plugins.jetbrains.com/plugin/6606-grammar-kit)