# DONE: pin to Chronicle 19.283.0

Artifacts verified: `docker manifest inspect cratis/chronicle:19.283.0-development` OK; Maven Central `io.cratis:chronicle-contracts:19.283.0` pom HTTP 200.

## Changes
- `Source/build.gradle.kts` default `chronicleContractsVersion` 19.281.0 -> 19.283.0 (no local/SNAPSHOT workaround remains; no lock files in this repo).
- `.github/workflows/build.yml` service image -> `cratis/chronicle:19.283.0-development`.
- Docs (external-services.md, captures.md) and spec KDoc: "release after 19.281.0"/"19.282.0 or later" -> 19.283.0.
- Defect-ish: removed a compiler warning (`ExternalServiceBuilder.kt` unused expression in the ManagedIdentity branch -> `Unit`).
- origin/main fetched and merged: already up to date.

## Run
- Pulled and ran `cratis/chronicle:19.283.0-development` (container `chronicle-kotlin-pin`, port 35100; removed afterwards), health OK.
- With `CHRONICLE_INTEGRATION_CONNECTION_STRING` pointing at it: `./gradlew build --max-workers=2` (whole workspace incl. apiCheck, tests, samples) -> BUILD SUCCESSFUL. All test results: 2114 tests, 6 skipped, 0 failures.
- Kernel specs, none skipped: GrpcExternalServiceSinkKernelTests 1, HttpExternalServiceSinkKernelTests 3, ExternalServiceSecretsKernelTests 5 (secrets, secret headers/values, paging capture acceptance), ExternalServiceIdempotencyKernelTests 4 -- all pass. The 4 earlier "kernel-drift" failures no longer fail.

## Gaps
- A capture cycle with paging against a live feed is still only proven at acceptance/rejection level.
- A pre-existing "Cast is redundant" warning in Samples/Kotlin/Console Main.kt:252 is untouched.
