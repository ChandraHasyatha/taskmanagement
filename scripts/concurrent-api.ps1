param(
    [string]$BaseUrl = "http://localhost:8080",
    [Parameter(Mandatory = $true)][string]$Token,
    [int]$ConcurrentCreates = 20,
    [int]$RateLimitRequests = 80,
    [int]$ThrottleLimit = 100
)

$key = [guid]::NewGuid().ToString()
$createResults = 1..$ConcurrentCreates | ForEach-Object -Parallel {
    $body = '{"title":"Concurrent idempotency demo","description":"same request","status":"TODO","userId":2}'
    $headers = @{ Authorization = "Bearer $using:Token"; "Idempotency-Key" = $using:key }
    $response = Invoke-WebRequest -Uri "$using:BaseUrl/api/tasks" -Method POST -Headers $headers `
        -ContentType "application/json" -Body $body -SkipHttpErrorCheck
    $taskId = $null
    if ($response.Content) { try { $taskId = ($response.Content | ConvertFrom-Json).id } catch { } }
    [pscustomobject]@{ Status = [int]$response.StatusCode; TaskId = $taskId }
} -ThrottleLimit $ThrottleLimit

$uniqueIds = @($createResults | Where-Object TaskId | Select-Object -ExpandProperty TaskId -Unique)
Write-Output "Concurrent create responses: $($createResults.Count); status codes: $(($createResults.Status | Group-Object | ForEach-Object { "$($_.Name)=$($_.Count)" }) -join ', ')"
Write-Output "Unique task IDs for one shared Idempotency-Key: $($uniqueIds.Count)"

$rateResults = 1..$RateLimitRequests | ForEach-Object -Parallel {
    $headers = @{ Authorization = "Bearer $using:Token" }
    $response = Invoke-WebRequest -Uri "$using:BaseUrl/api/tasks?limit=1" -Method GET `
        -Headers $headers -SkipHttpErrorCheck
    [int]$response.StatusCode
} -ThrottleLimit $ThrottleLimit

$rateCounts = $rateResults | Group-Object | Sort-Object Name | ForEach-Object { "$($_.Name)=$($_.Count)" }
Write-Output "Rate-limit request status codes: $($rateCounts -join ', ')"
if ($rateResults -notcontains 429) {
    Write-Warning "No 429 observed. Increase -RateLimitRequests or lower API_RATE_LIMIT_BURST."
}
