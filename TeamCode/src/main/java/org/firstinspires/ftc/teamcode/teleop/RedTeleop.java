package org.firstinspires.ftc.teamcode.teleop;

import static org.firstinspires.ftc.teamcode.config.RobotConstants.*;

import com.acmerobotics.dashboard.config.Config;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.subsystems.TurretConfig;
import org.firstinspires.ftc.teamcode.subsystems.looptimes;
import org.firstinspires.ftc.teamcode.subsystems.robot;

@Config
@TeleOp(name = "Red Teleop", group = "teleop")
public class RedTeleop extends robot {

    private looptimes loopTimer;
    private Follower follower;

    public static double startX = 8.75;
    public static double startY = 5.5;
    public static double startHeadingDeg = 180;

    // Relocalize target pose on left trigger press
    public static double relocX = 5.5;
    public static double relocY = 132.75;
    public static double relocHeadingDeg = 90.0;
    private static final double TRIGGER_THRESHOLD = 0.2;
    private boolean leftTriggerWasPressed = false;

    // velocity = SLOPE * distance + INTERCEPT, fitted from distanceShooterTuner points
    public static double SLOPE = 7.75588;
    public static double INTERCEPT = 1618.00366 ;

    private boolean aimOn = true;

    private double distanceToGoal = 0;
    private double targetVelocity = 0;

    private final ElapsedTime telemetryTimer = new ElapsedTime();

    @Override
    public void init() {
        initBot(AUTO);

        loopTimer = new looptimes(telemetry);

        follower = Constants.create(hardwareMap);
        follower.setPose(new Pose(startX, startY, Math.toRadians(startHeadingDeg)));

        turret.initVision(ll, PIPELINE_RED);
        turret.setVisionEnabled(true);
    }

    @Override
    public void start() {
        telemetryTimer.reset();
        leftTriggerWasPressed = false;
    }

    @Override
    public void loop() {
        loopTimer.update();

        updateRelocalize();
        follower.update();
        turret.selectRedSide(follower.pose().y());

        updateGate();       // before the flywheel, which checks the gate
        updateFlywheel();   // before the turret, because update() resets the turret motor
        updateTurret();

        mecDrive();
        updateTransfer();

        pushTelemetry();
    }

    @Override
    public void stop() {
        fl.setPower(0);
        fr.setPower(0);
        bl.setPower(0);
        br.setPower(0);
        shooter.setPower(0);
        transferL.setPower(0);
        transferR.setPower(0);
        gate.setPosition(gateClosedPos);
    }

    // ---------------- gamepad 1 (sticks drive via mecDrive, right bumper gates + boosts transfer) ----------------
    private void updateRelocalize() {
        boolean pressed = gamepad1.left_trigger > TRIGGER_THRESHOLD;
        if (pressed && !leftTriggerWasPressed) {
            follower.setPose(new Pose(relocX, relocY, Math.toRadians(relocHeadingDeg)));
        }
        leftTriggerWasPressed = pressed;
    }

    private void updateGate() {
        gate.setPosition(gamepad1.right_bumper ? gateClosedPos : gateOpenPos);
    }

    private void updateTransfer() {
        if (gamepad1.right_bumper) {
            transferL.setPower(1.0);
            transferR.setPower(1.0);
        } else {
            transferL.setPower(1.0);
            transferR.setPower(0.5);
        }
    }

    // ---------------- shooter and turret ----------------
    private void updateFlywheel() {
        Pose p = follower.pose();
        double h = p.heading();

        // distance from the turret, same as the tuner
        double tx = p.x() + TurretConfig.MOUNT_OFFSET_X * Math.cos(h) - TurretConfig.MOUNT_OFFSET_Y * Math.sin(h);
        double ty = p.y() + TurretConfig.MOUNT_OFFSET_X * Math.sin(h) + TurretConfig.MOUNT_OFFSET_Y * Math.cos(h);

        distanceToGoal = Math.hypot(turret.getAimX() - tx, turret.getAimY() - ty);
        targetVelocity = SLOPE * distanceToGoal + INTERCEPT;      // regression

        setVelocity(targetVelocity);                            // from robot
        update();                                               // from robot
    }

    private void updateTurret() {
        if (gamepad1.yWasPressed()) {
            aimOn = !aimOn;
        }

        if (aimOn) turret.enable();
        else turret.disable();

        Pose p = follower.pose();
        turret.update(p.x(), p.y(), p.heading(), turret.getAimX(), turret.getAimY());
    }

    // ---------------- telemetry ----------------
    private void pushTelemetry() {
        if (telemetryTimer.milliseconds() < 100) {
            return;
        }
        telemetryTimer.reset();

        telemetry.addData("Aim", "(%.2f, %.2f)", turret.getAimX(), turret.getAimY());
        telemetry.addData("Distance", "%.1f in", distanceToGoal);
        telemetry.addData("Target Velocity", "%.0f", targetVelocity);
        telemetry.addData("Actual Velocity", "%.0f", getShooterVelocity());
        telemetry.addData("Ready", isReady());
        telemetry.addData("Turret Error", "%.2f deg", turret.getErrorDeg());
        telemetry.addData("Vision On", turret.isVisionEnabled());
        telemetry.addData("Robot Position", follower.pose());
        telemetry.addData("Battery Voltage", "%.2f V", voltageSensor.getVoltage());

        loopTimer.show(telemetry);
        telemetry.update();
    }
}