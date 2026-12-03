package com.gang.police;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.inputmethodservice.InputMethodService;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.FrameLayout;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;

public class GangIme extends InputMethodService implements KbView.Host {
    FrameLayout root;
    KbView kv;
    final StringBuilder tok = new StringBuilder();
    int cc = 0;
    EditorInfo ei;
    String scRaw = "\u0000";
    final HashMap<String, Store.Sc> map = new HashMap<String, Store.Sc>();
    final HashSet<String> pref = new HashSet<String>();
    boolean anyImmediate = false;
    boolean hasSel = false;

    @Override public View onCreateInputView() {
        root = new FrameLayout(this);
        kv = new KbView(this);
        kv.host = this;
        root.addView(kv, new FrameLayout.LayoutParams(-1, -1));
        applySettings();
        return root;
    }

    String lastCfg = "";

    void applySettings() {
        if (kv == null) return;
        String cfg = Store.geti(this, "h", 260) + "|" + Store.geti(this, "w", 100) + "|" + Store.geti(this, "ks", 10) + "|" + Store.geti(this, "fs", 22) + "|" + Store.geti(this, "lay", 0);
        if (cfg.equals(lastCfg)) return;
        lastCfg = cfg;
        float d = getResources().getDisplayMetrics().density;
        int sw = getResources().getDisplayMetrics().widthPixels;
        int h = Store.geti(this, "h", 260), w = Store.geti(this, "w", 100);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Math.max(sw / 2, sw * w / 100), (int) (h * d));
        lp.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        kv.setLayoutParams(lp);
        kv.apply(Store.geti(this, "lay", 0), Store.geti(this, "fs", 22), Store.geti(this, "ks", 10));
    }

    void loadSc() {
        String raw = Store.sp(this).getString("sc", "");
        if (raw.equals(scRaw)) return;
        scRaw = raw;
        map.clear(); pref.clear(); anyImmediate = false;
        ArrayList<Store.Sc> l = Store.parse(raw.length() == 0 ? null : raw);
        if (l == null) return;
        for (Store.Sc s : l) {
            map.put(s.t, s);
            if (!s.s) anyImmediate = true;
        }
        for (String t : map.keySet()) for (int i = 1; i < t.length(); i++) pref.add(t.substring(0, i));
    }

    @Override public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        ei = info;
        tok.setLength(0);
        applySettings();
        loadSc();
    }

    @Override public void onUpdateSelection(int os, int oe, int ns, int ne, int cs, int ce) {
        super.onUpdateSelection(os, oe, ns, ne, cs, ce);
        hasSel = ns != ne;
    }

    @Override public boolean onEvaluateFullscreenMode() { return false; }

    // ---- Host ----
    public int cc() { return cc; }

    public void commit(String s) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        cc++;
        ic.commitText(s, 1);
        if (s.length() == 1 && Character.isLetterOrDigit(s.charAt(0))) {
            tok.append(s);
            if (anyImmediate && tok.length() <= 24) {
                Store.Sc sc = map.get(tok.toString());
                if (sc != null && !sc.s && !pref.contains(tok.toString())) expand(ic, sc, false);
            }
        } else tok.setLength(0);
    }

    private void expand(InputConnection ic, Store.Sc sc, boolean addSpace) {
        int n = tok.length();
        CharSequence b = ic.getTextBeforeCursor(n + 1, 0);
        if (b == null) return;
        String bs = b.toString();
        String t = tok.toString();
        if (!bs.endsWith(t) || (bs.length() > n && !Character.isWhitespace(bs.charAt(bs.length() - n - 1)))) {
            tok.setLength(0);
            if (addSpace) ic.commitText(" ", 1);
            return;
        }
        ic.beginBatchEdit();
        ic.deleteSurroundingText(n, 0);
        ic.commitText(addSpace ? sc.x + " " : sc.x, 1);
        ic.endBatchEdit();
        cc++;
        tok.setLength(0);
    }

    public void space() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        cc++;
        if (tok.length() > 0) {
            Store.Sc sc = map.get(tok.toString());
            if (sc != null && sc.s) { expand(ic, sc, true); return; }
            tok.setLength(0);
        }
        ic.commitText(" ", 1);
    }

    public void del() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        cc++;
        int n = tok.length();
        if (n > 0) tok.setLength(n - 1);
        if (!hasSel) {
            if (android.os.Build.VERSION.SDK_INT >= 24) ic.deleteSurroundingTextInCodePoints(1, 0); else ic.deleteSurroundingText(1, 0);
        } else {
            ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL));
            ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL));
        }
    }

    public void enter() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        cc++;
        tok.setLength(0);
        int act = ei == null ? 0 : (ei.imeOptions & EditorInfo.IME_MASK_ACTION);
        boolean noAct = ei == null || (ei.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
                || act == EditorInfo.IME_ACTION_NONE || act == EditorInfo.IME_ACTION_UNSPECIFIED;
        if (noAct) {
            ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER));
            ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER));
        } else ic.performEditorAction(act);
    }

    public void paste() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        tok.setLength(0);
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData cd = cm.getPrimaryClip();
            if (cd != null && cd.getItemCount() > 0) {
                CharSequence t = cd.getItemAt(0).coerceToText(this);
                if (t != null && t.length() > 0) { cc++; ic.commitText(t, 1); }
            }
        } catch (Throwable e) { ic.performContextMenuAction(android.R.id.paste); }
    }
}
