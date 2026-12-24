# Releasing Refiller

The release version is `version=` in `gradle.properties`. Pushing a tag `vX.Y.Z` that equals it
builds one jar per Minecraft version and publishes them to GitHub, Modrinth and CurseForge.

## Supported versions

Each Stonecutter node in `settings.gradle.kts` builds one jar from the same sources.

| Node | Jar | Minecraft range |
| --- | --- | --- |
| `26.3-fabric` | `refiller-X.Y.Z+26.3.jar` | `>=26.3 <26.4-` |
| `26.4.1-fabric` | `refiller-X.Y.Z+26.4.1.jar` | `>=26.4.1 <26.5-` |

Per-version dependencies live in `gradle.properties`, keyed by Minecraft version
(`fabric_api_26.4.1`). Code that differs between versions sits behind `//? if >=26.4 {` guards.

## Building locally

- `./gradlew chiseledBuild` builds every jar into `versions/<node>/build/libs/` and runs the unit
  tests and GameTests on every node.
- `./gradlew :26.4.1-fabric:build` builds one node; `./gradlew :26.4.1-fabric:runClient` starts its
  dev client. Neither needs the active node switched.
- Dev runs and unit tests run with FastStats off. Pass `-Pfaststats` to `runClient` or `runServer` to
  send for real (`-Pfaststats=false` keeps it off); the project token is in
  `src/main/resources/META-INF/faststats/refiller.token`. `runServer` sends from its second start, and
  `runGameTest` never sends, because both count a fresh run directory as a first run.
- `.sc_active_version` is `26.3-fabric` in git. After `./gradlew "Set active project to 26.4.1-fabric"`,
  run `./gradlew "Reset active project"` before committing, so the guarded code is committed in its
  26.3 state.

## Cutting a release

1. In `CHANGELOG.md`, rename `## [Unreleased]` to `## [X.Y.Z] - YYYY-MM-DD`, add an empty
   `## [Unreleased]` above it, and update the links at the bottom. The workflow publishes that
   section as the release notes and fails when it is empty.
2. Set `version=X.Y.Z` in `gradle.properties`.
3. Run `./gradlew chiseledBuild` and check `versions/*/build/libs/` holds one jar per node.
4. Commit `chore: release X.Y.Z`, then tag it: `git tag -a vX.Y.Z -m "vX.Y.Z"`.
5. Push the branch, then the tag: `git push origin main` and `git push origin vX.Y.Z`.

The workflow checks that the tag equals `gradle.properties` and points at the commit it builds,
runs every test, publishes to Modrinth and CurseForge, and creates the GitHub Release last. A
GitHub Release with every jar attached means every store publish succeeded.

## Secrets

| Secret | Use |
| --- | --- |
| `MODRINTH_TOKEN` | Required. Modrinth publish. |
| `CURSEFORGE_API_KEY` | Required. CurseForge publish. |
| `DISCORD_WEBHOOK` | Optional. Posts the release to Discord. |

## Dry runs and reruns

- **Dry run**: Actions, Release, Run workflow with `dry_run`. It builds, tests and uploads the jars
  as a workflow artifact, and publishes nothing.
- **Rerun**: Run workflow from the tag with `force_publish` publishes again, for a run that failed
  partway. A pushed tag is never moved; a broken release gets the next patch version.

## Adding a Minecraft version

1. Add a `# --- <mc> ---` block to `gradle.properties` with `fabric_loader`, `fabric_api`,
   `modmenu`, `cloth` and `faststats_fabric` for that version. For `faststats_fabric`, check
   `https://repo.faststats.dev/releases/dev/faststats/metrics/fabric/maven-metadata.xml` for a build
   named after the exact version first, then take the build whose `fabric.mod.json` minecraft range
   contains it (`<sdk>+mc26.4` covers 26.4.1).
2. Add `version("<mc>-fabric", "<mc>").buildscript = "build.fabric.gradle.kts"` in
   `settings.gradle.kts`.
3. Run `./gradlew chiseledBuild --continue`, add guards where the API moved, and start the new
   node's client once with `runClient`, since client mixins only fail at startup.
4. Update the README requirements, the table above and `CHANGELOG.md`.
