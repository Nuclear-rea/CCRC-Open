package com.cc_rc.crane;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.Arrays;

import static java.lang.Math.*;

/** Client only. X crosses the hall, Z follows the runways, Y=0 is the running surface. */
public final class CraneModel {
    private static final ResourceLocation STEEL = ResourceLocation.fromNamespaceAndPath("cc_rc", "textures/crane/steel.png");
    private static final RenderType SOLID = RenderType.entitySolid(STEEL);
    private static final RenderType WINDOWS = RenderType.entityTranslucent(STEEL);
    private static final int PAINT = 0xffae09, SUN = 0xffc629, EDGE = 0xf18a06, JOINT = 0xc46a0b;
    private static final int RAIL = 0xdbd6c4, IRON = 0xaaa99e, FRAME = 0x87877e, GREY = 0x666960;
    private static final int BLUE = 0x414951, RUBBER = 0x171c23, WIRE = 0x272d33, WHITE = 0xffffff;
    private static final int[] SIDES = {-1, 1};
    private static final double[] AXLES = {-2.42,-1.22,1.22,2.42};
    private static final double GAUGE = 1.74, RADIUS = .47, FALL = 1.90, PICK = -1.15;
    private static CraneModel cached;

    private final double half;
    private final Mesh bridge = new Mesh(), truck = new Mesh(), wheel = new Mesh();
    private final Mesh carriage = new Mesh(), drum = new Mesh(), block = new Mesh();
    private final Mesh boxSlings = new Mesh(), rotorSlings = new Mesh(), rope = new Mesh();

    private CraneModel(double half) {
        this.half = half;
        for (int side : SIDES) {
            girder(side);
            bogies(side);
        }
        // Cab meshes are lazy, shared between the two bridges, and released on resource reload.

        wheels();
        trolley();
        hook();
        rigging();
    }

    public static void draw(PoseStack pose, MultiBufferSource buffers, double span, double trolley,
                            double hx, double hy, double hz, double travel, double lift, int load) {
        // Reuse all rigid assemblies. Only the free fall changes shape as the hook swings.
        if (cached == null || cached.half != span * .5) cached = new CraneModel(span * .5);
        cached.render(pose, buffers, trolley, hx, hy, hz, travel, lift, load);
    }

    static int light(double x,double y,double z){
        var world=net.minecraft.client.Minecraft.getInstance().level;
        var pos=net.minecraft.core.BlockPos.containing(x,y,z);
        return world==null||!world.hasChunkAt(pos)?0:net.minecraft.client.renderer.LevelRenderer.getLightColor(world,pos);
    }
    private final int[] spanLights=new int[37];
    private void render(PoseStack pose, MultiBufferSource buffers, double tx, double hx, double hy,
                        double hz, double travel, double lift, int load) {
        VertexConsumer out = buffers.getBuffer(SOLID);
        // Local +X follows world +Z. Sample the bridge along its span, the travelling assemblies at their own height.
        for(int j=0;j<spanLights.length;j++)spanLights[j]=light(-travel,227.5,Hoist.Z+j-18);
        int trolleyLight=light(-travel,229,Hoist.Z+tx),hookLight=light(-travel-hz,226+hy,Hoist.Z+hx);
        bridge.emit(pose,out,0,spanLights);
        for (int side : SIDES) for (double z : AXLES) {
            pose.pushPose();
            pose.translate(side * half, RADIUS+.075, z);
            pose.mulPose(Axis.XP.rotation((float) (travel / RADIUS)));
            truck.emit(pose,out,light(-travel-z,226.5,Hoist.Z+side*half),null);
            pose.popPose();
        }
        pose.pushPose();
        pose.translate(tx, 0, 0);
        carriage.emit(pose,out,trolleyLight,null);
        for (int i : SIDES) for (int j : SIDES) {
            pose.pushPose();
            pose.translate(i * 1.18, 2.80, j * GAUGE);
            pose.mulPose(Axis.ZP.rotation((float) (-tx / .22)));
            wheel.emit(pose,out,trolleyLight,null);
            pose.popPose();
        }
        pose.pushPose();
        pose.translate(-.31, 3.93, 0);
        pose.mulPose(Axis.ZP.rotation((float) (lift / .47)));
        drum.emit(pose,out,trolleyLight,null);
        pose.popPose();
        pose.popPose();
        rope.size = 0;
        // Four independent falls with matching top guides and lower sheave tangencies.
        for(int a:SIDES)for(int b:SIDES)
            rope.rod(WIRE,.032,tx+a*.20,FALL,b*.44,hx+a*.20,hy+.47,hz+b*.44,8);
        rope.emit(pose,out,light(-travel-hz*.5,226+(hy+FALL)*.5,Hoist.Z+(tx+hx)*.5),null);
        pose.pushPose();
        pose.translate(hx, hy, hz);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(90)); // The striped cheek plates face both rail ends.
        if(cab==null)cab=new CabParts();
        (cab.original?block:cab.hook).emit(pose,out,hookLight,null);
        pose.popPose();
        if (load == 2) boxSlings.emit(pose,out,hookLight,null);
        if (load == 1 || load == 3) {
            if (load == 3) pose.mulPose(Axis.YP.rotationDegrees(90));
            rotorSlings.emit(pose,out,hookLight,null);
        }
        pose.popPose();
        double cx=-travel-2.42,cz=Hoist.Z-half+3.9;
        int cabLight=light(cx,225,cz);
        if(cab==null)cab=new CabParts();
        double distance=net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera()
                .getPosition().distanceToSqr(cx,225,cz);
        pose.pushPose();
        try {
            pose.translate(-half+3.9,0,2.42);
            (distance<32*32?cab.near:cab.far).emit(pose,buffers.getBuffer(cab.original?SOLID:CAB_PAINT),cabLight,null);
            cab.glass.emit(pose,buffers.getBuffer(WINDOWS),cabLight,null);
        } finally {pose.popPose();}
    }

    private void girder(int side) {
        Mesh m = bridge;
        double z = side * GAUGE, deckZ = side * 2.84;
        // Outside the roof braces only the low connection and the end trucks fit.
        double end = half - 2.58, knee = end - 2.16;
        m.box(PAINT, -knee,.51,z-.415, knee,2.30,z+.415);
        m.box(EDGE, -knee,.405,z-.52, knee,.515,z+.52);
        m.box(SUN, -end,2.30,z-.52, end,2.405,z+.52);
        int bays = max(1, (int) round(2*knee/1.95));
        for (int i = 0; i <= bays; i++) {
            double x = knee*(2.0*i/bays-1);
            m.box(EDGE, x-.044,.52,z-.505, x+.044,2.298,z+.505);
            m.box(SUN, x-.034,.52,z-.512, x+.034,2.298,z+.512);
        }
        for (int s : SIDES) {
            double a = s*knee, b = s*end;
            m.ramp(PAINT, a,b,.51,1.21,2.30,2.30, z,.415);
            m.ramp(EDGE, a,b,.405,1.105,.515,1.215, z,.52);
            m.box(PAINT, b,1.16,z-.416, s*(half-.44),1.805,z+.416);
            m.box(EDGE, b,1.085,z-.49, s*(half-.44),1.17,z+.49);
            m.box(SUN, b,1.80,z-.49, s*(half-.44),1.91,z+.49);
            m.box(EDGE, b,1.12,z-.51, b-s*.09,2.31,z+.51);
        }
        m.box(BLUE,-end,2.405,z-.195, end,2.45,z+.195);
        m.box(0x4d5254,-end,2.45,z-.103,end,2.54,z+.103);
        m.box(0x827d71,-end,2.531,z-.153,end,2.58,z+.153);
        m.box(0xbdb5a4,-end,2.579,z-.083,end,2.583,z+.083);


        for (int s : SIDES) {
            m.box(GREY,s*end,2.40,z-.22, s*(end-.20),3.015,z+.22);
            m.box(BLUE,s*(end-.20),2.65,z-.13,s*(end-.31),2.94,z+.13);
        }
        m.box(FRAME,-end,2.75,deckZ-.625, end,2.93,deckZ+.625);
        m.box(IRON,-end,2.93,deckZ-.625, end,2.993,deckZ+.625);
        m.floor(-end,end,3.0,deckZ-.565,deckZ+.565);
        m.box(SUN,-end,2.983,side*2.215, end,3.006,side*2.34);
        m.box(SUN,-end,2.984,side*3.26,end,3.006,side*3.36);
        for(double x=-end+.08;x<end-.22;x+=.38){
            double z1=side*2.22,z2=side*2.336;
            double lo=min(z1,z2),hi=max(z1,z2);
            m.face(RUBBER,new V(x,3.009,lo),new V(x+.096,3.009,hi),
                new V(x+.232,3.009,hi),new V(x+.136,3.009,lo));
        }
        m.box(RAIL,-end,2.825,side*3.397, end,3.112,side*3.48);
        m.box(IRON,-end,2.42,side*2.195, end,3.075,side*2.24);
        int n = (int) ceil(2*end/1.49);
        for (int i = 0; i <= n; i++) {
            double x = (end-.045)*(2.0*i/n-1);
            m.box(RAIL,x-.032,3,side*3.40, x+.032,4.127,side*3.463);
            if ((i&1)==0 || i==n) {
                m.box(FRAME,x-.055,2.60,side*2.14, x+.055,2.76,side*3.42);
                m.rod(IRON,.068,x,1.84,side*2.11,x,2.68,side*3.26,4);
            }
        }
        for (int i = 0; i < 3; i++) {
            double y = 3.35 + .375*i, r = i == 2 ? .032 : .021;
            m.box(RAIL,-end,y-r,side*3.431-r, end,y+r,side*3.431+r);
            for (int s : SIDES) {
                double x=s*(end-.045);
                m.box(RAIL,x-r,y-r,side*2.232,x+r,y+r,side*3.427);
                if (i == 0) m.box(RAIL,x-.033,3,side*2.20,x+.033,4.13,side*2.266);
            }
        }
    }

    private void bogies(int side) {
        Mesh m = bridge;
        double x = side*half;
        m.box(PAINT,x-.46,1.235,-3.36,x+.46,1.83,3.36);
        m.box(EDGE,x-.525,1.135,-3.46,x+.525,1.245,3.46);
        m.box(SUN,x-.525,1.82,-3.46,x+.525,1.935,3.46);
        m.box(IRON,x-.47,1.025,-3.1,x+.47,1.135,3.1);
        for (int group : SIDES) {
            m.warning(group*3.364,x-.251,x+.251,1.273,1.795,true);
            double z = group*1.82;
            m.box(FRAME,x-.44,.95,z-1.012,x+.44,1.03,z+1.012);
            for (int face : SIDES) {
                double u=x+face*.355;
                m.box(FRAME,u-.064,.385,z-.72,u+.064,.482,z+.72);
                m.box(IRON,u-.092,.793,z-.94,u+.092,.995,z+.94);
                for (int s : SIDES) {
                    m.rod(GREY,.043,u,.457,z+s*.43,u,.80,z-s*.43,4);
                    double a=z+s*.60;
                    m.box(FRAME,u-.11,.65,a-.295,u+.11,.961,a+.295);
                    m.box(GREY,u-.094,.248,a-.236,u+.094,.689,a+.236);
                    m.box(IRON,u-.101,.29,a-.193,u+.101,.645,a+.193);
                    m.rod(face==side ? FRAME : PAINT,.163,u,RADIUS,a,x+face*.49,RADIUS,a,16);
                    m.rod(face==side ? IRON : SUN,.11,x+face*.49,RADIUS,a,x+face*.535,RADIUS,a,12);
                }
            }
        }
    }

    private void wheels() {
        truck.rod(RUBBER,RADIUS,-.23,0,0,.23,0,0,28);
        wheel.rod(RUBBER,.22,0,0,-.132,0,0,.132,20);
        for (int s : SIDES) {
            truck.rod(BLUE,.388,s*.229,0,0,s*.247,0,0,24);
            truck.rod(RUBBER,.339,s*.246,0,0,s*.259,0,0,20);
            truck.box(IRON,s*.229,.071,.399,s*.244,.113,.443);
            wheel.rod(GREY,.141,0,0,s*.13,0,0,s*.161,16);
            wheel.box(PAINT,.132,-.018,s*.13,.205,.018,s*.145);
        }
    }

    private void trolley() {
        Mesh m=carriage;
        m.box(FRAME,-1.68,3.02,-2.115,1.68,3.20,2.115);
        m.box(IRON,-1.69,3.18,-2.125,1.69,3.245,2.125);
        m.floor(.83,1.68,3.25,-2.08,2.08);
        m.box(SUN,1.54,3.245,-2.11,1.61,3.26,2.11);
        for (int s : SIDES) {
            double z=s*GAUGE;
            m.box(GREY,-1.59,2.76,z-s*.18,1.59,3.045,z-s*.31);
            m.box(IRON,-1.59,2.75,z+s*.182,1.59,3.036,z+s*.305);
            m.rod(GREY,.075,s*1.18,2.80,-2.08,s*1.18,2.80,2.08,12);
            for (int i : SIDES) {
                m.box(FRAME,1.18*i-.17,2.657,z+s*.299,1.18*i+.17,3.02,z+s*.349);
                m.rod(PAINT,.095,1.18*i,2.8,z+s*.348,1.18*i,2.8,z+s*.386,12);
            }
            m.box(GREY,1.49*s,2.84,-1.43,1.62*s,3.03,1.43);
        }
        for (int i=-2;i<=2;i++) m.box(RAIL,1.593,3.24,i-.031,1.657,4.26,i+.031);
        for (int i=0;i<3;i++) m.box(RAIL,1.60,3.545+i*.33,-2.03,1.65,3.60+i*.33,2.03);
        m.rod(GREY,.176,1.6,3.074,0,1.705,3.074,0,18);
        m.rod(0xff6444,.135,1.705,3.074,0,1.77,3.074,0,18);
        m.rod(0xffb682,.089,1.77,3.074,0,1.773,3.074,0,16);
        // Faceted motor cowling and side reduction gear, with an exposed rotating drum end.
        m.box(EDGE,-1.5,3.245,-2.05,.833,3.34,2.05);
        m.box(PAINT,-1.421,3.34,-1.50,.70,4.21,1.87);
        m.ramp(PAINT,-1.421,-1.001,4.207,4.207,4.214,4.86,.185,1.685);
        m.box(SUN,-1.001,4.208,-1.50,.28,4.86,1.87);
        m.ramp(PAINT,.28,.70,4.207,4.207,4.86,4.214,.185,1.685);
        m.box(EDGE,.68,3.32,-1.345,1.185,3.98,-.29);
        m.box(PAINT,.68,3.33,-.29,1.15,3.83,.55);
        for (int i=0;i<5;i++) m.box(JOINT,1.147,3.45+.064*i,-.155,1.165,3.476+.064*i,.42);
        m.rod(EDGE,.61,-.31,3.93,-1.50,-.31,3.93,-1.596,24);
        drum.rod(PAINT,.568,0,0,-1.59,0,0,-1.935,28);
        drum.rod(SUN,.583,0,0,-1.79,0,0,-1.83,28);
        drum.rod(EDGE,.49,0,0,-1.935,0,0,-1.963,28);
        for (int i=0;i<8;i++) {
            double x=.424*cos(i*PI/4), y=.424*sin(i*PI/4);
            drum.rod(IRON,.035,x,y,-1.96,x,y,-1.995,6);
        }
        m.box(IRON,-.653,3.323,-2.066,.033,3.976,-1.994);
        for(int i=0;i<6;i++) m.box(RAIL,-.673,3.395+i*.089,-2.096,.053,3.44+i*.089,-2.066);
        m.box(BLUE,-.85,2.55,-.88,.85,2.88,.88);
        m.box(GREY,-.775,2.86,-.83,.775,3.025,.83);
        for (int i : SIDES) for (int j : SIDES) {
            double z=i*.325+j*.074;
            m.ramp(EDGE,-.72,-.301,2.548,2.068,2.55,2.55,z,.052);
            m.ramp(EDGE,.301,.72,2.068,2.548,2.55,2.55,z,.052);
            m.box(PAINT,-.301,2.068,z-.052,.301,2.55,z+.052);
        }
        m.box(EDGE,-.343,2.02,-.49,.343,2.12,.49);
        m.rod(JOINT,.226,0,2.02,0,0,1.937,0,16);
        m.rod(BLUE,.143,0,1.94,0,0,FALL,0,16);
        for(int a:SIDES)for(int b:SIDES){
            m.rod(BLUE,.098,a*.20,2.033,b*.44,a*.20,FALL,b*.44,10);
            m.rod(IRON,.069,a*.20,FALL,b*.44,a*.20,FALL-.036,b*.44,8);
        }
    }

    private static final RenderType CAB_PAINT=RenderType.entitySolid(ResourceLocation.parse("cc_rc:textures/crane/cab183.png"));
    private static CabParts cab;
    static void releaseCab(){cab=null;}
    private static final class CabParts {
        final Mesh near=new Mesh(), far=new Mesh(), glass=new Mesh(), hook=new Mesh();
        boolean original;
        CabParts(){
            try{
                read("operator183",near);
                read("operator183_far",far);
                read("glazing183",glass);
                read("hook184",hook);
            }catch(Exception | LinkageError failure){
                com.mojang.logging.LogUtils.getLogger().warn("[Cab183] using original cab geometry",failure);
                original=true;near.size=far.size=glass.size=0;
                legacy(near,glass,0,0);
                far.data=near.data;far.size=near.size;
            }
        }
        // Files store ordered quads. Keep their fourth corner even for triangular caps.
        private static void read(String name,Mesh dest)throws Exception{
            var id=ResourceLocation.parse("cc_rc:models/crane/"+name+".glb");
            var model=com.erchien.modelloader.loader.ModelImporters.load(id);
            if(model.allMeshes.size()!=1)throw new java.io.IOException(name);
            var mesh=model.allMeshes.get(0);
            if(mesh.vertexCount<=0||mesh.vertexCount>65536||mesh.vertexCount%4!=0||mesh.colors==null)
                throw new java.io.IOException("Cab geometry "+name);
            for(int i=0;i<mesh.vertexCount;i++){
                int j=i*3,k=i*4;
                int color=Math.round(mesh.colors[k]*255)<<16|Math.round(mesh.colors[k+1]*255)<<8|Math.round(mesh.colors[k+2]*255);
                dest.vertex(new V(mesh.positions[j],mesh.positions[j+1],mesh.positions[j+2]),
                   new V(mesh.normals[j],mesh.normals[j+1],mesh.normals[j+2]),color,mesh.colors[k+3],(name.equals("glazing183")||name.equals("hook184"))?.75f:mesh.uvs[2*i],(name.equals("glazing183")||name.equals("hook184"))?.75f:mesh.uvs[2*i+1]);
            }
        }
    }

    private static void legacy(Mesh m,Mesh windows,double x,double z) {
        m.box(BLUE,x-1.06,-1.90,z-.847,x+1.06,-1.78,z+.847);
        m.box(PAINT,x-1.05,-1.78,z-.83,x+1.05,-1.403,z+.83);
        m.box(EDGE,x-1.08,-1.435,z-.855,x+1.08,-1.367,z+.855);
        m.box(GREY,x-1.089,.101,z-.89,x+1.089,.215,z+.89);
        m.box(SUN,x-1.117,.216,z-.90,x+1.117,.33,z+.90);
        for (int s : SIDES) {
            double u=x+.978*s, w=z+.765*s;
            m.box(GREY,u-.074,.33,z-.81,u+.074,1.07,z+.83);
            m.rod(FRAME,.071,u,.40,z+.799,u,1.40,z-.39,4);
            m.box(EDGE,u-.067,-1.381,z-.824,u+.067,.116,z-.736);
            m.box(EDGE,u-.067,-1.381,z+.736,u+.067,.116,z+.824);
            m.box(BLUE,x-.165,-1.381,w-.038,x-.103,.11,w+.038);
            m.box(BLUE,x-1,-.956,w-.039,x+1,-.914,w+.039);
            windows.panel(0xa2dbe6,x-1,-1.38,w,x+1,.11,w);
            windows.panel(0x89c5cf,u,-1.38,z-.77,u,.11,z+.77);
            m.box(BLUE,x+.235,-1.38,z+s*.55,x+.765,-.803,z+s*.29);
            m.box(IRON,x+.224,-.803,z+s*.56,x+.777,-.767,z+s*.28);
            m.rod(WIRE,.034,x+.42,-.77,z+s*.42,x+.36,-.60,z+s*.42,8);
            m.rod(s>0?0xec5636:RUBBER,.052,x+.36,-.61,z+s*.42,x+.35,-.54,z+s*.42,8);
        }
        m.box(FRAME,x-.42,-1.375,z-.25,x-.14,-1.149,z+.25);
        m.box(BLUE,x-.613,-1.16,z-.314,x+.067,-1.062,z+.314);
        m.box(BLUE,x-.61,-1.1,z-.31,x-.50,-.503,z+.31);
        m.box(RAIL,x-.56,.053,z-.34,x+.62,.104,z+.34);
        m.box(0xffefb1,x-.48,.039,z-.26,x+.54,.053,z+.26);
        for (int i=0;i<4;i++) m.box(GREY,x-1.064,-1.735+.07*i,z-.51,x-1.049,-1.708+.07*i,z+.51);
    }

    private void hook() {
        Mesh m=block;
        m.rod(WIRE,.135,0,.495,0,0,.677,0,16);
        m.rod(BLUE,.196,0,.421,0,0,.538,0,16);
        m.ramp(GREY,-.505,-.219,.173,-.444,.182,.465,0,.225);
        m.ramp(GREY,.219,.505,-.444,.173,.465,.182,0,.225);
        m.box(FRAME,-.219,-.445,-.225,.219,.465,.225);
        for (int s : SIDES) {
            m.warning(s*.231,-.222,.222,-.432,.455,false);
            m.rod(BLUE,.068,s*.335,.124,s*.225,s*.335,.124,s*.246,8);
            m.rod(IRON,.059,-s*.335,.124,s*.225,-s*.335,.124,s*.246,8);
            m.box(BLUE,.198*s,-.362,-.229,.267*s,.392,.229);
        }
        m.box(IRON,-.20,-.513,-.197,.20,-.444,.197);
        m.rod(GREY,.145,0,-.625,0,0,-.51,0,12);
        // Variable section round the throat, forged heel and tapering nose.
        double[][] path={{-.105,-.59,.092,-.59},{-.28,-.853,-.087,-.871},
                {-.276,-1.09,-.097,-1.005},{-.144,-1.232,-.045,-1.082},
                {.092,-1.246,.064,-1.092},{.244,-1.141,.15,-1.026},
                {.287,-.97,.195,-.957},{.224,-.839,.182,-.866}};
        for(int i=1;i<path.length;i++) {
            double[] a=path[i-1],b=path[i];
            m.prism(IRON,a[0],a[1],b[0],b[1],b[2],b[3],a[2],a[3],0,.105);
        }
        m.rod(GREY,.027,.015,-.672,0,.201,-.883,0,6);
    }

    private void rigging() {
        for (Mesh m : new Mesh[]{boxSlings,rotorSlings}) {
            m.rod(GREY,.048,0,PICK,-.079,0,PICK,.079,8);
            for (int i : SIDES) for (int j : SIDES) {
                double x=i*(m==boxSlings?.43:.65), y=m==boxSlings?-1.90:-3.30, z=j*(m==boxSlings?.43:2.65);
                m.rod(BLUE,.029,i*.03,PICK,j*.065,x,y,z,8);
                m.rod(IRON,.047,x*.89,y*.89+PICK*.11,z*.89,x,y,z,8);
                m.rod(EDGE,.049,x-.065,y,z,x+.065,y,z,8);
            }
        }
    }

    private record V(double x, double y, double z) {
        V add(V b) { return new V(x+b.x,y+b.y,z+b.z); }
        V sub(V b) { return new V(x-b.x,y-b.y,z-b.z); }
        V times(double s) { return new V(x*s,y*s,z*s); }
        V cross(V b) { return new V(y*b.z-z*b.y,z*b.x-x*b.z,x*b.y-y*b.x); }
        double length() { return sqrt(x*x+y*y+z*z); }
        V unit() { return times(1/length()); }
    }

    /** Quads are baked once in model space. One opaque pass also carries the patterned surfaces. */
    private static final class Mesh {
        private float[] data=new float[1024];
        private int size;

        void emit(PoseStack stack, VertexConsumer sink,int lm,int[] span) {
            var p=stack.last().pose();
            var n=stack.last().normal();
            float[] f=data;
            for(int i=0;i<size;i+=12) {
                float x=f[i],y=f[i+1],z=f[i+2],a=f[i+3],b=f[i+4],c=f[i+5];
                sink.vertex(p.m00()*x+p.m10()*y+p.m20()*z+p.m30(),
                        p.m01()*x+p.m11()*y+p.m21()*z+p.m31(),
                        p.m02()*x+p.m12()*y+p.m22()*z+p.m32(),
                        f[i+6],f[i+7],f[i+8],f[i+9], f[i+10],f[i+11],
                        OverlayTexture.NO_OVERLAY,span==null?lm:span[Math.max(0,Math.min(36,Math.round(x)+18))],
                        n.m00()*a+n.m10()*b+n.m20()*c,
                        n.m01()*a+n.m11()*b+n.m21()*c,
                        n.m02()*a+n.m12()*b+n.m22()*c);
            }
        }

        void vertex(V p,V n,int color,float alpha,float u,float v) {
            if(size+12>data.length) data=Arrays.copyOf(data,data.length*2);
            data[size++]=(float)p.x; data[size++]=(float)p.y; data[size++]=(float)p.z;
            data[size++]=(float)n.x; data[size++]=(float)n.y; data[size++]=(float)n.z;
            data[size++]=(color>>16&255)/255f; data[size++]=(color>>8&255)/255f;
            data[size++]=(color&255)/255f; data[size++]=alpha;
            data[size++]=u; data[size++]=v;
        }
        void face(int color,V a,V b,V c,V d) {
            quad(color,a,b,c,d,1,.75f,.75f,.75f,.75f);
        }
        void quad(int color,V a,V b,V c,V d,float alpha,float u,float v,float U,float W) {
            V n=b.sub(a).cross(c.sub(a)).unit();
            vertex(a,n,color,alpha,u,v); vertex(b,n,color,alpha,U,v);
            vertex(c,n,color,alpha,U,W); vertex(d,n,color,alpha,u,W);
        }
        void panel(int color,double x,double y,double z,double X,double Y,double Z) {
            quad(color,new V(x,y,z),new V(X,y,Z),new V(X,Y,Z),new V(x,Y,z),.34f,.75f,.75f,.75f,.75f);
        }
        void floor(double x,double X,double y,double z,double Z) {
            int nx=max(1,(int)round(X-x)),nz=max(1,(int)round(Z-z));
            for (int i=0;i<nx;i++) for (int j=0;j<nz;j++) {
                double a=x+(X-x)*i/nx,b=x+(X-x)*(i+1)/nx,c=z+(Z-z)*j/nz,d=z+(Z-z)*(j+1)/nz;
                quad(IRON,new V(a,y,d),new V(b,y,d),new V(b,y,c),new V(a,y,c),1,.001f,.001f,.499f,.499f);
            }
        }
        void warning(double z,double left,double right,double bottom,double top,boolean black) {
            double x=z>0?left:right, X=z>0?right:left;
            quad(WHITE,new V(x,bottom,z),new V(X,bottom,z),new V(X,top,z),new V(x,top,z),
                    1,black?.758f:.51f,black?.25f:.498f,black?.998f:.746f,.002f);
        }
        void box(int color,double x,double y,double z,double X,double Y,double Z) {
            ramp(color,min(x,X),max(x,X),min(y,Y),min(y,Y),max(y,Y),max(y,Y),(z+Z)*.5,abs(z-Z)*.5);
        }
        void ramp(int color,double a,double b,double ya,double yb,double ta,double tb,double z,double r) {
            prism(color,a,ya,b,yb,b,tb,a,ta,z,r);
        }
        void prism(int color,double x1,double y1,double x2,double y2,double x3,double y3,double x4,double y4,double z,double r) {
            V a=new V(x1,y1,z+r),b=new V(x2,y2,z+r),c=new V(x3,y3,z+r),d=new V(x4,y4,z+r);
            if ((x2-x1)*(y3-y1)<(x3-x1)*(y2-y1)) { V t=b; b=d; d=t; }
            V shift=new V(0,0,-2*r);
            V e=a.add(shift),f=b.add(shift),g=c.add(shift),h=d.add(shift);
            face(color,a,b,c,d); face(color,h,g,f,e);
            face(color,a,e,f,b); face(color,b,f,g,c);
            face(color,c,g,h,d); face(color,d,h,e,a);
        }
        void rod(int color,double radius,double x,double y,double z,double X,double Y,double Z,int sides) {
            V a=new V(x,y,z),b=new V(X,Y,Z),delta=b.sub(a);
            if(delta.length()<1e-6) return;
            V axis=delta.unit(),u=axis.cross(abs(axis.y)<.9?new V(0,1,0):new V(1,0,0)).unit().times(radius);
            V v=axis.cross(u),last=u;
            for(int i=1;i<=sides;i++) {
                double angle=i*2*PI/sides;
                V next=u.times(cos(angle)).add(v.times(sin(angle)));
                V p=a.add(last),q=a.add(next),P=b.add(last),Q=b.add(next);
                face(color,p,q,Q,P);
                face(color,a,q,p,p); face(color,b,P,Q,Q);
                last=next;
            }
        }
    }
}
