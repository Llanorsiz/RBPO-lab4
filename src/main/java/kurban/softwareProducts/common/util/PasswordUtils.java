package kurban.softwareProducts.common.util;

public class PasswordUtils {
    public static boolean isWeak(String password) {
        return password == null
                || password.length() < 8
                || !password.matches("(?=.*\\p{L})(?=.*\\d).+");
    }
}
