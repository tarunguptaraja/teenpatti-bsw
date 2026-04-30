# Contracts

Single source of truth for all API contracts between server, Android client, and website.

## Contents

```
contracts/
├── openapi/
│   └── v1.yaml          ← REST API spec (OpenAPI 3.0)
└── websocket/
    └── protocol.md      ← WebSocket message types and flow
```

## Why This Exists

When server and Android live in the same monorepo, keeping API contracts in a dedicated folder ensures:
- AI coding agents reference the same spec regardless of which component they are working on
- Breaking changes to the API are visible in one place
- Android developers can read what the server exposes without reading Go code
- Server developers can see what the Android client expects without reading Kotlin code

## Updating Contracts

1. Change the OpenAPI spec or protocol doc in a PR
2. `contracts.yml` CI lints the OpenAPI spec automatically on every PR
3. Implement the change in `server/` and `android/` in the same PR or follow-up PRs

## Linting the OpenAPI Spec Locally

```bash
npx @stoplight/spectral-cli lint contracts/openapi/v1.yaml --ruleset spectral:oas
```
