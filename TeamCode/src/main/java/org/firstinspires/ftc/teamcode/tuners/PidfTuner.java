package org.firstinspires.ftc.teamcode.tuners;

import static org.firstinspires.ftc.teamcode.config.RobotConstants.*;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;

/**
 * The simple PIDF tuner. Spin the flywheel at one speed, edit the gains live, watch the error.
 *
 * <p>Pure PIDF: the motor's built-in velocity controller (RUN_USING_ENCODER + setVelocity) holds
 * the target. No bang-bang, no software power loop.
 *
 * <p>Gains can be changed with the gamepad (works with no dashboard) or on the dashboard Configure
 * tab under {@link PidfTunerGains}.
 *
 * <p>Controls (gamepad1):
 * <ul>
 *   <li>dpad up/down = target +/-50 tps</li>
 *   <li>dpad left/right = select gain (kP, kI, kD, kF)</li>
 *   <li>right bumper / left bumper = selected gain + / - one step</li>
 *   <li>A (hold) = lt + rt forward at 1.0, X (hold) = lt + rt reverse at 1.0</li>
 *   <li>B = stop the flywheel</li>
 * </ul>
 *
 * <p>Tune kF first (kP = 0) until vel is near the target, then kP until it gets there fast
 * without overshooting. kI/kD stay 0.
 *
 * <p>The ball path is {@code lt} + {@code rt}; the {@code roll} motor (the team's "notshooter") runs
 * at a constant 0.4 and is never a button here either. Do not wire it into A/X.
 *
 * <p>Gains are in the motor controller's units (repo example: kP 200, kI 0, kD 0, kF 12.1).
 *
 * <p>UNVERIFIED: no robot yet (AGENTS.md section 0.8). This is a bench tool - strap the flywheels.
 */
@Disabled
@TeleOp(name = "PIDF Tuner", group = "tuners")
public class PidfTuner extends LinearOpMode {

    /** Live gains. Editable from the gamepad or the dashboard. */
    @Config
    public static class PidfTunerGains {
        public static double kP = 200;
        public static double kI = 0;
        public static double kD = 0;
        public static double kF = 12.1;
        /** Setpoint in ticks/sec. 0 = wheels stopped, which is why it is the default. */
        public static double targetTps = DEFAULT_LAUNCH_VEL_TPS;
    }

    private static final double TARGET_STEP_TPS = 50.0;
    private static final String[] GAIN_NAMES = {"kP", "kI", "kD", "kF"};
    private static final double[] GAIN_STEPS = {5.0, 0.1, 0.1, 0.1};

    private DcMotorEx shooter;
    private DcMotorEx notshooter;
    private DcMotor transferL, transferR; // "lt" / "rt" - the ball path, driven by A/X

    private double usedP, usedI, usedD, usedF;
    private int selected = 0;

    @Override
    public void runOpMode() {
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());

        shooter = hardwareMap.get(DcMotorEx.class, "fly");
        shooter.setDirection(DcMotorSimple.Direction.REVERSE);
        shooter.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        notshooter = hardwareMap.get(DcMotorEx.class, "roll");
        transferL = hardwareMap.get(DcMotor.class, "lt");
        transferR = hardwareMap.get(DcMotor.class, "rt");
        applyGains();
        notshooter.setPower(0.4);
        transferL.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        transferR.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        transferR.setDirection(DcMotorSimple.Direction.REVERSE);
        telemetry.addLine("dpad up/down = target, dpad left/right = pick gain, "
                + "bumpers = gain -/+, A = feed, X = reverse, B = stop flywheel.");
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

            if (up && !lastUp) PidfTunerGains.targetTps += TARGET_STEP_TPS;
            if (down && !lastDown) PidfTunerGains.targetTps = Math.max(0, PidfTunerGains.targetTps - TARGET_STEP_TPS);
            if (right && !lastRight) selected = (selected + 1) % GAIN_NAMES.length;
            if (left && !lastLeft) selected = (selected + GAIN_NAMES.length - 1) % GAIN_NAMES.length;
            if (rb && !lastRB) adjustSelected(GAIN_STEPS[selected]);
            if (lb && !lastLB) adjustSelected(-GAIN_STEPS[selected]);
            lastUp = up;
            lastDown = down;
            lastLeft = left;
            lastRight = right;
            lastLB = lb;
            lastRB = rb;

            if (gainsChanged()) applyGains();

            updateTransfer();

            double target = gamepad1.b ? 0.0 : PidfTunerGains.targetTps;
            if (target > 0) {
                shooter.setVelocity(target);
            } else {
                stopWheels();
            }

            pushTelemetry(target);
            sleep(20);
        }
        stopAll();
    }

    private void adjustSelected(double delta) {
        switch (selected) {
            case 0: PidfTunerGains.kP = Math.max(0, PidfTunerGains.kP + delta); break;
            case 1: PidfTunerGains.kI = Math.max(0, PidfTunerGains.kI + delta); break;
            case 2: PidfTunerGains.kD = Math.max(0, PidfTunerGains.kD + delta); break;
            default: PidfTunerGains.kF = Math.max(0, PidfTunerGains.kF + delta); break;
        }
    }

    /** A / X drive {@code lt} and {@code rt} and nothing else, exactly like the match teleop. */
    private void updateTransfer() {
        double power = gamepad1.a ? TRANSFER_POWER
                : gamepad1.x ? -TRANSFER_POWER
                : 0.0;
        transferL.setPower(-power);
        transferR.setPower(-power);
    }

    private void pushTelemetry(double target) {
        double v = shooter.getVelocity();
        telemetry.addData("target tps", "%.0f", target);
        telemetry.addData("vel", v);                 // graph vel against target tps
        telemetry.addData("err", target - v);
        telemetry.addData("selected gain", GAIN_NAMES[selected]);
        telemetry.addData("kP", "%.3f", PidfTunerGains.kP);
        telemetry.addData("kI", "%.3f", PidfTunerGains.kI);
        telemetry.addData("kD", "%.3f", PidfTunerGains.kD);
        telemetry.addData("kF", "%.3f", PidfTunerGains.kF);
        telemetry.addData("Transfer (lt/rt)", gamepad1.a ? "IN 1.0"
                : gamepad1.x ? "REV -1.0" : "0");
        telemetry.addData("Roller", String.format("%.2f", ROLL_POWER));
        if (PidfTunerGains.targetTps <= 0) {
            telemetry.addLine("targetTps is 0 - press dpad up or set it on the dashboard.");
        }
        telemetry.update();
    }

    private boolean gainsChanged() {
        return PidfTunerGains.kP != usedP || PidfTunerGains.kI != usedI || PidfTunerGains.kD != usedD || PidfTunerGains.kF != usedF;
    }

    /** Pushes the current gains into the motor's built-in velocity PIDF. */
    private void applyGains() {
        usedP = PidfTunerGains.kP;
        usedI = PidfTunerGains.kI;
        usedD = PidfTunerGains.kD;
        usedF = PidfTunerGains.kF;
        shooter.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER,
                new PIDFCoefficients(usedP, usedI, usedD, usedF));
    }

    private void stopWheels() {
        if (shooter != null) shooter.setPower(0);
    }

    /** End of run: every motor this OpMode touched, including the ball path and the roller. */
    private void stopAll() {
        stopWheels();
        if (transferL != null) { transferL.setPower(0); transferR.setPower(0); }
        if (notshooter != null) notshooter.setPower(0);
    }
}