package org.firstinspires.ftc.teamcode.tuners;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.subsystems.Turret;
import org.firstinspires.ftc.teamcode.subsystems.robot;

@Config
@TeleOp
public class distanceShooterTuner extends robot {

    public static int velocity = 2300;
    public static double goalX = 57.6, goalY = 71.5;

    private Follower follower;

    double currentVelocity;

    Pose startPose = new Pose(8.75, 5.5, Math.toRadians(180));

    @Override
    public void init() {
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());
        initBot(MANUAL);
        follower = Constants.create(hardwareMap);
        follower.setPose(startPose);
        turret.setAlliance(Turret.Alliance.RED, ll);
    }

    @Override
    public void loop() {
        bulkManual();
        Pose p = follower.pose();

        turret.update(follower);
        double aimX = turret.getAimX();
        double aimY = turret.getAimY();

        if (gamepad1.bWasPressed()) {
            double dist = Math.hypot(aimX - p.x(), aimY - p.y());
            telemetry.log().add("dist=%s vel=%s", dist, velocity);
        }


        mecDrive();
        currentVelocity = shooter.getVelocity();

        if (gamepad1.dpadUpWasPressed()) {
            velocity = velocity + 10;
        }
        if (gamepad1.dpadDownWasPressed()) {
            velocity = velocity - 10;
        }

        shooterSubsystem.updateManual(velocity);




        if (gamepad1.right_bumper) {
            gate.setPosition(gateOpenPos);
            transferR.setPower(1);
            transferL.setPower(1);
        }

        else if (gamepad1.a){
            transferL.setPower(1);
            transferR.setPower(0.3);
        }
        else {
            gate.setPosition(gateClosedPos);
            transferL.setPower(0);
            transferR.setPower(0);
        }

        follower.update();
        telemetry.addData("Target Velocity", "%d", velocity);
        telemetry.addData("Velocity", "%.0f", currentVelocity);
        telemetry.addData("Aim X", "%.2f", aimX);
        telemetry.addData("Aim Y", "%.2f", aimY);
        telemetry.addData("Current Distance", "%.2f", Math.hypot(aimX - p.x(), aimY - p.y()));
        telemetry.addData("Turret Error", "%.2f", turret.getErrorDeg());
        telemetry.update();
    }
}
