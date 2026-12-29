package org.firstinspires.ftc.teamcode.subsystems;

import static org.firstinspires.ftc.teamcode.subsystems.TurretConfig.*;

import com.acmerobotics.dashboard.config.Config;
import com.pedropathing.math.Pose;
import com.qualcomm.hardware.limelightvision.LLResult;
import com.qualcomm.hardware.limelightvision.LLResultTypes;
import com.qualcomm.hardware.limelightvision.Limelight3A;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;


@Config
public class Turret {

    // red hive aim points, one for each side (editable in Dashboard)
    public static double RED_NEAR_X = 57.6, RED_NEAR_Y = 56.96;   // robot y <= SIDE_SWITCH_Y
    public static double RED_FAR_X = 57.91, RED_FAR_Y = 85.31;    // robot y >  SIDE_SWITCH_Y
    public static double SIDE_SWITCH_Y = 70.75;

    // AprilTag centering settings (editable in Dashboard)
    public static double TAG_CENTER_MAX_OFFSET_DEG = 7.0;  // center when tag is within 7 deg
    public static double TAG_DEADBAND_DEG = 0.45;          // deadband around 0 deg tx
    public static double TAG_ASSIST_BLEND = 0.3;           // gentle blend toward tag center
    public static double TAG_TX_FILTER_ALPHA = 0.15;       // low-pass smoothing on tx
    public static double MAX_TX_STEP_DEG = 4.0;            // rejects sudden single-frame tx jumps
    public static double TAG_CENTER_SIGN = 1.0;            // flip to -1.0 if turret turns away from tag
    public static double CAMERA_ALIGN_OFFSET_DEG = 0.0;    // fixed tx trim if camera is offset from aim line

    // Anti-oscillation & safety limits (editable in Dashboard)
    public static double MAX_TARGET_SLEW_DEG_PER_SEC = 240.0; // limits how fast targetAngleDeg can change
    public static double MAX_D_CONTRIBUTION = 0.20;           // caps derivative motor power spike
    public static double MAX_TURRET_POWER = 0.75;             // caps max output power to prevent violent snap

    private final DcMotorEx motor;
    private Limelight3A limelight = null;

    // PIDF state
    private double integralSum = 0;
    private double lastError = 0;
    private double filteredDerivative = 0;
    private boolean firstRun = true;
    private long lastNanos = System.nanoTime();

    // Turret & vision filter state
    private double currentAngleDeg, targetAngleDeg;
    private boolean hasSlewedTarget = false;
    private long lastTargetNanos = System.nanoTime();
    private double filteredTxDeg = 0;
    private boolean hasFilteredTx = false;
    private double turretX, turretY;
    private double aimX, aimY;
    private double lastTargetDeg = Double.NaN;
    private double lastPower = 0;

    private boolean enabled = true;
    private boolean visionEnabled = true;

    private boolean manualTargetEnabled = false;
    private double manualTargetDeg = 0;
    private boolean do360Motion = true;

    public Turret(DcMotorEx motor, boolean resetEncoder) {
        this.motor = motor;
        if (resetEncoder) motor.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        motor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        motor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        motor.setDirection(TurretConfig.MOTOR_REVERSED
                ? DcMotorSimple.Direction.REVERSE : DcMotorSimple.Direction.FORWARD);
    }

    public void update(double robotX, double robotY, double robotHeadingRad,
                       double goalX, double goalY) {
        double ticksPerDeg = (TurretConfig.TPR * TurretConfig.GEAR_RATIO) / 360.0;
        currentAngleDeg = TurretConfig.ENCODER_SIGN * motor.getCurrentPosition() / ticksPerDeg;

        double cos = Math.cos(robotHeadingRad), sin = Math.sin(robotHeadingRad);
        turretX = robotX + TurretConfig.MOUNT_OFFSET_X * cos - TurretConfig.MOUNT_OFFSET_Y * sin;
        turretY = robotY + TurretConfig.MOUNT_OFFSET_X * sin + TurretConfig.MOUNT_OFFSET_Y * cos;

        aimX = goalX;
        aimY = goalY;

        double angleToGoal = Math.atan2(goalY - turretY, goalX - turretX);
        double robotRelative = -angleToGoal + robotHeadingRad;
        double goalTurretDeg = Math.toDegrees(robotRelative - Math.toRadians(TurretConfig.ROTATION_OFFSET));
        double desiredTargetDeg = goalTurretDeg;

        // Gentle, outlier-gated AprilTag centering when visible within 7 deg
        if (enabled && !manualTargetEnabled && visionEnabled && limelight != null) {
            LLResult result = limelight.getLatestResult();
            if (result != null && result.isValid() && !result.getFiducialResults().isEmpty()) {
                Double bestTx = null;
                double bestAbs = Double.MAX_VALUE;
                for (LLResultTypes.FiducialResult fid : result.getFiducialResults()) {
                    double tx = (fid.getTargetXDegrees() - CAMERA_ALIGN_OFFSET_DEG) * TAG_CENTER_SIGN;
                    double absTx = Math.abs(tx);
                    if (absTx <= TAG_CENTER_MAX_OFFSET_DEG && absTx < bestAbs) {
                        bestAbs = absTx;
                        bestTx = tx;
                    }
                }

                if (bestTx != null && Double.isFinite(bestTx)) {
                    if (!hasFilteredTx) {
                        filteredTxDeg = bestTx;
                        hasFilteredTx = true;
                    } else if (Math.abs(bestTx - filteredTxDeg) <= MAX_TX_STEP_DEG) {
                        filteredTxDeg += (bestTx - filteredTxDeg) * TAG_TX_FILTER_ALPHA;
                    }

                    if (Math.abs(filteredTxDeg) > TAG_DEADBAND_DEG) {
                        double tagTargetDeg = currentAngleDeg + filteredTxDeg;
                        double blend = Math.max(0.0, Math.min(1.0, TAG_ASSIST_BLEND));
                        desiredTargetDeg = goalTurretDeg * (1.0 - blend) + tagTargetDeg * blend;
                    }
                } else {
                    hasFilteredTx = false;
                }
            } else {
                hasFilteredTx = false;
            }
        } else {
            hasFilteredTx = false;
        }

        if (!enabled) desiredTargetDeg = -TurretConfig.ROTATION_OFFSET;
        if (manualTargetEnabled) desiredTargetDeg = manualTargetDeg;
        double minDeg = -TurretConfig.MAX_LEFT_DEG;
        double maxDeg =  TurretConfig.MAX_RIGHT_DEG;

        // wrap to [-180, 180)
        desiredTargetDeg = ((desiredTargetDeg + 180) % 360 + 360) % 360 - 180;

        // among equivalent angles, pick the one inside the limits that's closest to the turret
        double best = Double.NaN;
        for (double c : new double[]{desiredTargetDeg, desiredTargetDeg + 360, desiredTargetDeg - 360}) {
            if (c < minDeg || c > maxDeg) continue;
            if (Double.isNaN(best) || Math.abs(c - currentAngleDeg) < Math.abs(best - currentAngleDeg)) best = c;
        }
        if (Double.isNaN(best)) best = Math.max(minDeg, Math.min(maxDeg, desiredTargetDeg));
        best = Math.max(minDeg, Math.min(maxDeg, best));

        // Rate-limit target changes so sudden vision/pose shifts cannot whip the turret
        long nowTargetNanos = System.nanoTime();
        double targetDt = Math.max(0.002, Math.min(0.1, (nowTargetNanos - lastTargetNanos) / 1e9));
        lastTargetNanos = nowTargetNanos;
        if (!hasSlewedTarget || !Double.isFinite(targetAngleDeg)) {
            targetAngleDeg = best;
            hasSlewedTarget = true;
        } else {
            double maxStep = Math.max(1.0, MAX_TARGET_SLEW_DEG_PER_SEC) * targetDt;
            double diff = best - targetAngleDeg;
            if (Math.abs(diff) > maxStep) {
                targetAngleDeg += Math.signum(diff) * maxStep;
            } else {
                targetAngleDeg = best;
            }
        }
        targetAngleDeg = Math.max(minDeg, Math.min(maxDeg, targetAngleDeg));
        lastTargetDeg = targetAngleDeg;

        double rawPower = pidf(targetAngleDeg - currentAngleDeg);
        double powerLimit = Math.max(0.05, Math.min(1.0, MAX_TURRET_POWER));
        lastPower = Math.max(-powerLimit, Math.min(powerLimit, Double.isFinite(rawPower) ? rawPower : 0.0));
        motor.setPower(lastPower);
    }

    /** Picks which side of the red hive to aim at. Read it back with getAimX/getAimY. */
    public void selectRedSide(double robotY) {
        boolean far = robotY > SIDE_SWITCH_Y;
        aimX = far ? RED_FAR_X : RED_NEAR_X;
        aimY = far ? RED_FAR_Y : RED_NEAR_Y;
    }

    public void update(Pose p) { update(p, 0, 0); }

    public void update(Pose p, double goalDx, double goalDy) {
        update(p.x(), p.y(), p.heading(),
                TurretConfig.GOAL_X + goalDx,
                TurretConfig.GOAL_Y + goalDy);
    }

    private double angleFF(double deg) {
        double[] t = TurretConfig.FF_TABLE;
        double idx = (deg + 180) / FF_TABLE_STEP_DEG;
        idx = Math.max(0, Math.min(t.length - 1, idx));
        int lo = (int) idx;
        int hi = Math.min(lo + 1, t.length - 1);
        return t[lo] + (t[hi] - t[lo]) * (idx - lo);
    }

    private double pidf(double error) {
        long now = System.nanoTime();
        double dt = (now - lastNanos) / 1e9;
        lastNanos = now;

        double friction = TurretConfig.USE_ANGLE_FF ? angleFF(currentAngleDeg) : TurretConfig.kF;
        double staticFF = Math.abs(error) > TurretConfig.THRESHOLD ? Math.signum(error) * friction : 0;
        if (firstRun) {
            firstRun = false;
            lastError = error;
            filteredDerivative = 0;
            return TurretConfig.kP * error + staticFF;
        }
        if (dt < 0.002) dt = 0.002;
        if (dt > 0.1) dt = 0.1;

        integralSum += error * dt;
        integralSum = Math.max(-50.0, Math.min(50.0, integralSum));
        double rawDerivative = (error - lastError) / dt;
        lastError = error;

        filteredDerivative += (rawDerivative - filteredDerivative) * 0.25;
        double dTerm = Math.max(-MAX_D_CONTRIBUTION,
                Math.min(MAX_D_CONTRIBUTION, TurretConfig.kD * filteredDerivative));

        return TurretConfig.kP * error + TurretConfig.kI * integralSum
                + dTerm + staticFF;
    }

    public void enable() { enabled = true; }

    /** Optional Limelight setup for AprilTag centering. */
    public void initVision(Limelight3A ll, int pipeline) {
        this.limelight = ll;
        if (ll == null) return;
        ll.pipelineSwitch(pipeline);
        ll.start();                       // drop this line if you already start it in robot.java
    }

    public void setVisionEnabled(boolean on) { visionEnabled = on; }
    public boolean isVisionEnabled() { return visionEnabled; }

    public void disable() { enabled = false; }
    public boolean isEnabled() { return enabled; }

    public void enable360Motion() { do360Motion = true; }
    public void disable360Motion() { do360Motion = false; }

    public void setManualTarget(double deg) { manualTargetEnabled = true; manualTargetDeg = deg; }
    public void clearManualTarget() { manualTargetEnabled = false; }

    public void reset() {
        motor.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        motor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        lastTargetDeg = Double.NaN;
        hasSlewedTarget = false;
        filteredTxDeg = 0;
        hasFilteredTx = false;
        integralSum = 0;
        filteredDerivative = 0;
        firstRun = true;
    }

    public enum Alliance { RED, BLUE }

    private boolean aiming = false;
    private Pose aimPose = null;
    private Alliance alliance = Alliance.BLUE;
    private boolean useHighCell = true;

    public void startAiming() { aiming = true; }
    public void stopAiming()  { aiming = false; }
    public void setAiming(Alliance a) { alliance = a; aiming = true; }
    public void setPose(Pose p) { aimPose = p; }

    public void update() {
        if (aiming && aimPose != null) {
            if (aimPose.y() > TurretConfig.CELL_SWITCH_Y + CELL_HYST) useHighCell = true;
            else if (aimPose.y() < TurretConfig.CELL_SWITCH_Y - CELL_HYST) useHighCell = false;

            double gx = alliance == Alliance.BLUE ? BLUE_CELL_X : RED_CELL_X;
            double gy = useHighCell ? CELL_HIGH_Y : CELL_LOW_Y;
            update(aimPose.x(), aimPose.y(), aimPose.heading(), gx, gy);
        } else {
            motor.setPower(0);
            lastPower = 0;
            hasSlewedTarget = false;
            firstRun = true;
            integralSum = 0;
            filteredDerivative = 0;
        }
    }

    public double getCurrentAngleDeg() { return currentAngleDeg; }

    public double getAimX() { return aimX; }
    public double getAimY() { return aimY; }

    public double getTargetAngleDeg() { return targetAngleDeg; }
    public double getLastTargetDeg() { return lastTargetDeg; }
    public double getErrorDeg() { return targetAngleDeg - currentAngleDeg; }
    public double getPower() { return lastPower; }
    public double getTurretX() { return turretX; }
    public double getTurretY() { return turretY; }
    public double getFilteredTxDeg() { return filteredTxDeg; }
    public boolean hasVisionTarget() { return hasFilteredTx; }
}