import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Scanner;

// главный класс — здесь меню и запуск программы
public class Main {

    private final Cipher cipher = new Cipher();
    private final FileManager fileManager = new FileManager();
    private final Validator validator = new Validator();
    private final BruteForce bruteForce = new BruteForce();
    private final StatisticalAnalyzer statisticalAnalyzer = new StatisticalAnalyzer();
    private final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        new Main().run();
    }

    // показываем меню снова и снова, пока пользователь не выйдет
    private void run() {
        System.out.println("Корень проекта: " + fileManager.projectRoot());
        System.out.println("Рабочая папка JVM: " + Paths.get(System.getProperty("user.dir")).toAbsolutePath());
        System.out.println("Файл можно указать:");
        System.out.println("  — полным путём: C:\\Users\\user\\Documents\\note.txt");
        System.out.println("  — относительным: myfile.txt (ищется в текущей папке, проекте и домашней директории)");
        System.out.println("  — из samples: samples/input.txt\n");

        boolean running = true;

        while (running) {
            printMenu();
            String choice = scanner.nextLine().trim();

            try {
                switch (choice) {
                    case "1" -> handleEncrypt();
                    case "2" -> handleDecrypt();
                    case "3" -> handleBruteForce();
                    case "4" -> handleStatisticalAnalysis();
                    case "0", "exit", "выход" -> running = false;
                    default -> System.out.println("Неизвестная команда. Выберите пункт из меню.");
                }
            } catch (IOException e) {
                System.out.println("Ошибка работы с файлом: " + e.getMessage());
            } catch (NumberFormatException e) {
                System.out.println("Неверный формат числа для ключа.");
            } catch (IllegalArgumentException e) {
                System.out.println("Ошибка: " + e.getMessage());
            }

            System.out.println();
        }

        System.out.println("До свидания!");
    }

    private void printMenu() {
        System.out.println("=== Cryptanalyzer — шифр Цезаря ===");
        System.out.println("1 — Шифрование");
        System.out.println("2 — Расшифровка с ключом");
        System.out.println("3 — Расшифровка (brute force)");
        System.out.println("4 — Расшифровка (статистический анализ)");
        System.out.println("0 — Выход");
        System.out.print("Выберите режим: ");
    }

    // режим 1: берём текст из файла, шифруем, сохраняем в другой файл
    private void handleEncrypt() throws IOException {
        String inputFile = resolvePath(ask("Путь к исходному файлу: "));
        String outputFile = resolvePath(ask("Путь к выходному файлу: "));
        int key = askKey();

        validateInputFile(inputFile);
        validateOutputFile(outputFile);
        validateKey(key);

        String text = fileManager.readFile(inputFile);
        validateInputText(inputFile, text);

        String encrypted = cipher.encrypt(text, key);
        validateOutputText("шифрования", text, encrypted);
        fileManager.writeFile(encrypted, outputFile);

        printSuccess(outputFile, encrypted.length());
    }

    // режим 2: расшифровываем файл, если ключ уже известен
    private void handleDecrypt() throws IOException {
        String inputFile = resolvePath(ask("Путь к зашифрованному файлу: "));
        String outputFile = resolvePath(ask("Путь к выходному файлу: "));
        int key = askKey();

        validateInputFile(inputFile);
        validateOutputFile(outputFile);
        validateKey(key);

        String text = fileManager.readFile(inputFile);
        validateInputText(inputFile, text);

        String decrypted = cipher.decrypt(text, key);
        validateOutputText("расшифровки", text, decrypted);
        fileManager.writeFile(decrypted, outputFile);

        printSuccess(outputFile, decrypted.length());
    }

    // режим 3: ключ неизвестен — пробуем все ключи и выбираем лучший
    private void handleBruteForce() throws IOException {
        String inputFile = resolvePath(ask("Путь к зашифрованному файлу: "));
        String representativeFile = resolveOptionalPath(
                askOptional("Путь к файлу-образцу (Enter — пропустить): "));
        String outputFile = resolvePath(ask("Путь к выходному файлу: "));

        validateInputFile(inputFile);
        validateOutputFile(outputFile);
        if (representativeFile != null) {
            validateInputFile(representativeFile);
        }

        bruteForce.decrypt(inputFile, outputFile, representativeFile, fileManager, validator);
        System.out.println("Расшифровка методом brute force завершена.");
    }

    // режим 4: ключ подбираем по частоте букв (нужен файл-образец)
    private void handleStatisticalAnalysis() throws IOException {
        String inputFile = resolvePath(ask("Путь к зашифрованному файлу: "));
        String representativeFile = resolvePath(ask("Путь к файлу-образцу (обязательно): "));
        String outputFile = resolvePath(ask("Путь к выходному файлу: "));

        validateInputFile(inputFile);
        validateInputFile(representativeFile);
        validateOutputFile(outputFile);

        statisticalAnalyzer.decrypt(inputFile, outputFile, representativeFile, fileManager, validator);
        System.out.println("Расшифровка методом статистического анализа завершена.");
    }

    // спрашиваем у пользователя текст и чистим путь от кавычек
    private String ask(String prompt) {
        System.out.print(prompt);
        return normalizePath(scanner.nextLine());
    }

    private String askOptional(String prompt) {
        System.out.print(prompt);
        return normalizePath(scanner.nextLine());
    }

    // убираем лишние пробелы и кавычки вокруг пути
    private String normalizePath(String path) {
        if (path == null) {
            return "";
        }

        path = path.trim();
        if (path.length() >= 2) {
            char first = path.charAt(0);
            char last = path.charAt(path.length() - 1);
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                path = path.substring(1, path.length() - 1).trim();
            }
        }
        return path;
    }

    // проверяем, что в файле есть текст
    private void validateInputText(String inputFile, String text) throws IOException {
        if (text == null || text.isBlank()) {
            Path path = Paths.get(inputFile);
            long bytes = Files.exists(path) ? Files.size(path) : -1;
            throw new IllegalArgumentException(
                    "Исходный файл пустой или содержит только пробелы: " + path.toAbsolutePath()
                            + " (размер на диске: " + bytes + " байт). "
                            + "Проверьте путь или укажите полный путь к файлу.");
        }
    }

    // если после шифрования ничего не получилось — текст не подходит
    private void validateOutputText(String operation, String input, String output) {
        if (output != null && !output.isEmpty()) {
            return;
        }

        int encodable = cipher.countEncodableChars(input);
        throw new IllegalArgumentException(
                "После " + operation + " получился пустой текст. "
                        + "В файле символов: " + input.length()
                        + ", подходят под алфавит: " + encodable + ". "
                        + "Нужен английский текст (a-z), знаки . , \" ' : - ! ? и пробелы. "
                        + "Русские буквы и цифры не шифруются.");
    }

    private void printSuccess(String outputFile, int charCount) {
        System.out.println("Готово: " + Paths.get(outputFile).toAbsolutePath());
        System.out.println("Символов записано: " + charCount);
    }

    private int askKey() {
        System.out.print("Ключ (сдвиг, 0-" + (Cipher.size() - 1) + "): ");
        return Integer.parseInt(scanner.nextLine().trim());
    }

    private void validateInputFile(String path) {
        if (!validator.isFileExists(path)) {
            throw new IllegalArgumentException(
                    "Файл не найден: " + Paths.get(path).toAbsolutePath()
                            + ". Укажите полный путь или положите файл в текущую папку, проект или домашнюю директорию.");
        }
    }

    // из короткого пути делаем полный путь на диске
    private String resolvePath(String userPath) {
        return fileManager.resolve(userPath).toString();
    }

    // если пользователь просто нажал Enter — считаем, что файла нет
    private String resolveOptionalPath(String userPath) {
        if (userPath == null || userPath.isBlank()) {
            return null;
        }
        return resolvePath(userPath);
    }

    private void validateOutputFile(String path) {
        if (!validator.isSafeOutputPath(path)) {
            throw new IllegalArgumentException("Недопустимый выходной файл: " + path);
        }
    }

    private void validateKey(int key) {
        if (!validator.isValidKey(key)) {
            throw new IllegalArgumentException(
                    "Ключ должен быть от 0 до " + (Cipher.size() - 1));
        }
    }

}
