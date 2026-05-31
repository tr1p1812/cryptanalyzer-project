import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

// работа с файлами: поиск пути, чтение и запись
public class FileManager {

    private final Path projectRoot = findProjectRoot();

    public Path projectRoot() {
        return projectRoot;
    }

    // полный путь оставляем как есть, короткий ищем в нескольких папках
    public Path resolve(String userPath) {
        if (userPath == null || userPath.trim().isEmpty()) {
            throw new IllegalArgumentException("Путь к файлу не указан.");
        }

        Path path = Paths.get(userPath.trim());
        if (path.isAbsolute()) {
            return path.normalize();
        }

        // ищем файл там, где он скорее всего лежит
        for (Path base : searchBases()) {
            Path candidate = base.resolve(path).normalize();
            if (Files.exists(candidate)) {
                return candidate;
            }
        }

        // файла ещё нет — сохраним в текущей папке
        return currentWorkingDirectory().resolve(path).normalize();
    }

    // открываем файл и читаем весь текст
    public String readFile(String filePath) throws IOException {
        Path path = Paths.get(filePath);
        StringBuilder content = new StringBuilder();

        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            char[] buffer = new char[8192];
            int read;
            while ((read = reader.read(buffer)) != -1) {
                content.append(buffer, 0, read);
            }
        }

        // убираем лишние символы в начале файла и приводим переносы строк к одному виду
        String text = content.toString().replace("\r\n", "\n").replace("\r", "\n");
        if (!text.isEmpty() && text.charAt(0) == '\uFEFF') {
            text = text.substring(1);
        }
        return text;
    }

    // сохраняем текст в файл; папку создаём, если её ещё нет
    public void writeFile(String content, String filePath) throws IOException {
        Path path = Paths.get(filePath);
        Path parent = path.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            writer.write(content);
        }
    }

    // где программа ищет файлы
    private List<Path> searchBases() {
        List<Path> bases = new ArrayList<>();
        bases.add(currentWorkingDirectory());
        bases.add(projectRoot);
        bases.add(Paths.get(System.getProperty("user.home")));
        return bases;
    }

    // ищем папку cryptanalyzer (где есть java и samples)
    private static Path findProjectRoot() {
        Path cwd = currentWorkingDirectory();

        for (int depth = 0; depth < 6 && cwd != null; depth++) {
            if (Files.isDirectory(cwd.resolve("samples"))
                    && Files.isDirectory(cwd.resolve("java"))) {
                return cwd;
            }
            cwd = cwd.getParent();
        }

        return currentWorkingDirectory();
    }

    private static Path currentWorkingDirectory() {
        return Paths.get(System.getProperty("user.dir")).toAbsolutePath().normalize();
    }
}
