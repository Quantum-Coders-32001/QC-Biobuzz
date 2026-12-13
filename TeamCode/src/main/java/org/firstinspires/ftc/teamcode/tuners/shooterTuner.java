package org.firstinspires.ftc.teamcode.tuners;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.teamcode.subsystems.robot;

@Config
@TeleOp

public class shooterTuner extends robot {


    private double target = 0;

    public static double kS = 0, kV = 0, kP = 0, kShot = 0;
    public static double BRAKE_THRESHOLD = 100, TOLERANCE = 40;

    public static double TARGET_VELOCITY = 1500;

    boolean shooterOn = false;



    @Override
    public void init() {
        initBot(MANUAL);
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());
    }

    @Override
    public void loop() {
        bulkManual();
        mecDrive();


        if (gamepad2.bWasPressed()) {
            shooterOn = !shooterOn;
        }

        if (shooterOn) {
            setVelocity(TARGET_VELOCITY);
        } else {
            setVelocity(0);
        }

        boolean bumper = gamepad2.right_bumper;

        if (gamepad2.right_bumper) {
            transferL.setPower(1);
            transferR.setPower(1);
        }
        else {
            transferL.setPower(0);
            transferR.setPower(0);
        }

        if (gamepad2.left_bumper) {
            gate.setPosition(gateOpenPos);
        }
        else {
            gate.setPosition(gateClosedPos);

        }

        update(bumper);

        telemetry.addData("target", target);
        telemetry.addData("velocity", shooter.getVelocity());
        telemetry.addData("is it spined up?",isReady());
        telemetry.update();
    }



    public void setVelocity(double velocity) {
        target = velocity;
    }

    public void update(boolean feeding) {
        if (target <= 0) {
            shooter.setPower(0);
            return;
        }

        double error = target - shooter.getVelocity();
        double ff = (kS + kV * target) / voltageSensor.getVoltage();
        double power = ff + kP * error;
        if (feeding) power += kShot;

        double minPower = (error < -BRAKE_THRESHOLD) ? -0.3 : 0.0;
        shooter.setPower(Range.clip(power, minPower, 1.0));
    }

    public boolean isReady() {
        return target > 0 && Math.abs(target - shooter.getVelocity()) < TOLERANCE;
    }
}