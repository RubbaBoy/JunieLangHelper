#!/bin/bash

# Script to generate parser code from a BNF file using the Grammar Kit Backend Server

# Check if a file path is provided
if [ $# -eq 0 ]; then
    echo "Error: No file path provided"
    echo "Usage: $0 <path-to-bnf-file>"
    exit 1
fi

# Get the file path
FILE_PATH="$1"

# Check if the file exists
if [ ! -f "$FILE_PATH" ]; then
    echo "Error: File not found: $FILE_PATH"
    exit 1
fi

# Get the absolute path
ABSOLUTE_PATH=$(realpath "$FILE_PATH")

# Socket details
SOCKET_PATH="/tmp/grammar-kit-backend.sock"
COMMAND="GENERATE_PARSER:file=$ABSOLUTE_PATH"

# Make the socket request
echo "Generating parser code for: $ABSOLUTE_PATH"
RESPONSE=$(echo "$COMMAND" | nc -U "$SOCKET_PATH")

# Check the response
if [[ "$RESPONSE" == SUCCESS* ]]; then
    echo "$RESPONSE"
    exit 0
else
    echo "$RESPONSE"
    exit 1
fi