package org.firstinspires.ftc.teamcode.tuners;

import com.acmerobotics.dashboard.config.Config;
import com.pedropathing.follower.Follower;
import com.pedropathing.follower.ManualDrive;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.subsystems.robot;
@Config
@TeleOp
public class distanceShooterTuner extends robot {

    public static int velocity = 2300;

    private Follower follower;

    double currentVelocity;


    Pose startPose = new Pose(5.8047194080080144, 132.66073466317803, Math.toRadians(270));

    @Override
    public void init() {
        initBot(MANUAL);
        follower = Constants.create(hardwareMap);
        follower.setPose(startPose);
    }

    @Override
    public void loop() {
        bulkManual();
        ManualDrive.driveOrHold(
                follower,
                -gamepad1.left_stick_y,
                gamepad1.left_stick_x,
                gamepad1.right_stick_x
        );
        currentVelocity = shooter.getVelocity();
        setVelocity(velocity, gamepad1.left_bumper);
        follower.update();
        telemetry.addData("Velocity", "%.0f", velocity);
        telemetry.addData("Velocity", "%.0f", currentVelocity);
        telemetry.update();
    }
}
