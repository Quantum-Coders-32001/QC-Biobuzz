package org.firstinspires.ftc.teamcode.teleop;

import static org.firstinspires.ftc.teamcode.config.RobotConstants.*;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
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

import com.pedropathing.api.PoseFactory;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;

import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.subsystems.looptimes;

import java.util.List;

/**
 * Shooter teleop (two gamepads).
 *
 * <p>Gamepad 1 (driver): left stick = drive, right stick X = turn (robot-centric mecanum).
 * A (press) = toggle the flower: first press drops it, next press pulls it back up, and so on.
 *
 * <p>Gamepad 2 (operator):
 * Dpad up = target velocity +25 TPS, dpad down = target velocity -25 TPS.
 * A (hold) = lt + rt feed at transferPower (1.0). B (hold) = lt + rt reverse at -transferPower.
 * Right bumper (press) = launch: blocker opens for blockerOpenSeconds, then returns to its closed position.
 *
 * <p>lt + rt are off unless A or B on gamepad 2 is held. The roller always runs at ROLL_POWER.
 *
 * <p>Flywheel control: the motor runs RUN_WITHOUT_ENCODER with FLOAT zero-power. Same hybrid as
 * ivyCommands / HybridShooterTuner: software PIDF (feedforward + P, voltage compensated to the
 * 13V the gains were tuned at) while NOT feeding, and bang-bang (full power below target, off
 * once there) while feeding (GP2 A held or the blocker open). Speeds are converted from
 * ticks/sec to RPM for the PIDF.
 */
public abstract class AutoAimTeleOpBase extends LinearOpMode {
    /** True for the red teleop, false for blue. Cell targets are defined for blue and mirrored for red. */
    protected abstract boolean isRed();

    private looptimes loopTimer;

    @Config("Shooter TeleOp")
    public static class G {
        public static double transferPower = 1.0;        // lt + rt while GP2 A (feed) or B (reverse) is held

        // Dpad velocity adjustment step
        public static double velocityStepTps = 15;

        // Blocker gate
        public static double blockerClosedPos = 0.55;
        public static double blockerOpenPos = 0.8;
        public static double blockerOpenSeconds = 2.0;

        // ---- Auto aim (GP1 right bumper held) ----
        public static double aimKP = 1.8;            // turn power per radian of error
        public static double aimKD = 0.12;           // damping on angular velocity
        public static double aimMaxTurn = 0.8;
        public static double aimDeadbandDeg = 1.5;
        public static double aimOffsetDeg = 180;     // shooter on the BACK of the robot (0 = front)

        // Cell switch line (Pedro y). Crossing it flips the target cell.
        public static double cellSwitchY = 71.5;
        public static double cellSwitchHyst = 2;

        // Hive cell aim points, Pedro inches (measured). "High/Low Y" = which cell, by its y.
        public static double blueCellHighYX = 84, blueCellHighYY = 78.28;
        public static double blueCellLowYX = 84, blueCellLowYY = 64.79;
        public static double redCellHighYX = 57.6, redCellHighYY = 78.28;
        public static double redCellLowYX = 57.6, redCellLowYY = 64.79;

        // Starting pose for testing: exact Pedro field pose (inches, degrees), same for red and blue.
        // Editable in Dashboard during INIT.
        public static double startX = 57.15, startY = 10.2, startDeg = 270;
    }

    // Drivetrain hardware names. Change these to match your configuration.
    private static final String FL_NAME = "fl";
    private static final String FR_NAME = "fr";
    private static final String BL_NAME = "bl";
    private static final String BR_NAME = "br";

    // Not in RobotConstants (it only has GATE_NAME = "gate"), so this one stays here.
    public static final String BLOCKER_NAME = "block";

    // Flower servos (same names and positions as ivyCommands dropFlower / pullUpFlower)
    private static final String RFLWR_NAME = "rflwr";
    private static final String LFLWR_NAME = "lflwr";
    private static final double RFLWR_DROP_POS = 0.2;
    private static final double LFLWR_DROP_POS = 0.2;
    private static final double RFLWR_UP_POS = 0.7;
    private static final double LFLWR_UP_POS = 0.7;

    // Hybrid shooter numbers (same values as ivyCommands / HybridShooterTuner).
    // TICKS_PER_REV converts this robot's ticks/sec into RPM for the PIDF.
    private static final double TICKS_PER_REV = 28;
    private static final double SHOOTER_P = 0.006;
    private static final double SHOOTER_I = 0;
    private static final double SHOOTER_D = 0;
    private static final double SHOOTER_F = 1;
    private static final double SHOOTER_MAX_RPM = 5200;
    private static final double SHOOTER_TUNED_VOLTAGE = 13.0; // battery voltage the gains were tuned at
    private static final double SHOOTER_MOTOR_THRESHOLD = 0.005;

    // Starting flywheel target in ticks/sec (the autos still use BANG_TARGET_TPS from RobotConstants).
    private static final double START_TARGET_TPS = 2155;

    private DcMotor fl, fr, bl, br;
    private DcMotorEx shooter;
    private DcMotor transferL, transferR;
    private Servo blocker;
    private Servo rflwr, lflwr;
    private VoltageSensor voltageSensor;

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
    private boolean prevGp2DpadUp = false;
    private boolean prevGp2DpadDown = false;

    // Blocker sequence state
    private final ElapsedTime blockerTimer = new ElapsedTime();
    private boolean blockerSequenceActive = false;
    private boolean prevGp2RightBumper = false;

    // Flower toggle state
    private boolean flowerDown = false;
    private boolean prevGp1A = false;

    // Auto aim state
    private Follower follower;           // used for pose only; never call manual()/follow()
    private boolean highCell = true;     // true = aim at the high-y cell
    private int lastSide = 0;            // +1 above switch line, -1 below, 0 = unknown

    @Override
    public void runOpMode() {
        // Create before the motor setup below in case the Follower's drivetrain touches the motors.
        follower = Constants.create(hardwareMap);

        telemetry =new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());
        loopTimer = new looptimes(telemetry);
        fl = hardwareMap.dcMotor.get(FL_NAME);
        bl = hardwareMap.dcMotor.get(BL_NAME);
        fr = hardwareMap.dcMotor.get(FR_NAME);
        br = hardwareMap.dcMotor.get(BR_NAME);
        // Directions kept as before: left FORWARD, right REVERSE
        fl.setDirection(DcMotorSimple.Direction.FORWARD);
        bl.setDirection(DcMotorSimple.Direction.FORWARD);
        fr.setDirection(DcMotorSimple.Direction.REVERSE);
        br.setDirection(DcMotorSimple.Direction.REVERSE);
        // Brake when the sticks are released
        fl.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        fr.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        bl.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        br.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

        shooter = hardwareMap.get(DcMotorEx.class, SHOOTER_NAME);
        // Same motor setup as DecodePublicRelease Shooter: power-driven, floats when off.
        shooter.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        shooter.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        shooterPid = new PIDController(SHOOTER_P, SHOOTER_I, SHOOTER_D, SHOOTER_F, true);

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
        rflwr.setDirection(Servo.Direction.REVERSE);

        voltageSensor = hardwareMap.voltageSensor.iterator().next();
        cachedVoltage = voltageSensor.getVoltage();

        telemetry.addLine("GP1: sticks = drive, A = flower drop/pull up. "
                + "GP2: dpad up/down = velocity +/-25, A = feed, B = reverse, RB = launch.");
        telemetry.update();
        List<LynxModule> allHubs = hardwareMap.getAll(LynxModule.class);

        for (LynxModule hub : allHubs) {
            hub.setBulkCachingMode(LynxModule.BulkCachingMode.AUTO);
        }
        // INIT loop: keep re-applying the start pose so Dashboard edits take effect before PLAY.
        while (!isStarted() && !isStopRequested()) {
            Pose s = PoseFactory.degrees().of(G.startX, G.startY, G.startDeg);
            follower.setPose(s);
            follower.update();
            telemetry.addData("start pose", "%.1f, %.1f, %.0f deg",
                    s.x(), s.y(), Math.toDegrees(s.heading()));
            telemetry.update();
        }

        if (isStopRequested()) {
            stopAll();
            return;
        }

        voltageTimer.reset();
        telemetryTimer.reset();

        while (!isStopRequested()) {
            loopTimer.update();
            follower.update();
            updateTargetVelocity();
            updateBlocker();
            updateFlower();
            updateDrive();
            updateTransfer();
            updateFlywheel();

            pushTelemetry();
        }
        stopAll();
    }

    // ------------------------------------------------------- target velocity
    /** GP2 dpad up (rising edge) = +velocityStepTps, dpad down (rising edge) = -velocityStepTps. */
    private void updateTargetVelocity() {
        boolean up = gamepad2.dpad_up;
        boolean down = gamepad2.dpad_down;

        if (up && !prevGp2DpadUp) {
            targetVelocity += G.velocityStepTps;
        }
        if (down && !prevGp2DpadDown) {
            targetVelocity -= G.velocityStepTps;
        }
        if (targetVelocity < 0) targetVelocity = 0;

        prevGp2DpadUp = up;
        prevGp2DpadDown = down;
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
        double y = -gamepad1.left_stick_y * 1.2; // Remember, Y stick value is reversed; counteract imperfect forward motion
        double x = gamepad1.left_stick_x * 1.1; // Counteract imperfect strafing
        double rx = gamepad1.right_bumper ? aimTurn(gamepad1.right_stick_x) : gamepad1.right_stick_x;

        // Denominator is the largest motor power (absolute value) or 1
        // This ensures all the powers maintain the same ratio,
        // but only if at least one is out of the range [-1, 1]
        double denominator = Math.max(Math.abs(y) + Math.abs(x) + Math.abs(rx), 1);
        // Left side strafe sign flipped vs the example: the left front/back motors are swapped
        // on this robot, so strafing was spinning the left wheels the wrong way.
        double frontLeftPower = (y - x + rx) / denominator;
        double backLeftPower = (y + x + rx) / denominator;
        double frontRightPower = (y - x - rx) / denominator;
        double backRightPower = (y + x - rx) / denominator;

        fl.setPower(frontLeftPower);
        bl.setPower(backLeftPower);
        fr.setPower(frontRightPower);
        br.setPower(backRightPower);
    }

    // ---------------------------------------------------------------- auto aim
    /**
     * Turn power that points the robot front at the current hive cell. Positive rx turns clockwise
     * on this chassis, Pedro heading is CCW-positive, so P is -kP*err and damping is +kD*omega.
     * Returns {@code fallback} (the driver's stick) if the cell coordinates are NaN.
     */
    private double aimTurn(double fallback) {
        Pose p = follower.pose();

        // Flip target cell only when the robot crosses the switch line.
        double y = p.y();
        int side = y > G.cellSwitchY + G.cellSwitchHyst ? 1
                : y < G.cellSwitchY - G.cellSwitchHyst ? -1 : lastSide;
        if (lastSide != 0 && side != lastSide) highCell = (side == 1);
        lastSide = side;

        double tx, ty;
        if (isRed()) {
            tx = highCell ? G.redCellHighYX : G.redCellLowYX;
            ty = highCell ? G.redCellHighYY : G.redCellLowYY;
        } else {
            tx = highCell ? G.blueCellHighYX : G.blueCellLowYX;
            ty = highCell ? G.blueCellHighYY : G.blueCellLowYY;
        }
        if (Double.isNaN(tx) || Double.isNaN(ty)) return fallback;

        double err = Math.atan2(ty - p.y(), tx - p.x())
                + Math.toRadians(G.aimOffsetDeg) - p.heading();
        err = Math.atan2(Math.sin(err), Math.cos(err)); // wrap to [-pi, pi]

        if (Math.abs(err) < Math.toRadians(G.aimDeadbandDeg)) return 0;

        double omega = follower.velocity().omega; // rad/s, CCW+
        return Range.clip(-G.aimKP * err + G.aimKD * omega, -G.aimMaxTurn, G.aimMaxTurn);
    }

    // ---------------------------------------------------------------- blocker
    /**
     * GP2 right bumper (rising edge) launches: opens the blocker for blockerOpenSeconds, then closes it.
     * Pressing again while the sequence is running is ignored.
     */
    private void updateBlocker() {
        boolean rb = gamepad2.right_bumper;
        if (rb) {
            blocker.setPosition(G.blockerOpenPos);
        }
        else {
            blocker.setPosition(G.blockerClosedPos);
        }

    }

    // --------------------------------------------------------------- transfer
    /**
     * GP2 A (hold) feeds lt + rt at transferPower (feeding direction is negative motor power,
     * since rt is reversed through its motor direction). GP2 B (hold) runs them the opposite way
     * at the same power. Neither held = off.
     * The roller runs at ROLL_POWER from the first loop after Play, never during INIT.
     */
    private void updateTransfer() {
        double power;
        if (gamepad2.a) {
            power = -1;
        } else if (gamepad2.x) {
            power = 0.5;
        } else {
            power = 0.0;
        }


        transferL.setPower(power);
        transferR.setPower(power);
    }

    // -------------------------------------------------------------- flywheel
    /**
     * Hybrid, same as ivyCommands / HybridShooterTuner:
     * not feeding -> PIDF (feedforward + P, voltage compensated), in RPM converted from ticks/sec;
     * feeding (GP2 A held or blocker open) -> bang-bang: BANG_POWER while below target minus
     * BANG_DEADBAND_TPS, off once there.
     */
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

        boolean feeding = gamepad2.a || blockerSequenceActive;

        double power;
        if (!feeding) {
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

    // ---------------------------------------------------------------- helpers
    private void pushTelemetry() {
        if (telemetryTimer.milliseconds() < 100) return;
        telemetryTimer.reset();
        double v = shooterVelTps;
        telemetry.addData("target velocity", "%.0f", targetVelocity);
        telemetry.addData("vel", v);
        Pose pp = follower.pose();
        telemetry.addData("pose", "%.1f, %.1f, %.0f deg", pp.x(), pp.y(), Math.toDegrees(pp.heading()));
        telemetry.addData("aim cell", highCell ? "high-y" : "low-y");
        loopTimer.show(telemetry);
        telemetry.update();
    }

    private void stopAll() {
        if (fl != null) { fl.setPower(0); fr.setPower(0); bl.setPower(0); br.setPower(0); }
        if (shooter != null) shooter.setPower(0);
        if (transferL != null) { transferL.setPower(0); transferR.setPower(0); }
        if (blocker != null) blocker.setPosition(G.blockerClosedPos);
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