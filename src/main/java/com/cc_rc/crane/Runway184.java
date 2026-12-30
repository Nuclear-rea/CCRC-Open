package com.cc_rc.crane;

/** Rail centres are at -417.5 and -383.5. Both machines run on a 34 block gauge. */
final class Runway184 {
    static final int NORTH=-418,SOUTH=-384;
    static final String SHAFT="create:gantry_shaft",STEEL="railways:yellow_flat_slashed_locometal";
    static final double HALF_X=.685,HALF_Z=.405,TOP=.94,BOTTOM=1.25;
    static boolean support(int x,int z,String state) {
        if(z==SOUTH)return STEEL.equals(state);
        if(z!=NORTH)return false;
        if(SHAFT.equals(state))return true;
        // Only the existing solid inserts inside the east runway.
        return STEEL.equals(state)&&((x>=-61&&x<=-40)||x==-27||x==-18||x==-17);
    }
    private Runway184(){}
}
