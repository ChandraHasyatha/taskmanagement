#!/usr/bin/env python3
"""Create local demo JWTs for expired-token and wrong-issuer Postman cases."""
import argparse
import base64
import hashlib
import hmac
import json
import os
import time


def b64(data: bytes) -> str:
    return base64.urlsafe_b64encode(data).rstrip(b"=").decode("ascii")


def token(user_id: int, issuer: str, secret: str, lifetime: int, role: str) -> str:
    now = int(time.time())
    header = b64(json.dumps({"alg": "HS256", "typ": "JWT"}, separators=(",", ":")).encode())
    claims = b64(json.dumps({"sub": str(user_id), "iss": issuer, "iat": now,
                             "exp": now + lifetime, "role": role}, separators=(",", ":")).encode())
    message = f"{header}.{claims}".encode("ascii")
    signature = b64(hmac.new(secret.encode(), message, hashlib.sha256).digest())
    return f"{header}.{claims}.{signature}"


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--user-id", required=True, type=int)
    parser.add_argument("--issuer", default=os.getenv("JWT_ISSUER", "taskmanager-local"))
    parser.add_argument("--lifetime-seconds", type=int, default=-60)
    parser.add_argument("--role", choices=["USER", "ADMIN"], default="USER")
    args = parser.parse_args()
    secret = os.getenv("JWT_SECRET")
    if not secret or len(secret.encode()) < 32:
        raise SystemExit("Set JWT_SECRET to the same 32+ byte value used by the API.")
    if args.user_id <= 0:
        raise SystemExit("--user-id must be positive.")
    print(token(args.user_id, args.issuer, secret, args.lifetime_seconds, args.role))


if __name__ == "__main__":
    main()
