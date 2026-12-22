package org.firstinspires.ftc.teamcode.tuners;

import static org.firstinspires.ftc.teamcode.subsystems.TurretConfig.CELL_AIM_ALT_X;
import static org.firstinspires.ftc.teamcode.subsystems.TurretConfig.CELL_AIM_ALT_Y;
import static org.firstinspires.ftc.teamcode.subsystems.TurretConfig.CELL_AIM_OTHER_ALT_X;
import static org.firstinspires.ftc.teamcode.subsystems.TurretConfig.CELL_AIM_OTHER_ALT_Y;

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
    public static double goalX = 57.6, goalY = 71.5;

    private Follower follower;

    double currentVelocity;

    Pose startPose = new Pose(28.361274458963166, 9.144650849457541, Math.toRadians(90));

    @Override
    public void init() {
        initBot(MANUAL);
        follower = Constants.create(hardwareMap);
        follower.setPose(startPose);
        update();
    }

    @Override
    public void loop() {
        Pose p = follower.pose();

        double aimX;
        double aimY;
        if (p.x() > 70.75) {
            aimX = CELL_AIM_OTHER_ALT_X;
            aimY = CELL_AIM_OTHER_ALT_Y;
        } else if (p.x() < 34.75) {
            aimX = CELL_AIM_ALT_X;
            aimY = CELL_AIM_ALT_Y;
        } else {
            aimX = goalX;
            aimY = goalY;
        }

        if (gamepad1.bWasPressed()) {
            double dist = Math.hypot(aimX - p.x(), aimY - p.y());
            telemetry.log().add("dist=%s vel=%s", dist, velocity);
        }

        update();

        turret.update(p.x(), p.y(), p.heading(), aimX, aimY);

        bulkManual();
        mecDrive();
        currentVelocity = shooter.getVelocity();

        if (gamepad1.dpadUpWasPressed()) {
            velocity = velocity + 10;
        }
        if (gamepad1.dpadDownWasPressed()) {
            velocity = velocity -10;
        }


        setVelocity(velocity);


        if (gamepad1.a) {
            transferL.setPower(1);
            transferR.setPower(0.36);
        } else {
            transferL.setPower(0);
            transferR.setPower(0);
        }
        if (gamepad1.right_bumper) {
            transferR.setPower(1);
            transferL.setPower(1);
            gate.setPosition(gateClosedPos);
        } else {
            gate.setPosition(gateOpenPos);
        }

        follower.update();
        telemetry.addData("Target Velocity", "%d", velocity);
        telemetry.addData("Velocity", "%.0f", currentVelocity);
        telemetry.addData("Aim X", "%.2f", aimX);
        telemetry.addData("Aim Y", "%.2f", aimY);
        telemetry.addData("kShot on", Math.abs(gate.getPosition() - gateClosedPos) < 0.01);
        telemetry.update();
    }
}