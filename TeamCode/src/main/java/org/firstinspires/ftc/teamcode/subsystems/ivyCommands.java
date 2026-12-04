package org.firstinspires.ftc.teamcode.subsystems;

import static com.pedropathing.ivy.commands.Commands.infinite;
import static com.pedropathing.ivy.commands.Commands.instant;
import static com.pedropathing.ivy.commands.Commands.waitMs;
import static com.pedropathing.ivy.commands.Commands.waitUntil;
import static com.pedropathing.ivy.groups.Groups.race;
import static com.pedropathing.ivy.groups.Groups.sequential;
import static org.firstinspires.ftc.robotcore.external.BlocksOpModeCompanion.telemetry;
import static org.firstinspires.ftc.teamcode.config.RobotConstants.*;

import com.pedropathing.ivy.Command;
import com.pedropathing.math.Pose;
import com.qualcomm.hardware.limelightvision.LLResult;
import com.qualcomm.hardware.limelightvision.LLResultTypes;
import com.qualcomm.hardware.limelightvision.Limelight3A;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.VoltageSensor;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Position;
import org.firstinspires.ftc.robotcore.external.navigation.Pose3D;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class ivyCommands {

    // ---- Hybrid shooter control (same values/logic as HybridShooterTuner) ----
    private static final double HYBRID_KP = 0.006;
    private static final double HYBRID_KF = 1;
    private static final double HYBRID_TICKS_PER_REV = 28;

    private final DcMotorEx shooter;
    private final DcMotor lefttransfer;
    private final DcMotor righttransfer;
    private final Servo gate;
    private final Servo rflwr;
    private final Servo lflwr;

    private final VoltageSensor voltageSensor;
    private final PIDController pid = new PIDController(HYBRID_KP, 0, 0, HYBRID_KF, true);


    // ---- HIVE tip detection (see isTipped): does the tag's FIELD position move? ----
    private Limelight3A limelight;              // optional: null when not in the DS config
    private Supplier<Pose> poseSupplier;        // set by bindPose(); null = no odometry
    private boolean redAlliance = true;
    private final Map<Integer, double[]> firstTagFieldPos = new HashMap<>(); // id -> {x, y}
    private boolean tipped;
    private double lastTipMoveIn = Double.NaN;

    public ivyCommands(HardwareMap hw) {
        shooter = hw.get(DcMotorEx.class, SHOOTER_NAME);
        shooter.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);

        voltageSensor = hw.voltageSensor.iterator().next();

        lefttransfer = hw.get(DcMotor.class, TRANSFER_L_NAME);
        righttransfer = hw.get(DcMotor.class, TRANSFER_R_NAME);
        lefttransfer.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        righttransfer.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        lefttransfer.setDirection(DcMotorSimple.Direction.REVERSE);
        righttransfer.setDirection(DcMotorSimple.Direction.FORWARD);

        // RUN_WITHOUT_ENCODER, because PIDF + bang-bang run here in software.
        // Check getVelocity() reads POSITIVE when the wheel spins the shooting way, or the loop below
        // stays "below target" forever and the wheel just runs flat out.
        shooter.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        gate = hw.get(Servo.class, "block");
        rflwr = hw.get(Servo.class, "rflwr");
        lflwr = hw.get(Servo.class, "lflwr");
        rflwr.setDirection(Servo.Direction.REVERSE);

        // Optional: without a Limelight the auto still drives and shoots on time, it just cannot
        // tell you whether the HIVE tipped. Same policy as ROLL_NAME in the match teleop.
        try {
            limelight = hw.get(Limelight3A.class, LIMELIGHT_NAME);
        } catch (RuntimeException e) {
            limelight = null;
        }
    }

    /**
     * Give the tip detector a pose source. Call once in init(), e.g.
     * {@code robot.bindPose(follower::pose)} - Pedro 3's accessor is {@code Follower.pose()}.
     * Without it {@link #isTipped()} returns false forever, loudly, instead of throwing.
     */
    public void bindPose(Supplier<Pose> poseSupplier) {
        this.poseSupplier = poseSupplier;
    }

    /** Pick which HIVE we are watching: true = red (tags 30-37), false = blue (38-45). */
    public void setAlliance(boolean redAlliance) {
        this.redAlliance = redAlliance;
        resetTipDetection();
    }

    // PIDF (tuner "PID" mode): used while spinning up / holding speed without feeding.
    private double pidf(double velocityTps) {
        double targetRPM = velocityTps * 60.0 / HYBRID_TICKS_PER_REV;
        double currentRPM = shooter.getVelocity() * 60.0 / HYBRID_TICKS_PER_REV;
        double voltage = voltageSensor.getVoltage();
        return pid.update(targetRPM, currentRPM, voltage);
    }

    // Bang-bang (tuner "RELAY" mode): used while feeding. Full power while the wheel is below target, off once it's there.
    private double bangBang(double velocity) {
        return shooter.getVelocity() < velocity - BANG_DEADBAND_TPS ? BANG_POWER : 0;
    }

    private boolean atSpeed(double velocity) {
        return shooter.getVelocity() >= velocity - BANG_DEADBAND_TPS;
    }

    /** Holds the wheel at speed with PIDF. NEVER finishes - only use it inside race(). */
    public Command spinUp(double velocity, double power) {
        return infinite(() -> shooter.setPower(pidf(velocity)));
    }

    /** One-arg form used by shoot(); the power parameter is unused (PIDF computes its own power). */
    public Command spinUp(double velocity) {
        return spinUp(velocity, BANG_POWER);
    }

    /**
     * Use this unless you deliberately want a second shot speed.
     */
    public Command spinUp() {
        return spinUp(BANG_TARGET_TPS, BANG_POWER);
    }

    /** Holds the wheel at speed with bang-bang while feeding. NEVER finishes - only use it inside race(). */
    private Command holdBangBang(double velocity) {
        return infinite(() -> shooter.setPower(bangBang(velocity)));
    }



    // ---- single funnel for the transfer motors ----
    // Every command writes the transfer through setTransfer(), which remembers the value and who
    // wrote it. Call applyTransfer() once per loop (after Scheduler.execute()) so the motors
    // always end the cycle at the last commanded value.
    private volatile double transferCmd = 0;
    private volatile String transferWriter = "init";

    private void setTransfer(double p, String who) {
        transferCmd = p;
        transferWriter = who;
        lefttransfer.setPower(p);
        righttransfer.setPower(p);
    }

    public void applyTransfer() {
        lefttransfer.setPower(transferCmd);
        righttransfer.setPower(transferCmd);
    }

    public double transferCmd()     { return transferCmd; }
    public String transferWriter()  { return transferWriter; }

    // ---- debug readouts (show these in telemetry) ----
    private volatile String shootStatus = "idle";
    public String shootStatus() { return shootStatus; }
    public double gatePos()     { return gate.getPosition(); }
    public double ltPower()     { return lefttransfer.getPower(); }
    public double rtPower()     { return righttransfer.getPower(); }
    public double shooterVel()  { return shooter.getVelocity(); }

    public Command shoot(double velocity, double time, double power) {

        return sequential(
                // 1. spin up with PIDF until the wheel is really at speed, or give up after the timeout
                instant(() -> shootStatus = "SPINUP"),
                race(spinUp(velocity),
                        waitUntil(() -> atSpeed(velocity)),
                        waitMs(BANG_SPINUP_TIMEOUT_MS)),

                // 2. feed. Gate, transfer AND shooter are all re-applied EVERY loop by one
                // loop command, and a plain timer ends it. No nested sequence inside the race, and
                // nothing is set only once, so only another command writing the same hardware
                // can override it (the status/power readouts will show if that happens).
                instant(() -> shootStatus = "FEED"),
                race(infinite(() -> {
                            gate.setPosition(GATE_FIRE_POS);
                            setTransfer(power, "shoot-feed");
                            shooter.setPower(bangBang(velocity));
                        }),
                        waitMs(time)),

                // 3. close the gate, stop the transfer, and zero the wheel (the race cancels the
                // loop mid-run, which can leave the last shooter power at 1.0).
                instant(() -> {
                    gate.setPosition(GATE_REST_POS);
                    setTransfer(0, "shoot-end");
                    shooter.setPower(0);
                    shootStatus = "DONE";
                })
        );
    }

    /**
     *
     * <p>This is the form the autos should use. The wheel speed then lives in ONE place
     * ({@code RobotConstants.BANG_TARGET_TPS}) instead of a literal per auto, so retuning the
     * flywheel retunes every auto at once - the same rule {@code flywheelPower} follows for the
     * match teleop (AGENTS.md 3.1: a tuner that reimplements the mechanism measures a mechanism
     * that does not exist).
     */
    public Command shoot(double time, double power) {
        return shoot(BANG_TARGET_TPS, time, power);
    }

    public Command shoot(double time) {
        return shoot(BANG_TARGET_TPS, time, BANG_POWER);
    }

    public Command intake() {
        return intake(1000);
    }

    /** Turns the transfer on and leaves it on (no timer). Pair with intakeOff(). */
    public Command intakeOn() {
        return instant(() -> {
            setTransfer(1, "intakeOn");
        });
    }

    public Command intakeOff() {
        return instant(() -> {
            setTransfer(0, "intakeOff");
        });
    }

    public Command intake(double time) {
        return sequential(
                instant(() -> {
                    setTransfer(1, "intake-start");
                }),

                waitMs(time),

                instant(() -> {
                    setTransfer(0, "intake-end");
                })
        );
    }

    public Command dropFlower() {
        return instant(() -> {
            rflwr.setPosition(0.015);
            lflwr.setPosition(0.95);
        });
    }

    public Command pullUpFlower() {
        return instant(() -> {
            rflwr.setPosition(0.95);
            lflwr.setPosition(0);
        });
    }

    /**
     * Pauses for {@code ms} milliseconds and touches no hardware, so anything already running
     * (like the intake) keeps running. Put it after a path inside the same group to hold at the
     * end of that path.
     */
    public Command pause(double ms) {
        return waitMs(ms);
    }

    public Command flower(double status, double durationMs) {
        // 1 is up
        // when rflwr is 1 and lflwr is 0 then ramp is down
        if (status == 1) {
            return sequential(

                    instant(() -> {
                        rflwr.setPosition(0.2);
                        rflwr.setPosition(0.4);
                        rflwr.setPosition(0.6);
                        rflwr.setPosition(0.8);
                        rflwr.setPosition(1);
                    }),

                    waitMs(durationMs),

                    instant(() -> {
                        rflwr.setPosition(1);
                        lflwr.setPosition(1);
                    })
            );
        }
        else {
            // this will be code for when the flower is gonna be down
            return sequential(

                    instant(() -> {
                        rflwr.setPosition(0);
                        lflwr.setPosition(0);
                    }),

                    waitMs(durationMs),

                    instant(() -> {
                        rflwr.setPosition(1);
                        lflwr.setPosition(1);
                    })
            );
        }

    }

    // ------------------------------------------------------------------ HIVE tip
    /**
     * Has the watched HIVE tipped? Returns true from the moment a tag is seen to have MOVED in
     * field coordinates, and stays true until {@link #resetTipDetection()}.
     *
     * <p>The trick is getting rid of our own motion. Limelight reports each tag's pose in ROBOT
     * space (X+ forward, Y+ right, Z+ up). Rotating that by the odometry heading and adding the
     * odometry position gives the tag's FIELD coordinate - the robot moving cannot change it. A tag
     * bolted to a CELL can only move in the field if the CELL moved, i.e. the HIVE tipped.
     *
     * <p>The first time a tag id is seen its field position is stored; every later frame it is
     * compared against that stored value. One tag moving more than {@code TIP_MOVE_THRESHOLD_IN}
     * is enough.
     *
     * <p>Poll it every loop (this is what samples the camera), or use {@link #waitForTip()} inside
     * a sequence. Returns false without doing anything when the threshold is still NaN, there is no
     * Limelight, {@link #bindPose} was never called, or the frame is invalid/stale.
     */
    public boolean isTipped() {
        if (!Double.isFinite(TIP_MOVE_THRESHOLD_IN)) return tipped; // not measured yet
        if (limelight == null || poseSupplier == null) return tipped;

        Pose robotPose = poseSupplier.get();
        if (robotPose == null) return tipped;

        LLResult result = limelight.getLatestResult();
        if (result == null || !result.isValid()) return tipped;
        // The tag pose is from the frame's capture time, our odometry is from now. While driving
        // that gap looks exactly like a tag that moved, so drop stale frames. TODO(tune)
        if (result.getStaleness() > TIP_MAX_FRAME_AGE_MS) return tipped;

        List<LLResultTypes.FiducialResult> fiducials = result.getFiducialResults();
        if (fiducials == null) return tipped;

        double cos = Math.cos(robotPose.heading());
        double sin = Math.sin(robotPose.heading());
        int[] allowed = redAlliance ? RED_TAG_IDS : BLUE_TAG_IDS;

        for (LLResultTypes.FiducialResult fiducial : fiducials) {
            int id = fiducial.getFiducialId();
            if (!isAllianceTag(id, allowed)) continue;

            Pose3D tagPose;
            try {
                tagPose = fiducial.getTargetPoseRobotSpace();
            } catch (RuntimeException e) {
                continue; // tag decoded but not solved in 3D
            }
            if (tagPose == null) continue;
            Position p = tagPose.getPosition().toUnit(DistanceUnit.INCH);

            // robot space (forward, right) -> field (x, y)
            double fx = robotPose.x() + p.x * cos + p.y * sin;
            double fy = robotPose.y() + p.x * sin - p.y * cos;

            double[] first = firstTagFieldPos.get(id);
            if (first == null) {
                firstTagFieldPos.put(id, new double[]{fx, fy}); // first sighting = the reference
                continue;
            }

            double movedIn = Math.hypot(fx - first[0], fy - first[1]);
            lastTipMoveIn = movedIn;
            if (movedIn > TIP_MOVE_THRESHOLD_IN) tipped = true;
        }
        return tipped;
    }

    /** Ivy command form: finishes the moment {@link #isTipped()} goes true. */
    public Command waitForTip() {
        return waitUntil(this::isTipped);
    }

    /** Forget the stored tag positions and the latch. Call at INIT (the Ivy scheduler is static). */
    public void resetTipDetection() {
        firstTagFieldPos.clear();
        lastTipMoveIn = Double.NaN;
        tipped = false;
    }

    /** How far the last tag moved in field coordinates, inches - this is what you measure the threshold from. */
    public double tipMoveIn() {
        return lastTipMoveIn;
    }

    private static boolean isAllianceTag(int id, int[] allowed) {
        for (int a : allowed) {
            if (a == id) return true;
        }
        return false;
    }

    public Command off() {
        return sequential(
                instant(() -> {
                    setTransfer(0, "off");
                    shooter.setVelocity(0);
                })
        );
    }



    public void resetPosAndIMU() {
        resetPosAndIMU();
    }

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
                ff = kF * (target / 5200);
            } else {
                double ffScale = Math.min(absError / ffRampRange, 1.0);
                ff = Math.signum(error) * kF * ffScale;
            }

            double voltageComp = 13.5 / Math.max(voltage, 1.0);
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