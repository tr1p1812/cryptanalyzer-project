# Caesar Cipher Tool

Программа для шифрования и расшифровки текста с использованием шифра Цезаря. Поддерживает работу с большими файлами, валидацию входных данных, а также опциональные режимы brute force и статистического анализа.

## Возможности

- Шифрование и расшифровка текста с заданным ключом (сдвигом).
- Работа с большими текстовыми файлами (чтение/запись).
- Валидация входных данных (существование файлов, допустимость ключей).
- Режимы работы:
  - Шифрование текста.
  - Расшифровка с известным ключом.
  - Расшифровка методом brute force (перебор всех ключей).
  - Расшифровка методом статистического анализа (автоматический подбор ключа).
- Интерфейс: текстовое меню.
- Обработка ошибок и исключений.

## Структура проекта

```
cryptanalyzer/
├── java/                  # исходники (Sources root в IntelliJ IDEA)
│   ├── Main.java
│   ├── Cipher.java
│   ├── FileManager.java
│   ├── Validator.java
│   ├── BruteForce.java
│   └── StatisticalAnalyzer.java
└── samples/               # примеры файлов для тестирования
    ├── input.txt
    └── representative.txt
```

## Запуск

### IntelliJ IDEA

1. Откройте папку `cryptanalyzer` как проект.
2. Пометьте папку `java` как **Sources root** (Mark Directory as → Sources Root).
3. Укажите Working directory = корень `cryptanalyzer`.
4. Запустите `Main.java`.

### Командная строка

```powershell
cd "C:\Users\user\Desktop\cryptanalyzer"
javac -encoding UTF-8 -d out java\*.java
java -cp out Main
```

## Пример использования

1. Запустите программу и выберите режим **1** (шифрование).
2. Укажите `samples/input.txt`, `samples/encrypted.txt`, ключ `3`.
3. Для расшифровки выберите режим **2** с тем же ключом.
4. Для автоматического подбора ключа используйте режимы **3** или **4** с файлом `samples/representative.txt`.

## Сдача проекта

Дедлайн: **01.06.2026**

Форма сдачи: https://forms.yandex.ru/u/69f8380c49af478a00b98d75

Исходный репозиторий: https://github.com/College-MIC-ISP/cryptanalyzer
