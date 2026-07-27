# DevOps Graduate Project — aplikacja

Publiczny fork projektu
[`jenkins-docs/simple-java-maven-app`](https://github.com/jenkins-docs/simple-java-maven-app),
rozszerzony do kompletnego projektu CI/CD. Aplikacja jest prostym serwisem HTTP
w Javie 21, budowanym Mavenem i uruchamianym w kontenerze Docker.

## Co realizuje projekt

- test i budowanie aplikacji po każdym pushu do dowolnej gałęzi,
- publikacja obrazu do GitHub Container Registry (GHCR),
- automatyczny deployment do lokalnej VM wyłącznie z gałęzi `main`,
- powiadomienie Discord o wyniku pipeline'u,
- endpoint zdrowia i metryki w formacie Prometheus,
- monitoring aplikacji, hosta i kontenerów w Grafanie,
- centralizacja logów za pomocą Loki i Promtail,
- infrastruktura tworzona idempotentnie przez Terraform.

Kod infrastruktury znajduje się w drugim repozytorium:
`devops-graduate-infrastructure`.

Gotowy przebieg demonstracji oraz odpowiedzi na typowe pytania znajdują się w
[`docs/OBRONA.md`](docs/OBRONA.md).

## Architektura

```mermaid
flowchart LR
    Dev["Deweloper"] -->|git push| GH["GitHub"]
    GH --> GA["GitHub Actions"]
    GA -->|mvn verify| Tests["Testy i build"]
    Tests -->|docker push| GHCR[("GHCR")]
    GA -->|main| Runner["Runner w lokalnej VM"]
    Runner --> TF["Terraform + Docker"]
    GHCR -->|docker pull| TF
    TF --> App["Aplikacja Java"]
    Prom["Prometheus"] -->|/metrics| App
    Node["node-exporter"] --> Prom
    Cad["cAdvisor"] --> Prom
    Prom --> Grafana["Grafana"]
    App -->|stdout| Promtail["Promtail"]
    Promtail --> Loki["Loki"]
    Loki --> Grafana
    GA --> Discord["Discord"]
```

## Endpointy

| Endpoint | Zastosowanie |
|---|---|
| `GET /` | informacje o aplikacji i wersji |
| `GET /health` | health check dla Dockera oraz pipeline'u |
| `GET /metrics` | metryki aplikacyjne dla Prometheusa |

## Uruchomienie lokalne

Wymagania: Java 21 i Maven 3.9.9 lub nowszy.

```bash
mvn clean verify
java -jar target/my-app-1.0-SNAPSHOT.jar
```

Aplikacja będzie dostępna pod `http://localhost:8080`.

Uruchomienie w Dockerze:

```bash
docker compose up --build -d
curl http://localhost:8080/health
docker compose down
```

## Pipeline CI/CD

Workflow znajduje się w `.github/workflows/ci-cd.yml`.

### Push do dowolnej gałęzi

1. checkout kodu,
2. konfiguracja Java 21,
3. `mvn clean verify`,
4. budowa obrazu Docker,
5. publikacja do GHCR z tagiem gałęzi oraz niezmiennym tagiem SHA,
6. powiadomienie Discord.

Przykładowe obrazy:

```text
ghcr.io/LOGIN/devops-graduate-app:feature-monitoring
ghcr.io/LOGIN/devops-graduate-app:sha-012345...
```

### Push do `main`

Po udanym buildzie job `deploy` uruchamia się na runnerze wewnątrz lokalnej VM.
Runner pobiera repozytorium infrastruktury i wykonuje `terraform plan` oraz
`terraform apply`. Terraform pobiera nowy obraz aplikacji, aktualizuje kontener
i pozostawia monitoring w działaniu. Na końcu pipeline sprawdza `/health`.

### Wymagane GitHub Secrets

W `Settings → Secrets and variables → Actions` należy dodać:

| Secret | Zawartość |
|---|---|
| `GRAFANA_ADMIN_PASSWORD` | silne hasło, co najmniej 12 znaków |
| `DISCORD_WEBHOOK` | opcjonalny adres webhooka kanału Discord |

`GITHUB_TOKEN` jest tworzony automatycznie przez GitHub Actions. Nie należy
tworzyć ani wklejać osobistego tokenu PAT do repozytorium.

Po pierwszym pipeline można ustawić pakiet `devops-graduate-app` jako publiczny:
profil GitHub → Packages → Package settings → Change visibility → Public.

## Strategia tagowania i rollback

- tag gałęzi jest aktualizowany przy każdym pushu,
- tag `sha-<pełny_commit_sha>` nie zmienia się i pozwala dokładnie wskazać
  artefakt z danego commita.

Rollback polega na ponownym uruchomieniu Terraform z wcześniejszym obrazem:

```bash
cd /vagrant
export TF_VAR_application_image=ghcr.io/LOGIN/devops-graduate-app:sha-POPRZEDNI_SHA
export TF_VAR_application_version=POPRZEDNI_SHA
export TF_VAR_image_digest=POPRZEDNI_SHA
export TF_VAR_grafana_admin_password='HASLO_Z_GITHUB_SECRETS'
terraform apply
```

## Bezpieczeństwo

- proces Java działa jako nieuprzywilejowany użytkownik `app`,
- obraz uruchomieniowy nie zawiera Mavena ani kodu źródłowego,
- sekrety nie są zapisane w repozytorium,
- UFW udostępnia porty tylko w prywatnej sieci host-only,
- job wdrożenia działa wyłącznie dla pushy do `main`,
- workflow nie uruchamia lokalnego runnera dla pull requestów.

Self-hosted runner wykonuje kod z repozytorium na lokalnej maszynie. Dlatego
prawo pushowania do `main` powinny mieć wyłącznie zaufane osoby.

## Najważniejsze pliki

```text
.
├── .github/workflows/ci-cd.yml   # pipeline
├── src/main/.../App.java         # serwis HTTP i metryki
├── src/test/.../AppTest.java     # testy automatyczne
├── pom.xml                       # Maven
├── Dockerfile                    # wieloetapowy obraz
└── compose.yaml                  # lokalne uruchomienie
```

## Licencja i pochodzenie

Projekt zachowuje historię oraz licencję MIT repozytorium źródłowego. Oryginał
jest skonfigurowany lokalnie jako remote `upstream`.
