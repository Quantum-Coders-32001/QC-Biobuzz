package org.firstinspires.ftc.teamcode.tuners;

import static org.firstinspires.ftc.teamcode.subsystems.TurretConfig.CELL_AIM_ALT_X;
import static org.firstinspires.ftc.teamcode.subsystems.TurretConfig.CELL_AIM_ALT_Y;
import static org.firstinspires.ftc.teamcode.subsystems.TurretConfig.CELL_AIM_OTHER_ALT_X;
import static org.firstinspires.ftc.teamcode.subsystems.TurretConfig.CELL_AIM_OTHER_ALT_Y;

import com.acmerobotics.dashboard.config.Config;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.util.RobotLog;

import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.subsystems.robot;

@Config
@TeleOp
public class distanceShooterTuner extends robot {

    public static int velocity = 2100;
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

        double dist = Math.hypot(aimX - p.x(), aimY - p.y());
        double physicsVelocity = velocityFromPhysics(dist);

        // B = save a point: (distance, velocity you used)
        if (gamepad1.bWasPressed()) {
            String point = String.format("(%.1f, %d)", dist, velocity);
            telemetry.log().add(point + " physics=" + Math.round(physicsVelocity));
            RobotLog.d("SHOT " + point + " physics=" + Math.round(physicsVelocity));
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
            velocity = velocity - 10;
        }

        setVelocity(velocity);

        if (gamepad1.a) {
            transferL.setPower(1);
            transferR.setPower(0.4);
        } else {
            transferL.setPower(0);
            transferR.setPower(0);
        }
        if (gamepad1.right_bumper) {
            transferR.setPower(0.7);
            transferL.setPower(1);
            gate.setPosition(gateClosedPos);
        } else {
            gate.setPosition(gateOpenPos);
        }

        follower.update();
        telemetry.addData("Distance", "%.1f", dist);
        telemetry.addData("Physics velocity", "%.0f", physicsVelocity);
        telemetry.addData("Target Velocity", "%d", velocity);
        telemetry.addData("Velocity", "%.0f", currentVelocity);
        telemetry.addData("EFF", "%.3f", EFF);
        telemetry.addData("Aim X", "%.2f", aimX);
        telemetry.addData("Aim Y", "%.2f", aimY);
        telemetry.addData("kShot on", Math.abs(gate.getPosition() - gateClosedPos) < 0.01);
        telemetry.update();
    }
}