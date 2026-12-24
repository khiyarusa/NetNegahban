# ADR 0001 — Android module shape at stage 02

## Context

`docs/01-architecture.md` shows a target multi-module Gradle layout (app, core-ui, core-data,
core-ffi, feature-*). Stage 02 starts the Android shell on a weak CI budget and a 2 GB local
build server. Every extra Gradle module adds configuration, KSP/lint overhead and CI wall time
before the architecture has enough code to enforce useful boundaries.

## Decision

Ship one Android application module (`android/app`) at stage 02 with package-level boundaries
mirroring the target modules:

- `com.netnegahban.app.core.*` — FFI facade, graph, platform/data adapters (later stages).
- `com.netnegahban.app.ui.theme` / `ui.components` — design system tokens and components.
- `com.netnegahban.app.ui.<feature>` — feature screens (screens never import each other's
  repositories/FFI directly; they receive state + lambdas).

Shell/architecture checks in CI guard the package direction (`scripts/ci/check-architecture.sh`).
The module split into `core-ui`, `core-data`, `core-ffi`, `feature-*` is revisited in stage 28
when performance/baseline-profile work measures build and startup costs; that split is an
optimization, not a product requirement.

## Consequences

- Faster, more reliable CI on weak runners; fewer moving parts for the first verified release.
- Feature isolation is enforced by package rules + code review rather than Gradle boundaries;
  accepted for 1.0, recorded here so it is not a silent deviation.
