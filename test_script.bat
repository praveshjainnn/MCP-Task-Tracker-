@echo off
start "springboot" cmd /c "mvnw.cmd spring-boot:run > server_log.txt 2>&1"
timeout /t 15
curl -X POST http://localhost:8080/mcp -H "Content-Type: application/json" -d "{\\\"jsonrpc\\\":\\\"2.0\\\",\\\"id\\\":1,\\\"method\\\":\\\"tools/list\\\",\\\"params\\\":{}}" > test_response.txt 2>&1
for /f "tokens=5" %%a in ('netstat -ano ^| findstr :8080') do taskkill /F /PID %%a
