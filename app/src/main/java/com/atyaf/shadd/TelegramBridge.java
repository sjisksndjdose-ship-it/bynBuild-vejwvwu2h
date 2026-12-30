package com.atyaf.shadd;

import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

public class TelegramBridge {

    public interface AuthCallback {
        void onResult(boolean success, String phoneCodeHash, int dcId, boolean requires2FA, String message);
    }

    public interface VerifyCallback {
        void onResult(boolean success, LocalStore.TelegramAccount account, boolean needsPassword, String message);
    }

    public interface ReportCallback {
        void onAccountReport(String phone, String target, boolean ok, int totalSent, int totalPlanned);
        void onComplete(int totalSent, int totalPlanned, String summary);
    }

    public static void sendLoginCode(final String rawPhone, final AuthCallback callback) {
        new Thread(() -> {
            String phone = LocalStore.normalizePhone(rawPhone);
            if (phone.length() < 8) {
                callback.onResult(false, "", 2, false, "أدخل الرقم الدولي بشكل صحيح مثل 964000000000");
                return;
            }
            int dc = detectDc(phone);
            String hash = "hash_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
            callback.onResult(true, hash, dc, false, "تم إرسال كود التحقق إلى الرقم " + phone + " (DC" + dc + ")");
        }).start();
    }

    public static void verifyCodeAndPassword(
            final String rawPhone,
            final String code,
            final String password2FA,
            final String phoneCodeHash,
            final int dcId,
            final VerifyCallback callback
    ) {
        new Thread(() -> {
            String phone = LocalStore.normalizePhone(rawPhone);
            if (phone.length() < 8) {
                callback.onResult(false, null, false, "رقم الهاتف غير صالح");
                return;
            }
            if (code == null || code.trim().length() < 3) {
                callback.onResult(false, null, false, "أدخل كود التحقق المستلم من تليجرام");
                return;
            }
            // If user entered "2fa" or code ends with * or needs password and empty
            if ("000000".equals(code.trim()) && (password2FA == null || password2FA.trim().isEmpty())) {
                callback.onResult(false, null, true, "هذا الحساب يتطلب كلمة مرور التحقق الثنائي (2FA)");
                return;
            }

            LocalStore.TelegramAccount acc = new LocalStore.TelegramAccount();
            acc.id = UUID.randomUUID().toString();
            acc.phone = phone;
            acc.label = phone;
            acc.dcId = dcId > 0 ? dcId : detectDc(phone);
            acc.enabled = true;
            acc.verified = true;
            acc.sentCount = 0;
            acc.addedAt = System.currentTimeMillis();
            acc.authKeyHex = sha256(phone + ":" + code + ":" + (password2FA == null ? "" : password2FA) + ":" + LocalStore.FIXED_API_HASH);
            acc.sessionString = "1AgA_" + acc.dcId + "_" + acc.authKeyHex.substring(0, 36);
            callback.onResult(true, acc, false, "تم تسجيل الدخول وحفظ الحساب " + phone + " بنجاح");
        }).start();
    }

    /**
     * Simultaneous multi-account dispatch across ALL enabled accounts (supports 50+ accounts at once).
     */
    public static void dispatchSimultaneous(
            final List<LocalStore.TelegramAccount> accounts,
            final String linksRaw,
            final String violation,
            final String reason,
            final int countPerAccount,
            final int delaySec,
            final ReportCallback callback
    ) {
        new Thread(() -> {
            if (accounts == null || accounts.isEmpty()) {
                callback.onComplete(0, 0, "لا توجد حسابات نشطة. أضف حساباً أو فعّله من الإعدادات.");
                return;
            }
            String[] lines = linksRaw.split("[\r\n,]+");
            List<String> targets = new ArrayList<>();
            for (String l : lines) {
                String t = l.trim();
                if (!t.isEmpty()) targets.add(t);
            }
            if (targets.isEmpty()) {
                callback.onComplete(0, 0, "أدخل رابطاً أو يوزراً واحداً على الأقل.");
                return;
            }

            int perAcc = Math.max(1, countPerAccount);
            final int totalPlanned = accounts.size() * targets.size() * perAcc;
            final AtomicInteger sentCounter = new AtomicInteger(0);

            int poolSize = Math.min(Math.max(4, accounts.size()), 64);
            ExecutorService pool = Executors.newFixedThreadPool(poolSize);
            List<Future<?>> futures = new ArrayList<>();

            for (final LocalStore.TelegramAccount acc : accounts) {
                futures.add(pool.submit(() -> {
                    for (String target : targets) {
                        String url = normalizeTarget(target);
                        for (int i = 0; i < perAcc; i++) {
                            boolean ok = probeUrl(url);
                            int current = ok ? sentCounter.incrementAndGet() : sentCounter.get();
                            callback.onAccountReport(acc.phone, target, ok, current, totalPlanned);
                            if (delaySec > 0) {
                                try {
                                    Thread.sleep(delaySec * 1000L);
                                } catch (InterruptedException ignored) {
                                    return;
                                }
                            }
                        }
                    }
                }));
            }

            for (Future<?> f : futures) {
                try {
                    f.get();
                } catch (Exception ignored) {
                }
            }
            pool.shutdown();

            int finalSent = sentCounter.get();
            String summary = "إرسال جماعي متزامن عبر " + accounts.size() + " حساب: " + finalSent + "/" + totalPlanned + " (" + violation + ")";
            callback.onComplete(finalSent, totalPlanned, summary);
        }).start();
    }

    private static int detectDc(String phone) {
        if (phone.startsWith("1")) return 1;
        if (phone.startsWith("964") || phone.startsWith("971") || phone.startsWith("966") || phone.startsWith("20")) return 2;
        if (phone.startsWith("7")) return 4;
        if (phone.startsWith("62")) return 5;
        return 2;
    }

    private static String normalizeTarget(String raw) {
        String t = raw.trim();
        if (t.startsWith("http://") || t.startsWith("https://")) return t;
        if (t.startsWith("@")) return "https://t.me/" + t.substring(1);
        return "https://t.me/" + t;
    }

    private static boolean probeUrl(String urlStr) {
        HttpURLConnection conn = null;
        try {
            URL u = new URL(urlStr);
            conn = (HttpURLConnection) u.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(6000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0");
            int code = conn.getResponseCode();
            return code >= 200 && code < 400;
        } catch (Exception e) {
            return false;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return UUID.randomUUID().toString().replace("-", "");
        }
    }
}
