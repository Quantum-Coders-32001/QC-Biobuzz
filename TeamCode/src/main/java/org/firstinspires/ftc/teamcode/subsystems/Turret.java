package org.firstinspires.ftc.teamcode.subsystems;

import static org.firstinspires.ftc.teamcode.subsystems.TurretConfig.*;

import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.qualcomm.hardware.limelightvision.Limelight3A;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.teamcode.config.RobotConstants;


public class Turret {

    private final DcMotorEx motor;

    // PIDF state
    private double integralSum = 0;
    private double lastError = 0;
    private boolean firstRun = true;
    private long lastNanos = System.nanoTime();

    private double omega = 0;
    public void setOmega(double w) {
        omega = w;
    }

    // Turret state
    private double currentAngleDeg, targetAngleDeg;
    private double turretX, turretY;
    private double aimX, aimY;
    private double lastTargetDeg = Double.NaN;
    private double lastPower = 0;

    private boolean enabled = true;

    private PoseFuser fuser = null;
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


    public void setAlliance(Alliance a, Limelight3A ll) {
        alliance = a;
        initVision(ll, a == Alliance.RED ? RobotConstants.PIPELINE_RED : RobotConstants.PIPELINE_BLUE);
    }

    public void update(Follower follower) {
        Pose p = follower.pose();
        boolean blue = alliance == Alliance.BLUE;

        // do the math as if on red, then mirror for blue
        double x = Range.clip(blue ? 141.5 - p.x() : p.x(), 34.75, 70.75);
        double targetX, targetY;
        if (x < 52.75) {
            targetX = Range.scale(x, 34.75, 52.75, CELL_AIM_ALT_X, GOAL_X);
            targetY = Range.scale(x, 34.75, 52.75, CELL_AIM_ALT_Y, GOAL_Y);
        } else {
            targetX = Range.scale(x, 52.75, 70.75, GOAL_X, CELL_AIM_OTHER_ALT_X);
            targetY = Range.scale(x, 52.75, 70.75, GOAL_Y, CELL_AIM_OTHER_ALT_Y);
        }
        if (blue) targetX = 141.5 - targetX;

        // switch cells based on which half the robot is in
        if (p.y() > CELL_SWITCH_Y + CELL_HYST) useHighCell = true;
        else if (p.y() < CELL_SWITCH_Y - CELL_HYST) useHighCell = false;
        if (useHighCell) targetY = 141.5 - targetY;

        // shoot on the move
        if (sotmOn) {
            targetX -= follower.velocity().vx * TOF_SEC;
            targetY -= follower.velocity().vy * TOF_SEC;
        }

        // turning feed-forward
        double dx = targetX - p.x();
        double dy = targetY - p.y();
        double driveRate = (dy * follower.velocity().vx - dx * follower.velocity().vy)
                / Math.max(dx * dx + dy * dy, 100);
        setOmega(follower.velocity().omega - driveRate);

        update(p.x(), p.y(), p.heading(), targetX, targetY);
    }

    public void update(double robotX, double robotY, double robotHeadingRad,
                       double goalX, double goalY) {
        double ticksPerDeg = (TurretConfig.TPR * TurretConfig.GEAR_RATIO) / 360.0;
        currentAngleDeg = TurretConfig.ENCODER_SIGN * motor.getCurrentPosition() / ticksPerDeg;

        if (fuser != null && visionEnabled) {
            Pose f = fuser.update(new Pose(robotX, robotY, robotHeadingRad), currentAngleDeg);
            robotX = f.x();
            robotY = f.y();
        }
        double cos = Math.cos(robotHeadingRad), sin = Math.sin(robotHeadingRad);
        turretX = robotX + TurretConfig.MOUNT_OFFSET_X * cos - TurretConfig.MOUNT_OFFSET_Y * sin;
        turretY = robotY + TurretConfig.MOUNT_OFFSET_X * sin + TurretConfig.MOUNT_OFFSET_Y * cos;

        aimX = goalX;
        aimY = goalY;

        double angleToGoal = Math.atan2(goalY - turretY, goalX - turretX);
        double robotRelative = -angleToGoal + robotHeadingRad;
        targetAngleDeg = Math.toDegrees(robotRelative - Math.toRadians(TurretConfig.ROTATION_OFFSET));

        if (!enabled) targetAngleDeg = -TurretConfig.ROTATION_OFFSET;
        if (manualTargetEnabled) targetAngleDeg = manualTargetDeg;
        double minDeg = -TurretConfig.MAX_LEFT_DEG;
        double maxDeg =  TurretConfig.MAX_RIGHT_DEG;

        // wrap to [-180, 180)
        targetAngleDeg = ((targetAngleDeg + 180) % 360 + 360) % 360 - 180;

        // among equivalent angles, pick the one inside the limits that's closest to the turret
        double best = Double.NaN;
        for (double c : new double[]{targetAngleDeg, targetAngleDeg + 360, targetAngleDeg - 360}) {
            if (c < minDeg || c > maxDeg) continue;
            if (Double.isNaN(best) || Math.abs(c - currentAngleDeg) < Math.abs(best - currentAngleDeg)) best = c;
        }
        if (Double.isNaN(best)) best = Math.max(minDeg, Math.min(maxDeg, targetAngleDeg));
        targetAngleDeg = best;
        lastTargetDeg = targetAngleDeg;

        lastPower = pidf(targetAngleDeg - currentAngleDeg);

        double ff = TurretConfig.kOmega * omega;
        boolean atLimit = (ff > 0 && currentAngleDeg >= maxDeg) || (ff < 0 && currentAngleDeg <= minDeg);
        if (enabled && !manualTargetEnabled && !atLimit) lastPower += ff;

        motor.setPower(lastPower);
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
            return TurretConfig.kP * error + staticFF;
        }
        if (dt < 1e-6) dt = 1e-6;

        integralSum += error * dt;
        double derivative = (error - lastError) / dt;
        lastError = error;

        return TurretConfig.kP * error + TurretConfig.kI * integralSum
                + TurretConfig.kD * derivative + staticFF;
    }


    public void enable() { enabled = true; }

    /** Optional Limelight fusion. Safe if the Limelight isn't in the config: vision just stays off. */
    public void initVision(Limelight3A ll, int pipeline) {
        if (ll == null) { fuser = null; return; }
        ll.pipelineSwitch(pipeline);
        ll.start();                       // drop this line if you already start it in robot.java
        fuser = new PoseFuser(ll);
    }

    public void setVisionEnabled(boolean on) { visionEnabled = on; }
    public boolean isVisionEnabled() { return visionEnabled; }
    public PoseFuser getFuser() { return fuser; }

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
        integralSum = 0;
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
            else if (aimPose.y() < CELL_SWITCH_Y - CELL_HYST) useHighCell = false;

            double gx = alliance == Alliance.BLUE ? BLUE_CELL_X : RED_CELL_X;
            double gy = useHighCell ? CELL_HIGH_Y : CELL_LOW_Y;
            update(aimPose.x(), aimPose.y(), aimPose.heading(), gx, gy);
        } else {
            motor.setPower(0);
            lastPower = 0;
            firstRun = true;
            integralSum = 0;
        }
    }


    public double getCurrentAngleDeg() { return currentAngleDeg; }

    public double getAimX() { return aimX; }
    public double getAimY() { return aimY; }

    public double getTargetAngleDeg() { return targetAngleDeg; }
    public double getErrorDeg() { return targetAngleDeg - currentAngleDeg; }
    public double getPower() { return lastPower; }
    public double getTurretX() { return turretX; }
    public double getTurretY() { return turretY; }
}