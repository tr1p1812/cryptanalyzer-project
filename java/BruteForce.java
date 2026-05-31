import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

// угадываем ключ, перебирая все варианты от 0 до 35
// берём тот, где текст больше похож на нормальный английский
public class BruteForce {

    // для короткого текста brute force часто ошибается
    private static final int MIN_RECOMMENDED_LENGTH = 50;

    // простые английские слова — по ним проверяем, похож ли текст на настоящий
    private static final Set<String> COMMON_WORDS = new HashSet<>(Arrays.asList(
            "the", "and", "that", "have", "for", "not", "with", "you", "this", "but",
            "his", "from", "they", "she", "her", "been", "than", "its", "who", "did",
            "yes", "get", "has", "had", "was", "are", "all", "one", "our", "out",
            "day", "man", "new", "now", "old", "see", "way", "may", "say", "how"
    ));

    private final Cipher cipher = new Cipher();

    // пробуем каждый ключ и выбираем лучший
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

    public String decryptByBruteForce(String encryptedText, String representativeText) {
        int key = findKey(encryptedText, representativeText);
        return cipher.decrypt(encryptedText, key);
    }

    // читаем файлы, находим ключ, сохраняем результат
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

    private void validateEncryptedText(String inputFile, String encrypted) throws IOException {
        if (encrypted == null || encrypted.isBlank()) {
            throw new IOException(
                    "Зашифрованный файл пустой или содержит только пробелы: " + inputFile);
        }
    }

    private void warnIfShortText(String encrypted) {
        int encodable = cipher.countEncodableChars(encrypted);
        if (encodable < MIN_RECOMMENDED_LENGTH) {
            System.out.println("Предупреждение: текст короткий (" + encodable
                    + " символов под алфавит, рекомендуется от " + MIN_RECOMMENDED_LENGTH + "). "
                    + "Ключ может быть подобран неверно. Используйте длинный текст, "
                    + "файл-образец или режим 2 с известным ключом.");
        }
    }

    private void warnIfBlankRepresentative(String representativeFile, String representative) {
        if (representative == null || representative.isBlank()) {
            System.out.println("Предупреждение: файл-образец пустой: " + representativeFile + ". "
                    + "Brute force будет работать только по частым английским словам.");
        }
    }

    // считаем общий балл — насколько текст «похож на настоящий»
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

    // сколько слов совпало с файлом-образцом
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

    // сколько слов из текста есть в списке частых английских слов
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

    // в обычном тексте пробелов должно быть примерно 15%
    private double scoreBySpaces(String text) {
        if (text.isEmpty()) {
            return 0;
        }

        long spaces = text.chars().filter(ch -> ch == ' ').count();
        double ratio = (double) spaces / text.length();
        double ideal = 0.15;
        return Math.max(0, 20 - Math.abs(ratio - ideal) * 200);
    }

    // чем больше «правильных» символов, тем лучше
    private double scoreByAlphabetChars(String text) {
        if (text.isEmpty()) {
            return 0;
        }

        long valid = text.chars().filter(ch -> Cipher.contains((char) ch)).count();
        return (double) valid / text.length() * 30;
    }

    // вырезаем слова из текста (только английские буквы)
    private Set<String> extractWords(String text) {
        Set<String> words = new HashSet<>();
        for (String word : text.toLowerCase(Locale.ROOT).split("[^a-z]+")) {
            if (word.length() >= 2) {
                words.add(word);
            }
        }
        return words;
    }
}
