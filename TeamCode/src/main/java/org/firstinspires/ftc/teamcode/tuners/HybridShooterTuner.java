
package org.firstinspires.ftc.teamcode.tuners;

import static org.firstinspires.ftc.teamcode.config.RobotConstants.*;
import static org.firstinspires.ftc.teamcode.teleop.BlueShooterTeleOp.BLOCKER_NAME;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.VoltageSensor;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.teamcode.teleop.BlueShooterTeleOp;

@TeleOp(name = "Hybrid Shooter Tuner", group = "tuners")
public class HybridShooterTuner extends LinearOpMode {

    @Config
    public static class HybridTunerGains {
        public static double kP = 0.006;
        public static double kF = 1;
        public static double deadbandRpm = 15;
        public static double targetTps = DEFAULT_LAUNCH_VEL_TPS;
    }

    private static final double TICKS_PER_REV = 28;
    private static final double BANG_VELOCITY = 1;
    private static final double SHOOTER_MOTOR_THRESHOLD = 0.005;
    private static final double TARGET_STEP_TPS = 25;

    private static final String[] NAMES = {"kP", "kF", "deadband RPM"};
    private static final double[] STEPS = {0.0005, 0.05, 1.0};

    private boolean shooterEnabled = true;
    private boolean lastB = false;

    private DcMotorEx shooter;
    private DcMotorEx notshooter;
    private DcMotor transferL, transferR;
    private VoltageSensor voltageSensor;

    private PIDController pid;
    private double usedP, usedF;
    private double lastShooterPower = Double.NaN;
    private int selected = 0;

    private Servo blocker;

    @Override
    public void runOpMode() {
        blocker = hardwareMap.get(Servo.class, BLOCKER_NAME);

        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());

        shooter = hardwareMap.get(DcMotorEx.class, "fly");
        shooter.setDirection(DcMotorSimple.Direction.REVERSE);
        shooter.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        shooter.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);

        notshooter = hardwareMap.get(DcMotorEx.class, "roll");
        transferL = hardwareMap.get(DcMotor.class, "lt");
        transferR = hardwareMap.get(DcMotor.class, "rt");

        voltageSensor = hardwareMap.voltageSensor.iterator().next();

        rebuildPid();

        transferL.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        transferR.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        transferR.setDirection(DcMotorSimple.Direction.REVERSE);

        telemetry.addLine("dpad up/down = target, dpad left/right = pick value, bumpers = -/+, A = feed + relay, X = reverse, B = toggle shooter and roll.");
        telemetry.update();

        waitForStart();

        if (isStopRequested()) {
            stopAll();
            return;
        }

        boolean lastUp = false, lastDown = false, lastLeft = false, lastRight = false;
        boolean lastLB = false, lastRB = false;

        while (!isStopRequested()) {
            boolean up = gamepad1.dpad_up, down = gamepad1.dpad_down;
            boolean left = gamepad1.dpad_left, right = gamepad1.dpad_right;
            boolean lb = gamepad1.left_bumper, rb = gamepad1.right_bumper;

            if (up && !lastUp) HybridTunerGains.targetTps += TARGET_STEP_TPS;

            if (down && !lastDown) {
                HybridTunerGains.targetTps = Math.max(0, HybridTunerGains.targetTps - TARGET_STEP_TPS);
            }

            if (right && !lastRight) selected = (selected + 1) % NAMES.length;
            if (left && !lastLeft) selected = (selected + NAMES.length - 1) % NAMES.length;
            if (rb && !lastRB) adjustSelected(STEPS[selected]);
            if (lb && !lastLB) adjustSelected(-STEPS[selected]);

            lastUp = up;
            lastDown = down;
            lastLeft = left;
            lastRight = right;
            lastLB = lb;
            lastRB = rb;

            if (gamepad1.b && !lastB) {
                shooterEnabled = !shooterEnabled;
            }
            lastB = gamepad1.b;

            if (HybridTunerGains.kP != usedP || HybridTunerGains.kF != usedF) {
                rebuildPid();
            }

            updateTransfer();
            gate();

            double targetTps = shooterEnabled ? HybridTunerGains.targetTps : 0.0;

            notshooter.setPower(shooterEnabled ? 0.4 : 0.0);

            boolean feeding = gamepad1.a;
            double targetRPM = targetTps * 60.0 / TICKS_PER_REV;
            double currentRPM = shooter.getVelocity() * 60.0 / TICKS_PER_REV;
            double voltage = voltageSensor.getVoltage();

            String mode;
            double power;

            if (targetRPM <= 0) {
                mode = "OFF";
                power = 0;
                setShooterPowerCached(0);
            } else if (!feeding) {
                mode = "PID";
                power = pid.update(targetRPM, currentRPM, voltage);
                setShooterPowerCached(power);
            } else {
                mode = "RELAY";
                power = currentRPM < targetRPM - HybridTunerGains.deadbandRpm ? BANG_VELOCITY : 0;
                setShooterPowerCached(power);
            }

            pushTelemetry(targetTps, targetRPM, currentRPM, voltage, mode, power);
            sleep(20);
        }

        stopAll();
    }

    private void adjustSelected(double delta) {
        switch (selected) {
            case 0:
                HybridTunerGains.kP = Math.max(0, HybridTunerGains.kP + delta);
                break;
            case 1:
                HybridTunerGains.kF = Math.max(0, HybridTunerGains.kF + delta);
                break;
            default:
                HybridTunerGains.deadbandRpm = Math.max(0, HybridTunerGains.deadbandRpm + delta);
                break;
        }
    }

    private void updateTransfer() {
        double power = gamepad1.a ? TRANSFER_POWER : 0.0;
        transferL.setPower(-power);
        transferR.setPower(-power);
    }

    private void gate() {
        if (gamepad1.x) {
            blocker.setPosition(0.75);
        } else {
            blocker.setPosition(0.55);
        }
    }

    private void pushTelemetry(double targetTps, double targetRPM, double currentRPM,
                               double voltage, String mode, double power) {
        double v = shooter.getVelocity();

        telemetry.addData("mode", mode);
        telemetry.addData("shooter enabled", shooterEnabled);
        telemetry.addData("target tps", "%.0f", targetTps);
        telemetry.addData("vel tps", v);
        telemetry.addData("err tps", targetTps - v);
        telemetry.addData("target RPM", "%.0f", targetRPM);
        telemetry.addData("current RPM", "%.0f", currentRPM);
        telemetry.addData("power", "%.3f", power);
        telemetry.addData("voltage", "%.2f", voltage);
        telemetry.addData("selected", NAMES[selected]);
        telemetry.addData("kP", "%.4f", HybridTunerGains.kP);
        telemetry.addData("kF", "%.3f", HybridTunerGains.kF);
        telemetry.addData("deadband RPM", "%.1f", HybridTunerGains.deadbandRpm);
        telemetry.addData("Transfer (lt/rt)", gamepad1.a ? "IN 1.0" : gamepad1.x ? "REV -1.0" : "0");

        if (HybridTunerGains.targetTps <= 0) {
            telemetry.addLine("targetTps is 0 - press dpad up or set it on the dashboard.");
        }

        telemetry.update();
    }

    private void rebuildPid() {
        usedP = HybridTunerGains.kP;
        usedF = HybridTunerGains.kF;
        pid = new PIDController(usedP, 0, 0, usedF, true);
    }

    private void setShooterPowerCached(double power) {
        if (Double.isNaN(lastShooterPower)
                || Math.abs(power - lastShooterPower) > SHOOTER_MOTOR_THRESHOLD) {
            shooter.setPower(power);
            lastShooterPower = power;
        }
    }

    private void stopAll() {
        if (shooter != null) shooter.setPower(0);
        if (transferL != null) {
            transferL.setPower(0);
            transferR.setPower(0);
        }
        if (notshooter != null) notshooter.setPower(0);
    }

    private static class PIDController {
        private double kP, kI, kD, kF, integral, lastError, lastTime;
        private boolean isVelocity;
        private double deadband = 0.15;
        private double ffRampRange = 5.0;

        PIDController(double p, double i, double d, double f, boolean velocityMode) {
            kP = p;
            kI = i;
            kD = d;
            kF = f;
            lastTime = System.nanoTime() / 1e9;
            isVelocity = velocityMode;
            reset();
        }

        double update(double target, double current, double voltage) {
            double currentTime = System.nanoTime() / 1e9;
            double dt = currentTime - lastTime;

            if (dt <= 0) return 0;

            lastTime = currentTime;

            double error = target - current;
            double absError = Math.abs(error);

            if (!isVelocity && absError < deadband) {
                integral = 0;
                lastError = error;
                return 0;
            }

            if (kI != 0) {
                integral += error * dt;
                integral = Range.clip(integral, -1, 1);
            } else {
                integral = 0;
            }

            double derivative = (error - lastError) / dt;
            lastError = error;

            double ff = 0;

            if (isVelocity) {
                ff = kF * (target / 5200);
            } else {
                double ffScale = Math.min(absError / ffRampRange, 1.0);
                ff = Math.signum(error) * kF * ffScale;
            }

            double voltageComp = 12.0 / Math.max(voltage, 1.0);
            double output = (ff + (kP * error) + (kI * integral) + (kD * derivative)) * voltageComp;

            return Range.clip(output, -1, 1);
        }

        void reset() {
            lastTime = System.nanoTime() / 1e9;
            integral = 0;
            lastError = 0;
        }
    }
}
