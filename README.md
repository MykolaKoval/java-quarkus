# java-quarkus

REST API на Java 21 (Azul Zulu), Quarkus 3.40 LTS, Maven та JUnit 5 з налаштуваннями для роботи з Claude Code.

## Швидкий старт

Потрібен JDK 21 у `JAVA_HOME`. Maven ставити не треба, є wrapper (`mvnw`, на Windows `mvnw.cmd`).

```bash
./mvnw quarkus:dev
```

В іншому терміналі:

```bash
curl http://localhost:8080/health
```

## Команди Maven (без sandbox)

| Команда | Що робить |
|---|---|
| `./mvnw quarkus:dev` | Dev mode з live reload, зупинка `Ctrl+C` |
| `./mvnw compile` | Компіляція |
| `./mvnw test` | Unit тести (`ApiTest`) |
| `./mvnw test -Dtest=ApiTest` | Один клас тестів |
| `./mvnw verify` | Усі тести, включно з `ApiIT` проти зібраного jar |
| `./mvnw clean package -DskipTests` | Зібрати jar без тестів |
| `java -jar target/quarkus-app/quarkus-run.jar` | Запустити зібраний jar |
| `./mvnw clean` | Видалити `target/` |
| `./mvnw dependency:tree` | Дерево залежностей |

Інший порт:

```bash
PORT=8081 ./mvnw quarkus:dev
```

Якщо твій `~/.m2/settings.xml` спрямовує запити в приватний registry і build падає з `401 Unauthorized`, вкажи інший файл налаштувань (його створюєш сам):

```bash
export MAVEN_ARGS="-s $HOME/.m2/settings-central.xml"
```

## Запуск у Docker

Maven і JDK на хості не потрібні.

```bash
docker compose build
docker compose run --rm --build claude
```

Команди нижче виконуються всередині контейнера:

```bash
make verify-firewall                       # перевірка firewall
./mvnw verify                              # усі тести
./mvnw quarkus:dev > /tmp/dev.log 2>&1 &   # API у фоні
curl --retry 30 --retry-delay 2 --retry-connrefused http://localhost:8080/health
```

Із `docker compose` API доступний тільки всередині контейнера: порт не прокинутий, а firewall відкидає вхідні з'єднання. VS Code ("Reopen in Container") прокидає порт 8080 на хост сам.

### Claude Code у контейнері

Sandbox Claude Code (`bubblewrap`) у цьому контейнері не стартує: Docker не дозволяє створювати user namespaces. Ізоляцію тут дають контейнер і firewall, тому запускай Claude з вимкненим sandbox:

```bash
claude --settings '{"sandbox":{"enabled":false}}'
```

`permissions.allow` і `permissions.deny` із `.claude/settings.json` діють і без sandbox. Правила `Read(...)` не замінюють sandbox: довільний процес (наприклад, тест) може прочитати файл напряму.

Для API key скопіюй `.env.example` у `.env` і заповни `ANTHROPIC_API_KEY`. З підпискою залиш його порожнім і зайди через `/login`.

## API

| Endpoint | Відповідь |
|---|---|
| `GET /` | `{"message": "Hello from java-quarkus"}` |
| `GET /health` | `{"status": "ok", "uptime": 12.3}` |
| `GET /timestamp` | `{"timestamp": "2027-01-01T12:34:56.789Z"}` (ISO-8601, UTC) |
| `GET /q/openapi` | OpenAPI специфікація |

API навмисно мінімальний: без JWT і OpenTelemetry. Для реального сервісу додай `quarkus-smallrye-jwt` і `quarkus-opentelemetry`.

## Структура

| Файл / директорія | Опис |
|---|---|
| `.claude/settings.json` | Permissions, sandbox, env vars (у git) |
| `.claude/settings.local.json` | Шаблон особистих overrides (`settings.local.json` у gitignore) |
| `CLAUDE.md` | Команди та конвенції для Claude |
| `.devcontainer/` | Dockerfile, firewall, конфіг VS Code devcontainer |
| `docker-compose.yml` | Запуск контейнера без VS Code |
| `scripts/mvnw-sandbox.sh` | `./mvnw` з підтримкою proxy для sandbox |
| `src/` | REST ресурси та тести |
| `tests/` | Перевірки конфігу sandbox, firewall, devcontainer |
| `Makefile` | `verify`, `test`, `build`, `clean` |

## Claude Code із sandbox на хості

Sandbox увімкнений у `.claude/settings.json`. У ньому `./mvnw` не бачить proxy і падає з `Unknown host`, тому Claude запускає Maven через `./scripts/mvnw-sandbox.sh` з тими самими goals.

### Permissions

Без запиту дозволені:

- goals `compile`, `test`, `package`, `verify`, `clean`, `quarkus:dev`, `dependency:tree` через `./mvnw` або `./scripts/mvnw-sandbox.sh`;
- `docker compose build` та `docker compose run --rm --build claude`;
- `make verify*`, `make test`, `make build`, `make clean`, частина git команд.

Заборонені, зокрема: `git push --force`, `git reset --hard`, `rm -rf`, `sudo`, `curl | sh`, Maven goals з `deploy` або `release`, читання секретів (`.env`, `*.pem`, `*.key`, `~/.ssh`, `~/.aws`). Решта команд питає підтвердження.

Поки workspace не довірений, `permissions.allow` із проєкту ігнорується: запусти `claude` інтерактивно один раз.

### Sandbox

- `filesystem.denyRead`: `~/.ssh`, `~/.aws`, `~/.gnupg`, `~/.kube/config`, `~/.m2/settings-security.xml`, `./.env`.
- `filesystem.allowWrite`: `~/.m2/repository` і `~/.m2/wrapper`.
- `network.allowedDomains`: Maven Central, Anthropic, GitHub.
- `excludedCommands: ["docker *"]`: docker запускається поза sandbox.

Новий домен (наприклад, корпоративний Nexus) додавай і в `sandbox.network.allowedDomains`, і в `ALLOWED_DOMAINS` у `.devcontainer/init-firewall.sh`. `make verify-whitelist` звіряє списки.

## Gotchas

- **Java ігнорує `TMPDIR`.** У sandbox на macOS surefire падає з `Unable to create temporary directory`, тому скрипт передає `java.io.tmpdir` через `JAVA_TOOL_OPTIONS`.
- **`~/.m2/repository` доступний на запис із sandbox.** Підмінений там jar виконається і в build поза sandbox.
- **`defaultMode: acceptEdits` може не спрацювати.** З `CLAUDE_CODE_SUBPROCESS_ENV_SCRUB=1` Claude Code пише, що ігнорує його.
- **`excludedCommands` на Linux.** З тим самим `CLAUDE_CODE_SUBPROCESS_ENV_SCRUB=1` список ігнорується, тож `docker *` лишається в sandbox.
- **Quarkus читає `.env`** з робочої директорії, тому `PORT` і `LOG_LEVEL` звідти діють без додаткових налаштувань.
