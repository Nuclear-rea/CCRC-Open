package com.cc_rc.crane;

import com.github.stephengold.joltjni.*;
import com.github.stephengold.joltjni.enumerate.*;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;

/** One independent Jolt world per hoist. Positions are metres in world coordinates. */
public final class JoltRig implements AutoCloseable {
    private static final int FLOOR = 0, LOAD = 1, TROLLEY = 2;
    private static final float RADIUS = 0.25f, HOOK_KG = 500f;
    private static final int SUBSTEPS = 6;
    private static final float DT = 0.05f / SUBSTEPS;

    // The factory belongs to the loaded JNI library, and survives integrated-server restarts.
    static {
        String resource = "/windows/x86-64/com/github/stephengold/joltjni.dll";
        try (InputStream dll = JoltRig.class.getResourceAsStream(resource)) {
            if (dll == null) throw new IOException("Missing Jolt-JNI resource " + resource);
            // Windows locks loaded DLLs, so deleteOnExit would leak a new copy on every launch.
            Path staging = Files.createTempFile("ccrc-jolt-", ".tmp");
            Path nativeFile = staging.resolveSibling("ccrc-jolt-8.0.0-windows64-release-dp.dll");
            try {
                try (var output = Files.newOutputStream(staging)) {
                    dll.transferTo(output);
                }
                try {
                    Files.move(staging, nativeFile);
                } catch (FileAlreadyExistsException existing) {
                    if (Files.mismatch(staging, nativeFile) != -1) {
                        throw new IOException("Cached Jolt-JNI differs from bundled library: " + nativeFile);
                    }
                }
                System.load(nativeFile.toAbsolutePath().toString());
            } finally {
                Files.deleteIfExists(staging);
            }
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
        Jolt.registerDefaultAllocator();
        Jolt.installCerrTraceCallback();
        if (!Jolt.isDoublePrecision() || !Jolt.newFactory()) {
            throw new IllegalStateException("Cannot initialize double-precision Jolt Physics");
        }
        Jolt.registerTypes();
        JoltPhysicsObject.startCleaner();
    }

    private final BroadPhaseLayerInterfaceTable layers;
    private final ObjectLayerPairFilterTable pairs;
    private final ObjectVsBroadPhaseLayerFilterTable broadFilter;
    private final JobSystemSingleThreaded jobs;
    private final TempAllocatorImplWithMallocFallback scratch;
    private final PhysicsSystem world;
    private final BodyInterface bodies;
    private final Body anchor, hook, ground;
    private final DistanceConstraint cable;
    private final RVec3 position = new RVec3();
    private final Vec3 velocity=new Vec3();
    private double lastX,lastZ;
    private double ropeLength, floor = Double.NaN, payload = Double.NaN;
    private boolean closed;

    public JoltRig(double x, double y, double z, double length) {
        checkInputs(x, y, z, length);
        // PhysicsSystem registers itself in a process-wide non-concurrent lookup map.
        synchronized (PhysicsSystem.class) {
            world = new PhysicsSystem();
        }
        layers = new BroadPhaseLayerInterfaceTable(3, 2);
        layers.mapObjectToBroadPhaseLayer(FLOOR, 0);
        layers.mapObjectToBroadPhaseLayer(LOAD, 1);
        layers.mapObjectToBroadPhaseLayer(TROLLEY, 1);
        pairs = new ObjectLayerPairFilterTable(3).enableCollision(FLOOR, LOAD);
        broadFilter = new ObjectVsBroadPhaseLayerFilterTable(layers, 2, pairs, 3);
        jobs = new JobSystemSingleThreaded(Jolt.cMaxPhysicsJobs);
        scratch = new TempAllocatorImplWithMallocFallback(1024 * 1024);
        world.init(16, 1, 64, 32, layers, broadFilter, pairs);
        world.setGravity(0, -9.81f, 0);
        bodies = world.getBodyInterface();
        lastX=x;lastZ=z;ropeLength = length;
        try (SphereShape ball = new SphereShape(RADIUS);
             BoxShape slab = new BoxShape(512f, 1f, 512f)) {
            anchor = addBody(ball, x, y, z, EMotionType.Kinematic, TROLLEY);
            hook = addBody(ball, x, y - length, z, EMotionType.Dynamic, LOAD);
            ground = addBody(slab, x, y - length - 4, z, EMotionType.Static, FLOOR);
        }
        try (DistanceConstraintSettings settings = new DistanceConstraintSettings()) {
            settings.setSpace(EConstraintSpace.LocalToBodyCom);
            settings.setPoint1(0, 0, 0);
            settings.setPoint2(0, 0, 0);
            settings.setMinDistance(0);
            settings.setMaxDistance((float) length);
            settings.setNumPositionStepsOverride(12);
            cable = (DistanceConstraint) settings.create(anchor, hook);
            world.addConstraint(cable);
        }
        hook.getPosition(position);
    }

    private Body addBody(Shape shape, double x, double y, double z, EMotionType type, int layer) {
        try (BodyCreationSettings settings = new BodyCreationSettings(shape, x, y, z, 0, 0, 0, 1, type, layer)) {
            if (layer != FLOOR) settings.setAllowSleeping(false);
            if (layer == LOAD) {
                settings.setAllowedDofs(EAllowedDofs.TranslationX | EAllowedDofs.TranslationY | EAllowedDofs.TranslationZ);
                settings.setMotionQuality(EMotionQuality.LinearCast);
                settings.setFriction(0.65f).setRestitution(0f);
            }
            Body body = bodies.createBody(settings);
            bodies.addBody(body, layer == FLOOR ? EActivation.DontActivate : EActivation.Activate);
            return body;
        }
    }

    /** Advance one game tick. The caller supplies the paid-out length and payload excluding the hook. */
    public synchronized void step(double x, double y, double z, double length, double massKg, double floorY) {
        step(x,y,z,length,massKg,floorY,false);
    }
    public synchronized void step(double x,double y,double z,double length,double massKg,double floorY,boolean assist) {
        requireOpen();
        checkInputs(x, y, z, length);
        if (!Double.isFinite(floorY) || !Double.isFinite(massKg) || massKg < 0 || massKg > Float.MAX_VALUE) {
            throw new IllegalArgumentException("Invalid load or floor");
        }
        if (massKg != payload) {
            payload = massKg;
            MotionProperties motion = hook.getMotionProperties();
            motion.setInverseMass(1f / (HOOK_KG + (float) massKg));
            // Constant mechanical damping plus drag, proportionally stronger on an empty hook.
            motion.setLinearDamping((float) (0.16 + 0.18 * HOOK_KG / (HOOK_KG + massKg)));
        }
        if (floor != floorY) {
            floor = floorY;
            bodies.setPosition(ground.getId(), x, floor - RADIUS - 1, z, EActivation.DontActivate);
            if (position.yy() < floor) reset(position.xx(), floor, position.zz());
        }
        // Drive the trolley continuously across this tick. A cable pulls but cannot push a grounded load.
        anchor.moveKinematic(x, y, z, 0, 0, 0, 1, 0.05f);
        for (int i = 1; i <= SUBSTEPS; ++i) {
            cable.setDistance(0, (float) (ropeLength + (length - ropeLength) * i / SUBSTEPS));
            if(assist){
                // Horizontal feedback in the moving trolley frame. Leave vertical motion,
                // rope projection, gravity and contacts to Jolt.
                hook.getPosition(position);
                double u=i/(double)SUBSTEPS;
                double ax=lastX+(x-lastX)*u, az=lastZ+(z-lastZ)*u;
                double dx=position.xx()-ax,dz=position.zz()-az;
                double drop=y-position.yy();
                if(drop>0 && Math.sqrt(dx*dx+drop*drop+dz*dz)>=ropeLength+(length-ropeLength)*u-.14){
                    hook.getLinearVelocity(velocity);
                    double k=2.6+9.81/Math.max(2,length);
                    double damp=1.85*Math.sqrt(k+9.81/Math.max(2,length));
                    double fx=-k*dx-damp*(velocity.getX()-(x-lastX)*20);
                    double fz=-k*dz-damp*(velocity.getZ()-(z-lastZ)*20);
                    double gain=(massKg+HOOK_KG)*Math.min(1,7.5/Math.max(.001,Math.hypot(fx,fz)));
                    hook.addForce((float)(gain*fx),0,(float)(gain*fz));
                }
            }
            int error = world.update(DT, 1, scratch, jobs);
            if (error != 0) throw new IllegalStateException("Jolt update error " + error);
        }
        lastX=x;lastZ=z;ropeLength = length;
        hook.getPosition(position);
    }

    /** Restore the last safe hook centre after an external obstacle test, cancelling its momentum. */
    public synchronized void reset(double hx, double hy, double hz) {
        requireOpen();
        checkInputs(hx, hy, hz, ropeLength);
        bodies.setPosition(hook.getId(), hx, hy, hz, EActivation.Activate);
        hook.setLinearVelocity(0, 0, 0);
        hook.getPosition(position);
    }

    public synchronized double x() { return position.xx(); }
    public synchronized double y() { return Double.isNaN(floor) ? position.yy() : Math.max(floor, position.yy()); }
    public synchronized double z() { return position.zz(); }

    private void requireOpen() {
        if (closed) throw new IllegalStateException("Jolt rig is closed");
    }

    private static void checkInputs(double x, double y, double z, double length) {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                || !((float) length > 0) || !Float.isFinite((float) length)) {
            throw new IllegalArgumentException("Invalid crane position or cable length");
        }
    }

    @Override public synchronized void close() {
        if (closed) return;
        closed = true;
        world.removeConstraint(cable);
        cable.close();
        world.destroyAllBodies();
        synchronized (PhysicsSystem.class) {
            world.forgetMe();
            world.close();
        }
        scratch.close();
        jobs.close();
        broadFilter.close();
        pairs.close();
        layers.close();
    }
}
