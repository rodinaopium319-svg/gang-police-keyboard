package com.gang.police;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.InputStream;
import java.util.ArrayList;

final class Store {
    static final class Sc {
        String t, x;
        boolean c = true, s = true;
    }

    static final int TEAL = 0xFF1AC49A;
    private static Typeface tf;

    static SharedPreferences sp(Context c) { return c.getSharedPreferences("g", 0); }

    static Typeface font(Context c) {
        if (tf == null) {
            try { tf = Typeface.createFromAsset(c.getAssets(), "f.ttf"); } catch (Throwable e) { tf = Typeface.DEFAULT_BOLD; }
        }
        return tf;
    }

    static Bitmap bmp(Context c, String name) {
        try (InputStream in = c.getAssets().open(name)) { return BitmapFactory.decodeStream(in); } catch (Throwable e) { return null; }
    }

    static int geti(Context c, String k, int d) { return sp(c).getInt(k, d); }
    static void puti(Context c, String k, int v) { sp(c).edit().putInt(k, v).apply(); }

    static ArrayList<Sc> load(Context c) {
        ArrayList<Sc> r = parse(sp(c).getString("sc", null));
        return r == null ? new ArrayList<Sc>() : r;
    }

    static void save(Context c, ArrayList<Sc> l) { sp(c).edit().putString("sc", toJson(l)).apply(); }

    static String toJson(ArrayList<Sc> l) {
        try {
            JSONArray a = new JSONArray();
            for (Sc s : l) {
                JSONObject o = new JSONObject();
                o.put("t", s.t); o.put("x", s.x); o.put("c", s.c ? 1 : 0); o.put("s", s.s ? 1 : 0);
                a.put(o);
            }
            JSONObject root = new JSONObject();
            root.put("app", "GaNgPoLiCe"); root.put("v", 1); root.put("shortcuts", a);
            return root.toString();
        } catch (Throwable e) { return "{}"; }
    }

    static ArrayList<Sc> parse(String js) {
        if (js == null) return null;
        try {
            js = js.trim();
            JSONArray a = js.startsWith("[") ? new JSONArray(js) : new JSONObject(js).getJSONArray("shortcuts");
            ArrayList<Sc> r = new ArrayList<Sc>();
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                Sc s = new Sc();
                s.t = o.getString("t").trim(); s.x = o.getString("x");
                s.c = o.optInt("c", 1) != 0; s.s = o.optInt("s", 1) != 0;
                if (s.t.length() > 0) r.add(s);
            }
            return r;
        } catch (Throwable e) { return null; }
    }
}
