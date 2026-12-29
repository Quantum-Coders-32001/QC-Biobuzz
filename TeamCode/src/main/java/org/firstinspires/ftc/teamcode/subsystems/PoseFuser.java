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

    // Correction added to the odometry position, in inches.
    private double offsetX = 0;
    private double offsetY = 0;
    private double variance = 4.0;

    // Keep old poses so a delayed camera frame can use the pose at capture time.
    private static final int HISTORY_SIZE = 128;
    private final PoseSample[] history = new PoseSample[HISTORY_SIZE];
    private int nextSample = 0;
    private int sampleCount = 0;

    private static class PoseSample {
        long time;
        double x, y, heading, turretDegrees;
        double offsetX, offsetY;

        PoseSample(long time, Pose pose, double turretDegrees, double offsetX, double offsetY) {
            this.time = time;
            x = pose.x();
            y = pose.y();
            heading = pose.heading();
            this.turretDegrees = turretDegrees;
            this.offsetX = offsetX;
            this.offsetY = offsetY;
        }
    }

    private long lastTime = 0;
    private double lastX, lastY;
    private double lastTurretDegrees = Double.NaN;
    private long lastTurretTime = 0;
    private double turretDps = 0;
    private double lastFrameTime = Double.NaN;

    private boolean tipDetection = false;
    private Boolean trackHigh = null;
    private boolean tipped = false;
    private int tipCount = 0;
    private int accepted = 0;
    private long convergedTime = 0;

    public double lastTipResidualIn = Double.NaN;
    public double lastInnovationIn = Double.NaN;
    public boolean lastAccepted = false;

    private int minTagId = Integer.MIN_VALUE;
    private int maxTagId = Integer.MAX_VALUE;

    public PoseFuser(Limelight3A ll) {
        this.ll = ll;
    }

    public void setAllowedTagRange(int minId, int maxId) {
        minTagId = minId;
        maxTagId = maxId;
    }

    /** Call once per loop. Turret angle is clockwise-positive, in degrees. */
    public Pose update(Pose odom, double turretDegrees) {
        long now = System.nanoTime();
        savePose(now, odom, turretDegrees);
        updateTurretSpeed(now, turretDegrees);
        updateVariance(now, odom);

        readVision(now);

        return new Pose(odom.x() + offsetX, odom.y() + offsetY, odom.heading());
    }

    private void updateTurretSpeed(long now, double turretDegrees) {
        if (!Double.isNaN(lastTurretDegrees)) {
            double seconds = (now - lastTurretTime) / 1e9;
            if (seconds > 1e-4) {
                turretDps = Math.abs(turretDegrees - lastTurretDegrees) / seconds;
            }
        }
        lastTurretDegrees = turretDegrees;
        lastTurretTime = now;
    }

    private void updateVariance(long now, Pose odom) {
        if (lastTime != 0) {
            double seconds = (now - lastTime) / 1e9;
            double distance = Math.hypot(odom.x() - lastX, odom.y() - lastY);
            variance += Q_PER_SEC * seconds + Q_PER_IN * distance;
        }
        lastTime = now;
        lastX = odom.x();
        lastY = odom.y();
    }

    private void readVision(long now) {
        lastAccepted = false;
        if (ll == null || turretDps > MAX_TURRET_DPS) return;

        LLResult result = ll.getLatestResult();
        if (result == null || !result.isValid()) return;

        double frameTime = result.getTimestamp();
        if (frameTime == lastFrameTime) return;

        double ageMs = result.getStaleness() + result.getCaptureLatency() + result.getTargetingLatency();
        if (ageMs > MAX_AGE_MS) return;
        lastFrameTime = frameTime;

        long captureTime = now - (long) (ageMs * 1e6);
        PoseSample pose = nearestPose(captureTime);
        if (pose == null) return;

        List<LLResultTypes.FiducialResult> tags = result.getFiducialResults();
        if (tags == null) return;

        // Camera direction in field coordinates.
        double cameraHeading = pose.heading - Math.toRadians(pose.turretDegrees);
        double forwardX = Math.cos(cameraHeading);
        double forwardY = Math.sin(cameraHeading);
        double leftX = -forwardY;
        double leftY = forwardX;
        double robotForwardX = Math.cos(pose.heading);
        double robotForwardY = Math.sin(pose.heading);

        // Compare tag distance against a position using the older correction.
        PoseSample oldPose = nearestPose(captureTime - (long) (TIP_LAG_MS * 1e6));
        double cameraX = pose.x + oldPose.offsetX
                + TurretConfig.MOUNT_OFFSET_X * robotForwardX - TurretConfig.MOUNT_OFFSET_Y * robotForwardY
                + CAM_FWD_IN * forwardX + CAM_LEFT_IN * leftX;
        double cameraY = pose.y + oldPose.offsetY
                + TurretConfig.MOUNT_OFFSET_X * robotForwardY + TurretConfig.MOUNT_OFFSET_Y * robotForwardX
                + CAM_FWD_IN * forwardY + CAM_LEFT_IN * leftY;

        double sumX = 0;
        double sumY = 0;
        double totalWeight = 0;
        double distanceError = 0;
        int trackedTags = 0;

        for (LLResultTypes.FiducialResult tagResult : tags) {
            int id = tagResult.getFiducialId();
            if (id < minTagId || id > maxTagId) continue;
            double[] tag = TAGS.get(id);
            if (tag == null) continue;

            Pose3D targetPose;
            try {
                targetPose = tagResult.getTargetPoseRobotSpace();
            } catch (RuntimeException e) {
                continue;
            }
            if (targetPose == null) continue;

            Position position = targetPose.getPosition().toUnit(DistanceUnit.INCH);
            double distance = Math.hypot(position.x, position.y);
            if (distance > MAX_TAG_DIST_IN) continue;

            if (isTracked(tag)) {
                distanceError += distance - Math.hypot(tag[0] - cameraX, tag[1] - cameraY);
                trackedTags++;
                if (tipped || tipCount > 0) continue;
            }

            // Convert the observed tag position into an estimated robot position.
            double tagLeft = -position.y;
            double estimatedCameraX = tag[0] - position.x * forwardX - tagLeft * leftX;
            double estimatedCameraY = tag[1] - position.x * forwardY - tagLeft * leftY;
            double pivotX = estimatedCameraX - CAM_FWD_IN * forwardX - CAM_LEFT_IN * leftX;
            double pivotY = estimatedCameraY - CAM_FWD_IN * forwardY - CAM_LEFT_IN * leftY;
            double robotX = pivotX - (TurretConfig.MOUNT_OFFSET_X * robotForwardX
                    - TurretConfig.MOUNT_OFFSET_Y * robotForwardY);
            double robotY = pivotY - (TurretConfig.MOUNT_OFFSET_X * robotForwardY
                    + TurretConfig.MOUNT_OFFSET_Y * robotForwardX);

            // Closer tags get more weight.
            double weight = 1.0 / (R_BASE + R_PER_IN2 * distance * distance);
            sumX += weight * robotX;
            sumY += weight * robotY;
            totalWeight += weight;
        }

        checkTip(now, distanceError, trackedTags);

        if (totalWeight == 0) return;
        double measuredX = sumX / totalWeight;
        double measuredY = sumY / totalWeight;
        double measurementVariance = 1.0 / totalWeight;
        correctOffset(now, pose, measuredX, measuredY, measurementVariance);
    }

    private void correctOffset(long now, PoseSample pose, double measuredX, double measuredY,
                               double measurementVariance) {
        double errorX = measuredX - pose.x - offsetX;
        double errorY = measuredY - pose.y - offsetY;
        double error = Math.hypot(errorX, errorY);
        lastInnovationIn = error;

        // Reject measurements that disagree too much with the current estimate.
        double gate = Math.max(GATE_MIN_IN, GATE_SIGMA * Math.sqrt(variance + measurementVariance));
        if (error > gate) return;

        double gain = variance / (variance + measurementVariance);
        offsetX += gain * errorX;
        offsetY += gain * errorY;
        variance *= (1 - gain);
        lastAccepted = true;
        if (++accepted == TIP_MIN_UPDATES) convergedTime = now;
    }

    private void checkTip(long now, double distanceError, int trackedTags) {
        if (tipped || trackedTags == 0 || convergedTime == 0
                || now - convergedTime <= TIP_LAG_MS * 1e6) return;

        double averageError = distanceError / trackedTags;
        lastTipResidualIn = averageError;
        if (Math.abs(averageError) > TIP_THRESHOLD_IN) {
            if (++tipCount >= TIP_FRAMES) tipped = true;
        } else {
            tipCount = 0;
        }
    }

    private void savePose(long now, Pose pose, double turretDegrees) {
        history[nextSample] = new PoseSample(now, pose, turretDegrees, offsetX, offsetY);
        nextSample = (nextSample + 1) % HISTORY_SIZE;
        sampleCount = Math.min(sampleCount + 1, HISTORY_SIZE);
    }

    private PoseSample nearestPose(long time) {
        PoseSample best = null;
        long bestDifference = Long.MAX_VALUE;
        for (int i = 0; i < sampleCount; i++) {
            long difference = Math.abs(history[i].time - time);
            if (difference < bestDifference) {
                best = history[i];
                bestDifference = difference;
            }
        }
        return best;
    }

    private boolean isTracked(double[] tag) {
        return trackHigh == null || (tag[1] > 72) == trackHigh;
    }

    /** True = y > 72 cell, false = y < 72 cell, null = any visible tag. */
    public void setTrackedCell(Boolean high) {
        trackHigh = high;
    }

    public void setTipDetection(boolean on) {
        tipDetection = on;
        if (!on) resetTip();
    }

    public boolean isTipped() {
        return tipped;
    }

    public void resetTip() {
        tipped = false;
        tipCount = 0;
        lastTipResidualIn = Double.NaN;
    }

    public double getOffsetX() { return offsetX; }
    public double getOffsetY() { return offsetY; }
    public double getStdDevIn() { return Math.sqrt(variance); }
    public double getTurretDps() { return turretDps; }
}
