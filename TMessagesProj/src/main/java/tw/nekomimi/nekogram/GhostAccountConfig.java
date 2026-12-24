package tw.nekomimi.nekogram;

import org.telegram.messenger.UserConfig;

import tw.nekomimi.nekogram.config.ConfigItem;

/**
 * Configuracao do Modo Fantasma por conta, como no AyuGram.
 *
 * Cada opcao guarda um valor por usuario (chave {@code <opcao>@<userId>}).
 * Conta que nunca mexeu na opcao herda o valor global antigo, entao quem
 * so usa uma conta nao percebe mudanca nenhuma. O valor global continua
 * existindo apenas como esse padrao herdado.
 */
public class GhostAccountConfig {

    public static boolean bool(int account, ConfigItem item) {
        long userId = userId(account);
        if (userId == 0) {
            return item.Bool();
        }
        return NekoConfig.getPreferences().getBoolean(key(item, userId), item.Bool());
    }

    public static void setBool(int account, ConfigItem item, boolean value) {
        long userId = userId(account);
        if (userId == 0) {
            item.setConfigBool(value);
            return;
        }
        NekoConfig.getPreferences().edit().putBoolean(key(item, userId), value).apply();
    }

    public static boolean toggle(int account, ConfigItem item) {
        boolean value = !bool(account, item);
        setBool(account, item, value);
        return value;
    }

    private static long userId(int account) {
        if (account < 0 || account >= UserConfig.MAX_ACCOUNT_COUNT) {
            return 0;
        }
        return UserConfig.getInstance(account).getClientUserId();
    }

    private static String key(ConfigItem item, long userId) {
        return item.getKey() + "@" + userId;
    }
}
