package org.firstinspires.ftc.teamcode.tuners;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.teamcode.subsystems.robot;

@Config
@TeleOp(name = "Shooter Tuner V2", group = "tuners")
public class ShooterTunerV2 extends robot {

    // ---- controller gains (kS, kV in VOLTS; kP in power per tick/sec) ----
    public static double kS = 0.788, kV = 0.004320, kP = 0.0006;
    public static double TARGET_VELOCITY = 2175;           // ticks/sec

    // ---- readiness / braking ----
    public static double TOLERANCE = 75;                   // ticks/sec to become ready (also the shot boost while feeding)
    public static double READY_EXIT_MULT = 1.5;            // leave ready at TOLERANCE * this (1 = no hysteresis)
    public static double BRAKE_THRESHOLD = 100;            // only brake if this far above target
    public static double MAX_BRAKE = 0.3;

    // ---- loop-time related ----
    public static double VELOCITY_TAU_MS = 0;              // low-pass time constant, 0 = off
    public static double VOLTAGE_REFRESH_MS = 500;         // battery read is slow, so cache it
    public static double POWER_DEADBAND = 0.002;           // skip hub writes for tiny changes
    public static double TELEMETRY_MS = 50;                // telemetry/Dashboard send rate

    // ---- auto characterization ----
    public static double CHAR_MAX_VOLTS = 10;
    public static int CHAR_STEPS = 6;
    public static double CHAR_SETTLE_MS = 1500;
    public static double CHAR_SAMPLE_MS = 500;

    // ---- state ----
    private double targetVel = 0;
    private boolean shooterOn = false;

    private double vel = 0;
    private boolean velInit = false;
    private double vbat = 12;
    private boolean ready = false;

    private double lastPower = Double.NaN;

    // loop timing
    private final ElapsedTime loopTimer = new ElapsedTime();
    private final ElapsedTime windowTimer = new ElapsedTime();
    private final ElapsedTime voltageTimer = new ElapsedTime();
    private final ElapsedTime telemTimer = new ElapsedTime();
    private double avgLoopMs = 0, windowMaxMs = 0, peakLoopMs = 0;

    // burst stats
    private boolean lastBumper = false, armed = false, inDip = false;
    private int dips = 0;
    private double dipMin = 0, worstDipMin = Double.MAX_VALUE, worstRecoveryMs = 0;
    private final ElapsedTime dipTimer = new ElapsedTime();

    // characterization
    private enum Char { IDLE, SETTLE, SAMPLE }
    private Char charState = Char.IDLE;
    private int charStep = 0, sampleCount = 0;
    private double sampleSum = 0;
    private final ElapsedTime charTimer = new ElapsedTime();
    private final double[] charVolts = new double[32];
    private final double[] charVels = new double[32];
    private int charN = 0;
    private String charResult = "not run";

    @Override
    public void init() {
        initBot(MANUAL);
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());
        vbat = Math.max(voltageSensor.getVoltage(), 6.0);
        voltageTimer.reset();
        loopTimer.reset();
        windowTimer.reset();
        telemTimer.reset();
    }

    @Override
    public void loop() {
        bulkManual();
        double dt = Math.max(loopTimer.seconds(), 1e-3);
        loopTimer.reset();
        double ms = dt * 1000.0;
        avgLoopMs += 0.05 * (ms - avgLoopMs);
        windowMaxMs = Math.max(windowMaxMs, ms);
        if (windowTimer.seconds() >= 1.0) {
            peakLoopMs = windowMaxMs;
            windowMaxMs = 0;
            windowTimer.reset();
        }

        mecDrive();

        // ---- inputs ----
        if (gamepad2.bWasPressed()) {
            shooterOn = !shooterOn;
            stopChar("cancelled");
        }
        if (gamepad2.xWasPressed()) {
            if (charState == Char.IDLE) startChar();
            else stopChar("cancelled");
        }
        if (gamepad2.dpadUpWasPressed()) TARGET_VELOCITY += 25;
        if (gamepad2.dpadDownWasPressed()) TARGET_VELOCITY = Math.max(0, TARGET_VELOCITY - 25);

        if (gamepad2.a) {
            transferL.setPower(1);
            transferR.setPower(0.5);
        }
        else {
            transferL.setPower(0);
            transferR.setPower(0);
        }
        if (gamepad2.right_bumper) {
            transferR.setPower(1);
            transferL.setPower(1);
            gate.setPosition(gateClosedPos);
        }
        else {
            gate.setPosition(gateOpenPos);
        }



        boolean bumper = gamepad2.right_bumper;
        targetVel = shooterOn ? TARGET_VELOCITY : 0;

        // ---- sensors (battery cached, velocity filtered by real dt) ----
        if (voltageTimer.milliseconds() >= VOLTAGE_REFRESH_MS) {
            vbat = Math.max(voltageSensor.getVoltage(), 6.0);
            voltageTimer.reset();
        }
        double raw = shooter.getVelocity();
        if (!velInit || VELOCITY_TAU_MS <= 0) {
            vel = raw;
            velInit = true;
        } else {
            double alpha = dt / (VELOCITY_TAU_MS / 1000.0 + dt);
            vel += alpha * (raw - vel);
        }

        // ---- ready with hysteresis ----
        double absErr = Math.abs(targetVel - vel);
        if (targetVel <= 0) ready = false;
        else if (ready) ready = absErr < TOLERANCE * READY_EXIT_MULT;
        else ready = absErr < TOLERANCE;

        // ---- shooter power (same logic as robot.updateShooter) ----
        double power;
        if (charState != Char.IDLE) {
            power = runCharacterization();
        } else if (targetVel <= 0) {
            power = 0;
        } else if (bumper && vel < targetVel) {
            // feeding: full power the moment the wheel falls below the real target
            power = 1.0;
        } else {
            // feeding: PIDF aimed TOLERANCE above the target (ahead of the dip);
            // not feeding: PIDF at the target
            double goal = bumper ? targetVel + TOLERANCE : targetVel;
            double error = goal - vel;
            double ff = (kS + kV * goal) / vbat;
            power = ff + kP * error;
            double minPower = (error < -BRAKE_THRESHOLD) ? -MAX_BRAKE : 0.0;
            power = Range.clip(power, minPower, 1.0);
        }
        writeShooter(power);

        // ---- burst stats ----
        updateBurstStats(bumper);
        lastBumper = bumper;

        // ---- throttled telemetry ----
        if (telemTimer.milliseconds() >= TELEMETRY_MS) {
            telemTimer.reset();
            telemetry.addData("target", targetVel);
            telemetry.addData("velocity", vel);
            telemetry.addData("error", targetVel - vel);
            telemetry.addData("power", lastPower);
            telemetry.addData("ready", ready);
            telemetry.addData("battery V", vbat);
            telemetry.addData("Power", "%.2f", shooter.getPower());
            telemetry.addData("Volts", "%.2f", voltageSensor.getVoltage());
            telemetry.addData("loop avg ms", avgLoopMs);
            telemetry.addData("burst dips", dips);
            telemetry.addData("burst worst dip velocity",
                    worstDipMin == Double.MAX_VALUE ? "none" : String.format("%.0f", worstDipMin));
            telemetry.addData("burst worst recovery ms", "%.0f", worstRecoveryMs);
            telemetry.addData("characterize", charState == Char.IDLE
                    ? charResult
                    : "step " + (charStep + 1) + "/" + CHAR_STEPS + " " + charState);
            if (peakLoopMs > 25) telemetry.addLine("WARNING: loop peak > 25 ms, lower kP or cut slow calls");
            telemetry.update();
        }
    }

    // ===================== helpers =====================

    private void writeShooter(double p) {
        boolean zeroChange = !Double.isNaN(lastPower) && ((p == 0) != (lastPower == 0));
        if (Double.isNaN(lastPower) || zeroChange || Math.abs(p - lastPower) > POWER_DEADBAND) {
            shooter.setPower(p);
            lastPower = p;
        }
    }

    private void updateBurstStats(boolean bumper) {
        if (bumper && !lastBumper) {
            dips = 0;
            worstDipMin = Double.MAX_VALUE;
            worstRecoveryMs = 0;
            inDip = false;
            armed = false;
        }
        if (!bumper) {
            armed = false;
            inDip = false;
            return;
        }
        if (ready) armed = true;
        if (!armed) return;

        if (!ready) {
            if (!inDip) {
                inDip = true;
                dips++;
                dipMin = vel;
                dipTimer.reset();
            }
            dipMin = Math.min(dipMin, vel);
        } else if (inDip) {
            inDip = false;
            worstDipMin = Math.min(worstDipMin, dipMin);
            worstRecoveryMs = Math.max(worstRecoveryMs, dipTimer.milliseconds());
        }
    }


    private void startChar() {
        CHAR_STEPS = Range.clip(CHAR_STEPS, 3, 32);
        charStep = 0;
        charN = 0;
        shooterOn = false;
        charState = Char.SETTLE;
        charTimer.reset();
        charResult = "running";
    }

    private void stopChar(String why) {
        if (charState != Char.IDLE) {
            charState = Char.IDLE;
            charResult = why;
        }
    }




    private double runCharacterization() {
        double volts = CHAR_MAX_VOLTS * (charStep + 1) / CHAR_STEPS;

        if (charState == Char.SETTLE) {
            if (charTimer.milliseconds() >= CHAR_SETTLE_MS) {
                charState = Char.SAMPLE;
                charTimer.reset();
                sampleSum = 0;
                sampleCount = 0;
            }
        } else if (charState == Char.SAMPLE) {
            sampleSum += vel;
            sampleCount++;
            if (charTimer.milliseconds() >= CHAR_SAMPLE_MS) {
                charVolts[charN] = volts;
                charVels[charN] = sampleSum / Math.max(sampleCount, 1);
                charN++;
                charStep++;
                if (charStep >= CHAR_STEPS) {
                    finishChar();
                    return 0;
                }
                charState = Char.SETTLE;
                charTimer.reset();
            }
        }
        return Range.clip(volts / vbat, 0, 1);
    }

    private void finishChar() {
        double sx = 0, sy = 0, sxx = 0, sxy = 0;
        int n = 0;
        for (int i = 0; i < charN; i++) {
            if (charVels[i] < 50) continue;   // below this the wheel is still in the stiction region
            n++;
            sx += charVels[i];
            sy += charVolts[i];
            sxx += charVels[i] * charVels[i];
            sxy += charVels[i] * charVolts[i];
        }
        charState = Char.IDLE;
        double den = n * sxx - sx * sx;
        if (n < 3 || Math.abs(den) < 1e-9) {
            charResult = "failed: too few moving points (check motor direction and encoder sign)";
            return;
        }
        double fitKV = (n * sxy - sx * sy) / den;
        double fitKS = (sy - fitKV * sx) / n;
        if (fitKV <= 0) {
            charResult = "failed: kV <= 0 (check encoder sign)";
            return;
        }
        kV = fitKV;
        kS = Math.max(0, fitKS);
        charResult = String.format("kS=%.3f V, kV=%.6f V/(tick/s), %d pts", kS, kV, n);
    }
}