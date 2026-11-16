package org.firstinspires.ftc.teamcode.teleop;

import static org.firstinspires.ftc.teamcode.config.RobotConstants.*;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.VoltageSensor;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.Range;

/**
 * Shooter teleop (single gamepad).
 *
 * <p>Gamepad 1 (driver): left stick = drive, right stick X = turn (robot-centric mecanum).
 * Right bumper (press) = blocker opens for blockerOpenSeconds, then returns to its closed position.
 * A (press) = toggle the flower: first press drops it, next press pulls it back up, and so on.
 * Dpad up = target velocity +25 TPS, dpad down = target velocity -25 TPS.
 *
 * <p>lt + rt always run at transferPower (1.0). The roller always runs at ROLL_POWER.
 *
 * <p>The flywheel is held by the motor controller's own velocity PIDF (RUN_USING_ENCODER +
 * setVelocity), not a bang-bang relay. The gains are LAUNCH_KP / LAUNCH_KI / LAUNCH_KD /
 * LAUNCH_KF in {@code RobotConstants}, and the starting target is BANG_TARGET_TPS, so the teleop
 * and the autos use one set of numbers.
 */
@TeleOp(name = "Blue TeleOp", group = "teleop")
public class BlueShooterTeleOp extends LinearOpMode {

    @Config("Shooter TeleOp")
    public static class G {
        public static double transferPower = 1.0;        // lt + rt, always on

        // Dpad velocity adjustment step
        public static double velocityStepTps = 25;

        // Blocker gate
        public static double blockerClosedPos = 0.55;
        public static double blockerOpenPos = 0.8;
        public static double blockerOpenSeconds = 2.0;
    }

    // Drivetrain hardware names. Change these to match your configuration.
    private static final String FL_NAME = "fl";
    private static final String FR_NAME = "fr";
    private static final String BL_NAME = "bl";
    private static final String BR_NAME = "br";

    private static final double STICK_DEADBAND = 0.05;

    // Not in RobotConstants (it only has GATE_NAME = "gate"), so this one stays here.
    public static final String BLOCKER_NAME = "block";

    // Flower servos (same names and positions as ivyCommands dropFlower / pullUpFlower)
    private static final String RFLWR_NAME = "rflwr";
    private static final String LFLWR_NAME = "lflwr";
    private static final double RFLWR_DROP_POS = 0.05;
    private static final double LFLWR_DROP_POS = 0.95;
    private static final double RFLWR_UP_POS = 0.95;
    private static final double LFLWR_UP_POS = 0.05;

    private DcMotor fl, fr, bl, br;
    private DcMotorEx shooter;
    private DcMotor roll;
    private DcMotor transferL, transferR;
    private Servo blocker;
    private Servo rflwr, lflwr;
    private VoltageSensor voltageSensor;

    // Adjustable target velocity (starts at the RobotConstants value)
    private double targetVelocity = BANG_TARGET_TPS;
    private boolean prevGp1DpadUp = false;
    private boolean prevGp1DpadDown = false;

    // Blocker sequence state
    private final ElapsedTime blockerTimer = new ElapsedTime();
    private boolean blockerSequenceActive = false;
    private boolean prevGp1RightBumper = false;

    // Flower toggle state
    private boolean flowerDown = false;
    private boolean prevGp1A = false;

    @Override
    public void runOpMode() {
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());

        fl = hardwareMap.get(DcMotor.class, FL_NAME);
        fr = hardwareMap.get(DcMotor.class, FR_NAME);
        bl = hardwareMap.get(DcMotor.class, BL_NAME);
        br = hardwareMap.get(DcMotor.class, BR_NAME);
        // Same directions as the repo's DrivetrainHardware: left FORWARD, right REVERSE
        fl.setDirection(DcMotorSimple.Direction.FORWARD);
        bl.setDirection(DcMotorSimple.Direction.FORWARD);
        fr.setDirection(DcMotorSimple.Direction.REVERSE);
        br.setDirection(DcMotorSimple.Direction.REVERSE);
        fl.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        fr.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        bl.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        br.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

        shooter = hardwareMap.get(DcMotorEx.class, SHOOTER_NAME);
        StaticShooterTeleOp.configureFlywheelMotor(shooter, false);
        shooter.setDirection(DcMotorSimple.Direction.REVERSE); // same as the tuner
        // Velocity PIDF runs on the motor controller, so the motor must be in RUN_USING_ENCODER.
        shooter.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        shooter.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER,
                new PIDFCoefficients(LAUNCH_KP, LAUNCH_KI, LAUNCH_KD, LAUNCH_KF));

        roll = hardwareMap.get(DcMotor.class, ROLL_NAME);
        transferL = hardwareMap.get(DcMotor.class, TRANSFER_L_NAME);
        transferR = hardwareMap.get(DcMotor.class, TRANSFER_R_NAME);
        transferL.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        transferR.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        transferL.setDirection(DcMotorSimple.Direction.FORWARD);
        transferR.setDirection(DcMotorSimple.Direction.REVERSE); // rt is reversed
        transferL.setPower(0);
        transferR.setPower(0);

        blocker = hardwareMap.get(Servo.class, BLOCKER_NAME);
        blocker.setPosition(G.blockerClosedPos);

        rflwr = hardwareMap.get(Servo.class, RFLWR_NAME);
        lflwr = hardwareMap.get(Servo.class, LFLWR_NAME);
        lflwr.setDirection(Servo.Direction.FORWARD);

        voltageSensor = hardwareMap.voltageSensor.iterator().next();

        telemetry.addLine("GP1: sticks = drive, RB = blocker open, "
                + "A = flower drop/pull up, dpad up/down = velocity +/-25.");
        telemetry.update();

        waitForStart();
        if (isStopRequested()) {
            stopAll();
            return;
        }

        while (!isStopRequested()) {
            updateTargetVelocity();
            updateBlocker();
            updateFlower();
            updateDrive();
            updateTransfer();
            updateFlywheel();

            pushTelemetry();
            sleep(20);
        }
        stopAll();
    }

    // ------------------------------------------------------- target velocity
    /** GP1 dpad up (rising edge) = +velocityStepTps, dpad down (rising edge) = -velocityStepTps. */
    private void updateTargetVelocity() {
        boolean up = gamepad1.dpad_up;
        boolean down = gamepad1.dpad_down;

        if (up && !prevGp1DpadUp) {
            targetVelocity += G.velocityStepTps;
        }
        if (down && !prevGp1DpadDown) {
            targetVelocity -= G.velocityStepTps;
        }
        if (targetVelocity < 0) targetVelocity = 0;

        prevGp1DpadUp = up;
        prevGp1DpadDown = down;
    }

    // ----------------------------------------------------------------- flower
    /** GP1 A (rising edge) toggles the flower: drop, then pull up on the next press, and so on. */
    private void updateFlower() {
        boolean a = gamepad1.a;
        if (a && !prevGp1A) {
            flowerDown = !flowerDown;
            if (flowerDown) {
                rflwr.setPosition(RFLWR_DROP_POS);
                lflwr.setPosition(LFLWR_DROP_POS);
            } else {
                rflwr.setPosition(RFLWR_UP_POS);
                lflwr.setPosition(LFLWR_UP_POS);
            }
        }
        prevGp1A = a;
    }

    // ------------------------------------------------------------------ drive
    /** Robot-centric mecanum. */
    private void updateDrive() {
        double rawY = -gamepad1.left_stick_y;
        double rawX = gamepad1.left_stick_x;
        double y = Math.abs(rawY) > STICK_DEADBAND ? rawY : 0;
        double x = Math.abs(rawX) > STICK_DEADBAND ? rawX : 0;
        double rx = gamepad1.right_stick_x;

        double frontLeftPower = y + x + rx;
        double frontRightPower = y - x - rx;
        double backLeftPower = y - x + rx;
        double backRightPower = y + x - rx;

        double maxPower = Math.max(1.0, Math.max(
                Math.abs(frontLeftPower),
                Math.max(Math.abs(frontRightPower),
                        Math.max(Math.abs(backLeftPower), Math.abs(backRightPower)))));

        fl.setPower(frontLeftPower / maxPower);
        fr.setPower(frontRightPower / maxPower);
        bl.setPower(backLeftPower / maxPower);
        br.setPower(backRightPower / maxPower);
    }

    // ---------------------------------------------------------------- blocker
    /**
     * GP1 right bumper (rising edge) opens the blocker for blockerOpenSeconds, then closes it.
     * Pressing again while the sequence is running is ignored.
     */
    private void updateBlocker() {
        boolean rb = gamepad1.right_bumper;
        if (rb && !prevGp1RightBumper && !blockerSequenceActive) {
            blockerSequenceActive = true;
            blockerTimer.reset();
        }
        prevGp1RightBumper = rb;

        if (blockerSequenceActive && blockerTimer.seconds() >= G.blockerOpenSeconds) {
            blockerSequenceActive = false;
        }

        blocker.setPosition(blockerSequenceActive ? G.blockerOpenPos : G.blockerClosedPos);
    }

    // --------------------------------------------------------------- transfer
    /**
     * lt + rt always run at transferPower (1.0). Feeding direction is negative motor power
     * (rt is reversed through its motor direction).
     * The roller runs at ROLL_POWER from the first loop after Play, never during INIT.
     */
    private void updateTransfer() {
        double power = -Range.clip(G.transferPower, 0.0, 1.0);
        transferL.setPower(power);
        transferR.setPower(power);
        roll.setPower(ROLL_POWER);
    }

    // -------------------------------------------------------------- flywheel
    /**
     * Always the motor controller's velocity PIDF (setVelocity).
     * The target starts at BANG_TARGET_TPS and is adjusted with GP1 dpad up/down.
     */
    private void updateFlywheel() {
        if (targetVelocity <= 0) {
            shooter.setPower(0);
        } else {
            shooter.setVelocity(targetVelocity);
        }
    }

    // ---------------------------------------------------------------- helpers
    private void pushTelemetry() {
        double v = shooter.getVelocity();
        telemetry.addData("target velocity", "%.0f", targetVelocity);
        telemetry.addData("vel", v);
        telemetry.addData("err", targetVelocity - v);
        telemetry.addData("voltage", "%.2f", voltageSensor.getVoltage());
        telemetry.addData("blocker active", blockerSequenceActive);
        telemetry.addData("blocker time left", "%.1f",
                blockerSequenceActive ? Math.max(0, G.blockerOpenSeconds - blockerTimer.seconds()) : 0.0);
        telemetry.update();
    }

    private void stopAll() {
        if (fl != null) { fl.setPower(0); fr.setPower(0); bl.setPower(0); br.setPower(0); }
        if (shooter != null) shooter.setPower(0);
        if (transferL != null) { transferL.setPower(0); transferR.setPower(0); }
        if (roll != null) roll.setPower(0);
        if (blocker != null) blocker.setPosition(G.blockerClosedPos);
    }
}