# Assessment criteria evidence

This document maps each grading criterion to evidence in the two project
repositories.

## Mandatory criteria

| Criterion | Evidence |
|---|---|
| Git | original commits are separated by feature and use English messages |
| GitHub | two public repositories: application and infrastructure |
| Fork | application history and MIT license are retained; source is configured as `upstream` |
| Terraform | reusable variables, pinned provider, plan, apply, outputs, and local state |
| Virtual machine | reproducible Ubuntu VM defined in the infrastructure `Vagrantfile` |
| VM security | host-only network and UFW rules managed by Ansible |
| Debian-based OS | Ubuntu 22.04 LTS |
| Docker images | multi-stage application image and pinned monitoring images |
| Docker containers | application and complete monitoring stack |
| Docker network | dedicated `devops-monitoring` network |
| Docker volumes | persistent Prometheus, Grafana, Loki, Promtail, and Alertmanager data |
| Artifact registry | branch and immutable SHA images published to GHCR |
| CI | build and tests triggered by every branch push |
| CD | deployment triggered only from `main` and executed through Terraform |
| Notifications | GitHub Actions email notifications for successful and failed workflow runs |
| Markdown documentation | repository README files, defense guide, and this evidence map |

## Optional criteria

| Criterion | Evidence |
|---|---|
| Other runners | self-hosted GitHub Actions Runner labeled `devops-local` |
| Ansible | local provisioning playbook and reusable `devops_host` role |
| Prometheus | four scrape jobs, persistent storage, and alert rules |
| Grafana | provisioned data sources and version-controlled dashboard |
| Alertmanager | alert evaluation, routing, persistent storage, and UI |
| Loki | Loki storage, Promtail discovery, and Grafana data source |
| Automated tests | JUnit tests executed by Maven in every build |

## Demonstration evidence

The defense should show:

1. two public repositories and their commit history,
2. `vagrant up` creating and provisioning the Ubuntu VM,
3. a feature-branch push building and publishing without deployment,
4. a `main` push building, publishing, and deploying,
5. GHCR branch and SHA image tags,
6. `terraform plan` returning no changes after deployment,
7. Docker containers, network, and persistent volumes,
8. UFW status inside the VM,
9. Prometheus targets and firing/pending alert rules,
10. Grafana dashboards, Loki logs, Alertmanager, and the workflow result email.
