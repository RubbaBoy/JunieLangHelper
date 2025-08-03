# JunieIDEHelper API Documentation

This document describes the API endpoints provided by the JunieIDEHelper plugin for triggering Grammar-Kit's code generation actions programmatically.

## Overview

The JunieIDEHelper plugin hosts a Spring Boot server that provides HTTP endpoints for triggering Grammar-Kit's code generation actions. The server runs on port 8090 by default (configurable via `application.properties`) and provides the following endpoints:

- `/api/grammar-kit/generate-parser`: Triggers the parser generation for a .bnf file
- `/api/grammar-kit/run-jflex`: Triggers the JFlex generator for a .flex file

## API Endpoints

### Generate Parser Code

Triggers the "Generate Parser Code" action for a BNF file, which is equivalent to clicking the "Generate Parser Code" button in the IDE.

**URL**: `/api/grammar-kit/generate-parser`

**Method**: `POST`

**Request Body**: Plain text containing the full path to the .bnf file

**Example Request**:
```
POST /api/grammar-kit/generate-parser HTTP/1.1
Host: localhost:8090
Content-Type: text/plain

/path/to/your/grammar.bnf
```

**Example Response**:
```
HTTP/1.1 200 OK
Content-Type: text/plain

Parser generation triggered for: /path/to/your/grammar.bnf
```

### Run JFlex Generator

Triggers the "Run JFlex Generator" action for a Flex file, which is equivalent to clicking the "Run JFlex Generator" button in the IDE.

**URL**: `/api/grammar-kit/run-jflex`

**Method**: `POST`

**Request Body**: Plain text containing the full path to the .flex file

**Example Request**:
```
POST /api/grammar-kit/run-jflex HTTP/1.1
Host: localhost:8090
Content-Type: text/plain

/path/to/your/lexer.flex
```

**Example Response**:
```
HTTP/1.1 200 OK
Content-Type: text/plain

JFlex generation triggered for: /path/to/your/lexer.flex
```

## Error Handling

If the specified file does not exist or the action cannot be performed, the server will still return a 200 OK response, but the action will not be performed. Error messages will be logged to the IDE's log file.

## Notes

- The server starts automatically when the plugin is loaded.
- The server runs on port 8090 by default (configurable in `src/main/resources/application.properties`).
- The plugin requires that the Grammar-Kit plugin is installed in the IDE.
- The plugin requires that a project is open in the IDE.
- The plugin will open the specified file in the editor before performing the action.
- The plugin will use the first open project if multiple projects are open.