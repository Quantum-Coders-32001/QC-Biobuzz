package org.firstinspires.ftc.teamcode.teleop;

import static org.firstinspires.ftc.teamcode.config.RobotConstants.*;
import static org.firstinspires.ftc.teamcode.subsystems.TurretConfig.CELL_AIM_ALT_X;
import static org.firstinspires.ftc.teamcode.subsystems.TurretConfig.CELL_AIM_ALT_Y;
import static org.firstinspires.ftc.teamcode.subsystems.TurretConfig.CELL_AIM_OTHER_ALT_X;
import static org.firstinspires.ftc.teamcode.subsystems.TurretConfig.CELL_AIM_OTHER_ALT_Y;
import static org.firstinspires.ftc.teamcode.subsystems.TurretConfig.sotmOn;

import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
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
import org.firstinspires.ftc.teamcode.subsystems.TurretConfig;
import org.firstinspires.ftc.teamcode.subsystems.looptimes;
import org.firstinspires.ftc.teamcode.subsystems.robot;

import java.util.List;


@TeleOp(name = "Red Teleop", group = "teleop")
public class RedTeleop extends robot {
    private looptimes loopTimer;


    public static double startX = 8.75, startY = 5.5, startHeadingDeg = 180;
    public static double goalX = 57.6, goalY = 71.5;

    // fields:
    private Follower follower;
    Pose pose;

    private boolean aimOn = true;


    public static double velocityStepTps = 15;







    private static final double kS = 1.1349, kV = 0.004, kP = 0.0006, kShot = 0.055;
    private static final double BRAKE_THRESHOLD = 100;
    private static final double MAX_BRAKE = 0.3;
    private static final double POWER_DEADBAND = 0.002;

    private static final double START_TARGET_TPS = 2155;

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
        initBot(MANUAL);

        loopTimer = new looptimes(telemetry);
        follower = Constants.create(hardwareMap);
        follower.setPose(new Pose(startX, startY, Math.toRadians(startHeadingDeg)));
        turret.initVision(ll, PIPELINE_RED);
        turret.setVisionEnabled(true);
        if (turret.getFuser() != null) {
            turret.getFuser().setAllowedTagRange(30, 37);
        }
    }
    @Override

    public void start() {
        voltageTimer.reset();
        telemetryTimer.reset();
    }
    @Override
    public void loop() {
        bulkManual();
        follower.update();
        pose = follower.pose();

        loopTimer.update();
        updateTurret();
        updateFlower();
        mecDrive();

        shooterSubsystem.update(pose, turret);
        updateTransfer();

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
        } else {
            rflwr.setPosition(rflwr_up);
        }
    }


    // gate



    // transfer/intake
    private void updateTransfer() {
        if (gamepad1.right_bumper) {
            gate.setPosition(gateOpenPos);
            transferR.setPower(1);
            transferL.setPower(1);
        }
        if (gamepad1.a) {
            transferL.setPower(1);
            transferR.setPower(0.4);
        }
        else {
            transferR.setPower(0);
            transferL.setPower(0);
            gate.setPosition(gateClosedPos);
        }
    }

    // turret
    private void updateTurret() {
        if (gamepad1.yWasPressed()) aimOn = !aimOn;

        if (aimOn) turret.enable(); else turret.disable();

        double targetX;
        double targetY;
        double x = Range.clip(pose.x(), 34.75, 70.75);
        if (x < 52.75) {
            targetX = Range.scale(x, 34.75, 52.75, CELL_AIM_ALT_X, goalX);
            targetY = Range.scale(x, 34.75, 52.75, CELL_AIM_ALT_Y, goalY);
        } else {
            targetX = Range.scale(x, 52.75, 70.75, goalX, CELL_AIM_OTHER_ALT_X);
            targetY = Range.scale(x, 52.75, 70.75, goalY, CELL_AIM_OTHER_ALT_Y);
        }
        if (gamepad1.dpadUpWasPressed()) sotmOn = !sotmOn;

        if (sotmOn) {
            // shift the aim point against the robot's motion
            targetX = targetX - follower.velocity().vx * TurretConfig.TOF_SEC;
            targetY = targetY - follower.velocity().vy * TurretConfig.TOF_SEC;

            // flywheel speed for the distance to that point
            double d = Math.hypot(targetX - pose.x(), targetY - pose.y());
            targetVelocity = 0.12 * d * d + 8.5 * d + 1500;
        }
        // how fast the turret must turn because the robot is driving past the aim point
        double dx = targetX - pose.x();
        double dy = targetY - pose.y();
        double driveRate = (dy * follower.velocity().vx - dx * follower.velocity().vy)
                / Math.max(dx * dx + dy * dy, 100);   // 100 avoids dividing by near zero

        turret.setOmega(follower.velocity().omega - driveRate);
        turret.update(pose.x(), pose.y(), pose.heading(), targetX, targetY);
    }

    // flywheel

    private void updateFlywheel() {
        shooterVelTps = shooter.getVelocity();

        if (voltageTimer.milliseconds() > 500) {
            cachedVoltage = Math.max(voltageSensor.getVoltage(), 6.0);
            voltageTimer.reset();
        }

        if (targetVelocity <= 0) {
            setShooterPowerCached(0);
            return;
        }

        double error = targetVelocity - shooterVelTps;
        double ff = (kS + kV * targetVelocity) / cachedVoltage;
        double power = ff + kP * error;
        if (gamepad2.right_bumper) {
            power += kShot;
        }
        double minPower = (error < -BRAKE_THRESHOLD) ? -MAX_BRAKE : 0.0;
        power = Range.clip(power, minPower, 1.0);
        setShooterPowerCached(power);
    }

    /** Only writes the motor when the power changed by more than the threshold. */
    private void setShooterPowerCached(double power) {
        boolean zeroChange = !Double.isNaN(lastShooterPower) && ((power == 0) != (lastShooterPower == 0));
        if (Double.isNaN(lastShooterPower)
                || zeroChange
                || Math.abs(power - lastShooterPower) > POWER_DEADBAND) {
            shooter.setPower(power);
            lastShooterPower = power;
        }
    }

    // misc
    private void pushTelemetry() {
        if (telemetryTimer.milliseconds() < 100) return;
        telemetryTimer.reset();
        double v = shooterVelTps;
        telemetry.addData("target velocity", "%.0f", shooterSubsystem.velocity);
        telemetry.addData("turret error", "%.2f", turret.getErrorDeg());
        telemetry.addData("vel", v);
        telemetry.addData("Robot pos",follower.pose());
        telemetry.addData(".", sotmOn);
        loopTimer.show(telemetry);
        telemetry.update();
    }

    private void stopAll() {
        if (fl != null) { fl.setPower(0); fr.setPower(0); bl.setPower(0); br.setPower(0); }
        if (shooter != null) shooter.setPower(0);
        if (transferL != null) { transferL.setPower(0); transferR.setPower(0); }
        if (gate != null) gate.setPosition(gateClosedPos);
    }
}