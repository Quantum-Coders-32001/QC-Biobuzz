package org.firstinspires.ftc.teamcode.tuners;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotorEx;

import org.firstinspires.ftc.teamcode.subsystems.Turret;
import org.firstinspires.ftc.teamcode.subsystems.TurretConfig;
import org.firstinspires.ftc.teamcode.subsystems.robot;

@Config
@TeleOp
public class TurretTuner extends robot {

    public static double trgt1 = 45;
    public static double trgt2 = 90;
    public static double trgt3 = 175;

    public static double trgt4 = -45;

    public static double trgt5 = -90;

    public static double trgt6 = -180;

    public static double trgt7 = -175;






    @Override
    public void init() {
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());
        initBot(AUTO);
        turret.setManualTarget(0);
    }

    @Override
    public void loop() {

        shooterSubsystem.updateManual(2120);

        mecDrive();
        if (gamepad1.a) turret.setManualTarget(trgt1);
        if (gamepad1.b) turret.setManualTarget(trgt2);
        if (gamepad1.y) turret.setManualTarget(trgt3);
        if (gamepad1.x) turret.setManualTarget(trgt4);
        if (gamepad1.dpad_up) turret.setManualTarget(trgt5);
        if (gamepad1.dpad_right) turret.setManualTarget(trgt6);
        if (gamepad1.dpad_left) turret.setManualTarget(trgt7);

        if (gamepad1.right_bumper) turret.setManualTarget(0);

        turret.update(0, 0, 0, 100, 0);

        telemetry.addData("target", turret.getTargetAngleDeg());
        telemetry.addData("current", turret.getCurrentAngleDeg());
        telemetry.addData("error", turret.getErrorDeg());
        telemetry.addData("power", turret.getPower());
        telemetry.addData("kP", TurretConfig.kP);
        telemetry.addData("kD", TurretConfig.kD);
        telemetry.addLine("For patricia the mosquito 🦟");
        telemetry.update();
    }
}