import java.io.IOException;

// угадываем ключ, сравнивая как часто встречаются буквы
public class StatisticalAnalyzer {

    // для короткого текста частоты букв ненадёжны
    private static final int MIN_RECOMMENDED_LENGTH = 50;

    private final Cipher cipher = new Cipher();

    // для каждого ключа смотрим, насколько буквы похожи на образец
    public int findMostLikelyShift(String encryptedText, char[] alphabet, String representativeText) {
        double[] reference = buildFrequencyProfile(representativeText, alphabet.length);
        int bestShift = 0;
        double bestDeviation = Double.MAX_VALUE;

        for (int shift = 0; shift < alphabet.length; shift++) {
            String decrypted = cipher.decrypt(encryptedText, shift);
            double[] observed = buildFrequencyProfile(decrypted, alphabet.length);
            double deviation = sumSquaredDeviation(reference, observed);

            if (deviation < bestDeviation) {
                bestDeviation = deviation;
                bestShift = shift;
            }
        }

        return bestShift;
    }

    // читаем файлы, находим ключ, сохраняем расшифровку
    public void decrypt(String inputFile, String outputFile, String representativeFile,
                        FileManager fileManager, Validator validator) throws IOException {
        if (!validator.isFileExists(inputFile)) {
            throw new IOException("Входной файл не найден: " + inputFile);
        }
        if (!validator.isFileExists(representativeFile)) {
            throw new IOException("Файл-образец обязателен для статистического анализа: " + representativeFile);
        }
        if (!validator.isSafeOutputPath(outputFile)) {
            throw new IOException("Недопустимое имя выходного файла: " + outputFile);
        }

        String encrypted = fileManager.readFile(inputFile);
        validateEncryptedText(inputFile, encrypted);
        warnIfShortText("зашифрованный", encrypted);

        String representative = fileManager.readFile(representativeFile);
        validateRepresentativeText(representativeFile, representative);
        warnIfShortText("файл-образец", representative);

        int key = findMostLikelyShift(encrypted, Cipher.CHARS, representative);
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

    private void validateRepresentativeText(String representativeFile, String representative) throws IOException {
        if (representative == null || representative.isBlank()) {
            throw new IOException(
                    "Файл-образец пустой или содержит только пробелы: " + representativeFile);
        }
    }

    private void warnIfShortText(String label, String text) {
        int encodable = cipher.countEncodableChars(text);
        if (encodable < MIN_RECOMMENDED_LENGTH) {
            System.out.println("Предупреждение: " + label + " текст короткий (" + encodable
                    + " символов под алфавит, рекомендуется от " + MIN_RECOMMENDED_LENGTH + "). "
                    + "Ключ может быть подобран неверно.");
        }
    }

    // считаем, сколько раз встречается каждая буква
    private double[] buildFrequencyProfile(String text, int alphabetSize) {
        double[] counts = new double[alphabetSize];
        int total = 0;

        for (int i = 0; i < text.length(); i++) {
            int index = Cipher.indexOf(Cipher.normalizeChar(text.charAt(i)));
            if (index >= 0) {
                counts[index]++;
                total++;
            }
        }

        if (total == 0) {
            return counts;
        }

        double scale = 1000.0 / total;
        for (int i = 0; i < counts.length; i++) {
            counts[i] *= scale;
        }

        return counts;
    }

    // чем меньше число, тем ближе два текста по частоте букв
    private double sumSquaredDeviation(double[] reference, double[] observed) {
        double sum = 0;
        for (int i = 0; i < reference.length; i++) {
            double diff = reference[i] - observed[i];
            sum += diff * diff;
        }
        return sum;
    }
}
