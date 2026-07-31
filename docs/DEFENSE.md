# Project defense guide

## 1. Introduction — 3–5 minutes

The project automates the complete path from a commit to a running application:

1. Maven tests and builds the Java application.
2. Docker creates a portable image.
3. GitHub Actions publishes the image to GHCR.
4. A commit to `main` deploys the image to a local VM.
5. Prometheus collects metrics and Grafana visualizes them.
6. Alertmanager routes alerts, Loki collects logs, and GitHub sends workflow
   result notifications by email.

VirtualBox and Vagrant were chosen instead of AWS so the environment remains
repeatable, inexpensive, and easy to demonstrate locally.

## 2. Demonstration — 10–12 minutes

Before the defense:

- start the VM with `vagrant up`,
- verify that the GitHub runner has the `Idle` status,
- open the application, Grafana, GitHub Actions, and the GHCR package,
- prepare a small change to an application response.

Demonstration:

1. Show `vagrant status` and the running application.
2. Show `/health`, `/metrics`, and the Grafana dashboard.
3. Create a `demo` branch, change a response, and push it.
4. Show the build, tests, and image publication without deployment.
5. Merge `demo` into `main`.
6. Show the build, publication, and deployment on the local runner.
7. Refresh the application and show the deployed change.
8. Show the GitHub email, Grafana metrics, Loki logs, and Alertmanager.
9. Run `terraform plan` in the VM and show that there are no changes.

## 3. Common questions

### What does the application do?

It is a small Java service with an operations dashboard, a machine-readable
information endpoint, a health check, and Prometheus metrics. The dashboard
links to the local monitoring services without hard-coding the VM address. The
intentionally simple domain keeps the project focused on DevOps automation.

### Why are there two repositories?

The application has its own lifecycle and pipeline. The infrastructure
repository describes the target environment independently of application
versions. This separation keeps responsibilities clear.

### Why use a local VM instead of EC2?

A VM satisfies the target infrastructure requirement and demonstrates the
complete deployment process without cloud costs. Vagrant makes it reproducible.

### What is EC2?

Amazon EC2 is an AWS service that provides virtual machines. It was considered
but is not required by the selected architecture.

### Why use Vagrant, Ansible, Terraform, and Docker?

Vagrant creates the VM, Ansible prepares Ubuntu and its firewall, Terraform
declaratively manages the containers, and Docker runs them. Each tool has a
different responsibility.

### Why use SHA image tags?

A branch tag moves, while a SHA tag identifies the artifact produced from one
exact commit. This supports auditing and reliable rollback.

### What does Terraform idempotency mean?

Applying the same configuration repeatedly leads to the same desired state.
Terraform compares the configuration with its state and changes only the
differences.

### Why use a multi-stage Dockerfile?

The first stage contains Maven and builds the JAR. The runtime stage contains
only the JRE and artifact, which makes the final image smaller and reduces its
attack surface.

### Prometheus versus Grafana

Prometheus collects and stores time-series data. Grafana queries Prometheus and
visualizes that data. Grafana does not replace the metrics collector.

### What does Alertmanager do?

Prometheus evaluates alert rules and sends firing alerts to Alertmanager.
Alertmanager groups, deduplicates, silences, and routes them. Its web interface
also makes current alert state visible during the demonstration.

### node-exporter versus cAdvisor

node-exporter measures the Ubuntu host, including CPU, memory, and disk.
cAdvisor measures containers. The application exposes its own technical
metrics.

### Loki and Promtail

Promtail discovers container logs and sends them to Loki. Grafana can query
those logs alongside metrics.

### Where are secrets stored?

The Grafana password is stored in GitHub Actions Secrets. The short-lived
runner registration token is used only during registration. No passwords or
access tokens are committed.

### What happens when a test fails?

The build job fails, the image is not published, deployment does not start, and
GitHub emails the workflow result. The previous version keeps running.

### How is a rollback performed?

Terraform is applied with an earlier immutable `sha-...` image. Only the
application container is replaced.

## 4. Known limitations

- HTTP does not use TLS; a domain and certificate are optional extensions,
- one local VM does not provide high availability,
- availability depends on the host computer and its GitHub connection,
- local Terraform state is not suitable for team collaboration,
- the self-hosted runner must execute trusted code only.

Explaining these limitations and possible improvements demonstrates a conscious
project scope decision.
