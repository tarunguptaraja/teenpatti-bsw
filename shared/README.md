# Shared Module (`shared/`)

This is the Kotlin Multiplatform (KMP) module for cross-platform business logic.

## Targets

- Android (`androidTarget`)
- iOS (`iosX64`, `iosArm64`, `iosSimulatorArm64`)

## Source sets

- `commonMain`: shared business/domain code
- `androidMain`: Android-specific implementations
- `iosMain`: iOS-specific implementations

## Local build commands

From repository root:

```bash
./gradlew :shared:check
./gradlew :shared:assemble
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64
```
