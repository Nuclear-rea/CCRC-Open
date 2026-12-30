package com.cc_rc.crane;

/** Model-space bounds after the bridge's -90 degree yaw. */
final class CabAim183 {
    static final double REACH=26.0, Z=-413.60;
    static double hit(double bridgeX,double ex,double ey,double ez,double dx,double dy,double dz){
        double x=bridgeX-2.42;
        if(!Double.isFinite(x+ex+ey+ez+dx+dy+dz))return -1;
        double near=0,far=REACH;
        for(int axis=0;axis<3;axis++){
            double pos=axis==0?ex:axis==1?ey:ez;
            double dir=axis==0?dx:axis==1?dy:dz;
            double lo=axis==0?x-.91:axis==1?224.10:Z-1.12;
            double hi=axis==0?x+.91:axis==1?226.33:Z+1.12;
            if(Math.abs(dir)<1e-9){if(pos<lo||pos>hi)return -1;continue;}
            double a=(lo-pos)/dir,b=(hi-pos)/dir;
            near=Math.max(near,Math.min(a,b));far=Math.min(far,Math.max(a,b));
            if(near>far)return -1;
        }
        return near;
    }
    private CabAim183(){}
}
