import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

// читаем и пишем файлы, ищем их на диске
public class FileManager {

    // сколько символов читаем за один раз
    private static final int READ_BUFFER = 8192;

    // папка проекта cryptanalyzer (где лежат java и samples)
    private final Path projectRoot = findProjectRoot();

    // отдаём путь к корню проекта
    public Path projectRoot() {
        return projectRoot;
    }

    // записываем текст в файл, папки создаём при необходимости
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

    // читаем весь файл в одну строку
    public String readFile(String filePath) throws IOException {
        Path path = Paths.get(filePath);
        StringBuilder content = new StringBuilder();

        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            char[] buffer = new char[READ_BUFFER];
            int read;
            while ((read = reader.read(buffer)) != -1) {
                content.append(buffer, 0, read);
            }
        }

        // приводим переносы строк к одному виду и убираем служебный символ в начале
        String text = content.toString().replace("\r\n", "\n").replace("\r", "\n");
        if (!text.isEmpty() && text.charAt(0) == '\uFEFF') {
            text = text.substring(1);
        }
        return text;
    }

    // находим полный путь: абсолютный оставляем, короткий ищем в нескольких папках
    public Path resolve(String userPath) {
        if (userPath == null || userPath.trim().isEmpty()) {
            throw new IllegalArgumentException("Путь к файлу не указан.");
        }

        Path path = Paths.get(userPath.trim());
        if (path.isAbsolute()) {
            return path.normalize();
        }

        for (Path base : searchBases()) {
            Path candidate = base.resolve(path).normalize();
            if (Files.exists(candidate)) {
                return candidate;
            }
        }

        // файла ещё нет — будем сохранять относительно текущей папки
        return currentWorkingDirectory().resolve(path).normalize();
    }

    // папка, из которой запустили программу
    private static Path currentWorkingDirectory() {
        return Paths.get(System.getProperty("user.dir")).toAbsolutePath().normalize();
    }

    // ищем вверх по дереву папку с java и samples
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

    // где ищем файлы, если путь короткий
    private List<Path> searchBases() {
        List<Path> bases = new ArrayList<>();
        bases.add(currentWorkingDirectory());
        bases.add(projectRoot);
        bases.add(Paths.get(System.getProperty("user.home")));
        return bases;
    }
}
