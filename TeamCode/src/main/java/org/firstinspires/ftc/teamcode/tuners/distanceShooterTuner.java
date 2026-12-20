package org.firstinspires.ftc.teamcode.tuners;

import com.acmerobotics.dashboard.config.Config;
import com.pedropathing.follower.Follower;
import com.pedropathing.follower.ManualDrive;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.subsystems.Turret;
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
        turret.setAiming(Turret.Alliance.BLUE);
        update();

    }

    @Override
    public void loop() {
        Pose p = follower.pose();
        double aimX = turret.getAimX(), aimY = turret.getAimY();

        if (gamepad1.aWasPressed()) {
            double dist = Math.hypot(aimX - p.x(), aimY - p.y());
            telemetry.log().add("dist=%s vel=%s", dist, velocity);
        }
        turret.setPose(p);
        bulkManual();
        ManualDrive.driveOrHold(
                follower,
                -gamepad1.left_stick_y,
                gamepad1.left_stick_x,
                gamepad1.right_stick_x
        );
        currentVelocity = shooter.getVelocity();
        setVelocity(velocity);
        follower.update();
        telemetry.addData("Target Velocity", "%d", velocity);
        telemetry.addData("Velocity", "%.0f", currentVelocity);
        telemetry.update();
        update();
    }
}
