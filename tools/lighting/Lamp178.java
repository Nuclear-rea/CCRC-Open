package com.cc_rc.block.console;
// Pure checks for the existing draw branches. No world or player references.
final class Lamp178 {
    static boolean selected(int a,int b){ return a==b; }
    static boolean left(int side,boolean on){return (side>0)==on;}
    static boolean unlocked(int stage){return stage!=2;}
    static boolean nonzero(long state){return state!=0;}
    static boolean pilot(int color){return color==0xffd130;}
    static boolean warning(int color){return color==0xff4738;}
}
