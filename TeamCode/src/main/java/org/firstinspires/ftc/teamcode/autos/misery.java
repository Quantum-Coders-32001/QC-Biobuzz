package org.firstinspires.ftc.teamcode.autos;


import com.pedropathing.api.Paths;
import com.pedropathing.api.PoseFactory;
import com.pedropathing.follower.Follower;
import com.pedropathing.ivy.Scheduler;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.pedropathing.paths.interpolator.Interpolator;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.subsystems.ivyCommands;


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
import com.qualcomm.robotcore.eventloop.opmode.Disabled;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.pedropathing.paths.Path;




import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.subsystems.ivyCommands;
import org.firstinspires.ftc.teamcode.subsystems.ivyCommands.*;

@Autonomous
@Disabled
public class misery extends OpMode {

    private Follower follower; // Add this

    private ivyCommands robot;

    private final PoseFactory poseFactory = PoseFactory.degrees();

    private final Pose start = poseFactory.of(52.3817, 8.8813, 90);
    private final Pose goToGarden = poseFactory.of(8.9096, 6.0875, 180);
    private final Pose goToGardenControl1 = poseFactory.of(45.1316, 17.4696, 0);
    private final Pose goToGardenControl2 = poseFactory.of(27.9399, 5.2077, 0);
    private final Pose goToGardenSegment1Start = poseFactory.of(8.9096, 6.0875, 90);
    private final Pose goToGardenSegment1End = poseFactory.of(8.9096, 6.0875, 180);
    private final Pose goToGardenSegment2Start = poseFactory.of(8.9096, 6.0875, 180);
    private final Pose goToGardenSegment2End = poseFactory.of(8.9096, 6.0875, 180);
    private final Pose goToShootStart = poseFactory.of(8.9096, 6.0875, -175);
    private final Pose goToShoot = poseFactory.of(58.2595, 128.8786, 90);
    private final Pose goToShootControl1 = poseFactory.of(34.3624, 127.795, 0);
    private final Pose goToFlowerStart = poseFactory.of(58.2595, 128.8786, 90);
    private final Pose goToFlower = poseFactory.of(46.9165, 127.67, 90);
    private final Pose goToFlowerControl1 = poseFactory.of(53.9184, 110.9817, 0);
    private final Pose shootFlowerStart = poseFactory.of(46.9165, 127.67, 90);
    private final Pose shootFlower = poseFactory.of(58.0061, 128.4953, 90);
    private final Pose shootFlowerControl1 = poseFactory.of(53.5816, 111.3048, 0);
    private final Pose parth = poseFactory.of(13.8801, 97.4654, 35.1152);
    public Path goToGarden() {
        return Paths.curve(start, goToGardenControl1, goToGardenControl2, goToGarden).heading(Interpolator.piecewise().until(0.2006, Interpolator.linear(goToGardenSegment1Start, goToGardenSegment1End)).until(1, Interpolator.linear(goToGardenSegment2Start, goToGardenSegment2End)));
    }

    public Path goToShoot() {
        return Paths.curve(goToShootStart, goToShootControl1, goToShoot).linear(goToShootStart, goToShoot);
    }

    public Path goToFlower() {
        return Paths.curve(goToFlowerStart, goToFlowerControl1, goToFlower).linear(goToFlowerStart, goToFlower);
    }

    public Path shootFlower() {
        return Paths.curve(shootFlowerStart, shootFlowerControl1, shootFlower).linear(shootFlowerStart, shootFlower);
    }

    public Path parth() {
        return Paths.line(shootFlower, parth).reverseTangent();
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
                follow(follower, goToGarden()),
                follow(follower, goToShoot()),
                follow(follower, goToFlower()),
                follow(follower, shootFlower()),
                follow(follower, parth())
        );
    }

}
