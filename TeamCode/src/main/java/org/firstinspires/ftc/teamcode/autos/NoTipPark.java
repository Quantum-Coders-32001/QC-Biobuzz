package org.firstinspires.ftc.teamcode.autos;

import com.pedropathing.api.Paths;
import com.pedropathing.ivy.Command;
import com.pedropathing.ivy.Scheduler;

import static com.pedropathing.ivy.Scheduler.reset;
import static com.pedropathing.ivy.Scheduler.schedule;
import static com.pedropathing.ivy.groups.Groups.deadline;
import static com.pedropathing.ivy.groups.Groups.parallel;
import static com.pedropathing.ivy.groups.Groups.race;
import static com.pedropathing.ivy.groups.Groups.sequential;
import static com.pedropathing.ivy.pedro.PedroCommands.follow;



import com.pedropathing.api.PoseFactory;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.pedropathing.paths.Path;


import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.subsystems.ivyCommands;
import org.firstinspires.ftc.teamcode.subsystems.ivyCommands.*;
@Autonomous
public class NoTipPark extends OpMode {


    private Follower follower; // Add this

    private ivyCommands robot;
    private final PoseFactory poseFactory = PoseFactory.degrees();

    private final Pose start = poseFactory.of(78.0747, 9.0328, 90);
    private final Pose moveToShoot = poseFactory.of(83.499, 9.0328, 90);
    private final Pose parkStart = poseFactory.of(83.499, 9.0328, 90);
    private final Pose park = poseFactory.of(128.4845, 18.6456, 12);
    private final Pose parkControl1 = poseFactory.of(91.031, 35.6076, 0);

    public Path moveToShoot() {
        return Paths.line(start, moveToShoot).linear(start, moveToShoot);
    }

    public Path park() {
        return Paths.curve(parkStart, parkControl1, park).linear(parkStart, park);
    }


    @Override
    public void init() {
        Scheduler.reset();
        follower = Constants.create(hardwareMap);
        follower.setPose(start);
        follower.update();
        robot = new ivyCommands(hardwareMap);
    }

    @Override
    public void start() {
        schedule(autoRoutine());
    }

    @Override
    public void loop() {
        follower.update();
        Scheduler.execute();
    }

    private Command autoRoutine() {
        return sequential(
                follow(follower, moveToShoot()),
                robot.off(),
                follow(follower,park())

        );
    }
}