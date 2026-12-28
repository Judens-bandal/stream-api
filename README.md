# Stream API

See [Project structure and security flow](docs/ARCHITECTURE.md) for the feature
packages, registration and login, authorization sequence, and error logging.
See the [security flow diagrams](docs/SECURITY-FLOW.md) for a visual walkthrough.

Set `DB_USERNAME` and `DB_PASSWORD` in the environment before starting the
application or running integration tests. See the architecture documentation
for security configuration and database setup.

## Version bump

Run `./mvnw exec:exec@bump` from the project root (or `mvnw.cmd exec:exec@bump`
on Windows). It creates or updates `src/main/resources/version.json` with the
next version, the current time in Asia/Manila, and a link to the current Git
commit. The first version is `1.1`; after `1.99`, the next is `2.1`. Git, a
commit, and an `origin` remote are required. The file is included in subsequent
builds; commit it if the version should be retained.
