# ServerTrackerAPI

Агент мониторинга и управления сервером. Устанавливается на каждый домашний сервер (Raspberry Pi, Ubuntu Server, NAS и т.д.), предоставляет REST API и WebSocket для получения метрик, управления Docker-контейнерами и выполнения команд.

Работает в связке с мобильным приложением [ServerTrackerAndroidApp](../ServerTrackerAndroidApp/).

---

## Возможности

- Мониторинг CPU, RAM, дисков, сети, температуры в реальном времени
- Управление Docker-контейнерами (список, start/stop/restart, логи, статистика)
- WebSocket-стриминг метрик и логов
- JWT-аутентификация (access + refresh токены)
- Фильтрация по IP-адресам
- Опциональный TLS (самоподписанный сертификат)

---

## Требования

- Python 3.11+
- Docker (опционально, для управления контейнерами)
- Linux (тестировалось на Ubuntu 22.04/24.04, Debian 12, Arch Linux, Raspberry Pi OS)

---

## Установка

### Шаг 1. Установка системных зависимостей

#### Ubuntu / Debian

```bash
sudo apt update
sudo apt install -y python3 python3-pip python3-venv git
```

#### Fedora

```bash
sudo dnf install -y python3 python3-pip git
```

#### Arch Linux / CachyOS

```bash
sudo pacman -S python python-pip git
```

#### Raspberry Pi OS

```bash
sudo apt update
sudo apt install -y python3 python3-pip python3-venv git
```

### Шаг 2. Установка Docker (опционально)

Docker нужен только если вы хотите управлять контейнерами через API.

#### Ubuntu / Debian / Raspberry Pi OS

```bash
sudo apt install -y docker.io docker-compose-v2
sudo systemctl enable --now docker
sudo usermod -aG docker $USER
```

#### Fedora

```bash
sudo dnf install -y docker docker-compose
sudo systemctl enable --now docker
sudo usermod -aG docker $USER
```

#### Arch Linux / CachyOS

```bash
sudo pacman -S docker docker-compose
sudo systemctl enable --now docker
sudo usermod -aG docker $USER
```

> После `usermod` нужно перелогиниться или выполнить `newgrp docker`, чтобы группа применилась.

### Шаг 3. Клонирование и настройка

```bash
git clone <url-репозитория>
cd ServerTracker/ServerTrackerAPI
```

Создайте виртуальное окружение и установите зависимости:

```bash
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
```

### Шаг 4. Конфигурация

```bash
cp config.yaml.example config.yaml
```

Откройте `config.yaml` и **обязательно смените `secret_key`** — это пароль для входа и ключ подписи JWT-токенов:

```bash
# Сгенерировать случайный ключ:
python3 -c "import secrets; print(secrets.token_hex(32))"
```

Вставьте полученный ключ в `secret_key`.

#### Параметры config.yaml

```yaml
server_name: "my-server"        # Имя сервера (отображается в приложении)
agent_port: 8765                # Порт API
secret_key: "ваш-секретный-ключ"  # Пароль для входа + ключ JWT
allowed_ips: []                 # Ограничение по IP (пусто = все разрешены)
log_level: "info"               # Уровень логов: debug / info / warning / error

tls:
  cert: ""                      # Путь к TLS-сертификату (пусто = без TLS)
  key: ""                       # Путь к TLS-ключу

notifications:
  enabled: true
  cpu_threshold: 85             # Порог CPU для алерта (%)
  ram_threshold: 90             # Порог RAM (%)
  disk_threshold: 80            # Порог диска (%)

metrics:
  ws_interval_sec: 5            # Интервал отправки метрик по WebSocket (сек)

exec:
  whitelist_commands:            # Разрешённые команды для /exec
    - "df"
    - "free"
    - "uptime"
    - "docker ps"
    - "systemctl status *"
    - "journalctl -u * --no-pager -n *"
```

### Шаг 5. Запуск

#### Вариант А: Локальный запуск

```bash
source .venv/bin/activate
python main.py
```

API будет доступен на `http://<ip-сервера>:8765`.

#### Вариант Б: Запуск через Docker

```bash
cp config.yaml.example config.yaml
# Отредактируйте config.yaml (см. шаг 4)

docker compose up -d
```

Docker-сокет монтируется в контейнер автоматически. Entrypoint-скрипт определяет GID группы `docker` на хосте и настраивает права — работает на любом дистрибутиве без дополнительных настроек.

Просмотр логов:

```bash
docker compose logs -f
```

Остановка:

```bash
docker compose down
```

### Шаг 6. Проверка работоспособности

```bash
# Health check
curl http://localhost:8765/health

# Логин (используйте значение secret_key из config.yaml)
curl -X POST http://localhost:8765/auth/login \
  -H "Content-Type: application/json" \
  -d '{"password": "ваш-секретный-ключ"}'

# Метрики системы (подставьте полученный access_token)
curl http://localhost:8765/system/info \
  -H "Authorization: Bearer <access_token>"
```

### Шаг 7. Автозапуск через systemd (рекомендуется)

Создайте systemd-юнит для автоматического запуска при загрузке сервера:

```bash
sudo tee /etc/systemd/system/servertracker.service << 'EOF'
[Unit]
Description=ServerTracker API Agent
After=network.target docker.service
Wants=docker.service

[Service]
Type=simple
User=<ваш-пользователь>
WorkingDirectory=/path/to/ServerTrackerAPI
ExecStart=/path/to/ServerTrackerAPI/.venv/bin/python main.py
Restart=always
RestartSec=5

[Install]
WantedBy=multi-user.target
EOF
```

Замените `<ваш-пользователь>` и `/path/to/ServerTrackerAPI` на реальные значения.

```bash
sudo systemctl daemon-reload
sudo systemctl enable --now servertracker
sudo systemctl status servertracker
```

### Шаг 8. Подключение с телефона

1. Убедитесь, что телефон и сервер в одной Wi-Fi сети (или связаны через Tailscale/WireGuard)
2. Узнайте IP сервера: `ip addr show | grep "inet " | grep -v 127.0.0.1`
3. Если на сервере активен файрвол (UFW), откройте порт: `sudo ufw allow 8765/tcp`
4. В приложении ServerTracker добавьте сервер: укажите IP, порт `8765` и пароль (`secret_key` из `config.yaml`)

---

## Настройка TLS (опционально)

Для шифрования трафика (рекомендуется при доступе не через VPN):

```bash
# Создание самоподписанного сертификата
sudo mkdir -p /etc/servertracker
sudo openssl req -x509 -newkey rsa:4096 -keyout /etc/servertracker/key.pem \
  -out /etc/servertracker/cert.pem -days 365 -nodes \
  -subj "/CN=$(hostname)"

# Сделать ключ доступным для пользователя API
sudo chmod 644 /etc/servertracker/key.pem
```

Укажите пути в `config.yaml`:

```yaml
tls:
  cert: /etc/servertracker/cert.pem
  key: /etc/servertracker/key.pem
```

---

## API-эндпоинты

Базовый URL: `http://<host>:8765`

### Аутентификация

Все эндпоинты (кроме `/health`, `/auth/login`, `/auth/refresh`) требуют заголовка:

```
Authorization: Bearer <access_token>
```

| Метод | Путь | Описание |
|-------|------|----------|
| POST | `/auth/login` | Логин по паролю, возвращает access + refresh токены |
| POST | `/auth/refresh` | Обновление access_token по refresh_token |
| POST | `/auth/logout` | Отзыв refresh_token |

#### Примеры

```bash
# Логин
curl -X POST http://localhost:8765/auth/login \
  -H "Content-Type: application/json" \
  -d '{"password": "ваш-секретный-ключ"}'

# Ответ:
# { "access_token": "eyJ...", "refresh_token": "eyJ...", "expires_in": 86400 }

# Обновление токена
curl -X POST http://localhost:8765/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{"refresh_token": "eyJ..."}'

# Выход
curl -X POST http://localhost:8765/auth/logout \
  -H "Content-Type: application/json" \
  -d '{"refresh_token": "eyJ..."}'
```

### Системные метрики

| Метод | Путь | Описание |
|-------|------|----------|
| GET | `/system/info` | CPU, RAM, диски, сеть, uptime, температура |

```bash
curl http://localhost:8765/system/info \
  -H "Authorization: Bearer <token>"
```

### Docker

| Метод | Путь | Описание |
|-------|------|----------|
| GET | `/docker/containers` | Список контейнеров (фильтры: `status`, `search`, `limit`, `offset`) |
| GET | `/docker/containers/{id}` | Детали контейнера (env, volumes, networks, labels) |
| POST | `/docker/containers/{id}/start` | Запуск контейнера |
| POST | `/docker/containers/{id}/stop` | Остановка контейнера |
| POST | `/docker/containers/{id}/restart` | Перезапуск контейнера |
| GET | `/docker/containers/{id}/logs` | Логи контейнера (параметр: `lines`) |
| GET | `/docker/containers/{id}/stats` | CPU, RAM, сеть контейнера |

```bash
# Список запущенных контейнеров
curl "http://localhost:8765/docker/containers?status=running" \
  -H "Authorization: Bearer <token>"

# Остановка контейнера
curl -X POST http://localhost:8765/docker/containers/a1b2c3d4/stop \
  -H "Authorization: Bearer <token>"

# Логи (последние 100 строк)
curl "http://localhost:8765/docker/containers/a1b2c3d4/logs?lines=100" \
  -H "Authorization: Bearer <token>"
```

### WebSocket

| Путь | Описание |
|------|----------|
| `/ws/metrics?token=<access_token>` | Стриминг системных метрик (каждые N секунд) |
| `/ws/logs/{container_id}?token=<access_token>` | Стриминг логов контейнера в реальном времени |

При невалидном токене соединение закрывается с кодом `4401`.

### Health Check

```bash
curl http://localhost:8765/health
# { "status": "ok", "server_name": "my-server" }
```

---

## Коды ошибок

Все ошибки возвращаются в формате:

```json
{ "detail": "описание ошибки", "error_code": "КОД" }
```

| HTTP-код | Описание |
|----------|----------|
| 401 | Невалидный или истёкший токен |
| 403 | Доступ запрещён (IP / команда не в whitelist) |
| 404 | Контейнер или сервис не найден |
| 422 | Невалидное тело запроса |
| 503 | Docker daemon недоступен |

---

## Интерактивная документация

Swagger UI доступна при запущенном сервере:

```
http://localhost:8765/docs
```
