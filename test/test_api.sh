#!/bin/bash

# Test script for JunieIDEHelper API endpoints

# Configuration
# Note: The server port (8090) can be configured in src/main/resources/application.properties
SERVER_URL="http://localhost:8090"

# Get the directory of this script
SCRIPT_DIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" && pwd )"

# Use the example files by default
BNF_FILE_PATH="$SCRIPT_DIR/example.bnf"
FLEX_FILE_PATH="$SCRIPT_DIR/example.flex"

# Function to test an endpoint
test_endpoint() {
    local endpoint=$1
    local file_path=$2
    local description=$3
    
    echo "Testing $description..."
    echo "Endpoint: $endpoint"
    echo "File path: $file_path"
    
    # Send the request
    response=$(curl -s -X POST -H "Content-Type: text/plain" --data "$file_path" "$SERVER_URL$endpoint")
    
    # Print the response
    echo "Response: $response"
    echo ""
}

# Print header
echo "==================================="
echo "JunieIDEHelper API Test Script"
echo "==================================="
echo ""

# Test the generate-parser endpoint
test_endpoint "/api/grammar-kit/generate-parser" "$BNF_FILE_PATH" "Generate Parser Code"

# Test the run-jflex endpoint
test_endpoint "/api/grammar-kit/run-jflex" "$FLEX_FILE_PATH" "Run JFlex Generator"

echo "Tests completed."