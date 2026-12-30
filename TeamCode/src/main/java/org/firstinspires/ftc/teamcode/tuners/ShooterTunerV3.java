package org.firstinspires.ftc.teamcode.tuners;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;

import org.firstinspires.ftc.teamcode.subsystems.robot;

@TeleOp
@Config
public class ShooterTunerV3 extends robot {

    public static double velocity = 2100;

    public static double maxThreshold = 15;

    public static double minThreshold = -15;

    private double currentVelocity;

    @Override
    public void init() {
        initBot(MANUAL);
        shooter.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        telemetry = new MultipleTelemetry(
                telemetry,
                FtcDashboard.getInstance().getTelemetry()
        );    }

    @Override
    public void loop() {
        bulkManual();
        shooterControl();
        telemetry();
        updateTransfer();
    }

    private void shooterControl() {
        currentVelocity = shooter.getVelocity();

        if (currentVelocity < velocity + minThreshold) {
            shooter.setPower(1);
        } else if (currentVelocity > velocity + maxThreshold) {
            shooter.setPower(0.1);
        }
    }

    private void updateTransfer() {
        if (gamepad1.b) {
            transferL.setPower(1);
            transferR.setPower(0.4);
        } else if (gamepad1.x){
            transferL.setPower(1);
            transferR.setPower(1);
        }
        else {
            transferL.setPower(0);
            transferR.setPower(0);
        }
        if (gamepad1.right_bumper) {
            gate.setPosition(gateOpenPos);
        }
        else {
            gate.setPosition(gateClosedPos);
        }

    }


    private void telemetry() {
        telemetry.addData("Target velocity", velocity);
        telemetry.addData("Current velocity", currentVelocity);
    }
}
