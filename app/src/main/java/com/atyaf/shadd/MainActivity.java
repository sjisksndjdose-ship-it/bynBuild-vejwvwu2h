package com.atyaf.shadd;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String[] MAIN_MENU = {
            "لم يعجبني", "إساءة للأطفال", "عنف", "سلع وخدمات غير قانونية",
            "محتوى للكبار غير قانوني", "معلومات خاصة", "نصب أو احتيال",
            "حقوق النشر", "إزعاج", "أخرى", "ليس مخالفاً، ولكن يجب إزالته"
    };
    private static final String[] CHILD_ABUSE_SUB = {"إساءة جنسية لأطفال", "اعتداء جنسي على الأطفال"};
    private static final String[] VIOLENCE_SUB = {"إهانات أو معلومات مضللة", "رسومات أو محتوى مشبوه", "عنف شديد، تشريح", "خطاب أو رموز كراهية", "دعوة للعنف", "جريمة منظمة", "إرهاب", "إساءة لحيوان"};
    private static final String[] ILLEGAL_GOODS_SUB = {"أسلحة", "مخدرات", "وثائق مزيفة", "مال مزيف", "أدوات وبرامج اختراق", "بضائع مزيفة", "سلع وخدمات أخرى"};
    private static final String[] ADULT_ILLEGAL_SUB = {"إساءة للأطفال", "خدمات جنسية غير مصرّح بها", "إساءة لحيوان", "صور جنسية دون موافقة", "إباحية", "محتوى جنسي غير قانوني آخر"};
    private static final String[] PRIVATE_INFO_SUB = {"صور خاصة", "رقم الهاتف", "العنوان", "وثائق أو بيانات مسروقة", "معلومات شخصية أخرى"};
    private static final String[] SCAM_SUB = {"انتحال شخصية", "مطالبات مالية خادعة أو غير واقعية", "برامج ضارة أو تصيّد", "بائع أو منتج أو خدمة احتيالية"};
    private static final String[] SPAM_SUB = {"إهانات أو معلومات مضللة", "ترويج لمحتوى غير قانوني", "الترويج لمحتوى آخر"};
    private static final String[] OTHER_SUB = {"لم يعجبني", "معلومات مزيفة أو تشهير", "محتوى للكبار غير قانوني", "سلع وخدمات غير قانونية", "شيء آخر"};

    private LocalStore store;
    private View pageSend, pageLogs, pageSettings;
    private Button navSend, navLogs, navSettings;
    private TextView tvSummaryStats, tvStatus, tvLogsContent, tvAccountsList;
    private EditText etPhoneNumber, etOtpCode, etPassword2FA;

    private String pendingHash = "";
    private int pendingDc = 2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        store = new LocalStore(this);
        pageSend = findViewById(R.id.pageSend);
        pageLogs = findViewById(R.id.pageLogs);
        pageSettings = findViewById(R.id.pageSettings);

        navSend = findViewById(R.id.navSend);
        navLogs = findViewById(R.id.navLogs);
        navSettings = findViewById(R.id.navSettings);

        tvSummaryStats = findViewById(R.id.tvSummaryStats);
        tvStatus = findViewById(R.id.tvStatus);
        tvLogsContent = findViewById(R.id.tvLogsContent);
        tvAccountsList = findViewById(R.id.tvAccountsList);

        etPhoneNumber = findViewById(R.id.etPhoneNumber);
        etOtpCode = findViewById(R.id.etOtpCode);
        etPassword2FA = findViewById(R.id.etPassword2FA);

        navSend.setOnClickListener(v -> switchTab(0));
        navLogs.setOnClickListener(v -> switchTab(1));
        navSettings.setOnClickListener(v -> switchTab(2));

        findViewById(R.id.btnViolationType).setOnClickListener(v -> showMainViolationMenu());
        findViewById(R.id.btnAddLinks).setOnClickListener(v -> showInputDialog("إضافة روابط", "أدخل الروابط أو اليوزر", store.getLinks(), val -> {
            store.setLinks(val);
            tvStatus.setText("تم حفظ الروابط.");
        }));
        findViewById(R.id.btnReason).setOnClickListener(v -> showInputDialog("الكليشة", "اكتب السبب أو الكليشة", store.getReason(), val -> {
            store.setReason(val);
            tvStatus.setText("تم حفظ الكليشة.");
        }));
        findViewById(R.id.btnCount).setOnClickListener(v -> showInputDialog("عدد البلاغات لكل حساب", "مثال: 1", store.getCount(), val -> {
            store.setCount(val);
            tvStatus.setText("عدد البلاغات لكل حساب: " + val);
        }));
        findViewById(R.id.btnDelay).setOnClickListener(v -> showInputDialog("التأخير (ثواني)", "مثال: 0", store.getDelay(), val -> {
            store.setDelay(val);
            tvStatus.setText("التأخير: " + val + " ثانية");
        }));
        findViewById(R.id.btnInfo).setOnClickListener(v -> showInfoDialog());
        findViewById(R.id.btnClearInfo).setOnClickListener(v -> {
            store.setViolation(""); store.setReason(""); store.setCount(""); store.setDelay("");
            tvStatus.setText("تم حذف المعلومات.");
        });
        findViewById(R.id.btnClearLinks).setOnClickListener(v -> {
            store.setLinks("");
            tvStatus.setText("تم حذف الروابط.");
        });
        findViewById(R.id.btnStartReport).setOnClickListener(v -> startSimultaneousReport());
        findViewById(R.id.btnJoinChat).setOnClickListener(v -> showInputDialog("انضمام لمحادثة خاصة", "أدخل رابط الدعوة", "", val -> {
            if (!val.trim().isEmpty()) openUrl(val.trim());
        }));
        findViewById(R.id.btnDeveloper).setOnClickListener(v -> showDeveloperDialog());
        findViewById(R.id.btnMyAccounts).setOnClickListener(v -> switchTab(2));
        findViewById(R.id.btnClearLogs).setOnClickListener(v -> {
            store.clearLogs();
            refreshViews();
        });

        findViewById(R.id.btnSendCode).setOnClickListener(v -> {
            String phone = etPhoneNumber.getText().toString().trim();
            TelegramBridge.sendLoginCode(phone, (ok, hash, dc, needs2fa, msg) -> runOnUiThread(() -> {
                if (ok) { pendingHash = hash; pendingDc = dc; }
                tvStatus.setText(msg);
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
            }));
        });

        findViewById(R.id.btnVerifySession).setOnClickListener(v -> {
            String phone = etPhoneNumber.getText().toString().trim();
            String code = etOtpCode.getText().toString().trim();
            String pass = etPassword2FA.getText().toString().trim();
            TelegramBridge.verifyCodeAndPassword(phone, code, pass, pendingHash, pendingDc, (ok, acc, needsPass, msg) -> runOnUiThread(() -> {
                if (ok && acc != null) {
                    store.upsertAccount(acc);
                    etOtpCode.setText("");
                    etPassword2FA.setText("");
                    refreshViews();
                }
                tvStatus.setText(msg);
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
            }));
        });

        findViewById(R.id.btnToggleLastAccount).setOnClickListener(v -> {
            List<LocalStore.TelegramAccount> list = store.getAccounts();
            if (list.isEmpty()) return;
            LocalStore.TelegramAccount last = list.get(list.size() - 1);
            store.toggleAccountEnabled(last.phone);
            refreshViews();
            Toast.makeText(this, "تم تحديث حالة " + last.phone, Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btnRemoveLastSession).setOnClickListener(v -> {
            List<LocalStore.TelegramAccount> list = store.getAccounts();
            if (list.isEmpty()) return;
            LocalStore.TelegramAccount last = list.get(list.size() - 1);
            store.removeAccountByPhone(last.phone);
            refreshViews();
            Toast.makeText(this, "تم حذف " + last.phone, Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btnClearAllAccounts).setOnClickListener(v -> {
            store.clearAllAccounts();
            refreshViews();
            Toast.makeText(this, "تم حذف جميع الحسابات", Toast.LENGTH_SHORT).show();
        });

        refreshViews();
    }

    private void switchTab(int index) {
        pageSend.setVisibility(index == 0 ? View.VISIBLE : View.GONE);
        pageLogs.setVisibility(index == 1 ? View.VISIBLE : View.GONE);
        pageSettings.setVisibility(index == 2 ? View.VISIBLE : View.GONE);

        int active = ContextCompat.getColor(this, R.color.btn_purple);
        int inactive = 0xFF190E33;
        int white = ContextCompat.getColor(this, R.color.text_primary);
        int muted = ContextCompat.getColor(this, R.color.text_muted);

        navSend.setBackgroundTintList(ColorStateList.valueOf(index == 0 ? active : inactive));
        navSend.setTextColor(index == 0 ? white : muted);
        navLogs.setBackgroundTintList(ColorStateList.valueOf(index == 1 ? active : inactive));
        navLogs.setTextColor(index == 1 ? white : muted);
        navSettings.setBackgroundTintList(ColorStateList.valueOf(index == 2 ? active : inactive));
        navSettings.setTextColor(index == 2 ? white : muted);
        refreshViews();
    }

    private void refreshViews() {
        tvSummaryStats.setText("الحسابات النشطة: " + store.getEnabledAccountsCount() + " / " + store.getAccountsCount() + "  |  البلاغات: " + store.getTotalReports());
        String logs = store.getLogs();
        tvLogsContent.setText(logs.isEmpty() ? "لا توجد عمليات مسجلة بعد." : logs);
        tvAccountsList.setText(store.getAccountsSummary());
    }

    private void showMainViolationMenu() {
        new AlertDialog.Builder(this)
                .setTitle("نوع المخالفة")
                .setItems(MAIN_MENU, (d, which) -> {
                    switch (which) {
                        case 0: store.setViolation("لم يعجبني"); store.setReason(""); startSimultaneousReport(); break;
                        case 1: showSub("إساءة للأطفال", CHILD_ABUSE_SUB, "إساءة للأطفال"); break;
                        case 2: showSub("عنف", VIOLENCE_SUB, "عنف"); break;
                        case 3: showSub("سلع وخدمات غير قانونية", ILLEGAL_GOODS_SUB, "سلع وخدمات غير قانونية"); break;
                        case 4: showSub("محتوى للكبار غير قانوني", ADULT_ILLEGAL_SUB, "محتوى للكبار غير قانوني"); break;
                        case 5: showSub("معلومات خاصة", PRIVATE_INFO_SUB, "معلومات خاصة"); break;
                        case 6: showSub("نصب أو احتيال", SCAM_SUB, "نصب أو احتيال"); break;
                        case 7: store.setViolation("حقوق النشر"); promptOptionalReason(); break;
                        case 8: showSub("إزعاج", SPAM_SUB, "إزعاج"); break;
                        case 9: showSub("أخرى", OTHER_SUB, "أخرى"); break;
                        case 10: store.setViolation("ليس مخالفاً، ولكن يجب إزالته"); store.setReason(""); startSimultaneousReport(); break;
                    }
                }).show();
    }

    private void showSub(String title, String[] opts, String prefix) {
        new AlertDialog.Builder(this).setTitle(title).setItems(opts, (d, w) -> {
            store.setViolation(prefix + " > " + opts[w]);
            tvStatus.setText("المخالفة: " + store.getViolation());
            promptOptionalReason();
        }).show();
    }

    private void promptOptionalReason() {
        showInputDialog("الكليشة (اختياري)", "اكتب السبب أو اتركه فارغاً", store.getReason(), val -> {
            store.setReason(val);
            tvStatus.setText("المخالفة: " + store.getViolation());
        });
    }

    private void showInfoDialog() {
        String info = "الحسابات النشطة: " + store.getEnabledAccountsCount() + " / " + store.getAccountsCount()
                + "\nالروابط: " + (store.getLinks().isEmpty() ? "غير محدد" : store.getLinks())
                + "\nالمخالفة: " + (store.getViolation().isEmpty() ? "غير محدد" : store.getViolation())
                + "\nالعدد لكل حساب: " + (store.getCount().isEmpty() ? "1" : store.getCount())
                + "\nالتأخير: " + (store.getDelay().isEmpty() ? "0" : store.getDelay());
        new AlertDialog.Builder(this).setTitle("المعلومات الحالية").setMessage(info).setPositiveButton("إغلاق", null).show();
    }

    private void showDeveloperDialog() {
        new AlertDialog.Builder(this).setTitle("المطور")
                .setItems(new String[]{"@yokairos", "@nq6q6"}, (d, w) -> openUrl(w == 0 ? LocalStore.DEV_1_URL : LocalStore.DEV_2_URL)).show();
    }

    private void startSimultaneousReport() {
        String links = store.getLinks();
        String violation = store.getViolation();
        if (links.isEmpty()) { Toast.makeText(this, "أضف الروابط أولاً", Toast.LENGTH_SHORT).show(); return; }
        if (violation.isEmpty()) { Toast.makeText(this, "اختر نوع المخالفة أولاً", Toast.LENGTH_SHORT).show(); return; }
        List<LocalStore.TelegramAccount> active = store.getEnabledAccounts();
        if (active.isEmpty()) {
            Toast.makeText(this, "أضف حسابات نشطة من الإعدادات أولاً", Toast.LENGTH_SHORT).show();
            switchTab(2);
            return;
        }
        int count = 1;
        try { if (!store.getCount().isEmpty()) count = Math.max(1, Integer.parseInt(store.getCount().trim())); } catch (Exception ignored) {}
        int delay = 0;
        try { if (!store.getDelay().isEmpty()) delay = Math.max(0, Integer.parseInt(store.getDelay().trim())); } catch (Exception ignored) {}

        tvStatus.setText("جاري الإرسال المتزامن من " + active.size() + " حساب...");
        TelegramBridge.dispatchSimultaneous(active, links, violation, store.getReason(), count, delay, new TelegramBridge.ReportCallback() {
            @Override
            public void onAccountReport(String phone, String target, boolean ok, int totalSent, int totalPlanned) {
                runOnUiThread(() -> {
                    if (ok) store.incrementAccountSent(phone, 1);
                    tvStatus.setText("حساب " + phone + " -> " + target + " (" + totalSent + "/" + totalPlanned + ")");
                });
            }

            @Override
            public void onComplete(int totalSent, int totalPlanned, String summary) {
                runOnUiThread(() -> {
                    String time = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date());
                    store.addTotalReports(totalSent);
                    store.appendLog("[" + time + "] " + summary);
                    tvStatus.setText(summary);
                    refreshViews();
                    Toast.makeText(MainActivity.this, summary, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private interface TextCallback { void onSave(String val); }

    private void showInputDialog(String title, String hint, String current, TextCallback cb) {
        final EditText input = new EditText(this);
        input.setHint(hint);
        input.setText(current);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad, pad, pad);
        new AlertDialog.Builder(this).setTitle(title).setView(input)
                .setPositiveButton("حفظ", (d, w) -> cb.onSave(input.getText().toString().trim()))
                .setNegativeButton("إلغاء", null).show();
    }

    private void openUrl(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch (Exception e) { Toast.makeText(this, "تعذر فتح الرابط", Toast.LENGTH_SHORT).show(); }
    }
}
