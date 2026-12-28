# Stream API

See [Project structure and security flow](docs/ARCHITECTURE.md) for the feature
packages, registration and login, authorization sequence, and error logging.
See the [security flow diagrams](docs/SECURITY-FLOW.md) for a visual walkthrough.

Set `DB_USERNAME` and `DB_PASSWORD` in the environment before starting the
application or running integration tests. See the architecture documentation
for security configuration and database setup.

## CI and Docker

The `ci` workflow runs on pull requests targeting `master`/`feature01`, pushes
to those branches, and manual dispatches. Pull-request branch filters refer to
the target branch, not the source branch. Merge the workflow into the default
branch to make its manual "Run workflow" button available.
It uses Java 17, an isolated MySQL 8.4 database, disposable test credentials, and
a generated test-only JWT key. `./mvnw -B -ntp clean verify` runs the tests and
packages the application; test reports are uploaded even when tests fail.

After tests pass on a push to `master`, CI builds the Docker image. To also
publish it as `<DOCKERHUB_USERNAME>/stream-api:<commit-sha>`, set the repository
Actions variable `DOCKERHUB_USERNAME` and secret `DOCKERHUB_TOKEN` (a Docker Hub
token with write access). If neither is configured, CI builds without publishing;
if only one is configured, the job fails. Pull requests never log in or publish
images. Docker Hub publishing does not require GitHub Packages permissions.

Build locally with `docker build -t stream-api .`. The image runs as a non-root
user on port 8081 and contains no `.env`, Git history, or local logs. Supply
`SPRING_DATASOURCE_URL`, `DB_USERNAME`, `DB_PASSWORD`, and a secure `JWT_SECRET`
at runtime; never use the workflow's disposable credentials in production.

## Version bump

Run `./mvnw exec:exec@bump` from the project root (or `mvnw.cmd exec:exec@bump`
on Windows). It creates or updates `src/main/resources/version.json` with the
next version, the current time in Asia/Manila, and a link to the current Git
commit. The first version is `1.1`; after `1.99`, the next is `2.1`. Git, a
commit, and an `origin` remote are required. The file is included in subsequent
builds; commit it if the version should be retained.
