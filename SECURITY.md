# Security policy

## Reporting a vulnerability

Do not post exploitable vulnerabilities, private workout exports, health data, or credentials in public issues. Use GitHub's private vulnerability reporting for this repository when available.

## Contributor pre-push checklist

- [ ] Run a local secret scan (for example, `gitleaks dir --redact .`) and inspect every finding before pushing.
- [ ] Never commit keystores, signing passwords, API keys, access tokens, or real user backups. Keep release-signing material outside the repository and CI logs.
- [ ] Use HTTPS catalog URLs only. Configure `FITPULSE_CATALOG_URL` together with an exact `FITPULSE_CATALOG_ALLOWED_HOSTS` entry; do not use wildcard hosts or disable URL/checksum validation.
- [ ] Check screenshots, test fixtures, and generated files for real names, workout history, health values, or other personal data.
- [ ] Run `./gradlew assembleDebug lintDebug testDebugUnitTest` and review `git diff --check` before pushing.

The app does not upload profiles, workouts, Health Connect data, or exports. The optional catalog feature downloads public reference data only.
