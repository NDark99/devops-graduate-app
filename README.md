# DevOps Graduate Project — aplikacja

Publiczny fork projektu
[`jenkins-docs/simple-java-maven-app`](https://github.com/jenkins-docs/simple-java-maven-app),
rozszerzony do kompletnego projektu CI/CD. Aplikacja jest prostym serwisem HTTP
w Javie 21, budowanym Mavenem i uruchamianym w kontenerze Docker.

## Co realizuje projekt

- test i budowanie aplikacji po każdym pushu do dowolnej gałęzi,
- publikacja obrazu do GitHub Container Registry (GHCR),
- automatyczny deployment na AWS EC2 wyłącznie z gałęzi `main`,
- powiadomienie Discord o wyniku pipeline'u,
- endpoint zdrowia oraz metryki w formacie Prometheus,
- monitoring aplikacji, hosta i kontenerów w Grafanie,
- centralizacja logów za pomocą Loki i Promtail,
- infrastruktura tworzona idempotentnie przez Terraform.

Kod infrastruktury jest utrzymywany w drugim repozytorium:
`devops-graduate-infrastructure`.

Gotowy przebieg demonstracji oraz odpowiedzi na typowe pytania znajdują się w
[`docs/OBRONA.md`](docs/OBRONA.md).

## Architektura

```mermaid
flowchart LR
    Dev[Deweloper] -->|git push| GH[GitHub]
    GH --> GA[GitHub Actions]
    GA -->|mvn verify| Tests[Testy i build]
    Tests -->|docker push| GHCR[(GHCR)]
    GA -->|main: SSH + Compose| EC2[AWS EC2 / Ubuntu]
    GHCR -->|docker pull| EC2
    EC2 --> App[Aplikacja Java]
    Prom[Prometheus] -->|/metrics| App
    Node[node-exporter] --> Prom
    Cad[cAdvisor] --> Prom
    Prom --> Grafana[Grafana]
    App -->|stdout| Promtail
    Promtail --> Loki
    Loki --> Grafana
    GA --> Discord[Discord]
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

Po udanym buildzie pipeline dodatkowo łączy się z EC2, aktualizuje zmienną
`APP_IMAGE`, pobiera obraz i odtwarza wyłącznie kontener aplikacji. Monitoring
działa bez przerwy. Na końcu pipeline sprawdza `/health`.

### Wymagane GitHub Secrets

W `Settings → Secrets and variables → Actions` należy dodać:

| Secret | Zawartość |
|---|---|
| `EC2_HOST` | wynik `terraform output -raw server_ip` |
| `EC2_SSH_KEY` | pełna zawartość prywatnego klucza OpenSSH |
| `DISCORD_WEBHOOK` | adres webhooka kanału Discord |

`GITHUB_TOKEN` jest tworzony automatycznie przez GitHub Actions. Workflow używa
go do publikacji obrazu i logowania hosta EC2 do GHCR.

Po pierwszym pipeline należy ustawić pakiet
`devops-graduate-app` jako publiczny: profil GitHub → Packages → Package
settings → Change visibility → Public.

## Strategia tagowania i rollback

- tag gałęzi jest aktualizowany przy każdym pushu,
- tag `sha-<pełny_commit_sha>` jest niezmienny i umożliwia audyt oraz rollback.

Rollback wykonuje się przez ponowne wskazanie wcześniejszego obrazu:

```bash
cd /opt/devops
sudo sed -i 's|^APP_IMAGE=.*|APP_IMAGE=ghcr.io/LOGIN/devops-graduate-app:sha-POPRZEDNI_SHA|' .env
sudo docker compose up -d --no-deps app
```

## Bezpieczeństwo

- proces Java działa jako nieuprzywilejowany użytkownik `app`,
- obraz uruchomieniowy nie zawiera Mavena ani kodu źródłowego,
- sekrety nie są zapisane w repozytorium,
- dostęp administracyjny ograniczają AWS Security Group i UFW,
- EC2 wymusza IMDSv2, a dysk jest szyfrowany,
- Grafana i Prometheus są dostępne wyłącznie z `admin_cidr`.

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
