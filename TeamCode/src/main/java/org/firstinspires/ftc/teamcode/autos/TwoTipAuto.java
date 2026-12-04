package org.firstinspires.ftc.teamcode.autos;


import com.pedropathing.api.Paths;
import com.pedropathing.ivy.Command;
import com.pedropathing.ivy.Scheduler;


import static com.pedropathing.ivy.Scheduler.reset;
import static com.pedropathing.ivy.Scheduler.schedule;
import static com.pedropathing.ivy.commands.Commands.instant;
import static com.pedropathing.ivy.groups.Groups.deadline;
import static com.pedropathing.ivy.groups.Groups.parallel;
import static com.pedropathing.ivy.groups.Groups.race;
import static com.pedropathing.ivy.groups.Groups.sequential;
import static com.pedropathing.ivy.pedro.PedroCommands.follow;






import com.pedropathing.api.PoseFactory;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.qualcomm.hardware.lynx.LynxModule;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.hardware.Servo;
import com.pedropathing.paths.Path;




import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.subsystems.ivyCommands;
import org.firstinspires.ftc.teamcode.subsystems.ivyCommands.*;

import java.util.List;

@Disabled
public class TwoTipAuto extends OpMode {




    public double down = 0;


    public double up = 0.7;
    private Follower follower; // Add this


    private ivyCommands robot;

    private Servo rflwr;
    private Servo lflwr;






    private final PoseFactory poseFactory = PoseFactory.degrees();


    private final Pose start = poseFactory.of(57.1508, 10.2003, 270);
    private final Pose point1 = poseFactory.of(14.83, 47.86, 180);
    private final Pose point1Control1 = poseFactory.of(34.85, 52.44, 0);
    private final Pose point2 = poseFactory.of(61.2595, 124.8786, 90);
    private final Pose point2Control1 = poseFactory.of(11.386, 77.5861, 0);
    private final Pose point3 = poseFactory.of(49, 128, 90);
    private final Pose point3Control1 = poseFactory.of(53.9184, 110.9817, 0);
    private final Pose point4 = poseFactory.of(58.0061, 128.4953, 90);
    private final Pose point4Control1 = poseFactory.of(53.5816, 111.3048, 0);
    private final Pose point5 = poseFactory.of(13.8801, 97.4654, 35.1152);




    public Path path1() {
        return Paths.curve(start, point1Control1, point1).linear(start, point1);
    }


    public Path path2() {
        return Paths.curve(point1, point2Control1, point2).linear(point1, point2);
    }


    public Path path3() {
        return Paths.curve(point2, point3Control1, point3).linear(point2, point3);
    }


    public Path path4() {
        return Paths.curve(point3, point4Control1, point4).linear(point3, point4);
    }


    public Path path5() {
        return Paths.line(point4, point5).reverseTangent();
    }


    // Sets the flower down exactly like the teleop does (updateFlower, flowerDown branch).
    private Command setFlowerDown() {
        return instant(() -> {
            lflwr.setPosition(0.04);
            rflwr.setPosition(0.03);
        });
    }

    // Waits 1000 ms, then sets the flower up.
    private Command setFlowerUp() {
        return sequential(
                robot.pause(1000),
                instant(() -> {
                    lflwr.setPosition(0.9);
                    rflwr.setPosition(0.9);
                })
        );
    }


    @Override
    public void init() {
        Scheduler.reset();
        follower = Constants.create(hardwareMap);
        follower.setPose(start);
        follower.update();
        robot = new ivyCommands(hardwareMap);

        rflwr = hardwareMap.get(Servo.class, "rflwr");
        lflwr = hardwareMap.get(Servo.class, "lflwr");
        lflwr.setDirection(Servo.Direction.FORWARD);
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
                // Shooting sequence from the start position
                robot.shoot(2170, 2000, 1),
                // Path 1: flower drops first (its own step, right before the path starts),
                // then follow path 1 with intake and shooter at 2100
                setFlowerDown(),
                deadline(
                        follow(follower, path1()),
                        parallel(
                                robot.intake(1000000),
                                robot.spinUp(2100)
                        )
                ),
                // intake keeps running through this pause, shooter stays held at 2100
                deadline(
                        robot.pause(2000),
                        robot.spinUp(2100)
                ),

                // Path 2: shooter only, then shooting sequence
                // flower goes up 1000 ms after path 2 starts
                deadline(
                        follow(follower, path2()),
                        parallel(robot.spinUp(2150),
                                setFlowerUp()
                        )
                ),
                robot.shoot(2200, 2000,1),

                // Path 3: flower drops first (its own step, right before the path starts),
                // then follow path 3 with intake and shooter at 2150
                setFlowerDown(),
                deadline(
                        follow(follower, path3()),
                        parallel(
                                robot.intake(1000000),
                                robot.spinUp(2100),
                                setFlowerUp())
                ),
                // intake keeps running through this pause, shooter stays held at 2100
                deadline(
                        robot.pause(1500),
                        robot.spinUp(2100)
                ),

                // Path 4: undeploy flower, shooter stays at 2150, then shooting sequence
                // flower goes up 1000 ms after path 4 starts
                deadline(
                        follow(follower, path4()),
                        parallel(robot.spinUp(2150))
                ),
                robot.shoot(2200, 2000, 1),

                // Path 5: nothing running
                follow(follower, path5())
        );
    }
}