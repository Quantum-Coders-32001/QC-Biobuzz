package org.firstinspires.ftc.teamcode.subsystems;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;

/**
 * Odometry-based turret aiming. No dependencies beyond the FTC SDK.
 *
 * Usage (every loop):
 *   turret.update(pose.getX(), pose.getY(), pose.getHeading(), goalX, goalY);
 *
 * Pose units: any consistent length unit (Pedro uses inches); heading in radians.
 * To lead a moving target, pass a shifted goal (goal - velocity * timeOfFlight).
 */
public class Turret {

    private final DcMotorEx motor;

    // PIDF state
    private double integralSum = 0;
    private double lastError = 0;
    private boolean firstRun = true;
    private long lastNanos = System.nanoTime();

    // Turret state
    private double currentAngleDeg, targetAngleDeg;
    private double turretX, turretY;
    private double lastTargetDeg = Double.NaN;
    private double lastPower = 0;

    private boolean enabled = true;
    private boolean manualTargetEnabled = false;
    private double manualTargetDeg = 0;
    private boolean do360Motion = true;

    private double voltage = TurretConfig.TUNED_VOLTAGE;

    public void setVoltage(double v) { voltage = v; }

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

        double angleToGoal = Math.atan2(goalY - turretY, goalX - turretX);
        double robotRelative = -angleToGoal + robotHeadingRad;
        targetAngleDeg = Math.toDegrees(robotRelative - Math.toRadians(TurretConfig.ROTATION_OFFSET));

        if (!enabled) targetAngleDeg = -TurretConfig.ROTATION_OFFSET;
        if (manualTargetEnabled) targetAngleDeg = manualTargetDeg;

        targetAngleDeg = ((targetAngleDeg % 360) + 360) % 360;

        if (do360Motion) {
            if (!Double.isNaN(lastTargetDeg)) {
                double jump = targetAngleDeg - lastTargetDeg;
                if (jump > 360 - TurretConfig.SEAM_HYSTERESIS) targetAngleDeg = 0;
                else if (jump < -(360 - TurretConfig.SEAM_HYSTERESIS)) targetAngleDeg = 360;
            }
        } else {
            targetAngleDeg = Math.max(270, Math.min(360, targetAngleDeg));
        }
        lastTargetDeg = targetAngleDeg;

        lastPower = pidf(targetAngleDeg - currentAngleDeg);
        motor.setPower(lastPower);
    }

    private double pidf(double error) {
        long now = System.nanoTime();
        double dt = (now - lastNanos) / 1e9;
        lastNanos = now;

        double staticFF = Math.signum(error) * TurretConfig.kF;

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


    public double getCurrentAngleDeg() { return currentAngleDeg; }
    public double getTargetAngleDeg() { return targetAngleDeg; }
    public double getErrorDeg() { return targetAngleDeg - currentAngleDeg; }
    public double getPower() { return lastPower; }
    public double getTurretX() { return turretX; }
    public double getTurretY() { return turretY; }
}