package org.firstinspires.ftc.teamcode.subsystems;

import com.acmerobotics.dashboard.config.Config;
import com.pedropathing.math.Pose;
import com.qualcomm.hardware.limelightvision.LLResult;
import com.qualcomm.hardware.limelightvision.LLResultTypes;
import com.qualcomm.hardware.limelightvision.Limelight3A;

import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Pose3D;
import org.firstinspires.ftc.robotcore.external.navigation.Position;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Config
public class PoseFuser {
    // ---- filter tunables ----
    public static double Q_PER_IN = 0.005;      // in^2 of offset variance added per inch driven
    public static double Q_PER_SEC = 0.001;    // in^2 per second
    public static double R_BASE = 1.0;         // in^2, measurement variance at d = 0
    public static double R_PER_IN2 = 0.0005;   // extra variance * d^2
    public static double GATE_SIGMA = 3.0, GATE_MIN_IN = 3.0;
    public static double MAX_TAG_DIST_IN = 110;
    public static double MAX_AGE_MS = 150;
    public static double MAX_TURRET_DPS = 60;  // skip frames while the turret slews faster than this

    // ---- tip detection tunables ----
    public static double TIP_THRESHOLD_IN = 5.0;   // |measured - expected| camera-to-tag distance, inches
    public static int TIP_FRAMES = 5;              // consecutive frames over threshold
    public static double TIP_LAG_MS = 1500;        // compare against the offset from this long ago
    public static int TIP_MIN_UPDATES = 15;        // accepted fusions before tip detection arms

    // camera lens position relative to the turret spin axis, turret at 0 deg, inches.
    // CAM_FWD_IN: forward is +. CAM_LEFT_IN: LEFT is +. TODO(measure)
    public static double CAM_FWD_IN = -0.92, CAM_LEFT_IN = 0;

    // tag id -> {x, y} Pedro inches, converted from ftc2026BIOBUZZ.fmap
    public static final Map<Integer, double[]> TAGS = new HashMap<>();
    static {
        // red
        TAGS.put(30, new double[]{65.78, 84.64});
        TAGS.put(31, new double[]{62.04, 84.64});
        TAGS.put(32, new double[]{56.53, 84.64});
        TAGS.put(33, new double[]{52.79, 84.64});
        TAGS.put(34, new double[]{52.79, 59.36});
        TAGS.put(35, new double[]{56.53, 59.36});
        TAGS.put(36, new double[]{62.04, 59.36});
        TAGS.put(37, new double[]{65.78, 59.36});
        // blue
        TAGS.put(38, new double[]{78.22, 59.36});
        TAGS.put(39, new double[]{81.96, 59.36});
        TAGS.put(40, new double[]{87.47, 59.36});
        TAGS.put(41, new double[]{91.21, 59.36});
        TAGS.put(42, new double[]{91.21, 84.64});
        TAGS.put(43, new double[]{87.47, 84.64});
        TAGS.put(44, new double[]{81.96, 84.64});
        TAGS.put(45, new double[]{78.22, 84.64});
    }

    private final Limelight3A ll;
    private double ox = 0, oy = 0, P = 4.0;   // offset (in) + variance (in^2)

    // history ring buffer: time, odom x/y/heading, turret deg, filter offset
    private static final int N = 128;
    private final long[] ht = new long[N];
    private final double[] hx = new double[N], hy = new double[N], hh = new double[N], hth = new double[N];
    private final double[] hox = new double[N], hoy = new double[N];
    private int head = 0, count = 0;

    private long lastNs = 0;
    private double lastResultTs = Double.NaN;
    private double lastX, lastY;
    private double lastTh = Double.NaN;
    private long lastThNs = 0;
    private double turretDps = 0;

    // tip detection state

    private boolean tipDetection = false;

    /** Auto only. */
    public void setTipDetection(boolean on) {
        tipDetection = on;
        if (!on) resetTip();
    }
    private Boolean trackHigh = null;   // null = any tag, true = y>72 cell, false = y<72 cell
    private boolean tipped = false;
    private int tipCount = 0, accepted = 0;
    private long convergedNs = 0;
    public double lastTipResidualIn = Double.NaN;

    public double lastInnovationIn = Double.NaN;
    public boolean lastAccepted = false;

    private int minTagId = Integer.MIN_VALUE;
    private int maxTagId = Integer.MAX_VALUE;

    public void setAllowedTagRange(int minId, int maxId) {
        this.minTagId = minId;
        this.maxTagId = maxId;
    }

    public PoseFuser(Limelight3A ll) { this.ll = ll; }

    /** Call once per loop. turretDeg = Turret.getCurrentAngleDeg() (positive = clockwise). */
    public Pose update(Pose odom, double turretDeg) {
        long now = System.nanoTime();
        push(now, odom, turretDeg);

        if (!Double.isNaN(lastTh)) {
            double dt = (now - lastThNs) / 1e9;
            if (dt > 1e-4) turretDps = Math.abs(turretDeg - lastTh) / dt;
        }
        lastTh = turretDeg;
        lastThNs = now;

        if (lastNs != 0) {
            double dt = (now - lastNs) / 1e9;
            P += Q_PER_SEC * dt + Q_PER_IN * Math.hypot(odom.x() - lastX, odom.y() - lastY);
        }
        lastNs = now;
        lastX = odom.x();
        lastY = odom.y();

        measure(now);
        return new Pose(odom.x() + ox, odom.y() + oy, odom.heading());
    }

    private void measure(long now) {
        lastAccepted = false;
        if (ll == null || turretDps > MAX_TURRET_DPS) return;

        LLResult r = ll.getLatestResult();
        if (r == null || !r.isValid()) return;

        double ts = r.getTimestamp();
        if (ts == lastResultTs) return;                 // same frame as last loop
        double ageMs = r.getStaleness() + r.getCaptureLatency() + r.getTargetingLatency();
        if (ageMs > MAX_AGE_MS) return;
        lastResultTs = ts;

        long capNs = now - (long) (ageMs * 1e6);
        int i = nearest(capNs);
        if (i < 0) return;
        double h = hh[i], th = Math.toRadians(hth[i]);

        List<LLResultTypes.FiducialResult> fr = r.getFiducialResults();
        if (fr == null) return;

        double phi = h - th;                             // turret is clockwise-positive
        double cf = Math.cos(phi), sf = Math.sin(phi);   // camera forward
        double lx = -sf, ly = cf;                        // camera left
        double ch = Math.cos(h), sh = Math.sin(h);

        // expected camera position from odom + LAGGED offset (the live offset absorbs a slow tip)
        int li = nearest(capNs - (long) (TIP_LAG_MS * 1e6));
        double camEx = hx[i] + hox[li] + (TurretConfig.MOUNT_OFFSET_X * ch - TurretConfig.MOUNT_OFFSET_Y * sh)
                + CAM_FWD_IN * cf + CAM_LEFT_IN * lx;
        double camEy = hy[i] + hoy[li] + (TurretConfig.MOUNT_OFFSET_X * sh + TurretConfig.MOUNT_OFFSET_Y * ch)
                + CAM_FWD_IN * sf + CAM_LEFT_IN * ly;

        double sx = 0, sy = 0, sw = 0, resSum = 0;
        int resN = 0;
        for (LLResultTypes.FiducialResult f : fr) {
            int id = f.getFiducialId();
            if (id < minTagId || id > maxTagId) continue;
            double[] tag = TAGS.get(id);
            if (tag == null) continue;
            Pose3D tp;
            try { tp = f.getTargetPoseRobotSpace(); } catch (RuntimeException e) { continue; }
            if (tp == null) continue;
            Position p = tp.getPosition().toUnit(DistanceUnit.INCH);   // x fwd, y RIGHT
            double d = Math.hypot(p.x, p.y);
            if (d > MAX_TAG_DIST_IN) continue;

            boolean tracked = isTracked(tag);
            if (tracked) {
                resSum += d - Math.hypot(tag[0] - camEx, tag[1] - camEy);
                resN++;
                if (tipped || tipCount > 0) continue;    // a tipping cell must not drag the pose
            }

            double pl = -p.y;                                          // left-positive
            double camX = tag[0] - p.x * cf - pl * lx;
            double camY = tag[1] - p.x * sf - pl * ly;
            double pivX = camX - CAM_FWD_IN * cf - CAM_LEFT_IN * lx;
            double pivY = camY - CAM_FWD_IN * sf - CAM_LEFT_IN * ly;
            double rx = pivX - (TurretConfig.MOUNT_OFFSET_X * ch - TurretConfig.MOUNT_OFFSET_Y * sh);
            double ry = pivY - (TurretConfig.MOUNT_OFFSET_X * sh + TurretConfig.MOUNT_OFFSET_Y * ch);

            double w = 1.0 / (R_BASE + R_PER_IN2 * d * d);
            sx += w * rx;
            sy += w * ry;
            sw += w;
        }

        // ---- tip detection ----
        if (!tipped && resN > 0 && convergedNs != 0 && now - convergedNs > TIP_LAG_MS * 1e6) {
            double rAvg = resSum / resN;                 // + = tag farther than expected
            lastTipResidualIn = rAvg;
            if (Math.abs(rAvg) > TIP_THRESHOLD_IN) {
                if (++tipCount >= TIP_FRAMES) tipped = true;
            } else {
                tipCount = 0;
            }
        }

        if (sw == 0) return;

        double R = 1.0 / sw;
        double zx = sx / sw - hx[i], zy = sy / sw - hy[i];   // measured offset
        double ix = zx - ox, iy = zy - oy;                    // innovation
        double innov = Math.hypot(ix, iy);
        lastInnovationIn = innov;

        double gate = Math.max(GATE_MIN_IN, GATE_SIGMA * Math.sqrt(P + R));
        if (innov > gate) return;

        double K = P / (P + R);
        ox += K * ix;
        oy += K * iy;
        P *= (1 - K);
        lastAccepted = true;
        if (++accepted == TIP_MIN_UPDATES) convergedNs = now;
    }

    private void push(long t, Pose o, double th) {
        ht[head] = t; hx[head] = o.x(); hy[head] = o.y(); hh[head] = o.heading(); hth[head] = th;
        hox[head] = ox; hoy[head] = oy;
        head = (head + 1) % N;
        count = Math.min(count + 1, N);
    }

    private int nearest(long t) {
        int best = -1;
        long bd = Long.MAX_VALUE;
        for (int k = 0; k < count; k++) {
            long d = Math.abs(ht[k] - t);
            if (d < bd) { bd = d; best = k; }
        }
        return best;
    }

    private boolean isTracked(double[] tag) {
        return trackHigh == null || (tag[1] > 72) == trackHigh;
    }

    /** true = the y>72 cell, false = the y<72 cell, null = any visible tag. */
    public void setTrackedCell(Boolean high) { trackHigh = high; }

    public boolean isTipped() { return tipped; }

    public void resetTip() { tipped = false; tipCount = 0; lastTipResidualIn = Double.NaN; }

    public double getOffsetX() { return ox; }
    public double getOffsetY() { return oy; }
    public double getStdDevIn() { return Math.sqrt(P); }
    public double getTurretDps() { return turretDps; }
}