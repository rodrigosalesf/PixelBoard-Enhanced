package com.rodrigosalesf.auroralab;

import android.content.Context;

enum MaterialMode {
    FROST("Adaptive Frosted"), LENS("Liquid Shader"), AURORA("Aurora Dynamic");
    final String title;
    MaterialMode(String title) { this.title=title; }
    static MaterialMode decode(String s) {
        for(MaterialMode m:values()) if(m.name().equals(s)) return m;
        return FROST;
    }
    static MaterialMode load(Context c) {
        return decode(c.getSharedPreferences("visual",Context.MODE_PRIVATE).getString("mode","FROST"));
    }
    void save(Context c) {
        c.getSharedPreferences("visual",Context.MODE_PRIVATE).edit().putString("mode",name()).apply();
    }
    MaterialMode next() { return values()[(ordinal()+1)%values().length]; }
}
