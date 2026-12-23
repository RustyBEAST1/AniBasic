# 07 — Release Preparation

## Objective

Prepare a reproducible, documented and verified AniBasic release after the UI and backend overhaul.

## 1. Final code review

Review:
- All changed files.
- Unintended behavior changes.
- Dead code and duplicated implementations.
- TODOs and temporary debugging code.
- Logging of personal data or secrets.
- Hardcoded URLs and credentials.
- Threading and lifecycle behavior.
- Database migrations.
- Dependency changes.
- Accessibility regressions.

Do not remove existing features to simplify release work.

## 2. Versioning

Inspect current version name/code and repository conventions. Propose the next version based on the project's actual release policy. Do not invent a release number or overwrite versioning conventions without explanation.

Update:
- Version name/code.
- Changelog.
- README.
- Build instructions.
- Relevant technical documentation.

## 3. Build verification

Run the required test, lint and build tasks from `06_TESTING_QA.md`.

Build the appropriate APK variant. If release signing is configured, verify the setup without printing or exposing passwords, keystores or signing secrets.

Never create fake signing configuration or commit credentials.

## 4. Artifact verification

After building:
- Confirm the APK exists.
- Record its exact path.
- Record file size.
- Confirm package/application ID.
- Confirm version name and version code.
- Confirm build variant.
- Confirm signing status where safely verifiable.
- Install and launch it if a device/emulator is available.

Do not claim an APK was created unless the file is present.

## 5. Final report

Provide:
1. Version and commit.
2. Build variant.
3. Tests and lint results.
4. Build result.
5. Verified APK path.
6. Major UI changes.
7. Backend changes.
8. Performance measurements.
9. Known limitations.
10. Recommended next steps.

## 6. Release discipline

Do not force-push. Do not publish a GitHub release or upload artifacts unless explicitly authorized. Leave signing secrets and private account data untouched.
