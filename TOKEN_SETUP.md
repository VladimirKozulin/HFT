# Настройка токена Tinkoff Invest API

## Шаг 1: Получение токена

1. Зайдите на [Tinkoff Invest](https://www.tinkoff.ru/invest/)
2. Войдите в свой аккаунт или зарегистрируйтесь
3. Перейдите в **Настройки** → **API**
4. Создайте **Sandbox токен** (для тестирования)

## Шаг 2: Настройка в проекте

Откройте файл `src/main/resources/application.yml` и замените:

```yaml
token: "YOUR_SANDBOX_TOKEN_HERE"
```

На ваш реальный токен:

```yaml
token: "t.ваш_токен_здесь"
```

## Шаг 3: Проверка

Запустите проект:

```bash
mvn clean package
java -jar target/HFT-1.0-SNAPSHOT.jar
```

Если токен правильный, вы увидите:
```
Starting Tinkoff HFT Parser v1.5...
INSTRUMENT_ID: BBG004730N88
Depth: 20
Streaming started. Collecting data for 30 seconds...
```

Если токен неправильный:
```
Stream error: UNAUTHENTICATED: 40003
```

## Важно!

- **НЕ коммитьте** файл с реальным токеном в git
- Используйте **sandbox токен** для тестирования
- Для production используйте **боевой токен**

## Безопасность

Добавьте в `.gitignore`:
```
src/main/resources/application.yml
```

И создайте `application.yml.example` с шаблоном.