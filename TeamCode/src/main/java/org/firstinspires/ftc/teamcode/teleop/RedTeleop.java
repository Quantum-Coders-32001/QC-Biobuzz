package org.firstinspires.ftc.teamcode.teleop;

import static org.firstinspires.ftc.teamcode.config.RobotConstants.*;
import static org.firstinspires.ftc.teamcode.subsystems.TurretConfig.CELL_AIM_ALT_X;
import static org.firstinspires.ftc.teamcode.subsystems.TurretConfig.CELL_AIM_ALT_Y;
import static org.firstinspires.ftc.teamcode.subsystems.TurretConfig.CELL_AIM_OTHER_ALT_X;
import static org.firstinspires.ftc.teamcode.subsystems.TurretConfig.CELL_AIM_OTHER_ALT_Y;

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
import org.firstinspires.ftc.teamcode.subsystems.looptimes;
import org.firstinspires.ftc.teamcode.subsystems.robot;

import java.util.List;


@TeleOp(name = "Red Teleop", group = "teleop")
public class RedTeleop extends robot {
    private looptimes loopTimer;
    public static double startX = 28.361274458963166, startY = 9.144650849457541, startHeadingDeg = 90;
    public static double goalX = 57.6, goalY = 71.5;

    // fields:
    private Follower follower;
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
        initBot(AUTO);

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
        } else {
            rflwr.setPosition(rflwr_up);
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

        if (aimOn) turret.enable(); else turret.disable();

        Pose pose = follower.pose();
        double targetX;
        double targetY;
        if (pose.x() > 70.75) {
            targetX = CELL_AIM_OTHER_ALT_X;
            targetY = CELL_AIM_OTHER_ALT_Y;
        } else if (pose.x() < 34.75) {
            targetX = CELL_AIM_ALT_X;
            targetY = CELL_AIM_ALT_Y;
        } else {
            targetX = goalX;
            targetY = goalY;
        }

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
        telemetry.addData("target velocity", "%.0f", targetVelocity);
        telemetry.addData("turret error", "%.2f", turret.getErrorDeg());
        telemetry.addData("vel", v);
        telemetry.addData("Robot pos",follower.pose());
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