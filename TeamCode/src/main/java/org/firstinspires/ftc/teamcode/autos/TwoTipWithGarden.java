package org.firstinspires.ftc.teamcode.autos;

import com.pedropathing.api.Paths;
import com.pedropathing.api.PoseFactory;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.qualcomm.hardware.lynx.LynxModule;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.VoltageSensor;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.teamcode.config.RobotConstants;
import org.firstinspires.ftc.teamcode.pedro.Constants;

import java.util.List;

/**
 * Two-tip park auto as a plain state machine (no Ivy commands, no Scheduler).
 * The transfer (lt / rt) is ALWAYS on at full power from start() until stop().
 * Firing = open the gate while the shooter is at speed; closing the gate stops the shot.
 */
@Autonomous
public class TwoTipWithGarden extends OpMode {


    // ---------------------------------------------------------------- tuning
    // A path that never "finishes" can't freeze the routine: each drive state has a timeout.
    private static final double PATH1_TIMEOUT_MS = 3000;
    private static final double PATH2_TIMEOUT_MS = 4000;
    private static final double PATH3_TIMEOUT_MS = 4000;
    private static final double PATH4_TIMEOUT_MS = 3000;
    private static final double PATH5_TIMEOUT_MS = 3500;

    private static final double PATH1_END_WAIT_MS = 2000;   // pause after path 1 (intake keeps picking up)
    private static final double PATH3_END_WAIT_MS = 1500;   // pause after path 3
    private static final double PATH5_END_WAIT_MS = 2500;   // pause after path 5
    private static final double FLOWER_UP_DELAY_MS = 1000;  // flower goes up this long after path 2 / 4 starts

    private static final double SHOT1_VEL = 2170, SHOT2_VEL = 2170, SHOT3_VEL = 2220;
    private static final double GATE_OPEN_MS = 1000;        // how long the gate stays open per shot
    private static final double TRANSFER_POWER = 1.0;       // always on

    private static final double PATH2_SPIN = 2200;
    private static final double PATH3_SPIN = 2100;
    private static final double PATH4_SPIN = 2150;

    // Flower servo positions
    private static final double LFLWR_DOWN = 0.2;
    private static final double RFLWR_DOWN = 0.2;
    private static final double FLWR_UP = 0.7;

    // Shooter PIDF (same values as the old ivyCommands / HybridShooterTuner)
    private static final double KP = 0.006;
    private static final double KF = 1.0;
    private static final double TICKS_PER_REV = 28;

    // ---------------------------------------------------------------- hardware
    private Follower follower;
    private DcMotorEx shooter;          // needs getVelocity()
    private DcMotor lt, rt;             // plain DcMotor: power only
    private Servo gate, rflwr, lflwr;
    private VoltageSensor voltageSensor;

    // ---------------------------------------------------------------- state
    private enum State {
        SHOT1,
        P1_DRIVE, P1_WAIT,
        P2_DRIVE, SHOT2,
        P3_DRIVE, P3_WAIT,
        P4_DRIVE, SHOT3,
        P5_DRIVE, P5_WAIT,
        P6_DRIVE,
        SHOT4,
        P7_DRIVE,
        DONE
    }

    private State state = State.SHOT1;
    private final ElapsedTime stateTimer = new ElapsedTime();
    private int shotPhase = 0;            // 0 = spinning up, 1 = gate open
    private boolean flowerIsUp = false;

    // ---------------------------------------------------------------- poses / paths
    private final PoseFactory poseFactory = PoseFactory.degrees();

    private final Pose start = poseFactory.of(57.1508, 10.2003, 270);
    private final Pose point1 = poseFactory.of(13.2, 48, 180);
    private final Pose point1Control1 = poseFactory.of(34.85, 52.44, 0);
    private final Pose point2 = poseFactory.of(61.2595, 131, 90);
    private final Pose point2Control1 = poseFactory.of(11.386, 77.5861, 0);
    private final Pose point3 = poseFactory.of(48.5, 128, 90);
    private final Pose point3Control1 = poseFactory.of(53.9184, 110.9817, 0);
    private final Pose point4 = poseFactory.of(61.0061, 131, 90);
    private final Pose point4Control1 = poseFactory.of(53.5816, 111.3048, 0);
    private final Pose point5 = poseFactory.of(6.4389, 9.8074, 270);
    private final Pose point5Control1 = poseFactory.of(0, 82.5565, 0);
    private final Pose point5Control2 = poseFactory.of(32.14, 21.4, 0);
    private final Pose point6Start = poseFactory.of(6.4389, 9.8074, 270);
    private final Pose point6 = poseFactory.of(57.9813, 131.019, 90);
    private final Pose point6Control1 = poseFactory.of(32.14, 21.4, 0);
    private final Pose point6Control2 = poseFactory.of(0, 79, 0);
    private final Pose point7 = poseFactory.of(15.9109, 97.7682, 36.4181);
    public Path path1() { return Paths.curve(start, point1Control1, point1).linear(start, point1); }
    public Path path2() { return Paths.curve(point1, point2Control1, point2).linear(point1, point2); }
    public Path path3() { return Paths.curve(point2, point3Control1, point3).linear(point2, point3); }
    public Path path4() { return Paths.curve(point3, point4Control1, point4).linear(point3, point4); }
    public Path path5() {
        return Paths.curve(point4, point5Control1, point5Control2, point5).linear(point4, point5);
    }

    public Path path6() {
        return Paths.curve(point6Start, point6Control1, point6Control2, point6).linear(point6Start, point6);
    }

    public Path path7() {
        return Paths.line(point6, point7).reverseTangent();
    }

    // ================================================================ lifecycle

    @Override
    public void init() {
        List<LynxModule> allHubs = hardwareMap.getAll(LynxModule.class);
        for (LynxModule hub : allHubs) {
            hub.setBulkCachingMode(LynxModule.BulkCachingMode.AUTO);
        }
        follower = Constants.create(hardwareMap);
        follower.setPose(start);
        follower.update();

        shooter = hardwareMap.get(DcMotorEx.class, RobotConstants.SHOOTER_NAME);
        shooter.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        shooter.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);   // PIDF/bang-bang run in software

        lt = hardwareMap.get(DcMotor.class, RobotConstants.TRANSFER_L_NAME);
        rt = hardwareMap.get(DcMotor.class, RobotConstants.TRANSFER_R_NAME);
        lt.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        rt.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        lt.setDirection(DcMotorSimple.Direction.REVERSE);
        rt.setDirection(DcMotorSimple.Direction.FORWARD);

        gate = hardwareMap.get(Servo.class, "block");
        rflwr = hardwareMap.get(Servo.class, "rflwr");
        lflwr = hardwareMap.get(Servo.class, "lflwr");
        rflwr.setDirection(Servo.Direction.REVERSE);
        lflwr.setDirection(Servo.Direction.FORWARD);

        voltageSensor = hardwareMap.voltageSensor.iterator().next();

        gate.setPosition(RobotConstants.GATE_REST_POS);   // start with the gate closed
    }

    @Override
    public void start() {
        goTo(State.SHOT1);
    }

    @Override
    public void loop() {
        follower.update();

        // Transfer is always on: re-applied every loop, nothing else ever writes it.
        lt.setPower(TRANSFER_POWER);
        rt.setPower(TRANSFER_POWER);

        switch (state) {

            // ---------------- shot 1, from the start position
            case SHOT1:
                if (runShot(SHOT1_VEL)) goTo(State.P1_DRIVE);
                break;

            // ---------------- path 1: flower down (shooter off, as in the old routine)
            case P1_DRIVE:
                if (driveDone(PATH1_TIMEOUT_MS)) goTo(State.P1_WAIT);
                break;

            case P1_WAIT:
                if (stateTimer.milliseconds() >= PATH1_END_WAIT_MS) goTo(State.P2_DRIVE);
                break;

            // ---------------- path 2: shooter spun up, flower up after 1 s
            case P2_DRIVE:
                holdShooter(PATH2_SPIN);
                maybeFlowerUp();
                if (driveDone(PATH2_TIMEOUT_MS)) goTo(State.SHOT2);
                break;

            case SHOT2:
                if (runShot(SHOT2_VEL)) goTo(State.P3_DRIVE);
                break;

            // ---------------- path 3: flower down, shooter held at 2100
            case P3_DRIVE:
                holdShooter(PATH3_SPIN);
                if (driveDone(PATH3_TIMEOUT_MS)) goTo(State.P3_WAIT);
                break;

            case P3_WAIT:
                holdShooter(PATH3_SPIN);
                if (stateTimer.milliseconds() >= PATH3_END_WAIT_MS) goTo(State.P4_DRIVE);
                break;

            // ---------------- path 4: shooter held at 2150, flower up after 1 s
            case P4_DRIVE:
                holdShooter(PATH4_SPIN);
                setFlowerUp();
                if (driveDone(PATH4_TIMEOUT_MS)) goTo(State.SHOT3);
                break;

            case SHOT3:
                if (runShot(SHOT3_VEL)) goTo(State.P5_DRIVE);
                break;

            // ---------------- path 5, then a 2 s pause at its end
            case P5_DRIVE:
                if (driveDone(PATH5_TIMEOUT_MS)) goTo(State.P5_WAIT);
                break;

            case P5_WAIT:
                if (stateTimer.milliseconds() >= PATH5_END_WAIT_MS) goTo(State.P6_DRIVE);
                break;

            // ---------------- path 6, then a shot, then path 7
            case P6_DRIVE:
                if (driveDone(PATH5_TIMEOUT_MS)) goTo(State.SHOT4);
                break;

            case SHOT4:
                if (runShot(SHOT3_VEL)) goTo(State.P7_DRIVE);
                break;

            case P7_DRIVE:
                if (driveDone(PATH5_TIMEOUT_MS)) goTo(State.DONE);
                break;

            case DONE:
                shooter.setPower(0);
                break;
        }

        telemetry.addData("state", state);
        telemetry.addData("shot phase", shotPhase);
        telemetry.addData("at path end", follower.atParametricEnd());
        telemetry.addData("shooter vel", shooter.getVelocity());
        telemetry.addData("lt power", lt.getPower());
        telemetry.addData("rt power", rt.getPower());
        telemetry.addData("gate pos", gate.getPosition());
        telemetry.update();
    }

    @Override
    public void stop() {
        shooter.setPower(0);
        lt.setPower(0);
        rt.setPower(0);
    }

    // ================================================================ state machine core

    /** Enter a state: reset its timer and do its one-time setup (start a path, move servos...). */
    private void goTo(State next) {
        state = next;
        stateTimer.reset();
        shotPhase = 0;

        switch (next) {
            case P1_DRIVE:
                setFlowerDown();
                follower.follow(path1());
                break;

            case P2_DRIVE:
                flowerIsUp = false;
                follower.follow(path2());
                break;

            case P3_DRIVE:
                setFlowerDown();
                follower.follow(path3());
                break;

            case P4_DRIVE:
                maybeFlowerUp();
                flowerIsUp = true;
                follower.follow(path4());
                break;

            case P5_DRIVE:
                follower.follow(path5());
                break;

            case P6_DRIVE:
                follower.follow(path6());
                break;

            case P7_DRIVE:
                follower.follow(path7());
                break;

            default:
                break; // shot / wait states need no one-time setup

        }
    }

    /** True when the current path is finished, or the state has been running longer than timeoutMs. */
    private boolean driveDone(double timeoutMs) {
        // The 150 ms guard stops the previous path's "at end" flag from ending this state early.
        boolean atEnd = stateTimer.milliseconds() > 150 && follower.atParametricEnd();
        return atEnd || stateTimer.milliseconds() >= timeoutMs;
    }

    /**
     * One shot: PIDF spin-up until at speed (or the spin-up timeout), then open the gate for
     * GATE_OPEN_MS while bang-bang keeps the wheel at speed. The transfer is already running.
     * Returns true on the loop it finishes.
     */
    private boolean runShot(double velocity) {
        if (shotPhase == 0) {
            holdShooter(velocity);
            if (atSpeed(velocity) || stateTimer.milliseconds() >= RobotConstants.BANG_SPINUP_TIMEOUT_MS) {
                shotPhase = 1;
                stateTimer.reset();
            }
            return false;
        }

        // gate open: re-applied every loop
        gate.setPosition(RobotConstants.GATE_FIRE_POS);
        shooter.setPower(bangBang(velocity));

        if (stateTimer.milliseconds() >= GATE_OPEN_MS) {
            gate.setPosition(RobotConstants.GATE_REST_POS);
            shooter.setPower(0);
            return true;
        }
        return false;
    }

    // ================================================================ mechanisms

    private void setFlowerDown() {
        lflwr.setPosition(LFLWR_DOWN);
        rflwr.setPosition(RFLWR_DOWN);
        flowerIsUp = false;
    }

    private void setFlowerUp() {
        lflwr.setPosition(FLWR_UP);
        rflwr.setPosition(FLWR_UP);
    }

    private void maybeFlowerUp() {
        if (!flowerIsUp && stateTimer.milliseconds() >= FLOWER_UP_DELAY_MS) {
            lflwr.setPosition(FLWR_UP);
            rflwr.setPosition(FLWR_UP);
            flowerIsUp = true;
        }
    }

    /** Holds the wheel at velocityTps with PIDF (kI = kD = 0, voltage compensated). */
    private void holdShooter(double velocityTps) {
        double targetRpm = velocityTps * 60.0 / TICKS_PER_REV;
        double currentRpm = shooter.getVelocity() * 60.0 / TICKS_PER_REV;
        double voltage = Math.max(voltageSensor.getVoltage(), 1.0);
        double ff = KF * (targetRpm / 5200.0);
        double output = (ff + KP * (targetRpm - currentRpm)) * (13.5 / voltage);
        shooter.setPower(Range.clip(output, -1, 1));
    }

    /** Full power while below target, off once there (used while the gate is open). */
    private double bangBang(double velocity) {
        return shooter.getVelocity() < velocity - RobotConstants.BANG_DEADBAND_TPS
                ? RobotConstants.BANG_POWER : 0;
    }

    private boolean atSpeed(double velocity) {
        return shooter.getVelocity() >= velocity - RobotConstants.BANG_DEADBAND_TPS;
    }
}