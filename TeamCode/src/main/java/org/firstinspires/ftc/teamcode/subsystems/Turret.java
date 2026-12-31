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

    // Turret state
    private double currentAngleDeg, targetAngleDeg;
    private double aimX, aimY;
    private double lastPower = 0;

    private boolean enabled = true;

    private PoseFuser fuser = null;

    private boolean manualTargetEnabled = false;
    private double manualTargetDeg = 0;

    private Alliance alliance = Alliance.BLUE;
    private boolean useHighCell = true;

    public enum Alliance { RED, BLUE }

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
        double x = Range.clip(blue ? 141.5 - p.x() : p.x(), 0, 141.5);
        double targetX, targetY;
        if (x < CELL_MID_MIN_X) {
            targetX = Range.scale(x, 0, CELL_MID_MIN_X, CELL_AIM_ALT_X, CELL_AIM_MID_X);
            targetY = Range.scale(x, 0, CELL_MID_MIN_X, CELL_AIM_ALT_Y, CELL_AIM_MID_Y);
        } else if (x <= CELL_MID_MAX_X) {
            targetX = CELL_AIM_MID_X;
            targetY = CELL_AIM_MID_Y;
        } else {
            targetX = Range.scale(x, CELL_MID_MAX_X, 141.5, CELL_AIM_MID_X, CELL_AIM_OTHER_ALT_X);
            targetY = Range.scale(x, CELL_MID_MAX_X, 141.5, CELL_AIM_MID_Y, CELL_AIM_OTHER_ALT_Y);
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
        omega = follower.velocity().omega - driveRate;

        update(p.x(), p.y(), p.heading(), targetX, targetY);
    }

    public void update(double robotX, double robotY, double robotHeadingRad,
                       double goalX, double goalY) {
        double ticksPerDeg = (TurretConfig.TPR * TurretConfig.GEAR_RATIO) / 360.0;
        currentAngleDeg = TurretConfig.ENCODER_SIGN * motor.getCurrentPosition() / ticksPerDeg;

        if (fuser != null) {
            Pose f = fuser.update(new Pose(robotX, robotY, robotHeadingRad), currentAngleDeg);
            robotX = f.x();
            robotY = f.y();
        }
        double cos = Math.cos(robotHeadingRad), sin = Math.sin(robotHeadingRad);
        double turretX = robotX + TurretConfig.MOUNT_OFFSET_X * cos - TurretConfig.MOUNT_OFFSET_Y * sin;
        double turretY = robotY + TurretConfig.MOUNT_OFFSET_X * sin + TurretConfig.MOUNT_OFFSET_Y * cos;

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

        lastPower = pidf(targetAngleDeg - currentAngleDeg);

        double ff = TurretConfig.kOmega * omega;
        boolean atLimit = (ff > 0 && currentAngleDeg >= maxDeg) || (ff < 0 && currentAngleDeg <= minDeg);
        if (enabled && !manualTargetEnabled && !atLimit) lastPower += ff;

        motor.setPower(lastPower);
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
    public void disable() { enabled = false; }

    public void setManualTarget(double deg) { manualTargetEnabled = true; manualTargetDeg = deg; }

    /** Optional Limelight fusion. Safe if ll is null: vision just stays off. */
    private void initVision(Limelight3A ll, int pipeline) {
        if (ll == null) { fuser = null; return; }
        ll.pipelineSwitch(pipeline);
        ll.start();
        fuser = new PoseFuser(ll);
    }

    public double getCurrentAngleDeg() { return currentAngleDeg; }

    public double getAimX() { return aimX; }
    public double getAimY() { return aimY; }

    public double getTargetAngleDeg() { return targetAngleDeg; }
    public double getErrorDeg() { return targetAngleDeg - currentAngleDeg; }
    public double getPower() { return lastPower; }
}