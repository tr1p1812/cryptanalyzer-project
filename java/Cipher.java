import java.util.HashMap;
import java.util.Map;

// здесь живёт шифр цезаря: каждая буква сдвигается на ключ в своём алфавите
public class Cipher {

    // буквы и знаки, с которыми умеем работать (всего 36)
    public static final char[] CHARS = {
            'a', 'b', 'c', 'd', 'e', 'f', 'g', 'h', 'i', 'j', 'k', 'l', 'm',
            'n', 'o', 'p', 'q', 'r', 's', 't', 'u', 'v', 'w', 'x', 'y', 'z',
            '.', ',', '"', '\'', ':', '-', '!', '?', ' ', '\n'
    };

    // чтобы быстро узнать номер символа в алфавите
    private static final Map<Character, Integer> INDEX = buildIndex();

    // сколько символов в алфавите (ключи от 0 до size - 1)
    public static int size() {
        return CHARS.length;
    }

    // проверяем, входит ли символ в наш алфавит
    public static boolean contains(char c) {
        return INDEX.containsKey(c);
    }

    // номер символа в алфавите (-1 если символ нам не подходит)
    public static int indexOf(char c) {
        return INDEX.getOrDefault(c, -1);
    }

    // берём символ по номеру, с зацикливанием если номер большой
    public static char charAt(int index) {
        int normalized = Math.floorMod(index, CHARS.length);
        return CHARS[normalized];
    }

    // большие буквы превращаем в маленькие
    public static char normalizeChar(char c) {
        if (c >= 'A' && c <= 'Z') {
            return (char) (c + ('a' - 'A'));
        }
        return c;
    }

    // один раз заполняем таблицу символ -> номер
    private static Map<Character, Integer> buildIndex() {
        Map<Character, Integer> map = new HashMap<>(CHARS.length);
        for (int i = 0; i < CHARS.length; i++) {
            map.put(CHARS[i], i);
        }
        return map;
    }

    // считаем, сколько символов в тексте можно зашифровать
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

    // расшифровка: сдвиг назад
    public String decrypt(String text, int shift) {
        return transform(text, -shift);
    }

    // шифрование: сдвиг вперёд
    public String encrypt(String text, int shift) {
        return transform(text, shift);
    }

    // проходим по тексту и сдвигаем только подходящие символы
    private String transform(String text, int shift) {
        if (text == null || text.isEmpty()) {
            return "";
        }

        int normalizedShift = Math.floorMod(shift, size());
        StringBuilder result = new StringBuilder(text.length());

        for (int i = 0; i < text.length(); i++) {
            char c = normalizeChar(text.charAt(i));
            int index = indexOf(c);
            if (index < 0) {
                continue; // русские буквы и цифры не трогаем
            }
            result.append(charAt(index + normalizedShift));
        }

        return result.toString();
    }
}
