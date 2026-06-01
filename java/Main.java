import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Scanner;

// программа запускается отсюда: показываем меню и обрабатываем выбор пользователя
public class Main {

    private final Scanner scanner = new Scanner(System.in);
    private final Validator validator = new Validator();
    private final Cipher cipher = new Cipher();
    private final BruteForce bruteForce = new BruteForce();
    private final FileManager fileManager = new FileManager();
    private final StatisticalAnalyzer statisticalAnalyzer = new StatisticalAnalyzer();

    public static void main(String[] args) {
        new Main().run();
    }

    // варианты пунктов меню (храним здесь, отдельный файл не нужен)
    private enum MenuChoice {
        ENCRYPT,      // 1 — шифрование
        DECRYPT,      // 2 — расшифровка с ключом
        BRUTEFORCE,   // 3 — перебор ключей
        STATISTICS,   // 4 — статистика
        EXIT,         // 0 — выход
        UNKNOWN       // неверный ввод
    }

    // рисуем меню в консоли
    private void printMenu() {
        System.out.println("=== Cryptanalyzer — шифр Цезаря ===");
        System.out.println("1 — Шифрование");
        System.out.println("2 — Расшифровка с ключом");
        System.out.println("3 — Расшифровка (brute force)");
        System.out.println("4 — Расшифровка (статистический анализ)");
        System.out.println("0 — Выход");
        System.out.print("Выберите режим: ");
    }

    // главный цикл программы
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
            MenuChoice choice = parseMenuChoice(scanner.nextLine());

            if (choice == MenuChoice.UNKNOWN) {
                System.out.println("Неизвестная команда. Выберите пункт из меню.");
                System.out.println();
                continue;
            }

            if (choice == MenuChoice.EXIT) {
                running = false;
                continue;
            }

            try {
                handleChoice(choice);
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

    // превращаем введённую цифру или слово в пункт меню
    private MenuChoice parseMenuChoice(String input) {
        if (input == null) {
            return MenuChoice.UNKNOWN;
        }

        String code = input.trim();
        return switch (code) {
            case "1" -> MenuChoice.ENCRYPT;
            case "2" -> MenuChoice.DECRYPT;
            case "3" -> MenuChoice.BRUTEFORCE;
            case "4" -> MenuChoice.STATISTICS;
            case "0" -> MenuChoice.EXIT;
            default -> {
                if (code.equalsIgnoreCase("exit") || code.equalsIgnoreCase("выход")) {
                    yield MenuChoice.EXIT;
                }
                yield MenuChoice.UNKNOWN;
            }
        };
    }

    // вызываем нужный режим по выбору из меню
    private void handleChoice(MenuChoice choice) throws IOException {
        switch (choice) {
            case ENCRYPT -> handleEncrypt();
            case DECRYPT -> handleDecrypt();
            case BRUTEFORCE -> handleBruteForce();
            case STATISTICS -> handleStatisticalAnalysis();
            default -> {
            }
        }
    }

    // спрашиваем ключ (сдвиг)
    private int askKey() {
        System.out.print("Ключ (сдвиг, 0-" + (Cipher.size() - 1) + "): ");
        return Integer.parseInt(scanner.nextLine().trim());
    }

    // вопрос, на который можно ответить пустой строкой
    private String askOptional(String prompt) {
        System.out.print(prompt);
        return normalizePath(scanner.nextLine());
    }

    // обычный вопрос пользователю
    private String ask(String prompt) {
        System.out.print(prompt);
        return normalizePath(scanner.nextLine());
    }

    // чистим путь от пробелов и кавычек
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

    // получаем полный путь к файлу на диске
    private String resolvePath(String userPath) {
        return fileManager.resolve(userPath).toString();
    }

    // то же, но пустой ввод означает «файл не нужен»
    private String resolveOptionalPath(String userPath) {
        if (userPath == null || userPath.isBlank()) {
            return null;
        }
        return resolvePath(userPath);
    }

    // ключ должен быть от 0 до 35
    private void validateKey(int key) {
        if (!validator.isValidKey(key)) {
            throw new IllegalArgumentException(
                    "Ключ должен быть от 0 до " + (Cipher.size() - 1));
        }
    }

    // проверяем, что в выходной файл можно писать
    private void validateOutputFile(String path) {
        if (!validator.isSafeOutputPath(path)) {
            throw new IllegalArgumentException("Недопустимый выходной файл: " + path);
        }
    }

    // проверяем, что входной файл есть
    private void validateInputFile(String path) {
        if (!validator.isFileExists(path)) {
            throw new IllegalArgumentException(
                    "Файл не найден: " + Paths.get(path).toAbsolutePath()
                            + ". Укажите полный путь или положите файл в текущую папку, проект или домашнюю директорию.");
        }
    }

    // в файле должен быть текст, а не пустота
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

    // после шифрования или расшифровки текст не должен быть пустым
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

    // сообщаем, что всё получилось
    private void printSuccess(String outputFile, int charCount) {
        System.out.println("Готово: " + Paths.get(outputFile).toAbsolutePath());
        System.out.println("Символов записано: " + charCount);
    }

    // режим 2: ключ известен, просто расшифровываем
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

    // режим 4: ключ подбираем по частоте букв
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

    // режим 1: шифруем файл с заданным ключом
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

    // режим 3: ключ неизвестен, перебираем все варианты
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
}
