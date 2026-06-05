#!/usr/bin/env python3
"""Verify Android Retrofit ApiService routes match docs/api/openapi.json."""

import json
import re
import sys
from pathlib import Path

HTTP_METHODS = {"GET", "POST", "PUT", "PATCH", "DELETE"}
ROUTE_RE = re.compile(r'@(GET|POST|PUT|PATCH|DELETE)\(\s*"([^"]+)"\s*\)')
PARAM_RE = re.compile(r"\{[^/}]+\}")


def normalize(path: str) -> str:
    clean = path.strip()
    if not clean.startswith("/"):
        clean = "/" + clean
    return PARAM_RE.sub("{}", clean).rstrip("/")


def load_openapi_routes(spec_path: Path) -> set[tuple[str, str]]:
    data = json.loads(spec_path.read_text(encoding="utf-8"))
    routes: set[tuple[str, str]] = set()
    for path, ops in data.get("paths", {}).items():
        norm = normalize(path)
        for method in ops.keys():
            upper = method.upper()
            if upper in HTTP_METHODS:
                routes.add((upper, norm))
    return routes


def extract_android_routes(kt_path: Path) -> list[tuple[str, str]]:
    text = kt_path.read_text(encoding="utf-8")
    return [(m.group(1), "/" + m.group(2).lstrip("/")) for m in ROUTE_RE.finditer(text)]


def main() -> int:
    root = Path(sys.argv[1]).resolve() if len(sys.argv) > 1 else Path(__file__).resolve().parents[2]
    spec_path = root / "docs" / "api" / "openapi.json"
    if not spec_path.is_file():
        print(f"FAIL: missing {spec_path}. Run `mise run openapi-export` first.")
        return 1

    documented = load_openapi_routes(spec_path)
    targets = [
        ("buyer", root / "android-app/buyer/src/main/java/com/example/deuktemsiru_buyer/data/remote/ApiService.kt"),
        ("seller", root / "android-app/seller/src/main/java/com/example/deuktemsiru_seller/data/remote/ApiService.kt"),
    ]

    missing: list[str] = []
    checked = 0
    for label, path in targets:
        if not path.is_file():
            print(f"FAIL: missing {path}")
            return 1
        routes = extract_android_routes(path)
        for method, route in routes:
            checked += 1
            if (method, normalize(route)) not in documented:
                missing.append(f"  - [{label}] {method} {route}")

    # Also verify token refresh endpoint used in common/AuthenticatedClient.kt
    checked += 1
    if ("POST", "/api/v1/auth/refresh") not in documented:
        missing.append("  - [common] POST /api/v1/auth/refresh")

    if missing:
        print(f"FAIL: {len(missing)} Android API route(s) missing from {spec_path.relative_to(root)}:")
        print("\n".join(missing))
        return 1

    print(f"OK: verified {checked} Android API route(s) against {spec_path.relative_to(root)} ({len(documented)} OpenAPI operations)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
