package org.firstinspires.ftc.teamcode.subsystems;

import static com.pedropathing.ivy.commands.Commands.infinite;
import static com.pedropathing.ivy.commands.Commands.instant;
import static com.pedropathing.ivy.commands.Commands.waitMs;
import static com.pedropathing.ivy.commands.Commands.waitUntil;
import static com.pedropathing.ivy.groups.Groups.race;
import static com.pedropathing.ivy.groups.Groups.sequential;
import static org.firstinspires.ftc.robotcore.external.BlocksOpModeCompanion.hardwareMap;
import static org.firstinspires.ftc.teamcode.config.RobotConstants.*;

import com.pedropathing.ivy.Command;
import com.pedropathing.math.Pose;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.hardware.limelightvision.LLResult;
import com.qualcomm.hardware.limelightvision.LLResultTypes;
import com.qualcomm.hardware.limelightvision.Limelight3A;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Position;
import org.firstinspires.ftc.robotcore.external.navigation.Pose3D;
import org.firstinspires.ftc.teamcode.teleop.StaticShooterTeleOp;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class ivyCommands {

    private final DcMotorEx shooter;
    private final DcMotor lefttransfer;
    private final DcMotor righttransfer;
    private final DcMotor notshooter;
    private final Servo gate;
    private final Servo rflwr;
    private final Servo lflwr;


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

        lefttransfer = hw.get(DcMotor.class, TRANSFER_L_NAME);
        righttransfer = hw.get(DcMotor.class, TRANSFER_R_NAME);
        lefttransfer.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        righttransfer.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        lefttransfer.setDirection(DcMotorSimple.Direction.REVERSE);
        righttransfer.setDirection(DcMotorSimple.Direction.FORWARD);
        notshooter = hw.get(DcMotor.class, "roll");

        // Same setup as the match teleop: RUN_WITHOUT_ENCODER, because bang-bang runs here in software.
        // Check getVelocity() reads POSITIVE when the wheel spins the shooting way, or the loop below
        // stays "below target" forever and the wheel just runs flat out.
        StaticShooterTeleOp.configureFlywheelMotor(shooter, true);

        gate = hw.get(Servo.class, "block");
        rflwr = hw.get(Servo.class, "rflwr");
        lflwr = hw.get(Servo.class, "lflwr");
        lflwr.setDirection(Servo.Direction.FORWARD);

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

    // Bang-bang: full power while the wheel is below target, off once it's there.
    private double bangBang(double velocity) {
        return shooter.getVelocity() < velocity - BANG_DEADBAND_TPS ? BANG_POWER : 0;
    }

    private boolean atSpeed(double velocity) {
        return shooter.getVelocity() >= velocity - BANG_DEADBAND_TPS;
    }

    /** Holds the wheel at speed with bang-bang. NEVER finishes - only use it inside race(). */
    public Command spinUp(double velocity, double power) {
        return infinite(() -> shooter.setPower(bangBang(velocity)));
    }

    /** One-arg form used by shoot(); the power parameter is unused (bang-bang uses BANG_POWER). */
    public Command spinUp(double velocity) {
        return spinUp(velocity, BANG_POWER);
    }

    /**
     * Use this unless you deliberately want a second shot speed.
     */
    public Command spinUp() {
        return spinUp(BANG_TARGET_TPS, BANG_POWER);
    }



    public Command shoot(double velocity, double time, double power) {
        return sequential(
                // 1. spin up until the wheel is really at speed, or give up after the timeout
                race(spinUp(velocity),
                        waitUntil(() -> atSpeed(velocity)),
                        waitMs(BANG_SPINUP_TIMEOUT_MS)),

                // 2. feed while bang-bang holds the wheel there
                race(spinUp(velocity),
                        sequential(
                                instant(() -> {
                                    notshooter.setPower(ROLL_POWER);
                                    gate.setPosition(GATE_FIRE_POS);

                                    lefttransfer.setPower(power);
                                    righttransfer.setPower(power);
                                }),

                                waitMs(time),

                                instant(() -> {
                                    gate.setPosition(GATE_REST_POS);
                                    lefttransfer.setPower(0);
                                    righttransfer.setPower(0);
                                })
                        )),

                // 3. the race cancels spinUp mid-loop, which can leave the last power at 1.0.
                // Zero it so the wheel can't keep running full power after the shot.
                instant(() -> shooter.setPower(0))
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

    public Command intakeOff() {
        return instant(() -> {
            lefttransfer.setPower(0);
            righttransfer.setPower(0);
        });
    }

    public Command intake(double time) {
        return sequential(
                instant(() -> {
                    lefttransfer.setPower(1);
                    righttransfer.setPower(1);
                }),

                waitMs(time),

                instant(() -> {
                    lefttransfer.setPower(0);
                    righttransfer.setPower(0);
                })
        );
    }

    public Command dropFlower() {
        return instant(() -> {
            rflwr.setPosition(0.05);
            lflwr.setPosition(0.95);
        });
    }

    public Command pullUpFlower() {
        return instant(() -> {
            rflwr.setPosition(0.95);
            lflwr.setPosition(0.05);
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
                    lefttransfer.setPower(0);
                    righttransfer.setPower(0);
                    notshooter.setPower(0);
                    shooter.setVelocity(0);
                })
        );
    }



    public void resetPosAndIMU() {
        resetPosAndIMU();
    }
}