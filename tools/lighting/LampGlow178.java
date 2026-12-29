package com.cc_rc.block.console;
// One scope per display draw. The caller only invokes scopes for specific instrument surfaces.
final class LampGlow178 {
 private static final int[] lights=new int[8];
 private static final boolean[] emissions=new boolean[8];
 private static int depth;
 static int raised(int packed,int minimum){return (packed&0xffff0000)|Math.max(packed&65535,minimum);}
 static void begin(boolean active,int base){
  var b=PanelBatch163.INSTANCE;
  lights[depth]=b.light;emissions[depth++]=b.emission;
  b.emission=active;
  if(b.powered&&!active)b.light=raised(b.light,base);
 }
 static void end(){var b=PanelBatch163.INSTANCE;b.light=lights[--depth];b.emission=emissions[depth];}
 static int window(int light){return PanelBatch163.INSTANCE.powered?raised(light,96):light;}
}
