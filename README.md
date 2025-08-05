# Junie Lang Helper

An IntelliJ plugin that provides functionality to trigger Grammar-Kit's code generation actions programmatically through both an MCP server and a Unix domain socket interface. This plugin was written largely by Junie to test the tool out.

## Overview

Junie Lang Helper  is designed to help AI models interact with IntelliJ IDEA to generate parser and lexer code using the Grammar-Kit plugin. It provides two interfaces for triggering the "Generate Parser Code" and "Run JFlex Generator" actions programmatically, without needing to interact with the IDE's user interface:

1. An MCP server with HTTP endpoints
2. A Unix domain socket interface with bash script utilities


> [!NOTE]
> The MCP server is disabled until the Java MCP SDK adds support for Junie. This plugin is pretty bare-bones for now, but it gets the job done. This has only been tested on Linux.

## Features

- Hosts an MCP server on port 8090
- Provides a Unix domain socket interface at `/tmp/grammar-kit-backend.sock`

## Requirements

- IntelliJ IDEA 2025.1 or later
- Grammar-Kit plugin installed in the IDE
- Java 21 or later
- Unix-like operating system (Linux, macOS) for Unix domain socket functionality
  - Note: The MCP server works on all platforms including Windows

## Installation

1. Download the latest release from the [Releases](https://github.com/RubbaBoy/JunieIDEHelper/releases) page
2. In IntelliJ IDEA, go to Settings > Plugins > Install Plugin from Disk
3. Select the downloaded .zip file
4. Restart IntelliJ IDEA

## Usage

Once the plugin is installed and IntelliJ IDEA is running, both the MCP server and the Unix domain socket interface will start automatically. You can use either interface to trigger Grammar-Kit's code generation actions.

### With Junie

Junie can execute the code generation by running one of the `generate-*.sh` scripts. These scripts may be put anywhere on your system. To let Junie know about them, reference them in your guidelines file with absolute paths, such as:

```md
## Code Generation

After a .bnf or .flex file is modified and it is believed to work, they will need regeneration. This can be done by:

**For .bnf file:**: Run the command `/home/adam/.mcp/generate-parser.sh "absolute path to .bnf file"`
**For .flex file:**: Run the command `/home/adam/.mcp/generate-lexer.sh "absolute path to .flex file"`

The only argument to both commands is an absolute path to the file.
```

The following is an example of Junie using the tool to generate a .flex file, and verifying that the changes occurred:

<img src="screenshots/example_usage.png" width="500" alt="Example screenshot in Junie">

### Unix Domain Socket Interface

The Unix domain socket interface provides a more efficient way to trigger Grammar-Kit's code generation actions, especially for local development.

#### Using Bash Scripts

Two bash scripts are provided for easy interaction with the socket interface:

##### Generate Parser Code

```bash
./generate-parser.sh /path/to/your/grammar.bnf
```

##### Run JFlex Generator

```bash
./generate-lexer.sh /path/to/your/lexer.flex
```

#### Direct Socket Communication

You can also communicate directly with the socket using netcat:

```bash
echo "GENERATE_PARSER:file=/path/to/your/grammar.bnf" | nc -U /tmp/grammar-kit-backend.sock
echo "RUN_JFLEX:file=/path/to/your/lexer.flex" | nc -U /tmp/grammar-kit-backend.sock
```

### MCP Server

Currently, the MCP server is commented out in `GrammarKitService.java:51`. This is due to the official Java MCP SDK not supporting the MCP version that Junie supports, however I expect it to be fixed soon. For use with other clients, simply uncomment it.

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
