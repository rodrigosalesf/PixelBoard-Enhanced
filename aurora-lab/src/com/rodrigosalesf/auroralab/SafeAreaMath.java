package com.rodrigosalesf.auroralab;

/** The panel needs only the part of the navigation bar that actually overlaps it. */
final class SafeAreaMath {
    private SafeAreaMath(){}
    static int overlap(int viewEnd,int displayEnd,int navInset) {
        if(navInset<=0 || displayEnd<=0) return 0;
        long overlap=(long)viewEnd-((long)displayEnd-navInset);
        return (int)Math.max(0L,Math.min(navInset,overlap));
    }
    static int leftOverlap(int viewStart,int displayStart,int navInset) {
        if(navInset<=0) return 0;
        long overlap=(long)displayStart+navInset-viewStart;
        return (int)Math.max(0L,Math.min(navInset,overlap));
    }
}
