package org.firstinspires.ftc.teamcode.tuners;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;

import org.firstinspires.ftc.teamcode.subsystems.robot;

@TeleOp
public class ShooterTunerV3 extends robot {

    public static double velocity = 2100;

    public static double maxThreshold = 15;

    public static double minThreshold = -15;

    private double currentVelocity;

    @Override
    public void init() {
        initBot(MANUAL);
        shooter.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
    }

    @Override
    public void loop() {
        bulkManual();
        shooterControl();
        telemetry();
    }

    private void shooterControl() {
        currentVelocity = shooter.getVelocity();

        if (currentVelocity < velocity + minThreshold) {
            shooter.setPower(1);
        } else if (currentVelocity > velocity + maxThreshold) {
            shooter.setPower(0);
        }
    }

    private void telemetry() {
        telemetry.addData("Target velocity", velocity);
        telemetry.addData("Current velocity", currentVelocity);
    }
}
