package org.firstinspires.ftc.teamcode.tuners;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.Range;

@Config
@Disabled
@TeleOp(name = "miserful servo tuner")
public class miserful_servo_tuner extends LinearOpMode {

    public static double gatePos = 0.5;

    @Override
    public void runOpMode() {
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());

        Servo gate = hardwareMap.get(Servo.class, "gate");

        waitForStart();

        while (opModeIsActive()) {
            gate.setPosition(Range.clip(gatePos, 0, 1));

            telemetry.addData("gatePos", gatePos);
            telemetry.update();
        }
    }
}