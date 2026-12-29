package org.firstinspires.ftc.teamcode.tuners;


import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.util.RobotLog;

import org.firstinspires.ftc.robotcore.internal.system.AppUtil;
import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.subsystems.TurretConfig;
import org.firstinspires.ftc.teamcode.subsystems.robot;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Config
@TeleOp
public class distanceShooterTuner extends robot {

    public static int velocity = 2100;
    public static double goalX = 57.6, goalY = 56.96;

    // saved points; kept until the robot app restarts
    private static final List<String> points = new ArrayList<>();

    private Follower follower;

    double currentVelocity;
    private String saveStatus = "nothing saved yet";

    Pose startPose = new Pose(8.75, 5.5, Math.toRadians(180));

    @Override
    public void init() {
        initBot(MANUAL);
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());
        follower = Constants.create(hardwareMap);
        follower.setPose(startPose);
        update();
    }

    @Override
    public void loop() {
        Pose p = follower.pose();

        // one fixed aim point while testing: set goalX/goalY to the raised cell
        double aimX = goalX;
        double aimY = goalY;

        // distance from the turret, not the robot center
        double h = p.heading();
        double tx = p.x() + TurretConfig.MOUNT_OFFSET_X * Math.cos(h) - TurretConfig.MOUNT_OFFSET_Y * Math.sin(h);
        double ty = p.y() + TurretConfig.MOUNT_OFFSET_X * Math.sin(h) + TurretConfig.MOUNT_OFFSET_Y * Math.cos(h);
        double dist = Math.hypot(aimX - tx, aimY - ty);

        // B = save a point (x = distance, y = velocity), X = delete the last one
        if (gamepad1.bWasPressed()) {
            savePoint(dist, velocity);
        }
        if (gamepad1.xWasPressed() && !points.isEmpty()) {
            saveStatus = "removed " + points.remove(points.size() - 1) + " (still in shots.csv)";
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
            transferR.setPower(0.5);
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
        telemetry.addData("Distance", "%.1f", dist);
        telemetry.addData("Target Velocity", "%d", velocity);
        telemetry.addData("Velocity", "%.0f", currentVelocity);
        telemetry.addData("Aim X", "%.2f", aimX);
        telemetry.addData("Aim Y", "%.2f", aimY);
        telemetry.addData("Save", saveStatus);
        telemetry.addLine("--- x (distance), y (velocity) ---");
        for (String point : points) {
            telemetry.addLine(point);
        }
        telemetry.update();
    }

    private void savePoint(double dist, int vel) {
        String point = String.format(Locale.US, "%.1f, %d", dist, vel);
        points.add(point);
        RobotLog.d("SHOT " + point);

        // also append to a file on the Control Hub so it survives restarts
        try (FileWriter out = new FileWriter(new File(AppUtil.FIRST_FOLDER, "shots.csv"), true)) {
            out.write(point + "\n");
            saveStatus = "saved " + point;
        } catch (IOException e) {
            saveStatus = "saved on screen only, file failed: " + e.getMessage();
        }
    }
}
