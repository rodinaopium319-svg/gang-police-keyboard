package com.gang.police;

import android.content.Context;
import android.graphics.*;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;

final class KbView extends View {
    interface Host {
        void commit(String s);
        void space();
        void del();
        void enter();
        void paste();
        int cc();
    }

    static final int CHAR = 0, SPACE = 1, BKSP = 2, ENTER = 3, PASTE = 4, LAUGH = 5, SHIFT = 6, PAGE = 7, SPACER = 8;

    static final class Key {
        String lab, out, hint;
        String[] alts;
        int type, target;
        float w;
        RectF cell = new RectF(), cap = new RectF();
        Key(String l, String o, int t, float w) { lab = l; out = o; type = t; this.w = w; }
    }

    static final String[] ALEF = {"ا", "آ", "أ", "إ", "ء", "ٱ"};

    Host host;
    boolean preview = false;
    final float dp;
    int page = 0, layout = 0, fs = 22, ksz = 10;
    boolean shift = false, caps = false;
    long lastShift = 0;
    ArrayList<ArrayList<Key>> rows = new ArrayList<ArrayList<Key>>();
    Bitmap cache, photo;
    final Paint pPopBg = new Paint(Paint.ANTI_ALIAS_FLAG), pPopLn = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint pShape = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint pCap = new Paint(Paint.ANTI_ALIAS_FLAG), pLine = new Paint(Paint.ANTI_ALIAS_FLAG), pTxt = new Paint(Paint.ANTI_ALIAS_FLAG), pHint = new Paint(Paint.ANTI_ALIAS_FLAG), pHi = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Key[] down = new Key[24];
    final int[] ccDown = new int[24];
    final boolean[] deleted = new boolean[24];
    Key popKey; int popPtr = -1, popSel = 0; String[] popAlts; RectF popRect = new RectF();
    final Handler hd;

    KbView(Context c) {
        super(c);
        dp = c.getResources().getDisplayMetrics().density;
        photo = Store.bmp(c, "k.webp");
        Typeface tf = Store.font(c);
        pTxt.setTypeface(tf); pTxt.setColor(Color.WHITE); pTxt.setShadowLayer(3 * dp, 0, dp, Color.argb(200, 0, 0, 0)); pTxt.setTextAlign(Paint.Align.CENTER);
        pHint.setTypeface(tf); pHint.setColor(Store.TEAL); pHint.setTextAlign(Paint.Align.CENTER);
        pPopBg.setColor(Color.argb(240, 20, 20, 20)); pPopLn.setStyle(Paint.Style.STROKE); pPopLn.setColor(Color.WHITE); pPopLn.setStrokeWidth(1.5f * dp);
        pCap.setColor(Color.argb(80, 0, 0, 0)); pCap.setStyle(Paint.Style.FILL);
        pLine.setColor(Color.argb(200, 240, 240, 240)); pLine.setStyle(Paint.Style.STROKE); pLine.setStrokeWidth(dp);
        pHi.setColor(Color.argb(190, 26, 196, 154)); pHi.setStyle(Paint.Style.FILL);
        hd = new Handler(Looper.getMainLooper()) {
            public void handleMessage(Message m) {
                if (m.what < 100) longPress(m.what); else repeatDel(m.what - 100);
            }
        };
        setLayerType(LAYER_TYPE_HARDWARE, null);
        build();
    }

    void apply(int layout, int fs, int ksz) {
        this.layout = layout; this.fs = fs; this.ksz = ksz;
        page = 0; shift = false; caps = false;
        for (int i = 0; i < 5; i++) rowSets[i] = null;
        build(); layoutKeys(); invalidate();
    }

    // ---- layouts ----
    private ArrayList<Key> row(Object... spec) {
        ArrayList<Key> r = new ArrayList<Key>();
        for (Object o : spec) {
            if (o instanceof Key) r.add((Key) o);
        }
        return r;
    }

    private Key ch(String c) {
        Key k = new Key(c, c, CHAR, 1);
        if (c.equals("ا")) k.alts = ALEF;
        return k;
    }

    private ArrayList<Key> chars(String s) {
        ArrayList<Key> r = new ArrayList<Key>();
        for (int i = 0; i < s.length(); i++) r.add(ch(s.substring(i, i + 1)));
        return r;
    }

    private Key sp(String lab, int type, float w) { return new Key(lab, lab, type, w); }
    private Key pg(String lab, int target, float w) { Key k = new Key(lab, lab, PAGE, w); k.target = target; return k; }
    private Key gap(float w) { return new Key("", "", SPACER, w); }

    private void hint(ArrayList<Key> r, String c, String h) {
        for (Key k : r) if (k.out.equals(c)) {
            k.hint = h;
            if (!c.equals("ا")) k.alts = new String[]{c, h};
        }
    }

    void build() {
        rows = new ArrayList<ArrayList<Key>>();
        ArrayList<Key> r;
        if (page == 0) {
            ArrayList<Key> a, b, c;
            if (layout == 0) {
                a = chars("جحخهعغفقصض");
                b = chars("كمنتالبيسش");
                c = chars("ثةورزدذطظ"); c.add(0, sp("⌫", BKSP, 1));
            } else {
                a = chars("جحخهعغفقثصض");
                String hs = "@0987654321";
                for (int i = 0; i < a.size(); i++) hint(a, a.get(i).out, hs.substring(i, i + 1));
                b = chars("طكمنتالبيسش");
                hint(b, "ك", "گ"); hint(b, "ل", "لا"); hint(b, "ا", "أ");
                c = chars("دظزوةىرؤءذ"); c.add(0, sp("⌫", BKSP, 1));
                hint(c, "ى", "ئ");
            }
            ArrayList<Key> d = row(sp("إدخال", ENTER, 1.6f), sp("ضحكة", LAUGH, 1.3f), sp("GaNg PoLiCe", SPACE, 4.2f), sp("لصق", PASTE, 1.3f), pg("EN", 1, 1.1f), pg("123", 2, 1.1f));
            rtl(a); rtl(b); rtl(c); rtl(d);
            rows.add(a); rows.add(b); rows.add(c); rows.add(d);
        } else if (page == 1) {
            String q = "qwertyuiop", w = "asdfghjkl", z = "zxcvbnm";
            if (shift || caps) { q = q.toUpperCase(); w = w.toUpperCase(); z = z.toUpperCase(); }
            ArrayList<Key> a = chars(q), b = chars(w), c = chars(z);
            b.add(0, gap(0.5f)); b.add(gap(0.5f));
            Key sh = sp("⇧", SHIFT, 1.5f); c.add(0, sh); c.add(sp("⌫", BKSP, 1.5f));
            ArrayList<Key> d = row(pg("123", 2, 1.4f), pg("ARB", 0, 1.4f), ch(","), sp("GaNg PoLiCe", SPACE, 4f), ch("."), sp("Enter", ENTER, 1.7f));
            rows.add(a); rows.add(b); rows.add(c); rows.add(d);
        } else {
            ArrayList<Key> a = chars("1234567890"), b = chars("-/:;()$&@\""), c = chars(".,?!'*+");
            c.add(0, ch("%")); c.add(sp("⌫", BKSP, 1.5f));
            ArrayList<Key> d = row(pg("أبج", 0, 1.4f), pg("EN", 1, 1.4f), ch("،"), sp("GaNg PoLiCe", SPACE, 4f), ch("؟"), sp("Enter", ENTER, 1.7f));
            rows.add(a); rows.add(b); rows.add(c); rows.add(d);
        }
    }

    private void rtl(ArrayList<Key> r) { java.util.Collections.reverse(r); }

    final Bitmap[] caches = new Bitmap[5];
    final Object[] rowSets = new Object[5];

    int st() { return page == 0 ? 0 : page == 1 ? (caps ? 3 : shift ? 2 : 1) : 4; }

    @SuppressWarnings("unchecked")
    void select() {
        int s = st();
        if (rowSets[s] == null) renderState(s);
        if (rowSets[s] == null) return;
        rows = (ArrayList<ArrayList<Key>>) rowSets[s];
        cache = caches[s];
    }

    void setPage(int p) { page = p; shift = false; caps = false; select(); invalidate(); }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) { layoutKeys(); }

    float lsz;
    void rects(int W, int H) {
        float rh = H / (float) rows.size();
        float gap = dp * (5f - (ksz - 5) * 0.4f);
        if (gap < dp) gap = dp;
        for (int i = 0; i < rows.size(); i++) {
            ArrayList<Key> r = rows.get(i);
            float tot = 0; for (Key k : r) tot += k.w;
            float x = 0;
            for (Key k : r) {
                float wp = W * k.w / tot;
                k.cell.set(x, i * rh, x + wp, (i + 1) * rh);
                k.cap.set(k.cell.left + gap / 2, k.cell.top + gap, k.cell.right - gap / 2, k.cell.bottom - gap);
                x += wp;
            }
        }
        float mw = Float.MAX_VALUE, mh = Float.MAX_VALUE;
        for (ArrayList<Key> r : rows) for (Key k : r)
            if (k.type == CHAR && k.lab.length() == 1) { mw = Math.min(mw, k.cap.width()); mh = Math.min(mh, k.cap.height()); }
        if (mw == Float.MAX_VALUE) { mw = W / 10f; mh = H / 4f; }
        lsz = Math.min(fs * dp, Math.min(mh * 0.5f, mw * 0.8f));
    }

    void renderState(int s) {
        int W = getWidth(), H = getHeight();
        if (W <= 0 || H <= 0) return;
        int sp = page; boolean ss = shift, sc = caps;
        page = s == 0 ? 0 : s == 4 ? 2 : 1; shift = s == 2; caps = s == 3;
        build();
        rects(W, H);
        if (caches[s] != null) caches[s].recycle();
        Bitmap bm = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bm);
        if (preview) { } else if (photo != null) {
            float sc2 = Math.max(W / (float) photo.getWidth(), H / (float) photo.getHeight());
            Matrix m = new Matrix(); m.postScale(sc2, sc2);
            c.drawBitmap(photo, m, new Paint(Paint.FILTER_BITMAP_FLAG));
        } else c.drawColor(0xFF202020);
        for (ArrayList<Key> r : rows) for (Key k : r) drawKey(c, k, false);
        caches[s] = bm; rowSets[s] = rows;
        page = sp; shift = ss; caps = sc;
    }

    int gen = 0;

    void layoutKeys() {
        if (getWidth() <= 0 || getHeight() <= 0) return;
        gen++;
        for (int i = 0; i < 5; i++) rowSets[i] = null;
        renderState(st());
        select();
        if (!preview) {
            final int g = gen;
            for (int i = 0; i < 5; i++) {
                final int s = i;
                hd.postDelayed(new Runnable() { public void run() { if (g == gen && rowSets[s] == null) { renderState(s); select(); } } }, 500 + i * 200);
            }
        }
    }

    private void drawKey(Canvas c, Key k, boolean pressed) {
        if (k.type == SPACER) return;
        RectF r = k.cap;
        float rad = 7 * dp + 3 * dp;
        boolean round = false;
        if (round) {
            float d = Math.min(r.width(), r.height()), cx = r.centerX(), cy = r.centerY();
            RectF rr = new RectF(cx - d / 2, cy - d / 2, cx + d / 2, cy + d / 2);
            c.drawOval(rr, pressed ? pHi : pCap); c.drawOval(rr, pLine);
        } else {
            c.drawRoundRect(r, rad, rad, pressed ? pHi : pCap);
            c.drawRoundRect(r, rad, rad, pLine);
        }
        float cx = r.centerX(), cy = r.centerY();
        if (k.type == BKSP) { drawBack(c, cx, cy, Math.min(r.height(), r.width()) * 0.3f); return; }
        if (k.type == SHIFT) { drawShift(c, cx, cy, r.height() * 0.28f); return; }
        boolean multi = k.lab.length() > 1;
        boolean single = k.type == CHAR && !multi;
        float size = single ? lsz : Math.min(fs * dp, k.cap.height() * 0.5f);
        if (k.type == SPACE) size *= 0.7f; else if (multi) size *= 0.78f;
        pTxt.setTextSize(size);
        if (!single) {
            float tw = pTxt.measureText(k.lab), mw = r.width() - 10 * dp;
            if (tw > mw && tw > 0) pTxt.setTextSize(size * mw / tw);
        }
        if (k.type == SPACE) pTxt.setColor(0xEBEBEBFF | 0xFF000000); else pTxt.setColor(Color.WHITE);
        Paint.FontMetrics fm = pTxt.getFontMetrics();
        c.drawText(k.lab, cx, cy - (fm.ascent + fm.descent) / 2, pTxt);
        if (k.hint != null) {
            pHint.setTextSize(lsz * 0.45f);
            c.drawText(k.hint, r.right - 9 * dp, r.top + 6 * dp + fs * dp * 0.38f, pHint);
        }
    }

    private void drawBack(Canvas c, float cx, float cy, float s) {
        Paint p = pShape;
        p.setColor(Color.WHITE); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f * dp); p.setStrokeJoin(Paint.Join.ROUND);
        Path pa = new Path();
        pa.moveTo(cx - s * 1.5f, cy); pa.lineTo(cx - s * 0.5f, cy - s); pa.lineTo(cx + s * 1.5f, cy - s); pa.lineTo(cx + s * 1.5f, cy + s); pa.lineTo(cx - s * 0.5f, cy + s); pa.close();
        c.drawPath(pa, p);
        c.drawLine(cx - s * 0.1f, cy - s * 0.45f, cx + s * 0.9f, cy + s * 0.45f, p);
        c.drawLine(cx - s * 0.1f, cy + s * 0.45f, cx + s * 0.9f, cy - s * 0.45f, p);
    }

    private void drawShift(Canvas c, float cx, float cy, float s) {
        Paint p = pShape;
        p.setColor(caps ? Store.TEAL : Color.WHITE); p.setStyle(shift || caps ? Paint.Style.FILL_AND_STROKE : Paint.Style.STROKE); p.setStrokeWidth(2.2f * dp); p.setStrokeJoin(Paint.Join.ROUND);
        Path pa = new Path();
        pa.moveTo(cx, cy - s); pa.lineTo(cx + s, cy); pa.lineTo(cx + s * 0.45f, cy); pa.lineTo(cx + s * 0.45f, cy + s); pa.lineTo(cx - s * 0.45f, cy + s); pa.lineTo(cx - s * 0.45f, cy); pa.lineTo(cx - s, cy); pa.close();
        c.drawPath(pa, p);
    }

    @Override protected void onDraw(Canvas c) {
        if (cache != null) c.drawBitmap(cache, 0, 0, null);
        for (Key k : down) if (k != null) drawKey(c, k, true);
        if (popAlts != null) {
            Paint bg = pPopBg;
            c.drawRoundRect(popRect, 12 * dp, 12 * dp, bg);
            Paint ln = pPopLn;
            c.drawRoundRect(popRect, 12 * dp, 12 * dp, ln);
            float cw = popRect.width() / popAlts.length;
            pTxt.setTextSize(fs * dp * 1.1f); pTxt.setColor(Color.WHITE);
            Paint.FontMetrics fm = pTxt.getFontMetrics();
            for (int i = 0; i < popAlts.length; i++) {
                if (i == popSel) {
                    RectF s = new RectF(popRect.left + i * cw + 3 * dp, popRect.top + 3 * dp, popRect.left + (i + 1) * cw - 3 * dp, popRect.bottom - 3 * dp);
                    c.drawRoundRect(s, 9 * dp, 9 * dp, pHi);
                }
                c.drawText(popAlts[i], popRect.left + (i + 0.5f) * cw, popRect.centerY() - (fm.ascent + fm.descent) / 2, pTxt);
            }
        }
    }

    // ---- touch ----
    private Key hit(float x, float y) {
        for (ArrayList<Key> r : rows) for (Key k : r) if (k.cell.contains(x, y)) return k.type == SPACER ? null : k;
        return null;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (preview) return false;
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
            if (a == MotionEvent.ACTION_DOWN && android.os.Build.VERSION.SDK_INT >= 21) requestUnbufferedDispatch(e);
            int i = e.getActionIndex();
            press(e.getPointerId(i), e.getX(i), e.getY(i));
        } else if (a == MotionEvent.ACTION_MOVE) {
            if (popPtr >= 0) {
                int i = e.findPointerIndex(popPtr);
                if (i >= 0) {
                    int s = (int) ((e.getX(i) - popRect.left) / (popRect.width() / popAlts.length));
                    s = Math.max(0, Math.min(popAlts.length - 1, s));
                    if (s != popSel) { popSel = s; invalidate(); }
                }
            }
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_POINTER_UP) {
            release(e.getPointerId(e.getActionIndex()));
        } else if (a == MotionEvent.ACTION_CANCEL) {
            for (int i = 0; i < down.length; i++) release(i);
        }
        return true;
    }

    private void press(int id, float x, float y) {
        if (id >= down.length || host == null) return;
        Key k = hit(x, y);
        if (k == null) return;
        down[id] = k; ccDown[id] = host.cc(); deleted[id] = false;
        invalidate((int) k.cell.left, (int) k.cell.top, (int) k.cell.right, (int) k.cell.bottom);
        switch (k.type) {
            case CHAR: {
                String o = k.out;
                if (page == 1 && (shift || caps) == false) o = o; // letters already upper-cased in build()
                host.commit(o);
                if (page == 1 && shift && !caps) { shift = false; select(); }
                if (k.alts != null) hd.sendEmptyMessageDelayed(id, 330);
                break;
            }
            case SPACE: host.space(); break;
            case BKSP: host.del(); hd.sendEmptyMessageDelayed(100 + id, 260); break;
            case ENTER: host.enter(); break;
            case PASTE: host.paste(); break;
            case LAUGH: host.commit("هههههههه بي دي هههههههههههههههههههههههههههههههههههههههههههههههههه"); break;
            case SHIFT: {
                long now = System.currentTimeMillis();
                if (caps) { caps = false; shift = false; }
                else if (shift && now - lastShift < 400) { caps = true; }
                else shift = !shift;
                lastShift = now;
                select(); down[id] = null; invalidate();
                break;
            }
            case PAGE: down[id] = null; setPage(k.target); break;
        }
    }

    private void longPress(int id) {
        Key k = down[id];
        if (k == null || k.alts == null) return;
        if (host.cc() == ccDown[id] + 1) { host.del(); deleted[id] = true; }
        popKey = k; popPtr = id; popSel = 0; popAlts = k.alts;
        float cw = Math.max(k.cell.width(), 44 * dp), w = cw * popAlts.length;
        float l = Math.max(4 * dp, Math.min(getWidth() - 4 * dp - w, k.cell.centerX() - w / 2));
        float h = 52 * dp, t = Math.max(0, k.cell.top - h - 4 * dp);
        popRect.set(l, t, l + w, t + h);
        invalidate();
    }

    private void repeatDel(int id) {
        Key k = down[id];
        if (k == null || k.type != BKSP) return;
        host.del();
        hd.sendEmptyMessageDelayed(100 + id, 30);
    }

    private void release(int id) {
        if (id >= down.length) return;
        hd.removeMessages(id); hd.removeMessages(100 + id);
        Key k = down[id];
        down[id] = null;
        if (k == null) return;
        if (popPtr == id && popAlts != null) {
            String s = popAlts[popSel];
            if (deleted[id] || popSel != 0) host.commit(s);
            popAlts = null; popPtr = -1; popKey = null;
        }
        invalidate();
    }
}
