package com.event.clock.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/**
 * 隐藏事件的全局显示开关。
 *
 * 默认是关的：即使某个事件被标记为隐藏，只要这里没打开，它在任何公开界面
 * 都不会出现。开关状态只保存在本机，不联网。
 */
public final class HiddenPrefs {

    private static final String FILE = "riguai_privacy";
    private static final String KEY_SHOW_HIDDEN = "show_hidden";
    private static final String KEY_PIN_SALT = "pin_salt";
    private static final String KEY_PIN_HASH = "pin_hash";

    private HiddenPrefs() {
    }

    public static boolean isShowHidden(Context context) {
        return prefs(context).getBoolean(KEY_SHOW_HIDDEN, false);
    }

    public static void setShowHidden(Context context, boolean showHidden) {
        prefs(context).edit().putBoolean(KEY_SHOW_HIDDEN, showHidden).apply();
    }

    public static boolean hasPin(Context context) {
        return prefs(context).getString(KEY_PIN_HASH, null) != null
                && prefs(context).getString(KEY_PIN_SALT, null) != null;
    }

    public static void setPin(Context context, String pin) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        prefs(context).edit()
                .putString(KEY_PIN_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
                .putString(KEY_PIN_HASH, Base64.encodeToString(digest(salt, pin), Base64.NO_WRAP))
                .apply();
    }

    public static boolean verifyPin(Context context, String pin) {
        SharedPreferences preferences = prefs(context);
        String salt = preferences.getString(KEY_PIN_SALT, null);
        String expected = preferences.getString(KEY_PIN_HASH, null);
        if (salt == null || expected == null) {
            return false;
        }
        try {
            byte[] stored = Base64.decode(expected, Base64.NO_WRAP);
            byte[] actual = digest(Base64.decode(salt, Base64.NO_WRAP), pin);
            return MessageDigest.isEqual(stored, actual);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public static void clearPin(Context context) {
        prefs(context).edit()
                .remove(KEY_PIN_SALT)
                .remove(KEY_PIN_HASH)
                .apply();
    }

    private static byte[] digest(byte[] salt, String pin) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(salt);
            digest.update((byte) ':');
            digest.update(pin.getBytes(StandardCharsets.UTF_8));
            return digest.digest();
        } catch (NoSuchAlgorithmException e) {
            // Android 的标准运行时一定有 SHA-256。
            throw new IllegalStateException(e);
        }
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }
}
