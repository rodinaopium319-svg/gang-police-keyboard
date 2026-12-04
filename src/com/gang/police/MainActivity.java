package com.gang.police;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.Spanned;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.io.*;
import java.util.ArrayList;

public class MainActivity extends Activity {
    static final int S_LIST = 0, S_EDIT = 1, S_IO = 2, S_SET = 3, S_LAY = 4;
    Root root;
    LinearLayout content;
    TextView titleTv;
    Typeface tf;
    float dp;
    int screen = S_LIST;
    ArrayList<Store.Sc> list;
    int editIdx = -1;
    String editT = "", editX = "";
    boolean editC = true, editS = true;
    boolean merge = true;
    ArrayList<Store.Sc> pending;

    // ---------- views ----------
    final class Root extends FrameLayout {
        Bitmap sharp, blur;
        Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
        Root(Context c) {
            super(c);
            setWillNotDraw(false);
            sharp = Store.bmp(c, "a.webp"); blur = Store.bmp(c, "ab.webp");
        }
        void drawBg(Canvas c, Bitmap b, int w, int h) {
            if (b == null) { c.drawColor(0xFF1b1b1b); return; }
            float s = Math.max(w / (float) b.getWidth(), h / (float) b.getHeight());
            Matrix m = new Matrix();
            m.postScale(s, s);
            m.postTranslate((w - b.getWidth() * s) / 2, 0);
            c.drawBitmap(b, m, p);
        }
        Bitmap sharpFull, blurFull;
        Bitmap scaleCrop(Bitmap b, int w, int h) {
            if (b == null) return null;
            float sc = Math.max(w / (float) b.getWidth(), h / (float) b.getHeight());
            int sw = Math.round(b.getWidth() * sc), sh = Math.max(h, Math.round(b.getHeight() * sc));
            Bitmap big = Bitmap.createScaledBitmap(b, sw, sh, true);
            int x = Math.max(0, (sw - w) / 2);
            return Bitmap.createBitmap(big, x, 0, Math.min(w, sw), h);
        }
        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            if (w > 0 && h > 0) { sharpFull = scaleCrop(sharp, w, h); blurFull = scaleCrop(blur, w, h); }
        }
        @Override protected void onDraw(Canvas c) {
            if (sharpFull != null) c.drawBitmap(sharpFull, 0, 0, null); else c.drawColor(0xFF1b1b1b);
        }
        float x0, y0; boolean swiping;
        @Override public boolean onInterceptTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) { x0 = e.getX(); y0 = e.getY(); swiping = false; }
            else if (a == MotionEvent.ACTION_MOVE && !swiping && screen != S_EDIT) {
                float dx = e.getX() - x0, dy = e.getY() - y0;
                if (Math.abs(dx) > dp * 56 && Math.abs(dx) > Math.abs(dy) * 2) { swiping = true; return true; }
            }
            return false;
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            if (swiping && a == MotionEvent.ACTION_UP) {
                float dx = e.getX() - x0;
                swiping = false;
                if (Math.abs(dx) > dp * 70) go(dx > 0 ? 1 : -1);
            } else if (a == MotionEvent.ACTION_CANCEL) swiping = false;
            return true;
        }
    }

    static final int[] PAGES = {S_LIST, S_SET, S_LAY, S_IO};
    static final String[] PNAMES = {"الاختصارات", "الإعدادات", "الشكل", "التصدير"};
    LinearLayout tabs;
    ScrollView sv;

    int pageIdx() { for (int i = 0; i < PAGES.length; i++) if (PAGES[i] == screen) return i; return -1; }

    void go(int dir) {
        int i = pageIdx();
        if (i < 0) return;
        gotoPage(Math.max(0, Math.min(PAGES.length - 1, i + dir)));
    }

    void gotoPage(int n) {
        int i = pageIdx();
        if (n == i) return;
        show(PAGES[n]);
        if (i >= 0) {
            sv.setTranslationX(n > i ? -root.getWidth() * 0.6f : root.getWidth() * 0.6f);
            sv.setAlpha(0.2f);
            sv.animate().translationX(0).alpha(1f).setDuration(170).start();
        }
    }

    void updateTabs() {
        if (tabs == null) return;
        int cur = pageIdx();
        tabs.setVisibility(cur < 0 ? View.GONE : View.VISIBLE);
        for (int i = 0; i < tabs.getChildCount(); i++) {
            TextView t = (TextView) tabs.getChildAt(i);
            boolean on = i == cur;
            t.setBackground(on ? box(Color.argb(90, 26, 196, 154), Store.TEAL, 12, 1) : box(Color.argb(30, 255, 255, 255), 0, 12, 0));
            t.setTextColor(on ? Color.WHITE : 0xFFBEBEBE);
        }
    }

    final class Card extends LinearLayout {
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean sel = false;
        Card(Context c) {
            super(c);
            setOrientation(VERTICAL);
            setWillNotDraw(false);
            fill.setColor(Color.argb(22, 255, 255, 255));
            line.setStyle(Paint.Style.STROKE); line.setStrokeWidth(dp * 1.2f); line.setColor(Color.argb(170, 235, 235, 235));
        }
        @Override protected void onDraw(Canvas c) {
            RectF r = new RectF(dp, dp, getWidth() - dp, getHeight() - dp);
            float rad = 18 * dp;
            int[] a = new int[2], b = new int[2];
            getLocationOnScreen(a); root.getLocationOnScreen(b);
            Path path = new Path(); path.addRoundRect(r, rad, rad, Path.Direction.CW);
            c.save();
            c.clipPath(path);
            c.translate(b[0] - a[0], b[1] - a[1]);
            if (root.blurFull != null) c.drawBitmap(root.blurFull, 0, 0, null);
            c.restore();
            c.drawRoundRect(r, rad, rad, fill);
            if (sel) { line.setColor(Store.TEAL); line.setStrokeWidth(dp * 2.5f); } else { line.setColor(Color.argb(170, 235, 235, 235)); line.setStrokeWidth(dp * 1.2f); }
            c.drawRoundRect(r, rad, rad, line);
        }
    }

    final class Slider extends View {
        int min, max, val;
        String unit; boolean tenth;
        Runnable on;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Slider(Context c, int mn, int mx, int v) { super(c); min = mn; max = mx; val = v; }
        float frac() { return (val - min) / (float) (max - min); }
        @Override protected void onDraw(Canvas c) {
            float x0 = 18 * dp, x1 = getWidth() - 18 * dp, y = getHeight() / 2f;
            float th = 9 * dp;
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.argb(80, 255, 255, 255));
            c.drawRoundRect(new RectF(x0 - th / 2, y - th / 2, x1 + th / 2, y + th / 2), th / 2, th / 2, p);
            float xm = x1 - (x1 - x0) * frac();
            p.setColor(Store.TEAL);
            c.drawRoundRect(new RectF(xm, y - th / 2, x1 + th / 2, y + th / 2), th / 2, th / 2, p);
            p.setColor(Color.argb(90, 0, 0, 0)); c.drawCircle(xm, y + 1.5f * dp, 15 * dp, p);
            p.setColor(Color.WHITE); c.drawCircle(xm, y, 14 * dp, p);
            p.setColor(Store.TEAL); c.drawCircle(xm, y, 10 * dp, p);
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            getParent().requestDisallowInterceptTouchEvent(true);
            float x0 = 18 * dp, x1 = getWidth() - 18 * dp;
            float f = 1 - (e.getX() - x0) / (x1 - x0);
            f = Math.max(0, Math.min(1, f));
            int nv = min + Math.round(f * (max - min));
            if (nv != val) { val = nv; invalidate(); if (on != null) on.run(); }
            return true;
        }
    }

    // ---------- helpers ----------
    int d(int v) { return (int) (v * dp); }

    TextView tv(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(sp); t.setTextColor(color); t.setTypeface(tf);
        t.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        return t;
    }

    LinearLayout.LayoutParams lp(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w > 0 ? d(w) : w, h > 0 ? d(h) : h);
        p.setMargins(d(l), d(t), d(r), d(b));
        return p;
    }

    GradientDrawable box(int fill, int stroke, int rad, int sw) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill); g.setCornerRadius(d(rad));
        if (sw > 0) g.setStroke(d(sw), stroke);
        return g;
    }

    TextView btn(String s, boolean primary, final Runnable r) {
        TextView t = tv(s, 16, Color.WHITE);
        t.setGravity(Gravity.CENTER);
        t.setPadding(d(12), d(14), d(12), d(14));
        t.setBackground(primary ? box(Store.TEAL, 0, 16, 0) : box(Color.argb(90, 40, 38, 38), Color.argb(200, 235, 235, 235), 16, 1));
        t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { r.run(); } });
        return t;
    }

    EditText edit(String hint, String val, boolean multi) {
        EditText e = new EditText(this);
        e.setTypeface(tf); e.setTextColor(Color.WHITE); e.setHintTextColor(0x99FFFFFF); e.setHint(hint);
        e.setText(val); e.setTextSize(18);
        e.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        e.setBackground(box(Color.argb(40, 0, 0, 0), Color.argb(170, 235, 235, 235), 14, 1));
        e.setPadding(d(14), d(10), d(14), d(10));
        if (multi) { e.setMinLines(2); e.setMaxLines(6); e.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE); }
        else e.setSingleLine(true);
        return e;
    }

    Switch sw(boolean on) {
        Switch s = new Switch(this);
        s.setChecked(on);
        if (Build.VERSION.SDK_INT >= 23) {
            s.setThumbTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
            s.setTrackTintList(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_checked}, {}}, new int[]{Store.TEAL, 0xFF5A5A5A}));
        }
        return s;
    }

    View switchRow(String title, String sub, Switch s) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(tv(title, 17, Color.WHITE));
        col.addView(tv(sub, 12, 0xFFBEBEBE));
        r.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(s);
        r.setPadding(d(16), d(10), d(16), d(10));
        return r;
    }

    View sep() {
        View v = new View(this);
        v.setBackgroundColor(Color.argb(50, 255, 255, 255));
        LinearLayout.LayoutParams sp1 = new LinearLayout.LayoutParams(-1, 1); sp1.setMargins(d(16), 0, d(16), 0); v.setLayoutParams(sp1);
        return v;
    }

    Card card() {
        Card c = new Card(this);
        c.setLayoutParams(lp(-1, -2, 12, 6, 12, 6));
        return c;
    }

    TextView section(String s) {
        TextView t = tv(s, 19, Store.TEAL);
        t.setPadding(d(18), d(12), d(18), d(4));
        return t;
    }

    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    boolean imeEnabled() {
        String en = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_INPUT_METHODS);
        return en != null && en.contains(getPackageName());
    }

    // ---------- lifecycle ----------
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        dp = getResources().getDisplayMetrics().density;
        tf = Store.font(this);
        getWindow().setStatusBarColor(0xFF111111);
        getWindow().setNavigationBarColor(0xFF111111);
        root = new Root(this);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        // header
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setBackgroundColor(Color.argb(60, 0, 0, 0));
        titleTv = tv("GaNg PoLiCe", 22, Color.WHITE);
        titleTv.setPadding(d(16), 0, d(8), 0);
        h.addView(titleTv, new LinearLayout.LayoutParams(0, -2, 1));
        TextView kb = tv("اختيار الكيبورد", 12, Store.TEAL);
        kb.setGravity(Gravity.CENTER);
        kb.setPadding(d(14), d(7), d(14), d(7));
        kb.setBackground(box(Color.argb(30, 26, 196, 154), Color.argb(200, 26, 196, 154), 18, 1));
        kb.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker(); } });
        LinearLayout.LayoutParams kbp = new LinearLayout.LayoutParams(-2, -2); kbp.setMargins(d(12), 0, d(12), 0);
        h.addView(kb, kbp);
        col.addView(h, new LinearLayout.LayoutParams(-1, d(52)));
        tabs = new LinearLayout(this);
        tabs.setBackgroundColor(Color.argb(60, 0, 0, 0));
        tabs.setPadding(d(8), d(2), d(8), d(8));
        for (int i = 0; i < PAGES.length; i++) {
            final int pi = i;
            TextView t = tv(PNAMES[i], 14, Color.WHITE);
            t.setGravity(Gravity.CENTER);
            t.setPadding(d(4), d(8), d(4), d(8));
            t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { gotoPage(pi); } });
            tabs.addView(t, lp(0, -2, 3, 0, 3, 0));
            ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1;
        }
        col.addView(tabs, new LinearLayout.LayoutParams(-1, -2));
        View line = new View(this);
        line.setBackgroundColor(Color.argb(70, 255, 255, 255));
        col.addView(line, new LinearLayout.LayoutParams(-1, 1));
        sv = new ScrollView(this);
        sv.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 0, 0, d(24));
        sv.addView(content, new ViewGroup.LayoutParams(-1, -2));
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        show(S_LIST);
    }

    @Override protected void onResume() { super.onResume(); if (screen == S_LIST) show(S_LIST); }

    @Override public void onBackPressed() {
        if (screen != S_LIST) show(S_LIST); else super.onBackPressed();
    }

    void menu(View anchor) {
        PopupMenu m = new PopupMenu(this, anchor);
        String[] items = {"الاختصارات", "إعدادات الكيبورد", "شكل الكيبورد", "تصدير واستيراد", "تفعيل الكيبورد", "اختيار الكيبورد"};
        for (int i = 0; i < items.length; i++) m.getMenu().add(0, i, i, items[i]);
        m.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            public boolean onMenuItemClick(MenuItem it) {
                switch (it.getItemId()) {
                    case 0: show(S_LIST); break;
                    case 1: show(S_SET); break;
                    case 2: show(S_LAY); break;
                    case 3: show(S_IO); break;
                    case 4: startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)); break;
                    case 5: ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker(); break;
                }
                return true;
            }
        });
        m.show();
    }

    void show(int s) {
        screen = s;
        content.removeAllViews();
        list = Store.load(this);
        updateTabs();
        sv.setTranslationX(0); sv.setAlpha(1f);
        sv.scrollTo(0, 0);
        switch (s) {
            case S_LIST: buildList(); break;
            case S_EDIT: buildEdit(); break;
            case S_IO: buildIo(); break;
            case S_SET: buildSet(); break;
            case S_LAY: buildLay(); break;
        }
    }

    // ---------- list ----------
    void buildList() {
        if (!imeEnabled()) {
            Card c = card();
            c.addView(tv("الكيبورد لسه مش متفعل", 17, Color.WHITE), lp(-1, -2, 16, 12, 16, 2));
            c.addView(tv("فعّله من الإعدادات وبعدين اختاره كالكيبورد الحالي", 12, 0xFFBEBEBE), lp(-1, -2, 16, 0, 16, 8));
            LinearLayout r = new LinearLayout(this);
            r.addView(btn("تفعيل", true, new Runnable() { public void run() { startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)); } }), lp(0, -2, 0, 0, 6, 0));
            ((LinearLayout.LayoutParams) r.getChildAt(0).getLayoutParams()).weight = 1;
            r.addView(btn("اختيار الكيبورد", false, new Runnable() { public void run() { ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker(); } }), lp(0, -2, 6, 0, 0, 0));
            ((LinearLayout.LayoutParams) r.getChildAt(1).getLayoutParams()).weight = 1;
            c.addView(r, lp(-1, -2, 16, 0, 16, 12));
            content.addView(c);
        }
        content.addView(section("الاختصارات"));
        Card c = card();
        if (list.isEmpty()) c.addView(tv("مفيش اختصارات لسه. دوس إضافة اختصار.", 15, 0xFFBEBEBE), lp(-1, -2, 18, 20, 18, 20));
        for (int i = 0; i < list.size(); i++) {
            final int idx = i;
            Store.Sc sc = list.get(i);
            if (i > 0) c.addView(sep());
            LinearLayout r = new LinearLayout(this);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(d(12), d(10), d(12), d(10));
            TextView chip = tv(sc.t, 18, Color.WHITE);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(d(12), d(8), d(12), d(8));
            chip.setMinWidth(d(56));
            chip.setBackground(box(Color.argb(70, 26, 196, 154), Store.TEAL, 12, 1));
            r.addView(chip, lp(-2, -2, 0, 0, 10, 0));
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            TextView a = tv(sc.x, 16, Color.WHITE); a.setMaxLines(2); a.setEllipsize(android.text.TextUtils.TruncateAt.END);
            col.addView(a);
            col.addView(tv(sc.s ? "مسطرة ← يطلع النص" : "يطلع على طول", 12, 0xFFBEBEBE));
            r.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
            TextView x = tv("✕", 16, 0xFFC8C8C8);
            x.setGravity(Gravity.CENTER); x.setPadding(d(12), d(8), d(12), d(8));
            x.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { confirmDelete(idx); } });
            r.addView(x);
            r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openEdit(idx); } });
            c.addView(r);
        }
        content.addView(c);
        LinearLayout.LayoutParams bp = lp(-1, -2, 16, 10, 16, 6);
        content.addView(btn("+  إضافة اختصار", true, new Runnable() { public void run() { openEdit(-1); } }), bp);
        LinearLayout r = new LinearLayout(this);
        TextView e1 = btn("تصدير", false, new Runnable() { public void run() { show(S_IO); } });
        TextView e2 = btn("استيراد", false, new Runnable() { public void run() { show(S_IO); } });
        r.addView(e1, lp(0, -2, 0, 0, 6, 0)); r.addView(e2, lp(0, -2, 6, 0, 0, 0));
        ((LinearLayout.LayoutParams) e1.getLayoutParams()).weight = 1; ((LinearLayout.LayoutParams) e2.getLayoutParams()).weight = 1;
        content.addView(r, lp(-1, -2, 16, 0, 16, 0));
    }

    void confirmDelete(final int idx) {
        new AlertDialog.Builder(this).setMessage("مسح الاختصار \"" + list.get(idx).t + "\"؟")
            .setPositiveButton("مسح", new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int w) { list.remove(idx); Store.save(MainActivity.this, list); show(S_LIST); } })
            .setNegativeButton("إلغاء", null).show();
    }

    void openEdit(int idx) {
        editIdx = idx;
        if (idx >= 0) { Store.Sc s = list.get(idx); editT = s.t; editX = s.x; editC = s.c; editS = s.s; }
        else { editT = ""; editX = ""; editC = true; editS = true; }
        show(S_EDIT);
    }

    // ---------- add / edit ----------
    void buildEdit() {
        content.addView(section(editIdx >= 0 ? "تعديل اختصار" : "إضافة اختصار"));
        Card c = card();
        c.addView(tv("الاختصار (حرف أو حروف مركبة)", 13, 0xFFD7D7D7), lp(-1, -2, 18, 14, 18, 4));
        final EditText et = edit("مثلا غس", editT, false);
        et.setFilters(new InputFilter[]{new InputFilter() {
            public CharSequence filter(CharSequence s, int a, int b, Spanned d0, int e, int f) {
                for (int i = a; i < b; i++) if (Character.isWhitespace(s.charAt(i))) return "";
                return null;
            }
        }});
        c.addView(et, lp(-1, -2, 16, 0, 16, 0));
        c.addView(tv("النص اللي هيطلع", 13, 0xFFD7D7D7), lp(-1, -2, 18, 12, 18, 4));
        final EditText ex = edit("النص", editX, true);
        c.addView(ex, lp(-1, -2, 16, 0, 16, 14));
        content.addView(c);
        Card c2 = card();
        final Switch s1 = sw(editC), s2 = sw(editS);
        c2.addView(switchRow("يقبل حروف مركبة", "مثل صخ، غس، طش، نؤ، سسس", s1));
        c2.addView(sep());
        c2.addView(switchRow("يطلع بعد المسطرة", "اكتب الاختصار ثم اضغط مسطرة", s2));
        content.addView(c2);
        content.addView(section("معاينة"));
        Card c3 = card();
        final TextView pv1 = tv("", 14, 0xFFD7D7D7), pv2 = tv("", 17, Color.WHITE);
        c3.addView(pv1, lp(-1, -2, 18, 12, 18, 8));
        pv2.setPadding(d(14), d(10), d(14), d(10));
        pv2.setBackground(box(Color.argb(40, 0, 0, 0), Color.argb(170, 235, 235, 235), 14, 1));
        c3.addView(pv2, lp(-1, -2, 16, 0, 16, 14));
        content.addView(c3);
        final Runnable upd = new Runnable() { public void run() {
            pv1.setText("اكتب:  " + (et.getText().length() == 0 ? "..." : et.getText()) + (s2.isChecked() ? "  ثم مسطرة" : ""));
            pv2.setText(ex.getText().length() == 0 ? "..." : ex.getText());
        } };
        TextWatcher tw = new TextWatcher() {
            public void beforeTextChanged(CharSequence a, int b, int c, int d) {}
            public void onTextChanged(CharSequence a, int b, int c, int d) {}
            public void afterTextChanged(Editable e) { upd.run(); }
        };
        et.addTextChangedListener(tw); ex.addTextChangedListener(tw);
        s2.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { public void onCheckedChanged(CompoundButton b, boolean v) { upd.run(); } });
        upd.run();
        LinearLayout r = new LinearLayout(this);
        TextView cancel = btn("إلغاء", false, new Runnable() { public void run() { show(S_LIST); } });
        TextView save = btn("حفظ", true, new Runnable() { public void run() {
            String t = et.getText().toString().trim(), x = ex.getText().toString();
            if (t.length() == 0 || x.length() == 0) { toast("لازم تكتب الاختصار والنص"); return; }
            if (!s1.isChecked() && t.codePointCount(0, t.length()) > 1) { toast("الاختصار المركب محتاج تفعّل \"يقبل حروف مركبة\""); return; }
            Store.Sc n = new Store.Sc(); n.t = t; n.x = x; n.c = s1.isChecked(); n.s = s2.isChecked();
            int dup = -1;
            for (int i = 0; i < list.size(); i++) if (list.get(i).t.equals(t) && i != editIdx) dup = i;
            if (dup >= 0) { askReplace(n, dup); return; }
            if (editIdx >= 0) list.set(editIdx, n); else list.add(n);
            Store.save(MainActivity.this, list); show(S_LIST);
        } });
        r.addView(cancel, lp(0, -2, 0, 0, 6, 0)); r.addView(save, lp(0, -2, 6, 0, 0, 0));
        ((LinearLayout.LayoutParams) cancel.getLayoutParams()).weight = 1; ((LinearLayout.LayoutParams) save.getLayoutParams()).weight = 1;
        content.addView(r, lp(-1, -2, 16, 14, 16, 0));
    }

    void askReplace(final Store.Sc n, final int dup) {
        new AlertDialog.Builder(this).setMessage("الاختصار \"" + n.t + "\" موجود. تستبدله؟")
            .setPositiveButton("استبدال", new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int w) {
                list.set(dup, n);
                if (editIdx >= 0 && editIdx != dup) list.remove(editIdx > dup ? editIdx : editIdx);
                Store.save(MainActivity.this, list); show(S_LIST);
            } })
            .setNegativeButton("إلغاء", null).show();
    }

    // ---------- export / import ----------
    void buildIo() {
        content.addView(section("تصدير واستيراد"));
        Card c = card();
        c.addView(tv("تصدير الاختصارات", 19, Color.WHITE), lp(-1, -2, 18, 14, 18, 0));
        c.addView(tv(list.size() + " اختصارات  ·  ملف صغير تبعته لصاحبك", 12, 0xFFBEBEBE), lp(-1, -2, 18, 0, 18, 8));
        c.addView(btn("مشاركة الملف", true, new Runnable() { public void run() { shareFile(); } }), lp(-1, -2, 16, 0, 16, 8));
        c.addView(btn("نسخ كنص", false, new Runnable() { public void run() {
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("gang", Store.toJson(list)));
            toast("اتنسخ");
        } }), lp(-1, -2, 16, 0, 16, 8));
        c.addView(btn("حفظ كملف", false, new Runnable() { public void run() {
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/octet-stream").putExtra(Intent.EXTRA_TITLE, "shortcuts.gang");
            startActivityForResult(i, 1);
        } }), lp(-1, -2, 16, 0, 16, 14));
        content.addView(c);
        Card c2 = card();
        c2.addView(tv("استيراد الاختصارات", 19, Color.WHITE), lp(-1, -2, 18, 14, 18, 0));
        c2.addView(tv("من ملف وصلك أو من نص منسوخ", 12, 0xFFBEBEBE), lp(-1, -2, 18, 0, 18, 8));
        c2.addView(btn("اختيار ملف", true, new Runnable() { public void run() {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
            startActivityForResult(i, 2);
        } }), lp(-1, -2, 16, 0, 16, 8));
        c2.addView(btn("لصق من النسخ", false, new Runnable() { public void run() {
            try {
                ClipData cd = ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).getPrimaryClip();
                String t = cd.getItemAt(0).coerceToText(MainActivity.this).toString();
                gotImport(t);
            } catch (Throwable e) { toast("مفيش نص منسوخ"); }
        } }), lp(-1, -2, 16, 0, 16, 8));
        c2.addView(sep());
        final Switch ms = sw(merge);
        ms.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { public void onCheckedChanged(CompoundButton b, boolean v) { merge = v; if (pending != null) show(S_IO); } });
        c2.addView(switchRow("دمج مع اختصاراتي", "لو مقفول: يستبدلهم كلهم", ms));
        content.addView(c2);
        if (pending != null) {
            content.addView(section("تأكيد قبل الاستيراد"));
            Card c3 = card();
            int dups = 0;
            for (Store.Sc p : pending) for (Store.Sc o : list) if (o.t.equals(p.t)) { dups++; break; }
            c3.addView(tv("الملف فيه " + pending.size() + " اختصارات", 17, Color.WHITE), lp(-1, -2, 18, 12, 18, 0));
            String sub = !merge ? "هيستبدل كل اختصاراتك الحالية (" + list.size() + ")" : dups > 0 ? dups + " مكررين ← تخطي أو استبدال" : "مفيش مكرر";
            c3.addView(tv(sub, 12, 0xFFBEBEBE), lp(-1, -2, 18, 0, 18, 8));
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.VERTICAL);
            if (merge && dups > 0) {
                r.addView(btn("استيراد وتخطي المكرر", true, new Runnable() { public void run() { doImport(false); } }), lp(-1, -2, 0, 0, 0, 6));
                r.addView(btn("استيراد واستبدال المكرر", true, new Runnable() { public void run() { doImport(true); } }), lp(-1, -2, 0, 0, 0, 6));
            } else r.addView(btn("استيراد", true, new Runnable() { public void run() { doImport(true); } }), lp(-1, -2, 0, 0, 0, 6));
            r.addView(btn("إلغاء", false, new Runnable() { public void run() { pending = null; show(S_IO); } }), lp(-1, -2, 0, 0, 0, 0));
            c3.addView(r, lp(-1, -2, 16, 0, 16, 14));
            content.addView(c3);
        }
    }

    void gotImport(String text) {
        ArrayList<Store.Sc> p = Store.parse(text);
        if (p == null || p.isEmpty()) { toast("الملف مش مفهوم أو فاضي"); return; }
        pending = p;
        show(S_IO);
    }

    void doImport(boolean replaceDup) {
        if (pending == null) return;
        ArrayList<Store.Sc> out;
        if (!merge) out = new ArrayList<Store.Sc>(pending);
        else {
            out = new ArrayList<Store.Sc>(list);
            for (Store.Sc p : pending) {
                int at = -1;
                for (int i = 0; i < out.size(); i++) if (out.get(i).t.equals(p.t)) at = i;
                if (at < 0) out.add(p); else if (replaceDup) out.set(at, p);
            }
        }
        Store.save(this, out);
        int n = pending.size();
        pending = null;
        toast("اتستورد " + n);
        show(S_LIST);
    }

    void shareFile() {
        try {
            File f = new File(getCacheDir(), "shortcuts.gang");
            FileOutputStream o = new FileOutputStream(f);
            o.write(Store.toJson(list).getBytes("UTF-8")); o.close();
            Intent i = new Intent(Intent.ACTION_SEND).setType("application/octet-stream")
                .putExtra(Intent.EXTRA_STREAM, Uri.parse("content://com.gang.police.share/shortcuts.gang"))
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, "مشاركة الاختصارات"));
        } catch (Throwable e) { toast("فشل التصدير"); }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        try {
            if (req == 1) {
                OutputStream o = getContentResolver().openOutputStream(data.getData());
                o.write(Store.toJson(list).getBytes("UTF-8")); o.close();
                toast("اتحفظ");
            } else if (req == 2) {
                InputStream in = getContentResolver().openInputStream(data.getData());
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                byte[] b = new byte[4096]; int n;
                while ((n = in.read(b)) > 0 && bo.size() < 2000000) bo.write(b, 0, n);
                in.close();
                gotImport(bo.toString("UTF-8"));
            }
        } catch (Throwable e) { toast("حصل خطأ في الملف"); }
    }

    // ---------- keyboard settings ----------
    void slider(Card c, String title, final String unit, int mn, int mx, final String key, int def, final boolean tenth) {
        int v = Store.geti(this, key, def);
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.addView(tv(title, 18, Color.WHITE), new LinearLayout.LayoutParams(0, -2, 1));
        final TextView val = tv("", 15, Store.TEAL);
        r.addView(val);
        c.addView(r, lp(-1, -2, 18, 12, 18, 0));
        final Slider s = new Slider(this, mn, mx, v);
        final Runnable fmt = new Runnable() { public void run() { val.setText("\u200E" + (tenth ? (s.val / 10) + "." + (s.val % 10) + unit : s.val + unit)); } };
        fmt.run();
        s.on = new Runnable() { public void run() { Store.puti(MainActivity.this, key, s.val); fmt.run(); applyPrev(); } };
        c.addView(s, lp(-1, 48, 12, 0, 12, 8));
    }

    KbView prevKb;
    void applyPrev() {
        if (prevKb == null) return;
        prevKb.apply(Store.geti(this, "lay", 0), Store.geti(this, "fs", 22), Store.geti(this, "ks", 10));
    }

    void buildSet() {
        content.addView(section("إعدادات الكيبورد"));
        Card c1 = card(); slider(c1, "ارتفاع الكيبورد", " dp", 180, 380, "h", 260, false); content.addView(c1);
        Card c2 = card(); slider(c2, "عرض الكيبورد", " %", 50, 100, "w", 100, false); content.addView(c2);
        Card c3 = card(); slider(c3, "حجم المفاتيح", "x", 5, 15, "ks", 10, true); content.addView(c3);
        Card c4 = card(); slider(c4, "حجم الخط", " sp", 14, 34, "fs", 22, false); content.addView(c4);
        content.addView(section("معاينة مباشرة"));
        Card c = card();
        prevKb = new KbView(this);
        prevKb.preview = true;
        c.addView(prevKb, lp(-1, 190, 8, 8, 8, 8));
        applyPrev();
        content.addView(c);
        content.addView(btn("استعادة الافتراضي", false, new Runnable() { public void run() {
            SharedPreferences.Editor e = Store.sp(MainActivity.this).edit();
            e.remove("h").remove("w").remove("ks").remove("fs").apply();
            show(S_SET);
        } }), lp(-1, -2, 16, 10, 16, 0));
    }

    // ---------- layout picker ----------
    void buildLay() {
        content.addView(section("شكل الكيبورد"));
        int cur = Store.geti(this, "lay", 0);
        String[] names = {"ترتيب السراب", "ترتيب كيبورد الفون"};
        String[] subs = {"الحالي (10 حروف في الصف)", "11 حرف، أرقام وحروف مساعدة فوق المفاتيح"};
        for (int i = 0; i < 2; i++) {
            final int li = i;
            Card c = card();
            c.sel = cur == i;
            LinearLayout h = new LinearLayout(this);
            h.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.addView(tv(names[i], 20, Color.WHITE));
            col.addView(tv(subs[i], 12, 0xFFBEBEBE));
            h.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
            final boolean on = cur == i;
            View chk = new View(this) {
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                @Override protected void onDraw(Canvas cv) {
                    float cx = getWidth() / 2f, cy = getHeight() / 2f, r = 16 * dp;
                    if (on) {
                        p.setStyle(Paint.Style.FILL); p.setColor(Store.TEAL); cv.drawCircle(cx, cy, r, p);
                        p.setStyle(Paint.Style.STROKE); p.setColor(Color.WHITE); p.setStrokeWidth(3 * dp); p.setStrokeCap(Paint.Cap.ROUND);
                        cv.drawLine(cx - 7 * dp, cy, cx - 2 * dp, cy + 6 * dp, p); cv.drawLine(cx - 2 * dp, cy + 6 * dp, cx + 8 * dp, cy - 6 * dp, p);
                    } else {
                        p.setStyle(Paint.Style.STROKE); p.setColor(0xFFDCDCDC); p.setStrokeWidth(2.5f * dp); cv.drawCircle(cx, cy, r, p);
                    }
                }
            };
            h.addView(chk, new LinearLayout.LayoutParams(d(40), d(40)));
            c.addView(h, lp(-1, -2, 16, 12, 16, 6));
            KbView k = new KbView(this);
            k.preview = true;
            k.apply(i, 18, 10);
            c.addView(k, lp(-1, 170, 10, 0, 10, 12));
            c.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Store.puti(MainActivity.this, "lay", li); show(S_LAY); } });
            content.addView(c);
        }
    }
}
