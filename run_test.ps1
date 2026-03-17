$process = Start-Process -FilePath "mvnw.cmd" -ArgumentList "spring-boot:run" -PassThru -NoNewWindow -RedirectStandardError "server_err.txt" -RedirectStandardOutput "server_out.txt"
Start-Sleep -Seconds 20

try {
    $response = Invoke-RestMethod -Uri "http://localhost:8080/mcp" -Method Post -Body '{"jsonrpc":"2.0","id":1,"method":"initialize","params":{}}' -ContentType "application/json"
    $response | ConvertTo-Json -Depth 10 | Out-File "client_out.txt"
} catch {
    $_.Exception.Response | Out-File "client_err.txt"
}

Stop-Process -Id $process.Id -Force
