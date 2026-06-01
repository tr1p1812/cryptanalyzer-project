import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;

// проверяем ввод пользователя перед шифрованием и записью
public class Validator {

    // в эти системные файлы писать нельзя
    private static final Set<String> FORBIDDEN_OUTPUT_NAMES = Set.of(
            ".bash_profile", "hosts", "passwd", "shadow"
    );

    // ключ должен быть от 0 до 35
    public boolean isValidKey(int key) {
        return key >= 0 && key < Cipher.size();
    }

    // имя выходного файла не из запрещённого списка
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

    // файл существует и это обычный файл, не папка
    public boolean isFileExists(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            return false;
        }
        return Files.isRegularFile(Paths.get(filePath));
    }
}
