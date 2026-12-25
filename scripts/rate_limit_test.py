import concurrent.futures
import requests
from collections import Counter

BASE_URL = "http://localhost:8080"

# Paste a fresh User A token here
TOKEN = "eyJ0eXAiOiJKV1QiLCJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIyIiwiaXNzIjoidGFza21hbmFnZXIiLCJpYXQiOjE3OTgwMTQ1MjYsImV4cCI6MTc5ODAxNTQyNiwicm9sZSI6IlVTRVIifQ.ISwnm1MbnNjgJeigvbwbhHxhObyyvA7BpBoKG-JH4AY"

def send_request(_):
    headers = {
        "Authorization": f"Bearer {TOKEN}"
    }

    try:
        response = requests.get(
            f"{BASE_URL}/api/tasks?limit=1",
            headers=headers,
            timeout=15
        )
        return response.status_code
    except requests.RequestException as error:
        return str(error)

with concurrent.futures.ThreadPoolExecutor(max_workers=20) as executor:
    results = list(executor.map(send_request, range(120)))

print("Total requests:", len(results))
print("Status codes:", dict(Counter(results)))