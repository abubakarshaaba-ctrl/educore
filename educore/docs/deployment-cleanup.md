# Deployment cleanup

The application is installed by streaming selected paths from GitHub. Copying an archive does not automatically remove deleted files from existing installations. Known retired runtime files belong in `SelfDeployController::DEPRECATED_PATHS`; do not use blanket deletion of files absent from Git.

Removed artifacts include the temporary ASC debug endpoint, the historical SQL fixture, unused backend-only branding copies, and an empty PsySH history file. Initialize schemas with migrations or import a separately supplied database backup; SQL dumps and environment credentials must not be committed or placed in public folders.

Old deployed modules without current routes or provider references are retired explicitly. Uploaded documents, public storage links, verified Android APKs, generated frontend assets, active environment settings, and historical migrations are retained. The onboarding checklist partial is tracked because active onboarding views include it.

Operational cleanup moves ambiguous archives and inactive configuration copies to a private recovery directory outside the document root before permanent removal. Keep a manifest of original and recovery paths, and verify login, billing, onboarding, deployment and scheduler health after cleanup.
