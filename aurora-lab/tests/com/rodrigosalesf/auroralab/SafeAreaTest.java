package com.rodrigosalesf.auroralab;
public final class SafeAreaTest {
    static void check(int actual,int expected){if(actual!=expected)throw new AssertionError(actual+" != "+expected);}
    public static void main(String[] args){
        check(SafeAreaMath.overlap(1536,1536,82),82);
        check(SafeAreaMath.overlap(1454,1536,82),0);
        check(SafeAreaMath.overlap(1495,1536,82),41);
        check(SafeAreaMath.overlap(1600,1536,82),82);
        check(SafeAreaMath.overlap(1536,1536,0),0);
        check(SafeAreaMath.overlap(691,691,0),0);
        check(SafeAreaMath.leftOverlap(0,0,80),80);
        check(SafeAreaMath.leftOverlap(40,0,80),40);
        check(SafeAreaMath.leftOverlap(90,0,80),0);
        check(SafeAreaMath.overlap(1200,1300,80),0);
        System.out.println("10 navigation geometry checks passed");
    }
}
