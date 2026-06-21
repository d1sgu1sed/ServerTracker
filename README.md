# ServerTracker

Мобильная система мониторинга и управления домашними серверами. Позволяет отслеживать метрики, управлять Docker-контейнерами и systemd-сервисами, выполнять команды — прямо с телефона.

---

## Архитектура

```
┌─────────────────────┐         ┌──────────────────────────┐
│  Android-приложение  │◄──────►│  ServerTrackerAPI         │
│  (Kotlin / Compose)  │  HTTP  │  (Python / FastAPI)       │
│                      │  WS    │  агент на каждом сервере  │
└─────────────────────┘         └───────────┬──────────────┘
                                            │
                                   ┌────────┴────────┐
                                   │  Host OS / Docker│
                                   └─────────────────┘
```

**Нет центрального бэкенда.** Каждый сервер (Raspberry Pi, Ubuntu Server, NAS и т.д.) запускает собственный экземпляр API-агента. Приложение подключается к агентам напрямую по локальной сети или через VPN (Tailscale / WireGuard).

---

## Компоненты

| Компонент | Описание | Документация |
|-----------|----------|--------------|
| [ServerTrackerAPI](ServerTrackerAPI/) | REST API + WebSocket агент, устанавливаемый на сервер | [README](ServerTrackerAPI/README.md) |
| [ServerTrackerAndroidApp](ServerTrackerAndroidApp/) | Android-клиент для мониторинга и управления | [README](ServerTrackerAndroidApp/README.md) |
| [TestContainers](TestContainers/) | Docker Compose с тестовыми контейнерами для разработки | — |

---

## Возможности

- **Мониторинг в реальном времени** — CPU, RAM, диски, сеть, температура, uptime через WebSocket
- **Docker** — список контейнеров, start/stop/restart, логи, live-статистика (CPU/RAM/сеть)
- **Systemd** — управление сервисами, просмотр логов
- **Терминал** — выполнение команд из whitelist
- **Алерты** — уведомления при превышении порогов CPU/RAM/диска
- **Безопасность** — JWT-аутентификация, опциональный TLS, фильтрация по IP

---

## Быстрый старт

### 1. Запуск API на сервере

```bash
cd ServerTrackerAPI
cp config.yaml.example config.yaml
# Отредактируйте config.yaml — обязательно смените secret_key

# Вариант А: Docker (рекомендуется)
docker compose up -d

# Вариант Б: Локально
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
python main.py
```

Подробная инструкция: [ServerTrackerAPI/README.md](ServerTrackerAPI/README.md)

### 2. Установка приложения

Откройте `ServerTrackerAndroidApp` в Android Studio, соберите и установите на устройство.

Подробная инструкция: [ServerTrackerAndroidApp/README.md](ServerTrackerAndroidApp/README.md)

### 3. Подключение

1. Телефон и сервер должны быть в одной сети (или связаны через VPN)
2. В приложении нажмите **+** и укажите IP, порт (`8765`) и пароль (`secret_key` из `config.yaml`)
3. Готово — Dashboard покажет метрики сервера в реальном времени

---

## Стек технологий

### API (агент)

| Компонент | Технология |
|-----------|------------|
| Язык | Python 3.11+ |
| Фреймворк | FastAPI |
| Аутентификация | JWT (HS256) |
| Метрики ОС | psutil |
| Docker API | docker-py |
| Упаковка | Docker / systemd |

### Android-приложение

| Компонент | Технология |
|-----------|------------|
| Язык | Kotlin |
| UI | Jetpack Compose + Material3 |
| DI | Hilt |
| БД | Room |
| Сеть | Retrofit 2 + OkHttp |
| Min SDK | API 26 (Android 8.0) |

---

## Структура репозитория

```
ServerTracker/
├── ServerTrackerAPI/           # Python FastAPI агент
│   ├── main.py                 # Точка входа
│   ├── config.yaml             # Конфигурация агента
│   ├── routers/                # Эндпоинты API
│   ├── services/               # Бизнес-логика
│   ├── models/                 # Pydantic-схемы
│   ├── middleware/             # JWT, IP-фильтр
│   ├── Dockerfile
│   └── docker-compose.yml
├── ServerTrackerAndroidApp/    # Kotlin/Compose приложение
│   └── app/src/main/kotlin/com/servertracker/
│       ├── data/               # API, Room, репозитории
│       ├── domain/             # Модели, use cases
│       ├── ui/                 # Экраны, навигация, тема
│       └── di/                 # Hilt-модули
├── TestContainers/             # Тестовые Docker-контейнеры
│   └── docker-compose.yml
└── CLAUDE.md                   # Техническое задание
```

---

## Безопасность

- Весь трафик может быть зашифрован через TLS (самоподписанный сертификат)
- JWT access_token (TTL 24ч) + refresh_token (TTL 30 дней)
- Токены хранятся в Android Keystore
- Команды `/exec` выполняются только из whitelist
- Опциональная фильтрация по IP-адресам
