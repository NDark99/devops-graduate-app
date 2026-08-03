# DevOps Graduate Project — Application

This repository is a public fork of
[`jenkins-docs/simple-java-maven-app`](https://github.com/jenkins-docs/simple-java-maven-app),
extended into a complete CI/CD project. The application is a small HTTP service
written in Java 21, built with Maven, and packaged as a Docker image.

## Project repositories

This project is split into two public repositories:

- [Application and CI/CD](https://github.com/NDark99/devops-graduate-app)
- [Infrastructure and monitoring](https://github.com/NDark99/devops-graduate-infrastructure)

## Project scope

- test and build the application after every push to any branch,
- publish the image to GitHub Container Registry (GHCR),
- automatically deploy `main` to a local virtual machine,
- send pipeline result notifications by email,
- expose health and Prometheus metrics endpoints,
- monitor the application, host, and containers in Grafana,
- evaluate and route infrastructure alerts with Alertmanager,
- aggregate container logs with Loki and Promtail,
- manage the deployment idempotently with Terraform.

The demonstration script and answers to common defense questions are available
in [`docs/DEFENSE.md`](docs/DEFENSE.md).

## Architecture

```mermaid
flowchart LR
    Dev["Developer"] -->|git push| GH["GitHub"]
    GH --> GA["GitHub Actions"]
    GA -->|mvn verify| Tests["Tests and build"]
    Tests -->|docker push| GHCR[("GHCR")]
    GA -->|main only| Runner["Runner in local VM"]
    Runner --> TF["Terraform + Docker"]
    GHCR -->|docker pull| TF
    TF --> App["Java application"]
    Prom["Prometheus"] -->|/metrics| App
    Node["node-exporter"] --> Prom
    Cad["cAdvisor"] --> Prom
    Prom --> Grafana["Grafana"]
    Prom --> Alert["Alertmanager"]
    App -->|stdout| Promtail["Promtail"]
    Promtail --> Loki["Loki"]
    Loki --> Grafana
    GA --> Email["GitHub email notification"]
```

## Endpoints

| Endpoint | Purpose |
|---|---|
| `GET /` | operations dashboard with links to local project services |
| `GET /api/info` | application information, deployed version, and timestamp as JSON |
| `GET /health` | health check for Docker and the deployment pipeline |
| `GET /metrics` | application metrics in Prometheus format |

## Local development

Requirements: Java 21 and Maven 3.9.9 or newer.

```bash
mvn clean verify
java -jar target/my-app-1.0-SNAPSHOT.jar
```

The application is available at `http://localhost:8080`.

Run it with Docker:

```bash
docker compose up --build -d
curl http://localhost:8080/health
docker compose down
```

## CI/CD pipeline

The workflow is defined in `.github/workflows/ci-cd.yml`.

### Push to any branch

1. Check out the source code.
2. Configure Java 21.
3. Run `mvn clean verify`.
4. Build the Docker image.
5. Publish branch and immutable SHA tags to GHCR.
6. GitHub sends an email notification with the workflow result.

Example image tags:

```text
ghcr.io/USERNAME/devops-graduate-app:feature-monitoring
ghcr.io/USERNAME/devops-graduate-app:sha-012345...
```

### Push to `main`

After a successful build, the `deploy` job runs on the self-hosted runner inside
the local VM. It checks out the infrastructure repository and executes
`terraform plan` followed by `terraform apply`. Terraform pulls the new
application image, replaces the application container, and leaves the
monitoring stack running. The pipeline finishes by checking `/health`.

### Required GitHub secrets

Add the following under `Settings → Secrets and variables → Actions`:

| Secret | Value |
|---|---|
| `GRAFANA_ADMIN_PASSWORD` | a strong password of at least 12 characters |
GitHub Actions creates `GITHUB_TOKEN` automatically. Do not create or commit a
personal access token for this workflow.

### Pipeline notifications

GitHub sends workflow result notifications to the account email address. Under
`Settings → Notifications → System → Actions`, select `Email` and disable
`Only notify for failed workflows` to receive both successful and failed
results. This uses GitHub's built-in notification channel and requires no
additional secret.

After the first pipeline run, the `devops-graduate-app` package can be made
public under GitHub profile → Packages → Package settings → Change visibility.

## Image tags and rollback

- the branch tag moves after each push,
- `sha-<full_commit_sha>` is immutable and identifies one exact artifact.

To roll back, run Terraform with an earlier SHA-tagged image:

```bash
cd /vagrant
export TF_VAR_application_image=ghcr.io/USERNAME/devops-graduate-app:sha-PREVIOUS_SHA
export TF_VAR_application_version=PREVIOUS_SHA
export TF_VAR_image_digest=PREVIOUS_SHA
export TF_VAR_grafana_admin_password='VALUE_FROM_GITHUB_SECRETS'
terraform apply
```

## Security

- the Java process runs as the unprivileged `app` user,
- the runtime image contains neither Maven nor source code,
- no secrets are committed to the repository,
- UFW exposes services only to the private host-only network,
- deployment runs only after a push to `main`,
- untrusted pull requests never execute on the local runner.

A self-hosted runner executes repository workflow code on a local machine.
Therefore, only trusted users should have permission to push to `main`.

## Important files

```text
.
├── .github/workflows/ci-cd.yml   # pipeline
├── src/main/.../App.java         # HTTP service and metrics
├── src/test/.../AppTest.java     # automated tests
├── pom.xml                       # Maven build
├── Dockerfile                    # multi-stage container image
└── compose.yaml                  # local development
```

## License and origin

The project retains the history and MIT license of the source repository. The
original repository is configured locally as the `upstream` remote.

An evidence map for the grading criteria is available in
[`docs/ASSESSMENT.md`](docs/ASSESSMENT.md).
