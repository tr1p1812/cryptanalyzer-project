import java.util.HashMap;
import java.util.Map;

// шифрование и расшифровка текста
// каждая буква сдвигается в алфавите на число ключа
public class Cipher {

    // все символы, с которыми умеет работать программа (36 штук)
    public static final char[] CHARS = {
            'a', 'b', 'c', 'd', 'e', 'f', 'g', 'h', 'i', 'j', 'k', 'l', 'm',
            'n', 'o', 'p', 'q', 'r', 's', 't', 'u', 'v', 'w', 'x', 'y', 'z',
            '.', ',', '"', '\'', ':', '-', '!', '?', ' ', '\n'
    };

    // таблица: символ → его номер в алфавите
    private static final Map<Character, Integer> INDEX = buildIndex();

    // сдвигаем буквы вперёд — получаем шифротекст
    public String encrypt(String text, int shift) {
        return transform(text, shift);
    }

    // сдвигаем буквы назад — получаем исходный текст
    public String decrypt(String text, int shift) {
        return transform(text, -shift);
    }

    // сколько символов в тексте можно зашифровать
    public int countEncodableChars(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }

        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            if (indexOf(normalizeChar(text.charAt(i))) >= 0) {
                count++;
            }
        }
        return count;
    }

    // сколько всего символов в алфавите (это же максимальный ключ + 1)
    public static int size() {
        return CHARS.length;
    }

    public static boolean contains(char c) {
        return INDEX.containsKey(c);
    }

    // номер символа в алфавите, или -1 если символ не подходит
    public static int indexOf(char c) {
        return INDEX.getOrDefault(c, -1);
    }

    // берём символ по номеру; если номер большой — возвращаемся к началу алфавита
    public static char charAt(int index) {
        int normalized = Math.floorMod(index, CHARS.length);
        return CHARS[normalized];
    }

    private static Map<Character, Integer> buildIndex() {
        Map<Character, Integer> map = new HashMap<>(CHARS.length);
        for (int i = 0; i < CHARS.length; i++) {
            map.put(CHARS[i], i);
        }
        return map;
    }

    // проходим по каждой букве текста и сдвигаем её
    private String transform(String text, int shift) {
        if (text == null || text.isEmpty()) {
            return "";
        }

        int alphabetSize = size();
        int normalizedShift = Math.floorMod(shift, alphabetSize);
        StringBuilder result = new StringBuilder(text.length());

        for (int i = 0; i < text.length(); i++) {
            char c = normalizeChar(text.charAt(i));
            int index = indexOf(c);
            if (index < 0) {
                continue; // русские буквы и цифры пропускаем
            }
            result.append(charAt(index + normalizedShift));
        }

        return result.toString();
    }

    // Hello → hello
    public static char normalizeChar(char c) {
        if (c >= 'A' && c <= 'Z') {
            return (char) (c + ('a' - 'A'));
        }
        return c;
    }
}
