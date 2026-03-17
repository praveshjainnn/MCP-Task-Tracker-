@echo off
curl -s -X POST http://localhost:8080/mcp ^
  -H "Content-Type: application/json" ^
  -d @%1