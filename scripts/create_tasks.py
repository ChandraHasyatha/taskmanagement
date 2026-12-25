import requests
import uuid
import time
BASE_URL = "http://localhost:8080"

# Paste your fresh User A token here
TOKEN = "eyJ0eXAiOiJKV1QiLCJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIyIiwiaXNzIjoidGFza21hbmFnZXIiLCJpYXQiOjE3OTgwMTU3NTYsImV4cCI6MTc5ODAxNjY1Niwicm9sZSI6IlVTRVIifQ.Kzkt9fEu2u9fu_D37GdpoaL8hf1SLCr1fkua6YZMTEA"
headers = {
    "Authorization": f"Bearer {TOKEN}",
    "Content-Type": "application/json",
}

created = 0
failed = 0
for i in range(83):
    status = "TODO" if i < 26 else "IN_PROGRESS"

    task = {
        "title": f"Review Preparation Extra Task {i + 1}",
        "description": f"Task created for system design review - extra {i + 1}",
        "status": status,
        "userId": 2,
        "dueDate": "2026-12-27",
        "dueTime": "18:00:00"
    }

    headers["Idempotency-Key"] = str(uuid.uuid4())
    try:
        response = requests.post(
            f"{BASE_URL}/api/tasks",
            json=task,
            headers=headers,
            timeout=15
        )
        if response.status_code in (200, 201):
            created += 1
            print(f"Created extra task {i + 1}: {status}")
        else:
            failed += 1
            print(f"Failed extra task {i + 1}: {response.status_code}")

    except requests.RequestException as error:
        failed += 1
        print(f"Request error: {error}")

    time.sleep(2.5)

print("\nFinished")
print("Created:", created)
print("Failed:", failed)
print("Failed:", failed)