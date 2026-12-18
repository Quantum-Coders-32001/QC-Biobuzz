package org.firstinspires.ftc.teamcode.teleop;

import static org.firstinspires.ftc.teamcode.config.RobotConstants.*;
import static org.firstinspires.ftc.teamcode.subsystems.TurretConfig.TOF_SEC;

import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.pedropathing.math.Velocity;
import com.qualcomm.hardware.lynx.LynxModule;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.VoltageSensor;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.subsystems.Turret;
import org.firstinspires.ftc.teamcode.subsystems.looptimes;
import org.firstinspires.ftc.teamcode.subsystems.robot;

import java.util.List;


public class sotmTeleop extends robot {


    private looptimes loopTimer;
    public static double startX = 0, startY = 0, startHeadingDeg = 0;
    public static double goalX = 57.6, goalY = 71.5;

    // fields:
    private Follower follower;
    private boolean aimOn = true;

    private boolean sotmOn = false;

    public static double velocityStepTps = 15;







    private static final double TICKS_PER_REV = 28;
    private static final double SHOOTER_P = 0.006;
    private static final double SHOOTER_I = 0;
    private static final double SHOOTER_D = 0;
    private static final double SHOOTER_F = 1;
    private static final double SHOOTER_MAX_RPM = 5200;
    private static final double SHOOTER_TUNED_VOLTAGE = 13.0; // battery voltage the gains were tuned at
    private static final double SHOOTER_MOTOR_THRESHOLD = 0.005;

    private static final double START_TARGET_TPS = 2155;

    private PIDController shooterPid;
    private double lastShooterPower = Double.NaN;

    // Shooter velocity read once per loop (ticks/sec)
    private double shooterVelTps = 0;

    // Battery voltage is read from the hub only every 500 ms (not covered by bulk caching)
    private final ElapsedTime voltageTimer = new ElapsedTime();
    private double cachedVoltage = 13.0;

    // Telemetry is only sent every 100 ms so it doesn't slow the loop
    private final ElapsedTime telemetryTimer = new ElapsedTime();

    // Adjustable target velocity (ticks/sec), starts at 2400
    private double targetVelocity = START_TARGET_TPS;


    // gate sequence state
    private final ElapsedTime gateTimer = new ElapsedTime();

    // Flower toggle state
    private boolean flowerDown = false;


    @Override
    public void init() {
        initBot(AUTO);
        loopTimer = new looptimes(telemetry);
        follower = Constants.create(hardwareMap);
        follower.setPose(new Pose(startX, startY, Math.toRadians(startHeadingDeg)));
        shooterPid = new PIDController(SHOOTER_P, SHOOTER_I, SHOOTER_D, SHOOTER_F, true);
    }
    @Override

    public void start() {
        voltageTimer.reset();
        telemetryTimer.reset();
    }
    @Override

    public void loop() {
        loopTimer.update();
        updateTurret();
        updateTargetVelocity();
        updategate();
        updateFlower();
        mecDrive();
        updateTransfer();
        updateFlywheel();
        pushTelemetry();
    }
    @Override
    public void stop() {
        stopAll();
    }

    private void updateTargetVelocity() {
        if (gamepad2.dpadUpWasPressed()) {
            targetVelocity += velocityStepTps;
        }
        if (gamepad2.dpadDownWasPressed()) {
            targetVelocity -= velocityStepTps;
        }
        if (targetVelocity < 0) targetVelocity = 0;
    }

    // flower
    private void updateFlower() {
        if (gamepad1.aWasPressed()) {
            flowerDown = !flowerDown;
            setFlower(flowerDown);
        }
    }

    private void setFlower(boolean down) {
        if (down) {
            rflwr.setPosition(rflwr_down);
            lflwr.setPosition(lflwr_down);
        } else {
            rflwr.setPosition(rflwr_up);
            lflwr.setPosition(lflwr_up);
        }
    }


    // gate

    private void updategate() {
        if (gamepad2.right_bumper) {
            gate.setPosition(gateOpenPos);
        }
        else {
            gate.setPosition(gateClosedPos);
        }

    }

    // transfer/intake
    private void updateTransfer() {
        double power;
        if (gamepad2.a) {
            power = 1;
        } else if (gamepad2.x) {
            power = -0.5;
        } else {
            power = 0.0;
        }
        transferL.setPower(power);
        transferR.setPower(power);
    }

    // turret
    private void updateTurret() {
        follower.update();

        if (gamepad2.yWasPressed()) aimOn = !aimOn;
        if (gamepad2.xWasPressed()) sotmOn = !sotmOn;      // pick any free button

        if (aimOn) turret.enable(); else turret.disable();

        Pose cp = follower.pose();
        double gx = goalX, gy = goalY;
        if (sotmOn) {
            Velocity v = follower.velocity();               // world-frame, same units as your pose
            gx -= v.vx * TOF_SEC;
            gy -= v.vy * TOF_SEC;
        }
        turret.update(cp.x(), cp.y(), cp.heading(), gx, gy);
    }

    // flywheel

    private void updateFlywheel() {
        shooterVelTps = shooter.getVelocity();

        if (voltageTimer.milliseconds() > 500) {
            cachedVoltage = voltageSensor.getVoltage();
            voltageTimer.reset();
        }

        double targetRPM = targetVelocity * 60.0 / TICKS_PER_REV;
        double currentRPM = shooterVelTps * 60.0 / TICKS_PER_REV;

        if (targetRPM <= 0) {
            setShooterPowerCached(0);
            return;
        }

        double power;
        if (!gamepad2.a) {
            power = shooterPid.update(targetRPM, currentRPM, cachedVoltage);
        } else {
            power = shooterVelTps < targetVelocity - BANG_DEADBAND_TPS ? BANG_POWER : 0;
        }
        setShooterPowerCached(power);
    }

    /** Only writes the motor when the power changed by more than the threshold. */
    private void setShooterPowerCached(double power) {
        if (Double.isNaN(lastShooterPower)
                || Math.abs(power - lastShooterPower) > SHOOTER_MOTOR_THRESHOLD) {
            shooter.setPower(power);
            lastShooterPower = power;
        }
    }

    // misc
    private void pushTelemetry() {
        if (telemetryTimer.milliseconds() < 100) return;
        telemetryTimer.reset();
        double v = shooterVelTps;
        telemetry.addData("target velocity", "%.0f", targetVelocity);
        telemetry.addData("vel", v);
        loopTimer.show(telemetry);
        telemetry.update();
    }

    private void stopAll() {
        if (fl != null) { fl.setPower(0); fr.setPower(0); bl.setPower(0); br.setPower(0); }
        if (shooter != null) shooter.setPower(0);
        if (transferL != null) { transferL.setPower(0); transferR.setPower(0); }
        if (gate != null) gate.setPosition(gateClosedPos);
    }

    /** PIDController with the 5200 max RPM and 13V tuned voltage pulled out into constants. */
    private static class PIDController {
        private double kP, kI, kD, kF, integral, lastError, lastTime;
        private boolean isVelocity;
        private double deadband = 0.15;
        private double ffRampRange = 5.0; // Angle range over which kF is linearly ramped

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

            // --- DEADBAND LOGIC ---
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
                ff = kF * (target / SHOOTER_MAX_RPM);
            } else {
                double ffScale = Math.min(absError / ffRampRange, 1.0);
                ff = Math.signum(error) * kF * ffScale;
            }

            double voltageComp = SHOOTER_TUNED_VOLTAGE / Math.max(voltage, 1.0);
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