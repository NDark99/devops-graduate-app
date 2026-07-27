# Scenariusz obrony projektu

## 1. Wprowadzenie — 3–5 minut

Projekt automatyzuje pełną drogę od commita do działającej aplikacji:

1. aplikacja Java jest testowana Mavenem,
2. Docker buduje przenośny obraz,
3. GitHub Actions publikuje obraz do GHCR,
4. commit do `main` wdraża obraz na AWS EC2,
5. Prometheus zbiera metryki, Grafana je pokazuje,
6. Loki zbiera logi, a Discord otrzymuje wynik pipeline'u.

Należy pokazać dwa publiczne repozytoria i schemat architektury z README.

## 2. Demonstracja — 10–12 minut

Przed obroną:

- uruchom infrastrukturę i sprawdź `cloud-init status`,
- zaloguj się do Grafany,
- otwórz GitHub Actions oraz pakiet GHCR,
- przygotuj małą zmianę tekstu odpowiedzi aplikacji.

Demonstracja:

1. Pokaż działającą aplikację i `/health`.
2. Pokaż `/metrics` oraz dashboard Grafany.
3. Utwórz gałąź `demo`, zmień tekst i wykonaj push.
4. Pokaż build, test i publikację obrazu bez deploymentu.
5. Scal `demo` do `main`.
6. Pokaż automatyczny build, publikację i deployment.
7. Odśwież aplikację i pokaż wdrożoną zmianę.
8. Pokaż wiadomość Discord, metryki oraz logi w Grafanie.
9. Pokaż `terraform plan` zwracający brak zmian jako dowód idempotencji.

## 3. Pytania, które warto umieć wyjaśnić

### Dlaczego dwa repozytoria?

Repo aplikacji ma własny cykl życia i pipeline. Repo infrastruktury opisuje
środowisko niezależnie od wersji aplikacji. Jest to rozdzielenie
odpowiedzialności.

### Dlaczego tag SHA?

Tag gałęzi jest ruchomy, a tag SHA jednoznacznie identyfikuje artefakt z danego
commita. Dzięki temu możliwe są audyt i szybki rollback.

### Co oznacza idempotencja Terraform?

Wielokrotne zastosowanie tej samej konfiguracji prowadzi do tego samego stanu.
Terraform porównuje kod ze stanem i zmienia tylko różnice.

### Security Group a UFW

Security Group filtruje ruch przed dotarciem do maszyny w AWS. UFW działa na
samym Ubuntu. Dwie warstwy realizują zasadę defense in depth.

### Po co wieloetapowy Dockerfile?

Pierwszy etap ma Maven i buduje JAR. Końcowy obraz zawiera tylko środowisko JRE
i artefakt, więc jest mniejszy i ma mniej narzędzi możliwych do wykorzystania
przez atakującego.

### Prometheus a Grafana

Prometheus zbiera i przechowuje szeregi czasowe. Grafana odpytuje Prometheusa
i je wizualizuje. Grafana nie zastępuje systemu zbierania metryk.

### node-exporter a cAdvisor

node-exporter mierzy host Ubuntu, np. CPU, pamięć i dysk. cAdvisor mierzy
kontenery. Aplikacja udostępnia własne metryki biznesowe/techniczne.

### Loki i Promtail

Promtail wykrywa kontenery i przesyła ich logi do Loki. Grafana pozwala
przeszukiwać te logi obok metryk.

### Gdzie są sekrety?

Sekrety wdrożenia znajdują się w GitHub Actions Secrets, a wartości Terraform
w ignorowanym `terraform.tfvars`. Repozytorium nie zawiera kluczy ani haseł.

### Co się stanie po błędzie testu?

Job budowania kończy się błędem, obraz nie jest publikowany, deployment nie
startuje, a job `notify` wysyła wynik. Poprzednia wersja nadal działa.

### Jak wykonać rollback?

W pliku `/opt/devops/.env` wskazuje się wcześniejszy, niezmienny tag
`sha-...`, po czym `docker compose up -d --no-deps app` odtwarza kontener.

## 4. Świadome ograniczenia

- HTTP nie ma TLS — domena i certyfikat są rozszerzeniem opcjonalnym,
- jest jedna instancja EC2 — brak wysokiej dostępności,
- stan Terraform jest lokalny — dla zespołu lepszy byłby backend S3,
- deployment przez SSH jest prosty do demonstracji; produkcyjnie można użyć
  AWS Systems Manager albo GitOps.

Umiejętność wskazania ograniczeń i sensownej drogi rozwoju pokazuje świadomy
dobór zakresu projektu.
