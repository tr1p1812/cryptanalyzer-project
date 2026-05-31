import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;

// проверяем, что пользователь ввёл всё правильно
public class Validator {

    // в эти файлы писать нельзя
    private static final Set<String> FORBIDDEN_OUTPUT_NAMES = Set.of(
            ".bash_profile", "hosts", "passwd", "shadow"
    );

    // есть ли такой файл на диске
    public boolean isFileExists(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            return false;
        }
        return Files.isRegularFile(Paths.get(filePath));
    }

    // ключ — число от 0 до 35
    public boolean isValidKey(int key) {
        return key >= 0 && key < Cipher.size();
    }

    // можно ли писать в файл с таким именем
    public boolean isSafeOutputPath(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            return false;
        }

        Path path = Paths.get(filePath).getFileName();
        if (path == null) {
            return false;
        }

        String fileName = path.toString().toLowerCase();
        return !FORBIDDEN_OUTPUT_NAMES.contains(fileName);
    }
}
