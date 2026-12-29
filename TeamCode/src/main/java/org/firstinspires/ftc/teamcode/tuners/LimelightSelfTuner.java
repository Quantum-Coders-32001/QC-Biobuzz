package org.firstinspires.ftc.teamcode.tuners;

import static org.firstinspires.ftc.teamcode.config.RobotConstants.*;

import com.acmerobotics.dashboard.config.Config;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.qualcomm.hardware.limelightvision.LLResult;
import com.qualcomm.hardware.limelightvision.LLResultTypes;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.subsystems.Turret;
import org.firstinspires.ftc.teamcode.subsystems.robot;

@Config
@TeleOp(name = "Limelight Self Tuner", group = "tuning")
public class LimelightSelfTuner extends robot {

    public static double startX = 8.75;
    public static double startY = 5.5;
    public static double startHeadingDeg = 180.0;

    private static final double[] BLEND_CANDIDATES = {0.05, 0.10, 0.15, 0.22, 0.30};
    private static final double TEST_DURATION_SEC = 1.6;
    private static final int MAX_ALLOWED_FLIPS = 2;

    private Follower follower;
    private final ElapsedTime phaseTimer = new ElapsedTime();
    private final ElapsedTime stepTimer = new ElapsedTime();

    private boolean tuningActive = false;
    private int candidateIndex = 0;
    private double bestBlend = 0.0;
    private double bestAlpha = 0.15;
    private double bestDeadband = 0.45;
    private boolean hasResult = false;

    private double prevErr = 0.0;
    private boolean havePrevErr = false;
    private int flips = 0;

    @Override
    public void init() {
        initBot(AUTO);

        follower = Constants.create(hardwareMap);
        follower.setPose(new Pose(startX, startY, Math.toRadians(startHeadingDeg)));

        turret.initVision(ll, PIPELINE_RED);
        turret.setVisionEnabled(true);
    }

    @Override
    public void start() {
        phaseTimer.reset();
        stepTimer.reset();
        tuningActive = false;
    }

    @Override
    public void loop() {
        follower.update();
        turret.selectRedSide(follower.pose().y());

        if (gamepad1.aWasPressed() && !tuningActive) {
            tuningActive = true;
            candidateIndex = 0;
            bestBlend = 0.0;
            bestAlpha = 0.15;
            bestDeadband = 0.45;
            hasResult = false;
            Turret.TAG_CENTER_MAX_OFFSET_DEG = 7.0;
            Turret.TAG_TX_FILTER_ALPHA = bestAlpha;
            Turret.TAG_DEADBAND_DEG = bestDeadband;
            Turret.TAG_ASSIST_BLEND = BLEND_CANDIDATES[0];
            startCandidateWindow();
        }

        if (tuningActive && stepTimer.milliseconds() >= 20) {
            stepTimer.reset();

            double err = turret.getErrorDeg();
            if (Math.abs(err) >= 0.8) {
                if (havePrevErr && Math.signum(err) != Math.signum(prevErr)) {
                    flips++;
                }
                prevErr = err;
                havePrevErr = true;
            }

            if (phaseTimer.seconds() >= TEST_DURATION_SEC) {
                if (flips <= MAX_ALLOWED_FLIPS) {
                    bestBlend = BLEND_CANDIDATES[candidateIndex];
                    candidateIndex++;
                    if (candidateIndex < BLEND_CANDIDATES.length) {
                        Turret.TAG_ASSIST_BLEND = BLEND_CANDIDATES[candidateIndex];
                        startCandidateWindow();
                    } else {
                        finishTuning();
                    }
                } else {
                    bestAlpha = Math.max(0.08, bestAlpha * 0.75);
                    bestDeadband = Math.min(0.8, bestDeadband + 0.1);
                    finishTuning();
                }
            }
        }

        Pose p = follower.pose();
        turret.update(p.x(), p.y(), p.heading(), turret.getAimX(), turret.getAimY());

        if (tuningActive) {
            telemetry.addData("Status", "Testing blend %.2f", BLEND_CANDIDATES[candidateIndex]);
            telemetry.addData("Flips so far", "%d", flips);
        } else if (hasResult) {
            telemetry.addLine("=== SELF-TUNE COMPLETE ===");
            telemetry.addData("TAG_ASSIST_BLEND", "%.2f", bestBlend);
            telemetry.addData("TAG_TX_FILTER_ALPHA", "%.3f", bestAlpha);
            telemetry.addData("TAG_DEADBAND_DEG", "%.2f", bestDeadband);
        } else {
            telemetry.addData("Status", "Press A to self-tune Limelight blend");
        }
        telemetry.addData("Turret Err / Tag Visible", "%.2f deg / %s",
                turret.getErrorDeg(), isTagVisible() ? "YES" : "NO");
        telemetry.update();
    }

    @Override
    public void stop() {
        turret.disable();
        turret.update();
    }

    private void startCandidateWindow() {
        phaseTimer.reset();
        stepTimer.reset();
        prevErr = 0.0;
        havePrevErr = false;
        flips = 0;
    }

    private void finishTuning() {
        tuningActive = false;
        hasResult = true;
        Turret.TAG_ASSIST_BLEND = bestBlend;
        Turret.TAG_TX_FILTER_ALPHA = bestAlpha;
        Turret.TAG_DEADBAND_DEG = bestDeadband;
    }

    private boolean isTagVisible() {
        if (ll == null) return false;
        LLResult res = ll.getLatestResult();
        if (res == null || !res.isValid()) return false;
        for (LLResultTypes.FiducialResult fid : res.getFiducialResults()) {
            if (Math.abs(fid.getTargetXDegrees()) <= 7.0) return true;
        }
        return false;
    }
}