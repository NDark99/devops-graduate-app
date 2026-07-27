# Scenariusz obrony projektu

## 1. Wprowadzenie — 3–5 minut

Projekt automatyzuje pełną drogę od commita do działającej aplikacji:

1. aplikacja Java jest testowana Mavenem,
2. Docker buduje przenośny obraz,
3. GitHub Actions publikuje obraz do GHCR,
4. commit do `main` wdraża obraz do lokalnej VM,
5. Prometheus zbiera metryki, Grafana je pokazuje,
6. Loki zbiera logi, a Discord otrzymuje wynik pipeline'u.

Warto podkreślić, że wybrano VirtualBox i Vagrant zamiast AWS, aby projekt był
powtarzalny, możliwy do demonstracji offline i nie generował kosztów chmurowych.

## 2. Demonstracja — 10–12 minut

Przed obroną:

- uruchom VM poleceniem `vagrant up`,
- sprawdź w GitHubie, czy runner ma status `Idle`,
- otwórz aplikację, Grafanę, GitHub Actions i pakiet GHCR,
- przygotuj małą zmianę tekstu odpowiedzi aplikacji.

Demonstracja:

1. Pokaż `vagrant status` i działającą aplikację.
2. Pokaż `/health`, `/metrics` oraz dashboard Grafany.
3. Utwórz gałąź `demo`, zmień tekst i wykonaj push.
4. Pokaż build, test i publikację obrazu bez deploymentu.
5. Scal `demo` do `main`.
6. Pokaż build, publikację oraz job wdrożenia na lokalnym runnerze.
7. Odśwież aplikację i pokaż wdrożoną zmianę.
8. Pokaż wiadomość Discord, metryki oraz logi w Grafanie.
9. W VM wykonaj `terraform plan` i pokaż brak zmian jako dowód idempotencji.

## 3. Pytania, które warto umieć wyjaśnić

### Co robi aplikacja?

To prosty serwis Java z trzema endpointami: stroną informacyjną, health checkiem
i metrykami. Prosta domena pozwala skoncentrować projekt na DevOps.

### Dlaczego dwa repozytoria?

Repo aplikacji ma własny cykl życia i pipeline. Repo infrastruktury opisuje
środowisko niezależnie od wersji aplikacji. To rozdziela odpowiedzialności.

### Dlaczego lokalna VM zamiast EC2?

VM spełnia wymaganie docelowej infrastruktury i pozwala pokazać pełny deployment
bez kosztów i zależności od konta chmurowego. Vagrant zapewnia powtarzalność.

### Czym jest EC2?

Amazon EC2 to usługa wynajmu maszyn wirtualnych w AWS. Była rozważana, lecz nie
jest potrzebna w obecnej architekturze.

### Vagrant, Terraform i Docker — po co trzy narzędzia?

Vagrant tworzy VM, skrypt bootstrap przygotowuje system, Terraform deklaratywnie
zarządza kontenerami, a Docker je uruchamia. Każde narzędzie ma inny zakres.

### Dlaczego tag SHA?

Tag gałęzi jest ruchomy, a tag SHA jednoznacznie identyfikuje artefakt z danego
commita. Umożliwia to audyt i szybki rollback.

### Co oznacza idempotencja Terraform?

Wielokrotne zastosowanie tej samej konfiguracji prowadzi do tego samego stanu.
Terraform porównuje kod ze stanem i zmienia tylko różnice.

### Po co wieloetapowy Dockerfile?

Pierwszy etap ma Maven i buduje JAR. Końcowy obraz zawiera tylko JRE i artefakt,
więc jest mniejszy i ma mniej zbędnych narzędzi.

### Prometheus a Grafana

Prometheus zbiera i przechowuje szeregi czasowe. Grafana odpytuje Prometheusa
i je wizualizuje. Grafana nie zastępuje systemu zbierania metryk.

### node-exporter a cAdvisor

node-exporter mierzy host Ubuntu, np. CPU, pamięć i dysk. cAdvisor mierzy
kontenery. Aplikacja udostępnia własne metryki techniczne.

### Loki i Promtail

Promtail wykrywa logi kontenerów i przesyła je do Loki. Grafana pozwala
przeszukiwać logi obok metryk.

### Gdzie są sekrety?

Hasło Grafany i webhook znajdują się w GitHub Actions Secrets. Jednorazowy token
runnera jest wpisywany tylko podczas rejestracji. Repozytorium nie zawiera
kluczy ani haseł.

### Co się stanie po błędzie testu?

Job budowania kończy się błędem, obraz nie jest publikowany, deployment nie
startuje, a job `notify` wysyła wynik. Poprzednia wersja nadal działa.

### Jak wykonać rollback?

Uruchamia się Terraform ze wskazaniem wcześniejszego, niezmiennego obrazu
`sha-...`. Terraform odtwarza tylko kontener aplikacji.

## 4. Świadome ograniczenia

- HTTP nie ma TLS — domena i certyfikat są rozszerzeniem opcjonalnym,
- jedna lokalna VM nie zapewnia wysokiej dostępności,
- dostępność zależy od uruchomionego komputera i połączenia z GitHubem,
- lokalny stan Terraform nie jest rozwiązaniem zespołowym,
- self-hosted runner powinien obsługiwać wyłącznie zaufany kod.

Umiejętność wskazania ograniczeń i sensownej drogi rozwoju pokazuje świadomy
dobór zakresu projektu.
