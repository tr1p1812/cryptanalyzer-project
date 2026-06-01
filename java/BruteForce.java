import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

// угадываем ключ: пробуем все 36 вариантов и выбираем лучший текст
public class BruteForce {

    // частые английские слова — по ним оцениваем, похож ли текст на нормальный
    private static final Set<String> COMMON_WORDS = new HashSet<>(Arrays.asList(
            "the", "and", "that", "have", "for", "not", "with", "you", "this", "but",
            "his", "from", "they", "she", "her", "been", "than", "its", "who", "did",
            "yes", "get", "has", "had", "was", "are", "all", "one", "our", "out",
            "day", "man", "new", "now", "old", "see", "way", "may", "say", "how"
    ));

    // меньше этого числа символов — ключ может угадаться неправильно
    private static final int MIN_RECOMMENDED_LENGTH = 50;

    private final Cipher cipher = new Cipher();

    // главный метод: читаем файлы, подбираем ключ, сохраняем расшифровку
    public void decrypt(String inputFile, String outputFile, String representativeFile,
                        FileManager fileManager, Validator validator) throws IOException {
        if (!validator.isFileExists(inputFile)) {
            throw new IOException("Входной файл не найден: " + inputFile);
        }
        if (!validator.isSafeOutputPath(outputFile)) {
            throw new IOException("Недопустимое имя выходного файла: " + outputFile);
        }

        String encrypted = fileManager.readFile(inputFile);
        validateEncryptedText(inputFile, encrypted);
        warnIfShortText(encrypted);

        String representative = representativeFile != null && validator.isFileExists(representativeFile)
                ? fileManager.readFile(representativeFile)
                : null;
        if (representativeFile != null) {
            warnIfBlankRepresentative(representativeFile, representative);
        }

        int key = findKey(encrypted, representative);
        String decrypted = cipher.decrypt(encrypted, key);
        fileManager.writeFile(decrypted, outputFile);

        System.out.println("Подобранный ключ: " + key);
    }

    // расшифровка строки без файлов (удобно для тестов)
    public String decryptByBruteForce(String encryptedText, String representativeText) {
        int key = findKey(encryptedText, representativeText);
        return cipher.decrypt(encryptedText, key);
    }

    // перебираем ключи от 0 до 35 и берём тот, у кого выше оценка
    public int findKey(String encryptedText, String representativeText) {
        int bestKey = 0;
        double bestScore = Double.NEGATIVE_INFINITY;

        for (int key = 0; key < Cipher.size(); key++) {
            String decrypted = cipher.decrypt(encryptedText, key);
            double score = scoreText(decrypted, representativeText);
            if (score > bestScore) {
                bestScore = score;
                bestKey = key;
            }
        }

        return bestKey;
    }

    // вытаскиваем слова из текста (только латиница, длина от 2 букв)
    private Set<String> extractWords(String text) {
        Set<String> words = new HashSet<>();
        for (String word : text.toLowerCase(Locale.ROOT).split("[^a-z]+")) {
            if (word.length() >= 2) {
                words.add(word);
            }
        }
        return words;
    }

    // плюс к оценке, если много «наших» символов
    private double scoreByAlphabetChars(String text) {
        if (text.isEmpty()) {
            return 0;
        }

        long valid = text.chars().filter(ch -> Cipher.contains((char) ch)).count();
        return (double) valid / text.length() * 30;
    }

    // плюс, если пробелов примерно столько же, как в обычном тексте
    private double scoreBySpaces(String text) {
        if (text.isEmpty()) {
            return 0;
        }

        long spaces = text.chars().filter(ch -> ch == ' ').count();
        double ratio = (double) spaces / text.length();
        double ideal = 0.15;
        return Math.max(0, 20 - Math.abs(ratio - ideal) * 200);
    }

    // плюс за совпадение со списком частых слов
    private double scoreByDictionary(String text) {
        Set<String> words = extractWords(text);
        if (words.isEmpty()) {
            return 0;
        }

        int matches = 0;
        for (String word : words) {
            if (COMMON_WORDS.contains(word)) {
                matches++;
            }
        }

        return (double) matches / words.size() * 50;
    }

    // плюс, если слова совпали с файлом-образцом
    private double scoreByWordOverlap(String text, String representativeText) {
        Set<String> referenceWords = extractWords(representativeText);
        if (referenceWords.isEmpty()) {
            return 0;
        }

        Set<String> decryptedWords = extractWords(text);
        int matches = 0;
        for (String word : decryptedWords) {
            if (referenceWords.contains(word)) {
                matches++;
            }
        }

        return (double) matches / referenceWords.size() * 100;
    }

    // складываем все части оценки в одно число
    private double scoreText(String text, String representativeText) {
        double score = 0;

        if (representativeText != null && !representativeText.isBlank()) {
            score += scoreByWordOverlap(text, representativeText);
        }

        score += scoreByDictionary(text);
        score += scoreBySpaces(text);
        score += scoreByAlphabetChars(text);

        return score;
    }

    // предупреждение, если образец пустой
    private void warnIfBlankRepresentative(String representativeFile, String representative) {
        if (representative == null || representative.isBlank()) {
            System.out.println("Предупреждение: файл-образец пустой: " + representativeFile + ". "
                    + "Brute force будет работать только по частым английским словам.");
        }
    }

    // предупреждение, если зашифрованный текст слишком короткий
    private void warnIfShortText(String encrypted) {
        int encodable = cipher.countEncodableChars(encrypted);
        if (encodable < MIN_RECOMMENDED_LENGTH) {
            System.out.println("Предупреждение: текст короткий (" + encodable
                    + " символов под алфавит, рекомендуется от " + MIN_RECOMMENDED_LENGTH + "). "
                    + "Ключ может быть подобран неверно. Используйте длинный текст, "
                    + "файл-образец или режим 2 с известным ключом.");
        }
    }

    // ошибка, если входной файл пустой
    private void validateEncryptedText(String inputFile, String encrypted) throws IOException {
        if (encrypted == null || encrypted.isBlank()) {
            throw new IOException(
                    "Зашифрованный файл пустой или содержит только пробелы: " + inputFile);
        }
    }
}
